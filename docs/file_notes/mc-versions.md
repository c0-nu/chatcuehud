# Minecraft の版ごとのビルド（2026-12-09）

26.2 に加えて 26.3・26.4 に対応したときのメモ。

## 形

- 版の一覧は `versions/<版>.properties`（`minecraft_version` / `fabric_api_version` / `modmenu_version` /
  `minecraft_range`）。`./gradlew build -Pmc=26.3` のように選ぶ。省くと `gradle.properties` の `mc`（26.2）。
- jar は版ごとに 1 つ（`chatcuehud-fabric-<版>-<MOD の版>.jar`）。`fabric.mod.json` の `depends.minecraft` は
  `minecraft_range` から入れる。
- 版ごとに違うコードは `src/mc/<版>/main/java` と `src/mc/<版>/gametest/{java,resources}`。
  **版ごとに全部そろえる**（26.3 と 26.4 で中身が同じファイルでも、それぞれに置く）。版を足すときは一番近い版のフォルダを
  丸ごと写して、コンパイルが通るまで直す。
- 共通のコード（`src/main` / `src/gametest`）は、どの版でもそのまま通る書き方だけを使う。
- CI（build.yml・release.yml）は `./gradlew -q printMcVersions` で版を並べ、1 つずつビルドする。Modrinth には版ごとに
  1 つのバージョン（`<MOD の版>+fabric-<MC の版>`）、GitHub Releases には jar をまとめて出す。

## 版ごとのファイル（`com.c0.chatcuehud.platform`。どれも出口か Minecraft の型の殻）

| ファイル | 26.2 | 26.3 | 26.4 |
| --- | --- | --- | --- |
| `OpenPath`（フォルダを開く） | `Util.getPlatform().openPath` | `Blaze3D.openPath`（SDL3） | 26.3 と同じ |
| `ScreenBase`（画面の描画の入口） | `extractRenderState(g, mx, my, delta)` | 26.2 と同じ | `extractRenderState(g)`。マウス位置は `g.mouseX()` |
| `HudLayer`（HUD の登録） | `HudElement` は `(g, delta)` | 26.2 と同じ | `(g)` |
| `DrawImage`（画像を描く） | `RenderPipelines.GUI_TEXTURED` | 26.2 と同じ | `GuiPipeline.TEXTURED` |
| `RegisterTexture`（画像の登録） | `DynamicTexture` | 26.2 と同じ | `ExternalTextureProvider` + `TextureResources.from2dImage` |
| `PlayUiSound`（音） | `forUI(SoundEvent, …)` | 26.2 と同じ | `forUI(Holder.direct(…), …)` |
| gametest `HiddenWindowMixin` | GLFW の窓ヒント＋`glfwShowWindow` を止める | SDL の `SDL_WINDOW_HIDDEN` を足す | 26.3 と同じ＋新しい `Window.show()`（`SDL_ShowWindow`）を止める |

画面クラスは `BaseScreen`（→ `platform.ScreenBase`）の `background(g)` と `frame(g, mouseX, mouseY)` だけを上書きする。
`extractRenderState` / `extractBackground` を直接上書きしない（版で形が違う）。

## 版によらない書き方にしたもの

- キー: `GLFW.GLFW_KEY_*` → `InputConstants.KEY_*`（名前は同じ、値は版で違う。コンパイル時に埋め込まれるので jar は版ごと）。
- リンク確認: `ConfirmLinkScreen.confirmLink(screen, URI)`（26.3 から String の形が無い）。
- コマンドの補完: `SharedSuggestionProvider` が 26.4 で無くなったので、`Commands.suggest` に自前で持つ（前方一致、大文字小文字を区別しない）。

## 注意

- 26.4 の Mod Menu は rc（`22.0.0-rc.1`）しか無い（2026-12-09）。compileOnly なので動作には関係しない。
- 共通の mixin（`HudMixin` など）の当て先はコンパイルでは確かめられない。版を足したら必ず `runClientGameTest -Pmc=<版>` を回す。
- テストの日本語表示は `-Plang=ja_jp`（テストの最初に言語を切り替える）。
