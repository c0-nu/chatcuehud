package com.c0.chatcuehud.catalog;

import java.util.List;

/** オンラインの一覧。format は形式の版（読めるのは {@link #FORMAT} まで）。 */
public record Index(int format, List<Entry> profiles) {
    public static final int FORMAT = 1;

    public Index {
        profiles = List.copyOf(profiles);
    }
}
