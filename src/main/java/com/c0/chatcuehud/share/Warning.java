package com.c0.chatcuehud.share;

/** 読み込む前に利用者へ見せる注意。表示の文言は画面側が lang ファイルから作る。 */
public sealed interface Warning {
    String rule();

    /** チャット欄の表示を変える（隠す / 置き換える / 色を変える）。 */
    record ChangesChat(String rule, boolean hides, boolean replaces, boolean recolors) implements Warning {}

    /** 正規表現として読めない。 */
    record BadPattern(String rule, String error) implements Warning {}

    /** 繰り返しの中に繰り返しがあり、時間がかかるおそれがある。 */
    record SlowPattern(String rule) implements Warning {}

    /** images/ に無い画像を使う。 */
    record MissingImage(String rule, String file) implements Warning {}

    /** 音を鳴らす（sound / endSound）。 */
    record PlaysSound(String rule, String sound) implements Warning {}

    /** 注意のうち、読み込み後すぐ ON にしない方がよいもの。 */
    static boolean risky(Warning w) {
        return switch (w) {
            case ChangesChat c -> true;
            case BadPattern b -> true;
            case SlowPattern s -> true;
            case MissingImage m -> false;
            case PlaysSound p -> false;
        };
    }
}
