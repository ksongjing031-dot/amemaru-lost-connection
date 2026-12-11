package jp.amemaru.lostconnection.enemy;

import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;

/**
 * 追跡のできごとで、巣へ逃げる敵（11月30日。{@link jp.amemaru.lostconnection.tower.RouteService}）。1階の光を帯びた狼
 * （{@link KakekibaWolf}）と、2階の灯を運ぶ迷い灯（{@link jp.amemaru.lostconnection.enemy.forest.MayoiBi}）。
 * 巣があるものは、だれも襲わず、人が気づく距離より近づくと巣へ逃げ、ときどき息を切らして止まる（追いつける）。
 */
public interface DenRunner {
    /** 追跡のできごとの敵にする（{@code den}：逃げこむ巣。世界の位置。{@code notice}：人に気づいて逃げ始める距離）。 */
    void setDen(@Nullable BlockPos den, double notice);

    @Nullable
    BlockPos den();

    /** 今、走って逃げているか（息を切らしていないか）。 */
    boolean running();
}
