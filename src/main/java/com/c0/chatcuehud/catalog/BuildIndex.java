package com.c0.chatcuehud.catalog;

import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.share.Decode;
import com.c0.chatcuehud.share.Decoded;
import com.c0.chatcuehud.share.Review;
import com.c0.chatcuehud.share.Warning;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * プロファイル用リポジトリのファイルを調べ、一覧（index.json の中身）を作る。CI のツールから呼ぶ。
 * 問題のある件は一覧に載せず、problems に理由を返す。
 */
public final class BuildIndex {
    /** 1 ファイルの上限。ルール数十個でも数 KB なので、十分に余裕がある。 */
    public static final int MAX_KB = 64;

    private BuildIndex() {}

    public static Built apply(List<Submitted> files) {
        List<Entry> entries = new ArrayList<>();
        List<Built.Problem> problems = new ArrayList<>();
        files.stream().sorted(Comparator.comparing(Submitted::id)).forEach(f -> {
            List<Built.Problem> found = problemsOf(f);
            if (found.isEmpty()) entries.add(entryOf(f));
            problems.addAll(found);
        });
        return new Built(new Index(Index.FORMAT, entries), problems);
    }

    private static List<Built.Problem> problemsOf(Submitted f) {
        if (!ValidId.apply(f.id())) return List.of(new Built.Problem(f.id(), Built.Kind.BAD_ID, ""));
        if (f.bytes().length > MAX_KB * 1024) return List.of(new Built.Problem(f.id(), Built.Kind.TOO_LARGE, String.valueOf(MAX_KB)));
        String text = new String(f.bytes(), StandardCharsets.UTF_8).strip();
        if (!text.startsWith("{")) return List.of(new Built.Problem(f.id(), Built.Kind.BAD_FILE, "not a JSON object"));
        if (!(Decode.apply(text) instanceof Decoded.Ok(Profile p))) {
            return List.of(new Built.Problem(f.id(), Built.Kind.BAD_FILE, String.valueOf(Decode.apply(text))));
        }
        if (p.rules.isEmpty()) return List.of(new Built.Problem(f.id(), Built.Kind.NO_RULES, ""));
        return Review.apply(p, Set.of()).warnings().stream()
                .<Built.Problem>mapMulti((w, out) -> {
                    switch (w) {
                        case Warning.BadPattern b -> out.accept(new Built.Problem(f.id(), Built.Kind.BAD_PATTERN, b.rule() + ": " + b.error()));
                        case Warning.SlowPattern s -> out.accept(new Built.Problem(f.id(), Built.Kind.SLOW_PATTERN, s.rule()));
                        case Warning.MissingImage m -> out.accept(new Built.Problem(f.id(), Built.Kind.USES_IMAGE, m.rule() + ": " + m.file()));
                        case Warning.ChangesChat c -> { }
                        case Warning.PlaysSound s -> { }
                    }
                })
                .toList();
    }

    /** 問題のないファイルから一覧の 1 件を作る。 */
    private static Entry entryOf(Submitted f) {
        Profile p = ((Decoded.Ok) Decode.apply(new String(f.bytes(), StandardCharsets.UTF_8).strip())).profile();
        boolean changesChat = Review.apply(p, Set.of()).warnings().stream().anyMatch(w -> w instanceof Warning.ChangesChat);
        String name = p.exportName == null || p.exportName.isBlank() ? f.id() : p.exportName;
        return new Entry(f.id(), name, p.description, p.servers, p.rules.size(), Hash.apply(f.bytes()), f.bytes().length, changesChat);
    }
}
