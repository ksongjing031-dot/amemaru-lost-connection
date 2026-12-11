package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.Tsunomofu;
import jp.amemaru.lostconnection.enemy.boss.Veldhorn;
import jp.amemaru.lostconnection.job.HealService;
import jp.amemaru.lostconnection.tower.BossRoom;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 1階のボス「草原の主ヴェルドホーン」の改善（11月30日のご指示：ゲーム体験改善の追加指示書。1階のボスを、ほかのボスの基準の
 * テストケースに。docs/boss_standard.md・docs/phase8_1130.md）。
 *
 * <ul>
 *   <li>段階の境は HP65%・30%</li>
 *   <li>角の構え（崩せる構え）：よろめきか、決まった量の削りで崩れて主がよろめく（受けるダメージ1.2倍）。崩さないと打つ</li>
 *   <li>根の絡み：そばで仲間がしゃがむか、清めでほどける。離れた仲間・立っている仲間ではほどけない</li>
 *   <li>背の苔石（後ろから1.15倍）と、毛皮の守り（若い長がそばにいる間0.7倍）</li>
 *   <li>立石の陰・群れ走りの帯・立石の数と向き（門の前をふさがない）・ひとり挑戦の猶予</li>
 * </ul>
 * 実際の広間に立石と裂け目を立てて戻す確かめは、1階を建てる通しのテスト（{@link FloorRealPlayGameTests}）で行う。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VeldhornGameTests {
    private static final String EMPTY = "empty3x3x3";

    private VeldhornGameTests() {
    }

    /** 段階の境は HP65%・30%（3つの場面）。定義から一斉の印と大技が外れ、ボスの形の技がある。 */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void veldhornPhasesAt65And30(GameTestHelper helper) {
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("veldhorn"));
        check(helper, def != null, "ヴェルドホーンの定義がありません");
        for (String name : List.of("horn_stance", "stampede", "stones")) {
            check(helper, def.skills().containsKey(name), "ヴェルドホーンに技 " + name + " がありません");
        }
        check(helper, !def.skills().containsKey("volley") && !def.skills().containsKey("nova"), "一斉の印・大技が定義に残っています");
        EnemyDef.Skill earth = def.skills().get("earth_roar");
        check(helper, Math.abs(earth.param("first_at", 0.0) - 0.65) < 1.0E-6 && Math.abs(earth.param("second_at", 0.0) - 0.3) < 1.0E-6,
                "大地の咆哮が HP65%・30% になっていません");
        Veldhorn boss = spawn(helper);
        helper.runAfterDelay(2, () -> boss.setEnemyHp(boss.getEnemyMaxHp() * 0.66));
        helper.runAfterDelay(4, () -> {
            check(helper, boss.phase() == 1, "HP66%で、第1段階ではありません：" + boss.phase());
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.64);
        });
        helper.runAfterDelay(6, () -> {
            check(helper, boss.phase() == 2, "HP64%で、第2段階になりません：" + boss.phase());
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.31);
        });
        helper.runAfterDelay(8, () -> {
            check(helper, boss.phase() == 2, "HP31%で、第2段階のままではありません：" + boss.phase());
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.29);
        });
        helper.runAfterDelay(10, () -> {
            check(helper, boss.phase() == 3, "HP29%で、第3段階になりません：" + boss.phase());
            boss.discard();
            helper.succeed();
        });
    }

    /** 角の構えは、よろめき（盾撃・掌打・受け流しの反撃など）を当てると崩れ、主がよろめく（受けるダメージ1.2倍）。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void veldhornHornStanceBreaksOnStagger(GameTestHelper helper) {
        Veldhorn boss = spawn(helper);
        helper.runAfterDelay(2, () -> {
            // 構える前からのよろめきは数えない
            boss.addEffect(new MobEffectInstance(ModEffects.STAGGER.get(), 200, 0));
            check(helper, boss.forceSkill("horn_stance") && boss.hornStancing() && boss.stanceActive(), "角の構えに入りません");
            check(helper, !jp.amemaru.lostconnection.combat.StatusService.staggered(boss), "構える前のよろめきが残っています");
        });
        helper.runAfterDelay(6, () -> {
            check(helper, boss.hornStancing() && boss.hornBreaks() == 0, "何もしないのに、構えが崩れました");
            boss.addEffect(new MobEffectInstance(ModEffects.STAGGER.get(), 20, 0));
        });
        helper.runAfterDelay(8, () -> {
            check(helper, !boss.hornStancing() && boss.staggered() && boss.hornBreaks() == 1, "よろめきを当てても、構えが崩れません");
            check(helper, Math.abs(boss.damageTakenMultiplier(null) - 1.2) < 1.0E-6,
                    "よろめいている間の受けるダメージが1.2倍ではありません：" + boss.damageTakenMultiplier(null));
            boss.discard();
            helper.succeed();
        });
    }

    /** 角の構えは、決まった量（ひとりなら最大HPの0.3%）を削っても崩れる。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void veldhornHornStanceBreaksOnDamage(GameTestHelper helper) {
        Veldhorn boss = spawn(helper);
        FakePlayer player = fake(helper, "horn_damage", Vec3.ZERO);
        helper.runAfterDelay(2, () -> {
            check(helper, boss.forceSkill("horn_stance"), "角の構えに入りません");
            double needed = boss.stanceNeeded();
            check(helper, Math.abs(needed - boss.getEnemyMaxHp() * 0.003) < 1.0, "ひとりで崩すのに要る量が最大HPの0.3%ではありません：" + needed);
            boss.onDamagedBy(player, needed * 0.5);
        });
        helper.runAfterDelay(4, () -> {
            check(helper, boss.hornStancing(), "要る量の半分で、構えが崩れました");
            boss.onDamagedBy(player, boss.stanceNeeded());
        });
        helper.runAfterDelay(6, () -> {
            check(helper, boss.staggered() && boss.hornBreaks() == 1, "要る量を削っても、構えが崩れません");
            boss.discard();
            helper.succeed();
        });
    }

    /** 角の構えを崩さないと、溜めのあとで前へ突き上げる（構えは終わり、よろめかない）。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void veldhornHornStanceReleasesWhenIgnored(GameTestHelper helper) {
        Veldhorn boss = spawn(helper);
        helper.runAfterDelay(2, () -> check(helper, boss.forceSkill("horn_stance"), "角の構えに入りません"));
        helper.runAfterDelay(55, () -> {
            check(helper, boss.hornReleases() == 1 && boss.hornBreaks() == 0, "崩さなかった構えが、突き上げになりません（打った数 "
                    + boss.hornReleases() + "・崩れた数 " + boss.hornBreaks() + "）");
            check(helper, !boss.hornStancing() && !boss.staggered(), "突き上げのあとも、構えかよろめきが続いています");
            boss.discard();
            helper.succeed();
        });
    }

    /** 根の絡み：そばで仲間がしゃがむか、清めでほどける。立っている仲間・離れた仲間ではほどけない。 */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void veldhornBindIsFreedByCrouchingAlly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Veldhorn boss = spawn(helper);
        FakePlayer a = fake(helper, "bind_a", Vec3.ZERO);
        FakePlayer b = fake(helper, "bind_b", new Vec3(1.5, 0.0, 0.0));
        helper.runAfterDelay(2, () -> {
            List<net.minecraft.server.level.ServerPlayer> both = List.of(a, b);
            boss.bind(a, 60);
            check(helper, AfflictionService.rooted(a) && boss.boundCount() == 1, "根の絡みで、動けなくなりません");
            boss.tickBinds(level, both);
            check(helper, AfflictionService.rooted(a), "立っている仲間がそばにいるだけで、根がほどけました");
            b.setShiftKeyDown(true);
            boss.tickBinds(level, both);
            check(helper, !AfflictionService.rooted(a) && boss.boundCount() == 0, "そばで仲間がしゃがんでも、根がほどけません");
            // 離れた仲間では、ほどけない
            boss.bind(a, 60);
            b.moveTo(a.getX() + 6.0, a.getY(), a.getZ(), 0.0F, 0.0F);
            boss.tickBinds(level, both);
            check(helper, AfflictionService.rooted(a), "6ブロック離れた仲間で、根がほどけました");
            // 清め（ヒーラーの清めの鈴音など）でもほどける
            HealService.cleanse(a, 0, null);
            boss.tickBinds(level, both);
            check(helper, !AfflictionService.rooted(a) && boss.boundCount() == 0, "清めでほどいた人が、根の絡みの数に残っています");
            b.setShiftKeyDown(false);
            boss.discard();
            helper.succeed();
        });
    }

    /** 背の苔石（後ろから1.15倍）と、毛皮の守り（若い長が主のそば12ブロックにいる間0.7倍。離れると解ける）。 */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void veldhornBackMossAndFurGuard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Veldhorn boss = spawn(helper);
        FakePlayer front = fake(helper, "moss_front", new Vec3(0.0, 0.0, 4.0));
        FakePlayer back = fake(helper, "moss_back", new Vec3(0.0, 0.0, -4.0));
        Tsunomofu wether = ModEntities.TSUNOMOFU.get().create(level);
        check(helper, wether != null, "ツノモフを作れません");
        helper.runAfterDelay(2, () -> {
            face(boss);
            check(helper, Math.abs(boss.damageTakenMultiplier(front) - 1.0) < 1.0E-6, "前からの攻撃が1倍ではありません：" + boss.damageTakenMultiplier(front));
            check(helper, Math.abs(boss.damageTakenMultiplier(back) - 1.15) < 1.0E-6, "後ろ（背の苔石）からの攻撃が1.15倍ではありません："
                    + boss.damageTakenMultiplier(back));
            wether.setVariant(Veldhorn.BELLWETHER);
            Vec3 at = boss.position().add(3.0, 0.0, 0.0);
            wether.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            level.addFreshEntity(wether);
            boss.addBellwetherForTest(wether);
            boss.refreshGuardForTest();
            check(helper, boss.guarded(), "若い長がそばにいるのに、毛皮の守りが効きません");
            face(boss);
            check(helper, Math.abs(boss.damageTakenMultiplier(front) - 0.7) < 1.0E-6, "毛皮の守りの間の受けるダメージが0.7倍ではありません："
                    + boss.damageTakenMultiplier(front));
            Vec3 far = boss.position().add(20.0, 0.0, 0.0);
            wether.moveTo(far.x, far.y, far.z, 0.0F, 0.0F);
            boss.refreshGuardForTest();
            check(helper, !boss.guarded(), "若い長を20ブロック引き離しても、毛皮の守りが解けません");
            wether.discard();
            boss.discard();
            helper.succeed();
        });
    }

    /** 立石の陰（大地の咆哮）・群れ走りの帯と陰・立石の数と向き・ひとり挑戦の猶予（形と数だけ）。 */
    @GameTest(template = EMPTY)
    public static void veldhornArenaGeometry(GameTestHelper helper) {
        Vec3 boss = new Vec3(0.0, 64.0, 0.0);
        Vec3 stone = new Vec3(10.0, 64.0, 0.0);
        check(helper, Veldhorn.shelters(stone, boss, new Vec3(14.0, 64.0, 0.5), 8.0), "立石の真うしろで、陰になりません");
        check(helper, !Veldhorn.shelters(stone, boss, new Vec3(14.0, 64.0, 4.0), 8.0), "立石から横に4ずれているのに、陰になりました");
        check(helper, !Veldhorn.shelters(stone, boss, new Vec3(6.0, 64.0, 0.0), 8.0), "立石の手前なのに、陰になりました");
        check(helper, !Veldhorn.shelters(stone, boss, new Vec3(22.0, 64.0, 0.0), 8.0), "立石から12離れているのに、陰になりました");
        // 群れ走り：東向きの帯（幅5・間4）。帯の上は当たり、間は当たらない。上流の立石の陰は無事
        List<Veldhorn.Lane> lanes = Veldhorn.lanes(boss, -90.0F, 24.5, 5.0, 4.0, 0.0);
        check(helper, lanes.size() >= 4, "群れ走りの帯が少なすぎます：" + lanes.size());
        Veldhorn.Lane lane = lanes.get(lanes.size() / 2);
        Vec3 mid = lane.start().add(lane.dir().scale(lane.length() / 2.0));
        check(helper, Veldhorn.inLane(lane, mid), "帯の真ん中が、帯の上になりません");
        Vec3 side = new Vec3(-lane.dir().z, 0.0, lane.dir().x);
        check(helper, !Veldhorn.inLane(lane, mid.add(side.scale(4.5))), "帯から4.5横は、帯の外のはずです");
        int safe = 0;
        for (Veldhorn.Lane other : lanes) {
            if (Veldhorn.inLane(other, mid.add(side.scale(4.5)))) {
                safe++;
            }
        }
        check(helper, safe == 0, "帯と帯の間に、安全な所がありません");
        Vec3 shelterStone = mid.subtract(lane.dir().scale(3.0));
        check(helper, Veldhorn.laneShelters(lane, shelterStone, mid), "帯の上流の立石の陰が、無事になりません");
        check(helper, !Veldhorn.laneShelters(lane, mid.add(lane.dir().scale(3.0)), mid), "下流の立石で、無事になりました");
        // 立石の数（人数で4〜6本）と、向き（南の門の前の道（90度）から25度より離す）
        EnemyDef.Skill stones = EnemyDefs.get(AmemaruMod.id("veldhorn")).skills().get("stones");
        check(helper, Veldhorn.stoneCount(stones, 1) == 4 && Veldhorn.stoneCount(stones, 2) == 4 && Veldhorn.stoneCount(stones, 3) == 5
                && Veldhorn.stoneCount(stones, 5) == 6 && Veldhorn.stoneCount(stones, 8) == 6, "立石の数が、人数で4〜6本になりません");
        for (int n = 4; n <= 6; n++) {
            double[] angles = Veldhorn.stoneAngles(n);
            check(helper, angles.length == n, n + "本の立石の向きの数が違います");
            for (double angle : angles) {
                double fromGate = Math.abs(((angle - 90.0) % 360.0 + 540.0) % 360.0 - 180.0);
                check(helper, fromGate >= 25.0, n + "本のとき、立石（" + angle + "度）が門の前の道に近すぎます");
            }
        }
        // ひとり挑戦の猶予：ひとりで、推奨レベルの上限+5から、怒るまで1.5倍
        check(helper, BossRoom.soloGraceEnrage(900, 1, 13, 8) == 1350, "上限+5のひとりで、怒るまでが1.5倍になりません");
        check(helper, BossRoom.soloGraceEnrage(900, 1, 12, 8) == 900, "上限+4のひとりで、怒るまでが延びました");
        check(helper, BossRoom.soloGraceEnrage(900, 2, 40, 8) == 900, "2人なのに、怒るまでが延びました");
        check(helper, BossRoom.soloGraceEnrage(0, 1, 40, 8) == 0, "怒らないボスに、怒るまでの時間がつきました");
        helper.succeed();
    }

    /**
     * 11月30日のご指示「ボスのサイズをもっと大きく。レイドボスはさらに大きく」：ボスは見た目も当たりも1.5倍、レイドのボスは2.5倍。
     * 1〜9階のボスの定義は、それより小さくしていない。古樹の光る節は、大きくした幹の受け口に合わせて動く。
     */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void bossesAreBig(GameTestHelper helper) {
        check(helper, jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.BOSS_SCALE >= 1.5
                && jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.RAID_SCALE > jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.BOSS_SCALE,
                "ボスとレイドのボスの大きさの決まりが違います");
        for (int floor = 1; floor <= 9; floor++) {
            jp.amemaru.lostconnection.tower.FloorDef def = jp.amemaru.lostconnection.tower.FloorDefs.byNumber(floor);
            check(helper, def != null && def.bossRoom() != null, floor + "階のボスの部屋がありません");
            EnemyDef boss = EnemyDefs.get(def.bossRoom().boss());
            check(helper, boss != null, floor + "階のボスの定義がありません");
            double scale = boss.behavior().getOrDefault("scale", jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.BOSS_SCALE);
            check(helper, scale >= jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.BOSS_SCALE,
                    floor + "階のボスが、決まりより小さい：" + scale);
        }
        Veldhorn boss = spawn(helper);
        jp.amemaru.lostconnection.enemy.boss.OldWard ward = ModEntities.OLD_WARD.get().create(helper.getLevel());
        check(helper, ward != null, "古樹を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)).add(12.0, 0.0, 0.0);
        ward.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(ward);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            float scale = (float) jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.BOSS_SCALE;
            check(helper, Math.abs(boss.modelScale() - scale) < 1.0E-3F, "ボスの大きさが1.5倍になりません：" + boss.modelScale());
            check(helper, Math.abs(boss.getBbWidth() - 2.6F * scale) < 0.01F && Math.abs(boss.getBbHeight() - 3.2F * scale) < 0.01F,
                    "ボスの当たりの大きさが、見た目に合いません：" + boss.getBbWidth() + "×" + boss.getBbHeight());
            // 11月30日（2階の改善）：高い節は、横に伸びた枝の受け口（幹から 2.75・高さ 3.98）に移った
            int branch = jp.amemaru.lostconnection.enemy.boss.OldWard.KNOT_BRANCH;
            check(helper, Math.abs((ward.knotPosition(branch).y - ward.getY()) - 3.98 * scale) < 0.01,
                    "古樹の高い節が、大きくした枝の受け口に合いません：" + (ward.knotPosition(branch).y - ward.getY()));
            boss.discard();
            ward.discard();
        }).thenSucceed();
    }

    /**
     * 12月6日のご要望「階層を進むごとにボス部屋も大きくなっているので、ボスの大きさも上げる」：部屋のボスは、部屋（戦いの場）の
     * 半径が1階より広がった割合の半分だけ大きくなる（{@code AmemaruBoss#roomScale}）。1〜4階（部屋は半径30まで）は今までどおり
     * 1.5倍、11〜14階（半径57）は約2.2倍。レイドのボスは、となりの階のボスより大きい。部屋のないボスは今までどおり。
     * 部屋に入れたボスは、見た目も当たりもその大きさになる。ボスは壁にかかっても息が詰まらない。
     *
     * <p>12月9日のご要望「後半のボスの大きさをもっと大きく」：11階からは、さらに1階ごとに6%ずつ大きい（{@code AmemaruBoss#lateFloorFactor}。
     * 11階 約2.3倍・14階 約2.7倍・18階 約3.1倍）。上限の4倍は変えない（15階のレイドのボスは4倍）。</p>
     */
    @GameTest(template = EMPTY)
    public static void bossesGrowWithRooms(GameTestHelper helper) {
        double base = jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.BOSS_SCALE;
        double raid = jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.RAID_SCALE;
        double[] scale = new double[19];
        boolean[] raids = new boolean[19];
        for (int floor = 1; floor <= 18; floor++) {
            jp.amemaru.lostconnection.tower.FloorDef def = jp.amemaru.lostconnection.tower.FloorDefs.byNumber(floor);
            check(helper, def != null && def.bossRoom() != null, floor + "階のボスの部屋がありません");
            EnemyDef boss = EnemyDefs.get(def.bossRoom().boss());
            check(helper, boss != null, floor + "階のボスの定義がありません");
            double b = boss.raid() ? raid : base;
            double r = def.bossRoom().arenaRadius();
            double late = jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.lateFloorFactor(floor);
            scale[floor] = Math.min(4.0, jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.roomScale(b, r) * late);
            raids[floor] = boss.raid();
            check(helper, Math.abs(late - (floor < 11 ? 1.0 : 1.0 + 0.06 * (floor - 10))) < 1.0E-9, floor + "階の後半の倍率が違います：" + late);
            double expected = Math.min(4.0, Math.min(4.0, b * Math.min(1.6, 1.0 + Math.max(0.0, r / 30.0 - 1.0) * 0.5)) * late);
            check(helper, Math.abs(scale[floor] - expected) < 1.0E-9, floor + "階のボスの大きさの決まりが違います：" + scale[floor]);
            check(helper, scale[floor] >= b - 1.0E-9, floor + "階のボスが、今までより小さくなりました：" + scale[floor]);
            if (r <= 30.0) {
                check(helper, Math.abs(scale[floor] - b) < 1.0E-9, floor + "階（部屋は1階より広くない）のボスの大きさが変わりました");
            }
        }
        check(helper, Math.abs(scale[1] - 1.5) < 1.0E-9 && scale[11] > 2.25 && scale[11] < 2.35 && scale[14] > 2.6 && scale[16] > 2.75
                        && scale[18] > 3.0 && scale[18] < 3.2 && Math.abs(scale[15] - 4.0) < 1.0E-9,
                "1階・11階・14階・16階・18階・15階のボスの大きさが違います：" + scale[1] + " / " + scale[11] + " / " + scale[14] + " / "
                        + scale[16] + " / " + scale[18] + " / " + scale[15]);
        for (int floor = 12; floor <= 18; floor++) {
            if (!raids[floor] && !raids[floor - 1] && scale[floor] + 1.0E-9 < scale[floor - 1]
                    && jp.amemaru.lostconnection.tower.FloorDefs.byNumber(floor).bossRoom().arenaRadius()
                    >= jp.amemaru.lostconnection.tower.FloorDefs.byNumber(floor - 1).bossRoom().arenaRadius()) {
                check(helper, false, floor + "階のボスが、前の階のボスより小さくなりました：" + scale[floor - 1] + " → " + scale[floor]);
            }
        }
        check(helper, raids[10] && raids[15] && scale[10] > scale[9] && scale[10] > scale[11] && scale[15] > scale[14] && scale[15] > scale[16],
                "レイドのボスが、となりの階のボスより大きくありません");
        // 部屋に入れたボス（13階の記録官）と、部屋のないボス
        jp.amemaru.lostconnection.tower.FloorDef f13 = jp.amemaru.lostconnection.tower.FloorDefs.byNumber(13);
        jp.amemaru.lostconnection.enemy.boss.Archivist inRoom = ModEntities.ARCHIVIST.get().create(helper.getLevel());
        jp.amemaru.lostconnection.enemy.boss.Archivist alone = ModEntities.ARCHIVIST.get().create(helper.getLevel());
        check(helper, inRoom != null && alone != null, "記録官を作れません");
        inRoom.setRoom(new jp.amemaru.lostconnection.tower.BossRoom(f13, f13.bossRoom()));
        inRoom.setHpMultiplier(1.0);
        alone.setHpMultiplier(1.0);
        float wide = (float) scale[13];
        check(helper, Math.abs(inRoom.modelScale() - wide) < 1.0E-3F && Math.abs(inRoom.getBbWidth() - 3.0F * wide) < 0.01F
                        && Math.abs(inRoom.getBbHeight() - 4.2F * wide) < 0.01F,
                "部屋に入れた記録官の大きさが違います：" + inRoom.modelScale() + "（" + inRoom.getBbWidth() + "×" + inRoom.getBbHeight() + "）");
        check(helper, Math.abs(alone.modelScale() - (float) base) < 1.0E-3F, "部屋のない記録官の大きさが変わりました：" + alone.modelScale());
        // 壁にかかっても息が詰まらない（ほかの傷は今までどおり）
        check(helper, inRoom.isInvulnerableTo(inRoom.damageSources().inWall()) && !inRoom.isInvulnerableTo(inRoom.damageSources().generic()),
                "ボスが壁にかかったときの傷の決まりが違います");
        inRoom.setRoom(null);
        inRoom.discard();
        alone.discard();
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static Veldhorn spawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Veldhorn boss = ModEntities.VELDHORN.get().create(level);
        check(helper, boss != null, "ヴェルドホーンを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        boss.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(boss);
        return boss;
    }

    /** 南（+z）を向かせる（背の苔石の向きを決めて確かめる）。 */
    private static void face(Veldhorn boss) {
        boss.setYRot(0.0F);
        boss.setYBodyRot(0.0F);
        boss.setYHeadRot(0.0F);
    }

    private static FakePlayer fake(GameTestHelper helper, String name, Vec3 offset) {
        ServerLevel level = helper.getLevel();
        String full = "am30_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130:" + name).getBytes(StandardCharsets.UTF_8));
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
