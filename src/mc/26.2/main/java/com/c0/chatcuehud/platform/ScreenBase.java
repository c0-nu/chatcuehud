package com.c0.chatcuehud.platform;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 画面の描画の入口を版によらない形にそろえる殻（26.2・26.3: マウス位置と delta を引数で受ける形）。
 * 画面クラスは background(g) と frame(g, マウスX, マウスY) だけを上書きする。
 */
public abstract class ScreenBase extends Screen {
    protected ScreenBase(Component title) {
        super(title);
    }

    @Override
    public final void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        background(g);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        frame(g, mouseX, mouseY);
    }

    /** 部品より奥に描くもの。 */
    protected void background(GuiGraphicsExtractor g) {}

    /** 部品（ボタンなど）を描いたあとに重ねるもの。 */
    protected void frame(GuiGraphicsExtractor g, int mouseX, int mouseY) {}
}
