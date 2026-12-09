package com.c0.chatcuehud.watch;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 前回と今回の「キー → 見えている文字」を比べ、新しく出たか文字が変わったキーを今回の順で返す。
 * 消えたものは返さない（消えたことでは照合しない）。ボスバー・スコアボード・Tab の監視で使う。
 */
public final class Changed {
    private Changed() {}

    public static <K> List<K> apply(Map<K, String> before, Map<K, String> now) {
        return now.entrySet().stream()
                .filter(e -> !e.getValue().isEmpty() && !Objects.equals(before.get(e.getKey()), e.getValue()))
                .map(Map.Entry::getKey)
                .toList();
    }
}
