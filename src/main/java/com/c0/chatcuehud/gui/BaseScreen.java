package com.c0.chatcuehud.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Shared bits: labels next to widgets, a status line and a translucent background. */
abstract class BaseScreen extends com.c0.chatcuehud.platform.ScreenBase {
    protected static final int WHITE = 0xFFFFFFFF;
    protected static final int GRAY = 0xFFA0A0A0;
    protected static final int RED = 0xFFFF5555;
    protected static final int GREEN = 0xFF55FF55;
    protected static final int YELLOW = 0xFFFFFF55;

    protected final Screen parent;
    private final List<Label> labels = new ArrayList<>();
    private String status;
    private int statusColor;
    private long statusUntil;

    private record Label(String text, int x, int y, int color) {}

    protected BaseScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    @Override
    protected void rebuildWidgets() {
        labels.clear();
        super.rebuildWidgets();
    }

    @Override
    protected void init() {
        labels.clear();
    }

    /**
     * lang ファイルの chatcuehud.&lt;key&gt; を今の言語の文字列にする。部品は init のたびに作り直すので、
     * そのときに文字列にしてよい（言語の切り替えは設定画面の外で行うため、開いている間には変わらない）。
     */
    protected static String tr(String key, Object... args) {
        return Component.translatable("chatcuehud." + key, args).getString();
    }

    protected void label(String text, int x, int y) {
        labels.add(new Label(text, x, y, GRAY));
    }

    protected void label(String text, int x, int y, int color) {
        labels.add(new Label(text, x, y, color));
    }

    protected void status(String text, boolean ok) {
        status = text;
        statusColor = ok ? GREEN : RED;
        statusUntil = Util.getMillis() + 4000;
    }

    protected Button button(String text, int x, int y, int w, Button.OnPress onPress) {
        return addRenderableWidget(Button.builder(Component.literal(text), onPress).bounds(x, y, w, 20).build());
    }

    protected Button button(String text, String tooltip, int x, int y, int w, Button.OnPress onPress) {
        return addRenderableWidget(Button.builder(Component.literal(text), onPress)
                .bounds(x, y, w, 20).tooltip(Tooltip.create(Component.literal(tooltip))).build());
    }

    protected EditBox editBox(int x, int y, int w, String value, String hint, Consumer<String> responder) {
        EditBox box = new EditBox(font, x, y, w, 18, Component.literal(hint == null ? "" : hint));
        box.setMaxLength(2048);
        box.setValue(value == null ? "" : value);
        if (hint != null) box.setHint(Component.literal(hint).withColor(0xFF707070));
        if (responder != null) box.setResponder(responder);
        return addRenderableWidget(box);
    }

    /**
     * 幅に収まるように折り返す。空白があればそこで（英語）、無ければ文字の境目で（日本語）切る。
     */
    private static final String NO_LINE_START = "、。，．）」』】〉》！？ー…・：；";

    protected List<String> wrap(String text, int maxW) {
        List<String> lines = new ArrayList<>();
        String rest = text;
        while (!rest.isEmpty()) {
            if (font.width(rest) <= maxW) {
                lines.add(rest);
                break;
            }
            int cut = 1;
            while (cut < rest.length() && font.width(rest.substring(0, cut + 1)) <= maxW) cut++;
            int space = rest.lastIndexOf(' ', cut);
            if (space > 0) cut = space;
            // 日本語: 「。」「）」などが行の頭に来ないよう、前の文字ごと次の行へ送る（行頭禁則）。
            else while (cut > 1 && cut < rest.length() && NO_LINE_START.indexOf(rest.charAt(cut)) >= 0) cut--;
            lines.add(rest.substring(0, cut));
            rest = rest.substring(cut).stripLeading();
        }
        return lines;
    }

    protected String ellipsize(String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        while (s.length() > 1 && font.width(s + "…") > maxW) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    @Override
    protected void background(GuiGraphicsExtractor g) {
        // Dim instead of blur so the HUD overlays stay visible behind the settings.
        g.fill(0, 0, width, height, 0xE8101018);
    }

    @Override
    protected void frame(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.centeredText(font, title.getString(), width / 2, 8, WHITE);
        for (Label l : labels) g.text(font, l.text, l.x, l.y, l.color);
        if (status != null && Util.getMillis() < statusUntil) {
            g.centeredText(font, status, width / 2, 20, statusColor);
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
