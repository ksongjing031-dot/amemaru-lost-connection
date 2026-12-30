package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.casino.CasinoRecord;
import jp.amemaru.lostconnection.casino.CasinoRules;
import jp.amemaru.lostconnection.casino.parlor.ParlorRules;
import jp.amemaru.lostconnection.casino.parlor.ParlorService;
import jp.amemaru.lostconnection.combat.ShieldRules;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.boss.Mune;
import jp.amemaru.lostconnection.enemy.lake.SilentFish;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.loot.LootItemEntity;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 12月30日のご指示の自動テスト（docs/phase9_1230_fixes.md）。
 *
 * <ul>
 *   <li>「8層のボスが一瞬で死んでしまってボス戦にならない」：ボス（湖主ムーネ）と無音の大魚は、水の中でも溺れない</li>
 *   <li>「8層のボスドロップが池の下に落ちてしまうことがある」：落とし物を出す所は、まわりも割れていない床の上（氷の穴・薄氷のそばは
 *       選ばない）。湖の氷の下に沈んだ落とし物は、氷の上へ浮かび上がる</li>
 *   <li>「盾を構えたまま弓を構えることが出来て一度もダメージを食らわない」：両手持ちの武器を持っている間と、使えない盾は構えられない。
 *       構えたまま両手持ちの武器に持ちかえると、盾が下りる</li>
 *   <li>「パチンコとスロット交換の額が少なくてうまみがない」：玉・メダル1つの値打ちが5倍。前の値打ちで持っていた玉・メダルは、
 *       前の値打ちでチップに戻る</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Fixes1230GameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;

    private Fixes1230GameTests() {
    }

    // ---------------------------------------------------------------- 8階のボスが溺れない

    /** ムーネ（ボス）と無音の大魚は、水の中でも息が続く。ボスは溺れの傷も受けない（独自のHPが減らない）。 */
    @GameTest(template = EMPTY)
    public static void bossesAndLakeFishDoNotDrown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Mune boss = ModEntities.MUNE.get().create(level);
        SilentFish fish = ModEntities.SILENT_FISH.get().create(level);
        check(helper, boss != null && fish != null, "ムーネか無音の大魚を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        boss.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        fish.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(boss);
        level.addFreshEntity(fish);
        helper.runAfterDelay(2, () -> {
            check(helper, boss.canBreatheUnderwater(), "ムーネが水の中で息が続きません（溺れます）");
            check(helper, fish.canBreatheUnderwater(), "無音の大魚が水の中で息が続きません（溺れます）");
            DamageSource drown = level.damageSources().drown();
            check(helper, boss.isInvulnerableTo(drown), "ボスが溺れの傷を受けます");
            double before = boss.getEnemyHp();
            check(helper, before > 0, "ムーネのHPがありません");
            boss.invulnerableTime = 0;
            boss.hurt(drown, 2.0F);
            check(helper, Math.abs(boss.getEnemyHp() - before) < EPSILON, "溺れの傷で、ムーネのHPが減りました："
                    + before + " → " + boss.getEnemyHp());
            boss.discard();
            fish.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 8階のボスの落とし物

    /** 落とし物を出す所：まわり1ブロックも割れていない氷の上（薄い雪はよい）。水の穴・空いた所・薄氷のそばは選ばない。 */
    @GameTest(template = EMPTY)
    public static void muneDropsOnUnbrokenIce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                helper.setBlock(new BlockPos(x, 1, z), ModBlocks.LAKE_ICE.get());
            }
        }
        BlockPos center = helper.absolutePos(new BlockPos(1, 1, 1));
        check(helper, center.equals(Mune.safeFloor(level, center, 0)), "割れていない氷の上を選びません");
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2));
        check(helper, center.equals(Mune.safeFloor(level, center, 0)), "薄い雪ののった氷の上を選びません");
        // 氷の割れた穴（水）。水が流れ出す前に、同じ tick のうちに氷へ戻す
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.WATER);
        BlockPos nearHole = Mune.safeFloor(level, center, 1);
        helper.setBlock(new BlockPos(2, 1, 2), ModBlocks.LAKE_ICE.get());
        check(helper, nearHole == null, "氷の割れた穴のそばを選びました：" + nearHole);
        helper.setBlock(new BlockPos(0, 1, 2), Blocks.AIR);
        check(helper, Mune.safeFloor(level, center, 1) == null, "氷のない所のそばを選びました");
        helper.setBlock(new BlockPos(0, 1, 2), ModBlocks.LAKE_ICE.get());
        helper.setBlock(new BlockPos(0, 1, 0), ModBlocks.THIN_ICE.get());
        check(helper, Mune.safeFloor(level, center, 1) == null, "薄氷のそばを選びました");
        helper.setBlock(new BlockPos(0, 1, 0), ModBlocks.LAKE_ICE.get());
        check(helper, center.equals(Mune.safeFloor(level, center, 1)), "氷を戻しても、まん中を選びません");
        helper.succeed();
    }

    /** 湖の氷の下（水の中で、上が湖の氷）に沈んだ落とし物は、氷の上へ浮かび上がる。氷の割れた穴（上が空いている水）の中なら、そのまま。 */
    @GameTest(template = EMPTY)
    public static void dropsUnderLakeIceFloatUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        UUID owner = UUID.nameUUIDFromBytes("amemaru-gametest:drop_1230".getBytes(StandardCharsets.UTF_8));
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.WATER);
        helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.LAKE_ICE.get());
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 0.2, 1.5));
        LootItemEntity under = LootItemEntity.spawn(level, at.x, at.y, at.z, new ItemStack(Items.STICK), owner, -1);
        boolean surfaced = under.surfaceFromUnderIce();
        double top = helper.absolutePos(new BlockPos(1, 2, 1)).getY();
        check(helper, surfaced && under.getY() >= top && under.getY() < top + 0.5, "氷の下の落とし物が、氷の上へ浮かび上がりません："
                + under.getY() + "（氷の上 " + top + "）");
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
        LootItemEntity open = LootItemEntity.spawn(level, at.x, at.y, at.z, new ItemStack(Items.STICK), owner, -1);
        boolean moved = open.surfaceFromUnderIce();
        // 水が流れ出す前に、同じ tick のうちに消す
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.AIR);
        check(helper, !moved && Math.abs(open.getY() - at.y) < EPSILON, "氷の割れた穴の中の落とし物が、動きました");
        under.discard();
        open.discard();
        helper.succeed();
    }

    // ---------------------------------------------------------------- 盾と両手持ちの武器

    /**
     * 片手剣と盾（ナイト）は構えられる。構えたまま弓に持ちかえると、盾が下りる。弓・大剣（両手持ち）を持っている間は構えられない。
     * ナイトでない人（片手の杖のウィザード）は、ナイトの盾を構えられない。
     */
    @GameTest(template = EMPTY)
    public static void twoHandedWeaponsCannotRaiseShields(GameTestHelper helper) {
        FakePlayer player = fake(helper, "shield_1230");
        PlayerData data = data(helper, player);
        ResourceLocation job = data.getCombatJob();
        ItemStack shield = gear(helper, "apprentice_shield");
        try {
            data.setCombatJob(AmemaruMod.id("knight"));
            player.setItemInHand(InteractionHand.OFF_HAND, shield);
            player.setItemInHand(InteractionHand.MAIN_HAND, gear(helper, "apprentice_sword"));
            check(helper, ShieldRules.refusal(player, shield) == ShieldRules.Refusal.NONE, "片手剣と盾（ナイト）で、盾を構えられません");
            player.startUsingItem(InteractionHand.OFF_HAND);
            check(helper, player.isUsingItem(), "片手剣と盾（ナイト）で、盾を構えられません");
            player.setItemInHand(InteractionHand.MAIN_HAND, gear(helper, "apprentice_bow"));
            ShieldRules.onUseTick(new LivingEntityUseItemEvent.Tick(player, shield, shield.getUseDuration() - 10));
            check(helper, !player.isUsingItem(), "盾を構えたまま弓に持ちかえても、盾が下りません");
            check(helper, ShieldRules.refusal(player, shield) == ShieldRules.Refusal.TWO_HANDED, "弓（両手持ち）を持っていても、盾を構えられます");
            player.startUsingItem(InteractionHand.OFF_HAND);
            check(helper, !player.isUsingItem(), "弓を持ったまま、盾を構えられます");
            player.setItemInHand(InteractionHand.MAIN_HAND, gear(helper, "apprentice_greatsword"));
            check(helper, ShieldRules.refusal(player, shield) == ShieldRules.Refusal.TWO_HANDED, "大剣（両手持ち）を持っていても、盾を構えられます");
            data.setCombatJob(AmemaruMod.id("wizard"));
            player.setItemInHand(InteractionHand.MAIN_HAND, gear(helper, "apprentice_staff"));
            check(helper, ShieldRules.refusal(player, shield) == ShieldRules.Refusal.UNUSABLE, "ナイトでない人が、ナイトの盾を構えられます");
            player.startUsingItem(InteractionHand.OFF_HAND);
            check(helper, !player.isUsingItem(), "ナイトでない人が、ナイトの盾を構えられます");
        } finally {
            player.stopUsingItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            data.setCombatJob(job);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- パチンコとスロットの交換

    /**
     * 玉・メダル1つの値打ちが5倍（チップ1枚で玉5個・メダル1枚。前は25個・5枚）。借りるのは5・50・200枚（1回に借りる玉・メダルの数は
     * 前のまま）。前の値打ちで持っていた玉・メダル（値打ちの印がない記録）は、前の値打ちでチップに戻り（端数は切り上げ）、2回は戻らない。
     * 値打ちの印は、保存して読み直しても残る。
     */
    @GameTest(template = EMPTY)
    public static void parlorValueIsFiveTimesAndOldHoldingsKeepValue(GameTestHelper helper) {
        ParlorRules rules = CasinoRules.current().parlor();
        check(helper, rules.ballsPerChip() == 5 && rules.medalsPerChip() == 1 && rules.lend().equals(List.of(5, 50, 200)),
                "玉・メダルの値打ちが5倍になっていません：" + rules.ballsPerChip() + "・" + rules.medalsPerChip() + "・" + rules.lend());
        check(helper, ParlorRules.LEGACY_BALLS_PER_CHIP == 25 && ParlorRules.LEGACY_MEDALS_PER_CHIP == 5, "前の値打ちの数がちがいます");
        FakePlayer player = fake(helper, "parlor_1230");
        CasinoRecord rec = data(helper, player).getCasino();
        rec.setChips(0);
        rec.setRates(0, 0);
        rec.setBalls(1010);
        rec.setMedals(23);
        long back = ParlorService.reconcileRates(player);
        // 1010 / 25 = 40.4 → 41枚、23 / 5 = 4.6 → 5枚
        check(helper, back == 46 && rec.chips() == 46 && rec.balls() == 0 && rec.medals() == 0, "前の値打ちの玉・メダルが、前の値打ちで"
                + "チップに戻りません：" + back + "・" + rec.chips() + "・" + rec.balls() + "・" + rec.medals());
        check(helper, rec.ballRate() == 5 && rec.medalRate() == 1, "今の値打ちの印がつきません：" + rec.ballRate() + "・" + rec.medalRate());
        check(helper, ParlorService.reconcileRates(player) == 0 && rec.chips() == 46, "前の値打ちの分が、2回チップに戻りました");
        rec.setBalls(13);
        rec.setMedals(4);
        ParlorService.cashout(player, "all");
        check(helper, rec.chips() == 52 && rec.balls() == 3 && rec.medals() == 0, "今の値打ち（玉5個・メダル1枚でチップ1枚）で交換できません："
                + rec.chips() + "・" + rec.balls() + "・" + rec.medals());
        CasinoRecord copy = new CasinoRecord();
        copy.load(rec.save());
        check(helper, copy.ballRate() == 5 && copy.medalRate() == 1 && copy.balls() == 3 && copy.chips() == 52, "値打ちの印が保存されません");
        rec.setChips(0);
        rec.setBalls(0);
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static ItemStack gear(GameTestHelper helper, String id) {
        Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(id));
        check(helper, item != null && item != Items.AIR, "品がありません：" + id);
        ItemStack stack = new ItemStack(item);
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(stack);
        check(helper, def != null, "装備の定義がありません：" + id);
        GearData.roll(stack, def, snapshot.rules(), helper.getLevel().random, null, false, null);
        return stack;
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amt_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest:" + name).getBytes(StandardCharsets.UTF_8));
        return FakePlayerFactory.get(level, new GameProfile(id, profileName));
    }

    private static PlayerData data(GameTestHelper helper, ServerPlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> {
            helper.fail("プレイヤーデータが付いていません");
            return new IllegalStateException("no player data");
        });
    }
}
