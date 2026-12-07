package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.HeavenWing;
import jp.amemaru.lostconnection.enemy.sky.CloudWhale;
import jp.amemaru.lostconnection.enemy.sky.GaleEcho;
import jp.amemaru.lostconnection.enemy.sky.WhiteHerald;
import jp.amemaru.lostconnection.enemy.sky.WingSoldier;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.sky.SkyService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * 16階「天空の回廊」（12月6日。Phase 8 その15）：階の定義（光の橋・灯の橋と天門の灯・風の流れ・白い空・天門・封印）、光の橋（ふたりで
 * 架ける・人が残れば消えない・離れると薄れて消える・ひとりの橋は時間で消える・台にひとりでも、ほかに人がいれば架からない）、天門の灯と
 * 封印・ギルドの鍵・天門（鍵は応えず、場面の終わりで開く）・NULLの声、先駆けの風・横風・白い空、敵（天翼兵の急降下と対の契り・
 * 雲鯨の霧吹きと母の呼び声・風切りの残響のつむじと巣へ逃げる追跡・白の伝令の白の告知と言葉）、ボス（対の契り・蘇り・2体とも墜ちる・
 * 比翼の守り・挟撃・入れ替わり）、物語と素材。12月6日：16階の装備のあとのアクセサリーと祈願（風見の鈴杖・比翼の指輪・綿雲のお守り）。
 *
 * <p>自動テストの人（FakePlayer）は、サーバーの人の一覧にも世界の人の一覧にもいないので、橋・風・白い空は
 * {@link SkyService#testTickBridge} などに、人を渡して呼ぶ。双翼には {@link HeavenWing#testTargets} で、戦っている人を渡す。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SkyGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    /** 天門の灯をともす4つの灯の橋（階の定義の並び）。 */
    private static final List<String> LAMP_BRIDGES = List.of("west", "east", "rift_n", "gale");

    private SkyGameTests() {
    }

    /**
     * 16階の定義：第4章・6つの光の橋（灯の橋は4つ。灯の橋には天門の枠の灯）・風の流れ（先駆けの風・上昇気流・横風）・白い空・天門
     * （扉・鍵穴・ノアの所・ギルドの鍵）・封印は灯の橋と名のある魔物・ボスの部屋（天門の双翼）・名のある魔物3体・道中のできごと・
     * NULLの起動記録。
     */
    @GameTest(template = EMPTY, batch = "sky_layout")
    public static void floor16Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(16);
        check(helper, def != null && def.chapter() == 4 && "天空の回廊".equals(def.name()), "16階の定義がないか、第4章の天空の回廊ではありません");
        for (int n = 1; n <= 15; n++) {
            FloorDef other = FloorDefs.byNumber(n);
            check(helper, other != null && !def.contains(other.originVec()) && !other.contains(def.originVec()), n + "階と16階が重なっています");
        }
        FloorFeatures fx = def.features();
        check(helper, fx.requires(FloorFeatures.SEAL_BRIDGES) && fx.requires(FloorFeatures.SEAL_GUARDIANS),
                "16階の封印の条件が、灯の橋と名のある魔物ではありません");
        FloorFeatures.Sky sky = fx.sky();
        check(helper, sky != null && sky.bridges().size() == 6, "光の橋が6つありません");
        List<String> required = sky.required().stream().map(FloorFeatures.LightBridge::id).toList();
        check(helper, required.equals(LAMP_BRIDGES), "灯の橋が4つ（風の谷・浅瀬・大裂け目の架け橋・風切り）ではありません：" + required);
        for (FloorFeatures.LightBridge bridge : sky.bridges()) {
            check(helper, !bridge.name().isEmpty() && !bridge.where().isEmpty() && !bridge.deck().isEmpty() && !bridge.a().equals(bridge.b()),
                    "光の橋「" + bridge.id() + "」の名前・場所・床・両はしの台がそろっていません");
            check(helper, bridge.required() == (bridge.lamp() != null), "光の橋「" + bridge.id() + "」：灯の橋なのに天門の灯がないか、その逆です");
            check(helper, ModBlocks.LIGHT_BRIDGE.getId().equals(bridge.deck().get(0).block()), "光の橋「" + bridge.id() + "」の床が、光の橋のブロックではありません");
        }
        long scouts = sky.winds().stream().filter(w -> FloorFeatures.Wind.SCOUT.equals(w.kind())).count();
        long lifts = sky.winds().stream().filter(w -> FloorFeatures.Wind.UPDRAFT.equals(w.kind())).count();
        long gusts = sky.winds().stream().filter(w -> FloorFeatures.Wind.GUST.equals(w.kind())).count();
        check(helper, scouts >= 6 && lifts >= 2 && gusts == 3, "風の流れ（先駆けの風・上昇気流・横風）の数がおかしい：" + scouts + "/" + lifts + "/" + gusts);
        for (FloorFeatures.Wind wind : sky.winds()) {
            check(helper, wind.box().getSize() > 1.0 && wind.push().lengthSqr() > 0.0, "風「" + wind.id() + "」の範囲か向きがありません");
        }
        check(helper, sky.whiteSkies().size() == 1 && sky.whiteSeconds() > 0, "白い空が1つないか、薄れの秒がありません");
        check(helper, sky.standRadius() >= 1.0 && sky.fadeSeconds() > 0 && sky.soloHoldSeconds() > 0 && sky.soloSeconds() > sky.soloHoldSeconds(),
                "台の広さ・薄れる秒・ひとりの橋の秒の数値がおかしい");
        FloorFeatures.HeavenGate gate = sky.gate();
        check(helper, gate != null && gate.noah() != null && AmemaruMod.id("guild_key").equals(gate.key())
                && ModBlocks.HEAVEN_GATE_PANEL.getId().equals(gate.door().block()), "天門（扉・鍵穴・ノアの所・ギルドの鍵）がそろっていません");
        check(helper, def.bossRoom() != null && AmemaruMod.id("heaven_wing").equals(def.bossRoom().boss()), "16階のボスが、天門の双翼ではありません");
        check(helper, TowerService.namedGuardians(def).size() == 3, "16階の名のある魔物が3体（双翼の天翼長2体・雲鯨の母）ではありません");
        check(helper, fx.route().tablets().size() >= 8 && fx.route().chases().size() == 1 && fx.route().defenses().size() == 1
                        && fx.route().restSpots().size() == 4 && fx.route().scatter() != null,
                "16階の石板・追跡・防衛・休み処4つ・群れが散るがそろっていません");
        check(helper, fx.waypoints().size() == 3, "16階の中継の灯が3つではありません");
        FloorFeatures.Relic boot = fx.relic("null_boot");
        check(helper, boot != null && AmemaruMod.id("f16_null_boot").equals(boot.record()) && AmemaruMod.id("floor16/null_boot").toString().equals(boot.event()),
                "古代記録「NULLの起動記録」の端末がありません");
        for (String zone : List.of("landing", "corridor", "hub", "valley", "archive", "shallows", "lair", "rift", "camp", "white", "lookout",
                "gale", "plaza", "hidden", "arena")) {
            check(helper, fx.storyZones().stream().anyMatch(z -> z.id().equals(zone)), "物語の場所 " + zone + " がありません");
        }
        helper.succeed();
    }

    /**
     * 光の橋：両はしの台にひとりずつ立つと架かり（その日の印がつく。灯の橋なら天門の灯がひとつ）、床が台のほうから伸びる。どちらかの
     * 台に人が残れば消えない。だれもいなくなると、薄れる秒のあとで消える。ひとりのときは、台に立ち続けると、ひとりの橋が架かり、
     * 時間で消える。ほかに人がいるのに、台にひとりで立っても架からない。
     */
    @GameTest(template = EMPTY, batch = "sky_bridges")
    public static void lightBridges(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(16);
        check(helper, def != null && def.features().sky() != null && FloorDefs.towerLevel(server) != null, "16階の定義か、塔のディメンションがありません");
        FloorFeatures.Sky sky = def.features().sky();
        FakePlayer a = fake(helper, "bridge_a");
        FakePlayer b = fake(helper, "bridge_b");
        SkyService.onDayChanged(server);
        try {
            FloorFeatures.LightBridge west = sky.bridge("west");
            long now = FloorDefs.towerLevel(server).getGameTime() + 1;
            // 台にひとり：ほかに人がいれば架からない
            standOn(a, def, west.a());
            b.setPos(def.originVec().add(5.0, 60.0, 5.0));
            for (int i = 0; i < sky.soloHoldSeconds() * 10 + 4; i++) {
                SkyService.testTickBridge(server, def, "west", List.of(a, b), now + i * 2L);
            }
            check(helper, !SkyService.isRaised(def, "west"), "ほかに人がいるのに、台にひとり立っただけで橋が架かりました");
            // ふたりで両はしに立つ：架かる
            standOn(b, def, west.b());
            now += 100;
            check(helper, SkyService.occupied(def, sky, west.a(), List.of(a, b)) && SkyService.occupied(def, sky, west.b(), List.of(a, b)),
                    "台の上に立っているのに、台に人がいないことになっています");
            SkyService.testTickBridge(server, def, "west", List.of(a, b), now);
            check(helper, SkyService.isRaised(def, "west") && SkyService.litCount(server, def) == 1 && SkyService.litBits(server, def) == 1,
                    "両はしの台にふたりで立っても、橋が架からないか、天門の灯がともりません：" + SkyService.litCount(server, def));
            for (int i = 1; i <= 40; i++) {
                SkyService.testTickBridge(server, def, "west", List.of(a, b), now + i * 2L);
            }
            check(helper, SkyService.testPlaced(def, "west") > 0, "橋が架かったのに、床が伸びません");
            // ひとりが台を降りても、もうひとりが残れば消えない
            b.setPos(def.originVec().add(5.0, 60.0, 5.0));
            now += 100;
            for (int i = 0; i < sky.fadeSeconds() * 10 + 10; i++) {
                SkyService.testTickBridge(server, def, "west", List.of(a, b), now + i * 2L);
            }
            check(helper, SkyService.isRaised(def, "west"), "台にひとり残っているのに、橋が消えました");
            // だれもいない：薄れて消える
            a.setPos(def.originVec().add(6.0, 60.0, 6.0));
            now += 400;
            SkyService.testTickBridge(server, def, "west", List.of(a, b), now);
            check(helper, SkyService.isRaised(def, "west"), "台からだれもいなくなった瞬間に、橋が消えました（薄れる秒がありません）");
            SkyService.testTickBridge(server, def, "west", List.of(a, b), now + sky.fadeSeconds() * 20L);
            check(helper, !SkyService.isRaised(def, "west") && SkyService.litCount(server, def) == 1,
                    "薄れる秒のあとで橋が消えないか、天門の灯まで消えました");
            // ひとりの橋：台に立ち続けると架かり、時間で消える
            FloorFeatures.LightBridge east = sky.bridge("east");
            standOn(a, def, east.a());
            now += 400;
            int calls = 0;
            while (!SkyService.isRaised(def, "east") && calls < sky.soloHoldSeconds() * 10 + 4) {
                SkyService.testTickBridge(server, def, "east", List.of(a), now + calls * 2L);
                calls++;
            }
            check(helper, SkyService.isRaised(def, "east") && calls >= sky.soloHoldSeconds() * 10 - 1,
                    "ひとりで台に立ち続けても、ひとりの橋が架からないか、早すぎます（" + calls * 2 + " tick）");
            CompoundTag state = SkyService.state(server, def);
            check(helper, state.getList("bridges", 10).getCompound(2).getLong("until") > 0L, "ひとりの橋に、消える時がありません");
            long until = state.getList("bridges", 10).getCompound(2).getLong("until");
            SkyService.testTickBridge(server, def, "east", List.of(a), until + 1);
            check(helper, !SkyService.isRaised(def, "east") && SkyService.litCount(server, def) == 2,
                    "ひとりの橋が、台に立っていても時間で消えないか、灯が消えました");
            check(helper, !SkyService.allLit(server, def), "灯の橋を2つ架けただけで、天門の灯がそろいました");
            // 日が変わると、灯は消える
            SkyService.onDayChanged(server);
            check(helper, SkyService.litCount(server, def) == 0, "日が変わっても、天門の灯が消えません");
        } finally {
            SkyService.onDayChanged(server);
            SkyService.clearLive(server);
        }
        helper.succeed();
    }

    /**
     * 天門の灯と封印・天門：灯の橋をすべて架けると、天門の灯がそろい、封印の条件（灯の橋）がそろう。鍵穴は、灯がそろうまでは冷たく、
     * 鍵がないと何も起きない。ギルドの鍵を持って触れると、天門の場面が始まる（鍵は応えず、ノアが触れると開く）。場面の終わりで、
     * サーバーの物語フラグ heaven_gate が立ち、NULLの声（場面と、7つの言葉）が流れる。
     */
    @GameTest(template = EMPTY, batch = "sky_gate", timeoutTicks = 100)
    public static void lampsKeyAndGate(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(16);
        check(helper, def != null && def.features().sky() != null, "16階の定義がありません");
        FloorFeatures.Sky sky = def.features().sky();
        StoryState story = StoryState.get(server);
        FakePlayer player = fake(helper, "gate_key");
        SkyService.onDayChanged(server);
        SkyService.setGate(server, false);
        try {
            BlockPos keyhole = def.world(sky.gate().keyhole());
            player.setPos(keyhole.getX() + 0.5, keyhole.getY(), keyhole.getZ() + 1.5);
            check(helper, def.contains(player.position()), "鍵穴のそばが、16階の中ではありません");
            // 灯がそろっていない：何も起きない
            player.getInventory().add(new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("guild_key"))));
            SkyService.useKeyhole(player, keyhole);
            check(helper, !StoryEventManager.isPlaying(player) && !story.has(SkyService.HEAVEN_GATE), "天門の灯がそろっていないのに、天門の場面が始まりました");
            // 灯をそろえる（灯の橋をすべて架けたことにする）
            SkyService.solve(server, def);
            check(helper, SkyService.allLit(server, def) && SkyService.litCount(server, def) == LAMP_BRIDGES.size() && SkyService.litBits(server, def) == 0b1111,
                    "灯の橋をすべて架けても、天門の灯がそろいません");
            // 鍵がない：何も起きない
            player.getInventory().clearContent();
            check(helper, !SkyService.hasKey(player, sky.gate().key()), "鍵を持っていないのに、持っていることになっています");
            SkyService.useKeyhole(player, keyhole);
            check(helper, !StoryEventManager.isPlaying(player), "ギルドの鍵がないのに、天門の場面が始まりました");
            // 鍵を持って触れる：天門の場面
            player.getInventory().add(new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("guild_key"))));
            check(helper, SkyService.hasKey(player, sky.gate().key()), "ギルドの鍵を持っているのに、持っていないことになっています");
            SkyService.useKeyhole(player, keyhole);
            check(helper, StoryEventManager.isPlaying(player) && SkyService.GATE_EVENT.equals(StoryEventManager.eventOf(player)),
                    "灯がそろい、鍵を持って鍵穴に触れても、天門の場面が始まりません");
            check(helper, !story.has(SkyService.HEAVEN_GATE), "場面を見終える前に、天門が開きました");
            // 場面を見終える：天門が開き、NULLの声が流れる
            StoryEventManager.onSceneDone(player, StoryEventManager.sceneOf(player));
            check(helper, story.has(SkyService.HEAVEN_GATE) && story.has(SkyService.NULL_VOICE), "天門の場面を見終えても、天門が開かないか、NULLの声の印が立ちません");
            check(helper, SkyService.pendingVoice() == SkyService.VOICE_LINES + 1, "NULLの声（場面と7つの言葉）が、流れる順番に入っていません：" + SkyService.pendingVoice());
            check(helper, SkyService.state(server, def).getBoolean("gate"), "天門が開いたのに、階のようすに写りません");
            SkyService.useKeyhole(player, keyhole);
            check(helper, SkyService.pendingVoice() == SkyService.VOICE_LINES + 1, "開いた天門の鍵穴に触れると、NULLの声がもう一度入りました");
            // 封印：灯の橋と名のある魔物
            PlayerData data = setup(player);
            check(helper, !TowerService.pillarsComplete(player, 16), "名のある魔物を倒していないのに、封印の条件がそろいました");
            for (FloorDef.Guardian guardian : TowerService.namedGuardians(def)) {
                data.getStory().add(TowerService.guardianFlag(16, guardian.id()));
            }
            check(helper, TowerService.pillarsComplete(player, 16), "灯がそろい、名のある魔物を倒しても、封印の条件がそろいません");
            SkyService.onDayChanged(server);
            check(helper, !TowerService.pillarsComplete(player, 16), "日が変わっても、灯の橋の封印の条件がそろったままです");
            for (FloorDef.Guardian guardian : TowerService.namedGuardians(def)) {
                data.getStory().remove(TowerService.guardianFlag(16, guardian.id()));
            }
        } finally {
            player.getInventory().clearContent();
            SkyService.setGate(server, false);
            SkyService.onDayChanged(server);
            SkyService.clearLive(server);
        }
        check(helper, SkyService.pendingVoice() == 0 && !story.has(SkyService.HEAVEN_GATE) && !story.has(SkyService.NULL_VOICE),
                "天門を閉じても、NULLの声か天門の印が残っています");
        helper.succeed();
    }

    /**
     * 先駆けの風（ひとりを運んでから、決まった秒だけ凪ぐ）・横風（周期の中の決まった間だけ吹く）・上昇気流に乗った人は落ちた高さを
     * 数えない・白い空の中に決まった秒いると、ロスト状態「薄れ」。
     */
    @GameTest(template = EMPTY, batch = "sky_winds")
    public static void windsAndWhiteSky(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(16);
        check(helper, def != null && def.features().sky() != null, "16階の定義がありません");
        FloorFeatures.Sky sky = def.features().sky();
        FakePlayer player = fake(helper, "sky_wind");
        SkyService.clearLive(server);
        try {
            // 先駆けの風
            FloorFeatures.Wind scout = sky.wind("first_wind");
            check(helper, scout != null && FloorFeatures.Wind.SCOUT.equals(scout.kind()) && scout.calm() > 0 && scout.carry() > 0,
                    "始まりの回廊の先駆けの風がありません");
            long now = 1000L;
            check(helper, SkyService.blowing(scout, now, 0L, 0L), "だれも乗っていない先駆けの風が、吹いていません");
            Vec3 in = def.originVec().add(scout.box().getCenter());
            player.setPos(in.x, in.y, in.z);
            check(helper, SkyService.testTickScouts(def, List.of(player), now), "先駆けの風に入っても、運びはじめません");
            long[] s = SkyService.scoutState(def, scout.id());
            check(helper, s[0] == now + scout.carry() * 20L && s[1] == s[0] + scout.calm() * 20L, "先駆けの風の、運ぶ秒と凪ぐ秒がおかしい");
            check(helper, SkyService.blowing(scout, now + 10, s[0], s[1]) && !SkyService.blowing(scout, s[0] + 1, s[0], s[1])
                    && SkyService.blowing(scout, s[1], s[0], s[1]), "先駆けの風が、運んだあとに凪いでから、また吹くようになっていません");
            check(helper, !SkyService.testTickScouts(def, List.of(player), s[0] + 5), "凪いでいる先駆けの風に、もう一度乗れました");
            // 横風：周期の中の決まった間だけ吹く
            FloorFeatures.Wind gust = sky.winds().stream().filter(w -> FloorFeatures.Wind.GUST.equals(w.kind())).findFirst().orElse(null);
            check(helper, gust != null && gust.crouch() < 1.0, "横風がないか、しゃがんでも押されかたが変わりません");
            int blowing = 0;
            int period = gust.period() * 20;
            for (int t = 0; t < period; t++) {
                if (SkyService.blowing(gust, t, 0L, 0L)) {
                    blowing++;
                }
            }
            check(helper, blowing == gust.duration() * 20, "横風の吹く間の長さがおかしい：" + blowing + " tick");
            // 上昇気流：落ちた高さを数えない
            FloorFeatures.Wind lift = sky.winds().stream().filter(w -> FloorFeatures.Wind.UPDRAFT.equals(w.kind())).findFirst().orElse(null);
            check(helper, lift != null && lift.push().y > 0.0, "上昇気流がないか、上へ吹いていません");
            Vec3 up = def.originVec().add(lift.box().getCenter());
            player.setPos(up.x, up.y, up.z);
            player.fallDistance = 12.0F;
            SkyService.testCalmFalls(def, List.of(player));
            check(helper, player.fallDistance == 0.0F, "上昇気流に乗っているのに、落ちた高さが数えられます");
            // 白い空：中にいると「薄れ」
            AABB white = sky.whiteSkies().get(0);
            Vec3 w = def.originVec().add(white.getCenter());
            check(helper, SkyService.inWhite(def, sky, w) && !SkyService.inWhite(def, sky, def.originVec().add(scout.box().getCenter())),
                    "白い空の中と外の見分けがおかしい");
            player.setPos(w.x, w.y, w.z);
            player.removeEffect(ModEffects.LOST_FADE.get());
            for (int i = 0; i < sky.whiteSeconds() - 1; i++) {
                SkyService.testTickWhite(def, List.of(player));
            }
            check(helper, !player.hasEffect(ModEffects.LOST_FADE.get()), "白い空に入ってすぐに、「薄れ」になりました");
            SkyService.testTickWhite(def, List.of(player));
            check(helper, player.hasEffect(ModEffects.LOST_FADE.get()), "白い空に " + sky.whiteSeconds() + " 秒いても、「薄れ」になりません");
            player.removeEffect(ModEffects.LOST_FADE.get());
        } finally {
            SkyService.clearLive(server);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 敵

    /** 天翼兵：急降下は、足もとの円の印の人を打つ。円の外の人は打たない。 */
    @GameTest(template = EMPTY, batch = "sky_enemies")
    public static void wingSoldierDive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WingSoldier soldier = spawn(helper, ModEntities.WING_SOLDIER.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer near = fake(helper, "dive_near");
        FakePlayer far = fake(helper, "dive_far");
        setup(near);
        setup(far);
        Vec3 at = soldier.position().add(4.0, 0.0, 0.0);
        near.setPos(at.x, at.y, at.z);
        far.setPos(at.x + 10.0, at.y, at.z);
        check(helper, !soldier.paired(), "ふつうの天翼兵に、対の契りがあります");
        check(helper, soldier.startDive(at), "天翼兵が急降下を始めません");
        check(helper, soldier.landDive(List.of(near, far)) == 1, "急降下が、印の中の人だけを打ちません");
        soldier.discard();
        helper.succeed();
    }

    /** 双翼の天翼長（2体1組）：片方が倒れても膝をつくだけ（打たれない）。膝をついている間に、もう片方も倒すと、2体とも消える。 */
    @GameTest(template = EMPTY, batch = "sky_pair", timeoutTicks = 60)
    public static void wingCaptainsPairRevive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WingSoldier first = ModEntities.WING_SOLDIER.get().create(level);
        WingSoldier second = ModEntities.WING_SOLDIER.get().create(level);
        check(helper, first != null && second != null, "天翼兵を作れません");
        first.setVariant(AmemaruMod.id("wing_captain"));
        second.setVariant(AmemaruMod.id("wing_captain"));
        spawn(helper, first, new Vec3(0.5, 1.0, 0.5));
        spawn(helper, second, new Vec3(2.5, 1.0, 2.5));
        helper.runAfterDelay(2, () -> {
            check(helper, first.paired() && second.paired() && first.partner() == second, "双翼の天翼長に、対の契りがないか、相方が見つかりません");
            first.setHealth(0.0F);
            first.die(level.damageSources().generic());
            check(helper, first.isAlive() && first.isFallen() && first.damageTakenMultiplier(null) == 0.0,
                    "片方の天翼長が倒れても、膝をつかないか、打たれます");
            check(helper, !first.hurt(level.damageSources().generic(), 5.0F), "膝をついた天翼長が、打たれました");
            second.setHealth(0.0F);
            second.die(level.damageSources().generic());
        });
        helper.runAfterDelay(6, () -> {
            check(helper, !first.isAlive() && !second.isAlive(), "膝をついている間にもう片方を倒しても、2体とも消えません");
            helper.succeed();
        });
    }

    /** 雲鯨の幼体：霧吹きは、前の扇の人を打って、攻撃が外れやすくする（目くらまし）。雲鯨の母は、幼体を呼ぶ。 */
    @GameTest(template = EMPTY, batch = "sky_enemies")
    public static void cloudWhaleMistAndMother(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CloudWhale whale = spawn(helper, ModEntities.CLOUD_WHALE.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer front = fake(helper, "mist_front");
        FakePlayer back = fake(helper, "mist_back");
        setup(front);
        setup(back);
        whale.setYRot(0.0F);
        front.setPos(whale.getX(), whale.getY(), whale.getZ() + 3.0);
        back.setPos(whale.getX(), whale.getY(), whale.getZ() - 4.0);
        front.removeEffect(ModEffects.BLINDED.get());
        back.removeEffect(ModEffects.BLINDED.get());
        check(helper, whale.startMist(), "雲鯨が霧吹きを始めません");
        check(helper, whale.landMist(List.of(front, back)) == 1 && front.hasEffect(ModEffects.BLINDED.get()) && !back.hasEffect(ModEffects.BLINDED.get()),
                "霧吹きが、前の人だけを打って目くらましにしません");
        front.removeEffect(ModEffects.BLINDED.get());
        CloudWhale mother = ModEntities.CLOUD_WHALE.get().create(level);
        check(helper, mother != null, "雲鯨を作れません");
        mother.setVariant(AmemaruMod.id("cloud_whale_mother"));
        spawn(helper, mother, new Vec3(1.5, 1.0, 1.5));
        check(helper, mother.mother() && !whale.mother(), "雲鯨の母と幼体の見分けがつきません");
        int before = level.getEntitiesOfClass(CloudWhale.class, mother.getBoundingBox().inflate(8.0)).size();
        check(helper, mother.callCalves(level) == 2, "雲鯨の母が、幼体を2体呼びません");
        List<CloudWhale> all = level.getEntitiesOfClass(CloudWhale.class, mother.getBoundingBox().inflate(8.0));
        check(helper, all.size() == before + 2, "呼ばれた幼体が、世界に出ていません");
        for (CloudWhale w : all) {
            w.discard();
        }
        helper.succeed();
    }

    /** 風切りの残響：つむじは、まわりの人を打って外へ押す（しゃがむと押されにくい）。 */
    @GameTest(template = EMPTY, batch = "sky_enemies")
    public static void galeEchoWhirl(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GaleEcho echo = spawn(helper, ModEntities.GALE_ECHO.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer stand = fake(helper, "whirl_stand");
        FakePlayer crouch = fake(helper, "whirl_crouch");
        setup(stand);
        setup(crouch);
        stand.setPos(echo.getX() + 2.0, echo.getY(), echo.getZ());
        crouch.setPos(echo.getX() - 2.0, echo.getY(), echo.getZ());
        crouch.setShiftKeyDown(true);
        stand.setDeltaMovement(Vec3.ZERO);
        crouch.setDeltaMovement(Vec3.ZERO);
        check(helper, echo.startWhirl(), "風切りの残響がつむじを始めません");
        check(helper, echo.landWhirl(List.of(stand, crouch)) == 2, "つむじが、まわりの人を打ちません");
        check(helper, stand.getDeltaMovement().x > 0.2 && Math.abs(crouch.getDeltaMovement().x) < stand.getDeltaMovement().x,
                "つむじが外へ押さないか、しゃがんだ人も同じだけ押されます");
        crouch.setShiftKeyDown(false);
        echo.discard();
        helper.succeed();
    }

    /** 白銀羽を運ぶ風切りの残響（追跡のできごと）：人を狙わない。傷つくと、巣へ逃げる。 */
    @GameTest(template = EMPTY, batch = "sky_enemies", timeoutTicks = 120)
    public static void featherBearerFleesToDen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(16);
        check(helper, def != null, "16階の定義がありません");
        jp.amemaru.lostconnection.tower.FloorRoute.Chase chase = def.features().route().chases().stream()
                .filter(c -> c.id().equals("feather_bearer")).findFirst().orElse(null);
        check(helper, chase != null && AmemaruMod.id("gale_echo").equals(chase.enemy()), "追跡のできごと「白銀羽を運ぶ風切りの残響」がありません");
        FakePlayer player = fake(helper, "bearer");
        GaleEcho bearer = ModEntities.GALE_ECHO.get().create(level);
        check(helper, bearer != null, "風切りの残響を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        bearer.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        bearer.setVariant(chase.variant());
        BlockPos den = BlockPos.containing(at.add(16.0, 0.0, 0.0));
        List<net.minecraft.world.level.ChunkPos> held = ChunkHold.hold(level, at, Vec3.atCenterOf(den));
        bearer.setDen(den, chase.notice());
        level.addFreshEntity(bearer);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            bearer.setTarget(player);
            check(helper, bearer.getTarget() == null, "白銀羽を運ぶ風切りの残響が、人を狙いました");
            check(helper, !bearer.running(), "だれもいないのに、風切りの残響が逃げだしました");
            start[0] = bearer.position().distanceTo(Vec3.atCenterOf(den));
            bearer.setEnemyHp(bearer.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(40, () -> {
            ChunkHold.release(level, held);
            double now = bearer.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, bearer.isAlive() && now < start[0] - 1.5, "傷ついても、風切りの残響が巣へ逃げません：" + start[0] + " → " + now);
            bearer.discard();
            helper.succeed();
        });
    }

    /** 白の伝令：白の告知は、まわりの人を打って、ロスト状態「静寂」にする。倒れたときの言葉は、天門の前と後で変わる（4つずつ）。 */
    @GameTest(template = EMPTY, batch = "sky_enemies")
    public static void whiteHeraldAnnounce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WhiteHerald herald = spawn(helper, ModEntities.WHITE_HERALD.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer near = fake(helper, "herald_near");
        FakePlayer far = fake(helper, "herald_far");
        setup(near);
        setup(far);
        near.setPos(herald.getX() + 2.0, herald.getY(), herald.getZ());
        far.setPos(herald.getX() + 20.0, herald.getY(), herald.getZ());
        near.removeEffect(ModEffects.LOST_SILENCE.get());
        far.removeEffect(ModEffects.LOST_SILENCE.get());
        check(helper, herald.startAnnounce(), "白の伝令が白の告知を始めません");
        check(helper, herald.landAnnounce(List.of(near, far)) == 1 && near.hasEffect(ModEffects.LOST_SILENCE.get())
                && !far.hasEffect(ModEffects.LOST_SILENCE.get()), "白の告知が、まわりの人だけを「静寂」にしません");
        near.removeEffect(ModEffects.LOST_SILENCE.get());
        check(helper, WhiteHerald.LINES == 4 && WhiteHerald.voiceKey(false, 0).endsWith("before.1") && WhiteHerald.voiceKey(true, 5).endsWith("after.2"),
                "白の伝令の言葉の言語キーがおかしい");
        EnemyDef def = EnemyDefs.forType(ModEntities.WHITE_HERALD.get());
        check(helper, def != null && def.lost() && def.floor() == 16, "白の伝令が、16階のロストの敵になっていません");
        herald.discard();
        helper.succeed();
    }

    // ---------------------------------------------------------------- ボス

    /**
     * 天門の双翼（対の契り）：戦いが始まるとルエ（灰の翼。弓）が来る。片方が墜ちると打たれず、もう片方が呼び戻しの歌を歌う。間に合わない
     * と蘇る（ひとりのときは少ないHPで）。墜ちている間にもう片方も倒すと、2体とも倒れる。蘇りの光輪は大技より強い。
     */
    @GameTest(template = EMPTY, batch = "sky_boss", timeoutTicks = 200)
    public static void heavenWingPact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.HEAVEN_WING.get());
        check(helper, def != null && def.floor() == 16 && def.pity(), "天門の双翼の定義がないか、16階のボスになっていません");
        for (String name : HeavenWing.SKILLS) {
            check(helper, def.skills().containsKey(name), "天門の双翼の技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("pact") && def.skills().containsKey("volley") && def.skills().containsKey("nova"),
                "対の契りか、全員を狙う技の定義がありません");
        check(helper, def.skill("nova", 0, 0, 0, 0).power() < def.skill("pact", 0, 0, 0, 0).power(), "蘇りの光輪が、大技より強くなっていません");
        EnemyDef rueDef = EnemyDefs.get(HeavenWing.RUE);
        check(helper, rueDef != null && !rueDef.bestiary(), "ルエ（灰の翼）の定義がないか、図鑑に出ます");
        HeavenWing arue = spawn(helper, ModEntities.HEAVEN_WING.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer player = fake(helper, "wing_pact");
        setup(player);
        // ルエはアルエの向かい（12マス東）に来る。蘇りの光輪や技が、戦っている人に当たらない遠くに立つ
        player.setPos(arue.getX() - 40.0, arue.getY(), arue.getZ() + 40.0);
        HeavenWing[] rue = new HeavenWing[1];
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            arue.testTargets(List.of(player));
            rue[0] = arue.summonPartner(level);
            check(helper, rue[0] != null, "ルエが来ません");
            // 自動テストの場（3×3×3）の外は、地面や壁のこともある。ルエを、アルエと同じ所へ寄せる（壁にうまって傷つかないように）。
            // 12マス東は隣のチャンクのこともあり、遅いマシンではまだ読み込まれず、ルエが見つからない（相方を確かめるのは、寄せてから）
            rue[0].moveTo(arue.getX(), arue.getY(), arue.getZ(), 180.0F, 0.0F);
            check(helper, rue[0].partner() == arue && arue.partner() == rue[0], "2体が相方になっていません");
            check(helper, arue.leader() && !rue[0].leader() && rue[0].bow() && !arue.bow(), "アルエが槍、ルエが弓になっていません");
            check(helper, arue.boneToggles().get("arue") && !arue.boneToggles().get("rue") && rue[0].boneToggles().get("rue")
                    && !rue[0].boneToggles().get("arue"), "2体の鎧の組が、アルエとルエで分かれていません");
            // ルエが墜ちる：打たれない。アルエが歌う
            rue[0].setHealth(0.0F);
            rue[0].die(level.damageSources().generic());
            check(helper, rue[0].isAlive() && rue[0].fallen() && arue.singing() && rue[0].damageTakenMultiplier(null) == 0.0
                    && !rue[0].boneToggles().get("halo"), "ルエが倒れても、墜ちない・打たれる・アルエが歌わない・光輪が消えない");
            check(helper, !rue[0].hurt(level.damageSources().generic(), 10.0F), "墜ちたルエが、打たれました");
            rue[0].testFallenTicks(3);
        }).thenIdle(6).thenExecute(() -> {
            // 間に合わなかった：蘇る（ひとりなので、少ないHP）
            check(helper, rue[0].isAlive() && !rue[0].fallen() && rue[0].revives() == 1 && !arue.singing(), "墜ちたルエが、時間が来ても蘇りません");
            EnemyDef.Skill pact = def.skill("pact", 0, 0, 0, 0);
            double want = pact.param("revive_hp", 0.4) * pact.param("solo_hp", 0.6);
            double ratio = rue[0].getEnemyHp() / rue[0].getEnemyMaxHp();
            // ひとりのときは少ないHPで蘇る（蘇ったあとの数 tick の動きで、少しは変わる）
            check(helper, ratio > 0.0 && ratio <= want + 0.01 && ratio < pact.param("revive_hp", 0.4),
                    "蘇ったルエのHPがおかしい：" + ratio + "（" + want + " ほどのはず）");
            // 墜ちている間に、もう片方も倒す：2体とも倒れる
            arue.setHealth(0.0F);
            arue.die(level.damageSources().generic());
            check(helper, arue.isAlive() && arue.fallen() && rue[0].singing(), "アルエが倒れても、墜ちないか、ルエが歌いません");
            rue[0].setHealth(0.0F);
            rue[0].die(level.damageSources().generic());
        }).thenIdle(3).thenExecute(() -> {
            check(helper, !arue.isAlive() && !rue[0].isAlive(), "墜ちている間にもう片方を倒しても、2体とも倒れません");
            arue.testTargets(null);
        }).thenSucceed();
    }

    /**
     * 比翼の守り（片方ばかり削ると、弱った方がかばわれて、受けるダメージが減る）・双翼の挟撃（まん中の金の円で受け止めると、2体が
     * ぶつかって止まり、多く受ける）・入れ替わり（槍と弓を取りかえる）。
     */
    @GameTest(template = EMPTY, batch = "sky_boss2", timeoutTicks = 200)
    public static void heavenWingGuardPincerSwap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.HEAVEN_WING.get());
        check(helper, def != null, "天門の双翼の定義がありません");
        HeavenWing arue = spawn(helper, ModEntities.HEAVEN_WING.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer player = fake(helper, "wing_pincer");
        setup(player);
        player.setPos(arue.getX() + 14.0, arue.getY(), arue.getZ());
        HeavenWing[] rue = new HeavenWing[1];
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            arue.testTargets(List.of(player));
            rue[0] = arue.summonPartner(level);
            check(helper, rue[0] != null, "ルエが来ません");
            rue[0].moveTo(arue.getX(), arue.getY(), arue.getZ(), 180.0F, 0.0F);
            arue.setEnemyHp(arue.getEnemyMaxHp() * 0.95);
            rue[0].setEnemyHp(rue[0].getEnemyMaxHp() * 0.62);
        }).thenIdle(42).thenExecute(() -> {
            check(helper, rue[0].guarded() && !arue.guarded(), "ルエばかり削っても、アルエがかばいません");
            double taken = def.skill("guard", 0, 0, 0, 0).param("taken", 0.5);
            check(helper, Math.abs(rue[0].damageTakenMultiplier(null) - taken) < EPSILON, "かばわれているルエの受けるダメージが減りません");
            // 挟撃：まん中の金の円に人が立って受け止める
            check(helper, arue.startPincer(level, rue[0]), "挟撃を始めません");
            Vec3 c = arue.position().add(rue[0].position()).scale(0.5);
            player.setPos(c.x, c.y, c.z);
            check(helper, arue.landPincer(level, List.of(player)) && arue.stunned() && rue[0].stunned() && arue.collisions() == 1,
                    "まん中で受け止めても、2体がぶつかって止まりません");
            double stunTaken = def.skill("pincer", 0, 0, 0, 0).param("taken", 1.5);
            check(helper, Math.abs(arue.damageTakenMultiplier(null) - stunTaken) < EPSILON, "ぶつかって止まったアルエが、多く受けません");
            // 入れ替わり
            arue.swap(level, rue[0]);
            check(helper, arue.bow() && !rue[0].bow() && arue.boneToggles().get("bow") && rue[0].boneToggles().get("spear"),
                    "入れ替わりで、槍と弓を取りかえません");
            // だれも受け止めない挟撃：帯の上の人を打つ（2体はぶつからない）
        }).thenIdle(2).thenExecute(() -> {
            check(helper, arue.startPincer(level, rue[0]), "二度めの挟撃を始めません");
            player.setPos(arue.getX() + 40.0, arue.getY(), arue.getZ() + 40.0);
            check(helper, !arue.landPincer(level, List.of(player)) && !arue.stunned() && arue.collisions() == 1,
                    "だれも受け止めないのに、2体がぶつかって止まりました");
            arue.testTargets(null);
            arue.discard();
        }).thenIdle(2).thenExecute(() -> check(helper, rue[0].isRemoved() || !rue[0].isAlive(), "アルエが消えても、ルエが残っています"))
                .thenSucceed();
    }

    // ---------------------------------------------------------------- 物語と品

    /** 物語・会話・クエスト・記録・素材・ブロック・曲・敵の定義。 */
    @GameTest(template = EMPTY, batch = "sky_layout")
    public static void floor16StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "landing", "corridor", "hub", "valley", "archive", "shallows", "lair", "rift", "camp", "white",
                "lookout", "gale", "plaza", "hidden", "arena", "lamps", "heaven_gate", "null_voice", "null_boot", "first_kill")) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor16/" + id)) != null, "16階のストーリーイベント「" + id + "」がありません");
        }
        for (String id : List.of("gard/heaven_key", "gard/heaven_key_again", "gard/heaven_opened", "noa/heaven", "ernesto/null_boot")) {
            check(helper, DialogueDefs.get(AmemaruMod.id(id)) != null, "16日目の会話「" + id + "」がありません");
        }
        for (String id : List.of("heaven_gate", "null_boot")) {
            check(helper, QuestDefs.get(AmemaruMod.id(id)) != null, "クエスト「" + id + "」がありません");
        }
        RecordDef record = RecordDefs.get(AmemaruMod.id("f16_null_boot"));
        check(helper, record != null && record.floor() == 16, "古代記録「f16_null_boot」がありません");
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.heaven_wing")), "天門の双翼の曲がありません");
        for (String item : List.of("silver_feather", "cloud_pearl", "gale_core", "light_thread", "skyglow_stone", "twin_wing_plume", "guild_key",
                "bridge_pedestal", "heaven_keyhole", "light_bridge", "heaven_gate_panel")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(item)), "16階の品「" + item + "」がありません");
        }
        for (String egg : List.of("wing_soldier", "cloud_whale", "gale_echo", "white_herald", "heaven_wing")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(egg + "_spawn_egg")), egg + " のスポーンエッグがありません");
        }
        for (String block : List.of("bridge_pedestal", "heaven_keyhole", "light_bridge", "heaven_gate_panel")) {
            check(helper, ForgeRegistries.BLOCKS.containsKey(AmemaruMod.id(block)), "16階のブロック「" + block + "」がありません");
        }
        for (String id : List.of("wing_soldier", "cloud_whale", "gale_echo", "white_herald", "gale_echo_bearer", "cloud_whale_mother", "wing_captain",
                "heaven_wing", "heaven_wing_rue")) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(id));
            check(helper, def != null && def.floor() == 16, "16階の敵「" + id + "」の定義がありません");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- アクセサリー（12月6日）

    /**
     * 16階のアクセサリー（12月6日）：0-A 21章の第4章の一覧（天輝の闘環／智環・白銀羽の首飾り・誓約の腕輪・光糸のお守り・天門の留め具）は、
     * 16階（第4世代）のアンコモンで、装飾工房で作れる。名のある魔物2体が、レアのお守りを5%で落とす（天翼長の誓い羽：対の契りの時間 +30%・
     * 錨鎖のかけら：ロスト耐性 +30%）。選ぶ宝箱（道具箱）と奥の宝箱に、16階のアクセサリーが入る（15階の品のままではない）。
     */
    @GameTest(template = EMPTY, batch = "sky_layout")
    public static void floor16Accessories(GameTestHelper helper) {
        int floor16 = 0;
        for (net.minecraft.world.item.Item item : ForgeRegistries.ITEMS.getValues()) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = jp.amemaru.lostconnection.accessory.AccessoryDefs.get(item);
            if (def != null && def.floor() == 16) {
                floor16++;
            }
        }
        // 12月6日：16階の祈願の★4（比翼の指輪と綿雲のお守り）の2つを足して10
        check(helper, floor16 == 10, "16階のアクセサリーが10（作る6つ・レアのお守り2つ・祈願の★4の2つ）ではありません：" + floor16);
        jp.amemaru.lostconnection.accessory.AccessoryDef vow = accessory("captain_vow_feather");
        check(helper, vow != null && vow.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && vow.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.PACT_WINDOW
                                && Math.abs(e.percent() - 30.0) < 1.0e-6),
                "天翼長の誓い羽の効き目が「対の契りの時間 +30%」ではありません");
        check(helper, vow.effects().get(0).describe().getString().contains("対の契り（墜ちた片方が蘇るまで）の時間 +30%"),
                "天翼長の誓い羽の説明文がありません：" + vow.effects().get(0).describe().getString());
        jp.amemaru.lostconnection.accessory.AccessoryDef anchor = accessory("anchor_chain_charm");
        check(helper, anchor != null && anchor.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && anchor.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LOST_RESIST
                                && Math.abs(e.percent() - 30.0) < 1.0e-6),
                "錨鎖のかけらの効き目が「ロスト耐性 +30%」ではありません");
        String[][] named = {{"wing_captain", "captain_vow_feather"}, {"cloud_whale_mother", "anchor_chain_charm"}};
        for (String[] pair : named) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(pair[0]));
            check(helper, def != null && def.rare().stream()
                            .anyMatch(r -> r.item().getPath().equals(pair[1]) && Math.abs(r.chance() - 5.0) < 1.0e-6),
                    pair[0] + "（名のある魔物）が、レアのお守り " + pair[1] + " を5%で落としません");
        }
        List<jp.amemaru.lostconnection.workshop.WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager()
                .getAllRecipesFor(jp.amemaru.lostconnection.workshop.ModRecipes.WORKSHOP_TYPE.get());
        String[] crafted = {"skyglow_battle_ring", "skyglow_wisdom_ring", "silver_feather_necklace", "pledge_bracelet", "light_thread_charm",
                "heaven_gate_clasp"};
        for (String name : crafted) {
            check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name)), name + " のレシピがありません");
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(name);
            check(helper, def != null && def.floor() == 16 && def.generation() == 4
                            && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNCOMMON,
                    name + " が、16階（第4世代）のアンコモンのアクセサリーではありません");
        }
        jp.amemaru.lostconnection.accessory.AccessoryDef clasp = accessory("heaven_gate_clasp");
        check(helper, clasp != null && clasp.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CLASP,
                "天門の留め具が、留め具の枠のアクセサリーではありません");
        for (String table : new String[]{"chests/floor16_choice_tools", "chests/floor16_deep"}) {
            String text = resourceText(helper, AmemaruMod.id("loot_tables/" + table + ".json"));
            check(helper, text.contains("amemaru:silver_feather_necklace") && text.contains("amemaru:heaven_gate_clasp")
                    && !text.contains("amemaru:prism_necklace"), table + " に16階のアクセサリーが入っていません（15階の品のまま）");
        }
        helper.succeed();
    }

    /**
     * 天翼長の誓い羽（12月6日。16階のレアのお守り）：お守りの枠に付けると、対の契り（墜ちた片方が蘇るまで）の時間が 1.3 倍になる
     * （ボスの10秒が13秒）。戦っている人のだれかが付けていれば効く。外すと、もとの長さに戻る。
     */
    @GameTest(template = EMPTY, batch = "sky_pair")
    public static void pactWindowCharm(GameTestHelper helper) {
        FakePlayer player = fake(helper, "vow_charm");
        FakePlayer other = fake(helper, "vow_other");
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charm =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charm != null, "お守りの枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef vow = accessory("captain_vow_feather");
        check(helper, vow != null, "天翼長の誓い羽の定義がありません");
        try {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.pactWindow(player) < 1.0e-6
                    && HeavenWing.pactTicks(200, List.of(player, other)) == 200, "何も付けていないのに、対の契りが長くなります");
            ItemStack stack = new ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("captain_vow_feather").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, vow, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(16L), false, null, 1);
            charm.getStacks().setStackInSlot(0, stack);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.pactWindow(player) - 30.0) < 1.0e-6,
                    "天翼長の誓い羽で、対の契りが +30% になりません：" + jp.amemaru.lostconnection.equipment.GearEffects.pactWindow(player));
            check(helper, HeavenWing.pactTicks(200, List.of(other, player)) == 260,
                    "誓い羽を付けた人が戦っているのに、対の契りが13秒になりません：" + HeavenWing.pactTicks(200, List.of(other, player)));
            check(helper, HeavenWing.pactTicks(200, List.of(other)) == 200, "誓い羽を付けた人がいないのに、対の契りが長くなります");
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            check(helper, HeavenWing.pactTicks(200, List.of(player)) == 200, "誓い羽を外しても、対の契りが長いままです");
        } finally {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 祈願（12月6日）

    /**
     * 16階の祈願（12月6日）：天空の祈願と祈願札。★5「風見の鈴杖」（Lv70・ヒーラー・いつも上限で本人専用のユニーク。GeckoLib）と、
     * 特殊効果（倒れた仲間を起こす時間 −40%・起こした仲間の HP +20%／スキルで回復した味方の足 +15%）と説明文、固有スキル
     * 「見送りの風」（まわりの仲間を癒し・身代わり・足を速く。MP46・50秒）。★4 の比翼の指輪（まわり6ブロックに味方がいるとき −5%）と
     * 綿雲のお守り（落ちたときのダメージ −50%）と説明文、白と琥珀の結晶果。★3 は16階の素材。
     */
    @GameTest(template = EMPTY, batch = "sky_layout")
    public static void floor16Wish(GameTestHelper helper) {
        jp.amemaru.lostconnection.gacha.GachaRules.Banner banner = jp.amemaru.lostconnection.gacha.GachaRules.current().bannerOfFloor(16);
        check(helper, banner != null && "sky".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_sky"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "16階の祈願（天空の祈願と祈願札）がありません");
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id("weathervane_bell")),
                "16階の祈願の★5が、風見の鈴杖ではありません");
        jp.amemaru.lostconnection.equipment.EquipmentDef weapon =
                jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("weathervane_bell"));
        check(helper, weapon != null && weapon.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNIQUE && weapon.fixed()
                        && weapon.binding() == jp.amemaru.lostconnection.equipment.EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 70 && weapon.jobs().contains(AmemaruMod.id("healer")),
                "風見の鈴杖が、Lv70・ヒーラーの、いつも上限・本人専用のユニーク武器ではありません");
        jp.amemaru.lostconnection.equipment.SpecialEffect revive = weapon.effects().stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.QUICK_REVIVE).findFirst().orElse(null);
        jp.amemaru.lostconnection.equipment.SpecialEffect haste = weapon.effects().stream()
                .filter(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.HEAL_HASTE).findFirst().orElse(null);
        check(helper, revive != null && Math.abs(revive.percent() - 40.0) < EPSILON && Math.abs(revive.threshold() - 20.0) < EPSILON
                        && haste != null && Math.abs(haste.percent() - 15.0) < EPSILON,
                "風見の鈴杖の特殊効果が、起こす時間 −40%・起こした仲間の HP +20% と、回復した味方の足 +15% ではありません");
        String reviveText = revive.describe().getString();
        String hasteText = haste.describe().getString();
        check(helper, reviveText.contains("起こすのにかかる時間 −40%") && reviveText.contains("最大HPの 20% 多く戻って"),
                "起こす時間の説明文がありません：" + reviveText);
        check(helper, hasteText.contains("その味方の移動の速さ +15%（4秒）"), "送り風の説明文がありません：" + hasteText);
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("weathervane_bell")) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                "風見の鈴杖が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        jp.amemaru.lostconnection.equipment.UniqueSkillDef skill =
                jp.amemaru.lostconnection.equipment.UniqueSkills.forItem(AmemaruMod.id("weathervane_bell"));
        check(helper, skill != null && "unique_weathervane".equals(skill.skill().fx())
                        && skill.skill().delivery().type() == jp.amemaru.lostconnection.job.def.DeliveryDef.Type.AROUND,
                "風見の鈴杖の固有スキル「見送りの風」（まわりの仲間に）がありません");
        List<jp.amemaru.lostconnection.job.def.EffectDef> effects = skill.skill().effects();
        check(helper, effects.stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.HEAL)
                        && effects.stream().anyMatch(e -> e.buff() == jp.amemaru.lostconnection.job.def.BuffKind.GUARDIAN)
                        && effects.stream().anyMatch(e -> e.buff() == jp.amemaru.lostconnection.job.def.BuffKind.HASTE),
                "見送りの風に、回復・身代わり・足の速さがありません");
        check(helper, skill.skill().cooldown(1) == 50 && skill.skill().mpCost(1) == 46, "見送りの風が、MP46・50秒ではありません");
        int accessories = 0;
        for (jp.amemaru.lostconnection.gacha.GachaRules.Entry entry : banner.pool(4)) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == 16 && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.LEGENDARY,
                        entry.item() + " が、16階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "16階の祈願の★4のアクセサリーが2つ（比翼の指輪と綿雲のお守り）ではありません：" + accessories);
        jp.amemaru.lostconnection.accessory.AccessoryDef ring = accessory("paired_wing_ring");
        check(helper, ring != null && ring.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.RING && ring.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.PAIR_GUARD
                                && Math.abs(e.percent() - 5.0) < EPSILON && Math.abs(e.threshold() - 6.0) < EPSILON),
                "比翼の指輪の効き目が「まわり6ブロックに味方がいるとき −5%」ではありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef charm = accessory("cotton_cloud_charm");
        check(helper, charm != null && charm.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM && charm.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.FALL_GUARD
                                && Math.abs(e.percent() - 50.0) < EPSILON),
                "綿雲のお守りの効き目が「落ちたときのダメージ −50%」ではありません");
        String ringText = net.minecraft.network.chat.Component.translatable("item.amemaru.paired_wing_ring.effect").getString();
        String charmText = net.minecraft.network.chat.Component.translatable("item.amemaru.cotton_cloud_charm.effect").getString();
        check(helper, ringText.contains("まわり6ブロックに味方がいるとき、受けるダメージ −5%") && ringText.contains("いちばん大きいものが効く"),
                "比翼の指輪の説明文がありません：" + ringText);
        check(helper, charmText.contains("落ちたときのダメージ −50%"), "綿雲のお守りの説明文がありません：" + charmText);
        for (String fruit : List.of("crystal_fruit_white", "crystal_fruit_amber")) {
            check(helper, banner.pool(4).stream().anyMatch(e -> e.item().equals(AmemaruMod.id(fruit))), "16階の祈願の★4に " + fruit + " がありません");
        }
        for (String material : List.of("silver_feather", "skyglow_stone")) {
            check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id(material))),
                    "16階の祈願の★3に、16階の素材（" + material + "）がありません");
        }
        helper.succeed();
    }

    /**
     * 風見の鈴杖（12月6日。16階の祈願の★5）：手に持ったヒーラーは、倒れた仲間を 40% 早く起こし（1.5秒が0.9秒）、起こした仲間は
     * 最大HPの50%で起き上がる（ふだんは30%。スキルの呼び戻しも +20%）。スキルで回復した味方の足が 4秒 +15%（もっと強い足の強化は
     * そのまま）。持ちかえると、もとに戻る。
     */
    @GameTest(template = EMPTY, batch = "sky_pair")
    public static void weathervaneBellRevive(GameTestHelper helper) {
        FakePlayer healer = fake(helper, "vane_healer");
        FakePlayer downed = fake(helper, "vane_down");
        PlayerData data = setup(healer);
        PlayerData downData = setup(downed);
        LevelService.setLevel(healer, data, 70);
        jp.amemaru.lostconnection.job.JobService.setJobForced(healer, data,
                jp.amemaru.lostconnection.job.def.SkillRegistry.get().job(AmemaruMod.id("healer")));
        LevelService.recompute(healer, data);
        jp.amemaru.lostconnection.equipment.EquipmentDef def =
                jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("weathervane_bell"));
        check(helper, def != null, "風見の鈴杖の定義がありません");
        try {
            healer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            LevelService.recompute(healer, data);
            check(helper, jp.amemaru.lostconnection.player.DownHandler.reviveTicks(healer) == 30,
                    "ヒーラーの起こす時間が1.5秒ではありません：" + jp.amemaru.lostconnection.player.DownHandler.reviveTicks(healer));
            ItemStack staff = new ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("weathervane_bell").get());
            jp.amemaru.lostconnection.equipment.GearData.roll(staff, def, jp.amemaru.lostconnection.equipment.EquipmentDefs.server().rules(),
                    net.minecraft.util.RandomSource.create(16L), null, false, null);
            healer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, staff);
            LevelService.recompute(healer, data);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.quickRevive(healer) - 40.0) < EPSILON
                            && Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.reviveBonus(healer) - 20.0) < EPSILON,
                    "風見の鈴杖で、起こす時間 −40%・HP +20% になりません：" + jp.amemaru.lostconnection.equipment.GearEffects.quickRevive(healer)
                            + "・" + jp.amemaru.lostconnection.equipment.GearEffects.reviveBonus(healer));
            check(helper, jp.amemaru.lostconnection.player.DownHandler.reviveTicks(healer) == 18,
                    "風見の鈴杖で、起こす時間が0.9秒になりません：" + jp.amemaru.lostconnection.player.DownHandler.reviveTicks(healer));
            double half = Math.floor(downData.getStats().maxHp() * 50.0 / 100.0);
            jp.amemaru.lostconnection.player.DownHandler.goDown(downed, downData);
            jp.amemaru.lostconnection.player.DownHandler.revive(downed, downData, healer);
            check(helper, !downData.down().isDown() && Math.abs(downData.getHp() - half) < EPSILON,
                    "風見の鈴杖で起こした仲間のHPが、最大の50%ではありません：" + downData.getHp() + "／" + downData.getStats().maxHp());
            jp.amemaru.lostconnection.player.DownHandler.goDown(downed, downData);
            jp.amemaru.lostconnection.job.HealService.revive(downed, 30.0, healer);
            check(helper, !downData.down().isDown() && Math.abs(downData.getHp() - half) < EPSILON,
                    "スキルの呼び戻し（30%）でも、HPが +20% になりません：" + downData.getHp());
            // 送り風：スキルで回復した味方の足が、4秒 +15%
            jp.amemaru.lostconnection.player.BuffState buffs = downData.getBuffs();
            buffs.haste = 0.0;
            buffs.hasteUntil = 0L;
            long now = downed.level().getGameTime();
            jp.amemaru.lostconnection.job.HealService.healBySkill(healer, downed, 10.0);
            check(helper, Math.abs(buffs.haste(now) - 15.0) < EPSILON && buffs.hasteUntil == now + 80,
                    "風見の鈴杖で回復した味方の足が、4秒 +15% になりません：" + buffs.haste(now) + "・" + (buffs.hasteUntil - now));
            buffs.haste = 30.0;
            buffs.hasteUntil = now + 200L;
            jp.amemaru.lostconnection.job.HealService.healBySkill(healer, downed, 10.0);
            check(helper, Math.abs(buffs.haste(now) - 30.0) < EPSILON && buffs.hasteUntil == now + 200L,
                    "もっと強い足の速さの強化が、送り風で弱くなりました：" + buffs.haste(now) + "・" + (buffs.hasteUntil - now));
            // 持ちかえると、もとに戻る
            healer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            LevelService.recompute(healer, data);
            check(helper, jp.amemaru.lostconnection.player.DownHandler.reviveTicks(healer) == 30
                            && jp.amemaru.lostconnection.equipment.GearEffects.reviveBonus(healer) < EPSILON,
                    "風見の鈴杖を持ちかえても、起こす時間か HP の上乗せが残っています");
        } finally {
            healer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (downData.down().isDown()) {
                jp.amemaru.lostconnection.player.DownHandler.revive(downed, downData, null);
            }
            downed.removeAllEffects();
        }
        helper.succeed();
    }

    /**
     * 比翼の指輪と綿雲のお守り（12月6日。16階の祈願の★4）：比翼の指輪は、まわり6ブロックに味方がいるとき −5%（遠い味方は数えない・
     * ひとりのときは効かない）。綿雲のお守りは、落ちたときのダメージ −50%。外すと効かない。
     */
    @GameTest(template = EMPTY, batch = "sky_pair")
    public static void pairedWingAndCottonCloud(GameTestHelper helper) {
        FakePlayer player = fake(helper, "pair_ring");
        FakePlayer ally = fake(helper, "pair_ring_b");
        PlayerData data = setup(player);
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler rings =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.RING.curiosId());
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charms =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, rings != null && charms != null, "指輪かお守りの枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef ringDef = accessory("paired_wing_ring");
        jp.amemaru.lostconnection.accessory.AccessoryDef charmDef = accessory("cotton_cloud_charm");
        check(helper, ringDef != null && charmDef != null, "比翼の指輪か綿雲のお守りの定義がありません");
        try {
            for (int i = 0; i < rings.getStacks().getSlots(); i++) {
                rings.getStacks().setStackInSlot(i, ItemStack.EMPTY);
            }
            for (int i = 0; i < charms.getStacks().getSlots(); i++) {
                charms.getStacks().setStackInSlot(i, ItemStack.EMPTY);
            }
            ally.setPos(player.getX() + 3.0, player.getY(), player.getZ());
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.pairGuard(player, data, List.of(player, ally)) < EPSILON
                            && jp.amemaru.lostconnection.equipment.GearEffects.fallGuard(player) < EPSILON,
                    "何も付けていないのに、比翼の守りか綿雲の守りが効いています");
            double base = jp.amemaru.lostconnection.equipment.GearEffects.incomingMultiplier(player, data);
            ItemStack ring = new ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("paired_wing_ring").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(ring, ringDef, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(16L), false, null, 1);
            rings.getStacks().setStackInSlot(0, ring);
            double near = jp.amemaru.lostconnection.equipment.GearEffects.pairGuard(player, data, List.of(player, ally));
            check(helper, Math.abs(near - 5.0) < EPSILON, "そばに味方がいるのに、−5% になりません：" + near);
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.pairGuard(player, data, List.of(player)) < EPSILON,
                    "ひとりなのに、比翼の守りが効いています");
            ally.setPos(player.getX() + 9.0, player.getY(), player.getZ());
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.pairGuard(player, data, List.of(player, ally)) < EPSILON,
                    "遠い味方を数えています");
            // 自動テストの人は世界の人の一覧にいないので、受けるダメージの倍率は「ひとり」のとき（比翼の守りは効かない）になる
            double alone = jp.amemaru.lostconnection.equipment.GearEffects.incomingMultiplier(player, data);
            check(helper, Math.abs(alone - base) < 1.0e-6, "ひとりのとき、受けるダメージが変わりました：" + base + " → " + alone);
            ItemStack cloud = new ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("cotton_cloud_charm").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(cloud, charmDef, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(16L), false, null, 1);
            charms.getStacks().setStackInSlot(0, cloud);
            check(helper, Math.abs(jp.amemaru.lostconnection.equipment.GearEffects.fallGuard(player) - 50.0) < EPSILON,
                    "綿雲のお守りで、落ちたときのダメージが −50% になりません：" + jp.amemaru.lostconnection.equipment.GearEffects.fallGuard(player));
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            charms.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            ally.setPos(player.getX() + 3.0, player.getY(), player.getZ());
            check(helper, jp.amemaru.lostconnection.equipment.GearEffects.pairGuard(player, data, List.of(player, ally)) < EPSILON
                            && jp.amemaru.lostconnection.equipment.GearEffects.fallGuard(player) < EPSILON,
                    "外しても、比翼の守りか綿雲の守りが効いています");
        } finally {
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            charms.getStacks().setStackInSlot(0, ItemStack.EMPTY);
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

    /** 台の上に立つ（台のまん中。台の上の面の高さ）。 */
    private static void standOn(ServerPlayer player, FloorDef def, BlockPos pedestal) {
        BlockPos at = def.world(pedestal);
        player.setPos(at.getX() + 0.5, at.getY() + 0.25, at.getZ() + 0.5);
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
        LevelService.setLevel(player, data, 60);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "ams_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f16:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
