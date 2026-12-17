package com.playhm.android.core.common.async;

import androidx.annotation.NonNull;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

public final class MutableStateHolder<T> implements StateHolder<T> {
    private final AtomicReference<T> ref;
    private final CopyOnWriteArrayList<Consumer<T>> listeners = new CopyOnWriteArrayList<>();

    public MutableStateHolder(T initialValue) {
        this.ref = new AtomicReference<>(initialValue);
    }

    @Override public T getValue() { return ref.get(); }

    public void setValue(T newValue) {
        T prev = ref.getAndSet(newValue);
        if (!Objects.equals(prev, newValue)) notifyListeners(newValue);
    }

    public T update(@NonNull UnaryOperator<T> transform) {
        while (true) {
            T prev = ref.get();
            T next = transform.apply(prev);
            if (ref.compareAndSet(prev, next)) {
                if (!Objects.equals(prev, next)) notifyListeners(next);
                return next;
            }
        }
    }

    public void forceEmit() { notifyListeners(ref.get()); }

    @NonNull
    @Override
    public Subscription observe(@NonNull Consumer<T> listener) {
        listeners.add(listener);
        listener.accept(ref.get());
        return () -> listeners.remove(listener);
    }

    @NonNull public StateHolder<T> asStateHolder() { return this; }

    private void notifyListeners(T value) {
        for (Consumer<T> listener : listeners) {
            listener.accept(value);
        }
    }
}
