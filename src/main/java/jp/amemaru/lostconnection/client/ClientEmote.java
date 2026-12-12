package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.c2s.EmoteC2S;
import jp.amemaru.lostconnection.network.s2c.EmoteS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/**
 * 12月7日（その19の3の5）：声援のエモート（クライアント）。キー（{@link KeyBindings#EMOTE}）でサーバーに頼み、返ってきたら、その人の
 * 動き（{@code emote_cheer}）と光を出す。虹橋の旗を着けている人は、七色の光の粒が舞う。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientEmote {
    /** 虹の七色（赤・橙・黄・緑・青・藍・紫）。 */
    private static final int[] RAINBOW = {0xFF5A5A, 0xFFA24A, 0xFFE15A, 0x6EDC6E, 0x5AB4FF, 0x6A6AFF, 0xC27AFF};

    private ClientEmote() {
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
        while (KeyBindings.EMOTE.consumeClick()) {
            if (minecraft.screen == null) {
                ModNetwork.sendToServer(new EmoteC2S());
            }
        }
    }

    public static void handle(EmoteS2C message) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        Entity entity = level.getEntity(message.playerId());
        if (!(entity instanceof AbstractClientPlayer player)) {
            return;
        }
        PlayerAnimations.play(player, "emote_cheer");
        double x = player.getX();
        double y = player.getY() + player.getBbHeight() + 0.2;
        double z = player.getZ();
        for (int i = 0; i < 6; i++) {
            jp.amemaru.lostconnection.client.fx.FxBudget.add(level, ParticleTypes.NOTE, x + (level.random.nextDouble() - 0.5) * 0.8, y + level.random.nextDouble() * 0.4,
                    z + (level.random.nextDouble() - 0.5) * 0.8, level.random.nextInt(24) / 24.0, 0.0, 0.0);
        }
        if (message.banner()) {
            // 虹橋の旗：背中の旗から、七色の光の粒が輪になって広がる
            for (int i = 0; i < 42; i++) {
                int rgb = RAINBOW[i % RAINBOW.length];
                DustParticleOptions dust = new DustParticleOptions(new Vector3f(((rgb >> 16) & 0xFF) / 255.0F, ((rgb >> 8) & 0xFF) / 255.0F,
                        (rgb & 0xFF) / 255.0F), 1.1F);
                double a = 2.0 * Math.PI * i / 42.0;
                double r = 0.6 + (i % 3) * 0.35;
                jp.amemaru.lostconnection.client.fx.FxBudget.add(level, dust, x + Math.cos(a) * r, player.getY() + 1.2 + (i % 7) * 0.12, z + Math.sin(a) * r,
                        Math.cos(a) * 0.08, 0.05, Math.sin(a) * 0.08);
            }
        }
    }
}
