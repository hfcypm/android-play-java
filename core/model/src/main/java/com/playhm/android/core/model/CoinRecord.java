package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class CoinRecord {
    public final long id;
    public final int coinCount;
    public final long date;
    @NonNull public final String desc;
    @NonNull public final String reason;

    public CoinRecord(
        long id,
        int coinCount,
        long date,
        @NonNull String desc,
        @NonNull String reason
    ) {
        this.id = id;
        this.coinCount = coinCount;
        this.date = date;
        this.desc = desc;
        this.reason = reason;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CoinRecord that)) return false;
        return id == that.id && coinCount == that.coinCount && date == that.date && Objects.equals(desc, that.desc) && Objects.equals(reason, that.reason);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, coinCount, date, desc, reason);
    }

    @NonNull
    @Override
    public String toString() {
        return "CoinRecord(" + "id=" + id + ", " + "coinCount=" + coinCount + ", " + "date=" + date + ", " + "desc=" + desc + ", " + "reason=" + reason + ")";
    }
}
