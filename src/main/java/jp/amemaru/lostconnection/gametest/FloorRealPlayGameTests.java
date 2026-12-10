package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.FloorBuild;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.FloorSealBlock;
import jp.amemaru.lostconnection.tower.FloorSealBlockEntity;
import jp.amemaru.lostconnection.tower.FloorThingBlockEntity;
import jp.amemaru.lostconnection.tower.TowerChestBlock;
import jp.amemaru.lostconnection.tower.TowerPillarBlock;
import jp.amemaru.lostconnection.tower.TowerPillarBlockEntity;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.TowerSwitchBlock;
import jp.amemaru.lostconnection.tower.altar.AltarBlocks;
import jp.amemaru.lostconnection.tower.forest.ForestBlocks;
import jp.amemaru.lostconnection.tower.forest.LostWoodsService;
import jp.amemaru.lostconnection.tower.forest.WaypointService;
import jp.amemaru.lostconnection.tower.iceforest.IceForestBlocks;
import jp.amemaru.lostconnection.tower.iceforest.LightMazeService;
import jp.amemaru.lostconnection.tower.iceforest.PassphraseService;
import jp.amemaru.lostconnection.tower.lake.BellService;
import jp.amemaru.lostconnection.tower.lake.LakeBlocks;
import jp.amemaru.lostconnection.tower.temple.TempleBlocks;
import jp.amemaru.lostconnection.tower.temple.TempleService;
import jp.amemaru.lostconnection.tower.village.VillageBlocks;
import jp.amemaru.lostconnection.tower.village.VillageService;
import jp.amemaru.lostconnection.tower.village.VillageStatueBlockEntity;
import jp.amemaru.lostconnection.tower.waterway.FloodgateService;
import jp.amemaru.lostconnection.tower.waterway.WaterwayBlocks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 11月24日：塔の階を本当に建てて、仕掛けを遊ぶ人と同じ道で触って確かめる（ご指示「4層の床を踏むギミックが反応しないです　別の階層も
 * しっかりと動作するのか確認してください」）。
 *
 * <p>前の自動テストとCIの写真は、仕掛けの処理（TowerService など）を直接呼んでいたので、ブロックからの呼ばれ方の間違い（4階の音の床は
 * stepOn で受けていて、薄い床では一度も呼ばれなかった）を見つけられなかった。ここでは：</p>
 * <ul>
 *   <li>階を、管理者のコマンドと同じ道（{@link FloorBuild#build}）で塔のディメンションに建てる</li>
 *   <li>階の定義のすべての仕掛けの場所に、正しいブロックと、正しい「どの階の何番目」があり、触れる面が空いているかを見る</li>
 *   <li>右クリックは、サーバーが右クリックの知らせを受けたときと同じ道（{@code ServerPlayerGameMode#useItemOn}：右クリックの
 *       イベント → ブロックの use）で、床を踏むのは体を動かして（{@code Entity#move} → ブロックの entityInside）確かめる</li>
 *   <li>階の課題をすべて触ってこなすと、封印のブロックが通れるようになる（当たり判定が空になる）</li>
 * </ul>
 * <p>次の階への円（人の位置を毎 tick 見る）は、仮の人（世界のプレイヤーの一覧にいない）では確かめられないので、CIの写真で見る。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FloorRealPlayGameTests {
    private static final String EMPTY = "empty3x3x3";

    private FloorRealPlayGameTests() {
    }

    // 階を建てる（大きい階は数秒かかる）ので、1階ずつ別の組で順に回す
    @GameTest(template = EMPTY, batch = "floor_real_1", timeoutTicks = 6000)
    public static void floor1RealPlay(GameTestHelper helper) {
        run(helper, 1);
    }

    @GameTest(template = EMPTY, batch = "floor_real_2", timeoutTicks = 6000)
    public static void floor2RealPlay(GameTestHelper helper) {
        run(helper, 2);
    }

    @GameTest(template = EMPTY, batch = "floor_real_3", timeoutTicks = 6000)
    public static void floor3RealPlay(GameTestHelper helper) {
        run(helper, 3);
    }

    @GameTest(template = EMPTY, batch = "floor_real_4", timeoutTicks = 6000)
    public static void floor4RealPlay(GameTestHelper helper) {
        run(helper, 4);
    }

    @GameTest(template = EMPTY, batch = "floor_real_5", timeoutTicks = 6000)
    public static void floor5RealPlay(GameTestHelper helper) {
        run(helper, 5);
    }

    // 11月25日：6階「凍結した村」（熱の炉で結晶をもらい、記憶の氷像のそばで待って溶かす）
    @GameTest(template = EMPTY, batch = "floor_real_6", timeoutTicks = 6000)
    public static void floor6RealPlay(GameTestHelper helper) {
        run(helper, 6);
    }

    // 11月25日：7階「氷の森林」（鏡を回して光を受け石へ。扉の前で合言葉）
    @GameTest(template = EMPTY, batch = "floor_real_7", timeoutTicks = 6000)
    public static void floor7RealPlay(GameTestHelper helper) {
        run(helper, 7);
    }

    // 11月25日：8階「沈黙の湖」（歌の碑で今日の順番を見て、鐘を鳴らす。祠の石板・最後の歌い手の氷像）
    @GameTest(template = EMPTY, batch = "floor_real_8", timeoutTicks = 6000)
    public static void floor8RealPlay(GameTestHelper helper) {
        run(helper, 8);
    }

    // 11月28日：9階「氷結した王城」（城じゅうの札の台から名前の札を取り、肖像画に戻す。最後に女王の名を呼び、書斎の書簡を取る）
    @GameTest(template = EMPTY, batch = "floor_real_9", timeoutTicks = 6000)
    public static void floor9RealPlay(GameTestHelper helper) {
        run(helper, 9);
    }

    // 11月30日：10階「忘却の玉座」（記憶の灯：扉の灯と、三つの灯の広場の組。温もりの灯の台。玉座の座。通信の装置は女王のあと）
    @GameTest(template = EMPTY, batch = "floor_real_10", timeoutTicks = 6000)
    public static void floor10RealPlay(GameTestHelper helper) {
        run(helper, 10);
    }

    // 11月30日：11階「灼熱の坑道」（選鉱場の分かれ道の台を右クリックで切り替え、荷車を砕石機へ届けると奥の門が開く。第一坑道の練習の線路）
    @GameTest(template = EMPTY, batch = "floor_real_11", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor11RealPlay(GameTestHelper helper) {
        run(helper, 11);
    }

    // 12月1日：12階「溶岩の工房」（双つの炉：ふいごと金床を拍に合わせて打ち、西と東の鍵で結びの炉の間の大扉が開く。練習の炉の物置）
    @GameTest(template = EMPTY, batch = "floor_real_12", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor12RealPlay(GameTestHelper helper) {
        run(helper, 12);
    }

    // 12月1日：13階「崩壊した研究都市」（記録の再構成：欠片を拾い、再構成台で3つの記録を再構成すると、記録庫の大扉が開く）
    @GameTest(template = EMPTY, batch = "floor_real_13", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor13RealPlay(GameTestHelper helper) {
        run(helper, 13);
    }

    // 12月1日：14階「封印された実験区画」（4つの封印：封印の環の四つの角の封印盤をほぼ同時に構えると、第一隔壁が開く）
    @GameTest(template = EMPTY, batch = "floor_real_14", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor14RealPlay(GameTestHelper helper) {
        run(helper, 14);
    }

    // 12月1日：15階「召喚装置の中枢」（結び門：帳をくぐって断ち切られ、門の結びの台のそばで結び直すと、結び目がともって門が開く）
    @GameTest(template = EMPTY, batch = "floor_real_15", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor15RealPlay(GameTestHelper helper) {
        run(helper, 15);
    }

    // 12月6日：16階「天空の回廊」（光の橋：灯の橋の台に立つと橋が架かり、天門の灯がともる。灯がそろうと、ギルドの鍵で天門の場面）
    @GameTest(template = EMPTY, batch = "floor_real_16", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor16RealPlay(GameTestHelper helper) {
        run(helper, 16);
    }

    // 12月6日：17階「記憶の庭園」（記憶の花：助け合いで花が咲き、そばの花の数でつぼみの門が開く。階じゅうの花で大つぼみの門）
    @GameTest(template = EMPTY, batch = "floor_real_17", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor17RealPlay(GameTestHelper helper) {
        run(helper, 17);
    }

    // 12月7日：18階「神域の神殿」（誓いの碑：4つの祠の欠片を碑にはめると、誓いの文が完成して至聖所の扉が開く。逆さの回廊・天秤の扉）
    @GameTest(template = EMPTY, batch = "floor_real_18", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor18RealPlay(GameTestHelper helper) {
        run(helper, 18);
    }

    // 12月7日：19階「リンク・コアの守護領域」（循環路の再接続：糸の泉で光の糸を受け取り、橋の上を運んで結節につなぐ。4本で封印の条件）
    @GameTest(template = EMPTY, batch = "floor_real_19", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor19RealPlay(GameTestHelper helper) {
        run(helper, 19);
    }

    /** 12月7日：20階「世界の中枢」（最終決戦の戦場。仕掛けの石・鳴らない鐘・12の環の灯台・奈落から戻る足場）。 */
    @GameTest(template = EMPTY, batch = "floor_real_20", timeoutTicks = REAL_TICKS_LARGE)
    public static void floor20RealPlay(GameTestHelper helper) {
        run(helper, 20);
    }

    /**
     * 11階から先の広い階を通しで遊ぶテストの時間（tick）。12月1日：14階が 6000 tick で時間切れ（防衛のできごとを始めたところで
     * 「Waiting」）になったので、11階から先は倍にした（時間内に終われば、長くはかからない）。
     */
    static final int REAL_TICKS_LARGE = 12000;

    /** 1つの階を建てて、すべての仕掛けを触る。 */
    private static void run(GameTestHelper helper, int floor) {
        // 11月25日：クライアントの確かめ（CIの写真を撮る世界）では行わない。写真の台本が同じ階を建てて仕掛けを解くので、ぶつかって
        // 失敗する（6階の記憶の氷像）。階を通しで遊ぶ確かめは、サーバーの自動テスト（build）で必ず行う
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] floor {} real play: client run skipped (checked in the server tests)", floor);
            helper.succeed();
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel tower = FloorDefs.towerLevel(server);
        check(helper, tower != null, "塔のディメンションがありません");
        FloorDef def = FloorDefs.byNumber(floor);
        check(helper, def != null, floor + "階の定義がありません");
        CommandSourceStack source = server.createCommandSourceStack().withLevel(tower).withSuppressedOutput();
        FakePlayer player = fake(tower, "real_f" + floor);
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        int[] builds = new int[1];
        long start = helper.getLevel().getGameTime();
        GameTestSequence seq = helper.startSequence()
                .thenExecute(() -> {
                    resetFloor(server, def, player, data);
                    // 自動テストのサーバーは tick が速く進むので、建てる順番が区画の読み込みを待ちきれないことがある（5階は広い）。
                    // 範囲の区画をその場で読み込んでから建て、待ちきれずに順番が落ちたら出し直す
                    BlockPos origin = def.origin();
                    for (int cx = origin.getX() >> 4; cx <= (origin.getX() + def.sizeX() - 1) >> 4; cx++) {
                        for (int cz = origin.getZ() >> 4; cz <= (origin.getZ() + def.sizeZ() - 1) >> 4; cz++) {
                            tower.getChunk(cx, cz);
                        }
                    }
                    builds[0] = FloorBuild.builds;
                    FloorBuild.build(source, floor);
                })
                .thenWaitUntil(() -> {
                    if (FloorBuild.builds == builds[0] && !FloorBuild.pending(floor)) {
                        FloorBuild.build(source, floor);
                    }
                    check(helper, FloorBuild.builds > builds[0], floor + "階が建ちません（" + (helper.getLevel().getGameTime() - start) + " tick）");
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    // 人が来たときと同じく、保存の状態に見えるものを合わせる（3階：水門と水。4階：崩れた壁画のパネル・扉）
                    if (floor == 3) {
                        FloodgateService.sync(server, def);
                    } else if (floor == 4) {
                        TempleService.reconcile(tower, def);
                    } else if (floor == 6) {
                        VillageService.reconcile(tower, def);
                    } else if (floor == 7) {
                        LightMazeService.reconcile(tower, def);
                    } else if (floor == 8) {
                        BellService.reconcile(tower, def);
                        VillageService.reconcile(tower, def);
                    } else if (floor == 9) {
                        jp.amemaru.lostconnection.tower.castle.LineageService.reconcile(tower, def);
                    } else if (floor == 10) {
                        jp.amemaru.lostconnection.tower.throne.MemoryLampService.reconcile(tower, def);
                    } else if (floor == 11) {
                        jp.amemaru.lostconnection.tower.mine.TrackService.reconcile(tower, def);
                    } else if (floor == 12) {
                        jp.amemaru.lostconnection.tower.forge.ForgeService.reconcile(tower, def);
                    } else if (floor == 13) {
                        jp.amemaru.lostconnection.tower.archive.ArchiveService.reconcile(tower, def);
                    } else if (floor == 14) {
                        jp.amemaru.lostconnection.tower.lab.BulkheadService.reconcile(tower, def);
                    } else if (floor == 15) {
                        jp.amemaru.lostconnection.tower.nexus.NexusService.reconcile(tower, def);
                    } else if (floor == 16) {
                        jp.amemaru.lostconnection.tower.sky.SkyService.reconcile(tower, def);
                    } else if (floor == 17) {
                        jp.amemaru.lostconnection.tower.garden.GardenService.reconcile(tower, def);
                    } else if (floor == 18) {
                        jp.amemaru.lostconnection.tower.sanctum.SanctumService.reconcile(tower, def);
                    } else if (floor == 19) {
                        jp.amemaru.lostconnection.tower.core.CoreService.reconcile(tower, def);
                    }
                    List<String> problems = structure(tower, def);
                    check(helper, problems.isEmpty(), floor + "階の仕掛けのブロックがおかしい（" + problems.size() + "）："
                            + String.join(" / ", problems.subList(0, Math.min(8, problems.size()))));
                    // 12月7日：20階（最終決戦の階）には、ボスの部屋も封印もない
                    if (def.bossRoom() != null) {
                        check(helper, !sealOpen(tower, def, player), floor + "階：まだ何もしていないのに、ボスの部屋の封印を通れます");
                    }
                })
                // 12月7日：ここで失敗したら、そこで止める（続けて同じ tick に宝箱の確かめが走ると、はじめの失敗のわけが上書きされる。
                // 20階の封印の確かめの失敗が「宝箱がありません」で隠れた）
                .thenIdle(1);
        chests(helper, seq, tower, def, player, data);
        waypoints(helper, seq, tower, def, player);
        if (floor == 1) {
            veldhornArena(helper, seq, tower, def);
        }
        if (def.features().route().active()) {
            // 11月30日：道中（1階・2階・3階・4階）
            routeOnFloor(helper, seq, tower, def);
            if (!def.features().route().defenses().isEmpty() || def.features().route().fragments() != null) {
                // 11月30日（4階から）：かけらと防衛のできごと
                fragmentsAndDefense(helper, seq, tower, def, player);
            }
            if (!def.features().route().alarms().isEmpty()) {
                // 11月30日（5階から）：警報の区画
                alarms(helper, seq, tower, def, player);
            }
            if (def.features().route().scatter() != null) {
                // 11月30日（6階から）：群れ長が倒れると、群れが散る
                scatter(helper, seq, tower, def);
            }
        }
        switch (floor) {
            case 1, 5 -> pillarsAndSwitches(helper, seq, tower, def, player, data);
            case 2 -> lostWoods(helper, seq, tower, def, player);
            case 3 -> floodgates(helper, seq, tower, def, player);
            case 4 -> temple(helper, seq, tower, def, player, data);
            case 6 -> village(helper, seq, tower, def, player);
            case 7 -> iceForest(helper, seq, tower, def, player);
            case 8 -> {
                lake(helper, seq, tower, def, player, data);
                village(helper, seq, tower, def, player);
            }
            case 9 -> castle(helper, seq, tower, def, player, data);
            case 10 -> throne(helper, seq, tower, def, player, data);
            case 11 -> mine(helper, seq, tower, def, player);
            case 12 -> forge(helper, seq, tower, def, player);
            case 13 -> archive(helper, seq, tower, def, player);
            case 14 -> lab(helper, seq, tower, def, player);
            case 15 -> nexus(helper, seq, tower, def, player);
            case 16 -> sky(helper, seq, tower, def, player);
            case 17 -> garden(helper, seq, tower, def, player);
            case 18 -> sanctum(helper, seq, tower, def, player);
            case 19 -> core(helper, seq, tower, def, player);
            case 20 -> finale(helper, seq, tower, def, player);
            default -> {
            }
        }
        // 12月7日：階の仕掛けの確かめで失敗したら、そこで止める。続けて同じ tick に最後の確かめが走ると、はじめの失敗のわけが
        // 「封印の条件がそろいません」で上書きされて見えなくなる（18階：はめる所が防衛の祭壇に横取りされていたのが隠れた）
        seq.thenIdle(1);
        seq.thenExecute(() -> {
            // 名のある魔物は倒したことにする（倒す道はほかのテストで見る）
            for (FloorDef.Guardian guardian : TowerService.namedGuardians(def)) {
                data.getStory().add(TowerService.guardianFlag(floor, guardian.id()));
            }
            check(helper, TowerService.pillarsComplete(player, floor), floor + "階：仕掛けをすべて触ってこなしたのに、封印の条件がそろいません");
            check(helper, sealOpen(tower, def, player), floor + "階：封印の条件がそろったのに、封印のブロックを通れません");
            resetFloor(server, def, player, data);
        }).thenSucceed();
    }

    // ---------------------------------------------------------------- 形：仕掛けのブロック

    /** 階の定義のすべての仕掛けの場所に、正しいブロックと「どの階の何番目」があるか。おかしいところの一覧。 */
    private static List<String> structure(ServerLevel tower, FloorDef def) {
        List<String> out = new ArrayList<>();
        int n = def.number();
        for (FloorDef.PillarDef pillar : def.pillars()) {
            BlockPos pos = def.world(pillar.pos());
            BlockState state = tower.getBlockState(pos);
            if (!(state.getBlock() instanceof TowerPillarBlock)) {
                out.add("石柱" + pillar.index() + "が " + name(state) + " " + local(pillar.pos()));
            } else if (!(tower.getBlockEntity(pos) instanceof TowerPillarBlockEntity be) || be.floor() != n || be.index() != pillar.index()) {
                out.add("石柱" + pillar.index() + "の階・番号が違う " + local(pillar.pos()));
            }
            exposed(out, tower, pos, "石柱" + pillar.index());
        }
        for (FloorDef.SwitchGroup group : def.extras().switches()) {
            for (int i = 0; i < group.stones().size(); i++) {
                thing(out, tower, def, group.stones().get(i), TowerSwitchBlock.class, i, group.id(), "仕掛け石 " + group.id() + "#" + i);
            }
        }
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            thing(out, tower, def, chest.pos(), TowerChestBlock.class, chest.index(), null, "宝箱#" + chest.index());
        }
        FloorFeatures fx = def.features();
        for (FloorFeatures.LostWoods woods : fx.lostWoods()) {
            thing(out, tower, def, woods.bell(), ForestBlocks.Bell.class, -1, woods.id(), "鐘 " + woods.id());
            for (int i = 0; i < woods.exits().size(); i++) {
                thing(out, tower, def, woods.exits().get(i).post(), ForestBlocks.KnotPost.class, i, woods.id(), "灯台 " + woods.id() + "#" + i);
            }
        }
        for (int i = 0; i < fx.waypoints().size(); i++) {
            thing(out, tower, def, fx.waypoints().get(i).pos(), ForestBlocks.Waypoint.class, i, null, "中継の灯#" + i);
        }
        if (fx.travelStone() != null) {
            thing(out, tower, def, fx.travelStone(), ForestBlocks.TravelStone.class, -1, null, "道しるべの石");
        }
        for (FloorFeatures.Floodgate gate : fx.floodgates()) {
            for (int i = 0; i < gate.valves().size(); i++) {
                thing(out, tower, def, gate.valves().get(i), WaterwayBlocks.Valve.class, i, gate.id(), "ハンドル " + gate.id() + "#" + i);
            }
        }
        for (FloorFeatures.Mural mural : fx.murals()) {
            for (int i = 0; i < mural.panels().size(); i++) {
                thing(out, tower, def, mural.panels().get(i).pos(), TempleBlocks.MuralPanel.class, i, mural.id(), "壁画 " + mural.id() + "#" + i);
            }
        }
        for (FloorFeatures.Song song : fx.songs()) {
            thing(out, tower, def, song.chime(), TempleBlocks.ChimeStone.class, -1, song.id(), "鈴の石 " + song.id());
            for (int i = 0; i < song.plates().size(); i++) {
                plate(out, tower, def, song.plates().get(i), i, "音の床 " + song.id() + "#" + i);
            }
        }
        for (FloorFeatures.Relic relic : fx.relics()) {
            // 4階は騎士団の遺品、8階は湖底の祠の石板（どちらも右クリックで受け取る）
            Block relicBlock = tower.getBlockState(def.world(relic.pos())).getBlock();
            Class<? extends Block> type = relicBlock instanceof LakeBlocks.Tablet ? LakeBlocks.Tablet.class
                    : relicBlock instanceof jp.amemaru.lostconnection.tower.castle.CastleBlocks.Letter
                    ? jp.amemaru.lostconnection.tower.castle.CastleBlocks.Letter.class
                    : relicBlock instanceof jp.amemaru.lostconnection.tower.throne.ThroneBlocks.NullRelay
                    ? jp.amemaru.lostconnection.tower.throne.ThroneBlocks.NullRelay.class
                    : relicBlock instanceof jp.amemaru.lostconnection.tower.lab.LabBlocks.RecordConsole
                    ? jp.amemaru.lostconnection.tower.lab.LabBlocks.RecordConsole.class
                    : relicBlock instanceof jp.amemaru.lostconnection.tower.nexus.NexusBlocks.SummonPedestal
                    ? jp.amemaru.lostconnection.tower.nexus.NexusBlocks.SummonPedestal.class
                    : relicBlock instanceof jp.amemaru.lostconnection.tower.nexus.NexusBlocks.ObservationPlate
                    ? jp.amemaru.lostconnection.tower.nexus.NexusBlocks.ObservationPlate.class
                    : relicBlock instanceof jp.amemaru.lostconnection.tower.garden.GardenBlocks.RecordStand
                    ? jp.amemaru.lostconnection.tower.garden.GardenBlocks.RecordStand.class : TempleBlocks.KnightRelic.class;
            thing(out, tower, def, relic.pos(), type, -1, relic.id(), "遺品 " + relic.id());
        }
        // 6階：熱の炉（右クリックで結晶をもらう）・記憶の氷像（どの記憶か）・オルドの結晶の台（乗れる）
        for (FloorFeatures.Hearth hearth : fx.hearths()) {
            thing(out, tower, def, hearth.pos(), VillageBlocks.Hearth.class, -1, "hearth:" + hearth.id(), "熱の炉 " + hearth.id());
        }
        for (FloorFeatures.MemoryStatue memory : fx.memoryStatues()) {
            BlockPos pos = def.world(memory.pos());
            BlockState state = tower.getBlockState(pos);
            if (!(state.getBlock() instanceof VillageBlocks.Statue)) {
                out.add("記憶の氷像 " + memory.id() + "が " + name(state) + " " + local(memory.pos()));
                continue;
            }
            if (!(tower.getBlockEntity(pos) instanceof VillageStatueBlockEntity statue) || !statue.isMemory()
                    || !memory.id().equals(statue.memory())) {
                out.add("記憶の氷像 " + memory.id() + "の中身（どの記憶か）が違う " + local(memory.pos()));
            }
            exposed(out, tower, pos, "記憶の氷像 " + memory.id());
        }
        for (BlockPos spot : fx.bossMarks("crystal_spots")) {
            BlockPos pos = def.world(spot);
            if (!tower.getBlockState(pos.below()).isFaceSturdy(tower, pos.below(), Direction.UP)
                    || !tower.getBlockState(pos).getCollisionShape(tower, pos).isEmpty()) {
                out.add("オルドの結晶の台 " + local(spot) + "の上がふさがっているか、下が固くない");
            }
        }
        // 7階：光の迷路（光の泉・鏡・受け石。鏡のはじめの向きは、階の定義のとおり）
        for (FloorFeatures.LightMaze maze : fx.lightMazes()) {
            thing(out, tower, def, maze.source(), IceForestBlocks.Spring.class, -1, maze.id(), "光の泉 " + maze.id());
            BlockState spring = tower.getBlockState(def.world(maze.source()));
            if (spring.getBlock() instanceof IceForestBlocks.Spring && spring.getValue(IceForestBlocks.FACING) != maze.direction()) {
                out.add("光の泉 " + maze.id() + "の向きが " + spring.getValue(IceForestBlocks.FACING) + "（定義は " + maze.direction() + "）");
            }
            thing(out, tower, def, maze.target(), IceForestBlocks.Target.class, -1, maze.id(), "受け石 " + maze.id());
            for (int i = 0; i < maze.mirrors().size(); i++) {
                FloorFeatures.Mirror mirror = maze.mirrors().get(i);
                thing(out, tower, def, mirror.pos(), IceForestBlocks.Mirror.class, i, maze.id(), "氷の鏡 " + maze.id() + "#" + i);
                BlockState state = tower.getBlockState(def.world(mirror.pos()));
                if (state.getBlock() instanceof IceForestBlocks.Mirror && state.getValue(IceForestBlocks.SLASH) != mirror.slash()) {
                    out.add("氷の鏡 " + maze.id() + "#" + i + "のはじめの向きが違う");
                }
            }
            if (maze.door() != null && tower.getBlockState(def.world(maze.door().min())).isAir()) {
                out.add(maze.name() + "の門が、はじめから開いている");
            }
        }
        // 9階：王家の系譜（肖像画・名前の札の台・手がかり・女王の肖像・書斎の留め金）。組の扉と隠し扉は、はじめは閉じている
        if (fx.lineage() != null) {
            FloorFeatures.Lineage lineage = fx.lineage();
            for (FloorFeatures.Portrait portrait : lineage.portraits()) {
                thing(out, tower, def, portrait.pos(), jp.amemaru.lostconnection.tower.castle.CastleBlocks.Portrait.class, -1,
                        "portrait:" + portrait.id(), "肖像画 " + portrait.id());
                BlockState state = tower.getBlockState(def.world(portrait.pos()));
                if (state.getBlock() instanceof jp.amemaru.lostconnection.tower.castle.CastleBlocks.Portrait
                        && state.getValue(jp.amemaru.lostconnection.tower.castle.CastleBlocks.RESTORED)) {
                    out.add("肖像画 " + portrait.id() + "が、はじめから名前が戻っている");
                }
            }
            for (FloorFeatures.NamePlate plate : lineage.plates()) {
                thing(out, tower, def, plate.pos(), jp.amemaru.lostconnection.tower.castle.CastleBlocks.PlateStand.class, -1,
                        "plate:" + plate.id(), "名前の札の台 " + plate.id());
            }
            for (FloorFeatures.LineageClue clue : lineage.clues()) {
                thing(out, tower, def, clue.pos(), jp.amemaru.lostconnection.tower.castle.CastleBlocks.Clue.class, -1,
                        "clue:" + clue.id(), "手がかり " + clue.id());
            }
            for (FloorFeatures.LineageGroup group : lineage.groups()) {
                if (group.door() != null && tower.getBlockState(def.world(group.door().min())).isAir()) {
                    out.add(group.name() + "の扉が、はじめから開いている");
                }
            }
            if (lineage.queen() != null) {
                thing(out, tower, def, lineage.queen().pos(), jp.amemaru.lostconnection.tower.castle.CastleBlocks.Portrait.class, -1,
                        "queen", "女王の肖像");
                thing(out, tower, def, lineage.queen().latch(), jp.amemaru.lostconnection.tower.castle.CastleBlocks.Latch.class, -1,
                        "latch", "書斎の留め金");
                if (tower.getBlockState(def.world(lineage.queen().door().min())).isAir()) {
                    out.add("女王の肖像の隠し扉が、はじめから開いている");
                }
            }
            // 11月30日：女王の抜け道の隠し戸（はじめは閉じている）と、内がわの留め金（組 passage・番号が戸）
            if (lineage.passage() != null) {
                for (int i = 0; i < lineage.passage().doors().size(); i++) {
                    FloorFeatures.PassageDoor door = lineage.passage().doors().get(i);
                    thing(out, tower, def, door.latch(), jp.amemaru.lostconnection.tower.castle.CastleBlocks.Latch.class, i,
                            "passage", "抜け道の留め金#" + i);
                    if (tower.getBlockState(def.world(door.door().min())).isAir()) {
                        out.add("女王の抜け道の隠し戸#" + i + "が、はじめから開いている");
                    }
                }
            }
        }
        // 10階：記憶の灯（番号・組 lamp）と、扉（はじめは閉じている）。温もりの灯の台（番号・組がどのボスの台か）。
        // 玉座の前の4つの記憶の灯（番号 100〜・組 arena）。玉座の座
        if (fx.memoryLamps() != null) {
            FloorFeatures.MemoryLamps lamps = fx.memoryLamps();
            for (int i = 0; i < lamps.lamps().size(); i++) {
                FloorFeatures.MemoryLamp lamp = lamps.lamps().get(i);
                thing(out, tower, def, lamp.pos(), jp.amemaru.lostconnection.tower.throne.ThroneBlocks.MemoryLamp.class, i, "lamp",
                        "記憶の灯 " + lamp.id());
                BlockState state = tower.getBlockState(def.world(lamp.pos()));
                if (state.getBlock() instanceof jp.amemaru.lostconnection.tower.throne.ThroneBlocks.MemoryLamp
                        && state.getValue(jp.amemaru.lostconnection.tower.throne.ThroneBlocks.LIT)) {
                    out.add("記憶の灯 " + lamp.id() + "が、はじめからともっている");
                }
                if (lamp.opens() != null && tower.getBlockState(def.world(lamp.opens().min())).isAir()) {
                    out.add(lamp.name() + "で開く扉が、はじめから開いている");
                }
            }
            for (FloorFeatures.LampGroup group : lamps.groups()) {
                if (group.opens() != null && tower.getBlockState(def.world(group.opens().min())).isAir()) {
                    out.add(group.name() + "が、はじめから開いている");
                }
            }
            for (int i = 0; i < lamps.braziers().size(); i++) {
                FloorFeatures.Brazier brazier = lamps.braziers().get(i);
                thing(out, tower, def, brazier.pos(), jp.amemaru.lostconnection.tower.throne.ThroneBlocks.WarmthBrazier.class, i,
                        brazier.owner(), "温もりの灯の台#" + i);
            }
            List<BlockPos> arena = fx.bossMarks("lamps");
            if (arena.size() != 4) {
                out.add("玉座の前の記憶の灯が " + arena.size() + " つ（4つのはず）");
            }
            for (int k = 0; k < arena.size(); k++) {
                thing(out, tower, def, arena.get(k), jp.amemaru.lostconnection.tower.throne.ThroneBlocks.MemoryLamp.class, 100 + k,
                        jp.amemaru.lostconnection.tower.throne.MemoryLampService.ARENA, "玉座の前の記憶の灯#" + k);
            }
            for (BlockPos seat : fx.bossMarks("seat")) {
                thing(out, tower, def, seat, jp.amemaru.lostconnection.tower.throne.ThroneBlocks.ThroneSeat.class, 0, "seat", "玉座の座");
            }
        }
        // 11階：線路の分かれ道（切り替えの台は番号0・組が分かれ道の名前。分かれ道にはレール）。線路で開く所は、はじめは閉じている
        if (fx.tracks() != null) {
            for (FloorFeatures.TrackLine line : fx.tracks().lines()) {
                for (FloorFeatures.TrackJunction j : line.junctions()) {
                    thing(out, tower, def, j.lever(), jp.amemaru.lostconnection.tower.mine.MineBlocks.TrackLever.class, 0, j.id(),
                            "切り替えの台 " + j.id());
                    BlockState rail = tower.getBlockState(def.world(j.rail()));
                    if (!(rail.getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock)) {
                        out.add("分かれ道 " + j.id() + "のレールが " + name(rail) + " " + local(j.rail()));
                    }
                }
                for (FloorFeatures.TrackSegment seg : line.segments()) {
                    BlockPos first = BlockPos.containing(seg.points().get(0).x, seg.points().get(0).y, seg.points().get(0).z);
                    if (!(tower.getBlockState(def.world(first)).getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock)) {
                        out.add("線路 " + line.id() + " の道すじ " + seg.id() + " の始まりにレールがありません " + local(first));
                    }
                }
                if (line.opens() != null && tower.getBlockState(def.world(line.opens().min())).isAir()) {
                    out.add(line.name() + "で開く所が、はじめから開いている " + local(line.opens().min()));
                }
            }
        }
        // 12階：双つの炉のふいごと金床（番号は炉の順・組は炉の名前）。炉の戸と門は、はじめは閉じている。大金床の間のタンクと弁
        if (fx.forge() != null) {
            List<FloorFeatures.Furnace> furnaces = fx.forge().furnaces();
            for (int i = 0; i < furnaces.size(); i++) {
                FloorFeatures.Furnace furnace = furnaces.get(i);
                thing(out, tower, def, furnace.bellows(), jp.amemaru.lostconnection.tower.forge.ForgeBlocks.Bellows.class, i, furnace.id(),
                        furnace.name() + "のふいご");
                thing(out, tower, def, furnace.anvil(), jp.amemaru.lostconnection.tower.forge.ForgeBlocks.Anvil.class, i, furnace.id(),
                        furnace.name() + "の金床");
                if (furnace.door() != null && tower.getBlockState(def.world(furnace.door().min())).isAir()) {
                    out.add(furnace.name() + "の戸が、はじめから開いている " + local(furnace.door().min()));
                }
            }
            for (FloorFeatures.ForgeGate gate : fx.forge().gates()) {
                if (tower.getBlockState(def.world(gate.door().min())).isAir()) {
                    out.add(gate.name() + "が、はじめから開いている " + local(gate.door().min()));
                }
            }
            for (BlockPos tank : fx.bossMarks("tanks")) {
                if (!(tower.getBlockState(def.world(tank)).getBlock() instanceof jp.amemaru.lostconnection.tower.forge.ForgeBlocks.CoolantTank)) {
                    out.add("冷却材のタンクが " + name(tower.getBlockState(def.world(tank))) + " " + local(tank));
                }
            }
            for (BlockPos valve : fx.bossMarks("valves")) {
                if (!(tower.getBlockState(def.world(valve)).getBlock() instanceof jp.amemaru.lostconnection.tower.forge.ForgeBlocks.CoolantValve)) {
                    out.add("冷却の弁が " + name(tower.getBlockState(def.world(valve))) + " " + local(valve));
                }
            }
        }
        // 13階：記録の欠片（番号は記録の中の順・組は記録の名前）と再構成台（組 terminal）。欠片ははじめは光っていて、記録庫の大扉は閉じている
        if (fx.archive() != null) {
            for (FloorFeatures.ArchiveRecord record : fx.archive().records()) {
                for (int i = 0; i < record.fragments().size(); i++) {
                    BlockPos local = record.fragments().get(i);
                    thing(out, tower, def, local, jp.amemaru.lostconnection.tower.archive.ArchiveBlocks.Fragment.class, i, record.id(),
                            record.name() + "の欠片#" + i);
                    BlockState state = tower.getBlockState(def.world(local));
                    if (state.hasProperty(jp.amemaru.lostconnection.tower.archive.ArchiveBlocks.LIT)
                            && !state.getValue(jp.amemaru.lostconnection.tower.archive.ArchiveBlocks.LIT)) {
                        out.add(record.name() + "の欠片#" + i + "が、はじめから消えている " + local(local));
                    }
                }
            }
            thing(out, tower, def, fx.archive().terminal(), jp.amemaru.lostconnection.tower.archive.ArchiveBlocks.Terminal.class, 0, "terminal",
                    "再構成台");
            for (FloorFeatures.ArchiveGate gate : fx.archive().gates()) {
                if (tower.getBlockState(def.world(gate.door().min())).isAir()) {
                    out.add(gate.name() + "が、はじめから開いている " + local(gate.door().min()));
                }
            }
        }
        // 14階：封印盤（番号は並びの順・組は封印盤のID）。はじめは静か（mode 0）で、第一隔壁は閉じている。同期実験場の4つの封印盤
        // （組 rite・番号は東西南北の順）
        if (fx.bulkhead() != null) {
            for (int i = 0; i < fx.bulkhead().consoles().size(); i++) {
                FloorFeatures.BulkheadConsole console = fx.bulkhead().consoles().get(i);
                thing(out, tower, def, console.pos(), jp.amemaru.lostconnection.tower.lab.LabBlocks.Console.class, i, console.id(), console.name());
                BlockState state = tower.getBlockState(def.world(console.pos()));
                if (state.hasProperty(jp.amemaru.lostconnection.tower.lab.LabBlocks.MODE)
                        && state.getValue(jp.amemaru.lostconnection.tower.lab.LabBlocks.MODE) != jp.amemaru.lostconnection.tower.lab.LabBlocks.IDLE) {
                    out.add(console.name() + "が、はじめから静かでない " + local(console.pos()));
                }
            }
            if (tower.getBlockState(def.world(fx.bulkhead().gate().min())).isAir()) {
                out.add(fx.bulkhead().name() + "が、はじめから開いている " + local(fx.bulkhead().gate().min()));
            }
            List<BlockPos> rite = fx.bossMarks("consoles");
            for (int i = 0; i < rite.size(); i++) {
                thing(out, tower, def, rite.get(i), jp.amemaru.lostconnection.tower.lab.LabBlocks.Console.class, i, "rite", "実験場の封印盤#" + i);
            }
        }
        // 15階：結びの台（組は門のID・番号は台の順）。門と、観測所の白い岩壁と扉は閉じている。石板のくぼみ（組 recess）は暗い
        if (fx.nexus() != null) {
            for (FloorFeatures.KnotGate gate : fx.nexus().gates()) {
                for (int i = 0; i < gate.pedestals().size(); i++) {
                    thing(out, tower, def, gate.pedestals().get(i), jp.amemaru.lostconnection.tower.nexus.NexusBlocks.KnotPedestal.class, i,
                            gate.id(), gate.name() + "の結びの台#" + i);
                }
                if (tower.getBlockState(def.world(gate.door().min())).isAir()) {
                    out.add(gate.name() + "が、はじめから開いている " + local(gate.door().min()));
                }
            }
            FloorFeatures.Observatory obs = fx.nexus().observatory();
            if (obs != null) {
                if (tower.getBlockState(def.world(obs.reveal().min())).isAir()) {
                    out.add("観測所の白い岩壁が、はじめから崩れている " + local(obs.reveal().min()));
                }
                if (tower.getBlockState(def.world(obs.door().min())).isAir()) {
                    out.add("観測所の扉が、はじめから開いている " + local(obs.door().min()));
                }
                thing(out, tower, def, obs.recess(), jp.amemaru.lostconnection.tower.nexus.NexusBlocks.Recess.class, 0, "recess", "石板のくぼみ");
                BlockState recess = tower.getBlockState(def.world(obs.recess()));
                if (recess.hasProperty(jp.amemaru.lostconnection.tower.nexus.NexusBlocks.MODE)
                        && recess.getValue(jp.amemaru.lostconnection.tower.nexus.NexusBlocks.MODE) != jp.amemaru.lostconnection.tower.nexus.NexusBlocks.SEALED) {
                    out.add("石板のくぼみが、はじめから光っている " + local(obs.recess()));
                }
            }
        }
        // 16階：光の橋の台（組は橋のID・番号は台 a が 0、台 b が 1）。橋の床は、はじめは架かっていない。天門の枠の灯は消えていて
        // （方解石）、天門は閉じ、鍵穴は冷たい（mode 0）
        if (fx.sky() != null) {
            for (FloorFeatures.LightBridge bridge : fx.sky().bridges()) {
                thing(out, tower, def, bridge.a(), jp.amemaru.lostconnection.tower.sky.SkyBlocks.BridgePedestal.class, 0, bridge.id(),
                        bridge.name() + "の台a");
                thing(out, tower, def, bridge.b(), jp.amemaru.lostconnection.tower.sky.SkyBlocks.BridgePedestal.class, 1, bridge.id(),
                        bridge.name() + "の台b");
                for (FloorFeatures.Door box : bridge.deck()) {
                    if (!tower.getBlockState(def.world(box.min())).isAir()) {
                        out.add(bridge.name() + "の床が、はじめから架かっている " + local(box.min()));
                    }
                }
                if (bridge.lamp() != null && !tower.getBlockState(def.world(bridge.lamp())).is(net.minecraft.world.level.block.Blocks.CALCITE)) {
                    out.add(bridge.name() + "の天門の灯が、はじめからともっている " + local(bridge.lamp()));
                }
            }
            FloorFeatures.HeavenGate gate = fx.sky().gate();
            if (gate != null) {
                if (tower.getBlockState(def.world(gate.door().min())).isAir()) {
                    out.add("天門が、はじめから開いている " + local(gate.door().min()));
                }
                thing(out, tower, def, gate.keyhole(), jp.amemaru.lostconnection.tower.sky.SkyBlocks.Keyhole.class, 0, "keyhole", "天門の鍵穴");
                BlockState keyhole = tower.getBlockState(def.world(gate.keyhole()));
                if (keyhole.hasProperty(jp.amemaru.lostconnection.tower.sky.SkyBlocks.MODE)
                        && keyhole.getValue(jp.amemaru.lostconnection.tower.sky.SkyBlocks.MODE) != jp.amemaru.lostconnection.tower.sky.SkyBlocks.DARK) {
                    out.add("天門の鍵穴が、はじめから光っている " + local(gate.keyhole()));
                }
            }
        }
        // 17階：つぼみの門の水盤（組は門のID・番号0）は開いていない。門の扉は閉じている。記憶の花（番号は花の順・組は種類）。
        // ボスの円庭の守りの花は、刈られていない
        if (fx.garden() != null) {
            for (FloorFeatures.BudGate gate : fx.garden().gates()) {
                if (gate.basin() != null) {
                    thing(out, tower, def, gate.basin(), jp.amemaru.lostconnection.tower.garden.GardenBlocks.Basin.class, 0, gate.id(),
                            gate.name() + "の水盤");
                    BlockState basin = tower.getBlockState(def.world(gate.basin()));
                    if (basin.hasProperty(jp.amemaru.lostconnection.tower.garden.GardenBlocks.OPEN)
                            && basin.getValue(jp.amemaru.lostconnection.tower.garden.GardenBlocks.OPEN)) {
                        out.add(gate.name() + "の水盤が、はじめから光っている " + local(gate.basin()));
                    }
                }
                if (tower.getBlockState(def.world(gate.door().min())).isAir()) {
                    out.add(gate.name() + "が、はじめから開いている " + local(gate.door().min()));
                }
            }
            List<FloorFeatures.MemoryFlower> memories = fx.garden().flowers();
            for (int i = 0; i < memories.size(); i++) {
                thing(out, tower, def, memories.get(i).pos(), jp.amemaru.lostconnection.tower.garden.GardenBlocks.MemoryFlower.class, i,
                        memories.get(i).kind(), "記憶の花#" + i);
            }
            for (BlockPos guard : fx.bossMarks(jp.amemaru.lostconnection.enemy.boss.Hanamori.FLOWERS)) {
                BlockState state = tower.getBlockState(def.world(guard));
                if (!(state.getBlock() instanceof jp.amemaru.lostconnection.tower.garden.GardenBlocks.GuardFlower)) {
                    out.add("守りの花が " + name(state) + " " + local(guard));
                } else if (state.getValue(jp.amemaru.lostconnection.tower.garden.GardenBlocks.CUT)) {
                    out.add("守りの花が、はじめから刈られている " + local(guard));
                }
            }
        }
        // 18階：誓いの碑の、欠片をはめる所（番号は欠片の順・組は欠片）は空いていて、欠片の祠（同じ）は光っている。至聖所の扉と天秤の扉は
        // 閉じている。天秤の紋（床・天井）と、天秤の皿（床・天井）がある
        if (fx.sanctum() != null) {
            FloorFeatures.Sanctum sanctum = fx.sanctum();
            for (int i = 0; i < sanctum.phrases().size(); i++) {
                FloorFeatures.OathPhrase phrase = sanctum.phrases().get(i);
                thing(out, tower, def, phrase.slot(), jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.OathSlot.class, i, phrase.id(), "欠片をはめる所 " + phrase.id());
                BlockState slot = tower.getBlockState(def.world(phrase.slot()));
                if (slot.hasProperty(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.FILLED) && slot.getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.FILLED)) {
                    out.add("欠片をはめる所 " + phrase.id() + "が、はじめからうまっている");
                }
                thing(out, tower, def, phrase.shrine(), jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.OathShrine.class, i, phrase.id(), "欠片の祠 " + phrase.id());
                BlockState shrine = tower.getBlockState(def.world(phrase.shrine()));
                if (shrine.hasProperty(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.LIT) && !shrine.getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.LIT)) {
                    out.add("欠片の祠 " + phrase.id() + "が、はじめから消えている");
                }
            }
            if (sanctum.door() != null && tower.getBlockState(def.world(sanctum.door().min())).isAir()) {
                out.add("至聖所の扉が、はじめから開いている " + local(sanctum.door().min()));
            }
            for (FloorFeatures.Balance balance : sanctum.balances()) {
                if (tower.getBlockState(def.world(balance.door().min())).isAir()) {
                    out.add(balance.name() + "が、はじめから開いている " + local(balance.door().min()));
                }
                glyph(out, tower, def, balance.floor(), jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.BalancePlate.class, false, balance.name() + "の床の皿");
                glyph(out, tower, def, balance.ceiling(), jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.BalancePlate.class, true, balance.name() + "の天井の皿");
            }
            for (BlockPos g : sanctum.gravity().floorGlyphs()) {
                glyph(out, tower, def, g, jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.GravityGlyph.class, false, "床の天秤の紋");
            }
            for (BlockPos g : sanctum.gravity().ceilingGlyphs()) {
                glyph(out, tower, def, g, jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.GravityGlyph.class, true, "天井の天秤の紋");
            }
        }
        // 19階：糸の泉（番号は循環路の順・組は循環路）は光っていて、結節（同じ）は暗い。中枢の扉と門の結界は閉じている。
        // 鳴らない鐘（組 silence）が4つ
        if (fx.core() != null) {
            FloorFeatures.Core core = fx.core();
            for (int i = 0; i < core.circuits().size(); i++) {
                FloorFeatures.Circuit c = core.circuits().get(i);
                thing(out, tower, def, c.well(), jp.amemaru.lostconnection.tower.core.CoreBlocks.ThreadWell.class, i, c.id(), "糸の泉 " + c.id());
                thing(out, tower, def, c.node(), jp.amemaru.lostconnection.tower.core.CoreBlocks.ThreadNode.class, i, c.id(), "結節 " + c.id());
                BlockState well = tower.getBlockState(def.world(c.well()));
                if (well.hasProperty(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT) && !well.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT)) {
                    out.add("糸の泉 " + c.id() + "が、はじめから消えている");
                }
                BlockState node = tower.getBlockState(def.world(c.node()));
                if (node.hasProperty(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT) && node.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT)) {
                    out.add("結節 " + c.id() + "が、はじめから光っている");
                }
                if (c.studs().isEmpty()) {
                    out.add("循環路 " + c.id() + "に導管がない");
                } else {
                    BlockState stud = tower.getBlockState(def.world(c.studs().get(0)));
                    if (!(stud.getBlock() instanceof jp.amemaru.lostconnection.tower.core.CoreBlocks.Conduit)) {
                        out.add("循環路 " + c.id() + "の導管が " + name(stud) + " " + local(c.studs().get(0)));
                    }
                }
            }
            if (core.door() != null && tower.getBlockState(def.world(core.door().min())).isAir()) {
                out.add("中枢の扉が、はじめから開いている " + local(core.door().min()));
            }
            for (int k = 0; k < core.gates().size(); k++) {
                FloorFeatures.Gate gate = core.gates().get(k);
                if (gate.seal() == null) {
                    out.add(gate.name() + "に結界がない");
                    continue;
                }
                BlockState seal = tower.getBlockState(def.world(gate.seal().min()));
                if (!(seal.getBlock() instanceof jp.amemaru.lostconnection.tower.core.CoreBlocks.GateSeal)) {
                    out.add(gate.name() + "の結界が " + name(seal) + " " + local(gate.seal().min()));
                } else if (seal.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.GATE) != k
                        || seal.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.OPEN)) {
                    out.add(gate.name() + "の結界の門の番号か、開き方がおかしい " + local(gate.seal().min()));
                }
            }
            List<BlockPos> bells = fx.bossMarks("bells");
            if (bells.size() != 4) {
                out.add("鳴らない鐘が " + bells.size() + " つ（4つのはず）");
            }
            for (int i = 0; i < bells.size(); i++) {
                thing(out, tower, def, bells.get(i), jp.amemaru.lostconnection.tower.core.CoreBlocks.SilentBell.class, i, "silence", "鳴らない鐘#" + i);
            }
        }
        // 12月7日（20階）：静寂の環の鳴らない鐘（組・番号）と、12の環の灯台（コネリアの灯台だけ灯っている）
        if (fx.finale() != null) {
            List<BlockPos> bells = fx.bossMarks("bells");
            if (bells.size() != 4) {
                out.add("静寂の環の鳴らない鐘が " + bells.size() + " つ（4つのはず）");
            }
            for (int i = 0; i < bells.size(); i++) {
                thing(out, tower, def, bells.get(i), jp.amemaru.lostconnection.tower.core.CoreBlocks.SilentBell.class, i, "silence", "鳴らない鐘#" + i);
            }
            for (FloorFeatures.Beacon beacon : fx.finale().beacons()) {
                BlockState lamp = tower.getBlockState(def.world(beacon.pos()));
                if (!(lamp.getBlock() instanceof jp.amemaru.lostconnection.tower.core.CoreBlocks.Conduit)) {
                    out.add("環の灯台 " + beacon.name() + " の灯が " + name(lamp) + " " + local(beacon.pos()));
                } else if (lamp.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT) != beacon.lit()) {
                    out.add("環の灯台 " + beacon.name() + " の灯り方が違う " + local(beacon.pos()));
                }
            }
        }
        // 8階：歌の碑と鐘（組・番号）。開く所は閉じていて、浮かぶ所はまだない。湖心の鳴り石（組 arena）
        for (FloorFeatures.BellGroup group : fx.bells()) {
            thing(out, tower, def, group.stele(), LakeBlocks.Stele.class, -1, group.id(), "歌の碑 " + group.id());
            for (int i = 0; i < group.bells().size(); i++) {
                thing(out, tower, def, group.bells().get(i).pos(), LakeBlocks.Bell.class, i, group.id(), "鐘 " + group.id() + "#" + i);
                BlockState bell = tower.getBlockState(def.world(group.bells().get(i).pos()));
                if (bell.getBlock() instanceof LakeBlocks.Bell && bell.getValue(LakeBlocks.LIT)) {
                    out.add("鐘 " + group.id() + "#" + i + "が、はじめから灯っている");
                }
            }
            for (FloorFeatures.Door door : group.opens()) {
                if (tower.getBlockState(def.world(door.min())).isAir()) {
                    out.add(group.name() + "で開く所が、はじめから開いている " + local(door.min()));
                }
            }
            for (FloorFeatures.Door raise : group.raises()) {
                if (!tower.getBlockState(def.world(raise.min())).isAir()) {
                    out.add(group.name() + "で浮かぶ所が、はじめから浮かんでいる " + local(raise.min()));
                }
            }
        }
        List<BlockPos> arenaBells = fx.bossMarks("arena_bells");
        for (int i = 0; i < arenaBells.size(); i++) {
            thing(out, tower, def, arenaBells.get(i), LakeBlocks.Bell.class, i, BellService.ARENA, "湖心の鳴り石#" + i);
        }
        List<BlockPos> bossPlates = fx.bossMarks("sound_plates");
        for (int i = 0; i < bossPlates.size(); i++) {
            plate(out, tower, def, bossPlates.get(i), i, "ボスの音の床#" + i);
        }
        for (BlockPos dais : fx.bossMarks("binding_daises")) {
            BlockPos pos = def.world(dais);
            BlockState state = tower.getBlockState(pos);
            if (!(state.getBlock() instanceof AltarBlocks.BindingDais)) {
                out.add("結び台が " + name(state) + " " + local(dais));
            } else if (!tower.getBlockState(pos.above()).getCollisionShape(tower, pos.above()).isEmpty()) {
                out.add("結び台の上がふさがっている " + local(dais));
            }
        }
        if (def.bossRoom() != null) {
            BlockPos seal = def.world(def.bossRoom().sealMin());
            BlockState state = tower.getBlockState(seal);
            if (!(state.getBlock() instanceof FloorSealBlock)) {
                out.add("封印が " + name(state));
            } else if (!(tower.getBlockEntity(seal) instanceof FloorSealBlockEntity be) || be.floor() != n) {
                out.add("封印の階が違う");
            }
        }
        return out;
    }

    /** 18階：天秤の紋・天秤の皿（床か天井か）。床のものは下が固く、天井のものは上が固い。 */
    private static void glyph(List<String> out, ServerLevel tower, FloorDef def, BlockPos local, Class<? extends Block> type, boolean ceiling,
                              String what) {
        BlockPos pos = def.world(local);
        BlockState state = tower.getBlockState(pos);
        if (!type.isInstance(state.getBlock())) {
            out.add(what + "が " + name(state) + " " + local(local));
            return;
        }
        if (state.getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.CEILING) != ceiling) {
            out.add(what + "の向き（床・天井）が違う " + local(local));
        }
        BlockPos base = ceiling ? pos.above() : pos.below();
        if (!tower.getBlockState(base).isFaceSturdy(tower, base, ceiling ? Direction.DOWN : Direction.UP)) {
            out.add(what + "の" + (ceiling ? "上" : "下") + "が固くない " + local(local));
        }
    }

    /** 右クリックで触る仕掛け：ブロック・階・番号（-1 は見ない）・組（null は見ない）・触れる面。 */
    private static void thing(List<String> out, ServerLevel tower, FloorDef def, BlockPos local, Class<? extends Block> type, int index,
                              String group, String what) {
        BlockPos pos = def.world(local);
        BlockState state = tower.getBlockState(pos);
        if (!type.isInstance(state.getBlock())) {
            out.add(what + "が " + name(state) + " " + local(local));
            return;
        }
        BlockEntity be = tower.getBlockEntity(pos);
        if (!(be instanceof FloorThingBlockEntity thing)) {
            out.add(what + "に中身（階・番号）がない " + local(local));
            return;
        }
        if (thing.floor() != def.number() || index >= 0 && thing.index() != index || group != null && !group.equals(thing.group())) {
            out.add(what + "の中身が違う（" + thing.floor() + "階・" + thing.index() + "・" + thing.group() + "） " + local(local));
        }
        exposed(out, tower, pos, what);
    }

    /** 音の床：ブロックと音（番号と同じ）・下が固く、上が空いていて乗れる。 */
    private static void plate(List<String> out, ServerLevel tower, FloorDef def, BlockPos local, int note, String what) {
        BlockPos pos = def.world(local);
        BlockState state = tower.getBlockState(pos);
        if (!(state.getBlock() instanceof TempleBlocks.SoundPlate)) {
            out.add(what + "が " + name(state) + " " + local(local));
            return;
        }
        if (state.getValue(TempleBlocks.NOTE) != note) {
            out.add(what + "の音が " + state.getValue(TempleBlocks.NOTE));
        }
        if (!tower.getBlockState(pos.below()).isFaceSturdy(tower, pos.below(), Direction.UP)) {
            out.add(what + "の下が固くない " + local(local));
        }
        if (!tower.getBlockState(pos.above()).getCollisionShape(tower, pos.above()).isEmpty()) {
            out.add(what + "の上がふさがっている " + local(local));
        }
    }

    /** 右クリックできるように、まわりの6面のどれかが空いているか（壁に埋まっていないか）。 */
    private static void exposed(List<String> out, ServerLevel tower, BlockPos pos, String what) {
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (tower.getBlockState(n).getCollisionShape(tower, n).isEmpty()) {
                return;
            }
        }
        out.add(what + "がまわりをふさがれて触れない");
    }

    // ---------------------------------------------------------------- どの階にもあるもの

    /** 宝箱：守り手のいない宝箱は開く。守り手のいる宝箱は、倒すまで開かない（倒したことにすると開く）。 */
    private static void chests(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player, PlayerData data) {
        seq.thenExecute(() -> {
            int n = def.number();
            FloorDef.ChestDef free = null;
            FloorDef.ChestDef guarded = null;
            for (FloorDef.ChestDef chest : def.extras().chests()) {
                if (chest.guardian().isEmpty() && free == null) {
                    free = chest;
                } else if (!chest.guardian().isEmpty() && guarded == null) {
                    guarded = chest;
                }
            }
            check(helper, free != null, n + "階に、守り手のいない宝箱がありません");
            int before = data.getStory().chestCount(n);
            use(helper, tower, player, def.world(free.pos()), "宝箱#" + free.index());
            check(helper, data.getStory().chestCount(n) == before + 1, n + "階：宝箱#" + free.index() + "を右クリックしても開きません");
            if (guarded != null) {
                ResourceLocation flag = TowerService.guardianFlag(n, guarded.guardian());
                data.getStory().remove(flag);
                use(helper, tower, player, def.world(guarded.pos()), "宝箱#" + guarded.index());
                check(helper, data.getStory().chestCount(n) == before + 1, n + "階：守り手を倒していないのに、宝箱#" + guarded.index() + "が開きました");
                data.getStory().add(flag);
                use(helper, tower, player, def.world(guarded.pos()), "宝箱#" + guarded.index());
                check(helper, data.getStory().chestCount(n) == before + 2, n + "階：守り手を倒したのに、宝箱#" + guarded.index() + "が開きません");
                data.getStory().remove(flag);
            }
        });
    }

    /** 中継の灯：触るとともる。道しるべの石は、サーバーで動く（右クリックが通る）。 */
    private static void waypoints(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        List<FloorFeatures.Waypoint> points = def.features().waypoints();
        if (points.isEmpty()) {
            return;
        }
        seq.thenExecute(() -> {
            WaypointService.Data data = WaypointService.Data.get(tower.getServer());
            for (int i = 0; i < points.size(); i++) {
                use(helper, tower, player, def.world(points.get(i).pos()), "中継の灯#" + i);
                check(helper, data.has(player.getUUID(), def.number(), i), def.number() + "階：中継の灯#" + i + "を右クリックしても、ともりません");
            }
            if (def.features().travelStone() != null) {
                use(helper, tower, player, def.world(def.features().travelStone()), "道しるべの石");
            }
        });
    }

    // ---------------------------------------------------------------- 1階・5階：石柱と仕掛け石

    private static void pillarsAndSwitches(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player,
                                           PlayerData data) {
        int n = def.number();
        seq.thenExecute(() -> {
            for (FloorDef.PillarDef pillar : def.pillars()) {
                // 起動する前の課題（守り手・光のかけら）は終えたことにする（課題の道はほかのテストで見る）
                data.getStory().wakePillar(n, pillar.index());
                use(helper, tower, player, def.world(pillar.pos()), "石柱" + pillar.index());
                check(helper, (data.getStory().pillars(n) & (1 << pillar.index())) != 0,
                        n + "階：石柱" + (pillar.index() + 1) + "を右クリックしても、起動しません");
            }
            for (FloorDef.SwitchGroup group : def.extras().switches()) {
                for (int i = 0; i < group.stones().size(); i++) {
                    use(helper, tower, player, def.world(group.stones().get(i)), "仕掛け石 " + group.id() + "#" + i);
                }
                long now = tower.getServer().overworld().getGameTime();
                check(helper, TowerService.runtime(n) != null && TowerService.runtime(n).gates().isOpen(group.id(), now),
                        n + "階：仕掛け石（" + group.id() + "）をすべて押しても、門がひらきません");
            }
        });
    }

    // ---------------------------------------------------------------- 2階：迷いの森

    private static void lostWoods(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        seq.thenExecute(() -> {
            MinecraftServer server = tower.getServer();
            Item lantern = ModItems.MANIFEST.get("knot_lantern").get();
            for (FloorFeatures.LostWoods woods : def.features().lostWoods()) {
                use(helper, tower, player, def.world(woods.bell()), "鐘 " + woods.id());
                FloorFeatures.Exit wrong = null;
                FloorFeatures.Exit correct = woods.correctExit();
                for (FloorFeatures.Exit exit : woods.exits()) {
                    if (!exit.correct()) {
                        wrong = exit;
                    }
                }
                check(helper, correct != null, woods.id() + "：正しい出口がありません");
                player.getInventory().add(new ItemStack(lantern, 2));
                if (wrong != null) {
                    use(helper, tower, player, def.world(wrong.post()), "まちがった灯台 " + woods.id());
                    check(helper, !LostWoodsService.isTied(server, def.number(), woods.id()), woods.id() + "：まちがった出口で、区画がつながりました");
                }
                use(helper, tower, player, def.world(correct.post()), "正しい灯台 " + woods.id());
                check(helper, LostWoodsService.isTied(server, def.number(), woods.id()),
                        woods.id() + "：正しい出口の灯台を右クリックしても、区画がつながりません");
            }
            player.getInventory().clearContent();
        });
    }

    // ---------------------------------------------------------------- 3階：水門

    private static void floodgates(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        seq.thenExecute(() -> {
            MinecraftServer server = tower.getServer();
            List<FloorFeatures.Floodgate> left = new ArrayList<>();
            for (FloorFeatures.Floodgate gate : def.features().floodgates()) {
                // 11月30日：ひとりで回せる水門は、あとで別に確かめる
                if (gate.sealed()) {
                    left.add(gate);
                }
            }
            // 先の水門（after）が開いてから開く順に回す
            for (int guard = 0; !left.isEmpty() && guard < 16; guard++) {
                for (java.util.Iterator<FloorFeatures.Floodgate> it = left.iterator(); it.hasNext(); ) {
                    FloorFeatures.Floodgate gate = it.next();
                    if (!gate.after().isEmpty() && !FloodgateService.isOpen(server, def.number(), gate.after())) {
                        continue;
                    }
                    check(helper, gate.valves().size() == 2, gate.id() + "：ハンドルが2つではありません");
                    use(helper, tower, player, def.world(gate.valves().get(0)), "ハンドル " + gate.id() + "#0");
                    check(helper, !FloodgateService.isOpen(server, def.number(), gate.id()), gate.id() + "：ハンドル1つで水門が開きました");
                    use(helper, tower, player, def.world(gate.valves().get(1)), "ハンドル " + gate.id() + "#1");
                    check(helper, FloodgateService.isOpen(server, def.number(), gate.id()),
                            gate.id() + "：2つのハンドルを続けて回しても、水門が開きません");
                    it.remove();
                }
            }
            check(helper, left.isEmpty(), "開けられない水門があります（先の水門の指定）：" + left.size());
            // 11月30日：ひとりで回せる水門は、ハンドル1つで開き、閉じると水が戻る
            for (FloorFeatures.Floodgate gate : def.features().floodgates()) {
                if (!gate.single()) {
                    continue;
                }
                use(helper, tower, player, def.world(gate.valves().get(0)), "ハンドル " + gate.id() + "#0");
                check(helper, FloodgateService.isOpen(server, def.number(), gate.id()), gate.id() + "：ひとりで回せる水門が、ハンドル1つで開きません");
                check(helper, gate.floods().isEmpty() || FloodgateService.Data.get(server).used(def.number(), gate.id()),
                        gate.id() + "：開いたのに、ほかの区画が沈んだ印がつきません");
                if (gate.seconds() > 0) {
                    check(helper, FloodgateService.closingIn(server, def.number(), gate.id()) > 0, gate.id() + "：決まった秒数で閉じる予定がありません");
                    FloodgateService.close(server, def, gate);
                    check(helper, !FloodgateService.isOpen(server, def.number(), gate.id()), gate.id() + "：閉じても、水門が開いたままです");
                }
            }
        });
    }

    // ---------------------------------------------------------------- 4階：壁画・音の順番・遺品・ボスの音の床

    private static void temple(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player, PlayerData data) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        // 壁画：パネルを右クリックで回して、正しい向きにそろえる
        seq.thenExecute(() -> {
            for (FloorFeatures.Mural mural : def.features().murals()) {
                if (mural.display()) {
                    continue;
                }
                for (int i = 0; i < mural.panels().size(); i++) {
                    FloorFeatures.Panel panel = mural.panels().get(i);
                    BlockPos pos = def.world(panel.pos());
                    for (int turn = 0; turn < 4 && !TempleService.solved(server, n, mural.id())
                            && tower.getBlockState(pos).getValue(TempleBlocks.TURN) != panel.answer(); turn++) {
                        int was = tower.getBlockState(pos).getValue(TempleBlocks.TURN);
                        use(helper, tower, player, pos, "壁画 " + mural.id() + "#" + i);
                        check(helper, TempleService.solved(server, n, mural.id()) || tower.getBlockState(pos).getValue(TempleBlocks.TURN) == (was + 1) % 4,
                                "壁画 " + mural.id() + "#" + i + "：右クリックしても、パネルが回りません");
                    }
                }
                check(helper, TempleService.solved(server, n, mural.id()), "壁画 " + mural.id() + "：パネルをすべて正しい向きにしても、戻りません");
                if (mural.door() != null) {
                    check(helper, tower.getBlockState(def.world(mural.door().min())).getCollisionShape(tower, def.world(mural.door().min())).isEmpty(),
                            "壁画 " + mural.id() + "：戻ったのに、扉がひらきません");
                }
            }
        });
        // 音の順番：鈴の石を鳴らし、鳴り終えたら、同じ順に床へ乗る（体を動かして乗る）。11月25日のご指示「音の通りに床を踏んでも
        // 失敗になる」で見つけた3つ（鳴っている間から1音目の床で待つ・違う床を通り過ぎる・乗ったらすぐ次へ）も、遊ぶ人と同じに試す
        for (FloorFeatures.Song song : def.features().songs()) {
            int[][] notes = new int[1][];
            seq.thenExecute(() -> {
                use(helper, tower, player, def.world(song.chime()), "鈴の石 " + song.id());
                notes[0] = TempleService.songNotes(n, song.id());
                check(helper, notes[0].length == song.length(), song.id() + "：鈴の石を右クリックしても、歌が始まりません");
                // 鳴っている間から、1音目の床に乗って待つ
                stepOnto(player, def.world(song.plates().get(notes[0][0])));
            }).thenIdle(song.length() * TempleService.NOTE_TICKS + 2).thenExecute(() -> {
                check(helper, TempleService.songAnswered(n, song.id()) == 1,
                        song.id() + "：鳴っている間から1音目の床で待っていたのに、鳴り終えても1音目と数えません（"
                                + TempleService.songAnswered(n, song.id()) + "）");
                // 次の床へ行く途中で、違う床の上を止まらずに通る（数えない・外れにしない）
                int wrong = -1;
                for (int i = 0; i < song.plates().size() && wrong < 0; i++) {
                    if (i != notes[0][1] && i != notes[0][0]) {
                        wrong = i;
                    }
                }
                stepOnto(player, def.world(song.plates().get(wrong)));
            }).thenIdle(2).thenExecute(() -> {
                BlockPos away = def.world(song.chime());
                player.setPos(away.getX() + 0.5, away.getY() + 1.0, away.getZ() + 0.5);
            }).thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() ->
                    check(helper, TempleService.songAnswered(n, song.id()) == 1,
                            song.id() + "：違う床の上を通り過ぎただけで、外れ（はじめから）になりました"));
            for (int i = 1; i < song.length(); i++) {
                int k = i;
                int[] before = new int[1];
                seq.thenExecute(() -> {
                    BlockPos plate = def.world(song.plates().get(notes[0][k]));
                    int counted = TempleService.countedSteps();
                    before[0] = TempleService.confirmedSteps();
                    stepOnto(player, plate);
                    check(helper, plate.equals(TempleService.lastStep(player)) && TempleService.countedSteps() == counted + 1,
                            song.id() + "：音の床#" + notes[0][k] + "に乗っても、乗ったことになりません（" + (k + 1) + "音目）");
                    // 乗ったまま少し動いても、もう一度は数えない
                    player.move(MoverType.PLAYER, new Vec3(0.1, 0.0, 0.1));
                    check(helper, TempleService.countedSteps() == counted + 1, song.id() + "：同じ床の上で動いただけで、もう一度乗ったことになりました");
                }).thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() ->
                        check(helper, TempleService.confirmedSteps() == before[0] + 1,
                                song.id() + "：音の床#" + notes[0][k] + "に乗って止まっても、踏んだと数えません（" + (k + 1) + "音目）"));
            }
            seq.thenExecute(() -> {
                check(helper, TempleService.Data.get(server).sung(n, song.id()), song.id() + "：鳴った順に床を踏んでも、歌がそろいません");
                if (song.door() != null) {
                    BlockPos door = def.world(song.door().min());
                    check(helper, tower.getBlockState(door).getCollisionShape(tower, door).isEmpty(), song.id() + "：歌がそろったのに、扉がひらきません");
                }
            });
            naturalSongSteps(helper, seq, tower, def, song, player);
        }
        // 遺品：右クリックで受け取る
        seq.thenExecute(() -> {
            for (FloorFeatures.Relic relic : def.features().relics()) {
                data.getStory().remove(relic.flag());
                use(helper, tower, player, def.world(relic.pos()), "遺品 " + relic.id());
                check(helper, data.getStory().has(relic.flag()), "遺品 " + relic.id() + "：右クリックしても受け取れません");
                for (ResourceLocation id : relic.items()) {
                    Item item = ForgeRegistries.ITEMS.getValue(id);
                    check(helper, item != null && player.getInventory().countItem(item) > 0, "遺品 " + relic.id() + "：" + id + " が持ち物に入りません");
                }
                data.getStory().remove(relic.flag());
            }
            player.getInventory().clearContent();
        });
        // ボスの部屋の音の床：乗ると踏んだことになる（ボスがいないときは、鳴るだけ）。乗ったままの間は数えず、降りてまた乗ると、また数える
        List<BlockPos> bossPlates = def.features().bossMarks("sound_plates");
        if (!bossPlates.isEmpty()) {
            int[] counted = new int[1];
            seq.thenExecute(() -> {
                for (BlockPos local : bossPlates) {
                    BlockPos plate = def.world(local);
                    int before = TempleService.countedSteps();
                    stepOnto(player, plate);
                    check(helper, plate.equals(TempleService.lastStep(player)) && TempleService.countedSteps() == before + 1,
                            "ボスの音の床 " + local(local) + "：乗っても、踏んだことになりません");
                }
                stepOnto(player, def.world(bossPlates.get(0)));
                counted[0] = TempleService.countedSteps();
            }).thenIdle(3).thenExecute(() -> {
                BlockPos first = def.world(bossPlates.get(0));
                player.move(MoverType.PLAYER, new Vec3(0.1, 0.0, -0.1));
                check(helper, TempleService.countedSteps() == counted[0] && first.equals(TempleService.lastStep(player)),
                        "音の床に乗ったまま時間がたつと、また踏んだことになりました");
                // 降りる（2つとなりの床の石へ）
                player.setPos(first.getX() + 2.5, first.getY() + 0.2, first.getZ() + 0.5);
                player.move(MoverType.PLAYER, new Vec3(0.0, -0.3, 0.0));
            }).thenIdle(3).thenExecute(() -> {
                BlockPos first = def.world(bossPlates.get(0));
                check(helper, TempleService.lastStep(player) == null, "音の床から降りたのに、乗ったままになっています");
                int before = TempleService.countedSteps();
                stepOnto(player, first);
                check(helper, TempleService.countedSteps() == before + 1, "音の床から降りてまた乗っても、踏んだことになりません");
                player.setPos(first.getX() + 2.5, first.getY() + 0.2, first.getZ() + 0.5);
            });
        }
    }

    // ---------------------------------------------------------------- 6階：熱の炉と記憶の氷像

    private static void village(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        List<FloorFeatures.Hearth> hearths = def.features().hearths();
        List<FloorFeatures.MemoryStatue> statues = def.features().memoryStatues();
        Item heat = VillageService.heatItem();
        // 結晶を持たずに氷像を触っても、溶けはじめない。炉を3つ回っても、結晶は1つだけ
        seq.thenExecute(() -> {
            player.getInventory().clearContent();
            use(helper, tower, player, def.world(statues.get(0).pos()), "記憶の氷像 " + statues.get(0).id());
            check(helper, !VillageService.isThawing(player), "熱の結晶を持たずに触っただけで、氷像が溶けはじめました");
            for (FloorFeatures.Hearth hearth : hearths) {
                use(helper, tower, player, def.world(hearth.pos()), "熱の炉 " + hearth.id());
                check(helper, player.getInventory().countItem(heat) == 1, "熱の炉 " + hearth.id() + "：右クリックしても、熱の結晶が1つになりません（"
                        + player.getInventory().countItem(heat) + "）");
            }
        });
        // 氷像を1つずつ：炉で結晶をもらい、氷像を右クリックして、そばで待つ
        for (FloorFeatures.MemoryStatue memory : statues) {
            BlockPos pos = def.world(memory.pos());
            seq.thenExecute(() -> {
                if (!VillageService.holds(player, false)) {
                    use(helper, tower, player, def.world(hearths.get(0).pos()), "熱の炉 " + hearths.get(0).id());
                }
                use(helper, tower, player, pos, "記憶の氷像 " + memory.id());
                check(helper, VillageService.isThawing(player), "記憶の氷像 " + memory.id() + "：熱の結晶を持って右クリックしても、溶けはじめません");
            }).thenIdle(VillageService.THAW_TICKS + 4).thenExecute(() -> {
                check(helper, VillageService.thawed(server, n, memory.id()), "記憶の氷像 " + memory.id() + "：そばで待っても、溶けません");
                check(helper, !VillageService.holds(player, false), "記憶の氷像 " + memory.id() + "：溶かしても、熱の結晶が残っています");
                check(helper, tower.getBlockState(pos).getValue(VillageBlocks.THAWED)
                        && tower.getBlockState(pos).getCollisionShape(tower, pos).isEmpty(), "記憶の氷像 " + memory.id() + "：溶けたのに、氷像が残っています");
            });
        }
        seq.thenExecute(() -> check(helper, VillageService.allThawed(server, def), n + "階：記憶の氷像をすべて溶かしても、そろったことになりません"));
    }

    // ---------------------------------------------------------------- 7階：光の迷路と合言葉の扉

    private static void iceForest(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        for (FloorFeatures.LightMaze maze : def.features().lightMazes()) {
            seq.thenExecute(() -> {
                LightMazeService.Data data = LightMazeService.Data.get(server);
                check(helper, !LightMazeService.trace(tower, def, maze).reached(), maze.name() + "：はじめから光が受け石に届いています");
                // 光の泉を右クリックすると光の道を見せる（それだけでは解けない）
                use(helper, tower, player, def.world(maze.source()), "光の泉 " + maze.id());
                check(helper, !LightMazeService.solved(server, n, maze.id()), maze.name() + "：光の泉を触っただけで、解けたことになりました");
                // 解き方（鏡の向きの組み合わせ）を探す
                int count = maze.mirrors().size();
                boolean[] start = new boolean[count];
                for (int i = 0; i < count; i++) {
                    start[i] = data.slash(n, maze, i);
                }
                int answer = -1;
                for (int bits = 0; bits < (1 << count) && answer < 0; bits++) {
                    for (int i = 0; i < count; i++) {
                        data.setSlash(n, maze, i, (bits >> i & 1) == 1);
                    }
                    if (LightMazeService.trace(tower, def, maze).reached()) {
                        answer = bits;
                    }
                }
                for (int i = 0; i < count; i++) {
                    data.setSlash(n, maze, i, start[i]);
                }
                check(helper, answer >= 0, maze.name() + "：どう鏡を回しても、光が受け石に届きません");
                // 鏡を右クリックで回す（遊ぶ人と同じ）
                for (int i = 0; i < count && !LightMazeService.solved(server, n, maze.id()); i++) {
                    boolean want = (answer >> i & 1) == 1;
                    if (data.slash(n, maze, i) != want) {
                        BlockPos pos = def.world(maze.mirrors().get(i).pos());
                        use(helper, tower, player, pos, "氷の鏡 " + maze.id() + "#" + i);
                        check(helper, tower.getBlockState(pos).getValue(IceForestBlocks.SLASH) == want,
                                "氷の鏡 " + maze.id() + "#" + i + "：右クリックしても、鏡の向きが変わりません");
                    }
                }
                check(helper, LightMazeService.solved(server, n, maze.id()), maze.name() + "：鏡を解き方の向きにしたのに、解けたことになりません");
                check(helper, tower.getBlockState(def.world(maze.target())).getValue(IceForestBlocks.LIT), maze.name() + "：解けても、受け石が灯りません");
                check(helper, maze.door() == null || tower.getBlockState(def.world(maze.door().min())).isAir(), maze.name() + "：解けても、氷の門が開きません");
                if (maze.summon() != null) {
                    // 11月30日：鏡の近道の庭（封印の条件に数えない）：解けると写し身が出る。テストでは消しておく
                    Vec3 target = Vec3.atCenterOf(def.world(maze.target()));
                    List<jp.amemaru.lostconnection.enemy.AmemaruMob> summoned = tower.getEntitiesOfClass(jp.amemaru.lostconnection.enemy.AmemaruMob.class,
                            new net.minecraft.world.phys.AABB(target, target).inflate(16.0), m -> m.isAlive() && m.isTransient());
                    check(helper, !summoned.isEmpty(), maze.name() + "：解けても、敵が出ません");
                    summoned.forEach(net.minecraft.world.entity.Entity::discard);
                }
                // 解けたあとは、鏡は回らない
                BlockPos first = def.world(maze.mirrors().get(0).pos());
                boolean before = tower.getBlockState(first).getValue(IceForestBlocks.SLASH);
                use(helper, tower, player, first, "氷の鏡 " + maze.id() + "#0");
                check(helper, tower.getBlockState(first).getValue(IceForestBlocks.SLASH) == before, maze.name() + "：解けたあとも、鏡が回ります");
            });
        }
        seq.thenExecute(() -> {
            check(helper, LightMazeService.allSolved(server, def), n + "階：光の迷路をすべて解いても、そろったことになりません");
            check(helper, !TowerService.pillarsComplete(player, n), n + "階：合言葉を言う前に、封印の条件がそろいました");
            // 合言葉：扉の前でなければ数えない。コマンドは合言葉にならない。扉の前で（ひとりで）言うと通れる
            FloorFeatures.Passphrase door = def.features().passphrase();
            Vec3 origin = def.originVec();
            Vec3 entry = def.world(def.entrance().pos());
            player.setPos(entry.x, entry.y, entry.z);
            check(helper, !PassphraseService.say(player, "しろいはな"), n + "階：扉の前でないのに、合言葉が通りました");
            double x = origin.x + (door.area().minX + door.area().maxX) / 2.0;
            double z = origin.z + (door.area().minZ + door.area().maxZ) / 2.0;
            player.setPos(x, origin.y + door.area().minY + 1.0, z);
            check(helper, !PassphraseService.say(player, "/me しろいはな"), n + "階：コマンドが合言葉になりました");
            check(helper, PassphraseService.say(player, "  しろい　はな "), n + "階：扉の前で言っても、合言葉が通りません");
            check(helper, PassphraseService.passed(player, n), n + "階：合言葉の印が付きません");
        });
    }

    // ---------------------------------------------------------------- 8階：鐘と、湖底の祠の石板

    private static void lake(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player, PlayerData data) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        seq.thenExecute(() -> {
            check(helper, !BellService.soundRestored(server, def), n + "階：鐘を鳴らす前から、音が戻っています");
            check(helper, def.features().environment() != null && def.features().environment().silent(), n + "階の決まりに、音の消えた湖がありません");
        });
        for (FloorFeatures.BellGroup group : def.features().bells()) {
            seq.thenExecute(() -> {
                // 歌の碑：触ると今日の順番が出る（それだけでは解けない）
                use(helper, tower, player, def.world(group.stele()), "歌の碑 " + group.id());
                check(helper, !BellService.solved(server, n, group.id()), group.name() + "：歌の碑を触っただけで、解けたことになりました");
                List<Integer> song = BellService.song(server, def, group);
                check(helper, song.size() == group.bells().size() && song.stream().distinct().count() == song.size(),
                        group.name() + "：今日の歌が、鐘をひとつずつ使う順番になっていません：" + song);
                // 違う鐘から鳴らすと、灯らない（はじめから）
                BlockPos wrong = def.world(group.bells().get(song.get(song.size() - 1)).pos());
                use(helper, tower, player, wrong, "鐘 " + group.id() + "（違う鐘）");
                check(helper, !tower.getBlockState(wrong).getValue(LakeBlocks.LIT), group.name() + "：違う鐘を鳴らしたのに、灯りました");
                // 今日の歌のとおりに鳴らす
                for (int k = 0; k < song.size(); k++) {
                    BlockPos pos = def.world(group.bells().get(song.get(k)).pos());
                    use(helper, tower, player, pos, "鐘 " + group.id() + "#" + song.get(k));
                    check(helper, tower.getBlockState(pos).getValue(LakeBlocks.LIT),
                            group.name() + "：順番どおりに鳴らしたのに、鐘#" + song.get(k) + "が灯りません（" + (k + 1) + "つ目）");
                }
                check(helper, BellService.solved(server, n, group.id()), group.name() + "：今日の歌のとおりに鳴らしても、解けたことになりません");
                for (FloorFeatures.Door door : group.opens()) {
                    BlockPos at = def.world(door.min());
                    check(helper, tower.getBlockState(at).getCollisionShape(tower, at).isEmpty(), group.name() + "：解けたのに、開くはずの所が開きません "
                            + local(door.min()));
                }
                for (FloorFeatures.Door raise : group.raises()) {
                    check(helper, !tower.getBlockState(def.world(raise.min())).isAir(), group.name() + "：解けたのに、沈んだ石橋が浮かびません "
                            + local(raise.min()));
                }
            });
        }
        seq.thenExecute(() -> {
            check(helper, BellService.allSolved(server, def), n + "階：鐘の組をすべて鳴らしても、そろったことになりません");
            check(helper, BellService.soundRestored(server, def), n + "階：湖の鐘を鳴らしても、音が戻りません");
            // 湖底の祠の石板：右クリックで受け取る（セレナへの頼みごとが始まる）
            for (FloorFeatures.Relic relic : def.features().relics()) {
                data.getStory().remove(relic.flag());
                use(helper, tower, player, def.world(relic.pos()), "石板 " + relic.id());
                check(helper, data.getStory().has(relic.flag()), "石板 " + relic.id() + "：右クリックしても受け取れません");
                for (ResourceLocation id : relic.items()) {
                    Item item = ForgeRegistries.ITEMS.getValue(id);
                    check(helper, item != null && player.getInventory().countItem(item) > 0, "石板 " + relic.id() + "：" + id + " が持ち物に入りません");
                }
                data.getStory().remove(relic.flag());
            }
            player.getInventory().clearContent();
        });
    }

    // ---------------------------------------------------------------- 9階：王家の系譜

    /**
     * 王家の系譜：手がかりを読む・札なしで肖像画に触れる（戻らない）・まぎらわしい札を入れる（はじかれ、近衛兵が目を覚ます）・
     * 札の台から正しい札を取って、肖像画ごとに戻す（組がそろうと扉が開く）・女王の名を呼ぶ（隠し扉が開く）・書簡を取る。
     */
    private static void castle(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player,
                               PlayerData data) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Lineage lineage = def.features().lineage();
        seq.thenExecute(() -> {
            check(helper, lineage != null && lineage.portraits().size() == 9 && lineage.plates().size() == 11 && lineage.queen() != null,
                    n + "階の王家の系譜の数が違います");
            check(helper, !jp.amemaru.lostconnection.tower.castle.LineageService.allSolved(server, def),
                    n + "階：何もしていないのに、系譜がそろっています");
            // 手がかり（建国の碑・系譜の書）は、右クリックで読める
            for (FloorFeatures.LineageClue clue : lineage.clues()) {
                use(helper, tower, player, def.world(clue.pos()), "手がかり " + clue.id());
            }
            // 札を持たずに肖像画に触れても、名前は戻らない
            FloorFeatures.Portrait first = lineage.portraits().get(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(helper, tower, player, def.world(first.pos()), "肖像画 " + first.id() + "（札なし）");
            check(helper, !restored(tower, def, first), "肖像画 " + first.id() + "：札を持たずに触れたのに、名前が戻りました");
            // まぎらわしい札（王家ではない人の名前）：はじかれて、組の近衛兵が目を覚ます
            FloorFeatures.NamePlate decoy = null;
            for (FloorFeatures.NamePlate plate : lineage.plates()) {
                if (lineage.portrait(plate.id()) == null) {
                    decoy = plate;
                    break;
                }
            }
            check(helper, decoy != null, n + "階に、まぎらわしい札がありません");
            use(helper, tower, player, def.world(decoy.pos()), "名前の札の台 " + decoy.id());
            Item decoyItem = jp.amemaru.lostconnection.tower.castle.LineageService.plateItem(decoy.id());
            check(helper, decoyItem != null && player.getInventory().countItem(decoyItem) == 1, "札の台 " + decoy.id() + "：札が持ち物に入りません");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(decoyItem));
            use(helper, tower, player, def.world(first.pos()), "肖像画 " + first.id() + "（違う札）");
            check(helper, !restored(tower, def, first), "肖像画 " + first.id() + "：違う札を入れたのに、名前が戻りました");
            FloorFeatures.LineageGroup group = lineage.group(first.group());
            check(helper, group != null && !group.guards().isEmpty(), first.group() + "：札を間違えたときに目を覚ます近衛兵の場所がありません");
            BlockPos guardAt = def.world(group.guards().get(0));
            List<jp.amemaru.lostconnection.enemy.castle.FrozenGuard> woken = tower.getEntitiesOfClass(
                    jp.amemaru.lostconnection.enemy.castle.FrozenGuard.class, new net.minecraft.world.phys.AABB(guardAt).inflate(4.0),
                    e -> e.getTags().contains("amemaru_lineage_woken"));
            check(helper, !woken.isEmpty() && !woken.get(0).dormant(), first.group() + "：札を間違えても、近衛兵が目を覚ましません");
            woken.forEach(net.minecraft.world.entity.Entity::discard);
            player.getInventory().clearContent();
        });
        for (FloorFeatures.LineageGroup group : lineage == null ? List.<FloorFeatures.LineageGroup>of() : lineage.groups()) {
            seq.thenExecute(() -> {
                for (FloorFeatures.Portrait portrait : lineage.portraitsOf(group.id())) {
                    FloorFeatures.NamePlate plate = lineage.plate(portrait.id());
                    check(helper, plate != null, "肖像画 " + portrait.id() + "の札の台がありません");
                    use(helper, tower, player, def.world(plate.pos()), "名前の札の台 " + plate.id());
                    Item item = jp.amemaru.lostconnection.tower.castle.LineageService.plateItem(plate.id());
                    check(helper, item != null && player.getInventory().countItem(item) == 1, "札の台 " + plate.id() + "：札が持ち物に入りません");
                    player.getInventory().clearContent();
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
                    use(helper, tower, player, def.world(portrait.pos()), "肖像画 " + portrait.id());
                    check(helper, restored(tower, def, portrait), "肖像画 " + portrait.id() + "：正しい札を入れたのに、名前が戻りません");
                    check(helper, player.getMainHandItem().isEmpty(), "肖像画 " + portrait.id() + "：札が手から消えません");
                }
                check(helper, jp.amemaru.lostconnection.tower.castle.LineageService.groupSolved(server, def, group.id()),
                        group.name() + "：肖像画をすべて戻しても、そろったことになりません");
                if (group.door() != null) {
                    BlockPos at = def.world(group.door().min());
                    check(helper, tower.getBlockState(at).getCollisionShape(tower, at).isEmpty(), group.name() + "：そろったのに、扉が開きません "
                            + local(group.door().min()));
                }
            });
        }
        seq.thenExecute(() -> {
            check(helper, jp.amemaru.lostconnection.tower.castle.LineageService.allSolved(server, def), n + "階：系譜がすべて戻りません");
            // 女王の肖像：名前を呼ぶと、隠し扉が開く（チャットのことばの見分け）
            FloorFeatures.QueenPortrait queen = lineage.queen();
            check(helper, jp.amemaru.lostconnection.tower.castle.LineageService.isQueenName("イゼルナさま、お名前を", queen.names())
                    && jp.amemaru.lostconnection.tower.castle.LineageService.isQueenName("いぜるな", queen.names())
                    && !jp.amemaru.lostconnection.tower.castle.LineageService.isQueenName("リーゼロッテ", queen.names()),
                    "女王の名の見分けがおかしい");
            use(helper, tower, player, def.world(queen.pos()), "女王の肖像");
            check(helper, jp.amemaru.lostconnection.tower.castle.LineageService.callQueen(player, def, lineage), "女王の名を呼んでも、隠し扉が開きません");
            BlockPos door = def.world(queen.door().min());
            check(helper, tower.getBlockState(door).getCollisionShape(tower, door).isEmpty(), "女王の肖像の隠し扉が開きません");
            // 書斎の留め金（内がわから開ける）
            use(helper, tower, player, def.world(queen.latch()), "書斎の留め金");
            // 女王の書簡3通：右クリックで受け取る（持ち物と、物語の印）
            for (FloorFeatures.Relic relic : def.features().relics()) {
                data.getStory().remove(relic.flag());
                use(helper, tower, player, def.world(relic.pos()), "書簡 " + relic.id());
                check(helper, data.getStory().has(relic.flag()), "書簡 " + relic.id() + "：右クリックしても受け取れません");
                for (ResourceLocation id : relic.items()) {
                    Item item = ForgeRegistries.ITEMS.getValue(id);
                    check(helper, item != null && player.getInventory().countItem(item) > 0, "書簡 " + relic.id() + "：" + id + " が持ち物に入りません");
                }
                data.getStory().remove(relic.flag());
            }
            player.getInventory().clearContent();
        });
    }

    /**
     * 10階：記憶の灯（扉の灯はひとりで8秒。三つの灯の広場の組は、組の灯がそろうと忘却の大門が開く）・温もりの灯の台・玉座の座
     * （女王の書簡を届ける）・通信の装置（女王を倒すまでは動かない）。
     */
    /**
     * 11階：選鉱場の線路。はじめのままなら荷車は西の止め木へ。3つの分かれ道の台を右クリックで切り替えると（ひとりなので長い秒）、
     * レールの形と台の見た目が変わり、行き先が砕石機になる。荷車を走らせて（tick を早回し）砕石機に届くと、その日は奥の門が開き、
     * 封印の条件（tracks）がそろう。第一坑道の練習の線路も同じ（物置の鉄格子が開く）。大空洞の線路の台は、ボス戦の外では動かない。
     */
    private static void mine(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Tracks tracks = def.features().tracks();
        seq.thenExecute(() -> {
            check(helper, tracks != null && tracks.lines().size() == 3 && tracks.required().size() == 1
                    && "yard".equals(tracks.required().get(0).id()), n + "階の線路の数か、封印に要る線路が違います");
            check(helper, !jp.amemaru.lostconnection.tower.mine.TrackService.allDelivered(server, def), n + "階：何もしていないのに、荷車が届いたことになっています");
            jp.amemaru.lostconnection.tower.mine.TrackService.clearForTest(server);
            for (String id : List.of("yard", "practice")) {
                FloorFeatures.TrackLine line = tracks.line(id);
                FloorFeatures.TrackEnd goal = null;
                for (FloorFeatures.TrackEnd end : line.ends()) {
                    if (end.goal()) {
                        goal = end;
                    }
                }
                check(helper, goal != null, line.name() + "：目当て（goal）がありません");
                long now = tower.getGameTime();
                FloorFeatures.TrackEnd before = jp.amemaru.lostconnection.tower.mine.TrackService.destination(line,
                        j -> jp.amemaru.lostconnection.tower.mine.TrackService.switched(n, j, tower.getGameTime()));
                check(helper, before != null && !before.goal(), line.name() + "：はじめのままで、荷車が目当てに届きます");
                for (FloorFeatures.TrackJunction j : line.junctions()) {
                    use(helper, tower, player, def.world(j.lever()), "切り替えの台 " + j.id());
                    check(helper, jp.amemaru.lostconnection.tower.mine.TrackService.switched(n, j.id(), tower.getGameTime()),
                            j.name() + "：台を右クリックしても、切り替わりません");
                    BlockState rail = tower.getBlockState(def.world(j.rail()));
                    check(helper, rail.getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock railBlock
                                    && rail.getValue(railBlock.getShapeProperty()).name().equalsIgnoreCase(j.shapeSwitched()),
                            j.name() + "：切り替えても、レールの形が変わりません（" + rail + "）");
                    BlockState lever = tower.getBlockState(def.world(j.lever()));
                    check(helper, lever.getValue(jp.amemaru.lostconnection.tower.mine.MineBlocks.SWITCHED),
                            j.name() + "：切り替えても、台のレバーが倒れません");
                }
                FloorFeatures.TrackEnd after = jp.amemaru.lostconnection.tower.mine.TrackService.destination(line,
                        j -> jp.amemaru.lostconnection.tower.mine.TrackService.switched(n, j, tower.getGameTime()));
                check(helper, after != null && after.goal(), line.name() + "：分かれ道をすべて切り替えても、行き先が目当てになりません："
                        + (after == null ? "null" : after.id()));
                // 門のある区画を読み込んでから、荷車を走らせる（人がいなくても走らせ、tick を早回しする）
                BlockPos door = def.world(line.opens().min());
                tower.getChunk(door.getX() >> 4, door.getZ() >> 4);
                long t0 = now - Math.floorMod(now, 5L) + 5L;
                jp.amemaru.lostconnection.tower.mine.TrackService.force(n, id, t0 + 100000L);
                jp.amemaru.lostconnection.tower.mine.TrackService.tick(tower, t0);
                check(helper, jp.amemaru.lostconnection.tower.mine.TrackService.carts(n, id).size() == 1, line.name() + "：荷車が出ません");
                for (int i = 0; i < 4000 && !jp.amemaru.lostconnection.tower.mine.TrackService.delivered(server, n, line); i++) {
                    jp.amemaru.lostconnection.tower.mine.TrackService.tick(tower, t0 + 1L);
                }
                check(helper, jp.amemaru.lostconnection.tower.mine.TrackService.delivered(server, n, line),
                        line.name() + "：分かれ道を切り替えて荷車を走らせても、目当てに届きません");
                check(helper, tower.getBlockState(door).getCollisionShape(tower, door).isEmpty(),
                        line.name() + "：荷車が届いたのに、門が開きません " + local(line.opens().min()));
                jp.amemaru.lostconnection.tower.mine.TrackService.clearForTest(server);
            }
            check(helper, jp.amemaru.lostconnection.tower.mine.TrackService.allDelivered(server, def), n + "階：選鉱場の荷車が届いたのに、封印の条件がそろいません");
            // 大空洞の線路の台は、ボス戦の外では動かない
            FloorFeatures.TrackJunction ring = tracks.line("ring").junctions().get(0);
            use(helper, tower, player, def.world(ring.lever()), "切り替えの台 " + ring.id());
            check(helper, !jp.amemaru.lostconnection.tower.mine.TrackService.switched(n, ring.id(), tower.getGameTime()),
                    ring.name() + "：ボス戦の外なのに、切り替わりました");
        });
    }

    /**
     * 12階：双つの炉。ひとりとして（古い自動のふいごが動く）金床を右クリックして打ちはじめ、拍ごとに金床を打つ（拍の時刻は
     * ForgeService.hit の時刻で早回し）。8拍そろうと鍵が鍛え上がり、練習の炉は物置の戸が開く。西と東の鍵がそろうと、結びの炉の間の
     * 大扉が開き、封印の条件（forge）がそろう。拍を外すと、そろった拍が1つ冷める。冷却材のタンクを右クリックすると、瓶が出る。
     */
    private static void forge(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Forge forge = def.features().forge();
        seq.thenExecute(() -> {
            check(helper, forge != null && forge.furnaces().size() == 4 && forge.required().size() == 2 && forge.gates().size() == 1,
                    n + "階の炉の数か、封印に要る炉・門の数が違います");
            check(helper, !jp.amemaru.lostconnection.tower.forge.ForgeService.allOpen(server, def), n + "階：何もしていないのに、大扉が開いています");
            jp.amemaru.lostconnection.tower.forge.ForgeService.testSolo(true);
            try {
                int tempo = jp.amemaru.lostconnection.tower.forge.ForgeService.tempoTicks(forge);
                for (String id : List.of("practice", "west", "east")) {
                    FloorFeatures.Furnace furnace = forge.furnace(id);
                    BlockPos anvil = def.world(furnace.anvil());
                    tower.getChunk(anvil.getX() >> 4, anvil.getZ() >> 4);
                    // 金床を右クリックして打ちはじめる（その瞬間が拍0。1つ目の拍がそろう）
                    use(helper, tower, player, anvil, furnace.name() + "の金床");
                    long start = jp.amemaru.lostconnection.tower.forge.ForgeService.startOf(n, id);
                    check(helper, start >= 0 && jp.amemaru.lostconnection.tower.forge.ForgeService.progress(n, id) == 1,
                            furnace.name() + "：金床を打っても、炉が打ちはじめないか、拍がそろいません");
                    // 拍の幅の外で打つと外れ（1つ冷める）
                    jp.amemaru.lostconnection.tower.forge.ForgeService.hit(player, n, id, true, start + tempo / 2);
                    check(helper, jp.amemaru.lostconnection.tower.forge.ForgeService.progress(n, id) == 0,
                            furnace.name() + "：拍の外で打っても、外れになりません");
                    for (int k = 1; k <= forge.beats(); k++) {
                        jp.amemaru.lostconnection.tower.forge.ForgeService.hit(player, n, id, true, start + (long) k * tempo + 1);
                    }
                    check(helper, jp.amemaru.lostconnection.tower.forge.ForgeService.forged(server, n, id),
                            furnace.name() + "：拍に合わせて打っても、鍵が鍛え上がりません");
                    if (furnace.door() != null) {
                        BlockPos door = def.world(furnace.door().min());
                        check(helper, tower.getBlockState(door).isAir(), furnace.name() + "：鍵が鍛え上がったのに、戸が開きません " + local(furnace.door().min()));
                    }
                    check(helper, id.equals("practice") || id.equals("east") || !jp.amemaru.lostconnection.tower.forge.ForgeService.allOpen(server, def),
                            n + "階：西の鍵だけで、大扉が開きました");
                }
            } finally {
                jp.amemaru.lostconnection.tower.forge.ForgeService.testSolo(null);
            }
            FloorFeatures.ForgeGate gate = forge.gates().get(0);
            check(helper, jp.amemaru.lostconnection.tower.forge.ForgeService.allOpen(server, def)
                    && tower.getBlockState(def.world(gate.door().min())).isAir(), n + "階：西と東の鍵がそろっても、" + gate.name() + "が開きません");
            // 冷却材のタンク：右クリックで瓶が1本出て、残りが1つ減る
            BlockPos tank = def.world(def.features().bossMarks("tanks").get(0));
            tower.getChunk(tank.getX() >> 4, tank.getZ() >> 4);
            player.getInventory().clearContent();
            use(helper, tower, player, tank, "冷却材のタンク");
            check(helper, player.getInventory().countItem(jp.amemaru.lostconnection.core.registry.ModItems.COOLANT_FLASK.get()) == 1
                    && tower.getBlockState(tank).getValue(jp.amemaru.lostconnection.tower.forge.ForgeBlocks.CHARGES) == 2,
                    "冷却材のタンクを右クリックしても、瓶が出ないか、残りが減りません");
            player.getInventory().clearContent();
            jp.amemaru.lostconnection.tower.forge.ForgeBlocks.CoolantTank.setCharges(tower, tank, 3);
        });
    }

    /**
     * 13階：記録の再構成。記録ごとに、欠片を右クリックして拾い（拾うと光が消える。同じ欠片は2度拾えない）、中央広場の再構成台を
     * 右クリックして再構成する。3つの記録がそろうと、記録庫の大扉が開き、封印の条件（archive）がそろう。
     */
    private static void archive(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Archive archive = def.features().archive();
        seq.thenExecute(() -> {
            check(helper, archive != null && archive.records().size() == 3 && archive.gates().size() == 1,
                    n + "階の記録の数か、記録庫の大扉の数が違います");
            check(helper, !jp.amemaru.lostconnection.tower.archive.ArchiveService.allOpen(server, def), n + "階：何もしていないのに、大扉が開いています");
            BlockPos terminal = def.world(archive.terminal());
            for (FloorFeatures.ArchiveRecord record : archive.records()) {
                for (int i = 0; i < record.fragments().size(); i++) {
                    BlockPos at = def.world(record.fragments().get(i));
                    tower.getChunk(at.getX() >> 4, at.getZ() >> 4);
                    use(helper, tower, player, at, record.name() + "の欠片#" + i);
                    check(helper, jp.amemaru.lostconnection.tower.archive.ArchiveService.collected(server, n, record.id(), i),
                            record.name() + "の欠片#" + i + "：右クリックしても拾えません " + local(record.fragments().get(i)));
                    check(helper, !tower.getBlockState(at).getValue(jp.amemaru.lostconnection.tower.archive.ArchiveBlocks.LIT),
                            record.name() + "の欠片#" + i + "：拾っても光が消えません");
                }
                check(helper, !jp.amemaru.lostconnection.tower.archive.ArchiveService.collect(player, n, record.id(), 0),
                        record.name() + "：拾った欠片を、もう一度拾えました");
                tower.getChunk(terminal.getX() >> 4, terminal.getZ() >> 4);
                use(helper, tower, player, terminal, "再構成台");
                check(helper, jp.amemaru.lostconnection.tower.archive.ArchiveService.rebuilt(server, n, record.id()),
                        record.name() + "：欠片がそろっても、再構成台で再構成できません");
                check(helper, record.id().equals("ring") || !jp.amemaru.lostconnection.tower.archive.ArchiveService.allOpen(server, def),
                        n + "階：記録がそろう前に、大扉が開きました");
            }
            FloorFeatures.ArchiveGate gate = archive.gates().get(0);
            BlockPos door = def.world(gate.door().min());
            tower.getChunk(door.getX() >> 4, door.getZ() >> 4);
            check(helper, jp.amemaru.lostconnection.tower.archive.ArchiveService.allOpen(server, def) && tower.getBlockState(door).isAir(),
                    n + "階：3つの記録を再構成しても、" + gate.name() + "が開きません");
        });
    }

    /**
     * 12月1日（14階）：4つの封印。封印盤を右クリックすると構えになる。ひとつ構えただけでは開かず、構えのまま時間が切れると警報が鳴って
     * 構えが戻り、しばらく構えられない。4つを（構えが切れる前に）すべて構えると、第一隔壁が開き、封印の条件（bulkhead）がそろう。
     */
    private static void lab(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        seq.thenExecute(() -> {
            check(helper, bulkhead != null && bulkhead.consoles().size() == 4 && bulkhead.locks().size() == 4 && !bulkhead.vents().isEmpty(),
                    n + "階の封印盤・錠・ロストの発生地点の数が違います");
            check(helper, !jp.amemaru.lostconnection.tower.lab.BulkheadService.allOpen(server, def), n + "階：何もしていないのに、第一隔壁が開いています");
            // ひとつ構える → 時間が切れる → 警報（構えは戻り、しばらく構えられない）
            FloorFeatures.BulkheadConsole first = bulkhead.consoles().get(0);
            BlockPos at = def.world(first.pos());
            tower.getChunk(at.getX() >> 4, at.getZ() >> 4);
            use(helper, tower, player, at, first.name());
            check(helper, jp.amemaru.lostconnection.tower.lab.BulkheadService.armed(server, n, first.id()), first.name() + "：右クリックしても構えになりません");
            check(helper, tower.getBlockState(at).getValue(jp.amemaru.lostconnection.tower.lab.LabBlocks.MODE) == jp.amemaru.lostconnection.tower.lab.LabBlocks.ARMED,
                    first.name() + "：構えたのに、盤が橙になりません");
            jp.amemaru.lostconnection.tower.lab.BulkheadService.testExpireIn(n, first.id(), tower.getGameTime(), 1);
        });
        seq.thenIdle(3);
        seq.thenExecute(() -> {
            check(helper, !jp.amemaru.lostconnection.tower.lab.BulkheadService.armed(server, n, bulkhead.consoles().get(0).id()),
                    n + "階：構えの時間が切れても、構えが戻りません");
            check(helper, jp.amemaru.lostconnection.tower.lab.BulkheadService.lockedTicks(server, n) > 0, n + "階：構えが切れても、警報が鳴りません");
            check(helper, !jp.amemaru.lostconnection.tower.lab.BulkheadService.allOpen(server, def), n + "階：警報が鳴ったのに、第一隔壁が開きました");
            // 警報の間は構えられない。警報で駆けつけた隔離兵器は片づける（このあとの確かめの邪魔をしないように）
            FloorFeatures.BulkheadConsole first = bulkhead.consoles().get(0);
            check(helper, !jp.amemaru.lostconnection.tower.lab.BulkheadService.arm(player, n, first.id()), n + "階：警報の間なのに、構えられました");
            List<jp.amemaru.lostconnection.enemy.lab.Isolator> guards = tower.getEntitiesOfClass(jp.amemaru.lostconnection.enemy.lab.Isolator.class,
                    new net.minecraft.world.phys.AABB(def.world(first.pos())).inflate(8.0));
            check(helper, !guards.isEmpty() || !tower.isLoaded(def.world(first.pos())), n + "階：警報が鳴っても、隔離兵器が駆けつけません");
            for (jp.amemaru.lostconnection.enemy.lab.Isolator guard : guards) {
                guard.discard();
            }
            // 警報の間を消して、4つを順に構える（3つ目までは開かない）
            jp.amemaru.lostconnection.tower.lab.BulkheadService.clearArmed(server, def);
            for (int i = 0; i < bulkhead.consoles().size(); i++) {
                FloorFeatures.BulkheadConsole console = bulkhead.consoles().get(i);
                BlockPos pos = def.world(console.pos());
                tower.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
                use(helper, tower, player, pos, console.name());
                if (i < bulkhead.consoles().size() - 1) {
                    check(helper, !jp.amemaru.lostconnection.tower.lab.BulkheadService.allOpen(server, def),
                            n + "階：" + (i + 1) + "つ構えただけで、第一隔壁が開きました");
                }
            }
            BlockPos gate = def.world(bulkhead.gate().min());
            tower.getChunk(gate.getX() >> 4, gate.getZ() >> 4);
            check(helper, jp.amemaru.lostconnection.tower.lab.BulkheadService.allOpen(server, def) && tower.getBlockState(gate).isAir(),
                    n + "階：4つの封印盤を構えても、" + bulkhead.name() + "が開きません");
            BlockPos lock = def.world(bulkhead.locks().get(0));
            check(helper, tower.getBlockState(lock).is(net.minecraft.world.level.block.Blocks.VERDANT_FROGLIGHT),
                    n + "階：封印が解けても、錠が緑に光りません");
        });
    }

    /**
     * 15階：結び門。結びの台を右クリックすると、門のようすが出る。帳をくぐると断ち切られる（仮の人は階の人の一覧にいないので、帳の処理を
     * 呼ぶ）。断ち切られたまま、門の結びの台のそばでしゃがみ続けると（ひとりの結び直し）、結び目がともって門が開く。3つの門が開くと、封印の
     * 条件（knots）がそろう。異界観測所：執行者を倒すまでは、白い岩壁の奥。倒すと岩壁が崩れ、くぼみが光る。石板がはまるまで、召喚記録は
     * 読めない。はまると扉が開き、召喚記録の台座で記録を受け取ると、サーバー全体の物語フラグ（召喚の真相）が立つ。
     */
    private static void nexus(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Nexus nexus = def.features().nexus();
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        seq.thenExecute(() -> {
            check(helper, nexus != null && nexus.gates().size() == 3 && nexus.observatory() != null, n + "階の結び門・観測所がありません");
            check(helper, !jp.amemaru.lostconnection.tower.nexus.NexusService.allOpen(server, def), n + "階：何もしていないのに、結び門が開いています");
            for (FloorFeatures.KnotGate gate : nexus.gates()) {
                BlockPos pedestal = def.world(gate.pedestals().get(0));
                tower.getChunk(pedestal.getX() >> 4, pedestal.getZ() >> 4);
                use(helper, tower, player, pedestal, gate.name() + "の結びの台");
                // 帳をくぐる → ひとりの断ち切り
                Vec3 veil = def.originVec().add(gate.veil().getCenter());
                player.setPos(veil.x, def.originVec().y + gate.veil().minY + 1.0, veil.z);
                jp.amemaru.lostconnection.tower.nexus.NexusService.passVeil(server, def, nexus, gate, player, List.of(player), tower.getGameTime());
                check(helper, jp.amemaru.lostconnection.combat.CutService.isCut(player), gate.name() + "：帳をくぐっても、断ち切られません");
                // 結びの台のそばで、しゃがんで結び直す
                player.setPos(pedestal.getX() + 0.5, pedestal.getY(), pedestal.getZ() + 1.5);
                player.setShiftKeyDown(true);
                long now = tower.getGameTime();
                for (int t = 0; t <= jp.amemaru.lostconnection.combat.CutService.SOLO_RETIE_TICKS + 2
                        && jp.amemaru.lostconnection.combat.CutService.isCut(player); t++) {
                    jp.amemaru.lostconnection.combat.CutService.tickRetie(player, List.of(player), now + t);
                }
                player.setShiftKeyDown(false);
                check(helper, !jp.amemaru.lostconnection.combat.CutService.isCut(player), gate.name() + "：しゃがみ続けても、結び直せません");
                check(helper, jp.amemaru.lostconnection.tower.nexus.NexusService.Data.get(server).isOpen(n, gate.id()),
                        gate.name() + "：結びの台のそばで結び直しても、門が開きません");
                BlockPos door = def.world(gate.door().min());
                tower.getChunk(door.getX() >> 4, door.getZ() >> 4);
                check(helper, tower.getBlockState(door).isAir(), gate.name() + "：門が開いたのに、扉が消えません");
                BlockPos knot = def.world(gate.knots().get(0));
                check(helper, tower.getBlockState(knot).is(net.minecraft.world.level.block.Blocks.SEA_LANTERN), gate.name() + "：門が開いても、結び目が光りません");
            }
            check(helper, jp.amemaru.lostconnection.tower.nexus.NexusService.allOpen(server, def), n + "階：3つの門を開けても、そろいません");
        });
        seq.thenExecute(() -> {
            FloorFeatures.Observatory obs = nexus.observatory();
            jp.amemaru.lostconnection.story.StoryState story = jp.amemaru.lostconnection.story.StoryState.get(server);
            BlockPos recess = def.world(obs.recess());
            BlockPos reveal = def.world(obs.reveal().min());
            BlockPos door = def.world(obs.door().min());
            tower.getChunk(recess.getX() >> 4, recess.getZ() >> 4);
            FloorFeatures.Relic summoning = def.features().relic("summoning");
            check(helper, summoning != null, n + "階：召喚記録の台座がありません");
            // 扉が開く前は、召喚記録を読めない
            use(helper, tower, player, def.world(summoning.pos()), "召喚記録の台座（扉の前）");
            check(helper, !data.getStory().has(summoning.flag()), "召喚記録の台座：扉が開く前なのに、記録を受け取れました");
            // 執行者を倒した：白い岩壁が崩れ、くぼみが光る
            story.add(jp.amemaru.lostconnection.tower.nexus.NexusService.EXECUTOR_DOWN);
            jp.amemaru.lostconnection.tower.nexus.NexusService.reconcile(tower, def);
            check(helper, tower.getBlockState(reveal).isAir() && !tower.getBlockState(door).isAir(), n + "階：執行者を倒しても、白い岩壁が崩れないか、扉が開いています");
            check(helper, tower.getBlockState(recess).getValue(jp.amemaru.lostconnection.tower.nexus.NexusBlocks.MODE)
                    == jp.amemaru.lostconnection.tower.nexus.NexusBlocks.REVEALED, n + "階：執行者を倒しても、石板のくぼみが光りません");
            use(helper, tower, player, recess, "石板のくぼみ");
            check(helper, jp.amemaru.lostconnection.story.StoryEventManager.isPlaying(player), "石板のくぼみ：触れても、エルネストが駆けつける場面が始まりません");
            // 石板がはまった（場面の終わりで立つ物語フラグ）：扉が開き、召喚記録を読める
            story.add(jp.amemaru.lostconnection.tower.nexus.NexusService.OBSERVATORY_OPEN);
            jp.amemaru.lostconnection.tower.nexus.NexusService.reconcile(tower, def);
            check(helper, tower.getBlockState(door).isAir() && tower.getBlockState(recess).getValue(jp.amemaru.lostconnection.tower.nexus.NexusBlocks.MODE)
                    == jp.amemaru.lostconnection.tower.nexus.NexusBlocks.FILLED, n + "階：石板がはまっても、扉が開かないか、くぼみに石板が見えません");
            use(helper, tower, player, def.world(summoning.pos()), "召喚記録の台座");
            check(helper, data.getStory().has(summoning.flag()) && story.has(jp.amemaru.lostconnection.tower.nexus.NexusService.SUMMON_TRUTH),
                    "召喚記録の台座：記録を受け取れないか、召喚の真相の物語フラグが立ちません");
            for (FloorFeatures.Relic relic : def.features().relics()) {
                if (relic.id().startsWith("observation_")) {
                    use(helper, tower, player, def.world(relic.pos()), "観測記録の板 " + relic.id());
                    check(helper, data.getStory().has(relic.flag()), "観測記録の板 " + relic.id() + "：記録を受け取れません");
                }
            }
            player.getInventory().clearContent();
        });
    }

    /**
     * 16階：光の橋。灯の橋の台に立ち続けると（仮の人はひとりなので、ひとりの橋。仮の人は階の人の一覧にいないので、橋の処理を人を
     * 渡して呼ぶ）、橋が架かって床が伸び、天門の枠の灯がともる。灯がそろうと、鍵穴が金に光る。鍵がないと何も起きない。ギルドの鍵を
     * 持って鍵穴を右クリックすると、天門の場面が始まり、見終えると天門が開く。古い管理室の端末で、NULLの起動記録を受け取れる。
     */
    private static void sky(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Sky sky = def.features().sky();
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        seq.thenExecute(() -> {
            check(helper, sky != null && sky.gate() != null && sky.required().size() == 4, n + "階の光の橋・天門がありません");
            check(helper, !jp.amemaru.lostconnection.tower.sky.SkyService.allLit(server, def), n + "階：何もしていないのに、天門の灯がそろっています");
            long now = tower.getGameTime() + 1;
            for (FloorFeatures.LightBridge bridge : sky.required()) {
                BlockPos a = def.world(bridge.a());
                int total = 0;
                for (FloorFeatures.Door box : bridge.deck()) {
                    BlockPos min = def.world(box.min());
                    BlockPos max = def.world(box.max());
                    total += (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
                    for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
                        for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
                            tower.getChunk(cx, cz);
                        }
                    }
                }
                BlockPos lamp = def.world(bridge.lamp());
                tower.getChunk(lamp.getX() >> 4, lamp.getZ() >> 4);
                tower.getChunk(a.getX() >> 4, a.getZ() >> 4);
                use(helper, tower, player, a, bridge.name() + "の台");
                player.setPos(a.getX() + 0.5, a.getY() + 0.25, a.getZ() + 0.5);
                int calls = 0;
                while (!jp.amemaru.lostconnection.tower.sky.SkyService.isRaised(def, bridge.id()) && calls < sky.soloHoldSeconds() * 10 + 4) {
                    jp.amemaru.lostconnection.tower.sky.SkyService.testTickBridge(server, def, bridge.id(), List.of(player), now);
                    now += 2;
                    calls++;
                }
                check(helper, jp.amemaru.lostconnection.tower.sky.SkyService.isRaised(def, bridge.id()),
                        bridge.name() + "：台に立ち続けても、ひとりの橋が架かりません");
                for (int i = 0; i < 400 && jp.amemaru.lostconnection.tower.sky.SkyService.testPlaced(def, bridge.id()) < total; i++) {
                    jp.amemaru.lostconnection.tower.sky.SkyService.testTickBridge(server, def, bridge.id(), List.of(player), now);
                    now += 2;
                }
                BlockPos deck = def.world(bridge.deck().get(0).min());
                check(helper, tower.getBlockState(deck).is(jp.amemaru.lostconnection.core.registry.ModBlocks.LIGHT_BRIDGE.get()),
                        bridge.name() + "：橋が架かったのに、床が伸びません " + local(bridge.deck().get(0).min()));
                check(helper, tower.getBlockState(lamp).is(net.minecraft.world.level.block.Blocks.PEARLESCENT_FROGLIGHT),
                        bridge.name() + "：橋が架かったのに、天門の灯がともりません");
            }
            check(helper, jp.amemaru.lostconnection.tower.sky.SkyService.allLit(server, def), n + "階：灯の橋をすべて架けても、天門の灯がそろいません");
            BlockPos keyhole = def.world(sky.gate().keyhole());
            BlockPos door = def.world(sky.gate().door().min());
            tower.getChunk(keyhole.getX() >> 4, keyhole.getZ() >> 4);
            tower.getChunk(door.getX() >> 4, door.getZ() >> 4);
            jp.amemaru.lostconnection.tower.sky.SkyService.reconcile(tower, def);
            check(helper, tower.getBlockState(keyhole).getValue(jp.amemaru.lostconnection.tower.sky.SkyBlocks.MODE)
                    == jp.amemaru.lostconnection.tower.sky.SkyBlocks.READY, n + "階：天門の灯がそろっても、鍵穴が金に光りません");
            // 鍵がない：何も起きない
            player.getInventory().clearContent();
            use(helper, tower, player, keyhole, "天門の鍵穴（鍵なし）");
            check(helper, !jp.amemaru.lostconnection.story.StoryEventManager.isPlaying(player), "天門の鍵穴：ギルドの鍵がないのに、天門の場面が始まりました");
            // ギルドの鍵を持って触れる：天門の場面。見終えると開く
            player.getInventory().add(new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("guild_key"))));
            use(helper, tower, player, keyhole, "天門の鍵穴");
            check(helper, jp.amemaru.lostconnection.story.StoryEventManager.isPlaying(player)
                    && jp.amemaru.lostconnection.tower.sky.SkyService.GATE_EVENT.equals(jp.amemaru.lostconnection.story.StoryEventManager.eventOf(player)),
                    "天門の鍵穴：灯がそろい、ギルドの鍵を持って触れても、天門の場面が始まりません");
            jp.amemaru.lostconnection.story.StoryEventManager.onSceneDone(player, jp.amemaru.lostconnection.story.StoryEventManager.sceneOf(player));
            check(helper, jp.amemaru.lostconnection.story.StoryState.get(server).has(jp.amemaru.lostconnection.tower.sky.SkyService.HEAVEN_GATE),
                    "天門の場面を見終えても、天門の物語フラグが立ちません");
            jp.amemaru.lostconnection.tower.sky.SkyService.reconcile(tower, def);
            check(helper, tower.getBlockState(door).isAir() && tower.getBlockState(keyhole).getValue(jp.amemaru.lostconnection.tower.sky.SkyBlocks.MODE)
                    == jp.amemaru.lostconnection.tower.sky.SkyBlocks.OPEN, n + "階：天門の場面を見終えても、天門が開かないか、鍵穴が白く光りません");
            // 古い管理室の端末：NULLの起動記録
            FloorFeatures.Relic boot = def.features().relic("null_boot");
            check(helper, boot != null, n + "階：NULLの起動記録の端末がありません");
            use(helper, tower, player, def.world(boot.pos()), "古い管理室の端末");
            check(helper, data.getStory().has(boot.flag()), "古い管理室の端末：NULLの起動記録を受け取れません");
            player.getInventory().clearContent();
        });
    }

    /**
     * 17階：記憶の花。仮の人はひとりなので、つぼみの門の水盤のそばでしゃがみ続けて、花を咲かせる（仮の人は階の人の一覧にいないので、
     * 水盤の処理を人を渡して呼ぶ）。はじめ・西・東・北の門を開けても、大つぼみの門はまだ閉じている（階じゅうの花が足りない）。
     * 大つぼみの門の水盤で咲かせて、階じゅうの花がそろうと開く。開いた門の扉は空き、水盤は光り、咲いた花が並ぶ。記憶の花に触れると、
     * その記憶が流れる（ブロックは変わらない）。庭師の道具小屋と管理者の東屋の古い記録を受け取れる。
     */
    private static void garden(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Garden garden = def.features().garden();
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        seq.thenExecute(() -> {
            check(helper, garden != null && garden.great() != null && garden.gates().size() == 5, n + "階のつぼみの門がありません");
            check(helper, !jp.amemaru.lostconnection.tower.garden.GardenService.greatOpen(server, def),
                    n + "階：何もしていないのに、大つぼみの門が開いています");
            long now = tower.getGameTime() + 1;
            player.setShiftKeyDown(true);
            for (FloorFeatures.BudGate gate : garden.gates()) {
                BlockPos basin = def.world(gate.basin());
                BlockPos door = def.world(gate.door().min());
                tower.getChunk(basin.getX() >> 4, basin.getZ() >> 4);
                tower.getChunk(door.getX() >> 4, door.getZ() >> 4);
                for (BlockPos spot : gate.blooms()) {
                    BlockPos at = def.world(spot);
                    tower.getChunk(at.getX() >> 4, at.getZ() >> 4);
                }
                if (gate.total()) {
                    check(helper, !jp.amemaru.lostconnection.tower.garden.GardenService.greatOpen(server, def),
                            n + "階：まわりの4つの門を開けただけで、大つぼみの門が開きました");
                }
                player.setPos(basin.getX() + 1.5, basin.getY(), basin.getZ() + 0.5);
                int calls = 0;
                while (!jp.amemaru.lostconnection.tower.garden.GardenService.openToday(server, def, gate.id()) && calls < 3000) {
                    jp.amemaru.lostconnection.tower.garden.GardenService.testTickBasins(server, def, List.of(player), now);
                    now += 2;
                    calls++;
                }
                check(helper, jp.amemaru.lostconnection.tower.garden.GardenService.openToday(server, def, gate.id()),
                        gate.name() + "：水盤のそばでしゃがみ続けても、門が開きません");
                jp.amemaru.lostconnection.tower.garden.GardenService.reconcile(tower, def);
                check(helper, tower.getBlockState(door).isAir(), gate.name() + "：門が開いたのに、扉が消えません " + local(gate.door().min()));
                check(helper, tower.getBlockState(basin).getValue(jp.amemaru.lostconnection.tower.garden.GardenBlocks.OPEN),
                        gate.name() + "：門が開いたのに、水盤が光りません");
                check(helper, tower.getBlockState(def.world(gate.blooms().get(0))).is(jp.amemaru.lostconnection.core.registry.ModBlocks.BLOOM_FLOWER.get()),
                        gate.name() + "：花が咲いたのに、門のそばに咲いた花が並びません " + local(gate.blooms().get(0)));
            }
            player.setShiftKeyDown(false);
            check(helper, jp.amemaru.lostconnection.tower.garden.GardenService.greatOpen(server, def),
                    n + "階：すべてのつぼみの門を開けても、大つぼみの門が開きません");
            // 記憶の花に触れる：記憶が流れる（ブロックは変わらない）
            FloorFeatures.MemoryFlower ancient = garden.flowers().stream()
                    .filter(f -> FloorFeatures.MemoryFlower.ANCIENT.equals(f.kind())).findFirst().orElse(null);
            check(helper, ancient != null, n + "階：古代の人々の記憶の花がありません");
            BlockPos flower = def.world(ancient.pos());
            BlockState before = tower.getBlockState(flower);
            use(helper, tower, player, flower, "記憶の花");
            check(helper, tower.getBlockState(flower) == before, "記憶の花に触れると、ブロックが変わりました");
            // 古い記録（庭師のメモ・NULLの観察記録）
            for (FloorFeatures.Relic relic : def.features().relics()) {
                use(helper, tower, player, def.world(relic.pos()), "古い記録の台 " + relic.id());
                check(helper, data.getStory().has(relic.flag()), "古い記録の台 " + relic.id() + "：記録を受け取れません");
            }
            player.getInventory().clearContent();
        });
    }

    /**
     * 18階：誓いの碑。仮の人はひとりなので、4つの祠を順にまわって欠片を受け取り、碑にはめる（仮の人は階の人の一覧にいないので、
     * ひとりとみなされ、いくつでもはめられる）。はめると、はめる所がうまり、祠は消える。4つはめると、誓いの文が完成して至聖所の扉が
     * 開く。天秤の扉：ひとりで、床の皿に乗ってから、重さの向きを変えて天井の皿へ（10秒のうち）。逆さの回廊：床の紋でしゃがむと、
     * 天井へ落ちる。古い記録の台（創設者たちの誓い・最終断絶の計画書）を受け取れる。
     */
    private static void sanctum(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        seq.thenExecute(() -> {
            check(helper, sanctum != null && sanctum.phrases().size() == 4 && sanctum.door() != null, n + "階の誓いの碑がありません");
            check(helper, !jp.amemaru.lostconnection.tower.sanctum.SanctumService.oathComplete(server, def), n + "階：何もしていないのに、誓いの文が完成しています");
            // 12月7日：自動テストの人は、まわりの区画を読み込まない（扉と皿は、読み込まれている区画だけ開け閉めする。遊ぶ人のそばは
            // 読み込まれている）。至聖所の扉・天秤の皿と扉の区画を、この確かめの間だけ読み込んでおく（17階のつぼみの門と同じ）
            loadBox(tower, def.world(sanctum.door().min()), def.world(sanctum.door().max()));
            for (FloorFeatures.Balance b : sanctum.balances()) {
                loadBox(tower, def.world(b.floor()), def.world(b.floor()));
                loadBox(tower, def.world(b.ceiling()), def.world(b.ceiling()));
                loadBox(tower, def.world(b.door().min()), def.world(b.door().max()));
            }
            for (FloorFeatures.OathPhrase phrase : sanctum.phrases()) {
                BlockPos shrine = def.world(phrase.shrine());
                BlockPos slot = def.world(phrase.slot());
                jp.amemaru.lostconnection.tower.sanctum.SanctumService.clearLive();
                use(helper, tower, player, shrine, "欠片の祠 " + phrase.id());
                check(helper, phrase.id().equals(jp.amemaru.lostconnection.tower.sanctum.OathFragmentItem.phrase(
                        jp.amemaru.lostconnection.tower.sanctum.OathFragmentItem.find(player))), "欠片の祠 " + phrase.id() + "：欠片を受け取れません");
                jp.amemaru.lostconnection.tower.sanctum.SanctumService.clearLive();
                use(helper, tower, player, slot, "欠片をはめる所 " + phrase.id());
                check(helper, jp.amemaru.lostconnection.tower.sanctum.SanctumService.Data.get(server).isInserted(n, phrase.id()), "欠片 " + phrase.id() + "：碑にはまりません");
                check(helper, tower.getBlockState(slot).getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.FILLED), "欠片 " + phrase.id() + "：はめる所がうまりません");
                check(helper, !tower.getBlockState(shrine).getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.LIT), "欠片 " + phrase.id() + "：はまったのに、祠が光ったままです");
            }
            // 12月7日：碑の下の2つのはめる所は、防衛の祭壇（碑そのもの）のすぐそば。右クリックが祭壇に横取りされない
            for (jp.amemaru.lostconnection.tower.FloorRoute.Defense defense : def.features().route().defenses()) {
                jp.amemaru.lostconnection.tower.RouteService.DefenseState state = jp.amemaru.lostconnection.tower.RouteService.defenseState(def, defense.id());
                check(helper, state == null || !state.running(), defense.name() + "：碑のはめる所を右クリックしたら、防衛のできごとが始まりました");
                jp.amemaru.lostconnection.tower.RouteService.clearDefense(tower, def, defense.id());
            }
            check(helper, jp.amemaru.lostconnection.tower.sanctum.SanctumService.oathComplete(server, def), n + "階：4つの欠片をはめても、誓いの文が完成しません");
            check(helper, tower.getBlockState(def.world(sanctum.door().min())).isAir(), n + "階：誓いの文が完成しても、至聖所の扉が開きません");
            // 天秤の扉（ひとり）
            FloorFeatures.Balance balance = sanctum.balances().get(0);
            long now = tower.getGameTime() + 1;
            Vec3 floorPlate = Vec3.atBottomCenterOf(def.world(balance.floor()));
            Vec3 ceilPlate = Vec3.atBottomCenterOf(def.world(balance.ceiling())).add(0.0, 1.0 - 1.8, 0.0);
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.testSetReversed(player, false);
            player.setPos(floorPlate.x, floorPlate.y, floorPlate.z);
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.testTickBalances(server, def, List.of(player), now);
            check(helper, tower.getBlockState(def.world(balance.floor())).getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.LIT), balance.name() + "：床の皿に乗っても、皿が光りません");
            check(helper, !tower.getBlockState(def.world(balance.door().min())).isAir(), balance.name() + "：床の皿だけで開きました");
            now += 40;
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.testSetReversed(player, true);
            player.setPos(ceilPlate.x, ceilPlate.y, ceilPlate.z);
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.testTickBalances(server, def, List.of(player), now);
            check(helper, tower.getBlockState(def.world(balance.door().min())).isAir(), balance.name() + "：床の皿から天井の皿へ行っても、扉が開きません");
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.testSetReversed(player, false);
            // 逆さの回廊
            BlockPos glyph = sanctum.gravity().floorGlyphs().get(0);
            Vec3 at = Vec3.atBottomCenterOf(def.world(glyph));
            player.setPos(at.x, at.y, at.z);
            player.setShiftKeyDown(false);
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.tickGravity(tower, def, sanctum, player, now + 20);
            player.setShiftKeyDown(true);
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.tickGravity(tower, def, sanctum, player, now + 21);
            check(helper, jp.amemaru.lostconnection.tower.sanctum.SanctumService.reversed(player), n + "階：床の天秤の紋でしゃがんでも、天井へ落ちません " + local(glyph));
            player.setShiftKeyDown(false);
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.testSetReversed(player, false);
            player.removeEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            // 古い記録（創設者たちの誓い・最終断絶の計画書）
            for (FloorFeatures.Relic relic : def.features().relics()) {
                use(helper, tower, player, def.world(relic.pos()), "古い記録の台 " + relic.id());
                check(helper, data.getStory().has(relic.flag()), "古い記録の台 " + relic.id() + "：記録を受け取れません");
            }
            player.getInventory().clearContent();
        });
    }

    /**
     * 19階：循環路の再接続を、遊ぶ人と同じ手順で（糸の泉を右クリックして光の糸を受け取る・橋の上に立つと守り霊が付く・結節を右クリックして
     * つなぐ）。封印に要る本数をつなぐと、封印の条件がそろう。糸は橋を外れるとほどけ、断ちの刃は守り霊が一度だけ受け止める。古い記録の台。
     */
    private static void core(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.Core core = def.features().core();
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        seq.thenExecute(() -> {
            check(helper, core != null && core.circuits().size() == 8 && core.gates().size() == 4 && core.door() != null && core.need() == 4,
                    n + "階の循環路8本・門4つ・中枢の扉がありません");
            check(helper, !jp.amemaru.lostconnection.tower.core.CoreService.enough(server, def), n + "階：何もしていないのに、循環路がつながっています");
            // 自動テストの人は、まわりの区画を読み込まない。泉と結節の区画を、この確かめの間だけ読み込んでおく（18階と同じ）
            loadBox(tower, def.world(core.door().min()), def.world(core.door().max()));
            player.getInventory().clearContent();
            for (int i = 0; i < core.need(); i++) {
                FloorFeatures.Circuit c = core.circuits().get(i);
                loadBox(tower, def.world(c.well()), def.world(c.well()));
                loadBox(tower, def.world(c.node()), def.world(c.node()));
                jp.amemaru.lostconnection.tower.core.CoreService.clearLive();
                use(helper, tower, player, def.world(c.well()), "糸の泉 " + c.id());
                check(helper, c.id().equals(jp.amemaru.lostconnection.tower.core.CoreService.carrying(player)), "糸の泉 " + c.id() + "：光の糸を受け取れません");
                // 橋のまん中に立つ：糸はほどけず、守り霊が付く
                BlockPos node = def.world(c.node());
                Vec3 mid = def.originVec().add(c.from().add(c.to()).scale(0.5));
                player.setPos(mid.x, node.getY() + 0.1, mid.z);
                loadBox(tower, BlockPos.containing(mid), BlockPos.containing(mid));
                jp.amemaru.lostconnection.tower.core.CoreService.testTickCarriers(tower, def, List.of(player));
                check(helper, c.id().equals(jp.amemaru.lostconnection.tower.core.CoreService.carrying(player)), "循環路 " + c.id() + "：橋の上なのに、糸がほどけました");
                if (i == 0) {
                    // 断ちの刃：はじめの一度は守り霊が受け止める（守り霊がいれば）。二度目は糸が切れる
                    if (jp.amemaru.lostconnection.tower.core.CoreService.spiritOf(player) != null) {
                        check(helper, !jp.amemaru.lostconnection.tower.core.CoreService.cutBy(player)
                                && !jp.amemaru.lostconnection.tower.core.CoreService.carrying(player).isEmpty(), "守り霊が、断ちの刃を受け止めません");
                    }
                    check(helper, jp.amemaru.lostconnection.tower.core.CoreService.cutBy(player)
                            && jp.amemaru.lostconnection.tower.core.CoreService.carrying(player).isEmpty(), "断ちの刃に二度当たっても、糸が切れません");
                    jp.amemaru.lostconnection.tower.core.CoreService.clearLive();
                    use(helper, tower, player, def.world(c.well()), "糸の泉 " + c.id() + "（受け取り直す）");
                    check(helper, c.id().equals(jp.amemaru.lostconnection.tower.core.CoreService.carrying(player)), "糸の泉 " + c.id() + "：受け取り直せません");
                }
                jp.amemaru.lostconnection.tower.core.CoreService.clearLive();
                use(helper, tower, player, node, "結節 " + c.id());
                check(helper, jp.amemaru.lostconnection.tower.core.CoreService.connected(server, def, c.id()), "循環路 " + c.id() + "：結節に結んでも、つながりません");
                check(helper, jp.amemaru.lostconnection.tower.core.CoreService.carrying(player).isEmpty(), "循環路 " + c.id() + "：つないだのに、糸が手に残っています");
                check(helper, tower.getBlockState(node).getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT)
                        && !tower.getBlockState(def.world(c.well())).getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT),
                        "循環路 " + c.id() + "：つながったのに、結節が光らないか、泉が光ったままです");
            }
            check(helper, jp.amemaru.lostconnection.tower.core.CoreService.enough(server, def), n + "階：" + core.need() + "本つないでも、封印の条件がそろいません");
            // 糸は、橋を外れるとほどける
            FloorFeatures.Circuit last = core.circuits().get(core.circuits().size() - 1);
            loadBox(tower, def.world(last.well()), def.world(last.well()));
            jp.amemaru.lostconnection.tower.core.CoreService.clearLive();
            use(helper, tower, player, def.world(last.well()), "糸の泉 " + last.id());
            check(helper, last.id().equals(jp.amemaru.lostconnection.tower.core.CoreService.carrying(player)), "糸の泉 " + last.id() + "：光の糸を受け取れません");
            Vec3 away = def.world(def.bossRoom().arenaCenter());
            player.setPos(away.x, away.y, away.z);
            jp.amemaru.lostconnection.tower.core.CoreService.testTickCarriers(tower, def, List.of(player));
            check(helper, jp.amemaru.lostconnection.tower.core.CoreService.carrying(player).isEmpty(), n + "階：橋を外れても、光の糸がほどけません");
            // 古い記録（リンク・コアの声）
            for (FloorFeatures.Relic relic : def.features().relics()) {
                use(helper, tower, player, def.world(relic.pos()), "古い記録の台 " + relic.id());
                check(helper, data.getStory().has(relic.flag()), "古い記録の台 " + relic.id() + "：記録を受け取れません");
            }
            player.getInventory().clearContent();
            jp.amemaru.lostconnection.tower.core.CoreService.clearLive();
        });
    }

    /**
     * 12月7日（20階）：最終決戦の戦場。四つの環の足場とコアの間と降り口が、本当に歩ける床で、奈落に落ちると近い足場へ戻る。決戦の外では、
     * 静寂の環の鳴らない鐘を鳴らしても、だれも聞いていない。
     */
    private static void finale(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        int n = def.number();
        FloorFeatures.Finale f = def.features().finale();
        seq.thenExecute(() -> {
            check(helper, f != null && f.rings().size() == 4, n + "階の四つの環の足場がありません");
            List<FloorDef.Spot> spots = new ArrayList<>(List.of(f.arrival(), f.hall()));
            for (FloorFeatures.Ring ring : f.rings()) {
                spots.add(ring.arrive());
            }
            for (FloorDef.Spot spot : spots) {
                BlockPos at = def.world(BlockPos.containing(spot.pos()));
                loadBox(tower, at, at);
                check(helper, !tower.getBlockState(at.below()).getCollisionShape(tower, at.below()).isEmpty()
                        && tower.getBlockState(at).getCollisionShape(tower, at).isEmpty(), n + "階：着く所 " + local(at) + " が、立てる床ではありません");
            }
            // 環の足場の上で落ちると、その足場の着く所へ戻る（決戦の外）
            for (FloorFeatures.Ring ring : f.rings()) {
                Vec3 fell = def.world(ring.center()).add(0.0, -40.0, 0.0);
                player.setPos(fell.x, fell.y, fell.z);
                FloorDef.Spot back = jp.amemaru.lostconnection.tower.finale.FinaleService.rescueSpot(player, def);
                check(helper, back != null && back.pos().distanceTo(ring.arrive().pos()) < 0.01, ring.name() + "の下で落ちても、"
                        + ring.name() + "の足場へ戻りません");
            }
            List<BlockPos> bells = def.features().bossMarks("bells");
            loadBox(tower, def.world(bells.get(0)), def.world(bells.get(0)));
            use(helper, tower, player, def.world(bells.get(0)), "静寂の環の鳴らない鐘");
        });
    }

    private static void throne(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player,
                               PlayerData data) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        FloorFeatures.MemoryLamps lamps = def.features().memoryLamps();
        seq.thenExecute(() -> {
            check(helper, lamps != null && lamps.lamps().size() == 5 && lamps.groups().size() == 1 && lamps.braziers().size() == 6,
                    n + "階の記憶の灯・灯の組・温もりの灯の台の数が違います");
            check(helper, !jp.amemaru.lostconnection.tower.throne.MemoryLampService.allOpen(server, def),
                    n + "階：何もしていないのに、忘却の大門が開いています");
            jp.amemaru.lostconnection.tower.throne.MemoryLampService.resetProgress();
            // 記憶の灯を右クリックすると、ともし方が読める
            use(helper, tower, player, def.world(lamps.lamps().get(0).pos()), "記憶の灯 " + lamps.lamps().get(0).id());
            // 扉の灯：ひとりで立つと8秒（160 tick）でともり、扉が開く
            for (FloorFeatures.MemoryLamp lamp : lamps.lamps()) {
                if (!lamp.group().isEmpty()) {
                    continue;
                }
                int ticks = standAtLamp(tower, def, lamp, player);
                check(helper, ticks > 0, lamp.name() + "：ひとりで立っても、ともりません");
                check(helper, ticks >= 155 && ticks <= 165, lamp.name() + "：ひとりなのに " + ticks + " tick でともりました（8秒のはず）");
                check(helper, lampLit(tower, def, lamp), lamp.name() + "：ともったのに、灯のブロックが明るくなりません");
                if (lamp.opens() != null) {
                    BlockPos at = def.world(lamp.opens().min());
                    check(helper, tower.getBlockState(at).getCollisionShape(tower, at).isEmpty(), lamp.name() + "：ともったのに、扉が開きません "
                            + local(lamp.opens().min()));
                }
            }
            // 三つの灯の広場：組の灯を順にともす。そろうまでは大門は閉じていて、そろうと開く
            List<FloorFeatures.MemoryLamp> members = lamps.lampsOf(lamps.groups().get(0).id());
            check(helper, members.size() == 3, "三つの灯の広場の灯が " + members.size() + " つ（3つのはず）");
            FloorFeatures.LampGroup group = lamps.groups().get(0);
            for (int i = 0; i < members.size(); i++) {
                check(helper, standAtLamp(tower, def, members.get(i), player) > 0, members.get(i).name() + "：ひとりで立っても、ともりません");
                boolean open = jp.amemaru.lostconnection.tower.throne.MemoryLampService.allOpen(server, def);
                check(helper, open == (i == members.size() - 1), "三つの灯の広場：" + (i + 1) + " つ目の灯で、大門の開き方がおかしい（" + open + "）");
                if (i == 0) {
                    // 組の灯は、しばらくだけともる（ひとりのときは長く。ほかの灯がそろわなければ消える）
                    long now = tower.getGameTime();
                    int window = Math.max(group.litSeconds(), group.soloLitSeconds());
                    check(helper, jp.amemaru.lostconnection.tower.throne.MemoryLampService.litNow(server, def, members.get(0), now)
                                    && !jp.amemaru.lostconnection.tower.throne.MemoryLampService.litNow(server, def, members.get(0),
                                    now + (window + 1) * 20L),
                            members.get(0).name() + "：組の灯が、しばらくだけともるようになっていません");
                }
            }
            BlockPos gateAt = def.world(group.opens().min());
            check(helper, tower.getBlockState(gateAt).getCollisionShape(tower, gateAt).isEmpty(), group.name() + "：灯がそろったのに開きません");
            for (FloorFeatures.MemoryLamp member : members) {
                check(helper, lampLit(tower, def, member), member.name() + "：大門が開いたのに、灯が明るくなりません");
            }
            // 温もりの灯の台：右クリックで灯を手に取る（1つまで）
            player.getInventory().clearContent();
            FloorFeatures.Brazier brazier = lamps.braziers().get(0);
            use(helper, tower, player, def.world(brazier.pos()), "温もりの灯の台");
            use(helper, tower, player, def.world(brazier.pos()), "温もりの灯の台（2回目）");
            Item lantern = jp.amemaru.lostconnection.tower.throne.WarmthService.lanternItem();
            check(helper, lantern != null && player.getInventory().countItem(lantern) == 1, "温もりの灯の台：灯が1つだけ持ち物に入りません（"
                    + (lantern == null ? -1 : player.getInventory().countItem(lantern)) + "）");
            check(helper, jp.amemaru.lostconnection.tower.throne.WarmthService.carrying(player), "温もりの灯を持っているのに、運んでいることになりません");
            player.getInventory().clearContent();
            // 玉座の座：書簡を持たずに触れると読めるだけ。9階の女王の書簡を持って触れると、届けた印がつく
            BlockPos seat = def.world(def.features().bossMarks("seat").get(0));
            for (int k = 1; k <= 3; k++) {
                data.getStory().remove(jp.amemaru.lostconnection.tower.throne.ThroneService.deliveredFlag(k));
            }
            data.getStory().remove(jp.amemaru.lostconnection.tower.throne.ThroneService.QUEEN_BEATEN);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(helper, tower, player, seat, "玉座の座（書簡なし）");
            check(helper, jp.amemaru.lostconnection.tower.throne.ThroneService.delivered(data) == 0, "玉座の座：書簡を持たないのに、届けたことになりました");
            Item letter = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("queen_letter_1"));
            check(helper, letter != null, "女王の書簡（1通目）の品がありません");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(letter));
            use(helper, tower, player, seat, "玉座の座（書簡）");
            check(helper, data.getStory().has(jp.amemaru.lostconnection.tower.throne.ThroneService.deliveredFlag(1)),
                    "玉座の座：書簡を届けても、印がつきません");
            check(helper, player.getMainHandItem().isEmpty(), "玉座の座：届けた書簡が手から消えません");
            data.getStory().remove(jp.amemaru.lostconnection.tower.throne.ThroneService.deliveredFlag(1));
            // 通信の装置：女王を倒すまでは凍りついて動かない。倒したあとは、NULLの通信記録を受け取る
            for (FloorFeatures.Relic relic : def.features().relics()) {
                data.getStory().remove(relic.flag());
                if (relic.requires() != null) {
                    data.getStory().remove(relic.requires());
                    use(helper, tower, player, def.world(relic.pos()), "通信の装置（女王の前）");
                    check(helper, !data.getStory().has(relic.flag()), "通信の装置：女王を倒す前なのに、記録を受け取れました");
                    data.getStory().add(relic.requires());
                }
                use(helper, tower, player, def.world(relic.pos()), "通信の装置");
                check(helper, data.getStory().has(relic.flag()), "通信の装置：女王のあとなのに、記録を受け取れません");
                data.getStory().remove(relic.flag());
                if (relic.requires() != null) {
                    data.getStory().remove(relic.requires());
                }
            }
            player.getInventory().clearContent();
        });
    }

    /** 灯のそばに立ちつづける（5 tick ずつ。ともるまで。最大20秒）。ともるまでの tick（ともらなければ -1）。 */
    private static int standAtLamp(ServerLevel tower, FloorDef def, FloorFeatures.MemoryLamp lamp, FakePlayer player) {
        BlockPos at = def.world(lamp.pos());
        player.setPos(at.getX() + 1.5, at.getY(), at.getZ() + 0.5);
        for (int ticks = 5; ticks <= 400; ticks += 5) {
            if (jp.amemaru.lostconnection.tower.throne.MemoryLampService.hold(tower, def, lamp, List.of(player), 5)) {
                return ticks;
            }
        }
        return -1;
    }

    private static boolean lampLit(ServerLevel tower, FloorDef def, FloorFeatures.MemoryLamp lamp) {
        BlockState state = tower.getBlockState(def.world(lamp.pos()));
        return state.getBlock() instanceof jp.amemaru.lostconnection.tower.throne.ThroneBlocks.MemoryLamp
                && state.getValue(jp.amemaru.lostconnection.tower.throne.ThroneBlocks.LIT);
    }

    private static boolean restored(ServerLevel tower, FloorDef def, FloorFeatures.Portrait portrait) {
        BlockState state = tower.getBlockState(def.world(portrait.pos()));
        return state.getBlock() instanceof jp.amemaru.lostconnection.tower.castle.CastleBlocks.Portrait
                && state.getValue(jp.amemaru.lostconnection.tower.castle.CastleBlocks.RESTORED);
    }

    // ---------------------------------------------------------------- 1階のボスの広間（11月30日）

    /**
     * 11月30日：1階のボスの広間の床に、苔むした立石（4・5・6本）を立てて戻す。突進で1本だけ砕ける。大地裂きの光る裂け目を
     * 走らせて戻す（実際の広間の床で。ボスの技の当たり方は {@link VeldhornGameTests}）。
     */
    private static void veldhornArena(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def) {
        seq.thenExecute(() -> {
            FloorDef.BossRoomDef room = def.bossRoom();
            check(helper, room != null, "1階にボスの部屋がありません");
            Vec3 center = def.world(room.arenaCenter());
            jp.amemaru.lostconnection.enemy.boss.Veldhorn boss = jp.amemaru.lostconnection.core.registry.ModEntities.VELDHORN.get()
                    .create(tower);
            check(helper, boss != null, "ヴェルドホーンを作れません");
            boss.moveTo(center.x, center.y, center.z, 0.0F, 0.0F);
            tower.addFreshEntity(boss);
            try {
                for (int n = 4; n <= 6; n++) {
                    int placed = boss.placeStones(tower, center, n);
                    check(helper, placed == n, n + "本の立石のうち、" + placed + "本しか立ちません（広間の床か上に何かある）");
                    List<BlockPos> cells = new ArrayList<>();
                    for (jp.amemaru.lostconnection.enemy.boss.Veldhorn.Stone stone : boss.stones()) {
                        check(helper, stone.cells().size() >= 14, "立石のブロックが足りません：" + stone.cells().size() + " " + stone.base());
                        BlockPos floor = stone.base().below();
                        check(helper, !tower.getBlockState(floor).isAir(), "立石の下が床ではありません " + floor);
                        cells.addAll(stone.cells());
                    }
                    boss.restoreArena(tower);
                    for (BlockPos pos : cells) {
                        check(helper, tower.getBlockState(pos).isAir(), "戻したのに、立石のブロックが残っています " + pos);
                    }
                }
                boss.placeStones(tower, center, 4);
                jp.amemaru.lostconnection.enemy.boss.Veldhorn.Stone first = boss.stones().get(0);
                List<BlockPos> firstCells = first.cells();
                check(helper, boss.breakStoneNear(first.center(), 1.0) && boss.stones().size() == 3, "突進を当てた立石が砕けません");
                for (BlockPos pos : firstCells) {
                    check(helper, tower.getBlockState(pos).isAir(), "砕けた立石のブロックが残っています " + pos);
                }
                // 大地裂き：光る裂け目（床のブロックを変える）を走らせ、戻す
                java.util.Map<BlockPos, BlockState> before = new java.util.HashMap<>();
                for (int dx = -24; dx <= 24; dx++) {
                    for (int dz = -24; dz <= 24; dz++) {
                        BlockPos pos = BlockPos.containing(center.x + dx, center.y - 1.0, center.z + dz);
                        before.put(pos, tower.getBlockState(pos));
                    }
                }
                boss.splitGroundForTest();
                check(helper, boss.crackCount() >= 20, "光る裂け目が短すぎます：" + boss.crackCount());
                boss.restoreArena(tower);
                check(helper, boss.crackCount() == 0 && boss.stones().isEmpty(), "戻したのに、裂け目か立石が残っています");
                for (java.util.Map.Entry<BlockPos, BlockState> entry : before.entrySet()) {
                    check(helper, tower.getBlockState(entry.getKey()) == entry.getValue(), "裂け目を戻しても、床が元に戻りません " + entry.getKey());
                }
                // 11月30日（見直し）：ボスが戻さずに消えても（区画が閉じた・サーバーが止まった）、塔の記録から前のブロックに戻る
                net.minecraft.server.MinecraftServer server = tower.getServer();
                int kept = jp.amemaru.lostconnection.enemy.boss.TempBlocks.remembered(server);
                check(helper, kept == 0, "戻したのに、塔の記録にブロックが残っています：" + kept);
                boss.placeStones(tower, center, 4);
                List<BlockPos> leftStones = new ArrayList<>();
                for (jp.amemaru.lostconnection.enemy.boss.Veldhorn.Stone stone : boss.stones()) {
                    leftStones.addAll(stone.cells());
                }
                boss.splitGroundForTest();
                int changed = leftStones.size() + boss.crackCount();
                check(helper, jp.amemaru.lostconnection.enemy.boss.TempBlocks.remembered(server) == changed,
                        "立石と裂け目のブロックを、塔の記録に覚えていません：" + jp.amemaru.lostconnection.enemy.boss.TempBlocks.remembered(server)
                                + "／" + changed);
                check(helper, jp.amemaru.lostconnection.enemy.boss.TempBlocks.sweep(tower) == 0,
                        "ボスがいるのに、立石か裂け目を戻しました");
                boss.dropArenaForTest();
                boss.discard();
                int swept = jp.amemaru.lostconnection.enemy.boss.TempBlocks.sweep(tower);
                check(helper, swept == changed, "ボスが消えたあと、残った立石と裂け目を戻せません：" + swept + "／" + changed);
                check(helper, jp.amemaru.lostconnection.enemy.boss.TempBlocks.remembered(server) == 0, "戻したのに、塔の記録が残っています");
                for (BlockPos pos : leftStones) {
                    check(helper, tower.getBlockState(pos).isAir(), "ボスが消えたあと、立石のブロックが残っています " + pos);
                }
                for (java.util.Map.Entry<BlockPos, BlockState> entry : before.entrySet()) {
                    check(helper, tower.getBlockState(entry.getKey()) == entry.getValue(), "ボスが消えたあと、床が元に戻りません " + entry.getKey());
                }
            } finally {
                if (!boss.isRemoved()) {
                    boss.discard();
                }
            }
        });
    }

    /**
     * 11月30日（1階の道中）：実際の1階に、道標のたき火・石板・二・古い祈り場の覚え書きの石・ツノモフの柵があり、できごとの出る所と
     * 巣穴の前に立てる。できごとの敵（はぐれた子・光を帯びた狼）を今日の場所に出すと、床に立つ（落ちない）。
     * 2階も同じ（森番のたき火・森番の石板・森番の覚え書きの石・森番の小屋の囲い・灯だまり。子ギツネと灯を盗んだ迷い灯）。2階は、
     * 森番の隠し部屋へ、谷の底から古い管の口を通って歩いて入れることも確かめる。
     */
    private static void routeOnFloor(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def) {
        jp.amemaru.lostconnection.tower.FloorRoute route = def.features().route();
        java.util.List<jp.amemaru.lostconnection.enemy.AmemaruMob> spawned = new java.util.ArrayList<>();
        java.util.List<Double> startY = new java.util.ArrayList<>();
        seq.thenExecute(() -> {
            BlockPos fire = def.world(route.restSpots().get(0).pos());
            // 11月30日（10階）：10階の休み処は、青い魂のたき火（侍従の詰所・前庭のたき火）
            check(helper, tower.getBlockState(fire).is(net.minecraft.tags.BlockTags.CAMPFIRES), "道標のたき火がありません " + fire);
            for (FloorDef.Tablet tablet : route.tablets()) {
                BlockPos pos = def.world(tablet.pos());
                check(helper, tower.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CHISELED_STONE_BRICKS),
                        "石板「" + tablet.title() + "」の彫りの石がありません " + pos);
            }
            java.util.List<BlockPos> stands = new java.util.ArrayList<>();
            // 救助（1階・2階）：連れていく先の柵
            jp.amemaru.lostconnection.tower.FloorRoute.Rescue rescue = route.rescues().isEmpty() ? null : route.rescues().get(0);
            if (rescue != null) {
                net.minecraft.world.phys.AABB pen = rescue.pen();
                BlockPos corner = def.world(BlockPos.containing(pen.minX - 1, pen.minY, pen.minZ + 1));
                boolean fence = false;
                for (int dy = 0; dy <= 5; dy++) {
                    fence |= tower.getBlockState(corner.above(dy)).is(net.minecraft.tags.BlockTags.FENCES);
                }
                check(helper, fence, "できごとの柵がありません " + corner);
                stands.addAll(rescue.spots());
            }
            for (jp.amemaru.lostconnection.tower.FloorRoute.Chase chase : route.chases()) {
                stands.addAll(chase.spots());
                stands.add(chase.den());
            }
            // 時間つき（3階から）：ひとりで回せて、決まった秒数で閉じる水門。両はしの箱の足もとに立てる（水門が閉じているとき）
            for (jp.amemaru.lostconnection.tower.FloorRoute.Timed timed : route.timed()) {
                FloorFeatures.Floodgate gate = null;
                for (FloorFeatures.Floodgate g : def.features().floodgates()) {
                    if (g.id().equals(timed.gate())) {
                        gate = g;
                    }
                }
                check(helper, gate != null && gate.single() && gate.seconds() > 0,
                        "時間つきのできごと " + timed.id() + " の水門が、ひとりで回せて決まった秒数で閉じる水門ではありません");
                for (net.minecraft.world.phys.AABB end : timed.ends()) {
                    boolean stand = false;
                    for (int x = (int) Math.floor(end.minX); x < end.maxX && !stand; x++) {
                        for (int z = (int) Math.floor(end.minZ); z < end.maxZ && !stand; z++) {
                            BlockPos feet = def.world(new BlockPos(x, (int) Math.floor(end.minY), z));
                            stand = walkable(tower, feet);
                        }
                    }
                    check(helper, stand, "時間つきのできごと " + timed.id() + " のはしの箱に立てる所がありません " + end);
                }
            }
            for (BlockPos local : stands) {
                BlockPos feet = def.world(local);
                check(helper, tower.getBlockState(feet).getCollisionShape(tower, feet).isEmpty()
                        && tower.getBlockState(feet.above()).getCollisionShape(tower, feet.above()).isEmpty()
                        && !tower.getBlockState(feet.below()).getCollisionShape(tower, feet.below()).isEmpty(), "できごとの所に立てません " + local);
            }
            if (rescue != null) {
                jp.amemaru.lostconnection.enemy.AmemaruMob kid = jp.amemaru.lostconnection.tower.RouteService.spawnNow(tower, def, rescue.id(), null);
                check(helper, kid instanceof jp.amemaru.lostconnection.enemy.RescueKid r && r.isKid(), "救助の子が出ません");
                spawned.add(kid);
            }
            for (jp.amemaru.lostconnection.tower.FloorRoute.Chase chase : route.chases()) {
                jp.amemaru.lostconnection.enemy.AmemaruMob runner = jp.amemaru.lostconnection.tower.RouteService.spawnNow(tower, def, chase.id(), null);
                check(helper, runner instanceof jp.amemaru.lostconnection.enemy.DenRunner r && r.den() != null, "追跡の敵が出ません：" + chase.id());
                spawned.add(runner);
            }
            if (def.number() == 2) {
                hiddenRoomOpen(helper, tower, def, "森番の覚え書き", null);
            } else if (def.number() == 3) {
                // 3階：水車番の隠し部屋から、割れ目を抜けて、東の水車の間（木箱の山の北）へ歩いて出られる
                hiddenRoomOpen(helper, tower, def, "水車番の覚え書き", def.world(new BlockPos(400, 27, 316)));
            } else if (def.number() == 4) {
                // 4階：番獣の世話係の部屋から、割れ目を抜けて、聖獣の庭の高い段の南の地面へ歩いて出られる
                hiddenRoomOpen(helper, tower, def, "番獣の世話係の覚え書き", def.world(new BlockPos(140, 25, 215)));
            } else if (def.number() == 5) {
                // 5階：見張り番の部屋から、割れ目を抜けて、崩れた見張り台の西の床へ歩いて出られる
                hiddenRoomOpen(helper, tower, def, "見張り番の覚え書き", def.world(new BlockPos(437, 49, 476)));
            } else if (def.number() == 6) {
                // 6階：猟師の雪室から、掘り道を抜けて、北西の山の斜面の下の林へ歩いて出られる
                hiddenRoomOpen(helper, tower, def, "猟師の覚え書き", def.world(new BlockPos(45, 17, 155)));
            } else if (def.number() == 7) {
                // 7階：滝守りの隠れ間から、氷の滝の割れ目を抜けて、凍った滝の前の氷の上へ歩いて出られる
                hiddenRoomOpen(helper, tower, def, "滝守りの覚え書き", def.world(new BlockPos(594, 17, 432)));
            } else if (def.number() == 8) {
                // 8階：舟守りの床下の部屋から、段を上がって、入江の朽ちた舟小屋の戸口の外へ歩いて出られる
                hiddenRoomOpen(helper, tower, def, "舟守りの覚え書き", def.world(new BlockPos(278, 25, 659)));
            } else if (def.number() == 9) {
                // 9階：女王の抜け道の隠し戸を開けると、近衛長の控えの間から、南の戸を出て、東の壁ぞいの地面へ歩いて出られる
                check(helper, jp.amemaru.lostconnection.tower.castle.LineageService.openPassage(tower.getServer(), def, -1, null)
                        || jp.amemaru.lostconnection.tower.castle.LineageService.passageOpen(tower.getServer(), def, 1),
                        "女王の抜け道の隠し戸が開きません");
                jp.amemaru.lostconnection.tower.castle.LineageService.reconcile(tower, def);
                hiddenRoomOpen(helper, tower, def, "近衛長の覚え書き", def.world(new BlockPos(524, 31, 297)));
            }
            for (jp.amemaru.lostconnection.enemy.AmemaruMob mob : spawned) {
                startY.add(mob.getY());
            }
        }).thenIdle(20).thenExecute(() -> {
            for (int i = 0; i < spawned.size(); i++) {
                jp.amemaru.lostconnection.enemy.AmemaruMob mob = spawned.get(i);
                check(helper, mob.isAlive() && mob.getY() > startY.get(i) - 1.5, "できごとの敵が、床に立たずに落ちました：" + mob.getY());
                mob.discard();
            }
            jp.amemaru.lostconnection.tower.RouteService.clear(tower, def);
        });
    }

    /**
     * 11月30日（4階から）：かけら（置いたかけらは壁画のパネル。近くで拾える印・そろうと全文）と、防衛のできごと（祭壇を右クリックで
     * 始まり、敵の組が出て、持ちこたえるとごほうび。すぐには始め直せない。祭壇がすり切れるとしくじり）。
     */
    private static void fragmentsAndDefense(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        jp.amemaru.lostconnection.tower.FloorRoute route = def.features().route();
        PlayerData data = jp.amemaru.lostconnection.player.PlayerDataCapability.get(player).orElse(null);
        int day = jp.amemaru.lostconnection.progression.ProgressionData.currentDay(tower.getServer());
        seq.thenExecute(() -> {
            check(helper, data != null, "プレイヤーデータがありません");
            jp.amemaru.lostconnection.tower.FloorRoute.Fragments fragments = route.fragments();
            if (fragments != null) {
                for (int i = 0; i < fragments.pieces().size(); i++) {
                    data.getStory().remove(jp.amemaru.lostconnection.tower.RouteService.fragmentFlag(def, i));
                    BlockPos pos = fragments.pieces().get(i).pos();
                    if (pos != null) {
                        check(helper, tower.getBlockState(def.world(pos)).getBlock() instanceof jp.amemaru.lostconnection.tower.temple.TempleBlocks.MuralPanel,
                                "かけら#" + i + " が壁画のパネルではありません " + pos);
                    }
                }
                check(helper, tower.getBlockState(def.world(fragments.frame())).getBlock() instanceof jp.amemaru.lostconnection.tower.temple.TempleBlocks.MuralPanel,
                        "欠けた壁画の額がありません " + fragments.frame());
                for (int i = 0; i < fragments.pieces().size(); i++) {
                    check(helper, jp.amemaru.lostconnection.tower.RouteService.giveFragment(player, def, i), "かけら#" + i + " を拾えません");
                    check(helper, !jp.amemaru.lostconnection.tower.RouteService.giveFragment(player, def, i), "かけら#" + i + " を2回拾えました");
                }
                check(helper, jp.amemaru.lostconnection.tower.RouteService.fragmentsFound(data, def) == fragments.pieces().size(), "かけらがそろいません");
                for (int i = 0; i < fragments.pieces().size(); i++) {
                    data.getStory().remove(jp.amemaru.lostconnection.tower.RouteService.fragmentFlag(def, i));
                }
            }
        });
        for (jp.amemaru.lostconnection.tower.FloorRoute.Defense defense : route.defenses()) {
            seq.thenExecute(() -> {
                jp.amemaru.lostconnection.tower.RouteService.clearDefense(tower, def, defense.id());
                data.getStory().remove(jp.amemaru.lostconnection.tower.RouteService.rewardFlag(def, defense.id(), day));
                BlockPos altar = def.world(defense.altar());
                check(helper, !tower.getBlockState(altar).isAir(), "防衛の祭壇がありません " + altar);
                for (BlockPos spawn : defense.spawns()) {
                    check(helper, walkable(tower, def.world(spawn)), "防衛の敵の出る所に立てません " + spawn);
                }
                // 自動テストの人は teleportTo では動かない（つながりがない）ので、置き直す
                player.setPos(altar.getX() + 0.5, altar.getY(), altar.getZ() + 2.5);
                check(helper, jp.amemaru.lostconnection.tower.RouteService.startDefense(tower, def, defense, player), "防衛のできごとが始まりません");
                check(helper, !jp.amemaru.lostconnection.tower.RouteService.startDefense(tower, def, defense, player), "防衛のできごとが、2つ同時に始まりました");
                jp.amemaru.lostconnection.tower.RouteService.tickDefense(tower, def, defense, tower.getGameTime());
                jp.amemaru.lostconnection.tower.RouteService.DefenseState state = jp.amemaru.lostconnection.tower.RouteService.defenseState(def, defense.id());
                check(helper, state != null && state.running() && state.spawnedCount() > 0, "防衛のはじめの敵の組が出ません");
            }).thenIdle(30).thenExecute(() -> {
                jp.amemaru.lostconnection.tower.RouteService.DefenseState state = jp.amemaru.lostconnection.tower.RouteService.defenseState(def, defense.id());
                check(helper, state != null && state.running() && state.hp() > 0.0, "防衛のできごとが、すぐに終わりました");
                // 終わりまで時を進めて、持ちこたえる（敵を消して、祭壇がすり減らないように）
                for (java.util.UUID id : state.spawned()) {
                    net.minecraft.world.entity.Entity e = tower.getEntity(id);
                    if (e != null) {
                        e.discard();
                    }
                }
                state.testElapse(defense.seconds() * 20L);
                jp.amemaru.lostconnection.tower.RouteService.tickDefense(tower, def, defense, tower.getGameTime());
                check(helper, !state.running() && state.succeeded(), "時間まで持ちこたえても、防衛のできごとが終わりません");
                check(helper, data.getStory().has(jp.amemaru.lostconnection.tower.RouteService.rewardFlag(def, defense.id(), day)),
                        "防衛のできごとを持ちこたえても、ごほうびがもらえません");
                check(helper, !jp.amemaru.lostconnection.tower.RouteService.startDefense(tower, def, defense, player), "終わってすぐに、また始められます");
                data.getStory().remove(jp.amemaru.lostconnection.tower.RouteService.rewardFlag(def, defense.id(), day));
                jp.amemaru.lostconnection.tower.RouteService.clearDefense(tower, def, defense.id());
            });
        }
    }

    /**
     * 11月30日（6階から）：群れが散る。群れ長が倒れると、階の群れの敵が逃げ去り、しばらくその敵の湧く所から出ない（ほかの敵は残る）。
     */
    private static void scatter(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def) {
        jp.amemaru.lostconnection.tower.FloorRoute.Scatter scatter = def.features().route().scatter();
        seq.thenExecute(() -> {
            jp.amemaru.lostconnection.tower.RouteService.resetScatter();
            FloorDef.SpawnZone zone = null;
            for (FloorDef.SpawnZone z : def.spawns()) {
                if (z.enemy().equals(scatter.enemy()) && zone == null) {
                    zone = z;
                }
            }
            check(helper, zone != null, "群れの敵の湧く所がありません：" + scatter.enemy());
            Vec3 at = def.world(zone.center());
            net.minecraft.world.entity.EntityType<?> type = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(scatter.enemy());
            net.minecraft.world.entity.Entity pack = type == null ? null : type.create(tower);
            net.minecraft.world.entity.Entity other = jp.amemaru.lostconnection.core.registry.ModEntities.FROST_BIRD.get().create(tower);
            check(helper, pack instanceof jp.amemaru.lostconnection.enemy.AmemaruMob && other != null, "群れの敵を作れません");
            pack.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            other.moveTo(at.x + 2.0, at.y + 2.0, at.z, 0.0F, 0.0F);
            tower.addFreshEntity(pack);
            tower.addFreshEntity(other);
            jp.amemaru.lostconnection.enemy.AmemaruMob leader = (jp.amemaru.lostconnection.enemy.AmemaruMob) type.create(tower);
            leader.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            check(helper, jp.amemaru.lostconnection.tower.RouteService.onGuardianDied(tower, leader, "not_" + scatter.guardian()) < 0,
                    "ほかの守り手が倒れても、群れが散りました");
            int fled = jp.amemaru.lostconnection.tower.RouteService.onGuardianDied(tower, leader, scatter.guardian());
            check(helper, fled >= 1 && !pack.isAlive(), "群れ長が倒れても、群れの敵が逃げ去りません：" + fled);
            check(helper, other.isAlive(), "群れでない敵まで逃げ去りました");
            check(helper, jp.amemaru.lostconnection.tower.RouteService.scattered(tower, def, scatter.enemy())
                    && !jp.amemaru.lostconnection.tower.RouteService.scattered(tower, def, AmemaruMod.id("frost_bird")),
                    "群れが散っている間なのに、群れの敵の湧く所が止まりません");
            other.discard();
            leader.discard();
            jp.amemaru.lostconnection.tower.RouteService.resetScatter();
            check(helper, !jp.amemaru.lostconnection.tower.RouteService.scattered(tower, def, scatter.enemy()), "群れが散ったままです");
        });
    }

    /**
     * 11月30日（5階から）：警報の区画。区画の中で見つかると、警報が鳴って、見つかった人の近くに敵が出る。すぐには鳴り直さない。
     * 区画の外で見つかったときと、区画の {@code by} でない目に見つかったときは鳴らない。
     */
    private static void alarms(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def, FakePlayer player) {
        jp.amemaru.lostconnection.tower.FloorRoute route = def.features().route();
        seq.thenExecute(() -> {
            for (jp.amemaru.lostconnection.tower.FloorRoute.Alarm alarm : route.alarms()) {
                jp.amemaru.lostconnection.tower.RouteService.resetAlarms();
                for (BlockPos spawn : alarm.spawns()) {
                    check(helper, walkable(tower, def.world(spawn)), "警報の敵の出る所に立てません " + spawn);
                }
                // 区画の外（入口）では鳴らない
                BlockPos outside = def.world(BlockPos.containing(def.entrance().pos()));
                player.setPos(outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5);
                check(helper, jp.amemaru.lostconnection.tower.RouteService.onSpotted(tower, player, null) == 0, "警報の区画の外で、警報が鳴りました");
                // 区画の中：区画の by でない目（ただの監視眼）では鳴らない
                BlockPos inside = def.world(alarm.spawns().get(0));
                player.setPos(inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5);
                jp.amemaru.lostconnection.enemy.altar.Watcher plain = jp.amemaru.lostconnection.core.registry.ModEntities.WATCHER.get().create(tower);
                check(helper, plain != null, "監視眼を作れません");
                if (!alarm.by().isEmpty()) {
                    check(helper, jp.amemaru.lostconnection.tower.RouteService.onSpotted(tower, player, plain) == 0,
                            "警報の区画の by でない目に見つかって、警報が鳴りました");
                }
                plain.discard();
                java.util.Set<java.util.UUID> before = new java.util.HashSet<>();
                net.minecraft.world.phys.AABB around = new net.minecraft.world.phys.AABB(inside).inflate(48.0);
                for (jp.amemaru.lostconnection.enemy.AmemaruMob mob : tower.getEntitiesOfClass(jp.amemaru.lostconnection.enemy.AmemaruMob.class, around)) {
                    before.add(mob.getUUID());
                }
                check(helper, jp.amemaru.lostconnection.tower.RouteService.onSpotted(tower, player, null) == 1, "警報の区画の中で見つかっても、警報が鳴りません");
                check(helper, jp.amemaru.lostconnection.tower.RouteService.onSpotted(tower, player, null) == 0, "警報が、すぐに鳴り直しました");
                int came = 0;
                for (jp.amemaru.lostconnection.enemy.AmemaruMob mob : tower.getEntitiesOfClass(jp.amemaru.lostconnection.enemy.AmemaruMob.class, around)) {
                    if (!before.contains(mob.getUUID())) {
                        came++;
                        mob.discard();
                    }
                }
                check(helper, came >= alarm.count(), "警報が鳴っても、敵が駆けつけません：" + came);
                jp.amemaru.lostconnection.tower.RouteService.resetAlarms();
            }
        });
    }

    /**
     * 隠し部屋：覚え書きの石の前から、外へ足と頭の空いた道がつながっている（古い管の口のつると根は通れる）。選ぶ宝箱2つが、部屋の中にある。
     * {@code goal} がなければ、空の見える所（2階：谷の底）に出られるか。あれば、そこから2ブロックのうちに着けるか（3階：東の水車の間）。
     */
    private static void hiddenRoomOpen(GameTestHelper helper, ServerLevel tower, FloorDef def, String title, @Nullable BlockPos goal) {
        FloorDef.Tablet notes = null;
        for (FloorDef.Tablet tablet : def.features().route().tablets()) {
            if (title.equals(tablet.title())) {
                notes = tablet;
            }
        }
        check(helper, notes != null, title + "の石板がありません");
        BlockPos stone = def.world(notes.pos());
        // 石の前（部屋の中）から歩ける所を広げ、外に出られるか
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        for (int down = 1; down <= 2 && queue.isEmpty(); down++) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos feet = stone.below(down).relative(d);
                if (walkable(tower, feet)) {
                    queue.add(feet);
                    seen.add(feet);
                }
            }
        }
        boolean out = false;
        while (!queue.isEmpty() && seen.size() < 4000 && !out) {
            BlockPos at = queue.poll();
            if (goal != null) {
                if (at.distSqr(goal) <= 2.0 * 2.0) {
                    out = true;
                    break;
                }
            } else if (tower.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ())
                    <= at.getY()) {
                // 上に何もない（葉のほか）：谷の底に出た（光の計算を待たないよう、高さの地図で見る）
                out = true;
                break;
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos next = at.relative(d).above(dy);
                    if (!seen.contains(next) && walkable(tower, next)) {
                        seen.add(next);
                        queue.add(next);
                    }
                }
            }
        }
        check(helper, out, title + "の隠し部屋から、外へ歩いて出られません（" + seen.size() + "マス）");
        int chests = 0;
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                BlockPos pos = def.world(chest.pos());
                check(helper, tower.getBlockState(pos).getBlock() instanceof jp.amemaru.lostconnection.tower.TowerChestBlock,
                        "選ぶ宝箱#" + chest.index() + " がありません " + pos);
                check(helper, seen.contains(pos) || seen.stream().anyMatch(p -> p.distSqr(pos) <= 2.0 * 2.0),
                        "選ぶ宝箱#" + chest.index() + " に手が届きません " + pos);
                chests++;
            }
        }
        check(helper, chests == 2, "選ぶ宝箱が2つではありません");
    }

    /** 足と頭のマスが空いていて（つる・根・光る苔は通れる）、足もとが立てる床か。 */
    private static boolean walkable(ServerLevel level, BlockPos feet) {
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
    }

    // ---------------------------------------------------------------- 封印

    /** ボスの部屋の封印を、その人が通れるか（封印のブロックの当たり判定が、その人には空か）。 */
    private static boolean sealOpen(ServerLevel tower, FloorDef def, FakePlayer player) {
        if (def.bossRoom() == null) {
            return true;
        }
        BlockPos seal = def.world(def.bossRoom().sealMin());
        player.setPos(seal.getX() + 0.5, seal.getY(), seal.getZ() + 2.5);
        return tower.getBlockState(seal).getCollisionShape(tower, seal, CollisionContext.of(player)).isEmpty();
    }

    // ---------------------------------------------------------------- 道具

    /**
     * 右クリック：サーバーが右クリックの知らせを受けたときと同じ道（右クリックのイベント → ブロックの use）。ブロックの上に立ってから。
     * サーバーの側で受け取った（CONSUME か SUCCESS）でなければ失敗。
     */
    private static void use(GameTestHelper helper, ServerLevel level, FakePlayer player, BlockPos pos, String what) {
        player.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        InteractionResult result = player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        check(helper, result.consumesAction(), what + "：右クリックが仕掛けに届きません（" + result + "）" + local(pos));
    }

    /**
     * 11月29日のご指示「音の順番がやっぱりできない」：遊ぶ人がよくやる踏み方を、体を動かして試す（どれも、鈴を鳴らし直さずにそろう）。
     * <ol>
     *   <li>歌に合わせて踏む：光った床へ、すぐに乗る（前は、鳴り終える前の踏みを数えず、2つ目の床が「1音目」になって外れた）</li>
     *   <li>1音目の床で待ち、最後の音が鳴ったらすぐ次の床へ（前は、2つ目の床が「1音目」と比べられて外れた）</li>
     *   <li>床のはしに乗る（足の真ん中は床の外。前は、体が床の上に乗っていても数えなかった）</li>
     *   <li>違う床を踏んだあと、1音目の床から踏み直す（前は、鈴をもう一度鳴らすまで答えられなかった）</li>
     * </ol>
     */
    private static void naturalSongSteps(GameTestHelper helper, GameTestSequence seq, ServerLevel tower, FloorDef def,
            FloorFeatures.Song song, FakePlayer player) {
        int n = def.number();
        MinecraftServer server = tower.getServer();
        int[][] notes = new int[1][];
        Runnable ring = () -> {
            TempleService.forgetSong(tower, def, song);
            check(helper, !TempleService.Data.get(server).sung(n, song.id()), song.id() + "：歌がそろったことを忘れられません");
            use(helper, tower, player, def.world(song.chime()), "鈴の石 " + song.id());
            notes[0] = TempleService.songNotes(n, song.id());
            check(helper, notes[0].length == song.length(), song.id() + "：鈴の石を右クリックしても、歌が始まりません");
        };
        java.util.function.IntFunction<BlockPos> plate = k -> def.world(song.plates().get(notes[0][k]));
        Runnable solved = () -> check(helper, TempleService.Data.get(server).sung(n, song.id()),
                song.id() + "：踏んだ床の順番が歌と同じなのに、歌がそろいません（そろった音：" + TempleService.songAnswered(n, song.id()) + "）");
        // 1. 歌に合わせて踏む（k 音目が鳴った tick に、その床へ乗る）
        seq.thenExecute(() -> {
            ring.run();
            stepOnto(player, plate.apply(0));
        });
        for (int i = 1; i < song.length(); i++) {
            int k = i;
            seq.thenIdle(TempleService.NOTE_TICKS).thenExecute(() -> stepOnto(player, plate.apply(k)));
        }
        seq.thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() -> {
            solved.run();
            check(helper, TempleService.Data.get(server).sung(n, song.id()), song.id() + "：歌に合わせて踏んでも、そろいません");
        });
        // 2. 1音目の床で待ち、最後の音が鳴った次の tick に、2つ目の床へ
        seq.thenExecute(() -> {
            ring.run();
            stepOnto(player, plate.apply(0));
        }).thenIdle((song.length() - 1) * TempleService.NOTE_TICKS + 1).thenExecute(() -> stepOnto(player, plate.apply(1)))
                .thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() -> {
                    check(helper, TempleService.songAnswered(n, song.id()) == 2,
                            song.id() + "：1音目の床で待ってから、最後の音で2つ目の床へ動くと、2音そろいません（"
                                    + TempleService.songAnswered(n, song.id()) + "）");
                    if (song.length() > 2) {
                        stepOnto(player, plate.apply(2));
                    }
                });
        for (int i = 3; i < song.length(); i++) {
            int k = i;
            seq.thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() -> stepOnto(player, plate.apply(k)));
        }
        seq.thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(solved);
        // 3. 床のはしに乗る（足の真ん中は床の外）。鳴り終えてから
        seq.thenExecute(() -> {
            ring.run();
            BlockPos away = def.world(song.chime());
            player.setPos(away.getX() + 0.5, away.getY() + 1.0, away.getZ() + 0.5);
        }).thenIdle(song.length() * TempleService.NOTE_TICKS + 2);
        for (int i = 0; i < song.length(); i++) {
            int k = i;
            seq.thenExecute(() -> {
                BlockPos at = plate.apply(k);
                check(helper, stepOntoEdge(tower, player, at), song.id() + "：音の床のまわりに、はしに乗れる空きがありません" + local(at));
                check(helper, !player.blockPosition().equals(at) && at.equals(TempleService.lastStep(player)),
                        song.id() + "：音の床のはしに乗っても、乗ったことになりません（足の真ん中 " + player.blockPosition() + "・床 " + at + "）");
            }).thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() -> check(helper,
                    TempleService.Data.get(server).sung(n, song.id()) || TempleService.songAnswered(n, song.id()) == k + 1,
                    song.id() + "：音の床のはしに乗って止まっても、踏んだと数えません（" + (k + 1) + "音目）"));
        }
        seq.thenExecute(solved);
        // 4. 鳴り終えてから1音目を踏み、違う床を踏み、鈴を鳴らし直さずに1音目から踏み直す
        seq.thenExecute(() -> {
            ring.run();
            BlockPos away = def.world(song.chime());
            player.setPos(away.getX() + 0.5, away.getY() + 1.0, away.getZ() + 0.5);
        }).thenIdle(song.length() * TempleService.NOTE_TICKS + 2).thenExecute(() -> stepOnto(player, plate.apply(0)))
                .thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() -> {
                    check(helper, TempleService.songAnswered(n, song.id()) == 1, song.id() + "：鳴り終えてから1音目を踏んでも、1音そろいません");
                    int wrong = -1;
                    for (int i = 0; i < song.plates().size() && wrong < 0; i++) {
                        if (i != notes[0][0] && i != notes[0][1]) {
                            wrong = i;
                        }
                    }
                    stepOnto(player, def.world(song.plates().get(wrong)));
                }).thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() -> {
                    check(helper, TempleService.songAnswered(n, song.id()) == 0 && !TempleService.Data.get(server).sung(n, song.id()),
                            song.id() + "：違う床を踏んだのに、そろった音が0に戻りません（" + TempleService.songAnswered(n, song.id()) + "）");
                    stepOnto(player, plate.apply(0));
                });
        for (int i = 1; i <= song.length(); i++) {
            int k = i;
            seq.thenIdle(TempleService.DWELL_TICKS + 2).thenExecute(() -> {
                if (k < song.length()) {
                    stepOnto(player, plate.apply(k));
                }
            });
        }
        seq.thenExecute(() -> {
            solved.run();
            BlockPos away = def.world(song.chime());
            player.setPos(away.getX() + 0.5, away.getY() + 1.0, away.getZ() + 0.5);
        });
    }

    /** 音の床のはしに乗る：足の真ん中は床の外で、体の幅の 0.15 だけ床に重なる（11月29日）。乗れる空きがなければ false。 */
    private static boolean stepOntoEdge(ServerLevel level, FakePlayer player, BlockPos plate) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = plate.relative(side);
            if (!level.getBlockState(next).getCollisionShape(level, next).isEmpty()
                    || !level.getBlockState(next.above()).getCollisionShape(level, next.above()).isEmpty()
                    || !level.getBlockState(next.above(2)).getCollisionShape(level, next.above(2)).isEmpty()) {
                continue;
            }
            player.setPos(plate.getX() + 0.5 + side.getStepX() * 0.65, plate.getY() + 0.7, plate.getZ() + 0.5 + side.getStepZ() * 0.65);
            player.setOnGround(false);
            player.move(MoverType.PLAYER, new Vec3(0.0, -0.6, 0.0));
            return true;
        }
        return false;
    }

    /** 床の上へ、上から降りて乗る（遊ぶ人と同じく体を動かす：Entity#move → 重なったブロックの entityInside）。 */
    /** 箱（{@code a}〜{@code b}）にかかる区画を、その場で読み込む（自動テストの人は区画を読み込まないので）。 */
    private static void loadBox(ServerLevel level, BlockPos a, BlockPos b) {
        for (int cx = Math.min(a.getX(), b.getX()) >> 4; cx <= Math.max(a.getX(), b.getX()) >> 4; cx++) {
            for (int cz = Math.min(a.getZ(), b.getZ()) >> 4; cz <= Math.max(a.getZ(), b.getZ()) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
    }

    private static void stepOnto(FakePlayer player, BlockPos plate) {
        player.setPos(plate.getX() + 0.5, plate.getY() + 0.7, plate.getZ() + 0.5);
        player.setOnGround(false);
        player.move(MoverType.PLAYER, new Vec3(0.0, -0.6, 0.0));
    }

    /** 階ごとの、みんなの仕掛けの状態と、この人の印を、はじめに戻す。 */
    private static void resetFloor(MinecraftServer server, FloorDef def, FakePlayer player, PlayerData data) {
        switch (def.number()) {
            case 2 -> LostWoodsService.onDayChanged(server);
            case 3 -> FloodgateService.onDayChanged(server);
            case 4 -> TempleService.onDayChanged(server);
            case 6 -> VillageService.onDayChanged(server);
            case 7 -> LightMazeService.onDayChanged(server);
            case 8 -> {
                BellService.onDayChanged(server);
                VillageService.onDayChanged(server);
            }
            case 9 -> jp.amemaru.lostconnection.tower.castle.LineageService.onDayChanged(server);
            case 10 -> {
                jp.amemaru.lostconnection.tower.throne.MemoryLampService.onDayChanged(server);
                jp.amemaru.lostconnection.tower.throne.MemoryLampService.resetProgress();
            }
            case 11 -> {
                jp.amemaru.lostconnection.tower.mine.TrackService.clearForTest(server);
                jp.amemaru.lostconnection.tower.mine.TrackService.onDayChanged(server);
            }
            case 12 -> {
                jp.amemaru.lostconnection.tower.forge.ForgeService.resetSessions();
                jp.amemaru.lostconnection.tower.forge.ForgeService.onDayChanged(server);
            }
            case 13 -> jp.amemaru.lostconnection.tower.archive.ArchiveService.onDayChanged(server);
            case 14 -> jp.amemaru.lostconnection.tower.lab.BulkheadService.onDayChanged(server);
            case 15 -> {
                jp.amemaru.lostconnection.tower.nexus.NexusService.onDayChanged(server);
                jp.amemaru.lostconnection.tower.nexus.NexusService.clearVeiled();
                jp.amemaru.lostconnection.combat.CutService.uncut(player);
                jp.amemaru.lostconnection.story.StoryState story = jp.amemaru.lostconnection.story.StoryState.get(server);
                story.remove(jp.amemaru.lostconnection.tower.nexus.NexusService.EXECUTOR_DOWN);
                story.remove(jp.amemaru.lostconnection.tower.nexus.NexusService.OBSERVATORY_OPEN);
                story.remove(jp.amemaru.lostconnection.tower.nexus.NexusService.SUMMON_TRUTH);
                for (FloorFeatures.Relic relic : def.features().relics()) {
                    data.getStory().remove(relic.flag());
                }
                ServerLevel tower = FloorDefs.towerLevel(server);
                if (tower != null) {
                    jp.amemaru.lostconnection.tower.nexus.NexusService.reconcile(tower, def);
                }
            }
            case 16 -> {
                jp.amemaru.lostconnection.tower.sky.SkyService.onDayChanged(server);
                jp.amemaru.lostconnection.tower.sky.SkyService.setGate(server, false);
                jp.amemaru.lostconnection.tower.sky.SkyService.clearLive(server);
                for (FloorFeatures.Relic relic : def.features().relics()) {
                    data.getStory().remove(relic.flag());
                }
                ServerLevel tower = FloorDefs.towerLevel(server);
                if (tower != null) {
                    jp.amemaru.lostconnection.tower.sky.SkyService.reconcile(tower, def);
                }
            }
            case 18 -> {
                jp.amemaru.lostconnection.tower.sanctum.SanctumService.onDayChanged(server);
                jp.amemaru.lostconnection.tower.sanctum.SanctumService.clearLive();
                jp.amemaru.lostconnection.tower.sanctum.SanctumService.setNullGoal(server, false);
                jp.amemaru.lostconnection.tower.sanctum.SanctumService.testSetReversed(player, false);
                for (FloorFeatures.Relic relic : def.features().relics()) {
                    data.getStory().remove(relic.flag());
                }
                ServerLevel tower = FloorDefs.towerLevel(server);
                if (tower != null) {
                    jp.amemaru.lostconnection.tower.sanctum.SanctumService.reconcile(tower, def);
                }
            }
            case 19 -> {
                jp.amemaru.lostconnection.tower.core.CoreService.onDayChanged(server);
                jp.amemaru.lostconnection.tower.core.CoreService.clearLive();
                jp.amemaru.lostconnection.tower.core.CoreService.closeCore(server);
                player.getInventory().clearContent();
                for (FloorFeatures.Relic relic : def.features().relics()) {
                    data.getStory().remove(relic.flag());
                }
                ServerLevel tower = FloorDefs.towerLevel(server);
                if (tower != null) {
                    jp.amemaru.lostconnection.tower.core.CoreService.reconcile(tower, def);
                }
            }
            case 17 -> {
                jp.amemaru.lostconnection.tower.garden.GardenService.onDayChanged(server);
                jp.amemaru.lostconnection.tower.garden.GardenService.clearLive();
                jp.amemaru.lostconnection.tower.garden.GardenService.setNullPast(server, false);
                data.getStory().remove(jp.amemaru.lostconnection.tower.garden.GardenService.WHITE_TOUCHED);
                for (FloorFeatures.Relic relic : def.features().relics()) {
                    data.getStory().remove(relic.flag());
                }
                ServerLevel tower = FloorDefs.towerLevel(server);
                if (tower != null) {
                    jp.amemaru.lostconnection.tower.garden.GardenService.reconcile(tower, def);
                }
            }
            default -> {
            }
        }
        data.getStory().remove(PassphraseService.flag(def.number()));
        WaypointService.Data.get(server).clear(player.getUUID());
        for (FloorDef.Guardian guardian : TowerService.namedGuardians(def)) {
            data.getStory().remove(TowerService.guardianFlag(def.number(), guardian.id()));
        }
        player.getInventory().clearContent();
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "amt_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest:" + name).getBytes(StandardCharsets.UTF_8));
        return FakePlayerFactory.get(level, new GameProfile(id, profileName));
    }

    private static String name(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id == null ? "?" : id.toString();
    }

    private static String local(BlockPos pos) {
        return "(" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")";
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
