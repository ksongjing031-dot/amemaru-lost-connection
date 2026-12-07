package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonElement;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Inquirer;
import jp.amemaru.lostconnection.enemy.sanctum.DoubtShadow;
import jp.amemaru.lostconnection.enemy.sanctum.LightEater;
import jp.amemaru.lostconnection.enemy.sanctum.OathStatue;
import jp.amemaru.lostconnection.enemy.sanctum.SilentPriest;
import jp.amemaru.lostconnection.enemy.sanctum.TempleKnight;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.AnswerRecord;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.sanctum.OathFragmentItem;
import jp.amemaru.lostconnection.tower.sanctum.SanctumService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
 * 18階「神域の神殿」（12月7日。Phase 8 その17）：階の定義（誓いの碑と4つの欠片・祠・逆さの回廊と天秤の紋・書庫の天秤の扉・
 * 静寂の区画・封印・ボスの天秤の皿と答えの円）、誓いの碑（欠片はひとりひとつ・はじめの一つはだれでも、二つ目からは、まだはめて
 * いない人が残りより少ないときだけ・4つで完成して封印の条件がそろう・日が変わると戻る・日の古い欠片は崩れる）、逆さの回廊
 * （床の紋でしゃがむと天井へ・天井の紋でしゃがむと床へ・落ちると入口へ戻る）、天秤の扉（ふたりなら床と天井の皿を2秒のうちに・
 * ひとりなら10秒のうちに）、静寂の区画、敵（白の神殿騎士の盾と突き・神殿騎士団長の号令・誓約の石像の誓いの守りと鎖・沈黙の司祭の
 * 沈黙の祈りと白い祈祷・沈黙の大司祭の静寂の鐘・光喰いの光喰らい・大いなる光喰いの闇の帳）、ボス（天秤の問い：崩す・釣り合う・
 * 傾く・ひとり。問い：多数決で次の段階の攻め方が変わり、答えが残る。痛みの糸・委ねの印・白い影）、物語と品。
 *
 * <p>欠片・逆さの回廊・天秤の扉は、塔の世界（ディメンション）の18階の中にいる人だけが使える。自動テストの人（FakePlayer）は、
 * 塔の世界で作り、階の中に置く（自動テストの人は、サーバーの人の一覧に入らないので、人を渡して呼ぶ）。問いかけの像には
 * {@link Inquirer#testTargets} で戦っている人を、{@link Inquirer#testMarks} で天秤の皿と答えの円を渡す。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SanctumGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final int FLOOR = 18;

    private SanctumGameTests() {
    }

    /**
     * 18階の定義：第4章・神域の神殿・封印は誓いの文と名のある魔物・誓いの碑（欠片4つ。並べると確定の誓いの文。はめる所は碑の南の面に
     * 上から順に・祠はそれぞれ別の区画）・逆さの回廊2つ（入口の灯つき）と天秤の紋7+7・書庫の天秤の扉・静寂の区画（完全な静寂）・
     * ノアの所は誓いの間の中・ボスは問いかけの像（天秤の皿は東西、答えの円は南北）・名のある魔物3体・中継の灯3つ・古代記録2つ。
     */
    @GameTest(template = EMPTY, batch = "sanctum_layout")
    public static void floor18Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.chapter() == 4 && "神域の神殿".equals(def.name()), "18階の定義がないか、第4章の神域の神殿ではありません");
        for (int n = 1; n <= 17; n++) {
            FloorDef other = FloorDefs.byNumber(n);
            check(helper, other != null && !def.contains(other.originVec()) && !other.contains(def.originVec()), n + "階と18階が重なっています");
        }
        FloorFeatures fx = def.features();
        check(helper, fx.requires(FloorFeatures.SEAL_OATH) && fx.requires(FloorFeatures.SEAL_GUARDIANS),
                "18階の封印の条件が、誓いの文と名のある魔物ではありません");
        FloorFeatures.Sanctum sanctum = fx.sanctum();
        check(helper, sanctum != null && sanctum.phrases().size() == 4, "誓いの碑の欠片が4つありません");
        StringBuilder oath = new StringBuilder();
        for (int i = 0; i < sanctum.phrases().size(); i++) {
            FloorFeatures.OathPhrase p = sanctum.phrases().get(i);
            oath.append(p.text());
            check(helper, !p.where().isEmpty() && p.equals(sanctum.phraseAt(p.slot())) && p.equals(sanctum.phraseAt(p.shrine())),
                    "欠片「" + p.id() + "」の祠のある所・はめる所・祠がそろっていません");
            check(helper, p.slot().getX() == sanctum.monument().getX() && p.slot().getZ() == sanctum.monument().getZ(),
                    "欠片「" + p.id() + "」のはめる所が、碑の南の面にありません");
            if (i > 0) {
                check(helper, p.slot().getY() < sanctum.phrases().get(i - 1).slot().getY(), "はめる所が、上から順に並んでいません");
            }
            for (int j = 0; j < i; j++) {
                check(helper, p.shrine().distSqr(sanctum.phrases().get(j).shrine()) > 40 * 40, "欠片の祠が、近すぎます：" + p.id());
            }
        }
        check(helper, "我らはつながる。傷つくことを、知りながら".equals(oath.toString()), "誓いの文が、確定の言葉と違います：" + oath);
        check(helper, sanctum.door() != null && sanctum.oathRoom() != null && sanctum.noa() != null
                        && sanctum.oathRoom().contains(sanctum.noa()) && sanctum.oathRoom().contains(Vec3.atCenterOf(sanctum.monument())),
                "至聖所の扉・誓いの間・ノアの所がそろっていないか、ノアの所が誓いの間の外です");
        FloorFeatures.Gravity gravity = sanctum.gravity();
        check(helper, gravity.lift() > 0 && gravity.wing() != null && gravity.zones().size() == 2 && gravity.floorGlyphs().size() == 7
                        && gravity.ceilingGlyphs().size() == 7, "逆さの回廊2つ・天秤の紋7+7がそろっていません");
        for (FloorFeatures.GravityZone zone : gravity.zones()) {
            check(helper, zone.low() < zone.floorY() && zone.high() > zone.ceilingY() && zone.ceilingY() > zone.floorY() + 4
                            && gravity.wing().contains(zone.box().getCenter()) && !zone.box().contains(zone.checkpoint().pos()),
                    "逆さの回廊「" + zone.id() + "」の高さ・入口の灯がおかしい");
        }
        for (BlockPos glyph : gravity.floorGlyphs()) {
            check(helper, gravity.zones().stream().anyMatch(z -> z.box().contains(Vec3.atBottomCenterOf(glyph))), "床の紋が回廊の外：" + glyph);
        }
        for (BlockPos glyph : gravity.ceilingGlyphs()) {
            check(helper, gravity.zones().stream().anyMatch(z -> z.box().contains(Vec3.atBottomCenterOf(glyph))), "天井の紋が回廊の外：" + glyph);
        }
        check(helper, sanctum.balances().size() == 1, "書庫の天秤の扉がありません");
        FloorFeatures.Balance balance = sanctum.balances().get(0);
        check(helper, balance.holdSeconds() > 0 && balance.soloHoldSeconds() > balance.holdSeconds() && balance.door() != null
                        && balance.ceiling().getY() > balance.floor().getY() + 4, "天秤の扉の皿・秒・扉がおかしい");
        check(helper, sanctum.silence().size() >= 1 && sanctum.silence().stream().anyMatch(FloorFeatures.Silence::complete),
                "完全な静寂の区画がありません");
        // ボス・名のある魔物・中継の灯・記録・物語の場所
        check(helper, def.bossRoom() != null && AmemaruMod.id("inquirer").equals(def.bossRoom().boss()), "18階のボスが、問いかけの像ではありません");
        List<BlockPos> pans = fx.bossMarks(Inquirer.PANS);
        List<BlockPos> answers = fx.bossMarks(Inquirer.ANSWERS);
        check(helper, pans.size() == 2 && answers.size() == 2, "天秤の皿か、答えの円が2つありません");
        check(helper, pans.get(0).getX() < pans.get(1).getX() && answers.get(0).getZ() < answers.get(1).getZ(),
                "天秤の皿が西・東、答えの円が北（はい）・南（いいえ）の順ではありません");
        Vec3 arena = def.world(def.bossRoom().arenaCenter());
        for (BlockPos mark : List.of(pans.get(0), pans.get(1), answers.get(0), answers.get(1))) {
            Vec3 at = Vec3.atBottomCenterOf(def.world(mark));
            double d = Math.hypot(at.x - arena.x, at.z - arena.z);
            check(helper, d > 12.0 && d < def.bossRoom().arenaRadius() - 8.0, "天秤の皿か答えの円が、戦いの場の中の、まん中から離れた所にありません：" + d);
        }
        check(helper, TowerService.namedGuardians(def).size() == 3, "18階の名のある魔物が3体（神殿騎士団長・沈黙の大司祭・大いなる光喰い）ではありません");
        check(helper, fx.waypoints().size() == 3, "18階の中継の灯が3つではありません");
        check(helper, fx.route().tablets().size() >= 8 && fx.route().chases().size() == 1 && fx.route().defenses().size() == 1
                        && fx.route().restSpots().size() == 4 && fx.route().scatter() != null,
                "18階の石板・追跡・防衛・休み処4つ・群れが散るがそろっていません");
        FloorFeatures.Relic plan = fx.relic("final_severance");
        check(helper, plan != null && AmemaruMod.id("f18_final_severance").equals(plan.record())
                        && SanctumService.PLAN_EVENT.toString().equals(plan.event()), "古代記録「最終断絶の計画書」の台がありません");
        FloorFeatures.Relic founders = fx.relic("founders_oath");
        check(helper, founders != null && AmemaruMod.id("f18_founders_oath").equals(founders.record())
                        && sanctum.oathRoom().contains(Vec3.atCenterOf(founders.pos())), "古代記録「創設者たちの誓い」の台が、誓いの間にありません");
        for (String zone : List.of("landing", "colonnade", "hall", "oath_room", "ante", "gravity", "gravity2", "archive", "chapel", "hidden",
                "statues", "undercroft", "ncor", "plaza", "arena")) {
            check(helper, fx.storyZones().stream().anyMatch(z -> z.id().equals(zone)), "物語の場所 " + zone + " がありません");
        }
        helper.succeed();
    }

    /**
     * 誓いの碑：祠に触れると、その欠片をひとつ受け取る（持っている間は、ほかの欠片を受け取れない）。はじめの一つは、だれでもはめられる。
     * 二つ目からは、階にいる、まだはめていない人が、残りの欠片より少ないときだけ（4人なら、ひとりひとつ。ふたりなら、二つずつ）。
     * もうはまった欠片は、光になって消える。4つそろうと誓いの文が完成し、封印の条件（誓いの文）がそろう。日が変わると、欠片は祠へ帰り、
     * 日の古い欠片は崩れる。
     */
    @GameTest(template = EMPTY, batch = "sanctum_oath")
    public static void oathFragmentsOneEach(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.features().sanctum() != null && FloorDefs.towerLevel(server) != null, "18階の定義か、塔のディメンションがありません");
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        Vec3 hall = Vec3.atBottomCenterOf(def.world(sanctum.monument())).add(0.0, 0.0, 6.0);
        FakePlayer a = towerFake(server, "oath_a", hall);
        FakePlayer b = towerFake(server, "oath_b", hall.add(2.0, 0.0, 0.0));
        FakePlayer c = towerFake(server, "oath_c", hall.add(-2.0, 0.0, 0.0));
        FakePlayer d = towerFake(server, "oath_d", hall.add(0.0, 0.0, 2.0));
        List<ServerPlayer> four = List.of(a, b, c, d);
        SanctumService.onDayChanged(server);
        SanctumService.clearLive();
        for (ServerPlayer p : four) {
            p.getInventory().clearContent();
        }
        int day = ProgressionData.currentDay(server);
        try {
            check(helper, SanctumService.sanctumAt(a.position()) == def, "神域の神殿の中の見分けがおかしい");
            FloorFeatures.OathPhrase we = sanctum.phrase("we");
            FloorFeatures.OathPhrase connect = sanctum.phrase("connect");
            FloorFeatures.OathPhrase hurt = sanctum.phrase("hurt");
            FloorFeatures.OathPhrase knowing = sanctum.phrase("knowing");
            check(helper, we != null && connect != null && hurt != null && knowing != null, "欠片 we・connect・hurt・knowing がそろっていません");
            // 祠に触れる：欠片をひとつ受け取る
            SanctumService.takeFragment(a, def.world(we.shrine()));
            ItemStack held = OathFragmentItem.find(a);
            check(helper, !held.isEmpty() && "we".equals(OathFragmentItem.phrase(held)) && "我らは".equals(OathFragmentItem.text(held))
                            && OathFragmentItem.floor(held) == FLOOR && OathFragmentItem.day(held) == day,
                    "祠に触れても、その日の欠片「我らは」を受け取れません");
            SanctumService.clearLive();
            SanctumService.takeFragment(a, def.world(connect.shrine()));
            check(helper, fragments(a) == 1 && "we".equals(OathFragmentItem.phrase(OathFragmentItem.find(a))),
                    "欠片を持っているのに、ほかの祠の欠片も受け取れました");
            SanctumService.clearLive();
            SanctumService.takeFragment(b, def.world(connect.shrine()));
            SanctumService.takeFragment(c, def.world(hurt.shrine()));
            SanctumService.takeFragment(d, def.world(knowing.shrine()));
            check(helper, fragments(b) == 1 && fragments(c) == 1 && fragments(d) == 1, "ほかの人が、祠の欠片を受け取れません");
            // はじめの一つは、だれでも
            check(helper, SanctumService.testInsert(a, def, four) && count(server, def) == 1 && fragments(a) == 0,
                    "はじめの欠片を碑にはめられないか、はめた欠片が手もとに残りました");
            // はまった欠片の祠からは、もう受け取れない
            SanctumService.clearLive();
            SanctumService.takeFragment(c, def.world(we.shrine()));
            check(helper, fragments(c) == 1 && "hurt".equals(OathFragmentItem.phrase(OathFragmentItem.find(c))),
                    "はまった欠片の祠から、また欠片を受け取れました");
            // 4人いる：はめた人は、二つ目をはめられない（ひとりひとつ）
            SanctumService.clearLive();
            SanctumService.takeFragment(a, def.world(connect.shrine()));
            check(helper, "connect".equals(OathFragmentItem.phrase(OathFragmentItem.find(a))), "はめたあとで、ほかの祠の欠片を受け取れません");
            check(helper, !SanctumService.testInsert(a, def, four) && count(server, def) == 1 && fragments(a) == 1,
                    "4人いるのに、はめた人が二つ目の欠片をはめられました");
            // ふたりだけなら、二つ目もはめられる（まだはめていない人がひとりで、残りは3つ）
            check(helper, SanctumService.testInsert(a, def, List.of(a, b)) && count(server, def) == 2,
                    "ふたりだけのとき、はめた人が二つ目の欠片をはめられません");
            // もうはまった欠片は、光になって消える
            check(helper, !SanctumService.testInsert(b, def, four) && fragments(b) == 0 && count(server, def) == 2,
                    "もうはまった欠片が、もう一度はまったか、手もとに残りました");
            check(helper, SanctumService.testInsert(c, def, four) && count(server, def) == 3 && !SanctumService.oathComplete(server, def),
                    "三つ目の欠片をはめられないか、三つで誓いの文が完成しました");
            PlayerData data = setup(a);
            for (FloorDef.Guardian guardian : TowerService.namedGuardians(def)) {
                data.getStory().add(TowerService.guardianFlag(FLOOR, guardian.id()));
            }
            check(helper, !TowerService.pillarsComplete(a, FLOOR), "誓いの文が完成していないのに、封印の条件がそろいました");
            // 4つ目：誓いの文が完成する
            check(helper, SanctumService.testInsert(d, def, four) && SanctumService.oathComplete(server, def) && count(server, def) == 4,
                    "4つの欠片をはめても、誓いの文が完成しません");
            CompoundTag state = SanctumService.state(server, def);
            ListTag phrases = state.getList("phrases", 10);
            check(helper, state.getBoolean("complete") && phrases.size() == 4 && phrases.getCompound(0).getBoolean("in")
                            && a.getGameProfile().getName().equals(phrases.getCompound(0).getString("by")),
                    "誓いの文が完成したこと・はめた人の名前が、階のようす（HUD）に写りません");
            check(helper, TowerService.pillarsComplete(a, FLOOR), "誓いの文が完成し、名のある魔物を倒しても、封印の条件がそろいません");
            // 日が変わる：欠片は祠へ帰る
            SanctumService.onDayChanged(server);
            check(helper, !SanctumService.oathComplete(server, def) && count(server, def) == 0 && !TowerService.pillarsComplete(a, FLOOR),
                    "日が変わっても、誓いの文が完成したままです");
            for (FloorDef.Guardian guardian : TowerService.namedGuardians(def)) {
                data.getStory().remove(TowerService.guardianFlag(FLOOR, guardian.id()));
            }
            // 日の古い欠片は、崩れる
            a.getInventory().add(OathFragmentItem.create(ModItems.OATH_FRAGMENT.get(), FLOOR, "we", "我らは", day - 1));
            a.getInventory().add(OathFragmentItem.create(ModItems.OATH_FRAGMENT.get(), FLOOR, "connect", "つながる。", day));
            check(helper, SanctumService.testDropStale(a, day) == 1 && fragments(a) == 1
                    && "connect".equals(OathFragmentItem.phrase(OathFragmentItem.find(a))), "日の古い欠片だけが崩れません");
            // 管理者：まとめて完成させる・ひとつはめる
            SanctumService.solve(server, def, "admin");
            check(helper, SanctumService.oathComplete(server, def)
                            && SanctumService.Data.get(server).isBalanceOpen(FLOOR, sanctum.balances().get(0).id()),
                    "管理者の solve で、誓いの文が完成しないか、天秤の扉が開きません");
            SanctumService.onDayChanged(server);
            check(helper, SanctumService.insertAdmin(server, def, "hurt", "admin") && count(server, def) == 1
                    && !SanctumService.insertAdmin(server, def, "hurt", "admin"), "管理者の insert がおかしい");
        } finally {
            for (ServerPlayer p : four) {
                p.getInventory().clearContent();
            }
            SanctumService.onDayChanged(server);
            SanctumService.clearLive();
        }
        helper.succeed();
    }

    /**
     * 逆さの回廊：床の天秤の紋の上でしゃがむと、重さの向きが変わる（浮かぶ力で天井へ）。しゃがんだままでは変わらない（しゃがみ直す）。
     * 天井の天秤の紋に頭をつけてしゃがむと、床へ戻る。床の切れ目から落ちる・天窓から空へ落ちると、重さは戻り、回廊の入口へ戻される。
     * 回廊の外へ出ると、重さは戻る。
     */
    @GameTest(template = EMPTY, batch = "sanctum_gravity")
    public static void gravityGlyphsFlipAndReturn(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(FLOOR);
        ServerLevel tower = FloorDefs.towerLevel(server);
        check(helper, def != null && def.features().sanctum() != null && tower != null, "18階の定義か、塔のディメンションがありません");
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        FloorFeatures.Gravity gravity = sanctum.gravity();
        FloorFeatures.GravityZone c1 = gravity.zones().get(0);
        BlockPos floorGlyph = gravity.floorGlyphs().stream().filter(g -> c1.box().contains(Vec3.atBottomCenterOf(g))).findFirst().orElse(null);
        BlockPos ceilGlyph = gravity.ceilingGlyphs().stream().filter(g -> c1.box().contains(Vec3.atBottomCenterOf(g))).findFirst().orElse(null);
        check(helper, floorGlyph != null && ceilGlyph != null, "一つ目の回廊に、床の紋と天井の紋がありません");
        Vec3 onFloor = Vec3.atBottomCenterOf(def.world(floorGlyph));
        // 天井を歩く人：頭のてっぺんが、天井の紋のブロックの上の面（天井）につく
        Vec3 onCeil = Vec3.atBottomCenterOf(def.world(ceilGlyph)).add(0.0, 1.0 - 1.8, 0.0);
        FakePlayer p = towerFake(server, "gravity_a", onFloor);
        SanctumService.clearLive();
        long now = tower.getGameTime() + 100;
        try {
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, !SanctumService.reversed(p), "紋の上に立っただけで、重さの向きが変わりました");
            p.setShiftKeyDown(true);
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, SanctumService.reversed(p) && p.hasEffect(MobEffects.LEVITATION), "床の紋の上でしゃがんでも、天井へ落ちません");
            // しゃがんだまま：変わらない
            now += 20;
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, SanctumService.reversed(p), "しゃがんだままで、重さがまた変わりました");
            // 天井の紋：しゃがみ直すと床へ
            p.setShiftKeyDown(false);
            p.setPos(onCeil.x, onCeil.y, onCeil.z);
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, SanctumService.reversed(p), "天井を歩いている間に、重さが戻りました");
            p.setShiftKeyDown(true);
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, !SanctumService.reversed(p) && !p.hasEffect(MobEffects.LEVITATION), "天井の紋に頭をつけてしゃがんでも、床へ戻りません");
            // 天窓から空へ落ちる：入口へ戻され、重さが戻る
            p.setShiftKeyDown(false);
            p.setPos(onFloor.x, onFloor.y, onFloor.z);
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            p.setShiftKeyDown(true);
            now += 10;
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, SanctumService.reversed(p), "二度めに、床の紋で天井へ落ちません");
            Vec3 sky = def.originVec().add(onFloor.x - def.originVec().x, c1.high() + 1.0, onFloor.z - def.originVec().z);
            p.setPos(sky.x, sky.y, sky.z);
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, !SanctumService.reversed(p), "天窓から空へ落ちても、重さが戻りません");
            // 床の切れ目から落ちる（重さは床へのまま）：入口へ戻される（自動テストの人は動かないので、重さだけ見る）
            Vec3 pit = def.originVec().add(onFloor.x - def.originVec().x, c1.low() - 1.0, onFloor.z - def.originVec().z);
            p.setPos(pit.x, pit.y, pit.z);
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, !SanctumService.reversed(p), "床の切れ目から落ちたあと、重さがおかしい");
            // 回廊の外へ出る：重さが戻る
            p.setShiftKeyDown(false);
            p.setPos(onFloor.x, onFloor.y, onFloor.z);
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            p.setShiftKeyDown(true);
            now += 10;
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, SanctumService.reversed(p), "三度めに、床の紋で天井へ落ちません");
            Vec3 hall = Vec3.atBottomCenterOf(def.world(sanctum.monument())).add(0.0, 0.0, 6.0);
            p.setPos(hall.x, hall.y, hall.z);
            SanctumService.tickGravity(tower, def, sanctum, p, now++);
            check(helper, !SanctumService.reversed(p), "回廊の外へ出ても、重さが戻りません");
        } finally {
            p.setShiftKeyDown(false);
            p.removeEffect(MobEffects.LEVITATION);
            SanctumService.clearLive();
        }
        helper.succeed();
    }

    /**
     * 書庫の天秤の扉：床の皿（重さは床へ）と天井の皿（重さは天井へ）に、決まった秒のうちに人がいると開く。ふたり以上なら2秒、
     * ひとりなら10秒のうち（ひとりで床の皿に乗ってから、天井へ落ちて天井の皿へ）。日が変わると閉じる。静寂の区画：中の人は「静寂」。
     */
    @GameTest(template = EMPTY, batch = "sanctum_balance")
    public static void balanceDoorAndSilence(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(FLOOR);
        ServerLevel tower = FloorDefs.towerLevel(server);
        check(helper, def != null && def.features().sanctum() != null && tower != null, "18階の定義か、塔のディメンションがありません");
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        FloorFeatures.Balance balance = sanctum.balances().get(0);
        Vec3 floorPlate = Vec3.atBottomCenterOf(def.world(balance.floor()));
        Vec3 ceilPlate = Vec3.atBottomCenterOf(def.world(balance.ceiling())).add(0.0, 1.0 - 1.8, 0.0);
        Vec3 aside = floorPlate.add(0.0, 0.0, -2.0);
        FakePlayer a = towerFake(server, "balance_a", floorPlate);
        FakePlayer b = towerFake(server, "balance_b", aside);
        SanctumService.onDayChanged(server);
        SanctumService.clearLive();
        SanctumService.Data data = SanctumService.Data.get(server);
        long now = tower.getGameTime() + 400;
        try {
            // ふたり：床の皿だけ
            SanctumService.testTickBalances(server, def, List.of(a, b), now);
            check(helper, !data.isBalanceOpen(FLOOR, balance.id()), "床の皿だけで、天秤の扉が開きました");
            // 床の皿を降りて3秒後に、天井の皿：間に合わない（ふたりなら2秒）
            a.setPos(aside.x + 1.0, aside.y, aside.z);
            now += 60;
            SanctumService.testSetReversed(b, true);
            b.setPos(ceilPlate.x, ceilPlate.y, ceilPlate.z);
            SanctumService.testTickBalances(server, def, List.of(a, b), now);
            check(helper, !data.isBalanceOpen(FLOOR, balance.id()), "ふたりなのに、3秒あいた皿で天秤の扉が開きました");
            // 床と天井に、同時に
            a.setPos(floorPlate.x, floorPlate.y, floorPlate.z);
            now += 4;
            SanctumService.testTickBalances(server, def, List.of(a, b), now);
            check(helper, data.isBalanceOpen(FLOOR, balance.id()), "床の皿と天井の皿に同時にいても、天秤の扉が開きません");
            // 日が変わると閉じる。ひとり：床の皿に乗ってから5秒のうちに天井の皿へ
            SanctumService.onDayChanged(server);
            SanctumService.clearLive();
            check(helper, !SanctumService.Data.get(server).isBalanceOpen(FLOOR, balance.id()), "日が変わっても、天秤の扉が開いたままです");
            data = SanctumService.Data.get(server);
            SanctumService.testSetReversed(a, false);
            a.setPos(floorPlate.x, floorPlate.y, floorPlate.z);
            now += 4;
            SanctumService.testTickBalances(server, def, List.of(a), now);
            now += 100;
            SanctumService.testSetReversed(a, true);
            a.setPos(ceilPlate.x, ceilPlate.y, ceilPlate.z);
            SanctumService.testTickBalances(server, def, List.of(a), now);
            check(helper, data.isBalanceOpen(FLOOR, balance.id()), "ひとりで床の皿から5秒で天井の皿へ行っても、天秤の扉が開きません");
            // 静寂の区画
            FloorFeatures.Silence chapel = sanctum.silence().stream().filter(FloorFeatures.Silence::complete).findFirst().orElseThrow();
            Vec3 in = def.originVec().add(chapel.box().getCenter().x, chapel.box().minY + 5.0, chapel.box().getCenter().z);
            a.removeEffect(ModEffects.LOST_SILENCE.get());
            b.removeEffect(ModEffects.LOST_SILENCE.get());
            a.setPos(in.x, in.y, in.z);
            b.setPos(floorPlate.x, floorPlate.y, floorPlate.z);
            check(helper, SanctumService.inSilence(def, sanctum, a.position(), true) && !SanctumService.inSilence(def, sanctum, b.position(), false),
                    "静寂の区画の中と外の見分けがおかしい");
            SanctumService.testTickSilence(def, List.of(a, b));
            check(helper, a.hasEffect(ModEffects.LOST_SILENCE.get()) && !b.hasEffect(ModEffects.LOST_SILENCE.get()),
                    "静寂の区画の中の人だけが「静寂」になりません");
            check(helper, a.getEffect(ModEffects.LOST_SILENCE.get()).getDuration() >= SanctumService.SILENCE_KEEP,
                    "静寂の区画の「静寂」が、1秒ごとのかけ直しより短いです");
        } finally {
            a.removeEffect(ModEffects.LOST_SILENCE.get());
            a.removeEffect(MobEffects.LEVITATION);
            b.removeEffect(MobEffects.LEVITATION);
            SanctumService.onDayChanged(server);
            SanctumService.clearLive();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 敵

    /**
     * 白の神殿騎士：盾を構えると、正面から受けるダメージが減る（横・後ろからは、ふつう）。突きは線の上の人だけを打つ。神殿騎士団長
     * （名のある魔物）は、白の神殿騎士を2体呼ぶ（その場かぎり）。団長は兜に金の羽根。
     */
    @GameTest(template = EMPTY, batch = "sanctum_enemies")
    public static void templeKnightGuardThrustCall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TempleKnight knight = spawn(helper, ModEntities.TEMPLE_KNIGHT.get().create(level), new Vec3(1.5, 1.0, 1.5));
        knight.setNoAi(true);
        FakePlayer front = fake(helper, "knight_front");
        FakePlayer back = fake(helper, "knight_back");
        setup(front);
        setup(back);
        knight.setYRot(0.0F);
        knight.setYBodyRot(0.0F);
        front.setPos(knight.getX(), knight.getY(), knight.getZ() + 3.0);
        back.setPos(knight.getX(), knight.getY(), knight.getZ() - 3.0);
        check(helper, !knight.guarding() && Math.abs(knight.damageTakenMultiplier(front) - 1.0) < EPSILON, "構えていない騎士の守りがおかしい");
        knight.raiseGuard();
        double guard = EnemyDefs.forType(ModEntities.TEMPLE_KNIGHT.get()).skill("guard", 0, 0, 0, 0).param("front", 0.3);
        check(helper, knight.guarding() && knight.boneToggles().get("shield_up") && !knight.boneToggles().get("shield_down"),
                "白の神殿騎士が盾を構えないか、構えた盾が見えません");
        check(helper, Math.abs(knight.damageTakenMultiplier(front) - guard) < EPSILON && Math.abs(knight.damageTakenMultiplier(back) - 1.0) < EPSILON,
                "盾の構えが、正面からだけ守るようになっていません");
        // 突き：線の上の人だけ
        FakePlayer side = fake(helper, "knight_side");
        setup(side);
        side.setPos(knight.getX() + 6.0, knight.getY(), knight.getZ());
        check(helper, knight.startThrust(front.position()) && knight.landThrust(List.of(front, side)) == 1, "突きが、線の上の人だけを打ちません");
        knight.discard();
        TempleKnight captain = ModEntities.TEMPLE_KNIGHT.get().create(level);
        check(helper, captain != null, "白の神殿騎士を作れません");
        captain.setVariant(AmemaruMod.id("temple_captain"));
        spawn(helper, captain, new Vec3(1.5, 1.0, 1.5));
        check(helper, captain.captain() && captain.boneToggles().get("plume"), "神殿騎士団長が、名のある魔物の団長になっていないか、羽根がありません");
        check(helper, captain.callKnights(level) == 2, "神殿騎士団長が、白の神殿騎士を2体呼びません");
        List<TempleKnight> called = level.getEntitiesOfClass(TempleKnight.class, captain.getBoundingBox().inflate(8.0), k -> k != captain);
        check(helper, called.size() >= 2 && called.stream().allMatch(TempleKnight::isTransient), "呼ばれた騎士が、世界に出ていないか、その場かぎりになっていません");
        for (TempleKnight k : called) {
            k.discard();
        }
        captain.discard();
        helper.succeed();
    }

    /**
     * 誓約の石像：仲間から離れた「ひとり」が打っても、受けるダメージが減る（仲間がそばにいれば、ふつう。階にひとりなら守らない）。
     * 誓約の鎖は、円の中の人を縛る（縫い止め）。迎えに来た仲間がそばでしゃがむと、ほどける。
     */
    @GameTest(template = EMPTY, batch = "sanctum_enemies")
    public static void oathStatueLoneAndChain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        OathStatue statue = spawn(helper, ModEntities.OATH_STATUE.get().create(level), new Vec3(1.5, 1.0, 1.5));
        statue.setNoAi(true);
        FakePlayer lone = fake(helper, "statue_lone");
        FakePlayer ally = fake(helper, "statue_ally");
        setup(lone);
        setup(ally);
        lone.setPos(statue.getX() + 3.0, statue.getY(), statue.getZ());
        ally.setPos(statue.getX() - 20.0, statue.getY(), statue.getZ());
        check(helper, statue.lone(lone, List.of(lone, ally)), "仲間から20ブロック離れた人が、ひとりになりません");
        check(helper, !statue.lone(lone, List.of(lone)), "階にひとりのときも、ひとりとみなされました");
        ally.setPos(lone.getX() + 2.0, lone.getY(), lone.getZ());
        check(helper, !statue.lone(lone, List.of(lone, ally)), "仲間がそばにいるのに、ひとりとみなされました");
        check(helper, !statue.awake(), "誓約の石像が、はじめから目覚めています");
        // 目覚めは、石の割れる動き（24 tick）のあと
        statue.wake();
        check(helper, !statue.awake(), "誓約の石像が、石の割れる動きの前に目覚めました");
        helper.startSequence().thenIdle(34).thenExecute(() -> {
            check(helper, statue.awake() && statue.boneToggles().get("eyes") && !statue.boneToggles().get("moss"), "誓約の石像が目覚めないか、目が光りません");
            // 誓約の鎖
            ally.setPos(statue.getX() - 20.0, statue.getY(), statue.getZ());
            ally.setShiftKeyDown(false);
            lone.removeEffect(ModEffects.ROOTED.get());
            ally.removeEffect(ModEffects.ROOTED.get());
            check(helper, statue.startChain(lone), "誓約の石像が、誓約の鎖を始めません");
            check(helper, statue.landChain(List.of(lone, ally)) == 1 && lone.hasEffect(ModEffects.ROOTED.get()) && statue.chained().contains(lone.getUUID())
                    && !ally.hasEffect(ModEffects.ROOTED.get()), "誓約の鎖が、円の中の人だけを縛りません");
            ally.setPos(lone.getX() + 1.5, lone.getY(), lone.getZ());
            check(helper, statue.testFree(List.of(lone, ally)) == 0 && lone.hasEffect(ModEffects.ROOTED.get()), "仲間がしゃがんでいないのに、鎖がほどけました");
            ally.setShiftKeyDown(true);
            check(helper, statue.testFree(List.of(lone, ally)) == 1 && !lone.hasEffect(ModEffects.ROOTED.get()) && statue.chained().isEmpty(),
                    "迎えに来た仲間がそばでしゃがんでも、鎖がほどけません");
            ally.setShiftKeyDown(false);
            statue.discard();
        }).thenSucceed();
    }

    /**
     * 沈黙の司祭：沈黙の祈りは、円の中の人を「静寂」の強さ1（予兆の印と仲間の欄も消える）にする。白い祈祷は、まわりの傷ついた魔物を
     * 癒やす。沈黙の大司祭は、ふたりの足もとに祈り、静寂の鐘でまわりの人みなを「静寂」にする。
     */
    @GameTest(template = EMPTY, batch = "sanctum_enemies")
    public static void silentPriestHushMendBell(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SilentPriest priest = spawn(helper, ModEntities.SILENT_PRIEST.get().create(level), new Vec3(1.5, 1.0, 1.5));
        priest.setNoAi(true);
        FakePlayer first = fake(helper, "hush_a");
        FakePlayer second = fake(helper, "hush_b");
        setup(first);
        setup(second);
        first.setPos(priest.getX() + 4.0, priest.getY(), priest.getZ());
        second.setPos(priest.getX() - 6.0, priest.getY(), priest.getZ());
        first.removeEffect(ModEffects.LOST_SILENCE.get());
        second.removeEffect(ModEffects.LOST_SILENCE.get());
        try {
            check(helper, priest.startHush(List.of(first, second)), "沈黙の司祭が、沈黙の祈りを始めません");
            check(helper, priest.landHush(List.of(first, second)) == 1, "沈黙の祈りが、ひとりの円の人だけを打ちません");
            MobEffectInstance hush = first.getEffect(ModEffects.LOST_SILENCE.get());
            check(helper, hush != null && hush.getAmplifier() == 1 && !second.hasEffect(ModEffects.LOST_SILENCE.get()),
                    "沈黙の祈りが、円の中の人を「静寂」の強さ1にしません");
            // 白い祈祷：傷ついた騎士を癒やす
            TempleKnight knight = spawn(helper, ModEntities.TEMPLE_KNIGHT.get().create(level), new Vec3(2.5, 1.0, 1.5));
            knight.setNoAi(true);
            knight.setEnemyHp(knight.getEnemyMaxHp() * 0.5);
            double before = knight.getEnemyHp();
            check(helper, priest.startMend() && priest.landMend() >= 1 && knight.getEnemyHp() > before, "白い祈祷が、傷ついた魔物を癒やしません");
            knight.discard();
            priest.discard();
            first.removeEffect(ModEffects.LOST_SILENCE.get());
            // 沈黙の大司祭
            SilentPriest high = ModEntities.SILENT_PRIEST.get().create(level);
            check(helper, high != null, "沈黙の司祭を作れません");
            high.setVariant(AmemaruMod.id("high_priest"));
            spawn(helper, high, new Vec3(1.5, 1.0, 1.5));
            high.setNoAi(true);
            first.setPos(high.getX() + 4.0, high.getY(), high.getZ());
            second.setPos(high.getX() - 4.0, high.getY(), high.getZ());
            check(helper, high.high() && high.boneToggles().get("mitre"), "沈黙の大司祭が、名のある魔物の大司祭になっていないか、冠がありません");
            check(helper, high.startHush(List.of(first, second)) && high.landHush(List.of(first, second)) == 2, "沈黙の大司祭の祈りが、ふたりに届きません");
            first.removeEffect(ModEffects.LOST_SILENCE.get());
            second.removeEffect(ModEffects.LOST_SILENCE.get());
            check(helper, high.startBell() && high.landBell(List.of(first, second)) == 2 && first.hasEffect(ModEffects.LOST_SILENCE.get())
                    && second.hasEffect(ModEffects.LOST_SILENCE.get()), "静寂の鐘が、まわりの人みなを「静寂」にしません");
            high.discard();
        } finally {
            first.removeEffect(ModEffects.LOST_SILENCE.get());
            second.removeEffect(ModEffects.LOST_SILENCE.get());
        }
        helper.succeed();
    }

    /**
     * 光喰い：光喰らいが決まると、吸われていた人だけが強化を食べられ、暗闇になる。大いなる光喰いは、ふたりを同時に吸い、闇の帳で
     * まわりの人みなの強化を食べる。光喰いは18階のロストの敵。
     */
    @GameTest(template = EMPTY, batch = "sanctum_enemies")
    public static void lightEaterDevourVeil(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LightEater eater = spawn(helper, ModEntities.LIGHT_EATER.get().create(level), new Vec3(1.5, 1.0, 1.5));
        eater.setNoAi(true);
        FakePlayer first = fake(helper, "eater_a");
        FakePlayer second = fake(helper, "eater_b");
        setup(first);
        setup(second);
        first.setPos(eater.getX() + 3.0, eater.getY(), eater.getZ());
        second.setPos(eater.getX() - 3.0, eater.getY(), eater.getZ());
        for (ServerPlayer p : List.of(first, second)) {
            p.removeEffect(MobEffects.DARKNESS);
            p.addEffect(new MobEffectInstance(ModEffects.BLESSING.get(), 600, 0));
        }
        try {
            check(helper, eater.startDevour(List.of(first, second)) && eater.devouring().size() == 1 && eater.stanceActive(),
                    "光喰いが、ひとりを吸う光喰らい（崩せる構え）を始めません");
            check(helper, eater.landDevour(List.of(first, second)) == 1 && !first.hasEffect(ModEffects.BLESSING.get())
                            && first.hasEffect(MobEffects.DARKNESS) && second.hasEffect(ModEffects.BLESSING.get()),
                    "光喰らいが、吸われていた人だけの強化を食べ、暗闇にしません");
            eater.discard();
            first.addEffect(new MobEffectInstance(ModEffects.BLESSING.get(), 600, 0));
            LightEater great = ModEntities.LIGHT_EATER.get().create(level);
            check(helper, great != null, "光喰いを作れません");
            great.setVariant(AmemaruMod.id("great_eater"));
            spawn(helper, great, new Vec3(1.5, 1.0, 1.5));
            great.setNoAi(true);
            check(helper, great.great() && great.boneToggles().get("crown"), "大いなる光喰いが、名のある魔物になっていないか、冠がありません");
            check(helper, great.startDevour(List.of(first, second)) && great.devouring().size() == 2, "大いなる光喰いが、ふたりを同時に吸いません");
            great.landDevour(List.of(first, second));
            first.addEffect(new MobEffectInstance(ModEffects.BLESSING.get(), 600, 0));
            second.addEffect(new MobEffectInstance(ModEffects.BLESSING.get(), 600, 0));
            check(helper, great.startVeil() && great.landVeil(List.of(first, second)) == 2 && !first.hasEffect(ModEffects.BLESSING.get())
                    && !second.hasEffect(ModEffects.BLESSING.get()), "闇の帳が、まわりの人みなの強化を食べません");
            EnemyDef def = EnemyDefs.forType(ModEntities.LIGHT_EATER.get());
            check(helper, def != null && def.lost() && def.floor() == FLOOR, "光喰いが、18階のロストの敵になっていません");
            great.discard();
        } finally {
            for (ServerPlayer p : List.of(first, second)) {
                p.removeEffect(MobEffects.DARKNESS);
                p.removeEffect(ModEffects.BLESSING.get());
            }
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- ボス

    /**
     * 問いかけの像（天秤の問い）：構えを崩すとひざをつき、多く受ける。東西の皿の人の数が釣り合えば（差が1まで）、だれも裁かれず、
     * 像がゆらいで多く受ける。傾けば、重い方の皿の人と、皿の外の人が裁かれる。ひとりなら、どちらかの皿に乗れば釣り合う。
     * 傾いた裁き（しくじったときの一撃）は、大技より強い。
     */
    @GameTest(template = EMPTY, batch = "sanctum_boss", timeoutTicks = 200)
    public static void inquirerScales(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.INQUIRER.get());
        check(helper, def != null && def.floor() == FLOOR && def.pity(), "問いかけの像の定義がないか、18階のボスになっていません");
        for (String name : Inquirer.SKILLS) {
            check(helper, def.skills().containsKey(name), "問いかけの像の技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("judge") && def.skills().containsKey("volley") && def.skills().containsKey("nova"),
                "傾いた裁きか、全員を狙う技の定義がありません");
        check(helper, def.skill("nova", 0, 0, 0, 0).power() < def.skill("judge", 0, 0, 0, 0).power(),
                "傾いた裁き（しくじったときの一撃）が、大技より強くなっていません");
        Inquirer boss = spawn(helper, ModEntities.INQUIRER.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer a = fake(helper, "scales_a");
        FakePlayer b = fake(helper, "scales_b");
        FakePlayer c = fake(helper, "scales_c");
        FakePlayer d = fake(helper, "scales_d");
        for (FakePlayer p : List.of(a, b, c, d)) {
            setup(p);
        }
        BlockPos center = boss.blockPosition();
        List<BlockPos> pans = List.of(center.offset(-10, 0, 0), center.offset(10, 0, 0));
        List<BlockPos> answers = List.of(center.offset(0, 0, -10), center.offset(0, 0, 10));
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            boss.testTargets(List.of(a, b, c, d));
            boss.testMarks(pans, answers);
            // 構えを崩す
            check(helper, boss.startScales(level) && boss.boneToggles().get("scales_up") && boss.stanceActive(),
                    "問いかけの像が、天秤の問い（崩せる構え）を始めないか、天秤を掲げません");
            boss.addEffect(new MobEffectInstance(ModEffects.STAGGER.get(), 40, 0));
        }).thenIdle(3).thenExecute(() -> {
            EnemyDef.Skill scales = def.skill("scales", 0, 0, 0, 0);
            check(helper, boss.scalesBroken() == 1 && Math.abs(boss.damageTakenMultiplier(null) - scales.param("stagger_taken", 1.3)) < EPSILON,
                    "天秤の構えをよろめかせても崩れないか、ひざをついて多く受けません");
            // 釣り合う：西にふたり、東にふたり
            check(helper, boss.startScales(level), "二度めの天秤の問いを始めません");
            stand(a, pans.get(0), 1.0);
            stand(b, pans.get(0), -1.0);
            stand(c, pans.get(1), 1.0);
            stand(d, pans.get(1), -1.0);
            check(helper, boss.landScales(level, List.of(a, b, c, d)) == 0 && boss.scalesDone() >= 1,
                    "東西の皿の人の数が釣り合っても、だれかが裁かれました");
            check(helper, Math.abs(boss.damageTakenMultiplier(null) - scales.param("sway_taken", 1.2)) < EPSILON,
                    "天秤が釣り合っても、像がゆらいで多く受けません");
            // 傾く：西に3人、ひとりは皿の外
            check(helper, boss.startScales(level), "三度めの天秤の問いを始めません");
            stand(c, pans.get(0), 0.0);
            d.setPos(d.getX(), d.getY(), d.getZ() + 30.0);
            check(helper, boss.landScales(level, List.of(a, b, c, d)) == 4 && boss.scalesTilted() == 1,
                    "天秤が傾いても、重い方の皿の人と皿の外の人が裁かれません");
            // ひとり：どちらかの皿に乗れば釣り合う
            boss.testTargets(List.of(a));
            check(helper, boss.startScales(level), "ひとりのとき、天秤の問いを始めません");
            stand(a, pans.get(1), 0.0);
            check(helper, boss.landScales(level, List.of(a)) == 0, "ひとりで東の皿に乗っても、天秤が釣り合いません");
            boss.testTargets(null);
            boss.testMarks(null, null);
            boss.discard();
        }).thenSucceed();
    }

    /**
     * 問いかけの像（問い）：問いの間は、像は打たれない。答えの円（北が「はい」、南が「いいえ」）に立った人の数の多い方で、次の段階の
     * 攻め方が決まる（問い1：はい→隔ての型・いいえ→分かちの型。問い2：信じる→委ねの型・信じない→疑いの型。割れたか、だれも答え
     * なければ揺らぎの型）。答えは、人ごとに残る（最終決戦で使う）。隔ての型はみなを「孤立」に、痛みの糸は結ばれた相手にも痛みを分け、
     * 委ねの印は印の中の人みなで一撃を分けて受け、疑いの型は白い影を呼んで、像は打たれにくくなる。
     */
    @GameTest(template = EMPTY, batch = "sanctum_boss", timeoutTicks = 200)
    public static void inquirerQuestionsAndModes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        Inquirer boss = spawn(helper, ModEntities.INQUIRER.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer a = fake(helper, "ask_a");
        FakePlayer b = fake(helper, "ask_b");
        FakePlayer c = fake(helper, "ask_c");
        FakePlayer d = fake(helper, "ask_d");
        List<FakePlayer> all = List.of(a, b, c, d);
        for (FakePlayer p : all) {
            setup(p);
        }
        BlockPos center = boss.blockPosition();
        List<BlockPos> pans = List.of(center.offset(-10, 0, 0), center.offset(10, 0, 0));
        List<BlockPos> answers = List.of(center.offset(0, 0, -10), center.offset(0, 0, 10));
        AnswerRecord record = AnswerRecord.get(server);
        record.clear();
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            boss.testTargets(List.of(a, b, c, d));
            boss.testMarks(pans, answers);
            // 問い1：3人が「はい」、ひとりが「いいえ」
            boss.startQuestion(level, 1);
            check(helper, boss.asking() == 1 && boss.risen() && Math.abs(boss.damageTakenMultiplier(null)) < EPSILON,
                    "問いの間に、像が浮かばないか、打たれます");
            stand(a, answers.get(0), 1.0);
            stand(b, answers.get(0), -1.0);
            stand(c, answers.get(0), 0.0);
            stand(d, answers.get(1), 0.0);
            check(helper, AnswerRecord.YES.equals(boss.closeQuestion(level, List.of(a, b, c, d))) && "apart".equals(boss.mode2())
                    && boss.asking() == 0 && !boss.risen(), "問い1の多数決（はい）で、隔ての型になりません");
            Map<String, Integer> counts = record.counts(Inquirer.Q_LOSE);
            check(helper, counts.getOrDefault(AnswerRecord.YES, 0) == 3 && counts.getOrDefault(AnswerRecord.NO, 0) == 1
                            && AnswerRecord.NO.equals(record.answerOf(Inquirer.Q_LOSE, d.getUUID())),
                    "問い1の答えが、人ごとに残りません：" + counts);
            // 問い2：ひとりが「信じる」、ひとりが「信じない」、ふたりは答えない → 割れた
            boss.startQuestion(level, 2);
            stand(a, answers.get(0), 0.0);
            stand(b, answers.get(1), 0.0);
            c.setPos(c.getX() + 30.0, c.getY(), c.getZ());
            d.setPos(d.getX() - 30.0, d.getY(), d.getZ() + 20.0);
            check(helper, AnswerRecord.SPLIT.equals(boss.closeQuestion(level, List.of(a, b, c, d))) && "sway".equals(boss.mode3()),
                    "問い2が割れても、揺らぎの型になりません");
            check(helper, AnswerRecord.SILENT.equals(record.answerOf(Inquirer.Q_TRUST, c.getUUID())), "答えなかった人が、答えないことに残りません");
            // だれも答えない
            boss.startQuestion(level, 2);
            stand(a, center.offset(0, 0, 0), 0.0);
            b.setPos(a.getX() + 30.0, a.getY(), a.getZ());
            check(helper, AnswerRecord.SILENT.equals(boss.closeQuestion(level, List.of(a, b, c, d))) && record.verdicts(Inquirer.Q_TRUST).size() == 2,
                    "だれも答えないときの答えが、沈黙として残りません");
            // 隔ての型：みなが「孤立」
            for (FakePlayer p : all) {
                p.removeEffect(ModEffects.LOST_ISOLATION.get());
            }
            check(helper, boss.forceSkill("apart") && all.stream().allMatch(p -> p.hasEffect(ModEffects.LOST_ISOLATION.get())),
                    "隔ての光で、みなが「孤立」になりません");
            // 痛みの糸：結ばれた相手にも痛みを分ける
            Vec3 base = Vec3.atBottomCenterOf(center).add(4.0, 0.0, 4.0);
            a.setPos(base.x, base.y, base.z);
            b.setPos(base.x + 3.0, base.y, base.z);
            boss.testThread(a, b);
            check(helper, boss.threaded(a) && boss.threaded(b) && !boss.threaded(c), "痛みの糸が、決めたふたりを結びません");
            check(helper, boss.testHit(a, 1.0) == 2 && boss.testHit(c, 1.0) == 1, "痛みの糸で結ばれた相手だけが、痛みを分けて受けません");
            // 委ねの印：印の中のふたりで、一撃を分けて受ける
            boss.testTargets(List.of(a, b));
            a.setPos(base.x, base.y, base.z);
            b.setPos(base.x + 0.5, base.y, base.z);
            boss.testThread(c, d);
            check(helper, boss.forceSkill("trust") && boss.landTrust(level, List.of(a, b)) == 2, "委ねの印の中のふたりが、一撃を分けて受けません");
            // 疑いの型：白い影が出ると、像は打たれにくい・みなが「名奪い」
            for (FakePlayer p : List.of(a, b)) {
                p.removeEffect(ModEffects.LOST_NAMELESS.get());
            }
            double before = boss.damageTakenMultiplier(null);
            int made = boss.summonShadows(level, List.of(a, b));
            EnemyDef.Skill doubt = EnemyDefs.forType(ModEntities.INQUIRER.get()).skill("doubt", 0, 0, 0, 0);
            check(helper, made == 2 && Math.abs(boss.damageTakenMultiplier(null) - before * doubt.param("guard", 0.7)) < EPSILON
                            && a.hasEffect(ModEffects.LOST_NAMELESS.get()) && b.hasEffect(ModEffects.LOST_NAMELESS.get()),
                    "白い影が出ても、像が打たれにくくならないか、みなが「名奪い」になりません（" + made + "）");
            for (DoubtShadow shadow : level.getEntitiesOfClass(DoubtShadow.class, boss.getBoundingBox().inflate(40.0))) {
                check(helper, shadow.isTransient(), "白い影が、その場かぎりになっていません");
                shadow.discard();
            }
        }).thenExecute(() -> {
            for (FakePlayer p : all) {
                p.removeEffect(ModEffects.LOST_ISOLATION.get());
                p.removeEffect(ModEffects.LOST_NAMELESS.get());
            }
            record.clear();
            boss.testTargets(null);
            boss.testMarks(null, null);
            boss.discard();
        }).thenSucceed();
    }

    // ---------------------------------------------------------------- 物語と品

    /**
     * 物語・会話・クエスト・記録・素材・ブロック・曲・敵の定義。18日目の言葉の決まり：NULLの言葉はです・ますで、「！」を使わない
     * （ノアへの「……まだ、そこにいたのか」は確定設定の言葉のまま）。NULLの目的は、計画書を読んだあと（18日目）。ノアの正体は出さない。
     * 19日目より先の言葉（「呼んだのは、わたし」）・エンディングの言葉は出さない。
     */
    @GameTest(template = EMPTY, batch = "sanctum_layout")
    public static void floor18StoryAndItems(GameTestHelper helper) {
        List<String> banned = List.of("NULLの心", "切り離された", "NULLの一部", "呼んだのは、わたし", "おかえり", "痛みを消せば、愛も消える");
        boolean noaLine = false;
        boolean fifthLine = false;
        for (String id : List.of("enter", "landing", "colonnade", "hall", "oath_room", "ante", "gravity", "gravity2", "archive", "chapel", "hidden",
                "statues", "undercroft", "ncor", "plaza", "arena", "oath", "noa", "founders_oath", "plan", "null_goal_all", "first_kill")) {
            StoryEventDef event = StoryEventManager.get(AmemaruMod.id("floor18/" + id));
            check(helper, event != null, "18階のストーリーイベント「" + id + "」がありません");
            for (StoryEventDef.Step step : event.steps()) {
                JsonElement text = step.json().get("text");
                if (text == null) {
                    continue;
                }
                String t = text.getAsString();
                for (String word : banned) {
                    check(helper, !t.contains(word), "18階の物語に、まだ出さない言葉「" + word + "」があります：" + t);
                }
                JsonElement speaker = step.json().get("speaker");
                if (speaker != null && "NULL".equals(speaker.getAsString())) {
                    check(helper, !t.contains("！") && !t.contains("!"), "NULLの言葉に「！」があります：" + t);
                    if (t.equals("……まだ、そこにいたのか")) {
                        noaLine = "noa".equals(id);
                    } else {
                        check(helper, t.contains("です") || t.contains("ます") || t.contains("ません") || t.contains("ました")
                                || t.contains("ください"), "NULLの言葉が、です・ますになっていません：" + t);
                    }
                    if (t.equals("ですから、私は消します。あなたがたが、もう二度と泣かないように")) {
                        fifthLine = "plan".equals(id) || fifthLine;
                    }
                }
            }
        }
        check(helper, noaLine, "誓いの碑の前の場面に、NULLのノアへの言葉「……まだ、そこにいたのか」がありません");
        check(helper, fifthLine, "最終断絶の計画書の場面に、NULLの5行目の言葉がありません");
        StoryEventDef noa = StoryEventManager.get(AmemaruMod.id("floor18/noa"));
        check(helper, noa.conditions().dayMin() == 18, "誓いの碑の前の場面が、18日目からになっていません");
        check(helper, setsFlag(StoryEventManager.get(SanctumService.PLAN_EVENT), SanctumService.NULL_GOAL.toString()),
                "最終断絶の計画書の場面が、物語フラグ ch4/null_goal を立てません");
        check(helper, setsFlag(StoryEventManager.get(AmemaruMod.id("floor18/first_kill")), SanctumService.INQUIRER_DOWN.toString()),
                "18階の初撃破で、物語フラグ ch4/inquirer_down が立ちません");
        for (String id : List.of("ernesto/null_goal", "noa/sanctum")) {
            check(helper, DialogueDefs.get(AmemaruMod.id(id)) != null, "18日目の会話「" + id + "」がありません");
        }
        check(helper, QuestDefs.get(AmemaruMod.id("null_goal")) != null, "クエスト「null_goal」がありません");
        for (String id : List.of("f18_founders_oath", "f18_final_severance")) {
            RecordDef record = RecordDefs.get(AmemaruMod.id(id));
            check(helper, record != null && record.floor() == FLOOR, "古代記録「" + id + "」がありません");
        }
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.inquirer")), "問いかけの像の曲がありません");
        for (String item : List.of("oath_steel_shard", "oath_stone_chip", "hush_incense", "eater_membrane", "temple_gold_leaf", "broken_halo",
                "oath_fragment", "oath_slot", "oath_shrine", "gravity_glyph", "balance_plate", "sanctum_door", "sanctum_record")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(item)), "18階の品「" + item + "」がありません");
        }
        for (String egg : List.of("temple_knight", "oath_statue", "silent_priest", "light_eater", "doubt_shadow", "inquirer")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(egg + "_spawn_egg")), egg + " のスポーンエッグがありません");
        }
        for (String block : List.of("oath_slot", "oath_shrine", "gravity_glyph", "balance_plate", "sanctum_door", "sanctum_record")) {
            check(helper, ForgeRegistries.BLOCKS.containsKey(AmemaruMod.id(block)), "18階のブロック「" + block + "」がありません");
        }
        for (String id : List.of("temple_knight", "oath_statue", "silent_priest", "light_eater", "doubt_shadow", "gilded_eater", "temple_captain",
                "high_priest", "great_eater", "inquirer")) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(id));
            check(helper, def != null && def.floor() == FLOOR, "18階の敵「" + id + "」の定義がありません");
        }
        check(helper, jp.amemaru.lostconnection.guild.TitleDefs.sorted().stream().anyMatch(t -> AmemaruMod.id("answered").equals(t.id())),
                "隠し称号「答えた人」（ヒントは18階の問いかけの像）がありません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 12月7日：18階の祈願（神域の祈願）

    /**
     * 12月7日：18階の祈願「神域の祈願」と祈願札。★5「誓痕の拳」（モンク・Lv78・いつも上限・本人専用。誓痕〈直前の8秒に受けた
     * ダメージが最大HPの10%ごとに +5%〉と、誓盾〈6ブロック以内の味方の受けるダメージの10%を代わりに受ける〉。GeckoLib の豪華な形）と、
     * 固有スキル「誓痕の構え」（まわりの仲間〈自分も〉と盾結び・ついてまわって敵をこちらへ向かせる陣）。★4の誓いの指輪（誓痕 +2%）と
     * 静けさの香袋（静寂の時間 −50%）・琥珀と菫の結晶果。★3は18階の素材。
     */
    @GameTest(template = EMPTY, batch = "sanctum_wish")
    public static void floor18Wish(GameTestHelper helper) {
        jp.amemaru.lostconnection.gacha.GachaRules.Banner banner = jp.amemaru.lostconnection.gacha.GachaRules.current().bannerOfFloor(FLOOR);
        check(helper, banner != null && "sanctum".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_sanctum"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "18階の祈願（神域の祈願と祈願札）がありません");
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id("oath_scar_fists")),
                "18階の祈願の★5が、誓痕の拳ではありません");
        jp.amemaru.lostconnection.equipment.EquipmentDef weapon =
                jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("oath_scar_fists"));
        check(helper, weapon != null && weapon.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNIQUE && weapon.fixed()
                        && weapon.binding() == jp.amemaru.lostconnection.equipment.EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 78 && weapon.jobs().contains(AmemaruMod.id("monk")),
                "誓痕の拳が、Lv78・モンクの、いつも上限・本人専用のユニーク武器ではありません");
        jp.amemaru.lostconnection.equipment.SpecialEffect scar = weapon.effects().stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.OATH_SCAR).findFirst().orElse(null);
        jp.amemaru.lostconnection.equipment.SpecialEffect guard = weapon.effects().stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.OATH_GUARD).findFirst().orElse(null);
        check(helper, scar != null && Math.abs(scar.percent() - 5.0) < EPSILON && Math.abs(scar.threshold() - 8.0) < EPSILON
                        && guard != null && Math.abs(guard.percent() - 10.0) < EPSILON && Math.abs(guard.threshold() - 6.0) < EPSILON,
                "誓痕の拳の特殊効果が、誓痕（8秒・+5%）と誓盾（6ブロック・10%）ではありません");
        String scarText = scar.describe().getString();
        check(helper, scarText.contains("直前の8秒に受けたダメージ") && scarText.contains("最大HPの10%") && scarText.contains("+5%"),
                "誓痕の説明文がありません：" + scarText);
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("oath_scar_fists")) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                "誓痕の拳が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        net.minecraft.tags.TagKey<net.minecraft.world.item.Item> monk = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ITEM, AmemaruMod.id("weapons/monk"));
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("oath_scar_fists")).builtInRegistryHolder().is(monk),
                "誓痕の拳が、モンクの武器のタグに入っていません");
        jp.amemaru.lostconnection.equipment.UniqueSkillDef skill =
                jp.amemaru.lostconnection.equipment.UniqueSkills.forItem(AmemaruMod.id("oath_scar_fists"));
        check(helper, skill != null && "unique_oath_scar".equals(skill.skill().fx())
                        && skill.skill().delivery().type() == jp.amemaru.lostconnection.job.def.DeliveryDef.Type.AROUND,
                "誓痕の拳の固有スキル「誓痕の構え」（まわりの仲間に）がありません");
        List<jp.amemaru.lostconnection.job.def.EffectDef> effects = skill.skill().effects();
        jp.amemaru.lostconnection.job.def.EffectDef zone = effects.stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.ZONE).findFirst().orElse(null);
        check(helper, effects.stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.SHIELD_BOND)
                        && zone != null && zone.follow()
                        && zone.nested().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.TAUNT)
                        && zone.nested().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.DAMAGE),
                "誓痕の構えに、仲間との盾結びと、ついてまわって敵をこちらへ向かせ、打つ陣がありません");
        check(helper, skill.skill().cooldown(1) == 50 && skill.skill().mpCost(1) == 32, "誓痕の構えが、MP32・50秒ではありません");
        int accessories = 0;
        for (jp.amemaru.lostconnection.gacha.GachaRules.Entry entry : banner.pool(4)) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == FLOOR && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.LEGENDARY,
                        entry.item() + " が、18階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "18階の祈願の★4のアクセサリーが2つ（誓いの指輪と静けさの香袋）ではありません：" + accessories);
        jp.amemaru.lostconnection.accessory.AccessoryDef ring = accessory("oath_ring");
        check(helper, ring != null && ring.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.RING && ring.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.OATH_SCAR
                                && Math.abs(e.percent() - 2.0) < EPSILON && Math.abs(e.threshold() - 8.0) < EPSILON),
                "誓いの指輪の効き目が「誓痕（8秒・+2%）」ではありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef charm = accessory("hush_sachet");
        check(helper, charm != null && charm.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM && charm.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.HUSH_WARD
                                && Math.abs(e.percent() - 50.0) < EPSILON),
                "静けさの香袋の効き目が「静寂の時間 −50%」ではありません");
        String ringText = net.minecraft.network.chat.Component.translatable("item.amemaru.oath_ring.effect").getString();
        String charmText = net.minecraft.network.chat.Component.translatable("item.amemaru.hush_sachet.effect").getString();
        check(helper, ringText.contains("最大HPの10%") && ringText.contains("+2%"), "誓いの指輪の説明文がありません：" + ringText);
        check(helper, charmText.contains("静寂") && charmText.contains("−50%"), "静けさの香袋の説明文がありません：" + charmText);
        for (String fruit : List.of("crystal_fruit_amber", "crystal_fruit_violet")) {
            check(helper, banner.pool(4).stream().anyMatch(e -> e.item().equals(AmemaruMod.id(fruit))), "18階の祈願の★4に " + fruit + " がありません");
        }
        for (String material : List.of("oath_steel_shard", "temple_gold_leaf")) {
            check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id(material))),
                    "18階の祈願の★3に、18階の素材（" + material + "）がありません");
        }
        helper.succeed();
    }

    /**
     * 12月7日：特殊効果「誓痕」（oath_scar。18階の祈願の★5「誓痕の拳」・★4「誓いの指輪」）：直前の8秒に受けたダメージが、最大HPの
     * 10%になるごとに、与えるダメージ +5%（5段まで。近接もスキルも）。受けていなければ上がらない。8秒より前の傷は数えない。
     * 誓いの指輪（+2%）はかけ合わせる。持ちかえると、指輪の分だけ。
     */
    @GameTest(template = EMPTY, batch = "sanctum_wish")
    public static void oathScarSteps(GameTestHelper helper) {
        FakePlayer monk = fake(helper, "scar_monk");
        PlayerData data = setup(monk);
        LevelService.setLevel(monk, data, 78);
        jp.amemaru.lostconnection.job.JobService.setJobForced(monk, data,
                jp.amemaru.lostconnection.job.def.SkillRegistry.get().job(AmemaruMod.id("monk")));
        LevelService.recompute(monk, data);
        net.minecraft.world.entity.monster.Zombie target = net.minecraft.world.entity.EntityType.ZOMBIE.create(helper.getLevel());
        check(helper, target != null, "的のゾンビを作れません");
        target.moveTo(monk.getX() + 2.0, monk.getY(), monk.getZ());
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(monk).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler rings =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.RING.curiosId());
        check(helper, rings != null, "指輪の枠がありません");
        jp.amemaru.lostconnection.equipment.GearEffects.resetTaken();
        try {
            for (int i = 0; i < rings.getStacks().getSlots(); i++) {
                rings.getStacks().setStackInSlot(i, ItemStack.EMPTY);
            }
            monk.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("oath_scar_fists"))));
            LevelService.recompute(monk, data);
            double maxHp = data.getStats().maxHp();
            check(helper, maxHp > 0, "最大HPがありません");
            double base = jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(monk, target, false);
            check(helper, Math.abs(base - 1.0) < 1.0e-4, "傷を受ける前から、与えるダメージが上がっています：" + base);
            long now = monk.serverLevel().getGameTime();
            // 最大HPの25%を受けた：2段（+10%）。近接もスキルも
            jp.amemaru.lostconnection.equipment.GearEffects.onTaken(monk, maxHp * 0.25, now);
            double two = jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(monk, target, false);
            check(helper, Math.abs(two - 1.10) < 1.0e-4, "最大HPの25%を受けても、与えるダメージが +10%（2段）になりません：" + two);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(monk, target, true) - 1.10) < 1.0e-4,
                    "スキルの攻撃に、誓痕が効きません");
            // たくさん受けても5段（+25%）まで
            jp.amemaru.lostconnection.equipment.GearEffects.onTaken(monk, maxHp * 2.0, now);
            double capped = jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(monk, target, false);
            check(helper, Math.abs(capped - 1.25) < 1.0e-4, "誓痕が5段（+25%）で止まりません：" + capped);
            // 8秒より前の傷は数えない
            jp.amemaru.lostconnection.equipment.GearEffects.resetTaken();
            jp.amemaru.lostconnection.equipment.GearEffects.onTaken(monk, maxHp * 0.5, now - 8 * 20 - 1);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(monk, target, false) - 1.0) < 1.0e-4,
                    "8秒より前に受けた傷で、誓痕が残っています");
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.scarSteps(monk, data, 8.0, now) == 0
                            && jp.amemaru.lostconnection.equipment.GearEffects.scarSteps(monk, data, 30.0, now) == 5,
                    "誓痕の段を、受けた時から数えていません");
            // 誓いの指輪（+2%）はかけ合わせる。指輪の数値（HPなど）で最大HPが変わるので、着けてから最大HPを読み直す
            ItemStack ring = new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("oath_ring")));
            jp.amemaru.lostconnection.accessory.AccessoryDef ringDef = accessory("oath_ring");
            check(helper, ringDef != null, "誓いの指輪の定義がありません");
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(ring, ringDef, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(18L), false, null, 1);
            rings.getStacks().setStackInSlot(0, ring);
            LevelService.recompute(monk, data);
            double ringedHp = data.getStats().maxHp();
            jp.amemaru.lostconnection.equipment.GearEffects.resetTaken();
            jp.amemaru.lostconnection.equipment.GearEffects.onTaken(monk, ringedHp * 0.25, now);
            double both = jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(monk, target, false);
            check(helper, Math.abs(both - 1.10 * 1.04) < 1.0e-4, "誓痕の拳と誓いの指輪で、2段の +10% と +4% になりません：" + both);
            // 持ちかえると、指輪の分だけ（拳のHPがなくなって最大HPが下がるので、受けた傷は読み直した最大HPの25%のまま、2段）
            monk.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(monk, data);
            jp.amemaru.lostconnection.equipment.GearEffects.resetTaken();
            jp.amemaru.lostconnection.equipment.GearEffects.onTaken(monk, data.getStats().maxHp() * 0.25, now);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.outgoingMultiplier(monk, target, false) - 1.04) < 1.0e-4,
                    "拳を持ちかえたのに、拳の誓痕が残っています");
        } finally {
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            monk.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(monk, data);
            jp.amemaru.lostconnection.equipment.GearEffects.resetTaken();
            target.discard();
        }
        helper.succeed();
    }

    /**
     * 12月7日：特殊効果「静寂よけ」（hush_ward。18階の祈願の★4「静けさの香袋」）：ロスト状態「静寂」の時間 −50%（ロスト耐性のあとに
     * かける）。ほかのロスト状態（断絶）には効かない。外すと戻る。静寂の聖堂の「完全な静寂の区画」は、短くなっても途切れない
     * （{@code LostService#keep}。1秒ごとのかけ直しより長く残す）。
     */
    @GameTest(template = EMPTY, batch = "sanctum_wish")
    public static void hushSachetSilence(GameTestHelper helper) {
        FakePlayer player = fake(helper, "hush_sachet");
        PlayerData data = setup(player);
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charms =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charms != null, "お守りの枠がありません");
        net.minecraft.world.effect.MobEffect silence = ModEffects.LOST_SILENCE.get();
        net.minecraft.world.effect.MobEffect sever = ModEffects.LOST_SEVER.get();
        try {
            for (int i = 0; i < charms.getStacks().getSlots(); i++) {
                charms.getStacks().setStackInSlot(i, ItemStack.EMPTY);
            }
            LevelService.recompute(player, data);
            player.removeEffect(silence);
            player.removeEffect(sever);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.hushWard(player) == 0.0, "香袋なしで、静寂よけが効いています");
            jp.amemaru.lostconnection.combat.LostService.inflict(player, silence, 200, 1);
            jp.amemaru.lostconnection.combat.LostService.inflict(player, sever, 200);
            MobEffectInstance plain = player.getEffect(silence);
            MobEffectInstance plainSever = player.getEffect(sever);
            check(helper, plain != null && plainSever != null, "静寂・断絶になりません");
            int silenceBefore = plain.getDuration();
            int severBefore = plainSever.getDuration();
            player.removeEffect(silence);
            player.removeEffect(sever);
            ItemStack sachet = new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("hush_sachet")));
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("hush_sachet");
            check(helper, def != null, "静けさの香袋の定義がありません");
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(sachet, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(18L), false, null, 1);
            charms.getStacks().setStackInSlot(0, sachet);
            LevelService.recompute(player, data);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.hushWard(player) - 50.0) < EPSILON,
                    "静けさの香袋で、静寂よけが50%になりません：" + jp.amemaru.lostconnection.equipment.GearEffects.hushWard(player));
            jp.amemaru.lostconnection.combat.LostService.inflict(player, silence, 200, 1);
            jp.amemaru.lostconnection.combat.LostService.inflict(player, sever, 200);
            MobEffectInstance warded = player.getEffect(silence);
            MobEffectInstance wardedSever = player.getEffect(sever);
            check(helper, warded != null && Math.abs(warded.getDuration() - silenceBefore * 0.5) <= 1.0,
                    "静けさの香袋で、静寂の時間が半分になりません：" + silenceBefore + " → " + (warded == null ? -1 : warded.getDuration()));
            check(helper, warded.getAmplifier() == 1, "静けさの香袋で、静寂の強さが変わりました");
            check(helper, wardedSever != null && wardedSever.getDuration() == severBefore,
                    "静けさの香袋が、断絶の時間まで変えています：" + severBefore + " → " + (wardedSever == null ? -1 : wardedSever.getDuration()));
            // 完全な静寂の区画：香袋で短くなっても、1秒ごとのかけ直しより長く残す（途切れない）
            player.removeEffect(silence);
            jp.amemaru.lostconnection.combat.LostService.inflict(player, silence, 40);
            MobEffectInstance shortOne = player.getEffect(silence);
            check(helper, shortOne != null && shortOne.getDuration() < SanctumService.SILENCE_KEEP,
                    "静けさの香袋で、短い静寂が短くなりません：" + (shortOne == null ? -1 : shortOne.getDuration()));
            jp.amemaru.lostconnection.combat.LostService.keep(player, silence, SanctumService.SILENCE_KEEP);
            MobEffectInstance kept = player.getEffect(silence);
            check(helper, kept != null && kept.getDuration() >= SanctumService.SILENCE_KEEP && kept.getDuration() > 20 && kept.getAmplifier() == 0,
                    "完全な静寂の区画の静寂が、1秒ごとのかけ直しより長く残りません：" + (kept == null ? -1 : kept.getDuration()));
            // 外すと戻る
            charms.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            LevelService.recompute(player, data);
            player.removeEffect(silence);
            jp.amemaru.lostconnection.combat.LostService.inflict(player, silence, 200, 1);
            MobEffectInstance again = player.getEffect(silence);
            check(helper, again != null && again.getDuration() == silenceBefore, "香袋を外しても、静寂が短いままです");
        } finally {
            charms.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            LevelService.recompute(player, data);
            player.removeEffect(silence);
            player.removeEffect(sever);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    /** 場面の手順に、その物語フラグを立てる手順があるか。 */
    private static boolean setsFlag(StoryEventDef event, String flag) {
        for (StoryEventDef.Step step : event.steps()) {
            if ("amemaru:set_flags".equals(step.type()) && step.json().toString().contains(flag)) {
                return true;
            }
        }
        return false;
    }

    /** 持っている誓いの欠片の数。 */
    private static int fragments(ServerPlayer player) {
        int n = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof OathFragmentItem) {
                n += player.getInventory().getItem(i).getCount();
            }
        }
        return n;
    }

    private static int count(MinecraftServer server, FloorDef def) {
        return SanctumService.count(server, def)[0];
    }

    /** 皿・答えの円の上に立たせる（{@code dx}：横にずらす）。 */
    private static void stand(ServerPlayer player, BlockPos mark, double dx) {
        Vec3 at = Vec3.atBottomCenterOf(mark);
        player.setPos(at.x + dx, at.y, at.z);
    }

    private static <T extends Entity> T spawn(GameTestHelper helper, T entity, Vec3 local) {
        check(helper, entity != null, "敵を作れません");
        Vec3 at = helper.absoluteVec(local);
        entity.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static jp.amemaru.lostconnection.accessory.AccessoryDef accessory(String name) {
        net.minecraft.world.item.Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
        return item == null ? null : jp.amemaru.lostconnection.accessory.AccessoryDefs.get(item);
    }

    private static PlayerData setup(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, 70);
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

    /** 塔の世界の、決まった所に置いた自動テストの人（欠片・逆さの回廊・天秤の扉は、塔の世界の18階の中でだけ使える）。 */
    private static FakePlayer towerFake(MinecraftServer server, String name, Vec3 at) {
        FakePlayer player = FakePlayerFactory.get(FloorDefs.towerLevel(server), profile(name));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static GameProfile profile(String name) {
        String full = "amg_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f18:" + name).getBytes(StandardCharsets.UTF_8));
        return new GameProfile(id, profileName);
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
