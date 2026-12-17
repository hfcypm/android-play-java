package com.playhm.android.feature.lab;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.ui.ext.UiExtensions;
import java.util.*;
import java.util.function.Consumer;

public final class LabToolReorderAdapter extends RecyclerView.Adapter<LabToolReorderAdapter.VH> {
    private final Context ctx;
    private final List<LabTool> items;
    private final Consumer<LabTool> onClick;
    private final int accent, tp, ts, tt;
    private boolean customOrder;

    public LabToolReorderAdapter(@NonNull Context ctx, @NonNull List<LabTool> tools, @NonNull Consumer<LabTool> onClick) {
        this.ctx = ctx; this.items = new ArrayList<>(tools); this.onClick = onClick;
        accent = PlayHmThemeManager.resolveAttrColor(ctx, R.attr.palAccent);
        tp = PlayHmThemeManager.resolveAttrColor(ctx, R.attr.palTextPrimary);
        ts = PlayHmThemeManager.resolveAttrColor(ctx, R.attr.palTextSecondary);
        tt = PlayHmThemeManager.resolveAttrColor(ctx, R.attr.palTextTertiary);
        setHasStableIds(true);
    }
    @Override public long getItemId(int pos) { return items.get(pos).ordinal(); }
    @Override public int getItemCount() { return items.size(); }
    @NonNull public List<LabTool> currentOrder() { return new ArrayList<>(items); }
    public void setCustomOrder(boolean v) { if (customOrder == v) return; customOrder = v; if (!items.isEmpty()) notifyItemChanged(0); }
    public void moveItem(int from, int to) {
        if (from == to || from < 0 || to < 0 || from >= items.size() || to >= items.size()) return;
        items.add(to, items.remove(from)); notifyItemMoved(from, to);
    }
    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
        LinearLayout card = new LinearLayout(ctx); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_glass_card); int pad = UiExtensions.dp(ctx, 14); card.setPadding(pad, pad, pad, pad);
        RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiExtensions.dp(ctx, 10); card.setLayoutParams(lp);
        card.setClickable(true); card.setFocusable(true); card.setLongClickable(true);
        return new VH(card);
    }
    @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.bind(items.get(pos), pos == 0 && customOrder); }

    final class VH extends RecyclerView.ViewHolder {
        final TextView badge = new TextView(ctx), title = new TextView(ctx), desc = new TextView(ctx), pin = new TextView(ctx);
        VH(LinearLayout card) {
            super(card);
            badge.setGravity(Gravity.CENTER); badge.setTextSize(12); badge.setTypeface(Typeface.DEFAULT_BOLD); badge.setTextColor(Color.WHITE);
            badge.setBackgroundResource(R.drawable.bg_accent_pill_button); badge.setLayoutParams(new LinearLayout.LayoutParams(UiExtensions.dp(ctx, 44), UiExtensions.dp(ctx, 44)));
            title.setTextSize(15); title.setTypeface(Typeface.DEFAULT_BOLD); title.setTextColor(tp);
            desc.setTextSize(12); desc.setTextColor(ts);
            pin.setTextSize(10); pin.setTypeface(Typeface.DEFAULT_BOLD); pin.setTextColor(accent);
            pin.setPadding(UiExtensions.dp(ctx, 7), UiExtensions.dp(ctx, 2), UiExtensions.dp(ctx, 7), UiExtensions.dp(ctx, 2)); pin.setVisibility(View.GONE);
            TextView chev = new TextView(ctx); chev.setText("›"); chev.setTextSize(20); chev.setTextColor(tt);
            ImageView handle = new ImageView(ctx); handle.setImageResource(R.drawable.ic_drag_handle);
            handle.setImageTintList(ColorStateList.valueOf(tt)); handle.setScaleType(ImageView.ScaleType.CENTER); handle.setAlpha(.85f);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(UiExtensions.dp(ctx, 20), UiExtensions.dp(ctx, 30)); hlp.setMarginStart(UiExtensions.dp(ctx, 2)); handle.setLayoutParams(hlp);
            LinearLayout col = new LinearLayout(ctx); col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); clp.setMarginStart(UiExtensions.dp(ctx, 14)); col.setLayoutParams(clp);
            col.addView(title); col.addView(desc);
            card.addView(badge); card.addView(col); card.addView(pin); card.addView(chev); card.addView(handle);
        }
        void bind(LabTool t, boolean showPin) {
            badge.setText(t.badge); title.setText(t.titleRes); desc.setText(t.descRes);
            if (showPin) {
                pin.setText(R.string.lab_reorder_pinned); pin.setVisibility(View.VISIBLE);
                GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(UiExtensions.dp(ctx, 999));
                gd.setColor(PlayHmThemeManager.resolveAttrColor(ctx, R.attr.palPill)); gd.setStroke(UiExtensions.dp(ctx, 1), accent); pin.setBackground(gd);
            } else pin.setVisibility(View.GONE);
            itemView.setOnClickListener(v -> { int p = getBindingAdapterPosition(); if (p != RecyclerView.NO_POSITION) onClick.accept(items.get(p)); });
        }
    }
}
