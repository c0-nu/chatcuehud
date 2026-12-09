package com.c0.chatcuehud.share;

import com.c0.chatcuehud.config.Profile;

import java.util.Optional;

/**
 * 読み込むプロファイルの名前の候補。優先順: 指定された名前 → 出力時の名前 → ファイル名 → "imported"。
 * 重複を避ける（-2 を付ける）のはファイルを見る呼び出し側の仕事。
 */
public final class SuggestName {
    private SuggestName() {}

    public static String apply(Optional<String> preferred, Optional<String> fileName, Profile decoded) {
        return preferred.filter(s -> !s.isBlank())
                .or(() -> Optional.ofNullable(decoded.exportName).filter(s -> !s.isBlank()))
                .or(() -> fileName.map(SuggestName::stem).filter(s -> !s.isBlank()))
                .orElse("imported");
    }

    /** "hypixel-20261116-120000.json" → "hypixel"（出力時に付く日時も外す）。 */
    private static String stem(String fileName) {
        return fileName.replaceAll("\\.(json|txt)$", "").replaceAll("-\\d{8}-\\d{6}$", "");
    }
}
