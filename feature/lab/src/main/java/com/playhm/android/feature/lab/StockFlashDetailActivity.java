package com.playhm.android.feature.lab;

import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.feature.lab.databinding.ActivityStockFlashDetailBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.*;
import javax.inject.Inject;

@AndroidEntryPoint
public class StockFlashDetailActivity extends AppCompatActivity {
    public static final String EXTRA_ID="extra_flash_id", EXTRA_TITLE="extra_flash_title", EXTRA_CONTENT="extra_flash_content",
        EXTRA_TIME="extra_flash_time", EXTRA_SOURCE="extra_flash_source", EXTRA_DOC_URL="extra_flash_doc_url", EXTRA_TAGS="extra_flash_tags", EXTRA_IMPORTANT="extra_flash_important";

    @NonNull public static Intent createIntent(@NonNull Context c, @NonNull StockFlashItem it) {
        return new Intent(c, StockFlashDetailActivity.class).putExtra(EXTRA_ID, it.id).putExtra(EXTRA_TITLE, it.title)
            .putExtra(EXTRA_CONTENT, it.content).putExtra(EXTRA_TIME, it.publishTime).putExtra(EXTRA_SOURCE, it.source)
            .putExtra(EXTRA_DOC_URL, it.docUrl).putStringArrayListExtra(EXTRA_TAGS, new ArrayList<>(it.tags)).putExtra(EXTRA_IMPORTANT, it.important);
    }

    @Inject SettingsRepository settingsRepository;
    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        ActivityStockFlashDetailBinding b = ActivityStockFlashDetailBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorFlashDetail.setSkin(st.skin);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutFlashDetailRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        String title = getIntent().getStringExtra(EXTRA_TITLE) != null ? getIntent().getStringExtra(EXTRA_TITLE) : "";
        String content = getIntent().getStringExtra(EXTRA_CONTENT) != null ? getIntent().getStringExtra(EXTRA_CONTENT) : "";
        String time = getIntent().getStringExtra(EXTRA_TIME) != null ? getIntent().getStringExtra(EXTRA_TIME) : "";
        String source = getIntent().getStringExtra(EXTRA_SOURCE) != null ? getIntent().getStringExtra(EXTRA_SOURCE) : "";
        String docUrl = getIntent().getStringExtra(EXTRA_DOC_URL) != null ? getIntent().getStringExtra(EXTRA_DOC_URL) : "";
        List<String> rawTags = getIntent().getStringArrayListExtra(EXTRA_TAGS) != null ? getIntent().getStringArrayListExtra(EXTRA_TAGS) : Collections.emptyList();
        boolean imp = getIntent().getBooleanExtra(EXTRA_IMPORTANT, false);

        b.btnFlashDetailBack.setOnClickListener(v -> finish());
        b.tvDetailSourceBadge.setText(!source.isBlank() ? source : getString(R.string.lab_stock_flash_title));
        b.tvDetailPublishTime.setText(time); b.tvDetailPublishTime.setVisibility(!time.isBlank() ? View.VISIBLE : View.GONE);
        b.tvDetailTitle.setText(!title.isBlank() ? title : getString(R.string.stock_flash_detail_title));
        if (imp) b.tvDetailTitle.setTextColor(PlayHmThemeManager.resolveAttrColor(this, R.attr.palAccent));
        b.tvDetailContent.setText(!content.isBlank() ? content : title);
        b.containerDetailTags.removeAllViews();
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        if (imp) tags.add(getString(R.string.stock_flash_focus_tag));
        for (String t : rawTags) if (!t.isBlank() && tags.size() < 4) tags.add(t);
        b.containerDetailTags.setVisibility(!tags.isEmpty() ? View.VISIBLE : View.GONE);
        int ts = PlayHmThemeManager.resolveAttrColor(this, R.attr.palTextSecondary), i = 0;
        for (String t : tags) {
            TextView tv = new TextView(this); tv.setText("# " + t); tv.setTextSize(11); tv.setTextColor(ts);
            tv.setBackgroundResource(R.drawable.bg_pill_unselected); tv.setPadding(UiExtensions.dp(this, 10), UiExtensions.dp(this, 4), UiExtensions.dp(this, 10), UiExtensions.dp(this, 4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i++ > 0) lp.setMarginStart(UiExtensions.dp(this, 8)); tv.setLayoutParams(lp); b.containerDetailTags.addView(tv);
        }
        b.btnFlashCopy.setOnClickListener(v -> {
            StringBuilder sb = new StringBuilder();
            if (!title.isBlank()) sb.append("【").append(title).append("】\n");
            if (!time.isBlank()) sb.append(time).append(" · ").append(source).append("\n\n");
            sb.append(!content.isBlank() ? content : title);
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("stock_flash", sb.toString()));
            Toast.makeText(this, R.string.stock_flash_copied, Toast.LENGTH_SHORT).show();
        });
        boolean okUrl = docUrl.startsWith("https://") || docUrl.startsWith("http://");
        b.btnDetailOpenSource.setVisibility(okUrl ? View.VISIBLE : View.GONE);
        if (okUrl) b.btnDetailOpenSource.setOnClickListener(v -> UiExtensions.openExternalBrowser(this, docUrl));
    }
}
