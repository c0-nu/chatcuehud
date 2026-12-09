package com.c0.chatcuehud.trash;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/** ゴミ箱のファイル名を読む。形の違うファイル（利用者が手で置いたものなど）は空。 */
public final class Parse {
    private Parse() {}

    public static Optional<Entry> apply(String fileName, ZoneId zone) {
        if (!fileName.endsWith(".json")) return Optional.empty();
        String stem = fileName.substring(0, fileName.length() - 5);
        int at = stem.lastIndexOf(Format.SEPARATOR);
        if (at <= 0) return Optional.empty();
        try {
            LocalDateTime time = LocalDateTime.parse(stem.substring(at + 1), Format.TIME);
            return Optional.of(new Entry(stem.substring(0, at), time.atZone(zone).toInstant(), fileName));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }
}
