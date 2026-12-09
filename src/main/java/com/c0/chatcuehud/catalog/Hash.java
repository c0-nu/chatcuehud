package com.c0.chatcuehud.catalog;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** バイト列の SHA-256（小文字の 16 進）。一覧の version とファイルの照合に使う。 */
public final class Hash {
    private Hash() {}

    public static String apply(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 はすべての JDK にある。無ければ実行環境の不具合（§5-A の例外）。
            throw new IllegalStateException(e);
        }
    }
}
