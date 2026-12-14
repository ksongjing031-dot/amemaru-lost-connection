package jp.amemaru.lostconnection.town.outskirts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 12月15日のご要望「エンディングで街全体を上から見下ろす瞬間に、街しかなくて寂しい」：城壁の外（街のまわり）の形。
 *
 * <ul>
 *   <li>城壁の門（東・南）の外へ、道が続く（門は閉じたまま。道は丘を越え、地平線へ）</li>
 *   <li>映像に映る所は森と山：南は森と湖、その先に峠と山並み。西は森の山。東は「東の草原」（Phase 0-A の確定設定）のなだらかな
 *       草原と林。北（塔の裏）は「北の荒れ地」の岩山</li>
 *   <li>所々に、昔の人の跡（崩れた井戸・崩れた家・荒れた畑・壊れた荷車・古代の柱・道標・見張り塔の跡・小さな祠）</li>
 * </ul>
 *
 * <p>サーバー（{@link OutskirtsBuilder}：ブロックを置く）とクライアント（遠くの景色：読み込まれていない区画の所を描く）が同じ形を
 * 作るよう、Minecraft のクラスを使わず、決まった数だけで決める（同じ座標なら、いつどこで計っても同じ答え）。座標は、大結晶の
 * 真ん中が x 0・z 0（x が東、z が南）。高さは、道のブロックの高さ（平らな地面のいちばん上）が 0。</p>
 *
 * <p>街の中（城壁と角の塔・門の塔）と、城壁の外の塔前広場・塔の入口・湖畔の釣り場には、何も置かない（{@link #isProtected}）。
 * そのまわり（{@link #FLAT_MARGIN}）は平らな草地のままにして、少しずつ丘へつなぐ。</p>
 */
public final class OutskirtsShape {
    // ノイズの並べ替えの表（ほかの static の値より先に作る。道の高さと跡の高さを決めるときに使う）
    private static final int[] PERM = new int[512];

    static {
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) {
            p[i] = i;
        }
        long seed = 20261215L;
        for (int i = 255; i > 0; i--) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int j = (int) Long.remainderUnsigned(seed >>> 17, i + 1L);
            int t = p[i];
            p[i] = p[j];
            p[j] = t;
        }
        for (int i = 0; i < 512; i++) {
            PERM[i] = p[i & 255];
        }
    }

    /** 形の版（形を変えたら上げる。ワールドに控えて、古い形のまま建っているかを見分ける）。 */
    public static final int VERSION = 1;
    /** ブロックで建てる所（大結晶からの距離）。その外は、クライアントの遠くの景色だけ。 */
    public static final int REAL_RADIUS = 256;
    /** 遠くの景色が届く所。 */
    public static final int FAR_RADIUS = 704;
    /** 城壁の外の面（半径）。 */
    public static final double WALL_OUT = 116.0;
    /** 城壁と角の塔・門の塔の外まわり（ここより内は街）。 */
    public static final double TOWN_EDGE = 124.5;
    /** 守る所のまわりの、平らなままにする幅。 */
    public static final double FLAT_MARGIN = 6.0;
    /** 平らな所から丘になりきるまでの幅。 */
    public static final double RAMP = 26.0;
    /** 湖の水面（いちばん上の水のブロックの高さ）。 */
    public static final int LAKE_LEVEL = -1;
    /** 雪の積もる高さ。 */
    public static final double SNOW_LINE = 60.0;

    // 地面の種類（ブロックを選ぶ・遠くの景色の色）
    public static final int GRASS = 0;
    public static final int MEADOW = 1;
    public static final int FOREST = 2;
    public static final int WASTE = 3;
    public static final int ROCK = 4;
    public static final int SNOW = 5;
    public static final int ROAD = 6;
    public static final int SAND = 7;
    public static final int WATER = 8;
    public static final int FIELD = 9;
    public static final int PAD = 10;
    /** 遠くの村（遠くの景色だけ。ブロックでは建てない）。 */
    public static final int VILLAGE = 11;

    // 木の種類
    public static final int TREE_NONE = 0;
    public static final int TREE_OAK = 1;
    public static final int TREE_BIRCH = 2;
    public static final int TREE_SPRUCE = 3;
    public static final int TREE_DARK_OAK = 4;
    public static final int TREE_DEAD = 5;
    /** 木を置く格子の大きさ（ひとマスに木は1本まで）。 */
    public static final int TREE_CELL = 5;

    private OutskirtsShape() {
    }

    // ================================================================ 計った答え（呼ぶ側が持つ。スレッドごとに別のものを使う）

    /** ひとつの所の答え。{@link #sample} が書く。 */
    public static final class Sample {
        /** 守る所（街・塔前広場・湖畔の釣り場）なら true。ほかの値は使わない。 */
        public boolean guarded;
        /** 地面のいちばん上の高さ（小数。ブロックでは {@link #top()}）。 */
        public double height;
        /** 地面の種類。 */
        public int kind;
        /** 湖の中なら、底の高さ（水は底の1つ上から {@link #LAKE_LEVEL} まで）。湖でなければ {@link Integer#MIN_VALUE}。 */
        public int lakeBottom = Integer.MIN_VALUE;
        /** 森の濃さ（0〜1）。 */
        public double forest;
        /** 荒れ地らしさ・草原らしさ（0〜1）。 */
        public double waste;
        public double grass;
        /** いちばん近い道の真ん中からの距離（遠ければ大きな数）と、道の幅の半分。 */
        public double roadDist;
        public double roadHalf;
        /** いちばん近い道の番号（0 南・1 東。なければ −1）と、門からの道のりのところ。 */
        public int road = -1;
        public double roadS;
        /** 跡（{@link Site}）の平らな所の上なら、その跡。 */
        public Site site;
        /** 遠くの村の中なら true。 */
        public boolean village;

        /** 地面のいちばん上のブロックの高さ。 */
        public int top() {
            return (int) Math.round(height);
        }

        public boolean lake() {
            return lakeBottom != Integer.MIN_VALUE;
        }
    }

    // ================================================================ 跡（崩れた井戸など）

    /** 跡の種類。 */
    public enum SiteKind {
        WELL, HOUSE, FIELD, CART, PILLARS, MILESTONE, WATCHTOWER, SHRINE
    }

    /**
     * 跡（昔の人の跡）。x・z は真ん中、radius は平らにする半径、rotation は向き（0〜3。90度ずつ）、y は平らにした地面の高さ
     * （形を作るときに決まる）。
     */
    public record Site(String id, SiteKind kind, int x, int z, int radius, int rotation, int y) {
    }

    /**
     * 遠くの村（エンディングの「遠くの村々」。地平線の向こうなので、ブロックでは建てない。クライアントの遠くの景色だけで、屋根の色の
     * かたまりに見える）。y は村の地面の高さ。
     */
    public record Village(int x, int z, int radius, int y) {
    }

    // ================================================================ 道

    /** 道（門から外へ）。点は1ブロックごと（x・z・高さ）。 */
    public static final class Road {
        public final String id;
        final double[] px;
        final double[] pz;
        final double[] py;
        final double startHalf;
        final double endHalf;

        Road(String id, double[] px, double[] pz, double[] py, double startHalf, double endHalf) {
            this.id = id;
            this.px = px;
            this.pz = pz;
            this.py = py;
            this.startHalf = startHalf;
            this.endHalf = endHalf;
        }

        public int length() {
            return px.length;
        }

        public double x(int i) {
            return px[i];
        }

        public double z(int i) {
            return pz[i];
        }

        /** 道の高さ（門からの道のり s の所）。 */
        public double heightAt(double s) {
            int i = (int) Math.floor(s);
            if (i <= 0) {
                return py[0];
            }
            if (i >= py.length - 1) {
                return py[py.length - 1];
            }
            double t = s - i;
            return py[i] + (py[i + 1] - py[i]) * t;
        }

        /** 道の幅の半分（門の口の幅から、だんだん細く）。 */
        public double halfWidth(double s) {
            return startHalf + (endHalf - startHalf) * smoothstep(8.0, 60.0, s);
        }
    }

    /** 南の門の外へ続く道の点（南の門の口の真ん中から）。 */
    private static final double[][] SOUTH_ROAD = {
            {0, 117}, {0, 128}, {1, 140}, {5, 152}, {11, 164}, {16, 178}, {19, 192}, {18, 206}, {13, 220}, {7, 234}, {4, 250},
            {5, 268}, {10, 288}, {13, 310}, {10, 335}, {4, 362}, {2, 392}, {6, 424}, {12, 458}, {10, 494}, {4, 530}, {2, 570},
            {6, 612}, {8, 660}, {6, 712}};
    /** 東の門の外へ続く道の点（東の門の口の真ん中から）。「東の草原」へ。 */
    private static final double[][] EAST_ROAD = {
            {117, 0}, {128, 0}, {140, -1}, {152, -4}, {164, -8}, {178, -10}, {192, -9}, {206, -5}, {220, 0}, {236, 4}, {252, 6},
            {270, 4}, {290, -1}, {312, -5}, {336, -6}, {362, -3}, {392, 2}, {424, 5}, {458, 3}, {494, -2}, {530, -4}, {570, -1},
            {612, 3}, {660, 2}, {712, 0}};

    public static final List<Road> ROADS;
    /** 跡（形を作るときに、地面の高さを決めたもの）。 */
    public static final List<Site> SITES;
    /** 遠くの村（形を作るときに、地面の高さを決めたもの）。 */
    public static final List<Village> VILLAGES;

    // ---- 道の近くを探す格子（32ブロックごと。道の点から72ブロック以内の升に、その点の番号を入れる）
    private static final int GRID = 32;
    private static final int GRID_REACH = 72;
    private static final int GRID_MIN = -FAR_RADIUS - 64;
    private static final int GRID_N = (2 * (FAR_RADIUS + 64)) / GRID + 1;
    private static final int[][] GRID_ROAD;
    private static final int[][] GRID_INDEX;

    // ================================================================ 湖（南の門を出た左手。エンディングの「湖を越えて」）

    public static final double LAKE_X = -36.0;
    public static final double LAKE_Z = 168.0;
    public static final double LAKE_RX = 31.0;
    public static final double LAKE_RZ = 19.0;
    private static final double LAKE_ROT = Math.toRadians(-12.0);

    // ================================================================ 方角ごとの形（北から時計回り、45度ごと）

    /** 丘の高さ。 */
    private static final double[] HILL = {10, 9, 6, 9, 13, 15, 15, 12};
    /** 山の高さ。 */
    private static final double[] MOUNTAIN = {88, 70, 22, 55, 76, 86, 88, 90};
    /** 山が立ち上がりはじめる所（半径）。 */
    private static final double[] ONSET = {176, 186, 236, 198, 172, 170, 172, 174};
    /** 荒れ地らしさ（北の荒れ地）。 */
    private static final double[] WASTE_W = {1.0, 0.65, 0.0, 0.0, 0.0, 0.0, 0.1, 0.8};
    /** 草原らしさ（東の草原）。 */
    private static final double[] GRASS_W = {0.0, 0.3, 1.0, 0.55, 0.0, 0.0, 0.0, 0.0};
    /** 森らしさ。 */
    private static final double[] FOREST_W = {0.05, 0.2, 0.3, 0.65, 1.0, 1.0, 0.95, 0.35};

    static {
        List<Road> roads = new ArrayList<>();
        roads.add(buildRoad("south", SOUTH_ROAD, 4.5, 2.5));
        roads.add(buildRoad("east", EAST_ROAD, 4.5, 2.5));
        ROADS = Collections.unmodifiableList(roads);
        // 道の近くを探す格子
        List<List<int[]>> cells = new ArrayList<>(GRID_N * GRID_N);
        for (int i = 0; i < GRID_N * GRID_N; i++) {
            cells.add(new ArrayList<>());
        }
        for (int r = 0; r < roads.size(); r++) {
            Road road = roads.get(r);
            for (int i = 0; i < road.length(); i += 2) {
                int gx0 = cell(road.px[i] - GRID_REACH);
                int gx1 = cell(road.px[i] + GRID_REACH);
                int gz0 = cell(road.pz[i] - GRID_REACH);
                int gz1 = cell(road.pz[i] + GRID_REACH);
                for (int gx = gx0; gx <= gx1; gx++) {
                    for (int gz = gz0; gz <= gz1; gz++) {
                        if (gx < 0 || gz < 0 || gx >= GRID_N || gz >= GRID_N) {
                            continue;
                        }
                        cells.get(gx * GRID_N + gz).add(new int[]{r, i});
                    }
                }
            }
        }
        GRID_ROAD = new int[GRID_N * GRID_N][];
        GRID_INDEX = new int[GRID_N * GRID_N][];
        for (int c = 0; c < cells.size(); c++) {
            List<int[]> list = cells.get(c);
            GRID_ROAD[c] = new int[list.size()];
            GRID_INDEX[c] = new int[list.size()];
            for (int k = 0; k < list.size(); k++) {
                GRID_ROAD[c][k] = list.get(k)[0];
                GRID_INDEX[c][k] = list.get(k)[1];
            }
        }
        // 道の高さ：道のない形を道にそって計り、なめらかにして、坂をゆるくする（門の前は 0）
        for (Road road : roads) {
            settleRoad(road);
        }
        SITES = Collections.unmodifiableList(buildSites());
        VILLAGES = Collections.unmodifiableList(buildVillages());
    }

    private static int cell(double v) {
        return (int) Math.floor((v - GRID_MIN) / GRID);
    }

    // ================================================================ 形を計る

    /**
     * (x, z) の答えを s に書く。
     */
    public static void sample(double x, double z, Sample s) {
        s.site = null;
        s.village = false;
        s.lakeBottom = Integer.MIN_VALUE;
        s.road = -1;
        s.roadS = 0.0;
        s.roadDist = 1.0e9;
        s.roadHalf = 0.0;
        s.forest = 0.0;
        s.waste = 0.0;
        s.grass = 0.0;
        double r = Math.sqrt(x * x + z * z);
        if (isProtected(x, z, r)) {
            s.guarded = true;
            s.height = 0.0;
            s.kind = GRASS;
            return;
        }
        s.guarded = false;
        nearestRoad(x, z, s);
        double margin = guardDistance(x, z, r);
        double theta = warpedAngle(x, z, r);
        double waste = profile(WASTE_W, theta);
        double grass = profile(GRASS_W, theta);
        double forestW = profile(FOREST_W, theta);
        s.waste = waste;
        s.grass = grass;
        // 道の上
        Road road = s.road >= 0 ? ROADS.get(s.road) : null;
        double h = terrain(x, z, r, theta, s.roadDist, margin);
        if (road != null) {
            double roadY = road.heightAt(s.roadS);
            double hw = s.roadHalf;
            double t = smoothstep(hw + 1.0, hw + 11.0, s.roadDist);
            h = roadY + (h - roadY) * t;
        }
        // 湖（水のまわりは平らに）
        double e = lakeDistance(x, z);
        if (e < 1.9) {
            h *= smoothstep(1.12, 1.9, e);
        }
        // 跡の平らな所
        for (Site site : SITES) {
            double dx = x - site.x();
            double dz = z - site.z();
            double lim = site.radius() + 9.0;
            if (dx * dx + dz * dz < lim * lim) {
                double d = Math.sqrt(dx * dx + dz * dz);
                double t = smoothstep(site.radius(), site.radius() + 9.0, d);
                h = site.y() + (h - site.y()) * t;
                if (d <= site.radius()) {
                    s.site = site;
                }
            }
        }
        // 遠くの村（谷の平らな所）
        if (r > REAL_RADIUS + 100.0) {
            for (Village v : VILLAGES) {
                double dx = x - v.x();
                double dz = z - v.z();
                double lim = v.radius() + 40.0;
                if (dx * dx + dz * dz < lim * lim) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    h = v.y() + (h - v.y()) * smoothstep(v.radius(), v.radius() + 40.0, d);
                    if (d <= v.radius()) {
                        s.village = true;
                    }
                }
            }
        }
        s.height = h;
        // 森の濃さ
        s.forest = s.village ? 0.0 : forestDensity(x, z, r, forestW, grass, waste, h, margin, s.roadDist - s.roadHalf, e);
        // 地面の種類
        if (e < 1.0) {
            s.kind = WATER;
            double depth = 1.0 + 4.6 * Math.pow(Math.max(0.0, 1.0 - e), 0.8);
            s.lakeBottom = LAKE_LEVEL - (int) Math.round(depth);
            s.height = LAKE_LEVEL;
        } else if (road != null && s.roadDist <= s.roadHalf) {
            s.kind = ROAD;
        } else if (e < 1.16) {
            s.kind = SAND;
        } else if (s.site != null) {
            s.kind = s.site.kind() == SiteKind.FIELD ? FIELD : PAD;
        } else if (s.village) {
            s.kind = VILLAGE;
        } else if (h >= SNOW_LINE + 4.0 * noise(x / 23.0 + 311.0, z / 23.0 - 97.0)) {
            s.kind = SNOW;
        } else if (waste + 0.3 * noise(x / 18.0 - 133.0, z / 18.0 + 57.0) > 0.5) {
            s.kind = WASTE;
        } else if (s.forest > 0.3) {
            s.kind = FOREST;
        } else if (grass > 0.5 && noise(x / 40.0 - 51.0, z / 40.0 + 17.0) > 0.1) {
            s.kind = MEADOW;
        } else {
            s.kind = GRASS;
        }
    }

    /** 岩肌にする傾き（隣のマスとの高さの差）を見て、地面の種類を岩にするか。 */
    public static int withSlope(int kind, double slope, double waste) {
        if (kind == WATER || kind == ROAD || kind == SAND || kind == PAD || kind == FIELD || kind == VILLAGE) {
            return kind;
        }
        double limit = waste > 0.5 ? 0.85 : 1.25;
        if (slope > limit) {
            return ROCK;
        }
        return kind;
    }

    /** 城壁と角の塔・門の塔、塔前広場と塔の入口、湖畔の釣り場（建てた街のブロックがある所）。 */
    public static boolean isProtected(double x, double z) {
        return isProtected(x, z, Math.sqrt(x * x + z * z));
    }

    private static boolean isProtected(double x, double z, double r) {
        if (r < TOWN_EDGE) {
            // 門の口の前（城壁の外の面から外）は、道を敷く
            if (z >= WALL_OUT + 1.0 && Math.abs(x) <= 4.0) {
                return false;
            }
            if (x >= WALL_OUT + 1.0 && Math.abs(z) <= 4.0) {
                return false;
            }
            return true;
        }
        return inRect(x, z, -25, -181, 25, -113) || inRect(x, z, -133, 46, -82, 97);
    }

    private static boolean inRect(double x, double z, double x0, double z0, double x1, double z1) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1;
    }

    private static double rectDistance(double x, double z, double x0, double z0, double x1, double z1) {
        double dx = Math.max(Math.max(x0 - x, 0.0), x - x1);
        double dz = Math.max(Math.max(z0 - z, 0.0), z - z1);
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** 守る所からの距離（外で正）。 */
    private static double guardDistance(double x, double z, double r) {
        double d = r - TOWN_EDGE;
        d = Math.min(d, rectDistance(x, z, -25, -181, 25, -113));
        d = Math.min(d, rectDistance(x, z, -133, 46, -82, 97));
        return d;
    }

    /** 方角（北 0、東 90、南 180、西 270）に、少しゆらぎを足したもの。 */
    private static double warpedAngle(double x, double z, double r) {
        double a = Math.toDegrees(Math.atan2(x, -z));
        a += 16.0 * noise(x / 170.0 + 41.0, z / 170.0 - 13.0);
        a %= 360.0;
        if (a < 0.0) {
            a += 360.0;
        }
        return a;
    }

    /** 45度ごとの値を、方角でなめらかにつなぐ。 */
    private static double profile(double[] values, double theta) {
        double p = theta / 45.0;
        int i = (int) Math.floor(p);
        double t = p - i;
        double a = values[Math.floorMod(i, 8)];
        double b = values[Math.floorMod(i + 1, 8)];
        double u = (1.0 - Math.cos(Math.PI * t)) * 0.5;
        return a + (b - a) * u;
    }

    /** 道を除いた地面（丘と山）。山は道の近くで低くなる（谷・峠）。 */
    private static double terrain(double x, double z, double r, double theta, double roadDist, double margin) {
        double hill = profile(HILL, theta);
        double mountain = profile(MOUNTAIN, theta);
        double onset = profile(ONSET, theta);
        double hn = fbm(x / 92.0 + 100.0, z / 92.0 - 300.0, 4) * 0.5 + 0.5;
        double hills = hill * Math.pow(clamp01(hn), 1.25) * smoothstep(TOWN_EDGE + 2.0, TOWN_EDGE + 52.0, r);
        // 山：大きな山の塊（ゆがめた広いノイズ）に、尾根の筋を重ねる
        double wx = x + 46.0 * noise(x / 210.0 + 5.3, z / 210.0 - 3.1);
        double wz = z + 46.0 * noise(x / 210.0 - 8.7, z / 210.0 + 9.4);
        double broad = fbm(wx / 230.0 + 61.0, wz / 230.0 - 17.0, 3) * 0.5 + 0.5;
        double ridge = ridged(wx / 175.0 - 700.0, wz / 175.0 + 250.0, 3);
        double massif = clamp01(0.66 * broad + 0.5 * ridge - 0.16);
        double rise = smoothstep(onset, onset + 90.0, r);
        double valley = smoothstep(12.0, 64.0, roadDist);
        double mountains = mountain * rise * Math.pow(massif, 1.3) * valley;
        double h = hills + mountains;
        double flat = smoothstep(FLAT_MARGIN, FLAT_MARGIN + RAMP, margin);
        return h * flat;
    }

    /** 森の濃さ（0〜1）。 */
    private static double forestDensity(double x, double z, double r, double forestW, double grass, double waste, double h,
                                        double margin, double roadEdge, double lakeE) {
        double fn = fbm(x / 64.0 - 900.0, z / 64.0 + 400.0, 3);
        double patch = smoothstep(-0.2, 0.3, fn);
        double d = forestW * patch * (0.55 + 0.45 * smoothstep(150.0, 205.0, r))
                + grass * 0.16 * smoothstep(0.2, 0.55, fn)
                + waste * 0.05;
        d *= smoothstep(10.0, 24.0, margin);
        d *= smoothstep(1.5, 5.0, roadEdge);
        d *= smoothstep(1.2, 1.5, lakeE);
        d *= 1.0 - smoothstep(42.0, 58.0, h);
        return clamp01(d);
    }

    // ================================================================ 木

    /**
     * 木を置く格子のマス (i, j)（{@link #TREE_CELL} ごと）に木があれば、その場所と種類を返す（long に x・z・種類・高さの種を
     * 詰める）。なければ −1。
     */
    public static long tree(int i, int j, Sample s) {
        int h = hash(i, j, 0x7EE);
        int ox = Math.floorMod(h, TREE_CELL);
        int oz = Math.floorMod(h >> 8, TREE_CELL);
        int x = i * TREE_CELL + ox;
        int z = j * TREE_CELL + oz;
        sample(x, z, s);
        if (s.guarded || s.forest <= 0.0) {
            return -1L;
        }
        double roll = (hash(i, j, 0x1EAF) & 0xFFFF) / 65536.0;
        if (roll >= s.forest * 0.95) {
            return -1L;
        }
        if (s.kind == WATER || s.kind == SAND || s.kind == ROAD || s.kind == PAD || s.kind == FIELD || s.kind == SNOW
                || s.site != null || s.roadDist < s.roadHalf + 3.0 || lakeDistance(x, z) < 1.35) {
            return -1L;
        }
        int type = treeType(x, z, s, hash(i, j, 0x7A1));
        return ((long) (x & 0xFFFF)) | ((long) (z & 0xFFFF) << 16) | ((long) type << 32) | ((long) (h >>> 16 & 0xFF) << 40);
    }

    public static int treeX(long t) {
        return (short) (t & 0xFFFF);
    }

    public static int treeZ(long t) {
        return (short) ((t >> 16) & 0xFFFF);
    }

    public static int treeType(long t) {
        return (int) ((t >> 32) & 0xFF);
    }

    public static int treeSeed(long t) {
        return (int) ((t >> 40) & 0xFF);
    }

    private static int treeType(double x, double z, Sample s, int h) {
        double roll = (h & 0xFFFF) / 65536.0;
        if (s.waste > 0.5) {
            return s.height > 22.0 && roll < 0.35 ? TREE_SPRUCE : TREE_DEAD;
        }
        if (s.grass > 0.5) {
            return roll < 0.72 ? TREE_OAK : TREE_BIRCH;
        }
        double kind = noise(x / 48.0 + 222.0, z / 48.0 - 61.0);
        if (s.height > 30.0 + 6.0 * kind) {
            return roll < 0.8 ? TREE_SPRUCE : TREE_BIRCH;
        }
        if (kind > 0.28) {
            return roll < 0.7 ? TREE_DARK_OAK : TREE_OAK;
        }
        if (kind < -0.3) {
            return roll < 0.65 ? TREE_BIRCH : TREE_OAK;
        }
        return roll < 0.75 ? TREE_OAK : roll < 0.9 ? TREE_BIRCH : TREE_SPRUCE;
    }

    // ================================================================ 道を作る

    private static Road buildRoad(String id, double[][] points, double startHalf, double endHalf) {
        // Catmull-Rom で細かく分けて、1ブロックごとに置き直す
        List<double[]> fine = new ArrayList<>();
        for (int i = 0; i < points.length - 1; i++) {
            double[] p0 = points[Math.max(0, i - 1)];
            double[] p1 = points[i];
            double[] p2 = points[i + 1];
            double[] p3 = points[Math.min(points.length - 1, i + 2)];
            for (int k = 0; k < 32; k++) {
                double t = k / 32.0;
                fine.add(new double[]{catmull(p0[0], p1[0], p2[0], p3[0], t), catmull(p0[1], p1[1], p2[1], p3[1], t)});
            }
        }
        fine.add(points[points.length - 1].clone());
        List<double[]> even = new ArrayList<>();
        even.add(fine.get(0));
        double carry = 0.0;
        for (int i = 1; i < fine.size(); i++) {
            double[] a = fine.get(i - 1);
            double[] b = fine.get(i);
            double seg = Math.hypot(b[0] - a[0], b[1] - a[1]);
            double pos = 1.0 - carry;
            while (pos <= seg) {
                double t = pos / seg;
                even.add(new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t});
                pos += 1.0;
            }
            carry = seg - (pos - 1.0);
        }
        double[] px = new double[even.size()];
        double[] pz = new double[even.size()];
        for (int i = 0; i < even.size(); i++) {
            px[i] = even.get(i)[0];
            pz[i] = even.get(i)[1];
        }
        return new Road(id, px, pz, new double[even.size()], startHalf, endHalf);
    }

    private static double catmull(double p0, double p1, double p2, double p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return 0.5 * ((2.0 * p1) + (-p0 + p2) * t + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2 + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3);
    }

    private static void settleRoad(Road road) {
        int n = road.length();
        double[] raw = new double[n];
        for (int i = 0; i < n; i++) {
            double x = road.px[i];
            double z = road.pz[i];
            double r = Math.sqrt(x * x + z * z);
            raw[i] = terrain(x, z, r, warpedAngle(x, z, r), 0.0, guardDistance(x, z, r));
        }
        double[] y = raw;
        for (int pass = 0; pass < 3; pass++) {
            y = boxBlur(y, 22);
        }
        // 坂をゆるく（6ブロックで1段まで）
        double grade = 1.0 / 6.0;
        for (int i = 1; i < n; i++) {
            y[i] = Math.min(y[i], y[i - 1] + grade);
            y[i] = Math.max(y[i], y[i - 1] - grade);
        }
        for (int i = n - 2; i >= 0; i--) {
            y[i] = Math.min(y[i], y[i + 1] + grade);
            y[i] = Math.max(y[i], y[i + 1] - grade);
        }
        // 門の前は 0（門の口の床）
        for (int i = 0; i < n; i++) {
            double t = smoothstep(10.0, 40.0, i);
            road.py[i] = y[i] * t;
        }
    }

    private static double[] boxBlur(double[] v, int radius) {
        int n = v.length;
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double sum = 0.0;
            int count = 0;
            for (int k = Math.max(0, i - radius); k <= Math.min(n - 1, i + radius); k++) {
                sum += v[k];
                count++;
            }
            out[i] = sum / count;
        }
        return out;
    }

    /** いちばん近い道（72ブロックまで）を探して s に書く。 */
    private static void nearestRoad(double x, double z, Sample s) {
        int gx = cell(x);
        int gz = cell(z);
        if (gx < 0 || gz < 0 || gx >= GRID_N || gz >= GRID_N) {
            return;
        }
        int c = gx * GRID_N + gz;
        int[] roads = GRID_ROAD[c];
        int[] idx = GRID_INDEX[c];
        double best = Double.MAX_VALUE;
        int bestRoad = -1;
        int bestIndex = 0;
        for (int k = 0; k < roads.length; k++) {
            Road road = ROADS.get(roads[k]);
            int i = idx[k];
            double dx = x - road.px[i];
            double dz = z - road.pz[i];
            double d = dx * dx + dz * dz;
            if (d < best) {
                best = d;
                bestRoad = roads[k];
                bestIndex = i;
            }
        }
        if (bestRoad < 0) {
            return;
        }
        // 近くの点の間（線分）で、正しい距離と道のりを出す
        Road road = ROADS.get(bestRoad);
        double bestD = Double.MAX_VALUE;
        double bestS = bestIndex;
        for (int i = Math.max(0, bestIndex - 3); i < Math.min(road.length() - 1, bestIndex + 3); i++) {
            double ax = road.px[i];
            double az = road.pz[i];
            double bx = road.px[i + 1];
            double bz = road.pz[i + 1];
            double vx = bx - ax;
            double vz = bz - az;
            double len2 = vx * vx + vz * vz;
            double t = len2 <= 0.0 ? 0.0 : ((x - ax) * vx + (z - az) * vz) / len2;
            t = Math.max(0.0, Math.min(1.0, t));
            double qx = ax + vx * t - x;
            double qz = az + vz * t - z;
            double d = qx * qx + qz * qz;
            if (d < bestD) {
                bestD = d;
                bestS = i + t;
            }
        }
        double dist = Math.sqrt(bestD);
        // 道の終わり（遠く）より先は、道として扱わない
        if (bestS >= road.length() - 1.5 && dist > 4.0) {
            return;
        }
        s.road = bestRoad;
        s.roadDist = dist;
        s.roadS = bestS;
        s.roadHalf = road.halfWidth(bestS);
    }

    // ================================================================ 湖

    /** 湖のふちを 1 とした距離（ふちが少しゆらぐ）。 */
    public static double lakeDistance(double x, double z) {
        double dx = x - LAKE_X;
        double dz = z - LAKE_Z;
        double u = dx * Math.cos(LAKE_ROT) + dz * Math.sin(LAKE_ROT);
        double v = -dx * Math.sin(LAKE_ROT) + dz * Math.cos(LAKE_ROT);
        double e = Math.sqrt((u / LAKE_RX) * (u / LAKE_RX) + (v / LAKE_RZ) * (v / LAKE_RZ));
        if (e < 2.5) {
            e += 0.07 * noise(x / 11.0 + 71.0, z / 11.0 - 29.0);
        }
        return e;
    }

    // ================================================================ 跡

    private static List<Site> buildSites() {
        // id・種類・真ん中・平らにする半径・向き（地面の高さは、道と湖を入れた形から決める）
        Object[][] table = {
                {"well_south", SiteKind.WELL, 27, 136, 4, 0},
                {"house_southeast", SiteKind.HOUSE, 58, 150, 8, 1},
                {"field_southeast", SiteKind.FIELD, 44, 176, 11, 0},
                {"cart_south", SiteKind.CART, 31, 198, 3, 1},
                {"milestone_south", SiteKind.MILESTONE, 10, 147, 2, 2},
                {"pillars_southwest", SiteKind.PILLARS, -76, 214, 7, 0},
                {"shrine_west", SiteKind.SHRINE, -152, 122, 4, 1},
                {"house_west", SiteKind.HOUSE, -160, -22, 8, 3},
                {"well_northwest", SiteKind.WELL, -70, -150, 4, 2},
                {"pillars_north", SiteKind.PILLARS, 54, -206, 7, 1},
                {"watchtower_northeast", SiteKind.WATCHTOWER, 126, -114, 6, 0},
                {"milestone_east", SiteKind.MILESTONE, 152, 5, 2, 3},
                {"well_east", SiteKind.WELL, 170, 32, 4, 1},
                {"house_east", SiteKind.HOUSE, 196, -50, 8, 0},
                {"field_east", SiteKind.FIELD, 150, 46, 11, 1}};
        List<Site> sites = new ArrayList<>();
        Sample s = new Sample();
        for (Object[] row : table) {
            int x = (Integer) row[2];
            int z = (Integer) row[3];
            // 跡を入れない形で、真ん中の高さを計る
            double h = baseHeight(x, z, s);
            sites.add(new Site((String) row[0], (SiteKind) row[1], x, z, (Integer) row[4], (Integer) row[5], (int) Math.round(h)));
        }
        return sites;
    }

    private static List<Village> buildVillages() {
        // 南の道の先（地平線の村）・南西・南東・東の道の先（東の草原）・西
        int[][] table = {{34, 548, 26}, {-236, 470, 20}, {262, 430, 20}, {560, 36, 24}, {-470, 150, 18}};
        List<Village> villages = new ArrayList<>();
        Sample s = new Sample();
        for (int[] row : table) {
            double h = baseHeight(row[0], row[1], s);
            villages.add(new Village(row[0], row[1], row[2], (int) Math.round(Math.max(2.0, Math.min(22.0, h * 0.5)))));
        }
        return villages;
    }

    /** 跡を入れない、道と湖を入れた地面の高さ（跡の高さを決めるときだけ使う）。 */
    private static double baseHeight(double x, double z, Sample s) {
        double r = Math.sqrt(x * x + z * z);
        s.road = -1;
        s.roadDist = 1.0e9;
        nearestRoad(x, z, s);
        double margin = guardDistance(x, z, r);
        double theta = warpedAngle(x, z, r);
        double h = terrain(x, z, r, theta, s.roadDist, margin);
        if (s.road >= 0) {
            Road road = ROADS.get(s.road);
            double roadY = road.heightAt(s.roadS);
            double t = smoothstep(s.roadHalf + 1.0, s.roadHalf + 11.0, s.roadDist);
            h = roadY + (h - roadY) * t;
        }
        double e = lakeDistance(x, z);
        if (e < 1.9) {
            h *= smoothstep(1.12, 1.9, e);
        }
        return h;
    }

    // ================================================================ 数の道具（決まった数だけで決まる）

    /** Perlin のノイズ（およそ −1〜1）。 */
    public static double noise(double x, double z) {
        int xi = (int) Math.floor(x);
        int zi = (int) Math.floor(z);
        double xf = x - xi;
        double zf = z - zi;
        int xa = xi & 255;
        int za = zi & 255;
        double u = fade(xf);
        double v = fade(zf);
        int aa = PERM[PERM[xa] + za];
        int ab = PERM[PERM[xa] + za + 1];
        int ba = PERM[PERM[xa + 1] + za];
        int bb = PERM[PERM[xa + 1] + za + 1];
        double x1 = lerp(u, grad(aa, xf, zf), grad(ba, xf - 1.0, zf));
        double x2 = lerp(u, grad(ab, xf, zf - 1.0), grad(bb, xf - 1.0, zf - 1.0));
        return lerp(v, x1, x2);
    }

    private static double fbm(double x, double z, int octaves) {
        double sum = 0.0;
        double amp = 1.0;
        double norm = 0.0;
        double f = 1.0;
        for (int o = 0; o < octaves; o++) {
            sum += noise(x * f + o * 17.31, z * f - o * 9.73) * amp;
            norm += amp;
            amp *= 0.5;
            f *= 2.03;
        }
        return sum / norm;
    }

    /** 尾根のノイズ（0〜1。尾根が 1）。 */
    private static double ridged(double x, double z, int octaves) {
        double sum = 0.0;
        double amp = 1.0;
        double norm = 0.0;
        double f = 1.0;
        double weight = 1.0;
        for (int o = 0; o < octaves; o++) {
            double n = 1.0 - Math.abs(noise(x * f + o * 31.7, z * f + o * 13.1));
            n *= n;
            n *= weight;
            weight = clamp01(n * 1.6);
            sum += n * amp;
            norm += amp;
            amp *= 0.5;
            f *= 2.1;
        }
        return clamp01(sum / norm * 1.15);
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private static double grad(int h, double x, double z) {
        switch (h & 7) {
            case 0:
                return x + z;
            case 1:
                return x - z;
            case 2:
                return -x + z;
            case 3:
                return -x - z;
            case 4:
                return x * 1.4142135623730951;
            case 5:
                return -x * 1.4142135623730951;
            case 6:
                return z * 1.4142135623730951;
            default:
                return -z * 1.4142135623730951;
        }
    }

    /** 整数の座標から決まる、ばらばらの数。 */
    public static int hash(int x, int z, int salt) {
        int h = x * 0x27D4EB2D ^ z * 0x165667B1 ^ salt * 0x61C88647;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return h;
    }

    public static double smoothstep(double edge0, double edge1, double v) {
        double t = clamp01((v - edge0) / (edge1 - edge0));
        return t * t * (3.0 - 2.0 * t);
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : v > 1.0 ? 1.0 : v;
    }
}
