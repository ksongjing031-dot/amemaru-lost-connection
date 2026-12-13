package jp.amemaru.lostconnection.item;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.network.s2c.CombatTextS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.VitalsService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * 消耗品を使う（右クリックで、すぐにHPかMPが戻る。Phase 6 の {@link ConsumableItem} から分けた）。
 *
 * <p>11月23日の直し（「色々な店があるがどこで使うかわからないものが多いので実用的なものを置く」）：このModでは満腹度が
 * いつも満ちていて、バニラの食べ物は食べられなかった。食べ物（パン・焼いた肉・はちみつの瓶など）にも数値を付け
 * （{@code data/minecraft/amemaru/consumables/}）、右クリックで、すぐに少しHPかMPが戻るようにした。食べ物は group が
 * {@code food}（回復薬とは別のクールダウン）【補完】。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class ConsumableService {
    private ConsumableService() {
    }

    /** そのアイテムの数値（なければ null）。 */
    @Nullable
    public static ConsumableDef defOf(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id == null ? null : ConsumableDefs.get(id);
    }

    /**
     * 使う（サーバー）。戻せたら1つ減らしてクールダウンをかけ、true。ダウン中・満タン・数値がないときは false
     * （理由は画面の下に出す）。
     */
    public static boolean consume(ServerPlayer player, ItemStack stack, ConsumableDef def) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || !data.isStatsReady()) {
            return false;
        }
        if (data.down().isDown() || player.isDeadOrDying()) {
            player.displayClientMessage(Component.translatable("message.amemaru.consumable.down").withStyle(ChatFormatting.RED), true);
            return false;
        }
        // 11月29日：キャンディー（buff だけの品）は、HP・MPを戻さない（満タンでも使える）。12月14日：七色のキャンディー（lucky）と
        // 強運のお香（fortune）も、満タンでも使える。大当たりの霊薬（both）は、HPとMPの両方を戻す
        ConsumableDef.Restore restore = def.restore();
        boolean hp = restore == ConsumableDef.Restore.HP;
        boolean both = restore == ConsumableDef.Restore.BOTH;
        boolean buffed = def.buff() != null || def.lucky() != null;
        boolean other = buffed || def.fortune() != null;
        if (restore != null) {
            boolean doHp = hp || both;
            boolean doMp = !hp;
            boolean hpFull = !doHp || data.getHp() >= data.getStats().maxHp() - 1.0E-6;
            boolean mpFull = !doMp || data.getMp() >= data.getStats().maxMp() - 1.0E-6;
            if (hpFull && mpFull) {
                if (!other) {
                    player.displayClientMessage(Component.translatable(both ? "message.amemaru.consumable.full_both"
                            : hp ? "message.amemaru.consumable.full_hp" : "message.amemaru.consumable.full_mp")
                            .withStyle(ChatFormatting.GRAY), true);
                    return false;
                }
            } else {
                if (!hpFull) {
                    double before = data.getHp();
                    data.setHp(before + def.amount(data.getStats().maxHp()));
                    VitalsService.pushVanillaHealth(player, data);
                    double restored = data.getHp() - before;
                    if (restored > 0) {
                        CombatTextS2C.send(player, restored, CombatTextS2C.Kind.HEAL);
                    }
                }
                if (!mpFull) {
                    double before = data.getMp();
                    data.setMp(before + def.amount(data.getStats().maxMp()));
                    double restored = data.getMp() - before;
                    if (restored > 0) {
                        CombatTextS2C.send(player, restored, CombatTextS2C.Kind.MP);
                    }
                }
            }
        }
        if (def.buff() != null) {
            ItemBuffService.apply(player, stack, def.buff());
        }
        if (def.lucky() != null) {
            ConsumableDef.Buff pick = luckyBuff(def.lucky(), player.getRandom());
            if (pick != null) {
                ItemBuffService.apply(player, stack, pick);
            }
        }
        if (def.fortune() != null) {
            jp.amemaru.lostconnection.loot.FortuneService.apply(player, stack, def.fortune().multiplier(), def.fortune().ticks());
        }
        ItemStack shown = stack.copy();
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        int ticks = def.cooldownTicks();
        if (ticks > 0) {
            for (ConsumableDef other : ConsumableDefs.group(def.group())) {
                Item item = ForgeRegistries.ITEMS.getValue(other.id());
                if (item != null) {
                    player.getCooldowns().addCooldown(item, ticks);
                }
            }
            player.getCooldowns().addCooldown(shown.getItem(), ticks);
        }
        ServerLevel level = player.serverLevel();
        if (def.fortune() != null && restore == null && !def.eat()) {
            // 12月14日：強運のお香に火をつける（煙と、金のきらめき）
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.8F, 1.1F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6F,
                    1.4F);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.6, player.getZ(), 6, 0.3, 0.2, 0.3, 0.01);
            level.sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY() + 1.2, player.getZ(), 16, 0.5, 0.6, 0.5, 0.05);
        } else if (def.eat()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F,
                    0.9F + level.random.nextFloat() * 0.2F);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, shown), player.getX(), player.getEyeY() - 0.2, player.getZ(),
                    8, 0.2, 0.1, 0.2, 0.05);
        } else {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8F,
                    hp ? 1.1F : both ? 1.2F : 1.3F);
        }
        if (restore != null) {
            if (hp || both) {
                level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), def.eat() ? 2 : 4, 0.35, 0.4, 0.35,
                        0.02);
            }
            if (!hp) {
                level.sendParticles(ParticleTypes.GLOW, player.getX(), player.getY() + 1.2, player.getZ(), def.eat() ? 5 : 10, 0.35, 0.4, 0.35,
                        0.02);
            }
            if (both) {
                // 大当たり：金の粒がはじける
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.8F);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.4, 0.6, 0.4, 0.3);
            }
        }
        if (buffed) {
            // キャンディー：甘い音と、きらめき
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F,
                    1.6F);
            level.sendParticles(ParticleTypes.INSTANT_EFFECT, player.getX(), player.getY() + 1.1, player.getZ(), 10, 0.35, 0.45, 0.35, 0.02);
        }
        return true;
    }

    /**
     * 七色のキャンディー（12月14日）：{@code lucky.group} の品の buff から1つを運しだいで選び、{@code lucky.scale} 倍にした形
     * （選べる品がなければ null）。
     */
    @Nullable
    public static ConsumableDef.Buff luckyBuff(ConsumableDef.Lucky lucky, net.minecraft.util.RandomSource random) {
        java.util.List<ConsumableDef.Buff> pool = new java.util.ArrayList<>();
        for (ConsumableDef other : ConsumableDefs.group(lucky.group())) {
            if (other.buff() != null) {
                pool.add(other.buff());
            }
        }
        if (pool.isEmpty()) {
            return null;
        }
        return pool.get(random.nextInt(pool.size())).scaled(lucky.scale());
    }

    /**
     * バニラの食べ物など、{@link ConsumableItem} ではない品に数値があるとき：右クリックで、すぐに戻す（食べる間の動きは待たない。
     * 回復薬と同じ）。クライアントでも止めて、食べる動きを始めないようにする（使う知らせはサーバーへ届く）。
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.isCanceled()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || stack.getItem() instanceof ConsumableItem) {
            return;
        }
        ConsumableDef def = defOf(stack);
        if (def == null) {
            return;
        }
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player) {
            event.setCancellationResult(consume(player, stack, def) ? InteractionResult.CONSUME : InteractionResult.FAIL);
        } else {
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
}
