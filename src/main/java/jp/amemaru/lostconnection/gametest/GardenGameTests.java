package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonElement;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Hanamori;
import jp.amemaru.lostconnection.enemy.garden.GardenDoll;
import jp.amemaru.lostconnection.enemy.garden.MemoryMoth;
import jp.amemaru.lostconnection.enemy.garden.ThornEcho;
import jp.amemaru.lostconnection.enemy.garden.WhiteBloom;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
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
import jp.amemaru.lostconnection.tower.garden.GardenService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 17階「記憶の庭園」（12月6日。Phase 8 その16）：階の定義（つぼみの門・水盤・記憶の花・白い花の野・封印・ボスの円庭の守りの花）、
 * 記憶の花（違う人どうしの助け合いで咲く・同じふたりは少しの間数えない・門のそばで咲いた数で門が開く・階じゅうの数で大つぼみの門が開く・
 * 日が変わると散る）、水盤（ひとりならひとりでしゃがむ・ふたり以上なら違う人がふたり並ぶ）、記憶の花に触れる（思い出の花壇の花は、
 * ボスを初めて倒した日と倒した人の名前だけ）、白い花（触れると「忘却」・白い花の野・隠し称号「白い花を摘まなかった人」）、敵（庭師人形の
 * 踏みこみ刈りと庭師頭の呼び集め・記憶喰いの蝶・棘の残響の檻とほどく助け合い・白い花の吐息と触れる）、ボス（剪定：円に立てば守られる・
 * だれもいなければ刈られて白い風・構えを崩すとひざをつく・助け合いで、刈られた花がまた咲く）、物語と品。
 *
 * <p>記憶の花は、塔の世界（ディメンション）の17階の中にいる人だけが咲かせる。自動テストの人（FakePlayer）は、塔の世界で作り、
 * 階の中に置く。水盤・白い花の野は {@link GardenService#testTickBasins} などに、人を渡して呼ぶ。ハナモリには
 * {@link Hanamori#testTargets} で戦っている人を、{@link Hanamori#testFlowers} で守りの花の所を渡す。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GardenGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final int FLOOR = 17;

    private GardenGameTests() {
    }

    /**
     * 17階の定義：第4章・つぼみの門5つ（はじめの門・西の門・東の門・北の門・大つぼみの門。大つぼみの門は階じゅうの数で開く）・
     * どの門にも水盤と咲く所・記憶の花（古代の人々の記憶・1〜16階の思い出の花壇・何も咲いていない土がひとつ・白い花）・白い花の野・
     * 封印は大つぼみの門と名のある魔物・ボスの円庭の守りの花6本・名のある魔物3体・中継の灯3つ・古代記録2つ・物語の場所。
     */
    @GameTest(template = EMPTY, batch = "garden_layout")
    public static void floor17Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.chapter() == 4 && "記憶の庭園".equals(def.name()), "17階の定義がないか、第4章の記憶の庭園ではありません");
        for (int n = 1; n <= 16; n++) {
            FloorDef other = FloorDefs.byNumber(n);
            check(helper, other != null && !def.contains(other.originVec()) && !other.contains(def.originVec()), n + "階と17階が重なっています");
        }
        FloorFeatures fx = def.features();
        check(helper, fx.requires(FloorFeatures.SEAL_BLOOMS) && fx.requires(FloorFeatures.SEAL_GUARDIANS),
                "17階の封印の条件が、大つぼみの門と名のある魔物ではありません");
        FloorFeatures.Garden garden = fx.garden();
        check(helper, garden != null && garden.gates().size() == 5, "つぼみの門が5つありません");
        List<String> ids = garden.gates().stream().map(FloorFeatures.BudGate::id).toList();
        check(helper, ids.equals(List.of("first", "west", "east", "north", "great")), "つぼみの門の並びがおかしい：" + ids);
        FloorFeatures.BudGate great = garden.great();
        check(helper, great != null && "great".equals(great.id()) && great.total() && great.need() == 20,
                "大つぼみの門がないか、階じゅうの花20で開く門になっていません");
        int needs = 0;
        for (FloorFeatures.BudGate gate : garden.gates()) {
            check(helper, !gate.name().isEmpty() && !gate.where().isEmpty() && gate.basin() != null && !gate.blooms().isEmpty()
                    && gate.need() > 0 && gate.radius() > 4.0, "つぼみの門「" + gate.id() + "」の名前・場所・水盤・咲く所・数がそろっていません");
            check(helper, jp.amemaru.lostconnection.core.registry.ModBlocks.BUD_DOOR.getId().equals(gate.door().block()),
                    "つぼみの門「" + gate.id() + "」の扉が、つぼみの門の扉のブロックではありません");
            if (!gate.total()) {
                needs += gate.need();
                Vec3 basin = Vec3.atBottomCenterOf(def.world(gate.basin()));
                check(helper, GardenService.nearestGate(def, garden, basin.add(0.0, 1.0, 0.0)) == gate,
                        "つぼみの門「" + gate.id() + "」の水盤で咲いた花が、その門に数えられません");
            }
        }
        check(helper, needs < great.need(), "4つの門を開けただけで、大つぼみの門に足りてしまいます（" + needs + "）");
        check(helper, garden.pairSeconds() > 0 && garden.basinSeconds() > 0 && garden.basinCooldownSeconds() > 0 && garden.basinRadius() >= 1.5
                        && garden.whiteSeconds() > 0 && garden.oblivionSeconds() > 0 && garden.noa() != null,
                "記憶の花の数値（同じふたりの間・水盤の秒・白い花の野の秒・ノアの所）がおかしい");
        // 記憶の花
        Set<String> kinds = new HashSet<>();
        Set<Integer> floors = new HashSet<>();
        int empty = 0;
        int white = 0;
        for (FloorFeatures.MemoryFlower flower : garden.flowers()) {
            kinds.add(flower.kind());
            check(helper, flower.equals(garden.flowerAt(flower.pos())), "記憶の花の所から、その花が見つかりません");
            switch (flower.kind()) {
                case FloorFeatures.MemoryFlower.ANCIENT -> check(helper, flower.key() != null && !flower.key().isEmpty(),
                        "古代の人々の記憶の花に、記憶の鍵がありません");
                case FloorFeatures.MemoryFlower.PLAYER -> floors.add(flower.floor());
                case FloorFeatures.MemoryFlower.EMPTY -> empty++;
                case FloorFeatures.MemoryFlower.WHITE -> white++;
                default -> check(helper, false, "知らない種類の記憶の花：" + flower.kind());
            }
        }
        check(helper, kinds.size() == 4, "記憶の花の種類（古代・プレイヤー・何もない土・白い花）がそろっていません：" + kinds);
        for (int n = 1; n <= 16; n++) {
            check(helper, floors.contains(n), "思い出の花壇に、" + n + "階の花がありません");
        }
        check(helper, empty == 1, "思い出の花壇の、何も咲いていない土がひとつではありません：" + empty);
        check(helper, white >= 4 && garden.whiteFields().size() == 1, "白い花か、白い花の野がありません");
        FloorFeatures.MemoryFlower soil = garden.flowers().stream().filter(f -> FloorFeatures.MemoryFlower.EMPTY.equals(f.kind())).findFirst()
                .orElseThrow();
        check(helper, garden.noa().distanceTo(Vec3.atBottomCenterOf(soil.pos())) < 6.0, "ノアの所が、何も咲いていない土のそばではありません");
        // ボス・名のある魔物・中継の灯・記録・物語の場所
        check(helper, def.bossRoom() != null && AmemaruMod.id("hanamori").equals(def.bossRoom().boss()), "17階のボスが、庭守りの人形ハナモリではありません");
        check(helper, fx.bossMarks(Hanamori.FLOWERS).size() == 6, "ボスの円庭の守りの花が6本ありません");
        Vec3 arena = def.world(def.bossRoom().arenaCenter());
        for (BlockPos flower : fx.bossMarks(Hanamori.FLOWERS)) {
            Vec3 at = Vec3.atBottomCenterOf(def.world(flower));
            double d = Math.hypot(at.x - arena.x, at.z - arena.z);
            check(helper, d > 6.0 && d < def.bossRoom().arenaRadius() - 2.0, "守りの花が、円庭の中の、まん中から離れた所にありません：" + d);
        }
        check(helper, TowerService.namedGuardians(def).size() == 3, "17階の名のある魔物が3体（庭師頭・大翅の記憶喰い・古い棘の残響）ではありません");
        check(helper, fx.waypoints().size() == 3, "17階の中継の灯が3つではありません");
        check(helper, fx.route().tablets().size() >= 8 && fx.route().chases().size() == 1 && fx.route().defenses().size() == 1
                        && fx.route().restSpots().size() == 4 && fx.route().scatter() != null,
                "17階の石板・追跡・防衛・休み処4つ・群れが散るがそろっていません");
        FloorFeatures.Relic watch = fx.relic("null_watch");
        check(helper, watch != null && AmemaruMod.id("f17_null_watch").equals(watch.record()) && AmemaruMod.id("floor17/null_watch").toString().equals(watch.event()),
                "古代記録「NULLの観察記録」の台がありません");
        FloorFeatures.Relic gardener = fx.relic("gardener");
        check(helper, gardener != null && AmemaruMod.id("f17_gardener").equals(gardener.record()), "古代記録「庭師のメモ」の台がありません");
        for (String zone : List.of("landing", "path", "hub", "fields", "shed", "greenhouse", "inner", "flowerbed", "gazebo", "white", "thorn",
                "plaza", "hidden", "arena")) {
            check(helper, fx.storyZones().stream().anyMatch(z -> z.id().equals(zone)), "物語の場所 " + zone + " がありません");
        }
        helper.succeed();
    }

    /**
     * 記憶の花：違う人どうしの助け合いで、ひとつ咲く（自分を助けても、階の外の人でも咲かない）。同じふたりは、少しの間は数えない
     * （向きを変えても同じ）。門のそばで咲いた数が門の数に届くと、門が開く（開いたあとは、階じゅうの数だけが増える）。階じゅうの数が
     * 20になると、大つぼみの門が開き、封印の条件（大つぼみの門）がそろう。日が変わると、花は散って門は閉じる。
     */
    @GameTest(template = EMPTY, batch = "garden_help")
    public static void helpBloomsOpenGates(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(FLOOR);
        ServerLevel tower = FloorDefs.towerLevel(server);
        check(helper, def != null && def.features().garden() != null && tower != null, "17階の定義か、塔のディメンションがありません");
        FloorFeatures.Garden garden = def.features().garden();
        FloorFeatures.BudGate first = garden.gate("first");
        Vec3 c = Vec3.atBottomCenterOf(def.world(first.center()));
        FakePlayer a = towerFake(server, "help_a", c);
        FakePlayer b = towerFake(server, "help_b", c.add(2.0, 0.0, 0.0));
        FakePlayer d = towerFake(server, "help_c", c.add(0.0, 0.0, 2.0));
        FakePlayer out = towerFake(server, "help_out", def.originVec().add(-40.0, 0.0, -40.0));
        GardenService.onDayChanged(server);
        GardenService.clearLive();
        try {
            check(helper, GardenService.gardenAt(a.position()) == def && GardenService.gardenAt(out.position()) == null,
                    "記憶の庭園の中と外の見分けがおかしい");
            check(helper, !GardenService.onHelp(a, a, GardenService.HEAL), "自分を助けても、記憶の花が咲きました");
            check(helper, !GardenService.onHelp(a, out, GardenService.HEAL), "階の外の人を助けても、記憶の花が咲きました");
            check(helper, GardenService.onHelp(a, b, GardenService.HEAL) && gateCount(server, def, "first") == 1 && total(server, def) == 1,
                    "ふたりの助け合いで、はじめの門のそばに記憶の花が咲きません");
            check(helper, !GardenService.onHelp(a, b, GardenService.SUPPORT) && !GardenService.onHelp(b, a, GardenService.REVIVE),
                    "同じふたりの助け合いが、すぐにまた数えられました（向きを変えても同じふたり）");
            check(helper, GardenService.onHelp(a, d, GardenService.REVIVE) && gateCount(server, def, "first") == 2,
                    "ちがうふたりの助け合いが、数えられません");
            check(helper, !GardenService.openToday(server, def, "first"), "門の数に届く前に、はじめの門が開きました");
            check(helper, GardenService.onHelp(b, d, GardenService.RETIE) && GardenService.openToday(server, def, "first"),
                    "はじめの門のそばで " + first.need() + " つ咲いても、門が開きません");
            CompoundTag state = GardenService.state(server, def);
            check(helper, state.getList("gates", 10).getCompound(0).getBoolean("open") && state.getInt("total") == 3,
                    "門が開いたことが、階のようす（HUD）に写りません");
            // 開いた門のそば：門の数は増えず、階じゅうの数だけ増える
            GardenService.clearLive();
            check(helper, GardenService.onHelp(a, b, GardenService.LINK) && gateCount(server, def, "first") == 3 && total(server, def) == 4,
                    "開いた門のそばで咲いた花が、階じゅうの数に入らないか、門の数が増えました");
            // 大つぼみの門：階じゅうの数で開く
            check(helper, !GardenService.greatOpen(server, def), "階じゅうの花が足りないのに、大つぼみの門が開いています");
            GardenService.bloomAdmin(server, def, "", great(def) - total(server, def) - 1);
            check(helper, !GardenService.greatOpen(server, def) && GardenService.greatCount(server, def)[0] == great(def) - 1,
                    "階じゅうの花が " + (great(def) - 1) + " で、大つぼみの門が開きました");
            GardenService.bloomAdmin(server, def, "", 1);
            check(helper, GardenService.greatOpen(server, def) && GardenService.greatCount(server, def)[1] == great(def),
                    "階じゅうの花が " + great(def) + " になっても、大つぼみの門が開きません");
            // 封印：大つぼみの門と名のある魔物
            PlayerData data = setup(a);
            check(helper, !TowerService.pillarsComplete(a, FLOOR), "名のある魔物を倒していないのに、封印の条件がそろいました");
            for (FloorDef.Guardian guardian : TowerService.namedGuardians(def)) {
                data.getStory().add(TowerService.guardianFlag(FLOOR, guardian.id()));
            }
            check(helper, TowerService.pillarsComplete(a, FLOOR), "大つぼみの門が開き、名のある魔物を倒しても、封印の条件がそろいません");
            // 日が変わる：花は散り、門は閉じる
            GardenService.onDayChanged(server);
            check(helper, !GardenService.openToday(server, def, "first") && !GardenService.greatOpen(server, def) && total(server, def) == 0,
                    "日が変わっても、記憶の花が散らないか、門が閉じません");
            check(helper, !TowerService.pillarsComplete(a, FLOOR), "日が変わっても、大つぼみの門の封印の条件がそろったままです");
            for (FloorDef.Guardian guardian : TowerService.namedGuardians(def)) {
                data.getStory().remove(TowerService.guardianFlag(FLOOR, guardian.id()));
            }
        } finally {
            GardenService.onDayChanged(server);
            GardenService.clearLive();
        }
        helper.succeed();
    }

    /**
     * 水盤：ひとりのときは、そばで決まった秒しゃがみ続けると、ひとつ咲く（咲いたあとは、少しの間咲かない）。ふたり以上のときは、
     * ひとりでしゃがんでも咲かない。違う人がふたり並んでしゃがむと咲く。立ち上がると、数えなおし。
     */
    @GameTest(template = EMPTY, batch = "garden_basin")
    public static void basinsSoloAndHands(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.features().garden() != null && FloorDefs.towerLevel(server) != null, "17階の定義か、塔のディメンションがありません");
        FloorFeatures.Garden garden = def.features().garden();
        FloorFeatures.BudGate west = garden.gate("west");
        Vec3 basin = Vec3.atBottomCenterOf(def.world(west.basin()));
        FakePlayer a = towerFake(server, "basin_a", basin.add(1.0, 0.0, 0.0));
        FakePlayer b = towerFake(server, "basin_b", basin.add(-1.0, 0.0, 0.0));
        GardenService.onDayChanged(server);
        GardenService.clearLive();
        int need = garden.basinSeconds() * 10;
        try {
            long now = FloorDefs.towerLevel(server).getGameTime() + 1;
            // ひとり：しゃがみ続けると咲く
            a.setShiftKeyDown(true);
            for (int i = 0; i < need - 1; i++) {
                check(helper, !GardenService.testTickBasins(server, def, List.of(a), now), "水盤で、決まった秒より早く花が咲きました");
                now += 2;
            }
            check(helper, GardenService.testTickBasins(server, def, List.of(a), now) && gateCount(server, def, "west") == 1,
                    "ひとりで水盤のそばに " + garden.basinSeconds() + " 秒しゃがんでも、花が咲きません");
            now += 2;
            for (int i = 0; i < need + 2; i++) {
                check(helper, !GardenService.testTickBasins(server, def, List.of(a), now), "咲いたすぐあとに、水盤でまた花が咲きました");
                now += 2;
            }
            now += garden.basinCooldownSeconds() * 20L;
            // ふたり：ひとりだけでは咲かない
            a.setShiftKeyDown(true);
            b.setShiftKeyDown(false);
            for (int i = 0; i < need + 4; i++) {
                check(helper, !GardenService.testTickBasins(server, def, List.of(a, b), now), "ふたりいるのに、ひとりのしゃがみで水盤の花が咲きました");
                now += 2;
            }
            // ふたり並んでしゃがむ：咲く
            b.setShiftKeyDown(true);
            boolean bloomed = false;
            for (int i = 0; i < need + 2 && !bloomed; i++) {
                bloomed = GardenService.testTickBasins(server, def, List.of(a, b), now);
                now += 2;
            }
            check(helper, bloomed && gateCount(server, def, "west") == 2, "ふたり並んで水盤のそばにしゃがんでも、花が咲きません");
            // 立ち上がると、数えなおし
            now += garden.basinCooldownSeconds() * 20L;
            for (int i = 0; i < need - 2; i++) {
                GardenService.testTickBasins(server, def, List.of(a, b), now);
                now += 2;
            }
            b.setShiftKeyDown(false);
            GardenService.testTickBasins(server, def, List.of(a, b), now);
            now += 2;
            b.setShiftKeyDown(true);
            for (int i = 0; i < 3; i++) {
                check(helper, !GardenService.testTickBasins(server, def, List.of(a, b), now), "立ち上がっても、水盤の数が数えなおしになりません");
                now += 2;
            }
        } finally {
            a.setShiftKeyDown(false);
            b.setShiftKeyDown(false);
            GardenService.onDayChanged(server);
            GardenService.clearLive();
        }
        helper.succeed();
    }

    /**
     * 記憶の花と白い花：思い出の花壇の花の言葉は、ボスを初めて倒した日と倒した人の名前だけ（まだならつぼみ）。白い花に触れると
     * 「忘却」になり、触れたことが本人に残る。白い花の野に決まった秒いると「忘却」。ボスをはじめて倒したとき、白い花に一度も触れて
     * いない人だけが、隠し称号「白い花を摘まなかった人」をもらう。
     */
    @GameTest(template = EMPTY, batch = "garden_memory")
    public static void memoryAndWhiteFlowers(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(FLOOR);
        check(helper, def != null && def.features().garden() != null && FloorDefs.towerLevel(server) != null, "17階の定義か、塔のディメンションがありません");
        FloorFeatures.Garden garden = def.features().garden();
        ProgressionData progress = ProgressionData.get(server);
        boolean hadKill = progress.firstKill(FLOOR) != null;
        FakePlayer touched = towerFake(server, "white_touch", def.originVec().add(Vec3.atBottomCenterOf(BlockPos.containing(garden.whiteFields().get(0).getCenter()))));
        FakePlayer clean = towerFake(server, "white_clean", Vec3.atBottomCenterOf(def.world(garden.gate("first").center())));
        PlayerData touchedData = setup(touched);
        PlayerData cleanData = setup(clean);
        ResourceLocation title = AmemaruMod.id("untouched_white");
        GardenService.clearLive();
        try {
            // 思い出の花壇：まだ倒されていなければ、つぼみ
            if (!hadKill) {
                String bud = GardenService.playerMemory(server, FLOOR);
                check(helper, bud.contains(String.valueOf(FLOOR)) && !bud.contains("amg_"), "まだ倒されていない階の花が、つぼみの言葉になりません：" + bud);
                progress.recordFirstKill(FLOOR, System.currentTimeMillis(), List.of("amg_white_clean", "amg_friend"));
                String memory = GardenService.playerMemory(server, FLOOR);
                check(helper, memory.contains("amg_white_clean") && memory.contains("amg_friend") && memory.contains("庭守りの人形ハナモリ"),
                        "思い出の花壇の花の言葉に、倒した人の名前とボスがありません：" + memory);
            }
            // 白い花の野：決まった秒いると「忘却」
            touched.removeEffect(ModEffects.LOST_OBLIVION.get());
            check(helper, GardenService.inWhite(def, garden, touched.position()) && !GardenService.inWhite(def, garden, clean.position()),
                    "白い花の野の中と外の見分けがおかしい");
            for (int i = 0; i < garden.whiteSeconds() - 1; i++) {
                GardenService.testTickWhite(def, List.of(touched, clean));
            }
            check(helper, !touched.hasEffect(ModEffects.LOST_OBLIVION.get()), "白い花の野に入ってすぐに、「忘却」になりました");
            GardenService.testTickWhite(def, List.of(touched, clean));
            check(helper, touched.hasEffect(ModEffects.LOST_OBLIVION.get()) && !clean.hasEffect(ModEffects.LOST_OBLIVION.get()),
                    "白い花の野に " + garden.whiteSeconds() + " 秒いても「忘却」にならないか、外の人までなりました");
            check(helper, !touchedData.getStory().has(GardenService.WHITE_TOUCHED), "白い花の野にいるだけで、白い花に触れたことになりました");
            // 白い花に触れる
            touched.removeEffect(ModEffects.LOST_OBLIVION.get());
            GardenService.touchWhite(touched, true);
            check(helper, touchedData.getStory().has(GardenService.WHITE_TOUCHED) && touched.hasEffect(ModEffects.LOST_OBLIVION.get()),
                    "白い花に触れても、「忘却」にならないか、触れたことが残りません");
            // 隠し称号：触れていない人だけ
            touchedData.getGuild().removeTitle(title);
            cleanData.getGuild().removeTitle(title);
            cleanData.getStory().remove(GardenService.WHITE_TOUCHED);
            GardenService.onBossDefeated(List.of(touched, clean));
            check(helper, cleanData.getGuild().hasTitle(title) && !touchedData.getGuild().hasTitle(title),
                    "白い花に触れずにボスを倒した人だけが、隠し称号「白い花を摘まなかった人」をもらう、になっていません");
        } finally {
            if (!hadKill) {
                progress.clearFirstKill(FLOOR);
            }
            touchedData.getStory().remove(GardenService.WHITE_TOUCHED);
            touchedData.getGuild().removeTitle(title);
            cleanData.getGuild().removeTitle(title);
            touched.removeEffect(ModEffects.LOST_OBLIVION.get());
            GardenService.clearLive();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 敵

    /** 庭師人形：踏みこみ刈りは、線の上の人だけを打つ。庭師頭（名のある魔物）は、庭師人形を2体呼ぶ（呼ばれた人形は、その場かぎり）。 */
    @GameTest(template = EMPTY, batch = "garden_enemies")
    public static void gardenDollLungeAndHead(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GardenDoll doll = spawn(helper, ModEntities.GARDEN_DOLL.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer on = fake(helper, "lunge_on");
        FakePlayer off = fake(helper, "lunge_off");
        setup(on);
        setup(off);
        on.setPos(doll.getX() + 5.0, doll.getY(), doll.getZ());
        off.setPos(doll.getX(), doll.getY(), doll.getZ() + 6.0);
        check(helper, !doll.head(), "ふつうの庭師人形が、庭師頭になっています");
        check(helper, doll.startLunge(on.position()), "庭師人形が踏みこみ刈りを始めません");
        check(helper, doll.landLunge(List.of(on, off)) == 1, "踏みこみ刈りが、線の上の人だけを打ちません");
        doll.discard();
        GardenDoll head = ModEntities.GARDEN_DOLL.get().create(level);
        check(helper, head != null, "庭師人形を作れません");
        head.setVariant(AmemaruMod.id("head_gardener"));
        spawn(helper, head, new Vec3(1.5, 1.0, 1.5));
        check(helper, head.head(), "庭師頭が、名のある魔物の庭師頭になっていません");
        check(helper, head.callHelpers(level) == 2, "庭師頭が、庭師人形を2体呼びません");
        List<GardenDoll> called = level.getEntitiesOfClass(GardenDoll.class, head.getBoundingBox().inflate(8.0), g -> g != head);
        check(helper, called.size() >= 2 && called.stream().allMatch(GardenDoll::isTransient), "呼ばれた庭師人形が、世界に出ていないか、その場かぎりになっていません");
        for (GardenDoll g : called) {
            g.discard();
        }
        head.discard();
        helper.succeed();
    }

    /** 記憶喰いの蝶：記憶喰いが決まると、吸われていた人だけが「忘却」。大翅の記憶喰いは、ふたりを同時に吸う。 */
    @GameTest(template = EMPTY, batch = "garden_enemies")
    public static void memoryMothDevour(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MemoryMoth moth = spawn(helper, ModEntities.MEMORY_MOTH.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer first = fake(helper, "devour_a");
        FakePlayer second = fake(helper, "devour_b");
        setup(first);
        setup(second);
        first.setPos(moth.getX() + 3.0, moth.getY(), moth.getZ());
        second.setPos(moth.getX() - 3.0, moth.getY(), moth.getZ());
        first.removeEffect(ModEffects.LOST_OBLIVION.get());
        second.removeEffect(ModEffects.LOST_OBLIVION.get());
        check(helper, moth.startDevour(List.of(first, second)) && moth.devouring().size() == 1 && moth.stanceActive(),
                "記憶喰いの蝶が、ひとりを吸う記憶喰い（崩せる構え）を始めません");
        check(helper, moth.landDevour(List.of(first, second)) == 1 && first.hasEffect(ModEffects.LOST_OBLIVION.get())
                && !second.hasEffect(ModEffects.LOST_OBLIVION.get()), "記憶喰いが、吸われていた人だけを「忘却」にしません");
        moth.discard();
        first.removeEffect(ModEffects.LOST_OBLIVION.get());
        MemoryMoth great = ModEntities.MEMORY_MOTH.get().create(level);
        check(helper, great != null, "記憶喰いの蝶を作れません");
        great.setVariant(AmemaruMod.id("great_moth"));
        spawn(helper, great, new Vec3(1.5, 1.0, 1.5));
        check(helper, great.great() && great.startDevour(List.of(first, second)) && great.devouring().size() == 2,
                "大翅の記憶喰いが、ふたりを同時に吸いません");
        check(helper, great.landDevour(List.of(first, second)) == 2, "大翅の記憶喰いの記憶喰いが、ふたりを「忘却」にしません");
        EnemyDef def = EnemyDefs.forType(ModEntities.MEMORY_MOTH.get());
        check(helper, def != null && def.lost() && def.floor() == FLOOR, "記憶喰いの蝶が、17階のロストの敵になっていません");
        first.removeEffect(ModEffects.LOST_OBLIVION.get());
        second.removeEffect(ModEffects.LOST_OBLIVION.get());
        great.discard();
        helper.succeed();
    }

    /** 棘の残響：棘の檻は、円の中の人を閉じこめる（縫い止め）。仲間がそばでしゃがむと、ほどける。 */
    @GameTest(template = EMPTY, batch = "garden_enemies")
    public static void thornEchoCageFreed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ThornEcho echo = spawn(helper, ModEntities.THORN_ECHO.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer bound = fake(helper, "cage_bound");
        FakePlayer ally = fake(helper, "cage_ally");
        setup(bound);
        setup(ally);
        bound.setPos(echo.getX() + 4.0, echo.getY(), echo.getZ());
        ally.setPos(echo.getX() + 10.0, echo.getY(), echo.getZ());
        ally.setShiftKeyDown(false);
        bound.removeEffect(ModEffects.ROOTED.get());
        ally.removeEffect(ModEffects.ROOTED.get());
        check(helper, echo.startCage(List.of(bound)), "棘の残響が棘の檻を始めません");
        check(helper, echo.landCage(List.of(bound, ally)) == 1 && bound.hasEffect(ModEffects.ROOTED.get()) && echo.caged().contains(bound.getUUID())
                && !ally.hasEffect(ModEffects.ROOTED.get()), "棘の檻が、円の中の人だけを閉じこめません");
        // 仲間が、閉じこめられた人のそばへ来る
        ally.setPos(bound.getX() + 1.5, bound.getY(), bound.getZ());
        check(helper, echo.tickCages(level, List.of(bound, ally)) == 0 && bound.hasEffect(ModEffects.ROOTED.get()),
                "仲間がしゃがんでいないのに、棘の檻がほどけました");
        ally.setShiftKeyDown(true);
        check(helper, echo.tickCages(level, List.of(bound, ally)) == 1 && !bound.hasEffect(ModEffects.ROOTED.get()) && echo.caged().isEmpty(),
                "仲間がそばでしゃがんでも、棘の檻がほどけません");
        ally.setShiftKeyDown(false);
        echo.discard();
        ThornEcho old = ModEntities.THORN_ECHO.get().create(level);
        check(helper, old != null, "棘の残響を作れません");
        old.setVariant(AmemaruMod.id("old_thorn"));
        spawn(helper, old, new Vec3(1.5, 1.0, 1.5));
        check(helper, old.old(), "古い棘の残響が、名のある魔物になっていません");
        old.discard();
        helper.succeed();
    }

    /** 白い花（魔物）：白い吐息は、まわりの人に触れて「忘却」にし、白い花に触れたことが残る。素手でそばから打っても、触れたことになる。 */
    @GameTest(template = EMPTY, batch = "garden_enemies")
    public static void whiteBloomBreathAndTouch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WhiteBloom bloom = spawn(helper, ModEntities.WHITE_BLOOM.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer near = fake(helper, "breath_near");
        FakePlayer far = fake(helper, "breath_far");
        PlayerData nearData = setup(near);
        PlayerData farData = setup(far);
        try {
            nearData.getStory().remove(GardenService.WHITE_TOUCHED);
            farData.getStory().remove(GardenService.WHITE_TOUCHED);
            near.setPos(bloom.getX() + 1.5, bloom.getY(), bloom.getZ());
            far.setPos(bloom.getX() + 12.0, bloom.getY(), bloom.getZ());
            near.removeEffect(ModEffects.LOST_OBLIVION.get());
            far.removeEffect(ModEffects.LOST_OBLIVION.get());
            check(helper, bloom.startBreath(), "白い花が白い吐息を始めません");
            check(helper, bloom.landBreath(List.of(near, far)) == 1 && near.hasEffect(ModEffects.LOST_OBLIVION.get())
                    && nearData.getStory().has(GardenService.WHITE_TOUCHED) && !farData.getStory().has(GardenService.WHITE_TOUCHED),
                    "白い吐息が、まわりの人だけに触れて「忘却」にしないか、触れたことが残りません");
            // 遠くから打つ（矢など）：触れたことにならない。そばから素手で打つ：触れたことになる
            bloom.hurt(level.damageSources().playerAttack(far), 1.0F);
            check(helper, !farData.getStory().has(GardenService.WHITE_TOUCHED), "遠くから打っただけで、白い花に触れたことになりました");
            far.setPos(bloom.getX() + 1.0, bloom.getY(), bloom.getZ());
            bloom.hurt(level.damageSources().playerAttack(far), 1.0F);
            check(helper, farData.getStory().has(GardenService.WHITE_TOUCHED), "白い花をそばから打っても、触れたことになりません");
            EnemyDef def = EnemyDefs.forType(ModEntities.WHITE_BLOOM.get());
            check(helper, def != null && def.lost() && def.floor() == FLOOR, "白い花が、17階のロストの敵になっていません");
        } finally {
            nearData.getStory().remove(GardenService.WHITE_TOUCHED);
            farData.getStory().remove(GardenService.WHITE_TOUCHED);
            near.removeEffect(ModEffects.LOST_OBLIVION.get());
            far.removeEffect(ModEffects.LOST_OBLIVION.get());
            bloom.discard();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- ボス

    /**
     * 庭守りの人形ハナモリ（剪定）：守りの花のまわりの円にだれかが立てば、花は守られる。だれもいなければ刈られ、白い風（円庭の全員に
     * 「忘却」）。ハナモリは少し癒え、鋏が研がれる。剪定の構えは、よろめかせると崩れ、ひざをついて多く受ける。刈られた花は、決まった
     * 秒のあとで、そばの助け合いで、また咲く（すぐには咲かない）。しくじったときの一撃（白い風）は、大技より強い。
     */
    @GameTest(template = EMPTY, batch = "garden_boss", timeoutTicks = 520)
    public static void hanamoriPruneSaveCutRegrow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.HANAMORI.get());
        check(helper, def != null && def.floor() == FLOOR && def.pity(), "庭守りの人形ハナモリの定義がないか、17階のボスになっていません");
        for (String name : Hanamori.SKILLS) {
            check(helper, def.skills().containsKey(name), "ハナモリの技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("wither") && def.skills().containsKey("volley") && def.skills().containsKey("nova"),
                "白い風か、全員を狙う技の定義がありません");
        check(helper, def.skill("nova", 0, 0, 0, 0).power() < def.skill("wither", 0, 0, 0, 0).power(), "白い風（しくじったときの一撃）が、大技より強くなっていません");
        Hanamori boss = spawn(helper, ModEntities.HANAMORI.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer player = fake(helper, "hanamori");
        setup(player);
        List<BlockPos> flowers = List.of(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(2, 1, 2)));
        int[] cut = {-1};
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            player.setPos(boss.getX() + 40.0, boss.getY(), boss.getZ() + 40.0);
            boss.testTargets(List.of(player));
            boss.testFlowers(flowers);
            check(helper, boss.standing().size() == 2 && boss.boneToggles().get("hat_buds") && !boss.boneToggles().get("crown"),
                    "守りの花が2本咲いていないか、帽子がつぼみではありません");
            // 守る：円の中に立つ
            check(helper, boss.startPrune(level) && boss.pruning().size() == 1 && boss.stanceActive(), "ハナモリが剪定（崩せる構え）を始めません");
            int saved = boss.pruning().get(0);
            Vec3 at = Vec3.atBottomCenterOf(flowers.get(saved));
            player.setPos(at.x, at.y, at.z);
            check(helper, boss.landPrune(level, List.of(player)) == 0 && !boss.isCut(saved) && boss.savedCount() == 1,
                    "守りの花の円に立っても、花が守られません");
            // 刈られる：だれもいない
            check(helper, boss.startPrune(level), "二度めの剪定を始めません");
            cut[0] = boss.pruning().get(0);
            player.setPos(boss.getX() + 40.0, boss.getY(), boss.getZ() + 40.0);
            player.removeEffect(ModEffects.LOST_OBLIVION.get());
            // 第2段階（65%から）に入らない残りで（段階の変わり目の花嵐が、剪定を止めないように）
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.7);
            check(helper, boss.landPrune(level, List.of(player)) == 1 && boss.isCut(cut[0]) && boss.cutCount() == 1 && boss.edge() == 1,
                    "だれもいない守りの花が刈られないか、鋏が研がれません");
            check(helper, player.hasEffect(ModEffects.LOST_OBLIVION.get()), "守りの花が刈られても、白い風で「忘却」になりません");
            check(helper, boss.getEnemyHp() > boss.getEnemyMaxHp() * 0.7 + 1.0, "守りの花を刈っても、ハナモリが癒えません");
            // すぐには咲かない
            FakePlayer a = fake(helper, "hanamori_a");
            FakePlayer b = fake(helper, "hanamori_b");
            check(helper, !boss.onHelp(level, Vec3.atBottomCenterOf(flowers.get(cut[0])), a, b), "刈られたばかりの花が、すぐにまた咲きました");
            // 構えを崩す：ひざをつく
            check(helper, boss.startPrune(level) && boss.stanceActive(), "三度めの剪定を始めません");
            boss.addEffect(new MobEffectInstance(ModEffects.STAGGER.get(), 40, 0));
        }).thenIdle(3).thenExecute(() -> {
            check(helper, boss.brokenCount() == 1 && boss.pruning().isEmpty()
                            && Math.abs(boss.damageTakenMultiplier(null) - def.skill("prune", 0, 0, 0, 0).param("stagger_taken", 1.3)) < EPSILON,
                    "剪定の構えをよろめかせても崩れないか、ひざをついて多く受けません");
            check(helper, boss.standing().size() == 1, "崩した剪定で、花が刈られました");
            // 待つ間は、その場から動かない（自動テストの場の外へ歩いて行かないように）
            boss.setNoAi(true);
        }).thenIdle((int) Math.round(def.skill("prune", 0, 0, 0, 0).param("regrow", 15.0) * 20.0) + 10).thenExecute(() -> {
            // 決まった秒のあと：そばの助け合いで、また咲く
            FakePlayer a = fake(helper, "hanamori_a");
            FakePlayer b = fake(helper, "hanamori_b");
            check(helper, boss.onHelp(level, Vec3.atBottomCenterOf(flowers.get(cut[0])), a, b) && !boss.isCut(cut[0]) && boss.regrown() == 1,
                    "刈られた花のそばで助け合っても、花がまた咲きません");
            boss.testTargets(null);
            boss.testFlowers(null);
            boss.discard();
            for (BlockPos pos : flowers) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            player.removeEffect(ModEffects.LOST_OBLIVION.get());
        }).thenSucceed();
    }

    // ---------------------------------------------------------------- 物語と品

    /**
     * 物語・会話・クエスト・記録・素材・ブロック・曲・敵の定義。17日目の言葉の決まり：NULLの言葉はです・ますで、「！」を使わない。
     * 「最終断絶」（○18日目）は出さない。
     */
    @GameTest(template = EMPTY, batch = "garden_layout")
    public static void floor17StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "landing", "path", "hub", "fields", "shed", "greenhouse", "inner", "flowerbed", "gazebo", "white",
                "thorn", "plaza", "hidden", "arena", "great", "gardener", "null_watch", "first_kill")) {
            StoryEventDef event = StoryEventManager.get(AmemaruMod.id("floor17/" + id));
            check(helper, event != null, "17階のストーリーイベント「" + id + "」がありません");
            for (StoryEventDef.Step step : event.steps()) {
                JsonElement text = step.json().get("text");
                if (text == null) {
                    continue;
                }
                String t = text.getAsString();
                check(helper, !t.contains("最終断絶"), "17階の物語に、まだ出さない言葉「最終断絶」があります：" + t);
                JsonElement speaker = step.json().get("speaker");
                if (speaker != null && "NULL".equals(speaker.getAsString())) {
                    check(helper, !t.contains("！") && !t.contains("!") && (t.contains("です") || t.contains("ます") || t.contains("ました")),
                            "NULLの言葉が、です・ますで「！」のない言葉になっていません：" + t);
                }
            }
        }
        for (String id : List.of("ernesto/null_watch", "noa/garden")) {
            check(helper, DialogueDefs.get(AmemaruMod.id(id)) != null, "17日目の会話「" + id + "」がありません");
        }
        check(helper, QuestDefs.get(AmemaruMod.id("null_watch")) != null, "クエスト「null_watch」がありません");
        for (String id : List.of("f17_null_watch", "f17_gardener")) {
            RecordDef record = RecordDefs.get(AmemaruMod.id(id));
            check(helper, record != null && record.floor() == FLOOR, "古代記録「" + id + "」がありません");
        }
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.hanamori")), "庭守りの人形ハナモリの曲がありません");
        for (String item : List.of("shear_shard", "moth_scale", "echo_thorn", "white_petal", "memory_dew", "keeper_blossom", "memory_flower",
                "bud_door", "garden_basin", "bloom_flower", "garden_record", "guard_flower")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(item)), "17階の品「" + item + "」がありません");
        }
        for (String egg : List.of("garden_doll", "memory_moth", "thorn_echo", "white_bloom", "hanamori")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(egg + "_spawn_egg")), egg + " のスポーンエッグがありません");
        }
        for (String block : List.of("memory_flower", "bud_door", "garden_basin", "bloom_flower", "garden_record", "guard_flower")) {
            check(helper, ForgeRegistries.BLOCKS.containsKey(AmemaruMod.id(block)), "17階のブロック「" + block + "」がありません");
        }
        for (String id : List.of("garden_doll", "memory_moth", "thorn_echo", "white_bloom", "petal_bearer", "head_gardener", "great_moth", "old_thorn",
                "hanamori")) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(id));
            check(helper, def != null && def.floor() == FLOOR, "17階の敵「" + id + "」の定義がありません");
        }
        check(helper, jp.amemaru.lostconnection.guild.TitleDefs.sorted().stream().anyMatch(t -> AmemaruMod.id("untouched_white").equals(t.id())),
                "隠し称号「白い花を摘まなかった人」がありません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    /** その日に、門のそばで咲いた数（HUD に送るようすから）。 */
    private static int gateCount(MinecraftServer server, FloorDef def, String gate) {
        ListTag gates = GardenService.state(server, def).getList("gates", 10);
        for (int i = 0; i < gates.size(); i++) {
            if (gate.equals(gates.getCompound(i).getString("id"))) {
                return gates.getCompound(i).getInt("count");
            }
        }
        return -1;
    }

    private static int total(MinecraftServer server, FloorDef def) {
        return GardenService.greatCount(server, def)[0];
    }

    private static int great(FloorDef def) {
        return def.features().garden().great().need();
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
        FakePlayer player = FakePlayerFactory.get(level, profile(name));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    /** 塔の世界の、決まった所に置いた自動テストの人（記憶の花は、塔の世界の17階の中でだけ咲く）。 */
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
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f17:" + name).getBytes(StandardCharsets.UTF_8));
        return new GameProfile(id, profileName);
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
