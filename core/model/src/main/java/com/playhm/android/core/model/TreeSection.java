package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class TreeSection {
    public final long id;
    @NonNull public final String name;

    public TreeSection(
        long id,
        @NonNull String name
    ) {
        this.id = id;
        this.name = name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TreeSection that)) return false;
        return id == that.id && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name);
    }

    @NonNull
    @Override
    public String toString() {
        return "TreeSection(" + "id=" + id + ", " + "name=" + name + ")";
    }
}
