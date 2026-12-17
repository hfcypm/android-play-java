package com.playhm.android.core.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.playhm.android.core.ui.databinding.ItemListFooterBinding;

public final class ListFooterAdapter extends RecyclerView.Adapter<ListFooterAdapter.VH> {
    private ListFooterState state = ListFooterState.HIDDEN;

    @NonNull public ListFooterState getState() { return state; }
    public void setState(@NonNull ListFooterState value) {
        if (state == value) return;
        boolean was = state != ListFooterState.HIDDEN, now = value != ListFooterState.HIDDEN;
        state = value;
        if (!was && now) notifyItemInserted(0);
        else if (was && !now) notifyItemRemoved(0);
        else if (was && now) notifyItemChanged(0);
    }

    @Override public int getItemCount() { return state == ListFooterState.HIDDEN ? 0 : 1; }
    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
        return new VH(ItemListFooterBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
    }
    @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.bind(state); }

    static final class VH extends RecyclerView.ViewHolder {
        private final ItemListFooterBinding b;
        VH(ItemListFooterBinding b) { super(b.getRoot()); this.b = b; }
        void bind(ListFooterState s) {
            Context c = b.getRoot().getContext();
            b.tvFooterLoadingText.setText(c.getString(com.playhm.android.core.designsystem.R.string.common_loading));
            b.tvFooterNoMore.setText(c.getString(com.playhm.android.core.designsystem.R.string.list_no_more));
            b.layoutFooterLoading.setVisibility(s == ListFooterState.LOADING ? View.VISIBLE : View.GONE);
            b.tvFooterNoMore.setVisibility(s == ListFooterState.NO_MORE ? View.VISIBLE : View.GONE);
        }
    }
}
