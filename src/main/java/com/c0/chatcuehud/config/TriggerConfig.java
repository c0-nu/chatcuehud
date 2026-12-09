package com.c0.chatcuehud.config;

import java.util.List;

/** Global settings: config/chatcuehud/config.json. Rules live in profiles/<name>.json. */
public class TriggerConfig {
    /** Master switch (also toggled by /cue on|off). */
    public boolean enabled = true;
    /** Reload automatically when a file changes on disk. */
    public boolean autoReload = true;
    /**
     * Time limit for one rule's pattern on one message, in ms. Matching runs on a background
     * thread; a rule that goes over the limit is stopped until the rules are reloaded.
     */
    public long regexTimeLimitMs = 1000;
    /** The rule editor opens in the one-page simple layout (switchable on the screen; the last choice is kept). */
    public boolean simpleEditor = true;
    /**
     * 「オンラインで探す」の説明（GitHub に接続すること）に同意したか。false の間は、押すたびに先に説明を出す。
     * 同意しても自動では通信しない（画面を開いたときと「再読み込み」のときだけ）。
     */
    public boolean onlineConsent = false;

    /** v0.1 kept rules here; v0.2 had a single active profile. Both are migrated on load. */
    public List<Rule> rules = null;
    public String activeProfile = null;
}
