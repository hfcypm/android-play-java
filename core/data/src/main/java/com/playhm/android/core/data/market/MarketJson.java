package com.playhm.android.core.data.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class MarketJson {
    private MarketJson() { }

    @Nullable
    public static JsonObject data(@Nullable JsonElement root) {
        if (root == null || !root.isJsonObject()) return null;
        JsonElement d = root.getAsJsonObject().get("data");
        return (d != null && d.isJsonObject()) ? d.getAsJsonObject() : null;
    }

    @NonNull
    public static List<JsonObject> diffList(@Nullable JsonObject data) {
        if (data == null || !data.has("diff")) return Collections.emptyList();
        JsonElement diff = data.get("diff");
        if (diff == null || diff.isJsonNull()) return Collections.emptyList();
        List<JsonObject> out = new ArrayList<>();
        if (diff.isJsonArray()) {
            for (JsonElement e : diff.getAsJsonArray()) if (e.isJsonObject()) out.add(e.getAsJsonObject());
        } else if (diff.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : diff.getAsJsonObject().entrySet()) {
                if (e.getValue().isJsonObject()) out.add(e.getValue().getAsJsonObject());
            }
        }
        return out;
    }

    public static int total(@Nullable JsonObject data) {
        Double d = data != null ? num(data, "total") : null;
        return d != null ? d.intValue() : 0;
    }

    @Nullable
    public static Double asDoubleOrNull(@Nullable JsonElement e) {
        if (e == null || e.isJsonNull() || !e.isJsonPrimitive()) return null;
        JsonPrimitive p = e.getAsJsonPrimitive();
        if (p.isString()) {
            String t = p.getAsString().trim();
            if (t.isEmpty() || t.equals("-")) return null;
            try { return Double.parseDouble(t); } catch (Exception ex) { return null; }
        }
        try { return p.getAsDouble(); } catch (Exception ex) { return null; }
    }

    @Nullable
    public static Long asLongOrNull(@Nullable JsonElement e) {
        if (e == null || e.isJsonNull() || !e.isJsonPrimitive()) return null;
        JsonPrimitive p = e.getAsJsonPrimitive();
        if (p.isString()) {
            String t = p.getAsString().trim();
            if (t.isEmpty() || t.equals("-")) return null;
            try { return Long.parseLong(t); } catch (Exception ignored) { }
            try { return (long) Double.parseDouble(t); } catch (Exception ex) { return null; }
        }
        try { return p.getAsLong(); } catch (Exception ex) { return null; }
    }

    @Nullable
    public static String asTextOrNull(@Nullable JsonElement e) {
        if (e == null || e.isJsonNull() || !e.isJsonPrimitive()) return null;
        String t = e.getAsString().trim();
        return (t.isEmpty() || t.equals("-")) ? null : t;
    }

    @NonNull
    public static String asTextOrEmpty(@Nullable JsonElement e) {
        String s = asTextOrNull(e);
        return s != null ? s : "";
    }

    public static boolean asBool(@Nullable JsonElement e) {
        String s = asTextOrNull(e);
        if (s == null) return false;
        if (s.equals("1") || s.equalsIgnoreCase("true")) return true;
        try { return Integer.parseInt(s) == 1; } catch (Exception ex) { return false; }
    }

    @Nullable public static Double num(@NonNull JsonObject o, @NonNull String k) { return asDoubleOrNull(o.get(k)); }
    @Nullable public static Long lng(@NonNull JsonObject o, @NonNull String k) { return asLongOrNull(o.get(k)); }
    @Nullable public static String str(@NonNull JsonObject o, @NonNull String k) { return asTextOrNull(o.get(k)); }
    @NonNull public static String text(@NonNull JsonObject o, @NonNull String k) { return asTextOrEmpty(o.get(k)); }

    public static long epochSecondsToMillis(@NonNull JsonObject o, @NonNull String k, long fallback) {
        Double d = num(o, k);
        if (d == null) return fallback;
        long sec = d.longValue();
        return sec > 1_000_000_000L ? sec * 1_000L : fallback;
    }

    @Nullable
    public static JsonObject obj(@NonNull JsonObject o, @NonNull String k) {
        JsonElement e = o.get(k);
        return (e != null && e.isJsonObject()) ? e.getAsJsonObject() : null;
    }

    @Nullable
    public static JsonArray arr(@NonNull JsonObject o, @NonNull String k) {
        JsonElement e = o.get(k);
        return (e != null && e.isJsonArray()) ? e.getAsJsonArray() : null;
    }
}
