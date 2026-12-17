package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class User {
    public final long id;
    @NonNull public final String username;
    @NonNull public final String nickname;
    @NonNull public final String email;
    @NonNull public final String icon;
    public final int coinCount;
    public final int level;
    public final int rank;

    public User(
        long id,
        @NonNull String username,
        @NonNull String nickname,
        @NonNull String email,
        @NonNull String icon,
        int coinCount,
        int level,
        int rank
    ) {
        this.id = id;
        this.username = username;
        this.nickname = nickname;
        this.email = email;
        this.icon = icon;
        this.coinCount = coinCount;
        this.level = level;
        this.rank = rank;
    }

    @NonNull public String getDisplayName() {
        String trimmed = nickname.trim();
        return trimmed.isEmpty() ? username : trimmed;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User that)) return false;
        return id == that.id && Objects.equals(username, that.username) && Objects.equals(nickname, that.nickname) && Objects.equals(email, that.email) && Objects.equals(icon, that.icon) && coinCount == that.coinCount && level == that.level && rank == that.rank;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, username, nickname, email, icon, coinCount, level, rank);
    }

    @NonNull
    @Override
    public String toString() {
        return "User(" + "id=" + id + ", " + "username=" + username + ", " + "nickname=" + nickname + ", " + "email=" + email + ", " + "icon=" + icon + ", " + "coinCount=" + coinCount + ", " + "level=" + level + ", " + "rank=" + rank + ")";
    }
}
