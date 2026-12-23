package com.c0.chatcuehud.whole;

/** 合った範囲 [start, end) を含む行をまるごと返す（純粋）。一覧表示の {@code {message}} に使う。 */
public final class LinesAround {
    private LinesAround() {}

    public static String apply(String text, int start, int end) {
        int from = text.lastIndexOf('\n', start - 1) + 1;
        int to = text.indexOf('\n', end);
        return text.substring(from, to < 0 ? text.length() : to);
    }
}
