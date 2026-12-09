package com.c0.chatcuehud.undo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 削除したルールの履歴（新しい順）。値は不変で、変えると新しい History を返す。 */
public record History(List<Deleted> items) {
    /** これより古いものは忘れる。 */
    public static final int LIMIT = 20;

    public History {
        items = List.copyOf(items);
    }

    public static History empty() {
        return new History(List.of());
    }

    public History pushed(Deleted d) {
        List<Deleted> next = new ArrayList<>(LIMIT + 1);
        next.add(d);
        next.addAll(items.subList(0, Math.min(items.size(), LIMIT - 1)));
        return new History(next);
    }

    /** 一番新しいもの。profile を指定するとそのプロファイルの中で一番新しいもの。 */
    public Optional<Deleted> latest(Optional<String> profile) {
        return items.stream().filter(d -> profile.map(p -> p.equalsIgnoreCase(d.profile())).orElse(true)).findFirst();
    }

    public History without(Deleted d) {
        return new History(items.stream().filter(x -> x != d).toList());
    }
}
