package jp.amemaru.lostconnection.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 11月30日：自動テストで、逃げる魔物が通る区画を読みこんだままにする。
 *
 * <p>自動テストの場所は、テストの区画だけが読みこまれている。逃げる魔物が隣の区画へ入ると、そこで動かなくなるため、
 * テストの置き場所（テストの数で変わる）しだいで「巣へ逃げません」と落ちることがあった。</p>
 *
 * <p>12月1日：同時に動くテストどうしが同じ区画を読みこんだままにすると、先に終わったほうが戻したときに、まだ使っている
 * テストの区画まで戻ってしまっていた。読みこんだままにしているテストの数を区画ごとに数え、最後のテストが戻したときだけ戻す。
 * また、読みこみは少し遅れて終わるので、決まった tick を待つのでなく {@link #ready} で、魔物の動く区画になるまで待つ。</p>
 */
final class ChunkHold {
    /** ChunkHold が読みこんだままにしている区画と、使っているテストの数。 */
    private static final Map<Long, Integer> HOLDERS = new HashMap<>();

    private ChunkHold() {
    }

    /** a から b までの区画（まわり2ブロックも）を読みこんだままにする。新しく読みこんだ区画を返す（あとで {@link #release} へ）。 */
    static List<ChunkPos> hold(ServerLevel level, Vec3 a, Vec3 b) {
        List<ChunkPos> held = new ArrayList<>();
        int x0 = Mth.floor(Math.min(a.x, b.x) - 2.0) >> 4;
        int x1 = Mth.floor(Math.max(a.x, b.x) + 2.0) >> 4;
        int z0 = Mth.floor(Math.min(a.z, b.z) - 2.0) >> 4;
        int z1 = Mth.floor(Math.max(a.z, b.z) + 2.0) >> 4;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                long key = ChunkPos.asLong(x, z);
                Integer holders = HOLDERS.get(key);
                if (holders != null) {
                    // ほかのテストが ChunkHold で読みこんだままにしている：数だけ足す
                    HOLDERS.put(key, holders + 1);
                    held.add(new ChunkPos(x, z));
                } else if (!level.getForcedChunks().contains(key) && level.setChunkForced(x, z, true)) {
                    HOLDERS.put(key, 1);
                    held.add(new ChunkPos(x, z));
                }
            }
        }
        return held;
    }

    /** {@link #hold} で読みこんだ区画を戻す（ほかのテストもまだ使っている区画は、数を減らすだけ）。 */
    static void release(ServerLevel level, List<ChunkPos> held) {
        for (ChunkPos pos : held) {
            long key = pos.toLong();
            Integer holders = HOLDERS.get(key);
            if (holders != null && holders > 1) {
                HOLDERS.put(key, holders - 1);
            } else {
                HOLDERS.remove(key);
                level.setChunkForced(pos.x, pos.z, false);
            }
        }
        held.clear();
    }

    /**
     * a から b までの区画（まわり2ブロックも）が、みな読みこまれて魔物の動く区画になったか。{@link #hold} のあと、
     * {@code thenWaitUntil} でこれを待ってから、まわりに魔物を出す（読みこみは少し遅れて終わる。12月1日）。
     */
    static boolean ready(ServerLevel level, Vec3 a, Vec3 b) {
        int x0 = Mth.floor(Math.min(a.x, b.x) - 2.0) >> 4;
        int x1 = Mth.floor(Math.max(a.x, b.x) + 2.0) >> 4;
        int z0 = Mth.floor(Math.min(a.z, b.z) - 2.0) >> 4;
        int z1 = Mth.floor(Math.max(a.z, b.z) + 2.0) >> 4;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (!level.areEntitiesLoaded(ChunkPos.asLong(x, z))
                        || !level.isPositionEntityTicking(new BlockPos((x << 4) + 8, level.getMinBuildHeight(), (z << 4) + 8))) {
                    return false;
                }
            }
        }
        return true;
    }
}
