package com.larper.wod.game;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Everything that is said and decided in the campaign: assets/wodtabletop/story.json. */
public final class Story {

    public static final JsonObject ROOT = load();

    private static JsonObject load() {
        try (InputStreamReader r = new InputStreamReader(Story.class.getResourceAsStream("/assets/wodtabletop/story.json"), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(r)
                .getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("story.json", e);
        }
    }

    public static JsonObject obj(String section, String id) {
        JsonObject s = ROOT.getAsJsonObject(section);
        return s != null && s.has(id) ? s.getAsJsonObject(id) : null;
    }

    public static JsonObject node(String id) {
        return obj("nodes", id);
    }

    public static JsonArray list(String section) {
        return ROOT.getAsJsonArray(section);
    }

    public static String str(JsonObject o, String k) {
        return o != null && o.has(k) ? o.get(k)
            .getAsString() : "";
    }

    public static String item(String id) {
        JsonObject o = obj("items", id);
        return o == null ? id : str(o, "name");
    }
}
