package com.playhm.android.core.network.mapper;

import androidx.annotation.NonNull;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WanHtmlTextCleaner {
    private static final Pattern HTML_TAG_REGEX = Pattern.compile("<[^>]+>");
    private static final Pattern NUMERIC_ENTITY_REGEX = Pattern.compile("&#(\\d+);");
    private static final Pattern HEX_ENTITY_REGEX = Pattern.compile("&#[xX]([0-9a-fA-F]+);");

    private WanHtmlTextCleaner() { }

    @NonNull
    public static String clean(@NonNull String raw) {
        if (raw.isEmpty()) return raw;
        String withoutTags = raw.indexOf('<') >= 0 ? HTML_TAG_REGEX.matcher(raw).replaceAll("") : raw;
        if (withoutTags.indexOf('&') < 0) return withoutTags;
        String s = withoutTags
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
            .replace("&mdash;", "—").replace("&ndash;", "–")
            .replace("&ldquo;", "“").replace("&rdquo;", "”")
            .replace("&lsquo;", "‘").replace("&rsquo;", "’")
            .replace("&middot;", "·").replace("&nbsp;", " ");
        s = replaceEntities(s, NUMERIC_ENTITY_REGEX, 10);
        s = replaceEntities(s, HEX_ENTITY_REGEX, 16);
        return s;
    }

    private static String replaceEntities(String input, Pattern pattern, int radix) {
        Matcher m = pattern.matcher(input);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            try {
                int code = Integer.parseInt(m.group(1), radix);
                m.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf((char) code)));
            } catch (Exception e) {
                m.appendReplacement(sb, Matcher.quoteReplacement(m.group(0)));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
