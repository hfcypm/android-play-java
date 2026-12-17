package com.playhm.android.core.reader;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

public final class ReaderSanitizer {
    public static final String TEXT_TAG = "#text";
    public static final int MAX_NODES = 4_000;
    public static final int MAX_DEPTH = 25;
    public static final int MIN_CONTENT_CHARS = 200;

    public static final Set<String> ALLOWED_TAGS = Set.of(
        "p", "h1", "h2", "h3", "h4", "h5", "h6", "ul", "ol", "li", "blockquote", "pre", "code",
        "strong", "b", "em", "i", "u", "s", "del", "a", "img", "br", "hr",
        "table", "thead", "tbody", "tr", "th", "td", "figure", "figcaption", "span", "div", "section", "article"
    );

    private static final String DROP_SELECTOR =
        "script,style,noscript,template,iframe,svg,link,meta,form,input,button,select,textarea,audio,video,object,embed";

    private ReaderSanitizer() { }

    @Nullable
    public static List<ReaderNode> extractFromHtml(@NonNull String html, @NonNull String baseUrl) {
        return extractReaderNodes(Jsoup.parse(html, baseUrl), baseUrl);
    }

    @Nullable
    public static List<ReaderNode> extractReaderNodes(@NonNull Document doc, @NonNull String baseUrl) {
        doc.select(DROP_SELECTOR).remove();
        Element root = doc.selectFirst("article");
        if (root == null) root = doc.getElementById("js_content");
        if (root == null) root = doc.selectFirst("#content");
        if (root == null) root = doc.selectFirst(".article-content");
        if (root == null) root = doc.body();
        if (root == null || root.text().trim().length() < MIN_CONTENT_CHARS) return null;

        int[] counter = new int[1];
        List<ReaderNode> nodes = new ArrayList<>();
        for (Node child : root.childNodes()) {
            ReaderNode converted = convertNode(child, baseUrl, 0, counter);
            if (converted != null) nodes.add(converted);
            if (counter[0] > MAX_NODES) break;
        }
        return nodes.isEmpty() ? null : nodes;
    }

    @Nullable
    public static String absolutizeHttpUrl(@NonNull String rawUrl, @NonNull String baseUrl) {
        String trimmed = rawUrl.trim();
        if (trimmed.isEmpty()) return null;
        try {
            URI resolved = new URI(baseUrl).resolve(trimmed);
            String scheme = resolved.getScheme();
            if (scheme == null) return null;
            scheme = scheme.toLowerCase(Locale.ROOT);
            return (scheme.equals("http") || scheme.equals("https")) ? resolved.toASCIIString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    private static ReaderNode convertNode(Node node, String baseUrl, int depth, int[] counter) {
        if (depth > MAX_DEPTH || counter[0] > MAX_NODES) return null;
        if (node instanceof TextNode tn) {
            String text = tn.getWholeText();
            if (text.isBlank()) return null;
            counter[0]++;
            return new ReaderNode(TEXT_TAG, text, null, null);
        }
        if (!(node instanceof Element el)) return null;
        String tag = el.tagName().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TAGS.contains(tag)) return null;
        counter[0]++;
        if (tag.equals("br") || tag.equals("hr")) {
            return new ReaderNode(tag, null, null, null);
        }
        if (tag.equals("img")) {
            String rawSrc = el.attr("src");
            if (rawSrc.isBlank()) rawSrc = el.attr("data-src");
            String src = absolutizeHttpUrl(rawSrc, baseUrl);
            if (src == null) return null;
            return new ReaderNode(tag, null, Map.of("src", src, "alt", el.attr("alt")), null);
        }
        if (tag.equals("a")) {
            String href = absolutizeHttpUrl(el.attr("href"), baseUrl);
            return new ReaderNode(tag, null, href != null ? Map.of("href", href) : null,
                convertChildren(el, baseUrl, depth, counter));
        }
        return new ReaderNode(tag, null, null, convertChildren(el, baseUrl, depth, counter));
    }

    private static List<ReaderNode> convertChildren(Element el, String baseUrl, int depth, int[] counter) {
        List<ReaderNode> list = new ArrayList<>();
        for (Node child : el.childNodes()) {
            ReaderNode converted = convertNode(child, baseUrl, depth + 1, counter);
            if (converted != null) list.add(converted);
            if (counter[0] > MAX_NODES) break;
        }
        return list;
    }
}
