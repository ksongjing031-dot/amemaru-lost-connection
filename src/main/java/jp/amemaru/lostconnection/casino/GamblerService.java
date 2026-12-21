package jp.amemaru.lostconnection.casino;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.casino.parlor.ParlorHints;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.npc.NpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * カジノの前の「酒に飲まれたギャンブラー」（12月21日のご指示「カジノ前に「酒に飲まれたギャンブラー」というNPCを設置しましょう。
 * アイテム「度数の高いお酒」を用意し渡すことでその日の当たり台のヒントをもらえる。「度数の高いお酒」は茶と香辛料で買えるようにする」。
 * 同じ日の2回目のご指示「度数の高いお酒はグスタフからの購入に変更する」で、お酒はギルドの酒場の主人グスタフが売る）。
 *
 * <ul>
 *   <li>会話の「度数の高いお酒を渡す」（{@code amemaru:gambler_drink}）で、持ち物の度数の高いお酒を1本受け取り、その日の当たり台
 *       （{@link ParlorHints#best}）のヒントを1つ話す。同じ日（地下遊技場の設定が変わる日と同じ。{@link ConnectionService#today}）に
 *       もう1本渡すと、次のヒント。1人1日3本まで（①島 ②島の番号のどちらの半分か ③台番号のおしまいの数字。3つで1台に決まる）【補完】。
 *       2本目からは、1本目のときに選んだ台のことを話す（管理者が途中で設定を変えても、話が食い違わない）</li>
 *   <li>台詞の {@code {gambler_hint}}（いま渡した1本のヒント）・{@code {gambler_more}}（続きがあるか）・{@code {gambler_recap}}
 *       （今日聞いたヒントのまとめ）を、会話を送るときに入れる（{@link #fill}）。選んだ処理のあとに次の吹き出しを作るので、渡した分が入る</li>
 *   <li>会話の条件で使える、立てる印ではない様子（{@link #flag}）：{@code amemaru:gambler/has_liquor}（度数の高いお酒を持っている）・
 *       {@code amemaru:gambler/heard}（今日1つ以上聞いた）・{@code amemaru:gambler/told_all}（今日のヒントを3つとも聞いた）・
 *       {@code amemaru:gambler/closed}（カジノが開いていない・遊べる台がない）</li>
 * </ul>
 */
public final class GamblerService {
    /** 酒に飲まれたギャンブラー（NPC の ID）。 */
    public static final ResourceLocation NPC = AmemaruMod.id("gambler");
    /** 1人1日に聞けるヒントの数（＝受け取るお酒の数）。 */
    public static final int MAX_HINTS = 3;
    private static final String FLAG_PREFIX = "gambler/";
    /** いま渡した1本の結果（ヒントの段。渡せなかったら −1）。次の吹き出しを作るときに読む。 */
    private static final Map<UUID, Integer> LAST = new HashMap<>();

    private GamblerService() {
    }

    // ---------------------------------------------------------------- 会話の条件

    /** 会話の条件の、立てる印ではない様子（{@code amemaru:gambler/...}）。ほかの印なら null。 */
    @Nullable
    public static Boolean flag(MinecraftServer server, @Nullable ServerPlayer player, ResourceLocation flag) {
        if (!AmemaruMod.MOD_ID.equals(flag.getNamespace()) || !flag.getPath().startsWith(FLAG_PREFIX)) {
            return null;
        }
        return switch (flag.getPath().substring(FLAG_PREFIX.length())) {
            case "closed" -> closed(server);
            case "has_liquor" -> player != null && liquorCount(player.getInventory()) > 0;
            case "heard" -> player != null && heardToday(player) > 0;
            case "told_all" -> player != null && heardToday(player) >= MAX_HINTS;
            default -> false;
        };
    }

    /** カジノが開いていない・遊べる台がない（当たり台の話ができない）。 */
    public static boolean closed(MinecraftServer server) {
        return !CasinoService.isOpen(server) || ParlorHints.best(server) == null;
    }

    /** その人が今日聞いたヒントの数（0〜3）。 */
    public static int heardToday(ServerPlayer player) {
        Data.Entry entry = Data.get(player.server).find(player.getUUID());
        return entry == null ? 0 : entry.count;
    }

    // ---------------------------------------------------------------- お酒を渡す

    /**
     * 度数の高いお酒を1本渡す（会話の処理 {@code amemaru:gambler_drink}）。受け取ったら true（ヒントが1つ進む）。
     * カジノが開いていない・今日の分を聞き終えた・お酒を持っていないときは、受け取らない。
     */
    public static boolean drink(ServerPlayer player, @Nullable NpcEntity npc) {
        MinecraftServer server = player.server;
        LAST.put(player.getUUID(), -1);
        if (!CasinoService.isOpen(server)) {
            return false;
        }
        Data data = Data.get(server);
        Data.Entry entry = data.today(player.getUUID());
        if (entry.count >= MAX_HINTS) {
            return false;
        }
        ParlorHints.Pick pick = entry.count > 0 ? ParlorHints.of(server, entry.machine) : null;
        if (pick == null) {
            pick = ParlorHints.best(server);
        }
        if (pick == null || !takeLiquor(player)) {
            return false;
        }
        entry.machine = pick.no();
        entry.count++;
        data.setDirty();
        LAST.put(player.getUUID(), entry.count);
        player.displayClientMessage(Component.translatable("message.amemaru.gambler.gave", entry.count, MAX_HINTS)
                .withStyle(ChatFormatting.GRAY), false);
        if (npc != null) {
            player.serverLevel().playSound(null, npc.getX(), npc.getY(), npc.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL,
                    0.9F, 0.8F);
        }
        AmemaruMod.LOGGER.info("[amemaru] Gambler hint {}/{} for {} (machine {}, {}%)", entry.count, MAX_HINTS,
                player.getGameProfile().getName(), pick.no(), Math.round(pick.payout() * 10.0) / 10.0);
        return true;
    }

    /** 会話の処理から（話しているNPC がいなくてもよい）。 */
    public static boolean drink(ServerPlayer player) {
        return drink(player, null);
    }

    /** 持ち物から度数の高いお酒を1本取る（クリエイティブでは減らさない。贈り物と同じ）。持っていなければ false。 */
    private static boolean takeLiquor(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ModItems.STRONG_LIQUOR.get())) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                    inventory.setChanged();
                }
                return true;
            }
        }
        return false;
    }

    /** 持ち物の度数の高いお酒の数。 */
    public static int liquorCount(Inventory inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ModItems.STRONG_LIQUOR.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    // ---------------------------------------------------------------- 台詞

    /** 台詞の {@code {gambler_hint}}・{@code {gambler_more}}・{@code {gambler_recap}} を入れる。 */
    public static String fill(ServerPlayer player, String text) {
        if (!text.contains("{gambler_")) {
            return text;
        }
        MinecraftServer server = player.server;
        Data.Entry entry = Data.get(server).find(player.getUUID());
        int heard = entry == null ? 0 : entry.count;
        ParlorHints.Pick pick = entry == null || heard == 0 ? null : ParlorHints.of(server, entry.machine);
        int last = LAST.getOrDefault(player.getUUID(), heard);
        String out = text;
        if (out.contains("{gambler_hint}")) {
            out = out.replace("{gambler_hint}", last <= 0 || pick == null ? line("gambler.amemaru.failed") : hint(pick, last));
        }
        if (out.contains("{gambler_more}")) {
            out = out.replace("{gambler_more}", line(heard >= MAX_HINTS ? "gambler.amemaru.last" : "gambler.amemaru.more"));
        }
        if (out.contains("{gambler_recap}")) {
            out = out.replace("{gambler_recap}", pick == null ? line("gambler.amemaru.recap.none") : recap(pick, heard));
        }
        return out;
    }

    /** その段のヒント（1：島と、その日の出の見込み・2：島の番号のどちらの半分か・3：台番号のおしまいの数字）。 */
    public static String hint(ParlorHints.Pick pick, int step) {
        return switch (step) {
            case 1 -> Component.translatable(pick.payout() >= ParlorHints.HOT ? "gambler.amemaru.hint1.hot"
                            : pick.payout() >= ParlorHints.EVEN ? "gambler.amemaru.hint1.even" : "gambler.amemaru.hint1.cold",
                    floor(pick), pick.islandName()).getString();
            case 2 -> line(pick.lowHalf() ? "gambler.amemaru.hint2.low" : "gambler.amemaru.hint2.high");
            default -> Component.translatable("gambler.amemaru.hint3", pick.lastDigit()).getString();
        };
    }

    /** 今日聞いたヒントのまとめ（聞いた数まで）。 */
    public static String recap(ParlorHints.Pick pick, int heard) {
        String half = line(pick.lowHalf() ? "gambler.amemaru.half.low" : "gambler.amemaru.half.high");
        return switch (Math.min(MAX_HINTS, heard)) {
            case 1 -> Component.translatable("gambler.amemaru.recap.1", floor(pick), pick.islandName()).getString();
            case 2 -> Component.translatable("gambler.amemaru.recap.2", floor(pick), pick.islandName(), half).getString();
            default -> Component.translatable("gambler.amemaru.recap.3", floor(pick), pick.islandName(), half, pick.lastDigit()).getString();
        };
    }

    private static String floor(ParlorHints.Pick pick) {
        return line(pick.newFloor() ? "gambler.amemaru.floor.new" : "gambler.amemaru.floor.base");
    }

    private static String line(String key) {
        return Component.translatable(key).getString();
    }

    // ---------------------------------------------------------------- 自動テスト

    /** 自動テスト：その人の今日のヒントを忘れる。 */
    public static void forgetForTest(MinecraftServer server, UUID player) {
        Data data = Data.get(server);
        if (data.entries.remove(player) != null) {
            data.setDirty();
        }
        LAST.remove(player);
    }

    /** 自動テスト：その人の今日のヒントの台番号（聞いていなければ −1）。 */
    public static int machineForTest(MinecraftServer server, UUID player) {
        Data.Entry entry = Data.get(server).find(player);
        return entry == null || entry.count == 0 ? -1 : entry.machine;
    }

    // ---------------------------------------------------------------- 覚えておくもの

    /** 人ごとの、今日聞いたヒントの数と、その台（ワールドに保存する。日が変わると数えなおす）。 */
    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_gambler";
        private final Map<UUID, Entry> entries = new HashMap<>();

        static final class Entry {
            String day = "";
            int count;
            int machine = -1;
        }

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            CompoundTag all = tag.getCompound("players");
            for (String key : all.getAllKeys()) {
                try {
                    CompoundTag one = all.getCompound(key);
                    Entry entry = new Entry();
                    entry.day = one.getString("day");
                    entry.count = Math.max(0, Math.min(MAX_HINTS, one.getInt("count")));
                    entry.machine = one.getInt("machine");
                    data.entries.put(UUID.fromString(key), entry);
                } catch (IllegalArgumentException e) {
                    AmemaruMod.LOGGER.warn("[amemaru] Gambler data: bad player key {}", key);
                }
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag all = new CompoundTag();
            String today = ConnectionService.today();
            for (Map.Entry<UUID, Entry> e : entries.entrySet()) {
                if (!today.equals(e.getValue().day)) {
                    continue;   // 前の日の分は残さない
                }
                CompoundTag one = new CompoundTag();
                one.putString("day", e.getValue().day);
                one.putInt("count", e.getValue().count);
                one.putInt("machine", e.getValue().machine);
                all.put(e.getKey().toString(), one);
            }
            tag.put("players", all);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        /** その人の今日の分（なければ null。前の日の分も null）。 */
        @Nullable
        Entry find(UUID player) {
            Entry entry = entries.get(player);
            return entry != null && ConnectionService.today().equals(entry.day) ? entry : null;
        }

        /** その人の今日の分（なければ作る。前の日の分なら数えなおす）。 */
        Entry today(UUID player) {
            String day = ConnectionService.today();
            Entry entry = entries.computeIfAbsent(player, k -> new Entry());
            if (!day.equals(entry.day)) {
                entry.day = day;
                entry.count = 0;
                entry.machine = -1;
            }
            return entry;
        }
    }
}
