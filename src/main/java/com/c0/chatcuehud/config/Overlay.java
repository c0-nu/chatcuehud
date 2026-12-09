package com.c0.chatcuehud.config;

public class Overlay {
    /** Identifier used by "hide" in other rules. Defaults to the rule name. */
    public String id = null;

    /**
     * Text to draw. "\n" for new lines. Placeholders:
     * $0..$9 / ${groupName} regex captures, {message} whole message, {sender} chat sender,
     * {player} your name, {remaining} seconds left until it disappears.
     */
    public String text = "";
    /** "#RRGGBB" or "#AARRGGBB". */
    public String color = "#FFFFFF";
    public float scale = 2.0f;
    public boolean shadow = true;
    /** Box behind the text/image, e.g. "#80000000". null = none. */
    public String background = null;

    /** center, top, bottom, left, right, top_left, top_right, bottom_left, bottom_right. */
    public String anchor = "center";
    public int offsetX = 0;
    public int offsetY = 0;

    /** How long to show. 0 = until hidden by another rule or /chatcue hide. */
    public long durationMs = 3000;
    /** If >= 0, take the duration (in seconds) from this regex group, e.g. "timer (\\d+)" -> 1. */
    public int durationFromGroup = -1;
    public long fadeInMs = 150;
    public long fadeOutMs = 400;
    /** Blink period (0 = no blinking). */
    public long blinkMs = 0;

    /** Whole-screen tint while visible, e.g. "#40FF0000". null = none. */
    public String screenTint = null;

    /** Draw a bar under the text that shrinks until the overlay disappears (timed overlays only). */
    public boolean progressBar = false;
    public String progressColor = "#FFFFFF";
    /** Played when a timed overlay runs out on its own (not when hidden by a rule). Handy for cooldowns. */
    public Sound endSound = null;

    /** Image file inside config/chattrigger/images/ (PNG). null = none. */
    public String image = null;
    /** Draw size of the image in GUI pixels (0 = image's own size). */
    public int imageWidth = 0;
    public int imageHeight = 0;
}
