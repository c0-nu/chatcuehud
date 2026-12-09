package com.c0.chatcuehud.config;

/**
 * オンラインの一覧（GitHub）から入れたプロファイルの取得元。手元で作った・読み込んだものには無い（null）。
 * エクスポート・共有コードには入れない。
 */
public class Origin {
    /** 一覧での id（profiles/&lt;id&gt;.json）。 */
    public String id = "";
    /** 入れたときのファイルの版（中身の SHA-256）。一覧の version と違えば更新がある。 */
    public String version = "";
    /** 入れたときの中身から計算した値（{@code catalog.Fingerprint}）。今の値と違えば手元で編集している。 */
    public String base = "";
}
