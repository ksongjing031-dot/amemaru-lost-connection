package jp.amemaru.lostconnection.equipment;

import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/**
 * レア装備などの固有の特殊効果（Phase 0-A 20章「レア装備：固有の特殊効果つき」。例は「攻撃時に一定確率で追加ダメージ、
 * HP自動回復、特定のボスに強い など」）。種類ごとの処理は {@code GearEffects}、数値はJSON。
 *
 * <ul>
 *   <li>{@code extra_damage}：攻撃が当たると {@code chance}% の確率で、与えたダメージの {@code percent}% の追加ダメージ</li>
 *   <li>{@code execute}：HPが {@code threshold}% 以下の敵に与えるダメージ +{@code percent}%</li>
 *   <li>{@code heal_on_hit}：攻撃が当たると {@code chance}% の確率で、与えたダメージの {@code percent}% だけHPが回復する</li>
 *   <li>{@code damage_reduction}：敵から受けるダメージ −{@code percent}%</li>
 *   <li>{@code regen}：5秒ごとに、最大HPの {@code percent}% だけHPが回復する</li>
 *   <li>{@code move_speed}：移動の速さ +{@code percent}%</li>
 *   <li>{@code heal_ward}：スキルで味方を回復すると、その味方の防御 +{@code percent}%（5秒。4階のレア「祈り手の鈴」。11月24日）</li>
 *   <li>{@code ally_power}：{@code threshold} ブロック以内の味方1人ごとに、与えるダメージ +{@code percent}%（5人まで。
 *       5階のレア「守護者の核剣」など）</li>
 *   <li>{@code party_ward}：{@code threshold} ブロック以内に味方が3人以上いると、自分とその味方の、敵から受けるダメージ
 *       −{@code percent}%（5階のユニーク「第七の門鍵」）</li>
 *   <li>{@code cold_resist}：寒さ（凍え・凍結）と、遅くなる効果の時間 −{@code percent}%（6階のボスのレア「村長の毛皮」。
 *       Phase 0-A 20章「寒さと遅くなる効果を減らす」。11月25日。いくつあっても 80% まで）</li>
 *   <li>{@code double_hit}：攻撃が当たると {@code chance}% の確率で、鏡の写しがもう一度当たる（与えたダメージの {@code percent}%。
 *       7階のボスのレア「鏡氷の短剣」。Phase 0-A 20章「一定確率で攻撃が二重に当たる」。11月25日）</li>
 *   <li>{@code lost_resist}：ロスト耐性 +{@code percent}%（ロスト状態の時間が短くなる。ステータスのロスト耐性と足して 50% まで。
 *       7階の名のある魔物のレアのお守り【補完】。11月25日）</li>
 *   <li>{@code warning_ear}：ロスト状態「静寂」の間も、予兆の音が自分にだけ聞こえる（8階のボスのレア「湖主の髭弓」。Phase 0-A 20章。
 *       11月25日。働きはクライアントの {@code client.LakeSoundFilter}。{@code percent} は使わないが、100 と書く）</li>
 *   <li>{@code oath_guard}：{@code threshold} ブロック以内の味方が敵から受けるダメージの {@code percent}% を、代わりに受ける（自分の
 *       強化で軽くして受ける。9階のボスのレア「近衛の誓盾」。Phase 0-A 20章「近くの味方の被ダメージを少し肩代わり」。11月28日）</li>
 *   <li>{@code kindred_power}：{@code threshold} ブロック以内の、<b>違うパーティ</b>（またはパーティなし）の味方1人ごとに、与えるダメージ
 *       +{@code percent}%（5人まで。10階のボスのレア「女王シリーズ」の武器「記憶の絆」。10階の記憶の灯の「ひとりの記憶は凍っても、
 *       ふたりの記憶は凍らない」から【補完】。11月30日）</li>
 *   <li>{@code armor_pierce}：攻撃が当たるとき、敵の防御の {@code percent}% を無視する（いくつあっても 60% まで。11階のボスのレア
 *       「掘削の拳」。Phase 0-A 20章「拳装備：防御を一部無視」。12月1日）</li>
 *   <li>{@code heat_resist}：熱（11階から）のたまり方 −{@code percent}%（熱い所と、敵の技でたまる熱。冷えるのは変わらない。
 *       いくつあっても 80% まで。11階の名のある魔物のレアのお守り「炎呑みの喉袋」。12月1日）</li>
 *   <li>{@code record_sight}：まだ読んでいない古代記録のある所（石板・遺物・13階の記録の欠片と再構成台）が、{@code threshold} ブロックの
 *       うちで、自分にだけ青い光の柱に見える（13階のボスのレア「記録者の眼鏡」。Phase 0-A 20章「古代記録の場所が光って見える」。
 *       12月1日。働きは {@code tower.RecordSightService}。{@code percent} は使わないが、100 と書く）</li>
 *   <li>{@code key_carry}：13階のボス戦（記録管理機アーキビスト）で認証鍵を運ぶときの足の重さ −{@code percent}%（いくつあっても 100% まで。
 *       13階の名のある魔物のレアのお守り「統括機の認証札」【補完】。12月1日。働きは {@code enemy.boss.Archivist#carrySlowAmplifier}）</li>
 *   <li>{@code twin_resonance}：固有スキル「双打」。持ち主と別の味方が {@code threshold} 秒のうちに同じ敵を攻撃すると、共鳴の追撃
 *       （持ち主のその一撃の {@code percent}%）が起きる（23章のユニーク「結び打ちの剣『ふたつ名』」。12月1日。働きは
 *       {@link GearEffects#afterHit}）</li>
 *   <li>{@code shared_aim}：同じ敵を {@code threshold} 秒のうちに攻撃した、ほかの味方1人ごとに、その敵に与えるダメージ +{@code percent}%
 *       （3人まで。秒は5秒まで。14階のボスのレア「同期の弓」。Phase 0-A 20章「弓：同じ敵を狙う味方がいると攻撃+」。12月1日。
 *       働きは {@link GearEffects#outgoingMultiplier}）</li>
 *   <li>{@code seal_hold}：14階の封印盤（4つの封印と、ボスの全員同期の儀）を構えたとき、構えが続く時間 +{@code percent}%
 *       （いくつあっても 100% まで。14階の名のある魔物のレアのお守り「同じ日付の名札」【補完】。12月1日。働きは
 *       {@code tower.lab.BulkheadService#arm}・{@code enemy.boss.Chorus#armConsole}）</li>
 *   <li>{@code lost_bane}：ロストの魔物（敵の定義の {@code lost}。図鑑で白く光る敵。15階の白の眷属・ロストの軍勢など）に与えるダメージ
 *       +{@code percent}%（15階のボスのレア「断ち鋏の双剣」。Phase 0-A 20章「短剣：ロスト状態の敵に大ダメージ」。12月1日。働きは
 *       {@link GearEffects#outgoingMultiplier}）</li>
 *   <li>{@code quick_retie}：結び直しにかかる時間 −{@code percent}%（ロスト状態の結び直しと、15階の断ち切りの結び直し。ふたりのどちらかが
 *       持っていれば効く。いくつあっても 50% まで。15階のボスのレア「結び直しの外套」。Phase 0-A 20章「防具：結び直しの時間が半分」。
 *       12月1日。働きは {@code combat.CutService#retieTicks}・{@code combat.LostService#retieNeedTicks}）</li>
 *   <li>{@code retie_edge}：結び直してから {@code threshold} 秒のあいだ、与えるダメージ +{@code percent}%（ロスト状態の結び直しと、15階の
 *       断ち切りの結び直し。ひとりの結び直しも。15階のボスのレアのシリーズ「執行者シリーズ」の武器「結び手の刃」【補完】。12月1日。
 *       働きは {@link GearEffects#outgoingMultiplier}・{@link GearEffects#onRetied}）</li>
 *   <li>{@code lone_guard}：まわり {@code threshold} ブロックに味方（ほかのプレイヤー）がいないとき、受けるダメージ −{@code percent}%
 *       （いくつあっても1つ分。執行者シリーズの糸衣（胴）「孤の守り」【補完】。15階の「孤立」に抗う。12月1日。働きは
 *       {@link GearEffects#incomingMultiplier}・{@link GearEffects#loneGuard}）</li>
 *   <li>{@code slow_fall}：落ちるとき、ゆっくり落ちる（落下のダメージも受けない。しゃがんでいる間は、ふつうに落ちる。16階のボスのレア
 *       「双翼の外套」。Phase 0-A 21章「防具：落下がゆっくりになる」【補完】。12月6日。働きは {@link GearEffects#tickSlowFall}。
 *       {@code percent} は使わないが、100 と書く）</li>
 *   <li>{@code pact_window}：16階の名のある魔物「双翼の天翼長」と、ボス「天門の双翼」の対の契り（片方が墜ちてから、もう片方も倒すまでの
 *       時間）+{@code percent}%（戦っている人の中で、いちばん大きい値。いくつあっても 100% まで。16階の名のある魔物のレアのお守り
 *       「天翼長の誓い羽」【補完】。12月6日。働きは {@code enemy.boss.HeavenWing#pactTicks}・{@code enemy.sky.WingSoldier#die}・
 *       {@link GearEffects#pactWindow}）</li>
 *   <li>{@code quick_revive}：倒れた（ダウンした）仲間を起こすのにかかる時間 −{@code percent}%（しゃがんで起こすとき。いくつあっても
 *       60% まで）。{@code threshold} が 0 より大きければ、自分が起こした仲間（しゃがんで起こす・スキルの呼び戻し）は、最大HPの
 *       +{@code threshold}% 多く戻って起き上がる（いくつあっても 50% まで）。16階の祈願の★5「風見の鈴杖」【補完】。天門の双翼の
 *       「対の契り」（墜ちた片方を、もう片方が呼び戻す）を、仲間どうしに写した。12月6日。働きは
 *       {@code player.DownHandler#reviveTicks}・{@code player.DownHandler#revive}・{@code job.HealService#revive}・
 *       {@link GearEffects#quickRevive}・{@link GearEffects#reviveBonus}）</li>
 *   <li>{@code heal_haste}：スキルで味方（自分も）を回復すると、その味方の移動の速さ +{@code percent}%（4秒。いちばん大きいもの。
 *       30% まで。もっと強い足の速さの強化がかかっていれば、そちらのまま）。16階の祈願の★5「風見の鈴杖」【補完】。0-A 16階の
 *       「仲間を先へ送る」から。12月6日。働きは {@code job.HealService#healBySkill}・{@link GearEffects#healHaste}）</li>
 *   <li>{@code pair_guard}：まわり {@code threshold} ブロックに味方（ほかのプレイヤー）がいるとき、受けるダメージ −{@code percent}%
 *       （いくつあっても1つ分。いちばん大きいもの。15階の「孤の守り」{@code lone_guard} の逆）。16階の祈願の★4「比翼の指輪」【補完】。
 *       天門の双翼の「片翼では、門は守れない」から。12月6日。働きは {@link GearEffects#incomingMultiplier}・
 *       {@link GearEffects#pairGuard}）</li>
 *   <li>{@code fall_guard}：落ちたときのダメージ −{@code percent}%（いくつあっても 100% まで）。16階の祈願の★4「綿雲のお守り」
 *       【補完】。16階のボスのレア「双翼の外套」の「ゆっくり落ちる」の半分の働き（ゆっくりにはならない）。6階の寒さ・12階の熱の
 *       ように、16階の落ちる高さに抗う。12月6日。働きは {@code combat.CombatService#onPlayerDamaged}・{@link GearEffects#fallGuard}）</li>
 *   <li>{@code help_bloom}：ほかのプレイヤーと助け合う（回復・蘇生・支え〈強化・守り・清め・魔力〉・連携技・結び直し・縛めをほどく。
 *       助けても、助けられても）と、{@code threshold} 秒のあいだ、与えるダメージ +{@code percent}%（近接もスキルも。同じ効果は
 *       足し合わせる）。12月7日：17階の祈願の★5「返り花の双刃」と★4「押し花の指輪」。0-A 17階の「助け合いで咲く記憶の花」を、
 *       持ち主の刃に写した。助け合いの知らせは {@code tower.garden.GardenService#onHelp}（どの階でも。17階の水盤にふたり以上で
 *       並んでしゃがむのも）、働きは
 *       {@link GearEffects#outgoingMultiplier}・{@link GearEffects#onHelped}</li>
 *   <li>{@code oath_scar}：直前の {@code threshold} 秒に受けたダメージ（敵から受けたものと、仲間の代わりに受けたもの）が、最大HPの10%に
 *       なるごとに、与えるダメージ +{@code percent}%（5段まで。近接もスキルも）。12月7日：18階の祈願の★5「誓痕の拳」と★4「誓いの指輪」。
 *       誓いの文「我らはつながる。傷つくことを、知りながら」から、傷を受けるほど拳が重くなる。働きは {@link GearEffects#outgoingMultiplier}・
 *       {@link GearEffects#onTaken}</li>
 *   <li>{@code hush_ward}：「静寂よけ」。ロスト状態「静寂」の時間 −{@code percent}%（ロスト耐性のあとに、静寂だけにかける。合わせて
 *       90%まで。静寂の聖堂の「完全な静寂の区画」の中では途切れない）。12月7日：18階の祈願の★4「静けさの香袋」（ヒーラーの「静寂払い」
 *       〈ほどく〉とは別のもの）。働きは {@code combat.LostService#inflict}・{@link GearEffects#hushWard}</li>
 *   <li>{@code bell_echo}：固有スキル「鐘の余韻」。スキルで回復した相手のまわり（半径 {@link GearEffects#BELL_RING_RADIUS}）に、
 *       {@code threshold} 秒、光の輪ができる。輪の中のプレイヤー（味方）の受けるダメージ −{@code percent}%（いくつ重なっても、いちばん
 *       大きいものだけ）。12月7日：Phase 0-A 23章のユニーク「呼び戻しの鐘（鈴杖）」（17日目のクエスト「許しの鐘」を最初に終えた人に
 *       セレナが託す）。働きは {@code job.HealService#healBySkill}・{@link GearEffects#ringBell}・{@link GearEffects#bellGuard}</li>
 *   <li>{@code all_stats}：振り分けられるステータスのすべて（HP・MP・攻撃・魔力・防御・素早さ・会心）+{@code percent}%（いくつあっても
 *       20% まで）。12月7日：19階のボスのレア「四門の印」（Phase 0-A 21章「お守り：全ステータスが少し上がる」。+4%【補完】）。
 *       アクセサリーに付く。働きは {@code accessory.AccessoryService#onCollectStats}</li>
 *   <li>{@code mana_relay}：「循環」。スキルでMPを使うと（職業のスキルと固有スキル）、使ったMPの {@code percent}% が、
 *       {@code threshold} ブロック以内のほかのプレイヤー（味方。近い順に {@link GearEffects#RELAY_MAX} 人まで）に戻る（足りない分まで。
 *       いくつあっても {@link GearEffects#RELAY_CAP}% まで。武器がひとりでに分けるので、助け合い〈返り花〉には数えない）。12月7日：
 *       19階の祈願の★5「八路の大魔導書」と★4「結節の指輪」。0-A 19階の「光の糸を運んで暗い循環路をつなぐ。つないだ数だけ、サーバーの
 *       コネクション量が増える」から、魔法に使った光が、そばの仲間へ流れて戻る。働きは {@code job.SkillService}・
 *       {@code equipment.UniqueSkillService}・{@link GearEffects#onMpSpent}</li>
 *   <li>{@code sever_ward}：「断線よけ」。ロスト状態「断線」の時間 −{@code percent}%（ロスト耐性のあとに、断線だけにかける。合わせて
 *       90%まで）。12月7日：19階の祈願の★4「守り灯のお守り」（18階の「静寂よけ」と同じ働きを、断線に）。働きは
 *       {@code combat.LostService#inflict}・{@link GearEffects#severWard}</li>
 *   <li>{@code home_return}：「帰る場所」。1日に {@code percent} 回、パーティ全員（つながっていて、ダウン・ボス戦・物語の場面の最中でない
 *       人）が、コネリアの大結晶の前へ戻る（手に持って右クリック。着けているときは、固有スキルのキー〈固有スキルの武器を持っていない
 *       とき〉）。12月7日：Phase 0-A 23章のユニーク「おかえりのしおり」。働きは {@link UniqueGifts#homeReturn}</li>
 *   <li>{@code party_rare}：「幸運の連鎖」。本人か、32ブロック以内のパーティの仲間が着けていれば、レアドロップの確率が元の確率の
 *       +{@code percent}%（いちばん大きい1つ）。12月7日：23章のユニーク「幸運の結び目」。働きは {@link GearEffects#partyRareLuck}</li>
 *   <li>{@code far_retie}：「結び直し」。{@code threshold} ブロック先までのダウン中の味方を、しゃがんで見つめると（間に壁がない）、すぐに
 *       起こす（{@code percent} 秒に1回）。12月7日：23章のユニーク「断ち切れぬ糸巻き」。働きは {@link UniqueGifts#farRetie}</li>
 *   <li>{@code star_chart}：「星図展開」。持ち主がボス戦に加わっていると、ボスの技の溜め（予兆の出ている時間）が {@code percent} 秒
 *       長くなる＝予兆が、戦っている味方みなに {@code percent} 秒早く見える（いちばん大きい1つ。1秒まで）。12月7日：23章のユニーク
 *       「観測者のまなざし」。働きは {@link StarChart}</li>
 *   <li>{@code decipher}：「解読」。塔の石板の余白の隠し文字が読め（石板を読むと、続きが出る）、隠し部屋（2〜19階の、選ぶ宝箱の部屋）の
 *       ありかが {@code threshold} ブロックのうちで金の光の柱に見える。持ち主の {@code percent} ブロック以内にいるパーティの仲間にも
 *       見える（案内）。12月7日：23章のユニーク「古代語の眼鏡『第一頁』」。働きは {@code tower.DecipherService}</li>
 *   <li>{@code cheer}：「声援」。エモート（声援のキー）で、まわり8ブロックのほかのプレイヤーの移動の速さ +{@code percent}%
 *       （{@code threshold} 秒。もっと強い足の速さの強化がかかっていれば、そのまま。声援は10秒に1回）。12月7日：23章のユニーク
 *       「虹橋の旗」。働きは {@code social.EmoteService}</li>
 *   <li>{@code bond_keep}：15階のボス「断絶の執行者」の全断絶のあとに結び直してできた絆（臨時の強化）が続く時間 +{@code percent}%
 *       （いくつあっても 100% まで。15階の名のある魔物のレアのお守り「白鋏の糸留め」【補完】。12月1日。働きは
 *       {@code enemy.boss.Executor#onRetied}・{@link GearEffects#bondKeep}）</li>
 * </ul>
 *
 * <p>{@code source} は効く攻撃の種類（{@code any}：すべて、{@code melee}：近接攻撃だけ、{@code skill}：スキルだけ）。</p>
 */
public record SpecialEffect(Type type, double chance, double percent, double threshold, Source source) {
    public enum Type {
        EXTRA_DAMAGE("extra_damage"),
        EXECUTE("execute"),
        HEAL_ON_HIT("heal_on_hit"),
        DAMAGE_REDUCTION("damage_reduction"),
        REGEN("regen"),
        MOVE_SPEED("move_speed"),
        HEAL_WARD("heal_ward"),
        ALLY_POWER("ally_power"),
        PARTY_WARD("party_ward"),
        COLD_RESIST("cold_resist"),
        DOUBLE_HIT("double_hit"),
        LOST_RESIST("lost_resist"),
        WARNING_EAR("warning_ear"),
        OATH_GUARD("oath_guard"),
        KINDRED_POWER("kindred_power"),
        ARMOR_PIERCE("armor_pierce"),
        HEAT_RESIST("heat_resist"),
        // 12月1日：連携が決まった追撃のダメージ +%（12階のボスのレア「炉心の槌剣」。Phase 0-A 20章「連携の追撃+10%」）
        LINK_FINISHER("link_finisher"),
        // 12月1日：双つの炉の拍の幅 +%（12階のレアのお守り「鋳鉄の拍子木」）
        FORGE_RHYTHM("forge_rhythm"),
        // 12月1日：まだ読んでいない古代記録の場所が光って見える（13階のボスのレア「記録者の眼鏡」。threshold はブロック）
        RECORD_SIGHT("record_sight"),
        KEY_CARRY("key_carry"),
        // 12月1日：固有スキル「双打」（23章のユニーク「結び打ちの剣『ふたつ名』」。threshold は秒）
        TWIN_RESONANCE("twin_resonance"),
        // 12月1日：同じ敵を狙う味方1人ごとに与えるダメージ +%（14階のボスのレア「同期の弓」。threshold は秒）
        SHARED_AIM("shared_aim"),
        // 12月1日：14階の封印盤の構えが続く時間 +%（14階のレアのお守り「同じ日付の名札」）
        SEAL_HOLD("seal_hold"),
        // 12月1日：ロストの魔物に与えるダメージ +%（15階のボスのレア「断ち鋏の双剣」）
        LOST_BANE("lost_bane"),
        // 12月1日：結び直しにかかる時間 −%（15階のボスのレア「結び直しの外套」）
        QUICK_RETIE("quick_retie"),
        // 12月1日：結び直してから threshold 秒、与えるダメージ +%（執行者シリーズの武器）
        RETIE_EDGE("retie_edge"),
        // 12月1日：まわり threshold ブロックに味方がいないとき、受けるダメージ −%（執行者シリーズの糸衣）
        LONE_GUARD("lone_guard"),
        // 12月1日：全断絶のあとの絆が続く時間 +%（15階のレアのお守り「白鋏の糸留め」）
        BOND_KEEP("bond_keep"),
        // 12月6日：落ちるとき、ゆっくり落ちる（しゃがむと、ふつうに落ちる。16階のボスのレア「双翼の外套」）
        SLOW_FALL("slow_fall"),
        // 12月6日：対の契りの時間 +%（16階のレアのお守り「天翼長の誓い羽」）
        PACT_WINDOW("pact_window"),
        // 12月6日：倒れた仲間を起こす時間 −%・起こした仲間の HP +threshold%（16階の祈願の★5「風見の鈴杖」）
        QUICK_REVIVE("quick_revive"),
        // 12月6日：スキルで回復した味方の足 +%（4秒。16階の祈願の★5「風見の鈴杖」）
        HEAL_HASTE("heal_haste"),
        // 12月6日：まわり threshold ブロックに味方がいるとき、受けるダメージ −%（16階の祈願の★4「比翼の指輪」）
        PAIR_GUARD("pair_guard"),
        // 12月6日：落ちたときのダメージ −%（16階の祈願の★4「綿雲のお守り」）
        FALL_GUARD("fall_guard"),
        // 12月7日：仲間と助け合うと、threshold 秒のあいだ、与えるダメージ +%（17階の祈願の★5「返り花の双刃」と★4「押し花の指輪」）
        HELP_BLOOM("help_bloom"),
        // 12月7日：スキルで回復した相手のまわりに、threshold 秒、受けるダメージ −% の光の輪（23章のユニーク「呼び戻しの鐘」）
        BELL_ECHO("bell_echo"),
        // 12月7日：直前の threshold 秒に受けたダメージが、最大HPの10%ごとに、与えるダメージ +%（5段まで。18階の祈願の★5「誓痕の拳」と
        // ★4「誓いの指輪」）
        OATH_SCAR("oath_scar"),
        // 12月7日：ロスト状態「静寂」の時間 −%（18階の祈願の★4「静けさの香袋」）
        HUSH_WARD("hush_ward"),
        // 12月7日：振り分けられるステータスのすべて +%（19階のボスのレア「四門の印」）
        ALL_STATS("all_stats"),
        // 12月7日：スキルでMPを使うと、使ったMPの % が、threshold ブロック以内のほかのプレイヤー（4人まで）に戻る（19階の祈願の★5
        // 「八路の大魔導書」と★4「結節の指輪」）
        MANA_RELAY("mana_relay"),
        // 12月7日：ロスト状態「断線」の時間 −%（19階の祈願の★4「守り灯のお守り」）
        SEVER_WARD("sever_ward"),
        // 12月7日：パーティの仲間が、percent ブロック以内なら壁越しに輪郭で見える（ロスト状態「薄れ」「断線」でも消えない。23章の
        // ユニーク「天門の羽根」。見えるのは着けている人の画面だけ）
        PARTY_SIGHT("party_sight"),
        // 12月7日：自分のHPが threshold% を切ると、まわり8ブロックの味方のHPが、1秒ごとに最大HPの percent% ずつ回復する（23章のユニーク
        // 「誓いの残り火」の固有スキル「残り火の誓い」）
        EMBER_OATH("ember_oath"),
        // 12月7日（その19の3の4）：零位：1回の戦闘につき1回、受ける攻撃を無効にする（23章のユニーク「零の欠片「∅」」。percent は100）
        ZERO_GUARD("zero_guard"),
        // 12月7日（その19の3の5）：帰る場所：1日1回、パーティ全員でコネリアの大結晶の前へ戻れる（手に持って右クリック。着けているときは
        // 固有スキルのキー。23章のユニーク「おかえりのしおり」。percent は1日の回数）
        HOME_RETURN("home_return"),
        // 12月7日（その19の3の5）：幸運の連鎖：パーティのレアドロップの確率が、元の確率の percent% 上がる（23章のユニーク「幸運の結び目」）
        PARTY_RARE("party_rare"),
        // 12月7日（その19の3の5）：結び直し：threshold ブロック先までのダウン中の味方を、しゃがんで見つめると、すぐに起こす（percent 秒に1回。
        // 23章のユニーク「断ち切れぬ糸巻き」）
        FAR_RETIE("far_retie"),
        // 12月7日（その19の3の5）：星図展開：ボスの予兆が、戦っている味方みなに percent 秒早く見える（23章のユニーク「観測者のまなざし」）
        STAR_CHART("star_chart"),
        // 12月7日（その19の3の5）：解読：塔の隠し文字が読め、隠し部屋のありかが threshold ブロックのうちで見える。percent ブロック以内の
        // パーティの仲間にも見える（案内。23章のユニーク「古代語の眼鏡『第一頁』」）
        DECIPHER("decipher"),
        // 12月7日（その19の3の5）：声援：エモートで、まわり8ブロックの味方の移動の速さ +percent%（threshold 秒。23章のユニーク「虹橋の旗」）
        CHEER("cheer"),
        // 12月8日：分け灯：攻撃が当たると、与えたダメージの percent% だけ、threshold ブロック以内で、HPの割合がいちばん低いほかの
        // プレイヤーが回復する（20階の祈願の★5「虹環の誓剣」と★4「分け灯の指輪」）
        LAMP_SHARE("lamp_share"),
        // 12月8日：ロスト状態「届かぬ手」の時間 −%（20階の祈願の★4「手灯のお守り」）
        REACH_WARD("reach_ward"),
        // 12月14日：ギャンブラーの意地：1回の戦闘につき1回、倒れたときに、その場で HP percent% で起き上がる（カジノの景品
        // 「ギャンブラー装備」の一式の効果。{@link GambleRevive}）
        GAMBLE_REVIVE("gamble_revive");

        private final String id;

        Type(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        static Type byId(String id) {
            for (Type type : values()) {
                if (type.id.equals(id)) {
                    return type;
                }
            }
            throw new DefinitionException("特殊効果の種類「" + id + "」はありません（extra_damage・execute・heal_on_hit・"
                    + "damage_reduction・regen・move_speed・heal_ward・ally_power・party_ward・cold_resist・double_hit・lost_resist・"
                    + "warning_ear・oath_guard・kindred_power・armor_pierce・heat_resist・link_finisher・forge_rhythm・record_sight・key_carry・"
                    + "twin_resonance・shared_aim・seal_hold・lost_bane・quick_retie・retie_edge・lone_guard・bond_keep・slow_fall・pact_window・"
                    + "quick_revive・heal_haste・pair_guard・fall_guard・help_bloom・bell_echo・oath_scar・hush_ward・all_stats・"
                    + "mana_relay・sever_ward・party_sight・ember_oath のどれかにしてください）");
        }
    }

    /** 効く攻撃の種類。 */
    public enum Source {
        ANY("any"),
        MELEE("melee"),
        SKILL("skill");

        private final String id;

        Source(String id) {
            this.id = id;
        }

        static Source byId(String id) {
            for (Source source : values()) {
                if (source.id.equals(id)) {
                    return source;
                }
            }
            throw new DefinitionException("「source」は any・melee・skill のどれかにしてください（今は " + id + "）");
        }

        /** その攻撃に効くか。 */
        public boolean matches(boolean skill) {
            return this == ANY || (this == SKILL) == skill;
        }
    }

    public static SpecialEffect parse(JsonObject json, String where) {
        Type type = Type.byId(Json.string(json, "type"));
        double chance = Json.optionalDouble(json, "chance", 100.0, 0.0, 100.0);
        double percent = Json.optionalDouble(json, "percent", 0.0, 0.0, 1000.0);
        double threshold = Json.optionalDouble(json, "threshold", 0.0, 0.0, 100.0);
        Source source = Source.byId(Json.optionalString(json, "source", "any"));
        if (percent <= 0) {
            throw new DefinitionException(where + "：「percent」を0より大きくしてください");
        }
        if (type == Type.EXECUTE && threshold <= 0) {
            throw new DefinitionException(where + "：execute には「threshold」（HPの割合）が要ります");
        }
        if ((type == Type.ALLY_POWER || type == Type.PARTY_WARD || type == Type.OATH_GUARD || type == Type.KINDRED_POWER) && threshold <= 0) {
            throw new DefinitionException(where + "：" + type.id() + " には「threshold」（味方を数える距離）が要ります");
        }
        if (type == Type.RECORD_SIGHT && threshold <= 0) {
            throw new DefinitionException(where + "：record_sight には「threshold」（光って見える距離。ブロック）が要ります");
        }
        if (type == Type.TWIN_RESONANCE && threshold <= 0) {
            throw new DefinitionException(where + "：twin_resonance には「threshold」（味方の一撃と合わせる秒）が要ります");
        }
        if (type == Type.SHARED_AIM && (threshold <= 0 || threshold > 5)) {
            throw new DefinitionException(where + "：shared_aim には「threshold」（味方が同じ敵を攻撃した秒。5秒まで）が要ります");
        }
        if (type == Type.HELP_BLOOM && (threshold <= 0 || threshold > 30)) {
            throw new DefinitionException(where + "：help_bloom には「threshold」（助け合ってから効く秒。30秒まで）が要ります");
        }
        if (type == Type.OATH_SCAR && (threshold <= 0 || threshold > 30)) {
            throw new DefinitionException(where + "：oath_scar には「threshold」（受けたダメージを数える秒。30秒まで）が要ります");
        }
        if (type == Type.ALL_STATS && percent > 20) {
            throw new DefinitionException(where + "：all_stats の「percent」は20まで（全ステータスを何%上げるか）にしてください");
        }
        if (type == Type.HUSH_WARD && percent > 100) {
            throw new DefinitionException(where + "：hush_ward の「percent」は100まで（静寂の時間を何%短くするか）にしてください");
        }
        if (type == Type.SEVER_WARD && percent > 100) {
            throw new DefinitionException(where + "：sever_ward の「percent」は100まで（断線の時間を何%短くするか）にしてください");
        }
        if (type == Type.REACH_WARD && percent > 100) {
            throw new DefinitionException(where + "：reach_ward の「percent」は100まで（届かぬ手の時間を何%短くするか）にしてください");
        }
        if (type == Type.LAMP_SHARE && (threshold <= 0 || threshold > 32 || percent > 100)) {
            throw new DefinitionException(where + "：lamp_share には「threshold」（回復する人を探す距離。32ブロックまで）と、"
                    + "100までの「percent」（与えたダメージの何%だけ回復するか）が要ります");
        }
        if (type == Type.PARTY_SIGHT && percent > 256) {
            throw new DefinitionException(where + "：party_sight の「percent」は256まで（仲間の輪郭が見える距離。ブロック）にしてください");
        }
        if (type == Type.MANA_RELAY && (threshold <= 0 || threshold > 32 || percent > 100)) {
            throw new DefinitionException(where + "：mana_relay には「threshold」（MPが戻る人を数える距離。32ブロックまで）と、"
                    + "100までの「percent」（使ったMPの何%が戻るか）が要ります");
        }
        if (type == Type.BELL_ECHO && (threshold <= 0 || threshold > 30 || percent <= 0 || percent >= 100)) {
            throw new DefinitionException(where + "：bell_echo には「threshold」（輪の残る秒。30秒まで）と「percent」（1〜99）が要ります");
        }
        if (type == Type.EMBER_OATH && (threshold <= 0 || threshold >= 100 || percent > 20)) {
            throw new DefinitionException(where + "：ember_oath には「threshold」（働きはじめる自分のHPの割合。1〜99）と、20までの「percent」"
                    + "（1秒ごとに戻す、味方の最大HPの割合）が要ります");
        }
        if (type == Type.RETIE_EDGE && (threshold <= 0 || threshold > 30)) {
            throw new DefinitionException(where + "：retie_edge には「threshold」（結び直してから効く秒。30秒まで）が要ります");
        }
        if (type == Type.LONE_GUARD && threshold <= 0) {
            throw new DefinitionException(where + "：lone_guard には「threshold」（味方を数える距離）が要ります");
        }
        if (type == Type.PAIR_GUARD && threshold <= 0) {
            throw new DefinitionException(where + "：pair_guard には「threshold」（味方を数える距離）が要ります");
        }
        if (type == Type.FAR_RETIE && (threshold <= 0 || threshold > 32)) {
            throw new DefinitionException(where + "：far_retie には「threshold」（起こせる距離。32ブロックまで）と「percent」（何秒に1回か）が要ります");
        }
        if (type == Type.STAR_CHART && percent > 1) {
            throw new DefinitionException(where + "：star_chart の「percent」は1まで（予兆が何秒早く見えるか）にしてください");
        }
        if (type == Type.DECIPHER && (threshold <= 0 || threshold > 96 || percent > 32)) {
            throw new DefinitionException(where + "：decipher には「threshold」（隠し部屋が見える距離。96ブロックまで）と、32までの「percent」"
                    + "（案内できる仲間の距離）が要ります");
        }
        if (type == Type.CHEER && (threshold <= 0 || threshold > 30 || percent > 30)) {
            throw new DefinitionException(where + "：cheer には「threshold」（足が速くなる秒。30秒まで）と、30までの「percent」が要ります");
        }
        return new SpecialEffect(type, chance, percent, threshold, source);
    }

    /** 説明文の1行。 */
    public MutableComponent describe() {
        String key = "effect.amemaru." + type.id();
        if (type == Type.EXTRA_DAMAGE || type == Type.HEAL_ON_HIT || type == Type.DOUBLE_HIT) {
            return Component.translatable(key + (source == Source.ANY ? "" : "." + source.id), number(chance), number(percent));
        }
        if (type == Type.EXECUTE || type == Type.ALLY_POWER || type == Type.PARTY_WARD || type == Type.OATH_GUARD
                || type == Type.KINDRED_POWER || type == Type.RECORD_SIGHT || type == Type.TWIN_RESONANCE || type == Type.SHARED_AIM
                || type == Type.RETIE_EDGE || type == Type.LONE_GUARD || type == Type.PAIR_GUARD || type == Type.HELP_BLOOM
                || type == Type.BELL_ECHO || type == Type.OATH_SCAR || type == Type.EMBER_OATH || type == Type.FAR_RETIE
                || type == Type.DECIPHER || type == Type.CHEER) {
            return Component.translatable(key, number(threshold), number(percent));
        }
        if (type == Type.MANA_RELAY || type == Type.LAMP_SHARE) {
            // 12月7日：使ったMPの何%（percent）が、何ブロック以内（threshold）のほかのプレイヤーに戻るか。12月8日：分け灯も同じ順
            // （与えたダメージの何%〈percent〉だけ、何ブロック以内〈threshold〉のほかのプレイヤーが回復するか）
            return Component.translatable(key, number(percent), number(threshold));
        }
        if (type == Type.QUICK_REVIVE) {
            // 12月6日：起こす時間（percent）と、起こした仲間の HP（threshold。0 なら書かない）
            return threshold > 0 ? Component.translatable(key, number(percent), number(threshold))
                    : Component.translatable(key + ".time", number(percent));
        }
        return Component.translatable(key, number(percent));
    }

    private static String number(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-6) {
            return Long.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(type.ordinal());
        buf.writeFloat((float) chance);
        buf.writeFloat((float) percent);
        buf.writeFloat((float) threshold);
        buf.writeByte(source.ordinal());
    }

    public static SpecialEffect read(FriendlyByteBuf buf) {
        Type[] types = Type.values();
        Source[] sources = Source.values();
        int type = buf.readByte();
        double chance = buf.readFloat();
        double percent = buf.readFloat();
        double threshold = buf.readFloat();
        int source = buf.readByte();
        return new SpecialEffect(types[Math.max(0, Math.min(types.length - 1, type))], chance, percent, threshold,
                sources[Math.max(0, Math.min(sources.length - 1, source))]);
    }
}
