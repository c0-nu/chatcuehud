package com.c0.chatcuehud.mixin;

import com.c0.chatcuehud.source.Source;
import com.c0.chatcuehud.TriggerEngine;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feeds titles, subtitles and action bar text into the rules (read only; nothing is changed). */
@Mixin(Hud.class)
public class HudMixin {
    @Inject(method = "setTitle", at = @At("HEAD"))
    private void chatcuehud$title(Component title, CallbackInfo ci) {
        if (title != null) TriggerEngine.process(title, "", Source.TITLE);
    }

    @Inject(method = "setSubtitle", at = @At("HEAD"))
    private void chatcuehud$subtitle(Component subtitle, CallbackInfo ci) {
        if (subtitle != null) TriggerEngine.process(subtitle, "", Source.SUBTITLE);
    }

    @Inject(method = "setOverlayMessage", at = @At("HEAD"))
    private void chatcuehud$actionbar(Component message, boolean animate, CallbackInfo ci) {
        if (message != null) TriggerEngine.process(message, "", Source.ACTIONBAR);
    }
}
