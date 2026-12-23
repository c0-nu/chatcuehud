package com.c0.chatcuehud.catalog;

import com.c0.chatcuehud.folder.Ordered;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.StreamSupport;

/**
 * プロファイル用リポジトリのフォルダ（profile.json と rules/）を、配布用の 1 つの JSON にまとめる（純粋）。
 * 書かれた項目だけをそのまま使う: 既定値を補うと、MOD に項目が増えるたびに全部の版が変わって「更新あり」になるため。
 * ON/OFF と取得元は配らない（手元のフォルダをそのまま投稿できるように、あっても無視する）。
 */
public final class Bundle {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** problems が空のときだけ file がある。 */
    public record Result(Optional<Submitted> file, List<Built.Problem> problems) {}

    private Bundle() {}

    /**
     * @param head  profile.json の中身
     * @param rules rules/ のファイル名（.json なし）→ 中身
     */
    public static Result apply(String id, String head, Map<String, String> rules) {
        List<Built.Problem> problems = new ArrayList<>();
        JsonObject from = parse(id, "profile.json", head, problems);
        JsonArray list = new JsonArray();
        for (String stem : Ordered.apply(order(from), rules.keySet())) {
            JsonObject rule = parse(id, "rules/" + stem + ".json", rules.get(stem), problems);
            if (!rule.has("name")) rule.addProperty("name", stem);
            list.add(rule);
        }
        if (!problems.isEmpty()) return new Result(Optional.empty(), List.copyOf(problems));

        JsonObject out = new JsonObject();
        for (String key : List.of("description", "servers")) if (from.has(key)) out.add(key, from.get(key));
        out.add("rules", list);
        return new Result(Optional.of(new Submitted(id, (GSON.toJson(out) + "\n").getBytes(StandardCharsets.UTF_8))), List.of());
    }

    private static List<String> order(JsonObject head) {
        if (!(head.get("order") instanceof JsonArray order)) return List.of();
        return StreamSupport.stream(order.spliterator(), false)
                .filter(JsonElement::isJsonPrimitive).map(JsonElement::getAsString).toList();
    }

    private static JsonObject parse(String id, String file, String text, List<Built.Problem> problems) {
        try {
            if (JsonParser.parseString(text) instanceof JsonObject o) return o;
            problems.add(new Built.Problem(id, Built.Kind.BAD_FILE, file + ": not a JSON object"));
        } catch (JsonParseException e) {
            problems.add(new Built.Problem(id, Built.Kind.BAD_FILE, file + ": " + e.getMessage()));
        }
        return new JsonObject();
    }
}
