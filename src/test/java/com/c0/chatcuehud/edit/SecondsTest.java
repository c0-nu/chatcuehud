package com.c0.chatcuehud.edit;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecondsTest {
    @Test
    void parsesSecondsToMillis() {
        assertEquals(Optional.of(3000L), Seconds.parse("3"));
        assertEquals(Optional.of(1500L), Seconds.parse(" 1.5 "));
        assertEquals(Optional.of(1500L), Seconds.parse("1,5"));
        assertEquals(Optional.of(0L), Seconds.parse(""));
    }

    @Test
    void rejectsBadValues() {
        assertEquals(Optional.empty(), Seconds.parse("abc"));
        assertEquals(Optional.empty(), Seconds.parse("-1"));
        assertEquals(Optional.empty(), Seconds.parse("1e9"));
    }

    @Test
    void formatsWithoutTrailingZeros() {
        assertEquals("3", Seconds.format(3000));
        assertEquals("1.5", Seconds.format(1500));
        assertEquals("0", Seconds.format(0));
    }
}
