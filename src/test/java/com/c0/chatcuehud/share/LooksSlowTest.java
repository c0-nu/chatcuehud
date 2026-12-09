package com.c0.chatcuehud.share;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LooksSlowTest {
    @ParameterizedTest
    @ValueSource(strings = {
            "(a+)+$",
            "(.*a){25}$",
            "(\\w+\\s?)*$",
            "((ab)*c)+",
            "(?:[a-z]+,)+x",
            "(x+){2,}",
    })
    void nestedRepetitionIsFlagged(String regex) {
        assertTrue(LooksSlow.apply(regex), regex);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Your Wish healed you for [\\d,.]+ health and granted you an absorption shield with ([\\d,.]+) health",
            "^Your (\\w+) ULTIMATE (.+) is now available!",
            "☠ (.+) and became a ghost",
            "(\\d+,)?\\d+",
            "(ab){3}",
            "(a+)?b",
            "[(+)]+",
            "\\(a+\\)+",
            "plain text",
    })
    void ordinaryPatternsPass(String regex) {
        assertFalse(LooksSlow.apply(regex), regex);
    }
}
