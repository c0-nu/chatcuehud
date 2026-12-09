package com.c0.chatcuehud.catalog;

import java.util.List;

/**
 * オンラインの一覧（profiles/index.json）の 1 件。
 *
 * @param version     ファイルの中身の SHA-256（16 進）。変われば更新がある。
 * @param changesChat チャットを隠す・書き換える・色を変えるルールを含む。
 */
public record Entry(String id, String name, String description, List<String> servers,
                    int rules, String version, long size, boolean changesChat) {
    public Entry {
        servers = List.copyOf(servers);
    }

    /** 一覧のファイルの置き場所。id から作る（一覧に書かれた道筋は使わない）。 */
    public String path() {
        return "profiles/" + id + ".json";
    }
}
