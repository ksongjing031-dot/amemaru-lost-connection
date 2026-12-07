package jp.amemaru.lostconnection.social;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.job.SkillExecutor;
import jp.amemaru.lostconnection.job.def.BuffKind;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.EmoteS2C;
import jp.amemaru.lostconnection.player.BuffState;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 12月7日（その19の3の5）：声援のエモート【補完】。Phase 0-A 23章のユニーク「虹橋の旗」の「声援：エモートで周りの味方の移動速度が10秒間+5%」
 * のための、だれでも使えるしぐさ（声援のキー。初期値：O）。
 *
 * <ul>
 *   <li>押すと、両手を上げて振る動き（{@code player_animation/emote_cheer.json}）が、本人とまわりの人に見える（{@link #RATE} tick に1回）</li>
 *   <li>虹橋の旗（{@code cheer}）を着けていると、七色の光が舞い、まわり {@link #RANGE} ブロックのほかのプレイヤーの移動の速さが
 *       {@code percent}%（{@code threshold} 秒）速くなる（もっと強い足の速さの強化がかかっていれば、そのまま）。効き目は
 *       {@link #CHEER_COOLDOWN} tick に1回</li>
 *   <li>ダウン中・観戦中は使えない</li>
 * </ul>
 */
public final class EmoteService {
    /** しぐさの間（tick）。 */
    public static final int RATE = 40;
    /** 声援の届く距離（ブロック）【補完】。 */
    public static final double RANGE = 8.0;
    /** 声援の効き目の間（tick）。10秒に1回【補完】。 */
    public static final int CHEER_COOLDOWN = 200;

    private static final Map<UUID, Long> LAST = new HashMap<>();
    private static final Map<UUID, Long> LAST_CHEER = new HashMap<>();

    private EmoteService() {
    }

    /** 声援のエモート。声援の効き目が届いた人数（しぐさだけなら0。しぐさもできなければ -1）。 */
    public static int emote(ServerPlayer player) {
        return emote(player, null);
    }

    /** {@link #emote(ServerPlayer)}。{@code among} は声援の届く人（null ならワールドの人。自動テストからも渡す）。 */
    public static int emote(ServerPlayer player, @javax.annotation.Nullable java.util.List<ServerPlayer> among) {
        if (!player.isAlive() || player.isSpectator() || DownHandler.isDown(player)) {
            return -1;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < RATE) {
            return -1;
        }
        LAST.put(player.getUUID(), now);
        SpecialEffect cheer = GearEffects.best(player, SpecialEffect.Type.CHEER);
        ModNetwork.sendToTrackingAndSelf(player, new EmoteS2C(player.getId(), cheer != null));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.6F,
                cheer != null ? 1.5F : 1.2F);
        if (cheer == null) {
            return 0;
        }
        Long lastCheer = LAST_CHEER.get(player.getUUID());
        if (lastCheer != null && now - lastCheer < CHEER_COOLDOWN) {
            return 0;
        }
        LAST_CHEER.put(player.getUUID(), now);
        int ticks = (int) Math.round(cheer.threshold() * 20.0);
        double haste = cheer.percent();
        int reached = 0;
        java.util.List<ServerPlayer> cheered = new java.util.ArrayList<>();
        for (ServerPlayer other : among != null ? among : level.players()) {
            if (other == player || other.isSpectator() || !other.isAlive() || other.distanceTo(player) > RANGE) {
                continue;
            }
            PlayerData data = PlayerDataCapability.get(other).orElse(null);
            if (data == null) {
                continue;
            }
            BuffState buffs = data.getBuffs();
            double current = buffs.haste(now);
            boolean stronger = current > haste;
            boolean longer = current >= haste && buffs.hasteUntil >= now + ticks;
            if (!stronger && !longer) {
                SkillExecutor.applyBuff(other, BuffKind.HASTE, ticks, haste, now, player);
            }
            other.displayClientMessage(Component.translatable("message.amemaru.emote.cheered", player.getDisplayName(),
                    Math.round(haste), Math.round(cheer.threshold())).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            cheered.add(other);
            reached++;
        }
        // 12月7日（その19の3の6）：声援の届いた人と、一緒に使った（共鳴）
        jp.amemaru.lostconnection.equipment.UniqueResonance.noteWith(player, "rainbow_banner", cheered);
        AmemaruMod.LOGGER.info("[amemaru] {} cheered with the rainbow banner ({} reached)", player.getGameProfile().getName(), reached);
        return reached;
    }

    /** 自動テスト：間を消す。 */
    public static void reset(UUID who) {
        LAST.remove(who);
        LAST_CHEER.remove(who);
    }
}
