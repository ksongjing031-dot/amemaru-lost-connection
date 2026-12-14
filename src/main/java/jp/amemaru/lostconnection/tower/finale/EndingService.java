package jp.amemaru.lostconnection.tower.finale;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.core.CoreBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 最終決戦のエンディング（12月7日。その19の3。Phase 0-A 17章「エンディング」・6章「再起動後【確定】」・26章の回答4・5「決戦の後は、管理者が
 * 終えるまでエピローグが続く。光の扉も残す」）。
 *
 * <ol>
 *   <li>再起動（段階5「結び」で光が核を貫いた場面のあと）：リンク・コアが目を覚まし、12の環がすべて光る【確定】。20階の12の環の灯台が
 *       ひとつずつ灯る。塔にいる人は {@link #REBOOT_EVENT}（コアの球と環を見上げる）、地上の人は {@link #REBOOT_CITY_EVENT}
 *       （北の空に光の柱）</li>
 *   <li>帰還【補完】：光に包まれて、塔にいた人も、街の遠くにいた人も、コネリアの大結晶のまわりへ（扉の立つ南の側は空ける）</li>
 *   <li>コネリアの場面 {@link #ENDING_EVENT}：カメラが塔の頂の方からコネリア、さらに遠くの村々へ光が広がるのを映す【確定】。
 *       療養所のマルグリットとリリア・大結晶の前のガルド・工房のドラン・教会の鐘のセレナ・エルネストの石板・リンク・コアの最後の台詞・
 *       大結晶の前の光の扉と、ノアの「またね」（台詞は 0-A の確定のまま。つなぎの地の文は【補完】）</li>
 *   <li>終わり：光の扉は大結晶の南に残る（{@link #DOOR}）。触れても何も起きず「この先は、まだ誰も知らない」とだけ出る【確定】。
 *       街はエピローグ（{@link #EPILOGUE}。NPC の台詞が変わる）</li>
 *   <li>スタッフロール（その19の3の2。{@link CreditsService}）：場面の1分あと（光の扉に触れる間【補完】）。流れ終わると、リンク・コアの
 *       記録に一瞬だけ「∅」</li>
 * </ol>
 *
 * <p>12月14日：2回目からの決戦（{@link FinaleRematch}）のエンディングは、加わった人だけに流し、再起動とコネリアの場面は Esc でとばせる
 * （スタッフロールは前から Esc でとばせる）。光の扉・エピローグ・記念品・世界の祈願の札は、1回目のときのまま変えない。称号「中枢に
 * 至りし者」とユニーク装備「零の欠片」は、これまでの決戦に加わっていない人だけ（一人一回）。</p>
 */
public final class EndingService {
    public static final ResourceLocation REBOOT_EVENT = AmemaruMod.id("floor20/reboot");
    public static final ResourceLocation REBOOT_CITY_EVENT = AmemaruMod.id("town/reboot");
    public static final ResourceLocation ENDING_EVENT = AmemaruMod.id("town/ending");
    /** サーバー全体の物語の印：リンク・コアが再起動した。 */
    public static final ResourceLocation REBOOTED = AmemaruMod.id("ch4/core_rebooted");
    /** ノアが街と中枢の扉の前から、いなくなった（コネリアの場面のはじめから）。 */
    public static final ResourceLocation NOA_GONE = AmemaruMod.id("ch4/noa_gone");
    /** コネリアの場面が終わった。 */
    public static final ResourceLocation ENDING_DONE = AmemaruMod.id("ch4/ending_done");
    /** 光の扉が、大結晶の南に立っている。 */
    public static final ResourceLocation DOOR = AmemaruMod.id("ch4/light_door");
    /** エピローグの街（NPC の台詞が変わる。管理者が終えるまで続く）。 */
    public static final ResourceLocation EPILOGUE = AmemaruMod.id("ch4/epilogue");
    /** 本人の印：コネリアの場面を見た。 */
    public static final ResourceLocation SEEN = AmemaruMod.id("story/ending_seen");

    /** 光の扉（大結晶の真ん中から。南へ10、道の高さの1つ上に立つ。幅3・高さ5。南を向く）【補完】。 */
    public static final double DOOR_DZ = 10.0;
    public static final double DOOR_Y = 1.0;
    public static final double DOOR_HALF_WIDTH = 1.5;
    public static final double DOOR_HEIGHT = 5.0;
    /** 扉に触れたときの知らせを、もう一度出すまで（tick）。 */
    public static final int TOUCH_COOLDOWN = 160;
    /** 場面が終わってから、スタッフロールを流すまで（光の扉に触れる間。tick。1分）【補完】。 */
    public static final int CREDITS_TICKS = 1200;
    /** 12月14日：2回目からの決戦では、光の扉はもうあるので、スタッフロールまで短く待つ（10秒）【補完】。 */
    public static final int REMATCH_CREDITS_TICKS = 200;
    /** 称号「中枢に至りし者」（最終決戦に参加する。どの役割でもよい）と「答えた人」（問いに自分の言葉で答える）のできごと。 */
    public static final String JOINED_EVENT = "final_battle_joined";
    public static final String ANSWERED_EVENT = "final_question_answered";
    /** 帰ってから、コネリアの場面を始めるまで（区画が届くのを待つ。tick）。 */
    public static final int RETURN_TICKS = 80;
    /** 再起動のとき、灯台をひとつずつ灯す間（tick）。 */
    public static final int BEACON_TICKS = 10;
    /** 集まる所：大結晶の真ん中からの半径（列ごとに足す）と、1列の人数。南（扉の側）の左右この角度は空ける。 */
    public static final double GATHER_RADIUS = 14.0;
    public static final double GATHER_ROW = 2.5;
    public static final int GATHER_PER_ROW = 20;
    public static final double DOOR_SIDE_DEGREES = 55.0;

    private static final Map<UUID, Long> TOUCHED = new HashMap<>();
    /** エンディングの途中に入った人（区画が届くのを待ってから、コネリアへ帰して場面を流す）。 */
    private static final Map<UUID, Long> LATE = new HashMap<>();

    private EndingService() {
    }

    // ================================================================ 段取り

    /** 光が核を貫いた（{@link FinaleSeverance#pierce}）：その場面のあとに、再起動から始める。 */
    static void begin(MinecraftServer server, FinaleData data, long now) {
        data.endingStep = 0;
        data.endingAt = now;
        data.endingNext = now + FinaleQuestion.sceneTicks(FinaleSeverance.PIERCE_EVENT, 300) + 20L;
        data.setDirty();
        // 12月14日：称号とユニーク装備は、これまでの決戦に加わっていない人だけ（一人一回）。渡す前に決めておく
        List<ServerPlayer> present = FinaleRematch.audience(server);
        java.util.Set<UUID> rookies = new java.util.HashSet<>();
        for (ServerPlayer p : present) {
            if (FinaleRematch.rewardable(p)) {
                rookies.add(p.getUUID());
            }
        }
        for (UUID id : data.retiePartners.keySet()) {
            if (!FinaleRematch.veteran(server, id)) {
                rookies.add(id);
            }
        }
        rookies.removeIf(id -> {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            return p != null && !FinaleRematch.rewardable(p);
        });
        // 12月7日（その19の3の2）：称号「中枢に至りし者」（今いる人は、どこにいても決戦に加わっていた。いない人は、次に入ったとき）。
        // 12月14日：2回目からの決戦なら、加わった人だけ
        for (ServerPlayer p : present) {
            if (rookies.contains(p.getUUID())) {
                jp.amemaru.lostconnection.guild.TitleService.onEvent(p, JOINED_EVENT);
            }
            data.fighters.add(p.getUUID());
        }
        // 12月7日（その19の3の4）：ユニーク「零の欠片」（結びの瞬間、一番多くの仲間と結び直しの絆を結んでいた人）
        ZeroShardService.award(server, data, rookies::contains);
        // 12月14日：この決戦に加わった人を、これまでの決戦に加わった人に（次からは、称号とユニーク装備はなし）
        FinaleRematch.recordRun(server, present);
    }

    /** 決戦が「終わった」の間（5 tick ごと。{@link FinaleService#onServerTick}）。 */
    static void tick(MinecraftServer server, FinaleData data, long now) {
        if (data.endingStep == 1) {
            lightBeacons(server, (int) Math.min(12L, (now - data.endingAt) / BEACON_TICKS + 1L));
        }
        // 12月14日：2回目からの決戦で、場面（再起動・コネリア）を見ている人がみな Esc でとばしたら、次の段取りへすぐ進む
        if (data.rematch && data.endingNext > now && skippedByAll(server, data, now)) {
            data.endingNext = now;
            data.setDirty();
        }
        if (data.endingStep >= 0 && data.endingStep < 5 && now >= data.endingNext) {
            advance(server, data, now);
        }
        tickLate(server, data, now);
    }

    /**
     * 12月14日：再起動の場面（段取り1。灯台が灯りきってから）・コネリアの場面（段取り3）を、加わった人がみな見終えたか（とばしたか）。
     * 場面が届くまでの間（2秒）は、まだ見ているとみなす。
     */
    static boolean skippedByAll(MinecraftServer server, FinaleData data, long now) {
        long since = now - data.endingAt;
        if (data.endingStep == 1 ? since < 12L * BEACON_TICKS : data.endingStep != 3 || since < 40L) {
            return false;
        }
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            if (StoryEventManager.eventOf(p) != null) {
                return false;
            }
        }
        return true;
    }

    /** 次の段取りへ（管理者の {@code finale ending skip} からも）。進めたら true。 */
    public static boolean advance(MinecraftServer server, FinaleData data, long now) {
        switch (data.endingStep) {
            case 0 -> reboot(server, data, now);
            case 1 -> gatherAll(server, data, now);
            case 2 -> playEnding(server, data, now);
            case 3 -> finish(server, data, now);
            case 4 -> credits(server, data, now);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** 管理者：決戦を「終わった」にして、すぐ再起動から始める（核を貫いた場面は流さない）。始めたら true。 */
    public static boolean start(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        if (FinaleService.def() == null || data.endingStep >= 0 && data.endingStep < 5) {
            return false;
        }
        long now = server.overworld().getGameTime();
        if (data.stage() != FinaleService.Stage.ENDED) {
            data.setStage(FinaleService.Stage.ENDED, now, 0L);
        }
        data.endingStep = 0;
        data.endingAt = now;
        data.endingNext = now;
        data.setDirty();
        AmemaruMod.LOGGER.info("[amemaru] Ending started by admin");
        return true;
    }

    /** 管理者：エンディングの印（再起動・ノア・扉・エピローグ）を消し、段取りを「まだ」に戻す。 */
    public static void reset(MinecraftServer server) {
        StoryState state = StoryState.get(server);
        for (ResourceLocation flag : List.of(REBOOTED, NOA_GONE, ENDING_DONE, DOOR, EPILOGUE)) {
            state.remove(flag);
        }
        FinaleData data = FinaleData.get(server);
        data.endingStep = -1;
        data.endingNext = 0L;
        data.endingAt = 0L;
        data.setDirty();
        TOUCHED.clear();
        LATE.clear();
        jp.amemaru.lostconnection.progression.ProgressionData.get(server).setEpilogue(false, 0L);
        // 20階の12の環の灯台も、はじめの灯り方（コネリアだけ）に戻す
        setBeacons(server, -1);
        FinaleService.syncAll(server);
    }

    private static void reboot(MinecraftServer server, FinaleData data, long now) {
        StoryState.get(server).add(REBOOTED);
        data.endingStep = 1;
        data.endingAt = now;
        int tower = FinaleQuestion.sceneTicks(REBOOT_EVENT, 400);
        int city = FinaleQuestion.sceneTicks(REBOOT_CITY_EVENT, 300);
        data.endingNext = now + Math.max(Math.max(tower, city), 12 * BEACON_TICKS) + 20L;
        data.setDirty();
        FinaleRematch.sendEvent(server, FinaleQuestion.event("reboot"));
        // 20階にいる人はコアの球と環を見上げる。ほかの人（地上・ほかの階）は、北の空（塔の方角）の光の柱。12月14日：2回目からの決戦なら、
        // 加わった人だけ。場面は Esc でとばせる
        List<ServerPlayer> inTower = new ArrayList<>();
        List<ServerPlayer> outside = new ArrayList<>();
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            FloorDef floor = FloorDefs.floorAt(p.level(), p.position());
            (floor != null && floor.number() == FinaleService.FLOOR ? inTower : outside).add(p);
        }
        StoryEventManager.adminTrigger(REBOOT_EVENT, inTower, false, data.rematch);
        StoryEventManager.adminTrigger(REBOOT_CITY_EVENT, outside, false, data.rematch);
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.ending.reboot"), AnnouncementS2C.Kind.STORY);
        AmemaruMod.LOGGER.info("[amemaru] Ending: the Link Core rebooted ({} in the tower, {} outside)", inTower.size(), outside.size());
        FinaleService.syncAll(server);
    }

    /** 20階の12の環の灯台を、{@code count} 個まで灯す（並びの順）。 */
    private static void lightBeacons(MinecraftServer server, int count) {
        setBeacons(server, count);
    }

    /**
     * 20階の12の環の灯台：{@code count} 個まで灯す（並びの順。音を鳴らす）。{@code count} が −1 なら、階の定義のはじめの灯り方
     * （コネリアの灯台だけ）に戻す。読みこまれていない灯台は飛ばす。
     */
    private static void setBeacons(MinecraftServer server, int count) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        FloorDef def = FinaleService.floorDef();
        FloorFeatures.Finale f = FinaleService.def();
        if (tower == null || def == null || f == null) {
            return;
        }
        for (int i = 0; i < f.beacons().size(); i++) {
            boolean lit = count < 0 ? f.beacons().get(i).lit() : i < count;
            if (count >= 0 && !lit) {
                continue;
            }
            BlockPos at = def.world(f.beacons().get(i).pos());
            if (!tower.isLoaded(at)) {
                continue;
            }
            BlockState state = tower.getBlockState(at);
            if (state.getBlock() instanceof CoreBlocks.Conduit && state.hasProperty(CoreBlocks.LIT) && state.getValue(CoreBlocks.LIT) != lit) {
                tower.setBlock(at, state.setValue(CoreBlocks.LIT, lit), Block.UPDATE_ALL);
                if (lit) {
                    tower.playSound(null, at, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2F, 1.0F + i * 0.04F);
                }
            }
        }
    }

    private static void gatherAll(MinecraftServer server, FinaleData data, long now) {
        lightBeacons(server, 12);
        StoryState.get(server).add(NOA_GONE);
        List<ServerPlayer> players = new ArrayList<>(FinaleRematch.audience(server));
        int moved = 0;
        for (int i = 0; i < players.size(); i++) {
            if (gather(players.get(i), i)) {
                moved++;
            }
        }
        data.endingStep = 2;
        data.endingAt = now;
        data.endingNext = now + RETURN_TICKS;
        data.setDirty();
        FinaleRematch.sendEvent(server, FinaleQuestion.event("return"));
        AmemaruMod.LOGGER.info("[amemaru] Ending: {} players returned to Conelia", moved);
        FinaleService.syncAll(server);
    }

    private static void playEnding(MinecraftServer server, FinaleData data, long now) {
        data.endingStep = 3;
        data.endingAt = now;
        data.endingNext = now + FinaleQuestion.sceneTicks(ENDING_EVENT, 2400) + 40L;
        data.setDirty();
        int n = StoryEventManager.adminTrigger(ENDING_EVENT, FinaleRematch.audience(server), false, data.rematch);
        AmemaruMod.LOGGER.info("[amemaru] Ending: the Conelia scene started for {} players", n);
    }

    private static void finish(MinecraftServer server, FinaleData data, long now) {
        StoryState state = StoryState.get(server);
        state.add(ENDING_DONE);
        data.endingStep = 4;
        data.endingAt = now;
        data.endingNext = now + (data.rematch ? REMATCH_CREDITS_TICKS : CREDITS_TICKS);
        data.setDirty();
        if (data.rematch) {
            // 12月14日：2回目からの決戦では、光の扉・エピローグ・記念品・世界の祈願の札は変えない（管理者がエピローグを終えていても戻さない）
            FinaleRematch.announce(server, Component.translatable("finale.amemaru.rematch.ending_done", REMATCH_CREDITS_TICKS / 20),
                    AnnouncementS2C.Kind.STORY);
            FinaleService.syncAll(server);
            return;
        }
        state.add(DOOR);
        state.add(EPILOGUE);
        ProgressionService.broadcast(server, Component.translatable("finale.amemaru.ending.epilogue"), AnnouncementS2C.Kind.STORY);
        // 12月7日（その19の3の7）：エピローグ中（Phase 0-B 4章の進行の正本）
        jp.amemaru.lostconnection.progression.EpilogueService.onEndingFinished(server);
        // 12月7日（20階の装備の組）：20階の記念品「零の残光」を、いる人みんなに（0-A 20章）
        ZeroAfterglow.giveAll(server);
        // 12月8日（20階の祈願の組）：世界の祈願（エンディングのあとの祈願）の札を、いる人みんなに【補完】
        jp.amemaru.lostconnection.gacha.EndingWishGift.giveAll(server);
        AmemaruMod.LOGGER.info("[amemaru] Ending: finished. The light door stands in Conelia (epilogue)");
        FinaleService.syncAll(server);
    }

    /**
     * 12月7日（その19の3の2）：スタッフロール（{@link CreditsService}。全員の名前・称号・その人らしい一行・寄付者の銘板・NPC・制作者。
     * 流れ終わると、リンク・コアの記録に一瞬だけ「∅」）。エピローグはそのまま続く。
     */
    private static void credits(MinecraftServer server, FinaleData data, long now) {
        data.endingStep = 5;
        data.endingAt = now;
        data.endingNext = 0L;
        data.setDirty();
        if (!data.rematch) {
            CreditsService.send(server, List.of());
            return;
        }
        // 12月14日：2回目からの決戦は、加わった人だけ（Esc でとばせる）。終わったことを、みなに知らせる（また呼びかけられる）
        List<ServerPlayer> group = FinaleRematch.audience(server);
        if (!group.isEmpty()) {
            CreditsService.send(server, group);
        }
        FinaleRematch.finished(server);
    }

    /** エンディングの途中に入った人：3秒待ってから（区画が届くのを待つ）、コネリアへ帰し、場面の最中なら、はじめから流す。 */
    static void onLoggedIn(ServerPlayer player) {
        FinaleData data = FinaleData.get(player.server);
        ZeroShardService.onLoggedIn(player, data);
        // 12月7日（その19の3の2）：決戦に加わっていた人（いなかった間に終わった）に、称号「中枢に至りし者」。12月14日：これまでの決戦に
        // 加わった人の記録にあって、まだ持っていない人にも（一人一回は手に入る）
        if (data.endingStep >= 0 && (data.fighters.contains(player.getUUID()) || data.answers.containsKey(player.getUUID()))
                || data.veterans.contains(player.getUUID())) {
            jp.amemaru.lostconnection.guild.TitleService.onEvent(player, JOINED_EVENT);
        }
        if (data.endingStep < 1 || data.endingStep > 3 || !FinaleRematch.inFinale(player)) {
            return;
        }
        LATE.put(player.getUUID(), player.server.overworld().getGameTime() + 60L);
    }

    private static void tickLate(MinecraftServer server, FinaleData data, long now) {
        if (LATE.isEmpty()) {
            return;
        }
        LATE.entrySet().removeIf(e -> {
            if (now < e.getValue()) {
                return false;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            if (player != null && data.endingStep >= 2 && data.endingStep <= 3) {
                gather(player, server.getPlayerList().getPlayerCount());
                if (data.endingStep == 3) {
                    StoryEventManager.play(player, ENDING_EVENT, false, data.rematch);
                }
            }
            return true;
        });
    }

    // ================================================================ 集まる所

    /** 大結晶の真ん中（道の高さ）。街を建てていなければ空。 */
    public static Optional<Vec3> crystal(MinecraftServer server) {
        return CityCommands.builtOrigin(server.overworld()).map(o -> new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5));
    }

    /** 光の扉の足もとの真ん中（街を建てていなければ空）。 */
    public static Optional<Vec3> doorBase(MinecraftServer server) {
        return crystal(server).map(c -> c.add(0.0, DOOR_Y, DOOR_DZ));
    }

    /**
     * {@code index} 番目の人の集まる所（大結晶を囲む輪。南の扉の側は空ける）と向き。足もとが立てる所を、上下に探す。
     * 立てる所がなければ、北の大通りの入口。
     */
    @Nullable
    public static Vec3 gatherSpot(ServerLevel level, Vec3 center, int index) {
        int row = index / GATHER_PER_ROW;
        double angle = Math.toRadians(gatherAngle(index));
        for (int tries = 0; tries < 6; tries++) {
            double radius = GATHER_RADIUS + row * GATHER_ROW + tries * 1.5;
            double x = center.x + Math.sin(angle) * radius;
            double z = center.z + Math.cos(angle) * radius;
            BlockPos base = BlockPos.containing(x, center.y + 1.0, z);
            level.getChunkAt(base);
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, 4}) {
                BlockPos feet = base.above(dy);
                if (standable(level, feet)) {
                    return new Vec3(x, feet.getY(), z);
                }
            }
        }
        return null;
    }

    /** {@code index} 番目の人の、大結晶から見た向き（度。0 が南〈扉の側〉。南の左右 {@link #DOOR_SIDE_DEGREES} 度は使わない）。 */
    public static double gatherAngle(int index) {
        int row = index / GATHER_PER_ROW;
        int col = index % GATHER_PER_ROW;
        double span = 360.0 - DOOR_SIDE_DEGREES * 2.0;
        return DOOR_SIDE_DEGREES + span * (col + 0.5 * (1 + row % 2)) / GATHER_PER_ROW;
    }

    private static boolean standable(ServerLevel level, BlockPos feet) {
        BlockPos below = feet.below();
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && level.getFluidState(feet).isEmpty()
                && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** 大結晶のまわりへ帰す（光に包まれて。12月14日：2回目からの決戦の出陣式の前にも）。帰したら true。 */
    static boolean gather(ServerPlayer player, int index) {
        ServerLevel overworld = player.server.overworld();
        Optional<Vec3> crystal = crystal(player.server);
        if (crystal.isEmpty()) {
            return false;
        }
        Vec3 center = crystal.get();
        Vec3 spot = gatherSpot(overworld, center, index);
        if (spot == null) {
            spot = center.add(0.0, 1.0, -GATHER_RADIUS);
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-(center.x - spot.x), center.z - spot.z));
        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.teleportTo(overworld, spot.x, spot.y, spot.z, yaw, -8.0F);
        player.fallDistance = 0.0F;
        overworld.playSound(null, spot.x, spot.y, spot.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 1.3F);
        return true;
    }

    // ================================================================ 光の扉

    /** 光の扉の触れる所（幅3・高さ5・厚さ1）。 */
    public static AABB doorBox(Vec3 base) {
        return new AABB(base.x - DOOR_HALF_WIDTH, base.y, base.z - 0.5, base.x + DOOR_HALF_WIDTH, base.y + DOOR_HEIGHT, base.z + 0.5);
    }

    /** 光の扉が立っていれば、触れた人にひとこと（5 tick ごと。決戦の段階によらない。{@link FinaleService#onServerTick}）。 */
    static void tickDoor(MinecraftServer server, long now) {
        if (!StoryState.get(server).has(DOOR)) {
            return;
        }
        Optional<Vec3> base = doorBase(server);
        if (base.isEmpty()) {
            return;
        }
        AABB box = doorBox(base.get());
        for (ServerPlayer p : server.overworld().players()) {
            if (p.isSpectator() || !p.getBoundingBox().intersects(box)) {
                continue;
            }
            touch(p, now);
        }
    }

    /** 扉に触れた：何も起きず、ひとことだけ（しばらくは、くり返さない）。出したら true。 */
    public static boolean touch(ServerPlayer player, long now) {
        Long next = TOUCHED.get(player.getUUID());
        if (next != null && now < next) {
            return false;
        }
        TOUCHED.put(player.getUUID(), now + TOUCH_COOLDOWN);
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.TITLE, "",
                Component.translatable("finale.amemaru.ending.door_touch").getString(), 100));
        player.serverLevel().playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.6F, 0.6F);
        return true;
    }

    // ================================================================ 同期・管理者

    /** 画面に出すようす（再起動したか・光の扉の場所・段取り）。 */
    static void addSnapshot(MinecraftServer server, FinaleData data, CompoundTag tag) {
        StoryState state = StoryState.get(server);
        tag.putBoolean("rebooted", state.has(REBOOTED));
        tag.putInt("estep", data.endingStep);
        if (state.has(DOOR)) {
            doorBase(server).ifPresent(b -> {
                tag.putDouble("doorX", b.x);
                tag.putDouble("doorY", b.y);
                tag.putDouble("doorZ", b.z);
            });
        }
    }

    /** 管理者の {@code finale status} に足す一行。 */
    static Component describe(MinecraftServer server, FinaleData data) {
        StoryState state = StoryState.get(server);
        long now = server.overworld().getGameTime();
        int left = data.endingNext > now ? (int) ((data.endingNext - now + 19) / 20) : 0;
        return Component.translatable("commands.amemaru.finale.status.ending", data.endingStep, left,
                state.has(REBOOTED) ? "○" : "―", state.has(DOOR) ? "○" : "―", state.has(EPILOGUE) ? "○" : "―");
    }

    /** 自動テスト：扉に触れた記録を消す。 */
    public static void clearTouches() {
        TOUCHED.clear();
    }
}
