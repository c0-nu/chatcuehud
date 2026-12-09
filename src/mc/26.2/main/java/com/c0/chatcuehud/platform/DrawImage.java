package com.c0.chatcuehud.platform;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** 登録済みの画像を (x, y) から w×h で描く（26.2・26.3: RenderPipelines.GUI_TEXTURED）。 */
public final class DrawImage {
    private DrawImage() {}

    public static void apply(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int argb) {
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, w, h, argb);
    }
}
