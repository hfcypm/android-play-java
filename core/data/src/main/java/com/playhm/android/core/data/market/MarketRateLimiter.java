package com.playhm.android.core.data.market;

import java.util.ArrayDeque;
import java.util.concurrent.CancellationException;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class MarketRateLimiter {
    public static final long MIN_INTERVAL_MS = 220L;
    public static final int MAX_PER_MINUTE = 120;
    private static final long ONE_MINUTE_MS = 60_000L;

    private final Object lock = new Object();
    private long lastRequestAt = 0L;
    private final ArrayDeque<Long> recentTimestamps = new ArrayDeque<>();

    @Inject public MarketRateLimiter() { }

    public void acquire() {
        while (true) {
            long waitMs;
            synchronized (lock) { waitMs = reserveSlot(); }
            if (waitMs <= 0L) return;
            try { Thread.sleep(waitMs); }
            catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new CancellationException("Rate limiter interrupted");
            }
        }
    }

    private long reserveSlot() {
        long now = System.currentTimeMillis();
        pruneOlderThan(now - ONE_MINUTE_MS);
        if (recentTimestamps.size() >= MAX_PER_MINUTE) {
            long oldest = recentTimestamps.peekFirst();
            return Math.max(MIN_INTERVAL_MS, oldest + ONE_MINUTE_MS - now);
        }
        long earliest = lastRequestAt + MIN_INTERVAL_MS;
        if (now < earliest) return earliest - now;
        lastRequestAt = now;
        recentTimestamps.addLast(now);
        return 0L;
    }

    private void pruneOlderThan(long threshold) {
        while (!recentTimestamps.isEmpty() && recentTimestamps.peekFirst() < threshold) {
            recentTimestamps.removeFirst();
        }
    }

    public void reset() {
        synchronized (lock) { lastRequestAt = 0L; recentTimestamps.clear(); }
    }

    public int recentCount() {
        synchronized (lock) {
            pruneOlderThan(System.currentTimeMillis() - ONE_MINUTE_MS);
            return recentTimestamps.size();
        }
    }
}
