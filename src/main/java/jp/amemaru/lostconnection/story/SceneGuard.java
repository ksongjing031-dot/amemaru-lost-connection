package jp.amemaru.lostconnection.story;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * 演出（ムービー）を見ている人を守る（12月10日のご指示「ムービー中に攻撃される」）。演出の間は、クライアントで動けず、画面の表示も
 * 消えるので、その間に打たれると、よけることもできない。そこで、演出を見ている人（{@link StoryEventManager#isPlaying}。オープニングの
 * 準備待ちも）は:
 *
 * <ul>
 *   <li>ダメージを受けない（{@code /kill}・奈落など、無敵を通り抜けるものだけは別）</li>
 *   <li>敵の的にならない（魔物は狙う相手を選び直し、ボスと NULL は技の相手から外す。{@link #watching}）</li>
 *   <li>毒も進まず、誓いの絆の肩代わりも受けない</li>
 *   <li>自分からも打たない・技を使わない（動けないので、ふつうは起きない）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class SceneGuard {
    private SceneGuard() {
    }

    /** 演出を見ている人か（見ている間は、打たれず、狙われない）。 */
    public static boolean watching(@Nullable Entity entity) {
        return entity instanceof ServerPlayer player && (StoryEventManager.isPlaying(player) || OpeningService.isPending(player));
    }

    /** 演出を見ている人は、打たれない。見ている人からも打たない。 */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (watching(victim) || source.getEntity() != victim && watching(source.getEntity())) {
            event.setCanceled(true);
        }
    }
}
