package com.playhm.android.core.database.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.util.Objects;

@Entity(tableName = "api_cache")
public final class ApiCacheEntity {
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "cache_key")
    public final String cacheKey;

    @NonNull
    @ColumnInfo(name = "tag")
    public final String tag;

    @NonNull
    @ColumnInfo(name = "payload_json")
    public final String payloadJson;

    @ColumnInfo(name = "updated_at")
    public final long updatedAt;

    @ColumnInfo(name = "ttl_millis")
    public final long ttlMillis;

    public ApiCacheEntity(
        @NonNull String cacheKey,
        @NonNull String tag,
        @NonNull String payloadJson,
        long updatedAt,
        long ttlMillis
    ) {
        this.cacheKey = cacheKey;
        this.tag = tag;
        this.payloadJson = payloadJson;
        this.updatedAt = updatedAt;
        this.ttlMillis = ttlMillis;
    }

    public boolean isFresh(long nowMillis) {
        return nowMillis - updatedAt <= ttlMillis;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ApiCacheEntity that)) return false;
        return updatedAt == that.updatedAt && ttlMillis == that.ttlMillis
            && Objects.equals(cacheKey, that.cacheKey)
            && Objects.equals(tag, that.tag)
            && Objects.equals(payloadJson, that.payloadJson);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cacheKey, tag, payloadJson, updatedAt, ttlMillis);
    }
}
