package com.playhm.android;

import android.content.res.Configuration;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import androidx.activity.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.*;
import androidx.fragment.app.*;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.navigation.PlayHmNavigator;
import com.playhm.android.databinding.ActivityMainBinding;
import com.playhm.android.feature.auth.AuthActivity;
import com.playhm.android.feature.home.HomeFragment;
import com.playhm.android.feature.lab.LabActivity;
import com.playhm.android.feature.mine.MineFragment;
import com.playhm.android.feature.official.OfficialFragment;
import com.playhm.android.feature.project.ProjectFragment;
import com.playhm.android.feature.reader.WebDetailActivity;
import com.playhm.android.feature.system.*;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;
import javax.inject.Inject;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity implements PlayHmNavigator {
    private static final String KEY_TAB = "key_selected_tab";
    @Nullable private static volatile Bitmap pendingSnapshot;
    private static volatile long pendingSnapshotAt;

    @Inject SettingsRepository settingsRepository;
    private ActivityMainBinding b;
    private AppSkin appliedSkin = AppSkin.NONE;
    private String appliedLocaleTags = "";
    private MainTab currentTab = MainTab.HOME;
    private boolean snapshotCaptured, handlingExplicitLang;

    @Override protected void onCreate(@Nullable Bundle s) {
        SplashScreen.installSplashScreen(this);
        EdgeToEdge.enable(this);
        super.onCreate(s);
        UserSettings init = settingsRepository.getUserSettings().getValue();
        appliedSkin = init.skin;
        PlayHmThemeManager.applyThemeMode(init.themeMode);
        PlayHmThemeManager.applyLanguageMode(init.languageMode);
        PlayHmThemeManager.syncContextResourcesLocale(this, init.languageMode);
        appliedLocaleTags = getResources().getConfiguration().getLocales().toLanguageTags();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(appliedSkin), true);

        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.skinDecorMain.setSkin(appliedSkin);
        attachPendingCrossfade();

        ViewCompat.setOnApplyWindowInsetsListener(b.layoutAppRoot, (v, ins) -> {
            Insets bars = ins.getInsets(WindowInsetsCompat.Type.systemBars());
            b.layoutMainColumn.setPadding(b.layoutMainColumn.getPaddingLeft(), bars.top, b.layoutMainColumn.getPaddingRight(), b.layoutMainColumn.getPaddingBottom());
            if (b.bottomNavMain != null) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) b.bottomNavMain.getLayoutParams();
                lp.bottomMargin = bars.bottom + UiExtensions.dp(this, 12);
                b.bottomNavMain.setLayoutParams(lp);
            }
            if (b.navRailMain != null) b.navRailMain.setPadding(b.navRailMain.getPaddingLeft(), bars.top, b.navRailMain.getPaddingRight(), bars.bottom);
            return ins;
        });

        String savedTab = s != null ? s.getString(KEY_TAB) : null;
        if (savedTab != null) for (MainTab t : MainTab.values()) if (t.name().equals(savedTab)) currentTab = t;
        b.layoutAppRoot.bindTabBar(b.bottomNavMain);
        if (b.bottomNavMain != null) b.bottomNavMain.setOnTabSelectedListener(t -> switchTab(t, true));
        if (b.navRailMain != null) b.navRailMain.setOnItemSelectedListener(it -> {
            int id = it.getItemId();
            MainTab t = id == R.id.nav_project ? MainTab.PROJECT : id == R.id.nav_official ? MainTab.OFFICIAL
                : id == R.id.nav_system ? MainTab.SYSTEM : id == R.id.nav_mine ? MainTab.MINE : MainTab.HOME;
            switchTab(t, true); return true;
        });
        switchTab(currentTab, false);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (currentTab != MainTab.HOME) switchTab(MainTab.HOME, true); else finish();
            }
        });
        UiExtensions.observe(this, settingsRepository.getUserSettings(), st -> {
            if (st.skin != appliedSkin) performSmoothAppearanceChange(this::recreate);
        });
    }

    @Override public void onConfigurationChanged(@NonNull Configuration nc) {
        super.onConfigurationChanged(nc); if (b == null) return;
        String tags = nc.getLocales().toLanguageTags();
        if (!handlingExplicitLang && !tags.equals(appliedLocaleTags)) { appliedLocaleTags = tags; refreshLocalizedInPlace(); }
        else appliedLocaleTags = tags;
    }
    @Override protected void onSaveInstanceState(@NonNull Bundle out) { super.onSaveInstanceState(out); out.putString(KEY_TAB, currentTab.name()); }

    @Override public void performSmoothAppearanceChange(@NonNull Runnable action) {
        if (!snapshotCaptured) {
            Bitmap bm = capture(); if (bm != null) { if (pendingSnapshot != null) pendingSnapshot.recycle(); pendingSnapshot = bm; pendingSnapshotAt = SystemClock.uptimeMillis(); }
            snapshotCaptured = true;
        }
        action.run();
    }

    @Override public void applyLanguageInPlace(@NonNull LanguageMode mode) {
        Bitmap bm = capture(); ImageView ov = bm != null ? mountOverlay(bm) : null;
        handlingExplicitLang = true;
        try {
            PlayHmThemeManager.applyLanguageMode(mode);
            PlayHmThemeManager.syncContextResourcesLocale(this, mode);
            appliedLocaleTags = getResources().getConfiguration().getLocales().toLanguageTags();
            refreshLocalizedInPlace();
        } finally { handlingExplicitLang = false; }
        if (ov != null) fadeOutOverlay(ov, bm, 180L);
    }

    private void refreshLocalizedInPlace() {
        b.tvMainHeaderTitle.setText(tabTitleRes(currentTab));
        if (b.bottomNavMain != null) b.bottomNavMain.refreshLocalizedLabels();
        if (b.navRailMain != null) for (MainTab t : MainTab.values()) {
            MenuItem mi = b.navRailMain.getMenu().findItem(tabMenuId(t)); if (mi != null) mi.setTitle(tabTitleRes(t));
        }
        FragmentManager fm = getSupportFragmentManager(); if (fm.isStateSaved()) return;
        Fragment mf = fm.findFragmentByTag(MainTab.MINE.route);
        if (mf instanceof MineFragment m) { Integer y = m.snapshotScrollPosition(); if (y != null && y > 0) m.scheduleScrollPositionRestore(y); }
        FragmentTransaction d = fm.beginTransaction().setReorderingAllowed(true);
        List<MainTab> attached = new ArrayList<>(); List<Fragment> frags = new ArrayList<>();
        for (MainTab t : MainTab.values()) {
            Fragment f = fm.findFragmentByTag(t.route);
            if (f != null && !f.isDetached()) { attached.add(t); frags.add(f); d.detach(f); }
        }
        if (attached.isEmpty()) return;
        d.commitNowAllowingStateLoss();
        FragmentTransaction a = fm.beginTransaction().setReorderingAllowed(true);
        for (int i = 0; i < attached.size(); i++) {
            a.attach(frags.get(i)); if (attached.get(i) != currentTab) a.hide(frags.get(i)); else a.show(frags.get(i));
        }
        a.commitNowAllowingStateLoss();
    }

    @Nullable private Bitmap capture() {
        if (b == null || b.layoutAppRoot.getWidth() <= 0 || b.layoutAppRoot.getHeight() <= 0) return null;
        try { Bitmap bm = Bitmap.createBitmap(b.layoutAppRoot.getWidth(), b.layoutAppRoot.getHeight(), Bitmap.Config.ARGB_8888); b.layoutAppRoot.draw(new Canvas(bm)); return bm; }
        catch (Throwable t) { return null; }
    }
    private ImageView mountOverlay(Bitmap bm) {
        ImageView iv = new ImageView(this); iv.setImageBitmap(bm); iv.setScaleType(ImageView.ScaleType.FIT_XY);
        iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); iv.setElevation(UiExtensions.dp(this, 32));
        iv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        b.layoutAppRoot.addView(iv); return iv;
    }
    private void fadeOutOverlay(ImageView ov, Bitmap bm, long ms) {
        b.layoutAppRoot.post(() -> ov.animate().alpha(0f).setDuration(ms).setInterpolator(new DecelerateInterpolator()).withEndAction(() -> {
            b.layoutAppRoot.removeView(ov); if (!bm.isRecycled()) bm.recycle();
        }).start());
    }
    private void attachPendingCrossfade() {
        Bitmap bm = pendingSnapshot; if (bm == null) return; pendingSnapshot = null;
        if (bm.isRecycled() || SystemClock.uptimeMillis() - pendingSnapshotAt > 2500L) { if (!bm.isRecycled()) bm.recycle(); return; }
        fadeOutOverlay(mountOverlay(bm), bm, 220L);
    }

    private void switchTab(MainTab tab, boolean anim) {
        currentTab = tab; b.tvMainHeaderTitle.setText(tabTitleRes(tab));
        if (b.bottomNavMain != null) { b.bottomNavMain.setCollapsed(false, anim); b.bottomNavMain.selectTab(tab, anim, false); }
        if (b.navRailMain != null) { MenuItem mi = b.navRailMain.getMenu().findItem(tabMenuId(tab)); if (mi != null) mi.setChecked(true); }
        FragmentManager fm = getSupportFragmentManager(); FragmentTransaction tx = fm.beginTransaction().setReorderingAllowed(true);
        for (MainTab c : MainTab.values()) { Fragment e = fm.findFragmentByTag(c.route); if (c != tab && e != null && !e.isHidden()) tx.hide(e); }
        Fragment tg = fm.findFragmentByTag(tab.route);
        if (tg == null) tx.add(R.id.containerMainFragments, switch (tab) {
            case HOME -> new HomeFragment(); case PROJECT -> new ProjectFragment(); case OFFICIAL -> new OfficialFragment();
            case SYSTEM -> new SystemFragment(); case MINE -> new MineFragment();
        }, tab.route);
        else tx.show(tg);
        tx.commitNowAllowingStateLoss();
    }
    private static int tabTitleRes(MainTab t) {
        return switch (t) {
            case HOME -> com.playhm.android.core.designsystem.R.string.tab_home;
            case PROJECT -> com.playhm.android.core.designsystem.R.string.tab_project;
            case OFFICIAL -> com.playhm.android.core.designsystem.R.string.tab_official;
            case SYSTEM -> com.playhm.android.core.designsystem.R.string.tab_system;
            case MINE -> com.playhm.android.core.designsystem.R.string.tab_mine;
        };
    }
    private static int tabMenuId(MainTab t) {
        return switch (t) { case HOME -> R.id.nav_home; case PROJECT -> R.id.nav_project; case OFFICIAL -> R.id.nav_official; case SYSTEM -> R.id.nav_system; case MINE -> R.id.nav_mine; };
    }

    @Override public void openArticleDetail(@NonNull String url, @NonNull String title) { startActivity(WebDetailActivity.createIntent(this, url, title)); }
    @Override public void openTreeDetail(long id, @NonNull String name) { startActivity(TreeDetailActivity.createIntent(this, id, name)); }
    @Override public void openLogin() { startActivity(AuthActivity.createIntent(this, false)); }
    @Override public void openRegister() { startActivity(AuthActivity.createIntent(this, true)); }
    @Override public void openLabIndex() { startActivity(LabActivity.createIntent(this, null)); }
}
