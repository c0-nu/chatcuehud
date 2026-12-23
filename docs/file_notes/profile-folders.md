# プロファイルのフォルダ形式（2026-12-23）

手元の保存だけを「フォルダ＋ルールごとの JSON」にした。共有コード・エクスポート・オンラインの一覧は 1 つの JSON のまま。

| ファイル | 責務 | 副作用 |
| --- | --- | --- |
| `folder/RuleFileNames` | ルール名 → ファイル名。名前が変わっていないルールは今のファイル名のまま | なし |
| `folder/Ordered` | `order` にあるものを先に、無いものを名前順で後ろに | なし |
| `folder/KeepPlaces` | 読めなかったファイルの順番を `order` に残す | なし |
| `folder/Head` | `profile.json` の形 | なし |
| `config/ProfileFolder` | フォルダの読み・書き・削除 | ファイル |

- 呼び出し元は `ConfigManager` だけ。`Profile.files`（JSON には出ない）が「最後に読み書きした中身」を覚え、変わったルールだけを書く。
- `Profile.files` に無いファイルは「読み込んでいないもの」。保存で上書き・削除しない。
- 1 つの JSON は読み込み時に `ConfigManager.convertSingleFiles` が変換する。`.converting` で作ってから移し、元は `converted/` へ。
- `profile.json` が読めないプロファイルはまるごと飛ばす（既定値で ON になって、別のサーバーで動き出さないように）。
- 保存の直前に外での変更が見つかったら、自動リロードの印を更新しない（次の 1 秒で読み込ませるため）。
