package com.c0.chatcuehud;

import com.c0.chatcuehud.source.Source;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Fields;
import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.gui.ImportScreen;
import com.c0.chatcuehud.gui.PositionScreen;
import com.c0.chatcuehud.gui.ProfilesScreen;
import com.c0.chatcuehud.gui.RuleEditScreen;
import com.c0.chatcuehud.gui.RuleListScreen;
import com.c0.chatcuehud.gui.TrashScreen;
import com.c0.chatcuehud.share.Incoming;
import com.c0.chatcuehud.trash.Entry;
import com.c0.chatcuehud.undo.Deleted;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/** /chatcue (alias /cue). Only changes this mod's own settings; never sends anything to the server. */
public final class Commands {
    public static final List<String> ANCHORS = List.of("center", "top", "bottom", "left", "right",
            "top_left", "top_right", "bottom_left", "bottom_right");

    private static final SuggestionProvider<FabricClientCommandSource> PROFILES = (c, b) ->
            suggest(ConfigManager.names().stream().map(Commands::quote), b);
    private static final SuggestionProvider<FabricClientCommandSource> RULES = (c, b) -> {
        Profile p = ConfigManager.profile(StringArgumentType.getString(c, "profile"));
        return suggest(p == null ? Stream.empty() : p.rules.stream().map(r -> quote(r.name)), b);
    };
    private static final SuggestionProvider<FabricClientCommandSource> TRASHED = (c, b) ->
            suggest(ConfigManager.trashEntries().stream().map(e -> quote(e.profile())).distinct(), b);
    private static final SuggestionProvider<FabricClientCommandSource> FIELDS = (c, b) ->
            suggest(Fields.names(), b);
    private static final SuggestionProvider<FabricClientCommandSource> ANCHOR = (c, b) ->
            suggest(ANCHORS, b);

    private static final int HELP_LINES = 7;

    private Commands() {}

    /**
     * 打ちかけの文字で始まる候補だけを出す（大文字小文字は区別しない）。
     * 26.4 で SharedSuggestionProvider が無くなったので、版によらない形で自前に持つ。
     */
    private static CompletableFuture<Suggestions> suggest(Stream<String> candidates, SuggestionsBuilder b) {
        String typed = b.getRemaining().toLowerCase(java.util.Locale.ROOT);
        candidates.filter(c -> c.toLowerCase(java.util.Locale.ROOT).startsWith(typed)).forEach(b::suggest);
        return b.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggest(Iterable<String> candidates, SuggestionsBuilder b) {
        return suggest(java.util.stream.StreamSupport.stream(candidates.spliterator(), false), b);
    }

    static void register(CommandDispatcher<FabricClientCommandSource> d) {
        var root = d.register(literal("chatcue")
                .executes(c -> open(new ProfilesScreen(null)))
                .then(literal("help").executes(Commands::help))
                .then(literal("gui").executes(c -> open(new ProfilesScreen(null))))
                .then(literal("reload").executes(c -> {
                    boolean ok = ChatCueClient.reload();
                    ok(c, ok ? tr("reloaded", ConfigManager.profiles().size())
                            : tr("reload_failed", ConfigManager.lastError()), ok);
                    if (ok) ChatCueClient.notifyProblems();
                    return ok ? 1 : 0;
                }))
                .then(literal("list").executes(Commands::list))
                .then(literal("test").then(argument("message", StringArgumentType.greedyString()).executes(c -> {
                    String msg = StringArgumentType.getString(c, "message");
                    info(c, tr("test", msg));
                    if (TriggerEngine.process(Component.literal(msg), "test", Source.CHAT)) {
                        // Not held back: nothing changes this line in chat.
                    }
                    return 1;
                })))
                .then(literal("hide").then(argument("id", StringArgumentType.string()).executes(c -> {
                    String id = StringArgumentType.getString(c, "id");
                    boolean hid = OverlayManager.hide(id);
                    ok(c, tr(hid ? "hidden" : "not_shown", id), hid);
                    return hid ? 1 : 0;
                })))
                .then(literal("clear").executes(c -> {
                    OverlayManager.clear();
                    ok(c, tr("cleared"), true);
                    return 1;
                }))
                .then(literal("on").executes(c -> setEnabled(c, true)))
                .then(literal("off").executes(c -> setEnabled(c, false)))
                .then(literal("folder").executes(c -> {
                    com.c0.chatcuehud.platform.OpenPath.apply(ConfigManager.dir());
                    return 1;
                }))

                // ---- rules: /cue <action> <profile> <rule> ...
                .then(literal("add").then(profileArg().then(argument("name", StringArgumentType.string())
                        .then(argument("pattern", StringArgumentType.greedyString()).executes(Commands::add)))))
                .then(literal("remove").then(ruleArgs(c -> {
                    Rule r = rule(c);
                    if (r == null || !DeletedRules.remove(profileName(c), r)) return 0;
                    c.getSource().sendFeedback(prefix().append(tr("deleted", r.name).withStyle(ChatFormatting.GREEN))
                            .append(Component.literal(" "))
                            .append(button(tr("button.undo"), "/chatcue undo")));
                    return 1;
                })))
                .then(literal("undo").executes(Commands::undo))
                .then(literal("enable").then(ruleArgs(c -> setRuleEnabled(c, true))))
                .then(literal("disable").then(ruleArgs(c -> setRuleEnabled(c, false))))
                .then(literal("duplicate").then(ruleArgs(c -> {
                    Rule r = rule(c);
                    if (r == null) return 0;
                    String p = profileName(c);
                    Rule copy = ConfigManager.copy(r);
                    copy.name = ConfigManager.uniqueRuleName(p, r.name);
                    List<Rule> rules = ConfigManager.profile(p).rules;
                    rules.add(rules.indexOf(r) + 1, copy);
                    changed(p);
                    ok(c, tr("created", copy.name), true);
                    return 1;
                })))
                .then(literal("edit").then(profileArg()
                        .executes(c -> profile(c) == null ? 0 : open(new RuleListScreen(null, profileName(c))))
                        .then(ruleArg().executes(c -> {
                            Rule r = rule(c);
                            return r == null ? 0 : open(new RuleEditScreen(null, profileName(c), r, false));
                        }))))
                .then(literal("info").then(ruleArgs(c -> {
                    Rule r = rule(c);
                    if (r == null) return 0;
                    info(c, Component.literal(ConfigManager.GSON.toJson(r)));
                    return 1;
                })))
                .then(literal("set").then(profileArg().then(ruleArg()
                        .then(argument("field", StringArgumentType.string()).suggests(FIELDS)
                                .then(argument("value", StringArgumentType.greedyString()).executes(Commands::set))))))
                .then(literal("pos").then(profileArg().then(ruleArg()
                        .executes(c -> {
                            Rule r = rule(c);
                            if (r == null) return 0;
                            String p = profileName(c);
                            return open(new PositionScreen(null, r, () -> changed(p)));
                        })
                        .then(argument("anchor", StringArgumentType.word()).suggests(ANCHOR)
                                .executes(c -> pos(c, 0, 0))
                                .then(argument("x", IntegerArgumentType.integer())
                                        .then(argument("y", IntegerArgumentType.integer())
                                                .executes(c -> pos(c, IntegerArgumentType.getInteger(c, "x"),
                                                        IntegerArgumentType.getInteger(c, "y")))))))))

                // ---- profiles
                .then(literal("profile")
                        .executes(c -> open(new ProfilesScreen(null)))
                        .then(literal("list").executes(Commands::list))
                        .then(literal("create").then(argument("profile", StringArgumentType.string()).executes(c -> {
                            String name = profileName(c);
                            boolean ok = ConfigManager.createProfile(name, null);
                            ok(c, ok ? tr("profile.created", name) : tr("profile.create_failed"), ok);
                            return ok ? 1 : 0;
                        })))
                        .then(literal("enable").then(profileArg().executes(c -> setProfileEnabled(c, true))))
                        .then(literal("disable").then(profileArg().executes(c -> setProfileEnabled(c, false))))
                        .then(literal("copy").then(profileArg().then(argument("to", StringArgumentType.string()).executes(c -> {
                            Profile p = profile(c);
                            if (p == null) return 0;
                            String to = StringArgumentType.getString(c, "to");
                            boolean ok = ConfigManager.createProfile(to, ConfigManager.copy(p));
                            ok(c, ok ? tr("created", to) : tr("profile.copy_failed"), ok);
                            return ok ? 1 : 0;
                        }))))
                        .then(literal("rename").then(profileArg().then(argument("to", StringArgumentType.string()).executes(c -> {
                            boolean ok = ConfigManager.renameProfile(profileName(c), StringArgumentType.getString(c, "to"));
                            ok(c, tr(ok ? "profile.renamed" : "profile.rename_failed"), ok);
                            return ok ? 1 : 0;
                        }))))
                        .then(literal("delete").then(profileArg().executes(c -> {
                            String name = profileName(c);
                            if (!ConfigManager.deleteProfile(name)) {
                                ok(c, tr("delete_failed"), false);
                                return 0;
                            }
                            c.getSource().sendFeedback(prefix().append(tr("profile.trashed", name).withStyle(ChatFormatting.GREEN))
                                    .append(Component.literal(" "))
                                    .append(button(tr("button.restore"), "/chatcue profile restore " + quote(name))));
                            return 1;
                        })))
                        .then(literal("trash").executes(c -> open(new TrashScreen(null))))
                        .then(literal("restore").then(argument("profile", StringArgumentType.string()).suggests(TRASHED)
                                .executes(Commands::restoreProfile)))
                        .then(literal("server")
                                .then(literal("add").then(profileArg().then(argument("address", StringArgumentType.greedyString()).executes(c -> {
                                    Profile p = profile(c);
                                    if (p == null) return 0;
                                    String a = StringArgumentType.getString(c, "address").trim();
                                    if (!p.servers.contains(a)) p.servers.add(a);
                                    changed(profileName(c));
                                    ok(c, tr("server.added", profileName(c), String.join(", ", p.servers)), true);
                                    return 1;
                                }))))
                                .then(literal("remove").then(profileArg().then(argument("address", StringArgumentType.greedyString()).executes(c -> {
                                    Profile p = profile(c);
                                    if (p == null) return 0;
                                    boolean ok = p.servers.remove(StringArgumentType.getString(c, "address").trim());
                                    changed(profileName(c));
                                    ok(c, tr(ok ? "server.removed" : "server.not_found"), ok);
                                    return ok ? 1 : 0;
                                }))))))

                // ---- export / import (per profile)
                .then(literal("export").then(profileArg()
                        .executes(Commands::exportProfile)
                        .then(ruleArg().executes(c -> {
                            Rule r = rule(c);
                            if (r == null) return 0;
                            Minecraft.getInstance().keyboardHandler.setClipboard(ConfigManager.toShareCode(r));
                            ok(c, tr("rule_copied", r.name), true);
                            return 1;
                        }))))
                .then(literal("import")
                        .executes(c -> importClipboard(c, null))
                        .then(argument("name", StringArgumentType.string())
                                .executes(c -> importClipboard(c, StringArgumentType.getString(c, "name"))))));

        d.register(literal("cue").redirect(root).executes(c -> open(new ProfilesScreen(null))));
    }

    // ------------------------------------------------------------------ actions

    private static int add(CommandContext<FabricClientCommandSource> c) {
        String p = profileName(c);
        if (ConfigManager.profile(p) == null && !ConfigManager.createProfile(p, null)) {
            ok(c, tr("profile.bad_name", p), false);
            return 0;
        }
        String name = StringArgumentType.getString(c, "name");
        if (ConfigManager.findRule(p, name) != null) {
            ok(c, tr("rule.exists", name), false);
            return 0;
        }
        Rule r = new Rule();
        r.name = name;
        r.pattern = StringArgumentType.getString(c, "pattern");
        r.show = new Overlay();
        r.show.id = name;
        r.show.text = name;
        ConfigManager.profile(p).rules.add(r);
        changed(p);
        c.getSource().sendFeedback(prefix().append(tr("rule.added", name, p).withStyle(ChatFormatting.GREEN))
                .append(Component.literal(" "))
                .append(button(tr("button.edit"), "/chatcue edit " + quote(p) + " " + quote(name)))
                .append(Component.literal(" "))
                .append(button(tr("button.pos"), "/chatcue pos " + quote(p) + " " + quote(name))));
        return 1;
    }

    private static int set(CommandContext<FabricClientCommandSource> c) {
        Rule r = rule(c);
        if (r == null) return 0;
        String field = StringArgumentType.getString(c, "field");
        String value = StringArgumentType.getString(c, "value");
        return Fields.set(r, field, value)
                .map(problem -> {
                    ok(c, tr("set.failed." + problem.name().toLowerCase(Locale.ROOT), field), false);
                    return 0;
                })
                .orElseGet(() -> {
                    changed(profileName(c));
                    ok(c, Component.literal(r.name + "." + field + " = " + value), true);
                    return 1;
                });
    }

    /** 一番新しく削除したルールを戻す。 */
    private static int undo(CommandContext<FabricClientCommandSource> c) {
        Optional<Deleted> d = DeletedRules.latest(Optional.empty());
        if (d.isEmpty()) {
            ok(c, tr("undo.nothing"), false);
            return 0;
        }
        return DeletedRules.restore(d.get())
                .map(name -> {
                    ok(c, tr("undo.done", name, d.get().profile()), true);
                    return 1;
                })
                .orElseGet(() -> {
                    ok(c, tr("profile.missing", d.get().profile()), false);
                    return 0;
                });
    }

    /** ゴミ箱から、その名前で一番新しく削除したものを戻す。 */
    private static int restoreProfile(CommandContext<FabricClientCommandSource> c) {
        String name = profileName(c);
        Optional<Entry> entry = ConfigManager.trashEntries().stream()
                .filter(e -> e.profile().equalsIgnoreCase(name)).findFirst();
        if (entry.isEmpty()) {
            ok(c, tr("trash.missing", name), false);
            return 0;
        }
        return ConfigManager.restoreProfile(entry.get())
                .map(restored -> {
                    ChatCueClient.afterProfileChange();
                    ok(c, tr("trash.restored", restored), true);
                    return 1;
                })
                .orElseGet(() -> {
                    ok(c, tr("trash.restore_failed", name), false);
                    return 0;
                });
    }

    private static int pos(CommandContext<FabricClientCommandSource> c, int x, int y) {
        Rule r = rule(c);
        if (r == null) return 0;
        String anchor = StringArgumentType.getString(c, "anchor");
        if (!ANCHORS.contains(anchor)) {
            ok(c, tr("pos.bad_anchor", String.join(", ", ANCHORS)), false);
            return 0;
        }
        if (r.show == null) r.show = new Overlay();
        r.show.anchor = anchor;
        r.show.offsetX = x;
        r.show.offsetY = y;
        changed(profileName(c));
        ok(c, tr("pos.set", r.name, anchor, x, y), true);
        return 1;
    }

    private static int setRuleEnabled(CommandContext<FabricClientCommandSource> c, boolean enabled) {
        Rule r = rule(c);
        if (r == null) return 0;
        r.enabled = enabled;
        changed(profileName(c));
        ok(c, tr(enabled ? "rule.enabled" : "rule.disabled", r.name), true);
        return 1;
    }

    private static int setProfileEnabled(CommandContext<FabricClientCommandSource> c, boolean enabled) {
        Profile p = profile(c);
        if (p == null) return 0;
        p.enabled = enabled;
        changed(profileName(c));
        ok(c, tr(enabled ? "profile.on" : "profile.off", profileName(c)), true);
        return 1;
    }

    private static int setEnabled(CommandContext<FabricClientCommandSource> c, boolean enabled) {
        ConfigManager.get().enabled = enabled;
        ConfigManager.saveConfig();
        if (!enabled) OverlayManager.clear();
        ok(c, tr(enabled ? "mod.on" : "mod.off"), true);
        return 1;
    }

    private static int list(CommandContext<FabricClientCommandSource> c) {
        info(c, tr(ConfigManager.get().enabled ? "list.title" : "list.title_mod_off"));
        if (ConfigManager.profiles().isEmpty()) info(c, tr("list.empty"));
        for (var e : ConfigManager.profiles().entrySet()) {
            String name = e.getKey();
            Profile p = e.getValue();
            String state = !p.enabled ? "list.off" : ConfigManager.serverAllowed(p) ? "list.on" : "list.on_other_server";
            MutableComponent line = tr(state, name, p.rules.size())
                    .withStyle(ConfigManager.isActive(p) ? ChatFormatting.GREEN : ChatFormatting.GRAY)
                    .append(Component.literal(" "))
                    .append(button(tr(p.enabled ? "button.turn_off" : "button.turn_on"),
                            "/chatcue profile " + (p.enabled ? "disable " : "enable ") + quote(name)))
                    .append(Component.literal(" "))
                    .append(button(tr("button.edit"), "/chatcue edit " + quote(name)));
            c.getSource().sendFeedback(line);
        }
        return 1;
    }

    private static int exportProfile(CommandContext<FabricClientCommandSource> c) {
        String name = profileName(c);
        if (profile(c) == null) return 0;
        try {
            var file = ConfigManager.exportToFile(name);
            Minecraft.getInstance().keyboardHandler.setClipboard(ConfigManager.shareCode(name));
            ok(c, tr("exported", "exports/" + file.getFileName()), true);
            return 1;
        } catch (Exception e) {
            ok(c, tr("export_failed", String.valueOf(e.getMessage())), false);
            return 0;
        }
    }

    /** 確認画面を開くだけ。読み込むかどうかは画面で決める。 */
    private static int importClipboard(CommandContext<FabricClientCommandSource> c, String name) {
        return open(new ImportScreen(null, List.of(
                Incoming.fromClipboard(Minecraft.getInstance().keyboardHandler.getClipboard(), Optional.ofNullable(name)))));
    }

    private static int help(CommandContext<FabricClientCommandSource> c) {
        IntStream.rangeClosed(1, HELP_LINES).forEach(i -> info(c, tr("help." + i)));
        return 1;
    }

    // ------------------------------------------------------------------ helpers

    private static RequiredArgumentBuilder<FabricClientCommandSource, String> profileArg() {
        return argument("profile", StringArgumentType.string()).suggests(PROFILES);
    }

    private static RequiredArgumentBuilder<FabricClientCommandSource, String> ruleArg() {
        return argument("rule", StringArgumentType.string()).suggests(RULES);
    }

    private static RequiredArgumentBuilder<FabricClientCommandSource, String> ruleArgs(
            com.mojang.brigadier.Command<FabricClientCommandSource> run) {
        return profileArg().then(ruleArg().executes(run));
    }

    private static String profileName(CommandContext<FabricClientCommandSource> c) {
        return StringArgumentType.getString(c, "profile");
    }

    private static Profile profile(CommandContext<FabricClientCommandSource> c) {
        Profile p = ConfigManager.profile(profileName(c));
        if (p == null) ok(c, tr("profile.missing", profileName(c)), false);
        return p;
    }

    private static Rule rule(CommandContext<FabricClientCommandSource> c) {
        if (profile(c) == null) return null;
        String name = StringArgumentType.getString(c, "rule");
        Rule r = ConfigManager.findRule(profileName(c), name);
        if (r == null) ok(c, tr("rule.missing", name), false);
        return r;
    }

    /** Saves a profile and refreshes caches after its rules changed. */
    public static void changed(String profile) {
        ConfigManager.saveProfile(profile);
        TriggerEngine.clearCaches();
    }

    private static int open(net.minecraft.client.gui.screens.Screen screen) {
        ChatCueClient.openLater(screen);
        return 1;
    }

    public static String quote(String s) {
        if (s == null) return "\"\"";
        return s.matches("[0-9A-Za-z_\\-.+]+") ? s : "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static MutableComponent button(MutableComponent label, String command) {
        return label.withStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW)
                .withClickEvent(new ClickEvent.RunCommand(command)));
    }

    public static MutableComponent prefix() {
        return Component.literal("[ChatCue] ").withStyle(ChatFormatting.AQUA);
    }

    private static void ok(CommandContext<FabricClientCommandSource> c, Component msg, boolean success) {
        c.getSource().sendFeedback(prefix().append(msg.copy().withStyle(success ? ChatFormatting.GREEN : ChatFormatting.RED)));
    }

    private static void info(CommandContext<FabricClientCommandSource> c, Component msg) {
        c.getSource().sendFeedback(prefix().append(msg.copy().withStyle(ChatFormatting.GRAY)));
    }

    /** 画面・チャットに出す文はすべて lang ファイルの chatcuehud.cmd.* から取る。 */
    private static MutableComponent tr(String key, Object... args) {
        return Component.translatable("chatcuehud.cmd." + key, args);
    }
}
