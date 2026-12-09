package com.c0.chatcuehud.catalog;

/** 一覧に載せる候補のファイル 1 つ（プロファイル用リポジトリの profiles/&lt;id&gt;.json）。 */
public record Submitted(String id, byte[] bytes) {}
