package jp.amemaru.lostconnection.progression;

import jp.amemaru.lostconnection.player.GrowthRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

/**
 * サーバー全体の進行（Phase 0-B 4.2 {@code ProgressionData}）。ワールドの data フォルダの {@code amemaru_progression.dat} に保存する。
 *
 * <p>持つもの：</p>
 * <ul>
 *   <li>進行日（Phase 2）。管理者が {@code /amemaru admin day next} などで進める（日付では進まない。Phase 0-B 10章）。</li>
 *   <li>章（Phase 3）。進行日から決まる（第1章1〜5日、第2章6〜10日、第3章11〜15日、第4章16〜20日。Phase 0-A 11章）。
 *       章ごとにレベルの上限と生産の熟練度の上限が開く。日と章の対応は {@code growth/default.json} の {@code chapters}。</li>
 *   <li>プレイヤーごとの今のレベル（Phase 3）。経験値の追いつき補正（サーバーのレベルの中央値より低い人は経験値が増える。
 *       Phase 0-A 19章）の中央値を出すために使う。ログアウト中の人も数に入る。</li>
 *   <li>Phase 5：解放済みの階層、予告中の解放とイベント（予告とカウントダウン）、各階の初撃破（日時とメンバー）、
 *       「結晶の加護」の段（ボスへの与ダメージ +5% ずつ、最大 +20%。Phase 0-A 11章）。</li>
 * </ul>
 */
public final class ProgressionData extends SavedData {
    private static final String NAME = "amemaru_progression";
    /** 進行日の上限（イベントは20日間だが、延長に備えて余裕を持たせる）。 */
    public static final int MAX_DAY = 365;
    /** 結晶の加護の段の上限（+5% × 4 = +20%）。 */
    public static final int MAX_BLESSING = 4;

    private int day = 1;
    private final Map<UUID, Integer> levels = new HashMap<>();
    /** 中央値の計算結果（レベルが変わるまで使い回す）。負の値は「まだ計算していない」。 */
    private int cachedMedian = -1;

    // ---- Phase 5
    /** 解放の初期化（進行日の予定に合わせて、今の日までの階を開く）を済ませたか。 */
    private boolean floorsInitialized;
    private final TreeSet<Integer> unlockedFloors = new TreeSet<>();
    private final List<Scheduled> scheduled = new ArrayList<>();
    private final TreeMap<Integer, FirstKill> firstKills = new TreeMap<>();
    private final TreeMap<Integer, Integer> blessings = new TreeMap<>();
    private int nextScheduleId = 1;
    // 12月7日（その19の3の7）：進行の仕上げ（Phase 0-B 4章「エピローグ中か」・設定「イベント期間」「加護の自動強化」「時刻を決めた自動解放」）
    /** エピローグ中か（エンディングのあと・管理者の epilogue start）。 */
    private boolean epilogue;
    /** エピローグに入った時（ミリ秒。0 なら入っていない）。 */
    private long epilogueSince;
    /** イベント期間の始まりと終わり（ミリ秒。0 なら決まっていない。終わりは、始まりから決まった日数か、エピローグを終えた時）。 */
    private long eventStart;
    private long eventEnd;
    /** イベント期間が終わったか（管理者の epilogue end）。 */
    private boolean eventEnded;
    /** 決まった時刻に進行日を自動で進めた、最後の日付（yyyyMMdd）。 */
    private int autoDayStamp;
    /** 階が開いた進行日（加護の自動強化で使う）。 */
    private final TreeMap<Integer, Integer> unlockDays = new TreeMap<>();

    /** 予告をつけた操作の種類。 */
    public enum ScheduleKind {
        /** 階を開く（value が階）。 */
        UNLOCK_FLOOR,
        /** 進行日を進める（value が次の日）。 */
        DAY,
        /** 知らせだけ（カウントダウンの後に、全員に知らせる）。 */
        ANNOUNCE
    }

    /** 予告をつけた操作。{@code atMillis} は実際の時刻（サーバーが止まっても数え続ける）。 */
    public record Scheduled(int id, ScheduleKind kind, int value, String text, long atMillis) {
    }

    /** 階の初撃破（日時・その時の進行日・パーティのメンバーの名前）。 */
    public record FirstKill(long millis, int day, List<String> members) {
    }

    public ProgressionData() {
    }

    public static ProgressionData load(CompoundTag tag) {
        ProgressionData data = new ProgressionData();
        data.day = Math.max(1, Math.min(MAX_DAY, tag.contains("day") ? tag.getInt("day") : 1));
        ListTag list = tag.getList("levels", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (entry.hasUUID("id")) {
                data.levels.put(entry.getUUID("id"), Math.max(1, entry.getInt("level")));
            }
        }
        // 版2 → 版3：階層の解放・予告・初撃破・加護が増えた。版2のデータには無いので、起動したときに今の日までの階を開く
        data.floorsInitialized = tag.getBoolean("floorsInitialized");
        for (Tag t : tag.getList("floors", Tag.TAG_INT)) {
            data.unlockedFloors.add(((IntTag) t).getAsInt());
        }
        ListTag sched = tag.getList("scheduled", Tag.TAG_COMPOUND);
        for (int i = 0; i < sched.size(); i++) {
            CompoundTag one = sched.getCompound(i);
            ScheduleKind kind;
            try {
                kind = ScheduleKind.valueOf(one.getString("kind"));
            } catch (IllegalArgumentException e) {
                continue;
            }
            data.scheduled.add(new Scheduled(one.getInt("id"), kind, one.getInt("value"), one.getString("text"), one.getLong("at")));
        }
        data.nextScheduleId = Math.max(1, tag.getInt("nextScheduleId"));
        CompoundTag kills = tag.getCompound("firstKills");
        for (String key : kills.getAllKeys()) {
            try {
                CompoundTag one = kills.getCompound(key);
                List<String> members = new ArrayList<>();
                for (Tag t : one.getList("members", Tag.TAG_STRING)) {
                    members.add(t.getAsString());
                }
                data.firstKills.put(Integer.parseInt(key), new FirstKill(one.getLong("millis"), one.getInt("day"), List.copyOf(members)));
            } catch (NumberFormatException ignored) {
                // 読めない記録は飛ばす
            }
        }
        CompoundTag bless = tag.getCompound("blessings");
        for (String key : bless.getAllKeys()) {
            try {
                data.blessings.put(Integer.parseInt(key), Math.max(0, Math.min(MAX_BLESSING, bless.getInt(key))));
            } catch (NumberFormatException ignored) {
                // 読めない記録は飛ばす
            }
        }
        data.epilogue = tag.getBoolean("epilogue");
        data.epilogueSince = tag.getLong("epilogueSince");
        data.eventStart = tag.getLong("eventStart");
        data.eventEnd = tag.getLong("eventEnd");
        data.eventEnded = tag.getBoolean("eventEnded");
        data.autoDayStamp = tag.getInt("autoDayStamp");
        CompoundTag opened = tag.getCompound("unlockDays");
        for (String key : opened.getAllKeys()) {
            try {
                data.unlockDays.put(Integer.parseInt(key), opened.getInt(key));
            } catch (NumberFormatException ignored) {
                // 読めない記録は飛ばす
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("version", 3);
        tag.putInt("day", day);
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Integer> entry : levels.entrySet()) {
            CompoundTag one = new CompoundTag();
            one.putUUID("id", entry.getKey());
            one.putInt("level", entry.getValue());
            list.add(one);
        }
        tag.put("levels", list);
        tag.putBoolean("floorsInitialized", floorsInitialized);
        ListTag floors = new ListTag();
        for (int floor : unlockedFloors) {
            floors.add(IntTag.valueOf(floor));
        }
        tag.put("floors", floors);
        ListTag sched = new ListTag();
        for (Scheduled s : scheduled) {
            CompoundTag one = new CompoundTag();
            one.putInt("id", s.id());
            one.putString("kind", s.kind().name());
            one.putInt("value", s.value());
            one.putString("text", s.text());
            one.putLong("at", s.atMillis());
            sched.add(one);
        }
        tag.put("scheduled", sched);
        tag.putInt("nextScheduleId", nextScheduleId);
        CompoundTag kills = new CompoundTag();
        for (Map.Entry<Integer, FirstKill> entry : firstKills.entrySet()) {
            CompoundTag one = new CompoundTag();
            one.putLong("millis", entry.getValue().millis());
            one.putInt("day", entry.getValue().day());
            ListTag members = new ListTag();
            for (String name : entry.getValue().members()) {
                members.add(StringTag.valueOf(name));
            }
            one.put("members", members);
            kills.put(Integer.toString(entry.getKey()), one);
        }
        tag.put("firstKills", kills);
        CompoundTag bless = new CompoundTag();
        for (Map.Entry<Integer, Integer> entry : blessings.entrySet()) {
            bless.putInt(Integer.toString(entry.getKey()), entry.getValue());
        }
        tag.put("blessings", bless);
        tag.putBoolean("epilogue", epilogue);
        tag.putLong("epilogueSince", epilogueSince);
        tag.putLong("eventStart", eventStart);
        tag.putLong("eventEnd", eventEnd);
        tag.putBoolean("eventEnded", eventEnded);
        tag.putInt("autoDayStamp", autoDayStamp);
        CompoundTag opened = new CompoundTag();
        unlockDays.forEach((floor, d) -> opened.putInt(Integer.toString(floor), d));
        tag.put("unlockDays", opened);
        return tag;
    }

    // ---------------------------------------------------------------- 12月7日（その19の3の7）：エピローグ・イベント期間・自動の進行

    public boolean epilogue() {
        return epilogue;
    }

    public long epilogueSince() {
        return epilogueSince;
    }

    public void setEpilogue(boolean value, long millis) {
        if (epilogue != value) {
            epilogue = value;
            epilogueSince = value ? millis : epilogueSince;
            setDirty();
        }
    }

    public long eventStart() {
        return eventStart;
    }

    public long eventEnd() {
        return eventEnd;
    }

    public boolean eventEnded() {
        return eventEnded;
    }

    /** イベント期間を決める（始まり・終わり。0 は決めない）。 */
    public void setEventPeriod(long start, long end) {
        eventStart = start;
        eventEnd = end;
        setDirty();
    }

    public void setEventEnded(boolean value) {
        if (eventEnded != value) {
            eventEnded = value;
            setDirty();
        }
    }

    public int autoDayStamp() {
        return autoDayStamp;
    }

    public void setAutoDayStamp(int value) {
        if (autoDayStamp != value) {
            autoDayStamp = value;
            setDirty();
        }
    }

    /** 階が開いた進行日（覚えていなければ 0）。 */
    public int unlockDay(int floor) {
        return unlockDays.getOrDefault(floor, 0);
    }

    /** 階が開いた進行日を決める（テスト・管理者の直し）。0 で忘れる。 */
    public void setUnlockDay(int floor, int day) {
        if (day <= 0) {
            unlockDays.remove(floor);
        } else {
            unlockDays.put(floor, day);
        }
        setDirty();
    }

    /**
     * 12月7日（その19の3の7）：管理者のリセット（{@code reset progress}）。進行日を1日目に戻し、開いた階・予告・初撃破・加護・エピローグ・
     * イベント期間・自動の進行の記録を消して、1日目の予定の階だけを開き直す。プレイヤーのレベル（経験値の追いつき補正用）は残す。
     */
    public void resetProgress(java.util.Collection<Integer> firstDayFloors) {
        day = 1;
        unlockedFloors.clear();
        unlockDays.clear();
        scheduled.clear();
        firstKills.clear();
        blessings.clear();
        epilogue = false;
        epilogueSince = 0L;
        eventStart = 0L;
        eventEnd = 0L;
        eventEnded = false;
        autoDayStamp = 0;
        for (int floor : firstDayFloors) {
            unlockedFloors.add(floor);
            unlockDays.put(floor, 1);
        }
        floorsInitialized = true;
        setDirty();
    }

    /** イベント期間を消す（{@code reset period}。次に進行日が決まった時から、また数える）。 */
    public void clearEventPeriod() {
        eventStart = 0L;
        eventEnd = 0L;
        eventEnded = false;
        setDirty();
    }

    /** サーバーの進行のデータ（オーバーワールドに置く）。 */
    public static ProgressionData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(ProgressionData::load, ProgressionData::new, NAME);
    }

    // ---------------------------------------------------------------- 進行日と章

    /** 今の進行日（1から）。 */
    public int day() {
        return day;
    }

    public void setDay(int value) {
        int next = Math.max(1, Math.min(MAX_DAY, value));
        if (next != day) {
            day = next;
            setDirty();
        }
    }

    /** 今の章（1から。進行日から決まる）。 */
    public int chapter() {
        return GrowthRules.current().chapterForDay(day);
    }

    /** サーバーの今の進行日。 */
    public static int currentDay(MinecraftServer server) {
        return get(server).day();
    }

    /** サーバーの今の章。 */
    public static int currentChapter(MinecraftServer server) {
        return get(server).chapter();
    }

    /**
     * サーバーの今のレベルの上限。章の上限と、12月24日（ご回答「日ごとの上限にする」）からは進行日ごとの上限（その日に開く階の
     * おすすめのレベルの上限。{@code growth} の {@code day_caps}）の、低い方。エピローグの間は章の上限（Lv100）まで【補完】。
     */
    public static int currentLevelCap(MinecraftServer server) {
        ProgressionData data = get(server);
        jp.amemaru.lostconnection.player.GrowthDef growth = GrowthRules.current();
        int cap = growth.levelCap(data.chapter());
        return data.epilogue() ? cap : Math.min(cap, growth.dayCap(data.day()));
    }

    // ---------------------------------------------------------------- 階層の解放（Phase 5）

    public boolean floorsInitialized() {
        return floorsInitialized;
    }

    public void markFloorsInitialized() {
        if (!floorsInitialized) {
            floorsInitialized = true;
            setDirty();
        }
    }

    public boolean isUnlocked(int floor) {
        return unlockedFloors.contains(floor);
    }

    /** 開く。もう開いていれば false。 */
    public boolean unlock(int floor) {
        boolean added = unlockedFloors.add(floor);
        if (added) {
            unlockDays.put(floor, day);
            setDirty();
        }
        return added;
    }

    /** 閉じる。開いていなければ false。 */
    public boolean lock(int floor) {
        boolean removed = unlockedFloors.remove(floor);
        if (removed) {
            setDirty();
        }
        return removed;
    }

    public Set<Integer> unlockedFloors() {
        return Collections.unmodifiableSet(unlockedFloors);
    }

    // ---------------------------------------------------------------- 予告（Phase 5）

    public Scheduled schedule(ScheduleKind kind, int value, String text, long atMillis) {
        Scheduled s = new Scheduled(nextScheduleId++, kind, value, text, atMillis);
        scheduled.add(s);
        scheduled.sort((a, b) -> Long.compare(a.atMillis(), b.atMillis()));
        setDirty();
        return s;
    }

    public List<Scheduled> scheduled() {
        return Collections.unmodifiableList(scheduled);
    }

    /** 予告を取り消す（なければ false）。 */
    public boolean cancel(int id) {
        boolean removed = scheduled.removeIf(s -> s.id() == id);
        if (removed) {
            setDirty();
        }
        return removed;
    }

    /** 時刻になった予告を取り出す（取り出した分は消える）。 */
    public List<Scheduled> takeDue(long nowMillis) {
        List<Scheduled> due = new ArrayList<>();
        scheduled.removeIf(s -> {
            if (s.atMillis() <= nowMillis) {
                due.add(s);
                return true;
            }
            return false;
        });
        if (!due.isEmpty()) {
            setDirty();
        }
        return due;
    }

    /** 予告中の、いちばん早い階の解放（なければ null）。 */
    @Nullable
    public Scheduled nextFloorUnlock() {
        for (Scheduled s : scheduled) {
            if (s.kind() == ScheduleKind.UNLOCK_FLOOR) {
                return s;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- 初撃破（Phase 5）

    @Nullable
    public FirstKill firstKill(int floor) {
        return firstKills.get(floor);
    }

    /** 初撃破を記録する（もう記録があれば false）。 */
    public boolean recordFirstKill(int floor, long millis, List<String> members) {
        if (firstKills.containsKey(floor)) {
            return false;
        }
        firstKills.put(floor, new FirstKill(millis, day, List.copyOf(members)));
        setDirty();
        return true;
    }

    /** 初撃破の記録を消す（管理者が確かめ直すとき）。 */
    public boolean clearFirstKill(int floor) {
        boolean removed = firstKills.remove(floor) != null;
        if (removed) {
            setDirty();
        }
        return removed;
    }

    // ---------------------------------------------------------------- 結晶の加護（Phase 5）

    public int blessing(int floor) {
        return blessings.getOrDefault(floor, 0);
    }

    public void setBlessing(int floor, int steps) {
        int value = Math.max(0, Math.min(MAX_BLESSING, steps));
        Integer old = value == 0 ? blessings.remove(floor) : blessings.put(floor, value);
        if (old == null || old != value) {
            setDirty();
        }
    }

    // ---------------------------------------------------------------- レベルの中央値

    /** プレイヤーの今のレベルを記録する（ログイン時とレベルが変わったとき）。 */
    public void recordLevel(UUID player, int level) {
        Integer old = levels.put(player, Math.max(1, level));
        if (old == null || old != level) {
            cachedMedian = -1;
            setDirty();
        }
    }

    /** 記録したプレイヤーのレベルの中央値（記録がなければ1）。人数が偶数のときは、真ん中の2人の低い方。 */
    public int medianLevel() {
        if (cachedMedian >= 0) {
            return cachedMedian;
        }
        if (levels.isEmpty()) {
            return 1;
        }
        List<Integer> sorted = new ArrayList<>(levels.values());
        Collections.sort(sorted);
        cachedMedian = sorted.get((sorted.size() - 1) / 2);
        return cachedMedian;
    }

    /** 記録しているプレイヤーの数。 */
    public int recordedPlayers() {
        return levels.size();
    }
}
