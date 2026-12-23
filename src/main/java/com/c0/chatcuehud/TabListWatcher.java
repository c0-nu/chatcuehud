package com.c0.chatcuehud;

import com.c0.chatcuehud.mixin.PlayerTabOverlayAccessor;
import com.c0.chatcuehud.source.Source;
import com.c0.chatcuehud.whole.Join;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Checks the Tab list (header, footer and player names) even while it isn't open.
 * A line runs the rules when it appears or its text changes.
 * The whole list, joined in the order it is drawn, also feeds the live lists ("tabWhole" rules).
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
        LiveLists.update(() -> inGame && mc.player != null ? whole(tab) : "", Source.TAB_WHOLE);
    }

    /** 画面に出る順（ヘッダー、名前を上から下・左の列から、フッター）につないだ文字。 */
    private static String whole(PlayerTabOverlay tab) {
        var acc = (PlayerTabOverlayAccessor) tab;
        return Join.apply(Stream.of(
                lines(acc.chatcuehud$header()),
                acc.chatcuehud$players().stream().map(p -> tab.getNameForDisplay(p).getString()),
                lines(acc.chatcuehud$footer())).flatMap(s -> s).toList());
    }

    private static Stream<String> lines(Component text) {
        return text == null ? Stream.empty() : text.getString().lines();
    }

    /** ヘッダー・フッターは改行で複数行になるので、1 行ずつ別の文字として扱う。 */
    private static void addLines(Map<String, Component> out, String prefix, Component text) {
        if (text == null) return;
        String[] lines = text.getString().split("\n");
        for (int i = 0; i < lines.length; i++) out.put(prefix + i, Component.literal(lines[i]));
    }
}
