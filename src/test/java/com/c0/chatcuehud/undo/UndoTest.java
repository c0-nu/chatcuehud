package com.c0.chatcuehud.undo;

import com.c0.chatcuehud.config.Rule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UndoTest {
    private static Rule rule(String name) {
        Rule r = new Rule();
        r.name = name;
        return r;
    }

    private static Deleted deleted(String profile, String name) {
        return new Deleted(profile, rule(name), 0);
    }

    @Test
    void newestFirstAndPerProfile() {
        Deleted a = deleted("p1", "a");
        Deleted b = deleted("p2", "b");
        History h = History.empty().pushed(a).pushed(b);
        assertEquals(Optional.of(b), h.latest(Optional.empty()));
        assertEquals(Optional.of(a), h.latest(Optional.of("P1")));
        assertEquals(Optional.of(a), h.without(b).latest(Optional.empty()));
        assertEquals(Optional.empty(), h.latest(Optional.of("p3")));
    }

    @Test
    void keepsOnlyTheLimit() {
        History h = History.empty();
        for (int i = 0; i < History.LIMIT + 5; i++) h = h.pushed(deleted("p", "r" + i));
        assertEquals(History.LIMIT, h.items().size());
        assertEquals("r" + (History.LIMIT + 4), h.items().getFirst().rule().name);
    }

    @Test
    void reinsertsAtTheOldPlaceOrTheEnd() {
        List<Rule> rules = List.of(rule("x"), rule("y"));
        assertEquals(List.of("x", "z", "y"), names(Reinsert.apply(rules, rule("z"), 1)));
        assertEquals(List.of("x", "y", "z"), names(Reinsert.apply(rules, rule("z"), 9)));
        assertEquals(2, rules.size(), "元の一覧は変えない");
    }

    private static List<String> names(List<Rule> rules) {
        return rules.stream().map(r -> r.name).toList();
    }
}
