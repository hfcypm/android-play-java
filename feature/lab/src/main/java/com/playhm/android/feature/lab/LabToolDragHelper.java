package com.playhm.android.feature.lab;

import android.animation.*;
import android.graphics.Canvas;
import android.view.HapticFeedbackConstants;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;
import java.util.function.Consumer;

public final class LabToolDragHelper extends ItemTouchHelper.SimpleCallback {
    private final RecyclerView rv;
    private final Consumer<Boolean> onDrag;
    private final Consumer<List<LabTool>> onChanged;
    private List<LabTool> before = Collections.emptyList();

    public LabToolDragHelper(@NonNull RecyclerView rv, @NonNull Consumer<Boolean> onDrag, @NonNull Consumer<List<LabTool>> onChanged) {
        super(0, 0); this.rv = rv; this.onDrag = onDrag; this.onChanged = onChanged;
        new ItemTouchHelper(this).attachToRecyclerView(rv);
    }
    @Override public boolean isLongPressDragEnabled() { return true; }
    @Override public boolean isItemViewSwipeEnabled() { return false; }
    @Override public int getMovementFlags(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder vh) { return makeMovementFlags(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0); }
    @Override public boolean onMove(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) {
        int f = vh.getBindingAdapterPosition(), to = t.getBindingAdapterPosition();
        if (f == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false;
        if (r.getAdapter() instanceof LabToolReorderAdapter a) { a.moveItem(f, to); return true; }
        return false;
    }
    @Override public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int d) { }
    @Override public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder vh, float dx, float dy, int st, boolean act) {
        View v = vh.itemView;
        if (act) {
            v.setRotation(Math.max(-1f, Math.min(1f, dy / Math.max(1, v.getHeight()))) * 2.2f);
            int dp = vh.getBindingAdapterPosition();
            for (int i = 0; i < r.getChildCount(); i++) {
                View ch = r.getChildAt(i); RecyclerView.ViewHolder h = r.getChildViewHolder(ch);
                if (h == vh) continue;
                int p = h.getBindingAdapterPosition(); if (p == RecyclerView.NO_POSITION) continue;
                float tg = Math.abs(p - dp) <= 2 ? 0.972f : 1f;
                if (Math.abs(ch.getScaleX() - tg) > .001f) ch.animate().scaleX(tg).scaleY(tg).setDuration(130).start();
            }
        } else v.setRotation(0f);
        super.onChildDraw(c, r, vh, dx, dy, st, act);
    }
    @Override public void onSelectedChanged(@Nullable RecyclerView.ViewHolder vh, int st) {
        super.onSelectedChanged(vh, st);
        if (st == ItemTouchHelper.ACTION_STATE_DRAG && vh != null) {
            before = rv.getAdapter() instanceof LabToolReorderAdapter a ? a.currentOrder() : Collections.emptyList();
            vh.itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            lift(vh.itemView, true); onDrag.accept(true);
        }
    }
    @Override public void clearView(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder vh) {
        super.clearView(r, vh); lift(vh.itemView, false);
        for (int i = 0; i < r.getChildCount(); i++) r.getChildAt(i).animate().scaleX(1f).scaleY(1f).setDuration(130).start();
        List<LabTool> after = rv.getAdapter() instanceof LabToolReorderAdapter a ? a.currentOrder() : Collections.emptyList();
        onDrag.accept(false); if (!after.isEmpty() && !after.equals(before)) onChanged.accept(after); before = Collections.emptyList();
    }
    private static void lift(View v, boolean up) {
        float fs = up ? 1f : 1.045f, ts = up ? 1.045f : 1f, d = v.getResources().getDisplayMetrics().density, fz = up ? 0 : 14*d, tz = up ? 14*d : 0;
        ValueAnimator a = ValueAnimator.ofFloat(0, 1); a.setDuration(up ? 130 : 190);
        a.addUpdateListener(an -> { float f = (float) an.getAnimatedValue(); v.setScaleX(fs+(ts-fs)*f); v.setScaleY(fs+(ts-fs)*f); v.setTranslationZ(fz+(tz-fz)*f); if (!up) v.setRotation(0); });
        a.start();
    }
}
