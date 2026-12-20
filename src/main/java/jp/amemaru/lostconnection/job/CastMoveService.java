package jp.amemaru.lostconnection.job;

import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.CastMoveS2C;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 詠唱・溜め・硬直の足どめ（12月20日のご指示「ウィザード変更：iron's spells 'n spellbooks のように、魔法を打つ時はスロウや移動を
 * 停止するようにする。現在は何かしらのエフェクトをつけて移動を制限しているが、mod 自体の仕組みとしてスロウや移動を停止を行いたい」）。
 *
 * <p>前は、状態（詠唱中・溜め・硬直）の足の速さの属性で遅くしていた。状態の印が右上に出たり消えたりし、足の速さの属性が下がると
 * 画面の広さ（視野）まで狭くなっていた。今は状態をつけず、サーバーがこの「足どめ」（遅さの割合と、止まるか）を数えて本人に送り、
 * クライアント（{@code client.ClientCastMove}）が歩く入力そのものを弱める・止める（弓を引いている間と同じしくみ。視野は変わらない）。</p>
 * <ul>
 *   <li>詠唱の間：足が半分の速さ（×{@value #CHANT_SPEED}。型「連唱」の流れ唱えでは、つけない）</li>
 *   <li>溜めの間：×{@value #CHARGE_SPEED}</li>
 *   <li>硬直（職業の {@code attack_lock}。{@link AttackLockService}）：1段階 ×0.7・2段階 ×0.4（1段階ごとに {@value #SLOW_PER_LEVEL} 遅い）。
 *       3段階は<b>止まる</b>（歩けず、ジャンプとダッシュもできない。前は −90% の「ほぼ止まる」）</li>
 *   <li>重なったら、かけ合わせる（詠唱の半分の速さ × 硬直の遅さ）。止まる段階があれば止まる</li>
 * </ul>
 * 硬直は段階ごとに終わりを覚え、いちばん強い段階が効く（強い硬直が切れたあと、まだ続いている弱い硬直に戻る。状態のときと同じ）。
 */
public final class CastMoveService {
    /** 詠唱の間の足の速さ（前の状態「詠唱中」の −50%）。 */
    public static final double CHANT_SPEED = 0.5;
    /** 溜めの間の足の速さ（前の状態「溜め」の −35%）。 */
    public static final double CHARGE_SPEED = 0.65;
    /** 硬直1段階ごとの遅さ（前の状態「硬直」と同じ）。3段階（{@link JobDef.AttackLock#MAX_LEVEL}）は止まる。 */
    public static final double SLOW_PER_LEVEL = 0.3;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private CastMoveService() {
    }

    private static final class State {
        /** 詠唱・溜めの足の速さ（{@link #castUntil} まで）。 */
        double castSpeed = 1.0;
        long castUntil;
        /** 硬直の段階ごとの終わり（添え字が段階。0 は使わない）。 */
        final long[] lockUntil = new long[JobDef.AttackLock.MAX_LEVEL + 1];
        /** 最後に本人へ送った足どめ（変わったときだけ送る）。 */
        double sentSpeed = 1.0;
        boolean sentStop;
        long sentUntil;
    }

    // ---------------------------------------------------------------- つける・外す

    /** 詠唱を始めた（{@code ticks} は詠唱の長さ＋ゆとり）。 */
    public static void chant(ServerPlayer player, int ticks) {
        cast(player, CHANT_SPEED, ticks);
    }

    /** 溜めを始めた（{@code ticks} は溜めきるまで＋溜めたまま持てる間＋ゆとり）。 */
    public static void charge(ServerPlayer player, int ticks) {
        cast(player, CHARGE_SPEED, ticks);
    }

    private static void cast(ServerPlayer player, double speed, int ticks) {
        State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        state.castSpeed = speed;
        state.castUntil = now(player) + Math.max(1, ticks);
        refresh(player);
    }

    /** 詠唱・溜めが終わった・やめた（その間の遅さを外す。硬直はそのまま）。 */
    public static void endCast(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state != null) {
            state.castUntil = 0L;
            refresh(player);
        }
    }

    /** 硬直をつける（段階は1〜3。同じ段階なら、長いほうの終わりにする）。止まる段階なら、ダッシュも止める。 */
    public static void lock(ServerPlayer player, int level, int ticks) {
        if (level <= 0 || ticks <= 0) {
            return;
        }
        int clamped = Math.min(JobDef.AttackLock.MAX_LEVEL, level);
        State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        state.lockUntil[clamped] = Math.max(state.lockUntil[clamped], now(player) + ticks);
        if (clamped >= JobDef.AttackLock.MAX_LEVEL) {
            player.setSprinting(false);
        }
        refresh(player);
    }

    /** 硬直をすべて外す（詠唱・溜めの間の硬直を、終わったときに外す）。 */
    public static void clearLock(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state != null) {
            java.util.Arrays.fill(state.lockUntil, 0L);
            refresh(player);
        }
    }

    /** 足どめをすべて外す（倒れた・リスポーンした）。 */
    public static void clear(ServerPlayer player) {
        if (STATES.remove(player.getUUID()) != null) {
            ModNetwork.sendTo(player, new CastMoveS2C(1.0F, false, 0));
        }
    }

    /** ログアウトした（送らずに忘れる）。 */
    public static void forget(UUID player) {
        STATES.remove(player);
    }

    /** 別の世界へ移った：クライアントの体が作り直されるので、今の足どめを送り直す。 */
    public static void resend(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state != null) {
            state.sentSpeed = 1.0;
            state.sentStop = false;
            state.sentUntil = 0L;
            refresh(player);
        }
    }

    /** 毎 tick（{@code PlayerEvents}）：時間で切れたら、本人に送る。何も残っていなければ忘れる。 */
    public static void tick(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state == null) {
            return;
        }
        refresh(player);
        if (state.sentSpeed >= 1.0 && !state.sentStop && idle(state, now(player))) {
            STATES.remove(player.getUUID());
        }
    }

    // ---------------------------------------------------------------- 今の足どめ

    /** 今の硬直の段階（0 は硬直なし）。 */
    public static int lockLevel(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0 : lockLevel(state, now(player));
    }

    /** その段階の硬直の、残りの tick（ないときは0）。 */
    public static int lockTicks(ServerPlayer player, int level) {
        State state = STATES.get(player.getUUID());
        if (state == null || level <= 0 || level > JobDef.AttackLock.MAX_LEVEL) {
            return 0;
        }
        return (int) Math.max(0L, state.lockUntil[level] - now(player));
    }

    /** 詠唱・溜めの間の足の速さ（ないときは1）。 */
    public static double castSpeed(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        return state == null || state.castUntil <= now(player) ? 1.0 : state.castSpeed;
    }

    /** 足の速さの割合（詠唱・溜め × 硬直。止まるときは0）。 */
    public static double speed(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 1.0 : speed(state, now(player));
    }

    /** 止まっている（歩けず、ジャンプとダッシュもできない）か。 */
    public static boolean stopped(ServerPlayer player) {
        return lockLevel(player) >= JobDef.AttackLock.MAX_LEVEL;
    }

    // ---------------------------------------------------------------- 中

    private static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }

    private static int lockLevel(State state, long now) {
        for (int level = JobDef.AttackLock.MAX_LEVEL; level >= 1; level--) {
            if (state.lockUntil[level] > now) {
                return level;
            }
        }
        return 0;
    }

    private static double speed(State state, long now) {
        int level = lockLevel(state, now);
        if (level >= JobDef.AttackLock.MAX_LEVEL) {
            return 0.0;
        }
        double speed = state.castUntil > now ? state.castSpeed : 1.0;
        return speed * (1.0 - SLOW_PER_LEVEL * level);
    }

    /** 今の足どめが次に変わる時刻（何もなければ0）。 */
    private static long nextChange(State state, long now) {
        long next = Long.MAX_VALUE;
        if (state.castUntil > now) {
            next = state.castUntil;
        }
        for (int level = 1; level <= JobDef.AttackLock.MAX_LEVEL; level++) {
            if (state.lockUntil[level] > now) {
                next = Math.min(next, state.lockUntil[level]);
            }
        }
        return next == Long.MAX_VALUE ? 0L : next;
    }

    private static boolean idle(State state, long now) {
        return nextChange(state, now) == 0L;
    }

    /** 今の足どめを数え、前に送ったものと違えば本人へ送る。 */
    private static void refresh(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state == null) {
            return;
        }
        long now = now(player);
        double speed = speed(state, now);
        boolean stop = lockLevel(state, now) >= JobDef.AttackLock.MAX_LEVEL;
        long until = nextChange(state, now);
        if (Math.abs(speed - state.sentSpeed) < 1.0E-4 && stop == state.sentStop && until == state.sentUntil) {
            return;
        }
        state.sentSpeed = speed;
        state.sentStop = stop;
        state.sentUntil = until;
        int ticks = until == 0L ? 0 : (int) Math.min(Integer.MAX_VALUE, until - now);
        ModNetwork.sendTo(player, new CastMoveS2C((float) speed, stop, ticks));
    }
}
