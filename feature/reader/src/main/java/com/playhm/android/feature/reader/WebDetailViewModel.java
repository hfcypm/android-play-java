package com.playhm.android.feature.reader;

import androidx.annotation.NonNull;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.domain.usecase.RecordArticleVisitUseCase;
import com.playhm.android.core.model.ReaderFontRatio;
import com.playhm.android.core.reader.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.net.URI;
import java.util.Collections;
import javax.inject.Inject;

@HiltViewModel
public class WebDetailViewModel extends ViewModel {
    private final URI parsedUri;
    private final ArticleReaderExtractor extractor;
    private final SettingsRepository settingsRepo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<WebDetailUiState> _uiState;
    public final StateHolder<WebDetailUiState> uiState;
    private final Subscription settingsSub;

    @Inject public WebDetailViewModel(SavedStateHandle sh, ArticleReaderExtractor extractor, SettingsRepository settingsRepo,
                                      RecordArticleVisitUseCase recordVisit, PlayHmExecutors executors) {
        this.extractor = extractor; this.settingsRepo = settingsRepo; this.executors = executors;
        String rawUrl = sh.get(WebDetailActivity.EXTRA_URL) != null ? sh.get(WebDetailActivity.EXTRA_URL) : "";
        String rawTitle = sh.get(WebDetailActivity.EXTRA_TITLE) != null ? sh.get(WebDetailActivity.EXTRA_TITLE) : "";
        this.parsedUri = UrlPolicy.parseExternalUrl(rawUrl);
        ReaderFontRatio ratio = settingsRepo.getUserSettings().getValue().readerFontRatio;
        _uiState = new MutableStateHolder<>(new WebDetailUiState(
            parsedUri != null ? parsedUri.toASCIIString() : "", rawTitle, UrlPolicy.linkHostname(rawUrl),
            parsedUri == null ? DetailDisplayMode.INVALID_URL : DetailDisplayMode.LOADING, false, Collections.emptyList(), ratio));
        uiState = _uiState;
        settingsSub = settingsRepo.getUserSettings().observe(s ->
            _uiState.update(cur -> new WebDetailUiState(cur.url, cur.initialTitle, cur.hostname, cur.displayMode, cur.readerAvailable, cur.nodes, s.readerFontRatio)));
        if (parsedUri != null) {
            String norm = parsedUri.toASCIIString();
            scope.submit(executors.io, () -> recordVisit.invoke(norm, rawTitle));
            extractArticle(false);
        }
    }

    public void extractArticle(boolean force) {
        if (parsedUri == null) return;
        String url = parsedUri.toASCIIString();
        _uiState.update(s -> new WebDetailUiState(s.url, s.initialTitle, s.hostname, DetailDisplayMode.LOADING, s.readerAvailable, s.nodes, s.fontRatio));
        scope.submit(executors.io, () -> {
            ReaderExtractResult r = extractor.extractArticle(url, force);
            if (r instanceof ReaderExtractResult.Success ok) {
                _uiState.update(s -> new WebDetailUiState(s.url, s.initialTitle, s.hostname, DetailDisplayMode.READER, true, ok.nodes, s.fontRatio));
            } else {
                _uiState.update(s -> new WebDetailUiState(s.url, s.initialTitle, s.hostname, DetailDisplayMode.WEBVIEW, false, s.nodes, s.fontRatio));
            }
        });
    }

    public void toggleReaderAndWebView() {
        _uiState.update(s -> {
            DetailDisplayMode m = s.displayMode == DetailDisplayMode.READER ? DetailDisplayMode.WEBVIEW
                : (s.displayMode == DetailDisplayMode.WEBVIEW && s.readerAvailable ? DetailDisplayMode.READER : s.displayMode);
            return new WebDetailUiState(s.url, s.initialTitle, s.hostname, m, s.readerAvailable, s.nodes, s.fontRatio);
        });
    }

    public void setFontRatio(@NonNull ReaderFontRatio ratio) { scope.submit(executors.io, () -> settingsRepo.setReaderFontRatio(ratio)); }
    @Override protected void onCleared() { settingsSub.close(); scope.cancelAll(); super.onCleared(); }
}
