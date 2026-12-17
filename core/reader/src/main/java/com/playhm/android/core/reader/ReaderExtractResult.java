package com.playhm.android.core.reader;

import androidx.annotation.NonNull;
import java.util.List;

public interface ReaderExtractResult {
    final class Success implements ReaderExtractResult {
        @NonNull public final List<ReaderNode> nodes;
        public Success(@NonNull List<ReaderNode> nodes) { this.nodes = nodes; }
    }
    final class Fallback implements ReaderExtractResult {
        @NonNull public final String reason;
        public Fallback(@NonNull String reason) { this.reason = reason; }
    }
}
