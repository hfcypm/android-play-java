package com.playhm.android.core.designsystem.view;

import android.content.Context;
import android.util.AttributeSet;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.model.MainTab;
import java.util.List;
import java.util.function.Consumer;

public class SpringBottomNavBar extends LiquidGlassTabBar<MainTab> {
    @Nullable private Consumer<MainTab> onTabSelectedListener;
    public SpringBottomNavBar(@NonNull Context c) { this(c, null); }
    public SpringBottomNavBar(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public SpringBottomNavBar(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        setItems(List.of(
            new Item<>(MainTab.HOME, R.drawable.ic_tab_article, null, R.string.tab_home),
            new Item<>(MainTab.PROJECT, R.drawable.ic_tab_project, null, R.string.tab_project),
            new Item<>(MainTab.OFFICIAL, R.drawable.ic_tab_account, null, R.string.tab_official),
            new Item<>(MainTab.SYSTEM, R.drawable.ic_tab_system, null, R.string.tab_system),
            new Item<>(MainTab.MINE, R.drawable.ic_tab_mine, null, R.string.tab_mine)
        ), MainTab.HOME);
        setOnItemSelectedListener(item -> { if (onTabSelectedListener != null) onTabSelectedListener.accept(item.key); });
    }
    public void setOnTabSelectedListener(@Nullable Consumer<MainTab> l) { onTabSelectedListener = l; }
    public void selectTab(@NonNull MainTab tab) { selectKey(tab, true, false); }
    public void selectTab(@NonNull MainTab tab, boolean animate, boolean dispatch) { selectKey(tab, animate, dispatch); }
}
