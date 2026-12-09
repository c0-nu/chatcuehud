package com.c0.chatcuehud.share;

import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.zip.GZIPInputStream;

/**
 * 共有コード（CUE1: / 旧 CT1:）・プロファイル JSON・ルールの配列・ルール 1 つを、プロファイルの値にする。
 * I/O はしない（文字列 → 値）。外部ライブラリの例外はここで {@link Decoded.Failed} に変換する。
 */
public final class Decode {
    public static final String SHARE_PREFIX = "CUE1:";
    static final String OLD_SHARE_PREFIX = "CT1:";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private Decode() {}

    public static Decoded apply(String text) {
        if (text == null || text.isBlank()) return new Decoded.Failed(Decoded.Failure.EMPTY, "");
        String s = text.trim();
        Optional<String> prefix = prefixOf(s);
        if (prefix.isEmpty()) return fromJson(s);
        return unzipped(s.substring(prefix.get().length()).trim())
                .map(Decode::fromJson)
                .orElseGet(() -> new Decoded.Failed(Decoded.Failure.BAD_CODE, ""));
    }

    private static Optional<String> prefixOf(String s) {
        if (s.startsWith(SHARE_PREFIX)) return Optional.of(SHARE_PREFIX);
        if (s.startsWith(OLD_SHARE_PREFIX)) return Optional.of(OLD_SHARE_PREFIX);
        return Optional.empty();
    }

    private static Optional<String> unzipped(String base64) {
        try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(base64)))) {
            return Optional.of(new String(gz.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IllegalArgumentException | IOException e) {
            return Optional.empty();
        }
    }

    private static Decoded fromJson(String s) {
        try {
            return profileOf(JsonParser.parseString(s))
                    .<Decoded>map(p -> new Decoded.Ok(normalized(p)))
                    .orElseGet(() -> new Decoded.Failed(Decoded.Failure.NO_RULES, ""));
        } catch (JsonParseException e) {
            return new Decoded.Failed(Decoded.Failure.BAD_JSON, position(e.getMessage()));
        }
    }

    private static Optional<Profile> profileOf(JsonElement json) {
        if (json.isJsonArray()) {
            Profile p = new Profile();
            p.rules = GSON.fromJson(json, new TypeToken<List<Rule>>() {}.getType());
            return Optional.of(p);
        }
        if (json.isJsonObject() && json.getAsJsonObject().has("rules")) {
            return Optional.ofNullable(GSON.fromJson(json, Profile.class));
        }
        if (json.isJsonObject() && json.getAsJsonObject().has("pattern")) {
            Profile p = new Profile();
            p.rules.add(GSON.fromJson(json, Rule.class));
            return Optional.of(p);
        }
        return Optional.empty();
    }

    /** 抜けている一覧を空にそろえる。読んだばかりの新しいオブジェクトにだけ使う。 */
    static Profile normalized(Profile p) {
        if (p.rules == null) p.rules = new ArrayList<>();
        p.rules.removeIf(Objects::isNull);
        if (p.servers == null) p.servers = new ArrayList<>();
        if (p.description == null) p.description = "";
        // 取得元は手元でだけ付ける。ファイルや共有コードに書かれていても引き継がない。
        p.origin = null;
        for (Rule r : p.rules) {
            if (r.hide == null) r.hide = new ArrayList<>();
            if (r.requireVisible == null) r.requireVisible = new ArrayList<>();
            if (r.requireHidden == null) r.requireHidden = new ArrayList<>();
            if (r.count < 1) r.count = 1;
        }
        return p;
    }

    private static final java.util.regex.Pattern POSITION = java.util.regex.Pattern.compile("line (\\d+) column (\\d+)");

    /** Gson の例外文から「line N column M」だけを取り出す（Java の例外名は利用者に見せない）。 */
    private static String position(String message) {
        if (message == null) return "";
        var m = POSITION.matcher(message);
        return m.find() ? m.group(1) + ":" + m.group(2) : "";
    }
}
