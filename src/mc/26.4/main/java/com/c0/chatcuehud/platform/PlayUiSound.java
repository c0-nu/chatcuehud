package com.c0.chatcuehud.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/** 自分にだけ聞こえる効果音を鳴らす（出口）。26.4: Holder で包んで渡す。 */
public final class PlayUiSound {
    private PlayUiSound() {}

    public static void apply(SoundEvent event, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(event), pitch, volume));
    }
}
