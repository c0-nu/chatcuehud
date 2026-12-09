package com.c0.chatcuehud;

import com.c0.chatcuehud.config.Overlay;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Draws every active overlay. Overlays sharing an anchor are stacked so they don't overlap. */
public final class OverlayHud implements HudElement {
    public static final int PADDING = 4;
    private static final int GAP = 2;
    private static final int BAR_HEIGHT = 2;

    /** Screen-space box an overlay occupied (used by the position editor for hit testing). */
    public record Box(int x, int y, int w, int h) {
        public boolean contains(double px, double py) {
            return px >= x - PADDING && px < x + w + PADDING && py >= y - PADDING && py < y + h + PADDING;
        }
    }

    /** When true (position editor open) the HUD skips overlays so they aren't drawn twice. */
    public static boolean suppressed = false;

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (suppressed) return;
        var overlays = OverlayManager.active();
        if (overlays.isEmpty()) return;

        long now = Util.getMillis();
        // Screen tints first so text/images are drawn over them.
        for (OverlayManager.Active a : overlays) drawTint(g, a, now, false);
        Map<String, Integer> stack = new HashMap<>();
        for (OverlayManager.Active a : overlays) draw(g, a, now, stack, false);
    }

    public static void drawTint(GuiGraphicsExtractor g, OverlayManager.Active a, long now, boolean preview) {
        if (a.spec.screenTint == null || a.spec.screenTint.isBlank()) return;
        float alpha = preview ? 1f : alpha(a, now);
        if (alpha > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), withAlpha(Colors.parse(a.spec.screenTint, 0x40FF0000), alpha));
    }

    /** Draws one overlay and returns where it went (null if nothing was drawn). */
    public static Box draw(GuiGraphicsExtractor g, OverlayManager.Active a, long now, Map<String, Integer> stack, boolean preview) {
        Font font = Minecraft.getInstance().font;
        Overlay s = a.spec;
        float alpha = preview ? 1f : alpha(a, now);
        if (alpha <= 0.02f) return null;
        int sw = g.guiWidth();
        int sh = g.guiHeight();

        String text = a.text;
        long left = a.end == 0 ? 0 : Math.max(0, a.end - now - Math.max(0, s.fadeOutMs));
        if (text.contains("{remaining}")) {
            text = text.replace("{remaining}", preview ? "10" : String.valueOf((left + 999) / 1000));
        }
        String[] lines = text.isEmpty() ? new String[0] : text.split("\\\\n|\\n", -1);

        float scale = s.scale > 0 ? s.scale : 1f;
        int textW = 0;
        for (String line : lines) textW = Math.max(textW, font.width(line));
        int textH = lines.length == 0 ? 0 : lines.length * font.lineHeight + (lines.length - 1);

        ImageCache.Image img = s.image != null && !s.image.isBlank() ? ImageCache.get(s.image) : null;
        int imgW = 0, imgH = 0;
        if (img != null) {
            imgW = s.imageWidth > 0 ? s.imageWidth : img.width();
            imgH = s.imageHeight > 0 ? s.imageHeight : img.height();
            if (s.imageWidth > 0 && s.imageHeight <= 0) imgH = Math.round(img.height() * (imgW / (float) img.width()));
            if (s.imageHeight > 0 && s.imageWidth <= 0) imgW = Math.round(img.width() * (imgH / (float) img.height()));
        }

        boolean bar = s.progressBar && (a.duration > 0 || preview);
        int scaledTextW = Math.round(textW * scale);
        int scaledTextH = Math.round(textH * scale);
        int blockW = Math.max(Math.max(scaledTextW, imgW), bar ? 40 : 0);
        int blockH = imgH + scaledTextH + (imgH > 0 && scaledTextH > 0 ? GAP * 2 : 0) + (bar ? GAP * 2 + BAR_HEIGHT : 0);
        if (blockW == 0 || blockH == 0) return null;

        String anchor = s.anchor == null ? "center" : s.anchor.toLowerCase(Locale.ROOT);
        int stacked = stack == null ? 0 : stack.getOrDefault(anchor, 0);
        int x = baseX(anchor, sw, blockW);
        int y = baseY(anchor, sh, blockH) + (anchor.startsWith("bottom") ? -stacked : stacked);
        x += s.offsetX;
        y += s.offsetY;
        if (stack != null) stack.put(anchor, stacked + blockH + PADDING * 2 + GAP);

        if (s.background != null && !s.background.isBlank()) {
            g.fill(x - PADDING, y - PADDING, x + blockW + PADDING, y + blockH + PADDING,
                    withAlpha(Colors.parse(s.background, 0x80000000), alpha));
        }

        int cy = y;
        if (img != null) {
            int ix = x + (blockW - imgW) / 2;
            g.blit(RenderPipelines.GUI_TEXTURED, img.id(), ix, cy, 0f, 0f, imgW, imgH, imgW, imgH, withAlpha(0xFFFFFFFF, alpha));
            cy += imgH + (scaledTextH > 0 ? GAP * 2 : 0);
        }

        if (lines.length > 0) {
            int color = withAlpha(Colors.parse(s.color, 0xFFFFFFFF), alpha);
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(x + (blockW - scaledTextW) / 2f, cy);
            pose.scale(scale, scale);
            int ly = 0;
            for (String line : lines) {
                g.text(font, line, (textW - font.width(line)) / 2, ly, color, s.shadow);
                ly += font.lineHeight + 1;
            }
            pose.popMatrix();
            cy += scaledTextH;
        }

        if (bar) {
            cy += GAP * 2;
            float frac = preview ? 0.6f : Math.max(0f, Math.min(1f, left / (float) Math.max(1, a.duration - Math.max(0, s.fadeOutMs))));
            g.fill(x, cy, x + blockW, cy + BAR_HEIGHT, withAlpha(0x60000000, alpha));
            g.fill(x, cy, x + Math.round(blockW * frac), cy + BAR_HEIGHT, withAlpha(Colors.parse(s.progressColor, 0xFFFFFFFF), alpha));
        }
        return new Box(x, y, blockW, blockH);
    }

    /** Left edge of a block of width w placed at the anchor, before offsets. */
    public static int baseX(String anchor, int sw, int w) {
        return switch (anchor) {
            case "left", "top_left", "bottom_left" -> PADDING * 2;
            case "right", "top_right", "bottom_right" -> sw - w - PADDING * 2;
            default -> (sw - w) / 2;
        };
    }

    /** Top edge of a block of height h placed at the anchor, before offsets. */
    public static int baseY(String anchor, int sh, int h) {
        return switch (anchor) {
            case "top", "top_left", "top_right" -> PADDING * 2;
            case "bottom", "bottom_left", "bottom_right" -> sh - h - PADDING * 2;
            default -> (sh - h) / 2;
        };
    }

    /** Opacity 0..1 from fade in/out and blinking. */
    private static float alpha(OverlayManager.Active a, long now) {
        Overlay s = a.spec;
        float alpha = 1f;
        long age = now - a.start;
        if (s.fadeInMs > 0 && age < s.fadeInMs) alpha = Math.min(alpha, age / (float) s.fadeInMs);
        if (a.end != 0 && s.fadeOutMs > 0) {
            long left = a.end - now;
            if (left < s.fadeOutMs) alpha = Math.min(alpha, left / (float) s.fadeOutMs);
        }
        if (s.blinkMs > 0 && (age / s.blinkMs) % 2 == 1) alpha *= 0.15f;
        return Math.max(0f, Math.min(1f, alpha));
    }

    public static int withAlpha(int argb, float factor) {
        int a = Math.round(((argb >>> 24) & 0xFF) * factor);
        return (a << 24) | (argb & 0xFFFFFF);
    }
}
