package com.playhm.android.core.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.AuthRepository;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.model.User;

public final class FakeAuthRepository implements AuthRepository {
    private final MutableStateHolder<AuthSessionState> session;
    private final MutableStateHolder<Boolean> hasCookie;
    @Nullable public AppResult<User> nextRefreshResult = null;
    @NonNull public AppResult<User> nextLoginResult = new AppResult.Success<>(
        new User(1L, "playhm_tester", "PlayHM Tester", "", "", 120, 2, 99)
    );
    @NonNull public AppResult<User> nextRegisterResult = nextLoginResult;

    public FakeAuthRepository() { this(AuthSessionState.Unauthenticated.INSTANCE); }
    public FakeAuthRepository(@NonNull AuthSessionState initial) {
        session = new MutableStateHolder<>(initial);
        hasCookie = new MutableStateHolder<>(initial instanceof AuthSessionState.Authenticated);
    }

    public void emitSession(@NonNull AuthSessionState state) {
        session.setValue(state);
        hasCookie.setValue(state instanceof AuthSessionState.Authenticated);
    }

    @NonNull @Override public StateHolder<AuthSessionState> getSessionState() { return session; }
    @NonNull @Override public StateHolder<Boolean> getHasSessionCookie() { return hasCookie; }

    @NonNull @Override public AppResult<User> refreshUserInfo() {
        if (nextRefreshResult != null) {
            if (nextRefreshResult instanceof AppResult.Error<User> e && e.error.code == -1001) {
                emitSession(AuthSessionState.Unauthenticated.INSTANCE);
            }
            return nextRefreshResult;
        }
        AuthSessionState cur = session.getValue();
        if (cur instanceof AuthSessionState.Authenticated a) return new AppResult.Success<>(a.user);
        if (cur instanceof AuthSessionState.Error e) return new AppResult.Success<>(e.cachedUser);
        return new AppResult.Success<>(null);
    }

    @NonNull @Override public AppResult<User> login(@NonNull String u, @NonNull String p) {
        if (nextLoginResult instanceof AppResult.Success<User> s) emitSession(new AuthSessionState.Authenticated(s.data));
        return nextLoginResult;
    }

    @NonNull @Override public AppResult<User> register(@NonNull String u, @NonNull String p, @NonNull String r) {
        if (nextRegisterResult instanceof AppResult.Success<User> s) emitSession(new AuthSessionState.Authenticated(s.data));
        return nextRegisterResult;
    }

    @NonNull @Override public AppResult<Unit> logout() {
        emitSession(AuthSessionState.Unauthenticated.INSTANCE);
        return new AppResult.Success<>(Unit.INSTANCE);
    }
}
