package com.c0.chatcuehud.whole;

import com.c0.chatcuehud.SafeRegex;
import com.c0.chatcuehud.share.LooksSlow;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WholeTest {
    /** README に載せているもの。変えるときは両方を直す。 */
    static final String ULTIMATE =
            "\\[\\d+\\] (?:\\[[^\\]]*\\] )?(\\w{1,16})[^\\n(]*\\((\\w+)[^\\n]*\\n[^\\n]*Ultimate: ([^\\n]+)";

    /** 実際の画面（Hypixel のダンジョン）の並び。 */
    private static final String TAB = Join.apply(List.of(
            "     Party (2)", "§8[§r218§8] c0_n (§dHealer XXXVIII§r)", " Ultimate: §aReady", " Revive Stones: 0", "",
            "[301] [MVP+] Player_B ♲ (Mage L)", " Ultimate: 01m 58s", " Revive Stones: 1", "",
            "Player Stats", "Downed: NONE"));

    @Test
    void joinStripsColorsAndEdgesButKeepsEmptyLines() {
        assertEquals("a b\n\nc", Join.apply(List.of(" §aa b ", " ", "c")));
        assertEquals("", Join.apply(List.of()));
    }

    @Test
    void everyPlayerIsFoundWithTheirOwnUltimate() {
        var rows = SafeRegex.findAll(Pattern.compile(ULTIMATE), TAB, 1_000_000_000L, 80).stream()
                .map(m -> m.group(1) + "/" + m.group(2) + "/" + m.group(3)).toList();
        assertEquals(List.of("c0_n/Healer/Ready", "Player_B/Mage/01m 58s"), rows);
        assertFalse(LooksSlow.apply(ULTIMATE));
    }

    @Test
    void findAllSkipsEmptyMatchesAndStopsAtTheLimit() {
        assertEquals(0, SafeRegex.findAll(Pattern.compile("x*"), "abc", 1_000_000_000L, 80).size());
        assertEquals(2, SafeRegex.findAll(Pattern.compile("."), "abcdef", 1_000_000_000L, 2).size());
    }

    @Test
    void findAllHasATimeLimit() {
        assertThrows(SafeRegex.TimeoutException.class,
                () -> SafeRegex.findAll(Pattern.compile("(.*a){25}$"), "a".repeat(40) + "b", 20_000_000L, 80));
    }

    @Test
    void linesAroundReturnsWholeLines() {
        String text = "first\nsecond line\nthird";
        assertEquals("first", LinesAround.apply(text, 0, 2));
        assertEquals("second line", LinesAround.apply(text, 8, 10));
        assertEquals("second line\nthird", LinesAround.apply(text, 8, 20));
    }
}
