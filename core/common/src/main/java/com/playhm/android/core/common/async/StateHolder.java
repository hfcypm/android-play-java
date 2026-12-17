package com.playhm.android.core.common.async;

import androidx.annotation.NonNull;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

public interface StateHolder<T> {
    T getValue();

    @NonNull
    Subscription observe(@NonNull Consumer<T> listener);

    @NonNull
    default <R> StateHolder<R> map(@NonNull Function<T, R> mapper) {
        StateHolder<T> upstream = this;
        return new StateHolder<>() {
            @Override
            public R getValue() {
                return mapper.apply(upstream.getValue());
            }

            @NonNull
            @Override
            public Subscription observe(@NonNull Consumer<R> listener) {
                Object sentinel = new Object();
                AtomicReference<Object> last = new AtomicReference<>(sentinel);
                return upstream.observe(value -> {
                    R mapped = mapper.apply(value);
                    Object prev = last.getAndSet(mapped);
                    if (prev == sentinel || !Objects.equals(prev, mapped)) {
                        listener.accept(mapped);
                    }
                });
            }
        };
    }

    @NonNull
    static <T> StateHolder<T> of(T constant) {
        return new StateHolder<>() {
            @Override public T getValue() { return constant; }
            @NonNull @Override public Subscription observe(@NonNull Consumer<T> listener) {
                listener.accept(constant);
                return Subscription.EMPTY;
            }
        };
    }
}
