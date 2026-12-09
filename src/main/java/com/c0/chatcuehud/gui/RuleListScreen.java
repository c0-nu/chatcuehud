package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.Commands;
import com.c0.chatcuehud.DeletedRules;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Overlay;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.undo.Deleted;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** The rules of one profile, plus the profile's on/off and server settings. */
public class RuleListScreen extends BaseScreen {
    private static final int ROW_H = 22;
    private final String profileName;
    private int scroll = 0;
    private Rule pendingDelete;

    public RuleListScreen(Screen parent, String profileName) {
        super(Component.translatable("chatcuehud.rules.title", profileName), parent);
        this.profileName = profileName;
    }

    private Profile profile() {
        return ConfigManager.profile(profileName);
    }

    @Override
    protected void init() {
        super.init();
        Profile p = profile();
        if (p == null) {
            onClose();
            return;
        }
        int w = Math.min(400, width - 16);
        int x0 = (width - w) / 2;

        // ---- profile settings
        int y = 30;
        button(p.enabled ? "§aON" : "§7OFF", tr("rules.profile_toggle.tip"), x0, y, 34, b -> {
            p.enabled = !p.enabled;
            Commands.changed(profileName);
            rebuildWidgets();
        });
        String servers = tr("rules.servers");
        label(servers, x0 + 40, y + 6);
        int sx = x0 + 40 + font.width(servers) + 6;
        editBox(sx, y + 1, w - (sx - x0), String.join(", ", p.servers), tr("rules.servers.hint"), v -> {
            p.servers = new ArrayList<>(Arrays.stream(v.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
            Commands.changed(profileName);
        });

        // ---- rule rows
        List<Rule> rules = p.rules;
        int top = 58;
        int bottom = height - 32;
        int visible = Math.max(1, (bottom - top) / ROW_H);
        scroll = Math.max(0, Math.min(scroll, rules.size() - visible));
        for (int i = scroll; i < Math.min(rules.size(), scroll + visible); i++) {
            Rule r = rules.get(i);
            int ry = top + (i - scroll) * ROW_H;
            int x = x0;
            button(r.enabled ? "✔" : "✘", tr(r.enabled ? "rules.enabled.tip" : "rules.disabled.tip"), x, ry, 20, b -> {
                r.enabled = !r.enabled;
                Commands.changed(profileName);
                rebuildWidgets();
            });
            x += 22;
            final int index = i;
            button("↑", tr("rules.up.tip"), x, ry, 16, b -> {
                if (index > 0) {
                    rules.add(index - 1, rules.remove(index));
                    Commands.changed(profileName);
                    rebuildWidgets();
                }
            }).active = i > 0;
            x += 18;
            int mainW = w - (x - x0) - (36 + 34 + 34 + 6);
            String label = r.name + "  §7" + (r.pattern == null ? "" : r.pattern);
            button(ellipsize(label, mainW - 8), tr("rules.edit.tip"), x, ry, mainW,
                    b -> minecraft.gui.setScreen(new RuleEditScreen(this, profileName, r, false)));
            x += mainW + 2;
            button(tr("rules.pos"), tr("rules.pos.tip"), x, ry, 36, b -> {
                if (r.show == null) {
                    r.show = new Overlay();
                    r.show.text = r.name;
                }
                minecraft.gui.setScreen(new PositionScreen(this, r, () -> Commands.changed(profileName)));
            });
            x += 38;
            button(tr("rules.duplicate"), x, ry, 34, b -> {
                Rule copy = ConfigManager.copy(r);
                copy.name = ConfigManager.uniqueRuleName(profileName, r.name);
                rules.add(index + 1, copy);
                Commands.changed(profileName);
                rebuildWidgets();
            });
            x += 36;
            boolean confirming = pendingDelete == r;
            button(confirming ? "§c" + tr("rules.sure") : tr("rules.delete"), tr(confirming ? "rules.delete.confirm_tip" : "rules.delete"), x, ry, 34, b -> {
                if (pendingDelete == r) {
                    pendingDelete = null;
                    if (DeletedRules.remove(profileName, r)) status(tr("rules.deleted", r.name), true);
                } else {
                    pendingDelete = r;
                }
                rebuildWidgets();
            });
        }
        if (rules.isEmpty()) label(tr("rules.empty"), x0, top + 6);
        if (rules.size() > visible) label(tr("rules.range", scroll + 1, Math.min(rules.size(), scroll + visible), rules.size()), x0, top - 10);

        // ---- bottom bar
        int by = height - 26;
        int fw = (w - 6) / 4;
        button(tr("rules.add"), x0, by, fw, b -> {
            Rule r = new Rule();
            r.name = ConfigManager.uniqueRuleName(profileName, "rule");
            r.show = new Overlay();
            r.show.text = tr("rules.default_text");
            minecraft.gui.setScreen(new RuleEditScreen(this, profileName, r, true));
        });
        Optional<Deleted> undo = DeletedRules.latest(Optional.of(profileName));
        button(tr("rules.undo"), undo.map(d -> tr("rules.undo.tip", d.rule().name)).orElse(tr("rules.undo.none")),
                x0 + fw + 2, by, fw, b -> undo.ifPresent(d -> {
                    Optional<String> name = DeletedRules.restore(d);
                    status(name.map(n -> tr("rules.restored", n)).orElse(tr("edit.profile_missing")), name.isPresent());
                    rebuildWidgets();
                })).active = undo.isPresent();
        button(tr("rules.export"), tr("rules.export.tip"), x0 + (fw + 2) * 2, by, fw, b -> {
            try {
                var file = ConfigManager.exportToFile(profileName);
                minecraft.keyboardHandler.setClipboard(ConfigManager.shareCode(profileName));
                status(tr("profiles.exported", "exports/" + file.getFileName()), true);
            } catch (Exception e) {
                status(tr("profiles.export_failed", ProfilesScreen.msg(e)), false);
            }
        });
        button(tr("rules.back"), x0 + (fw + 2) * 3, by, fw, b -> onClose());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) {
            scroll += sy > 0 ? -1 : 1;
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void onClose() {
        if (profile() != null) Commands.changed(profileName);
        super.onClose();
    }
}
