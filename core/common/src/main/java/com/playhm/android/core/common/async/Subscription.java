package com.playhm.android.core.common.async;

@FunctionalInterface
public interface Subscription extends AutoCloseable {
    Subscription EMPTY = () -> { };
    @Override void close();
}
