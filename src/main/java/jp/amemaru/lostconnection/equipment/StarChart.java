package jp.amemaru.lostconnection.equipment;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.tower.BossRoom;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * 12月7日（その19の3の5）：星図展開（Phase 0-A 23章のユニーク「観測者のまなざし」の特殊効果 {@code star_chart}「ボスの予兆が味方全員に
 * 0.5秒早く見える」）。
 *
 * <p>持ち主がボス戦に加わっている（ボスの部屋の参加者。部屋のないボスは、64ブロック以内のプレイヤー）と、そのボスの技の溜め
 * （{@link jp.amemaru.lostconnection.enemy.EnemyDef.Skill#windupTicks}）が {@code percent} 秒長くなる。ボスは溜めの間ずっと予兆
 * （地面の線・円・扇・光）を出しているので、攻撃が来る時から見て、予兆が戦っている味方みなに {@code percent} 秒早く見えることになる
 * （持ち主の画面だけではない）。いくつあっても、いちばん大きい1つ（1秒まで）。</p>
 *
 * <p>しくみ：ボスの毎 tick のはじめ（{@link AmemaruBoss#tick}）に {@link #enter} で「いま動いているボス」を覚え、技の溜めを読むときに
 * {@link #extraTicks} を足す。ほかの生き物の tick が始まると（{@link LivingEvent.LivingTickEvent}）忘れる。覚えるのは、そのスレッドだけ
 * （一人遊びのクライアントのスレッドには効かない）。持ち主がいるかは、{@link #RECHECK} tick ごとに見直す。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class StarChart {
    /** 持ち主がいるかを見直す間（tick）。 */
    public static final int RECHECK = 20;
    /** 部屋のないボスで、加わっているとみなす距離。 */
    public static final double NEAR = 64.0;

    private static final ThreadLocal<AmemaruBoss> CURRENT = new ThreadLocal<>();

    private StarChart() {
    }

    /** ボスの tick のはじめ（サーバー）。 */
    public static void enter(AmemaruBoss boss) {
        CURRENT.set(boss);
    }

    /** いま動いているボスの技の溜めに足す tick（ふつうは0）。 */
    public static int extraTicks() {
        AmemaruBoss boss = CURRENT.get();
        return boss == null || boss.isRemoved() ? 0 : boss.starChartTicks();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (CURRENT.get() != null && CURRENT.get() != event.getEntity()) {
            CURRENT.remove();
        }
    }

    /** そのボスの戦いで、星図展開の持ち主が足す tick（持ち主がいなければ0）。 */
    public static int compute(AmemaruBoss boss) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return 0;
        }
        double best = 0.0;
        for (ServerPlayer player : fighters(boss, level)) {
            SpecialEffect effect = GearEffects.best(player, SpecialEffect.Type.STAR_CHART);
            if (effect != null) {
                best = Math.max(best, effect.percent());
            }
        }
        return (int) Math.round(Math.min(1.0, best) * 20.0);
    }

    /** ボス戦に加わっている人（部屋の参加者。部屋がなければ、近くのプレイヤー）。 */
    public static List<ServerPlayer> fighters(AmemaruBoss boss, ServerLevel level) {
        BossRoom room = boss.room();
        if (room != null) {
            return room.participants();
        }
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.distanceTo(boss) <= NEAR) {
                out.add(player);
            }
        }
        return out;
    }

    /** 自動テスト：覚えているボスを消す。 */
    public static void clear() {
        CURRENT.remove();
    }
}
