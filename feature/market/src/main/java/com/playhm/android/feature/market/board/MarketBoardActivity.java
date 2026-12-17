package com.playhm.android.feature.market.board;

import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import androidx.recyclerview.widget.ListAdapter;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.model.market.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.view.*;
import com.playhm.android.core.ui.view.market.*;
import com.playhm.android.feature.market.*;
import com.playhm.android.feature.market.databinding.*;
import com.playhm.android.feature.market.detail.*;
import com.playhm.android.feature.market.search.SymbolBridge;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;
import java.util.function.Consumer;
import javax.inject.Inject;

@AndroidEntryPoint
public class MarketBoardActivity extends AppCompatActivity {
    @NonNull public static Intent createIntent(@NonNull Context c, @NonNull String moduleKey) {
        return new Intent(c, MarketBoardActivity.class).putExtra(MarketExtras.EXTRA_MODULE_KEY, moduleKey);
    }
    @Inject SettingsRepository settingsRepository;
    @Inject PlayHmExecutors executors;
    private ActivityMarketBoardBinding b;
    private MarketBoardViewModel vm;
    private PageStateController sc;
    private QuoteRowAdapter qAdapter;
    private SectorRowAdapter sAdapter;
    @Nullable private Subscription segSub;
    private QuotePalette palette = QuotePalette.defaults();
    private QuoteColorScheme scheme = QuoteColorScheme.RED_UP;

    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        scheme = st.quoteColorScheme; palette = QuoteColors.from(this, scheme);
        b = ActivityMarketBoardBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorMarketBoard.setSkin(st.skin);
        vm = new ViewModelProvider(this).get(MarketBoardViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutMarketBoardRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        b.btnMarketBoardBack.setOnClickListener(v -> finish());
        b.btnMarketBoardColorScheme.setOnClickListener(v -> toggleScheme());
        b.swipeMarketBoard.setColorSchemeColors(PlayHmThemeManager.resolveAttrColor(this, R.attr.palAccent));
        String pt = vm.getSectorPageTitle(); b.tvMarketBoardTitle.setText(pt != null ? pt : MarketStrings.label(this, vm.module));
        sc = new PageStateController(b.stateMarketBoard); sc.hide();
        qAdapter = new QuoteRowAdapter(palette, r -> startActivity(StockDetailActivity.createIntent(this, SymbolBridge.secIdToSymbol(r.secId), r.name)));
        sAdapter = new SectorRowAdapter(palette, this::openSector);
        b.rvMarketBoard.setLayoutManager(new LinearLayoutManager(this)); b.rvMarketBoard.setAdapter(qAdapter);
        b.swipeMarketBoard.setOnRefreshListener(() -> {
            if (vm.isSectorDetail()) vm.refreshConstituents(); else if (vm.module == MarketModule.BOARD) vm.refreshSectors();
            else if (vm.hasSegments()) vm.refreshSegment(vm.selectedSegment.getValue()); else vm.refreshSingle();
        });
        UiExtensions.attachInfiniteScrollListener(b.rvMarketBoard, 6, () -> {
            if (!vm.isSectorDetail() && vm.module == MarketModule.BOARD) return;
            if (vm.isSectorDetail()) vm.loadMoreConstituents(); else if (vm.hasSegments()) vm.loadMoreSegment(vm.selectedSegment.getValue()); else vm.loadMoreSingle();
        });
        b.tabsMarketBoardSegments.setVisibility(vm.hasSegments() ? View.VISIBLE : View.GONE);
        if (vm.hasSegments()) {
            List<SegmentedTabsView.Segment<BoardSegment>> segs = new ArrayList<>();
            for (BoardSegment sg : vm.segments) segs.add(new SegmentedTabsView.Segment<>(sg, MarketStrings.label(this, sg)));
            b.tabsMarketBoardSegments.setSegments(segs, vm.selectedSegment.getValue(), vm::selectSegment);
        }
        boolean isBoard = vm.module == MarketModule.BOARD && !vm.isSectorDetail();
        b.tabsMarketBoardSectors.setVisibility(isBoard ? View.VISIBLE : View.GONE);
        if (isBoard) {
            List<SegmentedTabsView.Segment<SectorKind>> ks = new ArrayList<>();
            for (SectorKind k : SectorKind.values()) ks.add(new SegmentedTabsView.Segment<>(k, MarketStrings.label(this, k)));
            b.tabsMarketBoardSectors.setSegments(ks, SectorKind.INDUSTRY, k -> { vm.selectSectorKind(k); buildSortChips(); });
        }
        buildSortChips();
        UiExtensions.observe(this, vm.indexSnapshot, this::renderIndex);
        if (isBoard) {
            b.rvMarketBoard.setAdapter(sAdapter);
            b.tvMarketBoardPriceHeader.setText(R.string.market_col_change);
            b.tvMarketBoardChangeHeader.setText(R.string.market_col_updown);
            b.tvMarketBoardExtraHeader.setText(R.string.market_col_amount);
            b.treemapMarketSectors.setVisibility(View.VISIBLE); b.treemapMarketSectors.onSectorClick = this::openSector;
            UiExtensions.observe(this, vm.sectorState, u -> {
                b.swipeMarketBoard.setRefreshing(false); sAdapter.palette = palette; sAdapter.submitList(u.rows);
                b.treemapMarketSectors.setData(u.rows, palette);
                if (u.isLoading && u.rows.isEmpty()) { b.swipeMarketBoard.setVisibility(View.GONE); sc.showLoading(); }
                else if (u.error != null && u.rows.isEmpty()) { b.swipeMarketBoard.setVisibility(View.GONE); sc.showError(u.error, vm::refreshSectors); }
                else { b.swipeMarketBoard.setVisibility(View.VISIBLE); sc.hide(); }
            });
        } else if (vm.hasSegments()) {
            UiExtensions.observe(this, vm.selectedSegment, sg -> {
                b.tabsMarketBoardSegments.selectKey(sg, true);
                if (segSub != null) segSub.close();
                segSub = UiExtensions.observe(this, vm.segmentState(sg), u -> { renderList(u); buildSortChips(); });
            });
        } else {
            UiExtensions.observe(this, vm.singleState, u -> { renderList(u); buildSortChips(); });
        }
    }

    private void buildSortChips() {
        b.rowMarketBoardSorts.removeAllViews();
        if (vm.module == MarketModule.BOARD && !vm.isSectorDetail()) { b.scrollMarketBoardSorts.setVisibility(View.GONE); return; }
        b.scrollMarketBoardSorts.setVisibility(View.VISIBLE);
        BoardListState cur = vm.hasSegments() ? vm.currentSegmentState().getValue() : vm.singleState.getValue();
        for (MarketSort sort : MarketSort.values()) {
            boolean sel = sort == cur.sort;
            TextView tv = new TextView(this); String l = MarketStrings.label(this, sort);
            tv.setText(sel ? l + (cur.desc ? " ↓" : " ↑") : l); tv.setTextSize(12); tv.setGravity(Gravity.CENTER);
            tv.setPadding(UiExtensions.dp(this, 12), UiExtensions.dp(this, 6), UiExtensions.dp(this, 12), UiExtensions.dp(this, 6));
            tv.setTextColor(sel ? 0xFFFFFFFF : PlayHmThemeManager.resolveAttrColor(this, R.attr.palTextSecondary));
            tv.setBackgroundResource(R.drawable.bg_quote_chip); tv.setSelected(sel);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(UiExtensions.dp(this, 8)); tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> {
                if (vm.hasSegments()) vm.setSegmentSort(vm.selectedSegment.getValue(), sort);
                else if (vm.isSectorDetail()) vm.setConstituentSort(sort); else vm.setSingleSort(sort);
                buildSortChips();
            });
            b.rowMarketBoardSorts.addView(tv);
        }
    }
    private void renderList(BoardListState u) {
        qAdapter.palette = palette; qAdapter.submitList(u.rows); b.swipeMarketBoard.setRefreshing(u.isRefreshing);
        b.tvMarketBoardExtraHeader.setText(R.string.market_col_amount);
        if (u.isLoading && u.rows.isEmpty()) { b.swipeMarketBoard.setVisibility(View.GONE); sc.showLoading(); }
        else if (u.error != null && u.rows.isEmpty()) { b.swipeMarketBoard.setVisibility(View.GONE); sc.showError(u.error, vm::retryModule); }
        else if (u.rows.isEmpty() && !u.isLoading) { b.swipeMarketBoard.setVisibility(View.GONE); sc.showEmpty(getString(R.string.market_empty_list)); }
        else { b.swipeMarketBoard.setVisibility(View.VISIBLE); sc.hide(); }
    }
    private void renderIndex(@Nullable IndexQuote q) {
        b.cardMarketBoardIndex.setVisibility(q != null && !vm.isSectorDetail() ? View.VISIBLE : View.GONE); if (q == null) return;
        b.tvMarketBoardIndexName.setText(q.name); b.tvMarketBoardIndexPrice.setText(MarketFormat.index(q.price));
        int col = palette.forChange(q.changePct); b.tvMarketBoardIndexPrice.setTextColor(col);
        b.tvMarketBoardIndexChange.setText(MarketFormat.delta(q.changeAmount) + "   " + MarketFormat.pct(q.changePct)); b.tvMarketBoardIndexChange.setTextColor(col);
    }
    private void openSector(SectorRow s) {
        startActivity(StockQuoteDetailActivity.createIntent(this, s.secId, s.name).putExtra(MarketExtras.EXTRA_SECTOR_CODE, s.code).putExtra(MarketExtras.EXTRA_SECTOR_NAME, s.name));
    }
    private void toggleScheme() {
        scheme = scheme == QuoteColorScheme.RED_UP ? QuoteColorScheme.GREEN_UP : QuoteColorScheme.RED_UP;
        palette = QuoteColors.from(this, scheme); QuoteColorScheme scCopy = scheme;
        executors.io.execute(() -> settingsRepository.setQuoteColorScheme(scCopy));
        qAdapter.palette = palette; sAdapter.palette = palette; qAdapter.notifyDataSetChanged(); sAdapter.notifyDataSetChanged();
        renderIndex(vm.indexSnapshot.getValue());
    }
    @Override protected void onDestroy() { if (segSub != null) segSub.close(); super.onDestroy(); }

    public static final class QuoteRowAdapter extends ListAdapter<QuoteRow, QuoteRowAdapter.VH> {
        private static final DiffUtil.ItemCallback<QuoteRow> DIFF = new DiffUtil.ItemCallback<>() {
            @Override public boolean areItemsTheSame(@NonNull QuoteRow a, @NonNull QuoteRow b) { return a.secId.equals(b.secId); }
            @Override public boolean areContentsTheSame(@NonNull QuoteRow a, @NonNull QuoteRow b) { return a.equals(b); }
        };
        public QuotePalette palette; private final Consumer<QuoteRow> onClick;
        public QuoteRowAdapter(QuotePalette p, Consumer<QuoteRow> c) { super(DIFF); palette = p; onClick = c; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) { return new VH(ItemMarketQuoteRowBinding.inflate(LayoutInflater.from(p.getContext()), p, false)); }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            QuoteRow r = getItem(pos); Context c = h.b.getRoot().getContext();
            h.b.tvQuoteName.setText(r.name); h.b.tvQuoteCode.setText(r.code);
            h.b.tvQuotePrice.setText(MarketFormat.price(r.price)); h.b.tvQuotePrice.setTextColor(palette.forChange(r.changePct));
            h.b.tvQuoteChange.setText(MarketFormat.pctWithArrow(r.changePct)); h.b.tvQuoteChange.setTextColor(palette.forChange(r.changePct));
            h.b.tvQuoteExtra.setText(MarketFormat.amount(r.amountYuan) + (r.turnoverPct != null ? "  " + MarketFormat.plainPct(r.turnoverPct) : ""));
            StringBuilder sub = new StringBuilder();
            if (r.volumeRatio != null) sub.append(c.getString(R.string.market_row_volume_ratio, String.format(Locale.CHINA, "%.2f", r.volumeRatio)));
            if (r.amplitudePct != null) { if (sub.length()>0) sub.append("  "); sub.append(c.getString(R.string.market_row_amplitude, MarketFormat.plainPct(r.amplitudePct))); }
            h.b.tvQuoteExtraSub.setVisibility(sub.length()>0 ? View.VISIBLE : View.GONE); h.b.tvQuoteExtraSub.setText(sub.toString());
            h.b.tvQuoteTag.setVisibility(!r.tags.isEmpty() ? View.VISIBLE : View.GONE); h.b.tvQuoteTag.setText(!r.tags.isEmpty() ? r.tags.get(0) : "");
            h.b.getRoot().setOnClickListener(v -> onClick.accept(r));
        }
        static final class VH extends RecyclerView.ViewHolder { final ItemMarketQuoteRowBinding b; VH(ItemMarketQuoteRowBinding b) { super(b.getRoot()); this.b = b; } }
    }

    public static final class SectorRowAdapter extends ListAdapter<SectorRow, SectorRowAdapter.VH> {
        private static final DiffUtil.ItemCallback<SectorRow> DIFF = new DiffUtil.ItemCallback<>() {
            @Override public boolean areItemsTheSame(@NonNull SectorRow a, @NonNull SectorRow b) { return a.secId.equals(b.secId); }
            @Override public boolean areContentsTheSame(@NonNull SectorRow a, @NonNull SectorRow b) { return a.equals(b); }
        };
        public QuotePalette palette; private final Consumer<SectorRow> onClick;
        public SectorRowAdapter(QuotePalette p, Consumer<SectorRow> c) { super(DIFF); palette = p; onClick = c; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) { return new VH(ItemMarketQuoteRowBinding.inflate(LayoutInflater.from(p.getContext()), p, false)); }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            SectorRow r = getItem(pos); Context c = h.b.getRoot().getContext();
            h.b.tvQuoteName.setText(r.name);
            h.b.tvQuoteCode.setText(r.code + (r.leaderName != null ? "  " + c.getString(R.string.market_sector_leader) + " " + r.leaderName : ""));
            h.b.tvQuotePrice.setText(MarketFormat.pct(r.changePct)); h.b.tvQuotePrice.setTextColor(palette.forChange(r.changePct));
            h.b.tvQuoteChange.setText(r.upCount != null && r.downCount != null ? "↑" + r.upCount + " ↓" + r.downCount : "");
            h.b.tvQuoteChange.setTextColor(PlayHmThemeManager.resolveAttrColor(c, R.attr.palTextSecondary));
            h.b.tvQuoteExtra.setText(MarketFormat.amount(r.amountYuan) + (r.fundFlowYuan != null ? "  " + c.getString(R.string.market_sector_fund_flow) + " " + MarketFormat.signedAmount(r.fundFlowYuan) : ""));
            h.b.tvQuoteExtra.setTextColor((r.fundFlowYuan != null ? r.fundFlowYuan : 0.0) >= 0 ? palette.up : palette.down);
            h.b.tvQuoteExtraSub.setVisibility(View.GONE); h.b.tvQuoteTag.setVisibility(View.GONE);
            h.b.getRoot().setOnClickListener(v -> onClick.accept(r));
        }
        static final class VH extends RecyclerView.ViewHolder { final ItemMarketQuoteRowBinding b; VH(ItemMarketQuoteRowBinding b) { super(b.getRoot()); this.b = b; } }
    }
}
