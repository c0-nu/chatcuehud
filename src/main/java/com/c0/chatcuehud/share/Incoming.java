package com.c0.chatcuehud.share;

import java.util.Optional;

/** 確認待ちの読み込み 1 件。source は画面に出す出どころ（ファイル名、またはクリップボード）。 */
public record Incoming(String source, Optional<String> preferredName, Optional<String> fileName, Decoded decoded) {
    public static Incoming fromClipboard(String text, Optional<String> preferredName) {
        return new Incoming("", preferredName, Optional.empty(), Decode.apply(text));
    }

    public static Incoming fromFile(String fileName, String text) {
        return new Incoming(fileName, Optional.empty(), Optional.of(fileName), Decode.apply(text));
    }
}
