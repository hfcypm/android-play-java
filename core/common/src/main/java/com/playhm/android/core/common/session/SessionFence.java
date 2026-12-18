package com.playhm.android.core.common.session;

import java.util.concurrent.CancellationException;
import java.util.function.LongConsumer;
import java.util.function.Supplier;
import javax.inject.Inject;
import javax.inject.Singleton;

/** Serializes local session transitions and commits; never hold its monitor during network IO. */
@Singleton
public final class SessionFence {
    private final ThreadLocal<Long> request = new ThreadLocal<>();
    private long generation;

    @Inject public SessionFence() { }

    public synchronized long current() { return generation; }

    public synchronized <T> T read(Supplier<T> snapshot) { return snapshot.get(); }

    /** A nested call or retry retains the generation of its originating operation. */
    public long requestGeneration() {
        Long bound = request.get();
        return bound != null ? bound : current();
    }

    public synchronized long advance(LongConsumer transition) {
        long next = ++generation;
        transition.accept(next);
        return next;
    }

    public synchronized boolean commit(long expected, Runnable effect) {
        if (expected != generation) return false;
        effect.run();
        return true;
    }

    public <T> T inRequest(long expected, Supplier<T> work) {
        Long previous = request.get();
        request.set(expected);
        try {
            if (expected != current()) throw new CancellationException("Session changed");
            return work.get();
        } finally {
            if (previous == null) request.remove(); else request.set(previous);
        }
    }
}
