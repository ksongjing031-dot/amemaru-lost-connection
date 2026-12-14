package jp.amemaru.lostconnection.fishing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

import javax.annotation.Nullable;
import java.util.List;

/**
 * ポッカの釣り具屋で売る竿（12月14日。ご指示「ポッカから買えるようにする『釣り竿』『いい釣り竿』『すごい釣り竿』の三種類を用意して、
 * 性能が上がれば入れ食いの効果が強くなる」）。
 *
 * <ul>
 *   <li>ふつうの釣り竿と同じに使える（このModの釣りのミニゲームも）</li>
 *   <li>入れ食い：投げてから魚が寄ってくるまでの待ち時間が短い（バニラの「入れ食い」のエンチャントと同じ仕組み。1段で5秒短い。
 *       エンチャントの入れ食いとも足し合わさる）。釣り竿 1段（5秒）・いい釣り竿 2段（10秒）・すごい釣り竿 4段（20秒）。
 *       待ち時間は5〜30秒なので、すごい釣り竿では、半分ほどが投げてすぐにかかる【補完】</li>
 *   <li>上の竿ほど壊れにくい（耐久 128・256・512。貸し竿はバニラの64）【補完】</li>
 * </ul>
 */
public class AnglerRodItem extends FishingRodItem {
    private final int tier;

    public AnglerRodItem(int tier, Properties properties) {
        super(properties);
        this.tier = Math.max(1, Math.min(3, tier));
    }

    public int tier() {
        return tier;
    }

    /** 入れ食いの段（1・2・4）。 */
    public int lureBonus() {
        return lureBonus(tier);
    }

    public static int lureBonus(int tier) {
        return tier >= 3 ? 4 : tier;
    }

    /** 耐久（128・256・512）。 */
    public static int durability(int tier) {
        return 64 << Math.max(1, Math.min(3, tier));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.fishing != null) {
            // 引く：バニラの釣り竿と同じ
            return super.use(level, player, hand);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!level.isClientSide()) {
            int lure = EnchantmentHelper.getFishingSpeedBonus(stack) + lureBonus();
            int luck = EnchantmentHelper.getFishingLuckBonus(stack);
            level.addFreshEntity(new FishingHook(player, level, luck, lure));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        player.gameEvent(GameEvent.ITEM_INTERACT_START);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.angler_rod.lure", lureBonus(), lureBonus() * 5).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.amemaru.angler_rod.durability", durability(tier)).withStyle(ChatFormatting.GRAY));
    }
}
