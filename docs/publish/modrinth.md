<!-- Modrinth のプロジェクト説明に貼る文。英語を先に、日本語を後に。
Summary（プロジェクト作成時の短い説明）:
Client-side, display only. Show text, images and sounds on your screen when chat, titles, boss bars, the scoreboard or the Tab list show text you choose. Never sends anything to the server.
-->

# Chat Cue HUD

**Client-side only. Display only.** When chat, titles, the action bar, boss bars, the scoreboard
or the Tab list show text you choose, Chat Cue HUD shows text, images, colors and sounds
**on your own screen**.

It never sends chat, commands, key presses or movement, and never plays the game for you.
Nothing is sent to the server.

## What it does

- **Rules**: "when this text appears, show this". Match by contains / exact / starts with / ends with,
  or regex (with captures like `$1`). Pick where to look: player chat, server messages, action bar,
  title, subtitle, boss bar, scoreboard lines or title, Tab header / footer, Tab player names.
- **Display**: text with color, size, position (drag to place), fade, blink, countdown (`{remaining}`)
  with a progress bar, background box, screen tint, PNG images, and sounds (also when a timer ends).
- **Conditions**: every Nth match, cooldown, only while another display is (not) visible.
- **Chat**: optionally hide a matched line, or rewrite / recolor it (only in your own chat window).
- **Profiles**: groups of rules you turn on and off, optionally only on certain servers.
  Export as a file or a one-line share code; importing always shows a confirmation screen first.
- **Editor**: a one-page Simple editor (no regex knowledge needed) and a Detailed editor with every
  option. Live test box shows whether a chat line matches.
- **Safety nets**: deleted profiles go to a trash (30 days), deleted rules can be undone, and every
  pattern has a time limit so a bad regex can't freeze the game.
- English and Japanese.

**No rules are built in.** Example profiles (CC0) are in the [GitHub repository](https://github.com/c0-nu/chatcuehud) under
`examples/profiles/`. Drop one onto the settings screen to use it.

Open the settings with **Right Shift**, `/cue`, or Mod Menu (optional).

## Please note

- This is an unofficial mod. It is not affiliated with or endorsed by Mojang, Microsoft, or any
  server (such as Hypixel).
- Whether client mods are allowed is decided by each server. Check the rules of the server you play
  on before using it there.
- Rules that hide or rewrite chat show the line again as a client message, so that line loses the
  player-chat signature (and can't be reported from your chat window).
- Profiles from other people can hide or rewrite your chat and play sounds. The import screen lists
  these before anything is added. Only import profiles you trust.
- Example profiles depend on the exact text a server shows; they stop working when the server
  changes its messages.
- Provided as is, without warranty (MIT License). Example profiles: CC0 1.0.

Requires: Minecraft 26.2, Fabric Loader 0.20.1+, Fabric API, Java 25+.

---

# Chat Cue HUD（日本語）

**クライアント専用・表示のみ**の MOD です。チャット・タイトル・アクションバー・ボスバー・スコアボード・
Tab 一覧に決めた文字が出たら、**自分の画面に**文字・画像・色・効果音を出します。
チャット・コマンド・キー操作・移動の送信や、自動でゲームを進めることは一切しません。サーバーには何も送りません。

## できること

- **ルール**: 「この文字が出たら、これを出す」。含む／ぴったり同じ／で始まる／で終わる、または正規表現
  （`$1` などで一部を取り出せる）。どこの文字を見るか（プレイヤーの発言・サーバーのメッセージ・
  アクションバー・タイトル・サブタイトル・ボスバー・スコアボードの行と題名・Tab のヘッダー／フッター・
  Tab のプレイヤー名）を選べます。
- **表示**: 文字の色・大きさ・位置（ドラッグで調整）・フェード・点滅・残り秒数（`{remaining}`）と
  残り時間のバー・背景・画面の色かぶせ・PNG 画像・音（時間切れのときにも鳴らせる）。
- **条件**: N 回目で反応・連続で反応しない時間・ほかの表示が出ている（いない）ときだけ。
- **チャット**: 一致した行を自分のチャット欄で隠す・書き換える・色を変える（任意）。
- **プロファイル**: ルールのまとまり。個別に ON/OFF、サーバーを指定して動かすこともできます。
  ファイルや 1 行の共有コードで出力でき、読み込むときは必ず確認画面が出ます。
- **編集画面**: 1 画面の「簡単設定」（正規表現を知らなくても作れる）と、すべての項目を触れる「詳細設定」。
  テスト入力にチャットの文を貼ると、その場で一致するか分かります。
- **安全のための仕組み**: 削除したプロファイルはゴミ箱へ（30 日）、削除したルールは元に戻せる、
  正規表現には時間制限があり、重いパターンでゲームが止まらない。
- 英語と日本語に対応。

**ルールは MOD に入っていません。** サンプルのプロファイル（CC0）は [GitHub リポジトリ](https://github.com/c0-nu/chatcuehud)の
`examples/profiles/` にあります。設定画面にドロップすると使えます。

設定は **右 Shift**、`/cue`、または Mod Menu（任意）から開けます。

## 注意

- 非公式の MOD です。Mojang・Microsoft・各サーバー（Hypixel など）とは関係がなく、承認も受けていません。
- クライアント MOD を使ってよいかは各サーバーが決めます。使う前に、遊ぶサーバーのルールを確認してください。
- チャットを隠す・書き換えるルールが ON のとき、その行はクライアントのメッセージとして出し直すので、
  プレイヤーチャットの署名が外れます（自分のチャット欄から通報できなくなります）。
- 他の人のプロファイルには、チャットを隠す・書き換える、音を鳴らすルールが入っていることがあります。
  確認画面に一覧が出るので、信頼できるものだけ読み込んでください。
- サンプルのプロファイルはサーバーの文言に合わせて作っています。サーバーが文言を変えると反応しなくなります。
- 無保証です（MIT ライセンス）。サンプルのプロファイルは CC0 1.0 です。

動作環境: Minecraft 26.2、Fabric Loader 0.20.1 以上、Fabric API、Java 25 以上。
