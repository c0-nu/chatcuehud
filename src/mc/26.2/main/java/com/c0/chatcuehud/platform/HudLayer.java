package com.c0.chatcuehud.platform;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.Consumer;

/** HUD に描く関数を Fabric の HudElement に包む（26.2・26.3: delta も受け取る形。使わないので捨てる）。 */
public final class HudLayer {
    private HudLayer() {}

    public static HudElement of(Consumer<GuiGraphicsExtractor> draw) {
        return (g, delta) -> draw.accept(g);
    }
}
