package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 12月12日（ご指示「GUIテキストの重なりが気になる」）：画面の右上の列。上から順に、はじめの手引き（{@link StoryHud}）→ 階の仕掛けの欄
 * （11〜19階の線路・記録・封印・結び目・天門の灯・花・誓い・循環路）→ クエストの一覧（{@link GuildHud}）と重ならずに並べる【補完】。
 *
 * <p>前は階の欄が決まった高さ（上から44）に描かれ、手引きとクエストの一覧の上に重なっていた。階の欄も手引き・一覧と同じ倍率
 * （{@link CombatHud#panelScale}）で縮めて描く。描く順は、手引き → 階の欄 → 一覧（{@code ClientModEvents} の登録の順）。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class RightColumn {
    /** この絵（フレーム）で、階の欄を描いた下の端（GUI の座標。描いていなければ 0）。 */
    private static int floorBottom;
    /** 階の欄の幅（縮める前の幅）と、最後に描いた時刻（上の真ん中の知らせが、右の列をよけるため）。 */
    private static int floorWidth;
    private static long floorShownAt;

    private RightColumn() {
    }

    @SubscribeEvent
    public static void onRenderGuiPre(RenderGuiEvent.Pre event) {
        floorBottom = 0;
    }

    /** 右の列のいちばん上（はじめの手引きの下。GUI の座標）。 */
    public static int top() {
        int guide = StoryHud.guideBottom();
        return guide > 0 ? guide + 4 : 6;
    }

    /** 階の欄を置く高さ（倍率 {@code scale} で縮めて描くときの座標）。 */
    public static int panelTop(float scale) {
        return Math.round(top() / scale);
    }

    /**
     * 階の欄の下の端（縮めて描くときの座標）を知らせる。返すのは受け取った値（{@code UiStyle.panel} の引数にそのまま使う）。
     * {@code width} は欄の幅（縮める前の幅）。
     */
    public static int floorPanel(int bottom, int width, float scale) {
        floorBottom = Math.max(floorBottom, Math.round(bottom * scale));
        floorWidth = width;
        floorShownAt = net.minecraft.Util.getMillis();
        return bottom;
    }

    /** さっき（0.25秒の内に）階の欄を描いたか。 */
    public static boolean floorShownRecently() {
        return net.minecraft.Util.getMillis() - floorShownAt < 250L;
    }

    /** クエストの一覧を置く高さ（GUI の座標）。階の欄があれば、その下。 */
    public static int questTop() {
        return floorBottom > 0 ? floorBottom + 4 : top();
    }

    /** 右の列の幅（縮める前の幅。さっき階の欄を描いていれば、その幅もふくめる）。上の真ん中の知らせが、これをよける。 */
    public static int width(int listWidth) {
        return floorShownRecently() ? Math.max(listWidth, floorWidth) : listWidth;
    }
}
