package jp.amemaru.lostconnection.enemy.boss;

import net.minecraft.world.phys.Vec3;

/**
 * 光る節（{@link OldWardKnot}）を体につけている敵（11月30日）。2階のボス「森番の古樹」と、2階の名のある魔物「苔衣の樹皮兵長」
 * （ボスの光る節を、道中で先に学ぶ）。節の場所は、持ち主が毎 tick 決める。
 */
public interface KnotBearer {
    /** その番号の節の場所（世界の座標。節の箱の足もと）。 */
    Vec3 knotPosition(int index);

    /** 節が1つ壊れた（{@link OldWardKnot#die}）。 */
    void onKnotBroken(OldWardKnot knot);
}
