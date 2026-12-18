package com.playhm.android.core.common.async;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class TaskScope {
    @Nullable private final PlayHmExecutors executors;
    private final CopyOnWriteArrayList<Future<?>> futures = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Subscription> subscriptions = new CopyOnWriteArrayList<>();
    private final AtomicBoolean cancelled = new AtomicBoolean(false);

    public TaskScope() {
        this.executors = null;
    }

    public TaskScope(@NonNull PlayHmExecutors executors) {
        this.executors = executors;
    }

    public boolean isCancelled() { return cancelled.get(); }

    @NonNull
    public Future<?> submit(@NonNull ExecutorService executor, @NonNull Runnable task) {
        return launch(executor, task);
    }

    @NonNull
    public Future<?> launchIo(@NonNull Runnable task) {
        return launch(executors.io(), task);
    }

    @NonNull
    public <T> Future<?> launchIo(@NonNull Supplier<T> work, @NonNull Consumer<T> onResult) {
        return launch(executors.io(), () -> {
            if (cancelled.get()) return;
            T result = work.get();
            if (cancelled.get() || Thread.currentThread().isInterrupted()) return;
            executors.postMain(() -> {
                if (!cancelled.get()) onResult.accept(result);
            });
        });
    }

    @NonNull
    public Future<?> launch(@NonNull ExecutorService executor, @NonNull Runnable task) {
        if (cancelled.get()) return CompletableFuture.completedFuture(null);
        FutureTask<Void> future = new FutureTask<>(() -> {
            try {
                if (!cancelled.get()) task.run();
            } catch (CancellationException ignored) {
                // ignore expected cancellation
            }
        }, null) {
            @Override protected void done() { futures.remove(this); }
        };
        // Register before execute: an inline or fast executor can complete before execute returns.
        futures.add(future);
        if (cancelled.get()) {
            future.cancel(true);
        } else {
            try {
                executor.execute(future);
            } catch (RuntimeException e) {
                future.cancel(false);
                throw e;
            }
        }
        return future;
    }

    @NonNull
    public ScheduledFuture<?> schedule(long delayMs, @NonNull Runnable task) {
        ScheduledFuture<?> f = executors.scheduler().schedule(() -> {
            if (!cancelled.get()) {
                executors.postMain(() -> {
                    if (!cancelled.get()) task.run();
                });
            }
        }, delayMs, TimeUnit.MILLISECONDS);
        futures.add(f);
        return f;
    }

    @NonNull
    public ScheduledFuture<?> schedulePeriodic(long initialDelayMs, long periodMs, @NonNull Runnable task) {
        ScheduledFuture<?> f = executors.scheduler().scheduleWithFixedDelay(() -> {
            if (!cancelled.get()) {
                executors.io().execute(() -> {
                    if (!cancelled.get()) task.run();
                });
            }
        }, initialDelayMs, periodMs, TimeUnit.MILLISECONDS);
        futures.add(f);
        return f;
    }

    @NonNull
    public <T> Subscription observe(@NonNull StateHolder<T> holder, @NonNull Consumer<T> consumer) {
        Subscription sub = holder.observe(v -> {
            if (!cancelled.get()) consumer.accept(v);
        });
        subscriptions.add(sub);
        return sub;
    }

    @NonNull
    public Subscription track(@NonNull Subscription sub) {
        if (cancelled.get()) sub.close();
        else subscriptions.add(sub);
        return sub;
    }

    public void cancelAll() {
        if (cancelled.compareAndSet(false, true)) {
            for (Future<?> f : futures) f.cancel(true);
            futures.clear();
            for (Subscription s : subscriptions) s.close();
            subscriptions.clear();
        }
    }
}
