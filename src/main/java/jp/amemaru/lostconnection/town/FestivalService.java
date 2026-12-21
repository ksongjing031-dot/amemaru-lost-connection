package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.connection.ConnectionActions;
import jp.amemaru.lostconnection.guild.GuildState;
import jp.amemaru.lostconnection.item.Looks;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.FestivalS2C;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 19日目の前夜祭「結びの夜」（12月7日。Phase 0-A 16章の19日目「4 前夜祭『結びの夜』／5 大結晶前でガルドの演説、役割の発表／
 * 6 解散。ログアウト時にリリアの一言『おやすみなさい。明日、待っています』」と、前夜祭の催し）。四門を突破できなかった場合も開く。
 *
 * <p>管理者が {@code event start festival} でひらき、{@code event stop festival} でおひらき（解散）にする（{@code admin/EventCommands}）。あいだの出しもの
 * （記念撮影・ガルドの演説・共同事業の締め切り）は {@code /amemaru admin festival …} で、好きなときに。</p>
 *
 * <ul>
 *   <li>屋台通り：決戦用の料理（{@link RestaurantRules.Dish#festival()}）を作れる。料理は、持ったままほかの人を右クリックすると
 *       1つ渡せる（しゃがむとノットを渡す画面）【補完】</li>
 *   <li>職人の夜なべ：修理・強化・厳選の依頼の CP が2倍（{@link #cpMultiplier}）</li>
 *   <li>最後の釣り大会・特別ルーレット：景品は前夜祭だけの見た目の品（ルーレットで当たると「結びの夜の鉢巻」、数字の一点で当てると
 *       「結びの夜の羽織」、釣り大会の上位3人に「結びの夜の釣り羽織」。一人ひとつずつ）【補完】</li>
 *   <li>記念撮影：合図の数秒後、大結晶の前にいる人の画面で、飾りを隠して写真を撮る（写真はその人のスクリーンショットに残る）。
 *       写った人には、写った人の名前を書いた「結びの夜の記念写真」【補完】</li>
 *   <li>共同事業の締め切り：「大結晶の強化」の寄付を締め切る。目標に届いていれば、その場で完成させ、大結晶が満開になる
 *       （物語の印 {@link #BLOOM}。大結晶のまわりに花びらと光）。おひらきのときに、まだなら締め切る</li>
 *   <li>役割登録：ガルドの会話で本隊・防衛隊・支援隊を選ぶ（{@link BattleRoster}。あとから入れ替えられる）。ガルドの演説を見終えた人に、
 *       役割の発表（それぞれの役割の人数と名前・自分の役割）</li>
 *   <li>縁帳の見返し：今夜だけ、結び札を {@link #THANKS_LIMIT} 枚まで贈れる【補完】</li>
 *   <li>盛り上げ：料理を渡す・決戦の料理を作る・依頼を受ける・結び札を贈る・ルーレットと釣り大会に出る・記念撮影に写ると増える
 *       （23章の「祭りの灯籠：前夜祭で最も街を盛り上げた人に贈られる」に使う）【補完】</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class FestivalService {
    public static final String EVENT_ID = "festival";
    /** 前夜祭の日（Phase 0-A 16章：19日目）。 */
    public static final int DAY = 19;
    /** 前夜祭の最中（サーバー全体の物語の印）。 */
    public static final ResourceLocation FLAG = AmemaruMod.id("ch4/festival");
    /** おひらきになった。 */
    public static final ResourceLocation DONE = AmemaruMod.id("ch4/festival_done");
    /** 大結晶が満開になった（共同事業「大結晶の強化」が目標に届いた）。 */
    public static final ResourceLocation BLOOM = AmemaruMod.id("ch4/crystal_bloom");
    /** 共同事業⑦「大結晶の強化」。 */
    public static final ResourceLocation CRYSTAL_PROJECT = AmemaruMod.id("crystal");
    /** ガルドの演説（大結晶の前。役割の発表の前置き）。 */
    public static final ResourceLocation SPEECH = AmemaruMod.id("town/festival_speech");
    /** 今夜だけの結び札の枚数（いつもは1日3枚）。 */
    public static final int THANKS_LIMIT = 10;
    /** 記念撮影に写る範囲（大結晶の真ん中からのブロック）。 */
    public static final double PHOTO_RANGE = 40.0;
    /** 記念撮影の合図から撮るまで（秒）。 */
    public static final int PHOTO_SECONDS = 5;
    /** 記念写真の裏に書く名前の数（それより多ければ「ほか○人」）。 */
    public static final int PHOTO_NAMES = 20;
    /** 花火と花びらが見える範囲。 */
    public static final double VIEW_RANGE = 96.0;

    // 盛り上げの点と、一人が前夜祭のあいだに数えられる回数【補完】
    static final int CHEER_HAND_FESTIVAL = 3;
    static final int CHEER_HAND_DISH = 1;
    /** 同じ相手に渡して数えるのは、この回数まで。 */
    static final int HAND_SAME_TARGET = 3;
    static final int CHEER_COOK = 1;
    static final int COOK_CAP = 10;
    static final int CHEER_COMMISSION = 2;
    static final int CHEER_THANKS = 1;
    static final int CHEER_ROULETTE = 1;
    static final int ROULETTE_CAP = 5;
    static final int CHEER_FISHING = 1;
    static final int CHEER_FISHING_TOP = 2;
    static final int CHEER_PHOTO = 2;

    /** 前夜祭の見た目の品（名前の言語キーの末尾・革の品・色）。 */
    public enum Look {
        BAND("band", Items.LEATHER_HELMET, 0xB8342C),
        HAORI("haori", Items.LEATHER_CHESTPLATE, 0x2B2F5C),
        FISHING_HAORI("fishing_haori", Items.LEATHER_CHESTPLATE, 0x2F6F8F);

        private final String id;
        private final net.minecraft.world.item.Item item;
        private final int color;

        Look(String id, net.minecraft.world.item.Item item, int color) {
            this.id = id;
            this.item = item;
            this.color = color;
        }

        public String id() {
            return id;
        }

        public String nameKey() {
            return "festival.amemaru.look." + id;
        }

        @Nullable
        static Look byId(String id) {
            for (Look look : values()) {
                if (look.id.equals(id)) {
                    return look;
                }
            }
            return null;
        }

        /** 渡す品（見た目の服にして、前夜祭の景品の一行を足す）。 */
        public ItemStack stack() {
            ItemStack stack = new ItemStack(item);
            Looks.dress(stack, nameKey(), color);
            CompoundTag display = stack.getOrCreateTagElement("display");
            ListTag lore = display.getList("Lore", Tag.TAG_STRING);
            lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("festival.amemaru.look_lore")
                    .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)))));
            display.put("Lore", lore);
            stack.getOrCreateTag().putString("AmemaruFestivalLook", id);
            return stack;
        }
    }

    private FestivalService() {
    }

    // ================================================================ 台帳

    /** 前夜祭の台帳（サーバー全体）。 */
    public static final class Ledger extends SavedData {
        private static final String NAME = "amemaru_festival";
        boolean on;
        int held;
        /** 自動でおひらきにする時刻（実時間のミリ秒。0 ＝ 管理者が止めるまで）。 */
        long endMillis;
        /** 共同事業の締め切りを済ませた。 */
        boolean closed;
        int photos;
        final Map<UUID, Integer> cheer = new LinkedHashMap<>();
        final Map<UUID, String> names = new HashMap<>();
        /** 前夜祭に来た人（ひらいていた間に入っていた人）。 */
        final Set<UUID> joined = new LinkedHashSet<>();
        /** もらった見た目の品（人 → 品の ID）。一人ひとつずつ。 */
        final Map<UUID, Set<String>> looks = new HashMap<>();
        /** いない間に預かっている見た目の品。 */
        final Map<UUID, List<String>> pending = new HashMap<>();
        /** 回数の上限を数える（「人|種類」→ 回数）。 */
        final Map<String, Integer> counts = new HashMap<>();
        /** 記念撮影の合図の、撮る時刻（ゲームの時刻。0 ＝ 合図なし。保存しない）。 */
        long photoAt;
        /** 12月7日：「祭りの灯籠」を贈った人（23章。運営からの授与）と、いない間に預かっている人。 */
        @Nullable
        UUID lantern;
        String lanternName = "";
        int lanternDay;
        @Nullable
        UUID lanternPending;

        public static Ledger get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Ledger::load, Ledger::new, NAME);
        }

        public boolean on() {
            return on;
        }

        public int held() {
            return held;
        }

        public boolean closed() {
            return closed;
        }

        public int photos() {
            return photos;
        }

        public int cheer(UUID who) {
            return cheer.getOrDefault(who, 0);
        }

        /** 「祭りの灯籠」を贈ったか（預けているときも）。 */
        public boolean lanternGiven() {
            return lantern != null;
        }

        public String lanternName() {
            return lanternName;
        }

        public Set<UUID> joined() {
            return Set.copyOf(joined);
        }

        /** 盛り上げの順（多い順。同じなら先に増えた順）。 */
        public List<Map.Entry<UUID, Integer>> ranking() {
            List<Map.Entry<UUID, Integer>> list = new ArrayList<>(cheer.entrySet());
            list.sort(Map.Entry.<UUID, Integer>comparingByValue().reversed());
            return list;
        }

        public String name(UUID who) {
            return names.getOrDefault(who, who.toString().substring(0, 8));
        }

        public boolean hasLook(UUID who, Look look) {
            return looks.getOrDefault(who, Set.of()).contains(look.id());
        }

        int count(UUID who, String kind) {
            return counts.getOrDefault(who + "|" + kind, 0);
        }

        void addCount(UUID who, String kind) {
            counts.merge(who + "|" + kind, 1, Integer::sum);
            setDirty();
        }

        /** 管理者・自動テスト：すべて消す。 */
        public void clear() {
            on = false;
            held = 0;
            endMillis = 0;
            closed = false;
            photos = 0;
            photoAt = 0;
            cheer.clear();
            names.clear();
            joined.clear();
            looks.clear();
            pending.clear();
            counts.clear();
            lantern = null;
            lanternName = "";
            lanternDay = 0;
            lanternPending = null;
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("on", on);
            tag.putInt("held", held);
            tag.putLong("endMillis", endMillis);
            tag.putBoolean("closed", closed);
            tag.putInt("photos", photos);
            CompoundTag c = new CompoundTag();
            cheer.forEach((who, n) -> c.putInt(who.toString(), n));
            tag.put("cheer", c);
            CompoundTag n = new CompoundTag();
            names.forEach((who, name) -> n.putString(who.toString(), name));
            tag.put("names", n);
            ListTag j = new ListTag();
            for (UUID who : joined) {
                j.add(StringTag.valueOf(who.toString()));
            }
            tag.put("joined", j);
            CompoundTag l = new CompoundTag();
            looks.forEach((who, set) -> {
                ListTag one = new ListTag();
                set.forEach(id -> one.add(StringTag.valueOf(id)));
                l.put(who.toString(), one);
            });
            tag.put("looks", l);
            CompoundTag p = new CompoundTag();
            pending.forEach((who, list) -> {
                ListTag one = new ListTag();
                list.forEach(id -> one.add(StringTag.valueOf(id)));
                p.put(who.toString(), one);
            });
            tag.put("pending", p);
            CompoundTag k = new CompoundTag();
            counts.forEach(k::putInt);
            tag.put("counts", k);
            if (lantern != null) {
                tag.putUUID("lantern", lantern);
            }
            tag.putString("lantern_name", lanternName);
            tag.putInt("lantern_day", lanternDay);
            if (lanternPending != null) {
                tag.putUUID("lantern_pending", lanternPending);
            }
            return tag;
        }

        static Ledger load(CompoundTag tag) {
            Ledger data = new Ledger();
            data.on = tag.getBoolean("on");
            data.held = tag.getInt("held");
            data.endMillis = tag.getLong("endMillis");
            data.closed = tag.getBoolean("closed");
            data.photos = tag.getInt("photos");
            CompoundTag c = tag.getCompound("cheer");
            for (String key : c.getAllKeys()) {
                UUID who = parse(key);
                if (who != null) {
                    data.cheer.put(who, c.getInt(key));
                }
            }
            CompoundTag n = tag.getCompound("names");
            for (String key : n.getAllKeys()) {
                UUID who = parse(key);
                if (who != null) {
                    data.names.put(who, n.getString(key));
                }
            }
            for (Tag t : tag.getList("joined", Tag.TAG_STRING)) {
                UUID who = parse(t.getAsString());
                if (who != null) {
                    data.joined.add(who);
                }
            }
            CompoundTag l = tag.getCompound("looks");
            for (String key : l.getAllKeys()) {
                UUID who = parse(key);
                if (who != null) {
                    Set<String> set = new HashSet<>();
                    for (Tag t : l.getList(key, Tag.TAG_STRING)) {
                        set.add(t.getAsString());
                    }
                    data.looks.put(who, set);
                }
            }
            CompoundTag p = tag.getCompound("pending");
            for (String key : p.getAllKeys()) {
                UUID who = parse(key);
                if (who != null) {
                    List<String> list = new ArrayList<>();
                    for (Tag t : p.getList(key, Tag.TAG_STRING)) {
                        list.add(t.getAsString());
                    }
                    data.pending.put(who, list);
                }
            }
            CompoundTag k = tag.getCompound("counts");
            for (String key : k.getAllKeys()) {
                data.counts.put(key, k.getInt(key));
            }
            data.lantern = tag.hasUUID("lantern") ? tag.getUUID("lantern") : null;
            data.lanternName = tag.getString("lantern_name");
            data.lanternDay = tag.getInt("lantern_day");
            data.lanternPending = tag.hasUUID("lantern_pending") ? tag.getUUID("lantern_pending") : null;
            return data;
        }
    }

    @Nullable
    private static UUID parse(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ================================================================ ひらく・おひらき

    public static boolean running(MinecraftServer server) {
        return Ledger.get(server).on;
    }

    /** おひらきのあと、その日のうち（ログアウトのときのリリアの一言）。 */
    public static boolean farewell(MinecraftServer server) {
        return !running(server) && StoryState.get(server).has(DONE) && ProgressionData.currentDay(server) <= DAY;
    }

    /**
     * 前夜祭をひらく。{@code minutes} が 0 なら、管理者がおひらきにするまで。{@code anyDay} でなければ、{@link #DAY} 日目から。
     * もうひらいている・まだその日でなければ false。
     */
    public static boolean start(MinecraftServer server, int minutes, boolean anyDay) {
        Ledger data = Ledger.get(server);
        if (data.on || (!anyDay && ProgressionData.currentDay(server) < DAY)) {
            return false;
        }
        data.on = true;
        data.held++;
        data.endMillis = minutes > 0 ? System.currentTimeMillis() + minutes * 60_000L : 0L;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            join(data, player);
        }
        data.setDirty();
        StoryState state = StoryState.get(server);
        state.add(FLAG);
        state.remove(DONE);
        int day = ProgressionData.currentDay(server);
        GuildState.get(server).chronicle(day, System.currentTimeMillis(), "chronicle.amemaru.festival_start", List.of());
        broadcast(server, Component.translatable("festival.amemaru.start").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.translatable("festival.amemaru.start2", THANKS_LIMIT).withStyle(ChatFormatting.LIGHT_PURPLE));
        titleAll(server, Component.translatable("festival.amemaru.title").withStyle(ChatFormatting.GOLD),
                Component.translatable("festival.amemaru.subtitle").withStyle(ChatFormatting.YELLOW));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.MASTER, 0.8F, 1.2F);
        }
        fireworks(server, 6);
        syncAll(server);
        // 12月21日：16日目から募った「結びの祭り」の出し物の一覧
        jp.amemaru.lostconnection.town.events.ProgramService.onFestivalStart(server);
        AmemaruMod.LOGGER.info("[amemaru][festival] started (#{}, {} minutes)", data.held, minutes);
        return true;
    }

    /** おひらき（解散）。まだなら共同事業を締め切る。ひらいていなければ false。 */
    public static boolean stop(MinecraftServer server) {
        Ledger data = Ledger.get(server);
        if (!data.on) {
            return false;
        }
        if (!data.closed) {
            deadline(server);
        }
        // 12月7日：23章のユニーク。前夜祭で最も街を盛り上げた人に「祭りの灯籠」（まだ贈っていなければ）・ノアとの親密度が一番高い人に
        // 「天門の羽根」（まだ渡っていなければ）
        if (!data.lanternGiven()) {
            awardLantern(server, null);
        }
        NoaFeatherService.onFestivalEnd(server);
        // ガルドの依頼を最初に終えた人に「誓いの残り火」（まだ託していなければ）
        KnightOathService.onFestivalEnd(server);
        data.on = false;
        data.endMillis = 0;
        data.photoAt = 0;
        data.setDirty();
        StoryState state = StoryState.get(server);
        state.remove(FLAG);
        state.add(DONE);
        int day = ProgressionData.currentDay(server);
        GuildState.get(server).chronicle(day, System.currentTimeMillis(), "chronicle.amemaru.festival_done",
                List.of(String.valueOf(data.joined.size())));
        broadcast(server, Component.translatable("festival.amemaru.end", data.joined.size()).withStyle(ChatFormatting.GOLD));
        titleAll(server, Component.translatable("festival.amemaru.end_title").withStyle(ChatFormatting.GOLD),
                Component.translatable("festival.amemaru.end_subtitle").withStyle(ChatFormatting.YELLOW));
        fireworks(server, 10);
        syncAll(server);
        AmemaruMod.LOGGER.info("[amemaru][festival] finished ({} joined)", data.joined.size());
        return true;
    }

    private static void join(Ledger data, ServerPlayer player) {
        if (player instanceof FakePlayer) {
            return;
        }
        data.joined.add(player.getUUID());
        data.names.put(player.getUUID(), player.getGameProfile().getName());
        data.setDirty();
    }

    // ================================================================ 共同事業の締め切り・満開

    /**
     * 共同事業「大結晶の強化」の寄付を締め切る（{@link ProjectService#closeDonations}）。目標に届いていれば、大結晶が満開になる。
     *
     * @return 満開になった（もうなっていた）なら true
     */
    public static boolean deadline(MinecraftServer server) {
        Ledger data = Ledger.get(server);
        ProjectDef def = ProjectDefs.get(CRYSTAL_PROJECT);
        data.closed = true;
        data.setDirty();
        if (def == null) {
            return false;
        }
        boolean reached = ProjectService.closeDonations(server, def);
        if (reached) {
            broadcast(server, Component.translatable("festival.amemaru.deadline.bloom", def.shortName()).withStyle(ChatFormatting.GOLD));
            bloom(server);
        } else {
            broadcast(server, Component.translatable("festival.amemaru.deadline.short", def.shortName()).withStyle(ChatFormatting.AQUA));
        }
        return reached;
    }

    /** 大結晶が満開になる（物語の印・知らせ・花火）。もう満開なら何もしない。 */
    public static void bloom(MinecraftServer server) {
        StoryState state = StoryState.get(server);
        if (state.has(BLOOM)) {
            return;
        }
        state.add(BLOOM);
        GuildState.get(server).chronicle(ProgressionData.currentDay(server), System.currentTimeMillis(), "chronicle.amemaru.crystal_bloom",
                List.of());
        titleAll(server, Component.translatable("festival.amemaru.deadline.bloom_title").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable("festival.amemaru.deadline.bloom_subtitle").withStyle(ChatFormatting.YELLOW));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.MASTER, 1.0F, 1.0F);
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.6F, 1.2F);
        }
        Optional<Vec3> at = MessageBoardService.crystal(server);
        if (at.isPresent()) {
            ServerLevel level = server.overworld();
            Vec3 c = at.get();
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(c) <= VIEW_RANGE * VIEW_RANGE) {
                    level.sendParticles(player, ParticleTypes.CHERRY_LEAVES, true, c.x, c.y + 4.0, c.z, 160, 4.0, 5.0, 4.0, 0.02);
                    level.sendParticles(player, ParticleTypes.END_ROD, true, c.x, c.y + 4.0, c.z, 80, 2.5, 6.0, 2.5, 0.08);
                }
            }
        }
        fireworks(server, 8);
        syncAll(server);
    }

    /** 満開の大結晶のまわりに、花びらと光（1秒に2回。近くの人だけ）。 */
    private static void bloomAmbient(MinecraftServer server) {
        Optional<Vec3> at = MessageBoardService.crystal(server);
        if (at.isEmpty()) {
            return;
        }
        ServerLevel level = server.overworld();
        Vec3 c = at.get();
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(c) <= 64.0 * 64.0) {
                level.sendParticles(player, ParticleTypes.CHERRY_LEAVES, false, c.x, c.y + 6.0, c.z, 6, 3.5, 4.0, 3.5, 0.0);
                level.sendParticles(player, ParticleTypes.END_ROD, false, c.x, c.y + 3.0, c.z, 2, 1.6, 5.0, 1.6, 0.01);
            }
        }
    }

    // ================================================================ 記念撮影

    /** 記念撮影の合図を出す（{@code seconds} 秒後に撮る）。前夜祭の最中でない・もう合図を出していれば false。 */
    public static boolean photo(MinecraftServer server, int seconds) {
        Ledger data = Ledger.get(server);
        if (!data.on || data.photoAt > 0) {
            return false;
        }
        int s = Math.max(3, Math.min(30, seconds));
        data.photoAt = server.overworld().getGameTime() + s * 20L;
        broadcast(server, Component.translatable("festival.amemaru.photo.call", s).withStyle(ChatFormatting.YELLOW));
        Optional<Vec3> at = MessageBoardService.crystal(server);
        CompoundTag tag = new CompoundTag();
        tag.putInt("seconds", s);
        for (ServerPlayer player : server.overworld().players()) {
            if (at.isEmpty() || player.distanceToSqr(at.get()) <= (PHOTO_RANGE + 24.0) * (PHOTO_RANGE + 24.0)) {
                ModNetwork.sendTo(player, new FestivalS2C("photo", tag));
            }
        }
        return true;
    }

    /** 撮る：大結晶の前にいる人に、記念写真を渡す。写った人の数。 */
    public static int shoot(MinecraftServer server) {
        Ledger data = Ledger.get(server);
        data.photoAt = 0;
        Optional<Vec3> at = MessageBoardService.crystal(server);
        List<ServerPlayer> in = new ArrayList<>();
        for (ServerPlayer player : server.overworld().players()) {
            if (player.isSpectator() || player instanceof FakePlayer) {
                continue;
            }
            if (at.isEmpty() || player.distanceToSqr(at.get()) <= PHOTO_RANGE * PHOTO_RANGE) {
                in.add(player);
            }
        }
        if (in.isEmpty()) {
            broadcast(server, Component.translatable("festival.amemaru.photo.nobody").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        in.sort(Comparator.comparing(p -> p.getGameProfile().getName().toLowerCase(java.util.Locale.ROOT)));
        List<String> names = new ArrayList<>();
        for (ServerPlayer p : in) {
            names.add(p.getGameProfile().getName());
        }
        data.photos++;
        data.setDirty();
        int day = ProgressionData.currentDay(server);
        for (ServerPlayer player : in) {
            ItemStack keepsake = photoItem(day, data.photos, names);
            if (!player.getInventory().add(keepsake)) {
                player.drop(keepsake, false);
            }
            cheer(player, CHEER_PHOTO);
        }
        GuildState.get(server).chronicle(day, System.currentTimeMillis(), "chronicle.amemaru.festival_photo",
                List.of(String.valueOf(in.size())));
        broadcast(server, Component.translatable("festival.amemaru.photo.done", in.size()).withStyle(ChatFormatting.GOLD));
        fireworks(server, 4);
        return in.size();
    }

    /** 記念写真（写った人の名前を裏に書いた紙）。 */
    public static ItemStack photoItem(int day, int number, List<String> names) {
        ItemStack stack = new ItemStack(Items.PAPER);
        CompoundTag display = stack.getOrCreateTagElement("display");
        display.putString("Name", Component.Serializer.toJson(Component.translatable("festival.amemaru.photo.item")
                .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GOLD))));
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("festival.amemaru.photo.lore_when", day)
                .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.YELLOW)))));
        int shown = Math.min(PHOTO_NAMES, names.size());
        StringBuilder line = new StringBuilder();
        int inLine = 0;
        for (int i = 0; i < shown; i++) {
            if (inLine > 0) {
                line.append("・");
            }
            line.append(names.get(i));
            if (++inLine == 4 || i == shown - 1) {
                String text = line.toString();
                lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(text)
                        .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.WHITE)))));
                line.setLength(0);
                inLine = 0;
            }
        }
        if (names.size() > shown) {
            lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("festival.amemaru.photo.lore_more", names.size() - shown)
                    .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))));
        }
        display.put("Lore", lore);
        CompoundTag mark = stack.getOrCreateTagElement("AmemaruFestivalPhoto");
        mark.putInt("number", number);
        mark.putInt("day", day);
        mark.putInt("count", names.size());
        return stack;
    }

    // ================================================================ ガルドの演説と、役割の発表

    /** ガルドの演説を、入っている人の画面で流す（見終えた人に、役割の発表）。流した人の数。 */
    public static int speech(MinecraftServer server) {
        int n = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player instanceof FakePlayer || StoryEventManager.isPlaying(player)) {
                continue;
            }
            if (StoryEventManager.play(player, SPEECH, false)) {
                n++;
            }
        }
        return n;
    }

    /** 演出を見終えた（{@code StoryEventManager}）：ガルドの演説なら、役割の発表を送る。 */
    public static void onSceneFinished(ServerPlayer player, ResourceLocation event, boolean replay) {
        if (SPEECH.equals(event)) {
            announceRoles(player);
        }
    }

    /** 役割の発表（それぞれの役割の人数と名前・自分の役割）。 */
    public static void announceRoles(ServerPlayer player) {
        BattleRoster roster = BattleRoster.get(player.server);
        player.sendSystemMessage(Component.translatable("festival.amemaru.roles.head").withStyle(ChatFormatting.GOLD));
        for (BattleRoster.Role role : BattleRoster.Role.values()) {
            List<String> members = roster.members(role);
            player.sendSystemMessage(Component.translatable("festival.amemaru.roles.line", Component.translatable(role.key()),
                    Component.translatable(role.key() + ".desc"), members.size(), names(members, 10)).withStyle(ChatFormatting.YELLOW));
        }
        BattleRoster.Role mine = roster.role(player.getUUID());
        player.sendSystemMessage(mine == null ? Component.translatable("festival.amemaru.roles.mine_none").withStyle(ChatFormatting.AQUA)
                : Component.translatable("festival.amemaru.roles.mine", Component.translatable(mine.key())).withStyle(ChatFormatting.AQUA));
    }

    /** 名前を「・」でつなぐ（max 人まで。それより多ければ「ほか○人」）。 */
    static MutableComponent names(List<String> names, int max) {
        if (names.isEmpty()) {
            return Component.literal("―");
        }
        MutableComponent out = Component.literal(String.join("・", names.subList(0, Math.min(max, names.size()))));
        if (names.size() > max) {
            out.append(Component.literal("・")).append(Component.translatable("festival.amemaru.roles.more", names.size() - max));
        }
        return out;
    }

    /** 決戦の役割を決める（ガルドの会話の {@code amemaru:battle_roster}）。 */
    public static void setRole(ServerPlayer player, @Nullable BattleRoster.Role role) {
        BattleRoster roster = BattleRoster.get(player.server);
        boolean changed = roster.setRole(player.getUUID(), player.getGameProfile().getName(), role);
        if (role == null) {
            player.sendSystemMessage(Component.translatable("festival.amemaru.roster.role_cleared").withStyle(ChatFormatting.GRAY));
        } else if (!changed) {
            player.sendSystemMessage(Component.translatable("festival.amemaru.roster.role_same", Component.translatable(role.key()))
                    .withStyle(ChatFormatting.GRAY));
        } else {
            player.sendSystemMessage(Component.translatable("festival.amemaru.roster.role_set", Component.translatable(role.key()),
                    Component.translatable(role.key() + ".desc"), roster.roleCounts().get(role)).withStyle(ChatFormatting.GOLD));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        sync(player);
    }

    /** 四門の担当を決める（{@code auto} なら、いちばん人の少ない門）。 */
    public static void setGate(ServerPlayer player, String gate) {
        BattleRoster roster = BattleRoster.get(player.server);
        String want = "auto".equals(gate) ? roster.smallestGate() : gate;
        if (!BattleRoster.GATES.contains(want)) {
            return;
        }
        boolean changed = roster.setGate(player.getUUID(), player.getGameProfile().getName(), want);
        Component name = gateName(want);
        if (!changed) {
            player.sendSystemMessage(Component.translatable("festival.amemaru.roster.gate_same", name).withStyle(ChatFormatting.GRAY));
        } else {
            player.sendSystemMessage(Component.translatable("festival.amemaru.roster.gate_set", name, roster.gateCounts().get(want))
                    .withStyle(ChatFormatting.GOLD));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 0.8F, 1.1F);
        }
        sync(player);
    }

    /** 門の名前（19階のボスの四門と同じ）。 */
    public static Component gateName(String gate) {
        return Component.translatable("boss.amemaru.gate_core.gate." + gate);
    }

    /** 会話の差しこみ：{@code {battle_role}}（決戦の役割）・{@code {battle_gate}}（四門の担当）。 */
    public static String fill(ServerPlayer player, String text) {
        if (!text.contains("{battle_")) {
            return text;
        }
        BattleRoster roster = BattleRoster.get(player.server);
        BattleRoster.Role role = roster.role(player.getUUID());
        String gate = roster.gate(player.getUUID());
        return text.replace("{battle_role}", Component.translatable(role == null ? "festival.amemaru.role.none" : role.key()).getString())
                .replace("{battle_gate}", gate.isEmpty() ? Component.translatable("festival.amemaru.role.none").getString()
                        : gateName(gate).getString());
    }

    // ================================================================ 盛り上げ

    /** 盛り上げを足す（前夜祭の最中だけ）。 */
    public static void cheer(ServerPlayer player, int points) {
        if (points <= 0) {
            return;
        }
        Ledger data = Ledger.get(player.server);
        if (!data.on) {
            return;
        }
        join(data, player);
        data.cheer.merge(player.getUUID(), points, Integer::sum);
        data.setDirty();
        player.displayClientMessage(Component.translatable("festival.amemaru.cheer", points, data.cheer(player.getUUID()))
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        sync(player);
    }

    /** 回数に上限のある盛り上げ（{@code kind} ごとに cap 回まで）。 */
    private static void cheerCapped(ServerPlayer player, String kind, int cap, int points) {
        Ledger data = Ledger.get(player.server);
        if (!data.on || data.count(player.getUUID(), kind) >= cap) {
            return;
        }
        data.addCount(player.getUUID(), kind);
        cheer(player, points);
    }

    /** 決戦の料理を作った（{@link RestaurantService#cook}）。 */
    static void onCooked(ServerPlayer player) {
        cheerCapped(player, "cook", COOK_CAP, CHEER_COOK);
    }

    /** 結び札を贈った（{@code ConnectionActionsHandler#sendThanks}）。 */
    public static void onThanks(ServerPlayer player) {
        cheer(player, CHEER_THANKS);
    }

    /** CP の行動（{@code ConnectionService#award}）：修理・強化・厳選の依頼なら盛り上げ。 */
    public static void onAward(ServerPlayer player, ResourceLocation action, int times) {
        if (doubled(action)) {
            cheer(player, CHEER_COMMISSION * Math.max(1, times));
        }
    }

    /** 職人の夜なべ：前夜祭の間は、修理・強化・厳選の依頼の CP が2倍。 */
    public static double cpMultiplier(MinecraftServer server, ResourceLocation action) {
        return doubled(action) && running(server) ? 2.0 : 1.0;
    }

    static boolean doubled(ResourceLocation action) {
        return ConnectionActions.REPAIR_FOR_OTHER.equals(action) || ConnectionActions.REFINE_COMMISSION.equals(action);
    }

    /** 今夜の結び札の枚数（前夜祭の間は {@link #THANKS_LIMIT}）。 */
    public static int thanksLimit(MinecraftServer server, int normal) {
        return running(server) ? Math.max(normal, THANKS_LIMIT) : normal;
    }

    // ================================================================ 特別ルーレット・最後の釣り大会

    /** ルーレットの1回が決まった（{@code CasinoService#settleOne}）。 */
    public static void onRoulette(ServerPlayer player, boolean won, boolean straight) {
        Ledger data = Ledger.get(player.server);
        if (!data.on) {
            return;
        }
        cheerCapped(player, "roulette", ROULETTE_CAP, CHEER_ROULETTE);
        if (straight && !data.hasLook(player.getUUID(), Look.HAORI)) {
            give(player, Look.HAORI, "festival.amemaru.prize.roulette_haori");
        }
        if (won && !data.hasLook(player.getUUID(), Look.BAND)) {
            give(player, Look.BAND, "festival.amemaru.prize.roulette_band");
        }
    }

    /** 釣り大会が始まった：前夜祭の最中なら「最後の釣り大会」の知らせ。 */
    public static void onTournamentStart(MinecraftServer server) {
        if (running(server)) {
            broadcast(server, Component.translatable("festival.amemaru.fishing.last", Component.translatable(Look.FISHING_HAORI.nameKey()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** 釣り大会が終わった：前夜祭の最中なら、上位3人に釣り羽織（いなければ、次に入ったときに）。釣った人に盛り上げ。 */
    public static void onTournamentFinished(MinecraftServer server, List<UUID> ranking, List<UUID> anglers) {
        Ledger data = Ledger.get(server);
        if (!data.on) {
            return;
        }
        for (UUID who : anglers) {
            ServerPlayer player = server.getPlayerList().getPlayer(who);
            if (player != null) {
                cheer(player, CHEER_FISHING + (ranking.indexOf(who) >= 0 && ranking.indexOf(who) < 3 ? CHEER_FISHING_TOP : 0));
            }
        }
        for (int i = 0; i < Math.min(3, ranking.size()); i++) {
            UUID who = ranking.get(i);
            if (data.hasLook(who, Look.FISHING_HAORI)) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(who);
            if (player != null) {
                give(player, Look.FISHING_HAORI, "festival.amemaru.fishing.prize", i + 1);
            } else {
                data.looks.computeIfAbsent(who, k -> new HashSet<>()).add(Look.FISHING_HAORI.id());
                data.pending.computeIfAbsent(who, k -> new ArrayList<>()).add(Look.FISHING_HAORI.id());
                data.setDirty();
            }
        }
    }

    /** 見た目の品を渡す（一人ひとつずつ）。 */
    private static void give(ServerPlayer player, Look look, String messageKey, Object... before) {
        Ledger data = Ledger.get(player.server);
        data.looks.computeIfAbsent(player.getUUID(), k -> new HashSet<>()).add(look.id());
        data.setDirty();
        ItemStack stack = look.stack();
        Component name = stack.getHoverName();
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        Object[] args = new Object[before.length + 1];
        System.arraycopy(before, 0, args, 0, before.length);
        args[before.length] = name;
        player.sendSystemMessage(Component.translatable(messageKey, args).withStyle(ChatFormatting.LIGHT_PURPLE));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    // ================================================================ 祭りの灯籠（23章のユニーク。運営からの授与）

    /**
     * 「祭りの灯籠」を贈る（{@code target} が null なら、盛り上げのいちばん多い人）。いなければ、次に入ったときに渡す。もう贈っている・
     * 贈る人がいなければ false。
     */
    public static boolean awardLantern(MinecraftServer server, @Nullable ServerPlayer target) {
        Ledger data = Ledger.get(server);
        if (data.lanternGiven()) {
            return false;
        }
        UUID who;
        String name;
        if (target != null) {
            who = target.getUUID();
            name = target.getGameProfile().getName();
        } else {
            List<Map.Entry<UUID, Integer>> ranking = data.ranking();
            if (ranking.isEmpty() || ranking.get(0).getValue() <= 0) {
                return false;
            }
            who = ranking.get(0).getKey();
            name = data.name(who);
        }
        data.lantern = who;
        data.lanternName = name;
        data.lanternDay = ProgressionData.currentDay(server);
        data.setDirty();
        broadcast(server, Component.translatable("festival.amemaru.lantern.awarded", name, data.cheer(who)).withStyle(ChatFormatting.GOLD));
        GuildState.get(server).chronicle(data.lanternDay, System.currentTimeMillis(), "chronicle.amemaru.festival_lantern", List.of(name));
        ServerPlayer player = server.getPlayerList().getPlayer(who);
        if (player == null && target != null) {
            player = target;
        }
        if (player != null) {
            giveLantern(player, data);
        } else {
            data.lanternPending = who;
            data.setDirty();
        }
        return true;
    }

    private static void giveLantern(ServerPlayer player, Ledger data) {
        ItemStack stack = lanternStack(data.lanternName, data.lanternDay);
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        if (player.getUUID().equals(data.lanternPending)) {
            data.lanternPending = null;
            data.setDirty();
        }
        player.sendSystemMessage(Component.translatable("festival.amemaru.lantern.got").withStyle(ChatFormatting.LIGHT_PURPLE));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.5F);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 24, 0.5, 0.6, 0.5, 0.03);
        }
    }

    /** 祭りの灯籠の品（贈られた人の名前と日。取引の印は付けない：手渡しはできる。相場表にないので露店には出せない）。 */
    public static ItemStack lanternStack(String holder, int day) {
        net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(AmemaruMod.id("festival_lantern"));
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        CompoundTag own = stack.getOrCreateTagElement(FestivalLanternItem.TAG);
        own.putString("holder", holder);
        own.putInt("day", day);
        return stack;
    }

    // ================================================================ 料理を渡す

    /** 料理を持って、ほかの人を右クリック：1つ渡す（前夜祭の最中だけ。しゃがむとノットを渡す画面）。 */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer giver) || !(event.getTarget() instanceof ServerPlayer target)
                || event.getHand() != InteractionHand.MAIN_HAND || giver.isShiftKeyDown() || giver == target) {
            return;
        }
        ItemStack held = giver.getMainHandItem();
        if (!(held.getItem() instanceof DishItem) || !running(giver.server)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        handDish(giver, target);
    }

    /** 手に持った料理を1つ渡す。渡せたら true。 */
    public static boolean handDish(ServerPlayer giver, ServerPlayer target) {
        ItemStack held = giver.getMainHandItem();
        if (!(held.getItem() instanceof DishItem) || target.isSpectator() || target instanceof FakePlayer && !(giver instanceof FakePlayer)) {
            return false;
        }
        CompoundTag dish = held.getTagElement(DishItem.TAG);
        boolean festival = dish != null && dish.getBoolean("festival");
        ItemStack one = held.split(1);
        Component name = one.getHoverName();
        if (!target.getInventory().add(one)) {
            target.drop(one, false);
        }
        giver.sendSystemMessage(Component.translatable("festival.amemaru.hand.give", target.getGameProfile().getName(), name)
                .withStyle(ChatFormatting.GOLD));
        target.sendSystemMessage(Component.translatable("festival.amemaru.hand.get", giver.getGameProfile().getName(), name)
                .withStyle(ChatFormatting.GOLD));
        target.level().playSound(null, target.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + 1.2, target.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
        }
        // 同じ相手には、数えるのは HAND_SAME_TARGET 回まで
        cheerCapped(giver, "hand:" + target.getUUID(), HAND_SAME_TARGET, festival ? CHEER_HAND_FESTIVAL : CHEER_HAND_DISH);
        return true;
    }

    // ================================================================ 入る・時の流れ

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        Ledger data = Ledger.get(player.server);
        if (data.on) {
            join(data, player);
        }
        deliverPending(player);
        if (player.getUUID().equals(data.lanternPending)) {
            giveLantern(player, data);
        }
        sync(player);
    }

    /** いない間に預かっていた見た目の品を渡す（入ったとき）。渡した数。 */
    public static int deliverPending(ServerPlayer player) {
        Ledger data = Ledger.get(player.server);
        List<String> pending = data.pending.remove(player.getUUID());
        int n = 0;
        if (pending != null) {
            data.setDirty();
            for (String id : pending) {
                Look look = Look.byId(id);
                if (look != null) {
                    ItemStack stack = look.stack();
                    Component name = stack.getHoverName();
                    if (!player.getInventory().add(stack)) {
                        player.drop(stack, false);
                    }
                    player.sendSystemMessage(Component.translatable("festival.amemaru.prize.got", name).withStyle(ChatFormatting.LIGHT_PURPLE));
                    n++;
                }
            }
        }
        return n;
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
    private static final Perf.Key PERF_TICK = Perf.key(FestivalService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        long tick = server.getTickCount();
        Ledger data = Ledger.get(server);
        if (data.on && data.photoAt > 0 && server.overworld().getGameTime() >= data.photoAt) {
            shoot(server);
        }
        if (tick % 20 == 3 && data.on && data.endMillis > 0 && System.currentTimeMillis() >= data.endMillis) {
            stop(server);
        }
        if (tick % 10 == 5 && !server.overworld().players().isEmpty() && StoryState.get(server).has(BLOOM)) {
            bloomAmbient(server);
        }
    }

    // ================================================================ 知らせ

    /** 大結晶の上に花火（近くの人の画面）。 */
    public static void fireworks(MinecraftServer server, int count) {
        Optional<Vec3> at = MessageBoardService.crystal(server);
        if (at.isEmpty()) {
            return;
        }
        Vec3 c = at.get();
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", c.x);
        tag.putDouble("y", c.y);
        tag.putDouble("z", c.z);
        tag.putInt("n", count);
        for (ServerPlayer player : server.overworld().players()) {
            if (player.distanceToSqr(c) <= VIEW_RANGE * VIEW_RANGE) {
                ModNetwork.sendTo(player, new FestivalS2C("fireworks", tag));
            }
        }
    }

    /** その人の前夜祭のようす。 */
    public static CompoundTag stateTag(ServerPlayer player) {
        MinecraftServer server = player.server;
        Ledger data = Ledger.get(server);
        BattleRoster roster = BattleRoster.get(server);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("on", data.on);
        tag.putBoolean("farewell", farewell(server));
        BattleRoster.Role role = roster.role(player.getUUID());
        tag.putString("role", role == null ? "" : role.id());
        tag.putString("gate", roster.gate(player.getUUID()));
        tag.putInt("cheer", data.cheer(player.getUUID()));
        tag.putBoolean("bloom", StoryState.get(server).has(BLOOM));
        return tag;
    }

    public static void sync(ServerPlayer player) {
        if (player instanceof FakePlayer) {
            return;
        }
        ModNetwork.sendTo(player, new FestivalS2C("state", stateTag(player)));
    }

    public static void syncAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player);
        }
    }

    private static void broadcast(MinecraftServer server, Component line) {
        server.getPlayerList().broadcastSystemMessage(line, false);
    }

    private static void titleAll(MinecraftServer server, Component title, Component subtitle) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
        }
    }

    /** 管理者・自動テスト：前夜祭の台帳と物語の印を消す（役割と担当の門も）。 */
    public static void reset(MinecraftServer server) {
        Ledger.get(server).clear();
        BattleRoster.get(server).clear();
        StoryState state = StoryState.get(server);
        state.remove(FLAG);
        state.remove(DONE);
        state.remove(BLOOM);
        syncAll(server);
    }

    /** 管理者のコマンドの一覧（ようす・盛り上げの上位・役割・四門）。 */
    public static List<Component> describe(MinecraftServer server) {
        Ledger data = Ledger.get(server);
        BattleRoster roster = BattleRoster.get(server);
        List<Component> out = new ArrayList<>();
        out.add(Component.translatable("commands.amemaru.festival.status",
                Component.translatable(data.on ? "commands.amemaru.festival.on" : "commands.amemaru.festival.off"), data.held, data.joined.size(),
                Component.translatable(data.closed ? "commands.amemaru.festival.yes" : "commands.amemaru.festival.no"),
                Component.translatable(StoryState.get(server).has(BLOOM) ? "commands.amemaru.festival.yes" : "commands.amemaru.festival.no"),
                data.photos));
        List<Map.Entry<UUID, Integer>> ranking = data.ranking();
        for (int i = 0; i < Math.min(5, ranking.size()); i++) {
            Map.Entry<UUID, Integer> e = ranking.get(i);
            out.add(Component.translatable("commands.amemaru.festival.cheer_line", i + 1, data.name(e.getKey()), e.getValue()));
        }
        Map<BattleRoster.Role, Integer> roles = roster.roleCounts();
        for (BattleRoster.Role role : BattleRoster.Role.values()) {
            out.add(Component.translatable("commands.amemaru.festival.role_line", Component.translatable(role.key()), roles.get(role),
                    names(roster.members(role), 30)));
        }
        Map<String, Integer> gates = roster.gateCounts();
        for (String gate : BattleRoster.GATES) {
            out.add(Component.translatable("commands.amemaru.festival.gate_line", gateName(gate), gates.get(gate),
                    names(roster.gateMembers(gate), 30)));
        }
        return out;
    }
}
