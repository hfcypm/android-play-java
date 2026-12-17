package com.playhm.android.core.network.policy;

import androidx.annotation.NonNull;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

public final class UpstreamPolicy {
    public static final Set<String> ALLOWED_UPSTREAM_PREFIXES = Set.of(
        "article", "banner", "coin", "tree", "project", "user", "lg", "wxarticle"
    );
    private static final Set<String> SESSION_PREFIXES = Set.of("user", "lg");
    private static final String NORMALIZE_BASE = "https://upstream.invalid";

    private UpstreamPolicy() { }

    private static boolean hasUnsafeSegment(String rawPath) {
        for (String raw : rawPath.split("/", -1)) {
            if (raw.equals(".") || raw.equals("..")) return true;
            String decoded;
            try {
                decoded = URLDecoder.decode(raw.replace("+", "%2B"), StandardCharsets.UTF_8.name());
            } catch (Exception e) {
                return true;
            }
            if (decoded.equals(".") || decoded.equals("..") || decoded.contains("/") || decoded.contains("\\")) {
                return true;
            }
        }
        return false;
    }

    @NonNull
    public static UpstreamPathPolicy classifyUpstreamPath(@NonNull String upstreamPath) {
        int q = upstreamPath.indexOf('?');
        String pathOnly = q >= 0 ? upstreamPath.substring(0, q) : upstreamPath;
        if (pathOnly.startsWith("//") || pathOnly.contains("://")) {
            return new UpstreamPathPolicy("", false, false);
        }
        try {
            URI baseUri = new URI(NORMALIZE_BASE);
            URI resolved = baseUri.resolve(pathOnly.startsWith("/") ? pathOnly : "/" + pathOnly);
            boolean sameOrigin = "https".equals(resolved.getScheme()) && "upstream.invalid".equals(resolved.getHost());
            String rawPath = resolved.getRawPath();
            if (rawPath == null) rawPath = "";
            boolean unsafe = hasUnsafeSegment(pathOnly) || hasUnsafeSegment(rawPath);
            String normalizedPath = resolved.normalize().getPath();
            if (normalizedPath == null) normalizedPath = "";
            while (normalizedPath.startsWith("/")) normalizedPath = normalizedPath.substring(1);
            int slash = normalizedPath.indexOf('/');
            String segment = slash >= 0 ? normalizedPath.substring(0, slash) : normalizedPath;
            return new UpstreamPathPolicy(
                segment,
                sameOrigin && !unsafe && ALLOWED_UPSTREAM_PREFIXES.contains(segment),
                SESSION_PREFIXES.contains(segment)
            );
        } catch (Exception e) {
            return new UpstreamPathPolicy("", false, false);
        }
    }
}
