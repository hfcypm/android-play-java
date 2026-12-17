package com.playhm.android.core.domain.usecase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.AuthRepository;
import com.playhm.android.core.model.User;
import javax.inject.Inject;

public final class LoginUseCase {
    public static final int MIN_USERNAME_LEN = 3;
    public static final int MIN_PASSWORD_LEN = 6;

    private final AuthRepository authRepository;

    @Inject
    public LoginUseCase(@NonNull AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    @Nullable
    public CredentialValidationError validate(@NonNull String username, @NonNull String password) {
        if (username.trim().length() < MIN_USERNAME_LEN) return CredentialValidationError.USERNAME_TOO_SHORT;
        if (password.length() < MIN_PASSWORD_LEN) return CredentialValidationError.PASSWORD_TOO_SHORT;
        return null;
    }

    @NonNull
    public AppResult<User> invoke(@NonNull String username, @NonNull String password) {
        String trimmed = username.trim();
        CredentialValidationError err = validate(trimmed, password);
        if (err != null) {
            return AppResult.error(new WanError(WanErrorKind.CLIENT, -1, err.name()));
        }
        return authRepository.login(trimmed, password);
    }
}
