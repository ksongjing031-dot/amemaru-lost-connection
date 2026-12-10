package jp.amemaru.lostconnection.raid;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import jp.amemaru.lostconnection.story.DialogueDef;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 街の襲撃（データパックの {@code events/<名前>.json}、{@code "type": "amemaru:town_raid"}。Phase 0-A 15章「街の襲撃イベント」・
 * Phase 0-B 6章「events/：襲撃・祭り・最終決戦の段階」）。数・名前・台詞は【補完】。
 *
 * <ul>
 *   <li>{@code order}・{@code day}：何回目の襲撃か・物語の日（9・14・18日目の夜）。{@code minutes}：守る時間（0-A「15分間」）。
 *       {@code countdown_seconds}：予告から始まるまで</li>
 *   <li>{@code crystal.durability}：大結晶の耐久（輝き段階5で+20%、9で+40%。{@code ConnectionService#barrierBonusPercent}）</li>
 *   <li>{@code pillar}：結界の柱の耐久・折れた柱が立ち直る耐久・しゃがんで直す速さ（1人・1秒）と届く距離・2人目からの上乗せと
 *       上限・折れた柱1本が大結晶を削る速さ・直している人が受けるダメージの倍率</li>
 *   <li>{@code lamp}：はじめに消える灯の割合・ともすのにかかる秒・届く距離・灯った灯が入り込みを抑える距離と、1つあたりの抑え・
 *       消えない場所（中央広場など）</li>
 *   <li>{@code supply}：前線の箱のはじめの数と上限・荷1つで入る数・1つで戻るHPとMPの割合・同じ人が受け取れる間（秒）</li>
 *   <li>{@code frays}：消えた灯からの入り込み（間の秒・一度に入り込む灯の数・敵の組）</li>
 *   <li>{@code scaling}：人数と輝き段階での、敵の数と強さの倍率。{@code cap}：同時にいる敵の上限</li>
 *   <li>{@code waves}：外の軍勢の波（始まってからの秒・消える灯の数・灯消しの数・敵・頭）</li>
 *   <li>{@code rewards}：記念品・役割ごとの上位の人数と、上位に入るのに要る量・参加に数える秒・頭を倒したときに戻る大結晶の割合</li>
 *   <li>{@code lines}：そのときどきの、街の人の一言（{@code npc} と {@code text}）。{@code flags}：終わったときの物語の印</li>
 *   <li>{@code finale}（12月7日。20日目の最終決戦の「大結晶の防衛」だけ）：最終決戦（{@code tower.finale.FinaleService}）が始めて
 *       終える。白の侵攻の波（{@code invasion}：間の秒と波）・零化の波が大結晶と決戦のコネクション量を削る量（{@code zero_wave}）・
 *       教会の祈り（{@code prayer}：祈る所の箱〈中央広場の真ん中から。y は足もと〉・満ちる人数・零化の波を防ぐ割合・大結晶が戻る速さ）・
 *       補給結晶を置く所（{@code supply_crystal}）。破られても輝きは下がらない（本隊の加護が弱まる）。進行日の襲撃には選ばれない</li>
 * </ul>
 */
public record RaidDef(ResourceLocation id, String name, int order, int day, int minutes, int countdownSeconds, double crystalDurability,
                      PillarRules pillar, LampRules lamp, SupplyRules supply, FrayRules frays, Scaling scaling, Cap cap, List<Wave> waves,
                      Rewards rewards, Map<String, List<Line>> lines, Flags flags, @Nullable Finale finale) {
    public static final String TYPE = "amemaru:town_raid";

    /**
     * 最終決戦の「大結晶の防衛」（12月7日）。{@code invasionWaves} は白の侵攻の波（{@code invasionInterval} 秒ごとに、順にくり返す）。
     * 零化の波：大結晶を {@code zeroCrystal}・決戦のコネクション量を {@code zeroErosion}（割合）削る。祈り：{@code prayerMin}〜
     * {@code prayerMax}（中央広場の真ん中から。y は足もと）でしゃがむ人。{@code prayerFull} 人で満ち、零化の波を {@code prayerGuard}
     * だけ防ぎ、ひとりにつき毎秒 {@code prayerRestore} だけ大結晶が戻る。補給結晶は {@code supplyCrystal}。
     */
    public record Finale(int invasionInterval, List<Wave> invasionWaves, double zeroCrystal, double zeroErosion, BlockPos prayerMin,
                         BlockPos prayerMax, int prayerFull, double prayerGuard, double prayerRestore, BlockPos supplyCrystal) {
        /** 祈る所の中か（中央広場の真ん中からの位置。y は足もと）。 */
        public boolean inPrayer(double x, double y, double z) {
            return x >= prayerMin.getX() && x < prayerMax.getX() + 1 && z >= prayerMin.getZ() && z < prayerMax.getZ() + 1
                    && y >= prayerMin.getY() - 0.5 && y < prayerMax.getY() + 1;
        }

        /** 祈りの強さ（0〜1。{@code praying} 人で）。 */
        public double prayer(int praying) {
            return Math.max(0.0, Math.min(1.0, praying / (double) Math.max(1, prayerFull)));
        }
    }

    public record PillarRules(double hp, double standBack, double repairPerSecond, double repairRadius, double helperBonus, int helpersMax,
                              double crystalDrain, double guard) {
    }

    public record LampRules(double startDark, double lightSeconds, double lightRadius, double suppressRadius, double suppressFactor,
                            Set<String> protectedAreas) {
    }

    public record SupplyRules(int startStock, int maxStock, int pack, double heal, double mana, int cooldownSeconds) {
    }

    public record Group(ResourceLocation enemy, int weight, int count) {
    }

    public record FrayRules(int intervalSeconds, int lampsBase, double lampsPerPlayer, double nearPlayer, List<Group> groups) {
    }

    public record Scaling(double playersBase, double playersPer, double playersMin, double playersMax, double count, double countPerStage,
                          double strength, double strengthPerStage, double leaderBase, double leaderPer, double leaderMax) {
        /** 人数の倍率（敵の数）。 */
        public double players(int players) {
            return Math.max(playersMin, Math.min(playersMax, playersBase + playersPer * Math.max(1, players)));
        }

        /** 輝き段階の倍率（敵の数）。結界が強いほど少ない。 */
        public double countAt(int stage) {
            return Math.max(0.2, count + countPerStage * stage);
        }

        /** 輝き段階の倍率（敵のHPと攻撃）。 */
        public double strengthAt(int stage) {
            return Math.max(0.2, strength + strengthPerStage * stage);
        }

        /** 頭のHPの倍率（人数）。 */
        public double leader(int players) {
            return Math.max(leaderBase, Math.min(leaderMax, leaderBase + leaderPer * Math.max(0, players - 1)));
        }
    }

    public record Cap(int base, double perPlayer, int max) {
        public int at(int players) {
            return (int) Math.min(max, Math.round(base + perPlayer * Math.max(1, players)));
        }
    }

    public record Spawn(ResourceLocation enemy, int count) {
    }

    public record Wave(int at, int darkLamps, int snuffers, List<Spawn> outside, @Nullable ResourceLocation leader) {
    }

    public record Rewards(@Nullable ResourceLocation badge, int topPerRole, double minFight, double minRepair, int minCarry, int minLight,
                          int presenceSeconds, double leaderHeal) {
    }

    public record Line(ResourceLocation npc, String text) {
    }

    public record Flags(@Nullable ResourceLocation done, @Nullable ResourceLocation held, @Nullable ResourceLocation failed) {
    }

    /** 守る時間（秒）。 */
    public int seconds() {
        return minutes * 60;
    }

    /** 頭が出る波（なければ null）。 */
    @Nullable
    public Wave leaderWave() {
        for (Wave wave : waves) {
            if (wave.leader() != null) {
                return wave;
            }
        }
        return null;
    }

    public List<Line> lines(String moment) {
        return lines.getOrDefault(moment, List.of());
    }

    // ---------------------------------------------------------------- 読む

    /** 台詞を書いてよい場面。 */
    public static final Set<String> MOMENTS = Set.of("announce", "start", "wave", "pillar_broken", "pillar_restored", "crystal_half",
            "crystal_low", "leader", "leader_down", "held", "failed");
    /** 12月7日：最終決戦の「大結晶の防衛」だけの場面（白の侵攻の波・零化の波が大結晶を打った・祈りが和らげた）。 */
    public static final Set<String> FINALE_MOMENTS = Set.of("invasion", "zero_wave", "prayer");

    public static RaidDef parse(ResourceLocation id, JsonObject json) {
        String type = Json.optionalString(json, "type", TYPE);
        if (!TYPE.equals(Json.parseId(type, "type").toString())) {
            throw new DefinitionException("「type」が " + TYPE + " でない催しは、まだ読めません");
        }
        String name = Json.string(json, "name");
        int order = Json.optionalInt(json, "order", 1, 1, 99);
        int day = Json.optionalInt(json, "day", 0, 0, 365);
        int minutes = Json.optionalInt(json, "minutes", 15, 1, 120);
        int countdown = Json.optionalInt(json, "countdown_seconds", 60, 0, 600);
        double durability = Json.optionalDouble(Json.object(json, "crystal"), "durability", 1000.0, 1.0, 1.0e7);

        JsonObject p = Json.object(json, "pillar");
        PillarRules pillar = new PillarRules(Json.optionalDouble(p, "hp", 100.0, 1.0, 1.0e6),
                Json.optionalDouble(p, "stand_back", 40.0, 0.0, 1.0e6), Json.optionalDouble(p, "repair_per_second", 2.5, 0.0, 1000.0),
                Json.optionalDouble(p, "repair_radius", 4.0, 1.0, 16.0), Json.optionalDouble(p, "helper_bonus", 0.6, 0.0, 10.0),
                Json.optionalInt(p, "helpers_max", 4, 1, 32), Json.optionalDouble(p, "crystal_drain", 0.6, 0.0, 1000.0),
                Json.optionalDouble(p, "guard", 0.5, 0.0, 1.0));
        if (pillar.standBack() > pillar.hp()) {
            throw new DefinitionException("「pillar.stand_back」は「pillar.hp」以下にしてください");
        }

        JsonObject l = Json.object(json, "lamp");
        Set<String> protectedAreas = new LinkedHashSet<>();
        JsonArray areas = Json.optionalArray(l, "protected_areas");
        for (int i = 0; i < areas.size(); i++) {
            protectedAreas.add(Json.asString(areas.get(i), "lamp.protected_areas"));
        }
        LampRules lamp = new LampRules(Json.optionalDouble(l, "start_dark", 0.3, 0.0, 1.0), Json.optionalDouble(l, "light_seconds", 2.0, 0.0, 60.0),
                Json.optionalDouble(l, "light_radius", 4.5, 1.0, 16.0), Json.optionalDouble(l, "suppress_radius", 12.0, 0.0, 64.0),
                Json.optionalDouble(l, "suppress_factor", 0.25, 0.0, 1.0), Set.copyOf(protectedAreas));

        JsonObject s = Json.object(json, "supply");
        SupplyRules supply = new SupplyRules(Json.optionalInt(s, "start_stock", 4, 0, 999), Json.optionalInt(s, "max_stock", 20, 1, 999),
                Json.optionalInt(s, "pack", 5, 1, 999), Json.optionalDouble(s, "heal", 0.3, 0.0, 1.0), Json.optionalDouble(s, "mana", 0.15, 0.0, 1.0),
                Json.optionalInt(s, "cooldown_seconds", 20, 0, 3600));

        JsonObject f = Json.object(json, "frays");
        List<Group> groups = new ArrayList<>();
        JsonArray groupJson = Json.array(f, "groups");
        for (int i = 0; i < groupJson.size(); i++) {
            JsonObject one = Json.asObject(groupJson.get(i), "frays.groups[" + i + "]");
            groups.add(new Group(Json.id(one, "enemy"), Json.optionalInt(one, "weight", 1, 1, 1000), Json.optionalInt(one, "count", 1, 1, 16)));
        }
        if (groups.isEmpty()) {
            throw new DefinitionException("「frays.groups」に敵の組を1つ以上書いてください");
        }
        FrayRules frays = new FrayRules(Json.optionalInt(f, "interval_seconds", 25, 1, 3600), Json.optionalInt(f, "lamps", 2, 0, 64),
                Json.optionalDouble(f, "lamps_per_player", 0.15, 0.0, 10.0), Json.optionalDouble(f, "near_player", 64.0, 8.0, 256.0),
                List.copyOf(groups));

        JsonObject sc = Json.object(json, "scaling");
        Scaling scaling = new Scaling(Json.optionalDouble(sc, "players_base", 0.5, 0.0, 100.0), Json.optionalDouble(sc, "players_per", 0.125, 0.0, 100.0),
                Json.optionalDouble(sc, "players_min", 0.5, 0.0, 100.0), Json.optionalDouble(sc, "players_max", 4.0, 0.1, 100.0),
                Json.optionalDouble(sc, "count", 1.15, 0.0, 100.0), Json.optionalDouble(sc, "count_per_stage", -0.035, -10.0, 10.0),
                Json.optionalDouble(sc, "strength", 1.1, 0.0, 100.0), Json.optionalDouble(sc, "strength_per_stage", -0.03, -10.0, 10.0),
                Json.optionalDouble(sc, "leader_base", 0.6, 0.0, 100.0), Json.optionalDouble(sc, "leader_per_player", 0.2, 0.0, 100.0),
                Json.optionalDouble(sc, "leader_max", 8.0, 0.1, 1000.0));

        JsonObject c = Json.object(json, "cap");
        Cap cap = new Cap(Json.optionalInt(c, "base", 30, 1, 1000), Json.optionalDouble(c, "per_player", 0.6, 0.0, 100.0),
                Json.optionalInt(c, "max", 90, 1, 1000));

        List<Wave> waves = new ArrayList<>();
        JsonArray waveJson = Json.array(json, "waves");
        int last = -1;
        for (int i = 0; i < waveJson.size(); i++) {
            JsonObject one = Json.asObject(waveJson.get(i), "waves[" + i + "]");
            int at = Json.intInRange(one, "at", 0, minutes * 60);
            if (at <= last) {
                throw new DefinitionException("「waves」は、始まる秒の早い順に書いてください");
            }
            last = at;
            List<Spawn> outside = new ArrayList<>();
            JsonArray spawnJson = Json.optionalArray(one, "outside");
            for (int k = 0; k < spawnJson.size(); k++) {
                JsonObject sp = Json.asObject(spawnJson.get(k), "waves[" + i + "].outside");
                outside.add(new Spawn(Json.id(sp, "enemy"), Json.optionalInt(sp, "count", 1, 0, 200)));
            }
            waves.add(new Wave(at, Json.optionalInt(one, "dark_lamps", 0, 0, 200), Json.optionalInt(one, "snuffers", 0, 0, 100),
                    List.copyOf(outside), Json.optionalId(one, "leader")));
        }
        if (waves.isEmpty()) {
            throw new DefinitionException("「waves」に波を1つ以上書いてください");
        }

        JsonObject r = Json.object(json, "rewards");
        Rewards rewards = new Rewards(Json.optionalId(r, "badge"), Json.optionalInt(r, "top_per_role", 3, 0, 100),
                Json.optionalDouble(r, "min_fight", 3000.0, 0.0, 1.0e9), Json.optionalDouble(r, "min_repair", 40.0, 0.0, 1.0e9),
                Json.optionalInt(r, "min_carry", 2, 0, 1000), Json.optionalInt(r, "min_light", 3, 0, 1000),
                Json.optionalInt(r, "presence_seconds", 120, 0, 7200), Json.optionalDouble(r, "leader_heal", 0.1, 0.0, 1.0));

        Map<String, List<Line>> lines = new LinkedHashMap<>();
        JsonObject lineJson = Json.optionalObject(json, "lines");
        if (lineJson != null) {
            for (Map.Entry<String, JsonElement> e : lineJson.entrySet()) {
                if (!MOMENTS.contains(e.getKey()) && !FINALE_MOMENTS.contains(e.getKey())) {
                    throw new DefinitionException("「lines」の「" + e.getKey() + "」は知らない場面です（" + String.join("・", MOMENTS) + "・"
                            + String.join("・", FINALE_MOMENTS) + "）");
                }
                List<Line> list = new ArrayList<>();
                JsonArray array = e.getValue().getAsJsonArray();
                for (int i = 0; i < array.size(); i++) {
                    JsonObject one = Json.asObject(array.get(i), "lines." + e.getKey());
                    String text = Json.string(one, "text");
                    if (DialogueDef.length(text) > DialogueDef.TEXT_MAX) {
                        throw new DefinitionException("「lines." + e.getKey() + "」の台詞が長すぎます（" + DialogueDef.TEXT_MAX + "字まで）");
                    }
                    list.add(new Line(Json.id(one, "npc"), text));
                }
                lines.put(e.getKey(), List.copyOf(list));
            }
        }
        JsonObject fl = Json.optionalObject(json, "flags");
        Flags flags = fl == null ? new Flags(null, null, null)
                : new Flags(Json.optionalId(fl, "done"), Json.optionalId(fl, "held"), Json.optionalId(fl, "failed"));
        return new RaidDef(id, name, order, day, minutes, countdown, durability, pillar, lamp, supply, frays, scaling, cap, List.copyOf(waves),
                rewards, Map.copyOf(lines), flags, finale(Json.optionalObject(json, "finale")));
    }

    @Nullable
    private static Finale finale(@Nullable JsonObject f) {
        if (f == null) {
            return null;
        }
        JsonObject inv = Json.object(f, "invasion");
        int interval = Json.optionalInt(inv, "interval_seconds", 70, 10, 3600);
        List<Wave> waves = new ArrayList<>();
        JsonArray waveJson = Json.array(inv, "waves");
        for (int i = 0; i < waveJson.size(); i++) {
            JsonObject one = Json.asObject(waveJson.get(i), "finale.invasion.waves[" + i + "]");
            List<Spawn> outside = new ArrayList<>();
            JsonArray spawnJson = Json.optionalArray(one, "outside");
            for (int k = 0; k < spawnJson.size(); k++) {
                JsonObject sp = Json.asObject(spawnJson.get(k), "finale.invasion.waves[" + i + "].outside");
                outside.add(new Spawn(Json.id(sp, "enemy"), Json.optionalInt(sp, "count", 1, 0, 200)));
            }
            waves.add(new Wave(i * interval, Json.optionalInt(one, "dark_lamps", 0, 0, 200), Json.optionalInt(one, "snuffers", 0, 0, 100),
                    List.copyOf(outside), Json.optionalId(one, "leader")));
        }
        if (waves.isEmpty()) {
            throw new DefinitionException("「finale.invasion.waves」に波を1つ以上書いてください");
        }
        JsonObject zero = Json.object(f, "zero_wave");
        JsonObject prayer = Json.object(f, "prayer");
        BlockPos min = blockPos(Json.array(prayer, "min"), "finale.prayer.min");
        BlockPos max = blockPos(Json.array(prayer, "max"), "finale.prayer.max");
        if (max.getX() < min.getX() || max.getY() < min.getY() || max.getZ() < min.getZ()) {
            throw new DefinitionException("「finale.prayer」の max は min 以上にしてください");
        }
        return new Finale(interval, List.copyOf(waves), Json.optionalDouble(zero, "crystal", 140.0, 0.0, 1.0e6),
                Json.optionalDouble(zero, "erosion", 0.025, 0.0, 1.0), min, max, Json.optionalInt(prayer, "full", 4, 1, 64),
                Json.optionalDouble(prayer, "guard", 0.75, 0.0, 1.0), Json.optionalDouble(prayer, "restore_per_second", 0.6, 0.0, 1000.0),
                blockPos(Json.array(f, "supply_crystal"), "finale.supply_crystal"));
    }

    private static BlockPos blockPos(JsonArray a, String where) {
        if (a.size() != 3) {
            throw new DefinitionException("「" + where + "」は [x, y, z] にしてください");
        }
        return new BlockPos((int) Math.floor(Json.asNumber(a.get(0), where)), (int) Math.floor(Json.asNumber(a.get(1), where)),
                (int) Math.floor(Json.asNumber(a.get(2), where)));
    }
}
