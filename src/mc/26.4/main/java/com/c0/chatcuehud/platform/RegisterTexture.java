package com.c0.chatcuehud.platform;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * 読み込んだ画像をテクスチャとして登録する（出口。描画スレッド）。
 * 26.4: DynamicTexture が無くなり、外から渡す画像は ExternalTextureProvider で登録する（スキンの読み込みと同じ形）。
 */
public final class RegisterTexture {
    private RegisterTexture() {}

    public static void apply(Identifier id, NativeImage image) {
        Minecraft.getInstance().getTextureManager()
                .registerProvider(id, new ExternalTextureProvider(TextureResources.from2dImage(id::toString, image)));
    }
}
