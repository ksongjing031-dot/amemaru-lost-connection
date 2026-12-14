package jp.amemaru.lostconnection.item;

import jp.amemaru.lostconnection.combat.CombatService;
import jp.amemaru.lostconnection.core.registry.ModDamageTypes;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.network.s2c.CombatTextS2C;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * All or Nothing（12月14日。カジノの景品。ご指示「カジノの高額で購入可能な『ガベル』を追加する。『ガベル』機能は30%の確率でボス以外の
 * 敵を即死させる。失敗すると壊れる」。12月14日の2回目のご指示で名前を「All or Nothing」に、チップは3,000枚。品の ID は gavel のまま）。
 *
 * <ul>
 *   <li>見ている敵（{@link #RANGE} ブロック以内。壁の向こうには届かない）に右クリックで振るう</li>
 *   <li>{@link #CHANCE}（30%）で、その敵を倒す（倒した人の手柄になり、経験値と落とし物も出る）。当たれば、ガベルはそのまま</li>
 *   <li>外れると、ガベルは砕ける（1つ減る）</li>
 *   <li>ボス・レイドのボス・ボスの体の一部（図鑑に載らない敵）には効かない（振っても何も起きず、砕けない）。名のある魔物・
 *       レアモンスターには効く【補完】</li>
 *   <li>振ったあと1秒は振れない【補完】</li>
 * </ul>
 */
public class GavelItem extends Item {
    /** 倒す確率（ご指示の30%）。 */
    public static final double CHANCE = 0.30;
    /** 届く距離（ブロック）【補完】。 */
    public static final double RANGE = 6.0;
    /** 振ったあと振れない時間（tick）【補完】。 */
    private static final int COOLDOWN_TICKS = 20;

    /** 振った結果。 */
    public enum Verdict { KILLED, BROKE, IMMUNE, NO_TARGET, AVOIDED }

    public GavelItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        AmemaruMob target = target(serverPlayer);
        if (target == null) {
            serverPlayer.displayClientMessage(Component.translatable("message.amemaru.gavel.no_target", (int) RANGE)
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        ItemStack shown = stack.copy();
        Verdict verdict = judge(serverPlayer, target, stack, serverPlayer.getRandom().nextDouble());
        if (verdict == Verdict.KILLED || verdict == Verdict.AVOIDED || verdict == Verdict.BROKE) {
            serverPlayer.getCooldowns().addCooldown(shown.getItem(), COOLDOWN_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    /** 見ている敵（届く距離・壁の手前）。いなければ null。 */
    @Nullable
    public static AmemaruMob target(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(RANGE));
        BlockHitResult wall = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) {
            end = wall.getLocation();
        }
        AABB box = player.getBoundingBox().expandTowards(look.scale(RANGE)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
                entity -> entity instanceof AmemaruMob mob && mob.isAlive() && !mob.isSpectator(), eye.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof AmemaruMob mob ? mob : null;
    }

    /** ガベルが効く敵か（ボス・レイドのボス・ボスの体の一部でない）。 */
    public static boolean canJudge(AmemaruMob mob) {
        EnemyDef def = mob.def();
        return def != null && !(mob instanceof AmemaruBoss) && !def.raid() && def.bestiary();
    }

    /**
     * ガベルを振るう（{@code roll} は 0〜1 の乱数。自動テストは決めた値を渡す）。当たれば敵を倒し、外れればガベルが1つ減る。
     */
    public static Verdict judge(ServerPlayer player, AmemaruMob mob, ItemStack stack, double roll) {
        ServerLevel level = player.serverLevel();
        Component name = mob.getDisplayName();
        if (!canJudge(mob)) {
            player.displayClientMessage(Component.translatable("message.amemaru.gavel.immune", name).withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7F, 0.8F);
            return Verdict.IMMUNE;
        }
        // 木づちの音（コン、と鳴らしてから結果）
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 1.0F, 1.6F);
        if (roll < CHANCE) {
            DamageSource source = ModDamageTypes.skill(level, player, player);
            CombatService.applyDamage(mob, mob.getEnemyHp() + mob.getEnemyMaxHp() + 1.0, CombatTextS2C.Kind.CRIT, source);
            if (mob.isAlive() && !mob.isDeadOrDying()) {
                player.displayClientMessage(Component.translatable("message.amemaru.gavel.avoided", name).withStyle(ChatFormatting.GRAY),
                        true);
                return Verdict.AVOIDED;
            }
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 1.5F);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.4F, 1.6F);
            level.sendParticles(ParticleTypes.FLASH, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 30,
                    0.5, 0.6, 0.5, 0.3);
            player.displayClientMessage(Component.translatable("message.amemaru.gavel.killed", name).withStyle(ChatFormatting.GOLD), true);
            return Verdict.KILLED;
        }
        ItemStack shown = stack.copy();
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, shown), player.getX(), player.getEyeY() - 0.3, player.getZ(),
                14, 0.25, 0.2, 0.25, 0.08);
        player.displayClientMessage(Component.translatable("message.amemaru.gavel.broke", name).withStyle(ChatFormatting.RED), true);
        return Verdict.BROKE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.gavel.line1", (int) RANGE, Math.round(CHANCE * 100)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.amemaru.gavel.line2").withStyle(ChatFormatting.RED));
        lines.add(Component.translatable("tooltip.amemaru.gavel.line3").withStyle(ChatFormatting.GRAY));
    }
}
