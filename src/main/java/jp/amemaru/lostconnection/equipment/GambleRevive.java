package jp.amemaru.lostconnection.equipment;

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

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * ギャンブラーの意地（12月14日。カジノの景品「ギャンブラー装備」の一式の効果。ご指示「4つフルセットでつけることによって、倒れたときに
 * 一度だけ、その場で HP 30% で起き上がる」・ご判断「1回の戦闘に1回」）。
 *
 * <ul>
 *   <li>4つとも着ていて（レベル・職業・壊れていない）、HPが0になったとき、ダウンにならずに、その場で HP {@code percent}% で起き上がる。
 *       仲間に起こしてもらったときと同じく、少しの間ダメージを受けない（設定 {@code reviveInvulnerableSeconds}）</li>
 *   <li>1回の戦闘につき1回。戦闘は、前に攻撃した・受けたときから、戦闘の外とみなす秒（設定 {@code outOfCombatSeconds}）がたつと、
 *       次の戦闘（零の欠片の「零位」と同じ数え方）。起き上がったあと、しばらく戦わなければ、次の戦闘でまた効く</li>
 *   <li>奈落・/kill・決闘・仕掛けで倒れる（10階の凍った仲間が砕けたときなど）には効かない【補完】</li>
 * </ul>
 */
public final class GambleRevive {
    /** 起き上がった時刻（その戦闘で使ったか）。 */
    private static final Map<UUID, Long> USED = new HashMap<>();

    private GambleRevive() {
    }

    /** 一式の効果（ギャンブラーの意地）。着ていなければ null。 */
    @Nullable
    public static SpecialEffect effect(ServerPlayer player, PlayerData data) {
        SpecialEffect best = null;
        for (SpecialEffect effect : GearService.setEffects(player, data)) {
            if (effect.type() == SpecialEffect.Type.GAMBLE_REVIVE && (best == null || effect.percent() > best.percent())) {
                best = effect;
            }
        }
        return best;
    }

    /** この戦闘で、まだ起き上がれるか。 */
    public static boolean ready(ServerPlayer player, PlayerData data) {
        Long used = USED.get(player.getUUID());
        return used == null || used < data.getCombatStartTick();
    }

    /** HPが0になった：一式を着ていて、この戦闘でまだ使っていなければ、起き上がって true（{@code DownHandler} から）。 */
    public static boolean tryRevive(ServerPlayer player, PlayerData data, long now) {
        SpecialEffect effect = effect(player, data);
        if (effect == null || !ready(player, data)) {
            return false;
        }
        USED.put(player.getUUID(), now);
        if (!data.isStatsReady()) {
            LevelService.recompute(player, data);
        }
        double percent = Math.max(1.0, Math.min(100.0, effect.percent()));
        data.down().setInvulnerableUntil(now + Math.round(ServerConfig.REVIVE_INVULNERABLE_SECONDS.get() * 20.0));
        data.setHp(Math.max(1.0, Math.floor(data.getStats().maxHp() * percent / 100.0)));
        data.markCombat(now);
        VitalsService.pushVanillaHealth(player, data);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 0.7F);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.8, 0.5, 0.4);
        player.displayClientMessage(Component.translatable("message.amemaru.gamble_revive.used").withStyle(ChatFormatting.GOLD), false);
        Component name = player.getDisplayName();
        for (ServerPlayer member : PartyService.onlineMembers(player)) {
            if (member != player) {
                member.sendSystemMessage(Component.translatable("message.amemaru.gamble_revive.party", name).withStyle(ChatFormatting.GOLD));
            }
        }
        return true;
    }

    /** 自動テスト：使った記録を消す。 */
    public static void clearForTest(ServerPlayer player) {
        USED.remove(player.getUUID());
    }
}
