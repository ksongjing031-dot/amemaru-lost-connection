package jp.amemaru.lostconnection.equipment;

import jp.amemaru.lostconnection.accessory.AccessoryData;
import jp.amemaru.lostconnection.accessory.AccessoryRoller;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 装備の一つひとつの品のデータ（アイテムのNBT {@code AmemaruGear}。Phase 0-B 4.3）。
 *
 * <ul>
 *   <li>{@code rarity}：レアリティ</li>
 *   <li>{@code gen}：世代</li>
 *   <li>{@code roll}：ステータスごとの抽選の割合（0〜1）。数値そのものではなく割合を持つので、
 *       データパックで定義の数値を変えると、もう持っている品にも効く</li>
 *   <li>{@code enhance}：強化値（+0〜+10）</li>
 *   <li>{@code great}：工房の「大成功」で作られた品か</li>
 *   <li>{@code crafter}・{@code crafterId}：作り手（名前とUUID。説明文の「〇〇作」）</li>
 *   <li>{@code dur}：今の耐久（ないときは最大）</li>
 *   <li>{@code rareDrop}：レアドロップで手に入れた品か</li>
 *   <li>{@code subs}：12月22日から、サブステータス（1〜4個。種類・数値・幅の下限と上限。アクセサリーのサブと同じ形）。
 *       それより前に手に入れた品にはない</li>
 * </ul>
 *
 * <p>取引の決まりはアイテムのNBTの一番上に置く（{@code AmemaruBound}：取引できない、{@code AmemaruBindOnEquip}：
 * 装備すると取引できなくなる）。Phase 2の見習い装備と同じ印で、Phase 6のフリマ・取引で見る。</p>
 */
public final class GearData {
    public static final String TAG = "AmemaruGear";
    /** 取引できない（Phase 2の見習い装備と同じ印）。 */
    public static final String BOUND = "AmemaruBound";
    /** 一度装備すると取引できなくなる（ボスのレア装備など）。 */
    public static final String BIND_ON_EQUIP = "AmemaruBindOnEquip";

    private GearData() {
    }

    // ---------------------------------------------------------------- 抽選

    /** もう抽選が済んでいるか。 */
    public static boolean isRolled(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        return tag != null && tag.contains("rarity");
    }

    /**
     * ステータスを抽選して書き込む（前の抽選の結果・強化・作り手は消える。耐久は最大に戻る）。
     *
     * @param rarity  レアリティ（null なら定義のレアリティ）
     * @param great   工房の「大成功」（割合を一段上げる）
     * @param crafter 作り手（null なら書かない）
     */
    public static void roll(ItemStack stack, EquipmentDef def, GearRules rules, RandomSource random, @Nullable Rarity rarity,
                            boolean great, @Nullable Player crafter) {
        CompoundTag tag = new CompoundTag();
        tag.putString("rarity", (rarity == null ? def.rarity() : rarity).id());
        tag.putInt("gen", def.generation());
        CompoundTag roll = new CompoundTag();
        for (StatType type : def.stats().keySet()) {
            double ratio;
            if (def.fixed()) {
                ratio = 1.0;
            } else {
                ratio = rules.rollMin() + random.nextDouble() * (rules.rollMax() - rules.rollMin());
                if (great) {
                    ratio = Math.min(rules.rollMax(), ratio + rules.greatSuccessBonus());
                }
            }
            roll.putFloat(type.id(), (float) ratio);
        }
        tag.put("roll", roll);
        tag.putInt("enhance", 0);
        if (great) {
            tag.putBoolean("great", true);
        }
        if (crafter != null) {
            tag.putString("crafter", crafter.getGameProfile().getName());
            tag.putUUID("crafterId", crafter.getUUID());
        }
        stack.getOrCreateTag().put(TAG, tag);
        applyBinding(stack, def);
        // 12月22日：サブステータス（決まった数値の品にはつけない）
        if (!def.fixed()) {
            rollSubs(stack, def, AccessoryRules.current(), random, great, 0);
        }
    }

    // ---------------------------------------------------------------- サブステータス（12月22日）

    /**
     * 12月22日のご指示「武器と装備にもサブステータスを追加する」（ご回答：アクセサリーと同じ・まずは厳選なし・これから手に入る品だけ）。
     * サブを抽選して書き込む（前のサブは消す）。
     *
     * <ul>
     *   <li>数：1個30%・2個40%・3個25%・4個5%（工房の「大成功」なら一つ多い。最大4）</li>
     *   <li>種類：アクセサリーのサブの抽選表の重みで選ぶ。その品のメインのステータス（定義の stats）と同じ種類は出ない。
     *       サブ同士も重ならない</li>
     *   <li>数値：アクセサリーのサブと同じ「その章（品の世代）の上限」の半分〜上限（%の能力は小数1けた、ほかは整数）。
     *       レアリティ・強化・抽選の割合では変わらない</li>
     * </ul>
     *
     * @param count サブの数を決めて抽選する（テスト用。0以下なら抽選で決める）
     */
    public static void rollSubs(ItemStack stack, EquipmentDef def, AccessoryRules rules, RandomSource random, boolean great, int count) {
        CompoundTag tag = stack.getOrCreateTagElement(TAG);
        int n = count > 0 ? Math.min(4, count) : AccessoryRoller.pickSubCount(rules, random, great);
        List<StatType> used = new ArrayList<>(def.stats().keySet());
        ListTag list = new ListTag();
        for (int i = 0; i < n; i++) {
            StatType type = AccessoryRoller.pickSubType(rules, used, random);
            if (type == null) {
                break;
            }
            used.add(type);
            list.add(AccessoryRoller.rollSub(type, rules, def.generation(), 1, random).save());
        }
        if (list.isEmpty()) {
            tag.remove("subs");
        } else {
            tag.put("subs", list);
        }
    }

    /** サブの一覧（ないときは空）。 */
    public static List<AccessoryData.StatLine> subs(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        if (tag == null || !tag.contains("subs", Tag.TAG_LIST)) {
            return List.of();
        }
        ListTag list = tag.getList("subs", Tag.TAG_COMPOUND);
        List<AccessoryData.StatLine> lines = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            AccessoryData.StatLine line = AccessoryData.StatLine.load(list.getCompound(i));
            if (line != null) {
                lines.add(line);
            }
        }
        return Collections.unmodifiableList(lines);
    }

    /** サブのうち、その種類の値の合計（なければ0）。 */
    public static double subValue(ItemStack stack, StatType type) {
        double sum = 0.0;
        for (AccessoryData.StatLine line : subs(stack)) {
            if (line.type() == type) {
                sum += line.value();
            }
        }
        return sum;
    }

    /** サブを決まった形にする（空ならサブを消す。管理者のコマンドとテスト用）。 */
    public static void setSubs(ItemStack stack, List<AccessoryData.StatLine> lines) {
        CompoundTag tag = stack.getOrCreateTagElement(TAG);
        if (lines.isEmpty()) {
            tag.remove("subs");
            return;
        }
        ListTag list = new ListTag();
        for (AccessoryData.StatLine line : lines) {
            list.add(line.save());
        }
        tag.put("subs", list);
    }

    /** まだ抽選していなければ抽選する（コマンドで出した品・古い品など）。 */
    public static boolean ensureRolled(ItemStack stack, EquipmentDef def, GearRules rules, RandomSource random) {
        if (isRolled(stack)) {
            return false;
        }
        roll(stack, def, rules, random, null, false, null);
        return true;
    }

    /** 抽選の割合を、すべて決まった値にする（管理者のコマンドとテスト用）。 */
    public static void setAllRatios(ItemStack stack, EquipmentDef def, double ratio) {
        CompoundTag tag = stack.getOrCreateTagElement(TAG);
        CompoundTag roll = new CompoundTag();
        for (StatType type : def.stats().keySet()) {
            roll.putFloat(type.id(), (float) (def.fixed() ? 1.0 : Math.max(0.0, Math.min(1.0, ratio))));
        }
        tag.put("roll", roll);
    }

    /** 定義の取引の決まりを、品に印としてつける。 */
    public static void applyBinding(ItemStack stack, EquipmentDef def) {
        CompoundTag root = stack.getOrCreateTag();
        if (def.binding() == EquipmentDef.Binding.BOUND) {
            root.putBoolean(BOUND, true);
        } else if (def.binding() == EquipmentDef.Binding.ON_EQUIP && !root.getBoolean(BOUND)) {
            root.putBoolean(BIND_ON_EQUIP, true);
        }
    }

    // ---------------------------------------------------------------- 読み取り

    /** レアリティ（抽選していなければ定義のレアリティ）。 */
    public static Rarity rarity(ItemStack stack, EquipmentDef def) {
        CompoundTag tag = stack.getTagElement(TAG);
        if (tag == null || !tag.contains("rarity")) {
            return def.rarity();
        }
        Rarity rarity = Rarity.byId(tag.getString("rarity"));
        return rarity == null ? def.rarity() : rarity;
    }

    public static void setRarity(ItemStack stack, Rarity rarity) {
        stack.getOrCreateTagElement(TAG).putString("rarity", rarity.id());
    }

    public static int enhance(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        return tag == null ? 0 : Math.max(0, tag.getInt("enhance"));
    }

    public static void setEnhance(ItemStack stack, int enhance) {
        stack.getOrCreateTagElement(TAG).putInt("enhance", Math.max(0, enhance));
    }

    /** そのステータスの抽選の割合（0〜1）。抽選していなければ、幅の真ん中。 */
    public static double ratio(ItemStack stack, StatType type, EquipmentDef def, GearRules rules) {
        if (def.fixed()) {
            return 1.0;
        }
        CompoundTag tag = stack.getTagElement(TAG);
        if (tag == null || !tag.getCompound("roll").contains(type.id())) {
            return (rules.rollMin() + rules.rollMax()) / 2.0;
        }
        return Math.max(0.0, Math.min(1.0, tag.getCompound("roll").getFloat(type.id())));
    }

    /** 着ける人のレベルがわからないとき（相場の並べかえ・ユニークの鍛え直しなど）の印。レベルに合わせて伸びる装備は stats の値（目安）。 */
    private static final int NO_LEVEL = Integer.MIN_VALUE;

    private static double base(EquipmentDef def, StatType type, int level) {
        return level == NO_LEVEL ? def.stat(type) : def.stat(type, level);
    }

    /** そのステータスの今の値（レアリティ・抽選・強化の倍率をかけたもの。レベルに合わせて伸びる装備は、stats の値を目安に）。 */
    public static double value(ItemStack stack, StatType type, EquipmentDef def, GearRules rules) {
        return value(stack, type, def, rules, NO_LEVEL);
    }

    /**
     * そのステータスの今の値。12月14日：レベルに合わせて伸びる装備（ギャンブラー装備）は、{@code level}（着ける人・見ている人の
     * レベル）の値。ほかの装備では {@code level} は使わない。
     */
    public static double value(ItemStack stack, StatType type, EquipmentDef def, GearRules rules, int level) {
        double base = base(def, type, level);
        if (base <= 0) {
            return 0.0;
        }
        double raw = base * rules.rarityMultiplier(rarity(stack, def)) * ratio(stack, type, def, rules)
                * rules.enhanceMultiplier(enhance(stack)) * reforgeFactor(stack);
        return round(type, raw);
    }

    /** 12月7日（その19の3の6）：ユニーク装備の「鍛え直し」（世代の更新）の倍率（鍛え直していなければ1）。 */
    public static double reforgeFactor(ItemStack stack) {
        net.minecraft.nbt.CompoundTag t = stack.getTagElement(UniqueReforge.TAG);
        return t == null ? 1.0 : Math.max(1.0, t.getDouble("factor"));
    }

    /** 幅の下限（抽選が一番悪いとき）。 */
    public static double minValue(ItemStack stack, StatType type, EquipmentDef def, GearRules rules) {
        return minValue(stack, type, def, rules, NO_LEVEL);
    }

    public static double minValue(ItemStack stack, StatType type, EquipmentDef def, GearRules rules, int level) {
        double ratio = def.fixed() ? 1.0 : rules.rollMin();
        return round(type, base(def, type, level) * rules.rarityMultiplier(rarity(stack, def)) * ratio
                * rules.enhanceMultiplier(enhance(stack)) * reforgeFactor(stack));
    }

    /** 幅の上限（抽選が一番良いとき）。 */
    public static double maxValue(ItemStack stack, StatType type, EquipmentDef def, GearRules rules) {
        return maxValue(stack, type, def, rules, NO_LEVEL);
    }

    public static double maxValue(ItemStack stack, StatType type, EquipmentDef def, GearRules rules, int level) {
        double ratio = def.fixed() ? 1.0 : rules.rollMax();
        return round(type, base(def, type, level) * rules.rarityMultiplier(rarity(stack, def)) * ratio
                * rules.enhanceMultiplier(enhance(stack)) * reforgeFactor(stack));
    }

    /** 数値の丸め方（%のステータスは小数1けた、ほかは整数。元が0より大きければ1以上）。 */
    public static double round(StatType type, double raw) {
        if (raw <= 0) {
            return 0.0;
        }
        if (type.isPercent()) {
            return Math.max(0.1, Math.round(raw * 10.0) / 10.0);
        }
        return Math.max(1.0, Math.round(raw));
    }

    /** すべてのステータスの割合の平均（品質の元）。 */
    public static double averageRatio(ItemStack stack, EquipmentDef def, GearRules rules) {
        if (def.stats().isEmpty()) {
            return 1.0;
        }
        double sum = 0.0;
        for (StatType type : def.stats().keySet()) {
            sum += ratio(stack, type, def, rules);
        }
        return sum / def.stats().size();
    }

    /** 品質（★1〜5）。 */
    public static int quality(ItemStack stack, EquipmentDef def, GearRules rules) {
        return rules.quality(averageRatio(stack, def, rules));
    }

    /** 「大成功」で作られた品か。 */
    public static boolean isGreat(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        return tag != null && tag.getBoolean("great");
    }

    /** 作り手の名前（なければ null）。 */
    @Nullable
    public static String crafterName(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        return tag != null && tag.contains("crafter") ? tag.getString("crafter") : null;
    }

    /**
     * 作り手の名前だけを書く（12月20日：工房の店主が作った品。UUID は書かないので、作り手への「手渡し」のCPなどは起きない）。
     * 抽選の後に呼ぶ。
     */
    public static void setCrafterName(ItemStack stack, String name) {
        CompoundTag tag = stack.getTagElement(TAG);
        if (tag != null && name != null && !name.isEmpty()) {
            tag.putString("crafter", name);
            tag.remove("crafterId");
        }
    }

    /** 作り手のUUID（なければ null）。 */
    @Nullable
    public static UUID crafterId(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        return tag != null && tag.hasUUID("crafterId") ? tag.getUUID("crafterId") : null;
    }

    /** レアドロップで手に入れた品か。 */
    public static boolean isRareDrop(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(TAG);
        return tag != null && tag.getBoolean("rareDrop");
    }

    public static void markRareDrop(ItemStack stack) {
        stack.getOrCreateTagElement(TAG).putBoolean("rareDrop", true);
    }

    // ---------------------------------------------------------------- 耐久

    /** 今の耐久（壊れない装備は最大を返す）。 */
    public static int durability(ItemStack stack, EquipmentDef def) {
        if (def.durability() <= 0) {
            return 0;
        }
        CompoundTag tag = stack.getTagElement(TAG);
        if (tag == null || !tag.contains("dur")) {
            return def.durability();
        }
        return Math.max(0, Math.min(def.durability(), tag.getInt("dur")));
    }

    public static void setDurability(ItemStack stack, EquipmentDef def, int value) {
        if (def.durability() <= 0) {
            return;
        }
        stack.getOrCreateTagElement(TAG).putInt("dur", Math.max(0, Math.min(def.durability(), value)));
    }

    /** 壊れているか（耐久が0。ステータスが上がらない）。 */
    public static boolean isBroken(ItemStack stack, EquipmentDef def) {
        return def.durability() > 0 && durability(stack, def) <= 0;
    }

    /**
     * 耐久を減らす。
     *
     * @return 今回で壊れたら true
     */
    public static boolean wear(ItemStack stack, EquipmentDef def, int amount) {
        if (def.durability() <= 0 || amount <= 0) {
            return false;
        }
        int before = durability(stack, def);
        if (before <= 0) {
            return false;
        }
        setDurability(stack, def, before - amount);
        return before - amount <= 0;
    }

    // ---------------------------------------------------------------- 取引

    /** 取引できない品か。 */
    public static boolean isBound(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(BOUND);
    }

    /** 装備すると取引できなくなる品か（まだ装備していない）。 */
    public static boolean bindsOnEquip(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(BIND_ON_EQUIP) && !tag.getBoolean(BOUND);
    }

    /** 取引できない印をつける。 */
    public static ItemStack bind(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(BOUND, true);
        tag.remove(BIND_ON_EQUIP);
        return stack;
    }

    /** 抽選の割合の一覧（説明文用）。 */
    public static Map<StatType, Double> stats(EquipmentDef def) {
        return def.stats();
    }
}
