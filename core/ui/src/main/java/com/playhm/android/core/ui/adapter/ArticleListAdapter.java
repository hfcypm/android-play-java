package com.playhm.android.core.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.playhm.android.core.model.Article;
import com.playhm.android.core.ui.databinding.ItemArticleCardBinding;
import java.util.function.Consumer;

public final class ArticleListAdapter extends ListAdapter<Article, ArticleListAdapter.VH> {
    private static final DiffUtil.ItemCallback<Article> DIFF = new DiffUtil.ItemCallback<>() {
        @Override public boolean areItemsTheSame(@NonNull Article a, @NonNull Article b) { return a.id == b.id; }
        @Override public boolean areContentsTheSame(@NonNull Article a, @NonNull Article b) { return a.equals(b); }
    };

    private final Consumer<Article> onClick;
    @Nullable private final Consumer<Article> onLongClick;

    public ArticleListAdapter(@NonNull Consumer<Article> onClick) { this(onClick, null); }
    public ArticleListAdapter(@NonNull Consumer<Article> onClick, @Nullable Consumer<Article> onLongClick) {
        super(DIFF); this.onClick = onClick; this.onLongClick = onLongClick;
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemArticleCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }
    @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.bind(getItem(pos)); }

    final class VH extends RecyclerView.ViewHolder {
        private final ItemArticleCardBinding b;
        VH(ItemArticleCardBinding b) { super(b.getRoot()); this.b = b; }
        void bind(Article item) {
            b.tvArticleTitle.setText(item.title);
            b.tvArticleChapter.setText(item.chapter);
            b.tvArticleChapter.setVisibility(!item.chapter.isBlank() ? View.VISIBLE : View.GONE);
            b.tvArticleAuthor.setText(item.author);
            b.tvArticleTime.setText(item.time);
            b.cardArticleRoot.setOnClickListener(v -> onClick.accept(item));
            b.cardArticleRoot.setOnLongClickListener(v -> {
                if (onLongClick != null) { onLongClick.accept(item); return true; }
                return false;
            });
        }
    }
}
