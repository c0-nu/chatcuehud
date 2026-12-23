package com.c0.chatcuehud;

import com.c0.chatcuehud.source.Accepts;
import com.c0.chatcuehud.source.Source;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Matches incoming text against the rules of all active profiles.
 *
 * Regex matching runs on one long-lived background thread so many rules never stall the game.
 * The results are applied on the game thread, timed from when the message was received
 * (so a late result doesn't shorten timers; one that arrives after its overlay would have
 * ended is simply not shown). While a rule that hides or rewrites chat is on, chat lines are
 * held back until matching is done and then shown as-is, rewritten, or not at all.
 */
public final class TriggerEngine {
    /** One rule to check, captured on the game thread. */
    record Candidate(String key, Rule rule) {}

    /** A rule whose pattern matched (computed on the worker). */
    private record Hit(String key, Rule rule, MatchResult match) {}

    private static final Pattern GROUP_REF = Pattern.compile("\\$(\\d)|\\$\\{([A-Za-z][A-Za-z0-9]*)}");
    /** Used by both threads. */
    private static final Map<String, Pattern> PATTERN_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> TOO_SLOW = ConcurrentHashMap.newKeySet();
    /** Game thread only. */
    private static final Map<String, Long> LAST_FIRED = new HashMap<>();
    private static final Map<String, ArrayDeque<Long>> MATCH_TIMES = new HashMap<>();

    /** Single worker, created once and reused for every message. */
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ChatCue-matcher");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });

    private TriggerEngine() {}

    /** Runs matching work on the shared worker thread. */
    static void onWorker(Runnable work) {
        WORKER.execute(work);
    }

    /** Game thread. The enabled rules of all active profiles that read this source, in rule order. */
    static List<Candidate> candidates(Source source) {
        return ConfigManager.profiles().entrySet().stream()
                .filter(e -> ConfigManager.isActive(e.getValue()))
                .flatMap(e -> e.getValue().rules.stream()
                        .filter(r -> r != null && r.enabled && r.pattern != null && !r.pattern.isEmpty())
                        .filter(r -> Accepts.apply(r.source, source))
                        .map(r -> new Candidate(e.getKey() + "/" + r.name, r)))
                .toList();
    }

    public static void clearCaches() {
        PATTERN_CACHE.clear();
        LAST_FIRED.clear();
        MATCH_TIMES.clear();
        TOO_SLOW.clear();
    }

    /**
     * Called on the game thread when text arrives.
     * @return false if the chat line is held back (it is shown later by this class).
     */
    public static boolean process(Component message, String sender, Source source) {
        if (!ConfigManager.get().enabled || message == null) return true;
        String text = message.getString();
        if (text.isEmpty()) return true;

        boolean chatSource = source == Source.CHAT || source == Source.SYSTEM;
        boolean hold = false;
        List<Candidate> candidates = new ArrayList<>();
        for (var entry : ConfigManager.profiles().entrySet()) {
            Profile profile = entry.getValue();
            if (!ConfigManager.isActive(profile)) continue;
            for (Rule rule : profile.rules) {
                if (rule == null || !rule.enabled || rule.pattern == null || rule.pattern.isEmpty()) continue;
                // Hold every chat line while any chat-changing rule is on, so lines keep their order.
                if (chatSource && changesChat(rule) && appliesToChat(rule.source)) hold = true;
                if (Accepts.apply(rule.source, source)) candidates.add(new Candidate(entry.getKey() + "/" + rule.name, rule));
            }
        }
        if (candidates.isEmpty()) return true;

        long receivedAt = Util.getMillis();
        String player = playerName();
        boolean held = hold;
        long budget = Math.max(1, ConfigManager.get().regexTimeLimitMs) * 1_000_000L;
        WORKER.execute(() -> {
            List<Hit> hits = new ArrayList<>();
            for (Candidate c : candidates) {
                MatchResult m = match(c.rule, player, text, budget);
                if (m != null) hits.add(new Hit(c.key, c.rule, m));
            }
            Minecraft.getInstance().execute(() -> applyHits(hits, message, text, sender, player, receivedAt, held));
        });
        return !held;
    }

    /** Game thread: runs the actions of the matched rules, in rule order. */
    private static void applyHits(List<Hit> hits, Component original, String text, String sender, String player,
                                  long receivedAt, boolean held) {
        boolean cancel = false;
        Component replacement = null;
        for (Hit h : hits) {
            Rule rule = h.rule;
            if (!conditionsMet(rule) || !counted(h.key, rule, receivedAt)) continue;
            apply(rule, h.match, text, sender, player, receivedAt);
            if (rule.cancelMessage) cancel = true;
            else if (replacement == null && (rule.chatReplace != null || rule.chatColor != null)) {
                String t = rule.chatReplace != null ? fill(rule.chatReplace, h.match, text, sender, player) : text;
                MutableComponent c = Component.literal(t);
                if (rule.chatColor != null) c = c.withColor(Colors.parse(rule.chatColor, 0xFFFFFFFF) & 0xFFFFFF);
                replacement = c;
            }
            if (rule.stopProcessing) break;
        }
        if (held && !cancel) {
            Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(replacement != null ? replacement : original);
        }
    }

    /** Count ("every Nth match") and cooldown, measured from when the message arrived. */
    private static boolean counted(String key, Rule rule, long at) {
        if (rule.count > 1) {
            var times = MATCH_TIMES.computeIfAbsent(key, k -> new ArrayDeque<>());
            times.addLast(at);
            if (rule.countWindowMs > 0) while (!times.isEmpty() && at - times.peekFirst() > rule.countWindowMs) times.pollFirst();
            if (times.size() < rule.count) return false;
            times.clear();
        }
        Long last = LAST_FIRED.get(key);
        if (rule.cooldownMs > 0 && last != null && at - last < rule.cooldownMs) return false;
        LAST_FIRED.put(key, at);
        return true;
    }

    private static boolean changesChat(Rule rule) {
        return rule.cancelMessage || rule.chatReplace != null || rule.chatColor != null;
    }

    private static boolean appliesToChat(String source) {
        return source == null || switch (source.toLowerCase(Locale.ROOT)) {
            case "all", "chat", "system", "game" -> true;
            default -> false;
        };
    }

    static boolean conditionsMet(Rule rule) {
        if (rule.requireVisible != null) for (String id : rule.requireVisible) if (!OverlayManager.isVisible(id)) return false;
        if (rule.requireHidden != null) for (String id : rule.requireHidden) if (OverlayManager.isVisible(id)) return false;
        return true;
    }


    /** Any thread. Returns the first match, or null (also when the pattern is broken or too slow). */
    private static MatchResult match(Rule rule, String player, String message, long budgetNanos) {
        return search(rule, player, budgetNanos, p -> {
            Matcher m = SafeRegex.find(p, message, budgetNanos);
            return m == null ? null : m.toMatchResult();
        }, null);
    }

    /** Any thread. Every match, for live lists (empty when the pattern is broken or too slow). */
    static List<MatchResult> matchAll(Rule rule, String player, String text, long budgetNanos, int limit) {
        return search(rule, player, budgetNanos, p -> SafeRegex.findAll(p, text, budgetNanos, limit), List.of());
    }

    /** Runs a search with the rule's compiled pattern; a pattern that ran out of time is not tried again. */
    private static <T> T search(Rule rule, String player, long budgetNanos, Function<Pattern, T> run, T none) {
        String mode = rule.match == null ? "regex" : rule.match.toLowerCase(Locale.ROOT);
        boolean regex = mode.equals("regex");
        final String raw = rule.pattern.contains("{player}")
                ? rule.pattern.replace("{player}", regex ? Pattern.quote(player) : player) : rule.pattern;
        // 複数行をつないだ文字では、^ と $（完全一致・で始まる・で終わる）を行ごとに効かせる。
        boolean multiline = Accepts.apply(rule.source, Source.TAB_WHOLE);
        String cacheKey = mode + '\0' + rule.ignoreCase + '\0' + multiline + '\0' + raw;
        if (TOO_SLOW.contains(cacheKey)) return none;
        Pattern p = PATTERN_CACHE.computeIfAbsent(cacheKey, k -> compile(rule, mode, raw, multiline));
        try {
            return run.apply(p);
        } catch (SafeRegex.TimeoutException e) {
            if (TOO_SLOW.add(cacheKey)) {
                ChatCueClient.LOGGER.warn("Rule '{}' was stopped: its pattern took longer than {} ms", rule.name,
                        budgetNanos / 1_000_000);
                Minecraft.getInstance().execute(() -> ChatCueClient.notify(
                        Component.translatable("chatcuehud.msg.regex_too_slow", rule.name).withStyle(ChatFormatting.RED)));
            }
            return none;
        }
    }

    private static Pattern compile(Rule rule, String mode, String raw, boolean multiline) {
        String expr = switch (mode) {
            case "contains" -> Pattern.quote(raw);
            case "exact" -> "^" + Pattern.quote(raw) + "$";
            case "startswith" -> "^" + Pattern.quote(raw);
            case "endswith" -> Pattern.quote(raw) + "$";
            default -> raw;
        };
        int flags = rule.ignoreCase ? Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE : 0;
        if (multiline) flags |= Pattern.MULTILINE;
        try {
            return Pattern.compile(expr, flags);
        } catch (PatternSyntaxException e) {
            ChatCueClient.LOGGER.warn("Invalid regex in rule '{}': {}", rule.name, e.getDescription());
            return Pattern.compile("(?!)"); // never matches; cached so we only warn once
        }
    }

    /** Game thread. Runs hide / show / sound. receivedAt = when the message arrived. */
    private static void apply(Rule rule, MatchResult m, String message, String sender, String player, long receivedAt) {
        if (rule.hide != null) {
            for (String id : rule.hide) {
                if ("*".equals(id)) OverlayManager.hideAll();
                else OverlayManager.hide(id);
            }
        }
        long late = Util.getMillis() - receivedAt;
        Overlay spec = rule.show;
        if (spec != null) {
            String id = overlayId(rule);
            if (rule.toggle && OverlayManager.isVisible(id)) {
                OverlayManager.hide(id);
            } else {
                String text = fill(spec.text == null ? "" : spec.text, m, message, sender, player);
                long duration = spec.durationMs;
                if (spec.durationFromGroup >= 0 && spec.durationFromGroup <= m.groupCount()) {
                    try {
                        duration = (long) (Double.parseDouble(m.group(spec.durationFromGroup).replace(",", "")) * 1000);
                    } catch (NumberFormatException | NullPointerException ignored) {}
                }
                // Too late: it would already have disappeared.
                if (duration > 0 && late >= duration) return;
                OverlayManager.show(id, spec, text, duration, receivedAt);
            }
        }
        if (rule.sound != null && rule.sound.id != null && late < 1500) {
            playSound(rule.sound.id, rule.sound.volume, rule.sound.pitch);
        }
    }

    static String fill(String template, MatchResult m, String message, String sender, String player) {
        return substitute(template, m).replace("{message}", message)
                .replace("{sender}", sender == null ? "" : sender).replace("{player}", player);
    }

    /** The id of the rule's overlay (the rule name when none is set). */
    static String overlayId(Rule rule) {
        return rule.show.id != null && !rule.show.id.isEmpty() ? rule.show.id : rule.name;
    }

    /** Replaces $0-$9 and ${name} with regex captures (missing groups become ""). */
    private static String substitute(String template, MatchResult m) {
        Matcher ref = GROUP_REF.matcher(template);
        StringBuilder out = new StringBuilder();
        while (ref.find()) {
            String value;
            try {
                value = ref.group(1) != null ? m.group(Integer.parseInt(ref.group(1))) : m.group(ref.group(2));
            } catch (IndexOutOfBoundsException | IllegalArgumentException | UnsupportedOperationException e) {
                value = "";
            }
            ref.appendReplacement(out, Matcher.quoteReplacement(value == null ? "" : value));
        }
        ref.appendTail(out);
        return out.toString();
    }

    public static void playSound(String id, float volume, float pitch) {
        Identifier sid = Identifier.tryParse(id);
        if (sid == null) {
            ChatCueClient.LOGGER.warn("Invalid sound id '{}'", id);
            return;
        }
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getOptional(sid)
                .orElseGet(() -> SoundEvent.createVariableRangeEvent(sid)); // allows resource-pack sounds
        com.c0.chatcuehud.platform.PlayUiSound.apply(event, pitch, volume);
    }

    /** Editor's tester (game thread, one rule): returns the captures or null. */
    public static String[] test(Rule rule, String message) {
        MatchResult m = match(rule, playerName(), message, SafeRegex.EDITOR_BUDGET_NANOS);
        if (m == null) return null;
        String[] groups = new String[m.groupCount() + 1];
        for (int i = 0; i <= m.groupCount(); i++) groups[i] = m.group(i);
        return groups;
    }

    /** Editor's "Try" button: runs a rule's actions as if the message matched. */
    public static void fire(Rule rule, String message) {
        String msg = message == null ? "" : message;
        MatchResult m = match(rule, playerName(), msg, SafeRegex.EDITOR_BUDGET_NANOS);
        if (m == null) {
            Matcher empty = Pattern.compile("").matcher("");
            empty.find();
            m = empty.toMatchResult();
        }
        apply(rule, m, msg, "test", playerName(), Util.getMillis());
    }

    public static String playerName() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null ? mc.player.getGameProfile().name() : mc.getUser().getName();
    }
}
