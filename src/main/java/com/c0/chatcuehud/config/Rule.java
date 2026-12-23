package com.c0.chatcuehud.config;

import java.util.ArrayList;
import java.util.List;

public class Rule {
    public String name = "rule";
    public boolean enabled = true;

    /** Text to look for. Meaning depends on {@link #match}. "{player}" is replaced with your own name. */
    public String pattern = "";
    /** "regex" (default), "contains", "exact", "startsWith", "endsWith". */
    public String match = "regex";
    public boolean ignoreCase = true;
    /**
     * "all" (default, everything below), "chat" (player chat), "system" (server/game messages),
     * "actionbar", "title", "subtitle", "bossbar"; and (not part of "all") "scoreboard", "scoreboardTitle",
     * "tabHeader" (header and footer lines), "tabList" (player names),
     * "tabWhole" (the whole Tab list as one text: every match becomes a line of a live list, see TriggerEngine).
     */
    public String source = "all";

    /** Fire only after the pattern matched this many times (e.g. 3 = every third message). */
    public int count = 1;
    /** Matches older than this don't count towards {@link #count}. 0 = no limit. */
    public long countWindowMs = 0;
    /** Only fire while all of these overlay ids are visible. */
    public List<String> requireVisible = new ArrayList<>();
    /** Only fire while none of these overlay ids are visible. */
    public List<String> requireHidden = new ArrayList<>();

    /** Replace the message shown in chat (captures like $1 work). null = keep it. */
    public String chatReplace = null;
    /** Recolor the message shown in chat, e.g. "#FFAA00" or "gold". null = keep it. */
    public String chatColor = null;

    /** Minimum time between two firings of this rule. */
    public long cooldownMs = 0;
    /** Hide the matched message from the chat window. */
    public boolean cancelMessage = false;
    /** Stop checking later rules once this one matched. */
    public boolean stopProcessing = false;

    /** Overlay to show (null = show nothing). */
    public Overlay show = null;
    /** If true and the overlay with the same id is already visible, hide it instead (A toggles). */
    public boolean toggle = false;
    /** Overlay ids to hide when this rule matches. "*" hides all. */
    public List<String> hide = new ArrayList<>();
    /** Sound to play (null = no sound). */
    public Sound sound = null;
}
