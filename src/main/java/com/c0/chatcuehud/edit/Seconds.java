package com.c0.chatcuehud.edit;

import java.math.BigDecimal;
import java.util.Optional;

/** 簡単設定の「秒数」欄: 秒（小数可）とミリ秒の相互変換。空欄は 0（消されるまで出したまま）。 */
public final class Seconds {
    /** 1 日。打ち間違いで桁あふれしないように上限を置く。 */
    private static final long MAX_MS = 86_400_000L;

    private Seconds() {}

    public static Optional<Long> parse(String text) {
        String t = text == null ? "" : text.trim().replace(',', '.');
        if (t.isEmpty()) return Optional.of(0L);
        try {
            long ms = new BigDecimal(t).movePointRight(3).longValue();
            return ms < 0 || ms > MAX_MS ? Optional.empty() : Optional.of(ms);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static String format(long ms) {
        return BigDecimal.valueOf(ms).movePointLeft(3).stripTrailingZeros().toPlainString();
    }
}
