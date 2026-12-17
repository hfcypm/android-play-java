package com.playhm.android.feature.market.watchlist;

import android.content.Context;
import android.util.AttributeSet;
import android.view.*;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.*;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.playhm.android.core.common.async.Subscription;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.model.WatchlistStockItem;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.view.market.QuotePalette;
import com.playhm.android.feature.market.databinding.ViewWatchlistPaneBinding;
import java.util.function.Consumer;

public final class WatchlistPaneView extends FrameLayout {
    private final ViewWatchlistPaneBinding b;
    private final MarketWatchlistAdapter adapter;
    @Nullable private MarketWatchlistViewModel vm;
    @Nullable private Consumer<WatchlistStockItem> onClick;
    @Nullable private Runnable onSearch;
    private long lastScrollSig;
    @Nullable private Subscription sub;

    public WatchlistPaneView(@NonNull Context c) { this(c, null); }
    public WatchlistPaneView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public WatchlistPaneView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        b = ViewWatchlistPaneBinding.inflate(LayoutInflater.from(c), this, true);
        adapter = new MarketWatchlistAdapter(it -> { if (onClick != null) onClick.accept(it); }, it -> { if (vm != null) vm.remove(it); });
        b.rvWatchlist.setLayoutManager(new LinearLayoutManager(c)); b.rvWatchlist.setAdapter(adapter);
        UiExtensions.attachInfiniteScrollListener(b.rvWatchlist, () -> { if (vm != null) vm.loadMore(); });
        b.btnWatchlistEmptyCta.setOnClickListener(v -> { if (onSearch != null) onSearch.run(); });
    }
    public void setPalette(@NonNull QuotePalette p) { adapter.setPalette(p); b.swipeWatchlist.setColorSchemeColors(p.accentLine); }
    public void bind(@NonNull MarketWatchlistViewModel viewModel, @NonNull Consumer<WatchlistStockItem> onClick, @NonNull Runnable onSearch) {
        this.vm = viewModel; this.onClick = onClick; this.onSearch = onSearch;
        b.swipeWatchlist.setOnRefreshListener(viewModel::refresh);
        if (sub != null) { sub.close(); sub = null; }
        startObserving();
    }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); startObserving(); }
    @Override protected void onDetachedFromWindow() { if (sub != null) { sub.close(); sub = null; } super.onDetachedFromWindow(); }
    private void startObserving() {
        if (sub != null || vm == null) return;
        LifecycleOwner owner = ViewTreeLifecycleOwner.get(this); if (owner == null) return;
        sub = UiExtensions.observe(owner, vm.uiState, st -> {
            adapter.submitList(st.items);
            b.progressWatchlist.setVisibility(st.isInitialLoading ? View.VISIBLE : View.GONE);
            b.panelWatchlistEmpty.setVisibility(st.isEmpty() ? View.VISIBLE : View.GONE);
            b.swipeWatchlist.setVisibility(!st.isInitialLoading && !st.isEmpty() ? View.VISIBLE : View.GONE);
            if (b.swipeWatchlist.isRefreshing() != st.isRefreshing) b.swipeWatchlist.setRefreshing(st.isRefreshing);
            b.tvWatchlistSubtitle.setText(st.totalCount > 0 ? getContext().getString(R.string.stock_watchlist_loaded_count, st.totalCount, st.items.size()) : "");
            b.tvWatchlistSubtitle.setVisibility(st.totalCount != 0 ? View.VISIBLE : View.GONE);
            if (st.scrollToTopSignal > lastScrollSig) { lastScrollSig = st.scrollToTopSignal; b.rvWatchlist.scrollToPosition(0); }
        });
    }
}
