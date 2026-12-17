package com.playhm.android.core.common.clock;

@FunctionalInterface
public interface Clock {
    Clock SYSTEM = System::currentTimeMillis;

    long nowMillis();
}
