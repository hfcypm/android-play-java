package com.playhm.android.smoke;

import com.playhm.android.core.common.async.PlayHmExecutors;
import com.playhm.android.core.data.di.DataModule;
import com.playhm.android.core.domain.repository.*;
import com.playhm.android.core.model.User;
import com.playhm.android.core.network.di.ExecutorsModule;
import com.playhm.android.core.reader.*;
import com.playhm.android.core.testing.*;
import dagger.*;
import dagger.hilt.components.SingletonComponent;
import dagger.hilt.testing.TestInstallIn;
import java.util.*;
import javax.inject.Singleton;

@Module
@TestInstallIn(components = SingletonComponent.class, replaces = { DataModule.class, ReaderModule.class, ExecutorsModule.class })
public final class SmokeTestDataModule {
    @Provides @Singleton public static PlayHmExecutors executors() { return PlayHmExecutors.direct(); }
    @Provides @Singleton public static HomeRepository home() { return new FakeContentRepositories.FakeHomeRepository(); }
    @Provides @Singleton public static ProjectRepository project() { return new FakeContentRepositories.FakeProjectRepository(); }
    @Provides @Singleton public static OfficialRepository official() { return new FakeContentRepositories.FakeOfficialRepository(); }
    @Provides @Singleton public static SystemRepository system() { return new FakeContentRepositories.FakeSystemRepository(); }
    @Provides @Singleton public static AuthRepository auth() {
        return new FakeAuthRepository(new AuthSessionState.Authenticated(new User(88L, "smoke_user", "PlayHM Smoke", "", "", 520, 5, 18)));
    }
    @Provides @Singleton public static MineRepository mine() { return new FakeMineRepository(); }
    @Provides @Singleton public static HistoryRepository history() { return new FakeHistoryRepository(); }
    @Provides @Singleton public static SettingsRepository settings() { return new FakeContentRepositories.FakeSettingsRepository(); }
    @Provides @Singleton public static NetTestRepository net() { return new FakeContentRepositories.FakeNetTestRepository(); }
    @Provides @Singleton public static StockFlashRepository flash() { return new FakeContentRepositories.FakeStockFlashRepository(); }
    @Provides @Singleton public static MarketRepository market() { return new FakeMarketRepository(); }
    @Provides @Singleton public static ArticleReaderExtractor reader() {
        return (u, f) -> new ReaderExtractResult.Success(List.of(
            new ReaderNode("h2", null, null, List.of(new ReaderNode(ReaderSanitizer.TEXT_TAG, "Smoke Extracted Heading", null, null))),
            new ReaderNode("p", null, null, List.of(new ReaderNode(ReaderSanitizer.TEXT_TAG, "Smoke body.", null, null)))
        ));
    }
}
