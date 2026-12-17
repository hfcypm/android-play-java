package com.playhm.android.core.domain.usecase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.AuthRepository;
import com.playhm.android.core.model.User;
import javax.inject.Inject;

public final class RegisterUseCase {
    private final AuthRepository authRepository;

    @Inject
    public RegisterUseCase(@NonNull AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    @Nullable
    public CredentialValidationError validate(@NonNull String username, @NonNull String password, @NonNull String repassword) {
        if (username.trim().length() < LoginUseCase.MIN_USERNAME_LEN) return CredentialValidationError.USERNAME_TOO_SHORT;
        if (password.length() < LoginUseCase.MIN_PASSWORD_LEN) return CredentialValidationError.PASSWORD_TOO_SHORT;
        if (!password.equals(repassword)) return CredentialValidationError.PASSWORD_MISMATCH;
        return null;
    }

    @NonNull
    public AppResult<User> invoke(@NonNull String username, @NonNull String password, @NonNull String repassword) {
        String trimmed = username.trim();
        CredentialValidationError err = validate(trimmed, password, repassword);
        if (err != null) {
            return AppResult.error(new WanError(WanErrorKind.CLIENT, -1, err.name()));
        }
        return authRepository.register(trimmed, password, repassword);
    }
}
