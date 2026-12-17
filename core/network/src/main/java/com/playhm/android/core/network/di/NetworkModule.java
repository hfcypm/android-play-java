package com.playhm.android.core.network.di;

import androidx.annotation.NonNull;
import com.google.gson.Gson;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.network.client.WanHttpClient;
import com.playhm.android.core.network.dto.WanJsonAdapters;
import com.playhm.android.core.network.interceptor.RequestTraceInterceptor;
import com.playhm.android.core.network.interceptor.WanSessionCookieInterceptor;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import java.util.concurrent.TimeUnit;
import javax.inject.Singleton;
import okhttp3.OkHttpClient;

@Module
@InstallIn(SingletonComponent.class)
public final class NetworkModule {
    @Provides
    @Singleton
    @NonNull
    public static Clock provideClock() {
        return Clock.SYSTEM;
    }

    @Provides
    @Singleton
    @NonNull
    public static Gson provideGson() {
        return WanJsonAdapters.createGson();
    }

    @Provides
    @Singleton
    @WanApiOkHttp
    @NonNull
    public static OkHttpClient provideWanOkHttpClient(
        @NonNull RequestTraceInterceptor traceInterceptor,
        @NonNull WanSessionCookieInterceptor cookieInterceptor
    ) {
        return new OkHttpClient.Builder()
            .connectTimeout(WanHttpClient.CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(WanHttpClient.READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .writeTimeout(WanHttpClient.READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .addInterceptor(traceInterceptor)
            .addInterceptor(cookieInterceptor)
            .build();
    }

    @Provides
    @Singleton
    @PlainExternalOkHttp
    @NonNull
    public static OkHttpClient providePlainExternalOkHttpClient() {
        return new OkHttpClient.Builder()
            .connectTimeout(10_000L, TimeUnit.MILLISECONDS)
            .readTimeout(15_000L, TimeUnit.MILLISECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .build();
    }

    @Provides
    @Singleton
    @NonNull
    public static WanHttpClient provideWanHttpClient(
        @WanApiOkHttp @NonNull OkHttpClient okHttpClient,
        @NonNull Gson gson,
        @NonNull Clock clock
    ) {
        return new WanHttpClient(okHttpClient, gson, clock);
    }
}
