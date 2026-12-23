package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.Commands;
import com.c0.chatcuehud.TriggerEngine;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Fields;
import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.config.Sound;
import com.c0.chatcuehud.edit.Seconds;
import com.c0.chatcuehud.edit.UsesDetailed;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Edits one rule on a working copy; nothing changes until Save. */
public class RuleEditScreen extends BaseScreen {
    // 表示名は lang の chatcuehud.edit.tab.<名前> / chatcuehud.match.<値> / source.<値> / anchor.<値>。
    private static final List<String> TABS = List.of("condition", "advanced", "display", "time", "look", "action");
    private static final List<String> MATCH = List.of("regex", "contains", "exact", "startsWith", "endsWith");
    private static final List<String> SOURCE = List.of("all", "chat", "system", "actionbar", "title", "subtitle", "bossbar",
            "scoreboard", "scoreboardTitle", "tabHeader", "tabList", "tabWhole");

    // 簡単設定で選べるもの。表示名は chatcuehud.simple.match.<値> / color.<値> / simple.sound.<キー>。
    private static final List<String> SIMPLE_MATCH = List.of("contains", "exact", "startsWith", "endsWith");
    private static final List<String> SIMPLE_COLORS = List.of("white", "yellow", "gold", "red", "light_purple", "aqua", "green", "gray");
    private record SoundChoice(String key, String id) {}
    private static final List<SoundChoice> SIMPLE_SOUNDS = List.of(
            new SoundChoice("none", ""),
            new SoundChoice("pling", "minecraft:block.note_block.pling"),
            new SoundChoice("orb", "minecraft:entity.experience_orb.pickup"),
            new SoundChoice("levelup", "minecraft:entity.player.levelup"),
            new SoundChoice("bell", "minecraft:block.bell.use"),
            new SoundChoice("anvil", "minecraft:block.anvil.land"));

    private static final int ROW = 20;
    private final String profileName;
    private final Rule original;
    private final boolean isNew;
    private final Rule w;          // working copy
    private final Overlay ov;      // always non-null while editing
    private boolean showEnabled;
    private String soundId;
    private String endSoundId;
    private String testText = "";
    private int tab = 0;
    private boolean simple = ConfigManager.get().simpleEditor;
    private int rowY;
    private int labelX, fieldX, fieldW;

    public RuleEditScreen(Screen parent, String profileName, Rule rule, boolean isNew) {
        super(Component.translatable("chatcuehud.edit.title", profileName), parent);
        this.profileName = profileName;
        this.original = rule;
        this.isNew = isNew;
        this.w = ConfigManager.copy(rule);
        this.showEnabled = w.show != null;
        this.ov = w.show != null ? w.show : new Overlay();
        if (ov.id == null) ov.id = w.name;
        this.w.show = ov;
        this.soundId = w.sound != null ? w.sound.id : "";
        this.endSoundId = ov.endSound != null ? ov.endSound.id : "";
        // 正規表現を知らなくても作れるように、簡単設定で作る新しいルールは「含む」から始める。
        if (isNew && simple && (w.pattern == null || w.pattern.isEmpty())) w.match = "contains";
    }

    @Override
    protected void init() {
        super.init();
        int panelW = Math.min(400, width - 16);
        int x0 = (width - panelW) / 2;
        labelX = x0;
        fieldX = x0 + Math.min(130, panelW / 3);
        fieldW = panelW - (fieldX - x0);

        if (simple) {
            rowY = 30;
            simplePage();
        } else {
            tabRow(x0, panelW);
            rowY = 50;
            switch (tab) {
                case 0 -> conditionTab();
                case 1 -> advancedTab();
                case 2 -> displayTab();
                case 3 -> timeTab();
                case 4 -> lookTab();
                default -> actionTab();
            }
        }

        int by = height - 26;
        int bw = (panelW - 6) / 4;
        button(tr(simple ? "edit.mode.detailed" : "edit.mode.simple"), tr("edit.mode.tip"), x0, by, bw, b -> setSimple(!simple));
        button(tr("edit.try"), tr("edit.try.tip"), x0 + bw + 2, by, bw, b -> {
            Rule r = buildResult();
            if (r != null) TriggerEngine.fire(r, testText);
        });
        button("§a" + tr("edit.save"), x0 + (bw + 2) * 2, by, bw, b -> save());
        button(tr("edit.cancel"), x0 + (bw + 2) * 3, by, bw, b -> onClose());
    }

    private void tabRow(int x0, int panelW) {
        int tw = (panelW - 2 * (TABS.size() - 1)) / TABS.size();
        for (int i = 0; i < TABS.size(); i++) {
            final int t = i;
            Button b = button((i == tab ? "§e" : "") + tr("edit.tab." + TABS.get(i)), x0 + i * (tw + 2), 26, tw, btn -> {
                tab = t;
                rebuildWidgets();
            });
            b.active = i != tab;
        }
    }

    /** 簡単／詳細の切り替え。選んだ方を config.json に覚える。編集中の値はそのまま。 */
    private void setSimple(boolean value) {
        simple = value;
        ConfigManager.get().simpleEditor = value;
        ConfigManager.saveConfig();
        rebuildWidgets();
    }

    // ------------------------------------------------------------------ simple page

    /** 1 画面に、よく使う項目だけ。言葉で選べるものは選択式にする。 */
    private void simplePage() {
        int half = (fieldW - 2) / 2;
        text("name", w.name, v -> w.name = v);
        label(tr("simple.pattern"), labelX, rowY + 5);
        editBox(fieldX, rowY, fieldW, w.pattern, tr("simple.pattern.hint"), v -> w.pattern = v);
        rowY += ROW;

        label(tr("simple.how"), labelX, rowY + 6);
        List<String> matches = "regex".equals(w.match) || w.match == null
                ? java.util.stream.Stream.concat(java.util.stream.Stream.of("regex"), SIMPLE_MATCH.stream()).toList()
                : SIMPLE_MATCH;
        String match = w.match == null ? "regex" : w.match;
        choice(fieldX, half, matches, matches.contains(match) ? match : matches.getFirst(), "simple.match.", v -> w.match = v);
        choice(fieldX + half + 2, fieldW - half - 2, SOURCE, SOURCE.contains(w.source) ? w.source : "all", "simple.source.", v -> w.source = v);
        rowY += ROW;

        label(tr("simple.text"), labelX, rowY + 5);
        editBox(fieldX, rowY, fieldW, ov.text, tr("simple.text.hint"), v -> {
            ov.text = v;
            showEnabled = !v.isBlank() || ov.image != null;
        });
        rowY += ROW;

        label(tr("simple.look"), labelX, rowY + 6);
        // "#FFFFFF" のような書き方でも、同じ色の名前があればその名前として選ばせる。
        int argb = com.c0.chatcuehud.Colors.parse(ov.color, 0xFFFFFFFF);
        String color = SIMPLE_COLORS.stream().filter(n -> com.c0.chatcuehud.Colors.parse(n, 0) == argb).findFirst()
                .orElse(ov.color == null ? "white" : ov.color);
        choice(fieldX, half, withCurrent(SIMPLE_COLORS, color), color, "color.", v -> ov.color = v);
        final EditBox[] secs = new EditBox[1];
        secs[0] = editBox(fieldX + half + 2, rowY, fieldW - half - 2, Seconds.format(ov.durationMs), tr("simple.seconds.hint"), v ->
                secs[0].setTextColor(Seconds.parse(v).map(ms -> {
                    ov.durationMs = ms;
                    return 0xFFE0E0E0;
                }).orElse(RED)));
        secs[0].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(tr("simple.seconds.tip"))));
        rowY += ROW;

        positionRow();

        label(tr("simple.sound"), labelX, rowY + 6);
        List<String> soundIds = withCurrent(SIMPLE_SOUNDS.stream().map(SoundChoice::id).toList(), soundId.trim());
        addRenderableWidget(CycleButton.builder(this::soundLabel, soundId.trim())
                .withValues(soundIds)
                .displayOnlyValue()
                .create(fieldX, rowY, fieldW, 20, Component.literal(tr("simple.sound")), (b, v) -> soundId = v));
        rowY += ROW;

        label(tr("edit.test_input"), labelX, rowY + 5);
        editBox(fieldX, rowY, fieldW, testText, tr("edit.test_input.hint"), v -> testText = v);
        rowY += ROW;
    }

    /** 選択肢に無い値（詳細設定や手書きで入れたもの）も消さずに選べるよう、先頭に足す。 */
    private static List<String> withCurrent(List<String> values, String current) {
        return values.contains(current) ? values
                : java.util.stream.Stream.concat(java.util.stream.Stream.of(current), values.stream()).toList();
    }

    private Component soundLabel(String id) {
        return SIMPLE_SOUNDS.stream().filter(c -> c.id.equals(id)).findFirst()
                .map(c -> (Component) Component.translatable("chatcuehud.simple.sound." + c.key))
                .orElseGet(() -> Component.translatable("chatcuehud.simple.custom", id));
    }

    /** 半分幅の選択ボタン。lang に無い値は「その他: 値」と出す。 */
    private void choice(int x, int width, List<String> values, String current, String keyPrefix, Consumer<String> set) {
        // 簡単設定は幅が狭いので、短い名前（simple.<種類>.<値>）があればそれを、無ければ詳細と同じ名前を使う。
        var lang = net.minecraft.locale.Language.getInstance();
        String fallback = keyPrefix.startsWith("simple.") ? keyPrefix.substring("simple.".length()) : keyPrefix;
        addRenderableWidget(CycleButton.builder((String v) -> lang.has("chatcuehud." + keyPrefix + v)
                                ? Component.translatable("chatcuehud." + keyPrefix + v)
                                : lang.has("chatcuehud." + fallback + v)
                                ? Component.translatable("chatcuehud." + fallback + v)
                                : Component.translatable("chatcuehud.simple.custom", v), current)
                .withValues(values)
                .displayOnlyValue()
                .create(x, rowY, width, 20, Component.literal(keyPrefix), (b, v) -> set.accept(v)));
    }

    // ------------------------------------------------------------------ tabs

    private void conditionTab() {
        text("name", w.name, v -> w.name = v);
        text("pattern", w.pattern, v -> w.pattern = v);
        cycle("match", MATCH, "match.", () -> w.match, v -> w.match = v);
        cycle("source", SOURCE, "source.", () -> w.source, v -> w.source = v);
        toggle("ignore_case", () -> w.ignoreCase, v -> w.ignoreCase = v);
        field("cooldown", "cooldownMs");
        label(tr("edit.test_input"), labelX, rowY + 5);
        editBox(fieldX, rowY, fieldW, testText, tr("edit.test_input.hint"), v -> testText = v);
        rowY += ROW;
    }

    private void advancedTab() {
        field("count", "count");
        field("count_window", "countWindowMs");
        field("require_visible", "requireVisible");
        field("require_hidden", "requireHidden");
        field("chat_replace", "chatReplace");
        field("chat_color", "chatColor");
        label(tr("edit.cancel_message"), labelX, rowY + 6);
        smallToggle(fieldX, () -> w.cancelMessage, v -> w.cancelMessage = v);
        String stop = tr("edit.stop_processing");
        label(stop, fieldX + 56, rowY + 6);
        smallToggle(fieldX + 56 + font.width(stop) + 6, () -> w.stopProcessing, v -> w.stopProcessing = v);
        rowY += ROW;
    }

    private void displayTab() {
        toggle("show", () -> showEnabled, v -> showEnabled = v);
        field("show_id", "show.id");
        field("text", "show.text");
        field("color", "show.color");
        field("scale", "show.scale");
        positionRow();
    }

    private void positionRow() {
        label(tr("edit.position"), labelX, rowY + 6);
        int half = (fieldW - 2) / 2;
        String anchor = ov.anchor == null || !Commands.ANCHORS.contains(ov.anchor) ? "center" : ov.anchor;
        addRenderableWidget(CycleButton.builder((String v) -> Component.translatable("chatcuehud.anchor." + v), anchor)
                .withValues(Commands.ANCHORS)
                .create(fieldX, rowY, half, 20, Component.translatable("chatcuehud.edit.anchor"), (b, v) -> {
                    ov.anchor = v;
                    ov.offsetX = 0;
                    ov.offsetY = 0;
                }));
        button(tr("edit.drag"), fieldX + half + 2, rowY, fieldW - half - 2,
                b -> minecraft.gui.setScreen(new PositionScreen(this, w, null)));
        rowY += ROW;
    }

    private void timeTab() {
        field("duration", "show.durationMs");
        field("duration_from_group", "show.durationFromGroup");
        toggle("progress_bar", () -> ov.progressBar, v -> ov.progressBar = v);
        field("progress_color", "show.progressColor");
        field("fade_in", "show.fadeInMs");
        field("fade_out", "show.fadeOutMs");
        field("blink", "show.blinkMs");
    }

    private void lookTab() {
        field("background", "show.background");
        field("screen_tint", "show.screenTint");
        field("shadow", "show.shadow");
        field("image", "show.image");
        field("image_width", "show.imageWidth");
        field("image_height", "show.imageHeight");
    }

    private void actionTab() {
        toggle("toggle", () -> w.toggle, v -> w.toggle = v);
        field("hide", "hide");
        text("sound", soundId, v -> soundId = v);
        text("volume_pitch", w.sound == null ? "1.0 1.0" : w.sound.volume + " " + w.sound.pitch, v -> {
            String[] p = v.trim().split("\\s+");
            try {
                if (w.sound == null) w.sound = new Sound();
                w.sound.volume = Float.parseFloat(p[0]);
                if (p.length > 1) w.sound.pitch = Float.parseFloat(p[1]);
            } catch (NumberFormatException ignored) {}
        });
        text("end_sound", endSoundId, v -> endSoundId = v);
        button(tr("edit.copy_code"), tr("edit.copy_code.tip"), fieldX, rowY, fieldW, b -> {
            Rule r = buildResult();
            if (r != null) {
                minecraft.keyboardHandler.setClipboard(ConfigManager.toShareCode(r));
                status(tr("edit.copied"), true);
            }
        });
        rowY += ROW;
    }

    // ------------------------------------------------------------------ widgets

    /**
     * A text box bound to a Fields path; turns red while the value can't be parsed.
     * 見出しは chatcuehud.edit.&lt;id&gt;、入力例は chatcuehud.edit.&lt;id&gt;.hint。
     */
    private void field(String id, String path) {
        String value = Fields.get(w, path).filter(v -> !v.equals("null")).orElse("");
        final EditBox[] box = new EditBox[1];
        box[0] = text(id, value, v -> {
            // 空欄は「なし」、それが使えない数値の項目は 0 として扱う。
            boolean ok = v.isBlank()
                    ? Fields.set(w, path, "none").isEmpty() || Fields.set(w, path, "0").isEmpty()
                    : Fields.set(w, path, v.trim()).isEmpty();
            box[0].setTextColor(ok ? 0xFFE0E0E0 : RED);
        });
    }

    private EditBox text(String id, String value, Consumer<String> onChange) {
        label(tr("edit." + id), labelX, rowY + 5);
        EditBox box = editBox(fieldX, rowY, fieldW, value, tr("edit." + id + ".hint"), onChange);
        rowY += ROW;
        return box;
    }

    private void toggle(String id, Supplier<Boolean> get, Consumer<Boolean> set) {
        label(tr("edit." + id), labelX, rowY + 6);
        smallToggle(fieldX, get, set);
        rowY += ROW;
    }

    private void smallToggle(int x, Supplier<Boolean> get, Consumer<Boolean> set) {
        button(get.get() ? "§aON" : "§7OFF", x, rowY, 50, b -> {
            set.accept(!get.get());
            b.setMessage(Component.literal(get.get() ? "§aON" : "§7OFF"));
        });
    }

    private void cycle(String id, List<String> values, String keyPrefix, Supplier<String> get, Consumer<String> set) {
        String label = tr("edit." + id);
        label(label, labelX, rowY + 6);
        String current = values.contains(get.get()) ? get.get() : values.getFirst();
        addRenderableWidget(CycleButton.builder((String v) -> Component.translatable("chatcuehud." + keyPrefix + v), current)
                .withValues(values)
                .displayOnlyValue()
                .create(fieldX, rowY, fieldW, 20, Component.literal(label), (b, v) -> set.accept(v)));
        rowY += ROW;
    }

    // ------------------------------------------------------------------ save

    /** Returns the edited rule, or null (with a status message) if it's invalid. */
    private Rule buildResult() {
        Rule r = ConfigManager.copy(w);
        if (r.name == null || r.name.isBlank()) {
            status(tr("edit.name_required"), false);
            return null;
        }
        try {
            if ("regex".equals(r.match) || r.match == null) java.util.regex.Pattern.compile(r.pattern == null ? "" : r.pattern);
        } catch (java.util.regex.PatternSyntaxException e) {
            status(tr("edit.regex_error", e.getDescription()), false);
            return null;
        }
        if (r.show != null && (r.show.id == null || r.show.id.isBlank())) r.show.id = r.name;
        r.sound = soundId.isBlank() ? null : (r.sound != null ? r.sound : new Sound());
        if (r.sound != null) r.sound.id = soundId.trim();
        if (r.show != null) {
            if (endSoundId.isBlank()) r.show.endSound = null;
            else {
                r.show.endSound = new Sound();
                r.show.endSound.id = endSoundId.trim();
            }
        }
        if (!showEnabled) r.show = null;
        return r;
    }

    private void save() {
        Rule r = buildResult();
        if (r == null) return;
        Rule clash = ConfigManager.findRule(profileName, r.name);
        if (clash != null && clash != original) {
            status(tr("edit.name_taken"), false);
            return;
        }
        var profile = ConfigManager.profile(profileName);
        if (profile == null) {
            status(tr("edit.profile_missing"), false);
            return;
        }
        List<Rule> rules = profile.rules;
        int i = rules.indexOf(original);
        if (i >= 0) rules.set(i, r);
        else rules.add(r);
        Commands.changed(profileName);
        onClose();
    }

    @Override
    protected void frame(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.frame(g, mouseX, mouseY);
        if ((simple || tab == 0) && !testText.isEmpty()) {
            String[] groups = TriggerEngine.test(buildPreviewRule(), testText);
            String result;
            int color;
            if (groups == null) {
                result = "✘ " + tr("edit.no_match");
                color = RED;
            } else {
                StringBuilder sb = new StringBuilder("✔ " + tr("edit.match_ok"));
                for (int i = 1; i < groups.length; i++) sb.append("  $").append(i).append("=").append(groups[i]);
                result = sb.toString();
                color = GREEN;
            }
            g.text(font, result, fieldX, rowY + 4, color);
        }
        if (!simple && tab == 2 && !showEnabled) g.text(font, tr("edit.show_off_note"), labelX, rowY + 4, YELLOW);
        if (simple && UsesDetailed.apply(w)) g.text(font, tr("simple.uses_detailed"), labelX, height - 38, YELLOW);
    }

    private Rule buildPreviewRule() {
        Rule r = new Rule();
        r.pattern = w.pattern == null ? "" : w.pattern;
        r.match = w.match;
        r.ignoreCase = w.ignoreCase;
        return r;
    }

    /** For the automated client test. */
    public void selectTabForTest(int t) {
        simple = false;
        tab = t;
        rebuildWidgets();
    }

    /** For the automated client test. Doesn't touch config.json. */
    public void selectSimpleForTest() {
        simple = true;
        rebuildWidgets();
    }
}
