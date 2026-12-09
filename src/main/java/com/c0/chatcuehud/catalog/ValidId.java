package com.c0.chatcuehud.catalog;

import java.util.regex.Pattern;

/** 一覧の id として使えるか。ファイル名と URL にそのまま使うので、小文字・数字・ハイフンだけにする。 */
public final class ValidId {
    private static final Pattern ID = Pattern.compile("[a-z0-9](?:[a-z0-9-]{0,38}[a-z0-9])?");

    private ValidId() {}

    public static boolean apply(String id) {
        return id != null && ID.matcher(id).matches();
    }
}
