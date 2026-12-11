package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.ConnectionS2C;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 寄せ書き（12月7日。Phase 0-A 16章の前夜祭「寄せ書き：大結晶に一人一言（20字以内）。17日目から受付。決戦の『答えの光』に使う」）【補完】。
 *
 * <ul>
 *   <li>大結晶の台座の「記憶の石」を右クリック → 大結晶の輝きの画面の「寄せ書き」から書く（{@link #OPEN_DAY} 日目から）</li>
 *   <li>一人一言：{@link #MAX_LENGTH} 字まで。書きなおすと、前のことばと入れ替わる（人ごとに一つ）。{@link #REWRITE_TICKS} あけてから</li>
 *   <li>不適切な語：露店の店名と同じ NGワード（{@code ServerConfig#MARKET_NG_WORDS}）を＊で伏せる。管理者は {@code /amemaru admin board hide}
 *       で隠せる（隠したことばは、書きなおしても隠したまま）</li>
 *   <li>大結晶のまわりに、刻まれたことばが光の文字になって、ときどき浮かんでは消える（近くの人の画面。{@link #FLOAT_TICKS} ごとに一つ）</li>
 *   <li>決戦（20日目）の「答えの光」は {@link #lines(MinecraftServer)} を使う（隠したものを除く）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class MessageBoardService {
    /** 受け付けを始める日（0-A 16章「17日目から受付」）。 */
    public static final int OPEN_DAY = 17;
    /** 一言の長さ（字。0-A 16章「20字以内」）。 */
    public static final int MAX_LENGTH = 20;
    /** 書きなおせるまでの間（tick。10秒）。 */
    public static final int REWRITE_TICKS = 200;
    /** 大結晶のまわりに浮かべる間（tick。5秒ごとに一つ）。 */
    public static final int FLOAT_TICKS = 100;
    /** 浮かぶことばが見える人（大結晶の真ん中からのブロック）。 */
    public static final double FLOAT_RANGE = 48.0;
    /** 画面に送る数の上限（新しい順）。 */
    public static final int LIST_MAX = 400;

    private MessageBoardService() {
    }

    // ================================================================ 台帳

    /** 一人のことば。 */
    public record Entry(UUID player, String name, String text, int day, boolean hidden) {
    }

    /** 寄せ書きの台帳（人 → ことば。書いた順）。 */
    public static final class Board extends SavedData {
        private static final String NAME = "amemaru_yosegaki";
        private final LinkedHashMap<UUID, Entry> entries = new LinkedHashMap<>();
        /** 最後に書いた tick（書きなおしの間。保存しない）。 */
        private final Map<UUID, Long> lastWrite = new java.util.HashMap<>();

        public static Board load(CompoundTag tag) {
            Board board = new Board();
            ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                CompoundTag one = (CompoundTag) t;
                if (!one.hasUUID("player")) {
                    continue;
                }
                UUID id = one.getUUID("player");
                board.entries.put(id, new Entry(id, one.getString("name"), one.getString("text"), one.getInt("day"), one.getBoolean("hidden")));
            }
            return board;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (Entry e : entries.values()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("player", e.player());
                one.putString("name", e.name());
                one.putString("text", e.text());
                one.putInt("day", e.day());
                one.putBoolean("hidden", e.hidden());
                list.add(one);
            }
            tag.put("entries", list);
            return tag;
        }

        public static Board get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Board::load, Board::new, NAME);
        }

        public List<Entry> entries() {
            return List.copyOf(entries.values());
        }

        @Nullable
        public Entry of(UUID player) {
            return entries.get(player);
        }

        @Nullable
        public Entry byName(String name) {
            for (Entry e : entries.values()) {
                if (e.name().equalsIgnoreCase(name)) {
                    return e;
                }
            }
            return null;
        }

        void put(Entry entry) {
            Entry old = entries.get(entry.player());
            // 書きなおしても、隠したことばは隠したまま
            entries.put(entry.player(), old != null && old.hidden() ? new Entry(entry.player(), entry.name(), entry.text(), entry.day(), true)
                    : entry);
            setDirty();
        }

        boolean setHidden(UUID player, boolean hidden) {
            Entry e = entries.get(player);
            if (e == null) {
                return false;
            }
            entries.put(player, new Entry(e.player(), e.name(), e.text(), e.day(), hidden));
            setDirty();
            return true;
        }

        public void clear() {
            entries.clear();
            lastWrite.clear();
            setDirty();
        }
    }

    // ================================================================ 書く

    /** 書いた結果。 */
    public enum Result { OK, CLOSED, EMPTY, TOO_LONG, WAIT }

    /** 受け付けているか（{@link #OPEN_DAY} 日目から）。 */
    public static boolean isOpen(MinecraftServer server) {
        return ProgressionData.get(server).day() >= OPEN_DAY;
    }

    /**
     * 文を整える：色の飾りの記号（§と次の1字）・制御文字を消し、まわりの空白を落とし、続く空白を一つにする。長さは切らない（長ければ {@link Result#TOO_LONG}）。
     */
    public static String clean(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("§.?", "").replaceAll("[\\p{Cntrl}]", "").replaceAll("\\s+", " ").strip();
    }

    /** NGワードを＊で伏せる（露店の店名と同じ決まり。大文字と小文字は区別しない）。 */
    public static String mask(String text) {
        return mask(text, ServerConfig.MARKET_NG_WORDS.get());
    }

    /** {@code words} の語を＊で伏せる（自動テストからも）。 */
    public static String mask(String text, List<? extends String> words) {
        String result = text;
        for (String word : words) {
            if (word != null && !word.isBlank()) {
                result = result.replaceAll("(?i)" + java.util.regex.Pattern.quote(word), "＊".repeat(word.codePointCount(0, word.length())));
            }
        }
        return result;
    }

    public static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    /** 寄せ書きを刻む（一人一言。書きなおすと入れ替わる）。 */
    public static Result write(ServerPlayer player, @Nullable String raw) {
        return write(player, raw, false);
    }

    /** {@code force}：管理者・自動テスト（日と、書きなおしの間を見ない）。 */
    public static Result write(ServerPlayer player, @Nullable String raw, boolean force) {
        MinecraftServer server = player.server;
        if (!force && !isOpen(server)) {
            return Result.CLOSED;
        }
        String text = clean(raw);
        if (text.isEmpty()) {
            return Result.EMPTY;
        }
        if (length(text) > MAX_LENGTH) {
            return Result.TOO_LONG;
        }
        Board board = Board.get(server);
        long now = server.overworld().getGameTime();
        Long last = board.lastWrite.get(player.getUUID());
        if (!force && last != null && now - last < REWRITE_TICKS && now >= last) {
            return Result.WAIT;
        }
        board.lastWrite.put(player.getUUID(), now);
        String masked = mask(text);
        board.put(new Entry(player.getUUID(), player.getGameProfile().getName(), masked, ProgressionData.get(server).day(), false));
        AmemaruMod.LOGGER.info("[amemaru] {} wrote on the great crystal: {}", player.getGameProfile().getName(), masked);
        Entry now0 = board.of(player.getUUID());
        if (now0 != null && !now0.hidden()) {
            // 刻んだことばは、すぐに大結晶のまわりに浮かぶ（近くの人の画面）
            floatNear(server, now0);
        }
        return Result.OK;
    }

    /** 画面から：書いて、結果を伝え、画面を新しくする。 */
    public static void writeFromScreen(ServerPlayer player, String raw) {
        Result result = write(player, raw);
        switch (result) {
            case OK -> {
                Entry mine = Board.get(player.server).of(player.getUUID());
                player.displayClientMessage(Component.translatable("message.amemaru.board.written", mine == null ? "" : mine.text())
                        .withStyle(ChatFormatting.AQUA), false);
                if (mine != null && mine.hidden()) {
                    player.displayClientMessage(Component.translatable("message.amemaru.board.hidden").withStyle(ChatFormatting.GRAY), false);
                }
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                        0.9F, 1.3F);
            }
            case CLOSED -> player.displayClientMessage(Component.translatable("message.amemaru.board.closed", OPEN_DAY)
                    .withStyle(ChatFormatting.GRAY), true);
            case EMPTY -> player.displayClientMessage(Component.translatable("message.amemaru.board.empty").withStyle(ChatFormatting.GRAY), true);
            case TOO_LONG -> player.displayClientMessage(Component.translatable("message.amemaru.board.too_long", MAX_LENGTH)
                    .withStyle(ChatFormatting.RED), true);
            case WAIT -> player.displayClientMessage(Component.translatable("message.amemaru.board.wait").withStyle(ChatFormatting.GRAY), true);
        }
        open(player);
    }

    // ================================================================ 読む

    /** 決戦の「答えの光」などに使う、見せてよいことば（書いた順。隠したものを除く）。 */
    public static List<Entry> lines(MinecraftServer server) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : Board.get(server).entries()) {
            if (!e.hidden() && !e.text().isBlank()) {
                out.add(e);
            }
        }
        return out;
    }

    /** 寄せ書きの画面を開く（新しくする）。 */
    public static void open(ServerPlayer player) {
        ModNetwork.sendTo(player, new ConnectionS2C("board", tag(player)));
    }

    /** 画面に送る中身：受け付け中か・自分のことば・みんなのことば（新しい順に {@link #LIST_MAX} まで）。 */
    public static CompoundTag tag(ServerPlayer player) {
        MinecraftServer server = player.server;
        Board board = Board.get(server);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("open", isOpen(server));
        tag.putInt("openDay", OPEN_DAY);
        tag.putInt("max", MAX_LENGTH);
        Entry mine = board.of(player.getUUID());
        if (mine != null) {
            tag.putString("mine", mine.text());
            tag.putBoolean("mineHidden", mine.hidden());
        }
        List<Entry> visible = lines(server);
        ListTag list = new ListTag();
        for (int i = visible.size() - 1; i >= 0 && list.size() < LIST_MAX; i--) {
            Entry e = visible.get(i);
            CompoundTag one = new CompoundTag();
            one.putString("n", e.name());
            one.putString("t", e.text());
            list.add(one);
        }
        tag.put("list", list);
        tag.putInt("count", visible.size());
        return tag;
    }

    // ================================================================ 大結晶のまわりに浮かぶことば

    /** 大結晶の真ん中（街の中心。台座の上の高さ）。街がなければ空。 */
    public static Optional<Vec3> crystal(MinecraftServer server) {
        Optional<BlockPos> origin = CityCommands.builtOrigin(server.overworld());
        return origin.map(o -> new Vec3(o.getX() + 0.5, o.getY() + 7.0, o.getZ() + 0.5));
    }

    private static void floatNear(MinecraftServer server, Entry entry) {
        Optional<Vec3> at = crystal(server);
        if (at.isEmpty()) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("n", entry.name());
        tag.putString("t", entry.text());
        tag.putDouble("x", at.get().x);
        tag.putDouble("y", at.get().y);
        tag.putDouble("z", at.get().z);
        ServerLevel level = server.overworld();
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(at.get()) <= FLOAT_RANGE * FLOAT_RANGE) {
                ModNetwork.sendTo(p, new ConnectionS2C("board_float", tag));
            }
        }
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
    private static final Perf.Key PERF_TICK = Perf.key(MessageBoardService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server == null || server.getTickCount() % FLOAT_TICKS != 0 || server.overworld().players().isEmpty()) {
            return;
        }
        List<Entry> visible = lines(server);
        if (visible.isEmpty()) {
            return;
        }
        Entry pick = visible.get(server.overworld().getRandom().nextInt(visible.size()));
        floatNear(server, pick);
    }

    // ================================================================ 管理者

    /** 管理者：名前でことばを隠す・戻す。見つかれば true。 */
    public static boolean setHidden(MinecraftServer server, String name, boolean hidden) {
        Board board = Board.get(server);
        Entry e = board.byName(name);
        return e != null && board.setHidden(e.player(), hidden);
    }

    /** 管理者：一覧の文（チャット）。 */
    public static List<Component> describe(MinecraftServer server) {
        List<Component> out = new ArrayList<>();
        Board board = Board.get(server);
        int hidden = 0;
        for (Entry e : board.entries()) {
            if (e.hidden()) {
                hidden++;
            }
        }
        out.add(Component.translatable("commands.amemaru.board.list", board.entries().size(), hidden));
        for (Entry e : board.entries()) {
            out.add(Component.translatable("commands.amemaru.board.line", e.name(), e.text(), e.day(),
                    e.hidden() ? Component.translatable("commands.amemaru.board.hidden_mark").getString() : ""));
        }
        return out;
    }

    /** 自動テスト：書きなおしの間を忘れる。 */
    public static void testForgetWrites(MinecraftServer server) {
        Board.get(server).lastWrite.clear();
    }
}
