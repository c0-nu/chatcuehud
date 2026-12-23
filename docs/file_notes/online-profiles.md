# オンラインのプロファイル（手順 9、2026-12-09）

GitHub のプロファイル用リポジトリ（`c0-nu/chatcuehud-profiles`）から一覧を取り、ゲーム内で追加・更新する。

## 責務と置き場所

| 場所 | 責務 | 副作用 |
| --- | --- | --- |
| `catalog/`（`Entry` `Index` `ReadIndex` `WriteIndex` `ValidId` `Hash` `Fingerprint` `Installed` `InstalledOf` `Compare` `State` `BuildIndex` `Built` `Submitted` `Bundle`） | 一覧の読み書き・中身の値・手元との比較・一覧の生成（CI 用） | なし（Minecraft を import しない） |
| `online/Fetch` `Fetched` | HTTP の GET。上限サイズ・10 秒・1 本のスレッド。例外はここで値にする | あり（入口） |
| `config/Origin`、`Profile.origin` | 取得元（id・版・入れたときの中身の値）。ファイル形式の追加項目（§5-B。無ければ今まで通り） | なし |
| `gui/CatalogScreen` | 同意 → 一覧 → 取得 → `ImportScreen` へ渡す | あり（画面・通信の呼び出し） |
| `gui/ImportScreen` | `Incoming.origin` / `replaces` を受け、保存時に `origin.base` を計算。名前が `replaces` と同じなら上書き（`ConfigManager.replaceProfile`：旧はゴミ箱へ） | あり（出口） |
| `src/tool/.../CatalogTool` + `./gradlew catalogIndex` | プロファイル用リポジトリの CI が呼ぶ。`profiles/<id>/` のフォルダを `Bundle` で 1 つの JSON にまとめ、`BuildIndex` で検証し、`<id>.json` と index.json を書く | あり（ファイル） |

依存の向き: `gui` → `catalog` → `share` → `config`。`catalog` は `online` を知らない（取得したバイト列を受け取るだけ）。

## 決めごと

- 通信するのは「オンライン」画面を開いたとき・再読み込み・追加/更新のボタンだけ。最初に同意（`config.json` の `onlineConsent`）。
- 取得先は `Fetch.BASE`（固定）。`-Dchatcue.catalog=` はテスト用で、設定ファイルからは変えられない。
- ファイルの道筋は一覧の値を使わず、id から作る（`Entry.path()`）。id は `ValidId`（小文字・数字・`-`、40 文字まで）。
- 版（`version`）はファイルのバイト列の SHA-256。入れるときは一覧の値ではなく、実際に取ったファイルから計算する。
- 「手元で編集済み」は `Fingerprint`（説明・サーバー・ルール。既定値の項目は除く）が `origin.base` と違うこと。
  ON/OFF・取得元・エクスポート名は含めない。既定値を除くので、あとの版で項目が増えても値は変わらない。
- `origin` は `Decode`（ファイル・共有コードからの読み込み）・エクスポート・複製で外す。
- 更新は今のものをゴミ箱へ移してから作り直す。ON/OFF は今の値を既定にする。

- プロファイル用リポジトリで編集するのはフォルダ（2026-12-23 から）。MOD が取るのは今までどおり `profiles/<id>.json` で、
  CI が作る。取り方を変えていないので、公開済みの版からもそのまま使える。

## 変えるときの注意

- `Fingerprint` の計算を変えると、入れ済みのものがすべて「編集済み」に見える。変えるなら移行を考える。
- index.json の形を変えるなら `Index.FORMAT` を上げる（古い MOD は「更新が必要」と出して止まる）。
- `BuildIndex` の基準（画像不可・遅い正規表現不可・64KB）は、プロファイル用リポジトリの README と合わせる。
- プロファイル用リポジトリの CI はこのリポジトリを checkout して `catalogIndex` を動かす。このリポジトリが非公開の間は動かない。
