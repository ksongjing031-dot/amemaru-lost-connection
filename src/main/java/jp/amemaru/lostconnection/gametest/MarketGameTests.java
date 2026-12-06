package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.economy.EconomyLog;
import jp.amemaru.lostconnection.economy.MarketData;
import jp.amemaru.lostconnection.economy.MarketService;
import jp.amemaru.lostconnection.economy.MarketStalls;
import jp.amemaru.lostconnection.economy.StorageData;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Phase 6 のフリーマーケット：出品（値段の幅・手数料・出せない品）・買う（一度に処理・自分の出品は買えない・値段が変わったら断る）・
 * 売上の受け取り・出品の上限・露店（借りる・ひとりひとつ・露店で買うと手数料が半分）・相場の変動・期限。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MarketGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final MarketService.Access EXCHANGE = new MarketService.Access(true, false, 0);
    private static final MarketService.Access BOOTH = new MarketService.Access(true, true, 0);

    private MarketGameTests() {
    }

    /**
     * 出品：1個の値段は相場の50〜200%、出品の手数料2%（切り上げ）。結晶果・光のかけら・取引不可の印の品は出せない。
     * 買う：値段が変わっていたら断る。払う（手数料5%は回収、残りは売り手への移動）・品は受け取り箱へ・売上に入る、を一度に。
     * 同じ出品は2回買えない。自分の出品は買えない。売上は「受け取る」で所持金に入る（2回目はなし）。
     */
    @GameTest(template = EMPTY)
    public static void marketListBuyCollect(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerConfig.overrideForTest(ServerConfig.MARKET_OPEN_DAY, 1);
        FakePlayer seller = fake(helper, "mkt_seller");
        FakePlayer buyer = fake(helper, "mkt_buyer");
        try {
            MarketData market = MarketData.get(server);
            clear(server, seller, buyer);
            PlayerData sd = data(helper, seller);
            PlayerData bd = data(helper, buyer);
            Wallet.set(seller, sd, 100, "gametest");
            Wallet.set(buyer, bd, 1000, "gametest");
            boolean free = MarketService.freeListingDay(server);
            EconomyLog log = EconomyLog.get(server);
            int day = ProgressionData.currentDay(server);
            long moved = log.day(day).moved();

            Item moss = item("moss_iron");
            seller.getInventory().items.set(0, new ItemStack(moss, 5));
            check(helper, MarketService.list(seller, EXCHANGE, 0, 5, 81, "amemaru:moss_iron") == MarketService.Result.OUT_OF_RANGE,
                    "相場（40）の200%を超える値段で出品できました");
            check(helper, MarketService.list(seller, EXCHANGE, 0, 5, 19, "amemaru:moss_iron") == MarketService.Result.OUT_OF_RANGE,
                    "相場（40）の50%より安い値段で出品できました");
            check(helper, MarketService.list(seller, EXCHANGE, 0, 5, 40, "amemaru:ancient_stone") == MarketService.Result.INVALID,
                    "枠の品と違う品の名前で出品できました");
            check(helper, MarketService.list(seller, EXCHANGE, 0, 5, 40, "amemaru:moss_iron") == MarketService.Result.OK,
                    "苔鉄を相場で出品できません");
            long fee = free ? 0 : 4;
            check(helper, sd.getKnots() == 100 - fee && seller.getInventory().items.get(0).isEmpty(),
                    "出品の手数料（2%）か、持ち物から品が抜けていません：" + sd.getKnots());
            check(helper, market.listingsOf(seller.getUUID()).size() == 1, "出品が台帳にありません");
            long id = market.listingsOf(seller.getUUID()).get(0).id;

            seller.getInventory().items.set(1, new ItemStack(item("crystal_fruit_crimson")));
            check(helper, MarketService.list(seller, EXCHANGE, 1, 1, 30, "amemaru:crystal_fruit_crimson") == MarketService.Result.UNTRADEABLE,
                    "結晶果が出品できました");
            seller.getInventory().items.set(1, new ItemStack(item("light_shard")));
            check(helper, MarketService.list(seller, EXCHANGE, 1, 1, 100, "amemaru:light_shard") == MarketService.Result.UNTRADEABLE,
                    "クエストの品（光のかけら）が出品できました");
            seller.getInventory().items.set(1, GearData.bind(new ItemStack(item("ancient_stone_sword"))));
            check(helper, MarketService.list(seller, EXCHANGE, 1, 1, 500, "amemaru:ancient_stone_sword") == MarketService.Result.UNTRADEABLE,
                    "取引不可の印の装備が出品できました");
            seller.getInventory().items.set(1, ItemStack.EMPTY);

            check(helper, MarketService.buy(buyer, EXCHANGE, id, 39, 0) == MarketService.Result.PRICE_CHANGED && bd.getKnots() == 1000,
                    "見ていた値段と違うのに買えました");
            check(helper, MarketService.buy(buyer, MarketService.Access.NONE, id, 40, 0) == MarketService.Result.NO_ACCESS,
                    "手帳も小屋もないのに買えました");
            check(helper, MarketService.buy(seller, EXCHANGE, id, 40, 0) == MarketService.Result.OWN, "自分の出品を買えました");
            check(helper, MarketService.buy(buyer, EXCHANGE, id, 40, 0) == MarketService.Result.OK, "買えません");
            check(helper, bd.getKnots() == 800, "買ったあとの所持金が違います：" + bd.getKnots());
            check(helper, MarketService.buy(buyer, EXCHANGE, id, 40, 0) == MarketService.Result.NOT_FOUND && bd.getKnots() == 800,
                    "同じ出品を2回買えました");
            StorageData.Box box = StorageData.get(server).peek(buyer.getUUID());
            check(helper, box != null && box.received().stream().anyMatch(s -> s.is(moss) && s.getCount() == 5),
                    "買った品が受け取り箱に届いていません");
            check(helper, market.proceeds(seller.getUUID()) == 190, "売上が、手数料5%を引いた190ではありません：" + market.proceeds(seller.getUUID()));
            check(helper, log.day(day).moved() - moved == 190, "売り手への移動が記録されていません");
            check(helper, !market.trades("amemaru:moss_iron").isEmpty() && market.trades("amemaru:moss_iron").get(0).unitPrice() == 40,
                    "取引が記録されていません");

            check(helper, MarketService.collect(seller, EXCHANGE) == MarketService.Result.OK && sd.getKnots() == 100 - fee + 190,
                    "売上を受け取れないか、所持金が違います：" + sd.getKnots());
            check(helper, MarketService.collect(seller, EXCHANGE) == MarketService.Result.NOTHING, "売上を2回受け取れました");
            check(helper, market.history(seller.getUUID()).get(0).kind() == MarketData.Kind.COLLECTED
                    && market.history(buyer.getUUID()).get(0).kind() == MarketData.Kind.BOUGHT, "履歴が残っていません");
        } finally {
            ServerConfig.overrideForTest(ServerConfig.MARKET_OPEN_DAY, null);
            clear(server, seller, buyer);
        }
        helper.succeed();
    }

    /**
     * 12月5日のご要望「品物との交換」：苔鉄5個（相場200）を古代石20個（相場200）と交換で出品する。求める品に装備・同じ品・4種類・
     * 相場の幅（50〜200%）の外は断る。買う人の持ち物に足りなければ断り、そろえば取って、品は受け取り箱へ。売り手は「受け取る」で
     * 求めた品を持ち物に受け取る。手数料は出品のときの2%だけ。
     */
    @GameTest(template = EMPTY)
    public static void marketBarterListBuyCollect(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerConfig.overrideForTest(ServerConfig.MARKET_OPEN_DAY, 1);
        FakePlayer seller = fake(helper, "mkt_bseller");
        FakePlayer buyer = fake(helper, "mkt_bbuyer");
        try {
            MarketData market = MarketData.get(server);
            clear(server, seller, buyer);
            PlayerData sd = data(helper, seller);
            Wallet.set(seller, sd, 100, "gametest");
            boolean free = MarketService.freeListingDay(server);
            Item moss = item("moss_iron");
            Item stone = item("ancient_stone");
            seller.getInventory().items.set(0, new ItemStack(moss, 5));
            long mossRef = MarketService.reference(server, new ItemStack(moss));
            long stoneRef = MarketService.reference(server, new ItemStack(stone));
            int stones = (int) Math.max(1, Math.round(mossRef * 5.0 / stoneRef));
            check(helper, MarketService.listBarter(seller, EXCHANGE, 0, 5, "amemaru:moss_iron",
                    List.of(new MarketData.Need(AmemaruMod.id("ancient_stone_sword"), 1))) == MarketService.Result.BARTER_ITEM,
                    "装備を求める品にできました");
            check(helper, MarketService.listBarter(seller, EXCHANGE, 0, 5, "amemaru:moss_iron",
                    List.of(new MarketData.Need(AmemaruMod.id("moss_iron"), 5))) == MarketService.Result.BARTER_ITEM,
                    "出す品と同じ品を求められました");
            check(helper, MarketService.listBarter(seller, EXCHANGE, 0, 5, "amemaru:moss_iron",
                    List.of(new MarketData.Need(AmemaruMod.id("ancient_stone"), 1), new MarketData.Need(AmemaruMod.id("antidote"), 1),
                            new MarketData.Need(AmemaruMod.id("aurora_ice"), 1), new MarketData.Need(AmemaruMod.id("alarm_lens"), 1)))
                    == MarketService.Result.BARTER_ITEM, "求める品を4種類にできました");
            check(helper, MarketService.listBarter(seller, EXCHANGE, 0, 5, "amemaru:moss_iron",
                    List.of(new MarketData.Need(AmemaruMod.id("ancient_stone"), stones * 3))) == MarketService.Result.BARTER_RANGE,
                    "相場の200%を超える交換で出品できました");
            check(helper, MarketService.listBarter(seller, EXCHANGE, 0, 5, "amemaru:moss_iron",
                    List.of(new MarketData.Need(AmemaruMod.id("ancient_stone"), stones))) == MarketService.Result.OK,
                    "苔鉄を古代石との交換で出品できません");
            long fee = free ? 0 : Math.max(1, (long) Math.ceil(mossRef * 5 * 0.02));
            check(helper, sd.getKnots() == 100 - fee && seller.getInventory().items.get(0).isEmpty(),
                    "交換の出品の手数料（2%）か、持ち物から品が抜けていません：" + sd.getKnots());
            MarketData.Listing listing = market.listingsOf(seller.getUUID()).get(0);
            check(helper, listing.isBarter() && listing.unitPrice == 0 && listing.barter.get(0).count() == stones, "交換の出品になっていません");

            check(helper, MarketService.buy(buyer, EXCHANGE, listing.id, 0, 0) == MarketService.Result.MISSING, "求める品がないのに買えました");
            buyer.getInventory().items.set(3, new ItemStack(stone, Math.min(64, stones)));
            if (stones > 64) {
                buyer.getInventory().items.set(4, new ItemStack(stone, stones - 64));
            }
            buyer.getInventory().items.set(5, new ItemStack(stone, 2));
            check(helper, MarketService.buy(buyer, EXCHANGE, listing.id, 0, 0) == MarketService.Result.OK, "求める品がそろっているのに買えません");
            check(helper, MarketService.barterCount(buyer.getInventory(), stone) == 2, "求める品が、ちょうどの数だけ取られていません");
            StorageData.Box box = StorageData.get(server).peek(buyer.getUUID());
            check(helper, box != null && box.received().stream().anyMatch(st -> st.is(moss) && st.getCount() == 5), "交換した品が受け取り箱に届いていません");
            check(helper, market.owed(seller.getUUID()).size() == 1 && market.owed(seller.getUUID()).get(0).count() == stones,
                    "売り手の受け取る品になっていません");
            check(helper, market.proceeds(seller.getUUID()) == 0, "交換なのにノットの売上が入りました");

            check(helper, MarketService.collect(seller, EXCHANGE) == MarketService.Result.OK
                    && MarketService.barterCount(seller.getInventory(), stone) == stones && market.owed(seller.getUUID()).isEmpty(),
                    "交換の品を受け取れません");
            check(helper, MarketService.collect(seller, EXCHANGE) == MarketService.Result.NOTHING, "交換の品を2回受け取れました");
            check(helper, market.history(seller.getUUID()).get(0).kind() == MarketData.Kind.BARTER_COLLECTED
                    && market.history(buyer.getUUID()).get(0).kind() == MarketData.Kind.BARTER_BOUGHT, "交換の履歴が残っていません");
        } finally {
            ServerConfig.overrideForTest(ServerConfig.MARKET_OPEN_DAY, null);
            clear(server, seller, buyer);
        }
        helper.succeed();
    }

    /**
     * 12月5日のご要望「フィルター機能を細かく（名前・ステータス・通貨・レアリティ・役職）」：古代石の剣（ナイト・攻撃）・古代石の杖
     * （ウィザード・魔力）をノットで、苔鉄を交換で出品し、通貨・役職・ステータス・レアリティ・分類の木（武器の種類）で絞る。ほしい物は
     * その品の出品だけ。
     */
    @GameTest(template = EMPTY)
    public static void marketFiltersAndWishes(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerConfig.overrideForTest(ServerConfig.MARKET_OPEN_DAY, 1);
        FakePlayer seller = fake(helper, "mkt_fseller");
        FakePlayer viewer = fake(helper, "mkt_fviewer");
        try {
            MarketData market = MarketData.get(server);
            clear(server, seller, viewer);
            Wallet.set(seller, data(helper, seller), 1000, "gametest");
            Item sword = item("ancient_stone_sword");
            Item staff = item("ancient_stone_staff");
            Item moss = item("moss_iron");
            seller.getInventory().items.set(0, new ItemStack(sword));
            seller.getInventory().items.set(1, new ItemStack(staff));
            seller.getInventory().items.set(2, new ItemStack(moss, 5));
            long swordRef = MarketService.reference(server, new ItemStack(sword));
            long staffRef = MarketService.reference(server, new ItemStack(staff));
            check(helper, MarketService.list(seller, EXCHANGE, 0, 1, swordRef, "amemaru:ancient_stone_sword") == MarketService.Result.OK
                    && MarketService.list(seller, EXCHANGE, 1, 1, staffRef, "amemaru:ancient_stone_staff") == MarketService.Result.OK,
                    "剣と杖を出品できません");
            long mossValue = MarketService.reference(server, new ItemStack(moss)) * 5;
            long stoneRef = MarketService.reference(server, new ItemStack(item("ancient_stone")));
            check(helper, MarketService.listBarter(seller, EXCHANGE, 2, 5, "amemaru:moss_iron", List.of(new MarketData.Need(
                    AmemaruMod.id("ancient_stone"), (int) Math.max(1, Math.round((double) mossValue / stoneRef))))) == MarketService.Result.OK,
                    "苔鉄を交換で出品できません");
            long swordId = -1;
            long staffId = -1;
            long mossId = -1;
            for (MarketData.Listing l : market.listingsOf(seller.getUUID())) {
                if (l.item.is(sword)) {
                    swordId = l.id;
                } else if (l.item.is(staff)) {
                    staffId = l.id;
                } else if (l.item.is(moss)) {
                    mossId = l.id;
                }
            }
            Set<ResourceLocation> ids = Set.of(AmemaruMod.id("ancient_stone_sword"), AmemaruMod.id("ancient_stone_staff"),
                    AmemaruMod.id("moss_iron"));
            MarketService.Filter all = MarketService.Filter.of(MarketService.Category.ALL);
            check(helper, shows(server, viewer, all, ids, swordId, staffId, mossId), "絞らないのに、出品が出ません");
            MarketService.Filter barter = new MarketService.Filter(MarketService.Category.ALL, -1, MarketService.Currency.BARTER, 0, 0, 0, null, null, 0, false);
            check(helper, shows(server, viewer, barter, ids, mossId) && !shows(server, viewer, barter, ids, swordId), "通貨（交換）で絞れません");
            MarketService.Filter knots = new MarketService.Filter(MarketService.Category.ALL, -1, MarketService.Currency.KNOTS, 0, 0, 0, null, null, 0, false);
            check(helper, shows(server, viewer, knots, ids, swordId, staffId) && !shows(server, viewer, knots, ids, mossId), "通貨（ノット）で絞れません");
            MarketService.Filter knight = new MarketService.Filter(MarketService.Category.ALL, -1, MarketService.Currency.ALL, 0, 0, 0,
                    AmemaruMod.id("knight"), null, 0, false);
            check(helper, shows(server, viewer, knight, ids, swordId) && !shows(server, viewer, knight, ids, staffId)
                    && !shows(server, viewer, knight, ids, mossId), "役職（ナイト）で絞れません");
            MarketService.Filter attack = new MarketService.Filter(MarketService.Category.ALL, -1, MarketService.Currency.ALL, 0, 0, 0, null,
                    jp.amemaru.lostconnection.player.StatType.ATTACK, 1.0, false);
            check(helper, shows(server, viewer, attack, ids, swordId) && !shows(server, viewer, attack, ids, staffId), "ステータス（攻撃）で絞れません");
            MarketService.Filter legendary = new MarketService.Filter(MarketService.Category.ALL, -1, MarketService.Currency.ALL, 0, 0,
                    1 << jp.amemaru.lostconnection.equipment.Rarity.LEGENDARY.ordinal(), null, null, 0, false);
            MarketService.Filter common = new MarketService.Filter(MarketService.Category.ALL, -1, MarketService.Currency.ALL, 0, 0,
                    1 << jp.amemaru.lostconnection.equipment.Rarity.COMMON.ordinal(), null, null, 0, false);
            check(helper, shows(server, viewer, common, ids, swordId, staffId) && !shows(server, viewer, legendary, ids, swordId),
                    "レアリティで絞れません");
            MarketService.Filter swords = new MarketService.Filter(MarketService.Category.WEAPON,
                    jp.amemaru.lostconnection.item.WeaponKind.SWORD.ordinal(), MarketService.Currency.ALL, 0, 0, 0, null, null, 0, false);
            check(helper, shows(server, viewer, swords, ids, swordId) && !shows(server, viewer, swords, ids, staffId), "分類の木（片手剣）で絞れません");
            jp.amemaru.lostconnection.network.s2c.MarketPageS2C page = MarketService.page(server, viewer.getUUID(), knots, MarketService.Sort.CHEAP, 0,
                    ids, 0, 32);
            int weaponNode = MarketService.TREE.indexOf(new MarketService.Node(MarketService.Category.WEAPON, -1, 0, "screen.amemaru.market.category.weapon"));
            check(helper, weaponNode >= 0 && page.counts()[weaponNode] >= 2, "分類の木の件数（武器）が数えられていません");

            check(helper, MarketService.wish(viewer, EXCHANGE, "amemaru:ancient_stone_sword") == MarketService.Result.OK
                    && market.wishes(viewer.getUUID()).contains("amemaru:ancient_stone_sword"), "ほしい物に足せません");
            MarketService.Filter wish = new MarketService.Filter(MarketService.Category.ALL, -1, MarketService.Currency.ALL, 0, 0, 0, null, null, 0, true);
            check(helper, shows(server, viewer, wish, null, swordId) && !shows(server, viewer, wish, null, staffId), "ほしい物で絞れません");
            MarketService.wish(viewer, EXCHANGE, "amemaru:ancient_stone_sword");
            check(helper, market.wishes(viewer.getUUID()).isEmpty(), "ほしい物からはずせません");
        } finally {
            ServerConfig.overrideForTest(ServerConfig.MARKET_OPEN_DAY, null);
            clear(server, seller, viewer);
        }
        helper.succeed();
    }

    /** 絞りこみの一覧（32行）に、その出品がみな出るか。 */
    private static boolean shows(MinecraftServer server, ServerPlayer viewer, MarketService.Filter filter, @javax.annotation.Nullable Set<ResourceLocation> ids,
                                 long... listingIds) {
        jp.amemaru.lostconnection.network.s2c.MarketPageS2C page = MarketService.page(server, viewer.getUUID(), filter, MarketService.Sort.NEWEST, 0, ids, 0, 32);
        for (long id : listingIds) {
            if (page.rows().stream().noneMatch(r -> r.id() == id)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 出品の上限（20件、露店を借りていれば30件）。露店：小屋で借りる（ひとりひとつ・借りられている区画は借りられない・寄付で開く
     * 区画はまだ借りられない・店名の飾りの記号は消す）。露店で直接買うと、売り手の手数料が半分（2.5%）。返すと空く。
     */
    @GameTest(template = EMPTY)
    public static void marketLimitsAndStalls(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerConfig.overrideForTest(ServerConfig.MARKET_OPEN_DAY, 1);
        FakePlayer owner = fake(helper, "mkt_owner");
        FakePlayer other = fake(helper, "mkt_other");
        try {
            check(helper, MarketStalls.loader().errors().isEmpty() && MarketStalls.all().size() == 20 && MarketStalls.booth() != null,
                    "露店の区画（20）と小屋の定義が読めません：" + MarketStalls.loader().errors());
            MarketData market = MarketData.get(server);
            clear(server, owner, other);
            boolean expanded = market.expanded();
            market.setExpanded(false);
            PlayerData od = data(helper, owner);
            PlayerData xd = data(helper, other);
            Wallet.set(owner, od, 5000, "gametest");
            Wallet.set(other, xd, 5000, "gametest");
            int day = ProgressionData.currentDay(server);
            for (int i = 0; i < 20; i++) {
                market.add(owner.getUUID(), "amt_mkt_owner", new ItemStack(item("ancient_stone")), 10, day, 0, i);
            }
            owner.getInventory().items.set(0, new ItemStack(item("moss_iron"), 4));
            check(helper, MarketService.list(owner, EXCHANGE, 0, 4, 40, "amemaru:moss_iron") == MarketService.Result.LIMIT,
                    "20件を超えて出品できました");

            // 空いている区画を2つ（ほかの人が借りている区画があっても確かめられるように。CIの写真の世界では区画2が借りられている）
            int free = 0;
            int free2 = 0;
            for (int n = 1; n <= 12 && free2 == 0; n++) {
                if (market.stall(n) == null) {
                    if (free == 0) {
                        free = n;
                    } else {
                        free2 = n;
                    }
                }
            }
            check(helper, free > 0 && free2 > 0, "空いている区画が2つありません");
            check(helper, MarketService.rent(owner, EXCHANGE, free, "x") == MarketService.Result.TOO_FAR, "小屋でないのに借りられました");
            check(helper, MarketService.rent(owner, BOOTH, 13, "x") == MarketService.Result.STALL_CLOSED, "寄付で開く区画を借りられました");
            check(helper, MarketService.rent(owner, BOOTH, free, "テスト§c屋") == MarketService.Result.OK, "露店を借りられません");
            MarketData.StallRent rent = market.stall(free);
            check(helper, rent != null && rent.owner.equals(owner.getUUID()) && "テストc屋".equals(rent.name)
                    && rent.lastDay == day + ServerConfig.MARKET_STALL_DAYS.get() - 1, "借りた露店の記録が違います");
            check(helper, od.getKnots() == 5000 - ServerConfig.MARKET_STALL_RENT.get(), "借りる代金を払っていません");
            check(helper, MarketService.rent(owner, BOOTH, free2, "y") == MarketService.Result.HAS_STALL, "露店を2つ借りられました");
            check(helper, MarketService.rent(other, BOOTH, free, "z") == MarketService.Result.STALL_TAKEN, "借りられている区画を借りられました");
            check(helper, MarketService.extend(owner, BOOTH) == MarketService.Result.NOT_YET, "残りが1回分あるのに延ばせました");
            check(helper, MarketService.limit(server, owner.getUUID()) == 30, "露店を借りても出品の上限が30になりません");
            check(helper, MarketService.list(owner, EXCHANGE, 0, 4, 40, "amemaru:moss_iron") == MarketService.Result.OK,
                    "露店を借りたのに、21件目を出品できません");
            MarketData.Listing listing = market.listingsOf(owner.getUUID()).get(market.listingsOf(owner.getUUID()).size() - 1);

            MarketService.Access atStall = new MarketService.Access(true, false, free);
            MarketService.Access otherStall = new MarketService.Access(true, false, free2);
            check(helper, MarketService.buy(other, otherStall, listing.id, 40, free) == MarketService.Result.TOO_FAR,
                    "その露店にいないのに、露店で買えました");
            check(helper, MarketService.buy(other, atStall, listing.id, 40, free) == MarketService.Result.OK, "露店で買えません");
            check(helper, market.proceeds(owner.getUUID()) == 160 - 4, "露店で買ったときの手数料が半分（2.5%）ではありません："
                    + market.proceeds(owner.getUUID()));

            check(helper, MarketService.release(owner, BOOTH) == MarketService.Result.OK && market.stall(free) == null, "露店を返せません");
            check(helper, MarketService.limit(server, owner.getUUID()) == 20, "露店を返しても、出品の上限が30のままです");
            check(helper, "abcdefghijkl".equals(MarketService.cleanName("abcdefghijklmnop", "x"))
                    && "xの露店".equals(MarketService.cleanName("  ", "x")), "店名の長さの上限か、空の店名の扱いが違います");
            market.setExpanded(expanded);
        } finally {
            ServerConfig.overrideForTest(ServerConfig.MARKET_OPEN_DAY, null);
            clear(server, owner, other);
        }
        helper.succeed();
    }

    /**
     * 相場の変動：その日の取引が5件以上の品だけ、値段÷基準価格の中央値に向けて、1日±10%まで動く（4件では動かない）。
     * 期限：下がる日の来た出品は、品が出品者の受け取り箱に戻る。借りる日の過ぎた露店は空く。
     */
    @GameTest(template = EMPTY)
    public static void marketDriftAndExpiry(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer seller = fake(helper, "mkt_expire");
        String key = "amemaru:gametest_drift_item";
        MarketData market = MarketData.get(server);
        try {
            clear(server, seller, seller);
            market.setFactor(key, 1.0);
            int testDay = 9001;
            for (int i = 0; i < 4; i++) {
                market.recordTrade(key, new MarketData.Trade(testDay, 200, 1, 100));
            }
            MarketService.drift(server, market, testDay);
            check(helper, market.factor(key) == 1.0, "取引が4件で相場が動きました");
            market.recordTrade(key, new MarketData.Trade(testDay, 200, 1, 100));
            MarketService.drift(server, market, testDay);
            check(helper, Math.abs(market.factor(key) - 1.1) < 1.0E-9, "5件の取引で、相場が1日の上限（+10%）だけ動きません：" + market.factor(key));
            for (int i = 0; i < 5; i++) {
                market.recordTrade(key, new MarketData.Trade(testDay + 1, 105, 1, 100));
            }
            MarketService.drift(server, market, testDay + 1);
            check(helper, Math.abs(market.factor(key) - 1.05) < 1.0E-9, "相場が取引の中央値（105%）に向かいません：" + market.factor(key));

            int now = ProgressionData.currentDay(server);
            MarketData.Listing old = market.add(seller.getUUID(), "amt_mkt_expire", new ItemStack(item("moss_iron"), 3), 40, now - 3, now, 0);
            MarketData.Listing young = market.add(seller.getUUID(), "amt_mkt_expire", new ItemStack(item("moss_iron"), 2), 40, now, now + 3, 0);
            market.setStall(20, new MarketData.StallRent(seller.getUUID(), "amt_mkt_expire", "期限の店", now - 1));
            MarketService.expire(server, market, now);
            check(helper, market.listing(old.id) == null && market.listing(young.id) != null, "期限の来た出品だけが下がっていません");
            StorageData.Box box = StorageData.get(server).peek(seller.getUUID());
            check(helper, box != null && box.received().stream().anyMatch(s -> s.is(item("moss_iron")) && s.getCount() == 3),
                    "期限で下がった品が受け取り箱に戻っていません");
            check(helper, market.stall(20) == null, "借りる日の過ぎた露店が空いていません");
            check(helper, market.history(seller.getUUID()).stream().anyMatch(h -> h.kind() == MarketData.Kind.EXPIRED), "期限の履歴がありません");
        } finally {
            market.setFactor(key, 1.0);
            market.allTrades().remove(key);
            clear(server, seller, seller);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 小物

    /** 台帳と受け取り箱から、テストの人の分を消す（ほかのテストや遊ぶ人に残さない）。 */
    private static void clear(MinecraftServer server, ServerPlayer... players) {
        MarketData market = MarketData.get(server);
        for (ServerPlayer player : players) {
            UUID id = player.getUUID();
            for (MarketData.Listing listing : market.listingsOf(id)) {
                market.remove(listing.id);
            }
            market.takeProceeds(id);
            market.setOwed(id, List.of());
            for (String wish : market.wishes(id)) {
                market.toggleWish(id, wish);
            }
            int num = market.stallOf(id);
            if (num > 0) {
                market.setStall(num, null);
            }
            StorageData.Box box = StorageData.get(server).peek(id);
            if (box != null) {
                box.received().clear();
                StorageData.get(server).setDirty();
            }
            player.getInventory().clearContent();
            PlayerDataCapability.get(player).ifPresent(data -> Wallet.set(player, data, 0, "gametest"));
        }
    }

    private static Item item(String name) {
        return ModItems.MANIFEST.get(name).get();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amt_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest:" + name).getBytes(StandardCharsets.UTF_8));
        return FakePlayerFactory.get(level, new GameProfile(id, profileName));
    }

    private static PlayerData data(GameTestHelper helper, ServerPlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> {
            helper.fail("プレイヤーデータが付いていません");
            return new IllegalStateException("no player data");
        });
    }
}
