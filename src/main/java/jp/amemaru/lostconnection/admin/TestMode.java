package jp.amemaru.lostconnection.admin;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 12月7日（その19の3の7）：テストモード（Phase 0-B 10章「testmode on・testmode off：まだ公開していない会話やイベントを、管理者だけが
 * 確かめる」「テストモードの管理者に公開前の会話を見せても、ほかのプレイヤーには送りません」）。
 *
 * <ul>
 *   <li>テストモードの管理者がNPCに話しかけると、公開の時期（進行日の範囲と章）がまだの会話も選ばれる（ほかの条件は同じに見る）。
 *       まだ公開していない会話は「見るだけ」で流す（処理〈フラグ・アイテム・クエストなど〉を行わず、既読にもしない）ので、ほかの人の
 *       世界は変わらない。会話はその人の画面にだけ送る。画面の上に「テストモード：公開前」と出る</li>
 *   <li>イベント（演出）は、これまでどおり {@code story replay <イベント>}（本人だけ・見るだけ）で確かめる</li>
 *   <li>本人だけのもの。サーバーを止めると消える。権限（2以上）がなくなった人には働かない</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class TestMode {
    private static final Set<UUID> ON = ConcurrentHashMap.newKeySet();

    private TestMode() {
    }

    /** テストモードか（権限2以上の人だけ。テスト用の偽プレイヤーは権限を見ない）。 */
    public static boolean active(ServerPlayer player) {
        return ON.contains(player.getUUID()) && (player instanceof FakePlayer || player.hasPermissions(2));
    }

    /** 付ける・外す。変わったら true。 */
    public static boolean set(ServerPlayer player, boolean on) {
        boolean changed = on ? ON.add(player.getUUID()) : ON.remove(player.getUUID());
        if (changed) {
            AmemaruMod.LOGGER.info("[amemaru] Test mode {} for {}", on ? "on" : "off", player.getGameProfile().getName());
        }
        return changed;
    }

    /** テストモードの人の数（管理者の確かめ）。 */
    public static int count() {
        return ON.size();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        ON.clear();
    }
}
