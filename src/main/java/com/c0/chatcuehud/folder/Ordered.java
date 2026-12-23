package com.c0.chatcuehud.folder;

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/** ルールの並び（純粋）: 順番の一覧にあるものを先に、無いもの（手で置いたファイル）は最後に名前順で足す。 */
public final class Ordered {
    private Ordered() {}

    public static List<String> apply(List<String> order, Collection<String> present) {
        return Stream.concat(
                order.stream().filter(present::contains),
                present.stream().sorted(String.CASE_INSENSITIVE_ORDER.thenComparing(String::compareTo))).distinct().toList();
    }
}
