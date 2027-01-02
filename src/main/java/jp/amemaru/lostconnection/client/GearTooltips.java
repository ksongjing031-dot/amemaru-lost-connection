package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryData;
import jp.amemaru.lostconnection.accessory.AccessoryItem;
import jp.amemaru.lostconnection.accessory.AccessoryMenu;
import jp.amemaru.lostconnection.accessory.AccessorySlot;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearItem;
import jp.amemaru.lostconnection.equipment.GearRules;
import jp.amemaru.lostconnection.equipment.GearSlot;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.item.AmemaruWeaponItem;
import jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 装備とアクセサリーの説明文（クライアント）。
 *
 * <ul>
 *   <li>装備：レアリティ・世代・種類、品質（★と平均の割合）、ステータスごとの「数値（幅）割合」、強化、特殊効果、
 *       使える条件（満たさなければ赤）、耐久、作り手（「〇〇作」）、取引の決まり、今の装備との比較</li>
 *   <li>アクセサリー：各ステータスの数値・幅・割合、品質、今付けている物との比較（上がる・下がる）【確定】</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class GearTooltips {
    private GearTooltips() {
    }

    /** 説明文の1行の幅の上限（画面の座標。これより長い行は折り返す）。 */
    private static final int MAX_LINE_WIDTH = 200;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !AmemaruMod.MOD_ID.equals(id.getNamespace())) {
            return;
        }
        List<Component> tooltip = event.getToolTip();
        List<Component> lines = new ArrayList<>();
        if (stack.getItem() instanceof GearItem gear) {
            gearLines(stack, gear, lines);
        } else if (stack.getItem() instanceof AccessoryItem accessory) {
            accessoryLines(stack, accessory, lines);
        }
        tooltip.addAll(Math.min(1, tooltip.size()), lines);
        // 12月7日（その19の3の4）：ユニーク装備の台帳の番号と、名前の刻印・譲渡の記録（0-A 23章の共通のルール）
        uniqueLedgerLines(stack, tooltip);
        wrapLongLines(tooltip);
    }

    /**
     * ユニーク装備の台帳の番号・「〇〇が手にした（n日目）」・「〇〇から△△へ（n日目）」。零の欠片は、持ち主の名前がときどき一度消え、
     * また書かれる（0-A 23章「持ち主の名前を刻もうとすると一度消え、また書かれる」。伏線2）。
     */
    private static void uniqueLedgerLines(ItemStack stack, List<Component> tooltip) {
        net.minecraft.nbt.CompoundTag mark = stack.getTagElement(jp.amemaru.lostconnection.equipment.UniqueService.TAG);
        if (mark == null) {
            return;
        }
        String id = mark.getString("id");
        jp.amemaru.lostconnection.equipment.UniqueService.Entry entry = jp.amemaru.lostconnection.equipment.UniqueService.entry(id);
        tooltip.add(Component.translatable("tooltip.amemaru.unique.serial", mark.getLong("serial")).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (entry != null && !entry.stamped()) {
            String name = mark.getString("first");
            if (jp.amemaru.lostconnection.tower.finale.ZeroShardService.UNIQUE.equals(id)) {
                name = flicker(name);
            }
            tooltip.add(Component.translatable("tooltip.amemaru.unique.first", name, mark.getInt("day")).withStyle(ChatFormatting.GRAY));
        }
        for (net.minecraft.nbt.Tag t : mark.getList("history", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            net.minecraft.nbt.CompoundTag move = (net.minecraft.nbt.CompoundTag) t;
            tooltip.add(Component.translatable("tooltip.amemaru.unique.moved", move.getString("from"), move.getString("to"), move.getInt("day"))
                    .withStyle(ChatFormatting.GRAY));
        }
        // 12月7日（その19の3の6）：共鳴の段階と、一緒に使った仲間の数（次の段まで）
        int stage = jp.amemaru.lostconnection.equipment.UniqueResonance.stage(stack);
        int together = jp.amemaru.lostconnection.equipment.UniqueResonance.together(stack);
        String roman = stage >= 3 ? "Ⅲ" : stage == 2 ? "Ⅱ" : "Ⅰ";
        if (stage >= 3) {
            tooltip.add(Component.translatable("tooltip.amemaru.unique.resonance_max", roman, together).withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            int next = stage == 2 ? jp.amemaru.lostconnection.equipment.UniqueResonance.STAGE_3 : jp.amemaru.lostconnection.equipment.UniqueResonance.STAGE_2;
            tooltip.add(Component.translatable("tooltip.amemaru.unique.resonance", roman, together, next).withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (stage >= 3 && "futatsuna".equals(id)) {
            net.minecraft.nbt.CompoundTag f = stack.getTag() == null ? null : stack.getTag().getCompound("Futatsuna");
            if (f != null && !f.getString("smith").isEmpty()) {
                tooltip.add(Component.translatable("tooltip.amemaru.futatsuna.third_name", f.getString("smith")).withStyle(ChatFormatting.WHITE));
            }
        }
        // 世代の更新（鍛え直し）
        net.minecraft.nbt.CompoundTag reforge = stack.getTagElement(jp.amemaru.lostconnection.equipment.UniqueReforge.TAG);
        if (reforge != null) {
            tooltip.add(Component.translatable("tooltip.amemaru.unique.reforged", reforge.getInt("gen"), reforge.getString("smith"),
                    reforge.getInt("day"), String.format(java.util.Locale.ROOT, "%.1f", reforge.getDouble("bonus"))).withStyle(ChatFormatting.GOLD));
        }
    }

    /** 零の欠片の持ち主の名前：5秒ごとに、一度消えて（0.4秒）、一文字ずつ書きなおされる（0.6秒）。 */
    private static String flicker(String name) {
        long t = System.currentTimeMillis() % 5000L;
        if (t < 400L) {
            return "";
        }
        if (t < 1000L && !name.isEmpty()) {
            int shown = (int) Math.min(name.length(), Math.max(1L, (t - 400L) * name.length() / 600L));
            return name.substring(0, shown);
        }
        return name;
    }

    /** このModの品の説明文で、長すぎる行を折り返す（説明・特殊効果の文が画面の端まで伸びないように）。色と書式は保つ。 */
    private static void wrapLongLines(List<Component> tooltip) {
        net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
        for (int i = tooltip.size() - 1; i >= 1; i--) {
            Component line = tooltip.get(i);
            if (font.width(line) <= MAX_LINE_WIDTH) {
                continue;
            }
            List<net.minecraft.network.chat.FormattedText> parts = font.getSplitter().splitLines(line, MAX_LINE_WIDTH,
                    net.minecraft.network.chat.Style.EMPTY);
            List<Component> wrapped = new ArrayList<>(parts.size());
            for (net.minecraft.network.chat.FormattedText part : parts) {
                MutableComponent out = Component.empty();
                part.visit((style, text) -> {
                    out.append(Component.literal(text).setStyle(style));
                    return java.util.Optional.empty();
                }, net.minecraft.network.chat.Style.EMPTY);
                wrapped.add(out);
            }
            tooltip.remove(i);
            tooltip.addAll(i, wrapped);
        }
    }

    // ---------------------------------------------------------------- 装備

    private static void gearLines(ItemStack stack, GearItem gear, List<Component> lines) {
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.client();
        EquipmentDef def = snapshot.get(stack);
        if (def == null) {
            lines.add(Component.translatable("tooltip.amemaru.gear.no_def").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        GearRules rules = snapshot.rules();
        Rarity rarity = GearData.rarity(stack, def);
        MutableComponent kind = stack.getItem() instanceof AmemaruWeaponItem weapon
                ? Component.translatable(weapon.kind().translationKey())
                : Component.translatable(stack.getItem() instanceof jp.amemaru.lostconnection.item.OffhandItem
                        ? "gear_slot.amemaru.offhand_item" : def.slot().translationKey());
        MutableComponent header = rarity.displayName().append(Component.literal(" ・ ").withStyle(ChatFormatting.DARK_GRAY))
                .append(kind.withStyle(ChatFormatting.GRAY));
        if (!def.series().isEmpty()) {
            header.append(Component.literal(" ・ ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal(def.series()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(header);
        if (gear.isTwoHanded()) {
            lines.add(Component.translatable("tooltip.amemaru.weapon.two_handed").withStyle(ChatFormatting.DARK_GRAY));
        }

        boolean rolled = GearData.isRolled(stack);
        if (!def.fixed()) {
            if (rolled) {
                double average = GearData.averageRatio(stack, def, rules);
                lines.add(Component.translatable("tooltip.amemaru.quality", stars(GearData.quality(stack, def, rules)),
                        percent(average)).withStyle(ChatFormatting.GOLD));
            } else {
                lines.add(Component.translatable("tooltip.amemaru.unrolled").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        boolean broken = GearData.isBroken(stack, def);
        // 12月14日：レベルに合わせて伸びる装備（ギャンブラー装備）は、自分のレベルの値を出す
        int viewer = jp.amemaru.lostconnection.client.ClientPlayerState.get().level();
        for (StatType type : def.stats().keySet()) {
            double value = GearData.value(stack, type, def, rules, viewer);
            MutableComponent line = Component.translatable("tooltip.amemaru.gear.stat", Component.translatable(type.translationKey()),
                    "+" + type.format(value));
            if (!def.fixed() && rolled) {
                line.append(Component.translatable("tooltip.amemaru.stat_range", type.format(GearData.minValue(stack, type, def, rules, viewer)),
                        type.format(GearData.maxValue(stack, type, def, rules, viewer)),
                        percent(GearData.ratio(stack, type, def, rules))).withStyle(ChatFormatting.DARK_AQUA));
            }
            lines.add(line.withStyle(broken ? ChatFormatting.DARK_GRAY : ChatFormatting.BLUE));
        }
        // 12月22日：サブステータス（アクセサリーのサブと同じ書き方。壊れているときは灰色）
        for (AccessoryData.StatLine sub : GearData.subs(stack)) {
            lines.add(statLine("tooltip.amemaru.accessory.sub", sub).withStyle(broken ? ChatFormatting.DARK_GRAY : ChatFormatting.DARK_AQUA));
        }
        if (def.scales()) {
            lines.add(Component.translatable("tooltip.amemaru.gear.scaling", Math.max(1, viewer)).withStyle(ChatFormatting.DARK_AQUA));
        }
        int enhance = GearData.enhance(stack);
        if (enhance > 0) {
            lines.add(Component.translatable("tooltip.amemaru.enhance", enhance,
                    String.format(Locale.ROOT, "%.0f", enhance * rules.enhancePercent())).withStyle(ChatFormatting.AQUA));
        }
        for (SpecialEffect effect : def.effects()) {
            lines.add(Component.translatable("tooltip.amemaru.effect", effect.describe()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        uniqueSkillLines(stack, lines);
        // 11月25日：一式の効果（頭・胴・脚・足を同じシリーズでそろえると効く。今そろっている数も出す）
        if (!def.setEffects().isEmpty() && stack.getItem() instanceof jp.amemaru.lostconnection.item.AmemaruArmorItem armor) {
            net.minecraft.client.player.LocalPlayer local = net.minecraft.client.Minecraft.getInstance().player;
            int worn = local == null ? 0 : jp.amemaru.lostconnection.equipment.GearService.seriesWorn(local, armor.series());
            lines.add(Component.translatable("tooltip.amemaru.set_bonus", worn).withStyle(worn >= 4 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            for (SpecialEffect effect : def.setEffects()) {
                lines.add(Component.translatable("tooltip.amemaru.set_effect", effect.describe())
                        .withStyle(worn >= 4 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
            }
        }
        // 12月7日：見た目の装備（20階の記念品「零の残光」）と、受け取った人の名前と日
        if (def.cosmetic()) {
            lines.add(Component.translatable("tooltip.amemaru.gear.cosmetic").withStyle(ChatFormatting.GRAY));
            net.minecraft.nbt.CompoundTag keepsake = stack.getTagElement(jp.amemaru.lostconnection.tower.finale.ZeroAfterglow.TAG);
            if (keepsake != null && !keepsake.getString("name").isEmpty()) {
                lines.add(Component.translatable("tooltip.amemaru.finale_keepsake", keepsake.getString("name"), keepsake.getString("date"))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        } else if (def.rare()) {
            lines.add(Component.translatable("tooltip.amemaru.rare_gear").withStyle(ChatFormatting.DARK_PURPLE));
        }

        // 使える条件
        ClientPlayerState state = ClientPlayerState.get();
        boolean levelOk = state.level() >= def.requiredLevel();
        MutableComponent requirement = Component.translatable("tooltip.amemaru.required_level", def.requiredLevel())
                .withStyle(levelOk ? ChatFormatting.GRAY : ChatFormatting.RED);
        if (def.hasJobRequirement()) {
            ResourceLocation current = currentJob();
            boolean jobOk = current != null && def.jobs().contains(current);
            List<String> names = new ArrayList<>();
            for (ResourceLocation id : def.jobs()) {
                names.add(jobName(id));
            }
            // 3階からの職業ごとの装備（Phase 8 その2）は「ナイト専用」のように出す
            MutableComponent jobs = names.size() == 1
                    ? Component.translatable("tooltip.amemaru.job_only", names.get(0))
                    : Component.literal(String.join("・", names));
            requirement.append(Component.literal(" ・ ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(jobs.withStyle(jobOk ? ChatFormatting.GRAY : ChatFormatting.RED));
        }
        lines.add(requirement);

        if (def.durability() > 0) {
            int durability = GearData.durability(stack, def);
            lines.add(Component.translatable("tooltip.amemaru.durability", durability, def.durability())
                    .withStyle(broken ? ChatFormatting.RED : ChatFormatting.GRAY));
            if (broken) {
                lines.add(Component.translatable("tooltip.amemaru.broken").withStyle(ChatFormatting.RED));
            }
        } else {
            lines.add(Component.translatable("tooltip.amemaru.unbreakable").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (GearData.isGreat(stack)) {
            lines.add(Component.translatable("tooltip.amemaru.great").withStyle(ChatFormatting.GOLD));
        }
        String crafter = GearData.crafterName(stack);
        if (crafter != null) {
            lines.add(Component.translatable("tooltip.amemaru.crafted_by", crafter).withStyle(ChatFormatting.DARK_GRAY,
                    ChatFormatting.ITALIC));
        }
        if (GearData.isRareDrop(stack)) {
            lines.add(Component.translatable("tooltip.amemaru.rare_drop").withStyle(ChatFormatting.AQUA));
        }
        // 12月1日：結び打ちの剣「ふたつ名」（23章のユニーク）の刻まれた名前・打った人・持ち主
        net.minecraft.nbt.CompoundTag futatsuna = stack.getTag() == null ? null : stack.getTag().getCompound("Futatsuna");
        if (futatsuna != null && !futatsuna.isEmpty()) {
            lines.add(Component.translatable("tooltip.amemaru.futatsuna.names").withStyle(ChatFormatting.WHITE));
            if (!futatsuna.getString("smith").isEmpty()) {
                lines.add(Component.translatable("tooltip.amemaru.futatsuna.smith", futatsuna.getString("smith"), futatsuna.getInt("day"))
                        .withStyle(ChatFormatting.GRAY));
            }
            if (!futatsuna.getString("owner").isEmpty()) {
                lines.add(Component.translatable("tooltip.amemaru.futatsuna.owner", futatsuna.getString("owner"),
                        futatsuna.getString("smith")).withStyle(ChatFormatting.GRAY));
            }
        }
        // 12月7日：呼び戻しの鐘（23章のユニーク）の刻まれた紋と、託された人
        net.minecraft.nbt.CompoundTag bell = stack.getTag() == null ? null
                : stack.getTag().getCompound(jp.amemaru.lostconnection.town.RecallBellService.TAG);
        if (bell != null && !bell.isEmpty()) {
            lines.add(Component.translatable("tooltip.amemaru.recall_bell.unique").withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.translatable("tooltip.amemaru.recall_bell.crest").withStyle(ChatFormatting.WHITE));
            if (!bell.getString("holder").isEmpty()) {
                lines.add(Component.translatable("tooltip.amemaru.recall_bell.holder", bell.getString("holder"), bell.getInt("day"))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        if (!def.description().isEmpty()) {
            lines.add(Component.literal(def.description()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        if (GearData.isBound(stack)) {
            lines.add(Component.translatable("tooltip.amemaru.bound").withStyle(ChatFormatting.DARK_RED));
            // 12月24日：祈願の★5は、使わなければ武器工房で分解するか、雑貨屋で売れる（ご回答「工房で分解」「店で売れる」）
            if (jp.amemaru.lostconnection.equipment.GearDismantle.isGachaUnique(def)) {
                lines.add(Component.translatable("tooltip.amemaru.gacha_unique_use").withStyle(ChatFormatting.GRAY));
            }
        } else if (GearData.bindsOnEquip(stack)) {
            lines.add(Component.translatable("tooltip.amemaru.binds_on_equip").withStyle(ChatFormatting.GRAY));
        }
        compareGear(stack, def, rules, lines);
    }

    /**
     * ユニーク武器の固有スキル（11月28日【補完】）：名前とキー、説明、MP・クールダウン、効き目の一覧。色は武器の色。
     */
    private static void uniqueSkillLines(ItemStack stack, List<Component> lines) {
        jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C.Entry entry = ClientUniqueSkills.forStack(stack);
        if (entry == null) {
            return;
        }
        SyncDefinitionsS2C.SkillInfo skill = entry.skill();
        int color = entry.color();
        lines.add(Component.translatable("tooltip.amemaru.unique_skill", skill.name(),
                KeyBindings.UNIQUE_SKILL.getTranslatedKeyMessage()).withStyle(style -> style.withColor(color).withBold(true)));
        lines.add(Component.literal(skill.description()).withStyle(ChatFormatting.GRAY));
        int mp = skill.mpCost().length > 0 ? skill.mpCost()[0] : 0;
        float cooldown = skill.cooldown().length > 0 ? skill.cooldown()[0] : 0.0F;
        lines.add(Component.translatable("tooltip.amemaru.unique_skill_cost", mp, String.format(Locale.ROOT, "%.0f", cooldown))
                .withStyle(ChatFormatting.DARK_AQUA));
        if (!skill.details().isEmpty()) {
            for (String line : skill.details().get(0)) {
                lines.add(Component.literal("・" + line).withStyle(style -> style.withColor(jp.amemaru.lostconnection.client.fx.Fx.mix(color, 0xFFFFFF, 0.45F))));
            }
        }
    }

    /** 今の装備（同じ場所）との比較。 */
    private static void compareGear(ItemStack stack, EquipmentDef def, GearRules rules, List<Component> lines) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        EquipmentSlot slot = def.slot() == GearSlot.WEAPON ? EquipmentSlot.MAINHAND : def.slot().vanilla();
        ItemStack equipped = player.getItemBySlot(slot);
        if (equipped == stack || equipped.isEmpty() || !(equipped.getItem() instanceof GearItem)) {
            return;
        }
        EquipmentDef other = EquipmentDefs.client().get(equipped);
        if (other == null) {
            return;
        }
        int viewer = jp.amemaru.lostconnection.client.ClientPlayerState.get().level();
        Map<StatType, Double> mine = new EnumMap<>(StatType.class);
        for (StatType type : def.stats().keySet()) {
            mine.put(type, GearData.value(stack, type, def, rules, viewer));
        }
        // 12月22日：サブステータスも合わせて比べる
        for (AccessoryData.StatLine sub : GearData.subs(stack)) {
            mine.merge(sub.type(), sub.value(), Double::sum);
        }
        Map<StatType, Double> theirs = new EnumMap<>(StatType.class);
        if (!GearData.isBroken(equipped, other)) {
            for (StatType type : other.stats().keySet()) {
                theirs.put(type, GearData.value(equipped, type, other, rules, viewer));
            }
            for (AccessoryData.StatLine sub : GearData.subs(equipped)) {
                theirs.merge(sub.type(), sub.value(), Double::sum);
            }
        }
        appendComparison(lines, mine, theirs, "tooltip.amemaru.compare_gear");
    }

    // ---------------------------------------------------------------- アクセサリー

    private static void accessoryLines(ItemStack stack, AccessoryItem item, List<Component> lines) {
        Rarity rarity = AccessoryData.rarity(stack, Rarity.UNCOMMON);
        lines.add(rarity.displayName().append(Component.literal(" ・ ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable(item.slot().translationKey()).withStyle(ChatFormatting.GRAY))
                .append(Component.literal(" ・ ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.translatable("tooltip.amemaru.generation", AccessoryData.generation(stack)).withStyle(ChatFormatting.GRAY)));
        // 11月24日：固有の特殊効果と、品の説明（何階の品か）。言語ファイルの .effect・.desc（tools/datagen/build_floor_accessories.py）
        String base = stack.getDescriptionId();
        if (net.minecraft.client.resources.language.I18n.exists(base + ".effect")) {
            if (rarity == Rarity.UNIQUE) {
                // 11月28日：ユニークのアクセサリーの効果は「固有スキル」（条件がそろうと自動で働き、状態のアイコンと足もとの環で見える）
                lines.add(Component.translatable("tooltip.amemaru.unique_auto", Component.translatable(base + ".effect"))
                        .withStyle(style -> style.withColor(0x5FE0A8).withBold(true)));
                lines.add(Component.translatable("tooltip.amemaru.unique_auto_hint").withStyle(ChatFormatting.DARK_AQUA));
            } else {
                lines.add(Component.translatable("tooltip.amemaru.effect", Component.translatable(base + ".effect"))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        if (net.minecraft.client.resources.language.I18n.exists(base + ".desc")) {
            lines.add(Component.translatable(base + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        if (!AccessoryData.isRolled(stack)) {
            lines.add(Component.translatable("tooltip.amemaru.unrolled").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        int quality = AccessoryData.storedQuality(stack);
        lines.add(Component.translatable("tooltip.amemaru.quality", stars(quality), percent(AccessoryData.averageRatio(stack)))
                .withStyle(quality >= 5 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD));
        if (AccessoryData.storedPerfect(stack)) {
            lines.add(Component.translatable("tooltip.amemaru.perfect").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        AccessoryData.StatLine main = AccessoryData.main(stack);
        if (main != null) {
            MutableComponent mainLine = statLine("tooltip.amemaru.accessory.main", main).withStyle(ChatFormatting.BLUE);
            if (AccessoryData.enhance(stack) > 0) {
                // 強化でメインが伸びた分（Phase 6 その4）
                StatType type = main.type();
                mainLine.append(Component.translatable("tooltip.amemaru.accessory.main_enhanced",
                        type.format(AccessoryData.effectiveMain(stack, main)),
                        String.format(Locale.ROOT, "%.0f", AccessoryData.enhance(stack) * AccessoryData.mainPercent(stack)))
                        .withStyle(ChatFormatting.AQUA));
            }
            lines.add(mainLine);
        }
        for (AccessoryData.StatLine sub : AccessoryData.subs(stack)) {
            MutableComponent subLine = statLine("tooltip.amemaru.accessory.sub", sub).withStyle(ChatFormatting.DARK_AQUA);
            if (sub.rolls() > 1) {
                subLine.append(Component.translatable("tooltip.amemaru.accessory.rolls", sub.rolls()).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (sub.locked()) {
                subLine.append(Component.translatable("tooltip.amemaru.accessory.locked").withStyle(ChatFormatting.GOLD));
            }
            lines.add(subLine);
        }
        lines.add(Component.translatable("tooltip.amemaru.accessory.enhance", AccessoryData.enhance(stack),
                AccessoryData.rerolls(stack)).withStyle(ChatFormatting.DARK_GRAY));
        if (AccessoryData.isGreat(stack)) {
            lines.add(Component.translatable("tooltip.amemaru.great_accessory").withStyle(ChatFormatting.GOLD));
        }
        String crafter = AccessoryData.crafterName(stack);
        if (crafter != null) {
            lines.add(Component.translatable("tooltip.amemaru.crafted_by", crafter).withStyle(ChatFormatting.DARK_GRAY,
                    ChatFormatting.ITALIC));
        }
        if (item.slot().shownOnBody()) {
            lines.add(Component.translatable("tooltip.amemaru.accessory.shown").withStyle(ChatFormatting.DARK_GRAY));
        }
        compareAccessory(stack, item.slot(), lines);
    }

    private static MutableComponent statLine(String key, AccessoryData.StatLine line) {
        StatType type = line.type();
        return Component.translatable(key, Component.translatable(type.translationKey()), "+" + type.format(line.value()),
                type.format(line.min()), type.format(line.max()), percent(line.ratio()));
    }

    /** 今付けている物（同じ枠。指輪は2つのうち弱い方）との比較【確定】。 */
    private static void compareAccessory(ItemStack stack, AccessorySlot slot, List<Component> lines) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        List<ItemStack> worn = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            var stacks = handler.getCurios().get(slot.curiosId());
            if (stacks != null) {
                for (int i = 0; i < stacks.getSlots(); i++) {
                    ItemStack one = stacks.getStacks().getStackInSlot(i);
                    if (!one.isEmpty()) {
                        worn.add(one);
                    }
                }
            }
        });
        if (worn.isEmpty()) {
            if (!AccessoryMenu.class.isInstance(player.containerMenu)) {
                lines.add(Component.translatable("tooltip.amemaru.compare_empty").withStyle(ChatFormatting.DARK_GRAY));
            }
            return;
        }
        for (ItemStack other : worn) {
            if (other == stack) {
                return;
            }
        }
        ItemStack target = worn.get(0);
        if (slot == AccessorySlot.RING && worn.size() > 1
                && AccessoryData.averageRatio(worn.get(1)) < AccessoryData.averageRatio(worn.get(0))) {
            target = worn.get(1);
        }
        appendComparison(lines, totals(stack), totals(target), "tooltip.amemaru.compare_accessory");
    }

    private static Map<StatType, Double> totals(ItemStack stack) {
        Map<StatType, Double> map = new EnumMap<>(StatType.class);
        AccessoryData.StatLine main = AccessoryData.main(stack);
        if (main != null) {
            map.merge(main.type(), AccessoryData.effectiveMain(stack, main), Double::sum);
        }
        for (AccessoryData.StatLine line : AccessoryData.subs(stack)) {
            map.merge(line.type(), line.value(), Double::sum);
        }
        return map;
    }

    // ---------------------------------------------------------------- 共通

    /** 比較の行（上がる・下がる）。 */
    private static void appendComparison(List<Component> lines, Map<StatType, Double> mine, Map<StatType, Double> theirs, String header) {
        List<Component> diffs = new ArrayList<>();
        for (StatType type : StatType.all()) {
            double a = mine.getOrDefault(type, 0.0);
            double b = theirs.getOrDefault(type, 0.0);
            double diff = a - b;
            if (Math.abs(diff) < 1.0E-6) {
                continue;
            }
            String text = (diff > 0 ? "+" : "−") + type.format(Math.abs(diff)) + (diff > 0 ? " ↑" : " ↓");
            diffs.add(Component.translatable("tooltip.amemaru.compare_line", Component.translatable(type.translationKey()), text)
                    .withStyle(diff > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        lines.add(Component.translatable(header).withStyle(ChatFormatting.GRAY));
        if (diffs.isEmpty()) {
            lines.add(Component.translatable("tooltip.amemaru.compare_same").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            // 11月28日：ツールチップが縦に長くならないよう、2つずつ1行にまとめる
            for (int k = 0; k < diffs.size(); k += 2) {
                MutableComponent row = Component.empty().append(diffs.get(k));
                if (k + 1 < diffs.size()) {
                    row.append(Component.literal("　").withStyle(ChatFormatting.DARK_GRAY)).append(diffs.get(k + 1));
                }
                lines.add(row);
            }
        }
    }

    public static String stars(int quality) {
        StringBuilder builder = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            builder.append(i <= quality ? '★' : '☆');
        }
        return builder.toString();
    }

    public static String percent(double ratio) {
        return String.format(Locale.ROOT, "%.0f%%", ratio * 100.0);
    }

    /**
     * 12月30日：自分（この画面の人）が、その装備を使えるか（必要レベル・職業・壊れていないか。サーバーの
     * {@code GearService#usable} と同じ見方。{@link jp.amemaru.lostconnection.combat.ShieldRules} の盾の構え）。このModの
     * サーバーのデータをまだ受け取っていないときと、定義のない品は、使える。
     */
    public static boolean usableHere(ItemStack stack) {
        EquipmentDef def = EquipmentDefs.client().get(stack);
        ClientPlayerState state = ClientPlayerState.get();
        if (def == null || !state.hasData()) {
            return true;
        }
        if (state.level() < def.requiredLevel()) {
            return false;
        }
        if (def.hasJobRequirement()) {
            ResourceLocation job = currentJob();
            if (job == null || !def.jobs().contains(job)) {
                return false;
            }
        }
        return !GearData.isBroken(stack, def);
    }

    private static ResourceLocation currentJob() {
        int index = ClientPlayerState.get().jobIndex();
        SyncDefinitionsS2C.JobInfo job = index < 0 ? null : ClientDefinitions.get().job(index);
        return job == null ? null : job.id();
    }

    private static String jobName(ResourceLocation id) {
        for (SyncDefinitionsS2C.JobInfo job : ClientDefinitions.get().jobs()) {
            if (job.id().equals(id)) {
                return job.name();
            }
        }
        return id.getPath();
    }
}
