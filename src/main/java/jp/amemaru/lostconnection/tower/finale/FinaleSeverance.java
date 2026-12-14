package jp.amemaru.lostconnection.tower.finale;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.enemy.finale.NullBody;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.FinaleS2C;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 最終決戦の段階4「最終断絶」と段階5「結び」（12月7日。Phase 8 その19の2の2）。Phase 0-A 17章の進行の表：
 *
 * <ul>
 *   <li>段階4「最終断絶」（約10分）：HUD・名前・パーティ表示がすべて消える。声とつながりだけが頼り。各地の「結び直し」の数が積み上がり、
 *       しきい値を超えると NULL の核が現れる。【補完】：{@link #PULSE_SECONDS} 秒ごとに、どこにいる人のつながりも切れる（最終断絶の波。
 *       近くの、同じく切られた人と、しゃがんで結び直す。ひとりなら、ひとりで結び直せる）。決戦の全断絶を結び直した数が
 *       {@link FinaleData#severThreshold}（いる人の2倍。6から）に届くか、10分たつと、核が現れる。NULL はコアの間で戦い続ける
 *       （全断絶は、最終断絶の波がする）。NULL は共有HPの {@link #FLOOR} より下には削れない</li>
 *   <li>段階5「結び」（1分）：NULL は戦いをやめ、胸の核を差し出すようにも見える姿で立つ。サーバー全体のカウントダウン（3・2・1）に合わせ、
 *       全員が「結び」キーを押す。押した人から光が伸び、全員の光が NULL の核を貫く。だれも押さなければ、合図をくり返す（1分たてば、
 *       寄せ書きの光が代わりに貫く【補完】）。貫くと NULL は光の中へほどけ、リンク・コアへ溶けこむように消える（エンディングは、その19の3）</li>
 * </ul>
 */
public final class FinaleSeverance {
    public static final ResourceLocation SEVERANCE_EVENT = AmemaruMod.id("floor20/severance");
    public static final ResourceLocation CORE_EVENT = AmemaruMod.id("floor20/core");
    public static final ResourceLocation PIERCE_EVENT = AmemaruMod.id("floor20/pierce");
    /** 段階4・5が始まったことの、サーバーの物語の印。 */
    public static final ResourceLocation SEVERANCE_DONE = AmemaruMod.id("ch4/finale_severance");
    public static final ResourceLocation MUSUBI_DONE = AmemaruMod.id("ch4/finale_musubi");
    /** 段階4の長さ（秒。0-A「約10分」）。 */
    public static final int SEVERANCE_SECONDS = 600;
    /** 最終断絶の波の間（秒）と、切れている秒【補完】。 */
    public static final int PULSE_SECONDS = 45;
    public static final int CUT_SECONDS = 30;
    /** 最初の波までの秒。 */
    public static final int FIRST_PULSE_SECONDS = 12;
    /** 段階4・5で NULL を削れる下限（共有HPの割合）。 */
    public static final double FLOOR = 0.05;
    /** 核が現れる結び直しの数：いる人 × この数（{@link #MIN_THRESHOLD} から）【補完】。 */
    public static final int THRESHOLD_PER_PLAYER = 2;
    public static final int MIN_THRESHOLD = 6;
    /** 段階5：合図（3・2・1）と、結ぶ間（tick）。合図の「1」の間に押しても数える。 */
    public static final int COUNT_TICKS = 60;
    public static final int WINDOW_TICKS = 60;
    /** だれも結ばなかったときの、次の合図までの間（tick）。 */
    public static final int RETRY_TICKS = 160;
    /** 段階5の長さ（tick。0-A「1分」）。 */
    public static final int MUSUBI_TICKS = 1200;

    private FinaleSeverance() {
    }

    // ================================================================ 段階4「最終断絶」

    /** 段階4「最終断絶」を始める（対話の場面のあと。管理者の {@code finale severance} からも）。始められたら true。 */
    public static boolean begin(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        FinaleService.Stage stage = data.stage();
        if (stage != FinaleService.Stage.QUESTION && stage != FinaleService.Stage.INVASION) {
            return false;
        }
        long now = server.overworld().getGameTime();
        if (data.blessing < 0.0) {
            // 問いかけを飛ばしたとき（管理者）：決戦の加護だけは決める
            FinaleQuestion.decideBlessing(server, data);
        }
        if (stage == FinaleService.Stage.INVASION && FinaleService.defenseRunning()) {
            jp.amemaru.lostconnection.raid.TownRaidEvent.finishNow(server, true);
        }
        // 12月10日（「ムービー中に攻撃される」）：最終断絶の場面の間は、NULL は場面を見ている人を打たず、最初の脈動も待つ。その分だけ段階を長くする
        long scene = FinaleQuestion.sceneTicks(SEVERANCE_EVENT, 0);
        data.setStage(FinaleService.Stage.SEVERANCE, now, now + SEVERANCE_SECONDS * 20L + scene);
        int online = 0;
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            if (!p.isSpectator()) {
                online++;
            }
        }
        data.severThreshold = threshold(online);
        data.severRebinds = 0;
        data.severPulses = 0;
        data.nextPulse = now + scene + FIRST_PULSE_SECONDS * 20L;
        data.setDirty();
        StoryState.get(server).add(SEVERANCE_DONE);
        ServerLevel tower = FloorDefs.towerLevel(server);
        NullBody body = tower == null ? null : FinaleService.body(tower);
        if (body != null) {
            body.setQuiet(false);
            body.armCooldowns();
        }
        StoryEventManager.adminTrigger(SEVERANCE_EVENT, FinaleQuestion.everyone(server), true);
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.severance.begin", data.severThreshold),
                AnnouncementS2C.Kind.BOSS);
        AmemaruMod.LOGGER.info("[amemaru] Finale: final severance begins ({} online, threshold {})", online, data.severThreshold);
        FinaleService.syncAll(server);
        return true;
    }

    /** 核が現れる結び直しの数。 */
    public static int threshold(int online) {
        return Math.max(MIN_THRESHOLD, online * THRESHOLD_PER_PLAYER);
    }

    /** 段階4の毎 tick（5 tick ごと）。 */
    static void tick(MinecraftServer server, FinaleData data, long now) {
        if (data.severRebinds >= data.severThreshold || now >= data.stageEnd) {
            beginMusubi(server);
            return;
        }
        if (now >= data.nextPulse) {
            pulse(server, data);
            data.nextPulse = now + PULSE_SECONDS * 20L;
            data.setDirty();
        }
    }

    /** 最終断絶の波：どこにいる人のつながりも切れる（同じ世界の人どうしで結び直す。ひとりなら、ひとりで。12月14日：2回目からの決戦なら、加わった人だけ）。 */
    static void pulse(MinecraftServer server, FinaleData data) {
        Map<ServerLevel, List<ServerPlayer>> byLevel = new HashMap<>();
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative()) {
                byLevel.computeIfAbsent(p.serverLevel(), k -> new ArrayList<>()).add(p);
            }
        }
        for (List<ServerPlayer> players : byLevel.values()) {
            CutService.cutAny(players, CUT_SECONDS * 20, FinaleService.CUT_SOURCE);
            for (ServerPlayer p : players) {
                p.playNotifySound(SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.0F, 0.6F);
            }
        }
        data.severPulses++;
        data.setDirty();
        FinaleRematch.tell(server, Component.translatable("finale.amemaru.severance.pulse", data.severRebinds,
                data.severThreshold).withStyle(ChatFormatting.GRAY));
    }

    /** 決戦の全断絶を結び直した（{@link FinaleService} の結び直しの知らせから）。段階4なら積み上がる。 */
    static void onRetied(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        if (data.stage() != FinaleService.Stage.SEVERANCE) {
            return;
        }
        int before = data.severRebinds;
        data.severRebinds++;
        data.setDirty();
        int quarter = Math.max(1, data.severThreshold / 4);
        if (data.severRebinds / quarter > before / quarter && data.severRebinds < data.severThreshold) {
            FinaleRematch.tell(server, Component.translatable("finale.amemaru.severance.progress", data.severRebinds,
                    data.severThreshold).withStyle(ChatFormatting.AQUA));
        }
    }

    /** 管理者・自動テスト：結び直しを {@code count} 足す。 */
    public static void addRebinds(MinecraftServer server, int count) {
        FinaleData data = FinaleData.get(server);
        data.severRebinds += Math.max(0, count);
        data.setDirty();
    }

    // ================================================================ 段階5「結び」

    /** 段階5「結び」を始める（NULL の核が現れる）。始められたら true。 */
    public static boolean beginMusubi(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        if (data.stage() != FinaleService.Stage.SEVERANCE) {
            return false;
        }
        long now = server.overworld().getGameTime();
        data.setStage(FinaleService.Stage.MUSUBI, now, now + MUSUBI_TICKS);
        data.musubiStep = 0;
        data.musubiAttempts = 0;
        data.musubiStart = now;
        data.musubiPressers.clear();
        data.musubiNext = now + FinaleQuestion.sceneTicks(CORE_EVENT, 200);
        data.setDirty();
        FinaleService.clearFinaleCuts(server);
        ServerLevel tower = FloorDefs.towerLevel(server);
        NullBody body = tower == null ? null : FinaleService.body(tower);
        if (body != null) {
            body.setQuiet(true);
            body.setCoreShown(true);
            body.playAction("skill_offer");
        }
        StoryEventManager.adminTrigger(CORE_EVENT, FinaleQuestion.everyone(server), true);
        FinaleRematch.announce(server, Component.translatable("finale.amemaru.musubi.core"), AnnouncementS2C.Kind.BOSS);
        AmemaruMod.LOGGER.info("[amemaru] Finale: NULL's core appears ({} rebinds / {})", data.severRebinds, data.severThreshold);
        FinaleService.syncAll(server);
        return true;
    }

    /** 段階5の毎 tick（5 tick ごと）。段取り：0 核の場面 → 1 合図（3・2・1）→ 2 結ぶ間 → 貫く（だれも結ばなければ 0 へ）。 */
    static void tickMusubi(MinecraftServer server, FinaleData data, long now) {
        if (now < data.musubiNext) {
            return;
        }
        switch (data.musubiStep) {
            case 0 -> startCount(server, data, now);
            case 1 -> {
                data.musubiStep = 2;
                data.musubiNext = now + WINDOW_TICKS;
                data.setDirty();
            }
            default -> {
                if (!data.musubiPressers.isEmpty() || now - data.musubiStart >= MUSUBI_TICKS) {
                    pierce(server, data);
                } else {
                    data.musubiStep = 0;
                    data.musubiNext = now + RETRY_TICKS;
                    data.setDirty();
                    FinaleRematch.announce(server, Component.translatable("finale.amemaru.musubi.again"), AnnouncementS2C.Kind.BOSS);
                }
            }
        }
    }

    /** 合図（3・2・1）を始める（全員の画面の真ん中に、大きく数える）。 */
    public static void startCount(MinecraftServer server, FinaleData data, long now) {
        data.musubiStep = 1;
        data.musubiAttempts++;
        data.musubiNext = now + COUNT_TICKS;
        data.setDirty();
        CompoundTag tag = FinaleQuestion.event("musubi_count");
        tag.putInt("count", COUNT_TICKS);
        tag.putInt("window", WINDOW_TICKS);
        FinaleRematch.sendEvent(server, tag);
        for (ServerPlayer p : FinaleRematch.audience(server)) {
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 1.0F, 1.0F);
        }
        FinaleService.syncAll(server);
    }

    /** 結べるか（合図の「1」の間から、結ぶ間の終わりまで）。 */
    public static boolean windowOpen(MinecraftServer server) {
        FinaleData data = FinaleData.get(server);
        if (data.stage() != FinaleService.Stage.MUSUBI) {
            return false;
        }
        long now = server.overworld().getGameTime();
        return data.musubiStep == 2 || data.musubiStep == 1 && data.musubiNext - now <= 20;
    }

    /** 「結び」キー：合図に合わせて押した。結べたら true（一人一度）。 */
    public static boolean press(ServerPlayer player) {
        MinecraftServer server = player.server;
        FinaleData data = FinaleData.get(server);
        // 12月14日：2回目からの決戦なら、加わった人だけが結べる
        if (!FinaleRematch.inFinale(player)) {
            return false;
        }
        if (!windowOpen(server) || player.isSpectator() || !data.musubiPressers.add(player.getUUID())) {
            if (data.stage() == FinaleService.Stage.MUSUBI && !data.musubiPressers.contains(player.getUUID())) {
                player.displayClientMessage(Component.translatable("finale.amemaru.musubi.wait").withStyle(ChatFormatting.GRAY), true);
            }
            return false;
        }
        data.setDirty();
        CompoundTag tag = FinaleQuestion.event("musubi_light");
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY() + 1.0);
        tag.putDouble("z", player.getZ());
        tag.putInt("id", player.getId());
        for (ServerPlayer p : player.serverLevel().players()) {
            if (FinaleRematch.inFinale(p)) {
                ModNetwork.sendTo(p, new FinaleS2C(tag));
            }
        }
        player.displayClientMessage(Component.translatable("finale.amemaru.musubi.pressed").withStyle(ChatFormatting.GOLD), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.6F);
        FinaleService.syncAll(server);
        return true;
    }

    /** 全員の光が、NULL の核を貫く。NULL は光の中へほどけ、リンク・コアへ溶けこむように消える。決戦は「終わった」へ（エンディング）。 */
    static void pierce(MinecraftServer server, FinaleData data) {
        long now = server.overworld().getGameTime();
        int lights = data.musubiPressers.size();
        data.setStage(FinaleService.Stage.ENDED, now, 0L);
        data.musubiStep = 3;
        data.setDirty();
        StoryState.get(server).add(MUSUBI_DONE);
        // 12月7日（その19の3）：この場面のあと、エンディング（リンク・コアの再起動から）
        EndingService.begin(server, data, now);
        ServerLevel tower = FloorDefs.towerLevel(server);
        FloorDef def = FinaleService.floorDef();
        FloorFeatures.Finale f = FinaleService.def();
        NullBody body = tower == null ? null : FinaleService.body(tower);
        CompoundTag tag = FinaleQuestion.event("pierce");
        tag.putInt("lights", lights);
        if (body != null) {
            tag.putDouble("x", body.getX());
            tag.putDouble("y", body.getY() + body.getBbHeight() * 0.55);
            tag.putDouble("z", body.getZ());
            body.unravel(def != null && f != null ? def.world(f.core()) : body.position().add(0.0, 30.0, 0.0));
        }
        FinaleRematch.sendEvent(server, tag);
        StoryEventManager.adminTrigger(PIERCE_EVENT, FinaleQuestion.everyone(server), true);
        FinaleRematch.announce(server, Component.translatable(lights > 0 ? "finale.amemaru.musubi.pierce" : "finale.amemaru.musubi.pierce_words",
                lights), AnnouncementS2C.Kind.BOSS);
        AmemaruMod.LOGGER.info("[amemaru] Finale: NULL's core pierced ({} lights, {} countdowns)", lights, data.musubiAttempts);
        FinaleService.syncAll(server);
    }
}
