package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.connection.ConnectionData;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.raid.LampSnuffer;
import jp.amemaru.lostconnection.enemy.raid.LostHerald;
import jp.amemaru.lostconnection.enemy.raid.MistArcher;
import jp.amemaru.lostconnection.enemy.raid.RaidEnemy;
import jp.amemaru.lostconnection.guild.TitleDef;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.raid.RaidCity;
import jp.amemaru.lostconnection.raid.RaidCrateBlock;
import jp.amemaru.lostconnection.raid.RaidDef;
import jp.amemaru.lostconnection.raid.RaidDefs;
import jp.amemaru.lostconnection.raid.TownRaidEvent;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.TownData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 街の襲撃の自動テスト（GameTest。11月30日。Phase 0-A 15章「街の襲撃イベント」）。
 *
 * <p>{@link #raidDefinitionsLoad}：襲撃の定義（{@code events/town_raid_1.json}）と街の場所（{@code raid_city/conelia.json}）が読め、
 * 敵・台詞・物語・称号がそろい、道の点がつながっていること。</p>
 *
 * <p>{@link #townRaidRoundTrip}：テストの場所の260上の空を中央広場の真ん中として（{@link TownRaidEvent#setOriginForTest}）、
 * 北の柱の頭と、そのそばの結晶灯3つの頭だけを置いて、襲撃を通しで回す：予告とカウントダウン → 始まり（柱・灯・箱）→ 外の軍勢の波 →
 * 柱が折れて大結晶が削れる → しゃがんで直すと立ち直る（直している人は受けるダメージが半分）→ 消えた灯をともす → 灯消しが灯を消す →
 * 補給所の荷を前線の箱へ・箱の回復薬 → 頭を倒すと外の軍勢が散って大結晶が少し戻る → 時間まで守りきる（記念品・称号・物語の印・
 * 片づけ）。続けて2回目を始め、大結晶が0になると破られ（物語の印）、その日のうちは輝きが一段下がり、翌朝戻ることを確かめる。</p>
 *
 * <p>襲撃はサーバーにひとつだけなので、組（batch）を分けて、ほかのテストと同時に回さない。組が終わったら（テストが失敗しても）、
 * 襲撃を取りやめ、置いたブロック・読み込んだ区画・物語の印・街の記録・時計を戻す（{@link #townRaidCleanup}）。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownRaidGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final ResourceLocation RAID = AmemaruMod.id("town_raid_1");
    private static final ResourceLocation TITLE = AmemaruMod.id("town_guard");
    private static final List<ResourceLocation> SCENES = List.of(AmemaruMod.id("raid/raid1_start"), AmemaruMod.id("raid/raid1_held"),
            AmemaruMod.id("raid/raid1_failed"));
    /** テストで動かしている空の街（組が終わったら片づける）。 */
    @Nullable
    private static Sky active;

    private TownRaidGameTests() {
    }

    // ================================================================ 定義

    @GameTest(template = EMPTY)
    public static void raidDefinitionsLoad(GameTestHelper helper) {
        check(helper, RaidDefs.loader().errors().isEmpty(), "襲撃の定義に問題があります：" + RaidDefs.loader().errors());
        check(helper, RaidCity.loader().errors().isEmpty(), "襲撃の街の場所に問題があります：" + RaidCity.loader().errors());
        RaidDef def = RaidDefs.get(RAID);
        check(helper, def != null, "1回目の襲撃（town_raid_1）の定義がありません");
        check(helper, def.day() == 9 && def.minutes() == 15 && def.crystalDurability() == 1000.0,
                "1回目の襲撃が、9日目の夜・15分間・大結晶の耐久1000ではありません");
        check(helper, RaidDefs.forDay(9) == def && RaidDefs.forDay(1) == def, "9日目（とその前）の襲撃が、1回目になりません");
        RaidDef.Wave leaderWave = def.leaderWave();
        check(helper, leaderWave != null && AmemaruMod.id("lost_herald").equals(leaderWave.leader()), "最後の波の頭が、白い角笛の旗手ではありません");
        check(helper, def.pillar().hp() == 100.0 && def.pillar().standBack() == 40.0 && def.pillar().guard() == 0.5,
                "結界の柱の耐久（100・40で立ち直る・直している人は半分）がちがいます");
        // 敵（外の軍勢・入り込み・灯消し・頭）：定義があり、襲撃の敵として出せる
        Set<ResourceLocation> enemies = new LinkedHashSet<>();
        for (RaidDef.Wave wave : def.waves()) {
            wave.outside().forEach(spawn -> enemies.add(spawn.enemy()));
            if (wave.leader() != null) {
                enemies.add(wave.leader());
            }
        }
        def.frays().groups().forEach(group -> enemies.add(group.enemy()));
        enemies.add(AmemaruMod.id("lamp_snuffer"));
        check(helper, enemies.size() == 5, "襲撃の敵が5種類ではありません：" + enemies);
        ServerLevel level = helper.getLevel();
        for (ResourceLocation id : enemies) {
            check(helper, EnemyDefs.get(id) != null, "襲撃の敵 " + id + " の定義がありません");
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
            check(helper, type != null && ForgeRegistries.ENTITY_TYPES.containsKey(id), "襲撃の敵 " + id + " の種類がありません");
            Entity entity = type.create(level);
            check(helper, entity instanceof RaidEnemy, "襲撃の敵 " + id + " が、ロストの軍勢（RaidEnemy）ではありません");
            entity.discard();
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(id.getPath() + "_spawn_egg")), id + " のスポーンエッグがありません");
        }
        // 街の人の台詞（場面ごと）・物語の印・記念品
        for (String moment : RaidDef.MOMENTS) {
            check(helper, !def.lines(moment).isEmpty(), "襲撃の台詞「" + moment + "」がありません");
            for (RaidDef.Line line : def.lines(moment)) {
                check(helper, NpcDefs.get(line.npc()) != null, "襲撃の台詞の話し手 " + line.npc() + " がいません");
            }
        }
        check(helper, def.flags().done() != null && def.flags().held() != null && def.flags().failed() != null,
                "襲撃の物語の印（終わった・守りきった・破られた）がそろっていません");
        check(helper, def.rewards().badge() != null && ForgeRegistries.ITEMS.getValue(def.rewards().badge()) == ModItems.RAID_BADGE.get(),
                "襲撃の記念品が、襲撃の記章ではありません");
        // 街の場所：柱8本・灯・箱5つと補給所・外の軍勢が現れる所。どの点からも大結晶へ行ける
        RaidCity city = RaidCity.current();
        check(helper, city != null, "コネリアの襲撃の場所（raid_city/conelia.json）が読めません");
        check(helper, city.pillars().size() == 8, "結界の柱が8本ではありません：" + city.pillars().size());
        Set<String> pillarIds = new HashSet<>();
        for (RaidCity.Pillar pillar : city.pillars()) {
            pillarIds.add(pillar.id());
            check(helper, !city.path("tower_3", pillar.node()).isEmpty(), "外の軍勢が、" + pillar.name() + "へ行けません");
            check(helper, !city.path(pillar.node(), city.crystalNode(pillar.node())).isEmpty(), pillar.name() + "から大結晶へ行けません");
            check(helper, pillar.head().getY() == 8, pillar.name() + "の頭の高さが8ではありません");
        }
        check(helper, pillarIds.size() == 8, "結界の柱の名前が重なっています：" + pillarIds);
        check(helper, city.lamps().size() >= 50, "結晶灯が少なすぎます：" + city.lamps().size());
        for (RaidCity.Lamp lamp : city.lamps()) {
            check(helper, !city.path(lamp.node(), city.crystalNode(lamp.node())).isEmpty(), "結晶灯 " + lamp.head() + " のそばから大結晶へ行けません");
        }
        check(helper, city.boxes().size() == 6 && city.boxes().stream().filter(RaidCity.Box::depot).count() == 1,
                "前線の箱5つと、ギルドの補給所1つになっていません");
        check(helper, city.outside().size() >= 4, "外の軍勢が現れる所が少なすぎます");
        // 物語（予告・守りきった・破られた）と、襲撃のあとのガルド。役割の上位の称号
        for (ResourceLocation scene : SCENES) {
            check(helper, StoryEventManager.get(scene) != null, "物語の演出 " + scene + " がありません");
        }
        check(helper, DialogueDefs.get(AmemaruMod.id("gard/raid1_after")) != null, "襲撃のあとのガルドの会話がありません");
        TitleDef title = TitleService.def(level.getServer(), TITLE);
        check(helper, title != null && "event".equals(title.condition().type()) && "raid_defense_top".equals(title.condition().key()),
                "称号「街の守り手」が、襲撃の役割の上位（raid_defense_top）でもらえません");
        helper.succeed();
    }

    // ================================================================ 通し

    @GameTest(template = EMPTY, batch = "town_raid", timeoutTicks = 2400)
    public static void townRaidRoundTrip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        RaidDef def = RaidDefs.get(RAID);
        RaidCity city = RaidCity.current();
        check(helper, def != null && city != null, "襲撃の定義か、街の場所が読めません");
        if (TownRaidEvent.running(server)) {
            TownRaidEvent.cancel(server);
        }
        // 空の街は、テストの場所の260上（自動テストのワールドは起伏のある地形なので、山より上。使う所は空気にしておく）。
        // 外の軍勢が現れる所（塔前広場の北のはし。中央広場の真ん中から北へ143）が、テストの場所の真上に来るように置く
        BlockPos test = helper.absolutePos(BlockPos.ZERO);
        int y = Mth.clamp(test.getY() + 260, level.getMinBuildHeight() + 16, level.getMaxBuildHeight() - 40);
        Sky sky = Sky.open(level, new BlockPos(test.getX(), y, test.getZ() + 143), city);
        active = sky;
        BlockPos pillarHead = sky.pillarHead;
        FakePlayer guard = fake(level, "raid_guard");
        PlayerData data = PlayerDataCapability.get(guard).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(guard, data, 30);
        LevelService.recompute(guard, data);
        // 北の柱のそば（足もとは道の上）
        guard.moveTo(pillarHead.getX() + 2.0, sky.origin.getY() + 1.0, pillarHead.getZ() + 0.5, 0.0F, 0.0F);
        TownRaidEvent.setOriginForTest(sky.origin);
        TownRaidEvent.addTestPlayer(guard);
        StoryState story = StoryState.get(server);
        SCENES.forEach(story::forget);
        // 前からある物語の印（自動の確認のクライアントの世界では、写真の襲撃で立っている）は外しておき、終わったら戻す
        for (ResourceLocation flag : flags(def)) {
            if (story.remove(flag)) {
                sky.hadFlags.add(flag);
            }
        }
        int heldBefore = TownRaidEvent.heldCount(server, RAID);
        List<RaidEnemy> seen = new ArrayList<>();
        int[] dark = new int[1];
        double[] crystal = new double[1];
        helper.startSequence()
                // 予告とカウントダウン（1秒）
                .thenExecute(() -> {
                    check(helper, TownRaidEvent.start(server, def, 1, 1), "襲撃が始まりません");
                    check(helper, TownRaidEvent.running(server) && !TownRaidEvent.fighting(), "予告のカウントダウンになっていません");
                    check(helper, !TownRaidEvent.start(server, def, 1, 1), "襲撃の最中に、もうひとつ始まりました");
                    check(helper, story.happened(SCENES.get(0)), "予告の物語の演出（raid1_start）が、襲撃の予告で起きません");
                })
                .thenWaitUntil(() -> check(helper, TownRaidEvent.fighting(), "カウントダウンが終わっても、襲撃が始まりません"))
                // 始まり：建っている柱だけを使い、灯の3割が消え、箱が置かれる
                .thenExecute(() -> {
                    check(helper, TownRaidEvent.pillarRatio("n") == 1.0 && TownRaidEvent.pillarRatio("ne") < 0.0,
                            "建っている柱（北）だけが使われていません");
                    check(helper, TownRaidEvent.lampCount() == 3 && TownRaidEvent.darkLamps() == 1,
                            "灯（3つ）の3割が消えていません：" + TownRaidEvent.darkLamps() + "/" + TownRaidEvent.lampCount());
                    for (RaidCity.Box box : city.boxes()) {
                        BlockPos at = TownRaidEvent.boxPos(box.id());
                        BlockState state = level.getBlockState(at);
                        check(helper, state.is(ModBlocks.RAID_CRATE.get()) && state.getValue(RaidCrateBlock.DEPOT) == box.depot(),
                                box.name() + "が置かれていません（" + at + "：" + state + "・はじめは " + sky.before.get(box.id()) + "）");
                    }
                    check(helper, TownRaidEvent.boxStock("north") == def.supply().startStock() && TownRaidEvent.boxStock("depot") == 0,
                            "前線の箱の回復薬が、はじめの数ではありません");
                    check(helper, TownRaidEvent.crystalRatio() == 1.0 && TownRaidEvent.crystalMax() >= def.crystalDurability(),
                            "大結晶の耐久が満ちていません");
                    check(helper, TownData.get(server).raid().getBoolean("active"), "街の記録に、襲撃の最中が残っていません");
                    // 外の軍勢の最初の波（塔前広場の北のはし）
                    TownRaidEvent.testStep(server);
                    seen.addAll(TownRaidEvent.mobs());
                    BlockPos spot = sky.origin.offset(city.outside().get(0));
                    check(helper, seen.size() >= 2, "最初の波の敵が出ません：" + seen.size() + "（数えている敵 " + TownRaidEvent.liveMobs()
                            + "・読み込み " + level.isLoaded(spot) + "・動く区画 " + level.isPositionEntityTicking(spot) + "・" + spot + "）");
                    for (RaidEnemy mob : seen) {
                        check(helper, mob.outside(), "最初の波の敵が、外の軍勢になっていません");
                        if (mob instanceof MistArcher) {
                            check(helper, mob.objective() == RaidEnemy.Objective.HOLD, "霧の射手が、待つ所へ向かいません");
                        } else {
                            check(helper, mob.objective() == RaidEnemy.Objective.PILLAR || mob.objective() == RaidEnemy.Objective.CRYSTAL,
                                    "外の軍勢が、柱か大結晶へ向かいません：" + mob.objective());
                        }
                    }
                })
                // 柱が折れる：頭の光が消え、大結晶がじわじわ削れ、柱へ向かっていた敵は大結晶へ
                .thenExecute(() -> {
                    check(helper, TownRaidEvent.setPillar(server, "n", 0.0), "柱を折れません");
                    check(helper, TownRaidEvent.pillarBroken("n") && level.getBlockState(pillarHead).is(Blocks.TINTED_GLASS),
                            "折れた柱の頭の光が消えません");
                    for (RaidEnemy mob : TownRaidEvent.mobs()) {
                        check(helper, !(mob.objective() == RaidEnemy.Objective.PILLAR && "n".equals(mob.objectiveKey())),
                                "折れた柱へ、まだ向かっている敵がいます");
                    }
                    double before = TownRaidEvent.crystalRatio();
                    TownRaidEvent.testStep(server);
                    check(helper, TownRaidEvent.crystalRatio() < before, "折れた柱が、大結晶を削りません");
                })
                // しゃがんで直す（直している人は柱の光に守られる）。40で立ち直り、頭の光が戻る
                .thenExecute(() -> {
                    guard.setPose(Pose.CROUCHING);
                    check(helper, TownRaidEvent.incomingMultiplier(guard) == def.pillar().guard(), "柱を直している人の受けるダメージが減りません");
                    for (int i = 0; i < 34; i++) {
                        TownRaidEvent.testStep(server);
                    }
                    guard.setPose(Pose.STANDING);
                    check(helper, TownRaidEvent.incomingMultiplier(guard) == 1.0, "立ち上がっても、受けるダメージが減ったままです");
                    check(helper, !TownRaidEvent.pillarBroken("n") && level.getBlockState(pillarHead).is(Blocks.SEA_LANTERN),
                            "直しても、柱が立ち直りません（耐久 " + TownRaidEvent.pillarRatio("n") + "）");
                    TownRaidEvent.Contribution mine = TownRaidEvent.contribution(guard.getUUID());
                    check(helper, mine != null && Math.abs(mine.repair() - 42.5) < 0.01, "直した量が数えられていません：" + (mine == null ? "-" : mine.repair()));
                })
                // 消えた灯をともす（右クリックして、そばに2秒）
                .thenExecute(() -> {
                    dark[0] = TownRaidEvent.lampIndices().stream().filter(TownRaidEvent::lampDark).findFirst().orElse(-1);
                    check(helper, dark[0] >= 0, "消えた灯がありません");
                    BlockPos head = TownRaidEvent.lampHead(dark[0]);
                    check(helper, level.getBlockState(head).is(Blocks.TINTED_GLASS), "消えた灯の頭が暗くなっていません");
                    guard.moveTo(head.getX() + 2.0, head.getY() - 4.0, head.getZ() + 0.5, 0.0F, 0.0F);
                    BlockPos pole = head.below();
                    PlayerInteractEvent.RightClickBlock click = new PlayerInteractEvent.RightClickBlock(guard, InteractionHand.MAIN_HAND, pole,
                            new BlockHitResult(Vec3.atCenterOf(pole), Direction.EAST, pole, false));
                    TownRaidEvent.onRightClickBlock(click);
                    check(helper, click.isCanceled(), "結晶灯の柱を右クリックしても、ともし始めません");
                })
                .thenIdle(50)
                .thenExecute(() -> {
                    check(helper, !TownRaidEvent.lampDark(dark[0]) && level.getBlockState(TownRaidEvent.lampHead(dark[0])).is(Blocks.SEA_LANTERN),
                            "そばに2秒いても、灯がともりません");
                    TownRaidEvent.Contribution mine = TownRaidEvent.contribution(guard.getUUID());
                    check(helper, mine != null && mine.light() == 1, "ともした灯が数えられていません");
                    // 灯消し：近くのともった灯を狙い、消す
                    BlockPos head = TownRaidEvent.lampHead(dark[0]);
                    RaidEnemy snuffer = TownRaidEvent.testSpawn(AmemaruMod.id("lamp_snuffer"), Vec3.atBottomCenterOf(head.below(4)), false, "north_x");
                    check(helper, snuffer instanceof LampSnuffer && snuffer.objective() == RaidEnemy.Objective.LAMP
                            && TownRaidEvent.lampLit(snuffer.objectiveKey()), "灯消しが、ともった灯を狙いません");
                    TownRaidEvent.snuffLamp((LampSnuffer) snuffer, snuffer.objectiveKey());
                    check(helper, TownRaidEvent.lampDark(Integer.parseInt(snuffer.objectiveKey())), "灯消しが灯を消せません");
                    check(helper, TownRaidEvent.setLamps(server, -1) && TownRaidEvent.darkLamps() == 0, "灯をすべてともせません");
                })
                // 補給：補給所で荷を受け取り（1つまで）、前線の箱へ（回復薬+5）。箱の回復薬でHPとMPが戻る（20秒に1回）
                .thenExecute(() -> {
                    BlockPos depot = TownRaidEvent.boxPos("depot");
                    BlockPos north = TownRaidEvent.boxPos("north");
                    TownRaidEvent.onCrateUse(guard, depot);
                    TownRaidEvent.onCrateUse(guard, depot);
                    check(helper, packs(guard) == 1, "補給所で荷を1つ受け取れません（" + packs(guard) + "）");
                    TownRaidEvent.onCrateUse(guard, north);
                    check(helper, packs(guard) == 0 && TownRaidEvent.boxStock("north") == def.supply().startStock() + def.supply().pack(),
                            "荷を前線の箱へ入れても、回復薬が増えません：" + TownRaidEvent.boxStock("north"));
                    double max = data.getStats().maxHp();
                    data.setHp(max * 0.1);
                    data.setMp(0.0);
                    int stock = TownRaidEvent.boxStock("north");
                    TownRaidEvent.onCrateUse(guard, north);
                    double maxMp = data.getStats().maxMp();
                    check(helper, data.getHp() >= max * (0.1 + def.supply().heal()) - 1.0 && data.getMp() >= maxMp * def.supply().mana() - 0.01,
                            "箱の回復薬で、HPとMPが戻りません（HP " + data.getHp() + "/" + max + "・MP " + data.getMp() + "/" + maxMp + "）");
                    check(helper, TownRaidEvent.boxStock("north") == stock - 1, "箱の回復薬が減りません");
                    TownRaidEvent.onCrateUse(guard, north);
                    check(helper, TownRaidEvent.boxStock("north") == stock - 1, "20秒たたないうちに、また回復薬を飲めました");
                    TownRaidEvent.onCrateUse(guard, depot);
                    TownRaidEvent.onCrateUse(guard, north);
                    TownRaidEvent.Contribution mine = TownRaidEvent.contribution(guard.getUUID());
                    check(helper, mine != null && mine.carry() == 2, "運んだ荷が数えられていません");
                })
                // 頭（白い角笛の旗手）を倒すと、外の軍勢が散り、大結晶の光が少し戻る
                .thenExecute(() -> {
                    while (TownRaidEvent.leader() == null && TownRaidEvent.nextWave(server)) {
                        seen.addAll(TownRaidEvent.mobs());
                    }
                    UUID leaderId = TownRaidEvent.leader();
                    check(helper, leaderId != null && level.getEntity(leaderId) instanceof LostHerald, "最後の波に、頭が出ません");
                    check(helper, TownRaidEvent.mobs().stream().anyMatch(RaidEnemy::outside), "外の軍勢がいません");
                    check(helper, TownRaidEvent.setCrystal(server, 0.5), "大結晶の耐久を決められません");
                    crystal[0] = TownRaidEvent.crystalRatio();
                    LostHerald herald = (LostHerald) level.getEntity(leaderId);
                    herald.die(level.damageSources().generic());
                    herald.discard();
                    check(helper, TownRaidEvent.mobs().stream().noneMatch(RaidEnemy::outside), "頭を倒しても、外の軍勢が散りません");
                    check(helper, Math.abs(TownRaidEvent.crystalRatio() - (crystal[0] + def.rewards().leaderHeal())) < 1.0e-6,
                            "頭を倒しても、大結晶の光が戻りません：" + TownRaidEvent.crystalRatio());
                    seen.addAll(TownRaidEvent.mobs());
                })
                // 時間まで守りきる：片づけ・記念品・称号・物語の印
                .thenExecute(() -> {
                    TownRaidEvent.testElapse(def.seconds() * 20L);
                    TownRaidEvent.testStep(server);
                    check(helper, !TownRaidEvent.running(server), "時間がたっても、襲撃が終わりません");
                    for (RaidCity.Box box : city.boxes()) {
                        check(helper, !level.getBlockState(sky.origin.offset(box.pos())).is(ModBlocks.RAID_CRATE.get()), box.name() + "が片づきません");
                    }
                    check(helper, level.getBlockState(pillarHead).is(Blocks.SEA_LANTERN), "柱の頭の光が戻っていません");
                    for (BlockPos head : sky.lampHeads) {
                        check(helper, level.getBlockState(head).is(Blocks.SEA_LANTERN), "灯の頭の光が戻っていません：" + head);
                    }
                    check(helper, seen.stream().allMatch(e -> e.isRemoved() || !e.isAlive()), "終わっても、襲撃の敵が残っています");
                    ItemStack badge = badge(guard);
                    check(helper, !badge.isEmpty() && badge.getTagElement("AmemaruRaid") != null
                                    && badge.getTagElement("AmemaruRaid").getBoolean("held")
                                    && badge.getTagElement("AmemaruRaid").getInt("number") == heldBefore + 1,
                            "守りきった記章がもらえません");
                    check(helper, data.getGuild().hasTitle(TITLE), "柱を直し荷を運んだ上位なのに、称号「街の守り手」がもらえません");
                    check(helper, story.has(def.flags().done()) && story.has(def.flags().held()) && !story.has(def.flags().failed()),
                            "守りきった物語の印が立ちません");
                    check(helper, story.happened(SCENES.get(1)), "守りきった物語の演出（raid1_held）が起きません");
                    check(helper, TownRaidEvent.heldCount(server, RAID) == heldBefore + 1, "襲撃の回数が数えられていません");
                    CompoundTag record = TownData.get(server).raid();
                    check(helper, !record.getBoolean("active") && !record.contains("dark") && !record.contains("crates"),
                            "街の記録に、襲撃の名残が残っています");
                    check(helper, !ConnectionService.dimmed(server), "守りきったのに、大結晶の輝きが下がりました");
                })
                // 2回目：大結晶が0になると破られ、その日のうちは輝きが一段下がる（翌朝戻る）
                .thenExecute(() -> {
                    guard.moveTo(pillarHead.getX() + 2.0, sky.origin.getY() + 1.0, pillarHead.getZ() + 0.5, 0.0F, 0.0F);
                    check(helper, TownRaidEvent.start(server, def, 1, 0) && TownRaidEvent.fighting(), "2回目の襲撃が、すぐに始まりません");
                    // 荷を1つ運んで、加わった人になる
                    TownRaidEvent.onCrateUse(guard, TownRaidEvent.boxPos("depot"));
                    TownRaidEvent.onCrateUse(guard, TownRaidEvent.boxPos("north"));
                    check(helper, TownRaidEvent.setCrystal(server, 0.0), "大結晶の耐久を0にできません");
                    check(helper, !TownRaidEvent.running(server), "大結晶が0になっても、襲撃が終わりません");
                    check(helper, story.has(def.flags().failed()) && story.happened(SCENES.get(2)), "破られた物語の印・演出（raid1_failed）がありません");
                    check(helper, TownRaidEvent.heldCount(server, RAID) == heldBefore + 2, "2回目の襲撃が数えられていません");
                    int reached = ConnectionData.get(server).stageReached();
                    check(helper, ConnectionService.dimmed(server) && ConnectionService.stage(server) == Math.max(1, reached - 1),
                            "破られたのに、その日の輝きが一段下がりません");
                    ItemStack second = badge(guard, heldBefore + 2);
                    check(helper, !second.isEmpty() && !second.getTagElement("AmemaruRaid").getBoolean("held"), "破られた回の記章がもらえません");
                    ConnectionService.setClockForTest(() -> LocalDateTime.now().plusDays(1));
                    check(helper, !ConnectionService.dimmed(server) && ConnectionService.stage(server) == reached, "翌朝になっても、輝きが戻りません");
                    ConnectionService.setClockForTest(null);
                })
                .thenExecute(() -> {
                    cleanUp(server);
                    helper.succeed();
                });
    }

    /** 組が終わったら（テストが失敗しても）、襲撃を取りやめて、テストで変えたものを戻す。 */
    @AfterBatch(batch = "town_raid")
    public static void townRaidCleanup(ServerLevel level) {
        cleanUp(level.getServer());
    }

    private static void cleanUp(MinecraftServer server) {
        if (TownRaidEvent.running(server)) {
            TownRaidEvent.cancel(server);
        }
        TownRaidEvent.setOriginForTest(null);
        TownRaidEvent.clearTestPlayers();
        ConnectionService.setClockForTest(null);
        ConnectionService.clearDim(server);
        RaidDef def = RaidDefs.get(RAID);
        StoryState story = StoryState.get(server);
        if (def != null) {
            flags(def).forEach(story::remove);
        }
        SCENES.forEach(story::forget);
        Sky sky = active;
        active = null;
        if (sky != null) {
            sky.close();
            TownData.get(server).setRaid(sky.record);
            sky.hadFlags.forEach(story::add);
        }
    }

    // ================================================================ 空の街

    /**
     * テストの場所の上の空に置く、小さな街：北の柱の頭と、そのそばの結晶灯3つの頭だけ（ほかの柱と灯は建っていないので使われない）。
     * 外の軍勢が現れる所・北の柱・北の交差点の箱・補給所の区画を読み込んだままにする。
     */
    private static final class Sky {
        final ServerLevel level;
        final BlockPos origin;
        final BlockPos pillarHead;
        final List<BlockPos> lampHeads = new ArrayList<>();
        final List<ChunkPos> held = new ArrayList<>();
        final CompoundTag record;
        /** テストの前から立っていた物語の印（終わったら戻す）。 */
        final List<ResourceLocation> hadFlags = new ArrayList<>();
        /** 箱を置く所に、はじめからあったもの。 */
        final java.util.Map<String, String> before = new java.util.HashMap<>();

        private Sky(ServerLevel level, BlockPos origin, BlockPos pillarHead, CompoundTag record) {
            this.level = level;
            this.origin = origin;
            this.pillarHead = pillarHead;
            this.record = record;
        }

        static Sky open(ServerLevel level, BlockPos origin, RaidCity city) {
            RaidCity.Pillar north = city.pillar("n");
            if (north == null) {
                throw new GameTestAssertException("北の柱（n）がありません");
            }
            Sky sky = new Sky(level, origin, origin.offset(north.head()), TownData.get(level.getServer()).raid().copy());
            sky.hold(-24, -152, 24, -36);
            sky.hold(-6, -6, 12, 20);
            // 使う所（箱・外の軍勢が現れる所・灯のそばの入り込む所・柱を叩く所）は、空気にしておく（山の頂が届いていても動くように）
            for (RaidCity.Box box : city.boxes()) {
                BlockState state = level.getBlockState(origin.offset(box.pos()));
                sky.before.put(box.id(), state.toString());
                sky.clear(origin.offset(box.pos()));
            }
            city.outside().forEach(pos -> sky.clear(origin.offset(pos)));
            sky.clear(origin.offset(north.hit()));
            sky.place(sky.pillarHead);
            List<RaidCity.Lamp> near = new ArrayList<>(city.lamps());
            near.removeIf(lamp -> RaidDefs.get(RAID).lamp().protectedAreas().contains(lamp.area()));
            near.sort(Comparator.comparingDouble(lamp -> lamp.head().distSqr(north.head())));
            for (RaidCity.Lamp lamp : near.subList(0, 3)) {
                BlockPos head = origin.offset(lamp.head());
                sky.place(head);
                sky.lampHeads.add(head);
                sky.clear(origin.offset(lamp.spawn()));
            }
            return sky;
        }

        private void hold(int x0, int z0, int x1, int z1) {
            Vec3 a = Vec3.atLowerCornerOf(origin.offset(x0, 0, z0));
            Vec3 b = Vec3.atLowerCornerOf(origin.offset(x1, 0, z1));
            held.addAll(ChunkHold.hold(level, a, b));
            for (int cx = Mth.floor(Math.min(a.x, b.x)) >> 4; cx <= Mth.floor(Math.max(a.x, b.x)) >> 4; cx++) {
                for (int cz = Mth.floor(Math.min(a.z, b.z)) >> 4; cz <= Mth.floor(Math.max(a.z, b.z)) >> 4; cz++) {
                    level.getChunk(cx, cz);
                }
            }
        }

        private void place(BlockPos pos) {
            level.setBlock(pos, Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
        }

        /** 足もとと、その上の2つを空気にする。 */
        private void clear(BlockPos feet) {
            for (int dy = 0; dy < 3; dy++) {
                if (!level.getBlockState(feet.above(dy)).isAir()) {
                    level.setBlock(feet.above(dy), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }

        void close() {
            level.setBlock(pillarHead, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            for (BlockPos head : lampHeads) {
                level.setBlock(head, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            ChunkHold.release(level, held);
        }
    }

    // ================================================================ 道具

    /** 襲撃の物語の印（終わった・守りきった・破られた）。 */
    private static List<ResourceLocation> flags(RaidDef def) {
        List<ResourceLocation> out = new ArrayList<>();
        for (ResourceLocation flag : new ResourceLocation[]{def.flags().done(), def.flags().held(), def.flags().failed()}) {
            if (flag != null) {
                out.add(flag);
            }
        }
        return out;
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "amr_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-raid:" + name).getBytes(StandardCharsets.UTF_8));
        return FakePlayerFactory.get(level, new GameProfile(id, profileName));
    }

    private static int packs(FakePlayer player) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.SUPPLY_PACK.get())) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static ItemStack badge(FakePlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.RAID_BADGE.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack badge(FakePlayer player, int number) {
        for (ItemStack stack : player.getInventory().items) {
            CompoundTag tag = stack.getTagElement("AmemaruRaid");
            if (stack.is(ModItems.RAID_BADGE.get()) && tag != null && tag.getInt("number") == number) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
