package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

public final class TradingCalendar {
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    public static final LocalTime MARKET_OPEN = LocalTime.of(9, 30);
    public static final LocalTime MORNING_CLOSE = LocalTime.of(11, 30);
    public static final LocalTime AFTERNOON_OPEN = LocalTime.of(13, 0);
    public static final LocalTime MARKET_CLOSE = LocalTime.of(15, 0);
    public static final LocalTime AUCTION_OPEN = LocalTime.of(9, 15);
    private TradingCalendar() { }

    public static long nowMillis() { return System.currentTimeMillis(); }
    @NonNull public static LocalDateTime toLocal(long millis) { return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZONE); }
    public static boolean isWeekend(@NonNull LocalDate date) { int v = date.getDayOfWeek().getValue(); return v == 6 || v == 7; }
    public static boolean isTradingDay() { return isTradingDay(nowMillis()); }
    public static boolean isTradingDay(long millis) { return !isWeekend(toLocal(millis).toLocalDate()); }
    public static boolean isContinuousTrading() { return isContinuousTrading(nowMillis()); }
    public static boolean isContinuousTrading(long millis) {
        LocalDateTime dt = toLocal(millis);
        if (isWeekend(dt.toLocalDate())) return false;
        LocalTime t = dt.toLocalTime();
        return (!t.isBefore(MARKET_OPEN) && t.isBefore(MORNING_CLOSE))
            || (!t.isBefore(AFTERNOON_OPEN) && t.isBefore(MARKET_CLOSE));
    }
    public static boolean isInSession() { return isInSession(nowMillis()); }
    public static boolean isInSession(long millis) {
        LocalDateTime dt = toLocal(millis);
        if (isWeekend(dt.toLocalDate())) return false;
        LocalTime t = dt.toLocalTime();
        return !t.isBefore(AUCTION_OPEN) && t.isBefore(MARKET_CLOSE);
    }
    public static boolean isAfterClose() { return isAfterClose(nowMillis()); }
    public static boolean isAfterClose(long millis) {
        LocalDateTime dt = toLocal(millis);
        return isWeekend(dt.toLocalDate()) || !dt.toLocalTime().isBefore(MARKET_CLOSE);
    }
    public static long nextOpenMillis() { return nextOpenMillis(nowMillis()); }
    public static long nextOpenMillis(long millis) {
        LocalDate date = toLocal(millis).toLocalDate();
        do { date = date.plusDays(1); } while (isWeekend(date));
        return LocalDateTime.of(date, MARKET_OPEN).atZone(ZONE).toInstant().toEpochMilli();
    }
    @NonNull public static String todayDateString() { return todayDateString(nowMillis()); }
    @NonNull public static String todayDateString(long millis) { return toLocal(millis).toLocalDate().toString(); }
}
