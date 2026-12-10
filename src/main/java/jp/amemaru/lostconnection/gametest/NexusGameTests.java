package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.CombatBonuses;
import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Executor;
import jp.amemaru.lostconnection.enemy.boss.ExecutorCage;
import jp.amemaru.lostconnection.enemy.nexus.InnocentSentry;
import jp.amemaru.lostconnection.enemy.nexus.RunawayObserver;
import jp.amemaru.lostconnection.enemy.nexus.SeveringBlade;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.job.HealService;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.nexus.NexusService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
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
 * 15階「召喚装置の中枢」（12月1日。Phase 8 その14）：階の定義（3つの結び門・帳・白の縁・異界観測所・封印）、断ち切りと結び直し（ふたり・
 * ひとり・全断絶）、断ち切られた人と「孤立」の人に、ほかの人の回復が届かない・「届かぬ手」はどの回復も届かない・ひとりの「孤立」は多く受ける・
 * 絆、結び門の結び目と門、敵（断絶の刃の糸断ち・無垢の歩哨の隊列と白の閃き・観測装置の暴走体の観測の光）、ボス（断ち切り・名を奪う・
 * 孤立の檻・全断絶と絆と鎧が崩れる・大技より檻のしくじりが強い）、物語と素材。
 *
 * <p>自動テストの人（FakePlayer）は、サーバーの人の一覧にも世界の人の一覧にもいないので、結び直しは {@link CutService#tickRetie} を、
 * 人を渡して呼ぶ。執行者には {@link Executor#testTargets} で、戦っている人を渡す。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NexusGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final List<String> GATES = List.of("first", "west", "east");

    private NexusGameTests() {
    }

    /**
     * 15階の定義：第3章・3つの結び門（結びの台・帳・門・結び目の灯）・人数で増える結び目・白の縁・異界観測所（白い岩壁・扉・石板の
     * くぼみ）・封印は結び門と名のある魔物・レイドのボスの部屋（最大18人）・名のある魔物2体・道中のできごと・召喚記録と観測記録7枚。
     */
    @GameTest(template = EMPTY)
    public static void floor15Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(15);
        check(helper, def != null && def.chapter() == 3 && "召喚装置の中枢".equals(def.name()), "15階の定義がないか、第3章の召喚装置の中枢ではありません");
        FloorFeatures fx = def.features();
        check(helper, fx.requires(FloorFeatures.SEAL_KNOTS) && fx.requires(FloorFeatures.SEAL_GUARDIANS),
                "15階の封印の条件が、結び門と名のある魔物ではありません");
        FloorFeatures.Nexus nexus = fx.nexus();
        check(helper, nexus != null && nexus.gates().size() == 3, "3つの結び門がありません");
        for (int i = 0; i < GATES.size(); i++) {
            FloorFeatures.KnotGate gate = nexus.gates().get(i);
            check(helper, GATES.get(i).equals(gate.id()) && !gate.name().isEmpty() && !gate.where().isEmpty(), "結び門の並びが違います：" + gate.id());
            check(helper, gate.pedestals().size() >= 1 && gate.knots().size() == 3 && gate.veil().getSize() > 1.0,
                    gate.name() + "に、結びの台・3つの結び目の灯・帳がそろっていません");
        }
        check(helper, nexus.need(1) == 1 && nexus.need(6) >= 2 && nexus.need(12) >= nexus.need(6) && nexus.need(18) <= 3,
                "要る結び目の数が、人数で増えていません：" + nexus.need(1) + "/" + nexus.need(6) + "/" + nexus.need(12));
        check(helper, nexus.cutSeconds() > 0 && nexus.veilCooldown() > 0 && nexus.pairRange() > CutService.RETIE_RANGE
                && nexus.pedestalRange() >= 3.0, "帳の断ち切り・もう一度は切られない秒・ふたりの距離・台の距離の数値がおかしい");
        check(helper, nexus.rims().size() == 2 && nexus.rimSeconds() > 0, "白の縁が2つないか、静寂の秒がありません");
        FloorFeatures.Observatory obs = nexus.observatory();
        check(helper, obs != null && obs.noah() != null, "異界観測所（白い岩壁・扉・くぼみ・星空を見上げるノアの所）がありません");
        check(helper, def.bossRoom() != null && AmemaruMod.id("executor").equals(def.bossRoom().boss()) && def.bossRoom().maxPlayers() == 18,
                "15階のボスが、最大18人のレイドの断絶の執行者ではありません");
        check(helper, jp.amemaru.lostconnection.tower.TowerService.namedGuardians(def).size() == 2, "15階の名のある魔物が2体ではありません");
        check(helper, fx.route().tablets().size() == 9 && fx.route().chases().size() == 1 && fx.route().defenses().size() == 1
                        && fx.route().restSpots().size() == 3 && fx.route().scatter() != null,
                "15階の石板9つ・追跡・防衛・休み処3つ・群れが散るがそろっていません");
        check(helper, fx.waypoints().size() == 2, "15階の中継の灯が2つではありません");
        int observations = 0;
        boolean summoning = false;
        for (FloorFeatures.Relic r : fx.relics()) {
            check(helper, NexusService.OBSERVATORY_OPEN.equals(r.requires()), "古代記録「" + r.id() + "」が、観測所の扉が開いてから読むものになっていません");
            if ("summoning".equals(r.id())) {
                summoning = AmemaruMod.id("f15_summoning").equals(r.record()) && NexusService.SUMMON_EVENT.toString().equals(r.event());
            } else if (r.id().startsWith("observation_")) {
                observations++;
            }
        }
        check(helper, summoning && observations == 7, "召喚記録の台座か、観測記録の板7枚がそろっていません：" + observations);
        for (String zone : List.of("landing", "cavern", "west", "east", "base", "rim", "bridge", "arena", "observatory", "hidden")) {
            check(helper, fx.storyZones().stream().anyMatch(z -> z.id().equals(zone)), "物語の場所 " + zone + " がありません");
        }
        helper.succeed();
    }

    /**
     * 断ち切り（ふたり）：ふたりとも断ち切られる（状態「断ち切り」）。ほかの人からの回復は届かない（自分の回復は届く）。ひとりだけ
     * しゃがんでも結び直せない。ふたりで近づいてしゃがみ、3秒（60 tick）触れ合うと結び直せる（UUID の小さいほうの番で数える）。
     */
    @GameTest(template = EMPTY, batch = "nexus_cut")
    public static void cutAndRetiePair(GameTestHelper helper) {
        FakePlayer a = fake(helper, "cut_a");
        FakePlayer b = fake(helper, "cut_b");
        PlayerData bData = setup(b);
        setup(a);
        try {
            CutService.cut(a, b, 400, "test");
            check(helper, CutService.isCut(a) && CutService.isCut(b) && a.hasEffect(ModEffects.CUT.get()) && b.hasEffect(ModEffects.CUT.get()),
                    "ふたりとも断ち切られません");
            check(helper, CutService.cutOf(a.getUUID()).kind() == CutService.Kind.PAIR && b.getUUID().equals(CutService.cutOf(a.getUUID()).partner()),
                    "断ち切りの相手が違います");
            check(helper, CutService.blocksSupport(b), "断ち切られた人に、ほかの人の回復と強化が届いてしまいます");
            bData.setHp(bData.getStats().maxHp() * 0.3);
            double before = bData.getHp();
            check(helper, HealService.healBySkill(a, b, 200.0) == 0.0 && Math.abs(bData.getHp() - before) < EPSILON,
                    "断ち切られた人に、ほかの人の回復が届きました");
            check(helper, HealService.healBySkill(b, b, 200.0) > 0.0, "断ち切られていても、自分の回復は届くはずです");
            long now = helper.getLevel().getGameTime();
            // ひとりだけしゃがんでも、結び直せない
            a.setShiftKeyDown(true);
            b.setShiftKeyDown(false);
            b.setPos(a.getX() + 1.0, a.getY(), a.getZ());
            for (int i = 0; i < CutService.RETIE_TICKS + 5; i++) {
                CutService.tickRetie(a, List.of(a, b), now + i);
                CutService.tickRetie(b, List.of(a, b), now + i);
            }
            check(helper, CutService.isCut(a) && CutService.isCut(b), "ひとりしかしゃがんでいないのに、結び直せました");
            // 離れていると、結び直せない
            b.setShiftKeyDown(true);
            b.setPos(a.getX() + CutService.RETIE_RANGE + 2.0, a.getY(), a.getZ());
            for (int i = 0; i < CutService.RETIE_TICKS + 5; i++) {
                CutService.tickRetie(a, List.of(a, b), now + i);
                CutService.tickRetie(b, List.of(a, b), now + i);
            }
            check(helper, CutService.isCut(a) && CutService.isCut(b), "離れているのに、結び直せました");
            // ふたりで近づいてしゃがむ：3秒で結び直す
            b.setPos(a.getX() + 1.0, a.getY(), a.getZ());
            int ticks = 0;
            while (CutService.isCut(a) && ticks < CutService.RETIE_TICKS * 3) {
                CutService.tickRetie(a, List.of(a, b), now + ticks);
                CutService.tickRetie(b, List.of(a, b), now + ticks);
                ticks++;
            }
            check(helper, !CutService.isCut(a) && !CutService.isCut(b) && !a.hasEffect(ModEffects.CUT.get()),
                    "ふたりでしゃがんでも、結び直せません");
            check(helper, ticks >= CutService.RETIE_TICKS - 1 && ticks <= CutService.RETIE_TICKS + 1,
                    "結び直しが3秒（" + CutService.RETIE_TICKS + " tick）ではありません：" + ticks);
            check(helper, !CutService.blocksSupport(b), "結び直したのに、まだ回復が届きません");
        } finally {
            CutService.uncut(a);
            CutService.uncut(b);
        }
        helper.succeed();
    }

    /** ひとりの断ち切り：しゃがみ続けると、6秒（120 tick）で自分の糸を結び直せる。全断絶は、そばのだれとでも結び直せる。 */
    @GameTest(template = EMPTY, batch = "nexus_cut")
    public static void cutAloneAndAny(GameTestHelper helper) {
        FakePlayer a = fake(helper, "alone_a");
        FakePlayer b = fake(helper, "alone_b");
        FakePlayer c = fake(helper, "alone_c");
        try {
            long now = helper.getLevel().getGameTime();
            CutService.cutAlone(a, 400, "test");
            check(helper, CutService.isCut(a) && CutService.cutOf(a.getUUID()).kind() == CutService.Kind.ALONE, "ひとりの断ち切りになりません");
            a.setShiftKeyDown(true);
            int ticks = 0;
            while (CutService.isCut(a) && ticks < CutService.SOLO_RETIE_TICKS * 2) {
                CutService.tickRetie(a, List.of(a), now + ticks);
                ticks++;
            }
            check(helper, !CutService.isCut(a) && ticks >= CutService.SOLO_RETIE_TICKS - 1 && ticks <= CutService.SOLO_RETIE_TICKS + 1,
                    "ひとりの結び直しが6秒（" + CutService.SOLO_RETIE_TICKS + " tick）ではありません：" + ticks);
            // 全断絶（3人）：b と c が結び直す。a は、まだ切れている
            CutService.cutAny(List.of(a, b, c), 400, "test_all");
            check(helper, CutService.isCut(a) && CutService.isCut(b) && CutService.isCut(c)
                    && CutService.cutOf(b.getUUID()).kind() == CutService.Kind.ANY, "全断絶で、みなが断ち切られません");
            a.setShiftKeyDown(false);
            b.setShiftKeyDown(true);
            c.setShiftKeyDown(true);
            b.setPos(a.getX() + 8.0, a.getY(), a.getZ());
            c.setPos(a.getX() + 9.0, a.getY(), a.getZ());
            ticks = 0;
            while (CutService.isCut(b) && ticks < CutService.RETIE_TICKS * 3) {
                CutService.tickRetie(b, List.of(a, b, c), now + ticks);
                CutService.tickRetie(c, List.of(a, b, c), now + ticks);
                ticks++;
            }
            check(helper, !CutService.isCut(b) && !CutService.isCut(c) && CutService.isCut(a), "全断絶で、そばのだれとでも結び直せません");
        } finally {
            CutService.uncut(a);
            CutService.uncut(b);
            CutService.uncut(c);
        }
        helper.succeed();
    }

    /**
     * ロスト状態：「届かぬ手」はどの回復も届かない（自分の回復も）。「孤立」は、ほかの人からの回復が届かず、そばにだれもいないと
     * 多く受ける（× 1.2）。「名奪い」はロスト状態のひとつ。絆は受けるダメージを減らし、与えるダメージを増やす。
     */
    @GameTest(template = EMPTY, batch = "nexus_lost")
    public static void lostStatesAndBond(GameTestHelper helper) {
        FakePlayer a = fake(helper, "lost_a");
        FakePlayer b = fake(helper, "lost_b");
        PlayerData aData = setup(a);
        setup(b);
        check(helper, LostService.states().contains(ModEffects.LOST_UNREACHED.get()) && LostService.states().contains(ModEffects.LOST_ISOLATION.get())
                && LostService.states().contains(ModEffects.LOST_NAMELESS.get()), "15階のロスト状態（届かぬ手・孤立・名奪い）が、ロスト状態の一覧にありません");
        aData.setHp(aData.getStats().maxHp() * 0.3);
        a.addEffect(new MobEffectInstance(ModEffects.LOST_UNREACHED.get(), 200, 0));
        double before = aData.getHp();
        check(helper, HealService.healBySkill(a, a, 200.0) == 0.0 && HealService.healBySkill(b, a, 200.0) == 0.0
                && Math.abs(aData.getHp() - before) < EPSILON, "「届かぬ手」なのに、回復が届きました");
        a.removeEffect(ModEffects.LOST_UNREACHED.get());
        check(helper, HealService.healBySkill(a, a, 200.0) > 0.0, "「届かぬ手」が消えても、回復が届きません");
        long now = helper.getLevel().getGameTime();
        double plain = CombatBonuses.incoming(a, aData, null, now);
        a.addEffect(new MobEffectInstance(ModEffects.LOST_ISOLATION.get(), 200, 0));
        check(helper, CutService.blocksSupport(a) && HealService.healBySkill(b, a, 200.0) == 0.0, "「孤立」なのに、ほかの人の回復が届きました");
        check(helper, CutService.isolatedAlone(a) && Math.abs(CombatBonuses.incoming(a, aData, null, now) - plain * CutService.ISOLATION_TAKEN) < 1.0E-3,
                "ひとりの「孤立」が、多く受けません");
        a.removeEffect(ModEffects.LOST_ISOLATION.get());
        a.addEffect(new MobEffectInstance(ModEffects.PAIR_BOND.get(), 200, 0));
        check(helper, CombatBonuses.incoming(a, aData, null, now) < plain - 1.0E-3, "絆があっても、受けるダメージが減りません");
        a.removeEffect(ModEffects.PAIR_BOND.get());
        helper.succeed();
    }

    /**
     * 結び門：帳をくぐると断ち切られる（そばに人がいれば、その人と。いなければひとり）。結び目は、同じふたりで一度だけ。要る数がともると
     * 門が開く（その日のうち）。進行日が変わると、結び目は消えて門は閉じる。管理者は開けられる。HUD に出すようす。
     */
    @GameTest(template = EMPTY, batch = "nexus_gates", timeoutTicks = 100)
    public static void knotGates(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(15);
        check(helper, def != null && def.features().nexus() != null, "15階の結び門がありません");
        FloorFeatures.Nexus nexus = def.features().nexus();
        FakePlayer a = fake(helper, "gate_a");
        FakePlayer b = fake(helper, "gate_b");
        NexusService.onDayChanged(server);
        try {
            check(helper, !NexusService.allOpen(server, def) && NexusService.count(server, def)[0] == 0 && NexusService.count(server, def)[1] == 3,
                    "何もしていないのに、結び門が開いています");
            CompoundTag hud = NexusService.state(server, def);
            check(helper, hud.getList("gates", Tag.TAG_COMPOUND).size() == 3, "HUD に出す結び門のようすが違います：" + hud);
            // 帳をくぐる（そばに b）→ ふたりとも断ち切られる
            FloorFeatures.KnotGate first = nexus.gate("first");
            b.setPos(a.getX() + 2.0, a.getY(), a.getZ());
            NexusService.passVeil(server, def, nexus, first, a, List.of(a, b), helper.getLevel().getGameTime());
            check(helper, CutService.isCut(a) && CutService.isCut(b) && b.getUUID().equals(CutService.cutOf(a.getUUID()).partner()),
                    "帳をくぐっても、そばの人と断ち切られません");
            CutService.uncut(a);
            CutService.uncut(b);
            // そばにだれもいなければ、ひとり
            b.setPos(a.getX() + nexus.pairRange() + 4.0, a.getY(), a.getZ());
            NexusService.passVeil(server, def, nexus, first, a, List.of(a, b), helper.getLevel().getGameTime());
            check(helper, CutService.isCut(a) && !CutService.isCut(b) && CutService.cutOf(a.getUUID()).kind() == CutService.Kind.ALONE,
                    "そばにだれもいないのに、ひとりの断ち切りになりません");
            CutService.uncut(a);
            // 結び目（ひとりのときは1つで開く）
            check(helper, NexusService.tieAdmin(server, def, "first", "pair_1"), "結び目をともせません");
            check(helper, NexusService.Data.get(server).isOpen(15, "first") && !NexusService.allOpen(server, def),
                    "要る数の結び目がともっても、第一の結び門が開かないか、ほかの門まで開きました");
            check(helper, !NexusService.tieAdmin(server, def, "first", "pair_2"), "開いた門に、まだ結び目をともせます");
            check(helper, !NexusService.tieAdmin(server, def, "nothing", "pair_1"), "ない門に結び目をともせました");
            NexusService.onDayChanged(server);
            check(helper, !NexusService.Data.get(server).isOpen(15, "first") && NexusService.Data.get(server).lit(15, "first") == 0,
                    "進行日が変わっても、結び門が閉じません");
            // 同じふたりの結び目は、一度だけ
            NexusService.Data data = NexusService.Data.get(server);
            check(helper, data.tie(15, "west", "same") && !data.tie(15, "west", "same") && data.lit(15, "west") == 1,
                    "同じふたりの結び目を、二度ともせました");
            NexusService.onDayChanged(server);
            NexusService.solve(server, def, null);
            check(helper, NexusService.allOpen(server, def) && NexusService.openBits(server, def) == 7, "管理者が開けても、3つの門が開きません");
        } finally {
            CutService.uncut(a);
            CutService.uncut(b);
            NexusService.onDayChanged(server);
            NexusService.clearVeiled();
        }
        helper.succeed();
    }

    /** 断絶の刃：決めたふたりのあいだで糸を断つ（ふたりとも断ち切られる。ひとりならその人だけ）。 */
    @GameTest(template = EMPTY, batch = "nexus_enemies")
    public static void severingBladeSevers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.SEVERING_BLADE.get());
        check(helper, def != null && def.floor() == 15 && def.skills().containsKey("slash") && def.skills().containsKey("sever"),
                "断絶の刃の定義がないか、技（slash・sever）がありません");
        SeveringBlade blade = spawn(helper, ModEntities.SEVERING_BLADE.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer a = fake(helper, "blade_a");
        FakePlayer b = fake(helper, "blade_b");
        try {
            blade.testSever(a, b);
            check(helper, blade.landSever() == 2 && CutService.isCut(a) && CutService.isCut(b), "断絶の刃が、ふたりの糸を断ちません");
            CutService.uncut(a);
            CutService.uncut(b);
            blade.testSever(a, null);
            check(helper, blade.landSever() == 1 && CutService.isCut(a) && CutService.cutOf(a.getUUID()).kind() == CutService.Kind.ALONE,
                    "ひとりのとき、その人の糸を断ちません");
        } finally {
            CutService.uncut(a);
            CutService.uncut(b);
            blade.discard();
        }
        helper.succeed();
    }

    /** 無垢の歩哨：そばに2体以上いると、受けるダメージが減る（隊列）。白の閃きは、前の扇の人に「名奪い」。 */
    @GameTest(template = EMPTY, batch = "nexus_enemies", timeoutTicks = 60)
    public static void innocentSentryFormationAndFlash(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.INNOCENT_SENTRY.get());
        check(helper, def != null && def.floor() == 15 && def.skills().containsKey("thrust") && def.skills().containsKey("flash"),
                "無垢の歩哨の定義がないか、技（thrust・flash）がありません");
        InnocentSentry lone = spawn(helper, ModEntities.INNOCENT_SENTRY.get().create(level), new Vec3(1.5, 1.0, 1.5));
        check(helper, Math.abs(lone.damageTakenMultiplier(null) - 1.0) < EPSILON, "ひとりの歩哨が、隊列の守りを受けています");
        InnocentSentry s2 = spawn(helper, ModEntities.INNOCENT_SENTRY.get().create(level), new Vec3(2.5, 1.0, 1.5));
        InnocentSentry s3 = spawn(helper, ModEntities.INNOCENT_SENTRY.get().create(level), new Vec3(1.5, 1.0, 2.5));
        FakePlayer front = fake(helper, "flash_front");
        FakePlayer back = fake(helper, "flash_back");
        helper.runAfterDelay(2, () -> {
            check(helper, lone.formation() >= 2 && lone.damageTakenMultiplier(null) < 1.0 - EPSILON, "隊列の歩哨が、受けるダメージを減らしません");
            // 前（南：向き 0）に1人、後ろに1人
            lone.setYRot(0.0F);
            lone.setYBodyRot(0.0F);
            lone.setYHeadRot(0.0F);
            front.setPos(lone.getX(), lone.getY(), lone.getZ() + 3.0);
            back.setPos(lone.getX(), lone.getY(), lone.getZ() - 3.0);
            int hit = lone.testFlash(List.of(front, back));
            check(helper, hit == 1 && front.hasEffect(ModEffects.LOST_NAMELESS.get()) && !back.hasEffect(ModEffects.LOST_NAMELESS.get()),
                    "白の閃きが、前の人だけに「名奪い」をかけません：" + hit);
            lone.discard();
            s2.discard();
            s3.discard();
            helper.succeed();
        });
    }

    /** 観測装置の暴走体：観測の光を浴びた人は「孤立」と「届かぬ手」。 */
    @GameTest(template = EMPTY, batch = "nexus_enemies")
    public static void runawayObserverIsolates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.RUNAWAY_OBSERVER.get());
        check(helper, def != null && def.floor() == 15 && def.skills().containsKey("needle") && def.skills().containsKey("observe"),
                "観測装置の暴走体の定義がないか、技（needle・observe）がありません");
        RunawayObserver observer = spawn(helper, ModEntities.RUNAWAY_OBSERVER.get().create(level), new Vec3(1.5, 2.0, 1.5));
        FakePlayer a = fake(helper, "observe_a");
        observer.testObserve(List.of(a));
        check(helper, observer.landObserve() == 1 && a.hasEffect(ModEffects.LOST_ISOLATION.get()) && a.hasEffect(ModEffects.LOST_UNREACHED.get()),
                "観測の光で、「孤立」と「届かぬ手」になりません");
        observer.discard();
        helper.succeed();
    }

    /**
     * 15階のアクセサリー（12月1日）：作る6つ（第3世代・アンコモン・熟練度5・台座布）と、名のある魔物のレアのお守り2つ（5%）と、
     * 祈願の★4の2つ（floor15Wish）。
     * 白鋏の糸留めは、執行者の全断絶のあとの絆を長く続かせる。選ぶ宝箱（道具箱）と奥の宝箱に、15階の品が入る（14階の品ではなく）。
     */
    @GameTest(template = EMPTY, batch = "nexus_gates")
    public static void floor15Accessories(GameTestHelper helper) {
        int floor15 = 0;
        for (net.minecraft.world.item.Item item : ForgeRegistries.ITEMS.getValues()) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = jp.amemaru.lostconnection.accessory.AccessoryDefs.get(item);
            if (def != null && def.floor() == 15) {
                floor15++;
            }
        }
        // 15階の祈願の★4（結び手の指輪・ひとつ星のお守り）の2で10
        // 12月7日（その19の3の5）：23章のユニーク「断ち切れぬ糸巻き」（執行者の初撃破レイドの偉業。15階）で11
        check(helper, floor15 == 11, "15階のアクセサリーが11（作る6つ・レアのお守り2つ・祈願の★4の2つ・ユニークの糸巻き）ではありません：" + floor15);
        jp.amemaru.lostconnection.accessory.AccessoryDef knot = accessory("shear_knot_charm");
        check(helper, knot != null && knot.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && knot.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.BOND_KEEP
                                && Math.abs(e.percent() - 50.0) < 1.0e-6),
                "白鋏の糸留めの効き目が「絆が続く時間 +50%」ではありません");
        check(helper, knot.effects().get(0).describe().getString().contains("結び直してできた絆が続く時間 +50%"),
                "白鋏の糸留めの説明文がありません：" + knot.effects().get(0).describe().getString());
        jp.amemaru.lostconnection.accessory.AccessoryDef lens = accessory("prime_lens_charm");
        check(helper, lens != null && lens.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && lens.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LOST_RESIST
                                && Math.abs(e.percent() - 30.0) < 1.0e-6),
                "主観測機の瞳の効き目が「ロスト耐性 +30%」ではありません");
        String[][] named = {{"shear_puppet", "shear_knot_charm"}, {"prime_observer", "prime_lens_charm"}};
        for (String[] pair : named) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(pair[0]));
            check(helper, def != null && def.rare().stream()
                            .anyMatch(r -> r.item().getPath().equals(pair[1]) && Math.abs(r.chance() - 5.0) < 1.0e-6),
                    pair[0] + "（名のある魔物）が、レアのお守り " + pair[1] + " を5%で落としません");
        }
        List<jp.amemaru.lostconnection.workshop.WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager()
                .getAllRecipesFor(jp.amemaru.lostconnection.workshop.ModRecipes.WORKSHOP_TYPE.get());
        String[] crafted = {"stargazer_battle_ring", "stargazer_wisdom_ring", "prism_necklace", "retied_thread_bracelet", "orrery_charm",
                "seven_star_clasp"};
        for (String name : crafted) {
            check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name)), name + " のレシピがありません");
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(name);
            check(helper, def != null && def.floor() == 15 && def.generation() == 3
                            && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNCOMMON,
                    name + " が、15階（第3世代）のアンコモンのアクセサリーではありません");
        }
        jp.amemaru.lostconnection.accessory.AccessoryDef clasp = accessory("seven_star_clasp");
        check(helper, clasp != null && clasp.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CLASP,
                "七つ星の留め具が、留め具の枠のアクセサリーではありません");
        for (String table : new String[]{"chests/floor15_choice_tools", "chests/floor15_deep"}) {
            String text = resourceText(helper, AmemaruMod.id("loot_tables/" + table + ".json"));
            check(helper, text.contains("amemaru:prism_necklace") && text.contains("amemaru:seven_star_clasp")
                    && !text.contains("amemaru:subject_tag_necklace"), table + " に15階のアクセサリーが入っていません（14階の品のまま）");
        }
        helper.succeed();
    }

    /**
     * 白鋏の糸留め（12月1日。15階のレアのお守り）：お守りの枠に付けると、執行者の全断絶のあとに結び直してできた絆が 1.5 倍続く
     * （30秒が45秒）。外すと、もとの長さに戻る。
     */
    @GameTest(template = EMPTY, batch = "nexus_boss")
    public static void bondKeepCharm(GameTestHelper helper) {
        FakePlayer player = fake(helper, "bond_charm");
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charm =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charm != null, "お守りの枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef knot = accessory("shear_knot_charm");
        check(helper, knot != null, "白鋏の糸留めの定義がありません");
        try {
            charm.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.bondKeep(player) < 1.0e-6 && Executor.bondTicks(600, player) == 600,
                    "何も付けていないのに、絆が長く続きます");
            net.minecraft.world.item.ItemStack stack =
                    new net.minecraft.world.item.ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("shear_knot_charm").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, knot, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(15L), false, null, 1);
            charm.getStacks().setStackInSlot(0, stack);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.bondKeep(player) - 50.0) < 1.0e-6,
                    "白鋏の糸留めで、絆が +50% になりません：" + jp.amemaru.lostconnection.equipment.GearEffects.bondKeep(player));
            check(helper, Executor.bondTicks(600, player) == 900, "白鋏の糸留めを付けた絆が、45秒続きません：" + Executor.bondTicks(600, player));
            charm.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            check(helper, Executor.bondTicks(600, player) == 600, "糸留めを外しても、絆が長いままです");
        } finally {
            charm.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
        }
        helper.succeed();
    }

    /**
     * 15階の祈願（12月1日）：中枢の祈願と祈願札。★5は星結びの弓（アーチャー・Lv66・いつも上限・本人専用のユニーク・GeckoLib）で、
     * 10ブロック以内の違うパーティ（またはパーティなし）の味方1人ごとに与えるダメージ +4%・ロストの魔物に +15%。固有スキル「七星結び」は、敵から敵へ6回跳ぶ矢
     * （つなぎ）で、足止めと星の印。★4は結び手の指輪（結び直し −25%）とひとつ星のお守り（ひとりのとき −5%）。★3に15階の素材。
     */
    @GameTest(template = EMPTY, batch = "nexus_gates")
    public static void floor15Wish(GameTestHelper helper) {
        jp.amemaru.lostconnection.gacha.GachaRules.Banner banner = jp.amemaru.lostconnection.gacha.GachaRules.current().bannerOfFloor(15);
        check(helper, banner != null && "nexus".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_nexus"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "15階の祈願（中枢の祈願と祈願札）がありません");
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id("star_tie_bow")),
                "15階の祈願の★5が、星結びの弓ではありません");
        jp.amemaru.lostconnection.equipment.EquipmentDef weapon =
                jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("star_tie_bow"));
        check(helper, weapon != null && weapon.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNIQUE && weapon.fixed()
                        && weapon.binding() == jp.amemaru.lostconnection.equipment.EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 66 && weapon.jobs().contains(AmemaruMod.id("archer")),
                "星結びの弓が、Lv66・アーチャーの、いつも上限・本人専用のユニーク武器ではありません");
        check(helper, weapon.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.KINDRED_POWER
                        && Math.abs(e.percent() - 4.0) < EPSILON && Math.abs(e.threshold() - 10.0) < EPSILON)
                        && weapon.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LOST_BANE
                        && Math.abs(e.percent() - 15.0) < EPSILON),
                "星結びの弓の特殊効果が、10ブロック以内の違うパーティの味方1人ごとに +4% と、ロストの魔物に +15% ではありません");
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("star_tie_bow")) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                "星結びの弓が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        jp.amemaru.lostconnection.equipment.UniqueSkillDef skill =
                jp.amemaru.lostconnection.equipment.UniqueSkills.forItem(AmemaruMod.id("star_tie_bow"));
        check(helper, skill != null && "unique_star_tie".equals(skill.skill().fx())
                        && skill.skill().delivery().type() == jp.amemaru.lostconnection.job.def.DeliveryDef.Type.CHAIN
                        && skill.skill().delivery().jumps(1) == 6,
                "星結びの弓の固有スキル「七星結び」（敵から敵へ6回跳ぶ矢）がありません");
        List<jp.amemaru.lostconnection.job.def.EffectDef> effects = skill.skill().effects();
        for (jp.amemaru.lostconnection.job.def.EffectDef.Type type : List.of(jp.amemaru.lostconnection.job.def.EffectDef.Type.DAMAGE,
                jp.amemaru.lostconnection.job.def.EffectDef.Type.ROOT, jp.amemaru.lostconnection.job.def.EffectDef.Type.MARK)) {
            check(helper, effects.stream().anyMatch(e -> e.type() == type), "七星結びに、" + type + " がありません");
        }
        check(helper, skill.skill().cooldown(1) == 40 && skill.skill().mpCost(1) == 32, "七星結びが、MP32・40秒ではありません");
        int accessories = 0;
        for (jp.amemaru.lostconnection.gacha.GachaRules.Entry entry : banner.pool(4)) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == 15 && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.LEGENDARY,
                        entry.item() + " が、15階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "15階の祈願の★4のアクセサリーが2つ（結び手の指輪とひとつ星のお守り）ではありません：" + accessories);
        jp.amemaru.lostconnection.accessory.AccessoryDef ring = accessory("retie_ring");
        check(helper, ring != null && ring.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.RING && ring.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.QUICK_RETIE
                                && Math.abs(e.percent() - 25.0) < EPSILON),
                "結び手の指輪の効き目が「結び直しにかかる時間 −25%」ではありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef charm = accessory("lone_star_charm");
        check(helper, charm != null && charm.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM && charm.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LONE_GUARD
                                && Math.abs(e.percent() - 5.0) < EPSILON && Math.abs(e.threshold() - 6.0) < EPSILON),
                "ひとつ星のお守りの効き目が「まわり6ブロックに味方がいないとき −5%」ではありません");
        String ringText = net.minecraft.network.chat.Component.translatable("item.amemaru.retie_ring.effect").getString();
        String charmText = net.minecraft.network.chat.Component.translatable("item.amemaru.lone_star_charm.effect").getString();
        check(helper, ringText.contains("結び直しにかかる時間 −25%") && ringText.contains("合わせて −50%まで"),
                "結び手の指輪の説明文がありません：" + ringText);
        check(helper, charmText.contains("受けるダメージ −5%") && charmText.contains("いちばん大きいものが効く"),
                "ひとつ星のお守りの説明文がありません：" + charmText);
        check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id("severed_thread"))),
                "15階の祈願の★3に、15階の素材（断たれた糸）がありません");
        helper.succeed();
    }

    /**
     * 結び手の指輪（12月1日。15階の祈願の★4）：指輪の枠に付けると、結び直し（断ち切りとロスト状態）が 25% 早くなる（3秒が2.25秒・
     * ひとりの断ち切りの6秒が4.5秒）。相手が付けていても早くなる。外すと、もとの早さに戻る。
     */
    @GameTest(template = EMPTY, batch = "nexus_boss")
    public static void retieRingQuickRetie(GameTestHelper helper) {
        FakePlayer player = fake(helper, "retie_ring");
        FakePlayer partner = fake(helper, "retie_ring_b");
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler rings =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.RING.curiosId());
        check(helper, rings != null, "指輪の枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("retie_ring");
        check(helper, def != null, "結び手の指輪の定義がありません");
        try {
            for (int i = 0; i < rings.getStacks().getSlots(); i++) {
                rings.getStacks().setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
            check(helper, CutService.retieTicks(player, partner, false) == CutService.RETIE_TICKS
                    && LostService.retieNeedTicks(player, partner) == LostService.RETIE_TICKS, "何も付けていないのに、結び直しが早くなっています");
            net.minecraft.world.item.ItemStack stack =
                    new net.minecraft.world.item.ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("retie_ring").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(15L), false, null, 1);
            rings.getStacks().setStackInSlot(0, stack);
            double quick = jp.amemaru.lostconnection.equipment.GearEffects.quickRetie(player, null);
            check(helper, Math.abs(quick - 0.25) < EPSILON, "結び手の指輪で、結び直しが −25% になりません：" + quick);
            check(helper, CutService.retieTicks(player, partner, false) == 45 && LostService.retieNeedTicks(player, partner) == 45,
                    "結び手の指輪を付けた結び直しが、2.25秒になりません：" + CutService.retieTicks(player, partner, false) + "・"
                            + LostService.retieNeedTicks(player, partner));
            check(helper, CutService.retieTicks(partner, player, false) == 45, "相手が付けているのに、結び直しが早くなりません");
            check(helper, CutService.retieTicks(player, null, true) == 90,
                    "ひとりの断ち切りの結び直しが、4.5秒になりません：" + CutService.retieTicks(player, null, true));
            rings.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            check(helper, CutService.retieTicks(player, partner, false) == CutService.RETIE_TICKS, "指輪を外しても、結び直しが早いままです");
        } finally {
            rings.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
        }
        helper.succeed();
    }

    /**
     * ひとつ星のお守り（12月1日。15階の祈願の★4）：お守りの枠に付けると、まわり6ブロックに味方がいないとき、受けるダメージ −5%。
     * 執行者の糸衣の「孤の守り」（−10%）とは重ならず、大きいほう（−10%）だけが効く。外すと効かない。
     */
    @GameTest(template = EMPTY, batch = "nexus_boss")
    public static void loneStarCharmGuard(GameTestHelper helper) {
        FakePlayer player = fake(helper, "lone_star");
        FakePlayer ally = fake(helper, "lone_star_b");
        PlayerData data = setup(player);
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charms =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charms != null, "お守りの枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("lone_star_charm");
        check(helper, def != null, "ひとつ星のお守りの定義がありません");
        try {
            for (int i = 0; i < charms.getStacks().getSlots(); i++) {
                charms.getStacks().setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
            double base = jp.amemaru.lostconnection.equipment.GearEffects.incomingMultiplier(player, data);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.loneGuard(player, data, List.of(player)) < EPSILON,
                    "何も付けていないのに、ひとりの守りが効いています");
            net.minecraft.world.item.ItemStack stack =
                    new net.minecraft.world.item.ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("lone_star_charm").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(15L), false, null, 1);
            charms.getStacks().setStackInSlot(0, stack);
            double alone = jp.amemaru.lostconnection.equipment.GearEffects.loneGuard(player, data, List.of(player));
            check(helper, Math.abs(alone - 5.0) < EPSILON, "ひとりなのに、−5% になりません：" + alone);
            ally.setPos(player.getX() + 3.0, player.getY(), player.getZ());
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.loneGuard(player, data, List.of(player, ally)) < EPSILON,
                    "そばに味方がいるのに、ひとりの守りが効いています");
            ally.setPos(player.getX() + 9.0, player.getY(), player.getZ());
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.loneGuard(player, data, List.of(player, ally)) - 5.0) < EPSILON,
                    "遠い味方を数えています");
            // 自動テストの人は世界の人の一覧にいないので、受けるダメージの倍率は「ひとり」のときになる
            double guarded = jp.amemaru.lostconnection.equipment.GearEffects.incomingMultiplier(player, data);
            check(helper, Math.abs(guarded - base * 0.95) < 1.0e-4, "ひとりのとき、受けるダメージが −5% になりません：" + base + " → " + guarded);
            // 執行者の糸衣（孤の守り −10%）と重ねても、大きいほうの −10% だけ
            jp.amemaru.lostconnection.equipment.EquipmentDef mantleDef =
                    jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("executor_knight_mantle"));
            check(helper, mantleDef != null, "執行者の糸衣（重鎧）の定義がありません");
            net.minecraft.world.item.ItemStack mantle = new net.minecraft.world.item.ItemStack(
                    jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("executor_knight_mantle").get());
            jp.amemaru.lostconnection.equipment.GearData.roll(mantle, mantleDef, jp.amemaru.lostconnection.equipment.EquipmentDefs.server().rules(),
                    net.minecraft.util.RandomSource.create(1L), jp.amemaru.lostconnection.equipment.Rarity.EPIC, false, null);
            LevelService.setLevel(player, data, 64);
            jp.amemaru.lostconnection.job.JobService.setJobForced(player, data,
                    jp.amemaru.lostconnection.job.def.SkillRegistry.get().job(AmemaruMod.id("knight")));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, mantle);
            LevelService.recompute(player, data);
            double both = jp.amemaru.lostconnection.equipment.GearEffects.loneGuard(player, data, List.of(player));
            check(helper, Math.abs(both - 10.0) < EPSILON, "糸衣とお守りの守りが、大きいほうの −10% になりません：" + both);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY);
            LevelService.recompute(player, data);
            charms.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.loneGuard(player, data, List.of(player)) < EPSILON,
                    "お守りを外しても、ひとりの守りが効いています");
        } finally {
            charms.getStacks().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY);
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

    /**
     * 執行者シリーズ（12月1日。0-A 21章「15階のレア」）：職業ごとに武器1（結び手の刃）と防具一式4（糸衣に孤の守り・一式の効果）。
     * 武器4%・防具3%。自分の職業の品だけを引く。武器は GeckoLib で描く武器。
     */
    @GameTest(template = EMPTY, batch = "nexus_boss")
    public static void executorGearIsPerJob(GameTestHelper helper) {
        EnemyDef boss = EnemyDefs.get(AmemaruMod.id("executor"));
        check(helper, boss != null, "断絶の執行者の定義がありません");
        long matched = boss.rare().stream().filter(EnemyDef.RareDrop::jobMatch).count();
        check(helper, matched == 30, "執行者シリーズ（職業ごとの武器1と防具一式4）が30ではありません：" + matched);
        for (String job : List.of("knight", "wizard", "healer", "archer", "rogue", "monk")) {
            int weapons = 0;
            int mantles = 0;
            java.util.Set<jp.amemaru.lostconnection.equipment.GearSlot> armor =
                    java.util.EnumSet.noneOf(jp.amemaru.lostconnection.equipment.GearSlot.class);
            for (EnemyDef.RareDrop rare : boss.rare()) {
                jp.amemaru.lostconnection.equipment.EquipmentDef gear = jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(rare.item());
                if (!rare.jobMatch() || gear == null || !gear.jobs().contains(AmemaruMod.id(job))) {
                    continue;
                }
                check(helper, gear.rare() && gear.requiredLevel() == 64 && gear.generation() == 3,
                        rare.item() + " が、Lv64・第3世代のレア（エピック）ではありません");
                if (gear.slot() == jp.amemaru.lostconnection.equipment.GearSlot.WEAPON) {
                    check(helper, Math.abs(rare.chance() - 4.0) < 1.0e-6, rare.item() + " の確率が4%ではありません");
                    check(helper, ForgeRegistries.ITEMS.getValue(rare.item()) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                            rare.item() + " が、GeckoLib で描く武器になっていません");
                    weapons += gear.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.RETIE_EDGE)
                            ? 1 : 0;
                    continue;
                }
                check(helper, Math.abs(rare.chance() - 3.0) < 1.0e-6, rare.item() + " の確率が3%ではありません");
                check(helper, gear.setEffects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.DAMAGE_REDUCTION),
                        rare.item() + " に、一式の効果（被ダメージ減）がありません");
                check(helper, ForgeRegistries.ITEMS.getValue(rare.item()) instanceof jp.amemaru.lostconnection.item.AmemaruArmorItem piece
                        && piece.series().equals("executor_" + job), rare.item() + " が、執行者シリーズの防具として登録されていません");
                armor.add(gear.slot());
                if (gear.slot() == jp.amemaru.lostconnection.equipment.GearSlot.CHEST
                        && gear.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LONE_GUARD)) {
                    mantles++;
                }
            }
            check(helper, weapons == 1 && mantles == 1 && armor.size() == 4,
                    job + " の執行者シリーズが、武器1（結び手の刃）と防具一式（頭・糸衣〈孤の守り〉・脚・足）ではありません");
        }
        // 断ち鋏の双剣・結び直しの外套（20章）も、ひきつづき3%（職業を問わず引く）
        for (String rare : List.of("severing_shears", "retie_mantle")) {
            check(helper, boss.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id(rare)) && !r.jobMatch()
                    && Math.abs(r.chance() - 3.0) < 1.0e-6), rare + " が、3%で落ちません");
        }
        FakePlayer player = fake(helper, "exec_gear_job");
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        net.minecraft.resources.ResourceLocation before = data.getCombatJob();
        data.setCombatJob(AmemaruMod.id("rogue"));
        check(helper, jp.amemaru.lostconnection.loot.DropService.forJob(AmemaruMod.id("executor_daggers"), data)
                        && !jp.amemaru.lostconnection.loot.DropService.forJob(AmemaruMod.id("executor_staff"), data),
                "ローグが、ローグの執行者シリーズだけを引くようになっていません");
        data.setCombatJob(before);
        helper.succeed();
    }

    /**
     * 追跡のできごと「星図を抱えた観測装置」（12月1日）：観測装置の暴走体は、巣へ逃げる敵（DenRunner）。だれも狙わず、だれもいないと
     * 逃げださない。傷つくと、巣（休み台）へ飛んで逃げる（14階のレンズを抱えた警報ドローンと同じ）。
     */
    @GameTest(template = EMPTY, batch = "nexus_enemies", timeoutTicks = 120)
    public static void chartObserverFleesToDen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(15);
        check(helper, def != null, "15階の定義がありません");
        jp.amemaru.lostconnection.tower.FloorRoute.Chase chase = def.features().route().chases().stream()
                .filter(c -> c.id().equals("chart_observer")).findFirst().orElse(null);
        check(helper, chase != null, "追跡のできごと「星図を抱えた観測装置」がありません");
        FakePlayer player = fake(helper, "chart");
        RunawayObserver observer = ModEntities.RUNAWAY_OBSERVER.get().create(level);
        check(helper, observer != null, "観測装置の暴走体を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        observer.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        observer.setVariant(chase.variant());
        net.minecraft.core.BlockPos den = net.minecraft.core.BlockPos.containing(at.add(16.0, 0.0, 0.0));
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        observer.setDen(den, chase.notice());
        level.addFreshEntity(observer);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            observer.setTarget(player);
            check(helper, observer.getTarget() == null, "星図を抱えた観測装置が、人を狙いました");
            check(helper, !observer.running(), "だれもいないのに、観測装置が逃げだしました");
            start[0] = observer.position().distanceTo(Vec3.atCenterOf(den));
            observer.setEnemyHp(observer.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = observer.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, observer.isAlive() && now < start[0] - 1.5, "傷ついても、観測装置が巣へ逃げません：" + start[0] + " → " + now);
            observer.discard();
            helper.succeed();
        });
    }

    /**
     * 断絶の執行者：断ち切り（ふたり）・名を奪う（みなに「名奪い」）・孤立の檻（ひとりのときは中から叩いて開く。3人なら外から2人で
     * 開く）・全断絶（みな断ち切られ、結び直すと絆。そろうと鎧が崩れ、多く受け、全断絶の断ち切りはほどける）。檻のしくじりの一撃は、
     * 大技より強い。段階は70%と40%。
     */
    @GameTest(template = EMPTY, batch = "nexus_boss", timeoutTicks = 200)
    public static void executorMechanics(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.EXECUTOR.get());
        check(helper, def != null && def.floor() == 15 && def.pity() && def.raid(), "断絶の執行者の定義がないか、15階のレイドのボスになっていません");
        for (String name : Executor.SKILLS) {
            check(helper, def.skills().containsKey(name), "断絶の執行者の技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("volley") && def.skills().containsKey("nova"), "全員を狙う技の定義がありません");
        check(helper, def.skill("nova", 0, 0, 0, 0).power() < def.skill("cage", 0, 0, 0, 0).power(),
                "檻が閉じきったときの一撃が、大技より強くなっていません");
        Executor boss = spawn(helper, ModEntities.EXECUTOR.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer a = fake(helper, "exec_a");
        FakePlayer b = fake(helper, "exec_b");
        FakePlayer c = fake(helper, "exec_c");
        Vec3 lo = boss.position().add(-8.0, 0.0, -8.0);
        Vec3 hi = boss.position().add(8.0, 0.0, 8.0);
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, lo, hi);
        helper.startSequence().thenIdle(6).thenWaitUntil(() -> check(helper, ChunkHold.ready(level, lo, hi), "檻の出る所の区画が、読みこまれません"))
                .thenExecute(() -> {
            check(helper, boss.boneToggles().getOrDefault("armor", false) && !boss.boneToggles().getOrDefault("armor_broken", true),
                    "はじめから、鎧が崩れています");
            boss.testTargets(List.of(a, b, c));
            // 断ち切り（ふたり）
            boss.testSever(a, b);
            check(helper, CutService.isCut(a) && CutService.isCut(b) && !CutService.isCut(c) && boss.severs() == 1, "執行者の断ち切りが、ふたりを断ちません");
            CutService.uncut(a);
            CutService.uncut(b);
            // 名を奪う
            boss.stealNames(level);
            check(helper, a.hasEffect(ModEffects.LOST_NAMELESS.get()) && c.hasEffect(ModEffects.LOST_NAMELESS.get()) && boss.namelessCount() == 1,
                    "名を奪うで、みなが「名奪い」になりません");
            // 孤立の檻（3人：外から2人で開く）
            check(helper, boss.startCage(level, a) && boss.caged() == a && a.hasEffect(ModEffects.LOST_ISOLATION.get()), "孤立の檻に閉じこめません");
        }).thenIdle(2).thenExecute(() -> {
            ExecutorCage cage = boss.cageEntity();
            check(helper, cage != null && cage.prisoner() == a && cage.need() == 2, "檻がないか、外から叩く人の数が2ではありません");
            b.setPos(cage.getX() + 2.5, cage.getY(), cage.getZ());
            c.setPos(cage.getX() - 2.5, cage.getY(), cage.getZ());
            cage.hitBy(level, b);
            check(helper, !cage.opened() && cage.hitters() == 1, "ひとりが叩いただけで、檻が開きました");
            cage.hitBy(level, b);
            check(helper, !cage.opened() && cage.hitters() == 1, "同じ人が二度叩いて、数が増えました");
            cage.hitBy(level, c);
            check(helper, cage.opened() && boss.caged() == null && boss.cagesOpened() == 1 && !a.hasEffect(ModEffects.LOST_ISOLATION.get()),
                    "外から2人で叩いても、檻が開きません");
            // 全断絶（3人：絆が2つで、鎧が崩れる）
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.39);
        }).thenIdle(3).thenExecute(() -> {
            check(helper, boss.phase() == 3, "HP39%で、第3段階になりません：" + boss.phase());
            boss.startAllSever(level);
            check(helper, boss.allSevering() && boss.bondsNeeded() == 2 && CutService.isCut(a) && CutService.isCut(b) && CutService.isCut(c),
                    "全断絶で、みなが断ち切られないか、要る絆が2ではありません：" + boss.bondsNeeded());
            boss.onRetied(level, a, b);
            check(helper, boss.bonds() == 1 && !boss.broken() && a.hasEffect(ModEffects.PAIR_BOND.get()), "結び直しで、絆ができません");
            boss.onRetied(level, b, a);
            check(helper, boss.bonds() == 1, "同じふたりの絆が、二つ数えられました");
            boss.onRetied(level, c, null);
            check(helper, boss.broken() && boss.breaks() == 1 && !boss.allSevering() && boss.boneToggles().getOrDefault("armor_broken", false)
                    && !boss.boneToggles().getOrDefault("armor", true), "絆がそろっても、鎧が崩れません");
            check(helper, !CutService.isCut(a) && !CutService.isCut(b) && !CutService.isCut(c), "鎧が崩れても、全断絶の断ち切りがほどけません");
            check(helper, boss.damageTakenMultiplier(a) > 1.0 + EPSILON, "鎧が崩れた執行者が、多く受けません");
        }).thenExecute(() -> {
            for (ServerPlayer p : List.of(a, b, c)) {
                CutService.uncut(p);
                p.removeEffect(ModEffects.LOST_NAMELESS.get());
                p.removeEffect(ModEffects.PAIR_BOND.get());
            }
            boss.testTargets(null);
            boss.discard();
            ChunkHold.release(level, held);
        }).thenSucceed();
    }

    /** ひとりのとき：孤立の檻は、中から叩いて開く（solo_hits 回）。全断絶は、自分の糸を結び直せば鎧が崩れる。 */
    @GameTest(template = EMPTY, batch = "nexus_boss", timeoutTicks = 200)
    public static void executorAlone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Executor boss = spawn(helper, ModEntities.EXECUTOR.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer a = fake(helper, "solo_exec");
        EnemyDef def = EnemyDefs.forType(ModEntities.EXECUTOR.get());
        int soloHits = (int) Math.round(def.skill("cage", 0, 0, 0, 0).param("solo_hits", 8.0));
        Vec3 lo = boss.position().add(-8.0, 0.0, -8.0);
        Vec3 hi = boss.position().add(8.0, 0.0, 8.0);
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, lo, hi);
        helper.startSequence().thenIdle(6).thenWaitUntil(() -> check(helper, ChunkHold.ready(level, lo, hi), "檻の出る所の区画が、読みこまれません"))
                .thenExecute(() -> {
            boss.testTargets(List.of(a));
            check(helper, boss.startCage(level, a), "孤立の檻に閉じこめません");
        }).thenIdle(2).thenExecute(() -> {
            ExecutorCage cage = boss.cageEntity();
            check(helper, cage != null && cage.need() == 0, "ひとりのときの檻が、中から叩く檻になっていません");
            for (int i = 0; i < soloHits - 1; i++) {
                cage.hitBy(level, a);
            }
            check(helper, !cage.opened() && cage.insideHits() == soloHits - 1, "中から叩く回数が足りないのに、檻が開きました");
            cage.hitBy(level, a);
            check(helper, cage.opened() && boss.caged() == null, "中から " + soloHits + " 回叩いても、檻が開きません");
            boss.startAllSever(level);
            check(helper, boss.bondsNeeded() == 1 && CutService.isCut(a) && CutService.cutOf(a.getUUID()).kind() == CutService.Kind.ALONE,
                    "ひとりの全断絶が、ひとりの断ち切り（絆1つ）になりません");
            boss.onRetied(level, a, null);
            check(helper, boss.broken(), "ひとりで結び直しても、鎧が崩れません");
        }).thenExecute(() -> {
            CutService.uncut(a);
            a.removeEffect(ModEffects.PAIR_BOND.get());
            boss.testTargets(null);
            boss.discard();
            ChunkHold.release(level, held);
        }).thenSucceed();
    }

    /** 物語・会話・クエスト・記録・称号・素材・ブロック・曲。 */
    @GameTest(template = EMPTY)
    public static void floor15StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "landing", "cavern", "west", "east", "base", "rim", "bridge", "arena", "observatory", "hidden",
                "gate_first", "gate_west", "gate_east", "first_kill", "tablet", "summon_record")) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor15/" + id)) != null, "15階のストーリーイベント「" + id + "」がありません");
        }
        check(helper, DialogueDefs.get(AmemaruMod.id("ernesto/summon_truth")) != null, "15日目の会話「ernesto/summon_truth」がありません");
        check(helper, QuestDefs.get(AmemaruMod.id("summon_record")) != null, "クエスト「召喚記録」がありません");
        RecordDef record = RecordDefs.get(AmemaruMod.id("f15_summoning"));
        check(helper, record != null && record.floor() == 15, "古代記録「f15_summoning」がありません");
        for (int i = 1; i <= 7; i++) {
            check(helper, RecordDefs.get(AmemaruMod.id("f15_observation_" + i)) != null, "観測記録「f15_observation_" + i + "」がありません");
        }
        check(helper, jp.amemaru.lostconnection.guild.TitleDefs.get(AmemaruMod.id("knot_bearer")) != null, "称号「結び手」がありません");
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.executor")), "断絶の執行者の曲がありません");
        for (String item : List.of("severed_thread", "sentry_prism", "observer_lens", "circuit_stone", "executor_shard", "knot_pedestal",
                "tablet_recess", "summon_pedestal", "observation_plate")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(item)), "15階の品「" + item + "」がありません");
        }
        for (String egg : List.of("severing_blade", "innocent_sentry", "runaway_observer", "executor")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(egg + "_spawn_egg")), egg + " のスポーンエッグがありません");
        }
        for (String block : List.of("knot_pedestal", "tablet_recess", "summon_pedestal", "observation_plate")) {
            check(helper, ForgeRegistries.BLOCKS.containsKey(AmemaruMod.id(block)), "15階のブロック「" + block + "」がありません");
        }
        for (String id : List.of("severing_blade", "shear_puppet", "innocent_sentry", "runaway_observer", "runaway_observer_carrier",
                "prime_observer", "executor", "executor_cage")) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(id));
            check(helper, def != null && def.floor() == 15, "15階の敵「" + id + "」の定義がありません");
        }
        for (String effect : List.of("lost_unreached", "lost_isolation", "lost_nameless", "cut", "pair_bond")) {
            check(helper, ForgeRegistries.MOB_EFFECTS.containsKey(AmemaruMod.id(effect)), "状態「" + effect + "」がありません");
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

    private static PlayerData setup(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, 30);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amn_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f15:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        for (net.minecraft.world.effect.MobEffect effect : List.of(ModEffects.CUT.get(), ModEffects.LOST_UNREACHED.get(),
                ModEffects.LOST_ISOLATION.get(), ModEffects.LOST_NAMELESS.get(), ModEffects.PAIR_BOND.get())) {
            player.removeEffect(effect);
        }
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
