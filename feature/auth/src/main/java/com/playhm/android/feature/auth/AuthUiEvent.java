package com.playhm.android.feature.auth;

import androidx.annotation.NonNull;

public interface AuthUiEvent {
    final class Authenticated implements AuthUiEvent {
        @NonNull public final AuthMode mode;
        public Authenticated(@NonNull AuthMode mode) { this.mode = mode; }
    }
    final class AlreadyLoggedIn implements AuthUiEvent {
        public static final AlreadyLoggedIn INSTANCE = new AlreadyLoggedIn();
        private AlreadyLoggedIn() { }
    }
}
