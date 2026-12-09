package com.c0.chatcuehud.catalog;

import java.util.List;

/** 一覧を作った結果。problems が空でなければ、その件は一覧に載せていない（CI は失敗にする）。 */
public record Built(Index index, List<Problem> problems) {
    public Built {
        problems = List.copyOf(problems);
    }

    public record Problem(String id, Kind kind, String detail) {}

    public enum Kind {
        /** ファイル名（id）に使えない文字がある。 */
        BAD_ID,
        /** 大きすぎる（detail に上限 KB）。 */
        TOO_LARGE,
        /** JSON のプロファイルとして読めない（共有コードも不可）。 */
        BAD_FILE,
        /** ルールが 1 つもない。 */
        NO_RULES,
        /** 正規表現として読めない。 */
        BAD_PATTERN,
        /** 時間がかかるおそれのある正規表現。 */
        SLOW_PATTERN,
        /** 画像を使っている（画像は配れない）。 */
        USES_IMAGE
    }
}
