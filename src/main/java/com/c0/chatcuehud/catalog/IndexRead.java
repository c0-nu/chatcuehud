package com.c0.chatcuehud.catalog;

/** 一覧を読んだ結果。失敗も値で返す（共通コア §5-A）。 */
public sealed interface IndexRead {
    record Ok(Index index) implements IndexRead {}

    record Failed(Failure failure) implements IndexRead {}

    enum Failure {
        /** JSON として読めない、または一覧の形をしていない。 */
        BAD_JSON,
        /** この版より新しい形式。MOD の更新が要る。 */
        NEWER_FORMAT
    }
}
