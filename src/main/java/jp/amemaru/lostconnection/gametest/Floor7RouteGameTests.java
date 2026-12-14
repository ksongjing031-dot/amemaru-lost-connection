package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Reflecta;
import jp.amemaru.lostconnection.enemy.iceforest.IceStag;
import jp.amemaru.lostconnection.enemy.iceforest.IcicleBat;
import jp.amemaru.lostconnection.enemy.iceforest.Mimic;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.TowerService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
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
 * 7階の道中とボス（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-7 の7階。docs/phase8_1130_floor7.md）。
 *
 * <ul>
 *   <li>道中の定義：監視所のたき火・鏡の番人の碑と滝守りの覚え書き（古代記録がある）・鏡のかけらを抱えたつらら蝙蝠（追跡）・
 *       監視所の灯の守り（防衛。結び紐を供える）・鏡の近道の庭（封印の条件に数えない。解くと写し身が出る）・湖のプリズム・
 *       選ぶ宝箱・奥の宝箱・日替わり・湧く数の上限</li>
 *   <li>白角の幻：同じ姿の幻を呼び、本物と入れかわる。幻はにせもの（影がない・足音が澄んでいる・標の矢で光る）で、本物が倒れると消える</li>
 *   <li>湖のプリズムの光：光の線が当たるか（向き・長さ・はば）。光で鏡の鎧が割れると、写し身が残っていても多く受ける</li>
 *   <li>鏡のかけらを抱えたつらら蝙蝠：だれも狙わず、傷つくと巣へ飛んで逃げる</li>
 * </ul>
 * 実際の7階で、たき火・石板・隠し部屋・防衛のできごと・近道の庭の写し身を確かめるのは、7階を建てる通しのテスト
 * （{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Floor7RouteGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 11月30日より前の、7階の湧く数の上限の合計（湧く数の上限は今の値を超えない）。 */
    private static final int SPAWN_MAX_BEFORE = 53;
    /** 11月30日より前の、7階の宝箱の数（足した宝箱は、この番号から）。 */
    private static final int CHESTS_BEFORE = 17;

    private Floor7RouteGameTests() {
    }

    /** 7階の道中の定義がそろっていて、碑と覚え書きは古代記録として残り、できごとの敵・近道の庭・湖のプリズムの定義がある。 */
    @GameTest(template = EMPTY)
    public static void floor7RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(7);
        check(helper, def != null, "7階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.restSpots().size() == 1 && "監視所のたき火".equals(route.restSpots().get(0).name()),
                "7階の休み処（監視所のたき火）がありません");
        check(helper, route.tablets().size() == 2, "7階の2つ目からの石板が2つではありません：" + route.tablets().size());
        for (FloorDef.Tablet tablet : route.tablets()) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 7 && record.title().equals(tablet.title());
            }
            check(helper, found, "「" + tablet.title() + "」の古代記録がありません");
        }
        // 追跡：鏡のかけらを抱えたつらら蝙蝠
        check(helper, route.chases().size() == 1, "7階の追跡のできごとが1つではありません");
        FloorRoute.Chase chase = route.chases().get(0);
        EnemyDef bat = EnemyDefs.get(chase.variant());
        check(helper, bat != null && AmemaruMod.id("icicle_bat").equals(bat.entity()) && !bat.bestiary() && bat.attack() == 0.0
                && bat.skills().isEmpty(), "鏡のかけらを抱えたつらら蝙蝠の定義が違います");
        // 防衛：監視所の灯の守り（供え物は結び紐＝7階の材料に残すか、灯に使うか）
        check(helper, route.defenses().size() == 1, "7階の防衛のできごとが1つではありません");
        FloorRoute.Defense defense = route.defenses().get(0);
        check(helper, defense.seconds() >= 30 && defense.hp() > 0.0 && defense.waves().size() >= 3 && defense.spawns().size() >= 2
                && !defense.items().isEmpty() && AmemaruMod.id("knot_cord").equals(defense.offering()), "監視所の灯の守りの定義が足りません");
        for (FloorRoute.Wave wave : defense.waves()) {
            check(helper, net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(wave.enemy()), "防衛の敵がいません：" + wave.enemy());
        }
        // 鏡の近道の庭：封印の条件に数えない。解くと崖2の真ん中の門が開き、写し身が出る
        FloorFeatures.LightMaze shortcut = def.features().lightMaze("shortcut");
        check(helper, shortcut != null && shortcut.optional() && shortcut.door() != null && shortcut.summon() != null
                && shortcut.summon().count() >= 1 && !shortcut.summon().spots().isEmpty(), "鏡の近道の庭の定義が足りません");
        check(helper, !def.features().requiredMazes().contains(shortcut), "鏡の近道の庭が、封印の条件に数えられています");
        // 湖のプリズム（ボス戦）
        check(helper, def.features().bossMarks("prisms").size() == 4, "湖のプリズムが4つではありません");
        // 宝箱：選ぶ宝箱（滝守りの隠れ間）と奥の宝箱（西の林の奥）
        List<FloorDef.ChestDef> choice = new ArrayList<>();
        boolean deep = false;
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                choice.add(chest);
            }
            deep |= AmemaruMod.id("chests/floor7_deep").equals(chest.lootTable());
            ResourceLocation loot = chest.lootTable();
            check(helper, loot != null && helper.getLevel().getServer().getLootData().getLootTable(loot) != LootTable.EMPTY,
                    "宝箱#" + chest.index() + " の中身の決まりがありません：" + loot);
        }
        check(helper, choice.size() == 2 && choice.get(0).choice().equals(choice.get(1).choice())
                && !choice.get(0).lootTable().equals(choice.get(1).lootTable()) && choice.get(0).index() >= CHESTS_BEFORE,
                "選ぶ宝箱が2つ（中身の違う組。足した番号）ではありません");
        check(helper, deep, "西の林の奥の宝箱が、奥の宝箱の中身になっていません");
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
        check(helper, total <= SPAWN_MAX_BEFORE, "7階の湧く数の上限が、前より増えています：" + total);
        check(helper, daily >= 6, "7階の日替わりの湧く所が足りません：" + daily);
        // 白角の幻と、リフレクタのプリズム・結び直しの数
        EnemyDef lord = EnemyDefs.get(AmemaruMod.id("ice_stag_lord"));
        check(helper, lord != null && lord.skills().containsKey("phantoms"), "白角に、幻の群れがありません");
        EnemyDef phantom = EnemyDefs.get(IceStag.PHANTOM);
        check(helper, phantom != null && AmemaruMod.id("ice_stag").equals(phantom.entity()) && !phantom.bestiary() && phantom.exp() == 0
                && phantom.hp() <= 1.0 && phantom.name().equals(lord.name()), "白角の幻の定義が違います");
        EnemyDef reflecta = EnemyDefs.get(AmemaruMod.id("reflecta"));
        EnemyDef.Skill mirror = reflecta == null ? null : reflecta.skills().get("mirror");
        check(helper, mirror != null && mirror.param("prism_hold", 0.0) > 0.0 && mirror.param("prism_step", 0.0) > 0.0
                && mirror.param("reveal_seconds", 0.0) > 0.0, "リフレクタのプリズムと結び直しの数がありません");
        helper.succeed();
    }

    /**
     * 白角の幻：同じ姿の幻を呼ぶ。幻はにせもので、本物はにせものではない。本物が倒れると、幻は消える。
     *
     * <p>12月14日：幻はひと打ちで砕ける（HP 1）ので、同じ組で同時に動くほかの自動テストの範囲の技や、テストの場の外の地形
     * （クライアントの確かめのワールドは平らではない）に埋まって砕け、ときどき見つからなかった（「白角の幻が見つかりません：0」「：1」）。
     * 自分だけの組で動かし、幻が出るまわり（半径4ブロック。x・z とも -6〜8）を、雪の床と空気にならしてから呼ぶ。</p>
     */
    @GameTest(template = EMPTY, batch = "floor7_white_horn", timeoutTicks = 80)
    public static void whiteHornPhantoms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = -6; x <= 8; x++) {
            for (int z = -6; z <= 8; z++) {
                helper.setBlock(new BlockPos(x, -1, z), net.minecraft.world.level.block.Blocks.SNOW_BLOCK);
                for (int y = 0; y <= 5; y++) {
                    helper.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR);
                }
            }
        }
        IceStag lord = ModEntities.ICE_STAG.get().create(level);
        check(helper, lord != null, "氷角鹿を作れません");
        // ならした床の上に立たせる（落ちる間に幻を呼ばない）
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 0.0, 1.5));
        lord.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        lord.setVariant(AmemaruMod.id("ice_stag_lord"));
        // 幻はまわりに出るので、まわりの区画を読みこんだままにする
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at.add(-8.0, 0.0, -8.0), at.add(8.0, 0.0, 8.0));
        level.addFreshEntity(lord);
        List<IceStag> phantoms = new ArrayList<>();
        helper.runAfterDelay(2, () -> {
            check(helper, !lord.fakeCopy(), "本物の白角が、にせものになっています");
            lord.testCallPhantoms();
            check(helper, lord.phantomCount() == 2, "白角の幻が2頭ではありません：" + lord.phantomCount());
        });
        helper.runAfterDelay(4, () -> {
            phantoms.addAll(level.getEntitiesOfClass(IceStag.class, new AABB(at, at).inflate(12.0),
                    s -> s != lord && s.isAlive() && IceStag.PHANTOM.equals(s.variantId())));
            check(helper, phantoms.size() == 2, "白角の幻が見つかりません：" + phantoms.size());
            for (IceStag p : phantoms) {
                check(helper, p.fakeCopy() && p.isTransient(), "白角の幻が、にせものになっていません");
            }
            lord.die(level.damageSources().generic());
        });
        helper.runAfterDelay(8, () -> {
            ChunkHold.release(level, held);
            for (IceStag p : phantoms) {
                check(helper, p.isRemoved(), "本物が倒れても、白角の幻が残っています");
            }
            lord.discard();
            helper.succeed();
        });
    }

    /** 写し身は、にせもの（影がない・足音が澄んでいる・標の矢で光る）。ふつうの氷角鹿は、にせものではない。 */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void fakeCopiesAreMarked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Mimic mimic = ModEntities.MIMIC.get().create(level);
        IceStag stag = ModEntities.ICE_STAG.get().create(level);
        check(helper, mimic != null && stag != null, "写し身か氷角鹿を作れません");
        check(helper, mimic.fakeCopy() && !stag.fakeCopy(), "写し身がにせものでないか、氷角鹿がにせものです");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        mimic.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(mimic);
        helper.runAfterDelay(2, () -> {
            check(helper, !mimic.hasGlowingTag(), "標の矢を受けていない写し身が光っています");
            // 標の矢（アーチャーの標）を受けた写し身は光る
            jp.amemaru.lostconnection.combat.AfflictionService.mark(mimic, 10.0, 100, null);
        });
        helper.runAfterDelay(12, () -> {
            check(helper, mimic.hasGlowingTag(), "標の矢を受けた写し身が光りません");
            mimic.discard();
            stag.discard();
            helper.succeed();
        });
    }

    /** 湖のプリズムの光：向いている先の、はばの中だけに当たる（後ろ・横・長さの外には当たらない）。 */
    @GameTest(template = EMPTY)
    public static void prismBeamHits(GameTestHelper helper) {
        Vec3 from = new Vec3(0.0, 0.0, 0.0);
        // 向き 0 度は南（+z）
        check(helper, Reflecta.beamHits(from, 0.0F, 70.0, new Vec3(0.5, 0.0, 10.0), 1.0), "光の先の点に当たりません");
        check(helper, !Reflecta.beamHits(from, 0.0F, 70.0, new Vec3(3.0, 0.0, 10.0), 1.0), "光の横の点に当たりました");
        check(helper, !Reflecta.beamHits(from, 0.0F, 70.0, new Vec3(0.0, 0.0, -5.0), 1.0), "光の後ろの点に当たりました");
        check(helper, !Reflecta.beamHits(from, 0.0F, 70.0, new Vec3(0.0, 0.0, 80.0), 1.0), "光の長さの外の点に当たりました");
        check(helper, Reflecta.beamHits(from, 90.0F, 70.0, new Vec3(-20.0, 0.0, 0.4), 1.0), "向き 90 度（西）の光が、西の点に当たりません");
        helper.succeed();
    }

    /** プリズムの光で鏡の鎧が割れる：しばらく受けるダメージが増える。 */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void prismBreaksMirrorArmor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Reflecta boss = ModEntities.REFLECTA.get().create(level);
        check(helper, boss != null, "リフレクタを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        boss.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(boss);
        helper.runAfterDelay(2, () -> {
            check(helper, !boss.armorBroken(), "はじめから鏡の鎧が割れています");
            double before = boss.damageTakenMultiplier(null);
            boss.testBreakArmor();
            check(helper, boss.armorBroken() && boss.damageTakenMultiplier(null) > before, "プリズムの光で、鏡の鎧が割れません");
            boss.discard();
            helper.succeed();
        });
    }

    /** 鏡のかけらを抱えたつらら蝙蝠：だれも狙わない。巣があれば、傷つくと巣へ飛んで逃げる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void mirrorBatFleesToDen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(7);
        check(helper, def != null, "7階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "bat", new Vec3(1.5, 1.0, 1.5));
        IcicleBat bat = ModEntities.ICICLE_BAT.get().create(level);
        check(helper, bat != null, "つらら蝙蝠を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        bat.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        bat.setVariant(chase.variant());
        BlockPos den = BlockPos.containing(at.add(16.0, 0.0, 0.0));
        // 逃げる道の区画を読みこんだままにする（隣の区画へ入ると動かなくなる）
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        bat.setDen(den, chase.notice());
        level.addFreshEntity(bat);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            bat.setTarget(player);
            check(helper, bat.getTarget() == null, "鏡のかけらを抱えたつらら蝙蝠が、人を狙いました");
            check(helper, !bat.running(), "だれもいないのに、つらら蝙蝠が逃げだしました");
            start[0] = bat.position().distanceTo(Vec3.atCenterOf(den));
            bat.setEnemyHp(bat.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = bat.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, bat.isAlive() && now < start[0] - 1.5, "傷ついても、つらら蝙蝠が巣へ逃げません：" + start[0] + " → " + now);
            bat.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 道具

    private static FakePlayer fake(GameTestHelper helper, String name, Vec3 rel) {
        ServerLevel level = helper.getLevel();
        String full = "am30f7_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-floor7:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(rel);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setPos(at.x, at.y, at.z);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
