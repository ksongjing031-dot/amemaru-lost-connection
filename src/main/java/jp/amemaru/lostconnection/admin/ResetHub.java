package jp.amemaru.lostconnection.admin;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.DaySchedule;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.StoryState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 12月7日（その19の3の7）：データのリセット（Phase 0-B 10章「reset <対象>：データをリセットする（確認を挟む）」「リセットや大きな
 * 変更の前には、自動でバックアップを取ります」・4章「バックアップは…管理者のリセットの前に」）。
 *
 * <p>{@code /amemaru admin reset <対象>} で、何が消えるかを見せて待つ。60秒のうちに {@code reset <対象> confirm} で確かめると、
 * 先にバックアップを取ってから（取れなければ、やめる）リセットする。</p>
 *
 * <ul>
 *   <li>{@code progress}：進行日を1日目に戻し、開いた階・予告・初撃破・加護・エピローグ・イベント期間を消す（1日目の階だけ開き直す）</li>
 *   <li>{@code story}：物語フラグと、起きたストーリーイベントの記録（サーバー全体）を消す</li>
 *   <li>{@code connection}：コネクション量（累計・分野・輝き段階・加護の星）を初めに戻す</li>
 *   <li>{@code ending}：エンディングとエピローグ（光の扉・灯台）を、決戦のあとの前に戻す</li>
 *   <li>{@code period}：イベント期間を消す（次に進行日が決まった時から、また数える）</li>
 * </ul>
 * 階ごとの仕掛け・街・ギルドなどの個別のリセットは、それぞれのコマンド（{@code floor}・{@code town}・{@code guild} など）のまま。
 */
public final class ResetHub {
    /** 確かめを待つ時間（ミリ秒）。 */
    public static final long CONFIRM_MILLIS = 60_000L;

    /** リセットできるもの。 */
    public enum Target {
        PROGRESS, STORY, CONNECTION, ENDING, PERIOD;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        public static Target of(String key) {
            for (Target t : values()) {
                if (t.key().equals(key)) {
                    return t;
                }
            }
            return null;
        }
    }

    private record Pending(Target target, long until) {
    }

    private static final Map<String, Pending> PENDING = new ConcurrentHashMap<>();

    private ResetHub() {
    }

    /** 1段目：確かめを待つ（{@code who}：コマンドを打った人の名前）。 */
    public static void ask(String who, Target target) {
        PENDING.put(who, new Pending(target, System.currentTimeMillis() + CONFIRM_MILLIS));
    }

    /** 2段目：同じ対象を、期限のうちに確かめたか（確かめたら、待ちを消す）。 */
    public static boolean confirm(String who, Target target) {
        Pending pending = PENDING.get(who);
        if (pending == null || pending.target() != target || System.currentTimeMillis() > pending.until()) {
            return false;
        }
        PENDING.remove(who);
        return true;
    }

    /** リセットする（先にバックアップを取る）。バックアップのフォルダ。取れなかったら null（リセットもしない）。 */
    @Nullable
    public static Path run(MinecraftServer server, Target target) {
        Path backup = BackupService.backup(server, "reset-" + target.key());
        if (backup == null) {
            AmemaruMod.LOGGER.error("[amemaru] Reset {} cancelled: the backup failed", target.key());
            return null;
        }
        apply(server, target);
        AmemaruMod.LOGGER.info("[amemaru] Reset {} (backup {})", target.key(), backup.getFileName());
        return backup;
    }

    /** バックアップを取らずに、リセットだけする（テスト用。管理者のコマンドは {@link #run} を使う）。 */
    public static void apply(MinecraftServer server, Target target) {
        switch (target) {
            case PROGRESS -> resetProgress(server);
            case STORY -> resetStory(server);
            case CONNECTION -> jp.amemaru.lostconnection.connection.ConnectionService.adminReset(server);
            case ENDING -> jp.amemaru.lostconnection.tower.finale.EndingService.reset(server);
            case PERIOD -> ProgressionData.get(server).clearEventPeriod();
        }
        ProgressionService.broadcastWorldState(server);
    }

    private static void resetProgress(MinecraftServer server) {
        ProgressionData data = ProgressionData.get(server);
        data.resetProgress(DaySchedule.floorsUntil(1));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            jp.amemaru.lostconnection.accessory.AccessoryService.updateClaspSlot(player);
            PlayerDataCapability.get(player).ifPresent(playerData ->
                    playerData.markDirty(PlayerData.SYNC_ADVENTURE | PlayerData.SYNC_GROWTH));
        }
        jp.amemaru.lostconnection.tower.TowerHall.update(server);
        replaceNpcs(server);
    }

    private static void resetStory(MinecraftServer server) {
        StoryState.get(server).clearAll();
        jp.amemaru.lostconnection.tower.finale.FinaleService.syncAll(server);
        replaceNpcs(server);
    }

    /** 進行日や物語フラグで現れるNPC（ノア・エルネストなど）を、置き直す（街を建てていれば）。 */
    private static void replaceNpcs(MinecraftServer server) {
        ServerLevel level = server.overworld();
        Optional<BlockPos> origin = CityCommands.builtOrigin(level);
        origin.ifPresent(o -> jp.amemaru.lostconnection.npc.NpcService.spawnAll(level, o));
    }
}
