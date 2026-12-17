package com.playhm.android.core.network.policy;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class UpstreamPathPolicy {
    @NonNull public final String segment;
    public final boolean allowed;
    public final boolean session;

    public UpstreamPathPolicy(@NonNull String segment, boolean allowed, boolean session) {
        this.segment = segment;
        this.allowed = allowed;
        this.session = session;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UpstreamPathPolicy that)) return false;
        return allowed == that.allowed && session == that.session && Objects.equals(segment, that.segment);
    }

    @Override public int hashCode() { return Objects.hash(segment, allowed, session); }
}
