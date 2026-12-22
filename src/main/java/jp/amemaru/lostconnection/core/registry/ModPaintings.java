package jp.amemaru.lostconnection.core.registry;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 絵の登録（12月22日）。
 *
 * <p>街の地図（{@link #TOWN_MAP}）：12月22日のご指示「ギルドにある塔の地図を街の地図に変更して街の地図を載せる」（ご回答：壁に大きな
 * 絵で飾る。施設の名前入りの街の絵を壁に掛け、右クリックで、大きく見られる地図の画面〈いまいる所の印つき〉）。ギルドの1階の右奥の
 * 白樺の板の壁（7×3 ブロック）いっぱいに掛ける。絵はギルドの構造物に入っている（{@code tools/mapgen/build_guild.py}）。
 * 絵の中身は {@code assets/amemaru/textures/painting/town_map.png}（{@code tools/mapgen/build_town_map.py} が、建てた街の形から
 * 描く。1ブロック128画素）。</p>
 *
 * <p>ふつうの絵（バニラの「絵」のアイテム）を掛けたときに選ばれる絵の一覧（{@code minecraft:placeable}）には入れない（ほかの壁に
 * 街の地図が出ないように）。</p>
 */
public final class ModPaintings {
    public static final DeferredRegister<PaintingVariant> PAINTINGS = DeferredRegister.create(ForgeRegistries.PAINTING_VARIANTS, AmemaruMod.MOD_ID);

    /** 絵の幅と高さ（画素。16で1ブロック）：7×3 ブロック */
    public static final int TOWN_MAP_WIDTH = 7 * 16;
    public static final int TOWN_MAP_HEIGHT = 3 * 16;

    public static final RegistryObject<PaintingVariant> TOWN_MAP = PAINTINGS.register("town_map",
            () -> new PaintingVariant(TOWN_MAP_WIDTH, TOWN_MAP_HEIGHT));

    /** 街の地図の絵の名前（{@code amemaru:town_map}） */
    public static final ResourceKey<PaintingVariant> TOWN_MAP_KEY = ResourceKey.create(Registries.PAINTING_VARIANT, AmemaruMod.id("town_map"));

    private ModPaintings() {
    }
}
