package jp.amemaru.lostconnection.job.def;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * スキルの定義（{@code data/<名前空間>/amemaru/skills/<職業>/<名前>.json}。Phase 0-B 6章）。
 *
 * <p>スキルはどれも「接続技能」（仲間の糸から力を借りる技。Phase 0-A 19章）。職業ごとのスキルツリーの、
 * どの流派の何段目に置くか（{@code school}・{@code row}・{@code column}）もここで決める。</p>
 *
 * <p>段階（{@code rank}）は1から {@code max_rank} まで。{@code upper_rank} 以上の段階は、上位職にならないと覚えられない
 * （Phase 0-A 19章「上位職になると第3段と奥義が開く」。11月24日の2回目に段階を5段にしたので、今は第5段）。
 * 奥義（{@code ultimate}）は上位職だけが覚えられる。</p>
 */
public final class SkillDef {
    /** 覚える前に要るスキルと段階。 */
    public record Requirement(ResourceLocation skill, int rank) {
    }

    /**
     * モンクの連撃での役。12月12日のご指示「スキルツリーのスキルに何個か拳のマークをつける。拳マークがコンボの対象で、マークの付いた
     * スキルを三回まわすと、最後に打ったスキルのダメージが上昇する」で、拳のマーク（{@code "combo": "fist"}）だけにした
     * （前の【起】【継】【極】の型はなくした。{@code ComboService}）。
     */
    public enum ComboRole {
        NONE("none", ""),
        /** 拳のマーク：連撃の対象の技。 */
        FIST("fist", "拳のマーク");

        private final String id;
        private final String label;

        ComboRole(String id, String label) {
            this.id = id;
            this.label = label;
        }

        public String id() {
            return id;
        }

        /** 画面に出す名前（なしのときは空）。 */
        public String label() {
            return label;
        }

        public static ComboRole byId(String id) {
            for (ComboRole role : values()) {
                if (role.id.equals(id)) {
                    return role;
                }
            }
            throw new DefinitionException("「combo」は fist（拳のマーク）か none にしてください（今は " + id + "）");
        }

        public static ComboRole byIndex(int index) {
            ComboRole[] values = values();
            return index >= 0 && index < values.length ? values[index] : NONE;
        }
    }

    private final ResourceLocation id;
    private final ResourceLocation job;
    private final String school;
    private final int row;
    private final int column;
    private final SkillKind kind;
    private final boolean ultimate;
    private final String name;
    private final String description;
    private final ResourceLocation icon;
    private final int maxRank;
    private final int[] rankCosts;
    private final int upperRank;
    private final int minLevel;
    private final List<Requirement> requirements;
    // アクティブだけ
    private final Ranked mpCost;
    /** 消費MPの倍率（職業の {@code skill_mp_per_level} と覚えられるレベルから。{@link SkillRegistry} が決める）。 */
    private double mpScale = 1.0;
    private final Ranked gaugeCost;
    private final Ranked cooldown;
    private final Ranked cast;
    private final double castSupportMultiplier;
    /** 11月30日（魔法の詠唱の設計 B-4）：ボスの強い一撃で途切れる詠唱か（長い詠唱と奥義。ウィザードだけ）。 */
    private final boolean interruptible;
    /** 11月30日：詠唱の間の足の遅さの段階（0〜3。負なら職業の決まり {@code chant_level}）。短い詠唱は歩ける（2）。 */
    private final int castLock;
    /** 11月30日：隙（崩れ・凍結・よろめき）の敵に当たったときのダメージの倍率（1なら変わらない）。 */
    private final double openingMultiplier;
    private final LinkType link;
    private final DeliveryDef delivery;
    private final List<EffectDef> effects;
    /** 溜めの時間（秒。0なら溜めないスキル）。 */
    private final double chargeTime;
    private final double chargeMinMultiplier;
    private final double chargeMaxMultiplier;
    private final List<EffectDef> fullChargeEffects;
    // パッシブだけ
    @Nullable
    private final PassiveDef passive;
    // 演出
    private final String animation;
    private final String castAnimation;
    /** 使ったあとの硬直の秒（11月26日）。負なら職業の決まり（{@code JobDef.AttackLock}）で計算、0なら硬直なし。 */
    private final double lockSeconds;
    private final String chargeAnimation;
    private final String fx;
    @Nullable
    private final ResourceLocation sound;
    @Nullable
    private final ResourceLocation castSound;
    @Nullable
    private final ResourceLocation impactSound;
    /** スキルの性質の札（arrow・heal・poison など。パッシブの「矢のスキル」などに使う）。 */
    private final List<String> tags;
    private final ComboRole combo;

    private SkillDef(Builder b) {
        this.id = b.id;
        this.job = b.job;
        this.school = b.school;
        this.row = b.row;
        this.column = b.column;
        this.kind = b.kind;
        this.ultimate = b.ultimate;
        this.name = b.name;
        this.description = b.description;
        this.icon = b.icon;
        this.maxRank = b.maxRank;
        this.rankCosts = b.rankCosts;
        this.upperRank = b.upperRank;
        this.minLevel = b.minLevel;
        this.requirements = b.requirements;
        this.mpCost = b.mpCost;
        this.gaugeCost = b.gaugeCost;
        this.cooldown = b.cooldown;
        this.cast = b.cast;
        this.castSupportMultiplier = b.castSupportMultiplier;
        this.interruptible = b.interruptible;
        this.castLock = b.castLock;
        this.openingMultiplier = b.openingMultiplier;
        this.link = b.link;
        this.delivery = b.delivery;
        this.effects = b.effects;
        this.chargeTime = b.chargeTime;
        this.chargeMinMultiplier = b.chargeMinMultiplier;
        this.chargeMaxMultiplier = b.chargeMaxMultiplier;
        this.fullChargeEffects = b.fullChargeEffects;
        this.passive = b.passive;
        this.animation = b.animation;
        this.castAnimation = b.castAnimation;
        this.lockSeconds = b.lockSeconds;
        this.chargeAnimation = b.chargeAnimation;
        this.fx = b.fx;
        this.sound = b.sound;
        this.castSound = b.castSound;
        this.impactSound = b.impactSound;
        this.tags = b.tags;
        this.combo = b.combo;
    }

    // ---------------------------------------------------------------- 読み込み

    public static SkillDef parse(ResourceLocation id, JsonObject json) {
        Builder b = new Builder();
        b.id = id;
        b.job = Json.id(json, "job");
        b.school = Json.string(json, "school");
        // 12月13日：Lv100までのスキル（アクティブは13段まで、パッシブは11段まで）
        b.row = Json.intInRange(json, "row", 0, 13);
        b.column = Json.optionalInt(json, "column", 0, 0, 3);
        b.kind = SkillKind.byId(Json.optionalString(json, "type", "active"));
        b.ultimate = Json.optionalBoolean(json, "ultimate", false);
        b.name = Json.string(json, "name");
        b.description = Json.string(json, "description");
        ResourceLocation icon = Json.optionalId(json, "icon");
        b.icon = icon != null ? icon : ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "textures/gui/skill/" + id.getPath() + ".png");

        b.maxRank = Json.optionalInt(json, "max_rank", b.ultimate ? 1 : 3, 1, 5);
        b.rankCosts = readCosts(json, b.maxRank);
        b.upperRank = Json.optionalInt(json, "upper_rank", b.ultimate ? 1 : b.maxRank, 1, b.maxRank + 1);
        if (b.ultimate && b.upperRank != 1) {
            throw new DefinitionException("奥義（ultimate）は「upper_rank」を1にしてください（上位職だけが覚えられるため）");
        }
        b.minLevel = Json.optionalInt(json, "min_level", 1, 1, 200);
        b.requirements = readRequirements(json);

        if (b.kind == SkillKind.ACTIVE) {
            JsonObject cost = Json.optionalObject(json, "cost");
            b.mpCost = cost == null ? Ranked.ZERO : Ranked.readOptional(cost, "mp", 0.0, 0.0, 10000.0);
            b.gaugeCost = cost == null ? Ranked.ZERO : Ranked.readOptional(cost, "gauge", 0.0, 0.0, 1000.0);
            b.mpCost.checkRange("cost.mp", b.maxRank, 0.0, 10000.0);
            b.gaugeCost.checkRange("cost.gauge", b.maxRank, 0.0, 1000.0);
            b.cooldown = Ranked.read(json, "cooldown", 0.0, 3600.0);
            b.cooldown.checkRange("cooldown", b.maxRank, 0.0, 3600.0);
            b.cast = Ranked.readOptional(json, "cast", 0.0, 0.0, 30.0);
            b.cast.checkRange("cast", b.maxRank, 0.0, 30.0);
            b.castSupportMultiplier = Json.optionalDouble(json, "cast_support_multiplier", 1.0, 0.05, 1.0);
            b.interruptible = Json.optionalBoolean(json, "interruptible", false);
            b.castLock = Json.optionalInt(json, "cast_lock", -1, -1, 3);
            b.openingMultiplier = Json.optionalDouble(json, "opening_multiplier", 1.0, 1.0, 5.0);
            if (b.interruptible && b.cast.at(1) <= 0) {
                throw new DefinitionException("途切れる詠唱（interruptible）は、詠唱（cast）のあるスキルにだけ書けます");
            }
            b.link = LinkType.byId(Json.optionalString(json, "link", "none"));
            b.delivery = DeliveryDef.parse(Json.object(json, "delivery"), b.maxRank);
            b.effects = EffectDef.parseList(Json.optionalArray(json, "effects"), b.maxRank, false);
            if (b.effects.isEmpty() && b.delivery.type() != DeliveryDef.Type.BLINK && b.delivery.type() != DeliveryDef.Type.DASH) {
                throw new DefinitionException("「effects」が空です（瞬間移動・踏み込みのスキル以外は、効果が1つ以上要ります）");
            }
            JsonObject charge = Json.optionalObject(json, "charge");
            if (charge != null) {
                b.chargeTime = Json.optionalDouble(charge, "time", 1.0, 0.2, 5.0);
                b.chargeMinMultiplier = Json.optionalDouble(charge, "min_multiplier", 1.0, 0.1, 10.0);
                b.chargeMaxMultiplier = Json.optionalDouble(charge, "max_multiplier", 2.0, 0.1, 20.0);
                if (b.chargeMaxMultiplier < b.chargeMinMultiplier) {
                    throw new DefinitionException("「charge.max_multiplier」は「min_multiplier」以上にしてください");
                }
                if (b.cast.at(1) > 0) {
                    throw new DefinitionException("溜め（charge）と詠唱（cast）は、同じスキルに書けません");
                }
            } else {
                b.chargeMinMultiplier = 1.0;
                b.chargeMaxMultiplier = 1.0;
            }
            b.fullChargeEffects = EffectDef.parseList(Json.optionalArray(json, "full_charge_effects"), b.maxRank, false);
            if (!b.fullChargeEffects.isEmpty() && charge == null) {
                throw new DefinitionException("「full_charge_effects」は、溜め（charge）のあるスキルにだけ書けます");
            }
            if (json.has("passive")) {
                throw new DefinitionException("アクティブのスキルに「passive」は書けません");
            }
            b.passive = null;
        } else {
            if (b.ultimate) {
                throw new DefinitionException("パッシブのスキルは奥義（ultimate）にできません");
            }
            b.mpCost = Ranked.ZERO;
            b.gaugeCost = Ranked.ZERO;
            b.cooldown = Ranked.ZERO;
            b.cast = Ranked.ZERO;
            b.castSupportMultiplier = 1.0;
            b.interruptible = false;
            b.castLock = -1;
            b.openingMultiplier = 1.0;
            b.link = LinkType.NONE;
            b.delivery = DeliveryDef.NONE;
            b.effects = List.of();
            b.chargeMinMultiplier = 1.0;
            b.chargeMaxMultiplier = 1.0;
            b.fullChargeEffects = List.of();
            b.passive = PassiveDef.parse(Json.object(json, "passive"), b.maxRank);
        }

        String defaultFx = id.getPath().replace('/', '_');
        b.animation = Json.optionalString(json, "animation", b.kind == SkillKind.ACTIVE ? defaultFx : "");
        b.castAnimation = Json.optionalString(json, "cast_animation", "");
        b.lockSeconds = Json.optionalDouble(json, "lock", -1.0, -1.0, 5.0);
        b.chargeAnimation = Json.optionalString(json, "charge_animation", "");
        b.fx = Json.optionalString(json, "fx", defaultFx);
        b.sound = Json.optionalId(json, "sound");
        b.castSound = Json.optionalId(json, "cast_sound");
        b.impactSound = Json.optionalId(json, "impact_sound");
        List<String> tags = new ArrayList<>();
        JsonArray tagArray = Json.optionalArray(json, "tags");
        for (int i = 0; i < tagArray.size(); i++) {
            tags.add(Json.asString(tagArray.get(i), "tags[" + i + "]"));
        }
        b.tags = Collections.unmodifiableList(tags);
        b.combo = ComboRole.byId(Json.optionalString(json, "combo", "none"));
        return new SkillDef(b);
    }

    private static int[] readCosts(JsonObject json, int maxRank) {
        int[] costs = new int[maxRank];
        if (!json.has("rank_costs")) {
            for (int i = 0; i < maxRank; i++) {
                costs[i] = i + 1;
            }
            return costs;
        }
        JsonArray array = Json.array(json, "rank_costs");
        if (array.size() != maxRank) {
            throw new DefinitionException("「rank_costs」の数（" + array.size() + "）を「max_rank」（" + maxRank + "）と同じにしてください");
        }
        for (int i = 0; i < maxRank; i++) {
            double value = Json.asNumber(array.get(i), "rank_costs[" + i + "]");
            if (value != Math.floor(value) || value < 0 || value > 20) {
                throw new DefinitionException("「rank_costs」は0〜20の整数にしてください");
            }
            costs[i] = (int) value;
        }
        return costs;
    }

    private static List<Requirement> readRequirements(JsonObject json) {
        List<Requirement> list = new ArrayList<>();
        JsonArray array = Json.optionalArray(json, "requires");
        for (int i = 0; i < array.size(); i++) {
            JsonObject entry = Json.asObject(array.get(i), "requires[" + i + "]");
            list.add(new Requirement(Json.id(entry, "skill"), Json.optionalInt(entry, "rank", 1, 1, 5)));
        }
        return Collections.unmodifiableList(list);
    }

    // ---------------------------------------------------------------- 中身

    public ResourceLocation id() {
        return id;
    }

    public ResourceLocation job() {
        return job;
    }

    /** 流派のID（職業の定義の schools のどれか）。 */
    public String school() {
        return school;
    }

    /** スキルツリーの何段目か（0から）。 */
    public int row() {
        return row;
    }

    /** スキルツリーの流派の中の列（0・1：アクティブの列、2：パッシブの列）。 */
    public int column() {
        return column;
    }

    public SkillKind kind() {
        return kind;
    }

    public boolean isActive() {
        return kind == SkillKind.ACTIVE;
    }

    /** 奥義（上位職だけが覚えられる）か。 */
    public boolean isUltimate() {
        return ultimate;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public ResourceLocation icon() {
        return icon;
    }

    public int maxRank() {
        return maxRank;
    }

    /** その段階に上げるのに要るスキルポイント（1から）。 */
    public int rankCost(int rank) {
        if (rank < 1 || rank > maxRank) {
            return 0;
        }
        return rankCosts[rank - 1];
    }

    /** 1段目からその段階までに使うスキルポイントの合計。 */
    public int totalCost(int rank) {
        int total = 0;
        for (int r = 1; r <= Math.min(rank, maxRank); r++) {
            total += rankCost(r);
        }
        return total;
    }

    /** この段階以上は上位職だけ（{@link #maxRank()}+1 なら、上位職でなくても全部覚えられる）。 */
    public int upperRank() {
        return upperRank;
    }

    /** 1段目を覚えられるレベル。 */
    public int minLevel() {
        return minLevel;
    }

    public List<Requirement> requirements() {
        return requirements;
    }

    public int mpCost(int rank) {
        return (int) Math.round(Math.max(0, mpCost.at(rank) * mpScale));
    }

    /** 職業の {@code skill_mp_per_level} から決めた、消費MPの倍率（一覧を作るときに決める）。 */
    public double mpScale() {
        return mpScale;
    }

    void setMpScale(double scale) {
        mpScale = Math.max(0.0, scale);
    }

    public int gaugeCost(int rank) {
        return (int) Math.round(Math.max(0, gaugeCost.at(rank)));
    }

    /** クールダウン（秒。クールダウン短縮をかける前）。 */
    public double cooldown(int rank) {
        return Math.max(0, cooldown.at(rank));
    }

    /** 詠唱の時間（秒。詠唱短縮をかける前）。 */
    public double cast(int rank) {
        return Math.max(0, cast.at(rank));
    }

    /** 味方の支援を受けているときの詠唱の倍率（1なら変わらない）。 */
    public double castSupportMultiplier() {
        return castSupportMultiplier;
    }

    /** 11月30日：長い詠唱とみなす詠唱の秒（これより長い詠唱が「長詠唱」。短いものは「短詠唱」）。 */
    public static final double LONG_CAST_SECONDS = 1.5;

    /** 11月30日：詠唱の種類（魔法の詠唱の設計 B-4）。 */
    public enum CastKind { NONE, SHORT, LONG, ULTIMATE }

    /** 詠唱の種類（詠唱がない・短詠唱・長詠唱・奥義）。溜めのスキルは NONE。 */
    public CastKind castKind(int rank) {
        double seconds = cast(rank);
        if (seconds <= 0) {
            return CastKind.NONE;
        }
        if (ultimate) {
            return CastKind.ULTIMATE;
        }
        return seconds + 1.0E-6 >= LONG_CAST_SECONDS ? CastKind.LONG : CastKind.SHORT;
    }

    /** ボスの強い一撃で途切れる詠唱か。 */
    public boolean interruptible() {
        return interruptible;
    }

    /** 詠唱の間の足の遅さの段階（負なら職業の決まり）。 */
    public int castLock() {
        return castLock;
    }

    /** 隙の敵に当たったときのダメージの倍率。 */
    public double openingMultiplier() {
        return openingMultiplier;
    }

    public LinkType link() {
        return link;
    }

    public DeliveryDef delivery() {
        return delivery;
    }

    public List<EffectDef> effects() {
        return effects;
    }

    /** 溜めるスキルか（キーを押して溜め、離して放つ）。 */
    public boolean isCharged() {
        return chargeTime > 0;
    }

    /** 溜めきるまでの時間（秒）。 */
    public double chargeTime() {
        return chargeTime;
    }

    /** 溜めの割合（0〜1）での、威力の倍率。 */
    public double chargeMultiplier(double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        return chargeMinMultiplier + (chargeMaxMultiplier - chargeMinMultiplier) * clamped;
    }

    public double chargeMinMultiplier() {
        return chargeMinMultiplier;
    }

    public double chargeMaxMultiplier() {
        return chargeMaxMultiplier;
    }

    /** 溜めきって放ったときだけ、相手に足す効果。 */
    public List<EffectDef> fullChargeEffects() {
        return fullChargeEffects;
    }

    @Nullable
    public PassiveDef passive() {
        return passive;
    }

    /** 使ったときのモーションの名前（{@code assets/<名前空間>/player_animation/} のアニメーション名）。空ならなし。 */
    public String animation() {
        return animation;
    }

    /** 詠唱中のモーションの名前。空ならなし。 */
    public String castAnimation() {
        return castAnimation;
    }

    /** 使ったあとの硬直の秒（定義の {@code lock}）。負なら職業の決まりで計算する（11月26日）。 */
    public double lockSeconds() {
        return lockSeconds;
    }

    /**
     * ダメージを与えるスキルか（陣の中のダメージも数える）。11月26日：遠距離職の硬直をつけるスキルを決めるのに使う。
     */
    public boolean dealsDamage() {
        return hasEffect(effects, DAMAGING) || hasEffect(fullChargeEffects, DAMAGING);
    }

    /** 回復・強化・障壁・蘇生などで、仲間も支えるスキルか（11月26日）。 */
    public boolean supportsAllies() {
        return hasEffect(effects, SUPPORTING) || hasEffect(fullChargeEffects, SUPPORTING);
    }

    private static final java.util.EnumSet<EffectDef.Type> DAMAGING = java.util.EnumSet.of(EffectDef.Type.DAMAGE,
            EffectDef.Type.DETONATE, EffectDef.Type.GAUGE_BURST, EffectDef.Type.DETONATE_POISON);
    private static final java.util.EnumSet<EffectDef.Type> SUPPORTING = java.util.EnumSet.of(EffectDef.Type.HEAL,
            EffectDef.Type.HEAL_PERCENT, EffectDef.Type.REGEN, EffectDef.Type.CLEANSE, EffectDef.Type.REVIVE, EffectDef.Type.BARRIER,
            EffectDef.Type.SHIELD_BOND, EffectDef.Type.BUFF, EffectDef.Type.MP_TRANSFER);

    private static boolean hasEffect(List<EffectDef> list, java.util.EnumSet<EffectDef.Type> types) {
        for (EffectDef effect : list) {
            if (types.contains(effect.type()) || hasEffect(effect.nested(), types)) {
                return true;
            }
        }
        return false;
    }

    /** 溜めている間のモーションの名前。空ならなし。 */
    public String chargeAnimation() {
        return chargeAnimation;
    }

    /** 演出（パーティクルの出し方）の名前。 */
    public String fx() {
        return fx;
    }

    @Nullable
    public ResourceLocation sound() {
        return sound;
    }

    @Nullable
    public ResourceLocation castSound() {
        return castSound;
    }

    @Nullable
    public ResourceLocation impactSound() {
        return impactSound;
    }

    /** 性質の札（arrow・heal・poison など）。 */
    public List<String> tags() {
        return tags;
    }

    public boolean hasTag(String tag) {
        return tags.contains(tag);
    }

    /** モンクの連撃での役。 */
    public ComboRole combo() {
        return combo;
    }

    private static final class Builder {
        ResourceLocation id;
        ResourceLocation job;
        String school;
        int row;
        int column;
        SkillKind kind;
        boolean ultimate;
        String name;
        String description;
        ResourceLocation icon;
        int maxRank;
        int[] rankCosts;
        int upperRank;
        int minLevel;
        List<Requirement> requirements;
        Ranked mpCost;
        Ranked gaugeCost;
        Ranked cooldown;
        Ranked cast;
        double castSupportMultiplier;
        boolean interruptible;
        int castLock;
        double openingMultiplier;
        LinkType link;
        DeliveryDef delivery;
        List<EffectDef> effects;
        double chargeTime;
        double chargeMinMultiplier;
        double chargeMaxMultiplier;
        List<EffectDef> fullChargeEffects;
        PassiveDef passive;
        String animation;
        String castAnimation;
        String chargeAnimation;
        double lockSeconds = -1.0;
        String fx;
        ResourceLocation sound;
        ResourceLocation castSound;
        ResourceLocation impactSound;
        List<String> tags = List.of();
        ComboRole combo = ComboRole.NONE;
    }
}
