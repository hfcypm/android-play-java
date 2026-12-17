package com.playhm.android.feature.market.detail;

import android.content.*;
import android.graphics.Typeface;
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
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.model.market.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.view.*;
import com.playhm.android.core.ui.view.market.*;
import com.playhm.android.feature.market.*;
import com.playhm.android.feature.market.board.MarketBoardActivity;
import com.playhm.android.feature.market.databinding.ActivityQuoteDetailBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.inject.Inject;

@AndroidEntryPoint
public class StockQuoteDetailActivity extends AppCompatActivity {
    @NonNull public static Intent createIntent(@NonNull Context c, @NonNull String secId, @NonNull String name) {
        return new Intent(c, StockQuoteDetailActivity.class).putExtra(MarketExtras.EXTRA_SEC_ID, secId).putExtra(MarketExtras.EXTRA_SEC_NAME, name);
    }
    @Inject SettingsRepository settingsRepository;
    @Inject PlayHmExecutors executors;
    private ActivityQuoteDetailBinding b;
    private QuoteDetailViewModel vm;
    private PageStateController sc;
    private QuotePalette palette = QuotePalette.defaults();
    private QuoteColorScheme scheme = QuoteColorScheme.RED_UP;

    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        scheme = st.quoteColorScheme; palette = QuoteColors.from(this, scheme);
        b = ActivityQuoteDetailBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorQuoteDetail.setSkin(st.skin);
        vm = new ViewModelProvider(this).get(QuoteDetailViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutQuoteDetailRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        b.btnQuoteDetailBack.setOnClickListener(v -> finish());
        b.btnQuoteDetailRefresh.setOnClickListener(v -> { vm.loadSnapshot(true); vm.loadChart(true); });
        b.btnQuoteDetailColorScheme.setOnClickListener(v -> toggleScheme());
        b.btnQuoteDetailWatchlist.setOnClickListener(v -> vm.toggleWatchlist());
        b.btnQuoteDetailConstituents.setOnClickListener(v -> {
            QuoteDetailUiState u = vm.uiState.getValue();
            startActivity(MarketBoardActivity.createIntent(this, MarketModule.BOARD.key).putExtra(MarketExtras.EXTRA_SECTOR_CODE, u.code).putExtra(MarketExtras.EXTRA_SECTOR_NAME, u.name));
        });
        sc = new PageStateController(b.stateQuoteDetail); sc.hide();
        List<SegmentedTabsView.Segment<ChartMode>> cm = new ArrayList<>();
        for (ChartMode m : ChartMode.values()) cm.add(new SegmentedTabsView.Segment<>(m, MarketStrings.label(this, m)));
        b.tabsQuoteChartMode.setSegments(cm, ChartMode.MINUTE, vm::selectChartMode);
        List<DetailTab> tabs = vm.getAvailableTabs();
        b.tabsQuoteDetailDepth.setVisibility(tabs.size() > 1 ? View.VISIBLE : View.GONE);
        List<SegmentedTabsView.Segment<DetailTab>> dt = new ArrayList<>();
        for (DetailTab t : tabs) dt.add(new SegmentedTabsView.Segment<>(t, getString(t.titleRes)));
        b.tabsQuoteDetailDepth.setSegments(dt, DetailTab.CHART, t -> { vm.selectTab(t); b.scrollQuoteDetail.smoothScrollTo(0, b.cardQuoteChart.getTop()); });
        b.viewQuoteMinute.onCursorChanged = (pt, idx) -> b.tvQuoteChartCursor.setText(pt == null || idx < 0 ? "" :
            getString(R.string.market_cursor_minute, pt.time, MarketFormat.price(pt.price), MarketFormat.price(pt.avgPrice), MarketFormat.hands(pt.volumeHand)));
        b.viewQuoteKline.onCursorChanged = (cd, idx) -> b.tvQuoteChartCursor.setText(cd == null || idx < 0 ? "" :
            getString(R.string.market_cursor_candle, cd.date, MarketFormat.price(cd.open), MarketFormat.price(cd.high), MarketFormat.price(cd.low), MarketFormat.price(cd.close), MarketFormat.hands(cd.volumeHand)));
        UiExtensions.observe(this, vm.uiState, this::render);
        vm.loadStockSectors();
    }

    private void render(QuoteDetailUiState st) {
        b.tvQuoteDetailTitle.setText(st.name.isBlank() ? st.code : st.name + " " + st.code);
        b.btnQuoteDetailConstituents.setVisibility(st.isBoard ? View.VISIBLE : View.GONE);
        b.btnQuoteDetailWatchlist.setVisibility(!st.isBoard ? View.VISIBLE : View.GONE);
        if (!st.isBoard) b.btnQuoteDetailWatchlist.setColorFilter(st.isInWatchlist ? palette.accentLine : palette.textSecondary);
        if (st.snapshotError != null && st.snapshot == null) { sc.showError(st.snapshotError, () -> vm.loadSnapshot(true)); b.scrollQuoteDetail.setVisibility(View.GONE); }
        else { sc.hide(); b.scrollQuoteDetail.setVisibility(View.VISIBLE); }
        if (st.snapshot != null) renderSnap(st.snapshot);
        b.viewQuoteMinute.setVisibility(st.chartMode.isMinuteFamily() ? View.VISIBLE : View.GONE);
        b.viewQuoteKline.setVisibility(st.chartMode == ChartMode.KLINE ? View.VISIBLE : View.GONE);
        b.scrollQuotePeriods.setVisibility(st.chartMode == ChartMode.KLINE ? View.VISIBLE : View.GONE);
        b.tabsQuoteChartMode.selectKey(st.chartMode, false);
        if (st.chartMode.isMinuteFamily() && st.minute != null) {
            double rp = 1.0; if (st.minute.prevClose != null && st.minute.prevClose > 0) {
                double mx = 0; for (MinutePoint p : st.minute.points) if (p.price != null) mx = Math.max(mx, Math.abs(p.price - st.minute.prevClose));
                rp = Math.max(.2, Math.min(12.0, mx / st.minute.prevClose * 125.0));
            }
            b.viewQuoteMinute.setData(st.minute, palette, rp);
        } else if (st.chartMode == ChartMode.KLINE) {
            if (st.candles != null) b.viewQuoteKline.setData(st.candles, palette);
            buildPeriods(st.period, st.adjust);
        }
        List<DetailTab> tabs = vm.getAvailableTabs();
        b.cardQuoteOrderBook.setVisibility(st.selectedTab == DetailTab.ORDER_BOOK && !st.isBoard ? View.VISIBLE : View.GONE);
        b.cardQuoteTicks.setVisibility(st.selectedTab == DetailTab.TICKS && !st.isBoard ? View.VISIBLE : View.GONE);
        b.cardQuoteFundFlow.setVisibility(st.selectedTab == DetailTab.FUND_FLOW && tabs.contains(DetailTab.FUND_FLOW) ? View.VISIBLE : View.GONE);
        b.cardQuoteBillboard.setVisibility(st.selectedTab == DetailTab.DEPTH && tabs.contains(DetailTab.DEPTH) ? View.VISIBLE : View.GONE);
        b.cardQuoteMargin.setVisibility(st.selectedTab == DetailTab.MARGIN && tabs.contains(DetailTab.MARGIN) ? View.VISIBLE : View.GONE);
        b.tvQuoteDepthLoading.setVisibility(st.depthLoading ? View.VISIBLE : View.GONE);
        if (st.orderBook != null) renderBook(st.orderBook);
        renderTicks(st.ticks);
        if (st.fundFlow != null) {
            b.viewQuoteFundFlow.setData(st.fundFlow, palette);
            b.tvQuoteFundFlowSummary.setText(getString(R.string.market_fund_flow_summary, MarketFormat.signedAmount(st.fundFlow.mainYuan), MarketFormat.signedAmount(st.fundFlow.main5dYuan), MarketFormat.signedAmount(st.fundFlow.main10dYuan)));
        }
        b.listQuoteBillboards.removeAllViews(); b.listQuoteBlockTrades.removeAllViews();
        for (int i = 0; i < Math.min(5, st.billboards.size()); i++) { BillboardEntry e = st.billboards.get(i); b.listQuoteBillboards.addView(simpleRow(e.name + " " + e.code, e.reason != null ? e.reason : "", MarketFormat.signedAmount(e.netBuyYuan), palette.forChange(e.netBuyYuan))); }
        for (int i = 0; i < Math.min(5, st.blockTrades.size()); i++) { BlockTradeEntry e = st.blockTrades.get(i); b.listQuoteBlockTrades.addView(simpleRow(e.name + " " + e.code, getString(R.string.market_block_trade_line, e.date, MarketFormat.price(e.dealPrice), MarketFormat.pct(e.premiumPct)), MarketFormat.amount(e.amountYuan), palette.forChange(e.premiumPct))); }
        b.listQuoteMargin.removeAllViews();
        if (st.margin != null && st.margin.getLatest() != null) {
            MarginDay lt = st.margin.getLatest();
            b.tvQuoteMarginLatest.setText(getString(R.string.market_margin_latest, lt.date, MarketFormat.amount(lt.financingBalanceYuan), MarketFormat.amount(lt.securitiesBalanceYuan)));
            for (int i = 0; i < Math.min(6, st.margin.days.size()); i++) { MarginDay d = st.margin.days.get(i); b.listQuoteMargin.addView(simpleRow(d.date, getString(R.string.market_margin_buy_repay, MarketFormat.amount(d.financingBuyYuan), MarketFormat.amount(d.financingRepayYuan)), MarketFormat.amount(d.getTotalBalanceYuan()), attr(R.attr.palTextPrimary))); }
        }
        b.tvQuoteSectorsTitle.setVisibility(!st.sectors.isEmpty() && !st.isBoard ? View.VISIBLE : View.GONE);
        b.listQuoteSectors.removeAllViews();
        LinearLayout row = null;
        for (int i = 0; i < Math.min(10, st.sectors.size()); i++) {
            SectorRow sr = st.sectors.get(i);
            if (row == null || row.getChildCount() >= 3) { row = new LinearLayout(this); b.listQuoteSectors.addView(row); }
            TextView tv = chip(sr.name + " " + MarketFormat.pct(sr.changePct), false, true, () -> startActivity(MarketBoardActivity.createIntent(this, "board").putExtra(MarketExtras.EXTRA_SECTOR_CODE, sr.code).putExtra(MarketExtras.EXTRA_SECTOR_NAME, sr.name)));
            tv.setTextColor(palette.forChange(sr.changePct)); row.addView(tv);
        }
    }

    private void renderSnap(QuoteSnapshot s) {
        int col = palette.forChange(s.changePct);
        b.tvQuoteDetailPrice.setText(MarketFormat.price(s.price)); b.tvQuoteDetailPrice.setTextColor(col);
        b.tvQuoteDetailChange.setText(MarketFormat.delta(s.changeAmount) + "   " + MarketFormat.pctWithArrow(s.changePct)); b.tvQuoteDetailChange.setTextColor(col);
        String ts = s.updatedAtMillis > 0 ? new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date(s.updatedAtMillis)) : "--";
        b.tvQuoteDetailStatus.setText(getString(R.string.market_quote_status, ts, getString(s.isSuspended ? R.string.market_suspended : R.string.market_trading)));
        b.gridQuoteDetailMetrics.removeAllViews();
        String[][] ms = {
            {getString(R.string.market_metric_open), MarketFormat.price(s.open)}, {getString(R.string.market_metric_high), MarketFormat.price(s.high)},
            {getString(R.string.market_metric_low), MarketFormat.price(s.low)}, {getString(R.string.market_metric_prev_close), MarketFormat.price(s.prevClose)},
            {getString(R.string.market_metric_volume), MarketFormat.hands(s.volumeHand)}, {getString(R.string.market_metric_amount), MarketFormat.amount(s.amountYuan)},
            {getString(R.string.market_metric_turnover), MarketFormat.plainPct(s.turnoverPct)}, {getString(R.string.market_metric_amplitude), MarketFormat.plainPct(s.amplitudePct)},
            {getString(R.string.market_metric_volume_ratio), s.volumeRatio != null ? String.format(Locale.CHINA, "%.2f", s.volumeRatio) : "--"},
            {getString(R.string.market_metric_pe), s.peTtm != null ? String.format(Locale.CHINA, "%.2f", s.peTtm) : "--"},
            {getString(R.string.market_metric_pb), s.pb != null ? String.format(Locale.CHINA, "%.2f", s.pb) : "--"},
            {getString(R.string.market_metric_market_cap), MarketFormat.amount(s.totalMarketCapYuan)},
            {getString(R.string.market_metric_float_cap), MarketFormat.amount(s.floatMarketCapYuan)},
            {getString(R.string.market_metric_limit_up), MarketFormat.price(s.limitUp)}, {getString(R.string.market_metric_limit_down), MarketFormat.price(s.limitDown)}
        };
        for (String[] kv : ms) {
            LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(); lp.width = 0; lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); lp.setMargins(0, dp(4), 0, dp(4)); c.setLayoutParams(lp);
            TextView l = new TextView(this); l.setText(kv[0]); l.setTextSize(10.5f); l.setTextColor(attr(R.attr.palTextTertiary)); c.addView(l);
            TextView v = new TextView(this); v.setText(kv[1]); v.setTextSize(12.5f); v.setTextColor(attr(R.attr.palTextPrimary)); c.addView(v);
            b.gridQuoteDetailMetrics.addView(c);
        }
    }
    private void buildPeriods(KPeriod p, Adjust a) {
        String sig = p.name() + "|" + a.name(); if (sig.equals(b.rowQuotePeriods.getTag())) return;
        b.rowQuotePeriods.setTag(sig); b.rowQuotePeriods.removeAllViews();
        for (KPeriod o : KPeriod.values()) b.rowQuotePeriods.addView(chip(MarketStrings.label(this, o), o == p, true, () -> vm.selectPeriod(o)));
        b.rowQuotePeriods.addView(chip("|", false, false, null));
        for (Adjust o : Adjust.values()) b.rowQuotePeriods.addView(chip(MarketStrings.label(this, o), o == a, true, () -> vm.selectAdjust(o)));
    }
    private TextView chip(String t, boolean sel, boolean en, @Nullable Runnable r) {
        TextView tv = new TextView(this); tv.setText(t); tv.setTextSize(11); tv.setGravity(Gravity.CENTER); tv.setPadding(dp(10),dp(5),dp(10),dp(5));
        tv.setSelected(sel); tv.setEnabled(en); tv.setTextColor(!en ? attr(R.attr.palTextTertiary) : (sel ? 0xFFFFFFFF : attr(R.attr.palTextSecondary)));
        if (en) { tv.setBackgroundResource(R.drawable.bg_quote_chip); if (r != null) tv.setOnClickListener(v -> r.run()); }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMarginEnd(dp(6)); tv.setLayoutParams(lp); return tv;
    }
    private void renderBook(OrderBook bk) {
        b.listQuoteAsks.removeAllViews(); b.listQuoteBids.removeAllViews();
        for (OrderBookLevel l : bk.asks) b.listQuoteAsks.addView(bookRow(l));
        for (OrderBookLevel l : bk.bids) b.listQuoteBids.addView(bookRow(l));
        Double r = bk.getCommissionRatioPct();
        b.tvQuoteOrderBookRatio.setText(r == null ? "--" : getString(R.string.market_commission_ratio, r));
        b.tvQuoteOrderBookRatio.setTextColor(palette.forChange(r));
    }
    private View bookRow(OrderBookLevel l) {
        LinearLayout r = new LinearLayout(this); r.setPadding(0,dp(2),0,dp(2));
        TextView a = new TextView(this); a.setText(l.label); a.setTextSize(11.5f); a.setTextColor(attr(R.attr.palTextSecondary)); a.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView p = new TextView(this); p.setText(MarketFormat.price(l.price)); p.setTextSize(12.5f); p.setTextColor(attr(R.attr.palTextPrimary)); p.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = new TextView(this); v.setText(MarketFormat.hands(l.volumeHand)); v.setTextSize(12f); v.setGravity(Gravity.END); v.setTextColor(attr(R.attr.palTextPrimary)); v.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(a); r.addView(p); r.addView(v); return r;
    }
    private void renderTicks(List<Tick> ts) {
        b.listQuoteTicks.removeAllViews();
        for (int i = 0; i < Math.min(20, ts.size()); i++) {
            Tick tk = ts.get(i); int col = tk.side == TickSide.BUY ? palette.up : (tk.side == TickSide.SELL ? palette.down : palette.flat);
            LinearLayout r = new LinearLayout(this); r.setPadding(0,dp(2),0,dp(2));
            TextView a = new TextView(this); a.setText(tk.time); a.setTextSize(11); a.setTextColor(attr(R.attr.palTextTertiary)); a.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView p = new TextView(this); p.setText(MarketFormat.price(tk.price)); p.setTextSize(12); p.setTextColor(col); p.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            String sd = tk.side == TickSide.BUY ? getString(R.string.market_tick_buy) : (tk.side == TickSide.SELL ? getString(R.string.market_tick_sell) : "—");
            TextView v = new TextView(this); v.setText(sd + " " + MarketFormat.hands(tk.volumeHand)); v.setTextSize(11.5f); v.setGravity(Gravity.END); v.setTextColor(col); v.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(a); r.addView(p); r.addView(v); b.listQuoteTicks.addView(r);
        }
    }
    private View simpleRow(String t, String sub, String val, int vc) {
        LinearLayout r = new LinearLayout(this); r.setPadding(0,dp(4),0,dp(4));
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tt = new TextView(this); tt.setText(t); tt.setTextSize(12); tt.setTextColor(attr(R.attr.palTextPrimary)); c.addView(tt);
        if (!sub.isBlank()) { TextView st = new TextView(this); st.setText(sub); st.setTextSize(10.5f); st.setTextColor(attr(R.attr.palTextTertiary)); c.addView(st); }
        TextView vt = new TextView(this); vt.setText(val); vt.setTextSize(12); vt.setTypeface(null, Typeface.BOLD); vt.setTextColor(vc);
        r.addView(c); r.addView(vt); return r;
    }
    private void toggleScheme() {
        scheme = scheme == QuoteColorScheme.RED_UP ? QuoteColorScheme.GREEN_UP : QuoteColorScheme.RED_UP;
        palette = QuoteColors.from(this, scheme); QuoteColorScheme scCopy = scheme;
        executors.io.execute(() -> settingsRepository.setQuoteColorScheme(scCopy));
        render(vm.uiState.getValue());
    }
    @Override protected void onStart() { super.onStart(); if (b != null) vm.startPolling(); }
    @Override protected void onStop() { vm.stopPolling(); super.onStop(); }
    private int dp(int v) { return UiExtensions.dp(this, v); }
    private int attr(int r) { return PlayHmThemeManager.resolveAttrColor(this, r); }
}
