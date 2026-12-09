package com.c0.chatcuehud.edit;

import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.config.Sound;

/**
 * ルールが簡単設定の画面に出ていない項目を使っているか。使っていれば画面に注意を出す
 * （値はそのまま残る。簡単設定は画面に出ている項目しか書き換えない）。
 */
public final class UsesDetailed {
    private static final Overlay PLAIN = new Overlay();

    private UsesDetailed() {}

    public static boolean apply(Rule r) {
        return r.count > 1 || r.countWindowMs > 0 || r.cooldownMs > 0
                || notEmpty(r.requireVisible) || notEmpty(r.requireHidden) || notEmpty(r.hide)
                || r.chatReplace != null || r.chatColor != null
                || r.cancelMessage || r.stopProcessing || r.toggle
                || tunedSound(r.sound)
                || (r.show != null && tunedOverlay(r.show));
    }

    private static boolean tunedOverlay(Overlay o) {
        return o.scale != PLAIN.scale || o.shadow != PLAIN.shadow || o.background != null || o.screenTint != null
                || o.durationFromGroup >= 0 || o.blinkMs != 0 || o.progressBar || o.endSound != null
                || o.image != null || o.fadeInMs != PLAIN.fadeInMs || o.fadeOutMs != PLAIN.fadeOutMs;
    }

    private static boolean tunedSound(Sound s) {
        return s != null && (s.volume != 1.0f || s.pitch != 1.0f);
    }

    private static boolean notEmpty(java.util.List<String> list) {
        return list != null && !list.isEmpty();
    }
}
