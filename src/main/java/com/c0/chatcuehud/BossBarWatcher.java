package com.c0.chatcuehud;

import com.c0.chatcuehud.mixin.BossHealthOverlayAccessor;
import com.c0.chatcuehud.source.Source;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Checks boss bar names every tick and runs the rules when one appears or changes. */
final class BossBarWatcher {
    /** Game thread only. 前回見えていた名前。 */
    private static Map<UUID, String> seen = Map.of();

    private BossBarWatcher() {}

    static void tick(Minecraft mc) {
        Map<UUID, Component> now = new LinkedHashMap<>();
        if (mc.level != null) {
            ((BossHealthOverlayAccessor) mc.gui.hud.getBossOverlay()).chatcuehud$events()
                    .forEach((id, bar) -> now.put(id, bar.getName()));
        }
        seen = Watched.fire(seen, now, Source.BOSSBAR);
    }
}
