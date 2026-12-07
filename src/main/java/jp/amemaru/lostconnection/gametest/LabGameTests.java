package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Chorus;
import jp.amemaru.lostconnection.enemy.boss.ChorusPart;
import jp.amemaru.lostconnection.enemy.lab.AlarmDrone;
import jp.amemaru.lostconnection.enemy.lab.Isolator;
import jp.amemaru.lostconnection.enemy.lab.LacunaMass;
import jp.amemaru.lostconnection.enemy.lab.Unison;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.lab.BulkheadService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 14階「封印された実験区画」（12月1日。Phase 8 その13）：階の定義（4つの封印・第一隔壁・ロストの発生地点・封印）、封印盤を構える・
 * 4つそろうと隔壁が開く・構えが切れると警報（しばらく構えられない）・日が変わると戻る、ロスト状態「乱れ」、敵（同期体ユニゾンの隊とダメージの
 * 共有・同じ技、二重唱の歌と回復、隔離兵器の壁と孤立、警報ドローン、欠落の塊と母塊）、ボス（同期の糸・分裂とHPの共有・歌・全員同期の儀・
 * 段階）、物語と素材。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LabGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final List<String> CONSOLES = List.of("power", "ward", "training", "observe");

    private LabGameTests() {
    }

    /**
     * 14階の定義：第3章・4つの封印（電源室・病棟・訓練室・観測室の封印盤。ひとりのときは構えが長い・警報のあとは構えられない・
     * 警報で隔離兵器が駆けつける・ロストの発生地点・錠は4つ）・封印は隔壁と名のある魔物・ボスの場所の印（まん中と実験場の4つの封印盤）・
     * 名のある魔物2体・道中のできごと・「最終日の記録」の端末。
     */
    @GameTest(template = EMPTY)
    public static void floor14Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(14);
        check(helper, def != null && def.chapter() == 3 && "封印された実験区画".equals(def.name()), "14階の定義がないか、第3章の封印された実験区画ではありません");
        FloorFeatures fx = def.features();
        check(helper, fx.requires(FloorFeatures.SEAL_BULKHEAD) && fx.requires(FloorFeatures.SEAL_GUARDIANS),
                "14階の封印の条件が、4つの封印と名のある魔物ではありません");
        FloorFeatures.Bulkhead bulkhead = fx.bulkhead();
        check(helper, bulkhead != null && bulkhead.consoles().size() == 4, "4つの封印（封印盤4つ）がありません");
        for (int i = 0; i < CONSOLES.size(); i++) {
            FloorFeatures.BulkheadConsole console = bulkhead.consoles().get(i);
            check(helper, CONSOLES.get(i).equals(console.id()) && !console.name().isEmpty(), "封印盤の並びが違います：" + console.id());
        }
        check(helper, bulkhead.holdSeconds(1) > bulkhead.holdSeconds(2) && bulkhead.holdSeconds(2) > bulkhead.holdSeconds(4)
                        && bulkhead.holdSeconds(4) >= 10,
                "構えの秒が、人が少ないほど長くなっていません：" + bulkhead.holdSeconds(1) + "/" + bulkhead.holdSeconds(4));
        check(helper, bulkhead.lockSeconds() > 0 && AmemaruMod.id("isolator").equals(bulkhead.alarmEnemy())
                        && AmemaruMod.id("isolator_cast").equals(bulkhead.alarmVariant()) && bulkhead.alarmCount() >= 1,
                "警報のあと構えられない秒か、駆けつける隔離兵器の定義がありません");
        check(helper, bulkhead.locks().size() == 4 && !bulkhead.vents().isEmpty() && bulkhead.ventSeconds() > 0 && bulkhead.ventTicks() > 0,
                "錠が4つないか、ロストの発生地点がありません");
        check(helper, def.bossRoom() != null && AmemaruMod.id("chorus").equals(def.bossRoom().boss()), "14階のボスが、同期体の集合ではありません");
        check(helper, fx.bossMarks("center").size() == 1 && fx.bossMarks("consoles").size() == 4,
                "同期実験場のまん中と、4つの封印盤がそろっていません");
        check(helper, jp.amemaru.lostconnection.tower.TowerService.namedGuardians(def).size() == 2, "14階の名のある魔物が2体ではありません");
        check(helper, fx.route().tablets().size() == 7 && fx.route().chases().size() == 1 && fx.route().defenses().size() == 1
                        && fx.route().alarms().size() == 2 && fx.route().restSpots().size() == 2 && fx.route().scatter() != null,
                "14階の石板7つ・追跡・防衛・警報の区画2つ・休み処2つ・群れが散るがそろっていません");
        check(helper, fx.waypoints().size() == 2, "14階の中継の灯が2つではありません");
        boolean relic = false;
        for (FloorFeatures.Relic r : fx.relics()) {
            relic |= "last_day".equals(r.id()) && AmemaruMod.id("f14_last_day").equals(r.record());
        }
        check(helper, relic, "制御室の「最終日の記録」の端末がありません");
        helper.succeed();
    }

    /**
     * 4つの封印：封印盤を構えると、構えになる（だれが構えても、みんなの分）。3つまでは開かない。4つが同時に構えになると、第一隔壁が
     * 開く（封印の条件）。開いたあとは構えられない。進行日が変わると戻る。構えのまま時間が切れると警報が鳴り、構えはすべて戻り、
     * しばらく構えられない。HUD に出すようす（封印盤ごとの名前と残り・ひとりのときの構えの秒）。
     */
    @GameTest(template = EMPTY, batch = "lab_seals", timeoutTicks = 100)
    public static void bulkheadSeals(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(14);
        check(helper, def != null && def.features().bulkhead() != null, "14階の4つの封印がありません");
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        FakePlayer a = fake(helper, "seal_a");
        FakePlayer b = fake(helper, "seal_b");
        BulkheadService.onDayChanged(server);
        try {
            check(helper, !BulkheadService.allOpen(server, def) && BulkheadService.count(server, def)[0] == 0
                    && BulkheadService.count(server, def)[1] == 4, "何もしていないのに、封印盤が構えになっているか、隔壁が開いています");
            CompoundTag hud = BulkheadService.state(server, def);
            check(helper, hud.getList("consoles", Tag.TAG_COMPOUND).size() == 4 && !hud.getBoolean("open")
                    && hud.getInt("hold") == bulkhead.holdSeconds(1), "HUD に出す封印盤のようすが違います：" + hud);
            check(helper, BulkheadService.arm(a, 14, "power") && BulkheadService.armed(server, 14, "power"), "封印盤を構えられません");
            check(helper, !BulkheadService.arm(a, 14, "nothing"), "ない封印盤を構えられました");
            check(helper, BulkheadService.arm(b, 14, "ward") && BulkheadService.arm(a, 14, "training"), "ほかの封印盤を構えられません");
            check(helper, BulkheadService.count(server, def)[0] == 3 && !BulkheadService.allOpen(server, def)
                    && BulkheadService.releasedBits(server, def) == 0, "3つ構えただけで、第一隔壁が開きました");
            check(helper, BulkheadService.arm(b, 14, "observe") && BulkheadService.allOpen(server, def)
                    && BulkheadService.releasedBits(server, def) == 15, "4つ構えても、第一隔壁が開きません");
            check(helper, !BulkheadService.arm(a, 14, "power") && BulkheadService.count(server, def)[0] == 4, "封印が解けたあとも、構えられます");
            BulkheadService.onDayChanged(server);
            check(helper, !BulkheadService.allOpen(server, def) && !BulkheadService.armed(server, 14, "power"), "進行日が変わっても、封印が戻りません");
            // 管理者：構えたことにする・解いたことにする
            check(helper, BulkheadService.armAdmin(server, def, "ward") && BulkheadService.armed(server, 14, "ward"), "管理者の構えが動きません");
            BulkheadService.clearArmed(server, def);
            check(helper, !BulkheadService.armed(server, 14, "ward"), "管理者の構えの取り消しが動きません");
            BulkheadService.solve(server, def);
            check(helper, BulkheadService.allOpen(server, def), "管理者の確かめ（封印を解く）が動きません");
            BulkheadService.onDayChanged(server);
            // 構えのまま時間が切れる：警報
            check(helper, BulkheadService.arm(a, 14, "power"), "封印盤を構えられません");
            BulkheadService.testExpireIn(14, "power", helper.getLevel().getGameTime(), 1);
        } catch (RuntimeException e) {
            BulkheadService.onDayChanged(server);
            throw e;
        }
        helper.runAfterDelay(4, () -> {
            try {
                check(helper, !BulkheadService.armed(server, 14, "power"), "構えの時間が切れても、構えが戻りません");
                check(helper, BulkheadService.lockedTicks(server, 14) > 0, "構えの時間が切れても、警報が鳴りません");
                check(helper, !BulkheadService.arm(a, 14, "ward") && !BulkheadService.armed(server, 14, "ward"), "警報の間なのに、構えられました");
                BulkheadService.clearArmed(server, def);
                check(helper, BulkheadService.lockedTicks(server, 14) == 0 && BulkheadService.arm(a, 14, "ward"), "警報の間が明けても、構えられません");
            } finally {
                clearAlarmGuards(server, def);
                BulkheadService.onDayChanged(server);
            }
            helper.succeed();
        });
    }

    /** 警報で塔の14階に駆けつけた隔離兵器を片づける（区画が読み込まれていたときだけ出る）。 */
    private static void clearAlarmGuards(MinecraftServer server, FloorDef def) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null) {
            return;
        }
        for (String id : CONSOLES) {
            BlockPos at = BulkheadService.consolePos(def, id);
            if (at != null && tower.isLoaded(at)) {
                for (Isolator guard : tower.getEntitiesOfClass(Isolator.class, new AABB(at).inflate(8.0))) {
                    guard.discard();
                }
            }
        }
    }

    /** ロストの発生地点の中か（箱は階の中の所）。ロスト状態「乱れ」：ロスト状態のひとつで、結び直しやほどく技で解ける。 */
    @GameTest(template = EMPTY)
    public static void ventsAndDisorder(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(14);
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        AABB box = bulkhead.vents().get(0);
        check(helper, BulkheadService.inVent(def, bulkhead, box.getCenter().add(def.originVec())), "ロストの発生地点のまん中が、中になりません");
        check(helper, !BulkheadService.inVent(def, bulkhead, def.originVec()), "階の角が、ロストの発生地点の中になっています");
        check(helper, LostService.states().contains(ModEffects.LOST_DISORDER.get()) && LostService.isLost(ModEffects.LOST_DISORDER.get()),
                "「乱れ」がロスト状態に入っていません");
        check(helper, ForgeRegistries.MOB_EFFECTS.containsKey(AmemaruMod.id("lost_disorder")), "「乱れ」の効果が登録されていません");
        FakePlayer player = fake(helper, "disorder");
        LostService.clear(player);
        LostService.inflict(player, ModEffects.LOST_DISORDER.get(), 200);
        check(helper, player.hasEffect(ModEffects.LOST_DISORDER.get()) && LostService.anyLost(player), "「乱れ」になりません");
        check(helper, LostService.clear(player) >= 1 && !player.hasEffect(ModEffects.LOST_DISORDER.get()), "「乱れ」が解けません");
        helper.succeed();
    }

    /**
     * 同期体ユニゾン：そばの3体で隊を組む（頭の体はひとつ）。どれかの体が受けたダメージは、ほかの体も同じだけ受ける。頭の体の掌打の予兆を、
     * ほかの体も同じ時にくり返す。
     */
    @GameTest(template = EMPTY, batch = "lab_unison", timeoutTicks = 60)
    public static void unisonSquad(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "unison");
        Unison one = spawn(helper, ModEntities.UNISON.get().create(level), new Vec3(0.5, 1.0, 0.5));
        Unison two = spawn(helper, ModEntities.UNISON.get().create(level), new Vec3(2.5, 1.0, 0.5));
        Unison three = spawn(helper, ModEntities.UNISON.get().create(level), new Vec3(1.5, 1.0, 2.5));
        helper.runAfterDelay(2, () -> {
            EnemyDef def = one.def();
            check(helper, def != null && def.floor() == 14, "同期体ユニゾンの定義がないか、14階ではありません");
            check(helper, one.formSquad() == 3 && two.squadSize() == 3 && three.squadSize() == 3, "そばの3体が、隊を組みません");
            List<Unison> members = one.members();
            check(helper, members.size() == 3, "隊の体が3体ではありません：" + members.size());
            Unison head = one.head();
            check(helper, head != null && head.isHead() && members.stream().filter(Unison::isHead).count() == 1, "隊の頭の体が、ひとつではありません");
            check(helper, members.stream().map(Unison::slot).distinct().count() == 3, "隊の並びの番号が、体ごとに違いません");
            // ダメージの共有
            double before = two.getEnemyHp();
            two.setEnemyHp(before - 100.0);
            two.onDamagedBy(player, 100.0);
            for (Unison u : members) {
                check(helper, Math.abs(u.getEnemyHp() - (before - 100.0)) < 1.0E-3, "隊のほかの体が、同じだけダメージを受けません：" + u.getEnemyHp());
            }
            // 同じ技（頭の体の掌打の予兆を、ほかの体も）
            head.setTelegraph(AmemaruMob.TELEGRAPH_CONE, 10, head.getYRot(), 3.0F);
            for (Unison u : members) {
                check(helper, u.telegraph() == AmemaruMob.TELEGRAPH_CONE, "頭の体の掌打を、ほかの体がくり返しません");
            }
        });
        helper.runAfterDelay(4, () -> {
            for (Entity e : List.of(one, two, three)) {
                e.discard();
            }
            helper.succeed();
        });
    }

    /**
     * 同期体の二重唱（名のある魔物）：相方の体を自分で出し、2体の隊になる。歌う体を決めた量だけ削ると、歌は止まり回復しない。
     * 歌い終えると、隊のHPが回復する。
     */
    @GameTest(template = EMPTY, batch = "lab_duet", timeoutTicks = 60)
    public static void duetSingsAndHeals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "duet");
        Unison duet = ModEntities.UNISON.get().create(level);
        check(helper, duet != null, "二重唱を作れません");
        duet.setVariant(AmemaruMod.id("synced_duet"));
        spawn(helper, duet, new Vec3(1.5, 1.0, 1.5));
        Unison[] pair = new Unison[2];
        helper.runAfterDelay(2, () -> {
            EnemyDef def = duet.def();
            check(helper, def != null && def.behavior("pair_spawn", 0.0) >= 1.0 && def.behavior("even_window", 0.0) > 0.0,
                    "二重唱の定義に、相方と均等に削るしくみがありません");
            check(helper, duet.formSquad() == 2 && duet.members().size() == 2, "二重唱が、相方を出して2体の隊になりません");
            pair[0] = duet.members().get(0);
            pair[1] = duet.members().get(1);
            check(helper, AmemaruMod.id("synced_duet").equals(pair[1].variantId()) && AmemaruMod.id("synced_duet").equals(pair[0].variantId()),
                    "相方が、二重唱の個体ではありません");
        });
        // 相方が1度動いて（定義の数値が当たって）から
        helper.runAfterDelay(5, () -> {
            EnemyDef def = duet.def();
            check(helper, Math.abs(pair[0].getEnemyMaxHp() - pair[1].getEnemyMaxHp()) < EPSILON && pair[1].getEnemyMaxHp() >= def.hp() * 0.5,
                    "相方のHPが、二重唱の数値になっていません：" + pair[1].getEnemyMaxHp());
            // 歌を止める：歌う体を、最大HPの sing_break より多く削る
            Unison singer = pair[1];
            singer.startSing(level);
            check(helper, singer.singing(), "二重唱の体が、歌いはじめません");
            double cut = singer.getEnemyMaxHp() * def.behavior("sing_break", 0.02) * 1.5;
            singer.setEnemyHp(singer.getEnemyHp() - cut);
            singer.onDamagedBy(player, cut);
            check(helper, Math.abs(pair[0].getEnemyHp() - pair[1].getEnemyHp()) < 1.0E-3, "二重唱のHPが、ふたりで同じではありません");
        });
        helper.runAfterDelay(7, () -> {
            Unison singer = pair[1];
            check(helper, !singer.singing() && singer.sings() == 0, "歌う体を削っても、歌が止まりません");
            // 歌い終えると回復する
            for (Unison u : pair) {
                u.setEnemyHp(u.getEnemyMaxHp() * 0.5);
            }
            double heal = pair[0].finishSing(level);
            EnemyDef def = pair[0].def();
            check(helper, heal > 0.0 && Math.abs(heal - pair[0].getEnemyMaxHp() * def.behavior("even_heal", 0.06)) < 1.0E-3
                    && pair[0].sings() == 1, "歌い終えても、回復しません");
            for (Unison u : pair) {
                check(helper, Math.abs(u.getEnemyHp() - (u.getEnemyMaxHp() * 0.5 + heal)) < 1.0, "隊のどちらかが、回復しません：" + u.getEnemyHp());
            }
            for (Unison u : pair) {
                u.discard();
            }
            helper.succeed();
        });
    }

    /**
     * 隔離兵器：2人のあいだに白いガラスの壁を立てる（空気の所だけ。人の所はあける）。時間・倒れる・消えると、壁は消えてもとに戻る。
     * そばにほかの人がいない（孤立した）相手には、強く当たる。
     */
    @GameTest(template = EMPTY, batch = "lab_isolator", timeoutTicks = 60)
    public static void isolatorWallAndIsolation(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "isolator");
        Isolator isolator = spawn(helper, ModEntities.ISOLATOR.get().create(level), new Vec3(0.5, 1.0, 0.5));
        helper.runAfterDelay(2, () -> {
            EnemyDef def = isolator.def();
            check(helper, def != null && def.floor() == 14 && def.skills().containsKey("wall"), "隔離兵器の定義がないか、壁の技がありません");
            // 孤立した相手には強く当たる
            isolator.setTarget(null);
            double base = isolator.attackPower();
            isolator.setTarget(player);
            check(helper, isolator.isolated(player), "そばにだれもいない人が、孤立していることになりません");
            check(helper, base > 0.0 && Math.abs(isolator.attackPower() - base * def.behavior("isolated_taken", 1.25)) < 1.0E-6,
                    "孤立した相手に、強く当たりません：" + isolator.attackPower() + " / " + base);
            isolator.setTarget(null);
            // 壁（x=2 の列に、z の向きに立つ）
            Vec3 a = helper.absoluteVec(new Vec3(-2.5, 1.0, 4.5));
            Vec3 b = helper.absoluteVec(new Vec3(7.5, 1.0, 4.5));
            isolator.testWallBetween(a, b);
            int placed = isolator.raiseWall();
            check(helper, placed > 0 && isolator.wallSize() == placed, "隔離の壁が立ちません：" + placed);
            check(helper, helper.getBlockState(new BlockPos(2, 0, 4)).is(Blocks.WHITE_STAINED_GLASS), "壁のまん中に、白いガラスがありません");
            isolator.dropWall();
            check(helper, isolator.wallSize() == 0 && helper.getBlockState(new BlockPos(2, 0, 4)).isAir(), "壁が消えても、もとに戻りません");
            check(helper, isolator.raiseWall() > 0, "隔離の壁が、もう一度立ちません");
            isolator.discard();
        });
        helper.runAfterDelay(4, () -> {
            check(helper, helper.getBlockState(new BlockPos(2, 0, 4)).isAir() && helper.getBlockState(new BlockPos(2, 2, 4)).isAir(),
                    "隔離兵器が消えても、壁が残っています");
            helper.succeed();
        });
    }

    /**
     * 警報ドローン：前の扇の中で見えている人を見張る（後ろは見えない）。警報を鳴らすと、警報の区画の外では、応援の隔離兵器が
     * call_count 体駆けつける。
     *
     * <p>12月6日：まわりの区画の読みこみを待つ時間が、テストの決まりの 60 tick では足りないことがあった（テストの置き場所は
     * テストの数で変わり、まだ作られていない区画を読みこむときは遅い。「応援の出る所の区画が、読みこまれません」）。区画を待つ
     * ほかのテスト（160〜260 tick）にそろえて 200 tick にする。読みこまれればすぐ進むので、ふだんの長さは変わらない。</p>
     */
    @GameTest(template = EMPTY, batch = "lab_alarm", timeoutTicks = 200)
    public static void alarmDroneRings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "alarm");
        AlarmDrone drone = spawn(helper, ModEntities.ALARM_DRONE.get().create(level), new Vec3(1.5, 2.0, 1.5));
        // 12月5日：応援はドローンのまわり3ブロックに出る。テストの置き場所しだいで、となりの読みこまれていない区画に出て、
        // 数えられない（「2 体ではありません：1」）ことがあった。まわりの区画を読みこんだままにしてから鳴らす
        Vec3 lo = drone.position().add(-10.0, 0.0, -10.0);
        Vec3 hi = drone.position().add(10.0, 0.0, 10.0);
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, lo, hi);
        helper.startSequence().thenIdle(2).thenWaitUntil(() -> check(helper, ChunkHold.ready(level, lo, hi), "応援の出る所の区画が、読みこまれません"))
                .thenExecute(() -> {
            EnemyDef def = drone.def();
            check(helper, def != null && def.floor() == 14 && def.skills().containsKey("alarm"), "警報ドローンの定義がないか、警報の技がありません");
            // 南（+z）を向かせる
            Vec3 at = drone.position();
            drone.setYRot(0.0F);
            drone.yBodyRot = 0.0F;
            drone.yHeadRot = 0.0F;
            player.moveTo(at.x, at.y - 1.0, at.z + 4.0, 0.0F, 0.0F);
            check(helper, drone.watches(player), "前にいる人を、見張りません");
            player.moveTo(at.x, at.y - 1.0, at.z - 4.0, 0.0F, 0.0F);
            check(helper, !drone.watches(player), "後ろにいる人まで、見張っています");
            player.moveTo(at.x, at.y - 1.0, at.z + 40.0, 0.0F, 0.0F);
            check(helper, !drone.watches(player), "遠くの人まで、見張っています");
            player.moveTo(at.x, at.y - 1.0, at.z + 4.0, 0.0F, 0.0F);
            int came = drone.ring(level, player);
            int want = (int) Math.round(def.behavior("call_count", 2.0));
            check(helper, came == want && drone.alarms() == 1, "警報を鳴らしても、応援が " + want + " 体駆けつけません：" + came);
            List<Isolator> cast = level.getEntitiesOfClass(Isolator.class, new AABB(drone.blockPosition()).inflate(8.0),
                    i -> AlarmDrone.CAST.equals(i.variantId()));
            check(helper, cast.size() == want, "駆けつけた応援の隔離兵器が " + want + " 体ではありません：" + cast.size());
            for (Isolator i : cast) {
                i.discard();
            }
            drone.discard();
            ChunkHold.release(level, held);
        }).thenSucceed();
    }

    /**
     * 欠落の塊：欠落の母塊（名のある魔物）だけが、小さな塊を産む（数に上限がある）。白い脈動は予兆（円）のあとに打つ。
     */
    @GameTest(template = EMPTY, batch = "lab_lacuna", timeoutTicks = 60)
    public static void lacunaMotherBirths(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LacunaMass small = spawn(helper, ModEntities.LACUNA_MASS.get().create(level), new Vec3(0.5, 1.0, 0.5));
        LacunaMass mother = ModEntities.LACUNA_MASS.get().create(level);
        check(helper, mother != null, "欠落の母塊を作れません");
        mother.setVariant(AmemaruMod.id("lacuna_mother"));
        spawn(helper, mother, new Vec3(1.5, 1.0, 1.5));
        helper.runAfterDelay(2, () -> {
            EnemyDef def = mother.def();
            check(helper, def != null && def.floor() == 14 && mother.mother() && !small.mother(), "欠落の母塊だけが、塊を産むようになっていません");
            check(helper, small.birth() == 0, "小さな塊が、塊を産みました");
            int cap = (int) Math.round(def.behavior("birth_cap", 6.0));
            int first = mother.birth();
            check(helper, first >= 1 && mother.births() == first, "欠落の母塊が、塊を産みません");
            for (int i = 0; i < cap + 2; i++) {
                mother.birth();
            }
            List<LacunaMass> children = level.getEntitiesOfClass(LacunaMass.class, mother.getBoundingBox().inflate(24.0),
                    m -> m != mother && m.isAlive() && !m.mother());
            check(helper, children.size() <= cap && children.size() >= 2, "産まれた塊の数が、上限 " + cap + " を超えています：" + children.size());
            check(helper, mother.startPulse() && mother.telegraph() == AmemaruMob.TELEGRAPH_CIRCLE, "白い脈動の予兆（円）が出ません");
            mother.landPulse();
            check(helper, mother.telegraph() == AmemaruMob.TELEGRAPH_NONE, "白い脈動を打っても、予兆が消えません");
            for (LacunaMass m : children) {
                m.discard();
            }
            mother.discard();
            small.discard();
            helper.succeed();
        });
    }

    /**
     * ボス：技がそろう。同期の糸（2人を結ぶ。回復役のほどく技で切れる）。分裂（HPはひとつ。分かれた体への一撃もボスのHPを削り、
     * 体ごとに数える。歌い終えると回復）。全員同期の儀（封印盤がそろうと止まって多く受ける・間に合わないと全員同期）。
     * 段階は70%（分裂）・40%（儀）。
     */
    @GameTest(template = EMPTY, batch = "lab_boss", timeoutTicks = 160)
    public static void chorusThreadSplitRite(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.CHORUS.get());
        check(helper, def != null && def.floor() == 14 && def.pity() && !def.raid(), "同期体の集合の定義がないか、14階のボスになっていません");
        for (String name : Chorus.SKILLS) {
            check(helper, def.skills().containsKey(name), "同期体の集合の技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("volley") && def.skills().containsKey("nova"), "全員を狙う技の定義がありません");
        check(helper, def.skill("nova", 0, 0, 0, 0).power() < def.skill("rite", 0, 0, 0, 0).power(),
                "儀に間に合わなかったときの一撃が、いちばん強い技になっていません");
        Chorus boss = spawn(helper, ModEntities.CHORUS.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer a = fake(helper, "chorus_a");
        FakePlayer b = fake(helper, "chorus_b");
        FakePlayer healer = fake(helper, "chorus_h");
        Vec3[] home = new Vec3[1];
        // 12月1日：分かれた体とボスが動く所の区画を読みこんだままにする（テストの置き場所しだいで、隣の区画が読みこまれておらず、
        // 分かれた体やボスが見つからずに落ちることがあった）。魔物の動く区画になるまで待ってから分ける。
        // 区画がもう読みこまれていると、待つ手順はテストを始めた tick のうちに通り、ボスが一度も動かないうちに（HPが定義の値に
        // なる前に）分けてしまう。もとの遅れ（6 tick）は残してから待つ
        Vec3 lo = boss.position().add(-8.0, 0.0, -8.0);
        Vec3 hi = boss.position().add(8.0, 0.0, 8.0);
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, lo, hi);
        helper.startSequence().thenIdle(6).thenWaitUntil(() -> check(helper, ChunkHold.ready(level, lo, hi), "分かれた体の動く所の区画が、読みこまれません"))
                .thenExecute(() -> {
            // 分かれるとき、ボスは輪の上へ動く（部屋のない自動テストでは、自分のまわり）。確かめのたびに、試しの場所へ戻す
            home[0] = boss.position();
            check(helper, !boss.boneToggles().getOrDefault("halo_rite", true) && !boss.boneToggles().getOrDefault("halo_split", true),
                    "はじめから、儀か分裂の光の輪が出ています");
            // 同期の糸
            boss.testThread(a, b);
            check(helper, boss.threaded(a) && boss.threaded(b) && !boss.threaded(healer), "同期の糸が、2人を結びません");
            Chorus.onCleansed(a, null);
            check(helper, boss.threaded(a), "回復役でない人のほどきで、糸が切れました");
            Chorus.onCleansed(a, healer);
            check(helper, !boss.threaded(a) && !boss.threaded(b), "回復役のほどく技で、糸が切れません");
            // 分裂：HPはひとつ
            boss.startSplit(level);
            List<ChorusPart> parts = boss.partsAlive(level);
            check(helper, boss.splitting() && boss.boneToggles().getOrDefault("halo_split", false) && !parts.isEmpty(),
                    "分裂しないか、分かれた体がいません");
            ChorusPart part = parts.get(0);
            check(helper, part.boss() == boss && part.index() >= 1, "分かれた体が、ボスと結ばれていません");
            double hp = boss.getEnemyHp();
            part.onDamagedBy(a, 500.0);
            check(helper, Math.abs(boss.getEnemyHp() - (hp - 500.0)) < 1.0E-3 && Math.abs(boss.tally(part.index()) - 500.0) < EPSILON
                    && Math.abs(part.getEnemyHp() - part.getEnemyMaxHp()) < 1.0E-3, "分かれた体への一撃が、ボスのHPを削らないか、数えられません");
            boss.setEnemyHp(boss.getEnemyHp() - 300.0);
            boss.onDamagedBy(a, 300.0);
            check(helper, Math.abs(boss.tally(0) - 300.0) < EPSILON, "本体への一撃が、体ごとに数えられません");
            boss.startSong(level, part.index());
            check(helper, boss.singer() == part.index() && part.telegraph() == AmemaruMob.TELEGRAPH_CIRCLE, "分かれた体が、歌いはじめません");
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.75);
            double heal = boss.finishSong(level);
            check(helper, heal > 0.0 && boss.songs() == 1 && boss.singer() < 0
                    && Math.abs(boss.getEnemyHp() - (boss.getEnemyMaxHp() * 0.75 + heal)) < 1.0E-3, "歌い終えても、回復しません");
            boss.endSplit(level, false);
            check(helper, !boss.splitting() && boss.partsAlive(level).isEmpty() && !boss.boneToggles().getOrDefault("halo_split", true),
                    "合わさっても、分かれた体が残っています");
            boss.moveTo(home[0].x, home[0].y, home[0].z, 0.0F, 0.0F);
            // 全員同期の儀：封印盤がそろうと止まる（部屋のない自動テストでは、封印盤ひとつでそろう）
            boss.startRite(level);
            check(helper, boss.riteActive() && boss.boneToggles().getOrDefault("halo_rite", false), "全員同期の儀が始まりません");
            check(helper, boss.armConsole(level, null, 0) && boss.stopped() && !boss.riteActive() && boss.ritesBroken() == 1,
                    "封印盤がそろっても、儀が破れて止まりません");
            EnemyDef.Skill rite = def.skill("rite", 0, 0, 0, 0);
            check(helper, Math.abs(boss.damageTakenMultiplier(a) - rite.param("stop_taken", 1.6)) < EPSILON, "止まった同期体の集合が、多く受けません");
            check(helper, !boss.armConsole(level, null, 0), "儀のないときに、封印盤を構えられました");
            // 間に合わない：全員同期
            boss.startRite(level);
            boss.testFailRite(level);
            check(helper, !boss.riteActive() && boss.ritesFailed() == 1 && boss.synced(), "儀に間に合わなくても、全員同期になりません");
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.69);
        }).thenIdle(3).thenExecute(() -> {
            check(helper, boss.phase() == 2 && boss.splitting() && !boss.partsAlive(level).isEmpty(),
                    "HP69%で、第2段階の分裂が始まりません：" + boss.phase());
            boss.moveTo(home[0].x, home[0].y, home[0].z, 0.0F, 0.0F);
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.39);
        }).thenIdle(3).thenExecute(() -> {
            check(helper, boss.phase() == 3 && !boss.splitting() && boss.partsAlive(level).isEmpty(),
                    "HP39%で、第3段階にならないか、分かれた体が残っています：" + boss.phase());
            boss.discard();
            ChunkHold.release(level, held);
        }).thenSucceed();
    }

    /**
     * 12月1日：14階のアクセサリー。作る6つ（蒼環の闘環・智環・名札の首飾り・同期の糸の腕輪・警報灯のお守り・封印盤の留め具。
     * 第3世代・アンコモン）と、名のある魔物2体が5%で落とすレアのお守り（同じ日付の名札：封印盤の構えが続く時間 +30%・
     * 欠落の芯：ロスト耐性 +30%）。選ぶ宝箱（道具箱）と奥の宝箱に入る。14階の祈願の★4（斉唱の指輪・名書きの白札）も14階の品。
     */
    @GameTest(template = EMPTY)
    public static void floor14Accessories(GameTestHelper helper) {
        int floor14 = 0;
        for (net.minecraft.world.item.Item item : ForgeRegistries.ITEMS.getValues()) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = jp.amemaru.lostconnection.accessory.AccessoryDefs.get(item);
            if (def != null && def.floor() == 14) {
                floor14++;
            }
        }
        check(helper, floor14 == 10, "14階のアクセサリーが10（作る6つ・レアのお守り2つ・祈願の★4の2つ）ではありません：" + floor14);
        jp.amemaru.lostconnection.accessory.AccessoryDef tag = accessory("same_date_tag");
        check(helper, tag != null && tag.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && tag.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.SEAL_HOLD
                                && Math.abs(e.percent() - 30.0) < EPSILON),
                "同じ日付の名札の効き目が「封印盤の構えが続く時間 +30%」ではありません");
        check(helper, tag.effects().get(0).describe().getString().contains("14階の封印盤の構えが続く時間 +30%"),
                "同じ日付の名札の説明文がありません：" + tag.effects().get(0).describe().getString());
        jp.amemaru.lostconnection.accessory.AccessoryDef core = accessory("lacuna_core_charm");
        check(helper, core != null && core.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && core.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LOST_RESIST
                                && Math.abs(e.percent() - 30.0) < EPSILON),
                "欠落の芯の効き目が「ロスト耐性 +30%」ではありません");
        String[][] named = {{"synced_duet", "same_date_tag"}, {"lacuna_mother", "lacuna_core_charm"}};
        for (String[] pair : named) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(pair[0]));
            check(helper, def != null && def.rare().stream()
                            .anyMatch(r -> r.item().getPath().equals(pair[1]) && Math.abs(r.chance() - 5.0) < EPSILON),
                    pair[0] + "（名のある魔物）が、レアのお守り " + pair[1] + " を5%で落としません");
        }
        List<jp.amemaru.lostconnection.workshop.WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager()
                .getAllRecipesFor(jp.amemaru.lostconnection.workshop.ModRecipes.WORKSHOP_TYPE.get());
        String[] crafted = {"halo_battle_ring", "halo_wisdom_ring", "subject_tag_necklace", "sync_thread_bracelet", "alarm_lamp_charm",
                "seal_dial_clasp"};
        for (String name : crafted) {
            check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name)), name + " のレシピがありません");
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(name);
            check(helper, def != null && def.floor() == 14 && def.generation() == 3
                            && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNCOMMON,
                    name + " が、14階（第3世代）のアンコモンのアクセサリーではありません");
        }
        jp.amemaru.lostconnection.accessory.AccessoryDef clasp = accessory("seal_dial_clasp");
        check(helper, clasp != null && clasp.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CLASP,
                "封印盤の留め具が、留め具の枠のアクセサリーではありません");
        for (String table : new String[]{"chests/floor14_choice_tools", "chests/floor14_deep"}) {
            String text = resourceText(helper, AmemaruMod.id("loot_tables/" + table + ".json"));
            check(helper, text.contains("amemaru:subject_tag_necklace") && text.contains("amemaru:seal_dial_clasp")
                    && !text.contains("amemaru:lens_necklace"), table + " に14階のアクセサリーが入っていません（13階の品のまま）");
        }
        helper.succeed();
    }

    /**
     * 12月1日：同じ日付の名札（封印盤の構えが続く時間 +30%）。お守りの枠に付けた人が4つの封印の封印盤を構えると、構えが 1.3 倍
     * 続く。ボスの全員同期の儀の封印盤も同じ（ひとりの構え 25 秒が 32.5 秒）。外すと、もとの長さに戻る。
     */
    @GameTest(template = EMPTY, batch = "lab_charm", timeoutTicks = 60)
    public static void sealHoldCharm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        FloorDef def = FloorDefs.byNumber(14);
        check(helper, def != null && def.features().bulkhead() != null, "14階の4つの封印がありません");
        int hold = def.features().bulkhead().holdSeconds(1);
        FakePlayer player = fake(helper, "seal_charm");
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charm =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charm != null, "お守りの枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef tag = accessory("same_date_tag");
        check(helper, tag != null, "同じ日付の名札の定義がありません");
        Chorus boss = spawn(helper, ModEntities.CHORUS.get().create(level), new Vec3(1.5, 1.0, 1.5));
        BulkheadService.onDayChanged(server);
        try {
            charm.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.sealHold(player) < EPSILON, "何も付けていないのに、構えが長くなっています");
            check(helper, BulkheadService.arm(player, 14, "power"), "封印盤を構えられません");
            int plain = consoleLeft(server, def, "power");
            check(helper, Math.abs(plain - hold * 20) <= 1, "ふだんの構えが、" + hold + "秒ではありません：" + plain);
            boss.startRite(level);
            check(helper, boss.armConsole(level, player, 0) && Math.abs(boss.testArmedLeft(level, 0) - 500) <= 1,
                    "ふだん、ひとりで儀の封印盤を構えると、25秒続きません：" + boss.testArmedLeft(level, 0));
            BulkheadService.clearArmed(server, def);
            net.minecraft.world.item.ItemStack stack =
                    new net.minecraft.world.item.ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("same_date_tag").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, tag, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(14L), false, null, 1);
            charm.getStacks().setStackInSlot(0, stack);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.sealHold(player) - 30.0) < EPSILON,
                    "同じ日付の名札で、構えが +30% になりません：" + jp.amemaru.lostconnection.equipment.GearEffects.sealHold(player));
            check(helper, BulkheadService.arm(player, 14, "power"), "名札を付けて、封印盤を構えられません");
            int longer = consoleLeft(server, def, "power");
            int expected = (int) Math.round(hold * 1.3) * 20;
            check(helper, Math.abs(longer - expected) <= 1, "名札を付けた構えが、" + expected / 20 + "秒続きません：" + longer);
            boss.startRite(level);
            check(helper, boss.armConsole(level, player, 0) && Math.abs(boss.testArmedLeft(level, 0) - 650) <= 1,
                    "名札を付けて儀の封印盤を構えても、32.5秒続きません：" + boss.testArmedLeft(level, 0));
            BulkheadService.clearArmed(server, def);
            charm.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            check(helper, BulkheadService.arm(player, 14, "power") && Math.abs(consoleLeft(server, def, "power") - hold * 20) <= 1,
                    "名札を外しても、構えが長いままです");
        } finally {
            charm.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            BulkheadService.onDayChanged(server);
            boss.discard();
        }
        helper.succeed();
    }

    /**
     * 12月1日：14階の祈願「実験区画の祈願」と祈願札。★5は同心の大剣（Lv62・ナイト・いつも上限・本人専用。11階からの豪華な形の
     * GeckoLib）：そばの仲間の痛みを少し代わりに受け（8ブロック・8%）、仲間の輪を守る（8ブロック・−4%）。固有スキル
     * 「同心の環」は、まわりの仲間（自分も）に障壁・悪い状態をひとつほどく・盾結び（25%）と、ついてまわる輪の陣（近くの敵を
     * 打って、攻撃を弱める）。★4はガチャ限のアクセサリー2つ（斉唱の指輪：同じ敵を狙う味方1人ごとに +4%・名書きの白札：
     * ロスト耐性 +20%）、★3に14階の素材。
     */
    @GameTest(template = EMPTY)
    public static void floor14Wish(GameTestHelper helper) {
        jp.amemaru.lostconnection.gacha.GachaRules.Banner banner = jp.amemaru.lostconnection.gacha.GachaRules.current().bannerOfFloor(14);
        check(helper, banner != null && "lab".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_lab"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "14階の祈願（実験区画の祈願と祈願札）がありません");
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id("concentric_greatsword")),
                "14階の祈願の★5が、同心の大剣ではありません");
        jp.amemaru.lostconnection.equipment.EquipmentDef weapon =
                jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("concentric_greatsword"));
        check(helper, weapon != null && weapon.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNIQUE && weapon.fixed()
                        && weapon.binding() == jp.amemaru.lostconnection.equipment.EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 62 && weapon.jobs().contains(AmemaruMod.id("knight")),
                "同心の大剣が、Lv62・ナイトの、いつも上限・本人専用のユニーク武器ではありません");
        check(helper, weapon.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.OATH_GUARD
                        && Math.abs(e.percent() - 8.0) < EPSILON && Math.abs(e.threshold() - 8.0) < EPSILON)
                        && weapon.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.PARTY_WARD
                        && Math.abs(e.percent() - 4.0) < EPSILON),
                "同心の大剣の特殊効果が、仲間の痛みを代わりに受ける（8%）と仲間の輪を守る（−4%）ではありません");
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("concentric_greatsword")) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                "同心の大剣が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        jp.amemaru.lostconnection.equipment.UniqueSkillDef skill =
                jp.amemaru.lostconnection.equipment.UniqueSkills.forItem(AmemaruMod.id("concentric_greatsword"));
        check(helper, skill != null && "unique_concentric".equals(skill.skill().fx())
                        && skill.skill().delivery().type() == jp.amemaru.lostconnection.job.def.DeliveryDef.Type.AROUND
                        && skill.skill().delivery().affects() == jp.amemaru.lostconnection.job.def.Affects.ALLIES
                        && skill.skill().delivery().includeSelf(),
                "同心の大剣の固有スキル「同心の環」（まわりの仲間と自分）がありません");
        List<jp.amemaru.lostconnection.job.def.EffectDef> effects = skill.skill().effects();
        for (jp.amemaru.lostconnection.job.def.EffectDef.Type type : List.of(jp.amemaru.lostconnection.job.def.EffectDef.Type.BARRIER,
                jp.amemaru.lostconnection.job.def.EffectDef.Type.CLEANSE, jp.amemaru.lostconnection.job.def.EffectDef.Type.SHIELD_BOND)) {
            check(helper, effects.stream().anyMatch(e -> e.type() == type), "同心の環に、" + type + " がありません");
        }
        jp.amemaru.lostconnection.job.def.EffectDef zone = effects.stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.ZONE).findFirst().orElse(null);
        check(helper, zone != null && zone.follow()
                        && zone.nested().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.DAMAGE)
                        && zone.nested().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.WEAKEN),
                "同心の環の、ついてまわる輪の陣（近くの敵を打って弱める）がありません");
        check(helper, skill.skill().cooldown(1) == 50 && skill.skill().mpCost(1) == 36, "同心の環が、MP36・50秒ではありません");
        int accessories = 0;
        for (jp.amemaru.lostconnection.gacha.GachaRules.Entry entry : banner.pool(4)) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == 14 && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.LEGENDARY,
                        entry.item() + " が、14階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "14階の祈願の★4のアクセサリーが2つ（斉唱の指輪と名書きの白札）ではありません：" + accessories);
        jp.amemaru.lostconnection.accessory.AccessoryDef ring = accessory("unison_ring");
        check(helper, ring != null && ring.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.RING && ring.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.SHARED_AIM
                                && Math.abs(e.percent() - 4.0) < EPSILON && Math.abs(e.threshold() - 5.0) < EPSILON),
                "斉唱の指輪の効き目が「同じ敵を5秒のうちに攻撃した味方1人ごとに +4%」ではありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef charm = accessory("named_blank_charm");
        check(helper, charm != null && charm.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM && charm.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LOST_RESIST
                                && Math.abs(e.percent() - 20.0) < EPSILON),
                "名書きの白札の効き目が「ロスト耐性 +20%」ではありません");
        check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id("subject_tag"))),
                "14階の祈願の★3に、14階の素材（被験者の名札）がありません");
        helper.succeed();
    }

    /**
     * 12月1日：斉唱の指輪（指輪の枠）。付けた人が攻撃すると、同じ敵を5秒のうちに攻撃した味方1人ごとに、その敵へのダメージ +4%
     * （3人まで。14階のボスのレア「同期の弓」の半分）。自分の一撃・ほかの敵を攻撃した味方は数えない。外すと戻る。
     */
    @GameTest(template = EMPTY)
    public static void unisonRingSharedAim(GameTestHelper helper) {
        FakePlayer player = fake(helper, "unison_ring");
        check(helper, jp.amemaru.lostconnection.player.PlayerDataCapability.get(player).isPresent(), "プレイヤーのデータがありません");
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler rings =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.RING.curiosId());
        check(helper, rings != null, "指輪の枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("unison_ring");
        check(helper, def != null, "斉唱の指輪の定義がありません");
        check(helper, def.effects().get(0).describe().getString().contains("同じ敵を5秒のうちに攻撃した味方1人ごとに、その敵に与えるダメージ +4%（3人まで）"),
                "斉唱の指輪の説明文がありません：" + def.effects().get(0).describe().getString());
        FakePlayer[] allies = {fake(helper, "unison_ring_a"), fake(helper, "unison_ring_b"), fake(helper, "unison_ring_c"),
                fake(helper, "unison_ring_d")};
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(1, 1, 1));
        AmemaruMob other = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(1, 1, 0));
        try {
            for (int i = 0; i < rings.getStacks().getSlots(); i++) {
                rings.getStacks().setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
            long now = helper.getLevel().getGameTime();
            jp.amemaru.lostconnection.equipment.GearEffects.rememberHit(allies[0], mob, 10.0, now);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON,
                    "指輪を付けていないのに、同じ敵を狙う味方でダメージが上がります");
            net.minecraft.world.item.ItemStack stack =
                    new net.minecraft.world.item.ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("unison_ring").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(14L), false, null, 1);
            rings.getStacks().setStackInSlot(0, stack);
            double one = jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(player, mob, false);
            check(helper, Math.abs(one - 1.04) < EPSILON, "同じ敵を攻撃した味方1人で、+4% になりません：" + one);
            jp.amemaru.lostconnection.equipment.GearEffects.rememberHit(player, mob, 10.0, now);
            jp.amemaru.lostconnection.equipment.GearEffects.rememberHit(allies[1], other, 10.0, now);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(player, mob, false) - 1.04) < EPSILON,
                    "自分の一撃か、ほかの敵を攻撃した味方を数えています");
            for (FakePlayer ally : allies) {
                jp.amemaru.lostconnection.equipment.GearEffects.rememberHit(ally, mob, 10.0, now);
            }
            double many = jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(player, mob, true);
            check(helper, Math.abs(many - 1.12) < EPSILON, "同じ敵を攻撃した味方4人で、3人分の +12% にならないか、スキルの攻撃に効きません：" + many);
            rings.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(player, mob, false) - 1.0) < EPSILON,
                    "斉唱の指輪を外しても、ダメージが上がったままです");
        } finally {
            rings.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            mob.discard();
            other.discard();
        }
        helper.succeed();
    }

    private static int consoleLeft(MinecraftServer server, FloorDef def, String id) {
        for (Tag t : BulkheadService.state(server, def).getList("consoles", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            if (one.getString("id").equals(id)) {
                return one.getInt("left");
            }
        }
        return -1;
    }

    private static jp.amemaru.lostconnection.accessory.AccessoryDef accessory(String name) {
        net.minecraft.world.item.Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
        return item == null ? null : jp.amemaru.lostconnection.accessory.AccessoryDefs.get(item);
    }

    private static String resourceText(GameTestHelper helper, net.minecraft.resources.ResourceLocation id) {
        try {
            java.util.Optional<net.minecraft.server.packs.resources.Resource> resource =
                    helper.getLevel().getServer().getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                return "";
            }
            try (java.io.InputStream in = resource.get().open()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (java.io.IOException e) {
            return "";
        }
    }

    /** 物語・会話・クエスト・記録・素材・ブロック・曲。 */
    @GameTest(template = EMPTY)
    public static void floor14StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "decon", "hub", "power", "ward", "training", "observe", "seal_power", "seal_ward",
                "seal_training", "seal_observe", "bulkhead_open", "control", "arena", "last_day", "first_kill")) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor14/" + id)) != null, "14階のストーリーイベント「" + id + "」がありません");
        }
        check(helper, DialogueDefs.get(AmemaruMod.id("ernesto/severance_truth")) != null, "14日目の会話「ernesto/severance_truth」がありません");
        check(helper, QuestDefs.get(AmemaruMod.id("lab_record")) != null, "クエスト「最終日の記録」がありません");
        RecordDef record = RecordDefs.get(AmemaruMod.id("f14_last_day"));
        check(helper, record != null && record.floor() == 14 && record.hint().contains("第一隔壁"), "古代記録「f14_last_day」がないか、ありかの手がかりが違います");
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.chorus")), "同期体の集合の曲がありません");
        for (String item : List.of("subject_tag", "bulkhead_plate", "sync_thread", "alarm_lens", "lacuna_dust", "sync_coil",
                "chorus_core_shard", "seal_console", "record_console", "lacuna_vent")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(item)), "14階の品「" + item + "」がありません");
        }
        for (String egg : List.of("isolator", "unison", "alarm_drone", "lacuna_mass", "chorus")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(egg + "_spawn_egg")), egg + " のスポーンエッグがありません");
        }
        for (String block : List.of("seal_console", "record_console", "lacuna_vent")) {
            check(helper, ForgeRegistries.BLOCKS.containsKey(AmemaruMod.id(block)), "14階のブロック「" + block + "」がありません");
        }
        for (String id : List.of("isolator", "isolator_cast", "unison", "synced_duet", "alarm_drone", "alarm_drone_carrier", "lacuna_mass",
                "lacuna_mother", "chorus", "chorus_part")) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(id));
            check(helper, def != null && def.floor() == 14, "14階の敵「" + id + "」の定義がありません");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static <T extends Entity> T spawn(GameTestHelper helper, T entity, Vec3 local) {
        check(helper, entity != null, "敵を作れません");
        Vec3 at = helper.absoluteVec(local);
        entity.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amf_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f14:" + name).getBytes(StandardCharsets.UTF_8));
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
