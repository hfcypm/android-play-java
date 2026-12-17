package com.playhm.android.feature.market.search;

import android.content.Context;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.*;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.model.StockSearchCandidate;
import com.playhm.android.core.model.market.MarketFormat;
import com.playhm.android.core.ui.view.market.QuotePalette;
import com.playhm.android.feature.market.databinding.ItemMarketSearchRowBinding;
import java.util.*;
import java.util.function.Consumer;

public final class MarketSearchAdapter extends ListAdapter<StockSearchCandidate, MarketSearchAdapter.VH> {
    private static final String PAYLOAD = "watched";
    private static final DiffUtil.ItemCallback<StockSearchCandidate> DIFF = new DiffUtil.ItemCallback<>() {
        @Override public boolean areItemsTheSame(@NonNull StockSearchCandidate a, @NonNull StockSearchCandidate b) { return a.symbol.equals(b.symbol); }
        @Override public boolean areContentsTheSame(@NonNull StockSearchCandidate a, @NonNull StockSearchCandidate b) { return a.equals(b); }
    };
    private final Consumer<StockSearchCandidate> onClick, onToggle;
    @Nullable private QuotePalette palette;
    private Set<String> watched = Set.of();

    public MarketSearchAdapter(@NonNull Consumer<StockSearchCandidate> onClick, @NonNull Consumer<StockSearchCandidate> onToggle) {
        super(DIFF); this.onClick = onClick; this.onToggle = onToggle;
    }
    public void setPalette(@Nullable QuotePalette p) { palette = p; notifyDataSetChanged(); }
    public void updateWatchedSymbols(@NonNull Set<String> s) { if (s.equals(watched)) return; watched = s; notifyItemRangeChanged(0, getItemCount(), PAYLOAD); }
    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) { return new VH(ItemMarketSearchRowBinding.inflate(LayoutInflater.from(p.getContext()), p, false)); }
    @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.bind(getItem(pos)); }
    @Override public void onBindViewHolder(@NonNull VH h, int pos, @NonNull List<Object> pl) {
        if (!pl.isEmpty() && PAYLOAD.equals(pl.get(0))) h.renderWatched(getItem(pos)); else super.onBindViewHolder(h, pos, pl);
    }

    final class VH extends RecyclerView.ViewHolder {
        final ItemMarketSearchRowBinding b;
        VH(ItemMarketSearchRowBinding b) { super(b.getRoot()); this.b = b; }
        void bind(StockSearchCandidate it) {
            b.tvSearchName.setText(!it.name.isBlank() ? it.name : it.code);
            b.tvSearchBoard.setText(it.board.labelZh); b.tvSearchCode.setText(it.getDisplayCode());
            b.tvSearchPrice.setText(MarketFormat.price(it.price)); b.tvSearchPct.setText(MarketFormat.pctWithArrow(it.changePercent));
            if (palette != null) {
                b.tvSearchPct.setTextColor(palette.forChange(it.changePercent)); b.tvSearchPrice.setTextColor(palette.textPrimary);
            }
            renderWatched(it);
            b.getRoot().setOnClickListener(v -> onClick.accept(it));
            b.btnSearchToggle.setOnClickListener(v -> onToggle.accept(it));
        }
        void renderWatched(StockSearchCandidate it) {
            Context c = b.getRoot().getContext(); boolean w = watched.contains(it.symbol.toLowerCase(Locale.ROOT));
            b.btnSearchToggle.setText(w ? "✓" : "+");
            b.btnSearchToggle.setTextColor(palette != null ? (w ? palette.accentLine : palette.textSecondary) : ContextCompat.getColor(c, android.R.color.darker_gray));
            b.btnSearchToggle.setContentDescription(c.getString(w ? R.string.stock_watchlist_added : R.string.stock_watchlist_add));
        }
    }
}
