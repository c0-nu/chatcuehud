package com.c0.chatcuehud.platform;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 画面の描画の入口を版によらない形にそろえる殻（26.4: マウス位置は GuiGraphicsExtractor から取る形）。
 * 画面クラスは background(g) と frame(g, マウスX, マウスY) だけを上書きする。
 */
public abstract class ScreenBase extends Screen {
    protected ScreenBase(Component title) {
        super(title);
    }

    @Override
    public final void extractBackground(GuiGraphicsExtractor g) {
        background(g);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        frame(g, g.mouseX(), g.mouseY());
    }

    /** 部品より奥に描くもの。 */
    protected void background(GuiGraphicsExtractor g) {}

    /** 部品（ボタンなど）を描いたあとに重ねるもの。 */
    protected void frame(GuiGraphicsExtractor g, int mouseX, int mouseY) {}
}
