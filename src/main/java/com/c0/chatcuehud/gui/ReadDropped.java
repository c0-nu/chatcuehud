package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.share.Decoded;
import com.c0.chatcuehud.share.Incoming;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** ドロップされたファイルを読み、確認待ちの 1 件にする（入口。失敗も値にする）。 */
final class ReadDropped {
    /** プロファイルは数十 KB 程度。誤って大きなファイルを落としたときに固まらないよう上限を置く。 */
    static final int MAX_KB = 1024;

    private ReadDropped() {}

    static Incoming apply(Path file) {
        String fileName = file.getFileName().toString();
        try {
            if (Files.size(file) > MAX_KB * 1024L) return failed(fileName, Decoded.Failure.TOO_LARGE, String.valueOf(MAX_KB));
            return Incoming.fromFile(fileName, Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return failed(fileName, Decoded.Failure.UNREADABLE, e.getClass().getSimpleName());
        }
    }

    private static Incoming failed(String fileName, Decoded.Failure failure, String detail) {
        return new Incoming(fileName, Optional.empty(), Optional.of(fileName), new Decoded.Failed(failure, detail));
    }
}
