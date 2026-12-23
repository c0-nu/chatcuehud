package com.c0.chatcuehud.test.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Test-only: creates the game window hidden so automated tests don't pop up on the screen.
 * 26.3 から窓は SDL3 で作られ、作るときの印に SDL_WINDOW_HIDDEN を足せば最初から隠れたままになる
 * （26.2 の GLFW 版は src/mc/26.2/ の同名ファイル）。Run with -Pvisible to see the window.
 */
@Mixin(Window.class)
public class HiddenWindowMixin {
    private static final long SDL_WINDOW_HIDDEN = 0x8L;

    @ModifyArg(method = "createWindow", at = @At(value = "INVOKE",
            target = "Lcom/mojang/renderpearl/api/device/GpuBackend;createWindow(Ljava/lang/String;IIJ)J"), index = 3)
    private long chatcuehudTest$hide(long flags) {
        return Boolean.getBoolean("chatcue.test.visible") ? flags : flags | SDL_WINDOW_HIDDEN;
    }

    /** 26.4 は窓を作ったあとに show() で表示するので、それも止める。 */
    @Inject(method = "show", at = @At("HEAD"), cancellable = true)
    private void chatcuehudTest$stayHidden(CallbackInfo ci) {
        if (!Boolean.getBoolean("chatcue.test.visible")) ci.cancel();
    }
}
