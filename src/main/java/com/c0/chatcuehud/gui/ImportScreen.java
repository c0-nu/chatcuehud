package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.ChatCueClient;
import com.c0.chatcuehud.catalog.Fingerprint;
import com.c0.chatcuehud.config.Origin;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.share.Decoded;
import com.c0.chatcuehud.share.Incoming;
import com.c0.chatcuehud.share.Review;
import com.c0.chatcuehud.share.Reviewed;
import com.c0.chatcuehud.share.SuggestName;
import com.c0.chatcuehud.share.Warning;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 読み込む前の確認画面。複数件（複数ファイルのドロップ）は 1 件ずつ順に確認する。
 * 中身の判定は {@link Review}（純粋）に任せ、この画面は値を見せて「読み込む / キャンセル」を受けるだけ。
 */
public class ImportScreen extends BaseScreen {
    private final List<Incoming> queue;
    private final List<String> imported = new ArrayList<>();
    private int index;
    // 表示中の 1 件の入力値。次の件へ進むときに作り直す。
    private Reviewed reviewed;
    private String name = "";
    private boolean enableAfter;
    /** 更新のとき、上書きの候補（手元のプロファイル名）。名前欄がこれと同じなら上書きになる。 */
    private String replaces;
    /** 上書きの候補を手元で編集しているか。 */
    private boolean replacesEdited;
    private Button confirmButton;
    private int invalidX;
    private int invalidY = -1;

    public ImportScreen(Screen parent, List<Incoming> queue) {
        super(Component.translatable("chatcuehud.import.title"), parent);
        this.queue = List.copyOf(queue);
        prepare();
    }

    private Incoming current() {
        return queue.get(index);
    }

    /** 今の件の初期値（名前の候補・注意・ON/OFF の既定）を用意する。 */
    private void prepare() {
        if (index >= queue.size()) return;
        Incoming in = current();
        if (in.decoded() instanceof Decoded.Ok(Profile p)) {
            reviewed = Review.apply(p, ConfigManager.imageNames());
            name = ConfigManager.uniqueProfileName(SuggestName.apply(in.preferredName(), in.fileName(), p));
            enableAfter = reviewed.enableByDefault();
            replaces = in.replaces().filter(n -> ConfigManager.profile(n) != null).orElse(null);
            replacesEdited = false;
            if (replaces != null) {
                Profile old = ConfigManager.profile(replaces);
                name = replaces;
                enableAfter = old.enabled; // 更新では今の ON/OFF をそのまま残す
                replacesEdited = old.origin == null || !Fingerprint.apply(old).equals(old.origin.base);
            }
        } else {
            reviewed = null;
            name = "";
        }
    }

    @Override
    protected void init() {
        super.init();
        confirmButton = null;
        invalidY = -1;
        if (index >= queue.size()) return;
        int w = Math.min(420, width - 16);
        int x0 = (width - w) / 2;
        Incoming in = current();
        String progress = queue.size() > 1
                ? Component.translatable("chatcuehud.import.progress", index + 1, queue.size()).getString() : "";
        String source = in.source().isEmpty()
                ? Component.translatable("chatcuehud.import.source.clipboard").getString()
                : Component.translatable("chatcuehud.import.source.file", in.source()).getString();
        label(ellipsize(source + "  " + progress, w), x0, 30, GRAY);

        int by = height - 26;
        int bw = (w - 4) / 3;
        boolean more = index + 1 < queue.size();
        if (!(in.decoded() instanceof Decoded.Ok(Profile profile))) {
            label(ellipsize(DescribeImport.failure((Decoded.Failed) in.decoded()).getString(), w), x0, 50, RED);
            button(Component.translatable(more ? "chatcuehud.import.next" : "chatcuehud.import.close").getString(),
                    x0, by, bw, b -> next());
            if (more) cancelAllButton(x0 + (bw + 2) * 2, by, bw);
            return;
        }

        // ---- 名前
        int y = 44;
        String nameLabel = Component.translatable("chatcuehud.import.name").getString();
        int lw = font.width(nameLabel) + 6;
        label(nameLabel, x0, y + 5, WHITE);
        editBox(x0 + lw, y, w - lw, name, null, v -> {
            name = v.trim();
            if (confirmButton != null) {
                confirmButton.active = nameUsable(name);
                confirmButton.setMessage(Component.translatable(confirmKey()));
            }
        });
        invalidX = x0;
        invalidY = y + 21;
        y += 34;

        // ---- 中身
        label(ellipsize(Component.translatable("chatcuehud.import.rules",
                reviewed.ruleNames().size(), String.join(", ", reviewed.ruleNames())).getString(), w), x0, y, WHITE);
        y += 12;
        String where = reviewed.servers().isEmpty()
                ? Component.translatable("chatcuehud.import.servers.any").getString() : String.join(", ", reviewed.servers());
        label(ellipsize(Component.translatable("chatcuehud.import.servers", where).getString(), w), x0, y, WHITE);
        y += 12;
        if (!reviewed.description().isBlank()) {
            label(ellipsize(Component.translatable("chatcuehud.import.description", reviewed.description()).getString(), w), x0, y, GRAY);
            y += 12;
        }
        if (replaces != null) {
            for (String line : wrap(Component.translatable("chatcuehud.import.replace_note", replaces).getString(), w)) {
                label(line, x0, y, GRAY);
                y += 11;
            }
            if (replacesEdited) {
                for (String line : wrap(Component.translatable("chatcuehud.import.replace_edited", replaces).getString(), w)) {
                    label(line, x0, y, YELLOW);
                    y += 11;
                }
            }
            y += 1;
        }

        // ---- 注意
        y += 6;
        List<Warning> warnings = reviewed.warnings();
        if (warnings.isEmpty()) {
            label(Component.translatable("chatcuehud.import.no_warnings").getString(), x0, y, GREEN);
        } else {
            label(Component.translatable("chatcuehud.import.warnings", warnings.size()).getString(), x0, y, YELLOW);
            y += 12;
            int room = Math.max(1, (by - 30 - y) / 11);
            int shown = warnings.size() <= room ? warnings.size() : room - 1;
            for (int i = 0; i < shown; i++, y += 11) {
                Warning wn = warnings.get(i);
                label(ellipsize("• " + DescribeImport.warning(wn).getString(), w), x0, y, Warning.risky(wn) ? YELLOW : GRAY);
            }
            if (shown < warnings.size()) {
                label(Component.translatable("chatcuehud.import.more", warnings.size() - shown).getString(), x0, y, GRAY);
            }
        }

        // ---- 下のボタン
        button(Component.translatable(enableAfter ? "chatcuehud.import.enable_after.on" : "chatcuehud.import.enable_after.off").getString(),
                Component.translatable("chatcuehud.import.enable_after.tip").getString(), x0, by - 24, w, b -> {
                    enableAfter = !enableAfter;
                    rebuildWidgets();
                });
        confirmButton = button(Component.translatable(confirmKey()).getString(), x0, by, bw, b -> confirm(profile));
        confirmButton.active = nameUsable(name);
        button(Component.translatable("chatcuehud.import.cancel").getString(), x0 + bw + 2, by, bw, b -> next());
        if (more) cancelAllButton(x0 + (bw + 2) * 2, by, bw);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        // 名前は打つたびに変わるので、ラベル一覧ではなく毎フレーム判定して出す。
        if (invalidY >= 0 && !nameUsable(name)) {
            g.text(font, Component.translatable("chatcuehud.import.name.invalid").getString(), invalidX, invalidY, RED);
        }
    }

    private void cancelAllButton(int x, int y, int w) {
        button(Component.translatable("chatcuehud.import.cancel_all").getString(), x, y, w, b -> {
            index = queue.size();
            finish();
        });
    }

    private boolean overwriting() {
        return replaces != null && replaces.equals(name);
    }

    private String confirmKey() {
        return overwriting() ? "chatcuehud.import.overwrite" : "chatcuehud.import.confirm";
    }

    private boolean nameUsable(String n) {
        return ConfigManager.isValidProfileName(n) && (ConfigManager.profile(n) == null || n.equals(replaces));
    }

    /** 保存する中身。オンラインの一覧から取ったものには取得元を付ける（base は今の中身から計算）。 */
    private Profile toSave(Profile profile) {
        Profile p = ConfigManager.copy(profile);
        p.origin = current().origin().map(o -> {
            Origin out = new Origin();
            out.id = o.id;
            out.version = o.version;
            out.base = Fingerprint.apply(p);
            return out;
        }).orElse(null);
        return p;
    }

    /** 出口: プロファイルを作って（更新なら上書きして）保存し、次の件へ。 */
    private void confirm(Profile profile) {
        Profile p = toSave(profile);
        boolean ok = overwriting()
                ? ConfigManager.replaceProfile(name, p, enableAfter)
                : ConfigManager.createProfile(name, p, enableAfter);
        if (ok) {
            imported.add(name);
            ChatCueClient.afterProfileChange();
            next();
        } else {
            status(Component.translatable("chatcuehud.import.name.invalid").getString(), false);
        }
    }

    private void next() {
        index++;
        if (index >= queue.size()) {
            finish();
            return;
        }
        prepare();
        rebuildWidgets();
    }

    private void finish() {
        Component summary = imported.isEmpty()
                ? Component.translatable("chatcuehud.import.none")
                : Component.translatable("chatcuehud.import.done", String.join(", ", imported));
        minecraft.gui.setScreen(parent);
        if (parent instanceof BaseScreen base) base.status(summary.getString(), !imported.isEmpty());
        else ChatCueClient.notify(summary);
    }

    // ---- ゲーム内テスト用（ボタンを押したのと同じ動き）

    public int positionForTest() {
        return index;
    }

    public boolean enableAfterForTest() {
        return enableAfter;
    }

    public void confirmForTest() {
        if (index < queue.size() && current().decoded() instanceof Decoded.Ok(Profile p)) confirm(p);
    }

    public String nameForTest() {
        return name;
    }

    /** 名前欄に打ったのと同じ（更新のとき、別の名前で保存するのに使う）。 */
    public void setNameForTest(String n) {
        name = n;
        rebuildWidgets();
    }

    public void skipForTest() {
        next();
    }

    @Override
    public void onClose() {
        // Esc は「残りもキャンセル」と同じ。
        index = queue.size();
        finish();
    }
}
