# trash/ と undo/（削除の取り消し）

2026-12-09、計画の手順 4（削除の取り消し）で新設。

## 責務

- `trash/` — 削除したプロファイル（`config/chatcuehud/trash/`）の**ファイル名と期限**だけを扱う純粋な層。ファイルは読まない。
- `undo/` — 削除したルールの**履歴**（不変の値）と、元の位置へ戻した一覧を作る純粋な層。
- 状態とファイル操作は境界に置く:
  - `ConfigManager.deleteProfile` / `trashEntries` / `restoreProfile` / `purgeTrash`（ファイル I/O）
  - `DeletedRules`（ルール削除の履歴を 1 つだけ持つ。ゲームスレッド専用）

| ファイル | 公開する関数 | 中身 |
| --- | --- | --- |
| `trash/Format` | `apply(profile, Instant, ZoneId) → String` | `<名前>@<yyyyMMdd-HHmmss-SSS>`（フォルダ名）。名前に `@` は使えないので区切りが曖昧にならない |
| `trash/Parse` | `apply(fileName, ZoneId) → Optional<Entry>` | `Format` の逆。1 つの JSON だった頃の `.json` 付きも読む。形の違うファイルは無視（勝手に消さない） |
| `trash/Expired` | `apply(entries, now) → List<Entry>` | `KEEP`（30 日）を過ぎたもの |
| `trash/Entry` | （データ） | record |
| `undo/History` | `pushed` / `latest` / `without` | 新しい順、最大 20 件 |
| `undo/Reinsert` | `apply(rules, rule, index) → List<Rule>` | 元の位置（無ければ末尾）に入れた新しい一覧 |
| `undo/Deleted` | （データ） | record。`rule` は削除時の複製 |

## 依存

- 依存先: `config.Rule`（`undo/` のみ。Gson の境界の型を読むだけ）
- 呼び出し元: `ConfigManager`、`DeletedRules`、`Commands`（`/cue undo`・`/cue profile trash|restore`）、
  `gui.ProfilesScreen` / `RuleListScreen` / `TrashScreen`

## 流れ

```
プロファイル削除: profiles/<名前>/ を trash/<Format> へフォルダごと移す → PROFILES から外す
戻す:           trash/ のフォルダを読む → uniqueProfileName → profiles/ へ移す（古い .json は読んでフォルダに書く）
期限切れ:       load() の最初に Expired.apply(trashEntries(), now) を purgeTrash
ルール削除:     DeletedRules.remove → 一覧から外す → History.pushed(複製, 位置) → 保存
取り消し:       DeletedRules.restore → Reinsert.apply → History.without → 保存
```

## 注意

- trash/ は `changedOnDisk` の監視外（profiles/ だけを見る）。ゴミ箱の操作で自動リロードは起きない。
- ルールの履歴はメモリだけ。ゲームを閉じると消える（利用者に確認済み: 取り消しは削除だけ）。
- 戻すとき、同じ名前が使われていれば `-2` などを付ける（上書きしない）。
