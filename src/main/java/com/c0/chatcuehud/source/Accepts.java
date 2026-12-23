package com.c0.chatcuehud.source;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** Whether a rule's {@code source} value accepts text from the given place. */
public final class Accepts {
    /**
     * "all"（と未知の値・未設定）が受け取るもの。スコアボードと Tab は入れない:
     * 既存のルールが新しい場所の文字にまで反応し始めないようにするため（設定ファイルの互換、ガイドライン §5-B）。
     */
    private static final Set<Source> ALL = EnumSet.of(
            Source.CHAT, Source.SYSTEM, Source.ACTIONBAR, Source.TITLE, Source.SUBTITLE, Source.BOSSBAR);

    private Accepts() {}

    public static boolean apply(String wanted, Source actual) {
        if (wanted == null) return ALL.contains(actual);
        return switch (wanted.toLowerCase(Locale.ROOT)) {
            case "chat" -> actual == Source.CHAT;
            case "system", "game" -> actual == Source.SYSTEM;
            case "actionbar" -> actual == Source.ACTIONBAR;
            case "title" -> actual == Source.TITLE;
            case "subtitle" -> actual == Source.SUBTITLE;
            case "bossbar" -> actual == Source.BOSSBAR;
            case "scoreboard" -> actual == Source.SCOREBOARD;
            case "scoreboardtitle" -> actual == Source.SCOREBOARD_TITLE;
            case "tabheader" -> actual == Source.TAB_HEADER;
            case "tablist" -> actual == Source.TAB_LIST;
            case "tabwhole" -> actual == Source.TAB_WHOLE;
            default -> ALL.contains(actual);
        };
    }
}
