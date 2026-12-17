package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;

public enum Exchange {
    SH(1), SZ(0), BJ(0), CSI(2);
    public final int secIdMarket;
    Exchange(int secIdMarket) { this.secIdMarket = secIdMarket; }
    @NonNull public static Exchange of(@NonNull String code) {
        if (code.startsWith("6") || (code.length() == 6 && code.startsWith("90"))) return SH;
        if (code.startsWith("8") || code.startsWith("92") || code.startsWith("4")) return BJ;
        return SZ;
    }
    @NonNull public static String marketPrefixOf(@NonNull String code) {
        return switch (of(code)) {
            case SH -> "1";
            case SZ, BJ -> "0";
            case CSI -> "2";
        };
    }
}
