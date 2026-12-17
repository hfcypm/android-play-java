package com.playhm.android.core.common.async;

import androidx.annotation.NonNull;
import java.util.function.Consumer;

public interface EventHolder<T> {
    @NonNull Subscription observe(@NonNull Consumer<T> listener);
}
