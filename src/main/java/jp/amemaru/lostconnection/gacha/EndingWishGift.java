package jp.amemaru.lostconnection.gacha;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 12月8日【補完】：エンディングのあとの祈願（20階の世界の祈願。{@link GachaRules.AfterEnding}）の札を、エンディングを流し終えた
 * （エピローグに入った）ときに渡す。20階にはボスの部屋がなく、最終決戦の NULL は一度しか倒せないので、はじめの札はここで渡す
 * （そのあとは、16〜19階のボスを2回目から倒すと出る。{@link GachaService#afterEndingTokens}）。
 *
 * <ul>
 *   <li>渡すとき：エンディングを流し終えたとき（{@code tower.finale.EndingService}）と、管理者がエピローグに切り替えたとき
 *       （{@code progression.EpilogueService#start}）に、サーバーにいる全員へ。そのあとに入った人（その日に来られなかった人も）には、
 *       入ったときに。20階の記念品「零の残光」と同じ渡し方</li>
 *   <li>ひとりに一度（本人の物語フラグ {@link #received}。祈願ごと）。なくしても、もう一度は届かない（管理者は
 *       {@code /amemaru admin gacha tokens} で渡せる）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class EndingWishGift {
    private EndingWishGift() {
    }

    /** 本人の物語フラグ（その祈願の、エンディングの札を受け取った）。 */
    public static ResourceLocation received(GachaRules.Banner banner) {
        return AmemaruMod.id("ch4/wish_gift_" + banner.id());
    }

    /** エンディングを流し終えた：いる人みんなに（まだの人だけ）。札が届いた人の数。 */
    public static int giveAll(MinecraftServer server) {
        int count = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (give(player) > 0) {
                count++;
            }
        }
        if (count > 0) {
            AmemaruMod.LOGGER.info("[amemaru] Ending wish tags given to {} player(s)", count);
        }
        return count;
    }

    /** 1人に（まだの祈願の分だけ）。渡した札の数（合わせて）。 */
    public static int give(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0;
        }
        int total = 0;
        for (GachaRules.Banner banner : GachaRules.current().banners()) {
            GachaRules.AfterEnding after = banner.afterEnding();
            if (after == null || after.gift() <= 0 || data.getStory().has(received(banner))) {
                continue;
            }
            Item item = ForgeRegistries.ITEMS.getValue(banner.token());
            if (item == null || item == Items.AIR) {
                continue;
            }
            data.getStory().add(received(banner));
            GachaService.give(player, new ItemStack(item, after.gift()));
            player.sendSystemMessage(Component.translatable("gacha.amemaru.ending_gift", new ItemStack(item).getHoverName(), after.gift(),
                    banner.name()).withStyle(ChatFormatting.LIGHT_PURPLE));
            total += after.gift();
        }
        if (total > 0) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                    1.0F, 1.2F);
        }
        return total;
    }

    /** あとから入った人にも（エンディングを流し終えたあとなら）。 */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && GachaService.endingDone(player.server)) {
            give(player);
        }
    }
}
