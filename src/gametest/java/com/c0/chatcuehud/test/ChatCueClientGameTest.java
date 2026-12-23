package com.c0.chatcuehud.test;

import com.c0.chatcuehud.DeletedRules;
import com.c0.chatcuehud.OverlayManager;
import com.c0.chatcuehud.catalog.BuildIndex;
import com.c0.chatcuehud.catalog.State;
import com.c0.chatcuehud.catalog.Submitted;
import com.c0.chatcuehud.catalog.WriteIndex;
import com.c0.chatcuehud.config.ConfigManager;
import com.c0.chatcuehud.config.Profile;
import com.c0.chatcuehud.config.Rule;
import com.c0.chatcuehud.share.Incoming;
import com.c0.chatcuehud.gui.CatalogScreen;
import com.c0.chatcuehud.gui.ImportScreen;
import com.c0.chatcuehud.gui.PositionScreen;
import com.c0.chatcuehud.gui.ProfilesScreen;
import com.c0.chatcuehud.gui.RuleEditScreen;
import com.c0.chatcuehud.gui.RuleListScreen;
import com.c0.chatcuehud.gui.TrashScreen;
import com.c0.chatcuehud.trash.Format;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.chat.Component;

import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ChatCueClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        try {
            run(ctx);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** Replaces the made-up Tab rows (a server like Hypixel uses fake players as text rows). */
    private static void fakeTabRows(net.minecraft.client.Minecraft mc, List<String> rows) {
        var listed = mc.getConnection().getListedOnlinePlayers();
        listed.removeIf(p -> p.getProfile().name().startsWith("!row"));
        for (int i = 0; i < rows.size(); i++) {
            var info = new net.minecraft.client.multiplayer.PlayerInfo(
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "!row%02d".formatted(i)), false);
            info.setTabListDisplayName(Component.literal(rows.get(i)));
            listed.add(info);
        }
    }

    private static String listText(String id) {
        return OverlayManager.active().stream().filter(a -> a.id.equals(id)).findFirst().map(a -> a.text).orElse("(none)");
    }

    private void run(ClientGameTestContext ctx) throws Exception {
        Path examples = Path.of(System.getProperty("chatcue.examples"));
        // ゲームごとのプロファイルはプロファイル用リポジトリへ移したので、テストに使うものは fixtures に置く。
        Path fixtures = Path.of(System.getProperty("chatcue.fixtures"));

        // -Plang=ja_jp で言語を切り替えて回す（画面の文字のはみ出しを見るため）。既定は en_us のまま。
        String lang = System.getProperty("chatcue.test.lang", "");
        if (!lang.isEmpty()) {
            ctx.runOnClient(mc -> {
                mc.options.languageCode = lang;
                mc.getLanguageManager().setSelected(lang);
                mc.reloadResourcePacks();
            });
            ctx.waitTicks(100);
        }

        // 0) Old "chattrigger" settings were carried over; only the old active profile stays on.
        ctx.<Exception>runOnClient(mc -> {
            check(ConfigManager.profile("old-main") != null && ConfigManager.profile("old-main").enabled, "old-main migrated and on");
            check(ConfigManager.profile("old-other") != null && !ConfigManager.profile("old-other").enabled, "old-other migrated and off");
            check(Files.exists(ConfigManager.profileDir("old-main").resolve("rules/legacy.json")), "old single file became a folder");
            check(Files.exists(ConfigManager.convertedDir().resolve("old-main.json")), "the original file is kept");
            check(ConfigManager.profile("default") == null, "no bundled default rules");
            check(ConfigManager.importFile(examples.resolve("profiles/sample.json")).equals("sample"), "import sample");
            check(ConfigManager.importFile(fixtures.resolve("hypixel-healer.json")).equals("hypixel-healer"), "import healer");
            // 画像の表示（テクスチャの登録と描画は Minecraft の版で書き方が違うので、どの版でも通す）。
            var png = new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) png.setRGB(x, y, ((x / 4 + y / 4) % 2 == 0) ? 0xFFFF4040 : 0xFFFFFFFF);
            Files.createDirectories(ConfigManager.imagesDir());
            javax.imageio.ImageIO.write(png, "png", ConfigManager.imagesDir().resolve("test-check.png").toFile());
            Path imgProfile = Files.createTempFile("img-test", ".json");
            Files.writeString(imgProfile, """
                    {"rules": [{"name": "img-test", "match": "contains", "pattern": "image ping",
                      "show": {"id": "img-test", "image": "test-check.png", "imageWidth": 32, "imageHeight": 32, "text": "image OK", "anchor": "left"}}]}
                    """);
            check(ConfigManager.importFile(imgProfile).startsWith("img-test"), "import image profile");
        });

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();

            // 1) Chat lines through the real network path; two profiles active at once.
            say(sp, "Warning: boss has spawned!");
            say(sp, "[Event] 夏祭り 開始");
            say(sp, "timer 10");
            say(sp, "legacy ping");
            say(sp, "image ping");
            ctx.waitTicks(10);
            ctx.runOnClient(mc -> {
                check(OverlayManager.isVisible("img-test"), "image rule visible");
                var img = com.c0.chatcuehud.ImageCache.get("test-check.png");
                check(img != null && img.width() == 16, "image loaded as a texture");
                check(OverlayManager.isVisible("boss"), "boss visible");
                check(OverlayManager.isVisible("event"), "event visible");
                check(OverlayManager.isVisible("timer"), "timer visible");
                check(OverlayManager.isVisible("legacy"), "rule from migrated profile works");
            });
            ctx.takeScreenshot("cue-01-overlays");

            // 2) Server-limited profile: hypixel-healer must not run in singleplayer.
            String wish = "Your Wish healed you for 0 health and granted you an absorption shield with 6,060 health!";
            say(sp, wish);
            ctx.waitTicks(5);
            ctx.runOnClient(mc -> check(!OverlayManager.isVisible("wish"), "healer is off outside hypixel.net"));
            ctx.runOnClient(mc -> ConfigManager.profile("hypixel-healer").servers.clear());
            say(sp, wish);
            ctx.waitTicks(5);
            ctx.runOnClient(mc -> check(OverlayManager.isVisible("wish"), "healer works without server limit"));
            say(sp, "Your Healer ULTIMATE Wish is now available!");
            ctx.waitTicks(20);
            ctx.runOnClient(mc -> {
                check(!OverlayManager.isVisible("wish"), "wish hidden by wish-ready");
                ConfigManager.profile("hypixel-healer").enabled = false;
            });
            say(sp, wish);
            ctx.waitTicks(5);
            ctx.runOnClient(mc -> check(!OverlayManager.isVisible("wish"), "profile switched off"));

            // 3) Title / action bar / boss bar sources (rules added with chat commands).
            ctx.runOnClient(mc -> {
                mc.player.connection.sendCommand("cue add sample ab-test ab ping");
                mc.player.connection.sendCommand("cue set sample ab-test source actionbar");
                mc.player.connection.sendCommand("cue add sample boss-test Boss Fight Begins");
                mc.player.connection.sendCommand("cue set sample boss-test source bossbar");
                mc.player.connection.sendCommand("cue add sample sub-test subtitle ping");
                mc.player.connection.sendCommand("cue set sample sub-test source subtitle");
            });
            ctx.waitTicks(2);
            sp.getServer().runCommand("title @a times 0 40 0");
            sp.getServer().runCommand("title @a subtitle \"subtitle ping\"");
            sp.getServer().runCommand("title @a title \"VICTORY\"");
            sp.getServer().runCommand("title @a actionbar \"ab ping\"");
            sp.getServer().runCommand("bossbar add cue:test \"Boss Fight Begins\"");
            sp.getServer().runCommand("bossbar set cue:test players @a");
            sp.getConnection().waitForClientboundPackets();
            ctx.waitTicks(10);
            ctx.runOnClient(mc -> {
                check(OverlayManager.isVisible("victory"), "title rule");
                check(OverlayManager.isVisible("sub-test"), "subtitle rule");
                check(OverlayManager.isVisible("ab-test"), "actionbar rule");
                check(OverlayManager.isVisible("boss-test"), "bossbar rule");
            });
            ctx.takeScreenshot("cue-02-title-actionbar-bossbar");
            sp.getServer().runCommand("bossbar remove cue:test");

            // 3b) Scoreboard (title and lines) and Tab (header/footer and player names).
            ctx.runOnClient(mc -> {
                mc.player.connection.sendCommand("cue add sample sb-title Cue Board");
                mc.player.connection.sendCommand("cue set sample sb-title source scoreboardTitle");
                mc.player.connection.sendCommand("cue add sample sb-line Wave 3");
                mc.player.connection.sendCommand("cue set sample sb-line source scoreboard");
                mc.player.connection.sendCommand("cue add sample tab-head Lobby 7");
                mc.player.connection.sendCommand("cue set sample tab-head source tabHeader");
                mc.player.connection.sendCommand("cue add sample tab-name [Healer]");
                mc.player.connection.sendCommand("cue set sample tab-name source tabList");
                mc.player.connection.sendCommand("cue set sample tab-name match contains");
                // "all" はスコアボードを見ない（既存のルールが反応し始めないこと）。
                mc.player.connection.sendCommand("cue add sample all-wave Wave 3");
            });
            ctx.waitTicks(2);
            sp.getServer().runCommand("scoreboard objectives add cue dummy \"Cue Board\"");
            sp.getServer().runCommand("scoreboard objectives setdisplay sidebar cue");
            sp.getServer().runCommand("scoreboard players set Wave_1 cue 2");
            sp.getServer().runCommand("team add wave");
            sp.getServer().runCommand("team modify wave prefix \"Wave 3 \"");
            sp.getServer().runCommand("team join wave Wave_1");
            sp.getServer().runCommand("team add healer");
            sp.getServer().runCommand("team modify healer prefix \"[Healer] \"");
            sp.getServer().runCommand("team join healer @a");
            sp.getConnection().waitForClientboundPackets();
            ctx.runOnClient(mc -> mc.gui.hud.getTabList().setHeader(Component.literal("Welcome\nLobby 7")));
            ctx.waitTicks(10);
            ctx.runOnClient(mc -> {
                check(OverlayManager.isVisible("sb-title"), "scoreboard title rule");
                check(OverlayManager.isVisible("sb-line"), "scoreboard line rule (team prefix included)");
                check(OverlayManager.isVisible("tab-head"), "tab header rule (second line)");
                check(OverlayManager.isVisible("tab-name"), "tab player name rule");
                check(!OverlayManager.isVisible("all-wave"), "'all' doesn't read the scoreboard");
            });
            ctx.takeScreenshot("cue-02b-scoreboard-tab");
            sp.getServer().runCommand("scoreboard objectives remove cue");
            sp.getServer().runCommand("team remove wave");
            sp.getServer().runCommand("team remove healer");
            ctx.runOnClient(mc -> {
                mc.gui.hud.getTabList().setHeader(null);
                // 取り消しの履歴（9 で確かめる）に残さないよう、ここでは直接消す。
                var names = List.of("sb-title", "sb-line", "tab-head", "tab-name", "all-wave");
                ConfigManager.profile("sample").rules.removeIf(r -> names.contains(r.name));
                ConfigManager.saveProfile("sample");
                OverlayManager.clear();
            });
            ctx.waitTicks(2);

            // 3c) Live list from the whole Tab list: one line per player, follows changes, hides when nobody matches.
            ctx.runOnClient(mc -> {
                // バニラは名前順に並べるので、Hypixel と同じく「行の番号」を名前にした見せかけのプレイヤーを使う。
                fakeTabRows(mc, List.of("     Party (2)", "[218] c0_n (Healer XXXVIII)", " Ultimate: Ready", " Revive Stones: 0",
                        "", "[301] Player_B (Mage L)", " Ultimate: 01m 58s", " Revive Stones: 1"));
                Rule r = new Rule();
                r.name = "ultimates";
                r.source = "tabWhole";
                r.pattern = "\\[\\d+\\] (?:\\[[^\\]]*\\] )?(\\w{1,16})[^\\n(]*\\((\\w+)[^\\n]*\\n[^\\n]*Ultimate: ([^\\n]+)";
                r.show = new com.c0.chatcuehud.config.Overlay();
                r.show.text = "§b$1§r ($2) §e$3";
                r.show.anchor = "top_left";
                r.show.scale = 1.5f;
                r.show.background = "#80000000";
                ConfigManager.profile("sample").rules.add(r);
            });
            ctx.waitTicks(15);
            ctx.runOnClient(mc -> check(listText("ultimates").equals("§bc0_n§r (Healer) §eReady\n§bPlayer_B§r (Mage) §e01m 58s"),
                    "one line per player: " + listText("ultimates")));
            ctx.takeScreenshot("cue-02c-tab-live-list");
            ctx.runOnClient(mc -> fakeTabRows(mc, List.of("     Party (1)", "[301] Player_B (Mage L)", " Ultimate: 01m 57s")));
            // 表示時間（既定 3 秒）を過ぎても出たままで、値と人数の変化に追従すること。
            ctx.waitTicks(80);
            ctx.runOnClient(mc -> {
                check(listText("ultimates").equals("§bPlayer_B§r (Mage) §e01m 57s"), "follows changes: " + listText("ultimates"));
                ConfigManager.profile("sample").enabled = false;
            });
            ctx.waitTicks(25);
            ctx.runOnClient(mc -> {
                check(!OverlayManager.isVisible("ultimates"), "hidden when the profile is off");
                ConfigManager.profile("sample").enabled = true;
            });
            ctx.waitTicks(15);
            ctx.runOnClient(mc -> {
                check(OverlayManager.isVisible("ultimates"), "back when the profile is on again");
                fakeTabRows(mc, List.of());
            });
            ctx.waitTicks(25);
            ctx.runOnClient(mc -> {
                check(!OverlayManager.isVisible("ultimates"), "hidden when nobody matches");
                ConfigManager.profile("sample").rules.removeIf(r -> r.name.equals("ultimates"));
                OverlayManager.clear();
            });
            ctx.waitTicks(2);

            // 3d) Rule files: a dropped-in file is picked up by the auto reload, a broken one is skipped and never touched.
            ctx.<Exception>runOnClient(mc -> {
                Path rules = ConfigManager.profileDir("sample").resolve("rules");
                Files.writeString(rules.resolve("dropped.json"), "{\"match\": \"contains\", \"pattern\": \"dropped ping\", \"show\": {\"text\": \"hi\"}}");
                Files.writeString(rules.resolve("broken.json"), "{ \"name\": ");
            });
            ctx.waitTicks(30);
            say(sp, "dropped ping");
            ctx.waitTicks(5);
            ctx.<Exception>runOnClient(mc -> {
                check(OverlayManager.isVisible("dropped"), "a new rule file works after the auto reload");
                check(ConfigManager.problems().size() == 1, "broken file reported: " + ConfigManager.problems());
                Path rules = ConfigManager.profileDir("sample").resolve("rules");
                ConfigManager.profile("sample").rules.removeIf(r -> r.name.equals("dropped"));
                ConfigManager.saveProfile("sample");
                check(Files.notExists(rules.resolve("dropped.json")), "deleted rule's file is gone");
                check(Files.exists(rules.resolve("broken.json")), "broken file is left alone");
                Files.delete(rules.resolve("broken.json"));
                check(ConfigManager.load() && ConfigManager.problems().isEmpty(), "clean again");
                OverlayManager.clear();
            });
            ctx.waitTicks(2);

            // 4) Count condition: fires on the third "oops" only.
            say(sp, "oops");
            say(sp, "oops");
            ctx.waitTicks(3);
            ctx.runOnClient(mc -> check(!OverlayManager.isVisible("triple"), "not yet after 2"));
            say(sp, "oops");
            ctx.waitTicks(3);
            ctx.runOnClient(mc -> check(OverlayManager.isVisible("triple"), "fires on 3rd"));

            // 5) requireVisible condition.
            ctx.runOnClient(mc -> {
                Rule r = new Rule();
                r.name = "needs-event";
                r.match = "contains";
                r.pattern = "check event";
                r.requireVisible = new java.util.ArrayList<>(List.of("event"));
                r.show = new com.c0.chatcuehud.config.Overlay();
                r.show.id = "needs-event";
                r.show.text = "event is on";
                ConfigManager.profile("sample").rules.add(r);
            });
            say(sp, "[Event] x end");
            ctx.waitTicks(15);
            say(sp, "check event");
            ctx.waitTicks(3);
            ctx.runOnClient(mc -> check(!OverlayManager.isVisible("needs-event"), "blocked while event hidden"));
            say(sp, "[Event] y start");
            say(sp, "check event");
            ctx.waitTicks(3);
            ctx.runOnClient(mc -> check(OverlayManager.isVisible("needs-event"), "allowed while event visible"));

            // 6) Chat rewrite (screenshot shows the gold, replaced line).
            ctx.runOnClient(mc -> mc.player.connection.sendCommand("cue set sample highlight-warning chatReplace ⚠ {message}"));
            ctx.waitTicks(2);
            say(sp, "warning: creeper nearby");
            ctx.waitTicks(5);
            ctx.takeScreenshot("cue-03-chat-rewrite");

            // 6b) A catastrophic regex is stopped by the time limit and the game keeps running.
            ctx.runOnClient(mc -> {
                ConfigManager.get().regexTimeLimitMs = 200;
                Rule slow = new Rule();
                slow.name = "slow";
                slow.pattern = "(.*a){25}$"; // ~73 s without the limit
                slow.show = new com.c0.chatcuehud.config.Overlay();
                slow.show.id = "slow";
                ConfigManager.profile("sample").rules.add(0, slow);
            });
            say(sp, "[Event] x end");
            ctx.waitTicks(15);
            ctx.runOnClient(mc -> check(!OverlayManager.isVisible("event"), "event hidden before slow test"));
            long t0 = System.nanoTime();
            say(sp, "a".repeat(30) + "!");
            ctx.waitTicks(10);
            say(sp, "[Event] after slow start");
            ctx.waitTicks(10);
            ctx.runOnClient(mc -> {
                check(!OverlayManager.isVisible("slow"), "slow rule never fires");
                check(OverlayManager.isVisible("event"), "later messages still work after the slow rule was stopped");
                ConfigManager.profile("sample").rules.removeIf(r -> r.name.equals("slow"));
            });
            long ms = (System.nanoTime() - t0) / 1_000_000;
            check(ms < 15_000, "no long freeze: " + ms + " ms");

            // 7) Export -> import round trip, file drop.
            ctx.<Exception>runOnClient(mc -> {
                String code = ConfigManager.shareCode("sample");
                check(code.startsWith("CUE1:"), "share code prefix");
                String name = ConfigManager.importAsProfile(code, null);
                check(name.equals("sample-2"), "imported as sample-2: " + name);
                check(ConfigManager.profile(name).rules.size() == ConfigManager.profile("sample").rules.size(), "same rule count");
                check(ConfigManager.deleteProfile(name), "delete");
                Path file = ConfigManager.exportToFile("hypixel-healer");
                check(Files.size(file) > 100, "export file");
                Path risky = ConfigManager.exportsDir().resolve("risky.json");
                Files.writeString(risky, "{\"rules\": [{\"name\": \"quiet\", \"pattern\": \"spam\", \"cancelMessage\": true},"
                        + " {\"name\": \"slowish\", \"pattern\": \"(.*a){25}$\"}]}");
                Path broken = ConfigManager.exportsDir().resolve("broken.json");
                Files.writeString(broken, "{oops");
                ProfilesScreen screen = new ProfilesScreen(null);
                mc.gui.setScreen(screen);
                screen.onFilesDrop(List.of(file, risky, broken));
                check(mc.gui.screen() instanceof ImportScreen, "drop opens the check screen");
                check(ConfigManager.profile("hypixel-healer-2") == null, "nothing imported before confirming");
                check(((ImportScreen) mc.gui.screen()).enableAfterForTest(), "plain profile starts ON");
            });
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-09-import-check");
            ctx.runOnClient(mc -> {
                ImportScreen s = (ImportScreen) mc.gui.screen();
                s.confirmForTest();
                check(ConfigManager.profile("hypixel-healer-2") != null, "dropped file imported after confirm");
                check(ConfigManager.profile("hypixel-healer-2").enabled, "imported ON");
                check(s.positionForTest() == 1 && !s.enableAfterForTest(), "risky file starts OFF");
            });
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-10-import-warnings");
            ctx.runOnClient(mc -> {
                ImportScreen s = (ImportScreen) mc.gui.screen();
                s.confirmForTest();
                check(ConfigManager.profile("risky") != null && !ConfigManager.profile("risky").enabled, "risky imported OFF");
                check(s.positionForTest() == 2, "broken file is third");
            });
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-11-import-broken");
            ctx.runOnClient(mc -> {
                ((ImportScreen) mc.gui.screen()).skipForTest();
                check(mc.gui.screen() instanceof ProfilesScreen, "back to the profile list");
                check(ConfigManager.profile("broken") == null, "broken file not imported");
                // /cue import と貼り付けの経路（親なし）。
                mc.gui.setScreen(new ImportScreen(null, List.of(
                        Incoming.fromClipboard(ConfigManager.shareCode("sample"), Optional.of("pasted")))));
                ((ImportScreen) mc.gui.screen()).confirmForTest();
                check(ConfigManager.profile("pasted") != null, "pasted code imported under the chosen name");
                check(mc.gui.screen() == null, "screen closes when opened from the command");
                mc.gui.setScreen(new ProfilesScreen(null));
            });

            // 8) Screens.
            ctx.waitTicks(5);
            ctx.takeScreenshot("cue-04-gui-profiles");
            ctx.setScreen(() -> new RuleListScreen(new ProfilesScreen(null), "sample"));
            ctx.waitTicks(5);
            ctx.takeScreenshot("cue-05-gui-rules");
            ctx.setScreen(() -> new RuleEditScreen(null, "sample", ConfigManager.findRule("sample", "triple"), false));
            ctx.waitTicks(3);
            ctx.runOnClient(mc -> ((RuleEditScreen) mc.gui.screen()).selectTabForTest(0));
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-06-gui-edit-condition");
            ctx.runOnClient(mc -> ((RuleEditScreen) mc.gui.screen()).selectTabForTest(1));
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-07-gui-edit-advanced");
            ctx.runOnClient(mc -> ((RuleEditScreen) mc.gui.screen()).selectSimpleForTest());
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-07b-gui-edit-simple");
            ctx.setScreen(() -> new RuleEditScreen(null, "sample", new Rule(), true));
            ctx.waitTicks(3);
            ctx.runOnClient(mc -> ((RuleEditScreen) mc.gui.screen()).selectSimpleForTest());
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-07c-gui-edit-simple-new");
            ctx.setScreen(() -> new PositionScreen(null, ConfigManager.findRule("sample", "timer"), null));
            ctx.waitTicks(5);
            ctx.takeScreenshot("cue-08-gui-position");

            // 9) Trash (profiles) and undo (rules).
            ctx.runOnClient(mc -> {
                check(ConfigManager.profile("sample-2") == null, "deleted profile is gone");
                check(Files.notExists(ConfigManager.profileDir("sample-2")), "deleted profile file is gone");
                var entry = ConfigManager.trashEntries().stream().filter(e -> e.profile().equals("sample-2")).findFirst();
                check(entry.isPresent(), "deleted profile is in the trash");
                check(ConfigManager.restoreProfile(entry.get()).equals(Optional.of("sample-2")), "restored under its name");
                check(ConfigManager.profile("sample-2").rules.size() == ConfigManager.profile("sample").rules.size(), "restored content");
                check(ConfigManager.trashEntries().stream().noneMatch(e -> e.profile().equals("sample-2")), "left the trash");
                check(ConfigManager.deleteProfile("sample-2"), "delete again");

                var rules = ConfigManager.profile("sample").rules;
                var second = rules.get(1);
                String name = second.name;
                check(DeletedRules.remove("sample", second), "rule removed");
                check(ConfigManager.findRule("sample", name) == null, "rule gone");
                mc.gui.setScreen(new RuleListScreen(null, "sample"));
            });
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-12-rules-undo");
            ctx.runOnClient(mc -> {
                var d = DeletedRules.latest(Optional.of("sample"));
                check(d.isPresent(), "undo available");
                String name = d.get().rule().name;
                check(DeletedRules.restore(d.get()).equals(Optional.of(name)), "rule restored");
                check(ConfigManager.profile("sample").rules.get(1).name.equals(name), "rule back at its place");
                check(DeletedRules.latest(Optional.of("sample")).isEmpty(), "undo used up");
                mc.gui.setScreen(new TrashScreen(null));
            });
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-13-trash");
            ctx.<Exception>runOnClient(mc -> {
                // 30 日より古いものは読み込み時に消える。
                String old = Format.apply("ancient", Instant.now().minus(Duration.ofDays(31)), ZoneId.systemDefault());
                Files.writeString(ConfigManager.trashDir().resolve(old), "{\"rules\": []}");
                check(ConfigManager.trashEntries().stream().anyMatch(e -> e.profile().equals("ancient")), "old entry listed");
                check(ConfigManager.load(), "reload");
                check(Files.notExists(ConfigManager.trashDir().resolve(old)), "old entry purged on load");
                check(ConfigManager.trashEntries().stream().anyMatch(e -> e.profile().equals("sample-2")), "recent entry kept");
            });
            ctx.setScreen(() -> null);
        }

        // 10) Online profiles. GitHub の代わりに手元の HTTP サーバーから配る（build.gradle の -Dchatcue.catalog）。
        Map<String, byte[]> served = new ConcurrentHashMap<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", CATALOG_PORT), 0);
        server.createContext("/", ex -> {
            byte[] body = served.get(ex.getRequestURI().getPath().substring(1));
            if (body == null) ex.sendResponseHeaders(404, -1);
            else {
                ex.sendResponseHeaders(200, body.length);
                ex.getResponseBody().write(body);
            }
            ex.close();
        });
        server.start();
        try {
            publish(served, "Hello online");
            ctx.runOnClient(mc -> {
                ConfigManager.get().onlineConsent = false;
                mc.gui.setScreen(new CatalogScreen(null));
                check(!((CatalogScreen) mc.gui.screen()).listedForTest(), "nothing is fetched before agreeing");
            });
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-14-online-consent");
            ctx.runOnClient(mc -> ((CatalogScreen) mc.gui.screen()).agreeForTest());
            ctx.waitFor(mc -> mc.gui.screen() instanceof CatalogScreen c && c.listedForTest(), 200);
            ctx.waitTicks(2);
            ctx.takeScreenshot("cue-15-online-list");
            ctx.runOnClient(mc -> {
                check(ConfigManager.get().onlineConsent, "consent remembered");
                CatalogScreen c = (CatalogScreen) mc.gui.screen();
                check(c.stateForTest("online-demo") == State.NEW, "not added yet");
                c.pressForTest("online-demo");
            });
            ctx.waitFor(mc -> mc.gui.screen() instanceof ImportScreen, 200);
            ctx.runOnClient(mc -> {
                ImportScreen s = (ImportScreen) mc.gui.screen();
                check(s.nameForTest().equals("online-demo"), "suggested name is the id");
                s.confirmForTest();
                check(mc.gui.screen() instanceof CatalogScreen, "back to the online list");
                Profile p = ConfigManager.profile("online-demo");
                check(p != null && p.origin != null && p.origin.id.equals("online-demo"), "origin recorded");
                check(((CatalogScreen) mc.gui.screen()).stateForTest("online-demo") == State.CURRENT, "added and current");
                check(!Files.readString(ConfigManager.exportToFile("online-demo")).contains("\"origin\""), "export has no origin");
            });

            // 更新が出た → 置き換え（今のものはゴミ箱へ）。
            publish(served, "Hello online v2");
            ctx.runOnClient(mc -> ((CatalogScreen) mc.gui.screen()).reloadForTest());
            ctx.waitFor(mc -> mc.gui.screen() instanceof CatalogScreen c && c.listedForTest(), 200);
            ctx.runOnClient(mc -> {
                CatalogScreen c = (CatalogScreen) mc.gui.screen();
                check(c.stateForTest("online-demo") == State.UPDATE, "update found");
                ConfigManager.profile("online-demo").enabled = false;
                ConfigManager.saveProfile("online-demo");
                c.pressForTest("online-demo");
            });
            ctx.waitFor(mc -> mc.gui.screen() instanceof ImportScreen, 200);
            ctx.runOnClient(mc -> {
                ImportScreen s = (ImportScreen) mc.gui.screen();
                check(s.nameForTest().equals("online-demo") && !s.enableAfterForTest(), "update keeps the name and OFF");
                s.confirmForTest();
                Profile p = ConfigManager.profile("online-demo");
                check(p.rules.get(0).show.text.equals("Hello online v2") && !p.enabled, "replaced, still OFF");
                check(ConfigManager.trashEntries().stream().anyMatch(e -> e.profile().equals("online-demo")), "old one in the trash");
                check(((CatalogScreen) mc.gui.screen()).stateForTest("online-demo") == State.CURRENT, "current after update");

                // 手元で編集 → 「編集済み」。
                p.rules.get(0).show.text = "my own text";
                ConfigManager.saveProfile("online-demo");
                ((CatalogScreen) mc.gui.screen()).reloadForTest();
            });
            ctx.waitFor(mc -> mc.gui.screen() instanceof CatalogScreen c && c.listedForTest(), 200);
            ctx.runOnClient(mc -> check(((CatalogScreen) mc.gui.screen()).stateForTest("online-demo") == State.EDITED, "edited"));

            // 編集していて更新も出た → 別の名前で保存すれば両方残る。
            publish(served, "Hello online v3");
            ctx.runOnClient(mc -> ((CatalogScreen) mc.gui.screen()).reloadForTest());
            ctx.waitFor(mc -> mc.gui.screen() instanceof CatalogScreen c && c.listedForTest(), 200);
            ctx.runOnClient(mc -> {
                CatalogScreen c = (CatalogScreen) mc.gui.screen();
                check(c.stateForTest("online-demo") == State.EDITED_UPDATE, "edited and update");
                c.pressForTest("online-demo");
            });
            ctx.waitFor(mc -> mc.gui.screen() instanceof ImportScreen, 200);
            ctx.waitTicks(3);
            ctx.takeScreenshot("cue-16-online-update-edited");
            ctx.runOnClient(mc -> {
                ImportScreen s = (ImportScreen) mc.gui.screen();
                s.setNameForTest("online-demo-v3");
                s.confirmForTest();
                check(ConfigManager.profile("online-demo").rules.get(0).show.text.equals("my own text"), "edited copy kept");
                check(ConfigManager.profile("online-demo-v3").rules.get(0).show.text.equals("Hello online v3"), "new one saved beside it");

                // 一覧が取れないときは、理由を出して落ちない。
                served.remove("profiles/index.json");
                ((CatalogScreen) mc.gui.screen()).reloadForTest();
            });
            ctx.waitFor(mc -> mc.gui.screen() instanceof CatalogScreen c && c.failedForTest() != null, 200);
            ctx.runOnClient(mc -> check(((CatalogScreen) mc.gui.screen()).failedForTest().contains("404"), "404 shown"));
            ctx.setScreen(() -> null);
        } finally {
            server.stop(0);
        }
    }

    private static final int CATALOG_PORT = 47831;

    /** 手元のサーバーに、1 件だけの一覧とそのファイルを置く（CI と同じ BuildIndex で一覧を作る）。 */
    private static void publish(Map<String, byte[]> served, String text) {
        byte[] file = ("{\"description\": \"online test\", \"rules\": [{\"name\": \"hello\", \"match\": \"contains\","
                + " \"pattern\": \"online ping\", \"show\": {\"text\": \"" + text + "\"}}]}").getBytes(StandardCharsets.UTF_8);
        var built = BuildIndex.apply(List.of(new Submitted("online-demo", file)));
        check(built.problems().isEmpty(), "test profile is valid: " + built.problems());
        served.put("profiles/online-demo.json", file);
        served.put("profiles/index.json", WriteIndex.apply(built.index()).getBytes(StandardCharsets.UTF_8));
    }

    private static void say(TestSingleplayerContext sp, String msg) {
        sp.getServer().runCommand("tellraw @a \"" + msg.replace("\\", "\\\\").replace("\"", "\\\"") + "\"");
        sp.getConnection().waitForClientboundPackets();
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
