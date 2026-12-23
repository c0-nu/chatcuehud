package com.c0.chatcuehud.whole;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 画面の行を上から順につないだ 1 つの文字にする（純粋）。
 * 行頭・行末の空白と「§a」のような色の記号は、パターンを書きやすいように取り除く。空の行は空行として残す。
 */
public final class Join {
    private static final Pattern COLOR_CODE = Pattern.compile("§.");

    private Join() {}

    public static String apply(List<String> lines) {
        return lines.stream()
                .map(l -> COLOR_CODE.matcher(l).replaceAll("").strip())
                .collect(Collectors.joining("\n"));
    }
}
