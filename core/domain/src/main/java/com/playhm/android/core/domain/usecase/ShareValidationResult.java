package com.playhm.android.core.domain.usecase;

import androidx.annotation.NonNull;

public interface ShareValidationResult {
    final class Valid implements ShareValidationResult {
        @NonNull public final String title;
        @NonNull public final String normalizedLink;
        public Valid(@NonNull String title, @NonNull String normalizedLink) {
            this.title = title;
            this.normalizedLink = normalizedLink;
        }
    }

    final class Invalid implements ShareValidationResult {
        public final boolean titleMissing;
        public final boolean linkInvalid;
        public Invalid(boolean titleMissing, boolean linkInvalid) {
            this.titleMissing = titleMissing;
            this.linkInvalid = linkInvalid;
        }
    }
}
