package jp.amemaru.lostconnection.casino.parlor;

/**
 * リール制御（11月27日【補完】。本物のパチスロと同じく、止めボタンを押した所から、最大4コマすべって止まる）。
 *
 * <p>リールの位置は、中段に見えている図柄の番号。図柄は上から下へ流れるので、止めボタンを押した位置 p から k コマすべると、
 * 止まる位置は p − k（k = 0〜4）。上段は位置 − 1、下段は位置 + 1 の図柄。</p>
 *
 * <p>役の形は「組」で数える（同じ図柄の並びの役は同じ組。チェリーは役ごと）。そのゲームでそろってよい組（{@code allowed}。ビットの
 * 集まり）だけを許し、ねらう組（{@code goal}）がそろう止め方があれば、それを選ぶ。2つ目のリールを止めるときは、残りのリールの
 * どこを押されても「そろってはいけない形」をよけられる止め方だけを選ぶ（先読み）。</p>
 *
 * <p>12月6日【補完】：有効ラインが5本（中段・上段・下段・斜め2本）になり、1つ目の止め方しだいで、あとでよけられない形が出るように
 * なったので、1つ目のリールから先を全部読んで選ぶ。止められる5つの所それぞれで、残りのリールを、どの順で・どこを押されても
 * （押し順ベルは、押し順をまちがえたときも）、(1) そろってはいけない形が出る押し所がいちばん少なく、(2) ねらう形がそろわない押し所が
 * いちばん少ない所を選ぶ。同じなら、すべりの少ない所。そろった形は台ごとに表にしておき、1つ目の止め方は覚えておく。</p>
 */
public final class ReelControl {
    /** すべる最大のコマ数。 */
    public static final int MAX_SLIP = 4;
    /** 止めた所で、もうそろってはいけない形が出ている（左のリールのチェリー）。 */
    private static final long EARLY = 1L << 50;
    /** そろってはいけない形が出る押し所1つ分（ねらう形がそろわない押し所は1つ1）。 */
    private static final long BAD = 1L << 20;

    private ReelControl() {
    }

    public static int mod(int v, int n) {
        int m = v % n;
        return m < 0 ? m + n : m;
    }

    /** リール r の位置 pos で、段 row（0 上・1 中・2 下）に見える図柄。 */
    public static char symbolAt(SlotSpec spec, int r, int pos, int row) {
        String reel = spec.reel(r);
        return reel.charAt(mod(pos + row - 1, reel.length()));
    }

    /**
     * 止まっているリール（{@code pos[r] >= 0}）から、もう決まった「そろった形」の組（ビット）。ライン役は3つとも止まってから、
     * チェリーは左のリールが止まった時から決まる。
     */
    public static int completed(SlotSpec spec, int[] pos) {
        int mask = 0;
        int groups = spec.groups();
        if (pos[0] >= 0) {
            for (int g = 0; g < groups; g++) {
                if (!spec.groupCherry(g)) {
                    continue;
                }
                char c = spec.groupPattern(g)[0];
                for (int row : spec.groupRows(g)) {
                    if (symbolAt(spec, 0, pos[0], row) == c) {
                        mask |= 1 << g;
                    }
                }
            }
        }
        if (pos[0] >= 0 && pos[1] >= 0 && pos[2] >= 0) {
            for (int[] line : spec.lines()) {
                char a = symbolAt(spec, 0, pos[0], line[0]);
                char b = symbolAt(spec, 1, pos[1], line[1]);
                char c = symbolAt(spec, 2, pos[2], line[2]);
                for (int g = 0; g < groups; g++) {
                    if (spec.groupCherry(g)) {
                        continue;
                    }
                    char[] p = spec.groupPattern(g);
                    if (p[0] == a && p[1] == b && p[2] == c) {
                        mask |= 1 << g;
                    }
                }
            }
        }
        return mask;
    }

    /** 押し順のない止め方（押し順ベルでないとき）。 */
    public static int stop(SlotSpec spec, int[] pos, int r, int press, int goal, int allowed) {
        return stop(spec, pos, r, press, goal, allowed, null);
    }

    /**
     * リール r を、押した位置 press から止める。goal はねらう組（なければ −1）、allowed はそろってよい組のビット、order は押し順ベルの
     * 正解の押し順（ここまで正解のときだけ。ほかは null。先の押し順がこれとちがえば、そこからはなにもそろえない）。
     * 戻り値は止まる位置（pos[r] にも入れる）。
     */
    public static int stop(SlotSpec spec, int[] pos, int r, int press, int goal, int allowed, int[] order) {
        int n = spec.reelLength();
        int stopped = 0;
        for (int i = 0; i < 3; i++) {
            if (i != r && pos[i] >= 0) {
                stopped++;
            }
        }
        press = mod(press, n);
        // 1つ目の止め方は、ねらい・リール・押した所だけで決まるので、覚えておく
        Long key = stopped == 0 ? firstKey(r, press, goal, allowed, order) : null;
        if (key != null) {
            Integer known = spec.firstStops().get(key);
            if (known != null) {
                pos[r] = known;
                return known;
            }
        }
        Masks m = masks(spec);
        int best = press;
        long bestCost = Long.MAX_VALUE;
        for (int k = 0; k <= MAX_SLIP; k++) {
            int q = mod(press - k, n);
            pos[r] = q;
            long cost = switch (stopped) {
                case 2 -> finalCost(m, pos, goal, allowed);
                case 1 -> secondCost(m, pos, goal, allowed);
                default -> firstCost(m, pos, r, goal, allowed, order);
            };
            // 同じなら、すべりの少ない所
            if (cost < bestCost) {
                bestCost = cost;
                best = q;
            }
        }
        pos[r] = best;
        if (key != null) {
            spec.firstStops().put(key, best);
        }
        return best;
    }

    /** 3つ目：そろってはいけない形が出れば BAD、ねらう形がそろわなければ 1、そろえば（ねらいがなければ）0。 */
    static long finalCost(Masks m, int[] pos, int goal, int allowed) {
        int done = m.full[(pos[0] * m.n + pos[1]) * m.n + pos[2]];
        if ((done & ~allowed) != 0) {
            return BAD;
        }
        return goal >= 0 && (done & (1 << goal)) == 0 ? 1 : 0;
    }

    /** 2つ目：残りのリールの押し所それぞれで、いちばんよい止め方をしたときの、3つ目の重さの合計（先読み）。 */
    static long secondCost(Masks m, int[] pos, int goal, int allowed) {
        if (pos[0] >= 0 && (m.cherry[pos[0]] & ~allowed) != 0) {
            return EARLY;
        }
        int last = pos[0] < 0 ? 0 : pos[1] < 0 ? 1 : 2;
        int n = m.n;
        long[] at = new long[n];
        for (int q = 0; q < n; q++) {
            pos[last] = q;
            at[q] = finalCost(m, pos, goal, allowed);
        }
        pos[last] = -1;
        return pressSum(at, n);
    }

    /**
     * 1つ目：つぎに止められるリール（2つのどちらか）と、その押し所それぞれで、2つ目のいちばんよい止め方をしたときの重さの合計。
     * 押し順ベルで、つぎのリールが正解でなければ、そこからはなにもそろえない（そろってはいけない形として数える）。
     */
    static long firstCost(Masks m, int[] pos, int r1, int goal, int allowed, int[] order) {
        if (r1 == 0 && (m.cherry[pos[0]] & ~allowed) != 0) {
            return EARLY;
        }
        int n = m.n;
        long total = 0;
        long[] at = new long[n];
        for (int r2 = 0; r2 < 3; r2++) {
            if (r2 == r1) {
                continue;
            }
            boolean keep = order == null || order[1] == r2;
            int g2 = keep ? goal : -1;
            int a2 = keep ? allowed : 0;
            for (int q2 = 0; q2 < n; q2++) {
                pos[r2] = q2;
                at[q2] = secondCost(m, pos, g2, a2);
            }
            pos[r2] = -1;
            total += pressSum(at, n);
        }
        return total;
    }

    /** 押し所それぞれ（そこから4コマの中で、いちばん軽い所に止める）の重さの合計。 */
    private static long pressSum(long[] at, int n) {
        long total = 0;
        for (int press = 0; press < n; press++) {
            long min = Long.MAX_VALUE;
            for (int k = 0; k <= MAX_SLIP; k++) {
                min = Math.min(min, at[mod(press - k, n)]);
            }
            total += min;
        }
        return total;
    }

    private static Long firstKey(int r, int press, int goal, int allowed, int[] order) {
        long code = order == null ? 0 : 1 + order[0] * 9L + order[1] * 3L + order[2];
        return (allowed & 0x3FFFFFFFL) | ((long) (goal + 1) << 30) | (code << 36) | ((long) r << 42) | ((long) press << 44);
    }

    /** そろった形の表（3つの位置 → 組のビット）と、左のリールだけで決まるチェリーの表。台ごとに1度だけ作る。 */
    static final class Masks {
        final int n;
        final int[] full;
        final int[] cherry;

        Masks(int n, int[] full, int[] cherry) {
            this.n = n;
            this.full = full;
            this.cherry = cherry;
        }
    }

    static Masks masks(SlotSpec spec) {
        Masks m = spec.controlMasks();
        if (m != null) {
            return m;
        }
        int n = spec.reelLength();
        int[] full = new int[n * n * n];
        int[] cherry = new int[n];
        int[] pos = new int[3];
        for (int a = 0; a < n; a++) {
            cherry[a] = completed(spec, new int[]{a, -1, -1});
            for (int b = 0; b < n; b++) {
                for (int c = 0; c < n; c++) {
                    pos[0] = a;
                    pos[1] = b;
                    pos[2] = c;
                    full[(a * n + b) * n + c] = completed(spec, pos);
                }
            }
        }
        m = new Masks(n, full, cherry);
        spec.controlMasks(m);
        return m;
    }
}
