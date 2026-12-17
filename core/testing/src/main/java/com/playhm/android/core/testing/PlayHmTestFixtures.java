package com.playhm.android.core.testing;

import androidx.annotation.NonNull;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.model.market.*;
import java.util.*;

public final class PlayHmTestFixtures {
    private PlayHmTestFixtures() { }

    @NonNull public static Article sampleArticle() { return sampleArticle(100L, "Java Clean Architecture Deep Dive"); }
    @NonNull public static Article sampleArticle(long id) { return sampleArticle(id, "Java Clean Architecture Deep Dive"); }
    @NonNull public static Article sampleArticle(long id, @NonNull String title) {
        return new Article(id, title, "hongyang", "Android/Architecture", "2026-12-05", "",
            "https://www.wanandroid.com/blog/show/" + id, false);
    }

    @NonNull
    public static MarketBreadth aggregateBreadth(@NonNull List<QuoteRow> rows, int limitPct) {
        List<QuoteRow> priced = new ArrayList<>();
        for (QuoteRow r : rows) if (r.changePct != null) priced.add(r);
        int up = 0, down = 0, lu = 0, ld = 0;
        for (QuoteRow r : priced) {
            double p = r.changePct;
            if (p > 0) up++; else if (p < 0) down++;
            if (p >= limitPct - 0.5) lu++;
            if (p <= -limitPct + 0.5) ld++;
        }
        List<BreadthBucket> buckets = new ArrayList<>();
        for (int pct = -limitPct; pct <= limitPct; pct++) {
            int c = 0;
            for (QuoteRow r : priced) if ((int) Math.round(r.changePct) == pct) c++;
            buckets.add(new BreadthBucket(pct, c));
        }
        return new MarketBreadth(buckets, up, down, priced.size() - up - down, lu, ld, 0, 0, null, true, new StreakLadder());
    }
}
