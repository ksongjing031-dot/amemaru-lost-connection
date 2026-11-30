package jp.amemaru.lostconnection.job;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.CombatService;
import jp.amemaru.lostconnection.combat.CombatTargets;
import jp.amemaru.lostconnection.combat.StatusService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.job.def.BuffKind;
import jp.amemaru.lostconnection.job.def.EffectDef;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.job.def.SkillTreeDef;
import jp.amemaru.lostconnection.network.s2c.CombatTextS2C;
import jp.amemaru.lostconnection.network.s2c.StatusFxS2C;
import jp.amemaru.lostconnection.player.BuffState;
import jp.amemaru.lostconnection.player.CastState;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 型（かた）の効き目（11月30日。改善計画 B-3「スキルツリーの成長設計」。docs/phase8_1130_form.md）。
 *
 * <p>型の節（スキルツリーの {@code kind} が {@code form} の節）は、数値ではなく技の動きを変える。節の効き目（{@code effect}）ごとに、
 * ここで動きを変える。値は節の {@code params}（tools/datagen/build_skill_trees.py の FORMS。数値は【補完】）。まずウィザード：</p>
 * <ul>
 *   <li>大詠唱：長い詠唱と奥義を唱えはじめると詠唱の膜（障壁。強い一撃でも途切れない）・長い詠唱が強い。重ね詠み／歩み詠み・
 *       隙詠み／膜返し・天文詠唱</li>
 *   <li>連唱：短い詠唱を放つたびに連唱が重なり、短い詠唱が速くなる。流れ唱え／即時つなぎ・解き放ち／名残の響き・連唱・極</li>
 *   <li>星結び：仲間の攻撃で星痕が弾ける。照らす星／星渡り・星の癒し／星の楔・星結び・極</li>
 * </ul>
 */
public final class FormService {
    // ---- 大詠唱
    public static final String GRAND = "grand";
    public static final String GRAND_STACK = "grand_stack";
    public static final String GRAND_WALK = "grand_walk";
    public static final String GRAND_OPEN = "grand_open";
    public static final String GRAND_RECOIL = "grand_recoil";
    public static final String GRAND_PEAK = "grand_peak";
    // ---- 連唱
    public static final String CHAIN = "chain";
    public static final String CHAIN_FLOW = "chain_flow";
    public static final String CHAIN_LINK = "chain_link";
    public static final String CHAIN_RELEASE = "chain_release";
    public static final String CHAIN_ECHO = "chain_echo";
    public static final String CHAIN_PEAK = "chain_peak";
    // ---- 星結び
    public static final String STARS = "stars";
    public static final String STARS_GUIDE = "stars_guide";
    public static final String STARS_HOP = "stars_hop";
    public static final String STARS_MEND = "stars_mend";
    public static final String STARS_WEDGE = "stars_wedge";
    public static final String STARS_PEAK = "stars_peak";

    private static final ResourceLocation STAR_BURST = AmemaruMod.id("wizard/star_burst");
    /** 星渡りで刻む星痕の時間（tick。星の環・彗星と同じ8秒）。 */
    private static final int HOP_BRAND_TICKS = 160;

    private FormService() {
    }

    // ---------------------------------------------------------------- 調べる

    /** その効き目の型の節を、今の職業のツリーで取っていれば、その節（なければ null）。 */
    @Nullable
    public static SkillTreeDef.Node find(PlayerData data, String effect) {
        if (!data.hasCombatJob() || data.getTreeNodes().isEmpty()) {
            return null;
        }
        SkillTreeDef tree = SkillRegistry.get().tree(data.getCombatJob());
        SkillTreeDef.Node node = tree == null ? null : tree.formNode(effect);
        return node != null && data.hasTreeNode(node.id()) ? node : null;
    }

    public static boolean has(PlayerData data, String effect) {
        return find(data, effect) != null;
    }

    /** 型の技の節（その型も取っているときだけ。なければ null）。 */
    @Nullable
    private static SkillTreeDef.Node technique(PlayerData data, String form, String effect) {
        return has(data, form) ? find(data, effect) : null;
    }

    private static boolean longKind(SkillDef skill, int rank) {
        SkillDef.CastKind kind = skill.castKind(rank);
        return kind == SkillDef.CastKind.LONG || kind == SkillDef.CastKind.ULTIMATE;
    }

    private static boolean shortKind(SkillDef skill, int rank) {
        return skill.castKind(rank) == SkillDef.CastKind.SHORT;
    }

    private static int ticks(double seconds) {
        return (int) Math.max(1, Math.round(seconds * 20.0));
    }

    // ---------------------------------------------------------------- 連唱

    /** 今の連唱の重なり（時間切れなら0）。 */
    public static int chainStacks(PlayerData data, long now) {
        BuffState buffs = data.getBuffs();
        return now < buffs.chainUntil ? buffs.chainStacks : 0;
    }

    /** 連唱の上限。 */
    public static int chainMax(PlayerData data) {
        SkillTreeDef.Node chain = find(data, CHAIN);
        return chain == null ? 3 : (int) Math.max(1, Math.round(chain.param("max", 3)));
    }

    /** 連唱を1つ重ねる（上限まで。時間はのび直す）。 */
    public static void addChainStack(ServerPlayer player, PlayerData data, long now) {
        SkillTreeDef.Node chain = find(data, CHAIN);
        if (chain == null) {
            return;
        }
        BuffState buffs = data.getBuffs();
        int max = chainMax(data);
        buffs.chainStacks = Math.min(max, chainStacks(data, now) + 1);
        buffs.chainUntil = now + ticks(chain.param("seconds", 6));
        StringBuilder pips = new StringBuilder();
        for (int i = 0; i < max; i++) {
            pips.append(i < buffs.chainStacks ? "●" : "○");
        }
        player.displayClientMessage(Component.translatable("message.amemaru.form.chain", pips.toString()).withStyle(ChatFormatting.AQUA), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                0.8F, 1.0F + 0.2F * buffs.chainStacks);
    }

    // ---------------------------------------------------------------- 詠唱の長さ・動き

    /** 型による詠唱の倍率（{@code SkillService.castTicks}）：連唱（短い詠唱）・重ね詠みと解き放ち（長い詠唱と奥義）。 */
    public static double castMultiplier(PlayerData data, SkillDef skill, int rank, long now) {
        if (skill.cast(rank) <= 0) {
            return 1.0;
        }
        double multiplier = 1.0;
        if (shortKind(skill, rank)) {
            SkillTreeDef.Node chain = find(data, CHAIN);
            int stacks = chainStacks(data, now);
            if (chain != null && stacks > 0) {
                multiplier *= Math.max(0.1, 1.0 - chain.param("shorten", 20) / 100.0 * stacks);
            }
        } else if (longKind(skill, rank)) {
            SkillTreeDef.Node stack = technique(data, GRAND, GRAND_STACK);
            if (stack != null && now < data.getBuffs().formStackUntil) {
                multiplier *= Math.max(0.1, 1.0 - stack.param("shorten", 40) / 100.0);
            }
            SkillTreeDef.Node release = technique(data, CHAIN, CHAIN_RELEASE);
            if (release != null && chainStacks(data, now) >= chainMax(data)) {
                multiplier *= Math.max(0.1, 1.0 - release.param("shorten", 50) / 100.0);
            }
        }
        return multiplier;
    }

    /** 天文詠唱：この長い詠唱（奥義はのぞく）を、詠唱なしで放てるか。 */
    public static boolean freeLongCast(PlayerData data, SkillDef skill, int rank, long now) {
        return skill.castKind(rank) == SkillDef.CastKind.LONG && now < data.getBuffs().formInstantUntil
                && technique(data, GRAND, GRAND_PEAK) != null;
    }

    /** 流れ唱え：この短い詠唱の間は、ふつうの速さで歩けるか（詠唱中の効き目をつけない）。 */
    public static boolean flowChant(PlayerData data, SkillDef skill, int rank, long now) {
        if (!shortKind(skill, rank)) {
            return false;
        }
        SkillTreeDef.Node flow = technique(data, CHAIN, CHAIN_FLOW);
        return flow != null && chainStacks(data, now) >= flow.param("need", 2);
    }

    /** 歩み詠み：この長い詠唱（奥義も）の間も、半分の速さで歩けるか（足を止める硬直をつけない）。 */
    public static boolean walkChant(PlayerData data, SkillDef skill, int rank) {
        return longKind(skill, rank) && technique(data, GRAND, GRAND_WALK) != null;
    }

    // ---------------------------------------------------------------- 詠唱を始めた・唱えきった・すぐに放った

    /** 詠唱を始めた（{@code SkillService.startCast}）：詠唱の膜をはる。重ね詠みと解き放ちを使う。 */
    public static void onCastStart(ServerPlayer player, PlayerData data, SkillDef skill, int rank, int castTicks, long now) {
        if (!longKind(skill, rank)) {
            return;
        }
        BuffState buffs = data.getBuffs();
        SkillTreeDef.Node grand = find(data, GRAND);
        if (grand != null) {
            double film = grand.param("film", 1.2);
            SkillTreeDef.Node walk = find(data, GRAND_WALK);
            if (walk != null) {
                film *= walk.param("film_scale", 0.6);
            }
            double amount = data.getStats().get(StatType.MAGIC) * film;
            SkillExecutor.applyBarrier(player, amount, castTicks + ticks(grand.param("film_extra", 1.0)), now);
            buffs.filmCastStart = now;
            player.serverLevel().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.6, 0.8, 0.6, 0.6);
        }
        if (now < buffs.formStackUntil && technique(data, GRAND, GRAND_STACK) != null) {
            buffs.formStackUntil = 0;
        }
        if (technique(data, CHAIN, CHAIN_RELEASE) != null && chainStacks(data, now) >= chainMax(data)) {
            // 連唱をすべて使って、長い詠唱を速める（使い切ったので、名残の響きは鳴らない）
            buffs.chainStacks = 0;
            buffs.chainUntil = 0;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS,
                    0.9F, 1.3F);
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 16, 0.5, 0.6, 0.5, 0.05);
        }
    }

    /** 詠唱を唱えきって放った（{@code SkillService.finishCast}）：重ね詠み・天文詠唱・連唱。 */
    public static void onCastFinished(ServerPlayer player, PlayerData data, SkillDef skill, int rank, long now) {
        BuffState buffs = data.getBuffs();
        if (longKind(skill, rank)) {
            SkillTreeDef.Node stack = technique(data, GRAND, GRAND_STACK);
            if (stack != null) {
                buffs.formStackUntil = now + ticks(stack.param("seconds", 8));
            }
            SkillTreeDef.Node peak = technique(data, GRAND, GRAND_PEAK);
            if (peak != null && now >= buffs.formInstantReadyAt) {
                double window = peak.param("window", 4);
                buffs.formInstantUntil = now + ticks(window);
                player.displayClientMessage(Component.translatable("message.amemaru.form.instant_ready", trim(window))
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS,
                        0.6F, 1.6F);
            }
        } else if (shortKind(skill, rank)) {
            addChainStack(player, data, now);
        }
    }

    /** すぐに（詠唱なしで）放った（{@code SkillService.tryUse}）：天文詠唱を使った・即時つなぎ。 */
    public static void onInstantUse(ServerPlayer player, PlayerData data, SkillDef skill, int rank, long now) {
        BuffState buffs = data.getBuffs();
        if (skill.castKind(rank) == SkillDef.CastKind.LONG) {
            // 天文詠唱で、詠唱なしに放った（次に使えるのは、決まった秒のあと）
            SkillTreeDef.Node peak = find(data, GRAND_PEAK);
            buffs.formInstantUntil = 0;
            buffs.formInstantReadyAt = now + ticks(peak == null ? 30 : peak.param("cooldown", 30));
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.6, player.getZ(), 20, 0.4, 0.4, 0.4, 0.08);
            return;
        }
        if (skill.castKind(rank) == SkillDef.CastKind.NONE && !skill.isCharged() && skill.dealsDamage()) {
            SkillTreeDef.Node link = technique(data, CHAIN, CHAIN_LINK);
            if (link != null && now >= buffs.chainLinkAt) {
                buffs.chainLinkAt = now + ticks(link.param("interval", 3));
                addChainStack(player, data, now);
            }
        }
    }

    /**
     * 放つとき（{@code SkillService.execute}）：大詠唱（長い詠唱と奥義のダメージ・隙詠み）と、連唱・極（連唱が最大のときの短い詠唱は、
     * 覚醒の「もう一度」と同じしくみで、もう一度響く）。
     */
    public static void prepare(SkillContext ctx, PlayerData data, SkillDef skill, int rank, long now) {
        if (longKind(skill, rank)) {
            SkillTreeDef.Node grand = find(data, GRAND);
            if (grand != null) {
                ctx.multiplier *= 1.0 + grand.param("long_damage", 10) / 100.0;
                SkillTreeDef.Node open = find(data, GRAND_OPEN);
                if (open != null) {
                    ctx.formOpeningStagger = ticks(open.param("stagger", 2.0));
                }
            }
        } else if (shortKind(skill, rank) && skill.dealsDamage()) {
            SkillTreeDef.Node peak = technique(data, CHAIN, CHAIN_PEAK);
            if (peak != null && chainStacks(data, now) >= chainMax(data)) {
                ctx.awakenEcho = Math.max(ctx.awakenEcho, peak.param("percent", 50));
            }
        }
    }

    /** 毎 tick（{@code SkillService.tick}）：連唱の時間切れ（名残の響き）。 */
    public static void tick(ServerPlayer player, PlayerData data, long now) {
        BuffState buffs = data.getBuffs();
        if (buffs.chainStacks <= 0 || now < buffs.chainUntil) {
            return;
        }
        int stacks = buffs.chainStacks;
        buffs.chainStacks = 0;
        SkillTreeDef.Node echo = technique(data, CHAIN, CHAIN_ECHO);
        if (echo != null && player.isAlive()) {
            chainEcho(player, data, echo, stacks);
        }
    }

    /** 名残の響き：まわりの敵に、魔力×値×連唱の数のダメージ。当てた数を返す。 */
    public static int chainEcho(ServerPlayer player, PlayerData data, SkillTreeDef.Node echo, int stacks) {
        double radius = echo.param("radius", 5);
        double power = data.getStats().get(StatType.MAGIC) * echo.param("power", 0.6) * stacks;
        int hit = 0;
        for (LivingEntity enemy : enemiesAround(player, player.position(), radius)) {
            if (CombatService.dealStatusDamage(enemy, power, player, CombatTextS2C.Kind.DAMAGE) > 0) {
                hit++;
            }
        }
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0 * i / 24.0;
            level.sendParticles(ParticleTypes.END_ROD, player.getX() + Math.cos(angle) * radius * 0.8, player.getY() + 0.3,
                    player.getZ() + Math.sin(angle) * radius * 0.8, 1, 0.0, 0.05, 0.0, 0.0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.displayClientMessage(Component.translatable("message.amemaru.form.chain_echo", stacks).withStyle(ChatFormatting.AQUA), true);
        return hit;
    }

    // ---------------------------------------------------------------- 詠唱の膜（大詠唱）

    /**
     * 強い一撃を、守りの中で受けた（{@code SkillService.interruptCast}）：その詠唱の膜が受け止めたなら、膜返し（まわりの敵を押し返し、
     * 凍えを重ねる。1回の詠唱で1度）。
     *
     * @return 膜返しが出たか
     */
    public static boolean onFilmHit(ServerPlayer player, PlayerData data, CastState casting, long now) {
        BuffState buffs = data.getBuffs();
        if (buffs.filmCastStart != casting.startTick() || !buffs.barrier(now)) {
            return false;
        }
        SkillTreeDef.Node recoil = technique(data, GRAND, GRAND_RECOIL);
        if (recoil == null) {
            return false;
        }
        buffs.filmCastStart = -1;
        double radius = recoil.param("radius", 4);
        double push = recoil.param("push", 0.8);
        int chill = (int) Math.max(1, Math.round(recoil.param("chill", 2)));
        for (LivingEntity enemy : enemiesAround(player, player.position(), radius)) {
            enemy.knockback(push, player.getX() - enemy.getX(), player.getZ() - enemy.getZ());
            enemy.hurtMarked = true;
            StatusService.addChill(enemy, chill, 100, 4, 0, 0, player);
        }
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 40, radius * 0.4, 0.6, radius * 0.4, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("message.amemaru.form.film_recoil").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    // ---------------------------------------------------------------- 星結び

    /**
     * プレイヤーの攻撃が当たった（{@code HitHooks.afterHit}）：近くに星結びのウィザード（打った人のほか）がいて、星痕が決まった数より
     * 多ければ、そのウィザードが星痕を弾けさせる（いちばん近いウィザード）。
     */
    public static void onPlayerHit(ServerPlayer attacker, LivingEntity target, long now) {
        if (!target.isAlive() || StatusService.brands(target) <= 0) {
            return;
        }
        ServerPlayer best = null;
        PlayerData bestData = null;
        double bestDistance = Double.MAX_VALUE;
        for (ServerPlayer wizard : attacker.serverLevel().players()) {
            if (wizard == attacker || !wizard.isAlive() || wizard.isSpectator()) {
                continue;
            }
            PlayerData data = PlayerDataCapability.get(wizard).orElse(null);
            SkillTreeDef.Node stars = data == null ? null : find(data, STARS);
            if (stars == null || StatusService.brands(target) < stars.param("need", 3)) {
                continue;
            }
            double range = stars.param("range", 24);
            double distance = wizard.distanceToSqr(target);
            if (distance <= range * range && distance < bestDistance) {
                best = wizard;
                bestData = data;
                bestDistance = distance;
            }
        }
        if (best != null) {
            allyDetonate(best, bestData, attacker, target, now);
        }
    }

    /**
     * 星結び：仲間（{@code ally}）の攻撃で、ウィザードの星痕を弾けさせる（星爆と同じ弾け方で、威力は節の値の%。ウィザードの技の
     * ダメージとして与える）。弾けた数を返す（弾けなければ0）。
     */
    public static int allyDetonate(ServerPlayer wizard, PlayerData data, ServerPlayer ally, LivingEntity target, long now) {
        SkillTreeDef.Node stars = find(data, STARS);
        if (stars == null || !target.isAlive() || StatusService.brands(target) < stars.param("need", 3)) {
            return 0;
        }
        SkillRegistry.Snapshot snapshot = SkillRegistry.get();
        SkillDef burst = snapshot.skill(STAR_BURST);
        EffectDef detonate = null;
        if (burst != null) {
            for (EffectDef effect : burst.effects()) {
                if (effect.type() == EffectDef.Type.DETONATE && effect.stat() != null) {
                    detonate = effect;
                    break;
                }
            }
        }
        if (burst == null || detonate == null) {
            return 0;
        }
        int stacks = StatusService.consumeBrands(target);
        if (stacks <= 0) {
            return 0;
        }
        int rank = Math.max(1, Math.min(burst.maxRank(), data.getSkillRank(burst.id())));
        SkillContext ctx = new SkillContext(wizard, data.getStats(), burst, snapshot.skillIndex(burst.id()), rank).loadPassives(data);
        double coefficient = detonate.value("base", rank) + detonate.value("per_stack", rank) * stacks;
        double power = ctx.stat(detonate.stat()) * coefficient * stars.param("power", 50) / 100.0 * ctx.passiveDamageMultiplier(target);
        ctx.currentMagic = detonate.stat() == StatType.MAGIC;
        CombatService.dealSkillDamage(ctx, target, power, null);
        ctx.currentMagic = false;
        wizard.displayClientMessage(Component.translatable("message.amemaru.form.stars_ally", ally.getDisplayName())
                .withStyle(ChatFormatting.GOLD), true);
        wizard.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS,
                1.0F, 1.6F);
        onDetonate(wizard, data, target, stacks, ally, now);
        return stacks;
    }

    /**
     * 星痕が弾けた（自分の星爆＝{@code ally} が null・仲間の攻撃）：照らす星・星渡り・星の癒し・星の楔・星結び・極。
     */
    public static void onDetonate(ServerPlayer wizard, PlayerData data, LivingEntity target, int stacks, @Nullable ServerPlayer ally, long now) {
        if (stacks <= 0 || !has(data, STARS)) {
            return;
        }
        Vec3 at = target.position();
        SkillTreeDef.Node guide = find(data, STARS_GUIDE);
        if (guide != null) {
            int ticks = ticks(guide.param("seconds", 6));
            double power = guide.param("power", 8);
            for (ServerPlayer player : alliesAround(wizard, at, guide.param("radius", 8), ally)) {
                SkillExecutor.applyBuff(player, BuffKind.POWER_UP, ticks, power, now, wizard);
            }
        }
        SkillTreeDef.Node hop = find(data, STARS_HOP);
        if (hop != null) {
            LivingEntity next = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity enemy : enemiesAround(wizard, at, hop.param("radius", 6))) {
                double distance = enemy.distanceToSqr(target);
                if (enemy != target && distance < best) {
                    next = enemy;
                    best = distance;
                }
            }
            if (next != null) {
                StatusService.addBrand(next, (int) Math.max(1, Math.round(hop.param("brands", 2))), HOP_BRAND_TICKS, wizard);
                wizard.serverLevel().sendParticles(ParticleTypes.END_ROD, next.getX(), next.getY() + next.getBbHeight(), next.getZ(), 8, 0.2,
                        0.2, 0.2, 0.02);
            }
        }
        SkillTreeDef.Node wedge = find(data, STARS_WEDGE);
        if (wedge != null && stacks >= wedge.param("need", 4)) {
            stagger(target, ticks(wedge.param("stagger", 1.0)), wizard);
        }
        SkillTreeDef.Node mend = find(data, STARS_MEND);
        if (mend != null && ally != null && ally.isAlive()) {
            HealService.healBySkill(wizard, ally, data.getStats().get(StatType.MAGIC) * mend.param("heal", 0.8));
        }
        SkillTreeDef.Node peak = find(data, STARS_PEAK);
        if (peak != null) {
            if (ally != null) {
                giveSupport(wizard, ally, now);
            } else if (now >= data.getBuffs().starsPeakAt) {
                data.getBuffs().starsPeakAt = now + ticks(peak.param("interval", 12));
                for (ServerPlayer player : alliesAround(wizard, wizard.position(), peak.param("radius", 8), null)) {
                    if (player != wizard) {
                        giveSupport(wizard, player, now);
                    }
                }
            }
        }
    }

    private static void giveSupport(ServerPlayer wizard, ServerPlayer ally, long now) {
        if (ally == wizard || !ally.isAlive()) {
            return;
        }
        SkillExecutor.grantSupport(wizard, ally, now);
        ally.displayClientMessage(Component.translatable("message.amemaru.form.stars_support", wizard.getDisplayName())
                .withStyle(ChatFormatting.GOLD), true);
    }

    // ---------------------------------------------------------------- 道具

    /** よろめかせる（崩せる構えを止める・長い詠唱の隙になる）。 */
    public static void stagger(LivingEntity target, int ticks, @Nullable Entity source) {
        if (!target.isAlive() || ticks <= 0) {
            return;
        }
        target.addEffect(new MobEffectInstance(ModEffects.STAGGER.get(), ticks, 0, false, false, true), source);
        StatusService.sync(target, StatusFxS2C.Event.NONE);
    }

    /** まわりの敵（{@code caster} から見て）。 */
    private static List<LivingEntity> enemiesAround(ServerPlayer caster, Vec3 at, double radius) {
        AABB box = new AABB(at, at).inflate(radius, Math.max(2.0, radius * 0.5), radius);
        double limit = radius * radius;
        return caster.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                entity -> CombatTargets.isEnemyOf(caster, entity) && entity.position().distanceToSqr(at) <= limit);
    }

    /** まわりの仲間（自分と、{@code extra} も入れる）。 */
    private static Set<ServerPlayer> alliesAround(ServerPlayer caster, Vec3 at, double radius, @Nullable ServerPlayer extra) {
        Set<ServerPlayer> out = new LinkedHashSet<>();
        out.add(caster);
        if (extra != null && extra.isAlive()) {
            out.add(extra);
        }
        double limit = radius * radius;
        for (ServerPlayer player : caster.serverLevel().players()) {
            if (CombatTargets.isAlly(caster, player, true) && player.position().distanceToSqr(at) <= limit) {
                out.add(player);
            }
        }
        return out;
    }

    private static String trim(double value) {
        return Math.abs(value - Math.rint(value)) < 1.0E-9 ? String.valueOf((long) Math.rint(value)) : String.valueOf(value);
    }
}
