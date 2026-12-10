package jp.amemaru.lostconnection.story;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 問いへの答えの記録（12月7日。Phase 0-A 9章の18階「答えは記録されて最終決戦で使われる」）【補完】。サーバーに残り、日が変わっても
 * 消えない。最終決戦（20階）で、NULLが「あなたがたの答え」として読み上げる。
 *
 * <ul>
 *   <li>{@link #record}：問い（{@code question}。例：{@code f18_lose}）への、ひとりひとりの答え（{@code yes}・{@code no}・
 *       {@code silent}）と、その戦いの多数決（{@code yes}・{@code no}・{@code split}・{@code silent}）</li>
 *   <li>{@link #counts}：その問いへの答えの数（戦いごとに足した、ひとりひとりの答えの数）</li>
 *   <li>{@link #answerOf}：その人の、いちばん新しい答え</li>
 *   <li>{@link #verdicts}：その問いの、戦いごとの多数決（古い順）</li>
 * </ul>
 */
public final class AnswerRecord extends SavedData {
    private static final String NAME = "amemaru_answers";
    public static final String YES = "yes";
    public static final String NO = "no";
    public static final String SILENT = "silent";
    public static final String SPLIT = "split";

    /** 問い → 答え → 数。 */
    private final Map<String, Map<String, Integer>> counts = new LinkedHashMap<>();
    /** 問い → 人 → いちばん新しい答え。 */
    private final Map<String, Map<UUID, String>> latest = new LinkedHashMap<>();
    /** 問い → 戦いごとの多数決。 */
    private final Map<String, List<String>> verdicts = new LinkedHashMap<>();

    public static AnswerRecord load(CompoundTag tag) {
        AnswerRecord r = new AnswerRecord();
        CompoundTag c = tag.getCompound("counts");
        for (String q : c.getAllKeys()) {
            CompoundTag one = c.getCompound(q);
            Map<String, Integer> m = new LinkedHashMap<>();
            for (String a : one.getAllKeys()) {
                m.put(a, one.getInt(a));
            }
            r.counts.put(q, m);
        }
        CompoundTag l = tag.getCompound("latest");
        for (String q : l.getAllKeys()) {
            CompoundTag one = l.getCompound(q);
            Map<UUID, String> m = new LinkedHashMap<>();
            for (String id : one.getAllKeys()) {
                try {
                    m.put(UUID.fromString(id), one.getString(id));
                } catch (IllegalArgumentException ignored) {
                    // 壊れた行は読み飛ばす
                }
            }
            r.latest.put(q, m);
        }
        CompoundTag v = tag.getCompound("verdicts");
        for (String q : v.getAllKeys()) {
            ListTag list = v.getList(q, Tag.TAG_STRING);
            List<String> out = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                out.add(list.getString(i));
            }
            r.verdicts.put(q, out);
        }
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag c = new CompoundTag();
        counts.forEach((q, m) -> {
            CompoundTag one = new CompoundTag();
            m.forEach(one::putInt);
            c.put(q, one);
        });
        tag.put("counts", c);
        CompoundTag l = new CompoundTag();
        latest.forEach((q, m) -> {
            CompoundTag one = new CompoundTag();
            m.forEach((id, a) -> one.putString(id.toString(), a));
            l.put(q, one);
        });
        tag.put("latest", l);
        CompoundTag v = new CompoundTag();
        verdicts.forEach((q, list) -> {
            ListTag out = new ListTag();
            for (String s : list) {
                out.add(StringTag.valueOf(s));
            }
            v.put(q, out);
        });
        tag.put("verdicts", v);
        return tag;
    }

    public static AnswerRecord get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(AnswerRecord::load, AnswerRecord::new, NAME);
    }

    /** ひとつの戦いの答えを残す（{@code answers}：人 → 答え。{@code verdict}：その戦いの多数決）。 */
    public void record(String question, Map<UUID, String> answers, String verdict) {
        Map<String, Integer> c = counts.computeIfAbsent(question, k -> new LinkedHashMap<>());
        Map<UUID, String> l = latest.computeIfAbsent(question, k -> new LinkedHashMap<>());
        answers.forEach((id, a) -> {
            c.merge(a, 1, Integer::sum);
            l.put(id, a);
        });
        verdicts.computeIfAbsent(question, k -> new ArrayList<>()).add(verdict);
        setDirty();
    }

    public Map<String, Integer> counts(String question) {
        return Map.copyOf(counts.getOrDefault(question, Map.of()));
    }

    /** その人の、いちばん新しい答え（答えていなければ空）。 */
    public String answerOf(String question, UUID who) {
        Map<UUID, String> l = latest.get(question);
        return l == null ? "" : l.getOrDefault(who, "");
    }

    public List<String> verdicts(String question) {
        return List.copyOf(verdicts.getOrDefault(question, List.of()));
    }

    /** 管理者・自動テスト：記録を消す。 */
    public void clear() {
        counts.clear();
        latest.clear();
        verdicts.clear();
        setDirty();
    }
}
