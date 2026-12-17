package com.playhm.android.feature.lab;

import android.animation.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import androidx.activity.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.recyclerview.widget.*;
import androidx.viewpager2.widget.ViewPager2;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.model.UserSettings;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.view.SegmentedTabsView;
import com.playhm.android.feature.lab.databinding.ActivityLabBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;
import java.util.function.Consumer;
import javax.inject.Inject;

@AndroidEntryPoint
public class LabActivity extends AppCompatActivity {
    public static final String EXTRA_INITIAL_TOOL = "extra_initial_tool";
    private static final String KEY_ACTIVE_TOOL = "key_active_tool";
    @Nullable public static volatile Consumer<Context> marketEntryOpener;

    @NonNull public static Intent createIntent(@NonNull Context c) { return createIntent(c, null); }

    @NonNull public static Intent createIntent(@NonNull Context c, @Nullable LabTool tool) {
        Intent i = new Intent(c, LabActivity.class);
        if (tool != null) i.putExtra(EXTRA_INITIAL_TOOL, tool.name());
        return i;
    }

    private static final class Todo { final long id; final String text; boolean done; Todo(long i, String t, boolean d) { id=i; text=t; done=d; } }
    private static final class Goal { final long id; final String title; int prog; Goal(long i, String t, int p) { id=i; title=t; prog=p; } }

    @Inject SettingsRepository settingsRepository;
    @Inject NetTestRepository netTestRepository;
    @Inject PlayHmExecutors executors;

    private ActivityLabBinding b;
    @Nullable private LabTool activeTool;
    @Nullable private LabToolReorderAdapter toolAdapter;
    private List<String> storedOrder = Collections.emptyList();
    private boolean reorderHintShown;
    private final List<Todo> todos = new ArrayList<>(List.of(
        new Todo(1, "Complete Clean Architecture modularization", true),
        new Todo(2, "Verify SSRF 7-gate Article Reader", true),
        new Todo(3, "Explore all 7 holiday skins in Light & Dark", false)
    ));
    private String todoFilter = "ALL";
    private final List<Goal> goals = new ArrayList<>(List.of(
        new Goal(1, "Java 17 & Android Architecture Mastery", 85),
        new Goal(2, "HarmonyOS <-> Android 1:1 Parity", 100),
        new Goal(3, "Custom View & Spring Physics Polish", 70)
    ));

    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        storedOrder = st.labToolOrder;
        b = ActivityLabBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorLab.setSkin(st.skin);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutLabRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        b.btnLabBack.setOnClickListener(v -> handleBack());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) { @Override public void handleOnBackPressed() { handleBack(); } });
        String init = s != null ? s.getString(KEY_ACTIVE_TOOL) : getIntent().getStringExtra(EXTRA_INITIAL_TOOL);
        LabTool t = null;
        if (init != null) for (LabTool x : LabTool.values()) if (x.name().equals(init)) t = x;
        openTool(t);
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out); if (activeTool != null) out.putString(KEY_ACTIVE_TOOL, activeTool.name());
    }
    private void handleBack() { if (activeTool != null) openTool(null); else finish(); }

    private void openTool(@Nullable LabTool tool) {
        activeTool = tool;
        b.tvLabHeaderTitle.setText(tool == null ? com.playhm.android.core.designsystem.R.string.lab_title : tool.titleRes);
        if (tool != null) toolAdapter = null;
        b.containerLabScreen.removeAllViews();
        View v = tool == null ? buildIndex() : switch (tool) {
            case CALCULATOR -> buildCalc();
            case PIXEL_CONVERTER -> buildPixel();
            case PROVINCE_CITY -> buildProvince();
            case LUCKY_DRAW -> buildLucky();
            case TODO -> buildTodo();
            case GOALS -> buildGoals();
            case SWIPER -> buildSwiper();
            case NAV_DEMO -> buildNav();
            case NET_TEST -> buildNet();
        };
        b.containerLabScreen.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private View buildIndex() {
        ScrollView sc = new ScrollView(this); sc.setId(R.id.layoutLabIndexScroll);
        LinearLayout root = col(dp(16), dp(8), dp(16), dp(28));
        root.addView(tv(getString(com.playhm.android.core.designsystem.R.string.lab_subtitle), 13, attr(com.playhm.android.core.designsystem.R.attr.palTextSecondary), false, dp(2), 0, dp(2), dp(12)));
        root.addView(buildFlashCard());
        TextView hint = tv(getString(com.playhm.android.core.designsystem.R.string.lab_reorder_hint), 11.5f, attr(com.playhm.android.core.designsystem.R.attr.palTextTertiary), false, dp(2), dp(2), dp(2), dp(8));
        hint.setId(R.id.tvLabReorderHint); root.addView(hint);
        LabToolReorderAdapter ad = new LabToolReorderAdapter(this, LabToolOrdering.normalize(storedOrder, Arrays.asList(LabTool.values())), this::openTool);
        ad.setCustomOrder(!storedOrder.isEmpty()); toolAdapter = ad;
        RecyclerView rv = new RecyclerView(this); rv.setId(R.id.rvLabTools); rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false); DefaultItemAnimator anim = new DefaultItemAnimator(); anim.setMoveDuration(210L); anim.setChangeDuration(160L); anim.setAddDuration(160L); anim.setRemoveDuration(160L); rv.setItemAnimator(anim); rv.setAdapter(ad);
        rv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new LabToolDragHelper(rv, dr -> sc.requestDisallowInterceptTouchEvent(dr), this::onLabOrderChanged);
        root.addView(rv);
        root.addView(buildMarketCard());
        sc.addView(root); return sc;
    }

    private void onLabOrderChanged(@NonNull List<LabTool> ord) {
        List<String> enc = LabToolOrdering.encode(ord); if (enc.equals(storedOrder)) return;
        storedOrder = enc; if (toolAdapter != null) toolAdapter.setCustomOrder(!enc.isEmpty());
        executors.io.execute(() -> settingsRepository.setLabToolOrder(enc));
        if (!reorderHintShown) { reorderHintShown = true; Toast.makeText(this, com.playhm.android.core.designsystem.R.string.lab_reorder_saved, Toast.LENGTH_SHORT).show(); }
    }

    private View buildMarketCard() {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card); card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6); lp.bottomMargin = dp(10); card.setLayoutParams(lp);
        card.setOnClickListener(v -> {
            if (marketEntryOpener != null) marketEntryOpener.accept(this);
            else Toast.makeText(this, com.playhm.android.core.designsystem.R.string.market_entry_unavailable, Toast.LENGTH_SHORT).show();
        });
        TextView bg = pillBtn("A股", true, 12); bg.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout tc = col(0,0,0,0); LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); tlp.setMarginStart(dp(14)); tc.setLayoutParams(tlp);
        tc.addView(tv(getString(com.playhm.android.core.designsystem.R.string.market_lab_entry_title), 15, attr(com.playhm.android.core.designsystem.R.attr.palTextPrimary), true, 0,0,0,0));
        tc.addView(tv(getString(com.playhm.android.core.designsystem.R.string.market_lab_entry_desc), 12, attr(com.playhm.android.core.designsystem.R.attr.palTextSecondary), false, 0,0,0,0));
        card.addView(bg); card.addView(tc); card.addView(tv("›", 20, attr(com.playhm.android.core.designsystem.R.attr.palTextTertiary), false, 0,0,0,0));
        return card;
    }

    private View buildFlashCard() {
        int ac = attr(com.playhm.android.core.designsystem.R.attr.palAccent);
        LinearLayout card = new LinearLayout(this); card.setId(R.id.cardLabStockFlashEntry); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(dp(18)); gd.setColor(attr(com.playhm.android.core.designsystem.R.attr.palCard)); gd.setStroke(dp(1), ac);
        card.setBackground(gd); card.setPadding(dp(14), dp(15), dp(14), dp(15));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.bottomMargin = dp(12); card.setLayoutParams(lp);
        card.setOnClickListener(v -> startActivity(StockFlashListActivity.createIntent(this)));
        TextView bg = pillBtn("24H", true, 12); bg.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout tc = col(0,0,0,0); LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); tlp.setMarginStart(dp(14)); tc.setLayoutParams(tlp);
        LinearLayout tr = new LinearLayout(this); tr.setOrientation(LinearLayout.HORIZONTAL); tr.setGravity(Gravity.CENTER_VERTICAL);
        tr.addView(tv(getString(com.playhm.android.core.designsystem.R.string.lab_stock_flash_title), 15.5f, attr(com.playhm.android.core.designsystem.R.attr.palTextPrimary), true, 0,0,0,0));
        TextView live = pillBtn("LIVE", true, 9.5f); live.setPadding(dp(6), dp(1), dp(6), dp(1));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); llp.setMarginStart(dp(8)); live.setLayoutParams(llp); tr.addView(live);
        View sp = new View(this); sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f)); tr.addView(sp);
        LinearLayout sb = new LinearLayout(this); sb.setId(R.id.btnLabStockSearch); sb.setGravity(Gravity.CENTER_VERTICAL); sb.setPadding(dp(9), dp(4), dp(9), dp(4));
        GradientDrawable sgd = new GradientDrawable(); sgd.setCornerRadius(dp(999)); sgd.setColor(attr(com.playhm.android.core.designsystem.R.attr.palPill)); sgd.setStroke(dp(1), ac); sb.setBackground(sgd);
        sb.addView(tv("🔍 " + getString(com.playhm.android.core.designsystem.R.string.stock_search_entry_short), 11.5f, ac, true, 0,0,0,0));
        sb.setOnClickListener(v -> {
            if (StockFlashListActivity.stockSearchOpener != null) StockFlashListActivity.stockSearchOpener.accept(this);
            else Toast.makeText(this, com.playhm.android.core.designsystem.R.string.market_entry_unavailable, Toast.LENGTH_SHORT).show();
        });
        tr.addView(sb); tc.addView(tr);
        tc.addView(tv(getString(com.playhm.android.core.designsystem.R.string.lab_stock_flash_desc), 12, attr(com.playhm.android.core.designsystem.R.attr.palTextSecondary), false, 0, dp(4), 0, 0));
        card.addView(bg); card.addView(tc); card.addView(tv("›", 20, ac, false, 0,0,0,0));
        return card;
    }

    private View buildCalc() {
        CalculatorState[] st = { new CalculatorState() };
        LinearLayout wrap = col(dp(16), dp(12), dp(16), dp(24));
        LinearLayout card = col(dp(18), dp(18), dp(18), dp(18)); card.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card_lg);
        TextView expr = tv("", 13, attr(com.playhm.android.core.designsystem.R.attr.palTextTertiary), false, 0,0,0,0); expr.setGravity(Gravity.END);
        TextView disp = tv("0", 36, attr(com.playhm.android.core.designsystem.R.attr.palTextPrimary), true, 0, dp(6), 0, dp(16)); disp.setGravity(Gravity.END); disp.setTypeface(Typeface.MONOSPACE);
        card.addView(expr); card.addView(disp);
        String[][] rows = {{"AC","±","%","÷"},{"7","8","9","×"},{"4","5","6","−"},{"1","2","3","+"},{"0",".","="}};
        for (String[] rk : rows) {
            LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); rlp.topMargin = dp(8); r.setLayoutParams(rlp);
            for (int i = 0; i < rk.length; i++) {
                String k = rk[i]; boolean op = Set.of("÷","×","−","+","=").contains(k);
                TextView btn = pillBtn(k, op, 18);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(54), "0".equals(k) ? 2f : 1f); if (i > 0) blp.setMarginStart(dp(8)); btn.setLayoutParams(blp);
                btn.setOnClickListener(v -> {
                    st[0] = switch (k) { case "AC" -> st[0].clearAll(); case "±" -> st[0].toggleSign(); case "%" -> st[0].percent(); case "." -> st[0].inputDot();
                        case "+" -> st[0].applyOperator('+'); case "−" -> st[0].applyOperator('-'); case "×" -> st[0].applyOperator('*'); case "÷" -> st[0].applyOperator('/');
                        case "=" -> st[0].evaluateEquals(); default -> st[0].inputDigit(k.charAt(0)); };
                    disp.setText(st[0].display);
                    expr.setText(st[0].accumulator != null && st[0].pendingOp != null ? CalculatorState.formatNumber(st[0].accumulator) + " " + st[0].pendingOp : "");
                });
                r.addView(btn);
            }
            card.addView(r);
        }
        wrap.addView(card); return wrap;
    }

    private View buildPixel() {
        ScrollView sc = new ScrollView(this); LinearLayout root = col(dp(16), dp(12), dp(16), dp(24));
        LinearLayout card = col(dp(18), dp(18), dp(18), dp(18)); card.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card_lg);
        String[] unit = {"px"}; double[] dens = {3.0}, val = {108.0};
        LinearLayout outBox = col(0, dp(14), 0, 0);
        Runnable refresh = () -> {
            outBox.removeAllViews();
            double px = PixelUnitConverter.toPx(val[0], unit[0], dens[0], 1.0, 1080.0, 720.0);
            PixelUnitConverter.ConversionOutput o = PixelUnitConverter.convertFromPx(px, dens[0], 1.0, 1080.0, 720.0);
            String[] ls = {"px (Physical Pixels)","vp / dp (Density Independent)","fp / sp (Scaled Font)","lpx (720 Design Width)"};
            double[] vs = {o.px, o.vp, o.fp, o.lpx};
            for (int i = 0; i < 4; i++) {
                LinearLayout r = new LinearLayout(this); r.setPadding(0, dp(8), 0, dp(8));
                TextView l = tv(ls[i], 13, attr(com.playhm.android.core.designsystem.R.attr.palTextSecondary), false, 0,0,0,0); l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView v = tv(String.format(Locale.US, "%.2f", vs[i]), 15, attr(com.playhm.android.core.designsystem.R.attr.palAccent), true, 0,0,0,0); v.setTypeface(Typeface.MONOSPACE);
                r.addView(l); r.addView(v); outBox.addView(r);
            }
        };
        SegmentedTabsView us = new SegmentedTabsView(this); us.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
        us.setSegments(List.of(new SegmentedTabsView.Segment<>("px","px"), new SegmentedTabsView.Segment<>("vp","vp/dp"), new SegmentedTabsView.Segment<>("fp","fp/sp"), new SegmentedTabsView.Segment<>("lpx","lpx")), "px", u -> { unit[0]=u; refresh.run(); });
        EditText et = input("108"); et.setText("108"); et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)); elp.topMargin = dp(12); et.setLayoutParams(elp);
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {} @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { try { val[0] = Double.parseDouble(s.toString()); } catch (Exception e) { val[0] = 0; } refresh.run(); }
        });
        SegmentedTabsView ds = new SegmentedTabsView(this); LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34)); dlp.topMargin = dp(10); ds.setLayoutParams(dlp);
        ds.setSegments(List.of(new SegmentedTabsView.Segment<>(2.0,"2.0x (xhdpi)"), new SegmentedTabsView.Segment<>(3.0,"3.0x (xxhdpi)"), new SegmentedTabsView.Segment<>(3.5,"3.5x (xxxhdpi)")), 3.0, d -> { dens[0]=d; refresh.run(); });
        card.addView(us); card.addView(et); card.addView(ds); card.addView(outBox); refresh.run();
        root.addView(card); sc.addView(root); return sc;
    }

    private View buildProvince() {
        int[] sel = {0, 0}; LinearLayout wrap = col(dp(16), dp(12), dp(16), dp(24));
        TextView ban = tv("", 14, attr(com.playhm.android.core.designsystem.R.attr.palAccent), true, dp(14), dp(12), dp(14), dp(12));
        ban.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card); wrap.addView(ban);
        LinearLayout cols = new LinearLayout(this); LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f); clp.topMargin = dp(12); cols.setLayoutParams(clp);
        LinearLayout pl = col(0,0,0,0), cl = col(0,0,0,0);
        Runnable[] ref = {null};
        ref[0] = () -> {
            LabDatasets.ProvinceData p = LabDatasets.PROVINCES.get(sel[0]);
            ban.setText(p.name + " · " + p.cities.get(Math.min(sel[1], p.cities.size()-1)));
            pl.removeAllViews(); cl.removeAllViews();
            for (int i = 0; i < LabDatasets.PROVINCES.size(); i++) {
                final int idx = i; boolean on = i == sel[0];
                TextView t = tv(LabDatasets.PROVINCES.get(i).name, 14, attr(on ? com.playhm.android.core.designsystem.R.attr.palAccent : com.playhm.android.core.designsystem.R.attr.palTextPrimary), on, dp(12), dp(12), dp(12), dp(12));
                t.setBackgroundResource(on ? com.playhm.android.core.designsystem.R.drawable.bg_pill_selected : 0);
                t.setOnClickListener(v -> { sel[0]=idx; sel[1]=0; ref[0].run(); }); pl.addView(t);
            }
            for (int i = 0; i < p.cities.size(); i++) {
                final int idx = i; boolean on = i == sel[1];
                TextView t = tv(p.cities.get(i), 14, attr(on ? com.playhm.android.core.designsystem.R.attr.palAccent : com.playhm.android.core.designsystem.R.attr.palTextSecondary), on, dp(12), dp(12), dp(12), dp(12));
                t.setBackgroundResource(on ? com.playhm.android.core.designsystem.R.drawable.bg_pill_selected : 0);
                t.setOnClickListener(v -> { sel[1]=idx; ref[0].run(); }); cl.addView(t);
            }
        };
        ScrollView ls = new ScrollView(this); ls.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card); ls.setPadding(dp(8),dp(8),dp(8),dp(8));
        ls.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)); ls.addView(pl);
        ScrollView rs = new ScrollView(this); rs.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card); rs.setPadding(dp(8),dp(8),dp(8),dp(8));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.2f); rlp.setMarginStart(dp(12)); rs.setLayoutParams(rlp); rs.addView(cl);
        cols.addView(ls); cols.addView(rs); wrap.addView(cols); ref[0].run(); return wrap;
    }

    private View buildLucky() {
        boolean en = "en".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        LinearLayout wrap = col(dp(16), dp(16), dp(16), dp(24)); wrap.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView res = tv(getString(com.playhm.android.core.designsystem.R.string.lab_lucky_desc), 15, attr(com.playhm.android.core.designsystem.R.attr.palAccent), true, 0,0,0,dp(16));
        wrap.addView(res);
        GridLayout g = new GridLayout(this); g.setRowCount(3); g.setColumnCount(3); g.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card_lg); g.setPadding(dp(12),dp(12),dp(12),dp(12));
        List<Integer> perim = List.of(0,1,2,5,8,7,6,3); TextView[] slots = new TextView[8]; boolean[] spin = {false};
        for (int i = 0; i < 9; i++) {
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(); lp.width = dp(92); lp.height = dp(82); lp.setMargins(dp(4),dp(4),dp(4),dp(4));
            if (i == 4) {
                TextView go = pillBtn("GO", true, 18); go.setLayoutParams(lp);
                go.setOnClickListener(v -> {
                    if (spin[0]) return; spin[0] = true; int win = new Random().nextInt(8);
                    ValueAnimator a = ValueAnimator.ofInt(0, 24 + win); a.setDuration(2800); a.setInterpolator(new DecelerateInterpolator(2.2f));
                    a.addUpdateListener(an -> { int act = (int) an.getAnimatedValue() % 8; for (int k=0;k<8;k++) { slots[k].setBackgroundResource(k==act ? com.playhm.android.core.designsystem.R.drawable.bg_accent_pill_button : com.playhm.android.core.designsystem.R.drawable.bg_pill_unselected); slots[k].setTextColor(k==act ? Color.WHITE : attr(com.playhm.android.core.designsystem.R.attr.palTextPrimary)); } });
                    a.addListener(new AnimatorListenerAdapter() { @Override public void onAnimationEnd(Animator an) { spin[0] = false; LabDatasets.PrizeSlot ps = LabDatasets.PRIZE_SLOTS.get(win); res.setText("🎉 " + (en ? ps.labelEn : ps.labelZh)); } });
                    a.start();
                });
                g.addView(go);
            } else {
                int pi = perim.indexOf(i); LabDatasets.PrizeSlot ps = LabDatasets.PRIZE_SLOTS.get(pi);
                TextView ct = pillBtn(en ? ps.labelEn : ps.labelZh, false, 12); ct.setLayoutParams(lp); slots[pi] = ct; g.addView(ct);
            }
        }
        wrap.addView(g); return wrap;
    }

    private View buildTodo() {
        ScrollView sc = new ScrollView(this); LinearLayout root = col(dp(16), dp(12), dp(16), dp(24));
        LinearLayout ir = new LinearLayout(this); ir.setGravity(Gravity.CENTER_VERTICAL);
        EditText et = input(getString(com.playhm.android.core.designsystem.R.string.lab_todo_title) + "…"); et.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        LinearLayout box = col(0, dp(10), 0, 0);
        Runnable[] ref = {null};
        ref[0] = () -> {
            box.removeAllViews();
            for (Todo t : new ArrayList<>(todos)) {
                if ("ACTIVE".equals(todoFilter) && t.done) continue;
                if ("DONE".equals(todoFilter) && !t.done) continue;
                LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card); row.setPadding(dp(12),dp(8),dp(12),dp(8));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); rlp.bottomMargin = dp(8); row.setLayoutParams(rlp);
                CheckBox cb = new CheckBox(this); cb.setChecked(t.done); cb.setOnCheckedChangeListener((x, ch) -> { t.done = ch; ref[0].run(); });
                TextView l = tv(t.text, 14, attr(t.done ? com.playhm.android.core.designsystem.R.attr.palTextTertiary : com.playhm.android.core.designsystem.R.attr.palTextPrimary), false, 0,0,0,0);
                l.getPaint().setStrikeThruText(t.done); l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView del = tv("✕", 14, attr(com.playhm.android.core.designsystem.R.attr.palTextTertiary), false, dp(8),dp(4),dp(8),dp(4)); del.setOnClickListener(v -> { todos.remove(t); ref[0].run(); });
                row.addView(cb); row.addView(l); row.addView(del); box.addView(row);
            }
        };
        TextView add = pillBtn("+", true, 20); LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(44), dp(42)); alp.setMarginStart(dp(8)); add.setLayoutParams(alp);
        add.setOnClickListener(v -> { String tx = et.getText().toString().trim(); if (!tx.isEmpty()) { todos.add(0, new Todo(System.nanoTime(), tx, false)); et.setText(""); ref[0].run(); } });
        ir.addView(et); ir.addView(add); root.addView(ir);
        SegmentedTabsView fs = new SegmentedTabsView(this); LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)); flp.topMargin = dp(12); fs.setLayoutParams(flp);
        fs.setSegments(List.of(new SegmentedTabsView.Segment<>("ALL","All"), new SegmentedTabsView.Segment<>("ACTIVE","Active"), new SegmentedTabsView.Segment<>("DONE","Done")), todoFilter, f -> { todoFilter=f; ref[0].run(); });
        root.addView(fs); root.addView(box); ref[0].run(); sc.addView(root); return sc;
    }

    private View buildGoals() {
        ScrollView sc = new ScrollView(this); LinearLayout root = col(dp(16), dp(12), dp(16), dp(24));
        TextView ov = tv("", 15, attr(com.playhm.android.core.designsystem.R.attr.palAccent), true, dp(14), dp(12), dp(14), dp(12)); ov.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card);
        LinearLayout ir = new LinearLayout(this); ir.setGravity(Gravity.CENTER_VERTICAL); LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); ilp.topMargin = dp(10); ir.setLayoutParams(ilp);
        EditText et = input(getString(com.playhm.android.core.designsystem.R.string.lab_goals_title) + "…"); et.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        LinearLayout box = col(0, dp(12), 0, 0);
        Runnable[] ref = {null};
        ref[0] = () -> {
            int sum = 0; for (Goal g : goals) sum += g.prog;
            ov.setText(getString(com.playhm.android.core.designsystem.R.string.lab_goals_title) + ": " + (goals.isEmpty() ? 0 : sum / goals.size()) + "%");
            box.removeAllViews();
            for (Goal g : new ArrayList<>(goals)) {
                LinearLayout c = col(dp(14),dp(14),dp(14),dp(14)); c.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); clp.bottomMargin = dp(10); c.setLayoutParams(clp);
                LinearLayout tr = new LinearLayout(this); tr.setGravity(Gravity.CENTER_VERTICAL);
                TextView pt = tv(g.title + " — " + g.prog + "%", 14, attr(com.playhm.android.core.designsystem.R.attr.palTextPrimary), true, 0,0,0,0); pt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView sb = tv("+10%", 12, attr(com.playhm.android.core.designsystem.R.attr.palAccent), true, dp(10),dp(5),dp(10),dp(5)); sb.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_pill_selected);
                sb.setOnClickListener(v -> { g.prog = Math.min(100, g.prog + 10); ref[0].run(); });
                TextView dl = tv("✕", 14, attr(com.playhm.android.core.designsystem.R.attr.palTextTertiary), false, dp(10),dp(4),dp(4),dp(4)); dl.setOnClickListener(v -> { goals.remove(g); ref[0].run(); });
                tr.addView(pt); tr.addView(sb); tr.addView(dl); c.addView(tr);
                SeekBar sk = new SeekBar(this); sk.setMax(100); sk.setProgress(g.prog);
                sk.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onProgressChanged(SeekBar s, int p, boolean u) { if (!u) return; g.prog = p; pt.setText(g.title + " — " + p + "%"); int sm = 0; for (Goal it : goals) sm += it.prog; ov.setText(getString(com.playhm.android.core.designsystem.R.string.lab_goals_title) + ": " + (goals.isEmpty() ? 0 : sm / goals.size()) + "%"); }
                    @Override public void onStartTrackingTouch(SeekBar s) {} @Override public void onStopTrackingTouch(SeekBar s) { ref[0].run(); }
                });
                c.addView(sk); box.addView(c);
            }
        };
        TextView add = pillBtn("+", true, 20); LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(44), dp(42)); alp.setMarginStart(dp(8)); add.setLayoutParams(alp);
        add.setOnClickListener(v -> { String tx = et.getText().toString().trim(); if (!tx.isEmpty()) { goals.add(new Goal(System.nanoTime(), tx, 0)); et.setText(""); ref[0].run(); } });
        ir.addView(et); ir.addView(add); root.addView(ov); root.addView(ir); root.addView(box); ref[0].run(); sc.addView(root); return sc;
    }

    private View buildSwiper() {
        String[] ts = {"Liquid Glass Material","7 Holiday Skins","SSRF-Guarded Reader","Spring Physics Shell"};
        String[] ss = {"Translucent multi-layer glass surfaces","Spring Festival, Christmas, Halloween, Mid-Autumn, Qixi, Duanwu","7-gate IP/DNS/redirect validation + Jsoup AST sanitizer","DynamicAnimation SpringForce sliding capsule indicator"};
        int[] cs = {0xFFE8423F, 0xFF1F7A4C, 0xFF2563EB, 0xFF9333EA};
        LinearLayout w = col(dp(16),dp(16),dp(16),dp(24));
        TextView ind = tv("1 / 4", 13, attr(com.playhm.android.core.designsystem.R.attr.palTextSecondary), false, 0,dp(12),0,0); ind.setGravity(Gravity.CENTER);
        ViewPager2 vp = new ViewPager2(this); vp.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));
        vp.setAdapter(new RecyclerView.Adapter<>() {
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int vt) {
                LinearLayout b = col(dp(22),dp(22),dp(22),dp(22)); b.setGravity(Gravity.BOTTOM); b.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                return new RecyclerView.ViewHolder(b) {};
            }
            @Override public int getItemCount() { return 4; }
            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int i) {
                LinearLayout b = (LinearLayout) h.itemView; b.removeAllViews();
                GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{cs[i], 0xFF111827}); gd.setCornerRadius(dp(20)); b.setBackground(gd);
                b.addView(tv(ts[i], 20, Color.WHITE, true, 0,0,0,0)); b.addView(tv(ss[i], 13, 0xDDFFFFFF, false, 0,dp(6),0,0));
            }
        });
        vp.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() { @Override public void onPageSelected(int p) { ind.setText((p+1) + " / 4"); } });
        w.addView(vp); w.addView(ind); return w;
    }

    private View buildNav() {
        List<String> stk = new ArrayList<>(List.of("RootPage(Home)")); int[] seq = {1};
        LinearLayout w = col(dp(16),dp(12),dp(16),dp(24));
        LinearLayout box = col(dp(16),dp(16),dp(16),dp(16)); box.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card_lg);
        Runnable ref = () -> {
            box.removeAllViews();
            for (int i = stk.size()-1; i >= 0; i--) {
                boolean top = i == stk.size()-1;
                TextView t = tv((top ? "● TOP  " : "  ↑    ") + stk.get(i), 13.5f, attr(top ? com.playhm.android.core.designsystem.R.attr.palAccent : com.playhm.android.core.designsystem.R.attr.palTextSecondary), top, dp(12),dp(10),dp(12),dp(10));
                t.setTypeface(Typeface.MONOSPACE); t.setBackgroundResource(top ? com.playhm.android.core.designsystem.R.drawable.bg_pill_selected : 0); box.addView(t);
            }
        };
        LinearLayout ar = new LinearLayout(this); LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); alp.bottomMargin = dp(12); ar.setLayoutParams(alp);
        String[] ls = {"Push","Pop","Replace","Reset"};
        Runnable[] fs = { () -> stk.add("DetailPage#"+seq[0]++), () -> { if (stk.size()>1) stk.remove(stk.size()-1); }, () -> stk.set(stk.size()-1, "ReplacedPage#"+seq[0]++), () -> { stk.clear(); stk.add("RootPage(Home)"); } };
        for (int i = 0; i < 4; i++) {
            final int idx = i; TextView bt = pillBtn(ls[i], i==0, 13);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(38), 1f); if (i>0) blp.setMarginStart(dp(6)); bt.setLayoutParams(blp);
            bt.setOnClickListener(v -> { fs[idx].run(); ref.run(); }); ar.addView(bt);
        }
        w.addView(ar); w.addView(box); ref.run(); return w;
    }

    private View buildNet() {
        ScrollView sc = new ScrollView(this); LinearLayout root = col(dp(16),dp(12),dp(16),dp(24));
        LinearLayout br = new LinearLayout(this); ProgressBar pb = new ProgressBar(this); pb.setVisibility(View.GONE);
        TextView out = tv("Tap GET or POST to inspect latency, status code, and JSON echo payload.", 12, attr(com.playhm.android.core.designsystem.R.attr.palTextPrimary), false, dp(14),dp(14),dp(14),dp(14));
        out.setTypeface(Typeface.MONOSPACE); out.setTextIsSelectable(true); out.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_card_lg);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); olp.topMargin = dp(12); out.setLayoutParams(olp);
        Consumer<Integer> run = mode -> {
            pb.setVisibility(View.VISIBLE);
            executors.io.execute(() -> {
                String txt;
                if (mode == 0) {
                    AppResult<HttpBinRawEcho> r = netTestRepository.runGetRaw();
                    txt = r instanceof AppResult.Success<HttpBinRawEcho> ok ? "Mode: GET /get (Raw)\nHTTP: " + ok.data.status + "\nLatency: " + ok.data.costMs + " ms\n\n" + ok.data.body
                        : "Request failed:\n" + UiExtensions.toFriendlyMessage(((AppResult.Error<HttpBinRawEcho>) r).error, this);
                } else if (mode == 1) {
                    AppResult<HttpBinTypedEcho> r = netTestRepository.runGetTyped();
                    txt = r instanceof AppResult.Success<HttpBinTypedEcho> ok ? "Mode: GET /get (Typed)\nURL: " + ok.data.url + "\nOrigin: " + ok.data.origin
                        : "Request failed:\n" + UiExtensions.toFriendlyMessage(((AppResult.Error<HttpBinTypedEcho>) r).error, this);
                } else {
                    AppResult<HttpBinRawEcho> r = netTestRepository.runPostJson("PlayHM-Android-Java", "Java 17 + Hilt + OkHttp");
                    txt = r instanceof AppResult.Success<HttpBinRawEcho> ok ? "Mode: POST /post (JSON)\nHTTP: " + ok.data.status + "\nLatency: " + ok.data.costMs + " ms\n\n" + ok.data.body
                        : "Request failed:\n" + UiExtensions.toFriendlyMessage(((AppResult.Error<HttpBinRawEcho>) r).error, this);
                }
                executors.postMain(() -> { pb.setVisibility(View.GONE); out.setText(txt); });
            });
        };
        String[] ls = {"GET Raw","GET Typed","POST JSON"};
        for (int i = 0; i < 3; i++) {
            final int m = i; TextView bt = pillBtn(ls[i], i==0, 13);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f); if (i>0) lp.setMarginStart(dp(6)); bt.setLayoutParams(lp);
            bt.setOnClickListener(v -> run.accept(m)); br.addView(bt);
        }
        root.addView(br); root.addView(pb); root.addView(out); sc.addView(root); return sc;
    }

    private LinearLayout col(int l, int t, int r, int bo) { LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL); ll.setPadding(l,t,r,bo); return ll; }
    private TextView tv(String tx, float sp, int col, boolean bold, int l, int t, int r, int bo) {
        TextView v = new TextView(this); v.setText(tx); v.setTextSize(sp); v.setTextColor(col); v.getPaint().setFakeBoldText(bold); v.setPadding(l,t,r,bo); return v;
    }
    private TextView pillBtn(String tx, boolean acc, float sp) {
        TextView v = new TextView(this); v.setText(tx); v.setGravity(Gravity.CENTER); v.setTextSize(sp); v.getPaint().setFakeBoldText(true);
        v.setTextColor(acc ? Color.WHITE : attr(com.playhm.android.core.designsystem.R.attr.palTextPrimary));
        v.setBackgroundResource(acc ? com.playhm.android.core.designsystem.R.drawable.bg_accent_pill_button : com.playhm.android.core.designsystem.R.drawable.bg_pill_unselected);
        return v;
    }
    private EditText input(String hint) {
        EditText e = new EditText(this); e.setHint(hint); e.setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_glass_input);
        e.setPadding(dp(12),dp(8),dp(12),dp(8)); e.setTextColor(attr(com.playhm.android.core.designsystem.R.attr.palTextPrimary));
        e.setHintTextColor(attr(com.playhm.android.core.designsystem.R.attr.palTextTertiary)); return e;
    }
    private int attr(int r) { return PlayHmThemeManager.resolveAttrColor(this, r); }
    private int dp(int v) { return UiExtensions.dp(this, v); }
}
