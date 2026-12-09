package com.c0.chatcuehud.catalog;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.StreamSupport;

/**
 * profiles/index.json の文字列を {@link Index} にする。形のおかしい件は飛ばし、同じ id は最初の 1 件だけ残す
 * （一覧の一部が壊れていても、残りは使えるようにする）。
 */
public final class ReadIndex {
    private ReadIndex() {}

    public static IndexRead apply(String json) {
        JsonObject root;
        try {
            JsonElement e = JsonParser.parseString(json);
            if (!e.isJsonObject()) return new IndexRead.Failed(IndexRead.Failure.BAD_JSON);
            root = e.getAsJsonObject();
        } catch (JsonParseException e) {
            return new IndexRead.Failed(IndexRead.Failure.BAD_JSON);
        }
        int format = intOf(root, "format").orElse(-1);
        if (format < 1) return new IndexRead.Failed(IndexRead.Failure.BAD_JSON);
        if (format > Index.FORMAT) return new IndexRead.Failed(IndexRead.Failure.NEWER_FORMAT);
        if (!(root.get("profiles") instanceof JsonArray list)) return new IndexRead.Failed(IndexRead.Failure.BAD_JSON);

        Set<String> seen = new HashSet<>();
        List<Entry> entries = StreamSupport.stream(list.spliterator(), false)
                .map(ReadIndex::entryOf)
                .flatMap(Optional::stream)
                .filter(en -> seen.add(en.id()))
                .toList();
        return new IndexRead.Ok(new Index(format, entries));
    }

    private static Optional<Entry> entryOf(JsonElement e) {
        if (!(e instanceof JsonObject o)) return Optional.empty();
        Optional<String> id = stringOf(o, "id").filter(ValidId::apply);
        Optional<String> version = stringOf(o, "version").filter(v -> v.matches("[0-9a-f]{64}"));
        if (id.isEmpty() || version.isEmpty()) return Optional.empty();
        return Optional.of(new Entry(
                id.get(),
                stringOf(o, "name").filter(s -> !s.isBlank()).orElse(id.get()),
                stringOf(o, "description").orElse(""),
                stringsOf(o, "servers"),
                intOf(o, "rules").orElse(0),
                version.get(),
                longOf(o, "size").orElse(0L),
                boolOf(o, "changesChat").orElse(false)));
    }

    private static Optional<JsonElement> primitive(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? Optional.of(e) : Optional.empty();
    }

    private static Optional<String> stringOf(JsonObject o, String key) {
        return primitive(o, key).filter(e -> e.getAsJsonPrimitive().isString()).map(JsonElement::getAsString);
    }

    private static Optional<Integer> intOf(JsonObject o, String key) {
        return longOf(o, key).filter(v -> v >= Integer.MIN_VALUE && v <= Integer.MAX_VALUE).map(Long::intValue);
    }

    private static Optional<Long> longOf(JsonObject o, String key) {
        return primitive(o, key).filter(e -> e.getAsJsonPrimitive().isNumber()).map(e -> {
            double d = e.getAsDouble();
            return d == Math.rint(d) ? Optional.of((long) d) : Optional.<Long>empty();
        }).flatMap(x -> x);
    }

    private static Optional<Boolean> boolOf(JsonObject o, String key) {
        return primitive(o, key).filter(e -> e.getAsJsonPrimitive().isBoolean()).map(JsonElement::getAsBoolean);
    }

    private static List<String> stringsOf(JsonObject o, String key) {
        if (!(o.get(key) instanceof JsonArray a)) return List.of();
        List<String> out = new ArrayList<>();
        for (JsonElement e : a) if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) out.add(e.getAsString());
        return out;
    }
}
