package com.c0.chatcuehud.share;

import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;

/**
 * 読み込む前のプロファイルを調べ、利用者に見せる注意を値で返す。
 * 手元にある画像の一覧は呼び出し側が読んで渡す（ここではファイルを見ない）。
 */
public final class Review {
    private Review() {}

    public static Reviewed apply(Profile profile, Set<String> images) {
        return new Reviewed(
                profile.rules.stream().map(r -> r.name).toList(),
                profile.servers,
                profile.description,
                profile.rules.stream().flatMap(r -> warnings(r, images)).toList());
    }

    private static Stream<Warning> warnings(Rule r, Set<String> images) {
        return Stream.of(chat(r), pattern(r), image(r, images), sounds(r)).flatMap(s -> s);
    }

    private static Stream<Warning> chat(Rule r) {
        boolean hides = r.cancelMessage;
        boolean replaces = r.chatReplace != null;
        boolean recolors = r.chatColor != null;
        return hides || replaces || recolors
                ? Stream.of(new Warning.ChangesChat(r.name, hides, replaces, recolors)) : Stream.empty();
    }

    private static Stream<Warning> pattern(Rule r) {
        String mode = r.match == null ? "regex" : r.match.toLowerCase(Locale.ROOT);
        if (!mode.equals("regex") || r.pattern == null) return Stream.empty();
        // 実行時と同じく {player} は名前（quote 済み）に置き換わるので、ここでも置き換えてから調べる。
        String regex = r.pattern.replace("{player}", Pattern.quote("Player"));
        try {
            Pattern.compile(regex);
        } catch (PatternSyntaxException e) {
            return Stream.of(new Warning.BadPattern(r.name, e.getDescription()));
        }
        return LooksSlow.apply(regex) ? Stream.of(new Warning.SlowPattern(r.name)) : Stream.empty();
    }

    private static Stream<Warning> image(Rule r, Set<String> images) {
        Overlay show = r.show;
        if (show == null || show.image == null || show.image.isBlank()) return Stream.empty();
        String file = show.image.replace('\\', '/');
        return images.contains(file) ? Stream.empty() : Stream.of(new Warning.MissingImage(r.name, file));
    }

    private static Stream<Warning> sounds(Rule r) {
        Stream<Warning> sound = r.sound == null ? Stream.empty() : Stream.of(new Warning.PlaysSound(r.name, r.sound.id));
        Stream<Warning> end = r.show == null || r.show.endSound == null
                ? Stream.empty() : Stream.of(new Warning.PlaysSound(r.name, r.show.endSound.id));
        return Stream.concat(sound, end);
    }
}
