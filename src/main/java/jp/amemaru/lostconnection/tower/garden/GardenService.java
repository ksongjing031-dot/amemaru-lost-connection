package jp.amemaru.lostconnection.tower.garden;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.GardenS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 17階「記憶の庭園」の記憶の花・つぼみの門・白い花の野（12月6日。Phase 0-A 9章の17階）【補完】。
 *
 * <ul>
 *   <li>助け合いの花：この階で、違う人どうしの助け合い（蘇生・回復・強化や守り・連携技・結び直し・縛めをほどく）が起きるたびに、
 *       記憶の花がひとつ咲く（{@link #onHelp}）。同じふたりの助け合いは {@link FloorFeatures.Garden#pairSeconds} 秒に一度だけ数える。
 *       咲いた所のそばのつぼみの門（{@code radius} のうち）に数え、{@code need} 咲くと、その日のうちは門が開く。階じゅうで咲いた数が
 *       大つぼみの門の {@code need} に届くと、大つぼみの門も開く（封印の条件 {@code blooms}。みんなで同じ。その日のうち）</li>
 *   <li>水盤：門の水盤のそばで、違う人がふたり並んでしゃがむと（手を重ねる）、ひとつ咲く。階にひとりのときは、ひとりでしゃがめば咲く
 *       （ひとりでも進めるように）。咲いたあとは、しばらく水盤が休む</li>
 *   <li>記憶の花：右クリックすると、その記憶が短く流れる（古代の人々の記憶・思い出の花壇のプレイヤー自身の記憶〈サーバーの記録：その階の
 *       ボスを初めて倒した日と人の名前だけ。性格や台詞は付けない〉・何も咲いていない土・白くなった花）</li>
 *   <li>白い花（ロストの侵食「白い花が記憶を消していく」）：白い花の野の中にいると、決まった秒ごとにロスト状態「忘却」。白い花に触れる
 *       （白くなった記憶の花を右クリックする・白い花の魔物に触れられる・素手や刃で打つ）と「忘却」。触れたことは本人に残る
 *       （隠し称号「白い花を摘まなかった人」：一度も触れずに、はじめてハナモリを倒すと手に入る）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class GardenService {
    /** 17階の古代記録「NULLの観察記録」を読んだ（サーバー。Phase 0-A 11章の物語フラグ null_past）。 */
    public static final ResourceLocation NULL_PAST = AmemaruMod.id("ch4/null_past");
    /** 17階のボス、庭守りの人形ハナモリが初めて倒れた（サーバー）。 */
    public static final ResourceLocation HANAMORI_DOWN = AmemaruMod.id("ch4/hanamori_down");
    /** 白い花に触れたことがある（本人。隠し称号「白い花を摘まなかった人」を、もう取れない）。 */
    public static final ResourceLocation WHITE_TOUCHED = AmemaruMod.id("story/f17_white_touched");
    /** 隠し称号「白い花を摘まなかった人」の出来事。 */
    public static final String TITLE_EVENT = "white_flowers_untouched";
    /** 17階の階。 */
    public static final int FLOOR = 17;
    /** 助け合いを数える、ふたりの間の距離のいちばん遠い所（ブロック）。 */
    public static final double HELP_RANGE = 32.0;
    /** 記憶の花に触れてから、次に触れられるまでの tick（続けて押したときに、同じ言葉を重ねて出さないように）。 */
    private static final int TOUCH_GAP = 20;

    /** 助け合いの種類（言葉のキーの末尾）。 */
    public static final String REVIVE = "revive";
    public static final String HEAL = "heal";
    public static final String SUPPORT = "support";
    public static final String LINK = "link";
    public static final String RETIE = "retie";
    public static final String FREE = "free";
    public static final String HANDS = "hands";
    public static final String SOLO = "solo";

    /** ふたりの組（"階:小さい方のUUID:大きい方のUUID"） → 次に数えられる tick。 */
    private static final Map<String, Long> PAIRS = new HashMap<>();
    /** 水盤（"階:門"） → [しゃがんでいる tick, 休みの終わりの tick]。 */
    private static final Map<String, long[]> BASINS = new HashMap<>();
    /** 白い花の野に入っている秒（人 → 秒）。 */
    private static final Map<UUID, Integer> WHITE = new HashMap<>();
    /** 記憶の花に最後に触れた tick（人 → tick）。 */
    private static final Map<UUID, Long> TOUCHED = new HashMap<>();
    /** 階のようすを送った人。 */
    private static final Set<UUID> SYNCED = new HashSet<>();
    /** ボス戦の花（ハナモリ）に、助け合いを知らせる先（階 → 受け手）。 */
    private static final Map<Integer, HelpListener> LISTENERS = new HashMap<>();

    private GardenService() {
    }

    /** 助け合いを聞く（ハナモリが、刈られた守りの花を咲かせ直す）。 */
    public interface HelpListener {
        /** 助け合いが起きた（{@code at}：世界の位置）。数えたら true。 */
        boolean onHelp(ServerLevel level, Vec3 at, ServerPlayer helper, ServerPlayer helped);
    }

    public static void listen(int floor, @Nullable HelpListener listener) {
        if (listener == null) {
            LISTENERS.remove(floor);
        } else {
            LISTENERS.put(floor, listener);
        }
    }

    public static void unlisten(int floor, HelpListener listener) {
        LISTENERS.remove(floor, listener);
    }

    // ================================================================ 保存（その日のうち）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_garden";
        /** その日に咲いた花の数（"階:門" → 数）。 */
        private final Map<String, Integer> counts = new LinkedHashMap<>();
        /** その日に階じゅうで咲いた花の数（階 → 数）。 */
        private final Map<Integer, Integer> totals = new LinkedHashMap<>();
        /** その日に開いた門（"階:門"）。 */
        private final Set<String> open = new LinkedHashSet<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            CompoundTag c = tag.getCompound("counts");
            for (String key : c.getAllKeys()) {
                data.counts.put(key, c.getInt(key));
            }
            CompoundTag t = tag.getCompound("totals");
            for (String key : t.getAllKeys()) {
                try {
                    data.totals.put(Integer.parseInt(key), t.getInt(key));
                } catch (NumberFormatException ignored) {
                    // 壊れた行は読み飛ばす
                }
            }
            data.open.addAll(tag.getCompound("open").getAllKeys());
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag c = new CompoundTag();
            counts.forEach(c::putInt);
            tag.put("counts", c);
            CompoundTag t = new CompoundTag();
            totals.forEach((k, v) -> t.putInt(String.valueOf(k), v));
            tag.put("totals", t);
            CompoundTag o = new CompoundTag();
            for (String key : open) {
                o.putBoolean(key, true);
            }
            tag.put("open", o);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public int count(int floor, String gate) {
            return counts.getOrDefault(floor + ":" + gate, 0);
        }

        public int total(int floor) {
            return totals.getOrDefault(floor, 0);
        }

        public boolean isOpen(int floor, String gate) {
            return open.contains(floor + ":" + gate);
        }

        int addCount(int floor, String gate, int n) {
            int v = counts.merge(floor + ":" + gate, n, Integer::sum);
            setDirty();
            return v;
        }

        int addTotal(int floor, int n) {
            int v = totals.merge(floor, n, Integer::sum);
            setDirty();
            return v;
        }

        boolean markOpen(int floor, String gate) {
            boolean added = open.add(floor + ":" + gate);
            if (added) {
                setDirty();
            }
            return added;
        }

        public void clear() {
            if (!counts.isEmpty() || !totals.isEmpty() || !open.isEmpty()) {
                counts.clear();
                totals.clear();
                open.clear();
                setDirty();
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
    private static final Perf.Key PERF_TICK = Perf.key(GardenService.class);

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
        if (now % 2 != 0) {
            return;
        }
        if (now % 20 == 10 && !SYNCED.isEmpty()) {
            // 階を出た人は、また入ったときに送り直す
            SYNCED.removeIf(id -> {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                return p == null || p.level() != tower || gardenAt(p.position()) == null;
            });
        }
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Garden garden = def.features().garden();
            if (garden == null) {
                continue;
            }
            List<ServerPlayer> players = onFloor(server, def);
            if (players.isEmpty()) {
                continue;
            }
            boolean changed = tickBasins(server, tower, def, garden, players, now);
            if (now % 20 == 10) {
                tickWhite(def, garden, players);
                for (ServerPlayer p : players) {
                    if (SYNCED.add(p.getUUID())) {
                        syncTo(p, def);
                    }
                }
            }
            if (now % 100 == 40) {
                reconcile(tower, def);
            }
            if (changed || now % 200 == 90) {
                syncFloor(server, def);
            }
        }
        if (now % 1200 == 0 && !PAIRS.isEmpty()) {
            PAIRS.values().removeIf(t -> t < now);
        }
    }

    private static boolean alone(List<ServerPlayer> players) {
        return SoloTest.on() || players.size() <= 1;
    }

    // ================================================================ 助け合い → 記憶の花

    /**
     * 助け合いが起きた（{@code helper} が {@code helped} を助けた。{@code kind}：{@link #REVIVE}・{@link #HEAL}・{@link #SUPPORT}・
     * {@link #LINK}・{@link #RETIE}・{@link #FREE}）。ふたりとも記憶の庭園にいて、同じふたりの助け合いを少し前に数えていなければ、
     * 記憶の花がひとつ咲く。咲いたら true。
     */
    public static boolean onHelp(ServerPlayer helper, ServerPlayer helped, String kind) {
        if (helper == helped || helper.getUUID().equals(helped.getUUID()) || !helper.isAlive() || helper.isSpectator()
                || helped.isSpectator() || helper.level() != helped.level()) {
            return false;
        }
        // 12月7日：どの階でも、助け合いを装備の「返り花」に知らせる（17階の祈願の★5「返り花の双刃」・★4「押し花の指輪」。
        // ふたりとも。同じふたりの8秒の決まりは、記憶の花だけのもの）
        jp.amemaru.lostconnection.equipment.GearEffects.onHelped(helper);
        jp.amemaru.lostconnection.equipment.GearEffects.onHelped(helped);
        FloorDef def = gardenAt(helper.position());
        if (def == null || !def.contains(helped.position()) || helper.distanceTo(helped) > HELP_RANGE) {
            return false;
        }
        FloorFeatures.Garden garden = def.features().garden();
        ServerLevel level = helper.serverLevel();
        if (garden == null || level != FloorDefs.towerLevel(helper.server)) {
            return false;
        }
        long now = level.getGameTime();
        String key = pairKey(def.number(), helper.getUUID(), helped.getUUID());
        Long next = PAIRS.get(key);
        if (next != null && now < next) {
            return false;
        }
        PAIRS.put(key, now + garden.pairSeconds() * 20L);
        Vec3 at = helped.position();
        HelpListener listener = LISTENERS.get(def.number());
        if (listener != null) {
            listener.onHelp(level, at, helper, helped);
        }
        bloom(helper.server, level, def, garden, at, List.of(helper, helped), kind);
        return true;
    }

    /** 連携技が決まった（加わった人たち。違う人の組ごとに、助け合いとして数える）。 */
    public static void onLink(ServerLevel level, List<UUID> players) {
        List<ServerPlayer> online = new ArrayList<>();
        for (UUID id : new LinkedHashSet<>(players)) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null) {
                online.add(p);
            }
        }
        for (int i = 0; i < online.size(); i++) {
            for (int j = i + 1; j < online.size(); j++) {
                onHelp(online.get(i), online.get(j), LINK);
            }
        }
    }

    static String pairKey(int floor, UUID a, UUID b) {
        return a.compareTo(b) < 0 ? floor + ":" + a + ":" + b : floor + ":" + b + ":" + a;
    }

    /**
     * 記憶の花がひとつ咲く（{@code at}：咲いた所。世界の位置。{@code who}：咲かせた人たち）。そばの門に数え、階じゅうの数を足す。
     * 門が開いたら、扉を開ける。
     */
    static void bloom(MinecraftServer server, ServerLevel level, FloorDef def, FloorFeatures.Garden garden, Vec3 at, List<ServerPlayer> who,
                      String kind) {
        Data data = Data.get(server);
        int total = data.addTotal(def.number(), 1);
        FloorFeatures.BudGate gate = nearestGate(def, garden, at);
        boolean gateOpened = false;
        int count = 0;
        if (gate != null && !data.isOpen(def.number(), gate.id())) {
            count = data.addCount(def.number(), gate.id(), 1);
            if (count >= gate.need()) {
                gateOpened = data.markOpen(def.number(), gate.id());
            }
        } else if (gate != null) {
            count = data.count(def.number(), gate.id());
        }
        FloorFeatures.BudGate great = garden.great();
        boolean greatOpened = false;
        if (great != null && !data.isOpen(def.number(), great.id()) && total >= great.need()) {
            greatOpened = data.markOpen(def.number(), great.id());
        }
        // 咲いた所に、花びらの粒と、澄んだ音
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1.2, at.z, 24, 0.6, 0.6, 0.6, 0.02);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0, at.z, 8, 0.4, 0.5, 0.4, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1.0F, 1.2F);
        Component what = Component.translatable("message.amemaru.garden.help." + kind);
        Component text = gate != null && !gate.total()
                ? Component.translatable("message.amemaru.garden.bloom_gate", what, gate.name(), Math.min(count, gate.need()), gate.need())
                : Component.translatable("message.amemaru.garden.bloom", what, total);
        for (ServerPlayer p : who) {
            p.displayClientMessage(text.copy().withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        List<ServerPlayer> players = onFloor(server, def);
        if (gateOpened) {
            for (ServerPlayer p : players) {
                p.sendSystemMessage(Component.translatable("message.amemaru.garden.gate_open", gate.name(), gate.where())
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            AmemaruMod.LOGGER.info("[amemaru] Bud gate {} opened on floor {}", gate.id(), def.number());
        }
        if (greatOpened) {
            for (ServerPlayer p : players) {
                p.sendSystemMessage(Component.translatable("message.amemaru.garden.great_open", great.name(), total)
                        .withStyle(ChatFormatting.GOLD));
            }
            StoryEventManager.triggerZone(server, def.number(), "great", players);
            AmemaruMod.LOGGER.info("[amemaru] The great bud gate opened on floor {} ({} blooms)", def.number(), total);
        }
        reconcile(level, def);
        syncFloor(server, def);
    }

    /** 咲いた所のそばの門（{@code total} でない門のうち、まん中から {@code radius} のうちで、いちばん近い門。なければ null）。 */
    @Nullable
    public static FloorFeatures.BudGate nearestGate(FloorDef def, FloorFeatures.Garden garden, Vec3 at) {
        FloorFeatures.BudGate best = null;
        double bestD = Double.MAX_VALUE;
        for (FloorFeatures.BudGate g : garden.gates()) {
            if (g.total()) {
                continue;
            }
            Vec3 c = Vec3.atBottomCenterOf(def.world(g.center()));
            double dx = at.x - c.x;
            double dz = at.z - c.z;
            double d = dx * dx + dz * dz;
            if (d <= g.radius() * g.radius() && Math.abs(at.y - c.y) <= 16.0 && d < bestD) {
                bestD = d;
                best = g;
            }
        }
        return best;
    }

    // ================================================================ 水盤

    /** 水盤のそばでしゃがんでいる人（ひとりでもしゃがんでいれば、全員を返す）。 */
    static List<ServerPlayer> crouchers(FloorDef def, FloorFeatures.Garden garden, BlockPos basin, List<ServerPlayer> players) {
        Vec3 c = Vec3.atBottomCenterOf(def.world(basin));
        double r = garden.basinRadius() * garden.basinRadius();
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || !p.isShiftKeyDown()) {
                continue;
            }
            double dx = p.getX() - c.x;
            double dz = p.getZ() - c.z;
            if (dx * dx + dz * dz <= r && Math.abs(p.getY() - c.y) <= 2.0) {
                out.add(p);
            }
        }
        return out;
    }

    /** 水盤：ひとりなら、ひとりでしゃがむ。ふたり以上なら、違う人がふたり並んでしゃがむ。続けば、ひとつ咲く。咲いたら true。 */
    private static boolean tickBasins(MinecraftServer server, ServerLevel level, FloorDef def, FloorFeatures.Garden garden,
                                      List<ServerPlayer> players, long now) {
        boolean changed = false;
        boolean solo = alone(players);
        for (FloorFeatures.BudGate gate : garden.gates()) {
            if (gate.basin() == null) {
                continue;
            }
            long[] s = BASINS.computeIfAbsent(def.number() + ":" + gate.id(), k -> new long[2]);
            if (now < s[1]) {
                continue;
            }
            List<ServerPlayer> here = crouchers(def, garden, gate.basin(), players);
            boolean ok = solo ? !here.isEmpty() : here.size() >= 2;
            if (!ok) {
                s[0] = 0;
                continue;
            }
            s[0] += 2;
            long need = garden.basinSeconds() * 20L;
            if (s[0] % 10 == 0 && s[0] < need) {
                Component text = Component.translatable(solo ? "message.amemaru.garden.basin_solo_holding" : "message.amemaru.garden.basin_holding",
                        Math.min(garden.basinSeconds(), s[0] / 20 + 1), garden.basinSeconds());
                for (ServerPlayer p : here) {
                    p.displayClientMessage(text.copy().withStyle(ChatFormatting.AQUA), true);
                }
                Vec3 c = Vec3.atCenterOf(def.world(gate.basin()));
                level.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 0.6, c.z, 6, 0.4, 0.1, 0.4, 0.0);
            }
            if (s[0] >= need) {
                s[0] = 0;
                s[1] = now + garden.basinCooldownSeconds() * 20L;
                Vec3 c = Vec3.atBottomCenterOf(def.world(gate.basin())).add(0.0, 1.0, 0.0);
                bloom(server, level, def, garden, c, here, solo ? SOLO : HANDS);
                if (!solo) {
                    // 12月7日：水盤で手を重ねたふたり以上も、装備の「返り花」（17階の祈願）の助け合いに数える（ひとりの祈りは数えない）
                    for (ServerPlayer p : here) {
                        jp.amemaru.lostconnection.equipment.GearEffects.onHelped(p);
                    }
                }
                changed = true;
            }
        }
        return changed;
    }

    // ================================================================ 記憶の花

    /** 記憶の花に触れた（{@link GardenBlocks.MemoryFlower} から）。 */
    public static void useFlower(ServerPlayer player, BlockPos pos) {
        FloorDef def = gardenAt(player.position());
        FloorFeatures.Garden garden = def == null ? null : def.features().garden();
        if (garden == null) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        Long last = TOUCHED.get(player.getUUID());
        if (last != null && now - last < TOUCH_GAP) {
            return;
        }
        TOUCHED.put(player.getUUID(), now);
        BlockPos local = pos.subtract(def.world(BlockPos.ZERO));
        FloorFeatures.MemoryFlower flower = garden.flowerAt(local);
        ServerLevel level = player.serverLevel();
        Vec3 c = Vec3.atCenterOf(pos);
        if (flower == null) {
            return;
        }
        switch (flower.kind()) {
            case FloorFeatures.MemoryFlower.WHITE -> {
                touchWhite(player, true);
                show(player, Component.translatable("message.amemaru.garden.white_flower").getString(),
                        Component.translatable("message.amemaru.garden.speaker_white").getString());
                level.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y + 0.4, c.z, 30, 0.4, 0.5, 0.4, 0.02);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 0.8F, 0.5F);
            }
            case FloorFeatures.MemoryFlower.EMPTY -> {
                show(player, Component.translatable("message.amemaru.garden.empty_soil").getString(),
                        Component.translatable("message.amemaru.garden.speaker_bed").getString());
                level.playSound(null, pos, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            case FloorFeatures.MemoryFlower.PLAYER -> {
                show(player, playerMemory(player.server, flower.floor()), Component.translatable("message.amemaru.garden.speaker_bed").getString());
                boolean open = ProgressionData.get(player.server).firstKill(flower.floor()) != null;
                level.sendParticles(open ? ParticleTypes.WAX_OFF : ParticleTypes.SPORE_BLOSSOM_AIR, c.x, c.y + 0.4, c.z, 16, 0.3, 0.4, 0.3, 0.02);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.9F, open ? 1.4F : 0.8F);
            }
            default -> {
                show(player, Component.translatable("message.amemaru.garden.ancient." + flower.key()).getString(),
                        Component.translatable("message.amemaru.garden.speaker_ancient").getString());
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y + 0.5, c.z, 14, 0.4, 0.5, 0.4, 0.02);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
        }
    }

    private static void show(ServerPlayer player, String text, String speaker) {
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, speaker, text, 120));
    }

    /**
     * 思い出の花壇の花の言葉（その階のボスを初めて倒した日と、倒した人の名前だけ。Phase 0-A 9章の17階の W7「出すのはMinecraftの
     * プレイヤー名と、その人が実際にしたことの記録だけ。性格や台詞は付けない」）。まだ倒されていなければ、つぼみのまま。
     */
    public static String playerMemory(MinecraftServer server, int floor) {
        ProgressionData.FirstKill kill = ProgressionData.get(server).firstKill(floor);
        if (kill == null) {
            return Component.translatable("message.amemaru.garden.bud", floor).getString();
        }
        FloorDef def = FloorDefs.byNumber(floor);
        String boss = "";
        if (def != null && def.bossRoom() != null) {
            EnemyDef enemy = EnemyDefs.get(def.bossRoom().boss());
            boss = enemy == null ? def.bossRoom().name() : enemy.name();
        }
        String names = String.join("・", kill.members());
        return Component.translatable(kill.members().size() > 1 ? "message.amemaru.garden.memory_many" : "message.amemaru.garden.memory_one",
                kill.day(), boss, names).getString();
    }

    // ================================================================ 白い花

    /**
     * 白い花に触れた（白くなった記憶の花を右クリックした・白い花の魔物に触れられた・素手や刃で打った）。ロスト状態「忘却」
     * （{@code oblivion}）。本人に「白い花に触れた」を残す。
     */
    public static void touchWhite(ServerPlayer player, boolean oblivion) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data != null && data.getStory().add(WHITE_TOUCHED)) {
            AmemaruMod.LOGGER.info("[amemaru] {} touched a white flower on floor 17", player.getGameProfile().getName());
        }
        if (oblivion) {
            FloorDef def = FloorDefs.byNumber(FLOOR);
            int seconds = def != null && def.features().garden() != null ? def.features().garden().oblivionSeconds() : 6;
            LostService.inflictOblivion(player, player.getRandom().nextInt(LostService.SKILL_SLOTS), seconds * 20);
        }
    }

    /** 白い花の野：中にいる人は、決まった秒ごとにロスト状態「忘却」（1秒ごとに数える）。 */
    private static void tickWhite(FloorDef def, FloorFeatures.Garden garden, List<ServerPlayer> players) {
        if (garden.whiteFields().isEmpty()) {
            return;
        }
        for (ServerPlayer p : players) {
            if (!inWhite(def, garden, p.position()) || !p.isAlive() || p.isSpectator() || p.isCreative()) {
                WHITE.remove(p.getUUID());
                continue;
            }
            int seconds = WHITE.merge(p.getUUID(), 1, Integer::sum);
            if (seconds == 1) {
                p.displayClientMessage(Component.translatable("message.amemaru.garden.white_field").withStyle(ChatFormatting.WHITE), true);
            }
            if (seconds % garden.whiteSeconds() == 0) {
                LostService.inflictOblivion(p, p.getRandom().nextInt(LostService.SKILL_SLOTS), garden.oblivionSeconds() * 20);
                p.serverLevel().sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1.0, p.getZ(), 24, 0.6, 0.8, 0.6, 0.01);
            }
        }
    }

    /** その所が、白い花の野の中か。 */
    public static boolean inWhite(FloorDef def, FloorFeatures.Garden garden, Vec3 pos) {
        Vec3 o = def.originVec();
        for (AABB box : garden.whiteFields()) {
            if (box.move(o).contains(pos)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 17階のボスが倒れた（ハナモリの onVictory から）。はじめて倒した人のうち、白い花に一度も触れていない人に、隠し称号「白い花を
     * 摘まなかった人」（Phase 0-A 23章：17階を、白い花に一度も触れずに抜けた）。
     */
    public static void onBossDefeated(List<ServerPlayer> winners) {
        for (ServerPlayer p : winners) {
            PlayerData data = PlayerDataCapability.get(p).orElse(null);
            if (data == null) {
                continue;
            }
            // 倒した数は、部屋がもう足している（はじめて倒した人は1）
            if (data.getStory().bossKills(FLOOR) <= 1 && !data.getStory().has(WHITE_TOUCHED)) {
                jp.amemaru.lostconnection.guild.TitleService.onEvent(p, TITLE_EVENT);
            }
        }
    }

    // ================================================================ ブロックを合わせる（門・咲いた花・思い出の花壇）

    /** 門の扉・咲いた花・水盤の灯・思い出の花壇の花を、今のようすに合わせる。 */
    public static void reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Garden garden = def.features().garden();
        if (garden == null) {
            return;
        }
        MinecraftServer server = level.getServer();
        Data data = Data.get(server);
        for (FloorFeatures.BudGate gate : garden.gates()) {
            boolean open = data.isOpen(def.number(), gate.id());
            setDoor(level, def, gate.door(), open);
            int shown = gate.total() ? data.total(def.number()) : data.count(def.number(), gate.id());
            for (int i = 0; i < gate.blooms().size(); i++) {
                BlockPos at = def.world(gate.blooms().get(i));
                if (!level.isLoaded(at)) {
                    continue;
                }
                BlockState now = level.getBlockState(at);
                boolean want = i < shown;
                if (want && now.isAir()) {
                    level.setBlock(at, ModBlocks.BLOOM_FLOWER.get().defaultBlockState().setValue(GardenBlocks.COLOR, i % 4), Block.UPDATE_ALL);
                } else if (!want && now.is(ModBlocks.BLOOM_FLOWER.get())) {
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
            if (gate.basin() != null) {
                BlockPos at = def.world(gate.basin());
                if (level.isLoaded(at) && level.getBlockState(at).getBlock() instanceof GardenBlocks.Basin) {
                    BlockState state = level.getBlockState(at);
                    if (state.getValue(GardenBlocks.OPEN) != open) {
                        level.setBlock(at, state.setValue(GardenBlocks.OPEN, open), Block.UPDATE_ALL);
                    }
                }
            }
        }
        ProgressionData progress = ProgressionData.get(server);
        for (FloorFeatures.MemoryFlower flower : garden.flowers()) {
            if (!FloorFeatures.MemoryFlower.PLAYER.equals(flower.kind())) {
                continue;
            }
            BlockPos at = def.world(flower.pos());
            if (!level.isLoaded(at) || !(level.getBlockState(at).getBlock() instanceof GardenBlocks.MemoryFlower)) {
                continue;
            }
            int look = progress.firstKill(flower.floor()) != null ? GardenBlocks.LOOK_PLAYER : GardenBlocks.LOOK_BUD;
            BlockState state = level.getBlockState(at);
            if (state.getValue(GardenBlocks.LOOK) != look) {
                level.setBlock(at, state.setValue(GardenBlocks.LOOK, look), Block.UPDATE_ALL);
            }
        }
    }

    /** 扉を開け閉めする（開けば空気。閉じれば決まったブロック。中に人がいれば閉じない）。変わったら true。 */
    static boolean setDoor(ServerLevel level, FloorDef def, FloorFeatures.Door door, boolean open) {
        BlockPos min = def.world(door.min());
        BlockPos max = def.world(door.max());
        if (!open) {
            AABB box = new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1).inflate(0.3);
            for (ServerPlayer p : level.players()) {
                if (!p.isSpectator() && box.intersects(p.getBoundingBox())) {
                    return false;
                }
            }
        }
        Block closed = ForgeRegistries.BLOCKS.getValue(door.block());
        BlockState want = open ? Blocks.AIR.defaultBlockState()
                : (closed == null || closed == Blocks.AIR ? Blocks.FLOWERING_AZALEA_LEAVES : closed).defaultBlockState();
        boolean changed = false;
        for (BlockPos at : BlockPos.betweenClosed(min, max)) {
            if (!level.isLoaded(at) || level.getBlockState(at).getBlock() == want.getBlock()) {
                continue;
            }
            level.setBlock(at.immutable(), want, Block.UPDATE_ALL);
            changed = true;
        }
        if (changed && open && level.isLoaded(min)) {
            Vec3 c = new Vec3((min.getX() + max.getX()) / 2.0 + 0.5, (min.getY() + max.getY()) / 2.0 + 0.5, (min.getZ() + max.getZ()) / 2.0 + 0.5);
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y, c.z, 120, Math.max(0.6, (max.getX() - min.getX()) / 2.0),
                    Math.max(0.6, (max.getY() - min.getY()) / 2.0), Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.03);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 2.0F, 0.7F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.6F, 1.2F);
        }
        return changed;
    }

    // ================================================================ 封印・数・管理者

    /** 大つぼみの門が、その日のうちに開いたか（封印の条件 blooms）。 */
    public static boolean greatOpen(MinecraftServer server, FloorDef def) {
        FloorFeatures.Garden garden = def.features().garden();
        FloorFeatures.BudGate great = garden == null ? null : garden.great();
        return great == null || Data.get(server).isOpen(def.number(), great.id());
    }

    /** [その日に階じゅうで咲いた花の数, 大つぼみの門に要る数]。 */
    public static int[] greatCount(MinecraftServer server, FloorDef def) {
        FloorFeatures.Garden garden = def.features().garden();
        FloorFeatures.BudGate great = garden == null ? null : garden.great();
        return new int[]{Data.get(server).total(def.number()), great == null ? 0 : great.need()};
    }

    /** 管理者・自動テスト：門のそばで花を {@code n} 咲かせる（{@code gate} が空なら、どの門でもない所。階じゅうの数だけ）。 */
    public static boolean bloomAdmin(MinecraftServer server, FloorDef def, String gate, int n) {
        FloorFeatures.Garden garden = def.features().garden();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (garden == null || tower == null) {
            return false;
        }
        Vec3 at;
        if (gate.isEmpty()) {
            at = def.originVec().add(2.0, 0.0, 2.0);
        } else {
            FloorFeatures.BudGate g = garden.gate(gate);
            if (g == null) {
                return false;
            }
            at = Vec3.atBottomCenterOf(def.world(g.center()));
        }
        for (int i = 0; i < n; i++) {
            bloom(server, tower, def, garden, at, List.of(), SOLO);
        }
        return true;
    }

    /** 管理者：すべての門を、その日のうちに開けたことにする。 */
    public static void solve(MinecraftServer server, FloorDef def) {
        FloorFeatures.Garden garden = def.features().garden();
        if (garden == null) {
            return;
        }
        Data data = Data.get(server);
        for (FloorFeatures.BudGate gate : garden.gates()) {
            if (gate.total()) {
                int lack = gate.need() - data.total(def.number());
                if (lack > 0) {
                    data.addTotal(def.number(), lack);
                }
            } else {
                int lack = gate.need() - data.count(def.number(), gate.id());
                if (lack > 0) {
                    data.addCount(def.number(), gate.id(), lack);
                    data.addTotal(def.number(), lack);
                }
            }
            data.markOpen(def.number(), gate.id());
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        syncFloor(server, def);
    }

    /** 進行日が変わった（管理者のリセットからも）：咲いた花は散り、門は閉じる。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        PAIRS.clear();
        BASINS.clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().garden() == null) {
                continue;
            }
            if (tower != null) {
                reconcile(tower, def);
            }
            syncFloor(server, def);
        }
    }

    /** 自動テスト：助け合いの組・水盤・白い花の野の秒・触れた時を消す。 */
    public static void clearLive() {
        PAIRS.clear();
        BASINS.clear();
        WHITE.clear();
        TOUCHED.clear();
        LISTENERS.clear();
    }

    /** 自動テスト：水盤を、決まった人の一覧で1回（2 tick ぶん）進める。咲いたら true。 */
    public static boolean testTickBasins(MinecraftServer server, FloorDef def, List<ServerPlayer> players, long now) {
        FloorFeatures.Garden garden = def.features().garden();
        ServerLevel tower = FloorDefs.towerLevel(server);
        return garden != null && tower != null && tickBasins(server, tower, def, garden, players, now);
    }

    /** 自動テスト：白い花の野を、決まった人の一覧で1秒ぶん進める。 */
    public static void testTickWhite(FloorDef def, List<ServerPlayer> players) {
        FloorFeatures.Garden garden = def.features().garden();
        if (garden != null) {
            tickWhite(def, garden, players);
        }
    }

    // ================================================================ HUD（階にいる人へ）

    /** 階にいる人へ、門と花のようすを知らせる（GardenS2C）。 */
    public static void syncFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> players = onFloor(server, def);
        if (players.isEmpty()) {
            return;
        }
        CompoundTag tag = state(server, def);
        for (ServerPlayer p : players) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new GardenS2C(tag));
        }
    }

    public static void syncTo(ServerPlayer player, FloorDef def) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new GardenS2C(state(player.server, def)));
    }

    /** HUD に使うようす：階・階のはじまりの位置・門（数・要る数・開いたか・大つぼみの門か・まん中・半径）・白い花の野・咲いた数。 */
    public static CompoundTag state(MinecraftServer server, FloorDef def) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("floor", def.number());
        FloorFeatures.Garden garden = def.features().garden();
        if (garden == null) {
            return tag;
        }
        Vec3 o = def.originVec();
        tag.putDouble("ox", o.x);
        tag.putDouble("oy", o.y);
        tag.putDouble("oz", o.z);
        tag.putDouble("sx", def.sizeX());
        tag.putDouble("sz", def.sizeZ());
        tag.putInt("cloud_y", garden.cloudY());
        Data data = Data.get(server);
        ListTag gates = new ListTag();
        for (FloorFeatures.BudGate g : garden.gates()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", g.id());
            one.putString("name", g.name());
            one.putString("where", g.where());
            one.putInt("need", g.need());
            one.putInt("count", g.total() ? data.total(def.number()) : data.count(def.number(), g.id()));
            one.putBoolean("open", data.isOpen(def.number(), g.id()));
            one.putBoolean("total", g.total());
            one.putDouble("x", g.center().getX() + 0.5);
            one.putDouble("y", g.center().getY());
            one.putDouble("z", g.center().getZ() + 0.5);
            one.putDouble("r", g.radius());
            gates.add(one);
        }
        tag.put("gates", gates);
        ListTag white = new ListTag();
        for (AABB box : garden.whiteFields()) {
            CompoundTag one = new CompoundTag();
            one.putDouble("x0", box.minX);
            one.putDouble("y0", box.minY);
            one.putDouble("z0", box.minZ);
            one.putDouble("x1", box.maxX);
            one.putDouble("y1", box.maxY);
            one.putDouble("z1", box.maxZ);
            white.add(one);
        }
        tag.put("white", white);
        tag.putInt("total", data.total(def.number()));
        return tag;
    }

    /** 記憶の庭園の階（その所を含む、garden のある階。なければ null）。 */
    @Nullable
    public static FloorDef gardenAt(Vec3 pos) {
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().garden() != null && def.contains(pos)) {
                return def;
            }
        }
        return null;
    }

    public static List<ServerPlayer> onFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> out = new ArrayList<>();
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isSpectator() && p.level() == tower && def.contains(p.position())) {
                out.add(p);
            }
        }
        return out;
    }

    /** 物語の画面の封印の進み（その日に咲いた数と、大つぼみの門が開いたか）。 */
    public static boolean openToday(MinecraftServer server, FloorDef def, String gate) {
        return Data.get(server).isOpen(def.number(), gate);
    }

    /** 管理者：サーバーの物語フラグ null_past を立てる・消す。 */
    public static void setNullPast(MinecraftServer server, boolean on) {
        StoryState story = StoryState.get(server);
        if (on) {
            story.add(NULL_PAST);
        } else {
            story.remove(NULL_PAST);
        }
    }
}
