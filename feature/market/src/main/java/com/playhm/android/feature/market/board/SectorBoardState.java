package com.playhm.android.feature.market.board;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.market.*;
import java.util.List;

public final class SectorBoardState {
    @NonNull public final SectorKind kind;
    @NonNull public final List<SectorRow> rows;
    public final boolean isLoading;
    @Nullable public final Throwable error;
    public SectorBoardState(@NonNull SectorKind kind, @NonNull List<SectorRow> rows, boolean il, @Nullable Throwable err) {
        this.kind=kind; this.rows=rows; isLoading=il; error=err;
    }
    public static SectorBoardState initial() { return new SectorBoardState(SectorKind.INDUSTRY, List.of(), false, null); }
}
