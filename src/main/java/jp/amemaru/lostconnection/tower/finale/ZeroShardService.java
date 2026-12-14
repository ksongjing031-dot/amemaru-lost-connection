package jp.amemaru.lostconnection.tower.finale;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.equipment.UniqueService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * 23章のユニーク「零の欠片「∅」」（お守り。12月7日。その19の3の4）。Phase 0-A 23章：「中心が欠けた白い輪。見る角度で形が変わる」
 * 「零位：1回の戦闘につき1回、受ける攻撃を無効にする」「NULLの核の欠片。持ち主の名前を刻もうとすると一度消え、また書かれる（伏線2）」
 * 「偉業：最終決戦の『結び』の瞬間、一番多くの仲間と結び直しの絆を結んでいた人」「取引不可」。
 *
 * <ul>
 *   <li>光が核を貫いた（結びの瞬間）とき、決戦の結び直し（段階2と4）で結び直した相手（ちがう人）が一番多い人に渡す。同じなら結び直した
 *       回数が多い人、それも同じなら先に記録に入った人【補完】。だれとも結び直していなければ、だれにも渡らない</li>
 *   <li>そのときいなければ、次に入ったときに届く</li>
 *   <li>12月14日：2回目からの決戦では、これまでの決戦に加わっていない人だけで比べる（一人一回）。サーバーにひとつだけなのは変えない
 *       （まだだれも持っておらず、届けるのを待っている人もいないときだけ渡る）</li>
 *   <li>台帳・番号・告知・称号「零の欠片の継承者」は、ユニーク装備の共通の決まり（{@link UniqueService}）</li>
 *   <li>持ち物の説明の「〇〇が手にした」の名前が、ときどき一度消えて、また書かれる（{@code client/GearTooltips}）</li>
 * </ul>
 */
public final class ZeroShardService {
    public static final String UNIQUE = "zero_shard";
    public static final ResourceLocation ITEM = AmemaruMod.id("zero_shard");

    private ZeroShardService() {
    }

    /** 結び直した相手が一番多い人（同じなら回数・先に記録に入った順）。だれもいなければ null。 */
    @Nullable
    public static UUID top(Map<UUID, Set<UUID>> partners, Map<UUID, Integer> counts) {
        UUID best = null;
        int bestPartners = 0;
        int bestCount = 0;
        for (Map.Entry<UUID, Set<UUID>> e : partners.entrySet()) {
            int n = e.getValue().size();
            int c = counts.getOrDefault(e.getKey(), 0);
            if (n > bestPartners || n == bestPartners && n > 0 && c > bestCount) {
                best = e.getKey();
                bestPartners = n;
                bestCount = c;
            }
        }
        return bestPartners > 0 ? best : null;
    }

    /** {@link #top} を、受けとれる人（{@code eligible}）だけで比べる（12月14日：これまでの決戦に加わっていない人だけ）。 */
    @Nullable
    public static UUID topAmong(Map<UUID, Set<UUID>> partners, Map<UUID, Integer> counts, Predicate<UUID> eligible) {
        Map<UUID, Set<UUID>> only = new LinkedHashMap<>();
        for (Map.Entry<UUID, Set<UUID>> e : partners.entrySet()) {
            if (eligible.test(e.getKey())) {
                only.put(e.getKey(), e.getValue());
            }
        }
        return top(only, counts);
    }

    /**
     * 結びの瞬間（{@link EndingService#begin}）：零の欠片を渡す（いなければ、次に入ったとき）。12月14日：受けとれる人
     * （{@code eligible}。これまでの決戦に加わっていない人）だけで比べる。
     */
    static void award(MinecraftServer server, FinaleData data, Predicate<UUID> eligible) {
        if (UniqueService.Ledger.get(server).holder(UNIQUE) != null || data.zeroPending != null) {
            return;
        }
        UUID who = topAmong(data.retiePartners, data.retieCounts, eligible);
        if (who == null) {
            AmemaruMod.LOGGER.info("[amemaru] Zero shard: no one retied with a companion; not given");
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(who);
        if (player == null) {
            data.zeroPending = who;
            data.setDirty();
            return;
        }
        give(player);
    }

    /** 届けられなかった人が入った（{@link EndingService#onLoggedIn}）。 */
    static void onLoggedIn(ServerPlayer player, FinaleData data) {
        if (player.getUUID().equals(data.zeroPending)) {
            data.zeroPending = null;
            data.setDirty();
            if (UniqueService.Ledger.get(player.server).holder(UNIQUE) == null) {
                give(player);
            }
        }
    }

    /** 渡す（台帳・刻印・本人の演出・告知・継承者の称号）。渡したら true。 */
    public static boolean give(ServerPlayer player) {
        Item item = ForgeRegistries.ITEMS.getValue(ITEM);
        if (item == null || item == Items.AIR) {
            return false;
        }
        ItemStack stack = new ItemStack(item);
        AccessoryService.ensureRolled(stack, player.getRandom());
        UniqueService.obtain(player, java.util.List.of(stack), UNIQUE, true);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.sendSystemMessage(Component.translatable("message.amemaru.zero_shard.given").withStyle(ChatFormatting.WHITE));
        return true;
    }
}
