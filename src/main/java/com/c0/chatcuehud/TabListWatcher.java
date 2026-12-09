package com.c0.chatcuehud;

import com.c0.chatcuehud.mixin.PlayerTabOverlayAccessor;
import com.c0.chatcuehud.source.Source;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Checks the Tab list (header, footer and player names) even while it isn't open.
 * A line runs the rules when it appears or its text changes.
 */
final class TabListWatcher {
    /** 名前の行は人数が多いと重いので 5 tick（0.25 秒）ごと。ヘッダー・フッターは毎 tick。 */
    private static final int NAMES_EVERY = 5;

    /** Game thread only. */
    private static Map<String, String> header = Map.of();
    private static Map<UUID, String> names = Map.of();
    private static int ticks;

    private TabListWatcher() {}

    static void tick(Minecraft mc) {
        var connection = mc.getConnection();
        boolean inGame = mc.level != null && connection != null;
        PlayerTabOverlay tab = mc.gui.hud.getTabList();

        Map<String, Component> nowHeader = new LinkedHashMap<>();
        if (inGame) {
            var acc = (PlayerTabOverlayAccessor) tab;
            addLines(nowHeader, "h", acc.chatcuehud$header());
            addLines(nowHeader, "f", acc.chatcuehud$footer());
        }
        header = Watched.fire(header, nowHeader, Source.TAB_HEADER);

        if (inGame && ++ticks % NAMES_EVERY != 0) return;
        Map<UUID, Component> nowNames = new LinkedHashMap<>();
        if (inGame) connection.getListedOnlinePlayers().forEach(p -> nowNames.put(p.getProfile().id(), tab.getNameForDisplay(p)));
        names = Watched.fire(names, nowNames, Source.TAB_LIST);
    }

    /** ヘッダー・フッターは改行で複数行になるので、1 行ずつ別の文字として扱う。 */
    private static void addLines(Map<String, Component> out, String prefix, Component text) {
        if (text == null) return;
        String[] lines = text.getString().split("\n");
        for (int i = 0; i < lines.length; i++) out.put(prefix + i, Component.literal(lines[i]));
    }
}
