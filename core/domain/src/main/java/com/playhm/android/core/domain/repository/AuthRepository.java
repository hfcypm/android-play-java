package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.async.Unit;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.User;

public interface AuthRepository {
    @NonNull StateHolder<AuthSessionState> getSessionState();
    @NonNull StateHolder<Boolean> getHasSessionCookie();

    @NonNull AppResult<User> refreshUserInfo();
    @NonNull AppResult<User> login(@NonNull String username, @NonNull String password);
    @NonNull AppResult<User> register(@NonNull String username, @NonNull String password, @NonNull String repassword);
    @NonNull AppResult<Unit> logout();
}
