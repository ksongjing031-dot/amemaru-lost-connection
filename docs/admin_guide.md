# 運営の手引き（12月12日。Phase 9 その4）

25人で20日間遊ぶサーバーを、管理者（権限レベル2以上）が動かすときの手引きです。コマンドはすべて `/amemaru admin …` で、
ゲームの中で `/amemaru admin help` を打つと、分類ごとの一覧が出ます（名前を押すと使い方）。決まりの細かい所は、各 Phase の
文書（`docs/phase*.md`）にあります。この手引きの中の数値の目安は【補完】です。

## 1. 公開の前の準備

### サーバーと Mod

| もの | 中身 |
| --- | --- |
| Minecraft と Forge | 1.20.1・Forge 47.4.29 |
| Mod（サーバーと全員のクライアントに同じもの） | このMod（`amemaru-<版>.jar`）・GeckoLib 4.8.4・Curios 5.14.1+1.20.1・playerAnimator 1.0.2-rc1+1.20。CI の成果物（Actions の `build/dist`）に4つそろっている。版がちがうクライアントはつながらない（通信の番号） |
| ボイスチャット（使うとき） | Simple Voice Chat。UDP の 24454 番を開ける（開けられないときは、その Mod の設定で port を -1） |
| Java のメモリ | `-Xms10G -Xmx10G`（11章の10〜12GBの下。少なくとも6GB）。12月12日の記録では、1人で最大1.2GB、たくさんの区画を読み込んだとき3.0GB。25人の LAN や本番の前の確かめで `/amemaru admin perf log` の「メモリ」の最大を見て、その1.5倍ほどに決め直す（12GBを超えない。[`docs/phase9_light2.md`](phase9_light2.md)） |
| `server.properties` | `white-list=true`（参加者だけ入れる。11章のおすすめ）・`level-type=amemaru\:conelia_check`（新しいワールドを「コネリアの街」で作ると、はじめに街が建つ）・`view-distance=10` まで（重いときは 8）・`simulation-distance=8` |
| LAN で開くとき | 開く人の描画距離が、つながる全員の読み込み距離になる。描画距離は12まで・シミュレーション距離は8までにする（32だと1人でも5,000チャンクほど読み込む） |

### はじめて開いたときにすること

1. **街**：新しいワールド（`level-type` が「コネリアの街」）なら、はじめに開いたときに街が建っています（中央広場の真ん中が (0, 64, 0)）。
   建っていなければ `/amemaru admin city build`。続けて城壁の外（門の外へ続く道・森と山・湖・昔の人の跡）も、数十秒かけて少しずつ
   建ちます（12月15日）。前から遊んでいるワールドには `/amemaru admin city outskirts` で建てます（`status` で進み具合。
   [`docs/phase9_outskirts.md`](phase9_outskirts.md)）。
2. **塔の階**：`/amemaru admin map build floor all`。1〜20階を1つずつ順に建てます（区画を読み込みながらなので、数分かかります。
   20階はいちばん大きい）。終わると「建て終えました」。`/amemaru admin floor list` で、どの階も「建てた」になっているかを確かめます。
   途中で止めたいときは `map build floor all stop`、建てていない階だけは `map build floor all missing`。
   （12月12日から、1つの階も何tickかに分けて少しずつ建てるので、建てている間もサーバーは止まりません。建てている途中の階へは行けません。）
3. **設定**：ワールドのフォルダの `serverconfig/amemaru-server.toml` を見直します（下の表）。変えたらサーバーを立ち上げ直します。
4. **NGワード**：`[market]` の `ngWords` に、伏せたい言葉を入れます（初めは空）。寄せ書き・決戦の答えのひとこと・露店の店名・
   パーティの募集で、＊に伏せます。
5. **確かめ**：`/amemaru admin perf` で1tickの平均が緑（25ミリ秒まで）か。人の少ない時に `/amemaru admin perf stress 400 60 120` で、
   100人分でも 50ミリ秒に収まるか（[`docs/phase9_perf.md`](phase9_perf.md)）。

### 見直す設定（`amemaru-server.toml`）

| 区分 | 設定 | 初期値 | 中身 |
| --- | --- | --- | --- |
| `[progress]` | `autoDayHour` | -1（オフ） | 毎日この時刻（0〜23時）に、進行日を1日進める。手で進めるならオフのまま |
| `[progress]` | `autoBlessing`・`autoBlessingDays` | オフ・2 | 開いてから決まった日数たっても倒されていない階の「結晶の加護」を、日が変わるときに一段上げる |
| `[progress]` | `eventDays` | 20 | イベント期間（はじめて進行日を決めた時から何日後を終わりの予定にするか） |
| `[progress]` | `backupHours`・`backupKeep` | 6・20 | バックアップを取る間（時間）と、残す数 |
| `[performance]` | `maxTowerEnemies` | 300 | 塔の敵の総数の上限（重いときに下げる） |
| `[performance]` | `perfWarnMs` | 50 | 直近5秒の1tickの平均がこれを超えたら、オンラインの管理者に知らせる |
| `[performance]` | `perfAutoLogSeconds` | 60 | この秒ごとに `generated/amemaru/perf/auto-<日付>.csv` に負荷を1行書く |
| `[difficulty]` | `enemyHpMultiplier`・`fieldEnemyHpMultiplier`・`enemyAttackMultiplier` | 1.0・0.7・1.0 | 敵のHP（雑魚はさらに0.7倍）と攻撃の倍率。全体が強すぎる・弱すぎるときに |
| `[difficulty]` | `bossHpMultiplier` | 1.15 | ボスのHPに、さらにかける倍率（12月12日。各階のボス・19階の四門の番人・20階の投影体と NULL の共有HP。次のボス戦から） |
| `[market]` | `ngWords`・`priceMinPercent`・`priceMaxPercent` | 空・50・200 | NGワードと、フリマの値段の幅（相場の%） |

## 2. 20日間の流れ

進行日 N 日目に、塔の N 階が開きます（`data/amemaru/amemaru/progression/days.json`）。進行日は管理者が進めます。

| すること | コマンド |
| --- | --- |
| 次の日へ（その日の階が開き、街が変わる。先にバックアップを取る） | `day next`（予告つき：`day next in <分>`）。時刻で自動にするなら `autoDayHour` |
| 日を決める・見る | `day set <日>`・`day info` |
| 予告とカウントダウン | `announce <分> <文>`（予告の一覧と取り消し：`schedule list`・`schedule cancel`） |
| 階を個別に開く・閉じる | `floor unlock <階> [in <分>]`・`floor lock <階>`・`floor status <階>` |
| 倒されない階を少し楽に | `blessing up <階>`（ボスへの与ダメージ +5%、最大 +20%） |

### 日ごとの催し（管理者が始める）

| 日 | 催し | コマンド |
| --- | --- | --- |
| 9日目・14日目・18日目の夜 | 街の襲撃（白霧の夜・灰霧の夜・白き前触れの夜。15分） | `event start town_raid`（その日に合う回）。ようす：`raid status`。取りやめ：`raid stop` |
| 19日目 | 前夜祭「結びの夜」 | `event start festival` → 記念撮影 `festival photo`・ガルドの演説 `festival speech`・共同事業の締め切り `festival deadline` → `event stop festival` |
| 20日目 | 最終決戦（下の「3. 決戦の日」） | `finale prepare` |
| いつでも | 釣り大会・カジノナイト | `event start fishing_tournament [分]`・`event start casino_night`（`event list` で一覧） |

### 毎日の見回り

1. `/amemaru admin perf`：1tickの平均が緑か。黄や赤が続くなら `perf top` で重い所を見て、`perf log on` で記録を取る。
2. `/amemaru admin backup list`：新しいバックアップがあるか（6時間ごと・日を進めたとき）。
3. `/amemaru admin economy`：通貨の総量と、その日の発行・回収（急に増えていないか）。`market` で出品と相場の変動。
4. `/amemaru admin log`：管理者の操作の記録。
5. `/amemaru admin floor list`：開いた階と、初撃破。何日も倒されない階は `blessing up <階>` を考える。

## 3. 決戦の日（20日目）

1. **朝**：`day next`（または `day set 20`）。20階が開き、街の人が決戦の持ち場の話をします。
2. **予告**：`finale prepare 30`（30分後に出陣式。0 ならすぐ）。全員の画面にカウントダウン。
3. **出陣式**：時間になると大結晶の前で場面（ガルドの号令）。終わると段階1「四つの環」（本隊は中枢の四つの環、防衛隊はコネリア、
   支援隊は工房・教会・料理屋）。
4. **段階2「白の侵攻」**：環を越えると NULL が降臨し、コネリアで「大結晶の防衛」が始まります（自動）。
5. **段階3「問いかけ」→ NULL との対話 → 段階4「最終断絶」→ 段階5「結び」**：場面と答えの画面が順に進みます。
6. **エンディング → スタッフロール → エピローグ**：結びのあと自動で流れ、エピローグの街になります。

どの段階でも `finale status` でようすが見られ、決戦のコマンドの返事には「次：」として次に打つコマンドが出ます。

| 詰まったとき | コマンド |
| --- | --- |
| 環が越えられない・区切りを進めたい | `finale next`・`finale clear <環>`（環は `sever`・`oblivion`・`silence`・`null`） |
| 白の侵攻・問いかけ・最終断絶・結びへ進めたい | `finale invasion`・`finale question`（`finale question next` で段取りを進める）・`finale severance`・`finale core`・`finale musubi` |
| エンディングを今すぐ・次の段取りへ | `finale ending`・`finale ending skip` |
| 不適切な答えのひとこと | `finale answers` で見て、`finale hide <人>` |
| はじめからやり直す | `finale stop`（NULL・白の軍勢・補給の箱を片づけ、防衛を取りやめる） |
| エピローグを手で始める・終える | `epilogue start`・`epilogue end`（どちらも先にバックアップ） |

くわしくは [`docs/phase8_finale.md`](phase8_finale.md) の「管理者のコマンド」と、確かめ方の文書（Claude のドキュメント）の20階の表。

**2回目からの最終決戦（12月14日）**：1回目の決戦とエンディング（スタッフロールまで）が終わったあとは、管理者のコマンドはいりません。
プレイヤーがガルドに話して呼びかけ（1分後か5分後に出陣）、加わった人だけで、エンディングまでくり返します（エンディングとスタッフロールは
Esc でとばせる）。称号とユニーク装備は、はじめて加わった人だけ。止めたいときは `finale stop`（1回目の決戦の印は残る）、使わせたくない
ときは設定 `progress.finaleRematch = false`。くわしくは [`docs/phase9_rematch.md`](phase9_rematch.md)。

## 4. 困ったとき

| こと | すること |
| --- | --- |
| サーバーが重い（管理者に「⚠ サーバーが重くなっています」が届いた） | `perf`・`perf top` で重い所を見る。`perf log on 10` で記録を取り、`generated/amemaru/perf/` のファイルを開発へ送る。すぐ軽くするなら `maxTowerEnemies` を下げる・重い人に「演出の量：少ない」（Mod の設定）をすすめる |
| 塔の中で動けない・出られない | `floor return <人>`（塔の門へ戻す）・`floor tp <階> [場所] [人]` |
| 倒れたまま起きない | `down <人> revive`（すぐ起こす）・`down <人> church`（教会へ） |
| ボスがいない・おかしい | `boss respawn <階>` |
| 物語が進まない | `story status`・`flag list` で見て、`story trigger <イベント>`・`flag add <フラグ>` |
| 所持金・CP・称号の訂正 | `money <人> give|take|set <額>`・`connection player <人>`・`title grant|revoke <人> <称号>` |
| ユニーク装備が消えた | `unique status` で台帳を見て、`unique restore <ユニーク> <人>`（新しい番号で作り直す） |
| 相場がおかしい・不正な出品 | `market factors`（相場の変動）・`market price <品> [倍率]`（品ごとに見る・直す）・`market listings <名前>` → `market remove <番号>` |
| 不適切な寄せ書き | `board list` → `board hide <名前>` |
| 倉庫の中身が消えた | `storage list <名前>` で見る。戻すときはバックアップから（下の「5. バックアップ」。倉庫は `data/amemaru_storage.dat`） |
| まだ公開していない会話を確かめたい | `testmode on`（自分だけ。見るだけ） |
| データをまとめてやり直す | `reset <対象>`（`progress`・`story`・`connection`・`ending`・`period`）。何が消えるかが出るので、60秒のうちに `reset <対象> confirm`（先にバックアップを取る） |

## 5. バックアップ

- 自動：6時間ごと（`backupHours`）・サーバーを止めたとき・日を進めたとき・`reset` の前・`epilogue start`・`epilogue end` の前。
  `backup now` で今すぐ、`backup list` で一覧。
- 写すもの：このModのデータ（`amemaru_*.dat`。進行・物語・台帳・相場・倉庫など）と、プレイヤーのデータ（`playerdata`）。地形は写さない。
- 写す先：ワールドの `amemaru_backups/<日時>_<わけ>/`（もとと同じ並び）。残すのは新しいものから20（`backupKeep`）。
- 戻し方：サーバーを止めて、戻したいバックアップのフォルダの中身を、ワールドのフォルダに写し戻す（同じ並びなので、上書きでよい）。
  一部だけ戻すとき（例：倉庫だけ）は、そのデータのファイルだけを写す。

## 6. 記録とファイル（ワールドのフォルダの中）

| ファイル | 中身 |
| --- | --- |
| `amemaru_admin.log` | 管理者の操作の記録（日時・だれ・何を）。`/amemaru admin log` |
| `amemaru_backups/` | バックアップ |
| `generated/amemaru/perf/` | 負荷の記録（`perf-<日時>.csv` と `.txt`、毎分の `auto-<日付>.csv`） |
| `generated/amemaru/city/edits/` | クリエイティブで直した街の書き出し（`city export`） |
| `serverconfig/amemaru-server.toml` | サーバーの設定 |

## 7. コマンドの一覧

`/amemaru admin help` で分類ごとに、`/amemaru admin help <名前>` で使い方が出ます。分類と主なコマンド：

| 分類 | コマンド |
| --- | --- |
| 進行 | `day`・`floor`・`announce`・`schedule`・`blessing`・`map`・`epilogue` |
| 決戦 | `finale` |
| 催し | `event`・`raid`・`fishing`・`casino`・`festival`・`bell`・`board`・`project`・`donation` |
| 物語 | `story`・`flag`・`npc`・`quest`・`record`・`bond`・`chronicle` |
| プレイヤー | `level`・`job`・`skill`・`money`・`title`・`unique`・`connection`・`down`・`church`・`party`・`gacha`・`gear`・`accessory`・`production`・`fruit`・`adventure`・`duel`・`commission` |
| 経済 | `economy`・`market`・`storage`・`shop` |
| 塔と敵 | `boss`・`enemy`・`route`・`solo`・`pillars`・`chests`・`dummy` |
| 街 | `city` |
| 管理 | `backup`・`reset`・`log`・`testmode`・`perf`・`help` |
| 確認 | `debug` |
