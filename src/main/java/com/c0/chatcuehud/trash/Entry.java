package com.c0.chatcuehud.trash;

import java.time.Instant;

/** ゴミ箱（config/chatcuehud/trash/）に入っている 1 つのプロファイル。 */
public record Entry(String profile, Instant deletedAt, String fileName) {}
