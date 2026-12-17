package com.playhm.android.core.common.error;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public enum WanErrorKind {
    NETWORK("network"),
    TIMEOUT("timeout"),
    SERVER("server"),
    CLIENT("client"),
    BUSINESS("business"),
    PARSE("parse");

    @NonNull public final String wireName;

    WanErrorKind(@NonNull String wireName) {
        this.wireName = wireName;
    }

    @NonNull
    public static WanErrorKind fromWireName(@Nullable String value) {
        if (value == null) return NETWORK;
        for (WanErrorKind kind : values()) {
            if (kind.wireName.equals(value)) return kind;
        }
        return NETWORK;
    }
}
