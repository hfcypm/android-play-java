package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.StockFlashPage;

public interface StockFlashRepository {
    @NonNull AppResult<StockFlashPage> getFlashPage(int page, @NonNull String cursor, int pageSize);
    @NonNull default AppResult<StockFlashPage> getFlashPage(int page, @NonNull String cursor) {
        return getFlashPage(page, cursor, StockFlashPage.PAGE_SIZE);
    }
    @NonNull default AppResult<StockFlashPage> getFlashPage() {
        return getFlashPage(1, "", StockFlashPage.PAGE_SIZE);
    }
}
