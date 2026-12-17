package com.playhm.android.feature.market.search;

import android.content.*;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.model.market.MarketFormat;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.view.market.*;
import com.playhm.android.feature.market.databinding.ActivityMarketSearchBinding;
import com.playhm.android.feature.market.detail.StockDetailActivity;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;
import javax.inject.Inject;

@AndroidEntryPoint
public class MarketSearchActivity extends AppCompatActivity {
    @NonNull public static Intent createIntent(@NonNull Context c) { return new Intent(c, MarketSearchActivity.class); }
    @Inject SettingsRepository settingsRepository;
    private ActivityMarketSearchBinding b;
    private MarketSearchViewModel vm;
    private MarketSearchAdapter adapter;
    private QuotePalette palette = QuotePalette.defaults();

    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        palette = QuoteColors.from(this, st.quoteColorScheme);
        b = ActivityMarketSearchBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorMarketSearch.setSkin(st.skin);
        vm = new ViewModelProvider(this).get(MarketSearchViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutMarketSearchRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        b.btnSearchBack.setOnClickListener(v -> finish());
        b.btnClearSearchQuery.setOnClickListener(v -> { b.etSearchQuery.setText(""); vm.updateQuery(""); });
        b.etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence x, int a, int c, int d) {} @Override public void onTextChanged(CharSequence x, int a, int c, int d) {}
            @Override public void afterTextChanged(Editable e) { String t = e != null ? e.toString() : ""; b.btnClearSearchQuery.setVisibility(!t.isEmpty() ? View.VISIBLE : View.GONE); vm.updateQuery(t); }
        });
        b.etSearchQuery.setOnEditorActionListener((v, act, ev) -> {
            if (act == EditorInfo.IME_ACTION_SEARCH) {
                vm.submitImmediate(b.etSearchQuery.getText() != null ? b.etSearchQuery.getText().toString() : "");
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.hideSoftInputFromWindow(b.etSearchQuery.getWindowToken(), 0);
                return true;
            }
            return false;
        });
        b.etSearchQuery.requestFocus();
        adapter = new MarketSearchAdapter(c -> startActivity(StockDetailActivity.createIntent(this, c.symbol, !c.name.isBlank() ? c.name : c.code)), vm::toggleWatchlist);
        adapter.setPalette(palette);
        b.rvStockSearchResults.setLayoutManager(new LinearLayoutManager(this)); b.rvStockSearchResults.setAdapter(adapter);
        UiExtensions.observe(this, vm.uiState, u -> {
            boolean hasQ = !u.query.isBlank();
            b.scrollSearchDiscovery.setVisibility(!hasQ ? View.VISIBLE : View.GONE);
            b.layoutSearchResultsPanel.setVisibility(hasQ ? View.VISIBLE : View.GONE);
            b.progressStockSearch.setVisibility(u.isSearching ? View.VISIBLE : View.GONE);
            adapter.submitList(u.results); adapter.updateWatchedSymbols(u.watchlistSymbols);
            b.tvSearchResultsSummary.setText(hasQ && !u.results.isEmpty() ? getString(R.string.stock_search_results_count, u.results.size()) : "");
            b.tvStockSearchEmpty.setVisibility(u.showEmpty() ? View.VISIBLE : View.GONE);
            if (!hasQ) {
                b.containerCoreIndices.removeAllViews();
                for (StockQuoteDetail q : u.coreIndices) b.containerCoreIndices.addView(row(q.name, q.symbol.toUpperCase(Locale.ROOT), q.price, q.changePercent, null, () -> startActivity(StockDetailActivity.createIntent(this, q.symbol, q.name))));
                if (u.coreIndices.isEmpty()) { TextView t = new TextView(this); t.setText("—"); t.setTextColor(palette.textTertiary); b.containerCoreIndices.addView(t); }
                b.containerHotStocks.removeAllViews();
                for (StockSearchCandidate c : u.hotStocks) b.containerHotStocks.addView(row(!c.name.isBlank()?c.name:c.code, c.getDisplayCode(), c.price, c.changePercent, c.board.labelZh, () -> startActivity(StockDetailActivity.createIntent(this, c.symbol, !c.name.isBlank()?c.name:c.code))));
            }
        });
        UiExtensions.observeEvents(this, vm.watchlistEvents, ev -> Toast.makeText(this, getString(ev.added ? R.string.stock_watchlist_toast_added : R.string.stock_watchlist_toast_removed, ev.displayName), Toast.LENGTH_SHORT).show());
    }

    private View row(String name, String code, @Nullable Double price, @Nullable Double pct, @Nullable String board, Runnable click) {
        LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(dp(12),dp(11),dp(12),dp(11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.bottomMargin = dp(8); r.setLayoutParams(lp);
        r.setBackgroundResource(R.drawable.bg_glass_card); r.setOnClickListener(v -> click.run());
        LinearLayout tc = new LinearLayout(this); tc.setOrientation(LinearLayout.VERTICAL); tc.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView nt = new TextView(this); nt.setText(name); nt.setTextSize(14); nt.setTextColor(palette.textPrimary); nt.getPaint().setFakeBoldText(true); tc.addView(nt);
        TextView ct = new TextView(this); ct.setText(board != null && !board.isBlank() ? board + " · " + code : code); ct.setTextSize(11); ct.setTextColor(palette.textTertiary); tc.addView(ct);
        LinearLayout vc = new LinearLayout(this); vc.setOrientation(LinearLayout.VERTICAL); vc.setGravity(Gravity.END);
        TextView pt = new TextView(this); pt.setText(MarketFormat.price(price)); pt.setTextSize(14); pt.setTextColor(palette.textPrimary); vc.addView(pt);
        TextView ch = new TextView(this); ch.setText(MarketFormat.pctWithArrow(pct)); ch.setTextSize(11); ch.setTextColor(palette.forChange(pct)); vc.addView(ch);
        r.addView(tc); r.addView(vc); return r;
    }
    private int dp(int v) { return UiExtensions.dp(this, v); }
}
