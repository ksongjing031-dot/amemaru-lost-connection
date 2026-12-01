package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.enemy.boss.OldWard;
import jp.amemaru.lostconnection.enemy.boss.OldWardKnot;
import jp.amemaru.lostconnection.tower.forest.WardenLightItem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 11月30日（ゲーム体験改善の2階。改善計画 Stage B-7）：2階のボス「森番の古樹オールドウォード」の、高い枝と根元の光る節・
 * 芽吹きの種を森番の灯で焼く・根の牢を仲間がほどく。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OldWardGameTests {
    private static final String EMPTY = "empty3x3x3";

    private OldWardGameTests() {
    }

    /**
     * 根元の節（表・右）は低く、高い枝の節は近くで打てない高さにある。根元の節を2つとも折ると、高い枝の節が根もとへ落ちて
     * 近くで打てる高さになる。落ちた節も砕くと、3つとも壊れて古樹が怯む。
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void oldWardHighAndRootKnots(GameTestHelper helper) {
        OldWard boss = spawn(helper);
        // 12月1日：節の生える所の区画を読みこんだままにする（テストの置き場所しだいで、節が読みこまれていない区画に生え、
        // 「3つ生えません：2」と落ちることがあった）。決まった tick ではなく、魔物の動く区画になるまで待ってから生やす
        net.minecraft.world.phys.Vec3 lo = boss.position().add(-8.0, 0.0, -8.0);
        net.minecraft.world.phys.Vec3 hi = boss.position().add(8.0, 0.0, 8.0);
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(helper.getLevel(), lo, hi);
        helper.startSequence().thenIdle(8).thenWaitUntil(() -> check(helper, ChunkHold.ready(helper.getLevel(), lo, hi),
                "節の生える所の区画が、読みこまれません")).thenExecute(() -> {
            boss.onFightStarted(helper.getLevel(), List.of());
        }).thenIdle(2).thenExecute(() -> {
            double y = boss.getY();
            check(helper, boss.knotCount() == 3, "光る節が3つ生えません：" + boss.knotCount());
            check(helper, boss.knotPosition(OldWard.KNOT_BRANCH).y - y > 5.0, "高い枝の節が、近くで打てる高さにあります："
                    + (boss.knotPosition(OldWard.KNOT_BRANCH).y - y));
            check(helper, boss.knotPosition(OldWard.KNOT_ROOT_FRONT).y - y < 3.0 && boss.knotPosition(OldWard.KNOT_ROOT_SIDE).y - y < 2.0,
                    "根元の節が高すぎます");
            knot(helper, boss, OldWard.KNOT_ROOT_FRONT).kill();
            check(helper, !boss.knotFallen(), "根元の節を1つ折っただけで、高い枝の節が落ちました");
            knot(helper, boss, OldWard.KNOT_ROOT_SIDE).kill();
            check(helper, boss.knotFallen(), "根元の節を2つとも折っても、高い枝の節が落ちません");
            check(helper, !boss.stunned(), "高い枝の節が残っているのに、古樹が怯みました");
        }).thenIdle(12).thenExecute(() -> {
            OldWardKnot high = knot(helper, boss, OldWard.KNOT_BRANCH);
            check(helper, high.getY() - boss.getY() < 1.0, "落ちた高い枝の節が、根もとまで下りません：" + (high.getY() - boss.getY()));
            check(helper, high.distanceTo(boss) > boss.getBbWidth() * 0.5, "落ちた節が、幹の中に埋まっています");
            high.kill();
        }).thenIdle(2).thenExecute(() -> {
            check(helper, boss.stunned(), "3つとも壊したのに、古樹が怯みません");
            boss.discard();
            ChunkHold.release(helper.getLevel(), held);
        }).thenSucceed();
    }

    /**
     * 芽吹きの種は、森番の灯を手に右クリックすると焼ける。灯は burn_cost 秒ぶん弱まる。店の手提げランタンでは焼けない。
     */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void oldWardSeedBurnsWithWardenLight(GameTestHelper helper) {
        OldWard boss = spawn(helper);
        FakePlayer player = fake(helper, "burner", new Vec3(5.0, 0.0, 0.0));
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            OldWardKnot seed = seed(helper, boss, player.position().add(1.5, 0.0, 0.0));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MANIFEST.get("hand_lantern").get()));
            seed.mobInteract(player, InteractionHand.MAIN_HAND);
            check(helper, seed.isAlive() && !seed.isRemoved(), "店の手提げランタンで、種が焼けました");
            ItemStack light = new ItemStack(ModItems.MANIFEST.get("warden_light").get());
            player.setItemInHand(InteractionHand.MAIN_HAND, light);
            seed.mobInteract(player, InteractionHand.MAIN_HAND);
            check(helper, seed.isRemoved(), "森番の灯で右クリックしても、種が焼けません");
            int age = player.getMainHandItem().getOrCreateTag().getInt("age");
            check(helper, age >= 100 * 20 && age < WardenLightItem.LIFETIME_TICKS, "種を焼いても、森番の灯が弱まりません：" + age);
            // 遠くからは焼けない
            OldWardKnot far = seed(helper, boss, player.position().add(9.0, 0.0, 0.0));
            check(helper, !boss.burnSeed(far, player) && far.isAlive(), "離れた種が焼けました");
            far.discard();
            boss.discard();
        }).thenSucceed();
    }

    /** 根の牢・根の絡みは、そばでしゃがんだ仲間がほどく（倒れている人・離れた人・しゃがんでいない人はほどけない）。 */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void rootsFreedByCrouchingAlly(GameTestHelper helper) {
        FakePlayer bound = fake(helper, "bound", Vec3.ZERO);
        FakePlayer ally = fake(helper, "ally", new Vec3(1.5, 0.0, 0.0));
        check(helper, !AmemaruBoss.allyFrees(bound, ally, 2.2), "しゃがんでいない仲間が、根をほどきました");
        ally.setShiftKeyDown(true);
        check(helper, AmemaruBoss.allyFrees(bound, ally, 2.2), "そばでしゃがんだ仲間が、根をほどけません");
        check(helper, !AmemaruBoss.allyFrees(bound, bound, 2.2), "自分で自分の根をほどけました");
        FakePlayer far = fake(helper, "far_ally", new Vec3(4.0, 0.0, 0.0));
        far.setShiftKeyDown(true);
        check(helper, !AmemaruBoss.allyFrees(bound, far, 2.2), "離れた仲間が、根をほどきました");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static OldWard spawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        OldWard boss = ModEntities.OLD_WARD.get().create(level);
        check(helper, boss != null, "古樹を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        boss.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        boss.setYBodyRot(0.0F);
        level.addFreshEntity(boss);
        return boss;
    }

    private static OldWardKnot seed(GameTestHelper helper, OldWard boss, Vec3 at) {
        OldWardKnot seed = ModEntities.OLD_WARD_KNOT.get().create(helper.getLevel());
        check(helper, seed != null, "種を作れません");
        seed.setSeed(boss, 400);
        seed.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        seed.setTransient(true);
        helper.getLevel().addFreshEntity(seed);
        return seed;
    }

    private static OldWardKnot knot(GameTestHelper helper, OldWard boss, int index) {
        AABB box = boss.getBoundingBox().inflate(8.0);
        for (Entity entity : helper.getLevel().getEntitiesOfClass(OldWardKnot.class, box)) {
            if (entity instanceof OldWardKnot knot && knot.isAlive() && !knot.seed() && knot.index() == index) {
                return knot;
            }
        }
        throw new GameTestAssertException(index + "番の光る節が見つかりません");
    }

    private static FakePlayer fake(GameTestHelper helper, String name, Vec3 offset) {
        ServerLevel level = helper.getLevel();
        String full = "am30w_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-ward:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)).add(offset);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
