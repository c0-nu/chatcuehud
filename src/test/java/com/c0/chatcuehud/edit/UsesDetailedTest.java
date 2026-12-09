package com.c0.chatcuehud.edit;

import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Rule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsesDetailedTest {
    @Test
    void plainRuleIsSimple() {
        Rule r = new Rule();
        r.show = new Overlay();
        r.show.text = "Boss!";
        r.show.durationMs = 5000;
        r.show.anchor = "top";
        assertFalse(UsesDetailed.apply(r));
    }

    @Test
    void detailedFieldsAreNoticed() {
        Rule count = new Rule();
        count.count = 3;
        assertTrue(UsesDetailed.apply(count));

        Rule image = new Rule();
        image.show = new Overlay();
        image.show.image = "boss.png";
        assertTrue(UsesDetailed.apply(image));

        Rule hide = new Rule();
        hide.cancelMessage = true;
        assertTrue(UsesDetailed.apply(hide));
    }
}
