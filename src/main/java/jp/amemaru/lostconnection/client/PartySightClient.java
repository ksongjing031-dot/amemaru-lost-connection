package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import net.minecraft.client.Minecraft;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;

/**
 * 23章のユニーク「天門の羽根」の「導き」（12月7日。Phase 0-A 23章「パーティメンバーの位置が壁越しに輪郭で見える（ロスト状態『薄れ』
 * 『断線』でも消えない）」）。羽根を着けている人の画面でだけ、近くのパーティの仲間に輪郭（光る縁取り）を付ける。
 *
 * <p>輪郭は Minecraft の「光って見える」の縁取り（壁の向こうでも見える）を、この画面の中だけで付ける：エンティティの共有の印の
 * 「光って見える」（6番目）を、毎 tick 立てる（サーバーが印を送り直すと一度消えるので、次の tick で立て直す）。立てたものだけを、
 * 羽根を外したとき・仲間でなくなったときに戻す。ロスト状態は名前を隠すだけなので、輪郭は消えない。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class PartySightClient {
    public static final ResourceLocation FEATHER = AmemaruMod.id("heaven_feather");
    /** 輪郭が見える距離（ブロック。accessories/heaven_feather.json の party_sight と同じ）。 */
    static final double RANGE = 64.0;
    private static final int GLOWING_FLAG = 6;

    private static final Set<Integer> LIT = new HashSet<>();
    @Nullable
    private static EntityDataAccessor<Byte> sharedFlags;
    private static boolean lookedUp;

    private PartySightClient() {
    }

    /** 自分が羽根（導き）を着けているか。 */
    public static boolean active(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        for (ItemStack stack : AccessoryService.equipped(player)) {
            if (FEATHER.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()))) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            LIT.clear();
            return;
        }
        // 12月7日：最終決戦の段階4「最終断絶」では、仲間の印も見えない（0-A 17章「HUD・名前・パーティ表示がすべて消える」）。
        // 12月10日のご回答「切られている間だけ消す」：つながりが切れている間だけ
        boolean on = active(minecraft.player) && ClientParty.inParty() && !ClientFinale.blackout();
        if (!on && LIT.isEmpty()) {
            return;
        }
        EntityDataAccessor<Byte> flags = flags();
        if (flags == null) {
            return;
        }
        Set<Integer> now = new HashSet<>();
        if (on) {
            for (Player other : minecraft.level.players()) {
                if (other == minecraft.player || !ClientParty.isMember(other.getUUID())
                        || other.distanceToSqr(minecraft.player) > RANGE * RANGE) {
                    continue;
                }
                set(other, flags, true);
                now.add(other.getId());
            }
        }
        for (Integer id : LIT) {
            if (!now.contains(id)) {
                Entity entity = minecraft.level.getEntity(id);
                if (entity != null) {
                    set(entity, flags, false);
                }
            }
        }
        LIT.clear();
        LIT.addAll(now);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        LIT.clear();
    }

    private static void set(Entity entity, EntityDataAccessor<Byte> flags, boolean glowing) {
        byte value = entity.getEntityData().get(flags);
        byte next = (byte) (glowing ? value | 1 << GLOWING_FLAG : value & ~(1 << GLOWING_FLAG));
        if (next != value) {
            entity.getEntityData().set(flags, next);
        }
    }

    /** エンティティの共有の印（Entity の最初に登録された Byte の印。番号 0）を探す（名前は使わない）。見つからなければ null。 */
    @Nullable
    @SuppressWarnings("unchecked")
    private static EntityDataAccessor<Byte> flags() {
        if (lookedUp) {
            return sharedFlags;
        }
        lookedUp = true;
        try {
            for (Field field : Entity.class.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) || !EntityDataAccessor.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                field.setAccessible(true);
                EntityDataAccessor<?> accessor = (EntityDataAccessor<?>) field.get(null);
                if (accessor != null && accessor.getId() == 0) {
                    sharedFlags = (EntityDataAccessor<Byte>) accessor;
                    break;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            AmemaruMod.LOGGER.warn("[amemaru] Party sight (heaven feather) is not available: {}", e.toString());
            sharedFlags = null;
        }
        return sharedFlags;
    }
}
