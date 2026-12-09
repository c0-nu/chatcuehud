package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.share.Decoded;
import com.c0.chatcuehud.share.Warning;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** 読み込み確認の値（注意・失敗）を、画面に出す文に変える。状態は持たない。 */
final class DescribeImport {
    private DescribeImport() {}

    static Component warning(Warning w) {
        return switch (w) {
            case Warning.ChangesChat c -> Component.translatable("chatcuehud.import.warn.changes_chat", c.rule(), kinds(c));
            case Warning.BadPattern b -> Component.translatable("chatcuehud.import.warn.bad_pattern", b.rule(), b.error());
            case Warning.SlowPattern s -> Component.translatable("chatcuehud.import.warn.slow_pattern", s.rule());
            case Warning.MissingImage m -> Component.translatable("chatcuehud.import.warn.missing_image", m.rule(), m.file());
            case Warning.PlaysSound p -> Component.translatable("chatcuehud.import.warn.sound", p.rule(), p.sound());
        };
    }

    static Component failure(Decoded.Failed f) {
        String key = "chatcuehud.import.failure." + switch (f.failure()) {
            case EMPTY -> "empty";
            case BAD_CODE -> "bad_code";
            case BAD_JSON -> "bad_json";
            case NO_RULES -> "no_rules";
            case UNREADABLE -> "unreadable";
            case TOO_LARGE -> "too_large";
        };
        return Component.translatable("chatcuehud.import.failed", Component.translatable(key, f.detail()));
    }

    private static String kinds(Warning.ChangesChat c) {
        List<String> parts = new ArrayList<>();
        if (c.hides()) parts.add(Component.translatable("chatcuehud.import.warn.hide").getString());
        if (c.replaces()) parts.add(Component.translatable("chatcuehud.import.warn.replace").getString());
        if (c.recolors()) parts.add(Component.translatable("chatcuehud.import.warn.recolor").getString());
        return String.join(" / ", parts);
    }
}
