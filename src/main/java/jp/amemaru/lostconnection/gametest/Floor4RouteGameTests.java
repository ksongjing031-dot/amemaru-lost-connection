package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.TargetVitals;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Cantare;
import jp.amemaru.lostconnection.enemy.temple.BellSound;
import jp.amemaru.lostconnection.enemy.temple.CrystalBeetle;
import jp.amemaru.lostconnection.enemy.temple.PrayerEcho;
import jp.amemaru.lostconnection.enemy.temple.SilentStatue;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.RouteService;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.temple.SongAnswer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 4階の道中とボス（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-7 の4階。docs/phase8_1130_floor4.md）。
 *
 * <ul>
 *   <li>道中の定義：巡礼者のたき火・歌い手の石板と番獣の世話係の覚え書き（古代記録がある）・欠けた壁画のかけら（3つは床に、1つは
 *       追跡のできごとの甲虫が抱える。そろうと古代記録）・結晶の祭壇の守り（防衛）・かけらを抱えた結晶甲虫（追跡）・選ぶ宝箱・奥の宝箱・
 *       日替わり・湧く数の上限</li>
 *   <li>祈りの導き手の守りの歌：歌の間、まわりの神殿の仲間の受けるダメージが半分。鈴の音で歌が止まり、守りも消える</li>
 *   <li>かけらを抱えた結晶甲虫：だれも狙わず、傷つくと巣へ逃げる</li>
 *   <li>カンターレ：歌は、はじめの音にかえって終わる。鈴の音は、次にそろえる一節を打ち消す。残響の色は、ふたりで取りかえられる</li>
 * </ul>
 * 実際の4階で、たき火・石板・かけらと額・隠し部屋・防衛のできごと（祭壇・敵の組・持ちこたえるとごほうび）を確かめるのは、4階を建てる
 * 通しのテスト（{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Floor4RouteGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 11月30日より前の、4階の湧く数の上限の合計（湧く数の上限は今の値を超えない）。 */
    private static final int SPAWN_MAX_BEFORE = 93;
    /** 11月30日より前の、4階の宝箱の数（足した宝箱は、この番号から）。 */
    private static final int CHESTS_BEFORE = 25;

    private Floor4RouteGameTests() {
    }

    /** 4階の道中の定義がそろっていて、石板・覚え書き・欠けた壁画は古代記録として残り、できごとの敵の定義がある。 */
    @GameTest(template = EMPTY)
    public static void floor4RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(4);
        check(helper, def != null, "4階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.restSpots().size() == 1 && "巡礼者のたき火".equals(route.restSpots().get(0).name()),
                "4階の休み処（巡礼者のたき火）がありません");
        check(helper, route.tablets().size() == 2, "4階の2つ目からの石板が2つではありません：" + route.tablets().size());
        List<String> titles = new ArrayList<>();
        for (FloorDef.Tablet tablet : route.tablets()) {
            titles.add(tablet.title());
        }
        // かけら：4つ。3つは床に、1つは追跡のできごとが抱える。全文の題も古代記録
        FloorRoute.Fragments fragments = route.fragments();
        check(helper, fragments != null && fragments.pieces().size() == 4, "欠けた壁画のかけらが4つではありません");
        titles.add(fragments.title());
        for (String title : titles) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 4 && record.title().equals(title);
            }
            check(helper, found, "「" + title + "」の古代記録がありません");
        }
        long placed = fragments.pieces().stream().filter(p -> p.pos() != null).count();
        check(helper, placed == 3, "床にあるかけらが3つではありません：" + placed);
        // 追跡：かけらを抱えた結晶甲虫
        check(helper, route.chases().size() == 1, "4階の追跡のできごとが1つではありません");
        FloorRoute.Chase chase = route.chases().get(0);
        EnemyDef beetle = EnemyDefs.get(chase.variant());
        check(helper, beetle != null && AmemaruMod.id("crystal_beetle").equals(beetle.entity()) && !beetle.bestiary() && beetle.attack() == 0.0,
                "かけらを抱えた結晶甲虫の定義が違います");
        check(helper, chase.fragment() >= 0 && fragments.pieces().get(chase.fragment()).pos() == null,
                "結晶甲虫が、床にないかけらを抱えていません");
        // 防衛：結晶の祭壇の守り（供え物は祈り石）
        check(helper, route.defenses().size() == 1, "4階の防衛のできごとが1つではありません");
        FloorRoute.Defense defense = route.defenses().get(0);
        check(helper, defense.seconds() >= 30 && defense.hp() > 0.0 && defense.wear() > 0.0 && defense.waves().size() >= 3
                && defense.spawns().size() >= 2 && !defense.items().isEmpty() && AmemaruMod.id("prayer_stone").equals(defense.offering()),
                "結晶の祭壇の守りの定義が足りません");
        for (FloorRoute.Wave wave : defense.waves()) {
            check(helper, net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(wave.enemy()), "防衛の敵がいません：" + wave.enemy());
        }
        // 宝箱：選ぶ宝箱（番獣の世話係の部屋）と奥の宝箱（鐘楼のてっぺん）
        List<FloorDef.ChestDef> choice = new ArrayList<>();
        boolean deep = false;
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                choice.add(chest);
            }
            deep |= AmemaruMod.id("chests/floor4_deep").equals(chest.lootTable());
            ResourceLocation loot = chest.lootTable();
            check(helper, loot != null && helper.getLevel().getServer().getLootData().getLootTable(loot) != LootTable.EMPTY,
                    "宝箱#" + chest.index() + " の中身の決まりがありません：" + loot);
        }
        check(helper, choice.size() == 2 && choice.get(0).choice().equals(choice.get(1).choice())
                && !choice.get(0).lootTable().equals(choice.get(1).lootTable()) && choice.get(0).index() >= CHESTS_BEFORE,
                "選ぶ宝箱が2つ（中身の違う組。足した番号）ではありません");
        check(helper, deep, "鐘楼のてっぺんの宝箱が、奥の宝箱の中身になっていません");
        check(helper, TowerService.openableChests(def) == def.extras().chests().size() - 1, "ひとりが開けられる宝箱の数が違います");
        // 湧く所：上限の合計は今までどおり。日替わり。奥の院に、守りの歌が守る石像
        int total = 0;
        int daily = 0;
        boolean sanctum = false;
        for (FloorDef.SpawnZone zone : def.spawns()) {
            total += zone.max();
            daily += zone.daily().isEmpty() ? 0 : 1;
            sanctum |= "sanctum_statues".equals(zone.id());
            for (FloorDef.SpawnZone day : zone.daily()) {
                check(helper, day.max() <= zone.max(), "日替わりの日に、湧く数の上限が増えます：" + zone.id());
            }
        }
        check(helper, total <= SPAWN_MAX_BEFORE, "4階の湧く数の上限が、前より増えています：" + total);
        check(helper, daily >= 6, "4階の日替わりの湧く所が足りません：" + daily);
        check(helper, sanctum, "奥の院に、祈りの導き手が守る石像がいません");
        EnemyDef leader = EnemyDefs.get(AmemaruMod.id("prayer_echo_leader"));
        check(helper, leader != null && leader.behavior("guard_song", 0.0) > 0.0 && leader.behavior("guard_song", 0.0) < 1.0,
                "祈りの導き手に、守りの歌がありません");
        helper.succeed();
    }

    /** 歌は、はじめの音にかえって終わる。となり同士は同じ色にならない（4音・5音）。鈴の音は、次にそろえる一節をそろえる。 */
    @GameTest(template = EMPTY)
    public static void cantareSongRulesAndBell(GameTestHelper helper) {
        RandomSource random = RandomSource.create(20261130L);
        for (int n = 0; n < 400; n++) {
            int length = n % 2 == 0 ? 4 : 5;
            int[] notes = Cantare.songNotes(length, random);
            check(helper, notes.length == length && notes[length - 1] == notes[0], "歌が、はじめの音にかえって終わりません");
            for (int i = 0; i < length; i++) {
                check(helper, notes[i] >= 0 && notes[i] < 4, "歌の音が4つの色の外です");
                check(helper, i == 0 || notes[i] != notes[i - 1], "歌のとなり同士が、同じ色です");
            }
            // 鈴の音：何音かそろえたあとで鳴らすと、そろった音がひとつ増える
            int steps = n % length;
            List<Integer> history = new ArrayList<>();
            int answered = 0;
            for (int i = 0; i < steps; i++) {
                answered = SongAnswer.push(notes, history, notes[i]);
            }
            int after = SongAnswer.push(notes, history, Cantare.bellNote(notes, answered));
            check(helper, after == answered + 1, "鈴の音が、次の一節をそろえません：" + answered + " → " + after);
        }
        // 鈴の技（ヒーラーの、名前に bell・chime を含む技）
        SkillDef chime = jp.amemaru.lostconnection.job.def.SkillRegistry.get().skill(AmemaruMod.id("healer/purifying_chime"));
        SkillDef heal = jp.amemaru.lostconnection.job.def.SkillRegistry.get().skill(AmemaruMod.id("healer/bell_heal"));
        SkillDef rain = jp.amemaru.lostconnection.job.def.SkillRegistry.get().skill(AmemaruMod.id("healer/healing_rain"));
        check(helper, chime != null && heal != null && rain != null, "ヒーラーの技の定義が見つかりません");
        check(helper, BellSound.isBell(chime) && BellSound.isBell(heal) && !BellSound.isBell(rain), "鈴の技の見分けが違います");
        helper.succeed();
    }

    /** 残響の色を取りかえる：ふたりとも色があり、色がちがい、まだ取りかえていなければ入れかわる（ひとりにつき1回）。 */
    @GameTest(template = EMPTY)
    public static void echoColorSwap(GameTestHelper helper) {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        Map<UUID, Integer> colors = new HashMap<>(Map.of(a, 0, b, 2, c, 2));
        Set<UUID> swapped = new HashSet<>();
        check(helper, !Cantare.swapColors(colors, swapped, b, c), "同じ色どうしで取りかえられました");
        check(helper, Cantare.swapColors(colors, swapped, a, b) && colors.get(a) == 2 && colors.get(b) == 0, "色を取りかえられません");
        check(helper, !Cantare.swapColors(colors, swapped, a, c), "ひとりが2回取りかえられました");
        check(helper, !Cantare.swapColors(colors, swapped, c, UUID.randomUUID()), "色のない人と取りかえられました");
        helper.succeed();
    }

    /** 祈りの導き手の守りの歌：歌の間、まわりの神殿の仲間の受けるダメージが半分。鈴の音で歌が止まり、守りも消える。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void leaderGuardSongAndBell(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PrayerEcho leader = ModEntities.PRAYER_ECHO.get().create(level);
        SilentStatue statue = ModEntities.SILENT_STATUE.get().create(level);
        check(helper, leader != null && statue != null, "祈り手の残響・沈黙の石像を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        leader.moveTo(at.x, at.y + 1.0, at.z, 0.0F, 0.0F);
        leader.setVariant(AmemaruMod.id("prayer_echo_leader"));
        statue.moveTo(at.x + 3.0, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(leader);
        level.addFreshEntity(statue);
        FakePlayer player = fake(helper, "bell");
        helper.runAfterDelay(2, () -> {
            double guard = leader.guardSong();
            check(helper, guard > 0.0 && guard < 1.0, "祈りの導き手に守りの歌がありません");
            double before = TargetVitals.takenMultiplier(statue, null, false);
            check(helper, !leader.onBell(level, player), "歌っていないのに、鈴の音で何か止まりました");
            leader.testStartSong(40);
            check(helper, leader.singing() && Math.abs(statue.songGuard() - guard) < 1.0E-9, "守りの歌が、そばの石像を守りません");
            check(helper, Math.abs(TargetVitals.takenMultiplier(statue, null, false) - before * guard) < 1.0E-9,
                    "守られている石像の受けるダメージが変わりません");
            check(helper, Math.abs(leader.songGuard() - 1.0) < 1.0E-9, "祈りの導き手が、自分も守っています");
            check(helper, BellSound.ring(level, player) >= 1 && !leader.singing(), "鈴の音で、歌が止まりません");
            check(helper, Math.abs(statue.songGuard() - 1.0) < 1.0E-9, "歌が止まっても、石像の守りが消えません");
            leader.discard();
            statue.discard();
            helper.succeed();
        });
    }

    /** かけらを抱えた結晶甲虫：だれも狙わない。巣があれば、傷つくと巣へ逃げる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void shardBeetleFleesToDen(GameTestHelper helper) {
        // 11月30日：クライアントの確かめ（CIの写真を撮る世界）では行わない。本物の人がいる世界では、甲虫の逃げる道の行き先が
        // テストの置き場所の外の地形になり、巣へ向かわないことがある（#56・#57 のクライアントのジョブ）。巣へ逃げる確かめは、
        // サーバーの自動テスト（build）で必ず行う
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] shard beetle flee: client run skipped (checked in the server tests)");
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(4);
        check(helper, def != null, "4階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "beetle");
        CrystalBeetle beetle = ModEntities.CRYSTAL_BEETLE.get().create(level);
        check(helper, beetle != null, "結晶甲虫を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        beetle.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        beetle.setVariant(chase.variant());
        // 11月30日：巣はテストの場所のすぐ東の空き地に（16ブロック先は、となりのテストの建物の中になることがあり、地面を歩く敵は
        // 巣への道を作れなかった。巣のブロックがふさがっていると、道の行き先が建物の上になる）
        // 4ブロック先：テストの置き場所は、まわり（東は3ブロック）だけ平らにならされる。6ブロック先は、その外の自然の地形
        // （丘の中）になることがあり、道の行き先が丘の上になって落ちた（6階の枝のCI）
        BlockPos den = BlockPos.containing(at.add(4.0, 0.0, 0.0));
        // 11月30日：逃げる道の区画を読みこんだままにする（隣の区画へ入ると動かなくなり、テストの置き場所しだいで落ちていた）
        java.util.List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        beetle.setDen(den, chase.notice());
        level.addFreshEntity(beetle);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            beetle.setTarget(player);
            check(helper, beetle.getTarget() == null, "かけらを抱えた結晶甲虫が、人を狙いました");
            check(helper, !beetle.running(), "だれもいないのに、結晶甲虫が逃げだしました");
            start[0] = beetle.position().distanceTo(Vec3.atCenterOf(den));
            beetle.setEnemyHp(beetle.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(12, () -> {
            // 11月30日：逃げだして、巣へ向かう道を歩いている。体の大きな甲虫は、テストの置き場所しだいでまわりにふさがれて進めない
            // ことがあり（6階の分のテストを足したら、同じ所で止まるようになった）、動いた距離ではなく、逃げる向きで見る。
            // 実際の4階で巣へ逃げる道は、通しのテスト（FloorRealPlayGameTests）と地図の確かめで見る
            check(helper, beetle.running(), "傷ついても、結晶甲虫が逃げだしません");
            BlockPos target = beetle.getNavigation().getTargetPos();
            check(helper, target != null && target.distSqr(den) <= 2.0 * 2.0, "傷ついても、結晶甲虫が巣へ向かいません：" + target);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = beetle.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, beetle.isAlive() && now <= start[0] + 0.5, "傷ついた結晶甲虫が、巣から離れました：" + start[0] + " → " + now);
            beetle.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 道具

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am30f4_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-floor4:" + name).getBytes(StandardCharsets.UTF_8));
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
