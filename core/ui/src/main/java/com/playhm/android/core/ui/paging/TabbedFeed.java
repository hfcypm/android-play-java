package com.playhm.android.core.ui.paging;

import androidx.annotation.MainThread;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.async.EventHolder;
import com.playhm.android.core.common.async.MutableEventHolder;
import com.playhm.android.core.common.async.MutableStateHolder;
import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.async.TaskScope;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.PageData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/** Owns the selection, pagination cursor and request ordering of one tabbed list. */
@MainThread
public final class TabbedFeed<Tab, Item> implements AutoCloseable {
    public static final long NO_TAB = -1L;

    public interface Source<Tab, Item> {
        AppResult<List<Tab>> loadTabs(boolean forceRefresh);
        AppResult<PageData<Item>> loadPage(long tabId, int page, boolean forceRefresh);
    }

    public enum Phase { LOADING_TABS, LOADING_FIRST, REFRESHING, APPENDING, IDLE }

    public record State<Tab, Item>(List<Tab> tabs, long tabId, List<Item> items, Phase phase,
                                   boolean hasMore, @Nullable WanError error) {
        public boolean isLoading() {
            return items.isEmpty() && (phase == Phase.LOADING_TABS || phase == Phase.LOADING_FIRST
                || phase == Phase.REFRESHING);
        }
        public boolean isRefreshing() { return phase == Phase.REFRESHING; }
        public boolean isAppending() { return phase == Phase.APPENDING; }
    }

    private final Source<Tab, Item> source;
    private final ToLongFunction<Tab> tabKey;
    private final ToLongFunction<Item> itemKey;
    private final int firstPage;
    private final TaskScope scope;
    private final MutableStateHolder<State<Tab, Item>> state = new MutableStateHolder<>(
        new State<>(List.of(), NO_TAB, List.of(), Phase.LOADING_TABS, false, null));
    private final MutableEventHolder<Throwable> errors = new MutableEventHolder<>();
    private long generation;
    private int nextPage;

    public TabbedFeed(PlayHmExecutors executors, Source<Tab, Item> source, int firstPage,
                      ToLongFunction<Tab> tabKey, ToLongFunction<Item> itemKey) {
        this.scope = new TaskScope(executors);
        this.source = source;
        this.firstPage = firstPage;
        this.nextPage = firstPage;
        this.tabKey = tabKey;
        this.itemKey = itemKey;
    }

    public <UiState> StateHolder<UiState> state(Function<State<Tab, Item>, UiState> mapper) {
        return state.map(mapper);
    }

    public EventHolder<Throwable> errors() { return errors; }

    public void loadTabs(boolean forceRefresh) { reloadTabs(forceRefresh, Phase.LOADING_TABS); }

    private void reloadTabs(boolean forceRefresh, Phase phase) {
        if (scope.isCancelled()) return;
        State<Tab, Item> s = state.getValue();
        long request = ++generation;
        publish(new State<>(s.tabs(), s.tabId(), s.items(), phase, s.hasMore(), null));
        if (!isCurrent(request)) return;
        scope.launchIo(() -> source.loadTabs(forceRefresh), result -> {
            if (!isCurrent(request)) return;
            if (result instanceof AppResult.Success<List<Tab>> success) {
                List<Tab> tabs = List.copyOf(success.data);
                long selected = contains(tabs, s.tabId()) ? s.tabId()
                    : tabs.isEmpty() ? NO_TAB : tabKey.applyAsLong(tabs.get(0));
                if (selected == NO_TAB) {
                    nextPage = firstPage;
                    publish(new State<>(tabs, NO_TAB, List.of(), Phase.IDLE, false, null));
                } else {
                    boolean keepItems = selected == s.tabId();
                    loadFirst(tabs, selected, keepItems ? s.items() : List.of(),
                        keepItems && s.hasMore(), forceRefresh,
                        phase == Phase.REFRESHING ? Phase.REFRESHING : Phase.LOADING_FIRST);
                }
            } else {
                fail(request, s, (AppResult.Error<List<Tab>>) result);
            }
        });
    }

    public void selectTab(long tabId) {
        if (scope.isCancelled()) return;
        State<Tab, Item> s = state.getValue();
        if (!contains(s.tabs(), tabId) || (s.tabId() == tabId &&
            (!s.items().isEmpty() || s.phase() != Phase.IDLE))) return;
        loadFirst(s.tabs(), tabId, List.of(), false, false, Phase.LOADING_FIRST);
    }

    public void refresh() { reloadTabs(true, Phase.REFRESHING); }

    public void retry() {
        if (scope.isCancelled()) return;
        State<Tab, Item> s = state.getValue();
        if (s.tabId() == NO_TAB) loadTabs(true);
        else loadFirst(s.tabs(), s.tabId(), s.items(), s.hasMore(), true, Phase.LOADING_FIRST);
    }

    public void loadMore() {
        if (scope.isCancelled()) return;
        State<Tab, Item> s = state.getValue();
        if (s.tabId() == NO_TAB || s.phase() != Phase.IDLE || !s.hasMore()) return;
        long request = ++generation;
        int page = nextPage;
        publish(new State<>(s.tabs(), s.tabId(), s.items(), Phase.APPENDING, true, null));
        loadPage(request, s, page, false, true);
    }

    private void loadFirst(List<Tab> tabs, long tabId, List<Item> items, boolean hasMore,
                           boolean forceRefresh, Phase phase) {
        long request = ++generation;
        State<Tab, Item> s = new State<>(tabs, tabId, items, phase, hasMore, null);
        publish(s);
        loadPage(request, s, firstPage, forceRefresh, false);
    }

    private void loadPage(long request, State<Tab, Item> s, int page, boolean forceRefresh,
                          boolean append) {
        if (!isCurrent(request)) return;
        scope.launchIo(() -> source.loadPage(s.tabId(), page, forceRefresh), result -> {
            if (!isCurrent(request)) return;
            if (result instanceof AppResult.Success<PageData<Item>> success) {
                List<Item> items = append ? merge(s.items(), success.data.items) : List.copyOf(success.data.items);
                nextPage = page + 1;
                publish(new State<>(s.tabs(), s.tabId(), items, Phase.IDLE, success.data.hasNextPage(), null));
            } else {
                fail(request, s, (AppResult.Error<PageData<Item>>) result);
            }
        });
    }

    private void fail(long request, State<Tab, Item> s, AppResult.Error<?> result) {
        boolean empty = s.items().isEmpty();
        publish(new State<>(s.tabs(), s.tabId(), s.items(), Phase.IDLE, s.hasMore(), empty ? result.error : null));
        if (!empty && isCurrent(request)) errors.emit(result.error);
    }

    private List<Item> merge(List<Item> current, List<Item> incoming) {
        Map<Long, Item> byId = new LinkedHashMap<>();
        for (Item item : current) byId.putIfAbsent(itemKey.applyAsLong(item), item);
        for (Item item : incoming) byId.putIfAbsent(itemKey.applyAsLong(item), item);
        return List.copyOf(byId.values());
    }

    private boolean contains(List<Tab> tabs, long id) {
        return id != NO_TAB && tabs.stream().anyMatch(tab -> tabKey.applyAsLong(tab) == id);
    }

    private void publish(State<Tab, Item> s) { state.setValue(s); }

    private boolean isCurrent(long request) { return request == generation && !scope.isCancelled(); }

    @Override public void close() { scope.cancelAll(); }
}
