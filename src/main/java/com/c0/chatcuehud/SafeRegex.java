package com.c0.chatcuehud;

import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs a regex search with a time limit, so a badly written pattern (e.g. "(a+)+$" from a shared
 * profile) can't freeze the game. Java regexes can't be interrupted, so the text is wrapped in a
 * CharSequence that throws once the deadline has passed; the regex engine reads characters
 * through it constantly, which makes the check reliable.
 */
public final class SafeRegex {
    /** For the editor's live tester, which runs on the game thread. */
    public static final long EDITOR_BUDGET_NANOS = 25_000_000L;

    public static final class TimeoutException extends RuntimeException {
        TimeoutException() {
            super("regex took too long", null, false, false);
        }
    }

    private SafeRegex() {}

    /** Returns a matcher positioned on the first match, or null. Throws TimeoutException if too slow. */
    public static Matcher find(Pattern pattern, String text, long budgetNanos) {
        Matcher m = pattern.matcher(new Timed(text, System.nanoTime() + budgetNanos));
        return m.find() ? m : null;
    }

    /** Returns up to 'limit' non-empty matches; the time limit covers the whole search. */
    public static List<MatchResult> findAll(Pattern pattern, String text, long budgetNanos, int limit) {
        return pattern.matcher(new Timed(text, System.nanoTime() + budgetNanos)).results()
                .filter(r -> r.end() > r.start())
                .limit(limit)
                .toList();
    }

    /** Text wrapper that throws once the deadline has passed (checked every 64 character reads). */
    private static final class Timed implements CharSequence {
        private final String text;
        private final long deadline;
        private int reads;

        Timed(String text, long deadline) {
            this.text = text;
            this.deadline = deadline;
        }

        @Override
        public char charAt(int index) {
            if ((++reads & 0x3F) == 0 && System.nanoTime() > deadline) throw new TimeoutException();
            return text.charAt(index);
        }

        @Override
        public int length() {
            return text.length();
        }

        @Override
        public CharSequence subSequence(int start, int end) {
            return text.subSequence(start, end); // used for group(); no timing needed
        }

        @Override
        public String toString() {
            return text;
        }
    }
}
