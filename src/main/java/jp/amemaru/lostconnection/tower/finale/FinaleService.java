package jp.amemaru.lostconnection.tower.finale;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.finale.NullBody;
import jp.amemaru.lostconnection.enemy.finale.NullProjection;
import jp.amemaru.lostconnection.raid.RaidDef;
import jp.amemaru.lostconnection.raid.RaidDefs;
import jp.amemaru.lostconnection.raid.TownRaidEvent;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.FinaleS2C;
import jp.amemaru.lostconnection.network.s2c.TravelFxS2C;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.town.BattleRoster;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 最終決戦（12月7日。20日目。Phase 0-A 17章・Phase 0-B 9章の {@code FinaleController}）【補完】。管理者が始め、段階を進める。
 *
 * <ol start="0">
 *   <li>出陣式（{@link Stage#ASSEMBLY}）：{@code finale prepare [分]} で、全員の画面に予告と残りの時間（決まりは30分）。時間になるか、
 *       {@code finale start} で、大結晶の前の出陣式（ガルドの号令とリンク・コアの声。{@code story_events/floor20/assembly}）。
 *       場面が終わると、本隊が20階の環の足場へ転移する</li>
 *   <li>四つの環（{@link Stage#RINGS}）：本隊を隊に分け（本隊が {@code two_team_max} 人までなら2隊・それより多ければ4隊・ひとりなら
 *       1隊）、環の足場で NULL の投影体（{@link NullProjection}）と戦う。2隊なら前半に断絶の環と忘却の環、後半に静寂の環と零化の環
 *       （{@code half_seconds} ずつ）。4隊なら四つを同時に（{@code all_seconds}）。ひとりなら四つを順に（前半・後半の半分ずつ）。
 *       投影体を削ったぶんは、すべて共有HPから減る（環ひとつで共有HPの {@code ring_quota}）。区切りの環がみな越えられたら、ひと息
 *       おいて次の区切りへ。時間切れの環の投影体は、削られなかったぶんを持って退く（決戦は失敗では終わらない）。環には白の眷属の
 *       波（{@code wave_seconds} 秒ごと）</li>
 *   <li>白の侵攻・問いかけ・最終断絶・結び（{@link Stage#INVASION} から先）は、次の組（その19の2）で作る。四つの環が終わると、本隊は
 *       コアの間へ転移し、段階は白の侵攻になる</li>
 * </ol>
 *
 * <p>役割（{@link BattleRoster}）：本隊と、役割を決めていない人が環へ行く。防衛隊と支援隊はコネリアに残る（その働きは20日目の街の組）。
 * 隊は、19日目に決めた四門の担当（{@code BattleRoster#gate}）から分ける（2隊なら、断絶と静寂の担当が一の隊・忘却と零化の担当が
 * 二の隊。人数の差が大きければ、ならす）。途中で入った本隊の人は、少ない隊へ入る。</p>
 *
 * <p>12月14日：2回目からの決戦（{@link FinaleRematch}。ガルドに話して始め、加わった人だけ）。知らせ・場面・できごとは
 * {@link FinaleRematch#announce}・{@link FinaleRematch#audience} を通し、2回目からの決戦なら加わった人だけへ送る。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class FinaleService {
    /** 20階。 */
    public static final int FLOOR = 20;
    /** 出陣式の場面の長さ（tick）。場面が終わってから転移する。 */
    public static final int OPENING_TICKS = 1400;
    /** 区切りの環がみな越えられてから、次の区切りへ移るまで（tick）。 */
    public static final int STEP_PAUSE_TICKS = 200;
    /** 出陣式の予告の、決まりの長さ（分）。 */
    public static final int DEFAULT_ASSEMBLY_MINUTES = 30;
    /** 決戦が始まったことの、サーバーの物語の印。 */
    public static final ResourceLocation STARTED = AmemaruMod.id("ch4/finale_started");
    /** 四つの環を終えたことの、サーバーの物語の印。 */
    public static final ResourceLocation RINGS_DONE = AmemaruMod.id("ch4/finale_rings_done");
    public static final ResourceLocation ASSEMBLY_EVENT = AmemaruMod.id("floor20/assembly");

    /** 決戦の段階（Phase 0-A 17章の進行の表）。 */
    public enum Stage {
        IDLE("idle"),
        /** 0 出陣式（予告の間と、大結晶の前の場面）。 */
        ASSEMBLY("assembly"),
        /** 1 四つの環。 */
        RINGS("rings"),
        /** 2 白の侵攻。 */
        INVASION("invasion"),
        /** 3 問いかけ。 */
        QUESTION("question"),
        /** 4 最終断絶。 */
        SEVERANCE("severance"),
        /** 5 結び。 */
        MUSUBI("musubi"),
        /** 終わった（エンディングへ）。 */
        ENDED("ended");

        private final String id;

        Stage(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Stage byId(String id) {
            for (Stage s : values()) {
                if (s.id.equals(id)) {
                    return s;
                }
            }
            return IDLE;
        }
    }

    /** 投影体（環ごと）。保存しない（サーバーが止まると消え、段階が続いていれば出し直す）。 */
    private static final Map<String, UUID> PROJECTIONS = new HashMap<>();
    /** 環ごとの白の眷属の波（保存しない）。 */
    private static final Map<String, List<UUID>> KIN = new HashMap<>();
    private static final Map<String, Long> NEXT_WAVE = new HashMap<>();

    // ---- 12月7日（その19の2）：段階2「白の侵攻」
    /** 段階2の場面（NULL がコアの間に降りる）。 */
    public static final ResourceLocation INVASION_EVENT = AmemaruMod.id("floor20/invasion");
    /** 段階2が始まったことの、サーバーの物語の印。 */
    public static final ResourceLocation INVASION_DONE = AmemaruMod.id("ch4/finale_invasion");
    /** 全断絶の出どころ（結び直すと、2人組の絆。{@link CutService}）。 */
    public static final String CUT_SOURCE = "finale";
    /** 零化の波が削れる、決戦のコネクション量の割合の上限。 */
    public static final double EROSION_MAX = 0.6;
    /** 1つの環に入れる本隊の人の数（Phase 0-A 17章「1環の上限は18人」）。 */
    public static final int RING_CAP = 18;
    /** 全断絶のあとの、2人組の絆の秒。 */
    public static final int BOND_SECONDS = 30;
    /** NULL（コアの間の体）。保存しない（いなければ出し直す）。 */
    @Nullable
    private static UUID body;

    static {
        CutService.listen(FinaleService::onRetied);
        TownRaidEvent.onFinish(FinaleService::onDefenseFinished);
    }

    private FinaleService() {
    }

    // ================================================================ 定義

    @Nullable
    public static FloorDef floorDef() {
        return FloorDefs.byNumber(FLOOR);
    }

    @Nullable
    public static FloorFeatures.Finale def() {
        FloorDef def = floorDef();
        return def == null ? null : def.features().finale();
    }

    @Nullable
    public static FloorFeatures.Ring ringDef(ServerLevel level, String id) {
        FloorFeatures.Finale f = def();
        return f == null ? null : f.ring(id);
    }

    /** 環の足場のまん中（世界の位置）。 */
    @Nullable
    public static Vec3 ringCenter(ServerLevel level, String id) {
        FloorDef def = floorDef();
        FloorFeatures.Ring ring = ringDef(level, id);
        return def == null || ring == null ? null : def.world(ring.center());
    }

    /** 区切り（いっしょに開く環）。隊の数で決まる。 */
    public static List<List<String>> steps(int mode) {
        return switch (mode) {
            case 4 -> List.of(BattleRoster.GATES);
            case 2 -> List.of(List.of("sever", "oblivion"), List.of("silence", "null"));
            default -> List.of(List.of("sever"), List.of("oblivion"), List.of("silence"), List.of("null"));
        };
    }

    /** その隊が、その区切りで戦う環。 */
    public static String ringOf(int mode, int team, int step) {
        List<List<String>> steps = steps(mode);
        List<String> rings = steps.get(Math.max(0, Math.min(steps.size() - 1, step)));
        if (mode == 4) {
            return BattleRoster.GATES.get(Math.max(0, Math.min(3, team)));
        }
        if (mode == 2) {
            return rings.get(Math.max(0, Math.min(1, team)));
        }
        return rings.get(0);
    }

    /** 区切りの秒。 */
    public static int stepSeconds(FloorFeatures.Finale f, int mode) {
        return switch (mode) {
            case 4 -> f.allSeconds();
            case 2 -> f.halfSeconds();
            default -> Math.max(30, f.halfSeconds() / 2);
        };
    }

    // ================================================================ いまの様子

    public static Stage stage(MinecraftServer server) {
        return FinaleData.get(server).stage();
    }

    public static boolean running(MinecraftServer server) {
        Stage s = stage(server);
        return s != Stage.IDLE && s != Stage.ENDED;
    }

    /** 今の区切りで、その環が開いているか（四つの環の段階で、越えても閉じてもいない）。 */
    public static boolean ringActive(MinecraftServer server, String ring) {
        FinaleData data = FinaleData.get(server);
        if (data.stage() != Stage.RINGS || data.mode == 0 || data.openingEnd > 0) {
            return false;
        }
        List<List<String>> steps = steps(data.mode);
        if (data.step < 0 || data.step >= steps.size()) {
            return false;
        }
        return steps.get(data.step).contains(ring) && !data.cleared(ring) && !data.withdrawn(ring);
    }

    /** 投影体が戦っているか（その環が開いている）。 */
    public static boolean ringFighting(ServerLevel level, String ring) {
        return ringActive(level.getServer(), ring);
    }

    /** 投影体が削られたぶんを知らせる（共有HP）。 */
    public static void reportDealt(ServerLevel level, String ring, double dealt) {
        FinaleData data = FinaleData.get(level.getServer());
        if (!data.quota.containsKey(ring)) {
            return;
        }
        double capped = Math.max(0.0, Math.min(data.quota(ring), dealt));
        if (capped > data.dealt(ring)) {
            data.dealt.put(ring, capped);
            data.setDirty();
        }
    }

    /** 投影体がほどけた（その環を越えた）。 */
    public static void onProjectionUnravelled(ServerLevel level, NullProjection projection) {
        MinecraftServer server = level.getServer();
        FinaleData data = FinaleData.get(server);
        String ring = projection.ringId();
        PROJECTIONS.remove(ring);
        if (data.stage() != Stage.RINGS || data.cleared(ring) || !data.quota.containsKey(ring)) {
            return;
        }
        data.dealt.put(ring, data.quota(ring));
        data.cleared.add(ring);
        data.setDirty();
        FloorFeatures.Finale f = def();
        FloorFeatures.Ring r = f == null ? null : f.ring(ring);
        String name = r == null ? ring : r.name();
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.ring_cleared", name,
                (int) Math.round((f == null ? 0.15 : f.ringQuota()) * 100.0)), AnnouncementS2C.Kind.BOSS);
        clearKin(level, ring);
        AmemaruMod.LOGGER.info("[amemaru] Finale: ring {} cleared (pool {}%)", ring, Math.round(data.poolRatio() * 100.0));
        checkStepDone(server);
    }

    // ================================================================ 段階を進める

    /** 出陣式の予告を始める（{@code minutes} が 0 なら、すぐ出陣式の場面）。始められなければ false。 */
    public static boolean prepare(MinecraftServer server, int minutes) {
        FinaleData data = FinaleData.get(server);
        if (def() == null || data.stage() != Stage.IDLE && data.stage() != Stage.ENDED) {
            return false;
        }
        if (data.stage() == Stage.ENDED) {
            data.reset();
        }
        long now = server.overworld().getGameTime();
        data.assemblyEnd = now + Math.max(0, minutes) * 1200L;
        data.openingEnd = 0L;
        data.setStage(Stage.ASSEMBLY, now, data.assemblyEnd);
        if (minutes <= 0) {
            return start(server);
        }
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.prepare", minutes), AnnouncementS2C.Kind.SCHEDULE);
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.MASTER, 1.0F, 0.7F);
        }
        AmemaruMod.LOGGER.info("[amemaru] Finale: assembly announced ({} min)", minutes);
        syncAll(server);
        return true;
    }

    /** 出陣式の場面を流す（終わると、四つの環が始まる）。予告の間でなくても始められる。始められなければ false。 */
    public static boolean start(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        Stage stage = data.stage();
        if (def() == null || stage != Stage.IDLE && stage != Stage.ASSEMBLY || data.openingEnd > 0) {
            return false;
        }
        // 12月14日：2回目からの決戦は、加わった人だけ。だれもいなければ取りやめ、いれば大結晶のまわりへ集めてから出陣式
        List<ServerPlayer> group = FinaleRematch.audience(server);
        if (data.rematch && group.isEmpty()) {
            FinaleRematch.abandon(server);
            return false;
        }
        long now = server.overworld().getGameTime();
        if (stage == Stage.IDLE) {
            data.setStage(Stage.ASSEMBLY, now, now + OPENING_TICKS);
        }
        data.assemblyEnd = now;
        data.openingEnd = now + OPENING_TICKS;
        data.stageEnd = data.openingEnd;
        data.setDirty();
        StoryState.get(server).add(STARTED);
        if (data.rematch) {
            FinaleRematch.gather(group);
            FinaleRematch.clearGathered();
            FinaleRematch.clearFloor(server);
        }
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.assembly"), AnnouncementS2C.Kind.STORY);
        StoryEventManager.adminTrigger(ASSEMBLY_EVENT, group, true);
        AmemaruMod.LOGGER.info("[amemaru] Finale: assembly scene");
        syncAll(server);
        return true;
    }

    /** 四つの環を始める（隊を分け、共有HPを決め、本隊を転移し、投影体を出す）。出陣式を飛ばして始めることもできる。 */
    public static boolean beginRings(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        FloorFeatures.Finale f = def();
        ServerLevel tower = FloorDefs.towerLevel(server);
        Stage stage = data.stage();
        if (f == null || tower == null || stage != Stage.IDLE && stage != Stage.ASSEMBLY) {
            return false;
        }
        long now = server.overworld().getGameTime();
        List<ServerPlayer> main = mainPlayers(server);
        if (data.rematch && main.isEmpty()) {
            FinaleRematch.abandon(server);
            return false;
        }
        StoryState.get(server).add(STARTED);
        int mode = main.size() > f.twoTeamMax() ? 4 : main.size() >= 2 ? 2 : 1;
        data.mode = mode;
        data.step = 0;
        data.stepPause = 0L;
        data.openingEnd = 0L;
        data.teams.clear();
        data.names.clear();
        data.reserves.clear();
        assignTeams(server, data, main, mode);
        capRings(data, mode);
        // 共有HP：環ごとの受けもち（投影体の最大のHP）は、その環で戦う隊の人数で決める
        data.quota.clear();
        data.dealt.clear();
        data.cleared.clear();
        data.withdrawn.clear();
        data.waves.clear();
        double sum = 0.0;
        for (FloorFeatures.Ring ring : f.rings()) {
            int people = teamSizeFor(data, ring.id());
            // 12月9日：ボス戦のかんたんモード（確かめ用）なら、投影体の受けもち（と NULL の共有HP）も 5%
            // 12月12日：ボスのHPの倍率（設定の bossHpMultiplier）も、受けもち（と NULL の共有HP）にかける
            double q = baseHp(ring) * f.scaling().hpMultiplier(f.hpPerExtraPlayer(), Math.max(1, people))
                    * jp.amemaru.lostconnection.tower.BossEasy.hp() * jp.amemaru.lostconnection.core.config.ServerConfig.BOSS_HP_MULTIPLIER.get();
            data.quota.put(ring.id(), q);
            data.dealt.put(ring.id(), 0.0);
            sum += q;
        }
        data.poolTotal = sum / Math.max(0.01, f.ringQuota() * f.rings().size());
        int seconds = stepSeconds(f, mode);
        data.stepEnd = now + seconds * 20L;
        data.setStage(Stage.RINGS, now, now + (long) seconds * 20L * steps(mode).size());
        data.assemblyEnd = 0L;
        for (ServerPlayer p : main) {
            data.fighters.add(p.getUUID());
        }
        data.setDirty();
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.rings_begin." + mode, seconds / 60),
                AnnouncementS2C.Kind.BOSS);
        startStep(server, tower, data, f);
        if (data.rematch) {
            // 12月14日：2回目からの決戦は、コネリアの防衛と補給をしない（街にいる、加わっていない人を巻きこまない）【補完】
            data.defenseDone = true;
            data.setDirty();
        } else {
            // 12月7日（その19の2）：コネリアでは白の軍勢の第1波（0-A 17章の進行の表）。防衛隊の「大結晶の防衛」と、支援隊の補給結晶・
            // 前線の補給箱
            startDefense(server);
            FinaleSupport.place(server);
        }
        AmemaruMod.LOGGER.info("[amemaru] Finale: rings begin ({} main, {} team(s), {} reserve(s), pool {})", main.size(), mode,
                data.reserves.size(), Math.round(data.poolTotal));
        syncAll(server);
        return true;
    }

    /**
     * 1つの環に入れるのは {@link #RING_CAP} 人まで（0-A 17章「1環の上限は18人」「61人以上は4隊で1環18人まで」）。あふれた人は
     * 控え（コアの間で待ち、環の人が抜けると、空いた環へ入る）【補完】。
     */
    private static void capRings(FinaleData data, int mode) {
        int teams = mode == 4 ? 4 : mode == 2 ? 2 : 1;
        for (int t = 0; t < teams; t++) {
            List<UUID> members = new ArrayList<>();
            for (Map.Entry<UUID, Integer> e : data.teams.entrySet()) {
                if (e.getValue() == t) {
                    members.add(e.getKey());
                }
            }
            for (int i = RING_CAP; i < members.size(); i++) {
                data.teams.remove(members.get(i));
                data.reserves.add(members.get(i));
            }
        }
        data.setDirty();
    }

    /** 隊の、いまサーバーにいる人の数。 */
    private static int onlineIn(MinecraftServer server, FinaleData data, int team) {
        int n = 0;
        for (Map.Entry<UUID, Integer> e : data.teams.entrySet()) {
            if (e.getValue() == team && server.getPlayerList().getPlayer(e.getKey()) != null) {
                n++;
            }
        }
        return n;
    }

    /** コネリアの「大結晶の防衛」を始める（ほかの襲撃をしていれば、取りやめてから）。始められたら true。 */
    public static boolean startDefense(MinecraftServer server) {
        RaidDef defense = RaidDefs.finale();
        if (defense == null) {
            return false;
        }
        RaidDef now = TownRaidEvent.current();
        if (now != null && now.finale() != null) {
            return true;
        }
        if (now != null) {
            TownRaidEvent.cancel(server);
        }
        return TownRaidEvent.start(server, defense, 0, 0);
    }

    /** コネリアの「大結晶の防衛」をしているか。 */
    public static boolean defenseRunning() {
        RaidDef now = TownRaidEvent.current();
        return now != null && now.finale() != null;
    }

    /** 次の区切りへ（最後の区切りなら、四つの環を終える）。管理者の {@code finale next} からも。 */
    public static boolean nextStep(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        FloorFeatures.Finale f = def();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (data.stage() != Stage.RINGS || f == null || tower == null) {
            return false;
        }
        withdrawStep(server, tower, data);
        data.step++;
        data.stepPause = 0L;
        if (data.step >= steps(data.mode).size()) {
            endRings(server, tower, data, f);
            return true;
        }
        long now = server.overworld().getGameTime();
        data.stepEnd = now + stepSeconds(f, data.mode) * 20L;
        data.setDirty();
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.step", ringNames(f, steps(data.mode).get(data.step))),
                AnnouncementS2C.Kind.BOSS);
        startStep(server, tower, data, f);
        syncAll(server);
        return true;
    }

    /** 四つの環を終える：本隊をコアの間へ転移し、段階2「白の侵攻」へ。 */
    private static void endRings(MinecraftServer server, ServerLevel tower, FinaleData data, FloorFeatures.Finale f) {
        long now = server.overworld().getGameTime();
        data.setStage(Stage.INVASION, now, now + f.invasionSeconds() * 20L);
        StoryState.get(server).add(RINGS_DONE);
        int cleared = data.cleared.size();
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.rings_done", cleared,
                (int) Math.round(data.poolRatio() * 100.0)), AnnouncementS2C.Kind.BOSS);
        FloorDef def = floorDef();
        if (def != null) {
            for (ServerPlayer p : teamPlayers(server, data)) {
                send(p, tower, def.world(f.hall().pos()), f.hall().yaw());
            }
        }
        for (String ring : BattleRoster.GATES) {
            clearKin(tower, ring);
        }
        AmemaruMod.LOGGER.info("[amemaru] Finale: rings done ({} cleared, pool {}%)", cleared, Math.round(data.poolRatio() * 100.0));
        beginInvasion(server, tower, data, f);
        syncAll(server);
    }

    // ================================================================ 段階2「白の侵攻」（その19の2）

    /**
     * 段階2「白の侵攻」を始める（0-A 17章「NULLが『零化の波』で大結晶とサーバーのコネクション量を削りにくる。防衛隊と祈りの支援隊が
     * 守り、本隊は『全断絶』を耐える」）。コアの間に NULL が降り、コネリアには白の侵攻の波が来る。{@code invasion_seconds} 秒か、
     * 共有HPが {@code invasion_floor} まで減ると、段階3「問いかけ」へ。
     */
    private static void beginInvasion(MinecraftServer server, ServerLevel tower, FinaleData data, FloorFeatures.Finale f) {
        long now = server.overworld().getGameTime();
        if (data.stage() != Stage.INVASION) {
            // 12月10日（「ムービー中に攻撃される」）：降臨の場面の間は、NULL は場面を見ている人を打たないので、その分だけ段階を長くする
            data.setStage(Stage.INVASION, now, now + f.invasionSeconds() * 20L + FinaleQuestion.sceneTicks(INVASION_EVENT, 0));
        }
        StoryState.get(server).add(INVASION_DONE);
        // コネリアの防衛が、四つの環のあいだに破られていたら、やり直さない（大結晶は砕けたまま）
        if (!data.defenseDone) {
            startDefense(server);
            TownRaidEvent.startInvasion(server);
        }
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.invasion_begin", f.invasionSeconds() / 60),
                AnnouncementS2C.Kind.BOSS);
        List<ServerPlayer> hall = fieldPlayers(server, data);
        StoryEventManager.adminTrigger(INVASION_EVENT, hall, true);
        FloorDef def = floorDef();
        if (def != null) {
            ensureBody(tower, def, f, data);
        }
        AmemaruMod.LOGGER.info("[amemaru] Finale: invasion begins ({} in the hall, pool {}%)", hall.size(), Math.round(data.poolRatio() * 100.0));
    }

    /** 管理者：段階2「白の侵攻」を、すぐ始める（四つの環の最中なら、残りの環を閉じる）。始められたら true。 */
    public static boolean invasion(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        Stage stage = data.stage();
        if (stage == Stage.IDLE || stage == Stage.ASSEMBLY) {
            if (!beginRings(server)) {
                return false;
            }
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        FloorFeatures.Finale f = def();
        if (tower == null || f == null || data.stage() != Stage.RINGS) {
            return false;
        }
        while (data.stage() == Stage.RINGS) {
            if (!nextStep(server)) {
                return false;
            }
        }
        return data.stage() == Stage.INVASION;
    }

    private static void tickInvasion(MinecraftServer server, FinaleData data, long now) {
        FloorFeatures.Finale f = def();
        FloorDef def = floorDef();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (f == null || def == null || tower == null) {
            return;
        }
        if (now >= data.stageEnd || data.poolRatio() <= f.invasionFloor() + 1.0E-6) {
            beginQuestion(server);
            return;
        }
        if (!hallPlayers(tower).isEmpty()) {
            ensureBody(tower, def, f, data);
        }
    }

    /** コアの間に人がいれば、NULL を出しておく（段階3〜5。区画が閉じて消えていたら出し直す）。 */
    private static void keepBody(MinecraftServer server, FinaleData data) {
        FloorFeatures.Finale f = def();
        FloorDef def = floorDef();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (f != null && def != null && tower != null && !hallPlayers(tower).isEmpty()) {
            ensureBody(tower, def, f, data);
        }
    }

    /**
     * 段階3「問いかけ」へ（0-A 17章「戦闘が止まり、NULLが全員に問う」）。コネリアの防衛を終え（守りきった）、白の軍勢と白の眷属は
     * 消え、全断絶はほどけ、NULL は動きを止める。問いかけそのもの（答えの画面・答えの光・NULL の返答・決戦の加護）は、
     * 次の組（その19の2の2）。始められたら true。
     */
    public static boolean beginQuestion(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        if (data.stage() != Stage.INVASION) {
            return false;
        }
        long now = server.overworld().getGameTime();
        data.setStage(Stage.QUESTION, now, 0L);
        if (defenseRunning()) {
            TownRaidEvent.finishNow(server, true);
        }
        clearFinaleCuts(server);
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            NullBody b = body(tower);
            if (b != null) {
                b.setQuiet(true);
            }
            for (String ring : BattleRoster.GATES) {
                clearKin(tower, ring);
            }
        }
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.question_hush"), AnnouncementS2C.Kind.STORY);
        AmemaruMod.LOGGER.info("[amemaru] Finale: battle stops for the question (pool {}%, erosion {}%, crystal {})",
                Math.round(data.poolRatio() * 100.0), Math.round(data.erosion * 100.0), data.crystalBroken ? "broken" : "held");
        // 12月7日（その19の2の2）：問い・答え・NULL の返答・決戦の加護・対話（FinaleQuestion）
        FinaleQuestion.begin(server, data, now);
        syncAll(server);
        return true;
    }

    /** NULL（コアの間の体）。いなければ null。 */
    @Nullable
    public static NullBody body(ServerLevel tower) {
        return body != null && tower.getEntity(body) instanceof NullBody b && b.isAlive() && !b.isRemoved() ? b : null;
    }

    /** NULL を出す（区画が動いていて、まだいなければ。前の NULL が残っていれば、消してから）。 */
    @Nullable
    private static NullBody ensureBody(ServerLevel tower, FloorDef def, FloorFeatures.Finale f, FinaleData data) {
        NullBody b = body(tower);
        if (b != null) {
            return b;
        }
        Vec3 at = def.world(f.center()).add(0.0, NullBody.HOVER, 0.0);
        if (!tower.isPositionEntityTicking(BlockPos.containing(at))) {
            return null;
        }
        for (NullBody old : tower.getEntitiesOfClass(NullBody.class, new AABB(at, at).inflate(f.radius() + 8.0, 24.0, f.radius() + 8.0))) {
            old.discard();
        }
        NullBody nb = ModEntities.NULL_BODY.get().create(tower);
        if (nb == null) {
            return null;
        }
        Vec3 face = def.world(f.hall().pos());
        float yaw = (float) (Math.toDegrees(Math.atan2(face.z - at.z, face.x - at.x)) - 90.0);
        nb.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        nb.setYHeadRot(yaw);
        nb.setHome(BlockPos.containing(at));
        nb.markFinale();
        nb.finalizeSpawn(tower, tower.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
        tower.addFreshEntity(nb);
        EnemyDef bodyDef = EnemyDefs.get(AmemaruMod.id("null_body"));
        if (bodyDef != null && data.poolTotal > 0.0) {
            nb.setHpMultiplier(data.poolTotal / Math.max(1.0, bodyDef.hp()));
            nb.setEnemyHp(nb.getEnemyMaxHp() * data.poolRatio());
        }
        int people = Math.max(1, hallPlayers(tower).size());
        nb.setFightScaling(f.scaling().attackMultiplier(people) * jp.amemaru.lostconnection.tower.BossEasy.attack(),
                f.scaling().pace(people), 0);
        nb.armCooldowns();
        Stage stage = data.stage();
        if (stage != Stage.INVASION && stage != Stage.SEVERANCE) {
            nb.setQuiet(true);
        }
        if (stage == Stage.MUSUBI) {
            nb.setCoreShown(true);
        }
        body = nb.getUUID();
        tower.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 2.0, at.z, 200, 2.0, 3.0, 2.0, 0.08);
        tower.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 2.0, at.z, 300, 5.0, 4.0, 5.0, 0.02);
        tower.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3.0F, 0.6F);
        return nb;
    }

    /** コアの間の上の本隊（倒れている人・観戦の人・クリエイティブの人は入れない）。 */
    public static List<ServerPlayer> hallPlayers(ServerLevel tower) {
        FloorDef def = floorDef();
        FloorFeatures.Finale f = def();
        List<ServerPlayer> out = new ArrayList<>();
        if (def == null || f == null) {
            return out;
        }
        for (ServerPlayer p : tower.players()) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && !BossRoom.isDown(p)
                    && f.inHall(p.position().subtract(def.originVec()))) {
                out.add(p);
            }
        }
        return out;
    }

    /** 本隊（隊の人と控え）の、いまサーバーにいる人。 */
    private static List<ServerPlayer> fieldPlayers(MinecraftServer server, FinaleData data) {
        List<ServerPlayer> out = teamPlayers(server, data);
        for (UUID id : data.reserves) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    /** NULL（コアの間の体）が戦っているか（段階2「白の侵攻」と段階4「最終断絶」）。 */
    public static boolean bodyFighting(ServerLevel level) {
        Stage s = stage(level.getServer());
        return s == Stage.INVASION || s == Stage.SEVERANCE;
    }

    /** 段階4「最終断絶」か（NULL は全断絶を使わない。最終断絶の波がする）。 */
    public static boolean severance(MinecraftServer server) {
        return stage(server) == Stage.SEVERANCE;
    }

    /** NULL（コアの間の体）が、いてよい段階か（段階2から、結びまで）。 */
    public static boolean bodyPresent(MinecraftServer server) {
        Stage s = stage(server);
        return s == Stage.INVASION || s == Stage.QUESTION || s == Stage.SEVERANCE || s == Stage.MUSUBI;
    }

    /** 共有HPの全体（決戦の前は 0）。 */
    public static double poolTotal(MinecraftServer server) {
        return FinaleData.get(server).poolTotal;
    }

    /** 共有HPの残りの割合（0〜1）。 */
    public static double poolRatio(MinecraftServer server) {
        return FinaleData.get(server).poolRatio();
    }

    /** NULL を削れる下限（共有HPの割合。段階2は {@code invasion_floor}・段階4と5は {@link FinaleSeverance#FLOOR}）。 */
    public static double bodyFloor(MinecraftServer server) {
        Stage s = stage(server);
        if (s == Stage.SEVERANCE || s == Stage.MUSUBI) {
            return FinaleSeverance.FLOOR;
        }
        FloorFeatures.Finale f = def();
        return f == null ? 0.2 : f.invasionFloor();
    }

    /** コアの間の半径。 */
    public static double hallRadius() {
        FloorFeatures.Finale f = def();
        return f == null ? 38.0 : f.radius();
    }

    /**
     * 零化の障壁が短くなる割合（0-A 13章「決戦の加護で、NULLの『零化の障壁』が短くなる」）。決戦の加護は段階3「問いかけ」で決まる
     * （{@link FinaleQuestion#blessing}）ので、段階2では 0。最大 {@link FinaleQuestion#BARRIER_MAX}。
     */
    public static double barrierShorten(MinecraftServer server) {
        double blessing = FinaleData.get(server).blessing;
        return blessing <= 0.0 ? 0.0 : FinaleQuestion.BARRIER_MAX * blessing;
    }

    /**
     * 決戦の加護で、受けるダメージが減る（0-A 13章「全員の被ダメージが最大15%減る」）。加護が決まってから（段階4・5）、決戦が終わるまで。
     * {@code CombatService} が、魔物からのダメージにかける。
     */
    public static double incomingMultiplier(ServerPlayer player) {
        FinaleData data = FinaleData.get(player.server);
        Stage s = data.stage();
        if (data.blessing <= 0.0 || s != Stage.SEVERANCE && s != Stage.MUSUBI || !FinaleRematch.inFinale(player)) {
            return 1.0;
        }
        return 1.0 - FinaleQuestion.GUARD_MAX * data.blessing;
    }

    /** NULL（コアの間の体）を削った（共有HPから減る。段階の下限より下には減らない）。 */
    public static void reportBodyDamage(ServerLevel level, double dealt) {
        FinaleData data = FinaleData.get(level.getServer());
        if (data.poolTotal <= 0.0 || dealt <= 0.0) {
            return;
        }
        double floor = bodyFloor(level.getServer());
        double room = Math.max(0.0, data.poolTotal * (1.0 - floor) - data.dealtTotal());
        double add = Math.min(room, dealt);
        if (add > 0.0) {
            data.bodyDealt += add;
            data.setDirty();
        }
    }

    /**
     * 零化の波が、大結晶へ届く（{@link NullBody} の零化の波のあと）。教会の祈りが防ぐ：祈る人が満ちる人数で、防ぐ割合が
     * {@code prayer.guard}（決まりは75%）。大結晶を削り（「大結晶の防衛」の耐久）、決戦のコネクション量を削る（段階3で決戦の加護に
     * 変わる量。{@link #EROSION_MAX} まで）。大結晶が砕けたあとは、波はそのまま決戦のコネクション量を削る（1.5倍）。
     */
    public static void zeroWave(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        RaidDef raid = RaidDefs.finale();
        RaidDef.Finale rf = raid == null ? null : raid.finale();
        int praying = TownRaidEvent.praying();
        double guard = rf == null ? 0.0 : rf.prayerGuard() * rf.prayer(praying);
        // 12月14日：2回目からの決戦は、コネリアの防衛をしない（街は襲われない）。祈りは満ちていたことにする（1回目の決戦で、街を
        // 守りきり、教会に祈りが満ちたときと同じ）【補完】
        if (data.rematch) {
            guard = rf == null ? 0.0 : rf.prayerGuard();
        }
        double crystal = (rf == null ? 140.0 : rf.zeroCrystal()) * (1.0 - guard);
        TownRaidEvent.zeroWave(server, crystal);
        double eroded = (rf == null ? 0.025 : rf.zeroErosion()) * (1.0 - guard) * (data.crystalBroken ? 1.5 : 1.0);
        data.erosion = Math.min(EROSION_MAX, data.erosion + eroded);
        data.zeroWaves++;
        data.guarded += guard;
        data.setDirty();
        Component line = data.rematch
                ? Component.translatable("finale.amemaru.rematch.zero_wave", (int) Math.round(guard * 100.0),
                (int) Math.round(data.erosion * 100.0)).withStyle(ChatFormatting.AQUA)
                : Component.translatable(guard > 0.0 ? "finale.amemaru.zero_wave_guarded" : "finale.amemaru.zero_wave", praying,
                (int) Math.round(guard * 100.0), (int) Math.round(data.erosion * 100.0)).withStyle(guard > 0.0 ? ChatFormatting.AQUA
                : ChatFormatting.GRAY);
        FinaleRematch.tell(server, line);
        TownRaidEvent.sayLine(guard > 0.0 ? "prayer" : "zero_wave");
        syncAll(server);
    }

    /** 「大結晶の防衛」が終わった（{@link TownRaidEvent}）。破られたら、大結晶が砕け、本隊の加護が弱まる。 */
    private static void onDefenseFinished(MinecraftServer server, RaidDef raid, boolean held) {
        if (raid.finale() == null) {
            return;
        }
        FinaleData data = FinaleData.get(server);
        data.defenseDone = true;
        if (!held && running(server)) {
            data.crystalBroken = true;
            FinaleRematch.announce(server, Component.translatable("finale.amemaru.crystal_broken"), AnnouncementS2C.Kind.BOSS);
        }
        data.setDirty();
        syncAll(server);
    }

    /** 結び直した（{@link CutService}）：全断絶のあとなら、2人組の絆と、結び直しの数（段階4でも数える）。 */
    private static void onRetied(ServerPlayer a, @Nullable ServerPlayer b, CutService.Cut cut) {
        if (!CUT_SOURCE.equals(cut.source())) {
            return;
        }
        int ticks = BOND_SECONDS * 20;
        a.addEffect(new MobEffectInstance(ModEffects.PAIR_BOND.get(), ticks, 0, false, true, true));
        if (b != null) {
            b.addEffect(new MobEffectInstance(ModEffects.PAIR_BOND.get(), ticks, 0, false, true, true));
        }
        FinaleData data = FinaleData.get(a.server);
        data.rebinds++;
        // 12月7日（その19の3の4）：結び直しの絆の相手と回数（ユニーク「零の欠片」）
        data.retieCounts.merge(a.getUUID(), 1, Integer::sum);
        if (b != null) {
            data.retieCounts.merge(b.getUUID(), 1, Integer::sum);
            data.retiePartners.computeIfAbsent(a.getUUID(), k -> new java.util.LinkedHashSet<>()).add(b.getUUID());
            data.retiePartners.computeIfAbsent(b.getUUID(), k -> new java.util.LinkedHashSet<>()).add(a.getUUID());
        }
        data.setDirty();
        a.serverLevel().sendParticles(ParticleTypes.END_ROD, a.getX(), a.getY() + 1.0, a.getZ(), 20, 0.5, 0.6, 0.5, 0.04);
        // 12月7日（その19の2の2）：段階4「最終断絶」では、結び直しが積み上がる（しきい値で NULL の核が現れる）
        FinaleSeverance.onRetied(a.server);
    }

    /** 決戦の全断絶を、ほどく（ほかの断ち切りはそのまま）。 */
    static void clearFinaleCuts(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            CutService.Cut cut = CutService.cutOf(p.getUUID());
            if (cut != null && CUT_SOURCE.equals(cut.source())) {
                CutService.uncut(p);
            }
        }
    }

    /** 環を越えたことにする（管理者：投影体を消し、受けもちを削りきったことにする）。 */
    public static boolean clearRing(MinecraftServer server, String ring) {
        FinaleData data = FinaleData.get(server);
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (data.stage() != Stage.RINGS || tower == null || !ringActive(server, ring)) {
            return false;
        }
        NullProjection p = projection(tower, ring);
        if (p != null) {
            p.setEnemyHp(0.0);
            p.die(tower.damageSources().generic());
            return true;
        }
        data.dealt.put(ring, data.quota(ring));
        data.cleared.add(ring);
        data.setDirty();
        checkStepDone(server);
        return true;
    }

    /** 決戦をやめて、はじめからにする（投影体・NULL・白の眷属を消し、コネリアの防衛を取りやめ、補給の箱をしまう）。 */
    public static void stop(MinecraftServer server) {
        // 12月14日：2回目からの決戦をやめたときは、1回目の決戦の物語の印を消さない（エピローグの会話と、次の呼びかけに使う）
        boolean rematch = FinaleData.get(server).rematch;
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            for (String ring : BattleRoster.GATES) {
                NullProjection p = projection(tower, ring);
                if (p != null) {
                    p.discard();
                }
                clearKin(tower, ring);
            }
            NullBody b = body(tower);
            if (b != null) {
                b.discard();
            }
        }
        if (defenseRunning()) {
            TownRaidEvent.cancel(server);
        }
        clearFinaleCuts(server);
        FinaleSupport.remove(server);
        PROJECTIONS.clear();
        KIN.clear();
        NEXT_WAVE.clear();
        body = null;
        FinaleData.get(server).reset();
        if (rematch) {
            // 1回目の決戦が終わったあとのまま（20階の空は生まれ変わったまま。また呼びかけられる）
            FinaleRematch.restoreAfterFirstRun(server);
            ModNetwork.sendToAll(new FinaleS2C(FinaleQuestion.event("question_close")));
            syncAll(server);
            return;
        }
        StoryState story = StoryState.get(server);
        story.remove(STARTED);
        story.remove(RINGS_DONE);
        story.remove(INVASION_DONE);
        story.remove(FinaleQuestion.QUESTION_DONE);
        story.remove(FinaleSeverance.SEVERANCE_DONE);
        story.remove(FinaleSeverance.MUSUBI_DONE);
        ModNetwork.sendToAll(new FinaleS2C(FinaleQuestion.event("question_close")));
        // コネリアの「大結晶の防衛」の物語の印も戻す（はじめからやり直す）
        RaidDef defense = RaidDefs.finale();
        if (defense != null) {
            for (ResourceLocation flag : new ResourceLocation[]{defense.flags().done(), defense.flags().held(), defense.flags().failed()}) {
                if (flag != null) {
                    story.remove(flag);
                }
            }
        }
        syncAll(server);
    }

    // ================================================================ 隊

    /**
     * 環へ行く人：本隊と、役割を決めていない人（観戦の人・クリエイティブの人は入れない）。12月14日：2回目からの決戦なら、加わった人
     * みな（役割は見ない）【補完】。
     */
    public static List<ServerPlayer> mainPlayers(MinecraftServer server) {
        BattleRoster roster = BattleRoster.get(server);
        boolean rematch = FinaleData.get(server).rematch;
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            if (p.isSpectator() || p.isCreative()) {
                continue;
            }
            BattleRoster.Role role = roster.role(p.getUUID());
            if (rematch || role == null || role == BattleRoster.Role.MAIN) {
                out.add(p);
            }
        }
        return out;
    }

    private static void assignTeams(MinecraftServer server, FinaleData data, List<ServerPlayer> main, int mode) {
        BattleRoster roster = BattleRoster.get(server);
        int teams = mode == 4 ? 4 : mode == 2 ? 2 : 1;
        List<List<ServerPlayer>> lists = new ArrayList<>();
        for (int i = 0; i < teams; i++) {
            lists.add(new ArrayList<>());
        }
        List<ServerPlayer> free = new ArrayList<>();
        for (ServerPlayer p : main) {
            String gate = roster.gate(p.getUUID());
            int g = BattleRoster.GATES.indexOf(gate);
            if (g < 0 || teams == 1) {
                if (teams == 1) {
                    lists.get(0).add(p);
                } else {
                    free.add(p);
                }
                continue;
            }
            // 2隊：断絶と静寂の担当が一の隊、忘却と零化の担当が二の隊
            int t = teams == 4 ? g : (g == 0 || g == 2 ? 0 : 1);
            lists.get(t).add(p);
        }
        for (ServerPlayer p : free) {
            lists.stream().min(Comparator.comparingInt(List::size)).ifPresent(l -> l.add(p));
        }
        // 人数の差が大きければ、ならす（多い隊の、あとから決めた人から）
        if (teams > 1) {
            for (int guard = 0; guard < 400; guard++) {
                List<ServerPlayer> big = lists.stream().max(Comparator.comparingInt(List::size)).orElse(null);
                List<ServerPlayer> small = lists.stream().min(Comparator.comparingInt(List::size)).orElse(null);
                if (big == null || small == null || big.size() - small.size() <= Math.max(1, main.size() / 6)) {
                    break;
                }
                small.add(big.remove(big.size() - 1));
            }
        }
        for (int t = 0; t < lists.size(); t++) {
            for (ServerPlayer p : lists.get(t)) {
                data.teams.put(p.getUUID(), t);
                data.names.put(p.getUUID(), p.getGameProfile().getName());
            }
        }
    }

    /** その環で戦う隊の人数。 */
    private static int teamSizeFor(FinaleData data, String ring) {
        int count = 0;
        List<List<String>> steps = steps(data.mode);
        for (int team : data.teams.values()) {
            for (int s = 0; s < steps.size(); s++) {
                if (ringOf(data.mode, team, s).equals(ring)) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    /** 隊に入っている、いまサーバーにいる人。 */
    private static List<ServerPlayer> teamPlayers(MinecraftServer server, FinaleData data) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : data.teams.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    /** その人の、今の区切りの環（隊に入っていなければ null）。 */
    @Nullable
    public static String currentRing(MinecraftServer server, UUID who) {
        FinaleData data = FinaleData.get(server);
        int team = data.teamOf(who);
        if (team < 0 || data.stage() != Stage.RINGS || data.mode == 0) {
            return null;
        }
        return ringOf(data.mode, team, data.step);
    }

    /** 途中で入った本隊の人を、少ない隊へ入れる（入れたら true）。 */
    public static boolean join(ServerPlayer player) {
        MinecraftServer server = player.server;
        FinaleData data = FinaleData.get(server);
        if (data.stage() != Stage.RINGS || data.teams.containsKey(player.getUUID()) || player.isSpectator()) {
            return false;
        }
        // 12月14日：2回目からの決戦は、加わった人だけ（役割は見ない）
        if (data.rematch && !data.participants.contains(player.getUUID())) {
            return false;
        }
        BattleRoster.Role role = BattleRoster.get(server).role(player.getUUID());
        if (!data.rematch && role != null && role != BattleRoster.Role.MAIN) {
            return false;
        }
        int teams = data.mode == 4 ? 4 : data.mode == 2 ? 2 : 1;
        int[] counts = new int[teams];
        for (int t : data.teams.values()) {
            if (t >= 0 && t < teams) {
                counts[t]++;
            }
        }
        int best = 0;
        for (int t = 1; t < teams; t++) {
            if (counts[t] < counts[best]) {
                best = t;
            }
        }
        if (counts[best] >= RING_CAP) {
            // どの環もいっぱい：控えとして、コアの間で待つ
            data.reserves.add(player.getUUID());
            data.names.put(player.getUUID(), player.getGameProfile().getName());
            data.fighters.add(player.getUUID());
            data.setDirty();
            return true;
        }
        data.teams.put(player.getUUID(), best);
        data.names.put(player.getUUID(), player.getGameProfile().getName());
        data.fighters.add(player.getUUID());
        data.setDirty();
        return true;
    }

    /** その人を、今の区切りの自分の環へ送る（管理者の {@code finale send}・途中で入った人）。送れたら true。 */
    public static boolean sendToRing(ServerPlayer player) {
        MinecraftServer server = player.server;
        String ring = currentRing(server, player.getUUID());
        FloorDef def = floorDef();
        FloorFeatures.Finale f = def();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (ring == null || def == null || f == null || tower == null) {
            return false;
        }
        FloorFeatures.Ring r = f.ring(ring);
        if (r == null) {
            return false;
        }
        send(player, tower, def.world(r.arrive().pos()), r.arrive().yaw());
        player.sendSystemMessage(Component.translatable("finale.amemaru.your_ring", r.name()).withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** その人を、コアの間へ送る（控え。12月14日：2回目からの決戦に、あとから加わった人で、環がいっぱいのとき）。送れたら true。 */
    public static boolean sendToHall(ServerPlayer player) {
        FloorDef def = floorDef();
        FloorFeatures.Finale f = def();
        ServerLevel tower = FloorDefs.towerLevel(player.server);
        if (def == null || f == null || tower == null) {
            return false;
        }
        send(player, tower, def.world(f.hall().pos()), f.hall().yaw());
        player.sendSystemMessage(Component.translatable("finale.amemaru.reserve").withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static void send(ServerPlayer player, ServerLevel tower, Vec3 at, float yaw) {
        if (player.level() == tower && player.position().distanceToSqr(at) < 4.0) {
            return;
        }
        TravelFxS2C.depart(player.serverLevel(), player.position());
        player.teleportTo(tower, at.x, at.y, at.z, yaw, 0.0F);
        player.fallDistance = 0.0F;
        TravelFxS2C.arrive(tower, at);
    }

    // ================================================================ 区切り（環を開く・閉じる）

    private static void startStep(MinecraftServer server, ServerLevel tower, FinaleData data, FloorFeatures.Finale f) {
        FloorDef def = floorDef();
        if (def == null) {
            return;
        }
        List<String> rings = steps(data.mode).get(data.step);
        long now = server.overworld().getGameTime();
        for (String ring : rings) {
            FloorFeatures.Ring r = f.ring(ring);
            if (r == null || data.cleared(ring)) {
                continue;
            }
            // 区画が動いていれば、すぐ出す（動いていなければ、人が着いて区画が動きだしたときに、毎 tick の見回りが出す）
            if (tower.isPositionEntityTicking(BlockPos.containing(def.world(r.center())))) {
                spawnProjection(tower, def, f, data, r);
            }
            NEXT_WAVE.put(ring, now + 200L);
        }
        // 控えは、コアの間で待つ
        for (UUID id : data.reserves) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                send(p, tower, def.world(f.hall().pos()), f.hall().yaw());
                p.sendSystemMessage(Component.translatable("finale.amemaru.reserve").withStyle(ChatFormatting.GOLD));
            }
        }
        // 本隊を、それぞれの環へ
        for (ServerPlayer p : teamPlayers(server, data)) {
            String ring = ringOf(data.mode, data.teamOf(p.getUUID()), data.step);
            FloorFeatures.Ring r = f.ring(ring);
            if (r == null) {
                continue;
            }
            send(p, tower, def.world(r.arrive().pos()), r.arrive().yaw());
            p.sendSystemMessage(Component.translatable("finale.amemaru.your_ring", r.name()).withStyle(ChatFormatting.GOLD));
        }
    }

    /** 今の区切りの環で、越えていない投影体を退かせる（時間切れ）。 */
    private static void withdrawStep(MinecraftServer server, ServerLevel tower, FinaleData data) {
        List<List<String>> steps = steps(data.mode);
        if (data.step < 0 || data.step >= steps.size()) {
            return;
        }
        for (String ring : steps.get(data.step)) {
            if (data.cleared(ring)) {
                continue;
            }
            NullProjection p = projection(tower, ring);
            if (p != null) {
                p.withdraw(tower);
            }
            PROJECTIONS.remove(ring);
            data.withdrawn.add(ring);
            clearKin(tower, ring);
        }
        data.setDirty();
    }

    /** 区切りの環がみな越えられたら、ひと息おいて次の区切りへ。 */
    private static void checkStepDone(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        if (data.stage() != Stage.RINGS || data.stepPause > 0) {
            return;
        }
        List<List<String>> steps = steps(data.mode);
        if (data.step < 0 || data.step >= steps.size()) {
            return;
        }
        for (String ring : steps.get(data.step)) {
            if (!data.cleared(ring)) {
                return;
            }
        }
        long now = server.overworld().getGameTime();
        data.stepPause = now + STEP_PAUSE_TICKS;
        data.setDirty();
        boolean last = data.step + 1 >= steps.size();
        FinaleRematch.announce(server, Component.translatable(last ? "finale.amemaru.step_done_last" : "finale.amemaru.step_done",
                STEP_PAUSE_TICKS / 20), AnnouncementS2C.Kind.BOSS);
    }

    private static double baseHp(FloorFeatures.Ring ring) {
        EnemyDef def = EnemyDefs.get(ring.projection());
        return def == null ? 90000.0 : def.hp();
    }

    @Nullable
    public static NullProjection projection(ServerLevel tower, String ring) {
        UUID id = PROJECTIONS.get(ring);
        if (id == null) {
            return null;
        }
        return tower.getEntity(id) instanceof NullProjection p && p.isAlive() && !p.isRemoved() ? p : null;
    }

    private static void spawnProjection(ServerLevel tower, FloorDef def, FloorFeatures.Finale f, FinaleData data, FloorFeatures.Ring ring) {
        if (projection(tower, ring.id()) != null) {
            return;
        }
        EntityType<?> type = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(ring.projection());
        if (type == null || !(type.create(tower) instanceof NullProjection p)) {
            AmemaruMod.LOGGER.warn("[amemaru] Finale: projection {} is not a NullProjection", ring.projection());
            return;
        }
        Vec3 at = def.world(ring.center());
        // 前に出した投影体が残っていれば（サーバーが止まった・区画が閉じていた）、消してから出し直す（削ったぶんは共有HPの記録にある）
        for (NullProjection old : tower.getEntitiesOfClass(NullProjection.class, new AABB(at, at).inflate(ring.radius() + 8.0, 16.0,
                ring.radius() + 8.0), e -> ring.id().equals(e.ringId()))) {
            old.discard();
        }
        Vec3 face = def.world(ring.arrive().pos());
        float yaw = (float) (Math.toDegrees(Math.atan2(face.z - at.z, face.x - at.x)) - 90.0);
        p.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        p.setYHeadRot(yaw);
        p.setHome(BlockPos.containing(at));
        p.markFinale();
        p.finalizeSpawn(tower, tower.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
        tower.addFreshEntity(p);
        double quota = data.quota(ring.id());
        double base = baseHp(ring);
        p.setHpMultiplier(quota / Math.max(1.0, base));
        p.setEnemyHp(Math.max(1.0, quota - data.dealt(ring.id())));
        int people = Math.max(1, teamSizeFor(data, ring.id()));
        p.setFightScaling(f.scaling().attackMultiplier(people) * jp.amemaru.lostconnection.tower.BossEasy.attack(),
                f.scaling().pace(people), 0);
        p.armCooldowns();
        PROJECTIONS.put(ring.id(), p.getUUID());
        tower.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 2.0, at.z, 120, 1.6, 2.4, 1.6, 0.06);
        tower.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 2.0, at.z, 200, 3.0, 3.0, 3.0, 0.02);
        tower.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0F, 1.6F);
    }

    // ================================================================ 白の眷属の波

    /** 環に、白の眷属の波を出す（管理者の {@code finale wave} からも）。出した数。 */
    public static int spawnWave(ServerLevel tower, String ringId) {
        FinaleData data = FinaleData.get(tower.getServer());
        FloorDef def = floorDef();
        FloorFeatures.Finale f = def();
        FloorFeatures.Ring ring = f == null ? null : f.ring(ringId);
        if (def == null || ring == null) {
            return 0;
        }
        List<UUID> alive = aliveKin(tower, ringId);
        int people = playersInRing(tower, def, ring).size();
        int wave = data.waves.getOrDefault(ringId, 0);
        int want = Math.max(f.waveMin(), Math.min(f.waveMax(), f.waveMin() + people / 3));
        int room = Math.max(0, f.waveCap() - alive.size());
        int count = Math.min(want, room);
        if (count <= 0) {
            return 0;
        }
        int zero = wave >= 1 ? Math.min(count, 1 + (people >= 8 ? 1 : 0)) : 0;
        int colossus = wave % 3 == 2 ? 1 : 0;
        Vec3 center = def.world(ring.center());
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            AmemaruMob mob = i < colossus ? ModEntities.WHITE_COLOSSUS.get().create(tower)
                    : i < colossus + zero ? ModEntities.ZERO_KIN.get().create(tower) : ModEntities.WHITE_KIN.get().create(tower);
            if (mob == null) {
                continue;
            }
            Vec3 at = def.world(ring.spawns().get((i + wave) % ring.spawns().size()))
                    .add((tower.random.nextDouble() - 0.5) * 2.0, 0.0, (tower.random.nextDouble() - 0.5) * 2.0);
            boolean flies = mob instanceof jp.amemaru.lostconnection.enemy.finale.ZeroKin;
            mob.moveTo(at.x, at.y + (flies ? 2.0 : 0.0), at.z, tower.random.nextFloat() * 360.0F, 0.0F);
            mob.setHome(BlockPos.containing(center));
            mob.setTransient(true);
            mob.finalizeSpawn(tower, tower.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
            tower.addFreshEntity(mob);
            ServerPlayer near = nearestIn(tower, def, ring, at);
            if (near != null) {
                mob.addThreat(near, 1.0);
                mob.setTarget(near);
            }
            alive.add(mob.getUUID());
            tower.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 1.0, at.z, 20, 0.4, 0.8, 0.4, 0.02);
            spawned++;
        }
        KIN.put(ringId, alive);
        data.waves.put(ringId, wave + 1);
        data.setDirty();
        tower.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.0F, 0.5F);
        for (ServerPlayer p : playersInRing(tower, def, ring)) {
            p.displayClientMessage(Component.translatable("finale.amemaru.wave", spawned).withStyle(ChatFormatting.YELLOW), true);
        }
        return spawned;
    }

    private static List<UUID> aliveKin(ServerLevel tower, String ring) {
        List<UUID> out = new ArrayList<>();
        for (UUID id : KIN.getOrDefault(ring, List.of())) {
            if (tower.getEntity(id) instanceof AmemaruMob m && m.isAlive() && !m.isRemoved()) {
                out.add(id);
            }
        }
        return out;
    }

    /** 環の白の眷属を消す（越えた・閉じた環）。 */
    private static void clearKin(ServerLevel tower, String ring) {
        for (UUID id : KIN.getOrDefault(ring, List.of())) {
            if (tower.getEntity(id) instanceof AmemaruMob m && m.isAlive()) {
                tower.sendParticles(ParticleTypes.WHITE_ASH, m.getX(), m.getY() + 0.8, m.getZ(), 16, 0.3, 0.5, 0.3, 0.02);
                m.discard();
            }
        }
        KIN.remove(ring);
        NEXT_WAVE.remove(ring);
    }

    /** 環の足場にいる人（倒れている人・観戦の人は入れない）。 */
    public static List<ServerPlayer> playersInRing(ServerLevel tower, FloorDef def, FloorFeatures.Ring ring) {
        List<ServerPlayer> out = new ArrayList<>();
        Vec3 c = def.world(ring.center());
        for (ServerPlayer p : tower.players()) {
            if (p.isAlive() && !p.isSpectator() && !BossRoom.isDown(p) && Math.hypot(p.getX() - c.x, p.getZ() - c.z) <= ring.radius() + 2.5
                    && Math.abs(p.getY() - c.y) < 12.0) {
                out.add(p);
            }
        }
        return out;
    }

    @Nullable
    private static ServerPlayer nearestIn(ServerLevel tower, FloorDef def, FloorFeatures.Ring ring, Vec3 at) {
        ServerPlayer best = null;
        double bestD = Double.MAX_VALUE;
        for (ServerPlayer p : playersInRing(tower, def, ring)) {
            double d = p.position().distanceToSqr(at);
            if (d < bestD) {
                best = p;
                bestD = d;
            }
        }
        return best;
    }

    // ================================================================ 毎 tick

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_TICK = Perf.key(FinaleService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        if (now % 5 != 2) {
            return;
        }
        FinaleData data = FinaleData.get(server);
        Stage stage = data.stage();
        // 12月7日（その19の3）：光の扉（触れた人にひとこと）
        EndingService.tickDoor(server, now);
        if (stage == Stage.IDLE || stage == Stage.ENDED) {
            // 12月7日（その19の3）：エンディング（再起動・帰還・コネリアの場面・光の扉）
            if (stage == Stage.ENDED) {
                EndingService.tick(server, data, now);
            }
            if (now % 100 == 2) {
                syncAll(server);
            }
            return;
        }
        // 12月14日：2回目からの決戦に加わっていない人が20階にいたら（入りなおした・ほかの道から来た）、塔の門へ（2秒ごと）
        boolean underway = stage != Stage.ASSEMBLY || data.openingEnd > 0L;
        if (data.rematch && underway && now % 40 == 2) {
            FinaleRematch.clearFloor(server);
        }
        if (stage == Stage.ASSEMBLY) {
            if (data.openingEnd > 0) {
                if (now >= data.openingEnd) {
                    beginRings(server);
                }
            } else if (data.assemblyEnd > 0 && now >= data.assemblyEnd) {
                start(server);
            } else if (data.assemblyEnd > 0) {
                long left = (data.assemblyEnd - now) / 20L;
                // 10分・5分・1分前に、もう一度知らせる（12月14日：予告を出したすぐあとは、くり返さない）
                if ((left == 600 || left == 300 || left == 60) && (data.assemblyEnd - now) % 20L < 5L && now - data.stageStart > 40L) {
                    FinaleRematch.announce(server, Component.translatable("finale.amemaru.prepare", left / 60),
                            AnnouncementS2C.Kind.SCHEDULE);
                    // 12月14日：2回目からの決戦なら、あと1分のときに、加わっていない人へもう一度だけ呼びかける
                    if (left == 60 && data.rematch) {
                        FinaleRematch.remindOthers(server);
                    }
                }
                // 12月14日：2回目からの決戦は、出陣の5秒前に、加わった人を大結晶のまわりへ集める（まわりが読みこまれてから出陣式）
                if (data.rematch && left == 5 && (data.assemblyEnd - now) % 20L < 5L) {
                    FinaleRematch.gather(FinaleRematch.audience(server));
                }
            }
        } else if (stage == Stage.RINGS) {
            tickRings(server, data, now);
        } else if (stage == Stage.INVASION) {
            tickInvasion(server, data, now);
        } else if (stage == Stage.QUESTION) {
            // 12月7日（その19の2の2）：段階3「問いかけ」と NULL との対話
            keepBody(server, data);
            FinaleQuestion.tick(server, data, now);
        } else if (stage == Stage.SEVERANCE) {
            keepBody(server, data);
            FinaleSeverance.tick(server, data, now);
        } else if (stage == Stage.MUSUBI) {
            keepBody(server, data);
            FinaleSeverance.tickMusubi(server, data, now);
        }
        if (now % 10 == 2) {
            syncAll(server);
        }
    }

    private static void tickRings(MinecraftServer server, FinaleData data, long now) {
        FloorFeatures.Finale f = def();
        FloorDef def = floorDef();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (f == null || def == null || tower == null) {
            return;
        }
        if (data.stepPause > 0 && now >= data.stepPause || data.stepPause == 0 && now >= data.stepEnd) {
            if (data.stepPause == 0) {
                FinaleRematch.announce(server, Component.translatable("finale.amemaru.step_timeout"), AnnouncementS2C.Kind.BOSS);
            }
            nextStep(server);
            return;
        }
        if (now % 100 == 2) {
            keepTeams(server, tower, def, f, data);
        }
        List<String> rings = steps(data.mode).get(Math.max(0, Math.min(steps(data.mode).size() - 1, data.step)));
        for (String id : rings) {
            FloorFeatures.Ring ring = f.ring(id);
            if (ring == null || data.cleared(id) || data.withdrawn(id)) {
                continue;
            }
            List<ServerPlayer> inside = playersInRing(tower, def, ring);
            // 投影体がいなければ（区画が閉じた・サーバーが止まった）、人がいるときに出し直す（削ったぶんはそのまま）
            if (projection(tower, id) == null && !inside.isEmpty()
                    && tower.isPositionEntityTicking(BlockPos.containing(def.world(ring.center())))) {
                spawnProjection(tower, def, f, data, ring);
            }
            if (!inside.isEmpty() && data.stepPause == 0 && now >= NEXT_WAVE.getOrDefault(id, now + 200L)) {
                NEXT_WAVE.put(id, now + f.waveSeconds() * 20L);
                spawnWave(tower, id);
            }
        }
    }

    /**
     * 隊を見直す（5秒ごと）：役割を本隊からほかへ変えた人は隊から外れ（0-A 17章「倒れた本隊の人が支援隊へ移る」）、役割を本隊に
     * 変えた人は少ない隊へ入る。控えは、環の人が抜けて空いた隊へ入り、その環へ送られる（1環18人まで）。
     */
    private static void keepTeams(MinecraftServer server, ServerLevel tower, FloorDef def, FloorFeatures.Finale f, FinaleData data) {
        BattleRoster roster = BattleRoster.get(server);
        boolean changed = false;
        for (UUID id : List.copyOf(data.teams.keySet())) {
            BattleRoster.Role role = roster.role(id);
            // 12月14日：2回目からの決戦は、役割を見ない（加わった人はみな本隊）
            if (!data.rematch && role != null && role != BattleRoster.Role.MAIN) {
                data.teams.remove(id);
                changed = true;
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null) {
                    p.sendSystemMessage(Component.translatable("finale.amemaru.left_team").withStyle(ChatFormatting.GRAY));
                }
            }
        }
        data.reserves.removeIf(id -> {
            BattleRoster.Role role = roster.role(id);
            return !data.rematch && role != null && role != BattleRoster.Role.MAIN;
        });
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            if ((data.rematch || roster.role(p.getUUID()) == BattleRoster.Role.MAIN) && !data.teams.containsKey(p.getUUID())
                    && !data.reserves.contains(p.getUUID()) && !p.isSpectator() && !p.isCreative() && join(p)) {
                p.sendSystemMessage(Component.translatable("finale.amemaru.joined").withStyle(ChatFormatting.GOLD));
                changed = true;
            }
        }
        // 控えを、空いた隊へ
        int teams = data.mode == 4 ? 4 : data.mode == 2 ? 2 : 1;
        for (UUID id : List.copyOf(data.reserves)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) {
                continue;
            }
            for (int t = 0; t < teams; t++) {
                if (onlineIn(server, data, t) < RING_CAP) {
                    data.reserves.remove(id);
                    data.teams.put(id, t);
                    data.names.put(id, p.getGameProfile().getName());
                    sendToRing(p);
                    changed = true;
                    break;
                }
            }
        }
        if (changed) {
            data.setDirty();
            syncAll(server);
        }
    }

    // ================================================================ 同期

    public static void syncAll(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ModNetwork.sendTo(p, new FinaleS2C(snapshot(server, p)));
        }
    }

    /** 画面に出すようす（段階・残りの秒・共有HP・環ごと・自分の環）。 */
    public static CompoundTag snapshot(MinecraftServer server, ServerPlayer player) {
        FinaleData data = FinaleData.get(server);
        FloorFeatures.Finale f = def();
        CompoundTag tag = new CompoundTag();
        Stage stage = data.stage();
        long now = server.overworld().getGameTime();
        tag.putString("stage", stage.id());
        tag.putBoolean("opening", data.openingEnd > 0);
        long end = stage == Stage.ASSEMBLY ? (data.openingEnd > 0 ? data.openingEnd : data.assemblyEnd)
                : stage == Stage.RINGS ? (data.stepPause > 0 ? data.stepPause : data.stepEnd) : data.stageEnd;
        tag.putInt("seconds", end > now ? (int) ((end - now + 19) / 20) : 0);
        tag.putFloat("pool", (float) data.poolRatio());
        tag.putInt("mode", data.mode);
        tag.putInt("step", data.step);
        tag.putInt("steps", data.mode == 0 ? 0 : steps(data.mode).size());
        tag.putBoolean("pause", data.stepPause > 0);
        String mine = currentRing(server, player.getUUID());
        tag.putString("mine", mine == null ? "" : mine);
        BattleRoster.Role role = BattleRoster.get(server).role(player.getUUID());
        tag.putString("role", role == null ? "" : role.id());
        ListTag rings = new ListTag();
        if (f != null) {
            ServerLevel tower = FloorDefs.towerLevel(server);
            FloorDef def = floorDef();
            for (FloorFeatures.Ring r : f.rings()) {
                CompoundTag c = new CompoundTag();
                c.putString("id", r.id());
                c.putString("name", r.name());
                boolean active = ringActive(server, r.id());
                c.putByte("state", (byte) (data.cleared(r.id()) ? 2 : data.withdrawn(r.id()) ? 3 : active ? 1 : 0));
                double q = data.quota(r.id());
                c.putFloat("ratio", q <= 0.0 ? 1.0F : (float) Math.max(0.0, Math.min(1.0, (q - data.dealt(r.id())) / q)));
                c.putInt("people", tower == null || def == null || !active ? 0 : playersInRing(tower, def, r).size());
                rings.add(c);
            }
            if (def != null) {
                // リンク・コアの球（世界の位置。クライアントが描く）
                Vec3 core = def.world(f.core());
                tag.putDouble("cx", core.x);
                tag.putDouble("cy", core.y);
                tag.putDouble("cz", core.z);
                tag.putDouble("cr", f.coreRadius());
                tag.putInt("lit", 1);
            }
        }
        tag.put("rings", rings);
        // 12月7日（その19の2）：段階2「白の侵攻」とコネリアの防衛・支援
        tag.putBoolean("reserve", data.reserves.contains(player.getUUID()));
        tag.putFloat("floor", (float) (f == null ? 0.2 : f.invasionFloor()));
        tag.putBoolean("defense", defenseRunning());
        tag.putFloat("crystal", (float) (defenseRunning() ? Math.max(0.0, TownRaidEvent.crystalRatio()) : data.crystalBroken ? 0.0 : 1.0));
        tag.putBoolean("crystalBroken", data.crystalBroken);
        tag.putInt("praying", TownRaidEvent.praying());
        RaidDef raid = RaidDefs.finale();
        tag.putInt("prayerFull", raid == null || raid.finale() == null ? 4 : raid.finale().prayerFull());
        tag.putFloat("erosion", (float) data.erosion);
        tag.putInt("supply", data.supplyCount());
        ServerLevel tower = FloorDefs.towerLevel(server);
        NullBody b = tower == null ? null : body(tower);
        tag.putInt("barrier", b != null && b.barrier() ? Math.max(1, b.statusSeconds()) : 0);
        // 12月7日（その19の2の2）：段階3〜5（答え・決戦の加護・最終断絶の結び直し・結び）
        tag.putInt("qstep", data.questionStep);
        tag.putInt("answer", data.answerOf(player.getUUID()));
        tag.putInt("answers", data.answers.size());
        int online = 0;
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            if (!p.isSpectator()) {
                online++;
            }
        }
        tag.putInt("online", online);
        tag.putInt("answerSeconds", stage == Stage.QUESTION && data.questionStep == 2 && data.questionNext > now
                ? (int) ((data.questionNext - now + 19) / 20) : 0);
        tag.putInt("reply", data.replyChoice);
        tag.putFloat("blessing", (float) data.blessing);
        tag.putInt("guard", (int) Math.round(FinaleQuestion.GUARD_MAX * Math.max(0.0, data.blessing) * 100.0));
        tag.putInt("sever", data.severRebinds);
        tag.putInt("severNeed", data.severThreshold);
        tag.putInt("mstep", data.musubiStep);
        tag.putBoolean("pressed", data.musubiPressers.contains(player.getUUID()));
        tag.putInt("lights", data.musubiPressers.size());
        // 12月7日（その19の3）：再起動したか・光の扉の場所
        EndingService.addSnapshot(server, data, tag);
        // 12月14日：2回目からの決戦に加わっていない人には、決戦の札と演出を出さない（20階の空は、1回目の決戦のあとのまま）
        tag.putBoolean("rematch", data.rematch);
        if (data.rematch && running(server) && !data.participants.contains(player.getUUID())) {
            tag.putString("stage", Stage.ENDED.id());
            tag.putBoolean("outsider", true);
        }
        return tag;
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.server;
        if (stage(server) == Stage.RINGS && join(player)) {
            player.sendSystemMessage(Component.translatable("finale.amemaru.joined").withStyle(ChatFormatting.GOLD));
        }
        EndingService.onLoggedIn(player);
        ModNetwork.sendTo(player, new FinaleS2C(snapshot(server, player)));
    }

    // ================================================================ 奈落

    /**
     * 20階の奈落に落ちた人の戻る所：自分の環（四つの環の段階の本隊）。そうでなければ、落ちた所からいちばん近い足場（降り口・コアの間・
     * 環の足場）の着く所。20階でなければ null。
     */
    @Nullable
    public static FloorDef.Spot rescueSpot(ServerPlayer player, FloorDef def) {
        if (def.number() != FLOOR || def.features().finale() == null) {
            return null;
        }
        FloorFeatures.Finale f = def.features().finale();
        String mine = currentRing(player.server, player.getUUID());
        if (mine != null && f.ring(mine) != null) {
            return f.ring(mine).arrive();
        }
        List<FloorDef.Spot> spots = new ArrayList<>();
        spots.add(f.arrival());
        spots.add(f.hall());
        for (FloorFeatures.Ring r : f.rings()) {
            spots.add(r.arrive());
        }
        Vec3 local = player.position().subtract(def.originVec());
        FloorDef.Spot best = null;
        double bestD = Double.MAX_VALUE;
        for (FloorDef.Spot s : spots) {
            double d = Math.hypot(s.pos().x - local.x, s.pos().z - local.z);
            if (d < bestD) {
                best = s;
                bestD = d;
            }
        }
        return best;
    }

    // ================================================================ 管理者

    private static String ringNames(FloorFeatures.Finale f, List<String> ids) {
        List<String> names = new ArrayList<>();
        for (String id : ids) {
            FloorFeatures.Ring r = f.ring(id);
            names.add(r == null ? id : r.name());
        }
        return String.join("・", names);
    }

    /** 管理者の {@code finale status}。 */
    public static List<Component> describe(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        FloorFeatures.Finale f = def();
        List<Component> out = new ArrayList<>();
        long now = server.overworld().getGameTime();
        out.add(Component.translatable("commands.amemaru.finale.status.stage",
                Component.translatable("finale.amemaru.stage." + data.stage().id()), data.mode, data.step + 1,
                data.mode == 0 ? 0 : steps(data.mode).size()));
        long end = data.stage() == Stage.ASSEMBLY ? (data.openingEnd > 0 ? data.openingEnd : data.assemblyEnd)
                : data.stage() == Stage.RINGS ? (data.stepPause > 0 ? data.stepPause : data.stepEnd) : data.stageEnd;
        out.add(Component.translatable("commands.amemaru.finale.status.time", end > now ? (end - now) / 20 : 0,
                (int) Math.round(data.poolRatio() * 100.0), Math.round(data.poolTotal)));
        if (f != null) {
            for (FloorFeatures.Ring r : f.rings()) {
                double q = data.quota(r.id());
                out.add(Component.translatable("commands.amemaru.finale.status.ring", r.name(),
                        data.cleared(r.id()) ? "越えた" : data.withdrawn(r.id()) ? "閉じた" : ringActive(server, r.id()) ? "開いている" : "まだ",
                        Math.round(data.dealt(r.id())), Math.round(q), data.waves.getOrDefault(r.id(), 0)));
            }
        }
        Map<Integer, List<String>> byTeam = new LinkedHashMap<>();
        data.teams.forEach((id, t) -> byTeam.computeIfAbsent(t, k -> new ArrayList<>())
                .add(data.names.getOrDefault(id, id.toString().substring(0, 8))));
        byTeam.forEach((t, names) -> out.add(Component.translatable("commands.amemaru.finale.status.team", t + 1, names.size(),
                String.join("・", names.subList(0, Math.min(12, names.size()))))));
        // 12月7日（その19の2）：控え・NULL の体・コネリアの防衛・零化の波・補給
        if (!data.reserves.isEmpty()) {
            out.add(Component.translatable("commands.amemaru.finale.status.reserves", data.reserves.size()));
        }
        out.add(Component.translatable("commands.amemaru.finale.status.invasion", Math.round(data.bodyDealt),
                defenseRunning() ? Math.round(Math.max(0.0, TownRaidEvent.crystalRatio()) * 100.0) + "%" : data.crystalBroken ? "砕けた"
                        : data.defenseDone ? "守りきった" : "―", TownRaidEvent.praying(), data.zeroWaves,
                (int) Math.round(data.erosion * 100.0), data.rebinds, data.supplyCount()));
        // 12月7日（その19の2の2）：答え・決戦の加護・最終断絶・結び
        Stage stage = data.stage();
        if (stage == Stage.QUESTION || stage == Stage.SEVERANCE || stage == Stage.MUSUBI || stage == Stage.ENDED) {
            int[] counts = data.answerCounts();
            out.add(Component.translatable("commands.amemaru.finale.status.question", data.questionStep, data.answers.size(), counts[0],
                    counts[1], counts[2], counts[3], data.replyChoice < 0 ? "―" : String.valueOf(data.replyChoice + 1)));
            out.add(Component.translatable("commands.amemaru.finale.status.blessing", data.blessing < 0.0 ? "―"
                    : (int) Math.round(data.blessing * 100.0) + "%", data.blessingStage, data.blessingStars));
            out.add(Component.translatable("commands.amemaru.finale.status.severance", data.severRebinds, data.severThreshold, data.severPulses,
                    data.musubiStep, data.musubiAttempts, data.musubiPressers.size()));
        }
        // 12月7日（その19の3）：エンディング
        if (stage == Stage.ENDED || data.endingStep >= 0) {
            out.add(EndingService.describe(server, data));
        }
        // 12月14日：2回目からの決戦
        out.add(FinaleRematch.describe(server));
        return out;
    }

    /** 管理者・CIの写真：環の投影体に、すぐ技を出させる（{@code GateKeeper#forceSkill}。環が開いていて、足場に人がいるとき）。 */
    public static boolean forceSkill(MinecraftServer server, String ring, String skill) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        NullProjection p = tower == null ? null : projection(tower, ring);
        return p != null && p.forceSkill(skill);
    }

    /**
     * 管理者・CIの写真：NULL（コアの間の体）に、すぐ技を出させる（{@link NullBody#SKILLS}。段階2で、コアの間に人がいるとき）。
     * 零化の波だけは、コアの間に人がいなくても（ひとりで教会の祈りを確かめるとき）、波が大結晶へ届いたことにする。
     */
    /**
     * 管理者：共有HPの残りを、その割合にする（12月9日：NULL の後半〈50%から〉・終盤〈30%から〉の技を確かめる。NULL を削った量を
     * 変えて合わせる。今の段階の下限〈段階2は20%〉より下にはしない。四つの環で削った量より上にはできない）。NULL がいる段階だけ。
     */
    public static boolean setPool(MinecraftServer server, double ratio) {
        FinaleData data = FinaleData.get(server);
        if (data.poolTotal <= 0.0 || !bodyPresent(server)) {
            return false;
        }
        double want = Math.max(bodyFloor(server), Math.min(1.0, ratio));
        double rings = data.dealtTotal() - data.bodyDealt;
        data.bodyDealt = Math.max(0.0, data.poolTotal * (1.0 - want) - rings);
        data.setDirty();
        return true;
    }

    public static boolean forceBodySkill(MinecraftServer server, String skill) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        NullBody b = tower == null ? null : body(tower);
        if (b != null && b.forceSkill(skill)) {
            return true;
        }
        if ("zero_wave".equals(skill) && stage(server) == Stage.INVASION) {
            zeroWave(server);
            return true;
        }
        return false;
    }

    /** 管理者：その人の隊を決める（四つの環の段階で）。 */
    public static boolean setTeam(ServerPlayer player, int team) {
        FinaleData data = FinaleData.get(player.server);
        int teams = data.mode == 4 ? 4 : data.mode == 2 ? 2 : 1;
        if (data.stage() != Stage.RINGS || team < 0 || team >= teams) {
            return false;
        }
        data.teams.put(player.getUUID(), team);
        data.names.put(player.getUUID(), player.getGameProfile().getName());
        data.fighters.add(player.getUUID());
        data.setDirty();
        return true;
    }

    /**
     * 自動テスト：投影体も転移もなしに、段階1「四つの環」にする（隊の数 {@code mode}・環ごとの受けもち {@code quota}・はじめの区切り）。
     * 共有HPの全体は、ふつうと同じく受けもちの合計 ÷ 環の割合。
     */
    public static void testRings(MinecraftServer server, int mode, double quota) {
        FinaleData data = FinaleData.get(server);
        FloorFeatures.Finale f = def();
        long now = server.overworld().getGameTime();
        data.reset();
        data.mode = mode;
        data.step = 0;
        data.stepEnd = now + 20L * 3600L;
        for (String ring : BattleRoster.GATES) {
            data.quota.put(ring, quota);
            data.dealt.put(ring, 0.0);
        }
        data.poolTotal = quota * 4 / Math.max(0.01, (f == null ? 0.15 : f.ringQuota()) * 4);
        data.setStage(Stage.RINGS, now, data.stepEnd);
    }

    /**
     * 自動テスト：NULL も転移もなしに、段階2「白の侵攻」にする（共有HPの全体 {@code total}・四つの環で削った割合 {@code ringsDealt}）。
     * 段階の終わりは1時間後。
     */
    public static void testInvasion(MinecraftServer server, double total, double ringsDealt) {
        FinaleData data = FinaleData.get(server);
        long now = server.overworld().getGameTime();
        data.reset();
        data.mode = 1;
        data.poolTotal = total;
        data.quota.put("sever", total * ringsDealt);
        data.dealt.put("sever", total * ringsDealt);
        data.cleared.add("sever");
        data.setStage(Stage.INVASION, now, now + 20L * 3600L);
    }

    /** 自動テスト：決戦の流れの記録を、そのまま返す。 */
    public static FinaleData data(MinecraftServer server) {
        return FinaleData.get(server);
    }

    /** 環の足場の、いまの投影体と白の眷属を数える（自動テスト）。 */
    public static int kinCount(ServerLevel tower, String ring) {
        return aliveKin(tower, ring).size();
    }

    /** 自動テスト・CIの写真：区切りの終わりを、今から {@code seconds} 秒にする。 */
    public static void setStepSeconds(MinecraftServer server, int seconds) {
        FinaleData data = FinaleData.get(server);
        data.stepEnd = server.overworld().getGameTime() + Math.max(1, seconds) * 20L;
        data.setDirty();
    }

    /** 自動テスト：投影体がいない環の印（AABB の中の投影体を数える）。 */
    public static int projectionsNear(ServerLevel tower, Vec3 at, double r) {
        return tower.getEntitiesOfClass(NullProjection.class, new AABB(at, at).inflate(r)).size();
    }
}
