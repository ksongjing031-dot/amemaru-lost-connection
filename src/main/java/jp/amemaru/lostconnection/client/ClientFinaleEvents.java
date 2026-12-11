package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * 最終決戦（クライアント。12月7日。Phase 8 その19の2の2）：
 *
 * <ul>
 *   <li>「結び」キー（{@link KeyBindings#MUSUBI}）：問いかけの間は答えの画面をもう一度開き、段階5「結び」では、合図に合わせて結ぶ</li>
 *   <li>段階4「最終断絶」の間は、HUD・名前・パーティ表示がすべて消える（0-A 17章）。残すのは、チャット（声）・照準・字幕と場面の字・
 *       題・画面の縁の演出だけ【補完】。ほかのプレイヤーの名前の札も出さない。12月10日のご回答「切られている間だけ消す」で、消えるのは
 *       最終断絶の波で自分のつながりが切れている間だけ（結び直すと戻る。{@link ClientFinale#blackout}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientFinaleEvents {
    /** 最終断絶の間も出すもの。 */
    private static final Set<ResourceLocation> KEEP = Set.of(VanillaGuiOverlay.CHAT_PANEL.id(), VanillaGuiOverlay.CROSSHAIR.id(),
            VanillaGuiOverlay.SUBTITLES.id(), VanillaGuiOverlay.TITLE_TEXT.id(), VanillaGuiOverlay.VIGNETTE.id(), AmemaruMod.id("story"),
            AmemaruMod.id("finale"), AmemaruMod.id("boss_fx"), AmemaruMod.id("lost_noise"));

    private ClientFinaleEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        while (KeyBindings.MUSUBI.consumeClick()) {
            ClientFinale.onMusubiKey();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (ClientFinale.blackout() && !KEEP.contains(event.getOverlay().id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNameTag(RenderNameTagEvent event) {
        if (ClientFinale.blackout() && event.getEntity() instanceof Player) {
            event.setResult(Event.Result.DENY);
        }
    }
}
