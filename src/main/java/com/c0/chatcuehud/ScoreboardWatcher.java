package com.c0.chatcuehud;

import com.c0.chatcuehud.source.Source;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Checks the sidebar every tick: its title and each visible line (with team prefix/suffix, as drawn).
 * A line runs the rules when it appears or its text changes.
 */
final class ScoreboardWatcher {
    /** バニラのサイドバーと同じ並び・同じ上限。 */
    private static final int MAX_LINES = 15;
    private static final Comparator<PlayerScoreEntry> ORDER = Comparator.comparingInt(PlayerScoreEntry::value).reversed()
            .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

    /** Game thread only. */
    private static Map<String, String> title = Map.of();
    private static Map<String, String> lines = Map.of();

    private ScoreboardWatcher() {}

    static void tick(Minecraft mc) {
        Objective sidebar = mc.level == null || mc.player == null ? null
                : shown(mc.level.getScoreboard(), mc.player.getScoreboardName());
        Map<String, Component> nowTitle = new LinkedHashMap<>();
        Map<String, Component> nowLines = new LinkedHashMap<>();
        if (sidebar != null) {
            Scoreboard board = sidebar.getScoreboard();
            nowTitle.put("title", sidebar.getDisplayName());
            board.listPlayerScores(sidebar).stream()
                    .filter(e -> !e.isHidden())
                    .sorted(ORDER)
                    .limit(MAX_LINES)
                    .forEach(e -> nowLines.put(e.owner(), PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()), e.ownerName())));
        }
        title = Watched.fire(title, nowTitle, Source.SCOREBOARD_TITLE);
        lines = Watched.fire(lines, nowLines, Source.SCOREBOARD);
    }

    /** バニラと同じ選び方: 自分のチームの色のサイドバーがあればそれ、なければ通常のサイドバー。 */
    private static Objective shown(Scoreboard board, String self) {
        PlayerTeam team = board.getPlayersTeam(self);
        Objective byTeam = team == null ? null
                : team.getColor().map(c -> board.getDisplayObjective(c.displaySlot())).orElse(null);
        return byTeam != null ? byTeam : board.getDisplayObjective(DisplaySlot.SIDEBAR);
    }
}
