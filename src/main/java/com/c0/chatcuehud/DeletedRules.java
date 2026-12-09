package com.c0.chatcuehud;

import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.undo.Deleted;
import com.c0.chatcuehud.undo.History;
import com.c0.chatcuehud.undo.Reinsert;

import java.util.ArrayList;
import java.util.Optional;

/**
 * ルールの削除と取り消し。履歴はゲームを閉じるまでメモリにだけ持つ（ゲームスレッド専用）。
 * 可変なのは {@link #history} の差し替えだけで、中身は不変の {@link History}（台帳 B-5）。
 */
public final class DeletedRules {
    private static History history = History.empty();

    private DeletedRules() {}

    /** Removes the rule from the profile and remembers it for undo. */
    public static boolean remove(String profile, Rule rule) {
        Profile p = ConfigManager.profile(profile);
        int index = p == null ? -1 : p.rules.indexOf(rule);
        if (index < 0) return false;
        p.rules.remove(index);
        history = history.pushed(new Deleted(profile, ConfigManager.copy(rule), index));
        saved(profile);
        return true;
    }

    /** The newest deleted rule (of that profile, if given). */
    public static Optional<Deleted> latest(Optional<String> profile) {
        return history.latest(profile);
    }

    /** Puts the rule back where it was. Returns its name (renamed if the name is taken now); empty if the profile is gone. */
    public static Optional<String> restore(Deleted d) {
        Profile p = ConfigManager.profile(d.profile());
        if (p == null) return Optional.empty();
        Rule r = ConfigManager.copy(d.rule());
        r.name = ConfigManager.uniqueRuleName(d.profile(), r.name);
        p.rules = new ArrayList<>(Reinsert.apply(p.rules, r, d.index()));
        history = history.without(d);
        saved(d.profile());
        return Optional.of(r.name);
    }

    private static void saved(String profile) {
        ConfigManager.saveProfile(profile);
        TriggerEngine.clearCaches();
    }
}
