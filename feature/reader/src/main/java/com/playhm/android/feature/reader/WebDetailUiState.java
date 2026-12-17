package com.playhm.android.feature.reader;

import androidx.annotation.NonNull;
import com.playhm.android.core.model.ReaderFontRatio;
import com.playhm.android.core.reader.ReaderNode;
import java.util.List;

public final class WebDetailUiState {
    @NonNull public final String url, initialTitle, hostname;
    @NonNull public final DetailDisplayMode displayMode;
    public final boolean readerAvailable;
    @NonNull public final List<ReaderNode> nodes;
    @NonNull public final ReaderFontRatio fontRatio;
    public WebDetailUiState(@NonNull String url, @NonNull String initialTitle, @NonNull String hostname,
                            @NonNull DetailDisplayMode displayMode, boolean readerAvailable,
                            @NonNull List<ReaderNode> nodes, @NonNull ReaderFontRatio fontRatio) {
        this.url = url; this.initialTitle = initialTitle; this.hostname = hostname; this.displayMode = displayMode;
        this.readerAvailable = readerAvailable; this.nodes = nodes; this.fontRatio = fontRatio;
    }
}
