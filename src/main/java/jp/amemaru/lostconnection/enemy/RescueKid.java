package jp.amemaru.lostconnection.enemy;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 救助のできごとの子（11月30日）。1階のはぐれたツノモフの子（{@link Tsunomofu}）と、2階の帰り道を忘れた子ギツネ
 * （{@link jp.amemaru.lostconnection.enemy.forest.HakageKitsune}）。定義の {@code behavior.rescue} がある個体だけが子になる。
 * 右クリックした人についていき（{@link jp.amemaru.lostconnection.tower.RouteService#onKidInteract}）、柵に入ると、ごほうび。
 * 叩かれず、だれも狙わない。
 */
public interface RescueKid {
    /** 救助のできごとの子か（定義の {@code behavior.rescue}）。 */
    boolean isKid();

    /** ついていく人（いなければ null）。 */
    @Nullable
    UUID leader();

    void setLeader(@Nullable UUID player);
}
