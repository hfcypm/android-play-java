package com.playhm.android.core.ui.adapter;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class PillTabOption {
    public final long id;
    @NonNull public final String label;
    public PillTabOption(long id, @NonNull String label) { this.id = id; this.label = label; }
    @Override public boolean equals(Object o) { return this == o || (o instanceof PillTabOption t && id == t.id && Objects.equals(label, t.label)); }
    @Override public int hashCode() { return Objects.hash(id, label); }
}
