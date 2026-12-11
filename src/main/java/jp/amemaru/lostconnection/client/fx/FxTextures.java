package jp.amemaru.lostconnection.client.fx;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.resources.ResourceLocation;

/**
 * 演出の形に貼るテクスチャ（{@code textures/fx/}。仮素材は tools/artgen/make_fx_art.py で作る）。
 * 同じ名前・同じ大きさの画像を置けば、コードを変えずに差し替えられる。
 */
public final class FxTextures {
    /** やわらかな光の玉（64x64）。 */
    public static final ResourceLocation GLOW = tex("glow");
    /** 細い光の輪（128x128）。波紋に使う。 */
    public static final ResourceLocation RING = tex("ring");
    /** 下が明るく上へ消える縦のグラデーション（64x64）。波紋の壁・光の柱。 */
    public static final ResourceLocation WALL = tex("wall");
    /** 光の帯（64x16。v の真ん中が明るい）。糸・軌跡。 */
    public static final ResourceLocation BEAM = tex("beam");
    /** 芯の細い光の帯（64x16）。稲妻。 */
    public static final ResourceLocation LIGHTNING = tex("lightning");
    /** 鎖の輪（64x16。横にくり返す）。縛鎖。 */
    public static final ResourceLocation CHAIN = tex("chain");
    /** 光の大剣（64x256。上が柄頭、下が切っ先）。天断ち。 */
    public static final ResourceLocation GREATSWORD = tex("greatsword");
    /** 斬撃の弧（128x32。v=0 が外側の刃先、u=1 が振り終わり）。 */
    public static final ResourceLocation SLASH = tex("slash");
    /** 魔法陣（128x128）。 */
    public static final ResourceLocation SIGIL_ARCANE = tex("sigil_arcane");
    public static final ResourceLocation SIGIL_FROST = tex("sigil_frost");
    public static final ResourceLocation SIGIL_STAR = tex("sigil_star");
    public static final ResourceLocation SIGIL_OATH = tex("sigil_oath");
    public static final ResourceLocation SIGIL_THUNDER = tex("sigil_thunder");
    /** 12月7日：八路の魔法陣（19階の祈願の★5「八路の大魔導書」の固有スキル。外の環と中の結節の環と、八つの路）。 */
    public static final ResourceLocation SIGIL_PATHS = tex("sigil_paths");
    /** 12月8日：十二の環の陣（20階の祈願の★5「虹環の誓剣」の固有スキル。外の輪に十二の小さな環と、まん中のコアの球の三つの環）。 */
    public static final ResourceLocation SIGIL_RINGS = tex("sigil_rings");
    /** 六角の網目（64x64。横にくり返す）。障壁・城壁のドーム。 */
    public static final ResourceLocation DOME = tex("dome");
    /** 氷の面（32x32）。凍結の氷・氷の棘。 */
    public static final ResourceLocation ICE = tex("ice");
    /** 4つのとがりの星の光（64x64）。 */
    public static final ResourceLocation STAR = tex("star");
    /** 雪の結晶の印（32x32）。凍えの数。 */
    public static final ResourceLocation SNOWFLAKE = tex("snowflake");
    /** ひびの入った盾の印（32x32）。防御崩し。 */
    public static final ResourceLocation CRACK = tex("crack");
    /** 盾の紋（64x64）。受け流し・盾結び。 */
    public static final ResourceLocation SHIELD = tex("shield");
    /** 12月9日：3本の爪あと（64x64。左下から右上へ）。爪・連撃の傷（{@code FxShapes.ClawMarks}）。 */
    public static final ResourceLocation CLAW = tex("claw");
    /** 12月9日：三日月の刃（128x64。上のふちが明るい）。飛ぶ斬撃（{@code FxShapes.Crescent}）。 */
    public static final ResourceLocation CRESCENT = tex("crescent");
    /** 12月9日：放射の光の筋（64x64）。打撃の衝撃（{@code FxShapes.ImpactStar}）。 */
    public static final ResourceLocation BURST = tex("burst");
    /** 12月9日：3本の腕の渦（128x128）。渦・竜巻の足もと（{@code FxShapes.Vortex}）。 */
    public static final ResourceLocation SWIRL = tex("swirl");
    /** 12月9日：紋字の帯（128x32。横にくり返す）。立ちのぼる紋字の輪（{@code FxShapes.RuneRing}）。 */
    public static final ResourceLocation RUNE_RING = tex("rune_ring");
    /** 12月9日：∅の紋（64x64）。20階の NULL の印（{@code NullFx}）。 */
    public static final ResourceLocation ZERO_SIGN = tex("zero_sign");
    /** 12月9日：墨のしぶき（64x64）。NULL の技が打った所の床（白い床の上で見える、ふつうの半透明で描く）。 */
    public static final ResourceLocation INK = tex("ink");
    /** 12月9日：ほどけた糸の帯（64x16。横にくり返す）。NULL の切れた糸（{@code NullFx}）。 */
    public static final ResourceLocation THREAD = tex("thread");
    /** ロックオンの照準（四隅の鉤と、真ん中の小さな菱形。11月24日）。 */
    public static final ResourceLocation LOCK = tex("lock");
    /** ロックした敵の頭の上の、下向きの矢印。 */
    public static final ResourceLocation LOCK_ARROW = tex("lock_arrow");

    private FxTextures() {
    }

    private static ResourceLocation tex(String name) {
        return AmemaruMod.id("textures/fx/" + name + ".png");
    }
}
