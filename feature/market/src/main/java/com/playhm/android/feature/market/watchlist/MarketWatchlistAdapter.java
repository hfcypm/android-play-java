package com.playhm.android.feature.market.watchlist;

import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.*;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.model.WatchlistStockItem;
import com.playhm.android.core.model.market.MarketFormat;
import com.playhm.android.core.ui.view.market.QuotePalette;
import com.playhm.android.feature.market.databinding.ItemMarketWatchlistRowBinding;
import java.util.function.Consumer;
import timber.log.Timber;

public final class MarketWatchlistAdapter extends ListAdapter<WatchlistStockItem, MarketWatchlistAdapter.VH> {
    private static final DiffUtil.ItemCallback<WatchlistStockItem> DIFF = new DiffUtil.ItemCallback<>() {
        @Override public boolean areItemsTheSame(@NonNull WatchlistStockItem a, @NonNull WatchlistStockItem b) { return a.symbol.equals(b.symbol); }
        @Override public boolean areContentsTheSame(@NonNull WatchlistStockItem a, @NonNull WatchlistStockItem b) { return a.equals(b); }
    };
    private final Consumer<WatchlistStockItem> onClick, onRemove;
    @Nullable private QuotePalette palette;
    public MarketWatchlistAdapter(@NonNull Consumer<WatchlistStockItem> onClick, @NonNull Consumer<WatchlistStockItem> onRemove) {
        super(DIFF); this.onClick = onClick; this.onRemove = onRemove;
    }
    public void setPalette(@Nullable QuotePalette p) { palette = p; notifyDataSetChanged(); }
    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) { return new VH(ItemMarketWatchlistRowBinding.inflate(LayoutInflater.from(p.getContext()), p, false)); }
    @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.bind(getItem(pos)); }

    final class VH extends RecyclerView.ViewHolder {
        final ItemMarketWatchlistRowBinding b;
        VH(ItemMarketWatchlistRowBinding b) { super(b.getRoot()); this.b = b; }
        void bind(WatchlistStockItem it) {
            try {
                b.tvWlName.setText(!it.name.isBlank() ? it.name : it.code);
                b.tvWlCode.setText(it.getDisplayCode()); b.tvWlBoard.setText(it.board.labelZh);
                b.tvWlPrice.setText(MarketFormat.price(it.price)); b.tvWlChange.setText(MarketFormat.pctWithArrow(it.changePercent));
                if (palette != null) { int c = palette.forChange(it.changePercent); b.tvWlPrice.setTextColor(c); b.tvWlChange.setTextColor(c); }
                b.getRoot().setOnClickListener(v -> onClick.accept(it));
                b.btnWlRemove.setOnClickListener(v -> onRemove.accept(it));
                b.btnWlRemove.setContentDescription(b.getRoot().getContext().getString(R.string.stock_watchlist_remove_desc));
            } catch (Throwable t) { Timber.e(t, "watchlist row bind failed: %s", it.symbol); }
        }
    }
}
