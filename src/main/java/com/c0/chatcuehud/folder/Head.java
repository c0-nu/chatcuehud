package com.c0.chatcuehud.folder;

import com.c0.chatcuehud.config.Origin;
import com.c0.chatcuehud.config.Profile;

import java.util.ArrayList;
import java.util.List;

/** profile.json の形（ルール以外の設定と、ルールの順番）。Gson が読み書きする境界の型。 */
public class Head {
    public boolean enabled = true;
    public String description = "";
    public List<String> servers = new ArrayList<>();
    /** ルールのファイル名（.json なし）を判定する順に。ここに無いファイルは最後に名前順で足される。 */
    public List<String> order = new ArrayList<>();
    public Origin origin = null;

    public static Head of(Profile p, List<String> order) {
        Head h = new Head();
        h.enabled = p.enabled;
        h.description = p.description;
        h.servers = p.servers;
        h.order = order;
        h.origin = p.origin;
        return h;
    }

    /** ルールの入っていないプロファイル。 */
    public Profile toProfile() {
        Profile p = new Profile();
        p.enabled = enabled;
        p.description = description;
        p.servers = servers;
        p.origin = origin;
        return p;
    }
}
