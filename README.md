# Chat Cue HUD（Fabric 26.2 / 26.3 / 26.4）

**クライアント専用・表示のみ**のMODです。チャット・タイトル・アクションバー・ボスバー・スコアボード・Tab 一覧に特定の文字（正規表現も可）が出たら、**自分の画面に**文字・画像・色・効果音を表示します。
チャット送信、コマンド送信、キー操作、移動などの**自動操作は一切しません**。遊んでいるサーバーには何も送信しません（GitHub への接続は「オンライン」の画面を開いたときだけ。下の「注意」）。

- Minecraft 26.2・26.3・26.4（版ごとに別の jar）/ Fabric Loader 0.20.1+ / Fabric API / Java 25+
- Mod Menu には任意で対応（入っていれば設定ボタンが出ます）
- 画面とコマンドの表示は英語と日本語（ゲームの言語設定に従います）
- ビルド: `./gradlew build -Pmc=26.3` → `build/libs/chatcuehud-fabric-26.3-0.4.0.jar`（`-Pmc` を省くと 26.2。版の一覧は `versions/`、版ごとに違うコードは `src/mc/<版>/`。単体テストは `./gradlew test`）
- 変更履歴: [CHANGELOG.md](CHANGELOG.md)
- ゲーム内テスト: `./gradlew runClientGameTest`。ウィンドウを出さずに実行し、スクショを `build/run/clientGameTest/screenshots/` に保存します（`-Pvisible` を付けるとウィンドウを表示、`-Plang=ja_jp` で日本語表示、`-Pmc=<版>` で版を選ぶ）

## ルールはMODに入っていません

MOD本体には既定のルールが入っていません。ルールは**プロファイル**（JSONファイル）として別に管理します。

```
.minecraft/config/chatcuehud/
  config.json            全体設定（enabled, autoReload, regexTimeLimitMs, simpleEditor, onlineConsent）
  profiles/<名前>/       プロファイル（ルールのまとまり）。フォルダ名がプロファイル名
    profile.json         ON/OFF・説明・サーバー・ルールの順番（order）
    rules/<ルール>.json  ルール1つにつき1ファイル
  converted/             1つのJSONだったプロファイルを、フォルダに変換したあとの元ファイル
  images/                表示に使うPNG
  exports/               エクスポートしたファイル
  trash/                 削除したプロファイル（30日たつと自動で完全に削除）
```

動作確認用のサンプルはこのリポジトリの [examples/profiles/sample.json](examples/profiles/sample.json) です。
`profiles/` にコピーするか、設定画面にドラッグ＆ドロップすると使えます。

- `rules/` にファイルを置けばルールが増え、消せば減ります。`name` を省くとファイル名がルール名になります。
- 判定する順番は `profile.json` の `order`（`.json` を除いたファイル名）です。書いていないファイルは最後に名前順で足します。
- 書き間違えて読めないルールは、そのファイルだけ飛ばして知らせます。残りのルールは動きます。
- `profiles/` に1つのJSONのプロファイルを置くと、自動でフォルダに変換します。共有コードとエクスポートは1つのJSONのままです。

ゲームごとのプロファイルは、みんなで増やすプロファイル集
[c0-nu/chatcuehud-profiles](https://github.com/c0-nu/chatcuehud-profiles) にあります（CC0。プルリクエストで投稿できます）。
設定画面の **オンライン** から、一覧を見て追加できます。

v0.1/v0.2（旧名 Chat Trigger、`config/chattrigger/`）の設定は、初回起動時に自動でコピーされます。以前使用中だったプロファイルだけがONになります。

## プロファイル

- それぞれ個別に **ON/OFF** できます。ONのプロファイルはすべて同時に動きます
- `servers` に `hypixel.net` などを書くと、**そのサーバーにいるときだけ**動きます（`mc.hypixel.net` も一致）。空ならどこでも動きます（シングルプレイ含む）
- プロファイル単位で**エクスポート/インポート**できます
  - エクスポート: `exports/<名前>-<日時>.json` に保存し、同時に `CUE1:…` で始まる1行の共有コードをクリップボードにコピーします
  - インポート: 共有コードかJSONをクリップボードから「貼り付け」、またはJSONファイルを設定画面にドラッグ＆ドロップします。新しいプロファイルとして追加されます（同名があれば `-2` などが付きます）
  - 読み込む前に**確認画面**が出ます。名前の変更、ルール・動くサーバーの確認、注意（チャットを隠す・書き換えるルール、壊れた・遅そうな正規表現、無い画像、鳴る音）の確認ができ、「読み込み後 ON / OFF」を選べます。注意があるときは最初から OFF です。複数のファイルは1つずつ確認します
- **オンライン**（プロファイル一覧の下）: プロファイル集の一覧を GitHub から取ってきて、追加・更新できます
  - 初めて開くときに、接続することの説明が出ます。同意したときだけ使えます（`onlineConsent`）
  - 接続するのは、この画面を開いたときと「再読み込み」を押したときだけです。自動で更新を確かめることはしません
  - 追加・更新も必ず上の確認画面を通ります。追加したプロファイルには取得元（`origin`）が記録され、エクスポートや共有コードには入りません
  - 更新では今のものをゴミ箱へ移して置き換え、ON/OFF はそのまま残ります。手元で編集していれば注意が出て、名前を変えると両方残せます

## 設定画面

**右Shift**（操作設定で変更可）、`/cue`、または Mod Menu から開けます。

1. **プロファイル一覧**: ON/OFF、出力、複製、削除（ゴミ箱へ移す）、新規作成、貼り付け、ファイルのドロップ、ゴミ箱
   - **ゴミ箱**: 削除したプロファイルを戻す・完全に削除する。30日たつと自動で完全に削除されます
2. **ルール一覧**（プロファイル名を押す）: そのプロファイルのON/OFFとサーバー設定、ルールの ✔/✘・並べ替え・位置・複製・削除・元に戻す（削除したルールをゲームを閉じるまで戻せます）
3. **ルール編集**: 「簡単設定」と「詳細設定」を下のボタンで切り替え（選んだ方を覚えます）
   - 簡単設定: 1 画面に「この文字が出たら・探し方・どこの文字・画面に出す文字・色・秒数・位置・音」だけ。
     探し方は「含む / ぴったり同じ / で始まる / で終わる」から選ぶので、正規表現を知らなくても作れます。
     詳細設定の項目を使っているルールは注意が出ますが、その値はそのまま残ります
   - 詳細設定: タブ「条件 / 詳細 / 表示 / 時間 / 見た目 / 動作」
   - 条件タブの「テスト入力」にチャットの文を貼ると、一致するかと `$1` などの中身がその場でわかります
   - 「テスト表示」で実際に画面に出せます
4. **位置調整**: ドラッグで移動。矢印キーで1px（Shift: 10px）、H でボタン表示の切替、Enter で完了。「基準: 自動」にすると、画面サイズが変わってもずれにくくなります

## ルールの項目

```jsonc
{
  "enabled": true,
  "description": "Hypixel用",
  "servers": ["hypixel.net"],
  "rules": [
    {
      "name": "wish",
      "pattern": "Your Wish healed you for [\\d,.]+ health and granted you an absorption shield with ([\\d,.]+) health",
      "match": "regex",          // regex / contains / exact / startsWith / endsWith
      "ignoreCase": true,
      "source": "all",           // all / chat / system / actionbar / title / subtitle / bossbar / scoreboard / scoreboardTitle / tabHeader / tabList / tabWhole
      "show": { "id": "wish", "text": "Wish ($1): {remaining}s", "durationMs": 120000, "progressBar": true }
    },
    { "name": "wish-ready", "match": "contains", "pattern": "Your Healer ULTIMATE Wish is now available!", "hide": ["wish"] }
  ]
}
```

| 項目 | 既定値 | 説明 |
|---|---|---|
| `pattern` / `match` / `ignoreCase` | | 何に一致させるか。`{player}` は自分の名前に置き換わる |
| `source` | `all` | 対象: チャット・システム・アクションバー・タイトル・サブタイトル・ボスバー（`all` はここまで全部）。ほかに `scoreboard`（サイドバーの各行。チームの接頭・接尾辞込み）・`scoreboardTitle`（サイドバーの題名）・`tabHeader`（Tab のヘッダー・フッターの各行）・`tabList`（Tab のプレイヤー名）・`tabWhole`（Tab 全体から一覧を作る。[下の説明](#tab-の一覧を出し続けるtabwhole)）。ボスバー・スコアボード・Tab は、新しく出たか文字が変わったときに照合します |
| `count` / `countWindowMs` | `1` / `0` | N回一致したら反応（期間内の回数だけ数える） |
| `requireVisible` / `requireHidden` | `[]` | 指定した表示IDが出ている／出ていないときだけ反応 |
| `cooldownMs` | `0` | 連続で反応しない時間 |
| `show` | なし | 表示内容（下の表） |
| `toggle` | `false` | 同じIDが表示中なら消す（同じ文字でON/OFF） |
| `hide` | `[]` | 消す表示ID。`*` で全部 |
| `sound` | なし | `{"id": "minecraft:...", "volume": 1, "pitch": 1}` |
| `chatReplace` / `chatColor` | なし | チャット欄に出る文を置き換える／色を変える（`$1` `{message}` 使用可） |
| `cancelMessage` | `false` | 一致した文をチャット欄に出さない |
| `stopProcessing` | `false` | これ以降のルールを判定しない |


### Tab の一覧を出し続ける（`tabWhole`）

`source` を `tabWhole` にすると、Tab を開いていなくても Tab 全体（ヘッダー・名前・フッター）を画面と同じ順の
1 つの文字として読み、**合った箇所ごとに 1 行**を並べた表示を出し続けます。1 人分の情報が複数の行に分かれている
Tab から、プレイヤーごとの状況を一覧にできます。

例: Hypixel SkyBlock のダンジョンで、全員の Ultimate を出す

```json
{
  "name": "ultimates",
  "source": "tabWhole",
  "pattern": "\\[\\d+\\] (?:\\[[^\\]]*\\] )?(\\w{1,16})[^\\n(]*\\((\\w+)[^\\n]*\\n[^\\n]*Ultimate: ([^\\n]+)",
  "show": { "text": "§b$1§r ($2) §e$3", "anchor": "left", "scale": 1, "background": "#80000000" }
}
```

- 行は改行（`\n`）でつながり、行頭・行末の空白と色の記号は取り除かれます。`^` と `$` は行ごとに効きます。
- 中身は約 0.25 秒ごとに更新され、合う箇所が無くなるかルールを OFF にすると消えます。最大 80 行です。
- 今の状態をそのまま映す表示なので、表示時間・回数・クールダウン・`toggle`・`hide`・`stopProcessing` は使いません。
  音は表示が出たときに 1 回だけ鳴ります。`requireVisible` / `requireHidden` は使えます。
- `{message}` は合った箇所を含む行（まるごと）になります。

### show（表示内容）

| 項目 | 既定値 | 説明 |
|---|---|---|
| `id` | ルール名 | `hide` などで指定する名前 |
| `text` | `""` | `$0`〜`$9`、`${名前}`、`{message}`、`{sender}`、`{player}`、`{remaining}`（残り秒数）、`\n` で改行 |
| `color` / `scale` / `shadow` | `#FFFFFF` / `2.0` / `true` | 色（`#RRGGBB`、`#AARRGGBB`、`gold` などの色名）・大きさ・影 |
| `anchor` / `offsetX` / `offsetY` | `center` / 0 / 0 | 位置。9か所の基準からのずらし |
| `durationMs` / `durationFromGroup` | `3000` / `-1` | 表示時間（0 = 消すまで表示）／正規表現のグループの数字を秒数として使う |
| `fadeInMs` / `fadeOutMs` / `blinkMs` | 150 / 400 / 0 | フェード・点滅 |
| `progressBar` / `progressColor` | `false` | 残り時間のバー |
| `endSound` | なし | 時間切れで消えたときの音（クールダウン明けの通知に） |
| `background` / `screenTint` | なし | 背景の箱・画面全体の色かぶせ |
| `image` / `imageWidth` / `imageHeight` | なし | `images/` 内のPNG |

## コマンド（`/cue` は `/chatcue` の短縮。どれも自分の設定を変えるだけで、サーバーには送信しません）

| コマンド | 内容 |
|---|---|
| `/cue` / `/cue list` | 設定画面 / プロファイル一覧をチャットに表示 |
| `/cue add <プロファイル> <名前> <正規表現>` | ルール追加（プロファイルが無ければ作成） |
| `/cue set <プロファイル> <名前> <項目> <値>` | 例: `/cue set hypixel wish durationMs 2m`、`none` で消去 |
| `/cue edit\|info\|enable\|disable\|duplicate\|remove\|pos <プロファイル> <名前>` | ルール操作（`pos` は引数なしでドラッグ画面、`<anchor> <x> <y>` で数値指定） |
| `/cue profile create\|enable\|disable\|copy\|rename\|delete <プロファイル>` | プロファイル操作（`delete` はゴミ箱へ移す） |
| `/cue profile trash` / `/cue profile restore <プロファイル>` | ゴミ箱を開く / ゴミ箱から戻す |
| `/cue undo` | 一番新しく削除したルールを戻す |
| `/cue profile server add\|remove <プロファイル> <アドレス>` | 動かすサーバーの指定 |
| `/cue export <プロファイル> [ルール]` | ファイル保存＋共有コード（ルール指定時はそのルールのコードのみ） |
| `/cue import [新しい名前]` | クリップボードの中身を確認画面で開く |
| `/cue test <文字列>` / `/cue hide <id>` / `/cue clear` | 動作確認・表示を消す |
| `/cue on\|off` / `/cue reload` / `/cue folder` | 全体ON/OFF・再読み込み・フォルダを開く |

操作設定には「表示をすべて消す」キーもあります（初期状態は未割り当て）。

## 注意

- 非公式の MOD です。Mojang・Microsoft・各サーバー（Hypixel など）とは関係がなく、承認も受けていません。
- クライアント MOD を使ってよいかは各サーバーが決めます。使う前に、遊ぶサーバーのルールを確認してください。
- チャットを隠す・書き換えるルールが ON のとき、その行はクライアントのメッセージとして出し直すので、
  プレイヤーチャットの署名が外れます（自分のチャット欄から通報できなくなります）。
- 他の人のプロファイルには、チャットを隠す・書き換える、音を鳴らすルールが入っていることがあります。
  確認画面に一覧が出るので、信頼できるものだけ読み込んでください。
- **通信について:** 「オンライン」の画面を開いたとき（と再読み込みのとき）だけ、GitHub（raw.githubusercontent.com）から
  一覧とプロファイルを取ってきます。送るのはダウンロードの要求だけで、GitHub には IP アドレスと MOD の名前・版が伝わります。
  チャット・ゲームの情報・設定は送りません。それ以外では通信しません。
- プロファイル集のプロファイルは、サーバーの文言に合わせて作られています。サーバーが文言を変えると反応しなくなります。

## ライセンス

- MOD のコード: [MIT](LICENSE)（無保証）
- サンプルのプロファイル（[examples/profiles/](examples/profiles/)）: [CC0 1.0](examples/profiles/LICENSE)。自由に複製・改変・再配布できます
