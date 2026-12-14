package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.network.s2c.SceneS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.story.Conditions;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.DialogueManager;
import jp.amemaru.lostconnection.story.StoryAction;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.finale.EndingService;
import jp.amemaru.lostconnection.tower.finale.FinaleQuestion;
import jp.amemaru.lostconnection.tower.finale.FinaleRematch;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import jp.amemaru.lostconnection.tower.finale.FinaleSeverance;
import jp.amemaru.lostconnection.tower.finale.ZeroShardService;
import jp.amemaru.lostconnection.town.BattleDayService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 2回目からの最終決戦（12月14日。{@link FinaleRematch}）の自動テスト。ガルドに話して呼びかける・加わる・やめる・取りやめる、会話の条件の印、
 * 加わっていない人（決戦の札・20階・知らせ）、やめても1回目の決戦の印が残ること、称号とユニーク装備は一人一回、場面をとばせる印、
 * ガルドの会話。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FinaleRematchGameTests {
    private static final String EMPTY = "empty3x3x3";

    private FinaleRematchGameTests() {
    }

    /** 呼びかける（1回目の決戦のあとだけ）・加わる・やめる・取りやめる・待ち。会話の条件の印。加わっていない人の決戦の札と20階。 */
    @GameTest(template = EMPTY, batch = "finale_rematch", timeoutTicks = 200)
    public static void callJoinLeaveCancel(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        StoryState state = StoryState.get(server);
        boolean hadDone = state.has(EndingService.ENDING_DONE);
        boolean hadMusubi = state.has(FinaleSeverance.MUSUBI_DONE);
        clean(server);
        state.remove(EndingService.ENDING_DONE);
        state.remove(FinaleSeverance.MUSUBI_DONE);
        FinaleRematch.skipBuildCheckForTest(true);
        FinaleRematch.resetCooldownForTest();
        FakePlayer a = fake(helper.getLevel(), "a");
        FakePlayer b = fake(helper.getLevel(), "b");
        FakePlayer c = fake(helper.getLevel(), "c");
        try {
            check(FinaleRematch.check(server) == FinaleRematch.Result.NOT_YET && FinaleRematch.start(a, 1) == FinaleRematch.Result.NOT_YET,
                    "1回目の決戦が終わる前に、もう一度の決戦を呼びかけられます");
            check(!flag(a, "menu"), "1回目の決戦の前に、ガルドの「もう一度の決戦」が出ます");
            state.add(EndingService.ENDING_DONE);
            check(FinaleRematch.check(server) == FinaleRematch.Result.OK && flag(a, "available") && flag(a, "menu"),
                    "1回目の決戦のあとなのに、呼びかけられません");
            check(FinaleRematch.start(a, 0) == FinaleRematch.Result.BAD_MINUTES && FinaleRematch.start(a, 11) == FinaleRematch.Result.BAD_MINUTES,
                    "出陣までの分が、1〜10分の外でも呼びかけられます");
            check(FinaleRematch.start(a, FinaleRematch.SOON_MINUTES) == FinaleRematch.Result.OK, "ガルドに話して、呼びかけられません");
            check(FinaleService.stage(server) == FinaleService.Stage.ASSEMBLY && FinaleRematch.open(server) && FinaleRematch.active(server)
                    && FinaleRematch.participant(server, a.getUUID()), "呼びかけた人が加わった、予告の間になりません");
            check(FinaleRematch.start(b, 1) == FinaleRematch.Result.BUSY && !flag(b, "available"), "呼びかけの最中に、もう一度呼びかけられます");
            check(flag(a, "joined") && flag(a, "starter") && flag(a, "open") && flag(a, "joinable") && flag(a, "running"),
                    "呼びかけた人の会話の印が合いません");
            check(!flag(b, "joined") && !flag(b, "starter") && flag(b, "joinable"), "加わっていない人の会話の印が合いません");
            check(FinaleRematch.join(b) == FinaleRematch.Result.OK && FinaleRematch.join(b) == FinaleRematch.Result.ALREADY
                    && FinaleRematch.participant(server, b.getUUID()) && flag(b, "joined"), "加われないか、二度加われます");
            check(FinaleRematch.leave(a) == FinaleRematch.Result.STARTER, "呼びかけた人が、取りやめずに抜けられます");
            check(FinaleRematch.leave(c) == FinaleRematch.Result.NOT_JOINED, "加わっていない人が、やめられます");
            check(FinaleRematch.cancel(b) == FinaleRematch.Result.NOT_STARTER, "呼びかけた人でないのに、取りやめられます");
            check(FinaleRematch.leave(b) == FinaleRematch.Result.OK && !FinaleRematch.participant(server, b.getUUID()), "加わるのをやめられません");
            // 加わっていない人：決戦の札は「終わった」のまま・20階へ行けない。加わった人には、予告の札
            CompoundTag outside = FinaleService.snapshot(server, c);
            CompoundTag inside = FinaleService.snapshot(server, a);
            check(FinaleService.Stage.ENDED.id().equals(outside.getString("stage")) && outside.getBoolean("outsider"),
                    "加わっていない人に、もう一度の決戦の札が出ます");
            check(FinaleService.Stage.ASSEMBLY.id().equals(inside.getString("stage")) && !inside.getBoolean("outsider"),
                    "加わった人に、予告の札が出ません");
            check(FinaleRematch.blocksFloor(c, FinaleService.FLOOR) && !FinaleRematch.blocksFloor(a, FinaleService.FLOOR)
                    && !FinaleRematch.blocksFloor(c, FinaleService.FLOOR - 1), "加わっていない人の20階の行き来が合いません");
            check(FinaleRematch.inFinale(a) && !FinaleRematch.inFinale(c), "決戦の知らせを受けとる人が合いません");
            check(!DialogueManager.fill(a, "{rematch_state}").contains("{"), "ガルドの会話の {rematch_state} が差しこまれません");
            check(FinaleService.describe(server).stream().anyMatch(line -> line.getString().contains("2回目からの決戦")),
                    "管理者の決戦のようすに、2回目からの決戦の行がありません");
            // 取りやめる：1回目の決戦の印は残り、「終わった」に戻る。しばらく呼びかけられない
            check(FinaleRematch.cancel(a) == FinaleRematch.Result.OK && !FinaleRematch.active(server)
                    && FinaleService.stage(server) == FinaleService.Stage.ENDED && state.has(EndingService.ENDING_DONE),
                    "呼びかけを取りやめると、1回目の決戦のあとに戻りません");
            check(FinaleRematch.check(server) == FinaleRematch.Result.COOLDOWN && FinaleRematch.start(b, 1) == FinaleRematch.Result.COOLDOWN,
                    "取りやめたすぐあとに、また呼びかけられます");
            FinaleRematch.resetCooldownForTest();
            check(FinaleRematch.check(server) == FinaleRematch.Result.OK, "待ったあとも、呼びかけられません");
        } finally {
            clean(server);
            restore(state, EndingService.ENDING_DONE, hadDone);
            restore(state, FinaleSeverance.MUSUBI_DONE, hadMusubi);
            FinaleRematch.skipBuildCheckForTest(false);
            FinaleRematch.resetCooldownForTest();
        }
        helper.succeed();
    }

    /** 四つの環の間：加わった人だけが隊に入る・街の人は持ち場へ行かない。やめても、1回目の決戦の印は消えない。 */
    @GameTest(template = EMPTY, batch = "finale_rematch", timeoutTicks = 200)
    public static void ringsAndStop(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        StoryState state = StoryState.get(server);
        boolean hadMusubi = state.has(FinaleSeverance.MUSUBI_DONE);
        clean(server);
        FakePlayer in = fake(helper.getLevel(), "ring_in");
        FakePlayer out = fake(helper.getLevel(), "ring_out");
        try {
            FinaleService.testRings(server, 1, 1000.0);
            check(BattleDayService.postsActive(server), "四つの環の間なのに、街の人が持ち場へ行きません");
            FinaleRematch.testSetup(server, in.getUUID(), List.of(in.getUUID()));
            check(FinaleRematch.fighting(server) && FinaleRematch.joinable(server) && !FinaleRematch.open(server),
                    "2回目からの決戦の四つの環の間が合いません");
            check(!BattleDayService.postsActive(server), "2回目からの決戦なのに、街の人が持ち場へ行きます");
            check(!FinaleService.join(out), "加わっていない人が、環の隊に入ります");
            check(FinaleService.join(in) && FinaleService.data(server).teamOf(in.getUUID()) >= 0, "加わった人が、環の隊に入りません");
            check(FinaleService.incomingMultiplier(out) == 1.0, "加わっていない人に、決戦の加護がかかります");
            // やめる：1回目の決戦の印は残る（エピローグの会話と、次の呼びかけに使う）
            state.add(FinaleSeverance.MUSUBI_DONE);
            FinaleService.stop(server);
            check(state.has(FinaleSeverance.MUSUBI_DONE) && !FinaleService.data(server).rematch()
                    && FinaleService.stage(server) == FinaleService.Stage.ENDED, "2回目からの決戦をやめると、1回目の決戦の印が消えます");
        } finally {
            clean(server);
            restore(state, FinaleSeverance.MUSUBI_DONE, hadMusubi);
        }
        helper.succeed();
    }

    /** 称号とユニーク装備は一人一回：前の決戦に加わった人（記録か、称号「中枢に至りし者」）には出さない。 */
    @GameTest(template = EMPTY, batch = "finale_rematch", timeoutTicks = 200)
    public static void rewardsOncePerPerson(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ResourceLocation answered = AmemaruMod.id("answered");
        FakePlayer rookie = fake(helper.getLevel(), "rookie");
        FakePlayer vet = fake(helper.getLevel(), "vet");
        PlayerData rd = PlayerDataCapability.get(rookie).orElse(null);
        PlayerData vd = PlayerDataCapability.get(vet).orElse(null);
        check(rd != null && vd != null, "自動テストの人に、記録がありません");
        clean(server);
        FinaleRematch.clearVeteransForTest(server);
        try {
            for (FakePlayer p : List.of(rookie, vet)) {
                TitleService.revoke(p, FinaleRematch.JOINED_TITLE);
                TitleService.revoke(p, answered);
            }
            check(FinaleRematch.rewardable(rookie) && FinaleRematch.rewardable(vet), "はじめての人が、称号とユニーク装備を受けとれません");
            FinaleRematch.markVeteranForTest(server, vet.getUUID());
            check(FinaleRematch.rewardable(rookie) && !FinaleRematch.rewardable(vet), "前の決戦に加わった人も、称号とユニーク装備を受けとれます");
            TitleService.onEvent(rookie, EndingService.JOINED_EVENT);
            check(rd.getGuild().hasTitle(FinaleRematch.JOINED_TITLE) && !FinaleRematch.rewardable(rookie),
                    "称号「中枢に至りし者」を持っている人も、また受けとれます");
            TitleService.revoke(rookie, FinaleRematch.JOINED_TITLE);
            // 零の欠片：はじめての人だけで比べる（前の決戦に加わった人は、結び直した相手が多くても選ばれない）
            UUID x = UUID.randomUUID();
            UUID y = UUID.randomUUID();
            UUID z = UUID.randomUUID();
            Map<UUID, Set<UUID>> partners = new LinkedHashMap<>();
            partners.put(vet.getUUID(), new LinkedHashSet<>(List.of(x, y, z)));
            partners.put(rookie.getUUID(), new LinkedHashSet<>(List.of(x)));
            Map<UUID, Integer> counts = Map.of(vet.getUUID(), 3, rookie.getUUID(), 1);
            check(vet.getUUID().equals(ZeroShardService.top(partners, counts))
                    && rookie.getUUID().equals(ZeroShardService.topAmong(partners, counts, id -> !FinaleRematch.veteran(server, id))),
                    "ユニーク装備「零の欠片」が、前の決戦に加わった人に渡ります");
            check(ZeroShardService.topAmong(partners, counts, id -> false) == null, "受けとれる人がいないのに、零の欠片が渡ります");
            // 隠し称号「答えた人」も、はじめての人だけ。加わっていない人は答えられない
            FinaleQuestion.testOpen(server);
            FinaleRematch.testSetup(server, rookie.getUUID(), List.of(rookie.getUUID(), vet.getUUID()));
            FakePlayer outsider = fake(helper.getLevel(), "outsider");
            check(FinaleQuestion.answer(outsider, 0, "また会おう") == FinaleQuestion.Result.CLOSED, "加わっていない人が、問いに答えられます");
            check(FinaleQuestion.answer(rookie, 0, "また会おう") == FinaleQuestion.Result.OK
                    && FinaleQuestion.answer(vet, 0, "また会おう") == FinaleQuestion.Result.OK, "加わった人が、問いに答えられません");
            check(rd.getGuild().hasTitle(answered) && !vd.getGuild().hasTitle(answered), "隠し称号「答えた人」が、一人一回になりません");
            // 決戦の記録：加わった人は、次から「前の決戦に加わった人」
            int runs = FinaleService.data(server).runs();
            FinaleRematch.recordRun(server, List.of());
            check(FinaleRematch.veteran(server, rookie.getUUID()) && FinaleService.data(server).runs() == runs + 1,
                    "決戦に加わった人が、記録に残りません");
        } finally {
            clean(server);
            FinaleRematch.clearVeteransForTest(server);
            for (FakePlayer p : List.of(rookie, vet)) {
                TitleService.revoke(p, FinaleRematch.JOINED_TITLE);
                TitleService.revoke(p, answered);
            }
        }
        helper.succeed();
    }

    /** 場面をとばせる印（2回目からの決戦のエンディング）が、送って受けても残る。ふつうの場面は、とばせない。 */
    @GameTest(template = EMPTY, batch = "finale_rematch")
    public static void skippableScene(GameTestHelper helper) {
        ResourceLocation id = EndingService.ENDING_EVENT;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        new SceneS2C(7, id, "t", "[]", false, true).encode(buf);
        SceneS2C back = SceneS2C.decode(buf);
        check(back.skippable() && back.scene() == 7 && id.equals(back.event()) && !back.replay(), "場面をとばせる印が、届きません");
        FriendlyByteBuf plain = new FriendlyByteBuf(Unpooled.buffer());
        new SceneS2C(8, id, "t", "[]", true).encode(plain);
        check(!SceneS2C.decode(plain).skippable(), "ふつうの場面が、とばせます");
        helper.succeed();
    }

    /** ガルドの会話：「もう一度の決戦」（1回目の決戦のあと）から、呼びかける（1分・5分）・加わる・やめる・取りやめる。処理の決まり。 */
    @GameTest(template = EMPTY, batch = "finale_rematch")
    public static void gardeDialogue(GameTestHelper helper) {
        DialogueDef def = DialogueDefs.get(AmemaruMod.id("gard/battle_roster"));
        check(def != null, "ガルドの会話 battle_roster がありません");
        DialogueDef.Node top = def.nodes().get(def.start());
        check(top != null && top.choices().stream().anyMatch(c -> "m0".equals(c.next())
                && c.conditions().flagsAll().contains(AmemaruMod.id("finale/rematch_menu"))), "ガルドの会話に「もう一度の決戦」がありません");
        for (DialogueDef.Node node : def.nodes().values()) {
            check(node.choices().size() <= 4, "ガルドの会話の場面「" + node.key() + "」の選択肢が4つより多い");
        }
        check(rematch(def, "start", 1) && rematch(def, "start", 5) && rematch(def, "join", -1) && rematch(def, "leave", -1)
                && rematch(def, "cancel", -1), "ガルドの会話に、呼びかける（1分・5分）・加わる・やめる・取りやめるがそろっていません");
        boolean refused = false;
        try {
            JsonArray bad = new JsonArray();
            JsonObject action = new JsonObject();
            action.addProperty("type", "amemaru:finale_rematch");
            action.addProperty("do", "jump");
            bad.add(action);
            StoryAction.parseList(bad);
        } catch (DefinitionException e) {
            refused = true;
        }
        check(refused, "知らない do の amemaru:finale_rematch が、定義の誤りになりません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static boolean rematch(DialogueDef def, String what, int minutes) {
        return def.nodes().values().stream().flatMap(n -> n.choices().stream()).flatMap(c -> c.actions().stream())
                .anyMatch(a -> "amemaru:finale_rematch".equals(a.type()) && what.equals(a.params().get("do").getAsString())
                        && (minutes < 0 || a.params().has("minutes") && a.params().get("minutes").getAsInt() == minutes));
    }

    private static boolean flag(FakePlayer player, String name) {
        JsonObject json = new JsonObject();
        JsonArray all = new JsonArray();
        all.add(AmemaruMod.MOD_ID + ":" + FinaleRematch.FLAG_PREFIX + name);
        json.add("flags_all", all);
        return Conditions.parse(json).test(player);
    }

    /** 決戦を、はじめから（2回目からの決戦なら、まずそれをやめてから）。 */
    private static void clean(MinecraftServer server) {
        if (FinaleService.data(server).rematch()) {
            FinaleService.stop(server);
        }
        FinaleService.stop(server);
    }

    private static void restore(StoryState state, ResourceLocation flag, boolean had) {
        if (had) {
            state.add(flag);
        } else {
            state.remove(flag);
        }
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "amr_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-rematch:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(0.5, 64.0, 0.5, 0.0F, 0.0F);
        return player;
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
