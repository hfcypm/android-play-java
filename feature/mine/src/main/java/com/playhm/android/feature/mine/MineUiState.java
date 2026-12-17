package com.playhm.android.feature.mine;

import androidx.annotation.NonNull;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.model.*;
import java.util.List;

public final class MineUiState {
    @NonNull public final AuthSessionState session;
    @NonNull public final UserSettings settings;
    @NonNull public final List<HistoryEntry> history;
    @NonNull public final List<TrendBarPoint> readTrend;
    public final int readTodayCount, readWeekCount;
    @NonNull public final MineInternalState internal;

    public MineUiState(@NonNull AuthSessionState session, @NonNull UserSettings settings, @NonNull List<HistoryEntry> history,
                       @NonNull List<TrendBarPoint> readTrend, int readTodayCount, int readWeekCount, @NonNull MineInternalState internal) {
        this.session = session; this.settings = settings; this.history = history; this.readTrend = readTrend;
        this.readTodayCount = readTodayCount; this.readWeekCount = readWeekCount; this.internal = internal;
    }
}
