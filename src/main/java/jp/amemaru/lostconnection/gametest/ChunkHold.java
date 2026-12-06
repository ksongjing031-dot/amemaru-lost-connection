package jp.amemaru.lostconnection.gametest;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 11月30日：自動テストで、逃げる魔物が通る区画を読みこんだままにする。
 *
 * <p>自動テストの場所は、テストの区画だけが読みこまれている。逃げる魔物が隣の区画へ入ると、そこで動かなくなるため、
 * テストの置き場所（テストの数で変わる）しだいで「巣へ逃げません」と落ちることがあった。</p>
 */
final class ChunkHold {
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
                if (!level.getForcedChunks().contains(ChunkPos.asLong(x, z)) && level.setChunkForced(x, z, true)) {
                    held.add(new ChunkPos(x, z));
                }
            }
        }
        return held;
    }

    /** {@link #hold} で読みこんだ区画を戻す。 */
    static void release(ServerLevel level, List<ChunkPos> held) {
        for (ChunkPos pos : held) {
            level.setChunkForced(pos.x, pos.z, false);
        }
        held.clear();
    }
}
