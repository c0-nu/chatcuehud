package com.c0.chatcuehud.online;

/** 取得の結果。失敗も値で返す（共通コア §5-A）。 */
public sealed interface Fetched {
    record Ok(byte[] bytes) implements Fetched {}

    record Failed(Failure failure, String detail) implements Fetched {}

    enum Failure {
        /** つながらない・途中で切れた（detail に例外の名前）。 */
        NETWORK,
        /** 時間切れ。 */
        TIMEOUT,
        /** 200 以外が返った（detail に番号）。 */
        STATUS,
        /** 上限より大きい（detail に上限 KB）。 */
        TOO_LARGE
    }
}
