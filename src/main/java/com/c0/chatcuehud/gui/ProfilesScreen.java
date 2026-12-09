package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.ChatCueClient;
import com.c0.chatcuehud.Commands;
import com.c0.chatcuehud.OverlayManager;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.share.Incoming;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Main settings screen: every profile with its own on/off switch, export and import. */
public class ProfilesScreen extends BaseScreen {
    private static final int ROW_H = 22;
    private String newName = "";
    private String pendingDelete;
    private int scroll;

    public ProfilesScreen(Screen parent) {
        super(Component.translatable("chatcuehud.profiles.title"), parent);
    }

    @Override
    protected void init() {
        super.init();
        int w = Math.min(400, width - 16);
        int x0 = (width - w) / 2;

        // ---- new / import
        int y = 30;
        int bw = 74;
        int boxW = w - (bw + 2) * 2;
        editBox(x0, y, boxW, newName, tr("profiles.new_name"), v -> newName = v.trim());
        button(tr("profiles.create"), x0 + boxW + 2, y, bw, b -> {
            boolean ok = ConfigManager.createProfile(newName, null);
            status(ok ? tr("profiles.created", newName) : tr("profiles.create_failed"), ok);
            if (ok) {
                String n = newName;
                newName = "";
                minecraft.gui.setScreen(new RuleListScreen(this, n));
            }
        });
        button(tr("profiles.paste"), tr("profiles.paste.tip"),
                x0 + boxW + bw + 4, y, bw, b -> {
                    String preferred = newName;
                    newName = "";
                    minecraft.gui.setScreen(new ImportScreen(this, List.of(
                            Incoming.fromClipboard(minecraft.keyboardHandler.getClipboard(), Optional.of(preferred)))));
                });
        label(tr("profiles.drop_hint"), x0, y + 24, 0xFF808080);

        // ---- list
        List<String> names = ConfigManager.names();
        int top = 68;
        int bottom = height - 32;
        int visible = Math.max(1, (bottom - top) / ROW_H);
        scroll = Math.max(0, Math.min(scroll, names.size() - visible));
        if (names.isEmpty()) {
            label(tr("profiles.empty"), x0, top + 6);
        }
        for (int i = scroll; i < Math.min(names.size(), scroll + visible); i++) {
            String name = names.get(i);
            Profile p = ConfigManager.profile(name);
            int ry = top + (i - scroll) * ROW_H;
            int x = x0;
            button(p.enabled ? "§aON" : "§7OFF", tr(p.enabled ? "profiles.click_off" : "profiles.click_on"), x, ry, 34, b -> {
                p.enabled = !p.enabled;
                Commands.changed(name);
                if (!p.enabled) OverlayManager.clear();
                rebuildWidgets();
            });
            x += 36;
            int small = 40;
            int mainW = w - 36 - (small + 2) * 3;
            String where = p.servers.isEmpty() ? tr("profiles.anywhere") : String.join(", ", p.servers);
            String state = p.enabled && !ConfigManager.serverAllowed(p) ? " §6" + tr("profiles.stopped_here") : "";
            String label = (ConfigManager.isActive(p) ? "§f" : "§7") + name + "  §8" + tr("profiles.row", p.rules.size(), where) + state;
            button(ellipsize(label, mainW - 8), tr("profiles.row.tip"), x, ry, mainW,
                    b -> minecraft.gui.setScreen(new RuleListScreen(this, name)));
            x += mainW + 2;
            button(tr("profiles.export"), tr("profiles.export.tip"), x, ry, small, b -> {
                try {
                    var file = ConfigManager.exportToFile(name);
                    minecraft.keyboardHandler.setClipboard(ConfigManager.shareCode(name));
                    status(tr("profiles.exported", "exports/" + file.getFileName()), true);
                } catch (Exception e) {
                    status(tr("profiles.export_failed", msg(e)), false);
                }
            });
            x += small + 2;
            button(tr("profiles.duplicate"), x, ry, small, b -> {
                String to = ConfigManager.uniqueProfileName(name + "-copy");
                Profile dup = ConfigManager.copy(p);
                dup.origin = null; // 複製はオンラインの一覧とは別物として扱う
                boolean ok = ConfigManager.createProfile(to, dup);
                status(ok ? tr("profiles.created", to) : tr("profiles.duplicate_failed"), ok);
                rebuildWidgets();
            });
            x += small + 2;
            boolean confirming = name.equals(pendingDelete);
            button(confirming ? "§c" + tr("profiles.sure") : tr("profiles.delete"), tr(confirming ? "profiles.delete.confirm_tip" : "profiles.delete"), x, ry, small, b -> {
                if (name.equals(pendingDelete)) {
                    boolean ok = ConfigManager.deleteProfile(name);
                    status(ok ? tr("profiles.trashed", name) : tr("profiles.delete_failed"), ok);
                    pendingDelete = null;
                } else pendingDelete = name;
                rebuildWidgets();
            });
        }
        if (names.size() > visible) {
            // ドロップの案内と同じ行の右端に出す（左に置くと重なる）。
            String range = (scroll + 1) + "-" + Math.min(names.size(), scroll + visible) + " / " + names.size();
            label(range, x0 + w - font.width(range), top - 14);
        }

        // ---- bottom
        int by = height - 26;
        int fw = (w - 8) / 5;
        button(tr(ConfigManager.get().enabled ? "profiles.mod_on" : "profiles.mod_off"), x0, by, fw, b -> {
            ConfigManager.get().enabled = !ConfigManager.get().enabled;
            if (!ConfigManager.get().enabled) OverlayManager.clear();
            ConfigManager.saveConfig();
            rebuildWidgets();
        });
        button(tr("profiles.folder"), tr("profiles.folder.tip"), x0 + fw + 2, by, fw,
                b -> Util.getPlatform().openPath(ConfigManager.dir()));
        button(tr("profiles.trash"), tr("profiles.trash.tip"), x0 + (fw + 2) * 2, by, fw,
                b -> minecraft.gui.setScreen(new TrashScreen(this)));
        button(tr("profiles.online"), tr("profiles.online.tip"), x0 + (fw + 2) * 3, by, fw,
                b -> minecraft.gui.setScreen(new CatalogScreen(this)));
        button(tr("profiles.done"), x0 + (fw + 2) * 4, by, fw, b -> onClose());
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        minecraft.gui.setScreen(new ImportScreen(this, files.stream().map(ReadDropped::apply).toList()));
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

    static String msg(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
