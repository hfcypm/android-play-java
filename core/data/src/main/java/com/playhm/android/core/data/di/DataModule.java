package com.playhm.android.core.data.di;

import com.playhm.android.core.data.repository.*;
import com.playhm.android.core.domain.repository.*;
import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public abstract class DataModule {
    @Binds @Singleton public abstract HomeRepository bindHomeRepository(DefaultHomeRepository impl);
    @Binds @Singleton public abstract ProjectRepository bindProjectRepository(DefaultProjectRepository impl);
    @Binds @Singleton public abstract OfficialRepository bindOfficialRepository(DefaultOfficialRepository impl);
    @Binds @Singleton public abstract SystemRepository bindSystemRepository(DefaultSystemRepository impl);
    @Binds @Singleton public abstract AuthRepository bindAuthRepository(DefaultAuthRepository impl);
    @Binds @Singleton public abstract MineRepository bindMineRepository(DefaultMineRepository impl);
    @Binds @Singleton public abstract HistoryRepository bindHistoryRepository(DefaultHistoryRepository impl);
    @Binds @Singleton public abstract SettingsRepository bindSettingsRepository(DefaultSettingsRepository impl);
    @Binds @Singleton public abstract NetTestRepository bindNetTestRepository(DefaultNetTestRepository impl);
    @Binds @Singleton public abstract StockFlashRepository bindStockFlashRepository(DefaultStockFlashRepository impl);
    @Binds @Singleton public abstract MarketRepository bindMarketRepository(DefaultMarketRepository impl);
}
