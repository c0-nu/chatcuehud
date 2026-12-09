package com.c0.chatcuehud;

import com.c0.chatcuehud.config.ConfigManager;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Loads PNGs from config/chattrigger/images/ into GPU textures on first use. Render-thread only. */
public final class ImageCache {
    public record Image(Identifier id, int width, int height) {}

    private static final Map<String, Image> LOADED = new HashMap<>();
    /** Files that failed to load; remembered so we don't retry (and log) every frame. */
    private static final Map<String, Boolean> FAILED = new HashMap<>();
    private static int counter = 0;

    private ImageCache() {}

    public static Image get(String file) {
        Image img = LOADED.get(file);
        if (img != null || FAILED.containsKey(file)) return img;

        Path base = ConfigManager.imagesDir().normalize();
        Path path = base.resolve(file).normalize();
        if (!path.startsWith(base) || !Files.isRegularFile(path)) {
            ChatCueClient.LOGGER.warn("Image not found: {}", path);
            FAILED.put(file, true);
            return null;
        }
        try (InputStream in = Files.newInputStream(path)) {
            NativeImage nativeImage = NativeImage.read(in);
            String safe = file.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
            Identifier id = Identifier.fromNamespaceAndPath(ChatCueClient.MOD_ID, "dynamic/" + (counter++) + "_" + safe);
            int w = nativeImage.getWidth();
            int h = nativeImage.getHeight();
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, nativeImage));
            img = new Image(id, w, h);
            LOADED.put(file, img);
            return img;
        } catch (Exception e) {
            ChatCueClient.LOGGER.warn("Failed to load image {}", path, e);
            FAILED.put(file, true);
            return null;
        }
    }

    /** Frees all textures; they are reloaded lazily (used after /chatcue reload). */
    public static void clear() {
        for (Image img : LOADED.values()) Minecraft.getInstance().getTextureManager().release(img.id());
        LOADED.clear();
        FAILED.clear();
    }
}
