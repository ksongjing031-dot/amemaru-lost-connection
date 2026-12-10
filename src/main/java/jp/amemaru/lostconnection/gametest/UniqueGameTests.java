package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessorySlot;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.equipment.UniqueService;
import jp.amemaru.lostconnection.guild.TitleDef;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.finale.ZeroShardService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * ユニーク装備の共通の決まりと「零の欠片「∅」」（12月7日。その19の3の4。Phase 0-A 23章）の自動テスト。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UniqueGameTests {
    private static final String EMPTY = "empty3x3x3";

    private UniqueGameTests() {
    }

    /** 一覧：23章の17・品がある・ちなんだ称号（ユニーク称号）・取引の決まり・零の欠片の定義。 */
    @GameTest(template = EMPTY, batch = "unique_rules")
    public static void uniqueRegistry(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        check(helper, UniqueService.ENTRIES.size() == 17, "ユニーク装備が17ではありません：" + UniqueService.ENTRIES.size());
        Set<String> ids = new HashSet<>();
        for (UniqueService.Entry e : UniqueService.ENTRIES) {
            check(helper, ids.add(e.id()), "ユニーク装備の名前が重なっています：" + e.id());
            for (ResourceLocation item : e.items()) {
                check(helper, ForgeRegistries.ITEMS.containsKey(item), e.id() + " の品がありません：" + item);
            }
            TitleDef title = TitleService.def(server, e.title());
            check(helper, title != null && title.kind() == TitleDef.Kind.UNIQUE && title.name().endsWith("の継承者"),
                    e.id() + " にちなんだ称号「〇〇の継承者」がありません");
        }
        check(helper, UniqueService.entry("futatsuna").trade() == UniqueService.Trade.GIVE_ONCE
                && UniqueService.entry("festival_lantern").trade() == UniqueService.Trade.GIVE
                && UniqueService.entry("zero_shard").trade() == UniqueService.Trade.BOUND
                && UniqueService.entry("ember_oath").set(), "取引の決まりが 0-A 23章とちがいます");
        Item item = ForgeRegistries.ITEMS.getValue(ZeroShardService.ITEM);
        AccessoryDef def = item == null ? null : AccessoryDefs.get(item);
        check(helper, def != null && def.slot() == AccessorySlot.CHARM && def.rarity() == Rarity.UNIQUE
                && def.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.ZERO_GUARD), "零の欠片の定義（お守り・ユニーク・零位）がちがいます");
        helper.succeed();
    }

    /** 台帳：入手で番号と持ち主・刻印・称号。台帳にない複製は消える。取引できない品がほかの人にあれば消さずに知らせる。 */
    @GameTest(template = EMPTY, batch = "unique_rules")
    public static void ledgerAndCopies(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UniqueService.Ledger ledger = UniqueService.Ledger.get(server);
        UniqueService.Entry entry = UniqueService.entry("zero_shard");
        FakePlayer a = fake(helper.getLevel(), "ua");
        FakePlayer b = fake(helper.getLevel(), "ub");
        ledger.forget(entry.id());
        TitleService.revoke(a, entry.title());
        try {
            ItemStack stack = zeroShard();
            UniqueService.obtain(a, List.of(stack), entry.id(), false);
            CompoundTag record = ledger.record(entry.id());
            CompoundTag mark = stack.getTagElement(UniqueService.TAG);
            check(helper, record != null && mark != null && mark.getLong("serial") == record.getLong("serial")
                    && a.getUUID().equals(ledger.holder(entry.id())), "入手しても、台帳と品の番号がそろいません");
            check(helper, data(helper, a).getGuild().hasTitle(entry.title()), "入手しても、称号「零の欠片の継承者」が取れません");
            check(helper, UniqueService.check(a, stack, entry) == UniqueService.Result.OK, "持ち主の品が、台帳と合いません");
            ItemStack copy = stack.copy();
            check(helper, UniqueService.check(b, copy, entry) == UniqueService.Result.MISPLACED && !copy.isEmpty(),
                    "取引できない品がほかの人にあるとき、消さずに知らせません");
            ItemStack forged = stack.copy();
            forged.getOrCreateTagElement(UniqueService.TAG).putLong("serial", record.getLong("serial") + 1000L);
            check(helper, UniqueService.check(b, forged, entry) == UniqueService.Result.REMOVED && forged.isEmpty(),
                    "番号のちがう複製が消えません");
            ItemStack bare = zeroShard();
            check(helper, UniqueService.check(b, bare, entry) == UniqueService.Result.REMOVED && bare.isEmpty(),
                    "番号のない2つ目が、ほかの人の持ち物で消えません");
            ItemStack mine = zeroShard();
            check(helper, UniqueService.check(a, mine, entry) == UniqueService.Result.STAMPED
                    && mine.getTagElement(UniqueService.TAG) != null, "持ち主の番号のない品に、台帳の番号が刻まれません");
        } finally {
            ledger.forget(entry.id());
            TitleService.revoke(a, entry.title());
        }
        helper.succeed();
    }

    /** 譲渡：譲渡のみ可の品は、手渡しで持ち主が替わり「〇〇から△△へ」。最初の一回だけの品は、二度目は替わらない。 */
    @GameTest(template = EMPTY, batch = "unique_rules")
    public static void transfers(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UniqueService.Ledger ledger = UniqueService.Ledger.get(server);
        FakePlayer a = fake(helper.getLevel(), "ta");
        FakePlayer b = fake(helper.getLevel(), "tb");
        FakePlayer c = fake(helper.getLevel(), "tc");
        UniqueService.Entry lantern = UniqueService.entry("festival_lantern");
        UniqueService.Entry sword = UniqueService.entry("futatsuna");
        try {
            ledger.forget(lantern.id());
            ItemStack l = stack(lantern.items().get(0));
            UniqueService.obtain(a, List.of(l), lantern.id(), false);
            check(helper, UniqueService.check(b, l, lantern) == UniqueService.Result.TRANSFERRED && b.getUUID().equals(ledger.holder(lantern.id())),
                    "譲渡のみ可の品で、持ち主が替わりません");
            ListTag history = l.getTagElement(UniqueService.TAG).getList("history", Tag.TAG_COMPOUND);
            check(helper, history.size() == 1 && history.getCompound(0).getString("from").equals(a.getGameProfile().getName())
                    && history.getCompound(0).getString("to").equals(b.getGameProfile().getName()), "「〇〇から△△へ」が書き足されません");
            check(helper, data(helper, b).getGuild().hasTitle(lantern.title()), "受けついだ人に、称号がありません");
            check(helper, UniqueService.check(c, l, lantern) == UniqueService.Result.TRANSFERRED, "譲渡のみ可の品が、二度目に替わりません");
            ledger.forget(sword.id());
            ItemStack s = stack(sword.items().get(0));
            UniqueService.obtain(a, List.of(s), sword.id(), false);
            check(helper, UniqueService.check(b, s, sword) == UniqueService.Result.TRANSFERRED, "最初の一回の譲渡ができません");
            check(helper, UniqueService.check(c, s, sword) == UniqueService.Result.MISPLACED && b.getUUID().equals(ledger.holder(sword.id())),
                    "「最初の一回だけ」の品が、二度目にも替わります");
        } finally {
            ledger.forget(lantern.id());
            ledger.forget(sword.id());
            for (FakePlayer p : List.of(a, b, c)) {
                TitleService.revoke(p, lantern.title());
                TitleService.revoke(p, sword.title());
            }
        }
        helper.succeed();
    }

    /** 復元：管理者が台帳から作り直すと新しい番号。前の品は複製として消える。図鑑：未入手は「？？？」。 */
    @GameTest(template = EMPTY, batch = "unique_rules")
    public static void restoreAndCodex(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UniqueService.Ledger ledger = UniqueService.Ledger.get(server);
        UniqueService.Entry lantern = UniqueService.entry("festival_lantern");
        FakePlayer a = fake(helper.getLevel(), "ra");
        try {
            ledger.forget(lantern.id());
            ItemStack old = stack(lantern.items().get(0));
            UniqueService.obtain(a, List.of(old), lantern.id(), false);
            long first = ledger.record(lantern.id()).getLong("serial");
            check(helper, UniqueService.restore(a, lantern.id()) == 1 && ledger.record(lantern.id()).getLong("serial") != first,
                    "台帳から作り直すと、新しい番号になりません");
            check(helper, UniqueService.check(a, old, lantern) == UniqueService.Result.REMOVED && old.isEmpty(), "作り直す前の品が、消えません");
            // 12月7日（その19の3の5）：23章のユニークが、すべて品になった（おかえりのしおりも）。台帳にない名前で確かめる
            check(helper, UniqueService.restore(a, "no_such_unique") == 0, "台帳にないユニークが、作り直せます");
            boolean unknown = false;
            boolean known = false;
            for (Tag t : UniqueService.codex(server)) {
                CompoundTag one = (CompoundTag) t;
                unknown |= "？？？".equals(one.getString("name")) && one.getString("holder").isEmpty();
                known |= one.getString("holder").equals(a.getGameProfile().getName());
            }
            check(helper, unknown && known, "図鑑：未入手が「？？？」か、持ち主が出ません");
        } finally {
            ledger.forget(lantern.id());
            TitleService.revoke(a, lantern.title());
            a.getInventory().clearContent();
        }
        helper.succeed();
    }

    /** 零の欠片：結び直した相手が一番多い人（同じなら回数）。零位は1回の戦闘につき1回。 */
    @GameTest(template = EMPTY, batch = "unique_zero")
    public static void zeroShard(GameTestHelper helper) {
        UUID x = UUID.randomUUID();
        UUID y = UUID.randomUUID();
        UUID z = UUID.randomUUID();
        Map<UUID, Set<UUID>> partners = new LinkedHashMap<>();
        partners.put(x, new LinkedHashSet<>(List.of(y, z)));
        partners.put(y, new LinkedHashSet<>(List.of(x)));
        partners.put(z, new LinkedHashSet<>(List.of(x, y)));
        Map<UUID, Integer> counts = Map.of(x, 3, y, 1, z, 5);
        check(helper, z.equals(ZeroShardService.top(partners, counts)), "結び直した相手が同じとき、回数の多い人になりません");
        check(helper, ZeroShardService.top(new LinkedHashMap<>(), Map.of()) == null, "だれとも結び直していないのに、渡る人がいます");
        FakePlayer p = fake(helper.getLevel(), "zero");
        PlayerData data = data(helper, p);
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(p).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        ICurioStacksHandler charm = handler.getCurios().get(AccessorySlot.CHARM.curiosId());
        try {
            charm.getStacks().setStackInSlot(0, zeroShard());
            GearEffects.clearZeroGuard(p.getUUID());
            long now = helper.getLevel().getGameTime();
            data.markCombat(now - 100000L);
            check(helper, GearEffects.zeroGuard(p, data, now), "零位が、戦いの最初の攻撃を無効にしません");
            check(helper, !GearEffects.zeroGuard(p, data, now + 20L), "零位が、同じ戦いで2度効きます");
            long later = now + 20L + ServerConfig.OUT_OF_COMBAT_SECONDS.get() * 20L + 40L;
            check(helper, GearEffects.zeroGuard(p, data, later), "戦いが終わって次の戦いでも、零位が効きません");
        } finally {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            GearEffects.clearZeroGuard(p.getUUID());
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static ItemStack zeroShard() {
        return stack(ZeroShardService.ITEM);
    }

    private static ItemStack stack(ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static PlayerData data(GameTestHelper helper, FakePlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        check(helper, data != null, "自動テストの人に、記録がありません");
        return data;
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "amu_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-unique:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(0.5, 64.0, 0.5, 0.0F, 0.0F);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
