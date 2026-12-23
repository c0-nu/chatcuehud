package com.c0.chatcuehud;

import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.source.Source;
import com.c0.chatcuehud.whole.LinesAround;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.MatchResult;
import java.util.stream.Collectors;

/**
 * Live lists: a rule that reads a whole text (the Tab list) shows one overlay with a line for every
 * match, for as long as something matches. Unlike the other rules it follows the current state
 * instead of reacting to a change, so duration, count, cooldown and toggle don't apply.
 */
final class LiveLists {
    /** 「.」だけのような何にでも合うパターンで画面が埋まらないように。Tab は最大 80 人。 */
    private static final int MAX_LINES = 80;

    private record Found(Rule rule, List<MatchResult> matches) {}

    /** Game thread only. Ids of the lists on screen, and whether the worker still has the last text. */
    private static Set<String> shown = Set.of();
    private static boolean busy;

    private LiveLists() {}

    /**
     * Game thread, called regularly. 文字が変わっていなくても毎回照合する:
     * 設定の変更・ルールの ON/OFF・requireVisible の結果もそのまま追いかけられる。
     */
    static void update(Supplier<String> source, Source kind) {
        if (busy) return;
        List<TriggerEngine.Candidate> candidates = ConfigManager.get().enabled ? TriggerEngine.candidates(kind) : List.of();
        String text = candidates.isEmpty() ? "" : source.get();
        if (text.isEmpty()) {
            show(List.of(), "", "");
            return;
        }
        String player = TriggerEngine.playerName();
        long budget = Math.max(1, ConfigManager.get().regexTimeLimitMs) * 1_000_000L;
        busy = true;
        TriggerEngine.onWorker(() -> {
            List<Found> found = new ArrayList<>();
            try {
                for (var c : candidates) {
                    found.add(new Found(c.rule(), TriggerEngine.matchAll(c.rule(), player, text, budget, MAX_LINES)));
                }
            } finally {
                // 照合が途中で落ちても（正規表現のスタック溢れなど）次の回に進めるよう、必ず戻す。
                Minecraft.getInstance().execute(() -> {
                    busy = false;
                    show(found, text, player);
                });
            }
        });
    }

    /** Game thread: updates the lists that matched and hides the ones that no longer do. */
    private static void show(List<Found> found, String text, String player) {
        Set<String> now = new HashSet<>();
        for (Found f : found) {
            Rule rule = f.rule;
            if (rule.show == null || f.matches.isEmpty() || !TriggerEngine.conditionsMet(rule)) continue;
            String id = TriggerEngine.overlayId(rule);
            now.add(id);
            boolean appeared = OverlayManager.showList(id, rule.show, rows(rule, f.matches, text, player));
            if (appeared && rule.sound != null && rule.sound.id != null) {
                TriggerEngine.playSound(rule.sound.id, rule.sound.volume, rule.sound.pitch);
            }
        }
        shown.stream().filter(id -> !now.contains(id)).forEach(OverlayManager::hide);
        shown = Set.copyOf(now);
    }

    private static String rows(Rule rule, List<MatchResult> matches, String text, String player) {
        String template = rule.show.text == null ? "" : rule.show.text;
        return matches.stream()
                .map(m -> TriggerEngine.fill(template, m, LinesAround.apply(text, m.start(), m.end()), "", player))
                .collect(Collectors.joining("\n"));
    }
}
