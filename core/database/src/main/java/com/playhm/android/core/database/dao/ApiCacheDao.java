package com.playhm.android.core.database.dao;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import com.playhm.android.core.database.entity.ApiCacheEntity;

@Dao
public interface ApiCacheDao {
    @Nullable
    @Query("SELECT * FROM api_cache WHERE cache_key = :cacheKey LIMIT 1")
    ApiCacheEntity getByKey(@NonNull String cacheKey);

    @Upsert
    void upsert(@NonNull ApiCacheEntity entry);

    @Query("DELETE FROM api_cache WHERE cache_key = :cacheKey")
    void evictByKey(@NonNull String cacheKey);

    @Query("DELETE FROM api_cache WHERE tag = :tag")
    void evictByTag(@NonNull String tag);

    @Query("DELETE FROM api_cache WHERE (:nowMillis - updated_at) > :maxStaleMillis")
    void pruneExpired(long nowMillis, long maxStaleMillis);
}
