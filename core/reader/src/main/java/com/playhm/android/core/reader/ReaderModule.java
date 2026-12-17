package com.playhm.android.core.reader;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public abstract class ReaderModule {
    @Binds
    @Singleton
    public abstract ArticleReaderExtractor bindArticleReaderExtractor(DefaultArticleReaderExtractor impl);
}
