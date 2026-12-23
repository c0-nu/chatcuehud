package com.c0.chatcuehud.folder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * ルールごとの rules/ のファイル名を決める（純粋、渡した順）。名前の変わっていないルールは今のファイル名のまま
 * （手で「01-wish.json」のように付けた名前を変えない）。それ以外はルール名から作る。
 * どの OS でも使える名前にし、大文字小文字だけの違いも「重なり」とみなして -2, -3 … を付ける。
 */
public final class RuleFileNames {
    public static final String SUFFIX = ".json";
    /** 日本語（UTF-8 で 3 バイト）でもファイル名の上限 255 バイトに収まる長さ。 */
    private static final int MAX = 80;
    private static final Pattern UNUSABLE = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
    /** Windows で使えない名前。 */
    private static final Pattern RESERVED = Pattern.compile("(?i)(con|prn|aux|nul|com\\d|lpt\\d)(\\..*)?");

    private RuleFileNames() {}

    /**
     * @param current 今のファイル名 → そこに入っているルールの名前
     * @param taken 使ってはいけないファイル名（読めなかったファイルなど、上書きしてはいけないもの）
     */
    public static List<String> apply(List<String> ruleNames, Map<String, String> current, Set<String> taken) {
        Set<String> used = new HashSet<>();
        taken.forEach(t -> used.add(t.toLowerCase(Locale.ROOT)));
        Map<String, String> free = new LinkedHashMap<>(current);
        List<String> out = new ArrayList<>();
        for (String rule : ruleNames) {
            String kept = free.entrySet().stream().filter(e -> Objects.equals(e.getValue(), rule))
                    .map(Map.Entry::getKey).findFirst().orElse(null);
            if (kept != null) {
                free.remove(kept);
                used.add(kept.toLowerCase(Locale.ROOT));
            }
            out.add(kept);
        }
        for (int n = 0; n < out.size(); n++) {
            if (out.get(n) != null) continue;
            String rule = ruleNames.get(n);
            String base = usable(rule);
            String file = base + SUFFIX;
            for (int i = 2; !used.add(file.toLowerCase(Locale.ROOT)); i++) file = base + "-" + i + SUFFIX;
            out.set(n, file);
        }
        return List.copyOf(out);
    }

    /** "wish.json" → "wish" */
    public static String stem(String file) {
        return file.endsWith(SUFFIX) ? file.substring(0, file.length() - SUFFIX.length()) : file;
    }

    private static String usable(String rule) {
        String s = UNUSABLE.matcher(rule == null ? "" : rule).replaceAll("_").strip();
        if (s.length() > MAX) s = s.substring(0, Character.isHighSurrogate(s.charAt(MAX - 1)) ? MAX - 1 : MAX).strip();
        if (s.isEmpty()) return "rule";
        return s.startsWith(".") || RESERVED.matcher(s).matches() ? "_" + s : s;
    }
}
