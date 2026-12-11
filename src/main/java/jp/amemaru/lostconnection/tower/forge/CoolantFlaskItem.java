package jp.amemaru.lostconnection.tower.forge;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 冷却材の瓶（12月1日。12階「溶岩の工房」の冷却材のタンクから出る）【補完】。右クリックで投げる（{@link CoolantFlask}）。
 * 4本まで重なる。その階を出ても持っていられるが、ほかの階では、ただの冷たい水。
 */
public class CoolantFlaskItem extends Item {
    public CoolantFlaskItem(Properties properties) {
        super(properties.stacksTo(4));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.6F,
                0.6F + level.getRandom().nextFloat() * 0.2F);
        if (!level.isClientSide()) {
            CoolantFlask flask = new CoolantFlask(level, player);
            flask.setItem(stack);
            flask.shootFromRotation(player, player.getXRot(), player.getYRot(), -10.0F, 1.0F, 0.6F);
            level.addFreshEntity(flask);
        }
        player.getCooldowns().addCooldown(this, 10);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.amemaru.coolant_flask.desc").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
