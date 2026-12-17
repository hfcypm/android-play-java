package com.playhm.android.core.common.async;

import androidx.annotation.NonNull;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Callable;
import java.util.concurrent.Delayed;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

public final class PlayHmExecutors {
    @NonNull public final ExecutorService io;
    @NonNull public final ExecutorService computation;
    @NonNull public final ScheduledExecutorService scheduler;
    @NonNull public final Executor mainThread;
    @NonNull private final BooleanSupplier mainThreadCheck;
    private final boolean directMode;

    public PlayHmExecutors(
        @NonNull ExecutorService io,
        @NonNull ExecutorService computation,
        @NonNull ScheduledExecutorService scheduler,
        @NonNull Executor mainThread,
        @NonNull BooleanSupplier mainThreadCheck,
        boolean directMode
    ) {
        this.io = io;
        this.computation = computation;
        this.scheduler = scheduler;
        this.mainThread = mainThread;
        this.mainThreadCheck = mainThreadCheck;
        this.directMode = directMode;
    }

    @NonNull public ExecutorService io() { return io; }
    @NonNull public ExecutorService computation() { return computation; }
    @NonNull public ScheduledExecutorService scheduler() { return scheduler; }
    @NonNull public Executor mainThread() { return mainThread; }
    public boolean isMainThread() { return mainThreadCheck.getAsBoolean(); }
    public boolean isDirectMode() { return directMode; }

    public void postMain(@NonNull Runnable runnable) {
        if (mainThreadCheck.getAsBoolean()) {
            runnable.run();
        } else {
            mainThread.execute(runnable);
        }
    }

    @NonNull
    public static PlayHmExecutors createDefault(
        @NonNull Executor mainThread,
        @NonNull BooleanSupplier mainThreadCheck
    ) {
        int cpu = Math.max(2, Runtime.getRuntime().availableProcessors());
        return new PlayHmExecutors(
            Executors.newCachedThreadPool(namedFactory("playhm-io-")),
            Executors.newFixedThreadPool(cpu, namedFactory("playhm-cpu-")),
            Executors.newScheduledThreadPool(2, namedFactory("playhm-sched-")),
            mainThread,
            mainThreadCheck,
            false
        );
    }

    @NonNull
    public static PlayHmExecutors direct() {
        DirectScheduledExecutor exec = new DirectScheduledExecutor();
        return new PlayHmExecutors(exec, exec, exec, Runnable::run, () -> true, true);
    }

    private static ThreadFactory namedFactory(String prefix) {
        AtomicInteger counter = new AtomicInteger(1);
        return r -> {
            Thread t = new Thread(r, prefix + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
    }

    private static final class DirectScheduledExecutor
        extends AbstractExecutorService implements ScheduledExecutorService {
        private volatile boolean shutdown;
        @Override public void shutdown() { shutdown = true; }
        @NonNull @Override public List<Runnable> shutdownNow() { shutdown = true; return Collections.emptyList(); }
        @Override public boolean isShutdown() { return shutdown; }
        @Override public boolean isTerminated() { return shutdown; }
        @Override public boolean awaitTermination(long timeout, @NonNull TimeUnit unit) { return shutdown; }
        @Override public void execute(@NonNull Runnable command) { command.run(); }
        @NonNull @Override public ScheduledFuture<?> schedule(@NonNull Runnable command, long delay, @NonNull TimeUnit unit) {
            if (delay <= 0L) command.run();
            return new NoOpScheduledFuture<>(null);
        }
        @NonNull @Override public <V> ScheduledFuture<V> schedule(@NonNull Callable<V> callable, long delay, @NonNull TimeUnit unit) {
            if (delay <= 0L) {
                try { return new NoOpScheduledFuture<>(callable.call()); }
                catch (Exception e) { throw new RuntimeException(e); }
            }
            return new NoOpScheduledFuture<>(null);
        }
        @NonNull @Override public ScheduledFuture<?> scheduleAtFixedRate(@NonNull Runnable c, long i, long p, @NonNull TimeUnit u) {
            return new NoOpScheduledFuture<>(null);
        }
        @NonNull @Override public ScheduledFuture<?> scheduleWithFixedDelay(@NonNull Runnable c, long i, long d, @NonNull TimeUnit u) {
            return new NoOpScheduledFuture<>(null);
        }
    }

    private static final class NoOpScheduledFuture<V> implements ScheduledFuture<V> {
        private final V value;
        private volatile boolean cancelled;
        NoOpScheduledFuture(V value) { this.value = value; }
        @Override public long getDelay(@NonNull TimeUnit unit) { return 0L; }
        @Override public int compareTo(@NonNull Delayed o) { return 0; }
        @Override public boolean cancel(boolean mayInterruptIfRunning) { cancelled = true; return true; }
        @Override public boolean isCancelled() { return cancelled; }
        @Override public boolean isDone() { return true; }
        @Override public V get() { return value; }
        @Override public V get(long timeout, @NonNull TimeUnit unit) { return value; }
    }
}
