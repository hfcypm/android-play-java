package com.playhm.android.feature.home;

import androidx.annotation.Nullable;

public interface HomeUiEvent {
    final class ShowMessage implements HomeUiEvent {
        @Nullable public final Throwable error;
        @Nullable public final Integer successRes;
        public ShowMessage(@Nullable Throwable error, @Nullable Integer successRes) { this.error = error; this.successRes = successRes; }
    }
    final class RequireLogin implements HomeUiEvent {
        public static final RequireLogin INSTANCE = new RequireLogin();
        private RequireLogin() { }
    }
}
