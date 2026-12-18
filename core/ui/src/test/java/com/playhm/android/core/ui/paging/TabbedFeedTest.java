package com.playhm.android.core.ui.paging;

import static org.junit.Assert.*;

import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.PageData;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

public class TabbedFeedTest {
    @Test public void lateAppendCannotPolluteNewTabOrAdvanceItsCursor() {
        Fixture f = new Fixture(1);
        f.start();
        f.feed.loadMore();
        f.feed.loadMore(); // One request even when infinite scroll fires twice.
        f.feed.selectTab(2);
        f.completeIo(1);
        assertEquals(List.of(21L), f.state().items());
        f.completeIo(0);
        assertEquals(List.of(21L), f.state().items());
        f.feed.loadMore();
        f.completeIo(0);
        assertEquals(List.of(new PageRequest(1, 1, false), new PageRequest(2, 1, false),
            new PageRequest(1, 2, false), new PageRequest(2, 2, false)), f.requests);
        assertEquals(List.of(21L, 22L), f.state().items());
    }

    @Test public void staleAppendFailureDoesNotClearRefreshStateOrEmitError() {
        Fixture f = new Fixture(1);
        f.start();
        f.feed.loadMore();
        f.failNextPage = true;
        f.io.runAt(0); // The old failure is already enqueued for main-thread delivery.
        f.feed.refresh();
        f.main.runAt(0);
        assertTrue(f.state().isRefreshing());
        assertEquals(List.of(11L), f.state().items());
        assertTrue(f.errors.isEmpty());
        f.completeIo(0);
        f.completeIo(0);
        assertEquals(new PageRequest(1, 1, true), f.requests.get(2));
        assertFalse(f.state().isRefreshing());
    }

    @Test public void tabsReloadCannotUndoANewerSelection() {
        Fixture f = new Fixture(1);
        f.start();
        f.feed.refresh();
        f.feed.selectTab(2);
        f.completeIo(1);
        f.completeIo(0);
        assertEquals(2, f.state().tabId());
        assertEquals(List.of(21L), f.state().items());
        assertTrue(f.io.pending.isEmpty());
    }

    @Test public void removingSelectedTabClearsItsItemsBeforeReplacementLoads() {
        Fixture f = new Fixture(1);
        f.start();
        f.tabs = List.of(2L);
        f.feed.refresh();
        f.completeIo(0);
        assertEquals(2, f.state().tabId());
        assertTrue(f.state().items().isEmpty());
        f.completeIo(0);
        assertEquals(List.of(21L), f.state().items());
    }

    @Test public void failedAppendRetainsDataAndRetriesSamePageThenDeduplicates() {
        Fixture f = new Fixture(0);
        f.start();
        f.failNextPage = true;
        f.feed.loadMore();
        f.completeIo(0);
        assertFalse(f.state().isAppending());
        assertEquals(List.of(11L), f.state().items());
        assertEquals(1, f.errors.size());
        f.feed.loadMore();
        f.completeIo(0);
        assertEquals(List.of(new PageRequest(1, 0, false), new PageRequest(1, 1, false),
            new PageRequest(1, 1, false)), f.requests);
        assertEquals(List.of(11L, 12L), f.state().items());
        assertFalse(f.state().hasMore());
        f.feed.loadMore();
        assertTrue(f.io.pending.isEmpty());
    }

    @Test public void closeSuppressesAlreadyQueuedResultAndNewRequests() {
        Fixture f = new Fixture(1);
        f.feed.loadTabs(false);
        f.io.runAt(0);
        f.feed.close();
        f.main.runAt(0);
        f.feed.refresh();
        assertEquals(TabbedFeed.NO_TAB, f.state().tabId());
        assertTrue(f.io.pending.isEmpty());
    }

    private record PageRequest(long tabId, int page, boolean force) { }

    private static final class Fixture implements TabbedFeed.Source<Long, Long> {
        final ManualExecutor io = new ManualExecutor();
        final ManualExecutor main = new ManualExecutor();
        final List<PageRequest> requests = new ArrayList<>();
        final List<Throwable> errors = new ArrayList<>();
        final TabbedFeed<Long, Long> feed;
        final StateHolder<TabbedFeed.State<Long, Long>> state;
        final int firstPage;
        List<Long> tabs = List.of(1L, 2L);
        boolean failNextPage;

        Fixture(int firstPage) {
            this.firstPage = firstPage;
            PlayHmExecutors executors = new PlayHmExecutors(io, io, PlayHmExecutors.direct().scheduler(),
                main, () -> false, false);
            feed = new TabbedFeed<>(executors, this, firstPage, id -> id, id -> id);
            state = feed.state(value -> value);
            feed.errors().observe(errors::add);
        }

        @Override public AppResult<List<Long>> loadTabs(boolean force) { return AppResult.success(tabs); }

        @Override public AppResult<PageData<Long>> loadPage(long tabId, int page, boolean force) {
            requests.add(new PageRequest(tabId, page, force));
            if (failNextPage) {
                failNextPage = false;
                return AppResult.error(WanError.timeout("page timeout"));
            }
            long firstId = 10 * tabId + 1;
            return AppResult.success(page == firstPage ? new PageData<>(List.of(firstId), false)
                : new PageData<>(List.of(firstId, firstId + 1), true));
        }

        void start() {
            feed.loadTabs(false);
            completeIo(0);
            completeIo(0);
        }

        void completeIo(int index) { io.runAt(index); main.runAt(0); }
        TabbedFeed.State<Long, Long> state() { return state.getValue(); }
    }

    private static final class ManualExecutor extends AbstractExecutorService {
        final List<Runnable> pending = new ArrayList<>();
        void runAt(int index) { pending.remove(index).run(); }
        @Override public void execute(Runnable command) { pending.add(command); }
        @Override public void shutdown() { throw new UnsupportedOperationException(); }
        @Override public List<Runnable> shutdownNow() { throw new UnsupportedOperationException(); }
        @Override public boolean isShutdown() { return false; }
        @Override public boolean isTerminated() { return false; }
        @Override public boolean awaitTermination(long timeout, TimeUnit unit) { return false; }
    }
}
