package com.playhm.android.core.common.clock;

import androidx.annotation.NonNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class PlayHmTime {
    public static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");

    private static final DateTimeFormatter DAY_FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US).withZone(SHANGHAI_ZONE);

    private static final DateTimeFormatter MONTH_DAY_TIME_FORMATTER =
        DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.US).withZone(SHANGHAI_ZONE);

    private static final DateTimeFormatter LABEL_FORMATTER =
        DateTimeFormatter.ofPattern("MM-dd", Locale.US);

    private PlayHmTime() {
    }

    public static final class DaySlot {
        @NonNull public final String key;
        @NonNull public final String label;

        public DaySlot(@NonNull String key, @NonNull String label) {
            this.key = key;
            this.label = label;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof DaySlot that)) return false;
            return Objects.equals(key, that.key) && Objects.equals(label, that.label);
        }

        @Override
        public int hashCode() {
            return Objects.hash(key, label);
        }

        @NonNull
        @Override
        public String toString() {
            return "DaySlot(key=" + key + ", label=" + label + ")";
        }
    }

    @NonNull
    public static String formatDayKey(long epochMillis) {
        return DAY_FORMATTER.format(Instant.ofEpochMilli(epochMillis));
    }

    @NonNull
    public static String formatMonthDayTime(long epochMillis) {
        return MONTH_DAY_TIME_FORMATTER.format(Instant.ofEpochMilli(epochMillis));
    }

    @NonNull
    public static List<DaySlot> daySlots(long anchorMs, int days) {
        if (days < 1) return Collections.emptyList();
        long safeAnchor = anchorMs > 0L ? anchorMs : System.currentTimeMillis();
        LocalDate anchorDate = Instant.ofEpochMilli(safeAnchor).atZone(SHANGHAI_ZONE).toLocalDate();
        List<DaySlot> result = new ArrayList<>(days);
        for (int offset = days - 1; offset >= 0; offset--) {
            LocalDate date = anchorDate.minusDays(offset);
            result.add(new DaySlot(date.toString(), date.format(LABEL_FORMATTER)));
        }
        return result;
    }
}
