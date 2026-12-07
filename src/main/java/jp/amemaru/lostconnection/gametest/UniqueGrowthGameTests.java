package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryData;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.accessory.AccessorySlot;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.GearRules;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.equipment.UniqueGifts;
import jp.amemaru.lostconnection.equipment.UniqueReforge;
import jp.amemaru.lostconnection.equipment.UniqueResonance;
import jp.amemaru.lostconnection.equipment.UniqueService;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.StatType;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.workshop.WorkshopService;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * ユニーク装備の成長「共鳴」と「世代の更新（鍛え直し）」（12月7日。その19の3の6。Phase 0-A 23章の共通のルール）の自動テスト。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UniqueGrowthGameTests {
    private static final String EMPTY = "empty3x3x3";

    private UniqueGrowthGameTests() {
    }

    /** 共鳴：ちがう仲間5人でⅡ・10人でⅢ。同じ人は数えない。台帳と品に残り、作り直しても戻る。 */
    @GameTest(template = EMPTY, batch = "unique_growth")
    public static void resonanceStages(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper.getLevel(), "res_a");
        String id = "okaeri_bookmark";
        forget(server, id, a);
        try {
            check(helper, UniqueGifts.giveBookmark(a), "しおりが渡りません");
            List<UUID> four = uuids(4, "four");
            check(helper, UniqueResonance.note(a, id, four) == 4 && UniqueResonance.stage(find(a, UniqueGifts.BOOKMARK)) == 1,
                    "4人では、共鳴Ⅰのままのはずです");
            check(helper, UniqueResonance.note(a, id, four) == 0, "同じ人を、2度数えました");
            check(helper, UniqueResonance.note(a, id, List.of(a.getUUID())) == 0, "持ち主本人を数えました");
            UniqueResonance.note(a, id, uuids(1, "fifth"));
            ItemStack stack = find(a, UniqueGifts.BOOKMARK);
            check(helper, UniqueResonance.stage(stack) == 2 && UniqueResonance.together(stack) == 5, "5人で、共鳴Ⅱになりません");
            UniqueResonance.note(a, id, uuids(5, "more"));
            stack = find(a, UniqueGifts.BOOKMARK);
            check(helper, UniqueResonance.stage(stack) == 3 && UniqueResonance.together(stack) == 10, "10人で、共鳴Ⅲになりません");
            CompoundTag record = UniqueService.Ledger.get(server).record(id);
            check(helper, record != null && record.getInt(UniqueResonance.STAGE) == 3 && record.getList("allies", Tag.TAG_STRING).size() == 10,
                    "台帳に、共鳴の段階と仲間が残りません");
            take(a, UniqueGifts.BOOKMARK);
            check(helper, UniqueService.restore(a, id) > 0 && UniqueResonance.stage(find(a, UniqueGifts.BOOKMARK)) == 3,
                    "作り直したしおりに、共鳴Ⅲが戻りません");
        } finally {
            forget(server, id, a);
            take(a, UniqueGifts.BOOKMARK);
        }
        helper.succeed();
    }

    /** 共鳴の強さ：Ⅱで1.1倍・Ⅲで1.2倍。間は短く、帰る場所はⅢで1日2回、星図は1秒まで、零位は変わらない。 */
    @GameTest(template = EMPTY, batch = "unique_growth")
    public static void resonanceStrengthens(GameTestHelper helper) {
        SpecialEffect rare = new SpecialEffect(SpecialEffect.Type.PARTY_RARE, 100.0, 2.0, 0.0, SpecialEffect.Source.ANY);
        check(helper, Math.abs(UniqueResonance.scale(rare, 1).percent() - 2.0) < 1.0E-9
                && Math.abs(UniqueResonance.scale(rare, 2).percent() - 2.2) < 1.0E-9
                && Math.abs(UniqueResonance.scale(rare, 3).percent() - 2.4) < 1.0E-9, "幸運の連鎖が、Ⅱで2.2・Ⅲで2.4になりません");
        SpecialEffect retie = new SpecialEffect(SpecialEffect.Type.FAR_RETIE, 100.0, 60.0, 15.0, SpecialEffect.Source.ANY);
        check(helper, Math.abs(UniqueResonance.scale(retie, 3).percent() - 50.0) < 1.0E-9 && UniqueResonance.scale(retie, 3).threshold() == 15.0,
                "結び直しの間が、Ⅲで50秒になりません");
        SpecialEffect home = new SpecialEffect(SpecialEffect.Type.HOME_RETURN, 100.0, 1.0, 0.0, SpecialEffect.Source.ANY);
        check(helper, UniqueResonance.scale(home, 2).percent() == 1.0 && UniqueResonance.scale(home, 3).percent() == 2.0,
                "帰る場所が、Ⅲで1日2回になりません");
        SpecialEffect chart = new SpecialEffect(SpecialEffect.Type.STAR_CHART, 100.0, 0.9, 0.0, SpecialEffect.Source.ANY);
        check(helper, UniqueResonance.scale(chart, 3).percent() == 1.0, "星図展開が、1秒を超えました");
        SpecialEffect zero = new SpecialEffect(SpecialEffect.Type.ZERO_GUARD, 100.0, 100.0, 0.0, SpecialEffect.Source.ANY);
        check(helper, UniqueResonance.scale(zero, 3).percent() == 100.0, "零位の数が変わりました");
        // 着けた幸運の結び目（共鳴Ⅲ）：+2.4%
        FakePlayer p = fake(helper.getLevel(), "res_knot");
        ICurioStacksHandler charm = CuriosApi.getCuriosInventory(p).resolve().orElseThrow().getCurios().get(AccessorySlot.CHARM.curiosId());
        try {
            ItemStack knot = UniqueGifts.create(p, UniqueGifts.KNOT);
            CompoundTag mark = knot.getOrCreateTagElement(UniqueService.TAG);
            mark.putString("id", "lucky_knot");
            mark.putInt(UniqueResonance.STAGE, 3);
            charm.getStacks().setStackInSlot(0, knot);
            check(helper, Math.abs(GearEffects.partyRareLuck(p) - 1.024) < 1.0E-9, "共鳴Ⅲの幸運の結び目が、+2.4%になりません：" + GearEffects.partyRareLuck(p));
        } finally {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    /** 戦いの中：着けている人と、24ブロック以内の、同じく戦いの中のほかの人を、一緒に使ったと数える。戦いの外の人は数えない。 */
    @GameTest(template = EMPTY, batch = "unique_growth")
    public static void resonanceInCombat(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper.getLevel(), "fight_a");
        FakePlayer b = fake(helper.getLevel(), "fight_b");
        FakePlayer c = fake(helper.getLevel(), "fight_c");
        String id = "lucky_knot";
        forget(server, id, a);
        ICurioStacksHandler charm = CuriosApi.getCuriosInventory(a).resolve().orElseThrow().getCurios().get(AccessorySlot.CHARM.curiosId());
        try {
            ItemStack knot = UniqueGifts.create(a, UniqueGifts.KNOT);
            UniqueService.obtain(a, List.of(knot), id, false);
            charm.getStacks().setStackInSlot(0, knot);
            long now = helper.getLevel().getGameTime();
            data(a).markCombat(now);
            data(b).markCombat(now);
            data(c).markCombat(now - 100000L);
            check(helper, UniqueResonance.tick(a, List.of(a, b, c)) == 1, "戦いの中の仲間だけを、一緒に使ったと数えません");
            check(helper, UniqueResonance.tick(a, List.of(a, b, c)) == 0, "同じ仲間を、2度数えました");
        } finally {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            forget(server, id, a);
        }
        helper.succeed();
    }

    /** 鍛え直し（武器）：第3世代の杖を第4章へ。その章のいちばん奥の階の杖のレジェンダリー+7.5% に追いつき、二度目で下がらない。 */
    @GameTest(template = EMPTY, batch = "unique_growth")
    public static void reforgeGear(GameTestHelper helper) {
        FakePlayer p = fake(helper.getLevel(), "reforge_gear");
        ItemStack staff = UniqueGifts.create(p, UniqueGifts.GAZE);
        EquipmentDef def = EquipmentDefs.server().get(staff);
        GearRules rules = EquipmentDefs.server().rules();
        double before = GearData.value(staff, StatType.MAGIC, def, rules);
        double ref = UniqueReforge.reference(def, 4, rules);
        check(helper, def != null && UniqueReforge.generation(staff) == 3 && ref > before, "第4章の杖のレジェンダリーの魔力が、第3世代の杖より高くありません");
        check(helper, UniqueReforge.apply(staff, 4, 7.5, "smith", 20) && UniqueReforge.generation(staff) == 4, "鍛え直しで、第4世代になりません");
        double after = GearData.value(staff, StatType.MAGIC, def, rules);
        check(helper, Math.abs(after - Math.round(ref * 1.075)) <= 1.0, "鍛え直した魔力が、レジェンダリー+7.5%になりません：" + after + " / " + ref * 1.075);
        double mp = GearData.value(staff, StatType.MP, def, rules);
        check(helper, mp > def.stat(StatType.MP), "ほかのステータス（MP）も上がりません");
        UniqueReforge.apply(staff, 4, 5.0, "smith", 21);
        check(helper, GearData.value(staff, StatType.MAGIC, def, rules) >= after, "鍛え直しで、強さが下がりました");
        helper.succeed();
    }

    /** 鍛え直し（アクセサリー）：すべての行を新しい世代の上限の割合のまま移し、+10%。品の世代が変わる。 */
    @GameTest(template = EMPTY, batch = "unique_growth")
    public static void reforgeAccessory(GameTestHelper helper) {
        FakePlayer p = fake(helper.getLevel(), "reforge_acc");
        ItemStack spool = UniqueGifts.create(p, UniqueGifts.SPOOL);
        spool.getOrCreateTagElement(UniqueService.TAG).putString("id", "unbroken_spool");
        AccessoryData.StatLine main = AccessoryData.main(spool);
        check(helper, main != null && AccessoryData.generation(spool) == 3, "糸巻きが第3世代ではありません");
        AccessoryRules rules = AccessoryRules.current();
        double expected = main.value() * rules.mainCap(main.type(), 4) / rules.mainCap(main.type(), 3) * 1.1;
        check(helper, UniqueReforge.apply(spool, 4, 10.0, "crafter", 20) && AccessoryData.generation(spool) == 4, "鍛え直しで、第4世代になりません");
        AccessoryData.StatLine moved = AccessoryData.main(spool);
        double tol = main.type().isPercent() ? 0.11 : 1.0;
        check(helper, moved != null && Math.abs(moved.value() - expected) <= tol, "メインが、上限の割合のまま+10%で移りません：" + moved + " / " + expected);
        helper.succeed();
    }

    /**
     * 鍛え直しの頼み：その品の工房の生産職の人に、作業台のそばで。ちがう職・遠いと頼めない。受けると手間賃が動き、世代が今の章になり、台帳に
     * 残り、生産職の人と一緒に使ったと数える。第4章（16日目）にして確かめる。
     */
    @GameTest(template = EMPTY, batch = "unique_reforge")
    public static void reforgeRequest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        FakePlayer holder = fake(level, "rf_holder");
        FakePlayer smith = fake(level, "rf_smith");
        FakePlayer other = fake(level, "rf_other");
        String id = "observer_gaze";
        forget(server, id, holder);
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        BlockPos bench = helper.absolutePos(new BlockPos(1, 1, 1));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 2.5));
        holder.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        smith.moveTo(at.x + 1.0, at.y, at.z, 0.0F, 0.0F);
        other.moveTo(at.x - 1.0, at.y, at.z, 0.0F, 0.0F);
        UniqueReforge.clear();
        try {
            progression.setDay(16);
            check(helper, ProgressionData.currentChapter(server) == 4, "16日目が第4章ではありません");
            check(helper, UniqueGifts.give(holder, UniqueGifts.GAZE, id, null), "杖が渡りません");
            ItemStack staff = find(holder, UniqueGifts.GAZE).copy();
            take(holder, UniqueGifts.GAZE);
            holder.setItemInHand(InteractionHand.MAIN_HAND, staff);
            WorkshopService.chooseJob(smith, WorkshopType.WEAPON);
            WorkshopService.chooseJob(other, WorkshopType.ARMOR);
            PlayerData hd = data(holder);
            PlayerData sd = data(smith);
            long fee = UniqueReforge.fee(4);
            hd.setKnots(fee + 100L);
            sd.setKnots(0L);
            check(helper, UniqueReforge.request(holder, smith) == UniqueReforge.Result.FAR, "作業台がないのに、頼めました");
            level.setBlockAndUpdate(bench, ModBlocks.WEAPON_WORKBENCH.get().defaultBlockState());
            check(helper, UniqueReforge.request(holder, other) == UniqueReforge.Result.WRONG_JOB, "防具職人に、杖の鍛え直しを頼めました");
            check(helper, UniqueReforge.request(holder, smith) == UniqueReforge.Result.OK, "武器職人に、作業台のそばで頼めません");
            check(helper, UniqueReforge.accept(smith, holder.getUUID()) == UniqueReforge.Result.OK, "頼みを受けられません");
            check(helper, hd.getKnots() == 100L && sd.getKnots() == fee, "手間賃が、頼んだ人から生産職の人へ動きません");
            ItemStack held = holder.getMainHandItem();
            check(helper, UniqueReforge.generation(held) == 4 && GearData.reforgeFactor(held) > 1.0, "杖が、第4世代に鍛え直されません");
            CompoundTag record = UniqueService.Ledger.get(server).record(id);
            check(helper, record != null && record.getList("reforged", Tag.TAG_COMPOUND).size() == 1 && record.contains("reforge"),
                    "台帳に、鍛え直しが残りません");
            check(helper, UniqueResonance.together(held) == 1, "生産職の人と、一緒に使ったと数えません");
            check(helper, UniqueReforge.request(holder, smith) == UniqueReforge.Result.UP_TO_DATE, "もう第4世代なのに、また頼めました");
        } finally {
            progression.setDay(originalDay);
            level.setBlockAndUpdate(bench, Blocks.AIR.defaultBlockState());
            holder.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            forget(server, id, holder);
            UniqueReforge.clear();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static List<UUID> uuids(int n, String salt) {
        List<UUID> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(UUID.nameUUIDFromBytes(("amemaru-growth:" + salt + ":" + i).getBytes(StandardCharsets.UTF_8)));
        }
        return out;
    }

    private static void forget(MinecraftServer server, String id, ServerPlayer... players) {
        UniqueService.Ledger.get(server).forget(id);
        UniqueGifts.onForgotten(server, id);
        UniqueService.Entry entry = UniqueService.entry(id);
        if (entry != null) {
            for (ServerPlayer p : players) {
                TitleService.revoke(p, entry.title());
            }
        }
    }

    private static ItemStack find(ServerPlayer player, ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void take(ServerPlayer player, ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            if (player.getInventory().items.get(i).is(item)) {
                player.getInventory().items.set(i, ItemStack.EMPTY);
            }
        }
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("自動テストの人に、記録がありません"));
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "amg_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-growth:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(0.5, 64.0, 0.5, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
