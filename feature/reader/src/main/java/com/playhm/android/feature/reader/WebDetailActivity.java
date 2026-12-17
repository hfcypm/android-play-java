package com.playhm.android.feature.reader;

import android.annotation.SuppressLint;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.text.method.LinkMovementMethod;
import android.text.style.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import androidx.activity.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.playhm.android.core.common.url.UrlPolicy;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.reader.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.feature.reader.databinding.ActivityWebDetailBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.net.URI;
import java.util.*;
import javax.inject.Inject;

@AndroidEntryPoint
public class WebDetailActivity extends AppCompatActivity {
    public static final String EXTRA_URL = "extra_url", EXTRA_TITLE = "extra_title";
    private static final long BLOCKED_GUARD_MS = 8_000L;
    private static final int MENU_FONT_90 = 101, MENU_FONT_100 = 102, MENU_FONT_120 = 103, MENU_OPEN_EXTERNAL = 201;
    private static final Set<String> INLINE_TAGS = Set.of("span","strong","b","em","i","u","s","del","code","a","br");

    @NonNull public static Intent createIntent(@NonNull Context c, @NonNull String url, @NonNull String title) {
        return new Intent(c, WebDetailActivity.class).putExtra(EXTRA_URL, url).putExtra(EXTRA_TITLE, title);
    }

    @Inject SettingsRepository settingsRepository;
    private ActivityWebDetailBinding b;
    private WebDetailViewModel vm;
    private int renderedHash, renderedRatio = -1;
    @Nullable private String webUrl;
    private boolean webLoaded, readerLoading;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable blockedRun = () -> { if (!webLoaded && vm.uiState.getValue().displayMode == DetailDisplayMode.WEBVIEW) showBlocked(); };
    private final Runnable tickRun = new Runnable() {
        @Override public void run() {
            if (!readerLoading) return;
            if (b.pbWebLoading.getProgress() < 90) { b.pbWebLoading.setProgress(Math.min(90, b.pbWebLoading.getProgress() + 10)); handler.postDelayed(this, 200L); }
        }
    };
    private final Runnable hidePbRun = () -> { b.pbWebLoading.setVisibility(View.GONE); b.pbWebLoading.setProgress(0); };

    @Override protected void onCreate(@Nullable Bundle s) {
        EdgeToEdge.enable(this); super.onCreate(s);
        UserSettings st = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(st.skin), true);
        b = ActivityWebDetailBinding.inflate(getLayoutInflater()); setContentView(b.getRoot());
        b.skinDecorReader.setSkin(st.skin);
        vm = new ViewModelProvider(this).get(WebDetailViewModel.class);
        ViewCompat.setOnApplyWindowInsetsListener(b.layoutWebDetailRoot, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), i.top, v.getPaddingRight(), i.bottom); return ins;
        });
        configureWebView();
        b.btnWebBack.setOnClickListener(v -> finish());
        b.btnReaderToggle.setOnClickListener(v -> vm.toggleReaderAndWebView());
        b.btnWebReload.setOnClickListener(v -> {
            if (vm.uiState.getValue().displayMode == DetailDisplayMode.WEBVIEW) {
                b.layoutWebFallbackCard.setVisibility(View.GONE); webLoaded = false; scheduleBlocked(); b.webViewFallback.reload();
            } else vm.extractArticle(true);
        });
        b.btnWebMenu.setOnClickListener(this::showMenu);
        b.btnReaderOpenExternal.setOnClickListener(v -> UiExtensions.openExternalBrowser(this, vm.uiState.getValue().url));
        b.btnFallbackOpenExternal.setOnClickListener(v -> UiExtensions.openExternalBrowser(this, vm.uiState.getValue().url));
        b.scrollReaderContent.setOnScrollChangeListener((androidx.core.widget.NestedScrollView.OnScrollChangeListener) (v, sx, sy, osx, osy) -> {
            View ch = b.scrollReaderContent.getChildAt(0);
            if (ch != null) b.scrollBarReader.updateScroll(sy, ch.getHeight(), v.getHeight());
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (b.webViewFallback.getVisibility() == View.VISIBLE && b.webViewFallback.canGoBack()) b.webViewFallback.goBack();
                else finish();
            }
        });
        UiExtensions.observe(this, vm.uiState, this::render);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebView() {
        WebSettings ws = b.webViewFallback.getSettings();
        ws.setJavaScriptEnabled(true); ws.setDomStorageEnabled(true); ws.setLoadsImagesAutomatically(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        ws.setAllowFileAccess(false); ws.setAllowContentAccess(false); ws.setSupportMultipleWindows(false);
        b.webViewFallback.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) {
                b.pbWebLoading.setVisibility(p >= 1 && p <= 99 ? View.VISIBLE : View.GONE); b.pbWebLoading.setProgress(p);
                if (p >= 100) { webLoaded = true; handler.removeCallbacks(blockedRun); }
            }
        });
        b.webViewFallback.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return r != null && UrlPolicy.parseExternalUrl(r.getUrl().toString()) == null;
            }
            @Override public void onPageFinished(WebView v, String url) { webLoaded = true; handler.removeCallbacks(blockedRun); }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) { if (r != null && r.isForMainFrame()) showBlocked(); }
        });
    }

    private void showBlocked() {
        b.layoutWebFallbackCard.setVisibility(View.VISIBLE);
        b.tvWebFallbackHint.setText(getString(com.playhm.android.core.designsystem.R.string.web_detail_blocked_hint));
        b.btnFallbackOpenExternal.setVisibility(View.VISIBLE);
    }
    private void scheduleBlocked() { handler.removeCallbacks(blockedRun); handler.postDelayed(blockedRun, BLOCKED_GUARD_MS); }

    private void showMenu(View anchor) {
        ReaderFontRatio cur = vm.uiState.getValue().fontRatio;
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, MENU_FONT_90, 0, fmtOpt(com.playhm.android.core.designsystem.R.string.web_font_small, cur == ReaderFontRatio.SMALL));
        pm.getMenu().add(0, MENU_FONT_100, 1, fmtOpt(com.playhm.android.core.designsystem.R.string.web_font_normal, cur == ReaderFontRatio.MEDIUM));
        pm.getMenu().add(0, MENU_FONT_120, 2, fmtOpt(com.playhm.android.core.designsystem.R.string.web_font_large, cur == ReaderFontRatio.LARGE));
        pm.getMenu().add(1, MENU_OPEN_EXTERNAL, 3, getString(com.playhm.android.core.designsystem.R.string.web_open_external));
        pm.setOnMenuItemClickListener(it -> {
            if (it.getItemId() == MENU_FONT_90) vm.setFontRatio(ReaderFontRatio.SMALL);
            else if (it.getItemId() == MENU_FONT_100) vm.setFontRatio(ReaderFontRatio.MEDIUM);
            else if (it.getItemId() == MENU_FONT_120) vm.setFontRatio(ReaderFontRatio.LARGE);
            else if (it.getItemId() == MENU_OPEN_EXTERNAL) UiExtensions.openExternalBrowser(this, vm.uiState.getValue().url);
            return true;
        });
        pm.show();
    }
    private String fmtOpt(int res, boolean sel) { return (sel ? "✓ " : "") + getString(res); }

    private void render(WebDetailUiState st) {
        String title = !st.initialTitle.isBlank() ? st.initialTitle : getString(com.playhm.android.core.designsystem.R.string.web_detail_default_title);
        b.tvWebHeaderTitle.setText(title); b.tvWebHostname.setText(st.hostname);
        b.tvWebHostname.setVisibility(!st.hostname.isBlank() ? View.VISIBLE : View.GONE);
        b.btnReaderToggle.setVisibility(st.readerAvailable ? View.VISIBLE : View.GONE);
        b.btnReaderToggle.setText(st.displayMode == DetailDisplayMode.READER ? "Web" : "Reader");
        b.webViewFallback.getSettings().setTextZoom(st.fontRatio.ratio);
        switch (st.displayMode) {
            case LOADING -> {
                handler.removeCallbacks(blockedRun); handler.removeCallbacks(hidePbRun);
                if (!readerLoading) { readerLoading = true; b.pbWebLoading.setIndeterminate(false); b.pbWebLoading.setVisibility(View.VISIBLE); b.pbWebLoading.setProgress(10); handler.removeCallbacks(tickRun); handler.postDelayed(tickRun, 200L); }
                b.scrollReaderContent.setVisibility(View.GONE); b.webViewFallback.setVisibility(View.GONE); b.layoutWebFallbackCard.setVisibility(View.GONE); b.scrollBarReader.setVisibility(View.GONE);
            }
            case READER -> {
                handler.removeCallbacks(blockedRun); handler.removeCallbacks(tickRun);
                if (readerLoading) { readerLoading = false; b.pbWebLoading.setProgress(100); handler.removeCallbacks(hidePbRun); handler.postDelayed(hidePbRun, 400L); }
                b.scrollReaderContent.setVisibility(View.VISIBLE); b.webViewFallback.setVisibility(View.GONE); b.layoutWebFallbackCard.setVisibility(View.GONE);
                renderNodes(title, st.nodes, st.fontRatio.ratio);
            }
            case WEBVIEW -> {
                readerLoading = false; handler.removeCallbacks(tickRun); handler.removeCallbacks(hidePbRun);
                b.pbWebLoading.setIndeterminate(false); b.scrollReaderContent.setVisibility(View.GONE); b.scrollBarReader.setVisibility(View.GONE); b.webViewFallback.setVisibility(View.VISIBLE);
                if (!Objects.equals(webUrl, st.url) && !st.url.isBlank()) { webUrl = st.url; webLoaded = false; b.layoutWebFallbackCard.setVisibility(View.GONE); scheduleBlocked(); b.webViewFallback.loadUrl(st.url); }
            }
            case INVALID_URL -> {
                readerLoading = false; handler.removeCallbacks(blockedRun); handler.removeCallbacks(tickRun); handler.removeCallbacks(hidePbRun);
                b.pbWebLoading.setVisibility(View.GONE); b.scrollReaderContent.setVisibility(View.GONE); b.webViewFallback.setVisibility(View.GONE); b.scrollBarReader.setVisibility(View.GONE);
                b.layoutWebFallbackCard.setVisibility(View.VISIBLE); b.tvWebFallbackHint.setText(getString(com.playhm.android.core.designsystem.R.string.web_invalid_url)); b.btnFallbackOpenExternal.setVisibility(View.GONE);
            }
        }
    }

    private void renderNodes(String title, List<ReaderNode> nodes, int ratio) {
        int h = nodes.hashCode(); if (h == renderedHash && ratio == renderedRatio) return;
        renderedHash = h; renderedRatio = ratio; float sc = ratio / 100f;
        b.tvReaderTitle.setText(title); b.tvReaderTitle.setTextSize(20f * sc); b.tvReaderByline.setVisibility(View.GONE);
        b.layoutReaderBlocks.removeAllViews();
        for (ReaderNode n : nodes) renderNode(b.layoutReaderBlocks, n, sc);
    }

    @Nullable private static String safeUrl(@Nullable String v) {
        if (v == null || v.isBlank()) return null;
        URI u = UrlPolicy.parseExternalUrl(v); return u != null ? u.toASCIIString() : null;
    }
    private static boolean isInline(ReaderNode n) { return ReaderSanitizer.TEXT_TAG.equals(n.tag) || INLINE_TAGS.contains(n.tag); }
    private int dp(int v) { return UiExtensions.dp(this, v); }

    private void renderNode(LinearLayout c, ReaderNode n, float sc) {
        int tp = PlayHmThemeManager.resolveAttrColor(this, com.playhm.android.core.designsystem.R.attr.palTextPrimary);
        int ts = PlayHmThemeManager.resolveAttrColor(this, com.playhm.android.core.designsystem.R.attr.palTextSecondary);
        int ac = PlayHmThemeManager.resolveAttrColor(this, com.playhm.android.core.designsystem.R.attr.palAccent);
        int mu = PlayHmThemeManager.resolveAttrColor(this, com.playhm.android.core.designsystem.R.attr.palMuted);
        int bd = PlayHmThemeManager.resolveAttrColor(this, com.playhm.android.core.designsystem.R.attr.palCardBorder);
        if (ReaderSanitizer.TEXT_TAG.equals(n.tag)) {
            String v = n.text != null ? n.text.trim() : "";
            if (!v.isEmpty()) c.addView(mkTv(v, tp, 15.5f * sc, 0, 0));
            return;
        }
        if (!ReaderSanitizer.ALLOWED_TAGS.contains(n.tag)) return;
        List<ReaderNode> ch = n.children != null ? n.children : Collections.emptyList();
        switch (n.tag) {
            case "h1","h2","h3","h4","h5","h6" -> {
                float sz = switch (n.tag) { case "h1" -> 20f; case "h2" -> 18f; case "h3" -> 16.5f; default -> 15.5f; };
                TextView tv = mkTv(inline(ch, ac), tp, sz * sc, dp(14), dp(6)); tv.setTypeface(tv.getTypeface(), Typeface.BOLD); c.addView(tv);
            }
            case "p","figcaption" -> {
                CharSequence sp = inline(ch, ac);
                if (!sp.toString().isBlank()) {
                    boolean cap = "figcaption".equals(n.tag);
                    TextView tv = mkTv(sp, cap ? ts : tp, (cap ? 12.5f : 15.5f) * sc, 0, dp(10));
                    if (cap) tv.setGravity(Gravity.CENTER_HORIZONTAL);
                    c.addView(tv);
                }
                List<ReaderNode> imgs = new ArrayList<>(); collectImgs(ch, imgs);
                for (ReaderNode img : imgs) renderNode(c, img, sc);
            }
            case "pre" -> {
                String code = plain(n).stripTrailing();
                if (!code.isEmpty()) {
                    HorizontalScrollView hs = new HorizontalScrollView(this);
                    GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(dp(10)); gd.setColor(mu); gd.setStroke(dp(1), bd);
                    hs.setBackground(gd); hs.setPadding(dp(12), dp(10), dp(12), dp(10));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.topMargin = dp(6); lp.bottomMargin = dp(12); hs.setLayoutParams(lp);
                    TextView ct = new TextView(this); ct.setText(code); ct.setTypeface(Typeface.MONOSPACE); ct.setTextColor(tp); ct.setTextSize(12.5f * sc); ct.setTextIsSelectable(true);
                    hs.addView(ct); c.addView(hs);
                }
            }
            case "blockquote" -> {
                LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(12), dp(8), dp(10), dp(8));
                GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(dp(8)); gd.setColor(mu); box.setBackground(gd);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(4); lp.bottomMargin = dp(10); box.setLayoutParams(lp);
                for (ReaderNode x : ch) {
                    if (isInline(x)) { CharSequence sp = inline(List.of(x), ac); if (!sp.toString().isBlank()) box.addView(mkTv(sp, ts, 14.5f * sc, 0, 0)); }
                    else renderNode(box, x, sc);
                }
                c.addView(box);
            }
            case "ul","ol" -> {
                boolean ord = "ol".equals(n.tag); int idx = 1;
                for (ReaderNode li : ch) {
                    if (!"li".equals(li.tag)) continue;
                    LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = dp(6); row.setLayoutParams(lp);
                    TextView mk = new TextView(this); mk.setText(ord ? (idx++ + ". ") : "• "); mk.setTextColor(ac); mk.setTextSize(15f * sc);
                    TextView body = mkTv(inline(li.children != null ? li.children : Collections.emptyList(), ac), tp, 15f * sc, 0, 0);
                    body.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    row.addView(mk); row.addView(body); c.addView(row);
                }
            }
            case "img" -> {
                String src = safeUrl(n.attrs != null ? n.attrs.get("src") : null); if (src == null) return;
                ImageView iv = new ImageView(this); iv.setAdjustViewBounds(true); iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setContentDescription(n.attrs != null && n.attrs.get("alt") != null ? n.attrs.get("alt") : "");
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(8); lp.bottomMargin = dp(12); iv.setLayoutParams(lp);
                Glide.with(iv).load(src).transition(DrawableTransitionOptions.withCrossFade()).into(iv);
                c.addView(iv);
            }
            case "hr" -> {
                View v = new View(this); v.setBackgroundColor(bd);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
                lp.topMargin = dp(12); lp.bottomMargin = dp(12); v.setLayoutParams(lp); c.addView(v);
            }
            case "table" -> {
                HorizontalScrollView hs = new HorizontalScrollView(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(12); hs.setLayoutParams(lp);
                TableLayout tl = new TableLayout(this); List<ReaderNode> rows = new ArrayList<>(); collectRows(n, rows);
                for (ReaderNode trN : rows) {
                    TableRow tr = new TableRow(this);
                    if (trN.children != null) for (ReaderNode cell : trN.children) {
                        if (!"th".equals(cell.tag) && !"td".equals(cell.tag)) continue;
                        boolean hdr = "th".equals(cell.tag);
                        TextView tv = new TextView(this); tv.setText(plain(cell).trim()); tv.setPadding(dp(8), dp(6), dp(8), dp(6));
                        if (hdr) tv.setTypeface(tv.getTypeface(), Typeface.BOLD);
                        tv.setTextColor(hdr ? tp : ts); tv.setTextSize(13f * sc); tr.addView(tv);
                    }
                    tl.addView(tr);
                }
                hs.addView(tl); c.addView(hs);
            }
            case "div","section","article","figure" -> {
                if (ch.stream().allMatch(WebDetailActivity::isInline)) {
                    CharSequence sp = inline(ch, ac); if (!sp.toString().isBlank()) c.addView(mkTv(sp, tp, 15.5f * sc, 0, dp(8)));
                } else for (ReaderNode x : ch) renderNode(c, x, sc);
            }
            default -> {
                CharSequence sp = inline(List.of(n), ac); if (!sp.toString().isBlank()) c.addView(mkTv(sp, tp, 15.5f * sc, 0, 0));
            }
        }
    }

    private TextView mkTv(CharSequence text, int color, float sp, int mt, int mb) {
        TextView tv = new TextView(this); tv.setText(text); tv.setMovementMethod(LinkMovementMethod.getInstance());
        tv.setTextColor(color); tv.setTextSize(sp); tv.setLineSpacing(dp(4), 1.15f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = mt; lp.bottomMargin = mb; tv.setLayoutParams(lp); return tv;
    }
    private static void collectRows(ReaderNode n, List<ReaderNode> out) {
        if (n.children == null) return;
        for (ReaderNode c : n.children) { if ("tr".equals(c.tag)) out.add(c); else if ("thead".equals(c.tag) || "tbody".equals(c.tag)) collectRows(c, out); }
    }
    private static void collectImgs(List<ReaderNode> ns, List<ReaderNode> out) {
        for (ReaderNode n : ns) { if ("img".equals(n.tag)) out.add(n); if (n.children != null) collectImgs(n.children, out); }
    }
    private static String plain(ReaderNode n) {
        if (ReaderSanitizer.TEXT_TAG.equals(n.tag)) return n.text != null ? n.text : "";
        if ("br".equals(n.tag)) return "\n";
        if (n.children == null) return "";
        StringBuilder sb = new StringBuilder(); for (ReaderNode c : n.children) sb.append(plain(c)); return sb.toString();
    }
    private CharSequence inline(List<ReaderNode> ns, int linkColor) {
        SpannableStringBuilder sb = new SpannableStringBuilder(); appendInline(ns, sb, linkColor); return sb;
    }
    private void appendInline(List<ReaderNode> ns, SpannableStringBuilder sb, int lc) {
        for (ReaderNode n : ns) {
            List<ReaderNode> ch = n.children != null ? n.children : Collections.emptyList();
            int st = sb.length();
            switch (n.tag) {
                case ReaderSanitizer.TEXT_TAG -> sb.append(n.text != null ? n.text : "");
                case "br" -> sb.append('\n');
                case "code" -> { appendInline(ch, sb, lc); if (sb.length() > st) sb.setSpan(new TypefaceSpan("monospace"), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
                case "strong","b" -> { appendInline(ch, sb, lc); if (sb.length() > st) sb.setSpan(new StyleSpan(Typeface.BOLD), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
                case "em","i" -> { appendInline(ch, sb, lc); if (sb.length() > st) sb.setSpan(new StyleSpan(Typeface.ITALIC), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
                case "u" -> { appendInline(ch, sb, lc); if (sb.length() > st) sb.setSpan(new UnderlineSpan(), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
                case "s","del" -> { appendInline(ch, sb, lc); if (sb.length() > st) sb.setSpan(new StrikethroughSpan(), st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
                case "a" -> {
                    appendInline(ch, sb, lc);
                    String href = safeUrl(n.attrs != null ? n.attrs.get("href") : null);
                    if (sb.length() > st && href != null) sb.setSpan(new ClickableSpan() {
                        @Override public void onClick(@NonNull View w) { UiExtensions.openExternalBrowser(WebDetailActivity.this, href); }
                        @Override public void updateDrawState(@NonNull TextPaint ds) { super.updateDrawState(ds); ds.setColor(lc); ds.setFlags(ds.getFlags() | Paint.UNDERLINE_TEXT_FLAG); }
                    }, st, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                default -> { if (ReaderSanitizer.ALLOWED_TAGS.contains(n.tag) && !"img".equals(n.tag)) appendInline(ch, sb, lc); }
            }
        }
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(blockedRun); handler.removeCallbacks(tickRun); handler.removeCallbacks(hidePbRun);
        b.webViewFallback.stopLoading(); b.webViewFallback.loadUrl("about:blank"); b.webViewFallback.destroy();
        super.onDestroy();
    }
}
