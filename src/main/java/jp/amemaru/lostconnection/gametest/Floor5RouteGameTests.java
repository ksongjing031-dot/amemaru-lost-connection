package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.altar.RepairDrone;
import jp.amemaru.lostconnection.enemy.altar.Sentinel;
import jp.amemaru.lostconnection.enemy.altar.Watcher;
import jp.amemaru.lostconnection.enemy.boss.AncientGuardian;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorGates;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.TowerService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 5階の道中とボス（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-7 の5階。docs/phase8_1130_floor5.md）。
 *
 * <ul>
 *   <li>道中の定義：番所のたき火・守り手の石板と見張り番の覚え書き（古代記録がある）・内郭の門の仕掛け石（ふたりで5秒・ひとりなら60秒）・
 *       監視の大眼の警報の区画・ぜんまいを抱えた修復ドローン（追跡）・分かれ道の灯台の守り（防衛）・選ぶ宝箱・奥の宝箱・日替わり・
 *       湧く数の上限</li>
 *   <li>監視の大眼：灯台の光のように回りながら見張る（見える扇は前だけ）</li>
 *   <li>防衛隊長の隊列の号令：寄りそっている人は、少ししか受けない（ボスの接続判定を先に学ぶ）</li>
 *   <li>ぜんまいを抱えた修復ドローン：だれも狙わず、傷つくと巣へ飛んで逃げる</li>
 *   <li>古代守護者：結び台の役目（盾の台・癒しの台）と、対の判定（二人ずつの組。組の友のそばに、ほかの組から離れて）</li>
 * </ul>
 * 実際の5階で、たき火・石板・隠し部屋・防衛のできごと・警報（区画の中で見つかると防衛兵が出る。すぐには鳴り直さない）を確かめるのは、
 * 5階を建てる通しのテスト（{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Floor5RouteGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 11月30日より前の、5階の湧く数の上限の合計（湧く数の上限は今の値を超えない）。 */
    private static final int SPAWN_MAX_BEFORE = 63;
    /** 11月30日より前の、5階の宝箱の数（足した宝箱は、この番号から）。 */
    private static final int CHESTS_BEFORE = 18;

    private Floor5RouteGameTests() {
    }

    /** 5階の道中の定義がそろっていて、石板と覚え書きは古代記録として残り、できごとの敵の定義がある。 */
    @GameTest(template = EMPTY)
    public static void floor5RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(5);
        check(helper, def != null, "5階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.restSpots().size() == 1 && "番所のたき火".equals(route.restSpots().get(0).name()),
                "5階の休み処（番所のたき火）がありません");
        check(helper, route.tablets().size() == 2, "5階の2つ目からの石板が2つではありません：" + route.tablets().size());
        for (FloorDef.Tablet tablet : route.tablets()) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 5 && record.title().equals(tablet.title());
            }
            check(helper, found, "「" + tablet.title() + "」の古代記録がありません");
        }
        // 追跡：ぜんまいを抱えた修復ドローン（ごほうびにぜんまい＝接続の柱 C の助け）
        check(helper, route.chases().size() == 1, "5階の追跡のできごとが1つではありません");
        FloorRoute.Chase chase = route.chases().get(0);
        EnemyDef drone = EnemyDefs.get(chase.variant());
        check(helper, drone != null && AmemaruMod.id("repair_drone").equals(drone.entity()) && !drone.bestiary() && drone.attack() == 0.0
                && drone.skills().isEmpty(), "ぜんまいを抱えた修復ドローンの定義が違います");
        check(helper, chase.items().stream().anyMatch(r -> AmemaruMod.id("drone_spring").equals(r.item())),
                "追跡のごほうびに、修復ドローンのぜんまいがありません");
        // 防衛：分かれ道の灯台の守り（供え物は翠の核片）
        check(helper, route.defenses().size() == 1, "5階の防衛のできごとが1つではありません");
        FloorRoute.Defense defense = route.defenses().get(0);
        check(helper, defense.seconds() >= 30 && defense.hp() > 0.0 && defense.wear() > 0.0 && defense.waves().size() >= 3
                && defense.spawns().size() >= 2 && !defense.items().isEmpty() && AmemaruMod.id("jade_core_shard").equals(defense.offering()),
                "分かれ道の灯台の守りの定義が足りません");
        boolean drones = false;
        for (FloorRoute.Wave wave : defense.waves()) {
            check(helper, net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(wave.enemy()), "防衛の敵がいません：" + wave.enemy());
            drones |= AmemaruMod.id("repair_drone").equals(wave.enemy());
        }
        check(helper, drones, "防衛の敵の組に、先に落とすべき修復ドローンがいません");
        // 警報：監視の大眼に見つかると、防衛兵が駆けつける
        check(helper, route.alarms().size() == 1, "5階の警報の区画が1つではありません");
        FloorRoute.Alarm alarm = route.alarms().get(0);
        check(helper, alarm.by().contains(AmemaruMod.id("watcher_great")) && AmemaruMod.id("sentinel").equals(alarm.enemy())
                && alarm.spawns().size() >= 2 && alarm.cooldownSeconds() >= 30, "監視の大眼の警報の定義が違います");
        boolean eyeInside = false;
        for (FloorDef.Guardian guardian : def.extras().guardians()) {
            if ("great_eye".equals(guardian.id())) {
                eyeInside = alarm.box().contains(guardian.pos());
            }
        }
        check(helper, eyeInside, "監視の大眼が、警報の区画の中にいません");
        // 内郭の門：ふたりで5秒のうちに。ひとりなら60秒。石はひとりで5秒のうちに走れないほど離れている
        FloorDef.SwitchGroup keep = def.extras().switchGroup("keep");
        check(helper, keep != null && keep.stones().size() == 2, "内郭の門の仕掛け石がありません");
        check(helper, FloorGates.windowFor(2, keep) == 5 && FloorGates.windowFor(1, keep) == 60 && FloorGates.windowFor(0, keep) == 60,
                "内郭の門の押す時間が違います（ふたり5秒・ひとり60秒）");
        double apart = Math.sqrt(keep.stones().get(0).distSqr(keep.stones().get(1)));
        check(helper, apart > 60.0, "内郭の仕掛け石が近すぎます（ひとりで5秒のうちに押せる）：" + apart);
        FloorDef.SwitchGroup shrine = def.extras().switchGroup("shrine");
        check(helper, shrine != null && FloorGates.windowFor(1, shrine) == shrine.windowSeconds(), "祠の門の押す時間が変わっています");
        // 宝箱：選ぶ宝箱（見張り番の部屋）と奥の宝箱（崩れた見張り台の高い段）
        List<FloorDef.ChestDef> choice = new ArrayList<>();
        boolean deep = false;
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                choice.add(chest);
            }
            deep |= AmemaruMod.id("chests/floor5_deep").equals(chest.lootTable());
            ResourceLocation loot = chest.lootTable();
            check(helper, loot != null && helper.getLevel().getServer().getLootData().getLootTable(loot) != LootTable.EMPTY,
                    "宝箱#" + chest.index() + " の中身の決まりがありません：" + loot);
        }
        check(helper, choice.size() == 2 && choice.get(0).choice().equals(choice.get(1).choice())
                && !choice.get(0).lootTable().equals(choice.get(1).lootTable()) && choice.get(0).index() >= CHESTS_BEFORE,
                "選ぶ宝箱が2つ（中身の違う組。足した番号）ではありません");
        check(helper, deep, "崩れた見張り台の高い段の宝箱が、奥の宝箱の中身になっていません");
        check(helper, TowerService.openableChests(def) == def.extras().chests().size() - 1, "ひとりが開けられる宝箱の数が違います");
        // 湧く所：上限の合計は今までどおり。日替わり
        int total = 0;
        int daily = 0;
        for (FloorDef.SpawnZone zone : def.spawns()) {
            total += zone.max();
            daily += zone.daily().isEmpty() ? 0 : 1;
            for (FloorDef.SpawnZone day : zone.daily()) {
                check(helper, day.max() <= zone.max(), "日替わりの日に、湧く数の上限が増えます：" + zone.id());
            }
        }
        check(helper, total <= SPAWN_MAX_BEFORE, "5階の湧く数の上限が、前より増えています：" + total);
        check(helper, daily >= 6, "5階の日替わりの湧く所が足りません：" + daily);
        // 中ボスとボスの定義
        EnemyDef captain = EnemyDefs.get(AmemaruMod.id("sentinel_captain"));
        check(helper, captain != null && captain.skills().containsKey("formation")
                && captain.skills().get("formation").param("linked_taken", 1.0) < 1.0, "防衛隊長に、隊列の号令がありません");
        EnemyDef eye = EnemyDefs.get(AmemaruMod.id("watcher_great"));
        check(helper, eye != null && eye.behavior("sweep_seconds", 0.0) > 0.0 && eye.behavior("vision_angle", 360.0) < 180.0,
                "監視の大眼が、回りながら見張りません");
        EnemyDef guardianDef = EnemyDefs.get(AmemaruMod.id("ancient_guardian"));
        check(helper, guardianDef != null && guardianDef.skills().containsKey("pairs") && AncientGuardian.SKILLS.contains("pairs"),
                "古代守護者に、対の判定がありません");
        helper.succeed();
    }

    /** 監視の大眼：狙う相手のいない間、回りながら見張る。見える扇は前だけ（後ろは見えない）。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void greatEyeSweeps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Watcher eye = ModEntities.WATCHER.get().create(level);
        check(helper, eye != null, "監視眼を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        eye.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        eye.setVariant(AmemaruMod.id("watcher_great"));
        level.addFreshEntity(eye);
        helper.runAfterDelay(2, () -> {
            check(helper, eye.sweepSeconds() > 0.0 && eye.visionAngle() < 180.0, "監視の大眼が、回りながら見張る定義になっていません");
            eye.setYRot(0.0F);
            Vec3 front = eye.position().add(Vec3.directionFromRotation(0.0F, 0.0F).scale(8.0));
            Vec3 back = eye.position().add(Vec3.directionFromRotation(0.0F, 180.0F).scale(8.0));
            check(helper, eye.testInGaze(front) && !eye.testInGaze(back), "見える扇が前だけになっていません");
            // 半分回ると、前と後ろが入れかわる
            int half = (int) Math.round(eye.sweepSeconds() * 20.0 / 2.0);
            eye.testSweep(half);
            check(helper, !eye.testInGaze(front) && eye.testInGaze(back), "回っても、見る向きが変わりません");
            eye.discard();
            helper.succeed();
        });
    }

    /** 防衛隊長の隊列の号令：寄りそっている（6ブロックのうちに仲間がいる）かの見分けと、号令の予兆。 */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void captainFormation(GameTestHelper helper) {
        Vec3 a = new Vec3(0.0, 0.0, 0.0);
        List<Vec3> group = List.of(a, new Vec3(4.0, 0.0, 0.0), new Vec3(20.0, 0.0, 0.0));
        check(helper, Sentinel.linked(a, group, 6.0), "4ブロック先の仲間と、寄りそっていると数えません");
        check(helper, !Sentinel.linked(new Vec3(20.0, 0.0, 0.0), group, 6.0), "離れた人を、寄りそっていると数えました");
        check(helper, !Sentinel.linked(a, List.of(a), 6.0), "自分ひとりで、寄りそっていると数えました");
        ServerLevel level = helper.getLevel();
        Sentinel captain = ModEntities.SENTINEL.get().create(level);
        check(helper, captain != null, "防衛兵を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        captain.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        captain.setVariant(AmemaruMod.id("sentinel_captain"));
        level.addFreshEntity(captain);
        int[] windup = new int[1];
        helper.runAfterDelay(2, () -> {
            captain.testStartFormation();
            check(helper, captain.ordering() && captain.isBusy(), "隊列の号令の予兆が始まりません");
            EnemyDef def = EnemyDefs.get(AmemaruMod.id("sentinel_captain"));
            windup[0] = def.skills().get("formation").windupTicks();
        });
        helper.runAfterDelay(2 + 80, () -> {
            check(helper, !captain.ordering(), "隊列の号令が終わりません（予兆 " + windup[0] + " tick）");
            captain.discard();
            helper.succeed();
        });
    }

    /** ぜんまいを抱えた修復ドローン：だれも狙わない。巣があれば、傷つくと巣へ飛んで逃げる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void springDroneFleesToDen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(5);
        check(helper, def != null, "5階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "drone");
        RepairDrone drone = ModEntities.REPAIR_DRONE.get().create(level);
        check(helper, drone != null, "修復ドローンを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        drone.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        drone.setVariant(chase.variant());
        BlockPos den = BlockPos.containing(at.add(16.0, 0.0, 0.0));
        // 11月30日：逃げる道の区画を読みこんだままにする（隣の区画へ入ると動かなくなり、テストの置き場所しだいで落ちていた）
        java.util.List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        drone.setDen(den, chase.notice());
        level.addFreshEntity(drone);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            drone.setTarget(player);
            check(helper, drone.getTarget() == null, "ぜんまいを抱えた修復ドローンが、人を狙いました");
            check(helper, !drone.running(), "だれもいないのに、ドローンが逃げだしました");
            start[0] = drone.position().distanceTo(Vec3.atCenterOf(den));
            drone.setEnemyHp(drone.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = drone.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, drone.isAlive() && now < start[0] - 1.5, "傷ついても、ドローンが巣へ逃げません：" + start[0] + " → " + now);
            drone.discard();
            helper.succeed();
        });
    }

    /** 古代守護者：結び台の役目（北と南は盾の台・東と西は癒しの台）と、対の判定の組と無事の見分け。 */
    @GameTest(template = EMPTY)
    public static void guardianDaisRolesAndPairs(GameTestHelper helper) {
        check(helper, AncientGuardian.guardDais(0) && !AncientGuardian.guardDais(1) && AncientGuardian.guardDais(2) && !AncientGuardian.guardDais(3),
                "結び台の役目の並びが違います（0・2 が盾の台、1・3 が癒しの台）");
        FloorDef def = FloorDefs.byNumber(5);
        check(helper, def != null, "5階の定義がありません");
        List<BlockPos> daises = def.features().bossMarks(AncientGuardian.DAISES);
        check(helper, daises.size() == 4, "結び台が4つではありません");
        // 盾の台（0・2）は南北に、癒しの台（1・3）は東西に向かい合う
        check(helper, daises.get(0).getX() == daises.get(2).getX() && daises.get(1).getZ() == daises.get(3).getZ(),
                "盾の台と癒しの台が、向かい合っていません");
        List<ServerPlayer> players = new ArrayList<>();
        double[][] spots = {{0, 0}, {3, 0}, {12, 0}, {15, 0}};
        for (int i = 0; i < spots.length; i++) {
            FakePlayer p = fake(helper, "pair" + i);
            Vec3 at = helper.absoluteVec(new Vec3(1.5 + spots[i][0], 1.0, 1.5 + spots[i][1]));
            p.setPos(at.x, at.y, at.z);
            players.add(p);
        }
        Map<UUID, Integer> groups = AncientGuardian.makePairs(players);
        check(helper, groups.get(players.get(0).getUUID()).equals(groups.get(players.get(1).getUUID()))
                && groups.get(players.get(2).getUUID()).equals(groups.get(players.get(3).getUUID()))
                && !groups.get(players.get(0).getUUID()).equals(groups.get(players.get(2).getUUID())), "近い人どうしで組になりません");
        for (ServerPlayer p : players) {
            check(helper, AncientGuardian.pairSafe(p, players, groups, 6.0, 4.0), "組の友のそばにいるのに、無事になりません");
        }
        // 組の友から離れる・ほかの組に近づくと、無事でない
        Vec3 far = helper.absoluteVec(new Vec3(1.5 - 10.0, 1.0, 1.5));
        players.get(0).setPos(far.x, far.y, far.z);
        check(helper, !AncientGuardian.pairSafe(players.get(0), players, groups, 6.0, 4.0), "組の友から離れても、無事になりました");
        Vec3 close = helper.absoluteVec(new Vec3(1.5 + 10.0, 1.0, 1.5));
        players.get(0).setPos(close.x, close.y, close.z);
        check(helper, !AncientGuardian.pairSafe(players.get(2), players, groups, 6.0, 4.0), "ほかの組の人が近いのに、無事になりました");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am30f5_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-floor5:" + name).getBytes(StandardCharsets.UTF_8));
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
