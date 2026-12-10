package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryData;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessoryRefine;
import jp.amemaru.lostconnection.accessory.AccessoryRoller;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.accessory.AccessorySlot;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.boss.Executor;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.equipment.StarChart;
import jp.amemaru.lostconnection.equipment.UniqueGifts;
import jp.amemaru.lostconnection.equipment.UniqueService;
import jp.amemaru.lostconnection.fishing.FishDef;
import jp.amemaru.lostconnection.fishing.FishingService;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.social.EmoteService;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.DecipherService;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.finale.EndingService;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 23章のユニーク装備のうち、まだなかった8つ（12月7日。その19の3の5）の自動テスト：断ち切れぬ糸巻き・観測者のまなざし・おかえりのしおり・
 * ポッカの五十年竿・幸運の結び目・真眼の拡大鏡・古代語の眼鏡「第一頁」・虹橋の旗。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LostUniqueGameTests {
    private static final String EMPTY = "empty3x3x3";

    private LostUniqueGameTests() {
    }

    /** データ：17のユニークすべてに品がある。8つの定義（効果の種類）・ウィザードの武器のタグ・隠し文字20・エルネストの会話。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void lostUniqueData(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (UniqueService.Entry e : UniqueService.ENTRIES) {
            check(helper, !e.items().isEmpty(), e.id() + " に品がありません");
            for (ResourceLocation id : e.items()) {
                check(helper, ForgeRegistries.ITEMS.containsKey(id), e.id() + " の品がありません：" + id);
            }
        }
        Map<ResourceLocation, SpecialEffect.Type> accessories = Map.of(UniqueGifts.SPOOL, SpecialEffect.Type.FAR_RETIE,
                UniqueGifts.BOOKMARK, SpecialEffect.Type.HOME_RETURN, UniqueGifts.KNOT, SpecialEffect.Type.PARTY_RARE,
                UniqueGifts.BANNER, SpecialEffect.Type.CHEER);
        for (Map.Entry<ResourceLocation, SpecialEffect.Type> e : accessories.entrySet()) {
            AccessoryDef def = AccessoryDefs.get(item(e.getKey()));
            check(helper, def != null && def.rarity() == Rarity.UNIQUE && def.effects().stream().anyMatch(x -> x.type() == e.getValue()),
                    e.getKey() + " の定義（ユニーク・" + e.getValue().id() + "）がちがいます");
        }
        check(helper, AccessoryDefs.get(item(UniqueGifts.SPOOL)).slot() == AccessorySlot.BRACELET
                && AccessoryDefs.get(item(UniqueGifts.BOOKMARK)).slot() == AccessorySlot.CHARM
                && AccessoryDefs.get(item(UniqueGifts.KNOT)).slot() == AccessorySlot.CHARM
                && AccessoryDefs.get(item(UniqueGifts.BANNER)).slot() == AccessorySlot.CLASP, "アクセサリーの枠が 0-A 23章とちがいます");
        EquipmentDef gaze = EquipmentDefs.server().get(new ItemStack(item(UniqueGifts.GAZE)));
        check(helper, gaze != null && gaze.rarity() == Rarity.UNIQUE && gaze.jobs().contains(AmemaruMod.id("wizard"))
                && gaze.effects().stream().anyMatch(x -> x.type() == SpecialEffect.Type.STAR_CHART && Math.abs(x.percent() - 0.5) < 1.0E-6),
                "観測者のまなざしの定義（ウィザードの杖・星図展開0.5秒）がちがいます");
        check(helper, new ItemStack(item(UniqueGifts.GAZE)).is(net.minecraft.tags.ItemTags.create(AmemaruMod.id("weapons/wizard"))),
                "観測者のまなざしが、ウィザードの武器のタグにありません");
        EquipmentDef page = EquipmentDefs.server().get(new ItemStack(item(UniqueGifts.FIRST_PAGE)));
        check(helper, page != null && page.jobs().isEmpty() && page.effects().stream().anyMatch(x -> x.type() == SpecialEffect.Type.DECIPHER),
                "古代語の眼鏡「第一頁」の定義（頭・どの職業でも・解読）がちがいます");
        check(helper, item(UniqueGifts.ROD) instanceof net.minecraft.world.item.FishingRodItem, "ポッカの五十年竿が、釣り竿ではありません");
        check(helper, item(UniqueGifts.BOOKMARK) instanceof jp.amemaru.lostconnection.accessory.BookmarkItem,
                "おかえりのしおりが、右クリックで使えるお守りではありません");
        check(helper, DecipherService.count(server) == 20, "隠し文字が20ではありません：" + DecipherService.count(server));
        check(helper, DecipherService.hiddenText(server, 15, "観測装置の銘") != null, "15階の観測装置の銘に、隠し文字がありません");
        check(helper, DialogueDefs.get(AmemaruMod.id("ernesto/first_page")) != null, "エルネストの会話「第一頁」がありません");
        helper.succeed();
    }

    /** 最初の一人にだけ：おかえりのしおり（取引不可：品に本人専用の印）・台帳・サーバーの物語フラグ。台帳から消すとフラグも消える。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void giftsGoToTheFirstOnly(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper.getLevel(), "gift_a");
        FakePlayer b = fake(helper.getLevel(), "gift_b");
        String id = "okaeri_bookmark";
        forget(server, id, a, b);
        try {
            check(helper, UniqueGifts.giveBookmark(a), "最初の人に、おかえりのしおりが渡りません");
            check(helper, !UniqueGifts.giveBookmark(b), "2人目にも、おかえりのしおりが渡りました");
            check(helper, a.getUUID().equals(UniqueService.Ledger.get(server).holder(id)), "台帳の持ち主が、最初の人ではありません");
            ItemStack got = find(a, UniqueGifts.BOOKMARK);
            check(helper, !got.isEmpty() && got.getTagElement(UniqueService.TAG) != null && got.getTag().getBoolean(GearData.BOUND),
                    "渡したしおりに、台帳の番号と本人専用の印がありません");
            check(helper, StoryState.get(server).has(UniqueGifts.givenFlag(id)), "渡しても、サーバーの物語フラグが立ちません");
            UniqueService.Ledger.get(server).forget(id);
            UniqueGifts.onForgotten(server, id);
            check(helper, !StoryState.get(server).has(UniqueGifts.givenFlag(id)), "台帳から消しても、フラグが残っています");
        } finally {
            forget(server, id, a, b);
            take(a, UniqueGifts.BOOKMARK);
        }
        helper.succeed();
    }

    /** 幸運の結び目：「0」の一点賭けの当たりを、その日に3回。3回目で渡る（世代は今の章）。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void luckyKnotAfterThreeZeroes(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer p = fake(helper.getLevel(), "knot");
        String id = "lucky_knot";
        forget(server, id, p);
        UniqueGifts.clearZero(p);
        try {
            check(helper, !UniqueGifts.onRouletteZero(p) && !UniqueGifts.onRouletteZero(p) && UniqueGifts.zeroHits(p) == 2,
                    "2回目までに、幸運の結び目が渡りました（または数えていません）");
            check(helper, UniqueGifts.onRouletteZero(p), "3回目の「0」で、幸運の結び目が渡りません");
            ItemStack knot = find(p, UniqueGifts.KNOT);
            int chapter = Math.max(1, Math.min(4, ProgressionData.currentChapter(server)));
            check(helper, !knot.isEmpty() && AccessoryData.generation(knot) == chapter, "幸運の結び目の世代が、今の章（" + chapter + "）ではありません");
            check(helper, GearEffects.partyRareLuck(p) == 1.0, "持っているだけで（着けていないのに）、レアドロップが上がりました");
        } finally {
            forget(server, id, p);
            take(p, UniqueGifts.KNOT);
            UniqueGifts.clearZero(p);
        }
        helper.succeed();
    }

    /** 幸運の連鎖：着けると、レアドロップの確率が元の +2%。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void luckyKnotRaisesRareDrops(GameTestHelper helper) {
        FakePlayer p = fake(helper.getLevel(), "knot_wear");
        ICurioStacksHandler charm = curios(helper, p).getCurios().get(AccessorySlot.CHARM.curiosId());
        try {
            charm.getStacks().setStackInSlot(0, UniqueGifts.create(p, UniqueGifts.KNOT));
            check(helper, Math.abs(GearEffects.partyRareLuck(p) - 1.02) < 1.0E-9, "幸運の結び目を着けても、レアドロップが+2%になりません：" + GearEffects.partyRareLuck(p));
        } finally {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
        }
        check(helper, GearEffects.partyRareLuck(p) == 1.0, "外しても、レアドロップが上がったままです");
        helper.succeed();
    }

    /** 真眼の拡大鏡：持ち物にあると、固定の留め糸が1つ減る（固定1つなら留め糸なし・3つなら4→3）。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void loupeSavesALockThread(GameTestHelper helper) {
        AccessoryRules rules = AccessoryRules.current();
        RandomSource random = RandomSource.create(2027L);
        ItemStack ring = new ItemStack(item(AmemaruMod.id("moss_iron_battle_ring")));
        AccessoryRoller.roll(ring, AccessoryDefs.get(ring), rules, random, false, null, 4);
        AccessoryRefine.toggleLock(ring, rules, 0);
        AccessoryRefine.Cost one = AccessoryRefine.rerollCost(ring, rules, false, 5, 1.0, 0, 0);
        AccessoryRefine.Cost oneSaved = AccessoryRefine.rerollCost(ring, rules, false, 5, 1.0, 0, 1);
        check(helper, one.items().size() == 2 && one.items().get(1).count() == 1 && oneSaved.items().size() == 1,
                "固定1つの留め糸（1）が、真眼で0になりません：" + one + " / " + oneSaved);
        AccessoryRefine.toggleLock(ring, rules, 1);
        AccessoryRefine.toggleLock(ring, rules, 2);
        AccessoryRefine.Cost three = AccessoryRefine.rerollCost(ring, rules, false, 5, 1.0, 0, 1);
        check(helper, three.items().size() == 2 && three.items().get(1).count() == 3, "固定3つの留め糸（4）が、真眼で3になりません：" + three);
        FakePlayer p = fake(helper.getLevel(), "loupe");
        take(p, UniqueGifts.LOUPE);
        check(helper, UniqueGifts.lockSave(p) == 0, "拡大鏡がないのに、留め糸が減ります");
        p.getInventory().add(new ItemStack(item(UniqueGifts.LOUPE)));
        check(helper, UniqueGifts.lockSave(p) == 1, "持ち物に拡大鏡があっても、留め糸が減りません");
        take(p, UniqueGifts.LOUPE);
        helper.succeed();
    }

    /** 呼び寄せ：珍しい魚（湖の主・記憶魚・★3）が出やすい。ほかに竿の人がいなければ、ふつう（1）。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void pokkaRodLuresRareFish(GameTestHelper helper) {
        int base = 0;
        int lured = 0;
        for (int i = 0; i < 3000; i++) {
            base += rare(FishingService.roll(RandomSource.create(5000L + i), "lake", 3, 1.0));
            lured += rare(FishingService.roll(RandomSource.create(5000L + i), "lake", 3, UniqueGifts.LURE));
        }
        check(helper, lured > base, "呼び寄せで、珍しい魚が増えません：" + base + " → " + lured);
        FakePlayer p = fake(helper.getLevel(), "rod");
        check(helper, UniqueGifts.lure(p, List.of(p)) == 1.0, "竿を投げていないのに、呼び寄せが効きます");
        helper.succeed();
    }

    /** 結び直し：腕輪を着けて、しゃがんで見つめると、6ブロック先のダウン中の味方がすぐ起きる。60秒は次が使えない。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void spoolRetiesFromAfar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer a = fake(level, "spool_a");
        FakePlayer b = fake(level, "spool_b");
        PlayerData bd = data(helper, b);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 12.0, 1.5));
        a.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        b.moveTo(at.x + 6.0, at.y, at.z, 0.0F, 0.0F);
        ICurioStacksHandler bracelet = curios(helper, a).getCurios().get(AccessorySlot.BRACELET.curiosId());
        UniqueGifts.resetRetie(a.getUUID());
        try {
            bracelet.getStacks().setStackInSlot(0, UniqueGifts.create(a, UniqueGifts.SPOOL));
            LevelService.recompute(b, bd);
            DownHandler.goDown(b, bd);
            check(helper, bd.down().isDown(), "ダウンしません");
            a.setShiftKeyDown(false);
            a.lookAt(EntityAnchorArgument.Anchor.EYES, b.position().add(0.0, 0.4, 0.0));
            check(helper, UniqueGifts.farRetie(b, List.of(a)) == null, "しゃがんでいないのに、結び直しが働きました");
            a.setShiftKeyDown(true);
            a.lookAt(EntityAnchorArgument.Anchor.EYES, b.position().add(0.0, 4.0, 6.0));
            check(helper, UniqueGifts.farRetie(b, List.of(a)) == null, "見つめていないのに、結び直しが働きました");
            a.lookAt(EntityAnchorArgument.Anchor.EYES, b.position().add(0.0, 0.4, 0.0));
            ServerPlayer reviver = UniqueGifts.farRetie(b, List.of(a));
            check(helper, reviver == a, "しゃがんで見つめても、結び直しが働きません");
            DownHandler.revive(b, bd, reviver);
            check(helper, !bd.down().isDown(), "結び直しで起きません");
            DownHandler.goDown(b, bd);
            check(helper, UniqueGifts.farRetie(b, List.of(a)) == null, "60秒たたないうちに、もう一度結び直せました");
        } finally {
            bracelet.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            if (bd.down().isDown()) {
                DownHandler.revive(b, bd, null);
            }
            a.setShiftKeyDown(false);
            UniqueGifts.resetRetie(a.getUUID());
        }
        helper.succeed();
    }

    /** 断ち切れぬ糸巻き：執行者の初撃破で、結び直しがいちばん多い人に。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void spoolGoesToTheMostRetied(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper.getLevel(), "retie_a");
        FakePlayer b = fake(helper.getLevel(), "retie_b");
        String id = "unbroken_spool";
        forget(server, id, a, b);
        Executor boss = ModEntities.EXECUTOR.get().create(helper.getLevel());
        check(helper, boss != null, "執行者を作れません");
        try {
            boss.testRetie(a.getUUID(), 3);
            boss.testRetie(b.getUUID(), 5);
            check(helper, boss.retieCount(b.getUUID()) == 5, "結び直しの数を数えていません");
            check(helper, boss.giveSpool(List.of(a, b)) == b && !find(b, UniqueGifts.SPOOL).isEmpty(),
                    "結び直しがいちばん多い人に、断ち切れぬ糸巻きが渡りません");
            check(helper, boss.giveSpool(List.of(a, b)) == null, "2回目の初撃破で、もう一度渡りました");
        } finally {
            forget(server, id, a, b);
            take(b, UniqueGifts.SPOOL);
        }
        helper.succeed();
    }

    /** 星図展開：持ち主の戦うボスの技の溜めが0.5秒（10 tick）長くなる。ほかの生き物には効かない。杖を持つと効果が働く。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void starChartLengthensWindups(GameTestHelper helper) {
        EnemyDef.Skill skill = new EnemyDef.Skill(1.0, 1.5, 3.0, 4.0, Map.of());
        EnemyDef.Skill instant = new EnemyDef.Skill(1.0, 0.0, 3.0, 4.0, Map.of());
        Executor boss = ModEntities.EXECUTOR.get().create(helper.getLevel());
        check(helper, boss != null, "執行者を作れません");
        try {
            StarChart.clear();
            check(helper, skill.windupTicks() == 30, "ふつうの溜めが30 tickではありません");
            boss.testStarChart(10);
            StarChart.enter(boss);
            check(helper, skill.windupTicks() == 40 && instant.windupTicks() == 0, "星図展開で、溜めのある技だけが10 tick長くなりません");
            StarChart.clear();
            check(helper, skill.windupTicks() == 30, "ボスの外では、溜めが長いままです");
        } finally {
            StarChart.clear();
        }
        FakePlayer p = fake(helper.getLevel(), "gaze");
        PlayerData data = data(helper, p);
        JobDef wizard = SkillRegistry.get().job(AmemaruMod.id("wizard"));
        JobService.setJobForced(p, data, wizard);
        LevelService.setLevel(p, data, 78);
        LevelService.recompute(p, data);
        try {
            p.setItemInHand(InteractionHand.MAIN_HAND, UniqueGifts.create(p, UniqueGifts.GAZE));
            SpecialEffect chart = GearEffects.best(p, SpecialEffect.Type.STAR_CHART);
            check(helper, chart != null && Math.round(chart.percent() * 20.0) == 10, "観測者のまなざしを持っても、星図展開が働きません");
        } finally {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    /** 観測者のまなざし：観測記録を7枚集めて台座に触れた最初の一人。6枚では渡らない。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void observerGazeAfterSevenRecords(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer p = fake(helper.getLevel(), "observer");
        PlayerData data = data(helper, p);
        String id = "observer_gaze";
        forget(server, id, p);
        try {
            for (int i = 1; i <= 6; i++) {
                data.getStory().add(AmemaruMod.id("story/f15_observation_" + i));
            }
            check(helper, !UniqueGifts.touchObservatory(p), "観測記録6枚で、観測者のまなざしが渡りました");
            data.getStory().add(AmemaruMod.id("story/f15_observation_7"));
            check(helper, UniqueGifts.touchObservatory(p) && !find(p, UniqueGifts.GAZE).isEmpty(), "観測記録7枚で台座に触れても、杖が渡りません");
            check(helper, !UniqueGifts.touchObservatory(p), "2回目にも渡りました");
        } finally {
            for (int i = 1; i <= 7; i++) {
                data.getStory().remove(AmemaruMod.id("story/f15_observation_" + i));
            }
            forget(server, id, p);
            take(p, UniqueGifts.GAZE);
        }
        helper.succeed();
    }

    /** 古代語の眼鏡「第一頁」：会話の働きで渡る（一度だけ）。100%でない人に印は立たない。かけると石板の隠し文字が読める。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void firstPageDeciphers(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer p = fake(helper.getLevel(), "first_page");
        PlayerData data = data(helper, p);
        String id = "first_page";
        forget(server, id, p);
        FloorDef f15 = FloorDefs.byNumber(15);
        FloorDef.Tablet tablet = null;
        for (FloorDef.Tablet t : f15.features().route().tablets()) {
            if ("観測装置の銘".equals(t.title())) {
                tablet = t;
            }
        }
        check(helper, tablet != null, "15階の観測装置の銘がありません");
        try {
            check(helper, !UniqueGifts.checkRecords(p, data) && !data.getStory().has(UniqueGifts.RECORDS_COMPLETE),
                    "古代記録が100%でないのに、「第一頁」の会話の印が立ちました");
            check(helper, UniqueGifts.giftFromStory(p, id) && StoryState.get(server).has(UniqueGifts.givenFlag(id)),
                    "会話の働きで、古代語の眼鏡が渡りません");
            check(helper, !UniqueGifts.giftFromStory(p, id), "2回目にも渡りました");
            check(helper, DecipherService.hiddenFor(p, f15, tablet) == null, "眼鏡をかけていないのに、隠し文字が読めます");
            LevelService.setLevel(p, data, 78);
            LevelService.recompute(p, data);
            ItemStack glasses = find(p, UniqueGifts.FIRST_PAGE).copy();
            take(p, UniqueGifts.FIRST_PAGE);
            p.setItemSlot(EquipmentSlot.HEAD, glasses);
            String hidden = DecipherService.hiddenFor(p, f15, tablet);
            check(helper, hidden != null && hidden.startsWith(DecipherService.MARK), "眼鏡をかけても、石板の隠し文字が読めません");
            check(helper, DecipherService.hiddenRooms(FloorDefs.byNumber(2)).size() == 1 && DecipherService.hiddenRooms(FloorDefs.byNumber(1)).isEmpty(),
                    "隠し部屋のありか（2階に1つ・1階になし）がちがいます");
        } finally {
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            forget(server, id, p);
            take(p, UniqueGifts.FIRST_PAGE);
        }
        helper.succeed();
    }

    /** 帰る場所：その日にもう使ったしおりは使えない（街がなければ使えない）。 */
    @GameTest(template = EMPTY, batch = "lost_uniques")
    public static void homeReturnOncePerDay(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer p = fake(helper.getLevel(), "home");
        ItemStack used = new ItemStack(item(UniqueGifts.BOOKMARK));
        used.getOrCreateTag().putInt(UniqueGifts.USED_DAY, ProgressionData.currentDay(server));
        check(helper, UniqueGifts.homeReturn(p, used) == 0, "今日もう使ったしおりで、戻れました");
        if (EndingService.crystal(server).isEmpty()) {
            ItemStack fresh = new ItemStack(item(UniqueGifts.BOOKMARK));
            check(helper, UniqueGifts.homeReturn(p, fresh) == 0 && !fresh.hasTag(), "街がないのに、戻れました");
        }
        helper.succeed();
    }

    /**
     * 声援：虹橋の旗（留め具の枠）を着けてエモートすると、8ブロック以内のほかの人の足が+5%（10秒）。しぐさは2秒に1回。旗がなければ
     * しぐさだけ。
     */
    @GameTest(template = EMPTY, batch = "lost_cheer")
    public static void rainbowBannerCheers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer a = fake(level, "cheer_a");
        FakePlayer b = fake(level, "cheer_b");
        PlayerData bd = data(helper, b);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        a.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        b.moveTo(at.x + 3.0, at.y, at.z, 0.0F, 0.0F);
        ICurioStacksHandler clasp = curios(helper, a).getCurios().get(AccessorySlot.CLASP.curiosId());
        ProgressionData progression = ProgressionData.get(level.getServer());
        int originalDay = progression.day();
        EmoteService.reset(a.getUUID());
        try {
            check(helper, EmoteService.emote(a, List.of(a, b)) == 0, "旗がないのに、声援が届きました");
            EmoteService.reset(a.getUUID());
            progression.setDay(Math.max(originalDay, ServerConfig.CLASP_UNLOCK_DAY.get()));
            AccessoryService.updateClaspSlot(a);
            clasp.update();
            check(helper, clasp.getSlots() >= 1, "留め具の枠が開きません");
            clasp.getStacks().setStackInSlot(0, UniqueGifts.create(a, UniqueGifts.BANNER));
            long now = level.getGameTime();
            check(helper, EmoteService.emote(a, List.of(a, b)) == 1, "旗を着けてエモートしても、声援が届きません");
            check(helper, Math.abs(bd.getBuffs().haste(now) - 5.0) < 1.0E-6, "声援で、足が+5%になりません：" + bd.getBuffs().haste(now));
            check(helper, EmoteService.emote(a, List.of(a, b)) == -1, "2秒たたないうちに、もう一度エモートできました");
        } finally {
            if (clasp.getSlots() >= 1) {
                clasp.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            }
            progression.setDay(originalDay);
            AccessoryService.updateClaspSlot(a);
            clasp.update();
            EmoteService.reset(a.getUUID());
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static int rare(FishDef def) {
        return def != null && (def.legendary() || def.isMemory() || def.rarity() >= 3) ? 1 : 0;
    }

    private static void forget(MinecraftServer server, String id, ServerPlayer... players) {
        UniqueService.Ledger.get(server).forget(id);
        UniqueGifts.onForgotten(server, id);
        UniqueService.Entry entry = UniqueService.entry(id);
        if (entry != null) {
            for (ServerPlayer p : players) {
                TitleService.revoke(p, entry.title());
            }
        }
    }

    private static ItemStack find(ServerPlayer player, ResourceLocation id) {
        Item item = item(id);
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void take(ServerPlayer player, ResourceLocation id) {
        Item item = item(id);
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            if (player.getInventory().items.get(i).is(item)) {
                player.getInventory().items.set(i, ItemStack.EMPTY);
            }
        }
    }

    private static Item item(ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            throw new GameTestAssertException("品がありません：" + id);
        }
        return item;
    }

    private static ICuriosItemHandler curios(GameTestHelper helper, ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        return handler;
    }

    private static PlayerData data(GameTestHelper helper, ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        check(helper, data != null, "自動テストの人に、記録がありません");
        return data;
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "aml_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-lost-unique:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(0.5, 64.0, 0.5, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
