package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Hydram;
import jp.amemaru.lostconnection.enemy.waterway.Soujikihei;
import jp.amemaru.lostconnection.enemy.waterway.SuimonNezumi;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.RouteService;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.waterway.FloodgateService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 3階の道中（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-7 の3階。docs/phase8_1130_floor3.md）。
 *
 * <ul>
 *   <li>道中の定義：水路番のたき火・大水門の石板と水車番の覚え書き（古代記録がある）・鍵をくわえた水門ネズミと巣穴・
 *       管理局の点検路（ひとりで回せて45秒で閉じる水門・開くと管理局の金庫が沈む）・選ぶ宝箱・金庫の宝箱・日替わり</li>
 *   <li>時間つきのできごと：水門が開いている間に、片方のはしからもう片方のはしへ抜けると、ごほうび（人ごとに1日1回）。
 *       途中で水門が閉じると、しくじり</li>
 *   <li>鍵をくわえた水門ネズミ：だれも狙わず、傷つくと巣穴へ逃げる</li>
 *   <li>監督機兵：止め弁が開いている間だけ、横から打つと止まる（前からは当たらない）。止まると受けるダメージが増える。
 *       2人いれば左右の両方、ひとりなら片側でよい</li>
 *   <li>大水門の番人：前もって立てる青銅の堤は、水の大砲の線にかかると崩れ、大砲はその手前で止まる</li>
 * </ul>
 * 実際の3階で、たき火・石板・点検路・金庫・隠し部屋・できごとの出る所を確かめるのは、3階を建てる通しのテスト（{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Floor3RouteGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 11月30日より前の、3階の湧く数の上限の合計（湧く数の上限は今の値を超えない）。 */
    private static final int SPAWN_MAX_BEFORE = 102;
    /** 11月30日より前の、3階の宝箱の数（足した宝箱は、この番号から。開けた記録がずれないように）。 */
    private static final int CHESTS_BEFORE = 15;

    private Floor3RouteGameTests() {
    }

    /** 3階の道中の定義がそろっていて、石板と覚え書きは古代記録として残り、できごとの敵と点検路の水門の定義がある。 */
    @GameTest(template = EMPTY)
    public static void floor3RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(3);
        check(helper, def != null, "3階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.hideInGrass() >= 1.0, "3階の道中が動いていないか、草むらの倍率があります");
        check(helper, route.restSpots().size() == 1 && "水路番のたき火".equals(route.restSpots().get(0).name())
                && route.restSpots().get(0).radius() >= 3.0, "3階の休み処（水路番のたき火）がありません");
        check(helper, route.tablets().size() == 2, "3階の2つ目からの石板が2つではありません：" + route.tablets().size());
        for (FloorDef.Tablet tablet : route.tablets()) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 3 && record.title().equals(tablet.title());
            }
            check(helper, found, "石板「" + tablet.title() + "」の古代記録がありません");
        }
        check(helper, route.rescues().isEmpty(), "3階に救助のできごとがあります（3階は追跡と時間つき）");
        // 追跡：鍵をくわえた水門ネズミ
        check(helper, route.chases().size() == 1, "3階の追跡のできごとが1つではありません");
        FloorRoute.Chase chase = route.chases().get(0);
        EnemyDef rat = EnemyDefs.get(chase.variant());
        check(helper, rat != null && AmemaruMod.id("suimon_nezumi").equals(rat.entity()) && !rat.bestiary() && rat.attack() == 0.0
                && rat.aggroRange() == 0.0, "鍵をくわえた水門ネズミの定義が違います");
        check(helper, chase.spots().size() == 3 && !chase.escaped().isEmpty() && !chase.caught().isEmpty() && !chase.items().isEmpty(),
                "鍵をくわえた水門ネズミの出る所・ことば・ごほうびが足りません");
        // 時間つき：管理局の点検路（ひとりで回せて、決まった秒数で閉じる水門。開くと金庫が沈む）
        check(helper, route.timed().size() == 1, "3階の時間つきのできごとが1つではありません");
        FloorRoute.Timed timed = route.timed().get(0);
        FloorFeatures.Floodgate gate = def.features().floodgate(timed.gate());
        check(helper, gate != null && gate.single() && !gate.sealed() && gate.seconds() >= 30 && gate.valves().size() == 2,
                "点検路の水門が、ひとりで回せて決まった秒数で閉じる水門ではありません");
        check(helper, gate.floods().contains("vault") && gate.floods().contains("vault_hall") && gate.closes().size() == 1
                && gate.floodExit() != null, "点検路の水門を開けたとき、管理局の金庫が沈みません");
        for (String id : gate.floods()) {
            check(helper, def.features().waterSection(id) != null, "沈める水の区画 " + id + " がありません");
        }
        check(helper, timed.ends().size() == 2 && timed.exp() > 0 && !timed.items().isEmpty() && !timed.done().isEmpty()
                && !timed.failed().isEmpty(), "時間つきのできごとのはし・ごほうび・ことばが足りません");
        // 時間つきのはしの箱は、点検路の水の区画の外（扉の外。水門が閉じていても立てる）
        FloorFeatures.WaterSection conduit = def.features().waterSection(gate.drains().get(0));
        AABB water = new AABB(conduit.min().getX(), conduit.low(), conduit.min().getZ(), conduit.max().getX() + 1, conduit.high() + 1,
                conduit.max().getZ() + 1);
        for (AABB end : timed.ends()) {
            check(helper, !end.intersects(water), "時間つきのはしの箱が、点検路の水の中にかかっています：" + end);
        }
        // 宝箱：選ぶ宝箱（水車番の隠し部屋の2つ）と、管理局の金庫の宝箱。中身の決まりがある
        List<FloorDef.ChestDef> choice = new ArrayList<>();
        FloorDef.ChestDef vault = null;
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                choice.add(chest);
            }
            if (AmemaruMod.id("chests/floor3_vault").equals(chest.lootTable())) {
                vault = chest;
            }
            ResourceLocation loot = chest.lootTable();
            check(helper, loot != null && helper.getLevel().getServer().getLootData().getLootTable(loot) != LootTable.EMPTY,
                    "宝箱#" + chest.index() + " の中身の決まりがありません：" + loot);
        }
        check(helper, choice.size() == 2 && choice.get(0).choice().equals(choice.get(1).choice())
                && !choice.get(0).lootTable().equals(choice.get(1).lootTable()), "選ぶ宝箱が2つ（中身の違う組）ではありません");
        check(helper, choice.get(0).index() >= CHESTS_BEFORE && vault != null && vault.index() >= CHESTS_BEFORE,
                "足した宝箱が、前からある宝箱の番号を使っています（開けた記録がずれる）");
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
        check(helper, total <= SPAWN_MAX_BEFORE, "3階の湧く数の上限が、前より増えています：" + total);
        check(helper, daily >= 6, "3階の日替わりの湧く所が足りません：" + daily);
        // 回廊の見張りは、たき火のそばに来ない
        Vec3 fire = Vec3.atBottomCenterOf(route.restSpots().get(0).pos());
        for (FloorDef.SpawnZone base : def.spawns()) {
            List<FloorDef.SpawnZone> days = new ArrayList<>(base.daily());
            days.add(base);
            for (FloorDef.SpawnZone zone : days) {
                check(helper, zone.center().subtract(fire).horizontalDistance() >= 14.0, "湧く所が、水路番のたき火のそばにあります：" + zone.id());
                for (BlockPos point : zone.route()) {
                    check(helper, Vec3.atBottomCenterOf(point).subtract(fire).horizontalDistance() >= 12.0,
                            "見張りが、水路番のたき火のそばを通ります：" + zone.id() + " " + point);
                }
            }
        }
        helper.succeed();
    }

    /**
     * 時間つきのできごと：点検路の水門が開いている間に、南のはしの箱に入ると走りだし、北のはしの箱に着くとごほうび（人ごとに1日1回）。
     * 走っている間に水門が閉じると、しくじる。水門の開け閉めは、記録（{@link FloodgateService.Data}）だけを変える（ブロックは変えない）。
     */
    @GameTest(template = EMPTY)
    public static void conduitRunRewardsOncePerDay(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(3);
        check(helper, def != null, "3階の定義がありません");
        FloorRoute.Timed timed = def.features().route().timed().get(0);
        FakePlayer player = fake(helper, "conduit");
        PlayerData data = data(player);
        int day = 23;
        data.getStory().remove(RouteService.rewardFlag(def, timed.id(), day));
        FloodgateService.Data gates = FloodgateService.Data.get(server);
        boolean wasOpen = FloodgateService.isOpen(server, 3, timed.gate());
        try {
            gates.close(3, timed.gate());
            // 水門が閉じている間は、はしの箱に入っても走りださない
            stand(player, def, timed.ends().get(0));
            RouteService.tickTimed(def, timed, List.of(player), day);
            check(helper, !RouteService.timedRunning(player), "水門が閉じているのに、時間つきのできごとが始まりました");
            gates.open(3, timed.gate());
            RouteService.tickTimed(def, timed, List.of(player), day);
            check(helper, RouteService.timedRunning(player), "水門が開いている間に、はしの箱に入っても走りだしません");
            Item first = ForgeRegistries.ITEMS.getValue(timed.items().get(0).item());
            int before = count(player.getInventory(), first);
            stand(player, def, timed.ends().get(1));
            RouteService.tickTimed(def, timed, List.of(player), day);
            check(helper, !RouteService.timedRunning(player) && count(player.getInventory(), first) >= before + timed.items().get(0).count(),
                    "もう片方のはしに着いても、ごほうびがもらえません");
            // 同じ日の2回目：抜けられるが、ごほうびはない
            RouteService.tickTimed(def, timed, List.of(player), day);
            check(helper, RouteService.timedRunning(player), "北のはしからも、走りだせません");
            int again = count(player.getInventory(), first);
            stand(player, def, timed.ends().get(0));
            RouteService.tickTimed(def, timed, List.of(player), day);
            check(helper, !RouteService.timedRunning(player) && count(player.getInventory(), first) == again, "同じ日に、2回ごほうびがもらえました");
            // 走っている間に水門が閉じる：しくじり
            RouteService.tickTimed(def, timed, List.of(player), day);
            check(helper, RouteService.timedRunning(player), "南のはしから、走りだせません");
            gates.close(3, timed.gate());
            RouteService.tickTimed(def, timed, List.of(player), day);
            check(helper, !RouteService.timedRunning(player), "水門が閉じても、時間つきのできごとが続いています");
        } finally {
            if (wasOpen) {
                gates.open(3, timed.gate());
            } else {
                gates.close(3, timed.gate());
            }
            RouteService.forget(player.getUUID());
            data.getStory().remove(RouteService.rewardFlag(def, timed.id(), day));
        }
        helper.succeed();
    }

    /** 鍵をくわえた水門ネズミ：だれも狙わない。巣穴があれば、傷つくと巣穴へ逃げる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void keyRatFleesToDen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(3);
        check(helper, def != null, "3階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "keyrat");
        SuimonNezumi rat = ModEntities.SUIMON_NEZUMI.get().create(level);
        check(helper, rat != null, "水門ネズミを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        rat.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        rat.setVariant(chase.variant());
        // 11月30日：巣はテストの場所のすぐ東の空き地に（16ブロック先は、となりのテストの建物の中になることがあり、地面を歩く敵は
        // 巣への道を作れなかった。巣のブロックがふさがっていると、道の行き先が建物の上になる）。4ブロック先：テストの置き場所は、
        // まわり（東は3ブロック）だけ平らにならされる。6ブロック先は、その外の自然の地形（丘の中）になることがあった
        BlockPos den = BlockPos.containing(at.add(4.0, 0.0, 0.0));
        // 12月8日：巣までの床を敷く。テストの置き場所のまわりは、下3ブロックまで空気にされる。クライアントでの自動テスト（ふつうの
        // 地形の世界）では、そこが穴になり、ネズミは穴の底（巣の真下、4.5ブロック下）へ降りて、巣との距離がかえって開いていた
        for (int x = 0; x <= 5; x++) {
            for (int z = 0; z <= 2; z++) {
                helper.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        // 11月30日：逃げる道の区画を読みこんだままにする（隣の区画へ入ると動かなくなり、テストの置き場所しだいで落ちていた）
        java.util.List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        rat.setDen(den, chase.notice());
        level.addFreshEntity(rat);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            rat.setTarget(player);
            check(helper, rat.getTarget() == null, "鍵をくわえた水門ネズミが、人を狙いました");
            check(helper, !rat.running(), "だれもいないのに、鍵をくわえた水門ネズミが逃げだしました");
            start[0] = rat.position().distanceTo(Vec3.atCenterOf(den));
            rat.setEnemyHp(rat.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = rat.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, rat.isAlive() && now < start[0] - 2.0, "傷ついても、鍵をくわえた水門ネズミが巣穴へ逃げません：" + start[0] + " → " + now);
            rat.discard();
            helper.succeed();
        });
    }

    /**
     * 監督機兵の止め弁：弁が開いている（噴射のため）間だけ、横から打つと止まる。前から打っても弁には当たらない。止まると、よろめいて
     * 受けるダメージが {@code jet.stop_weak} 倍。2人いれば左右の両方、ひとりなら片側でよい（自動テストの人は、そばの人に数えない）。
     */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void overseerValvesStopJet(GameTestHelper helper) {
        check(helper, Soujikihei.stops(true, true, false) && !Soujikihei.stops(true, false, false) && !Soujikihei.stops(false, true, false)
                && Soujikihei.stops(false, true, true) && !Soujikihei.stops(false, false, true), "止め弁の決まり（2人なら両側・ひとりなら片側）が違います");
        ServerLevel level = helper.getLevel();
        Soujikihei overseer = ModEntities.SOUJIKIHEI.get().create(level);
        check(helper, overseer != null, "水路掃除機兵を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        overseer.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        overseer.setVariant(AmemaruMod.id("soujikihei_overseer"));
        level.addFreshEntity(overseer);
        FakePlayer player = fake(helper, "overseer");
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("soujikihei_overseer"));
        check(helper, def != null && def.skills().containsKey("jet"), "監督機兵の噴射の技がありません");
        double weak = def.skills().get("jet").param("stop_weak", 1.0);
        helper.runAfterDelay(2, () -> {
            check(helper, overseer.twinStop() && weak > 1.0, "監督機兵に止め弁がありません");
            overseer.setYRot(0.0F);
            overseer.setYBodyRot(0.0F);
            Vec3 look = Vec3.directionFromRotation(0.0F, 0.0F);
            Vec3 right = new Vec3(-look.z, 0.0, look.x);
            double base = overseer.damageTakenMultiplier(null);
            // 弁が閉じている間は、横から打っても止まらない
            moveNear(player, overseer, right.scale(3.0));
            overseer.onDamagedBy(player, 1.0);
            check(helper, !overseer.jetStopped() && !overseer.valveHit(1), "噴射のための外なのに、止め弁を打てました");
            overseer.openValves();
            check(helper, overseer.valvesOpen(), "止め弁が開きません");
            // 前から打っても、弁には当たらない
            moveNear(player, overseer, look.scale(3.0));
            overseer.onDamagedBy(player, 1.0);
            check(helper, !overseer.valveHit(1) && !overseer.valveHit(-1) && !overseer.jetStopped(), "前から打って、止め弁に当たりました");
            // 横から打つ（そばに人がひとり：片側で止まる）
            moveNear(player, overseer, right.scale(3.0));
            overseer.onDamagedBy(player, 1.0);
            check(helper, overseer.jetStopped() && !overseer.valvesOpen(), "横から止め弁を打っても、噴射が止まりません");
            check(helper, Math.abs(overseer.damageTakenMultiplier(null) - base * weak) < 1.0E-6,
                    "噴射が止まっても、受けるダメージが増えません：" + base + " → " + overseer.damageTakenMultiplier(null));
            overseer.discard();
            helper.succeed();
        });
    }

    /** 大水門の番人：前もって立てる青銅の堤は、水の大砲の線にかかると崩れ、大砲はその手前で止まる（崩れたあとは、奥まで届く）。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void hydramDikesBreakOnCannonLine(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("hydram"));
        check(helper, def != null && def.skills().containsKey("flood") && def.skills().get("flood").param("lead", 0.0) > 0.0,
                "大水門の番人に、堤を前もって立てる決まり（flood.lead）がありません");
        Hydram hydram = ModEntities.HYDRAM.get().create(level);
        check(helper, hydram != null, "大水門の番人を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        hydram.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        try {
            check(helper, hydram.forceSkill("dikes") && hydram.dikeCount() > 0, "堤が立ちません");
            List<Vec3> centers = hydram.dikeCenters();
            int walls = centers.size();
            check(helper, walls == Math.max(3, (int) def.skills().get("flood").param("walls", 4.0)), "堤の数が違います：" + walls);
            Vec3 c = centers.get(0);
            Vec3 out = c.subtract(hydram.position()).multiply(1.0, 0.0, 1.0);
            double toDike = out.length();
            Vec3 behind = hydram.position().add(out.scale(2.0));
            double reach = hydram.testCannonReach(behind);
            check(helper, reach < toDike && hydram.dikeCenters().size() == walls - 1,
                    "水の大砲が、線の上の堤の手前で止まらないか、堤が崩れません：届く " + reach + "・堤まで " + toDike);
            double again = hydram.testCannonReach(behind);
            check(helper, again > toDike && hydram.dikeCenters().size() == walls - 1, "崩れた堤のあとも、水の大砲が止まります：" + again);
        } finally {
            hydram.discard();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    /** 箱（階の座標）の底のまん中に立つ。 */
    private static void stand(FakePlayer player, FloorDef def, AABB box) {
        Vec3 at = def.originVec().add((box.minX + box.maxX) / 2.0, box.minY, (box.minZ + box.maxZ) / 2.0);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
    }

    private static void moveNear(FakePlayer player, Soujikihei overseer, Vec3 offset) {
        Vec3 at = overseer.position().add(offset);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
    }

    private static int count(Inventory inventory, Item item) {
        int n = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(item)) {
                n += inventory.getItem(i).getCount();
            }
        }
        return n;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am30f3_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-floor3:" + name).getBytes(StandardCharsets.UTF_8));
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
