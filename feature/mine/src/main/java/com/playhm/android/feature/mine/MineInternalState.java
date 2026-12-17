package com.playhm.android.feature.mine;

import androidx.annotation.NonNull;
import com.playhm.android.core.model.*;
import java.util.*;

public final class MineInternalState {
    @NonNull public final MineContentTab activeTab;
    @NonNull public final Set<MineContentTab> expandedTabs;
    @NonNull public final List<CollectArticle> collectItems;
    public final boolean collectHasMore;
    public final int collectCurrentPage;
    @NonNull public final String collectSearchQuery;
    @NonNull public final List<Article> shareItems;
    public final boolean shareHasMore;
    public final int shareCurrentPage;
    public final boolean showShareForm;
    @NonNull public final List<CoinRecord> coinRecords;
    public final boolean coinRecordsHasMore;
    public final int coinRecordsCurrentPage;
    public final boolean coinRecordsExpanded;
    @NonNull public final List<CoinRankEntry> coinRanks;
    public final boolean coinRanksHasMore;
    public final int coinRanksCurrentPage;
    public final boolean coinRanksExpanded;
    @NonNull public final CoinPanelMode coinPanelMode;
    public final boolean coinHiddenBy401;

    public MineInternalState(@NonNull MineContentTab activeTab, @NonNull Set<MineContentTab> expandedTabs,
                             @NonNull List<CollectArticle> collectItems, boolean collectHasMore, int collectCurrentPage, @NonNull String collectSearchQuery,
                             @NonNull List<Article> shareItems, boolean shareHasMore, int shareCurrentPage, boolean showShareForm,
                             @NonNull List<CoinRecord> coinRecords, boolean coinRecordsHasMore, int coinRecordsCurrentPage, boolean coinRecordsExpanded,
                             @NonNull List<CoinRankEntry> coinRanks, boolean coinRanksHasMore, int coinRanksCurrentPage, boolean coinRanksExpanded,
                             @NonNull CoinPanelMode coinPanelMode, boolean coinHiddenBy401) {
        this.activeTab = activeTab; this.expandedTabs = expandedTabs;
        this.collectItems = collectItems; this.collectHasMore = collectHasMore; this.collectCurrentPage = collectCurrentPage; this.collectSearchQuery = collectSearchQuery;
        this.shareItems = shareItems; this.shareHasMore = shareHasMore; this.shareCurrentPage = shareCurrentPage; this.showShareForm = showShareForm;
        this.coinRecords = coinRecords; this.coinRecordsHasMore = coinRecordsHasMore; this.coinRecordsCurrentPage = coinRecordsCurrentPage; this.coinRecordsExpanded = coinRecordsExpanded;
        this.coinRanks = coinRanks; this.coinRanksHasMore = coinRanksHasMore; this.coinRanksCurrentPage = coinRanksCurrentPage; this.coinRanksExpanded = coinRanksExpanded;
        this.coinPanelMode = coinPanelMode; this.coinHiddenBy401 = coinHiddenBy401;
    }

    public static MineInternalState initial(@NonNull MineContentTab tab) {
        return new MineInternalState(tab, Collections.emptySet(), Collections.emptyList(), false, 0, "",
            Collections.emptyList(), false, 1, false, Collections.emptyList(), false, 1, false,
            Collections.emptyList(), false, 1, false, CoinPanelMode.NONE, false);
    }
    public static MineInternalState initial() { return initial(MineContentTab.COLLECT); }

    public Builder toBuilder() { return new Builder(this); }
    public static final class Builder {
        public MineContentTab activeTab; public Set<MineContentTab> expandedTabs;
        public List<CollectArticle> collectItems; public boolean collectHasMore; public int collectCurrentPage; public String collectSearchQuery;
        public List<Article> shareItems; public boolean shareHasMore; public int shareCurrentPage; public boolean showShareForm;
        public List<CoinRecord> coinRecords; public boolean coinRecordsHasMore; public int coinRecordsCurrentPage; public boolean coinRecordsExpanded;
        public List<CoinRankEntry> coinRanks; public boolean coinRanksHasMore; public int coinRanksCurrentPage; public boolean coinRanksExpanded;
        public CoinPanelMode coinPanelMode; public boolean coinHiddenBy401;
        Builder(MineInternalState s) {
            activeTab=s.activeTab; expandedTabs=s.expandedTabs; collectItems=s.collectItems; collectHasMore=s.collectHasMore;
            collectCurrentPage=s.collectCurrentPage; collectSearchQuery=s.collectSearchQuery; shareItems=s.shareItems; shareHasMore=s.shareHasMore;
            shareCurrentPage=s.shareCurrentPage; showShareForm=s.showShareForm; coinRecords=s.coinRecords; coinRecordsHasMore=s.coinRecordsHasMore;
            coinRecordsCurrentPage=s.coinRecordsCurrentPage; coinRecordsExpanded=s.coinRecordsExpanded; coinRanks=s.coinRanks; coinRanksHasMore=s.coinRanksHasMore;
            coinRanksCurrentPage=s.coinRanksCurrentPage; coinRanksExpanded=s.coinRanksExpanded; coinPanelMode=s.coinPanelMode; coinHiddenBy401=s.coinHiddenBy401;
        }
        public MineInternalState build() {
            return new MineInternalState(activeTab, expandedTabs, collectItems, collectHasMore, collectCurrentPage, collectSearchQuery,
                shareItems, shareHasMore, shareCurrentPage, showShareForm, coinRecords, coinRecordsHasMore, coinRecordsCurrentPage, coinRecordsExpanded,
                coinRanks, coinRanksHasMore, coinRanksCurrentPage, coinRanksExpanded, coinPanelMode, coinHiddenBy401);
        }
    }
}
