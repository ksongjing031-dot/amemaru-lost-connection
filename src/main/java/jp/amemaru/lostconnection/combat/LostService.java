package jp.amemaru.lostconnection.combat;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.StatType;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * ロスト状態（Phase 0-A 13章「ロスト状態は糸が一時的に切れた状態」。11月25日、7階から）。
 *
 * <p>共通の決まり（確定）：</p>
 * <ul>
 *   <li>仲間に触れれば解ける：味方のそばでしゃがみ、3秒触れる「結び直し」で、ほぼすべてのロスト状態が解ける。ヒーラーのほどく技
 *       （害のある状態をほどく。{@link jp.amemaru.lostconnection.job.HealService#cleanse}）と、消耗品「結び紐」でも解ける</li>
 *   <li>蘇生は妨げない（ダウンした仲間の蘇生は、どのロスト状態でもできる）</li>
 *   <li>「ロスト耐性」で短くなる（ステータスのロスト耐性。持続時間を最大50%まで短くする）</li>
 *   <li>ロスト状態のあいだは、画面の縁に白いノイズを出す（クライアント）</li>
 * </ul>
 * <p>結び直しは、しゃがんだ人と、そのそば {@link #RETIE_RANGE} ブロックのほかの人（パーティでなくてよい【補完】）の、どちらかに
 * ロスト状態があるときに数え、{@link #RETIE_TICKS} tick 続くと、ふたりともロスト状態が解ける【補完】。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class LostService {
    /** 結び直しにかかる時間（3秒）。 */
    public static final int RETIE_TICKS = 60;
    /** 結び直しで「そば」とする距離。 */
    public static final double RETIE_RANGE = 2.5;
    /** ロスト耐性で短くなる上限（%）。 */
    public static final double MAX_RESIST = 50.0;

    private static final Map<UUID, Retie> RETIE = new HashMap<>();
    private static final Set<UUID> TOLD = new HashSet<>();

    private record Retie(UUID partner, int ticks) {
    }

    private LostService() {
    }

    /**
     * ロスト状態の一覧（7階の「薄れ」・8階の「断線」「静寂」・10階の「忘却」・14階の「乱れ」・12月1日：15階の「届かぬ手」「孤立」
     * 「名奪い」）。
     */
    public static List<MobEffect> states() {
        return List.of(ModEffects.LOST_FADE.get(), ModEffects.LOST_SEVER.get(), ModEffects.LOST_SILENCE.get(),
                ModEffects.LOST_OBLIVION.get(), ModEffects.LOST_DISORDER.get(), ModEffects.LOST_UNREACHED.get(),
                ModEffects.LOST_ISOLATION.get(), ModEffects.LOST_NAMELESS.get());
    }

    /** 「忘却」の強さで、全忘却（スキル枠でなく、名前とパーティの欄と画面）。 */
    public static final int OBLIVION_ALL = 9;
    /** スキル枠の数（R・G・V・Z・X・C）。 */
    public static final int SKILL_SLOTS = 6;

    /**
     * 11月30日（10階）：忘却の刻印。{@code slot} のスキル枠を忘れる（その枠のスキルが使えない）。ロスト耐性で短くなる。もう全忘却なら
     * 何もしない。
     */
    public static void inflictOblivion(ServerPlayer player, int slot, int ticks) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator() || ticks <= 0 || slot < 0 || slot >= SKILL_SLOTS) {
            return;
        }
        MobEffectInstance current = player.getEffect(ModEffects.LOST_OBLIVION.get());
        if (current != null && current.getAmplifier() >= OBLIVION_ALL) {
            return;
        }
        int length = (int) Math.round(ticks * (1.0 - resist(player) / 100.0));
        if (length <= 0) {
            return;
        }
        boolean was = current != null;
        if (was) {
            player.removeEffect(ModEffects.LOST_OBLIVION.get());
        }
        player.addEffect(new MobEffectInstance(ModEffects.LOST_OBLIVION.get(), length, slot, false, true, true));
        if (!was) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                    SoundSource.PLAYERS, 0.8F, 0.5F);
            if (TOLD.add(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("message.amemaru.lost.retie_hint").withStyle(ChatFormatting.GRAY));
            }
        }
        player.displayClientMessage(Component.translatable("message.amemaru.lost.oblivion_slot_hit", slotKey(slot))
                .withStyle(ChatFormatting.WHITE), true);
    }

    /** 11月30日（10階）：全忘却（画面が白くなり、名前とパーティの欄が消える）。ロスト耐性で短くなる。 */
    public static void inflictTotalOblivion(ServerPlayer player, int ticks) {
        inflict(player, ModEffects.LOST_OBLIVION.get(), ticks, OBLIVION_ALL);
    }

    /** 忘れているスキル枠（なければ -1）。 */
    public static int forgottenSlot(net.minecraft.world.entity.player.Player player) {
        MobEffectInstance current = player.getEffect(ModEffects.LOST_OBLIVION.get());
        if (current == null || current.getAmplifier() >= SKILL_SLOTS) {
            return -1;
        }
        return current.getAmplifier();
    }

    /** 全忘却か。 */
    public static boolean totalOblivion(net.minecraft.world.entity.player.Player player) {
        MobEffectInstance current = player.getEffect(ModEffects.LOST_OBLIVION.get());
        return current != null && current.getAmplifier() >= OBLIVION_ALL;
    }

    /** スキル枠のキーの名前（R・G・V・Z・X・C）。 */
    public static String slotKey(int slot) {
        String keys = "RGVZXC";
        return slot >= 0 && slot < keys.length() ? String.valueOf(keys.charAt(slot)) : "?";
    }

    public static boolean isLost(MobEffect effect) {
        return states().contains(effect);
    }

    /** なにかのロスト状態にあるか。 */
    public static boolean anyLost(LivingEntity entity) {
        for (MobEffect effect : states()) {
            if (entity.hasEffect(effect)) {
                return true;
            }
        }
        return false;
    }

    /** ロスト耐性（%。ステータスと、装備の特殊効果 lost_resist の合計。0〜{@link #MAX_RESIST}）。 */
    public static double resist(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || !data.isStatsReady()) {
            return 0.0;
        }
        double sum = data.getStats().get(StatType.LOST_RESIST)
                + jp.amemaru.lostconnection.equipment.GearEffects.lostResist(player, data);
        return Math.max(0.0, Math.min(MAX_RESIST, sum));
    }

    /** ロスト状態にする（ticks はロスト耐性の分だけ短くなる。今の残りより短ければ、のばさない）。 */
    public static void inflict(ServerPlayer player, MobEffect state, int ticks) {
        inflict(player, state, ticks, 0);
    }

    /**
     * 強さつきでロスト状態にする（11月25日：8階のボスの「静寂の帳」は、静寂の強さ1。強い方を残す）。今の残りの方が長く、
     * 強さも同じか強ければ、何もしない。
     */
    public static void inflict(ServerPlayer player, MobEffect state, int ticks, int amplifier) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator() || ticks <= 0) {
            return;
        }
        double ward = state == jp.amemaru.lostconnection.core.registry.ModEffects.LOST_SILENCE.get()
                ? jp.amemaru.lostconnection.equipment.GearEffects.hushWard(player)
                : state == jp.amemaru.lostconnection.core.registry.ModEffects.LOST_SEVER.get()
                ? jp.amemaru.lostconnection.equipment.GearEffects.severWard(player)
                : state == jp.amemaru.lostconnection.core.registry.ModEffects.LOST_UNREACHED.get()
                ? jp.amemaru.lostconnection.equipment.GearEffects.reachWard(player) : 0.0;
        // 12月7日：静寂だけは、18階の祈願の★4「静けさの香袋」（静寂よけ）でさらに短くなる（ロスト耐性のあとにかける）。
        // 断線だけは、19階の祈願の★4「守り灯のお守り」（断線よけ）で、同じように短くなる。12月8日：届かぬ手だけは、20階の祈願の★4
        // 「手灯のお守り」（届かぬ手よけ）で、同じように短くなる
        int length = (int) Math.round(ticks * (1.0 - resist(player) / 100.0) * (1.0 - ward / 100.0));
        MobEffectInstance current = player.getEffect(state);
        if (length <= 0 || current != null && current.getDuration() >= length && current.getAmplifier() >= amplifier) {
            return;
        }
        if (current != null && current.getAmplifier() > amplifier) {
            amplifier = current.getAmplifier();
        }
        boolean was = player.hasEffect(state);
        if (was && current != null && current.getAmplifier() < amplifier) {
            player.removeEffect(state);
        }
        player.addEffect(new MobEffectInstance(state, Math.max(length, current == null ? 0 : current.getDuration()), amplifier, false, true,
                true));
        if (!was) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                    SoundSource.PLAYERS, 0.8F, 0.5F);
            String key = "message.amemaru.lost." + net.minecraftforge.registries.ForgeRegistries.MOB_EFFECTS.getKey(state).getPath();
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.WHITE), true);
            if (TOLD.add(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("message.amemaru.lost.retie_hint").withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /**
     * 12月7日：場所のしくみのロスト状態（18階の静寂の聖堂の「完全な静寂の区画」）：中にいる間は、ロスト耐性や装備（18階の祈願の★4
     * 「静けさの香袋」）で時間が短くなっても途切れないよう、少なくとも {@code ticks} は残す（1秒ごとにかけ直すので、20 tick より長く）。
     * 耐性や装備で短くなるのは、出たあとに残る時間だけ。強さは今のまま（なければ 0）。
     */
    public static void keep(ServerPlayer player, MobEffect state, int ticks) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator() || ticks <= 0) {
            return;
        }
        MobEffectInstance current = player.getEffect(state);
        if (current != null && current.getDuration() >= ticks) {
            return;
        }
        player.addEffect(new MobEffectInstance(state, ticks, current == null ? 0 : current.getAmplifier(), false, true, true));
    }

    /** ロスト状態をすべて解く（解いた数）。 */
    public static int clear(LivingEntity entity) {
        int n = 0;
        for (MobEffect effect : states()) {
            if (entity.hasEffect(effect)) {
                entity.removeEffect(effect);
                n++;
            }
        }
        return n;
    }

    // ================================================================ 結び直し

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.side != net.minecraftforge.fml.LogicalSide.SERVER) {
            onPlayerTickTimed(event);
            return;
        }
        long perfStart = Perf.begin(PERF_PLAYER);
        try {
            onPlayerTickTimed(event);
        } finally {
            Perf.end(PERF_PLAYER, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：このプレイヤーごとの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_PLAYER = Perf.playerKey(LostService.class);

    private static void onPlayerTickTimed(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        tickRetie(player, player.serverLevel().players());
    }

    /** 1 tick 分の結び直し（自動テストからも、まわりの人を渡して呼ぶ）。結び直したら true。 */
    public static boolean tickRetie(ServerPlayer player, Iterable<? extends ServerPlayer> around) {
        if (!player.isShiftKeyDown() || !player.isAlive() || player.isSpectator() || down(player)) {
            RETIE.remove(player.getUUID());
            return false;
        }
        ServerPlayer partner = partner(player, around);
        if (partner == null) {
            RETIE.remove(player.getUUID());
            return false;
        }
        Retie current = RETIE.get(player.getUUID());
        int ticks = current != null && current.partner().equals(partner.getUUID()) ? current.ticks() + 1 : 1;
        RETIE.put(player.getUUID(), new Retie(partner.getUUID(), ticks));
        ServerLevel level = player.serverLevel();
        if (ticks % 5 == 0) {
            Vec3 a = player.position().add(0, 1.0, 0);
            Vec3 b = partner.position().add(0, 1.0, 0);
            for (int i = 0; i <= 6; i++) {
                Vec3 p = a.lerp(b, i / 6.0);
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
        }
        int need = retieNeedTicks(player, partner);
        if (ticks % 10 == 0 && ticks < need) {
            int percent = ticks * 100 / need;
            player.displayClientMessage(Component.translatable("message.amemaru.lost.retying", partner.getDisplayName(), percent)
                    .withStyle(ChatFormatting.AQUA), true);
            partner.displayClientMessage(Component.translatable("message.amemaru.lost.retying", player.getDisplayName(), percent)
                    .withStyle(ChatFormatting.AQUA), true);
        }
        if (ticks < need) {
            return false;
        }
        RETIE.remove(player.getUUID());
        int n = clear(player) + clear(partner);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.3F);
        level.sendParticles(ParticleTypes.END_ROD, partner.getX(), partner.getY() + 1.0, partner.getZ(), 16, 0.4, 0.6, 0.4, 0.03);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 16, 0.4, 0.6, 0.4, 0.03);
        player.displayClientMessage(Component.translatable("message.amemaru.lost.retied", partner.getDisplayName()).withStyle(ChatFormatting.GOLD),
                true);
        partner.displayClientMessage(Component.translatable("message.amemaru.lost.retied", player.getDisplayName())
                .withStyle(ChatFormatting.GOLD), true);
        AmemaruMod.LOGGER.info("[amemaru] {} retied with {} ({} lost state(s) cleared)", player.getGameProfile().getName(),
                partner.getGameProfile().getName(), n);
        // 12月6日（17階）：記憶の庭園では、結び直すと記憶の花が咲く
        jp.amemaru.lostconnection.tower.garden.GardenService.onHelp(player, partner, jp.amemaru.lostconnection.tower.garden.GardenService.RETIE);
        // 11月30日：鏡像獣リフレクタとの戦いの間なら、そばの写し身の正体が見える（7階）
        jp.amemaru.lostconnection.enemy.boss.Reflecta.onRetied(level, player, partner);
        // 12月1日：結び直した覚え（執行者シリーズの武器「結び手の刃」。ふたりとも）
        jp.amemaru.lostconnection.equipment.GearEffects.onRetied(player);
        jp.amemaru.lostconnection.equipment.GearEffects.onRetied(partner);
        // 12月7日（その19の3の5）：執行者（15階）との戦いの、結び直しの数（初撃破で「断ち切れぬ糸巻き」）
        jp.amemaru.lostconnection.enemy.boss.Executor.noteRetie(player);
        jp.amemaru.lostconnection.enemy.boss.Executor.noteRetie(partner);
        return true;
    }

    /**
     * 結び直しにかかる tick（3秒）。15階のボスのレア「結び直しの外套」（{@code quick_retie}）を、ふたりのどちらかが着ていれば短くなる
     * （半分まで。12月1日）。
     */
    public static int retieNeedTicks(ServerPlayer player, @Nullable ServerPlayer partner) {
        double quick = jp.amemaru.lostconnection.equipment.GearEffects.quickRetie(player, partner);
        return Math.max(1, (int) Math.round(RETIE_TICKS * (1.0 - quick)));
    }

    /** 結び直しの相手：そばのほかの人で、どちらかにロスト状態があるとき（いちばん近い人）。 */
    @Nullable
    private static ServerPlayer partner(ServerPlayer player, Iterable<? extends ServerPlayer> around) {
        boolean self = anyLost(player);
        ServerPlayer best = null;
        double bestDistance = RETIE_RANGE * RETIE_RANGE;
        for (ServerPlayer other : around) {
            if (other == player || !other.isAlive() || other.isSpectator() || other.level() != player.level()) {
                continue;
            }
            if (!self && !anyLost(other)) {
                continue;
            }
            double d = other.distanceToSqr(player);
            if (d <= bestDistance) {
                bestDistance = d;
                best = other;
            }
        }
        return best;
    }

    private static boolean down(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        return data != null && data.down().isDown();
    }

    /** 結び直しの途中の tick 数（自動テスト用）。 */
    public static int retieTicks(ServerPlayer player) {
        Retie retie = RETIE.get(player.getUUID());
        return retie == null ? 0 : retie.ticks();
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        RETIE.remove(event.getEntity().getUUID());
        TOLD.remove(event.getEntity().getUUID());
    }
}
