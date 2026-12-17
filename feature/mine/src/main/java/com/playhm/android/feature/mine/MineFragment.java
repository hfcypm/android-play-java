package com.playhm.android.feature.mine;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.playhm.android.core.common.clock.PlayHmTime;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.model.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.navigation.PlayHmNavigator;
import com.playhm.android.core.ui.view.*;
import com.playhm.android.feature.mine.databinding.*;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;

@AndroidEntryPoint
public class MineFragment extends Fragment {
    private FragmentMineBinding b;
    private MineViewModel vm;
    @Nullable private String renderedSkinKey;
    @Nullable private Integer pendingScrollY;

    @Nullable public Integer snapshotScrollPosition() { return b != null ? b.scrollMineRoot.getScrollY() : null; }
    public void scheduleScrollPositionRestore(int y) { pendingScrollY = y; }

    @NonNull @Override public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentMineBinding.inflate(inf, c, false); renderedSkinKey = null; return b.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle s) {
        super.onViewCreated(view, s);
        vm = new ViewModelProvider(this).get(MineViewModel.class);
        setupControls();
        if (pendingScrollY != null && pendingScrollY > 0) {
            int y = pendingScrollY; pendingScrollY = null;
            b.scrollMineRoot.post(() -> { if (b != null) b.scrollMineRoot.scrollTo(0, y); });
        }
        UiExtensions.observe(getViewLifecycleOwner(), vm.uiState, st -> {
            renderUserCard(st.session); renderCoinCard(st); renderReadingStats(st); renderContentCard(st);
            b.segmentedLanguage.selectKey(st.settings.languageMode, false);
            b.segmentedTheme.selectKey(st.settings.themeMode, false);
            b.segmentedMineContent.selectKey(st.internal.activeTab, false);
            String sk = st.settings.skin.name() + "_" + getResources().getConfiguration().uiMode + "_" + getResources().getConfiguration().screenWidthDp;
            if (!sk.equals(renderedSkinKey)) { renderedSkinKey = sk; renderSkinSwatches(st.settings.skin); }
        });
        UiExtensions.observeEvents(getViewLifecycleOwner(), vm.events, ev -> {
            if (ev instanceof MineUiEvent.ToastRes r) UiExtensions.showToast(this, getString(r.resId));
            else if (ev instanceof MineUiEvent.ToastError e) UiExtensions.showToast(this, UiExtensions.toFriendlyMessage(e.error, requireContext()));
            else if (ev instanceof MineUiEvent.RequireLogin) { PlayHmNavigator n = PlayHmNavigator.find(requireContext()); if (n != null) n.openLogin(); }
        });
    }

    @Override public void onResume() { super.onResume(); vm.refreshProfileAndAuthedData(false); }

    private void setupControls() {
        b.btnGuestSignIn.setOnClickListener(v -> { PlayHmNavigator n = PlayHmNavigator.find(requireContext()); if (n != null) n.openLogin(); });
        b.btnUserRefresh.setOnClickListener(v -> vm.refreshProfileAndAuthedData());
        b.btnUserAlertRetry.setOnClickListener(v -> vm.refreshProfileAndAuthedData());
        b.btnUserErrorRetry.setOnClickListener(v -> vm.refreshProfileAndAuthedData());
        b.btnToggleCoinRecords.setOnClickListener(v -> vm.toggleCoinPanel(CoinPanelMode.RECORDS));
        b.btnToggleCoinRank.setOnClickListener(v -> vm.toggleCoinPanel(CoinPanelMode.RANK));
        b.btnCoinPanelAction.setOnClickListener(v -> vm.expandOrLoadMoreCoinPanel());
        b.segmentedMineContent.setSegments(List.of(
            new SegmentedTabsView.Segment<>(MineContentTab.COLLECT, getString(R.string.mine_tab_collect)),
            new SegmentedTabsView.Segment<>(MineContentTab.SHARE, getString(R.string.mine_tab_share)),
            new SegmentedTabsView.Segment<>(MineContentTab.HISTORY, getString(R.string.mine_tab_history))
        ), vm.uiState.getValue().internal.activeTab, vm::selectContentTab);
        b.etCollectSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int be, int c) { }
            @Override public void afterTextChanged(Editable s) { vm.setCollectSearchQuery(s != null ? s.toString() : ""); }
        });
        b.btnAddShare.setOnClickListener(v -> vm.toggleShareForm(!vm.uiState.getValue().internal.showShareForm));
        b.btnShareCancel.setOnClickListener(v -> vm.toggleShareForm(false));
        b.btnShareSubmit.setOnClickListener(v -> {
            String t = b.etShareTitle.getText() != null ? b.etShareTitle.getText().toString() : "";
            String l = b.etShareLink.getText() != null ? b.etShareLink.getText().toString() : "";
            if (vm.submitNewShare(t, l)) { b.etShareTitle.setText(""); b.etShareLink.setText(""); }
        });
        b.btnClearHistory.setOnClickListener(v -> ConfirmDialogHelper.show(requireContext(),
            getString(R.string.mine_clear_history_title), getString(R.string.mine_clear_history_message), vm::clearHistory));
        b.btnMineContentExpandOrMore.setOnClickListener(v -> vm.toggleTabExpandOrLoadMore());
        UserSettings cur = vm.uiState.getValue().settings;
        b.segmentedLanguage.setSegments(List.of(
            new SegmentedTabsView.Segment<>(LanguageMode.SYSTEM, getString(R.string.settings_lang_system)),
            new SegmentedTabsView.Segment<>(LanguageMode.ZH, getString(R.string.settings_lang_zh)),
            new SegmentedTabsView.Segment<>(LanguageMode.EN, getString(R.string.settings_lang_en))
        ), cur.languageMode, mode -> {
            if (mode == vm.uiState.getValue().settings.languageMode) return;
            vm.setLanguageMode(mode, () -> {
                PlayHmNavigator nav = PlayHmNavigator.find(getContext());
                if (nav != null) nav.applyLanguageInPlace(mode); else PlayHmThemeManager.applyLanguageMode(mode);
            });
        });
        b.segmentedTheme.setSegments(List.of(
            new SegmentedTabsView.Segment<>(ThemeMode.SYSTEM, getString(R.string.settings_theme_system)),
            new SegmentedTabsView.Segment<>(ThemeMode.LIGHT, getString(R.string.settings_theme_light)),
            new SegmentedTabsView.Segment<>(ThemeMode.DARK, getString(R.string.settings_theme_dark))
        ), cur.themeMode, mode -> {
            if (mode == vm.uiState.getValue().settings.themeMode) return;
            vm.setThemeMode(mode, () -> {
                PlayHmNavigator nav = PlayHmNavigator.find(getContext());
                if (nav != null) nav.performSmoothAppearanceChange(() -> PlayHmThemeManager.applyThemeMode(mode));
                else PlayHmThemeManager.applyThemeMode(mode);
            });
        });
        b.btnOpenLab.setOnClickListener(v -> { PlayHmNavigator n = PlayHmNavigator.find(requireContext()); if (n != null) n.openLabIndex(); });
        b.btnLogout.setOnClickListener(v -> ConfirmDialogHelper.show(requireContext(),
            getString(R.string.mine_logout_confirm_title), getString(R.string.mine_logout_confirm_message), vm::logout));
        b.footerMine.tvFooterOfficialLink.setOnClickListener(v -> UiExtensions.openExternalBrowser(requireContext(), "https://www.wanandroid.com"));
    }

    @Nullable private static User extractUser(AuthSessionState s) {
        if (s instanceof AuthSessionState.Authenticated a) return a.user;
        if (s instanceof AuthSessionState.Error e) return e.cachedUser;
        return null;
    }

    private void renderUserCard(AuthSessionState s) {
        b.groupUserLoading.setVisibility(s instanceof AuthSessionState.Loading ? View.VISIBLE : View.GONE);
        b.groupUserGuest.setVisibility(s instanceof AuthSessionState.Unauthenticated ? View.VISIBLE : View.GONE);
        User u = extractUser(s);
        b.groupUserAuthed.setVisibility(u != null ? View.VISIBLE : View.GONE);
        b.groupUserError.setVisibility(s instanceof AuthSessionState.Error && u == null ? View.VISIBLE : View.GONE);
        b.btnLogout.setVisibility(u != null ? View.VISIBLE : View.GONE);
        if (u != null) {
            String name = u.getDisplayName();
            b.tvUsername.setText(name);
            b.tvUserAvatarInitial.setText(!name.isEmpty() ? String.valueOf(Character.toUpperCase(name.charAt(0))) : "U");
            b.tvUserIdSub.setText(u.username);
            b.tvStatCoins.setText(Integer.toString(u.coinCount));
            b.tvStatLevel.setText("Lv." + u.level);
            b.tvStatRank.setText(u.rank > 0 ? "#" + u.rank : "-");
            Throwable re = s instanceof AuthSessionState.Error e ? e.error : null;
            b.layoutUserRefreshAlert.setVisibility(re != null ? View.VISIBLE : View.GONE);
            if (re != null) b.tvUserRefreshAlert.setText(UiExtensions.toFriendlyMessage(re, requireContext()));
        } else if (s instanceof AuthSessionState.Error e) b.tvUserErrorMsg.setText(UiExtensions.toFriendlyMessage(e.error, requireContext()));
    }

    private void renderCoinCard(MineUiState st) {
        User u = extractUser(st.session);
        boolean vis = u != null && !st.internal.coinHiddenBy401;
        b.cardCoinSection.setVisibility(vis ? View.VISIBLE : View.GONE);
        if (!vis) return;
        List<TrendBarPoint> ct = TrendAnalytics.buildCoinTrend(st.internal.coinRecords, System.currentTimeMillis(), 7);
        b.tvCoin7dDelta.setText(TrendAnalytics.signedCoin(TrendAnalytics.sumTrend(ct)));
        b.trendBarsCoin.setData(ct);
        CoinPanelMode p = st.internal.coinPanelMode;
        stylePill(b.btnToggleCoinRecords, p == CoinPanelMode.RECORDS);
        stylePill(b.btnToggleCoinRank, p == CoinPanelMode.RANK);
        b.layoutCoinPanelBody.setVisibility(p != CoinPanelMode.NONE ? View.VISIBLE : View.GONE);
        b.containerCoinRows.removeAllViews();
        if (p == CoinPanelMode.NONE) return;
        if (p == CoinPanelMode.RECORDS) {
            b.tvCoinMyRankPinned.setVisibility(View.GONE);
            List<CoinRecord> all = st.internal.coinRecords;
            int lim = st.internal.coinRecordsExpanded ? all.size() : Math.min(all.size(), MineViewModel.PREVIEW_COUNT);
            if (lim == 0) addInfoRow(getString(R.string.mine_no_coin_records));
            else for (int i = 0; i < lim; i++) {
                CoinRecord r = all.get(i);
                String reason = !r.reason.isBlank() ? r.reason : getString(R.string.mine_coin_unknown_reason);
                String t = r.date > 0 ? PlayHmTime.formatMonthDayTime(r.date) : "";
                addCoinRow(reason + " (" + TrendAnalytics.signedCoin(r.coinCount) + ")", joinDot(t, r.desc), false);
            }
            boolean exp = !st.internal.coinRecordsExpanded && all.size() > MineViewModel.PREVIEW_COUNT;
            b.btnCoinPanelAction.setVisibility(exp || (st.internal.coinRecordsExpanded && st.internal.coinRecordsHasMore) ? View.VISIBLE : View.GONE);
            b.btnCoinPanelAction.setText(exp ? getString(R.string.mine_view_all_count, all.size()) : getString(R.string.mine_load_more));
        } else {
            b.tvCoinMyRankPinned.setVisibility(u.rank > 0 ? View.VISIBLE : View.GONE);
            if (u.rank > 0) b.tvCoinMyRankPinned.setText(getString(R.string.mine_coin_rank_mine, u.rank) + " · " + u.coinCount + " " + getString(R.string.mine_coins));
            List<CoinRankEntry> all = st.internal.coinRanks;
            int lim = st.internal.coinRanksExpanded ? all.size() : Math.min(all.size(), MineViewModel.PREVIEW_COUNT);
            for (int i = 0; i < lim; i++) {
                CoinRankEntry e = all.get(i);
                String badge = e.rank == 1 ? "🥇 #1" : (e.rank == 2 ? "🥈 #2" : (e.rank == 3 ? "🥉 #3" : "#" + e.rank));
                String me = e.userId == u.id ? " (" + getString(R.string.mine_coin_rank_me) + ")" : "";
                addCoinRow(badge + "  " + e.getDisplayName() + me, "Lv." + e.level + " · " + e.coinCount + " " + getString(R.string.mine_coins), e.rank <= 3 || e.userId == u.id);
            }
            boolean exp = !st.internal.coinRanksExpanded && all.size() > MineViewModel.PREVIEW_COUNT;
            b.btnCoinPanelAction.setVisibility(exp || (st.internal.coinRanksExpanded && st.internal.coinRanksHasMore) ? View.VISIBLE : View.GONE);
            b.btnCoinPanelAction.setText(exp ? getString(R.string.mine_view_all_count, all.size()) : getString(R.string.mine_load_more));
        }
    }

    private void stylePill(TextView tv, boolean on) {
        tv.setBackgroundResource(on ? R.drawable.bg_pill_selected : R.drawable.bg_pill_unselected);
        tv.setTextColor(PlayHmThemeManager.resolveAttrColor(requireContext(), on ? R.attr.palAccent : R.attr.palTextSecondary));
        tv.getPaint().setFakeBoldText(on);
    }
    private void addInfoRow(String m) {
        TextView tv = new TextView(requireContext()); tv.setText(m); tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(12), 0, dp(12)); tv.setTextColor(PlayHmThemeManager.resolveAttrColor(requireContext(), R.attr.palTextTertiary)); tv.setTextSize(12);
        b.containerCoinRows.addView(tv);
    }
    private void addCoinRow(String title, String sub, boolean hi) {
        Context c = requireContext(); LinearLayout row = new LinearLayout(c); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(0, dp(6), 0, dp(6));
        TextView t = new TextView(c); t.setText(title); t.setTextSize(13); t.getPaint().setFakeBoldText(hi);
        t.setTextColor(PlayHmThemeManager.resolveAttrColor(c, hi ? R.attr.palAccent : R.attr.palTextPrimary)); row.addView(t);
        if (!sub.isBlank()) {
            TextView s = new TextView(c); s.setText(sub); s.setTextSize(11);
            s.setTextColor(PlayHmThemeManager.resolveAttrColor(c, R.attr.palTextTertiary)); row.addView(s);
        }
        b.containerCoinRows.addView(row);
    }
    private void renderReadingStats(MineUiState st) {
        b.tvReadStatsSummary.setText(getString(R.string.mine_read_today, st.readTodayCount) + " · " + getString(R.string.mine_read_week, st.readWeekCount));
        b.trendBarsReading.setData(st.readTrend);
    }

    private void renderContentCard(MineUiState st) {
        boolean authed = extractUser(st.session) != null;
        MineContentTab tab = st.internal.activeTab;
        boolean exp = st.internal.expandedTabs.contains(tab);
        b.etCollectSearch.setVisibility(tab == MineContentTab.COLLECT && authed ? View.VISIBLE : View.GONE);
        b.btnAddShare.setVisibility(tab == MineContentTab.SHARE && authed ? View.VISIBLE : View.GONE);
        b.btnClearHistory.setVisibility(tab == MineContentTab.HISTORY && !st.history.isEmpty() ? View.VISIBLE : View.GONE);
        b.spacerTabToolbar.setVisibility((tab == MineContentTab.SHARE && authed) || (tab == MineContentTab.HISTORY && !st.history.isEmpty()) ? View.VISIBLE : View.GONE);
        b.layoutShareForm.setVisibility(tab == MineContentTab.SHARE && authed && st.internal.showShareForm ? View.VISIBLE : View.GONE);
        b.containerMineContentRows.removeAllViews();
        if (tab == MineContentTab.COLLECT) {
            if (!authed) { showEmpty(getString(R.string.mine_sign_in_for_collect)); b.btnMineContentExpandOrMore.setVisibility(View.GONE); return; }
            String q = st.internal.collectSearchQuery.trim().toLowerCase(Locale.ROOT);
            List<CollectArticle> f = new ArrayList<>();
            for (CollectArticle it : st.internal.collectItems) {
                if (q.isEmpty() || it.title.toLowerCase(Locale.ROOT).contains(q) || it.author.toLowerCase(Locale.ROOT).contains(q) || it.chapter.toLowerCase(Locale.ROOT).contains(q)) f.add(it);
            }
            if (f.isEmpty()) { showEmpty(getString(!q.isEmpty() ? R.string.mine_no_search_results : R.string.mine_no_collects)); b.btnMineContentExpandOrMore.setVisibility(View.GONE); return; }
            b.tvMineContentEmpty.setVisibility(View.GONE);
            int lim = (exp || !q.isEmpty()) ? f.size() : Math.min(f.size(), MineViewModel.PREVIEW_COUNT);
            for (int i = 0; i < lim; i++) {
                CollectArticle it = f.get(i);
                addCompactRow(it.title, joinDot(it.author, it.chapter, it.time), R.drawable.ic_heart_off,
                    () -> openLink(it.link, it.title),
                    () -> ConfirmDialogHelper.show(requireContext(), getString(R.string.mine_uncollect_title), getString(R.string.mine_uncollect_message), () -> vm.uncollectFromFavorites(it)));
            }
            updateExpand(exp, f.size(), st.internal.collectHasMore && q.isEmpty());
        } else if (tab == MineContentTab.SHARE) {
            if (!authed) { showEmpty(getString(R.string.mine_sign_in_for_share)); b.btnMineContentExpandOrMore.setVisibility(View.GONE); return; }
            List<Article> items = st.internal.shareItems;
            if (items.isEmpty()) { showEmpty(getString(R.string.mine_no_shares)); b.btnMineContentExpandOrMore.setVisibility(View.GONE); return; }
            b.tvMineContentEmpty.setVisibility(View.GONE);
            int lim = exp ? items.size() : Math.min(items.size(), MineViewModel.PREVIEW_COUNT);
            for (int i = 0; i < lim; i++) {
                Article a = items.get(i);
                addCompactRow(a.title, joinDot(a.author, a.chapter, a.time), R.drawable.ic_delete,
                    () -> openLink(a.link, a.title),
                    () -> ConfirmDialogHelper.show(requireContext(), getString(R.string.mine_share_delete_title), getString(R.string.mine_share_delete_message), () -> vm.deleteShare(a.id)));
            }
            updateExpand(exp, items.size(), st.internal.shareHasMore);
        } else {
            List<HistoryEntry> items = st.history;
            if (items.isEmpty()) { showEmpty(getString(R.string.mine_no_history)); b.btnMineContentExpandOrMore.setVisibility(View.GONE); return; }
            b.tvMineContentEmpty.setVisibility(View.GONE);
            int lim = exp ? items.size() : Math.min(items.size(), MineViewModel.PREVIEW_COUNT);
            for (int i = 0; i < lim; i++) {
                HistoryEntry e = items.get(i);
                addCompactRow(!e.title.isBlank() ? e.title : e.link, joinDot(UrlPolicy.linkHostname(e.link), e.visitedAt > 0 ? PlayHmTime.formatMonthDayTime(e.visitedAt) : ""), R.drawable.ic_close,
                    () -> openLink(e.link, e.title), () -> vm.removeHistoryItem(e.link));
            }
            boolean can = items.size() > MineViewModel.PREVIEW_COUNT;
            b.btnMineContentExpandOrMore.setVisibility(can ? View.VISIBLE : View.GONE);
            if (can) b.btnMineContentExpandOrMore.setText(exp ? getString(R.string.mine_collapse) : getString(R.string.mine_view_all_count, items.size()));
        }
    }

    private void openLink(String link, String title) {
        vm.recordClick(link, title);
        PlayHmNavigator n = PlayHmNavigator.find(requireContext());
        if (n != null) n.openArticleDetail(link, title);
    }
    private void showEmpty(String m) { b.tvMineContentEmpty.setVisibility(View.VISIBLE); b.tvMineContentEmpty.setText(m); }
    private void updateExpand(boolean exp, int total, boolean more) {
        if (!exp && total > MineViewModel.PREVIEW_COUNT) { b.btnMineContentExpandOrMore.setVisibility(View.VISIBLE); b.btnMineContentExpandOrMore.setText(getString(R.string.mine_view_all_count, total)); }
        else if (exp && more) { b.btnMineContentExpandOrMore.setVisibility(View.VISIBLE); b.btnMineContentExpandOrMore.setText(getString(R.string.mine_load_more)); }
        else b.btnMineContentExpandOrMore.setVisibility(View.GONE);
    }
    private void addCompactRow(String t, String sub, int icon, Runnable onClick, Runnable onAct) {
        ItemMineCompactRowBinding rb = ItemMineCompactRowBinding.inflate(getLayoutInflater(), b.containerMineContentRows, false);
        rb.tvRowTitle.setText(t); rb.tvRowSubtitle.setText(sub); rb.tvRowSubtitle.setVisibility(!sub.isBlank() ? View.VISIBLE : View.GONE);
        rb.btnRowAction.setImageResource(icon); rb.rowCompactRoot.setOnClickListener(v -> onClick.run()); rb.btnRowAction.setOnClickListener(v -> onAct.run());
        b.containerMineContentRows.addView(rb.getRoot());
    }
    private static String joinDot(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) if (p != null && !p.isBlank()) { if (sb.length() > 0) sb.append(" · "); sb.append(p); }
        return sb.toString();
    }
    private int dp(int v) { return UiExtensions.dp(requireContext(), v); }

    private void renderSkinSwatches(AppSkin selected) {
        Context c = requireContext(); b.containerSkinSwatches.removeAllViews();
        AppSkin[] skins = { AppSkin.NONE, AppSkin.SPRING_FESTIVAL, AppSkin.CHRISTMAS, AppSkin.HALLOWEEN, AppSkin.MID_AUTUMN, AppSkin.QIXI, AppSkin.DUANWU };
        int[] names = { R.string.skin_none_name, R.string.skin_spring_name, R.string.skin_christmas_name, R.string.skin_halloween_name, R.string.skin_mid_autumn_name, R.string.skin_qixi_name, R.string.skin_duanwu_name };
        int[] descs = { R.string.skin_none_desc, R.string.skin_spring_desc, R.string.skin_christmas_desc, R.string.skin_halloween_desc, R.string.skin_mid_autumn_desc, R.string.skin_qixi_desc, R.string.skin_duanwu_desc };
        int wd = getResources().getConfiguration().screenWidthDp; int cols = wd >= 840 ? 4 : (wd >= 600 ? 3 : 2);
        int cb = PlayHmThemeManager.resolveAttrColor(c, R.attr.palCardBorder), ac = PlayHmThemeManager.resolveAttrColor(c, R.attr.palAccent);
        int tp = PlayHmThemeManager.resolveAttrColor(c, R.attr.palTextPrimary), ts = PlayHmThemeManager.resolveAttrColor(c, R.attr.palTextSecondary), tt = PlayHmThemeManager.resolveAttrColor(c, R.attr.palTextTertiary);
        for (int r = 0; r < skins.length; r += cols) {
            LinearLayout row = new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (r > 0) rlp.topMargin = dp(10); row.setLayoutParams(rlp);
            for (int j = 0; j < cols; j++) {
                int idx = r + j;
                if (idx >= skins.length) { View sp = new View(c); LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, 0, 1f); if (j > 0) slp.setMarginStart(dp(10)); sp.setLayoutParams(slp); row.addView(sp); continue; }
                AppSkin sk = skins[idx]; boolean on = sk == selected;
                LinearLayout card = new LinearLayout(c); card.setOrientation(LinearLayout.VERTICAL); int pad = dp(6); card.setPadding(pad, pad, pad, pad);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); if (j > 0) clp.setMarginStart(dp(10)); card.setLayoutParams(clp);
                GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(dp(16)); gd.setColor(PlayHmThemeManager.resolveAttrColor(c, R.attr.palCard)); gd.setStroke(dp(on ? 2 : 1), on ? ac : cb);
                card.setBackground(gd); card.setClickable(true); card.setFocusable(true); card.setSelected(on); card.setOnClickListener(v -> vm.setSkin(sk));
                SkinMiniSwatchView sw = new SkinMiniSwatchView(c, sk, PlayHmThemeManager.previewPalette(c, sk));
                sw.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(78))); card.addView(sw);
                LinearLayout tr = new LinearLayout(c); tr.setOrientation(LinearLayout.HORIZONTAL); tr.setGravity(Gravity.CENTER_VERTICAL); tr.setPadding(dp(4), dp(6), dp(4), 0);
                TextView nt = new TextView(c); nt.setText(names[idx]); nt.setTextSize(13); nt.setMaxLines(1); nt.getPaint().setFakeBoldText(on); nt.setTextColor(on ? tp : ts);
                nt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)); tr.addView(nt);
                if (on) { TextView ck = new TextView(c); ck.setText("✓"); ck.setTextSize(12); ck.getPaint().setFakeBoldText(true); ck.setTextColor(ac); tr.addView(ck); }
                card.addView(tr);
                TextView dt = new TextView(c); dt.setText(descs[idx]); dt.setTextSize(11); dt.setMaxLines(1); dt.setTextColor(tt); dt.setPadding(dp(4), dp(1), dp(4), dp(2)); card.addView(dt);
                row.addView(card);
            }
            b.containerSkinSwatches.addView(row);
        }
    }

    @Override public void onDestroyView() { b = null; super.onDestroyView(); }

    private static final class SkinMiniSwatchView extends View {
        private final AppSkin skin; private final PlayHmThemeManager.SkinPreviewPalette pal;
        private final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG), sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rc = new RectF(); private final Path pt = new Path();
        SkinMiniSwatchView(Context c, AppSkin skin, PlayHmThemeManager.SkinPreviewPalette pal) {
            super(c); this.skin = skin; this.pal = pal; sp.setStyle(Paint.Style.STROKE);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{ pal.bgTop, pal.bgMid, pal.bgBottom });
            gd.setCornerRadius(UiExtensions.dp(c, 12)); setBackground(gd); setClipToOutline(true);
        }
        @Override protected void onDraw(@NonNull Canvas c) {
            float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density; if (w <= 0 || h <= 0) return;
            fp.setColor((pal.textPrimary & 0xFFFFFF) | 0xBF000000); rc.set(10*d,10*d,64*d,16*d); c.drawRoundRect(rc,99*d,99*d,fp);
            fp.setColor((pal.textSecondary & 0xFFFFFF) | 0x8C000000); rc.set(10*d,22*d,86*d,27*d); c.drawRoundRect(rc,99*d,99*d,fp);
            rc.set(10*d,h-34*d,w-10*d,h-8*d); fp.setColor(pal.card); c.drawRoundRect(rc,8*d,8*d,fp);
            sp.setColor(pal.cardBorder); sp.setStrokeWidth(.75f*d); c.drawRoundRect(rc,8*d,8*d,sp);
            fp.setColor(pal.accent); c.drawCircle(22*d,h-21*d,6*d,fp);
            float cx = w-24*d, cy = h-22*d;
            switch (skin) {
                case NONE -> { fp.setColor((pal.accent&0xFFFFFF)|0x55000000); pt.reset(); pt.moveTo(cx,cy-9*d); pt.lineTo(cx+3*d,cy-3*d); pt.lineTo(cx+9*d,cy); pt.lineTo(cx+3*d,cy+3*d); pt.lineTo(cx,cy+9*d); pt.lineTo(cx-3*d,cy+3*d); pt.lineTo(cx-9*d,cy); pt.lineTo(cx-3*d,cy-3*d); pt.close(); c.drawPath(pt,fp); }
                case SPRING_FESTIVAL -> { sp.setColor(0xFFD97706); sp.setStrokeWidth(1.5f*d); c.drawLine(cx,cy-13*d,cx,cy-8*d,sp); fp.setColor(0xFFDC2626); rc.set(cx-9*d,cy-8*d,cx+9*d,cy+6*d); c.drawOval(rc,fp); fp.setColor(0xFFFBBF24); rc.set(cx-4*d,cy-9.5f*d,cx+4*d,cy-6.5f*d); c.drawRoundRect(rc,2*d,2*d,fp); rc.set(cx-4*d,cy+4.5f*d,cx+4*d,cy+7.5f*d); c.drawRoundRect(rc,2*d,2*d,fp); c.drawLine(cx,cy+7*d,cx,cy+12*d,sp); }
                case CHRISTMAS -> { fp.setColor(0xFF15803D); pt.reset(); pt.moveTo(cx,cy-11*d); pt.lineTo(cx+9*d,cy+6*d); pt.lineTo(cx-9*d,cy+6*d); pt.close(); c.drawPath(pt,fp); fp.setColor(0xFFFBBF24); c.drawCircle(cx,cy-11*d,2.5f*d,fp); }
                case HALLOWEEN -> { fp.setColor(0xFFEA580C); rc.set(cx-10*d,cy-7*d,cx+10*d,cy+8*d); c.drawOval(rc,fp); sp.setColor(0xFF166534); sp.setStrokeWidth(2*d); c.drawLine(cx,cy-11*d,cx+2*d,cy-7*d,sp); }
                case MID_AUTUMN -> { fp.setColor(0xFFFACC15); c.drawCircle(cx,cy-d,9*d,fp); fp.setColor(0xBFFFFFFF); rc.set(cx-12*d,cy+2*d,cx+4*d,cy+7*d); c.drawRoundRect(rc,4*d,4*d,fp); c.drawCircle(cx-6*d,cy+2*d,3.5f*d,fp); c.drawCircle(cx-1*d,cy+2.5f*d,3*d,fp); }
                case QIXI -> { sp.setColor(pal.accent); sp.setStrokeWidth(1.6f*d); rc.set(cx-10*d,cy-6*d,cx+10*d,cy+10*d); c.drawArc(rc,200,140,false,sp); fp.setColor(pal.accent); c.drawCircle(cx-7*d,cy-5*d,2.5f*d,fp); c.drawCircle(cx+7*d,cy-5*d,2.5f*d,fp); }
                case DUANWU -> { fp.setColor(0xFF15803D); pt.reset(); pt.moveTo(cx,cy-10*d); pt.lineTo(cx+10*d,cy+7*d); pt.lineTo(cx-10*d,cy+7*d); pt.close(); c.drawPath(pt,fp); sp.setColor(0xFFFACC15); sp.setStrokeWidth(1.5f*d); c.drawLine(cx-5*d,cy-d,cx+6*d,cy+3*d,sp); c.drawLine(cx+5*d,cy-d,cx-6*d,cy+3*d,sp); }
            }
        }
    }
}
