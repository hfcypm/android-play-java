package com.playhm.android.core.ui.view;

import android.content.Context;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.ui.databinding.ViewPageStateBinding;
import com.playhm.android.core.ui.ext.UiExtensions;

public final class PageStateController {
    private final ViewPageStateBinding b;
    public PageStateController(@NonNull ViewPageStateBinding b) { this.b = b; }

    public void showLoading() {
        b.tvStateLoadingText.setText(b.getRoot().getContext().getString(com.playhm.android.core.designsystem.R.string.common_loading));
        b.layoutPageStateRoot.setVisibility(View.VISIBLE);
        b.groupStateLoading.setVisibility(View.VISIBLE);
        b.groupStateError.setVisibility(View.GONE);
        b.tvStateEmpty.setVisibility(View.GONE);
    }

    public void showError(@Nullable Throwable error, @NonNull Runnable onRetry) {
        Context c = b.getRoot().getContext();
        b.layoutPageStateRoot.setVisibility(View.VISIBLE);
        b.groupStateLoading.setVisibility(View.GONE);
        b.groupStateError.setVisibility(View.VISIBLE);
        b.tvStateEmpty.setVisibility(View.GONE);
        b.btnStateRetry.setText(c.getString(com.playhm.android.core.designsystem.R.string.common_retry));
        b.tvStateErrorMessage.setText(UiExtensions.toFriendlyMessage(error, c));
        String detail = error instanceof WanError ? error.toString() : null;
        b.tvStateErrorDetail.setVisibility(detail != null && !detail.isBlank() ? View.VISIBLE : View.GONE);
        if (detail != null && !detail.isBlank()) {
            b.tvStateErrorDetail.setText(c.getString(com.playhm.android.core.designsystem.R.string.error_detail_label, detail));
        }
        b.btnStateRetry.setOnClickListener(v -> onRetry.run());
    }

    public void showEmpty() { showEmpty(null); }
    public void showEmpty(@Nullable CharSequence msg) {
        b.layoutPageStateRoot.setVisibility(View.VISIBLE);
        b.groupStateLoading.setVisibility(View.GONE);
        b.groupStateError.setVisibility(View.GONE);
        b.tvStateEmpty.setVisibility(View.VISIBLE);
        b.tvStateEmpty.setText(msg != null ? msg : "—");
    }

    public void hide() { b.layoutPageStateRoot.setVisibility(View.GONE); }
}
