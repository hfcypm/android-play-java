package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Collections;
import java.util.List;

public enum MarketModule {
    CSI_ALL("csiall", "沪深京", "沪 / 深 / 京 三页签 · 涨跌分布 · 涨停池 · 资金流", "大盘",
        List.of("1.000001", "0.399001", "0.399006", "1.000688", "0.899050"), "1.000001", null, 10),
    BOARD("board", "板块", "行业 / 概念 / 地域 · 热力图 · 资金流排行", "热力",
        List.of("1.000001", "0.399006"), "1.000001", null, 10),
    CHINEXT("chinext", "创业板", "300 / 301 开头 · 20cm · 创业板指 / 50 / 综", "20cm",
        List.of("0.399006", "0.399673", "0.399102"), "0.399006", "m:0 t:80", 20),
    STAR("star", "科创板", "688 开头 · 20cm · 科创50 / 100 / 综指", "20cm",
        List.of("1.000688", "1.000698", "1.000680"), "1.000688", "m:1 t:23", 20),
    BSE("bse", "北交所", "8xx / 920 开头 · 30cm · 北证50", "30cm",
        List.of("0.899050"), "0.899050", "m:0 t:81 s:2048", 30);

    @NonNull public final String key;
    @NonNull public final String titleZh;
    @NonNull public final String descZh;
    @NonNull public final String badge;
    @NonNull public final List<String> indexSecIds;
    @NonNull public final String primaryIndexSecId;
    @Nullable public final String listFs;
    public final int limitPct;

    MarketModule(@NonNull String key, @NonNull String titleZh, @NonNull String descZh,
                 @NonNull String badge, @NonNull List<String> indexSecIds,
                 @NonNull String primaryIndexSecId, @Nullable String listFs, int limitPct) {
        this.key = key; this.titleZh = titleZh; this.descZh = descZh; this.badge = badge;
        this.indexSecIds = indexSecIds; this.primaryIndexSecId = primaryIndexSecId;
        this.listFs = listFs; this.limitPct = limitPct;
    }

    @NonNull public List<BoardSegment> segments() {
        return this == CSI_ALL ? List.of(BoardSegment.values()) : Collections.emptyList();
    }

    @NonNull public static MarketModule fromKey(@Nullable String key) {
        if (key == null) return CSI_ALL;
        for (MarketModule m : values()) if (m.key.equals(key)) return m;
        return CSI_ALL;
    }
}
