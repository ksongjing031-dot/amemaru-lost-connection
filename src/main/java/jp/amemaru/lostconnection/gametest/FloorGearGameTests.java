package jp.amemaru.lostconnection.gametest;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearSlot;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.workshop.ModRecipes;
import jp.amemaru.lostconnection.workshop.WorkshopRecipe;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 階ごとの装備（11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう、アクセサリーは章ごとのままにしてください」と、
 * そのときのお答え「1階からそろえる」「今のまま階ごと」）。どの階にも、その階の武器と防具（頭・胴・脚・足）が、どの職業にも
 * そろっている。数えるのは工房で作る品と見習い装備（ボスのレア・祈願の品は数えない）。シリーズを作ったら {@link #floors()} に足す。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FloorGearGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final String[] JOBS = {"knight", "wizard", "healer", "archer", "rogue", "monk"};
    private static final GearSlot[] SLOTS = {GearSlot.WEAPON, GearSlot.HEAD, GearSlot.CHEST, GearSlot.LEGS, GearSlot.FEET};

    private FloorGearGameTests() {
    }

    /** 階 → その階の品の名前のはじめ（1階の武器は見習い装備、防具は草原シリーズ）。 */
    static Map<Integer, List<String>> floors() {
        Map<Integer, List<String>> map = new LinkedHashMap<>();
        map.put(1, List.of("apprentice_", "grassland_"));
        map.put(2, List.of("ancient_stone_"));
        map.put(3, List.of("ryumon_"));
        map.put(6, List.of("frost_silver_"));
        return map;
    }

    @GameTest(template = EMPTY)
    public static void everyFloorHasGearForEveryJob(GameTestHelper helper) {
        EquipmentDefs.Snapshot gear = EquipmentDefs.server();
        for (Map.Entry<Integer, List<String>> floor : floors().entrySet()) {
            for (String job : JOBS) {
                ResourceLocation jobId = AmemaruMod.id(job);
                Set<GearSlot> slots = EnumSet.noneOf(GearSlot.class);
                for (EquipmentDef def : gear.equipment().values()) {
                    String path = def.id().getPath();
                    boolean mine = def.jobs().isEmpty() || def.jobs().contains(jobId);
                    if (!def.rare() && mine && floor.getValue().stream().anyMatch(path::startsWith)) {
                        slots.add(def.slot());
                    }
                }
                for (GearSlot slot : SLOTS) {
                    check(helper, slots.contains(slot), floor.getKey() + "階の装備に、" + job + " の「" + slot.id() + "」がありません");
                }
            }
        }
        helper.succeed();
    }

    /** 1階の草原シリーズ（防具。重鎧・法衣・軽装の3系統）：Lv3・コモン・第1世代で、防具工房で作れる。 */
    @GameTest(template = EMPTY)
    public static void grasslandArmorIsCraftable(GameTestHelper helper) {
        EquipmentDefs.Snapshot gear = EquipmentDefs.server();
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        String[][] families = {
                {"knight", "grassland_helm", "grassland_cuirass", "grassland_greaves", "grassland_sabatons"},
                {"wizard,healer", "grassland_hat", "grassland_robe", "grassland_skirt", "grassland_slippers"},
                {"archer,rogue,monk", "grassland_cap", "grassland_vest", "grassland_leggings", "grassland_shoes"}};
        for (String[] family : families) {
            for (int k = 1; k < family.length; k++) {
                String name = family[k];
                EquipmentDef def = gear.get(AmemaruMod.id(name));
                check(helper, def != null, name + " の定義がありません");
                check(helper, def.requiredLevel() == 3 && def.rarity() == Rarity.COMMON && def.generation() == 1 && !def.rare(),
                        name + " が、Lv3・コモン・第1世代の工房の品ではありません");
                check(helper, def.slot() == SLOTS[k], name + " の場所が違います：" + def.slot().id());
                for (String job : family[0].split(",")) {
                    check(helper, def.jobs().contains(AmemaruMod.id(job)), name + " を " + job + " が着られません");
                }
                check(helper, def.jobs().size() == family[0].split(",").length, name + " を、ほかの系統の職業が着られます");
                check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name) && r.workshop() == WorkshopType.ARMOR),
                        name + " を、防具工房で作れません");
            }
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
