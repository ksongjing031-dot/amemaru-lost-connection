package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.network.s2c.GuildStashS2C;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * クライアントが覚えている、ギルドスタッシュの一覧（12月22日。画面の「さがす」と「記録」で使う）。開いている画面の番号と組で持つ。
 */
public final class ClientGuildStash {
    private static int containerId = -1;
    private static GuildStashS2C state = new GuildStashS2C(-1, List.of(), -1L, 1, "", List.of());
    private static int version;

    private ClientGuildStash() {
    }

    public static void set(GuildStashS2C message) {
        containerId = message.containerId();
        state = message;
        version++;
    }

    /** その画面の中身の一覧（ほかの画面のものなら空）。 */
    public static List<ItemStack> items(int id) {
        return id == containerId ? state.items() : List.of();
    }

    /** その画面の記録（新しい順。ほかの画面のものなら空）。 */
    public static List<GuildStashS2C.Line> log(int id) {
        return id == containerId ? state.log() : List.of();
    }

    public static int version() {
        return version;
    }

    /** 次のページの値段。増やせなければ -1。 */
    public static long nextPrice() {
        return state.nextPrice();
    }

    public static int maxPages() {
        return state.maxPages();
    }

    public static String partyName() {
        return state.partyName();
    }
}
