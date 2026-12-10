package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.AdminLog;
import jp.amemaru.lostconnection.admin.BackupService;
import jp.amemaru.lostconnection.admin.DebugWatch;
import jp.amemaru.lostconnection.admin.ResetHub;
import jp.amemaru.lostconnection.admin.TestMode;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.network.s2c.WorldStateS2C;
import jp.amemaru.lostconnection.progression.DaySchedule;
import jp.amemaru.lostconnection.progression.EpilogueService;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.Conditions;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.finale.EndingService;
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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 進行の仕上げ（12月7日。その19の3の7。Phase 0-B 10章の管理者の進行と、設定の表「進行」「イベント期間」「バックアップ」）の自動テスト。
 * 進行日・物語フラグ・イベント期間はサーバー全体のものなので、ほかのテストと同時に動かない組（{@code progress_finish}）にし、終わったら戻す。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProgressFinishGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0e-6;

    private ProgressFinishGameTests() {
    }

    /** エピローグ：始めると光の扉とエピローグの会話のフラグが立ち、終えると閉じて、イベント期間が終わる。 */
    @GameTest(template = EMPTY, batch = "progress_finish")
    public static void epilogueStartAndEnd(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData data = ProgressionData.get(server);
        StoryState state = StoryState.get(server);
        boolean hadEpilogue = state.has(EndingService.EPILOGUE);
        boolean hadDoor = state.has(EndingService.DOOR);
        boolean hadDone = state.has(EndingService.ENDING_DONE);
        long start = data.eventStart();
        long end = data.eventEnd();
        boolean ended = data.eventEnded();
        boolean epilogue = data.epilogue();
        try {
            data.setEpilogue(false, 0L);
            state.remove(EndingService.EPILOGUE);
            state.remove(EndingService.DOOR);
            check(helper, EpilogueService.start(server), "エピローグに切り替わりません");
            check(helper, data.epilogue() && state.has(EndingService.EPILOGUE) && state.has(EndingService.DOOR)
                    && state.has(EndingService.ENDING_DONE), "エピローグのフラグ（光の扉・エピローグの会話）が立ちません");
            check(helper, !EpilogueService.start(server), "もうエピローグなのに、また切り替わりました");
            check(helper, WorldStateS2C.of(server).epilogue(), "世界の様子に、エピローグ中が出ません");
            check(helper, EpilogueService.end(server), "エピローグを終えられません");
            check(helper, !data.epilogue() && !state.has(EndingService.EPILOGUE) && !state.has(EndingService.DOOR),
                    "エピローグを終えても、フラグが残っています");
            check(helper, data.eventEnded() && data.eventEnd() > 0 && data.eventStart() > 0 && data.eventStart() <= data.eventEnd(),
                    "エピローグを終えたのに、イベント期間が終わりません");
            check(helper, !EpilogueService.end(server), "エピローグでないのに、終えられました");
            check(helper, EpilogueService.describe(server).size() == 4, "状態の行が4つではありません");
            // エンディングを流し終えると、エピローグに入る（進行の正本）
            EpilogueService.onEndingFinished(server);
            check(helper, data.epilogue(), "エンディングのあと、エピローグ中になりません");
        } finally {
            data.setEpilogue(epilogue, System.currentTimeMillis());
            data.setEventPeriod(start, end);
            data.setEventEnded(ended);
            restore(state, EndingService.EPILOGUE, hadEpilogue);
            restore(state, EndingService.DOOR, hadDoor);
            restore(state, EndingService.ENDING_DONE, hadDone);
        }
        helper.succeed();
    }

    /** イベント期間：はじめて進行日が決まった時に始まり、終わりは20日後の予定。世界の様子にのる。消すと、また数える。 */
    @GameTest(template = EMPTY, batch = "progress_finish")
    public static void eventPeriod(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData data = ProgressionData.get(server);
        long start = data.eventStart();
        long end = data.eventEnd();
        boolean ended = data.eventEnded();
        try {
            ResetHub.apply(server, ResetHub.Target.PERIOD);
            check(helper, data.eventStart() == 0L && data.eventEnd() == 0L && !data.eventEnded(), "イベント期間が消えません");
            long before = System.currentTimeMillis();
            check(helper, EpilogueService.ensureEventStarted(server), "イベント期間が始まりません");
            check(helper, data.eventStart() >= before && data.eventEnd() - data.eventStart() == ServerConfig.EVENT_DAYS.get() * 86_400_000L,
                    "イベント期間の終わりが、始まりから" + ServerConfig.EVENT_DAYS.get() + "日後ではありません");
            check(helper, !EpilogueService.ensureEventStarted(server), "イベント期間が、また始まりました");
            WorldStateS2C world = WorldStateS2C.of(server);
            check(helper, world.eventStart() == data.eventStart() && world.eventEnd() == data.eventEnd() && !world.eventEnded(),
                    "世界の様子に、イベント期間がのりません");
            // 進行日が変わると始まる（管理者が始めた時）
            ResetHub.apply(server, ResetHub.Target.PERIOD);
            EpilogueService.onDayChanged(server, data.day(), data.day());
            check(helper, data.eventStart() > 0L, "進行日が変わっても、イベント期間が始まりません");
        } finally {
            data.setEventPeriod(start, end);
            data.setEventEnded(ended);
        }
        helper.succeed();
    }

    /** 加護の自動強化：開いてから決まった日数たっても初撃破のない階を、一段ずつ上げる（最大まで）。初撃破のある階は上げない。 */
    @GameTest(template = EMPTY, batch = "progress_finish")
    public static void autoBlessing(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData data = ProgressionData.get(server);
        int floor = 97;
        boolean wasOpen = data.isUnlocked(floor);
        // ほかの開いた階の加護も上がるので、すべて覚えておいて戻す
        int[] blessings = new int[100];
        for (int f = 1; f < blessings.length; f++) {
            blessings[f] = data.blessing(f);
        }
        int today = Math.max(5, data.day());
        try {
            data.unlock(floor);
            data.setBlessing(floor, 0);
            data.setUnlockDay(floor, today - 1);
            EpilogueService.autoBless(server, today, 2);
            check(helper, data.blessing(floor) == 0, "開いてから1日で、加護が上がりました");
            data.setUnlockDay(floor, today - 2);
            EpilogueService.autoBless(server, today, 2);
            check(helper, data.blessing(floor) == 1, "開いてから2日たっても、加護が上がりません：" + data.blessing(floor));
            for (int i = 0; i < 6; i++) {
                EpilogueService.autoBless(server, today, 2);
            }
            check(helper, data.blessing(floor) == ProgressionData.MAX_BLESSING, "加護が最大で止まりません：" + data.blessing(floor));
            // 初撃破のある階は上げない
            data.setBlessing(floor, 0);
            data.recordFirstKill(floor, System.currentTimeMillis(), List.of("amg_blessing"));
            EpilogueService.autoBless(server, today, 2);
            check(helper, data.blessing(floor) == 0, "初撃破のある階の加護が上がりました");
            data.clearFirstKill(floor);
            // 予定にない階で、開いた日を覚えていなければ上げない
            data.setBlessing(floor, 0);
            data.setUnlockDay(floor, 0);
            check(helper, DaySchedule.plannedDay(floor) == 0, "97階が予定にあります");
            EpilogueService.autoBless(server, today, 2);
            check(helper, data.blessing(floor) == 0, "開いた日の分からない階の加護が上がりました");
            // 予定の階の開く日（1階は1日目）
            check(helper, DaySchedule.plannedDay(1) == 1, "1階の予定の日が1日目ではありません：" + DaySchedule.plannedDay(1));
        } finally {
            for (int f = 1; f < blessings.length; f++) {
                data.setBlessing(f, blessings[f]);
            }
            data.setUnlockDay(floor, 0);
            data.clearFirstKill(floor);
            if (!wasOpen) {
                data.lock(floor);
            }
        }
        helper.succeed();
    }

    /** 時刻を決めた自動解放：オフなら進めない。決めた時刻になったら1日だけ進め、同じ日にはもう進めない。 */
    @GameTest(template = EMPTY, batch = "progress_finish", timeoutTicks = 200)
    public static void autoDayAdvance(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData data = ProgressionData.get(server);
        int day = data.day();
        int stamp = data.autoDayStamp();
        boolean epilogue = data.epilogue();
        java.util.Set<Integer> opened = new java.util.TreeSet<>(data.unlockedFloors());
        long start = data.eventStart();
        long end = data.eventEnd();
        boolean ended = data.eventEnded();
        try {
            data.setEpilogue(false, 0L);
            LocalDateTime at = LocalDateTime.of(2026, 12, 8, 4, 10);
            check(helper, ServerConfig.AUTO_DAY_HOUR.get() < 0, "時刻を決めた自動解放の初期値が、オフではありません");
            check(helper, !EpilogueService.autoAdvance(server, at, -1), "自動解放がオフなのに、進みました");
            check(helper, !EpilogueService.autoAdvance(server, at.withHour(3), 4), "決めた時刻の前に、進みました");
            check(helper, EpilogueService.autoAdvance(server, at, 4), "決めた時刻になっても、進みません");
            check(helper, data.day() == day + 1, "1日だけ進んでいません：" + day + "→" + data.day());
            check(helper, !EpilogueService.autoAdvance(server, at.plusMinutes(30), 4), "同じ日に、2度進みました");
            check(helper, EpilogueService.autoAdvance(server, at.plusDays(1), 4) && data.day() == day + 2, "次の日に、進みません");
            // エピローグの間は進めない
            data.setEpilogue(true, 1L);
            check(helper, !EpilogueService.autoAdvance(server, at.plusDays(2), 4), "エピローグの間に、進みました");
        } finally {
            data.setEpilogue(epilogue, System.currentTimeMillis());
            data.setAutoDayStamp(stamp);
            ProgressionService.setDay(server, day);
            // 進めた日に開いた階を閉じ直す（ほかのテストの進行日の前提を崩さない）
            for (int floor : new java.util.ArrayList<>(data.unlockedFloors())) {
                if (!opened.contains(floor)) {
                    data.lock(floor);
                    data.setUnlockDay(floor, 0);
                }
            }
            data.setEventPeriod(start, end);
            data.setEventEnded(ended);
            ProgressionService.broadcastWorldState(server);
        }
        helper.succeed();
    }

    /** バックアップ：このModのデータとプレイヤーのデータを写す。古いものから消して、決めた数を残す。 */
    @GameTest(template = EMPTY, batch = "progress_finish")
    public static void backupAndPrune(GameTestHelper helper) throws IOException {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData.get(server).setDirty();
        Path path = BackupService.backup(server, "gametest");
        check(helper, path != null && Files.isDirectory(path), "バックアップのフォルダができません");
        check(helper, Files.isRegularFile(path.resolve("data").resolve("amemaru_progression.dat")),
                "バックアップに、進行のデータ（amemaru_progression.dat）がありません");
        check(helper, BackupService.list(server).contains(path.getFileName().toString()), "バックアップの一覧に出ません");
        Path dir = Files.createTempDirectory("amemaru_prune");
        for (String name : List.of("20261201-000000_a", "20261202-000000_b", "20261203-000000_c", "20261204-000000_d")) {
            Files.createDirectories(dir.resolve(name).resolve("data"));
            Files.writeString(dir.resolve(name).resolve("data").resolve("x.dat"), "x", StandardCharsets.UTF_8);
        }
        check(helper, BackupService.prune(dir, 2) == 2, "2つ消えません");
        check(helper, !Files.exists(dir.resolve("20261201-000000_a")) && !Files.exists(dir.resolve("20261202-000000_b"))
                && Files.isDirectory(dir.resolve("20261204-000000_d")), "古いものから消えていません");
        helper.succeed();
    }

    /** リセット：何が消えるかを見せて待ち、同じ対象を60秒のうちに確かめたときだけ。確かめは1回きり。 */
    @GameTest(template = EMPTY, batch = "progress_finish")
    public static void resetNeedsConfirm(GameTestHelper helper) {
        String who = "amg_reset_" + UUID.randomUUID().toString().substring(0, 6);
        check(helper, !ResetHub.confirm(who, ResetHub.Target.STORY), "待っていないのに、確かめられました");
        ResetHub.ask(who, ResetHub.Target.PERIOD);
        check(helper, !ResetHub.confirm(who, ResetHub.Target.STORY), "ちがう対象で、確かめられました");
        check(helper, ResetHub.confirm(who, ResetHub.Target.PERIOD), "同じ対象なのに、確かめられません");
        check(helper, !ResetHub.confirm(who, ResetHub.Target.PERIOD), "確かめが2度使えました");
        check(helper, ResetHub.Target.of("progress") == ResetHub.Target.PROGRESS && ResetHub.Target.of("nothing") == null,
                "対象の名前が読めません");
        // 進行のリセットの中身（サーバーのデータでなく、新しいデータで確かめる）
        ProgressionData fresh = new ProgressionData();
        fresh.setDay(9);
        fresh.unlock(5);
        fresh.setBlessing(5, 2);
        fresh.setEpilogue(true, 1L);
        fresh.setEventPeriod(10L, 20L);
        fresh.resetProgress(List.of(1));
        check(helper, fresh.day() == 1 && fresh.unlockedFloors().equals(java.util.Set.of(1)) && fresh.blessing(5) == 0
                && !fresh.epilogue() && fresh.eventStart() == 0L && fresh.unlockDay(1) == 1, "進行のリセットで、初めに戻りません");
        helper.succeed();
    }

    /** テストモード：公開の時期（進行日・章）だけを見ずに確かめる。ほかの条件（物語フラグ）は同じに見る。管理者の印は本人だけ。 */
    @GameTest(template = EMPTY, batch = "progress_finish")
    public static void testModePreview(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer admin = fake(helper.getLevel(), "tm_admin");
        FakePlayer other = fake(helper.getLevel(), "tm_other");
        int day = ProgressionData.get(server).day();
        try {
            JsonObject later = new JsonObject();
            later.addProperty("day_min", Math.min(ProgressionData.MAX_DAY, day + 3));
            Conditions future = Conditions.parse(later);
            check(helper, !future.test(admin, null) && future.testPreview(admin, null) && future.unreleased(admin, null),
                    "まだの日の条件が、公開前として見えません");
            JsonObject flagged = new JsonObject();
            flagged.addProperty("day_min", Math.min(ProgressionData.MAX_DAY, day + 3));
            JsonArray flags = new JsonArray();
            flags.add("amemaru:gametest/never_set_flag");
            flagged.add("flags_all", flags);
            Conditions locked = Conditions.parse(flagged);
            check(helper, !locked.testPreview(admin, null) && !locked.unreleased(admin, null),
                    "物語フラグの足りない会話まで、テストモードで見えます");
            JsonObject now = new JsonObject();
            now.addProperty("day_min", 0);
            check(helper, !Conditions.parse(now).unreleased(admin, null), "公開された会話が、公開前として見えます");
            check(helper, !TestMode.active(admin), "はじめからテストモードです");
            check(helper, TestMode.set(admin, true) && TestMode.active(admin) && !TestMode.active(other), "テストモードが本人だけに付きません");
            check(helper, !TestMode.set(admin, true), "2度付けても、変わったことになります");
        } finally {
            TestMode.set(admin, false);
        }
        check(helper, !TestMode.active(admin), "テストモードが外れません");
        helper.succeed();
    }

    /** 操作の記録：ワールドのファイルに、日時・だれ・何をの1行が足され、新しいものから読める。 */
    @GameTest(template = EMPTY, batch = "progress_finish")
    public static void adminLogFile(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String mark = "gametest-" + UUID.randomUUID();
        AdminLog.append(server, "tester", mark);
        List<String> latest = AdminLog.latest(server, 1);
        check(helper, latest.size() == 1 && latest.get(0).contains("\ttester\t" + mark), "操作の記録に、1行が残りません：" + latest);
        check(helper, latest.get(0).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\t.*"), "日時がありません：" + latest.get(0));
        helper.succeed();
    }

    /** ヘイトの表：いちばん近い敵の表を、高い順に出す。いま狙っている人がわかる。 */
    @GameTest(template = EMPTY, batch = "progress_finish")
    public static void hateTable(GameTestHelper helper) {
        FakePlayer tank = fake(helper.getLevel(), "hate_tank");
        FakePlayer dealer = fake(helper.getLevel(), "hate_dealer");
        AmemaruMob mob = helper.spawnWithNoFreeWill(ModEntities.KAKEKIBA_WOLF.get(), new BlockPos(1, 1, 1));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 2.5));
        tank.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        dealer.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        try {
            mob.onDamagedBy(tank, 10.0);
            mob.onDamagedBy(dealer, 30.0);
            check(helper, DebugWatch.nearest(tank, DebugWatch.HATE_RANGE) == mob, "いちばん近い敵が見つかりません");
            List<Map.Entry<String, Double>> rows = DebugWatch.ranked(helper.getLevel().getServer(), mob, DebugWatch.HATE_ROWS);
            check(helper, rows.size() == 2 && rows.get(0).getValue() > rows.get(1).getValue() - EPSILON
                    && Math.abs(rows.get(0).getValue() - mob.threatOf(dealer.getUUID())) < EPSILON, "ヘイトの表が、高い順ではありません：" + rows);
            check(helper, !DebugWatch.line(tank).getString().isEmpty(), "ヘイトの行が空です");
            check(helper, DebugWatch.hate(tank, true) && DebugWatch.watchingHate(tank) && DebugWatch.hate(tank, false)
                    && !DebugWatch.watchingHate(tank), "ヘイトの表の出し入れができません");
        } finally {
            mob.discard();
        }
        helper.succeed();
    }

    private static void restore(StoryState state, net.minecraft.resources.ResourceLocation flag, boolean had) {
        if (had) {
            state.add(flag);
        } else {
            state.remove(flag);
        }
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "amg_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-progress:" + name).getBytes(StandardCharsets.UTF_8));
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
