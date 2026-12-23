package com.c0.chatcuehud.folder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 保存する順番の一覧を作る（純粋）。読めなかったファイル（kept）は今のルールには出てこないが、
 * 直したときに元の場所へ戻るよう、前の一覧で直前にあったものの後ろに残す。
 */
public final class KeepPlaces {
    private KeepPlaces() {}

    public static List<String> apply(List<String> now, List<String> before, Set<String> kept) {
        List<String> out = new ArrayList<>(now);
        int at = 0;
        for (String name : before) {
            int i = out.indexOf(name);
            if (i >= 0) at = i + 1;
            else if (kept.contains(name)) out.add(at++, name);
        }
        return List.copyOf(out);
    }
}
