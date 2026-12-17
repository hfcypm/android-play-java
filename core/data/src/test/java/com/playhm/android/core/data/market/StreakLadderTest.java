package com.playhm.android.core.data.market;

import static org.junit.Assert.*;
import com.playhm.android.core.model.market.LimitUpItem;
import com.playhm.android.core.model.market.StreakLadder;
import java.util.*;
import org.junit.Test;

public class StreakLadderTest {
    private static LimitUpItem item(String name, int streak) {
        return new LimitUpItem("600000", name, 10.0, 10.0, streak, null, null, 0);
    }

    @Test public void firstBoardsNotCounted() {
        StreakLadder l = StreakLadder.of(List.of(item("首板A", 1), item("首板B", 1)));
        assertTrue(l.isEmpty());
        assertEquals(0, l.getMaxBoards());
        assertNull(l.getMaxBoardsName());
    }

    @Test public void maxBoardsAndTiersSortedDescending() {
        StreakLadder l = StreakLadder.of(List.of(item("首板", 1), item("二板", 2), item("中船科技", 5), item("四板", 4)));
        assertEquals(5, l.getMaxBoards());
        assertEquals("中船科技", l.getMaxBoardsName());
        assertEquals(3, l.getStreakingCount());
        assertEquals(List.of(5, 4, 2), l.tiers.stream().map(t -> t.boards).toList());
    }
}
