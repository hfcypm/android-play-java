package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.MutableStateHolder;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.async.Unit;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.common.session.SessionFence;
import com.playhm.android.core.datastore.PlayHmPreferencesDataSource;
import com.playhm.android.core.domain.repository.AuthRepository;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.model.User;
import com.playhm.android.core.network.client.WanHttpClient;
import com.playhm.android.core.network.dto.WanDtos;
import com.playhm.android.core.network.mapper.WanMappers;
import com.playhm.android.core.network.policy.WanEndpoints;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultAuthRepository implements AuthRepository {
    private final WanHttpClient http;
    private final PlayHmPreferencesDataSource prefs;
    private final SessionFence sessions;
    private final MutableStateHolder<AuthSessionState> state = new MutableStateHolder<>(AuthSessionState.Loading.INSTANCE);
    private final StateHolder<Boolean> hasCookie;
    // Access these fields only under SessionFence, outside network IO.
    private boolean authenticating;
    private long profileRequest;

    @Inject public DefaultAuthRepository(@NonNull WanHttpClient http, @NonNull PlayHmPreferencesDataSource prefs,
                                         @NonNull PlayHmExecutors executors, @NonNull SessionFence sessions) {
        this.http = http;
        this.prefs = prefs;
        this.sessions = sessions;
        hasCookie = prefs.getSessionCookieJarStream().map(c -> c != null && !c.isBlank());
        long generation = sessions.current();
        executors.io.execute(() -> {
            try {
                sessions.inRequest(generation, this::refreshUserInfo);
            } catch (CancellationException ignored) {
                // Startup refresh lost its session before it could complete.
            }
        });
    }

    @NonNull @Override public SessionFence sessionFence() { return sessions; }
    @NonNull @Override public StateHolder<AuthSessionState> getSessionState() { return state; }
    @NonNull @Override public StateHolder<Boolean> getHasSessionCookie() { return hasCookie; }

    @NonNull @Override public AppResult<User> refreshUserInfo() {
        long generation = sessions.requestGeneration();
        Refresh refresh = sessions.read(() -> {
            if (generation != sessions.current() || authenticating) return null;
            if (!hasCookie.getValue()) {
                if (!(state.getValue() instanceof AuthSessionState.Unauthenticated)) invalidate();
                return null;
            }
            AuthSessionState current = state.getValue();
            User previous = current instanceof AuthSessionState.Authenticated a ? a.user
                : current instanceof AuthSessionState.Error e ? e.cachedUser : null;
            if (previous == null) state.setValue(AuthSessionState.Loading.INSTANCE);
            return new Refresh(++profileRequest, previous);
        });
        if (refresh == null) return AppResult.success(null);

        String path = WanEndpoints.userInfo();
        AppResult<User> result = sessions.inRequest(generation, () -> AppResult.runWanCatching(() -> {
            WanDtos.WanEnvelopeDto envelope = http.requestEnvelope(path, "GET", null, Set.of(WanError.WAN_ERROR_NOT_LOGIN));
            if (envelope.errorCode == WanError.WAN_ERROR_NOT_LOGIN) return null;
            WanDtos.UserInfoPageDto dto = http.decodeElement(WanDtos.UserInfoPageDto.class, envelope.data, path);
            return dto.userInfo == null ? null : WanMappers.toDomain(dto.userInfo, dto.coinInfo);
        }));
        return sessions.read(() -> {
            if (generation != sessions.current() || refresh.id != profileRequest) return AppResult.success(null);
            if ((result.isSuccess() && result.getData() == null)
                || WanError.isNotLoggedInError(result.getError()) || !hasCookie.getValue()) {
                invalidate();
            } else if (result.isSuccess()) {
                state.setValue(new AuthSessionState.Authenticated(result.getData()));
            } else {
                state.setValue(new AuthSessionState.Error(result.getError(), refresh.previous));
            }
            return result;
        });
    }

    @NonNull @Override public AppResult<User> login(@NonNull String username, @NonNull String password) {
        return authenticate(WanEndpoints.login(), Map.of("username", username, "password", password));
    }

    @NonNull @Override public AppResult<User> register(@NonNull String username, @NonNull String password,
                                                      @NonNull String repassword) {
        return authenticate(WanEndpoints.register(), Map.of("username", username, "password", password, "repassword", repassword));
    }

    private AppResult<User> authenticate(String path, Map<String, String> form) {
        long generation = sessions.read(() -> {
            requireCurrentRequest();
            return sessions.advance(ignored -> {
                authenticating = true;
                prefs.clearSessionCookieJar();
                publishTransition(AuthSessionState.Loading.INSTANCE);
            });
        });
        AppResult<User> result;
        try {
            result = sessions.inRequest(generation, () -> AppResult.runWanCatching(() -> {
                WanDtos.UserDto dto = http.requestData(WanDtos.UserDto.class, path, "POST", form);
                return WanMappers.toDomain(dto, null);
            }));
        } catch (CancellationException cancelled) {
            sessions.commit(generation, this::invalidate);
            throw cancelled;
        }
        if (!sessions.commit(generation, () -> {
            if (result.isSuccess() && hasCookie.getValue()) {
                authenticating = false;
                state.setValue(new AuthSessionState.Authenticated(result.getData()));
            } else {
                invalidate();
            }
        })) throw new CancellationException("Session changed during authentication");
        if (result.isSuccess() && hasCookie.getValue()) sessions.inRequest(generation, this::refreshUserInfo);
        return result;
    }

    @Override public long logout() {
        Logout logout = sessions.read(() -> {
            requireCurrentRequest();
            String previous = prefs.getSessionCookieJar();
            return new Logout(invalidate(), previous);
        });
        if (logout.cookie != null && !logout.cookie.isBlank()) {
            AppResult.runWanCatching(() -> { http.logoutPreviousSession(logout.cookie); return Unit.INSTANCE; });
        }
        return logout.generation;
    }

    @Override public long expireSession() {
        return sessions.read(() -> {
            requireCurrentRequest();
            if (authenticating) throw new CancellationException("Authentication in progress");
            if (state.getValue() instanceof AuthSessionState.Unauthenticated && !hasCookie.getValue()) {
                return sessions.current();
            }
            return invalidate();
        });
    }

    private void requireCurrentRequest() {
        if (sessions.requestGeneration() != sessions.current()) throw new CancellationException("Session changed");
    }

    private long invalidate() {
        return sessions.advance(ignored -> {
            authenticating = false;
            prefs.clearSessionCookieJar();
            publishTransition(AuthSessionState.Unauthenticated.INSTANCE);
        });
    }

    // A generation can change even when the visible state (e.g. Loading) stays equal.
    private void publishTransition(AuthSessionState next) {
        if (state.getValue().equals(next)) state.forceEmit();
        else state.setValue(next);
    }

    private record Refresh(long id, User previous) { }
    private record Logout(long generation, String cookie) { }
}
