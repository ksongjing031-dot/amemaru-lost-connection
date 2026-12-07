package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.finale.NullProjection;
import jp.amemaru.lostconnection.enemy.finale.WhiteColossus;
import jp.amemaru.lostconnection.enemy.finale.WhiteKin;
import jp.amemaru.lostconnection.enemy.finale.ZeroKin;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.finale.FinaleData;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import jp.amemaru.lostconnection.town.BattleRoster;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 20階「世界の中枢」と最終決戦の段階0〜1（12月7日。Phase 8 その19）：階の定義（四つの環の足場・コアの間・降り口・12の環の灯台・環の
 * ギミックの印・空と奈落）、区切りの決まり（4隊・2隊・1隊）、決戦の流れ（予告・出陣式・四つの環・区切り・時間切れ・白の侵攻へ・やめる）、
 * NULL の投影体（共有HPへの削り・環のギミックに要る数・膝をつかずにほどける・越えた環）、白の眷属（ひとりの者を狙う・白の殻・零の輪）、
 * 物語と品。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FinaleGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final int FLOOR = 20;

    private FinaleGameTests() {
    }

    /**
     * 20階の定義：第4章・世界の中枢。ボスの部屋はない（決戦は FinaleService）。四つの環（断絶・忘却・静寂・零化の順。投影体はそれぞれの環の
     * もの）は、コアの間から離れた区画にあり、着く所は足場の中・白の眷属の湧く所は奥の縁。12の環の灯台（灯っているのはコネリアだけ）。
     * 環のギミックの印は、それぞれの環の中。空は nexus、奈落あり。決戦の数（前半・後半10分・同時20分・2隊は30人まで・環ひとつ15%）。
     */
    @GameTest(template = EMPTY, batch = "finale_layout")
    public static void floor20Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.chapter() == 4 && "世界の中枢".equals(def.name()), "20階の定義がないか、第4章の世界の中枢ではありません");
        for (int n = 1; n <= 19; n++) {
            FloorDef other = FloorDefs.byNumber(n);
            check(helper, other != null && !def.contains(other.originVec()) && !other.contains(def.originVec()), n + "階と20階が重なっています");
        }
        check(helper, def.bossRoom() == null, "20階に、ボスの部屋があります（決戦は FinaleService が受けもつ）");
        FloorFeatures fx = def.features();
        FloorFeatures.Finale f = fx.finale();
        check(helper, f != null && f.rings().size() == 4, "20階の決戦の戦場（四つの環）がありません");
        List<String> ids = BattleRoster.GATES;
        List<String> projections = List.of("sever_projection", "oblivion_projection", "silence_projection", "zero_projection");
        List<String> marks = List.of("knots", "sigils", "bells", "pedestals");
        for (int k = 0; k < 4; k++) {
            FloorFeatures.Ring ring = f.rings().get(k);
            check(helper, ids.get(k).equals(ring.id()) && AmemaruMod.id(projections.get(k)).equals(ring.projection()) && marks.get(k).equals(ring.marks()),
                    "環 " + k + "（" + ring.id() + "）の投影体・印がおかしい");
            double fromCenter = Math.hypot(ring.center().x - f.center().x, ring.center().z - f.center().z);
            check(helper, ring.radius() >= 24 && fromCenter > f.radius() + ring.radius() + 40, ring.name() + "の足場が狭いか、コアの間に近すぎます");
            double arrive = Math.hypot(ring.arrive().pos().x - ring.center().x, ring.arrive().pos().z - ring.center().z);
            check(helper, arrive < ring.radius() - 3, ring.name() + "：着く所が足場の中にありません");
            check(helper, ring.spawns().size() >= 3, ring.name() + "：白の眷属の湧く所が少なすぎます");
            for (Vec3 sp : ring.spawns()) {
                double d = Math.hypot(sp.x - ring.center().x, sp.z - ring.center().z);
                check(helper, d < ring.radius() - 2 && d > ring.radius() * 0.5, ring.name() + "：白の眷属の湧く所が、奥の縁にありません");
            }
            for (BlockPos m : fx.bossMarks(ring.marks())) {
                check(helper, Math.hypot(m.getX() + 0.5 - ring.center().x, m.getZ() + 0.5 - ring.center().z) < ring.radius() - 2,
                        ring.name() + "のギミックの印が、足場の外にあります");
            }
            for (int j = 0; j < k; j++) {
                FloorFeatures.Ring other = f.rings().get(j);
                check(helper, Math.hypot(ring.center().x - other.center().x, ring.center().z - other.center().z) > ring.radius() * 2 + 60,
                        ring.name() + "と" + other.name() + "が近すぎます（1か所18人まで、離れた区画に）");
            }
        }
        check(helper, fx.bossMarks("knots").size() == 4 && fx.bossMarks("sigils").size() == 4 && fx.bossMarks("bells").size() == 4
                && fx.bossMarks("pedestals").size() == 2, "環のギミックの印（結び杭4・四色の印4・鳴らない鐘4・台2）がそろっていません");
        check(helper, f.beacons().size() == 12, "12の環の灯台がありません");
        long lit = f.beacons().stream().filter(FloorFeatures.Beacon::lit).count();
        check(helper, lit == 1 && f.beacons().get(f.coneliaBeacon()).lit() && "コネリア".equals(f.beacons().get(f.coneliaBeacon()).name()),
                "灯っている環の灯台が、コネリアのひとつだけではありません");
        check(helper, f.inHall(f.hall().pos()) && f.core().y > f.center().y + f.coreRadius() + 10 && f.coreRadius() >= 8,
                "コアの間の着く所か、リンク・コアの球の高さ・大きさがおかしい");
        check(helper, f.ringAt(f.rings().get(2).arrive().pos()) == f.rings().get(2) && f.ringAt(f.arrival().pos()) == null,
                "足場の見分け（どの環の上か）がおかしい");
        check(helper, f.halfSeconds() == 600 && f.allSeconds() == 1200 && f.twoTeamMax() == 30 && Math.abs(f.ringQuota() * 4 - 0.6) < 1.0E-6,
                "決戦の数（前半・後半10分・同時20分・2隊は30人まで・環ひとつ15%）が違います");
        check(helper, fx.environment() != null && "nexus".equals(fx.environment().sky()) && fx.abyssY() != FloorFeatures.NO_ABYSS,
                "20階の空が中枢の空でないか、奈落がありません");
        // 区切り：4隊は四つを同時に・2隊は前半（断絶・忘却）と後半（静寂・零化）・ひとりは順に
        check(helper, FinaleService.steps(4).size() == 1 && FinaleService.steps(4).get(0).equals(ids), "4隊の区切りが、四つを同時にではありません");
        check(helper, FinaleService.steps(2).equals(List.of(List.of("sever", "oblivion"), List.of("silence", "null"))),
                "2隊の区切りが、前半に断絶と忘却・後半に静寂と零化ではありません");
        check(helper, FinaleService.steps(1).size() == 4, "1隊の区切りが、四つを順にではありません");
        check(helper, "sever".equals(FinaleService.ringOf(2, 0, 0)) && "oblivion".equals(FinaleService.ringOf(2, 1, 0))
                && "silence".equals(FinaleService.ringOf(2, 0, 1)) && "null".equals(FinaleService.ringOf(2, 1, 1)),
                "2隊の環の受けもち（一の隊：断絶→静寂・二の隊：忘却→零化）が違います");
        for (int t = 0; t < 4; t++) {
            check(helper, ids.get(t).equals(FinaleService.ringOf(4, t, 0)) && ids.get(t).equals(FinaleService.ringOf(1, 0, t)), "隊 " + t + "の環が違います");
        }
        check(helper, FinaleService.stepSeconds(f, 4) == 1200 && FinaleService.stepSeconds(f, 2) == 600 && FinaleService.stepSeconds(f, 1) == 300,
                "区切りの秒が違います");
        helper.succeed();
    }

    /**
     * 物語と品：20階の場面（入ったとき・コアの間・四つの環・出陣式）。出陣式には、ガルドの号令（防衛隊を率いる・支援隊はリリアに続け）と
     * リンク・コアの声。エンディングと問いかけの言葉は、まだ出さない。敵の定義（白の眷属3つ・NULLの投影体4つ）と素材5つ・四つの環の曲・
     * 降り口の宝箱。
     */
    @GameTest(template = EMPTY, batch = "finale_layout")
    public static void floor20StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "core_hall", "ring_sever", "ring_oblivion", "ring_silence", "ring_null", "assembly")) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor20/" + id)) != null, "20階の場面 " + id + " がありません");
        }
        StoryEventDef assembly = StoryEventManager.get(FinaleService.ASSEMBLY_EVENT);
        StringBuilder text = new StringBuilder();
        int ticks = 0;
        for (StoryEventDef.Step step : assembly.steps()) {
            text.append(step.json());
            com.google.gson.JsonObject o = step.json();
            if (o.has("ticks") && (!o.has("wait") || o.get("wait").getAsBoolean())
                    && List.of("amemaru:subtitle", "amemaru:fade", "amemaru:wait", "amemaru:title").contains(o.get("type").getAsString())) {
                ticks += o.get("ticks").getAsInt();
            }
        }
        String all = text.toString();
        check(helper, all.contains("ガルド「――時間だ」") && all.contains("防衛隊は、俺とここに残る") && all.contains("支援隊は、リリアに続け")
                && all.contains("わたしのところまで、来てください"), "出陣式に、ガルドの号令とリンク・コアの声がそろっていません");
        check(helper, ticks < FinaleService.OPENING_TICKS, "出陣式の場面（" + ticks + " tick）が、転移までの時間より長い");
        for (String ng : List.of("おかえり", "ただいま", "NULLの心", "切り離された", "痛みを消せば", "見届けましょう", "役目は終わりました", "またね",
                "呼び声に、応えて", "三つ目の名前")) {
            check(helper, !all.contains(ng), "出陣式に、まだ出さない言葉「" + ng + "」があります");
        }
        for (String eid : List.of("white_kin", "zero_kin", "white_colossus", "sever_projection", "oblivion_projection", "silence_projection",
                "zero_projection")) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(eid));
            check(helper, def != null && def.floor() == FLOOR, "20階の敵 " + eid + " の定義がありません");
            if (eid.endsWith("_projection")) {
                check(helper, def.skills().keySet().containsAll(List.of("strike", "slash", "wave", "volley", "special", "bind", "gate")),
                        eid + "：投影体の技（ふつうの4つと、環の力の3つ）がそろっていません");
            }
        }
        for (String mid : List.of("unravelled_thread", "zero_mask_shard", "white_shell_shard", "core_mote", "projection_afterglow")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(mid)), "20階の素材 " + mid + " がありません");
        }
        // 四つの環の曲（投影体の戦い）
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.finale")), "四つの環の曲（music.boss.finale）が登録されていません");
        try (java.io.InputStream in = AmemaruMod.class.getResourceAsStream("/assets/amemaru/sounds/music/boss_finale.ogg")) {
            check(helper, in != null && in.read() >= 0, "四つの環の曲の Ogg が Mod に入っていません");
        } catch (java.io.IOException e) {
            throw new GameTestAssertException("四つの環の曲の Ogg が読めません：" + e.getMessage());
        }
        // 降り口の宝箱（守り手なし）
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.extras().chests().stream().anyMatch(c -> c.guardian().isEmpty()), "20階の降り口に、守り手のいない宝箱がありません");
        helper.succeed();
    }

    /**
     * 決戦の流れ：予告（出陣式まで）・出陣式（場面のあとに四つの環）・四つの環（隊を分け、環ごとの受けもちを決め、共有HPは受けもちの
     * 合計 ÷ 60%。はじめの区切りの環だけが開く）・環を越える（区切りの環がみな越えられると、ひと息おいて次の区切り）・時間切れの環は閉じる・
     * 最後の区切りのあと白の侵攻へ（物語の印）・やめるとはじめから。本隊の人がいない自動テストでは1隊（四つを順に）。
     */
    @GameTest(template = EMPTY, batch = "finale_flow", timeoutTicks = 400)
    public static void finaleFlow(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        check(helper, FinaleService.def() != null && FloorDefs.towerLevel(server) != null, "20階の決戦の定義か、塔のディメンションがありません");
        FinaleService.stop(server);
        FinaleData data = FinaleService.data(server);
        check(helper, data.stage() == FinaleService.Stage.IDLE && !FinaleService.running(server), "やめたあとなのに、決戦が動いています");
        check(helper, FinaleService.prepare(server, 30) && data.stage() == FinaleService.Stage.ASSEMBLY && FinaleService.running(server),
                "出陣式の予告を始められません");
        check(helper, !FinaleService.prepare(server, 30), "予告の最中に、もう一度予告を始められます");
        check(helper, FinaleService.start(server) && !FinaleService.start(server), "出陣式の場面を始められないか、二度始められます");
        check(helper, StoryState.get(server).has(FinaleService.STARTED), "出陣式を始めても、決戦が始まった物語の印が立ちません");
        check(helper, !FinaleService.ringActive(server, "sever"), "出陣式の間に、環が開いています");
        check(helper, FinaleService.beginRings(server) && data.stage() == FinaleService.Stage.RINGS, "四つの環を始められません");
        double sum = 0.0;
        for (String ring : BattleRoster.GATES) {
            check(helper, data.quota(ring) > 0.0 && data.dealt(ring) == 0.0, ring + "の環の受けもちがありません");
            sum += data.quota(ring);
        }
        check(helper, Math.abs(data.poolTotal() - sum / 0.6) < 1.0, "共有HPの全体が、受けもちの合計 ÷ 60% になっていません");
        check(helper, data.poolRatio() > 0.999, "はじめから共有HPが減っています");
        check(helper, FinaleService.ringActive(server, "sever") && !FinaleService.ringActive(server, "oblivion"),
                "本隊のいない（1隊の）決戦で、はじめの区切りが断絶の環だけではありません");
        check(helper, FinaleService.clearRing(server, "sever") && data.cleared("sever") && data.stepPause() > 0,
                "断絶の環を越えたことにしても、ひと息おいて次の区切りへ移りません");
        check(helper, Math.abs(data.poolRatio() - (1.0 - data.quota("sever") / data.poolTotal())) < 1.0E-6, "環を越えても、共有HPが受けもちのぶん減りません");
        check(helper, FinaleService.nextStep(server) && data.step() == 1 && FinaleService.ringActive(server, "oblivion")
                && !FinaleService.ringActive(server, "sever"), "次の区切り（忘却の環）へ移りません");
        // 時間切れ：越えていない環は閉じる（削られなかったぶんは、そのまま残る）
        check(helper, FinaleService.nextStep(server) && data.withdrawn("oblivion") && !data.cleared("oblivion"), "時間切れの忘却の環が閉じません");
        check(helper, FinaleService.nextStep(server) && FinaleService.nextStep(server), "最後の区切りまで進めません");
        check(helper, data.stage() == FinaleService.Stage.INVASION && StoryState.get(server).has(FinaleService.RINGS_DONE),
                "四つの環のあと、白の侵攻へ移らないか、物語の印が立ちません");
        check(helper, data.withdrawn("silence") && data.withdrawn("null") && data.clearedCount() == 1, "閉じた環・越えた環の数がおかしい");
        FinaleService.stop(server);
        check(helper, data.stage() == FinaleService.Stage.IDLE && !StoryState.get(server).has(FinaleService.STARTED)
                && !StoryState.get(server).has(FinaleService.RINGS_DONE), "やめても、はじめからになりません");
        helper.succeed();
    }

    /**
     * NULL の投影体：削ったぶんが共有HPから減る。環のギミックに要る数は、環にいる人が多いほど増える（ひとり1・6人まで2・12人から3・18人で4）。
     * HPが0になると膝をつかず、ほどけて倒れ、その環を越えたことになる。言葉のキーは環の言葉（門でなく）。
     */
    @GameTest(template = EMPTY, batch = "finale_boss", timeoutTicks = 200)
    public static void projectionSharedHp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Vec3 at = Vec3.atBottomCenterOf(base);
        NullProjection p = ModEntities.SEVER_PROJECTION.get().create(level);
        check(helper, p != null, "断絶の環の投影体を作れません");
        p.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        p.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null, null);
        p.setNoAi(true);
        level.addFreshEntity(p);
        // 定義（最大のHP）は、ふつうは初めての tick で当たる。ここで当てておく
        p.setHpMultiplier(1.0);
        List<Vec3> knots = List.of(at.add(6, 0, 0), at.add(-6, 0, 0), at.add(0, 0, 6), at.add(0, 0, -6));
        p.testChamber(at, 22.0, Map.of("knots", knots));
        List<ServerPlayer> crowd = new ArrayList<>();
        for (int i = 0; i < 18; i++) {
            crowd.add(fake(level, "proj_" + i, at.add(2 + i % 4, 0, 2 + i / 4)));
        }
        p.testTargets(crowd.subList(0, 1));
        check(helper, p.ringNeed() == 1, "ひとりなのに、結び杭に要る数が1ではありません");
        p.testTargets(crowd.subList(0, 6));
        check(helper, p.ringNeed() == 2, "6人のとき、結び杭に要る数が2ではありません");
        p.testTargets(crowd.subList(0, 12));
        check(helper, p.ringNeed() == 3, "12人のとき、結び杭に要る数が3ではありません");
        p.testTargets(crowd);
        check(helper, p.ringNeed() == 4, "18人のとき、結び杭に要る数が4ではありません");
        p.testTargets(crowd.subList(0, 2));
        check(helper, "sever".equals(p.ringId()) && "boss.amemaru.null_projection.".equals(p.messageKeyBase()), "投影体の環か、言葉のキーが違います");
        FinaleService.testRings(server, 2, p.getEnemyMaxHp());
        FinaleData data = FinaleService.data(server);
        double total = data.poolTotal();
        check(helper, Math.abs(total - p.getEnemyMaxHp() * 4 / 0.6) < 1.0, "共有HPの全体が、受けもちの合計 ÷ 60% になっていません");
        p.applyCustomDamage(p.getEnemyMaxHp() * 0.2);
        helper.runAfterDelay(12, () -> {
            check(helper, p.dealt() > 0.0 && Math.abs(data.dealt("sever") - p.dealt()) < 1.0, "投影体を削っても、共有HPに数えられません（投影体 "
                    + p.dealt() + "・共有HP " + data.dealt("sever") + "）");
            check(helper, data.poolRatio() < 1.0 && Math.abs(data.poolRatio() - (1.0 - data.dealt("sever") / total)) < 1.0E-6,
                    "共有HPの残りが、削ったぶん減っていません");
            p.setEnemyHp(0.0);
            p.die(level.damageSources().generic());
            check(helper, !p.fallen() && p.isDeadOrDying(), "投影体が、ほどけずに膝をつきました");
            check(helper, data.cleared("sever") && Math.abs(data.dealt("sever") - data.quota("sever")) < 1.0, "投影体がほどけても、断絶の環を越えたことになりません");
            FinaleService.stop(server);
            helper.succeed();
        });
    }

    /**
     * 決戦が出した投影体は、その環が開いていなければ（決戦が止まった・サーバーが止まって区切りが進んだ）、自分で消える。決戦の外で
     * 出した投影体（召喚の卵）は、残る。零化の環で確かめる（同じ組の投影体のテストでは、断絶と忘却の環だけが開いている）。
     */
    @GameTest(template = EMPTY, batch = "finale_boss", timeoutTicks = 200)
    public static void staleProjectionLeaves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Vec3 at = Vec3.atBottomCenterOf(base);
        NullProjection stale = ModEntities.ZERO_PROJECTION.get().create(level);
        NullProjection kept = ModEntities.ZERO_PROJECTION.get().create(level);
        check(helper, stale != null && kept != null, "零化の環の投影体を作れません");
        for (NullProjection p : List.of(stale, kept)) {
            p.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            p.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null, null);
            p.setNoAi(true);
        }
        stale.markFinale();
        level.addFreshEntity(stale);
        level.addFreshEntity(kept);
        check(helper, "null".equals(stale.ringId()) && stale.finale() && !kept.finale(), "零化の環の投影体の環か、決戦の印がおかしい");
        helper.runAfterDelay(30, () -> {
            check(helper, stale.isRemoved(), "環が開いていないのに、決戦が出した投影体が残っています");
            check(helper, !kept.isRemoved(), "決戦の外で出した投影体が、消えました");
            kept.discard();
            helper.succeed();
        });
    }

    /**
     * 白の眷属：ひとりの者を狙う（まわり6ブロックに仲間がいない人）。白の巨眷属の殻は、3人の別々の人に打たれると割れる（割れるまでは
     * 受けるダメージ0.3倍）。零の眷属の零の輪は、ふたりで受ければ分けて受け（「届かぬ手」にならない）、ひとりで受けると「届かぬ手」。
     */
    @GameTest(template = EMPTY, batch = "finale_kin", timeoutTicks = 200)
    public static void kinBehaviors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Vec3 at = Vec3.atBottomCenterOf(base);
        FakePlayer a = fake(level, "kin_a", at.add(2, 0, 0));
        FakePlayer b = fake(level, "kin_b", at.add(4, 0, 0));
        FakePlayer c = fake(level, "kin_c", at.add(3, 0, 2));
        FakePlayer far = fake(level, "kin_far", at.add(30, 0, 0));
        check(helper, !WhiteKin.alone(a, 6.0, List.of(a, b, c, far)) && WhiteKin.alone(far, 6.0, List.of(a, b, c, far)),
                "白の眷属の「ひとりの者」の見分けがおかしい");
        WhiteColossus colossus = ModEntities.WHITE_COLOSSUS.get().create(level);
        check(helper, colossus != null, "白の巨眷属を作れません");
        colossus.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        colossus.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null, null);
        level.addFreshEntity(colossus);
        check(helper, !colossus.broken() && Math.abs(colossus.damageTakenMultiplier(null) - 0.3) < 1.0E-6, "白の殻が、受けるダメージを減らしません");
        colossus.onDamagedBy(a, 10.0);
        colossus.onDamagedBy(b, 10.0);
        check(helper, !colossus.broken(), "ふたりで打っただけで、白の殻が割れました");
        colossus.onDamagedBy(c, 10.0);
        check(helper, colossus.broken() && Math.abs(colossus.damageTakenMultiplier(null) - 1.0) < 1.0E-6, "3人の別々の人に打たれても、白の殻が割れません");
        colossus.discard();
        ZeroKin zero = ModEntities.ZERO_KIN.get().create(level);
        check(helper, zero != null, "零の眷属を作れません");
        zero.moveTo(at.x, at.y + 2.0, at.z, 0.0F, 0.0F);
        zero.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null, null);
        level.addFreshEntity(zero);
        for (FakePlayer p : List.of(a, b, c)) {
            p.removeEffect(ModEffects.LOST_UNREACHED.get());
            p.setHealth(p.getMaxHealth());
        }
        // ふたりで受ける（a と b の間に輪）
        int inside = zero.landAt(level, at.add(3, 0, 0), List.of(a, b, far));
        check(helper, inside == 2 && !a.hasEffect(ModEffects.LOST_UNREACHED.get()) && !b.hasEffect(ModEffects.LOST_UNREACHED.get()),
                "ふたりで受けた零の輪で、「届かぬ手」になりました（輪の中 " + inside + " 人）");
        // ひとりで受ける
        int alone = zero.landAt(level, far.position(), List.of(a, b, far));
        check(helper, alone == 1 && far.hasEffect(ModEffects.LOST_UNREACHED.get()), "ひとりで受けた零の輪で、「届かぬ手」になりません");
        zero.discard();
        helper.succeed();
    }

    private static FakePlayer fake(ServerLevel level, String name, Vec3 at) {
        String full = "amf_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f20:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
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
