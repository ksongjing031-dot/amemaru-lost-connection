package jp.amemaru.lostconnection.enemy.temple;

import jp.amemaru.lostconnection.enemy.boss.Cantare;
import jp.amemaru.lostconnection.job.def.SkillDef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * 鈴の音（11月30日のご指示：ゲーム体験改善の4階「選律の歌に、一節だけ鈴の音で打ち消せる答え」【提案】）。
 *
 * <p>ヒーラーの鈴の技（技の名前に {@code bell}・{@code chime} を含むもの：癒しの鈴・清めの鈴音・輪唱の鈴など）を放つと、
 * まわりの歌に届く。</p>
 * <ul>
 *   <li>祈り手の残響（{@link PrayerEcho}。{@link #ECHO_RANGE} ブロックの中）：歌っていれば、歌が止まる（祈りの導き手の守りの歌も）</li>
 *   <li>祈りの残響カンターレ（{@link Cantare}。{@link #BOSS_RANGE} ブロックの中で、戦いに加わっている人の鈴）：選律の歌の一節を
 *       打ち消す（次にそろえる音を、そろったと数える。歌ごとに1回）</li>
 * </ul>
 * ヒーラーがいないときは、今までどおり床を踏む・大きな傷で歌を止める（ボス戦の基準「その職業がいないときも、時間がかかる・危ない形で
 * 解ける」）。
 */
public final class BellSound {
    /** 祈り手の残響に、鈴の音が届く距離。 */
    public static final double ECHO_RANGE = 14.0;
    /** ボスに、鈴の音が届く距離（歌の大広間の半径くらい）。 */
    public static final double BOSS_RANGE = 40.0;

    private BellSound() {
    }

    /** 鈴の技か（ヒーラーの技のうち、名前に bell・chime を含むもの）。 */
    public static boolean isBell(SkillDef skill) {
        String path = skill.id().getPath();
        return path.contains("bell") || path.contains("chime");
    }

    /** 技を放ったとき（{@link jp.amemaru.lostconnection.job.SkillExecutor#deliver}）。鈴の技なら、まわりの歌に届ける。届いた数を返す。 */
    public static int onSkill(ServerPlayer caster, SkillDef skill) {
        if (!isBell(skill) || !(caster.level() instanceof ServerLevel level)) {
            return 0;
        }
        return ring(level, caster);
    }

    /** 鈴を鳴らした（自動テストからも）。届いた数を返す。 */
    public static int ring(ServerLevel level, ServerPlayer caster) {
        int reached = 0;
        for (PrayerEcho echo : level.getEntitiesOfClass(PrayerEcho.class, caster.getBoundingBox().inflate(ECHO_RANGE))) {
            if (echo.isAlive() && echo.distanceTo(caster) <= ECHO_RANGE && echo.onBell(level, caster)) {
                reached++;
            }
        }
        for (Cantare boss : level.getEntitiesOfClass(Cantare.class, caster.getBoundingBox().inflate(BOSS_RANGE))) {
            if (boss.isAlive() && boss.onBell(level, caster)) {
                reached++;
            }
        }
        return reached;
    }
}
