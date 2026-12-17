package com.playhm.android.feature.market.hub;

import android.content.*;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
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
import com.playhm.android.core.ui.view.PageStateController;
import com.playhm.android.core.ui.view.market.*;
import com.playhm.android.feature.market.*;
import com.playhm.android.feature.market.board.MarketBoardActivity;
import com.playhm.android.feature.market.databinding.ActivityMarketHubBinding;
import com.playhm.android.feature.market.detail.*;
import com.playhm.android.feature.market.search.MarketSearchActivity;
import com.playhm.android.feature.market.watchlist.MarketWatchlistViewModel;
import dagger.hilt.android.AndroidEntryPoint;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.inject.Inject;

@AndroidEntryPoint
public class MarketHubActivity extends AppCompatActivity {
    private static final int TAB_MARKET = 0, TAB_WATCHLIST = 1;
    private static final String KEY_TAB = "market_hub_active_tab";
    @NonNull public static Intent createIntent(@NonNull Context c) { return new Intent(c, MarketHubActivity.class); }

    @Inject SettingsRepository settingsRepository;
    @Inject PlayHmExecutors executors;
    private ActivityMarketHubBinding b;
    private MarketHubViewModel vm;
    private MarketWatchlistViewModel wlVm;
    private PageStateController sc;
    private QuotePalette palette = QuotePalette.defaults();
    private QuoteColorScheme scheme = QuoteColorScheme.RED_UP;
    private int activeTab = TAB_MARKET;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        scheme = st.quoteColorScheme; palette = QuoteColors.from(this, scheme);
        b = ActivityMarketHubBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorMarketHub.setSkin(st.skin);
        vm = new ViewModelProvider(this).get(MarketHubViewModel.class);
        wlVm = new ViewModelProvider(this).get(MarketWatchlistViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutMarketHubRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        b.btnMarketHubBack.setOnClickListener(v -> finish());
        b.btnMarketHubRefresh.setOnClickListener(v -> { if (activeTab == TAB_WATCHLIST) wlVm.refresh(); else vm.refresh(); });
        b.btnMarketHubColorScheme.setOnClickListener(v -> toggleScheme());
        b.tabBarMarketHub.addTab(getString(R.string.market_hub_tab_market));
        b.tabBarMarketHub.addTab(getString(R.string.market_hub_tab_watchlist));
        b.tabBarMarketHub.onTabSelected = idx -> switchTab(idx, true);
        b.watchlistPaneMarketHub.setPalette(palette);
        b.watchlistPaneMarketHub.bind(wlVm, it -> startActivity(StockDetailActivity.createIntent(this, it.symbol, !it.name.isBlank()?it.name:it.code)),
            () -> startActivity(MarketSearchActivity.createIntent(this)));
        switchTab(s != null ? s.getInt(KEY_TAB, TAB_MARKET) : TAB_MARKET, false);
        b.swipeMarketHub.setColorSchemeColors(attr(R.attr.palAccent)); b.swipeMarketHub.setOnRefreshListener(vm::refresh);
        sc = new PageStateController(b.stateMarketHub); sc.hide();
        buildModuleCards();
        UiExtensions.observe(this, vm.uiState, u -> {
            b.swipeMarketHub.setRefreshing(u.isRefreshing);
            renderIndexes(u.indexes); renderAmount(u.indexAmountYuan); renderBreadth(u.breadth);
            renderPools(u.limitPools); renderStreak(u.streakLadder); renderSectors(u.topSectors);
            b.tvMarketHubUpdatedAt.setText(u.updatedAtMillis > 0 ? getString(R.string.market_updated_at, new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date(u.updatedAtMillis))) : "");
            if (activeTab == TAB_WATCHLIST) sc.hide();
            else if (u.isLoading && u.indexes.isEmpty() && u.breadth == null) { b.swipeMarketHub.setVisibility(View.INVISIBLE); sc.showLoading(); }
            else if (u.error != null && u.indexes.isEmpty()) { b.swipeMarketHub.setVisibility(View.INVISIBLE); sc.showError(u.error, vm::retry); }
            else { b.swipeMarketHub.setVisibility(View.VISIBLE); sc.hide(); }
        });
    }

    private void switchTab(int idx, boolean animate) {
        activeTab = idx; boolean wl = idx == TAB_WATCHLIST;
        b.tabBarMarketHub.select(idx, animate, false);
        View in = wl ? b.watchlistPaneMarketHub : b.swipeMarketHub;
        View out = wl ? b.swipeMarketHub : b.watchlistPaneMarketHub;
        b.btnMarketHubColorScheme.setEnabled(!wl); b.btnMarketHubColorScheme.setAlpha(wl ? .4f : 1f);
        if (!animate) { out.setVisibility(View.GONE); in.setVisibility(View.VISIBLE); in.setAlpha(1f); in.setTranslationY(0f); return; }
        out.animate().cancel(); in.animate().cancel(); handler.removeCallbacksAndMessages(null);
        out.animate().alpha(0f).setDuration(86L).start();
        in.setVisibility(View.VISIBLE); in.setAlpha(0f); in.setTranslationY(dp(8));
        in.animate().alpha(1f).translationY(0f).setDuration(260L).setInterpolator(new DecelerateInterpolator()).start();
        handler.postDelayed(() -> { if (activeTab != idx) return; out.setVisibility(View.GONE); out.setAlpha(1f); out.setTranslationY(0f); }, 110L);
    }

    private void buildModuleCards() {
        b.listMarketModules.removeAllViews();
        for (MarketModule m : MarketModule.values()) {
            LinearLayout c = new LinearLayout(this); c.setGravity(Gravity.CENTER_VERTICAL); c.setBackgroundResource(R.drawable.bg_glass_card); c.setPadding(dp(14),dp(14),dp(14),dp(14));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.bottomMargin = dp(9); c.setLayoutParams(lp);
            c.setOnClickListener(v -> startActivity(MarketBoardActivity.createIntent(this, m.key)));
            TextView bg = new TextView(this); bg.setText(m.badge); bg.setGravity(Gravity.CENTER); bg.setTextSize(12); bg.setTypeface(null, Typeface.BOLD); bg.setTextColor(0xFFFFFFFF);
            bg.setBackgroundResource(R.drawable.bg_accent_pill_button); bg.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
            LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); clp.setMarginStart(dp(12)); col.setLayoutParams(clp);
            TextView t = new TextView(this); t.setText(MarketStrings.label(this, m)); t.setTextSize(15); t.setTypeface(null, Typeface.BOLD); t.setTextColor(attr(R.attr.palTextPrimary)); col.addView(t);
            TextView d = new TextView(this); d.setText(MarketStrings.description(this, m)); d.setTextSize(11.5f); d.setTextColor(attr(R.attr.palTextSecondary)); d.setPadding(0,dp(2),0,0); col.addView(d);
            if (!m.segments().isEmpty()) {
                LinearLayout ch = new LinearLayout(this); ch.setPadding(0,dp(6),0,0);
                for (BoardSegment sg : m.segments()) {
                    TextView st = new TextView(this); st.setText(MarketStrings.label(this, sg)); st.setTextSize(10); st.setTextColor(attr(R.attr.palTextSecondary));
                    st.setBackgroundResource(R.drawable.bg_chip_neutral); st.setPadding(dp(7),dp(2),dp(7),dp(2));
                    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); slp.setMarginEnd(dp(5)); st.setLayoutParams(slp); ch.addView(st);
                }
                col.addView(ch);
            }
            TextView chev = new TextView(this); chev.setText("›"); chev.setTextSize(20); chev.setTextColor(attr(R.attr.palTextTertiary));
            c.addView(bg); c.addView(col); c.addView(chev); b.listMarketModules.addView(c);
        }
    }

    private void renderIndexes(List<IndexQuote> list) {
        StringBuilder sig = new StringBuilder(); for (IndexQuote q : list) sig.append(q.secId).append(':').append(q.price).append(':').append(q.changePct).append('|');
        if (sig.toString().equals(b.rowMarketIndexes.getTag())) return;
        b.rowMarketIndexes.setTag(sig.toString()); b.rowMarketIndexes.removeAllViews();
        if (list.isEmpty()) { TextView t = new TextView(this); t.setText("—"); t.setTextColor(attr(R.attr.palTextTertiary)); b.rowMarketIndexes.addView(t); return; }
        for (IndexQuote q : list) {
            int col = palette.forChange(q.changePct);
            LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setBackgroundResource(R.drawable.bg_glass_card); c.setPadding(dp(12),dp(10),dp(12),dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(140), ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMarginEnd(dp(9)); c.setLayoutParams(lp);
            c.setOnClickListener(v -> startActivity(StockQuoteDetailActivity.createIntent(this, q.secId, q.name)));
            TextView n = new TextView(this); n.setText(q.name); n.setTextSize(12); n.setTextColor(attr(R.attr.palTextSecondary)); c.addView(n);
            TextView p = new TextView(this); p.setText(MarketFormat.index(q.price)); p.setTextSize(19); p.setTypeface(null, Typeface.BOLD); p.setTextColor(col); c.addView(p);
            TextView d = new TextView(this); d.setText(MarketFormat.delta(q.changeAmount) + "  " + MarketFormat.pct(q.changePct)); d.setTextSize(11.5f); d.setTextColor(col); c.addView(d);
            b.rowMarketIndexes.addView(c);
        }
    }
    private void renderAmount(@Nullable Double amt) {
        b.cardMarketAmount.setVisibility(amt != null && amt > 0 ? View.VISIBLE : View.GONE);
        if (amt != null) b.tvMarketHubAmount.setText(MarketFormat.amount(amt));
    }
    private void renderBreadth(@Nullable MarketBreadth br) {
        b.breadthMarketHub.setData(br, palette);
        if (br == null) { b.tvMarketBreadthSummary.setText("--"); b.tvMarketBreadthUp.setText("--"); b.tvMarketBreadthFlat.setText("--"); b.tvMarketBreadthDown.setText("--"); return; }
        b.tvMarketBreadthSummary.setText(getString(R.string.market_breadth_summary, br.getTotalCount(), br.getUpRatioPct()));
        b.tvMarketBreadthUp.setText(getString(R.string.market_breadth_up, br.upCount, br.limitUpCount)); b.tvMarketBreadthUp.setTextColor(palette.up);
        b.tvMarketBreadthFlat.setText(getString(R.string.market_breadth_flat, br.flatCount));
        b.tvMarketBreadthDown.setText(getString(R.string.market_breadth_down, br.downCount, br.limitDownCount)); b.tvMarketBreadthDown.setTextColor(palette.down);
        if (br.local) b.tvMarketBreadthSummary.append(getString(R.string.market_breadth_local_suffix));
    }
    private void renderPools(@Nullable LimitPools p) {
        boolean any = p != null && (!p.limitUp.isEmpty() || !p.limitDown.isEmpty() || !p.broken.isEmpty());
        b.cardMarketLimitPool.setVisibility(any ? View.VISIBLE : View.GONE); if (!any) return;
        b.tvMarketLimitPoolSummary.setText(getString(R.string.market_limit_pool_summary, p.limitUp.size(), p.limitDown.size(), p.broken.size()));
        b.rowMarketLimitUpChips.removeAllViews();
        for (int i = 0; i < Math.min(6, p.limitUp.size()); i++) {
            LimitUpItem it = p.limitUp.get(i);
            TextView tv = new TextView(this); tv.setText(it.streak > 1 ? getString(R.string.market_streak_boards, it.name, it.streak) : it.name);
            tv.setTextSize(11); tv.setTextColor(palette.up); tv.setBackgroundResource(R.drawable.bg_chip_neutral); tv.setPadding(dp(8),dp(4),dp(8),dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMarginEnd(dp(6)); tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> startActivity(StockQuoteDetailActivity.createIntent(this, Exchange.marketPrefixOf(it.code) + "." + it.code, it.name)));
            b.rowMarketLimitUpChips.addView(tv);
        }
    }
    private void renderStreak(StreakLadder l) {
        b.cardMarketStreak.setVisibility(!l.isEmpty() ? View.VISIBLE : View.GONE); if (l.isEmpty()) return;
        b.tvMarketStreakSummary.setText(getString(R.string.market_streak_summary, l.streakingCount, l.maxBoards));
        b.rowMarketStreakTiers.removeAllViews();
        if (l.maxBoardsName != null) {
            TextView tv = new TextView(this); tv.setText(getString(R.string.market_streak_boards, l.maxBoardsName, l.maxBoards));
            tv.setTextSize(11); tv.setTypeface(null, Typeface.BOLD); tv.setTextColor(0xFFFFFFFF); tv.setBackgroundResource(R.drawable.bg_accent_pill_button); tv.setPadding(dp(9),dp(4),dp(9),dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMarginEnd(dp(6)); tv.setLayoutParams(lp); b.rowMarketStreakTiers.addView(tv);
        }
        for (StreakTier tr : l.tiers) {
            TextView tv = new TextView(this); tv.setText(getString(R.string.market_streak_tier, tr.boards, tr.count));
            tv.setTextSize(10.5f); tv.setTextColor(attr(R.attr.palTextSecondary)); tv.setBackgroundResource(R.drawable.bg_chip_neutral); tv.setPadding(dp(7),dp(3),dp(7),dp(3));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMarginEnd(dp(5)); tv.setLayoutParams(lp); b.rowMarketStreakTiers.addView(tv);
        }
    }
    private void renderSectors(List<SectorRow> secs) {
        b.cardMarketSectorRank.setVisibility(!secs.isEmpty() ? View.VISIBLE : View.GONE); b.rowMarketSectorRank.removeAllViews();
        for (SectorRow s : secs) {
            TextView tv = new TextView(this); tv.setText(s.name + "  " + MarketFormat.pct(s.changePct)); tv.setTextSize(11);
            tv.setTextColor(palette.forChange(s.changePct)); tv.setBackgroundResource(R.drawable.bg_quote_chip); tv.setPadding(dp(9),dp(5),dp(9),dp(5));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.setMarginEnd(dp(6)); tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> startActivity(MarketBoardActivity.createIntent(this, MarketModule.BOARD.key).putExtra(MarketExtras.EXTRA_SECTOR_CODE, s.code).putExtra(MarketExtras.EXTRA_SECTOR_NAME, s.name)));
            b.rowMarketSectorRank.addView(tv);
        }
    }
    private void toggleScheme() {
        scheme = scheme == QuoteColorScheme.RED_UP ? QuoteColorScheme.GREEN_UP : QuoteColorScheme.RED_UP;
        palette = QuoteColors.from(this, scheme); QuoteColorScheme scCopy = scheme;
        executors.io.execute(() -> settingsRepository.setQuoteColorScheme(scCopy));
        b.rowMarketIndexes.setTag(null); MarketHubUiState u = vm.uiState.getValue();
        renderIndexes(u.indexes); renderBreadth(u.breadth); renderPools(u.limitPools); renderStreak(u.streakLadder); renderSectors(u.topSectors);
        b.watchlistPaneMarketHub.setPalette(palette);
        Toast.makeText(this, scheme == QuoteColorScheme.RED_UP ? R.string.market_color_scheme_red_up : R.string.market_color_scheme_green_up, Toast.LENGTH_SHORT).show();
    }
    @Override protected void onSaveInstanceState(@NonNull Bundle out) { super.onSaveInstanceState(out); out.putInt(KEY_TAB, activeTab); }
    @Override protected void onDestroy() { handler.removeCallbacksAndMessages(null); super.onDestroy(); }
    @Override protected void onResume() {
        super.onResume(); if (b == null) return;
        QuoteColorScheme s = settingsRepository.getUserSettings().getValue().quoteColorScheme;
        if (s != scheme) { scheme = s; palette = QuoteColors.from(this, scheme); b.rowMarketIndexes.setTag(null); MarketHubUiState u = vm.uiState.getValue(); renderIndexes(u.indexes); renderBreadth(u.breadth); renderPools(u.limitPools); b.watchlistPaneMarketHub.setPalette(palette); }
    }
    private int dp(int v) { return UiExtensions.dp(this, v); }
    private int attr(int r) { return PlayHmThemeManager.resolveAttrColor(this, r); }
}
