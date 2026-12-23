package com.c0.chatcuehud.trash;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrashTest {
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");
    private static final Instant T = Instant.parse("2026-12-09T07:13:41.123Z");

    @Test
    void fileNameRoundTrip() {
        String fn = Format.apply("hypixel-healer.v2", T, TOKYO);
        assertEquals("hypixel-healer.v2@20261209-161341-123", fn);
        assertEquals(Optional.of(new Entry("hypixel-healer.v2", T, fn)), Parse.apply(fn, TOKYO));
        // 1 つの JSON だった頃に捨てたもの。
        assertEquals(Optional.of(new Entry("hypixel-healer.v2", T, fn + ".json")), Parse.apply(fn + ".json", TOKYO));
    }

    @Test
    void ignoresOtherFiles() {
        assertEquals(Optional.empty(), Parse.apply("notes.txt", TOKYO));
        assertEquals(Optional.empty(), Parse.apply("plain.json", TOKYO));
        assertEquals(Optional.empty(), Parse.apply("@20261209-161341-123.json", TOKYO));
        assertEquals(Optional.empty(), Parse.apply("a@yesterday.json", TOKYO));
    }

    @Test
    void expiresAfterThirtyDays() {
        Entry fresh = new Entry("a", T.minus(Duration.ofDays(29)), "a");
        Entry old = new Entry("b", T.minus(Duration.ofDays(31)), "b");
        assertEquals(List.of(old), Expired.apply(List.of(fresh, old), T));
    }
}
