package jp.amemaru.lostconnection.enemy.village;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * 見られて引き付ける（11月30日のご指示：ゲーム体験改善の6階「疑いの眼差しに『あえて見られて引き付ける』答え」【提案】）。
 *
 * <p>扇の中で見られた人（目との間にブロックがない人）のうち、目に近い人ほど先に見られる。目と、奥の人との間の線のそば
 * （{@link #SHADOW} ブロック）に、もっと手前で見られた人がいれば、奥の人はその人の陰になって見られない（仲間をかばえる）。
 * 6階のボス（村長の残響オルドの疑いの眼差し）と、中ボス（霜の欠け熊の主のにらみ）が使う。</p>
 */
public final class GazeRule {
    /** 手前の人の陰になる、線からの距離（ブロック）。 */
    public static final double SHADOW = 1.3;

    private GazeRule() {
    }

    /** 見られた人のうち、だれの陰にも入っていない人を、目に近い順に返す。 */
    public static <T> List<T> exposed(Vec3 eye, List<T> seen, Function<T, Vec3> pos) {
        List<T> sorted = new ArrayList<>(seen);
        sorted.sort(Comparator.comparingDouble(t -> pos.apply(t).distanceToSqr(eye)));
        List<T> out = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            Vec3 me = pos.apply(sorted.get(i));
            boolean behind = false;
            for (int k = 0; k < i && !behind; k++) {
                behind = shadowed(eye, pos.apply(sorted.get(k)), me);
            }
            if (!behind) {
                out.add(sorted.get(i));
            }
        }
        return out;
    }

    /** {@code other} が {@code front} の陰にいるか（front のほうが目に近く、目から other への線と front の間が {@link #SHADOW} 以下）。 */
    public static boolean shadowed(Vec3 eye, Vec3 front, Vec3 other) {
        Vec3 line = other.subtract(eye);
        double length = line.lengthSqr();
        if (length < 1.0E-6 || front.distanceToSqr(eye) >= other.distanceToSqr(eye)) {
            return false;
        }
        double t = front.subtract(eye).dot(line) / length;
        if (t <= 0.0 || t >= 1.0) {
            return false;
        }
        return eye.add(line.scale(t)).distanceTo(front) <= SHADOW;
    }
}
