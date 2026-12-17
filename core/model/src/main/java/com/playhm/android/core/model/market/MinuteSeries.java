package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;
import java.util.Objects;

public final class MinuteSeries {
    @NonNull public final String secId;
    @NonNull public final String name;
    @Nullable public final Double prevClose;
    @NonNull public final List<MinutePoint> points;
    public final int days;

    public MinuteSeries(
        @NonNull String secId,
        @NonNull String name,
        @Nullable Double prevClose,
        @NonNull List<MinutePoint> points,
        int days
    ) {
        this.secId = secId;
        this.name = name;
        this.prevClose = prevClose;
        this.points = points;
        this.days = days;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MinuteSeries that)) return false;
        return Objects.equals(secId, that.secId) && Objects.equals(name, that.name) && Objects.equals(prevClose, that.prevClose) && Objects.equals(points, that.points) && days == that.days;
    }

    @Override
    public int hashCode() {
        return Objects.hash(secId, name, prevClose, points, days);
    }

    @NonNull
    @Override
    public String toString() {
        return "MinuteSeries(" + "secId=" + secId + ", " + "name=" + name + ", " + "prevClose=" + prevClose + ", " + "points=" + points + ", " + "days=" + days + ")";
    }
}
