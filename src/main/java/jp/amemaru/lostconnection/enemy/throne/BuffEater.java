package jp.amemaru.lostconnection.enemy.throne;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.player.BuffState;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * 記憶喰い（10階）が食べる「強化」（11月30日。Phase 0-A 9章の10階「記憶喰い（倒されると周囲のプレイヤーの強化を消す）」。NULL の力
 * 「零化（ゼロに戻す）：力・強化・数を消す」）【補完】。
 *
 * <ul>
 *   <li>{@link #devourAll}：スキルでかかっている強化（{@link BuffState}）と、このModのよい効果（アイコン）をすべて消す。結晶菓子の
 *       強化（{@code candy_*}）は食べ物なので消さない</li>
 *   <li>{@link #devourOne}：噛みつきで、連携支援と障壁を食べる（どちらかがあれば true）</li>
 * </ul>
 */
public final class BuffEater {
    private BuffEater() {
    }

    /** すべての強化を消す。消した数（アイコンの数と、強化があったか）。 */
    public static int devourAll(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        long now = player.level().getGameTime();
        int count = 0;
        if (data != null && active(data.getBuffs(), now)) {
            data.getBuffs().clear();
            count++;
        }
        List<MobEffect> remove = new ArrayList<>();
        for (MobEffectInstance instance : player.getActiveEffects()) {
            MobEffect effect = instance.getEffect();
            ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(effect);
            if (effect.getCategory() == MobEffectCategory.BENEFICIAL && id != null && id.getNamespace().equals(AmemaruMod.MOD_ID)
                    && !id.getPath().startsWith("candy_")) {
                remove.add(effect);
            }
        }
        for (MobEffect effect : remove) {
            player.removeEffect(effect);
        }
        if (data != null && count + remove.size() > 0) {
            data.markDirty(PlayerData.SYNC_STATS);
        }
        return Math.max(count, remove.size());
    }

    /** 噛みつき：連携支援と障壁を食べる。食べたら true。 */
    public static boolean devourOne(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return false;
        }
        BuffState buffs = data.getBuffs();
        long now = player.level().getGameTime();
        boolean ate = false;
        if (buffs.supportUntil > now && buffs.supportBonus > 0) {
            buffs.consumeSupport();
            player.removeEffect(ModEffects.LINK_SUPPORT.get());
            ate = true;
        }
        if (buffs.barrier(now)) {
            buffs.clearBarrier();
            player.removeEffect(ModEffects.BARRIER.get());
            ate = true;
        }
        return ate;
    }

    /** なにか強化がかかっているか（ざっと：時刻のある強化のどれか）。 */
    private static boolean active(BuffState b, long now) {
        return b.rampartUntil > now || b.unyieldingUntil > now || b.fortressUntil > now || b.bondUntil > now || b.wardUntil > now
                || b.barrierUntil > now || b.supportUntil > now || b.defenseUpUntil > now || b.protectUntil > now || b.critUpUntil > now
                || b.hasteUntil > now || b.empowerUntil > now || b.aimUntil > now || b.threadUntil > now || b.guardianUntil > now
                || b.starRingUntil > now || b.cloneUntil > now || b.venomUntil > now || b.bowDanceUntil > now || b.powerUpUntil > now
                || b.quickChantUntil > now || b.evadeUntil > now || b.endlessFlowUntil > now || b.regenUntil > now || b.stealthUntil > now;
    }
}
