package com.c0.chatcuehud.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(PlayerTabOverlay.class)
public interface PlayerTabOverlayAccessor {
    @Accessor("header")
    Component chatcuehud$header();

    @Accessor("footer")
    Component chatcuehud$footer();

    /** The players in the order they are drawn (top to bottom, then the next column). */
    @Invoker("getPlayerInfos")
    List<PlayerInfo> chatcuehud$players();
}
