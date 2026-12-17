package com.playhm.android.core.ui.ext;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.designsystem.R;
import java.net.URI;
import java.util.function.Consumer;

public final class UiExtensions {
    private UiExtensions() { }

    public static void postMain(@NonNull Runnable r) {
        Looper main = Looper.getMainLooper();
        if (main == null || Looper.myLooper() == main) r.run();
        else new Handler(main).post(r);
    }

    @NonNull
    public static String toFriendlyMessage(@Nullable Throwable t, @NonNull Context ctx) {
        if (!(t instanceof WanError we)) return ctx.getString(R.string.error_network_generic);
        return switch (we.kind) {
            case BUSINESS -> (we.getMessage() != null && !we.getMessage().isBlank()) ? we.getMessage() : ctx.getString(R.string.error_network_generic);
            case NETWORK -> ctx.getString(R.string.error_kind_network);
            case TIMEOUT -> ctx.getString(R.string.error_kind_timeout);
            case SERVER -> ctx.getString(R.string.error_kind_server);
            case CLIENT -> ctx.getString(R.string.error_kind_client);
            case PARSE -> ctx.getString(R.string.error_kind_parse);
        };
    }

    @NonNull
    public static <T> Subscription observe(@NonNull LifecycleOwner owner, @NonNull StateHolder<T> holder, @NonNull Consumer<T> observer) {
        final Subscription[] sub = { null };
        DefaultLifecycleObserver lo = new DefaultLifecycleObserver() {
            @Override public void onStart(@NonNull LifecycleOwner o) {
                if (sub[0] != null) sub[0].close();
                sub[0] = holder.observe(v -> postMain(() -> {
                    if (o.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) observer.accept(v);
                }));
            }
            @Override public void onStop(@NonNull LifecycleOwner o) {
                if (sub[0] != null) { sub[0].close(); sub[0] = null; }
            }
        };
        owner.getLifecycle().addObserver(lo);
        return () -> {
            owner.getLifecycle().removeObserver(lo);
            if (sub[0] != null) { sub[0].close(); sub[0] = null; }
        };
    }

    @NonNull
    public static <T> Subscription observeEvents(@NonNull LifecycleOwner owner, @NonNull EventHolder<T> holder, @NonNull Consumer<T> observer) {
        final Subscription[] sub = { null };
        DefaultLifecycleObserver lo = new DefaultLifecycleObserver() {
            @Override public void onStart(@NonNull LifecycleOwner o) {
                if (sub[0] != null) sub[0].close();
                sub[0] = holder.observe(v -> postMain(() -> {
                    if (o.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) observer.accept(v);
                }));
            }
            @Override public void onStop(@NonNull LifecycleOwner o) {
                if (sub[0] != null) { sub[0].close(); sub[0] = null; }
            }
        };
        owner.getLifecycle().addObserver(lo);
        return () -> {
            owner.getLifecycle().removeObserver(lo);
            if (sub[0] != null) { sub[0].close(); sub[0] = null; }
        };
    }

    public static void showToast(@NonNull Fragment f, @NonNull CharSequence msg) {
        Context c = f.getContext();
        if (c != null) Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    public static void showToast(@NonNull Context c, @NonNull CharSequence msg) {
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    public static boolean openExternalBrowser(@NonNull Context c, @NonNull String rawUrl) {
        URI valid = UrlPolicy.parseExternalUrl(rawUrl);
        if (valid == null) return false;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(valid.toASCIIString()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception e) { return false; }
    }

    public static void attachInfiniteScrollListener(@NonNull RecyclerView rv, @NonNull Runnable onReachEnd) {
        attachInfiniteScrollListener(rv, 4, onReachEnd);
    }

    public static void attachInfiniteScrollListener(@NonNull RecyclerView rv, int prefetchThreshold, @NonNull Runnable onReachEnd) {
        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView r, int dx, int dy) {
                if (dy <= 0 && dx <= 0) return;
                RecyclerView.LayoutManager lm = r.getLayoutManager();
                int last;
                if (lm instanceof GridLayoutManager g) last = g.findLastVisibleItemPosition();
                else if (lm instanceof LinearLayoutManager l) last = l.findLastVisibleItemPosition();
                else return;
                int total = lm.getItemCount();
                if (total > 0 && last != RecyclerView.NO_POSITION && last >= total - 1 - prefetchThreshold) onReachEnd.run();
            }
        });
    }

    public static int dp(@NonNull View v, int value) { return dp(v.getContext(), value); }
    public static int dp(@NonNull Context c, int value) { return (int) (value * c.getResources().getDisplayMetrics().density + 0.5f); }
    public static float dpF(@NonNull View v, float value) { return dpF(v.getContext(), value); }
    public static float dpF(@NonNull Context c, float value) { return value * c.getResources().getDisplayMetrics().density; }
    @NonNull public static LayoutInflater inflater(@NonNull View v) { return LayoutInflater.from(v.getContext()); }
    public static void setVisible(@NonNull View v, boolean visible) { v.setVisibility(visible ? View.VISIBLE : View.GONE); }
}
