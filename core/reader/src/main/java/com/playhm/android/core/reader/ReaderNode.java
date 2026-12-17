package com.playhm.android.core.reader;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ReaderNode {
    @NonNull public final String tag;
    @Nullable public final String text;
    @Nullable public final Map<String, String> attrs;
    @Nullable public final List<ReaderNode> children;

    public ReaderNode(@NonNull String tag, @Nullable String text,
                      @Nullable Map<String, String> attrs, @Nullable List<ReaderNode> children) {
        this.tag = tag;
        this.text = text;
        this.attrs = attrs;
        this.children = children;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReaderNode that)) return false;
        return Objects.equals(tag, that.tag) && Objects.equals(text, that.text)
            && Objects.equals(attrs, that.attrs) && Objects.equals(children, that.children);
    }

    @Override public int hashCode() { return Objects.hash(tag, text, attrs, children); }

    @NonNull
    @Override
    public String toString() {
        return "ReaderNode(tag=" + tag + ", text=" + text + ", attrs=" + attrs + ", children=" + children + ")";
    }
}
