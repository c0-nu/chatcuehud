package com.c0.chatcuehud;

import com.c0.chatcuehud.config.Overlay;
import net.minecraft.util.Util;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Holds the overlays that are currently on screen, keyed by id. Main-thread only. */
public final class OverlayManager {
    public static final class Active {
        public final String id;
        public final Overlay spec;
        public final String text;
        public final long start;
        /** 0 = shown until hidden. Otherwise the time at which it is fully gone. */
        public long end;
        /** Total visible time, for the progress bar. 0 = untimed. */
        public final long duration;
        /** Rows of a live list are drawn left-aligned so they don't jump sideways when a value changes. */
        public final boolean list;
        boolean hidden;

        Active(String id, Overlay spec, String text, long start, long end, boolean list) {
            this.id = id;
            this.spec = spec;
            this.text = text;
            this.start = start;
            this.end = end;
            this.list = list;
            this.duration = end == 0 ? 0 : end - start;
        }
    }

    private static final Map<String, Active> ACTIVE = new LinkedHashMap<>();

    private OverlayManager() {}

    /** Shows an overlay timed from 'start' (when the message arrived), not from now. */
    public static void show(String id, Overlay spec, String text, long durationMs, long start) {
        ACTIVE.remove(id); // re-insert so the newest one is drawn on top
        ACTIVE.put(id, new Active(id, spec, text, start, durationMs > 0 ? start + durationMs : 0, false));
    }

    /**
     * Shows a live list, or replaces its text in place (no new fade-in, same drawing order).
     * @return true if it wasn't visible before.
     */
    public static boolean showList(String id, Overlay spec, String text) {
        Active old = ACTIVE.get(id);
        boolean appeared = old == null || old.hidden || !old.list;
        ACTIVE.put(id, new Active(id, spec, text, appeared ? Util.getMillis() : old.start, 0, true));
        return appeared;
    }

    /** Starts the fade-out of the overlay. Returns true if it was visible. */
    public static boolean hide(String id) {
        Active a = ACTIVE.get(id);
        if (a == null) return false;
        a.hidden = true;
        long now = Util.getMillis();
        long fade = Math.max(0, a.spec.fadeOutMs);
        if (fade == 0) {
            ACTIVE.remove(id);
        } else if (a.end == 0 || a.end > now + fade) {
            a.end = now + fade;
        }
        return true;
    }

    public static void hideAll() {
        for (String id : ACTIVE.keySet().toArray(String[]::new)) hide(id);
    }

    /** Creates an overlay that isn't registered anywhere (for the position editor preview). */
    public static Active preview(String id, Overlay spec, String text) {
        return new Active(id, spec, text, Util.getMillis() - 100000, 0, false);
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static boolean isVisible(String id) {
        Active a = ACTIVE.get(id);
        return a != null && (a.end == 0 || a.end > Util.getMillis());
    }

    /** Drops expired overlays and returns the remaining ones. */
    public static Collection<Active> active() {
        long now = Util.getMillis();
        ACTIVE.values().removeIf(a -> {
            if (a.end == 0 || a.end > now) return false;
            // Ran out on its own (hide() sets 'hidden'): play the end sound, e.g. "cooldown over".
            if (!a.hidden && a.spec.endSound != null && a.spec.endSound.id != null) {
                TriggerEngine.playSound(a.spec.endSound.id, a.spec.endSound.volume, a.spec.endSound.pitch);
            }
            return true;
        });
        return ACTIVE.values();
    }
}
