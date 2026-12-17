package com.playhm.android.feature.market.watchlist;

import android.content.*;
import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.lifecycle.ViewModelProvider;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.UserSettings;
import com.playhm.android.core.ui.view.market.*;
import com.playhm.android.feature.market.databinding.ActivityMarketWatchlistBinding;
import com.playhm.android.feature.market.detail.StockDetailActivity;
import com.playhm.android.feature.market.search.MarketSearchActivity;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class MarketWatchlistActivity extends AppCompatActivity {
    @NonNull public static Intent createIntent(@NonNull Context c) { return new Intent(c, MarketWatchlistActivity.class); }
    @Inject SettingsRepository settingsRepository;
    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        ActivityMarketWatchlistBinding b = ActivityMarketWatchlistBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorMarketWatchlist.setSkin(st.skin);
        MarketWatchlistViewModel vm = new ViewModelProvider(this).get(MarketWatchlistViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutMarketWatchlistRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        b.btnWatchlistBack.setOnClickListener(v -> finish());
        b.btnWatchlistSearch.setOnClickListener(v -> startActivity(MarketSearchActivity.createIntent(this)));
        b.btnWatchlistRefresh.setOnClickListener(v -> vm.refresh());
        b.watchlistPane.setPalette(QuoteColors.from(this, st.quoteColorScheme));
        b.watchlistPane.bind(vm, it -> startActivity(StockDetailActivity.createIntent(this, it.symbol, !it.name.isBlank() ? it.name : it.code)),
            () -> startActivity(MarketSearchActivity.createIntent(this)));
    }
}
