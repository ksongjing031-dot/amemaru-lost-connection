package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.casino.CasinoRules;
import jp.amemaru.lostconnection.casino.CasinoService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.economy.ShopDef;
import jp.amemaru.lostconnection.economy.ShopDefs;
import jp.amemaru.lostconnection.economy.ShopService;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GambleRevive;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearService;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.fishing.AnglerRodItem;
import jp.amemaru.lostconnection.item.ConsumableDef;
import jp.amemaru.lostconnection.item.ConsumableDefs;
import jp.amemaru.lostconnection.item.ConsumableService;
import jp.amemaru.lostconnection.item.GavelItem;
import jp.amemaru.lostconnection.item.ItemBuffService;
import jp.amemaru.lostconnection.loot.FortuneService;
import jp.amemaru.lostconnection.npc.NpcEntity;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 12月14日：カジノの景品（All or Nothing〈ID は gavel〉・強運のお香・大当たりの霊薬・七色のキャンディー・ギャンブラー装備）と
 * 1日のチップの上限、ギルドの窓口（リリア）とポッカの釣り具屋（NPC の店）、釣り竿・いい釣り竿・すごい釣り竿。
 * 12月14日の2回目：ガベルの名前を「All or Nothing」に、起き上がりのメダルをやめてギャンブラー装備（4つそろえると、1回の戦闘に1回、
 * 倒れたときにその場で HP 30% で起き上がる。強さはレベルに合わせて伸びる）、景品のチップを高く。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CasinoGoodsGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final List<String> GOODS = List.of("gavel", "fortune_incense", "jackpot_elixir", "lucky_candy");
    private static final List<String> GAMBLER = List.of("gambler_hat", "gambler_coat", "gambler_trousers", "gambler_shoes");

    private CasinoGoodsGameTests() {
    }

    /**
     * 1日に買えるチップは2,000枚。景品に冒険の品4つとギャンブラー装備4つがあり、品の名前のまま渡す（装備は持ち物に入ると抽選される）。
     * 12月14日の2回目のチップ：All or Nothing 3,000・大当たりの霊薬 1,000・強運のお香 300・七色のキャンディー 120・
     * ギャンブラー装備 5,000ずつ。起き上がりのメダルは景品にない。
     */
    @GameTest(template = EMPTY)
    public static void casinoGoodsAndDailyLimit(GameTestHelper helper) {
        CasinoRules rules = CasinoRules.current();
        check(helper, CasinoRules.loader().errors().isEmpty(), "カジノの決まりに問題があります：" + CasinoRules.loader().errors());
        check(helper, rules.dailyChipLimit() == 2000, "1日に買えるチップが2,000枚ではありません：" + rules.dailyChipLimit());
        check(helper, rules.prize("revive_medal") == null && !ForgeRegistries.ITEMS.containsKey(AmemaruMod.id("revive_medal")),
                "起き上がりのメダルが残っています");
        List<String> all = new java.util.ArrayList<>(GOODS);
        all.addAll(GAMBLER);
        for (String id : all) {
            CasinoRules.Prize prize = rules.prize(id);
            check(helper, prize != null && "goods".equals(prize.kind()) && AmemaruMod.id(id).equals(prize.item()),
                    "景品に冒険の品 " + id + " がありません");
            ItemStack stack = CasinoService.prizeStack(prize);
            check(helper, !stack.isEmpty() && stack.getTag() == null, id + " が品の名前のまま渡されません：" + stack.getTag());
        }
        check(helper, rules.prize("gavel").chips() == 3000 && rules.prize("jackpot_elixir").chips() == 1000
                && rules.prize("fortune_incense").chips() == 300 && rules.prize("lucky_candy").chips() == 120,
                "冒険の品のチップが、All or Nothing 3,000・霊薬 1,000・お香 300・キャンディー 120 ではありません");
        for (String id : GAMBLER) {
            check(helper, rules.prize(id).chips() == 5000, id + " が5,000枚ではありません：" + rules.prize(id).chips());
        }
        FakePlayer p = fake(helper, "goods_a");
        PlayerData data = data(p);
        try {
            p.getInventory().clearContent();
            data.getCasino().setChips(3000);
            check(helper, CasinoService.exchange(p, "gavel") == null && data.getCasino().chips() == 0
                    && p.getInventory().countItem(item("gavel")) == 1, "All or Nothing と取りかえられません");
            check(helper, "casino.amemaru.error.no_chips".equals(CasinoService.exchange(p, "gambler_coat")), "チップがなくても取りかえられました");
        } finally {
            data.getCasino().clear();
            p.getInventory().clearContent();
        }
        helper.succeed();
    }

    /** All or Nothing（ID は gavel）：当たればボス以外の敵を倒して残る。外れると砕ける。ボスには効かず、砕けない。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void gavelJudgesFieldEnemies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer p = fake(helper, "gavel_a");
        p.moveTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        AmemaruMob first = spawn(helper, ModEntities.TSUNOMOFU.get().create(level), new Vec3(0.5, 1.0, 0.5));
        AmemaruMob second = spawn(helper, ModEntities.TSUNOMOFU.get().create(level), new Vec3(2.5, 1.0, 0.5));
        AmemaruMob boss = ModEntities.VELDHORN.get().create(level);
        helper.runAfterDelay(5, () -> {
            try {
                check(helper, GavelItem.CHANCE == 0.30, "ガベルの確率が30%ではありません");
                check(helper, GavelItem.canJudge(first) && boss != null && !GavelItem.canJudge(boss),
                        "ガベルが効く敵の見分けがおかしいです（雑魚に効く・ボスに効かない）");
                ItemStack gavel = new ItemStack(item("gavel"));
                check(helper, GavelItem.judge(p, boss, gavel, 0.0) == GavelItem.Verdict.IMMUNE && gavel.getCount() == 1,
                        "ボスに振るったのに、効いたか砕けました");
                check(helper, GavelItem.judge(p, first, gavel, 0.29) == GavelItem.Verdict.KILLED && !first.isAlive(),
                        "当たり（29%の目）で、雑魚を倒せません：" + first.getEnemyHp());
                check(helper, gavel.getCount() == 1, "当たったのに、ガベルが減りました");
                check(helper, GavelItem.judge(p, second, gavel, 0.30) == GavelItem.Verdict.BROKE && second.isAlive() && gavel.isEmpty(),
                        "外れ（30%の目）で、ガベルが砕けないか、敵が倒れました");
            } finally {
                first.discard();
                second.discard();
            }
            helper.succeed();
        });
    }

    /**
     * ギャンブラー装備：4つそろえて着ると、HPが0になったときに HP 30% で起き上がる（ダウンにならない）。1回の戦闘に1回で、
     * 同じ戦闘の2回目は起き上がらない。戦闘の外とみなす時間（8秒）より長く戦わなければ、次の戦闘でまた効く。3つだけでは効かない。
     */
    @GameTest(template = EMPTY)
    public static void gamblerSetRevivesOncePerBattle(GameTestHelper helper) {
        FakePlayer p = fake(helper, "gamble_a");
        PlayerData data = prepare(p);
        try {
            GambleRevive.clearForTest(p);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                p.setItemSlot(slot, ItemStack.EMPTY);
            }
            long now = helper.getLevel().getGameTime() + 100_000L;
            data.markCombat(now);
            check(helper, !GambleRevive.tryRevive(p, data, now), "ギャンブラー装備を着ていないのに起き上がりました");
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < 3; i++) {
                p.setItemSlot(slots[i], gambler(GAMBLER.get(i)));
            }
            check(helper, GambleRevive.effect(p, data) == null && !GambleRevive.tryRevive(p, data, now), "3つだけで起き上がりました");
            p.setItemSlot(slots[3], gambler(GAMBLER.get(3)));
            SpecialEffect effect = GambleRevive.effect(p, data);
            check(helper, effect != null && Math.abs(effect.percent() - 30.0) < 1.0E-6, "4つそろえても、ギャンブラーの意地（30%）が効きません");
            check(helper, GearService.setEffects(p, data).stream().anyMatch(e -> e.type() == SpecialEffect.Type.GAMBLE_REVIVE),
                    "一式の効果に、起き上がりがありません");

            data.setHp(0.0);
            check(helper, GambleRevive.tryRevive(p, data, now + 20), "4つそろえて倒れたのに、起き上がりません");
            double expected = Math.floor(data.getStats().maxHp() * 0.30);
            check(helper, Math.abs(data.getHp() - expected) < 1.0E-6 && !data.down().isDown(),
                    "起き上がったHPが最大の30%ではないか、ダウンのままです：" + data.getHp() + "（" + expected + "）");
            // 同じ戦闘の2回目は起き上がらない
            data.markCombat(now + 60);
            data.setHp(0.0);
            check(helper, !GambleRevive.tryRevive(p, data, now + 80), "同じ戦闘で2回起き上がりました");
            // 戦闘の外とみなす時間より長くあいてから、次の戦闘
            long next = now + 80 + 20L * 60;
            data.markCombat(next);
            check(helper, data.getCombatStartTick() == next, "長くあいたのに、次の戦闘になりません：" + data.getCombatStartTick());
            check(helper, GambleRevive.tryRevive(p, data, next + 10), "次の戦闘で、また起き上がれません");
        } finally {
            GambleRevive.clearForTest(p);
            data.down().setInvulnerableUntil(0L);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                p.setItemSlot(slot, ItemStack.EMPTY);
            }
            data.setHp(data.getStats().maxHp());
        }
        helper.succeed();
    }

    /** ギャンブラー装備の強さは、着ける人のレベルに合わせて伸びる（1レベルあたりの値 × レベル）。どの職業も着られる。 */
    @GameTest(template = EMPTY)
    public static void gamblerGearScalesWithLevel(GameTestHelper helper) {
        EquipmentDefs.Snapshot gear = EquipmentDefs.server();
        for (String id : GAMBLER) {
            EquipmentDef def = gear.get(AmemaruMod.id(id));
            check(helper, def != null && def.scales() && def.fixed() && def.jobs().isEmpty() && def.requiredLevel() == 1
                    && "epic".equals(def.rarity().id()), id + " の定義が、レベルに合わせて伸びる・全職業・レベル1・エピックになっていません");
            ItemStack stack = gambler(id);
            for (StatType type : def.scaling().keySet()) {
                double at40 = GearData.value(stack, type, def, gear.rules(), 40);
                double at80 = GearData.value(stack, type, def, gear.rules(), 80);
                check(helper, at40 > 0 && Math.abs(at80 - at40 * 2.0) <= 1.0 + 1.0E-9,
                        id + " の " + type + " が、レベルに合わせて伸びません：Lv40 " + at40 + "・Lv80 " + at80);
            }
        }
        helper.succeed();
    }

    /** 七色のキャンディー：キャンディーのどれか1つの効き目が2倍。大当たりの霊薬：HPとMPが全部戻る（満タンなら使えない）。強運のお香：落とし物1.5倍。 */
    @GameTest(template = EMPTY)
    public static void casinoConsumablesWork(GameTestHelper helper) {
        FakePlayer p = fake(helper, "goods_b");
        PlayerData data = prepare(p);
        try {
            p.removeAllEffects();
            ItemBuffService.clearForTest(p);
            FortuneService.clearForTest(p);
            // 効き目を消すとステータスが「計算し直し待ち」になるので、計算し直してから使う
            LevelService.recompute(p, data);
            check(helper, ConsumableDefs.loader().errors().isEmpty(), "消耗品の定義に問題があります：" + ConsumableDefs.loader().errors());
            // 七色のキャンディー
            ConsumableDef lucky = def("lucky_candy");
            check(helper, lucky.lucky() != null && lucky.eat() && "candy".equals(lucky.group()), "七色のキャンディーの数値がおかしいです");
            ItemStack candy = new ItemStack(item("lucky_candy"), 2);
            check(helper, ConsumableService.consume(p, candy, lucky) && candy.getCount() == 1, "七色のキャンディーが食べられません");
            CompoundTag active = ItemBuffService.active(p);
            check(helper, active != null, "七色のキャンディーで、何も上がりません");
            StatType stat = StatType.byId(active.getString("stat")).orElseThrow();
            ConsumableDef same = ConsumableDefs.group("candy").stream().filter(d -> d.buff() != null && d.buff().stat() == stat).findFirst()
                    .orElseThrow(() -> new GameTestAssertException("上がった " + stat + " のキャンディーがありません"));
            check(helper, Math.abs(active.getDouble("amount") - same.buff().amount() * 2.0) < 1.0E-6,
                    "七色のキャンディーの効き目が2倍ではありません：" + active.getDouble("amount") + "（" + same.buff().amount() + " の2倍のはず）");
            // 大当たりの霊薬（キャンディーでステータスが変わったので、計算し直してから）
            LevelService.recompute(p, data);
            ConsumableDef elixir = def("jackpot_elixir");
            check(helper, elixir.restore() == ConsumableDef.Restore.BOTH && elixir.percent() == 100, "大当たりの霊薬の数値がおかしいです");
            data.setHp(1.0);
            data.setMp(0.0);
            ItemStack bottle = new ItemStack(item("jackpot_elixir"), 2);
            check(helper, ConsumableService.consume(p, bottle, elixir), "大当たりの霊薬が飲めません");
            check(helper, Math.abs(data.getHp() - data.getStats().maxHp()) < 1.0E-6 && Math.abs(data.getMp() - data.getStats().maxMp()) < 1.0E-6,
                    "大当たりの霊薬で、HPとMPが全部戻りません：" + data.getHp() + "・" + data.getMp());
            check(helper, !ConsumableService.consume(p, bottle, elixir) && bottle.getCount() == 1, "HPもMPも満タンなのに、霊薬が減りました");
            // 強運のお香
            ConsumableDef incense = def("fortune_incense");
            check(helper, incense.fortune() != null && incense.fortune().seconds() == 600, "強運のお香の数値がおかしいです");
            check(helper, FortuneService.multiplier(p) == 1.0, "お香の前から、落とし物が増えています");
            ItemStack stick = new ItemStack(item("fortune_incense"));
            check(helper, ConsumableService.consume(p, stick, incense) && stick.isEmpty(), "強運のお香が使えません");
            check(helper, p.hasEffect(ModEffects.FORTUNE.get()) && Math.abs(FortuneService.multiplier(p) - 1.5) < 1.0E-6,
                    "強運のお香で、落とし物が1.5倍になりません：" + FortuneService.multiplier(p));
            FortuneService.clearForTest(p);
            check(helper, FortuneService.multiplier(p) == 1.0, "強運が消えても、落とし物が増えたままです");
        } finally {
            ItemBuffService.clearForTest(p);
            FortuneService.clearForTest(p);
        }
        helper.succeed();
    }

    /** リリアの店（ギルドの窓口）とポッカの釣り具屋：NPC の店で、その NPC が近くにいれば買える。竿は3つで、上ほど入れ食いが強い。 */
    @GameTest(template = EMPTY)
    public static void npcShopsAndRods(GameTestHelper helper) {
        ShopDef guild = ShopDefs.get(AmemaruMod.id("guild_counter"));
        ShopDef tackle = ShopDefs.get(AmemaruMod.id("pokka_tackle"));
        check(helper, guild != null && AmemaruMod.id("lilia").equals(guild.npc()) && "リリア".equals(guild.keeper()), "ギルドの窓口（リリア）の店がありません");
        check(helper, tackle != null && AmemaruMod.id("pokka").equals(tackle.npc()), "ポッカの釣り具屋の店がありません");
        for (String name : List.of("job_change_token", "forget_water", "blank_oath", "return_feather", "healing_potion_small", "mana_water_small")) {
            check(helper, guild.sells().stream().anyMatch(e -> e.item().equals(AmemaruMod.id(name))), "ギルドの窓口で " + name + " を売っていません");
        }
        check(helper, guild.buys().isEmpty() && tackle.buys().isEmpty(), "NPC の店が品を買い取ります");
        int[] lure = {1, 2, 4};
        int[] durability = {128, 256, 512};
        String[] rods = {"plain_rod", "good_rod", "great_rod"};
        for (int i = 0; i < rods.length; i++) {
            Item rod = item(rods[i]);
            String name = rods[i];
            check(helper, rod instanceof AnglerRodItem angler && angler.tier() == i + 1 && angler.lureBonus() == lure[i]
                    && rod instanceof FishingRodItem && new ItemStack(rod).getMaxDamage() == durability[i], name + " の入れ食い・耐久がおかしいです");
            check(helper, tackle.sells().get(i).item().equals(AmemaruMod.id(name)), "ポッカの釣り具屋の " + (i + 1) + " 番目が " + name + " ではありません");
        }
        check(helper, tackle.sells().get(0).price() < tackle.sells().get(1).price() && tackle.sells().get(1).price() < tackle.sells().get(2).price(),
                "竿の値段が、上の竿ほど高くなっていません");

        // その NPC が近くにいれば買える。離れたら買えない
        ServerLevel level = helper.getLevel();
        FakePlayer p = fake(helper, "npcshop_a");
        p.moveTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        PlayerData data = data(p);
        NpcEntity lilia = spawn(helper, ModEntities.NPC.get().create(level), new Vec3(0.5, 1.0, 0.5));
        try {
            lilia.setNpcId(AmemaruMod.id("lilia"));
            p.getInventory().clearContent();
            Wallet.take(p, data, Wallet.balance(data), "gametest");
            Wallet.give(p, data, 5000, "gametest");
            check(helper, ShopService.nearNpc(p, AmemaruMod.id("lilia")) == lilia, "近くのリリアが見つかりません");
            check(helper, ShopService.buy(p, lilia.blockPosition(), guild.id(), 0, 1) == ShopService.Result.OK
                    && p.getInventory().countItem(item("job_change_token")) == 1 && Wallet.balance(data) == 5000 - guild.sells().get(0).price(),
                    "リリアから転職の証を買えません");
            check(helper, ShopService.buy(p, lilia.blockPosition(), tackle.id(), 0, 1) == ShopService.Result.TOO_FAR,
                    "ポッカがいないのに、釣り具屋で買えました");
            lilia.moveTo(lilia.getX() + 30.0, lilia.getY(), lilia.getZ());
            check(helper, ShopService.buy(p, lilia.blockPosition(), guild.id(), 0, 1) == ShopService.Result.TOO_FAR,
                    "リリアから離れたのに、ギルドの窓口で買えました");
        } finally {
            lilia.discard();
            p.getInventory().clearContent();
            Wallet.take(p, data, Wallet.balance(data), "gametest");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static ConsumableDef def(String name) {
        ConsumableDef def = ConsumableDefs.get(AmemaruMod.id(name));
        if (def == null) {
            throw new GameTestAssertException("消耗品の定義がありません：" + name);
        }
        return def;
    }

    /** ギャンブラー装備（抽選の済んだ形。決まった値なので割合は100%）。 */
    private static ItemStack gambler(String name) {
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(AmemaruMod.id(name));
        if (def == null) {
            throw new GameTestAssertException("装備の定義がありません：" + name);
        }
        ItemStack stack = new ItemStack(item(name));
        GearData.roll(stack, def, snapshot.rules(), RandomSource.create(1L), null, false, null);
        return stack;
    }

    private static Item item(String name) {
        ResourceLocation id = AmemaruMod.id(name);
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || !ForgeRegistries.ITEMS.containsKey(id)) {
            throw new GameTestAssertException("品がありません：" + name);
        }
        return item;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static PlayerData prepare(FakePlayer player) {
        PlayerData data = data(player);
        data.setLevel(30);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        data.setMp(data.getStats().maxMp());
        return data;
    }

    private static <T extends net.minecraft.world.entity.Entity> T spawn(GameTestHelper helper, T entity, Vec3 local) {
        check(helper, entity != null, "作れません");
        Vec3 at = helper.absoluteVec(local);
        entity.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am14_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1214:" + name).getBytes(StandardCharsets.UTF_8));
        return FakePlayerFactory.get(level, new GameProfile(id, profileName));
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }
}
