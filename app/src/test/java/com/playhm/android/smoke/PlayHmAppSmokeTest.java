package com.playhm.android.smoke;

import static com.google.common.truth.Truth.assertThat;
import static org.robolectric.Shadows.shadowOf;
import android.content.*;
import android.os.Looper;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import androidx.recyclerview.widget.*;
import androidx.room.Room;
import androidx.test.core.app.*;
import com.google.android.material.navigationrail.NavigationRailView;
import com.playhm.android.*;
import com.playhm.android.R;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.database.PlayHmDatabase;
import com.playhm.android.core.database.entity.WatchlistStockEntity;
import com.playhm.android.core.designsystem.view.SpringBottomNavBar;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.model.*;
import com.playhm.android.core.testing.FakeAuthRepository;
import com.playhm.android.feature.auth.AuthActivity;
import com.playhm.android.feature.lab.*;
import com.playhm.android.feature.market.hub.MarketHubActivity;
import com.playhm.android.feature.market.search.MarketSearchActivity;
import com.playhm.android.feature.market.watchlist.MarketWatchlistAdapter;
import com.playhm.android.feature.reader.WebDetailActivity;
import com.playhm.android.feature.system.TreeDetailActivity;
import com.playhm.android.core.ui.view.market.QuoteColors;
import dagger.hilt.android.testing.*;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.*;
import javax.inject.Inject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@HiltAndroidTest
@RunWith(RobolectricTestRunner.class)
@Config(application = HiltTestApplication.class, sdk = {34})
@LooperMode(LooperMode.Mode.PAUSED)
public class PlayHmAppSmokeTest {
    @Rule public final HiltAndroidRule hiltRule = new HiltAndroidRule(this);
    @Inject SettingsRepository settingsRepository;
    @Inject AuthRepository authRepository;
    @Inject MarketRepository marketRepository;
    private Context ctx;

    @Before public void setUp() { hiltRule.inject(); ctx = ApplicationProvider.getApplicationContext(); }
    private static void idle() { shadowOf(Looper.getMainLooper()).idle(); }

    @Test public void smoke01_mainActivityPhoneAndTabs() {
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            sc.onActivity(a -> {
                SpringBottomNavBar nav = a.findViewById(R.id.bottomNavMain);
                TextView title = a.findViewById(R.id.tvMainHeaderTitle);
                assertThat(nav).isNotNull(); assertThat((View) a.findViewById(R.id.navRailMain)).isNull();
                for (MainTab t : MainTab.values()) {
                    nav.selectTab(t, false, true); idle();
                    assertThat(a.getSupportFragmentManager().findFragmentByTag(t.route)).isNotNull();
                }
                assertThat(title.getText().toString()).isNotEmpty();
                assertThat(nav.getDropletBoundsSnapshot()).isNotNull();
            });
        }
    }

    @Test @Config(qualifiers = "sw600dp") public void smoke02_mainActivityTablet() {
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            sc.onActivity(a -> {
                NavigationRailView rail = a.findViewById(R.id.navRailMain);
                assertThat(rail).isNotNull(); assertThat((View) a.findViewById(R.id.bottomNavMain)).isNull();
                rail.setSelectedItemId(R.id.nav_system); idle();
                assertThat(a.getSupportFragmentManager().findFragmentByTag(MainTab.SYSTEM.route)).isNotNull();
            });
        }
    }

    @Test public void smoke03_skinsAndInPlaceLanguage() {
        for (AppSkin sk : AppSkin.values()) {
            settingsRepository.setSkin(sk);
            try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
                sc.onActivity(a -> assertThat((View) a.findViewById(R.id.layoutAppRoot)).isNotNull());
            }
        }
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            MainActivity[] ref = {null};
            sc.onActivity(a -> {
                ref[0] = a; ((SpringBottomNavBar) a.findViewById(R.id.bottomNavMain)).selectTab(MainTab.MINE, false, true); idle();
                a.applyLanguageInPlace(LanguageMode.EN); idle();
                assertThat(((TextView) a.findViewById(R.id.tvMainHeaderTitle)).getText().toString()).isEqualTo("Me");
                a.applyLanguageInPlace(LanguageMode.ZH); idle();
                assertThat(((TextView) a.findViewById(R.id.tvMainHeaderTitle)).getText().toString()).isEqualTo("我");
            });
            sc.onActivity(a -> assertThat(a).isSameInstanceAs(ref[0]));
        }
        settingsRepository.setSkin(AppSkin.NONE); settingsRepository.setThemeMode(ThemeMode.SYSTEM); settingsRepository.setLanguageMode(LanguageMode.SYSTEM);
    }

    @Test public void smoke04_authToggle() {
        if (authRepository instanceof FakeAuthRepository f) f.emitSession(AuthSessionState.Unauthenticated.INSTANCE);
        try (ActivityScenario<AuthActivity> sc = ActivityScenario.launch(AuthActivity.createIntent(ctx, false))) {
            sc.onActivity(a -> {
                View confirm = a.findViewById(com.playhm.android.feature.auth.R.id.etConfirmPassword);
                assertThat(confirm.getVisibility()).isEqualTo(View.GONE);
                a.findViewById(com.playhm.android.feature.auth.R.id.btnAuthSwitchMode).performClick(); idle();
                assertThat(confirm.getVisibility()).isEqualTo(View.VISIBLE);
            });
        }
    }

    @Test public void smoke05_treeDetail() {
        try (ActivityScenario<TreeDetailActivity> sc = ActivityScenario.launch(TreeDetailActivity.createIntent(ctx, 150L, "开发环境"))) {
            sc.onActivity(a -> {
                idle();
                assertThat(((TextView) a.findViewById(com.playhm.android.feature.system.R.id.tvTreeDetailTitle)).getText().toString()).isEqualTo("开发环境");
            });
        }
    }

    @Test public void smoke06_webDetailReaderAndInvalid() {
        try (ActivityScenario<WebDetailActivity> sc = ActivityScenario.launch(WebDetailActivity.createIntent(ctx, "https://www.wanandroid.com/blog/show/2", "Guide"))) {
            sc.onActivity(a -> { idle(); assertThat(a.findViewById(com.playhm.android.feature.reader.R.id.scrollReaderContent).getVisibility()).isEqualTo(View.VISIBLE); });
        }
        try (ActivityScenario<WebDetailActivity> sc = ActivityScenario.launch(WebDetailActivity.createIntent(ctx, "javascript:alert(1)", "Evil"))) {
            sc.onActivity(a -> { idle(); assertThat(a.findViewById(com.playhm.android.feature.reader.R.id.layoutWebFallbackCard).getVisibility()).isEqualTo(View.VISIBLE); });
        }
    }

    @Test public void smoke07_labIndexAndAllTools() {
        try (ActivityScenario<LabActivity> sc = ActivityScenario.launch(LabActivity.createIntent(ctx, null))) {
            sc.onActivity(a -> {
                a.findViewById(com.playhm.android.feature.lab.R.id.cardLabStockFlashEntry).performClick();
                assertThat(shadowOf(a).getNextStartedActivity().getComponent().getClassName()).isEqualTo(StockFlashListActivity.class.getName());
            });
        }
        for (LabTool t : LabTool.values()) {
            try (ActivityScenario<LabActivity> sc = ActivityScenario.launch(LabActivity.createIntent(ctx, t))) {
                sc.onActivity(a -> {
                    idle();
                    assertThat(((FrameLayout) a.findViewById(com.playhm.android.feature.lab.R.id.containerLabScreen)).getChildCount()).isEqualTo(1);
                });
            }
        }
    }

    @Test public void smoke08_stockFlashListAndDetail() {
        Intent[] det = {null};
        try (ActivityScenario<StockFlashListActivity> sc = ActivityScenario.launch(StockFlashListActivity.createIntent(ctx))) {
            sc.onActivity(a -> {
                idle();
                RecyclerView rv = a.findViewById(com.playhm.android.feature.lab.R.id.rvStockFlash);
                assertThat(rv.getVisibility()).isEqualTo(View.VISIBLE);
                assertThat(((ConcatAdapter) rv.getAdapter()).getAdapters().get(0).getItemCount()).isEqualTo(30);
                rv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY));
                rv.layout(0, 0, 1080, 1920);
                rv.findViewHolderForAdapterPosition(0).itemView.performClick();
                det[0] = shadowOf(a).getNextStartedActivity();
            });
        }
        try (ActivityScenario<StockFlashDetailActivity> sc = ActivityScenario.launch(det[0])) {
            sc.onActivity(a -> assertThat(((TextView) a.findViewById(com.playhm.android.feature.lab.R.id.tvDetailTitle)).getText().toString()).isNotEmpty());
        }
    }

    @Test public void smoke09_marketSearch() {
        try (ActivityScenario<MarketSearchActivity> sc = ActivityScenario.launch(MarketSearchActivity.createIntent(ctx))) {
            sc.onActivity(a -> {
                idle();
                EditText et = a.findViewById(com.playhm.android.feature.market.R.id.etSearchQuery);
                et.setText("600519"); et.onEditorAction(EditorInfo.IME_ACTION_SEARCH); idle();
                RecyclerView rv = a.findViewById(com.playhm.android.feature.market.R.id.rvStockSearchResults);
                rv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY));
                rv.layout(0, 0, 1080, 1920);
                assertThat(rv.findViewHolderForAdapterPosition(0)).isNotNull();
            });
        }
    }

    @Test public void smoke10_watchlistRoomRoundTrip() {
        PlayHmDatabase db = Room.inMemoryDatabaseBuilder(ctx, PlayHmDatabase.class).allowMainThreadQueries().build();
        try {
            for (int i = 1; i <= 35; i++) {
                String code = String.format(Locale.US, "%06d", i);
                db.watchlistStockDao().upsert(new WatchlistStockEntity("sz"+code, code, "股"+i, StockMarketBoard.SZ_MAIN.name(), 10.0+i, 0.5, 2.5, 1000L+i));
            }
            assertThat(db.watchlistStockDao().getWatchlistPage(30, 0)).hasSize(30);
            assertThat(db.watchlistStockDao().getWatchlistPage(30, 30)).hasSize(5);
        } finally { db.close(); }
    }

    @Test public void smoke11_marketHubTabs() {
        try (ActivityScenario<MarketHubActivity> sc = ActivityScenario.launch(MarketHubActivity.createIntent(ctx))) {
            sc.onActivity(a -> {
                idle();
                ViewGroup tb = a.findViewById(com.playhm.android.feature.market.R.id.tabBarMarketHub);
                assertThat(tb.getChildCount()).isEqualTo(2);
                View content = a.findViewById(android.R.id.content);
                content.measure(
                    View.MeasureSpec.makeMeasureSpec(a.getResources().getDisplayMetrics().widthPixels, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(a.getResources().getDisplayMetrics().heightPixels, View.MeasureSpec.EXACTLY)
                );
                content.layout(0, 0, content.getMeasuredWidth(), content.getMeasuredHeight());
                idle();
                for (int i = 0; i < tb.getChildCount(); i++) {
                    ViewGroup col = (ViewGroup) tb.getChildAt(i);
                    TextView tv = (TextView) col.getChildAt(0);
                    assertThat(tv.getLayoutParams().width).isEqualTo(LinearLayout.LayoutParams.WRAP_CONTENT);
                    assertThat(tv.getWidth()).isGreaterThan(0);
                    assertThat((float) tv.getWidth()).isAtLeast(tv.getPaint().measureText(tv.getText().toString()));
                }
                tb.getChildAt(1).performClick(); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(900));
                assertThat(a.findViewById(com.playhm.android.feature.market.R.id.watchlistPaneMarketHub).getVisibility()).isEqualTo(View.VISIBLE);
                tb.getChildAt(0).performClick(); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(900));
                assertThat(a.findViewById(com.playhm.android.feature.market.R.id.swipeMarketHub).getVisibility()).isEqualTo(View.VISIBLE);
            });
        }
    }

    @Test public void smoke12_watchlistRowBinds() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        MarketWatchlistAdapter ad = new MarketWatchlistAdapter(x -> {}, x -> {});
        ad.setPalette(QuoteColors.from(a, QuoteColorScheme.RED_UP));
        ad.submitList(List.of(new WatchlistStockItem("sh600519", "600519", "贵州茅台", StockMarketBoard.SH_MAIN, 1528.0, 33.0, 2.21, 1L)));
        RecyclerView rv = new RecyclerView(a); rv.setLayoutManager(new LinearLayoutManager(a)); rv.setAdapter(ad);
        a.setContentView(rv); idle();
        rv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY));
        rv.layout(0, 0, 1080, 1920); idle();
        assertThat(rv.getChildCount()).isGreaterThan(0);
    }

    @Test public void smoke13_getStringArgsEnough() throws Exception {
        Path repo = Files.exists(Paths.get("gradlew")) ? Paths.get(".") : Paths.get("..");
        Pattern pos = Pattern.compile("%(\\d+)\\$[-+0-9.]*[a-zA-Z]");
        Pattern str = Pattern.compile("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>", Pattern.DOTALL);
        Map<String, Integer> req = new HashMap<>();
        Files.walk(repo).filter(p -> Files.isRegularFile(p) && p.getFileName().toString().equals("strings.xml")).forEach(p -> {
            try {
                Matcher m = str.matcher(new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
                while (m.find()) {
                    Matcher pm = pos.matcher(m.group(2)); int mx = 0;
                    while (pm.find()) mx = Math.max(mx, Integer.parseInt(pm.group(1)));
                    if (mx > 0) req.merge(m.group(1), mx, Math::max);
                }
            } catch (IOException ignored) { }
        });
        assertThat(req).isNotEmpty();
        Pattern call = Pattern.compile("getString\\(\\s*[\\w.]*R\\.string\\.(\\w+)((?:[^()]|\\([^()]*\\))*?)\\)");
        List<String> fails = new ArrayList<>();
        Files.walk(repo).filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".java") && !p.toString().contains("/build/")).forEach(p -> {
            try {
                String src = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                Matcher m = call.matcher(src);
                while (m.find()) {
                    Integer need = req.get(m.group(1)); if (need == null) continue;
                    String args = m.group(2); int depth = 0, given = 0;
                    for (char ch : args.toCharArray()) { if (ch=='(') depth++; else if (ch==')') depth--; else if (ch==',' && depth==0) given++; }
                    if (given < need) fails.add(p.getFileName() + ": " + m.group(1) + " got " + given + " need " + need);
                }
            } catch (IOException ignored) { }
        });
        assertThat(fails).isEmpty();
    }

    @Test public void smoke14_labReorderPersists() throws Exception {
        try (ActivityScenario<LabActivity> sc = ActivityScenario.launch(LabActivity.createIntent(ctx, null))) {
            sc.onActivity(a -> {
                idle();
                try {
                    List<LabTool> dragged = new ArrayList<>(List.of(LabTool.NET_TEST, LabTool.TODO));
                    for (LabTool t : LabTool.values()) if (t != LabTool.NET_TEST && t != LabTool.TODO) dragged.add(t);
                    Method m = LabActivity.class.getDeclaredMethod("onLabOrderChanged", List.class);
                    m.setAccessible(true); m.invoke(a, dragged); idle();
                } catch (Exception e) { throw new RuntimeException(e); }
            });
        }
        assertThat(settingsRepository.getUserSettings().getValue().labToolOrder.subList(0, 2)).containsExactly("NET_TEST", "TODO").inOrder();
        settingsRepository.setLabToolOrder(List.of());
    }
}
