package com.playhm.android.feature.official;

import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.model.WxChapter;
import com.playhm.android.core.ui.adapter.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.navigation.PlayHmNavigator;
import com.playhm.android.core.ui.view.PageStateController;
import com.playhm.android.feature.official.databinding.FragmentOfficialBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;

@AndroidEntryPoint
public class OfficialFragment extends Fragment {
    private FragmentOfficialBinding binding;
    private OfficialViewModel viewModel;

    @NonNull @Override public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle s) {
        binding = FragmentOfficialBinding.inflate(inf, c, false); return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle s) {
        super.onViewCreated(view, s);
        viewModel = new ViewModelProvider(this).get(OfficialViewModel.class);
        PageStateController stateCtrl = new PageStateController(binding.stateOfficial);
        PillTabsAdapter tabs = new PillTabsAdapter(o -> viewModel.selectAccount(o.id));
        binding.rvOfficialTabs.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvOfficialTabs.setAdapter(tabs);
        ArticleListAdapter list = new ArticleListAdapter(a -> {
            viewModel.onArticleClicked(a);
            PlayHmNavigator nav = PlayHmNavigator.find(requireContext());
            if (nav != null) nav.openArticleDetail(a.link, a.title);
        });
        ListFooterAdapter footer = new ListFooterAdapter();
        if (getResources().getConfiguration().screenWidthDp >= 840) {
            GridLayoutManager gm = new GridLayoutManager(requireContext(), 2);
            gm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() { @Override public int getSpanSize(int p) { return p >= list.getItemCount() ? 2 : 1; } });
            binding.rvOfficialArticles.setLayoutManager(gm);
        } else binding.rvOfficialArticles.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvOfficialArticles.setAdapter(new ConcatAdapter(list, footer));
        UiExtensions.attachInfiniteScrollListener(binding.rvOfficialArticles, viewModel::loadMore);
        binding.swipeOfficial.setColorSchemeColors(PlayHmThemeManager.resolveAttrColor(requireContext(), com.playhm.android.core.designsystem.R.attr.palAccent));
        binding.swipeOfficial.setOnRefreshListener(viewModel::refresh);

        UiExtensions.observe(getViewLifecycleOwner(), viewModel.uiState, st -> {
            binding.rvOfficialTabs.setVisibility(!st.chapters.isEmpty() ? View.VISIBLE : View.GONE);
            List<PillTabOption> opts = new ArrayList<>();
            for (WxChapter c : st.chapters) opts.add(new PillTabOption(c.id, c.name));
            tabs.submitList(opts); tabs.setSelectedId(st.selectedAccountId);
            binding.swipeOfficial.setRefreshing(st.isRefreshing); list.submitList(st.articles);
            footer.setState(st.articles.isEmpty() ? ListFooterState.HIDDEN : (st.isLoadingMore ? ListFooterState.LOADING : (!st.hasMore ? ListFooterState.NO_MORE : ListFooterState.HIDDEN)));
            if (st.isLoading && st.articles.isEmpty()) { binding.rvOfficialArticles.setVisibility(View.GONE); stateCtrl.showLoading(); }
            else if (st.error != null && st.articles.isEmpty()) { binding.rvOfficialArticles.setVisibility(View.GONE); stateCtrl.showError(st.error, viewModel::retry); }
            else if (!st.isLoading && st.articles.isEmpty()) { binding.rvOfficialArticles.setVisibility(View.GONE); stateCtrl.showEmpty(); }
            else { binding.rvOfficialArticles.setVisibility(View.VISIBLE); stateCtrl.hide(); }
        });
        UiExtensions.observeEvents(getViewLifecycleOwner(), viewModel.errors, e -> UiExtensions.showToast(this, UiExtensions.toFriendlyMessage(e, requireContext())));
    }
    @Override public void onDestroyView() { binding.rvOfficialTabs.setAdapter(null); binding.rvOfficialArticles.setAdapter(null); binding = null; super.onDestroyView(); }
}
