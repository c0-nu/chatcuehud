package com.c0.chatcuehud.config;

import java.util.ArrayList;
import java.util.List;

/** One set of rules: config/chatcuehud/profiles/<name>.json. Any number can be on at once. */
public class Profile {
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
}
