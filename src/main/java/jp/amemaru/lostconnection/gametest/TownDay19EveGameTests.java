package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessorySlot;
import jp.amemaru.lostconnection.economy.MarketService;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.guild.BondService;
import jp.amemaru.lostconnection.item.LightService;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.PlayerStory;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.FestivalLanternItem;
import jp.amemaru.lostconnection.town.FestivalService;
import jp.amemaru.lostconnection.town.NoaFeatherService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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
 * 12月7日：19日目の決戦前夜（Phase 8 その18の2の2つ目。{@code docs/phase8_town19.md}）。
 *
 * <ul>
 *   <li>{@link #eveDialogues}：前夜祭のNPCめぐり（リリア・ドラン・セレナ・エルネスト・ノア）。確定の言葉がそのまま入っている・19日目の前夜祭
 *       のあいだだけ・一人一度・リリアは親密度5で母の話・まだ出さない言葉がない</li>
 *   <li>{@link #noaFeather}：ノアとの親密度の台帳（一番高い人：段階・先に5に達した人・点）・羽根を受け取る人の会話・羽根は一人に一つ
 *       （取引不可）・おひらきのときに、いない人には預かる</li>
 *   <li>{@link #festivalLantern}：祭りの灯籠（盛り上げのいちばん多い人・一つだけ・手渡しできるが露店には出せない・地上でだけ灯り）</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownDay19EveGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final ResourceLocation LILIA = AmemaruMod.id("lilia");
    private static final ResourceLocation DORAN = AmemaruMod.id("doran");
    private static final ResourceLocation SERENA = AmemaruMod.id("serena");
    private static final ResourceLocation ERNESTO = AmemaruMod.id("ernesto");
    private static final ResourceLocation NOA = AmemaruMod.id("noa");
    private static final List<String> NG = List.of("リリア？ おかえり", "ただいま", "呼び声に、応えて", "率いる", "指揮", "金槌に三つ目", "消せません",
            "NULLの心", "切り離された", "NULLの一部");

    private TownDay19EveGameTests() {
    }

    @GameTest(template = EMPTY, batch = "town19_eve")
    public static void eveDialogues(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        FakePlayer player = fake(helper, "eve_a");
        PlayerData data = setup(player);
        int oldOpening = data.getStory().opening();
        ResourceLocation oldJob = data.getCombatJob();
        List<ResourceLocation> flags = List.of(FestivalService.FLAG, AmemaruMod.id("story/lilia_eve_seen"), AmemaruMod.id("story/doran_eve_seen"),
                AmemaruMod.id("story/serena_eve_seen"), AmemaruMod.id("story/ernesto_eve_seen"), NoaFeatherService.EVE_SEEN,
                NoaFeatherService.CANDIDATE);
        try {
            // 確定の言葉
            check(hasLine("lilia/eve", "明日も、ちゃんと『おかえりなさい』って言わせてくださいね")
                    && hasLine("lilia/eve_mother", "明日も、ちゃんと『おかえりなさい』って言わせてくださいね")
                    && hasLine("doran/eve", "傷つくのが怖ぇなら、最初から打たなきゃいい。……でもオレは、また打つ")
                    && hasLine("serena/eve", "明日は、わたくしも祈ります。結界を支えるのは、街のみんなです")
                    && hasLine("noa/eve", "……覚えてる？　最初に会った日のこと") && hasLine("noa/eve_feather", "……覚えてる？　最初に会った日のこと"),
                    "決戦前夜の会話に、確定の言葉がそのまま入っていません");
            check(hasLine("lilia/eve_mother", "母は、わたしのことを覚えていません。だから毎朝、『はじめまして』って挨拶してから、ここに来るんです"),
                    "親密度5のリリアが、母のことを自分から話しません");
            // まだ出さない言葉
            for (String id : List.of("lilia/eve", "lilia/eve_mother", "doran/eve", "serena/eve", "ernesto/eve", "noa/eve", "noa/eve_feather")) {
                DialogueDef def = DialogueDefs.get(AmemaruMod.id(id));
                check(def != null, "会話 " + id + " がありません");
                for (DialogueDef.Node node : def.nodes().values()) {
                    for (String word : NG) {
                        check(!node.text().contains(word), id + " に、まだ出さない言葉「" + word + "」があります");
                    }
                }
            }
            // 19日目の前夜祭のあいだだけ・一人一度（サーバーの前夜祭の印も消しておく）
            FestivalService.reset(server);
            data.getStory().setOpening(PlayerStory.OPENING_DONE);
            data.setCombatJob(AmemaruMod.id("knight"));
            flags.forEach(data.getStory()::remove);
            BondService.set(player, LILIA, 0);
            progression.setDay(19);
            for (ResourceLocation npc : List.of(LILIA, DORAN, SERENA, ERNESTO)) {
                DialogueDef before = DialogueDefs.choose(player, npc);
                check(before == null || !before.id().getPath().endsWith("/eve"), npc + "：前夜祭の前に、決戦前夜の会話が出ます");
            }
            data.getStory().add(FestivalService.FLAG);
            for (ResourceLocation npc : List.of(LILIA, DORAN, SERENA, ERNESTO)) {
                DialogueDef eve = DialogueDefs.choose(player, npc);
                check(eve != null && eve.id().equals(AmemaruMod.id(npc.getPath() + "/eve")),
                        npc + "：19日目の前夜祭に、決戦前夜の会話になりません：" + (eve == null ? null : eve.id()));
            }
            progression.setDay(20);
            DialogueDef day20 = DialogueDefs.choose(player, DORAN);
            check(day20 == null || !day20.id().getPath().equals("doran/eve"), "20日目にも、ドランの決戦前夜の会話が出ます");
            progression.setDay(19);
            BondService.set(player, LILIA, 300);
            DialogueDef mother = DialogueDefs.choose(player, LILIA);
            check(mother != null && mother.id().equals(AmemaruMod.id("lilia/eve_mother")), "親密度5で、リリアが母の話をしません："
                    + (mother == null ? null : mother.id()));
            data.getStory().add(AmemaruMod.id("story/lilia_eve_seen"));
            DialogueDef again = DialogueDefs.choose(player, LILIA);
            check(again == null || !again.id().getPath().startsWith("lilia/eve"), "リリアの決戦前夜の会話が、二度出ます");
        } finally {
            FestivalService.reset(server);
            progression.setDay(originalDay);
            data.getStory().setOpening(oldOpening);
            data.setCombatJob(oldJob);
            flags.forEach(data.getStory()::remove);
            BondService.set(player, LILIA, 0);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town19_eve")
    public static void noaFeather(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        StoryState state = StoryState.get(server);
        boolean hadGate = state.has(AmemaruMod.id("ch4/core_gate"));
        FakePlayer top = fake(helper, "noa_top");
        FakePlayer other = fake(helper, "noa_other");
        PlayerData topData = setup(top);
        PlayerData otherData = setup(other);
        NoaFeatherService.Ledger ledger = NoaFeatherService.Ledger.get(server);
        try {
            ledger.clear();
            state.remove(NoaFeatherService.GIVEN);
            for (FakePlayer p : List.of(top, other)) {
                p.getInventory().clearContent();
            }
            List.of(topData, otherData).forEach(d -> {
                d.getStory().remove(NoaFeatherService.EVE_SEEN);
                d.getStory().remove(NoaFeatherService.CANDIDATE);
                d.getStory().remove(NoaFeatherService.HOLDER_FLAG);
            });
            // 一番高い人：段階が高い順・同じ（5）なら先に5に達した人・点の多い人
            UUID early = UUID.nameUUIDFromBytes("amemaru-gametest:noa_early".getBytes(StandardCharsets.UTF_8));
            ledger.record(other.getUUID(), "other", 5, 300, 2000L);
            ledger.record(early, "early", 4, 240, 1000L);
            ledger.record(top.getUUID(), "top", 5, 260, 1000L);
            check(ledger.top() != null && ledger.top().who().equals(top.getUUID()), "段階が同じ5なら、先に5に達した人が一番になりません："
                    + ledger.top());
            ledger.record(top.getUUID(), "top", 5, 270, 5000L);
            NoaFeatherService.Bond kept = ledger.bond(top.getUUID());
            check(kept != null && kept.reachedTop() == 1000L && kept.points() == 270, "5に達した時刻が、あとから書きかわります");
            // 親密度が変わると台帳に書かれる（BondService から）
            NoaFeatherService.setTestRecords(true);
            BondService.set(other, NOA, 120);
            NoaFeatherService.Bond written = ledger.bond(other.getUUID());
            check(written != null && written.stage() == BondService.stage(otherData, NOA) && written.points() == 120
                    && written.reachedTop() == 2000L, "ノアとの親密度が変わっても、台帳に書かれません：" + written);
            NoaFeatherService.setTestRecords(false);
            // 19日目（中枢の扉が開いた）：一番高い人だけが、羽根を受け取る会話になる
            progression.setDay(18);
            check(!NoaFeatherService.eveOpen(server), "18日目に、ノアの決戦前夜の言葉が聞けます");
            progression.setDay(19);
            state.add(AmemaruMod.id("ch4/core_gate"));
            check(NoaFeatherService.eveOpen(server), "19日目、中枢の扉が開いたあとに、ノアの決戦前夜の言葉が聞けません");
            NoaFeatherService.refreshCandidate(top);
            NoaFeatherService.refreshCandidate(other);
            check(topData.getStory().has(NoaFeatherService.CANDIDATE) && !otherData.getStory().has(NoaFeatherService.CANDIDATE),
                    "一番高い人だけに、羽根を受け取る印が付きません");
            DialogueDef topEve = DialogueDefs.choose(top, NOA);
            DialogueDef otherEve = DialogueDefs.choose(other, NOA);
            check(topEve != null && topEve.id().equals(NoaFeatherService.EVE_FEATHER) && otherEve != null
                    && otherEve.id().equals(NoaFeatherService.EVE), "ノアの決戦前夜の会話が、羽根を受け取る人とほかの人で分かれません："
                    + (topEve == null ? null : topEve.id()) + "・" + (otherEve == null ? null : otherEve.id()));
            // 羽根：一番高い人にだけ・一つだけ・取引不可
            check(!NoaFeatherService.offer(other), "一番高い人でないのに、羽根を受け取りました");
            check(NoaFeatherService.offer(top) && ledger.given() && top.getUUID().equals(ledger.holder()) && state.has(NoaFeatherService.GIVEN)
                    && topData.getStory().has(NoaFeatherService.HOLDER_FLAG), "一番高い人が、羽根を受け取りません");
            ItemStack feather = find(top, NoaFeatherService.ITEM);
            CompoundTag own = feather.getTagElement(NoaFeatherService.TAG);
            check(!feather.isEmpty() && GearData.isBound(feather) && own != null && "amg_noa_top".equals(own.getString("holder"))
                    && own.getInt("day") == 19, "羽根が、取引できない品（受け取った人の名前と日）になっていません");
            check(!NoaFeatherService.offer(top) && !NoaFeatherService.give(other, otherData, true), "羽根が二つ渡ります");
            // おひらきのときに、まだ渡っていなければ一番高い人へ（いなければ預かる）
            ledger.clear();
            state.remove(NoaFeatherService.GIVEN);
            ledger.record(early, "early", 5, 250, 10L);
            NoaFeatherService.onFestivalEnd(server);
            check(!ledger.given(), "いない人なのに、羽根が渡ったことになりました");
            // 23章の定義：留め具・ユニーク・導き（パーティの仲間の輪郭）
            Item item = ForgeRegistries.ITEMS.getValue(NoaFeatherService.ITEM);
            AccessoryDef def = item == null ? null : AccessoryDefs.get(item);
            check(def != null && def.slot() == AccessorySlot.CLASP && def.rarity() == Rarity.UNIQUE && def.effects().stream()
                    .anyMatch(e -> e.type() == SpecialEffect.Type.PARTY_SIGHT && e.percent() == 64), "天門の羽根の定義（留め具・ユニーク・導き）がちがいます");
        } finally {
            NoaFeatherService.setTestRecords(false);
            BondService.set(other, NOA, 0);
            ledger.clear();
            state.remove(NoaFeatherService.GIVEN);
            if (!hadGate) {
                state.remove(AmemaruMod.id("ch4/core_gate"));
            }
            progression.setDay(originalDay);
            for (FakePlayer p : List.of(top, other)) {
                p.getInventory().clearContent();
            }
            List.of(topData, otherData).forEach(d -> {
                d.getStory().remove(NoaFeatherService.EVE_SEEN);
                d.getStory().remove(NoaFeatherService.CANDIDATE);
                d.getStory().remove(NoaFeatherService.HOLDER_FLAG);
            });
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town19_eve")
    public static void festivalLantern(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper, "lantern_a");
        FakePlayer b = fake(helper, "lantern_b");
        setup(a);
        setup(b);
        try {
            FestivalService.reset(server);
            a.getInventory().clearContent();
            b.getInventory().clearContent();
            check(FestivalService.start(server, 0, true), "前夜祭がひらきません");
            FestivalService.cheer(a, 10);
            FestivalService.cheer(b, 3);
            FestivalService.Ledger ledger = FestivalService.Ledger.get(server);
            check(ledger.ranking().get(0).getKey().equals(a.getUUID()), "盛り上げの順がちがいます");
            check(FestivalService.awardLantern(server, a) && ledger.lanternGiven() && "amg_lantern_a".equals(ledger.lanternName()),
                    "祭りの灯籠を贈れません");
            ItemStack lantern = find(a, AmemaruMod.id("festival_lantern"));
            CompoundTag own = lantern.getTagElement(FestivalLanternItem.TAG);
            check(lantern.getItem() instanceof FestivalLanternItem && own != null && "amg_lantern_a".equals(own.getString("holder")),
                    "祭りの灯籠の品（贈られた人の名前）がちがいます");
            check(!GearData.isBound(lantern) && MarketService.untradeable(lantern) != null,
                    "祭りの灯籠が、手渡しできない品か、露店に出せる品になっています（譲渡のみ）");
            check(!FestivalService.awardLantern(server, b) && find(b, AmemaruMod.id("festival_lantern")).isEmpty(), "祭りの灯籠が二つ贈られます");
            // 手に持つと、地上では灯り（手提げランタンより暗い）
            a.setItemInHand(InteractionHand.MAIN_HAND, lantern.copy());
            check(LightService.lanternLevel(a) == FestivalLanternItem.LIGHT && FestivalLanternItem.LIGHT < LightService.LANTERN_LEVEL,
                    "祭りの灯籠を持っても、地上で灯りになりません：" + LightService.lanternLevel(a));
            a.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            check(LightService.lanternLevel(a) == 0, "灯籠を持っていないのに、灯りになります");
            check(FestivalService.stop(server) && ledger.lanternGiven() && "amg_lantern_a".equals(ledger.lanternName()),
                    "おひらきで、祭りの灯籠が贈りなおされました");
        } finally {
            FestivalService.reset(server);
            a.getInventory().clearContent();
            b.getInventory().clearContent();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static boolean hasLine(String dialogue, String line) {
        DialogueDef def = DialogueDefs.get(AmemaruMod.id(dialogue));
        return def != null && def.nodes().values().stream().anyMatch(n -> line.equals(n.text()));
    }

    private static ItemStack find(ServerPlayer player, ResourceLocation id) {
        for (ItemStack s : player.getInventory().items) {
            if (!s.isEmpty() && id.equals(ForgeRegistries.ITEMS.getKey(s.getItem()))) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    private static PlayerData setup(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, 70);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amg_" + name;
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("amemaru-gametest-town19-eve:" + name).getBytes(StandardCharsets.UTF_8)),
                full.substring(0, Math.min(16, full.length())));
        FakePlayer player = FakePlayerFactory.get(level, profile);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
