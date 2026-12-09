package com.c0.chatcuehud.gui;

import com.c0.chatcuehud.ChatCueClient;
import com.c0.chatcuehud.catalog.Compare;
import com.c0.chatcuehud.catalog.Entry;
import com.c0.chatcuehud.catalog.Hash;
import com.c0.chatcuehud.catalog.Index;
import com.c0.chatcuehud.catalog.IndexRead;
import com.c0.chatcuehud.catalog.Installed;
import com.c0.chatcuehud.catalog.InstalledOf;
import com.c0.chatcuehud.catalog.ReadIndex;
import com.c0.chatcuehud.catalog.State;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Origin;
import com.c0.chatcuehud.online.Fetch;
import com.c0.chatcuehud.online.Fetched;
import com.c0.chatcuehud.share.Decode;
import com.c0.chatcuehud.share.Incoming;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * オンラインの一覧（GitHub のプロファイル用リポジトリ）。初めて開いたときは、接続することを説明して同意を取る。
 * 一覧は画面を開いたときと「再読み込み」のときだけ取る。入れる・更新するときは必ず {@link ImportScreen} を通す。
 */
public class CatalogScreen extends BaseScreen {
    public static final String REPOSITORY = "https://github.com/c0-nu/chatcuehud-profiles";
    private static final int ROW_H = 26;
    private static final int INDEX_MAX_KB = 256;
    /** 1 ファイルの上限はドロップと同じ。 */
    private static final int PROFILE_MAX_KB = ReadDropped.MAX_KB;

    /** 画面の状態（ゲームスレッドだけが書き換える）。 */
    private sealed interface View {
        record Consent() implements View {}

        record Loading() implements View {}

        record Failed(String message) implements View {}

        record Listed(Index index) implements View {}
    }

    private View view;
    /** プロファイルを取りに行っている間はボタンを押せなくする。 */
    private String busy;
    private int scroll;

    public CatalogScreen(Screen parent) {
        super(Component.translatable("chatcuehud.catalog.title"), parent);
        view = ConfigManager.get().onlineConsent ? new View.Loading() : new View.Consent();
        if (view instanceof View.Loading) load();
    }

    private static String userAgent() {
        String version = FabricLoader.getInstance().getModContainer(ChatCueClient.MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
        return "ChatCueHUD/" + version;
    }

    // ---------------------------------------------------------------- 入口（通信）と戻り

    private void load() {
        view = new View.Loading();
        Fetch.apply("profiles/index.json", INDEX_MAX_KB, userAgent())
                .thenAccept(f -> Minecraft.getInstance().execute(() -> {
                    view = viewOf(f);
                    if (minecraft != null) rebuildWidgets();
                }));
    }

    private static View viewOf(Fetched f) {
        return switch (f) {
            case Fetched.Failed failed -> new View.Failed(failure(failed));
            case Fetched.Ok(byte[] bytes) -> switch (ReadIndex.apply(new String(bytes, StandardCharsets.UTF_8))) {
                case IndexRead.Ok(Index index) -> new View.Listed(index);
                case IndexRead.Failed(IndexRead.Failure failure) ->
                        new View.Failed(tr("catalog.failed." + failure.name().toLowerCase(Locale.ROOT)));
            };
        };
    }

    private static String failure(Fetched.Failed f) {
        return tr("catalog.failed." + f.failure().name().toLowerCase(Locale.ROOT), f.detail());
    }

    /** プロファイルを取ってきて、読み込み確認へ渡す。replaces は更新のときの上書き先。 */
    private void fetchProfile(Entry entry, Optional<String> replaces) {
        busy = entry.id();
        rebuildWidgets();
        Fetch.apply(entry.path(), PROFILE_MAX_KB, userAgent())
                .thenAccept(f -> Minecraft.getInstance().execute(() -> {
                    busy = null;
                    switch (f) {
                        case Fetched.Failed failed -> {
                            status(failure(failed), false);
                            if (minecraft != null) rebuildWidgets();
                        }
                        case Fetched.Ok(byte[] bytes) -> Minecraft.getInstance().gui.setScreen(
                                new ImportScreen(this, List.of(incoming(entry, bytes, replaces))));
                    }
                }));
    }

    /** 取ったファイルを確認待ちの 1 件にする。版は一覧の値ではなく、実際に取ったファイルから計算する。 */
    static Incoming incoming(Entry entry, byte[] bytes, Optional<String> replaces) {
        Origin origin = new Origin();
        origin.id = entry.id();
        origin.version = Hash.apply(bytes);
        return new Incoming(tr("catalog.source", entry.id()), Optional.of(entry.id()), Optional.empty(),
                Decode.apply(new String(bytes, StandardCharsets.UTF_8)), Optional.of(origin), replaces);
    }

    // ---------------------------------------------------------------- 画面

    @Override
    protected void init() {
        super.init();
        int w = Math.min(420, width - 16);
        int x0 = (width - w) / 2;
        int by = height - 26;
        switch (view) {
            case View.Consent c -> consent(x0, w, by);
            case View.Loading l -> {
                label(tr("catalog.loading"), x0, 40, GRAY);
                bottom(x0, w, by, false);
            }
            case View.Failed(String message) -> {
                label(ellipsize(message, w), x0, 40, RED);
                bottom(x0, w, by, true);
            }
            case View.Listed(Index index) -> {
                list(index, x0, w);
                bottom(x0, w, by, true);
            }
        }
    }

    private void consent(int x0, int w, int by) {
        int y = 34;
        for (String key : List.of("catalog.consent.1", "catalog.consent.2", "catalog.consent.3", "catalog.consent.4")) {
            for (String line : wrap(tr(key), w)) {
                label(line, x0, y, WHITE);
                y += 11;
            }
            y += 5;
        }
        int bw = (w - 4) / 3;
        button(tr("catalog.consent.agree"), x0, by, bw, b -> {
            ConfigManager.get().onlineConsent = true;
            ConfigManager.saveConfig();
            load();
            rebuildWidgets();
        });
        button(tr("catalog.repository"), tr("catalog.repository.tip"), x0 + bw + 2, by, bw,
                ConfirmLinkScreen.confirmLink(this, java.net.URI.create(REPOSITORY)));
        button(tr("rules.back"), x0 + (bw + 2) * 2, by, bw, b -> onClose());
    }

    private void list(Index index, int x0, int w) {
        List<Installed> installed = InstalledOf.apply(ConfigManager.profiles());
        List<Entry> entries = index.profiles();
        int top = 34;
        int bottom = height - 32;
        int visible = Math.max(1, (bottom - top) / ROW_H);
        scroll = Math.max(0, Math.min(scroll, entries.size() - visible));
        if (entries.isEmpty()) label(tr("catalog.empty"), x0, top + 6);
        int bw = 74;
        int textW = w - bw - 4;
        for (int i = scroll; i < Math.min(entries.size(), scroll + visible); i++) {
            Entry e = entries.get(i);
            int ry = top + (i - scroll) * ROW_H;
            Optional<Installed> local = installed.stream().filter(l -> l.id().equals(e.id())).findFirst();
            State state = Compare.apply(e, local);
            String where = e.servers().isEmpty() ? tr("profiles.anywhere") : String.join(", ", e.servers());
            String head = "§f" + e.name() + "  §8" + tr("profiles.row", e.rules(), where) + "  " + stateLabel(state, local);
            label(ellipsize(head, textW), x0 + 2, ry + 2, WHITE);
            String desc = (e.changesChat() ? "§e" + tr("catalog.changes_chat") + " §7" : "§7") + e.description();
            label(ellipsize(desc, textW), x0 + 2, ry + 13, GRAY);
            actionButton(e, state, local, x0 + w - bw, ry + 2, bw);
        }
        if (entries.size() > visible) {
            String range = (scroll + 1) + "-" + Math.min(entries.size(), scroll + visible) + " / " + entries.size();
            label(range, x0 + w - font.width(range), 22);
        }
    }

    private static String stateLabel(State state, Optional<Installed> local) {
        String name = local.map(Installed::profile).orElse("");
        return switch (state) {
            case NEW -> "";
            case CURRENT -> "§a" + tr("catalog.state.current", name);
            case UPDATE -> "§b" + tr("catalog.state.update", name);
            case EDITED -> "§6" + tr("catalog.state.edited", name);
            case EDITED_UPDATE -> "§6" + tr("catalog.state.edited_update", name);
        };
    }

    private void actionButton(Entry e, State state, Optional<Installed> local, int x, int y, int bw) {
        Optional<String> replaces = local.map(Installed::profile);
        Button b = switch (state) {
            case NEW -> button(tr("catalog.install"), tr("catalog.install.tip"), x, y, bw, p -> fetchProfile(e, Optional.empty()));
            case CURRENT -> button(tr("catalog.installed"), x, y, bw, p -> { });
            case UPDATE, EDITED_UPDATE -> button(tr("catalog.update"), tr("catalog.update.tip"), x, y, bw, p -> fetchProfile(e, replaces));
            case EDITED -> button(tr("catalog.reinstall"), tr("catalog.reinstall.tip"), x, y, bw, p -> fetchProfile(e, replaces));
        };
        b.active = state != State.CURRENT && busy == null;
        if (e.id().equals(busy)) b.setMessage(Component.literal(tr("catalog.fetching")));
    }

    private void bottom(int x0, int w, int by, boolean canReload) {
        int bw = (w - 4) / 3;
        Button reload = button(tr("catalog.reload"), x0, by, bw, b -> {
            load();
            rebuildWidgets();
        });
        reload.active = canReload && busy == null;
        button(tr("catalog.repository"), tr("catalog.repository.tip"), x0 + bw + 2, by, bw,
                ConfirmLinkScreen.confirmLink(this, java.net.URI.create(REPOSITORY)));
        button(tr("rules.back"), x0 + (bw + 2) * 2, by, bw, b -> onClose());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0 && view instanceof View.Listed) {
            scroll += sy > 0 ? -1 : 1;
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    // ---- ゲーム内テスト用

    public boolean listedForTest() {
        return view instanceof View.Listed;
    }

    public String failedForTest() {
        return view instanceof View.Failed(String m) ? m : null;
    }

    public void agreeForTest() {
        ConfigManager.get().onlineConsent = true;
        ConfigManager.saveConfig();
        load();
    }

    /** 「再読み込み」を押したのと同じ。 */
    public void reloadForTest() {
        load();
        rebuildWidgets();
    }

    public State stateForTest(String id) {
        if (!(view instanceof View.Listed(Index index))) return null;
        List<Installed> installed = InstalledOf.apply(ConfigManager.profiles());
        return index.profiles().stream().filter(e -> e.id().equals(id)).findFirst()
                .map(e -> Compare.apply(e, installed.stream().filter(l -> l.id().equals(id)).findFirst()))
                .orElse(null);
    }

    /** 一覧のボタンを押したのと同じ（入れる・更新・入れ直す）。 */
    public void pressForTest(String id) {
        if (!(view instanceof View.Listed(Index index))) return;
        List<Installed> installed = InstalledOf.apply(ConfigManager.profiles());
        index.profiles().stream().filter(e -> e.id().equals(id)).findFirst().ifPresent(e ->
                fetchProfile(e, installed.stream().filter(l -> l.id().equals(id)).findFirst().map(Installed::profile)));
    }
}
