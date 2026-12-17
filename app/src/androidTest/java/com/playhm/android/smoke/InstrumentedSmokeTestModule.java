package com.playhm.android.smoke;

import com.playhm.android.core.data.di.DataModule;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.reader.*;
import com.playhm.android.core.testing.*;
import dagger.*;
import dagger.hilt.components.SingletonComponent;
import dagger.hilt.testing.TestInstallIn;
import javax.inject.Singleton;

@Module
@TestInstallIn(components = SingletonComponent.class, replaces = { DataModule.class, ReaderModule.class })
public final class InstrumentedSmokeTestModule {
    @Provides @Singleton public static HomeRepository home() { return new FakeContentRepositories.FakeHomeRepository(); }
    @Provides @Singleton public static ProjectRepository project() { return new FakeContentRepositories.FakeProjectRepository(); }
    @Provides @Singleton public static OfficialRepository official() { return new FakeContentRepositories.FakeOfficialRepository(); }
    @Provides @Singleton public static SystemRepository system() { return new FakeContentRepositories.FakeSystemRepository(); }
    @Provides @Singleton public static AuthRepository auth() { return new FakeAuthRepository(); }
    @Provides @Singleton public static MineRepository mine() { return new FakeMineRepository(); }
    @Provides @Singleton public static HistoryRepository history() { return new FakeHistoryRepository(); }
    @Provides @Singleton public static SettingsRepository settings() { return new FakeContentRepositories.FakeSettingsRepository(); }
    @Provides @Singleton public static NetTestRepository net() { return new FakeContentRepositories.FakeNetTestRepository(); }
    @Provides @Singleton public static StockFlashRepository flash() { return new FakeContentRepositories.FakeStockFlashRepository(); }
    @Provides @Singleton public static MarketRepository market() { return new FakeMarketRepository(); }
    @Provides @Singleton public static ArticleReaderExtractor reader() { return (u, f) -> new ReaderExtractResult.Fallback("instrumented"); }
}
