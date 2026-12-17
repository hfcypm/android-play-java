package com.playhm.android.feature.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.domain.usecase.CredentialValidationError;

public final class AuthUiState {
    @NonNull public final AuthMode mode;
    public final boolean isSubmitting;
    @Nullable public final CredentialValidationError validationError;
    @Nullable public final Throwable networkError;

    public AuthUiState(@NonNull AuthMode mode, boolean isSubmitting,
                       @Nullable CredentialValidationError validationError, @Nullable Throwable networkError) {
        this.mode = mode; this.isSubmitting = isSubmitting;
        this.validationError = validationError; this.networkError = networkError;
    }
    public AuthUiState withMode(@NonNull AuthMode m) { return new AuthUiState(m, isSubmitting, null, null); }
    public AuthUiState withSubmitting(boolean s, @Nullable CredentialValidationError v, @Nullable Throwable e) {
        return new AuthUiState(mode, s, v, e);
    }
}
