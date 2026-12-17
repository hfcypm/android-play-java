package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.result.AppResult;

public interface NetTestRepository {
    @NonNull AppResult<HttpBinRawEcho> runGetRaw();
    @NonNull AppResult<HttpBinTypedEcho> runGetTyped();
    @NonNull AppResult<HttpBinRawEcho> runPostJson(@NonNull String name, @NonNull String framework);
}
