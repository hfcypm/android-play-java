package com.playhm.android.core.domain.usecase;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.Unit;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.domain.repository.MineRepository;
import javax.inject.Inject;

public final class AddShareUseCase {
    private final MineRepository mineRepository;

    @Inject
    public AddShareUseCase(@NonNull MineRepository mineRepository) {
        this.mineRepository = mineRepository;
    }

    @NonNull
    public ShareValidationResult validate(@NonNull String rawTitle, @NonNull String rawLink) {
        String trimmedTitle = rawTitle.trim();
        String normalizedLink = UrlPolicy.normalizeHttpLink(rawLink);
        boolean titleMissing = trimmedTitle.isEmpty();
        boolean linkInvalid = normalizedLink == null;
        if (!titleMissing && normalizedLink != null) {
            return new ShareValidationResult.Valid(trimmedTitle, normalizedLink);
        }
        return new ShareValidationResult.Invalid(titleMissing, linkInvalid);
    }

    @NonNull
    public AppResult<Unit> invoke(@NonNull String rawTitle, @NonNull String rawLink) {
        ShareValidationResult checked = validate(rawTitle, rawLink);
        if (!(checked instanceof ShareValidationResult.Valid valid)) {
            return AppResult.error(new WanError(WanErrorKind.CLIENT, -1, "Invalid share input"));
        }
        return mineRepository.addShare(valid.title, valid.normalizedLink);
    }
}
