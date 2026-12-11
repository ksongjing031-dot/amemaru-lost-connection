package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.UniqueResonance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * 12月7日（その19の3の6）：ユニーク装備の共鳴の光（クライアント）。0-A 23章「共鳴段階Ⅰ→Ⅱ→Ⅲで…光や部品が増える」【補完】。
 *
 * <ul>
 *   <li>共鳴Ⅱのユニーク装備を着けている・持っている人：1秒ごとに、体のまわりから光の粒がひとつ立ちのぼる</li>
 *   <li>共鳴Ⅲ：光の粒に加えて、体のまわりを、三つの小さな光の欠片（金と淡い紫）がゆっくり回る</li>
 * </ul>
 * <p>見えるのは、32ブロックのうちの人（自分も）。手・防具・アクセサリーの枠の品の、いちばん高い段階で決める。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientResonance {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.86F, 0.45F), 0.8F);
    private static final DustParticleOptions LILAC = new DustParticleOptions(new Vector3f(0.82F, 0.68F, 1.0F), 0.8F);

    private ClientResonance() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        long t = level.getGameTime();
        if (t % 2 != 0) {
            return;
        }
        for (Player player : level.players()) {
            if (player.distanceTo(minecraft.player) > 32.0F || player.isInvisible()) {
                continue;
            }
            int stage = stageOf(player);
            if (stage < 2) {
                continue;
            }
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            if (t % 20 == (player.getId() & 15)) {
                jp.amemaru.lostconnection.client.fx.FxBudget.add(level, ParticleTypes.END_ROD, x + (level.random.nextDouble() - 0.5) * 0.8, y + 0.4 + level.random.nextDouble() * 1.2,
                        z + (level.random.nextDouble() - 0.5) * 0.8, 0.0, 0.03, 0.0);
            }
            if (stage >= 3) {
                // 三つの光の欠片が、体のまわりを回る（4 tick ごとに、それぞれの位置に粒を置く）
                if (t % 4 == 0) {
                    double base = (t / 4.0) * 0.18 + player.getId();
                    for (int k = 0; k < 3; k++) {
                        double a = base + k * (Math.PI * 2.0 / 3.0);
                        double h = y + 1.0 + Math.sin(base * 0.7 + k) * 0.35;
                        jp.amemaru.lostconnection.client.fx.FxBudget.add(level, k == 1 ? LILAC : GOLD, x + Math.cos(a) * 0.85, h, z + Math.sin(a) * 0.85, 0.0, 0.0, 0.0);
                    }
                }
            }
        }
    }

    /** その人の、着けている・持っているユニーク装備の、いちばん高い共鳴の段階。 */
    static int stageOf(Player player) {
        int best = 1;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            best = Math.max(best, UniqueResonance.stage(player.getItemBySlot(slot)));
        }
        int[] curios = {best};
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> handler.getCurios().values().forEach(stacks -> {
            for (int i = 0; i < stacks.getSlots(); i++) {
                ItemStack stack = stacks.getStacks().getStackInSlot(i);
                curios[0] = Math.max(curios[0], UniqueResonance.stage(stack));
            }
        }));
        return curios[0];
    }
}
