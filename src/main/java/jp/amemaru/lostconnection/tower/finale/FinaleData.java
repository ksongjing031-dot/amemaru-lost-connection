package jp.amemaru.lostconnection.tower.finale;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 最終決戦の記録（12月7日。20日目。サーバー全体。保存する）【補完】。Phase 0-B 9章の {@code SharedHpPool}（四つの環で与えたダメージを
 * 集める）と、{@code FinaleController} の段階を覚える。
 *
 * <ul>
 *   <li>段階（{@link FinaleService.Stage}）と、その始まり・終わり（ゲームの時間。tick）。出陣式の予告の終わり</li>
 *   <li>段階1「四つの環」：隊の数（1・2・4）・今の区切り（2隊なら前半・後半）・区切りの終わり。環ごとの受けもち（投影体の最大のHP）・
 *       削った量・越えた環・時間切れで閉じた環。人ごとの隊</li>
 *   <li>共有HP：全体（環の受けもちの合計 ÷ 環の割合）。段階2より先の削りは、次の組で足す</li>
 *   <li>決戦に加わった人（エンディングとスタッフロールで使う）</li>
 *   <li>12月14日：2回目からの決戦（{@link FinaleRematch}）か・加わった人・呼びかけた人。これまでの決戦に加わった人（称号とユニーク装備は
 *       一人一回）と、結びまで終えた回数は、決戦をはじめからにしても消さない</li>
 * </ul>
 */
public final class FinaleData extends SavedData {
    private static final String NAME = "amemaru_finale";

    String stage = FinaleService.Stage.IDLE.id();
    long stageStart;
    long stageEnd;
    long assemblyEnd;
    /** 出陣式の場面を流している（終わったら環へ転移する）。0 なら流していない。 */
    long openingEnd;
    int mode;
    int step;
    long stepEnd;
    /** 区切りの環がみな越えられて、次の区切りへ移るまでのひと息（0 ならなし）。 */
    long stepPause;
    double poolTotal;
    final Map<String, Double> quota = new LinkedHashMap<>();
    final Map<String, Double> dealt = new LinkedHashMap<>();
    final Set<String> cleared = new HashSet<>();
    final Set<String> withdrawn = new HashSet<>();
    final Map<UUID, Integer> teams = new LinkedHashMap<>();
    final Map<UUID, String> names = new HashMap<>();
    final Set<UUID> fighters = new HashSet<>();
    final Map<String, Integer> waves = new HashMap<>();
    // ---- 12月7日（その19の2）：段階2「白の侵攻」と、防衛隊・支援隊
    /** 段階2から：NULL（コアの間の体）を削った量（共有HPから減る）。 */
    double bodyDealt;
    /** 零化の波が削った、決戦のコネクション量の割合（0〜{@link FinaleService#EROSION_MAX}）。 */
    double erosion;
    /** 零化の波の数と、祈りが防いだ割合の合計（記録）。 */
    int zeroWaves;
    double guarded;
    /** 大結晶が砕けた（「大結晶の防衛」が破られた。本隊の加護が弱まる）。 */
    boolean crystalBroken;
    /** 防衛が終わった（守りきった・破られた）。 */
    boolean defenseDone;
    /** 結び直した数（全断絶のあと。段階4でも数える）。 */
    int rebinds;
    /** 控え（1環18人を超えた本隊の人。コアの間で待ち、空いた環へ入る）。 */
    final Set<UUID> reserves = new HashSet<>();
    /** 前線の補給（支援隊が補給結晶に入れた品。前線の補給箱から、ひとつずつ取り出す）。 */
    final List<ItemStack> supply = new ArrayList<>();
    /** 補給結晶に入れた数（人ごと）。 */
    final Map<UUID, Integer> supplied = new HashMap<>();
    /** 補給結晶を置いた所（決まりの所がふさがっていれば、そのそば。置いていなければ null）。片づけるときに使う。 */
    @Nullable
    BlockPos supplyCrystalAt;
    // ---- 12月7日（その19の2の2）：段階3「問いかけ」・段階4「最終断絶」・段階5「結び」
    /** 問いかけの答え（人ごと。0〜3。{@link FinaleQuestion#CHOICES}）。 */
    final Map<UUID, Integer> answers = new LinkedHashMap<>();
    /** 問いかけの自由記述（20字まで。NGワードは＊で伏せたもの）。 */
    final Map<UUID, String> answerTexts = new LinkedHashMap<>();
    /** 答えた人の名前（記録と、管理者の一覧）。 */
    final Map<UUID, String> answerNames = new HashMap<>();
    /** 管理者が隠した自由記述。 */
    final Set<UUID> hiddenTexts = new HashSet<>();
    /** 問いかけの段取り（{@link FinaleQuestion}）と、次へ進む時刻。 */
    int questionStep;
    long questionNext;
    /** NULL の返答に使った答え（一番多かった答え。まだなら -1）。 */
    int replyChoice = -1;
    /** 決戦の加護（0〜1。まだ決まっていなければ -1）と、その時の輝き段階・加護の星。 */
    double blessing = -1.0;
    int blessingStage;
    int blessingStars;
    /** 段階4：NULL の核が現れる、結び直しの数（段階4のはじめに決める）と、積み上がった数・最終断絶の波の数・次の波の時刻。 */
    int severThreshold;
    int severRebinds;
    int severPulses;
    long nextPulse;
    /** 段階5：結びの段取り（{@link FinaleSeverance}）・次へ進む時刻・合図の回数・段階5の始まり。 */
    int musubiStep;
    long musubiNext;
    int musubiAttempts;
    long musubiStart;
    /** 段階5：合図に合わせて結んだ人。 */
    final Set<UUID> musubiPressers = new LinkedHashSet<>();
    /**
     * 12月7日（その19の3）：エンディングの段取り（{@link EndingService}。−1 ＝ まだ・0 再起動・1 帰還・2 コネリアの場面・3 場面の終わりを待つ・
     * 4 終わった）と、次へ進む時刻。
     */
    /**
     * 12月7日（その19の3の4）：決戦の結び直しの絆（段階2と4）。人ごとの、結び直した相手（ちがう人）と回数。ユニーク「零の欠片」（偉業：
     * 「結び」の瞬間、一番多くの仲間と結び直しの絆を結んでいた人）に使う。届けられなかったら、次に入ったときに渡す人。
     */
    final Map<UUID, Set<UUID>> retiePartners = new LinkedHashMap<>();
    final Map<UUID, Integer> retieCounts = new HashMap<>();
    @Nullable
    UUID zeroPending;
    int endingStep = -1;
    long endingNext;
    /** 今の段取りが始まった時刻（再起動の灯台を、ひとつずつ灯すため）。 */
    long endingAt;
    // ---- 12月14日：2回目からの決戦（FinaleRematch）
    /** この決戦が、2回目からの決戦（ガルドに話して始めた。加わった人だけ）か。 */
    boolean rematch;
    /** 2回目からの決戦に加わった人（加わった順）。 */
    final Set<UUID> participants = new LinkedHashSet<>();
    /** 2回目からの決戦を呼びかけた人。 */
    @Nullable
    UUID starter;
    /** これまでの決戦（光が核を貫くまで終えた回）に加わった人。称号とユニーク装備は、ここにいない人だけ（一人一回）。{@link #reset} では消さない。 */
    final Set<UUID> veterans = new HashSet<>();
    /** 光が核を貫くまで終えた決戦の回数（{@link #reset} では消さない）。 */
    int runs;

    // ---- 段階3〜5（その19の2の2）

    /** 答えた人の数。 */
    public int answerCount() {
        return answers.size();
    }

    /** その人の答え（答えていなければ -1）。 */
    public int answerOf(UUID who) {
        return answers.getOrDefault(who, -1);
    }

    /** 答えごとの人数（{@link FinaleQuestion#CHOICES} の順）。 */
    public int[] answerCounts() {
        int[] counts = new int[FinaleQuestion.CHOICES];
        for (int a : answers.values()) {
            if (a >= 0 && a < counts.length) {
                counts[a]++;
            }
        }
        return counts;
    }

    /** その人の自由記述（なければ空）。 */
    public String answerText(UUID who) {
        return answerTexts.getOrDefault(who, "");
    }

    public boolean textHidden(UUID who) {
        return hiddenTexts.contains(who);
    }

    public int replyChoice() {
        return replyChoice;
    }

    /** 問いかけの段取り（{@link FinaleQuestion}）。 */
    public int questionStep() {
        return questionStep;
    }

    /** 決戦の加護（0〜1。まだ決まっていなければ -1）。 */
    public double blessing() {
        return blessing;
    }

    public int severThreshold() {
        return severThreshold;
    }

    public int severRebinds() {
        return severRebinds;
    }

    public int severPulses() {
        return severPulses;
    }

    public int musubiStep() {
        return musubiStep;
    }

    public int musubiAttempts() {
        return musubiAttempts;
    }

    public Set<UUID> musubiPressers() {
        return Set.copyOf(musubiPressers);
    }

    public static FinaleData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FinaleData::load, FinaleData::new, NAME);
    }

    public FinaleService.Stage stage() {
        return FinaleService.Stage.byId(stage);
    }

    void setStage(FinaleService.Stage next, long now, long end) {
        stage = next.id();
        stageStart = now;
        stageEnd = end;
        setDirty();
    }

    /** 共有HPのうち、もう削った量（環の投影体と、段階2からの NULL の体）。 */
    public double dealtTotal() {
        double sum = bodyDealt;
        for (double d : dealt.values()) {
            sum += d;
        }
        return sum;
    }

    /** 段階2から、NULL の体を削った量。 */
    public double bodyDealt() {
        return bodyDealt;
    }

    /** 零化の波が削った、決戦のコネクション量の割合。 */
    public double erosion() {
        return erosion;
    }

    public int zeroWaves() {
        return zeroWaves;
    }

    /** 大結晶が砕けたか（本隊の加護が弱まる）。 */
    public boolean crystalBroken() {
        return crystalBroken;
    }

    public boolean defenseDone() {
        return defenseDone;
    }

    public int rebinds() {
        return rebinds;
    }

    public Set<UUID> reserves() {
        return Set.copyOf(reserves);
    }

    /** 前線の補給の残り（品の数の合計）。 */
    public int supplyCount() {
        int n = 0;
        for (ItemStack stack : supply) {
            n += stack.getCount();
        }
        return n;
    }

    public int supplied(UUID who) {
        return supplied.getOrDefault(who, 0);
    }

    /** 補給結晶に入れた人の数。 */
    public int suppliers() {
        return supplied.size();
    }

    /** 共有HPの残りの割合（0〜1。決戦の前は 1）。 */
    public double poolRatio() {
        if (poolTotal <= 0.0) {
            return 1.0;
        }
        return Math.max(0.0, Math.min(1.0, (poolTotal - dealtTotal()) / poolTotal));
    }

    /** 共有HPの全体（決戦の前は 0）。 */
    public double poolTotal() {
        return poolTotal;
    }

    /** 隊の数（1・2・4。決戦の前は 0）。 */
    public int mode() {
        return mode;
    }

    /** 今の区切り（0から）。 */
    public int step() {
        return step;
    }

    /** 区切りの環がみな越えられて、次へ移るまでのひと息の終わり（0 ならなし）。 */
    public long stepPause() {
        return stepPause;
    }

    /** 越えた環の数。 */
    public int clearedCount() {
        return cleared.size();
    }

    public int teamOf(UUID who) {
        return teams.getOrDefault(who, -1);
    }

    public Set<UUID> fighters() {
        return Set.copyOf(fighters);
    }

    public boolean cleared(String ring) {
        return cleared.contains(ring);
    }

    public boolean withdrawn(String ring) {
        return withdrawn.contains(ring);
    }

    public double quota(String ring) {
        return quota.getOrDefault(ring, 0.0);
    }

    public double dealt(String ring) {
        return dealt.getOrDefault(ring, 0.0);
    }

    /** 決戦を、はじめからにする（段階・環・隊・共有HP）。加わった人の記録も消す。 */
    void reset() {
        // 12月14日：光が核を貫いたあとの決戦なら、加わった人を「これまでの決戦に加わった人」に残す（この更新の前に終わった決戦の分も。
        // 称号「中枢に至りし者」の届けもれをなくし、次の決戦では称号とユニーク装備を出さない）
        if (endingStep >= 0) {
            veterans.addAll(fighters);
            veterans.addAll(answers.keySet());
        }
        stage = FinaleService.Stage.IDLE.id();
        stageStart = 0L;
        stageEnd = 0L;
        assemblyEnd = 0L;
        openingEnd = 0L;
        mode = 0;
        step = 0;
        stepEnd = 0L;
        stepPause = 0L;
        poolTotal = 0.0;
        quota.clear();
        dealt.clear();
        cleared.clear();
        withdrawn.clear();
        teams.clear();
        names.clear();
        fighters.clear();
        waves.clear();
        bodyDealt = 0.0;
        erosion = 0.0;
        zeroWaves = 0;
        guarded = 0.0;
        crystalBroken = false;
        defenseDone = false;
        rebinds = 0;
        reserves.clear();
        supply.clear();
        supplied.clear();
        supplyCrystalAt = null;
        answers.clear();
        answerTexts.clear();
        answerNames.clear();
        hiddenTexts.clear();
        questionStep = 0;
        questionNext = 0L;
        replyChoice = -1;
        blessing = -1.0;
        blessingStage = 0;
        blessingStars = 0;
        severThreshold = 0;
        severRebinds = 0;
        severPulses = 0;
        nextPulse = 0L;
        musubiStep = 0;
        musubiNext = 0L;
        musubiAttempts = 0;
        musubiStart = 0L;
        musubiPressers.clear();
        endingStep = -1;
        endingNext = 0L;
        endingAt = 0L;
        retiePartners.clear();
        retieCounts.clear();
        // 12月14日：2回目からの決戦の様子（これまでの決戦に加わった人と回数は残す）
        rematch = false;
        participants.clear();
        starter = null;
        setDirty();
    }

    /** エンディングの段取り（−1 ＝ まだ。{@link EndingService}）。 */
    public int endingStep() {
        return endingStep;
    }

    /** 2回目からの決戦か（12月14日。{@link FinaleRematch}）。 */
    public boolean rematch() {
        return rematch;
    }

    /** 2回目からの決戦に加わった人。 */
    public Set<UUID> participants() {
        return Set.copyOf(participants);
    }

    @Nullable
    public UUID starter() {
        return starter;
    }

    /** これまでの決戦に加わった人か（称号とユニーク装備は、一人一回）。 */
    public boolean veteran(UUID who) {
        return veterans.contains(who);
    }

    /** 光が核を貫くまで終えた決戦の回数。 */
    public int runs() {
        return runs;
    }

    public static FinaleData load(CompoundTag tag) {
        FinaleData data = new FinaleData();
        data.stage = tag.getString("Stage").isEmpty() ? FinaleService.Stage.IDLE.id() : tag.getString("Stage");
        data.stageStart = tag.getLong("StageStart");
        data.stageEnd = tag.getLong("StageEnd");
        data.assemblyEnd = tag.getLong("AssemblyEnd");
        data.openingEnd = tag.getLong("OpeningEnd");
        data.mode = tag.getInt("Mode");
        data.step = tag.getInt("Step");
        data.stepEnd = tag.getLong("StepEnd");
        data.stepPause = tag.getLong("StepPause");
        data.poolTotal = tag.getDouble("PoolTotal");
        CompoundTag rings = tag.getCompound("Rings");
        for (String id : rings.getAllKeys()) {
            CompoundTag r = rings.getCompound(id);
            data.quota.put(id, r.getDouble("Quota"));
            data.dealt.put(id, r.getDouble("Dealt"));
            if (r.getBoolean("Cleared")) {
                data.cleared.add(id);
            }
            if (r.getBoolean("Withdrawn")) {
                data.withdrawn.add(id);
            }
            data.waves.put(id, r.getInt("Waves"));
        }
        for (Tag t : tag.getList("Teams", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            UUID id = c.getUUID("Id");
            data.teams.put(id, c.getInt("Team"));
            if (c.contains("Name")) {
                data.names.put(id, c.getString("Name"));
            }
        }
        for (Tag t : tag.getList("Fighters", Tag.TAG_STRING)) {
            try {
                data.fighters.add(UUID.fromString(t.getAsString()));
            } catch (IllegalArgumentException ignored) {
                // 壊れた記録は飛ばす
            }
        }
        data.bodyDealt = tag.getDouble("BodyDealt");
        data.erosion = tag.getDouble("Erosion");
        data.zeroWaves = tag.getInt("ZeroWaves");
        data.guarded = tag.getDouble("Guarded");
        data.crystalBroken = tag.getBoolean("CrystalBroken");
        data.defenseDone = tag.getBoolean("DefenseDone");
        data.rebinds = tag.getInt("Rebinds");
        for (Tag t : tag.getList("Reserves", Tag.TAG_STRING)) {
            try {
                data.reserves.add(UUID.fromString(t.getAsString()));
            } catch (IllegalArgumentException ignored) {
                // 壊れた記録は飛ばす
            }
        }
        for (Tag t : tag.getList("Supply", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.of((CompoundTag) t);
            if (!stack.isEmpty()) {
                data.supply.add(stack);
            }
        }
        if (tag.contains("SupplyCrystalAt", Tag.TAG_LONG)) {
            data.supplyCrystalAt = BlockPos.of(tag.getLong("SupplyCrystalAt"));
        }
        for (Tag t : tag.getList("Supplied", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            data.supplied.put(c.getUUID("Id"), c.getInt("Count"));
        }
        // 段階3〜5（その19の2の2）
        for (Tag t : tag.getList("Answers", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            UUID id = c.getUUID("Id");
            data.answers.put(id, c.getInt("Choice"));
            if (!c.getString("Text").isEmpty()) {
                data.answerTexts.put(id, c.getString("Text"));
            }
            data.answerNames.put(id, c.getString("Name"));
            if (c.getBoolean("Hidden")) {
                data.hiddenTexts.add(id);
            }
        }
        data.questionStep = tag.getInt("QuestionStep");
        data.questionNext = tag.getLong("QuestionNext");
        data.replyChoice = tag.contains("ReplyChoice") ? tag.getInt("ReplyChoice") : -1;
        data.blessing = tag.contains("Blessing") ? tag.getDouble("Blessing") : -1.0;
        data.blessingStage = tag.getInt("BlessingStage");
        data.blessingStars = tag.getInt("BlessingStars");
        data.severThreshold = tag.getInt("SeverThreshold");
        data.severRebinds = tag.getInt("SeverRebinds");
        data.severPulses = tag.getInt("SeverPulses");
        data.nextPulse = tag.getLong("NextPulse");
        data.musubiStep = tag.getInt("MusubiStep");
        data.musubiNext = tag.getLong("MusubiNext");
        data.musubiAttempts = tag.getInt("MusubiAttempts");
        data.musubiStart = tag.getLong("MusubiStart");
        for (Tag t : tag.getList("MusubiPressers", Tag.TAG_STRING)) {
            try {
                data.musubiPressers.add(UUID.fromString(t.getAsString()));
            } catch (IllegalArgumentException ignored) {
                // 壊れた記録は飛ばす
            }
        }
        data.endingStep = tag.contains("EndingStep") ? tag.getInt("EndingStep") : -1;
        data.endingNext = tag.getLong("EndingNext");
        data.endingAt = tag.getLong("EndingAt");
        CompoundTag partners = tag.getCompound("RetiePartners");
        for (String key : partners.getAllKeys()) {
            try {
                Set<UUID> set = new LinkedHashSet<>();
                for (Tag t : partners.getList(key, Tag.TAG_STRING)) {
                    set.add(UUID.fromString(t.getAsString()));
                }
                data.retiePartners.put(UUID.fromString(key), set);
            } catch (IllegalArgumentException ignored) {
                // 壊れた記録は飛ばす
            }
        }
        CompoundTag counts = tag.getCompound("RetieCounts");
        for (String key : counts.getAllKeys()) {
            try {
                data.retieCounts.put(UUID.fromString(key), counts.getInt(key));
            } catch (IllegalArgumentException ignored) {
                // 壊れた記録は飛ばす
            }
        }
        if (tag.hasUUID("ZeroPending")) {
            data.zeroPending = tag.getUUID("ZeroPending");
        }
        // 12月14日：2回目からの決戦
        data.rematch = tag.getBoolean("Rematch");
        readIds(tag.getList("Participants", Tag.TAG_STRING), data.participants);
        if (tag.hasUUID("Starter")) {
            data.starter = tag.getUUID("Starter");
        }
        readIds(tag.getList("Veterans", Tag.TAG_STRING), data.veterans);
        data.runs = tag.getInt("Runs");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("Stage", stage);
        tag.putLong("StageStart", stageStart);
        tag.putLong("StageEnd", stageEnd);
        tag.putLong("AssemblyEnd", assemblyEnd);
        tag.putLong("OpeningEnd", openingEnd);
        tag.putInt("Mode", mode);
        tag.putInt("Step", step);
        tag.putLong("StepEnd", stepEnd);
        tag.putLong("StepPause", stepPause);
        tag.putDouble("PoolTotal", poolTotal);
        CompoundTag rings = new CompoundTag();
        for (String id : quota.keySet()) {
            CompoundTag r = new CompoundTag();
            r.putDouble("Quota", quota.getOrDefault(id, 0.0));
            r.putDouble("Dealt", dealt.getOrDefault(id, 0.0));
            r.putBoolean("Cleared", cleared.contains(id));
            r.putBoolean("Withdrawn", withdrawn.contains(id));
            r.putInt("Waves", waves.getOrDefault(id, 0));
            rings.put(id, r);
        }
        tag.put("Rings", rings);
        ListTag teamList = new ListTag();
        for (Map.Entry<UUID, Integer> e : teams.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", e.getKey());
            c.putInt("Team", e.getValue());
            String name = names.get(e.getKey());
            if (name != null) {
                c.putString("Name", name);
            }
            teamList.add(c);
        }
        tag.put("Teams", teamList);
        ListTag fighterList = new ListTag();
        for (UUID id : fighters) {
            fighterList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("Fighters", fighterList);
        tag.putDouble("BodyDealt", bodyDealt);
        tag.putDouble("Erosion", erosion);
        tag.putInt("ZeroWaves", zeroWaves);
        tag.putDouble("Guarded", guarded);
        tag.putBoolean("CrystalBroken", crystalBroken);
        tag.putBoolean("DefenseDone", defenseDone);
        tag.putInt("Rebinds", rebinds);
        ListTag reserveList = new ListTag();
        for (UUID id : reserves) {
            reserveList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("Reserves", reserveList);
        ListTag supplyList = new ListTag();
        for (ItemStack stack : supply) {
            supplyList.add(stack.save(new CompoundTag()));
        }
        tag.put("Supply", supplyList);
        if (supplyCrystalAt != null) {
            tag.putLong("SupplyCrystalAt", supplyCrystalAt.asLong());
        }
        ListTag suppliedList = new ListTag();
        for (Map.Entry<UUID, Integer> e : supplied.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", e.getKey());
            c.putInt("Count", e.getValue());
            suppliedList.add(c);
        }
        tag.put("Supplied", suppliedList);
        // 段階3〜5（その19の2の2）
        ListTag answerList = new ListTag();
        for (Map.Entry<UUID, Integer> e : answers.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", e.getKey());
            c.putInt("Choice", e.getValue());
            c.putString("Text", answerTexts.getOrDefault(e.getKey(), ""));
            c.putString("Name", answerNames.getOrDefault(e.getKey(), ""));
            c.putBoolean("Hidden", hiddenTexts.contains(e.getKey()));
            answerList.add(c);
        }
        tag.put("Answers", answerList);
        tag.putInt("QuestionStep", questionStep);
        tag.putLong("QuestionNext", questionNext);
        tag.putInt("ReplyChoice", replyChoice);
        tag.putDouble("Blessing", blessing);
        tag.putInt("BlessingStage", blessingStage);
        tag.putInt("BlessingStars", blessingStars);
        tag.putInt("SeverThreshold", severThreshold);
        tag.putInt("SeverRebinds", severRebinds);
        tag.putInt("SeverPulses", severPulses);
        tag.putLong("NextPulse", nextPulse);
        tag.putInt("MusubiStep", musubiStep);
        tag.putLong("MusubiNext", musubiNext);
        tag.putInt("MusubiAttempts", musubiAttempts);
        tag.putLong("MusubiStart", musubiStart);
        ListTag pressers = new ListTag();
        for (UUID id : musubiPressers) {
            pressers.add(StringTag.valueOf(id.toString()));
        }
        tag.put("MusubiPressers", pressers);
        tag.putInt("EndingStep", endingStep);
        tag.putLong("EndingNext", endingNext);
        tag.putLong("EndingAt", endingAt);
        CompoundTag partners = new CompoundTag();
        retiePartners.forEach((who, set) -> {
            ListTag list = new ListTag();
            for (UUID id : set) {
                list.add(StringTag.valueOf(id.toString()));
            }
            partners.put(who.toString(), list);
        });
        tag.put("RetiePartners", partners);
        CompoundTag counts = new CompoundTag();
        retieCounts.forEach((who, n) -> counts.putInt(who.toString(), n));
        tag.put("RetieCounts", counts);
        if (zeroPending != null) {
            tag.putUUID("ZeroPending", zeroPending);
        }
        // 12月14日：2回目からの決戦
        tag.putBoolean("Rematch", rematch);
        tag.put("Participants", writeIds(participants));
        if (starter != null) {
            tag.putUUID("Starter", starter);
        }
        tag.put("Veterans", writeIds(veterans));
        tag.putInt("Runs", runs);
        return tag;
    }

    private static void readIds(ListTag list, Set<UUID> into) {
        for (Tag t : list) {
            try {
                into.add(UUID.fromString(t.getAsString()));
            } catch (IllegalArgumentException ignored) {
                // 壊れた記録は飛ばす
            }
        }
    }

    private static ListTag writeIds(Set<UUID> ids) {
        ListTag list = new ListTag();
        for (UUID id : ids) {
            list.add(StringTag.valueOf(id.toString()));
        }
        return list;
    }
}
