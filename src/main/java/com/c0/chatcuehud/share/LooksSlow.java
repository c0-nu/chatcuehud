package com.c0.chatcuehud.share;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 正規表現が「繰り返しの中に繰り返し」を含むか（例: {@code (a+)+}、{@code (.*a){25}}）。
 * 実行時は時間制限で止まるので、これは読み込み前に知らせるための目安。見逃しも誤検知もありうる。
 */
public final class LooksSlow {
    private LooksSlow() {}

    public static boolean apply(String regex) {
        // グループごとに「中に上限の無い繰り返しがあるか」を積む。
        Deque<boolean[]> groups = new ArrayDeque<>();
        groups.push(new boolean[]{false});
        int i = 0;
        int n = regex.length();
        while (i < n) {
            char c = regex.charAt(i);
            if (c == '\\') {
                i = quantified(regex, i + 2, groups.peek(), false);
                if (i < 0) return true;
            } else if (c == '[') {
                i = quantified(regex, endOfClass(regex, i), groups.peek(), false);
                if (i < 0) return true;
            } else if (c == '(') {
                groups.push(new boolean[]{false});
                i++;
            } else if (c == ')' && groups.size() > 1) {
                boolean inner = groups.pop()[0];
                i = quantified(regex, i + 1, groups.peek(), inner);
                if (i < 0) return true;
            } else {
                i = quantified(regex, i + 1, groups.peek(), false);
                if (i < 0) return true;
            }
        }
        return false;
    }

    /**
     * 位置 at に量指定子があれば読み飛ばし、外側のグループに記録して次の位置を返す。
     * 上限の無い繰り返しを含むグループ（innerUnbounded）がさらに繰り返されていれば -1。
     */
    private static int quantified(String re, int at, boolean[] outer, boolean innerUnbounded) {
        if (at >= re.length()) {
            outer[0] |= innerUnbounded;
            return at;
        }
        char q = re.charAt(at);
        int next = at;
        boolean repeats = false;
        boolean unbounded = false;
        if (q == '*' || q == '+') {
            repeats = true;
            unbounded = true;
            next = at + 1;
        } else if (q == '?') {
            next = at + 1;
        } else if (q == '{') {
            int close = re.indexOf('}', at);
            if (close > at) {
                String body = re.substring(at + 1, close);
                if (body.matches("\\d+(,\\d*)?")) {
                    String[] parts = body.split(",", -1);
                    int min = Integer.parseInt(parts[0]);
                    unbounded = parts.length == 2 && parts[1].isEmpty();
                    int max = parts.length == 1 ? min : unbounded ? Integer.MAX_VALUE : Integer.parseInt(parts[1]);
                    repeats = max > 1;
                    next = close + 1;
                }
            }
        }
        if (repeats && innerUnbounded) return -1;
        // 量指定子の後ろの ? / + （最短一致・強欲）は読み飛ばす。
        if (next > at && next < re.length() && (re.charAt(next) == '?' || re.charAt(next) == '+')) next++;
        outer[0] |= innerUnbounded || unbounded;
        return next;
    }

    private static int endOfClass(String re, int open) {
        int i = open + 1;
        if (i < re.length() && re.charAt(i) == '^') i++;
        if (i < re.length() && re.charAt(i) == ']') i++;
        while (i < re.length() && re.charAt(i) != ']') i += re.charAt(i) == '\\' ? 2 : 1;
        return Math.min(i + 1, re.length());
    }
}
