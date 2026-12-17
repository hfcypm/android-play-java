package com.playhm.android.core.ui.view;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.*;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.model.Banner;
import com.playhm.android.core.ui.databinding.ItemBannerSlideBinding;
import com.playhm.android.core.ui.databinding.ViewBannerCarouselBinding;
import com.playhm.android.core.ui.ext.UiExtensions;
import java.util.*;
import java.util.function.Consumer;

public class BannerCarouselView extends FrameLayout {
    private static final long AUTO_ADVANCE_MS = 3_000L;
    private final ViewBannerCarouselBinding binding;
    private List<Banner> banners = Collections.emptyList();
    @Nullable private Consumer<Banner> onBannerClick;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Rect visibleRect = new Rect();
    private final Runnable autoAdvance = new Runnable() {
        @Override public void run() {
            if (banners.size() > 1 && isAttachedToWindow() && isShown() && getGlobalVisibleRect(visibleRect) && visibleRect.height() >= getHeight() / 20) {
                binding.vpBanners.setCurrentItem((binding.vpBanners.getCurrentItem() + 1) % banners.size(), true);
            }
            handler.postDelayed(this, AUTO_ADVANCE_MS);
        }
    };
    private final RecyclerView.Adapter<SlideVH> adapter = new RecyclerView.Adapter<>() {
        @NonNull @Override public SlideVH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            return new SlideVH(ItemBannerSlideBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
        }
        @Override public int getItemCount() { return banners.size(); }
        @Override public void onBindViewHolder(@NonNull SlideVH h, int pos) { h.bind(banners.get(pos)); }
    };

    public BannerCarouselView(@NonNull Context c) { this(c, null); }
    public BannerCarouselView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public BannerCarouselView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        binding = ViewBannerCarouselBinding.inflate(LayoutInflater.from(c), this, true);
        binding.vpBanners.setAdapter(adapter);
        binding.vpBanners.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override public void onPageSelected(int pos) { updateIndicators(pos); }
            @Override public void onPageScrollStateChanged(int s) {
                if (s == ViewPager2.SCROLL_STATE_DRAGGING) handler.removeCallbacks(autoAdvance);
                else if (s == ViewPager2.SCROLL_STATE_IDLE) startAuto();
            }
        });
    }

    public void submitBanners(@NonNull List<Banner> items, @Nullable Consumer<Banner> onClick) {
        onBannerClick = onClick;
        if (banners.equals(items)) return;
        banners = new ArrayList<>(items);
        setVisibility(items.isEmpty() ? GONE : VISIBLE);
        adapter.notifyDataSetChanged();
        binding.layoutBannerIndicators.removeAllViews();
        binding.layoutBannerIndicators.setVisibility(items.size() > 1 ? VISIBLE : GONE);
        for (int i = 0; i < items.size() && items.size() > 1; i++) {
            final int idx = i;
            View dot = new View(getContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(UiExtensions.dp(this, 6), UiExtensions.dp(this, 6));
            lp.setMarginStart(UiExtensions.dp(this, 3)); lp.setMarginEnd(UiExtensions.dp(this, 3));
            dot.setLayoutParams(lp);
            dot.setOnClickListener(v -> binding.vpBanners.setCurrentItem(idx, true));
            binding.layoutBannerIndicators.addView(dot);
        }
        updateIndicators(Math.max(0, binding.vpBanners.getCurrentItem()));
        startAuto();
    }

    private void updateIndicators(int active) {
        int n = binding.layoutBannerIndicators.getChildCount(); if (n == 0) return;
        int acc = PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palAccent);
        int muted = PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palMuted);
        for (int i = 0; i < n; i++) {
            View ch = binding.layoutBannerIndicators.getChildAt(i);
            boolean on = i == active;
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) ch.getLayoutParams();
            lp.width = UiExtensions.dp(this, on ? 18 : 6); lp.height = UiExtensions.dp(this, 6);
            ch.setLayoutParams(lp);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.RECTANGLE); gd.setCornerRadius(UiExtensions.dp(this, 99)); gd.setColor(on ? acc : muted);
            ch.setBackground(gd);
        }
    }

    private void startAuto() {
        handler.removeCallbacks(autoAdvance);
        if (banners.size() > 1 && isAttachedToWindow()) handler.postDelayed(autoAdvance, AUTO_ADVANCE_MS);
    }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); startAuto(); }
    @Override protected void onDetachedFromWindow() { handler.removeCallbacks(autoAdvance); super.onDetachedFromWindow(); }

    final class SlideVH extends RecyclerView.ViewHolder {
        private final ItemBannerSlideBinding sb;
        SlideVH(ItemBannerSlideBinding sb) { super(sb.getRoot()); this.sb = sb; }
        void bind(Banner item) {
            sb.tvBannerTitle.setText(item.title);
            Glide.with(sb.ivBannerImage).load(item.imageUrl).transition(DrawableTransitionOptions.withCrossFade()).into(sb.ivBannerImage);
            sb.getRoot().setOnClickListener(v -> { if (onBannerClick != null) onBannerClick.accept(item); });
        }
    }
}
