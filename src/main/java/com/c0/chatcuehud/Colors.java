package com.c0.chatcuehud;

import java.util.Locale;
import java.util.Map;

public final class Colors {
    private static final Map<String, Integer> NAMED = Map.ofEntries(
            Map.entry("black", 0xFF000000), Map.entry("dark_blue", 0xFF0000AA),
            Map.entry("dark_green", 0xFF00AA00), Map.entry("dark_aqua", 0xFF00AAAA),
            Map.entry("dark_red", 0xFFAA0000), Map.entry("dark_purple", 0xFFAA00AA),
            Map.entry("gold", 0xFFFFAA00), Map.entry("gray", 0xFFAAAAAA),
            Map.entry("dark_gray", 0xFF555555), Map.entry("blue", 0xFF5555FF),
            Map.entry("green", 0xFF55FF55), Map.entry("aqua", 0xFF55FFFF),
            Map.entry("red", 0xFFFF5555), Map.entry("light_purple", 0xFFFF55FF),
            Map.entry("yellow", 0xFFFFFF55), Map.entry("white", 0xFFFFFFFF));

    private Colors() {}

    /** Parses "#RRGGBB", "#AARRGGBB" or a Minecraft color name into ARGB. */
    public static int parse(String s, int fallback) {
        if (s == null) return fallback;
        String v = s.trim().toLowerCase(Locale.ROOT);
        Integer named = NAMED.get(v);
        if (named != null) return named;
        if (v.startsWith("#")) v = v.substring(1);
        else if (v.startsWith("0x")) v = v.substring(2);
        try {
            long n = Long.parseLong(v, 16);
            if (v.length() == 6) return (int) (0xFF000000L | n);
            if (v.length() == 8) return (int) n;
        } catch (NumberFormatException ignored) {}
        return fallback;
    }
}
