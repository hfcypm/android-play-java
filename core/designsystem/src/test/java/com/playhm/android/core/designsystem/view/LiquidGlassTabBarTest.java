package com.playhm.android.core.designsystem.view;

import static com.google.common.truth.Truth.assertThat;
import static org.robolectric.Shadows.shadowOf;
import android.content.Context;
import android.graphics.*;
import android.os.Looper;
import android.os.SystemClock;
import android.view.*;
import android.widget.FrameLayout;
import com.playhm.android.core.designsystem.R;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

@RunWith(RobolectricTestRunner.class)
public class LiquidGlassTabBarTest {
    @Test
    public void liquidGlassTabBarSupportsKeysScrubRefractionAndCollapse() {
        Context ctx = RuntimeEnvironment.getApplication(); ctx.setTheme(R.style.Theme_PlayHM);
        LiquidGlassBackdropHost host = new LiquidGlassBackdropHost(ctx);
        View bg = new View(ctx); bg.setBackgroundColor(Color.parseColor("#FF4A7DFF"));
        LiquidGlassTabBar<String> bar = new LiquidGlassTabBar<>(ctx);
        bar.setItems(List.of(
            new LiquidGlassTabBar.Item<>("discover", R.drawable.ic_tab_article, "发现"),
            new LiquidGlassTabBar.Item<>("moments", R.drawable.ic_tab_project, "动态"),
            new LiquidGlassTabBar.Item<>("profile", R.drawable.ic_tab_mine, "我的")
        ), "discover");
        String[] last = {null}; bar.setOnItemSelectedListener(it -> last[0] = it.key);
        host.addView(bg, new FrameLayout.LayoutParams(360, 640));
        host.addView(bar, new FrameLayout.LayoutParams(320, 60));
        host.bindTabBar(bar);
        host.measure(View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.EXACTLY));
        host.layout(0, 0, 360, 640);
        assertThat(bar.getItems()).hasSize(3); assertThat(bar.getSelectedKey()).isEqualTo("discover");
        bar.selectKey("moments", false, true);
        assertThat(last[0]).isEqualTo("moments"); assertThat(bar.getDropletBoundsSnapshot().width()).isGreaterThan(80f);
        long now = SystemClock.uptimeMillis();
        MotionEvent d = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 40f, 30f, 0);
        MotionEvent m = MotionEvent.obtain(now, now + 16, MotionEvent.ACTION_MOVE, 290f, 30f, 0);
        MotionEvent u = MotionEvent.obtain(now, now + 32, MotionEvent.ACTION_UP, 290f, 30f, 0);
        bar.dispatchTouchEvent(d); bar.dispatchTouchEvent(m); bar.dispatchTouchEvent(u);
        d.recycle(); m.recycle(); u.recycle();
        shadowOf(Looper.getMainLooper()).idle();
        assertThat(bar.getSelectedKey()).isEqualTo("profile");
        Boolean[] col = {null}; bar.setOnCollapseChangedListener(v -> col[0] = v);
        bar.setCollapsed(true, false); assertThat(bar.isCollapsed()).isTrue(); assertThat(col[0]).isTrue();
        Bitmap bmp = Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888); host.draw(new Canvas(bmp)); bmp.recycle();
        bar.setCollapsed(false, false); bar.setAutoCollapseOnScroll(false);
        assertThat(bar.isCollapsed()).isFalse();
    }
}
