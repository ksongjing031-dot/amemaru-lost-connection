package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.screen.TownMapScreen;
import jp.amemaru.lostconnection.core.registry.ModPaintings;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 12月22日：ギルドの街の地図の絵（{@code amemaru:town_map}）を右クリックすると、大きな地図の画面（{@link TownMapScreen}）を開く。
 * 絵を見るだけなので、サーバーには何も頼まない（右クリックの知らせはバニラのとおりサーバーへ行くが、絵は何もしない）。
 * しゃがんでいても開く。手に物を持っていても、物は使わない。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class TownMapClient {
    private TownMapClient() {
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide() || !isTownMap(event.getTarget())) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || event.getEntity() != minecraft.player) {
            return;
        }
        if (event.getHand() == InteractionHand.MAIN_HAND && !(minecraft.screen instanceof TownMapScreen)) {
            minecraft.setScreen(new TownMapScreen());
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** 街の地図の絵か */
    public static boolean isTownMap(Entity entity) {
        return entity instanceof Painting painting && painting.getVariant().is(ModPaintings.TOWN_MAP_KEY);
    }
}
