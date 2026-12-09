package com.c0.chatcuehud.catalog;

import com.c0.chatcuehud.config.Profile;

import java.util.List;
import java.util.Map;

/** 手元のプロファイルのうち、一覧から入れたもの（取得元のあるもの）を名前順に並べる。 */
public final class InstalledOf {
    private InstalledOf() {}

    public static List<Installed> apply(Map<String, Profile> profiles) {
        return profiles.entrySet().stream()
                .filter(e -> e.getValue().origin != null && e.getValue().origin.id != null)
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new Installed(e.getKey(), e.getValue().origin.id,
                        String.valueOf(e.getValue().origin.version), String.valueOf(e.getValue().origin.base),
                        Fingerprint.apply(e.getValue())))
                .toList();
    }
}
