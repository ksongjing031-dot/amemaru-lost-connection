package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.finale.EndingService;
import jp.amemaru.lostconnection.tower.finale.FinaleData;
import jp.amemaru.lostconnection.tower.finale.FinaleQuestion;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import jp.amemaru.lostconnection.tower.finale.FinaleSeverance;
import jp.amemaru.lostconnection.town.BattleRoster;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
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
 * 12月12日（Phase 9 その5）：決戦を通しで行う（Phase 0-B 13章の Phase 9 の動作確認の目安「決戦を通しで行え」）。
 *
 * <p>段階ごとのテスト（{@code FinaleGameTests}・{@code FinaleQuestionGameTests}・{@code EndingGameTests} など）はあるので、ここでは
 * 出陣式の予告からエピローグまでを1つの流れで通し、段階の変わり目で止まらないか・物語の印がそろうか・管理者のようすの表示が
 * どの段階でも出るかを見る。進め方は、管理者のコマンド（{@code finale rings}・{@code finale next}・{@code finale question next}・
 * {@code finale rebind}・{@code finale musubi}）と同じ所を呼ぶ（本隊の人がいない自動テストでは1隊で、環を順に越える）。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FinaleRunGameTests {
    private static final String EMPTY = "empty3x3x3";

    private FinaleRunGameTests() {
    }

    /**
     * 出陣式の予告 → 出陣式 → 四つの環（4つとも越える）→ 白の侵攻 → 問いかけ（問いの場面・答え・NULL の返答・決戦の加護・対話）→
     * 最終断絶（結び直しがしきい値に届く）→ 結び（合図のあと結ぶ）→ エンディング（再起動・帰還・コネリアの場面・光の扉）→
     * スタッフロール → エピローグ。最後に、管理者がはじめに戻せる。
     */
    @GameTest(template = EMPTY, batch = "finale_full_run", timeoutTicks = 1800)
    public static void finaleFullRun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        check(FinaleService.def() != null && FloorDefs.towerLevel(server) != null, "20階の決戦の定義か、塔のディメンションがありません");
        FinaleService.stop(server);
        EndingService.reset(server);
        StoryState state = StoryState.get(server);
        FinaleData data = FinaleService.data(server);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        FakePlayer a = fake(level, "run_a", at);
        List<String> passed = new ArrayList<>();
        // 段階0「出陣式」
        check(FinaleService.prepare(server, 30) && data.stage() == FinaleService.Stage.ASSEMBLY, "出陣式の予告を始められません");
        described(server, "出陣式の予告");
        check(FinaleService.start(server) && state.has(FinaleService.STARTED), "出陣式の場面を始められないか、決戦の物語の印が立ちません");
        passed.add("出陣式");
        // 段階1「四つの環」：本隊のいない（1隊の）決戦では、環を1つずつ越える
        check(FinaleService.beginRings(server) && data.stage() == FinaleService.Stage.RINGS, "四つの環を始められません");
        described(server, "四つの環");
        int guard = 0;
        while (data.stage() == FinaleService.Stage.RINGS && guard++ < 16) {
            for (String ring : BattleRoster.GATES) {
                if (FinaleService.ringActive(server, ring)) {
                    check(FinaleService.clearRing(server, ring), ring + "の環を越えられません");
                }
            }
            if (data.stage() == FinaleService.Stage.RINGS) {
                check(FinaleService.nextStep(server), "四つの環の次の区切りへ進めません（" + guard + "回目）");
            }
        }
        check(data.stage() == FinaleService.Stage.INVASION && state.has(FinaleService.RINGS_DONE),
                "四つの環のあと、白の侵攻にならないか、物語の印が立ちません：" + data.stage());
        check(data.clearedCount() == BattleRoster.GATES.size(), "越えた環の数が違います：" + data.clearedCount());
        passed.add("四つの環");
        described(server, "白の侵攻");
        passed.add("白の侵攻");
        // 段階3「問いかけ」
        check(FinaleService.beginQuestion(server) && state.has(FinaleQuestion.QUESTION_DONE), "段階3「問いかけ」になりません");
        described(server, "問いかけ");
        helper.startSequence()
                .thenExecute(() -> check(FinaleQuestion.skip(server), "問いかけの段取りを進められません（問いの場面へ）"))
                .thenWaitUntil(() -> check(data.questionStep() == 1, "問いの場面になりません：" + data.questionStep()))
                .thenExecute(() -> check(FinaleQuestion.skip(server), "問いかけの段取りを進められません（答えの受付へ）"))
                .thenWaitUntil(() -> check(data.questionStep() == 2, "答えの受付になりません：" + data.questionStep()))
                .thenExecute(() -> {
                    check(FinaleQuestion.answer(a, 3, "") == FinaleQuestion.Result.OK, "答えられません");
                    check(FinaleQuestion.skip(server), "問いかけの段取りを進められません（NULL の返答へ）");
                })
                .thenWaitUntil(() -> check(data.questionStep() == 3 && data.replyChoice() == 3, "NULL の返答が、答えに合いません"))
                .thenExecute(() -> check(FinaleQuestion.skip(server), "問いかけの段取りを進められません（決戦の加護へ）"))
                .thenWaitUntil(() -> check(data.questionStep() == 4 && data.blessing() >= 0.0, "決戦の加護が決まりません"))
                .thenExecute(() -> check(FinaleQuestion.skip(server), "問いかけの段取りを進められません（NULL との対話へ）"))
                .thenWaitUntil(() -> check(data.questionStep() == 5, "NULL との対話になりません：" + data.questionStep()))
                .thenExecute(() -> {
                    passed.add("問いかけ");
                    check(FinaleQuestion.skip(server), "問いかけの段取りを進められません（最終断絶へ）");
                })
                // 段階4「最終断絶」
                .thenWaitUntil(() -> check(data.stage() == FinaleService.Stage.SEVERANCE, "段階4「最終断絶」になりません：" + data.stage()))
                .thenExecute(() -> {
                    check(state.has(FinaleSeverance.SEVERANCE_DONE), "段階4の物語の印が立ちません");
                    described(server, "最終断絶");
                    passed.add("最終断絶");
                    FinaleSeverance.addRebinds(server, data.severThreshold());
                })
                // 段階5「結び」
                .thenWaitUntil(() -> check(data.stage() == FinaleService.Stage.MUSUBI, "結び直しがしきい値に届いても、核が現れません：" + data.stage()))
                .thenExecute(() -> {
                    described(server, "結び");
                    FinaleSeverance.startCount(server, data, server.overworld().getGameTime());
                })
                .thenIdle(FinaleSeverance.COUNT_TICKS - 10)
                .thenExecute(() -> {
                    check(FinaleSeverance.windowOpen(server), "合図の「1」から、結べません");
                    check(FinaleSeverance.press(a), "結べません");
                })
                .thenWaitUntil(() -> check(data.stage() == FinaleService.Stage.ENDED && state.has(FinaleSeverance.MUSUBI_DONE),
                        "結んでも、核が貫かれません：" + data.stage()))
                // エンディング → スタッフロール → エピローグ
                .thenExecute(() -> {
                    passed.add("結び");
                    check(data.endingStep() == 0, "核を貫いたあと、エンディングが始まりません：" + data.endingStep());
                    long now = server.overworld().getGameTime();
                    for (int step = 1; step <= 5; step++) {
                        check(EndingService.advance(server, data, now) && data.endingStep() == step,
                                "エンディングの段取りが進みません（" + step + "つ目）：" + data.endingStep());
                    }
                    check(state.has(EndingService.REBOOTED) && state.has(EndingService.NOA_GONE) && state.has(EndingService.DOOR)
                            && state.has(EndingService.EPILOGUE) && state.has(EndingService.ENDING_DONE), "エンディングの物語の印がそろいません");
                    check(ProgressionData.get(server).epilogue(), "エンディングのあと、エピローグになりません");
                    check(!EndingService.advance(server, data, now), "スタッフロールのあとも、段取りが進みます");
                    described(server, "エンディング");
                    passed.add("エンディング");
                    passed.add("エピローグ");
                    AmemaruMod.LOGGER.info("[amemaru][finale-run] passed: {}", String.join(" → ", passed));
                    // 管理者がはじめに戻せる（ほかのテストのため）
                    EndingService.reset(server);
                    FinaleService.stop(server);
                    check(data.stage() == FinaleService.Stage.IDLE && !state.has(FinaleService.STARTED) && !state.has(FinaleSeverance.MUSUBI_DONE)
                            && !state.has(EndingService.EPILOGUE) && !ProgressionData.get(server).epilogue(), "やめても、はじめに戻りません");
                })
                .thenSucceed();
    }

    /** 管理者の {@code finale status} の行が出るか。 */
    private static void described(MinecraftServer server, String when) {
        check(!FinaleService.describe(server).isEmpty(), when + "の間、管理者の決戦のようすが出ません");
    }

    private static FakePlayer fake(ServerLevel level, String name, Vec3 at) {
        String full = "amr_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-finale-run:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
