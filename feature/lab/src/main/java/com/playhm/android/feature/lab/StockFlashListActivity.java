package com.playhm.android.feature.lab;

import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.ui.adapter.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.view.PageStateController;
import com.playhm.android.feature.lab.databinding.*;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.function.Consumer;
import javax.inject.Inject;

@AndroidEntryPoint
public class StockFlashListActivity extends AppCompatActivity {
    @Nullable public static volatile Consumer<Context> stockSearchOpener;
    @NonNull public static Intent createIntent(@NonNull Context c) { return new Intent(c, StockFlashListActivity.class); }

    @Inject SettingsRepository settingsRepository;
    private ActivityStockFlashListBinding b;
    private PageStockFlashFeedBinding pb;
    private StockFlashViewModel vm;

    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        b = ActivityStockFlashListBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorStockFlash.setSkin(st.skin);
        vm = new ViewModelProvider(this).get(StockFlashViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutStockFlashRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        pb = PageStockFlashFeedBinding.inflate(getLayoutInflater());
        b.btnFlashBack.setOnClickListener(v -> finish());
        b.btnFlashStockSearch.setOnClickListener(v -> {
            if (stockSearchOpener != null) stockSearchOpener.accept(this);
            else Toast.makeText(this, R.string.market_entry_unavailable, Toast.LENGTH_SHORT).show();
        });
        b.btnFlashRefresh.setOnClickListener(v -> vm.refresh());
        b.containerStockFlashContent.removeAllViews();
        b.containerStockFlashContent.addView(pb.getRoot(), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        PageStateController sc = new PageStateController(pb.stateStockFlash);
        FlashAdapter adapter = new FlashAdapter(it -> startActivity(StockFlashDetailActivity.createIntent(this, it)));
        ListFooterAdapter footer = new ListFooterAdapter();
        if (getResources().getConfiguration().screenWidthDp >= 840) {
            GridLayoutManager gm = new GridLayoutManager(this, 2);
            gm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() { @Override public int getSpanSize(int p) { return p >= adapter.getItemCount() ? 2 : 1; } });
            pb.rvStockFlash.setLayoutManager(gm);
        } else pb.rvStockFlash.setLayoutManager(new LinearLayoutManager(this));
        pb.rvStockFlash.setAdapter(new ConcatAdapter(adapter, footer));
        UiExtensions.attachInfiniteScrollListener(pb.rvStockFlash, 5, vm::loadMore);
        pb.swipeStockFlash.setColorSchemeColors(PlayHmThemeManager.resolveAttrColor(this, R.attr.palAccent));
        pb.swipeStockFlash.setOnRefreshListener(vm::refresh);

        UiExtensions.observe(this, vm.uiState, u -> {
            pb.swipeStockFlash.setRefreshing(u.isRefreshing); adapter.submitList(u.items);
            String cl = getString(R.string.stock_flash_loaded_count, u.items.size());
            pb.tvFlashMetaStats.setText(!u.activeSource.isBlank() ? u.activeSource + " · " + cl : cl);
            footer.setState(u.items.isEmpty() ? ListFooterState.HIDDEN : (u.isLoadingMore ? ListFooterState.LOADING : (!u.hasMore ? ListFooterState.NO_MORE : ListFooterState.HIDDEN)));
            if (u.isInitialLoading && u.items.isEmpty()) { pb.rvStockFlash.setVisibility(View.GONE); sc.showLoading(); }
            else if (u.error != null && u.items.isEmpty()) { pb.rvStockFlash.setVisibility(View.GONE); sc.showError(u.error, () -> vm.loadInitial(false)); }
            else if (!u.isInitialLoading && u.items.isEmpty()) { pb.rvStockFlash.setVisibility(View.GONE); sc.showEmpty(); }
            else { pb.rvStockFlash.setVisibility(View.VISIBLE); sc.hide(); }
        });
        UiExtensions.observeEvents(this, vm.errors, e -> Toast.makeText(this, UiExtensions.toFriendlyMessage(e, this), Toast.LENGTH_SHORT).show());
    }

    private static final class FlashAdapter extends ListAdapter<StockFlashItem, FlashAdapter.VH> {
        private static final DiffUtil.ItemCallback<StockFlashItem> DIFF = new DiffUtil.ItemCallback<>() {
            @Override public boolean areItemsTheSame(@NonNull StockFlashItem a, @NonNull StockFlashItem b) { return a.id.equals(b.id); }
            @Override public boolean areContentsTheSame(@NonNull StockFlashItem a, @NonNull StockFlashItem b) { return a.equals(b); }
        };
        private final Consumer<StockFlashItem> onClick;
        FlashAdapter(Consumer<StockFlashItem> onClick) { super(DIFF); this.onClick = onClick; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            return new VH(ItemStockFlashCardBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            StockFlashItem it = getItem(pos); Context c = h.b.getRoot().getContext();
            int ac = PlayHmThemeManager.resolveAttrColor(c, R.attr.palAccent), tp = PlayHmThemeManager.resolveAttrColor(c, R.attr.palTextPrimary), tt = PlayHmThemeManager.resolveAttrColor(c, R.attr.palTextTertiary);
            GradientDrawable dot = new GradientDrawable(); dot.setShape(GradientDrawable.OVAL); dot.setColor(it.important ? ac : tt); h.b.viewTimelineDot.setBackground(dot);
            String tr = it.publishTime.trim(); h.b.tvFlashTime.setText(tr.length() >= 19 && tr.charAt(10) == ' ' ? tr.substring(5, 19) : (!tr.isBlank() ? tr : "--:--"));
            h.b.tvFlashFocusBadge.setVisibility(it.important ? View.VISIBLE : View.GONE);
            String tag = !it.tags.isEmpty() ? it.tags.get(0) : ""; h.b.tvFlashPrimaryTag.setVisibility(!tag.isBlank() ? View.VISIBLE : View.GONE); h.b.tvFlashPrimaryTag.setText(tag);
            h.b.tvFlashSource.setText(it.source); h.b.tvFlashTitle.setText(it.title); h.b.tvFlashTitle.setTextColor(it.important ? ac : tp);
            String sum = it.content.replace('\n', ' ').trim(); h.b.tvFlashSummary.setText(sum); h.b.tvFlashSummary.setVisibility(!sum.isBlank() && !sum.equals(it.title) ? View.VISIBLE : View.GONE);
            h.b.cardFlashItemRoot.setOnClickListener(v -> onClick.accept(it));
        }
        static final class VH extends RecyclerView.ViewHolder { final ItemStockFlashCardBinding b; VH(ItemStockFlashCardBinding b) { super(b.getRoot()); this.b = b; } }
    }
}
