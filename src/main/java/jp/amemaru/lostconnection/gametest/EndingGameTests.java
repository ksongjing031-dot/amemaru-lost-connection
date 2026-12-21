package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.finale.EndingService;
import jp.amemaru.lostconnection.tower.finale.FinaleData;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import jp.amemaru.lostconnection.town.TwinForgeService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 最終決戦のエンディング（12月7日。その19の3。Phase 0-A 17章「エンディング」・26章の回答4・5）の自動テスト。
 * 場面（確定の言葉と順番・本人を離れたカメラ・光）・エピローグの台詞・段取り（再起動 → 帰還 → コネリアの場面 → 光の扉とエピローグ）・
 * 光の扉に触れたときの言葉・集まる所の向き。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EndingGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final String MARGUERITE = "……リリア？　おかえり";
    private static final List<String> CORE_LAST = List.of("あなたたちの役目は終わりました。", "この世界は、再びつながりを取り戻すでしょう。",
            "……ですが、あなたたちがここへ来た理由は、本当にそれだけだったのでしょうか。");
    private static final List<String> KNIGHTS = List.of("オスヴァルト", "イルゼ", "クラウス", "ディルク", "ヨナス", "ベルント", "ハロルド",
            "エーリク", "マティアス", "セドリック", "アンセルム");
    // 12月21日：設計書の施設の担当を街に置いたので、ハーヴィ・マルタ・フィン・ティナ・マルグリットのエピローグを足して15人
    private static final List<String> EPILOGUE_NPCS = List.of("lilia", "gard", "doran", "serena", "ernesto", "bard", "pokka", "gisele",
            "petra", "yuno", "harvey", "marta", "fin", "tina", "marguerite");
    /** 出さない言葉（ノアの正体・伏線の意味・帰るかどうか）。 */
    private static final List<String> NG = List.of("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "元の世界", "帰れる", "帰れない",
            "帰らない", "現実", "管理者権限");

    private EndingGameTests() {
    }

    /** 場面：確定の言葉がそのまま・0-A 17章の順・本人を離れたカメラと光・ドランの金槌は二人打ちをした人がいるかで出しわけ。 */
    @GameTest(template = EMPTY, batch = "ending_layout")
    public static void endingScenes(GameTestHelper helper) {
        StoryEventDef ending = scene(helper, EndingService.ENDING_EVENT);
        scene(helper, EndingService.REBOOT_EVENT);
        scene(helper, EndingService.REBOOT_CITY_EVENT);
        List<String> order = new ArrayList<>();
        List<String> gard = new ArrayList<>();
        StringBuilder all = new StringBuilder();
        boolean detached = false;
        boolean forged = false;
        boolean notForged = false;
        for (StoryEventDef.Step step : ending.steps()) {
            JsonObject json = step.json();
            all.append(json).append('\n');
            String type = step.type();
            if (type.equals("amemaru:camera") && json.has("pos")) {
                detached = true;
            }
            if (json.has("if_story") && json.get("if_story").getAsString().equals(TwinForgeService.FORGED.toString())) {
                forged = true;
            }
            if (json.has("unless_story") && json.get("unless_story").getAsString().equals(TwinForgeService.FORGED.toString())) {
                notForged = true;
            }
            if (type.equals("amemaru:fx")) {
                add(order, json.get("name").getAsString());
            } else if (type.equals("amemaru:sound") && json.get("sound").getAsString().equals("minecraft:block.bell.use")) {
                add(order, "鐘");
            } else if (type.equals("amemaru:subtitle")) {
                String speaker = json.has("speaker") ? json.get("speaker").getAsString() : "";
                String text = json.get("text").getAsString();
                if (speaker.equals("ガルド")) {
                    gard.add(text);
                }
                if (List.of("マルグリット", "リリア", "ガルド", "ドラン", "エルネスト", "リンク・コア", "ノア").contains(speaker)) {
                    add(order, speaker);
                }
                if (text.equals("……呼び声に、応えて")) {
                    check(helper, "ancient".equals(json.has("style") ? json.get("style").getAsString() : ""),
                            "石板の一行が、古代の文字から読める字に変わる出し方になっていません");
                    add(order, "石板");
                }
            }
        }
        List<String> want = List.of("light_wave", "マルグリット", "リリア", "ガルド", "ドラン", "鐘", "石板", "エルネスト", "リンク・コア", "door",
                "ノア");
        List<String> got = new ArrayList<>();
        for (String o : order) {
            if (want.contains(o) && (got.isEmpty() || !got.get(got.size() - 1).equals(o))) {
                got.add(o);
            }
        }
        check(helper, got.equals(want), "エンディングの順が 0-A 17章と違います：" + got);
        check(helper, gard.equals(KNIGHTS), "ガルドが団員11人の名前を一人ずつ呼びません：" + gard);
        check(helper, hasLine(ending, "マルグリット", MARGUERITE) && hasLine(ending, "リリア", "ただいま") && hasLine(ending, "ノア", "またね"),
                "マルグリット・リリア・ノアの確定の言葉が、そのまま入っていません");
        for (String line : CORE_LAST) {
            check(helper, hasLine(ending, "リンク・コア", line), "リンク・コアの最後の台詞がありません：" + line);
        }
        check(helper, detached, "カメラが本人を離れて映していません（塔の頂からコネリア、遠くの村々へ）");
        check(helper, forged && notForged, "ドランの金槌：二人打ちをした人がいるか・いないかの出しわけがありません");
        check(helper, all.indexOf("{futatsuna_smith}") >= 0, "ドランの金槌に、二人打ちをした人の名前が入りません");
        for (String ng : NG) {
            check(helper, all.indexOf(ng) < 0, "エンディングに、出さない言葉「" + ng + "」があります");
        }
        check(helper, all.indexOf("amemaru:story/ending_seen") >= 0, "見終えた印がありません");
        // 再起動：20階はカメラが球のまわりを回る。ほかの所は北の空の光の柱
        check(helper, scene(helper, EndingService.REBOOT_EVENT).steps().stream().anyMatch(s -> s.type().equals("amemaru:camera")
                && s.json().has("pos")), "20階の再起動で、カメラがリンク・コアのまわりを回りません");
        check(helper, scene(helper, EndingService.REBOOT_CITY_EVENT).steps().stream().anyMatch(s -> s.type().equals("amemaru:fx")
                && s.json().get("name").getAsString().equals("sky_pillar")), "20階の外で、北の空の光の柱が出ません");
        // 扉の言葉（確定）・マルグリット（場面の役者。12月21日から、療養所の2階の自分の部屋にも立つ）
        check(helper, Component.translatable("finale.amemaru.ending.door_touch").getString().equals("この先は、まだ誰も知らない"),
                "光の扉に触れたときの言葉が、確定と違います");
        NpcDef marguerite = NpcDefs.get(AmemaruMod.id("marguerite"));
        check(helper, marguerite != null && marguerite.home() != null && "conelia".equals(marguerite.home().place())
                        && marguerite.hasRole("sanatorium") && marguerite.expressions().contains("tears"),
                "マルグリットの定義がないか、療養所の2階に立っていません");
        helper.succeed();
    }

    /** エピローグの台詞：15人（12月21日に5人足した）。コネリアの場面のあと（ch4/epilogue）、一人一度。店や窓口（いつもの会話）をふさがない。 */
    @GameTest(template = EMPTY, batch = "ending_layout")
    public static void epilogueDialogues(GameTestHelper helper) {
        for (String npc : EPILOGUE_NPCS) {
            DialogueDef def = DialogueDefs.get(AmemaruMod.id(npc + "/epilogue"));
            check(helper, def != null, "エピローグの台詞がありません：" + npc);
            ResourceLocation seen = AmemaruMod.id("story/epilogue_" + npc);
            check(helper, def.conditions().flagsAny().contains(EndingService.EPILOGUE) && def.conditions().flagsNone().contains(seen)
                    && def.endActions().stream().anyMatch(a -> a.type().equals("amemaru:set_flags")), npc + "：エピローグの台詞の出る時が違います");
            check(helper, def.priority() > 20 && def.priority() < 35, npc + "：エピローグの台詞が、依頼や親密度の会話をふさぎます");
            for (DialogueDef.Node node : def.nodes().values()) {
                for (String ng : NG) {
                    check(helper, !node.text().contains(ng), npc + "：エピローグに、出さない言葉「" + ng + "」があります");
                }
            }
        }
        helper.succeed();
    }

    /** 段取り：再起動 → 帰還 → コネリアの場面 → 光の扉とエピローグ。印と決戦の札。管理者の印の消しかた。 */
    @GameTest(template = EMPTY, batch = "ending_flow", timeoutTicks = 200)
    public static void endingFlow(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FinaleService.stop(server);
        EndingService.reset(server);
        StoryState state = StoryState.get(server);
        FinaleData data = FinaleService.data(server);
        check(helper, EndingService.start(server) && data.endingStep() == 0 && FinaleService.stage(server) == FinaleService.Stage.ENDED,
                "管理者がエンディングを始められません");
        check(helper, !EndingService.start(server), "エンディングの途中に、もう一度始められます");
        long now = server.overworld().getGameTime();
        check(helper, EndingService.advance(server, data, now) && data.endingStep() == 1 && state.has(EndingService.REBOOTED),
                "リンク・コアが再起動しません");
        CompoundTag tag = FinaleService.snapshot(server, fake(helper.getLevel(), "snap"));
        check(helper, tag.getBoolean("rebooted"), "決戦の札に、再起動したことが出ません");
        check(helper, EndingService.advance(server, data, now) && data.endingStep() == 2 && state.has(EndingService.NOA_GONE),
                "コネリアへ帰らないか、ノアが扉の前に残ります");
        check(helper, EndingService.advance(server, data, now) && data.endingStep() == 3, "コネリアの場面が始まりません");
        check(helper, !state.has(EndingService.DOOR), "場面の途中で、光の扉が立っています");
        check(helper, EndingService.advance(server, data, now) && data.endingStep() == 4 && state.has(EndingService.DOOR)
                && state.has(EndingService.EPILOGUE) && state.has(EndingService.ENDING_DONE), "場面のあと、光の扉とエピローグになりません");
        // 12月7日（その19の3の2）：光の扉の1分あとに、スタッフロール
        check(helper, EndingService.advance(server, data, now) && data.endingStep() == 5, "光の扉のあと、スタッフロールが流れません");
        check(helper, !EndingService.advance(server, data, now), "スタッフロールのあとも、段取りが進みます");
        check(helper, FinaleService.describe(server).stream().anyMatch(c -> c.getString().contains("エンディング")),
                "管理者の決戦のようすに、エンディングの行がありません");
        EndingService.reset(server);
        check(helper, !state.has(EndingService.DOOR) && !state.has(EndingService.EPILOGUE) && !state.has(EndingService.REBOOTED)
                && data.endingStep() == -1, "管理者がエンディングの印を消せません");
        FinaleService.stop(server);
        helper.succeed();
    }

    /** 光の扉：触れても何も起きず、ひとことだけ（しばらくは、くり返さない）。幅3・高さ5。集まる人は、扉の側（南）を空ける。 */
    @GameTest(template = EMPTY, batch = "ending_flow")
    public static void lightDoor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EndingService.clearTouches();
        FakePlayer player = fake(level, "door");
        long now = level.getServer().overworld().getGameTime();
        check(helper, EndingService.touch(player, now), "扉に触れても、言葉が出ません");
        check(helper, !EndingService.touch(player, now + 20), "扉に触れつづけると、言葉がくり返し出ます");
        check(helper, EndingService.touch(player, now + EndingService.TOUCH_COOLDOWN + 1), "しばらくたっても、もう一度言葉が出ません");
        AABB box = EndingService.doorBox(new Vec3(0.5, 64.0, 0.5));
        check(helper, Math.abs(box.getXsize() - 3.0) < 1.0E-6 && Math.abs(box.getYsize() - 5.0) < 1.0E-6, "光の扉の大きさが、幅3・高さ5ではありません");
        for (int i = 0; i < 80; i++) {
            double a = EndingService.gatherAngle(i);
            check(helper, a >= EndingService.DOOR_SIDE_DEGREES - 1.0E-6 && a <= 360.0 - EndingService.DOOR_SIDE_DEGREES + 1.0E-6,
                    "集まる所が、光の扉の側（南）にかかります：" + i + "人目 " + a + "度");
        }
        EndingService.clearTouches();
        helper.succeed();
    }

    /** 手順の出しわけ（if_story・unless_story）：サーバー全体の物語の印で、出る手順が変わる。 */
    @GameTest(template = EMPTY, batch = "ending_flow")
    public static void conditionalSteps(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        StoryState state = StoryState.get(server);
        FakePlayer player = fake(helper.getLevel(), "cond");
        ResourceLocation flag = AmemaruMod.id("test/ending_condition");
        JsonObject when = new JsonObject();
        when.addProperty("if_story", flag.toString());
        JsonObject unless = new JsonObject();
        unless.addProperty("unless_story", flag.toString());
        state.remove(flag);
        check(helper, !StoryEventManager.allowed(player, when) && StoryEventManager.allowed(player, unless), "印がないときの出しわけが違います");
        state.add(flag);
        check(helper, StoryEventManager.allowed(player, when) && !StoryEventManager.allowed(player, unless), "印があるときの出しわけが違います");
        state.remove(flag);
        check(helper, StoryEventManager.allowed(player, new JsonObject()), "印の指定がない手順が出ません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static void add(List<String> order, String item) {
        order.add(item);
    }

    private static boolean hasLine(StoryEventDef def, String speaker, String text) {
        return def.steps().stream().anyMatch(s -> s.type().equals("amemaru:subtitle") && s.json().get("text").getAsString().equals(text)
                && (s.json().has("speaker") ? s.json().get("speaker").getAsString() : "").equals(speaker));
    }

    private static StoryEventDef scene(GameTestHelper helper, ResourceLocation id) {
        StoryEventDef def = StoryEventManager.get(id);
        check(helper, def != null, "場面 " + id + " がありません");
        return def;
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "ame_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-ending:" + name).getBytes(StandardCharsets.UTF_8));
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
