package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Valgrim;
import jp.amemaru.lostconnection.enemy.castle.FrostHound;
import jp.amemaru.lostconnection.enemy.castle.FrozenGuard;
import jp.amemaru.lostconnection.enemy.castle.ShelfWraith;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.castle.LineageService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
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
 * 9階の道中とボス（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-7 の9階。docs/phase8_1130_floor9.md）。
 *
 * <ul>
 *   <li>道中の定義：前廊の暖炉・近衛の碑と近衛長の覚え書き（古代記録がある）・封蝋をくわえた霜の猟犬（追跡）・庭園の灯の守り
 *       （防衛。王家の封蝋を供える）・女王の抜け道（隠し戸2つと留め金）・選ぶ宝箱・奥の宝箱・日替わり・湧く数の上限・新しい数</li>
 *   <li>近衛長の部下を引き離す手段：縫いとめた部下は集えに応じず、鎖が細くなる。膝をついた部下は鎖が切れる。呼び声に引かれた部下は
 *       集えに応じない</li>
 *   <li>近衛の行進：構えの間に隊列の半分が崩れると止まり、近衛長が崩れる</li>
 *   <li>綴じ手：綴じた頁がつながっている間は硬く、綴じ糸がすべて切れるとほどけて、多く受ける（盾の誓いの予習）</li>
 *   <li>封蝋をくわえた霜の猟犬：だれも狙わず、傷つくと巣へ逃げる</li>
 *   <li>女王の抜け道の開いた戸は、保存され、進行日が変わると閉じる</li>
 * </ul>
 * 実際の9階で、暖炉・石板・近衛長の控えの間・防衛のできごとを確かめるのは、9階を建てる通しのテスト（{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Floor9RouteGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    /** 11月30日より前の、9階の湧く数の上限の合計（湧く数の上限は今の値を超えない）。 */
    private static final int SPAWN_MAX_BEFORE = 96;
    /** 11月30日より前の、9階の宝箱の数（足した宝箱は、この番号から）。 */
    private static final int CHESTS_BEFORE = 19;

    private Floor9RouteGameTests() {
    }

    /** 9階の道中の定義がそろっていて、碑と覚え書きは古代記録として残り、できごとの敵の定義と、ボスと中ボスの新しい数がある。 */
    @GameTest(template = EMPTY)
    public static void floor9RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(9);
        check(helper, def != null, "9階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.restSpots().size() == 1 && "前廊の暖炉".equals(route.restSpots().get(0).name()),
                "9階の休み処（前廊の暖炉）がありません");
        check(helper, route.tablets().size() == 2, "9階の2つ目からの石板が2つではありません：" + route.tablets().size());
        for (FloorDef.Tablet tablet : route.tablets()) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 9 && record.title().equals(tablet.title());
            }
            check(helper, found, "「" + tablet.title() + "」の古代記録がありません");
        }
        // 追跡：封蝋をくわえた霜の猟犬
        check(helper, route.chases().size() == 1, "9階の追跡のできごとが1つではありません");
        FloorRoute.Chase chase = route.chases().get(0);
        EnemyDef thief = EnemyDefs.get(chase.variant());
        check(helper, thief != null && AmemaruMod.id("frost_hound").equals(thief.entity()) && !thief.bestiary() && thief.attack() == 0.0
                && thief.skills().isEmpty(), "封蝋をくわえた霜の猟犬の定義が違います");
        // 防衛：庭園の灯の守り（供え物は王家の封蝋＝9階のアクセサリーの材料に残すか、灯に使うか）
        check(helper, route.defenses().size() == 1, "9階の防衛のできごとが1つではありません");
        FloorRoute.Defense defense = route.defenses().get(0);
        check(helper, defense.seconds() >= 30 && defense.hp() > 0.0 && defense.waves().size() >= 3 && defense.spawns().size() >= 2
                && !defense.items().isEmpty() && AmemaruMod.id("royal_seal").equals(defense.offering()), "庭園の灯の守りの定義が足りません");
        for (FloorRoute.Wave wave : defense.waves()) {
            check(helper, net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(wave.enemy()), "防衛の敵がいません：" + wave.enemy());
            check(helper, !AmemaruMod.id("frozen_guard").equals(wave.enemy()), "防衛の敵に、凍れる近衛兵がいます（像のまま立って、灯へ来ない）");
        }
        // 宝箱：選ぶ宝箱（近衛長の控えの間）と奥の宝箱（北西の塔の上）
        List<FloorDef.ChestDef> choice = new ArrayList<>();
        boolean deep = false;
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                choice.add(chest);
            }
            deep |= AmemaruMod.id("chests/floor9_deep").equals(chest.lootTable());
            ResourceLocation loot = chest.lootTable();
            check(helper, loot != null && helper.getLevel().getServer().getLootData().getLootTable(loot) != LootTable.EMPTY,
                    "宝箱#" + chest.index() + " の中身の決まりがありません：" + loot);
        }
        check(helper, choice.size() == 2 && choice.get(0).choice().equals(choice.get(1).choice())
                && !choice.get(0).lootTable().equals(choice.get(1).lootTable()) && choice.get(0).index() >= CHESTS_BEFORE,
                "選ぶ宝箱が2つ（中身の違う組。足した番号）ではありません");
        check(helper, deep, "北西の塔の上の宝箱が、奥の宝箱の中身になっていません");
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
        check(helper, total <= SPAWN_MAX_BEFORE, "9階の湧く数の上限が、前より増えています：" + total);
        check(helper, daily >= 6, "9階の日替わりの湧く所が足りません：" + daily);
        // 女王の抜け道：隠し戸2つ（書斎の書棚の戸・控えの間の南の戸）。どちらも内がわの留め金がある
        FloorFeatures.Passage passage = def.features().lineage() == null ? null : def.features().lineage().passage();
        check(helper, passage != null && passage.doors().size() == 2, "女王の抜け道の隠し戸が2つではありません");
        for (FloorFeatures.PassageDoor door : passage.doors()) {
            BlockPos latch = door.latch();
            BlockPos min = door.door().min();
            BlockPos max = door.door().max();
            boolean beside = latch.getX() >= min.getX() - 1 && latch.getX() <= max.getX() + 1 && latch.getY() >= min.getY() - 1
                    && latch.getY() <= max.getY() + 1 && latch.getZ() >= min.getZ() - 1 && latch.getZ() <= max.getZ() + 1;
            check(helper, beside, "抜け道の留め金が、隠し戸のそばにありません：" + latch);
        }
        // ヴァルグリム（縫い止めで細くなる鎖・行進を止める）と部下（縫い止め・足払いの秒）、綴じ手と綴じられた頁の数
        EnemyDef valgrim = EnemyDefs.get(AmemaruMod.id("valgrim"));
        check(helper, valgrim != null && valgrim.skills().get("oath").param("pinned_range", 0.0) > 0.0
                && valgrim.skills().get("oath").param("pinned_range", 0.0) < valgrim.skills().get("oath").range()
                && valgrim.skills().get("march").param("stop_ratio", 0.0) > 0.0, "ヴァルグリムの細くなる鎖・行進を止める数がありません");
        EnemyDef guard = EnemyDefs.get(Valgrim.GUARD_VARIANT);
        check(helper, guard != null && guard.behavior("pin_seconds", 0.0) > 0.0 && guard.behavior("trip_seconds", 0.0) > 0.0,
                "近衛長の近衛の、縫い止め・足払いの秒がありません");
        EnemyDef binder = EnemyDefs.get(AmemaruMod.id("shelf_wraith_binder"));
        check(helper, binder != null && binder.behavior("thread_count", 0.0) >= 1.0 && binder.behavior("thread_ward", 1.0) < 1.0
                && binder.behavior("unbound_taken", 0.0) > 1.0 && binder.behavior("page_taken", 1.0) < 1.0, "綴じ手の綴じ糸の数がありません");
        EnemyDef page = EnemyDefs.get(AmemaruMod.id("shelf_wraith_page"));
        check(helper, page != null && AmemaruMod.id("shelf_wraith").equals(page.entity()) && !page.bestiary() && page.attack() > 0.0
                && page.skills().containsKey("needle") && !page.skills().containsKey("storm"), "綴じられた頁の定義が違います");
        helper.succeed();
    }

    /** 近衛長の部下：縫いとめた部下は集えに応じず鎖が細くなる。膝をついた部下は鎖が切れる。呼び声に引かれた部下は集えに応じない。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void valgrimGuardsCanBeHeld(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "held");
        Valgrim boss = spawnBoss(helper);
        EnemyDef def = EnemyDefs.forType(ModEntities.VALGRIM.get());
        check(helper, def != null, "ヴァルグリムの定義がありません");
        EnemyDef.Skill oath = def.skill("oath", 0, 0, 0, 12);
        double pinned = oath.param("pinned_range", 6.0);
        // 12月1日：自動テストの数が増えて並びが変わったとき、テストの場所の外（となりとのすき間）に置いた部下が、となりのテストに
        // 巻きこまれて1人いなくなり、つながりが2になった。部下は、テストの場所の中の三つの角に置き、この確かめの間は傷つかないようにする
        // （確かめるのは誓いの鎖と、縫い止め・足払い・呼び声。部下を倒すことはしない）
        FrozenGuard a = spawnGuard(helper, new Vec3(2.6, 1.0, 0.4));
        FrozenGuard b = spawnGuard(helper, new Vec3(0.4, 1.0, 2.6));
        FrozenGuard c = spawnGuard(helper, new Vec3(0.4, 1.0, 0.4));
        for (FrozenGuard g : List.of(a, b, c)) {
            g.setInvulnerable(true);
        }
        helper.runAfterDelay(2, () -> {
            for (FrozenGuard g : List.of(a, b, c)) {
                boss.testAddGuard(g);
            }
            boss.testTickOath(level);
            check(helper, boss.linkedCount() == 3, "そばの部下3人が、誓いでつながりません：" + boss.linkedCount());
            // 縫い止め：動けず、呼ばれても応じない。近衛長から pinned_range より遠いと（12より近くても）鎖が切れる
            a.onPlayerSkill(AmemaruMod.id("archer/pinning_arrow"), player);
            check(helper, a.pinned() && a.held(), "縫い止めの矢が当たっても、部下が縫いとめられません");
            check(helper, !a.rallyTo(boss.position(), 40), "縫いとめた部下が、集えに応じました");
            a.moveTo(boss.getX() + (pinned + oath.range()) / 2.0, boss.getY(), boss.getZ(), 0.0F, 0.0F);
            boss.testTickOath(level);
            check(helper, !a.oathLinked() && boss.linkedCount() == 2, "縫いとめた部下を近衛長から離しても（細くなった鎖の外）、鎖が切れません");
            // 足払い：膝をついている間は、そばにいても鎖が切れる
            b.onPlayerSkill(AmemaruMod.id("rogue/hamstring"), player);
            check(helper, b.tripped() && !b.rallyTo(boss.position(), 40), "足払いが当たっても、部下が膝をつきません");
            boss.testTickOath(level);
            check(helper, !b.oathLinked() && boss.linkedCount() == 1, "膝をついた部下の鎖が切れません");
            // ほかのスキルでは、何も起きない
            c.onPlayerSkill(AmemaruMod.id("knight/heavy_slash"), player);
            check(helper, !c.held(), "ほかのスキルで、部下が近衛長から外れました");
            // 呼び声：引かれている間は、集えに応じない
            jp.amemaru.lostconnection.combat.TauntService.taunt(c, player, 100, level.getGameTime());
            check(helper, c.called() && !c.rallyTo(boss.position(), 40), "呼び声に引かれた部下が、集えに応じました");
            // 最後のつながりが切れると、近衛長が崩れる
            c.moveTo(boss.getX() + oath.range() + 4.0, boss.getY(), boss.getZ(), 0.0F, 0.0F);
            boss.testTickOath(level);
            check(helper, boss.linkedCount() == 0 && boss.crumbled(), "つながりがすべて切れても、近衛長が崩れません");
            for (FrozenGuard g : List.of(a, b, c)) {
                g.discard();
            }
            boss.discard();
            helper.succeed();
        });
    }

    /** 近衛の行進：構えの間に隊列の半分が崩れると、行進が止まり、近衛長が崩れる。崩さなければ、構えが続く。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void valgrimMarchCanBeStopped(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "march");
        Valgrim boss = spawnBoss(helper);
        FrozenGuard a = spawnGuard(helper, new Vec3(3.5, 1.0, 1.5));
        FrozenGuard b = spawnGuard(helper, new Vec3(1.5, 1.0, 3.5));
        helper.runAfterDelay(2, () -> {
            boss.testAddGuard(a);
            boss.testAddGuard(b);
            boss.testTickOath(level);
            check(helper, boss.linkedCount() == 2, "そばの部下2人が、誓いでつながりません");
            check(helper, boss.testStartMarch(level, List.<ServerPlayer>of(player)) && boss.marching(), "近衛の行進の構えが始まりません");
            check(helper, boss.marchNeed() == 1, "隊列2人のとき、止めるのに崩す数が1ではありません：" + boss.marchNeed());
            boss.testTickMarch(level);
            check(helper, boss.marching() && !boss.marchStopped(), "だれも崩していないのに、行進が止まりました");
            b.onPlayerSkill(AmemaruMod.id("rogue/hamstring"), player);
            boss.testTickOath(level);
            boss.testTickMarch(level);
            check(helper, boss.marchStopped() && !boss.marching() && boss.crumbled(), "隊列の半分を崩しても、行進が止まらず、近衛長が崩れません");
            a.discard();
            b.discard();
            boss.discard();
            helper.succeed();
        });
    }

    /** 綴じ手：綴じた頁がつながっている間は綴じ手も頁も硬い。頁を離すと綴じ糸が切れ、綴じ手がほどけて多く受ける。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void binderThreadsWeakenWhenSeparated(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShelfWraith binder = ModEntities.SHELF_WRAITH.get().create(level);
        check(helper, binder != null, "書架霊を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        binder.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        binder.setVariant(AmemaruMod.id("shelf_wraith_binder"));
        level.addFreshEntity(binder);
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("shelf_wraith_binder"));
        check(helper, def != null, "綴じ手の定義がありません");
        helper.runAfterDelay(2, () -> {
            check(helper, binder.isBinder() && !binder.isPage(), "綴じ手が、綴じ手だと分かりません");
            int made = binder.summonPages(level, null);
            List<ShelfWraith> pages = binder.livingPages(level);
            check(helper, made == (int) Math.round(def.behavior("thread_count", 2.0)) && pages.size() == made, "綴じ手が頁を呼びません：" + made);
            binder.tickThreads(level);
            check(helper, binder.threadedCount() == made, "呼んだ頁が、綴じ糸でつながりません：" + binder.threadedCount());
            check(helper, Math.abs(binder.damageTakenMultiplier(null) - def.behavior("thread_ward", 0.4)) < EPSILON,
                    "頁がつながっている間、綴じ手が硬くなりません：" + binder.damageTakenMultiplier(null));
            ShelfWraith first = pages.get(0);
            check(helper, first.isPage() && Math.abs(first.damageTakenMultiplier(null) - def.behavior("page_taken", 0.25)) < EPSILON,
                    "綴じ糸でつながった頁が、硬くなりません：" + first.damageTakenMultiplier(null));
            // 頁を引き離す（綴じ糸の届く距離の外へ）
            double far = def.behavior("thread_range", 14.0) + 6.0;
            for (ShelfWraith p : pages) {
                p.moveTo(binder.getX() + far, binder.getY(), binder.getZ(), 0.0F, 0.0F);
            }
            binder.tickThreads(level);
            check(helper, binder.threadedCount() == 0 && binder.unbound(), "頁を引き離しても、綴じ手がほどけません");
            check(helper, Math.abs(binder.damageTakenMultiplier(null) - def.behavior("unbound_taken", 1.5)) < EPSILON,
                    "ほどけた綴じ手が、多く受けません：" + binder.damageTakenMultiplier(null));
            check(helper, Math.abs(first.damageTakenMultiplier(null) - 1.0) < EPSILON, "引き離した頁が、まだ硬いです");
            binder.discard();
            check(helper, binder.livingPages(level).isEmpty() && pages.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved),
                    "綴じ手が消えても、頁が残っています");
            helper.succeed();
        });
    }

    /** 封蝋をくわえた霜の猟犬：だれも狙わない。巣があれば、傷つくと巣へ走って逃げる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void sealHoundFleesToDen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(9);
        check(helper, def != null, "9階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "hound");
        FrostHound hound = ModEntities.FROST_HOUND.get().create(level);
        check(helper, hound != null, "霜の猟犬を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        hound.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        hound.setVariant(chase.variant());
        // 巣はテストの場所のすぐ東、平らにならされた中に（地面を歩く敵。4階の結晶甲虫と同じ4ブロック先）
        BlockPos den = BlockPos.containing(at.add(4.0, 0.0, 0.0));
        // 11月30日：猟犬の足もとから巣まで、石の床と頭の上の空きを作る。テストの置き場所の床は、テストの印のブロック（0, 0, 0）の
        // ほかは1つ下にあることがあり、猟犬は生まれてすぐ1ブロック落ちる。落ちている間は道を作れず、巣へ向かう道ができるのが
        // 次に道を作り直すとき（0.5秒あと）まで遅れて、CI で落ちた（体の大きな甲虫は、テストの印のブロックの上に立てていた）
        for (int x = 1; x <= 6; x++) {
            for (int z = 0; z <= 2; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
        }
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        hound.setDen(den, chase.notice());
        level.addFreshEntity(hound);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            hound.setTarget(player);
            check(helper, hound.getTarget() == null, "封蝋をくわえた猟犬が、人を狙いました");
            check(helper, !hound.running(), "だれもいないのに、猟犬が逃げだしました");
            start[0] = hound.position().distanceTo(Vec3.atCenterOf(den));
            hound.setEnemyHp(hound.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(12, () -> {
            check(helper, hound.running(), "傷ついても、猟犬が逃げだしません");
            BlockPos target = hound.getNavigation().getTargetPos();
            check(helper, target != null && target.distSqr(den) <= 2.0 * 2.0, "傷ついても、猟犬が巣へ向かいません：" + target);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = hound.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, hound.isAlive() && now <= start[0] + 0.5, "傷ついた猟犬が、巣から離れました：" + start[0] + " → " + now);
            hound.discard();
            helper.succeed();
        });
    }

    /** 女王の抜け道の開いた戸は保存され、進行日が変わる（記録を消す）と閉じる。ほかの階・ほかの戸とまざらない。 */
    @GameTest(template = EMPTY)
    public static void passageDoorsStayOpenForTheDay(GameTestHelper helper) {
        LineageService.Data data = new LineageService.Data();
        check(helper, !data.passageOpen(9, 0) && !data.passageOpen(9, 1), "はじめから、抜け道の戸が開いています");
        check(helper, data.openPassage(9, 1) && !data.openPassage(9, 1), "抜け道の戸を開けられないか、2回開けられました");
        check(helper, data.passageOpen(9, 1) && !data.passageOpen(9, 0) && !data.passageOpen(8, 1), "開けた戸と、ほかの戸がまざっています");
        LineageService.Data loaded = LineageService.Data.load(data.save(new CompoundTag()));
        check(helper, loaded.passageOpen(9, 1) && !loaded.passageOpen(9, 0), "開けた抜け道の戸が、保存されません");
        loaded.clear();
        check(helper, !loaded.passageOpen(9, 1), "進行日が変わっても、抜け道の戸が閉じません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static Valgrim spawnBoss(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Valgrim boss = ModEntities.VALGRIM.get().create(level);
        check(helper, boss != null, "ヴァルグリムを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        boss.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        boss.setNoAi(true);
        level.addFreshEntity(boss);
        return boss;
    }

    private static FrozenGuard spawnGuard(GameTestHelper helper, Vec3 local) {
        ServerLevel level = helper.getLevel();
        FrozenGuard guard = ModEntities.FROZEN_GUARD.get().create(level);
        check(helper, guard != null, "凍れる近衛兵を作れません");
        Vec3 at = helper.absoluteVec(local);
        guard.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        guard.setVariant(Valgrim.GUARD_VARIANT);
        guard.wakeNow();
        guard.setNoAi(true);
        level.addFreshEntity(guard);
        return guard;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am30f9_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-floor9:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
