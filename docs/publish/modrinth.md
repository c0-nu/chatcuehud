<!-- Modrinth のプロジェクト説明に貼る文。英語を先に、日本語を後に。
Summary（プロジェクト作成時の短い説明）:
Client-side, display only. Show text, images and sounds on your screen when chat, titles, boss bars, the scoreboard or the Tab list show text you choose. Never sends anything to the server.
-->

# Chat Cue HUD

**Client-side only. Display only.** When chat, titles, the action bar, boss bars, the scoreboard
or the Tab list show text you choose, Chat Cue HUD shows text, images, colors and sounds
**on your own screen**.

It never sends chat, commands, key presses or movement, and never plays the game for you.
Nothing is sent to the game server. (The optional Online screen downloads profiles from GitHub; see below.)

## What it does

- **Rules**: "when this text appears, show this". Match by contains / exact / starts with / ends with,
  or regex (with captures like `$1`). Pick where to look: player chat, server messages, action bar,
  title, subtitle, boss bar, scoreboard lines or title, Tab header / footer, Tab player names.
- **Display**: text with color, size, position (drag to place), fade, blink, countdown (`{remaining}`)
  with a progress bar, background box, screen tint, PNG images, and sounds (also when a timer ends).
- **Live list**: read the whole Tab list and keep one line per match on screen, e.g. the status of every
  player when their info is spread over several rows.
- **Conditions**: every Nth match, cooldown, only while another display is (not) visible.
- **Chat**: optionally hide a matched line, or rewrite / recolor it (only in your own chat window).
- **Profiles**: groups of rules you turn on and off, optionally only on certain servers.
  Each profile is a folder with one JSON file per rule, easy to edit by hand.
  Export as a file or a one-line share code; importing always shows a confirmation screen first.
- **Editor**: a one-page Simple editor (no regex knowledge needed) and a Detailed editor with every
  option. Live test box shows whether a chat line matches.
- **Online profiles**: browse the shared profile collection on GitHub and add or update profiles
  from the game. Only when you open that screen, and always through the import check.
- **Safety nets**: deleted profiles go to a trash (30 days), deleted rules can be undone, and every
  pattern has a time limit so a bad regex can't freeze the game.
- English and Japanese.

**No rules are built in.** Profiles for games and servers are collected in
[chatcuehud-profiles](https://github.com/c0-nu/chatcuehud-profiles) (CC0, anyone can add one with a
pull request). Add them from **Online** in the settings, or drop a file onto the settings screen.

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
- **Network:** only when you open the **Online** screen (or press Reload), the mod downloads the
  profile list and profiles from GitHub (raw.githubusercontent.com). It asks first. Only download
  requests are sent: GitHub sees your IP address and the mod name/version. No chat, game data or
  settings are sent, and nothing is checked in the background.
- Shared profiles depend on the exact text a server shows; they stop working when the server
  changes its messages.
- Provided as is, without warranty (MIT License). Profiles: CC0 1.0.

Requires: Minecraft 26.2, 26.3 or 26.4 (download the file for your version), Fabric Loader 0.20.1+, Fabric API, Java 25+.

---

# Chat Cue HUD（日本語）

**クライアント専用・表示のみ**の MOD です。チャット・タイトル・アクションバー・ボスバー・スコアボード・
Tab 一覧に決めた文字が出たら、**自分の画面に**文字・画像・色・効果音を出します。
チャット・コマンド・キー操作・移動の送信や、自動でゲームを進めることは一切しません。遊んでいるサーバーには何も送りません（任意の「オンライン」画面だけが GitHub からプロファイルを取ってきます。下の「注意」）。

## できること

- **ルール**: 「この文字が出たら、これを出す」。含む／ぴったり同じ／で始まる／で終わる、または正規表現
  （`$1` などで一部を取り出せる）。どこの文字を見るか（プレイヤーの発言・サーバーのメッセージ・
  アクションバー・タイトル・サブタイトル・ボスバー・スコアボードの行と題名・Tab のヘッダー／フッター・
  Tab のプレイヤー名）を選べます。
- **表示**: 文字の色・大きさ・位置（ドラッグで調整）・フェード・点滅・残り秒数（`{remaining}`）と
  残り時間のバー・背景・画面の色かぶせ・PNG 画像・音（時間切れのときにも鳴らせる）。
- **一覧**: Tab 全体を読み、合った箇所ごとに 1 行を出し続けます。1 人分の情報が複数の行に分かれている Tab から、
  全員の状況を並べて見られます。
- **条件**: N 回目で反応・連続で反応しない時間・ほかの表示が出ている（いない）ときだけ。
- **チャット**: 一致した行を自分のチャット欄で隠す・書き換える・色を変える（任意）。
- **プロファイル**: ルールのまとまり。個別に ON/OFF、サーバーを指定して動かすこともできます。
  1 プロファイルが 1 フォルダ、1 ルールが 1 つの JSON なので、手でも編集しやすくなっています。
  ファイルや 1 行の共有コードで出力でき、読み込むときは必ず確認画面が出ます。
- **編集画面**: 1 画面の「簡単設定」（正規表現を知らなくても作れる）と、すべての項目を触れる「詳細設定」。
  テスト入力にチャットの文を貼ると、その場で一致するか分かります。
- **安全のための仕組み**: 削除したプロファイルはゴミ箱へ（30 日）、削除したルールは元に戻せる、
  正規表現には時間制限があり、重いパターンでゲームが止まらない。
- **オンライン**: GitHub のプロファイル集を見て、ゲーム内から追加・更新できます。接続するのはその画面を開いたときだけで、
  必ず読み込み確認の画面を通ります。
- 英語と日本語に対応。

**ルールは MOD に入っていません。** ゲームやサーバーごとのプロファイルは
[chatcuehud-profiles](https://github.com/c0-nu/chatcuehud-profiles) に集めています（CC0。誰でもプルリクエストで追加できます）。
設定の **オンライン** から追加するか、ファイルを設定画面にドロップしてください。

設定は **右 Shift**、`/cue`、または Mod Menu（任意）から開けます。

## 注意

- 非公式の MOD です。Mojang・Microsoft・各サーバー（Hypixel など）とは関係がなく、承認も受けていません。
- クライアント MOD を使ってよいかは各サーバーが決めます。使う前に、遊ぶサーバーのルールを確認してください。
- チャットを隠す・書き換えるルールが ON のとき、その行はクライアントのメッセージとして出し直すので、
  プレイヤーチャットの署名が外れます（自分のチャット欄から通報できなくなります）。
- 他の人のプロファイルには、チャットを隠す・書き換える、音を鳴らすルールが入っていることがあります。
  確認画面に一覧が出るので、信頼できるものだけ読み込んでください。
- **通信について:** 「オンライン」の画面を開いたとき（と再読み込みのとき）だけ、GitHub（raw.githubusercontent.com）から
  一覧とプロファイルを取ってきます。最初に確認が出ます。送るのはダウンロードの要求だけで、GitHub には IP アドレスと
  MOD の名前・版が伝わります。チャット・ゲームの情報・設定は送らず、裏で自動的に確認することもありません。
- プロファイル集のプロファイルはサーバーの文言に合わせて作られています。サーバーが文言を変えると反応しなくなります。
- 無保証です（MIT ライセンス）。プロファイルは CC0 1.0 です。

動作環境: Minecraft 26.2・26.3・26.4（版に合ったファイルを入れてください）、Fabric Loader 0.20.1 以上、Fabric API、Java 25 以上。
