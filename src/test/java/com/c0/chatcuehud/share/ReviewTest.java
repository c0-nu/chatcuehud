package com.c0.chatcuehud.share;

import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.config.Sound;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewTest {
    private static Rule rule(String name, String pattern) {
        Rule r = new Rule();
        r.name = name;
        r.pattern = pattern;
        return r;
    }

    private static Reviewed review(Set<String> images, Rule... rules) {
        Profile p = new Profile();
        p.rules = List.of(rules);
        return Review.apply(p, images);
    }

    @Test
    void plainProfileHasNoWarningsAndStartsOn() {
        Reviewed r = review(Set.of(), rule("a", "^Your (\\w+) ULTIMATE"), rule("b", "{player} died"));
        assertEquals(List.of("a", "b"), r.ruleNames());
        assertTrue(r.warnings().isEmpty());
        assertTrue(r.enableByDefault());
    }

    @Test
    void chatChangesAreRiskyAndStartOff() {
        Rule hide = rule("hide", "spam");
        hide.cancelMessage = true;
        Rule color = rule("color", "x");
        color.chatColor = "gold";
        Reviewed r = review(Set.of(), hide, color);
        var first = assertInstanceOf(Warning.ChangesChat.class, r.warnings().get(0));
        assertTrue(first.hides());
        assertFalse(first.replaces());
        assertInstanceOf(Warning.ChangesChat.class, r.warnings().get(1));
        assertFalse(r.enableByDefault());
    }

    @Test
    void brokenAndSlowPatterns() {
        Reviewed r = review(Set.of(), rule("bad", "(unclosed"), rule("slow", "(.*a){25}$"));
        assertInstanceOf(Warning.BadPattern.class, r.warnings().get(0));
        assertInstanceOf(Warning.SlowPattern.class, r.warnings().get(1));
        assertFalse(r.enableByDefault());
    }

    @Test
    void nonRegexMatchesAreNotCompiled() {
        Rule r = rule("contains", "(unclosed");
        r.match = "contains";
        assertTrue(review(Set.of(), r).warnings().isEmpty());
    }

    @Test
    void imagesAndSoundsAreNotedButNotRisky() {
        Rule r = rule("pic", "x");
        r.show = new Overlay();
        r.show.image = "icons/wish.png";
        r.show.endSound = new Sound();
        r.sound = new Sound();
        Reviewed missing = review(Set.of(), r);
        assertEquals(3, missing.warnings().size());
        assertInstanceOf(Warning.MissingImage.class, missing.warnings().get(0));
        assertTrue(missing.enableByDefault());
        assertEquals(2, review(Set.of("icons/wish.png"), r).warnings().size());
    }

    @Test
    void suggestedNamePriority() {
        Profile p = new Profile();
        assertEquals("mine", SuggestName.apply(Optional.of("mine"), Optional.of("f.json"), p));
        assertEquals("f", SuggestName.apply(Optional.of(" "), Optional.of("f.json"), p));
        assertEquals("hypixel", SuggestName.apply(Optional.empty(), Optional.of("hypixel-20261116-120000.json"), p));
        p.exportName = "exported";
        assertEquals("exported", SuggestName.apply(Optional.empty(), Optional.of("f.json"), p));
        assertEquals("imported", SuggestName.apply(Optional.empty(), Optional.empty(), new Profile()));
    }
}
