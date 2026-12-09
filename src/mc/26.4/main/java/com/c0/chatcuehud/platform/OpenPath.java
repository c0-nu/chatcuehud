package com.c0.chatcuehud.platform;

import com.mojang.blaze3d.Blaze3D;

import java.nio.file.Path;

/**
 * フォルダを OS のファイルマネージャーで開く（出口）。版ごとに呼び方が違うので src/mc/<版>/ に置く。
 * 26.3 から: Blaze3D.openPath（SDL3 になって Util.OS から移った）。26.4 も同じ。
 */
public final class OpenPath {
    private OpenPath() {}

    public static void apply(Path dir) {
        Blaze3D.openPath(dir);
    }
}
