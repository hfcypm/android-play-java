package com.playhm.android.core.designsystem.view;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.*;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.core.graphics.ColorUtils;
import androidx.core.widget.NestedScrollView;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.recyclerview.widget.RecyclerView;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import java.util.*;
import java.util.function.Consumer;

public class LiquidGlassTabBar<K> extends FrameLayout {
    private static final long BACKDROP_SAMPLE_INTERVAL_MS = 28L;

    public static final class Item<K> {
        @NonNull public final K key;
        @DrawableRes public final int iconRes;
        @Nullable public final CharSequence label;
        @StringRes public final int labelRes;
        public Item(@NonNull K key, @DrawableRes int iconRes, @Nullable CharSequence label, @StringRes int labelRes) {
            this.key = key; this.iconRes = iconRes; this.label = label; this.labelRes = labelRes;
        }
        public Item(@NonNull K key, @DrawableRes int iconRes, @NonNull CharSequence label) { this(key, iconRes, label, 0); }
        public Item(@NonNull K key, @DrawableRes int iconRes, @StringRes int labelRes) { this(key, iconRes, null, labelRes); }
        @NonNull public String resolveLabel(@NonNull Context c) {
            return label != null ? label.toString() : (labelRes != 0 ? c.getString(labelRes) : "");
        }
    }

    private final List<Item<K>> items = new ArrayList<>();
    private final List<LinearLayout> cellViews = new ArrayList<>();
    private final List<ImageView> iconViews = new ArrayList<>();
    private final List<TextView> labelViews = new ArrayList<>();
    private final LinearLayout tabsRow;

    private float barCornerRadiusPx, compactScale = 0.84f, refractionScale = 1.12f;
    private int innerPaddingPx;
    private boolean autoCollapseOnScroll = true;
    @ColorInt private int glassTintOverride, glassBorderOverride, dropletTintOverride, activeColorOverride, inactiveColorOverride;

    private int selectedIndex = 0;
    @Nullable private Consumer<Item<K>> onItemSelectedListener;
    @Nullable private Consumer<Boolean> onCollapseChangedListener;

    private boolean dropletInitialized, isDraggingDroplet, isCollapsedState, isSamplingBackdrop, preDrawRegistered;
    private float dropletHeadX, dropletTailX, dropletWidth, dropletPressProgress;
    private float touchGlowX = -1f, touchGlowY = -1f, touchGlowAlpha, collapseProgress, downX, downY;
    private final SpringAnimation headSpring, tailSpring, pressSpring, glowSpring, collapseSpring;
    private final int touchSlop;

    @Nullable private View backdropSource;
    private long lastSampleUptimeMs;
    @Nullable private Bitmap blurredBackdropBitmap, sharpSampleBitmap, scratchBlurBitmap;
    private float sampledLuminance = -1f, adaptiveLuminanceSmooth = 0.5f;
    @ColorInt private int sampledAverageColor = Color.TRANSPARENT;
    private final int[] sourceLocation = new int[2], selfLocation = new int[2];
    private final ViewTreeObserver.OnPreDrawListener preDrawListener = () -> { maybeCaptureBackdropSample(); return true; };

    private final RectF barRect = new RectF(), dropletRect = new RectF(), innerRimRect = new RectF();
    private final Path barClipPath = new Path(), dropletClipPath = new Path();
    private final Matrix drawMatrix = new Matrix();
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG), strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG), glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public LiquidGlassTabBar(@NonNull Context c) { this(c, null); }
    public LiquidGlassTabBar(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public LiquidGlassTabBar(@NonNull Context c, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(c, attrs, defStyleAttr);
        barCornerRadiusPx = dpF(30f); innerPaddingPx = dp(4);
        touchSlop = ViewConfiguration.get(c).getScaledTouchSlop();
        strokePaint.setStyle(Paint.Style.STROKE);
        if (attrs != null) {
            TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.LiquidGlassTabBar, defStyleAttr, 0);
            barCornerRadiusPx = a.getDimension(R.styleable.LiquidGlassTabBar_lgtbCornerRadius, barCornerRadiusPx);
            innerPaddingPx = a.getDimensionPixelSize(R.styleable.LiquidGlassTabBar_lgtbInnerPadding, innerPaddingPx);
            compactScale = clamp(a.getFloat(R.styleable.LiquidGlassTabBar_lgtbCompactScale, compactScale), 0.68f, 0.96f);
            refractionScale = clamp(a.getFloat(R.styleable.LiquidGlassTabBar_lgtbRefractionScale, refractionScale), 1.02f, 1.30f);
            glassTintOverride = a.getColor(R.styleable.LiquidGlassTabBar_lgtbGlassTint, 0);
            glassBorderOverride = a.getColor(R.styleable.LiquidGlassTabBar_lgtbGlassBorderColor, 0);
            dropletTintOverride = a.getColor(R.styleable.LiquidGlassTabBar_lgtbDropletTint, 0);
            activeColorOverride = a.getColor(R.styleable.LiquidGlassTabBar_lgtbActiveColor, 0);
            inactiveColorOverride = a.getColor(R.styleable.LiquidGlassTabBar_lgtbInactiveColor, 0);
            autoCollapseOnScroll = a.getBoolean(R.styleable.LiquidGlassTabBar_lgtbAutoCollapseOnScroll, true);
            a.recycle();
        }
        setWillNotDraw(false); setClipChildren(false); setClipToPadding(false);
        setPadding(innerPaddingPx, innerPaddingPx, innerPaddingPx, innerPaddingPx); setElevation(dpF(12f));
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                int w = v.getWidth(), h = v.getHeight(); if (w <= 0 || h <= 0) return;
                int ix = Math.round(w * (1f - hScale()) * 0.5f), iy = Math.round(h * (1f - vScale()) * 0.5f);
                o.setRoundRect(ix, iy, w - ix, h - iy, Math.min(barCornerRadiusPx, (h - iy * 2) * 0.5f));
            }
        });
        tabsRow = new LinearLayout(c); tabsRow.setOrientation(LinearLayout.HORIZONTAL); tabsRow.setGravity(Gravity.CENTER_VERTICAL);
        addView(tabsRow, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        headSpring = mkSpring(HEAD_X, 460f, .68f); tailSpring = mkSpring(TAIL_X, 240f, .72f);
        pressSpring = mkSpring(PRESS, 520f, .62f); glowSpring = mkSpring(GLOW, 300f, .85f); collapseSpring = mkSpring(COLLAPSE, 340f, .78f);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private SpringAnimation mkSpring(FloatPropertyCompat p, float st, float d) {
        SpringAnimation s = new SpringAnimation(this, p);
        SpringForce f = new SpringForce(); f.setStiffness(st); f.setDampingRatio(d); s.setSpring(f); return s;
    }

    public boolean isAutoCollapseOnScroll() { return autoCollapseOnScroll; }
    public void setAutoCollapseOnScroll(boolean v) { autoCollapseOnScroll = v; if (!v && isCollapsedState) setCollapsed(false, false); }

    public void setItems(@NonNull List<Item<K>> newItems, @Nullable K selectedKey) {
        items.clear(); items.addAll(newItems);
        cellViews.clear(); iconViews.clear(); labelViews.clear(); tabsRow.removeAllViews(); dropletInitialized = false;
        for (int i = 0; i < items.size(); i++) {
            final int idx = i; Item<K> it = items.get(i); String lbl = it.resolveLabel(getContext());
            LinearLayout cell = new LinearLayout(getContext());
            cell.setOrientation(LinearLayout.VERTICAL); cell.setGravity(Gravity.CENTER); cell.setClickable(true); cell.setFocusable(true);
            cell.setLayoutParams(new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));
            cell.setOnClickListener(v -> { if (isCollapsedState) setCollapsed(false, true); selectIndex(idx, true, true); });
            ImageView iv = new ImageView(getContext()); iv.setImageResource(it.iconRes); iv.setScaleType(ImageView.ScaleType.FIT_CENTER); iv.setContentDescription(lbl);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(22), dp(22)); ilp.gravity = Gravity.CENTER_HORIZONTAL; iv.setLayoutParams(ilp);
            TextView tv = new TextView(getContext()); tv.setText(lbl); tv.setGravity(Gravity.CENTER); tv.setTextAlignment(TEXT_ALIGNMENT_CENTER);
            tv.setIncludeFontPadding(false); tv.setTextSize(11f); tv.setMaxLines(1); tv.setSingleLine(true); tv.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); tlp.topMargin = dp(3); tlp.gravity = Gravity.CENTER_HORIZONTAL; tv.setLayoutParams(tlp);
            cell.addView(iv); cell.addView(tv); cellViews.add(cell); iconViews.add(iv); labelViews.add(tv); tabsRow.addView(cell);
        }
        selectedIndex = 0;
        if (selectedKey != null) { for (int i = 0; i < items.size(); i++) if (Objects.equals(items.get(i).key, selectedKey)) { selectedIndex = i; break; } }
        refreshVisuals(false); applyCollapse(); requestLayout(); invalidate();
    }

    @NonNull public List<Item<K>> getItems() { return new ArrayList<>(items); }
    @Nullable public K getSelectedKey() { return (selectedIndex >= 0 && selectedIndex < items.size()) ? items.get(selectedIndex).key : null; }
    public boolean isCollapsed() { return isCollapsedState; }
    public float getCurrentCollapseProgress() { return collapseProgress; }
    @NonNull public RectF getDropletBoundsSnapshot() {
        return new RectF(Math.min(dropletHeadX, dropletTailX), getPaddingTop(), Math.max(dropletHeadX, dropletTailX) + dropletWidth, getHeight() - getPaddingBottom());
    }
    public void setOnItemSelectedListener(@Nullable Consumer<Item<K>> l) { onItemSelectedListener = l; }
    public void setOnCollapseChangedListener(@Nullable Consumer<Boolean> l) { onCollapseChangedListener = l; }
    public void refreshLocalizedLabels() {
        for (int i = 0; i < items.size(); i++) { String r = items.get(i).resolveLabel(getContext()); iconViews.get(i).setContentDescription(r); labelViews.get(i).setText(r); }
    }
    public void selectKey(@NonNull K key, boolean animate, boolean dispatch) {
        for (int i = 0; i < items.size(); i++) if (Objects.equals(items.get(i).key, key)) { selectIndex(i, animate, dispatch); return; }
    }
    public void selectIndex(int index, boolean animate, boolean dispatch) {
        if (items.isEmpty()) return;
        int c = clampInt(index, 0, items.size() - 1); boolean ch = c != selectedIndex; selectedIndex = c;
        refreshVisuals(animate); moveDroplet(animate && dropletInitialized);
        if (dispatch && ch && onItemSelectedListener != null) onItemSelectedListener.accept(items.get(c));
    }
    public void bindBackdropSource(@Nullable View src) { backdropSource = src; updatePreDraw(); invalidate(); }
    public void setCollapsed(boolean collapsed, boolean animate) {
        boolean ch = isCollapsedState != collapsed; isCollapsedState = collapsed;
        float target = collapsed ? 1f : 0f; collapseSpring.cancel();
        if (!animate || getWidth() <= 0 || getHeight() <= 0) setCollapseInternal(target); else collapseSpring.animateToFinalPosition(target);
        if (ch && onCollapseChangedListener != null) onCollapseChangedListener.accept(collapsed);
    }

    @NonNull public RecyclerView.OnScrollListener attachToRecyclerView(@NonNull RecyclerView rv, int cDp, int eDp) {
        int ct = dp(cDp), et = -dp(eDp); int[] acc = {0};
        RecyclerView.OnScrollListener l = new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView r, int dx, int dy) {
                if (!autoCollapseOnScroll) return;
                if (!r.canScrollVertically(-1)) { acc[0] = 0; if (isCollapsedState) setCollapsed(false, true); return; }
                if ((dy > 0 && acc[0] < 0) || (dy < 0 && acc[0] > 0)) acc[0] = 0;
                acc[0] += dy;
                if (acc[0] >= ct && !isCollapsedState) { acc[0] = 0; setCollapsed(true, true); }
                else if (acc[0] <= et && isCollapsedState) { acc[0] = 0; setCollapsed(false, true); }
            }
        };
        rv.addOnScrollListener(l); return l;
    }

    public void attachToNestedScrollView(@NonNull NestedScrollView sv, int cDp, int eDp) {
        int ct = dp(cDp), et = -dp(eDp); int[] acc = {0};
        sv.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, sx, sy, osx, osy) -> {
            if (!autoCollapseOnScroll) return;
            if (sy <= 0 || !v.canScrollVertically(-1)) { acc[0] = 0; if (isCollapsedState) setCollapsed(false, true); return; }
            int dy = sy - osy; if ((dy > 0 && acc[0] < 0) || (dy < 0 && acc[0] > 0)) acc[0] = 0;
            acc[0] += dy;
            if (acc[0] >= ct && !isCollapsedState) { acc[0] = 0; setCollapsed(true, true); }
            else if (acc[0] <= et && isCollapsedState) { acc[0] = 0; setCollapsed(false, true); }
        });
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); updatePreDraw(); }
    @Override protected void onDetachedFromWindow() {
        removePreDraw(); headSpring.cancel(); tailSpring.cancel(); pressSpring.cancel(); glowSpring.cancel(); collapseSpring.cancel();
        super.onDetachedFromWindow();
    }
    @Override protected void onVisibilityChanged(@NonNull View v, int vis) { super.onVisibilityChanged(v, vis); updatePreDraw(); }
    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
        super.onLayout(ch, l, t, r, b);
        if (selectedIndex < 0 || selectedIndex >= cellViews.size()) return;
        LinearLayout cell = cellViews.get(selectedIndex); if (cell.getWidth() <= 0) return;
        dropletWidth = cell.getWidth(); float tx = getPaddingLeft() + cell.getLeft();
        if (!dropletInitialized || ch) { headSpring.cancel(); tailSpring.cancel(); dropletHeadX = tx; dropletTailX = tx; dropletInitialized = true; }
        invalidateOutline();
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (items.isEmpty()) return super.onInterceptTouchEvent(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> { downX = ev.getX(); downY = ev.getY(); isDraggingDroplet = false; touchGlowX = ev.getX(); touchGlowY = ev.getY(); animPress(true); if (isCollapsedState) setCollapsed(false, true); }
            case MotionEvent.ACTION_MOVE -> {
                touchGlowX = ev.getX(); touchGlowY = ev.getY(); invalidate();
                if (Math.abs(ev.getX() - downX) > touchSlop && Math.abs(ev.getX() - downX) > Math.abs(ev.getY() - downY)) {
                    isDraggingDroplet = true; if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true); return true;
                }
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> animPress(false);
        }
        return super.onInterceptTouchEvent(ev);
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (items.isEmpty()) return super.onTouchEvent(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> { downX = ev.getX(); downY = ev.getY(); touchGlowX = ev.getX(); touchGlowY = ev.getY(); animPress(true); return true; }
            case MotionEvent.ACTION_MOVE -> {
                touchGlowX = ev.getX(); touchGlowY = ev.getY();
                if (!isDraggingDroplet && Math.abs(ev.getX() - downX) > touchSlop) { isDraggingDroplet = true; if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true); }
                if (isDraggingDroplet && dropletWidth > 0f) {
                    float minL = getPaddingLeft(), maxL = Math.max(minL, getWidth() - getPaddingRight() - dropletWidth);
                    float d = clamp(ev.getX() - dropletWidth * 0.5f, minL, maxL);
                    headSpring.animateToFinalPosition(d); tailSpring.animateToFinalPosition(d);
                    int h = closestCell(ev.getX());
                    if (h >= 0 && h != selectedIndex) { selectedIndex = h; refreshVisuals(true); if (onItemSelectedListener != null) onItemSelectedListener.accept(items.get(h)); }
                }
                invalidate(); return true;
            }
            case MotionEvent.ACTION_UP -> {
                animPress(false); int idx = closestCell(ev.getX());
                if (isDraggingDroplet) { isDraggingDroplet = false; if (idx >= 0) selectIndex(idx, true, true); else moveDroplet(true); }
                else if (Math.hypot(ev.getX() - downX, ev.getY() - downY) <= touchSlop * 1.5 && idx >= 0) cellViews.get(idx).performClick();
                else moveDroplet(true);
                return true;
            }
            case MotionEvent.ACTION_CANCEL -> { isDraggingDroplet = false; animPress(false); moveDroplet(true); return true; }
        }
        return super.onTouchEvent(ev);
    }

    private void animPress(boolean p) { pressSpring.animateToFinalPosition(p ? 1f : 0f); glowSpring.animateToFinalPosition(p ? 1f : 0f); }
    private int closestCell(float lx) {
        if (cellViews.isEmpty()) return -1;
        float rx = lx - getPaddingLeft(), bd = Float.MAX_VALUE; int bi = 0;
        for (int i = 0; i < cellViews.size(); i++) { float d = Math.abs(rx - (cellViews.get(i).getLeft() + cellViews.get(i).getRight()) * .5f); if (d < bd) { bd = d; bi = i; } }
        return bi;
    }

    @Override protected void onDraw(@NonNull Canvas c) {
        if (isSamplingBackdrop) return;
        float w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
        float ix = w * (1f - hScale()) * .5f, iy = h * (1f - vScale()) * .5f;
        barRect.set(ix, iy, w - ix, h - iy); float br = Math.min(barCornerRadiusPx, barRect.height() * .5f);
        boolean dark = PlayHmThemeManager.isDarkTheme(getContext());
        int bBar = col(glassTintOverride, R.attr.palBar), bBdr = col(glassBorderOverride, R.attr.palBarBorder);
        int bDrop = col(dropletTintOverride, R.attr.palPill), acc = col(activeColorOverride, R.attr.palAccent);
        float lum = sampledLuminance >= 0f ? adaptiveLuminanceSmooth : (dark ? .16f : .86f);

        c.save(); barClipPath.reset(); barClipPath.addRoundRect(barRect, br, br, Path.Direction.CW); c.clipPath(barClipPath);
        if (blurredBackdropBitmap != null && !blurredBackdropBitmap.isRecycled()) drawBmp(c, blurredBackdropBitmap, barRect, 1.03f, dark ? 235 : 242);
        int alpha = blurredBackdropBitmap != null ? (dark ? clampInt(152 + Math.round(lum * 46), 140, 210) : clampInt(148 + Math.round((1 - lum) * 34), 136, 198)) : Math.max(185, Color.alpha(bBar));
        int tinted = ColorUtils.setAlphaComponent(bBar, alpha);
        if (sampledAverageColor != 0) tinted = ColorUtils.blendARGB(tinted, ColorUtils.setAlphaComponent(sampledAverageColor, alpha), dark ? .18f : .14f);
        tintPaint.setShader(null); tintPaint.setColor(tinted); c.drawRect(barRect, tintPaint);
        tintPaint.setShader(new LinearGradient(barRect.centerX(), barRect.top, barRect.centerX(), barRect.bottom,
            new int[] { ColorUtils.setAlphaComponent(-1, dark ? 34 : 92), 0, ColorUtils.setAlphaComponent(acc, dark ? 22 : 18) }, new float[] { 0, .52f, 1 }, Shader.TileMode.CLAMP));
        c.drawRect(barRect, tintPaint); tintPaint.setShader(null);
        if (touchGlowAlpha > .01f && touchGlowX >= 0) {
            glowPaint.setShader(new RadialGradient(touchGlowX, touchGlowY, Math.max(barRect.width() * .36f, dpF(72)),
                new int[] { ColorUtils.setAlphaComponent(-1, clampInt(Math.round((dark ? 58 : 115) * touchGlowAlpha), 0, 255)),
                    ColorUtils.setAlphaComponent(acc, clampInt(Math.round((dark ? 32 : 26) * touchGlowAlpha), 0, 255)), 0 },
                new float[] { 0, .48f, 1 }, Shader.TileMode.CLAMP));
            c.drawRect(barRect, glowPaint); glowPaint.setShader(null);
        }
        if (dropletInitialized && dropletWidth > 0 && !items.isEmpty()) drawDroplet(c, dark, bDrop, acc);
        c.restore();

        float rs = dpF(1.05f); innerRimRect.set(barRect); innerRimRect.inset(rs * .5f, rs * .5f);
        strokePaint.setStrokeWidth(rs);
        strokePaint.setShader(new LinearGradient(barRect.left, barRect.top, barRect.right, barRect.bottom,
            new int[] { ColorUtils.setAlphaComponent(-1, dark ? 64 + Math.round(lum * 45) : 215),
                ColorUtils.setAlphaComponent(bBdr, dark ? 36 : 95),
                ColorUtils.blendARGB(ColorUtils.setAlphaComponent(-1, dark ? 28 : 125), ColorUtils.setAlphaComponent(acc, dark ? 48 : 36), .35f) },
            new float[] { 0, .5f, 1 }, Shader.TileMode.CLAMP));
        c.drawRoundRect(innerRimRect, Math.max(0, br - rs * .5f), Math.max(0, br - rs * .5f), strokePaint); strokePaint.setShader(null);
    }

    private void drawDroplet(Canvas c, boolean dark, int bDrop, int acc) {
        float rl = Math.min(dropletHeadX, dropletTailX), rr = Math.max(dropletHeadX, dropletTailX) + dropletWidth;
        float sr = clamp(Math.abs(dropletHeadX - dropletTailX) / Math.max(1f, dropletWidth), 0, 1.35f);
        float px = dpF(3.5f) * dropletPressProgress, py = dpF(2.2f) * dropletPressProgress, vp = dpF(5.5f) * Math.min(1f, sr * .72f);
        float rt = getPaddingTop(), rb = getHeight() - getPaddingBottom(); if (rb <= rt) return;
        float cx = getWidth() * .5f, cy = getHeight() * .5f, hs = hScale(), vs = vScale();
        dropletRect.set(Math.max(barRect.left + dpF(2), cx + (rl - px - cx) * hs), Math.max(barRect.top + dpF(2), cy + (rt + vp - py - cy) * vs),
            Math.min(barRect.right - dpF(2), cx + (rr + px - cx) * hs), Math.min(barRect.bottom - dpF(2), cy + (rb - vp + py - cy) * vs));
        if (dropletRect.width() <= 1 || dropletRect.height() <= 1) return;
        float dr = dropletRect.height() * .5f;
        c.save(); dropletClipPath.reset(); dropletClipPath.addRoundRect(dropletRect, dr, dr, Path.Direction.CW); c.clipPath(dropletClipPath);
        Bitmap lens = sharpSampleBitmap != null ? sharpSampleBitmap : blurredBackdropBitmap;
        if (lens != null && !lens.isRecycled()) drawBmp(c, lens, dropletRect, refractionScale + .06f * dropletPressProgress + .04f * Math.min(1f, sr), dark ? 175 : 195);
        int da = lens != null ? (dark ? 182 : 196) : (dark ? 228 : 236);
        tintPaint.setShader(null); tintPaint.setColor(ColorUtils.blendARGB(ColorUtils.setAlphaComponent(bDrop, da), ColorUtils.setAlphaComponent(acc, da), dark ? .12f : .06f));
        c.drawRect(dropletRect, tintPaint);
        tintPaint.setShader(new LinearGradient(dropletRect.centerX(), dropletRect.top, dropletRect.centerX(), dropletRect.bottom,
            new int[] { ColorUtils.setAlphaComponent(-1, dark ? 72 + Math.round(28 * dropletPressProgress) : 210), ColorUtils.setAlphaComponent(-1, dark ? 8 : 28),
                ColorUtils.setAlphaComponent(acc, dark ? Math.min(90, 46 + Math.round(24 * sr)) : 34) }, new float[] { 0, .46f, 1 }, Shader.TileMode.CLAMP));
        c.drawRect(dropletRect, tintPaint); tintPaint.setShader(null); c.restore();
        float ds = dpF(1f); innerRimRect.set(dropletRect); innerRimRect.inset(ds * .5f, ds * .5f);
        strokePaint.setStrokeWidth(ds);
        strokePaint.setShader(new LinearGradient(dropletRect.left, dropletRect.top, dropletRect.right, dropletRect.bottom,
            new int[] { ColorUtils.setAlphaComponent(-1, dark ? 130 : 245), ColorUtils.setAlphaComponent(acc, dark ? 62 : 48), ColorUtils.setAlphaComponent(-1, dark ? 42 : 160) },
            new float[] { 0, .58f, 1 }, Shader.TileMode.CLAMP));
        c.drawRoundRect(innerRimRect, Math.max(0, dr - ds * .5f), Math.max(0, dr - ds * .5f), strokePaint); strokePaint.setShader(null);
    }

    private void drawBmp(Canvas c, Bitmap bm, RectF dest, float zoom, int alpha) {
        if (getWidth() <= 0 || getHeight() <= 0 || bm.getWidth() <= 0 || bm.getHeight() <= 0) return;
        drawMatrix.reset(); drawMatrix.postScale(getWidth() / (float) bm.getWidth(), getHeight() / (float) bm.getHeight());
        if (zoom != 1f) drawMatrix.postScale(zoom, zoom, dest.centerX(), dest.centerY());
        bitmapPaint.setAlpha(clampInt(alpha, 0, 255)); c.drawBitmap(bm, drawMatrix, bitmapPaint); bitmapPaint.setAlpha(255);
    }

    private void updatePreDraw() {
        boolean sh = isAttachedToWindow() && getVisibility() == VISIBLE && backdropSource != null;
        if (sh && !preDrawRegistered) { getViewTreeObserver().addOnPreDrawListener(preDrawListener); preDrawRegistered = true; }
        else if (!sh && preDrawRegistered) removePreDraw();
    }
    private void removePreDraw() { if (preDrawRegistered && getViewTreeObserver().isAlive()) getViewTreeObserver().removeOnPreDrawListener(preDrawListener); preDrawRegistered = false; }

    private void maybeCaptureBackdropSample() {
        View src = backdropSource;
        if (src == null || isSamplingBackdrop || !isShown() || getWidth() <= 0 || getHeight() <= 0 || src.getWidth() <= 0 || src.getHeight() <= 0 || !src.isShown()) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastSampleUptimeMs < BACKDROP_SAMPLE_INTERVAL_MS && blurredBackdropBitmap != null) return;
        lastSampleUptimeMs = now;
        int sw = Math.max(24, Math.round(getWidth() * .125f)), sh = Math.max(10, Math.round(getHeight() * .125f));
        sharpSampleBitmap = ensureBmp(sharpSampleBitmap, sw, sh); blurredBackdropBitmap = ensureBmp(blurredBackdropBitmap, sw, sh); scratchBlurBitmap = ensureBmp(scratchBlurBitmap, sw, sh);
        src.getLocationInWindow(sourceLocation); getLocationInWindow(selfLocation);
        isSamplingBackdrop = true;
        LiquidGlassBackdropHost host = src instanceof LiquidGlassBackdropHost h ? h : null;
        if (host != null) host.renderingBackdropCapture = true;
        try {
            sharpSampleBitmap.eraseColor(0); Canvas c = new Canvas(sharpSampleBitmap);
            c.scale(sw / (float) getWidth(), sh / (float) getHeight());
            c.translate(-(selfLocation[0] - sourceLocation[0]), -(selfLocation[1] - sourceLocation[1]));
            src.draw(c);
        } catch (Throwable ignored) { return; }
        finally { if (host != null) host.renderingBackdropCapture = false; isSamplingBackdrop = false; }
        blurAndAnalyze(sharpSampleBitmap, scratchBlurBitmap, blurredBackdropBitmap);
    }

    private static Bitmap ensureBmp(@Nullable Bitmap ex, int w, int h) {
        if (ex != null && !ex.isRecycled() && ex.getWidth() == w && ex.getHeight() == h) return ex;
        if (ex != null) ex.recycle(); return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    }

    private void blurAndAnalyze(Bitmap src, Bitmap scratch, Bitmap dst) {
        int w = src.getWidth(), h = src.getHeight(), n = w * h; if (n <= 0) return;
        int[] in = new int[n], tmp = new int[n]; src.getPixels(in, 0, w, 0, 0, w, h);
        long rs = 0, gs = 0, bs = 0; int cnt = 0, step = Math.max(1, n / 48);
        for (int i = 0; i < n; i += step) { int p = in[i]; if ((p >>> 24) > 24) { rs += (p >> 16) & 255; gs += (p >> 8) & 255; bs += p & 255; cnt++; } }
        if (cnt > 0) {
            int ra = clampInt((int) (rs / cnt), 0, 255), ga = clampInt((int) (gs / cnt), 0, 255), ba = clampInt((int) (bs / cnt), 0, 255);
            sampledAverageColor = Color.rgb(ra, ga, ba);
            float lum = (.2126f * ra + .7152f * ga + .0722f * ba) / 255f;
            adaptiveLuminanceSmooth = sampledLuminance < 0 ? lum : adaptiveLuminanceSmooth + (lum - adaptiveLuminanceSmooth) * .22f;
            sampledLuminance = lum;
        }
        blurH(in, tmp, w, h); blurV(tmp, in, w, h); blurH(in, tmp, w, h); blurV(tmp, in, w, h);
        scratch.eraseColor(0); dst.setPixels(in, 0, w, 0, 0, w, h);
    }
    private static void blurH(int[] s, int[] d, int w, int h) {
        for (int y = 0; y < h; y++) { int ro = y * w; for (int x = 0; x < w; x++) {
            int a=0,r=0,g=0,b=0; for (int k=-2;k<=2;k++) { int c=s[ro+clampInt(x+k,0,w-1)]; a+=(c>>>24)&255; r+=(c>>16)&255; g+=(c>>8)&255; b+=c&255; }
            d[ro+x] = ((a/5)<<24)|((r/5)<<16)|((g/5)<<8)|(b/5);
        }}
    }
    private static void blurV(int[] s, int[] d, int w, int h) {
        for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
            int a=0,r=0,g=0,b=0; for (int k=-2;k<=2;k++) { int c=s[clampInt(y+k,0,h-1)*w+x]; a+=(c>>>24)&255; r+=(c>>16)&255; g+=(c>>8)&255; b+=c&255; }
            d[y*w+x] = ((a/5)<<24)|((r/5)<<16)|((g/5)<<8)|(b/5);
        }
    }

    private void moveDroplet(boolean animate) {
        if (tabsRow.getWidth() <= 0 || selectedIndex < 0 || selectedIndex >= cellViews.size()) { requestLayout(); return; }
        LinearLayout cell = cellViews.get(selectedIndex); if (cell.getWidth() <= 0) { requestLayout(); return; }
        dropletWidth = cell.getWidth(); float tx = getPaddingLeft() + cell.getLeft();
        if (!animate || !dropletInitialized) { headSpring.cancel(); tailSpring.cancel(); dropletHeadX = tx; dropletTailX = tx; dropletInitialized = true; invalidate(); return; }
        boolean right = tx >= (dropletHeadX + dropletTailX) * .5f;
        headSpring.getSpring().setStiffness(right ? 490f : 235f); headSpring.getSpring().setDampingRatio(right ? .68f : .74f);
        tailSpring.getSpring().setStiffness(right ? 235f : 490f); tailSpring.getSpring().setDampingRatio(right ? .74f : .68f);
        headSpring.animateToFinalPosition(tx); tailSpring.animateToFinalPosition(tx); dropletInitialized = true;
    }

    private void refreshVisuals(boolean anim) {
        int ac = col(activeColorOverride, R.attr.palAccent), ic = col(inactiveColorOverride, R.attr.palTextSecondary);
        for (int i = 0; i < items.size(); i++) {
            boolean on = i == selectedIndex; int tint = on ? ac : ic; float sc = on ? 1.08f : 1f;
            ImageView iv = iconViews.get(i); iv.setImageTintList(ColorStateList.valueOf(tint)); iv.animate().cancel();
            if (anim) iv.animate().scaleX(sc).scaleY(sc).setDuration(200L).start(); else { iv.setScaleX(sc); iv.setScaleY(sc); }
            TextView tv = labelViews.get(i); tv.setTextColor(tint); tv.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private void setCollapseInternal(float v) {
        float c = clamp(v, 0, 1); if (collapseProgress == c) return;
        collapseProgress = c; applyCollapse(); invalidateOutline(); invalidate();
    }
    private void applyCollapse() {
        tabsRow.setScaleX(hScale()); tabsRow.setScaleY(vScale()); setTranslationY(dpF(6) * collapseProgress);
        float la = clamp(1 - collapseProgress * 1.45f, 0, 1), iy = dpF(7) * collapseProgress;
        for (int i = 0; i < items.size(); i++) { labelViews.get(i).setAlpha(la); labelViews.get(i).setTranslationY(dpF(4) * collapseProgress); iconViews.get(i).setTranslationY(iy); }
    }
    private float hScale() { return 1f - (1f - compactScale) * collapseProgress; }
    private float vScale() { return 1f - .24f * collapseProgress; }
    private int col(int ex, int attr) { return ex != 0 ? ex : PlayHmThemeManager.resolveAttrColor(getContext(), attr); }
    protected int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    protected float dpF(float v) { return v * getResources().getDisplayMetrics().density; }
    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
    private static int clampInt(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    private static final FloatPropertyCompat<LiquidGlassTabBar<?>> HEAD_X = new FloatPropertyCompat<>("h") {
        @Override public float getValue(LiquidGlassTabBar<?> b) { return b.dropletHeadX; }
        @Override public void setValue(LiquidGlassTabBar<?> b, float v) { b.dropletHeadX = v; b.invalidate(); }
    };
    private static final FloatPropertyCompat<LiquidGlassTabBar<?>> TAIL_X = new FloatPropertyCompat<>("t") {
        @Override public float getValue(LiquidGlassTabBar<?> b) { return b.dropletTailX; }
        @Override public void setValue(LiquidGlassTabBar<?> b, float v) { b.dropletTailX = v; b.invalidate(); }
    };
    private static final FloatPropertyCompat<LiquidGlassTabBar<?>> PRESS = new FloatPropertyCompat<>("p") {
        @Override public float getValue(LiquidGlassTabBar<?> b) { return b.dropletPressProgress; }
        @Override public void setValue(LiquidGlassTabBar<?> b, float v) { b.dropletPressProgress = clamp(v, 0, 1.3f); b.invalidate(); }
    };
    private static final FloatPropertyCompat<LiquidGlassTabBar<?>> GLOW = new FloatPropertyCompat<>("g") {
        @Override public float getValue(LiquidGlassTabBar<?> b) { return b.touchGlowAlpha; }
        @Override public void setValue(LiquidGlassTabBar<?> b, float v) { b.touchGlowAlpha = clamp(v, 0, 1); b.invalidate(); }
    };
    private static final FloatPropertyCompat<LiquidGlassTabBar<?>> COLLAPSE = new FloatPropertyCompat<>("c") {
        @Override public float getValue(LiquidGlassTabBar<?> b) { return b.collapseProgress; }
        @Override public void setValue(LiquidGlassTabBar<?> b, float v) { b.setCollapseInternal(v); }
    };
}
