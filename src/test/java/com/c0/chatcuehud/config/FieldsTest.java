package com.c0.chatcuehud.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** /cue set と編集画面が使う Fields の契約（設定できたか・できない理由）を固定する。 */
class FieldsTest {
    @Test
    void setsRuleAndOverlayFields() {
        Rule r = new Rule();
        assertEquals(Optional.empty(), Fields.set(r, "cooldownMs", "1.5s"));
        assertEquals(1500, r.cooldownMs);
        assertEquals(Optional.empty(), Fields.set(r, "ignoreCase", "off"));
        assertEquals(false, r.ignoreCase);
        assertEquals(Optional.empty(), Fields.set(r, "requireVisible", "a, b,,c"));
        assertEquals(List.of("a", "b", "c"), r.requireVisible);
        assertEquals(Optional.empty(), Fields.set(r, "text", "hello"));
        assertEquals("hello", r.show.text);
        assertEquals(Optional.of("hello"), Fields.get(r, "show.text"));
    }

    @Test
    void reportsWhyItCannotSet() {
        Rule r = new Rule();
        assertEquals(Optional.of(Fields.Problem.UNKNOWN_FIELD), Fields.set(r, "nope", "1"));
        assertEquals(Optional.of(Fields.Problem.NOT_BOOLEAN), Fields.set(r, "ignoreCase", "maybe"));
        assertEquals(Optional.of(Fields.Problem.NOT_NUMBER), Fields.set(r, "count", "many"));
        assertEquals(Optional.of(Fields.Problem.NOT_NUMBER), Fields.set(r, "sound.volume", "loud"));
        assertNull(r.sound, "失敗したときは音を作らない");
    }

    @Test
    void noneClearsText() {
        Rule r = new Rule();
        Fields.set(r, "chatColor", "gold");
        assertEquals(Optional.empty(), Fields.set(r, "chatColor", "none"));
        assertNull(r.chatColor);
        assertEquals(Optional.empty(), Fields.get(r, "chatColor"));
    }
}
