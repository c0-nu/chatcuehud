package com.c0.chatcuehud.share;

import com.c0.chatcuehud.config.Profile;

/** 共有コード / JSON を読んだ結果。失敗も値で返す（共通コア §5-A）。 */
public sealed interface Decoded {
    record Ok(Profile profile) implements Decoded {}

    record Failed(Failure failure, String detail) implements Decoded {}

    enum Failure {
        /** 中身が空。 */
        EMPTY,
        /** CUE1: / CT1: の後ろが base64 + gzip として読めない。 */
        BAD_CODE,
        /** JSON として読めない。 */
        BAD_JSON,
        /** JSON だがプロファイル・ルール一覧・ルールのどれでもない。 */
        NO_RULES,
        /** ファイルを読めない（detail に理由）。 */
        UNREADABLE,
        /** ファイルが大きすぎる（detail に上限 KB）。 */
        TOO_LARGE
    }
}
