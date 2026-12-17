package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.List;
import java.util.Objects;

public final class TreeChapter {
    public final long id;
    @NonNull public final String name;
    @NonNull public final List<TreeSection> sections;

    public TreeChapter(
        long id,
        @NonNull String name,
        @NonNull List<TreeSection> sections
    ) {
        this.id = id;
        this.name = name;
        this.sections = sections;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TreeChapter that)) return false;
        return id == that.id && Objects.equals(name, that.name) && Objects.equals(sections, that.sections);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, sections);
    }

    @NonNull
    @Override
    public String toString() {
        return "TreeChapter(" + "id=" + id + ", " + "name=" + name + ", " + "sections=" + sections + ")";
    }
}
