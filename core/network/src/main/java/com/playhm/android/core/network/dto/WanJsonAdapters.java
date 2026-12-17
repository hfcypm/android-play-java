package com.playhm.android.core.network.dto;

import androidx.annotation.NonNull;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class WanJsonAdapters {
    private WanJsonAdapters() { }

    public static final class LooseStringAdapter implements JsonDeserializer<String>, JsonSerializer<String> {
        @Override public String deserialize(JsonElement json, Type t, JsonDeserializationContext ctx) {
            if (json == null || json.isJsonNull()) return "";
            if (json.isJsonPrimitive()) return json.getAsString();
            return "";
        }
        @Override public JsonElement serialize(String src, Type t, JsonSerializationContext ctx) {
            return new JsonPrimitive(src == null ? "" : src);
        }
    }

    public static final class LooseIntAdapter implements JsonDeserializer<Integer>, JsonSerializer<Integer> {
        @Override public Integer deserialize(JsonElement json, Type t, JsonDeserializationContext ctx) {
            if (json == null || !json.isJsonPrimitive()) return 0;
            try { return json.getAsInt(); } catch (Exception ignored) { }
            try { return (int) Double.parseDouble(json.getAsString().trim()); } catch (Exception ignored) { }
            return 0;
        }
        @Override public JsonElement serialize(Integer src, Type t, JsonSerializationContext ctx) {
            return new JsonPrimitive(src == null ? 0 : src);
        }
    }

    public static final class LooseLongAdapter implements JsonDeserializer<Long>, JsonSerializer<Long> {
        @Override public Long deserialize(JsonElement json, Type t, JsonDeserializationContext ctx) {
            if (json == null || !json.isJsonPrimitive()) return 0L;
            try { return json.getAsLong(); } catch (Exception ignored) { }
            try { return (long) Double.parseDouble(json.getAsString().trim()); } catch (Exception ignored) { }
            return 0L;
        }
        @Override public JsonElement serialize(Long src, Type t, JsonSerializationContext ctx) {
            return new JsonPrimitive(src == null ? 0L : src);
        }
    }

    public static final class LooseBooleanAdapter implements JsonDeserializer<Boolean>, JsonSerializer<Boolean> {
        @Override public Boolean deserialize(JsonElement json, Type t, JsonDeserializationContext ctx) {
            if (json == null || !json.isJsonPrimitive()) return false;
            JsonPrimitive p = json.getAsJsonPrimitive();
            if (p.isBoolean()) return p.getAsBoolean();
            return "true".equalsIgnoreCase(p.getAsString().trim());
        }
        @Override public JsonElement serialize(Boolean src, Type t, JsonSerializationContext ctx) {
            return new JsonPrimitive(src != null && src);
        }
    }

    public static final class SafeTreeChildrenAdapter implements JsonDeserializer<List<WanDtos.TreeDto>>, JsonSerializer<List<WanDtos.TreeDto>> {
        private static final Type LIST_TYPE = new TypeToken<List<WanDtos.TreeDto>>() { }.getType();
        @Override public List<WanDtos.TreeDto> deserialize(JsonElement json, Type t, JsonDeserializationContext ctx) {
            if (json == null || !json.isJsonArray()) return Collections.emptyList();
            List<WanDtos.TreeDto> out = new ArrayList<>();
            for (JsonElement e : json.getAsJsonArray()) {
                try {
                    WanDtos.TreeDto child = ctx.deserialize(e, WanDtos.TreeDto.class);
                    if (child != null && child.name != null) out.add(child);
                } catch (Exception ignored) { }
            }
            return out;
        }
        @Override public JsonElement serialize(List<WanDtos.TreeDto> src, Type t, JsonSerializationContext ctx) {
            return ctx.serialize(src == null ? Collections.emptyList() : src, LIST_TYPE);
        }
    }

    public static final class EnvelopeAdapter implements JsonDeserializer<WanDtos.WanEnvelopeDto> {
        @Override public WanDtos.WanEnvelopeDto deserialize(JsonElement json, Type t, JsonDeserializationContext ctx) throws JsonParseException {
            if (json == null || !json.isJsonObject()) throw new JsonParseException("Expected JSON object envelope");
            JsonObject obj = json.getAsJsonObject();
            if (!obj.has("errorCode") || !obj.get("errorCode").isJsonPrimitive()) {
                throw new JsonParseException("Missing errorCode");
            }
            int code;
            try { code = obj.get("errorCode").getAsInt(); }
            catch (Exception e) { throw new JsonParseException("Invalid errorCode", e); }
            String msg = "";
            if (obj.has("errorMsg") && obj.get("errorMsg").isJsonPrimitive()) {
                msg = obj.get("errorMsg").getAsString();
            }
            JsonElement data = obj.has("data") && !obj.get("data").isJsonNull() ? obj.get("data") : null;
            return new WanDtos.WanEnvelopeDto(code, msg, data);
        }
    }

    @NonNull
    public static Gson createGson() {
        return new GsonBuilder()
            .setLenient()
            .registerTypeAdapter(WanDtos.WanEnvelopeDto.class, new EnvelopeAdapter())
            .create();
    }
}
