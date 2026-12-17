package com.playhm.android.feature.mine;

import androidx.annotation.NonNull;

public interface MineUiEvent {
    final class ToastRes implements MineUiEvent { public final int resId; public ToastRes(int resId) { this.resId = resId; } }
    final class ToastError implements MineUiEvent { @NonNull public final Throwable error; public ToastError(@NonNull Throwable error) { this.error = error; } }
    final class RequireLogin implements MineUiEvent { public static final RequireLogin INSTANCE = new RequireLogin(); private RequireLogin() { } }
}
