package com.playhm.android.core.network.cookie;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class WanCookieMerger {
    private WanCookieMerger() { }

    public interface SessionUpdate {
        final class NoChange implements SessionUpdate {
            public static final NoChange INSTANCE = new NoChange();
            private NoChange() { }
        }
        final class Clear implements SessionUpdate {
            public static final Clear INSTANCE = new Clear();
            private Clear() { }
        }
        final class Write implements SessionUpdate {
            @NonNull public final String cookieJar;
            public Write(@NonNull String cookieJar) { this.cookieJar = cookieJar; }
            @Override public boolean equals(Object o) { return this == o || (o instanceof Write w && Objects.equals(cookieJar, w.cookieJar)); }
            @Override public int hashCode() { return Objects.hash(cookieJar); }
        }
    }

    @NonNull
    public static LinkedHashMap<String, String> parseCookieJar(@NonNull String jar) {
        LinkedHashMap<String, String> map = new LinkedHashMap<>();
        for (String part : jar.split(";")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            int eq = trimmed.indexOf('=');
            if (eq <= 0) continue;
            String name = trimmed.substring(0, eq).trim();
            String value = trimmed.substring(eq + 1).trim();
            if (!name.isEmpty()) map.put(name, value);
        }
        return map;
    }

    @Nullable
    public static String serializeCookieJar(@NonNull Map<String, String> jar) {
        if (jar.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> e : jar.entrySet()) {
            if (!first) sb.append("; ");
            first = false;
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    @Nullable
    public static String mergeCookies(@Nullable String current, @NonNull List<String> setCookieValues) {
        LinkedHashMap<String, String> jar = (current != null && !current.isBlank())
            ? parseCookieJar(current) : new LinkedHashMap<>();
        for (String setCookie : setCookieValues) {
            int semi = setCookie.indexOf(';');
            String firstSegment = (semi >= 0 ? setCookie.substring(0, semi) : setCookie).trim();
            int eq = firstSegment.indexOf('=');
            if (eq <= 0) continue;
            String name = firstSegment.substring(0, eq).trim();
            String value = firstSegment.substring(eq + 1).trim();
            if (value.isEmpty() || value.equals("\"\"")) {
                jar.remove(name);
            } else {
                jar.put(name, value);
            }
        }
        return serializeCookieJar(jar);
    }

    @NonNull
    public static SessionUpdate resolveSessionUpdate(@Nullable String current, @NonNull List<String> setCookies) {
        if (setCookies.isEmpty()) return SessionUpdate.NoChange.INSTANCE;
        String merged = mergeCookies(current, setCookies);
        if (Objects.equals(merged, current)) return SessionUpdate.NoChange.INSTANCE;
        if (merged == null) return SessionUpdate.Clear.INSTANCE;
        return new SessionUpdate.Write(merged);
    }
}
