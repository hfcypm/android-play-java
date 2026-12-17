package com.playhm.android.feature.mine;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.domain.usecase.*;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.function.Consumer;
import javax.inject.Inject;

@HiltViewModel
public class MineViewModel extends ViewModel {
    public static final int PREVIEW_COUNT = 5;
    private static final long AUTO_REFRESH_COOLDOWN_MS = 10_000L;

    private final AuthRepository authRepo;
    private final MineRepository mineRepo;
    private final HistoryRepository historyRepo;
    private final SettingsRepository settingsRepo;
    private final AddShareUseCase addShareUseCase;
    private final RecordArticleVisitUseCase recordVisit;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();

    private final MutableStateHolder<MineInternalState> internalState = new MutableStateHolder<>(MineInternalState.initial());
    private final MutableStateHolder<MineUiState> _uiState;
    public final StateHolder<MineUiState> uiState;
    private final MutableEventHolder<MineUiEvent> _events = new MutableEventHolder<>();
    public final EventHolder<MineUiEvent> events = _events;
    private final List<Subscription> subs = new ArrayList<>();
    private volatile long lastAutoRefreshMs;

    @Inject public MineViewModel(AuthRepository authRepo, MineRepository mineRepo, HistoryRepository historyRepo,
                                 SettingsRepository settingsRepo, AddShareUseCase addShareUseCase,
                                 RecordArticleVisitUseCase recordVisit, PlayHmExecutors executors) {
        this.authRepo = authRepo; this.mineRepo = mineRepo; this.historyRepo = historyRepo;
        this.settingsRepo = settingsRepo; this.addShareUseCase = addShareUseCase;
        this.recordVisit = recordVisit; this.executors = executors;
        _uiState = new MutableStateHolder<>(combine());
        uiState = _uiState;
        subs.add(authRepo.getSessionState().observe(v -> recompute()));
        subs.add(settingsRepo.getUserSettings().observe(v -> recompute()));
        subs.add(historyRepo.getHistoryEntries().observe(v -> recompute()));
        subs.add(internalState.observe(v -> recompute()));
        refreshProfileAndAuthedData(true);
    }

    private MineUiState combine() {
        List<HistoryEntry> h = historyRepo.getHistoryEntries().getValue();
        List<TrendBarPoint> rt = TrendAnalytics.buildReadTrend(h, System.currentTimeMillis(), 7);
        int today = rt.isEmpty() ? 0 : rt.get(rt.size() - 1).value;
        return new MineUiState(authRepo.getSessionState().getValue(), settingsRepo.getUserSettings().getValue(),
            h, rt, today, TrendAnalytics.sumTrend(rt), internalState.getValue());
    }
    private void recompute() { _uiState.setValue(combine()); }
    private void editInternal(Consumer<MineInternalState.Builder> fn) {
        internalState.update(s -> { MineInternalState.Builder b = s.toBuilder(); fn.accept(b); return b.build(); });
    }

    public void refreshProfileAndAuthedData() { refreshProfileAndAuthedData(true); }
    public void refreshProfileAndAuthedData(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - lastAutoRefreshMs < AUTO_REFRESH_COOLDOWN_MS) return;
        lastAutoRefreshMs = now;
        scope.submit(executors.io, () -> {
            AppResult<User> res = authRepo.refreshUserInfo();
            if (res instanceof AppResult.Success<User> ok && ok.data != null) {
                editInternal(b -> b.coinHiddenBy401 = false);
                loadCollectFirst(); loadShareFirst(); loadCoinRecordsFirst();
            }
        });
    }

    public void selectContentTab(@NonNull MineContentTab tab) {
        editInternal(b -> b.activeTab = tab);
        boolean authed = isSessionUserPresent();
        if (tab == MineContentTab.COLLECT && authed && internalState.getValue().collectItems.isEmpty()) scope.submit(executors.io, this::loadCollectFirst);
        else if (tab == MineContentTab.SHARE && authed && internalState.getValue().shareItems.isEmpty()) scope.submit(executors.io, this::loadShareFirst);
    }

    public void setCollectSearchQuery(@NonNull String q) { editInternal(b -> b.collectSearchQuery = q); }
    public void toggleShareForm(boolean vis) { editInternal(b -> b.showShareForm = vis); }

    public void toggleTabExpandOrLoadMore() {
        MineInternalState st = internalState.getValue(); MineContentTab tab = st.activeTab;
        if (!st.expandedTabs.contains(tab)) {
            editInternal(b -> { Set<MineContentTab> ns = new HashSet<>(b.expandedTabs); ns.add(tab); b.expandedTabs = ns; });
            return;
        }
        if (tab == MineContentTab.COLLECT && st.collectHasMore) scope.submit(executors.io, this::loadMoreCollect);
        else if (tab == MineContentTab.SHARE && st.shareHasMore) scope.submit(executors.io, this::loadMoreShares);
        else if (tab == MineContentTab.HISTORY) editInternal(b -> { Set<MineContentTab> ns = new HashSet<>(b.expandedTabs); ns.remove(tab); b.expandedTabs = ns; });
    }

    public void toggleCoinPanel(@NonNull CoinPanelMode target) {
        CoinPanelMode next = internalState.getValue().coinPanelMode == target ? CoinPanelMode.NONE : target;
        editInternal(b -> b.coinPanelMode = next);
        if (next == CoinPanelMode.RECORDS && internalState.getValue().coinRecords.isEmpty()) scope.submit(executors.io, this::loadCoinRecordsFirst);
        else if (next == CoinPanelMode.RANK && internalState.getValue().coinRanks.isEmpty()) scope.submit(executors.io, this::loadCoinRankFirst);
    }

    public void expandOrLoadMoreCoinPanel() {
        MineInternalState st = internalState.getValue();
        if (st.coinPanelMode == CoinPanelMode.RECORDS) {
            if (!st.coinRecordsExpanded) editInternal(b -> b.coinRecordsExpanded = true);
            else if (st.coinRecordsHasMore) scope.submit(executors.io, this::loadMoreCoinRecords);
        } else if (st.coinPanelMode == CoinPanelMode.RANK) {
            if (!st.coinRanksExpanded) editInternal(b -> b.coinRanksExpanded = true);
            else if (st.coinRanksHasMore) scope.submit(executors.io, this::loadMoreCoinRanks);
        }
    }

    private void loadCollectFirst() {
        AppResult<PageData<CollectArticle>> r = mineRepo.getCollectedArticles(0);
        if (r instanceof AppResult.Success<PageData<CollectArticle>> ok) editInternal(b -> { b.collectItems = ok.data.items; b.collectHasMore = ok.data.hasNextPage(); b.collectCurrentPage = 0; });
        else if (r instanceof AppResult.Error<PageData<CollectArticle>> e) handle401(e.error);
    }
    private void loadMoreCollect() {
        int next = internalState.getValue().collectCurrentPage + 1;
        AppResult<PageData<CollectArticle>> r = mineRepo.getCollectedArticles(next);
        if (r instanceof AppResult.Success<PageData<CollectArticle>> ok) editInternal(b -> {
            Map<Long, CollectArticle> m = new LinkedHashMap<>();
            for (CollectArticle x : b.collectItems) m.put(x.id, x);
            for (CollectArticle x : ok.data.items) m.putIfAbsent(x.id, x);
            b.collectItems = new ArrayList<>(m.values()); b.collectHasMore = ok.data.hasNextPage(); b.collectCurrentPage = next;
        }); else if (r instanceof AppResult.Error<PageData<CollectArticle>> e) _events.emit(new MineUiEvent.ToastError(e.error));
    }
    private void loadShareFirst() {
        AppResult<PageData<Article>> r = mineRepo.getMyShares(1);
        if (r instanceof AppResult.Success<PageData<Article>> ok) editInternal(b -> { b.shareItems = ok.data.items; b.shareHasMore = ok.data.hasNextPage(); b.shareCurrentPage = 1; });
        else if (r instanceof AppResult.Error<PageData<Article>> e) handle401(e.error);
    }
    private void loadMoreShares() {
        int next = internalState.getValue().shareCurrentPage + 1;
        AppResult<PageData<Article>> r = mineRepo.getMyShares(next);
        if (r instanceof AppResult.Success<PageData<Article>> ok) editInternal(b -> {
            Map<Long, Article> m = new LinkedHashMap<>();
            for (Article x : b.shareItems) m.put(x.id, x);
            for (Article x : ok.data.items) m.putIfAbsent(x.id, x);
            b.shareItems = new ArrayList<>(m.values()); b.shareHasMore = ok.data.hasNextPage(); b.shareCurrentPage = next;
        }); else if (r instanceof AppResult.Error<PageData<Article>> e) _events.emit(new MineUiEvent.ToastError(e.error));
    }
    private void loadCoinRecordsFirst() {
        AppResult<PageData<CoinRecord>> r = mineRepo.getCoinRecords(1);
        if (r instanceof AppResult.Success<PageData<CoinRecord>> ok) editInternal(b -> { b.coinRecords = ok.data.items; b.coinRecordsHasMore = ok.data.hasNextPage(); b.coinRecordsCurrentPage = 1; });
        else if (r instanceof AppResult.Error<PageData<CoinRecord>> e && WanError.isNotLoggedInError(e.error)) editInternal(b -> b.coinHiddenBy401 = true);
    }
    private void loadMoreCoinRecords() {
        int next = internalState.getValue().coinRecordsCurrentPage + 1;
        AppResult<PageData<CoinRecord>> r = mineRepo.getCoinRecords(next);
        if (r instanceof AppResult.Success<PageData<CoinRecord>> ok) editInternal(b -> {
            Map<Long, CoinRecord> m = new LinkedHashMap<>();
            for (CoinRecord x : b.coinRecords) m.put(x.id, x);
            for (CoinRecord x : ok.data.items) m.putIfAbsent(x.id, x);
            b.coinRecords = new ArrayList<>(m.values()); b.coinRecordsHasMore = ok.data.hasNextPage(); b.coinRecordsCurrentPage = next;
        }); else if (r instanceof AppResult.Error<PageData<CoinRecord>> e) _events.emit(new MineUiEvent.ToastError(e.error));
    }
    private void loadCoinRankFirst() {
        AppResult<PageData<CoinRankEntry>> r = mineRepo.getCoinRank(1, false);
        if (r instanceof AppResult.Success<PageData<CoinRankEntry>> ok) editInternal(b -> { b.coinRanks = ok.data.items; b.coinRanksHasMore = ok.data.hasNextPage(); b.coinRanksCurrentPage = 1; });
        else if (r instanceof AppResult.Error<PageData<CoinRankEntry>> e) _events.emit(new MineUiEvent.ToastError(e.error));
    }
    private void loadMoreCoinRanks() {
        int next = internalState.getValue().coinRanksCurrentPage + 1;
        AppResult<PageData<CoinRankEntry>> r = mineRepo.getCoinRank(next, false);
        if (r instanceof AppResult.Success<PageData<CoinRankEntry>> ok) editInternal(b -> {
            Map<Long, CoinRankEntry> m = new LinkedHashMap<>();
            for (CoinRankEntry x : b.coinRanks) m.put(x.userId, x);
            for (CoinRankEntry x : ok.data.items) m.putIfAbsent(x.userId, x);
            b.coinRanks = new ArrayList<>(m.values()); b.coinRanksHasMore = ok.data.hasNextPage(); b.coinRanksCurrentPage = next;
        }); else if (r instanceof AppResult.Error<PageData<CoinRankEntry>> e) _events.emit(new MineUiEvent.ToastError(e.error));
    }

    public void uncollectFromFavorites(@NonNull CollectArticle item) {
        scope.submit(executors.io, () -> {
            AppResult<Unit> r = mineRepo.uncollect(item.id, item.originId);
            if (r instanceof AppResult.Success<?>) {
                editInternal(b -> { List<CollectArticle> l = new ArrayList<>(); for (CollectArticle c : b.collectItems) if (c.id != item.id) l.add(c); b.collectItems = l; });
                _events.emit(new MineUiEvent.ToastRes(com.playhm.android.core.designsystem.R.string.mine_uncollected));
            } else if (r instanceof AppResult.Error<Unit> e) _events.emit(new MineUiEvent.ToastError(e.error));
        });
    }

    public boolean submitNewShare(@NonNull String title, @NonNull String link) {
        ShareValidationResult v = addShareUseCase.validate(title, link);
        if (v instanceof ShareValidationResult.Invalid inv) {
            _events.emit(new MineUiEvent.ToastRes(inv.titleMissing
                ? com.playhm.android.core.designsystem.R.string.mine_share_title_required
                : com.playhm.android.core.designsystem.R.string.mine_share_invalid_link));
            return false;
        }
        scope.submit(executors.io, () -> {
            AppResult<Unit> r = addShareUseCase.invoke(title, link);
            if (r instanceof AppResult.Success<?>) {
                editInternal(b -> b.showShareForm = false);
                _events.emit(new MineUiEvent.ToastRes(com.playhm.android.core.designsystem.R.string.mine_share_added));
                loadShareFirst();
            } else if (r instanceof AppResult.Error<Unit> e) _events.emit(new MineUiEvent.ToastError(e.error));
        });
        return true;
    }

    public void deleteShare(long id) {
        scope.submit(executors.io, () -> {
            AppResult<Unit> r = mineRepo.deleteShare(id);
            if (r instanceof AppResult.Success<?>) {
                editInternal(b -> { List<Article> l = new ArrayList<>(); for (Article a : b.shareItems) if (a.id != id) l.add(a); b.shareItems = l; });
                _events.emit(new MineUiEvent.ToastRes(com.playhm.android.core.designsystem.R.string.mine_share_deleted));
            } else if (r instanceof AppResult.Error<Unit> e) _events.emit(new MineUiEvent.ToastError(e.error));
        });
    }

    public void removeHistoryItem(@NonNull String link) { scope.submit(executors.io, () -> historyRepo.removeVisit(link)); }
    public void clearHistory() { scope.submit(executors.io, historyRepo::clearAllVisits); }
    public void recordClick(@NonNull String link, @NonNull String title) { scope.submit(executors.io, () -> recordVisit.invoke(link, title)); }
    public void setThemeMode(@NonNull ThemeMode m, @Nullable Runnable onDone) { scope.submit(executors.io, () -> { settingsRepo.setThemeMode(m); if (onDone != null) executors.postMain(onDone); }); }
    public void setLanguageMode(@NonNull LanguageMode m, @Nullable Runnable onDone) { scope.submit(executors.io, () -> { settingsRepo.setLanguageMode(m); if (onDone != null) executors.postMain(onDone); }); }
    public void setSkin(@NonNull AppSkin skin) { if (skin != uiState.getValue().settings.skin) scope.submit(executors.io, () -> settingsRepo.setSkin(skin)); }

    public void logout() {
        scope.submit(executors.io, () -> {
            AppResult<Unit> r = authRepo.logout();
            if (r instanceof AppResult.Success<?>) {
                internalState.update(s -> MineInternalState.initial(s.activeTab));
                _events.emit(new MineUiEvent.ToastRes(com.playhm.android.core.designsystem.R.string.mine_logout_success));
            } else if (r instanceof AppResult.Error<Unit> e) _events.emit(new MineUiEvent.ToastError(e.error));
        });
    }

    private void handle401(Throwable e) { if (WanError.isNotLoggedInError(e)) authRepo.refreshUserInfo(); }
    private boolean isSessionUserPresent() {
        AuthSessionState s = authRepo.getSessionState().getValue();
        return s instanceof AuthSessionState.Authenticated || (s instanceof AuthSessionState.Error err && err.cachedUser != null);
    }
    @Override protected void onCleared() { for (Subscription s : subs) s.close(); scope.cancelAll(); super.onCleared(); }
}
