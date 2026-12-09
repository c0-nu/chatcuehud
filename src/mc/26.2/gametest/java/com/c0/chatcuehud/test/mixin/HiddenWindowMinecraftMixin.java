package com.c0.chatcuehud.test.mixin;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Test-only: Minecraft shows its window explicitly at start-up; skip that unless -Pvisible. */
@Mixin(Minecraft.class)
public class HiddenWindowMinecraftMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwShowWindow(J)V", remap = false))
    private void chatcuehudTest$maybeShow(long window) {
        if (Boolean.getBoolean("chatcue.test.visible")) GLFW.glfwShowWindow(window);
    }
}
