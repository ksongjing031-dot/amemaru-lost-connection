# Phase 9 その4「管理者機能の仕上げ」（12月12日）

Phase 0-B 10章（管理者機能）と11章（不正対策）を、いまの作りとくらべて点検し、足りない所を足しました。運営のときに読む手引きは
[`docs/admin_guide.md`](admin_guide.md) です。計画は [`docs/phase9.md`](phase9.md)。コマンドの名前と表示は【補完】です。

## 足したもの

| もの | 中身 |
| --- | --- |
| `/amemaru admin help` | 管理者のコマンド61を、分類（進行・決戦・催し・物語・プレイヤー・経済・塔と敵・街・管理・確認）ごとに並べる。名前を押すと `help <名前>` が入り、名前に重ねると1行の説明が出る |
| `/amemaru admin help <名前>` | そのコマンドの説明と、使い方（引数の形。24行まで） |
| `/amemaru admin map build floor all` | 定義のある階（1〜20階）を、1つずつ順に建てる（前の階を建て終えてから、次の階の区画を読み込む）。`all missing` はまだ建てていない階だけ、`all stop` で止める。公開の前の準備で、20回打たなくてよい |
| `/amemaru admin market price <品> [倍率]` | 品の相場（基準価格・倍率・いまの相場・フリマに出せる値段の幅）を見る。倍率（0.25〜4）を書くと、その品の相場を変える（1 で戻す）。10章の「相場の確認と変更」の「変更」にあたる。管理者の操作の記録に残る |

管理者のコマンドを足したときは、`admin/AdminHelp.java` の表と `tools/datagen/build_admin_lang.py` の説明にも足します
（GameTest `adminHelpCoversAll` が、表にないコマンドを見つけて落ちます）。

## 10章の管理者のコマンドと、いまの作り

| 分類 | 10章のコマンド | いまの作り |
| --- | --- | --- |
| 進行 | `day next`・`day set <日>` | ある（`day next in <分>` で予告つき・`day info`） |
| 進行 | `floor unlock <階>`・`floor lock <階>` | ある（`floor unlock <階> in <分>`・`floor list`・`floor status <階>`・`floor tp <階>`） |
| 進行 | `announce <文> <分>` | ある。並びは `announce <分> <文>`（文に空白を入れられるよう、文を後ろにした） |
| 進行 | `blessing up <階>` | ある（`blessing <階>` で見る・`blessing set <階> <段>`） |
| 催し | `event start <催し>`・`event stop <催し>` | ある（釣り大会・カジノナイト・街の襲撃・前夜祭。12月21日から、生産品評会の投票 `contest`・記憶の帰還祭・転職のお披露目・エルネストの講義・大結晶前の夜も。`event list`。全員納品・品評会の出品・出し物のようすと手直しは `townevent`。[`docs/phase9_1221_events.md`](phase9_1221_events.md)） |
| 決戦 | `finale prepare`・`finale start`・`finale stage <段階>` | ある（ほかに `finale status`・`finale stop`・段階ごとの操作。返事に「次：」） |
| 決戦 | `epilogue start`・`epilogue end` | ある（`epilogue status`） |
| 物語 | `story trigger <イベント>`・`story replay <イベント>` | ある（`story list`・`story opening`・`story status` など） |
| 物語 | `flag add <フラグ>`・`flag remove <フラグ>` | ある（`flag list`） |
| プレイヤー | `level`・`money`・`cp`・`title`・`unique` | ある。`level`（決める・上げる・経験値・振り直し）・`money`（見る・決める・渡す・取る）・`title`（授与・取り消し・その場でユニーク称号を作る）・`unique`（台帳・復元＝持ち主を決めて戻す・授与）。CP はサーバー全体のもので `connection add|set|stage|reset`、人ごとは `connection player <人>`（見る）と `connection award <人> <行動>`（付与） |
| 経済 | `market`・`storage`・`economy` | ある。`market`（出品の一覧・不正な出品の取り消し・露店・相場の変動 `factors`・**品ごとの相場 `price`（今回足した）**）・`storage`（確認・容量の変更。中身の復旧はバックアップから。手引きの「困ったとき」）・`economy`（通貨の総量と毎日の発行・回収・移動） |
| 敵 | `boss respawn <階>` | ある（ほかに `boss skill`・`boss hp`・`boss easy`・`boss share`） |
| 管理 | `backup now`・`reset <対象>` | ある（`backup list`。`reset` は確認を挟み、先にバックアップ） |
| 確認 | `testmode on`・`testmode off` | ある（`testmode status`） |
| 確認 | `debug hitbox`・`debug hate` | ある（ほかに `debug status`・`debug vitals`・`debug guard`） |
| マップ | `map build <場所>`・`map export <場所>` | 塔の階は `map build floor <階>`（**`map build floor all` を今回足した**）。街は `city build`・`city export` |
| 負荷 | — | Phase 9 その1 で `perf` を足した（[`docs/phase9_perf.md`](phase9_perf.md)） |

## 11章の不正対策と、いまの作り

| 起こりうること | 11章の防ぎ方 | いまの作り |
| --- | --- | --- |
| ダメージや通貨の数値を書き換えた要求 | 数値はクライアントから受け取らない。計算はすべてサーバー | クライアントから送るもの（31種）は「何をしたいか」だけ（スキルの枠と狙い・選んだ番号・買う数・出品の値段・渡す額など）。ダメージ・回復・報酬・値段の計算はすべてサーバー。プレイヤーが決める数（出品の値段・ノットを渡す額・買う数）は、サーバーで幅と持ち金を確かめる（出品は相場の50〜200%・渡す額は所持金と1回の上限〈設定 `transferMax`〉・続けて渡すときの間〈`transferCooldownSeconds`〉） |
| スキルの連打・遠すぎる攻撃 | クールダウン・射程・視線・回数の上限をサーバーで確かめる | スキルはサーバーでクールダウン・MP・詠唱中かを見る。狙いはサーバーで射程（＋2〜4ブロックの余裕）と、敵か味方かを確かめる（`SkillTargeting`）。演出を見ている人は使えない（12月10日） |
| アイテムの増殖 | 取引・倉庫・フリマはサーバーで一つずつ順に処理する。ユニーク装備は台帳と照らし合わせる | 通信の処理はすべてサーバーの主のスレッドで順に行う（`consumerMainThread`）。ユニーク装備は台帳（`UniqueService.Ledger`）と固有の番号で照らし合わせ、台帳にない複製は見つけ次第消えて管理者に記録が届く（いる人の持ち物を5秒ごとに見る。`unique scan` で今すぐ） |
| 倉庫を二か所から開く | 「使用中」の印をつけ、同時に開けないようにする | 持ち主ごとに開いている画面を1つだけ持ち（`StorageService`）、新しく開くと前の画面は使えなくなる（`StorageMenu#stillValid`。離れすぎても閉じる） |
| 価格の操作 | フリマの価格は基準価格の50〜200%だけ。相場の急な動きは管理者に知らせる | そのとおり（設定 `[market] priceMinPercent`・`priceMaxPercent`）。相場の変動が1日の幅いっぱいに動いたら、オンラインの管理者に知らせる。**今回、管理者が相場を直す `market price` を足した** |
| 物語の文章の抜き出し | 物語の文章をクライアントのファイルに入れず、必要な分だけ送る | 会話・ストーリーイベント・古代記録の文章はデータパック（サーバーの側）にあり、話しかけたときにその人へだけ送る |
| 不適切な言葉 | 結び札・寄せ書き・決戦の自由記述・露店の店名はNGワードで伏せ、管理者が非表示にできる | 寄せ書き・決戦の答えのひとこと・露店の店名・パーティの募集は、設定のNGワード（`[market] ngWords`）を＊で伏せる。寄せ書きは `board hide` で隠せる。結び札は自由に書く欄がない（贈るだけ）ので、伏せるものがない。**NGワードの初期値は空なので、公開の前に入れる**（手引きの「公開前の準備」） |
| Modの版ずれ | プロトコル番号が違うクライアントは接続できない | そのとおり（`ModNetwork.PROTOCOL_VERSION`。いまは 9） |

## 確かめ（GameTest：`AdminFinishGameTests`）

| テスト | 見ること |
| --- | --- |
| `adminHelpCoversAll` | `/amemaru admin` の下のコマンドと、一覧の表が同じ（足りないものも、余計なものもない）。説明と分類の言葉が ja_jp.json にある。`help`・`help finale` が動き、ないコマンドでは失敗する |
| `adminBuildAllQueue` | `map build floor all` で、定義のあるすべての階が順番待ちに入り、二つ目は始められず、`stop` で空になる（CI では建てない） |
| `adminMarketPrice` | `market price` で相場を見る・倍率1.5で相場が1.5倍になり、値段の幅に入る・1で戻る（記録が消える）・ない品で失敗する |

## 作り（ファイル）

| ファイル | 役割 |
| --- | --- |
| `admin/AdminHelp.java` | `/amemaru admin help`（分類の表・一覧・使い方） |
| `tower/FloorBuild.java` | `map build floor all`（順番待ち・止める・まとめ） |
| `admin/EconomyCommands.java` | `market price` |
| `tools/datagen/build_admin_lang.py` | 言葉（`commands.amemaru.help.*`・`map.all_*`・`market.price*`） |
| `docs/admin_guide.md` | 運営の手引き |
