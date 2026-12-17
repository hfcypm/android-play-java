package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.List;

public enum MainTab {
    HOME(0, "home", "/"), PROJECT(1, "project", "/project"),
    OFFICIAL(2, "official", "/official"), SYSTEM(3, "system", "/system"),
    MINE(4, "mine", "/mine");
    public static final List<MainTab> TABS_CONFIG = List.of(values());
    public final int index;
    @NonNull public final String pageKey;
    @NonNull public final String route;
    MainTab(int index, @NonNull String pageKey, @NonNull String route) {
        this.index = index; this.pageKey = pageKey; this.route = route;
    }
}
