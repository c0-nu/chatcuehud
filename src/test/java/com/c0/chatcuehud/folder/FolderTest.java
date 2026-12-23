package com.c0.chatcuehud.folder;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FolderTest {
    private static List<String> names(String... rules) {
        return RuleFileNames.apply(List.of(rules), Map.of(), Set.of());
    }

    @Test
    void fileNamesAreSafeAndUnique() {
        assertEquals(List.of("wish.json", "wish-2.json", "Wish-3.json"), names("wish", "wish", "Wish"));
        assertEquals(List.of("a_b_c.json", "死亡 通知.json", "rule.json", "_.._x.json", "_CON.json"),
                names("a/b:c", "死亡 通知", " ", "../x", "CON"));
        assertTrue(names("あ".repeat(300)).getFirst().getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 255);
    }

    @Test
    void unreadableFilesAreNeverReused() {
        assertEquals(List.of("wish-2.json"), RuleFileNames.apply(List.of("wish"), Map.of(), Set.of("Wish.json")));
    }

    @Test
    void handMadeFileNamesStayUntilTheRuleIsRenamed() {
        var current = Map.of("01-wish.json", "wish", "b.json", "b");
        assertEquals(List.of("wish-2.json", "01-wish.json"), RuleFileNames.apply(List.of("wish-2", "wish"), current, Set.of()));
        assertEquals(List.of("new.json"), RuleFileNames.apply(List.of("new"), current, Set.of()));
    }

    @Test
    void unlistedRulesComeLastByName() {
        assertEquals(List.of("c", "a", "B", "d"), Ordered.apply(List.of("c", "gone", "a", "c"), List.of("a", "B", "c", "d")));
    }

    @Test
    void brokenFilesKeepTheirPlace() {
        assertEquals(List.of("x", "a", "y", "new", "b"),
                KeepPlaces.apply(List.of("a", "new", "b"), List.of("x", "a", "y", "gone", "b"), Set.of("x", "y")));
    }
}
