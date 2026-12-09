# share/（共有コード・読み込み前の確認）

2026-12-09、計画の手順 2（読み込み前の確認画面）で新設。ガイドラインに沿って書いた最初のパッケージ。

## 責務

共有コード / JSON を値にし、読み込む前に利用者へ見せる中身（ルール名・サーバー・注意）を値で返す。
**Minecraft を import しない純粋な層**（Gson と JDK だけ）。ファイルは読まない。

| ファイル | 公開する関数 | 中身 |
| --- | --- | --- |
| `Decode` | `apply(String) → Decoded` | 共有コード（CUE1: / 旧 CT1:）・プロファイル JSON・ルール配列・ルール 1 つを読む。失敗は `Decoded.Failed`（例外を外へ出さない） |
| `Encode` | `apply(Object) → String` | `Decode` の逆 |
| `Review` | `apply(Profile, Set<String> images) → Reviewed` | 注意（チャットを変える・正規表現エラー・遅そう・画像が無い・音）を集める |
| `LooksSlow` | `apply(String regex) → boolean` | 繰り返しの中の繰り返しを見つける目安。実行時の時間制限の代わりではない |
| `SuggestName` | `apply(...) → String` | 名前の候補（指定 → 出力時の名前 → ファイル名 → imported） |
| `Decoded` / `Warning` / `Reviewed` / `Incoming` | （データ） | sealed interface / record |

## 依存

- 依存先: `config.Profile` / `Rule` / `Overlay`（Gson の境界の型。読むだけで書き換えない。`Decode` が作ったばかりのものを整える以外）
- 呼び出し元: `gui.ImportScreen`（確認画面）、`gui.ReadDropped`（ドロップされたファイルを読む入口）、
  `Commands`（`/cue import` は確認画面を開くだけ）、`ConfigManager`（`toShareCode` と、テスト用の確認なし読み込み）

## 流れ

```
入口: クリップボード / ReadDropped（サイズ上限 1 MB）
  → Incoming（Decode 済み）
  → Review.apply(profile, ConfigManager.imageNames())   ← 画像一覧は境界で読んで渡す
  → ImportScreen が見せる（文言は gui/DescribeImport が lang ファイルから作る）
出口: 読み込む → ConfigManager.createProfile(name, profile, enabled)
```

## 注意

- 「読み込み後 ON」の既定は、注意のうち `Warning.risky`（チャットを変える・正規表現エラー・遅そう）が 1 つでもあれば OFF。
- `ConfigManager.importAsProfile` / `importFile` は確認なしの経路として**ゲーム内テストのためだけ**に残している。利用者の操作からは使わない。
- `LooksSlow` を変えたら `LooksSlowTest` に例を足す（見逃し・誤検知の両方）。
