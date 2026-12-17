package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.List;
import java.util.Objects;

public final class StockFlashItem {
    @NonNull public final String id;
    @NonNull public final String title;
    @NonNull public final String content;
    @NonNull public final String publishTime;
    @NonNull public final String source;
    @NonNull public final List<String> tags;
    @NonNull public final String docUrl;
    public final boolean important;

    public StockFlashItem(
        @NonNull String id,
        @NonNull String title,
        @NonNull String content,
        @NonNull String publishTime,
        @NonNull String source,
        @NonNull List<String> tags,
        @NonNull String docUrl,
        boolean important
    ) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.publishTime = publishTime;
        this.source = source;
        this.tags = tags;
        this.docUrl = docUrl;
        this.important = important;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockFlashItem that)) return false;
        return Objects.equals(id, that.id) && Objects.equals(title, that.title) && Objects.equals(content, that.content) && Objects.equals(publishTime, that.publishTime) && Objects.equals(source, that.source) && Objects.equals(tags, that.tags) && Objects.equals(docUrl, that.docUrl) && important == that.important;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, content, publishTime, source, tags, docUrl, important);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockFlashItem(" + "id=" + id + ", " + "title=" + title + ", " + "content=" + content + ", " + "publishTime=" + publishTime + ", " + "source=" + source + ", " + "tags=" + tags + ", " + "docUrl=" + docUrl + ", " + "important=" + important + ")";
    }
}
