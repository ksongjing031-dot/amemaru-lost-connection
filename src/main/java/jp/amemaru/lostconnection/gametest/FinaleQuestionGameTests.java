package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.finale.FinaleData;
import jp.amemaru.lostconnection.tower.finale.FinaleQuestion;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import jp.amemaru.lostconnection.tower.finale.FinaleSeverance;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 最終決戦の段階3「問いかけ」・NULLとの対話・段階4「最終断絶」・段階5「結び」（12月7日。Phase 8 その19の2の2）：場面（確定の問いと
 * 対話の台詞がそのまま・NULL の言葉に「！」なし・対話の前は「守る」を言わない・エンディングの言葉はまだ出さない）・答え（一人一度・
 * 4つから・20字まで・NGワードを伏せる・管理者が隠す・受付の外は答えられない）・NULL の返答（一番多かった答え）・決戦の加護
 * （輝き段階＋加護の星・零化の波・大結晶が砕けた。受けるダメージと零化の障壁）・段取り（問い → 答え → 返答 → 加護 → 対話 →
 * 最終断絶）・最終断絶（結び直しが積み上がり、しきい値で NULL の核）・結び（合図・結ぶ間・だれも結ばなければもう一度・貫くと終わる）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FinaleQuestionGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final List<String> ENDING = List.of("おかえり", "ただいま", "またね", "この先は、まだ誰も知らない", "呼び声に、応えて",
            "役目は終わりました", "三つ目の名前", "NULLの心", "切り離された", "NULLの一部");

    private FinaleQuestionGameTests() {
    }

    /** 場面と言葉：確定の問いと4つの答え・対話の台詞がそのまま。NULL の言葉に「！」なし。エンディングの言葉はまだ出さない。 */
    @GameTest(template = EMPTY, batch = "finale_q_layout")
    public static void questionDefinitions(GameTestHelper helper) {
        String question = "傷つくと知っていながら、なぜ誰かとつながろうとするのですか";
        check(helper, question.equals(Component.translatable("finale.amemaru.question.text").getString()), "確定の問いが、答えの画面とちがいます");
        List<String> answers = List.of("それでも、会いたいから", "傷ついても、忘れたくないから", "ひとりより、楽しかったから",
                "わからない。でも、ここにいる");
        for (int i = 0; i < FinaleQuestion.CHOICES; i++) {
            check(helper, answers.get(i).equals(Component.translatable("finale.amemaru.answer." + i).getString()), "確定の答え " + (i + 1) + " がちがいます");
            String reply = Component.translatable("finale.amemaru.null_reply." + i).getString();
            check(helper, !reply.startsWith("finale.") && !reply.contains("！") && !reply.contains("守"), "NULL の返答 " + i + " がおかしい：" + reply);
        }
        StringBuilder q = new StringBuilder();
        for (StoryEventDef.Step step : scene(helper, FinaleQuestion.QUESTION_EVENT).steps()) {
            q.append(step.json()).append('\n');
            nullLine(helper, step.json(), false);
        }
        check(helper, q.indexOf(question) >= 0, "問いの場面に、確定の問いがありません");
        String[][] dialogue = {
                {"NULL", "……理解できません。痛みは、消せるのです"},
                {"セレナ（大結晶越しに）", "消せません。わたくしは、それを知っています。痛みを消せば、愛も消えるのです"},
                {"ドラン", "痛ぇよ。でもな、あいつと打った日々ごと捨てる気はねぇ"},
                {"リリア", "忘れられても、また『はじめまして』から始めればいいんです"},
                {"ガルド", "仲間を失うのは怖い。だが、仲間のいない俺など、想像もしたくない"},
                {"ノア", "……知ってるよ。あなたは、守りたかったんだよね"},
                {"NULL", "……わた　しは、まもり　たかっ　た"},
                {"NULL", "……ならば、見届けましょう。あなたがたの、答えを"},
        };
        List<StoryEventDef.Step> steps = scene(helper, FinaleQuestion.DIALOGUE_EVENT).steps();
        int at = -1;
        for (String[] line : dialogue) {
            int found = -1;
            for (int i = at + 1; i < steps.size(); i++) {
                JsonObject o = steps.get(i).json();
                if (o.has("speaker") && line[0].equals(o.get("speaker").getAsString()) && o.has("text")
                        && line[1].equals(o.get("text").getAsString())) {
                    found = i;
                    break;
                }
            }
            check(helper, found > at, "対話の場面に、確定の台詞が順にありません：" + line[0] + "「" + line[1] + "」");
            at = found;
        }
        for (ResourceLocation id : List.of(FinaleQuestion.QUESTION_EVENT, FinaleQuestion.DIALOGUE_EVENT, FinaleSeverance.SEVERANCE_EVENT,
                FinaleSeverance.CORE_EVENT, FinaleSeverance.PIERCE_EVENT)) {
            StringBuilder all = new StringBuilder();
            for (StoryEventDef.Step step : scene(helper, id).steps()) {
                all.append(step.json()).append('\n');
                nullLine(helper, step.json(), true);
                check(helper, !"amemaru:camera".equals(step.json().get("type").getAsString()), id + "：どこにいる人も見る場面なのに、カメラが動きます");
            }
            for (String ng : ENDING) {
                check(helper, all.indexOf(ng) < 0, id + "に、まだ出さない言葉「" + ng + "」があります");
            }
            int ticks = FinaleQuestion.sceneTicks(id, -1);
            check(helper, ticks > 100 && ticks < 2400, id + "の長さがおかしい：" + ticks);
        }
        helper.succeed();
    }

    /**
     * 答える：受付の外は答えられない・4つから・一人一度・ひとことは20字まで（NGワードは＊で伏せる）・答えた数と答えごとの数・管理者が隠す。
     * NULL の返答は一番多かった答え（同じ数なら先の答え。だれも答えなければ「わからない。でも、ここにいる」）。
     */
    @GameTest(template = EMPTY, batch = "finale_q_answer", timeoutTicks = 200)
    public static void answersAndReply(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        FinaleService.stop(server);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        FakePlayer a = fake(level, "qa_a", at);
        FakePlayer b = fake(level, "qa_b", at);
        FakePlayer c = fake(level, "qa_c", at);
        check(helper, FinaleQuestion.answer(a, 0, "") == FinaleQuestion.Result.CLOSED, "決戦の前に、問いかけに答えられました");
        FinaleQuestion.testOpen(server);
        FinaleData data = FinaleService.data(server);
        check(helper, data.stage() == FinaleService.Stage.QUESTION && data.questionStep() == 2, "答えの受付になりません");
        check(helper, FinaleQuestion.majority(data) == FinaleQuestion.CHOICES - 1, "だれも答えないときの NULL の返答が「わからない。でも、ここにいる」ではありません");
        check(helper, FinaleQuestion.answer(a, 4, "") == FinaleQuestion.Result.BAD_CHOICE, "5つ目の答えを受け付けました");
        check(helper, FinaleQuestion.answer(a, 1, "あいうえおかきくけこさしすせそたちつてとな") == FinaleQuestion.Result.TOO_LONG, "21字のひとことを受け付けました");
        check(helper, FinaleQuestion.answer(a, 1, "  §cまた  会いたい  ", List.of("会いたい")) == FinaleQuestion.Result.OK, "答えられません");
        check(helper, "また ＊＊＊＊".equals(data.answerText(a.getUUID())), "ひとことが整えられないか、NGワードが伏せられません：" + data.answerText(a.getUUID()));
        check(helper, FinaleQuestion.answer(a, 2, "") == FinaleQuestion.Result.ALREADY && data.answerOf(a.getUUID()) == 1, "二度答えられました");
        check(helper, FinaleQuestion.answer(b, 2, "") == FinaleQuestion.Result.OK && FinaleQuestion.majority(data) == 1,
                "同じ数のとき、先の答えが返答になりません");
        check(helper, FinaleQuestion.answer(c, 2, "ここにいる") == FinaleQuestion.Result.OK && FinaleQuestion.majority(data) == 2,
                "一番多かった答えが返答になりません");
        int[] counts = data.answerCounts();
        check(helper, data.answerCount() == 3 && counts[1] == 1 && counts[2] == 2, "答えの数がおかしい");
        check(helper, FinaleQuestion.setHidden(server, c.getUUID(), true) && data.textHidden(c.getUUID())
                && !FinaleQuestion.setHidden(server, UUID.randomUUID(), true), "管理者が、ひとことを隠せません");
        FinaleService.stop(server);
        check(helper, data.answerCount() == 0 && data.blessing() < 0.0, "決戦をやめても、答えが残ります");
        helper.succeed();
    }

    /** 決戦の加護：輝き段階10なら最大。零化の波で減り、加護の星が埋める。大結晶が砕けると減る。受けるダメージと零化の障壁。 */
    @GameTest(template = EMPTY, batch = "finale_q_answer")
    public static void blessingRules(GameTestHelper helper) {
        check(helper, Math.abs(FinaleQuestion.blessing(10, 0, 0.0, false) - 1.0) < 1.0E-9, "輝き段階10で、決戦の加護が最大になりません");
        check(helper, FinaleQuestion.blessing(1, 0, 0.0, false) == 0.0, "輝き段階1で、決戦の加護が0になりません");
        check(helper, Math.abs(FinaleQuestion.blessing(10, 0, 0.2, false) - 7.0 / 9.0) < 1.0E-9, "零化の波で、決戦の加護が減りません");
        check(helper, FinaleQuestion.blessing(10, 5, 0.2, false) == 1.0, "加護の星が、零化の波で削られたぶんを埋めません");
        check(helper, Math.abs(FinaleQuestion.blessing(10, 0, 0.0, true) - 7.5 / 9.0) < 1.0E-9, "大結晶が砕けても、決戦の加護が減りません");
        check(helper, FinaleQuestion.blessing(5, 0, 0.6, true) == 0.0, "決戦の加護が0より下になりました");
        helper.succeed();
    }

    /**
     * 段取り：問いの場面 → 答えの受付 → NULL の返答（一番多かった答え）→ 決戦の加護（受けるダメージと零化の障壁）→ 対話 → 段階4「最終断絶」
     * （物語の印・しきい値）。管理者の {@code finale question next} と同じく、段取りを一つずつ進める。
     */
    @GameTest(template = EMPTY, batch = "finale_q_flow", timeoutTicks = 400)
    public static void questionSteps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        FinaleService.stop(server);
        FakePlayer a = fake(level, "qs_a", Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        FinaleService.testInvasion(server, 10000.0, 0.6);
        check(helper, FinaleService.beginQuestion(server), "段階3「問いかけ」になりません");
        FinaleData data = FinaleService.data(server);
        check(helper, StoryState.get(server).has(FinaleQuestion.QUESTION_DONE), "段階3の物語の印が立ちません");
        helper.startSequence()
                .thenExecute(() -> check(helper, FinaleQuestion.skip(server), "段取りを進められません"))
                .thenWaitUntil(() -> check(helper, data.questionStep() == 1, "問いの場面になりません：" + data.questionStep()))
                .thenExecute(() -> check(helper, FinaleQuestion.skip(server), "段取りを進められません"))
                .thenWaitUntil(() -> check(helper, data.questionStep() == 2, "答えの受付になりません：" + data.questionStep()))
                .thenExecute(() -> {
                    check(helper, FinaleQuestion.answer(a, 3, "") == FinaleQuestion.Result.OK, "答えられません");
                    check(helper, FinaleQuestion.skip(server), "段取りを進められません");
                })
                .thenWaitUntil(() -> check(helper, data.questionStep() == 3 && data.replyChoice() == 3, "NULL の返答が、答えに合いません"))
                .thenExecute(() -> check(helper, FinaleQuestion.answer(a, 0, "") == FinaleQuestion.Result.CLOSED, "締めたあとに答えられました"))
                .thenExecute(() -> check(helper, FinaleQuestion.skip(server), "段取りを進められません"))
                .thenWaitUntil(() -> check(helper, data.questionStep() == 4 && data.blessing() >= 0.0, "決戦の加護が決まりません"))
                .thenExecute(() -> {
                    check(helper, Math.abs(FinaleService.barrierShorten(server) - FinaleQuestion.BARRIER_MAX * data.blessing()) < 1.0E-9,
                            "決戦の加護で、零化の障壁が短くなりません");
                    check(helper, FinaleService.incomingMultiplier(a) == 1.0, "段階3なのに、受けるダメージが減っています");
                    check(helper, FinaleQuestion.skip(server), "段取りを進められません");
                })
                .thenWaitUntil(() -> check(helper, data.questionStep() == 5, "対話の場面になりません"))
                .thenExecute(() -> check(helper, FinaleQuestion.skip(server), "段取りを進められません"))
                .thenWaitUntil(() -> check(helper, data.stage() == FinaleService.Stage.SEVERANCE, "段階4「最終断絶」になりません：" + data.stage()))
                .thenExecute(() -> {
                    check(helper, StoryState.get(server).has(FinaleSeverance.SEVERANCE_DONE), "段階4の物語の印が立ちません");
                    check(helper, data.severThreshold() == FinaleSeverance.threshold(0) && FinaleSeverance.threshold(25) == 50,
                            "NULL の核が現れる、結び直しの数がおかしい");
                    check(helper, Math.abs(FinaleService.incomingMultiplier(a) - (1.0 - FinaleQuestion.GUARD_MAX * data.blessing())) < 1.0E-9,
                            "段階4で、決戦の加護が受けるダメージを減らしません");
                    check(helper, FinaleService.bodyFloor(server) == FinaleSeverance.FLOOR, "段階4で NULL を削れる下限がちがいます");
                    FinaleService.stop(server);
                    check(helper, !StoryState.get(server).has(FinaleSeverance.SEVERANCE_DONE) && !StoryState.get(server).has(FinaleQuestion.QUESTION_DONE),
                            "やめても、物語の印が残ります");
                })
                .thenSucceed();
    }

    /**
     * 最終断絶と結び：決戦の全断絶の結び直しが積み上がり、しきい値で NULL の核が現れる（段階5）。合図（3・2・1）のあとの結ぶ間に「結び」を
     * 押すと光になる（一人一度。合図の前は結べない）。だれも結ばなければ合図をくり返し、結ぶと核が貫かれて終わる（物語の印）。
     */
    @GameTest(template = EMPTY, batch = "finale_sever", timeoutTicks = 900)
    public static void severanceAndMusubi(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        FinaleService.stop(server);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        FakePlayer a = fake(level, "sv_a", at);
        FakePlayer b = fake(level, "sv_b", at.add(1, 0, 0));
        FinaleService.testInvasion(server, 10000.0, 0.6);
        check(helper, FinaleService.beginQuestion(server) && FinaleSeverance.begin(server), "段階4「最終断絶」を始められません");
        FinaleData data = FinaleService.data(server);
        check(helper, data.stage() == FinaleService.Stage.SEVERANCE && data.blessing() >= 0.0, "段階4にならないか、決戦の加護が決まりません");
        // 決戦の全断絶を、ふたりで結び直す → 積み上がる
        CutService.cutAny(List.of(a, b), 400, FinaleService.CUT_SOURCE);
        a.setShiftKeyDown(true);
        b.setShiftKeyDown(true);
        long now = level.getGameTime();
        boolean done = false;
        for (int t = 0; t < CutService.RETIE_TICKS + 5 && !done; t++) {
            done = CutService.tickRetie(a, List.of(a, b), now + t) | CutService.tickRetie(b, List.of(a, b), now + t);
        }
        check(helper, done && data.severRebinds() == 1, "段階4で結び直しても、積み上がりません：" + data.severRebinds());
        a.setShiftKeyDown(false);
        b.setShiftKeyDown(false);
        a.removeEffect(ModEffects.PAIR_BOND.get());
        b.removeEffect(ModEffects.PAIR_BOND.get());
        FinaleSeverance.addRebinds(server, data.severThreshold());
        check(helper, !FinaleSeverance.press(a), "段階4なのに、結べました");
        helper.startSequence()
                .thenWaitUntil(() -> check(helper, data.stage() == FinaleService.Stage.MUSUBI, "結び直しがしきい値に届いても、核が現れません"))
                .thenExecute(() -> {
                    check(helper, FinaleService.bodyFloor(server) == FinaleSeverance.FLOOR, "段階5で NULL を削れる下限がちがいます");
                    check(helper, !FinaleSeverance.windowOpen(server) && !FinaleSeverance.press(a), "合図の前に結べました");
                    FinaleSeverance.startCount(server, data, server.overworld().getGameTime());
                    check(helper, data.musubiStep() == 1 && data.musubiAttempts() == 1 && !FinaleSeverance.press(a), "合図の「3」で結べました");
                })
                // だれも結ばない：合図と結ぶ間が過ぎると、合図をくり返す
                .thenIdle(FinaleSeverance.COUNT_TICKS + FinaleSeverance.WINDOW_TICKS + 25)
                .thenExecute(() -> check(helper, data.stage() == FinaleService.Stage.MUSUBI && data.musubiStep() == 0,
                        "だれも結ばなかったのに、核が貫かれたか、合図がくり返されません：" + data.stage() + "・" + data.musubiStep()))
                .thenExecute(() -> FinaleSeverance.startCount(server, data, server.overworld().getGameTime()))
                .thenIdle(FinaleSeverance.COUNT_TICKS - 10)
                .thenExecute(() -> {
                    check(helper, FinaleSeverance.windowOpen(server), "合図の「1」から、結べません");
                    check(helper, FinaleSeverance.press(a) && !FinaleSeverance.press(a), "結べないか、二度結べました");
                    check(helper, data.musubiPressers().contains(a.getUUID()), "結んだ人が数えられません");
                })
                .thenWaitUntil(() -> check(helper, data.stage() == FinaleService.Stage.ENDED, "結んでも、核が貫かれません：" + data.stage()))
                .thenExecute(() -> {
                    check(helper, StoryState.get(server).has(FinaleSeverance.MUSUBI_DONE), "結びの物語の印が立ちません");
                    FinaleService.stop(server);
                    check(helper, data.stage() == FinaleService.Stage.IDLE && !StoryState.get(server).has(FinaleSeverance.MUSUBI_DONE),
                            "やめても、はじめからになりません");
                })
                .thenSucceed();
    }

    private static StoryEventDef scene(GameTestHelper helper, ResourceLocation id) {
        StoryEventDef def = StoryEventManager.get(id);
        check(helper, def != null, "場面 " + id + " がありません");
        return def;
    }

    /** NULL の言葉：「！」なし（{@code dialogue} なら確定の台詞もある）。 */
    private static void nullLine(GameTestHelper helper, JsonObject o, boolean dialogue) {
        if (o.has("speaker") && "NULL".equals(o.get("speaker").getAsString())) {
            String text = o.get("text").getAsString();
            check(helper, !text.contains("！") && !text.contains("!"), "NULL の言葉に「！」があります：" + text);
            if (!dialogue) {
                check(helper, !text.contains("守") && !text.contains("まもり"), "対話の前の NULL の言葉に「守る」があります：" + text);
            }
        }
    }

    private static FakePlayer fake(ServerLevel level, String name, Vec3 at) {
        String full = "amq_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f20c:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
