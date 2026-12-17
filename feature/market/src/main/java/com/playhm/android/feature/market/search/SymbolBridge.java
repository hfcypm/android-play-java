package com.playhm.android.feature.market.search;

import androidx.annotation.NonNull;
import com.playhm.android.core.model.*;
import java.util.Locale;

public final class SymbolBridge {
    private SymbolBridge() { }
    @NonNull public static String symbolToSecId(@NonNull String symbol) {
        String c = symbol.trim().toLowerCase(Locale.ROOT);
        int i = 0; while (i < c.length() && !Character.isDigit(c.charAt(i))) i++;
        String code = c.substring(i);
        if (code.isEmpty()) return c;
        return (c.startsWith("sh") ? "1." : "0.") + code;
    }
    @NonNull public static String secIdToSymbol(@NonNull String secId) {
        String t = secId.trim(); int dot = t.indexOf('.');
        String m = dot >= 0 ? t.substring(0, dot) : "", code = dot >= 0 ? t.substring(dot + 1) : t;
        if ("1".equals(m)) return "sh" + code;
        if ("0".equals(m) && (code.startsWith("8") || code.startsWith("4") || code.startsWith("92"))) return "bj" + code;
        if ("0".equals(m)) return "sz" + code;
        if (t.startsWith("sh") || t.startsWith("sz") || t.startsWith("bj")) return t;
        return "sh" + code;
    }
    @NonNull public static StockMarketBoard boardOf(@NonNull String secId) {
        String code = secId.contains(".") ? secId.substring(secId.indexOf('.') + 1) : secId;
        if (secId.startsWith("90.") || code.startsWith("BK") || code.startsWith("39")) return StockMarketBoard.INDEX;
        if (code.startsWith("688") || code.startsWith("689")) return StockMarketBoard.SH_STAR;
        if (code.startsWith("300") || code.startsWith("301")) return StockMarketBoard.SZ_CHINEXT;
        if (code.startsWith("8") || code.startsWith("4") || code.startsWith("92")) return StockMarketBoard.BJ;
        if (code.startsWith("6")) return StockMarketBoard.SH_MAIN;
        return StockMarketBoard.SZ_MAIN;
    }
}
