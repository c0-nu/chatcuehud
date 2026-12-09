package com.c0.chatcuehud.share;

import com.c0.chatcuehud.config.Origin;

import java.util.Optional;

/**
 * 確認待ちの読み込み 1 件。source は画面に出す出どころ（ファイル名、クリップボード、またはオンラインの一覧）。
 * origin はオンラインの一覧から取ったときだけ付く（base は保存するときに計算する）。
 * replaces は更新のとき、上書きの候補になる手元のプロファイル名。
 */
public record Incoming(String source, Optional<String> preferredName, Optional<String> fileName, Decoded decoded,
                       Optional<Origin> origin, Optional<String> replaces) {
    public Incoming(String source, Optional<String> preferredName, Optional<String> fileName, Decoded decoded) {
        this(source, preferredName, fileName, decoded, Optional.empty(), Optional.empty());
    }

    public static Incoming fromClipboard(String text, Optional<String> preferredName) {
        return new Incoming("", preferredName, Optional.empty(), Decode.apply(text));
    }

    public static Incoming fromFile(String fileName, String text) {
        return new Incoming(fileName, Optional.empty(), Optional.of(fileName), Decode.apply(text));
    }
}
