package jp.amemaru.lostconnection.casino.parlor;

import jp.amemaru.lostconnection.casino.CasinoRules;
import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * その日の当たり台（12月21日のご指示「カジノ前に「酒に飲まれたギャンブラー」というNPCを設置しましょう。アイテム「度数の高いお酒」を
 * 用意し渡すことでその日の当たり台のヒントをもらえる」）。
 *
 * <p>当たり台は、いま遊べる台（開場の日から。2階の新台の間は共同事業⑥のあと）のうち、今日の設定と釘から見込む「出る割合」が
 * いちばん高い台【補完】。同じなら台番号の小さい方。毎朝（4時）の設定と釘の決めなおし（{@link DailySettings}）と、管理者が決めた
 * 設定・釘（{@code /amemaru admin casino machine <台番号> setting|nail}）のどちらも、いまの台の中の値から見る。出る割合の見込み：</p>
 * <ul>
 *   <li>スロット：機種の設定ごとの機械割（{@code casino_machines} の {@code payout}）。書いていなければ 97 ＋ 2.5 ×（設定 − 1）</li>
 *   <li>パチンコ：100 × 釘（1,000円あたりの回転数）÷ ボーダー。設定付きの台（沈黙の湖 LT）は、さらに
 *       設定1の大当たり確率の分母 ÷ その設定の分母 を掛ける（確率が良いほど、同じ回転数で多く当たる）</li>
 * </ul>
 * <p>ヒントは3つの段で、だんだん台をしぼる（{@link Pick}）：①島（機種）と、その日の出の見込み ②その島の、番号の若いほうの半分か
 * 大きいほうの半分 ③台番号のおしまいの数字（②と合わせると1台に決まる。島の半分の6台は、4と9を飛ばした続き番号なので、
 * おしまいの数字が重ならない）。</p>
 */
public final class ParlorHints {
    /** 「出る」と言いきれる見込み（%）。これより下は「まあまあ」。 */
    public static final double HOT = 105.0;
    /** 「まあまあ」と言える見込み（%）。これより下は「どこも渋い」。 */
    public static final double EVEN = 100.0;

    /**
     * 当たり台とヒントの中身。
     *
     * @param no        台番号
     * @param island    島の ID（b1 など）
     * @param islandName 島の名前（島の看板の名前。機種の名前と同じ）
     * @param newFloor  2階の新台の間の島か（でなければ地下の遊技場）
     * @param payout    出る割合の見込み（%）
     * @param lowHalf   その島の、番号の若いほうの半分か
     * @param lastDigit 台番号のおしまいの数字
     */
    public record Pick(int no, String island, String islandName, boolean newFloor, double payout, boolean lowHalf, int lastDigit) {
    }

    private ParlorHints() {
    }

    /** 今日の当たり台（遊べる台がなければ null）。 */
    @Nullable
    public static Pick best(MinecraftServer server) {
        ParlorService.Live best = null;
        double bestPayout = -1.0;
        for (ParlorService.Live l : ParlorService.live(server).values()) {
            if (ParlorService.closedReason(server, l, false) != null) {
                continue;
            }
            double p = payout(l);
            if (best == null || p > bestPayout + 1e-9 || (Math.abs(p - bestPayout) <= 1e-9 && l.machine.no() < best.machine.no())) {
                best = l;
                bestPayout = p;
            }
        }
        return best == null ? null : pick(best);
    }

    /** その台番号の台のヒントの中身（台がなければ null。2本目からのお酒で、1本目に選んだ台のことを話すため）。 */
    @Nullable
    public static Pick of(MinecraftServer server, int no) {
        ParlorService.Live l = ParlorService.live(server, no);
        return l == null ? null : pick(l);
    }

    static Pick pick(ParlorService.Live l) {
        ParlorRules rules = CasinoRules.current().parlor();
        ParlorRules.Island island = rules.island(l.machine.island());
        List<Integer> nos = new ArrayList<>();
        for (ParlorRules.Machine m : rules.machinesOf(l.machine.island())) {
            nos.add(m.no());
        }
        Collections.sort(nos);
        int index = nos.indexOf(l.machine.no());
        boolean low = index >= 0 && index < (nos.size() + 1) / 2;
        String name = island != null && !island.name().isBlank() ? island.name() : l.model.name();
        return new Pick(l.machine.no(), l.machine.island(), name, l.machine.newFloor(), payout(l), low, l.machine.no() % 10);
    }

    /** その台の、今日の出る割合の見込み（%）。 */
    public static double payout(ParlorService.Live l) {
        if (l.slot != null) {
            int s = Math.max(1, Math.min(6, l.slot.setting));
            SlotSpec spec = l.model.slot();
            double[] table = spec == null ? null : spec.targetPayout();
            if (table != null && table.length >= s && table[s - 1] > 0) {
                return table[s - 1];
            }
            return 97.0 + 2.5 * (s - 1);
        }
        PachinkoSpec spec = l.model.pachinko();
        if (spec == null || l.pachinko == null || spec.border() <= 0) {
            return 0.0;
        }
        double p = 100.0 * l.pachinko.nail / spec.border();
        if (spec.settings()) {
            int s = Math.max(1, Math.min(6, l.pachinko.setting));
            p *= spec.normal(1) / spec.normal(s);
        }
        return p;
    }
}
