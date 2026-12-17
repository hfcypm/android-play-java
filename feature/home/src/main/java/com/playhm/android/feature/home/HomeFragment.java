package com.playhm.android.feature.home;

import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.model.Banner;
import com.playhm.android.core.ui.adapter.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.navigation.PlayHmNavigator;
import com.playhm.android.core.ui.view.*;
import com.playhm.android.feature.home.databinding.FragmentHomeBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;
import java.util.function.Consumer;

@AndroidEntryPoint
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;

    @NonNull @Override public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle s) {
        binding = FragmentHomeBinding.inflate(inf, c, false); return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle s) {
        super.onViewCreated(view, s);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        PageStateController stateCtrl = new PageStateController(binding.stateHome);
        BannerHeaderAdapter bannerAdapter = new BannerHeaderAdapter(b -> {
            if (!b.link.isBlank()) {
                viewModel.onBannerClicked(b);
                PlayHmNavigator nav = PlayHmNavigator.find(requireContext());
                if (nav != null) nav.openArticleDetail(b.link, b.title);
            }
        });
        ArticleListAdapter articleAdapter = new ArticleListAdapter(
            a -> {
                viewModel.onArticleClicked(a);
                PlayHmNavigator nav = PlayHmNavigator.find(requireContext());
                if (nav != null) nav.openArticleDetail(a.link, a.title);
            },
            a -> ConfirmDialogHelper.show(requireContext(),
                getString(a.collect ? com.playhm.android.core.designsystem.R.string.mine_uncollect_title : com.playhm.android.core.designsystem.R.string.mine_tab_collect),
                a.title, () -> viewModel.toggleCollect(a))
        );
        ListFooterAdapter footerAdapter = new ListFooterAdapter();
        if (getResources().getConfiguration().screenWidthDp >= 840) {
            GridLayoutManager gm = new GridLayoutManager(requireContext(), 2);
            gm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
                @Override public int getSpanSize(int pos) {
                    int bc = bannerAdapter.getItemCount(), ac = articleAdapter.getItemCount();
                    return (pos < bc || pos >= bc + ac) ? 2 : 1;
                }
            });
            binding.rvHomeFeed.setLayoutManager(gm);
        } else binding.rvHomeFeed.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHomeFeed.setAdapter(new ConcatAdapter(bannerAdapter, articleAdapter, footerAdapter));
        UiExtensions.attachInfiniteScrollListener(binding.rvHomeFeed, viewModel::loadMore);
        binding.swipeHome.setColorSchemeColors(PlayHmThemeManager.resolveAttrColor(requireContext(), com.playhm.android.core.designsystem.R.attr.palAccent));
        binding.swipeHome.setOnRefreshListener(viewModel::refresh);

        UiExtensions.observe(getViewLifecycleOwner(), viewModel.uiState, st -> {
            binding.swipeHome.setRefreshing(st.isRefreshing);
            bannerAdapter.setBanners(st.banners);
            articleAdapter.submitList(st.articles);
            footerAdapter.setState(st.articles.isEmpty() ? ListFooterState.HIDDEN : (st.isLoadingMore ? ListFooterState.LOADING : (!st.hasMore ? ListFooterState.NO_MORE : ListFooterState.HIDDEN)));
            if (st.isInitialLoading && st.articles.isEmpty()) { binding.rvHomeFeed.setVisibility(View.GONE); stateCtrl.showLoading(); }
            else if (st.error != null && st.articles.isEmpty()) { binding.rvHomeFeed.setVisibility(View.GONE); stateCtrl.showError(st.error, () -> viewModel.loadInitial(true)); }
            else if (!st.isInitialLoading && st.articles.isEmpty()) { binding.rvHomeFeed.setVisibility(View.GONE); stateCtrl.showEmpty(); }
            else { binding.rvHomeFeed.setVisibility(View.VISIBLE); stateCtrl.hide(); }
        });
        UiExtensions.observeEvents(getViewLifecycleOwner(), viewModel.events, ev -> {
            if (ev instanceof HomeUiEvent.ShowMessage m) {
                UiExtensions.showToast(this, m.successRes != null ? getString(m.successRes) : UiExtensions.toFriendlyMessage(m.error, requireContext()));
            } else if (ev instanceof HomeUiEvent.RequireLogin) {
                PlayHmNavigator nav = PlayHmNavigator.find(requireContext());
                if (nav != null) nav.openLogin();
            }
        });
    }

    @Override public void onDestroyView() { binding.rvHomeFeed.setAdapter(null); binding = null; super.onDestroyView(); }

    private static final class BannerHeaderAdapter extends RecyclerView.Adapter<BannerHeaderAdapter.VH> {
        private final Consumer<Banner> onClick;
        private List<Banner> banners = Collections.emptyList();
        BannerHeaderAdapter(Consumer<Banner> onClick) { this.onClick = onClick; }
        void setBanners(List<Banner> v) {
            if (banners.equals(v)) return;
            boolean was = !banners.isEmpty(), now = !v.isEmpty(); banners = v;
            if (!was && now) notifyItemInserted(0); else if (was && !now) notifyItemRemoved(0); else if (was && now) notifyItemChanged(0);
        }
        @Override public int getItemCount() { return banners.isEmpty() ? 0 : 1; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            BannerCarouselView v = new BannerCarouselView(p.getContext());
            v.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) { h.v.submitBanners(banners, onClick); }
        static final class VH extends RecyclerView.ViewHolder { final BannerCarouselView v; VH(BannerCarouselView v) { super(v); this.v = v; } }
    }
}
