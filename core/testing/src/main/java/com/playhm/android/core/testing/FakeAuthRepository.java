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

    private final com.playhm.android.core.common.session.SessionFence fence = new com.playhm.android.core.common.session.SessionFence();

    @Override public com.playhm.android.core.common.session.SessionFence sessionFence() { return fence; }

    public void emitSession(@NonNull AuthSessionState state) {
        User previous = userOf(session.getValue());
        User next = userOf(state);
        Runnable publish = () -> {
            session.setValue(state);
            hasCookie.setValue(next != null);
        };
        if (!java.util.Objects.equals(previous == null ? null : previous.id, next == null ? null : next.id)) {
            fence.advance(ignored -> publish.run());
        } else {
            fence.commit(fence.current(), publish);
        }
    }

    private static User userOf(AuthSessionState state) {
        if (state instanceof AuthSessionState.Authenticated a) return a.user;
        if (state instanceof AuthSessionState.Error e) return e.cachedUser;
        return null;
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

    @Override public long expireSession() {
        return fence.read(() -> {
            if (fence.requestGeneration() != fence.current()) throw new java.util.concurrent.CancellationException("Session changed");
            return hasCookie.getValue() ? logout() : fence.current();
        });
    }

    @Override public long logout() {
        return fence.advance(ignored -> {
            hasCookie.setValue(false);
            session.setValue(AuthSessionState.Unauthenticated.INSTANCE);
        });
    }
}
