package com.c0.chatcuehud.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One set of rules: config/chatcuehud/profiles/<name>/ (see ProfileFolder). Any number can be on at once. */
public class Profile {
    /** 保存してあるルール 1 つ分の名前と中身。 */
    record Saved(String name, String json) {}

    /** Manual on/off switch. */
    public boolean enabled = true;
    public String description = "";
    /**
     * If not empty, the profile only works on these servers (e.g. "hypixel.net" also matches
     * mc.hypixel.net). Empty = works everywhere, including singleplayer.
     */
    public List<String> servers = new ArrayList<>();
    public List<Rule> rules = new ArrayList<>();
    /** Only present in exported files / share codes: the name the profile had. */
    public String exportName = null;
    /** オンラインの一覧から入れたときだけ付く取得元。無ければ null（今までと同じ）。 */
    public Origin origin = null;
    /**
     * フォルダに保存してあるルールのファイル名 → 最後に読み書きした中身（ルールの順）。JSON には書かない。
     * 変わったものだけを書き、読み込んでいないファイルに触らないために使う。
     */
    final transient Map<String, Saved> files = new LinkedHashMap<>();
}
