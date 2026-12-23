package com.c0.chatcuehud.source;

/** Where a piece of text came from. ルールの {@code source} 文字列との対応は {@link Accepts}。 */
public enum Source {
    CHAT, SYSTEM, ACTIONBAR, TITLE, SUBTITLE, BOSSBAR,
    /** サイドバーの各行（チームの接頭・接尾辞込みの見えている文字）。 */
    SCOREBOARD,
    /** サイドバー一番上の題名。 */
    SCOREBOARD_TITLE,
    /** Tab のヘッダーとフッター（1 行ずつ）。 */
    TAB_HEADER,
    /** Tab 一覧の各プレイヤーの表示名。 */
    TAB_LIST,
    /** Tab 全体（ヘッダー・名前・フッター）を表示順につないだ文字。合った箇所の一覧を出し続ける。 */
    TAB_WHOLE
}
