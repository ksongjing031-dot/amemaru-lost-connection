package jp.amemaru.lostconnection.progression;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.finale.EndingService;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 12月7日（その19の3の7）：進行の仕上げ（Phase 0-B 10章「管理者主導の進行…Phase 8で仕上げを作ります」・4章「エピローグ中か」・
 * 設定の表「時刻を決めた自動解放、加護の自動強化」「イベント期間：開始日時と終了日時（記録と表示用。進行そのものは管理者が行う）」）。
 *
 * <ul>
 *   <li>エピローグ：{@code /amemaru admin epilogue start} で「エピローグの街」に切り替える（エピローグの会話・光の扉。エンディングを
 *       流さずに切り替えるときも）。エンディングを流し終えると、自動でエピローグに入る。{@code epilogue end} でエピローグを終える（エピローグ
 *       の会話と光の扉を閉じ、イベント期間を終える。街と塔はそのまま遊べる）</li>
 *   <li>イベント期間：はじめて進行日が決まった（管理者が始めた）時を始まりに、{@code eventDays}（20）日後を終わりの予定として残す。
 *       エピローグを終えた時が、ほんとうの終わり</li>
 *   <li>時刻を決めた自動解放（設定 {@code autoDayHour}。オフ）：毎日その時刻に、進行日を1日進める（その日の階が開く）</li>
 *   <li>加護の自動強化（設定 {@code autoBlessing}。オフ）：進行日が変わったとき、開いてから {@code autoBlessingDays} 日たっても初撃破のない
 *       階の「結晶の加護」を一段上げる（最大まで）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class EpilogueService {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm");

    private EpilogueService() {
    }

    // ================================================================ エピローグ

    /** エピローグの街に切り替える。もうエピローグなら false。 */
    public static boolean start(MinecraftServer server) {
        ProgressionData data = ProgressionData.get(server);
        StoryState state = StoryState.get(server);
        boolean changed = !data.epilogue() || !state.has(EndingService.EPILOGUE) || !state.has(EndingService.DOOR);
        state.add(EndingService.ENDING_DONE);
        state.add(EndingService.EPILOGUE);
        state.add(EndingService.DOOR);
        data.setEpilogue(true, System.currentTimeMillis());
        // 12月7日（20階の装備の組）：エンディングを流さずに切り替えたときも、20階の記念品「零の残光」を、いる人みんなに
        jp.amemaru.lostconnection.tower.finale.ZeroAfterglow.giveAll(server);
        // 12月8日（20階の祈願の組）：世界の祈願（エンディングのあとの祈願）の札も
        jp.amemaru.lostconnection.gacha.EndingWishGift.giveAll(server);
        if (changed) {
            ProgressionService.broadcast(server, Component.translatable("message.amemaru.epilogue.started"), AnnouncementS2C.Kind.STORY);
            AmemaruMod.LOGGER.info("[amemaru] Epilogue started");
        }
        jp.amemaru.lostconnection.tower.finale.FinaleService.syncAll(server);
        return changed;
    }

    /** エピローグを終える（エピローグの会話と光の扉を閉じ、イベント期間を終える）。エピローグでなければ false。 */
    public static boolean end(MinecraftServer server) {
        ProgressionData data = ProgressionData.get(server);
        StoryState state = StoryState.get(server);
        if (!data.epilogue() && !state.has(EndingService.EPILOGUE)) {
            return false;
        }
        state.remove(EndingService.EPILOGUE);
        state.remove(EndingService.DOOR);
        data.setEpilogue(false, System.currentTimeMillis());
        long now = System.currentTimeMillis();
        data.setEventPeriod(data.eventStart() == 0 ? now : data.eventStart(), now);
        data.setEventEnded(true);
        ProgressionService.broadcast(server, Component.translatable("message.amemaru.epilogue.ended"), AnnouncementS2C.Kind.STORY);
        jp.amemaru.lostconnection.tower.finale.FinaleService.syncAll(server);
        AmemaruMod.LOGGER.info("[amemaru] Epilogue ended; the event period is over");
        return true;
    }

    /** エンディングを流し終えた（{@code EndingService}）：エピローグに入る。 */
    public static void onEndingFinished(MinecraftServer server) {
        ProgressionData.get(server).setEpilogue(true, System.currentTimeMillis());
    }

    // ================================================================ イベント期間・加護の自動強化

    /** 進行日が変わった（{@link ProgressionService#setDay}）。 */
    public static void onDayChanged(MinecraftServer server, int before, int now) {
        ensureEventStarted(server);
        if (now > before && ServerConfig.AUTO_BLESSING.get()) {
            autoBless(server, now, ServerConfig.AUTO_BLESSING_DAYS.get());
        }
    }

    /** イベント期間がまだ決まっていなければ、今を始まりにする（終わりは {@code eventDays} 日後の予定）。決めたら true。 */
    public static boolean ensureEventStarted(MinecraftServer server) {
        ProgressionData data = ProgressionData.get(server);
        if (data.eventStart() != 0L) {
            return false;
        }
        long now = System.currentTimeMillis();
        data.setEventPeriod(now, now + ServerConfig.EVENT_DAYS.get() * 86_400_000L);
        AmemaruMod.LOGGER.info("[amemaru] Event period started (planned {} days)", ServerConfig.EVENT_DAYS.get());
        return true;
    }

    /** 開いてから {@code days} 日たっても初撃破のない階の加護を一段上げる。上げた階の数。 */
    public static int autoBless(MinecraftServer server, int today, int days) {
        ProgressionData data = ProgressionData.get(server);
        int raised = 0;
        for (int floor : new ArrayList<>(data.unlockedFloors())) {
            // 開いた日を覚えていない階（この仕組みの前に開いた階）は、予定で開く日とみなす
            int opened = data.unlockDay(floor) > 0 ? data.unlockDay(floor) : DaySchedule.plannedDay(floor);
            if (opened <= 0 || today - opened < days || data.firstKill(floor) != null) {
                continue;
            }
            int steps = data.blessing(floor);
            if (steps >= ProgressionData.MAX_BLESSING) {
                continue;
            }
            data.setBlessing(floor, steps + 1);
            FloorDef def = FloorDefs.byNumber(floor);
            ProgressionService.broadcast(server, Component.translatable("message.amemaru.blessing.auto",
                    def != null ? Component.literal(def.title()) : Component.translatable("message.amemaru.floor.number", floor),
                    data.blessing(floor) * 5), AnnouncementS2C.Kind.EVENT);
            raised++;
        }
        if (raised > 0) {
            AmemaruMod.LOGGER.info("[amemaru] Crystal blessing rose automatically on {} floor(s)", raised);
        }
        return raised;
    }

    // ================================================================ 時刻を決めた自動解放

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_TICK = Perf.key(EpilogueService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 1200 != 77) {
            return;
        }
        autoAdvance(event.getServer(), LocalDateTime.now(), ServerConfig.AUTO_DAY_HOUR.get());
    }

    /** 決まった時刻（{@code hour}。負ならオフ）になっていれば（その日まだなら）、進行日を1日進める。進めたら true。 */
    public static boolean autoAdvance(MinecraftServer server, LocalDateTime now, int hour) {
        if (hour < 0 || now.getHour() != hour) {
            return false;
        }
        ProgressionData data = ProgressionData.get(server);
        int stamp = Integer.parseInt(now.format(STAMP));
        if (data.autoDayStamp() == stamp || data.day() >= ProgressionData.MAX_DAY || data.epilogue()) {
            return false;
        }
        data.setAutoDayStamp(stamp);
        jp.amemaru.lostconnection.admin.BackupService.backup(server, "day" + (data.day() + 1));
        int next = ProgressionService.setDay(server, data.day() + 1);
        AmemaruMod.LOGGER.info("[amemaru] Day advanced automatically to {} ({}:00)", next, hour);
        return true;
    }

    // ================================================================ 管理者の確かめ

    /** エピローグ・イベント期間・自動の進行の状態（管理者のコマンド）。 */
    public static List<Component> describe(MinecraftServer server) {
        ProgressionData data = ProgressionData.get(server);
        List<Component> out = new ArrayList<>();
        String since = data.epilogueSince() > 0 ? show(data.epilogueSince()) : "-";
        out.add(Component.translatable(data.epilogue() ? "commands.amemaru.epilogue.on"
                : data.epilogueSince() > 0 ? "commands.amemaru.epilogue.was" : "commands.amemaru.epilogue.off", since)
                .withStyle(ChatFormatting.AQUA));
        out.add(Component.translatable(data.eventEnded() ? "commands.amemaru.period.ended" : "commands.amemaru.period.planned",
                data.eventStart() > 0 ? show(data.eventStart()) : "-", data.eventEnd() > 0 ? show(data.eventEnd()) : "-"));
        int hour = ServerConfig.AUTO_DAY_HOUR.get();
        out.add(Component.translatable(hour < 0 ? "commands.amemaru.auto_day.off" : "commands.amemaru.auto_day.on", hour));
        out.add(Component.translatable(ServerConfig.AUTO_BLESSING.get() ? "commands.amemaru.auto_blessing.on" : "commands.amemaru.auto_blessing.off",
                ServerConfig.AUTO_BLESSING_DAYS.get()));
        return out;
    }

    private static String show(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).format(SHOW);
    }
}
