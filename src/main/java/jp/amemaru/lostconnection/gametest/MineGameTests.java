package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessoryRoller;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.accessory.AccessorySlot;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.GrandBorer;
import jp.amemaru.lostconnection.enemy.mine.BurstRock;
import jp.amemaru.lostconnection.enemy.mine.DrillGolem;
import jp.amemaru.lostconnection.enemy.mine.FireBat;
import jp.amemaru.lostconnection.enemy.mine.LavaLizard;
import jp.amemaru.lostconnection.enemy.mine.MinerEcho;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.equipment.UniqueSkillDef;
import jp.amemaru.lostconnection.equipment.UniqueSkills;
import jp.amemaru.lostconnection.gacha.GachaRules;
import jp.amemaru.lostconnection.item.GeoWeaponItem;
import jp.amemaru.lostconnection.job.def.DeliveryDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import jp.amemaru.lostconnection.tower.mine.TrackService;
import jp.amemaru.lostconnection.workshop.ModRecipes;
import jp.amemaru.lostconnection.workshop.WorkshopRecipe;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 11階「灼熱の坑道」（11月30日。Phase 8 その10）：階の定義（熱・線路・封印）、熱の決まり（足の遅さ・冷える所・冷気の魔法）、
 * 線路の進み方（分かれ道ごとの行き先）、敵とボス（装甲板）、物語と素材。12月1日：11階のアクセサリーと、熱に強いお守り・
 * 11階の祈願。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MineGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;

    private MineGameTests() {
    }

    /** 11階の定義：第3章・熱い所と冷える所・線路（選鉱場は封印の条件）・名のある魔物・ボスの部屋と場所の組。 */
    @GameTest(template = EMPTY)
    public static void floor11Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(11);
        check(helper, def != null && def.chapter() == 3 && "灼熱の坑道".equals(def.name()), "11階の定義がないか、第3章の灼熱の坑道ではありません");
        FloorFeatures fx = def.features();
        FloorFeatures.Heat heat = fx.heat();
        check(helper, heat != null && heat.zones().size() == 5 && heat.cool().size() == 7 && heat.slow().size() == 3,
                "熱い所・冷える所・足の遅くなるしきいの数が違います");
        check(helper, heat.frostSkills().contains(AmemaruMod.id("wizard/frost_circle"))
                        && !heat.frostSkills().contains(AmemaruMod.id("wizard/thunderbolt")),
                "冷気の魔法に、氷の技が入っていないか、雷の技が入っています：" + heat.frostSkills());
        FloorFeatures.Tracks tracks = fx.tracks();
        check(helper, tracks != null && tracks.lines().size() == 3, "線路が3本ではありません");
        check(helper, fx.requires(FloorFeatures.SEAL_TRACKS) && fx.requires(FloorFeatures.SEAL_GUARDIANS),
                "11階の封印の条件が、線路と名のある魔物になっていません");
        check(helper, tracks.required().size() == 1 && tracks.required().get(0).opens() != null,
                "封印に要る線路（選鉱場）か、その門がありません");
        FloorFeatures.TrackLine ring = tracks.line("ring");
        check(helper, ring != null && ring.boss() && ring.junctions().size() == 4 && ring.maxJunctions() > 0,
                "大空洞の線路（ボスの線路・4つの分かれ道）がありません");
        check(helper, fx.environment() != null && "embers".equals(fx.environment().weather()), "11階の天気が火の粉ではありません");
        check(helper, def.bossRoom() != null && AmemaruMod.id("grand_borer").equals(def.bossRoom().boss()),
                "11階のボスの部屋が、掘削機兵グランドボーラーではありません");
        for (String mark : List.of("vents", "islands", "impacts", "levers")) {
            check(helper, fx.bossMarks(mark).size() == 4, "ボスの場所の組 " + mark + " が4つではありません：" + fx.bossMarks(mark).size());
        }
        check(helper, fx.bossMarks("arena_floor").size() == 2, "溶岩の満ちる床の範囲（2つの角）がありません");
        check(helper, jp.amemaru.lostconnection.tower.TowerService.namedGuardians(def).size() == 2, "11階の名のある魔物が2体ではありません");
        helper.succeed();
    }

    /** 熱の決まり：しきいで足が遅くなる・冷える所が熱い所に勝つ・ほかでは冷める。冷気の魔法で、まわりの人ごと冷える。 */
    @GameTest(template = EMPTY)
    public static void heatRules(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(11);
        FloorFeatures.Heat rules = def.features().heat();
        check(helper, HeatService.slowFor(rules, 49.0) == 0.0 && Math.abs(HeatService.slowFor(rules, 50.0) - 0.10) < EPSILON
                && Math.abs(HeatService.slowFor(rules, 80.0) - 0.20) < EPSILON && Math.abs(HeatService.slowFor(rules, 100.0) - 0.30) < EPSILON,
                "熱で足が遅くなる割合が、50で10%・75で20%・100で30%になっていません");
        check(helper, HeatService.tierFor(rules, 10.0) == 0 && HeatService.tierFor(rules, 76.0) == 2, "熱の段がおかしい");
        // 溶岩の川の流れのそば：熱がたまる。坑夫の泉：冷える。何もない所：冷める
        FloorFeatures.HeatZone flow = null;
        for (FloorFeatures.HeatZone zone : rules.zones()) {
            if (zone.id().equals("river_flow")) {
                flow = zone;
            }
        }
        check(helper, flow != null, "溶岩の流れのそばの熱い所がありません");
        Vec3 origin = Vec3.atLowerCornerOf(def.origin());
        Vec3 inFlow = origin.add(flow.box().getCenter().x, flow.box().minY + 1.0, flow.box().getCenter().z);
        double rate = HeatService.rateAt(def, rules, inFlow, false, 1.0);
        check(helper, rate >= flow.rate() - EPSILON, "溶岩の流れのそばで、熱がたまりません：" + rate);
        FloorFeatures.CoolSpot spring = null;
        for (FloorFeatures.CoolSpot spot : rules.cool()) {
            if (spot.id().equals("camp_spring")) {
                spring = spot;
            }
        }
        check(helper, spring != null, "坑夫の泉がありません");
        Vec3 atSpring = Vec3.atBottomCenterOf(def.world(spring.pos()));
        check(helper, HeatService.rateAt(def, rules, atSpring, false, 1.0) <= -spring.rate() + EPSILON, "坑夫の泉で、熱が冷えません");
        // 大空洞の熱い所は、ボス戦の間だけ
        Vec3 arena = Vec3.atBottomCenterOf(def.world(def.features().bossMarks("center").get(0)));
        check(helper, HeatService.rateAt(def, rules, arena, false, 1.0) < 0.0, "ボス戦の外なのに、大空洞で熱がたまります");
        check(helper, HeatService.rateAt(def, rules, arena, true, 2.0) > 0.0, "ボス戦の間なのに、大空洞で熱がたまりません");
        // 熱を足すと足が遅くなり、冷気の魔法で、まわりの人ごと冷える
        FakePlayer a = fake(helper, "heat_a");
        FakePlayer b = fake(helper, "heat_b");
        HeatService.freezeForTest(a, true);
        HeatService.freezeForTest(b, true);
        try {
            HeatService.clear(a);
            HeatService.clear(b);
            HeatService.addHeat(a, 80.0);
            HeatService.addHeat(b, 40.0);
            AttributeModifier slow = a.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(UUID.fromString("6f2b9d3e-0a6c-4c3b-9d0e-1b2c3d4e5f11"));
            check(helper, slow != null && Math.abs(slow.getAmount() + 0.20) < EPSILON, "熱80で、足が20%遅くなりません");
            b.setPos(a.getX() + 1.0, a.getY(), a.getZ());
            int cooled = HeatService.coolAround(a, rules, List.of(a, b));
            check(helper, cooled == 1, "冷気の魔法で、そばの仲間が冷えません：" + cooled);
            check(helper, Math.abs(HeatService.heat(a) - (80.0 - rules.frostSkill())) < EPSILON
                    && Math.abs(HeatService.heat(b) - Math.max(0.0, 40.0 - rules.frostSkill())) < EPSILON,
                    "冷気の魔法の冷え方がおかしい：" + HeatService.heat(a) + " / " + HeatService.heat(b));
            HeatService.clear(a);
            check(helper, a.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(UUID.fromString("6f2b9d3e-0a6c-4c3b-9d0e-1b2c3d4e5f11")) == null,
                    "熱が0に戻っても、足が遅いままです");
        } finally {
            HeatService.freezeForTest(a, false);
            HeatService.freezeForTest(b, false);
            HeatService.clear(a);
            HeatService.clear(b);
        }
        helper.succeed();
    }

    /** 線路の進み方：分かれ道ごとの行き先。選鉱場は3つすべてで砕石機。輪の線路は、どこも切り替えないと砕けるまで回る。 */
    @GameTest(template = EMPTY)
    public static void trackRouting(GameTestHelper helper) {
        FloorFeatures.Tracks tracks = FloorDefs.byNumber(11).features().tracks();
        FloorFeatures.TrackLine yard = tracks.line("yard");
        check(helper, yard != null && yard.junctions().size() == 3, "選鉱場の線路の分かれ道が3つではありません");
        Set<String> on = new HashSet<>();
        check(helper, "west_stop".equals(dest(yard, on)), "どこも切り替えないと、西の止め木へ行くはずです：" + dest(yard, on));
        on.add("yard_j1");
        check(helper, "east_stop".equals(dest(yard, on)), "一の分かれ道だけで、東の止め木へ行くはずです：" + dest(yard, on));
        on.add("yard_j2");
        check(helper, "north_stop".equals(dest(yard, on)), "一と二で、北の止め木へ行くはずです：" + dest(yard, on));
        on.add("yard_j3");
        check(helper, "crusher".equals(dest(yard, on)), "3つすべてで、砕石機へ行くはずです：" + dest(yard, on));
        FloorFeatures.TrackEnd crusher = yard.end("crusher");
        check(helper, crusher != null && crusher.goal(), "砕石機が目当てになっていません");
        // 進む長さ：始まり → 砕石機（およそ230ブロック）。その手前では着かない
        TrackService.Cart cart = new TrackService.Cart(11, "yard", yard.start());
        TrackService.Step step = TrackService.advance(yard, cart, 200.0, on::contains);
        check(helper, step.reached() == null && !cart.ended() && step.passed().size() == 3, "200ブロック進んだ所で、もう着いたか、分かれ道の数が違います");
        step = TrackService.advance(yard, cart, 60.0, on::contains);
        check(helper, step.reached() == crusher && cart.ended(), "砕石機に着きません");
        // 輪の線路：どこも切り替えないと、分かれ道を max_junctions 過ぎて砕ける。北を切り替えると、北の中ほどへ
        FloorFeatures.TrackLine ring = tracks.line("ring");
        TrackService.Cart loop = new TrackService.Cart(11, "ring", ring.start());
        TrackService.Step around = TrackService.advance(ring, loop, 100000.0, j -> false);
        check(helper, around.broke() && loop.junctions() == ring.maxJunctions() + 1, "輪の線路の荷車が、砕けずに回りつづけます");
        FloorFeatures.TrackEnd north = TrackService.destination(ring, "ring_n"::equals);
        check(helper, north != null && north.impact() && north.id().equals("impact_n"), "北の分かれ道を切り替えても、北の中ほどへ行きません");
        // 切り替えの時間（ひとりなら長い）と、岩で動かない台
        long now = helper.getLevel().getGameTime();
        TrackService.testSwitch(11, "yard_j1", now, 240);
        check(helper, TrackService.switched(11, "yard_j1", now + 239) && !TrackService.switched(11, "yard_j1", now + 240),
                "切り替えが決まった時間だけ続きません");
        TrackService.testSwitch(11, "yard_j1", now, 0);
        check(helper, jp.amemaru.lostconnection.tower.SoloTest.seconds(12, 120, true) == 120, "ひとりのときの切り替えの秒が長くなりません");
        helper.succeed();
    }

    /** 封印の条件：選鉱場の荷車が届くと、その日のうちはそろう（管理者の solve と、進行日が変わると戻る）。 */
    @GameTest(template = EMPTY, batch = "mine_tracks")
    public static void trackDeliverySeal(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(11);
        TrackService.onDayChanged(server);
        check(helper, !TrackService.allDelivered(server, def) && TrackService.count(server, def)[0] == 0, "朝なのに、荷車が届いたことになっています");
        TrackService.solve(server, def);
        check(helper, TrackService.allDelivered(server, def) && TrackService.deliveredBits(server, def) == 1
                && TrackService.count(server, def)[0] == 1 && TrackService.count(server, def)[1] == 1, "届けたことにしても、封印の条件がそろいません");
        TrackService.onDayChanged(server);
        check(helper, !TrackService.allDelivered(server, def), "進行日が変わっても、届いた印が消えません");
        helper.succeed();
    }

    /** 掘削ゴーレム：正面は硬く、背中はもろい。錆鉄の掘削長は地鳴りを持つ。 */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void drillGolemFrontArmor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DrillGolem golem = spawn(helper, ModEntities.DRILL_GOLEM.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer player = fake(helper, "golem_p");
        helper.runAfterDelay(2, () -> {
            EnemyDef def = golem.def();
            check(helper, def != null && def.floor() == 11, "掘削ゴーレムの定義がないか、11階ではありません");
            golem.setYRot(0.0F);
            golem.setYBodyRot(0.0F);
            Vec3 front = golem.position().add(Vec3.directionFromRotation(0.0F, 0.0F).scale(3.0));
            Vec3 back = golem.position().add(Vec3.directionFromRotation(0.0F, 0.0F).scale(-3.0));
            player.setPos(front.x, front.y, front.z);
            double frontTaken = golem.damageTakenMultiplier(player);
            player.setPos(back.x, back.y, back.z);
            double backTaken = golem.damageTakenMultiplier(player);
            check(helper, Math.abs(frontTaken - def.behavior("front_taken", 0.6)) < EPSILON
                    && Math.abs(backTaken - def.behavior("back_taken", 1.3)) < EPSILON,
                    "正面と背中の受けるダメージがおかしい：" + frontTaken + " / " + backTaken);
            check(helper, !golem.foreman(), "ふつうの掘削ゴーレムが、地鳴りを持っています");
            golem.setVariant(AmemaruMod.id("drill_golem_foreman"));
            check(helper, golem.foreman(), "錆鉄の掘削長に、地鳴りがありません");
            golem.discard();
            helper.succeed();
        });
    }

    /** 溶岩トカゲの溶岩の唾・火喰いコウモリ（炎呑み）の炎の息・坑夫の残響のつぶやき・爆ぜ岩の火と連なり。 */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void mineEnemiesSkills(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "mine_p");
        LavaLizard lizard = spawn(helper, ModEntities.LAVA_LIZARD.get().create(level), new Vec3(0.5, 1.0, 0.5));
        FireBat bat = spawn(helper, ModEntities.FIRE_BAT.get().create(level), new Vec3(2.5, 2.0, 0.5));
        MinerEcho echo = spawn(helper, ModEntities.MINER_ECHO.get().create(level), new Vec3(0.5, 1.0, 2.5));
        BurstRock rock = spawn(helper, ModEntities.BURST_ROCK.get().create(level), new Vec3(2.5, 1.0, 2.5));
        BurstRock rock2 = spawn(helper, ModEntities.BURST_ROCK.get().create(level), new Vec3(2.5, 1.0, 4.5));
        helper.runAfterDelay(2, () -> {
            check(helper, lizard.fireImmune() && bat.fireImmune() && rock.fireImmune(), "溶岩トカゲ・火喰いコウモリ・爆ぜ岩が燃えます");
            check(helper, lizard.startSpit(player) && lizard.spitting(), "溶岩の唾が始まりません");
            lizard.landSpit();
            check(helper, !lizard.spitting() && !lizard.ready("spit"), "溶岩の唾が終わらないか、休みに入りません");
            check(helper, !bat.elder() && !bat.startBreath(player), "ふつうの火喰いコウモリが、炎の息を吐きます");
            bat.setVariant(AmemaruMod.id("fire_bat_elder"));
            check(helper, bat.elder() && bat.startBreath(player) && bat.breathing(), "炎呑みの大コウモリの炎の息が始まりません");
            bat.landBreath();
            check(helper, !bat.breathing(), "炎の息が終わりません");
            check(helper, bat.projectileStyle() == jp.amemaru.lostconnection.entity.CrystalNeedle.STYLE_EMBER, "火喰いコウモリの弾が、火の粉ではありません");
            // 坑夫の残響：だれも近づかない間は掘り、近づくとつぶやいて、少しして向き直る
            check(helper, echo.digging(), "坑夫の残響が、はじめから人を狙っています");
            check(helper, echo.ask(player) && echo.turnTimer() > 0, "坑夫の残響が、近づいた人につぶやきません");
            check(helper, !echo.ask(player), "坑夫の残響が、同じ人にすぐまたつぶやきます");
            // 爆ぜ岩：火がつくと震え、爆ぜると消えて、そばの爆ぜ岩に火がつく
            check(helper, !rock.fused() && rock.ignite(20) && rock.fused(), "爆ぜ岩に火がつきません");
            rock.explode();
        });
        helper.runAfterDelay(4, () -> {
            check(helper, rock.isRemoved(), "爆ぜた岩が消えません");
            check(helper, rock2.fused(), "爆ぜ岩が爆ぜても、そばの爆ぜ岩に火がつきません");
            rock2.discard();
            lizard.discard();
            bat.discard();
            echo.discard();
            helper.succeed();
        });
    }

    /** ボス：技がそろい、装甲板が4枚。荷車がぶつかるごとに1枚はがれ、4枚で炉心がむき出し（多く受ける）。段階は60%・25%。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void grandBorerPlates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.GRAND_BORER.get());
        check(helper, def != null && def.floor() == 11 && def.pity() && !def.raid(), "掘削機兵の定義がないか、11階のボスになっていません");
        GrandBorer boss = spawn(helper, ModEntities.GRAND_BORER.get().create(level), new Vec3(1.5, 1.0, 1.5));
        for (String name : GrandBorer.SKILLS) {
            check(helper, def.skills().containsKey(name), "掘削機兵の技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("plates") && def.skills().containsKey("volley") && def.skills().containsKey("nova"),
                "装甲板か、全員を狙う技の定義がありません");
        helper.runAfterDelay(2, () -> {
            EnemyDef.Skill plates = def.skill("plates", 0, 0, 0, 0);
            check(helper, boss.plates() == 4 && boss.boneToggles().getOrDefault("plate_front", false), "はじめの装甲板が4枚ではありません");
            double full = 1.0 - plates.param("plate_taken", 0.15) * 4;
            check(helper, Math.abs(boss.damageTakenMultiplier(null) - full) < EPSILON, "装甲板4枚の受けるダメージが " + full + " 倍になりません");
            for (int i = 0; i < 3; i++) {
                check(helper, boss.testImpact(), "荷車がぶつかっても、装甲板がはがれません");
            }
            check(helper, boss.plates() == 1 && !boss.exposed() && boss.impacts() == 3, "3回ぶつけて、装甲板が1枚になりません：" + boss.plates());
            check(helper, boss.testImpact() && boss.plates() == 0 && boss.exposed() && boss.boneToggles().getOrDefault("core_glow", false),
                    "4枚はがれても、炉心がむき出しになりません");
            check(helper, Math.abs(boss.damageTakenMultiplier(null) - plates.param("exposed_taken", 1.6)) < EPSILON,
                    "むき出しの炉心の受けるダメージがおかしい：" + boss.damageTakenMultiplier(null));
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.59);
        });
        helper.runAfterDelay(4, () -> {
            check(helper, boss.phase() == 2, "HP59%で、第2段階になりません：" + boss.phase());
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.24);
        });
        helper.runAfterDelay(6, () -> {
            check(helper, boss.phase() == 3, "HP24%で、第3段階になりません：" + boss.phase());
            boss.discard();
            helper.succeed();
        });
    }

    /** 物語・記録・素材・ブロック：11階に入る（第3章の章題）・エミルの刻印・初撃破・ドランの会話・採掘記録・素材7つ。 */
    @GameTest(template = EMPTY)
    public static void floor11StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "emil", "first_kill", "hollows", "yard", "arena")) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor11/" + id)) != null, "11階のストーリーイベント「" + id + "」がありません");
        }
        check(helper, DialogueDefs.get(AmemaruMod.id("doran/emil_mark")) != null, "11日目のドランの会話がありません");
        check(helper, RecordDefs.get(AmemaruMod.id("f11_mining")) != null && RecordDefs.get(AmemaruMod.id("f11_mining")).floor() == 11,
                "古代記録「採掘記録」がありません");
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.grand_borer")), "掘削機兵の曲がありません");
        for (String item : List.of("scorch_ore", "drill_tip", "lava_scale", "ember_wing", "faded_lamp", "blast_stone", "magma_core")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(item)), "11階の素材「" + item + "」がありません");
        }
        check(helper, ForgeRegistries.BLOCKS.containsKey(AmemaruMod.id("track_lever")) && ModBlocks.MOLTEN_ROCK.get() != null,
                "切り替えの台か、溶けた岩のブロックがありません");
        check(helper, ForgeRegistries.ENTITY_TYPES.containsKey(AmemaruMod.id("ore_cart")), "坑道の荷車がありません");
        for (String egg : List.of("drill_golem", "lava_lizard", "fire_bat", "miner_echo", "burst_rock", "grand_borer")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(egg + "_spawn_egg")), egg + " のスポーンエッグがありません");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 11階のアクセサリー（12月1日）

    /**
     * 11階のアクセサリー：作る6つ（Phase 0-A 21章の第3章の一覧。第3世代・台座布を使う。歯車の留め具は留め具の枠）・
     * 名のある魔物のレアのお守り2つ（5%）・選ぶ宝箱と奥の宝箱に11階の品。
     */
    @GameTest(template = EMPTY)
    public static void floor11Accessories(GameTestHelper helper) {
        int floor11 = 0;
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            AccessoryDef def = AccessoryDefs.get(item);
            if (def != null && def.floor() == 11) {
                floor11++;
            }
        }
        // 12月1日：11階の祈願の★4（ガチャ限のアクセサリー2つ）で10
        check(helper, floor11 == 10, "11階のアクセサリーが10（作る6つ・レアのお守り2つ・祈願の2つ）ではありません：" + floor11);
        AccessoryDef pawl = accessory("foreman_pawl");
        check(helper, pawl != null && pawl.rarity() == Rarity.RARE && pawl.effects().stream()
                        .anyMatch(e -> e.type() == SpecialEffect.Type.DAMAGE_REDUCTION && Math.abs(e.percent() - 4.0) < EPSILON),
                "錆鉄の歯止めの効き目が「敵から受けるダメージ −4%」ではありません");
        AccessoryDef throat = accessory("flame_throat_charm");
        check(helper, throat != null && throat.rarity() == Rarity.RARE && throat.effects().stream()
                        .anyMatch(e -> e.type() == SpecialEffect.Type.HEAT_RESIST && Math.abs(e.percent() - 30.0) < EPSILON),
                "炎呑みの喉袋の効き目が「熱がたまりにくい 30%」ではありません");
        String[][] named = {{"drill_golem_foreman", "foreman_pawl"}, {"fire_bat_elder", "flame_throat_charm"}};
        for (String[] pair : named) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(pair[0]));
            check(helper, def != null && def.rare().stream()
                            .anyMatch(r -> r.item().getPath().equals(pair[1]) && Math.abs(r.chance() - 5.0) < EPSILON),
                    pair[0] + "（名のある魔物）が、レアのお守り " + pair[1] + " を5%で落としません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        String[] crafted = {"scorch_steel_battle_ring", "scorch_steel_wisdom_ring", "magma_core_necklace", "circuit_bracelet",
                "furnace_fire_charm", "gear_clasp"};
        for (String name : crafted) {
            check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name)), name + " のレシピがありません");
            AccessoryDef def = accessory(name);
            check(helper, def != null && def.floor() == 11 && def.generation() == 3 && def.rarity() == Rarity.UNCOMMON,
                    name + " が、11階（第3世代）のアンコモンのアクセサリーではありません");
        }
        AccessoryDef clasp = accessory("gear_clasp");
        check(helper, clasp != null && clasp.slot() == AccessorySlot.CLASP, "歯車の留め具が、留め具の枠のアクセサリーではありません");
        // 選ぶ宝箱（道具箱）と奥の宝箱に入るのは、11階の品（前は10階の品だった）
        for (String table : new String[]{"chests/floor11_choice_tools", "chests/floor11_deep"}) {
            String text = resourceText(helper, AmemaruMod.id("loot_tables/" + table + ".json"));
            check(helper, text.contains("amemaru:magma_core_necklace") && text.contains("amemaru:gear_clasp")
                    && !text.contains("amemaru:memory_vial_necklace"), table + " に11階のアクセサリーが入っていません");
        }
        helper.succeed();
    }

    /** 炎呑みの喉袋（熱がたまりにくい 30%）：たまる熱が3割減る。冷えるのは変わらない。 */
    @GameTest(template = EMPTY)
    public static void heatResistCharm(GameTestHelper helper) {
        FakePlayer player = fake(helper, "heat_resist");
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        check(helper, data != null, "プレイヤーデータが付いていません");
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        ICurioStacksHandler charm = handler.getCurios().get(AccessorySlot.CHARM.curiosId());
        check(helper, charm != null, "お守りの枠がありません");
        AccessoryDef def = accessory("flame_throat_charm");
        check(helper, def != null, "炎呑みの喉袋の定義がありません");
        HeatService.freezeForTest(player, true);
        try {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            HeatService.clear(player);
            check(helper, GearEffects.heatResist(player) < EPSILON, "何も付けていないのに、熱がたまりにくくなっています");
            HeatService.addHeat(player, 40.0);
            check(helper, Math.abs(HeatService.heat(player) - 40.0) < EPSILON, "熱40を足しても、熱が40になりません：" + HeatService.heat(player));
            HeatService.clear(player);
            ItemStack stack = new ItemStack(ModItems.MANIFEST.get("flame_throat_charm").get());
            AccessoryRoller.roll(stack, def, AccessoryRules.current(), RandomSource.create(11L), false, null, 1);
            charm.getStacks().setStackInSlot(0, stack);
            double resist = GearEffects.heatResist(player);
            check(helper, Math.abs(resist - 0.30) < EPSILON, "炎呑みの喉袋で、熱のたまり方が −30% になりません：" + resist);
            HeatService.addHeat(player, 40.0);
            check(helper, Math.abs(HeatService.heat(player) - 28.0) < EPSILON,
                    "熱がたまりにくい 30% で、熱40が28になりません：" + HeatService.heat(player));
            HeatService.addHeat(player, -10.0);
            check(helper, Math.abs(HeatService.heat(player) - 18.0) < EPSILON, "熱がたまりにくくても、冷え方が変わっています：" + HeatService.heat(player));
        } finally {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            HeatService.freezeForTest(player, false);
            HeatService.clear(player);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 11階の祈願（12月1日）

    /**
     * 11階の祈願「坑道の祈願」：祈願札・★5「炉心の双刃」（ローグ・Lv50・いつも上限・本人専用・GeckoLib の豪華な形・
     * 燃える一撃と熱に強い・固有スキル「炉心の火走り」）・★4（掘削刃の指輪と転轍のお守り・結晶果）・★3（11階の素材）。
     */
    @GameTest(template = EMPTY)
    public static void floor11Wish(GameTestHelper helper) {
        GachaRules.Banner banner = GachaRules.current().bannerOfFloor(11);
        check(helper, banner != null && "mine".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_mine"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "11階の祈願（坑道の祈願と祈願札）がありません");
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id("core_fire_daggers")),
                "11階の祈願の★5が、炉心の双刃ではありません");
        EquipmentDef weapon = EquipmentDefs.server().get(AmemaruMod.id("core_fire_daggers"));
        check(helper, weapon != null && weapon.rarity() == Rarity.UNIQUE && weapon.fixed() && weapon.binding() == EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 50 && weapon.jobs().contains(AmemaruMod.id("rogue")),
                "炉心の双刃が、Lv50・ローグの、いつも上限・本人専用のユニーク武器ではありません");
        check(helper, weapon.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.EXTRA_DAMAGE)
                        && weapon.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.HEAT_RESIST && Math.abs(e.percent() - 30.0) < EPSILON),
                "炉心の双刃の特殊効果が、燃える一撃（追加ダメージ）と熱に強い 30% ではありません");
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("core_fire_daggers")) instanceof GeoWeaponItem,
                "炉心の双刃が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        UniqueSkillDef skill = UniqueSkills.forItem(AmemaruMod.id("core_fire_daggers"));
        check(helper, skill != null && "unique_core_fire".equals(skill.skill().fx()) && skill.skill().delivery().type() == DeliveryDef.Type.LINE,
                "炉心の双刃の固有スキル「炉心の火走り」（一直線）がありません");
        int accessories = 0;
        for (GachaRules.Entry entry : banner.pool(4)) {
            AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == 11 && def.rarity() == Rarity.LEGENDARY, entry.item() + " が、11階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "11階の祈願の★4のアクセサリーが2つ（掘削刃の指輪と転轍のお守り）ではありません：" + accessories);
        AccessoryDef ring = accessory("drill_blade_ring");
        check(helper, ring != null && ring.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.ARMOR_PIERCE),
                "掘削刃の指輪に、防御を無視する効き目がありません");
        check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id("scorch_ore"))),
                "11階の祈願の★3に、11階の素材（灼鋼の原石）がありません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static AccessoryDef accessory(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
        return item == null ? null : AccessoryDefs.get(item);
    }

    private static String resourceText(GameTestHelper helper, ResourceLocation id) {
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

    private static String dest(FloorFeatures.TrackLine line, Set<String> on) {
        FloorFeatures.TrackEnd end = TrackService.destination(line, on::contains);
        return end == null ? "null" : end.id();
    }

    private static <T extends net.minecraft.world.entity.Entity> T spawn(GameTestHelper helper, T entity, Vec3 local) {
        check(helper, entity != null, "敵を作れません");
        Vec3 at = helper.absoluteVec(local);
        entity.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amm_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f11:" + name).getBytes(StandardCharsets.UTF_8));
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

    @SuppressWarnings("unused")
    private static ResourceLocation id(String path) {
        return AmemaruMod.id(path);
    }

    @SuppressWarnings("unused")
    private static ServerPlayer unused(ServerPlayer player) {
        return player;
    }
}
