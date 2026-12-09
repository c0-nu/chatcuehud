package com.c0.chatcuehud.platform;

import net.minecraft.util.Util;

import java.nio.file.Path;

/**
 * フォルダを OS のファイルマネージャーで開く（出口）。版ごとに呼び方が違うので src/mc/<版>/ に置く。
 * 26.2: Util.getPlatform().openPath。
 */
public final class OpenPath {
    private OpenPath() {}

    public static void apply(Path dir) {
        Util.getPlatform().openPath(dir);
    }
}
