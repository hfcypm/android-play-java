package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.datastore.PlayHmPreferencesDataSource;
import com.playhm.android.core.domain.repository.AuthRepository;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.model.User;
import com.playhm.android.core.network.client.WanHttpClient;
import com.playhm.android.core.network.dto.WanDtos;
import com.playhm.android.core.network.mapper.WanMappers;
import com.playhm.android.core.network.policy.WanEndpoints;
import java.util.*;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultAuthRepository implements AuthRepository {
    private final WanHttpClient wanHttpClient;
    private final PlayHmPreferencesDataSource prefs;
    private final MutableStateHolder<AuthSessionState> sessionState = new MutableStateHolder<>(AuthSessionState.Loading.INSTANCE);
    private final MutableStateHolder<Boolean> hasCookie = new MutableStateHolder<>(false);

    @Inject
    public DefaultAuthRepository(@NonNull WanHttpClient wanHttpClient,
                                 @NonNull PlayHmPreferencesDataSource prefs,
                                 @NonNull PlayHmExecutors executors) {
        this.wanHttpClient = wanHttpClient;
        this.prefs = prefs;
        prefs.getSessionCookieJarStream().observe(c -> hasCookie.setValue(c != null && !c.isBlank()));
        executors.io.execute(() -> {
            String cookie = prefs.getSessionCookieJar();
            if (cookie == null || cookie.isBlank()) {
                sessionState.setValue(AuthSessionState.Unauthenticated.INSTANCE);
            } else {
                refreshUserInfo();
            }
        });
    }

    @NonNull @Override public StateHolder<AuthSessionState> getSessionState() { return sessionState; }
    @NonNull @Override public StateHolder<Boolean> getHasSessionCookie() { return hasCookie; }

    @NonNull @Override
    public AppResult<User> refreshUserInfo() {
        String cookie = prefs.getSessionCookieJar();
        if (cookie == null || cookie.isBlank()) {
            sessionState.setValue(AuthSessionState.Unauthenticated.INSTANCE);
            return new AppResult.Success<>(null);
        }
        AuthSessionState cur = sessionState.getValue();
        User prev = (cur instanceof AuthSessionState.Authenticated a) ? a.user
            : ((cur instanceof AuthSessionState.Error e) ? e.cachedUser : null);
        if (prev == null) sessionState.setValue(AuthSessionState.Loading.INSTANCE);

        String path = WanEndpoints.userInfo();
        AppResult<User> result = AppResult.runWanCatching(() -> {
            WanDtos.WanEnvelopeDto env = wanHttpClient.requestEnvelope(path, "GET", null, Set.of(WanError.WAN_ERROR_NOT_LOGIN));
            if (env.errorCode == WanError.WAN_ERROR_NOT_LOGIN) {
                prefs.clearSessionCookieJar();
                return null;
            }
            WanDtos.UserInfoPageDto dto = wanHttpClient.decodeElement(WanDtos.UserInfoPageDto.class, env.data, path);
            if (dto.userInfo == null) return null;
            return WanMappers.toDomain(dto.userInfo, dto.coinInfo);
        });
        if (result instanceof AppResult.Success<User> s) {
            sessionState.setValue(s.data != null ? new AuthSessionState.Authenticated(s.data) : AuthSessionState.Unauthenticated.INSTANCE);
        } else {
            AppResult.Error err = (AppResult.Error) result;
            if (err.error.isNotLoggedIn()) {
                prefs.clearSessionCookieJar();
                sessionState.setValue(AuthSessionState.Unauthenticated.INSTANCE);
            } else {
                sessionState.setValue(new AuthSessionState.Error(err.error, prev));
            }
        }
        return result;
    }

    @NonNull @Override
    public AppResult<User> login(@NonNull String username, @NonNull String password) {
        AppResult<User> result = AppResult.runWanCatching(() -> {
            WanDtos.UserDto dto = wanHttpClient.requestData(WanDtos.UserDto.class, WanEndpoints.login(), "POST",
                Map.of("username", username, "password", password));
            return WanMappers.toDomain(dto, null);
        });
        if (result instanceof AppResult.Success<User> s) {
            sessionState.setValue(new AuthSessionState.Authenticated(s.data));
            refreshUserInfo();
        }
        return result;
    }

    @NonNull @Override
    public AppResult<User> register(@NonNull String username, @NonNull String password, @NonNull String repassword) {
        AppResult<User> result = AppResult.runWanCatching(() -> {
            WanDtos.UserDto dto = wanHttpClient.requestData(WanDtos.UserDto.class, WanEndpoints.register(), "POST",
                Map.of("username", username, "password", password, "repassword", repassword));
            return WanMappers.toDomain(dto, null);
        });
        if (result instanceof AppResult.Success<User> s) {
            sessionState.setValue(new AuthSessionState.Authenticated(s.data));
            refreshUserInfo();
        }
        return result;
    }

    @NonNull @Override
    public AppResult<Unit> logout() {
        AppResult.runWanCatching(() -> {
            wanHttpClient.requestEnvelope(WanEndpoints.logout(), "GET", null, Collections.emptySet());
            return Unit.INSTANCE;
        });
        prefs.clearSessionCookieJar();
        sessionState.setValue(AuthSessionState.Unauthenticated.INSTANCE);
        return new AppResult.Success<>(Unit.INSTANCE);
    }
}
