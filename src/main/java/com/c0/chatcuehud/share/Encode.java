package com.c0.chatcuehud.share;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPOutputStream;

/** プロファイル / ルールを 1 行の共有コード（CUE1: + base64(gzip(JSON))）にする。{@link Decode} の逆。 */
public final class Encode {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private Encode() {}

    public static String apply(Object profileOrRule) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(bytes)) {
            gz.write(GSON.toJson(profileOrRule).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // メモリ上の書き込みなので起きない。起きたらプログラムのバグ（§5-A の例外）。
            throw new IllegalStateException(e);
        }
        return Decode.SHARE_PREFIX + Base64.getEncoder().encodeToString(bytes.toByteArray());
    }
}
