package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.village.FrostBear;
import jp.amemaru.lostconnection.enemy.village.FrostBird;
import jp.amemaru.lostconnection.enemy.village.GazeRule;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.village.VillageService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 6階の道中とボス（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-7 の6階。docs/phase8_1130_floor6.md）。
 *
 * <ul>
 *   <li>道中の定義：番小屋のたき火・村長の掲示板と猟師の覚え書き（古代記録がある）・記憶のかけらをくわえた凍て鳥（追跡）・
 *       市場の大灯籠の守り（防衛。熱の結晶を供える）・群れが散る（群れ長）・選ぶ宝箱・奥の宝箱・日替わり・凍った大通りを見回る霜狼・
 *       湧く数の上限</li>
 *   <li>見られて引き付ける：手前で見られた人の陰にいる人は、見られない（ボスの疑いの眼差しと、欠け熊の主のにらみ）</li>
 *   <li>結晶を仲間へ投げ渡す：見ている向きの仲間へ。熱の結晶は、もう持っている人には渡せない</li>
 *   <li>欠け熊の主のにらみ・記憶のかけらをくわえた凍て鳥（巣へ飛んで逃げる）</li>
 * </ul>
 * 実際の6階で、たき火・石板・隠し部屋・防衛のできごと・群れが散る（霜狼が逃げ去り、しばらく出ない）を確かめるのは、6階を建てる
 * 通しのテスト（{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Floor6RouteGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 11月30日より前の、6階の湧く数の上限の合計（湧く数の上限は今の値を超えない）。 */
    private static final int SPAWN_MAX_BEFORE = 99;
    /** 11月30日より前の、6階の宝箱の数（足した宝箱は、この番号から）。 */
    private static final int CHESTS_BEFORE = 17;

    private Floor6RouteGameTests() {
    }

    /** 6階の道中の定義がそろっていて、掲示板と覚え書きは古代記録として残り、できごとの敵の定義がある。 */
    @GameTest(template = EMPTY)
    public static void floor6RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(6);
        check(helper, def != null, "6階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.restSpots().size() == 1 && "番小屋のたき火".equals(route.restSpots().get(0).name()),
                "6階の休み処（番小屋のたき火）がありません");
        check(helper, route.tablets().size() == 2, "6階の2つ目からの石板が2つではありません：" + route.tablets().size());
        for (FloorDef.Tablet tablet : route.tablets()) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 6 && record.title().equals(tablet.title());
            }
            check(helper, found, "「" + tablet.title() + "」の古代記録がありません");
        }
        // 追跡：記憶のかけらをくわえた凍て鳥
        check(helper, route.chases().size() == 1, "6階の追跡のできごとが1つではありません");
        FloorRoute.Chase chase = route.chases().get(0);
        EnemyDef bird = EnemyDefs.get(chase.variant());
        check(helper, bird != null && AmemaruMod.id("frost_bird").equals(bird.entity()) && !bird.bestiary() && bird.attack() == 0.0
                && bird.skills().isEmpty(), "記憶のかけらをくわえた凍て鳥の定義が違います");
        // 防衛：市場の大灯籠の守り（供え物は熱の結晶＝氷像を溶かすか、灯籠に使うか）
        check(helper, route.defenses().size() == 1, "6階の防衛のできごとが1つではありません");
        FloorRoute.Defense defense = route.defenses().get(0);
        check(helper, defense.seconds() >= 30 && defense.hp() > 0.0 && defense.waves().size() >= 3 && defense.spawns().size() >= 2
                && !defense.items().isEmpty() && AmemaruMod.id("heat_crystal").equals(defense.offering()), "市場の大灯籠の守りの定義が足りません");
        for (FloorRoute.Wave wave : defense.waves()) {
            check(helper, net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(wave.enemy()), "防衛の敵がいません：" + wave.enemy());
        }
        // 群れが散る：群れ長が倒れると、霜狼が出ない
        FloorRoute.Scatter scatter = route.scatter();
        check(helper, scatter != null && AmemaruMod.id("frost_wolf").equals(scatter.enemy()) && scatter.seconds() >= 60,
                "群れが散る定義がありません");
        boolean leader = false;
        for (FloorDef.Guardian guardian : def.extras().guardians()) {
            leader |= guardian.id().equals(scatter.guardian());
        }
        check(helper, leader, "群れが散る守り手がいません：" + scatter.guardian());
        // 凍った大通りを見回る霜狼
        boolean patrol = false;
        for (FloorDef.SpawnZone zone : def.spawns()) {
            patrol |= "north_wolves".equals(zone.id()) && zone.route().size() >= 3 && AmemaruMod.id("frost_wolf").equals(zone.enemy());
        }
        check(helper, patrol, "凍った大通りを見回る霜狼がいません");
        // 宝箱：選ぶ宝箱（猟師の雪室）と奥の宝箱（見張りの塔の上）
        List<FloorDef.ChestDef> choice = new ArrayList<>();
        boolean deep = false;
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                choice.add(chest);
            }
            deep |= AmemaruMod.id("chests/floor6_deep").equals(chest.lootTable());
            ResourceLocation loot = chest.lootTable();
            check(helper, loot != null && helper.getLevel().getServer().getLootData().getLootTable(loot) != LootTable.EMPTY,
                    "宝箱#" + chest.index() + " の中身の決まりがありません：" + loot);
        }
        check(helper, choice.size() == 2 && choice.get(0).choice().equals(choice.get(1).choice())
                && !choice.get(0).lootTable().equals(choice.get(1).lootTable()) && choice.get(0).index() >= CHESTS_BEFORE,
                "選ぶ宝箱が2つ（中身の違う組。足した番号）ではありません");
        check(helper, deep, "見張りの塔の上の宝箱が、奥の宝箱の中身になっていません");
        check(helper, TowerService.openableChests(def) == def.extras().chests().size() - 1, "ひとりが開けられる宝箱の数が違います");
        int total = 0;
        int daily = 0;
        for (FloorDef.SpawnZone zone : def.spawns()) {
            total += zone.max();
            daily += zone.daily().isEmpty() ? 0 : 1;
            for (FloorDef.SpawnZone day : zone.daily()) {
                check(helper, day.max() <= zone.max(), "日替わりの日に、湧く数の上限が増えます：" + zone.id());
            }
        }
        check(helper, total <= SPAWN_MAX_BEFORE, "6階の湧く数の上限が、前より増えています：" + total);
        check(helper, daily >= 6, "6階の日替わりの湧く所が足りません：" + daily);
        EnemyDef ordo = EnemyDefs.get(AmemaruMod.id("ordo"));
        check(helper, ordo != null && ordo.skill("gaze", 0, 0, 0, 0).param("draw_threat", 0.0) > 0.0, "オルドの眼差しに、引き付ける数がありません");
        EnemyDef elder = EnemyDefs.get(AmemaruMod.id("frost_bear_elder"));
        check(helper, elder != null && elder.skills().containsKey("glare"), "霜の欠け熊の主に、にらみがありません");
        helper.succeed();
    }

    /** 見られて引き付ける：手前で見られた人の陰（目との線のそば）にいる人は見られない。横にずれた人は見られる。 */
    @GameTest(template = EMPTY)
    public static void gazeShadowRule(GameTestHelper helper) {
        Vec3 eye = new Vec3(0.0, 2.0, 0.0);
        Vec3 front = new Vec3(4.0, 1.0, 0.0);
        Vec3 behind = new Vec3(9.0, 1.0, 0.6);
        Vec3 side = new Vec3(9.0, 1.0, 5.0);
        check(helper, GazeRule.shadowed(eye, front, behind), "手前の人の陰に、奥の人が入りません");
        check(helper, !GazeRule.shadowed(eye, front, side), "横にずれた人が、陰に入りました");
        check(helper, !GazeRule.shadowed(eye, behind, front), "奥の人の陰に、手前の人が入りました");
        List<Vec3> exposed = GazeRule.exposed(eye, List.of(side, behind, front), v -> v);
        check(helper, exposed.size() == 2 && exposed.get(0) == front && exposed.get(1) == side, "見られる人の並びが違います：" + exposed);
        helper.succeed();
    }

    /**
     * 結晶を仲間へ投げ渡す：見ている向きの仲間へ渡る。熱の結晶を持っている人には、もう渡せない。後ろの人には渡らない。
     * 11月30日：受け手を、テストの区画（3×3×3）の中に置いた（区画の外だと、となりのテストの区画のブロックで、見通しがふさがることがある）。
     */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void throwCrystalToAlly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer from = fake(helper, "thrower", new Vec3(0.5, 1.0, 1.5), -90.0F);
        FakePlayer to = fake(helper, "catcher", new Vec3(2.5, 1.0, 1.5), 90.0F);
        FakePlayer back = fake(helper, "behind", new Vec3(-4.5, 1.0, 1.5), 90.0F);
        from.getInventory().clearContent();
        to.getInventory().clearContent();
        back.getInventory().clearContent();
        check(helper, VillageService.throwTarget(from, List.of(to, back)) == to, "見ている向きの仲間が選ばれません");
        check(helper, VillageService.throwTarget(from, List.of(back)) == null, "後ろの仲間に投げ渡せました");
        long now = level.getGameTime();
        from.setItemInHand(InteractionHand.MAIN_HAND, VillageService.heatCrystal(now));
        check(helper, VillageService.throwCrystal(from, InteractionHand.MAIN_HAND, false, List.of(to, back)), "熱の結晶を投げ渡せません");
        check(helper, VillageService.holds(to, false) && !VillageService.holds(from, false), "投げ渡した結晶が、仲間に届きません");
        from.setItemInHand(InteractionHand.MAIN_HAND, VillageService.heatCrystal(now));
        check(helper, !VillageService.throwCrystal(from, InteractionHand.MAIN_HAND, false, List.of(to)), "熱の結晶を2つ持たせられました");
        check(helper, VillageService.holds(from, false), "渡せなかった結晶が、手から消えました");
        from.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VillageService.memoryItem()));
        check(helper, VillageService.throwCrystal(from, InteractionHand.MAIN_HAND, true, List.of(to)) && VillageService.holds(to, true),
                "記憶の結晶を投げ渡せません");
        from.getInventory().clearContent();
        to.getInventory().clearContent();
        helper.succeed();
    }

    /** 霜の欠け熊の主のにらみ：予兆が始まり、終わる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void bearElderGlare(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FrostBear bear = ModEntities.FROST_BEAR.get().create(level);
        check(helper, bear != null, "霜の欠け熊を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        bear.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        bear.setVariant(AmemaruMod.id("frost_bear_elder"));
        level.addFreshEntity(bear);
        helper.runAfterDelay(2, () -> {
            bear.testStartGlare(at.add(0.0, 0.0, 8.0));
            check(helper, bear.glaring() && bear.isBusy(), "にらみの予兆が始まりません");
        });
        helper.runAfterDelay(2 + 60, () -> {
            check(helper, !bear.glaring(), "にらみが終わりません");
            bear.discard();
            helper.succeed();
        });
    }

    /** 記憶のかけらをくわえた凍て鳥：だれも狙わない。巣があれば、傷つくと巣へ飛んで逃げる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void memoryBirdFleesToDen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(6);
        check(helper, def != null, "6階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "bird", new Vec3(1.5, 1.0, 1.5), 0.0F);
        FrostBird bird = ModEntities.FROST_BIRD.get().create(level);
        check(helper, bird != null, "凍て鳥を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        bird.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        bird.setVariant(chase.variant());
        BlockPos den = BlockPos.containing(at.add(16.0, 0.0, 0.0));
        // 11月30日：逃げる道の区画を読みこんだままにする（隣の区画へ入ると動かなくなり、テストの置き場所しだいで落ちていた）
        java.util.List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        bird.setDen(den, chase.notice());
        level.addFreshEntity(bird);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            bird.setTarget(player);
            check(helper, bird.getTarget() == null, "記憶のかけらをくわえた凍て鳥が、人を狙いました");
            // 12月15日：本物のプレイヤー（サバイバル）が気づく距離にいるか、ほかの何かで傷ついたときは、逃げるのが正しいので
            // 「だれもいないのに逃げない」の確かめは飛ばす（CIの写真のあとのワールドで、テストの外の人がそばにいて落ちた）
            double nearest = nearestSurvivor(level, bird);
            boolean calm = nearest > chase.notice() && bird.getEnemyHp() >= bird.getEnemyMaxHp();
            if (calm) {
                check(helper, !bird.running(), "だれもいないのに、凍て鳥が逃げだしました（体力 " + bird.getEnemyHp() + "/" + bird.getEnemyMaxHp()
                        + "・いちばん近い人 " + (nearest == Double.MAX_VALUE ? "なし" : String.format(java.util.Locale.ROOT, "%.1f", nearest)) + "）");
            } else {
                AmemaruMod.LOGGER.warn("[amemaru] gametest memoryBirdFleesToDen: someone was near or the bird was hurt (nearest {}, hp {}/{}); skipped the calm check",
                        nearest, bird.getEnemyHp(), bird.getEnemyMaxHp());
            }
            start[0] = bird.position().distanceTo(Vec3.atCenterOf(den));
            bird.setEnemyHp(bird.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = bird.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, bird.isAlive() && now < start[0] - 1.5, "傷ついても、凍て鳥が巣へ逃げません：" + start[0] + " → " + now);
            bird.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 道具

    /** いちばん近い、逃げる鳥が気づく人（生きている・観戦でもクリエイティブでもない）までの距離。いなければ {@link Double#MAX_VALUE}。 */
    private static double nearestSurvivor(ServerLevel level, FrostBird bird) {
        double best = Double.MAX_VALUE;
        for (net.minecraft.server.level.ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            best = Math.min(best, Math.sqrt(p.distanceToSqr(bird)));
        }
        return best;
    }

    private static FakePlayer fake(GameTestHelper helper, String name, Vec3 rel, float yaw) {
        ServerLevel level = helper.getLevel();
        String full = "am30f6_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-floor6:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(rel);
        player.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        player.setPos(at.x, at.y, at.z);
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(0.0F);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
