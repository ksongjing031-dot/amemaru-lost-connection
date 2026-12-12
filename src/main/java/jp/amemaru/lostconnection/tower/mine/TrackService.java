package jp.amemaru.lostconnection.tower.mine;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.TracksS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * 11階「灼熱の坑道」の線路（11月30日。Phase 0-A 9章の11階「トロッコの線路の切り替え（分かれ道ごとに担当を決める）」・ボス
 * 「線路を切り替えてトロッコをぶつけると装甲が剥がれる」）【補完】。
 *
 * <ul>
 *   <li>荷車（{@link OreCart}）は、線路のそばに人がいる間（{@code activation}）、{@code interval} 秒ごとに始まりの道すじから走り出す
 *       （毎秒 {@code speed}）。荷車は決まった線路の上だけを進む（バニラのトロッコの動きは使わない。人は乗れない）</li>
 *   <li>分かれ道の切り替えの台（{@link MineBlocks.TrackLever}）を右クリックすると、その分かれ道が決まった秒だけ切り替わる
 *       （もう一度で戻す）。ひとりで挑んでいるときは長い秒（{@code solo_seconds}）。切り替えると、分かれ道のレールの形も変わる</li>
 *   <li>荷車が道すじの終わりに着くと、つぎの分かれ道が切り替わっていれば {@code switched}、でなければ {@code normal} へ進む。
 *       線路の終わりでは止まる：目当て（{@code goal}）に {@code need} 回届くと {@code opens}（選鉱場の奥の門・第一坑道の物置の
 *       鉄格子）が開き、進行日が変わるまで開いたまま（みんなの分）。止め木なら、ぶつかって止まるだけ</li>
 *   <li>ボスの線路（{@code boss}。大空洞のまわりの線路）は、ボス戦の間だけ走る。ぶつかる所（{@code impact}）に着くと、
 *       そのまわりの {@link CartTarget}（掘削機兵）に知らせる（装甲がはがれる）。分かれ道を {@code max_junctions} 回まっすぐ
 *       過ぎた荷車は、砕けて消える</li>
 *   <li>荷車の進み方（どの分かれ道で、どちらへ行くか）は {@link #advance} の決まりで、世界の物と切り離して確かめられる</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class TrackService {
    /** 1本の線路で、同時に走る荷車の上限。 */
    public static final int MAX_CARTS = 6;
    /** 線路のようすを送る間隔（tick）。 */
    private static final int HUD_STEP = 10;

    /** 分かれ道が切り替わっている時刻（「階:分かれ道」→ この時刻まで）。 */
    private static final Map<String, Long> SWITCHED_UNTIL = new HashMap<>();
    /** つぎに荷車が出る時刻（「階:線路」）。 */
    private static final Map<String, Long> NEXT_SPAWN = new HashMap<>();
    /** ボス戦の間（階 → この時刻まで）。 */
    private static final Map<Integer, Long> BOSS_UNTIL = new HashMap<>();
    /** ボスの岩投げで動かなくなった切り替えの台（「階:分かれ道」→ この時刻まで）。 */
    private static final Map<String, Long> JAMMED_UNTIL = new HashMap<>();
    /** ボスが速める荷車の間隔の倍率（階 → 倍率。0.5なら2倍の数）。 */
    private static final Map<Integer, Double> BOSS_PACE = new HashMap<>();
    /** 自動テスト・CIの写真：人がいなくても荷車を走らせる（「階:線路」→ この時刻まで）。 */
    private static final Map<String, Long> FORCED = new HashMap<>();
    private static final List<Cart> CARTS = new ArrayList<>();
    /** 線路のようすを送った人（離れたら、消す知らせを送る）。 */
    private static final Set<UUID> HUD_SHOWN = new HashSet<>();

    private TrackService() {
    }

    // ================================================================ 保存（みんなの分。進行日が変わるまで）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_mine_tracks";
        /** 目当てに届いた回数（「階:線路」→ 回数）。 */
        private final Map<String, Integer> arrivals = new LinkedHashMap<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            CompoundTag a = tag.getCompound("arrivals");
            for (String key : a.getAllKeys()) {
                data.arrivals.put(key, a.getInt(key));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag a = new CompoundTag();
            arrivals.forEach(a::putInt);
            tag.put("arrivals", a);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public int arrivals(int floor, String line) {
            return arrivals.getOrDefault(floor + ":" + line, 0);
        }

        int arrive(int floor, String line) {
            int n = arrivals(floor, line) + 1;
            arrivals.put(floor + ":" + line, n);
            setDirty();
            return n;
        }

        void set(int floor, String line, int n) {
            arrivals.put(floor + ":" + line, n);
            setDirty();
        }

        public void clear() {
            if (!arrivals.isEmpty()) {
                arrivals.clear();
                setDirty();
            }
        }
    }

    // ================================================================ 荷車の進み方（世界の物と切り離した決まり）

    /** 走っている荷車の1台（どの線路の、どの道すじの、どこまで進んだか）。 */
    public static final class Cart {
        final int floor;
        final String line;
        String segment;
        double along;
        int junctions;
        @Nullable
        UUID entity;
        boolean ended;
        @Nullable
        String endedAt;

        public Cart(int floor, String line, String segment) {
            this.floor = floor;
            this.line = line;
            this.segment = segment;
        }

        public String segment() {
            return segment;
        }

        public double along() {
            return along;
        }

        public int junctions() {
            return junctions;
        }

        public boolean ended() {
            return ended;
        }

        @Nullable
        public String endedAt() {
            return endedAt;
        }
    }

    /** 道すじの長さ（角から角への長さの和。水平）。 */
    public static double length(FloorFeatures.TrackSegment seg) {
        double total = 0.0;
        List<Vec3> pts = seg.points();
        for (int i = 1; i < pts.size(); i++) {
            total += horizontal(pts.get(i - 1), pts.get(i));
        }
        return total;
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        double dx = b.x - a.x;
        double dz = b.z - a.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** 道すじの {@code along} の所（階の座標。ブロックの真ん中）。 */
    public static Vec3 pointAt(FloorFeatures.TrackSegment seg, double along) {
        List<Vec3> pts = seg.points();
        double left = Math.max(0.0, along);
        for (int i = 1; i < pts.size(); i++) {
            Vec3 a = pts.get(i - 1);
            Vec3 b = pts.get(i);
            double d = horizontal(a, b);
            if (left <= d || i == pts.size() - 1) {
                double t = d <= 0 ? 0.0 : Math.min(1.0, left / d);
                return a.lerp(b, t);
            }
            left -= d;
        }
        return pts.get(pts.size() - 1);
    }

    /** 道すじの {@code along} の所で、荷車が向いている向き（Minecraft の yaw）。 */
    public static float yawAt(FloorFeatures.TrackSegment seg, double along) {
        List<Vec3> pts = seg.points();
        double left = Math.max(0.0, along);
        for (int i = 1; i < pts.size(); i++) {
            Vec3 a = pts.get(i - 1);
            Vec3 b = pts.get(i);
            double d = horizontal(a, b);
            if (left <= d || i == pts.size() - 1) {
                return (float) (Mth.atan2(b.z - a.z, b.x - a.x) * (180.0 / Math.PI)) - 90.0F;
            }
            left -= d;
        }
        return 0.0F;
    }

    /** 荷車を {@code distance} だけ進めた結果。{@code reached}：着いた終わり（まだなら null）。{@code passed}：通った分かれ道。 */
    public record Step(@Nullable FloorFeatures.TrackEnd reached, List<String> passed, boolean broke) {
    }

    /**
     * 荷車を {@code distance} だけ進める。道すじの終わりで、つぎが分かれ道なら {@code switched} の答えで行き先を選ぶ。
     * 線路の終わりに着いたら止まる。{@code max_junctions} をこえて分かれ道を過ぎた荷車は砕ける（{@code broke}）。
     */
    public static Step advance(FloorFeatures.TrackLine line, Cart cart, double distance, Predicate<String> switched) {
        List<String> passed = new ArrayList<>();
        double left = distance;
        for (int guard = 0; guard < 64 && !cart.ended; guard++) {
            FloorFeatures.TrackSegment seg = line.segment(cart.segment);
            if (seg == null) {
                cart.ended = true;
                return new Step(null, passed, true);
            }
            double len = length(seg);
            if (cart.along + left < len) {
                cart.along += left;
                return new Step(null, passed, false);
            }
            left -= Math.max(0.0, len - cart.along);
            FloorFeatures.TrackJunction junction = line.junction(seg.next());
            if (junction != null) {
                boolean on = switched.test(junction.id());
                passed.add(junction.id());
                cart.junctions++;
                if (line.maxJunctions() > 0 && cart.junctions > line.maxJunctions()) {
                    cart.ended = true;
                    cart.endedAt = junction.id();
                    return new Step(null, passed, true);
                }
                cart.segment = on ? junction.switched() : junction.normal();
                cart.along = 0.0;
                continue;
            }
            FloorFeatures.TrackEnd end = line.end(seg.next());
            cart.along = len;
            cart.ended = true;
            cart.endedAt = end == null ? seg.next() : end.id();
            return new Step(end, passed, end == null);
        }
        return new Step(null, passed, false);
    }

    /**
     * 今の切り替えのままで、始まりから走った荷車がどこに着くか（線路のようす・自動テスト）。{@code switched}：切り替わっている
     * 分かれ道。輪の線路で着かないときは null。
     */
    @Nullable
    public static FloorFeatures.TrackEnd destination(FloorFeatures.TrackLine line, Predicate<String> switched) {
        Cart cart = new Cart(0, line.id(), line.start());
        Step step = advance(line, cart, 100000.0, switched);
        return step.reached();
    }

    // ================================================================ 読む

    /** 必要な線路（{@code required}）が、すべて目当てに届いたか（封印の条件 {@code tracks}）。 */
    public static boolean allDelivered(MinecraftServer server, FloorDef def) {
        FloorFeatures.Tracks tracks = def.features().tracks();
        if (tracks == null) {
            return true;
        }
        Data data = Data.get(server);
        for (FloorFeatures.TrackLine line : tracks.required()) {
            if (data.arrivals(def.number(), line.id()) < line.need()) {
                return false;
            }
        }
        return true;
    }

    /** [届いた必要な線路の数, 必要な線路の数]。 */
    public static int[] count(MinecraftServer server, FloorDef def) {
        FloorFeatures.Tracks tracks = def.features().tracks();
        if (tracks == null) {
            return new int[]{0, 0};
        }
        Data data = Data.get(server);
        int done = 0;
        for (FloorFeatures.TrackLine line : tracks.required()) {
            if (data.arrivals(def.number(), line.id()) >= line.need()) {
                done++;
            }
        }
        return new int[]{done, tracks.required().size()};
    }

    /** 届いた必要な線路の印（ビット。{@code required} の順）。 */
    public static int deliveredBits(MinecraftServer server, FloorDef def) {
        FloorFeatures.Tracks tracks = def.features().tracks();
        if (tracks == null) {
            return 0;
        }
        Data data = Data.get(server);
        int bits = 0;
        List<FloorFeatures.TrackLine> required = tracks.required();
        for (int i = 0; i < required.size(); i++) {
            if (data.arrivals(def.number(), required.get(i).id()) >= required.get(i).need()) {
                bits |= 1 << i;
            }
        }
        return bits;
    }

    /** その線路が、今日の目当てに届いたか。 */
    public static boolean delivered(MinecraftServer server, int floor, FloorFeatures.TrackLine line) {
        return Data.get(server).arrivals(floor, line.id()) >= line.need();
    }

    /** 分かれ道が、いま切り替わっているか。 */
    public static boolean switched(int floor, String junction, long now) {
        Long until = SWITCHED_UNTIL.get(floor + ":" + junction);
        return until != null && now < until;
    }

    /** 切り替えが戻るまでの tick（切り替わっていなければ0）。 */
    public static long switchedLeft(int floor, String junction, long now) {
        Long until = SWITCHED_UNTIL.get(floor + ":" + junction);
        return until == null ? 0 : Math.max(0, until - now);
    }

    /** 切り替えの台が、岩で動かない残り（tick。動けば0）。 */
    public static long jammedLeft(int floor, String junction, long now) {
        Long until = JAMMED_UNTIL.get(floor + ":" + junction);
        return until == null ? 0 : Math.max(0, until - now);
    }

    /**
     * ボスの岩投げ（11階のボスの「プレイヤーの行動で変わる技」）：その分かれ道の台が {@code untilTick} まで動かなくなり、
     * 切り替えはすぐに戻る（ほかの分かれ道を使う）。
     */
    public static void jam(ServerLevel level, FloorDef def, String junctionId, long untilTick) {
        JAMMED_UNTIL.put(def.number() + ":" + junctionId, untilTick);
        FloorFeatures.Tracks tracks = def.features().tracks();
        if (tracks == null) {
            return;
        }
        for (FloorFeatures.TrackLine line : tracks.lines()) {
            FloorFeatures.TrackJunction j = line.junction(junctionId);
            if (j != null) {
                SWITCHED_UNTIL.remove(def.number() + ":" + j.id());
                showJunction(level, def, j, false);
                BlockPos lever = def.world(j.lever());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), lever.getX() + 0.5,
                        lever.getY() + 1.0, lever.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.1);
                for (ServerPlayer p : level.players()) {
                    if (p.distanceToSqr(Vec3.atCenterOf(lever)) < 48 * 48) {
                        p.displayClientMessage(Component.translatable("message.amemaru.tracks.jam_hit", j.name()).withStyle(ChatFormatting.RED),
                                false);
                    }
                }
            }
        }
    }

    /** 走っている荷車（自動テスト）。 */
    public static List<Cart> carts(int floor, String line) {
        return CARTS.stream().filter(c -> c.floor == floor && c.line.equals(line)).toList();
    }

    /** ボス戦の間か（ボスの線路が走る）。 */
    public static boolean bossActive(int floor, long now) {
        Long until = BOSS_UNTIL.get(floor);
        return until != null && now <= until;
    }

    // ================================================================ ボスから

    /** ボス戦が始まった・続いている（数秒ごとに呼ぶ）。{@code pace}：荷車の間隔の倍率（最後の段階で 0.5）。 */
    public static void bossFight(int floor, long untilTick, double pace) {
        Long before = BOSS_UNTIL.get(floor);
        BOSS_UNTIL.put(floor, untilTick);
        BOSS_PACE.put(floor, Mth.clamp(pace, 0.2, 2.0));
        if (before == null) {
            // はじまり：最初の荷車は、すぐに出す
            for (String key : new ArrayList<>(NEXT_SPAWN.keySet())) {
                if (key.startsWith(floor + ":")) {
                    NEXT_SPAWN.remove(key);
                }
            }
        }
    }

    /** ボス戦が終わった：ボスの線路の荷車は消え、分かれ道は戻る。 */
    public static void bossEnded(MinecraftServer server, int floor) {
        BOSS_UNTIL.remove(floor);
        BOSS_PACE.remove(floor);
        JAMMED_UNTIL.keySet().removeIf(k -> k.startsWith(floor + ":"));
        FloorDef def = FloorDefs.byNumber(floor);
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (def == null || def.features().tracks() == null || tower == null) {
            return;
        }
        for (FloorFeatures.TrackLine line : def.features().tracks().lines()) {
            if (!line.boss()) {
                continue;
            }
            removeCarts(tower, floor, line.id());
            for (FloorFeatures.TrackJunction j : line.junctions()) {
                if (SWITCHED_UNTIL.remove(floor + ":" + j.id()) != null) {
                    showJunction(tower, def, j, false);
                }
            }
        }
    }

    // ================================================================ 切り替えの台

    /** 切り替えの台を右クリックした。 */
    public static void pull(ServerPlayer player, int floor, String junctionId, BlockPos leverPos) {
        FloorDef def = FloorDefs.byNumber(floor);
        FloorFeatures.Tracks tracks = def == null ? null : def.features().tracks();
        if (tracks == null) {
            return;
        }
        FloorFeatures.TrackLine line = null;
        FloorFeatures.TrackJunction junction = null;
        for (FloorFeatures.TrackLine l : tracks.lines()) {
            FloorFeatures.TrackJunction j = l.junction(junctionId);
            if (j != null) {
                line = l;
                junction = j;
                break;
            }
        }
        if (junction == null) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        long now = level.getGameTime();
        if (line.boss() && !bossActive(floor, now)) {
            player.displayClientMessage(Component.translatable("message.amemaru.tracks.boss_idle", junction.name())
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        long jammed = jammedLeft(floor, junction.id(), now);
        if (jammed > 0) {
            player.displayClientMessage(Component.translatable("message.amemaru.tracks.jammed", junction.name(), (jammed + 19) / 20)
                    .withStyle(ChatFormatting.RED), true);
            level.playSound(null, leverPos, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 1.0F, 0.6F);
            return;
        }
        boolean alone = SoloTest.aloneOnFloor(player.server, floor);
        boolean on = toggle(level, def, line, junction, now, alone);
        int seconds = SoloTest.seconds(junction.seconds(), junction.soloSeconds(), alone);
        String to = targetName(line, on ? junction.switched() : junction.normal());
        Component message = on
                ? Component.translatable("message.amemaru.tracks.switched", junction.name(), to, seconds)
                : Component.translatable("message.amemaru.tracks.unswitched", junction.name(), to);
        player.displayClientMessage(message.copy().withStyle(on ? ChatFormatting.GOLD : ChatFormatting.YELLOW), true);
        // まわりの仲間にも（分かれ道ごとの担当がわかるように）
        for (ServerPlayer other : level.players()) {
            if (other != player && other.distanceToSqr(player) < 48 * 48) {
                other.displayClientMessage(Component.translatable("message.amemaru.tracks.switched_by", player.getDisplayName(), junction.name(),
                        to).withStyle(ChatFormatting.GRAY), false);
            }
        }
        leverFx(level, leverPos, on);
    }

    /** 分かれ道を切り替える・戻す（台・管理者）。切り替えたら true。 */
    static boolean toggle(ServerLevel level, FloorDef def, FloorFeatures.TrackLine line, FloorFeatures.TrackJunction junction, long now,
                          boolean alone) {
        String key = def.number() + ":" + junction.id();
        if (switched(def.number(), junction.id(), now)) {
            SWITCHED_UNTIL.remove(key);
            showJunction(level, def, junction, false);
            return false;
        }
        int seconds = SoloTest.seconds(junction.seconds(), junction.soloSeconds(), alone);
        SWITCHED_UNTIL.put(key, now + seconds * 20L);
        showJunction(level, def, junction, true);
        return true;
    }

    /** 管理者・自動テスト：分かれ道を切り替える（決まった秒だけ）。 */
    public static boolean adminSwitch(MinecraftServer server, FloorDef def, String junctionId) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        FloorFeatures.Tracks tracks = def.features().tracks();
        if (tower == null || tracks == null) {
            return false;
        }
        for (FloorFeatures.TrackLine line : tracks.lines()) {
            FloorFeatures.TrackJunction j = line.junction(junctionId);
            if (j != null) {
                long now = tower.getGameTime();
                if (!switched(def.number(), j.id(), now)) {
                    toggle(tower, def, line, j, now, SoloTest.aloneOnFloor(server, def.number()));
                }
                return true;
            }
        }
        return false;
    }

    /** 自動テスト：分かれ道の切り替えを決める（{@code ticks} の間。0なら戻す）。世界のブロックは変えない。 */
    public static void testSwitch(int floor, String junction, long now, int ticks) {
        if (ticks <= 0) {
            SWITCHED_UNTIL.remove(floor + ":" + junction);
        } else {
            SWITCHED_UNTIL.put(floor + ":" + junction, now + ticks);
        }
    }

    /** 自動テスト・CIの写真：人がいなくても荷車を走らせる。 */
    public static void force(int floor, String line, long untilTick) {
        FORCED.put(floor + ":" + line, untilTick);
    }

    /** 自動テスト：線路の動いているものを、すべて消す（荷車・切り替え・ボス戦）。保存は消さない。 */
    public static void clearForTest(@Nullable MinecraftServer server) {
        if (server != null) {
            ServerLevel tower = FloorDefs.towerLevel(server);
            for (Cart cart : CARTS) {
                Entity e = cart.entity == null || tower == null ? null : tower.getEntity(cart.entity);
                if (e != null) {
                    e.discard();
                }
            }
        }
        CARTS.clear();
        SWITCHED_UNTIL.clear();
        JAMMED_UNTIL.clear();
        NEXT_SPAWN.clear();
        BOSS_UNTIL.clear();
        BOSS_PACE.clear();
        FORCED.clear();
    }

    // ================================================================ 見えているもの

    /** 分かれ道のレールの形と、台の見た目を合わせる。 */
    static void showJunction(ServerLevel level, FloorDef def, FloorFeatures.TrackJunction junction, boolean on) {
        BlockPos rail = def.world(junction.rail());
        if (level.isLoaded(rail)) {
            BlockState state = level.getBlockState(rail);
            if (state.getBlock() instanceof BaseRailBlock railBlock) {
                RailShape shape = shape(on ? junction.shapeSwitched() : junction.shapeNormal());
                Property<RailShape> prop = railBlock.getShapeProperty();
                if (shape != null && prop.getPossibleValues().contains(shape) && state.getValue(prop) != shape) {
                    level.setBlock(rail, state.setValue(prop, shape), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    level.playSound(null, rail, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.2F, 0.6F);
                    level.sendParticles(ParticleTypes.CRIT, rail.getX() + 0.5, rail.getY() + 0.3, rail.getZ() + 0.5, 8, 0.3, 0.1, 0.3, 0.05);
                }
            }
        }
        BlockPos lever = def.world(junction.lever());
        if (level.isLoaded(lever)) {
            BlockState state = level.getBlockState(lever);
            if (state.getBlock() instanceof MineBlocks.TrackLever && state.getValue(MineBlocks.SWITCHED) != on) {
                level.setBlock(lever, state.setValue(MineBlocks.SWITCHED, on), Block.UPDATE_ALL);
            }
        }
    }

    @Nullable
    private static RailShape shape(String name) {
        try {
            return RailShape.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void leverFx(ServerLevel level, BlockPos pos, boolean on) {
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.9F, on ? 0.7F : 0.55F);
        level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
    }

    /** 道すじの行き先の名前（分かれ道か、線路の終わり）。 */
    static String targetName(FloorFeatures.TrackLine line, String segmentId) {
        FloorFeatures.TrackSegment seg = line.segment(segmentId);
        if (seg == null) {
            return "";
        }
        FloorFeatures.TrackJunction j = line.junction(seg.next());
        if (j != null) {
            return j.name();
        }
        FloorFeatures.TrackEnd e = line.end(seg.next());
        return e == null || e.name().isEmpty() ? seg.next() : e.name();
    }

    /** 目当ての箱（門）を、保存の状態に合わせる（中に人がいれば、閉じるのを待つ）。 */
    public static void reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Tracks tracks = def.features().tracks();
        if (tracks == null) {
            return;
        }
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        for (FloorFeatures.TrackLine line : tracks.lines()) {
            if (line.opens() != null) {
                boolean open = delivered(server, def.number(), line);
                if (open || !anyoneIn(level, def, line.opens())) {
                    fill(level, def, line.opens(), open ? Blocks.AIR.defaultBlockState() : stateOf(line.opens(), Blocks.IRON_BARS));
                }
            }
            for (FloorFeatures.TrackJunction j : line.junctions()) {
                showJunction(level, def, j, switched(def.number(), j.id(), now));
            }
        }
    }

    private static BlockState stateOf(FloorFeatures.Door door, Block fallback) {
        Block block = ForgeRegistries.BLOCKS.getValue(door.block());
        return (block == null || block == Blocks.AIR ? fallback : block).defaultBlockState();
    }

    private static boolean anyoneIn(ServerLevel level, FloorDef def, FloorFeatures.Door door) {
        BlockPos min = def.world(door.min());
        BlockPos max = def.world(door.max());
        AABB box = new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1).inflate(0.3);
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && box.intersects(p.getBoundingBox())) {
                return true;
            }
        }
        return false;
    }

    /** 箱の中を、そのブロックにする（変わる所だけ）。鉄格子は、まわりにつながる形にする。 */
    static void fill(ServerLevel level, FloorDef def, FloorFeatures.Door door, BlockState want) {
        BlockPos min = def.world(door.min());
        BlockPos max = def.world(door.max());
        boolean changed = false;
        for (BlockPos at : BlockPos.betweenClosed(min, max)) {
            if (!level.isLoaded(at)) {
                continue;
            }
            BlockState now = level.getBlockState(at);
            if (now.getBlock() == want.getBlock()) {
                continue;
            }
            level.setBlock(at.immutable(), want, Block.UPDATE_ALL);
            changed = true;
        }
        if (changed && level.isLoaded(min)) {
            Vec3 c = new Vec3((min.getX() + max.getX()) / 2.0 + 0.5, (min.getY() + max.getY()) / 2.0 + 0.5, (min.getZ() + max.getZ()) / 2.0 + 0.5);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 30, Math.max(0.6, (max.getX() - min.getX()) / 2.0),
                    Math.max(0.6, (max.getY() - min.getY()) / 2.0), Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.02);
            level.playSound(null, c.x, c.y, c.z, want.isAir() ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS,
                    1.6F, 0.5F);
        }
    }

    // ================================================================ 届いた

    /** 管理者：必要な線路を、すべて目当てに届いたことにする（門が開く）。 */
    public static void solve(MinecraftServer server, FloorDef def) {
        FloorFeatures.Tracks tracks = def.features().tracks();
        if (tracks == null) {
            return;
        }
        Data data = Data.get(server);
        for (FloorFeatures.TrackLine line : tracks.lines()) {
            if (line.opens() != null || line.required()) {
                data.set(def.number(), line.id(), Math.max(line.need(), data.arrivals(def.number(), line.id())));
            }
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        resyncStory(server);
    }

    /** 進行日が変わった（管理者のリセットからも）：届いた印が消え、門は閉じる。荷車は消え、分かれ道は戻る。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        SWITCHED_UNTIL.clear();
        if (tower != null) {
            for (Cart cart : CARTS) {
                Entity e = cart.entity == null ? null : tower.getEntity(cart.entity);
                if (e != null) {
                    e.discard();
                }
            }
        }
        CARTS.clear();
        NEXT_SPAWN.clear();
        if (tower != null) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().tracks() != null) {
                    reconcile(tower, def);
                }
            }
        }
        resyncStory(server);
    }

    /** 荷車が線路の終わりに着いた。 */
    static void arrive(ServerLevel level, FloorDef def, FloorFeatures.TrackLine line, FloorFeatures.TrackEnd end, Cart cart) {
        Vec3 at = Vec3.atBottomCenterOf(def.world(end.pos()));
        MinecraftServer server = level.getServer();
        if (end.impact()) {
            impactFx(level, at);
            boolean hit = false;
            AABB box = new AABB(at, at).inflate(end.radius() + 12.0);
            for (Entity e : level.getEntities((Entity) null, box, e -> e instanceof CartTarget && e.isAlive())) {
                hit |= ((CartTarget) e).onCartImpact(level, at, end.radius());
            }
            if (!hit) {
                for (ServerPlayer p : level.players()) {
                    if (p.distanceToSqr(at) < 40 * 40) {
                        p.displayClientMessage(Component.translatable("message.amemaru.tracks.impact_miss").withStyle(ChatFormatting.GRAY), true);
                    }
                }
            }
            return;
        }
        if (!end.goal()) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.2F, 0.6F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RAW_COPPER_BLOCK.defaultBlockState()), at.x, at.y + 0.6, at.z,
                    16, 0.4, 0.3, 0.4, 0.1);
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(at) < 48 * 48) {
                    p.displayClientMessage(Component.translatable("message.amemaru.tracks.stopped", line.name(), end.name())
                            .withStyle(ChatFormatting.GRAY), true);
                }
            }
            return;
        }
        // 目当て
        Data data = Data.get(server);
        boolean before = delivered(server, def.number(), line);
        int n = data.arrive(def.number(), line.id());
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RAW_COPPER_BLOCK.defaultBlockState()), at.x, at.y + 0.8, at.z, 40,
                0.6, 0.5, 0.6, 0.15);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 1.2, at.z, 6, 0.4, 0.2, 0.4, 0.02);
        if (!before && n >= line.need()) {
            if (line.opens() != null) {
                fill(level, def, line.opens(), Blocks.AIR.defaultBlockState());
            }
            for (ServerPlayer p : level.players()) {
                FloorDef here = FloorDefs.floorAt(level, p.position());
                if (here != null && here.number() == def.number()) {
                    p.displayClientMessage(Component.translatable("message.amemaru.tracks.delivered_" + line.id(), line.name(), end.name())
                            .withStyle(ChatFormatting.GOLD), false);
                }
            }
            resyncStory(server);
        }
    }

    private static void impactFx(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.2F, 0.8F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.4F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.8, at.z, 3, 0.6, 0.3, 0.6, 0.0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OBSIDIAN.defaultBlockState()), at.x, at.y + 0.8, at.z, 50, 0.8,
                0.5, 0.8, 0.2);
    }

    public static void resyncStory(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataCapability.get(player).orElse(null);
            if (data != null) {
                data.markDirty(PlayerData.SYNC_STORY);
            }
        }
    }

    // ================================================================ 毎 tick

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
    private static final Perf.Key PERF_TICK = Perf.key(TrackService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null) {
            return;
        }
        long now = tower.getGameTime();
        tick(tower, now);
    }

    /** 線路を1 tick 進める（自動テストからも）。 */
    public static void tick(ServerLevel tower, long now) {
        // 荷車を進める
        if (!CARTS.isEmpty()) {
            Iterator<Cart> it = CARTS.iterator();
            List<Runnable> after = new ArrayList<>();
            while (it.hasNext()) {
                Cart cart = it.next();
                FloorDef def = FloorDefs.byNumber(cart.floor);
                FloorFeatures.TrackLine line = def == null || def.features().tracks() == null ? null : def.features().tracks().line(cart.line);
                if (line == null) {
                    it.remove();
                    continue;
                }
                Step step = advance(line, cart, line.speed() / 20.0, j -> switched(cart.floor, j, now));
                if (!step.passed().isEmpty()) {
                    passFx(tower, def, line, step.passed());
                }
                Entity entity = cart.entity == null ? null : tower.getEntity(cart.entity);
                if (cart.ended) {
                    if (entity != null) {
                        entity.discard();
                    }
                    it.remove();
                    if (step.reached() != null) {
                        FloorFeatures.TrackEnd end = step.reached();
                        after.add(() -> arrive(tower, def, line, end, cart));
                    } else if (step.broke() && entity != null) {
                        Vec3 at = entity.position();
                        tower.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OBSIDIAN.defaultBlockState()), at.x, at.y + 0.5,
                                at.z, 20, 0.4, 0.3, 0.4, 0.1);
                        tower.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
                    }
                    continue;
                }
                place(tower, def, line, cart, entity);
            }
            after.forEach(Runnable::run);
        }
        if (now % 5 != 0) {
            return;
        }
        // 切り替えが戻る・荷車が出る
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Tracks tracks = def.features().tracks();
            if (tracks == null) {
                continue;
            }
            List<ServerPlayer> here = playersOn(tower, def);
            for (FloorFeatures.TrackLine line : tracks.lines()) {
                for (FloorFeatures.TrackJunction j : line.junctions()) {
                    String key = def.number() + ":" + j.id();
                    Long until = SWITCHED_UNTIL.get(key);
                    if (until != null && until <= now) {
                        SWITCHED_UNTIL.remove(key);
                        showJunction(tower, def, j, false);
                        Vec3 at = Vec3.atCenterOf(def.world(j.lever()));
                        for (ServerPlayer p : here) {
                            if (p.distanceToSqr(at) < 24 * 24) {
                                p.displayClientMessage(Component.translatable("message.amemaru.tracks.reverted", j.name())
                                        .withStyle(ChatFormatting.GRAY), true);
                            }
                        }
                    }
                }
                if (active(tower, def, line, here, now)) {
                    spawnIfDue(tower, def, line, now);
                }
            }
            if (now % HUD_STEP == 0) {
                sendHud(tower, def, tracks, here, now);
            }
            if (now % 40 == 0 && !here.isEmpty()) {
                reconcile(tower, def);
            }
        }
        if (now % HUD_STEP == 0) {
            // 階を離れた人の線路のようすを消す
            for (Iterator<UUID> it = HUD_SHOWN.iterator(); it.hasNext(); ) {
                UUID id = it.next();
                ServerPlayer p = tower.getServer().getPlayerList().getPlayer(id);
                if (p == null) {
                    it.remove();
                    continue;
                }
                FloorDef here = FloorDefs.floorAt(p.level(), p.position());
                if (p.level() != tower || here == null || here.features().tracks() == null) {
                    ModNetwork.sendTo(p, new TracksS2C(new CompoundTag()));
                    it.remove();
                }
            }
        }
    }

    /** 線路が動いているか（そばに人がいる・ボス戦の間・自動テスト）。 */
    static boolean active(ServerLevel level, FloorDef def, FloorFeatures.TrackLine line, List<ServerPlayer> here, long now) {
        Long forced = FORCED.get(def.number() + ":" + line.id());
        if (forced != null && now <= forced) {
            return true;
        }
        if (line.boss()) {
            return bossActive(def.number(), now);
        }
        for (ServerPlayer p : here) {
            if (!p.isSpectator() && distanceToLine(def, line, p.position()) <= line.activation()) {
                return true;
            }
        }
        return false;
    }

    /** 線路（どれかの道すじ）までの水平の距離。 */
    public static double distanceToLine(FloorDef def, FloorFeatures.TrackLine line, Vec3 world) {
        Vec3 origin = Vec3.atLowerCornerOf(def.origin());
        double px = world.x - origin.x;
        double pz = world.z - origin.z;
        double best = Double.MAX_VALUE;
        for (FloorFeatures.TrackSegment seg : line.segments()) {
            List<Vec3> pts = seg.points();
            for (int i = 1; i < pts.size(); i++) {
                Vec3 a = pts.get(i - 1);
                Vec3 b = pts.get(i);
                double dx = b.x - a.x;
                double dz = b.z - a.z;
                double len2 = dx * dx + dz * dz;
                double t = len2 <= 0 ? 0 : Mth.clamp(((px - a.x) * dx + (pz - a.z) * dz) / len2, 0.0, 1.0);
                double qx = a.x + dx * t - px;
                double qz = a.z + dz * t - pz;
                best = Math.min(best, Math.sqrt(qx * qx + qz * qz));
            }
        }
        return best;
    }

    private static void spawnIfDue(ServerLevel level, FloorDef def, FloorFeatures.TrackLine line, long now) {
        String key = def.number() + ":" + line.id();
        Long next = NEXT_SPAWN.get(key);
        if (next != null && now < next) {
            return;
        }
        double pace = line.boss() ? BOSS_PACE.getOrDefault(def.number(), 1.0) : 1.0;
        NEXT_SPAWN.put(key, now + Math.max(20L, Math.round(line.interval() * 20L * pace)));
        if (carts(def.number(), line.id()).size() >= MAX_CARTS) {
            return;
        }
        Cart cart = new Cart(def.number(), line.id(), line.start());
        CARTS.add(cart);
        place(level, def, line, cart, null);
        FloorFeatures.TrackSegment seg = line.segment(line.start());
        if (seg != null) {
            Vec3 at = def.world(pointAt(seg, 0.0));
            level.playSound(null, at.x, at.y, at.z, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.7F, 0.8F);
        }
    }

    /** 荷車の見た目（実体）を、その所へ動かす（なければ出す。読み込まれていない所では出さない）。 */
    private static void place(ServerLevel level, FloorDef def, FloorFeatures.TrackLine line, Cart cart, @Nullable Entity entity) {
        FloorFeatures.TrackSegment seg = line.segment(cart.segment);
        if (seg == null) {
            return;
        }
        Vec3 at = def.world(pointAt(seg, cart.along));
        float yaw = yawAt(seg, cart.along);
        if (entity == null || entity.isRemoved()) {
            if (!level.isLoaded(BlockPos.containing(at))) {
                cart.entity = null;
                return;
            }
            OreCart made = ModEntities.ORE_CART.get().create(level);
            if (made == null) {
                return;
            }
            made.setLoad(line.boss() ? OreCart.LOAD_HEAVY : OreCart.LOAD_ORE);
            made.moveTo(at.x, at.y, at.z, yaw, 0.0F);
            level.addFreshEntity(made);
            cart.entity = made.getUUID();
            return;
        }
        Vec3 before = entity.position();
        entity.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        entity.setDeltaMovement(at.subtract(before));
        // 線路の上の人・敵を、はね退ける（傷は与えない）
        AABB box = entity.getBoundingBox().inflate(0.2, 0.4, 0.2);
        for (Entity e : level.getEntities(entity, box, e -> e.isAlive() && !(e instanceof CartTarget) && !(e instanceof OreCart)
                && (e instanceof ServerPlayer || e instanceof net.minecraft.world.entity.LivingEntity))) {
            if (e instanceof ServerPlayer p && p.isSpectator()) {
                continue;
            }
            Vec3 dir = at.subtract(before);
            Vec3 side = new Vec3(-dir.z, 0.0, dir.x).normalize();
            double sign = Math.signum((e.getX() - at.x) * side.x + (e.getZ() - at.z) * side.z);
            Vec3 push = side.scale(sign == 0 ? 1.0 : sign).scale(0.7).add(0.0, 0.35, 0.0);
            e.setDeltaMovement(push);
            e.hurtMarked = true;
            if (e instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("message.amemaru.tracks.bumped").withStyle(ChatFormatting.GRAY), true);
            }
        }
    }

    private static void passFx(ServerLevel level, FloorDef def, FloorFeatures.TrackLine line, List<String> passed) {
        for (String id : passed) {
            FloorFeatures.TrackJunction j = line.junction(id);
            if (j == null) {
                continue;
            }
            BlockPos rail = def.world(j.rail());
            level.playSound(null, rail, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 0.8F, 0.7F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, rail.getX() + 0.5, rail.getY() + 0.2, rail.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0.1);
        }
    }

    static List<ServerPlayer> playersOn(ServerLevel level, FloorDef def) {
        List<ServerPlayer> list = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            FloorDef here = FloorDefs.floorAt(level, p.position());
            if (here != null && here.number() == def.number()) {
                list.add(p);
            }
        }
        return list;
    }

    /** 線路のそばの人に、線路のようす（分かれ道・荷車・目当て）を送る。 */
    private static void sendHud(ServerLevel level, FloorDef def, FloorFeatures.Tracks tracks, List<ServerPlayer> here, long now) {
        MinecraftServer server = level.getServer();
        for (ServerPlayer p : here) {
            FloorFeatures.TrackLine nearest = null;
            double best = Double.MAX_VALUE;
            for (FloorFeatures.TrackLine line : tracks.lines()) {
                if (line.boss() && !bossActive(def.number(), now)) {
                    continue;
                }
                double d = distanceToLine(def, line, p.position());
                if (d <= line.activation() + 8 && d < best) {
                    best = d;
                    nearest = line;
                }
            }
            if (nearest == null) {
                if (HUD_SHOWN.remove(p.getUUID())) {
                    ModNetwork.sendTo(p, new TracksS2C(new CompoundTag()));
                }
                continue;
            }
            ModNetwork.sendTo(p, new TracksS2C(hud(server, def, nearest, now)));
            HUD_SHOWN.add(p.getUUID());
        }
    }

    /** 線路のようす（HUD）。 */
    public static CompoundTag hud(MinecraftServer server, FloorDef def, FloorFeatures.TrackLine line, long now) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", line.name());
        tag.putBoolean("boss", line.boss());
        if (line.opens() != null) {
            tag.putBoolean("open", delivered(server, def.number(), line));
        }
        ListTag js = new ListTag();
        for (FloorFeatures.TrackJunction j : line.junctions()) {
            CompoundTag jt = new CompoundTag();
            boolean on = switched(def.number(), j.id(), now);
            jt.putString("n", j.name());
            jt.putBoolean("s", on);
            jt.putInt("t", (int) Math.ceil(switchedLeft(def.number(), j.id(), now) / 20.0));
            jt.putString("to", targetName(line, on ? j.switched() : j.normal()));
            long jammed = jammedLeft(def.number(), j.id(), now);
            if (jammed > 0) {
                jt.putInt("jam", (int) Math.ceil(jammed / 20.0));
            }
            js.add(jt);
        }
        tag.put("j", js);
        FloorFeatures.TrackEnd dest = destination(line, j -> switched(def.number(), j, now));
        if (dest != null) {
            tag.putString("dest", dest.name());
            tag.putBoolean("goal", dest.goal() || dest.impact());
        }
        // いちばん先の荷車：つぎの分かれ道までの秒
        Cart lead = null;
        for (Cart cart : carts(def.number(), line.id())) {
            if (lead == null || cart.junctions > lead.junctions
                    || (cart.junctions == lead.junctions && cart.along > lead.along)) {
                lead = cart;
            }
        }
        if (lead != null) {
            FloorFeatures.TrackSegment seg = line.segment(lead.segment);
            if (seg != null) {
                double left = Math.max(0.0, length(seg) - lead.along);
                FloorFeatures.TrackJunction j = line.junction(seg.next());
                tag.putString("cart", j != null ? j.name() : targetName(line, seg.id()));
                tag.putInt("eta", (int) Math.ceil(left / line.speed()));
            }
        }
        tag.putInt("carts", carts(def.number(), line.id()).size());
        return tag;
    }

    /** 線路の動いているものを消す（ボス戦の終わり・テスト）。 */
    private static void removeCarts(ServerLevel level, int floor, String line) {
        for (Iterator<Cart> it = CARTS.iterator(); it.hasNext(); ) {
            Cart cart = it.next();
            if (cart.floor == floor && cart.line.equals(line)) {
                Entity e = cart.entity == null ? null : level.getEntity(cart.entity);
                if (e != null) {
                    e.discard();
                }
                it.remove();
            }
        }
        NEXT_SPAWN.remove(floor + ":" + line);
    }

    /** 保存の中身（自動テストで見る）。 */
    public static List<String> savedKeys(MinecraftServer server) {
        List<String> keys = new ArrayList<>();
        CompoundTag tag = Data.get(server).save(new CompoundTag()).getCompound("arrivals");
        for (String key : tag.getAllKeys()) {
            keys.add(key);
        }
        return keys;
    }
}
