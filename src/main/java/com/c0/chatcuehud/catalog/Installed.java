package com.c0.chatcuehud.catalog;

/**
 * 手元にある、一覧から入れたプロファイル 1 つ。
 *
 * @param version     入れたときの版（Origin.version）
 * @param base        入れたときの中身の値（Origin.base）
 * @param fingerprint 今の中身の値（{@link Fingerprint}）
 */
public record Installed(String profile, String id, String version, String base, String fingerprint) {
    public boolean edited() {
        return !base.equals(fingerprint);
    }
}
