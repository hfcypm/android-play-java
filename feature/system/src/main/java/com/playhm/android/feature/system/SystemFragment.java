package com.playhm.android.feature.system;

import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.model.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.core.ui.navigation.PlayHmNavigator;
import com.playhm.android.core.ui.view.PageStateController;
import com.playhm.android.feature.system.databinding.*;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@AndroidEntryPoint
public class SystemFragment extends Fragment {
    private FragmentSystemBinding binding;
    private SystemViewModel viewModel;

    @NonNull @Override public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle s) {
        binding = FragmentSystemBinding.inflate(inf, c, false); return binding.getRoot();
    }
    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle s) {
        super.onViewCreated(view, s);
        viewModel = new ViewModelProvider(this).get(SystemViewModel.class);
        PageStateController stateCtrl = new PageStateController(binding.stateSystem);
        ChapterAdapter adapter = new ChapterAdapter(ch -> {
            PlayHmNavigator nav = PlayHmNavigator.find(requireContext());
            if (nav != null) nav.openTreeDetail(ch.id, ch.name);
        });
        binding.rvSystemTree.setLayoutManager(new GridLayoutManager(requireContext(), getResources().getConfiguration().screenWidthDp >= 840 ? 3 : 2));
        binding.rvSystemTree.setAdapter(adapter);
        binding.swipeSystem.setColorSchemeColors(PlayHmThemeManager.resolveAttrColor(requireContext(), com.playhm.android.core.designsystem.R.attr.palAccent));
        binding.swipeSystem.setOnRefreshListener(() -> viewModel.loadTree(true));
        UiExtensions.observe(getViewLifecycleOwner(), viewModel.uiState, st -> {
            binding.swipeSystem.setRefreshing(st.isRefreshing); adapter.submitList(st.chapters);
            if (st.isLoading && st.chapters.isEmpty()) { binding.rvSystemTree.setVisibility(View.GONE); stateCtrl.showLoading(); }
            else if (st.error != null && st.chapters.isEmpty()) { binding.rvSystemTree.setVisibility(View.GONE); stateCtrl.showError(st.error, () -> viewModel.loadTree(true)); }
            else if (!st.isLoading && st.chapters.isEmpty()) { binding.rvSystemTree.setVisibility(View.GONE); stateCtrl.showEmpty(); }
            else { binding.rvSystemTree.setVisibility(View.VISIBLE); stateCtrl.hide(); }
        });
    }
    @Override public void onDestroyView() { binding.rvSystemTree.setAdapter(null); binding = null; super.onDestroyView(); }

    private static final class ChapterAdapter extends ListAdapter<TreeChapter, ChapterAdapter.VH> {
        private static final DiffUtil.ItemCallback<TreeChapter> DIFF = new DiffUtil.ItemCallback<>() {
            @Override public boolean areItemsTheSame(@NonNull TreeChapter a, @NonNull TreeChapter b) { return a.id == b.id; }
            @Override public boolean areContentsTheSame(@NonNull TreeChapter a, @NonNull TreeChapter b) { return a.equals(b); }
        };
        private final Consumer<TreeChapter> onClick;
        ChapterAdapter(Consumer<TreeChapter> onClick) { super(DIFF); this.onClick = onClick; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            return new VH(ItemTreeSectionBinding.inflate(LayoutInflater.from(p.getContext()), p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            TreeChapter ch = getItem(pos);
            h.b.tvSectionTitle.setText(ch.name);
            h.b.tvSectionCount.setText(Integer.toString(ch.sections.size()));
            String sum = ch.sections.stream().map(x -> x.name).collect(Collectors.joining(" · "));
            h.b.tvSectionChildrenSummary.setText(sum);
            h.b.tvSectionChildrenSummary.setVisibility(!sum.isBlank() ? View.VISIBLE : View.GONE);
            h.b.cardTreeChapterRoot.setOnClickListener(v -> onClick.accept(ch));
        }
        static final class VH extends RecyclerView.ViewHolder { final ItemTreeSectionBinding b; VH(ItemTreeSectionBinding b) { super(b.getRoot()); this.b = b; } }
    }
}
