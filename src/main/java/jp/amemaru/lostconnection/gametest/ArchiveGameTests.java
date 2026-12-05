package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.archive.FailedChimera;
import jp.amemaru.lostconnection.enemy.archive.LogGhost;
import jp.amemaru.lostconnection.enemy.archive.ObserverOrb;
import jp.amemaru.lostconnection.enemy.archive.Warden;
import jp.amemaru.lostconnection.enemy.boss.Archivist;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.RecordSightService;
import jp.amemaru.lostconnection.tower.archive.ArchiveService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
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
 * 13階「崩壊した研究都市」（12月1日。Phase 8 その12）：階の定義（記録の再構成・封印）、欠片を拾う・再構成台で再構成する・大扉が開く・
 * 日が変わると戻る、あとから台へ来た人も読める、敵（警備機兵・失敗作・ログゴースト・浮遊観測球）、ボス（光の殻・認証鍵・止まる・段階）、
 * 物語と素材。ボスのレア「記録者の眼鏡」で光って見える所（まだ読んでいない古代記録のある所）。13階のアクセサリー（作る6つと、
 * 名のある魔物のレアのお守り2つ。統括機の認証札は、鍵を運ぶ足の重さを軽くする）。13階の祈願（記録庫の祈願。★5 索環の大魔導書と
 * 固有スキル「全頁照合」・★4 目録の指輪〈記録の在りかが24ブロックのうちで光って見える〉と保全の札）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArchiveGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final List<String> RECORDS = List.of("plan", "admin", "ring");

    private ArchiveGameTests() {
    }

    /**
     * 13階の定義：第3章・記録の再構成（3つの記録に4つずつの欠片・再構成台・記録庫の大扉は3つの記録で開く）・記録の題は同じ階の
     * 古代記録と同じ・封印は記録と名のある魔物・ボスの場所の印（まん中・端末・3つの認証台）・名のある魔物2体・道中のできごと。
     */
    @GameTest(template = EMPTY)
    public static void floor13Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(13);
        check(helper, def != null && def.chapter() == 3 && "崩壊した研究都市".equals(def.name()), "13階の定義がないか、第3章の崩壊した研究都市ではありません");
        FloorFeatures fx = def.features();
        check(helper, fx.requires(FloorFeatures.SEAL_ARCHIVE) && fx.requires(FloorFeatures.SEAL_GUARDIANS),
                "13階の封印の条件が、記録の再構成と名のある魔物ではありません");
        FloorFeatures.Archive archive = fx.archive();
        check(helper, archive != null && archive.terminal() != null && archive.records().size() == 3, "記録の再構成（再構成台・3つの記録）がありません");
        for (String id : RECORDS) {
            FloorFeatures.ArchiveRecord record = archive.record(id);
            check(helper, record != null && record.fragments().size() == 4 && id.equals(record.story()) && !record.text().isEmpty(),
                    "記録「" + id + "」の欠片が4つないか、物語・文がありません");
            boolean known = false;
            for (RecordDef r : RecordDefs.sorted()) {
                known |= r.floor() == 13 && r.title().equals(record.title());
            }
            check(helper, known, "記録「" + record.title() + "」と同じ題の、13階の古代記録がありません");
            check(helper, StoryEventManager.get(AmemaruMod.id("floor13/archive_" + id)) != null, "記録「" + id + "」の物語がありません");
        }
        check(helper, archive.gates().size() == 1 && archive.gates().get(0).needs().equals(RECORDS), "記録庫の大扉が、3つの記録で開くようになっていません");
        check(helper, def.bossRoom() != null && AmemaruMod.id("archivist").equals(def.bossRoom().boss()), "13階のボスが、記録管理機ではありません");
        check(helper, fx.bossMarks("center").size() == 1 && fx.bossMarks("console").size() == 1 && fx.bossMarks("keys").size() == 3,
                "大記録庫のまん中・端末・3つの認証台がそろっていません");
        check(helper, jp.amemaru.lostconnection.tower.TowerService.namedGuardians(def).size() == 2, "13階の名のある魔物が2体ではありません");
        check(helper, fx.route().tablets().size() == 7 && fx.route().chases().size() == 1 && fx.route().defenses().size() == 1
                && fx.route().restSpots().size() == 2 && fx.route().scatter() != null, "13階の石板7つ・追跡・防衛・休み処2つ・群れが散るがそろっていません");
        check(helper, fx.waypoints().size() == 2, "13階の中継の灯が2つではありません");
        helper.succeed();
    }

    /**
     * 記録の再構成：欠片はだれが拾ってもみんなの分（同じ欠片は2度拾えない）。4つそろうまでは再構成できない。そろった記録を再構成台で
     * 再構成すると、その記録の錠が光る。3つそろうと大扉が開く（封印の条件）。進行日が変わると、欠片と再構成は朝のようすに戻る。
     */
    @GameTest(template = EMPTY, batch = "archive_rules")
    public static void archiveCollectAndRebuild(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(13);
        FakePlayer a = fake(helper, "arc_a");
        FakePlayer b = fake(helper, "arc_b");
        ArchiveService.onDayChanged(server);
        try {
            check(helper, ArchiveService.collect(a, 13, "plan", 0), "欠片を拾えません");
            check(helper, !ArchiveService.collect(b, 13, "plan", 0) && ArchiveService.collected(server, 13, "plan", 0),
                    "ほかの人が拾った欠片を、もう一度拾えました");
            check(helper, ArchiveService.useTerminal(a, 13) == 0 && !ArchiveService.rebuilt(server, 13, "plan"), "欠片がそろう前に、記録を再構成できました");
            check(helper, ArchiveService.collect(b, 13, "plan", 1) && ArchiveService.collect(b, 13, "plan", 2)
                    && ArchiveService.collect(a, 13, "plan", 3), "残りの欠片を拾えません");
            check(helper, !ArchiveService.collect(a, 13, "plan", 4) && !ArchiveService.collect(a, 13, "nothing", 0), "ない欠片を拾えました");
            check(helper, ArchiveService.complete(server, 13, def.features().archive().record("plan")), "4つ拾っても、欠片がそろいません");
            check(helper, ArchiveService.useTerminal(b, 13) == 1 && ArchiveService.rebuilt(server, 13, "plan"), "そろった記録を、再構成台で再構成できません");
            int[] count = ArchiveService.count(server, def);
            check(helper, count[0] == 1 && count[1] == 3 && !ArchiveService.allOpen(server, def), "記録1つで、大扉が開きました：" + count[0]);
            check(helper, ArchiveService.gather(server, def, "admin") && ArchiveService.gather(server, def, "ring")
                    && !ArchiveService.gather(server, def, "nothing"), "管理者の確かめ（欠片をすべて拾う）が動きません");
            check(helper, !ArchiveService.allOpen(server, def), "欠片を拾っただけで、大扉が開きました");
            check(helper, ArchiveService.useTerminal(a, 13) == 2 && ArchiveService.allOpen(server, def)
                    && ArchiveService.rebuiltBits(server, def) == 7, "3つの記録を再構成しても、大扉が開きません");
            ArchiveService.onDayChanged(server);
            check(helper, !ArchiveService.allOpen(server, def) && !ArchiveService.collected(server, 13, "plan", 0)
                    && !ArchiveService.rebuilt(server, 13, "plan"), "進行日が変わっても、欠片と再構成が戻りません");
            ArchiveService.solve(server, def);
            check(helper, ArchiveService.allOpen(server, def) && ArchiveService.count(server, def)[0] == 3, "管理者の確かめ（すべて再構成）が動きません");
        } finally {
            ArchiveService.onDayChanged(server);
        }
        helper.succeed();
    }

    /**
     * 12月5日：HUD の点は「拾った数」ではなく「どの欠片を拾ったか」。3番だけ拾うと、3つ目の点だけが光る（1番の点は暗いまま）。
     * 拾った人への知らせにも、何番の欠片かが入る。
     */
    @GameTest(template = EMPTY, batch = "archive_rules")
    public static void archiveHudShowsWhichFragment(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(13);
        FakePlayer a = fake(helper, "arc_bits");
        ArchiveService.onDayChanged(server);
        try {
            check(helper, ArchiveService.gotBits(server, def, "admin") == 0, "朝なのに、拾った欠片があります");
            check(helper, ArchiveService.collect(a, 13, "admin", 2), "3番の欠片を拾えません");
            check(helper, ArchiveService.gotBits(server, def, "admin") == 0b100, "3番だけ拾ったのに、ほかの欠片まで拾ったことになっています："
                    + Integer.toBinaryString(ArchiveService.gotBits(server, def, "admin")));
            net.minecraft.nbt.CompoundTag state = ArchiveService.state(server, def);
            net.minecraft.nbt.ListTag records = state.getList("records", net.minecraft.nbt.Tag.TAG_COMPOUND);
            boolean seen = false;
            for (int i = 0; i < records.size(); i++) {
                net.minecraft.nbt.CompoundTag one = records.getCompound(i);
                if (one.getString("id").equals("admin")) {
                    seen = true;
                    check(helper, one.getInt("got") == 0b100 && one.getInt("have") == 1, "HUD に送る点が、拾った欠片と合いません：got="
                            + one.getInt("got") + " have=" + one.getInt("have"));
                }
            }
            check(helper, seen, "HUD に管理者開発記録がありません");
            check(helper, !ArchiveService.collect(a, 13, "admin", 2) && ArchiveService.collect(a, 13, "admin", 0)
                    && ArchiveService.gotBits(server, def, "admin") == 0b101, "1番を拾うと、1番と3番の点が光りません");
        } finally {
            ArchiveService.onDayChanged(server);
        }
        helper.succeed();
    }

    /** あとから台へ来た人：その日に再構成された記録をまだ読んでいなければ、再構成台がもう一度見せる（記録帳に残る）。 */
    @GameTest(template = EMPTY, batch = "archive_late")
    public static void archiveLateReader(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(13);
        FloorFeatures.ArchiveRecord ring = def.features().archive().record("ring");
        FakePlayer a = fake(helper, "arc_late_a");
        FakePlayer late = fake(helper, "arc_late_b");
        ArchiveService.onDayChanged(server);
        try {
            check(helper, !ArchiveService.hasRead(late, def, ring), "まだ読んでいない人が、記録を読んだことになっています");
            ArchiveService.gather(server, def, "ring");
            check(helper, ArchiveService.useTerminal(a, 13) == 1 && ArchiveService.hasRead(a, def, ring), "再構成した人の記録帳に、記録が残りません");
            check(helper, !ArchiveService.hasRead(late, def, ring), "台から遠くにいた人が、記録を読んだことになっています");
            check(helper, ArchiveService.useTerminal(late, 13) == 0 && ArchiveService.hasRead(late, def, ring),
                    "あとから台へ来た人に、再構成された記録が見えません");
        } finally {
            ArchiveService.onDayChanged(server);
        }
        helper.succeed();
    }

    /**
     * 12月1日：13階のボスのレア「記録者の眼鏡」（record_sight）で光って見える所：まだ拾われていない記録の欠片（48ブロックのうち）。
     * 拾われた欠片は光らない。欠片がそろった記録は再構成台が光り、読んだ記録の所はもう光らない。
     */
    @GameTest(template = EMPTY, batch = "archive_sight")
    public static void recordSightShowsUnreadRecords(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(13);
        FloorFeatures.Archive archive = def.features().archive();
        FloorFeatures.ArchiveRecord plan = archive.record("plan");
        FakePlayer reader = fake(helper, "arc_sight");
        Vec3 home = reader.position();
        ArchiveService.onDayChanged(server);
        try {
            check(helper, !ArchiveService.hasRead(reader, def, plan), "まだ読んでいない人が、記録を読んだことになっています");
            Vec3 shard = def.world(Vec3.atCenterOf(plan.fragments().get(0)));
            reader.moveTo(shard.x, shard.y, shard.z, 0.0F, 0.0F);
            List<Vec3> near = RecordSightService.spots(reader, def, 48.0);
            check(helper, near.stream().anyMatch(v -> v.distanceToSqr(shard) < EPSILON), "足もとの、まだ拾われていない欠片が光りません");
            check(helper, near.stream().allMatch(v -> v.distanceToSqr(shard) <= 48.0 * 48.0 + EPSILON), "48ブロックより遠い所が光っています");
            check(helper, RecordSightService.spots(reader, def, 0.5).size() == 1, "すぐそばの欠片だけが光るようになっていません");
            check(helper, ArchiveService.collect(reader, 13, "plan", 0), "欠片を拾えません");
            check(helper, RecordSightService.spots(reader, def, 48.0).stream().noneMatch(v -> v.distanceToSqr(shard) < EPSILON),
                    "拾われた欠片が、まだ光っています");
            check(helper, ArchiveService.gather(server, def, "plan"), "管理者の確かめ（欠片をすべて拾う）が動きません");
            Vec3 terminal = def.world(Vec3.atCenterOf(archive.terminal()));
            reader.moveTo(terminal.x, terminal.y, terminal.z, 0.0F, 0.0F);
            check(helper, RecordSightService.spots(reader, def, 1000.0).stream().anyMatch(v -> v.distanceToSqr(terminal) < EPSILON),
                    "欠片がそろった記録の再構成台が光りません");
            check(helper, ArchiveService.useTerminal(reader, 13) == 1 && ArchiveService.hasRead(reader, def, plan), "そろった記録を再構成して読めません");
            List<Vec3> after = RecordSightService.spots(reader, def, 1000.0);
            check(helper, after.stream().noneMatch(v -> v.distanceToSqr(terminal) < EPSILON), "読んだ記録の再構成台が、まだ光っています");
            for (Vec3 one : plan.fragments().stream().map(p -> def.world(Vec3.atCenterOf(p))).toList()) {
                check(helper, after.stream().noneMatch(v -> v.distanceToSqr(one) < EPSILON), "読んだ記録の欠片の所が、まだ光っています");
            }
            FloorFeatures.ArchiveRecord ring = archive.record("ring");
            Vec3 other = def.world(Vec3.atCenterOf(ring.fragments().get(0)));
            check(helper, after.stream().anyMatch(v -> v.distanceToSqr(other) < EPSILON), "まだ読んでいない記録の欠片が光りません");
        } finally {
            ArchiveService.onDayChanged(server);
            reader.moveTo(home.x, home.y, home.z, 0.0F, 0.0F);
        }
        helper.succeed();
    }

    /**
     * 敵：警備機兵は盾の正面が硬く、背中の核が弱い。警備統括機は応援の機兵を2体集め、倒れると応援は止まる。失敗作は白くちらつく間、
     * 手ごたえがない（融けあった失敗作は白い咆哮）。浮遊観測球は人を照らし、まわりの敵を速くする。ログゴーストは最後の言葉を持つ。
     */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void archiveEnemies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "arc_e");
        Warden warden = spawn(helper, ModEntities.WARDEN.get().create(level), new Vec3(0.5, 1.0, 0.5));
        Warden chief = spawn(helper, ModEntities.WARDEN.get().create(level), new Vec3(2.5, 1.0, 0.5));
        FailedChimera chimera = spawn(helper, ModEntities.FAILED_CHIMERA.get().create(level), new Vec3(0.5, 1.0, 3.5));
        FailedChimera fused = spawn(helper, ModEntities.FAILED_CHIMERA.get().create(level), new Vec3(2.5, 1.0, 3.5));
        ObserverOrb orb = spawn(helper, ModEntities.OBSERVER_ORB.get().create(level), new Vec3(1.5, 2.0, 1.5));
        LogGhost ghost = spawn(helper, ModEntities.LOG_GHOST.get().create(level), new Vec3(1.5, 1.0, 5.5));
        chief.setVariant(AmemaruMod.id("warden_supervisor"));
        fused.setVariant(AmemaruMod.id("fused_chimera"));
        helper.runAfterDelay(2, () -> {
            EnemyDef def = warden.def();
            check(helper, def != null && def.floor() == 13, "警備機兵の定義がないか、13階ではありません");
            // 盾は前・核は背中（向きを南に固定して、前と後ろから比べる）
            warden.setYRot(0.0F);
            warden.yBodyRot = 0.0F;
            Vec3 at = warden.position();
            player.moveTo(at.x, at.y, at.z + 2.0, 0.0F, 0.0F);
            check(helper, Math.abs(warden.damageTakenMultiplier(player) - def.behavior("front_taken", 0.4)) < EPSILON, "警備機兵の盾の正面が硬くありません");
            player.moveTo(at.x, at.y, at.z - 2.0, 0.0F, 0.0F);
            check(helper, Math.abs(warden.damageTakenMultiplier(player) - def.behavior("back_taken", 1.5)) < EPSILON, "警備機兵の背中の核が弱くありません");
            // 警備統括機：応援を2体集め、倒れると応援が止まる
            check(helper, !warden.supervisor() && chief.supervisor() && chief.startSummon(), "警備統括機だけが、応援を集めるようになっていません");
            check(helper, chief.landSummon() == 2, "警備統括機が、応援の機兵を2体集めません");
            List<Warden> cast = level.getEntitiesOfClass(Warden.class, new AABB(chief.blockPosition()).inflate(6.0), w -> Warden.CAST.equals(w.variantId()));
            check(helper, cast.size() == 2, "応援の機兵が2体ではありません：" + cast.size());
            chief.die(level.damageSources().playerAttack(player));
            // 失敗作：白くちらつく間は手ごたえがない
            EnemyDef beast = chimera.def();
            check(helper, beast != null && !chimera.fused() && fused.fused(), "融けあった失敗作だけが、白い咆哮を持つようになっていません");
            chimera.testFlicker(true);
            check(helper, chimera.white() && chimera.boneToggles().getOrDefault("white", false)
                    && Math.abs(chimera.damageTakenMultiplier(player) - beast.behavior("flicker_taken", 0.3)) < EPSILON,
                    "白くちらつく失敗作の、受けるダメージが減らないか、白い殻が見えません");
            chimera.testFlicker(false);
            check(helper, !chimera.white() && Math.abs(chimera.damageTakenMultiplier(player) - 1.0) < EPSILON, "ちらつきが止んでも、手ごたえが戻りません");
            // 浮遊観測球：照らされた人は光り、まわりの敵が速くなる
            check(helper, orb.scan(player) && player.hasEffect(MobEffects.GLOWING) && warden.hasEffect(MobEffects.MOVEMENT_SPEED),
                    "浮遊観測球に照らされても、光らないか、まわりの敵が速くなりません");
            // ログゴースト：最後の言葉（決まった1つ）
            int line = ghost.line();
            check(helper, line >= 0 && line < LogGhost.LINES && line == ghost.line(), "ログゴーストの最後の言葉が決まりません");
        });
        helper.runAfterDelay(4, () -> {
            List<Warden> cast = level.getEntitiesOfClass(Warden.class, new AABB(chief.blockPosition()).inflate(8.0), w -> Warden.CAST.equals(w.variantId()));
            check(helper, cast.isEmpty(), "警備統括機が倒れても、応援の機兵が止まりません：" + cast.size());
            for (Entity e : List.of(warden, chief, chimera, fused, orb, ghost)) {
                e.discard();
            }
            helper.succeed();
        });
    }

    /**
     * ボス：技がそろう。第1段階はふつうに通る。区画の封鎖の間は光の殻でほとんど通らず、3つの鍵がそろうと止まって多く受ける。
     * 段階は70%（封鎖）・40%（全削除の秒読み。赤い目）。
     */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void archivistKeysAndStop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.ARCHIVIST.get());
        check(helper, def != null && def.floor() == 13 && def.pity() && !def.raid(), "記録管理機の定義がないか、13階のボスになっていません");
        for (String name : Archivist.SKILLS) {
            check(helper, def.skills().containsKey(name), "記録管理機の技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("volley") && def.skills().containsKey("nova"), "全員を狙う技の定義がありません");
        Archivist boss = spawn(helper, ModEntities.ARCHIVIST.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer player = fake(helper, "arc_boss");
        helper.runAfterDelay(2, () -> {
            check(helper, !boss.shielded() && Math.abs(boss.damageTakenMultiplier(player) - 1.0) < EPSILON
                    && boss.boneToggles().getOrDefault("eye_blue", false) && !boss.boneToggles().getOrDefault("shield", true),
                    "はじめから光の殻をまとっているか、青い目でありません");
            boss.testLock(false);
            EnemyDef.Skill lock = def.skill("lock", 0, 0, 0, 0);
            check(helper, boss.keysOut() && boss.shielded() && boss.boneToggles().getOrDefault("shield", false)
                    && Math.abs(boss.damageTakenMultiplier(player) - lock.param("shield_taken", 0.15)) < EPSILON,
                    "区画の封鎖で、光の殻をまとわないか、受けるダメージが減りません");
            check(helper, boss.testKeys() && boss.stopped() && !boss.keysOut() && !boss.shielded() && boss.stopsTotal() == 1
                    && boss.insertedTotal() == 3, "3つの鍵がそろっても、記録管理機が止まりません");
            check(helper, Math.abs(boss.damageTakenMultiplier(player) - lock.param("stop_taken", 1.6)) < EPSILON, "止まった記録管理機が、多く受けません");
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.69);
        });
        helper.runAfterDelay(4, () -> {
            check(helper, boss.phase() == 2 && boss.keysOut() && !boss.purging(), "HP69%で、第2段階の区画の封鎖が始まりません：" + boss.phase());
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.39);
        });
        helper.runAfterDelay(6, () -> {
            check(helper, boss.phase() == 3 && boss.keysOut() && boss.purging() && boss.boneToggles().getOrDefault("eye_red", false)
                    && !boss.boneToggles().getOrDefault("eye_blue", true), "HP39%で、全削除の秒読み（赤い目）になりません：" + boss.phase());
            check(helper, boss.testKeys() && boss.stopped() && boss.stopsTotal() == 2, "全削除の秒読みで、鍵がそろっても止まりません");
            boss.discard();
            helper.succeed();
        });
    }

    /** 物語・会話・クエスト・記録・素材・ブロック・曲。 */
    @GameTest(template = EMPTY)
    public static void floor13StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "avenue", "lecture", "plaza", "white", "front", "arena", "archive_plan", "archive_admin",
                "archive_ring", "first_kill")) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor13/" + id)) != null, "13階のストーリーイベント「" + id + "」がありません");
        }
        check(helper, DialogueDefs.get(AmemaruMod.id("ernesto/sync_plan")) != null, "13日目の会話「ernesto/sync_plan」がありません");
        check(helper, QuestDefs.get(AmemaruMod.id("city_records")) != null, "クエスト「研究都市の記録」がありません");
        for (String id : List.of("f13_sync_plan", "f13_admin_log", "f13_ring_memo")) {
            check(helper, RecordDefs.get(AmemaruMod.id(id)) != null && RecordDefs.get(AmemaruMod.id(id)).floor() == 13, "古代記録「" + id + "」がありません");
        }
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.archivist")), "記録管理機の曲がありません");
        for (String item : List.of("research_paper", "warden_plate", "chimera_hide", "ghost_ink", "lens_shard", "signal_crystal",
                "archive_core_shard", "record_fragment", "reconstruction_terminal")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(item)), "13階の品「" + item + "」がありません");
        }
        for (String egg : List.of("warden", "failed_chimera", "log_ghost", "observer_orb", "archivist")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(egg + "_spawn_egg")), egg + " のスポーンエッグがありません");
        }
        for (String block : List.of("record_fragment", "reconstruction_terminal")) {
            check(helper, ForgeRegistries.BLOCKS.containsKey(AmemaruMod.id(block)), "13階のブロック「" + block + "」がありません");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 13階のアクセサリー（12月1日）

    /**
     * 13階のアクセサリー：作る6つ（第3世代・台座布を使う。記録の留め具は留め具の枠）・名のある魔物のレアのお守り2つ（5%）・
     * 選ぶ宝箱（道具箱）と奥の宝箱に13階の品。
     */
    @GameTest(template = EMPTY)
    public static void floor13Accessories(GameTestHelper helper) {
        int floor13 = 0;
        for (net.minecraft.world.item.Item item : ForgeRegistries.ITEMS.getValues()) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = jp.amemaru.lostconnection.accessory.AccessoryDefs.get(item);
            if (def != null && def.floor() == 13) {
                floor13++;
            }
        }
        check(helper, floor13 == 10, "13階のアクセサリーが10（作る6つ・レアのお守り2つ・祈願の2つ）ではありません：" + floor13);
        jp.amemaru.lostconnection.accessory.AccessoryDef pass = accessory("supervisor_pass");
        check(helper, pass != null && pass.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && pass.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.KEY_CARRY
                                && Math.abs(e.percent() - 50.0) < EPSILON),
                "統括機の認証札の効き目が「認証鍵を運ぶときの足の重さ −50%」ではありません");
        check(helper, pass.effects().get(0).describe().getString().contains("認証鍵を運ぶときの足の重さ −50%"),
                "統括機の認証札の説明文がありません：" + pass.effects().get(0).describe().getString());
        jp.amemaru.lostconnection.accessory.AccessoryDef tag = accessory("cage_number_tag");
        check(helper, tag != null && tag.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && tag.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LOST_RESIST
                                && Math.abs(e.percent() - 25.0) < EPSILON),
                "檻の番号札の効き目が「ロスト耐性 +25%」ではありません");
        String[][] named = {{"warden_supervisor", "supervisor_pass"}, {"fused_chimera", "cage_number_tag"}};
        for (String[] pair : named) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(pair[0]));
            check(helper, def != null && def.rare().stream()
                            .anyMatch(r -> r.item().getPath().equals(pair[1]) && Math.abs(r.chance() - 5.0) < EPSILON),
                    pair[0] + "（名のある魔物）が、レアのお守り " + pair[1] + " を5%で落としません");
        }
        List<jp.amemaru.lostconnection.workshop.WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager()
                .getAllRecipesFor(jp.amemaru.lostconnection.workshop.ModRecipes.WORKSHOP_TYPE.get());
        String[] crafted = {"porcelain_battle_ring", "porcelain_wisdom_ring", "lens_necklace", "signal_bracelet", "index_card_charm",
                "record_clasp"};
        for (String name : crafted) {
            check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name)), name + " のレシピがありません");
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(name);
            check(helper, def != null && def.floor() == 13 && def.generation() == 3
                            && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNCOMMON,
                    name + " が、13階（第3世代）のアンコモンのアクセサリーではありません");
        }
        jp.amemaru.lostconnection.accessory.AccessoryDef clasp = accessory("record_clasp");
        check(helper, clasp != null && clasp.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CLASP,
                "記録の留め具が、留め具の枠のアクセサリーではありません");
        for (String table : new String[]{"chests/floor13_choice_tools", "chests/floor13_deep"}) {
            String text = resourceText(helper, AmemaruMod.id("loot_tables/" + table + ".json"));
            check(helper, text.contains("amemaru:lens_necklace") && text.contains("amemaru:record_clasp"),
                    table + " に13階のアクセサリーが入っていません");
        }
        helper.succeed();
    }

    /**
     * 統括機の認証札（認証鍵を運ぶときの足の重さ −50%）：ふだん鍵を運ぶ人は鈍足Ⅱ（carry_slow 1）だが、札をお守りの枠に付けると
     * 鈍足Ⅰになる。外すと、もとの重さに戻る。
     */
    @GameTest(template = EMPTY)
    public static void keyCarryCharm(GameTestHelper helper) {
        FakePlayer player = fake(helper, "keycarry");
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charm =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charm != null, "お守りの枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("supervisor_pass");
        check(helper, def != null, "統括機の認証札の定義がありません");
        try {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.keyCarry(player) < EPSILON, "何も付けていないのに、鍵が軽くなっています");
            check(helper, Archivist.carrySlowAmplifier(player, 1) == 1, "ふだんの鍵を運ぶ人が、鈍足Ⅱではありません："
                    + Archivist.carrySlowAmplifier(player, 1));
            ItemStack stack = new ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("supervisor_pass").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(13L), false, null, 1);
            charm.getStacks().setStackInSlot(0, stack);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.keyCarry(player) - 0.5) < EPSILON,
                    "統括機の認証札で、鍵を運ぶ足の重さが −50% になりません：" + jp.amemaru.lostconnection.equipment.GearEffects.keyCarry(player));
            check(helper, Archivist.carrySlowAmplifier(player, 1) == 0, "統括機の認証札を付けても、鍵を運ぶ人が鈍足Ⅰになりません："
                    + Archivist.carrySlowAmplifier(player, 1));
            check(helper, Archivist.carrySlowAmplifier(player, 0) == 0, "鈍足Ⅰの鍵が、札で軽くなりすぎています（半分の段は切り上げ）");
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            check(helper, Archivist.carrySlowAmplifier(player, 1) == 1, "札を外しても、鍵を運ぶ足が軽いままです");
        } finally {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 13階の祈願（12月1日）

    /**
     * 13階の祈願「記録庫の祈願」と祈願札。★5は索環の大魔導書（Lv58・ウィザード・いつも上限・本人専用・GeckoLib の魔導書）と
     * 固有スキル「全頁照合」（狙った地に4度ふりそそぐ光の札と照合の印）。★4は目録の指輪と保全の札。★3は13階の素材。
     */
    @GameTest(template = EMPTY)
    public static void floor13Wish(GameTestHelper helper) {
        jp.amemaru.lostconnection.gacha.GachaRules.Banner banner = jp.amemaru.lostconnection.gacha.GachaRules.current().bannerOfFloor(13);
        check(helper, banner != null && "archive".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_archive"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "13階の祈願（記録庫の祈願と祈願札）がありません");
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id("index_ring_tome")),
                "13階の祈願の★5が、索環の大魔導書ではありません");
        jp.amemaru.lostconnection.equipment.EquipmentDef weapon =
                jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("index_ring_tome"));
        check(helper, weapon != null && weapon.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNIQUE && weapon.fixed()
                        && weapon.binding() == jp.amemaru.lostconnection.equipment.EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 58 && weapon.jobs().contains(AmemaruMod.id("wizard")),
                "索環の大魔導書が、Lv58・ウィザードの、いつも上限・本人専用のユニーク武器ではありません");
        check(helper, weapon.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.EXTRA_DAMAGE)
                        && weapon.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.ALLY_POWER
                        && Math.abs(e.percent() - 3.0) < EPSILON),
                "索環の大魔導書の特殊効果が、追加ダメージと味方1人ごとの +3% ではありません");
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("index_ring_tome")) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                "索環の大魔導書が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        jp.amemaru.lostconnection.equipment.UniqueSkillDef skill =
                jp.amemaru.lostconnection.equipment.UniqueSkills.forItem(AmemaruMod.id("index_ring_tome"));
        check(helper, skill != null && "unique_index_rain".equals(skill.skill().fx())
                        && skill.skill().delivery().type() == jp.amemaru.lostconnection.job.def.DeliveryDef.Type.POINT
                        && skill.skill().effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.MARK),
                "索環の大魔導書の固有スキル「全頁照合」（狙った地・照合の印）がありません");
        int accessories = 0;
        for (jp.amemaru.lostconnection.gacha.GachaRules.Entry entry : banner.pool(4)) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == 13 && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.LEGENDARY,
                        entry.item() + " が、13階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "13階の祈願の★4のアクセサリーが2つ（目録の指輪と保全の札）ではありません：" + accessories);
        jp.amemaru.lostconnection.accessory.AccessoryDef charm = accessory("preservation_charm");
        check(helper, charm != null && charm.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.DAMAGE_REDUCTION
                                && Math.abs(e.percent() - 5.0) < EPSILON),
                "保全の札の効き目が「敵から受けるダメージ −5%」ではありません");
        check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id("research_paper"))),
                "13階の祈願の★3に、13階の素材（研究院の書きつけ）がありません");
        helper.succeed();
    }

    /**
     * 目録の指輪（指輪の枠）を着けると、記録の在りかが24ブロックのうちで光って見える（記録者の眼鏡の半分。両方なら遠いほう）。
     * 外すと戻る。
     */
    @GameTest(template = EMPTY)
    public static void catalogRingRecordSight(GameTestHelper helper) {
        FakePlayer player = fake(helper, "catalog");
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler rings =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.RING.curiosId());
        check(helper, rings != null, "指輪の枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("catalog_ring");
        check(helper, def != null, "目録の指輪の定義がありません");
        try {
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.recordSight(player) < EPSILON, "何も着けていないのに、記録の在りかが光ります");
            ItemStack stack = new ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("catalog_ring").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(13L), false, null, 1);
            rings.getStacks().setStackInSlot(0, stack);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.recordSight(player) - 24.0) < EPSILON,
                    "目録の指輪で、記録の在りかが24ブロックのうちで光りません：" + jp.amemaru.lostconnection.equipment.GearEffects.recordSight(player));
            check(helper, def.effects().get(0).describe().getString().contains("（24ブロックのうち）"),
                    "目録の指輪の説明文がありません：" + def.effects().get(0).describe().getString());
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.recordSight(player) < EPSILON, "目録の指輪を外しても、記録の在りかが光ります");
        } finally {
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
        }
        helper.succeed();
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
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f13:" + name).getBytes(StandardCharsets.UTF_8));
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
