package com.c0.chatcuehud.trash;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** 保持期間を過ぎたもの（完全に削除してよいもの）を選ぶ。 */
public final class Expired {
    /** ゴミ箱に残す期間。 */
    public static final Duration KEEP = Duration.ofDays(30);

    private Expired() {}

    public static List<Entry> apply(List<Entry> entries, Instant now) {
        Instant limit = now.minus(KEEP);
        return entries.stream().filter(e -> e.deletedAt().isBefore(limit)).toList();
    }
}
