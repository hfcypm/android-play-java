package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.common.session.SessionFence;
import com.playhm.android.core.model.User;

public interface AuthRepository {
    @NonNull SessionFence sessionFence();
    @NonNull StateHolder<AuthSessionState> getSessionState();
    @NonNull StateHolder<Boolean> getHasSessionCookie();

    @NonNull AppResult<User> refreshUserInfo();
    @NonNull AppResult<User> login(@NonNull String username, @NonNull String password);
    @NonNull AppResult<User> register(@NonNull String username, @NonNull String password, @NonNull String repassword);
    /** Invalidates the local session first, then returns the generation created by logout. */
    long logout();

    /** For an authoritative not-logged-in response; does not send a server logout. */
    long expireSession();
}
