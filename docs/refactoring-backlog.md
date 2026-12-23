# ガイドライン未準拠箇所の台帳

`docs/coding-guidelines.md` は v0.3 のコードより後から入れた（2026-11-16）。
ここに載っているのは「そういう仕様」ではなく**まだ直していない負債**。
§13 に従い、経路 A（触ったついで）と経路 B（計画的）で減らす。済んだら項目を消す。

## 守ること（済んだ作業が残した規則）

- 正規表現は必ず `SafeRegex` を通す（時間制限なしの `Matcher.find` を書かない）。
- 照合ワーカーは 1 本を使い回す。ワーカーからゲームスレッド専用の状態を触らない。
- 時間はメッセージの受信時刻から数える。
- 旧形式（1 つの JSON のプロファイルとゴミ箱・`config/chattrigger/`・v0.1 `rules`・v0.2 `activeProfile`・`CT1:`）の読み込みは消さない。
- 利用者の操作からの読み込み（貼り付け・ドロップ・`/cue import`）は必ず `gui.ImportScreen` を通す。
  確認なしの `ConfigManager.importAsProfile` / `importFile` はゲーム内テスト用。
- 共有コードの読み書きは `share.Decode` / `share.Encode` だけで行う。
- プロファイルの削除はファイルを消さず `trash/` へ移す（`ConfigManager.deleteProfile`）。完全な削除は `purgeTrash` と 30 日の期限切れだけ。
- ルールの `source` の判定は `source.Accepts` だけで行う。`all` に新しい場所を足さない（既存のルールが反応し始めるため）。
  新しい監視対象は `watch.Changed` + `Watched.fire` の形で足す。今の状態を出し続ける一覧は `LiveLists.update` に渡す。
- 通信は `online.Fetch` だけで行い、利用者の操作（「オンライン」画面）からだけ呼ぶ。自動の通信・送信を足さない。
  取ったプロファイルは必ず `gui.ImportScreen` を通す。プロファイルの `origin` は手元でだけ付ける（読み込み・エクスポート・複製で外す）。
- Minecraft の版で形が違う API は `src/mc/<版>/` の `platform.*` だけで使う（docs/file_notes/mc-versions.md）。
  画面は `background` / `frame` を上書きし、`extractRenderState` を直接上書きしない。版を足したら全部の版でゲーム内テストを回す。
- プロファイルのフォルダの読み書きは `config.ProfileFolder` だけで行う。読み込んでいないファイル（書き間違い・あとから置いたもの）を上書き・削除しない。
- ルールの削除は `DeletedRules.remove` を通す（取り消しの履歴に残すため）。`rules.remove` を直接呼ばない。
- 画面・チャットの文字列は en_us / ja_jp の両方に足す。画面は `BaseScreen.tr("<key>")`（`chatcuehud.` 付き）、
  コマンドは `Commands.tr("<key>")`（`chatcuehud.cmd.` 付き）。両方のキーと `%s` の数は `LangFilesTest` が確かめる。

## 前提

- **経路 B の前に、対象の純粋な部分の JUnit テストを足す**（共通コア §16-3）。
  JUnit は 2026-12-09 に導入済み（`share/`・`config/Fields`・`trash/`・`undo/`・`source/`・`watch/`・`edit/`・`catalog/`・lang ファイルの 56 件）。次に固定するのは: 一致判定・`$1` / `{remaining}` の置換・
  時間文字列の解釈・設定の移行・サーバー名の一致。

## A. 純粋性と副作用

| # | 場所 | 内容 |
| --- | --- | --- |
| A-1 | `TriggerEngine` | 候補集め・照合・置換（純粋）と、表示・音・チャット出し直し・回数記録（副作用）が 1 クラスに同居（312 行）。照合結果を値で返し、適用を出口に分ける |
| A-2 | `ConfigManager` | ファイル I/O・移行・プロファイル操作・サーバー判定が同居。インポートの解析と共有コード変換は `share/` へ出した（2026-12-09）。`normalize` は `share.Decode.normalized` と重複。ゴミ箱の I/O（`trashEntries` / `restoreProfile` / `purgeTrash`）も足した（2026-12-09。分けるときは `trash/` の純粋な部分はそのまま使える） |
| A-3 | `Commands` | コマンド木の定義と各操作の中身が同居（421 行）。操作は「値を受けて新しい値を返す」関数へ |
| A-4 | `gui/RuleEditScreen` ほか | 画面クラスの中で検証・変換・保存をしている。殻にして中身を外へ |
| A-5 | `config/Fields` | 反射で可変オブジェクトを書き換える。`Rule => Rule` の変換として表現し直す（結果は `Optional<Fields.Problem>` で値になった。2026-12-09） |

## B. 可変なグローバル状態（§17）

| # | 場所 | 内容 |
| --- | --- | --- |
| B-1 | `ConfigManager` | `config` / `PROFILES` / `diskSignature` / `lastError` が可変 `static` |
| B-2 | `TriggerEngine` | `LAST_FIRED` / `MATCH_TIMES`（ゲームスレッド専用）、`PATTERN_CACHE` / `TOO_SLOW` |
| B-3 | `OverlayManager` | `ACTIVE` |
| B-4 | `OverlayHud.suppressed` | 位置調整画面が public static を直接書き換えている |
| B-5 | `ImageCache` / `online.Fetch`（クライアントとスレッド）/ `BossBarWatcher` / `ScoreboardWatcher` / `TabListWatcher` / `ChatCueClient.pendingScreen` / `DeletedRules.history` / `LiveLists`（`shown` / `busy`） | 可変 `static`（`DeletedRules` は不変の `undo.History` を差し替えるだけ） |

Minecraft のイベントが static なコールバックで来るため、状態を持つ場所は残る。
**状態は 1 か所（例: 不変スナップショットを差し替える保持役）に集め、各処理は値を受け取る**形へ寄せる。

## C. データとエラー

| # | 場所 | 内容 |
| --- | --- | --- |
| C-1 | `config/*` | Gson 用の可変クラスをそのままドメインで使っている。読み込み直後に record へ（`docs/lang/java.md` §2） |
| C-2 | `Rule.match` / `source` / `Overlay.anchor` | 文字列の種別。境界で enum へ |
| C-3 | `ConfigManager.importAsProfile` / `importFile`（テスト用に残した経路） | `throws Exception`。戻り値の結果型へ（読み込みの本線は `share.Decoded`、`Fields` は `Optional<Problem>` で値になった） |
| C-4 | GUI・`Commands`・`ImageCache`・`ConfigManager` | `catch (Exception e)` が 15 か所ほど。境界で値に変換し、提示はエントリポイントで |

## D. 文字列

なし（D-1 の日本語直書きは 2026-12-09 に lang ファイルへ移した）。

## E. 命名・構成（§4-A）

| # | 場所 | 内容 |
| --- | --- | --- |
| E-1 | パッケージ直下 | 名詞クラス（`TriggerEngine` / `OverlayManager` / `ConfigManager` …）。全面改名はしない。分割で新しく作るファイルから「名詞のパッケージ・動詞のファイル」にする |
| E-2 | 構成 | 純粋な層（`core/` など、Minecraft を import しない）と境界の層が見た目で分かれていない |
