package com.c0.chatcuehud.catalog;

import java.util.Optional;

/** 一覧の 1 件と、手元にある同じ id のプロファイル（あれば）から状態を決める。 */
public final class Compare {
    private Compare() {}

    public static State apply(Entry entry, Optional<Installed> local) {
        return local.map(l -> {
            boolean newer = !entry.version().equals(l.version());
            if (l.edited()) return newer ? State.EDITED_UPDATE : State.EDITED;
            return newer ? State.UPDATE : State.CURRENT;
        }).orElse(State.NEW);
    }
}
