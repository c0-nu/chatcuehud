package com.c0.chatcuehud.share;

import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecodeTest {
    private static Profile ok(String text) {
        return assertInstanceOf(Decoded.Ok.class, Decode.apply(text)).profile();
    }

    private static Decoded.Failure failure(String text) {
        return assertInstanceOf(Decoded.Failed.class, Decode.apply(text)).failure();
    }

    @Test
    void shareCodeRoundTrip() {
        Profile p = new Profile();
        p.servers = List.of("hypixel.net");
        Rule r = new Rule();
        r.name = "wish";
        r.pattern = "Your Wish healed you";
        p.rules = List.of(r);
        p.exportName = "healer";

        String code = Encode.apply(p);
        assertTrue(code.startsWith("CUE1:"));
        Profile back = ok(code);
        assertEquals("healer", back.exportName);
        assertEquals(List.of("hypixel.net"), back.servers);
        assertEquals("wish", back.rules.getFirst().name);
    }

    @Test
    void oldPrefixIsStillRead() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(bytes)) {
            gz.write("{\"rules\":[{\"name\":\"old\",\"pattern\":\"x\"}]}".getBytes(StandardCharsets.UTF_8));
        }
        Profile p = ok("CT1:" + Base64.getEncoder().encodeToString(bytes.toByteArray()));
        assertEquals("old", p.rules.getFirst().name);
    }

    @Test
    void ruleArrayAndSingleRuleBecomeProfiles() {
        assertEquals(2, ok("[{\"name\":\"a\",\"pattern\":\"a\"},{\"name\":\"b\",\"pattern\":\"b\"}]").rules.size());
        assertEquals("one", ok("{\"name\":\"one\",\"pattern\":\"x\"}").rules.getFirst().name);
    }

    @Test
    void missingListsAreFilledIn() {
        Profile p = ok("{\"rules\":[{\"name\":\"a\",\"pattern\":\"a\",\"hide\":null,\"count\":0}],\"servers\":null}");
        assertTrue(p.servers.isEmpty());
        assertTrue(p.rules.getFirst().hide.isEmpty());
        assertEquals(1, p.rules.getFirst().count);
    }

    @Test
    void failuresAreValues() {
        assertEquals(Decoded.Failure.EMPTY, failure("  "));
        assertEquals(Decoded.Failure.EMPTY, failure(null));
        assertEquals(Decoded.Failure.BAD_CODE, failure("CUE1:not-base64!!"));
        assertEquals(Decoded.Failure.BAD_JSON, failure("{oops"));
        assertEquals(Decoded.Failure.NO_RULES, failure("{\"hello\": 1}"));
        // 利用者に見せる detail は位置だけ（例外名を出さない）。
        String detail = assertInstanceOf(Decoded.Failed.class, Decode.apply("{\"a\": [1,}")).detail();
        assertTrue(detail.matches("\\d+:\\d+|"), detail);
    }
}
