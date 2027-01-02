package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryData;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessoryRoller;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.accessory.AccessorySlot;
import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.GearRules;
import jp.amemaru.lostconnection.equipment.GearService;
import jp.amemaru.lostconnection.equipment.GearSlot;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.item.AmemaruShieldItem;
import jp.amemaru.lostconnection.item.ItemManifest;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.loot.DropService;
import jp.amemaru.lostconnection.loot.LootItemEntity;
import jp.amemaru.lostconnection.player.AdventureData;
import jp.amemaru.lostconnection.player.GrowthDef;
import jp.amemaru.lostconnection.player.GrowthRules;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.SpeedService;
import jp.amemaru.lostconnection.player.StatType;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.workshop.ModRecipes;
import jp.amemaru.lostconnection.workshop.ProductionRules;
import jp.amemaru.lostconnection.workshop.WorkshopRecipe;
import jp.amemaru.lostconnection.workshop.WorkshopService;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Phase 3（敵・ドロップ・装備・工房・アクセサリー）の自動テスト。
 *
 * <p>数値は同梱のデータ（{@code equipment/**}・{@code accessories/**}・{@code gear_rules}・{@code accessory_rules}・
 * {@code production_rules}・{@code growth}・{@code enemies/**}・工房のレシピ）と config の初期値が前提。</p>
 *
 * <p>偽のプレイヤーはプレイヤー一覧に入らないため、「攻撃を当てた人」を一覧から探す処理（2人で倒したときの経験値の山分け・
 * 敵が狙いを選び直す処理）は、計算の部分だけをここで確かめ、実際の2人の動きはLANの2人で確かめる（後回し）。</p>
 *
 * <p>進行日を変えるテストは、同じ呼び出しの中で元に戻す（同じ回の、ほかのテストに影響させないため）。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    /** 割合は float で持つため、比べるときは少し幅を持たせる。 */
    private static final double RATIO_EPSILON = 1.0E-4;

    private EquipmentGameTests() {
    }

    // ================================================================ 定義

    /** 装備20・アクセサリー5・敵4・生産職3・工房のレシピ17が読め、アイテムと定義がそろっている。 */
    @GameTest(template = EMPTY)
    public static void phase3DefinitionsLoad(GameTestHelper helper) {
        check(helper, EquipmentDefs.loader().errors().isEmpty(), "装備の定義に問題があります：" + EquipmentDefs.loader().errors());
        check(helper, GearRules.loader().errors().isEmpty(), "装備の決まりに問題があります：" + GearRules.loader().errors());
        check(helper, AccessoryDefs.loader().errors().isEmpty(), "アクセサリーの定義に問題があります：" + AccessoryDefs.loader().errors());
        check(helper, AccessoryRules.loader().errors().isEmpty(), "アクセサリーの決まりに問題があります：" + AccessoryRules.loader().errors());
        check(helper, EnemyDefs.loader().errors().isEmpty(), "敵の定義に問題があります：" + EnemyDefs.loader().errors());
        check(helper, ProductionRules.loader().errors().isEmpty(), "生産の決まりに問題があります：" + ProductionRules.loader().errors());
        check(helper, SkillRegistry.get().problems().isEmpty(), "職業の定義に問題があります：" + SkillRegistry.get().problems());

        EquipmentDefs.Snapshot gear = EquipmentDefs.server();
        // Phase 6 その2 で、4職業の見習い・古代石の武器（8）と、古代石シリーズ（軽装）の防具（4）が増えた
        // Phase 8 その1 で、2階のボスのレア「古樹の枝杖」が増えた
        // Phase 8 その2 で、3階のボスのレア「水門の鍵盾」と、3階からの職業ごとの装備「流紋シリーズ」（6職業の防具24・武器7・盾1）が増えた
        // 11月25日：5階の守護者シリーズを防具一式に（6職業の頭・脚・足の18）と、6階のボスのレア「村長の毛皮」一式4、
        // 第2章の職業ごとの装備「霜銀シリーズ」（6職業の防具24・武器7・盾1）で132
        // 11月25日：7階のボスのレア「鏡氷の短剣」で133
        // 11月27日：祈願（ガチャ）の★5、ガチャ限のユニーク武器8本で142
        // 11月28日：9階のボスのレア「近衛の誓盾」で143
        // 11月29日：9階の祈願の★5、ガチャ限のユニーク武器「銀冠の王弓」で144
        // 11月30日：10階のボスのレア「女王シリーズ」（6職業の武器6と防具一式24）で174
        // 11月30日：階ごとの装備。1階の防具「草原シリーズ」（重鎧・法衣・軽装の12）で186、4階の「祈り石シリーズ」（32）で218、5階の「真鍮シリーズ」（32）で250、7階の「氷角シリーズ」（32）で282、8階の「静氷シリーズ」（32）で314、9階の「近衛氷シリーズ」（32）で346、10階の「オーロラ氷シリーズ」（32）で378
        // 11月30日：10階の祈願の★5、ガチャ限のユニーク武器「忘れじの鈴杖」で379
        // 12月1日：11階の「灼鋼シリーズ」（32）で411、11階のボスのレア「掘削の拳」で412、11階の祈願の★5「炉心の双刃」で413
        // 12月1日：12階の「鍛鉄シリーズ」（32）で445、12階のボスのレア「炉心の槌剣」で446、12階の祈願の★5「双炉の拳甲」で447
        // 12月1日：13階の「白磁シリーズ」（32）で479、13階のボスのレア「記録者の眼鏡」で480、13階の祈願の★5「索環の大魔導書」で481
        // 12月1日：14日目の二人打ちで打ち上がる23章のユニーク「結び打ちの剣『ふたつ名』」（6つの形）で487
        // 12月1日：14階の「蒼環シリーズ」（32）で519、14階のボスのレア「同期の弓」で520、14階の祈願の★5「同心の大剣」で521
        // 12月1日：15階の「星見シリーズ」（32）で553、15階のボスのレア「断ち鋏の双剣」「結び直しの外套」で555
        // 12月1日：15階のボスのレアのシリーズ「執行者シリーズ」（職業ごとの武器6と防具一式24）で585、15階の祈願の★5「星結びの弓」で586
        // 12月6日：16階の「天輝シリーズ」（32）で618、16階のボスのレア「双翼の外套」で619、16階の祈願の★5「風見の鈴杖」で620
        // 12月7日：17階の「露花シリーズ」（32）で652、17階のボスのレア「庭守りの剪定鋏」で653、17階の祈願の★5「返り花の双刃」で654、
        // 17日目の23章のユニーク「呼び戻しの鐘」で655
        // 12月7日：18階の「誓金シリーズ」（32）で687、18階のボスのレア「問いの法衣」で688、18階の祈願の★5「誓痕の拳」で689
        // 12月7日：19階の「光脈シリーズ」（32）で721（19階のボスのレア「四門の印」はアクセサリー）、19階の祈願の★5「八路の大魔導書」で722
        // 12月7日：23章のユニーク「誓いの残り火」（片手剣と盾）で724
        // 12月7日（その19の3の5）：23章のユニーク「観測者の眼差し」（杖）と「最初の一頁」（頭）で726
        // 12月7日：20階の「暁光シリーズ」（32）で758、20階の記念品「零の残光」（頭の見た目の装備）で759
        // 12月8日：20階の祈願の★5「虹環の誓剣」で760
        // 12月14日の2回目：カジノの景品「ギャンブラー装備」（防具一式4）で764
        // 1月2日：左手の品（戦扇・香炉・手鏡の12と、ゆかりの小物6・全員納品の記念品3）で785
        check(helper, gear.equipment().size() == 785, "装備の定義が785ではありません：" + gear.equipment().size());
        for (ItemManifest.Category category : new ItemManifest.Category[]{
                ItemManifest.Category.WEAPON, ItemManifest.Category.SHIELD, ItemManifest.Category.OFFHAND, ItemManifest.Category.ARMOR}) {
            for (RegistryObject<Item> item : ModItems.MANIFEST.category(category)) {
                check(helper, gear.get(item.get()) != null, "装備の定義がありません：" + item.getId());
            }
        }
        // Phase 5 で、1階のボスのレアのお守り「草原の角笛」が増えた
        // 11月24日：2〜5階のアクセサリー（階ごとに、作る5つと、名のある魔物が落とすレアのお守り1つ）の24が増えた
        // 11月25日：6階のアクセサリー（作る5つと、名のある魔物2体が落とすレアのお守り2つ）の7で38
        // 11月25日：7階のアクセサリー（作る5つと、名のある魔物2体が落とすレアのお守り2つ）の7で45
        // 8階のアクセサリー（作る5つと、名のある魔物2体が落とすレアのお守り2つ）の7で52
        // 11月27日：祈願（ガチャ）の★4、ガチャ限のアクセサリー（1〜8階に2つずつ）の16で68
        // 11月28日：9階のアクセサリー（作る5つと、名のある魔物2体が落とすレアのお守り2つ）の7で75
        // 11月29日：9階の祈願の★4、ガチャ限のアクセサリー（指輪とお守り）の2で77
        // 11月30日：10階のユニーク「イゼルナの雫」（22章の隠し条件）で78。10階のアクセサリー（作る5つ・レアのお守り2つ）で85。
        // 10階の祈願の★4、ガチャ限のアクセサリー（記憶灯の指輪と子守歌のお守り）の2で87
        // 12月1日：11階のアクセサリー（作る6つ〈第3章の一覧。歯車の留め具を含む〉と、名のある魔物2体が落とすレアのお守り2つ）の8で95。
        // 11階の祈願の★4、ガチャ限のアクセサリー（掘削刃の指輪と転轍のお守り）の2で97
        // 12月1日：12階のアクセサリー（作る6つと、名のある魔物2体が落とすレアのお守り2つ）の8で105。
        // 12階の祈願の★4、ガチャ限のアクセサリー（相槌の指輪と水盤のお守り）の2で107
        // 12月1日：13階のアクセサリー（作る6つと、名のある魔物2体が落とすレアのお守り2つ）の8で115。
        // 13階の祈願の★4、ガチャ限のアクセサリー（目録の指輪と保全の札）の2で117
        // 12月1日：14階のアクセサリー（作る6つと、名のある魔物2体が落とすレアのお守り2つ）の8で125。
        // 14階の祈願の★4、ガチャ限のアクセサリー（斉唱の指輪と名書きの白札）の2で127
        // 12月1日：15階のアクセサリー（作る6つと、名のある魔物2体が落とすレアのお守り2つ）の8で135。
        // 15階の祈願の★4、ガチャ限のアクセサリー（結び人の指輪とひとつ星のお守り）の2で137
        // 12月6日：16階のアクセサリー（作る6つ〈第4章の一覧〉と、名のある魔物2体が落とすレアのお守り2つ）の8で145。
        // 16階の祈願の★4、ガチャ限のアクセサリー（比翼の指輪と綿雲のお守り）の2で147
        // 12月7日：17階の祈願の★4、ガチャ限のアクセサリー（押し花の指輪と忘れな草のお守り）の2で149（17階で作るアクセサリーはない。
        // 第4章の一覧は16階の組）。18階の祈願の★4、ガチャ限のアクセサリー（誓いの指輪と静けさの香袋）の2で151（18階で作る
        // アクセサリーはない）。19階のボスのレア「四門の印」（お守り）の1で152。19階の祈願の★4、ガチャ限のアクセサリー（結節の指輪と
        // 守り灯のお守り）の2で154。19日目の23章のユニーク「天門の羽根」（留め具。ノアが渡す）の1で155。
        // 12月7日（その19の3の4）：23章のユニーク「零の欠片「∅」」（お守り。最終決戦の「結び」）の1で156。
        // 12月7日（その19の3の5）：23章のユニーク「断ち切れぬ糸巻き」（腕輪）・「おかえりのしおり」「幸運の結び目」（お守り）・
        // 「虹橋の旗」（背中の飾り。留め具の枠）の4で160
        // 12月8日：20階の祈願の★4、ガチャ限のアクセサリー（分け灯の指輪と手灯のお守り）の2で162（20階で作るアクセサリーはない）
        check(helper, AccessoryDefs.all().size() == 162, "アクセサリーの定義が162ではありません：" + AccessoryDefs.all().size());
        for (RegistryObject<Item> item : ModItems.MANIFEST.category(ItemManifest.Category.ACCESSORY)) {
            check(helper, AccessoryDefs.get(item.get()) != null, "アクセサリーの定義がありません：" + item.getId());
        }

        // Phase 5 で、1階のボス「草原の主ヴェルドホーン」が増えた
        // 11月22日：1階の西の丘の石柱の守り手「群れの長」（ツノモフの見た目を借りる別の定義）が増えた
        // Phase 8 その1：2階の雑魚4種（迷い灯・樹皮兵・ポコダケ・葉影ギツネ）と名のある魔物2体、ボス「森番の古樹オールドウォード」と、
        // その幹の「光る節」
        // Phase 8 その2：3階の雑魚4種（水門ネズミ・澱みスライムと小さな澱みスライム・水路掃除機兵・牙ナマズ）と名のある魔物3体、
        // ボス「大水門の番人ハイドラム」
        // 11月25日：6階の雑魚4種（霜狼・氷像の残響・凍て鳥・霜の欠け熊）と名のある魔物2体、ボス「村長の残響オルド」で44
        // 11月25日：7階の雑魚4種（写し身・氷角鹿・つらら蝙蝠・吹雪の精）と名のある魔物2体（白角・吹雪の大精）、
        // ボス「鏡像獣リフレクタ」と、その写し身（図鑑には載せない）で52
        // 11月28日：9階の雑魚5種（凍れる近衛兵・氷の騎兵・書架霊・霜の猟犬・忘れられた侍女）と名のある魔物2体（霜蹄の旗手・綴じ手）、
        // ボス「氷の近衛長ヴァルグリム」と、その部下の近衛（図鑑には載せない）で68
        // 11月30日：1階のボスが呼ぶ「鈴つきの若い長」（図鑑には載せない）で69
        // 11月30日（1階の道中）：できごとの「はぐれたツノモフの子」と「光を帯びた狼」（どちらも図鑑には載せない）で71
        // 11月30日（2階の道中）：「灯を運ぶ迷い灯」と、できごとの「帰り道を忘れた子ギツネ」（どちらも図鑑には載せない）で73
        // 11月30日（3階の道中）：できごとの「鍵をくわえた水門ネズミ」（図鑑には載せない）で74
        // 11月30日（4階の道中）：できごとの「かけらを抱えた結晶甲虫」（図鑑には載せない）で75
        // 11月30日（5階の道中）：できごとの「ぜんまいを抱えた修復ドローン」（図鑑には載せない）で76
        // 11月30日（6階の道中）：できごとの「記憶のかけらをくわえた凍て鳥」（図鑑には載せない）で77
        // 11月30日（7階の道中）：できごとの「鏡のかけらを抱えたつらら蝙蝠」と、白角の幻（どちらも図鑑には載せない）で79
        // 11月30日（8階の道中）：できごとの「声石を抱えた声喰い」（図鑑には載せない）で80
        // 11月30日（9階の道中）：できごとの「封蝋をくわえた霜の猟犬」と、綴じ手の呼ぶ「綴じられた頁」（どちらも図鑑には載せない）で82
        // 11月30日（10階）：雑魚3種（忘却の侍従・氷華のつぼみ・記憶喰い）と名のある魔物2体（侍従長・大食らい）、ボス「忘却の女王」と、
        // その呼ぶ侍従・できごとの「冠のかけらを抱えた記憶喰い」（どちらも図鑑には載せない）で90
        // 11月30日：街の襲撃のロストの軍勢（5）
        // 11月30日（11階）：雑魚5種（掘削ゴーレム・溶岩トカゲ・火喰いコウモリ・坑夫の残響・爆ぜ岩）と名のある魔物2体（錆鉄の掘削長・
        // 炎呑みの大コウモリ）、ボス「掘削機兵グランドボーラー」と、できごとの「灼鋼の原石をくわえた溶岩トカゲ」（図鑑には載せない）で104
        // 12月1日（12階）：雑魚5種（自動槌・溶鉄スライム・鋳型の騎士・火花の精・炉の番犬）と名のある魔物2体（鋳型の騎士長・灼牙の番犬）、
        // ボス「炉心の巨人フォージハート」と、分かれた小さな溶鉄スライム・騎士長の鋳出した騎士・できごとの「鍛鉄の地金をくわえた炉の番犬」
        // （どれも図鑑には載せない）で115
        // 12月1日（13階）：雑魚4種（警備機兵ウォーデン・失敗作・ログゴースト・浮遊観測球）と名のある魔物2体（警備統括機・融けあった
        // 失敗作）、ボス「記録管理機アーキビスト」と、統括機の集める応援の機兵・できごとの「記録の写しを抱えたログゴースト」
        // （どちらも図鑑には載せない）で124
        // 12月1日（14階）：雑魚4種（隔離兵器・同期体ユニゾン・警報ドローン・欠落の塊）と名のある魔物2体（同期体の二重唱・欠落の母塊）、
        // ボス「同期体の集合コーラス」と、応援の隔離兵器・レンズを抱えた警報ドローン・コーラスの分かれた体（どれも図鑑には載せない）で134
        // 12月1日（15階）：雑魚3種（断絶の刃・無垢の歩哨・観測装置の暴走体）と名のある魔物2体（白鋏の処刑人形・主観測機）、ボス
        // 「断絶の執行者」と、孤立の檻・星図を抱えた観測装置（どちらも図鑑には載せない）で142
        // 12月5日：レアモンスター6体（きらめくツノモフ・澱みスライム・霜狼・霜の猟犬・溶鉄スライム・欠落の塊。図鑑に載せる）で148
        // 12月6日（16階）：雑魚4種（天翼兵・雲鯨の幼体・風切りの残響・白の伝令）と名のある魔物2体（雲鯨の母・双翼の天翼長）、ボス
        // 「天門の双翼」（アルエ）と、ルエ・白銀羽を運ぶ風切りの残響（どちらも図鑑には載せない）で157
        // 12月6日（17階）：雑魚4種（庭師人形・記憶喰いの蝶・棘の残響・白い花）と名のある魔物3体（庭師頭・大翅の記憶喰い・古い棘の
        // 残響）、ボス「庭守りの人形ハナモリ」と、記憶の花びらを運ぶ蝶（図鑑には載せない）で166
        // 12月7日（18階）：雑魚4種（白の神殿騎士・誓約の石像・沈黙の司祭・光喰い）と名のある魔物3体（神殿騎士団長・沈黙の大司祭・
        // 大いなる光喰い）、ボス「問いかけの像」と、白い影・金箔をかかえた光喰い（どちらも図鑑には載せない）で176。12月7日の19階：雑魚3（環の守り手・
        // 断絶の尖兵・白の軍勢）、名のある魔物3（大いなる環の守り手・断絶の尖兵長・白の軍勢の旗手）、追跡の糸をくわえた白い影、ボスの守護領域の核と
        // 4つの門の番人で188。12月7日の20階：NULL の投影体4体・白の眷属・白の巨眷属・零の眷属で195。最終決戦の段階2：NULL・
        // コネリアを襲う白の軍勢の兵と大旗手で198
        check(helper, EnemyDefs.all().size() == 198, "敵の定義が198ではありません：" + EnemyDefs.all().keySet());
        EnemyDef alpha = EnemyDefs.get(AmemaruMod.id("tsunomofu_alpha"));
        check(helper, alpha != null && AmemaruMod.id("tsunomofu").equals(alpha.entity()) && alpha.behavior().getOrDefault("scale", 1.0) > 1.0,
                "群れの長が、ツノモフの見た目を借りる大きな個体になっていません");
        for (EntityType<?> type : List.<EntityType<?>>of(ModEntities.TSUNOMOFU.get(), ModEntities.ISHIKURE_SOLDIER.get(),
                ModEntities.CRYSTAL_BEE.get(), ModEntities.KAKEKIBA_WOLF.get(), ModEntities.MAYOI_BI.get(), ModEntities.JUHIHEI.get(),
                ModEntities.POKODAKE.get(), ModEntities.HAKAGE_KITSUNE.get(), ModEntities.OLD_WARD.get())) {
            EnemyDef def = EnemyDefs.forType(type);
            check(helper, def != null, "敵の定義がありません：" + ForgeRegistries.ENTITY_TYPES.getKey(type));
            check(helper, def.lootTable() != null, def.id() + " にドロップ表がありません");
            for (EnemyDef.RareDrop rare : def.rare()) {
                check(helper, ForgeRegistries.ITEMS.containsKey(rare.item()), def.id() + " のレアドロップの品がありません：" + rare.item());
            }
        }

        // 生産職：武器職人・防具職人・装飾師。戦闘職の一覧には入らない
        String[][] expected = {{"weapon", "weaponsmith"}, {"armor", "armorsmith"}, {"accessory", "jeweler"}};
        check(helper, SkillRegistry.get().productionJobs().size() == 3,
                "生産職が3つではありません：" + SkillRegistry.get().productionJobs().size());
        for (String[] pair : expected) {
            JobDef job = WorkshopService.jobFor(WorkshopType.byId(pair[0]));
            check(helper, job != null && job.id().equals(id(pair[1])), pair[0] + " の工房の生産職が " + pair[1] + " ではありません");
            check(helper, SkillRegistry.get().jobs().stream().noneMatch(combat -> combat.id().equals(id(pair[1]))),
                    pair[1] + " が戦闘職の一覧に入っています");
        }

        // 工房のレシピ：できる品はその工房で扱う品、素材はすべてある
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager()
                .getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        // Phase 6 その2 で、古代石の鈴杖・弓・双短剣・籠手と、古代石シリーズ（軽装）の4つ（計8）が増えた
        // Phase 8 その2 で、流紋シリーズの32が増えた
        // 11月24日：2〜5階のアクセサリーの20が増えた
        // 11月25日：6階のアクセサリーの5と、霜銀シリーズの32、生産職どうしの部品3（補強金具・台座布・結晶細工）が増えた
        // 11月25日：7階のアクセサリーの5が増えた
        // 11月28日：9階のアクセサリー（作る品）の5が増えた
        // 11月30日：10階のアクセサリー（作る品）の5が増えて137。1階の防具「草原シリーズ」の12が増えて149、4階の「祈り石シリーズ」の32で181、5階の「真鍮シリーズ」の32で213、7階の「氷角シリーズ」の32で245、8階の「静氷シリーズ」の32で277、9階の「近衛氷シリーズ」の32で309、10階の「オーロラ氷シリーズ」の32で341
        // 12月1日：11階の「灼鋼シリーズ」の32で373。11階のアクセサリー（作る6つ）で379。12階の「鍛鉄シリーズ」の32で411、
        // 12階のアクセサリー（作る6つ）で417。13階の「白磁シリーズ」の32で449。13階のアクセサリー（作る6つ）で455。
        // 14階の「蒼環シリーズ」の32で487。14階のアクセサリー（作る6つ）で493。15階の「星見シリーズ」の32で525。
        // 15階のアクセサリー（作る6つ）で531。12月6日：16階の「天輝シリーズ」の32で563。16階のアクセサリー（作る6つ）で569。
        // 12月7日：17階の「露花シリーズ」の32で601。18階の「誓金シリーズ」の32で633。19階の「光脈シリーズ」の32で665。
        // 20階の「暁光シリーズ」の32で697（記念品「零の残光」は作れない）
        // 1月2日：左手の品（12）で709
        check(helper, recipes.size() == 709, "工房のレシピが709ではありません：" + recipes.size());
        for (WorkshopRecipe recipe : recipes) {
            check(helper, recipe.workshop().makes(recipe.result()), recipe.getId() + " の品が、その工房で作る品ではありません");
            check(helper, !recipe.ingredients().isEmpty(), recipe.getId() + " に素材がありません");
            for (EquipmentDef.Cost cost : recipe.ingredients()) {
                check(helper, ForgeRegistries.ITEMS.containsKey(cost.item()) && cost.count() > 0,
                        recipe.getId() + " の素材がおかしいです：" + cost);
            }
        }
        helper.succeed();
    }

    // ================================================================ 装備の抽選・品質・数値

    /**
     * 12月22日：武器と防具のサブステータス。数は1〜4（大成功で一つ多い）、種類はメインと重ならずサブ同士も重ならない、数値は
     * アクセサリーのサブと同じ章の幅（上限の半分〜上限）、決まった数値の品（見習い装備）にはつかない、着けるとステータスに足され、
     * 相場の数値にも入る、保存の形（前に手に入れた品はサブなし）。
     */
    @GameTest(template = EMPTY)
    public static void gearSubStatsRoll(GameTestHelper helper) {
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        GearRules rules = snapshot.rules();
        jp.amemaru.lostconnection.accessory.AccessoryRules subRules = jp.amemaru.lostconnection.accessory.AccessoryRules.current();
        EquipmentDef sword = gearDef("ancient_stone_sword");
        RandomSource random = RandomSource.create(20261222L);
        int[] counts = new int[5];
        int[] greatCounts = new int[5];
        for (int i = 0; i < 400; i++) {
            ItemStack stack = stack("ancient_stone_sword");
            boolean great = i % 2 == 1;
            GearData.roll(stack, sword, rules, random, null, great, null);
            java.util.List<jp.amemaru.lostconnection.accessory.AccessoryData.StatLine> subs = GearData.subs(stack);
            check(helper, subs.size() >= (great ? 2 : 1) && subs.size() <= 4, "サブの数が幅の外です：" + subs.size() + (great ? "（大成功）" : ""));
            (great ? greatCounts : counts)[subs.size()]++;
            java.util.Set<StatType> seen = java.util.EnumSet.noneOf(StatType.class);
            for (jp.amemaru.lostconnection.accessory.AccessoryData.StatLine sub : subs) {
                check(helper, !sword.stats().containsKey(sub.type()), "メインと同じ種類のサブが出ました：" + sub.type());
                check(helper, seen.add(sub.type()), "同じ種類のサブが2つ出ました：" + sub.type());
                // 上限は、アクセサリーのサブと同じ「その章の上限」を丸めた値（%は小数1けたで0.1以上、ほかは整数で1以上）
                double cap = subRules.subCap(sub.type(), sword.generation());
                double expected = sub.type().isPercent() ? Math.max(0.1, Math.round(cap * 10.0) / 10.0) : Math.max(1.0, Math.round(cap));
                check(helper, Math.abs(sub.max() - expected) < 1.0E-6 && sub.min() <= sub.value() + 1.0E-6
                        && sub.value() <= sub.max() + 1.0E-6, "サブの数値が幅の外です：" + sub + "（上限 " + expected + "）");
            }
        }
        check(helper, counts[1] > 0 && counts[2] > 0 && counts[3] > 0 && counts[1] + counts[2] + counts[3] + counts[4] == 200,
                "サブの数（1〜4）のばらつきがおかしいです：" + java.util.Arrays.toString(counts));
        check(helper, greatCounts[1] == 0, "大成功なのにサブが1つです：" + java.util.Arrays.toString(greatCounts));

        // 決まった数値の品（見習いの剣）にはつかない
        ItemStack kit = stack("apprentice_sword");
        GearData.roll(kit, gearDef("apprentice_sword"), rules, random, null, false, null);
        check(helper, GearData.subs(kit).isEmpty(), "見習いの剣にサブがつきました");

        // 数を決めて抽選・保存の形・前の品（サブなし）
        ItemStack four = stack("ancient_stone_sword");
        GearData.roll(four, sword, rules, random, null, false, null);
        GearData.rollSubs(four, sword, subRules, random, false, 4);
        check(helper, GearData.subs(four).size() == 4, "サブを4つにできません");
        ItemStack copy = ItemStack.of(four.save(new net.minecraft.nbt.CompoundTag()));
        check(helper, GearData.subs(copy).equals(GearData.subs(four)), "保存して読み直すと、サブが変わります");
        ItemStack old = rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0);
        check(helper, GearData.subs(old).isEmpty() && GearData.subValue(old, StatType.CRIT) == 0.0, "サブを消した品にサブが残っています");

        // 着けるとステータスに足され、相場の数値にも入る
        FakePlayer player = fake(helper, "gear_subs");
        PlayerData data = knight(player, 30);
        ItemStack blade = rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0);
        GearData.setSubs(blade, java.util.List.of(
                new jp.amemaru.lostconnection.accessory.AccessoryData.StatLine(StatType.HP, 40, 20, 40, false),
                new jp.amemaru.lostconnection.accessory.AccessoryData.StatLine(StatType.CRIT, 1.5, 0.8, 1.5, false)));
        try {
            equip(player, data, rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0), ItemStack.EMPTY);
            double hp = data.getStats().get(StatType.HP);
            double crit = data.getStats().get(StatType.CRIT);
            equip(player, data, blade, ItemStack.EMPTY);
            // 職業などの%の伸びがかかることがあるので、少なくともサブの分だけ上がることを見る
            double hpGain = data.getStats().get(StatType.HP) - hp;
            double critGain = data.getStats().get(StatType.CRIT) - crit;
            check(helper, hpGain >= 40.0 - 1.0 && hpGain <= 80.0 && critGain >= 1.5 - 0.011 && critGain <= 3.0,
                    "サブのHP+40・会心+1.5%がステータスに足されません：" + hp + "→" + data.getStats().get(StatType.HP) + "・" + crit + "→"
                            + data.getStats().get(StatType.CRIT));
            check(helper, Math.abs(jp.amemaru.lostconnection.economy.MarketService.statValue(blade, StatType.HP) - 40.0) < EPSILON
                    && Math.abs(jp.amemaru.lostconnection.economy.MarketService.statValue(blade, StatType.ATTACK) - 14.0) < EPSILON,
                    "相場の数値に、サブが入っていないか、メインが変わりました");
        } finally {
            equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    /** 抽選は70〜100%（大成功は+10%）。品質の★、レアリティと強化の倍率、決まった数値の見習い装備、取引の印。 */
    @GameTest(template = EMPTY)
    public static void gearRollsQualityAndValues(GameTestHelper helper) {
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        GearRules rules = snapshot.rules();
        EquipmentDef sword = gearDef("ancient_stone_sword");
        RandomSource random = RandomSource.create(20261118L);
        check(helper, Math.abs(rules.rollMin() - 0.70) < EPSILON && Math.abs(rules.rollMax() - 1.0) < EPSILON
                && Math.abs(rules.greatSuccessBonus() - 0.10) < EPSILON, "抽選の幅が70〜100%（大成功+10%）ではありません");
        for (int i = 0; i < 300; i++) {
            ItemStack stack = stack("ancient_stone_sword");
            boolean great = i % 3 == 0;
            GearData.roll(stack, sword, rules, random, null, great, null);
            double ratio = GearData.ratio(stack, StatType.ATTACK, sword, rules);
            double min = great ? rules.rollMin() + rules.greatSuccessBonus() : rules.rollMin();
            check(helper, ratio >= min - RATIO_EPSILON && ratio <= rules.rollMax() + RATIO_EPSILON,
                    "抽選の割合が幅の外です：" + ratio + (great ? "（大成功）" : ""));
            double value = GearData.value(stack, StatType.ATTACK, sword, rules);
            check(helper, value >= 10 && value <= 14, "古代石の剣の攻撃が10〜14の外です：" + value);
            check(helper, GearData.rarity(stack, sword) == Rarity.COMMON, "レアリティが定義のコモンではありません");
            check(helper, GearData.isGreat(stack) == great, "大成功の印が合いません");
            check(helper, GearData.enhance(stack) == 0 && GearData.durability(stack, sword) == sword.durability(),
                    "抽選したての品の強化・耐久がおかしいです");
        }
        // 品質：平均の割合 <60 ★1・60〜 ★2・70〜 ★3・80〜 ★4・90〜 ★5
        double[][] qualities = {{0.95, 5}, {0.85, 4}, {0.75, 3}, {0.65, 2}, {0.55, 1}};
        for (double[] pair : qualities) {
            ItemStack stack = rolled("ancient_stone_sword", Rarity.COMMON, pair[0], 0);
            int quality = GearData.quality(stack, sword, rules);
            check(helper, quality == (int) pair[1], "割合" + pair[0] + "の品質が★" + (int) pair[1] + "ではありません：★" + quality);
        }
        // 数値：攻撃14 × レアリティ × 割合 × 強化（+1ごとに4%）。整数に丸める
        expectValue(helper, rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0), sword, 14, "コモン・100%");
        expectValue(helper, rolled("ancient_stone_sword", Rarity.COMMON, 0.70, 0), sword, 10, "コモン・70%");
        expectValue(helper, rolled("ancient_stone_sword", Rarity.RARE, 1.0, 0), sword, 16, "レア・100%");
        expectValue(helper, rolled("ancient_stone_sword", Rarity.RARE, 1.0, 5), sword, 19, "レア・100%・+5");
        expectValue(helper, rolled("ancient_stone_sword", Rarity.LEGENDARY, 1.0, 10), sword, 26, "レジェンダリー・100%・+10");
        ItemStack ranged = rolled("ancient_stone_sword", Rarity.COMMON, 0.8, 0);
        check(helper, GearData.minValue(ranged, StatType.ATTACK, sword, rules) == 10
                && GearData.maxValue(ranged, StatType.ATTACK, sword, rules) == 14, "幅の表示が10〜14ではありません");
        // 強化で光る段：+4・+7・+10
        check(helper, rules.glowTier(3) == 0 && rules.glowTier(4) == 1 && rules.glowTier(7) == 2 && rules.glowTier(10) == 3,
                "強化で光る段が+4・+7・+10ではありません");
        check(helper, rules.maxEnhance() == 10, "強化の最大が+10ではありません");

        // 見習い装備：数値は決まっていて（抽選なし）、取引できない
        EquipmentDef apprentice = gearDef("apprentice_sword");
        ItemStack kit = stack("apprentice_sword");
        GearData.roll(kit, apprentice, rules, random, null, false, null);
        expectValue(helper, kit, apprentice, 6, "見習いの剣");
        check(helper, GearData.isBound(kit), "見習いの剣が取引できない品になっていません");
        check(helper, GearData.durability(kit, apprentice) == 0 && !GearData.isBroken(kit, apprentice),
                "見習いの剣（壊れない）の耐久の扱いがおかしいです");

        // レア装備：一度装備すると取引できなくなる
        EquipmentDef sentinel = gearDef("sentinel_blade");
        ItemStack rare = stack("sentinel_blade");
        GearData.roll(rare, sentinel, rules, random, Rarity.RARE, false, null);
        check(helper, GearData.bindsOnEquip(rare) && !GearData.isBound(rare), "見張りの石刃に「装備すると取引不可」の印がありません");
        GearData.bind(rare);
        check(helper, GearData.isBound(rare) && !GearData.bindsOnEquip(rare), "装備した後に取引できない品になっていません");
        helper.succeed();
    }

    /**
     * 11月25日「防具は一式全部揃えた形に」：同じシリーズの頭・胴・脚・足をそろえると、一式の効果（set_effects）が効く。
     * 3つだけ・ほかのシリーズが混ざる・レベルが足りない・壊れた品があるときは効かない。
     */
    @GameTest(template = EMPTY)
    public static void armorSetBonusNeedsAllFour(GameTestHelper helper) {
        FakePlayer player = fake(helper, "armor_set");
        PlayerData data = knight(player, 22);
        ItemStack helm = rolled("guardian_knight_helm", Rarity.EPIC, 1.0, 0);
        ItemStack shell = rolled("guardian_knight_shell", Rarity.EPIC, 1.0, 0);
        ItemStack greaves = rolled("guardian_knight_greaves", Rarity.EPIC, 1.0, 0);
        ItemStack sabatons = rolled("guardian_knight_sabatons", Rarity.EPIC, 1.0, 0);
        player.setItemSlot(EquipmentSlot.HEAD, helm);
        player.setItemSlot(EquipmentSlot.CHEST, shell);
        player.setItemSlot(EquipmentSlot.LEGS, greaves);
        check(helper, GearService.setEffects(player, data).isEmpty() && GearService.seriesWorn(player, "guardian_knight") == 3,
                "3つだけで、一式の効果が効いています");
        player.setItemSlot(EquipmentSlot.FEET, sabatons);
        check(helper, GearService.seriesWorn(player, "guardian_knight") == 4, "守護者シリーズを4つ着ていることになっていません");
        check(helper, GearService.setEffects(player, data).stream().anyMatch(e -> e.type() == SpecialEffect.Type.DAMAGE_REDUCTION
                && Math.abs(e.percent() - 5.0) < EPSILON), "一式そろえても、一式の効果（被ダメージ −5%）が効いていません");
        long wards = GearEffects.active(player, data).stream().filter(e -> e.type() == SpecialEffect.Type.DAMAGE_REDUCTION).count();
        check(helper, wards == 2, "外装の効果と一式の効果の2つが効いていません：" + wards);

        // ほかのシリーズが混ざると効かない
        player.setItemSlot(EquipmentSlot.FEET, rolled("ryumon_knight_sabatons", Rarity.COMMON, 1.0, 0));
        check(helper, GearService.setEffects(player, data).isEmpty(), "流紋の鉄靴が混ざっても、一式の効果が効いています");
        player.setItemSlot(EquipmentSlot.FEET, sabatons);
        // レベルが足りないと効かない
        LevelService.setLevel(player, data, 21);
        check(helper, GearService.setEffects(player, data).isEmpty(), "レベル21（使えない）でも、一式の効果が効いています");
        LevelService.setLevel(player, data, 22);
        check(helper, !GearService.setEffects(player, data).isEmpty(), "レベルを戻しても、一式の効果が戻りません");
        // 壊れた品があると効かない
        EquipmentDef helmDef = gearDef("guardian_knight_helm");
        GearData.setDurability(player.getItemBySlot(EquipmentSlot.HEAD), helmDef, 0);
        check(helper, GearService.setEffects(player, data).isEmpty(), "壊れた兜があっても、一式の効果が効いています");
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    /**
     * 耐久：武器は減らすと減り、0で壊れる（なくならない）。防具と盾は、敵から受けたダメージに合わせて減る（11月24日）。武器が攻撃と
     * スキルでいくつ減るかは {@link #weaponWearsByAttackTime}（12月25日）。
     */
    @GameTest(template = EMPTY)
    public static void gearDurabilityWearsAndBreaks(GameTestHelper helper) {
        FakePlayer player = fake(helper, "durability");
        PlayerData data = knight(player, 10);
        EquipmentDef swordDef = gearDef("ancient_stone_sword");
        ItemStack sword = rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0);
        ItemStack shield = rolled("ancient_stone_shield", Rarity.COMMON, 1.0, 0);
        ItemStack cuirass = rolled("ancient_stone_cuirass", Rarity.COMMON, 1.0, 0);
        player.setItemSlot(EquipmentSlot.CHEST, cuirass);
        equip(player, data, sword, shield);
        check(helper, GearData.durability(sword, swordDef) == 400, "古代石の剣の耐久が400ではありません");

        GearService.wearWeapon(player, 1);
        GearService.wearWeapon(player, 1);
        check(helper, GearData.durability(player.getMainHandItem(), swordDef) == 398, "武器の耐久が2減っていません："
                + GearData.durability(player.getMainHandItem(), swordDef));
        EquipmentDef shieldDef = gearDef("ancient_stone_shield");
        EquipmentDef cuirassDef = gearDef("ancient_stone_cuirass");
        int shieldBefore = GearData.durability(player.getOffhandItem(), shieldDef);
        int cuirassBefore = GearData.durability(player.getItemBySlot(EquipmentSlot.CHEST), cuirassDef);
        // 11月24日：防具と盾の耐久は、受けたダメージに合わせて減る（最大HPの10%ごとに1。端数は確率で）
        GearRules gearRules = EquipmentDefs.server().rules();
        check(helper, Math.abs(gearRules.armorHpPercent() - 10.0) < EPSILON, "防具の耐久が減るダメージが最大HPの10%ではありません："
                + gearRules.armorHpPercent());
        GearService.wearArmor(player, 0.10);
        check(helper, GearData.durability(player.getOffhandItem(), shieldDef) == shieldBefore - 1
                        && GearData.durability(player.getItemBySlot(EquipmentSlot.CHEST), cuirassDef) == cuirassBefore - 1,
                "最大HPの10%のダメージで、盾と防具の耐久が1ずつ減っていません");
        GearService.wearArmor(player, 0.30);
        GearService.wearArmor(player, 0.0);
        check(helper, GearData.durability(player.getOffhandItem(), shieldDef) == shieldBefore - 4
                        && GearData.durability(player.getItemBySlot(EquipmentSlot.CHEST), cuirassDef) == cuirassBefore - 4,
                "最大HPの30%のダメージで3、ダメージ0で0減っていません：" + GearData.durability(player.getOffhandItem(), shieldDef));
        check(helper, GearService.armorLoss(gearRules, 0.05, 0.49) == 1 && GearService.armorLoss(gearRules, 0.05, 0.51) == 0
                && GearService.armorLoss(gearRules, 0.25, 0.99) == 2, "端数の耐久の減り方（確率）がおかしいです");
        check(helper, GearData.durability(player.getMainHandItem(), swordDef) == 398, "敵の攻撃で武器の耐久が減っています");

        // 壊れる：攻撃のステータスは何も持たないときと同じになるが、品はなくならない
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        double bare = data.getStats().get(StatType.ATTACK);
        GearData.setDurability(sword, swordDef, 1);
        equip(player, data, sword, ItemStack.EMPTY);
        check(helper, data.getStats().get(StatType.ATTACK) > bare, "耐久1の剣の攻撃が効いていません");
        GearService.wearWeapon(player, 1);
        check(helper, GearData.isBroken(player.getMainHandItem(), swordDef) && !player.getMainHandItem().isEmpty(),
                "耐久0で壊れていない、または品がなくなっています");
        LevelService.recompute(player, data);
        expectStat(helper, data, StatType.ATTACK, bare, "壊れた剣");
        GearService.wearWeapon(player, 1);
        check(helper, GearData.durability(player.getMainHandItem(), swordDef) == 0, "壊れた品の耐久が0より下がりました");

        // 壊れない装備（見習い装備）は減らない
        ItemStack kit = new ItemStack(ModItems.APPRENTICE_SWORD.get());
        equip(player, data, kit, ItemStack.EMPTY);
        GearService.wearWeapon(player, 1);
        check(helper, !GearData.isBroken(player.getMainHandItem(), gearDef("apprentice_sword")), "見習いの剣が壊れました");
        helper.succeed();
    }

    /**
     * 12月25日のご指示「武器の耐久値の減りが早い」：武器の耐久は、攻撃した時間6秒ごとに1・スキル5回ごとに1（端数は確率で）。
     * 剣（1秒に1.6回）でも短剣（2.4回）でも、10分攻撃し続けると100ほど減る（前は960・1440）。1回の振りで何体に当たっても1回分。
     */
    @GameTest(template = EMPTY)
    public static void weaponWearsByAttackTime(GameTestHelper helper) {
        GearRules rules = EquipmentDefs.server().rules();
        check(helper, Math.abs(rules.weaponSecondsPerPoint() - 6.0) < EPSILON && Math.abs(rules.skillsPerPoint() - 5.0) < EPSILON,
                "武器の耐久の減り方が、6秒ごと・スキル5回ごとではありません：" + rules.weaponSecondsPerPoint() + "・" + rules.skillsPerPoint());
        // 決まった数（端数のないところ・端数の確率）
        check(helper, GearService.weaponHitLoss(rules, 120.0, 0.99) == 1 && GearService.weaponHitLoss(rules, 240.0, 0.5) == 2,
                "6秒・12秒の攻撃で、耐久が1・2減りません");
        check(helper, GearService.weaponHitLoss(rules, 12.5, 0.10) == 1 && GearService.weaponHitLoss(rules, 12.5, 0.11) == 0,
                "剣の1振り（12.5 tick）の端数（約10%）の確率がおかしいです");
        check(helper, GearService.skillLoss(rules, 0.19) == 1 && GearService.skillLoss(rules, 0.21) == 0,
                "スキル1回の端数（20%）の確率がおかしいです");
        // 10分（12000 tick）攻撃し続けたとき：剣も短剣も100ほど（速い武器ほど減りやすい、にはならない）
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(1225L);
        for (double delay : new double[]{12.5, 20.0 / 2.4, 20.0}) {
            int hits = (int) Math.round(12000.0 / delay);
            int total = 0;
            for (int i = 0; i < hits; i++) {
                total += GearService.weaponHitLoss(rules, delay, random.nextDouble());
            }
            check(helper, total >= 65 && total <= 135, "振りの長さ " + delay + " tick の武器で、10分の攻撃の耐久の減りが100ほどではありません：" + total);
        }
        // 連打（溜まり具合が半分）でも、時間あたりは同じ
        int spam = 0;
        for (int i = 0; i < 1920; i++) {
            spam += GearService.weaponHitLoss(rules, 12.5 * 0.5, random.nextDouble());
        }
        check(helper, spam >= 65 && spam <= 135, "剣を連打した10分の耐久の減りが100ほどではありません：" + spam);
        // 同じ tick に何体に当たっても1回分（6秒分の一撃を2回 → 1だけ減る）
        FakePlayer player = fake(helper, "wear_time");
        PlayerData data = knight(player, 10);
        EquipmentDef swordDef = gearDef("ancient_stone_sword");
        equip(player, data, rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0), ItemStack.EMPTY);
        int before = GearData.durability(player.getMainHandItem(), swordDef);
        GearService.wearWeaponHit(player, 120.0);
        GearService.wearWeaponHit(player, 120.0);
        check(helper, GearData.durability(player.getMainHandItem(), swordDef) == before - 1,
                "同じ tick の2つの当たりで、耐久が1回分だけ減っていません：" + (before - GearData.durability(player.getMainHandItem(), swordDef)));
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        helper.succeed();
    }

    /** ステータス：レベル・職業の条件を満たし、壊れていない装備だけが効く。防具も同じ。 */
    @GameTest(template = EMPTY)
    public static void gearStatsFollowRequirements(GameTestHelper helper) {
        FakePlayer player = fake(helper, "gear_stats");
        PlayerData data = knight(player, 10);
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        // 11月24日：レベルで上がる攻撃は1レベルにつき0.9（レベル10で18）
        expectStat(helper, data, StatType.ATTACK, 18, "何も持たないレベル10のナイト");
        equip(player, data, rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0), ItemStack.EMPTY);
        expectStat(helper, data, StatType.ATTACK, 32, "古代石の剣（コモン・100%）");
        equip(player, data, rolled("ancient_stone_sword", Rarity.RARE, 1.0, 5), ItemStack.EMPTY);
        expectStat(helper, data, StatType.ATTACK, 37, "古代石の剣（レア・100%・+5）");
        // 両手剣：もう片方の手の盾は効かない
        equip(player, data, rolled("ancient_stone_greatsword", Rarity.COMMON, 1.0, 0),
                rolled("ancient_stone_shield", Rarity.COMMON, 1.0, 0));
        double greatsword = data.getStats().get(StatType.DEFENSE);
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        expectStat(helper, data, StatType.DEFENSE, greatsword, "両手剣と盾（盾が効いている）");

        // 必要レベルに届かない（古代石の剣はLv10から。11月24日にレベルの上限を上げ、必要レベルも合わせた）
        LevelService.setLevel(player, data, 9);
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        double bare = data.getStats().get(StatType.ATTACK);
        equip(player, data, rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0), ItemStack.EMPTY);
        expectStat(helper, data, StatType.ATTACK, bare, "レベル9で持った古代石の剣");

        // 職業が違う（ナイトの剣を持ったウィザード）
        LevelService.setLevel(player, data, 10);
        JobService.setJobForced(player, data, job("wizard"));
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        double wizard = data.getStats().get(StatType.ATTACK);
        equip(player, data, rolled("ancient_stone_sword", Rarity.COMMON, 1.0, 0), ItemStack.EMPTY);
        expectStat(helper, data, StatType.ATTACK, wizard, "ウィザードが持ったナイトの剣");
        equip(player, data, rolled("ancient_stone_staff", Rarity.COMMON, 1.0, 0), ItemStack.EMPTY);
        check(helper, data.getStats().get(StatType.MAGIC) > 0 && data.getStats().get(StatType.ATTACK) <= wizard + EPSILON,
                "ウィザードの杖の数値がおかしいです");

        // 防具：着ると防御が上がり、壊れると戻る
        JobService.setJobForced(player, data, job("knight"));
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        double defense = data.getStats().get(StatType.DEFENSE);
        EquipmentDef cuirassDef = gearDef("ancient_stone_cuirass");
        ItemStack cuirass = rolled("ancient_stone_cuirass", Rarity.COMMON, 1.0, 0);
        player.setItemSlot(EquipmentSlot.CHEST, cuirass);
        LevelService.recompute(player, data);
        check(helper, data.getStats().get(StatType.DEFENSE) > defense, "古代石の胴鎧で防御が上がっていません");
        GearData.setDurability(cuirass, cuirassDef, 0);
        LevelService.recompute(player, data);
        expectStat(helper, data, StatType.DEFENSE, defense, "壊れた胴鎧");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        LevelService.recompute(player, data);
        helper.succeed();
    }

    /**
     * 12月1日：特殊効果「防御を一部無視」（11階のボスのレア「掘削の拳」）：モンクが持つと、近接もスキルも敵の防御の30%を無視する。
     * 持っていない・壊れると効かない。いくつあっても60%まで。
     */
    @GameTest(template = EMPTY)
    public static void gearArmorPierceEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "pierce");
        PlayerData data = knight(player, 48);
        JobService.setJobForced(player, data, job("monk"));
        LevelService.recompute(player, data);
        check(helper, GearEffects.armorPierce(player, false) == 0.0, "何も持っていないのに、防御を無視しています");
        EquipmentDef def = gearDef("drill_fist");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 3 && def.requiredLevel() == 48
                && def.jobs().equals(List.of(id("monk"))), "掘削の拳が、エピック・第3世代・Lv48・モンクのレアではありません");
        SpecialEffect pierce = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.ARMOR_PIERCE).findFirst().orElse(null);
        check(helper, pierce != null && pierce.percent() == 30.0, "掘削の拳の「防御を一部無視」が30%ではありません");
        check(helper, pierce.describe().getString().contains("防御の 30% を無視"), "説明文がありません：" + pierce.describe().getString());
        ItemStack fist = rolled("drill_fist", Rarity.EPIC, 1.0, 0);
        equip(player, data, fist, ItemStack.EMPTY);
        check(helper, Math.abs(GearEffects.armorPierce(player, false) - 0.30) < EPSILON, "近接で防御の30%を無視しません："
                + GearEffects.armorPierce(player, false));
        check(helper, Math.abs(GearEffects.armorPierce(player, true) - 0.30) < EPSILON, "スキルで防御の30%を無視しません");
        GearData.setDurability(fist, def, 0);
        check(helper, GearEffects.armorPierce(player, false) == 0.0, "壊れた掘削の拳で、防御を無視しています");
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        helper.succeed();
    }

    /**
     * 12月1日：特殊効果「連携の追撃」（12階のボスのレア「炉心の槌剣」。Phase 0-A 20章「連携の追撃+10%」）：ナイトが持つと、
     * 連携が決まった追撃のダメージが +10%（連携の上がり幅にかける）。持っていない・壊れると効かない。いくつあっても +50% まで。
     */
    @GameTest(template = EMPTY)
    public static void gearLinkFinisherEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "linkfin");
        PlayerData data = knight(player, 52);
        LevelService.recompute(player, data);
        check(helper, Math.abs(GearEffects.linkFinisher(player) - 1.0) < EPSILON, "何も持っていないのに、連携の追撃が上がっています");
        EquipmentDef def = gearDef("core_hammer_sword");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 3 && def.requiredLevel() == 52
                && def.jobs().equals(List.of(id("knight"))), "炉心の槌剣が、エピック・第3世代・Lv52・ナイトのレアではありません");
        SpecialEffect link = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.LINK_FINISHER).findFirst().orElse(null);
        check(helper, link != null && link.percent() == 10.0, "炉心の槌剣の「連携の追撃」が +10% ではありません");
        check(helper, link.describe().getString().contains("連携が決まった追撃のダメージ +10%"), "説明文がありません：" + link.describe().getString());
        ItemStack sword = rolled("core_hammer_sword", Rarity.EPIC, 1.0, 0);
        equip(player, data, sword, ItemStack.EMPTY);
        check(helper, Math.abs(GearEffects.linkFinisher(player) - 1.10) < EPSILON, "炉心の槌剣で、連携の追撃が +10% になりません："
                + GearEffects.linkFinisher(player));
        GearData.setDurability(sword, def, 0);
        check(helper, Math.abs(GearEffects.linkFinisher(player) - 1.0) < EPSILON, "壊れた炉心の槌剣で、連携の追撃が上がっています");
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        helper.succeed();
    }

    /**
     * 12月1日：特殊効果「記録の在りか」（13階のボスのレア「記録者の眼鏡」。Phase 0-A 20章「頭：古代記録の場所が光って見える」）：
     * かけると、まだ読んでいない古代記録のある所が光って見える（48ブロックのうち。どの職業でもかけられる）。かけていない・
     * 壊れると効かない。光る所は tower/RecordSightService（ArchiveGameTests で確かめる）。
     */
    @GameTest(template = EMPTY)
    public static void gearRecordSightEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "recsight");
        PlayerData data = knight(player, 56);
        check(helper, GearEffects.recordSight(player) == 0.0, "何もかけていないのに、古代記録の場所が光って見えます");
        EquipmentDef def = gearDef("recorder_glasses");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 3 && def.requiredLevel() == 56
                && def.jobs().isEmpty() && def.slot() == GearSlot.HEAD, "記録者の眼鏡が、エピック・第3世代・Lv56・どの職業でもかけられる頭の防具ではありません");
        SpecialEffect sight = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.RECORD_SIGHT).findFirst().orElse(null);
        check(helper, sight != null && Math.abs(sight.threshold() - 48.0) < EPSILON, "記録者の眼鏡の「記録の在りか」が48ブロックではありません");
        check(helper, sight.describe().getString().contains("まだ読んでいない古代記録のある所が、光って見える（48ブロックのうち）"),
                "説明文がありません：" + sight.describe().getString());
        ItemStack glasses = rolled("recorder_glasses", Rarity.EPIC, 1.0, 0);
        player.setItemSlot(EquipmentSlot.HEAD, glasses);
        LevelService.recompute(player, data);
        check(helper, Math.abs(GearEffects.recordSight(player) - 48.0) < EPSILON, "記録者の眼鏡をかけても、48ブロックのうちの記録の在りかが光りません："
                + GearEffects.recordSight(player));
        JobService.setJobForced(player, data, job("monk"));
        check(helper, Math.abs(GearEffects.recordSight(player) - 48.0) < EPSILON, "モンクがかけると、記録の在りかが効きません");
        LevelService.setLevel(player, data, 55);
        check(helper, GearEffects.recordSight(player) == 0.0, "レベルが足りないのに、記録の在りかが効いています");
        LevelService.setLevel(player, data, 56);
        GearData.setDurability(glasses, def, 0);
        check(helper, GearEffects.recordSight(player) == 0.0, "壊れた記録者の眼鏡で、記録の在りかが効いています");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        LevelService.recompute(player, data);
        helper.succeed();
    }

    /**
     * 12月1日：特殊効果「同期の照準」（14階のボスのレア「同期の弓」。Phase 0-A 20章「弓：同じ敵を狙う味方がいると攻撃+」）：
     * 同じ敵を5秒のうちに攻撃した、ほかの味方1人ごとに、その敵に与えるダメージ +8%（3人まで。近接もスキルも）。自分の一撃・
     * ほかの敵への一撃・5秒より前の一撃は数えない。レベルが足りない・壊れると効かない。
     */
    @GameTest(template = EMPTY)
    public static void gearSharedAimEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "sharedaim");
        PlayerData data = knight(player, 60);
        JobService.setJobForced(player, data, job("archer"));
        EquipmentDef def = gearDef("sync_bow");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 3 && def.requiredLevel() == 60
                && def.jobs().equals(List.of(id("archer"))) && def.slot() == GearSlot.WEAPON,
                "同期の弓が、エピック・第3世代・Lv60・アーチャーの武器ではありません");
        SpecialEffect aim = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.SHARED_AIM).findFirst().orElse(null);
        check(helper, aim != null && aim.percent() == 8.0 && Math.abs(aim.threshold() - 5.0) < EPSILON,
                "同期の弓の「同期の照準」が、5秒・+8%ではありません");
        check(helper, aim.describe().getString().contains("同じ敵を5秒のうちに攻撃した味方1人ごとに、その敵に与えるダメージ +8%（3人まで）"),
                "説明文がありません：" + aim.describe().getString());
        ItemStack bow = rolled("sync_bow", Rarity.EPIC, 1.0, 0);
        equip(player, data, bow, ItemStack.EMPTY);
        FakePlayer[] allies = {fake(helper, "sharedaim_a"), fake(helper, "sharedaim_b"), fake(helper, "sharedaim_c"),
                fake(helper, "sharedaim_d")};
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(1, 1, 1));
        AmemaruMob other = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(3, 1, 3));
        try {
            long now = helper.getLevel().getGameTime();
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "味方がいないのに、同期の照準が効いています");
            GearEffects.rememberHit(player, mob, 10.0, now);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "自分の一撃で、同期の照準が効いています");
            GearEffects.rememberHit(allies[0], mob, 10.0, now);
            double one = GearEffects.outgoingMultiplier(player, mob, false);
            check(helper, Math.abs(one - 1.08) < EPSILON, "同じ敵を攻撃した味方1人で、+8% になりません：" + one);
            GearEffects.rememberHit(allies[1], mob, 10.0, now - 20);
            double two = GearEffects.outgoingMultiplier(player, mob, false);
            check(helper, Math.abs(two - 1.16) < EPSILON, "同じ敵を攻撃した味方2人（1秒前の一撃も）で、+16% になりません：" + two);
            GearEffects.rememberHit(allies[2], other, 10.0, now);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.16) < EPSILON, "ほかの敵を攻撃した味方を数えています");
            GearEffects.rememberHit(allies[2], mob, 10.0, now - 101);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.16) < EPSILON, "5秒より前に攻撃した味方を数えています");
            GearEffects.rememberHit(allies[2], mob, 10.0, now);
            GearEffects.rememberHit(allies[3], mob, 10.0, now);
            double four = GearEffects.outgoingMultiplier(player, mob, false);
            check(helper, Math.abs(four - 1.24) < EPSILON, "同じ敵を攻撃した味方4人で、3人分の +24% になりません：" + four);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, true) - 1.24) < EPSILON, "スキルの攻撃に、同期の照準が効いていません");
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, other, false) - 1.08) < EPSILON,
                    "ほかの敵への攻撃で、その敵を攻撃した味方1人の +8% になりません");
            LevelService.setLevel(player, data, 59);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "レベルが足りないのに、同期の照準が効いています");
            LevelService.setLevel(player, data, 60);
            GearData.setDurability(bow, def, 0);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "壊れた同期の弓で、同期の照準が効いています");
        } finally {
            mob.discard();
            other.discard();
        }
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        helper.succeed();
    }

    /**
     * 12月1日：特殊効果「ロスト狩り」（15階のボスのレア「断ち鋏の双剣」。Phase 0-A 20章「短剣：ロスト状態の敵に大ダメージ」）：
     * ロストの魔物（敵の定義の lost。図鑑で白く光る敵。15階の白の眷属＝断絶の刃・無垢の歩哨・白鋏の処刑人形など）に与える
     * ダメージ +50%（近接もスキルも）。ロストでない魔物には効かない。レベルが足りない・壊れると効かない。
     */
    @GameTest(template = EMPTY)
    public static void gearLostBaneEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "lostbane");
        PlayerData data = knight(player, 64);
        JobService.setJobForced(player, data, job("rogue"));
        EquipmentDef def = gearDef("severing_shears");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 3 && def.requiredLevel() == 64
                && def.jobs().equals(List.of(id("rogue"))) && def.slot() == GearSlot.WEAPON,
                "断ち鋏の双剣が、エピック・第3世代・Lv64・ローグの武器ではありません");
        SpecialEffect bane = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.LOST_BANE).findFirst().orElse(null);
        check(helper, bane != null && bane.percent() == 50.0, "断ち鋏の双剣の「ロスト狩り」が +50% ではありません");
        check(helper, bane.describe().getString().contains("ロストの魔物に与えるダメージ +50%"), "説明文がありません：" + bane.describe().getString());
        for (String name : List.of("severing_blade", "innocent_sentry", "shear_puppet")) {
            EnemyDef enemy = EnemyDefs.get(id(name));
            check(helper, enemy != null && enemy.lost(), name + " が、ロストの魔物（15階の白の眷属）になっていません");
        }
        ItemStack shears = rolled("severing_shears", Rarity.EPIC, 1.0, 0);
        equip(player, data, shears, ItemStack.EMPTY);
        AmemaruMob lost = helper.spawnWithNoFreeWill(ModEntities.KAKEKIBA_WOLF.get(), new BlockPos(1, 1, 1));
        AmemaruMob plain = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(3, 1, 3));
        try {
            check(helper, GearEffects.isLost(lost) && !GearEffects.isLost(plain), "ロストの魔物の見分けが違います");
            double hit = GearEffects.outgoingMultiplier(player, lost, false);
            check(helper, Math.abs(hit - 1.5) < EPSILON, "ロストの魔物への一撃が +50% になりません：" + hit);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, lost, true) - 1.5) < EPSILON, "スキルの攻撃に、ロスト狩りが効いていません");
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, plain, false) - 1.0) < EPSILON, "ロストでない魔物に、ロスト狩りが効いています");
            LevelService.setLevel(player, data, 63);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, lost, false) - 1.0) < EPSILON, "レベルが足りないのに、ロスト狩りが効いています");
            LevelService.setLevel(player, data, 64);
            GearData.setDurability(shears, def, 0);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, lost, false) - 1.0) < EPSILON, "壊れた断ち鋏の双剣で、ロスト狩りが効いています");
        } finally {
            lost.discard();
            plain.discard();
        }
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        helper.succeed();
    }

    /**
     * 12月1日：特殊効果「早結び」（15階のボスのレア「結び直しの外套」。Phase 0-A 20章「防具：結び直しの時間が半分」）：
     * 結び直しにかかる時間 −50%（ロスト状態の結び直しは3秒 → 1.5秒。15階の断ち切りの結び直しは、ふたりで3秒 → 1.5秒、ひとりで
     * 6秒 → 3秒）。ふたりの結び直しは、どちらかが着ていれば効く（ふたりとも着ていても半分まで）。どの職業も着られる胴の防具。
     * レベルが足りない・壊れると効かない。
     */
    @GameTest(template = EMPTY)
    public static void gearQuickRetieEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "quickretie");
        FakePlayer partner = fake(helper, "quickretie_b");
        PlayerData data = knight(player, 64);
        PlayerData partnerData = knight(partner, 64);
        EquipmentDef def = gearDef("retie_mantle");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 3 && def.requiredLevel() == 64
                && def.jobs().isEmpty() && def.slot() == GearSlot.CHEST, "結び直しの外套が、エピック・第3世代・Lv64・どの職業でも着られる胴の防具ではありません");
        SpecialEffect quick = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.QUICK_RETIE).findFirst().orElse(null);
        check(helper, quick != null && quick.percent() == 50.0, "結び直しの外套の「早結び」が −50% ではありません");
        check(helper, quick.describe().getString().contains("結び直しにかかる時間 −50%"), "説明文がありません：" + quick.describe().getString());
        check(helper, CutService.retieTicks(player, partner, false) == CutService.RETIE_TICKS
                && CutService.retieTicks(player, null, true) == CutService.SOLO_RETIE_TICKS
                && LostService.retieNeedTicks(player, partner) == LostService.RETIE_TICKS, "何も着ていないのに、結び直しが早くなっています");
        ItemStack mantle = rolled("retie_mantle", Rarity.EPIC, 1.0, 0);
        player.setItemSlot(EquipmentSlot.CHEST, mantle);
        LevelService.recompute(player, data);
        check(helper, CutService.retieTicks(player, partner, false) == 30, "ふたりの断ち切りの結び直しが1.5秒になりません：" + CutService.retieTicks(player, partner, false));
        check(helper, CutService.retieTicks(player, null, true) == 60, "ひとりの断ち切りの結び直しが3秒になりません：" + CutService.retieTicks(player, null, true));
        check(helper, LostService.retieNeedTicks(player, partner) == 30, "ロスト状態の結び直しが1.5秒になりません：" + LostService.retieNeedTicks(player, partner));
        check(helper, CutService.retieTicks(partner, player, false) == 30 && LostService.retieNeedTicks(partner, player) == 30,
                "相手が着ているのに、結び直しが早くなりません");
        check(helper, CutService.retieTicks(partner, null, true) == CutService.SOLO_RETIE_TICKS, "着ていない人のひとりの結び直しが早くなっています");
        ItemStack second = rolled("retie_mantle", Rarity.EPIC, 1.0, 0);
        partner.setItemSlot(EquipmentSlot.CHEST, second);
        LevelService.recompute(partner, partnerData);
        check(helper, CutService.retieTicks(player, partner, false) == 30, "ふたりとも着ると、半分より短くなっています：" + CutService.retieTicks(player, partner, false));
        partner.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        LevelService.recompute(partner, partnerData);
        JobService.setJobForced(player, data, job("monk"));
        check(helper, CutService.retieTicks(player, partner, false) == 30, "モンクが着ると、早結びが効きません");
        LevelService.setLevel(player, data, 63);
        check(helper, CutService.retieTicks(player, partner, false) == CutService.RETIE_TICKS, "レベルが足りないのに、早結びが効いています");
        LevelService.setLevel(player, data, 64);
        GearData.setDurability(mantle, def, 0);
        check(helper, CutService.retieTicks(player, partner, false) == CutService.RETIE_TICKS, "壊れた結び直しの外套で、早結びが効いています");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        LevelService.recompute(player, data);
        helper.succeed();
    }

    /**
     * 12月6日：特殊効果「ゆっくり落ちる」（16階のボスのレア「双翼の外套」。Phase 0-A 21章「防具：落下がゆっくりになる」）：
     * 1.5ブロックより高く落ちはじめると、着地するまで「落下速度低下」がかかりつづける（落下のダメージもなくなる）。段差を降りる
     * くらいでは働かない。しゃがんでいる間は、ふつうに落ちる。どの職業も着られる胴の防具。レベルが足りない・壊れると効かない。
     */
    @GameTest(template = EMPTY)
    public static void gearSlowFallEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "slowfall");
        PlayerData data = knight(player, 68);
        EquipmentDef def = gearDef("twin_wing_mantle");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 4 && def.requiredLevel() == 68
                && def.jobs().isEmpty() && def.slot() == GearSlot.CHEST, "双翼の外套が、エピック・第4世代・Lv68・どの職業でも着られる胴の防具ではありません");
        SpecialEffect slow = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.SLOW_FALL).findFirst().orElse(null);
        check(helper, slow != null, "双翼の外套に「ゆっくり落ちる」がありません");
        check(helper, slow.describe().getString().contains("ゆっくり落ちる"), "説明文がありません：" + slow.describe().getString());
        player.removeEffect(MobEffects.SLOW_FALLING);
        player.setOnGround(false);
        player.fallDistance = 3.0F;
        check(helper, !GearEffects.tickSlowFall(player, data) && !player.hasEffect(MobEffects.SLOW_FALLING), "何も着ていないのに、ゆっくり落ちています");
        ItemStack mantle = rolled("twin_wing_mantle", Rarity.EPIC, 1.0, 0);
        player.setItemSlot(EquipmentSlot.CHEST, mantle);
        LevelService.recompute(player, data);
        try {
            check(helper, GearEffects.slowFall(player, data), "双翼の外套を着ても「ゆっくり落ちる」になりません");
            player.fallDistance = 1.0F;
            check(helper, !GearEffects.tickSlowFall(player, data), "段差を降りるくらい（1ブロック）で、ゆっくり落ちています");
            player.fallDistance = 3.0F;
            check(helper, GearEffects.tickSlowFall(player, data) && player.hasEffect(MobEffects.SLOW_FALLING), "落ちているのに、ゆっくり落ちません");
            // ゆっくり落ちている間は、落ちた高さが数えられない（0に戻る）ので、もうかかっていれば着地するまでかけ直す
            player.fallDistance = 0.0F;
            check(helper, GearEffects.tickSlowFall(player, data), "ゆっくり落ちている途中で、かけ直されません");
            player.setOnGround(true);
            check(helper, !GearEffects.tickSlowFall(player, data), "着地したのに、かけ直しています");
            player.setOnGround(false);
            player.removeEffect(MobEffects.SLOW_FALLING);
            player.fallDistance = 3.0F;
            player.setShiftKeyDown(true);
            check(helper, !GearEffects.tickSlowFall(player, data) && !player.hasEffect(MobEffects.SLOW_FALLING), "しゃがんでいるのに、ゆっくり落ちています");
            player.setShiftKeyDown(false);
            JobService.setJobForced(player, data, job("wizard"));
            check(helper, GearEffects.tickSlowFall(player, data), "ウィザードが着ると、ゆっくり落ちません");
            player.removeEffect(MobEffects.SLOW_FALLING);
            LevelService.setLevel(player, data, 67);
            check(helper, !GearEffects.tickSlowFall(player, data), "レベルが足りないのに、ゆっくり落ちています");
            LevelService.setLevel(player, data, 68);
            GearData.setDurability(mantle, def, 0);
            check(helper, !GearEffects.tickSlowFall(player, data), "壊れた双翼の外套で、ゆっくり落ちています");
        } finally {
            player.setShiftKeyDown(false);
            player.removeEffect(MobEffects.SLOW_FALLING);
            player.fallDistance = 0.0F;
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            LevelService.recompute(player, data);
        }
        helper.succeed();
    }

    /**
     * 12月7日：17階のボスのレア「庭守りの剪定鋏」（Phase 0-A 21章「拳装備：攻撃のたびに少し回復」）：モンクが持つと、攻撃が当たる
     * たびに（100%）、与えたダメージの4%だけHPが回復する（特殊効果 heal_on_hit。近接もスキルも）。HPはいっぱいをこえない。
     * 壊れると効かない。
     */
    @GameTest(template = EMPTY)
    public static void gearKeeperShearsHealOnHit(GameTestHelper helper) {
        FakePlayer player = fake(helper, "keepershears");
        PlayerData data = knight(player, 72);
        JobService.setJobForced(player, data, job("monk"));
        LevelService.recompute(player, data);
        EquipmentDef def = gearDef("keeper_shears");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 4 && def.requiredLevel() == 72
                && def.jobs().equals(List.of(id("monk"))), "庭守りの剪定鋏が、エピック・第4世代・Lv72・モンクのレアではありません");
        SpecialEffect heal = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.HEAL_ON_HIT).findFirst().orElse(null);
        check(helper, heal != null && heal.chance() == 100.0 && heal.percent() == 4.0 && heal.source() == SpecialEffect.Source.ANY,
                "庭守りの剪定鋏の「攻撃のたびに少し回復」が、100%・4%・近接もスキルもではありません");
        check(helper, heal.describe().getString().contains("与えたダメージの4%だけHPが回復"), "説明文がありません：" + heal.describe().getString());
        ItemStack shears = rolled("keeper_shears", Rarity.EPIC, 1.0, 0);
        equip(player, data, shears, ItemStack.EMPTY);
        net.minecraft.world.entity.monster.Zombie target = EntityType.ZOMBIE.create(helper.getLevel());
        check(helper, target != null, "的のゾンビを作れません");
        target.moveTo(player.getX() + 1.0, player.getY(), player.getZ());
        try {
            double max = data.getStats().maxHp();
            check(helper, max > 200.0, "HPが少なすぎます：" + max);
            data.setHp(max - 100.0);
            GearEffects.afterHit(player, target, 500.0, false, player.damageSources().playerAttack(player));
            check(helper, Math.abs(data.getHp() - (max - 80.0)) < 0.01, "近接で500当てても、20（4%）回復しません：" + (data.getHp() - (max - 100.0)));
            GearEffects.afterHit(player, target, 250.0, true, player.damageSources().playerAttack(player));
            check(helper, Math.abs(data.getHp() - (max - 70.0)) < 0.01, "スキルで250当てても、10（4%）回復しません：" + (data.getHp() - (max - 80.0)));
            GearEffects.afterHit(player, target, 5000.0, false, player.damageSources().playerAttack(player));
            check(helper, Math.abs(data.getHp() - max) < 0.01, "回復で、HPがいっぱいをこえました：" + data.getHp() + " / " + max);
            data.setHp(max - 100.0);
            GearData.setDurability(shears, def, 0);
            GearEffects.afterHit(player, target, 500.0, false, player.damageSources().playerAttack(player));
            check(helper, Math.abs(data.getHp() - (max - 100.0)) < 0.01, "壊れた庭守りの剪定鋏で、回復しました");
        } finally {
            target.discard();
            equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
            data.setHp(data.getStats().maxHp());
        }
        helper.succeed();
    }

    /**
     * 12月7日：18階のボスのレア「問いの法衣」（Phase 0-A 21章「防具：魔力とロスト耐性が上がる」）：どの職業も着られる胴の防具。
     * 魔力の数値があり、着るとロスト耐性 +25%（特殊効果 lost_resist。ステータスと足して50%まで）。レベルが足りない・壊れると、
     * ロスト耐性は上がらない。
     */
    @GameTest(template = EMPTY)
    public static void gearQuestionRobeLostResist(GameTestHelper helper) {
        FakePlayer player = fake(helper, "questionrobe");
        PlayerData data = knight(player, 76);
        EquipmentDef def = gearDef("question_robe");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 4 && def.requiredLevel() == 76
                && def.jobs().isEmpty() && def.slot() == GearSlot.CHEST, "問いの法衣が、エピック・第4世代・Lv76・どの職業でも着られる胴の防具ではありません");
        check(helper, def.stats().getOrDefault(jp.amemaru.lostconnection.player.StatType.MAGIC, 0.0) > 0.0,
                "問いの法衣に、魔力の数値がありません");
        SpecialEffect resist = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.LOST_RESIST).findFirst().orElse(null);
        check(helper, resist != null && resist.percent() == 25.0, "問いの法衣の「ロスト耐性」が +25% ではありません");
        double before = jp.amemaru.lostconnection.combat.LostService.resist(player);
        ItemStack robe = rolled("question_robe", Rarity.EPIC, 1.0, 0);
        player.setItemSlot(EquipmentSlot.CHEST, robe);
        LevelService.recompute(player, data);
        try {
            double worn = jp.amemaru.lostconnection.combat.LostService.resist(player);
            check(helper, Math.abs(worn - Math.min(50.0, before + 25.0)) < 1.0e-6,
                    "問いの法衣を着ても、ロスト耐性が25上がりません：" + before + " → " + worn);
            JobService.setJobForced(player, data, job("wizard"));
            LevelService.recompute(player, data);
            check(helper, jp.amemaru.lostconnection.combat.LostService.resist(player) > before, "ウィザードが着ると、ロスト耐性が上がりません");
            LevelService.setLevel(player, data, 75);
            LevelService.recompute(player, data);
            check(helper, jp.amemaru.lostconnection.combat.LostService.resist(player) <= before + 1.0e-6, "レベルが足りないのに、ロスト耐性が上がります");
            LevelService.setLevel(player, data, 76);
            GearData.setDurability(robe, def, 0);
            LevelService.recompute(player, data);
            check(helper, jp.amemaru.lostconnection.combat.LostService.resist(player) <= before + 1.0e-6, "壊れた問いの法衣で、ロスト耐性が上がります");
        } finally {
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            LevelService.recompute(player, data);
        }
        helper.succeed();
    }

    /**
     * 12月1日：特殊効果「結び人の刃」（執行者シリーズの武器。retie_edge）：結び直してから10秒のあいだ、与えるダメージ +15%（近接も
     * スキルも）。10秒より前の結び直しは数えない。ロスト状態の結び直しで、ふたりとも結び直したことになる。レベルが足りない・壊れると効かない。
     */
    @GameTest(template = EMPTY)
    public static void gearRetieEdgeEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "retieedge");
        FakePlayer partner = fake(helper, "retieedge_b");
        PlayerData data = knight(player, 64);
        knight(partner, 64);
        EquipmentDef def = gearDef("executor_greatsword");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 3 && def.requiredLevel() == 64
                && def.jobs().equals(List.of(id("knight"))) && def.slot() == GearSlot.WEAPON,
                "執行者の断ち大剣が、エピック・第3世代・Lv64・ナイトの武器ではありません");
        SpecialEffect edge = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.RETIE_EDGE).findFirst().orElse(null);
        check(helper, edge != null && edge.percent() == 15.0 && Math.abs(edge.threshold() - 10.0) < EPSILON,
                "執行者の断ち大剣の「結び人の刃」が、10秒・+15% ではありません");
        check(helper, edge.describe().getString().contains("結び直してから10秒のあいだ、与えるダメージ +15%"),
                "説明文がありません：" + edge.describe().getString());
        ItemStack sword = rolled("executor_greatsword", Rarity.EPIC, 1.0, 0);
        equip(player, data, sword, ItemStack.EMPTY);
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(1, 1, 1));
        GearEffects.resetRetied();
        try {
            long now = helper.getLevel().getGameTime();
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "結び直していないのに、結び人の刃が効いています");
            GearEffects.testRetied(player, now - 199);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.15) < EPSILON, "結び直して10秒のうちなのに、+15% になりません");
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, true) - 1.15) < EPSILON, "スキルの攻撃に、結び人の刃が効いていません");
            GearEffects.testRetied(player, now - 201);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "10秒より前の結び直しで、結び人の刃が効いています");
            // ロスト状態の結び直し：そばでしゃがみ続けて3秒。ふたりとも、結び直したことになる
            GearEffects.resetRetied();
            partner.setPos(player.getX() + 1.0, player.getY(), player.getZ());
            List<ServerPlayer> around = List.of(player, partner);
            jp.amemaru.lostconnection.combat.LostService.inflict(player,
                    jp.amemaru.lostconnection.core.registry.ModEffects.LOST_FADE.get(), 200);
            player.setShiftKeyDown(true);
            boolean done = false;
            for (int i = 0; i < LostService.RETIE_TICKS + 2 && !done; i++) {
                done = LostService.tickRetie(player, around);
            }
            player.setShiftKeyDown(false);
            check(helper, done, "ロスト状態の結び直しが終わりません");
            check(helper, GearEffects.retiedWithin(player, 1.0) && GearEffects.retiedWithin(partner, 1.0),
                    "ロスト状態の結び直しのあと、ふたりとも結び直したことになっていません");
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.15) < EPSILON, "結び直したあと、結び人の刃が効きません");
            LevelService.setLevel(player, data, 63);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "レベルが足りないのに、結び人の刃が効いています");
            LevelService.setLevel(player, data, 64);
            GearData.setDurability(sword, def, 0);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "壊れた断ち大剣で、結び人の刃が効いています");
        } finally {
            mob.discard();
            GearEffects.resetRetied();
        }
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        helper.succeed();
    }

    /**
     * 12月1日：特殊効果「孤の守り」（執行者シリーズの糸衣。lone_guard）：まわり6ブロックに味方（ほかのプレイヤー）がいないとき、受ける
     * ダメージ −10%。6ブロックのうちに味方がいると効かない（遠い人は数えない）。一式の効果（4つとも着ると −5%）と重なる。
     * レベルが足りない・壊れると効かない。
     */
    @GameTest(template = EMPTY)
    public static void gearLoneGuardEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "loneguard");
        FakePlayer ally = fake(helper, "loneguard_b");
        PlayerData data = knight(player, 64);
        EquipmentDef def = gearDef("executor_knight_mantle");
        check(helper, def.rare() && def.rarity() == Rarity.EPIC && def.generation() == 3 && def.requiredLevel() == 64
                && def.jobs().equals(List.of(id("knight"))) && def.slot() == GearSlot.CHEST, "執行者の糸衣（重鎧）が、エピック・Lv64・ナイトの胴ではありません");
        SpecialEffect guard = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.LONE_GUARD).findFirst().orElse(null);
        check(helper, guard != null && guard.percent() == 10.0 && Math.abs(guard.threshold() - 6.0) < EPSILON,
                "執行者の糸衣の「孤の守り」が、6ブロック・−10% ではありません");
        check(helper, guard.describe().getString().contains("まわり6ブロックに味方がいないとき、受けるダメージ −10%"),
                "説明文がありません：" + guard.describe().getString());
        check(helper, Math.abs(GearEffects.loneGuard(player, data, List.of(player)) - 0.0) < EPSILON, "何も着ていないのに、孤の守りが効いています");
        ItemStack mantle = rolled("executor_knight_mantle", Rarity.EPIC, 1.0, 0);
        player.setItemSlot(EquipmentSlot.CHEST, mantle);
        LevelService.recompute(player, data);
        ally.setPos(player.getX() + 3.0, player.getY(), player.getZ());
        check(helper, Math.abs(GearEffects.loneGuard(player, data, List.of(player)) - 10.0) < EPSILON, "ひとりなのに、−10% になりません");
        check(helper, Math.abs(GearEffects.loneGuard(player, data, List.of(player, ally)) - 0.0) < EPSILON, "そばに味方がいるのに、孤の守りが効いています");
        ally.setPos(player.getX() + 9.0, player.getY(), player.getZ());
        check(helper, Math.abs(GearEffects.loneGuard(player, data, List.of(player, ally)) - 10.0) < EPSILON, "遠い味方を数えています");
        // 自動テストの人は世界の人の一覧にいないので、受けるダメージの倍率は「ひとり」のときになる
        check(helper, Math.abs(GearEffects.incomingMultiplier(player, data) - 0.9) < EPSILON,
                "ひとりのとき、受けるダメージが −10% になりません：" + GearEffects.incomingMultiplier(player, data));
        // 一式の効果（4つとも）：−5% と重なる
        player.setItemSlot(EquipmentSlot.HEAD, rolled("executor_knight_helm", Rarity.EPIC, 1.0, 0));
        player.setItemSlot(EquipmentSlot.LEGS, rolled("executor_knight_greaves", Rarity.EPIC, 1.0, 0));
        player.setItemSlot(EquipmentSlot.FEET, rolled("executor_knight_sabatons", Rarity.EPIC, 1.0, 0));
        LevelService.recompute(player, data);
        check(helper, Math.abs(GearEffects.incomingMultiplier(player, data) - 0.9 * 0.95) < RATIO_EPSILON,
                "執行者の一式（4つ）で、一式の効果の −5% が重なりません：" + GearEffects.incomingMultiplier(player, data));
        LevelService.setLevel(player, data, 63);
        check(helper, Math.abs(GearEffects.loneGuard(player, data, List.of(player)) - 0.0) < EPSILON, "レベルが足りないのに、孤の守りが効いています");
        LevelService.setLevel(player, data, 64);
        GearData.setDurability(mantle, def, 0);
        check(helper, Math.abs(GearEffects.loneGuard(player, data, List.of(player)) - 0.0) < EPSILON, "壊れた糸衣で、孤の守りが効いています");
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        LevelService.recompute(player, data);
        helper.succeed();
    }

    /** 特殊効果：欠け牙の大剣の「処刑」は、相手のHPが50%以下のときだけ与えるダメージ+12%。壊れると効かない。 */
    @GameTest(template = EMPTY)
    public static void gearExecuteEffect(GameTestHelper helper) {
        FakePlayer player = fake(helper, "execute");
        PlayerData data = knight(player, 10);
        ItemStack fang = rolled("chipped_fang_greatsword", Rarity.RARE, 1.0, 0);
        equip(player, data, fang, ItemStack.EMPTY);
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(1, 1, 1));
        try {
            mob.setEnemyHp(mob.getEnemyMaxHp());
            double full = GearEffects.outgoingMultiplier(player, mob, false);
            check(helper, Math.abs(full - 1.0) < EPSILON, "HPが満タンの相手に処刑が効いています：" + full);
            mob.setEnemyHp(mob.getEnemyMaxHp() * 0.4);
            double low = GearEffects.outgoingMultiplier(player, mob, false);
            check(helper, Math.abs(low - 1.12) < EPSILON, "HP40%の相手への処刑が+12%ではありません：" + low);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, true) - 1.12) < EPSILON,
                    "スキルの攻撃に処刑が効いていません");
            GearData.setDurability(fang, gearDef("chipped_fang_greatsword"), 0);
            check(helper, Math.abs(GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON, "壊れた大剣の処刑が効いています");
        } finally {
            mob.discard();
        }
        helper.succeed();
    }

    /**
     * 水門の鍵盾（3階のボスのレア装備・エピック）：ナイトの左手の盾。持つと防御とHPが上がり、
     * 固有効果「水の膜」で敵から受けるダメージ −6%。必要レベル（15。11月24日に7から）に届かない・壊れていると効かない。
     */
    @GameTest(template = EMPTY)
    public static void floodgateKeyShieldWaterVeil(GameTestHelper helper) {
        EquipmentDef def = gearDef("floodgate_key_shield");
        check(helper, def.rarity() == Rarity.EPIC, "水門の鍵盾がエピックではありません：" + def.rarity());
        check(helper, def.rare() && def.slot() == GearSlot.OFFHAND, "水門の鍵盾が「左手のレア装備」になっていません");
        check(helper, item("floodgate_key_shield") instanceof AmemaruShieldItem,
                "水門の鍵盾が盾のアイテムではありません");

        FakePlayer player = fake(helper, "floodgate");
        PlayerData data = knight(player, 15);
        double bareDefense = data.getStats().get(StatType.DEFENSE);
        check(helper, Math.abs(GearEffects.incomingMultiplier(player, data) - 1.0) < EPSILON, "盾を持つ前から、受けるダメージが減っています");
        ItemStack shield = rolled("floodgate_key_shield", Rarity.EPIC, 1.0, 0);
        equip(player, data, ItemStack.EMPTY, shield);
        check(helper, data.getStats().get(StatType.DEFENSE) > bareDefense, "水門の鍵盾で防御が上がっていません");
        double veil = GearEffects.incomingMultiplier(player, data);
        check(helper, Math.abs(veil - 0.94) < EPSILON, "水の膜で、受けるダメージが −6% になっていません：" + veil);

        // 必要レベルに届かないと効かない
        LevelService.setLevel(player, data, 14);
        LevelService.recompute(player, data);
        check(helper, Math.abs(GearEffects.incomingMultiplier(player, data) - 1.0) < EPSILON, "Lv14で水の膜が効いています");
        LevelService.setLevel(player, data, 15);
        // 壊れると効かない
        GearData.setDurability(player.getOffhandItem(), def, 0);
        LevelService.recompute(player, data);
        check(helper, Math.abs(GearEffects.incomingMultiplier(player, data) - 1.0) < EPSILON, "壊れた盾の水の膜が効いています");
        helper.succeed();
    }

    // ================================================================ 工房

    /** 生産職になる・作る（作り手の名前・熟練度）・強化（失敗しない）・修理（職人でなければ素材2倍）・生産職を変える。 */
    @GameTest(template = EMPTY)
    public static void workshopCraftEnhanceRepair(GameTestHelper helper) {
        FakePlayer smith = fake(helper, "smith");
        PlayerData data = data(smith);
        AdventureData adventure = data.getAdventure();
        smith.getInventory().clearContent();
        ResourceLocation recipe = id("workshop/ancient_stone_sword");
        ResourceLocation weaponsmith = id("weaponsmith");

        give(smith, "moss_iron", 5);
        give(smith, "crystal_shard", 2);
        check(helper, !WorkshopService.craft(smith, WorkshopType.WEAPON, recipe), "生産職でないのに作れました");
        check(helper, count(smith, "moss_iron") == 5, "作れなかったのに素材が減りました");
        check(helper, WorkshopService.chooseJob(smith, WorkshopType.WEAPON), "武器職人になれません");
        check(helper, weaponsmith.equals(adventure.productionJob()), "生産職が武器職人になっていません：" + adventure.productionJob());
        check(helper, WorkshopService.mastery(smith, data, WorkshopType.WEAPON) == 1, "最初の熟練度が1ではありません");
        check(helper, WorkshopService.mastery(smith, data, WorkshopType.ARMOR) == 0, "ほかの工房の熟練度が0ではありません");

        check(helper, WorkshopService.craft(smith, WorkshopType.WEAPON, recipe), "古代石の剣が作れません");
        check(helper, count(smith, "moss_iron") == 0 && count(smith, "crystal_shard") == 0, "素材（苔鉄5・結晶の欠片2）が使われていません");
        ItemStack made = find(smith, "ancient_stone_sword");
        check(helper, !made.isEmpty() && GearData.isRolled(made), "作った剣が持ち物にない、または抽選されていません");
        check(helper, smith.getGameProfile().getName().equals(GearData.crafterName(made)) && smith.getUUID().equals(GearData.crafterId(made)),
                "作った剣に作り手が入っていません：" + GearData.crafterName(made));
        check(helper, adventure.masteryExp(weaponsmith) == 10 && adventure.crafted() == 1,
                "熟練度の経験（10）・作った数（1）が合いません：" + adventure.masteryExp(weaponsmith) + "・" + adventure.crafted());
        check(helper, !WorkshopService.craft(smith, WorkshopType.WEAPON, recipe), "素材がないのに作れました");
        give(smith, "ancient_stone", 20);
        give(smith, "moss_iron", 20);
        check(helper, !WorkshopService.craft(smith, WorkshopType.ARMOR, id("workshop/ancient_stone_cuirass")),
                "武器職人が防具を作れました");
        smith.getInventory().clearContent();

        // 強化：+1は苔鉄1、+4は苔鉄4と結晶の欠片1。失敗しない
        EquipmentDef def = gearDef("ancient_stone_sword");
        check(helper, !WorkshopService.enhance(smith, WorkshopType.WEAPON, made), "素材がないのに強化できました");
        give(smith, "moss_iron", 1);
        check(helper, WorkshopService.enhance(smith, WorkshopType.WEAPON, made) && GearData.enhance(made) == 1, "+1に強化できません");
        check(helper, count(smith, "moss_iron") == 0, "+1の強化で苔鉄1が使われていません");
        GearData.setEnhance(made, 3);
        List<EquipmentDef.Cost> cost = WorkshopService.enhanceCost(made, def, EquipmentDefs.server().rules());
        check(helper, cost.size() == 2 && cost.get(0).count() == 4 && cost.get(1).count() == 1, "+4の強化の素材が苔鉄4・結晶の欠片1ではありません：" + cost);
        give(smith, "moss_iron", 4);
        give(smith, "crystal_shard", 1);
        check(helper, WorkshopService.enhance(smith, WorkshopType.WEAPON, made) && GearData.enhance(made) == 4, "+4に強化できません");
        check(helper, count(smith, "moss_iron") == 0 && count(smith, "crystal_shard") == 0, "+4の強化の素材が使われていません");
        GearData.setEnhance(made, 10);
        give(smith, "moss_iron", 20);
        give(smith, "crystal_shard", 20);
        check(helper, !WorkshopService.enhance(smith, WorkshopType.WEAPON, made) && GearData.enhance(made) == 10, "+10より上に強化できました");
        ItemStack cuirass = rolled("ancient_stone_cuirass", Rarity.COMMON, 1.0, 0);
        check(helper, !WorkshopService.enhance(smith, WorkshopType.ARMOR, cuirass), "武器職人が防具を強化できました");
        smith.getInventory().clearContent();

        // 修理：耐久が半分なら苔鉄2の半分＝1。職人でない人は2倍の2
        GearData.setDurability(made, def, 200);
        List<EquipmentDef.Cost> repair = WorkshopService.repairCost(made, def, WorkshopService.repairMultiplier(data, WorkshopType.WEAPON));
        check(helper, repair.size() == 1 && repair.get(0).count() == 1, "職人の修理の素材が苔鉄1ではありません：" + repair);
        FakePlayer stranger = fake(helper, "stranger");
        PlayerData strangerData = data(stranger);
        strangerData.getAdventure().setProductionJob(null);
        List<EquipmentDef.Cost> strangerCost = WorkshopService.repairCost(made, def,
                WorkshopService.repairMultiplier(strangerData, WorkshopType.WEAPON));
        check(helper, strangerCost.size() == 1 && strangerCost.get(0).count() == 2, "職人でない人の修理の素材が苔鉄2ではありません：" + strangerCost);
        check(helper, !WorkshopService.repair(smith, WorkshopType.WEAPON, made), "素材がないのに修理できました");
        give(smith, "moss_iron", 1);
        check(helper, WorkshopService.repair(smith, WorkshopType.WEAPON, made) && GearData.durability(made, def) == 400, "修理で耐久が400に戻りません");
        check(helper, count(smith, "moss_iron") == 0, "修理の素材が使われていません");
        check(helper, !WorkshopService.repair(smith, WorkshopType.WEAPON, made), "耐久が満タンなのに修理できました");

        // 生産職を変える：12月20日から、お試し期間（3日目まで）の後はノットがかかる（転職の証は要らない。詳しくは
        // WorkshopKeeperGameTests）。熟練度は職業ごとに別
        ProgressionData progression = ProgressionData.get(helper.getLevel().getServer());
        int originalDay = progression.day();
        try {
            progression.setDay(ServerConfig.JOB_CHANGE_FREE_UNTIL_DAY.get() + 5);
            jp.amemaru.lostconnection.economy.Wallet.set(smith, data, ServerConfig.PRODUCTION_CHANGE_KNOTS.get(), "gametest");
            check(helper, WorkshopService.chooseJob(smith, WorkshopType.ARMOR) && data.getKnots() == 0, "ノットを払って、防具職人に変えられません");
            check(helper, id("armorsmith").equals(adventure.productionJob()) && adventure.productionChanges() == 1,
                    "防具職人に変わっていない、または変えた回数が1ではありません");
            check(helper, WorkshopService.mastery(smith, data, WorkshopType.ARMOR) == 1 && adventure.masteryExp(id("armorsmith")) == 0,
                    "防具職人の熟練度が1から始まっていません（引き継いでいます）");
            check(helper, WorkshopService.mastery(smith, data, WorkshopType.WEAPON) == 0, "武器職人でなくなったのに武器の熟練度があります");
            progression.setDay(ServerConfig.JOB_CHANGE_FREE_UNTIL_DAY.get());
            check(helper, WorkshopService.chooseJob(smith, WorkshopType.WEAPON) && adventure.masteryExp(weaponsmith) == 10,
                    "武器職人に戻したとき、武器職人の熟練度の経験（10）が残っていません");
        } finally {
            progression.setDay(originalDay);
        }
        helper.succeed();
    }

    /** 熟練度：経験の表・章ごとの上限（第1章は3）・上限の手前で止まる・大成功の確率（5%＋差×4%、最大40%）。 */
    @GameTest(template = EMPTY)
    public static void productionMasteryRules(GameTestHelper helper) {
        ProductionRules rules = ProductionRules.current();
        check(helper, rules.level(0, 1) == 1 && rules.level(20, 1) == 2 && rules.level(50, 1) == 3, "熟練度1〜3の経験が0・20・50ではありません");
        check(helper, rules.level(100, 1) == 3 && rules.level(100, 2) == 4 && rules.level(950, 4) == 10,
                "章ごとの熟練度の上限（3・5・8・10）が効いていません");
        check(helper, rules.addExp(90, 50, 1) == 99, "第1章で、熟練度4の手前（99）で止まりません：" + rules.addExp(90, 50, 1));
        check(helper, rules.addExp(90, 50, 2) == 140, "第2章で経験が足されません");
        check(helper, Math.abs(rules.greatChance(1, 1) - 5.0) < EPSILON && Math.abs(rules.greatChance(3, 1) - 13.0) < EPSILON
                && Math.abs(rules.greatChance(10, 1) - 40.0) < EPSILON, "大成功の確率が5%・13%・40%ではありません");
        helper.succeed();
    }

    // ================================================================ アクセサリー

    /** 抽選：メインは「上限 × 70〜100%」、サブは1〜4個（30・40・25・5%）で重ならない。完璧はサブ4つが95%以上。 */
    @GameTest(template = EMPTY)
    public static void accessoryRollsFollowRules(GameTestHelper helper) {
        AccessoryRules rules = AccessoryRules.current();
        AccessoryDef ring = accessoryDef("moss_iron_battle_ring");
        check(helper, Math.abs(rules.mainCap(StatType.ATTACK, 3) - 12.0) < EPSILON && Math.abs(rules.mainCap(StatType.ATTACK, 1) - 4.8) < EPSILON,
                "攻撃のメインの上限が第3章12・第1章4.8ではありません");
        RandomSource random = RandomSource.create(1118L);
        int[] counts = new int[5];
        for (int i = 0; i < 2000; i++) {
            ItemStack stack = stack("moss_iron_battle_ring");
            AccessoryRoller.roll(stack, ring, rules, random, false, null, 0);
            AccessoryData.StatLine main = AccessoryData.main(stack);
            check(helper, main != null && main.type() == StatType.ATTACK, "戦いの指輪のメインが攻撃ではありません");
            check(helper, main.value() >= 4 && main.value() <= 5, "第1章の攻撃のメインが4〜5の外です：" + main.value());
            List<AccessoryData.StatLine> subs = AccessoryData.subs(stack);
            check(helper, subs.size() >= 1 && subs.size() <= 4, "サブの数が1〜4の外です：" + subs.size());
            counts[subs.size()]++;
            Set<StatType> seen = EnumSet.of(main.type());
            for (AccessoryData.StatLine sub : subs) {
                check(helper, seen.add(sub.type()), "サブがメインやほかのサブと重なっています：" + sub.type());
                double cap = sub.type().isPercent() ? Math.max(0.1, Math.round(rules.subCap(sub.type(), 1) * 10.0) / 10.0)
                        : Math.max(1.0, Math.round(rules.subCap(sub.type(), 1)));
                check(helper, Math.abs(sub.max() - cap) < EPSILON, sub.type() + " のサブの上限が " + cap + " ではありません：" + sub.max());
                check(helper, sub.value() >= sub.min() - EPSILON && sub.value() <= sub.max() + EPSILON,
                        sub.type() + " のサブが幅の外です：" + sub.value());
            }
            int quality = AccessoryData.quality(stack, rules);
            check(helper, quality >= 1 && quality <= 5 && AccessoryData.storedQuality(stack) == quality, "品質が記録されていません");
        }
        check(helper, counts[2] > counts[1] && counts[1] > counts[3] && counts[3] > counts[4] && counts[4] > 0,
                "サブの数の出やすさが2個>1個>3個>4個になっていません：1個" + counts[1] + "・2個" + counts[2] + "・3個" + counts[3]
                        + "・4個" + counts[4]);
        // 大成功：サブが一つ多い（2個以上）
        for (int i = 0; i < 200; i++) {
            ItemStack stack = stack("moss_iron_battle_ring");
            AccessoryRoller.roll(stack, ring, rules, random, true, null, 0);
            check(helper, AccessoryData.subs(stack).size() >= 2 && AccessoryData.isGreat(stack), "大成功のサブが2個以上ではありません");
        }
        // 完璧：サブ4つで、すべて95%以上
        ItemStack perfect = stack("moss_iron_battle_ring");
        AccessoryRoller.roll(perfect, ring, rules, random, false, null, 4);
        check(helper, AccessoryData.subs(perfect).size() == 4, "サブの数を4に決めて抽選できません");
        AccessoryRoller.forceRatio(perfect, rules, 1.0);
        check(helper, AccessoryData.isPerfect(perfect, rules) && AccessoryData.storedPerfect(perfect)
                && AccessoryData.quality(perfect, rules) == 5, "サブ4つ・100%が完璧（★5）になっていません");
        AccessoryRoller.forceRatio(perfect, rules, 0.6);
        check(helper, !AccessoryData.isPerfect(perfect, rules), "割合が低いのに完璧になっています");
        ItemStack three = stack("moss_iron_battle_ring");
        AccessoryRoller.roll(three, ring, rules, random, false, null, 3);
        AccessoryRoller.forceRatio(three, rules, 1.0);
        check(helper, !AccessoryData.isPerfect(three, rules), "サブ3つで完璧になっています");
        helper.succeed();
    }

    /** 付けると数値が足され、外すと戻る。指輪は2つ。留め具の枠は11日目から開く。 */
    @GameTest(template = EMPTY)
    public static void accessoriesAddStatsWhenWorn(GameTestHelper helper) {
        FakePlayer player = fake(helper, "accessory");
        PlayerData data = knight(player, 10);
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        expectStat(helper, data, StatType.ATTACK, 18, "何も付けないレベル10のナイト");
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        for (AccessorySlot slot : AccessorySlot.values()) {
            check(helper, handler.getCurios().containsKey(slot.curiosId()), "アクセサリーの枠がありません：" + slot.curiosId());
        }
        ICurioStacksHandler rings = handler.getCurios().get(AccessorySlot.RING.curiosId());
        check(helper, rings.getSlots() == 2, "指輪の枠が2つではありません：" + rings.getSlots());

        AccessoryRules rules = AccessoryRules.current();
        AccessoryDef def = accessoryDef("moss_iron_battle_ring");
        RandomSource random = RandomSource.create(77L);
        ItemStack first = stack("moss_iron_battle_ring");
        AccessoryRoller.roll(first, def, rules, random, false, null, 2);
        AccessoryRoller.forceRatio(first, rules, 1.0);
        ItemStack second = stack("moss_iron_battle_ring");
        AccessoryRoller.roll(second, def, rules, random, false, null, 1);
        AccessoryRoller.forceRatio(second, rules, 1.0);
        try {
            rings.getStacks().setStackInSlot(0, first);
            LevelService.recompute(player, data);
            expectStat(helper, data, StatType.ATTACK, 23, "戦いの指輪（攻撃+5）を1つ");
            rings.getStacks().setStackInSlot(1, second);
            LevelService.recompute(player, data);
            expectStat(helper, data, StatType.ATTACK, 28, "戦いの指輪（攻撃+5）を2つ");
            check(helper, AccessoryService.equipped(player).size() == 2, "付けているアクセサリーが2つではありません");
        } finally {
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            rings.getStacks().setStackInSlot(1, ItemStack.EMPTY);
        }
        LevelService.recompute(player, data);
        expectStat(helper, data, StatType.ATTACK, 18, "指輪を外した後");

        // 留め具：11日目から1枠
        ICurioStacksHandler clasp = handler.getCurios().get(AccessorySlot.CLASP.curiosId());
        ProgressionData progression = ProgressionData.get(helper.getLevel().getServer());
        int originalDay = progression.day();
        try {
            progression.setDay(1);
            AccessoryService.updateClaspSlot(player);
            clasp.update();
            check(helper, clasp.getSlots() == 0 && !AccessoryService.claspOpen(player), "1日目に留め具の枠が開いています");
            progression.setDay(ServerConfig.CLASP_UNLOCK_DAY.get());
            AccessoryService.updateClaspSlot(player);
            clasp.update();
            check(helper, clasp.getSlots() == 1 && AccessoryService.claspOpen(player),
                    ServerConfig.CLASP_UNLOCK_DAY.get() + "日目に留め具の枠が開いていません：" + clasp.getSlots());
        } finally {
            progression.setDay(originalDay);
            AccessoryService.updateClaspSlot(player);
            clasp.update();
        }
        helper.succeed();
    }

    /** 結晶果：1つでステータスポイント1つ分。上限（15）を超えては食べられない。 */
    @GameTest(template = EMPTY)
    public static void crystalFruitsRaiseStats(GameTestHelper helper) {
        FakePlayer player = fake(helper, "fruits");
        PlayerData data = knight(player, 10);
        data.getAdventure().setFruits(StatType.ATTACK, 0);
        equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        // 11月24日：レベル10のナイトの攻撃は18（レベルで上がるのは1レベルにつき0.9）
        expectStat(helper, data, StatType.ATTACK, 18, "結晶果を食べる前");
        ServerLevel level = helper.getLevel();
        try {
            ItemStack fruits = new ItemStack(item("crystal_fruit_crimson"), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, fruits);
            for (int i = 0; i < 3; i++) {
                player.getMainHandItem().getItem().use(level, player, InteractionHand.MAIN_HAND);
            }
            check(helper, data.getAdventure().fruits(StatType.ATTACK) == 3 && player.getMainHandItem().isEmpty(),
                    "紅の結晶果を3つ食べられていません：" + data.getAdventure().fruits(StatType.ATTACK));
            expectStat(helper, data, StatType.ATTACK, 21, "紅の結晶果を3つ（攻撃+1ずつ）");

            int cap = ServerConfig.FRUIT_CAP.get();
            data.getAdventure().setFruits(StatType.ATTACK, cap);
            ItemStack more = new ItemStack(item("crystal_fruit_crimson"));
            player.setItemInHand(InteractionHand.MAIN_HAND, more);
            InteractionResultHolder<ItemStack> result = more.getItem().use(level, player, InteractionHand.MAIN_HAND);
            check(helper, result.getResult() == InteractionResult.FAIL && more.getCount() == 1
                    && data.getAdventure().fruits(StatType.ATTACK) == cap, "上限（" + cap + "）を超えて食べられました");
        } finally {
            data.getAdventure().setFruits(StatType.ATTACK, 0);
            equip(player, data, ItemStack.EMPTY, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    /** 素早さ：基礎値を超えた1あたり、移動と攻撃の速さ+0.5%（最大25%）・回避0.2%（最大10%）。 */
    @GameTest(template = EMPTY)
    public static void speedRaisesMovementAndDodge(GameTestHelper helper) {
        FakePlayer player = fake(helper, "speed");
        PlayerData data = knight(player, 10);
        LevelService.resetAllocation(player, data);
        data.getAdventure().setFruits(StatType.SPEED, 0);
        LevelService.recompute(player, data);
        GrowthDef growth = GrowthRules.current();
        double baseMove = player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        try {
            check(helper, SpeedService.movePercent(data, growth) == 0 && SpeedService.dodgeChance(data, growth) == 0,
                    "素早さを上げていないのに素早さの効果があります");
            check(helper, Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - baseMove) < EPSILON, "移動の速さが変わっています");
            // 11月24日：ステータスの振り分けはなくなった。結晶果（1つで素早さ+1）で上げる
            data.getAdventure().setFruits(StatType.SPEED, 20);
            LevelService.recompute(player, data);
            check(helper, Math.abs(SpeedService.movePercent(data, growth) - 10.0) < EPSILON
                    && Math.abs(SpeedService.attackSpeedPercent(data, growth) - 10.0) < EPSILON
                    && Math.abs(SpeedService.dodgeChance(data, growth) - 4.0) < EPSILON, "素早さ+20で、移動・攻撃+10%・回避4%になっていません");
            check(helper, Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - baseMove * 1.10) < 1.0E-4,
                    "移動の速さの属性が+10%になっていません：" + player.getAttributeValue(Attributes.MOVEMENT_SPEED));
            data.getAdventure().setFruits(StatType.SPEED, 100);
            LevelService.recompute(player, data);
            check(helper, Math.abs(SpeedService.movePercent(data, growth) - 25.0) < EPSILON
                    && Math.abs(SpeedService.dodgeChance(data, growth) - 10.0) < EPSILON, "素早さの効果の上限（25%・10%）が効いていません");
        } finally {
            data.getAdventure().setFruits(StatType.SPEED, 0);
            LevelService.resetAllocation(player, data);
            LevelService.recompute(player, data);
        }
        check(helper, Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - baseMove) < EPSILON, "素早さを戻しても移動の速さが戻りません");
        helper.succeed();
    }

    // ================================================================ 成長（章の上限・結晶の欠片・追いつき補正）

    /**
     * 章の上限（11月24日：30・55・80・100）と、12月24日（ご回答「日ごとの上限にする」）からの日ごとの上限（その日に開く階の
     * おすすめのレベルの上限。1日目Lv8・2日目Lv13…20日目Lv86。エピローグの間は章の上限）。あふれた経験値は200ごとに結晶の欠片に
     * なる。中央値と追いつき補正。
     */
    @GameTest(template = EMPTY)
    public static void levelCapShardsAndCatchUp(GameTestHelper helper) {
        GrowthDef growth = GrowthRules.current();
        check(helper, growth.chapterForDay(1) == 1 && growth.chapterForDay(5) == 1 && growth.chapterForDay(6) == 2
                && growth.chapterForDay(11) == 3 && growth.chapterForDay(16) == 4 && growth.chapterForDay(20) == 4, "日と章の対応が違います");
        check(helper, growth.levelCap(1) == 30 && growth.levelCap(2) == 55 && growth.levelCap(3) == 80 && growth.levelCap(4) == 100,
                "章のレベルの上限が30・55・80・100ではありません");
        check(helper, growth.dayCapCount() == 20 && growth.dayCap(1) == 8 && growth.dayCap(2) == 13 && growth.dayCap(5) == 26
                        && growth.dayCap(6) == 31 && growth.dayCap(19) == 83 && growth.dayCap(20) == 86 && growth.dayCap(21) == 86,
                "日ごとのレベルの上限が、1日目8・2日目13・5日目26・6日目31・19日目83・20日目86ではありません");
        for (int day = 1; day <= 20; day++) {
            jp.amemaru.lostconnection.tower.FloorDef floorDef = jp.amemaru.lostconnection.tower.FloorDefs.byNumber(day);
            check(helper, floorDef != null && floorDef.recommendedMax() == growth.dayCap(day),
                    day + "日目のレベルの上限が、" + day + "階のおすすめのレベルの上限と違います：" + growth.dayCap(day));
            check(helper, growth.dayCap(day) <= growth.levelCap(growth.chapterForDay(day)), day + "日目の上限が章の上限を超えています");
        }
        // 11月24日：レベルの幅が倍になったので、追いつき補正のレベル差も倍に
        check(helper, growth.catchUpBonus(9) == 0 && growth.catchUpBonus(10) == 50 && growth.catchUpBonus(19) == 50
                && growth.catchUpBonus(20) == 100, "追いつき補正が「10以上低い+50%・20以上低い+100%」ではありません");

        ProgressionData sample = ProgressionData.load(new CompoundTag());
        check(helper, sample.medianLevel() == 1, "記録がないときの中央値が1ではありません");
        sample.recordLevel(UUID.randomUUID(), 10);
        sample.recordLevel(UUID.randomUUID(), 30);
        sample.recordLevel(UUID.randomUUID(), 20);
        check(helper, sample.medianLevel() == 20, "3人の中央値が20ではありません：" + sample.medianLevel());
        sample.recordLevel(UUID.randomUUID(), 40);
        check(helper, sample.medianLevel() == 20, "4人の中央値（低い方）が20ではありません：" + sample.medianLevel());

        FakePlayer player = fake(helper, "level_cap");
        PlayerData data = data(player);
        player.getInventory().clearContent();
        data.getAdventure().setOverflowExp(0);
        ProgressionData progression = ProgressionData.get(helper.getLevel().getServer());
        net.minecraft.server.MinecraftServer server = helper.getLevel().getServer();
        int originalDay = progression.day();
        boolean originalEpilogue = progression.epilogue();
        long originalSince = progression.epilogueSince();
        try {
            // 12月24日：1日目はLv8（1階のおすすめの上限）で止まる
            progression.setEpilogue(false, 0L);
            progression.setDay(1);
            check(helper, ProgressionData.currentLevelCap(server) == 8, "1日目のレベルの上限が8ではありません：" + ProgressionData.currentLevelCap(server));
            LevelService.setLevel(player, data, 8);
            LevelService.addExp(player, data, 450, LevelService.ExpSource.ADMIN);
            check(helper, data.getLevel() == 8 && data.getExp() == 0, "1日目にLv8を超えました：Lv" + data.getLevel());
            check(helper, count(player, ModItems.CRYSTAL_SHARD.get()) == 2 && data.getAdventure().overflowExp() == 50,
                    "あふれた経験値450が、結晶の欠片2つと残り50になっていません：" + count(player, ModItems.CRYSTAL_SHARD.get())
                            + "・" + data.getAdventure().overflowExp());
            LevelService.setLevel(player, data, 7);
            LevelService.addExp(player, data, growth.expToNext(7) + 300L, LevelService.ExpSource.ADMIN);
            check(helper, data.getLevel() == 8 && data.getAdventure().overflowExp() == 150,
                    "上限に届いた残りの経験値が結晶の欠片の分に回っていません：Lv" + data.getLevel() + "・" + data.getAdventure().overflowExp());

            // 2日目はLv13まで
            progression.setDay(2);
            LevelService.setLevel(player, data, 8);
            LevelService.addExp(player, data, growth.expToNext(8), LevelService.ExpSource.ADMIN);
            check(helper, data.getLevel() == 9, "2日目にLv9へ上がりません：Lv" + data.getLevel());
            check(helper, ProgressionData.currentLevelCap(server) == 13, "2日目のレベルの上限が13ではありません");

            // 6日目は第2章でも、日ごとの上限のLv31まで
            progression.setDay(6);
            LevelService.setLevel(player, data, 30);
            LevelService.addExp(player, data, growth.expToNext(30), LevelService.ExpSource.ADMIN);
            check(helper, data.getLevel() == 31 && ProgressionData.currentLevelCap(server) == 31,
                    "6日目にLv31まで上がらないか、上限が31ではありません：Lv" + data.getLevel());

            // 20日目はLv86。エピローグの間は章の上限（Lv100）まで【補完】
            progression.setDay(20);
            check(helper, ProgressionData.currentLevelCap(server) == 86, "20日目のレベルの上限が86ではありません");
            progression.setEpilogue(true, System.currentTimeMillis());
            check(helper, ProgressionData.currentLevelCap(server) == 100, "エピローグの間のレベルの上限が100ではありません");
        } finally {
            progression.setEpilogue(originalEpilogue, originalSince);
            progression.setDay(originalDay);
            data.getAdventure().setOverflowExp(0);
        }
        helper.succeed();
    }

    // ================================================================ 敵・ドロップ

    /** 倒した人に経験値・図鑑の記録・その人だけのドロップ。ドロップはほかの人には見えず、拾えない。 */
    @GameTest(template = EMPTY)
    public static void enemyDropsBelongToKiller(GameTestHelper helper) {
        FakePlayer hunter = fake(helper, "hunter");
        FakePlayer other = fake(helper, "bystander");
        PlayerData data = data(hunter);
        hunter.getInventory().clearContent();
        LevelService.setLevel(hunter, data, 1);
        ResourceLocation enemyId = id("tsunomofu");
        int killsBefore = data.getAdventure().bestiary(enemyId) == null ? 0 : data.getAdventure().bestiary(enemyId).kills();
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(1, 1, 1));
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16.0);
        // 12月8日：となりのテストの落とし物（ほかの人の持ち物）を数えない。ここで出した落とし物だけを見る（前からあった物は、
        // 消さずに残す）。テストがふえて並びが変わると、となりに落とし物を出すテストが来ることがある
        Set<UUID> before = new java.util.HashSet<>();
        for (LootItemEntity drop : helper.getLevel().getEntitiesOfClass(LootItemEntity.class, area)) {
            before.add(drop.getUUID());
        }
        try {
            mob.onDamagedBy(hunter, 40.0);
            check(helper, mob.contributions().containsKey(hunter.getUUID()), "攻撃を当てた人が記録されていません");
            // ふつうのドロップは確率なので、10回倒して1つも出ないことはまずない（約0.00005%）
            for (int i = 0; i < 10; i++) {
                DropService.onEnemyDeath(mob, hunter.damageSources().playerAttack(hunter));
            }
            AdventureData.BestiaryEntry entry = data.getAdventure().bestiary(enemyId);
            check(helper, entry != null && entry.kills() == killsBefore + 10, "図鑑の倒した数が10増えていません");
            check(helper, data.getLevel() > 1 || data.getExp() > 0, "経験値が入っていません");
            List<LootItemEntity> drops = helper.getLevel().getEntitiesOfClass(LootItemEntity.class, area, d -> !before.contains(d.getUUID()));
            check(helper, !drops.isEmpty(), "ドロップが1つも出ていません");
            for (LootItemEntity drop : drops) {
                check(helper, hunter.getUUID().equals(drop.owner()) && drop.visibleTo(hunter) && !drop.visibleTo(other),
                        "ドロップの持ち主が倒した人ではありません：" + drop.owner());
                ResourceLocation item = ForgeRegistries.ITEMS.getKey(drop.getItem().getItem());
                check(helper, entry.drops().contains(item), "図鑑に手に入れた品が記録されていません：" + item);
            }
            LootItemEntity first = drops.get(0);
            first.setNoPickUpDelay();
            Item dropped = first.getItem().getItem();
            first.playerTouch(other);
            check(helper, count(other, dropped) == 0 && first.isAlive(), "ほかの人がドロップを拾えました");
            first.playerTouch(hunter);
            check(helper, count(hunter, dropped) > 0, "倒した人がドロップを拾えません");
        } finally {
            mob.discard();
            for (LootItemEntity drop : helper.getLevel().getEntitiesOfClass(LootItemEntity.class, area, d -> !before.contains(d.getUUID()))) {
                drop.discard();
            }
        }
        helper.succeed();
    }

    /**
     * 12月5日のご要望「何個かの層にレアモンスター（ドロップなし・倒した時の経験値を高く）」：6つの階の「きらめく」個体。見た目はもとの敵、
     * ドロップなし、経験値はもとの敵の20倍、分かれない。その階でもとの敵が湧くとき、2%で入れかわる（数えて確かめる）。倒すと
     * 経験値が入り、ドロップは1つも出ない。
     */
    @GameTest(template = EMPTY)
    public static void rareEnemiesGiveExpWithoutDrops(GameTestHelper helper) {
        String[][] pairs = {{"tsunomofu", "shining_tsunomofu"}, {"yodomi_slime", "shining_yodomi_slime"}, {"frost_wolf", "shining_frost_wolf"},
                {"frost_hound", "shining_frost_hound"}, {"molten_slime", "shining_molten_slime"}, {"lacuna_mass", "shining_lacuna_mass"}};
        for (String[] pair : pairs) {
            EnemyDef base = EnemyDefs.get(id(pair[0]));
            EnemyDef rare = EnemyDefs.get(id(pair[1]));
            check(helper, base != null && rare != null, pair[1] + "：レアモンスターの定義がありません");
            check(helper, rare.entity().equals(id(pair[0])) && rare.floor() == base.floor(), pair[1] + "：見た目か階が、もとの敵と違います");
            check(helper, rare.lootTable() == null && rare.rare().isEmpty(), pair[1] + "：ドロップがあります");
            check(helper, rare.exp() >= base.exp() * 10, pair[1] + "：経験値が高くありません：" + rare.exp());
            check(helper, rare.behavior("split", 0.0) == 0.0, pair[1] + "：倒すと分かれます");
            check(helper, EnemyDefs.isRare(rare) && !EnemyDefs.isRare(base) && EnemyDefs.rareFor(id(pair[0]), base.floor()).contains(rare)
                    && EnemyDefs.rareFor(id(pair[0]), base.floor() + 1).isEmpty(), pair[1] + "：その階のもとの敵の代わりに出ません");
        }
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(1205L);
        int rolled = 0;
        for (int i = 0; i < 10000; i++) {
            if (jp.amemaru.lostconnection.tower.FloorSpawner.rollRare(id("tsunomofu"), 1, random) != null) {
                rolled++;
            }
        }
        check(helper, rolled >= 100 && rolled <= 320, "きらめくツノモフの出る割合が2%ほどではありません：" + rolled + "/10000");
        check(helper, jp.amemaru.lostconnection.tower.FloorSpawner.rollRare(id("crystal_bee"), 1, random) == null, "レアのない敵にレアが出ました");

        FakePlayer hunter = fake(helper, "rare_hunter");
        PlayerData data = data(hunter);
        hunter.getInventory().clearContent();
        LevelService.setLevel(hunter, data, 1);
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(1, 1, 1));
        mob.setVariant(id("shining_tsunomofu"));
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16.0);
        try {
            check(helper, mob.def() != null && id("shining_tsunomofu").equals(mob.def().id()), "きらめくツノモフになりません");
            mob.onDamagedBy(hunter, 40.0);
            for (int i = 0; i < 5; i++) {
                DropService.onEnemyDeath(mob, hunter.damageSources().playerAttack(hunter));
            }
            check(helper, data.getLevel() > 1, "きらめくツノモフを倒しても、経験値が入りません：Lv" + data.getLevel());
            List<LootItemEntity> drops = helper.getLevel().getEntitiesOfClass(LootItemEntity.class, area,
                    d -> hunter.getUUID().equals(d.owner()));
            check(helper, drops.isEmpty(), "きらめくツノモフからドロップが出ました：" + drops.size());
        } finally {
            mob.discard();
        }
        helper.succeed();
    }

    /** レアドロップの確率（定義 × 倍率 × 天井）・天井の数え方・告知の境目・経験値の山分け。 */
    @GameTest(template = EMPTY)
    public static void rareDropChanceAndPity(GameTestHelper helper) {
        EnemyDef wolf = EnemyDefs.forType(ModEntities.KAKEKIBA_WOLF.get());
        check(helper, wolf != null && !wolf.rare().isEmpty(), "欠け牙の狼のレアドロップがありません");
        EnemyDef.RareDrop fang = wolf.rare().get(0);
        check(helper, fang.item().equals(id("chipped_fang_greatsword")) && Math.abs(fang.chance() - 0.8) < EPSILON,
                "欠け牙の大剣のレアドロップが0.8%ではありません");
        double multiplier = ServerConfig.RARE_DROP_MULTIPLIER.get();
        double step = ServerConfig.PITY_STEP.get();
        check(helper, Math.abs(DropService.rareChance(fang, 0) - 0.8 * multiplier) < EPSILON, "天井なしの確率が違います");
        check(helper, Math.abs(DropService.rareChance(fang, 5) - 0.8 * multiplier * (1.0 + 5 * step / 100.0)) < EPSILON,
                "5回外れた後の確率が違います（外れるたびに+" + step + "%）");
        check(helper, DropService.nextPity(3, false) == 4 && DropService.nextPity(3, true) == 0, "天井の数え方が違います");
        check(helper, DropService.announces(0.8) && DropService.announces(ServerConfig.RARE_ANNOUNCE_THRESHOLD.get())
                && !DropService.announces(ServerConfig.RARE_ANNOUNCE_THRESHOLD.get() + 0.1), "告知の境目（3%以下）が違います");
        check(helper, DropService.expShare(7, 1) == 7 && DropService.expShare(7, 2) == 4 && DropService.expShare(6, 4) == 2
                && DropService.expShare(0, 3) == 0, "経験値の山分け（人数で割って切り上げ）が違います");
        helper.succeed();
    }

    /** 敵視：与えたダメージの多い人が上。挑発した人は一番上に置かれ、狙われる。 */
    @GameTest(template = EMPTY)
    public static void enemyThreatAndTaunt(GameTestHelper helper) {
        FakePlayer tank = fake(helper, "tank");
        FakePlayer dealer = fake(helper, "dealer");
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.KAKEKIBA_WOLF.get(), new BlockPos(1, 1, 1));
        try {
            mob.onDamagedBy(tank, 10.0);
            mob.onDamagedBy(dealer, 30.0);
            check(helper, mob.threatOf(dealer.getUUID()) > mob.threatOf(tank.getUUID()), "ダメージの多い人の敵視が上になっていません");
            check(helper, mob.contributions().size() == 2, "攻撃を当てた2人が記録されていません");
            mob.onTaunted(tank);
            check(helper, mob.threatOf(tank.getUUID()) > mob.threatOf(dealer.getUUID()), "挑発した人の敵視が一番上になっていません");
            check(helper, mob.getTarget() == tank, "挑発した人を狙っていません");
        } finally {
            mob.discard();
        }
        helper.succeed();
    }

    /**
     * 戻る仕組み（11月22日に作り直し）：戦っている間は、押し出されて離れても戻らない。戻るのは、離れすぎてしばらく戦っていない
     * ときか、相手を見失ったとき。戻る間も攻撃は当たり、打たれると戻るのをやめて戦い直す（HPはそのまま）。打たれずに戻れたら満タン。
     */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void enemyLeashOnlyWhenQuiet(GameTestHelper helper) {
        double leash = 28.0;
        check(helper, AmemaruMob.leashDecision(40 * 40, leash, 10, true) == AmemaruMob.LEASH_STAY,
                "戦っている間に押し出されて離れただけで、戻ろうとします");
        check(helper, AmemaruMob.leashDecision(40 * 40, leash, 20 * 6, true) == AmemaruMob.LEASH_RETURN,
                "離れすぎて5秒戦っていないのに、戻りません");
        check(helper, AmemaruMob.leashDecision(60 * 60, leash, 20 * 3, true) == AmemaruMob.LEASH_RETURN,
                "ひどく離れすぎて2秒戦っていないのに、戻りません");
        check(helper, AmemaruMob.leashDecision(10 * 10, leash, 20 * 60, true) == AmemaruMob.LEASH_STAY,
                "戦い始めた所の近くで相手がいるのに、戻ります");
        check(helper, AmemaruMob.leashDecision(20 * 20, leash, 20, false) == AmemaruMob.LEASH_STAY,
                "相手を見失ってすぐに戻ります（3秒待つ）");
        check(helper, AmemaruMob.leashDecision(20 * 20, leash, 20 * 4, false) == AmemaruMob.LEASH_RETURN,
                "相手を見失っても戻りません");
        check(helper, AmemaruMob.leashDecision(2 * 2, leash, 20 * 4, false) == AmemaruMob.LEASH_FINISH_HERE,
                "戦い始めた所のそばで見失ったのに、歩いて戻ろうとします");
        FakePlayer hunter = fake(helper, "leash");
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(1, 1, 1));
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    double max = mob.getEnemyMaxHp();
                    mob.onDamagedBy(hunter, 5.0);
                    mob.applyCustomDamage(max / 2.0);
                    mob.startReturn();
                    check(helper, mob.isReturning(), "戻り始めません");
                    check(helper, !mob.isInvulnerableTo(mob.damageSources().playerAttack(hunter)), "戻る間に、攻撃が当たりません");
                    mob.onDamagedBy(hunter, 1.0);
                    check(helper, !mob.isReturning() && Math.abs(mob.getEnemyHp() - max / 2.0) < 0.01,
                            "打たれても戻り続けるか、HPが戻りました：" + mob.getEnemyHp() + "/" + max);
                    // 打たれずに戻る（戦い始めた所にいるので、すぐ着く）
                    mob.startReturn();
                })
                .thenExecuteAfter(5, () -> {
                    check(helper, !mob.isReturning() && Math.abs(mob.getEnemyHp() - mob.getEnemyMaxHp()) < 0.01,
                            "戻り終えても、HPが満タンになりません：" + mob.getEnemyHp());
                    mob.discard();
                })
                .thenSucceed();
    }

    /** 敵のHP：定義のHP × config の倍率。独自のHPの割合が、バニラの体力にも映る。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void enemyHpScalesAndMirrors(GameTestHelper helper) {
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.ISHIKURE_SOLDIER.get(), new BlockPos(1, 1, 1));
        EnemyDef def = EnemyDefs.forType(ModEntities.ISHIKURE_SOLDIER.get());
        // 12月9日：石くれ兵は雑魚なので、雑魚だけのHPの倍率もかかる
        double max = def.hp() * ServerConfig.ENEMY_HP_MULTIPLIER.get() * ServerConfig.FIELD_ENEMY_HP_MULTIPLIER.get();
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    check(helper, Math.abs(mob.getEnemyMaxHp() - max) < 0.01 && Math.abs(mob.getEnemyHp() - max) < 0.01,
                            "石くれ兵のHPが定義の " + max + " ではありません：" + mob.getEnemyHp() + "/" + mob.getEnemyMaxHp());
                    mob.applyCustomDamage(max / 2.0);
                })
                .thenExecuteAfter(3, () -> {
                    double ratio = mob.getHealth() / mob.getMaxHealth();
                    check(helper, Math.abs(ratio - 0.5) < 0.01, "バニラの体力の割合が独自のHPの割合（50%）と合いません：" + ratio);
                    mob.discard();
                })
                .thenSucceed();
    }

    /** 冒険のデータ（結晶果・生産職・熟練度・図鑑・天井・表示・称号）が、保存して読み直しても同じ。 */
    @GameTest(template = EMPTY)
    public static void adventureDataSurvivesSave(GameTestHelper helper) {
        AdventureData data = new AdventureData(() -> {
        });
        data.setFruits(StatType.ATTACK, 3);
        data.setFruits(StatType.HP, 7);
        data.setProductionJob(id("jeweler"));
        data.setMasteryExp(id("jeweler"), 123);
        data.addCrafted(4);
        data.recordKill(id("tsunomofu"));
        data.recordKill(id("tsunomofu"));
        data.recordDrop(id("tsunomofu"), id("tsunomofu_fluff"));
        data.setPity(id("kakekiba_wolf"), 6);
        data.setAccessoryVisible(AccessorySlot.NECKLACE.ordinal(), false);
        data.setOverflowExp(77);
        data.addPendingTitle(AccessoryService.PERFECT_TITLE);

        AdventureData loaded = new AdventureData(() -> {
        });
        loaded.load(data.save());
        check(helper, loaded.fruits(StatType.ATTACK) == 3 && loaded.fruits(StatType.HP) == 7, "結晶果が保存されていません");
        check(helper, id("jeweler").equals(loaded.productionJob()) && loaded.masteryExp(id("jeweler")) == 123 && loaded.crafted() == 4,
                "生産職・熟練度・作った数が保存されていません");
        AdventureData.BestiaryEntry entry = loaded.bestiary(id("tsunomofu"));
        check(helper, entry != null && entry.kills() == 2 && entry.drops().contains(id("tsunomofu_fluff")), "図鑑が保存されていません");
        check(helper, loaded.pity(id("kakekiba_wolf")) == 6, "天井の数が保存されていません");
        check(helper, !loaded.accessoryVisible(AccessorySlot.NECKLACE.ordinal()) && loaded.accessoryVisible(AccessorySlot.CHARM.ordinal()),
                "アクセサリーの表示が保存されていません");
        check(helper, loaded.overflowExp() == 77 && loaded.pendingTitles().contains(AccessoryService.PERFECT_TITLE),
                "あふれた経験値・預かっている称号が保存されていません");
        helper.succeed();
    }

    // ================================================================ 共通

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am3_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-phase3:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    /** そのレベルのナイト（持ち物は空）。 */
    private static PlayerData knight(ServerPlayer player, int level) {
        PlayerData data = data(player);
        LevelService.setLevel(player, data, level);
        JobService.setJobForced(player, data, job("knight"));
        player.getInventory().clearContent();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        LevelService.recompute(player, data);
        return data;
    }

    private static void equip(ServerPlayer player, PlayerData data, ItemStack main, ItemStack off) {
        player.setItemSlot(EquipmentSlot.MAINHAND, main);
        player.setItemSlot(EquipmentSlot.OFFHAND, off);
        LevelService.recompute(player, data);
    }

    private static ResourceLocation id(String path) {
        return AmemaruMod.id(path);
    }

    private static Item item(String path) {
        Item item = ForgeRegistries.ITEMS.getValue(id(path));
        if (item == null || !id(path).equals(ForgeRegistries.ITEMS.getKey(item))) {
            throw new GameTestAssertException("アイテムが見つかりません：" + path);
        }
        return item;
    }

    private static ItemStack stack(String path) {
        return new ItemStack(item(path));
    }

    private static EquipmentDef gearDef(String path) {
        EquipmentDef def = EquipmentDefs.server().get(id(path));
        if (def == null) {
            throw new GameTestAssertException("装備の定義が見つかりません：" + path);
        }
        return def;
    }

    private static AccessoryDef accessoryDef(String path) {
        AccessoryDef def = AccessoryDefs.get(item(path));
        if (def == null) {
            throw new GameTestAssertException("アクセサリーの定義が見つかりません：" + path);
        }
        return def;
    }

    /** レアリティ・割合・強化を決めた装備（12月22日：数値を決めて確かめるので、サブステータスは消す）。 */
    private static ItemStack rolled(String path, Rarity rarity, double ratio, int enhance) {
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = gearDef(path);
        ItemStack stack = stack(path);
        GearData.roll(stack, def, snapshot.rules(), RandomSource.create(1L), rarity, false, null);
        GearData.setAllRatios(stack, def, ratio);
        GearData.setEnhance(stack, enhance);
        GearData.setSubs(stack, java.util.List.of());
        return stack;
    }

    private static JobDef job(String name) {
        JobDef job = SkillRegistry.get().job(id(name));
        if (job == null) {
            throw new GameTestAssertException("職業が見つかりません：" + name);
        }
        return job;
    }

    private static void give(ServerPlayer player, String path, int count) {
        player.getInventory().add(new ItemStack(item(path), count));
    }

    private static int count(ServerPlayer player, String path) {
        return count(player, item(path));
    }

    private static int count(ServerPlayer player, Item item) {
        return WorkshopService.count(player, item);
    }

    private static ItemStack find(ServerPlayer player, String path) {
        Item item = item(path);
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void expectValue(GameTestHelper helper, ItemStack stack, EquipmentDef def, double expected, String label) {
        double value = GearData.value(stack, StatType.ATTACK, def, EquipmentDefs.server().rules());
        check(helper, Math.abs(value - expected) < EPSILON, label + "の攻撃が " + expected + " ではありません：" + value);
    }

    private static void expectStat(GameTestHelper helper, PlayerData data, StatType type, double expected, String label) {
        double actual = data.getStats().get(type);
        check(helper, Math.abs(actual - expected) < EPSILON, label + "：" + type.id() + " が " + expected + " ではありません：" + actual);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }
}
