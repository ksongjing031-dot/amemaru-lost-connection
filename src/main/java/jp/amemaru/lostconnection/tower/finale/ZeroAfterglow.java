package jp.amemaru.lostconnection.tower.finale;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.StoryState;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 12月7日：20階の記念品「零の残光」（Phase 0-A 20章のボスごとのレア装備「20 | NULL | 全員に記念品（見た目の装備「零の残光」）」）。
 *
 * <ul>
 *   <li>頭の見た目の装備（どの職業も・Lv1・ステータスなし・壊れない・取引できない）。見た目：頭のうしろにかかる、うすい光の輪と、輪の上の
 *       十二の小さな光（十二の環の灯台）【補完】</li>
 *   <li>渡すとき【補完】：最終決戦のあと、エンディングを流し終えた（エピローグに入った）ときに、サーバーにいる全員へ。そのあとに入った人
 *       （その日に来られなかった人も）には、入ったときに。ひとりに1つ（本人の物語フラグ {@link #RECEIVED}。なくしても、もう一度は
 *       もらえない。管理者は {@code /amemaru admin gear give} で渡せる）</li>
 *   <li>品に、受け取った人の名前と日付を刻む（説明文に出す）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class ZeroAfterglow {
    public static final ResourceLocation ITEM = AmemaruMod.id("zero_afterglow");
    /** 品に刻む（名前・日付・進行日）。 */
    public static final String TAG = "AmemaruKeepsake";
    /** 本人の物語フラグ（受け取った）。 */
    public static final ResourceLocation RECEIVED = AmemaruMod.id("ch4/zero_afterglow");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private ZeroAfterglow() {
    }

    /** エンディングを流し終えた：いる人みんなに（まだの人だけ）。渡した数。 */
    public static int giveAll(MinecraftServer server) {
        int count = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (give(player)) {
                count++;
            }
        }
        if (count > 0) {
            AmemaruMod.LOGGER.info("[amemaru] Zero afterglow keepsake given to {} player(s)", count);
        }
        return count;
    }

    /** 1人に（まだなら）。渡したら true。 */
    public static boolean give(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || data.getStory().has(RECEIVED)) {
            return false;
        }
        ItemStack stack = create(player.getGameProfile().getName(), ProgressionData.currentDay(player.server));
        if (stack.isEmpty()) {
            return false;
        }
        data.getStory().add(RECEIVED);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.sendSystemMessage(Component.translatable("message.amemaru.zero_afterglow.given").withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** 名前と日付を刻んだ記念品（品がなければ空）。 */
    public static ItemStack create(String name, int day) {
        Item item = ForgeRegistries.ITEMS.getValue(ITEM);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTagElement(TAG);
        tag.putString("name", name);
        tag.putString("date", LocalDate.now().format(DATE));
        tag.putInt("day", day);
        return stack;
    }

    /** あとから入った人にも（最終決戦のあとなら）。 */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && StoryState.get(player.server).has(EndingService.ENDING_DONE)) {
            give(player);
        }
    }
}
