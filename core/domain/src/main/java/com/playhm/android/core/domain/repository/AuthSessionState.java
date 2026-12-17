package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.model.User;
import java.util.Objects;

public interface AuthSessionState {
    final class Loading implements AuthSessionState {
        public static final Loading INSTANCE = new Loading();
        private Loading() { }
    }

    final class Unauthenticated implements AuthSessionState {
        public static final Unauthenticated INSTANCE = new Unauthenticated();
        private Unauthenticated() { }
    }

    final class Authenticated implements AuthSessionState {
        @NonNull public final User user;
        public Authenticated(@NonNull User user) { this.user = user; }
        @Override public boolean equals(Object o) { return this == o || (o instanceof Authenticated a && Objects.equals(user, a.user)); }
        @Override public int hashCode() { return Objects.hash(user); }
    }

    final class Error implements AuthSessionState {
        @NonNull public final WanError error;
        @Nullable public final User cachedUser;
        public Error(@NonNull WanError error, @Nullable User cachedUser) {
            this.error = error;
            this.cachedUser = cachedUser;
        }
        public Error(@NonNull WanError error) { this(error, null); }
        @Override public boolean equals(Object o) {
            return this == o || (o instanceof Error e && Objects.equals(error, e.error) && Objects.equals(cachedUser, e.cachedUser));
        }
        @Override public int hashCode() { return Objects.hash(error, cachedUser); }
    }
}
