package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.Commands;
import com.c0.chatcuehud.OverlayHud;
import com.c0.chatcuehud.OverlayManager;
import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Rule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * Drag an overlay to where it should appear. With "Auto" the anchor follows the screen region
 * the overlay is dropped in, so the position survives GUI-scale and window-size changes.
 */
public class PositionScreen extends BaseScreen {
    private final Rule rule;
    private final Overlay ov;
    private final Runnable onSave;
    private final String origAnchor;
    private final int origX, origY;

    private boolean autoAnchor = true;
    private boolean dragging;
    private double grabX, grabY;
    private int grabOffX, grabOffY;
    private OverlayHud.Box box;
    private boolean showButtons = true;

    public PositionScreen(Screen parent, Rule rule, Runnable onSave) {
        super(Component.translatable("chatcuehud.pos.title", rule.name), parent);
        this.rule = rule;
        if (rule.show == null) rule.show = new Overlay();
        this.ov = rule.show;
        this.onSave = onSave;
        this.origAnchor = ov.anchor;
        this.origX = ov.offsetX;
        this.origY = ov.offsetY;
    }

    @Override
    protected void init() {
        super.init();
        if (!showButtons) return;
        int bw = 70;
        int total = bw * 5 + 8;
        int x = (width - total) / 2;
        int y = height / 2 + 30;
        button(tr(autoAnchor ? "pos.auto" : "pos.fixed"), tr("pos.auto.tip"), x, y, bw, b -> {
            autoAnchor = !autoAnchor;
            b.setMessage(Component.literal(tr(autoAnchor ? "pos.auto" : "pos.fixed")));
        });
        button(tr("pos.next_anchor"), tr("pos.next_anchor.tip"), x + (bw + 2), y, bw, b -> {
            List<String> anchors = Commands.ANCHORS;
            int i = anchors.indexOf(anchor());
            setAnchorKeepingPosition(anchors.get((i + 1) % anchors.size()));
        });
        button(tr("pos.reset"), x + (bw + 2) * 2, y, bw, b -> {
            ov.offsetX = 0;
            ov.offsetY = 0;
        });
        button("§a" + tr("pos.done"), x + (bw + 2) * 3, y, bw, b -> done());
        button(tr("pos.cancel"), x + (bw + 2) * 4, y, bw, b -> {
            ov.anchor = origAnchor;
            ov.offsetX = origX;
            ov.offsetY = origY;
            onClose();
        });
    }

    @Override
    public void added() {
        super.added();
        OverlayHud.suppressed = true;
    }

    @Override
    public void removed() {
        OverlayHud.suppressed = false;
        super.removed();
    }

    private String anchor() {
        return ov.anchor == null ? "center" : ov.anchor.toLowerCase(Locale.ROOT);
    }

    private void done() {
        if (onSave != null) onSave.run();
        onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Keep the world visible so the overlay can be placed against the real view.
        if (minecraft.level == null) g.fill(0, 0, width, height, 0xFF202028);
        int guide = 0x30FFFFFF;
        g.fill(width / 3, 0, width / 3 + 1, height, guide);
        g.fill(width * 2 / 3, 0, width * 2 / 3 + 1, height, guide);
        g.fill(0, height / 3, width, height / 3 + 1, guide);
        g.fill(0, height * 2 / 3, width, height * 2 / 3 + 1, guide);
        g.fill(width / 2, 0, width / 2 + 1, height, 0x50FFFF55);
        g.fill(0, height / 2, width, height / 2 + 1, 0x50FFFF55);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        String text = ov.text == null || ov.text.isEmpty() ? rule.name : ov.text;
        OverlayManager.Active preview = OverlayManager.preview(ov.id, ov, text);
        OverlayHud.drawTint(g, preview, Util.getMillis(), true);
        box = OverlayHud.draw(g, preview, Util.getMillis(), null, true);
        if (box != null) {
            boolean hot = dragging || box.contains(mouseX, mouseY);
            int c = hot ? 0xFFFFFF55 : 0xA0FFFFFF;
            int p = OverlayHud.PADDING;
            int x1 = box.x() - p, y1 = box.y() - p, x2 = box.x() + box.w() + p, y2 = box.y() + box.h() + p;
            g.fill(x1, y1, x2, y1 + 1, c);
            g.fill(x1, y2 - 1, x2, y2, c);
            g.fill(x1, y1, x1 + 1, y2, c);
            g.fill(x2 - 1, y1, x2, y2, c);
        }
        String a = anchor();
        String info = tr("pos.info", Commands.ANCHORS.contains(a) ? tr("anchor." + a) : a, ov.offsetX, ov.offsetY);
        g.centeredText(font, info, width / 2, 20, 0xFFFFFF55);
        g.centeredText(font, tr("pos.help"), width / 2, height - 12, 0xFFC0C0C0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (event.button() == 0 && box != null && box.contains(event.x(), event.y())) {
            dragging = true;
            grabX = event.x();
            grabY = event.y();
            grabOffX = ov.offsetX;
            grabOffY = ov.offsetY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging) {
            ov.offsetX = grabOffX + (int) Math.round(event.x() - grabX);
            ov.offsetY = grabOffY + (int) Math.round(event.y() - grabY);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) {
            dragging = false;
            if (autoAnchor) applyAutoAnchor();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int step = event.hasShiftDown() ? 10 : 1;
        switch (event.key()) {
            case GLFW.GLFW_KEY_LEFT -> ov.offsetX -= step;
            case GLFW.GLFW_KEY_RIGHT -> ov.offsetX += step;
            case GLFW.GLFW_KEY_UP -> ov.offsetY -= step;
            case GLFW.GLFW_KEY_DOWN -> ov.offsetY += step;
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                done();
                return true;
            }
            case GLFW.GLFW_KEY_H -> {
                showButtons = !showButtons;
                rebuildWidgets();
                return true;
            }
            default -> {
                return super.keyPressed(event);
            }
        }
        return true;
    }

    /** Picks the anchor of the screen third the overlay's centre is in, keeping it where it is. */
    private void applyAutoAnchor() {
        if (box == null) return;
        double cx = box.x() + box.w() / 2.0;
        double cy = box.y() + box.h() / 2.0;
        String col = cx < width / 3.0 ? "left" : cx > width * 2 / 3.0 ? "right" : "";
        String row = cy < height / 3.0 ? "top" : cy > height * 2 / 3.0 ? "bottom" : "";
        String a = row.isEmpty() && col.isEmpty() ? "center" : row.isEmpty() ? col : col.isEmpty() ? row : row + "_" + col;
        setAnchorKeepingPosition(a);
    }

    private void setAnchorKeepingPosition(String newAnchor) {
        if (box == null) {
            ov.anchor = newAnchor;
            return;
        }
        ov.offsetX = box.x() - OverlayHud.baseX(newAnchor, width, box.w());
        ov.offsetY = box.y() - OverlayHud.baseY(newAnchor, height, box.h());
        ov.anchor = newAnchor;
    }

}
