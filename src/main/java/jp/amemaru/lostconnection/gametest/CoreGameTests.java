package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.connection.ConnectionActionDef;
import jp.amemaru.lostconnection.connection.ConnectionActionDefs;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.GateCore;
import jp.amemaru.lostconnection.enemy.boss.GateKeeper;
import jp.amemaru.lostconnection.enemy.core.RingWarden;
import jp.amemaru.lostconnection.enemy.core.SeverVanguard;
import jp.amemaru.lostconnection.enemy.core.WhiteHost;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.core.CoreService;
import jp.amemaru.lostconnection.tower.core.LightThreadItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 19階「リンク・コアの守護領域」（12月7日。Phase 8 その18）：階の定義（循環路8本・糸の泉と結節・導管・中枢の扉・ノアの所・四つの門の間と
 * 番人・決まった秒・封印は循環路と名のある魔物）、循環路の再接続（糸はひとりひとすじ・橋の上でしか運べない・結節でつながる・要る本数で
 * 封印の条件がそろう・日が変わると暗くなる・暗い橋の上の暗がり）、敵（環の守り手の環の守りと環の投げ・白の軍勢の隊列と旗手・断絶の尖兵が
 * 糸を運ぶ人を先にねらう・断絶の尖兵長の号令）、ボス（門の番人のギミック：断絶の門・忘却の門・静寂の門・零化の門・崩せる構え・膝をつく。
 * 守護領域の核：4つの門の間に番人を呼ぶ・最初の門から数える・時間切れで閉じ直す・四門突破で中枢の扉が開く）、物語と品。
 *
 * <p>循環路と守護領域の核は、塔の世界（ディメンション）の19階の中でだけ働く。自動テストの人（FakePlayer）は、塔の世界で作り、階の中に
 * 置く。門の番人は、階の外では {@link GateKeeper#testChamber} で門の間と印を渡す。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CoreGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final int FLOOR = 19;

    private CoreGameTests() {
    }

    /**
     * 19階の定義：第4章・リンク・コアの守護領域・封印は循環路と名のある魔物・循環路8本（泉は外の環、結節は中の環。どれも別の向き）・
     * 封印に要るのは4本・中枢の扉とノアの所・四つの門（断絶・忘却・静寂・零化。番人はそれぞれの門番）・決まった秒（ひとり20分・ふたり10分・
     * 3人7分・4人から5分）・ボスは守護領域の核・名のある魔物3体・古代記録「リンク・コアの声（断片）」。
     */
    @GameTest(template = EMPTY, batch = "core_layout")
    public static void floor19Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.chapter() == 4 && "リンク・コアの守護領域".equals(def.name()), "19階の定義がないか、第4章のリンク・コアの守護領域ではありません");
        for (int n = 1; n <= 18; n++) {
            FloorDef other = FloorDefs.byNumber(n);
            check(helper, other != null && !def.contains(other.originVec()) && !other.contains(def.originVec()), n + "階と19階が重なっています");
        }
        FloorFeatures fx = def.features();
        check(helper, fx.requires(FloorFeatures.SEAL_CIRCUITS) && fx.requires(FloorFeatures.SEAL_GUARDIANS), "19階の封印の条件が、循環路と名のある魔物ではありません");
        FloorFeatures.Core core = fx.core();
        check(helper, core != null && core.circuits().size() == 8 && core.need() == 4 && core.cp() > 0, "循環路8本・封印に要る4本・CPがそろっていません");
        Vec3 center = def.bossRoom().arenaCenter();
        for (int i = 0; i < core.circuits().size(); i++) {
            FloorFeatures.Circuit c = core.circuits().get(i);
            double well = Math.hypot(c.well().getX() + 0.5 - center.x, c.well().getZ() + 0.5 - center.z);
            double node = Math.hypot(c.node().getX() + 0.5 - center.x, c.node().getZ() + 0.5 - center.z);
            check(helper, well > node + 60.0 && !c.studs().isEmpty(), "循環路 " + c.id() + "：泉が外の環に、結節が中の環にないか、導管がありません");
            check(helper, c.equals(core.circuitAt(c.well())) && c.equals(core.circuitAt(c.node())), "循環路 " + c.id() + "の泉と結節がそろっていません");
            check(helper, c.distance(Vec3.atBottomCenterOf(c.well())) <= core.endRange() && c.distance(Vec3.atBottomCenterOf(c.node())) <= core.endRange(),
                    "循環路 " + c.id() + "のまん中の線が、泉と結節を通っていません");
            for (int j = 0; j < i; j++) {
                check(helper, c.well().distSqr(core.circuits().get(j).well()) > 60 * 60, "糸の泉が近すぎます：" + c.id());
            }
        }
        check(helper, core.door() != null && core.noa() != null && core.hall() != null && core.hallRadius() > 30, "中枢の扉・ノアの所・四門の環がありません");
        List<String> ids = List.of("sever", "oblivion", "silence", "null");
        check(helper, core.gates().size() == 4, "四つの門がありません");
        for (int k = 0; k < 4; k++) {
            FloorFeatures.Gate gate = core.gates().get(k);
            check(helper, ids.get(k).equals(gate.id()) && AmemaruMod.id(ids.get(k) + "_keeper").equals(gate.keeper()) && gate.seal() != null
                            && gate.radius() >= 16, "門 " + k + "（" + gate.id() + "）の番人・結界・広さがおかしい");
            double d = Math.hypot(gate.center().x - center.x, gate.center().z - center.z);
            check(helper, d > core.hallRadius() && d < def.bossRoom().arenaRadius(), gate.name() + "の門の間が、四門の環の外で守護領域の中にありません");
        }
        check(helper, core.windowFor(1) == 1200 && core.windowFor(2) == 600 && core.windowFor(3) == 420 && core.windowFor(4) == 300
                        && core.windowFor(25) == 300, "決まった秒が、ひとり20分・ふたり10分・3人7分・4人から5分になっていません");
        check(helper, fx.bossMarks("knots").size() == 4 && fx.bossMarks("sigils").size() == 4 && fx.bossMarks("bells").size() == 4
                && fx.bossMarks("pedestals").size() == 2, "門のギミックの印（結び杭4・四色の印4・鳴らない鐘4・台2）がそろっていません");
        check(helper, def.bossRoom() != null && AmemaruMod.id("gate_core").equals(def.bossRoom().boss()), "19階のボスが、守護領域の核ではありません");
        check(helper, TowerService.namedGuardians(def).size() == 3, "名のある魔物が3体ではありません");
        check(helper, fx.waypoints().size() == 4, "中継の灯が4つではありません");
        check(helper, fx.relics().size() == 1 && "core_voice".equals(fx.relics().get(0).id()), "古代記録「リンク・コアの声（断片）」の台がありません");
        check(helper, fx.environment() != null && "core".equals(fx.environment().sky()), "19階の空が、リンク・コアの空ではありません");
        check(helper, fx.route().scatter() != null && "host_bearer".equals(fx.route().scatter().guardian()), "白の軍勢の旗手が倒れても、群れが散りません");
        helper.succeed();
    }

    /**
     * 物語と品：19階の場面（入ったとき・区画・循環路がつながったとき・リンク・コアの声・四門突破）がある。四門突破の場面には、確定の
     * 言葉（リンク・コア「あなたたちを呼んだのは、わたしです」・ノア「だいじょうぶ。……明日、ちゃんと来てね」）。古代記録の文は確定の
     * まま。扉の前のノアと会話。街のノアは、中枢の扉が開くといなくなる。素材6つ・循環路の光の糸・コネクションの行動（1本40）。
     */
    @GameTest(template = EMPTY, batch = "core_layout")
    public static void floor19StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "landing", "yard", "outer", "lookout", "circuit", "middle", "record", "hidden", "forecourt", "domain",
                "circuit_lit", "core_voice", "core_gate")) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor19/" + id)) != null, "19階の場面 " + id + " がありません");
        }
        StoryEventDef gate = StoryEventManager.get(AmemaruMod.id("floor19/core_gate"));
        StringBuilder text = new StringBuilder();
        for (StoryEventDef.Step step : gate.steps()) {
            text.append(step.json());
        }
        String all = text.toString();
        check(helper, all.contains("あなたたちを呼んだのは、わたしです") && all.contains("ノア「だいじょうぶ。……明日、ちゃんと来てね」"),
                "四門突破の場面に、確定の言葉がそろっていません");
        for (String ng : List.of("おかえり", "NULLの心", "切り離された", "痛みを消せば", "結びの夜", "おやすみなさい。明日、待っています")) {
            check(helper, !all.contains(ng), "四門突破の場面に、まだ出さない言葉「" + ng + "」があります");
        }
        RecordDef record = RecordDefs.get(AmemaruMod.id("f19_core_voice"));
        check(helper, record != null && record.floor() == FLOOR && record.pages().equals(List.of("……呼んだのは、わたし……")),
                "古代記録「リンク・コアの声（断片）」の文が、確定の言葉と違います");
        NpcDef noaGate = NpcDefs.get(AmemaruMod.id("noa_gate"));
        check(helper, noaGate != null && "ノア".equals(noaGate.name()) && noaGate.home() == null, "扉の前のノアの定義がありません");
        check(helper, DialogueDefs.all().values().stream().anyMatch(d -> AmemaruMod.id("noa_gate").equals(d.npc())), "扉の前のノアの会話がありません");
        NpcDef noa = NpcDefs.get(AmemaruMod.id("noa"));
        check(helper, noa != null && noa.appears() != null && noa.appears().flagsNone().contains(CoreService.CORE_GATE),
                "街のノアが、中枢の扉が開いても街にいます");
        for (String mid : List.of("ring_shard", "sever_edge", "null_facet", "shell_plate", "pulse_crystal", "gate_fragment")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(mid)), "19階の素材 " + mid + " がありません");
        }
        check(helper, ModItems.CIRCUIT_THREAD.get() instanceof LightThreadItem, "循環路の光の糸がありません");
        ConnectionActionDef link = ConnectionActionDefs.get(CoreService.CIRCUIT_ACTION);
        check(helper, link != null && link.cp() == 40 && link.dailyLimit() == 8, "コネクションの行動「循環路をつなぐ」が、1本40・1日8本になっていません");
        for (String eid : List.of("ring_warden", "sever_vanguard", "white_host", "thread_thief", "great_warden", "vanguard_captain", "host_bearer",
                "gate_core", "sever_keeper", "oblivion_keeper", "silence_keeper", "null_keeper")) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(eid));
            check(helper, def != null && def.floor() == FLOOR, "19階の敵 " + eid + " の定義がありません");
        }
        helper.succeed();
    }

    /**
     * 循環路の再接続：光の糸はひとりひとすじ。橋の上でしか運べず、要る本数をつなぐと封印の条件がそろう。暗い橋の上にいると暗がりがたまり、
     * 3つで「薄れ」。つながった橋の上ではたまらない。日が変わると、つないだ循環路は暗くなる。
     */
    @GameTest(template = EMPTY, batch = "core_circuits")
    public static void circuitsThreadsAndErosion(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.features().core() != null && FloorDefs.towerLevel(server) != null, "19階の定義か、塔のディメンションがありません");
        FloorFeatures.Core core = def.features().core();
        CoreService.onDayChanged(server);
        CoreService.clearLive();
        FloorFeatures.Circuit first = core.circuits().get(0);
        Vec3 mid = def.originVec().add(first.from().add(first.to()).scale(0.5));
        FakePlayer p = towerFake(server, "circ_erode", new Vec3(mid.x, def.world(first.node()).getY() + 0.1, mid.z));
        setup(p);
        p.removeEffect(ModEffects.LOST_FADE.get());
        // 暗い橋の上：erosion_seconds 秒ごとに暗がりがたまり、erosion_stacks で「薄れ」
        check(helper, CoreService.darkCircuitAt(server, def, core, p.position()) == first, "暗い循環路 " + first.id() + "の上なのに、暗い橋とみなされません");
        boolean faded = false;
        for (int s = 0; s < core.erosionSeconds() * core.erosionStacks(); s++) {
            faded |= CoreService.erode(def, core, p);
        }
        check(helper, faded && p.hasEffect(ModEffects.LOST_FADE.get()), "暗い橋の上に " + core.erosionSeconds() * core.erosionStacks() + " 秒いても、「薄れ」になりません");
        p.removeEffect(ModEffects.LOST_FADE.get());
        CoreService.erode(def, core, p);
        check(helper, CoreService.connectAdmin(server, def, first.id(), "test") && CoreService.connected(server, def, first.id()),
                "管理者が、循環路をつないだことにできません");
        CoreService.erode(def, core, p);
        check(helper, CoreService.darkness(p) == 0 && CoreService.darkCircuitAt(server, def, core, p.position()) == null,
                "つながった循環路の上なのに、暗がりがたまります");
        check(helper, !CoreService.connectAdmin(server, def, first.id(), "test"), "つながった循環路を、もう一度つなげました");
        check(helper, CoreService.count(server, def)[0] == 1 && !CoreService.enough(server, def), "1本で、封印の条件がそろいました");
        CoreService.solve(server, def, "test");
        check(helper, CoreService.count(server, def)[0] == 8 && CoreService.enough(server, def), "すべてつないでも、封印の条件がそろいません");
        // 光の糸：日の古い糸は崩れる。橋の外では運べない
        int day = ProgressionData.currentDay(server);
        ItemStack stale = LightThreadItem.create(ModItems.CIRCUIT_THREAD.get(), FLOOR, first.id(), first.name(), day - 1);
        check(helper, LightThreadItem.day(stale) == day - 1 && first.id().equals(LightThreadItem.circuit(stale)), "光の糸に、循環路と日が入りません");
        check(helper, CoreService.onCircuit(def, core, first, p.position()) && !CoreService.onCircuit(def, core, first, def.world(def.bossRoom().arenaCenter())),
                "光の糸を運べる所（循環路の橋の上）が、おかしい");
        // 日が変わると暗くなる
        CoreService.onDayChanged(server);
        check(helper, CoreService.count(server, def)[0] == 0 && !CoreService.enough(server, def), "日が変わっても、つないだ循環路が暗くなりません");
        CoreService.clearLive();
        helper.succeed();
    }

    /** 環の守り手：環の守りの間、遠くからの攻撃は通りにくい（近くで打てば、ふつう）。環を投げている間は、手に環がない。大いなる環の守り手は3方向へ。 */
    @GameTest(template = EMPTY, batch = "core_enemies")
    public static void ringWardenGuardAndThrow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RingWarden warden = spawn(helper, ModEntities.RING_WARDEN.get().create(level), new Vec3(1.5, 1.0, 1.5));
        warden.setNoAi(true);
        FakePlayer near = fake(helper, "warden_near");
        FakePlayer far = fake(helper, "warden_far");
        setup(near);
        setup(far);
        near.setPos(warden.getX() + 2.0, warden.getY(), warden.getZ());
        far.setPos(warden.getX() + 12.0, warden.getY(), warden.getZ());
        check(helper, !warden.guarding() && Math.abs(warden.damageTakenMultiplier(far) - 1.0) < EPSILON, "守っていない環の守り手の受け方がおかしい");
        warden.raiseGuard();
        EnemyDef.Skill guard = EnemyDefs.forType(ModEntities.RING_WARDEN.get()).skill("guard", 0, 0, 0, 0);
        check(helper, warden.guarding() && warden.boneToggles().get("guard_glow"), "環の守りが始まらないか、光の帯が見えません");
        check(helper, Math.abs(warden.damageTakenMultiplier(far) - guard.param("ranged", 0.3)) < EPSILON
                && Math.abs(warden.damageTakenMultiplier(near) - 1.0) < EPSILON, "環の守りが、遠くからの攻撃だけを減らしません");
        check(helper, warden.startThrow(far.position()), "環の守り手が、環を投げる構えを始めません");
        warden.release();
        check(helper, warden.thrown() && !warden.boneToggles().get("rings"), "環を投げても、手から環が消えません");
        warden.testFinishFlight();
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            check(helper, !warden.thrown() && warden.boneToggles().get("rings"), "投げた環が、手に戻りません");
            warden.discard();
            RingWarden great = ModEntities.RING_WARDEN.get().create(level);
            check(helper, great != null, "環の守り手を作れません");
            great.setVariant(AmemaruMod.id("great_warden"));
            spawn(helper, great, new Vec3(1.5, 1.0, 1.5));
            EnemyDef gdef = EnemyDefs.get(AmemaruMod.id("great_warden"));
            check(helper, great.great() && great.boneToggles().get("crest") && gdef != null
                    && (int) Math.round(gdef.skill("throw", 0, 0, 0, 0).param("count", 1)) == 3, "大いなる環の守り手が、3方向へ投げる名のある魔物になっていません");
            great.discard();
        }).thenSucceed();
    }

    /** 白の軍勢：まわりに仲間が2体以上いると隊列（受けるダメージ 0.7倍）。ばらせば、ふつう。旗手は、まわりの白の軍勢を呼び集める。 */
    @GameTest(template = EMPTY, batch = "core_enemies")
    public static void whiteHostFormationAndBearer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WhiteHost a = spawn(helper, ModEntities.WHITE_HOST.get().create(level), new Vec3(1.5, 1.0, 1.5));
        WhiteHost b = spawn(helper, ModEntities.WHITE_HOST.get().create(level), new Vec3(2.5, 1.0, 1.5));
        WhiteHost c = spawn(helper, ModEntities.WHITE_HOST.get().create(level), new Vec3(1.5, 1.0, 2.5));
        for (WhiteHost h : List.of(a, b, c)) {
            h.setNoAi(true);
        }
        FakePlayer p = fake(helper, "host_hitter");
        setup(p);
        double taken = EnemyDefs.forType(ModEntities.WHITE_HOST.get()).behavior("formation_taken", 0.7);
        check(helper, a.formation() >= 2 && Math.abs(a.damageTakenMultiplier(p) - taken) < EPSILON, "隊列を組んだ白の軍勢が、受けるダメージを減らしません");
        b.setPos(b.getX() + 10.0, b.getY(), b.getZ());
        c.setPos(c.getX() - 10.0, c.getY(), c.getZ());
        check(helper, a.formation() == 0 && Math.abs(a.damageTakenMultiplier(p) - 1.0) < EPSILON, "ばらした白の軍勢が、まだ守られています");
        WhiteHost bearer = ModEntities.WHITE_HOST.get().create(level);
        check(helper, bearer != null, "白の軍勢を作れません");
        bearer.setVariant(AmemaruMod.id("host_bearer"));
        spawn(helper, bearer, new Vec3(1.5, 1.0, 1.5));
        bearer.setNoAi(true);
        check(helper, bearer.bearer() && bearer.boneToggles().get("banner") && Math.abs(bearer.damageTakenMultiplier(p) - 1.0) < EPSILON,
                "白の軍勢の旗手が、旗を持つ名のある魔物になっていないか、隊列を組んでいます");
        check(helper, bearer.callHosts(level, p) == 3 && a.getTarget() == p, "旗手が旗を振っても、白の軍勢が同じ人を狙いません");
        for (WhiteHost h : List.of(a, b, c, bearer)) {
            h.discard();
        }
        helper.succeed();
    }

    /** 断絶の尖兵：光の糸を運ぶ人を先にねらう。断絶の尖兵長は、まわりの人みなを「断線」にする号令。 */
    @GameTest(template = EMPTY, batch = "core_enemies")
    public static void severVanguardCarrierAndOrder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SeverVanguard vanguard = spawn(helper, ModEntities.SEVER_VANGUARD.get().create(level), new Vec3(1.5, 1.0, 1.5));
        vanguard.setNoAi(true);
        FakePlayer plain = fake(helper, "van_plain");
        FakePlayer carrier = fake(helper, "van_carrier");
        setup(plain);
        setup(carrier);
        // 12月7日：となりの自動テストの組み木が見通しをさえぎらないよう、どちらも試しの場所の、片づけられた所（3マスのうち）に置く
        plain.setPos(vanguard.getX() + 1.5, vanguard.getY(), vanguard.getZ());
        carrier.setPos(vanguard.getX() + 3.0, vanguard.getY(), vanguard.getZ());
        carrier.getInventory().clearContent();
        check(helper, vanguard.carrierAmong(List.of(plain, carrier)) == null, "糸を運ぶ人がいないのに、運ぶ人を見つけました");
        int day = ProgressionData.currentDay(level.getServer());
        carrier.getInventory().add(LightThreadItem.create(ModItems.CIRCUIT_THREAD.get(), FLOOR, "ese", "東南東の循環路", day));
        check(helper, vanguard.carrierAmong(List.of(plain, carrier)) == carrier, "断絶の尖兵が、近い人より、光の糸を運ぶ人を先にねらいません（運んでいる糸："
                + jp.amemaru.lostconnection.tower.core.CoreService.carrying(carrier) + "・見通し：" + vanguard.hasLineOfSight(carrier) + "・きょり："
                + String.format(java.util.Locale.ROOT, "%.1f", vanguard.distanceTo(carrier)) + "）");
        carrier.getInventory().clearContent();
        vanguard.discard();
        SeverVanguard captain = ModEntities.SEVER_VANGUARD.get().create(level);
        check(helper, captain != null, "断絶の尖兵を作れません");
        captain.setVariant(AmemaruMod.id("vanguard_captain"));
        spawn(helper, captain, new Vec3(1.5, 1.0, 1.5));
        captain.setNoAi(true);
        plain.removeEffect(ModEffects.LOST_SEVER.get());
        carrier.setPos(captain.getX() + 30.0, captain.getY(), captain.getZ());
        carrier.removeEffect(ModEffects.LOST_SEVER.get());
        check(helper, captain.captain() && captain.boneToggles().get("crest"), "断絶の尖兵長が、名のある魔物になっていません");
        check(helper, captain.startOrder(), "断絶の尖兵長が、号令を始めません");
        // 自動テストの人は世界の人の一覧に入らないので、号令の円に入っているかを調べる人を渡す（12月7日）
        captain.testTargets(List.of(plain, carrier));
        int hit = captain.landOrder();
        check(helper, hit == 1 && plain.hasEffect(ModEffects.LOST_SEVER.get()) && !carrier.hasEffect(ModEffects.LOST_SEVER.get()),
                "断絶の号令が、円の中の人だけを「断線」にしません（当たった人：" + hit + "・近い人の断線：" + plain.hasEffect(ModEffects.LOST_SEVER.get())
                + "・遠い人の断線：" + carrier.hasEffect(ModEffects.LOST_SEVER.get()) + "）");
        plain.removeEffect(ModEffects.LOST_SEVER.get());
        captain.discard();
        helper.succeed();
    }

    /** 門の番人（断絶）：断絶の門は、結び杭に立てば止まる（ひとりなら1本）。止めないと全断絶（みなに一撃と「断線」）。崩せる構え。膝をつく。 */
    @GameTest(template = EMPTY, batch = "core_boss", timeoutTicks = 200)
    public static void severKeeperGate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.SEVER_KEEPER.get());
        check(helper, def != null && def.floor() == FLOOR && def.pity(), "断絶の門番の定義がないか、19階のボスになっていません");
        for (String name : GateKeeper.SKILLS) {
            check(helper, def.skills().containsKey(name), "断絶の門番の技「" + name + "」の定義がありません");
        }
        for (String name : List.of("strike", "slash", "wave", "volley", "special", "bind")) {
            check(helper, def.skill(name, 0, 0, 0, 0).power() < def.skill("gate", 0, 0, 0, 0).power(),
                    "門のギミックをしくじったときの一撃が、「" + name + "」より強くなっていません");
        }
        GateKeeper keeper = keeper(helper, ModEntities.SEVER_KEEPER.get());
        FakePlayer p = fake(helper, "sever_gate");
        setup(p);
        Vec3 c = keeper.position();
        List<Vec3> knots = List.of(c.add(-8, 0, 0), c.add(8, 0, 0), c.add(0, 0, -8), c.add(0, 0, 8));
        keeper.testChamber(c, 22.0, Map.of("knots", knots));
        keeper.testTargets(List.of(p));
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            p.removeEffect(ModEffects.LOST_SEVER.get());
            p.setPos(knots.get(0).x, knots.get(0).y, knots.get(0).z);
            check(helper, keeper.forceSkill("gate") && "gate".equals(keeper.actionName()), "断絶の門番が、断絶の門を始めません");
            keeper.testTimer(1);
        }).thenIdle(3).thenExecute(() -> {
            check(helper, "stagger".equals(keeper.actionName()) && !p.hasEffect(ModEffects.LOST_SEVER.get()),
                    "ひとりで結び杭に立っても、断絶の門が止まりません（" + keeper.actionName() + "）");
            p.setPos(c.x + 15.0, c.y, c.z + 15.0);
            check(helper, keeper.forceSkill("gate"), "二度めの断絶の門を始めません");
            keeper.testTimer(1);
        }).thenIdle(3).thenExecute(() -> {
            check(helper, p.hasEffect(ModEffects.LOST_SEVER.get()), "結び杭に立たなかったのに、全断絶の「断線」がありません");
            p.removeEffect(ModEffects.LOST_SEVER.get());
            // 崩せる構え（門の一閃）
            check(helper, keeper.forceSkill("slash") && keeper.stanceActive(), "門の一閃の構えを始めません");
            keeper.addEffect(new MobEffectInstance(ModEffects.STAGGER.get(), 40, 0));
        }).thenIdle(3).thenExecute(() -> {
            check(helper, "stagger".equals(keeper.actionName()), "門の一閃の構えをよろめかせても、崩れません");
            // 膝をつく：打てない。立ち上がると、HPが戻る
            keeper.die(level.damageSources().generic());
            check(helper, keeper.isAlive() && keeper.fallen() && keeper.boneToggles().get("open_ring")
                    && !keeper.hurt(level.damageSources().generic(), 10.0F), "HPが0になっても膝をつかないか、膝をついても打てます");
            keeper.rise(level);
            check(helper, !keeper.fallen() && keeper.getEnemyHp() >= keeper.getEnemyMaxHp() - EPSILON, "立ち上がった番人のHPが戻りません");
            keeper.perish(level);
            check(helper, !keeper.isAlive(), "四門突破で、番人が倒れません");
        }).thenSucceed();
    }

    /** 門の番人（忘却・静寂・零化）：忘却の門は光った印の上へ。静寂の門は鳴らない鐘で止まる。零化の門は、多く乗った台で戦い方が変わる。 */
    @GameTest(template = EMPTY, batch = "core_boss", timeoutTicks = 200)
    public static void otherKeeperGates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GateKeeper oblivion = keeper(helper, ModEntities.OBLIVION_KEEPER.get());
        GateKeeper silence = keeper(helper, ModEntities.SILENCE_KEEPER.get());
        GateKeeper zero = keeper(helper, ModEntities.NULL_KEEPER.get());
        FakePlayer a = fake(helper, "obl_gate");
        FakePlayer b = fake(helper, "sil_gate");
        FakePlayer c = fake(helper, "nul_gate");
        for (FakePlayer p : List.of(a, b, c)) {
            setup(p);
        }
        Vec3 o = oblivion.position();
        List<Vec3> sigils = List.of(o.add(-8, 0, -8), o.add(8, 0, -8), o.add(8, 0, 8), o.add(-8, 0, 8));
        oblivion.testChamber(o, 22.0, Map.of("sigils", sigils));
        oblivion.testTargets(List.of(a));
        silence.testChamber(silence.position(), 22.0, Map.of("bells", List.of(silence.position().add(6, 0, 0))));
        silence.testTargets(List.of(b));
        Vec3 z = zero.position();
        List<Vec3> pedestals = List.of(z.add(-6, 0, 0), z.add(6, 0, 0));
        zero.testChamber(z, 22.0, Map.of("pedestals", pedestals));
        zero.testTargets(List.of(c));
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            check(helper, oblivion.forceSkill("gate") && oblivion.answer() >= 0, "忘却の門番が、忘却の門を始めないか、光る印を決めません");
            Vec3 right = sigils.get(oblivion.answer());
            a.setPos(right.x, right.y, right.z);
            a.removeEffect(ModEffects.LOST_OBLIVION.get());
            oblivion.testTimer(1);
            check(helper, silence.forceSkill("gate") && silence.stanceActive(), "静寂の門番が、静寂の門（祈りの構え）を始めません");
            check(helper, silence.onBellRung(b, 0) && silence.bellsRung() == 1, "静寂の門の祈りの最中に、鳴らない鐘が鳴りません");
            c.setPos(pedestals.get(0).x, pedestals.get(0).y, pedestals.get(0).z);
            check(helper, zero.forceSkill("gate"), "零化の門番が、零化の門を始めません");
            zero.testTimer(1);
        }).thenIdle(3).thenExecute(() -> {
            check(helper, !a.hasEffect(ModEffects.LOST_OBLIVION.get()), "光った印の上にいたのに、忘却の光に打たれました");
            check(helper, "stagger".equals(silence.actionName()), "ひとりで鳴らない鐘を1つ鳴らしても、静寂の門が止まりません");
            EnemyDef.Skill g = EnemyDefs.forType(ModEntities.NULL_KEEPER.get()).skill("gate", 0, 0, 0, 0);
            check(helper, zero.choiceActive() && zero.answer() == 0 && Math.abs(zero.damageTakenMultiplier(null) - g.param("power_taken", 1.5)) < EPSILON,
                    "力の台に乗っても、零化の門番の受けるダメージが増えません");
            // 忘却の門：光った印を外すと「忘却」
            check(helper, oblivion.forceSkill("gate"), "二度めの忘却の門を始めません");
            Vec3 wrong = sigils.get((oblivion.answer() + 2) % 4);
            a.setPos(wrong.x, wrong.y, wrong.z);
            oblivion.testTimer(1);
            check(helper, !silence.onBellRung(b, 0) || silence.stanceActive(), "祈りの最中でないのに、鳴らない鐘が聞こえました");
        }).thenIdle(3).thenExecute(() -> {
            check(helper, a.hasEffect(ModEffects.LOST_OBLIVION.get()), "光った印を外したのに、「忘却」になりません");
            a.removeEffect(ModEffects.LOST_OBLIVION.get());
            for (GateKeeper k : List.of(oblivion, silence, zero)) {
                k.discard();
            }
        }).thenSucceed();
    }

    /**
     * 守護領域の核（19階の中）：戦いが始まると、4つの門の間に番人を呼ぶ（ひとりなら決まった秒は20分）。最初の門が開くと数え始め、門の
     * 結界が開く。時間切れで、膝をついた番人は立ち上がり、門は閉じ直す。4つの門がすべて開くと四門突破：中枢の扉が開き（物語フラグ
     * ch4/core_gate）、番人は倒れる。
     */
    @GameTest(template = EMPTY, batch = "core_boss", timeoutTicks = 200)
    public static void gateCoreWindowAndBreak(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(FLOOR);
        ServerLevel tower = FloorDefs.towerLevel(server);
        check(helper, def != null && def.features().core() != null && tower != null, "19階の定義か、塔のディメンションがありません");
        FloorFeatures.Core core = def.features().core();
        CoreService.closeCore(server);
        CoreService.clearLive();
        Vec3 spawn = def.world(def.bossRoom().spawn().pos());
        load(tower, spawn);
        for (FloorFeatures.Gate g : core.gates()) {
            load(tower, def.originVec().add(g.center()));
        }
        FakePlayer p = towerFake(server, "core_window", def.world(def.bossRoom().arenaCenter()));
        PlayerData data = setup(p);
        data.getStory().add(AmemaruMod.id("story/core_gate_seen"));
        GateCore boss = ModEntities.GATE_CORE.get().create(tower);
        check(helper, boss != null, "守護領域の核を作れません");
        boss.moveTo(spawn.x, spawn.y, spawn.z, 0.0F, 0.0F);
        tower.addFreshEntity(boss);
        boss.testTargets(List.of(p));
        boss.testStart(tower, List.of(p));
        List<GateKeeper> keepers = boss.keepers();
        check(helper, keepers.size() == 4 && boss.windowSeconds() == 1200, "核が、4つの門の間に番人を呼ばないか、ひとりの決まった秒が20分ではありません（"
                + keepers.size() + "・" + boss.windowSeconds() + "）");
        for (int k = 0; k < 4; k++) {
            GateKeeper keeper = boss.keeper(k);
            FloorFeatures.Gate g = core.gates().get(k);
            check(helper, keeper != null && keeper.kind() == k && keeper.position().distanceTo(def.originVec().add(g.center())) < 1.5,
                    g.name() + "の番人が、門の間のまん中にいません");
        }
        check(helper, boss.windowLeft() < 0 && !CoreService.gateOpen(def, "sever"), "まだどの門も開いていないのに、数え始めています");
        boss.keeper(0).fall(tower);
        check(helper, boss.windowLeft() > 0 && boss.windowLeft() <= 1200 * 20L && CoreService.gateOpen(def, "sever") && boss.openCount() == 1,
                "断絶の門が開いても、数え始めないか、門の結界が開きません");
        boss.closeGates(tower);
        check(helper, !boss.keeper(0).fallen() && boss.windowLeft() < 0 && !CoreService.gateOpen(def, "sever"),
                "時間切れで、膝をついた番人が立ち上がらないか、門が閉じ直しません");
        for (int k = 0; k < 4; k++) {
            boss.keeper(k).fall(tower);
        }
        check(helper, boss.broken() && CoreService.coreOpen(server) && keepers.stream().noneMatch(Entity::isAlive) && !boss.isAlive(),
                "4つの門がすべて開いても、四門突破にならないか、中枢の扉が開きません");
        CoreService.closeCore(server);
        CoreService.clearLive();
        data.getStory().remove(AmemaruMod.id("story/core_gate_seen"));
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static GateKeeper keeper(GameTestHelper helper, net.minecraft.world.entity.EntityType<GateKeeper> type) {
        ServerLevel level = helper.getLevel();
        GateKeeper keeper = spawn(helper, type.create(level), new Vec3(1.5, 1.0, 1.5));
        keeper.setNoAi(true);
        return keeper;
    }

    private static void load(ServerLevel level, Vec3 at) {
        level.getChunk(BlockPos.containing(at).getX() >> 4, BlockPos.containing(at).getZ() >> 4);
    }

    /**
     * 12月7日：19階のボスのレア「四門の印」（お守り。特殊効果 all_stats 4%）：着けると、振り分けられるステータス（HP・MP・攻撃・魔力・
     * 防御・素早さ・会心）が +4%（ここでは、数の大きい HP・攻撃・魔力・防御で確かめる）。外すと戻る。
     */
    @GameTest(template = EMPTY, batch = "core_gear")
    public static void fourGateSealRaisesAllStats(GameTestHelper helper) {
        FakePlayer player = fake(helper, "four_gate_seal");
        PlayerData data = setup(player);
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charms =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charms != null, "お守りの枠がありません");
        net.minecraft.world.item.Item sealItem = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(AmemaruMod.id("four_gate_seal"));
        check(helper, sealItem != null && sealItem != net.minecraft.world.item.Items.AIR, "四門の印の品がありません");
        List<jp.amemaru.lostconnection.player.StatType> types = List.of(jp.amemaru.lostconnection.player.StatType.HP,
                jp.amemaru.lostconnection.player.StatType.ATTACK, jp.amemaru.lostconnection.player.StatType.MAGIC,
                jp.amemaru.lostconnection.player.StatType.DEFENSE);
        try {
            for (int i = 0; i < charms.getStacks().getSlots(); i++) {
                charms.getStacks().setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
            LevelService.recompute(player, data);
            Map<jp.amemaru.lostconnection.player.StatType, Double> base = new java.util.EnumMap<>(jp.amemaru.lostconnection.player.StatType.class);
            for (jp.amemaru.lostconnection.player.StatType type : types) {
                base.put(type, data.getStats().get(type));
            }
            net.minecraft.world.item.ItemStack seal = new net.minecraft.world.item.ItemStack(sealItem);
            check(helper, Math.abs(jp.amemaru.lostconnection.accessory.AccessoryService.allStatsPercent(seal) - 4.0) < EPSILON,
                    "四門の印の「全ステータス」が +4% ではありません");
            charms.getStacks().setStackInSlot(0, seal);
            LevelService.recompute(player, data);
            for (jp.amemaru.lostconnection.player.StatType type : types) {
                double before = base.get(type);
                double after = data.getStats().get(type);
                check(helper, before >= 25.0, "比べるには " + type.id() + " が小さすぎます：" + before);
                // ほかの品の数（メイン・サブ）は付いていない。+4%（切り捨てのぶん、1まで少なくてよい）
                check(helper, after > before && after <= before * 1.04 + 1.0 && after >= before * 1.04 - 1.5,
                        "四門の印を着けても、" + type.id() + " が +4% になりません：" + before + " → " + after);
            }
            charms.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            LevelService.recompute(player, data);
            for (jp.amemaru.lostconnection.player.StatType type : types) {
                check(helper, Math.abs(data.getStats().get(type) - base.get(type)) < EPSILON, "四門の印を外しても、" + type.id() + " が戻りません");
            }
        } finally {
            for (int i = 0; i < charms.getStacks().getSlots(); i++) {
                charms.getStacks().setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
            LevelService.recompute(player, data);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 12月7日：19階の祈願

    /**
     * 19階の祈願「守護領域の祈願」：祈願札・★5のユニーク武器「八路の大魔導書」（ウィザード・Lv82・GeckoLib。循環〈使ったMPの20%が、
     * 10ブロック以内のほかのプレイヤーに戻る〉とロストの魔物に +15%）と、固有スキル「八路の灯し」（まわりの敵を八度打ち、ついてまわって
     * 敵を打ち、仲間の悪い状態をほどく陣）。★4の結節の指輪（循環 6%）と守り灯のお守り（断線の時間 −50%）・白と菫の結晶果。★3は19階の素材。
     */
    @GameTest(template = EMPTY, batch = "core_wish")
    public static void floor19Wish(GameTestHelper helper) {
        jp.amemaru.lostconnection.gacha.GachaRules.Banner banner = jp.amemaru.lostconnection.gacha.GachaRules.current().bannerOfFloor(FLOOR);
        check(helper, banner != null && "core".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_core"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "19階の祈願（守護領域の祈願と祈願札）がありません");
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id("eight_path_tome")),
                "19階の祈願の★5が、八路の大魔導書ではありません");
        jp.amemaru.lostconnection.equipment.EquipmentDef weapon =
                jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("eight_path_tome"));
        check(helper, weapon != null && weapon.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNIQUE && weapon.fixed()
                        && weapon.binding() == jp.amemaru.lostconnection.equipment.EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 82 && weapon.jobs().contains(AmemaruMod.id("wizard")),
                "八路の大魔導書が、Lv82・ウィザードの、いつも上限・本人専用のユニーク武器ではありません");
        jp.amemaru.lostconnection.equipment.SpecialEffect relay = weapon.effects().stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.MANA_RELAY).findFirst().orElse(null);
        jp.amemaru.lostconnection.equipment.SpecialEffect bane = weapon.effects().stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LOST_BANE).findFirst().orElse(null);
        check(helper, relay != null && Math.abs(relay.percent() - 20.0) < EPSILON && Math.abs(relay.threshold() - 10.0) < EPSILON
                        && bane != null && Math.abs(bane.percent() - 15.0) < EPSILON,
                "八路の大魔導書の特殊効果が、循環（20%・10ブロック）とロストの魔物に +15% ではありません");
        String relayText = relay.describe().getString();
        check(helper, relayText.contains("使ったMPの20%") && relayText.contains("10ブロック"), "循環の説明文がありません：" + relayText);
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("eight_path_tome")) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                "八路の大魔導書が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        net.minecraft.tags.TagKey<net.minecraft.world.item.Item> wizard = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ITEM, AmemaruMod.id("weapons/wizard"));
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("eight_path_tome")).builtInRegistryHolder().is(wizard),
                "八路の大魔導書が、ウィザードの武器のタグに入っていません");
        jp.amemaru.lostconnection.equipment.UniqueSkillDef skill =
                jp.amemaru.lostconnection.equipment.UniqueSkills.forItem(AmemaruMod.id("eight_path_tome"));
        check(helper, skill != null && "unique_eight_paths".equals(skill.skill().fx())
                        && skill.skill().delivery().type() == jp.amemaru.lostconnection.job.def.DeliveryDef.Type.AROUND,
                "八路の大魔導書の固有スキル「八路の灯し」（まわりの敵に）がありません");
        List<jp.amemaru.lostconnection.job.def.EffectDef> effects = skill.skill().effects();
        jp.amemaru.lostconnection.job.def.EffectDef hit = effects.stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.DAMAGE).findFirst().orElse(null);
        jp.amemaru.lostconnection.job.def.EffectDef zone = effects.stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.ZONE).findFirst().orElse(null);
        check(helper, hit != null && Math.round(hit.value("hits", 1)) == 8 && zone != null && zone.follow()
                        && zone.nested().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.DAMAGE)
                        && zone.nested().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.CLEANSE),
                "八路の灯しに、まわりの敵を八度打つ当たりと、ついてまわって敵を打ち、仲間の悪い状態をほどく陣がありません");
        check(helper, skill.skill().cooldown(1) == 50 && skill.skill().mpCost(1) == 44, "八路の灯しが、MP44・50秒ではありません");
        int accessories = 0;
        for (jp.amemaru.lostconnection.gacha.GachaRules.Entry entry : banner.pool(4)) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == FLOOR && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.LEGENDARY,
                        entry.item() + " が、19階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "19階の祈願の★4のアクセサリーが2つ（結節の指輪と守り灯のお守り）ではありません：" + accessories);
        jp.amemaru.lostconnection.accessory.AccessoryDef ring = accessory("node_ring");
        check(helper, ring != null && ring.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.RING && ring.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.MANA_RELAY
                                && Math.abs(e.percent() - 6.0) < EPSILON && Math.abs(e.threshold() - 10.0) < EPSILON),
                "結節の指輪の効き目が「循環（6%・10ブロック）」ではありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef charm = accessory("warden_lamp_charm");
        check(helper, charm != null && charm.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM && charm.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.SEVER_WARD
                                && Math.abs(e.percent() - 50.0) < EPSILON),
                "守り灯のお守りの効き目が「断線の時間 −50%」ではありません");
        String ringText = net.minecraft.network.chat.Component.translatable("item.amemaru.node_ring.effect").getString();
        String charmText = net.minecraft.network.chat.Component.translatable("item.amemaru.warden_lamp_charm.effect").getString();
        check(helper, ringText.contains("使ったMPの6%"), "結節の指輪の説明文がありません：" + ringText);
        check(helper, charmText.contains("断線") && charmText.contains("−50%"), "守り灯のお守りの説明文がありません：" + charmText);
        for (String fruit : List.of("crystal_fruit_white", "crystal_fruit_violet")) {
            check(helper, banner.pool(4).stream().anyMatch(e -> e.item().equals(AmemaruMod.id(fruit))), "19階の祈願の★4に " + fruit + " がありません");
        }
        for (String material : List.of("ring_shard", "pulse_crystal")) {
            check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id(material))),
                    "19階の祈願の★3に、19階の素材（" + material + "）がありません");
        }
        helper.succeed();
    }

    /**
     * 12月7日：特殊効果「循環」（mana_relay。19階の祈願の★5「八路の大魔導書」・★4「結節の指輪」）：スキルでMPを使うと、使ったMPの
     * 20% が、10ブロック以内のほかのプレイヤーに戻る（近い順に4人まで。MPが満ちている人は飛ばす・遠い人には戻らない・足りない分まで）。
     * 結節の指輪（6%）は足し合わせる。持っていなければ戻らない。
     */
    @GameTest(template = EMPTY, batch = "core_wish")
    public static void manaRelayShares(GameTestHelper helper) {
        FakePlayer caster = fake(helper, "relay_wizard");
        PlayerData data = setup(caster);
        LevelService.setLevel(caster, data, 82);
        jp.amemaru.lostconnection.job.JobService.setJobForced(caster, data,
                jp.amemaru.lostconnection.job.def.SkillRegistry.get().job(AmemaruMod.id("wizard")));
        LevelService.recompute(caster, data);
        List<FakePlayer> allies = new java.util.ArrayList<>();
        for (int k = 0; k < 5; k++) {
            FakePlayer ally = fake(helper, "relay_ally_" + k);
            setup(ally);
            ally.setPos(caster.getX() + 1.0 + k, caster.getY(), caster.getZ());
            allies.add(ally);
        }
        FakePlayer far = fake(helper, "relay_far");
        setup(far);
        far.setPos(caster.getX() + 16.0, caster.getY(), caster.getZ());
        List<ServerPlayer> among = new java.util.ArrayList<>(allies);
        among.add(far);
        among.add(caster);
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(caster).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler rings =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.RING.curiosId());
        check(helper, rings != null, "指輪の枠がありません");
        try {
            for (int i = 0; i < rings.getStacks().getSlots(); i++) {
                rings.getStacks().setStackInSlot(i, ItemStack.EMPTY);
            }
            caster.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(caster, data);
            emptyMp(allies, far);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.onMpSpent(caster, 50.0, among) == 0 && mp(allies.get(0)) < EPSILON,
                    "大魔導書を持っていないのに、MPが戻りました");
            caster.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("eight_path_tome"))));
            LevelService.recompute(caster, data);
            // 近い順に4人まで、使ったMPの20%（50 → 10）
            int given = jp.amemaru.lostconnection.equipment.GearEffects.onMpSpent(caster, 50.0, among);
            check(helper, given == jp.amemaru.lostconnection.equipment.GearEffects.RELAY_MAX, "MPが戻った人が4人ではありません：" + given);
            for (int k = 0; k < 4; k++) {
                check(helper, Math.abs(mp(allies.get(k)) - 10.0) < 1.0E-3, (k + 1) + "人目に、使ったMPの20%が戻りません：" + mp(allies.get(k)));
            }
            check(helper, mp(allies.get(4)) < EPSILON, "5人目にもMPが戻りました（4人まで）");
            check(helper, mp(far) < EPSILON, "10ブロックより遠い人にMPが戻りました");
            // MPが満ちている人は飛ばして、次に近い人へ
            PlayerData first = PlayerDataCapability.get(allies.get(0)).orElseThrow();
            first.setMp(first.getStats().maxMp());
            emptyMp(allies.subList(1, 5), far);
            given = jp.amemaru.lostconnection.equipment.GearEffects.onMpSpent(caster, 50.0, among);
            check(helper, given == 4 && Math.abs(mp(allies.get(4)) - 10.0) < 1.0E-3 && Math.abs(first.getMp() - first.getStats().maxMp()) < EPSILON,
                    "MPが満ちている人を飛ばして、次に近い人へ戻りません：" + given + "・" + mp(allies.get(4)));
            // 足りない分まで
            first.setMp(first.getStats().maxMp() - 3.0);
            jp.amemaru.lostconnection.equipment.GearEffects.onMpSpent(caster, 50.0, among);
            check(helper, Math.abs(first.getMp() - first.getStats().maxMp()) < 1.0E-3, "足りない分より多くMPが戻りました：" + first.getMp());
            // 結節の指輪（6%）は足し合わせる（26%：50 → 13）
            ItemStack ringStack = new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("node_ring")));
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("node_ring");
            check(helper, def != null, "結節の指輪の定義がありません");
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(ringStack, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(19L), false, null, 1);
            rings.getStacks().setStackInSlot(0, ringStack);
            LevelService.recompute(caster, data);
            emptyMp(allies, far);
            jp.amemaru.lostconnection.equipment.GearEffects.onMpSpent(caster, 50.0, among);
            check(helper, Math.abs(mp(allies.get(0)) - 13.0) < 1.0E-3, "結節の指輪で、戻るMPが26%になりません：" + mp(allies.get(0)));
            // 指輪だけ（持ちかえると、指輪の6%）
            caster.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(caster, data);
            emptyMp(allies, far);
            jp.amemaru.lostconnection.equipment.GearEffects.onMpSpent(caster, 50.0, among);
            check(helper, Math.abs(mp(allies.get(0)) - 3.0) < 1.0E-3, "結節の指輪だけで、戻るMPが6%になりません：" + mp(allies.get(0)));
        } finally {
            for (int i = 0; i < rings.getStacks().getSlots(); i++) {
                rings.getStacks().setStackInSlot(i, ItemStack.EMPTY);
            }
            caster.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(caster, data);
        }
        helper.succeed();
    }

    /**
     * 12月7日：特殊効果「断線よけ」（sever_ward。19階の祈願の★4「守り灯のお守り」）：ロスト状態「断線」の時間 −50%（ロスト耐性のあとに
     * かける）。ほかのロスト状態（静寂）には効かない。外すと戻る。
     */
    @GameTest(template = EMPTY, batch = "core_wish")
    public static void wardenLampSever(GameTestHelper helper) {
        FakePlayer player = fake(helper, "warden_lamp");
        PlayerData data = setup(player);
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charms =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charms != null, "お守りの枠がありません");
        net.minecraft.world.effect.MobEffect sever = ModEffects.LOST_SEVER.get();
        net.minecraft.world.effect.MobEffect silence = ModEffects.LOST_SILENCE.get();
        try {
            for (int i = 0; i < charms.getStacks().getSlots(); i++) {
                charms.getStacks().setStackInSlot(i, ItemStack.EMPTY);
            }
            LevelService.recompute(player, data);
            player.removeEffect(sever);
            player.removeEffect(silence);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.severWard(player) == 0.0, "お守りなしで、断線よけが効いています");
            jp.amemaru.lostconnection.combat.LostService.inflict(player, sever, 200);
            jp.amemaru.lostconnection.combat.LostService.inflict(player, silence, 200);
            MobEffectInstance plainSever = player.getEffect(sever);
            MobEffectInstance plainSilence = player.getEffect(silence);
            check(helper, plainSever != null && plainSilence != null, "断線・静寂になりません");
            int severBefore = plainSever.getDuration();
            int silenceBefore = plainSilence.getDuration();
            player.removeEffect(sever);
            player.removeEffect(silence);
            ItemStack lamp = new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("warden_lamp_charm")));
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("warden_lamp_charm");
            check(helper, def != null, "守り灯のお守りの定義がありません");
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(lamp, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(19L), false, null, 1);
            charms.getStacks().setStackInSlot(0, lamp);
            LevelService.recompute(player, data);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.severWard(player) - 50.0) < EPSILON,
                    "守り灯のお守りで、断線よけが50%になりません：" + jp.amemaru.lostconnection.equipment.GearEffects.severWard(player));
            jp.amemaru.lostconnection.combat.LostService.inflict(player, sever, 200);
            jp.amemaru.lostconnection.combat.LostService.inflict(player, silence, 200);
            MobEffectInstance warded = player.getEffect(sever);
            MobEffectInstance wardedSilence = player.getEffect(silence);
            // お守りのメインステータスがロスト耐性になることもあるので、着けたあとのロスト耐性で比べる（耐性のあとに断線よけをかける）
            double resist = jp.amemaru.lostconnection.combat.LostService.resist(player);
            long severExpect = Math.round(200 * (1.0 - resist / 100.0) * 0.5);
            long silenceExpect = Math.round(200 * (1.0 - resist / 100.0));
            check(helper, severBefore == 200 && silenceBefore == 200, "お守りなしの断線・静寂が200 tick ではありません：" + severBefore + "・" + silenceBefore);
            check(helper, warded != null && Math.abs(warded.getDuration() - severExpect) <= 1,
                    "守り灯のお守りで、断線の時間が半分になりません：" + severBefore + " → " + (warded == null ? -1 : warded.getDuration())
                    + "（ロスト耐性 " + resist + "）");
            check(helper, wardedSilence != null && Math.abs(wardedSilence.getDuration() - silenceExpect) <= 1,
                    "守り灯のお守りが、静寂の時間まで変えています：" + silenceBefore + " → " + (wardedSilence == null ? -1 : wardedSilence.getDuration())
                    + "（ロスト耐性 " + resist + "）");
            // 外すと戻る
            charms.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            LevelService.recompute(player, data);
            player.removeEffect(sever);
            jp.amemaru.lostconnection.combat.LostService.inflict(player, sever, 200);
            MobEffectInstance again = player.getEffect(sever);
            check(helper, again != null && again.getDuration() == severBefore, "お守りを外しても、断線が短いままです");
        } finally {
            charms.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            LevelService.recompute(player, data);
            player.removeEffect(sever);
            player.removeEffect(silence);
        }
        helper.succeed();
    }

    private static double mp(ServerPlayer player) {
        return PlayerDataCapability.get(player).map(PlayerData::getMp).orElse(-1.0);
    }

    private static void emptyMp(List<FakePlayer> players, FakePlayer extra) {
        for (FakePlayer p : players) {
            PlayerDataCapability.get(p).ifPresent(d -> d.setMp(0.0));
        }
        PlayerDataCapability.get(extra).ifPresent(d -> d.setMp(0.0));
    }

    @javax.annotation.Nullable
    private static jp.amemaru.lostconnection.accessory.AccessoryDef accessory(String path) {
        return jp.amemaru.lostconnection.accessory.AccessoryDefs.all().get(AmemaruMod.id(path));
    }

    private static <T extends Entity> T spawn(GameTestHelper helper, T entity, Vec3 local) {
        check(helper, entity != null, "敵を作れません");
        Vec3 at = helper.absoluteVec(local);
        entity.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static PlayerData setup(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, 78);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayerFactory.get(level, profile(name));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    /** 塔の世界の、決まった所に置いた自動テストの人（循環路・守護領域の核は、塔の世界の19階の中でだけ働く）。 */
    private static FakePlayer towerFake(MinecraftServer server, String name, Vec3 at) {
        FakePlayer player = FakePlayerFactory.get(FloorDefs.towerLevel(server), profile(name));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static GameProfile profile(String name) {
        String full = "amc_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f19:" + name).getBytes(StandardCharsets.UTF_8));
        return new GameProfile(id, profileName);
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
