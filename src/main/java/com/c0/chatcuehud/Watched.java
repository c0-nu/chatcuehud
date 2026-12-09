package com.c0.chatcuehud;

import com.c0.chatcuehud.source.Source;
import com.c0.chatcuehud.watch.Changed;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 監視（ボスバー・スコアボード・Tab）の共通の出口: 前回から新しく出た／変わった文字だけをルールに渡し、
 * 次回比べるための「キー → 文字」を返す。差分の計算は純粋な {@link Changed}。
 */
final class Watched {
    private Watched() {}

    static <K> Map<K, String> fire(Map<K, String> before, Map<K, Component> now, Source source) {
        Map<K, String> text = new LinkedHashMap<>();
        now.forEach((k, c) -> text.put(k, c.getString()));
        Changed.apply(before, text).forEach(k -> TriggerEngine.process(now.get(k), "", source));
        return Map.copyOf(text);
    }
}
