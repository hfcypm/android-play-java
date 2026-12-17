package com.playhm.android.core.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.playhm.android.core.model.ProjectItem;
import com.playhm.android.core.ui.databinding.ItemProjectCardBinding;
import java.util.function.Consumer;

public final class ProjectListAdapter extends ListAdapter<ProjectItem, ProjectListAdapter.VH> {
    private static final DiffUtil.ItemCallback<ProjectItem> DIFF = new DiffUtil.ItemCallback<>() {
        @Override public boolean areItemsTheSame(@NonNull ProjectItem a, @NonNull ProjectItem b) { return a.id == b.id; }
        @Override public boolean areContentsTheSame(@NonNull ProjectItem a, @NonNull ProjectItem b) { return a.equals(b); }
    };

    private final Consumer<ProjectItem> onClick;
    @Nullable private final Consumer<ProjectItem> onLongClick;

    public ProjectListAdapter(@NonNull Consumer<ProjectItem> onClick) { this(onClick, null); }
    public ProjectListAdapter(@NonNull Consumer<ProjectItem> onClick, @Nullable Consumer<ProjectItem> onLongClick) {
        super(DIFF); this.onClick = onClick; this.onLongClick = onLongClick;
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemProjectCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }
    @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.bind(getItem(pos)); }

    final class VH extends RecyclerView.ViewHolder {
        private final ItemProjectCardBinding b;
        VH(ItemProjectCardBinding b) { super(b.getRoot()); this.b = b; }
        void bind(ProjectItem item) {
            b.tvProjectTitle.setText(item.title);
            b.tvProjectDesc.setText(item.desc);
            b.tvProjectDesc.setVisibility(!item.desc.isBlank() ? View.VISIBLE : View.GONE);
            b.tvProjectAuthor.setText(item.author);
            b.tvProjectTime.setText(item.time);
            if (!item.cover.isBlank()) {
                b.ivProjectCover.setVisibility(View.VISIBLE);
                Glide.with(b.ivProjectCover).load(item.cover).transition(DrawableTransitionOptions.withCrossFade()).into(b.ivProjectCover);
            } else {
                b.ivProjectCover.setVisibility(View.GONE);
            }
            b.cardProjectRoot.setOnClickListener(v -> onClick.accept(item));
            b.cardProjectRoot.setOnLongClickListener(v -> {
                if (onLongClick != null) { onLongClick.accept(item); return true; }
                return false;
            });
        }
    }
}
