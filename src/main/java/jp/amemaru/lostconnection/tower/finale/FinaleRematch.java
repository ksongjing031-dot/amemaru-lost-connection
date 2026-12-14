package jp.amemaru.lostconnection.tower.finale;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.FinaleS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.TowerData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * 2回目からの最終決戦（12月14日。ご指示「2回目以降、ラスボスをコマンドなしで行えるように仕組みを用意する」）。
 *
 * <p>ご判断：くり返すのはエンディングまで（エンディングとスタッフロールはとばせる）・加わるのは参加を選んだ人だけ・始めるのはガルドに
 * 話して・称号とユニーク装備は、2回目の参加ならなし（一人一回は手に入る）。</p>
 *
 * <ul>
 *   <li>呼びかける：1回目の決戦（光が核を貫くまで）とエンディングが終わったあと、ガルドに「もう一度、決戦に挑む」（1分後か5分後に出陣）。
 *       だれでも。ほかの人には、チャットに呼びかけと［加わる］のボタン。設定 {@code finaleRematch} で止められる。取りやめたあとは
 *       {@link #CANCEL_COOLDOWN_TICKS} 待つ【補完】</li>
 *   <li>加わる：予告の間・出陣式・四つの環の間（あとから加わった人は、少ない隊へ）。ガルドに話すか、［加わる］
 *       （{@code /amemaru rematch join}）。やめる：予告の間だけ（{@code /amemaru rematch leave}）。呼びかけた人は、ガルドに話して取りやめる</li>
 *   <li>加わった人だけが、出陣式（大結晶のまわりへ集めてから）・四つの環・NULL・問いかけ・最終断絶・結び・エンディング・スタッフロールを
 *       見る。ほかの人には、場面・知らせ・決戦の札・HUD が消える演出を出さない（{@link #audience}・{@link #inFinale}）。役割（防衛隊・支援隊）
 *       は見ず、みな本隊。コネリアの「大結晶の防衛」と補給結晶・前線の補給箱はしない（街にいる、加わっていない人を巻きこまないため）【補完】</li>
 *   <li>加わっていない人は、決戦の間は塔の門から20階へ行けない（{@link #blocksFloor}）【補完】</li>
 *   <li>エンディング（再起動・コネリアの場面）は Esc でとばせる（スタッフロールは前から Esc でとばせる）。光の扉・エピローグ・記念品・
 *       世界の祈願の札は、1回目のときのまま変えない</li>
 *   <li>称号（中枢に至りし者・答えた人）とユニーク装備「零の欠片」は、これまでの決戦に加わっていない人だけ（{@link #rewardable}。
 *       どの回でも同じ）。零の欠片はサーバーにひとつだけ（0-A 23章の唯一性）なので、まだだれも持っていないときだけ渡る</li>
 * </ul>
 */
public final class FinaleRematch {
    /** 呼びかけから出陣式までの分（ガルドの会話で選ぶ。すぐ・仲間を待つ）。 */
    public static final int SOON_MINUTES = 1;
    public static final int WAIT_MINUTES = 5;
    public static final int MAX_MINUTES = 10;
    /** 呼びかけを取りやめたあと、次に呼びかけられるまで（tick。2分）【補完】。 */
    public static final long CANCEL_COOLDOWN_TICKS = 2400L;
    /** 称号「中枢に至りし者」（持っている人は、前の決戦に加わっていた）。 */
    public static final ResourceLocation JOINED_TITLE = AmemaruMod.id("core_reacher");
    /** 会話の条件に使う印（サーバーの物語フラグではなく、いまの様子から決める。{@link #flag}）。 */
    public static final String FLAG_PREFIX = "finale/rematch_";
    /** チャットの［加わる］が打つコマンド。 */
    public static final String JOIN_COMMAND = "/amemaru rematch join";

    private static long nextStartAt;
    private static boolean skipBuildCheck;
    /** 出陣の前に、大結晶のまわりへ集めた人（出陣式で、もう一度は集めない）。 */
    private static final java.util.Set<UUID> GATHERED = new java.util.HashSet<>();

    /** 呼びかける・加わる・やめる・取りやめるの結果。 */
    public enum Result {
        OK, DISABLED, NOT_YET, BUSY, COOLDOWN, NOT_BUILT, NOT_OPEN, ALREADY, NOT_JOINED, STARTER, NOT_STARTER, BAD_MINUTES
    }

    private FinaleRematch() {
    }

    // ================================================================ 様子

    /** 設定 {@code finaleRematch}（読めなければ使う）。 */
    public static boolean enabled() {
        try {
            return jp.amemaru.lostconnection.core.config.ServerConfig.FINALE_REMATCH.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    /** 1回目の決戦（光が核を貫くまで）が終わっているか。 */
    public static boolean firstRunDone(MinecraftServer server) {
        StoryState state = StoryState.get(server);
        return state.has(FinaleSeverance.MUSUBI_DONE) || state.has(EndingService.ENDING_DONE);
    }

    /** 決戦もエンディングもしていないか（エンディングはスタッフロールまで）。 */
    static boolean quiet(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        FinaleService.Stage stage = data.stage();
        return stage == FinaleService.Stage.IDLE || stage == FinaleService.Stage.ENDED && (data.endingStep < 0 || data.endingStep >= 5);
    }

    /** いま呼びかけられるか（呼びかけられなければ、そのわけ）。 */
    public static Result check(MinecraftServer server) {
        if (!enabled()) {
            return Result.DISABLED;
        }
        if (!firstRunDone(server)) {
            return Result.NOT_YET;
        }
        if (!quiet(server)) {
            return Result.BUSY;
        }
        if (FinaleService.def() == null || FloorDefs.towerLevel(server) == null
                || !skipBuildCheck && !TowerData.get(server).isBuilt(FinaleService.FLOOR)) {
            return Result.NOT_BUILT;
        }
        if (server.overworld().getGameTime() < nextStartAt) {
            return Result.COOLDOWN;
        }
        return Result.OK;
    }

    public static boolean available(MinecraftServer server) {
        return check(server) == Result.OK;
    }

    /** 2回目からの決戦をしているか（予告から、エンディングのスタッフロールまで）。 */
    public static boolean active(MinecraftServer server) {
        return FinaleData.get(server).rematch && !quiet(server);
    }

    /** 2回目からの決戦の、戦いの間か（予告から結びまで。エンディングは入れない）。 */
    public static boolean fighting(MinecraftServer server) {
        return FinaleData.get(server).rematch && FinaleService.running(server);
    }

    /** 予告の間（加わる・やめる・取りやめる）か。 */
    public static boolean open(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        return data.rematch && data.stage() == FinaleService.Stage.ASSEMBLY && data.openingEnd == 0L;
    }

    /** 加われるか（予告の間・出陣式・四つの環の間）。 */
    public static boolean joinable(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        FinaleService.Stage stage = data.stage();
        return data.rematch && (stage == FinaleService.Stage.ASSEMBLY || stage == FinaleService.Stage.RINGS);
    }

    public static boolean participant(MinecraftServer server, UUID who) {
        return FinaleData.get(server).participants.contains(who);
    }

    /** その人が、いまの決戦の場面・知らせ・札を受けとるか（2回目からの決戦なら、加わった人だけ。そうでなければ、みな）。 */
    public static boolean inFinale(ServerPlayer player) {
        FinaleData data = FinaleData.get(player.server);
        return !data.rematch || data.participants.contains(player.getUUID());
    }

    /** 決戦の場面・知らせを受けとる、いまいる人（2回目からの決戦なら、加わった人だけ）。 */
    public static List<ServerPlayer> audience(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!data.rematch || data.participants.contains(p.getUUID())) {
                out.add(p);
            }
        }
        return out;
    }

    /** 加わっていない人は、2回目からの決戦の間は20階へ行けない【補完】。 */
    public static boolean blocksFloor(ServerPlayer player, int floor) {
        return floor == FinaleService.FLOOR && fighting(player.server) && !participant(player.server, player.getUUID());
    }

    /**
     * 加わっていない人が20階にいたら、塔の門へ戻す（出陣式のとき・決戦の最中に2秒ごと）【補完】。観戦の人とクリエイティブの人
     * （管理者）は、そのまま。戻したら true。
     */
    public static boolean keepOut(ServerPlayer player) {
        if (player.isSpectator() || player.isCreative()) {
            return false;
        }
        jp.amemaru.lostconnection.tower.FloorDef floor = FloorDefs.floorAt(player.level(), player.position());
        if (floor == null || !blocksFloor(player, floor.number())) {
            return false;
        }
        jp.amemaru.lostconnection.tower.TowerService.returnToGate(player);
        player.sendSystemMessage(Component.translatable("finale.amemaru.rematch.moved_out").withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** 加わっていない人を、みな20階から出す。出した人数。 */
    static int clearFloor(MinecraftServer server) {
        int moved = 0;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (keepOut(p)) {
                moved++;
            }
        }
        return moved;
    }

    // ================================================================ 知らせ

    /** 知らせ（2回目からの決戦なら、加わった人だけ。そうでなければ {@link ProgressionService#broadcast} と同じく、みなへ）。 */
    public static void announce(MinecraftServer server, Component message, AnnouncementS2C.Kind kind) {
        if (!FinaleData.get(server).rematch) {
            ProgressionService.broadcast(server, message, kind);
            return;
        }
        Component line = Component.literal("【").append(Component.translatable(kind.labelKey())).append("】").withStyle(ChatFormatting.GOLD)
                .append(message.copy().withStyle(ChatFormatting.WHITE));
        AnnouncementS2C banner = new AnnouncementS2C(kind, message.getString());
        for (ServerPlayer p : audience(server)) {
            p.sendSystemMessage(line);
            ModNetwork.sendTo(p, banner);
        }
    }

    /** チャットの一行（同じく、2回目からの決戦なら加わった人だけ）。 */
    public static void tell(MinecraftServer server, Component line) {
        if (!FinaleData.get(server).rematch) {
            server.getPlayerList().broadcastSystemMessage(line, false);
            return;
        }
        for (ServerPlayer p : audience(server)) {
            p.sendSystemMessage(line);
        }
    }

    /** 決戦のできごと（答えの画面・合図・貫く・再起動など）を送る（同じく）。 */
    public static void sendEvent(MinecraftServer server, CompoundTag tag) {
        FinaleS2C message = new FinaleS2C(tag);
        for (ServerPlayer p : audience(server)) {
            ModNetwork.sendTo(p, message);
        }
    }

    // ================================================================ 前の決戦に加わった人（称号とユニーク装備は一人一回）

    /** これまでの決戦に加わったか（記録か、称号「中枢に至りし者」）。 */
    public static boolean veteran(MinecraftServer server, UUID who) {
        if (FinaleData.get(server).veterans.contains(who)) {
            return true;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(who);
        PlayerData data = player == null ? null : PlayerDataCapability.get(player).orElse(null);
        return data != null && data.getGuild().hasTitle(JOINED_TITLE);
    }

    /** 称号とユニーク装備を受けとれるか（これまでの決戦に加わっていない。ご判断「一人一回は手に入るようにする」）。 */
    public static boolean rewardable(ServerPlayer player) {
        return !veteran(player.server, player.getUUID()) && !veteranByTitle(player);
    }

    private static boolean veteranByTitle(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        return data != null && data.getGuild().hasTitle(JOINED_TITLE);
    }

    /**
     * 光が核を貫いた（{@link EndingService#begin}）：この決戦に加わった人（いまいる人・隊の人・答えた人・2回目からの決戦に加わった人）を
     * 「これまでの決戦に加わった人」に入れ、回数を足す。称号とユニーク装備を渡したあとに呼ぶ。
     */
    public static void recordRun(MinecraftServer server, Collection<ServerPlayer> present) {
        FinaleData data = FinaleData.get(server);
        for (ServerPlayer p : present) {
            data.veterans.add(p.getUUID());
        }
        data.veterans.addAll(data.fighters);
        data.veterans.addAll(data.answers.keySet());
        if (data.rematch) {
            data.veterans.addAll(data.participants);
        }
        data.runs++;
        data.setDirty();
    }

    // ================================================================ 呼びかける・加わる・やめる・取りやめる

    /** 呼びかける（ガルドの会話）。{@code minutes} 分後に出陣式。 */
    public static Result start(ServerPlayer starter, int minutes) {
        MinecraftServer server = starter.server;
        if (minutes < 1 || minutes > MAX_MINUTES) {
            return Result.BAD_MINUTES;
        }
        Result why = check(server);
        if (why != Result.OK) {
            tellWhy(starter, why);
            return why;
        }
        FinaleData data = FinaleData.get(server);
        if (data.stage() == FinaleService.Stage.ENDED) {
            // 前の決戦に加わった人は、記録に残る（{@link FinaleData#reset}）
            data.reset();
        }
        data.rematch = true;
        data.starter = starter.getUUID();
        data.participants.clear();
        data.participants.add(starter.getUUID());
        data.setDirty();
        GATHERED.clear();
        if (!FinaleService.prepare(server, minutes)) {
            data.reset();
            restoreAfterFirstRun(server);
            tellWhy(starter, Result.BUSY);
            return Result.BUSY;
        }
        invite(server, starter, minutes);
        starter.sendSystemMessage(joinedLine(server, starter));
        AmemaruMod.LOGGER.info("[amemaru] Finale rematch called by {} ({} min)", starter.getGameProfile().getName(), minutes);
        return Result.OK;
    }

    /** 加わる（ガルドの会話・チャットの［加わる］）。四つの環の間なら、少ない隊へ入って環へ。 */
    public static Result join(ServerPlayer player) {
        MinecraftServer server = player.server;
        FinaleData data = FinaleData.get(server);
        if (!joinable(server)) {
            tellWhy(player, Result.NOT_OPEN);
            return Result.NOT_OPEN;
        }
        if (!data.participants.add(player.getUUID())) {
            tellWhy(player, Result.ALREADY);
            return Result.ALREADY;
        }
        data.setDirty();
        player.sendSystemMessage(joinedLine(server, player));
        Component other = Component.translatable("finale.amemaru.rematch.joined_other", player.getDisplayName(), data.participants.size())
                .withStyle(ChatFormatting.GRAY);
        for (ServerPlayer p : audience(server)) {
            if (p != player) {
                p.sendSystemMessage(other);
            }
        }
        if (data.stage() == FinaleService.Stage.RINGS && FinaleService.join(player) && !FinaleService.sendToRing(player)) {
            // 環がいっぱいなら控え：コアの間で待つ
            FinaleService.sendToHall(player);
        }
        FinaleService.syncAll(server);
        return Result.OK;
    }

    /** 加わるのをやめる（予告の間だけ。呼びかけた人は取りやめる）。 */
    public static Result leave(ServerPlayer player) {
        MinecraftServer server = player.server;
        FinaleData data = FinaleData.get(server);
        if (!open(server)) {
            tellWhy(player, Result.NOT_OPEN);
            return Result.NOT_OPEN;
        }
        if (!data.participants.contains(player.getUUID())) {
            tellWhy(player, Result.NOT_JOINED);
            return Result.NOT_JOINED;
        }
        if (player.getUUID().equals(data.starter)) {
            tellWhy(player, Result.STARTER);
            return Result.STARTER;
        }
        data.participants.remove(player.getUUID());
        data.setDirty();
        player.sendSystemMessage(Component.translatable("finale.amemaru.rematch.left").withStyle(ChatFormatting.GRAY));
        Component other = Component.translatable("finale.amemaru.rematch.left_other", player.getDisplayName(), data.participants.size())
                .withStyle(ChatFormatting.GRAY);
        for (ServerPlayer p : audience(server)) {
            p.sendSystemMessage(other);
        }
        FinaleService.syncAll(server);
        return Result.OK;
    }

    /** 呼びかけを取りやめる（呼びかけた人。予告の間だけ）。 */
    public static Result cancel(ServerPlayer player) {
        MinecraftServer server = player.server;
        FinaleData data = FinaleData.get(server);
        if (!open(server)) {
            tellWhy(player, Result.NOT_OPEN);
            return Result.NOT_OPEN;
        }
        if (!player.getUUID().equals(data.starter)) {
            tellWhy(player, Result.NOT_STARTER);
            return Result.NOT_STARTER;
        }
        FinaleService.stop(server);
        nextStartAt = server.overworld().getGameTime() + CANCEL_COOLDOWN_TICKS;
        server.getPlayerList().broadcastSystemMessage(Component.translatable("finale.amemaru.rematch.cancelled", player.getDisplayName())
                .withStyle(ChatFormatting.GRAY), false);
        AmemaruMod.LOGGER.info("[amemaru] Finale rematch cancelled by {}", player.getGameProfile().getName());
        return Result.OK;
    }

    /**
     * 2回目からの決戦をやめたあと：段階を「終わった」（エンディングも終わった）に戻す。20階の空は生まれ変わったまま
     * （{@code client/NexusSky}）で、また呼びかけられる。
     */
    static void restoreAfterFirstRun(MinecraftServer server) {
        if (!firstRunDone(server)) {
            return;
        }
        FinaleData data = FinaleData.get(server);
        long now = server.overworld().getGameTime();
        data.setStage(FinaleService.Stage.ENDED, now, 0L);
        data.endingStep = 5;
        data.endingAt = now;
        data.setDirty();
    }

    /** 出陣のときに、加わった人がだれもいなかった：取りやめる。 */
    static void abandon(MinecraftServer server) {
        FinaleService.stop(server);
        server.getPlayerList().broadcastSystemMessage(Component.translatable("finale.amemaru.rematch.no_one").withStyle(ChatFormatting.GRAY),
                false);
        AmemaruMod.LOGGER.info("[amemaru] Finale rematch abandoned (no one online)");
    }

    /**
     * 出陣の5秒前と出陣式のとき：加わった人を大結晶のまわりへ集める（光に包まれて。エンディングの帰還と同じ輪）。もう集めた人は、
     * そのまま（集める所は、集めた順に重ならない）。
     */
    static void gather(List<ServerPlayer> group) {
        for (ServerPlayer p : group) {
            int index = GATHERED.size();
            if (GATHERED.add(p.getUUID())) {
                EndingService.gather(p, index);
            }
        }
    }

    /** 出陣式が始まった：集めた人の記録を消す。 */
    static void clearGathered() {
        GATHERED.clear();
    }

    /** あと1分：加わっていない人に、もう一度だけ呼びかける。 */
    static void remindOthers(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        MutableComponent line = Component.translatable("finale.amemaru.rematch.reminder", data.participants.size())
                .withStyle(ChatFormatting.GOLD).append(" ").append(joinButton());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!data.participants.contains(p.getUUID())) {
                p.sendSystemMessage(line);
            }
        }
    }

    /** 2回目からの決戦のエンディングが終わった：みなに知らせる（また呼びかけられる）。 */
    static void finished(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        server.getPlayerList().broadcastSystemMessage(Component.translatable("finale.amemaru.rematch.finished", data.participants.size())
                .withStyle(ChatFormatting.GOLD), false);
        AmemaruMod.LOGGER.info("[amemaru] Finale rematch finished ({} participant(s), run {})", data.participants.size(), data.runs);
    }

    private static void invite(MinecraftServer server, ServerPlayer starter, int minutes) {
        Component text = Component.translatable("finale.amemaru.rematch.invite", starter.getDisplayName(), minutes);
        MutableComponent line = Component.literal("【").append(Component.translatable(AnnouncementS2C.Kind.SCHEDULE.labelKey())).append("】")
                .withStyle(ChatFormatting.GOLD).append(text.copy().withStyle(ChatFormatting.WHITE)).append(" ").append(joinButton());
        AnnouncementS2C banner = new AnnouncementS2C(AnnouncementS2C.Kind.SCHEDULE, text.getString());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p != starter) {
                p.sendSystemMessage(line);
                ModNetwork.sendTo(p, banner);
                p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.MASTER, 0.6F, 1.0F);
            }
        }
    }

    /** チャットの［加わる］（押すと {@link #JOIN_COMMAND}）。 */
    public static Component joinButton() {
        return Component.translatable("finale.amemaru.rematch.join_button").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, JOIN_COMMAND))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("finale.amemaru.rematch.join_hover"))));
    }

    private static Component joinedLine(MinecraftServer server, ServerPlayer player) {
        FinaleData data = FinaleData.get(server);
        MutableComponent line = Component.translatable("finale.amemaru.rematch.joined", data.participants.size()).withStyle(ChatFormatting.GOLD);
        if (open(server)) {
            line.append(Component.translatable("finale.amemaru.rematch.joined_wait").withStyle(ChatFormatting.GOLD));
        }
        return line.append(Component.translatable(rewardable(player) ? "finale.amemaru.rematch.rookie" : "finale.amemaru.rematch.veteran")
                .withStyle(ChatFormatting.GRAY));
    }

    private static void tellWhy(ServerPlayer player, Result why) {
        long left = Math.max(0L, (nextStartAt - player.server.overworld().getGameTime() + 19L) / 20L);
        player.sendSystemMessage(Component.translatable("finale.amemaru.rematch.why." + why.name().toLowerCase(java.util.Locale.ROOT), left)
                .withStyle(ChatFormatting.RED));
    }

    // ================================================================ 会話の条件・コマンド

    /**
     * 会話の条件の印（{@code amemaru:finale/rematch_*}。{@code jp.amemaru.lostconnection.story.Conditions}）：いまの様子から決める。
     * この印でなければ null。
     * <ul>
     *   <li>{@code available}：いま呼びかけられる・{@code open}：予告の間・{@code joinable}：加われる・{@code running}：2回目からの決戦の最中
     *       （エンディングまで）・{@code joined}：その人が加わっている・{@code starter}：その人が呼びかけた・{@code menu}：1回目の決戦が
     *       終わっていて、2回目からの決戦を使える</li>
     * </ul>
     */
    @Nullable
    public static Boolean flag(MinecraftServer server, @Nullable ServerPlayer player, ResourceLocation flag) {
        if (!AmemaruMod.MOD_ID.equals(flag.getNamespace()) || !flag.getPath().startsWith(FLAG_PREFIX)) {
            return null;
        }
        FinaleData data = FinaleData.get(server);
        UUID who = player == null ? null : player.getUUID();
        return switch (flag.getPath().substring(FLAG_PREFIX.length())) {
            case "available" -> available(server);
            case "open" -> open(server);
            case "joinable" -> joinable(server);
            case "running" -> active(server);
            case "joined" -> who != null && active(server) && data.participants.contains(who);
            case "starter" -> who != null && active(server) && who.equals(data.starter);
            case "menu" -> enabled() && firstRunDone(server);
            default -> null;
        };
    }

    /** 会話の差しこみ：{@code {rematch_state}}（いまの様子。ガルドの会話）。 */
    public static String fill(ServerPlayer player, String text) {
        if (!text.contains("{rematch_state}")) {
            return text;
        }
        return text.replace("{rematch_state}", state(player.server).getString());
    }

    /** いまの様子（呼びかけられる・呼びかけの最中・戦いの最中・待つ・使えない）。 */
    static Component state(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        long now = server.overworld().getGameTime();
        if (open(server)) {
            String starter = data.starter == null ? "―" : java.util.Optional.ofNullable(server.getPlayerList().getPlayer(data.starter))
                    .map(p -> p.getGameProfile().getName()).orElse("―");
            return Component.translatable("finale.amemaru.rematch.state.open", starter, data.participants.size(),
                    Math.max(0L, (data.assemblyEnd - now + 19L) / 20L));
        }
        if (active(server)) {
            return Component.translatable("finale.amemaru.rematch.state.running", data.participants.size());
        }
        Result why = check(server);
        return Component.translatable("finale.amemaru.rematch.state." + why.name().toLowerCase(java.util.Locale.ROOT),
                Math.max(0L, (nextStartAt - now + 19L) / 20L));
    }

    /** だれでも：{@code /amemaru rematch join}（チャットの［加わる］）・{@code leave}。 */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("rematch")
                .then(Commands.literal("join").executes(ctx -> join(ctx.getSource().getPlayerOrException()) == Result.OK ? 1 : 0))
                .then(Commands.literal("leave").executes(ctx -> leave(ctx.getSource().getPlayerOrException()) == Result.OK ? 1 : 0));
    }

    /** 管理者の {@code finale status} に足す一行。 */
    static Component describe(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        int rookies = 0;
        for (UUID id : data.participants) {
            if (!veteran(server, id)) {
                rookies++;
            }
        }
        String starter = data.starter == null ? "―" : java.util.Optional.ofNullable(server.getPlayerList().getPlayer(data.starter))
                .map(p -> p.getGameProfile().getName()).orElse(data.starter.toString().substring(0, 8));
        return Component.translatable("commands.amemaru.finale.status.rematch", data.rematch ? "○" : "―", starter, data.participants.size(),
                rookies, data.runs, data.veterans.size(), check(server).name().toLowerCase(java.util.Locale.ROOT));
    }

    // ================================================================ 自動テスト

    /** 自動テスト：2回目からの決戦にする（加わった人と、呼びかけた人）。段階は変えない。 */
    public static void testSetup(MinecraftServer server, @Nullable UUID starter, Collection<UUID> participants) {
        FinaleData data = FinaleData.get(server);
        data.rematch = true;
        data.starter = starter;
        data.participants.clear();
        data.participants.addAll(participants);
        data.setDirty();
    }

    /** 自動テスト：これまでの決戦に加わった人の記録を消す・足す。 */
    public static void clearVeteransForTest(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        data.veterans.clear();
        data.setDirty();
    }

    public static void markVeteranForTest(MinecraftServer server, UUID who) {
        FinaleData data = FinaleData.get(server);
        data.veterans.add(who);
        data.setDirty();
    }

    /** 自動テスト：取りやめたあとの待ちを消す・20階を建てたかを見ない。 */
    public static void resetCooldownForTest() {
        nextStartAt = 0L;
    }

    public static void skipBuildCheckForTest(boolean skip) {
        skipBuildCheck = skip;
    }
}
