package jp.amemaru.lostconnection.client.parlor;

import net.minecraft.sounds.SoundEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 遊技台の効果音の手伝い（12月6日のご要望「スロット＆パチンコにもっと効果音を追加する」【補完】）。
 *
 * <ul>
 *   <li>少しあとに鳴らす音（短い旋律・メダルを入れる音を3枚分など）を並べておき、画面を描くたびに、時が来たものを鳴らす</li>
 *   <li>同じ種類の音を鳴らしすぎない間引き（玉が釘に当たる音・クレジットが増える音など）</li>
 * </ul>
 *
 * <p>音はどれもマインクラフトにもとからある音を、高さと大きさを変えて使う（遊ぶ人の画面だけで鳴る）。</p>
 */
final class ParlorSounds {
    private record Planned(long at, SoundEvent sound, float volume, float pitch) {
    }

    private final List<Planned> planned = new ArrayList<>();
    private final Map<String, Long> last = new HashMap<>();

    /** いま鳴らす。 */
    void now(SoundEvent sound, float volume, float pitch) {
        ParlorDraw.play(sound, volume, pitch);
    }

    /** delayMs ミリ秒あとに鳴らす。 */
    void later(long now, long delayMs, SoundEvent sound, float volume, float pitch) {
        if (planned.size() > 64) {
            return;
        }
        planned.add(new Planned(now + Math.max(0, delayMs), sound, volume, pitch));
    }

    /** 同じ音を、stepMs ごとに、高さを変えて続けて鳴らす（短い旋律）。 */
    void notes(long now, SoundEvent sound, float volume, int stepMs, float... pitches) {
        for (int i = 0; i < pitches.length; i++) {
            later(now, (long) i * stepMs, sound, volume, pitches[i]);
        }
    }

    /** key の音を、前に鳴らしてから gapMs ミリ秒たっていれば true（鳴らしすぎない）。 */
    boolean every(String key, long now, long gapMs) {
        Long t = last.get(key);
        if (t != null && now - t < gapMs) {
            return false;
        }
        last.put(key, now);
        return true;
    }

    /** 画面を描くたびに呼ぶ：時が来た音を鳴らす。 */
    void tick(long now) {
        Iterator<Planned> it = planned.iterator();
        while (it.hasNext()) {
            Planned p = it.next();
            if (now >= p.at()) {
                ParlorDraw.play(p.sound(), p.volume(), p.pitch());
                it.remove();
            }
        }
    }
}
