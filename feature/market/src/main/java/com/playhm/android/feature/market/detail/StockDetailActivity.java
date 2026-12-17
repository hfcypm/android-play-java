package com.playhm.android.feature.market.detail;

import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.*;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.lifecycle.ViewModelProvider;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.view.market.*;
import com.playhm.android.feature.market.databinding.ActivityStockDetailBinding;
import com.playhm.android.feature.market.search.MarketSearchActivity;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;
import javax.inject.Inject;

@AndroidEntryPoint
public class StockDetailActivity extends AppCompatActivity {
    public static final String EXTRA_SYMBOL = "extra_stock_symbol", EXTRA_NAME = "extra_stock_name";
    private static final String[] CN = {"一","二","三","四","五"};
    @NonNull public static Intent createIntent(@NonNull Context c, @NonNull String symbol, @NonNull String name) {
        return new Intent(c, StockDetailActivity.class).putExtra(EXTRA_SYMBOL, symbol).putExtra(EXTRA_NAME, name);
    }

    @Inject SettingsRepository settingsRepository;
    private ActivityStockDetailBinding b;
    private StockDetailViewModel vm;
    private QuotePalette pal = QuotePalette.defaults();
    @Nullable private StockChartPeriod lastPeriod;
    @Nullable private Object lastRef;

    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        pal = QuoteColors.from(this, st.quoteColorScheme);
        b = ActivityStockDetailBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorStockDetail.setSkin(st.skin);
        vm = new ViewModelProvider(this).get(StockDetailViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutStockDetailRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        int accent = PlayHmThemeManager.resolveAttrColor(this, R.attr.palAccent);
        b.swipeRefreshStockDetail.setColorSchemeColors(accent);
        b.swipeRefreshStockDetail.setOnRefreshListener(() -> vm.refreshAll(true));
        b.btnStockDetailBack.setOnClickListener(v -> finish());
        b.btnStockDetailRefresh.setOnClickListener(v -> vm.refreshAll(true));
        b.btnStockDetailSearch.setOnClickListener(v -> startActivity(MarketSearchActivity.createIntent(this)));
        b.btnStockDetailWatchlist.setOnClickListener(v -> vm.toggleWatchlist());
        b.btnPankouWatchlist.setOnClickListener(v -> vm.toggleWatchlist());
        b.layoutToolbarStockIdentity.setOnClickListener(v -> {
            StockDetailUiState u = vm.uiState.getValue(); String code = u.quote != null ? u.quote.code : (u.symbol.length()>2 ? u.symbol.substring(2) : u.symbol);
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("stock_code", code));
            Toast.makeText(this, getString(R.string.stock_detail_copy_code, code), Toast.LENGTH_SHORT).show();
        });
        b.tabPeriodIntraday1d.setOnClickListener(v -> vm.selectPeriod(StockChartPeriod.INTRADAY_1D));
        b.tabPeriodIntraday5d.setOnClickListener(v -> vm.selectPeriod(StockChartPeriod.INTRADAY_5D));
        b.tabPeriodKlineDay.setOnClickListener(v -> vm.selectPeriod(StockChartPeriod.KLINE_DAY));
        b.tabPeriodKlineWeek.setOnClickListener(v -> vm.selectPeriod(StockChartPeriod.KLINE_WEEK));
        b.tabPeriodKlineMonth.setOnClickListener(v -> vm.selectPeriod(StockChartPeriod.KLINE_MONTH));
        b.chartStockInteractive.onScrubListener = sc -> {
            b.tvChartScrubPrimary.setText(sc.headline);
            b.tvChartScrubPrimary.setTextColor(sc.isActive ? pal.forChange((double) sc.deltaSign) : pal.textSecondary);
            b.tvChartScrubSecondary.setVisibility(sc.isActive && !sc.subline.isBlank() ? View.VISIBLE : View.GONE);
            b.tvChartScrubSecondary.setText(sc.subline);
        };
        b.tvChartError.setOnClickListener(v -> vm.refreshAll(true));
        UiExtensions.observe(this, vm.uiState, u -> {
            b.swipeRefreshStockDetail.setRefreshing(u.isQuoteLoading && u.quote != null);
            styleWl(b.btnStockDetailWatchlist, u.isInWatchlist, accent);
            styleWl(b.btnPankouWatchlist, u.isInWatchlist, accent);
            renderHero(u); renderTabs(u.selectedPeriod); renderChart(u);
            if (u.quote != null) { renderPankou(u.quote); renderBook(u.quote); }
        });
        UiExtensions.observeEvents(this, vm.watchlistEvents, ev -> Toast.makeText(this, getString(ev.added ? R.string.stock_watchlist_toast_added : R.string.stock_watchlist_toast_removed, ev.displayName), Toast.LENGTH_SHORT).show());
    }

    private void styleWl(TextView btn, boolean on, int accent) {
        GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(dp(999));
        if (on) { btn.setText("✓ " + getString(R.string.stock_watchlist_added)); btn.setTextColor(pal.textSecondary); gd.setColor(PlayHmThemeManager.resolveAttrColor(this, R.attr.palPill)); gd.setStroke(dp(1), PlayHmThemeManager.resolveAttrColor(this, R.attr.palCardBorder)); }
        else { btn.setText(R.string.stock_watchlist_add); btn.setTextColor(accent); gd.setColor(ColorUtils.setAlphaComponent(accent, 24)); gd.setStroke(dp(1), accent); }
        btn.setBackground(gd);
    }
    private void renderTabs(StockChartPeriod sel) {
        TextView[] vs = {b.tabPeriodIntraday1d, b.tabPeriodIntraday5d, b.tabPeriodKlineDay, b.tabPeriodKlineWeek, b.tabPeriodKlineMonth};
        StockChartPeriod[] ps = {StockChartPeriod.INTRADAY_1D, StockChartPeriod.INTRADAY_5D, StockChartPeriod.KLINE_DAY, StockChartPeriod.KLINE_WEEK, StockChartPeriod.KLINE_MONTH};
        for (int i = 0; i < 5; i++) {
            boolean on = ps[i] == sel;
            if (on) { vs[i].setBackgroundResource(R.drawable.bg_accent_pill_button); vs[i].setTextColor(Color.WHITE); }
            else { vs[i].setBackground(null); vs[i].setTextColor(pal.textSecondary); }
        }
        b.tvChartQfqBadge.setVisibility(sel != StockChartPeriod.INTRADAY_1D && sel != StockChartPeriod.INTRADAY_5D ? View.VISIBLE : View.GONE);
    }
    private void renderHero(StockDetailUiState u) {
        StockQuoteDetail q = u.quote; boolean en = "en".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        if (q == null) {
            b.tvStockDetailName.setText(!u.initialName.isBlank() ? u.initialName : getString(R.string.stock_detail_title));
            b.tvStockDetailCode.setText(u.symbol.toUpperCase(Locale.ROOT)); b.tvStockDetailBoardPill.setVisibility(View.GONE);
            if (u.quoteError != null) { b.tvHeroLatestPrice.setText("--"); b.tvHeroUpdateTime.setText(UiExtensions.toFriendlyMessage(u.quoteError, this)); }
            return;
        }
        b.tvStockDetailName.setText(q.name); b.tvStockDetailBoardPill.setVisibility(View.VISIBLE); b.tvStockDetailBoardPill.setText(en ? q.board.labelEn : q.board.labelZh);
        b.tvStockDetailCode.setText(!q.source.isBlank() ? q.getDisplayCode() + " · " + q.source : q.getDisplayCode());
        int dc = pal.forChange(q.change); b.tvHeroLatestPrice.setText(fn(q.price)); b.tvHeroLatestPrice.setTextColor(dc);
        String sg = q.change > 0 ? "+" : ""; b.tvHeroPriceChange.setText(sg + fn(q.change)); b.tvHeroPriceChange.setTextColor(dc);
        b.tvHeroPctPill.setText(sg + fn(q.changePercent) + "%");
        GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(dp(6)); gd.setColor(q.change == 0 ? 0xFF78909C : dc); b.tvHeroPctPill.setBackground(gd);
        b.tvHeroUpdateTime.setText(!q.updateTime.isBlank() && !q.source.isBlank() ? q.updateTime + " · " + q.source : q.updateTime + q.source);
        b.tvRangeLowLabel.setText(getString(R.string.stock_metric_low) + " " + fn(q.low));
        b.tvRangeHighLabel.setText(getString(R.string.stock_metric_high) + " " + fn(q.high));
        double sp = (q.high - q.low) > .0001 ? q.high - q.low : 1.0;
        b.progressDayRange.setProgress((int) Math.max(0, Math.min(100, Math.round((q.price - q.low) / sp * 100))));
        b.progressDayRange.setProgressTintList(ColorStateList.valueOf(dc));
    }
    private void renderChart(StockDetailUiState u) {
        b.progressChartLoading.setVisibility(u.isChartLoading ? View.VISIBLE : View.GONE);
        if (u.chartError != null && !u.isChartLoading) { b.tvChartError.setVisibility(View.VISIBLE); b.tvChartError.setText(UiExtensions.toFriendlyMessage(u.chartError, this)); b.chartStockInteractive.clearChart(); return; }
        b.tvChartError.setVisibility(View.GONE); if (u.isChartLoading) return;
        if (u.selectedPeriod == StockChartPeriod.INTRADAY_1D || u.selectedPeriod == StockChartPeriod.INTRADAY_5D) {
            if (u.intradaySeries != null && (lastPeriod != u.selectedPeriod || lastRef != u.intradaySeries)) { lastPeriod = u.selectedPeriod; lastRef = u.intradaySeries; b.chartStockInteractive.submitIntraday(u.intradaySeries); }
        } else if (!u.klineBars.isEmpty() && (lastPeriod != u.selectedPeriod || lastRef != u.klineBars)) { lastPeriod = u.selectedPeriod; lastRef = u.klineBars; b.chartStockInteractive.submitKline(u.klineBars); }
    }
    private void renderPankou(StockQuoteDetail q) {
        b.containerPankouGrid.removeAllViews();
        List<String[]> cs = new ArrayList<>(); List<Integer> cols = new ArrayList<>();
        add(cs, cols, getString(R.string.stock_metric_open), fn(q.open), pal.forChange(q.open - q.prevClose));
        add(cs, cols, getString(R.string.stock_metric_high), fn(q.high), pal.forChange(q.high - q.prevClose));
        add(cs, cols, getString(R.string.stock_metric_volume), fh(q.volumeHands), pal.textPrimary);
        add(cs, cols, getString(R.string.stock_metric_prev_close), fn(q.prevClose), pal.textPrimary);
        add(cs, cols, getString(R.string.stock_metric_low), fn(q.low), pal.forChange(q.low - q.prevClose));
        add(cs, cols, getString(R.string.stock_metric_amount), fy(q.amountYuan), pal.textPrimary);
        add(cs, cols, getString(R.string.stock_metric_turnover), q.turnoverRate != null ? fn(q.turnoverRate)+"%" : "--", pal.textPrimary);
        add(cs, cols, getString(R.string.stock_metric_amplitude), q.amplitude != null ? fn(q.amplitude)+"%" : "--", pal.textPrimary);
        add(cs, cols, getString(R.string.stock_metric_vol_ratio), q.volumeRatio != null ? fn(q.volumeRatio) : "--", pal.textPrimary);
        if (!q.isIndex) {
            add(cs, cols, getString(R.string.stock_metric_pe), q.peTtm != null ? fn(q.peTtm) : "--", pal.textPrimary);
            add(cs, cols, getString(R.string.stock_metric_pb), q.pb != null ? fn(q.pb) : "--", pal.textPrimary);
            add(cs, cols, getString(R.string.stock_metric_total_cap), q.totalMarketCapYi != null ? fyi(q.totalMarketCapYi) : "--", pal.textPrimary);
            add(cs, cols, getString(R.string.stock_metric_limit_up), q.limitUp != null ? fn(q.limitUp) : "--", pal.up);
            add(cs, cols, getString(R.string.stock_metric_limit_down), q.limitDown != null ? fn(q.limitDown) : "--", pal.down);
            add(cs, cols, getString(R.string.stock_metric_float_cap), q.floatMarketCapYi != null ? fyi(q.floatMarketCapYi) : "--", pal.textPrimary);
        }
        for (int r = 0; r < cs.size(); r += 3) {
            LinearLayout row = new LinearLayout(this); LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (r > 0) rlp.topMargin = dp(10); row.setLayoutParams(rlp);
            for (int j = 0; j < 3 && r+j < cs.size(); j++) {
                LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setBackgroundResource(R.drawable.bg_pill_unselected); box.setPadding(dp(10),dp(8),dp(10),dp(8));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); if (j>0) blp.setMarginStart(dp(8)); box.setLayoutParams(blp);
                TextView l = new TextView(this); l.setText(cs.get(r+j)[0]); l.setTextSize(11); l.setTextColor(pal.textTertiary); box.addView(l);
                TextView v = new TextView(this); v.setText(cs.get(r+j)[1]); v.setTextSize(13); v.setMaxLines(1); v.setEllipsize(TextUtils.TruncateAt.END); v.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)); v.setTextColor(cols.get(r+j)); box.addView(v);
                row.addView(box);
            }
            b.containerPankouGrid.addView(row);
        }
    }
    private void renderBook(StockQuoteDetail q) {
        boolean has = !q.isIndex && (!q.bidLevels.isEmpty() || !q.askLevels.isEmpty());
        b.cardStockOrderBook.setVisibility(has ? View.VISIBLE : View.GONE); if (!has) return;
        long tb = 0, ta = 0; for (StockBookLevel l : q.bidLevels) tb += l.volumeHands; for (StockBookLevel l : q.askLevels) ta += l.volumeHands;
        int br = (int) Math.max(0, Math.min(100, Math.round(tb * 100.0 / Math.max(1, tb + ta))));
        b.tvOrderBookBidPct.setText(getString(R.string.stock_order_book_bid_ratio, br)); b.tvOrderBookBidPct.setTextColor(pal.up);
        b.tvOrderBookAskPct.setText(getString(R.string.stock_order_book_ask_ratio, 100 - br)); b.tvOrderBookAskPct.setTextColor(pal.down);
        b.progressOrderBookRatio.setProgress(br); b.progressOrderBookRatio.setProgressTintList(ColorStateList.valueOf(pal.up)); b.progressOrderBookRatio.setProgressBackgroundTintList(ColorStateList.valueOf(pal.down));
        b.containerOrderBookRows.removeAllViews();
        boolean en = "en".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        for (int i = 0; i < 5; i++) {
            StockBookLevel bid = i < q.bidLevels.size() ? q.bidLevels.get(i) : new StockBookLevel(i+1, 0, 0);
            StockBookLevel ask = i < q.askLevels.size() ? q.askLevels.get(i) : new StockBookLevel(i+1, 0, 0);
            LinearLayout row = new LinearLayout(this); LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rlp.topMargin = dp(6); row.setLayoutParams(rlp);
            row.addView(half(en ? "B"+bid.level : "买"+CN[Math.min(4,Math.max(0,bid.level-1))], bid, q.prevClose, false));
            row.addView(half(en ? "S"+ask.level : "卖"+CN[Math.min(4,Math.max(0,ask.level-1))], ask, q.prevClose, true));
            b.containerOrderBookRows.addView(row);
        }
    }
    private View half(String title, StockBookLevel lv, double pc, boolean right) {
        LinearLayout c = new LinearLayout(this); c.setGravity(Gravity.CENTER_VERTICAL); c.setPadding(dp(8),0,dp(8),0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(28), 1f); if (right) lp.setMarginStart(dp(8)); c.setLayoutParams(lp);
        GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(dp(6)); gd.setColor(ColorUtils.setAlphaComponent(pal.textTertiary, 18)); c.setBackground(gd);
        TextView t = new TextView(this); t.setText(title); t.setTextSize(11.5f); t.setTextColor(pal.textSecondary); c.addView(t);
        TextView p = new TextView(this); p.setText(lv.price > 0 ? fn(lv.price) : "--"); p.setTextSize(12); p.setGravity(Gravity.CENTER); p.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        p.setTextColor(lv.price > 0 ? pal.forChange(lv.price - pc) : pal.textTertiary); p.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)); c.addView(p);
        TextView v = new TextView(this); v.setText(lv.volumeHands > 0 ? Long.toString(lv.volumeHands) : "--"); v.setTextSize(11.5f); v.setTypeface(Typeface.MONOSPACE); v.setTextColor(pal.textPrimary); c.addView(v);
        return c;
    }
    private static void add(List<String[]> cs, List<Integer> cols, String l, String v, int c) { cs.add(new String[]{l,v}); cols.add(c); }
    private static String fn(double v) { return String.format(Locale.US, "%.2f", v); }
    private static String fh(long h) { return h >= 100_000_000L ? String.format(Locale.US,"%.2f亿手",h/1e8) : (h >= 10_000L ? String.format(Locale.US,"%.2f万手",h/1e4) : h+"手"); }
    private static String fy(double y) { return y >= 1e8 ? String.format(Locale.US,"%.2f亿",y/1e8) : (y >= 1e4 ? String.format(Locale.US,"%.1f万",y/1e4) : (y>0?String.format(Locale.US,"%.0f",y):"--")); }
    private static String fyi(double y) { return y >= 1e4 ? String.format(Locale.US,"%.2f万亿",y/1e4) : (y > 0 ? String.format(Locale.US,"%.1f亿",y) : "--"); }
    private int dp(int v) { return UiExtensions.dp(this, v); }
}
