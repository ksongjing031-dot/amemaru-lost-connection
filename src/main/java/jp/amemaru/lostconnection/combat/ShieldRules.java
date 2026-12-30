package jp.amemaru.lostconnection.combat;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearItem;
import jp.amemaru.lostconnection.equipment.GearService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * 盾を構えられるとき（12月30日のご指示「盾を構えたまま弓を構えることが出来て一度もダメージを食らわないなどが起きる」【補完】）。
 *
 * <p>盾は右クリックで構えられる（バニラの盾と同じ。{@code AmemaruShieldItem}）。構えている間は、正面からの攻撃をすべて防ぐ。
 * もとの決まり「両手持ち：持っている間は盾が効かない」（Phase 2。弓・大剣・二刀の短剣・籠手）と「使えない装備は効かない」
 * （必要レベル・職業・壊れている。{@link GearService#activeGear}）は、盾のステータスにだけ効いていて、バニラの構えには効いて
 * いなかった。そのため、弓を持ったまま盾を構えて、左クリックで矢を射つづけられ、攻撃を一度も受けずに戦えていた。</p>
 *
 * <ul>
 *   <li>両手持ちの武器を利き手に持っている間と、その盾を使えない（必要レベルに足りない・職業がちがう・壊れている）ときは、
 *       盾を構えられない。構えている途中で両手持ちの武器に持ちかえたら、盾を下ろす</li>
 *   <li>それでも構えている形になったとき（ほかのModなど）も、盾では防げない（{@link ShieldBlockEvent} を止める）</li>
 *   <li>構えられないときは、画面の下に理由を出す（2秒に1回まで）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class ShieldRules {
    /** 構えられない理由。 */
    public enum Refusal {
        NONE(null),
        TWO_HANDED("message.amemaru.shield.two_handed"),
        UNUSABLE("message.amemaru.shield.unusable");

        private final String key;

        Refusal(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    /** 理由を出す間（tick）。 */
    private static final long TELL_TICKS = 40;
    private static final Map<UUID, Long> TOLD = new HashMap<>();

    /**
     * クライアントで「この人がこの盾を使えるか」を決めるもの（{@code ClientModEvents} が入れる。自分の画面の自分にだけ当てる。
     * ほかの人とサーバーでは使わない）。
     */
    private static volatile BiPredicate<Player, ItemStack> clientUsable = (player, stack) -> true;

    private ShieldRules() {
    }

    public static void setClientUsable(BiPredicate<Player, ItemStack> check) {
        clientUsable = check;
    }

    /** 盾として構えられる品か（このModの盾・バニラの盾）。 */
    public static boolean isShield(ItemStack stack) {
        return !stack.isEmpty() && stack.canPerformAction(ToolActions.SHIELD_BLOCK);
    }

    /** 利き手に両手持ちの武器を持っているか（{@code PassiveService#holdsShield} と同じ見方）。 */
    public static boolean twoHanded(Player player) {
        return player.getMainHandItem().getItem() instanceof GearItem weapon && weapon.isTwoHanded();
    }

    /** その盾を、いま構えられるか（構えられなければ理由）。盾でない品は {@link Refusal#NONE}。 */
    public static Refusal refusal(Player player, ItemStack shield) {
        if (!isShield(shield)) {
            return Refusal.NONE;
        }
        if (twoHanded(player)) {
            return Refusal.TWO_HANDED;
        }
        if (!(shield.getItem() instanceof GearItem)) {
            return Refusal.NONE;
        }
        boolean usable = player.level().isClientSide() ? clientUsable.test(player, shield) : usableOnServer(player, shield);
        return usable ? Refusal.NONE : Refusal.UNUSABLE;
    }

    /** サーバーで：その盾を使えるか（必要レベル・職業・壊れていないか。{@link GearService#usable}）。このModのデータがない人は使える。 */
    private static boolean usableOnServer(Player player, ItemStack shield) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        EquipmentDef def = EquipmentDefs.server().get(shield);
        if (data == null || def == null) {
            return true;
        }
        return GearService.usable(data, def) && !GearData.isBroken(shield, def);
    }

    /** 構えられない理由を、画面の下に出す（サーバーで。2秒に1回まで）。 */
    public static void tell(Player player, Refusal refusal) {
        if (refusal == Refusal.NONE || !(player instanceof ServerPlayer server)) {
            return;
        }
        long now = server.level().getGameTime();
        Long last = TOLD.get(server.getUUID());
        if (last != null && now - last < TELL_TICKS && now >= last) {
            return;
        }
        TOLD.put(server.getUUID(), now);
        server.displayClientMessage(Component.translatable(refusal.key()).withStyle(ChatFormatting.GRAY), true);
    }

    // ---------------------------------------------------------------- 構え始め・構えている間・防いだとき

    @SubscribeEvent
    public static void onUseStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player) {
            Refusal refusal = refusal(player, event.getItem());
            if (refusal != Refusal.NONE) {
                event.setCanceled(true);
                tell(player, refusal);
            }
        }
    }

    @SubscribeEvent
    public static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof Player player) {
            Refusal refusal = refusal(player, event.getItem());
            if (refusal != Refusal.NONE) {
                // サーバーとクライアントの両方で同じに下ろす（自分の画面でも、盾が下りる）
                player.stopUsingItem();
                tell(player, refusal);
            }
        }
    }

    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        if (event.getEntity() instanceof Player player && refusal(player, player.getUseItem()) != Refusal.NONE) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD.remove(event.getEntity().getUUID());
    }
}
