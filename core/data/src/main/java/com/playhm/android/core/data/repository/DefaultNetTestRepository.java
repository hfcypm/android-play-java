package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.google.gson.JsonObject;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.network.client.RawHttpResult;
import com.playhm.android.core.network.client.WanHttpClient;
import com.playhm.android.core.network.dto.WanDtos;
import com.playhm.android.core.network.policy.WanEndpoints;
import java.util.Collections;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultNetTestRepository implements NetTestRepository {
    private final WanHttpClient http;
    @Inject public DefaultNetTestRepository(@NonNull WanHttpClient http) { this.http = http; }

    @NonNull @Override
    public AppResult<HttpBinRawEcho> runGetRaw() {
        return AppResult.runWanCatching(() -> {
            RawHttpResult raw = http.fetchRaw("/get?platform=Android&module=android-play", "GET",
                null, null, WanEndpoints.HTTPBIN_BASE_URL, false, 0, null, Collections.emptyMap(), null);
            return new HttpBinRawEcho(raw.status, raw.costMs, raw.text);
        });
    }

    @NonNull @Override
    public AppResult<HttpBinTypedEcho> runGetTyped() {
        return AppResult.runWanCatching(() -> {
            RawHttpResult raw = http.fetchRaw("/get?q=test", "GET",
                null, null, WanEndpoints.HTTPBIN_BASE_URL, false, 0, null, Collections.emptyMap(), null);
            if (!raw.ok) throw WanError.fromStatus(raw.status);
            WanDtos.HttpBinEchoDto dto = http.gson.fromJson(raw.text, WanDtos.HttpBinEchoDto.class);
            return new HttpBinTypedEcho(dto != null && dto.url != null ? dto.url : "",
                dto != null && dto.origin != null ? dto.origin : "");
        });
    }

    @NonNull @Override
    public AppResult<HttpBinRawEcho> runPostJson(@NonNull String name, @NonNull String framework) {
        return AppResult.runWanCatching(() -> {
            JsonObject obj = new JsonObject();
            obj.addProperty("name", name);
            obj.addProperty("framework", framework);
            RawHttpResult raw = http.fetchRaw("/post", "POST", null, obj.toString(),
                WanEndpoints.HTTPBIN_BASE_URL, false, 0, null, Collections.emptyMap(), null);
            return new HttpBinRawEcho(raw.status, raw.costMs, raw.text);
        });
    }
}
