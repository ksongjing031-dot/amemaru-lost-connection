package jp.amemaru.lostconnection.tower.mine;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * 線路の荷車がぶつかる相手（11月30日。11階のボス「掘削機兵グランドボーラー」：線路を切り替えてトロッコをぶつけると装甲が剥がれる）。
 * 荷車が線路の「ぶつかる所」に着くと、{@link TrackService} がそのまわりの相手に知らせる。
 */
public interface CartTarget {
    /** 荷車が {@code at} にぶつかった（{@code radius} の中にいれば当たる）。当たったら true。 */
    boolean onCartImpact(ServerLevel level, Vec3 at, double radius);
}
