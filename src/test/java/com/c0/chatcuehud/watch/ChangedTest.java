package com.c0.chatcuehud.watch;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChangedTest {
    private static Map<String, String> of(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }

    @Test
    void newAndChangedInCurrentOrder() {
        var before = of("a", "Wave 1", "b", "Kills: 3");
        var now = of("c", "Boss", "a", "Wave 2", "b", "Kills: 3");
        assertEquals(List.of("c", "a"), Changed.apply(before, now));
    }

    @Test
    void removedAndEmptyAreIgnored() {
        assertEquals(List.of(), Changed.apply(of("a", "x"), of("b", "")));
        assertEquals(List.of(), Changed.apply(of("a", "x"), of("a", "x")));
    }
}
