package jp.amemaru.lostconnection.item;

import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.VitalsService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 起き上がりのメダル（12月14日。カジノの景品。ご判断「持っていると、倒れたときに一度だけ、その場で HP 30% で起き上がる
 * （使うとなくなる）」）。
 *
 * <ul>
 *   <li>持ち物（手に持たなくてよい）にあれば、HPが0になったとき、ダウンにならずにその場で起き上がる。メダルは1つ減る</li>
 *   <li>起き上がると、HPは最大の {@link #HP_PERCENT}%、仲間に起こしてもらったときと同じく、少しの間ダメージを受けない
 *       （config の {@code reviveInvulnerableSeconds}）</li>
 *   <li>奈落・/kill・決闘・仕掛けで倒れる（10階の凍った仲間が砕けたときなど）には効かない【補完】</li>
 * </ul>
 */
public class ReviveMedalItem extends Item {
    /** 起き上がったときのHP（最大の%）。 */
    public static final double HP_PERCENT = 30.0;

    public ReviveMedalItem(Properties properties) {
        super(properties);
    }

    /** 持ち物の、いちばん前のメダル（なければ空）。 */
    public static ItemStack find(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof ReviveMedalItem) {
                return stack;
            }
        }
        ItemStack off = player.getOffhandItem();
        return off.getItem() instanceof ReviveMedalItem ? off : ItemStack.EMPTY;
    }

    /** HPが0になった：メダルがあれば使って起き上がり、true（{@code DownHandler} から）。 */
    public static boolean tryRevive(ServerPlayer player, PlayerData data) {
        ItemStack medal = find(player);
        if (medal.isEmpty()) {
            return false;
        }
        medal.shrink(1);
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (!data.isStatsReady()) {
            LevelService.recompute(player, data);
        }
        data.down().setInvulnerableUntil(now + Math.round(ServerConfig.REVIVE_INVULNERABLE_SECONDS.get() * 20.0));
        data.setHp(Math.max(1.0, Math.floor(data.getStats().maxHp() * HP_PERCENT / 100.0)));
        data.markCombat(now);
        VitalsService.pushVanillaHealth(player, data);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.8, 0.5, 0.4);
        player.displayClientMessage(Component.translatable("message.amemaru.revive_medal.used").withStyle(ChatFormatting.GOLD), false);
        Component name = player.getDisplayName();
        for (ServerPlayer member : PartyService.onlineMembers(player)) {
            if (member != player) {
                member.sendSystemMessage(Component.translatable("message.amemaru.revive_medal.party", name).withStyle(ChatFormatting.GOLD));
            }
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.revive_medal.line1", Math.round(HP_PERCENT)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.amemaru.revive_medal.line2").withStyle(ChatFormatting.GRAY));
    }
}
