package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class CoinRankEntry {
    public final long userId;
    @NonNull public final String username;
    @NonNull public final String nickname;
    public final int rank;
    public final int coinCount;
    public final int level;

    public CoinRankEntry(
        long userId,
        @NonNull String username,
        @NonNull String nickname,
        int rank,
        int coinCount,
        int level
    ) {
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
        this.rank = rank;
        this.coinCount = coinCount;
        this.level = level;
    }

    @NonNull public String getDisplayName() {
        String trimmed = nickname.trim();
        return trimmed.isEmpty() ? username : trimmed;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CoinRankEntry that)) return false;
        return userId == that.userId && Objects.equals(username, that.username) && Objects.equals(nickname, that.nickname) && rank == that.rank && coinCount == that.coinCount && level == that.level;
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, username, nickname, rank, coinCount, level);
    }

    @NonNull
    @Override
    public String toString() {
        return "CoinRankEntry(" + "userId=" + userId + ", " + "username=" + username + ", " + "nickname=" + nickname + ", " + "rank=" + rank + ", " + "coinCount=" + coinCount + ", " + "level=" + level + ")";
    }
}
