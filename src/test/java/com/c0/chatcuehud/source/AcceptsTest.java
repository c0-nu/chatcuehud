package com.c0.chatcuehud.source;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcceptsTest {
    @Test
    void allKeepsTheOldMeaning() {
        for (String all : new String[] {"all", null, "whatever"}) {
            assertTrue(Accepts.apply(all, Source.CHAT));
            assertTrue(Accepts.apply(all, Source.BOSSBAR));
            assertFalse(Accepts.apply(all, Source.SCOREBOARD));
            assertFalse(Accepts.apply(all, Source.TAB_LIST));
            assertFalse(Accepts.apply(all, Source.TAB_WHOLE));
        }
    }

    @Test
    void newSourcesOnlyMatchThemselves() {
        assertTrue(Accepts.apply("scoreboard", Source.SCOREBOARD));
        assertFalse(Accepts.apply("scoreboard", Source.SCOREBOARD_TITLE));
        assertTrue(Accepts.apply("scoreboardTitle", Source.SCOREBOARD_TITLE));
        assertTrue(Accepts.apply("tabHeader", Source.TAB_HEADER));
        assertTrue(Accepts.apply("tabList", Source.TAB_LIST));
        assertFalse(Accepts.apply("tabList", Source.CHAT));
        assertTrue(Accepts.apply("tabWhole", Source.TAB_WHOLE));
        assertFalse(Accepts.apply("tabWhole", Source.TAB_LIST));
        assertFalse(Accepts.apply("tabList", Source.TAB_WHOLE));
        assertFalse(Accepts.apply("chat", Source.TAB_HEADER));
    }
}
