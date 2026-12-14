package jp.amemaru.lostconnection.tower.finale;

import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.ConnectionS2C;
import jp.amemaru.lostconnection.network.s2c.FinaleS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.town.MessageBoardService;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 最終決戦の段階3「問いかけ」と、NULLとの対話（12月7日。Phase 8 その19の2の2）。Phase 0-A 17章の進行の表「戦闘が止まり、NULLが全員に
 * 問う。答えと寄せ書きが光になってコアへ流れ込み、20日間のコネクション量が『決戦の加護』に変わる」・「NULLの問いかけと、答えが光になる
 * 演出」・「NULLとの対話（段階3と4の間）」と、13章の「最終決戦では、『輝き段階＋加護の星』が『決戦の加護』になる。NULLの『零化の障壁』が
 * 短くなり、全員の被ダメージが最大15%減る」。
 *
 * <p>段取り（{@link FinaleData#questionStep}）：</p>
 * <ol start="0">
 *   <li>戦いが止まったあとの、ひと息（{@link #HUSH_TICKS}）</li>
 *   <li>問いの場面（{@code story_events/floor20/question}。どこにいる人の画面にも）。NULL「傷つくと知っていながら、なぜ誰かと
 *       つながろうとするのですか」（確定の問い）</li>
 *   <li>答えを受け付ける（{@link #ANSWER_SECONDS} 秒。みんな答えたら、5秒で閉じる）。答えの画面：確定の4つの答えと、20字までの自由記述
 *       （任意。NGワードは＊で伏せる。管理者が隠せる）。答えた人から、その人の所から光の糸がリンク・コアへ伸びる（コネリアの人の光は、空を
 *       越えていく）。寄せ書きと自由記述が、光の中に文字として流れる</li>
 *   <li>NULL の返答：一番多かった答えで変わる（どれでも同じ結末へ進む）【補完】</li>
 *   <li>決戦の加護：答えと寄せ書きが光になってリンク・コアへ流れこみ、20日間のコネクション量が決戦の加護に変わる（{@link #blessing}）</li>
 *   <li>NULLとの対話の場面（{@code story_events/floor20/dialogue}。確定の台詞）</li>
 *   <li>段階4「最終断絶」へ（{@link FinaleSeverance}）</li>
 * </ol>
 */
public final class FinaleQuestion {
    /** 答えの数（確定の4つ）。 */
    public static final int CHOICES = 4;
    /** 答えを受け付ける秒。 */
    public static final int ANSWER_SECONDS = 120;
    /** 自由記述の長さ（字）。 */
    public static final int TEXT_MAX = 20;
    public static final ResourceLocation QUESTION_EVENT = AmemaruMod.id("floor20/question");
    public static final ResourceLocation DIALOGUE_EVENT = AmemaruMod.id("floor20/dialogue");
    /** 段階3が始まったことの、サーバーの物語の印。 */
    public static final ResourceLocation QUESTION_DONE = AmemaruMod.id("ch4/finale_question");
    /** 戦いが止まってから、問いの場面まで（tick）。 */
    public static final int HUSH_TICKS = 60;
    /** NULL の返答から、決戦の加護まで（tick）。 */
    public static final int REPLY_TICKS = 140;
    /** 決戦の加護から、対話の場面まで（tick）。 */
    public static final int BLESSING_TICKS = 160;
    /** 決戦の加護で、受けるダメージが減る割合の上限（13章「最大15%」）。 */
    public static final double GUARD_MAX = 0.15;
    /** 決戦の加護で、零化の障壁が短くなる割合の上限【補完】。 */
    public static final double BARRIER_MAX = 0.5;
    /** 大結晶が砕けたときに、決戦の加護から引く点【補完】。 */
    public static final double BROKEN_POINTS = 1.5;
    /** 答えの色（答えの光と、答えの画面。0〜3）。 */
    public static final int[] COLORS = {0xFFD27A, 0x9FD8FF, 0xB8F0A0, 0xE8D8FF};

    public enum Result { OK, CLOSED, ALREADY, BAD_CHOICE, TOO_LONG }

    private FinaleQuestion() {
    }

    // ================================================================ 段取り

    /** 段階3が始まった（{@link FinaleService#beginQuestion}）。 */
    static void begin(MinecraftServer server, FinaleData data, long now) {
        data.questionStep = 0;
        data.questionNext = now + HUSH_TICKS;
        data.replyChoice = -1;
        data.setDirty();
        StoryState.get(server).add(QUESTION_DONE);
    }

    /** 段階3の毎 tick（{@link FinaleService} が5 tick ごとに呼ぶ）。 */
    static void tick(MinecraftServer server, FinaleData data, long now) {
        switch (data.questionStep) {
            case 0 -> {
                if (now >= data.questionNext) {
                    StoryEventManager.adminTrigger(QUESTION_EVENT, everyone(server), true);
                    advance(data, 1, now + sceneTicks(QUESTION_EVENT, 300));
                }
            }
            case 1 -> {
                if (now >= data.questionNext) {
                    openAnswers(server, data, now);
                }
            }
            case 2 -> {
                if (now % 50 == 2) {
                    floatOne(server, data);
                }
                if (allAnswered(server, data) && data.questionNext > now + 100) {
                    data.questionNext = now + 100;
                    data.setDirty();
                }
                if (now >= data.questionNext) {
                    closeAnswers(server, data, now);
                }
            }
            case 3 -> {
                if (now >= data.questionNext) {
                    decideBlessing(server, data);
                    advance(data, 4, now + BLESSING_TICKS);
                }
            }
            case 4 -> {
                if (now >= data.questionNext) {
                    StoryEventManager.adminTrigger(DIALOGUE_EVENT, everyone(server), true);
                    advance(data, 5, now + sceneTicks(DIALOGUE_EVENT, 1200));
                }
            }
            default -> {
                if (now >= data.questionNext) {
                    FinaleSeverance.begin(server);
                }
            }
        }
    }

    private static void advance(FinaleData data, int step, long next) {
        data.questionStep = step;
        data.questionNext = next;
        data.setDirty();
    }

    /** 答えを受け付け始める（全員の画面に答えの画面）。 */
    static void openAnswers(MinecraftServer server, FinaleData data, long now) {
        advance(data, 2, now + ANSWER_SECONDS * 20L);
        // ようす（答えの受付）を先に送ってから、画面を開かせる（画面は、受付の外だと自分で閉じる）
        FinaleService.syncAll(server);
        CompoundTag tag = event("question_open");
        tag.putInt("seconds", ANSWER_SECONDS);
        for (ServerPlayer p : everyone(server)) {
            if (!data.answers.containsKey(p.getUUID())) {
                ModNetwork.sendTo(p, new FinaleS2C(tag));
            }
        }
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.question.open", ANSWER_SECONDS),
                AnnouncementS2C.Kind.STORY);
    }

    /** 答えを締める：答えの画面を閉じ、一番多かった答えで NULL が返す。 */
    static void closeAnswers(MinecraftServer server, FinaleData data, long now) {
        int choice = majority(data);
        data.replyChoice = choice;
        advance(data, 3, now + REPLY_TICKS);
        CompoundTag tag = event("question_close");
        FinaleRematch.sendEvent(server, tag);
        int[] counts = data.answerCounts();
        FinaleRematch.tell(server, Component.translatable("finale.amemaru.question.result", counts[0], counts[1], counts[2],
                counts[3]).withStyle(ChatFormatting.AQUA));
        String text = Component.translatable("finale.amemaru.null_reply." + choice).getString();
        for (ServerPlayer p : everyone(server)) {
            ModNetwork.sendTo(p, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, "NULL", text, 120));
        }
        AmemaruMod.LOGGER.info("[amemaru] Finale: answers closed ({} answered, {} {} {} {}, reply {})", data.answers.size(), counts[0],
                counts[1], counts[2], counts[3], choice);
        FinaleService.syncAll(server);
    }

    /** 一番多かった答え（同じ数なら、先の答え。だれも答えていなければ「わからない。でも、ここにいる」）【補完】。 */
    public static int majority(FinaleData data) {
        int[] counts = data.answerCounts();
        int best = -1;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0 && (best < 0 || counts[i] > counts[best])) {
                best = i;
            }
        }
        return best < 0 ? CHOICES - 1 : best;
    }

    /** みんな答えたか（観戦の人は数えない。12月14日：2回目からの決戦なら、加わった人だけ）。 */
    static boolean allAnswered(MinecraftServer server, FinaleData data) {
        boolean any = false;
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            if (p.isSpectator()) {
                continue;
            }
            any = true;
            if (!data.answers.containsKey(p.getUUID())) {
                return false;
            }
        }
        return any;
    }

    // ================================================================ 答える

    /** 答える（答えの画面から。一人一度。{@code raw} は自由記述で、空でよい）。 */
    public static Result answer(ServerPlayer player, int choice, @Nullable String raw) {
        return answer(player, choice, raw, null);
    }

    /** 答える（{@code words}：自由記述で伏せる言葉。null なら設定の NGワード。自動テストから渡す）。 */
    public static Result answer(ServerPlayer player, int choice, @Nullable String raw, @Nullable List<? extends String> words) {
        MinecraftServer server = player.server;
        FinaleData data = FinaleData.get(server);
        // 12月14日：2回目からの決戦なら、加わった人だけが答える
        if (FinaleService.stage(server) != FinaleService.Stage.QUESTION || data.questionStep != 2 || !FinaleRematch.inFinale(player)) {
            return Result.CLOSED;
        }
        if (data.answers.containsKey(player.getUUID())) {
            return Result.ALREADY;
        }
        if (choice < 0 || choice >= CHOICES) {
            return Result.BAD_CHOICE;
        }
        String text = MessageBoardService.clean(raw);
        if (MessageBoardService.length(text) > TEXT_MAX) {
            return Result.TOO_LONG;
        }
        text = words == null ? MessageBoardService.mask(text) : MessageBoardService.mask(text, words);
        String name = player.getGameProfile().getName();
        data.answers.put(player.getUUID(), choice);
        data.answerNames.put(player.getUUID(), name);
        if (!text.isEmpty()) {
            data.answerTexts.put(player.getUUID(), text);
        }
        data.setDirty();
        light(player, choice);
        if (!text.isEmpty()) {
            floatText(server, text, name);
            // 12月7日（その19の3の2）：隠し称号「答えた人」（最終決戦の問いに、自分の言葉で答える）。12月14日：これまでの決戦に
            // 加わった人（2回目の参加）には出さない（ご判断「称号とユニークは2回目の参加だった場合にはなし。一人一回は手に入る」）
            if (FinaleRematch.rewardable(player)) {
                jp.amemaru.lostconnection.guild.TitleService.onEvent(player, EndingService.ANSWERED_EVENT);
            }
        }
        player.displayClientMessage(Component.translatable("finale.amemaru.question.answered",
                Component.translatable("finale.amemaru.answer." + choice)).withStyle(ChatFormatting.AQUA), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        FinaleService.syncAll(server);
        return Result.OK;
    }

    /** 自動テスト：段階3にして、すぐ答えを受け付ける（場面なし。締め切りは1時間後）。 */
    public static void testOpen(MinecraftServer server) {
        FinaleService.testInvasion(server, 10000.0, 0.6);
        FinaleService.beginQuestion(server);
        FinaleData data = FinaleData.get(server);
        data.questionStep = 2;
        data.questionNext = server.overworld().getGameTime() + 20L * 3600L;
        data.setDirty();
    }

    /** 管理者：段取りを今すぐ次へ進める（問いの場面を飛ばす・答えの受付を締める・対話を飛ばす）。進めたら true。 */
    public static boolean skip(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        if (FinaleService.stage(server) != FinaleService.Stage.QUESTION) {
            return false;
        }
        data.questionNext = server.overworld().getGameTime();
        data.setDirty();
        return true;
    }

    /** 管理者：答えの一覧（チャット）。 */
    public static List<Component> describe(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        List<Component> out = new ArrayList<>();
        int[] counts = data.answerCounts();
        out.add(Component.translatable("commands.amemaru.finale.answers.head", data.answers.size(), counts[0], counts[1], counts[2], counts[3]));
        for (Map.Entry<UUID, Integer> e : data.answers.entrySet()) {
            String text = data.answerTexts.getOrDefault(e.getKey(), "");
            out.add(Component.translatable("commands.amemaru.finale.answers.line", data.answerNames.getOrDefault(e.getKey(), "?"),
                    e.getValue() + 1, text.isEmpty() ? "―" : "「" + text + "」",
                    data.hiddenTexts.contains(e.getKey()) ? Component.translatable("commands.amemaru.board.hidden_mark").getString() : ""));
        }
        return out;
    }

    /** 管理者：自由記述を隠す・戻す。答えていれば true。 */
    public static boolean setHidden(MinecraftServer server, UUID who, boolean hidden) {
        FinaleData data = FinaleData.get(server);
        if (!data.answers.containsKey(who)) {
            return false;
        }
        if (hidden) {
            data.hiddenTexts.add(who);
        } else {
            data.hiddenTexts.remove(who);
        }
        data.setDirty();
        return true;
    }

    /** 答えた人の所から、光の糸（塔ならリンク・コアへ、街なら空へ）。同じ世界にいる人の画面で描く。 */
    static void light(ServerPlayer player, int choice) {
        CompoundTag tag = event("answer_light");
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY() + 1.0);
        tag.putDouble("z", player.getZ());
        tag.putInt("choice", choice);
        tag.putInt("id", player.getId());
        for (ServerPlayer p : player.serverLevel().players()) {
            if (FinaleRematch.inFinale(p)) {
                ModNetwork.sendTo(p, new FinaleS2C(tag));
            }
        }
    }

    /** 自由記述か寄せ書きを一つ、光の中に流す。 */
    static void floatOne(MinecraftServer server, FinaleData data) {
        List<String[]> pool = new ArrayList<>();
        for (Map.Entry<UUID, String> e : data.answerTexts.entrySet()) {
            if (!data.hiddenTexts.contains(e.getKey())) {
                pool.add(new String[]{e.getValue(), data.answerNames.getOrDefault(e.getKey(), "")});
            }
        }
        for (MessageBoardService.Entry e : MessageBoardService.lines(server)) {
            pool.add(new String[]{e.text(), e.name()});
        }
        if (pool.isEmpty()) {
            return;
        }
        String[] pick = pool.get(server.overworld().getRandom().nextInt(pool.size()));
        floatText(server, pick[0], pick[1]);
    }

    /** ことばを、20階ではリンク・コアのまわりに、街では大結晶のまわりに浮かべる。 */
    static void floatText(MinecraftServer server, String text, String name) {
        FloorDef def = FinaleService.floorDef();
        FloorFeatures.Finale f = FinaleService.def();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (def != null && f != null && tower != null) {
            Vec3 core = def.world(f.core());
            CompoundTag tag = floatTag(text, name, core, f.coreRadius() + 4.0);
            for (ServerPlayer p : tower.players()) {
                if (p.distanceToSqr(core) <= 160.0 * 160.0 && FinaleRematch.inFinale(p)) {
                    ModNetwork.sendTo(p, new ConnectionS2C("board_float", tag));
                }
            }
        }
        Optional<Vec3> crystal = MessageBoardService.crystal(server);
        if (crystal.isPresent()) {
            CompoundTag tag = floatTag(text, name, crystal.get(), 0.0);
            for (ServerPlayer p : server.overworld().players()) {
                if (p.distanceToSqr(crystal.get()) <= MessageBoardService.FLOAT_RANGE * MessageBoardService.FLOAT_RANGE && FinaleRematch.inFinale(p)) {
                    ModNetwork.sendTo(p, new ConnectionS2C("board_float", tag));
                }
            }
        }
    }

    private static CompoundTag floatTag(String text, String name, Vec3 at, double radius) {
        CompoundTag tag = new CompoundTag();
        tag.putString("n", name);
        tag.putString("t", text);
        tag.putDouble("x", at.x);
        tag.putDouble("y", at.y);
        tag.putDouble("z", at.z);
        if (radius > 0.0) {
            tag.putDouble("r", radius);
        }
        return tag;
    }

    // ================================================================ 決戦の加護

    /**
     * 決戦の加護（0〜1）【補完】：13章の「輝き段階＋加護の星」を点にし（輝き段階1〜10・加護の星0〜5）、段階2の零化の波が削った決戦の
     * コネクション量の割合だけ減らし、大結晶が砕けていれば {@link #BROKEN_POINTS} 引く。（点 − 1）÷ 9 で、輝き段階10（「結晶の加護・満」）
     * なら、零化の波を受けていなければ最大。加護の星は、零化の波で削られたぶんを埋める。
     */
    public static double blessing(int stage, int stars, double erosion, boolean crystalBroken) {
        double points = (Math.max(1, stage) + Math.max(0, stars)) * (1.0 - Math.max(0.0, Math.min(1.0, erosion)))
                - (crystalBroken ? BROKEN_POINTS : 0.0);
        return Math.max(0.0, Math.min(1.0, (points - 1.0) / 9.0));
    }

    /** 決戦の加護を決めて、知らせる（答えと寄せ書きが光になってリンク・コアへ流れこむ）。 */
    static void decideBlessing(MinecraftServer server, FinaleData data) {
        int stage = ConnectionService.stage(server);
        int stars = ConnectionService.stars(server);
        data.blessingStage = stage;
        data.blessingStars = stars;
        data.blessing = blessing(stage, stars, data.erosion, data.crystalBroken);
        data.setDirty();
        int pct = (int) Math.round(data.blessing * 100.0);
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.blessing.flow"), AnnouncementS2C.Kind.STORY);
        FinaleRematch.tell(server, Component.translatable("finale.amemaru.blessing.detail", pct, stage, stars,
                (int) Math.round(data.erosion * 100.0), data.crystalBroken ? Component.translatable("finale.amemaru.blessing.broken")
                        : Component.literal(""), (int) Math.round(GUARD_MAX * data.blessing * 100.0),
                (int) Math.round(BARRIER_MAX * data.blessing * 100.0)).withStyle(ChatFormatting.GOLD));
        CompoundTag tag = event("blessing");
        tag.putFloat("blessing", (float) data.blessing);
        FinaleRematch.sendEvent(server, tag);
        for (ServerPlayer p : everyone(server)) {
            p.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.MASTER, 1.0F, 1.2F);
        }
        AmemaruMod.LOGGER.info("[amemaru] Finale: blessing {}% (stage {}, stars {}, erosion {}%, crystal {})", pct, stage, stars,
                Math.round(data.erosion * 100.0), data.crystalBroken ? "broken" : "held");
        FinaleService.syncAll(server);
    }

    // ================================================================ 道具

    /** 場面の長さ（tick。待つ手順の tick の合計と、最後の手順）。場面がなければ {@code fallback}。 */
    public static int sceneTicks(ResourceLocation id, int fallback) {
        StoryEventDef def = StoryEventManager.get(id);
        if (def == null) {
            return fallback;
        }
        int total = 0;
        int last = 0;
        for (StoryEventDef.Step step : def.steps()) {
            JsonObject json = step.json();
            int ticks = json.has("ticks") ? json.get("ticks").getAsInt() : 0;
            boolean wait = !json.has("wait") || json.get("wait").getAsBoolean();
            if (wait) {
                total += ticks;
                last = 0;
            } else {
                last = Math.max(last, ticks);
            }
        }
        return total + last + 20;
    }

    /** どこにいる人も（観戦の人も、場面と字幕は見る）。12月14日：2回目からの決戦なら、加わった人だけ。 */
    static List<ServerPlayer> everyone(MinecraftServer server) {
        return new ArrayList<>(FinaleRematch.audience(server));
    }

    static CompoundTag event(String kind) {
        CompoundTag tag = new CompoundTag();
        tag.putString("event", kind);
        return tag;
    }
}
