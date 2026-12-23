# Changelog / 変更履歴

## 0.5.0 (Minecraft 26.2 / 26.3 / 26.4, Fabric)

### English

- New source `tabWhole`: reads the whole Tab list as one text and keeps a live list on screen, one line
  per match. Useful when one player's info is spread over several Tab rows (e.g. everyone's ultimate).
- Profiles are now folders: `profiles/<name>/profile.json` plus one file per rule in `rules/`. Add a rule by
  dropping in a file; a broken file only disables that rule. Single-file profiles are converted
  automatically (the originals go to `converted/`). Share codes and exports are still one JSON.
  Going back to 0.4.0 needs the files from `converted/`.

### 日本語

- 新しい対象 `tabWhole`: Tab 全体を 1 つの文字として読み、合った箇所ごとに 1 行の一覧を出し続けます。
  1 人分の情報が Tab の複数の行に分かれているとき（全員の Ultimate など）に使えます。
- プロファイルをフォルダにしました: `profiles/<名前>/profile.json` と、ルールごとの `rules/<ルール>.json`。
  ファイルを置くだけでルールを足せ、書き間違えても止まるのはそのルールだけです。1 つの JSON だったものは自動で
  変換します（元のファイルは `converted/`）。共有コードとエクスポートは 1 つの JSON のままです。
  0.4.0 に戻すときは `converted/` のファイルが必要です。

## 0.4.0 (Minecraft 26.2 / 26.3 / 26.4, Fabric)

### English

**New**
- Minecraft 26.3 and 26.4 support (one jar per Minecraft version).
- Online profiles: browse the shared collection on GitHub (c0-nu/chatcuehud-profiles) and add or
  update profiles from the game. It asks before the first connection, connects only when you open
  the screen or press Reload, and every profile goes through the import check. Updates replace the
  old profile (moved to the trash) and keep its ON/OFF; if you edited it, you can keep both.
  New `config.json` field `onlineConsent`, new profile field `origin` (not exported).
- Simple / Detailed rule editor. Simple is one page: "when this text appears", how to look for it,
  where, the text to show, color, seconds, position and sound. You pick "contains / is exactly /
  starts with / ends with" in words, so no regex knowledge is needed. Switch with the button at the
  bottom; the editor remembers your choice. Values from the detailed settings are kept.
- New sources: scoreboard lines (as shown, with team prefix/suffix), scoreboard title, Tab header /
  footer lines, Tab player names. They are checked when a line appears or its text changes.
  `all` still means chat, titles, action bar and boss bars only, so existing rules behave as before.
- Confirmation screen before importing (paste, file drop, `/cue import`): rename, see the rules and
  servers, warnings (rules that hide or rewrite chat, broken or slow regex, missing images, sounds),
  and choose whether the profile starts ON.
- Trash for deleted profiles (restore or delete for good; emptied automatically after 30 days)
  and undo for deleted rules (the last 20, until the game closes). `/cue profile trash`,
  `/cue profile restore`, `/cue undo`.
- English UI. Screens and command messages follow the game language (English / Japanese).

**Changed**
- Rule matching runs on a background thread with a time limit per rule (`regexTimeLimitMs`,
  default 1000 ms). A rule that runs too long is stopped until the next reload. Timers still
  count from when the message arrived.
- New `config.json` field: `simpleEditor` (default `true`).

### 日本語

**追加**
- Minecraft 26.3・26.4 に対応（Minecraft の版ごとに別の jar）。
- オンラインのプロファイル: GitHub のプロファイル集（c0-nu/chatcuehud-profiles）を見て、ゲーム内から追加・更新。
  最初の接続の前に確認が出て、接続するのは画面を開いたときと「再読み込み」のときだけ。どれも読み込み確認を通ります。
  更新は今のものをゴミ箱へ移して置き換え、ON/OFF は残ります。手元で編集していれば両方残すこともできます。
  `config.json` に `onlineConsent`、プロファイルに `origin`（エクスポートには入らない）を追加。
- ルール編集に「簡単設定／詳細設定」。簡単設定は 1 画面で「この文字が出たら・探し方・どこの文字・
  画面に出す文字・色・秒数・位置・音」だけ。探し方は「含む／ぴったり同じ／で始まる／で終わる」から
  選ぶので、正規表現を知らなくても作れます。下のボタンで切り替え、選んだ方を覚えます。詳細設定の値は残ります。
- 新しい対象: スコアボードの各行（チームの接頭・接尾辞込み）・スコアボードの題名・Tab のヘッダー／
  フッターの各行・Tab のプレイヤー名。新しく出たか文字が変わったときに照合します。
  `all` は今までどおりチャット・タイトル・アクションバー・ボスバーだけなので、今のルールの動きは変わりません。
- 読み込み（貼り付け・ドロップ・`/cue import`）の前に確認画面。名前の変更、ルールとサーバーの確認、
  注意（チャットを隠す・書き換えるルール、壊れた・遅そうな正規表現、無い画像、音）、読み込み後に ON にするかを選べます。
- 削除したプロファイルはゴミ箱へ（戻す／完全に削除。30 日で自動的に完全削除）。
  削除したルールは元に戻せます（新しい順に 20 件、ゲームを閉じるまで）。
  `/cue profile trash`・`/cue profile restore`・`/cue undo`。
- 英語の画面。画面とコマンドの表示はゲームの言語設定（英語／日本語）に従います。

**変更**
- 一致の判定を別スレッドで行い、ルールごとに時間制限を付けました（`regexTimeLimitMs`、既定 1000 ミリ秒）。
  制限を超えたルールは次の再読み込みまで止まります。時間は今までどおりメッセージを受け取った時刻から数えます。
- `config.json` に `simpleEditor`（既定 `true`）を追加。

## 0.3.0 and earlier / 0.3.0 以前

- 0.3.0: Renamed to Chat Cue HUD (`config/chatcuehud/`). Several profiles can be ON at once.
  Settings from the old name Chat Trigger (`config/chattrigger/`) are copied on first start.
  名前を Chat Cue HUD に変更。複数のプロファイルを同時に ON にできるように。旧名 Chat Trigger の設定は初回起動時にコピー。
- 0.2: Profiles, with one active profile. / プロファイル（使用中は 1 つ）。
- 0.1: Rules in `config.json`. / ルールは `config.json` に保存。
