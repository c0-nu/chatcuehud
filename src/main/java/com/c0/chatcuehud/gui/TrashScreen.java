package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.ChatCueClient;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.trash.Entry;
import com.c0.chatcuehud.trash.Expired;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/** Deleted profiles (config/chatcuehud/trash/): restore or delete for good. */
public class TrashScreen extends BaseScreen {
    private static final int ROW_H = 22;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private Entry pendingPurge;
    private int scroll;

    public TrashScreen(Screen parent) {
        super(Component.translatable("chatcuehud.trash.title"), parent);
    }

    @Override
    protected void init() {
        super.init();
        int w = Math.min(400, width - 16);
        int x0 = (width - w) / 2;
        label(tr("trash.note", Expired.KEEP.toDays()), x0, 32, 0xFF808080);

        List<Entry> entries = ConfigManager.trashEntries();
        int top = 46;
        int bottom = height - 32;
        int visible = Math.max(1, (bottom - top) / ROW_H);
        scroll = Math.max(0, Math.min(scroll, entries.size() - visible));
        if (entries.isEmpty()) label(tr("trash.empty"), x0, top + 6);
        int small = 60;
        int mainW = w - (small + 2) * 2;
        for (int i = scroll; i < Math.min(entries.size(), scroll + visible); i++) {
            Entry e = entries.get(i);
            int ry = top + (i - scroll) * ROW_H;
            String when = WHEN.format(e.deletedAt().atZone(ZoneId.systemDefault()));
            label(ellipsize(e.profile() + "  §8" + tr("trash.deleted_at", when), mainW - 4), x0 + 2, ry + 6, WHITE);
            button(tr("trash.restore"), x0 + mainW + 2, ry, small, b -> {
                Optional<String> name = ConfigManager.restoreProfile(e);
                name.ifPresent(n -> ChatCueClient.afterProfileChange());
                status(name.map(n -> tr("trash.restored", n)).orElse(tr("trash.restore_failed", e.profile())), name.isPresent());
                rebuildWidgets();
            });
            boolean confirming = e.equals(pendingPurge);
            button(confirming ? "§c" + tr("profiles.sure") : tr("trash.purge"),
                    tr(confirming ? "trash.purge.confirm_tip" : "trash.purge.tip"), x0 + mainW + small + 4, ry, small, b -> {
                        if (e.equals(pendingPurge)) {
                            boolean ok = ConfigManager.purgeTrash(e);
                            status(ok ? tr("trash.purged", e.profile()) : tr("profiles.delete_failed"), ok);
                            pendingPurge = null;
                        } else pendingPurge = e;
                        rebuildWidgets();
                    });
        }
        if (entries.size() > visible) {
            String range = (scroll + 1) + "-" + Math.min(entries.size(), scroll + visible) + " / " + entries.size();
            label(range, x0 + w - font.width(range), 32);
        }

        button(tr("rules.back"), x0 + w / 3, height - 26, w / 3, b -> onClose());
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
}
