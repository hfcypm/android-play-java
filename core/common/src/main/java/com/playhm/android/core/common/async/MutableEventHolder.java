package com.playhm.android.core.common.async;

import androidx.annotation.NonNull;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class MutableEventHolder<T> implements EventHolder<T> {
    private final CopyOnWriteArrayList<Consumer<T>> listeners = new CopyOnWriteArrayList<>();

    public void emit(T event) {
        for (Consumer<T> listener : listeners) {
            listener.accept(event);
        }
    }

    @NonNull
    @Override
    public Subscription observe(@NonNull Consumer<T> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    @NonNull public EventHolder<T> asEventHolder() { return this; }
}
