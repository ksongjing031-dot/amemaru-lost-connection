# Phase 9 その5「決戦の通しと、公開前の確かめ」（12月12日）

Phase 0-B 13章の Phase 9 の動作確認の目安「決戦を通しで行え、負荷が目安に収まる」のうち、「決戦を通しで行え」を確かめる所です。
負荷の方は [`docs/phase9_perf.md`](phase9_perf.md)（その1）と [`docs/phase9_light.md`](phase9_light.md)（その2）。計画は
[`docs/phase9.md`](phase9.md)。

## 決戦を通す自動テスト（`FinaleRunGameTests.finaleFullRun`）

段階ごとのテスト（`FinaleGameTests`・`FinaleQuestionGameTests`・`EndingGameTests`・`CreditsGameTests` など）に加えて、出陣式の予告から
エピローグまでを1つの流れで通します。管理者のコマンドと同じ所を呼んで進めます（本隊の人がいない自動テストでは1隊で、環を順に越える）。

| 順 | 段階 | 進め方（管理者のコマンドなら） | 見ること |
| --- | --- | --- | --- |
| 1 | 段階0「出陣式」 | `finale prepare 30`・`finale start` | 予告・場面・決戦の物語の印 |
| 2 | 段階1「四つの環」 | `finale rings`・`finale clear <環>`・`finale next` | 4つの環をすべて越えると、白の侵攻へ（物語の印）。越えた環の数 |
| 3 | 段階2「白の侵攻」 | — | 白の侵攻になる |
| 4 | 段階3「問いかけ」 | `finale question`・`finale question next`（5回） | 問いの場面 → 答えの受付（答える）→ NULL の返答（答えに合う）→ 決戦の加護 → NULL との対話 |
| 5 | 段階4「最終断絶」 | `finale rebind <数>` | 物語の印。結び直しがしきい値に届くと核が現れる |
| 6 | 段階5「結び」 | `finale musubi` → 結ぶ | 合図の「1」から結べ、結ぶと核が貫かれる（物語の印） |
| 7 | エンディング | `finale ending skip`（5回） | 再起動 → 帰還 → コネリアの場面 → 光の扉 → スタッフロール。物語の印（再起動・ノア・光の扉・エピローグ・終えた）がそろう |
| 8 | エピローグ | — | 進行の「エピローグ中」になる |
| 9 | はじめに戻す | `finale ending reset`・`finale stop` | 印とエピローグが消え、決戦が「まだ」に戻る |

どの段階でも、管理者の `finale status`（決戦のようす）の行が出ることも見ます。通った段階は、ビルドのログに
`[amemaru][finale-run] passed: 出陣式 → 四つの環 → …` と出ます。

## LAN で決戦を通す手順

自動テストでは、場面の見え方・答えの画面・光の文字・ボイスチャット・25人の負荷は確かめられません。LAN で、できれば3人以上で通します。

### 準備（管理者）

1. 新しいワールド（コネリアの街）を作り、`/amemaru admin map build floor all` で塔を建てる（20階が建つまで待つ）。
2. `/amemaru admin day set 20`（20日目。20階が開く）。参加する人のレベルと装備は、`/amemaru admin level set <人> 80` と
   `/amemaru admin job kit <人>` などで整える。
3. 負荷の記録を始める：`/amemaru admin perf log on 10`。
4. 役割を決める（本隊・防衛隊・支援隊）。人が少ないときは、本隊だけでもよい（1隊で環を順に越える）。

### 通し

| 段階 | すること | 見ること |
| --- | --- | --- |
| 予告と出陣式 | `/amemaru admin finale prepare 1`（1分後） | カウントダウン → 大結晶の前の場面（ガルドの号令）→ 本隊は中枢の四つの環へ |
| 四つの環 | 投影体を削る。白の眷属の波を受ける | 右の決戦の札（環ごとの受けもち・共有HP）。環を越えると次の区切りへ。詰まったら `finale next` |
| 白の侵攻 | NULL と戦う。コネリアの人は大結晶を守る | 零化の波と障壁・零化の重なり・零の刻・大結晶の防衛の画面・補給。NULL を20%まで削ると止まる |
| 問いかけ | 答えの画面で答えを選び、ひとことを書く（閉じたら N） | 光の糸と光の文字・NULL の返答・決戦の加護・対話の台詞 |
| 最終断絶 | 断たれたら、近くの人としゃがんで結び直す | 切られている間だけ HUD が消える・結び直しの数（HPの帯の下）・しきい値で核が現れる |
| 結び | 「結べ！」で N | 3・2・1・結べ！・光が核へ |
| エンディング〜エピローグ | 見る | 再起動・帰還・コネリアの場面・光の扉・スタッフロール（自分の名前と称号）・エピローグの会話 |

### 終わったら

1. `/amemaru admin perf log off`。まとめ（1tickの平均が50ミリ秒以内か）を見て、`generated/amemaru/perf/` のファイルを送る。
2. 直してほしい所を、確かめ方の文書かプルリクエストのコメントに書く。
3. もう一度通すときは `/amemaru admin finale ending reset` と `/amemaru admin finale stop`。

## 公開前（AGAMES）の確かめの一覧

[`docs/admin_guide.md`](admin_guide.md) の「1. 公開の前の準備」に沿って：

- [ ] サーバー：Forge 1.20.1-47.4.29・Mod 4つ（このMod・GeckoLib・Curios・playerAnimator）・Java のメモリ 10〜12GB
- [ ] `server.properties`：`white-list=true`・`level-type=amemaru\:conelia_check`・`view-distance` は 10 まで
- [ ] ボイスチャットを使うなら UDP 24454 を開けた
- [ ] 街が建っている・`map build floor all` で20階まで建てた（`floor list`）
- [ ] `amemaru-server.toml`：NGワード・自動の進行（`autoDayHour`）・バックアップの間・負荷の知らせ
- [ ] `/amemaru admin perf` が緑・`perf stress 400 60 120` で 50ミリ秒以内
- [ ] `/amemaru admin backup now` → `backup list` にある
- [ ] 参加者のクライアントに同じ版の Mod 4つ（版がちがうとつながらない）
- [ ] LAN で決戦を通した（上の「LAN で決戦を通す手順」）
- [ ] 参加者に、設定の「演出の量」（重いパソコンは「少ない」）を伝えた

## 作り（ファイル）

| ファイル | 役割 |
| --- | --- |
| `gametest/FinaleRunGameTests.java` | 決戦を通す自動テスト |
