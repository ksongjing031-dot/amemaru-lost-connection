package jp.amemaru.lostconnection.tower.temple;

import java.util.List;

/**
 * 音の順番の答え合わせ（4階の祈りの間の鈴の石と、ボスのカンターレの選律の歌。11月29日のご指示「音の順番がやっぱりできない」）。
 *
 * <p>前は、決まった時（最後の音が鳴り始めたとき）からの踏みだけを数え、そのあと1つでも違う床を踏むと外れにしていた。そのため、
 * 歌に合わせて先に踏み始めた人や、1音目の床で待っていて最後の音で次の床へ動いた人は、2つ目の床が「1音目」と比べられて外れになった
 * （聞き終えてから踏み始めたときだけ、そろった）。</p>
 *
 * <p>今は、歌い始めから踏んだ床を順に覚え、いちばん新しい踏みまでの並びの終わりが、歌の頭から何音そろっているかを数える（暗証番号の
 * ダイヤル錠と同じ）。歌に合わせて踏んでも、聞き終えてから踏んでも、途中で1音目の床から踏み直してもそろう。違う床を踏んだときは、
 * そろった音が0に戻る（1音目からやり直し）。</p>
 */
public final class SongAnswer {
    private SongAnswer() {
    }

    /** 踏んだ床（番号）を足して、そろった音の数を返す。{@code steps} は歌の長さの分しか覚えない（古い踏みから忘れる）。 */
    public static int push(int[] notes, List<Integer> steps, int plate) {
        steps.add(plate);
        while (steps.size() > notes.length) {
            steps.remove(0);
        }
        return progress(notes, steps);
    }

    /** 踏んだ並びの終わりが、歌の頭から何音そろっているか（0 は、そろった音がない）。 */
    public static int progress(int[] notes, List<Integer> steps) {
        for (int p = Math.min(notes.length, steps.size()); p > 0; p--) {
            boolean match = true;
            for (int i = 0; i < p && match; i++) {
                match = steps.get(steps.size() - p + i) == notes[i];
            }
            if (match) {
                return p;
            }
        }
        return 0;
    }
}
