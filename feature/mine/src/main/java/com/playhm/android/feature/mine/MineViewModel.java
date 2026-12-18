package com.playhm.android.feature.mine;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.common.session.SessionFence;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.domain.usecase.*;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import java.util.function.Supplier;
import javax.inject.Inject;

@HiltViewModel
public class MineViewModel extends ViewModel {
    public static final int PREVIEW_COUNT = 5;
    private static final long AUTO_REFRESH_COOLDOWN_MS = 10_000L;

    private final AuthRepository authRepo;
    private final SessionFence sessions;
    private long dataGeneration;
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
        sessions = authRepo.sessionFence();
        dataGeneration = sessions.current();
        this.settingsRepo = settingsRepo; this.addShareUseCase = addShareUseCase;
        this.recordVisit = recordVisit; this.executors = executors;
        _uiState = new MutableStateHolder<>(combine());
        uiState = _uiState;
        subs.add(authRepo.getSessionState().observe(v -> sessions.read(() -> {
            long current = sessions.current();
            if (dataGeneration != current) {
                dataGeneration = current;
                lastAutoRefreshMs = 0L;
                internalState.update(s -> MineInternalState.initial(s.activeTab));
            }
            recompute();
            return null;
        })));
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
    private void recompute() {
        sessions.read(() -> {
            // Cookie listeners may run inside a transition before the new auth state is published.
            if (dataGeneration == sessions.current()) _uiState.setValue(combine());
            return null;
        });
    }

    private void submitForSession(LongConsumer work) {
        long generation = sessions.current();
        scope.submit(executors.io, () -> sessions.inRequest(generation, () -> {
            work.accept(generation);
            return null;
        }));
    }

    private void applyResult(long generation, Runnable effect) {
        sessions.commit(generation, () -> { if (!scope.isCancelled()) effect.run(); });
    }

    private <T> void request(long generation, Supplier<AppResult<T>> load, Consumer<AppResult<T>> apply) {
        AppResult<T> result = sessions.inRequest(generation, load);
        applyResult(generation, () -> apply.accept(result));
    }
    private void editInternal(Consumer<MineInternalState.Builder> fn) {
        internalState.update(s -> { MineInternalState.Builder b = s.toBuilder(); fn.accept(b); return b.build(); });
    }

    public void refreshProfileAndAuthedData() { refreshProfileAndAuthedData(true); }
    public void refreshProfileAndAuthedData(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - lastAutoRefreshMs < AUTO_REFRESH_COOLDOWN_MS) return;
        lastAutoRefreshMs = now;
        submitForSession(generation -> {
            AppResult<User> res = authRepo.refreshUserInfo();
            if (res instanceof AppResult.Success<User> ok && ok.data != null) {
                applyResult(generation, () -> editInternal(b -> b.coinHiddenBy401 = false));
                loadCollectFirst(generation);
                loadShareFirst(generation);
                loadCoinRecordsFirst(generation);
            }
        });
    }

    public void selectContentTab(@NonNull MineContentTab tab) {
        editInternal(b -> b.activeTab = tab);
        boolean authed = isSessionUserPresent();
        if (tab == MineContentTab.COLLECT && authed && internalState.getValue().collectItems.isEmpty()) submitForSession(this::loadCollectFirst);
        else if (tab == MineContentTab.SHARE && authed && internalState.getValue().shareItems.isEmpty()) submitForSession(this::loadShareFirst);
    }

    public void setCollectSearchQuery(@NonNull String q) { editInternal(b -> b.collectSearchQuery = q); }
    public void toggleShareForm(boolean vis) { editInternal(b -> b.showShareForm = vis); }

    public void toggleTabExpandOrLoadMore() {
        MineInternalState st = internalState.getValue(); MineContentTab tab = st.activeTab;
        if (!st.expandedTabs.contains(tab)) {
            editInternal(b -> { Set<MineContentTab> ns = new HashSet<>(b.expandedTabs); ns.add(tab); b.expandedTabs = ns; });
            return;
        }
        if (tab == MineContentTab.COLLECT && st.collectHasMore) submitForSession(this::loadMoreCollect);
        else if (tab == MineContentTab.SHARE && st.shareHasMore) submitForSession(this::loadMoreShares);
        else if (tab == MineContentTab.HISTORY) editInternal(b -> { Set<MineContentTab> ns = new HashSet<>(b.expandedTabs); ns.remove(tab); b.expandedTabs = ns; });
    }

    public void toggleCoinPanel(@NonNull CoinPanelMode target) {
        CoinPanelMode next = internalState.getValue().coinPanelMode == target ? CoinPanelMode.NONE : target;
        editInternal(b -> b.coinPanelMode = next);
        if (next == CoinPanelMode.RECORDS && internalState.getValue().coinRecords.isEmpty()) submitForSession(this::loadCoinRecordsFirst);
        else if (next == CoinPanelMode.RANK && internalState.getValue().coinRanks.isEmpty()) submitForSession(this::loadCoinRankFirst);
    }

    public void expandOrLoadMoreCoinPanel() {
        MineInternalState st = internalState.getValue();
        if (st.coinPanelMode == CoinPanelMode.RECORDS) {
            if (!st.coinRecordsExpanded) editInternal(b -> b.coinRecordsExpanded = true);
            else if (st.coinRecordsHasMore) submitForSession(this::loadMoreCoinRecords);
        } else if (st.coinPanelMode == CoinPanelMode.RANK) {
            if (!st.coinRanksExpanded) editInternal(b -> b.coinRanksExpanded = true);
            else if (st.coinRanksHasMore) submitForSession(this::loadMoreCoinRanks);
        }
    }

    private void loadCollectFirst(long generation) { loadCollect(generation, 0); }
    private void loadMoreCollect(long generation) { loadCollect(generation, internalState.getValue().collectCurrentPage + 1); }
    private void loadCollect(long generation, int page) {
        AppResult<PageData<CollectArticle>> result = sessions.inRequest(generation, () -> mineRepo.getCollectedArticles(page));
        applyResult(generation, () -> {
            if (result instanceof AppResult.Success<PageData<CollectArticle>> ok) editInternal(b -> {
                b.collectItems = page == 0 ? ok.data.items : merge(b.collectItems, ok.data.items, item -> item.id);
                b.collectHasMore = ok.data.hasNextPage(); b.collectCurrentPage = page;
            });
            else if (page != 0) _events.emit(new MineUiEvent.ToastError(result.getError()));
        });
        if (page == 0) handle401(generation, result.getError());
    }

    private void loadShareFirst(long generation) { loadShares(generation, 1); }
    private void loadMoreShares(long generation) { loadShares(generation, internalState.getValue().shareCurrentPage + 1); }
    private void loadShares(long generation, int page) {
        AppResult<PageData<Article>> result = sessions.inRequest(generation, () -> mineRepo.getMyShares(page));
        applyResult(generation, () -> {
            if (result instanceof AppResult.Success<PageData<Article>> ok) editInternal(b -> {
                b.shareItems = page == 1 ? ok.data.items : merge(b.shareItems, ok.data.items, item -> item.id);
                b.shareHasMore = ok.data.hasNextPage(); b.shareCurrentPage = page;
            });
            else if (page != 1) _events.emit(new MineUiEvent.ToastError(result.getError()));
        });
        if (page == 1) handle401(generation, result.getError());
    }

    private void loadCoinRecordsFirst(long generation) { loadCoinRecords(generation, 1); }
    private void loadMoreCoinRecords(long generation) { loadCoinRecords(generation, internalState.getValue().coinRecordsCurrentPage + 1); }
    private void loadCoinRecords(long generation, int page) {
        request(generation, () -> mineRepo.getCoinRecords(page), result -> {
            if (result instanceof AppResult.Success<PageData<CoinRecord>> ok) editInternal(b -> {
                b.coinRecords = page == 1 ? ok.data.items : merge(b.coinRecords, ok.data.items, item -> item.id);
                b.coinRecordsHasMore = ok.data.hasNextPage(); b.coinRecordsCurrentPage = page;
            });
            else if (page == 1 && WanError.isNotLoggedInError(result.getError())) editInternal(b -> b.coinHiddenBy401 = true);
            else if (page != 1) _events.emit(new MineUiEvent.ToastError(result.getError()));
        });
    }

    private void loadCoinRankFirst(long generation) { loadCoinRanks(generation, 1); }
    private void loadMoreCoinRanks(long generation) { loadCoinRanks(generation, internalState.getValue().coinRanksCurrentPage + 1); }
    private void loadCoinRanks(long generation, int page) {
        request(generation, () -> mineRepo.getCoinRank(page, false), result -> {
            if (result instanceof AppResult.Success<PageData<CoinRankEntry>> ok) editInternal(b -> {
                b.coinRanks = page == 1 ? ok.data.items : merge(b.coinRanks, ok.data.items, item -> item.userId);
                b.coinRanksHasMore = ok.data.hasNextPage(); b.coinRanksCurrentPage = page;
            });
            else _events.emit(new MineUiEvent.ToastError(result.getError()));
        });
    }

    private static <T> List<T> merge(List<T> first, List<T> next, java.util.function.ToLongFunction<T> id) {
        Map<Long, T> items = new LinkedHashMap<>();
        for (T row : first) items.put(id.applyAsLong(row), row);
        for (T row : next) items.putIfAbsent(id.applyAsLong(row), row);
        return new ArrayList<>(items.values());
    }

    public void uncollectFromFavorites(@NonNull CollectArticle item) {
        submitForSession(generation -> request(generation, () -> mineRepo.uncollect(item.id, item.originId), r -> {
            if (r instanceof AppResult.Success<?>) {
                editInternal(b -> { List<CollectArticle> l = new ArrayList<>(); for (CollectArticle c : b.collectItems) if (c.id != item.id) l.add(c); b.collectItems = l; });
                _events.emit(new MineUiEvent.ToastRes(com.playhm.android.core.designsystem.R.string.mine_uncollected));
            } else if (r instanceof AppResult.Error<Unit> e) _events.emit(new MineUiEvent.ToastError(e.error));
        }));
    }

    public boolean submitNewShare(@NonNull String title, @NonNull String link) {
        ShareValidationResult v = addShareUseCase.validate(title, link);
        if (v instanceof ShareValidationResult.Invalid inv) {
            _events.emit(new MineUiEvent.ToastRes(inv.titleMissing
                ? com.playhm.android.core.designsystem.R.string.mine_share_title_required
                : com.playhm.android.core.designsystem.R.string.mine_share_invalid_link));
            return false;
        }
        submitForSession(generation -> {
            AppResult<Unit> result = sessions.inRequest(generation, () -> addShareUseCase.invoke(title, link));
            applyResult(generation, () -> {
                if (result.isSuccess()) {
                    editInternal(b -> b.showShareForm = false);
                    _events.emit(new MineUiEvent.ToastRes(com.playhm.android.core.designsystem.R.string.mine_share_added));
                } else _events.emit(new MineUiEvent.ToastError(result.getError()));
            });
            if (result.isSuccess()) loadShareFirst(generation);
        });
        return true;
    }

    public void deleteShare(long id) {
        submitForSession(generation -> request(generation, () -> mineRepo.deleteShare(id), r -> {
            if (r instanceof AppResult.Success<?>) {
                editInternal(b -> { List<Article> l = new ArrayList<>(); for (Article a : b.shareItems) if (a.id != id) l.add(a); b.shareItems = l; });
                _events.emit(new MineUiEvent.ToastRes(com.playhm.android.core.designsystem.R.string.mine_share_deleted));
            } else if (r instanceof AppResult.Error<Unit> e) _events.emit(new MineUiEvent.ToastError(e.error));
        }));
    }

    public void removeHistoryItem(@NonNull String link) { scope.submit(executors.io, () -> historyRepo.removeVisit(link)); }
    public void clearHistory() { scope.submit(executors.io, historyRepo::clearAllVisits); }
    public void recordClick(@NonNull String link, @NonNull String title) { scope.submit(executors.io, () -> recordVisit.invoke(link, title)); }
    public void setThemeMode(@NonNull ThemeMode m, @Nullable Runnable onDone) { scope.submit(executors.io, () -> { settingsRepo.setThemeMode(m); if (onDone != null) executors.postMain(onDone); }); }
    public void setLanguageMode(@NonNull LanguageMode m, @Nullable Runnable onDone) { scope.submit(executors.io, () -> { settingsRepo.setLanguageMode(m); if (onDone != null) executors.postMain(onDone); }); }
    public void setSkin(@NonNull AppSkin skin) { if (skin != uiState.getValue().settings.skin) scope.submit(executors.io, () -> settingsRepo.setSkin(skin)); }

    public void logout() {
        submitForSession(generation -> {
            long loggedOut = authRepo.logout();
            applyResult(loggedOut, () -> _events.emit(new MineUiEvent.ToastRes(
                com.playhm.android.core.designsystem.R.string.mine_logout_success)));
        });
    }

    private void handle401(long generation, Throwable e) {
        if (WanError.isNotLoggedInError(e) && !scope.isCancelled()) {
            sessions.inRequest(generation, authRepo::refreshUserInfo);
        }
    }
    private boolean isSessionUserPresent() {
        AuthSessionState s = authRepo.getSessionState().getValue();
        return s instanceof AuthSessionState.Authenticated || (s instanceof AuthSessionState.Error err && err.cachedUser != null);
    }
    @Override protected void onCleared() { for (Subscription s : subs) s.close(); scope.cancelAll(); super.onCleared(); }
}
