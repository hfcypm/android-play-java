package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.StockFlashRepository;
import com.playhm.android.core.model.StockFlashPage;
import com.playhm.android.core.network.client.StockFlashNetworkDataSource;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultStockFlashRepository implements StockFlashRepository {
    private final StockFlashNetworkDataSource dataSource;
    @Inject public DefaultStockFlashRepository(@NonNull StockFlashNetworkDataSource dataSource) { this.dataSource = dataSource; }

    @NonNull @Override
    public AppResult<StockFlashPage> getFlashPage(int page, @NonNull String cursor, int pageSize) {
        return AppResult.runWanCatching(() -> dataSource.fetchFlashPage(page, cursor, pageSize));
    }
}
