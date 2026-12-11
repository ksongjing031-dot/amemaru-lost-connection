package jp.amemaru.lostconnection.story;

/**
 * 画面の下の真ん中の一行（アクションバー）の、ボスの知らせ（「技 ― よけ方」）を短くする決まり（12月10日のご指示「戦闘中のUIが
 * 邪魔くさい」【補完】。クライアントの {@code CombatHud} が使う。サーバーの自動テストでも確かめられるように、ここに置く）。
 */
public final class HintText {
    /** 「技 ― よけ方」をすべて出す回数（そのあとは技の名前だけ）。 */
    public static final int FULL_HINTS = 2;
    /** 技の名前と、よけ方の間（「―」の前後の空き）。 */
    public static final String DASH = " ― ";

    private HintText() {
    }

    /**
     * {@code seen} 回目に出す知らせの文。ボスの知らせ（{@code boss.amemaru.} のことば）で「―」があれば、{@link #FULL_HINTS} 回を
     * 超えたら「―」の前（技の名前）だけにする。ほかの知らせは、そのまま。
     */
    public static String shorten(String key, String text, int seen) {
        int cut = text.indexOf(DASH);
        if (key == null || !key.startsWith("boss.amemaru.") || cut <= 0 || seen <= FULL_HINTS) {
            return text;
        }
        return text.substring(0, cut).trim();
    }
}
