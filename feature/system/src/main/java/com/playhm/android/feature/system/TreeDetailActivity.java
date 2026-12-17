package com.playhm.android.feature.system;

import android.content.*;
import android.os.Bundle;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.ui.adapter.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.view.PageStateController;
import com.playhm.android.feature.system.databinding.ActivityTreeDetailBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;
import javax.inject.Inject;

@AndroidEntryPoint
public class TreeDetailActivity extends AppCompatActivity {
    public static final String EXTRA_CID = "extra_cid";
    public static final String EXTRA_NAME = "extra_name";
    public interface ArticleOpener { void open(@NonNull Context context, @NonNull String url, @NonNull String title); }
    @Nullable public static volatile ArticleOpener articleOpener;

    @NonNull public static Intent createIntent(@NonNull Context c, long cid, @NonNull String name) {
        return new Intent(c, TreeDetailActivity.class).putExtra(EXTRA_CID, cid).putExtra(EXTRA_NAME, name);
    }

    @Inject SettingsRepository settingsRepository;
    private ActivityTreeDetailBinding binding;
    private TreeDetailViewModel viewModel;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this); super.onCreate(savedInstanceState);
        UserSettings settings = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(settings.skin), true);
        binding = ActivityTreeDetailBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        binding.skinDecorTreeDetail.setSkin(settings.skin);
        viewModel = new ViewModelProvider(this).get(TreeDetailViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(binding.layoutTreeDetailRoot, (v, ins) -> {
            Insets b = ins.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), b.top, v.getPaddingRight(), b.bottom); return ins;
        });
        binding.btnTreeBack.setOnClickListener(v -> finish());
        PillTabsAdapter tabs = new PillTabsAdapter(o -> viewModel.selectSection(o.id));
        binding.rvTreeSubTabs.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvTreeSubTabs.setAdapter(tabs);
        PageStateController stateCtrl = new PageStateController(binding.stateTreeDetail);
        ArticleListAdapter list = new ArticleListAdapter(a -> {
            viewModel.onArticleClicked(a);
            if (articleOpener != null) articleOpener.open(this, a.link, a.title);
        });
        ListFooterAdapter footer = new ListFooterAdapter();
        binding.rvTreeDetailArticles.setLayoutManager(new LinearLayoutManager(this));
        binding.rvTreeDetailArticles.setAdapter(new ConcatAdapter(list, footer));
        UiExtensions.attachInfiniteScrollListener(binding.rvTreeDetailArticles, viewModel::loadMore);
        binding.swipeTreeDetail.setColorSchemeColors(PlayHmThemeManager.resolveAttrColor(this, com.playhm.android.core.designsystem.R.attr.palAccent));
        binding.swipeTreeDetail.setOnRefreshListener(viewModel::refreshCurrentSection);

        UiExtensions.observe(this, viewModel.uiState, st -> {
            String title = !st.chapterTitle.isBlank() ? st.chapterTitle : (getIntent().getStringExtra(EXTRA_NAME) != null ? getIntent().getStringExtra(EXTRA_NAME) : "");
            binding.tvTreeDetailTitle.setText(!title.isBlank() ? title : getString(com.playhm.android.core.designsystem.R.string.tab_system));
            binding.rvTreeSubTabs.setVisibility(!st.sections.isEmpty() ? View.VISIBLE : View.GONE);
            List<PillTabOption> opts = new ArrayList<>();
            for (TreeSection sec : st.sections) opts.add(new PillTabOption(sec.id, sec.name));
            tabs.submitList(opts); tabs.setSelectedId(st.selectedCid);
            binding.swipeTreeDetail.setVisibility(!st.noSubSections ? View.VISIBLE : View.GONE);
            binding.swipeTreeDetail.setRefreshing(st.isRefreshing); list.submitList(st.articles);
            footer.setState(st.articles.isEmpty() ? ListFooterState.HIDDEN : (st.isLoadingMore ? ListFooterState.LOADING : (!st.hasMore ? ListFooterState.NO_MORE : ListFooterState.HIDDEN)));
            if (st.noSubSections) { binding.rvTreeDetailArticles.setVisibility(View.GONE); stateCtrl.showEmpty(getString(com.playhm.android.core.designsystem.R.string.system_no_sections)); }
            else if (st.isLoading && st.articles.isEmpty()) { binding.rvTreeDetailArticles.setVisibility(View.GONE); stateCtrl.showLoading(); }
            else if (st.error != null && st.articles.isEmpty()) { binding.rvTreeDetailArticles.setVisibility(View.GONE); stateCtrl.showError(st.error, viewModel::refreshCurrentSection); }
            else if (!st.isLoading && st.articles.isEmpty()) { binding.rvTreeDetailArticles.setVisibility(View.GONE); stateCtrl.showEmpty(); }
            else { binding.rvTreeDetailArticles.setVisibility(View.VISIBLE); stateCtrl.hide(); }
        });
    }
}
