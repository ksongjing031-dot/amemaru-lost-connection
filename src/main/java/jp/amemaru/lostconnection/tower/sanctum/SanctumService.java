package jp.amemaru.lostconnection.tower.sanctum;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.SanctumS2C;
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
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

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
 * 18階「神域の神殿」の誓いの碑・逆さの回廊・天秤の扉・静寂の区画（12月7日。Phase 0-A 9章の18階）【補完】。
 *
 * <ul>
 *   <li>誓いの碑（0-A「各自が碑の欠片を一つずつ拾ってはめると、古代の誓いの文が完成する（「我らはつながる。傷つくことを、
 *       知りながら」）」）：欠片の祠を右クリックすると欠片を受け取る（{@link #takeFragment}。持てるのはひとつずつ）。碑を右クリックすると
 *       持っている欠片がはまる（{@link #useSlot}）。はめるのも、ひとりひとつ（階にいる、まだはめていない人が、残りの欠片より少ない
 *       ときは、同じ人がもうひとつはめてよい。ひとりでも進めるように）。すべてそろうと誓いの文が完成し、至聖所の扉が開く（みんなで同じ。
 *       その日のうち。封印の条件 {@code oath}）。日が変わると、はまった欠片は祠へ帰る</li>
 *   <li>逆さの回廊（0-A「重力の向きが変わる回廊」）：回廊の中で、床の天秤の紋の上でしゃがむと、重さの向きが変わり、天井へ「落ちる」
 *       （浮かぶ力で天井に押しつけられ、天井を歩ける）。天井の紋に頭をつけてしゃがむと、床へ戻る。回廊の外へ出ると、もとに戻る。
 *       床の切れ目へ落ちる・天井の切れ目（天窓）から空へ「落ちる」と、回廊の入口へ戻される。回廊のあたりでは、落ちてもけがをしない</li>
 *   <li>天秤の扉：床の皿と天井の皿に、同時にだれかがいると開く（その日のうち）。皿から降りても少しの間は沈んだまま（ひとりなら長く）</li>
 *   <li>静寂の区画（0-A ロストの侵食「完全な静寂の区画がある」）：中にいると、ロスト状態「静寂」（効果音と予兆の音が消える）。
 *       完全な静寂の区画では、曲も消える（クライアント）</li>
 *   <li>最終断絶の計画書（0-A 18日目「NULLの目的が判明する」）：サーバーで初めて読まれたとき、サーバーの物語フラグ
 *       {@code ch4/null_goal} を立て、ほかの人みなにNULLの声を流す（{@link #onRelicTaken}）</li>
 *   <li>誓いの間のノア（0-A 18日目「NULLがノアに「まだ、そこにいたのか」と語りかける」）：誓いの文が完成している間に、誓いの間に
 *       入った人に、場面 {@code floor_zone noa}（一人一度。物語の条件で）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class SanctumService {
    /** 18階の古代記録「最終断絶の計画書」が読まれた（サーバー。Phase 0-A 11章の物語フラグ null_goal）。 */
    public static final ResourceLocation NULL_GOAL = AmemaruMod.id("ch4/null_goal");
    /** 18階のボス、問いかけの像が初めて倒れた（サーバー）。 */
    public static final ResourceLocation INQUIRER_DOWN = AmemaruMod.id("ch4/inquirer_down");
    /** 計画書の場面（読んだ人）と、ほかの人に流すNULLの声。 */
    public static final ResourceLocation PLAN_EVENT = AmemaruMod.id("floor18/plan");
    public static final ResourceLocation PLAN_ALL_EVENT = AmemaruMod.id("floor18/null_goal_all");
    /** 18階の階。 */
    public static final int FLOOR = 18;
    /** 誓いの文が完成したときの場面（階にいる人）と、誓いの間のノアの場面（本人）。 */
    public static final String ZONE_OATH = "oath";
    public static final String ZONE_NOA = "noa";
    /** 祠と碑を続けて押したときに、同じ言葉を重ねて出さない間（tick）。 */
    private static final int TOUCH_GAP = 10;
    /** 浮かぶ力をかけ直す間と、その長さ（tick）。 */
    private static final int LIFT_EVERY = 5;
    private static final int LIFT_TICKS = 12;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.42F), 1.2F);
    private static final DustParticleOptions PALE = new DustParticleOptions(new Vector3f(0.82F, 0.9F, 1.0F), 1.0F);

    /** 逆さの回廊の、人ごとのようす。 */
    static final class Grav {
        boolean reversed;
        boolean crouched;
        long lastFlip;
        String zone = "";
    }

    private static final Map<UUID, Grav> GRAVITY = new HashMap<>();
    /** 天秤の扉（"階:扉"） → [床の皿に最後にいた tick, 天井の皿に最後にいた tick]。 */
    private static final Map<String, long[]> BALANCES = new HashMap<>();
    /** 祠と碑に最後に触れた tick（人 → tick）。 */
    private static final Map<UUID, Long> TOUCHED = new HashMap<>();
    /** 静寂の区画の中で、少なくとも残す「静寂」の長さ（tick。1秒ごとにかけ直すので、20 より長く。12月7日）。 */
    public static final int SILENCE_KEEP = 25;
    /** 静寂の区画に入っている人（はじめの一言のため）。 */
    private static final Set<UUID> HUSHED = new HashSet<>();
    /** 天井へ落ちたことのある人（はじめの一言のため。その日のうち）。 */
    private static final Set<UUID> TOLD = new HashSet<>();
    /** 階のようすを送った人。 */
    private static final Set<UUID> SYNCED = new HashSet<>();
    /** ボスの問い（階 → HUD に出す問いのようす）。 */
    private static final Map<Integer, CompoundTag> QUESTIONS = new HashMap<>();

    private SanctumService() {
    }

    // ================================================================ 保存（その日のうち）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_sanctum";
        /** その日にはまった欠片（"階:欠片" → "UUID|名前"）。 */
        private final Map<String, String> inserted = new LinkedHashMap<>();
        /** その日に完成した誓いの文（階）。 */
        private final Set<Integer> complete = new LinkedHashSet<>();
        /** その日に開いた天秤の扉（"階:扉"）。 */
        private final Set<String> balances = new LinkedHashSet<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            CompoundTag in = tag.getCompound("inserted");
            for (String key : in.getAllKeys()) {
                data.inserted.put(key, in.getString(key));
            }
            for (int f : tag.getIntArray("complete")) {
                data.complete.add(f);
            }
            data.balances.addAll(tag.getCompound("balances").getAllKeys());
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag in = new CompoundTag();
            inserted.forEach(in::putString);
            tag.put("inserted", in);
            tag.putIntArray("complete", complete.stream().mapToInt(Integer::intValue).toArray());
            CompoundTag b = new CompoundTag();
            for (String key : balances) {
                b.putBoolean(key, true);
            }
            tag.put("balances", b);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public boolean isInserted(int floor, String phrase) {
            return inserted.containsKey(floor + ":" + phrase);
        }

        /** はめた人の名前（はまっていなければ空）。 */
        public String insertedBy(int floor, String phrase) {
            String v = inserted.get(floor + ":" + phrase);
            if (v == null) {
                return "";
            }
            int bar = v.indexOf('|');
            return bar < 0 ? v : v.substring(bar + 1);
        }

        /** その人が、その日に、その階で何個はめたか。 */
        public int insertedCount(int floor, UUID who) {
            int n = 0;
            String prefix = floor + ":";
            String id = who.toString() + "|";
            for (Map.Entry<String, String> e : inserted.entrySet()) {
                if (e.getKey().startsWith(prefix) && e.getValue().startsWith(id)) {
                    n++;
                }
            }
            return n;
        }

        public int count(int floor) {
            int n = 0;
            String prefix = floor + ":";
            for (String key : inserted.keySet()) {
                if (key.startsWith(prefix)) {
                    n++;
                }
            }
            return n;
        }

        boolean insert(int floor, String phrase, @Nullable UUID who, String name) {
            String key = floor + ":" + phrase;
            if (inserted.containsKey(key)) {
                return false;
            }
            inserted.put(key, (who == null ? "-" : who.toString()) + "|" + name);
            setDirty();
            return true;
        }

        public boolean isComplete(int floor) {
            return complete.contains(floor);
        }

        boolean markComplete(int floor) {
            boolean added = complete.add(floor);
            if (added) {
                setDirty();
            }
            return added;
        }

        public boolean isBalanceOpen(int floor, String id) {
            return balances.contains(floor + ":" + id);
        }

        boolean markBalance(int floor, String id) {
            boolean added = balances.add(floor + ":" + id);
            if (added) {
                setDirty();
            }
            return added;
        }

        public void clear() {
            if (!inserted.isEmpty() || !complete.isEmpty() || !balances.isEmpty()) {
                inserted.clear();
                complete.clear();
                balances.clear();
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
    private static final Perf.Key PERF_TICK = Perf.key(SanctumService.class);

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
        if (now % 20 == 10 && !SYNCED.isEmpty()) {
            SYNCED.removeIf(id -> {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                return p == null || p.level() != tower || sanctumAt(p.position()) == null;
            });
        }
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Sanctum sanctum = def.features().sanctum();
            if (sanctum == null) {
                continue;
            }
            List<ServerPlayer> players = onFloor(server, def);
            if (players.isEmpty()) {
                continue;
            }
            tickGravity(tower, def, sanctum, players, now);
            if (now % 4 == 0) {
                tickBalances(server, tower, def, sanctum, players, now);
            }
            if (now % 20 == 5) {
                tickSilence(def, sanctum, players);
                tickRoom(server, def, sanctum, players);
                for (ServerPlayer p : players) {
                    if (SYNCED.add(p.getUUID())) {
                        syncTo(p, def);
                    }
                }
            }
            if (now % 100 == 40) {
                reconcile(tower, def);
            }
            if (now % 200 == 90) {
                syncFloor(server, def);
            }
        }
        if (now % 1200 == 0) {
            TOUCHED.values().removeIf(t -> now - t > 1200);
            GRAVITY.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        }
    }

    static boolean alone(List<ServerPlayer> players) {
        return SoloTest.on() || players.size() <= 1;
    }

    private static boolean touchedRecently(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        Long last = TOUCHED.get(player.getUUID());
        if (last != null && now - last < TOUCH_GAP) {
            return true;
        }
        TOUCHED.put(player.getUUID(), now);
        return false;
    }

    // ================================================================ 誓いの碑：欠片

    /** 欠片の祠に触れた（{@link SanctumBlocks.OathShrine} から）：欠片を受け取る。 */
    public static void takeFragment(ServerPlayer player, BlockPos pos) {
        FloorDef def = sanctumAt(player.position());
        FloorFeatures.Sanctum sanctum = def == null ? null : def.features().sanctum();
        if (sanctum == null || touchedRecently(player)) {
            return;
        }
        FloorFeatures.OathPhrase phrase = sanctum.phraseAt(pos.subtract(def.world(BlockPos.ZERO)));
        if (phrase == null) {
            return;
        }
        MinecraftServer server = player.server;
        int day = ProgressionData.currentDay(server);
        dropStale(player, day);
        ServerLevel level = player.serverLevel();
        Data data = Data.get(server);
        if (data.isInserted(def.number(), phrase.id())) {
            player.displayClientMessage(Component.translatable("message.amemaru.sanctum.shrine_done", phrase.text(),
                    data.insertedBy(def.number(), phrase.id())).withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 0.6F);
            return;
        }
        ItemStack held = OathFragmentItem.find(player);
        if (!held.isEmpty()) {
            String key = OathFragmentItem.phrase(held).equals(phrase.id()) ? "message.amemaru.sanctum.shrine_same"
                    : "message.amemaru.sanctum.shrine_one";
            player.displayClientMessage(Component.translatable(key, OathFragmentItem.text(held)).withStyle(ChatFormatting.YELLOW), true);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 0.8F);
            return;
        }
        ItemStack stack = OathFragmentItem.create(ModItems.OATH_FRAGMENT.get(), def.number(), phrase.id(), phrase.text(), day);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        Vec3 c = Vec3.atCenterOf(pos);
        level.sendParticles(GOLD, c.x, c.y + 0.8, c.z, 24, 0.3, 0.4, 0.3, 0.02);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 0.8, c.z, 8, 0.2, 0.3, 0.2, 0.02);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4F, 1.1F);
        player.displayClientMessage(Component.translatable("message.amemaru.sanctum.took", phrase.text()).withStyle(ChatFormatting.GOLD), true);
        AmemaruMod.LOGGER.info("[amemaru] {} took the oath fragment {} on floor {}", player.getGameProfile().getName(), phrase.id(),
                def.number());
    }

    /** 日の古い欠片を、持ち物から消す（日が変わると、ただの石のかけらに戻る）。消した数。 */
    static int dropStale(ServerPlayer player, int day) {
        int n = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.getItem() instanceof OathFragmentItem && OathFragmentItem.day(stack) != day) {
                inv.setItem(i, ItemStack.EMPTY);
                n++;
            }
        }
        if (n > 0) {
            player.displayClientMessage(Component.translatable("message.amemaru.sanctum.stale").withStyle(ChatFormatting.GRAY), true);
        }
        return n;
    }

    /** 持ち物から、欠片をすべて消す（誓いの文が完成した・日が変わった）。 */
    static void removeFragments(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof OathFragmentItem) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** 誓いの碑の、欠片をはめる所に触れた（{@link SanctumBlocks.OathSlot} から）。 */
    public static void useSlot(ServerPlayer player, BlockPos pos) {
        FloorDef def = sanctumAt(player.position());
        FloorFeatures.Sanctum sanctum = def == null ? null : def.features().sanctum();
        if (sanctum == null || touchedRecently(player)) {
            return;
        }
        FloorFeatures.OathPhrase here = sanctum.phraseAt(pos.subtract(def.world(BlockPos.ZERO)));
        MinecraftServer server = player.server;
        Data data = Data.get(server);
        int day = ProgressionData.currentDay(server);
        dropStale(player, day);
        ItemStack held = OathFragmentItem.find(player);
        if (held.isEmpty()) {
            // 欠片を持っていない：その所のようすを見せる
            if (here != null) {
                Component text = data.isInserted(def.number(), here.id())
                        ? Component.translatable("message.amemaru.sanctum.slot_filled", here.text(), data.insertedBy(def.number(), here.id()))
                        : Component.translatable("message.amemaru.sanctum.slot_empty", here.text(), here.where());
                player.displayClientMessage(text.copy().withStyle(ChatFormatting.GOLD), true);
            }
            player.sendSystemMessage(Component.translatable("message.amemaru.sanctum.count", data.count(def.number()),
                    sanctum.phrases().size()).withStyle(ChatFormatting.GRAY));
            return;
        }
        insert(player, def, sanctum, held);
    }

    /** 持っている欠片を碑にはめる（はめたら true）。 */
    static boolean insert(ServerPlayer player, FloorDef def, FloorFeatures.Sanctum sanctum, ItemStack held) {
        return insert(player, def, sanctum, held, onFloor(player.server, def));
    }

    /** 持っている欠片を碑にはめる（{@code players}：階にいる人。自動テストからも）。はめたら true。 */
    static boolean insert(ServerPlayer player, FloorDef def, FloorFeatures.Sanctum sanctum, ItemStack held, List<ServerPlayer> players) {
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        Data data = Data.get(server);
        FloorFeatures.OathPhrase phrase = sanctum.phrase(OathFragmentItem.phrase(held));
        if (phrase == null || OathFragmentItem.floor(held) != def.number()) {
            return false;
        }
        if (data.isInserted(def.number(), phrase.id())) {
            held.shrink(1);
            player.displayClientMessage(Component.translatable("message.amemaru.sanctum.already", phrase.text()).withStyle(ChatFormatting.GRAY),
                    true);
            return false;
        }
        if (!mayInsert(server, def, sanctum, player, players)) {
            player.displayClientMessage(Component.translatable("message.amemaru.sanctum.one_each").withStyle(ChatFormatting.YELLOW), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8F, 0.6F);
            return false;
        }
        data.insert(def.number(), phrase.id(), player.getUUID(), player.getGameProfile().getName());
        held.shrink(1);
        int count = data.count(def.number());
        int total = sanctum.phrases().size();
        Vec3 c = Vec3.atCenterOf(def.world(phrase.slot()));
        level.sendParticles(GOLD, c.x, c.y, c.z + 0.6, 40, 0.4, 0.4, 0.2, 0.03);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z + 0.6, 12, 0.3, 0.3, 0.2, 0.02);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.6F, 1.2F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.2F, 0.8F);
        for (ServerPlayer p : onFloor(server, def)) {
            p.sendSystemMessage(Component.translatable("message.amemaru.sanctum.inserted", phrase.text(), player.getDisplayName(), count, total)
                    .withStyle(ChatFormatting.GOLD));
        }
        AmemaruMod.LOGGER.info("[amemaru] {} set the oath fragment {} on floor {} ({}/{})", player.getGameProfile().getName(), phrase.id(),
                def.number(), count, total);
        if (count >= total) {
            complete(server, level, def, sanctum);
        } else {
            reconcile(level, def);
            syncFloor(server, def);
        }
        return true;
    }

    /**
     * はめてよいか：はじめの一つは、だれでも。二つ目からは、階にいる、まだはめていない人が、残りの欠片より少ないときだけ
     * （ひとりの階・{@link SoloTest} なら、いつでも）。
     */
    static boolean mayInsert(MinecraftServer server, FloorDef def, FloorFeatures.Sanctum sanctum, ServerPlayer player,
                             List<ServerPlayer> players) {
        Data data = Data.get(server);
        if (data.insertedCount(def.number(), player.getUUID()) == 0) {
            return true;
        }
        if (alone(players)) {
            return true;
        }
        int notYet = 0;
        for (ServerPlayer p : players) {
            if (p.isAlive() && !p.isSpectator() && data.insertedCount(def.number(), p.getUUID()) == 0) {
                notYet++;
            }
        }
        int left = sanctum.phrases().size() - data.count(def.number());
        return notYet < left;
    }

    /** 誓いの文が完成した：至聖所の扉が開く・階にいる人に場面・持っている欠片は光になって消える。 */
    static void complete(MinecraftServer server, ServerLevel level, FloorDef def, FloorFeatures.Sanctum sanctum) {
        Data data = Data.get(server);
        if (!data.markComplete(def.number())) {
            return;
        }
        reconcile(level, def);
        List<ServerPlayer> players = onFloor(server, def);
        Vec3 c = Vec3.atCenterOf(def.world(sanctum.monument()));
        level.sendParticles(GOLD, c.x, c.y + 3.0, c.z - 1.0, 200, 3.0, 4.0, 1.0, 0.04);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 3.0, c.z - 1.0, 80, 2.5, 4.0, 1.0, 0.05);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.4F, 0.9F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2.0F, 0.8F);
        StringBuilder oath = new StringBuilder();
        for (FloorFeatures.OathPhrase p : sanctum.phrases()) {
            oath.append(p.text());
        }
        for (ServerPlayer p : players) {
            removeFragments(p);
            p.sendSystemMessage(Component.translatable("message.amemaru.sanctum.complete", oath.toString()).withStyle(ChatFormatting.GOLD));
        }
        StoryEventManager.triggerZone(server, def.number(), ZONE_OATH, players);
        AmemaruMod.LOGGER.info("[amemaru] The oath was completed on floor {}", def.number());
        syncFloor(server, def);
    }

    /** 誓いの間：誓いの文が完成している間に入った人に、ノアの場面（物語の条件で一人一度）。 */
    private static void tickRoom(MinecraftServer server, FloorDef def, FloorFeatures.Sanctum sanctum, List<ServerPlayer> players) {
        if (sanctum.oathRoom() == null || !Data.get(server).isComplete(def.number())) {
            return;
        }
        AABB room = sanctum.oathRoom().move(def.originVec());
        List<ServerPlayer> here = new ArrayList<>();
        for (ServerPlayer p : players) {
            if (room.contains(p.position()) && !StoryEventManager.isPlaying(p)) {
                here.add(p);
            }
        }
        if (!here.isEmpty()) {
            StoryEventManager.triggerZone(server, def.number(), ZONE_NOA, here);
        }
    }

    // ================================================================ 逆さの回廊

    /** その所の逆さの回廊（なければ null）。 */
    @Nullable
    static FloorFeatures.GravityZone zoneAt(FloorDef def, FloorFeatures.Sanctum sanctum, Vec3 pos) {
        Vec3 local = pos.subtract(def.originVec());
        for (FloorFeatures.GravityZone z : sanctum.gravity().zones()) {
            if (z.box().contains(local)) {
                return z;
            }
        }
        return null;
    }

    /** 今、重さの向きが逆さか（自動テスト・HUD）。 */
    public static boolean reversed(ServerPlayer player) {
        Grav g = GRAVITY.get(player.getUUID());
        return g != null && g.reversed;
    }

    private static void tickGravity(ServerLevel level, FloorDef def, FloorFeatures.Sanctum sanctum, List<ServerPlayer> players, long now) {
        if (sanctum.gravity().zones().isEmpty()) {
            return;
        }
        for (ServerPlayer p : players) {
            tickGravity(level, def, sanctum, p, now);
        }
    }

    /** ひとりぶんの逆さの回廊（1 tick。自動テストからも）。 */
    public static void tickGravity(ServerLevel level, FloorDef def, FloorFeatures.Sanctum sanctum, ServerPlayer p, long now) {
        FloorFeatures.GravityZone zone = zoneAt(def, sanctum, p.position());
        Grav g = GRAVITY.get(p.getUUID());
        if (inWing(def, sanctum, p.position())) {
            p.resetFallDistance();
        }
        if (zone == null || !p.isAlive() || p.isSpectator()) {
            if (g != null && g.reversed) {
                setReversed(p, g, false, now, false);
            }
            return;
        }
        if (g == null) {
            g = new Grav();
            GRAVITY.put(p.getUUID(), g);
        }
        g.zone = zone.id();
        double ly = p.getY() - def.originVec().y;
        if (ly < zone.low() || (g.reversed && ly > zone.high())) {
            toCheckpoint(level, def, p, zone, g, now, ly < zone.low());
            return;
        }
        boolean crouch = p.isShiftKeyDown();
        if (crouch && !g.crouched && now - g.lastFlip >= 8) {
            if (!g.reversed && onFloorGlyph(def, sanctum, p)) {
                setReversed(p, g, true, now, true);
            } else if (g.reversed && onCeilingGlyph(def, sanctum, p)) {
                setReversed(p, g, false, now, true);
            }
        }
        g.crouched = crouch;
        if (g.reversed && (now % LIFT_EVERY == 0 || !p.hasEffect(MobEffects.LEVITATION))) {
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, LIFT_TICKS, sanctum.gravity().lift(), true, false, false));
        }
    }

    /** 床の天秤の紋の上に立っているか。 */
    static boolean onFloorGlyph(FloorDef def, FloorFeatures.Sanctum sanctum, ServerPlayer p) {
        Vec3 o = def.originVec();
        int x = (int) Math.floor(p.getX() - o.x);
        int z = (int) Math.floor(p.getZ() - o.z);
        double y = p.getY() - o.y;
        for (BlockPos g : sanctum.gravity().floorGlyphs()) {
            if (g.getX() == x && g.getZ() == z && Math.abs(y - g.getY()) < 0.6) {
                return true;
            }
        }
        return false;
    }

    /** 天井の天秤の紋に、頭をつけているか。 */
    static boolean onCeilingGlyph(FloorDef def, FloorFeatures.Sanctum sanctum, ServerPlayer p) {
        Vec3 o = def.originVec();
        int x = (int) Math.floor(p.getX() - o.x);
        int z = (int) Math.floor(p.getZ() - o.z);
        double top = p.getBoundingBox().maxY - o.y;
        for (BlockPos g : sanctum.gravity().ceilingGlyphs()) {
            if (g.getX() == x && g.getZ() == z && Math.abs(top - (g.getY() + 1)) < 0.7) {
                return true;
            }
        }
        return false;
    }

    /** 重さの向きを変える（{@code fx}：音と光と一言）。 */
    static void setReversed(ServerPlayer p, Grav g, boolean reversed, long now, boolean fx) {
        g.reversed = reversed;
        g.lastFlip = now;
        p.resetFallDistance();
        if (reversed) {
            FloorDef def = sanctumAt(p.position());
            int lift = def == null ? 6 : def.features().sanctum().gravity().lift();
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, LIFT_TICKS, lift, true, false, false));
        } else {
            p.removeEffect(MobEffects.LEVITATION);
            p.setDeltaMovement(p.getDeltaMovement().x, Math.min(0.0, p.getDeltaMovement().y), p.getDeltaMovement().z);
            p.hurtMarked = true;
        }
        if (fx) {
            ServerLevel level = p.serverLevel();
            level.sendParticles(PALE, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9F,
                    reversed ? 1.6F : 0.8F);
            if (reversed && TOLD.add(p.getUUID())) {
                p.sendSystemMessage(Component.translatable("message.amemaru.sanctum.gravity_first").withStyle(ChatFormatting.AQUA));
            }
            p.displayClientMessage(Component.translatable(reversed ? "message.amemaru.sanctum.gravity_up" : "message.amemaru.sanctum.gravity_down")
                    .withStyle(ChatFormatting.AQUA), true);
        }
        syncGravity(p, reversed);
    }

    /** 回廊の入口へ戻す（床の切れ目へ落ちた・天窓から空へ落ちた）。 */
    static void toCheckpoint(ServerLevel level, FloorDef def, ServerPlayer p, FloorFeatures.GravityZone zone, Grav g, long now, boolean down) {
        if (g.reversed) {
            setReversed(p, g, false, now, false);
        }
        Vec3 at = def.world(zone.checkpoint().pos());
        p.removeEffect(MobEffects.LEVITATION);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        p.teleportTo(level, at.x, at.y, at.z, zone.checkpoint().yaw(), 0.0F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.4F);
        level.sendParticles(PALE, at.x, at.y + 1.0, at.z, 30, 0.4, 0.8, 0.4, 0.02);
        p.displayClientMessage(Component.translatable(down ? "message.amemaru.sanctum.fell_down" : "message.amemaru.sanctum.fell_up", zone.name())
                .withStyle(ChatFormatting.GRAY), true);
    }

    /** 逆さの回廊のあたり（落ちてもけがをしない所）か。 */
    static boolean inWing(FloorDef def, FloorFeatures.Sanctum sanctum, Vec3 pos) {
        AABB wing = sanctum.gravity().wing();
        return wing != null && wing.contains(pos.subtract(def.originVec()));
    }

    /** 逆さの回廊のあたりでは、落ちてもけがをしない（天井から床へ戻るとき・回廊の外で、もとの重さに戻ったとき）。 */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        FloorDef def = sanctumAt(p.position());
        if (def != null && inWing(def, def.features().sanctum(), p.position())) {
            event.setCanceled(true);
        }
    }

    // ================================================================ 天秤の扉

    private static void tickBalances(MinecraftServer server, ServerLevel level, FloorDef def, FloorFeatures.Sanctum sanctum,
                                     List<ServerPlayer> players, long now) {
        if (sanctum.balances().isEmpty()) {
            return;
        }
        Data data = Data.get(server);
        boolean solo = alone(players);
        for (FloorFeatures.Balance b : sanctum.balances()) {
            if (data.isBalanceOpen(def.number(), b.id())) {
                continue;
            }
            long[] s = BALANCES.computeIfAbsent(def.number() + ":" + b.id(), k -> new long[]{-100000L, -100000L});
            Vec3 o = def.originVec();
            ServerPlayer onFloor = null;
            ServerPlayer onCeil = null;
            for (ServerPlayer p : players) {
                if (!p.isAlive() || p.isSpectator()) {
                    continue;
                }
                int x = (int) Math.floor(p.getX() - o.x);
                int z = (int) Math.floor(p.getZ() - o.z);
                if (x == b.floor().getX() && z == b.floor().getZ() && !reversed(p) && Math.abs(p.getY() - o.y - b.floor().getY()) < 0.7) {
                    onFloor = p;
                }
                if (x == b.ceiling().getX() && z == b.ceiling().getZ() && reversed(p)
                        && Math.abs(p.getBoundingBox().maxY - o.y - (b.ceiling().getY() + 1)) < 0.8) {
                    onCeil = p;
                }
            }
            boolean wasFloor = now - s[0] <= 4;
            boolean wasCeil = now - s[1] <= 4;
            if (onFloor != null) {
                s[0] = now;
                if (!wasFloor) {
                    onFloor.displayClientMessage(Component.translatable("message.amemaru.sanctum.plate_floor").withStyle(ChatFormatting.GOLD), true);
                    level.playSound(null, onFloor.getX(), onFloor.getY(), onFloor.getZ(), SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON,
                            SoundSource.BLOCKS, 1.0F, 0.6F);
                }
            }
            if (onCeil != null) {
                s[1] = now;
                if (!wasCeil) {
                    onCeil.displayClientMessage(Component.translatable("message.amemaru.sanctum.plate_ceiling").withStyle(ChatFormatting.GOLD), true);
                    level.playSound(null, onCeil.getX(), onCeil.getY(), onCeil.getZ(), SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON,
                            SoundSource.BLOCKS, 1.0F, 0.6F);
                }
            }
            long hold = (solo ? b.soloHoldSeconds() : b.holdSeconds()) * 20L + 4L;
            boolean floorHeld = now - s[0] <= hold;
            boolean ceilHeld = now - s[1] <= hold;
            setPlate(level, def.world(b.floor()), floorHeld);
            setPlate(level, def.world(b.ceiling()), ceilHeld);
            if (floorHeld && ceilHeld) {
                openBalance(server, level, def, b);
            }
        }
    }

    private static void setPlate(ServerLevel level, BlockPos at, boolean lit) {
        if (!level.isLoaded(at)) {
            return;
        }
        BlockState state = level.getBlockState(at);
        if (state.getBlock() instanceof SanctumBlocks.BalancePlate && state.getValue(SanctumBlocks.LIT) != lit) {
            level.setBlock(at, state.setValue(SanctumBlocks.LIT, lit), Block.UPDATE_ALL);
        }
    }

    /** 天秤の扉が開く（その日のうち）。開いたら true。 */
    public static boolean openBalance(MinecraftServer server, ServerLevel level, FloorDef def, FloorFeatures.Balance b) {
        if (!Data.get(server).markBalance(def.number(), b.id())) {
            return false;
        }
        setDoor(level, def, b.door(), true);
        for (ServerPlayer p : onFloor(server, def)) {
            p.sendSystemMessage(Component.translatable("message.amemaru.sanctum.balance_open", b.name()).withStyle(ChatFormatting.GOLD));
        }
        AmemaruMod.LOGGER.info("[amemaru] Balance door {} opened on floor {}", b.id(), def.number());
        syncFloor(server, def);
        return true;
    }

    // ================================================================ 静寂の区画

    /** 静寂の区画の中か（{@code completeOnly}：完全な静寂だけ）。 */
    public static boolean inSilence(FloorDef def, FloorFeatures.Sanctum sanctum, Vec3 pos, boolean completeOnly) {
        Vec3 local = pos.subtract(def.originVec());
        for (FloorFeatures.Silence s : sanctum.silence()) {
            if ((!completeOnly || s.complete()) && s.box().contains(local)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 静寂の区画：中にいる人は、ロスト状態「静寂」（1秒ごとにかけ直す。出れば3秒ほどで解ける）。12月7日：中にいる間は、ロスト耐性と
     * 18階の祈願の★4「静けさの香袋」で短くなっても途切れない（0-A の「完全な静寂の区画」。短くなるのは、出たあとに残る時間だけ）。
     */
    private static void tickSilence(FloorDef def, FloorFeatures.Sanctum sanctum, List<ServerPlayer> players) {
        if (sanctum.silence().isEmpty()) {
            return;
        }
        for (ServerPlayer p : players) {
            boolean in = p.isAlive() && !p.isSpectator() && !p.isCreative() && inSilence(def, sanctum, p.position(), false);
            if (!in) {
                HUSHED.remove(p.getUUID());
                continue;
            }
            if (HUSHED.add(p.getUUID())) {
                p.displayClientMessage(Component.translatable("message.amemaru.sanctum.silence").withStyle(ChatFormatting.GRAY), true);
            }
            LostService.inflict(p, ModEffects.LOST_SILENCE.get(), 60);
            LostService.keep(p, ModEffects.LOST_SILENCE.get(), SILENCE_KEEP);
        }
    }

    /**
     * 自動テスト：{@code players} が階にいるとして、{@code player} が持っている欠片を碑にはめる（自動テストの人は、階の人の一覧に
     * 入らないので、人を渡す）。はめたら true。
     */
    public static boolean testInsert(ServerPlayer player, FloorDef def, List<ServerPlayer> players) {
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        ItemStack held = OathFragmentItem.find(player);
        return sanctum != null && !held.isEmpty() && insert(player, def, sanctum, held, players);
    }

    /** 自動テスト：重さの向きを決める（光や一言なし）。 */
    public static void testSetReversed(ServerPlayer player, boolean reversed) {
        Grav g = GRAVITY.computeIfAbsent(player.getUUID(), k -> new Grav());
        g.reversed = reversed;
        if (!reversed) {
            player.removeEffect(MobEffects.LEVITATION);
        }
    }

    /** 自動テスト：日の古い欠片を、持ち物から消す（{@code day}：今日とみなす日）。消した数。 */
    public static int testDropStale(ServerPlayer player, int day) {
        return dropStale(player, day);
    }

    /** 自動テスト：静寂の区画を、決まった人の一覧で1秒ぶん進める。 */
    public static void testTickSilence(FloorDef def, List<ServerPlayer> players) {
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        if (sanctum != null) {
            tickSilence(def, sanctum, players);
        }
    }

    /** 自動テスト：天秤の扉を、決まった人の一覧で1回進める。 */
    public static void testTickBalances(MinecraftServer server, FloorDef def, List<ServerPlayer> players, long now) {
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (sanctum != null && tower != null) {
            tickBalances(server, tower, def, sanctum, players, now);
        }
    }

    // ================================================================ 最終断絶の計画書（18日目）

    /**
     * 古代記録を受け取った（{@code TempleService.takeRelic} から）：最終断絶の計画書がサーバーで初めて読まれたら、サーバーの物語フラグ
     * {@code ch4/null_goal} を立て、ほかの人みなにNULLの声を流す（0-A 4章：NULLは16日目から、全体に語りかける）。
     */
    public static void onRelicTaken(ServerPlayer reader, int floor, FloorFeatures.Relic relic) {
        if (!PLAN_EVENT.toString().equals(relic.event())) {
            return;
        }
        StoryState story = StoryState.get(reader.server);
        if (story.has(NULL_GOAL)) {
            return;
        }
        story.add(NULL_GOAL);
        for (ServerPlayer p : reader.server.getPlayerList().getPlayers()) {
            if (p != reader && !StoryEventManager.isPlaying(p)) {
                StoryEventManager.play(p, PLAN_ALL_EVENT, false);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] {} read the final severance plan; NULL spoke to everyone online", reader.getGameProfile().getName());
    }

    /** 管理者：サーバーの物語フラグ null_goal を立てる・消す。 */
    public static void setNullGoal(MinecraftServer server, boolean on) {
        StoryState story = StoryState.get(server);
        if (on) {
            story.add(NULL_GOAL);
        } else {
            story.remove(NULL_GOAL);
        }
    }

    // ================================================================ ボスの問い（HUD）

    /**
     * ボスの問いを、階にいる人の HUD に出す（{@code choices}：答えの円ごとの {label, x, y, z, color}。世界の位置。{@code seconds}：
     * 残りの秒）。{@code question} が空なら消す。
     */
    public static void showQuestion(MinecraftServer server, FloorDef def, String question, List<CompoundTag> choices, int seconds) {
        if (question.isEmpty()) {
            QUESTIONS.remove(def.number());
        } else {
            CompoundTag q = new CompoundTag();
            q.putString("text", question);
            ListTag list = new ListTag();
            list.addAll(choices);
            q.put("choices", list);
            q.putInt("seconds", seconds);
            q.putLong("at", server.overworld().getGameTime());
            QUESTIONS.put(def.number(), q);
        }
        syncFloor(server, def);
    }

    // ================================================================ ブロックを合わせる

    /** 至聖所の扉・天秤の扉・欠片をはめる所・祠・天秤の皿を、今のようすに合わせる。 */
    public static void reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        if (sanctum == null) {
            return;
        }
        Data data = Data.get(level.getServer());
        if (sanctum.door() != null) {
            setDoor(level, def, sanctum.door(), data.isComplete(def.number()));
        }
        for (FloorFeatures.Balance b : sanctum.balances()) {
            setDoor(level, def, b.door(), data.isBalanceOpen(def.number(), b.id()));
        }
        for (FloorFeatures.OathPhrase p : sanctum.phrases()) {
            boolean in = data.isInserted(def.number(), p.id());
            BlockPos slot = def.world(p.slot());
            if (level.isLoaded(slot) && level.getBlockState(slot).getBlock() instanceof SanctumBlocks.OathSlot) {
                BlockState state = level.getBlockState(slot);
                if (state.getValue(SanctumBlocks.FILLED) != in) {
                    level.setBlock(slot, state.setValue(SanctumBlocks.FILLED, in), Block.UPDATE_ALL);
                }
            }
            BlockPos shrine = def.world(p.shrine());
            if (level.isLoaded(shrine) && level.getBlockState(shrine).getBlock() instanceof SanctumBlocks.OathShrine) {
                BlockState state = level.getBlockState(shrine);
                if (state.getValue(SanctumBlocks.LIT) == in) {
                    level.setBlock(shrine, state.setValue(SanctumBlocks.LIT, !in), Block.UPDATE_ALL);
                }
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
                : (closed == null || closed == Blocks.AIR ? ModBlocks.SANCTUM_DOOR.get() : closed).defaultBlockState();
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
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 80, Math.max(0.6, (max.getX() - min.getX()) / 2.0),
                    Math.max(0.6, (max.getY() - min.getY()) / 2.0), Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.03);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.8F, 1.1F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.6F, 0.9F);
        }
        return changed;
    }

    // ================================================================ 封印・数・管理者

    /** 誓いの文が、その日のうちに完成したか（封印の条件 oath）。 */
    public static boolean oathComplete(MinecraftServer server, FloorDef def) {
        return def.features().sanctum() == null || Data.get(server).isComplete(def.number());
    }

    /** [その日にはまった欠片の数, 欠片の数]。 */
    public static int[] count(MinecraftServer server, FloorDef def) {
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        return new int[]{Data.get(server).count(def.number()), sanctum == null ? 0 : sanctum.phrases().size()};
    }

    /** 管理者・自動テスト：欠片 {@code phrase} を、はめたことにする（{@code name}：はめた人の名前）。はめたら true。 */
    public static boolean insertAdmin(MinecraftServer server, FloorDef def, String phrase, String name) {
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (sanctum == null || tower == null || sanctum.phrase(phrase) == null) {
            return false;
        }
        Data data = Data.get(server);
        if (!data.insert(def.number(), phrase, null, name)) {
            return false;
        }
        if (data.count(def.number()) >= sanctum.phrases().size()) {
            complete(server, tower, def, sanctum);
        } else {
            reconcile(tower, def);
            syncFloor(server, def);
        }
        return true;
    }

    /** 管理者：誓いの文を、その日のうちに完成させたことにする（天秤の扉も開ける）。 */
    public static void solve(MinecraftServer server, FloorDef def, String name) {
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (sanctum == null || tower == null) {
            return;
        }
        Data data = Data.get(server);
        for (FloorFeatures.OathPhrase p : sanctum.phrases()) {
            data.insert(def.number(), p.id(), null, name);
        }
        for (FloorFeatures.Balance b : sanctum.balances()) {
            openBalance(server, tower, def, b);
        }
        complete(server, tower, def, sanctum);
        reconcile(tower, def);
        syncFloor(server, def);
    }

    /** 進行日が変わった（管理者のリセットからも）：はまった欠片は祠へ帰り、扉は閉じる。持っている欠片は、石のかけらに戻る。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        BALANCES.clear();
        TOLD.clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            dropStale(p, ProgressionData.currentDay(server));
        }
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().sanctum() == null) {
                continue;
            }
            if (tower != null) {
                reconcile(tower, def);
            }
            syncFloor(server, def);
        }
    }

    /** 自動テスト：人ごとの重さ・天秤の皿・触れた時・問いを消す。 */
    public static void clearLive() {
        GRAVITY.clear();
        BALANCES.clear();
        TOUCHED.clear();
        HUSHED.clear();
        TOLD.clear();
        QUESTIONS.clear();
    }

    // ================================================================ HUD（階にいる人へ）

    public static void syncFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> players = onFloor(server, def);
        if (players.isEmpty()) {
            return;
        }
        CompoundTag tag = state(server, def);
        for (ServerPlayer p : players) {
            CompoundTag one = tag.copy();
            one.putBoolean("reversed", reversed(p));
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new SanctumS2C(one));
        }
    }

    public static void syncTo(ServerPlayer player, FloorDef def) {
        CompoundTag tag = state(player.server, def);
        tag.putBoolean("reversed", reversed(player));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SanctumS2C(tag));
    }

    /** 重さの向きだけを、本人に知らせる（HUD）。 */
    private static void syncGravity(ServerPlayer player, boolean reversed) {
        FloorDef def = sanctumAt(player.position());
        if (def == null) {
            return;
        }
        CompoundTag tag = state(player.server, def);
        tag.putBoolean("reversed", reversed);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SanctumS2C(tag));
    }

    /** HUD に使うようす：階・階のはじまりの位置・欠片（言葉・祠のある所・はまったか・はめた人・はめる所）・完成したか・静寂の区画・問い。 */
    public static CompoundTag state(MinecraftServer server, FloorDef def) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("floor", def.number());
        FloorFeatures.Sanctum sanctum = def.features().sanctum();
        if (sanctum == null) {
            return tag;
        }
        Vec3 o = def.originVec();
        tag.putDouble("ox", o.x);
        tag.putDouble("oy", o.y);
        tag.putDouble("oz", o.z);
        tag.putInt("cloud_y", sanctum.cloudY());
        Data data = Data.get(server);
        ListTag phrases = new ListTag();
        for (FloorFeatures.OathPhrase p : sanctum.phrases()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", p.id());
            one.putString("text", p.text());
            one.putString("where", p.where());
            one.putBoolean("in", data.isInserted(def.number(), p.id()));
            one.putString("by", data.insertedBy(def.number(), p.id()));
            one.putInt("x", p.slot().getX());
            one.putInt("y", p.slot().getY());
            one.putInt("z", p.slot().getZ());
            phrases.add(one);
        }
        tag.put("phrases", phrases);
        tag.putBoolean("complete", data.isComplete(def.number()));
        ListTag silence = new ListTag();
        for (FloorFeatures.Silence s : sanctum.silence()) {
            CompoundTag one = new CompoundTag();
            AABB b = s.box();
            one.putDouble("x0", b.minX);
            one.putDouble("y0", b.minY);
            one.putDouble("z0", b.minZ);
            one.putDouble("x1", b.maxX);
            one.putDouble("y1", b.maxY);
            one.putDouble("z1", b.maxZ);
            one.putBoolean("complete", s.complete());
            silence.add(one);
        }
        tag.put("silence", silence);
        ListTag zones = new ListTag();
        for (FloorFeatures.GravityZone z : sanctum.gravity().zones()) {
            CompoundTag one = new CompoundTag();
            AABB b = z.box();
            one.putDouble("x0", b.minX);
            one.putDouble("y0", b.minY);
            one.putDouble("z0", b.minZ);
            one.putDouble("x1", b.maxX);
            one.putDouble("y1", b.maxY);
            one.putDouble("z1", b.maxZ);
            one.putString("name", z.name());
            zones.add(one);
        }
        tag.put("zones", zones);
        CompoundTag q = QUESTIONS.get(def.number());
        if (q != null) {
            tag.put("question", q.copy());
        }
        return tag;
    }

    /** 神域の神殿の階（その所を含む、sanctum のある階。なければ null）。 */
    @Nullable
    public static FloorDef sanctumAt(Vec3 pos) {
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().sanctum() != null && def.contains(pos)) {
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
}
