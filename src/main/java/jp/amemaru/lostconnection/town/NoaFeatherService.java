package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.guild.BondService;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.DialogueManager;
import jp.amemaru.lostconnection.story.StoryState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 19日目のノアの決戦前夜の言葉と、23章のユニーク「天門の羽根」（12月7日。Phase 0-A 16章の前夜祭「NPCめぐり：ノア（中枢の扉の前）：
 * 大結晶を通して『……覚えてる？　最初に会った日のこと』」・23章「天門の羽根（留め具）：19日目、ノアの親密度が一番高い人（同じなら先に
 * 5に達した人）に渡す」「取引不可」）【補完】。
 *
 * <ul>
 *   <li>ノアとの親密度は、変わるたびに台帳（{@link Ledger}。サーバー全体）に書く（段階・点・5に達した時刻）。一番高い人：段階が高い順、
 *       同じなら先に5に達した人、それも同じなら点の多い人</li>
 *   <li>19日目、中枢の扉の前のノアに話しかけるか、大結晶の記憶の石に触れると（大結晶を通して）、決戦前夜の言葉（一人一度）。
 *       一番高い人なら、ノアが「……これ、あげる」と羽根を差し出す（{@code amemaru:noa_feather}）</li>
 *   <li>前夜祭のおひらきまでに渡っていなければ、一番高い人に届く（いなければ、次に入ったとき）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class NoaFeatherService {
    public static final ResourceLocation NOA = AmemaruMod.id("noa");
    public static final ResourceLocation ITEM = AmemaruMod.id("heaven_feather");
    /** 決戦前夜の言葉の日。 */
    public static final int DAY = 19;
    /** 決戦前夜の言葉を聞いた（本人）。 */
    public static final ResourceLocation EVE_SEEN = AmemaruMod.id("story/noa_eve_seen");
    /** 今、羽根を受け取る人（本人。会話の前に {@link #refreshCandidate} が付け外しする）。 */
    public static final ResourceLocation CANDIDATE = AmemaruMod.id("story/noa_feather_candidate");
    /** 羽根を受け取った（本人）・渡った（サーバー全体）。 */
    public static final ResourceLocation HOLDER_FLAG = AmemaruMod.id("story/heaven_feather_holder");
    public static final ResourceLocation GIVEN = AmemaruMod.id("ch4/heaven_feather_given");
    public static final ResourceLocation EVE = AmemaruMod.id("noa/eve");
    public static final ResourceLocation EVE_FEATHER = AmemaruMod.id("noa/eve_feather");
    /** 品の NBT（受け取った人の名前と日）。 */
    public static final String TAG = "HeavenFeather";
    /** 物語の印（決戦前夜の言葉が聞ける：中枢の扉が開いた・前夜祭）。 */
    static final List<ResourceLocation> OPEN_FLAGS = List.of(AmemaruMod.id("ch4/core_gate"), FestivalService.FLAG, FestivalService.DONE);

    private NoaFeatherService() {
    }

    // ================================================================ 台帳

    /** ノアとの親密度（一人分）。 */
    public record Bond(UUID who, String name, int stage, int points, long reachedTop) {
    }

    /** ノアとの親密度の台帳と、羽根をだれに渡したか（サーバーにひとつ）。 */
    public static final class Ledger extends SavedData {
        private static final String NAME = "amemaru_heaven_feather";
        private final Map<UUID, Bond> bonds = new LinkedHashMap<>();
        @Nullable
        private UUID holder;
        private String holderName = "";
        private int day;
        /** おひらきのときに届ける（いなかった人。入ったときに渡す）。 */
        @Nullable
        private UUID pending;

        public static Ledger get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Ledger::load, Ledger::new, NAME);
        }

        public boolean given() {
            return holder != null;
        }

        @Nullable
        public UUID holder() {
            return holder;
        }

        public String holderName() {
            return holderName;
        }

        public int day() {
            return day;
        }

        @Nullable
        public Bond bond(UUID who) {
            return bonds.get(who);
        }

        /** 親密度を書く（5に達した時刻は、はじめて5になったときだけ）。 */
        public void record(UUID who, String name, int stage, int points, long now) {
            Bond before = bonds.get(who);
            long reached = before != null && before.reachedTop() > 0 ? before.reachedTop()
                    : stage >= BondService.MAX_STAGE ? now : 0L;
            Bond next = new Bond(who, name, stage, points, reached);
            if (!next.equals(before)) {
                bonds.put(who, next);
                setDirty();
            }
        }

        /** 一番高い人（段階が高い順・同じなら先に5に達した人・点の多い人・名前の順）。だれもいなければ null。 */
        @Nullable
        public Bond top() {
            return bonds.values().stream().filter(b -> b.stage() > 0 || b.points() > 0).min(ORDER).orElse(null);
        }

        public List<Bond> ranking() {
            List<Bond> list = new ArrayList<>(bonds.values());
            list.sort(ORDER);
            return list;
        }

        void assign(UUID who, String name, int day) {
            holder = who;
            holderName = name;
            this.day = day;
            if (who.equals(pending)) {
                pending = null;
            }
            setDirty();
        }

        void setPending(@Nullable UUID who) {
            pending = who;
            setDirty();
        }

        @Nullable
        UUID pending() {
            return pending;
        }

        public void clear() {
            bonds.clear();
            holder = null;
            holderName = "";
            day = 0;
            pending = null;
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (Bond b : bonds.values()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("who", b.who());
                one.putString("name", b.name());
                one.putInt("stage", b.stage());
                one.putInt("points", b.points());
                one.putLong("reached", b.reachedTop());
                list.add(one);
            }
            tag.put("bonds", list);
            if (holder != null) {
                tag.putUUID("holder", holder);
            }
            tag.putString("holder_name", holderName);
            tag.putInt("day", day);
            if (pending != null) {
                tag.putUUID("pending", pending);
            }
            return tag;
        }

        static Ledger load(CompoundTag tag) {
            Ledger data = new Ledger();
            for (Tag t : tag.getList("bonds", Tag.TAG_COMPOUND)) {
                CompoundTag one = (CompoundTag) t;
                if (one.hasUUID("who")) {
                    UUID who = one.getUUID("who");
                    data.bonds.put(who, new Bond(who, one.getString("name"), one.getInt("stage"), one.getInt("points"), one.getLong("reached")));
                }
            }
            data.holder = tag.hasUUID("holder") ? tag.getUUID("holder") : null;
            data.holderName = tag.getString("holder_name");
            data.day = tag.getInt("day");
            data.pending = tag.hasUUID("pending") ? tag.getUUID("pending") : null;
            return data;
        }
    }

    /** 一番高い人が先に来る並び。 */
    static final Comparator<Bond> ORDER = Comparator.comparingInt(Bond::stage).reversed()
            .thenComparingLong(b -> b.stage() >= BondService.MAX_STAGE && b.reachedTop() > 0 ? b.reachedTop() : Long.MAX_VALUE)
            .thenComparing(Comparator.comparingInt(Bond::points).reversed())
            .thenComparing(Bond::name);

    // ================================================================ 親密度を書く

    /** 親密度が変わった（{@code BondService}）。ノアなら台帳に書く。 */
    public static void onBondChanged(ServerPlayer player, PlayerData data, ResourceLocation npc) {
        if (NOA.equals(npc)) {
            record(player, data);
        }
    }

    static void record(ServerPlayer player, PlayerData data) {
        if (player instanceof FakePlayer && !TEST_RECORDS) {
            return;
        }
        Ledger.get(player.server).record(player.getUUID(), player.getGameProfile().getName(), BondService.stage(data, NOA),
                BondService.points(data, NOA), System.currentTimeMillis());
    }

    /** 自動テスト：自動テストの人の親密度も台帳に書く。 */
    static boolean TEST_RECORDS = false;

    public static void setTestRecords(boolean on) {
        TEST_RECORDS = on;
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        if (BondService.points(data, NOA) > 0) {
            record(player, data);
        }
        // おひらきのときにいなかった人：入ったときに羽根を渡す
        Ledger ledger = Ledger.get(player.server);
        if (!ledger.given() && player.getUUID().equals(ledger.pending())) {
            give(player, data, true);
        }
    }

    // ================================================================ 決戦前夜の言葉と、羽根

    /** 決戦前夜の言葉が聞ける日か（19日目。中枢の扉が開いたか、前夜祭）。 */
    public static boolean eveOpen(MinecraftServer server) {
        if (ProgressionData.currentDay(server) != DAY) {
            return false;
        }
        StoryState state = StoryState.get(server);
        return OPEN_FLAGS.stream().anyMatch(state::has);
    }

    /** 羽根を受け取る人か（一番高い人で、まだ渡っていない）。 */
    public static boolean candidate(ServerPlayer player) {
        Ledger ledger = Ledger.get(player.server);
        if (ledger.given()) {
            return false;
        }
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data != null && BondService.points(data, NOA) > 0) {
            record(player, data);
        }
        Bond top = ledger.top();
        return top != null && top.who().equals(player.getUUID());
    }

    /** ノアの会話を選ぶ前（{@code DialogueManager}）：羽根を受け取る人の印を付け外しする。 */
    public static void refreshCandidate(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        boolean now = eveOpen(player.server) && candidate(player);
        boolean had = data.getStory().has(CANDIDATE);
        if (now && !had) {
            data.getStory().add(CANDIDATE);
            data.markDirty(PlayerData.SYNC_STORY);
        } else if (!now && had) {
            data.getStory().remove(CANDIDATE);
            data.markDirty(PlayerData.SYNC_STORY);
        }
    }

    /**
     * 大結晶の記憶の石に触れた（{@code MemoryStoneBlock}）：19日目、決戦前夜の言葉をまだ聞いていなければ、大結晶を通してノアの声。
     * 聞かせたら true（輝きの画面は開かない）。
     */
    public static boolean onMemoryStone(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || data.getStory().has(EVE_SEEN) || !eveOpen(player.server)) {
            return false;
        }
        refreshCandidate(player);
        player.displayClientMessage(Component.translatable("message.amemaru.noa_eve.crystal").withStyle(ChatFormatting.AQUA), false);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.7F);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.6, player.getZ(), 18, 0.6, 0.8, 0.6, 0.02);
        return DialogueManager.open(player, NOA, data.getStory().has(CANDIDATE) ? EVE_FEATHER : EVE, false);
    }

    /** 会話の {@code amemaru:noa_feather}：ノアが羽根を差し出す（受け取る人だけ）。渡したら true。 */
    public static boolean offer(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || !candidate(player)) {
            return false;
        }
        return give(player, data, false);
    }

    /** 羽根を渡す（台帳・品・知らせ）。もう渡っていれば false。管理者からも。 */
    public static boolean give(ServerPlayer player, @Nullable PlayerData data, boolean delivered) {
        MinecraftServer server = player.server;
        Ledger ledger = Ledger.get(server);
        if (ledger.given()) {
            return false;
        }
        int day = ProgressionData.currentDay(server);
        ItemStack stack = stack(player, day);
        if (stack.isEmpty()) {
            return false;
        }
        ledger.assign(player.getUUID(), player.getGameProfile().getName(), day);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        StoryState.get(server).add(GIVEN);
        if (data != null) {
            data.getStory().add(HOLDER_FLAG);
            data.getStory().remove(CANDIDATE);
            data.markDirty(PlayerData.SYNC_STORY);
        }
        player.displayClientMessage(Component.translatable(delivered ? "message.amemaru.heaven_feather.delivered"
                : "message.amemaru.heaven_feather.given").withStyle(ChatFormatting.AQUA), false);
        ProgressionService.broadcast(server, Component.translatable("message.amemaru.heaven_feather.given_all", player.getDisplayName()),
                AnnouncementS2C.Kind.STORY);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 30, 0.5, 0.7, 0.5, 0.03);
        AmemaruMod.LOGGER.info("[amemaru] Noa gave the Heaven Feather to {} (day {})", player.getGameProfile().getName(), day);
        return true;
    }

    /** 羽根の品（ユニークの留め具・取引できない・受け取った人の名前と日）。 */
    public static ItemStack stack(ServerPlayer holder, int day) {
        Item item = ForgeRegistries.ITEMS.getValue(ITEM);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        AccessoryService.ensureRolled(stack, holder.getRandom());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(GearData.BOUND, true);
        CompoundTag own = new CompoundTag();
        own.putString("holder", holder.getGameProfile().getName());
        own.putInt("day", day);
        tag.put(TAG, own);
        // 受け取った人の名前と日（持ち物の説明の下に）
        CompoundTag display = stack.getOrCreateTagElement("display");
        ListTag lore = new ListTag();
        lore.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(Component.translatable("tooltip.amemaru.heaven_feather.holder",
                holder.getGameProfile().getName(), day).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.AQUA)))));
        display.put("Lore", lore);
        return stack;
    }

    /** 前夜祭のおひらき（{@link FestivalService#stop}）：まだ渡っていなければ、一番高い人に届ける（いなければ、次に入ったときに）。 */
    public static void onFestivalEnd(MinecraftServer server) {
        Ledger ledger = Ledger.get(server);
        if (ledger.given()) {
            return;
        }
        Bond top = ledger.top();
        if (top == null) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(top.who());
        if (player != null) {
            give(player, PlayerDataCapability.get(player).orElse(null), true);
        } else {
            ledger.setPending(top.who());
            ProgressionService.broadcast(server, Component.translatable("message.amemaru.heaven_feather.pending", top.name()),
                    AnnouncementS2C.Kind.STORY);
        }
    }

    /** 管理者のコマンドの一覧（親密度の上位と、羽根の持ち主）。 */
    public static List<Component> describe(MinecraftServer server) {
        Ledger ledger = Ledger.get(server);
        List<Component> out = new ArrayList<>();
        out.add(ledger.given() ? Component.translatable("commands.amemaru.heaven_feather.holder", ledger.holderName(), ledger.day())
                : Component.translatable("commands.amemaru.heaven_feather.nobody"));
        List<Bond> ranking = ledger.ranking();
        for (int i = 0; i < Math.min(5, ranking.size()); i++) {
            Bond b = ranking.get(i);
            out.add(Component.translatable("commands.amemaru.heaven_feather.rank", i + 1, b.name(), b.stage(), b.points(),
                    b.reachedTop() > 0 ? Component.translatable("commands.amemaru.heaven_feather.reached")
                            : Component.literal("")));
        }
        return out;
    }
}
