package jp.amemaru.lostconnection.tower;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.FloorSelectS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.party.Party;
import jp.amemaru.lostconnection.party.PartyManager;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.GuideService;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 塔（Phase 0-B 2章「塔の1〜20階：独自のディメンション amemaru:tower」、Phase 0-A 7章「塔の門：解放済みの階層を選んで入る」）。
 *
 * <ul>
 *   <li>塔の門：街の塔の入口の広間の「転移の円」に立つと、行く階を選ぶ画面が開く。開いていて建ててある階にだけ行ける。
 *       同じパーティのメンバーで円の上にいる人は、一緒に行く</li>
 *   <li>階の入口の円に立つと、塔の門（街）へ戻る。ボスの部屋の奥の円は、戦いが終わると使える</li>
 *   <li>ボスの部屋の「次の階への円」（金の縁）に立つと、次の階の入口へ進む（11月24日）。次の階が開いていて、建ててあり、
 *       ボスと戦っていないときだけ。進めないときは、その理由を出す</li>
 *   <li>石柱を起動する（本人と、同じパーティのメンバーに数える）。触れるたびに古代文字の一行が出る</li>
 *   <li>人のいる階だけ、敵の湧く所とボスの部屋を動かす（{@link FloorRuntime}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class TowerService {
    /** 転移の円の真ん中（中央広場の真ん中から。tools/mapgen/build_tower.py の platform：台の上 y 6、円は x 0・z −168）。 */
    public static final Vec3 GATE_CIRCLE = new Vec3(0.5, 7.0, -167.5);
    public static final double GATE_RADIUS = 2.6;
    /** 階から戻ったときに立つ所（転移の台の前の広間の床）。 */
    public static final Vec3 GATE_RETURN = new Vec3(0.5, 4.0, -159.5);
    /** 入口の円・出口の円に立ってから移るまで。 */
    private static final int RETURN_TICKS = 40;

    private static final Map<Integer, FloorRuntime> RUNTIMES = new HashMap<>();
    private static int runtimeGeneration = -1;
    private static final Map<UUID, Boolean> ON_GATE = new HashMap<>();
    private static final Map<UUID, Long> GATE_COOLDOWN = new HashMap<>();
    private static final Map<UUID, Integer> RETURN_CHARGE = new HashMap<>();
    /** 次の階への円に立っている時間（11月24日）。 */
    private static final Map<UUID, Integer> NEXT_CHARGE = new HashMap<>();

    private TowerService() {
    }

    // ---------------------------------------------------------------- 階の動き

    /** その階の動き（定義を読み直したら作り直す）。 */
    @Nullable
    public static FloorRuntime runtime(int floor) {
        int generation = FloorDefs.loader().generation();
        if (generation != runtimeGeneration) {
            RUNTIMES.clear();
            runtimeGeneration = generation;
        }
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null) {
            return null;
        }
        return RUNTIMES.computeIfAbsent(floor, n -> new FloorRuntime(def));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_TICK = Perf.key(TowerService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        if (now % 5 == 0) {
            checkGate(server);
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null) {
            return;
        }
        if (now % 100 == 0) {
            // 11月30日（見直し）：ボスが戻さずに消えた立石・光る裂け目（区画が閉じた・サーバーが止まった）を、前のブロックに戻す
            jp.amemaru.lostconnection.enemy.boss.TempBlocks.sweep(tower);
        }
        Map<Integer, List<ServerPlayer>> byFloor = new HashMap<>();
        for (ServerPlayer player : tower.players()) {
            FloorDef def = FloorDefs.floorAt(tower, player.position());
            if (def != null) {
                byFloor.computeIfAbsent(def.number(), k -> new ArrayList<>()).add(player);
            }
        }
        for (Map.Entry<Integer, List<ServerPlayer>> entry : byFloor.entrySet()) {
            FloorRuntime runtime = runtime(entry.getKey());
            if (runtime != null) {
                runtime.tick(tower, entry.getValue(), now);
            }
        }
        if (now % 5 == 0) {
            checkReturnCircles(tower, byFloor);
        }
        if (now % 10 == 0) {
            checkTablets(byFloor);
            // 11月30日：道中の仕組み（休み処・草むら・2つ目からの石板・救助と追跡のできごと）
            RouteService.tick(tower, byFloor, now);
        }
    }

    // ---------------------------------------------------------------- 古代記録の石板（Phase 0-A 9章「道標の石板・一」）

    /** 石板を読んだ人（ログインの間だけ覚える。近づいたときに一度だけ出す）。 */
    private static final Map<UUID, java.util.Set<Integer>> TABLET_SEEN = new HashMap<>();

    private static void checkTablets(Map<Integer, List<ServerPlayer>> byFloor) {
        for (Map.Entry<Integer, List<ServerPlayer>> entry : byFloor.entrySet()) {
            FloorDef def = FloorDefs.byNumber(entry.getKey());
            if (def == null || def.tablet() == null) {
                continue;
            }
            Vec3 at = def.world(Vec3.atCenterOf(def.tablet().pos()));
            for (ServerPlayer player : entry.getValue()) {
                if (player.position().distanceToSqr(at) <= 4.5 * 4.5
                        && TABLET_SEEN.computeIfAbsent(player.getUUID(), k -> new java.util.HashSet<>()).add(def.number())) {
                    readTablet(player, def);
                }
            }
        }
    }

    /** 石板の文字を出す（古代文字から、大結晶の仲立ちで読める字に変わる）。 */
    public static void readTablet(ServerPlayer player, FloorDef def) {
        FloorDef.Tablet tablet = def.tablet();
        if (tablet == null) {
            return;
        }
        showTablet(player, def, tablet);
    }

    /** 石板の文字を出し、同じ階・同じ名前の古代記録を記録帳に残す（11月30日：2つ目からの石板 {@link FloorRoute#tablets} にも）。 */
    public static void showTablet(ServerPlayer player, FloorDef def, FloorDef.Tablet tablet) {
        // 12月7日（その19の3の5）：古代語の眼鏡「第一頁」の解読。余白の隠し文字があれば、本文の続きに出す
        String text = tablet.text();
        String hidden = DecipherService.hiddenFor(player, def, tablet);
        if (hidden != null) {
            text = text + "\n" + hidden;
        }
        // 長い文（2枚の記録）は、読む時間を少し長くする
        int ticks = Math.max(160, Math.min(hidden != null ? 400 : 320, text.length() * 2));
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.ANCIENT, tablet.title(), text, ticks));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                1.0F, 0.6F);
        // Phase 6 その3：古代記録として記録帳に残す（同じ階・同じ名前の記録。エルネストに渡すと解読済みになる）
        for (jp.amemaru.lostconnection.guild.RecordDef record : jp.amemaru.lostconnection.guild.RecordDefs.sorted()) {
            if (record.floor() == def.number() && record.title().equals(tablet.title())) {
                jp.amemaru.lostconnection.guild.RecordService.find(player, record.id());
                break;
            }
        }
    }

    /** 11月30日：ボスの部屋のプリズム（boss_marks.prisms）を右クリックしたとき、向きを変える（しゃがむと逆回り。7階）。 */
    @SubscribeEvent
    public static void onRightClickPrism(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND
                || !player.level().dimension().equals(FloorDefs.TOWER)) {
            return;
        }
        FloorDef def = FloorDefs.floorAt(player.level(), player.position());
        if (def == null || def.features().bossMarks("prisms").isEmpty()) {
            return;
        }
        FloorRuntime runtime = runtime(def.number());
        BossRoom room = runtime == null ? null : runtime.bossRoom();
        if (room == null || !(room.boss() instanceof jp.amemaru.lostconnection.enemy.boss.Reflecta boss)) {
            return;
        }
        List<BlockPos> prisms = boss.prisms();
        for (int i = 0; i < prisms.size(); i++) {
            BlockPos p = prisms.get(i);
            if (event.getPos().equals(p) || event.getPos().equals(p.below())) {
                if (!room.fighting()) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.reflecta.prism_idle")
                            .withStyle(net.minecraft.ChatFormatting.GRAY), true);
                } else if (boss.turnPrism(i, player.isShiftKeyDown())) {
                    player.level().playSound(null, p, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE,
                            net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.2F);
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.reflecta.prism_turned",
                            Math.round(boss.prismYaw(i))).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
                }
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                return;
            }
        }
    }

    /** 石板を右クリックしたとき（何度でも読める）。 */
    @SubscribeEvent
    public static void onRightClickBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        if (!player.level().dimension().equals(FloorDefs.TOWER)) {
            return;
        }
        FloorDef def = FloorDefs.floorAt(player.level(), player.position());
        if (def == null) {
            return;
        }
        if (def.tablet() != null && event.getPos().distSqr(def.world(def.tablet().pos())) <= 2.0 * 2.0) {
            readTablet(player, def);
            return;
        }
        // 11月30日：2つ目からの石板
        for (FloorDef.Tablet tablet : def.features().route().tablets()) {
            if (event.getPos().distSqr(def.world(tablet.pos())) <= 2.0 * 2.0) {
                showTablet(player, def, tablet);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- 塔の門（街）

    /** 中央広場の真ん中（街を建てていなければ空）。 */
    public static Optional<BlockPos> cityOrigin(MinecraftServer server) {
        return CityCommands.builtOrigin(server.overworld());
    }

    private static void checkGate(MinecraftServer server) {
        Optional<BlockPos> origin = cityOrigin(server);
        if (origin.isEmpty()) {
            return;
        }
        Vec3 center = Vec3.atLowerCornerOf(origin.get()).add(GATE_CIRCLE);
        long now = server.overworld().getGameTime();
        for (ServerPlayer player : server.overworld().players()) {
            double dx = player.getX() - center.x;
            double dz = player.getZ() - center.z;
            double dy = player.getY() - center.y;
            boolean on = dx * dx + dz * dz <= GATE_RADIUS * GATE_RADIUS && dy > -1.0 && dy < 2.0 && !player.isSpectator();
            boolean was = ON_GATE.getOrDefault(player.getUUID(), false);
            ON_GATE.put(player.getUUID(), on);
            if (on && !was && now >= GATE_COOLDOWN.getOrDefault(player.getUUID(), 0L)) {
                GuideService.event(player, "tower_gate");
                openFloorSelect(player, false);
                ((ServerLevel) player.level()).sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.2, player.getZ(),
                        16, 0.6, 0.1, 0.6, 0.02);
            }
        }
    }

    /** 転移の円の上（か、その近く）にいるか。 */
    private static boolean nearGate(ServerPlayer player, double range) {
        if (player.level().dimension() != Level.OVERWORLD) {
            return false;
        }
        Optional<BlockPos> origin = cityOrigin(player.server);
        if (origin.isEmpty()) {
            return false;
        }
        Vec3 center = Vec3.atLowerCornerOf(origin.get()).add(GATE_CIRCLE);
        return player.position().distanceToSqr(center) <= range * range;
    }

    /** 行く階を選ぶ画面を開く（{@code fromNpc} は門番との会話から）。 */
    public static void openFloorSelect(ServerPlayer player, boolean fromNpc) {
        MinecraftServer server = player.server;
        ProgressionData progress = ProgressionData.get(server);
        TowerData tower = TowerData.get(server);
        ProgressionData.Scheduled next = progress.nextFloorUnlock();
        long now = System.currentTimeMillis();
        List<FloorSelectS2C.Entry> entries = new ArrayList<>();
        for (int n = 1; n <= FloorDefs.FLOOR_COUNT; n++) {
            FloorDef def = FloorDefs.byNumber(n);
            boolean unlocked = progress.isUnlocked(n);
            FloorSelectS2C.State state;
            if (unlocked && def != null && tower.isBuilt(n)) {
                state = FloorSelectS2C.State.OPEN;
            } else if (unlocked) {
                state = FloorSelectS2C.State.NOT_BUILT;
            } else if (next != null && next.value() == n) {
                state = FloorSelectS2C.State.NEXT;
            } else {
                state = FloorSelectS2C.State.LOCKED;
            }
            ProgressionData.FirstKill kill = progress.firstKill(n);
            int chapter = def != null ? def.chapter() : (n - 1) / 5 + 1;
            entries.add(new FloorSelectS2C.Entry(n, chapter, unlocked && def != null ? def.name() : "", state,
                    def != null ? def.recommendedMin() : 0, def != null ? def.recommendedMax() : 0,
                    kill == null ? "" : String.join("・", kill.members()),
                    state == FloorSelectS2C.State.NEXT && next != null ? next.atMillis() - now : 0L));
        }
        ModNetwork.sendTo(player, new FloorSelectS2C(progress.day(), List.copyOf(entries)));
    }

    /** 画面で階を選んだ（{@code FloorSelectC2S}）。 */
    public static void onFloorSelected(ServerPlayer player, int floor) {
        if (!nearGate(player, 14.0)) {
            player.displayClientMessage(Component.translatable("message.amemaru.tower.not_at_gate"), true);
            return;
        }
        FloorDef def = FloorDefs.byNumber(floor);
        ProgressionData progress = ProgressionData.get(player.server);
        if (def == null || !progress.isUnlocked(floor)) {
            player.displayClientMessage(Component.translatable("message.amemaru.tower.locked").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!TowerData.get(player.server).isBuilt(floor) || FloorDefs.towerLevel(player.server) == null) {
            player.displayClientMessage(Component.translatable("message.amemaru.tower.not_built").withStyle(ChatFormatting.RED), true);
            return;
        }
        // 12月14日：2回目からの決戦に加わっていない人は、決戦の間は20階へ行けない【補完】
        if (jp.amemaru.lostconnection.tower.finale.FinaleRematch.blocksFloor(player, floor)) {
            player.displayClientMessage(Component.translatable("finale.amemaru.rematch.blocked_floor").withStyle(ChatFormatting.RED), true);
            return;
        }
        // 同じパーティで、転移の円の上にいるメンバーも一緒に
        List<ServerPlayer> travelers = new ArrayList<>();
        travelers.add(player);
        Party party = PartyManager.get(player.server).partyOf(player.getUUID());
        if (party != null) {
            for (UUID member : party.members()) {
                ServerPlayer other = player.server.getPlayerList().getPlayer(member);
                if (other != null && other != player && nearGate(other, GATE_RADIUS + 0.5)) {
                    travelers.add(other);
                }
            }
        }
        for (ServerPlayer traveler : travelers) {
            if (jp.amemaru.lostconnection.tower.finale.FinaleRematch.blocksFloor(traveler, floor)) {
                traveler.displayClientMessage(Component.translatable("finale.amemaru.rematch.blocked_floor").withStyle(ChatFormatting.RED), true);
                continue;
            }
            enterFloor(traveler, def);
        }
    }

    /** 階の入口へ移る。初めてなら、章題と階の名前を出す。 */
    public static void enterFloor(ServerPlayer player, FloorDef def) {
        ServerLevel tower = FloorDefs.towerLevel(player.server);
        if (tower == null) {
            return;
        }
        Vec3 at = def.world(def.entrance().pos());
        // 11月27日：バニラのエンダーマンの音と光の粒の代わりに、発つ所と着く所に魔法陣（TravelFxS2C）
        jp.amemaru.lostconnection.network.s2c.TravelFxS2C.depart(player.serverLevel(), player.position());
        player.teleportTo(tower, at.x, at.y, at.z, def.entrance().yaw(), 0.0F);
        jp.amemaru.lostconnection.network.s2c.TravelFxS2C.arrive(tower, at);
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        boolean first = data != null && data.getStory().markVisited(def.number());
        String upper = first && !def.chapterTitle().isEmpty() ? def.chapterTitle()
                : Component.translatable("message.amemaru.tower.floor_label").getString();
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.TITLE, upper, def.title(), first ? 100 : 60));
        if (data != null) {
            GuideService.refresh(player, data);
        }
        if (first) {
            StoryEventManager.trigger(player.server, "floor_enter", def.number(), List.of(player));
        }
        AmemaruMod.LOGGER.info("[amemaru] {} entered floor {}", player.getGameProfile().getName(), def.number());
    }

    /** 街の塔の門へ戻る。 */
    public static void returnToGate(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        Optional<BlockPos> origin = cityOrigin(player.server);
        Vec3 at;
        float yaw = 0.0F;
        if (origin.isPresent()) {
            at = Vec3.atLowerCornerOf(origin.get()).add(GATE_RETURN);
        } else {
            BlockPos spawn = overworld.getSharedSpawnPos();
            at = Vec3.atBottomCenterOf(spawn);
            yaw = overworld.getSharedSpawnAngle();
        }
        GATE_COOLDOWN.put(player.getUUID(), overworld.getGameTime() + 60);
        // 11月27日：発つ所と着く所に魔法陣
        jp.amemaru.lostconnection.network.s2c.TravelFxS2C.depart(player.serverLevel(), player.position());
        player.teleportTo(overworld, at.x, at.y, at.z, yaw, 0.0F);
        jp.amemaru.lostconnection.network.s2c.TravelFxS2C.arrive(overworld, at);
    }

    // ---------------------------------------------------------------- 次の階への円（11月24日）

    /**
     * 次の階へ進めない理由（進めるなら null）。次の階が定義にない・開いていない・建ててないとき。
     *
     * @param floor 今いる階
     */
    @Nullable
    public static Component nextFloorBlocked(MinecraftServer server, int floor) {
        int next = floor + 1;
        FloorDef def = FloorDefs.byNumber(next);
        if (def == null || next > FloorDefs.FLOOR_COUNT) {
            return Component.translatable("message.amemaru.tower.next.none").withStyle(ChatFormatting.GRAY);
        }
        ProgressionData progress = ProgressionData.get(server);
        if (!progress.isUnlocked(next)) {
            ProgressionData.Scheduled scheduled = progress.nextFloorUnlock();
            if (scheduled != null && scheduled.value() == next) {
                long minutes = Math.max(1L, (scheduled.atMillis() - System.currentTimeMillis() + 59_999L) / 60_000L);
                String wait = minutes >= 60 ? Component.translatable("message.amemaru.tower.next.hours", (minutes + 59) / 60).getString()
                        : Component.translatable("message.amemaru.tower.next.minutes", minutes).getString();
                return Component.translatable("message.amemaru.tower.next.scheduled", next, wait).withStyle(ChatFormatting.GOLD);
            }
            return Component.translatable("message.amemaru.tower.next.locked", next).withStyle(ChatFormatting.GOLD);
        }
        if (!TowerData.get(server).isBuilt(next) || FloorDefs.towerLevel(server) == null) {
            return Component.translatable("message.amemaru.tower.next.not_built", next).withStyle(ChatFormatting.GRAY);
        }
        return null;
    }

    /** 次の階への円に立っている：進めるなら溜めてから進み、進めなければ理由を出す。 */
    private static void stepOnNextCircle(ServerLevel tower, ServerPlayer player, FloorDef def) {
        Component blocked = nextFloorBlocked(player.server, def.number());
        // 12月14日：2回目からの決戦に加わっていない人は、決戦の間は20階へ行けない【補完】
        if (blocked == null && jp.amemaru.lostconnection.tower.finale.FinaleRematch.blocksFloor(player, def.number() + 1)) {
            blocked = Component.translatable("finale.amemaru.rematch.blocked_floor").withStyle(ChatFormatting.RED);
        }
        if (blocked != null) {
            NEXT_CHARGE.remove(player.getUUID());
            player.displayClientMessage(blocked, true);
            return;
        }
        int charge = NEXT_CHARGE.merge(player.getUUID(), 5, Integer::sum);
        if (charge >= RETURN_TICKS) {
            NEXT_CHARGE.remove(player.getUUID());
            goToNextFloor(player, def.number());
            return;
        }
        player.displayClientMessage(Component.translatable("message.amemaru.tower.next.going", def.number() + 1,
                Math.max(1, (RETURN_TICKS - charge + 19) / 20)).withStyle(ChatFormatting.YELLOW), true);
        tower.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.1, player.getZ(), 5, 0.5, 0.0, 0.5, 0.03);
    }

    /**
     * 次の階の入口へ進む（ボスの部屋の「次の階への円」から。進めないときは何もせず false）。
     *
     * @param floor 今いる階
     */
    public static boolean goToNextFloor(ServerPlayer player, int floor) {
        if (nextFloorBlocked(player.server, floor) != null
                || jp.amemaru.lostconnection.tower.finale.FinaleRematch.blocksFloor(player, floor + 1)) {
            return false;
        }
        FloorDef next = FloorDefs.byNumber(floor + 1);
        if (next == null) {
            return false;
        }
        enterFloor(player, next);
        AmemaruMod.LOGGER.info("[amemaru] {} went on from floor {} to floor {}", player.getGameProfile().getName(), floor, floor + 1);
        return true;
    }

    private static void checkReturnCircles(ServerLevel tower, Map<Integer, List<ServerPlayer>> byFloor) {
        for (Map.Entry<Integer, List<ServerPlayer>> entry : byFloor.entrySet()) {
            FloorDef def = FloorDefs.byNumber(entry.getKey());
            FloorRuntime runtime = runtime(entry.getKey());
            if (def == null) {
                continue;
            }
            Vec3 origin = def.originVec();
            boolean bossIdle = def.bossRoom() != null && runtime != null && runtime.bossRoom() != null && runtime.bossRoom().exitOpen();
            FloorDef.Circle nextCircle = def.bossRoom() == null ? null : def.bossRoom().next();
            boolean nextOpen = nextCircle != null && bossIdle && nextFloorBlocked(tower.getServer(), def.number()) == null;
            if (nextOpen && tower.getGameTime() % 10 == 0) {
                // 次の階が開いていれば、円から金の光が昇る
                Vec3 c = origin.add(nextCircle.center());
                tower.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 0.2, c.z, 3, nextCircle.radius() * 0.45, 0.05,
                        nextCircle.radius() * 0.45, 0.03);
                tower.sendParticles(ParticleTypes.WAX_OFF, c.x, c.y + 1.2, c.z, 2, nextCircle.radius() * 0.4, 0.6,
                        nextCircle.radius() * 0.4, 0.0);
            }
            for (ServerPlayer player : entry.getValue()) {
                if (nextCircle != null && bossIdle && !player.isSpectator() && nextCircle.contains(player.position(), origin)) {
                    RETURN_CHARGE.remove(player.getUUID());
                    stepOnNextCircle(tower, player, def);
                    continue;
                }
                NEXT_CHARGE.remove(player.getUUID());
                boolean inEntrance = def.returnCircle().contains(player.position(), origin);
                boolean inExit = def.bossRoom() != null && runtime != null && runtime.bossRoom() != null
                        && runtime.bossRoom().exitOpen() && def.bossRoom().exit().contains(player.position(), origin);
                if ((inEntrance || inExit) && !player.isSpectator()) {
                    int charge = RETURN_CHARGE.merge(player.getUUID(), 5, Integer::sum);
                    if (charge >= RETURN_TICKS) {
                        RETURN_CHARGE.remove(player.getUUID());
                        returnToGate(player);
                    } else {
                        player.displayClientMessage(Component.translatable("message.amemaru.tower.returning",
                                Math.max(1, (RETURN_TICKS - charge + 19) / 20)).withStyle(ChatFormatting.AQUA), true);
                        tower.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.1, player.getZ(), 4, 0.5, 0.0, 0.5, 0.02);
                    }
                } else {
                    RETURN_CHARGE.remove(player.getUUID());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ON_GATE.remove(id);
        GATE_COOLDOWN.remove(id);
        RETURN_CHARGE.remove(id);
        NEXT_CHARGE.remove(id);
        TABLET_SEEN.remove(id);
        RouteService.forget(id);
    }

    // ---------------------------------------------------------------- 石柱

    /** その人が、その階の石柱をすべて起動したか（封印を通れるか）。 */
    public static boolean pillarsComplete(ServerPlayer player, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null) {
            return true;
        }
        // Phase 8 その1：2階は、迷いの森の区画がすべてつながったら（みんな）。11月24日：名のある魔物をすべて倒した印も（人ごと）
        FloorFeatures features = def.features();
        if (features.requires(FloorFeatures.SEAL_LOST_WOODS)
                && !jp.amemaru.lostconnection.tower.forest.LostWoodsService.allTied(player.server, def)) {
            return false;
        }
        if (features.requires(FloorFeatures.SEAL_GUARDIANS) && guardiansDefeated(player, def) < namedGuardians(def).size()) {
            return false;
        }
        if (features.requires(FloorFeatures.SEAL_FLOODGATES)
                && !jp.amemaru.lostconnection.tower.waterway.FloodgateService.allOpen(player.server, def)) {
            return false;
        }
        // 11月24日（4階）：崩れた壁画をすべて元に戻したら（みんな）。前は数えておらず、壁画を戻さなくても封印が開いた
        if (features.requires(FloorFeatures.SEAL_MURALS)
                && !jp.amemaru.lostconnection.tower.temple.TempleService.allSolved(player.server, def)) {
            return false;
        }
        // 11月25日（6階）：記憶の氷像をすべて溶かしたら（みんな）
        if (features.requires(FloorFeatures.SEAL_STATUES)
                && !jp.amemaru.lostconnection.tower.village.VillageService.allThawed(player.server, def)) {
            return false;
        }
        // 11月25日（7階）：光の迷路をすべて解いたら（みんな）・合言葉の扉で合言葉がそろった人（人ごと）
        if (features.requires(FloorFeatures.SEAL_LIGHTS)
                && !jp.amemaru.lostconnection.tower.iceforest.LightMazeService.allSolved(player.server, def)) {
            return false;
        }
        if (features.requires(FloorFeatures.SEAL_PASSPHRASE)
                && !jp.amemaru.lostconnection.tower.iceforest.PassphraseService.passed(player, def.number())) {
            return false;
        }
        // 11月25日（8階）：鐘の組をすべて正しい順番で鳴らしたら（みんな）
        if (features.requires(FloorFeatures.SEAL_BELLS)
                && !jp.amemaru.lostconnection.tower.lake.BellService.allSolved(player.server, def)) {
            return false;
        }
        // 11月28日（9階）：王家の肖像画がすべて戻ったら（みんな）
        if (features.requires(FloorFeatures.SEAL_LINEAGE)
                && !jp.amemaru.lostconnection.tower.castle.LineageService.allSolved(player.server, def)) {
            return false;
        }
        // 11月30日（10階）：記憶の灯の組（忘却の大門）がすべて開いたら（みんな）
        if (features.requires(FloorFeatures.SEAL_LAMPS)
                && !jp.amemaru.lostconnection.tower.throne.MemoryLampService.allOpen(player.server, def)) {
            return false;
        }
        // 11月30日（11階）：線路の荷車が、目当て（選鉱場の砕石機）に届いたら（みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_TRACKS)
                && !jp.amemaru.lostconnection.tower.mine.TrackService.allDelivered(player.server, def)) {
            return false;
        }
        // 12月1日（12階）：双つの炉で鍵を鍛え、大金床の間の大扉が開いたら（みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_FORGE)
                && !jp.amemaru.lostconnection.tower.forge.ForgeService.allOpen(player.server, def)) {
            return false;
        }
        // 12月1日（13階）：記録を再構成し、記録庫の大扉が開いたら（みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_ARCHIVE)
                && !jp.amemaru.lostconnection.tower.archive.ArchiveService.allOpen(player.server, def)) {
            return false;
        }
        // 12月1日（14階）：4つの封印をほぼ同時に解き、第一隔壁が開いたら（みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_BULKHEAD)
                && !jp.amemaru.lostconnection.tower.lab.BulkheadService.allOpen(player.server, def)) {
            return false;
        }
        // 12月1日（15階）：切られた仲間と結び直して、結び門がすべて開いたら（みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_KNOTS)
                && !jp.amemaru.lostconnection.tower.nexus.NexusService.allOpen(player.server, def)) {
            return false;
        }
        // 12月6日（16階）：灯の橋をその日のうちにすべて架け、天門の枠の灯がそろったら（みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_BRIDGES)
                && !jp.amemaru.lostconnection.tower.sky.SkyService.allLit(player.server, def)) {
            return false;
        }
        // 12月6日（17階）：大つぼみの門が、その日のうちに開いたら（記憶の花が咲きそろった。みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_BLOOMS)
                && !jp.amemaru.lostconnection.tower.garden.GardenService.greatOpen(player.server, def)) {
            return false;
        }
        // 12月7日（18階）：誓いの文が、その日のうちに完成したら（欠片が4つそろった。みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_OATH)
                && !jp.amemaru.lostconnection.tower.sanctum.SanctumService.oathComplete(player.server, def)) {
            return false;
        }
        // 12月7日（19階）：循環路が、その日のうちに決まった数つながったら（光の糸を運んで結節につないだ。みんな。その日のうち）
        if (features.requires(FloorFeatures.SEAL_CIRCUITS)
                && !jp.amemaru.lostconnection.tower.core.CoreService.enough(player.server, def)) {
            return false;
        }
        if (!features.requires(FloorFeatures.SEAL_PILLARS) || def.pillars().isEmpty()) {
            return true;
        }
        int all = (1 << def.pillars().size()) - 1;
        return PlayerDataCapability.get(player).map(data -> (data.getStory().pillars(floor) & all) == all).orElse(false);
    }

    /**
     * 石柱を起動する。本人と、同じパーティのメンバーに数える【補完】。触れた人には、その石柱の古代文字の一行を出す
     * （もう起動していても、もう一度読める）。
     */
    public static void activatePillar(ServerPlayer player, int floor, int index, BlockPos pos) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || index < 0 || index >= def.pillars().size()) {
            return;
        }
        FloorDef.PillarDef pillar = def.pillars().get(index);
        ServerLevel level = (ServerLevel) player.level();
        // 起動する前の課題（11月22日）：まだ起動していなくて、課題も終えていなければ、手がかりを出して止める
        PlayerData self = PlayerDataCapability.get(player).orElse(null);
        if (pillar.requires() != null && self != null && !player.isCreative() && (self.getStory().pillars(floor) & (1 << index)) == 0
                && !self.getStory().pillarAwake(floor, index) && !meetRequirement(player, self, def, pillar, level, pos)) {
            return;
        }
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.ANCIENT, Component.translatable("message.amemaru.pillar.label",
                index + 1).getString(), pillar.line(), 120));
        List<ServerPlayer> credited = new ArrayList<>();
        credited.add(player);
        Party party = PartyManager.get(player.server).partyOf(player.getUUID());
        if (party != null) {
            for (UUID member : party.members()) {
                ServerPlayer other = player.server.getPlayerList().getPlayer(member);
                if (other != null && other != player) {
                    credited.add(other);
                }
            }
        }
        boolean any = false;
        for (ServerPlayer target : credited) {
            PlayerData data = PlayerDataCapability.get(target).orElse(null);
            if (data == null || !data.getStory().activatePillar(floor, index)) {
                continue;
            }
            any = true;
            int count = Integer.bitCount(data.getStory().pillars(floor) & ((1 << def.pillars().size()) - 1));
            int total = def.pillars().size();
            if (target != player) {
                target.sendSystemMessage(Component.translatable("message.amemaru.pillar.by_party", player.getGameProfile().getName(),
                        index + 1, count, total).withStyle(ChatFormatting.AQUA));
                if (target.level() == level && def.contains(target.position())) {
                    ModNetwork.sendTo(target, new StoryTextS2C(StoryTextS2C.Kind.ANCIENT, Component.translatable("message.amemaru.pillar.label",
                            index + 1).getString(), pillar.line(), 120));
                }
            } else {
                target.sendSystemMessage(Component.translatable("message.amemaru.pillar.activated", index + 1, count, total)
                        .withStyle(ChatFormatting.AQUA));
            }
            if (count >= total) {
                target.sendSystemMessage(Component.literal(def.pillarsDoneMessage().isEmpty()
                        ? Component.translatable("message.amemaru.pillar.done").getString() : def.pillarsDoneMessage())
                        .withStyle(ChatFormatting.GOLD));
                target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS,
                        0.8F, 1.2F);
            }
            GuideService.refresh(target, data);
            jp.amemaru.lostconnection.guild.GuildHooks.onPillarActivated(target);
        }
        if (any) {
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.4F, 0.9F);
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 40, 0.4, 1.2, 0.4, 0.06);
        } else {
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    // ---------------------------------------------------------------- 石柱の課題・守り手・仕掛け石・宝箱（11月22日【補完】）

    /** 石柱の課題を、いまこなせるか（光のかけらを持っていれば使う）。こなせなければ手がかりを出して false。 */
    private static boolean meetRequirement(ServerPlayer player, PlayerData data, FloorDef def, FloorDef.PillarDef pillar, ServerLevel level,
                                           BlockPos pos) {
        FloorDef.Requirement req = pillar.requires();
        if (FloorDef.Requirement.ITEMS.equals(req.type()) && req.item() != null) {
            net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(req.item());
            int have = item == null ? 0 : player.getInventory().countItem(item);
            if (item != null && have >= req.count()) {
                net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
                int left = req.count();
                for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
                    net.minecraft.world.item.ItemStack stack = inventory.getItem(slot);
                    if (stack.is(item)) {
                        int take = Math.min(left, stack.getCount());
                        stack.shrink(take);
                        left -= take;
                    }
                }
                data.getStory().wakePillar(def.number(), pillar.index());
                player.sendSystemMessage(Component.translatable("message.amemaru.pillar.items_used",
                        Component.translatable(item.getDescriptionId()), req.count()).withStyle(ChatFormatting.AQUA));
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4F, 1.4F);
                level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 60, 1.6, 0.8, 1.6, 0.02);
                return true;
            }
            hint(player, req, level, pos, item == null ? Component.literal("?") : Component.translatable(item.getDescriptionId()), have);
            return false;
        }
        hint(player, req, level, pos, Component.empty(), 0);
        return false;
    }

    private static void hint(ServerPlayer player, FloorDef.Requirement req, ServerLevel level, BlockPos pos, Component item, int have) {
        Component text = FloorDef.Requirement.ITEMS.equals(req.type())
                ? Component.translatable("message.amemaru.pillar.need_items", item, have, req.count())
                : Component.translatable("message.amemaru.pillar.need_guardian");
        if (!req.hint().isEmpty()) {
            player.sendSystemMessage(Component.literal(req.hint()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        player.displayClientMessage(text.copy().withStyle(ChatFormatting.YELLOW), true);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 0.6F);
    }

    /** 仕掛け石を押した。 */
    public static void pressSwitch(ServerPlayer player, int floor, String group, int index, BlockPos pos) {
        FloorRuntime runtime = runtime(floor);
        if (runtime == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        runtime.gates().press(level, player, group, index, player.server.overworld().getGameTime());
    }

    /** 古代の宝箱を開けた（人それぞれ1度だけ。中身はノットと、宝箱の決まりの品）。 */
    public static void openChest(ServerPlayer player, int floor, int index, BlockPos pos) {
        FloorDef def = FloorDefs.byNumber(floor);
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (def == null || data == null || index < 0 || index >= def.extras().chests().size()
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        int total = openableChests(def);
        FloorDef.ChestDef guarded = def.extras().chests().get(index);
        if (!guarded.guardian().isEmpty() && !data.getStory().has(guardianFlag(floor, guarded.guardian()))) {
            // Phase 8 その1：守り手（名のある魔物）を倒すまでは開かない（開けた印も付けない）
            FloorDef.Guardian g = def.extras().guardian(guarded.guardian());
            jp.amemaru.lostconnection.enemy.EnemyDef ed = g == null ? null
                    : jp.amemaru.lostconnection.enemy.EnemyDefs.get(g.variant() != null ? g.variant() : g.enemy());
            player.displayClientMessage(Component.translatable("message.amemaru.chest.guarded", ed == null ? guarded.guardian() : ed.name())
                    .withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.8F, 1.0F);
            return;
        }
        FloorDef.ChestDef chosen = chosenInstead(def, data, guarded);
        if (chosen != null && !data.getStory().chestOpened(floor, index)) {
            // 11月30日：選ぶ宝箱。同じ組の、ほかの宝箱をもう開けた
            player.displayClientMessage(Component.translatable("message.amemaru.chest.chosen").withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.8F, 0.8F);
            return;
        }
        if (!data.getStory().openChest(floor, index)) {
            player.displayClientMessage(Component.translatable("message.amemaru.chest.already", data.getStory().chestCount(floor), total)
                    .withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.6F, 1.2F);
            return;
        }
        FloorDef.ChestDef chest = def.extras().chests().get(index);
        long knots = chest.knotsMin();
        if (chest.knotsMax() > chest.knotsMin()) {
            knots += level.random.nextInt(chest.knotsMax() - chest.knotsMin() + 1);
        }
        if (knots > 0) {
            jp.amemaru.lostconnection.economy.Wallet.give(player, data, knots, "ancient chest");
        }
        int items = chest.lootTable() == null ? 0
                : jp.amemaru.lostconnection.loot.DropService.dropChest(player, chest.lootTable(), Vec3.atCenterOf(pos).add(0.0, 0.7, 0.0));
        // ノット（お金）を手に入れる仕組みは Phase 6。宝箱の決まりに knots_min・knots_max がなければ品物だけ（11月22日）
        player.sendSystemMessage((knots > 0
                ? Component.translatable("message.amemaru.chest.opened_knots", data.getStory().chestCount(floor), total, knots, items)
                : Component.translatable("message.amemaru.chest.opened", data.getStory().chestCount(floor), total, items))
                .withStyle(ChatFormatting.GOLD));
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.3F);
        jp.amemaru.lostconnection.guild.GuildHooks.onChestOpened(player);
        level.sendParticles(ParticleTypes.WAX_OFF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.05);
        AmemaruMod.LOGGER.info("[amemaru] {} opened ancient chest {} of floor {} ({} knots, {} item(s))", player.getGameProfile().getName(),
                index, floor, knots, items);
    }

    /**
     * 選ぶ宝箱（11月30日）：{@code chest} と同じ組（{@code choice}）の宝箱のうち、その人がもう開けたもの（なければ null）。
     */
    @Nullable
    public static FloorDef.ChestDef chosenInstead(FloorDef def, PlayerData data, FloorDef.ChestDef chest) {
        if (chest.choice().isEmpty()) {
            return null;
        }
        for (FloorDef.ChestDef other : def.extras().chests()) {
            if (other.index() != chest.index() && chest.choice().equals(other.choice())
                    && data.getStory().chestOpened(def.number(), other.index())) {
                return other;
            }
        }
        return null;
    }

    /** その階で、ひとりが開けられる宝箱の数（選ぶ宝箱は、組ごとに1つ）。 */
    public static int openableChests(FloorDef def) {
        int total = 0;
        java.util.Set<String> groups = new java.util.HashSet<>();
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (chest.choice().isEmpty() || groups.add(chest.choice())) {
                total++;
            }
        }
        return total;
    }

    /** 名のある魔物（守り手）を倒した印の名前（Phase 8 その1）。 */
    /** その階の名のある魔物（宝箱の守り手。石柱の守り手ではない）。封印の条件 guardians で数える。 */
    public static List<FloorDef.Guardian> namedGuardians(FloorDef def) {
        List<FloorDef.Guardian> list = new ArrayList<>();
        for (FloorDef.Guardian guardian : def.extras().guardians()) {
            if (guardian.pillar() < 0) {
                list.add(guardian);
            }
        }
        return list;
    }

    /** その人が倒した、その階の名のある魔物の数。 */
    public static int guardiansDefeated(ServerPlayer player, FloorDef def) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0;
        }
        int count = 0;
        for (FloorDef.Guardian guardian : namedGuardians(def)) {
            if (data.getStory().has(guardianFlag(def.number(), guardian.id()))) {
                count++;
            }
        }
        return count;
    }

    /** 封印を通れないわけ（足りないもの）。通れるなら null。 */
    @Nullable
    public static Component sealLockedMessage(ServerPlayer player, FloorDef def) {
        FloorFeatures features = def.features();
        if (features.requires(FloorFeatures.SEAL_LOST_WOODS)
                && !jp.amemaru.lostconnection.tower.forest.LostWoodsService.allTied(player.server, def)) {
            int tied = Integer.bitCount(jp.amemaru.lostconnection.tower.forest.LostWoodsService.tieBits(player.server, def));
            return Component.translatable("message.amemaru.seal.woods", tied, features.lostWoods().size());
        }
        if (features.requires(FloorFeatures.SEAL_FLOODGATES)
                && !jp.amemaru.lostconnection.tower.waterway.FloodgateService.allOpen(player.server, def)) {
            int[] gates = jp.amemaru.lostconnection.tower.waterway.FloodgateService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.floodgates", gates[0], gates[1]);
        }
        if (features.requires(FloorFeatures.SEAL_MURALS)
                && !jp.amemaru.lostconnection.tower.temple.TempleService.allSolved(player.server, def)) {
            int[] murals = jp.amemaru.lostconnection.tower.temple.TempleService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.murals", murals[0], murals[1]);
        }
        if (features.requires(FloorFeatures.SEAL_STATUES)
                && !jp.amemaru.lostconnection.tower.village.VillageService.allThawed(player.server, def)) {
            int[] statues = jp.amemaru.lostconnection.tower.village.VillageService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.statues", statues[0], statues[1]);
        }
        if (features.requires(FloorFeatures.SEAL_LIGHTS)
                && !jp.amemaru.lostconnection.tower.iceforest.LightMazeService.allSolved(player.server, def)) {
            int[] mazes = jp.amemaru.lostconnection.tower.iceforest.LightMazeService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.lights", mazes[0], mazes[1]);
        }
        if (features.requires(FloorFeatures.SEAL_BELLS)
                && !jp.amemaru.lostconnection.tower.lake.BellService.allSolved(player.server, def)) {
            int[] bells = jp.amemaru.lostconnection.tower.lake.BellService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.bells", bells[0], bells[1]);
        }
        if (features.requires(FloorFeatures.SEAL_LINEAGE)
                && !jp.amemaru.lostconnection.tower.castle.LineageService.allSolved(player.server, def)) {
            int[] lineage = jp.amemaru.lostconnection.tower.castle.LineageService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.lineage", lineage[0], lineage[1]);
        }
        if (features.requires(FloorFeatures.SEAL_LAMPS)
                && !jp.amemaru.lostconnection.tower.throne.MemoryLampService.allOpen(player.server, def)) {
            int[] lamps = jp.amemaru.lostconnection.tower.throne.MemoryLampService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.lamps", lamps[0], lamps[1]);
        }
        if (features.requires(FloorFeatures.SEAL_TRACKS)
                && !jp.amemaru.lostconnection.tower.mine.TrackService.allDelivered(player.server, def)) {
            int[] tracks = jp.amemaru.lostconnection.tower.mine.TrackService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.tracks", tracks[0], tracks[1]);
        }
        if (features.requires(FloorFeatures.SEAL_FORGE)
                && !jp.amemaru.lostconnection.tower.forge.ForgeService.allOpen(player.server, def)) {
            int[] forged = jp.amemaru.lostconnection.tower.forge.ForgeService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.forge", forged[0], forged[1]);
        }
        if (features.requires(FloorFeatures.SEAL_ARCHIVE)
                && !jp.amemaru.lostconnection.tower.archive.ArchiveService.allOpen(player.server, def)) {
            int[] rebuilt = jp.amemaru.lostconnection.tower.archive.ArchiveService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.archive", rebuilt[0], rebuilt[1]);
        }
        if (features.requires(FloorFeatures.SEAL_BULKHEAD)
                && !jp.amemaru.lostconnection.tower.lab.BulkheadService.allOpen(player.server, def)) {
            int[] seals = jp.amemaru.lostconnection.tower.lab.BulkheadService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.bulkhead", seals[1]);
        }
        if (features.requires(FloorFeatures.SEAL_KNOTS)
                && !jp.amemaru.lostconnection.tower.nexus.NexusService.allOpen(player.server, def)) {
            int[] gates = jp.amemaru.lostconnection.tower.nexus.NexusService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.knots", gates[0], gates[1]);
        }
        if (features.requires(FloorFeatures.SEAL_BRIDGES)
                && !jp.amemaru.lostconnection.tower.sky.SkyService.allLit(player.server, def)) {
            FloorFeatures.Sky sky = features.sky();
            return Component.translatable("message.amemaru.seal.bridges", jp.amemaru.lostconnection.tower.sky.SkyService.litCount(player.server, def),
                    sky == null ? 0 : sky.required().size());
        }
        if (features.requires(FloorFeatures.SEAL_BLOOMS)
                && !jp.amemaru.lostconnection.tower.garden.GardenService.greatOpen(player.server, def)) {
            int[] blooms = jp.amemaru.lostconnection.tower.garden.GardenService.greatCount(player.server, def);
            return Component.translatable("message.amemaru.seal.blooms", blooms[0], blooms[1]);
        }
        if (features.requires(FloorFeatures.SEAL_OATH)
                && !jp.amemaru.lostconnection.tower.sanctum.SanctumService.oathComplete(player.server, def)) {
            int[] oath = jp.amemaru.lostconnection.tower.sanctum.SanctumService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.oath", oath[0], oath[1]);
        }
        if (features.requires(FloorFeatures.SEAL_CIRCUITS)
                && !jp.amemaru.lostconnection.tower.core.CoreService.enough(player.server, def)) {
            int[] circuits = jp.amemaru.lostconnection.tower.core.CoreService.count(player.server, def);
            return Component.translatable("message.amemaru.seal.circuits", circuits[0], circuits[1]);
        }
        if (features.requires(FloorFeatures.SEAL_GUARDIANS)) {
            int done = guardiansDefeated(player, def);
            int total = namedGuardians(def).size();
            if (done < total) {
                return Component.translatable("message.amemaru.seal.guardians", done, total);
            }
        }
        if (features.requires(FloorFeatures.SEAL_PASSPHRASE)
                && !jp.amemaru.lostconnection.tower.iceforest.PassphraseService.passed(player, def.number())) {
            return Component.translatable("message.amemaru.seal.passphrase");
        }
        if (!pillarsComplete(player, def.number())) {
            int count = PlayerDataCapability.get(player).map(d -> Integer.bitCount(d.getStory().pillars(def.number()))).orElse(0);
            return Component.translatable("message.amemaru.seal.locked", count, def.pillars().size());
        }
        return null;
    }

    public static net.minecraft.resources.ResourceLocation guardianFlag(int floor, String id) {
        return AmemaruMod.id("guardian/floor" + floor + "/" + id);
    }

    /** 守り手が倒れた（倒した人がいてもいなくても）：決まった秒数のあとにまた出す。 */
    public static void onGuardianDied(jp.amemaru.lostconnection.enemy.AmemaruMob mob) {
        FloorRuntime runtime = runtime(mob.guardianFloor());
        if (runtime != null && mob.getServer() != null) {
            runtime.guardians().onDefeated(mob.guardianId(), mob.getServer().overworld().getGameTime());
        }
    }

    /** 守り手を倒した人たち（パーティを含む。ドロップを受け取る人）の石柱の課題を終えた印をつける。 */
    public static void creditGuardian(jp.amemaru.lostconnection.enemy.AmemaruMob mob, List<ServerPlayer> receivers) {
        FloorDef def = FloorDefs.byNumber(mob.guardianFloor());
        FloorDef.Guardian guardian = def == null ? null : def.extras().guardian(mob.guardianId());
        if (guardian == null) {
            return;
        }
        Component name = mob.def() != null ? Component.literal(mob.def().name()) : mob.getDisplayName();
        for (ServerPlayer player : receivers) {
            PlayerData data = PlayerDataCapability.get(player).orElse(null);
            if (data == null) {
                continue;
            }
            if (guardian.pillar() >= 0 && data.getStory().wakePillar(def.number(), guardian.pillar())) {
                player.sendSystemMessage(Component.translatable("message.amemaru.guardian.defeated", name, guardian.pillar() + 1)
                        .withStyle(ChatFormatting.AQUA));
            }
            // Phase 8 その1：名のある魔物を倒した印（守り手のいる宝箱を開けられる）
            if (data.getStory().add(guardianFlag(def.number(), guardian.id())) && guardian.pillar() < 0) {
                player.sendSystemMessage(Component.translatable("message.amemaru.guardian.defeated_named", name).withStyle(ChatFormatting.AQUA));
                data.markDirty(PlayerData.SYNC_STORY);
            }
        }
    }

    /** 階の中だけのドロップ（光のかけら）：その階の決まりに合う敵なら、倒した人に落とす。 */
    public static void extraDrops(jp.amemaru.lostconnection.enemy.AmemaruMob mob, ServerLevel level, ServerPlayer player, PlayerData data) {
        FloorDef def = FloorDefs.floorAt(level, mob.position());
        if (def == null || def.extras().drops().isEmpty()) {
            return;
        }
        for (FloorDef.ExtraDrop drop : def.extras().drops()) {
            if (!drop.enemy().equals(mob.enemyId())) {
                continue;
            }
            if (drop.pillar() >= 0 && ((data.getStory().pillars(def.number()) & (1 << drop.pillar())) != 0
                    || data.getStory().pillarAwake(def.number(), drop.pillar()))) {
                continue;
            }
            net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(drop.item());
            if (item == null || player.getInventory().countItem(item) >= drop.keep() || level.random.nextDouble() * 100.0 >= drop.chance()) {
                continue;
            }
            net.minecraft.world.phys.Vec3 at = mob.dropPosition();
            jp.amemaru.lostconnection.loot.LootItemEntity.spawn(level, at.x, at.y + 0.5, at.z,
                    new net.minecraft.world.item.ItemStack(item), player.getUUID(), -1);
        }
    }
}
