package com.playhm.android.core.ui.view;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class ConfirmDialogHelper {
    private ConfirmDialogHelper() { }
    public static void show(@NonNull Context c, @NonNull CharSequence title, @Nullable CharSequence msg, @NonNull Runnable onConfirm) {
        show(c, title, msg, c.getString(com.playhm.android.core.designsystem.R.string.common_confirm),
            c.getString(com.playhm.android.core.designsystem.R.string.common_cancel), onConfirm);
    }
    public static void show(@NonNull Context c, @NonNull CharSequence title, @Nullable CharSequence msg,
                            @NonNull CharSequence confirmText, @NonNull CharSequence cancelText, @NonNull Runnable onConfirm) {
        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(c).setTitle(title);
        if (msg != null && !msg.toString().isBlank()) b.setMessage(msg);
        b.setNegativeButton(cancelText, null).setPositiveButton(confirmText, (d, w) -> onConfirm.run()).show();
    }
}
