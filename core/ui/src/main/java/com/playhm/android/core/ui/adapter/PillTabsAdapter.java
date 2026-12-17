package com.playhm.android.core.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.ui.databinding.ItemPillTabBinding;
import java.util.List;
import java.util.function.Consumer;

public final class PillTabsAdapter extends ListAdapter<PillTabOption, PillTabsAdapter.VH> {
    private static final DiffUtil.ItemCallback<PillTabOption> DIFF = new DiffUtil.ItemCallback<>() {
        @Override public boolean areItemsTheSame(@NonNull PillTabOption a, @NonNull PillTabOption b) { return a.id == b.id; }
        @Override public boolean areContentsTheSame(@NonNull PillTabOption a, @NonNull PillTabOption b) { return a.equals(b); }
    };
    private final Consumer<PillTabOption> onSelected;
    private long selectedId = -1L;

    public PillTabsAdapter(@NonNull Consumer<PillTabOption> onSelected) { super(DIFF); this.onSelected = onSelected; }
    public long getSelectedId() { return selectedId; }
    public void setSelectedId(long value) {
        if (selectedId == value) return;
        long prev = selectedId; selectedId = value;
        List<PillTabOption> list = getCurrentList();
        for (int i = 0; i < list.size(); i++) {
            long id = list.get(i).id;
            if (id == prev || id == value) notifyItemChanged(i);
        }
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
        return new VH(ItemPillTabBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }
    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        PillTabOption opt = getItem(pos); h.bind(opt, opt.id == selectedId);
    }

    final class VH extends RecyclerView.ViewHolder {
        private final ItemPillTabBinding b;
        VH(ItemPillTabBinding b) { super(b.getRoot()); this.b = b; }
        void bind(PillTabOption opt, boolean sel) {
            Context c = b.getRoot().getContext();
            b.tvPillTab.setText(opt.label);
            b.tvPillTab.setBackgroundResource(sel
                ? com.playhm.android.core.designsystem.R.drawable.bg_pill_selected
                : com.playhm.android.core.designsystem.R.drawable.bg_pill_unselected);
            b.tvPillTab.setTextColor(PlayHmThemeManager.resolveAttrColor(c, sel
                ? com.playhm.android.core.designsystem.R.attr.palAccent
                : com.playhm.android.core.designsystem.R.attr.palTextSecondary));
            b.tvPillTab.getPaint().setFakeBoldText(sel);
            b.tvPillTab.setOnClickListener(v -> onSelected.accept(opt));
        }
    }
}
