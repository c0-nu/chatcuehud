package com.c0.chatcuehud.undo;

import com.c0.chatcuehud.config.Rule;

/**
 * 削除したルール 1 つ。{@code rule} は削除時に複製したもので、ほかから書き換えない。
 * （Rule は Gson 用の可変クラス。不変の record にする移行は台帳 C-1。）
 */
public record Deleted(String profile, Rule rule, int index) {}
