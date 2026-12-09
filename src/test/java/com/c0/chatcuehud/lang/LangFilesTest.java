package com.c0.chatcuehud.lang;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** en_us と ja_jp が同じキーを持ち、差し込む値（%s）の数が同じであることを固定する。 */
class LangFilesTest {
    private static final Pattern ARG = Pattern.compile("%(\\d+\\$)?s");

    private static JsonObject read(String lang) {
        var in = LangFilesTest.class.getResourceAsStream("/assets/chatcuehud/lang/" + lang + ".json");
        assertTrue(in != null, lang + ".json が見つからない");
        return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static int args(String text) {
        Matcher m = ARG.matcher(text);
        int n = 0;
        while (m.find()) n++;
        return n;
    }

    @Test
    void sameKeys() {
        Set<String> en = new TreeSet<>(read("en_us").keySet());
        Set<String> ja = new TreeSet<>(read("ja_jp").keySet());
        assertEquals(en, ja);
    }

    @Test
    void samePlaceholderCount() {
        JsonObject en = read("en_us");
        JsonObject ja = read("ja_jp");
        Map<String, String> diff = new TreeMap<>();
        for (String k : en.keySet()) {
            if (!ja.has(k)) continue;
            int a = args(en.get(k).getAsString());
            int b = args(ja.get(k).getAsString());
            if (a != b) diff.put(k, a + " vs " + b);
        }
        assertEquals(Map.of(), diff);
    }
}
