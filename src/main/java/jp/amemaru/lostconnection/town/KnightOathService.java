package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.guild.GuildData;
import jp.amemaru.lostconnection.guild.QuestService;
import jp.amemaru.lostconnection.loot.LootItemEntity;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ガルドの依頼「団員の名前」（結晶騎士団の遺品11個の回収）と、23章のユニーク「誓いの残り火（片手剣と盾）」（12月7日。Phase 8 その18の2の
 * 3つ目。{@code docs/phase8_town19.md}）。
 *
 * <p>Phase 0-A（確定）：12章のガルド「9日目 団員の名前を思い出せなくなる → 10日目 戻る」・9日目の立ち直り「騎士団の遺品を集める個人クエスト」・
 * 「19日目 旧団長剣を託す」。23章「誓いの残り火（片手剣と盾）」：見た目「深紅のマントの切れ端を巻いた古い騎士剣と、焦げたワタリガラスの紋章の
 * 盾」・固有スキル「残り火の誓い：自分のHPが30%を切ると、周りの味方のHPが少しずつ回復する」・背景「ガルドが団長だった頃の剣。15年間、鞘から
 * 抜かれなかった（今のガルドはドランの剣を使う）」・入手「物語：19日目、ガルドの依頼（騎士団の遺品11個の回収）を最初にすべて終えた人に託される」・
 * 取引不可。16章の NPCめぐり「ガルド：自分の依頼をすべて終えた人に旧団長剣を託す（ユニーク装備）。『俺の仲間の名前を、もう一度呼ばせてくれ』」。</p>
 *
 * <p>こちらで決めたこと【補完】：</p>
 * <ul>
 *   <li>依頼は9日目から（ガルドが名前を思い出せなくなる日）。ガルドに話しかけると頼まれる。遺品は11人にひとつずつ（{@link #RELICS}）。
 *       遠征の通った1〜5階にあり、その階の魔物を倒すと、依頼を受けている人にだけ落ちることがある（ふつう {@link #CHANCE_NORMAL}%・
 *       名のある魔物 {@link #CHANCE_NAMED}%・階のボスは必ず）。持っていない遺品だけが出る</li>
 *   <li>11人分をそろえてガルドと話すと、依頼を終える（いつもの報告）。最初に終えた人を、サーバーの台帳に書く（{@link Ledger}）</li>
 *   <li>剣と盾を託すのは19日目：最初に終えた人が、決戦前夜（前夜祭の最中か、おひらきのあと。中枢の扉が開いたあとも）にガルドと話すと、
 *       {@code gard/eve_oath}（{@code amemaru:ember_oath}）。そのまま前夜祭がおひらきになったら届ける（いなければ、次に入ったときに）。
 *       20日目より後に最初に終えた人には、その場で託す</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class KnightOathService {
    public static final ResourceLocation QUEST = AmemaruMod.id("knight_names");
    public static final ResourceLocation GARD = AmemaruMod.id("gard");
    public static final ResourceLocation SWORD = AmemaruMod.id("ember_oath_sword");
    public static final ResourceLocation SHIELD = AmemaruMod.id("ember_oath_shield");
    /** 依頼を受けた（本人）。 */
    public static final ResourceLocation STARTED = AmemaruMod.id("story/knight_names_started");
    /** 依頼を終えた（本人。クエストの報酬の印）。 */
    public static final ResourceLocation DONE = AmemaruMod.id("story/knight_names_done");
    /** 最初に終えた（本人）。 */
    public static final ResourceLocation FIRST_FLAG = AmemaruMod.id("story/ember_oath_first");
    /** 剣と盾を託される人（19日目。ガルドの会話を選ぶ前に付け外しする）。 */
    public static final ResourceLocation CANDIDATE = AmemaruMod.id("story/ember_oath_candidate");
    /** 剣と盾を託された（本人）。 */
    public static final ResourceLocation HOLDER_FLAG = AmemaruMod.id("story/ember_oath_holder");
    /** 剣と盾が託された（サーバー全体）。 */
    public static final ResourceLocation GIVEN = AmemaruMod.id("ch4/ember_oath_given");
    public static final ResourceLocation EVE_OATH = AmemaruMod.id("gard/eve_oath");
    /** 剣と盾を託す日（0-A 12章「19日目 旧団長剣を託す」）。 */
    public static final int DAY = 19;
    /** 依頼を頼まれる日（0-A 12章「9日目 団員の名前を思い出せなくなる」）。 */
    public static final int REQUEST_DAY = 9;
    /** 遺品の落ちる率（%）：ふつうの魔物・名のある魔物。階のボスは必ず。 */
    public static final double CHANCE_NORMAL = 5.0;
    public static final double CHANCE_NAMED = 35.0;
    /** 品の NBT（託された人の名前と日）。 */
    public static final String TAG = "EmberOath";
    /** 決戦前夜の言葉が聞ける印（どれか）。 */
    private static final List<ResourceLocation> OPEN_FLAGS = List.of(AmemaruMod.id("ch4/core_gate"), FestivalService.FLAG,
            FestivalService.DONE);

    /** 結晶騎士団の遺品（11人。遠征の通った階）。 */
    public record Relic(String key, String knight, int floor) {
        public ResourceLocation item() {
            return AmemaruMod.id("knight_relic_" + key);
        }
    }

    /** 0-A「副団長ハロルドら11人」。ハロルド・エーリク・マティアス・ヨナスは10日目の会話（gard/names_back）のまま、ほかの7人は【補完】。 */
    public static final List<Relic> RELICS = List.of(
            new Relic("oswald", "オスヴァルト", 1),
            new Relic("ilse", "イルゼ", 2),
            new Relic("klaus", "クラウス", 3),
            new Relic("dirk", "ディルク", 3),
            new Relic("jonas", "ヨナス", 4),
            new Relic("bernd", "ベルント", 4),
            new Relic("harold", "ハロルド", 5),
            new Relic("erik", "エーリク", 5),
            new Relic("matthias", "マティアス", 5),
            new Relic("cedric", "セドリック", 5),
            new Relic("anselm", "アンセルム", 5));

    /** 同じ遺品を、拾われる前に続けて落とさない（tick）。 */
    private static final long DROP_GAP = 1200L;
    private static final Map<String, Long> RECENT = new HashMap<>();

    private KnightOathService() {
    }

    // ================================================================ 台帳（サーバーにひとつ）

    /** 誓いの残り火の台帳（最初に依頼を終えた人と、剣と盾を託した人）。 */
    public static final class Ledger extends SavedData {
        private static final String NAME = "amemaru_ember_oath";
        @Nullable
        private UUID first;
        private String firstName = "";
        private int firstDay;
        @Nullable
        private UUID holder;
        private String holderName = "";
        private int day;
        /** 届ける人（おひらきのときにいなかった。入ったときに渡す）。 */
        @Nullable
        private UUID pending;

        public static Ledger get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Ledger::load, Ledger::new, NAME);
        }

        @Nullable
        public UUID first() {
            return first;
        }

        public String firstName() {
            return firstName;
        }

        public int firstDay() {
            return firstDay;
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
        public UUID pending() {
            return pending;
        }

        /** 最初に終えた人を書く（もう書いてあれば何もしない）。書いたら true。 */
        public boolean recordFirst(UUID who, String name, int day) {
            if (first != null) {
                return false;
            }
            first = who;
            firstName = name;
            firstDay = day;
            setDirty();
            return true;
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

        /** 管理者・自動テスト：台帳を空にする。 */
        public void clear() {
            first = null;
            firstName = "";
            firstDay = 0;
            holder = null;
            holderName = "";
            day = 0;
            pending = null;
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (first != null) {
                tag.putUUID("first", first);
            }
            tag.putString("first_name", firstName);
            tag.putInt("first_day", firstDay);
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
            data.first = tag.hasUUID("first") ? tag.getUUID("first") : null;
            data.firstName = tag.getString("first_name");
            data.firstDay = tag.getInt("first_day");
            data.holder = tag.hasUUID("holder") ? tag.getUUID("holder") : null;
            data.holderName = tag.getString("holder_name");
            data.day = tag.getInt("day");
            data.pending = tag.hasUUID("pending") ? tag.getUUID("pending") : null;
            return data;
        }
    }

    // ================================================================ 依頼

    /** 会話の {@code amemaru:knight_names}：依頼を受ける（受けられたら、受けた印）。 */
    public static boolean startQuest(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || data.getStory().has(STARTED)) {
            return false;
        }
        if (!QuestService.accept(player, QUEST, GARD)) {
            return false;
        }
        data.getStory().add(STARTED);
        data.markDirty(PlayerData.SYNC_STORY);
        return true;
    }

    /** 依頼を受けていて、まだ終えていないか。 */
    public static boolean active(PlayerData data) {
        GuildData.QuestProgress progress = data.getGuild().quest(QUEST);
        return progress != null && !data.getStory().has(DONE);
    }

    /** その階の遺品のうち、持っていないもの（並びの順）。 */
    public static List<Relic> missing(ServerPlayer player, int floor) {
        List<Relic> out = new ArrayList<>();
        for (Relic relic : RELICS) {
            if (relic.floor() == floor && !has(player, relic)) {
                out.add(relic);
            }
        }
        return out;
    }

    /** その遺品を持っているか。 */
    public static boolean has(ServerPlayer player, Relic relic) {
        Item item = ForgeRegistries.ITEMS.getValue(relic.item());
        return item != null && item != Items.AIR && player.getInventory().countItem(item) > 0;
    }

    /** 持っている遺品の数（11人のうち）。 */
    public static int found(ServerPlayer player) {
        int n = 0;
        for (Relic relic : RELICS) {
            if (has(player, relic)) {
                n++;
            }
        }
        return n;
    }

    /** 魔物を倒した（{@code DropService}。受け取る人ごと）。依頼を受けていれば、その階の遺品が落ちることがある。 */
    public static void onKill(AmemaruMob mob, ServerLevel level, ServerPlayer player, PlayerData data) {
        if (!active(data)) {
            return;
        }
        FloorDef floor = FloorDefs.floorAt(level, mob.position());
        if (floor == null || floor.number() < 1 || floor.number() > 5) {
            return;
        }
        double chance = mob.guardianId() != null ? CHANCE_NAMED : CHANCE_NORMAL;
        if (level.random.nextDouble() * 100.0 >= chance) {
            return;
        }
        Vec3 at = mob.dropPosition();
        grant(player, floor.number(), new Vec3(at.x, at.y + 0.5, at.z), level.random);
    }

    /** 階のボスを倒した（{@code GuildHooks#onBossDefeated}）。依頼を受けている人には、その階の遺品をひとつ必ず。 */
    public static void onBossDefeated(List<ServerPlayer> winners, int floor) {
        if (floor < 1 || floor > 5) {
            return;
        }
        for (ServerPlayer player : winners) {
            PlayerData data = PlayerDataCapability.get(player).orElse(null);
            if (data != null && active(data)) {
                grant(player, floor, null, player.getRandom());
            }
        }
    }

    /**
     * その階の、持っていない遺品をひとつ渡す（{@code at} があれば、その人だけが拾える品としてそこに落とす。なければ持ち物へ）。
     * 渡した遺品（なければ null）。自動テストからも。
     */
    @Nullable
    public static Relic grant(ServerPlayer player, int floor, @Nullable Vec3 at, RandomSource random) {
        List<Relic> list = missing(player, floor);
        long now = player.serverLevel().getGameTime();
        list.removeIf(relic -> {
            Long last = RECENT.get(player.getUUID() + relic.key());
            return at != null && last != null && now - last < DROP_GAP && now >= last;
        });
        if (list.isEmpty()) {
            return null;
        }
        Relic relic = list.get(random.nextInt(list.size()));
        ItemStack stack = relicStack(relic);
        if (stack.isEmpty()) {
            return null;
        }
        if (RECENT.size() > 1024) {
            RECENT.clear();
        }
        RECENT.put(player.getUUID() + relic.key(), now);
        if (at != null) {
            LootItemEntity.spawn(player.serverLevel(), at.x, at.y, at.z, stack, player.getUUID(), -1);
        } else if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.displayClientMessage(Component.translatable("message.amemaru.knight_relic.dropped",
                Component.translatable("item.amemaru.knight_relic_" + relic.key())).withStyle(ChatFormatting.GOLD), false);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.8F, 0.6F);
        return relic;
    }

    /** 遺品の品（その人の名前が刻まれた、取引のできない品）。 */
    public static ItemStack relicStack(Relic relic) {
        Item item = ForgeRegistries.ITEMS.getValue(relic.item());
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putBoolean(GearData.BOUND, true);
        return stack;
    }

    /** 依頼を終えた（{@code QuestService#complete}）。最初の人なら台帳に書く。20日目より後なら、その場で剣と盾を託す。 */
    public static void onQuestCompleted(ServerPlayer player, PlayerData data) {
        MinecraftServer server = player.server;
        Ledger ledger = Ledger.get(server);
        int day = ProgressionData.currentDay(server);
        if (ledger.recordFirst(player.getUUID(), player.getGameProfile().getName(), day)) {
            data.getStory().add(FIRST_FLAG);
            data.markDirty(PlayerData.SYNC_STORY);
            player.displayClientMessage(Component.translatable(day < DAY ? "message.amemaru.ember_oath.first"
                    : "message.amemaru.ember_oath.first_now").withStyle(ChatFormatting.GOLD), false);
            AmemaruMod.LOGGER.info("[amemaru] {} was the first to bring back all eleven knights' relics (day {})",
                    player.getGameProfile().getName(), day);
        }
        if (day > DAY && !ledger.given() && player.getUUID().equals(ledger.first())) {
            give(player, data, false);
        }
    }

    // ================================================================ 剣と盾を託す

    /** 決戦前夜の言葉が聞ける日か（19日目。中枢の扉が開いたか、前夜祭）。 */
    public static boolean eveOpen(MinecraftServer server) {
        if (ProgressionData.currentDay(server) != DAY) {
            return false;
        }
        StoryState state = StoryState.get(server);
        return OPEN_FLAGS.stream().anyMatch(state::has);
    }

    /** 剣と盾を託される人か（最初に依頼を終えた人で、まだ託していない）。 */
    public static boolean candidate(ServerPlayer player) {
        Ledger ledger = Ledger.get(player.server);
        return !ledger.given() && player.getUUID().equals(ledger.first());
    }

    /** ガルドの会話を選ぶ前（{@code DialogueManager}）：託される人の印を付け外しする。 */
    public static void refreshCandidate(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        boolean now = ProgressionData.currentDay(player.server) == DAY && candidate(player);
        boolean had = data.getStory().has(CANDIDATE);
        if (now && !had) {
            data.getStory().add(CANDIDATE);
            data.markDirty(PlayerData.SYNC_STORY);
        } else if (!now && had) {
            data.getStory().remove(CANDIDATE);
            data.markDirty(PlayerData.SYNC_STORY);
        }
    }

    /** 会話の {@code amemaru:ember_oath}：ガルドが剣と盾を託す（託される人だけ）。託したら true。 */
    public static boolean oath(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || !candidate(player)) {
            return false;
        }
        return give(player, data, false);
    }

    /** 剣と盾を託す（台帳・品・知らせ）。もう託していれば false。管理者からも。 */
    public static boolean give(ServerPlayer player, @Nullable PlayerData data, boolean delivered) {
        MinecraftServer server = player.server;
        Ledger ledger = Ledger.get(server);
        if (ledger.given()) {
            return false;
        }
        int day = ProgressionData.currentDay(server);
        List<ItemStack> stacks = stacks(player, day);
        if (stacks.isEmpty()) {
            return false;
        }
        ledger.assign(player.getUUID(), player.getGameProfile().getName(), day);
        for (ItemStack stack : stacks) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        StoryState.get(server).add(GIVEN);
        if (data != null) {
            data.getStory().add(HOLDER_FLAG);
            data.getStory().remove(CANDIDATE);
            data.markDirty(PlayerData.SYNC_STORY);
        }
        player.displayClientMessage(Component.translatable(delivered ? "message.amemaru.ember_oath.delivered"
                : "message.amemaru.ember_oath.given").withStyle(ChatFormatting.GOLD), false);
        ProgressionService.broadcast(server, Component.translatable("message.amemaru.ember_oath.given_all", player.getDisplayName()),
                AnnouncementS2C.Kind.STORY);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.4F, 1.4F);
        level.sendParticles(ParticleTypes.SMALL_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.6, 0.5, 0.01);
        AmemaruMod.LOGGER.info("[amemaru] Gard entrusted the Ember Oath to {} (day {})", player.getGameProfile().getName(), day);
        return true;
    }

    /** 剣と盾の品（ユニーク・決まった数値・取引できない・託された人の名前と日）。 */
    public static List<ItemStack> stacks(ServerPlayer holder, int day) {
        List<ItemStack> out = new ArrayList<>();
        for (ResourceLocation id : List.of(SWORD, SHIELD)) {
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item == null || item == Items.AIR) {
                return List.of();
            }
            ItemStack stack = new ItemStack(item);
            EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
            EquipmentDef def = snapshot.get(stack);
            if (def != null) {
                GearData.roll(stack, def, snapshot.rules(), holder.getRandom(), Rarity.UNIQUE, false, null);
            }
            CompoundTag tag = stack.getOrCreateTag();
            tag.putBoolean(GearData.BOUND, true);
            CompoundTag own = new CompoundTag();
            own.putString("holder", holder.getGameProfile().getName());
            own.putInt("day", day);
            tag.put(TAG, own);
            CompoundTag display = stack.getOrCreateTagElement("display");
            ListTag lore = new ListTag();
            lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("tooltip.amemaru.ember_oath.holder",
                    holder.getGameProfile().getName(), day).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GOLD)))));
            display.put("Lore", lore);
            out.add(stack);
        }
        return out;
    }

    /** 前夜祭のおひらき（{@link FestivalService#stop}）：19日目からなら、最初に終えた人に、まだ託していなければ届ける。 */
    public static void onFestivalEnd(MinecraftServer server) {
        if (ProgressionData.currentDay(server) >= DAY) {
            deliver(server);
        }
    }

    /** 進行日が変わった（{@code ProgressionService}）：20日目になって、まだ託していなければ届ける。 */
    public static void onDayChanged(MinecraftServer server, int now) {
        if (now > DAY) {
            deliver(server);
        }
    }

    private static void deliver(MinecraftServer server) {
        Ledger ledger = Ledger.get(server);
        if (ledger.given() || ledger.first() == null) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(ledger.first());
        if (player != null) {
            give(player, PlayerDataCapability.get(player).orElse(null), true);
        } else if (!ledger.first().equals(ledger.pending())) {
            ledger.setPending(ledger.first());
            ProgressionService.broadcast(server, Component.translatable("message.amemaru.ember_oath.pending", ledger.firstName()),
                    AnnouncementS2C.Kind.STORY);
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        Ledger ledger = Ledger.get(player.server);
        if (!ledger.given() && player.getUUID().equals(ledger.pending())) {
            give(player, PlayerDataCapability.get(player).orElse(null), true);
        }
    }

    /** 管理者：台帳と物語の印を消す（渡した品は消さない）。 */
    public static void reset(MinecraftServer server) {
        Ledger.get(server).clear();
        StoryState.get(server).remove(GIVEN);
        RECENT.clear();
    }

    /** 管理者のコマンドの一覧（最初に終えた人・持ち主・入っている人の遺品の数）。 */
    public static List<Component> describe(MinecraftServer server) {
        Ledger ledger = Ledger.get(server);
        List<Component> out = new ArrayList<>();
        out.add(ledger.given() ? Component.translatable("commands.amemaru.ember_oath.holder", ledger.holderName(), ledger.day())
                : Component.translatable("commands.amemaru.ember_oath.nobody"));
        out.add(ledger.first() != null ? Component.translatable("commands.amemaru.ember_oath.first", ledger.firstName(), ledger.firstDay())
                : Component.translatable("commands.amemaru.ember_oath.no_first"));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataCapability.get(player).orElse(null);
            if (data != null && (active(data) || data.getStory().has(DONE))) {
                out.add(Component.translatable("commands.amemaru.ember_oath.relics", player.getGameProfile().getName(),
                        data.getStory().has(DONE) ? RELICS.size() : found(player), RELICS.size()));
            }
        }
        return out;
    }
}
