package com.c0.chatcuehud.catalog;

import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.config.Sound;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

/**
 * プロファイルの「中身」（説明・サーバー・ルール）から計算した値。手元で編集したかを見るのに使う。
 * ON/OFF・取得元・エクスポート名は含めない。既定値のままの項目は除くので、あとの版で項目が増えても値は変わらない。
 */
public final class Fingerprint {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final JsonObject RULE = GSON.toJsonTree(new Rule()).getAsJsonObject();
    /** 既定が null の入れ子の項目は、その型の既定値と比べる。 */
    private static final Map<String, JsonObject> NESTED = Map.of(
            "show", GSON.toJsonTree(new Overlay()).getAsJsonObject(),
            "sound", GSON.toJsonTree(new Sound()).getAsJsonObject(),
            "endSound", GSON.toJsonTree(new Sound()).getAsJsonObject());

    private Fingerprint() {}

    public static String apply(Profile p) {
        JsonObject content = new JsonObject();
        content.addProperty("description", p.description == null ? "" : p.description);
        content.add("servers", GSON.toJsonTree(p.servers == null ? java.util.List.of() : p.servers));
        JsonArray rules = new JsonArray();
        if (p.rules != null) for (Rule r : p.rules) if (r != null) rules.add(stripped(GSON.toJsonTree(r), RULE));
        content.add("rules", rules);
        return Hash.apply(canonical(content).getBytes(StandardCharsets.UTF_8));
    }

    /** 既定値と同じ項目を除いた新しい木を返す（元の木は変えない）。 */
    private static JsonElement stripped(JsonElement value, JsonObject defaults) {
        if (!value.isJsonObject()) return value;
        JsonObject out = new JsonObject();
        for (var e : value.getAsJsonObject().entrySet()) {
            JsonElement d = defaults.get(e.getKey());
            if (e.getValue().equals(d)) continue;
            JsonObject nested = d != null && d.isJsonObject() ? d.getAsJsonObject() : NESTED.get(e.getKey());
            out.add(e.getKey(), nested == null ? e.getValue() : stripped(e.getValue(), nested));
        }
        return out;
    }

    /** キーを並べ替えた JSON 文字列（同じ中身なら同じ文字列）。 */
    private static String canonical(JsonElement e) {
        if (e.isJsonObject()) {
            TreeMap<String, JsonElement> sorted = new TreeMap<>(e.getAsJsonObject().asMap());
            StringBuilder sb = new StringBuilder("{");
            sorted.forEach((k, v) -> sb.append(sb.length() > 1 ? "," : "").append(GSON.toJson(k)).append(':').append(canonical(v)));
            return sb.append('}').toString();
        }
        if (e.isJsonArray()) {
            StringBuilder sb = new StringBuilder("[");
            for (JsonElement v : e.getAsJsonArray()) sb.append(sb.length() > 1 ? "," : "").append(canonical(v));
            return sb.append(']').toString();
        }
        return GSON.toJson(e);
    }
}
