package com.c0.chatcuehud;

import com.c0.chatcuehud.source.Source;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.gui.ProfilesScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChatCueClient implements ClientModInitializer {
    public static final String MOD_ID = "chatcuehud";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static Screen pendingScreen;
    private int tickCounter = 0;

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        // Draw below the chat so the chat window stays readable.
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "overlays"), com.c0.chatcuehud.platform.HudLayer.of(OverlayHud::extract));

        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, timestamp) ->
                TriggerEngine.process(message, sender != null ? sender.name() : "", Source.CHAT));
        // Action bar text is picked up by HudMixin, so only real chat lines are handled here.
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
                overlay || TriggerEngine.process(message, "", Source.SYSTEM));

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        KeyMapping openKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.chatcuehud.open", InputConstants.KEY_RSHIFT, category));
        KeyMapping clearKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.chatcuehud.clear", InputConstants.UNKNOWN.getValue(), category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (pendingScreen != null) {
                // Commands run while the chat screen is open; open our screen after it closed.
                client.gui.setScreen(pendingScreen);
                pendingScreen = null;
            }
            while (openKey.consumeClick()) client.gui.setScreen(new ProfilesScreen(null));
            BossBarWatcher.tick(client);
            ScoreboardWatcher.tick(client);
            TabListWatcher.tick(client);
            while (clearKey.consumeClick()) OverlayManager.clear();

            if (++tickCounter % 20 != 0) return; // once per second
            if (ConfigManager.get().autoReload && ConfigManager.changedOnDisk()) {
                boolean ok = reload();
                notify(ok ? Component.translatable("chatcuehud.msg.auto_reloaded").withStyle(ChatFormatting.GRAY)
                        : Component.translatable("chatcuehud.msg.reload_failed", ConfigManager.lastError()).withStyle(ChatFormatting.RED));
                if (ok) notifyProblems();
            }
        });

        // Overlays belong to the server they came from.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> OverlayManager.clear());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> Commands.register(dispatcher));

        LOGGER.info("Chat Cue HUD initialized. Config: {}", ConfigManager.dir());
    }

    public static boolean reload() {
        boolean ok = ConfigManager.load();
        if (ok) afterProfileChange();
        return ok;
    }

    /** Clears cached state after the rules were replaced. */
    public static void afterProfileChange() {
        TriggerEngine.clearCaches();
        ImageCache.clear();
        OverlayManager.clear();
    }

    public static void openLater(Screen screen) {
        pendingScreen = screen;
    }

    /** 読めずに飛ばしたファイルを 1 件ずつチャットに出す（多すぎるときは先頭だけ）。 */
    public static void notifyProblems() {
        ConfigManager.problems().stream().limit(5).forEach(p ->
                notify(Component.translatable("chatcuehud.msg.file_skipped", p).withStyle(ChatFormatting.RED)));
    }

    public static void notify(Component msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.sendSystemMessage(Commands.prefix().append(msg));
    }
}
