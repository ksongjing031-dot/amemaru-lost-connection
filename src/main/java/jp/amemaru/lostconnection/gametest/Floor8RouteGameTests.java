package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Mune;
import jp.amemaru.lostconnection.enemy.lake.VoiceEater;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.lake.LakeBlocks;
import jp.amemaru.lostconnection.tower.lake.ThinIceService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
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
 * 8階の道中とボス（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-7 の8階。docs/phase8_1130_floor8.md）。
 *
 * <ul>
 *   <li>道中の定義：碑の島のたき火・鳴り石の碑と舟守りの覚え書き（古代記録がある）・声石を抱えた声喰い（追跡）・
 *       釣り人たちの灯の守り（防衛。声石を供える）・選ぶ宝箱・奥の宝箱・日替わり・湧く数の上限・ムーネと千声喰いの新しい数</li>
 *   <li>薄氷：しゃがんで歩く人（忍び足）は、集まっていても数えない（固まって速く渡ると割れる・散って慎重に渡ると割れない）</li>
 *   <li>千声喰い：声の洞の鳴り石の違う2つを続けて鳴らすと、音にむせて動けず、多く受ける（同じ石を2回では、むせない）</li>
 *   <li>ムーネ：戦いの外では、鳴り石で呼び上げられない（呼び上げは戦いの間だけ）。クールダウンの残り</li>
 *   <li>声石を抱えた声喰い：だれも狙わず、傷つくと巣へ飛んで逃げる</li>
 * </ul>
 * 実際の8階で、たき火・石板・舟守りの床下の部屋・防衛のできごとを確かめるのは、8階を建てる通しのテスト（{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Floor8RouteGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 11月30日より前の、8階の湧く数の上限の合計（湧く数の上限は今の値を超えない）。 */
    private static final int SPAWN_MAX_BEFORE = 53;
    /** 11月30日より前の、8階の宝箱の数（足した宝箱は、この番号から）。 */
    private static final int CHESTS_BEFORE = 18;

    private Floor8RouteGameTests() {
    }

    /** 8階の道中の定義がそろっていて、碑と覚え書きは古代記録として残り、できごとの敵の定義と、ボスと中ボスの新しい数がある。 */
    @GameTest(template = EMPTY)
    public static void floor8RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(8);
        check(helper, def != null, "8階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.restSpots().size() == 1 && "碑の島のたき火".equals(route.restSpots().get(0).name()),
                "8階の休み処（碑の島のたき火）がありません");
        check(helper, route.tablets().size() == 2, "8階の2つ目からの石板が2つではありません：" + route.tablets().size());
        for (FloorDef.Tablet tablet : route.tablets()) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 8 && record.title().equals(tablet.title());
            }
            check(helper, found, "「" + tablet.title() + "」の古代記録がありません");
        }
        // 追跡：声石を抱えた声喰い
        check(helper, route.chases().size() == 1, "8階の追跡のできごとが1つではありません");
        FloorRoute.Chase chase = route.chases().get(0);
        EnemyDef thief = EnemyDefs.get(chase.variant());
        check(helper, thief != null && AmemaruMod.id("voice_eater").equals(thief.entity()) && !thief.bestiary() && thief.attack() == 0.0
                && thief.skills().isEmpty(), "声石を抱えた声喰いの定義が違います");
        // 防衛：釣り人たちの灯の守り（供え物は声石＝8階のアクセサリーの材料に残すか、灯に使うか）
        check(helper, route.defenses().size() == 1, "8階の防衛のできごとが1つではありません");
        FloorRoute.Defense defense = route.defenses().get(0);
        check(helper, defense.seconds() >= 30 && defense.hp() > 0.0 && defense.waves().size() >= 3 && defense.spawns().size() >= 2
                && !defense.items().isEmpty() && AmemaruMod.id("voice_stone").equals(defense.offering()), "釣り人たちの灯の守りの定義が足りません");
        for (FloorRoute.Wave wave : defense.waves()) {
            check(helper, net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(wave.enemy()), "防衛の敵がいません：" + wave.enemy());
            check(helper, !AmemaruMod.id("silent_fish").equals(wave.enemy()), "防衛の敵に、氷の下の無音の大魚がいます（叩けないので、灯が守れない）");
        }
        // 宝箱：選ぶ宝箱（舟守りの床下の部屋）と奥の宝箱（薄氷の原の小島）
        List<FloorDef.ChestDef> choice = new ArrayList<>();
        boolean deep = false;
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                choice.add(chest);
            }
            deep |= AmemaruMod.id("chests/floor8_deep").equals(chest.lootTable());
            ResourceLocation loot = chest.lootTable();
            check(helper, loot != null && helper.getLevel().getServer().getLootData().getLootTable(loot) != LootTable.EMPTY,
                    "宝箱#" + chest.index() + " の中身の決まりがありません：" + loot);
        }
        check(helper, choice.size() == 2 && choice.get(0).choice().equals(choice.get(1).choice())
                && !choice.get(0).lootTable().equals(choice.get(1).lootTable()) && choice.get(0).index() >= CHESTS_BEFORE,
                "選ぶ宝箱が2つ（中身の違う組。足した番号）ではありません");
        check(helper, deep, "薄氷の原の小島の宝箱が、奥の宝箱の中身になっていません");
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
        check(helper, total <= SPAWN_MAX_BEFORE, "8階の湧く数の上限が、前より増えています：" + total);
        check(helper, daily >= 6, "8階の日替わりの湧く所が足りません：" + daily);
        // ムーネ（帳が静寂をまた広げる・呼び上げ）と千声喰い（鳴り石でむせる）の数
        EnemyDef mune = EnemyDefs.get(AmemaruMod.id("mune"));
        EnemyDef.Skill veil = mune == null ? null : mune.skills().get("veil");
        check(helper, veil != null && veil.param("pulse", 0.0) > 0.0 && veil.param("call_surface", 0.0) > 0.0
                && veil.param("call_veil", 0.0) > 0.0 && veil.param("call_cooldown", 0.0) > 0.0, "ムーネの帳と呼び上げの数がありません");
        EnemyDef elder = EnemyDefs.get(AmemaruMod.id("voice_eater_elder"));
        EnemyDef.Skill inhale = elder == null ? null : elder.skills().get("inhale");
        check(helper, inhale != null && inhale.param("choke_window", 0.0) > 0.0 && inhale.param("choke_daze", 0.0) > 0.0
                && inhale.param("choke_taken", 0.0) > 1.0, "千声喰いの鳴り石でむせる数がありません");
        helper.succeed();
    }

    /** 薄氷：2人が近くに乗っても、ふたりともしゃがんで歩いていれば割れない（ひとりでも立って歩けば、ひびが入る）。 */
    @GameTest(template = EMPTY, batch = "lake_ice_sneak")
    public static void thinIceSneakingDoesNotCrack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                helper.setBlock(new BlockPos(x, 1, z), ModBlocks.THIN_ICE.get());
            }
        }
        BlockPos center = helper.absolutePos(new BlockPos(1, 1, 1));
        FakePlayer a = fake(helper, "sneak_a");
        FakePlayer b = fake(helper, "sneak_b");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        a.setPos(at.x, at.y, at.z);
        b.setPos(at.x + 1.0, at.y, at.z);
        try {
            a.setShiftKeyDown(true);
            b.setShiftKeyDown(true);
            long now = level.getGameTime();
            ThinIceService.tickCrowd(level, List.of(a, b), now);
            check(helper, crack(level, center) == 0, "ふたりともしゃがんで歩いているのに、薄氷にひびが入りました");
            b.setShiftKeyDown(false);
            ThinIceService.tickCrowd(level, List.of(a, b), now);
            check(helper, crack(level, center) == 0, "立って歩く人がひとりだけなのに、薄氷にひびが入りました");
            a.setShiftKeyDown(false);
            ThinIceService.tickCrowd(level, List.of(a, b), now);
            check(helper, crack(level, center) == 1, "ふたりとも立って歩いて固まっても、薄氷にひびが入りません：" + crack(level, center));
        } finally {
            a.setShiftKeyDown(false);
            b.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    /** 千声喰い：声の洞の鳴り石の違う2つを続けて鳴らすと、むせて動けず、多く受ける。同じ石を2回ではむせない。むせたあとはしばらく鳴らせない。 */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void voiceElderChokesOnStones(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "stones");
        VoiceEater elder = ModEntities.VOICE_EATER.get().create(level);
        check(helper, elder != null, "声喰いを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        elder.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        elder.setVariant(AmemaruMod.id("voice_eater_elder"));
        level.addFreshEntity(elder);
        helper.runAfterDelay(2, () -> {
            BlockPos stoneA = helper.absolutePos(new BlockPos(0, 1, 0));
            BlockPos stoneB = helper.absolutePos(new BlockPos(2, 1, 2));
            double before = elder.damageTakenMultiplier(null);
            check(helper, !elder.choked(), "はじめから、千声喰いがむせています");
            check(helper, !elder.onStone(player, stoneA) && !elder.onStone(player, stoneA) && !elder.choked(),
                    "同じ鳴り石を2回鳴らしただけで、千声喰いがむせました");
            check(helper, elder.onStone(player, stoneB) && elder.choked(), "違う2つの鳴り石を続けて鳴らしても、千声喰いがむせません");
            check(helper, elder.damageTakenMultiplier(null) > before, "むせている間、受けるダメージが増えません");
            check(helper, !elder.onStone(player, stoneA) && !elder.onStone(player, stoneB), "むせている間に、またむせました");
            elder.discard();
            helper.succeed();
        });
    }

    /** ムーネ：戦いの外では、鳴り石で呼び上げられない。クールダウンの残りが分かる。 */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void muneCallNeedsFight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "call");
        Mune boss = ModEntities.MUNE.get().create(level);
        check(helper, boss != null, "ムーネを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        boss.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(boss);
        helper.runAfterDelay(2, () -> {
            check(helper, !boss.callUp(level, player) && boss.submerged() && boss.callWait() == 0, "戦いの外で、ムーネを呼び上げられました");
            boss.startCooldown("veil", 200);
            check(helper, boss.cooldownLeft("veil") > 190 && boss.cooldownLeft("veil") <= 200, "クールダウンの残りが違います：" + boss.cooldownLeft("veil"));
            check(helper, boss.cooldownLeft("nothing") == 0, "使っていない技にクールダウンの残りがあります");
            check(helper, !Mune.onCleansed(player, player), "静寂の帳がないのに、静寂払いの守りがつきました");
            boss.discard();
            helper.succeed();
        });
    }

    /** 声石を抱えた声喰い：だれも狙わない。巣があれば、傷つくと巣へ飛んで逃げる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void voiceThiefFleesToDen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(8);
        check(helper, def != null, "8階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "thief");
        VoiceEater thief = ModEntities.VOICE_EATER.get().create(level);
        check(helper, thief != null, "声喰いを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        thief.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        thief.setVariant(chase.variant());
        BlockPos den = BlockPos.containing(at.add(16.0, 0.0, 0.0));
        // 逃げる道の区画を読みこんだままにする（隣の区画へ入ると動かなくなる）
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        thief.setDen(den, chase.notice());
        level.addFreshEntity(thief);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            thief.setTarget(player);
            check(helper, thief.getTarget() == null, "声石を抱えた声喰いが、人を狙いました");
            check(helper, !thief.running(), "だれもいないのに、声喰いが逃げだしました");
            start[0] = thief.position().distanceTo(Vec3.atCenterOf(den));
            thief.setEnemyHp(thief.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = thief.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, thief.isAlive() && now < start[0] - 1.5, "傷ついても、声喰いが巣へ逃げません：" + start[0] + " → " + now);
            thief.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 道具

    private static int crack(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).hasProperty(LakeBlocks.CRACK) ? level.getBlockState(pos).getValue(LakeBlocks.CRACK) : -1;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am30f8_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-floor8:" + name).getBytes(StandardCharsets.UTF_8));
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
