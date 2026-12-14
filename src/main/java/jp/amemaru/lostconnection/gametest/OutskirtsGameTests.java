package jp.amemaru.lostconnection.gametest;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityOutskirts;
import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape;
import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape.Sample;
import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * 12月15日：城壁の外（門の外へ続く道・森と山・南の湖・昔の人の跡）の形と、建てたブロック。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OutskirtsGameTests {
    private static final String EMPTY = "empty3x3x3";

    private OutskirtsGameTests() {
    }

    /**
     * 形の決まり：同じ所は同じ答え・街（城壁と角の塔・門の塔・塔前広場と塔の入口・湖畔の釣り場）には何も置かない・閉じた門の前は道・
     * 城壁のすぐ外は平ら・道は門から続き、ブロックで建てる所の中で途切れない・湖は水・跡は街と道と湖と重ならない・山は片づける高さより低い。
     */
    @GameTest(template = EMPTY)
    public static void outskirtsShape(GameTestHelper helper) {
        Sample a = new Sample();
        Sample b = new Sample();
        // 同じ所は同じ答え
        for (int[] p : new int[][]{{150, 40}, {-180, 90}, {30, 230}, {-60, -200}, {200, -120}}) {
            OutskirtsShape.sample(p[0], p[1], a);
            OutskirtsShape.sample(p[0], p[1], b);
            check(a.height == b.height && a.kind == b.kind && a.forest == b.forest, "同じ所で答えが変わります " + p[0] + ", " + p[1]);
        }
        // 街は守る
        for (int[] p : new int[][]{{0, 0}, {110, 0}, {0, -110}, {83, 83}, {-80, -82}, {8, 118}, {118, 8}, {0, -150}, {-22, -177},
                {-110, 70}, {-125, 52}}) {
            check(OutskirtsShape.isProtected(p[0], p[1]), "街の中に、城壁の外の形を置きます " + p[0] + ", " + p[1]);
        }
        // 閉じた門の前は道（門の口の幅）
        for (int[] p : new int[][]{{0, 118}, {-4, 120}, {4, 123}, {118, 0}, {121, -4}, {123, 4}}) {
            OutskirtsShape.sample(p[0], p[1], a);
            check(!a.guarded && a.kind == OutskirtsShape.ROAD && a.top() == 0, "門の前が道になりません " + p[0] + ", " + p[1]);
        }
        // 城壁のすぐ外（守る所から6ブロックまで）は平ら
        for (int deg = 0; deg < 360; deg += 15) {
            double r = OutskirtsShape.TOWN_EDGE + 4.0;
            double x = Math.sin(Math.toRadians(deg)) * r;
            double z = -Math.cos(Math.toRadians(deg)) * r;
            OutskirtsShape.sample(x, z, a);
            check(a.guarded || a.top() == 0 || a.kind == OutskirtsShape.ROAD, "城壁のすぐ外が平らではありません（" + deg + "度）");
        }
        // 道：門から続き、ブロックで建てる所の中で途切れない。坂はゆるい
        for (OutskirtsShape.Road road : OutskirtsShape.ROADS) {
            double last = Double.NaN;
            for (int i = 0; i < road.length(); i++) {
                double x = road.x(i);
                double z = road.z(i);
                if (Math.sqrt(x * x + z * z) > OutskirtsShape.REAL_RADIUS) {
                    break;
                }
                OutskirtsShape.sample(x, z, a);
                if (a.guarded) {
                    continue;
                }
                check(a.kind == OutskirtsShape.ROAD, road.id + "の道が途切れます（" + Math.round(x) + ", " + Math.round(z) + "）");
                double h = road.heightAt(i);
                if (!Double.isNaN(last)) {
                    check(Math.abs(h - last) < 0.5, road.id + "の道の坂が急です（" + Math.round(x) + ", " + Math.round(z) + "）");
                }
                last = h;
            }
            check(road.heightAt(0) == 0.0, road.id + "の道が、門の前で地面の高さではありません");
        }
        // 湖
        OutskirtsShape.sample(OutskirtsShape.LAKE_X, OutskirtsShape.LAKE_Z, a);
        check(a.kind == OutskirtsShape.WATER && a.lake() && a.lakeBottom <= OutskirtsShape.LAKE_LEVEL - 3, "湖の真ん中に深い水がありません");
        // 跡
        List<Site> sites = OutskirtsShape.SITES;
        check(sites.size() >= 12, "昔の人の跡が少なすぎます " + sites.size());
        for (Site site : sites) {
            double r = Math.sqrt((double) site.x() * site.x() + (double) site.z() * site.z());
            check(r + site.radius() + 3 < OutskirtsShape.REAL_RADIUS, site.id() + " がブロックで建てる所の外です");
            for (int dx = -site.radius() - 1; dx <= site.radius() + 1; dx++) {
                for (int dz = -site.radius() - 1; dz <= site.radius() + 1; dz++) {
                    if (dx * dx + dz * dz > (site.radius() + 1) * (site.radius() + 1)) {
                        continue;
                    }
                    OutskirtsShape.sample(site.x() + dx, site.z() + dz, a);
                    check(!a.guarded, site.id() + " が街に重なります");
                    check(a.kind != OutskirtsShape.WATER && OutskirtsShape.lakeDistance(site.x() + dx, site.z() + dz) > 1.15,
                            site.id() + " が湖に重なります");
                    if (dx * dx + dz * dz <= site.radius() * site.radius()) {
                        check(a.kind != OutskirtsShape.ROAD, site.id() + " が道に重なります");
                        check(a.top() == site.y(), site.id() + " の地面が平らではありません");
                    }
                }
            }
            for (Site other : sites) {
                if (other != site) {
                    double d = Math.hypot(site.x() - other.x(), site.z() - other.z());
                    check(d > site.radius() + other.radius() + 4, site.id() + " と " + other.id() + " が重なります");
                }
            }
        }
        // 高さ：山と木が、片づける高さ（道の高さから {@link CityOutskirts} の上）に収まる。森も山もある
        double highest = 0.0;
        int forest = 0;
        int columns = 0;
        for (int x = -OutskirtsShape.REAL_RADIUS; x <= OutskirtsShape.REAL_RADIUS; x += 4) {
            for (int z = -OutskirtsShape.REAL_RADIUS; z <= OutskirtsShape.REAL_RADIUS; z += 4) {
                if (x * x + z * z > OutskirtsShape.REAL_RADIUS * OutskirtsShape.REAL_RADIUS) {
                    continue;
                }
                OutskirtsShape.sample(x, z, a);
                if (a.guarded) {
                    continue;
                }
                columns++;
                highest = Math.max(highest, a.height);
                if (a.forest > 0.4) {
                    forest++;
                }
            }
        }
        check(highest + 20.0 < 110.0, "城壁の外が高すぎます（" + Math.round(highest) + "）");
        check(highest > 35.0, "山がありません（いちばん高い所 " + Math.round(highest) + "）");
        check(forest > columns / 10, "森が少なすぎます（" + forest + " / " + columns + "）");
        // 遠くの村は、ブロックで建てる所より遠い
        for (OutskirtsShape.Village v : OutskirtsShape.VILLAGES) {
            check(Math.hypot(v.x(), v.z()) - v.radius() > OutskirtsShape.REAL_RADIUS + 60, "遠くの村が近すぎます " + v);
        }
        helper.succeed();
    }

    /**
     * 南の門の前から、南の道のはじまり・崩れた井戸・道標の所だけを、テストの場所の60上の空に建てる。門の前は道（上は片づけない）、
     * 街の中（城壁の所）は変えない、空なので地面の下に土台、井戸の底に水、道標の立て札に「コネリア」。
     *
     * <p>60上にするのは、街の直しの書き出しのテスト（{@code CityEditsGameTests}。130上に街を建て、そのまま残す）と重ならないため
     * （同じ場所で後に動くと、その街の城壁が、この範囲に残っている）。</p>
     */
    @GameTest(template = EMPTY, batch = "outskirts_build", timeoutTicks = 400)
    public static void outskirtsBuildWindow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos test = helper.absolutePos(BlockPos.ZERO);
        int y = Mth.clamp(test.getY() + 60, level.getMinBuildHeight() + 16, level.getMaxBuildHeight() - 120);
        BlockPos origin = new BlockPos(test.getX(), y, test.getZ());
        int x0 = origin.getX() - 8;
        int x1 = origin.getX() + 34;
        int z0 = origin.getZ() + 112;
        int z1 = origin.getZ() + 150;
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        // 街の中（城壁の所）の、建てる前のブロック（建てたあとも同じであること）
        BlockState wallBefore = level.getBlockState(origin.offset(0, 0, 112));
        BlockState wallSideBefore = level.getBlockState(origin.offset(-6, 0, 116));
        int placed = CityOutskirts.buildNow(level, origin, x0, z0, x1, z1);
        check(placed > 500, "城壁の外のブロックが少なすぎます（" + placed + "）");
        // 門の前は道（古い白い石畳のなごりか、土の道）
        BlockState apron = level.getBlockState(origin.offset(0, 0, 120));
        check(apron.is(Blocks.DIRT_PATH) || apron.is(Blocks.COARSE_DIRT) || apron.is(Blocks.GRAVEL) || apron.is(Blocks.COBBLESTONE)
                || apron.is(Blocks.POLISHED_DIORITE) || apron.is(Blocks.DIORITE) || apron.is(Blocks.POLISHED_ANDESITE),
                "南の門の前が道になりません（" + apron + "）");
        // 街の中（城壁の所）は変えない
        check(level.getBlockState(origin.offset(0, 0, 112)) == wallBefore && level.getBlockState(origin.offset(-6, 0, 116)) == wallSideBefore,
                "城壁の所のブロックを変えました");
        // 空なので、地面の下に土台
        check(!level.getBlockState(origin.offset(5, -1, 135)).isAir(), "空に建てたのに、地面の下に土台がありません");
        // 崩れた井戸（真ん中 27, 136）：底に水、まわりに石積み
        Site well = site("well_south");
        BlockPos wellAt = origin.offset(well.x(), well.y(), well.z());
        check(level.getBlockState(wellAt.below(4)).is(Blocks.WATER), "崩れた井戸の底に水がありません");
        check(!level.getBlockState(wellAt.offset(-2, 1, 0)).isAir(), "崩れた井戸の石積みがありません");
        // 道標の立て札（向き 2：真ん中から (−1, +1)）
        Site milestone = site("milestone_south");
        BlockPos signAt = origin.offset(milestone.x() - 1, milestone.y() + 2, milestone.z() + 1);
        BlockState sign = level.getBlockState(signAt);
        check(sign.getBlock() instanceof SignBlock, "道標の立て札がありません（" + sign + "）");
        if (level.getBlockEntity(signAt) instanceof SignBlockEntity board) {
            check(board.getFrontText().getMessage(1, false).getString().contains("コネリア"), "道標の立て札に「コネリア」とありません");
        }
        // もう一度建てても、同じ形（置きかえるブロックがほとんどない）
        int again = CityOutskirts.buildNow(level, origin, x0, z0, x1, z1);
        check(again < placed / 20, "建て直すと、形が変わります（" + again + " / " + placed + "）");
        helper.succeed();
    }

    private static Site site(String id) {
        for (Site site : OutskirtsShape.SITES) {
            if (site.id().equals(id)) {
                return site;
            }
        }
        throw new GameTestAssertException("跡 " + id + " がありません");
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
