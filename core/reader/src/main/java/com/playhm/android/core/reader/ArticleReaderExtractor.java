package com.playhm.android.core.reader;

import androidx.annotation.NonNull;

public interface ArticleReaderExtractor {
    @NonNull ReaderExtractResult extractArticle(@NonNull String url, boolean forceRefresh);
    @NonNull default ReaderExtractResult extractArticle(@NonNull String url) { return extractArticle(url, false); }
}
