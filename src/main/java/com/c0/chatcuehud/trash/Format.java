package com.c0.chatcuehud.trash;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * ゴミ箱のファイル名を作る: {@code <プロファイル名>@<yyyyMMdd-HHmmss-SSS>.json}。
 * プロファイル名に {@code @} は使えないので、区切りとして曖昧にならない。
 */
public final class Format {
    static final String SEPARATOR = "@";
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private Format() {}

    public static String apply(String profile, Instant deletedAt, ZoneId zone) {
        return profile + SEPARATOR + TIME.format(deletedAt.atZone(zone)) + ".json";
    }
}
