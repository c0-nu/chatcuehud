package com.c0.chatcuehud.catalog;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** 一覧を index.json の文字列にする。{@link ReadIndex} の逆。 */
public final class WriteIndex {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private WriteIndex() {}

    public static String apply(Index index) {
        return GSON.toJson(index) + "\n";
    }
}
