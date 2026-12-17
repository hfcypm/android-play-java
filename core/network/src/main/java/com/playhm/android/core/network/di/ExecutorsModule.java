package com.playhm.android.core.network.di;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import com.playhm.android.core.common.async.PlayHmExecutors;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public final class ExecutorsModule {
    @Provides
    @Singleton
    @NonNull
    public static PlayHmExecutors provideExecutors() {
        Looper mainLooper = Looper.getMainLooper();
        if (mainLooper == null) {
            return PlayHmExecutors.createDefault(Runnable::run, () -> true);
        }
        Handler mainHandler = new Handler(mainLooper);
        return PlayHmExecutors.createDefault(
            mainHandler::post,
            () -> Looper.myLooper() == mainLooper
        );
    }
}
