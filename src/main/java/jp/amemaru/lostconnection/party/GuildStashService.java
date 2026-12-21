package jp.amemaru.lostconnection.party;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.economy.KnotTransfer;
import jp.amemaru.lostconnection.economy.StorageService;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.guild.GuildService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * ギルドスタッシュ（12月22日）：パーティのメンバーが、ギルドの画面から開く共有の倉庫。
 *
 * <ul>
 *   <li>開けるのは、パーティに入っている人が、ギルドの中にいるとき（ギルドの画面の「スタッシュ」）。何人でも同時に開ける
 *       （ふつうの箱と同じく、だれかが動かした品は、ほかの人の画面にもすぐ出る）。</li>
 *   <li>はじめは1ページ（27枠）。メンバーのだれでも、ノットで1ページずつ増やせる（値段と上限は config【補完】）。</li>
 *   <li>出し入れは記録に残る（だれが・何を・いくつ。画面を閉じたときに、その間に入れた・出した数をまとめて書く）。</li>
 *   <li>抜けた人は、もう開けない（品は持ち出せない）。パーティが解散したら、品はすべて、最後に残った人の個人倉庫の受け取り箱に
 *       届く（受け取り箱がいっぱいでも届ける。なくさない）。</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class GuildStashService {
    /** ページを増やした結果 */
    public enum Result { OK, NOT_ENOUGH, MAX }

    /** 開いている画面（パーティの番号 → 画面）。だれかが品を動かしたら、ほかの画面の一覧も送り直す */
    private static final Map<UUID, Set<GuildStashMenu>> OPEN = new HashMap<>();

    private GuildStashService() {
    }

    // ---------------------------------------------------------------- 開く

    /** ギルドの画面の「スタッシュ」から開く。 */
    public static void open(ServerPlayer player) {
        Party party = PartyService.partyOf(player);
        if (party == null) {
            player.displayClientMessage(Component.translatable("message.amemaru.stash.no_party").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!GuildService.inGuild(player)) {
            player.displayClientMessage(Component.translatable("message.amemaru.guild.not_here").withStyle(ChatFormatting.RED), true);
            return;
        }
        GuildStashData data = GuildStashData.get(player.server);
        GuildStashData.Stash stash = data.stash(party.id());
        stash.rememberMembers(party);
        data.setDirty();
        UUID partyId = party.id();
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, opener) ->
                new GuildStashMenu(id, inventory, data, stash, partyId, 0), Component.translatable("screen.amemaru.stash.title")), buf -> {
            buf.writeUUID(partyId);
            buf.writeVarInt(0);
        });
    }

    /** 画面を開いた（自動テストの画面も）。 */
    static void opened(UUID party, GuildStashMenu menu) {
        OPEN.computeIfAbsent(party, k -> Collections.newSetFromMap(new WeakHashMap<>())).add(menu);
    }

    /** 画面が閉じた。 */
    static void closed(UUID party, GuildStashMenu menu) {
        Set<GuildStashMenu> menus = OPEN.get(party);
        if (menus != null) {
            menus.remove(menu);
            if (menus.isEmpty()) {
                OPEN.remove(party);
            }
        }
    }

    /** 中身か記録が変わった：そのパーティの、開いている画面すべてに一覧を送り直す。 */
    static void contentsChanged(UUID party) {
        Set<GuildStashMenu> menus = OPEN.get(party);
        if (menus != null) {
            for (GuildStashMenu menu : List.copyOf(menus)) {
                menu.markContentsChanged();
            }
        }
    }

    /** その人が、いまそのパーティのメンバーで、ギルドの中にいるか（画面を開いたままでよいか）。 */
    static boolean canUse(ServerPlayer player, UUID party) {
        Party current = PartyService.partyOf(player);
        return current != null && current.id().equals(party) && GuildService.inGuild(player);
    }

    // ---------------------------------------------------------------- 値段

    /** いまのページ数から、次のページの値段。もう増やせなければ -1。 */
    public static long nextPrice(int pages) {
        if (pages >= maxPages()) {
            return -1L;
        }
        List<? extends Number> prices = ServerConfig.GUILD_STASH_PAGE_PRICES.get();
        int index = Math.max(0, pages - 1);
        return index < prices.size() ? Math.max(0L, prices.get(index).longValue()) : -1L;
    }

    /** ページ数の上限（設定。増やす値段の数＋1まで）。 */
    public static int maxPages() {
        return Math.max(1, Math.min(ServerConfig.GUILD_STASH_MAX_PAGES.get(), ServerConfig.GUILD_STASH_PAGE_PRICES.get().size() + 1));
    }

    // ---------------------------------------------------------------- ページを増やす・並べ替え

    /** ページを1つ増やす（メンバーのだれでも。払うのは押した人）。 */
    public static Result expand(ServerPlayer player, GuildStashData.Stash stash, UUID partyId) {
        long price = nextPrice(stash.pages());
        if (price < 0) {
            player.sendSystemMessage(Component.translatable("message.amemaru.stash.max", maxPages()).withStyle(ChatFormatting.RED));
            return Result.MAX;
        }
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || !Wallet.pay(player, data, price, "guild stash expand")) {
            player.sendSystemMessage(Component.translatable("message.amemaru.stash.not_enough", KnotTransfer.format(price))
                    .withStyle(ChatFormatting.RED));
            return Result.NOT_ENOUGH;
        }
        stash.addPage();
        GuildStashData.get(player.server).setDirty();
        Party party = PartyManager.get(player.server).party(partyId);
        Component message = Component.translatable("message.amemaru.stash.expanded", player.getGameProfile().getName(), stash.pages(),
                stash.capacity()).withStyle(ChatFormatting.GOLD);
        if (party != null) {
            for (UUID member : party.members()) {
                ServerPlayer online = player.server.getPlayerList().getPlayer(member);
                if (online != null) {
                    online.sendSystemMessage(message);
                }
            }
        } else {
            player.sendSystemMessage(message);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.6F, 1.4F);
        contentsChanged(partyId);
        AmemaruMod.LOGGER.info("[amemaru][stash] {} expanded stash of {} to {} pages ({} knots)", player.getGameProfile().getName(), partyId,
                stash.pages(), price);
        return Result.OK;
    }

    /** 並べ替える（同じ品をまとめ、種類と名前の順に前から詰める。個人倉庫と同じ）。 */
    public static void sort(GuildStashData.Stash stash) {
        List<ItemStack> merged = StorageService.mergeAndSort(stash.items());
        for (int i = 0; i < stash.capacity(); i++) {
            stash.set(i, i < merged.size() ? merged.get(i) : ItemStack.EMPTY);
        }
    }

    // ---------------------------------------------------------------- 解散

    /**
     * パーティが解散した（{@link PartyService} の抜ける・外す）：スタッシュの品を、最後に残った人の受け取り箱に届け、スタッシュをなくす。
     */
    static void onDisband(MinecraftServer server, Party party) {
        GuildStashData data = GuildStashData.get(server);
        GuildStashData.Stash stash = data.remove(party.id());
        if (stash == null) {
            return;
        }
        contentsChanged(party.id());
        UUID heir = party.members().isEmpty() ? null : party.members().get(0);
        String heirName = heir == null ? "" : party.name(heir);
        deliver(server, stash, heir, heirName, party.id());
    }

    /** 品を、その人の受け取り箱へ（いっぱいでも）。届けた個数。 */
    private static int deliver(MinecraftServer server, GuildStashData.Stash stash, @Nullable UUID heir, String heirName, UUID partyId) {
        if (heir == null) {
            AmemaruMod.LOGGER.warn("[amemaru][stash] stash of {} has no member to receive its items; kept as is", partyId);
            return 0;
        }
        List<ItemStack> items = stash.takeAll();
        int count = 0;
        for (ItemStack stack : items) {
            if (StorageService.deliver(server, heir, heirName, stack, true)) {
                count += stack.getCount();
            }
        }
        ServerPlayer online = server.getPlayerList().getPlayer(heir);
        if (online != null && !items.isEmpty()) {
            online.sendSystemMessage(Component.translatable("message.amemaru.stash.disbanded", count).withStyle(ChatFormatting.GOLD));
        }
        AmemaruMod.LOGGER.info("[amemaru][stash] stash of {} closed: {} stacks ({} items) sent to {}", partyId, items.size(), count, heirName);
        return count;
    }

    // ---------------------------------------------------------------- 立ち上げ・終わり

    /** 立ち上げたとき：パーティが見つからないスタッシュ（何かのはずみで解散を通らなかった）は、覚えているリーダーに届ける。 */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        GuildStashData data = GuildStashData.get(server);
        PartyManager manager = PartyManager.get(server);
        for (UUID partyId : data.parties()) {
            if (manager.party(partyId) != null) {
                continue;
            }
            GuildStashData.Stash stash = data.peek(partyId);
            if (stash == null || stash.members().isEmpty()) {
                continue;
            }
            Map.Entry<UUID, String> first = stash.members().entrySet().iterator().next();
            data.remove(partyId);
            deliver(server, stash, first.getKey(), first.getValue(), partyId);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OPEN.clear();
    }

    /** 自動テスト用：開いている画面の数。 */
    static int openCount(UUID party) {
        Set<GuildStashMenu> menus = OPEN.get(party);
        return menus == null ? 0 : new ArrayList<>(menus).size();
    }
}
