package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.economy.StorageData;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.network.s2c.GuildStashS2C;
import jp.amemaru.lostconnection.network.s2c.PartyStateS2C;
import jp.amemaru.lostconnection.party.GuildStashData;
import jp.amemaru.lostconnection.party.GuildStashMenu;
import jp.amemaru.lostconnection.party.GuildStashService;
import jp.amemaru.lostconnection.party.Party;
import jp.amemaru.lostconnection.party.PartyManager;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 12月22日：パーティの名前と、ギルドスタッシュ（パーティで使う共有の倉庫）の自動テスト。
 *
 * <p>テスト用の体（FakePlayer）はギルドの中にいないので、画面を開くところ（ギルドの中か）は確かめず、画面の中身・ページ・記録・
 * 解散のときの受け渡しを、画面の決まりと保存の形で確かめる。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GuildStashGameTests {
    private static final String EMPTY = "empty3x3x3";

    private GuildStashGameTests() {
    }

    /** パーティの名前：付けられるのはリーダーだけ、16字まで、空で消える、保存して読み直しても同じ、パーティの様子で届く。 */
    @GameTest(template = EMPTY)
    public static void partyNameByLeader(GameTestHelper helper) {
        FakePlayer a = fake(helper, "pname_a");
        FakePlayer b = fake(helper, "pname_b");
        cleanup(helper, a, b);
        try {
            check(helper, PartyService.rename(a, "雨宿り隊") == PartyService.RenameResult.NONE, "パーティに入っていないのに名前を付けられました");
            PartyService.invite(a, b);
            PartyService.accept(b, a.getUUID());
            Party party = PartyService.partyOf(a);
            check(helper, party != null && party.partyName().isEmpty(), "組んだばかりのパーティに名前があります");
            check(helper, PartyService.rename(b, "雨宿り隊") == PartyService.RenameResult.NOT_LEADER && party.partyName().isEmpty(),
                    "リーダーでない人が名前を付けられました");
            check(helper, PartyService.rename(a, "  雨宿り§c隊  ") == PartyService.RenameResult.OK && "雨宿り隊".equals(party.partyName()),
                    "リーダーが名前を付けられないか、飾りの記号・まわりの空白が残ります：" + party.partyName());
            check(helper, PartyService.rename(a, "あいうえおかきくけこさしすせそたち") == PartyService.RenameResult.TOO_LONG
                    && "雨宿り隊".equals(party.partyName()), "17字の名前を付けられました");
            check(helper, PartyService.rename(a, "あいうえおかきくけこさしすせそた") == PartyService.RenameResult.OK
                    && party.partyName().length() == 16, "16字の名前を付けられません");
            check(helper, PartyService.rename(a, "あいうえおかきくけこさしすせそた") == PartyService.RenameResult.SAME, "同じ名前で付け直しになりました");

            // 保存して読み直す・パーティの様子のパケット
            PartyManager loaded = PartyManager.load(PartyManager.get(helper.getLevel().getServer()).save(new CompoundTag()));
            Party copy = loaded.partyOf(b.getUUID());
            check(helper, copy != null && "あいうえおかきくけこさしすせそた".equals(copy.partyName()), "保存して読み直すと、パーティの名前が変わります");
            PartyStateS2C state = PartyService.buildState(b);
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            state.encode(buf);
            PartyStateS2C decoded = PartyStateS2C.decode(buf);
            check(helper, decoded.inParty() && "あいうえおかきくけこさしすせそた".equals(decoded.partyName()) && decoded.members().size() == 2,
                    "パーティの様子に、パーティの名前が載りません");

            check(helper, PartyService.rename(a, "") == PartyService.RenameResult.OK && party.partyName().isEmpty(), "空で決めても名前が消えません");
        } finally {
            cleanup(helper, a, b);
        }
        helper.succeed();
    }

    /** ギルドスタッシュ：27枠から、2人で同じ中身を見る、入れた・出したが記録に残る、並べ替え、保存して読み直す。 */
    @GameTest(template = EMPTY)
    public static void guildStashSharedAndLogged(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper, "stash_a");
        FakePlayer b = fake(helper, "stash_b");
        cleanup(helper, a, b);
        GuildStashMenu menuA = null;
        GuildStashMenu menuB = null;
        try {
            PartyService.invite(a, b);
            PartyService.accept(b, a.getUUID());
            Party party = PartyService.partyOf(a);
            check(helper, party != null, "パーティになっていません");
            GuildStashData data = GuildStashData.get(server);
            GuildStashData.Stash stash = data.stash(party.id());
            check(helper, stash.pages() == 1 && stash.capacity() == 27 && stash.used() == 0, "はじめのスタッシュが27枠ではありません");

            menuA = new GuildStashMenu(1, a.getInventory(), data, stash, party.id(), 0);
            menuB = new GuildStashMenu(2, b.getInventory(), data, stash, party.id(), 0);
            check(helper, menuA.slots.size() == 27 + 36 && menuA.pages() == 1, "スタッシュの画面の枠の数が違います：" + menuA.slots.size());

            // a が入れる（持ち物の1段目の左 = 画面の27番から、シフトクリック）
            a.getInventory().clearContent();
            b.getInventory().clearContent();
            a.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 12));
            menuA.clicked(27, 0, ClickType.QUICK_MOVE, a);
            check(helper, stash.get(0).is(Items.IRON_INGOT) && stash.get(0).getCount() == 12 && a.getInventory().getItem(9).isEmpty(),
                    "シフトクリックで、スタッシュに入りません");
            check(helper, menuB.getSlot(0).getItem().is(Items.IRON_INGOT), "ほかのメンバーの画面に、入れた品が出ません");

            // 手に取って戻すだけなら、記録に書かない
            menuA.clicked(0, 0, ClickType.PICKUP, a);
            menuA.clicked(0, 0, ClickType.PICKUP, a);
            check(helper, stash.get(0).getCount() == 12 && menuA.getCarried().isEmpty(), "手に取って戻した品が、元に戻りません");

            // b が5個出す（右クリックで半分＝6個を取り、1個戻す）
            menuB.clicked(0, 1, ClickType.PICKUP, b);
            menuB.clicked(0, 1, ClickType.PICKUP, b);
            check(helper, stash.get(0).getCount() == 7 && menuB.getCarried().getCount() == 5, "半分取って1個戻す、ができません：" + stash.get(0));
            b.getInventory().add(menuB.getCarried().copy());
            menuB.setCarried(ItemStack.EMPTY);

            // 画面を閉じると、記録に書く（新しい順）
            menuA.removed(a);
            menuA = null;
            menuB.removed(b);
            menuB = null;
            List<GuildStashData.LogEntry> log = stash.log();
            check(helper, log.size() == 2, "記録の数が違います：" + log);
            GuildStashData.LogEntry newest = log.get(0);
            GuildStashData.LogEntry oldest = log.get(1);
            check(helper, newest.name().equals(b.getGameProfile().getName()) && newest.delta() == -5 && newest.item().is(Items.IRON_INGOT)
                    && oldest.name().equals(a.getGameProfile().getName()) && oldest.delta() == 12,
                    "記録（だれが・何を・いくつ）が違います：" + log);

            // 並べ替え
            stash.set(20, new ItemStack(Items.IRON_INGOT, 60));
            stash.set(5, new ItemStack(Items.APPLE, 3));
            GuildStashService.sort(stash);
            check(helper, stash.get(0).is(Items.APPLE) && stash.get(1).is(Items.IRON_INGOT) && stash.get(1).getCount() == 64
                    && stash.get(2).getCount() == 3 && stash.get(20).isEmpty(), "並べ替えで、同じ品がまとまりません");

            // 保存して読み直す
            GuildStashData.Stash copy = GuildStashData.fromTag(data.save(new CompoundTag())).peek(party.id());
            check(helper, copy != null && copy.pages() == 1 && copy.get(1).getCount() == 64 && copy.log().size() == 2
                    && copy.log().get(0).delta() == -5 && copy.members().containsKey(a.getUUID()) == stash.members().containsKey(a.getUUID()),
                    "スタッシュを保存して読み直すと、中身か記録が変わります");

            // 一覧のパケット
            GuildStashS2C message = new GuildStashS2C(3, stash.items(), GuildStashService.nextPrice(1), GuildStashService.maxPages(), "名前",
                    List.of(new GuildStashS2C.Line(3, "amt_stash_a", new ItemStack(Items.IRON_INGOT), 12)));
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            message.encode(buf);
            GuildStashS2C decoded = GuildStashS2C.decode(buf);
            check(helper, decoded.items().size() == 27 && decoded.nextPrice() == 10_000 && decoded.maxPages() == 6 && "名前".equals(decoded.partyName())
                    && decoded.log().size() == 1 && decoded.log().get(0).delta() == 12, "スタッシュの一覧のパケットが、送ったとおりに読めません");
        } finally {
            if (menuA != null) {
                menuA.removed(a);
            }
            if (menuB != null) {
                menuB.removed(b);
            }
            a.getInventory().clearContent();
            b.getInventory().clearContent();
            cleanup(helper, a, b);
            // 解散で受け取り箱に届いた品を片づける
            StorageData storage = StorageData.get(server);
            storage.box(a.getUUID()).received().clear();
            storage.box(b.getUUID()).received().clear();
        }
        helper.succeed();
    }

    /** ページを増やす（値段・上限6ページ＝162枠）と、解散したら品が最後に残った人の受け取り箱に届く（いっぱいでも）。 */
    @GameTest(template = EMPTY)
    public static void guildStashExpandAndDisband(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper, "stashx_a");
        FakePlayer b = fake(helper, "stashx_b");
        cleanup(helper, a, b);
        PlayerData da = data(helper, a);
        StorageData.Box box = StorageData.get(server).box(a.getUUID());
        box.received().clear();
        GuildStashMenu menu = null;
        try {
            check(helper, GuildStashService.nextPrice(1) == 10_000 && GuildStashService.nextPrice(2) == 30_000
                    && GuildStashService.nextPrice(3) == 60_000 && GuildStashService.nextPrice(4) == 100_000
                    && GuildStashService.nextPrice(5) == 150_000 && GuildStashService.nextPrice(6) == -1 && GuildStashService.maxPages() == 6,
                    "ギルドスタッシュの値段か上限が違います");
            PartyService.invite(a, b);
            PartyService.accept(b, a.getUUID());
            Party party = PartyService.partyOf(a);
            check(helper, party != null, "パーティになっていません");
            UUID partyId = party.id();
            GuildStashData data = GuildStashData.get(server);
            GuildStashData.Stash stash = data.stash(partyId);
            menu = new GuildStashMenu(1, a.getInventory(), data, stash, partyId, 0);

            Wallet.set(a, da, 9_999, "gametest");
            check(helper, !menu.clickMenuButton(a, GuildStashMenu.BUTTON_EXPAND) || stash.pages() == 1, "足りないのにページが増えました");
            check(helper, stash.pages() == 1 && da.getKnots() == 9_999, "足りないのにノットが減りました");
            Wallet.set(a, da, 1_000_000, "gametest");
            for (int i = 0; i < 5; i++) {
                menu.clickMenuButton(a, GuildStashMenu.BUTTON_EXPAND);
            }
            check(helper, stash.pages() == 6 && stash.capacity() == 162 && da.getKnots() == 1_000_000 - 350_000 && menu.page() == 5,
                    "6ページ（162枠）にならないか、値段が違います：" + stash.pages() + "・" + da.getKnots());
            check(helper, GuildStashService.expand(a, stash, partyId) == GuildStashService.Result.MAX && stash.pages() == 6,
                    "上限をこえて増やせました");
            check(helper, menu.clickMenuButton(a, GuildStashMenu.BUTTON_PAGE + 2) && menu.page() == 2, "3ページ目に切り替わりません");
            menu.getSlot(4).set(new ItemStack(Items.DIAMOND, 9));
            check(helper, stash.get(27 * 2 + 4).is(Items.DIAMOND), "3ページ目の枠が、スタッシュの59番に対応していません");
            menu.clickMenuButton(a, GuildStashMenu.BUTTON_LOG);
            check(helper, menu.onLogPage() && !menu.getSlot(0).isActive() && !menu.getSlot(30).isActive(), "記録のページで、枠が隠れません");

            // 受け取り箱をいっぱいにしてから、解散（b が抜けて a だけ）
            for (int i = 0; i < 270; i++) {
                box.received().add(new ItemStack(Items.STICK));
            }
            stash.set(100, new ItemStack(Items.EMERALD, 3));
            PartyService.leave(b);
            check(helper, PartyService.partyOf(a) == null, "1人になっても解散していません");
            check(helper, data.peek(partyId) == null && stash.closed() && !menu.stillValid(a), "解散しても、スタッシュが残っています");
            boolean diamond = false;
            boolean emerald = false;
            for (ItemStack stack : box.received()) {
                diamond |= stack.is(Items.DIAMOND) && stack.getCount() == 9;
                emerald |= stack.is(Items.EMERALD) && stack.getCount() == 3;
            }
            check(helper, diamond && emerald && box.receivedCount() == 272, "解散したスタッシュの品が、残った人の受け取り箱に届きません："
                    + box.receivedCount());
            check(helper, !menu.getSlot(0).mayPlace(new ItemStack(Items.STONE)), "解散したスタッシュに、品を置けてしまいます");
        } finally {
            if (menu != null) {
                menu.removed(a);
            }
            box.received().clear();
            Wallet.set(a, da, 0, "gametest");
            cleanup(helper, a, b);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 小物

    private static void cleanup(GameTestHelper helper, FakePlayer... players) {
        PartyManager manager = PartyManager.get(helper.getLevel().getServer());
        for (FakePlayer player : players) {
            for (int i = 0; i < 8 && manager.partyOf(player.getUUID()) != null; i++) {
                PartyService.leave(player);
            }
        }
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
