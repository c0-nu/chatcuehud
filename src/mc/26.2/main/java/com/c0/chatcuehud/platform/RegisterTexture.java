package com.c0.chatcuehud.platform;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** 読み込んだ画像をテクスチャとして登録する（出口。描画スレッド）。26.2・26.3: DynamicTexture。 */
public final class RegisterTexture {
    private RegisterTexture() {}

    public static void apply(Identifier id, NativeImage image) {
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
    }
}
