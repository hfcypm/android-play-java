package com.playhm.android.core.data.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.error.WanErrorKind;
import com.playhm.android.core.common.result.AppResult;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import javax.inject.Inject;
import javax.inject.Singleton;
import timber.log.Timber;

@Singleton
public final class MarketSourceRouter {
    public static final int FAILURE_THRESHOLD = 3;
    public static final long COOLDOWN_MS = 5L * 60L * 1000L;

    @FunctionalInterface
    public interface Supplier<T> {
        T get() throws Throwable;
    }

    private static final class Health {
        int consecutiveFailures;
        long cooldownUntilMillis;
        @Nullable WanError lastError;
        long lastSuccessAtMillis;
        long lastCostMs;
    }

    public static final class CapabilityHealth {
        @NonNull public final MarketCapability capability;
        public final int consecutiveFailures;
        public final boolean coolingDown;
        public final long cooldownRemainMs;
        @Nullable public final WanError lastError;
        public final long lastSuccessAtMillis;
        public final long lastCostMs;

        public CapabilityHealth(@NonNull MarketCapability capability, int consecutiveFailures, boolean coolingDown,
                                long cooldownRemainMs, @Nullable WanError lastError, long lastSuccessAtMillis, long lastCostMs) {
            this.capability = capability;
            this.consecutiveFailures = consecutiveFailures;
            this.coolingDown = coolingDown;
            this.cooldownRemainMs = cooldownRemainMs;
            this.lastError = lastError;
            this.lastSuccessAtMillis = lastSuccessAtMillis;
            this.lastCostMs = lastCostMs;
        }
    }

    private final Map<MarketCapability, Health> health = new EnumMap<>(MarketCapability.class);

    @Inject public MarketSourceRouter() { }

    @NonNull
    public <T> AppResult<SourceCall<T>> route(
        @NonNull MarketCapability capability,
        @NonNull Supplier<T> primary,
        @Nullable Supplier<T> fallback
    ) {
        return route(capability, primary, fallback, System::currentTimeMillis);
    }

    @NonNull
    public <T> AppResult<SourceCall<T>> route(
        @NonNull MarketCapability capability,
        @NonNull Supplier<T> primary,
        @Nullable Supplier<T> fallback,
        @NonNull LongSupplier nowMillis
    ) {
        long now = nowMillis.getAsLong();
        Health state;
        boolean coolingDown;
        synchronized (health) {
            state = health.computeIfAbsent(capability, k -> new Health());
            coolingDown = state.cooldownUntilMillis > now;
        }
        if (coolingDown && fallback != null) {
            Timber.d("market: %s 冷却中，直接走备源", capability);
            return tryFallback(capability, fallback, nowMillis, state);
        }

        long started = now;
        AppResult<T> primaryResult = AppResult.runWanCatching(primary::get);
        if (primaryResult instanceof AppResult.Success<T> s) {
            long cost = nowMillis.getAsLong() - started;
            synchronized (health) {
                state.consecutiveFailures = 0;
                state.cooldownUntilMillis = 0L;
                state.lastSuccessAtMillis = now;
                state.lastCostMs = cost;
            }
            return new AppResult.Success<>(new SourceCall<>(s.data, MarketSourceName.EASTMONEY, cost));
        }

        WanError err = ((AppResult.Error<?>) primaryResult).error;
        synchronized (health) {
            state.consecutiveFailures += 1;
            state.lastError = err;
            if (shouldCooldown(err) && state.consecutiveFailures >= FAILURE_THRESHOLD) {
                state.cooldownUntilMillis = now + COOLDOWN_MS;
                Timber.w(err, "market: %s 连续失败 %d 次，冷却 %d ms", capability, state.consecutiveFailures, COOLDOWN_MS);
            }
        }
        boolean canFallback = fallback != null && err.kind != WanErrorKind.CLIENT;
        if (canFallback) {
            AppResult<SourceCall<T>> fb = tryFallback(capability, fallback, nowMillis, state);
            return fb instanceof AppResult.Success ? fb : new AppResult.Error<>(err);
        }
        return new AppResult.Error<>(err);
    }

    private <T> AppResult<SourceCall<T>> tryFallback(
        MarketCapability capability, Supplier<T> fallback, LongSupplier nowMillis, Health state
    ) {
        long started = nowMillis.getAsLong();
        AppResult<T> res = AppResult.runWanCatching(fallback::get);
        if (res instanceof AppResult.Success<T> s) {
            long end = nowMillis.getAsLong();
            synchronized (health) {
                state.lastSuccessAtMillis = end;
                state.lastCostMs = end - started;
            }
            Timber.i("market: %s 使用备源成功（%d ms）", capability, end - started);
            return new AppResult.Success<>(new SourceCall<>(s.data, MarketSourceName.TENCENT, end - started));
        }
        return new AppResult.Error<>(((AppResult.Error<?>) res).error);
    }

    private static boolean shouldCooldown(WanError error) {
        return error.kind == WanErrorKind.NETWORK || error.kind == WanErrorKind.TIMEOUT
            || error.kind == WanErrorKind.SERVER || error.kind == WanErrorKind.PARSE;
    }

    @NonNull
    public List<CapabilityHealth> diagnosticsSnapshot(long nowMillis) {
        List<CapabilityHealth> out = new ArrayList<>();
        synchronized (health) {
            for (MarketCapability c : MarketCapability.values()) {
                Health s = health.get(c);
                if (s == null) {
                    out.add(new CapabilityHealth(c, 0, false, 0L, null, 0L, 0L));
                } else {
                    out.add(new CapabilityHealth(c, s.consecutiveFailures, s.cooldownUntilMillis > nowMillis,
                        Math.max(0L, s.cooldownUntilMillis - nowMillis), s.lastError, s.lastSuccessAtMillis, s.lastCostMs));
                }
            }
        }
        return out;
    }

    public void reset() { synchronized (health) { health.clear(); } }
}
