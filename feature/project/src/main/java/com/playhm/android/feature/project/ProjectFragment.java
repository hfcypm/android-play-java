package com.playhm.android.feature.project;

import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.model.ProjectTab;
import com.playhm.android.core.ui.adapter.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.navigation.PlayHmNavigator;
import com.playhm.android.core.ui.view.PageStateController;
import com.playhm.android.feature.project.databinding.FragmentProjectBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;

@AndroidEntryPoint
public class ProjectFragment extends Fragment {
    private FragmentProjectBinding binding;
    private ProjectViewModel viewModel;

    @NonNull @Override public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle s) {
        binding = FragmentProjectBinding.inflate(inf, c, false); return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle s) {
        super.onViewCreated(view, s);
        viewModel = new ViewModelProvider(this).get(ProjectViewModel.class);
        PageStateController stateCtrl = new PageStateController(binding.stateProject);
        PillTabsAdapter tabs = new PillTabsAdapter(o -> viewModel.selectTab(o.id));
        binding.rvProjectTabs.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvProjectTabs.setAdapter(tabs);
        ProjectListAdapter list = new ProjectListAdapter(it -> {
            viewModel.onProjectClicked(it);
            PlayHmNavigator nav = PlayHmNavigator.find(requireContext());
            if (nav != null) nav.openArticleDetail(it.link, it.title);
        });
        ListFooterAdapter footer = new ListFooterAdapter();
        if (getResources().getConfiguration().screenWidthDp >= 840) {
            GridLayoutManager gm = new GridLayoutManager(requireContext(), 2);
            gm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() { @Override public int getSpanSize(int p) { return p >= list.getItemCount() ? 2 : 1; } });
            binding.rvProjectList.setLayoutManager(gm);
        } else binding.rvProjectList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvProjectList.setAdapter(new ConcatAdapter(list, footer));
        UiExtensions.attachInfiniteScrollListener(binding.rvProjectList, viewModel::loadMore);
        binding.swipeProject.setColorSchemeColors(PlayHmThemeManager.resolveAttrColor(requireContext(), com.playhm.android.core.designsystem.R.attr.palAccent));
        binding.swipeProject.setOnRefreshListener(viewModel::refresh);

        UiExtensions.observe(getViewLifecycleOwner(), viewModel.uiState, st -> {
            binding.rvProjectTabs.setVisibility(!st.tabs.isEmpty() ? View.VISIBLE : View.GONE);
            List<PillTabOption> opts = new ArrayList<>();
            for (ProjectTab t : st.tabs) opts.add(new PillTabOption(t.id, t.name));
            tabs.submitList(opts); tabs.setSelectedId(st.selectedCid);
            binding.swipeProject.setRefreshing(st.isRefreshing); list.submitList(st.projects);
            footer.setState(st.projects.isEmpty() ? ListFooterState.HIDDEN : (st.isLoadingMore ? ListFooterState.LOADING : (!st.hasMore ? ListFooterState.NO_MORE : ListFooterState.HIDDEN)));
            if (st.isLoading && st.projects.isEmpty()) { binding.rvProjectList.setVisibility(View.GONE); stateCtrl.showLoading(); }
            else if (st.error != null && st.projects.isEmpty()) { binding.rvProjectList.setVisibility(View.GONE); stateCtrl.showError(st.error, viewModel::retry); }
            else if (!st.isLoading && st.projects.isEmpty()) { binding.rvProjectList.setVisibility(View.GONE); stateCtrl.showEmpty(); }
            else { binding.rvProjectList.setVisibility(View.VISIBLE); stateCtrl.hide(); }
        });
        UiExtensions.observeEvents(getViewLifecycleOwner(), viewModel.errors, e -> UiExtensions.showToast(this, UiExtensions.toFriendlyMessage(e, requireContext())));
    }
    @Override public void onDestroyView() { binding.rvProjectTabs.setAdapter(null); binding.rvProjectList.setAdapter(null); binding = null; super.onDestroyView(); }
}
