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
        setDirty();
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
        return tag;
    }
}
