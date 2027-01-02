package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.platform.NativeImage;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.client.screen.BestiaryScreen;
import jp.amemaru.lostconnection.client.screen.SkillTreeScreen;
import jp.amemaru.lostconnection.client.screen.StatusScreen;
import jp.amemaru.lostconnection.client.screen.WorkshopScreen;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.c2s.AccessoryActionC2S;
import jp.amemaru.lostconnection.network.c2s.SetLoadoutC2S;
import jp.amemaru.lostconnection.network.c2s.UseSkillC2S;
import jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Base64;
import java.util.Locale;

/**
 * GitHub Actions の自動の確認でだけ動く、画面写真の撮影（遊ぶときは動かない）。
 *
 * <p>Java の起動オプションに {@code -Damemaru.ci.screenshots=true} があるときだけ、シングルプレイのワールドに
 * 入った後で、次の写真を撮る。写真はPNGをBase64にしてログに書き、ワークフローがそれを取り出して保存する。</p>
 * <ul>
 *   <li>Phase 1：HUD（ふつう・HPが減った直後・HPが少ないとき）、ステータス画面</li>
 *   <li>Phase 2：ナイトのスキル枠と誓気・訓練人形のダメージの数字、スキルツリー、職業の登録の画面、
 *       ウィザードの詠唱（三人称・モーション）と流星の着弾</li>
 *   <li>スキルの拡張（11月17日）：ナイトの溜め（誓いの円陣の中で）と溜め斬り、敵の頭の上の状態の印、凍てつく波動（凍結の氷と棘）、
 *       氷柱で砕く、星爆、雷霆、光の帳</li>
 *   <li>奥義のもう一つ（11月17日）：天断ちの構えと断った瞬間、奥義のつまみ（2つから1つ）、氷華の檻の詠唱と花が咲いたところ</li>
 *   <li>Phase 3：1階の4種類の敵、敵の予兆（突進の帯・叩きつけの円）、レアドロップの光の柱と知らせ、手に持った3Dの武器
 *       （一人称）、重鎧と法衣を着た姿（三人称。首飾り・腕輪・お守りを体に表示）、装備とアクセサリーの説明文、
 *       アクセサリーの画面、武器の工房（作る・強化）、図鑑</li>
 *   <li>建物の見本（11月19日、PHASE 1 の設計）：コネリアの冒険者ギルド（{@code amemaru:map/conelia/guild_hall}。
 *       正面は西）を空に置き、まわりの6か所から撮る（HUDは隠す）</li>
 *   <li>建物の見本（11月19日、PHASE 2 の設計）：コネリアの武器工房（{@code amemaru:map/conelia/weapon_workshop}。
 *       正面は南）。ギルドを片づけた同じ所に置き、まわりの6か所から撮る</li>
 *   <li>建物の見本（11月19日、PHASE 3 の設計）：コネリアの防具工房（{@code amemaru:map/conelia/armor_workshop}。
 *       正面は北）。武器工房を片づけた同じ所に置き、まわりの6か所から撮る</li>
 *   <li>建物の見本（11月20日、PHASE 4 の設計）：コネリアの装飾工房（{@code amemaru:map/conelia/accessory_workshop}。
 *       正面は南）。防具工房を片づけた同じ所に置き、まわりの6か所から撮る</li>
 *   <li>建物の見本（11月20日、PHASE 5 の設計）：商店街の北（料理屋が開く前と、開いたあとを重ねた形）と南</li>
 *   <li>建物の見本（11月20日、PHASE 6 の設計）：個人倉庫（{@code amemaru:map/conelia/personal_storage}）。
 *       商店街を片づけてギルドを置き直し、その東に受付棟と地下の保管庫を置く（ギルドの東の扉から渡り廊下でつながる形）。
 *       外の6か所と、1階・地下1層・ギルドの下の保管庫・地下2層の中の7か所から撮る</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class CiScreenshots {
    /**
     * 写真を撮るか。CIの確かめ（{@code -Damemaru.ci.screenshots=true}）のうち、{@code -Damemaru.ci.photos=false} のときは撮らない
     * （12月8日：20階までで写真が数時間かかり、CIのジョブの時間に収まらないため。ふだんの CI は起動の確かめとクライアントでの自動テスト
     * だけにして、写真は手で頼んだときに撮る）。{@code amemaru.ci.photos} を付けなければ、これまでどおり撮る。
     */
    private static final boolean ENABLED = Boolean.getBoolean("amemaru.ci.screenshots")
            && !"false".equalsIgnoreCase(System.getProperty("amemaru.ci.photos", "true"));
    /**
     * 12月15日（最後の確かめ）：写真の範囲。{@code town}（{@code -Damemaru.ci.photos.scope=town}）なら、街と城壁の外とエンディングの
     * 空のカメラだけを撮る（{@link #townShots}。数十分で終わる）。ほかは、これまでどおりすべて（20階までで数時間）。
     */
    private static final boolean TOWN_SCOPE = "town".equalsIgnoreCase(System.getProperty("amemaru.ci.photos.scope", "all"));
    /** 12月22日：写真の範囲 ui（個人倉庫・パーティの名前・ギルドスタッシュの画面だけ。数分。{@link #UI_SHOTS}） */
    private static final boolean UI_SCOPE = "ui".equalsIgnoreCase(System.getProperty("amemaru.ci.photos.scope", "all"));
    private static final int CHUNK = 4000;
    /**
     * 次の段階に進むまでに、少なくとも描くフレームの数。写真を撮った直後はゲームが遅れを取り戻すために1フレームで何tickも進むため、
     * tickだけで待つと、送ったスキルの結果がサーバーから届く前に次の写真を撮ってしまうことがある。
     */
    private static final int MIN_FRAMES = 4;

    private static int stage;
    private static int wait;
    private static int frames;
    /** 溜め斬りを放った後、放ったことが届くまで待ったtick。 */
    private static int releaseWait;
    /** 2回目の天断ちの構えが始まったのを見たか。 */
    private static boolean castSeen;
    @Nullable
    private static String pendingShot;
    /** 建物の見本を置いた所（構造物の角）。 */
    @Nullable
    private static BlockPos mapOrigin;
    /** 建物の写真の間は、HUD（ホットバー・チャットなど）を描かない。 */
    private static boolean hideHud;
    /** 建物の写真の前にいた所とゲームモード（撮った後で戻す。後で動く自動テストの場所を変えないため）。 */
    @Nullable
    private static BlockPos returnPos;
    private static String returnMode = "creative";

    /** 建物の見本の写真の名前と、撮る所：目の位置と見る所（構造物の中の座標。y=0 が地面）。
     *  はじめの6枚はギルド（tools/mapgen/build_guild.py の VIEWS と同じ：正面・左前・右前・入口の近く・上から・裏）。
     *  {@link #WEAPON_FIRST} からの6枚は武器工房（tools/mapgen/build_weapon.py の VIEWS と同じ：
     *  正面・東門の方・西・入口の近く・上から・裏）。
     *  {@link #ARMOR_FIRST} からの6枚は防具工房（tools/mapgen/build_armor.py の VIEWS と同じ：
     *  正面・交差点の角・環状路（西）・入口の近く・上から・裏）。
     *  {@link #ACCESSORY_FIRST} からの6枚は装飾工房（tools/mapgen/build_accessory.py の VIEWS と同じ：
     *  正面・広場の角・中央広場（西）・入口の近く・上から・裏）。
     *  {@link #MARKET_NORTH_FIRST} からの6枚は商店街の北（tools/mapgen/build_market.py の VIEWS_NORTH と同じ：
     *  環状路から北へ・西の店の並び・東の店の並び・中央広場から・上から・西の裏通り）、
     *  {@link #MARKET_OPEN_SHOT} の1枚は、寄付で開いた料理屋を重ねて置いたあと（中央広場の側の席）、
     *  {@link #MARKET_SOUTH_FIRST} からの6枚は商店街の南（VIEWS_SOUTH と同じ：環状路から南へ・渡り廊下・
     *  フリーマーケットへの通り抜け・南門の前の小広場・上から・環状路の交差点）。
     *  {@link #STORAGE_FIRST} からの13枚は個人倉庫（tools/mapgen/build_storage.py の CI_SHOTS と同じ：正面・入口・
     *  北東の角から・荷揚げの妻・裏・上から・広間・ハーヴィの立ち位置から窓口ごしに広間・地下1層の廊下・小部屋・鉄格子から保管庫・保管庫の中・
     *  地下2層の古代の間）。座標はギルドを置いた所から（個人倉庫は {@link #STORAGE_AT} だけずらして置く）。
     *  {@link #FREE_FIRST} からの7枚はフリーマーケットのはじめの形（tools/mapgen/build_freemarket.py の CI_SHOTS と同じ：
     *  北の門・東の門（通り抜けから）・中央通路・泉・市場監督の小屋・休み場・上から）、{@link #FREE_MORE_SHOT} からの2枚は
     *  寄付で露店が増えたあと（上から・北の島の並び）。座標はフリーマーケットを置いた所から（商店街の南を
     *  {@link #FREE_SOUTH_AT} だけずらして東に並べる）。
     *  {@link #CHURCH_FIRST} からの12枚は結びの教会（tools/mapgen/build_church.py の CI_SHOTS と同じ：正面・鐘楼・南・上から・
     *  裏・身廊・内陣・南の側廊・鐘の間・療養所の2階・記憶の庭・名を刻む石）、{@link #CHURCH_COUNSEL_SHOT} の1枚は、
     *  6日目に開く記憶の相談所を重ねたあと（南の側廊から書庫の扉）。座標は教会を置いた所から（記憶の庭を
     *  {@link #CHURCH_GARDEN_AT} だけずらして南に並べる）。
     *  {@link #FISH_FIRST} からの11枚は釣り堀（tools/mapgen/build_fishing.py の CI_SHOTS と同じ：入口の門・上から・上の台・
     *  下の桟橋の先・アーチの下の桟橋・湧き口・西の岸・釣り具屋のカウンター・水門の内側・水門の外の面・路地）、
     *  {@link #FISH_LAKESIDE_SHOT} からの3枚は寄付で開いた湖畔の釣り場を重ねたあと（岸の板の道・長い桟橋の先から・
     *  開いた水門の内側）、{@link #FISH_FROZEN_SHOT} の1枚は第2章の氷を重ねたあと。座標は釣り堀の地面の所から
     *  （釣り堀は {@link #FISH_POND_AT}、水門と湖は {@link #FISH_GATE_AT}、路地は {@link #FISH_ALLEY_AT} だけずらして置く）。
     *  {@link #CASINO_FIRST} からの9枚はカジノ（tools/mapgen/build_casino.py の CI_SHOTS と同じ：正面・南門の内から・上から・
     *  背面・大広間のアーチから・酒場・VIPルーム・地下の噂の間・2階の宴の間）、{@link #CASINO_HIGHLOW_SHOT} の1枚は
     *  共同事業②の「ハイ＆ロー」を重ねたあと（カードの卓）、{@link #CASINO_NEW_SHOT} の1枚は共同事業⑥の「カジノの新台入替」を
     *  重ねたあと（宴の間の新台の島。11月27日。前は魚レース）。座標はカジノの地面の所から（カジノは {@link #CASINO_AT} だけずらして置く）。
     *  {@link #TOWER_FIRST} からの11枚は塔の入口（tools/mapgen/build_tower.py の CI_SHOTS と同じ：北門の外から・広場の南西から・
     *  上から・東から・門の前から通路ごし・広間の入口から転移門・台の上から輪の向こうの大扉・塔の灯りとバルドの書見台・受付・
     *  控えの間・門の上の歩廊）、{@link #TOWER_MONUMENT_SHOT} の1枚は、1週目の共同の目標のあとの記念碑を重ねたあと。
     *  座標は塔の入口を置いた所の足もとの地面（世界の x −22, y 0, z −177）から（塔の入口は {@link #TOWER_AT}、塔前広場は
     *  {@link #TOWER_PLAZA_AT} だけずらして置く）。 */
    private static final String[] MAP_SHOTS = {
            "map_guild_front", "map_guild_left", "map_guild_right", "map_guild_close", "map_guild_aerial", "map_guild_back",
            "map_weapon_front", "map_weapon_gate", "map_weapon_west", "map_weapon_close", "map_weapon_aerial",
            "map_weapon_back",
            "map_armor_front", "map_armor_corner", "map_armor_west", "map_armor_close", "map_armor_aerial",
            "map_armor_back",
            "map_accessory_front", "map_accessory_corner", "map_accessory_west", "map_accessory_close",
            "map_accessory_aerial", "map_accessory_back",
            "map_market_north_street", "map_market_north_west", "map_market_north_east", "map_market_north_plaza",
            "map_market_north_aerial", "map_market_north_back",
            "map_market_restaurant_open",
            "map_market_south_street", "map_market_south_west", "map_market_south_arch", "map_market_south_gate",
            "map_market_south_aerial", "map_market_south_corner",
            "map_storage_front", "map_storage_entrance", "map_storage_east", "map_storage_hoist", "map_storage_back",
            "map_storage_aerial", "map_storage_hall", "map_storage_counter", "map_storage_corridor", "map_storage_room",
            "map_storage_grille", "map_storage_vault", "map_storage_ancient",
            "map_freemarket_north_gate", "map_freemarket_east_gate", "map_freemarket_lane", "map_freemarket_fountain",
            "map_freemarket_booth", "map_freemarket_rest", "map_freemarket_aerial",
            "map_freemarket_more_aerial", "map_freemarket_more_north",
            "map_church_front", "map_church_tower", "map_church_south", "map_church_aerial", "map_church_back",
            "map_church_nave", "map_church_chancel", "map_church_aisle", "map_church_bell", "map_church_sanatorium",
            "map_church_garden", "map_church_memorial", "map_church_counsel",
            "map_fishing_entrance", "map_fishing_aerial", "map_fishing_deck", "map_fishing_pier", "map_fishing_arch",
            "map_fishing_spring", "map_fishing_west", "map_fishing_shop", "map_fishing_gate_in", "map_fishing_gate_out",
            "map_fishing_alley", "map_fishing_lakeside", "map_fishing_lakeside_pier", "map_fishing_gate_open",
            "map_fishing_frozen",
            "map_casino_front", "map_casino_gate", "map_casino_aerial", "map_casino_back", "map_casino_in_hall",
            "map_casino_in_bar", "map_casino_vip", "map_casino_rumor", "map_casino_banquet", "map_casino_highlow",
            "map_casino_new_machines",
            "map_tower_approach", "map_tower_plaza", "map_tower_aerial", "map_tower_east", "map_tower_passage",
            "map_tower_hall", "map_tower_ring", "map_tower_board", "map_tower_reception", "map_tower_waiting",
            "map_tower_walk", "map_tower_monument"};
    private static final double[][] MAP_VIEWS = {
            {-30, 16, 21, 18, 13, 21},
            {-22, 22, -18, 16, 12, 16},
            {-20, 18, 62, 16, 12, 24},
            {-15, 11, 21, 6, 13, 21},
            {-16, 42, 54, 20, 12, 21},
            {66, 26, -14, 20, 12, 18},
            {0, 5, 36, 9, 10, 14},
            {38, 7, 34, 14, 8, 11},
            {-22, 6, 30, 9, 8, 11},
            {11, 2.8, 25, 10, 4, 18},
            {-6, 30, 36, 11, 8, 10},
            {2, 15, -16, 12, 9, 8},
            {11, 5, -22, 11, 9, 9},
            {-9, 6, -11, 8, 8, 8},
            {-20, 5, 14, 2, 6, 10},
            {4, 2.8, -9, 7, 3.5, 2},
            {-7, 25, -12, 9, 8, 10},
            {24, 14, 34, 10, 8, 12},
            {10, 5, 38, 10, 8.5, 12},
            {-12, 6, 33, 9, 8, 12},
            {-22, 6, 13, 3, 8, 12},
            {3, 2.8, 28, 4, 3.2, 19},
            {-8, 27, 34, 9, 9, 12},
            {26, 14, -12, 9, 8, 10},
            {18.5, 9, 38, 18.5, 4, 0},
            {22.5, 3, 22, 10, 6, 9},
            {17.5, 4, 26, 27, 6, 8},
            {18.5, 5, -14, 18.5, 5, 10},
            {38, 36, 48, 16, 2, 14},
            {-6, 12, 38, 6, 7, 16},
            {15, 3.8, -6, 6.5, 5.5, 5},
            {18.5, 9, -8, 18.5, 3, 30},
            {23, 4, 16.5, 10, 6.5, 16.5},
            {19, 2.6, 17, 8, 3.5, 17},
            {9, 6.5, 50, 8, 2.5, 38},
            {36, 34, -6, 8, 2, 24},
            {27, 5, -10, 16, 4, 4},
            {39, 8, 59, 41, 7.5, 32},
            {43.5, 4.6, 46.5, 43.5, 6.2, 37},
            {64, 9, 48, 50, 8.5, 29},
            {61, 7, 36, 51, 12.5, 29},
            {58, 14, 4, 42, 8, 28},
            {62, 32, 58, 39, 6, 26},
            {43.5, 4.62, 36.4, 43.5, 4.2, 28},
            {43.5, 4.62, 29.2, 43.5, 4.2, 37},
            {46.3, 0.62, 35.4, 30, -0.5, 34.5},
            {41.5, 0.62, 31.9, 41.5, -0.6, 29},
            {33.8, 0.62, 34.8, 18, -0.2, 35},
            {29.4, 0.62, 22.5, 17, -0.5, 28},
            {44.5, -3.38, 22.5, 35, -4.2, 27.5},
            {14.5, 3.6, -6, 14.5, 2.8, 14},
            {38, 2.62, 17, 15, 3, 17},
            {27.5, 2.62, 17, 12, 2.6, 17},
            {21.4, 3.3, 23.6, 12.5, 2.2, 13},
            {14.5, 2.62, 9.5, 19.5, 3, 3.6},
            {14.5, 3.3, 21.4, 14.5, 4, 30},
            {-8, 21, 41, 15.5, 0, 14.5},
            {-8, 21, 41, 15.5, 0, 14.5},
            {1.6, 2.62, 7.5, 28, 2.4, 7.5},
            {60, 5, 22.5, 28, 14, 20.5},
            {48, 8, -7, 29, 20, 8},
            {44, 6, 44, 15, 9, 28},
            {70, 50, 70, 20, 8, 24},
            {-14, 10, -6, 8, 10, 14},
            {32.5, 4.62, 22.5, 6, 6.5, 22.5},
            {15.5, 4.62, 22.5, 2, 7.5, 22.5},
            {24.5, 4.62, 24.5, 31.5, 4, 30.5},
            {26.5, 22.62, 10.5, 31, 24.5, 6},
            {5.5, 8.62, 9.5, 5.5, 8.4, 3},
            {21.5, 2.62, 39.5, 21.5, 3, 52},
            {21.5, 2.62, 47.2, 21.5, 3.6, 51.5},
            {14.3, 4.62, 28.4, 9, 4.3, 29.8},
            {44, 4, 34, 22, 0, 25},
            {20, 35, 10, 15, -4, 29},
            {27.6, 3.9, 21.6, 9, -2, 31},
            {11.5, 0.62, 26.5, 28, 2, 20},
            {16.5, 2.62, 12.5, 16.5, -2, 24},
            {8.4, 1.4, 22.4, 5.5, -0.4, 16.6},
            {2, 2.62, 28.5, 25, 1, 22},
            {26.5, 3.62, 19.5, 30.5, 2.4, 17.5},
            {14, 2.62, 47, -1, 3, 40},
            {-18, 2.62, 52, -1, 4, 41},
            {36, 2.62, 60, 30, 0, 45},
            {-8, 2.62, 47, -18, -2, 54},
            {-22, 0.62, 52.5, -2, 1, 52.5},
            {14, 2.62, 47, -1, 3, 40},
            {22.5, 6.5, 13, 13, -3, 21.5},
            {-11, 2.62, 16.5, 8, 12, 16.5},
            {-6, 2.62, 36, 15, 10, 18},
            {-9, 30, 42, 22, 6, 16},
            {55, 14, -2, 25, 8, 18},
            {15.5, 4.62, 16.5, 30, 5, 16.5},
            {18.5, 4.62, 21.5, 27, 4.5, 6},
            {30.5, 4.62, 16.5, 36.5, 3.6, 18.5},
            {31.6, 0.62, 15.6, 36.6, -0.1, 18},
            {16.6, 11.62, 16.5, 29, 13, 16.5},
            {20.4, 5.4, 24.6, 17.6, 3.6, 26.8},
            {22, 12.62, 8.6, 22, 10.6, 18},
            {22.5, 2.62, 59.5, 22.5, 20, 12},
            {9.5, 2.62, 60.5, 30, 9, 31},
            {-14, 44, 69, 22, 14, 27},
            {66, 12, 49, 30, 18, 17},
            {22.5, 5.62, 29.5, 22.5, 9, 5},
            {22.5, 5.62, 18.5, 22.5, 11, 4},
            {22.5, 8.62, 10.5, 22.5, 10, 0},
            {26.5, 8.62, 10.5, 35, 8, 12},
            {15.5, 5.62, 21.5, 10, 5, 26},
            {6.5, 5.62, 18.5, 3, 4.5, 11},
            {34.5, 16.62, 23.5, 16, 18, 23.5},
            {17.5, 3.62, 51.5, 9, 5, 47},
    };
    /** 武器工房の写真の始まり。ここで、ギルドを片づけて武器工房を置く。 */
    private static final int WEAPON_FIRST = 6;
    /** 防具工房の写真の始まり。ここで、武器工房を片づけて防具工房を置く。 */
    private static final int ARMOR_FIRST = 12;
    /** 装飾工房の写真の始まり。ここで、防具工房を片づけて装飾工房を置く。 */
    private static final int ACCESSORY_FIRST = 18;
    /** 商店街の北の写真の始まり。ここで、装飾工房を片づけて商店街の北（中央広場の縁から環状路まで）を置く。 */
    private static final int MARKET_NORTH_FIRST = 24;
    /** 寄付で開いた料理屋の写真。ここで、商店街の北の上に、開いたあとの料理屋を重ねて置く（片づけない）。 */
    private static final int MARKET_OPEN_SHOT = 30;
    /** 商店街の南の写真の始まり。ここで、北を片づけて商店街の南（環状路から南門の前まで）を置く。 */
    private static final int MARKET_SOUTH_FIRST = 31;
    /** 重ねて置く構造物（前の建物を片づけない）。 */
    private static final String MARKET_OPEN = "market_restaurant_open";
    /** 個人倉庫の写真の始まり。ここで、商店街の南を片づけてギルドを置き直し、その東に個人倉庫を重ねて置く。 */
    private static final int STORAGE_FIRST = 37;
    /** 個人倉庫の構造物。ギルドの後に置く（ギルドの東の扉の外の段と、地下の保管庫の所のギルドの土台を上書きする）。 */
    private static final String STORAGE = "personal_storage";
    /** 個人倉庫を置く所（ギルドを置いた所から）：世界の (x 22, 道の下 7, z -82) とギルドの (x 6, 道, z -100) の差。 */
    private static final int[] STORAGE_AT = {16, -7, 18};
    /** フリーマーケットの写真の始まり。ここで、ギルドと個人倉庫（地下も）を広く片づけ、フリーマーケットを置き、その東に商店街の南を並べる。 */
    private static final int FREE_FIRST = 50;
    /** フリーマーケットの構造物（はじめの形。露店12区画）。 */
    private static final String FREE = "free_market";
    /** 寄付で露店が増えたあとの写真。ここで、はじめの形の上に、増えた8区画を同じ所から重ねて置く（片づけない）。 */
    private static final int FREE_MORE_SHOT = 57;
    /** 重ねて置く構造物（増えた8区画の露店。区画の外は structure_void）。 */
    private static final String FREE_MORE = "free_market_expanded";
    /** 商店街の南を置く所（フリーマーケットを置いた所から）：世界の (x −18, 道, z 60) とフリーマーケットの (x −48, 道, z 60) の差。 */
    private static final int[] FREE_SOUTH_AT = {30, 0, 0};
    /**
     * フリーマーケットの前に片づける範囲（建物を置いた所から。東西・高さ・南北の始まりと終わり）：ギルド（0〜35、0〜37、0〜40）と、
     * その東の個人倉庫（16〜55、−7〜22、18〜40）を両方包む。
     */
    private static final int[] FREE_CLEAR = {0, -7, 0, 55, 37, 43};
    /** 結びの教会の写真の始まり。ここで、フリーマーケットと商店街の南を広く片づけ、教会を置き、その南に記憶の庭を並べる。 */
    private static final int CHURCH_FIRST = 59;
    /** 結びの教会の構造物（礼拝堂・鐘楼・療養所の棟と、教会前広場・北の庭・南の小道。46×41×38）。 */
    private static final String CHURCH = "church";
    /** 記憶の庭の構造物（25×12×18）。 */
    private static final String CHURCH_GARDEN = "church_garden";
    /** 記憶の庭を置く所（教会を置いた所から）：世界の (x −96, 道, z 16) と教会の (x −105, 道, z −22) の差。 */
    private static final int[] CHURCH_GARDEN_AT = {9, 0, 38};
    /** 記憶の相談所が開いたあとの写真。ここで、教会の上に、相談所の看板・待つ長椅子・腰かけを同じ所から重ねて置く（片づけない）。 */
    private static final int CHURCH_COUNSEL_SHOT = 71;
    /** 重ねて置く構造物（6日目に開く記憶の相談所。ほかのマスは書いていないので、教会を消さない）。 */
    private static final String CHURCH_COUNSEL = "church_counsel";
    /**
     * 教会の前に片づける範囲（建物を置いた所から）：フリーマーケット（0〜29、0〜9、0〜31）と、その東の商店街の南
     * （30〜66、0〜37、0〜43）を包み、教会（0〜45、0〜40、0〜37）と記憶の庭（9〜33、0〜11、38〜55）の所まで広げる。
     */
    private static final int[] CHURCH_CLEAR = {0, 0, 0, 66, 40, 55};
    /** 釣り堀の写真の始まり。ここで、教会と記憶の庭を広く片づけ、釣り堀・水門と湖・路地を並べて置く。 */
    private static final int FISH_FIRST = 72;
    /** 釣り堀の構造物（池・古い石の縁とアーチ・湧き口・上の台と釣り具屋・桟橋・水辺の小屋・入口の広場。36×25×44。地面は Y 9）。 */
    private static final String FISH = "fishing_pond";
    /** 水門と湖の構造物（水門の門の建物と、そのまわりの城壁・城壁沿いの道・城壁の外の湖。48×34×48）。 */
    private static final String FISH_GATE = "water_gate";
    /** 釣り堀の南東の出口から、フリーマーケットの西の門への路地の構造物（18×8×14。地面は Y 1）。 */
    private static final String FISH_ALLEY = "fishing_alley";
    /** 釣り堀を置く所：地面のブロック（Y 9）を、片づけたあとの草の高さにそろえる。 */
    private static final int[] FISH_POND_AT = {0, -9, 0};
    /** 水門と湖を置く所（釣り堀の地面の所から）：世界の (x −131, z 48) と釣り堀の (x −95, z 23) の差。高さは釣り堀と同じ。 */
    private static final int[] FISH_GATE_AT = {-36, -9, 25};
    /** 路地を置く所：世界の (x −66, z 66) と釣り堀の (x −95, z 23) の差。路地の地面は Y 1。 */
    private static final int[] FISH_ALLEY_AT = {29, -1, 43};
    /** 寄付で開いた湖畔の釣り場の写真の始まり。ここで、水門と湖の上に、開いたあとの形を同じ所から重ねて置く（片づけない）。 */
    private static final int FISH_LAKESIDE_SHOT = 83;
    /** 重ねて置く構造物（湖畔の釣り場。古い堰・水門の堰板・落とし格子を開け、岸の板の道・大会の台・長い桟橋・受付の小屋を足す）。 */
    private static final String FISH_LAKESIDE = "fishing_lakeside";
    /** 第2章の氷の写真。ここで、釣り堀の上に、凍った池の北の半分を同じ所から重ねて置く（片づけない）。 */
    private static final int FISH_FROZEN_SHOT = 86;
    /** 重ねて置く構造物（第2章の氷。氷のマスだけを書く）。 */
    private static final String FISH_FROZEN = "fishing_pond_frozen";
    /**
     * 釣り堀の前に片づける範囲（建物を置いた所から）：教会と記憶の庭（0〜66、0〜40、0〜55）を包み、釣り堀（0〜35、−9〜15、0〜43）・
     * 水門と湖（−36〜11、−9〜24、25〜72）・路地（29〜46、−1〜6、43〜56）の所まで広げる。
     */
    private static final int[] FISH_CLEAR = {-36, -9, 0, 66, 40, 72};
    /** カジノの写真の始まり。ここで、釣り堀・水門と湖・路地を広く片づけ（{@link #FISH_CLEAR}）、カジノを置く。 */
    private static final int CASINO_FIRST = 87;
    /** カジノの構造物（建物・前の小広場・北の路地・東の裏の通路・南の小道と、地下の秘密の階。43×29×36。地面は Y 3）。 */
    private static final String CASINO = "casino";
    /** カジノを置く所：地面のブロック（Y 3）を、片づけたあとの草の高さにそろえる。 */
    private static final int[] CASINO_AT = {0, -3, 0};
    /** 共同事業②の「ハイ＆ロー」の写真。ここで、カジノの上に、カードの卓を同じ所から重ねて置く（片づけない）。 */
    private static final int CASINO_HIGHLOW_SHOT = 96;
    /** 重ねて置く構造物（ハイ＆ロー。南の側廊のカードの卓の布と仕切りと札、卓のカードとチップの額縁だけを書く）。 */
    private static final String CASINO_HIGHLOW = "casino_highlow";
    /** 共同事業⑥の「カジノの新台入替」の写真（11月27日。前は魚レース）。ここで、カジノの上に、宴の間の新台の島を同じ所から重ねて置く。 */
    private static final int CASINO_NEW_SHOT = 97;
    /** 重ねて置く構造物（新台の間。宴の間の真ん中の島と絨毯と札だけを書く）。 */
    private static final String CASINO_NEW = "casino_new_machines";
    /** 塔の入口の写真の始まり。ここで、カジノを広く片づけ（{@link #TOWER_CLEAR}）、塔の入口と、その南に塔前広場を置く。 */
    private static final int TOWER_FIRST = 98;
    /** 塔の入口の構造物（門の棟・広間・転移門・両翼・塔の基部の壁。45×48×30。足もとの地面の1つ上から置く）。 */
    private static final String TOWER = "tower_entrance";
    /** 塔前広場の構造物（47×18×32。地面は Y 1）。 */
    private static final String TOWER_PLAZA = "tower_plaza";
    /** 塔の入口を置く所：足もとの地面（草）の1つ上から。 */
    private static final int[] TOWER_AT = {0, 1, 0};
    /** 塔前広場を置く所：世界の (x −23, y −1, z −147) と、塔の入口の足もとの (x −22, y 0, z −177) の差。 */
    private static final int[] TOWER_PLAZA_AT = {-1, -1, 30};
    /** 1週目の共同の目標のあとの写真。ここで、塔前広場の上に、記念碑を同じ所から重ねて置く（片づけない）。 */
    private static final int TOWER_MONUMENT_SHOT = 109;
    /** 重ねて置く構造物（記念碑。台と碑と碑文の看板だけを書く）。 */
    private static final String TOWER_MONUMENT = "tower_plaza_monument";
    /** 塔の入口の前に片づける範囲（建物を置いた所から）：カジノ（0〜42、−3〜25、0〜35）を包み、塔前広場の所（−1〜45、30〜61）まで広げる。 */
    private static final int[] TOWER_CLEAR = {-1, -3, 0, 45, 25, 61};
    /** 片づける範囲（東西・高さ・南北）：いちばん大きい構造物（東西は商店街の37、南北は商店街の南の44）を包む大きさ。 */
    private static final int[] CLEAR_SIZE = {37, 38, 44};
    /**
     * 建物の見本の写真の段階の始まり（Phase 3 の写真の後に撮る）。写真1枚に2段階を使い、建物が増えると段階も増えるので、
     * ほかの段階（0〜62・100〜124・330〜331）と重ならない所から始める。
     */
    private static final int MAP_STAGE = 400;
    /** Phase 3（敵・ドロップ・装備・工房・図鑑）の写真の段階の始まり（建物の見本の前に撮る）。 */
    private static final int P3 = 100;
    /** Phase 3の工房の写真で置いた台の場所。 */
    @Nullable
    private static BlockPos workbench;
    /** Phase 3の写真の前にいた場所（撮り終えたら戻る）。 */
    @Nullable
    private static BlockPos p3Return;
    /** Phase 3の写真の床の高さ（その場所の真上の空）。 */
    private static final int P3_FLOOR = 229;
    /** 装備のデザイン（水門の鍵盾）の写真。 */
    private static final int GEAR = 140;
    /** 装備のデザインの写真の前にいた場所（撮り終えたら戻る）。 */
    @Nullable
    private static BlockPos gearReturn;
    /**
     * 街全体の写真（11月21日）の段階の始まり。建物の見本の写真の後に、確かめ用の {@code /amemaru admin city build} で
     * 11施設を地図の位置に並べて空に建て、{@code /amemaru admin city tp} の場所から撮る。
     */
    private static final int CITY = 700;
    /** 街を建てる高さ（道のブロックの高さ。空に建てる） */
    private static final int CITY_Y = 200;
    /** 街を建てた所（中央広場の真ん中） */
    @Nullable
    private static BlockPos cityOrigin;
    /** 建て終わるのを待つ：建てる前の回数と、待った回数 */
    private static int cityBuilds;
    private static int cityWaits;
    private static boolean cityDone;
    /**
     * 街全体の写真：{写真の名前, city tp の場所, 移ってから待つ tick}。場所が null の行は、写真の代わりに夜にする（night）・
     * コマンドを送る（cmd。4つめがコマンド）・はじめの形を建て直す（rebuild）・育ったあとの形を建て直す（grown）。
     * 遠くへ移ると、まわりの形を作り直すのに時間がかかる（上からと斜めは長めに待つ）。
     */
    private static final String[][] CITY_SHOTS = joinShots(cityShots1(), cityShots2(), cityShots3(), cityShots4(), cityShots5(),
            cityShots6(), cityShots6b(), cityShots7(), cityShots8(), cityShots9(), cityShots10(), cityShots11(), cityShots12(), cityShots13(), cityShots14(), cityShots15(),
            cityShots16(), cityShots17(), cityShots18(), cityShots19(), cityShots20(), cityShotsEnd());

    /** 12月15日：写真の範囲が town のときの台本（{@link #TOWN_SCOPE}）。 */
    private static final String[][] TOWN_SHOTS = townShots();

    /**
     * 12月22日：写真の範囲が ui のときの台本（{@link #UI_SCOPE}）。街は建てない。個人倉庫（1ページ54枠・10ページ。1ページ目・
     * 3ページ目・契約の案内・受け取り箱）、本物のパーティ（見本の仲間 Aoi と組み、名前「雨宿り隊」を付ける。パーティの画面と体力の欄）、
     * ギルドスタッシュ（入れた・出した記録のある見本。ページと記録）。12月22日（その2）：街の地図（ギルドの構造物だけを空に置き、
     * 1階の右奥の街の地図の絵を撮る。絵を右クリックして、大きな地図の画面を撮る）。
     */
    private static final String[][] UI_SHOTS = {
            {"hud", null, "5", "on"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"cmd", null, "5", "time set noon"},
            // 12月24日：6人のパーティの画面（入りきらない分をスクロールする。上のはしと、いちばん下まで動かしたところ）
            {"p24_party_six", null, "10"},
            {"screen", null, "20", "party"},
            {"snap", null, "10", "p24_party_six_top"},
            {"p24_party_scroll", null, "10"},
            {"snap", null, "10", "p24_party_six_end"},
            {"screen", null, "10", "hold"},
            {"party_clear", null, "5"},
            // 12月24日：武器工房の「分解」（+6の古代石の剣：レシピの素材の半分と、強化の素材の半分）。確かめ → 分解したあと
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "gamemode survival @p"},
            {"cmd", null, "5", "amemaru admin gear give @p amemaru:ancient_stone_sword uncommon 82 6"},
            {"p24_bench", null, "10", "weapon"},
            {"p24_open", null, "15"},
            {"p24_place", null, "10"},
            {"p24_tab", null, "15", "3"},
            {"snap", null, "10", "p24_dismantle_weapon"},
            {"p24_confirm", null, "5"},
            {"snap", null, "5", "p24_dismantle_confirm"},
            {"p24_dismantle", null, "15"},
            {"snap", null, "10", "p24_dismantle_done"},
            {"p24_close", null, "10"},
            // 防具工房：レシピのない盾（ボスの品。修理の素材の2倍）と、分解できないユニーク装備（祈願の★5）
            // 1月2日：左手の品（静氷の戦扇を防具工房の台に・籠手と小物を左右の手に）
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "amemaru admin gear give @p amemaru:silent_ice_fan"},
            {"p24_bench", null, "10", "armor"},
            {"p24_open", null, "15"},
            {"p24_place", null, "10"},
            {"p24_tab", null, "15", "3"},
            {"snap", null, "10", "offhand_fan_bench"},
            {"p24_close", null, "10"},
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "setblock ~ ~ ~-1 air"},
            {"cmd", null, "5", "item replace entity @p weapon.mainhand with amemaru:apprentice_gauntlets"},
            {"cmd", null, "20", "item replace entity @p weapon.offhand with amemaru:keepsake_gard"},
            {"snap", null, "10", "offhand_gauntlets"},
            {"cmd", null, "5", "item replace entity @p weapon.mainhand with amemaru:apprentice_bow"},
            {"cmd", null, "20", "item replace entity @p weapon.offhand with amemaru:silent_ice_mirror"},
            {"snap", null, "10", "offhand_bow"},
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "amemaru admin gear give @p amemaru:floodgate_key_shield"},
            {"p24_bench", null, "10", "armor"},
            {"p24_open", null, "15"},
            {"p24_place", null, "10"},
            {"p24_tab", null, "15", "3"},
            {"snap", null, "10", "p24_dismantle_drop"},
            {"p24_close", null, "10"},
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "amemaru admin gear give @p amemaru:ember_oath_sword"},
            {"p24_bench", null, "10", "weapon"},
            {"p24_open", null, "15"},
            {"p24_place", null, "10"},
            {"p24_tab", null, "15", "3"},
            {"snap", null, "10", "p24_dismantle_unique"},
            {"p24_close", null, "10"},
            // 12月24日（その2）：祈願の★5は分解できる（第1章の品：結晶の欠片20・残響の欠片6・揺らぎの結晶1・留め糸1）
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "amemaru admin gear give @p amemaru:earth_horn_greatsword"},
            {"p24_bench", null, "10", "weapon"},
            {"p24_open", null, "15"},
            {"p24_place", null, "10"},
            {"p24_tab", null, "15", "3"},
            {"snap", null, "10", "p24_dismantle_gacha_five"},
            {"p24_close", null, "10"},
            // 雑貨屋の「売る」のタブ（祈願の★5の買い取り）
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "amemaru admin gear give @p amemaru:millennium_tree_staff"},
            {"p24_shop", null, "20"},
            {"p24_shop_sell", null, "10"},
            {"snap", null, "10", "p24_shop_gacha_five"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "gamemode creative @p"},
            // 12月24日：祈願の画面（★4 9%・天井70回・祈願札1〜3枚）
            {"cmd", null, "5", "amemaru admin gacha tokens @p grassland 3"},
            {"cmd", null, "20", "amemaru admin gacha open @p grassland"},
            {"snap", null, "20", "p24_gacha"},
            {"screen", null, "10", "hold"},
            // 12月24日：デスペナルティ（教会へ戻ると、結晶果の効果が1つ消える。チャットの知らせ）
            {"cmd", null, "5", "amemaru admin fruit set @p attack 5"},
            {"cmd", null, "5", "amemaru admin down @p church"},
            {"snap", null, "30", "p24_church_fruit"},
            {"cmd", null, "5", "amemaru admin fruit set @p attack 0"},
            {"screen", null, "10", "hold"}};

    /**
     * 12月15日（最後の確かめ）：街を空に建て、城壁の外（門の外へ続く道・森と山・湖・昔の人の跡）も建てて、上から・門の上から撮る。
     * エンディングのコネリアの場面のはじめ（北から街へ・塔の頂からの光と金色の輪・南の地平線へ向く空のカメラ）を2回撮る：ふつうと、
     * 大結晶から9区画より遠くを手放したとき（サーバーの描画距離が10ほどのときの見え方。遠くの景色が、霧の中まで続くか）。夜も撮る。
     */
    private static String[][] townShots() {
        return new String[][]{
            {"keep_hold", null, "5"},
            {"outskirts", null, "300"},
            {"city_top_n", "top_n", "200"}, {"city_top_s", "top_s", "200"},
            {"city_aerial_se", "aerial_se", "240"}, {"city_aerial_nw", "aerial_nw", "240"},
            {"outskirts_south", "outskirts_south", "200"}, {"outskirts_east", "outskirts_east", "200"},
            {"outskirts_north", "outskirts_north", "200"}, {"outskirts_west", "outskirts_west", "200"},
            {"outskirts_aerial", "outskirts_aerial", "260"}, {"outskirts_ending_high", "ending_high", "240"},
            {"city_gate_south", "gate_south", "160"}, {"city_wall", "wall", "120"}, {"city_plaza", "plaza", "120"},
            // エンディングのコネリアの場面のはじめ（大結晶の南に立つ。カメラは本人を離れる）
            {"cmd", null, "200", "tp @p {at:0.5,1,14.5} 180 0"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:town/ending @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "outskirts_ending_north"},
            {"snap_keep", null, "100", "outskirts_ending_wave"},
            {"snap_keep", null, "50", "outskirts_ending_pan_start"},
            {"snap_keep", null, "80", "outskirts_ending_pan_mid"},
            // 12月15日：75では、場面が先へ進んだあと（療養所の中）を撮っていた
            {"snap_keep", null, "35", "outskirts_ending_villages"},
            {"scene_stop", null, "60"},
            // 同じ場面を、大結晶から9区画より遠くを手放して（サーバーの描画距離が10ほどのとき）
            {"cmd", null, "100", "tp @p {at:0.5,1,14.5} 180 0"},
            {"drop_chunks", null, "60", "9"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:town/ending @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "outskirts_vd_ending_north"},
            {"snap_keep", null, "100", "outskirts_vd_ending_wave"},
            {"snap_keep", null, "130", "outskirts_vd_ending_pan_mid"},
            {"snap_keep", null, "75", "outskirts_vd_ending_villages"},
            {"scene_stop", null, "60"},
            // 遠くの景色だけ（この人から5区画より遠くを手放す）
            {"cmd", null, "200", "amemaru admin city tp ending_high @p"},
            {"drop_chunks", null, "60", "5"},
            {"snap", null, "20", "outskirts_far_high"},
            {"cmd", null, "260", "amemaru admin city tp outskirts_aerial @p"},
            {"drop_chunks", null, "60", "5"},
            {"snap", null, "20", "outskirts_far_aerial"},
            // 夜
            {"night", null, "60"},
            {"outskirts_night_high", "ending_high", "240"}, {"outskirts_night_south", "outskirts_south", "200"},
            {"cmd", null, "20", "time set noon"}};
    }

    /** 写真の台本を、いくつかに分けて作る（11月30日：ひとつの配列では、メソッドの大きさの上限（64KB）を超えたので）。 */
    private static String[][] joinShots(String[][]... parts) {
        java.util.List<String[]> all = new java.util.ArrayList<>();
        for (String[][] part : parts) {
            all.addAll(java.util.Arrays.asList(part));
        }
        return all.toArray(new String[0][]);
    }

    private static String[][] cityShots1() {
        return new String[][]{
            // 12月15日：城壁の外（門の外へ続く道・森と山・湖・昔の人の跡）も建てる。このあとの建て直しでも残る
            {"outskirts", null, "300"},
            {"city_top_n", "top_n", "200"}, {"city_top_s", "top_s", "200"},
            {"city_aerial_se", "aerial_se", "240"}, {"city_aerial_nw", "aerial_nw", "240"},
            {"city_plaza", "plaza", "100"}, {"city_guild", "guild", "100"}, {"city_storage", "storage", "100"},
            {"city_weapon", "weapon", "100"}, {"city_armor", "armor", "100"}, {"city_accessory", "accessory", "100"},
            {"city_market", "market", "100"}, {"city_free_market", "free_market", "100"}, {"city_church", "church", "100"},
            {"city_fishing", "fishing", "100"}, {"city_lake", "lake", "100"}, {"city_casino", "casino", "100"},
            {"city_tower", "tower", "100"},
            // Phase 5：街並み（家並み・南の門・倉庫地区・角の塔と城壁）
            {"city_houses", "houses", "140"}, {"city_gate_south", "gate_south", "140"}, {"city_warehouses", "warehouses", "140"},
            {"city_wall", "wall", "100"},
            // 直しの書き出しを通しで確かめる（ログで見る）。直しがなければ「新しい直しはありませんでした」（自然に変わる所を数えない）。
            // ギルドの上の空に金のブロックを置くと、書き出す前の建て直しは止まる。書き出すと、建て直しても残る。空気に戻して書き出すと、
            // 直しのファイルは消える（Modの形と同じになった直しを外す）
            {"cmd", null, "60", "amemaru admin city export"},
            {"cmd", null, "20", "setblock {guild} minecraft:gold_block"},
            {"cmd", null, "60", "amemaru admin city build at {origin}"},
            {"cmd", null, "60", "amemaru admin city export"},
            {"rebuild", null, "100"},
            {"cmd", null, "20", "execute if block {guild} minecraft:gold_block run say city_edit_kept"},
            {"cmd", null, "20", "setblock {guild} minecraft:air"},
            {"cmd", null, "60", "amemaru admin city export"},
            {"rebuild", null, "600"},
            {"night", null, "60"},
            {"city_top_n_night", "top_n", "200"}, {"city_top_s_night", "top_s", "200"}, {"city_plaza_night", "plaza", "100"},
            {"city_market_night", "market", "100"}, {"city_church_night", "church", "100"}, {"city_tower_night", "tower", "100"},
            {"city_houses_night", "houses", "140"}, {"city_gate_south_night", "gate_south", "140"},
            {"grown", null, "600"},
            {"city_grown_top_n", "top_n", "200"}, {"city_grown_top_s", "top_s", "200"},
            // 北から東・南・西へ回る（遠くへ移るほど長めに待つ）
            {"city_grown_monument", "monument", "200"}, {"city_grown_forge", "forge", "200"},
            {"city_grown_highlow", "highlow", "200"}, {"city_grown_new_machines", "new_machines", "100"},
            {"city_grown_restaurant", "restaurant", "140"}, {"city_grown_stalls", "stalls", "140"},
            {"city_grown_frozen_pond", "frozen_pond", "140"}, {"city_grown_lake", "lake", "140"},
            // Phase 4：パーティのHUDと画面（見本の様子）、起こす手がかり（見本：名前の付いた防具立てをダウンに見せる）、
            // ダウン（本当にダウンにする）・教会へ戻る（育ったあとの街の教会の呼び戻しの円）
            {"hud", null, "5", "on"},
            {"cmd", null, "20", "gamemode adventure @p"},
            {"cmd", null, "60", "amemaru admin city tp plaza @p"},
            {"party_preview", null, "10"},
            {"snap", null, "20", "phase4_party_hud"},
            {"screen", null, "20", "party"},
            {"snap", null, "10", "phase4_party_screen"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "20", "execute at @p run summon minecraft:armor_stand ~0.8 ~ ~-1.6 {CustomName:'\"Ren\"',NoGravity:1b,ShowArms:1b}"},
            {"fake_down_near", null, "10"},
            {"snap", null, "10", "phase4_revive_hint"},
            {"fake_reviving", null, "5"},
            {"snap", null, "5", "phase4_reviving"},
            {"fake_clear", null, "5"},
            {"cmd", null, "10", "kill @e[type=minecraft:armor_stand,name=Ren]"},
            {"cmd", null, "40", "amemaru admin down @p"},
            {"snap", null, "10", "phase4_down"},
            {"view", null, "10", "third"},
            {"snap", null, "10", "phase4_down_third"},
            {"view", null, "5", "first"},
            {"cmd", null, "30", "amemaru admin down @p church"},
            {"snap_keep", null, "5", "phase4_church"},
            {"party_clear", null, "5"},
            {"cmd", null, "10", "effect clear @p"},
            // ---- Phase 5：街のNPC・オープニング（その人の画面だけで流れる）・会話と名簿・職業の画面・進行の知らせ・塔の門・
            // 1階（入口・石橋・石柱・封印・石板）・ボス（戦い・予兆・初撃破）・出口の円・記憶の再生・1階を上から
            // keep_hold：ここから終わりまで、画面が閉じたら何も描かない画面を開き直す（オープニングの場面は開いている画面を閉じ、
            // 会話の画面も閉じると何もない画面になる。何もない画面になると、自動テストが写真の途中で始まり、終わるとゲームが閉じる）
            {"keep_hold", null, "5"},
            {"hud", null, "5", "on"},
            {"cmd", null, "10", "gamemode creative @p"},
            // 11月24日：ボスの「みんなで受ける一撃」は、ひとりで受けると倒れる。CIはひとりなので、印と演出だけにする
            {"cmd", null, "5", "amemaru admin boss share safe"},
            // 11月28日：参加者全員を狙う技（一斉の印・大技）は、ボスが自分では出さない（ほかの技の写真に印が写らないように）。出させて撮る
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"p5_build_floor", null, "20"},
            {"await_floor", null, "0"},
            {"cmd", null, "80", "tp @p {at:21.5,3,-78.5} -90 6"},
            {"snap", null, "40", "phase5_npc_guild"},
            // 12月6日：バルドは、転移の円の台に上がる段の前の東（4.5, −161.5）に、入口の方を向いて立つ。正面から
            {"cmd", null, "80", "tp @p {at:4.5,4,-158.5} 180 4"},
            {"snap", null, "40", "phase5_npc_bard"},
            // 11月22日：立体のモデルになったNPC（教会のセレナ・武器工房のドラン）
            {"cmd", null, "80", "tp @p {at:-95.0,4,0.5} 90 4"},
            {"snap", null, "40", "phase5_npc_serena"},
            {"cmd", null, "80", "tp @p {at:88.5,2,-12.5} 180 6"},
            {"snap", null, "40", "phase5_npc_doran"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "1", "amemaru admin story opening start @p"},
            // 準備を待っている間（真っ暗に「……」）。まわりが届いてから30 tick 待って始まるので、その間に撮る
            {"await_pending", null, "0"},
            {"snap", null, "2", "phase5_opening_wait"},
            {"await_scene", null, "0"},
            // 声の字幕が出てから撮る（字幕は時計の時間で消える。CIの描画が遅いと、tick で数えた待ちの間に消えていた）
            {"await_text", null, "0"},
            {"snap", null, "10", "phase5_opening_voice"},
            // 字幕のあと暗転が明けて大結晶を見上げ（場面の190〜250 tick）、リリアが駆け寄る（250〜）
            {"snap", null, "195", "phase5_opening_awake"},
            {"snap", null, "50", "phase5_opening_lilia"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase5_dialogue"},
            {"dialogue_end", null, "10"},
            {"snap", null, "10", "phase5_dialogue_choices"},
            {"dialogue_choose", null, "20", "0"},
            {"dialogue_end", null, "10"},
            {"snap", null, "10", "phase5_dialogue_roster"},
            {"dialogue_finish", null, "30"},
            {"snap", null, "20", "phase5_job_screen"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "40", "amemaru admin floor unlock 2 in 30"},
            {"snap", null, "10", "phase5_announce"},
            // 転移の台の上の段（円の真ん中から3ブロック。円は半径2.6）から、円と奥の門を見下ろす
            {"cmd", null, "80", "tp @p {at:0.5,7,-164.5} 180 20"},
            {"snap", null, "30", "phase5_tower_gate"},
            {"cmd", null, "10", "tp @p {at:0.5,7,-167.5} 180 12"},
            {"await_screen", null, "0", "floor_select"},
            {"snap", null, "20", "phase5_floor_select"},
            {"floor_select", null, "40", "1"},
            {"snap", null, "10", "phase5_floor1_arrival"},
            {"snap", null, "130", "phase5_floor1_entrance"},
            {"cmd", null, "100", "execute in amemaru:tower run tp @p {f1:184.5,24,252.5} 165 18"},
            {"snap", null, "40", "phase5_floor1_bridge"},
            // 11月22日に濃くした1階：西の丘（崖と巻き道と洞）・群れの長・石柱の課題・北西の林・東の遺跡（仕掛け石と門）・古代の宝箱
            {"cmd", null, "80", "execute in amemaru:tower run tp @p {f1:112.5,15,262.5} 124 -8"},
            {"snap", null, "60", "phase5_floor1_hill"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f1:42.5,20,239.5} 150 0"},
            {"snap", null, "40", "phase5_floor1_hill_path"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f1:80.5,14,232.5} 102 6"},
            {"snap", null, "40", "phase5_floor1_cave"},
            // 台地に上がると、群れの長が出る（人が40ブロックの中に来たら。1秒ごとに見る）。石柱の陰にならない東から、出る所を見る
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f1:66.5,28,222.5} 101 6"},
            {"snap", null, "70", "phase5_guardian"},
            {"cmd", null, "10", "amemaru admin floor tp 1 pillar1 @p"},
            {"p5_pillar_try", null, "20", "0"},
            {"snap", null, "10", "phase5_pillar_hint"},
            {"cmd", null, "10", "execute in amemaru:tower run kill @e[type=amemaru:tsunomofu,distance=..80]"},
            {"cmd", null, "40", "amemaru admin floor tp 1 pillar1 @p"},
            {"p5_pillar", null, "20", "0"},
            {"snap", null, "10", "phase5_pillar_text"},
            {"snap", null, "70", "phase5_pillar_lit"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f1:112.5,17,104.5} 90 4"},
            {"snap", null, "50", "phase5_floor1_woods"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f1:292.5,10,195.5} -90 -6"},
            {"snap", null, "50", "phase5_floor1_ruins"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f1:297.5,10,179.5} 153 28"},
            {"p5_switch", null, "15", "0"},
            {"snap", null, "5", "phase5_ruins_switch"},
            {"p5_switch", null, "10", "1"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:306.5,10,195.5} -90 2"},
            {"snap", null, "30", "phase5_ruins_gate_open"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f1:336.5,10,202.5} -90 32"},
            {"p5_chest", null, "20", "2"},
            {"snap", null, "10", "phase5_chest_open"},
            {"cmd", null, "80", "amemaru admin floor tp 1 boss @p"},
            {"snap", null, "40", "phase5_boss_gate_sealed"},
            {"cmd", null, "10", "amemaru admin pillars complete 1 @p"},
            {"snap", null, "40", "phase5_boss_gate_open"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f1:192.5,15,107.5} 180 8"},
            {"snap", null, "40", "phase5_tablet"},
            // 11月30日（1階の道中）：道標のたき火（休み処。左下に「ひと息ついた」）と、道標の石板・二（近づくと読める）。
            // 石板の字は8秒ほど残るので、消えてから次を撮る（前は次の写真の真ん中に重なっていた）
            {"cmd", null, "170", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f1:186.5,15,100.5} 135 12"},
            {"snap", null, "10", "p8r_f1_rest"},
            {"cmd", null, "45", "execute in amemaru:tower run tp @p {f1:201.5,15,99.5} 180 8"},
            {"snap", null, "0", "p8r_f1_tablet2"},
            {"cmd", null, "165", "amemaru admin debug vitals @a 100 100"},
            // 石くれの切り通し（崖沿いの近道）：西の口の看板と骨・切り通しの中・口の草むらに身をひそめる（左下に「草むらに…」）
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "25", "execute in amemaru:tower run tp @p {f1:211.5,12,177.5} -75 6"},
            {"snap", null, "10", "p8r_f1_cut_mouth"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f1:230.5,11,183.5} -80 2"},
            {"snap", null, "10", "p8r_f1_cut"},
            {"cmd", null, "25", "execute in amemaru:tower run tp @p {f1:216.5,12,174.5} -80 4"},
            {"snap", null, "10", "p8r_f1_grass"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // 光る苔の洞の奥の「古い祈り場」（つるの向こう。入ると祈り手の覚え書きが読める）
            {"cmd", null, "45", "execute in amemaru:tower run tp @p {f1:60.5,14,224.5} 135 10"},
            {"snap", null, "0", "p8r_f1_prayer"},
            {"cmd", null, "215", "amemaru admin debug vitals @a 100 100"},
            // 西の丘の台地：群れの長の角の構え（崩せる構え。高い鈴の音・光る角・前に帯）と、台地の立石。群れの長を出る所に出し
            // （湧くのを待たない。前は近くにいなくて構えなかった）、台地の東の立石の上から見下ろす（背の高い草に帯が隠れないように）
            // （CI のコマンドはサーバーから送るので、構えさせるコマンドは自分の所から：execute as @p at @p）
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f1:66.5,31.1,213.5} 55 18"},
            {"cmd", null, "4", "execute in amemaru:tower positioned {f1:56.5,28,220.5} run amemaru admin enemy spawn amemaru:tsunomofu_alpha"},
            {"cmd", null, "8", "execute as @p at @p run amemaru admin route 1 stance"},
            {"snap", null, "0", "p8r_f1_alpha_stance"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // できごと：はぐれたツノモフの子（ツノモフの柵のそば）・光を帯びた狼（柵のそばの野）
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:190.5,12,261.5} -90 10"},
            {"cmd", null, "20", "execute in amemaru:tower positioned {f1:194.5,13,261.5} run amemaru admin route 1 summon lost_kid"},
            {"snap", null, "0", "p8r_f1_kid"},
            // 光を帯びた狼は、柵のそばの開けた野で（林の口では木の葉に隠れて写らなかった。出るとすぐ巣の方へ走りだす）。
            // 野の背の高い草に隠れないよう、出したすぐあとに少し高い所から見下ろして撮る（落ちきる前に撮る）
            {"cmd", null, "2", "execute in amemaru:tower positioned {f1:196.5,12,268.5} run amemaru admin route 1 summon glow_wolf"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f1:191.5,17,263.5} -45 40"},
            {"snap", null, "0", "p8r_f1_wolf"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // 11月25日：部屋に入ると戦いが始まる → はじまり（上下の黒い帯と、ボスの名前・階の名前）が出たら撮る
            // （cmd の数は、コマンドのあとに待つ tick）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,15,68.5} 180 4"},
            {"await_intro", null, "0", "phase8_boss_intro"},
            {"p8_bossfx", null, "0", "f1"},
            {"snap", null, "60", "phase5_boss_fight"},
            // 11月30日：戦いが始まると、広間に苔むした立石（ひとりなら4本）が立つ。門の上の回廊の屋根の内の縁（戦いの場の中）から見下ろす
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,25,83.5} 180 25"},
            {"snap", null, "20", "p8i_f1_stones"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,15,68.5} 180 4"},
            // 11月22日：技ごとの当たる所。ボスを出る所（{f1:192.5,15,51.5}。南を向く）に戻し、決まった所に立って、管理者のコマンドで
            // 技を出させ、打つ前に撮る（技は見ている人の方を向いて出る）。跳んでいる途中のボスは戻しても跳び続けるので、先に踏みつけを
            // 出させて（その場で1.2秒ためる）止めてから戻す。踏みつけは、次の技を出させると取り消される。間でHPを戻す。
            // 突進の通り道の線（14南。前は自然に出た最初の予兆を撮っていたが、大跳躍のときは円が足もとに出て写らない）
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,15,65.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 1 charge"},
            {"await_mark", null, "2", "phase5_boss_telegraph"},
            // 薙ぎ払いの扇（5南。届く長さ5.5）
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,15,56.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 1 sweep"},
            {"await_mark", null, "5", "phase5_boss_sweep"},
            // 角の突き上げの帯（9南。帯は長さ7）
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,15,60.5} 180 14"},
            // 突き上げの予兆は0.6秒。CIの機械では1行に1秒ほどかかることがあるので、帯が見えたらすぐ撮る
            {"cmd", null, "0", "amemaru admin boss skill 1 upthrust"},
            {"await_mark", null, "2", "phase5_boss_upthrust"},
            // 後ろ蹴りの後ろの扇（ボスの後ろ＝4北に立ち、南のボスを見る）
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,15,47.5} 0 22"},
            // 後ろ蹴りの予兆は0.7秒。扇が見えたらすぐ撮る
            {"cmd", null, "0", "amemaru admin boss skill 1 kick"},
            {"await_mark", null, "5", "phase5_boss_kick"},
            // 大跳躍の降りる円（12南。円は立っている所に出るので、下を向いて前の半分とボスを写す）
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,15,63.5} 180 40"},
            {"cmd", null, "12", "amemaru admin boss skill 1 leap"},
            {"snap", null, "0", "phase5_boss_leap"},
            // 根の牙の足もとの円（10南。降りてくるのを待ってから。真下に近い向きで円を写す）
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,15,61.5} 180 55"},
            {"cmd", null, "10", "amemaru admin boss skill 1 roots"},
            {"snap", null, "0", "phase5_boss_roots"},
            // 11月30日：角の構え（崩せる構え。角が光り、前に帯。HPの帯の下に「崩せる構え」）。11月28日の一斉の印は根の牙にまとめた
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:186.5,15,62.5} 210 18"},
            {"cmd", null, "0", "amemaru admin boss skill 1 horn_stance"},
            // 角の構えの帯は、線の予兆（2）
            {"await_mark", null, "2", "p8i_f1_horn_stance"},
            // 構えを、よろめきで崩す（盾撃・掌打と同じ「よろめき」）→ 主がよろめく（「構えを崩した！」）
            {"cmd", null, "2", "effect give @e[type=amemaru:veldhorn] amemaru:stagger 2 0 true"},
            {"snap", null, "12", "p8i_f1_stance_broken"},
            // 群れ走り（大技をボスの形に。広間を横切る群れの帯。離れて高い所から写す）
            {"cmd", null, "70", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,25,83.5} 180 28"},
            {"cmd", null, "0", "amemaru admin boss skill 1 stampede"},
            {"await_ground", null, "25", "p8i_f1_stampede"},
            {"cmd", null, "70", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,15,66.5} 180 12"},
            // 11月25日：固有のギミック「大地の咆哮」（角を突き立てた構え・部屋じゅうの赤い円・止めるまでの残り）。
            // みんなで受ける一撃（11月24日）は、レイドのボスだけになった
            {"cmd", null, "50", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:192.5,15,63.5} 180 25"},
            {"cmd", null, "0", "amemaru admin boss skill 1 earth_roar"},
            {"snap", null, "40", "phase8_f1_boss_earth_roar"},
            // 11月25日：ギミックの残り3秒を切ると、画面のふちが濃く脈打つ（時を刻む音）
            {"snap", null, "105", "phase8_boss_danger"},
            {"cmd", null, "95", "amemaru admin debug vitals @a 100 100"},
            // 11月25日：段階が変わる（HP45%：ボスから光の波と柱・白い光・「第2段階」）と、追いこんだ（HP25%：字と赤い気配）
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,15,66.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss hp 1 45"},
            {"await_banner", null, "0", "phase8_boss_phase"},
            // （cmd の数は、コマンドのあとに待つ tick。段階の字が消えるのを待ってから、追いこむ）
            {"cmd", null, "70", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss hp 1 25"},
            {"await_banner", null, "0", "phase8_boss_intense"},
            {"p8_bossfx", null, "0", "f1_intense"},
            // 追いこんだあとの曲（1.04倍の速さ）を、CIの録音で確かめる間（tools/ci/boss_audio.py は合図の5.5秒あとから6秒を聞く）。
            // ほかの音（心臓の音・倒した音）を入れずに13秒待つ。待つ間に倒れないよう、HPをもとに戻し続ける
            {"cmd", null, "65", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "65", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "65", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "65", "amemaru admin debug vitals @a 100 100"},
            // 自分のHPが少ない（心臓の音と、画面のふちの赤い脈。HPが一気に減ったので、揺れと赤い光も）
            {"cmd", null, "20", "amemaru admin debug vitals @a 20 100"},
            {"snap", null, "12", "phase8_boss_low_hp"},
            {"cmd", null, "20", "amemaru admin debug vitals @a 100 100"},
            // 11月30日：鈴つきの若い長（主への光の糸。HPの帯の下に「毛皮の守り」）と、大地裂き（止めないと広間に光る裂け目）
            {"cmd", null, "2", "amemaru admin boss skill 1 roar"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,25,83.5} 180 25"},
            {"snap", null, "20", "p8i_f1_bellwether"},
            // 大地裂きは広間の北の側で受ける（衝撃で押されても、広間の壁の中にとどまる。屋根の上だと広間の外へ押し出され、戦いが
            // はじめからになっていた）。主は出る所に戻し、南を見る
            {"cmd", null, "2", "amemaru admin boss skill 1 stomp"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f1:186.5,15,40.5} -20 22"},
            {"cmd", null, "2", "amemaru admin boss skill 1 earth_split"},
            {"cmd", null, "65", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "65", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "65", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "65", "amemaru admin debug vitals @a 100 100"},
            // 裂けたあとは、回廊の屋根の内の縁から広間を見下ろす（床の高さからだと、細い光の筋にしか見えなかった。衝撃はもう来ない）
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,25,83.5} 180 30"},
            {"snap", null, "20", "p8i_f1_earth_split"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,15,66.5} 180 12"},
            // 戦っている人のまま（アドベンチャー。クリエイティブにすると戦いから外れる）倒す。
            // 倒してすぐ：ボスの名前の大きな字（下に出口の円の知らせ）。初撃破の場面がHUDを隠す（50 tick 待って白く光り、125〜215 tick に
            // 「始まりの草原　踏破」、215〜295 tick に字幕）。場面が終わると、初撃破の知らせの帯が出る（演出の間に届いた知らせは、演出の後に出す）
            {"cmd", null, "5", "kill @e[type=amemaru:veldhorn]"},
            {"snap_keep", null, "30", "phase5_boss_defeated"},
            {"snap_keep", null, "120", "phase5_boss_title"},
            {"await_idle", null, "0"},
            {"snap_keep", null, "15", "phase5_boss_first_kill"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,15,38.5} 180 10"},
            {"snap", null, "70", "phase5_return_gate"},
            {"p5_replay", null, "20"},
            {"snap", null, "10", "phase5_replay"},
            {"screen", null, "10", "hold"},
            // 11月22日：「目覚め」を見返すと、そのときのリリアの会話が開く（直す前は、ギルドでのあいさつになっていた）
            {"cmd", null, "10", "amemaru admin story replay amemaru:ch1/opening @p"},
            {"await_dialogue", null, "0"},
            {"snap", null, "40", "phase5_replay_opening"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "10", "gamemode spectator @p"},
            // 1階を上から：CIの描く距離は短いので、階の外から全体ではなく、入口の上から北（2本目の小川と石橋・古代の道）と、
            // 東の遺跡の上から（奥の院と庭と回廊）を撮る（11月22日。前の階の外からの写真は、空しか写っていなかった）
            // 11月22日（run 133）：ここでは街（ボスの後に帰った）から塔へ、別の世界をまたいで移る。そのテレポートでは向きが
            // 反映されず、南（階の端の格子）を水平に見ていた。先に塔へ移って世界を読み込ませ、同じ世界の中でもう一度
            // テレポートして向きを決める（同じ世界の中の移動なら向きは反映される。遺跡の上からの写真はそうなっていた）
            {"cmd", null, "100", "execute in amemaru:tower run tp @p {f1:192.5,44,372.5} 180 34"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:192.5,44,372.5} 180 34"},
            {"hud", null, "5", "off"},
            {"snap", null, "200", "phase5_floor1_aerial"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f1:318.5,46,244.5} 180 46"},
            {"snap", null, "160", "phase5_floor1_ruins_aerial"},
            // Phase 6（11月22日）：街へ戻る（世界をまたぐテレポートは向きが反映されないので、同じ世界の中でもう一度）。
            // 雑貨屋（マルタ・ポム）の呼び鈴の前で、店の画面を開き、回復薬（小）を2つ買う
            {"cmd", null, "5", "gamemode adventure @p"},
            {"hud", null, "5", "on"},
            {"cmd", null, "100", "execute in minecraft:overworld run tp @p {at:7.5,2,28.5} -90 12"},
            {"cmd", null, "10", "tp @p {at:7.5,2,28.5} -90 12"},
            {"snap", null, "40", "phase6_general_store"},
            {"cmd", null, "5", "amemaru admin money @p set 5000"},
            {"p6_shop", null, "20"},
            {"snap", null, "20", "phase6_shop"},
            {"p6_shop_buy", null, "20"},
            {"snap", null, "10", "phase6_shop_bought"},
            {"screen", null, "10", "hold"},
            // 11月23日の直し：布と仕立ての机（ほかの店と同じ、1段低い天板と呼び鈴）と、見た目の服の店の画面・薬屋の画面
            {"cmd", null, "40", "tp @p {at:7.5,2,50.5} -90 14"},
            {"snap", null, "40", "fix_cloth_counter"},
            {"p6_shop_at", null, "20", "cloth", "9", "3", "50"},
            {"snap", null, "20", "fix_cloth_shop"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "40", "tp @p {at:-7.5,2,50.5} 90 14"},
            {"p6_shop_at", null, "20", "apothecary", "-9", "3", "50"},
            {"snap", null, "20", "fix_apothecary_shop"},
            {"screen", null, "10", "hold"},
            // フリーマーケット：2日目に開く。市場の手帳を持ち、見本の出品と露店を置いて、取引所を開く
            {"cmd", null, "20", "amemaru admin day set 2"},
            {"cmd", null, "5", "give @p amemaru:market_notebook"},
            {"p6_market_seed", null, "20"},
            {"p6_market", null, "20", "NOTEBOOK"},
            {"snap", null, "30", "phase6_market_browse"},
            {"p6_market_tab", null, "20", "3"},
            {"snap", null, "20", "phase6_market_history"},
            {"screen", null, "10", "hold"},
            {"p6_market", null, "20", "BOOTH"},
            {"p6_market_tab", null, "20", "4"},
            {"snap", null, "20", "phase6_market_stalls"},
            {"screen", null, "10", "hold"},
            {"p6_market", null, "20", "STALL", "2"},
            {"snap", null, "30", "phase6_market_stall_screen"},
            {"screen", null, "10", "hold"},
            // 露店（区画2「蒼の小物屋」）を、通路の上から：屋根の上に店名、台の上に出品した品が浮かぶ
            {"cmd", null, "5", "gamemode spectator @p"},
            {"cmd", null, "60", "tp @p {at:-23.5,5,74.5} 0 18"},
            {"snap", null, "40", "phase6_stall"},
            // 閉じた南門と東門（城壁の内から）。11月22日に決定
            {"cmd", null, "60", "tp @p {at:0.5,3,99.5} 0 4"},
            {"snap", null, "60", "phase6_south_gate"},
            {"cmd", null, "60", "tp @p {at:99.5,3,0.5} -90 4"},
            {"snap", null, "60", "phase6_east_gate"},
            // 塔前広場と塔の入口のまわりの塀（上から）。11月22日に決定
            {"hud", null, "5", "off"},
            {"cmd", null, "80", "tp @p {at:44.5,46,-104.5} 140 38"},
            {"snap", null, "120", "phase6_tower_walls"},
            // Phase 6 その2（11月22日）：4つの職業。広場で、訓練人形に向けてスキルを使い、HUD（ゲージ）とスキルツリーを撮る
            {"cmd", null, "5", "gamemode creative @p"},
            {"hud", null, "5", "on"},
            {"cmd", null, "80", "amemaru admin city tp plaza @p"},
            {"cmd", null, "5", "kill @e[type=amemaru:training_dummy]"},
            {"cmd", null, "20", "execute as @p at @p run amemaru admin dummy 20"},
            // ヒーラー：癒しの鈴（自分を癒す）と、加護の灯
            {"cmd", null, "5", "amemaru admin job set @a amemaru:healer"},
            {"cmd", null, "5", "item replace entity @a weapon.mainhand with amemaru:apprentice_bell_staff"},
            {"cmd", null, "5", "item replace entity @a weapon.offhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin skill learn @a amemaru:healer/blessing_light 1"},
            {"cmd", null, "5", "amemaru admin skill learn @a amemaru:healer/healing_rain 1"},
            {"view", null, "5", "third"},
            {"p6_use", null, "6", "0"},
            {"p6_use", null, "6", "2"},
            {"snap", null, "6", "phase6_healer_skills"},
            {"p6_tree", null, "10", "healer/great_call"},
            {"snap", null, "10", "phase6_healer_tree"},
            {"screen", null, "5", "hold"},
            {"p6_jobs", null, "20"},
            {"snap", null, "10", "phase6_job_select"},
            {"screen", null, "5", "hold"},
            // アーチャー：弓で射る・三連矢（集中のゲージ）
            {"cmd", null, "5", "amemaru admin job set @a amemaru:archer"},
            {"cmd", null, "5", "item replace entity @a weapon.mainhand with amemaru:apprentice_bow"},
            {"cmd", null, "5", "amemaru admin skill learn @a amemaru:archer/triple_shot 1"},
            {"cmd", null, "5", "amemaru admin skill gauge @a 60"},
            {"p6_shoot", null, "3"},
            {"p6_use", null, "4", "2"},
            {"snap", null, "4", "phase6_archer_skills"},
            {"p6_tree", null, "10", "archer/shooting_star"},
            {"snap", null, "10", "phase6_archer_tree"},
            {"screen", null, "5", "hold"},
            // ローグ：乱れ刃と煙玉（気配のゲージは粒で）
            {"cmd", null, "5", "amemaru admin job set @a amemaru:rogue"},
            {"cmd", null, "5", "item replace entity @a weapon.mainhand with amemaru:apprentice_daggers"},
            {"cmd", null, "5", "amemaru admin skill learn @a amemaru:rogue/smoke_bomb 1"},
            {"cmd", null, "5", "amemaru admin skill gauge @a 3"},
            {"p6_use", null, "6", "0"},
            {"p6_use", null, "8", "2"},
            {"snap", null, "6", "phase6_rogue_skills"},
            {"p6_tree", null, "10", "rogue/thousand_blades"},
            {"snap", null, "10", "phase6_rogue_tree"},
            {"screen", null, "5", "hold"},
            // モンク：連打→掌打で、連撃2（HUD の「連撃」と拳の印2つ・次で締めの光る印・残り時間の帯、枠の拳の札。12月12日）
            {"cmd", null, "5", "amemaru admin job set @a amemaru:monk"},
            {"cmd", null, "5", "item replace entity @a weapon.mainhand with amemaru:apprentice_gauntlets"},
            {"cmd", null, "5", "amemaru admin skill gauge @a 40"},
            {"p6_use", null, "6", "0"},
            {"p6_use", null, "4", "1"},
            {"snap", null, "4", "phase6_monk_combo"},
            {"p6_tree", null, "10", "monk/hundred_bond"},
            {"snap", null, "10", "phase6_monk_tree"},
            // 12月12日：拳のマークの技（節の右上の札と、説明の「拳のマーク」の行）
            {"p6_tree", null, "10", "monk/hakkei"},
            {"snap", null, "10", "monk_fist_tree"},
            {"screen", null, "5", "hold"},
            // 古代石シリーズ（軽装）を着て、正面から
            {"cmd", null, "5", "item replace entity @a armor.head with amemaru:ancient_stone_circlet"},
            {"cmd", null, "5", "item replace entity @a armor.chest with amemaru:ancient_stone_jerkin"},
            {"cmd", null, "5", "item replace entity @a armor.legs with amemaru:ancient_stone_breeches"},
            {"cmd", null, "5", "item replace entity @a armor.feet with amemaru:ancient_stone_shoes"},
            // 正面のカメラと自分の間に的が入らないよう、先に的を片づける
            {"cmd", null, "5", "kill @e[type=amemaru:training_dummy]"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase6_light_armor"},
            {"view", null, "5", "first"},
            // 11月23日：籠手は両手にはめる・双短剣は両手に持つ（一人称と正面）。弓は弦が自分の側（一人称と正面）
            {"snap", null, "10", "phase6_monk_first"},
            {"cmd", null, "5", "item replace entity @a weapon.mainhand with amemaru:apprentice_daggers"},
            {"snap", null, "15", "phase6_rogue_first"},
            {"p6_front", null, "10"},
            {"snap", null, "15", "phase6_rogue_front"},
            {"cmd", null, "5", "item replace entity @a weapon.mainhand with amemaru:apprentice_bow"},
            {"snap", null, "15", "phase6_archer_front"},
            {"view", null, "5", "first"},
            {"snap", null, "15", "phase6_archer_first"},
            // Phase 6 その3（11月22日）：ギルド。4日目にして（ノアが話す・エルネストがいる）、NPCを置き直す
            {"cmd", null, "10", "amemaru admin day set 4"},
            // Phase 8 その2：エルネストは3階の記録を持ち帰ると来る（ここでは、来たことにする）
            {"cmd", null, "5", "amemaru admin flag add amemaru:story/ernesto_arrived"},
            {"cmd", null, "20", "amemaru admin npc place"},
            // ノア：塔前広場の石柱の陰（2日目から。4日目から話す）
            {"cmd", null, "80", "tp @p {at:16.5,3,-133.5} 180 8"},
            {"snap", null, "40", "phase6g_npc_noa"},
            {"p6g_talk", null, "10", "noa"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase6g_noa_dialogue"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            // エルネスト：ギルドの2階の資料室（3階の記録を持ち帰ると来る）。初めて会うと、記録帳を渡す
            {"cmd", null, "80", "tp @p {at:30.5,10,-66.5} -90 8"},
            {"snap", null, "40", "phase6g_npc_ernesto"},
            {"p6g_talk", null, "10", "ernesto"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase6g_ernesto_dialogue"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            // 記録帳：1階の石板（解読済み）と2階の日誌（未解読）
            {"cmd", null, "5", "amemaru admin record find @p amemaru:f01_waystone"},
            {"cmd", null, "5", "amemaru admin record decipher @p"},
            {"cmd", null, "5", "amemaru admin record find @p amemaru:f02_forester"},
            {"p6g_book", null, "20"},
            {"snap", null, "20", "phase6g_record_book"},
            {"p6g_book_read", null, "10", "amemaru:f01_waystone"},
            {"snap", null, "10", "phase6g_record_read"},
            {"screen", null, "10", "hold"},
            // 称号：いくつか与えて（知らせの札）、限定称号を表示する。称号の一覧
            {"cmd", null, "5", "amemaru admin title grant @p amemaru:hunter_1"},
            {"cmd", null, "5", "amemaru admin title grant @p amemaru:trader_3"},
            {"cmd", null, "5", "amemaru admin title grant @p amemaru:first_step"},
            // 右上の札（称号の知らせ）を消さずに撮る
            {"snap_keep", null, "20", "phase6g_title_toast"},
            {"cmd", null, "5", "amemaru admin title show @p amemaru:first_step"},
            {"p6g_titles", null, "20"},
            {"snap", null, "20", "phase6g_titles"},
            {"screen", null, "10", "hold"},
            // ギルドの窓口（1階の受付の前）：クエスト・パーティ募集・冒険日誌・縁
            {"cmd", null, "80", "tp @p {at:21.5,3,-78.5} -90 6"},
            {"cmd", null, "5", "amemaru admin quest start @p amemaru:guild_first_floor"},
            {"cmd", null, "5", "amemaru admin bond set @p amemaru:lilia 90"},
            {"cmd", null, "5", "amemaru admin bond set @p amemaru:ernesto 35"},
            {"cmd", null, "5", "amemaru admin quest open @p quests"},
            {"snap", null, "20", "phase6g_guild_quests"},
            {"p6g_tab", null, "10", "party"},
            {"snap", null, "10", "phase6g_guild_party"},
            {"p6g_tab", null, "10", "chronicle"},
            {"snap", null, "10", "phase6g_guild_chronicle"},
            {"p6g_tab", null, "10", "bonds"},
            {"snap", null, "10", "phase6g_guild_bonds"},
            {"screen", null, "10", "hold"},
            // 受けているクエストの一覧（右上）と、露店の区画の寄付の画面
            {"snap", null, "20", "phase6g_quest_tracker"},
            {"p6g_donation", null, "20"},
            {"snap", null, "10", "phase6g_donation"},
            {"screen", null, "10", "hold"},
            // Phase 6 その4（11月23日）：厳選と決闘。装飾工房のカウンターの作業台で、品質82%・サブ4つの闘環を厳選する。装飾師（熟練度5）
            {"cmd", null, "80", "tp @p {at:27.5,2,-11.5} 180 35"},
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "amemaru admin production set @p accessory 5"},
            {"cmd", null, "5", "amemaru admin accessory give @p amemaru:moss_iron_battle_ring 4 82"},
            {"cmd", null, "5", "give @p amemaru:echo_fragment 40"},
            {"cmd", null, "5", "give @p amemaru:wavering_crystal 4"},
            {"cmd", null, "5", "give @p amemaru:binding_thread 8"},
            {"cmd", null, "5", "give @p amemaru:polishing_powder 30"},
            {"cmd", null, "5", "amemaru admin money @p set 60000"},
            {"p6r_bench", null, "10"},
            // 11月23日：作業台の新しい見た目（カウンターの上の台を、上から）
            {"snap", null, "20", "phase6r_bench"},
            {"screen", null, "5", "hold"},
            {"p6r_open", null, "15"},
            // 11月23日：作るタブ（作る品の一覧・台・説明の文が重ならない）。台に置く前に撮る
            {"p6r_tab", null, "10", "0"},
            {"snap", null, "15", "phase6r_craft"},
            {"p6r_place", null, "10"},
            {"p6r_tab", null, "15", "1"},
            {"snap", null, "15", "phase6r_refine"},
            {"p6r_lock", null, "10", "0"},
            {"p6r_reroll", null, "10", "values"},
            {"snap", null, "8", "phase6r_refine_locked"},
            {"p6r_tab", null, "10", "2"},
            {"snap", null, "10", "phase6r_enhance"},
            {"p6r_tab", null, "10", "3"},
            {"p6r_confirm", null, "5"},
            {"snap", null, "5", "phase6r_dismantle"},
            {"p6r_tab", null, "10", "4"},
            {"snap", null, "10", "phase6r_commission_tab"},
            {"p6r_commission", null, "20"},
            {"p6r_ctab", null, "20", "create"},
            {"snap", null, "20", "phase6r_commission_create"},
            {"p6r_create", null, "20"},
            {"p6r_ctab", null, "20", "mine"},
            {"snap", null, "10", "phase6r_commission_mine"},
            {"screen", null, "10", "hold"},
            // 決闘：決闘の画面と、決闘場（観客席から・上から）
            {"p6r_duel", null, "20"},
            {"snap", null, "10", "phase6r_duel_screen"},
            {"screen", null, "10", "hold"},
            // 決闘場へ行くコマンドは、プレイヤーとして打つ（サーバーとして打つと「プレイヤーが要る」で止まる）。別の世界をまたぐ
            // テレポートでは向きが反映されないので、塔の空間に移ってから、もう一度同じ所へ移る
            {"cmd", null, "80", "execute as @p at @p run amemaru admin duel arena 0"},
            {"cmd", null, "40", "execute as @p at @p run amemaru admin duel arena 0"},
            {"snap", null, "40", "phase6r_arena"},
            {"cmd", null, "60", "execute as @p at @p run amemaru admin duel arena 0 above"},
            {"snap", null, "40", "phase6r_arena_above"},
            // Phase 7 その1（11月23日）：コネクション量と大結晶の輝き。中央広場の大結晶の台の西、「記憶の石」の前で
            // （決闘場から、別の世界をまたいで戻る。向きは同じ世界の中でもう一度テレポートして決める）
            {"cmd", null, "5", "gamemode creative @p"},
            {"hud", null, "5", "on"},
            {"cmd", null, "5", "amemaru admin connection reset"},
            {"cmd", null, "100", "execute in minecraft:overworld run tp @p {at:-11.5,1,0.5} -90 -6"},
            {"cmd", null, "10", "tp @p {at:-11.5,1,0.5} -90 -6"},
            // 今日のCPの見本（いくつかの行動をしたことにする）と、サーバー全体の累計
            {"cmd", null, "5", "amemaru admin connection award @p amemaru:story_quest 2"},
            {"cmd", null, "5", "amemaru admin connection award @p amemaru:link_combo 12"},
            {"cmd", null, "5", "amemaru admin connection award @p amemaru:npc_request 3"},
            {"cmd", null, "5", "amemaru admin connection award @p amemaru:market_trade 1"},
            {"cmd", null, "5", "amemaru admin connection add 1200"},
            {"snap", null, "30", "phase7_memory_stone"},
            {"p7_stone", null, "20"},
            {"snap", null, "20", "phase7_glow_mine"},
            {"p7_glow_tab", null, "10", "everyone"},
            {"snap", null, "10", "phase7_glow_everyone"},
            {"screen", null, "10", "hold"},
            // 段階が上がる：大結晶の一言（画面の真ん中）と、新しい効果の知らせ
            {"cmd", null, "5", "amemaru admin connection stage 3"},
            {"snap_keep", null, "30", "phase7_stage_up"},
            {"p7_glow", null, "60"},
            {"snap", null, "20", "phase7_glow_stage3"},
            {"screen", null, "10", "hold"},
            // 夜の大結晶（段階に合わせた光の粒）と、段階2から塔前広場のふちに立つ光の幕（結界が広がった）
            {"cmd", null, "5", "time set 18000"},
            {"cmd", null, "5", "gamemode spectator @p"},
            {"hud", null, "5", "off"},
            // 中央広場の中（半径22.5）の西南西から、大結晶を見上げる
            {"cmd", null, "40", "tp @p {at:-16.5,3,7.5} -114 -28"},
            {"snap", null, "80", "phase7_crystal_glow"},
            // 北門の内の空から、北の塔前広場を見下ろす（城壁と門の塔より高く）
            {"cmd", null, "60", "tp @p {at:0.5,30,-96.5} 180 40"},
            {"snap", null, "100", "phase7_plaza_barrier"},
            {"cmd", null, "5", "time set noon"},
            // 縁帳から結び札を贈る（見本の縁を3人。いない人へは、次に入ったときに届く）
            {"cmd", null, "5", "gamemode creative @p"},
            {"hud", null, "5", "on"},
            {"cmd", null, "5", "amemaru admin connection sample @p Ren"},
            {"cmd", null, "5", "amemaru admin connection sample @p Mio"},
            {"cmd", null, "5", "amemaru admin connection sample @p Kaito"},
            {"p7_book", null, "20"},
            {"snap", null, "20", "phase7_book_thanks"},
            {"p7_thanks", null, "30", "0"},
            {"snap", null, "20", "phase7_book_thanked"},
            {"screen", null, "10", "hold"},
            // 11月23日：3つの作業台の新しい見た目（空に置いて、斜め上から）と、ホットバーの作業台
            {"cmd", null, "5", "execute positioned {origin} run fill ~-4 ~60 ~36 ~4 ~60 ~44 minecraft:smooth_stone"},
            {"cmd", null, "5", "execute positioned {origin} run setblock ~-2 ~61 ~40 amemaru:weapon_workbench[facing=south]"},
            {"cmd", null, "5", "execute positioned {origin} run setblock ~0 ~61 ~40 amemaru:armor_workbench[facing=south]"},
            {"cmd", null, "5", "execute positioned {origin} run setblock ~2 ~61 ~40 amemaru:accessory_workbench[facing=south]"},
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "item replace entity @p hotbar.0 with amemaru:weapon_workbench"},
            {"cmd", null, "5", "item replace entity @p hotbar.1 with amemaru:armor_workbench"},
            {"cmd", null, "5", "item replace entity @p hotbar.2 with amemaru:accessory_workbench"},
            {"cmd", null, "40", "tp @p {at:0.5,61,44.5} 180 22"},
            {"snap", null, "40", "phase7_workbenches"},
            // Phase 7 その2（11月23日）：釣り。釣り堀のポッカ爺の釣り具屋（カウンターの前から、東の店の中のポッカ爺を見る）
            {"cmd", null, "20", "amemaru admin npc place"},
            {"cmd", null, "100", "tp @p {at:-68.5,2,40.5} -90 4"},
            {"snap", null, "60", "phase7f_pokka"},
            {"p6g_talk", null, "10", "pokka"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase7f_dialogue"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            // 何匹か釣ったことにして（図鑑・大物・記憶魚）、売る魚も持たせて、釣り具屋の画面のタブを順に
            {"cmd", null, "5", "clear @p"},
            {"cmd", null, "5", "amemaru admin fishing catch @p amemaru:pebble_dace"},
            {"cmd", null, "5", "amemaru admin fishing catch @p amemaru:moss_crucian"},
            {"cmd", null, "5", "amemaru admin fishing catch @p amemaru:silver_stripe"},
            {"cmd", null, "5", "amemaru admin fishing catch @p amemaru:crystal_trout"},
            {"cmd", null, "5", "amemaru admin fishing catch @p amemaru:amber_carp 78.4"},
            {"cmd", null, "5", "amemaru admin fishing catch @p amemaru:memory_dawn"},
            {"cmd", null, "5", "give @p amemaru:fish_pebble_dace 7"},
            {"cmd", null, "5", "give @p amemaru:fish_moss_crucian 4"},
            {"cmd", null, "20", "amemaru admin fishing open @p dex"},
            {"p7f_select", null, "10", "6"},
            {"snap", null, "20", "phase7f_dex"},
            {"p7f_select", null, "5", "9"},
            {"snap", null, "10", "phase7f_dex_memory"},
            {"p7f_tab", null, "10", "sell"},
            {"snap", null, "10", "phase7f_sell"},
            {"p7f_tab", null, "10", "trade"},
            {"snap", null, "10", "phase7f_trade"},
            {"screen", null, "10", "hold"},
            // 糸の張りのミニゲーム（写真のために、張りを帯の真ん中に保つよう自動で巻く）
            {"p7f_auto", null, "5", "on"},
            {"cmd", null, "10", "amemaru admin fishing hook @p amemaru:amber_carp"},
            {"snap_keep", null, "25", "phase7f_minigame"},
            {"snap_keep", null, "90", "phase7f_caught"},
            {"p7f_auto", null, "5", "off"},
            // 釣り大会（会場の釣り堀で。始まるまでの秒は0）
            {"cmd", null, "10", "amemaru admin fishing tournament start 3 0"},
            {"cmd", null, "40", "amemaru admin fishing catch @p amemaru:amber_carp 71.0"},
            {"snap_keep", null, "30", "phase7f_tournament_hud"},
            {"cmd", null, "10", "amemaru admin fishing open @p tournament"},
            {"snap", null, "20", "phase7f_tournament_tab"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "10", "amemaru admin event stop fishing_tournament"},
            {"snap_keep", null, "40", "phase7f_tournament_end"},
            // Phase 7 その3（11月23日）：カジノ。大広間のルーレットの卓の西から、卓と支配人ジゼルを見る（進行日は Phase 6 で 4日目）
            {"cmd", null, "100", "tp @p {at:22.5,3,84.5} -90 10"},
            {"snap", null, "60", "phase7c_hall"},
            // 話せるのは5ブロックまでなので、ジゼルの南（卓の東）へ寄る
            {"cmd", null, "40", "tp @p {at:31.5,3,88.0} 180 5"},
            {"p6g_talk", null, "10", "gisele"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase7c_dialogue"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            // ルーレットの卓を右クリックすると、カジノの画面が開く。チップを持たせて、一点・赤・ダズンに賭けて、17で回す
            {"cmd", null, "5", "amemaru admin casino chips @p 500"},
            {"cmd", null, "40", "tp @p {at:22.5,3,84.5} -90 10"},
            {"p7c_use", null, "30"},
            {"snap", null, "20", "phase7c_roulette"},
            {"p7c_chip", null, "5", "50"},
            {"p7c_bet", null, "10", "number:17"},
            {"p7c_bet", null, "10", "red:0"},
            {"p7c_chip", null, "5", "10"},
            {"p7c_bet", null, "10", "dozen:2"},
            {"snap", null, "20", "phase7c_roulette_bets"},
            {"cmd", null, "5", "amemaru admin casino next roulette 17"},
            {"cmd", null, "5", "amemaru admin casino spin roulette"},
            {"snap_keep", null, "45", "phase7c_roulette_spin"},
            {"snap_keep", null, "100", "phase7c_roulette_result"},
            {"p7c_tab", null, "10", "cashier"},
            {"snap", null, "20", "phase7c_cashier"},
            {"p7c_tab", null, "10", "prizes"},
            {"snap", null, "20", "phase7c_prizes"},
            // ハイ＆ロー（共同事業②の印のあと）：今のカードを6にして、ハイに賭け、次は J
            {"cmd", null, "5", "amemaru admin casino unlock highlow true"},
            {"cmd", null, "20", "amemaru admin casino open @p highlow"},
            {"cmd", null, "20", "amemaru admin casino card highlow_a 6"},
            {"snap", null, "20", "phase7c_highlow"},
            {"p7c_bet", null, "10", "high:0"},
            {"cmd", null, "5", "amemaru admin casino next highlow_a 11"},
            {"cmd", null, "5", "amemaru admin casino spin highlow_a"},
            {"snap_keep", null, "150", "phase7c_highlow_result"},
            // 11月27日：地下遊技場（魚レースはやめた）。ロビー・パチンコ（大当たりを決めておいて、リーチ → 大当たり → 右打ちでラウンド）・
            // スロット（BIG を決めておき、ランプが光った台で7をねらう → BIG）・島のデータの掲示板
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin casino balls @p 5000"},
            {"cmd", null, "5", "amemaru admin casino medals @p 1000"},
            {"cmd", null, "60", "tp @p {at:28.5,-9,76.5} 0 8"},
            {"snap", null, "40", "p8c_parlor_lobby"},
            {"cmd", null, "40", "tp @p {at:15.5,-9,81.5} -90 4"},
            {"snap", null, "20", "p8c_parlor_seat"},
            {"p8c_use", null, "30", "1"},
            {"p8c_shoot", null, "10", "on:left:70"},
            {"snap_keep", null, "60", "p8c_pachinko"},
            {"cmd", null, "5", "amemaru admin casino machine 1 force k10"},
            {"snap_keep", null, "150", "p8c_pachinko_reach"},
            // 11月28日：大当たりの瞬間（光・紙吹雪・光の輪・落ちてきた役物・波打つ「大当たり」）
            {"snap_keep", null, "150", "p8c_pachinko_fanfare"},
            {"snap_keep", null, "38", "p8c_pachinko_jackpot"},
            {"p8c_shoot", null, "10", "on:right:70"},
            {"snap_keep", null, "260", "p8c_pachinko_round"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "30", "tp @p {at:28.5,-9,81.5} -90 4"},
            {"p8c_use", null, "30", "101"},
            {"cmd", null, "5", "amemaru admin casino machine 101 force big"},
            {"p8c_lever", null, "20"},
            {"snap_keep", null, "12", "p8c_slot_spin"},
            {"p8c_aim", null, "12", "0:7"},
            {"p8c_aim", null, "12", "1:7"},
            {"p8c_aim", null, "14", "2:7"},
            // 11月28日：BIG のはじまり（帯の飛びこみと紙吹雪）
            {"snap_keep", null, "1", "p8c_slot_bonus_in"},
            {"snap_keep", null, "43", "p8c_slot_big"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "30", "tp @p {at:17.5,-9,78.5} 0 10"},
            {"p8c_board", null, "30"},
            {"snap", null, "20", "p8c_parlor_data"},
            {"screen", null, "10", "hold"},
            // カジノナイト（催しのコマンド）
            {"screen", null, "10", "hold"},
            {"cmd", null, "10", "amemaru admin event start casino_night 5"},
            {"snap_keep", null, "30", "phase7c_night"},
            {"cmd", null, "10", "amemaru admin event stop casino_night"},
            // Phase 7 その4（11月23日）：寄付と共同事業。中央広場の南東の寄付の台座（進行日は4日目なので、①湖畔の釣り場の受付中）
            {"cmd", null, "5", "amemaru admin money @p set 50000"},
            {"cmd", null, "100", "tp @p {at:12.5,1,12.5} -45 30"},
            {"snap", null, "60", "phase7p_stand"},
            {"p7p_use", null, "30"},
            {"snap", null, "20", "phase7p_screen"},
            {"p7p_donate", null, "20", "1000"},
            {"snap", null, "20", "phase7p_donated"},
            {"screen", null, "10", "hold"},
            // ①が完成して、湖畔の釣り場ができる（管理者が完成にして、すぐ施設を変える。ふつうは完成した次の朝）
            {"cmd", null, "100", "tp @p {at:-99.5,1,88.5} 140 15"},
            {"cmd", null, "40", "amemaru admin project complete amemaru:lakeside"},
            {"cmd", null, "5", "amemaru admin project build amemaru:lakeside"},
            {"snap_keep", null, "50", "phase7p_lakeside"},
            // ②ハイ＆ロー：カジノの南の側廊のカードの卓
            {"cmd", null, "100", "tp @p {at:22.5,3,92.5} 0 20"},
            {"cmd", null, "40", "amemaru admin project build amemaru:highlow"},
            {"snap_keep", null, "50", "phase7p_highlow"},
            {"cmd", null, "20", "amemaru admin project open @p amemaru:highlow"},
            {"snap", null, "20", "phase7p_screen_after"},
            {"screen", null, "10", "hold"},
            // ③料理屋の開店：中央広場の西の角の料理屋が開き、ペトラ・ポムが現れる。魚と野菜でスープを作ってもらう
            {"cmd", null, "100", "tp @p {at:2.5,1,28.5} 90 -5"},
            {"cmd", null, "40", "amemaru admin project build amemaru:restaurant"},
            {"snap_keep", null, "50", "phase7p_restaurant"},
            {"cmd", null, "40", "tp @p {at:-6.5,2,28.5} 90 5"},
            {"p6g_talk", null, "20", "petra"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase7p_petra"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "give @p minecraft:potato 2"},
            {"cmd", null, "5", "give @p minecraft:carrot 2"},
            {"cmd", null, "20", "amemaru admin project restaurant @p"},
            {"snap", null, "20", "phase7p_menu"},
            {"p7p_cook", null, "20", "1"},
            {"snap", null, "20", "phase7p_cooked"},
            {"screen", null, "10", "hold"},
        };
    }

    private static String[][] cityShots2() {
        return new String[][]{
            // ---- Phase 8 その1：2階「忘れられた森」。階を建て、霧の入口・森番の広場・迷いの森（鐘・こだま・結び目の灯）・
            // 2階の敵・胞子の窪地・白い木立（霧の奥の少女）・管の谷・封印の門・森番の古樹（節・技・怯み・暗い森）・古樹の枝杖
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "2"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "100", "amemaru admin floor tp 2 entrance @p"},
            {"cmd", null, "10", "amemaru admin floor tp 2 entrance @p"},
            {"snap", null, "120", "phase8_f2_entrance"},
            {"cmd", null, "60", "amemaru admin floor tp 2 waypoint1 @p"},
            {"snap", null, "80", "phase8_f2_hub"},
            // 2階の敵（広場の石だたみに、動かないように並べる。北に並べて、南から見る）
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:mayoi_bi {f2:208.5,20.5,250.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:juhihei {f2:212.5,19,250.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:pokodake {f2:217.5,19,250.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:hakage_kitsune {f2:221.5,19,250.5} {NoAI:1b,Rotation:[20f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f2:215.5,20,258.5} 180 10"},
            {"snap", null, "40", "phase8_f2_enemies"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:mayoi_bi,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:juhihei,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:pokodake,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:hakage_kitsune,distance=..30]"},
            // 11月30日（ゲーム体験改善の2階の道中）：灯の道と獣道の分かれ目・獣道の濃い霧（灯を持つと晴れる）・灯の道・灯を運ぶ迷い灯
            // （倒すと森番の灯を落とす）・帰り道を忘れた子ギツネ（灯がないと動かない → 灯を持つとついてくる → 森番の小屋の囲いへ）・
            // 灯を盗んだ迷い灯と灯だまり・苔衣の樹皮兵長の背中の光る節・森番のたき火・森番の石板・森番の隠し部屋
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f2:216.5,18,399.5} 165 6"},
            {"snap", null, "40", "phase8_f2_fork"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f2:212.5,19,332.5} 180 2"},
            {"snap_keep", null, "40", "phase8_f2_beast_fog"},
            {"p8_hold", null, "30", "hand_lantern"},
            {"snap", null, "10", "phase8_f2_beast_fog_lit"},
            {"p8_hold", null, "5", "-"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f2:160.5,18,346.5} 185 4"},
            {"snap", null, "40", "phase8_f2_lantern_road"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f2:212.5,19,334.5} 180 2"},
            {"cmd", null, "30", "execute in amemaru:tower positioned {f2:212.5,20.5,329.5} run amemaru admin enemy spawn amemaru:mayoi_bi_carrier"},
            {"snap", null, "10", "phase8_f2_carrier"},
            {"cmd", null, "20", "execute as @p at @p run kill @e[type=amemaru:mayoi_bi,distance=..14]"},
            {"snap", null, "10", "phase8_f2_carrier_drop"},
            {"cmd", null, "5", "execute as @p at @p run kill @e[type=item,distance=..14]"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f2:240.5,19,262.5} 180 14"},
            {"cmd", null, "30", "execute in amemaru:tower positioned {f2:240.5,19,258.5} run amemaru admin route 2 summon lost_kit"},
            {"p8_route", null, "30", "kit_follow"},
            {"snap_keep", null, "10", "phase8_f2_kit_needs_light"},
            {"p8_hold", null, "40", "hand_lantern"},
            {"snap_keep", null, "10", "phase8_f2_kit_follow"},
            {"cmd", null, "80", "execute in amemaru:tower run tp @p {f2:241.5,19,245.5} 0 24"},
            {"snap_keep", null, "40", "phase8_f2_kit_home"},
            {"p8_hold", null, "5", "-"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f2:243.5,19,331.5} -90 12"},
            {"cmd", null, "40", "execute in amemaru:tower positioned {f2:251.5,18,330.5} run amemaru admin route 2 summon light_thief"},
            {"snap_keep", null, "10", "phase8_f2_thief_den"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f2:216.5,19,268.5} 180 14"},
            {"cmd", null, "10", "execute in amemaru:tower positioned {f2:216.5,19,262.5} run amemaru admin enemy spawn amemaru:juhihei_captain"},
            {"cmd", null, "5", "execute as @p at @p run data merge entity @e[type=amemaru:juhihei,limit=1,sort=nearest] {NoAI:1b}"},
            {"cmd", null, "40", "execute as @p at @p run tp @e[type=amemaru:juhihei,limit=1,sort=nearest] {f2:216.5,19,262.5} 180 0"},
            {"snap", null, "10", "phase8_f2_captain_knot"},
            {"cmd", null, "20", "execute as @p at @p run kill @e[type=amemaru:old_ward_knot,limit=1,sort=nearest]"},
            {"snap_keep", null, "10", "phase8_f2_captain_stagger"},
            {"cmd", null, "5", "execute as @p at @p run kill @e[type=amemaru:juhihei,distance=..20]"},
            // 11月30日：南の生け垣の中から撮っていて、葉しか写らなかったので、たき火の北西の空き地から撮る
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f2:220.5,18,101.5} -72 15"},
            {"snap_keep", null, "40", "phase8_f2_fire"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f2:213.5,17,103.5} 90 6"},
            {"snap_keep", null, "10", "phase8_f2_tablet2"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f2:372.5,9,179.5} 100 4"},
            {"snap", null, "40", "phase8_f2_hidden_mouth"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f2:358.5,9,183.5} 95 12"},
            {"snap", null, "20", "phase8_f2_hidden_room"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f2:355.5,9,184.5} 95 14"},
            {"snap_keep", null, "10", "phase8_f2_hidden_notes"},
            {"await_idle", null, "0"},
            // 迷いの森・奥：鐘を鳴らし、出口の方へ離れてこだまを聞き、正しい灯台に結び目の灯を置く
            {"cmd", null, "40", "amemaru admin floor woods 2 reset"},
            {"cmd", null, "60", "amemaru admin floor tp 2 woods_north @p"},
            {"snap", null, "60", "phase8_f2_woods"},
            {"p8_bell", null, "10", "north"},
            {"snap", null, "10", "phase8_f2_bell"},
            {"p8_listen", null, "100", "north"},
            // こだまはチャットに出るので、チャットを消さずに撮る
            {"snap_keep", null, "10", "phase8_f2_echo"},
            {"p8_knot", null, "20", "north"},
            {"snap", null, "40", "phase8_f2_knot_lit"},
            {"cmd", null, "10", "amemaru admin floor woods 2 tie all"},
            // 11月24日：封印の門は、名のある魔物を2体とも倒した印も要る
            {"cmd", null, "10", "amemaru admin floor guardians 2 done @p"},
            // 胞子の窪地・白い木立・管の谷（中継の灯の番号：1 広場・2 窪地・3 木立・4 谷・5 空き地の前）
            {"cmd", null, "60", "amemaru admin floor tp 2 waypoint2 @p"},
            {"snap", null, "80", "phase8_f2_hollow"},
            {"cmd", null, "60", "amemaru admin floor tp 2 waypoint3 @p"},
            {"snap", null, "80", "phase8_f2_grove"},
            {"cmd", null, "60", "amemaru admin floor tp 2 waypoint4 @p"},
            {"snap", null, "80", "phase8_f2_ravine"},
            // 霧の奥の少女（物語の場所に入ると、最初のパーティにだけ流れる。全員に知らせ）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f2:84.5,27,72.5} 180 2"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "70", "phase8_f2_noa"},
            {"await_idle", null, "0"},
            {"snap_keep", null, "20", "phase8_f2_noa_announce"},
            // 封印の門（3つともつないだので開いている）と、森番の古樹
            {"cmd", null, "60", "amemaru admin floor tp 2 boss @p"},
            {"snap", null, "40", "phase8_f2_gate"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // 部屋に入ると戦いが始まる（真ん中から20ブロック）。始まったら12ブロックまで近づいて、少し見上げて撮る
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f2:216.5,19,74.5} 180 12"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f2:216.5,19,68.5} 180 -12"},
            {"snap", null, "60", "phase8_f2_boss"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f2:216.5,19,70.5} 180 14"},
            // 地割れの線（予兆の形2：線）
            {"cmd", null, "0", "amemaru admin boss skill 2 crack"},
            {"await_mark", null, "2", "phase8_f2_boss_crack"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f2:216.5,19,66.5} 180 30"},
            // 根の檻（立っている人の足もとの円。地面の印が出たらすぐ撮る）
            {"cmd", null, "0", "amemaru admin boss skill 2 cage"},
            {"await_ground", null, "0", "phase8_f2_boss_cage"},
            // 11月25日：固有のギミック「芽吹きの種」（緑の円に、光る種が根づく。育つまでの残り）
            {"cmd", null, "50", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f2:216.5,19,70.5} 180 25"},
            {"cmd", null, "0", "amemaru admin boss skill 2 seeds"},
            {"await_ground", null, "0", "phase8_f2_boss_seeds"},
            {"p8_bossfx", null, "0", "f2"},
            // 根づいた種（光る種と光の柱）を、空き地の上から見下ろして撮り、すぐ地面へ戻る（落ちる前に。cmd の数はコマンドのあとに待つ tick）
            {"cmd", null, "36", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f2:216.5,33,74.5} 180 48"},
            {"snap", null, "0", "phase8_f2_boss_seeds_rooted"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f2:216.5,19,70.5} 180 25"},
            // 11月30日：芽吹きの種を、手に持った森番の灯で焼く（灯の残りが減る）
            {"p8_hold", null, "5", "warden_light"},
            {"p8_route", null, "10", "burn_seed"},
            {"snap_keep", null, "10", "phase8_f2_boss_seed_burn"},
            {"p8_hold", null, "5", "-"},
            // 11月30日：根元の節を2つとも折ると、高い枝の節が根もとへ落ちる（近くで打てる）
            {"cmd", null, "30", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f2:216.5,19,69.5} 180 -6"},
            {"p8_route", null, "25", "break_roots"},
            {"snap_keep", null, "5", "phase8_f2_boss_knot_fell"},
            // 光る節を3つとも壊すと怯む（傾いた幹が写るように、少し見上げる）
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f2:216.5,19,68.5} 180 -14"},
            {"cmd", null, "20", "execute in amemaru:tower run kill @e[type=amemaru:old_ward_knot]"},
            {"snap", null, "30", "phase8_f2_boss_stun"},
            {"cmd", null, "150", "amemaru admin debug vitals @a 100 100"},
            // 暗い森：足もとの地面とボスの根もとが写るように、少し見下ろす（灯を持つと、まわりの地面が明るくなる）
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f2:216.5,19,66.5} 180 16"},
            {"cmd", null, "10", "amemaru admin boss skill 2 dark"},
            {"snap", null, "40", "phase8_f2_boss_dark"},
            {"p8_hold", null, "40", "warden_light"},
            {"snap", null, "20", "phase8_f2_boss_dark_lit"},
            {"cmd", null, "5", "kill @e[type=amemaru:old_ward]"},
            {"snap_keep", null, "30", "phase8_f2_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f2_boss_title"},
            {"await_idle", null, "0"},
            // 古樹の枝杖（一人称）
            {"p8_hold", null, "20", "elder_branch_staff"},
            {"snap", null, "30", "phase8_f2_staff"},
            {"p8_hold", null, "5", "-"},
            {"screen", null, "10", "hold"},
            // ---- Phase 8 その2：3階「古代の水路」。階を建て、入口の船着き場・大水路（白い空白に消える水）・管理局の広間と
            // 古代記録・3階の敵・西の貯水槽・東の水車の間・水門①（2つのハンドル）・水の引いた沈んだ区画・牙ナマズの跳ね上がり・
            // 大水門の前の回廊・白い流れ・大水門の番人ハイドラム（水の大砲・渦・大放流・排水で炉心がむき出し）
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "3"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "100", "amemaru admin floor tp 3 entrance @p"},
            {"cmd", null, "10", "amemaru admin floor tp 3 entrance @p"},
            {"snap", null, "120", "phase8_f3_entrance"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f3:226.5,27,424.5} 170 6"},
            {"snap", null, "60", "phase8_f3_canal"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:259.5,27,343.5} -90 12"},
            {"snap", null, "40", "phase8_f3_canal_lost"},
            {"cmd", null, "60", "amemaru admin floor tp 3 waypoint1 @p"},
            {"snap", null, "60", "phase8_f3_hub"},
            // 古代記録「水路管理局の掲示」（机に近づくと読める）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:252.5,27,248.5} 180 12"},
            {"snap_keep", null, "40", "phase8_f3_record"},
            // 3階の敵（広間の南西の石だたみに、動かないように並べる。北に並べて、南から見る）
            // 11月24日：広間の西の床に並べ、東から見る（前は通路の壁の陰になって写らなかった）
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:suimon_nezumi {f3:218.5,27,255.5} {NoAI:1b,Rotation:[270f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:yodomi_slime {f3:217.5,27,259.5} {NoAI:1b,Rotation:[270f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:soujikihei {f3:217.5,27,264.5} {NoAI:1b,Rotation:[270f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:kiba_namazu {f3:218.5,27,269.5} {NoAI:1b,Rotation:[250f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:229.5,28,262.5} 90 8"},
            {"snap", null, "40", "phase8_f3_enemies"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:suimon_nezumi,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:yodomi_slime,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:soujikihei,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:kiba_namazu,distance=..30]"},
            {"cmd", null, "60", "amemaru admin floor tp 3 waypoint2 @p"},
            {"snap", null, "80", "phase8_f3_cistern"},
            {"cmd", null, "60", "amemaru admin floor tp 3 waypoint3 @p"},
            {"snap", null, "80", "phase8_f3_waterwheel"},
            // 11月30日（3階の道中）：水車番の隠し部屋（東の水車の間の南の壁、木箱のかげの割れ目の奥。覚え書きと選ぶ宝箱）・
            // 鍵をくわえた水門ネズミ（人に気づくと、北の壁の巣穴へ逃げる）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:400.5,27,311.5} 0 8"},
            {"snap", null, "40", "phase8_f3_hidden_mouth"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:401.5,27,328.5} 0 12"},
            {"snap", null, "40", "phase8_f3_hidden_room"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f3:401.5,27,335.5} 0 16"},
            {"snap_keep", null, "10", "phase8_f3_hidden_notes"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f3:420.5,27,218.5} 180 10"},
            {"cmd", null, "20", "execute in amemaru:tower positioned {f3:420.5,27,209.5} run amemaru admin route 3 summon key_rat"},
            {"snap_keep", null, "10", "phase8_f3_key_rat"},
            // 管理局の金庫（まだ乾いている）→ 点検路の南のハンドルを回す（45秒だけ水が引く。金庫が沈む）→ 点検路の中・沈んだ金庫の扉
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:134.5,27,101.5} 0 18"},
            {"snap", null, "40", "phase8_f3_vault"},
            {"p8_valve", null, "20", "conduit:0"},
            {"snap_keep", null, "10", "phase8_f3_conduit_valve"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f3:151.5,27,258.5} 180 4"},
            {"snap_keep", null, "10", "phase8_f3_conduit_run"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:133.5,27,90.5} 0 10"},
            {"snap_keep", null, "10", "phase8_f3_vault_sunk"},
            // 大水門の前の回廊の西：水路番のたき火（休み処）・大水門の石板（近づくと読める）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:166.5,27,92.5} 143 12"},
            {"snap", null, "40", "phase8_f3_fire"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f3:152.5,27,96.5} 90 6"},
            {"snap_keep", null, "10", "phase8_f3_gate_tablet"},
            {"await_idle", null, "0"},
            // 水門①：西のハンドルを回す（「もう片方を待っている」）→ 東のハンドルも3秒のうちに回す → 開く
            {"cmd", null, "40", "amemaru admin floor floodgate 3 reset"},
            {"p8_valve", null, "20", "first:0"},
            {"snap_keep", null, "10", "phase8_f3_valve_waiting"},
            {"p8_valve", null, "20", "first:1"},
            {"snap_keep", null, "20", "phase8_f3_gate_opened"},
            // 沈んだ区画の水が引く（広間の北の坂の上から見下ろす）
            {"cmd", null, "200", "execute in amemaru:tower run tp @p {f3:240.5,27,235.5} 180 28"},
            {"snap", null, "60", "phase8_f3_sunken_drained"},
            {"cmd", null, "60", "amemaru admin floor tp 3 waypoint4 @p"},
            {"snap", null, "60", "phase8_f3_sunken"},
            // 牙ナマズ：深い水路のふちに立つと、線の予兆のあとで跳ねる
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:kiba_namazu {f3:252.5,12,162.5}"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f3:252.5,15,168.5} 180 25"},
            {"await_mark", null, "2", "phase8_f3_namazu_leap"},
            {"cmd", null, "30", "execute in amemaru:tower run kill @e[type=amemaru:kiba_namazu]"},
            // 水門②・③（ここでは管理者のコマンドで）と、名のある魔物の印。大水門の前の回廊（堀の水が引いた）
            {"cmd", null, "10", "amemaru admin floor floodgate 3 open all"},
            {"cmd", null, "10", "amemaru admin floor guardians 3 done @p"},
            {"cmd", null, "200", "amemaru admin floor tp 3 waypoint5 @p"},
            {"snap", null, "60", "phase8_f3_gallery"},
            // 白い流れ（物語の場所に入ると、一人一度だけ流れる）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:50.5,15,66.5} 90 8"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f3_white"},
            {"await_idle", null, "0"},
            // 大水門（封印は開いている）と、大水門の番人ハイドラム
            {"cmd", null, "60", "amemaru admin floor tp 3 boss @p"},
            {"snap", null, "40", "phase8_f3_seal"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f3:240.5,15,60.5} 180 -10"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f3:240.5,15,54.5} 180 -12"},
            {"snap", null, "60", "phase8_f3_boss"},
            // 11月30日：大放水の前に、青銅の堤を先に立てる（水の大砲の線にかかると崩れる）
            {"cmd", null, "0", "amemaru admin boss skill 3 dikes"},
            {"snap", null, "30", "phase8_f3_boss_dikes"},
            // 水の大砲（線）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f3:240.5,15,60.5} 180 16"},
            {"cmd", null, "0", "amemaru admin boss skill 3 cannon"},
            {"await_mark", null, "2", "phase8_f3_boss_cannon"},
            // 渦（足もとの円）
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f3:246.5,15,56.5} 180 35"},
            {"cmd", null, "0", "amemaru admin boss skill 3 whirl"},
            {"await_ground", null, "0", "phase8_f3_boss_whirl"},
            // 11月25日：固有のギミック「大放水」（番人のまわりに青銅の堤がせり上がる。堤のかげに隠れる）
            {"cmd", null, "50", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f3:240.5,15,58.5} 180 22"},
            {"cmd", null, "0", "amemaru admin boss skill 3 flood"},
            {"snap", null, "30", "phase8_f3_boss_flood"},
            {"p8_bossfx", null, "0", "f3"},
            {"cmd", null, "130", "amemaru admin debug vitals @a 100 100"},
            // 排水：東と西の排水のハンドルを回す → 水が引き、炉心がむき出しになる
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"p8_valve", null, "10", "drain:0"},
            {"p8_valve", null, "60", "drain:1"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f3:240.5,15,52.5} 180 -14"},
            {"snap", null, "30", "phase8_f3_boss_exposed"},
            {"cmd", null, "5", "kill @e[type=amemaru:hydram]"},
            {"snap_keep", null, "30", "phase8_f3_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f3_boss_title"},
            {"await_idle", null, "0"},
            {"p8_hold", null, "20", "floodgate_key_shield"},
            {"snap", null, "30", "phase8_f3_shield"},
            {"p8_hold", null, "5", "-"},
            {"screen", null, "10", "hold"},
            // Phase 8 その2：3階からの職業ごとの装備「流紋シリーズ」。6職業の防具を着て武器を持ち、明るい街の広場で前と後ろから
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "5", "kill @e[type=amemaru:training_dummy]"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ryumon_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ryumon_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ryumon_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ryumon_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ryumon_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:ryumon_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_ryumon_knight"},
            {"view", null, "5", "third"},
            {"snap", null, "15", "phase8_ryumon_knight_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ryumon_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ryumon_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ryumon_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ryumon_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ryumon_staff"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_ryumon_wizard"},
            {"view", null, "5", "third"},
            {"snap", null, "15", "phase8_ryumon_wizard_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ryumon_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ryumon_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ryumon_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ryumon_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ryumon_bell_staff"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_ryumon_healer"},
            {"view", null, "5", "third"},
            {"snap", null, "15", "phase8_ryumon_healer_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ryumon_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ryumon_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ryumon_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ryumon_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ryumon_bow"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_ryumon_archer"},
            {"view", null, "5", "third"},
            {"snap", null, "15", "phase8_ryumon_archer_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ryumon_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ryumon_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ryumon_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ryumon_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ryumon_daggers"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_ryumon_rogue"},
            {"view", null, "5", "third"},
            {"snap", null, "15", "phase8_ryumon_rogue_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ryumon_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ryumon_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ryumon_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ryumon_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ryumon_gauntlets"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_ryumon_monk"},
            {"view", null, "5", "third"},
            {"snap", null, "15", "phase8_ryumon_monk_back"},
            {"view", null, "5", "first"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            // 防具工房の作る品の一覧：初めは自分の職業（ナイト）の品だけ。右上のボタンで職業を変えられる
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "5", "amemaru admin production set @p armor 3"},
            {"p8_bench", null, "10", "armor"},
            {"p8_bench_open", null, "20"},
            {"snap", null, "20", "phase8_ryumon_workshop"},
            {"screen", null, "10", "hold"},
            // ---- 11月24日：4階「崩壊した神殿」。階を建て、入口・参道・前庭・壁画（崩れた絵と、戻した絵）・祈りの間の音の順番・
            // 浮石の庭・聖獣の庭・納骨堂の野営の跡（結晶騎士団の遺品）・白い壁画・4階の敵・祈りの残響カンターレ（歌と嘆きの波）
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "4"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "time set noon"},
            {"cmd", null, "100", "amemaru admin floor tp 4 entrance @p"},
            {"cmd", null, "10", "amemaru admin floor tp 4 entrance @p"},
            {"snap", null, "120", "phase8_f4_entrance"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f4:264.5,25,340.5} 180 4"},
            {"snap", null, "60", "phase8_f4_avenue"},
            {"cmd", null, "60", "amemaru admin floor tp 4 waypoint4 @p"},
            {"snap", null, "60", "phase8_f4_plaza"},
            {"cmd", null, "10", "amemaru admin floor murals 4 reset"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f4:459.5,25,237.5} 180 -8"},
            {"snap", null, "60", "phase8_f4_mural"},
            {"cmd", null, "20", "amemaru admin floor murals 4 solve"},
            {"snap", null, "40", "phase8_f4_mural_solved"},
            {"cmd", null, "60", "amemaru admin floor tp 4 waypoint5 @p"},
            {"snap", null, "60", "phase8_f4_chapel"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:420.5,25,127.5} 180 24"},
            {"snap", null, "40", "phase8_f4_song"},
            {"cmd", null, "60", "amemaru admin floor tp 4 waypoint1 @p"},
            {"snap", null, "80", "phase8_f4_float"},
            {"cmd", null, "60", "amemaru admin floor tp 4 waypoint3 @p"},
            {"snap", null, "80", "phase8_f4_terrace"},
            {"cmd", null, "60", "amemaru admin floor tp 4 waypoint2 @p"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:265.5,11,311.5} 180 12"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f4_knight_camp"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:406.5,25,382.5} 180 -4"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f4_white_murals"},
            {"await_idle", null, "0"},
            // 4階の敵（前庭の西に並べ、東から見る）
            {"cmd", null, "40", "amemaru admin floor tp 4 waypoint4 @p"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:silent_statue {f4:236.5,25,240.5} {NoAI:1b,Rotation:[270f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:prayer_echo {f4:236.5,26,245.5} {NoAI:1b,Rotation:[270f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:crystal_beetle {f4:236.5,25,250.5} {NoAI:1b,Rotation:[270f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:broken_beast {f4:236.5,25,256.5} {NoAI:1b,Rotation:[270f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:247.5,25,248.5} 90 8"},
            {"snap", null, "40", "phase8_f4_enemies"},
            // 11月24日：ロックオン（B）。まん中の結晶甲虫をロックすると、照準の印と、名前・距離・HPが出る
            {"p8_lock", null, "10"},
            {"snap", null, "20", "phase8_lock_on"},
            {"p8_lock", null, "10"},
            {"snap", null, "20", "phase8_lock_on_next"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:silent_statue,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:prayer_echo,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:crystal_beetle,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:broken_beast,distance=..30]"},
            // 11月30日（4階の道中）：浮石の庭の島のかけら・番獣の世話係の部屋（隠し部屋）・かけらを抱えた結晶甲虫・前室のたき火と
            // 歌い手の石板と欠けた壁画・結晶の祭壇の守り（防衛のできごと）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:70.5,25,358.5} 0 24"},
            {"snap_keep", null, "40", "phase8_f4_fragment"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:139.5,25,217.5} 180 4"},
            {"snap", null, "40", "phase8_f4_keeper_mouth"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:140.5,25,201.5} 180 10"},
            {"snap", null, "40", "phase8_f4_keeper_room"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f4:140.5,25,195.5} 180 14"},
            {"snap_keep", null, "10", "phase8_f4_keeper_notes"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f4:424.5,25,404.5} 135 10"},
            {"cmd", null, "20", "execute in amemaru:tower positioned {f4:428.5,25,408.5} run amemaru admin route 4 summon shard_beetle"},
            {"snap_keep", null, "10", "phase8_f4_shard_beetle"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:264.5,25,143.5} 135 8"},
            {"snap", null, "40", "phase8_f4_ante_fire"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f4:274.5,25,139.5} -90 6"},
            {"snap_keep", null, "10", "phase8_f4_singer_tablet"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:244.5,25,134.5} 90 -12"},
            {"snap_keep", null, "20", "phase8_f4_frame"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:264.5,28,254.5} 180 18"},
            {"cmd", null, "10", "amemaru admin route 4 start altar_watch"},
            {"snap_keep", null, "60", "phase8_f4_defense"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"snap_keep", null, "300", "phase8_f4_defense_mid"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // 歌の大広間（封印は開いている）と、祈りの残響カンターレ
            {"cmd", null, "10", "amemaru admin floor guardians 4 done @p"},
            {"cmd", null, "60", "amemaru admin floor tp 4 boss @p"},
            {"snap", null, "40", "phase8_f4_seal"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f4:264.5,25,96.5} 180 -6"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f4:264.5,25,92.5} 180 -8"},
            {"snap", null, "60", "phase8_f4_boss"},
            {"cmd", null, "0", "amemaru admin boss skill 4 song"},
            {"snap", null, "50", "phase8_f4_boss_song"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f4:264.5,25,82.5} 180 18"},
            {"cmd", null, "0", "amemaru admin boss skill 4 wave"},
            {"await_mark", null, "5", "phase8_f4_boss_wave"},
            // 11月25日：固有のギミック「残響の色」（頭の上の色と、色ごとの床のまわりの円。自分の色の床のそばへ）
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f4:264.5,25,88.5} 180 30"},
            {"cmd", null, "0", "amemaru admin boss skill 4 echo"},
            {"snap", null, "30", "phase8_f4_boss_echo"},
            {"p8_bossfx", null, "0", "f4"},
            {"cmd", null, "130", "amemaru admin debug vitals @a 100 100"},
            // 11月29日のご指示「音の順番がやっぱりできない」：選律の歌を、遊ぶ人と同じに体を動かして踏む。光った床を見て覚え、
            // eager は光ったらすぐ向かう（歌の途中から踏み始める）、after は聞き終えてから。どちらも無防備になる（ログ：song walk）
            {"cmd", null, "5", "amemaru admin debug guard @p on"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:264.5,25,80.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 4 song"},
            {"p8_song", null, "0", "eager"},
            {"await_song", null, "0", "p8r_song_eager"},
            {"cmd", null, "20", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:264.5,25,80.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 4 song"},
            {"p8_song", null, "0", "after"},
            {"await_song", null, "0", "p8r_song_after"},
            {"cmd", null, "5", "amemaru admin debug guard @p off"},
            {"cmd", null, "40", "kill @e[type=amemaru:cantare]"},
            {"snap_keep", null, "30", "phase8_f4_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f4_boss_title"},
            {"await_idle", null, "0"},
            // 11月24日：倒したあと、出口の円の横に金の縁の「次の階への円」（5階はまだ開いていない）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f4:268.0,25,64.5} 180 12"},
            {"snap", null, "40", "phase8_next_circle"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"p8_hold", null, "20", "prayer_bell_staff"},
            {"snap", null, "30", "phase8_f4_bell"},
            {"p8_hold", null, "5", "-"},
            {"screen", null, "10", "hold"},
        };
    }

    private static String[][] cityShots3() {
        return new String[][]{
            // ---- 11月24日：5階「古代守護者の祭壇」。入口の岩棚・監視の回廊・分かれ道・防衛兵の砦・修復の工廠・5階の敵・
            // 祭壇の前庭（格子の空）・古代守護者（結界と結び台・接続判定）・守護者シリーズ
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "5"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor alert 5 clear"},
            {"cmd", null, "100", "amemaru admin floor tp 5 entrance @p"},
            {"cmd", null, "10", "amemaru admin floor tp 5 entrance @p"},
            {"snap", null, "120", "phase8_f5_entrance"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f5:251.5,49,488.5} 160 6"},
            {"snap", null, "60", "phase8_f5_gallery"},
            {"cmd", null, "60", "amemaru admin floor tp 5 waypoint1 @p"},
            {"snap", null, "60", "phase8_f5_junction"},
            {"cmd", null, "60", "amemaru admin floor tp 5 waypoint2 @p"},
            {"snap", null, "80", "phase8_f5_bastion"},
            {"cmd", null, "60", "amemaru admin floor tp 5 waypoint3 @p"},
            {"snap", null, "80", "phase8_f5_workshop"},
            // 5階の敵（分かれ道の台に並べ、南から見る）
            {"cmd", null, "40", "amemaru admin floor tp 5 waypoint1 @p"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:watcher {f5:283.5,51,384.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:sentinel {f5:288.5,49,384.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:repair_drone {f5:293.5,51,384.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f5:288.5,49,393.5} 180 8"},
            {"snap", null, "40", "phase8_f5_enemies"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:watcher,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:sentinel,distance=..30]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:repair_drone,distance=..30]"},
            // 11月30日（5階の道中）：分かれ道の灯台の守り（防衛のできごと）・内郭の門と仕掛け石・監視の大眼の台（回る視線）・
            // 見張り番の部屋（隠し部屋）・ぜんまいを抱えた修復ドローン・番所のたき火と守り手の石板
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f5:288.5,49,397.5} 180 12"},
            {"cmd", null, "10", "amemaru admin route 5 start junction_lamp"},
            {"snap_keep", null, "60", "phase8_f5_defense"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"snap_keep", null, "300", "phase8_f5_defense_mid"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:sentinel,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:repair_drone,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:watcher,distance=..40]"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f5:446.5,49,354.5} 180 10"},
            {"snap", null, "40", "phase8_f5_keep_gate"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f5:375.5,49,308.5} 160 22"},
            {"snap", null, "40", "phase8_f5_keep_switch"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f5:190.5,49,471.5} 77 0"},
            {"snap_keep", null, "60", "phase8_f5_great_eye"},
            {"snap_keep", null, "60", "phase8_f5_great_eye_turn"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f5:435.5,49,476.5} -90 4"},
            {"snap", null, "40", "phase8_f5_watch_mouth"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f5:448.5,49,476.5} -90 8"},
            {"snap", null, "40", "phase8_f5_watch_room"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f5:458.5,49,476.5} -90 14"},
            {"snap_keep", null, "10", "phase8_f5_watch_notes"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f5:104.5,49,322.5} -146 10"},
            {"cmd", null, "20", "execute in amemaru:tower positioned {f5:110.5,49,313.5} run amemaru admin route 5 summon spring_drone"},
            {"snap_keep", null, "10", "phase8_f5_spring_drone"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f5:280.5,49,163.5} 138 12"},
            {"snap", null, "40", "phase8_f5_guard_fire"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f5:304.5,49,157.5} 180 14"},
            {"snap_keep", null, "10", "phase8_f5_guard_tablet"},
            {"await_idle", null, "0"},
            {"cmd", null, "60", "amemaru admin floor tp 5 waypoint4 @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f5_lattice"},
            {"await_idle", null, "0"},
            // 祭壇（接続の柱を4本とも灯し、封印は開いている）と、古代守護者
            {"cmd", null, "10", "amemaru admin pillars complete 5 @p"},
            {"cmd", null, "60", "amemaru admin floor tp 5 boss @p"},
            {"snap", null, "40", "phase8_f5_seal"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f5:288.5,49,104.5} 180 -10"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f5:288.5,49,98.5} 180 -12"},
            {"snap", null, "60", "phase8_f5_boss"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f5:288.5,49,80.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 5 beam"},
            {"await_mark", null, "2", "phase8_f5_boss_beam"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f5:288.5,49,82.5} 180 30"},
            {"cmd", null, "0", "amemaru admin boss skill 5 slam"},
            {"await_ground", null, "0", "phase8_f5_boss_slam"},
            // 結界（4本の柱から光が伸び、守護者は無敵。結び台が灯る）→ 南の結び台に乗る（ひとりなら1つで足りる）→ 3秒で解け、よろめく
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f5:288.5,49,96.5} 180 -8"},
            {"cmd", null, "0", "amemaru admin boss skill 5 barrier"},
            {"snap", null, "30", "phase8_f5_boss_barrier"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f5:288.5,49.3,90.5} 180 -4"},
            {"snap_keep", null, "30", "phase8_f5_boss_dais"},
            {"snap_keep", null, "60", "phase8_f5_boss_broken"},
            // 接続判定（ひとりひとりのまわりに6ブロックの輪。味方がいなければ赤い。ひとりの挑戦者は判定しない）
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f5:288.5,49,86.5} 180 35"},
            {"cmd", null, "0", "amemaru admin boss skill 5 judge"},
            {"snap", null, "30", "phase8_f5_boss_judge"},
            // 11月25日：固有のギミック「切断判定」（白い輪。ほかの人が中にいると赤い。ひとりの挑戦者は判定しない）
            {"cmd", null, "70", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f5:288.5,49,86.5} 180 35"},
            {"cmd", null, "0", "amemaru admin boss skill 5 sever"},
            {"snap", null, "30", "phase8_f5_boss_sever"},
            // 11月30日：対の判定（二人ずつの組を、組ごとの色の線で結ぶ。ひとりの挑戦者は判定しない）
            {"cmd", null, "70", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f5:288.5,49,86.5} 180 35"},
            {"cmd", null, "0", "amemaru admin boss skill 5 pairs"},
            {"snap", null, "30", "phase8_f5_boss_pairs"},
            {"p8_bossfx", null, "0", "f5"},
            {"cmd", null, "70", "amemaru admin debug vitals @a 100 100"},
            // 最後：HPが尽きても倒れず、祭壇の中央の円に全員が集まるのを待つ → 集まると膝をつき、倒れる
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "kill @e[type=amemaru:ancient_guardian]"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f5:288.5,49,86.5} 180 20"},
            {"snap", null, "40", "phase8_f5_boss_gather"},
            {"cmd", null, "5", "execute in amemaru:tower run tp @p {f5:288.5,49,75.5} 180 -20"},
            {"snap_keep", null, "40", "phase8_f5_boss_kneel"},
            {"snap_keep", null, "100", "phase8_f5_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f5_boss_title"},
            {"await_idle", null, "0"},
            // 11月25日「防具は一式全部揃えた形に」：頭・胴・脚・足をそろえて撮る。説明文の「一式の効果 今 4/4」も撮る
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guardian_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guardian_knight_shell"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guardian_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guardian_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guardian_greatsword"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f5_guardian_knight"},
            {"p8_tooltip", null, "10", "worn"},
            {"snap", null, "10", "phase8_f5_guardian_set_tooltip"},
            {"p8_tooltip", null, "5", "-"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guardian_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guardian_wizard_shell"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guardian_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guardian_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guardian_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f5_guardian_wizard"},
            // 11月26日「階層が変わったときの装備が色しか変わっていない…見た目をしっかりと変える」：形から作り直した守護者シリーズの
            // 残りの4職業と、霜銀シリーズの6職業を、一式と武器で撮る（翠は光る。霜銀の騎士は盾も）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guardian_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guardian_healer_shell"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guardian_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guardian_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guardian_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f5_guardian_healer"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guardian_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guardian_archer_shell"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guardian_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guardian_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guardian_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f5_guardian_archer"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guardian_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guardian_rogue_shell"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guardian_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guardian_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guardian_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f5_guardian_rogue"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guardian_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guardian_monk_shell"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guardian_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guardian_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guardian_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f5_guardian_monk"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:frost_silver_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:frost_silver_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:frost_silver_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:frost_silver_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:frost_silver_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:frost_silver_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f6_frost_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:frost_silver_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:frost_silver_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:frost_silver_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:frost_silver_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:frost_silver_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f6_frost_wizard"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:frost_silver_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:frost_silver_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:frost_silver_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:frost_silver_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:frost_silver_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f6_frost_healer"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:frost_silver_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:frost_silver_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:frost_silver_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:frost_silver_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:frost_silver_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f6_frost_archer"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:frost_silver_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:frost_silver_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:frost_silver_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:frost_silver_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:frost_silver_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f6_frost_rogue"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:frost_silver_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:frost_silver_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:frost_silver_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:frost_silver_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:frost_silver_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f6_frost_monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 11月27日「ガチャからはガチャ限のユニーク武器も作る」：祈願の★5（1〜8階の8本）を、その職業で手に持って撮る（光る部品は4コマで脈を打つ）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:earth_horn_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_earth_horn_greatsword"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:millennium_tree_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_millennium_tree_staff"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:tide_chime_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_tide_chime_bow"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:hymn_great_bell"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_hymn_great_bell"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:jade_oath_sword"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_jade_oath_sword"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:snowlight_fists"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_snowlight_fists"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:mirror_moon_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_mirror_moon_daggers"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:still_lake_pearl_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_still_lake_pearl_staff"},
            // 11月29日：9階の祈願の★5「銀冠の王弓」（アーチャー）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:silver_crown_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_silver_crown_bow"},
            // 11月30日：10階の祈願の★5「忘れじの鈴杖」（ヒーラー）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:never_forget_bell"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_never_forget_bell"},
            // 12月1日：11階の祈願の★5「炉心の双刃」（ローグ。11階からの豪華な形：GeckoLib で、溝を流れる溶けた鉄・脈を打つ炉心・
            // めぐる火の粉の輪。左手にも同じ形）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:core_fire_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_core_fire_daggers"},
            // 12月1日：12階の祈願の★5「双炉の拳甲」（モンク。GeckoLib：甲の上の二つの炉・拍ごとに拳を打つ二つの小槌・
            // 青と赤の火の粉。両手にはめる）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:twin_forge_fists"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_twin_forge_fists"},
            // 12月1日：13階の祈願の★5「索環の大魔導書」（ウィザード。GeckoLib：上に浮かぶ管理機の目・めぐる光の札の索引の環・
            // 舞い上がる光の頁）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:index_ring_tome"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_index_ring_tome"},
            // 12月1日：14階の祈願の★5「同心の大剣」（ナイト。GeckoLib：鍔の同期の核・3秒ごとにそろう三つの同心の輪・
            // 一本に結ばれる三本の蒼い糸・刃の上に浮かぶ輪）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:concentric_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_concentric_greatsword"},
            // 12月1日：15階の祈願の★5「星結びの弓」（アーチャー。GeckoLib：握りの前の七星の環と主観測機のレンズ・順に灯る七つの星・
            // 七つそろうと広がる七芒星・腕の外の観測環の細い弧）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:star_tie_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_star_tie_bow"},
            // 12月6日：16階の祈願の★5「風見の鈴杖」（ヒーラー。GeckoLib：白い柱の上でまわる金の風見・矢じりの下に下がる鈴・
            // 燕の尾の白い旗・柱に巻く光の糸と、のぼっては消える上昇気流の輪）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:weathervane_bell"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_weathervane_bell"},
            // 12月7日：17階の祈願の★5「返り花の双刃」（ローグ。GeckoLib：葉の色の鋼の刃・柄頭の上でひらいては閉じる薔薇のつぼみ・
            // 刃のまわりをめぐる花びらの輪・クリーム色の萼の鍔）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:rebloom_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_rebloom_daggers"},
            // 12月7日：18階の祈願の★5「誓痕の拳」（モンク。GeckoLib：手の甲の白い誓いの碑の石板と、傷のように走って明滅する金の筋・
            // 手首の天秤の腕輪と、左右にゆれる小さな天秤の皿）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oath_scar_fists"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "p8g_unique_oath_scar_fists"},
            // 12月7日：19階の祈願の★5「八路の大魔導書」（ウィザード。GeckoLib：頁にひらく八つの路の盤〈外の環の泉から中の結節へ、
            // ひとつずつ灯る〉・まん中の青い核・盤の上をめぐる循環路の守り霊）。一人称でも撮る（頁の盤が目の方を向く）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:eight_path_tome"},
            {"p6_front", null, "10"},
            {"snap", null, "40", "p8g_unique_eight_path_tome"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "p8g_unique_eight_path_tome_fp"},
            // 12月8日：20階の祈願の★5「虹環の誓剣」（ナイト。GeckoLib：透きとおった刃をのぼる虹と、鍔のコアの球からひとつずつ広がって
            // 灯る十二の環〈虹の十二の色の光の点の環。それぞれ違う傾き・速さでめぐる〉）。一人称でも撮る
            {"view", null, "5", "third"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:rainbow_ring_oath_sword"},
            {"p6_front", null, "10"},
            {"snap", null, "40", "p8g_unique_rainbow_ring_oath_sword"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "p8g_unique_rainbow_ring_oath_sword_fp"},
            // 11月28日「ユニーク武器には特殊スキルを」：固有スキル（Y）。60ブロック上の空に床を作り、訓練人形を前に置いて、
            // 8本（11月29日から9本）それぞれの技を後ろから撮る（武器の色の星の陣・技の演出・右下のスキル枠のとなりの固有スキルの枠）
            {"view", null, "3", "third"},
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "20", "execute as @p at @p run fill ~-10 ~59 ~-12 ~10 ~59 ~10 minecraft:smooth_stone"},
            {"cmd", null, "20", "execute as @p at @p run tp @s ~ ~60 ~ 180 14"},
            {"cmd", null, "5", "amemaru admin level set @p 40"},
            {"cmd", null, "10", "execute as @p at @p run amemaru admin dummy 20"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:earth_horn_greatsword"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "9"},
            {"snap", null, "1", "p8u_earth_horn"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:millennium_tree_staff"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "14"},
            {"snap", null, "1", "p8u_millennium"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:tide_chime_bow"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "6"},
            {"snap", null, "1", "p8u_tide_chime"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:hymn_great_bell"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "8"},
            {"snap", null, "1", "p8u_hymn_bell"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:jade_oath_sword"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "12"},
            {"snap", null, "1", "p8u_jade_oath"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:snowlight_fists"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "11"},
            {"snap", null, "1", "p8u_snowlight"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:mirror_moon_daggers"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "7"},
            {"snap", null, "1", "p8u_mirror_moon"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:still_lake_pearl_staff"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "15"},
            {"snap", null, "1", "p8u_still_lake"},
            // 11月29日：銀冠の王弓の「近衛の氷槍」（氷槍が一直線に走り、少し遅れて線にそって氷槍の列が突き上がる）。
            // 弓は Lv42 から使えるので、レベルを上げてから（ほかの武器の写真は Lv40 のまま）
            {"cmd", null, "5", "amemaru admin level set @p 45"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:silver_crown_bow"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "16"},
            {"snap", null, "1", "p8u_silver_crown"},
            // 11月30日：忘れじの鈴杖の「忘れじの灯」（オーロラの輪が二度広がり、足もとに灯の陣、胸に記憶の灯）。鈴杖は Lv46 から
            {"cmd", null, "5", "amemaru admin level set @p 48"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:never_forget_bell"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "10"},
            {"snap", null, "1", "p8u_never_forget"},
            // 12月1日：炉心の双刃の「炉心の火走り」（X の斬撃と、溶けた鉄が一直線に地を走る。少し遅れて、線にそって火の粉が噴き上がる）。
            // 双刃は Lv50 から
            {"cmd", null, "5", "amemaru admin level set @p 52"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:core_fire_daggers"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "6"},
            {"snap", null, "1", "p8u_core_fire"},
            {"snap", null, "9", "p8u_core_fire_burst"},
            // 12月1日：双炉の拳甲の「結びの双打」（前へ踏みこんで、左右の拳を同時に打つ。青と赤の火の筋・左右の拳の光・
            // 少し遅れて、拳の跡から二本の火の柱）。拳甲は Lv54 から
            {"cmd", null, "5", "amemaru admin level set @p 56"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:twin_forge_fists"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "6"},
            {"snap", null, "2", "p8u_twin_forge"},
            {"snap", null, "11", "p8u_twin_forge_burst"},
            // 12月1日：索環の大魔導書の「全頁照合」（狙った地に索引の陣が灯り、千の頁の光の札が四度ふりそそぐ）。魔導書は Lv58 から
            {"cmd", null, "5", "amemaru admin level set @p 58"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:index_ring_tome"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "6"},
            {"snap", null, "4", "p8u_index_rain"},
            {"snap", null, "14", "p8u_index_rain_burst"},
            // 12月1日：同心の大剣の「同心の環」（足もとから三つの輪が広がり、仲間の胸に盾の印。そのあと、ついてまわる三重の輪が
            // 1秒ごとに脈を打つ）。大剣は Lv62 から
            {"cmd", null, "5", "amemaru admin level set @p 62"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:concentric_greatsword"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "6"},
            {"snap", null, "5", "p8u_concentric"},
            {"snap", null, "22", "p8u_concentric_pulse"},
            // 12月1日：星結びの弓の「七星結び」（光の矢が敵から敵へ跳び、跳んだ先の敵の上に金の星。星と星のあいだに青緑の光の糸。
            // 七つそろうと、星がいっせいに白く光って弾ける）。敵から敵へ跳ぶので、訓練人形を7体に（目の前の1体と、前にジグザグに6体。
            // 前の技で前へ進んでいるので、足もとの床を前へ広げ、向きをそろえてから置く）。弓は Lv66 から。撮ったら、人形を1体に戻す
            {"cmd", null, "5", "amemaru admin level set @p 66"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:star_tie_bow"},
            {"cmd", null, "5", "execute as @p at @p run fill ~-10 ~-1 ~-16 ~10 ~-1 ~4 minecraft:smooth_stone"},
            {"cmd", null, "5", "execute as @p at @p run tp @s ~ ~ ~ 180 14"},
            {"cmd", null, "5", "kill @e[type=amemaru:training_dummy]"},
            {"cmd", null, "5", "execute as @p at @p run amemaru admin dummy 20"},
            {"cmd", null, "3", "execute as @p at @p run summon amemaru:training_dummy ~-3 ~ ~-6"},
            {"cmd", null, "3", "execute as @p at @p run summon amemaru:training_dummy ~3 ~ ~-7"},
            {"cmd", null, "3", "execute as @p at @p run summon amemaru:training_dummy ~-2 ~ ~-10"},
            {"cmd", null, "3", "execute as @p at @p run summon amemaru:training_dummy ~4 ~ ~-11"},
            {"cmd", null, "3", "execute as @p at @p run summon amemaru:training_dummy ~-4 ~ ~-13"},
            {"cmd", null, "3", "execute as @p at @p run summon amemaru:training_dummy ~1 ~ ~-14"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "3"},
            {"snap", null, "5", "p8u_star_tie"},
            {"snap", null, "6", "p8u_star_tie_burst"},
            {"cmd", null, "5", "kill @e[type=amemaru:training_dummy]"},
            {"cmd", null, "5", "execute as @p at @p run amemaru admin dummy 20"},
            // 12月6日：風見の鈴杖の「見送りの風」（鈴杖を掲げると、頭の上で日の玉が光り、足もとから追い風の輪が二つ広がる。
            // 持ち主のまわりを二本の風の筋がらせんにのぼり、白い羽根が舞い、背から前へ追い風の粒が吹きぬける）。鈴杖は Lv70 から
            {"cmd", null, "5", "amemaru admin level set @p 70"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:weathervane_bell"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "3"},
            {"snap", null, "4", "p8u_weathervane"},
            {"snap", null, "10", "p8u_weathervane_swirl"},
            // 12月7日：返り花の双刃の「花吹雪」（身をひるがえすと、桃色とクリーム色の円い斬撃が四度めぐり、足もとから花びらの輪。
            // そのあと、花吹雪の陣が持ち主について舞い、紅・桃色・クリーム色の花びらがらせんに渦を巻く）。双刃は Lv74 から
            {"cmd", null, "5", "amemaru admin level set @p 74"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:rebloom_daggers"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "3"},
            {"snap", null, "6", "p8u_rebloom"},
            {"snap", null, "16", "p8u_rebloom_storm"},
            {"cmd", null, "5", "kill @e[type=amemaru:training_dummy]"},
            {"cmd", null, "5", "execute as @p at @p run amemaru admin dummy 20"},
            // 12月7日：誓痕の拳の「誓痕の構え」（拳を合わせると、胸の前で金の光がはじけ、金の粒が縦にのぼる。足もとに金の誓いの紋と
            // 白い輪が広がり、構えの間、紋がゆっくり回りながらついてまわって、1秒ごとに金の拳圧を外へ打つ）。拳は Lv78 から
            {"cmd", null, "5", "amemaru admin level set @p 78"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oath_scar_fists"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "3"},
            {"snap", null, "5", "p8u_oath_scar"},
            {"snap", null, "20", "p8u_oath_scar_stance"},
            {"cmd", null, "5", "kill @e[type=amemaru:training_dummy]"},
            {"cmd", null, "5", "execute as @p at @p run amemaru admin dummy 20"},
            // 12月7日：八路の大魔導書の「八路の灯し」（魔導書をひらくと、足もとに八路の魔法陣と水色の外の環が広がり、八つの路が外から内へ
            // ひとつずつ灯る。八つそろうと、まん中の核が光って輪が広がり、そのあと盤が持ち主についてまわって、2秒ごとに光が外へ走る。
            // まわりを守り霊の光がめぐる）。大魔導書は Lv82 から
            {"cmd", null, "5", "amemaru admin level set @p 82"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:eight_path_tome"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "3"},
            {"snap", null, "8", "p8u_eight_paths"},
            {"snap", null, "30", "p8u_eight_paths_lit"},
            {"cmd", null, "5", "kill @e[type=amemaru:training_dummy]"},
            {"cmd", null, "5", "execute as @p at @p run amemaru admin dummy 20"},
            // 12月8日：虹環の誓剣の「十二環の誓い」（足もとに十二の環の陣が広がり、十二の環が虹の十二の色で、ひとつずつ持ち主のまわりに
            // 灯る。十二そろうと、胸の前のコアが白く光って輪が広がり、そのあと十二の色の光が持ち主のまわりをめぐって、0.8秒ごとに
            // めぐる色の輪が外へ脈を打つ）。誓剣は Lv86 から
            {"cmd", null, "5", "amemaru admin level set @p 86"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:rainbow_ring_oath_sword"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"p8u_use", null, "3"},
            {"snap", null, "10", "p8u_rainbow_rings"},
            {"snap", null, "30", "p8u_rainbow_rings_lit"},
            {"cmd", null, "5", "amemaru admin level set @p 40"},
            // 一人称：右下の固有スキルの枠（クールダウンの影と秒・Yのキー）と、手に持った大剣の説明文（固有スキルの段）
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:jade_oath_sword"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"view", null, "3", "first"},
            {"p8u_use", null, "30"},
            {"snap", null, "1", "p8u_hud"},
            {"p8u_tooltip", null, "10", "held,amemaru:seventh_gate_key"},
            {"snap", null, "5", "p8u_tooltip"},
            {"p8u_tooltip", null, "5", "-"},
            {"cmd", null, "20", "execute as @p at @p run tp @s ~ ~-60 ~"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 11月27日：祈願（ガチャ）。塔の入口の広間の西に立つ祈願所の巫女ユノと、1階の祈願の画面。天井の1回前にして10回引き、
            // ★5の虹の演出（魔法陣と光の柱）と、めくったカードを撮る
            // 武器の写真の正面からの視点のままだと、カメラがユノの体の中に入る（何も見えない）ので、一人称に戻してから撮る
            {"view", null, "3", "first"},
            // 12月6日：ユノは、台に上がる段の前の西（−4.5, −161.5）に、入口の方を向いて立つ。正面から
            {"cmd", null, "60", "tp @p {at:-4.5,4,-158.5} 180 4"},
            {"snap", null, "60", "p8g_yuno"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p grassland 20"},
            {"cmd", null, "20", "amemaru admin gacha open @p grassland"},
            {"snap", null, "30", "p8g_banner"},
            {"cmd", null, "5", "amemaru admin gacha pity @p grassland 59"},
            {"cmd", null, "5", "amemaru admin gacha pull @p grassland 10"},
            {"snap_keep", null, "30", "p8g_summon"},
            {"snap_keep", null, "90", "p8g_results"},
            // 11月29日：9階の祈願（左の祈願の札が9つになっても枠に収まる・★5の銀冠の王弓・★4の銀紋の指輪と槍穂のお守り）。
            // 引いた結果の画面のまま開いても結果が出たままなので、いちど画面を閉じてから開く
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p castle 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p castle"},
            {"snap", null, "30", "p8g_banner_castle"},
            // 11月30日：10階の祈願（左の祈願の札が10になっても枠に収まる・★5の忘れじの鈴杖・★4の記憶灯の指輪と子守歌のお守り）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p throne 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p throne"},
            {"snap", null, "30", "p8g_banner_throne"},
            // 12月1日：11階の祈願（左の祈願の札が11になっても枠に収まる・★5の炉心の双刃・★4の掘削刃の指輪と転轍のお守り）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p mine 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p mine"},
            {"snap", null, "30", "p8g_banner_mine"},
            // 12月1日：12階の祈願（左の祈願の札が12になっても枠に収まる・★5の双炉の拳甲・★4の相槌の指輪と水盤のお守り）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p forge 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p forge"},
            {"snap", null, "30", "p8g_banner_forge"},
            // 12月1日：13階の祈願（左の祈願の札が13になっても枠に収まる・★5の索環の大魔導書・★4の目録の指輪と保全の札）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p archive 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p archive"},
            {"snap", null, "30", "p8g_banner_archive"},
            // 12月1日：14階の祈願（左の祈願の札が14になっても枠に収まる・★5の同心の大剣・★4の斉唱の指輪と名書きの白札）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p lab 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p lab"},
            {"snap", null, "30", "p8g_banner_lab"},
            // 12月1日：15階の祈願（左の祈願の札が15になっても枠に収まるか・★5の星結びの弓・★4の結び人の指輪とひとつ星のお守り）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p nexus 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p nexus"},
            {"snap", null, "30", "p8g_banner_nexus"},
            // 12月6日：16階の祈願（左の祈願の札が16になっても枠に収まるか・★5の風見の鈴杖・★4の比翼の指輪と綿雲のお守り）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p sky 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p sky"},
            {"snap", null, "30", "p8g_banner_sky"},
            // 12月7日：17階の祈願（左の祈願の札が17になっても枠に収まるか・★5の返り花の双刃・★4の押し花の指輪と忘れな草のお守り）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p garden 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p garden"},
            {"snap", null, "30", "p8g_banner_garden"},
            // 12月7日：18階の祈願（左の祈願の札が18になっても枠に収まるか・★5の誓痕の拳・★4の誓いの指輪と静けさの香袋）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p sanctum 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p sanctum"},
            {"snap", null, "30", "p8g_banner_sanctum"},
            // 12月7日：19階の祈願（祈願が19になったので、左の札を章ごとに分けた〈上の第1章〜第4章の札と、えらんだ章の階の札〉・★5の
            // 八路の大魔導書・★4の結節の指輪と守り灯のお守り）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p core 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p core"},
            {"snap", null, "30", "p8g_banner_core"},
            // 12月8日：20階の祈願「世界の祈願」（第4章の札に20階が入る・★5の虹環の誓剣・★4の分け灯の指輪と手灯のお守り・
            // 札の手に入れ方の行〈エピローグで10枚・16〜19階ボスの2回目から5枚〉）
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin gacha tokens @p world 10"},
            {"cmd", null, "20", "amemaru admin gacha open @p world"},
            {"snap", null, "30", "p8g_banner_world"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            // 第七の門鍵（お守りの枠）：左の腰に下がる翠の立方体と、まわりを回る細い環。広場の台に腰が隠れないよう、
            // 40ブロック上の空に小さな床を作って、その上で撮る（前と後ろ）
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "20", "execute as @p at @p run fill ~-4 ~39 ~-4 ~4 ~39 ~4 minecraft:smooth_stone"},
            {"cmd", null, "20", "execute as @p at @p run tp @s ~ ~40 ~ 180 0"},
            {"p8_charm", null, "10", "seventh_gate_key"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_f5_gate_key"},
            {"view", null, "5", "third"},
            {"snap", null, "20", "phase8_f5_gate_key_back"},
            // 11月28日：門鍵の固有スキル「認証」が働いている見た目（足もとの翠の環・状態のアイコン・盾の光）
            {"p8u_ward", null, "12", "on"},
            {"snap", null, "2", "p8u_gate_ward"},
            {"p8u_ward", null, "3", "-"},
            {"view", null, "5", "first"},
            {"p8_charm", null, "5", "-"},
            {"cmd", null, "10", "execute as @p at @p run tp @s ~ ~-40 ~"},
            {"screen", null, "10", "hold"},
        };
    }

    private static String[][] cityShots4() {
        return new String[][]{
            // ---- 11月25日：6階「凍結した村」（第2章のはじめ）。はじまりの場面（第2章の題）・村はずれの門・雪灯亭・凍った市場・
            // 教会の前・牧場・見張りの塔のオーロラ・6階の敵・熱の炉と結晶を運ぶ人・記憶の氷像が溶けて流れる「あの日」の場面・封印・
            // 雪の広場とオルド（氷柱・凝視・吹雪・呼び声・記憶の結晶を運んで渡す・3つ目で思い出す）・村長の毛皮・ロストが及んだ街
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "6"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor statues 6 reset"},
            // 11月25日：ここから先（6〜8階）は倒れない（HPは1まで）。ボスの技をつづけて写すと、途中で倒れて、あとの写真が
            // 「ダウン」と教会ばかりになっていた
            {"cmd", null, "5", "amemaru admin debug guard @p on"},
            {"cmd", null, "10", "amemaru admin floor tp 6 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f6_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 6 entrance @p"},
            {"snap", null, "60", "phase8_f6_entrance"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:312.5,17,566.5} 180 2"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f6_village_gate"},
            {"await_idle", null, "0"},
            {"cmd", null, "60", "amemaru admin floor tp 6 waypoint1 @p"},
            {"snap", null, "60", "phase8_f6_inn"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f6:312.5,17,404.5} 180 6"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f6_frozen_market"},
            {"await_idle", null, "0"},
            {"cmd", null, "60", "amemaru admin floor tp 6 waypoint3 @p"},
            {"snap", null, "60", "phase8_f6_chapel"},
            {"cmd", null, "60", "amemaru admin floor tp 6 waypoint4 @p"},
            {"snap", null, "60", "phase8_f6_pasture"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f6:431.5,32,117.5} 40 -14"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f6_aurora_lookout"},
            {"await_idle", null, "0"},
            // 6階の敵（市場の南の、何も建っていない広場 x296〜315・z411〜424 に並べ、南から見る。11月25日：前の場所は屋台の樽と柱で隠れた）
            {"cmd", null, "40", "amemaru admin floor tp 6 waypoint2 @p"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:frost_wolf {f6:298.5,17,412.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:statue_echo {f6:303.5,17,412.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:frost_bird {f6:308.5,18,412.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:frost_bear {f6:313.5,17,412.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:306.5,17,423.5} 180 6"},
            {"snap", null, "40", "phase8_f6_enemies"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_wolf,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:statue_echo,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_bird,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_bear,distance=..40]"},
            // 熱の炉（雪灯亭の暖炉）→ 熱の結晶を持って運ぶ（体のまわりに火の粉。足が遅い）→ 市場の記憶の氷像 → 溶けて「あの日」の場面
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:327.5,17,456.5} -90 10"},
            {"snap", null, "40", "phase8_f6_hearth"},
            {"p8_hold", null, "10", "heat_crystal"},
            {"view", null, "5", "third"},
            {"snap", null, "30", "phase8_f6_carry_heat"},
            {"view", null, "5", "first"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:303.5,17,392.5} 90 12"},
            {"snap", null, "40", "phase8_f6_memory_statue"},
            {"p8_hold", null, "5", "-"},
            {"cmd", null, "5", "amemaru admin floor statues 6 thaw market"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f6_memory_market"},
            {"await_idle", null, "0"},
            // 11月30日（6階の道中）：凍った大通り（近いがよく滑る）と屋根の道（遠いが霜狼は上がってこない）・猟師の雪室（隠し部屋）・
            // 記憶のかけらをくわえた凍て鳥・番小屋のたき火と村長の掲示板・市場の大灯籠の守り（防衛のできごと）
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:312.5,17,352.5} 180 8"},
            {"snap", null, "40", "phase8_f6_frozen_road"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:294.5,30,344.5} 180 12"},
            {"snap", null, "40", "phase8_f6_roof_walk"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:298.5,30,300.5} -90 18"},
            {"snap", null, "40", "phase8_f6_roof_bridge"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:47.5,17,155.5} 90 4"},
            {"snap", null, "40", "phase8_f6_cellar_mouth"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:30.5,17,155.5} 90 8"},
            {"snap", null, "40", "phase8_f6_cellar_room"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f6:26.5,17,155.5} 90 14"},
            {"snap_keep", null, "10", "phase8_f6_hunter_notes"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f6:416.5,16,278.5} 170 6"},
            {"cmd", null, "20", "execute in amemaru:tower positioned {f6:418.5,17,266.5} run amemaru admin route 6 summon memory_bird"},
            {"snap_keep", null, "10", "phase8_f6_memory_bird"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:309.5,17,177.5} 150 14"},
            {"snap", null, "40", "phase8_f6_gate_fire"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f6:318.5,17,175.5} 180 14"},
            {"snap_keep", null, "10", "phase8_f6_notice_board"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:330.5,17,398.5} 180 12"},
            {"cmd", null, "10", "amemaru admin route 6 start market_lamp"},
            {"snap_keep", null, "60", "phase8_f6_defense"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"snap_keep", null, "300", "phase8_f6_defense_mid"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_wolf,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_bird,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:statue_echo,distance=..40]"},
            // 氷像をすべて溶かし、名のある魔物も倒したことにして、雪の広場の封印へ
            {"cmd", null, "5", "amemaru admin floor statues 6 thaw"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "amemaru admin floor guardians 6 done @p"},
            {"cmd", null, "60", "amemaru admin floor tp 6 boss @p"},
            {"snap", null, "40", "phase8_f6_seal"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f6:312.5,17,120.5} 180 -6"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f6:312.5,17,114.5} 180 -8"},
            {"await_intro", null, "0", "phase8_f6_boss_intro"},
            {"p8_bossfx", null, "0", "f6"},
            {"snap", null, "60", "phase8_f6_boss"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f6:312.5,17,108.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 6 icicle"},
            {"await_mark", null, "2", "phase8_f6_boss_icicle"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f6:312.5,17,106.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 6 gaze"},
            {"await_mark", null, "5", "phase8_f6_boss_gaze"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f6:312.5,17,104.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 6 blizzard"},
            {"await_ground", null, "0", "phase8_f6_boss_blizzard"},
            {"snap", null, "50", "phase8_f6_boss_blizzard_storm"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss skill 6 call"},
            {"snap", null, "50", "phase8_f6_boss_call"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_wolf,distance=..80]"},
            // 記憶の結晶：西の家の台に現れる → 拾って運ぶ → オルドのそばへ → よろめく（受けるダメージが増える）。3つ目で思い出す
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss skill 6 memory"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f6:272.5,18,100.5} 90 18"},
            {"snap", null, "30", "phase8_f6_boss_crystal"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f6:268.5,18,100.5} 90 18"},
            {"cmd", null, "5", "execute in amemaru:tower run tp @p {f6:280.5,17,100.5} 90 6"},
            {"view", null, "5", "third"},
            {"snap", null, "20", "phase8_f6_boss_carry"},
            {"view", null, "5", "first"},
            {"cmd", null, "15", "execute in amemaru:tower at @e[type=amemaru:ordo,limit=1] run tp @p ~ ~ ~3 180 12"},
            {"snap_keep", null, "15", "phase8_f6_boss_open"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss skill 6 memory"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f6:356.5,18,100.5} -90 18"},
            {"cmd", null, "15", "execute in amemaru:tower at @e[type=amemaru:ordo,limit=1] run tp @p ~ ~ ~3 180 12"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss skill 6 memory"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f6:312.5,18,66.5} 180 18"},
            {"cmd", null, "15", "execute in amemaru:tower at @e[type=amemaru:ordo,limit=1] run tp @p ~ ~ ~4 180 18"},
            {"snap_keep", null, "30", "phase8_f6_boss_remember"},
            {"snap_keep", null, "80", "phase8_f6_boss_thanks"},
            {"snap_keep", null, "100", "phase8_f6_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f6_boss_title"},
            {"await_idle", null, "0"},
            // 村長の毛皮（オルドのレア。頭・胴・脚・足の一式。一式で「寒さに強い」）と、ロストが及んだ街（白い灰が降る。バルドが忘れている）
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:mayor_fur_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:mayor_fur_coat"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:mayor_fur_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:mayor_fur_boots"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"p6_front", null, "10"},
            {"snap", null, "40", "phase8_f6_mayor_fur"},
            {"p8_tooltip", null, "10", "worn"},
            {"snap", null, "10", "phase8_f6_mayor_fur_tooltip"},
            {"p8_tooltip", null, "5", "-"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "80", "tp @p {at:4.5,4,-158.5} 180 4"},
            {"snap", null, "40", "phase8_f6_town_lost"},
            {"p6g_talk", null, "10", "bard"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase8_f6_bard_forgot"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "10", "amemaru admin flag remove amemaru:ch2/lost_in_town"},
            {"screen", null, "10", "hold"},
            // ---- 11月25日：7階「氷の森林」。はじまりの場面（7階の題。リリアが忘れる）・鏡の木立・光の迷路（鏡の向きを真上から・
            // 光の泉の前から。解くと鏡が回り、光が受け石に届き、氷の門が開く）・7階の敵（写し身はこちらの姿を写し、名前が？？？）・
            // ロスト状態「薄れ」（画面のふちの白いざらつき）・森林監視所の跡・合言葉の扉（扉の前で言う）・鏡の湖とリフレクタ
            // （鏡爪・鏡片の雨・屈折の光・乱反射・鏡写し＝写し身。写し身をすべて倒すと鏡の守りが割れる）・鏡氷の短剣・忘れたリリア
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "7"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor lights 7 reset"},
            {"cmd", null, "10", "amemaru admin floor passphrase 7 reset @p"},
            {"cmd", null, "10", "amemaru admin floor tp 7 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f7_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 7 entrance @p"},
            {"snap", null, "60", "phase8_f7_entrance"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:336.5,17,578.5} 180 2"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f7_mirror_grove"},
            {"await_idle", null, "0"},
            // 入口の鏡の庭：真上から（上が北。鏡の「／」「＼」と、光の道の火花）→ 光の泉の前から鏡を見る → 解く（鏡が回る）
            // 真上から写すときは、観戦（落ちない。落ちて倒れると、あとの写真がダウンになっていた）
            {"cmd", null, "5", "gamemode spectator @p"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f7:335.5,34,532.5} 180 90"},
            {"snap", null, "40", "phase8_f7_light_maze_top"},
            {"cmd", null, "5", "gamemode adventure @p"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:329.5,17,539.5} -153 14"},
            {"snap", null, "40", "phase8_f7_mirror"},
            {"cmd", null, "10", "amemaru admin floor lights 7 solve entry"},
            {"cmd", null, "5", "gamemode spectator @p"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f7:335.5,34,532.5} 180 90"},
            {"snap", null, "40", "phase8_f7_light_solved_top"},
            {"cmd", null, "5", "gamemode adventure @p"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:336.5,17,512.5} 180 -4"},
            {"snap", null, "40", "phase8_f7_gate_open"},
            // 7階の敵（分かれ道の北に並べ、南から見る。写し身は、近くの人＝こちらの姿を写す）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:336.5,17,484.5} 180 4"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:mimic {f7:330.5,17,475.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:ice_stag {f7:334.5,17,475.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:icicle_bat {f7:338.5,19,475.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:blizzard_spirit {f7:342.5,18,475.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:336.5,17,484.5} 180 4"},
            {"snap", null, "40", "phase8_f7_enemies"},
            // ロスト状態「薄れ」：画面のふちが白くざらつき、仲間の名前が？？？に見える
            {"cmd", null, "5", "effect give @p amemaru:lost_fade 30 0"},
            {"snap", null, "30", "phase8_f7_lost_fade"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_fade"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:mimic,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:ice_stag,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:icicle_bat,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:blizzard_spirit,distance=..40]"},
            // 森林監視所の跡（古代記録の書見台）
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f7:336.5,17,250.5} 180 8"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f7_watch_station"},
            {"await_idle", null, "0"},
            // 11月30日（7階の道中）：鏡の近道の庭（解くと崖2の真ん中の門が開くが、写し身が出る）・監視所のたき火・監視所の灯の守り
            // （防衛のできごと）・鏡の番人の碑・滝守りの隠れ間（凍った滝の割れ目の奥）・鏡のかけらを抱えたつらら蝙蝠（追跡）
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:336.5,17,346.5} 180 10"},
            {"snap", null, "40", "phase8_f7_shortcut_garden"},
            {"cmd", null, "5", "amemaru admin floor lights 7 solve shortcut"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f7:336.5,17,328.5} 180 6"},
            {"snap", null, "20", "phase8_f7_shortcut_mimics"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:mimic,distance=..60]"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:336.5,17,314.5} 180 2"},
            {"snap", null, "40", "phase8_f7_middle_gate"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:334.5,17,251.5} 153 20"},
            {"snap", null, "40", "phase8_f7_station_fire"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:346.5,17,278.5} 180 12"},
            {"cmd", null, "10", "amemaru admin route 7 start station_lamp"},
            {"snap_keep", null, "60", "phase8_f7_defense"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"snap_keep", null, "300", "phase8_f7_defense_mid"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:ice_stag,distance=..50]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:icicle_bat,distance=..50]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:mimic,distance=..50]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:blizzard_spirit,distance=..50]"},
            {"await_idle", null, "0"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f7:330.5,17,195.5} 180 14"},
            {"snap_keep", null, "10", "phase8_f7_keeper_tablet"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f7:590.5,17,432.5} -90 4"},
            {"cmd", null, "20", "execute in amemaru:tower run kill @e[type=amemaru:blizzard_spirit,distance=..40]"},
            {"snap", null, "20", "phase8_f7_falls_crack"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:601.5,17,432.5} -90 10"},
            {"snap", null, "40", "phase8_f7_falls_room"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f7:603.5,17,432.5} -90 14"},
            {"snap_keep", null, "10", "phase8_f7_falls_notes"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f7:304.5,17,455.5} 122 6"},
            {"cmd", null, "20", "execute in amemaru:tower positioned {f7:296.5,17,450.5} run amemaru admin route 7 summon mirror_bat"},
            {"snap_keep", null, "10", "phase8_f7_mirror_bat"},
            {"await_idle", null, "0"},
            // 光の迷路をすべて解き、名のある魔物も倒したことにして、合言葉の扉の前へ。扉の前で合言葉を言う（ひとりなら、ひとりで）
            {"cmd", null, "5", "amemaru admin floor lights 7 solve"},
            {"cmd", null, "5", "amemaru admin floor guardians 7 done @p"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f7:336.5,17,186.5} 180 2"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f7_passphrase_door"},
            {"await_idle", null, "0"},
            {"p8_say", null, "20", "しろいはな"},
            {"snap", null, "30", "phase8_f7_passphrase_open"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f7:336.5,17,134.5} 180 -4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f7:336.5,17,126.5} 180 -4"},
            {"await_intro", null, "0", "phase8_f7_boss_intro"},
            {"p8_bossfx", null, "0", "f7"},
            {"snap", null, "60", "phase8_f7_boss"},
            // 11月30日：湖のプリズム（右クリックで向きを変え、光を鏡像獣に当て続けると、鏡の鎧が割れる）。プリズムの後ろから湖を見る
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f7:314.5,17,142.5} -146 6"},
            {"snap", null, "30", "phase8_f7_boss_prisms"},
            {"cmd", null, "0", "amemaru admin boss skill 7 prism_aim"},
            {"snap", null, "20", "phase8_f7_boss_prism_beams"},
            {"cmd", null, "5", "amemaru admin boss skill 7 prism_break"},
            {"snap", null, "20", "phase8_f7_boss_armor_break"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f7:336.5,17,109.5} 180 14"},
            {"cmd", null, "0", "amemaru admin boss skill 7 claw"},
            {"await_mark", null, "2", "phase8_f7_boss_claw"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f7:336.5,17,118.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 7 shards"},
            {"await_mark", null, "2", "phase8_f7_boss_shards"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f7:336.5,17,116.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 7 prism"},
            {"await_mark", null, "5", "phase8_f7_boss_prism"},
            {"cmd", null, "50", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f7:336.5,17,114.5} 180 24"},
            {"cmd", null, "0", "amemaru admin boss skill 7 scatter"},
            {"await_ground", null, "0", "phase8_f7_boss_scatter"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 鏡写し：こちらの写し身が立ち上がる（名前は？？？・氷の色）。写し身をすべて倒すと、鏡の守りが割れる（攻めどき）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f7:336.5,17,116.5} 180 8"},
            {"cmd", null, "0", "amemaru admin boss skill 7 mirror"},
            {"snap", null, "70", "phase8_f7_boss_mirror"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:mimic,distance=..80]"},
            {"snap", null, "20", "phase8_f7_boss_open"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_fade"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 11月28日：参加者全員を狙う大技（金の円へ逃げこむ形・鏡像獣のそばの金の円へ寄る形）。上から写す
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f7:336.5,17,116.5} 180 10"},
            {"cmd", null, "8", "amemaru admin boss skill 7 nova_safe"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f7:336.5,40,113.5} 180 90"},
            {"snap", null, "2", "p8p_f7_nova_safe"},
            {"cmd", null, "100", "amemaru admin debug vitals @a 100 100"},
            // 上から落ちる間に大技に打たれた分を戻してから、次の形を写す（HPが減ったままの写真にしない）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f7:336.5,17,124.5} 180 10"},
            {"cmd", null, "8", "amemaru admin boss skill 7 nova_in"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f7:336.5,40,116.5} 180 90"},
            {"snap", null, "2", "p8p_f7_nova_in"},
            {"cmd", null, "100", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "kill @e[type=amemaru:reflecta]"},
            {"snap_keep", null, "100", "phase8_f7_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f7_boss_title"},
            {"await_idle", null, "0"},
            // 鏡氷の短剣（リフレクタのレア。双短剣なので両手に1本ずつ）と、プレイヤーを忘れたリリア（ギルドの受付）
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"p8_hold", null, "20", "mirror_ice_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_f7_daggers"},
            {"p8_hold", null, "5", "-"},
            {"view", null, "5", "first"},
            // リリアはギルドの受付（話せるのは近くだけなので、受付の前へ）
            {"cmd", null, "60", "tp @p {at:23.5,3,-78.5} -90 5"},
            {"p6g_talk", null, "10", "lilia"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase8_f7_lilia_forgot"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "10", "amemaru admin flag remove amemaru:ch2/lilia_forgot"},
            {"screen", null, "10", "hold"},
            // ---- 11月25日：8階「沈黙の湖」。はじまりの場面（8階の題）・音のない湖（入口から）・沈んだ峡谷と石橋・入江の歌の碑と鐘・
            // 鐘を鳴らすと石橋が浮かぶ・氷の上の8階の敵と氷の下の無音の大魚の影・ロスト状態「静寂」「断線」・湖の歌の碑・湖の鐘を
            // 鳴らすと音が戻る（場面）・祠の氷のふたが開く・湖底の祠（石板・最後の歌い手の氷像・灯籠）・湖心とムーネ（氷の下の影。
            // はね上げ・髭払い・尾打ち・静寂の帳・断ち波）・湖主の髭弓
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "8"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor bells 8 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 8 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f8_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 8 entrance @p"},
            {"snap", null, "60", "phase8_f8_entrance"},
            // 沈んだ峡谷（物語の場所）：水の中に、沈んだ石橋の柱
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:360.5,25,630.5} 180 30"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f8_gorge"},
            {"await_idle", null, "0"},
            // 入江（物語の場所）と、入江の歌の碑
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:332.5,26,666.5} 180 12"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f8_cove"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_crane,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:voice_eater,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:fog_wraith,distance=..40]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f8:332.5,26,666.5} 180 12"},
            {"snap", null, "40", "phase8_f8_cove_stele"},
            // 11月30日（8階の道中）：舟守りの床下の部屋（朽ちた舟小屋の中の段を下りる。隠し部屋）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:278.5,25,660.5} 0 35"},
            {"snap", null, "40", "phase8_f8_cellar_stairs"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:278.5,20,669.5} 0 10"},
            {"snap", null, "40", "phase8_f8_cellar_room"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f8:278.5,20,673.5} 0 14"},
            {"snap_keep", null, "10", "phase8_f8_cellar_notes"},
            {"await_idle", null, "0"},
            // 入江の鐘を鳴らしきると、石橋が浮かぶ（裂け目の北から、南を見る）
            {"cmd", null, "10", "amemaru admin floor bells 8 solve cove"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:360.5,25,598.5} 0 18"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"snap", null, "40", "phase8_f8_bridge_raised"},
            // 11月30日（8階の道中）：薄氷の原（南東の大きな薄氷）・釣り人たちの灯の守り（防衛のできごと）・声石を抱えた声喰い（追跡）・
            // 声の洞の鳴り石（千声喰いがむせる）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:392.5,25,594.5} -118 8"},
            {"snap", null, "40", "phase8_f8_thin_field"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:432.5,25,526.5} 180 12"},
            {"cmd", null, "10", "amemaru admin route 8 start fisher_lamp"},
            {"snap_keep", null, "60", "phase8_f8_defense"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"snap_keep", null, "300", "phase8_f8_defense_mid"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_crane,distance=..50]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:voice_eater,distance=..50]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:fog_wraith,distance=..50]"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_silence"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_sever"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f8:508.5,25,414.5} 135 6"},
            {"cmd", null, "20", "execute in amemaru:tower positioned {f8:520.5,25,404.5} run amemaru admin route 8 summon voice_thief"},
            {"snap_keep", null, "10", "phase8_f8_voice_thief"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f8:671.5,25,425.5} -90 8"},
            {"cmd", null, "20", "execute in amemaru:tower run kill @e[type=amemaru:voice_eater,distance=..40]"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_silence"},
            {"snap", null, "20", "phase8_f8_grotto_stones"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // 8階の敵（氷の上に並べ、南から見る。無音の大魚は氷の下の影）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:362.5,25,557.5} 180 10"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:frost_crane {f8:356.5,25,548.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:voice_eater {f8:360.5,26.5,548.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:fog_wraith {f8:364.5,25.5,548.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:silent_fish {f8:368.5,22.5,549.5} {Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:362.5,25,557.5} 180 10"},
            {"snap", null, "40", "phase8_f8_enemies"},
            // ロスト状態「静寂」（ボスの帳＝強さ1：予兆・技の名前・パーティの表示も消える）と「断線」
            {"cmd", null, "5", "effect give @p amemaru:lost_silence 30 1"},
            {"snap", null, "30", "phase8_f8_lost_silence"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_silence"},
            {"cmd", null, "5", "effect give @p amemaru:lost_sever 30 0"},
            {"snap", null, "30", "phase8_f8_lost_sever"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_sever"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:frost_crane,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:voice_eater,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:fog_wraith,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run kill @e[type=amemaru:silent_fish,distance=..40]"},
            // 湖の歌の碑（小島）
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f8:360.5,28,433.5} 180 8"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"snap", null, "40", "phase8_f8_stele"},
            // 11月30日：碑の島のたき火（休み処）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:358.5,28,436.5} 135 25"},
            {"snap", null, "40", "phase8_f8_stele_fire"},
            // 湖の鐘を鳴らしきると、音が戻る（場面）。祠の氷のふたが開く
            {"cmd", null, "5", "amemaru admin floor bells 8 solve"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f8_sound_returns"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "gamemode spectator @p"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:360.5,40,322.5} 180 32"},
            {"snap", null, "40", "phase8_f8_shrine_open"},
            {"cmd", null, "5", "gamemode adventure @p"},
            // 湖底の祠（物語の場所）：古代記録の石板・最後の歌い手の氷像・祠の灯籠
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f8:360.5,9,281.5} 180 6"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f8_shrine"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f8:360.5,9,281.5} 180 6"},
            {"snap", null, "40", "phase8_f8_shrine_hall"},
            // 名のある魔物も倒したことにして、湖心へ（ムーネは氷の下の大きな影）
            {"cmd", null, "5", "amemaru admin floor guardians 8 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // 11月30日：鳴り石の碑（湖心の南の岸の口。ボスの部屋の手前）
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f8:355.5,25,174.5} 180 14"},
            {"snap_keep", null, "10", "phase8_f8_keeper_tablet"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f8:360.5,25,170.5} 180 6"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f8:360.5,25,158.5} 180 6"},
            {"await_intro", null, "0", "phase8_f8_boss_intro"},
            {"p8_bossfx", null, "0", "f8"},
            {"snap", null, "60", "phase8_f8_boss"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f8:360.5,25,140.5} 180 18"},
            {"cmd", null, "0", "amemaru admin boss skill 8 rise"},
            {"await_ground", null, "0", "phase8_f8_boss_rise"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f8:360.5,25,140.5} 180 18"},
            {"cmd", null, "0", "amemaru admin boss skill 8 sweep"},
            {"await_mark", null, "5", "phase8_f8_boss_sweep"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f8:360.5,25,141.5} 180 18"},
            {"cmd", null, "0", "amemaru admin boss skill 8 tail"},
            {"await_mark", null, "3", "phase8_f8_boss_tail"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 11月30日：帳の外で鳴り石を鳴らすと、湖主を呼び上げられる（そのかわり、次の帳が早く来る）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f8:360.5,25,141.5} 180 14"},
            {"cmd", null, "0", "amemaru admin boss skill 8 call"},
            {"snap", null, "30", "phase8_f8_boss_call"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 静寂の帳：画面の表示が消える。鳴り石を2つ鳴らすと破れる（攻めどき）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f8:360.5,25,141.5} 180 14"},
            {"cmd", null, "0", "amemaru admin boss skill 8 veil"},
            {"snap", null, "70", "phase8_f8_boss_veil"},
            {"cmd", null, "5", "amemaru admin boss skill 8 veil_end"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_silence"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f8:360.5,25,150.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 8 wave"},
            {"await_ground", null, "0", "phase8_f8_boss_wave"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_sever"},
            {"cmd", null, "5", "kill @e[type=amemaru:mune]"},
            {"snap_keep", null, "100", "phase8_f8_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f8_boss_title"},
            {"await_idle", null, "0"},
            // 湖主の髭弓（ムーネのレア。弦が光るひげ）
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"p8_hold", null, "20", "lake_lord_whisker_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_f8_bow"},
            {"p8_hold", null, "5", "-"},
            {"view", null, "5", "first"},
        };
    }

    private static String[][] cityShots5() {
        return new String[][]{
            // ---- 11月28日：9階「氷結した王城」。はじまりの場面（9階の題）・入口・外庭の凍った兵士の隊列（物語の場所）・大広間の
            // 顔のない肖像画と建国の碑・組を戻すと名前が戻る（金の名札）・9階の敵（像の近衛兵と目を覚ました近衛兵・氷の騎兵・霜蹄の旗手・
            // 書架霊・綴じ手・霜の猟犬・忘れられた侍女）・肖像の回廊と女王の肖像・隠し部屋「女王の書斎」と書簡・近衛の間と
            // ヴァルグリム（盾の誓いの鎖・槍の突き・氷槍の列・近衛の行進・誓いが崩れる・大技）・近衛の誓盾・団員の名前を忘れたガルド
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "9"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor lineage 9 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 9 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f9_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 9 entrance @p"},
            {"snap", null, "60", "phase8_f9_entrance"},
            // 外庭の凍った兵士の隊列（物語の場所）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:384.5,31,549.5} 180 6"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f9_soldiers"},
            {"await_idle", null, "0"},
            // 11月28日：コマンドはサーバーとして（世界の出現地点で）打つので、distance はプレイヤーの所から数える（execute at @p）。前の「execute in」だけでは、9階の敵に届いていなかった（近衛長の部下が倒れず、崩れの写真が撮れなかった）
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frozen_guard,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frost_hound,distance=..60]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 大広間の顔のない肖像画（初代の王）と、組を戻したあと（金の名札・霜が溶けた絵）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:355.5,31,366.5} 90 -20"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_maid,distance=..40]"},
            {"snap", null, "40", "phase8_f9_portrait_blank"},
            {"cmd", null, "10", "amemaru admin floor lineage 9 solve founding"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f9:355.5,31,366.5} 90 -20"},
            {"snap", null, "40", "phase8_f9_portrait_named"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f9:384.5,31,347.5} 180 10"},
            {"snap", null, "40", "phase8_f9_stele"},
            // 9階の敵（大広間に並べ、南から見る）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:384.5,31,412.5} 180 8"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:frozen_guard {f9:376.5,31,402.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:frozen_guard {f9:379.5,31,402.5} {NoAI:1b,Rotation:[0f,0f],Dormant:0b}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:ice_cavalry {f9:384.5,31,400.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:shelf_wraith {f9:389.5,33.5,402.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:frost_hound {f9:392.5,31,404.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:forgotten_maid {f9:395.5,31,403.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:385.5,31,410.5} 180 10"},
            {"snap", null, "40", "phase8_f9_enemies"},
            // 名のある魔物：霜蹄の旗手（背に旗）と綴じ手（胸の前に本）
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ice_cavalry,distance=..40]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:shelf_wraith,distance=..40]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:ice_cavalry {f9:381.5,31,401.5} "
                    + "{NoAI:1b,Rotation:[20f,0f],Amemaru:{variant:\"amemaru:ice_cavalry_bearer\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:shelf_wraith {f9:389.5,33.5,402.5} "
                    + "{NoAI:1b,Rotation:[-20f,0f],Amemaru:{variant:\"amemaru:shelf_wraith_binder\"}}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:385.5,31,410.5} 180 10"},
            {"snap", null, "40", "phase8_f9_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frozen_guard,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ice_cavalry,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:shelf_wraith,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frost_hound,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_maid,distance=..60]"},
            // 11月30日（9階の道中）：綴じ手の綴じ糸（戦いが始まると頁を2枚呼び、白い糸でつなぐ）と、頁を倒して糸が切れたときの「ほどけ」
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:shelf_wraith {f9:384.5,33.5,398.5} "
                    + "{Rotation:[0f,0f],Amemaru:{variant:\"amemaru:shelf_wraith_binder\"}}"},
            {"cmd", null, "80", "execute in amemaru:tower run tp @p {f9:384.5,31,410.5} 180 6"},
            {"snap", null, "20", "phase8_f9_binder_threads"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:shelf_wraith,distance=..60,nbt={Amemaru:{variant:\"amemaru:shelf_wraith_page\"}}]"},
            {"snap", null, "15", "phase8_f9_binder_unbound"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:shelf_wraith,distance=..60]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_fade"},
            // 肖像の回廊と女王の肖像（系譜がすべて戻ったあと）。女王の名を呼ぶと、隠し扉が開く（書斎の書簡）
            {"cmd", null, "10", "amemaru admin floor lineage 9 solve all"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:476.5,41,244.5} -90 -6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:shelf_wraith,distance=..40]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"snap", null, "40", "phase8_f9_queen_portrait"},
            {"cmd", null, "10", "amemaru admin floor lineage 9 queen"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f9:505.5,41,266.5} 180 18"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f9_study"},
            {"await_idle", null, "0"},
            // 11月30日（9階の道中）：女王の抜け道（書斎の東の壁の書棚の戸・段・近衛長の控えの間と覚え書き・南の戸の外）
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f9:514.5,41,267.5} -90 8"},
            {"snap", null, "30", "phase8_f9_passage_latch"},
            {"cmd", null, "10", "amemaru admin floor lineage 9 passage"},
            {"snap", null, "30", "phase8_f9_passage_door"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f9:522.5,41,267.5} 0 34"},
            {"snap", null, "30", "phase8_f9_passage_stairs"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f9:524.5,31,282.5} 0 10"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f9_passage_room"},
            {"await_idle", null, "0"},
            {"cmd", null, "60", "execute in amemaru:tower run tp @p {f9:525.5,31,288.5} -90 14"},
            {"snap_keep", null, "10", "phase8_f9_passage_notes"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:527.5,31,302.5} 160 4"},
            {"snap", null, "30", "phase8_f9_passage_outside"},
            // 前廊の暖炉（休み処）と、近衛の碑（本線。封印の西）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:381.5,41,281.5} 90 12"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frozen_guard,distance=..30]"},
            {"snap", null, "30", "phase8_f9_hearth"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:379.5,41,237.5} 180 14"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:shelf_wraith,distance=..40]"},
            {"snap_keep", null, "10", "phase8_f9_guard_tablet"},
            {"await_idle", null, "0"},
            // 庭園の灯の守り（防衛のできごと）・封蝋をくわえた霜の猟犬（追跡）・古い犬小屋・北西の塔の上の奥の宝箱
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:666.5,31,493.5} 180 12"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_maid,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frost_hound,distance=..60]"},
            {"cmd", null, "10", "amemaru admin route 9 start garden_lamp"},
            {"snap_keep", null, "60", "phase8_f9_defense"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"snap_keep", null, "300", "phase8_f9_defense_mid"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frost_hound,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_maid,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ice_cavalry,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:shelf_wraith,distance=..60]"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_fade"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f9:631.5,31,517.5} 0 8"},
            {"cmd", null, "20", "execute in amemaru:tower positioned {f9:631.5,31,529.5} run amemaru admin route 9 summon seal_thief"},
            {"snap_keep", null, "10", "phase8_f9_seal_thief"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frost_hound,distance=..60]"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:586.5,31,530.5} -90 10"},
            {"snap", null, "30", "phase8_f9_hound_den"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:248.5,67,236.5} -120 18"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frozen_guard,distance=..30]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frost_hound,distance=..30]"},
            {"snap", null, "30", "phase8_f9_deep_chest"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // 近衛の間：ヴァルグリムと4人の近衛（盾の誓いの青い鎖）
            {"cmd", null, "5", "amemaru admin floor guardians 9 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:384.5,31,188.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f9:384.5,31,160.5} 180 6"},
            {"await_intro", null, "0", "phase8_f9_boss_intro"},
            {"p8_bossfx", null, "0", "f9"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            // 11月28日：前の写真は、近すぎて近衛長の体で画面がふさがり、行進で倒れて（ダウン）あとの写真が撮れなかった。
            // 技は、ゆっくり落ちながら近衛長の斜め上から写し、行進は帯の外へよけてからHPを戻す
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 200 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f9:384.5,35,150.5} 180 10"},
            {"snap", null, "20", "phase8_f9_boss"},
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f9:384.5,31,140.5} 180 16"},
            {"cmd", null, "0", "amemaru admin boss skill 9 thrust"},
            {"cmd", null, "1", "execute at @e[type=amemaru:valgrim,limit=1] run tp @p ~5 ~6 ~11 facing entity @e[type=amemaru:valgrim,limit=1] feet"},
            {"await_mark", null, "2", "phase8_f9_boss_thrust"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f9:384.5,31,146.5} 180 16"},
            {"cmd", null, "0", "amemaru admin boss skill 9 spears"},
            {"await_ground", null, "0", "phase8_f9_boss_spears"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f9:384.5,31,150.5} 180 14"},
            {"cmd", null, "0", "amemaru admin boss skill 9 march"},
            {"cmd", null, "1", "execute at @e[type=amemaru:valgrim,limit=1] run tp @p ~10 ~8 ~16 facing entity @e[type=amemaru:valgrim,limit=1] feet"},
            {"await_mark", null, "2", "phase8_f9_boss_march"},
            // 行進の帯（幅12）の外へよけて、帯が通りすぎるのを待つ
            {"cmd", null, "2", "execute at @e[type=amemaru:valgrim,limit=1] run tp @p ~20 ~8 ~2 facing entity @e[type=amemaru:valgrim,limit=1] feet"},
            {"cmd", null, "90", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            // 11月30日：部下を引き離す手段（縫い止めで鎖が細くなる）と、行進を止める（構えの間に隊列の半分に足払い→近衛長が崩れる）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f9:384.5,31,150.5} 180 10"},
            {"cmd", null, "40", "amemaru admin boss skill 9 pin"},
            {"cmd", null, "2", "execute at @e[type=amemaru:valgrim,limit=1] run tp @p ~6 ~5 ~10 facing entity @e[type=amemaru:valgrim,limit=1] feet"},
            {"snap", null, "10", "phase8_f9_boss_pinned"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f9:384.5,31,150.5} 180 10"},
            {"cmd", null, "2", "amemaru admin boss skill 9 march"},
            {"cmd", null, "10", "amemaru admin boss skill 9 trip"},
            {"cmd", null, "2", "amemaru admin boss skill 9 trip"},
            {"cmd", null, "2", "execute at @e[type=amemaru:valgrim,limit=1] run tp @p ~6 ~5 ~10 facing entity @e[type=amemaru:valgrim,limit=1] feet"},
            {"snap", null, "20", "phase8_f9_boss_march_stop"},
            // 崩れ（8秒）と、立ち上がってからまた崩れない間（6秒）が過ぎるのを待つ（次の写真で、部下を倒して崩す）
            {"cmd", null, "300", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            // 部下を倒すと、盾の誓いが切れて近衛長が崩れる（攻めどき）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f9:384.5,31,150.5} 180 10"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:frozen_guard,distance=..80]"},
            {"cmd", null, "2", "execute at @e[type=amemaru:valgrim,limit=1] run tp @p ~5 ~4 ~9 facing entity @e[type=amemaru:valgrim,limit=1] feet"},
            {"snap", null, "40", "phase8_f9_boss_crumble"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            // 大技（部屋の金の円）：部屋のまん中の上から、真下を写す
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f9:384.5,31,150.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 9 nova_safe"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f9:384.5,54,152.5} 180 90"},
            {"await_ground", null, "30", "phase8_f9_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            // 床に下りてから、ゆっくり落ちるのをやめる（高い所でやめると、落ちて倒れる）
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f9:384.5,31,160.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "kill @e[type=amemaru:valgrim]"},
            {"snap_keep", null, "100", "phase8_f9_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f9_boss_title"},
            {"await_idle", null, "0"},
            // 近衛の誓盾（ヴァルグリムのレア）と、団員の名前を忘れたガルド（ギルドの奥）
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"p8_hold", null, "20", "royal_oath_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_f9_shield"},
            {"p8_hold", null, "5", "-"},
            {"view", null, "5", "first"},
            // 5日目の昇格式と騎士団の遺品の会話（CI では、まだ聞いていない）は、済んだことにしてから話しかける
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/promotion_ceremony_done @p"},
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/gard_expedition_told @p"},
            {"cmd", null, "60", "tp @p {at:23.5,3,-82.5} -90 5"},
            {"p6g_talk", null, "10", "gard"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase8_f9_gard_forgot"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "10", "amemaru admin flag remove amemaru:ch2/gard_forgot"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/promotion_ceremony_done @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/gard_expedition_told @p"},
            {"screen", null, "10", "hold"},
            // 11月29日：クリエイティブの6つのタブ（名前・数と、中身の先頭の品）と、キャンディー（説明文・食べたあとの効き目の印）
            {"p8_tabs", null, "20", "open"},
            {"snap_keep", null, "10", "p8q_creative_tabs"},
            {"p8_tabs", null, "5", "-"},
            {"screen", null, "5", "hold"},
            {"p8_tips", null, "20", "candy_strength"},
            {"snap_keep", null, "10", "p8q_candy_tooltips"},
            {"p8_tips", null, "5", "-"},
            {"screen", null, "5", "hold"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"view", null, "5", "first"},
            {"p8_eat", null, "20", "candy_strength"},
            {"snap", null, "20", "p8q_candy_buff"},
            {"cmd", null, "5", "effect clear @p"},
            {"screen", null, "10", "hold"},
        };
    }

    private static String[][] cityShots6() {
        return new String[][]{
            // ---- 11月30日：10階「忘却の玉座」。はじまりの場面（10階の題）・入口・参道の記憶の灯（ひとりで8秒そばに立つと、ともって
            // 氷の扉が開く）・忘れられた街・白紙の灯と王女の部屋・凍った庭園と氷華のつぼみ・侍従の回廊と温もりの灯の台・10階の敵と名のある
            // 魔物・三つの灯の広場と忘却の大門・前庭・玉座の間と忘却の女王（氷の扇・氷槍の帯・忘却の刻印・吹雪・全忘却（白い画面と
            // 玉座の前の記憶の灯。灯をともして耐えると冠が砕ける）・凍らせてあげる（氷像）・侍従を呼ぶ・大技）・通信の装置・
            // イゼルナの雫（首飾り）・名前を思い出したガルド
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "10"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor lamps 10 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 10 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f10_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 10 entrance @p"},
            {"snap", null, "60", "phase8_f10_entrance"},
            // 参道の記憶の灯（消えている）と、閉じた氷の扉
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,493.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ice_bud,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_eater,distance=..48]"},
            {"snap", null, "30", "phase8_f10_lamp_unlit"},
            // ひとりで灯のそばに立つ（8秒）：灯がともり、氷の扉が開く
            {"cmd", null, "200", "execute in amemaru:tower run tp @p {f10:290.5,31,483.5} 168 4"},
            {"snap", null, "10", "phase8_f10_lamp_lit"},
            // 忘れられた街（物語の場所）と、白紙の灯・王女の部屋（灯をともすと、白い壁が開く）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:116.5,31,404.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_eater,distance=..48]"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f10_town"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:93.5,31,349.5} 180 10"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..30]"},
            {"snap", null, "30", "phase8_f10_blank_wall"},
            {"cmd", null, "200", "execute in amemaru:tower run tp @p {f10:95.5,31,342.5} 170 8"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:93.5,31,327.5} 180 8"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f10_princess"},
            {"await_idle", null, "0"},
            // 凍った庭園（物語の場所）と、氷華のつぼみ（そばに来るとひらきはじめ、ひらききると弾ける）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:445.5,31,446.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ice_bud,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_eater,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..48]"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f10_garden"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "45", "execute in amemaru:tower run summon amemaru:ice_bud {f10:445.5,31,442.5} {Rotation:[0f,0f]}"},
            {"snap", null, "5", "phase8_f10_bud_bloom"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ice_bud,distance=..20]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 侍従の回廊（物語の場所）と、侍従長のそばの温もりの灯の台。温もりの灯を持つ（運ぶ間は足が遅い）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,338.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..48]"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f10_cloister"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:272.5,31,322.5} 180 20"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..30]"},
            {"snap", null, "30", "phase8_f10_brazier"},
            {"cmd", null, "5", "amemaru admin floor lantern @p"},
            {"p8_hold", null, "20", "warmth_lantern"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_f10_lantern"},
            {"p8_hold", null, "5", "-"},
            {"cmd", null, "5", "clear @p amemaru:warmth_lantern"},
            {"view", null, "5", "first"},
            // 三つの灯の広場（物語の場所。まん中の灯）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,262.5} 180 4"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f10_plaza"},
            {"await_idle", null, "0"},
            // 10階の敵（三つの灯の広場に並べ、南から見る）と、名のある魔物（侍従長・大食らい）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,284.5} 180 8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_eater,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ice_bud,distance=..60]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:forgotten_attendant {f10:282.5,31,274.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:ice_bud {f10:288.5,31,273.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:memory_eater {f10:294.5,31,274.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,284.5} 180 8"},
            {"snap", null, "30", "phase8_f10_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_eater,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ice_bud,distance=..60]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:forgotten_attendant {f10:284.5,31,274.5} "
                    + "{NoAI:1b,Rotation:[20f,0f],Amemaru:{variant:\"amemaru:forgotten_attendant_head\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:memory_eater {f10:292.5,31,274.5} "
                    + "{NoAI:1b,Rotation:[-20f,0f],Amemaru:{variant:\"amemaru:memory_eater_glutton\"}}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,284.5} 180 8"},
            {"snap", null, "30", "phase8_f10_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_eater,distance=..60]"},
            // 忘却の大門（閉じている）。記憶の灯がそろうと、大門が開く
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,182.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_eater,distance=..48]"},
            {"snap", null, "30", "phase8_f10_gate_closed"},
            {"cmd", null, "40", "amemaru admin floor lamps 10 solve"},
            {"snap", null, "30", "phase8_f10_gate_open"},
            // 前庭（物語の場所）と、女王の碑
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,152.5} 180 4"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f10_forecourt"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:326.5,31,144.5} 180 18"},
            {"snap", null, "30", "phase8_f10_queen_stele"},
            // 玉座の間：忘却の女王（玉座と一体のドレス・記憶の冠・背のオーロラ。レイドのボスは2.5倍の大きさ）
            {"cmd", null, "5", "amemaru admin floor guardians 10 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,124.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f10:288.5,31,102.5} 180 6"},
            {"await_intro", null, "0", "phase8_f10_boss_intro"},
            {"p8_bossfx", null, "0", "f10"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,42,82.5} 180 10"},
            {"snap", null, "20", "phase8_f10_boss"},
            // 氷の扇（扇の予兆）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f10:288.5,31,40.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 10 fan"},
            {"cmd", null, "1", "execute at @e[type=amemaru:forgotten_queen,limit=1] run tp @p ~8 ~8 ~16 facing entity @e[type=amemaru:forgotten_queen,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f10_boss_fan"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 予兆つきの氷槍（帯の上の氷像は割れる）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f10:288.5,31,52.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 10 lance"},
            {"await_ground", null, "0", "phase8_f10_boss_lance"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 忘却の刻印（スキル枠を1つ忘れる。スキルの欄に「？」）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f10:288.5,31,50.5} 180 6"},
            {"cmd", null, "45", "amemaru admin boss skill 10 mark"},
            {"snap_keep", null, "5", "phase8_f10_boss_mark"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_oblivion"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 吹雪（温もりの灯の台のそばだけ、寒くない）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f10:251.5,31,66.5} 80 8"},
            {"cmd", null, "50", "amemaru admin boss skill 10 blizzard"},
            {"snap", null, "5", "phase8_f10_boss_blizzard"},
            {"cmd", null, "90", "amemaru admin debug vitals @a 100 100"},
            // 全忘却（第3段階のギミック）：画面が白くなり、名前とパーティの欄が消える。玉座の前の記憶の灯のそばに立ちつづけると灯がともり、
            // 耐えられる（ひとりは8秒）。しのぐと、女王の冠が砕ける
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin boss skill 10 oblivion"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f10:267.5,31,45.5} -127 -6"},
            {"snap_keep", null, "10", "phase8_f10_boss_oblivion"},
            {"cmd", null, "185", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f10:288.5,31,44.5} 180 -16"},
            {"snap", null, "10", "phase8_f10_boss_crown"},
            {"cmd", null, "160", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_oblivion"},
            // 凍らせてあげる（氷像。ひとりのときは短い）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f10:288.5,31,52.5} 180 6"},
            {"cmd", null, "55", "amemaru admin boss skill 10 freeze"},
            {"view", null, "20", "third"},
            {"snap", null, "5", "phase8_f10_boss_statue"},
            {"view", null, "5", "first"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            // 侍従を呼ぶ
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f10:288.5,31,58.5} 180 4"},
            {"cmd", null, "50", "amemaru admin boss skill 10 attendants"},
            {"snap", null, "5", "phase8_f10_boss_attendants"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..80]"},
            {"cmd", null, "20", "amemaru admin debug vitals @a 100 100"},
            // 大技（部屋の金の円）：部屋のまん中の上から、真下を写す
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f10:288.5,31,64.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 10 nova_safe"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f10:288.5,62,66.5} 180 90"},
            {"await_ground", null, "30", "phase8_f10_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            // 床に下りてから、ゆっくり落ちるのをやめる
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f10:288.5,31,72.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forgotten_attendant,distance=..80]"},
            {"cmd", null, "5", "kill @e[type=amemaru:forgotten_queen]"},
            {"snap_keep", null, "100", "phase8_f10_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f10_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            // 玉座の奥の、通信の装置（女王のあとは、動く）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f10:288.5,31,17.5} 180 25"},
            {"snap", null, "30", "phase8_f10_null_relay"},
            // イゼルナの雫（首飾りの枠）：首から胸の前に下りる銀の鎖と、オーロラの雫。空の小さな床の上で撮る（前と後ろ）
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "20", "execute as @p at @p run fill ~-4 ~39 ~-4 ~4 ~39 ~4 minecraft:smooth_stone"},
            {"cmd", null, "20", "execute as @p at @p run tp @s ~ ~40 ~ 180 0"},
            {"p8_necklace", null, "10", "izelna_drop"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_f10_izelna_drop"},
            {"view", null, "5", "third"},
            {"snap", null, "20", "phase8_f10_izelna_drop_back"},
            {"view", null, "5", "first"},
            {"p8_necklace", null, "5", "-"},
            {"cmd", null, "10", "execute as @p at @p run tp @s ~ ~-40 ~"},
            {"screen", null, "10", "hold"},
            // 11月30日：女王シリーズ（10階のボスのレア。職業ごと）の一式と武器（紫の結晶とオーロラは光る）。ナイトは説明文の
            // 「一式の効果 今 4/4」と、武器の「記憶の絆」も撮る（女王シリーズは Lv42 から）
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "5", "amemaru admin level set @p 45"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:queen_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:queen_knight_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:queen_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:queen_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:queen_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f10_queen_knight"},
            {"p8_tooltip", null, "10", "worn"},
            {"snap", null, "10", "phase8_f10_queen_set_tooltip"},
            {"p8_tooltip", null, "5", "-"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:queen_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:queen_wizard_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:queen_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:queen_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:queen_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f10_queen_wizard"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:queen_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:queen_healer_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:queen_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:queen_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:queen_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f10_queen_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:queen_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:queen_archer_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:queen_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:queen_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:queen_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f10_queen_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:queen_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:queen_rogue_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:queen_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:queen_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:queen_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f10_queen_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:queen_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:queen_monk_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:queen_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:queen_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:queen_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f10_queen_monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 11月30日：10階のアクセサリーの、体に出す3つ（記憶の小瓶の首飾り・氷華の腕輪・白布の人形。アンコモンなので光らない）
            {"p8_necklace", null, "5", "memory_vial_necklace"},
            {"p8_bracelet", null, "5", "frost_bloom_bracelet"},
            {"p8_charm", null, "5", "white_doll_charm"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f10_accessories"},
            {"p8_necklace", null, "3", "-"},
            {"p8_bracelet", null, "3", "-"},
            {"p8_charm", null, "3", "-"},
            // 11月30日「章ごとの装備ではなく階層ごとに」：1階の防具「草原シリーズ」（重鎧・法衣・軽装。Lv3 から）
            {"cmd", null, "5", "amemaru admin level set @p 5"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:grassland_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:grassland_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:grassland_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:grassland_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:apprentice_sword"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f1_plate"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:grassland_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:grassland_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:grassland_skirt"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:grassland_slippers"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:apprentice_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f1_cloth"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:grassland_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:grassland_vest"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:grassland_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:grassland_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:apprentice_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f1_light"},
            // 11月30日：4階の「祈り石シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv18 から）
            {"cmd", null, "5", "amemaru admin level set @p 25"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:prayer_stone_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:prayer_stone_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:prayer_stone_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:prayer_stone_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:prayer_stone_greatsword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:prayer_stone_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f4_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:prayer_stone_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:prayer_stone_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:prayer_stone_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:prayer_stone_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:prayer_stone_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f4_wizard"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:prayer_stone_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:prayer_stone_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:prayer_stone_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:prayer_stone_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:prayer_stone_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f4_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:prayer_stone_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:prayer_stone_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:prayer_stone_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:prayer_stone_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:prayer_stone_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f4_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:prayer_stone_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:prayer_stone_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:prayer_stone_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:prayer_stone_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:prayer_stone_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f4_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:prayer_stone_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:prayer_stone_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:prayer_stone_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:prayer_stone_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:prayer_stone_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f4_monk"},
            // 11月30日：5階の「真鍮シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv21 から）
            {"cmd", null, "5", "amemaru admin level set @p 25"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:brass_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:brass_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:brass_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:brass_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:brass_greatsword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:brass_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f5_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:brass_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:brass_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:brass_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:brass_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:brass_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f5_wizard"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:brass_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:brass_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:brass_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:brass_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:brass_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f5_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:brass_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:brass_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:brass_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:brass_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:brass_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f5_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:brass_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:brass_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:brass_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:brass_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:brass_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f5_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:brass_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:brass_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:brass_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:brass_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:brass_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f5_monk"},
            // 11月30日：7階の「氷角シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv28 から）
            {"cmd", null, "5", "amemaru admin level set @p 30"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ice_antler_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ice_antler_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ice_antler_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ice_antler_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ice_antler_greatsword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:ice_antler_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f7_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ice_antler_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ice_antler_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ice_antler_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ice_antler_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ice_antler_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f7_wizard"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ice_antler_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ice_antler_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ice_antler_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ice_antler_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ice_antler_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f7_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ice_antler_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ice_antler_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ice_antler_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ice_antler_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ice_antler_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f7_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ice_antler_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ice_antler_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ice_antler_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ice_antler_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ice_antler_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f7_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:ice_antler_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:ice_antler_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:ice_antler_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:ice_antler_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:ice_antler_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f7_monk"},
            // 11月30日：8階の「静氷シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv32 から）
            {"cmd", null, "5", "amemaru admin level set @p 34"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:silent_ice_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:silent_ice_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:silent_ice_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:silent_ice_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:silent_ice_greatsword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:silent_ice_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f8_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:silent_ice_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:silent_ice_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:silent_ice_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:silent_ice_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:silent_ice_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f8_wizard"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:silent_ice_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:silent_ice_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:silent_ice_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:silent_ice_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:silent_ice_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f8_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:silent_ice_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:silent_ice_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:silent_ice_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:silent_ice_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:silent_ice_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f8_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:silent_ice_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:silent_ice_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:silent_ice_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:silent_ice_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:silent_ice_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f8_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:silent_ice_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:silent_ice_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:silent_ice_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:silent_ice_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:silent_ice_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f8_monk"},
            // 11月30日：9階の「近衛氷シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv36 から）
            {"cmd", null, "5", "amemaru admin level set @p 38"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guard_ice_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guard_ice_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guard_ice_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guard_ice_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guard_ice_greatsword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:guard_ice_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f9_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guard_ice_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guard_ice_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guard_ice_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guard_ice_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guard_ice_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f9_wizard"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guard_ice_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guard_ice_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guard_ice_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guard_ice_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guard_ice_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f9_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guard_ice_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guard_ice_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guard_ice_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guard_ice_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guard_ice_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f9_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guard_ice_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guard_ice_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guard_ice_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guard_ice_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guard_ice_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f9_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:guard_ice_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:guard_ice_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:guard_ice_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:guard_ice_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:guard_ice_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f9_monk"},
            // 11月30日：10階の「オーロラ氷シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv40 から）
            {"cmd", null, "5", "amemaru admin level set @p 42"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:aurora_ice_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:aurora_ice_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:aurora_ice_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:aurora_ice_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:aurora_ice_greatsword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:aurora_ice_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f10_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:aurora_ice_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:aurora_ice_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:aurora_ice_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:aurora_ice_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:aurora_ice_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f10_wizard"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:aurora_ice_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:aurora_ice_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:aurora_ice_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:aurora_ice_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:aurora_ice_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f10_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:aurora_ice_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:aurora_ice_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:aurora_ice_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:aurora_ice_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:aurora_ice_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f10_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:aurora_ice_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:aurora_ice_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:aurora_ice_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:aurora_ice_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:aurora_ice_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f10_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:aurora_ice_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:aurora_ice_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:aurora_ice_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:aurora_ice_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:aurora_ice_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_gear_f10_monk"},
            // 12月1日：11階の「灼鋼シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv44 から）。11階からの武器は職業ごとに
            // 一段豪華な形（11月30日のご指示。GeckoLib で描く：翼の鍔と光の紋章・浮かぶ魔導書と文字の輪・光の輪と回る鈴・翼の長弓・
            // 三日月の刃と飛び刃・光の数珠）。魔導書は一人称でも撮る。11階のボスのレア「掘削の拳」（Lv48）
            {"cmd", null, "5", "amemaru admin level set @p 48"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:scorch_steel_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:scorch_steel_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:scorch_steel_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:scorch_steel_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:scorch_steel_greatsword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:scorch_steel_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f11_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f11_greatsword_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:scorch_steel_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:scorch_steel_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:scorch_steel_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:scorch_steel_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:scorch_steel_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f11_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f11_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:scorch_steel_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:scorch_steel_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:scorch_steel_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:scorch_steel_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:scorch_steel_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f11_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:scorch_steel_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:scorch_steel_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:scorch_steel_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:scorch_steel_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:scorch_steel_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f11_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:scorch_steel_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:scorch_steel_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:scorch_steel_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:scorch_steel_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:scorch_steel_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f11_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:scorch_steel_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:scorch_steel_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:scorch_steel_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:scorch_steel_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:scorch_steel_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f11_monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:drill_fist"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f11_drill_fist"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 12月1日：11階のアクセサリーの、体に出す4つ（溶岩核の首飾り・回路の腕輪・炉火のお守り・歯車の留め具。アンコモンなので
            // 光らない）。留め具の枠は11日目に開くので、撮る間だけ枠を足す。灼鋼の重鎧の上に着けたところも撮る
            {"p8_clasp", null, "10", "+"},
            {"p8_necklace", null, "5", "magma_core_necklace"},
            {"p8_bracelet", null, "5", "circuit_bracelet"},
            {"p8_charm", null, "5", "furnace_fire_charm"},
            {"p8_clasp", null, "5", "gear_clasp"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f11_accessories"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:scorch_steel_knight_cuirass"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f11_accessories_plate"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"p8_necklace", null, "3", "-"},
            {"p8_bracelet", null, "3", "-"},
            {"p8_charm", null, "3", "-"},
            {"p8_clasp", null, "5", "-"},
            {"p8_clasp", null, "3", "close"},
            // 12月1日：12階の「鍛鉄シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv48 から）。武器は職業ごとに一段豪華な形
            // （双打剣の二つの小槌・金床大剣の火花の輪・鋳型の書のるつぼ・冷鈴杖の青い光の玉・歯車弓・火花刃・ふいご籠手）。
            // 双打剣と鋳型の書は一人称でも撮る。12階のボスのレア「炉心の槌剣」（Lv52）
            {"cmd", null, "5", "amemaru admin level set @p 52"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:forged_iron_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:forged_iron_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:forged_iron_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:forged_iron_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:forged_iron_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:forged_iron_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f12_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f12_sword_fp"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:forged_iron_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f12_greatsword"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:core_hammer_sword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f12_core_hammer_sword"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f12_core_hammer_sword_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:forged_iron_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:forged_iron_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:forged_iron_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:forged_iron_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:forged_iron_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f12_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f12_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:forged_iron_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:forged_iron_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:forged_iron_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:forged_iron_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:forged_iron_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f12_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:forged_iron_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:forged_iron_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:forged_iron_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:forged_iron_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:forged_iron_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f12_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:forged_iron_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:forged_iron_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:forged_iron_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:forged_iron_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:forged_iron_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f12_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:forged_iron_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:forged_iron_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:forged_iron_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:forged_iron_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:forged_iron_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f12_monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 12月1日：12階のアクセサリーの、体に出す4つ（双槌の首飾り・冷却の腕輪・ふいごのお守り・鋳型の留め具。アンコモンなので
            // 光らない）。留め具の枠は11日目に開くので、撮る間だけ枠を足す。鍛鉄の重鎧の上に着けたところも撮る
            {"p8_clasp", null, "10", "+"},
            {"p8_necklace", null, "5", "twin_hammer_necklace"},
            {"p8_bracelet", null, "5", "coolant_bracelet"},
            {"p8_charm", null, "5", "bellows_charm"},
            {"p8_clasp", null, "5", "mold_clasp"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f12_accessories"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:forged_iron_knight_cuirass"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f12_accessories_plate"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"p8_necklace", null, "3", "-"},
            {"p8_bracelet", null, "3", "-"},
            {"p8_charm", null, "3", "-"},
            {"p8_clasp", null, "5", "-"},
            {"p8_clasp", null, "3", "close"},
            // 12月1日：13階の「白磁シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv52 から）。武器は職業ごとに一段豪華な形
            // （索引剣のめぐる光の札・観測大剣のレンズと輪・記録の書の浮かぶ文字・信号鈴杖の灯・照準弓のレンズ・頁切りのしおり・
            // 機兵籠手の脈を打つ核）。索引剣と記録の書は一人称でも撮る。13階のボスのレア「記録者の眼鏡」（Lv56・頭）は、モンクの
            // 道着の上でかけたところを撮る
            {"cmd", null, "5", "amemaru admin level set @p 56"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:porcelain_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:porcelain_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:porcelain_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:porcelain_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:porcelain_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:porcelain_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f13_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f13_sword_fp"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:porcelain_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f13_greatsword"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:porcelain_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:porcelain_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:porcelain_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:porcelain_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:porcelain_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f13_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f13_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:porcelain_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:porcelain_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:porcelain_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:porcelain_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:porcelain_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f13_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:porcelain_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:porcelain_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:porcelain_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:porcelain_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:porcelain_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f13_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:porcelain_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:porcelain_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:porcelain_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:porcelain_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:porcelain_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f13_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:porcelain_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:porcelain_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:porcelain_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:porcelain_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:porcelain_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f13_monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:recorder_glasses"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f13_recorder_glasses"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 12月1日：13階のアクセサリーの、体に出す4つ（観測レンズの首飾り・信号の腕輪・索引札のお守り・記録の留め具。アンコモンなので
            // 光らない）。留め具の枠は11日目に開くので、撮る間だけ枠を足す。白磁の重鎧の上に着けたところも撮る
            {"p8_clasp", null, "10", "+"},
            {"p8_necklace", null, "5", "lens_necklace"},
            {"p8_bracelet", null, "5", "signal_bracelet"},
            {"p8_charm", null, "5", "index_card_charm"},
            {"p8_clasp", null, "5", "record_clasp"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f13_accessories"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:porcelain_knight_cuirass"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f13_accessories_plate"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"p8_necklace", null, "3", "-"},
            {"p8_bracelet", null, "3", "-"},
            {"p8_charm", null, "3", "-"},
            {"p8_clasp", null, "5", "-"},
            {"p8_clasp", null, "3", "close"},
            // 12月1日：14階の「蒼環シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv56 から）。武器は職業ごとに一段豪華な形
            // （封印剣の順に灯る四つの印と輪・隔壁大剣の回る警報灯・鏡写しの書の白い写し・遊環鈴杖の輪・警報弓のかわるがわる灯る
            // 警報灯・糸断ちのらせん・隔離籠手の輪）。封印剣と鏡写しの書は一人称でも撮る。14階のボスのレア「同期の弓」（Lv60・
            // アーチャー）は、蒼環の監視胴着のアーチャーで持ったところと一人称を撮る
            {"cmd", null, "5", "amemaru admin level set @p 60"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:halo_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:halo_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:halo_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:halo_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:halo_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:halo_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f14_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f14_sword_fp"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:halo_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f14_greatsword"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:halo_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:halo_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:halo_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:halo_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:halo_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f14_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f14_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:halo_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:halo_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:halo_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:halo_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:halo_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f14_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:halo_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:halo_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:halo_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:halo_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:halo_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f14_archer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:sync_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f14_sync_bow"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f14_sync_bow_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:halo_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:halo_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:halo_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:halo_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:halo_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f14_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:halo_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:halo_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:halo_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:halo_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:halo_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f14_monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 12月1日：14階のアクセサリーの、体に出す4つ（名札の首飾り・同期の糸の腕輪・警報灯のお守り・封印盤の留め具。アンコモンなので
            // 光らない）。留め具の枠は11日目に開くので、撮る間だけ枠を足す。蒼環の重鎧の上に着けたところも撮る
            {"p8_clasp", null, "10", "+"},
            {"p8_necklace", null, "5", "subject_tag_necklace"},
            {"p8_bracelet", null, "5", "sync_thread_bracelet"},
            {"p8_charm", null, "5", "alarm_lamp_charm"},
            {"p8_clasp", null, "5", "seal_dial_clasp"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f14_accessories"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:halo_knight_cuirass"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f14_accessories_plate"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"p8_necklace", null, "3", "-"},
            {"p8_bracelet", null, "3", "-"},
            {"p8_charm", null, "3", "-"},
            {"p8_clasp", null, "5", "-"},
            {"p8_clasp", null, "3", "close"},
            // 12月1日：15階の「星見シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv60 から）。武器は職業ごとに一段豪華な形
            // （環剣の交わって回る二つの輪と順に灯る七つの星・観測大剣のレンズとめぐる白い輪・星図書の浮かんで回る星図・天球鈴杖の
            // 三つの輪・照準弓の照準の輪・結び糸のめぐる七つの星・回路籠手の輪）。環剣と星図書は一人称でも撮る。15階のボスのレア
            // 「断ち鋏の双剣」（Lv64・ローグ）は星見の装束のローグで持ったところと一人称を、「結び直しの外套」（Lv64・胴・どの職業も）は
            // 星見の重鎧のナイトで着たところを前とうしろから撮る
            {"cmd", null, "5", "amemaru admin level set @p 64"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:stargazer_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:stargazer_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:stargazer_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:stargazer_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:stargazer_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:stargazer_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f15_sword_fp"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:stargazer_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_greatsword"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:retie_mantle"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_retie_mantle"},
            {"view", null, "5", "third"},
            {"snap", null, "30", "phase8_gear_f15_retie_mantle_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:stargazer_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:stargazer_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:stargazer_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:stargazer_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:stargazer_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f15_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:stargazer_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:stargazer_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:stargazer_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:stargazer_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:stargazer_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:stargazer_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:stargazer_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:stargazer_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:stargazer_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:stargazer_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:stargazer_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:stargazer_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:stargazer_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:stargazer_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:stargazer_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_rogue"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:severing_shears"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_severing_shears"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f15_severing_shears_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:stargazer_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:stargazer_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:stargazer_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:stargazer_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:stargazer_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_monk"},
            // 12月1日：15階のボスのレアのシリーズ「執行者シリーズ」（6職業の武器と防具一式。Lv64。エピック：切れ目の白と結び目の青緑が
            // 光る）。ナイトはうしろ（背の糸の外套）も、断章書は一人称でも撮る
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:executor_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:executor_knight_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:executor_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:executor_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:executor_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_executor_knight"},
            {"view", null, "5", "third"},
            {"snap", null, "30", "phase8_gear_f15_executor_knight_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:executor_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:executor_wizard_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:executor_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:executor_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:executor_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_executor_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f15_executor_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:executor_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:executor_healer_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:executor_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:executor_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:executor_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_executor_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:executor_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:executor_archer_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:executor_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:executor_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:executor_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_executor_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:executor_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:executor_rogue_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:executor_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:executor_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:executor_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_executor_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:executor_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:executor_monk_mantle"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:executor_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:executor_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:executor_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f15_executor_monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 12月1日：15階のアクセサリーの、体に出す4つ（多面体の首飾り・結び直しの腕輪・観測環のお守り・七つ星の留め具。アンコモンなので
            // 光らない）。留め具の枠は11日目に開くので、撮る間だけ枠を足す。星見の重鎧の上に着けたところも撮る
            {"p8_clasp", null, "10", "+"},
            {"p8_necklace", null, "5", "prism_necklace"},
            {"p8_bracelet", null, "5", "retied_thread_bracelet"},
            {"p8_charm", null, "5", "orrery_charm"},
            {"p8_clasp", null, "5", "seven_star_clasp"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f15_accessories"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:stargazer_knight_cuirass"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f15_accessories_plate"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"p8_necklace", null, "3", "-"},
            {"p8_bracelet", null, "3", "-"},
            {"p8_charm", null, "3", "-"},
            {"p8_clasp", null, "5", "-"},
            {"p8_clasp", null, "3", "close"},
            // 12月6日：16階の「天輝シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv64 から）。武器は職業ごとに一段豪華な形
            // （橋剣の波のようにゆれる浮き板と台の灯・門大剣の扉と一段ずつ灯る古代文字とめぐる光の輪・雲海書の浮かぶ雲の島と光の橋と
            // めぐる日の円・鍵鈴杖の三つ葉の鍵の頭と揺れる鈴・鯨弓の雲鯨のひれの腕と打つ尾びれ・羽刃の羽根の刃と舞い落ちる羽根・
            // 雲拳の回る日の円）。橋剣と雲海書は一人称でも撮る。16階のボスのレア「双翼の外套」（Lv68・胴・どの職業も）は、天輝の重鎧のナイトで着たところを
            // 前とうしろから撮る（背にたたんだ白と灰の翼）
            {"cmd", null, "5", "amemaru admin level set @p 68"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:skyglow_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:skyglow_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:skyglow_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:skyglow_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:skyglow_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:skyglow_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f16_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f16_sword_fp"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:skyglow_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f16_greatsword"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:twin_wing_mantle"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f16_twin_wing_mantle"},
            {"view", null, "5", "third"},
            {"snap", null, "30", "phase8_gear_f16_twin_wing_mantle_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:skyglow_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:skyglow_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:skyglow_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:skyglow_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:skyglow_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f16_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f16_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:skyglow_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:skyglow_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:skyglow_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:skyglow_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:skyglow_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f16_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:skyglow_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:skyglow_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:skyglow_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:skyglow_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:skyglow_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f16_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:skyglow_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:skyglow_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:skyglow_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:skyglow_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:skyglow_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f16_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:skyglow_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:skyglow_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:skyglow_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:skyglow_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:skyglow_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f16_monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 12月6日：16階のアクセサリー（0-A 21章の第4章の一覧）の、体に出す4つ（白銀羽の首飾り・誓約の腕輪・光糸のお守り・天門の留め具。
            // アンコモンなので光らない）。留め具の枠は11日目に開くので、撮る間だけ枠を足す。天輝の重鎧の上に着けたところも撮る
            {"p8_clasp", null, "10", "+"},
            {"p8_necklace", null, "5", "silver_feather_necklace"},
            {"p8_bracelet", null, "5", "pledge_bracelet"},
            {"p8_charm", null, "5", "light_thread_charm"},
            {"p8_clasp", null, "5", "heaven_gate_clasp"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f16_accessories"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:skyglow_knight_cuirass"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_f16_accessories_plate"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"p8_necklace", null, "3", "-"},
            {"p8_bracelet", null, "3", "-"},
            {"p8_charm", null, "3", "-"},
            {"p8_clasp", null, "5", "-"},
            {"p8_clasp", null, "3", "close"},
            // 12月7日：17階の「露花シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv68 から）。武器は職業ごとに一段豪華な形
            // （薔薇剣のらせんの蔓と順に灯る露・前と裏の薔薇・藤棚大剣の格子と揺れる藤の房と舞う花びら・押花書の光る押し花と、しずくの形の
            // 露の中で咲いては閉じる花・鈴蘭杖の揺れる白い花・蔓弓の腕の先の花と露の弦・棘刃の桃色に光るふちと舞う花びら・牡丹拳の
            // 手の甲の牡丹）。薔薇剣と押花書は一人称でも撮る。17階のボスのレア「庭守りの剪定鋏」（Lv72・モンク）は、露花の道着のモンクで
            // 構えたところと、一人称を撮る（二枚の鋼の刃と、手の甲の金の花冠）
            {"cmd", null, "5", "amemaru admin level set @p 72"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:dewbloom_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:dewbloom_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:dewbloom_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:dewbloom_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:dewbloom_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:dewbloom_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f17_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f17_sword_fp"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:dewbloom_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f17_greatsword"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:dewbloom_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:dewbloom_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:dewbloom_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:dewbloom_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:dewbloom_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f17_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f17_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:dewbloom_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:dewbloom_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:dewbloom_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:dewbloom_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:dewbloom_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f17_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:dewbloom_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:dewbloom_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:dewbloom_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:dewbloom_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:dewbloom_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f17_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:dewbloom_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:dewbloom_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:dewbloom_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:dewbloom_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:dewbloom_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f17_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:dewbloom_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:dewbloom_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:dewbloom_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:dewbloom_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:dewbloom_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f17_monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:keeper_shears"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f17_keeper_shears"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f17_keeper_shears_fp"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            // 12月7日：18階の「誓金シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv72 から）。武器は職業ごとに一段豪華な形
            // （天秤剣の竿と揺れる金の皿・順に灯る誓いの文・碑大剣の四つの欠片と欠けた光輪・問答書の浮かぶ金の天秤とめぐる欠片・
            // 香炉杖の揺れる香炉と昇る煙・光輪弓の握りのまわりの光輪・沈黙刃の封じの印と膜の帯・祈拳の数珠と手の甲の光輪）。天秤剣と
            // 問答書は一人称でも撮る。18階のボスのレア「問いの法衣」（Lv76・どの職業も）は、誓金の書記衣のウィザードに着せて前と背を撮る
            {"cmd", null, "5", "amemaru admin level set @p 76"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:oathgold_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:oathgold_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:oathgold_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:oathgold_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oathgold_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:oathgold_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f18_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f18_sword_fp"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oathgold_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f18_greatsword"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:oathgold_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:oathgold_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:oathgold_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:oathgold_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oathgold_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f18_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f18_grimoire_fp"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:question_robe"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f18_question_robe"},
            {"view", null, "5", "third"},
            {"snap", null, "30", "phase8_gear_f18_question_robe_back"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:oathgold_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:oathgold_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:oathgold_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:oathgold_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oathgold_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f18_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:oathgold_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:oathgold_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:oathgold_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:oathgold_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oathgold_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f18_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:oathgold_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:oathgold_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:oathgold_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:oathgold_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oathgold_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f18_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:oathgold_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:oathgold_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:oathgold_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:oathgold_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:oathgold_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f18_monk"},
        };
    }

    /** 12月7日：19階からの装備の写真と、そのあとの片づけ（cityShots6 が、メソッドの大きさの上限（64KB）に近づいたので分けた）。 */
    private static String[][] cityShots6b() {
        return new String[][]{
            // 12月7日：19階の「光脈シリーズ」（6職業の防具一式と武器。ナイトは盾も。Lv76 から）。武器は職業ごとに一段豪華な形
            // （導管剣の走る光の脈と脈打つ心臓・四門大剣のひらく四色の門と白の多面体・循環書の浮かぶ心臓とのぼる四本の脈・
            // 結節杖の回る枠と四色の端子とらせんの光・外殻弓の重ねた板と走る光・断ち刃の浮いては合わさる白い片・脈拳の手の甲の結晶と
            // 拳へ走る光）。導管剣と循環書は一人称でも撮る。19階のボスのレア「四門の印」（お守り）は、持ち物の絵（手に持つ）を撮る
            {"cmd", null, "5", "amemaru admin level set @p 76"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:lightvein_knight_helm"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:lightvein_knight_cuirass"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:lightvein_knight_greaves"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:lightvein_knight_sabatons"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:lightvein_sword"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with amemaru:lightvein_shield"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f19_knight"},
            {"cmd", null, "3", "item replace entity @a weapon.offhand with minecraft:air"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f19_sword_fp"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:lightvein_greatsword"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f19_greatsword"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:lightvein_wizard_hat"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:lightvein_wizard_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:lightvein_wizard_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:lightvein_wizard_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:lightvein_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f19_wizard"},
            {"view", null, "5", "first"},
            {"snap", null, "40", "phase8_gear_f19_grimoire_fp"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:lightvein_healer_hood"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:lightvein_healer_robe"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:lightvein_healer_legwear"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:lightvein_healer_shoes"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:lightvein_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f19_healer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:lightvein_archer_cap"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:lightvein_archer_jerkin"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:lightvein_archer_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:lightvein_archer_boots"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:lightvein_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f19_archer"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:lightvein_rogue_mask"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:lightvein_rogue_garb"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:lightvein_rogue_leggings"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:lightvein_rogue_tabi"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:lightvein_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f19_rogue"},
            {"cmd", null, "5", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a armor.head with amemaru:lightvein_monk_headband"},
            {"cmd", null, "3", "item replace entity @a armor.chest with amemaru:lightvein_monk_gi"},
            {"cmd", null, "3", "item replace entity @a armor.legs with amemaru:lightvein_monk_hakama"},
            {"cmd", null, "3", "item replace entity @a armor.feet with amemaru:lightvein_monk_sandals"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:lightvein_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_gear_f19_monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:four_gate_seal"},
            {"view", null, "5", "first"},
            {"snap", null, "30", "phase8_gear_f19_four_gate_seal"},
            {"cmd", null, "3", "item replace entity @a armor.head with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.chest with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.legs with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a armor.feet with minecraft:air"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin level set @p 45"},
            {"view", null, "5", "first"},
            // 女王のあと：団員の名前を思い出したガルド（ギルドの奥）
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/promotion_ceremony_done @p"},
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/gard_expedition_told @p"},
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/gard_forgot_seen @p"},
            {"cmd", null, "60", "tp @p {at:23.5,3,-82.5} -90 5"},
            {"p6g_talk", null, "10", "gard"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase8_f10_gard_names"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/promotion_ceremony_done @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/gard_expedition_told @p"},
            {"screen", null, "10", "hold"},
        };
    }

    /** 11月30日：9日目の夜の襲撃（街の襲撃。Phase 0-A 15章）。 */
    private static String[][] cityShots7() {
        return new String[][]{
            // ロストの軍勢5種（昼の塔前広場に並べ、北門の前から見る）：白抜けの兵・灯消し・柱かじり・霧の射手・白い角笛の旗手
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "80", "tp @p {at:0.5,1,-116.5} 180 4"},
            {"cmd", null, "5", "summon amemaru:lost_soldier {at:-11.5,2,-127.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "summon amemaru:lamp_snuffer {at:-5.5,3,-127.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "summon amemaru:pillar_gnawer {at:0.5,2,-128.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "summon amemaru:mist_archer {at:6.5,2,-127.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "summon amemaru:lost_herald {at:12.5,2,-128.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "tp @p {at:0.5,1,-116.5} 180 4"},
            {"snap", null, "40", "phase8_raid_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lost_soldier,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lamp_snuffer,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:pillar_gnawer,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:mist_archer,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lost_herald,distance=..60]"},
            // 夜。中央広場の南から大結晶を見て、襲撃を予告する（カウントダウン20秒）。霧が流れこむ字幕（襲撃の画面は隠さない）
            {"cmd", null, "5", "time set 18000"},
            {"cmd", null, "60", "tp @p {at:0.5,1,24.5} 180 -12"},
            {"cmd", null, "10", "amemaru admin raid start amemaru:town_raid_1 5 20"},
            {"await_text", null, "0"},
            {"snap_keep", null, "30", "phase8_raid_scene"},
            {"await_idle", null, "0"},
            {"snap_keep", null, "10", "phase8_raid_countdown"},
            // 始まり（題と、大結晶の耐久・柱の地図・灯・箱の画面）
            {"await_raid", null, "0"},
            {"snap_keep", null, "20", "phase8_raid_start"},
            // 外の軍勢：塔前広場の北のはしの霧から、北門へ
            {"cmd", null, "60", "tp @p {at:0.5,1,-116.5} 180 2"},
            {"snap_keep", null, "40", "phase8_raid_army"},
            // 北の柱が折れる（頭の光が消える）
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin raid pillar n 0"},
            {"cmd", null, "60", "tp @p {at:-7.5,1,-49.5} 180 -26"},
            {"snap_keep", null, "40", "phase8_raid_pillar_broken"},
            {"cmd", null, "10", "amemaru admin raid pillar n 100"},
            // 消えた結晶灯（塔の道を南へ見る）と、近くの用事の手がかり
            {"cmd", null, "10", "amemaru admin raid lamps dark 20"},
            {"cmd", null, "60", "tp @p {at:0.5,1,-100.5} 0 6"},
            {"snap_keep", null, "40", "phase8_raid_lamps"},
            {"cmd", null, "10", "amemaru admin raid lamps light"},
            // 前線の箱（北の交差点。回復薬の小瓶）と、ギルドの補給所（大結晶の前）
            {"cmd", null, "60", "tp @p {at:-7.5,1,-64.5} 180 20"},
            {"snap_keep", null, "30", "phase8_raid_crate"},
            {"cmd", null, "60", "tp @p {at:4.5,1,19.5} 180 16"},
            {"snap_keep", null, "30", "phase8_raid_depot"},
            // 最後の波の頭（白い角笛の旗手）と、頭のHPの帯
            {"cmd", null, "5", "amemaru admin raid wave"},
            {"cmd", null, "5", "amemaru admin raid wave"},
            {"cmd", null, "5", "amemaru admin raid wave"},
            {"cmd", null, "5", "amemaru admin raid wave"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "60", "tp @p {at:0.5,1,-116.5} 180 0"},
            {"snap_keep", null, "40", "phase8_raid_leader"},
            // 守りきった（題・結果と役割ごとの上位。霧が晴れていく字幕）
            {"cmd", null, "10", "amemaru admin raid finish held"},
            {"snap_keep", null, "40", "phase8_raid_held"},
            {"snap_keep", null, "60", "phase8_raid_held_line"},
            {"await_idle", null, "0"},
            // 2回目（すぐに始めて）、結界が破られた（大結晶の輝きが一晩だけ一段下がる）。そのあと戻す
            {"cmd", null, "10", "amemaru admin raid start amemaru:town_raid_1 5 0"},
            {"await_text", null, "0"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin raid finish failed"},
            {"snap_keep", null, "40", "phase8_raid_failed"},
            {"await_idle", null, "0"},
            // 12月7日：3回目（18日目の夜「白き前触れの夜」。0-A の決戦の予行演習）。予告の字幕（最終断絶の計画書・白い旗・寄せ書きの
            // 言葉）と、始まりの題とガルドの「決戦の稽古だ」。守りきった字幕（持ち場をひとつずつ数えるガルド）
            {"cmd", null, "60", "tp @p {at:0.5,1,24.5} 180 -12"},
            {"cmd", null, "10", "amemaru admin raid start amemaru:town_raid_3 5 20"},
            {"await_text", null, "0"},
            {"snap_keep", null, "30", "phase8_raid3_scene"},
            {"await_idle", null, "0"},
            {"await_raid", null, "0"},
            {"snap_keep", null, "20", "phase8_raid3_start"},
            {"cmd", null, "10", "amemaru admin raid finish held"},
            {"snap_keep", null, "40", "phase8_raid3_held"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin raid dim clear"},
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"screen", null, "10", "hold"},
        };
    }

    private static String[][] cityShots8() {
        return new String[][]{
            // ---- 11月30日：11階「灼熱の坑道」。はじまりの場面（第3章の章題）・坑口・溶岩の川の大橋と熱の帯（火の粉）・第一坑道の練習の
            // 線路（荷車と線路のようす）・選鉱場（分かれ道の台・切り替えたレール・奥の門が開く）・11階の敵と名のある魔物・坑夫の残響の
            // つぶやき・エミルの刻印・掘削の大空洞と掘削機兵（掘削の刃・大掘進・落盤・鉄の爪・炉を開く・溶岩が満ちる・炉の暴走・装甲が
            // はがれて炉心がむき出し・大技）・踏破
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "11"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor tracks 11 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 11 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f11_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 11 entrance @p"},
            {"snap", null, "60", "phase8_f11_entrance"},
            // 溶岩の川の大橋（南の岸から北を見る）。熱がたまると、HPの帯の上に熱の帯（足が重い）。火の粉が舞う
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:408.5,41,552.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:fire_bat,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lava_lizard,distance=..48]"},
            {"cmd", null, "5", "amemaru admin floor heat @p 85"},
            {"snap", null, "30", "phase8_f11_river_heat"},
            {"cmd", null, "5", "amemaru admin floor heat @p 0"},
            // 第一坑道の練習の線路：分かれ道と切り替えの台・物置の鉄格子。そばにいると荷車が走る（線路のようすが右に出る）。
            // 荷車をいったん片づけると、すぐ始まりから1台走り出す（110ブロックを毎秒4ブロック）。分かれ道に着くころに撮る
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:410.5,41,664.5} 150 12"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:miner_echo,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:drill_golem,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:fire_bat,distance=..48]"},
            {"cmd", null, "5", "amemaru admin floor tracks 11 reset"},
            {"cmd", null, "5", "amemaru admin floor tracks 11 switch practice_j"},
            {"snap", null, "530", "phase8_f11_practice"},
            // 選鉱場：分かれ道の台が3つ。切り替えると、レールの形と台が変わり、線路のようすの行き先が「砕石機」になる
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:418.5,41,386.5} 150 18"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:drill_golem,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:miner_echo,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:fire_bat,distance=..60]"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f11_yard"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "amemaru admin floor tracks 11 switch yard_j1"},
            {"cmd", null, "5", "amemaru admin floor tracks 11 switch yard_j2"},
            {"cmd", null, "5", "amemaru admin floor tracks 11 switch yard_j3"},
            {"snap", null, "30", "phase8_f11_yard_switched"},
            // 奥の門（閉じている）と、荷車が砕石機に届いて開いた門
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:410.5,41,237.5} 180 4"},
            {"snap", null, "30", "phase8_f11_gate_closed"},
            {"cmd", null, "40", "amemaru admin floor tracks 11 solve"},
            {"snap", null, "30", "phase8_f11_gate_open"},
            // 11階の敵（選鉱場に並べ、南から見る）と、名のある魔物（錆鉄の掘削長・炎呑みの大コウモリ）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:440.5,41,396.5} 180 6"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:drill_golem {f11:432.5,41,384.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:lava_lizard {f11:437.5,41,384.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:fire_bat {f11:441.5,43,384.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:miner_echo {f11:445.5,41,384.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:burst_rock {f11:449.5,41,384.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:440.5,41,396.5} 180 6"},
            {"snap", null, "30", "phase8_f11_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:drill_golem,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lava_lizard,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:fire_bat,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:miner_echo,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:burst_rock,distance=..60]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:drill_golem {f11:434.5,41,382.5} "
                    + "{NoAI:1b,Rotation:[20f,0f],Amemaru:{variant:\"amemaru:drill_golem_foreman\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:fire_bat {f11:446.5,44,382.5} "
                    + "{NoAI:1b,Rotation:[-20f,0f],Amemaru:{variant:\"amemaru:fire_bat_elder\"}}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:440.5,41,398.5} 180 4"},
            {"snap", null, "30", "phase8_f11_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:drill_golem,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:fire_bat,distance=..60]"},
            // 坑夫の残響：手を止めずに掘り、近づくと「ここで、なにを掘ってたんだっけ」
            {"cmd", null, "20", "execute in amemaru:tower run summon amemaru:miner_echo {f11:440.5,41,390.5} {Rotation:[0f,0f]}"},
            {"cmd", null, "18", "execute in amemaru:tower run tp @p {f11:440.5,41,394.5} 180 10"},
            {"snap_keep", null, "2", "phase8_f11_miner_echo"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:miner_echo,distance=..60]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // エミルの刻印（古い竪坑の部屋の北の壁。物語の場面）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:760.5,41,636.5} 180 -4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:miner_echo,distance=..48]"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f11_emil"},
            {"await_idle", null, "0"},
            // 掘削の大空洞：掘削機兵グランドボーラー（黒曜石の装甲板・掘削の刃・鉄の爪・背の炉。ボスは1.5倍の大きさ）
            {"cmd", null, "5", "amemaru admin floor guardians 11 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:408.5,41,224.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f11:408.5,33,126.5} 180 6"},
            {"await_intro", null, "0", "phase8_f11_boss_intro"},
            {"p8_bossfx", null, "0", "f11"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f11:408.5,45,104.5} 180 16"},
            {"snap", null, "20", "phase8_f11_boss"},
            // 掘削の刃（前の扇）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f11:408.5,31,80.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 11 drill"},
            {"cmd", null, "1", "execute at @e[type=amemaru:grand_borer,limit=1] run tp @p ~8 ~8 ~16 facing entity @e[type=amemaru:grand_borer,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f11_boss_drill"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 大掘進（長い帯）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f11:408.5,31,92.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 11 bore"},
            {"cmd", null, "1", "execute at @e[type=amemaru:grand_borer,limit=1] run tp @p ~10 ~10 ~10 facing entity @e[type=amemaru:grand_borer,limit=1] feet"},
            {"await_mark", null, "2", "phase8_f11_boss_bore"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 落盤（みんなの足もと）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f11:408.5,31,96.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 11 rockfall"},
            {"await_ground", null, "0", "phase8_f11_boss_rockfall"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 炉を開く（背の炉が赤く光る。うしろから見る）
            {"cmd", null, "40", "amemaru admin boss skill 11 furnace"},
            {"cmd", null, "1", "execute at @e[type=amemaru:grand_borer,limit=1] run tp @p ^ ^6 ^-14 facing entity @e[type=amemaru:grand_borer,limit=1] feet"},
            {"snap", null, "20", "phase8_f11_boss_furnace"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 装甲板がはがれ、炉心がむき出し（青い炉心が光る）
            {"cmd", null, "5", "amemaru admin boss skill 11 expose"},
            {"cmd", null, "1", "execute at @e[type=amemaru:grand_borer,limit=1] run tp @p ^ ^6 ^14 facing entity @e[type=amemaru:grand_borer,limit=1] feet"},
            {"snap", null, "20", "phase8_f11_boss_exposed"},
            {"cmd", null, "300", "amemaru admin debug vitals @a 100 100"},
            // 炉の暴走（冷たい風穴の金の円）。荷車をぶつけると止まる
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f11:370.5,33,126.5} -135 8"},
            {"cmd", null, "0", "amemaru admin boss skill 11 meltdown"},
            {"await_ground", null, "20", "phase8_f11_boss_meltdown"},
            {"cmd", null, "10", "amemaru admin boss skill 11 impact"},
            {"snap", null, "20", "phase8_f11_boss_meltdown_stopped"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 大技（炉の熱波 ― 離れろ）：掘削機兵を大空洞のまん中へ戻し、真上から（天井は y70 ほど）
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:grand_borer] {f11:408.5,31,88.5}"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f11:408.5,31,100.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 11 nova_out"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f11:408.5,57,92.5} 180 90"},
            {"await_ground", null, "30", "phase8_f11_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            // 溶岩が満ちる（大空洞の低い床が溶けた岩になる。島と土手は乾いている）：南の高い所から見下ろす
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f11:390.5,33,106.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 11 flood"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f11:408.5,58,120.5} 180 35"},
            {"snap", null, "90", "phase8_f11_boss_flood"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f11:408.5,33,126.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "kill @e[type=amemaru:grand_borer]"},
            {"snap_keep", null, "100", "phase8_f11_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f11_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin floor heat @p 0"},
        };
    }

    private static String[][] cityShots9() {
        return new String[][]{
            // ---- 12月1日：12階「溶岩の工房」。はじまりの場面・鋳造場の門・溶岩の運河と熱の帯・練習の炉（双つの炉の拍の帯・物置の戸が
            // 開く）・運搬帯の回廊・自動槌の列・冷却塔・白い工房・結びの炉の間・12階の敵と名のある魔物・エミルの残響（出会い・
            // ドランの再会・金槌を置いて消える）・大扉・大金床の間と炉心の巨人（大槌・なぎ払い・溶滓の雨・鎧を冷やす・炉心が開く・
            // 双打・大金床の律動・冷却の弁・炉の火柱・炉心の暴走・大技）・踏破
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "12"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor forge 12 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 12 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f12_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 12 entrance @p"},
            {"snap", null, "60", "phase8_f12_entrance"},
            // 練習の炉：ひとりなので、ふいごはひとりでに動く。金床を拍に合わせて打つと、上に拍の帯（光の玉・鍵の目盛り）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:452.5,41,743.5} 180 25"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:spark_sprite,distance=..48]"},
            {"p8_forge", null, "10", "practice:5"},
            {"snap", null, "10", "phase8_f12_forge_hud"},
            {"p8_forge", null, "10", "practice:3"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f12:468.5,41,748.5} 0 5"},
            {"snap", null, "30", "phase8_f12_practice_open"},
            // 溶岩の運河（南から北を見る）。熱がたまると、HPの帯の上に熱の帯。火の粉が舞う
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:408.5,41,700.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:molten_slime,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:spark_sprite,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forge_hound,distance=..48]"},
            {"cmd", null, "5", "amemaru admin floor heat @p 85"},
            {"snap", null, "30", "phase8_f12_canal_heat"},
            {"cmd", null, "5", "amemaru admin floor heat @p 0"},
            // 運搬帯の回廊（南の回廊。帯は西へ流れる）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:230.5,41,767.5} 90 18"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:mold_knight,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:molten_slime,distance=..48]"},
            {"snap", null, "30", "phase8_f12_belts"},
            // 自動槌の列（両わきの槌が、決まった拍で前を打つ）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:408.5,41,548.5} 180 8"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:auto_hammer {f12:386.5,41,520.5} {Rotation:[-90f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:auto_hammer {f12:430.5,41,520.5} {Rotation:[90f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:auto_hammer {f12:386.5,41,500.5} {Rotation:[-90f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:auto_hammer {f12:430.5,41,500.5} {Rotation:[90f,0f]}"},
            {"cmd", null, "30", "execute in amemaru:tower run tp @p {f12:408.5,41,532.5} 180 8"},
            {"snap", null, "20", "phase8_f12_hammers"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:auto_hammer,distance=..60]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 冷却塔（冷たい水盤と、冷却材のタンク。休み処）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:584.5,41,736.5} -143 12"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:spark_sprite,distance=..48]"},
            {"snap", null, "30", "phase8_f12_cooling"},
            // 白い工房（ロストの侵食：目的を忘れて動き続ける機械）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:150.5,41,330.5} 180 5"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:auto_hammer,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:mold_knight,distance=..60]"},
            {"snap", null, "30", "phase8_f12_white"},
            // 結びの炉の間（物語の場面）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:408.5,41,396.5} 180 4"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f12_bond"},
            {"await_idle", null, "0"},
            // 12階の敵（結びの炉の間の南に並べ、南から見る）と、名のある魔物（鋳型の騎士長・灼牙の番犬）
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:auto_hammer {f12:392.5,41,370.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:molten_slime {f12:398.5,41,370.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:mold_knight {f12:404.5,41,370.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:spark_sprite {f12:410.5,43,370.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:forge_hound {f12:416.5,41,370.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:404.5,41,384.5} 180 6"},
            {"snap", null, "30", "phase8_f12_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:auto_hammer,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:molten_slime,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:mold_knight,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:spark_sprite,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forge_hound,distance=..60]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:mold_knight {f12:398.5,41,368.5} "
                    + "{NoAI:1b,Rotation:[20f,0f],Amemaru:{variant:\"amemaru:mold_knight_captain\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:forge_hound {f12:412.5,41,368.5} "
                    + "{NoAI:1b,Rotation:[-20f,0f],Amemaru:{variant:\"amemaru:forge_hound_alpha\"}}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:405.5,41,384.5} 180 4"},
            {"snap", null, "30", "phase8_f12_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:mold_knight,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:forge_hound,distance=..60]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 結びの炉のそば：同じ動きを繰り返すエミルの残響に出会う（物語の場面）。残響の近くから
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:412.5,41,314.5} -135 8"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "120", "phase8_f12_meet"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:418.5,41,309.5} -139 12"},
            {"snap", null, "20", "phase8_f12_echo"},
            // ドランの再会（街で金槌を見せたあとの場面。見るだけの再生）
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f12:414.5,41,313.5} -135 6"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor12/reunion @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "220", "phase8_f12_reunion"},
            {"await_idle", null, "0"},
            // 結びの炉を鍛え上げる：残響の手が止まり、金槌を置いて消える（物語の場面）
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f12:414.5,41,313.5} -135 6"},
            {"cmd", null, "5", "amemaru admin floor forge 12 furnace bond"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "160", "phase8_f12_emil_hammer"},
            {"await_idle", null, "0"},
            // 結びの炉の間の大扉（閉じている）と、西と東の鍵で開いた大扉
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:408.5,41,254.5} 180 4"},
            {"snap", null, "30", "phase8_f12_gate_closed"},
            {"cmd", null, "40", "amemaru admin floor forge 12 solve"},
            {"snap", null, "30", "phase8_f12_gate_open"},
            // 大金床の間：炉心の巨人フォージハート（燃える鎧・胸の炉心・大槌。ボスは1.5倍の大きさ）
            {"cmd", null, "5", "amemaru admin floor guardians 12 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:408.5,41,230.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f12:408.5,31,128.5} 180 6"},
            {"await_intro", null, "0", "phase8_f12_boss_intro"},
            {"p8_bossfx", null, "0", "f12"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:408.5,45,112.5} 180 16"},
            {"snap", null, "20", "phase8_f12_boss"},
            // 大槌（前の扇）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f12:408.5,31,84.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 12 hammer"},
            {"cmd", null, "1", "execute at @e[type=amemaru:forgeheart,limit=1] run tp @p ~8 ~8 ~16 facing entity @e[type=amemaru:forgeheart,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f12_boss_hammer"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // なぎ払い（広い扇）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f12:408.5,31,86.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 12 sweep"},
            {"cmd", null, "1", "execute at @e[type=amemaru:forgeheart,limit=1] run tp @p ~10 ~10 ~12 facing entity @e[type=amemaru:forgeheart,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f12_boss_sweep"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 溶滓の雨（みんなの足もと）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f12:408.5,31,100.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 12 slag"},
            {"await_ground", null, "0", "phase8_f12_boss_slag"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 燃える鎧を2つ冷やす（冷えた鎧は黒く、赤い光が消える）。正面から
            {"cmd", null, "5", "amemaru admin boss skill 12 cool"},
            {"cmd", null, "5", "amemaru admin boss skill 12 cool"},
            {"cmd", null, "1", "execute at @e[type=amemaru:forgeheart,limit=1] run tp @p ^ ^5 ^13 facing entity @e[type=amemaru:forgeheart,limit=1] feet"},
            {"snap", null, "20", "phase8_f12_boss_cooled"},
            // すべて冷やすと胸の扉が開き、炉心が見える（双打の攻めどき）
            {"cmd", null, "5", "amemaru admin boss skill 12 open"},
            {"cmd", null, "1", "execute at @e[type=amemaru:forgeheart,limit=1] run tp @p ^ ^5 ^13 facing entity @e[type=amemaru:forgeheart,limit=1] feet"},
            {"snap", null, "20", "phase8_f12_boss_core_open"},
            // 双打：炉心にひびが入り、巨人がよろめく
            {"cmd", null, "5", "amemaru admin boss skill 12 twin"},
            {"cmd", null, "1", "execute at @e[type=amemaru:forgeheart,limit=1] run tp @p ^ ^5 ^13 facing entity @e[type=amemaru:forgeheart,limit=1] feet"},
            {"snap", null, "20", "phase8_f12_boss_cracked"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            // 大金床の律動（大金床から、拍ごとに衝撃の波）：南の高い所から
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f12:408.5,48,132.5} 180 28"},
            {"cmd", null, "0", "amemaru admin boss skill 12 rhythm"},
            {"snap", null, "52", "phase8_f12_boss_rhythm"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 第2段階：タンクが空になる。西の冷却の弁（台の上）
            {"cmd", null, "5", "amemaru admin boss hp 12 69"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:361.5,33,88.5} 90 22"},
            {"snap", null, "20", "phase8_f12_boss_valves"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 第3段階：炉の暴走。炉の火柱（みんなの足もと）
            {"cmd", null, "5", "amemaru admin boss hp 12 39"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f12:408.5,31,104.5} 180 15"},
            {"cmd", null, "0", "amemaru admin boss skill 12 flare"},
            {"await_ground", null, "0", "phase8_f12_boss_flare"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 炉心の暴走（冷却材のタンクのそばの金の円）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f12:381.5,31,124.5} -150 8"},
            {"cmd", null, "0", "amemaru admin boss skill 12 meltdown"},
            {"await_ground", null, "20", "phase8_f12_boss_meltdown"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            // 大技（冷却の霧 ― 金の円へ）：巨人を大金床の間のまん中へ戻し、真上から
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:forgeheart] {f12:408.5,31,88.5}"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f12:408.5,31,100.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 12 nova_safe"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f12:408.5,57,92.5} 180 90"},
            {"await_ground", null, "30", "phase8_f12_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f12:408.5,31,128.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "kill @e[type=amemaru:forgeheart]"},
            {"snap_keep", null, "100", "phase8_f12_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f12_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin floor heat @p 0"},
            {"cmd", null, "5", "amemaru admin floor forge 12 reset"},
        };
    }

    private static String[][] cityShots10() {
        return new String[][]{
            // ---- 12月1日：13階「崩壊した研究都市」。はじまりの場面・研究院の正門・研究院の大通り・講義棟と記録の欠片（HUDの記録の
            // 再構成の欄）・再構成台で概要書を再構成（記録の文と物語）・中央広場・折れた空中回廊・観測塔の展望・記録保管庫・白く欠けた
            // 区画・13階の敵と名のある魔物・記録庫の大扉・大記録庫と記録管理機（書架の打ちつけ・索引の環・索引の雨・削除の光・区画の
            // 封鎖と認証鍵・止まる・全削除の秒読み・大技）・踏破
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "13"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor archive 13 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 13 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f13_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 13 entrance @p"},
            {"snap", null, "60", "phase8_f13_entrance"},
            // 研究院の大通り（光る古代文字の看板・白衣のかかった椅子・頭の上の折れた空中回廊）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,41,714.5} 180 2"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..48]"},
            {"snap", null, "30", "phase8_f13_avenue"},
            // 講義棟（段の椅子に白衣・黒板の走り書き・教壇の上の概要書の欠片）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:252.5,43,690.5} 160 12"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..48]"},
            {"snap", null, "30", "phase8_f13_lecture"},
            // 教壇の上の欠片を拾う（拾った欠片は光が消え、右上に記録の再構成の欄）
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f13:238.5,41,655.5} 160 35"},
            {"p8_archive", null, "20", "collect:plan:0"},
            {"snap", null, "20", "phase8_f13_fragment"},
            // 概要書の残りの欠片を拾ったことにして、中央広場の再構成台で再構成する（記録の文と、物語の場面）
            {"cmd", null, "10", "amemaru admin floor archive 13 gather plan"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,41,494.5} 180 30"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..48]"},
            {"snap", null, "20", "phase8_f13_terminal"},
            {"p8_archive", null, "5", "terminal"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "60", "phase8_f13_record_plan"},
            {"await_idle", null, "0"},
            // 中央広場（半分白く欠けた噴水・白衣のかかった外の席）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,46,552.5} 180 14"},
            {"snap", null, "30", "phase8_f13_plaza"},
            // 折れた空中回廊（まん中の折れ目と、白く欠けた東寄り）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:330.5,57,436.5} -90 8"},
            {"snap", null, "30", "phase8_f13_skyway"},
            // 観測塔の展望（研究院の備忘録の欠片）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:700.5,65,460.5} 0 8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..48]"},
            {"snap", null, "30", "phase8_f13_observatory"},
            // 記録保管庫（本棚の迷路と、防衛のできごとの閲覧台）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:170.5,41,500.5} 180 8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..48]"},
            {"snap", null, "30", "phase8_f13_stacks"},
            // 白く欠けた区画（ロストの侵食：建物の一部がまるごと白く欠けている）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:150.5,41,176.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..48]"},
            {"snap", null, "30", "phase8_f13_white"},
            // 13階の敵（大通りに並べ、南から見る）と、名のある魔物（警備統括機・融けあった失敗作）
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:warden {f13:398.5,41,640.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:failed_chimera {f13:404.5,41,640.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:log_ghost {f13:411.5,42,640.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:observer_orb {f13:417.5,44,640.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,41,654.5} 180 6"},
            {"snap", null, "30", "phase8_f13_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..60]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:warden {f13:401.5,41,638.5} "
                    + "{NoAI:1b,Rotation:[20f,0f],Amemaru:{variant:\"amemaru:warden_supervisor\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:failed_chimera {f13:414.5,41,638.5} "
                    + "{NoAI:1b,Rotation:[-20f,0f],Amemaru:{variant:\"amemaru:fused_chimera\"}}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,41,656.5} 180 4"},
            {"snap", null, "30", "phase8_f13_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..60]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 記録庫の大扉（閉じている）と、3つの記録を再構成して開いた大扉
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,41,254.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:failed_chimera,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:log_ghost,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:observer_orb,distance=..48]"},
            {"snap", null, "30", "phase8_f13_gate_closed"},
            {"cmd", null, "40", "amemaru admin floor archive 13 solve"},
            {"snap", null, "30", "phase8_f13_gate_open"},
            // 大記録庫：記録管理機アーキビスト（書架の胴・レンズの目・まわりを回る光の板。ボスは1.5倍の大きさ）
            {"cmd", null, "5", "amemaru admin floor guardians 13 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,41,230.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f13:408.5,31,128.5} 180 6"},
            {"await_intro", null, "0", "phase8_f13_boss_intro"},
            {"p8_bossfx", null, "0", "f13"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,45,112.5} 180 16"},
            {"snap", null, "20", "phase8_f13_boss"},
            // 書架の打ちつけ（前の扇）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f13:408.5,31,80.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 13 slam"},
            {"cmd", null, "1", "execute at @e[type=amemaru:archivist,limit=1] run tp @p ~8 ~8 ~16 facing entity @e[type=amemaru:archivist,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f13_boss_slam"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 索引の環（まわりの円）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f13:408.5,31,84.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 13 ring"},
            {"cmd", null, "1", "execute at @e[type=amemaru:archivist,limit=1] run tp @p ~10 ~10 ~12 facing entity @e[type=amemaru:archivist,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f13_boss_ring"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 索引の雨（みんなの足もと）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f13:408.5,31,100.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 13 rain"},
            {"await_ground", null, "0", "phase8_f13_boss_rain"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 削除の光（「不要な記録」の青い円。仲間と集まって分けて受ける）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f13:408.5,31,104.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 13 delete"},
            {"await_ground", null, "10", "phase8_f13_boss_delete"},
            {"cmd", null, "100", "amemaru admin debug vitals @a 100 100"},
            // 第2段階：区画の封鎖（光の殻をまとい、三つの区画の認証台に鍵が出る）。南の高い所から
            {"cmd", null, "5", "amemaru admin boss hp 13 69"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,40,134.5} 180 18"},
            {"snap", null, "20", "phase8_f13_boss_lock"},
            // 西の認証台（金の円と、浮かぶ鍵）
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f13:378.5,33,76.5} 130 22"},
            {"snap", null, "20", "phase8_f13_boss_key"},
            // 三つの鍵がそろうと、記録管理機が止まる（攻めどき）
            {"cmd", null, "5", "amemaru admin boss skill 13 keys"},
            {"cmd", null, "1", "execute at @e[type=amemaru:archivist,limit=1] run tp @p ^ ^5 ^13 facing entity @e[type=amemaru:archivist,limit=1] feet"},
            {"snap", null, "30", "phase8_f13_boss_stopped"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            // 第3段階：全削除の秒読み（赤い目。鍵がまた出る）
            {"cmd", null, "5", "amemaru admin boss hp 13 39"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f13:408.5,40,134.5} 180 18"},
            {"snap", null, "20", "phase8_f13_boss_purge"},
            {"cmd", null, "5", "amemaru admin boss skill 13 keys"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            // 大技（保存の光 ― 金の円へ）：記録管理機を大記録庫のまん中へ戻し、真上から
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:archivist] {f13:408.5,31,88.5}"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f13:408.5,31,100.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 13 nova_safe"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f13:408.5,57,92.5} 180 90"},
            {"await_ground", null, "30", "phase8_f13_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f13:408.5,31,128.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "kill @e[type=amemaru:archivist]"},
            {"snap_keep", null, "100", "phase8_f13_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f13_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin floor archive 13 reset"},
        };
    }

    private static String[][] cityShots11() {
        return new String[][]{
            // ---- 12月1日：14階「封印された実験区画」。はじまりの場面・入口の詰め所・除染室・主通路（警報ドローンの探照灯）・
            // ロストの発生地点と「乱れ」（パーティの欄の並びが乱れる）・中央の広間・第一隔壁（閉じている）・封印盤を構える（HUDの
            // 4つの封印の欄）・構えが切れて警報・4つそろうと隔壁が開く・動力棟・被験者棟・訓練棟（二重唱）・観測棟・隔離房・欠落の
            // 溜まり（母塊）・14階の敵と名のある魔物・制御室の記録の端末・同期実験場と同期体の集合（手の群れ・斉唱の線・嘆きの輪・
            // 分裂と歌・全員同期の儀と封印盤・止まる・大技）・踏破
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "14"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor seals 14 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 14 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f14_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 14 entrance @p"},
            {"snap", null, "60", "phase8_f14_entrance"},
            // 除染室（シャワーの列・白い床・警告の帯）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,41,737.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..48]"},
            {"snap", null, "30", "phase8_f14_decon"},
            // 主通路（半ば閉じた非常隔壁と赤い警報灯。隔壁の上の警報ドローン）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,41,677.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..48]"},
            {"snap", null, "30", "phase8_f14_corridor"},
            // ロストの発生地点（白い噴き出し口）と「乱れ」（パーティの欄の並びが入れかわり、白いノイズが走る）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:403.5,41,646.5} 180 35"},
            {"party_preview", null, "10"},
            {"cmd", null, "5", "effect give @p amemaru:lost_disorder 30 0"},
            {"snap", null, "40", "phase8_f14_lost_disorder"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_disorder"},
            {"party_clear", null, "5"},
            // 中央の広間（止まった制御台。まわりを封印の環の廊下が囲む）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,41,521.5} 180 8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..48]"},
            {"snap", null, "30", "phase8_f14_hub"},
            // 第一隔壁（閉じている。上の4つの錠は黒い）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,41,318.5} 180 -8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..48]"},
            {"snap", null, "30", "phase8_f14_gate_closed"},
            // 動力棟の封印盤を構える（盤が橙に光り、右上に4つの封印の欄と構えの残りの秒）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:295.5,41,574.5} 37 28"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..32]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..32]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..32]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..32]"},
            {"p8_lab", null, "20", "arm:power"},
            {"snap", null, "20", "phase8_f14_seal_armed"},
            // 構えのまま時間が切れると、警報（構えが戻り、しばらく構えられない。隔離兵器が駆けつける）
            {"p8_lab", null, "10", "expire:power"},
            {"snap", null, "30", "phase8_f14_seal_alarm"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..24]"},
            {"cmd", null, "5", "amemaru admin floor seals 14 reset"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 3つ構えた（欄の3つが橙。残りの秒が減っていく）
            {"p8_lab", null, "10", "arm:power"},
            {"cmd", null, "5", "amemaru admin floor seals 14 arm ward"},
            {"cmd", null, "5", "amemaru admin floor seals 14 arm training"},
            {"snap", null, "20", "phase8_f14_seal_hud"},
            // 4つがそろうと、第一隔壁が開く（錠が緑に光る）
            {"cmd", null, "5", "amemaru admin floor seals 14 arm observe"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,41,318.5} 180 -8"},
            {"snap", null, "30", "phase8_f14_gate_open"},
            // 動力棟（青い動力炉と、防衛のできごとの炉の台）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:178.5,41,736.5} 180 8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..48]"},
            {"snap", null, "30", "phase8_f14_power"},
            // 被験者棟（ベッドの列と、同じ日付の名札）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:638.5,41,612.5} 0 8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..48]"},
            {"snap", null, "30", "phase8_f14_ward"},
            // 訓練棟（同期の訓練の床。奥に同期体の二重唱）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:140.5,41,300.5} 130 6"},
            {"snap", null, "30", "phase8_f14_training"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..64]"},
            // 観測棟（レンズの台と星図の壁。見張りの警報ドローン）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:650.5,41,372.5} 180 6"},
            {"snap", null, "30", "phase8_f14_observe"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..64]"},
            // 隔離房（房の列）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:150.5,41,196.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..48]"},
            {"snap", null, "30", "phase8_f14_cells"},
            // 欠落の溜まり（白く欠けた床と、欠落の母塊）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:628.5,41,196.5} 180 8"},
            {"snap", null, "30", "phase8_f14_pool"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..80]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..80]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..80]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..80]"},
            // 14階の敵（中央の広間に並べ、南から見る）と、名のある魔物（同期体の二重唱・欠落の母塊）
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:isolator {f14:400.5,41,490.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:unison {f14:406.5,41,490.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:alarm_drone {f14:412.5,43,490.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:lacuna_mass {f14:418.5,41,490.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:409.5,41,504.5} 180 6"},
            {"snap", null, "30", "phase8_f14_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..60]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:unison {f14:402.5,41,488.5} {NoAI:1b,Rotation:[20f,0f],Amemaru:{variant:\"amemaru:synced_duet\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:lacuna_mass {f14:415.5,41,488.5} {NoAI:1b,Rotation:[-20f,0f],Amemaru:{variant:\"amemaru:lacuna_mother\"}}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,41,508.5} 180 4"},
            {"snap", null, "30", "phase8_f14_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..60]"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 制御室（記録の端末「同期実験・最終日の記録」）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,41,232.5} 180 22"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:isolator,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:unison,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:alarm_drone,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:lacuna_mass,distance=..48]"},
            {"snap", null, "30", "phase8_f14_control"},
            // 同期実験場：同期体の集合コーラス（溶けあった顔・のびる手・椅子の輪の光。ボスは1.5倍の大きさ）
            {"cmd", null, "5", "amemaru admin floor seals 14 solve"},
            {"cmd", null, "5", "amemaru admin floor guardians 14 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,41,236.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f14:408.5,31,128.5} 180 6"},
            {"await_intro", null, "0", "phase8_f14_boss_intro"},
            {"p8_bossfx", null, "0", "f14"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,42,124.5} 180 14"},
            {"snap", null, "20", "phase8_f14_boss"},
            // 手の群れ（前の扇）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f14:408.5,31,80.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 14 hands"},
            {"cmd", null, "1", "execute at @e[type=amemaru:chorus,limit=1] run tp @p ~8 ~8 ~16 facing entity @e[type=amemaru:chorus,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f14_boss_hands"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 斉唱の線（人の方へ、まっすぐな線の印）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f14:408.5,31,106.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 14 lines"},
            {"await_ground", null, "0", "phase8_f14_boss_lines"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 嘆きの輪（まわりの円。押し返す）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f14:408.5,31,84.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 14 wail"},
            {"cmd", null, "1", "execute at @e[type=amemaru:chorus,limit=1] run tp @p ~10 ~10 ~12 facing entity @e[type=amemaru:chorus,limit=1] feet"},
            {"await_mark", null, "3", "phase8_f14_boss_wail"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 第2段階：分裂（輪の上に分かれた体。HPはひとつ）。南の高い所から
            {"cmd", null, "5", "amemaru admin boss hp 14 69"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,52,134.5} 180 34"},
            {"snap", null, "20", "phase8_f14_boss_split"},
            // 分かれた体が歌う（均等に削らないと回復する。光の輪）
            {"cmd", null, "5", "amemaru admin boss skill 14 sing"},
            {"snap", null, "10", "phase8_f14_boss_sing"},
            {"cmd", null, "5", "amemaru admin boss skill 14 merge"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 第3段階：全員同期の儀（椅子の輪の光と、実験場の4つの封印盤）
            {"cmd", null, "5", "amemaru admin boss hp 14 39"},
            {"cmd", null, "20", "amemaru admin boss skill 14 rite"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f14:408.5,44,134.5} 180 20"},
            {"snap", null, "20", "phase8_f14_boss_rite"},
            // 南の封印盤（4つがそろうと、儀が破れて止まる）
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f14:408.5,31,127.5} 180 35"},
            {"snap", null, "20", "phase8_f14_boss_console"},
            {"cmd", null, "5", "amemaru admin boss skill 14 consoles"},
            {"cmd", null, "1", "execute at @e[type=amemaru:chorus,limit=1] run tp @p ^ ^5 ^13 facing entity @e[type=amemaru:chorus,limit=1] feet"},
            {"snap", null, "30", "phase8_f14_boss_stopped"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            // 大技（金の円へ）：同期体の集合を実験場のまん中へ戻し、真上から
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:chorus] {f14:408.5,31,88.5}"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f14:408.5,31,100.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 14 nova_safe"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f14:408.5,57,92.5} 180 90"},
            {"await_ground", null, "30", "phase8_f14_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f14:408.5,31,128.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "kill @e[type=amemaru:chorus_part]"},
            {"cmd", null, "5", "kill @e[type=amemaru:chorus]"},
            {"snap_keep", null, "100", "phase8_f14_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f14_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin floor seals 14 reset"},
            // ---- 12月1日：14日目の剣の仕上げ（ドランとの二人打ち）。武器工房の炉の間の二人打ちの金床へ移ったドラン・手引きの台詞・
            // 拍に合わせて刻む青い火花（右下の欄に回路の数）・打ち上がった場面・結び打ちの剣「ふたつ名」の6つの形と、エミルの金槌
            {"cmd", null, "5", "amemaru admin floor sword reset"},
            {"cmd", null, "5", "amemaru admin day set 14"},
            {"cmd", null, "5", "amemaru admin flag add amemaru:ch3/twin_strike_ready @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch3/twin_strike_done @p"},
            {"cmd", null, "5", "amemaru admin production set @p weapon 5"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "amemaru admin city tp weapon @p"},
            {"cmd", null, "10", "amemaru admin floor sword start @p"},
            {"cmd", null, "40", "execute in minecraft:overworld run tp @p {at:92.5,1,-17.5} -90 18"},
            {"snap", null, "30", "phase8_sword_forge_hall"},
            {"cmd", null, "5", "amemaru admin floor sword auto @p"},
            {"snap", null, "40", "phase8_sword_carve"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "90", "phase8_sword_done"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin floor sword status"},
            // 6つの形（受け取る人の職業に合わせて打ち上がる）と、エミルの金槌：空の小さな床の上で、前から
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "20", "execute as @p at @p run fill ~-4 ~39 ~-4 ~4 ~39 ~4 minecraft:smooth_stone"},
            {"cmd", null, "20", "execute as @p at @p run tp @s ~ ~40 ~ 180 0"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:futatsuna_sword"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_sword_form_knight"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:wizard"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:futatsuna_tome"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_sword_form_wizard"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:futatsuna_bell_staff"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_sword_form_healer"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:archer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:futatsuna_bow"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_sword_form_archer"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:rogue"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:futatsuna_daggers"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_sword_form_rogue"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:futatsuna_gauntlets"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_sword_form_monk"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:emil_strike_hammer"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_sword_emil_hammer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin floor sword reset"},
            {"cmd", null, "5", "amemaru admin production clear @a"},
        };
    }

    private static String[][] cityShots12() {
        return new String[][]{
            // ---- 12月1日：15階「召喚装置の中枢」。はじまりの場面・降り口・回路の大空洞（浮かぶ島と光の橋・北の空の異界観測環）・
            // 第一の結び門と断ち糸の帳・帳をくぐって断ち切られる（右上の結び門の欄・パーティの欄が消える）・ロスト状態（名奪い・
            // 孤立・届かぬ手）・環の基部・断ち糸の回廊・観測装置の区画・白の縁・中枢への橋・15階の敵と名のある魔物・異界観測環の下と
            // 断絶の執行者（白い刃の連撃・外套の糸の薙ぎ・大鋏投げ・断ち切り・名を奪う・孤立の檻・全断絶と鎧が崩れる・大技）・踏破・
            // 異界観測所の扉（白い岩壁が崩れる）・石板がはまる場面・観測所の中の星空・召喚記録（リンク・コアの声・確定文・大結晶の
            // 前の人たち・星空を見上げるノア）
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "15"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor knots 15 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 15 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f15_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 15 entrance @p"},
            {"snap", null, "60", "phase8_f15_entrance"},
            // 回路の大空洞（降り口の岩棚のはしから、浮かぶ島と光の橋と、北の空の環を見わたす）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,41,600.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..64]"},
            {"snap", null, "30", "phase8_f15_cavern"},
            // 第一の結び門（広場の結びの台・断ち糸の帳・門の上の三つの結び目）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,41,462.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..40]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..40]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..40]"},
            {"snap", null, "30", "phase8_f15_gate"},
            // 帳をくぐると、断ち切られる（右上の結び門の欄に「断ち切られている」。パーティの欄から、自分も消える）
            {"party_preview", null, "10"},
            {"cmd", null, "10", "execute in amemaru:tower run tp @p {f15:336.5,41,452.5} 180 6"},
            {"snap", null, "40", "phase8_f15_cut"},
            {"party_clear", null, "5"},
            {"cmd", null, "10", "amemaru admin floor knots 15 reset"},
            // ロスト状態：名奪い（仲間の名前が白い影に）・孤立・届かぬ手（状態のアイコン）
            {"party_preview", null, "10"},
            {"cmd", null, "5", "effect give @p amemaru:lost_nameless 30 0"},
            {"cmd", null, "5", "effect give @p amemaru:lost_isolation 30 0"},
            {"cmd", null, "5", "effect give @p amemaru:lost_unreached 30 0"},
            {"snap", null, "40", "phase8_f15_lost_states"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_nameless"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_isolation"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_unreached"},
            {"party_clear", null, "5"},
            // 第一の結び門が開く
            {"cmd", null, "5", "amemaru admin floor knots 15 solve first"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,41,452.5} 180 6"},
            {"snap", null, "30", "phase8_f15_gate_open"},
            // 環の基部（巨大な環を支える柱と、回路の結び目の台）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,41,400.5} 180 -8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..48]"},
            {"snap", null, "30", "phase8_f15_base"},
            // 断ち糸の回廊（垂れた切れた糸）と、西の結び門
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:170.5,41,380.5} 90 2"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..64]"},
            {"snap", null, "30", "phase8_f15_west"},
            // 観測装置の区画（空の外へ向いたレンズ）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:470.5,41,392.5} -90 2"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..64]"},
            {"snap", null, "30", "phase8_f15_east"},
            // 白の縁（NULLの力が直接及ぶ。白く欠け、音がない）
            {"cmd", null, "5", "amemaru admin floor knots 15 solve"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:98.5,41,214.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..64]"},
            {"snap", null, "40", "phase8_f15_rim"},
            // 中枢への橋（たもとの休み処と、北の中枢の上に浮かぶ環）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,41,316.5} 180 -6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..64]"},
            {"snap", null, "30", "phase8_f15_bridge"},
            // 15階の敵と、名のある魔物（白鋏の処刑人形・主観測機）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,41,394.5} 180 10"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:severing_blade {f15:330.5,41,386.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:innocent_sentry {f15:336.5,41,386.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:runaway_observer {f15:342.5,43,386.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"snap", null, "40", "phase8_f15_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:severing_blade {f15:331.5,41,382.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:shear_puppet\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:runaway_observer {f15:341.5,44,382.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:prime_observer\"}}"},
            {"snap", null, "40", "phase8_f15_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:severing_blade,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:innocent_sentry,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:runaway_observer,distance=..48]"},
            // 異界観測環の下：断絶の執行者（白い仮面・糸の外套・両手の大鋏。ボスは1.5倍の大きさ）
            {"cmd", null, "5", "amemaru admin floor guardians 15 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,41,196.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f15:336.5,41,170.5} 180 6"},
            {"await_intro", null, "0", "phase8_f15_boss_intro"},
            {"p8_bossfx", null, "0", "f15"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,45,146.5} 180 10"},
            {"snap", null, "20", "phase8_f15_boss"},
            // 白い刃の連撃（前の扇を二度）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f15:336.5,41,126.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 15 shears"},
            {"cmd", null, "1", "execute at @e[type=amemaru:executor,limit=1] run tp @p ~8 ~8 ~16 facing entity @e[type=amemaru:executor,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f15_boss_shears"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 外套の糸の薙ぎ（まわりの円）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f15:336.5,41,124.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 15 sweep"},
            {"cmd", null, "1", "execute at @e[type=amemaru:executor,limit=1] run tp @p ~10 ~10 ~12 facing entity @e[type=amemaru:executor,limit=1] feet"},
            {"await_mark", null, "3", "phase8_f15_boss_sweep"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 大鋏投げ（遠くの人への線）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f15:336.5,41,150.5} 180 15"},
            {"cmd", null, "0", "amemaru admin boss skill 15 throw"},
            {"await_ground", null, "0", "phase8_f15_boss_throw"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 断ち切り（ひとりのときは、その人だけ。右上に「断ち切られている」）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f15:336.5,41,140.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 15 sever"},
            {"snap", null, "20", "phase8_f15_boss_sever_mark"},
            {"snap", null, "40", "phase8_f15_boss_severed"},
            {"cmd", null, "5", "amemaru admin floor knots 15 reset"},
            {"cmd", null, "5", "amemaru admin floor knots 15 solve"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 第2段階：名を奪う（名前と姿が白い影に）・孤立の檻（外から叩くと開く）
            {"cmd", null, "5", "amemaru admin boss hp 15 69"},
            {"cmd", null, "20", "amemaru admin boss skill 15 nameless"},
            {"party_preview", null, "10"},
            {"snap", null, "20", "phase8_f15_boss_nameless"},
            {"party_clear", null, "5"},
            {"cmd", null, "5", "effect clear @p amemaru:lost_nameless"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f15:336.5,41,136.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 15 cage"},
            {"view", null, "5", "third"},
            {"snap", null, "30", "phase8_f15_boss_cage"},
            {"view", null, "5", "first"},
            {"cmd", null, "5", "amemaru admin boss skill 15 open_cage"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 第3段階：全断絶（すべてのつながりが切れる。絆がそろうと、白い鎧が崩れる）
            {"cmd", null, "5", "amemaru admin boss hp 15 39"},
            {"cmd", null, "20", "amemaru admin boss skill 15 all_sever"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f15:336.5,44,140.5} 180 14"},
            {"snap", null, "20", "phase8_f15_boss_all_sever"},
            {"cmd", null, "5", "amemaru admin boss skill 15 bonds"},
            {"cmd", null, "1", "execute at @e[type=amemaru:executor,limit=1] run tp @p ^ ^5 ^13 facing entity @e[type=amemaru:executor,limit=1] feet"},
            {"snap", null, "30", "phase8_f15_boss_broken"},
            {"cmd", null, "5", "amemaru admin floor knots 15 reset"},
            {"cmd", null, "5", "amemaru admin floor knots 15 solve"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            // 大技（金の円へ）：執行者を中枢のまん中へ戻し、真上から
            {"cmd", null, "2", "execute in amemaru:tower run tp @e[type=amemaru:executor] {f15:336.5,41,128.5}"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f15:336.5,41,140.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 15 nova_safe"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f15:336.5,70,132.5} 180 90"},
            {"await_ground", null, "30", "phase8_f15_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f15:336.5,41,160.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "kill @e[type=amemaru:executor_cage]"},
            {"cmd", null, "5", "kill @e[type=amemaru:executor]"},
            {"snap_keep", null, "100", "phase8_f15_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f15_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            // 白い岩壁が崩れ、異界観測所の扉が現れる（扉のすぐ上に、石板のくぼみ）
            {"cmd", null, "5", "amemaru admin flag add amemaru:ch3/executor_down"},
            {"cmd", null, "120", "execute in amemaru:tower run tp @p {f15:336.5,41,79.5} 180 -12"},
            {"snap", null, "40", "phase8_f15_observatory_door"},
            // エルネストが駆けつけ、四十年持っていた石板が、くぼみにはまる
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor15/tablet @p"},
            {"snap", null, "220", "phase8_f15_tablet_ernesto"},
            {"snap", null, "300", "phase8_f15_tablet_fit"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "amemaru admin flag add amemaru:ch3/observatory_open"},
            // 観測所の中（北の大きな窓の外に、光の球が浮かぶ星空。七つの大きな灯のうち、ひとつだけ色が違う）
            {"cmd", null, "120", "execute in amemaru:tower run tp @p {f15:336.5,41,62.5} 180 -8"},
            {"snap", null, "40", "phase8_f15_observatory"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f15:336.5,41,40.5} 180 -2"},
            {"snap", null, "30", "phase8_f15_observatory_pedestal"},
            // 召喚記録（リンク・コアの声・画面中央の確定文・大結晶の前の人たち・星空を見上げるノア）
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor15/summon_record @p"},
            {"snap", null, "350", "phase8_f15_summon_core"},
            {"snap", null, "760", "phase8_f15_summon_truth_1"},
            {"snap", null, "160", "phase8_f15_summon_truth_2"},
            {"snap", null, "360", "phase8_f15_summon_lilia"},
            {"snap", null, "560", "phase8_f15_summon_noah"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch3/observatory_open"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch3/executor_down"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch3/summon_truth"},
            {"cmd", null, "5", "amemaru admin floor knots 15 reset"},
            {"cmd", null, "5", "amemaru admin floor guardians 15 reset @p"},
        };
    }

    private static String[][] cityShots13() {
        return new String[][]{
            // ---- 12月6日：16階「天空の回廊」。はじまりの場面・降り口・途切れた始まりの回廊（右上の天門の灯の欄）・ひとりの光の橋・
            // 風見の島・風の谷と上昇気流・古い管理室・雲鯨の浅瀬・大裂け目・天翼兵の宿営・白い空・縁の見張り台から見た世界の縁（東の空の
            // 古代文字の壁）・風切りの回廊・天門と四つの灯（消えている・ともった）・天門の場面（鍵は応えず、ノアが触れると開く）・NULLの声
            // （字幕と全体チャット）・16階の敵と名のある魔物・双翼の止まり木と天門の双翼（槍の突き・風矢の雨・追い風の一閃・挟撃・円舞・
            // 対の契り〈片方が墜ち、もう片方が歌う〉・天風・大技）・踏破
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "16"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor bridges 16 reset"},
            {"cmd", null, "10", "amemaru admin floor gate 16 close"},
            {"cmd", null, "10", "amemaru admin floor tp 16 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f16_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 16 entrance @p"},
            {"snap", null, "60", "phase8_f16_entrance"},
            // 始まりの回廊：途切れた回廊と、向こう岸の台・白い旗（先駆けの風の口）。右上に天門の灯の欄（0/4）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,730.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:gale_echo,distance=..64]"},
            {"snap", null, "30", "phase8_f16_corridor"},
            // ひとりの光の橋（台から伸びる、半ば透ける光の床）
            {"cmd", null, "5", "amemaru admin floor bridges 16 raise first solo"},
            {"snap", null, "40", "phase8_f16_bridge"},
            // 風見の島
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,656.5} 180 -4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:gale_echo,distance=..64]"},
            {"snap", null, "30", "phase8_f16_hub"},
            // 風の谷（白い岩の柱の林）と、上昇気流（青い陶の床の上で、体が浮く）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:300.5,41,640.5} 90 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..80]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:gale_echo,distance=..80]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_herald,distance=..80]"},
            {"snap", null, "30", "phase8_f16_valley"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:200.5,41,565.5} 0 20"},
            {"view", null, "5", "third"},
            {"snap", null, "30", "phase8_f16_updraft"},
            {"view", null, "5", "first"},
            // 古い管理室（奥の端末だけが光っている）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:232.5,41,498.5} 180 10"},
            {"snap", null, "30", "phase8_f16_archive"},
            // 雲鯨の浅瀬（一段低い雲の床と、泳ぐ雲鯨の幼体）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:600.5,35,640.5} -90 2"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:cloud_whale {f16:612.5,37,636.5} {NoAI:1b,Rotation:[90f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:cloud_whale {f16:618.5,38,646.5} {NoAI:1b,Rotation:[70f,0f]}"},
            {"snap", null, "30", "phase8_f16_shallows"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:cloud_whale,distance=..64]"},
            // 大裂け目（まん中の中継の岩）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,578.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:gale_echo,distance=..64]"},
            {"snap", null, "30", "phase8_f16_rift"},
            // 天翼兵の宿営
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,458.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:gale_echo,distance=..64]"},
            {"snap", null, "30", "phase8_f16_camp"},
            // 白い空（何も描かれていない紙のような白。ロストの侵食）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:650.5,41,404.5} 90 0"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_herald,distance=..64]"},
            {"snap", null, "60", "phase8_f16_white_sky"},
            {"cmd", null, "5", "effect clear @p"},
            // 縁の見張り台：東の空が、古代文字の白い壁で終わっている（世界の縁）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:824.5,41,406.5} -90 -14"},
            {"cmd", null, "5", "effect clear @p"},
            {"snap", null, "40", "phase8_f16_world_edge"},
            // 風切りの回廊（細い回廊と、途切れた欄干）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,382.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:gale_echo,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..64]"},
            {"snap", null, "30", "phase8_f16_gale"},
            // 天門（四つの灯は消えている）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,236.5} 180 -8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_herald,distance=..64]"},
            {"snap", null, "30", "phase8_f16_gate"},
            // 四つの灯がともり、鍵穴が金に光る
            {"cmd", null, "5", "amemaru admin floor bridges 16 solve"},
            {"snap", null, "40", "phase8_f16_gate_lamps"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f16:432.5,41,205.5} 180 4"},
            {"snap", null, "30", "phase8_f16_keyhole"},
            // 天門の場面：鍵は回らない。ノアが現れ、門に手を当てると、古代文字が灯って開く
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor16/heaven_gate @p"},
            {"snap", null, "330", "phase8_f16_gate_noah"},
            {"snap", null, "260", "phase8_f16_gate_opening"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "amemaru admin floor gate 16 open"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,214.5} 180 0"},
            {"snap", null, "30", "phase8_f16_gate_open"},
            // NULLの声（塔の上からも、街の空からも同じ声。字幕と、全体チャット）
            {"cmd", null, "5", "amemaru admin floor gate 16 voice"},
            {"snap", null, "330", "phase8_f16_null_voice"},
            {"snap", null, "420", "phase8_f16_null_voice_late"},
            {"await_idle", null, "0"},
            {"snap", null, "200", "phase8_f16_null_chat"},
            // 16階の敵と、名のある魔物（双翼の天翼長・雲鯨の母）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,250.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_herald,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:gale_echo,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:wing_soldier {f16:427.5,41,242.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:cloud_whale {f16:432.5,42,240.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:gale_echo {f16:437.5,43,242.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:white_herald {f16:441.5,44,242.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"snap", null, "40", "phase8_f16_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:cloud_whale,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:gale_echo,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_herald,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:wing_soldier {f16:426.5,41,240.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:wing_captain\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:cloud_whale {f16:438.5,42,236.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:cloud_whale_mother\"}}"},
            {"snap", null, "40", "phase8_f16_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:wing_soldier,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:cloud_whale,distance=..48]"},
            // 双翼の止まり木：天門の双翼（アルエは白金の槍、ルエは風の弓。ボスは1.5倍の大きさ）
            {"cmd", null, "5", "amemaru admin floor guardians 16 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,41,170.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f16:432.5,41,150.5} 180 6"},
            {"await_intro", null, "0", "phase8_f16_boss_intro"},
            {"p8_bossfx", null, "0", "f16"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f16:432.5,47,152.5} 180 12"},
            {"snap", null, "20", "phase8_f16_boss"},
            // 光槍の突き（アルエ。前の細い扇）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f16:432.5,41,104.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 16 thrust"},
            {"cmd", null, "1", "execute at @e[type=amemaru:heaven_wing,limit=1,sort=nearest] run tp @p ~8 ~8 ~14 facing entity @e[type=amemaru:heaven_wing,limit=1,sort=nearest] feet"},
            {"await_mark", null, "5", "phase8_f16_boss_thrust"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 風矢の雨（ルエ。みなの足もとの円）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f16:432.5,41,140.5} 180 10"},
            {"cmd", null, "0", "amemaru admin boss skill 16 rain"},
            {"await_ground", null, "0", "phase8_f16_boss_rain"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 追い風の一閃（ルエ。広い帯。しゃがむと耐えられる）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f16:432.5,41,146.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 16 gale"},
            {"await_ground", null, "0", "phase8_f16_boss_gale"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 対の契り：アルエが墜ち、ルエが呼び戻しの歌を歌う（HPの帯の下に、蘇るまでの秒）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f16:432.5,45,146.5} 180 12"},
            {"cmd", null, "20", "amemaru admin boss skill 16 fall"},
            {"snap", null, "30", "phase8_f16_boss_pact"},
            // ひとりのときは20秒で蘇る（間に合わなかった）。蘇るのを待つ
            {"cmd", null, "460", "amemaru admin debug vitals @a 100 100"},
            // 第2段階（2体を合わせたHPが60%から）：双翼の挟撃（両はしから突っこむ。まん中の金の円で受け止める）・天風
            {"cmd", null, "5", "amemaru admin boss hp 16 15"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f16:432.5,49,150.5} 180 20"},
            {"cmd", null, "0", "amemaru admin boss skill 16 pincer"},
            {"await_ground", null, "10", "phase8_f16_boss_pincer"},
            {"cmd", null, "80", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss skill 16 skywind"},
            {"snap", null, "20", "phase8_f16_boss_skywind"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 双翼の円舞（第3段階の技。背中合わせで、回る2本の帯）
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f16:432.5,60,128.5} 180 60"},
            {"cmd", null, "0", "amemaru admin boss skill 16 dance"},
            {"snap", null, "40", "phase8_f16_boss_dance"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            // 大技（金の円へ）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f16:432.5,41,130.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 16 nova_safe"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f16:432.5,70,118.5} 180 90"},
            {"await_ground", null, "30", "phase8_f16_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f16:432.5,41,150.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            // 2体とも墜ちる：踏破
            {"cmd", null, "5", "amemaru admin boss skill 16 both"},
            {"snap_keep", null, "100", "phase8_f16_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f16_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "kill @e[type=amemaru:heaven_wing]"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch4/heaven_wing_down"},
            {"cmd", null, "5", "amemaru admin floor gate 16 close"},
            {"cmd", null, "5", "amemaru admin floor bridges 16 reset"},
            {"cmd", null, "5", "amemaru admin floor guardians 16 reset @p"},
        };
    }

    private static String[][] cityShots14() {
        return new String[][]{
            // ---- 12月6日：17階「記憶の庭園」。はじまりの場面・花門の降り口・はじめの小径とつぼみの門（右上の記憶の花の欄）・水盤・
            // 助け合いで咲いた花と開いた門・噴水の広場・古い人々の花畑・思い出の花壇（ノアの場面）・管理者の東屋（NULLの観察記録と、
            // NULLの過去の声）・白い花の野・蝶の温室・大つぼみの門（閉じている・開いた）・17階の敵と名のある魔物・庭守りの円庭と
            // 庭守りの人形ハナモリ（刈りこみ・生け垣・剪定〈守りの花のまわりの円〉・白い風〈刈られた花〉・また咲いた花・二つ刈り・
            // 白い種まき・最後の剪定・大技）・踏破
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "17"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor blooms 17 reset"},
            {"cmd", null, "10", "amemaru admin floor tp 17 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f17_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 17 entrance @p"},
            {"snap", null, "60", "phase8_f17_entrance"},
            // はじめの小径：つぼみの門（固く閉じた花びらの扉）と水盤。右上に記憶の花の欄（今日の花 0）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:432.5,41,742.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:garden_doll,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_moth,distance=..64]"},
            {"snap", null, "30", "phase8_f17_first_gate"},
            // 助け合いで咲いた花（門のそばに並ぶ）と、開いた門
            {"cmd", null, "5", "amemaru admin floor blooms 17 bloom first 3"},
            {"snap", null, "60", "phase8_f17_first_gate_open"},
            // 噴水の広場
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:432.5,41,660.5} 180 8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:garden_doll,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_moth,distance=..64]"},
            {"snap", null, "30", "phase8_f17_hub"},
            // 古い人々の花畑（西の門の先）
            {"cmd", null, "5", "amemaru admin floor blooms 17 bloom west 4"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:232.5,41,548.5} 0 10"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:garden_doll,distance=..80]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:thorn_echo,distance=..80]"},
            {"snap", null, "30", "phase8_f17_fields"},
            // 思い出の花壇（塔を登った人たちの金の花。何も咲いていない土がひとつ）と、ノアの場面
            {"cmd", null, "5", "amemaru admin floor blooms 17 bloom north 5"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:432.5,44,508.5} 180 18"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:garden_doll,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_moth,distance=..64]"},
            {"snap", null, "30", "phase8_f17_flowerbed"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:432.5,41,466.5} 180 8"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor17/flowerbed @p"},
            {"snap", null, "420", "phase8_f17_flowerbed_noa"},
            {"snap", null, "330", "phase8_f17_flowerbed_noa_soil"},
            {"await_idle", null, "0"},
            // 管理者の東屋：NULLの観察記録と、NULLの過去の声
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:283.5,41,416.5} 180 14"},
            {"snap", null, "30", "phase8_f17_gazebo"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor17/null_watch @p"},
            {"snap", null, "380", "phase8_f17_null_watch"},
            {"snap", null, "330", "phase8_f17_null_past"},
            {"await_idle", null, "0"},
            // 白い花の野（色も、香りも、声もない。ロストの侵食）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:600.5,41,370.5} 90 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_bloom,distance=..64]"},
            {"snap", null, "60", "phase8_f17_white_field"},
            {"cmd", null, "5", "effect clear @p"},
            // 蝶の温室（東の門の先）
            {"cmd", null, "5", "amemaru admin floor blooms 17 bloom east 4"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:700.5,41,602.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_moth,distance=..64]"},
            {"snap", null, "30", "phase8_f17_greenhouse"},
            // 大つぼみの門（閉じている）。庭じゅうの花がそろうと開く
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:432.5,41,236.5} 180 -6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:thorn_echo,distance=..64]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:garden_doll,distance=..64]"},
            {"snap", null, "30", "phase8_f17_great_gate"},
            {"cmd", null, "5", "amemaru admin floor blooms 17 solve"},
            {"snap", null, "60", "phase8_f17_great_gate_open"},
            // 17階の敵と、名のある魔物（庭師頭・大翅の記憶喰い・古い棘の残響）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:432.5,41,250.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:garden_doll,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:thorn_echo,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:garden_doll {f17:427.5,41,242.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:memory_moth {f17:432.5,43,242.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:thorn_echo {f17:437.5,41,242.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:white_bloom {f17:441.5,41,243.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"snap", null, "40", "phase8_f17_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:garden_doll,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_moth,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:thorn_echo,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_bloom,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:garden_doll {f17:424.5,41,240.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:head_gardener\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:memory_moth {f17:432.5,44,236.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:great_moth\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:thorn_echo {f17:441.5,41,240.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:old_thorn\"}}"},
            {"snap", null, "40", "phase8_f17_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:garden_doll,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:memory_moth,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:thorn_echo,distance=..48]"},
            // 庭守りの円庭：庭守りの人形ハナモリ（つばの広い帽子・大きな剪定鋏。まわりに金の守りの花6本）
            {"cmd", null, "5", "amemaru admin floor guardians 17 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:432.5,41,190.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f17:432.5,41,160.5} 180 6"},
            {"await_intro", null, "0", "phase8_f17_boss_intro"},
            {"p8_bossfx", null, "0", "f17"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f17:432.5,49,160.5} 180 14"},
            {"snap", null, "20", "phase8_f17_boss"},
            // 刈りこみ（前の扇）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f17:432.5,41,104.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 17 snip"},
            {"cmd", null, "1", "execute at @e[type=amemaru:hanamori,limit=1] run tp @p ~8 ~8 ~14 facing entity @e[type=amemaru:hanamori,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f17_boss_snip"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 生け垣（輪の内か外へ）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f17:432.5,41,118.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 17 hedge"},
            {"cmd", null, "1", "execute at @e[type=amemaru:hanamori,limit=1] run tp @p ~12 ~14 ~16 facing entity @e[type=amemaru:hanamori,limit=1] feet"},
            {"await_mark", null, "3", "phase8_f17_boss_hedge"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 剪定：守りの花のそばへ跳び、花のまわりに円（だれかが立てば守られる）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f17:432.5,58,128.5} 180 50"},
            {"cmd", null, "0", "amemaru admin boss skill 17 prune"},
            {"snap", null, "30", "phase8_f17_boss_prune"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            // 白い風：だれもいない花が刈られる（切り株と、散った白い花びら。円庭の全員に「忘却」）
            {"cmd", null, "0", "amemaru admin boss skill 17 cut"},
            {"snap", null, "20", "phase8_f17_boss_wither"},
            {"cmd", null, "40", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"snap", null, "20", "phase8_f17_boss_stump"},
            // 助け合いで、刈られた花がまた咲く
            {"cmd", null, "0", "amemaru admin boss skill 17 regrow"},
            {"snap", null, "30", "phase8_f17_boss_regrow"},
            // 第2段階（65%から）：帽子の花が満開。二つ刈り・白い種まき
            {"cmd", null, "5", "amemaru admin boss hp 17 60"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f17:432.5,58,128.5} 180 50"},
            {"cmd", null, "0", "amemaru admin boss skill 17 twin"},
            {"snap", null, "40", "phase8_f17_boss_twin"},
            {"cmd", null, "140", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "0", "amemaru admin boss skill 17 seeds"},
            {"snap", null, "60", "phase8_f17_boss_seeds"},
            {"cmd", null, "5", "kill @e[type=amemaru:white_bloom]"},
            {"cmd", null, "5", "amemaru admin boss skill 17 regrow"},
            // 第3段階（30%から）：帽子の花が白く枯れる。最後の剪定（残った花をすべて）
            {"cmd", null, "5", "amemaru admin boss hp 17 25"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f17:432.5,62,128.5} 180 55"},
            {"cmd", null, "0", "amemaru admin boss skill 17 final"},
            {"snap", null, "40", "phase8_f17_boss_final"},
            {"cmd", null, "160", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "effect clear @p"},
            // 大技（離れろ）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f17:432.5,41,130.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 17 nova_out"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f17:432.5,70,140.5} 180 70"},
            {"await_ground", null, "30", "phase8_f17_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f17:432.5,41,150.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "kill @e[type=amemaru:white_bloom]"},
            {"cmd", null, "5", "kill @e[type=amemaru:hanamori]"},
            {"snap_keep", null, "100", "phase8_f17_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f17_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch4/hanamori_down"},
            {"cmd", null, "5", "amemaru admin floor blooms 17 null_past off"},
            {"cmd", null, "5", "amemaru admin floor blooms 17 reset"},
            {"cmd", null, "5", "amemaru admin floor guardians 17 reset @p"},
            // ---- 12月7日：17日目の街（その16の2）。結びの教会の内陣の前で、セレナの告白（入口から歩いてくるリリア・「わたくしです」・
            // 「許します」・古い銀の鐘）・23章のユニーク「呼び戻しの鐘」を持った前の姿と一人称・鐘の余韻の光の輪（自分を癒す）・
            // 寄せ書きの画面・大結晶のまわりに浮かぶことば
            {"view", null, "5", "first"},
            {"cmd", null, "5", "amemaru admin day set 17"},
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "40", "amemaru admin city tp church @p"},
            {"cmd", null, "40", "execute in minecraft:overworld run tp @p {at:-94.5,3,0.5} 90 4"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:town/serena_confession @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "150", "phase8_d17_confession_enter"},
            {"snap_keep", null, "300", "phase8_d17_confession"},
            {"snap_keep", null, "1380", "phase8_d17_forgive"},
            {"snap_keep", null, "420", "phase8_d17_bell_shown"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "amemaru admin bell reset"},
            {"cmd", null, "5", "amemaru admin bell give @p"},
            {"cmd", null, "5", "amemaru admin bell status"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "20", "execute as @p at @p run fill ~-4 ~39 ~-4 ~4 ~39 ~4 minecraft:smooth_stone"},
            {"cmd", null, "20", "execute as @p at @p run tp @s ~ ~40 ~ 180 0"},
            {"cmd", null, "5", "amemaru admin level set @p 72"},
            {"cmd", null, "3", "amemaru admin job set @p amemaru:healer"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with amemaru:recall_bell"},
            {"p6_front", null, "10"},
            {"snap", null, "20", "phase8_d17_recall_bell"},
            {"view", null, "5", "first"},
            {"snap", null, "20", "phase8_d17_recall_bell_fp"},
            {"view", null, "5", "third"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 60 100"},
            {"p6_use", null, "6", "0"},
            {"snap", null, "8", "phase8_d17_bell_echo"},
            {"snap", null, "40", "phase8_d17_bell_echo_ring"},
            {"view", null, "5", "first"},
            {"cmd", null, "10", "execute as @p at @p run tp @s ~ ~-40 ~"},
            {"cmd", null, "3", "item replace entity @a weapon.mainhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin board clear"},
            {"cmd", null, "5", "amemaru admin board write @p ずっと、いっしょに。"},
            {"cmd", null, "5", "amemaru admin board open @p"},
            {"snap", null, "20", "phase8_d17_board"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "40", "execute in minecraft:overworld run tp @p {at:-14.5,2,0.5} -90 -18"},
            {"snap", null, "200", "phase8_d17_board_float"},
            {"cmd", null, "5", "amemaru admin board clear"},
            {"cmd", null, "5", "amemaru admin bell reset"},
            {"cmd", null, "5", "amemaru admin level set @p 40"},
        };
    }

    private static String[][] cityShots15() {
        return new String[][]{
            // ---- 12月7日：18階「神域の神殿」。はじまりの場面・白い大階段・列柱の参道・創設者の広間と誓いの碑（右上の誓いの碑の欄）・
            // 欠片の祠・欠片が二つはまった碑・誓いの文の完成（場面）と、碑の前のノアとNULLの声・逆さの回廊（床と天井の天秤の紋）・
            // 書庫の天秤の扉（閉じている・開いた）・封じられた書庫と最終断絶の計画書（NULLの目的）・静寂の聖堂（完全な静寂）・
            // 誓約の石像の間・光喰いの地下堂・18階の敵と名のある魔物・問いの間と問いかけの像（天秤の手・白い裁き・誓いの輪・
            // 天秤の問い〈東西の皿〉・問い〈南北の答えの円〉・隔ての型・委ねの型・疑いの型・大技）・踏破
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "18"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor oath 18 reset"},
            {"cmd", null, "10", "amemaru admin floor oath 18 answers_clear"},
            {"cmd", null, "10", "amemaru admin floor tp 18 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f18_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 18 entrance @p"},
            {"snap", null, "60", "phase8_f18_entrance"},
            // 列柱の参道（白い柱と、剣を立てた騎士）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:432.5,41,742.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:temple_knight,distance=..64]"},
            {"snap", null, "30", "phase8_f18_colonnade"},
            // 創設者の広間と誓いの碑（欠けた4つの言葉）。右上に誓いの碑の欄（欠片 0/4）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:432.5,41,624.5} 180 2"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:temple_knight,distance=..64]"},
            {"snap", null, "30", "phase8_f18_hall"},
            // 欠片の祠（誓約の石像の間の奥。白い台の上に、光る欠片）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:317.5,42,385.5} 180 22"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:oath_statue,distance=..40]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:temple_knight,distance=..40]"},
            {"snap", null, "30", "phase8_f18_shrine"},
            // 欠片が二つはまった碑
            {"cmd", null, "5", "amemaru admin floor oath 18 insert we"},
            {"cmd", null, "5", "amemaru admin floor oath 18 insert connect"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:432.5,41,606.5} 180 -6"},
            {"snap", null, "30", "phase8_f18_slots_half"},
            // 誓いの文の完成（場面）。碑の前のノアと、NULLの声「……まだ、そこにいたのか」
            {"cmd", null, "5", "amemaru admin floor oath 18 solve"},
            {"await_scene", null, "0"},
            {"snap", null, "150", "phase8_f18_oath"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor18/noa @p"},
            {"snap", null, "330", "phase8_f18_noa"},
            {"snap", null, "130", "phase8_f18_noa_null"},
            {"await_idle", null, "0"},
            // 逆さの回廊：床の天秤の紋と、天井の天秤の紋（床と天井に、ところどころ切れ目）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:300.5,41,600.5} 90 -18"},
            {"snap", null, "40", "phase8_f18_gravity"},
            // 書庫の天秤の扉（床の皿と天井の皿）。閉じている・開いた
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:226.5,41,531.5} 180 -8"},
            {"snap", null, "40", "phase8_f18_balance"},
            {"cmd", null, "5", "amemaru admin floor oath 18 balance"},
            {"snap", null, "40", "phase8_f18_balance_open"},
            // 封じられた書庫と、最終断絶の計画書（NULLの目的）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:196.5,41,476.5} 180 12"},
            {"snap", null, "30", "phase8_f18_archive"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor18/plan @p"},
            {"snap", null, "330", "phase8_f18_plan"},
            {"snap", null, "520", "phase8_f18_null_goal"},
            {"snap", null, "360", "phase8_f18_null_fifth"},
            {"await_idle", null, "0"},
            // 静寂の聖堂（完全な静寂。右上に「音のない所」）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:540.5,41,600.5} -90 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:silent_priest,distance=..64]"},
            {"snap", null, "40", "phase8_f18_chapel"},
            // 誓約の石像の間・光喰いの地下堂
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:317.5,41,446.5} 180 8"},
            {"snap", null, "30", "phase8_f18_statues"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:547.5,33,446.5} 180 8"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:light_eater,distance=..64]"},
            {"snap", null, "30", "phase8_f18_undercroft"},
            // 18階の敵と、名のある魔物（神殿騎士団長・沈黙の大司祭・大いなる光喰い）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:432.5,41,252.5} 180 6"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:temple_knight,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:light_eater,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:temple_knight {f18:426.5,41,244.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:oath_statue {f18:431.5,41,243.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:silent_priest {f18:436.5,41,244.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:light_eater {f18:440.5,43,245.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"snap", null, "40", "phase8_f18_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:temple_knight,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:oath_statue,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:silent_priest,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:light_eater,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:temple_knight {f18:424.5,41,241.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:temple_captain\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:silent_priest {f18:432.5,41,240.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:high_priest\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:light_eater {f18:441.5,44,238.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:great_eater\"}}"},
            {"snap", null, "40", "phase8_f18_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:temple_knight,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:silent_priest,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:light_eater,distance=..48]"},
            // 問いの間：問いかけの像（白い大理石の長衣・顔のない白い面に細い一本の線・壊れた環の光輪・金の天秤）
            {"cmd", null, "5", "amemaru admin floor guardians 18 done @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:432.5,41,190.5} 180 4"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f18:432.5,41,160.5} 180 6"},
            {"await_intro", null, "0", "phase8_f18_boss_intro"},
            {"p8_bossfx", null, "0", "f18"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "2", "effect give @p minecraft:slow_falling 300 0 true"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f18:432.5,49,150.5} 180 12"},
            {"snap", null, "20", "phase8_f18_boss"},
            // 天秤の手（前の扇）
            {"cmd", null, "2", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,41,104.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 18 palm"},
            {"cmd", null, "1", "execute at @e[type=amemaru:inquirer,limit=1] run tp @p ~8 ~8 ~14 facing entity @e[type=amemaru:inquirer,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f18_boss_palm"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            // 白い裁き（長い線）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,41,124.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 18 verdict"},
            {"cmd", null, "1", "execute at @e[type=amemaru:inquirer,limit=1] run tp @p ~14 ~12 ~10 facing entity @e[type=amemaru:inquirer,limit=1] feet"},
            {"await_mark", null, "5", "phase8_f18_boss_verdict"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 誓いの輪（輪の内か外へ）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,41,118.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 18 ring"},
            {"cmd", null, "1", "execute at @e[type=amemaru:inquirer,limit=1] run tp @p ~12 ~16 ~18 facing entity @e[type=amemaru:inquirer,limit=1] feet"},
            {"await_mark", null, "3", "phase8_f18_boss_ring"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 天秤の問い：像が天秤を掲げ、東西の皿が光る（同じ数ずつ乗る）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,74,146.5} 180 52"},
            {"cmd", null, "0", "amemaru admin boss skill 18 scales"},
            {"snap", null, "40", "phase8_f18_boss_scales"},
            {"cmd", null, "140", "amemaru admin debug vitals @a 100 100"},
            // 問い：像が浮かび、南北の答えの円（北が「はい」、南が「いいえ」）。HUD に問いと残りの秒
            {"cmd", null, "5", "amemaru admin boss hp 18 65"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,74,156.5} 180 48"},
            {"snap", null, "60", "phase8_f18_boss_question"},
            {"cmd", null, "0", "amemaru admin boss skill 18 answer_yes"},
            {"snap", null, "40", "phase8_f18_boss_answered"},
            // 隔ての型（みなが「孤立」）
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,41,124.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 18 apart"},
            {"snap", null, "30", "phase8_f18_boss_apart"},
            {"cmd", null, "40", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            // 第3段階：問い2（信じる）→ 委ねの型（足もとの委ねの印）・疑いの型（白い影）
            {"cmd", null, "5", "amemaru admin boss hp 18 35"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,74,156.5} 180 48"},
            {"snap", null, "60", "phase8_f18_boss_question2"},
            {"cmd", null, "0", "amemaru admin boss skill 18 answer_yes"},
            {"cmd", null, "40", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,41,124.5} 180 0"},
            {"cmd", null, "0", "amemaru admin boss skill 18 trust"},
            {"cmd", null, "1", "execute at @p run tp @p ~6 ~10 ~8 facing entity @e[type=amemaru:inquirer,limit=1] feet"},
            {"snap", null, "30", "phase8_f18_boss_trust"},
            {"cmd", null, "80", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss skill 18 doubt"},
            {"snap", null, "40", "phase8_f18_boss_doubt"},
            {"cmd", null, "5", "kill @e[type=amemaru:doubt_shadow]"},
            {"cmd", null, "5", "effect clear @p"},
            // 大技（離れろ）
            {"cmd", null, "2", "execute in amemaru:tower run tp @p {f18:432.5,41,130.5} 180 12"},
            {"cmd", null, "0", "amemaru admin boss skill 18 nova_out"},
            {"cmd", null, "1", "execute in amemaru:tower run tp @p {f18:432.5,70,140.5} 180 70"},
            {"await_ground", null, "30", "phase8_f18_boss_nova"},
            {"cmd", null, "120", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f18:432.5,41,150.5} 180 6"},
            {"cmd", null, "2", "effect clear @p minecraft:slow_falling"},
            {"cmd", null, "5", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "kill @e[type=amemaru:doubt_shadow]"},
            {"cmd", null, "5", "kill @e[type=amemaru:inquirer]"},
            {"snap_keep", null, "100", "phase8_f18_boss_defeated"},
            {"snap_keep", null, "120", "phase8_f18_boss_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch4/inquirer_down"},
            {"cmd", null, "5", "amemaru admin floor oath 18 null_goal off"},
            {"cmd", null, "5", "amemaru admin floor oath 18 answers_clear"},
            {"cmd", null, "5", "amemaru admin floor oath 18 reset"},
            {"cmd", null, "5", "amemaru admin floor guardians 18 reset @p"},
        };
    }

    private static String[][] cityShots16() {
        return new String[][]{
            // ---- 12月7日：19階「リンク・コアの守護領域」。はじまりの場面・外殻の縁・外の環と糸の泉・暗い循環路の橋・つながった
            // 循環路（光る導管と結節。右上の循環路の欄）・白の軍勢の集結地と灯台・記録の間（リンク・コアの声）・19階の敵と名のある
            // 魔物・守護領域の前庭と封印・ほどけた封印・四門の環と中枢の扉・守護領域の四門（四門の欄・4つの門の間と番人・門の番人の技・
            // 門のギミック〈結び杭・四色の印・鳴らない鐘・力と守りの台〉）・四門突破と中枢の扉（場面）
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "19"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "10", "amemaru admin floor circuits 19 reset"},
            {"cmd", null, "10", "amemaru admin floor gates 19 close"},
            {"cmd", null, "10", "amemaru admin floor tp 19 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f19_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 19 entrance @p"},
            {"snap", null, "60", "phase8_f19_entrance"},
            // 外の環と糸の泉、暗い循環路の橋（南南東の循環路。泉から中の環の結節へ）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:560.5,54,736.5} facing {f19:500.5,41,596.5}"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ring_warden,distance=..64]"},
            {"snap", null, "40", "phase8_f19_circuit_dark"},
            // つながった循環路（光る導管と結節。右上に循環路の欄）
            {"cmd", null, "5", "amemaru admin floor circuits 19 connect sse"},
            {"snap", null, "60", "phase8_f19_circuit_lit"},
            {"await_idle", null, "0"},
            // 白の軍勢の集結地と、灯台（防衛の祭壇）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:432.5,52,722.5} 180 18"},
            {"snap", null, "40", "phase8_f19_yard"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_host,distance=..80]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:sever_vanguard,distance=..80]"},
            // 記録の間（くもった結晶の壁。古代記録「リンク・コアの声」の台）と、その記録
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:432.5,42,282.5} 0 12"},
            {"snap", null, "30", "phase8_f19_record"},
            {"cmd", null, "5", "amemaru admin story replay amemaru:floor19/core_voice @p"},
            {"snap", null, "160", "phase8_f19_core_voice"},
            {"snap", null, "300", "phase8_f19_core_voice2"},
            {"await_idle", null, "0"},
            // 19階の敵（環の守り手・断絶の尖兵・白の軍勢）と、名のある魔物（大いなる環の守り手・断絶の尖兵長・白の軍勢の旗手）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:432.5,41,270.5} 180 4"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ring_warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:sever_vanguard,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_host,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:ring_warden {f19:425.5,41,257.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:sever_vanguard {f19:432.5,41,256.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:white_host {f19:439.5,41,257.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"snap", null, "40", "phase8_f19_enemies"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ring_warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:sever_vanguard,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_host,distance=..48]"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:ring_warden {f19:424.5,41,256.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:great_warden\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:sever_vanguard {f19:432.5,41,255.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:vanguard_captain\"}}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:white_host {f19:440.5,41,256.5} {NoAI:1b,Rotation:[0f,0f],Amemaru:{variant:\"amemaru:host_bearer\"}}"},
            {"snap", null, "40", "phase8_f19_named"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:ring_warden,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:sever_vanguard,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_host,distance=..48]"},
            // 守護領域の前庭と、南の道の封印（閉じている・ほどけた）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:432.5,46,598.5} 180 8"},
            {"snap", null, "40", "phase8_f19_forecourt"},
            {"cmd", null, "5", "amemaru admin floor circuits 19 solve"},
            {"cmd", null, "5", "amemaru admin floor guardians 19 done @p"},
            {"snap", null, "60", "phase8_f19_seal_open"},
            {"await_idle", null, "0"},
            // 四門の環と中枢の扉の塔（ボスの戦いが始まらない所から）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:432.5,52,506.5} facing {f19:432.5,46,432.5}"},
            {"snap", null, "40", "phase8_f19_domain"},
            // 守護領域の四門：四門の環に入ると、4つの門の間に番人が立つ（右上に四門の欄。12月7日：ギルドで決めた担当の門〈静寂の門〉に枠と印）
            {"cmd", null, "5", "amemaru admin festival gate @p silence"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "20", "execute in amemaru:tower run tp @p {f19:432.5,41,470.5} 180 0"},
            {"await_intro", null, "0", "phase8_f19_boss_intro"},
            {"p8_bossfx", null, "0", "f19"},
            {"cmd", null, "5", "amemaru admin boss party manual"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:432.5,72,478.5} facing {f19:432.5,50,432.5}"},
            {"snap", null, "20", "phase8_f19_boss"},
            // 断絶の門番（北西）と、断絶の門（結び杭のそばに立つ）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:384.5,47,384.5} facing entity @e[type=amemaru:sever_keeper,limit=1] feet"},
            {"snap", null, "30", "phase8_f19_boss_sever"},
            {"cmd", null, "0", "amemaru admin boss skill 19 sever.gate"},
            {"snap", null, "30", "phase8_f19_boss_gate_sever"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            // 忘却の門番（北東）と、忘却の霧・忘却の門（光った印を覚える）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:480.5,47,384.5} facing entity @e[type=amemaru:oblivion_keeper,limit=1] feet"},
            {"snap", null, "30", "phase8_f19_boss_oblivion"},
            {"cmd", null, "0", "amemaru admin boss skill 19 oblivion.special"},
            {"snap", null, "20", "phase8_f19_boss_fog"},
            {"cmd", null, "80", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss skill 19 oblivion.gate"},
            {"snap", null, "25", "phase8_f19_boss_gate_oblivion"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            // 静寂の門番（南東）と、静寂の門（鳴らない鐘）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:480.5,47,480.5} facing entity @e[type=amemaru:silence_keeper,limit=1] feet"},
            {"snap", null, "30", "phase8_f19_boss_silence"},
            {"cmd", null, "0", "amemaru admin boss skill 19 silence.gate"},
            {"snap", null, "30", "phase8_f19_boss_gate_silence"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "effect clear @p"},
            // NULLの門番（南西）と、NULLの門（力の台と守りの台）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:384.5,47,480.5} facing entity @e[type=amemaru:null_keeper,limit=1] feet"},
            {"snap", null, "30", "phase8_f19_boss_null"},
            {"cmd", null, "0", "amemaru admin boss skill 19 null.wave"},
            {"snap", null, "20", "phase8_f19_boss_wave"},
            {"cmd", null, "80", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin boss skill 19 null.gate"},
            {"snap", null, "30", "phase8_f19_boss_gate_null"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "effect clear @p"},
            // 四門突破：番人がみな膝をつき、中枢の扉が開く。リンク・コアの声と、扉に残るノア（場面）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:432.5,41,462.5} 180 2"},
            {"cmd", null, "5", "amemaru admin boss party auto"},
            {"cmd", null, "5", "amemaru admin boss skill 19 break"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "120", "phase8_f19_break"},
            {"snap", null, "500", "phase8_f19_core_gate"},
            {"snap", null, "600", "phase8_f19_core_gate_noa"},
            {"await_idle", null, "0"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f19:432.5,42,456.5} 180 4"},
            {"snap", null, "40", "phase8_f19_door_open"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "kill @e[type=amemaru:gate_core]"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch4/core_gate"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/core_gate_seen"},
            {"cmd", null, "5", "amemaru admin floor gates 19 close"},
            {"cmd", null, "5", "amemaru admin floor circuits 19 reset"},
            {"cmd", null, "5", "amemaru admin floor guardians 19 reset @p"},
        };
    }

    private static String[][] cityShots20() {
        return new String[][]{
            // ---- 12月7日：20階「世界の中枢」（その19）。はじまりの場面・降り口・光の橋とコアの間（リンク・コアの球と12の環。灯って
            // いるのはコネリアの環だけ）・∅の紋と12の環の灯台・断絶の環の足場と結び杭・白の眷属（白の眷属・零の眷属・白の巨眷属）・
            // 出陣式の予告（右の決戦の札）と出陣式の場面（大結晶の前のガルドの号令・リンク・コアの声）・四つの環（環の足場への転移・
            // NULL の投影体と HPの帯・右の決戦の札の共有HPと四つの環・環のギミック・白の眷属の波・環を越える）
            {"view", null, "5", "first"},
            {"cmd", null, "10", "gamemode creative @p"},
            {"p5_build_floor", null, "20", "20"},
            {"await_floor", null, "0"},
            {"cmd", null, "10", "gamemode adventure @p"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin finale stop"},
            {"cmd", null, "5", "amemaru admin festival reset"},
            {"cmd", null, "10", "amemaru admin floor tp 20 enter @p"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_f20_title"},
            {"await_idle", null, "0"},
            {"cmd", null, "20", "amemaru admin floor tp 20 entrance @p"},
            {"snap", null, "60", "phase8_f20_entrance"},
            // 光の橋の上から、コアの間とリンク・コアの球（12の環）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:288.5,41,392.5} facing {f20:288.5,74,288.5}"},
            {"snap", null, "40", "phase8_f20_core"},
            // コアの間（まん中の∅の紋・12の環の灯台）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:294.5,41,318.5} facing {f20:288.5,58,288.5}"},
            {"snap", null, "40", "phase8_f20_hall"},
            // 断絶の環の足場（結び杭・赤い色の輪）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:194.5,41,194.5} facing {f20:168.5,41,168.5}"},
            {"snap", null, "40", "phase8_f20_ring_sever"},
            // 白の眷属・零の眷属・白の巨眷属
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:white_kin {f20:178.5,41,174.5} {NoAI:1b,Rotation:[135f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:zero_kin {f20:174.5,43.5,179.5} {NoAI:1b,Rotation:[135f,0f]}"},
            {"cmd", null, "5", "execute in amemaru:tower run summon amemaru:white_colossus {f20:170.5,41,170.5} {NoAI:1b,Rotation:[135f,0f]}"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:184.5,41,184.5} facing {f20:174.5,42.5,175.5}"},
            {"snap", null, "40", "phase8_f20_kin"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_kin,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:zero_kin,distance=..48]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_colossus,distance=..48]"},
            // 出陣式の予告（右の決戦の札：決戦まで）と、出陣式の場面（大結晶の前）
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "40", "execute in minecraft:overworld run tp @p {at:-24.5,2,0.5} -90 -14"},
            {"cmd", null, "5", "amemaru admin finale prepare 30"},
            {"snap", null, "60", "phase8_f20_prepare"},
            {"cmd", null, "5", "amemaru admin finale start"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "260", "phase8_f20_assembly"},
            {"snap_keep", null, "800", "phase8_f20_assembly_core"},
            {"await_idle", null, "0"},
            // 場面のあと、本隊（この人。役割を決めていない）は環の足場へ（ひとりなので1隊：断絶の環から）
            {"snap", null, "160", "phase8_f20_rings"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:186.5,41,186.5} facing entity @e[type=amemaru:sever_projection,limit=1] feet"},
            {"snap", null, "40", "phase8_f20_projection"},
            {"cmd", null, "0", "amemaru admin finale skill sever gate"},
            {"snap", null, "30", "phase8_f20_ring_gate"},
            {"cmd", null, "200", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "effect clear @p"},
            {"cmd", null, "5", "amemaru admin finale wave sever"},
            {"snap", null, "40", "phase8_f20_wave"},
            {"cmd", null, "5", "amemaru admin finale clear sever"},
            {"snap", null, "40", "phase8_f20_ring_cleared"},
            // ---- 12月7日：最終決戦の段階2「白の侵攻」（その19の2）。前線の補給箱・コアの間に NULL が降りる場面・NULL（共有HPの
            // 帯・右の決戦の札の下限の印）・零化の障壁・零化の波・全断絶・コネリアの「大結晶の防衛」（白の侵攻の波・白の軍勢の大旗手・
            // 補給結晶・教会の祈り）・段階3の入り口（戦いが止まる）
            {"cmd", null, "5", "amemaru admin debug guard @p on"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:184.5,41,184.5} facing {f20:187.5,41,179.5}"},
            {"snap", null, "30", "phase8_f20_front_box"},
            {"cmd", null, "5", "amemaru admin finale invasion"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "120", "phase8_f20_invasion_scene"},
            {"snap_keep", null, "150", "phase8_f20_invasion_scene_null"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:290.5,41,306.5} facing entity @e[type=amemaru:null_body,limit=1] eyes"},
            {"snap", null, "30", "phase8_f20_null"},
            {"cmd", null, "0", "amemaru admin finale null barrier"},
            {"snap", null, "20", "phase8_f20_null_barrier"},
            {"cmd", null, "0", "amemaru admin finale null zero_wave"},
            {"snap", null, "40", "phase8_f20_zero_wave"},
            {"snap", null, "60", "phase8_f20_zero_wave_hit"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin finale null all_sever"},
            {"snap", null, "80", "phase8_f20_all_sever"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            // 12月9日：NULL の増やした技（白い床でも見える、暗い影の上の濃い赤の予兆と、墨・紅・金の演出）。前半の技・後半の技・
            // 終盤の技（共有HPを決めて、段を上げる）
            {"cmd", null, "0", "amemaru admin finale null thread_rain"},
            {"snap", null, "26", "phase8_f20_null_thread_rain"},
            {"cmd", null, "50", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin finale null unravel"},
            {"snap", null, "30", "phase8_f20_null_unravel"},
            {"snap", null, "14", "phase8_f20_null_unravel_hit"},
            {"cmd", null, "50", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin finale pool 45"},
            {"cmd", null, "20", "amemaru admin finale null sever_cross"},
            {"snap", null, "24", "phase8_f20_null_sever_cross"},
            {"snap", null, "14", "phase8_f20_null_sever_cross_diagonal"},
            {"cmd", null, "50", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin finale null line_chain"},
            {"snap", null, "18", "phase8_f20_null_line_chain"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "5", "amemaru admin finale pool 25"},
            {"cmd", null, "20", "amemaru admin finale null lone_mark"},
            {"snap", null, "40", "phase8_f20_null_lone_mark"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin finale null zero_grid"},
            {"snap", null, "34", "phase8_f20_null_zero_grid"},
            {"snap", null, "16", "phase8_f20_null_zero_grid_hit"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            {"cmd", null, "0", "amemaru admin finale null line"},
            {"snap", null, "24", "phase8_f20_null_line_triple"},
            {"cmd", null, "60", "amemaru admin debug vitals @a 100 100"},
            // 前線の補給箱（コアの間の東）：支援隊が補給結晶へ入れた品が届き、ひとつ受け取る
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:313.5,41,299.5} facing {f20:318.5,41.5,296.5}"},
            {"p8_finale", null, "10", "deposit"},
            {"snap", null, "10", "phase8_f20_supply_arrived"},
            {"p8_finale", null, "10", "take"},
            {"snap", null, "20", "phase8_f20_supply_take"},
            // コネリア：白の侵攻の波（塔前広場の北のはしから北門へ）と、白の軍勢の大旗手（3つ目の波の頭）
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "60", "tp @p {at:0.5,1,-116.5} 180 2"},
            {"cmd", null, "5", "summon amemaru:white_standard {at:4.5,2,-128.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "summon amemaru:white_raider {at:-3.5,2,-127.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"cmd", null, "5", "summon amemaru:white_raider {at:-0.5,2,-126.5} {NoAI:1b,Rotation:[0f,0f]}"},
            {"snap_keep", null, "60", "phase8_f20_defense"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_standard,distance=..60]"},
            {"cmd", null, "5", "execute at @p run kill @e[type=amemaru:white_raider,distance=..60]"},
            // 補給結晶（大結晶の南）に、パンを入れる（支援隊）
            {"cmd", null, "60", "tp @p {at:-4.5,1,21.5} 180 10"},
            {"p8_finale", null, "10", "deposit"},
            {"snap_keep", null, "30", "phase8_f20_supply_crystal"},
            // 教会の礼拝堂で、しゃがんで祈る（襲撃の画面と右の決戦の札に、祈りの人数）。祈りが零化の波を和らげる
            {"cmd", null, "60", "tp @p {at:-94.5,3,0.5} 90 4"},
            {"p8_finale", null, "10", "pray"},
            {"snap_keep", null, "40", "phase8_f20_prayer"},
            {"p8_finale", null, "0", "wave"},
            {"snap_keep", null, "30", "phase8_f20_prayer_guard"},
            {"p8_finale", null, "5", "stand"},
            // ---- 12月7日：段階3「問いかけ」・NULLとの対話・段階4「最終断絶」・段階5「結び」（その19の2の2）。大結晶の前で：戦いが止まり、
            // コネリアの防衛は守りきったことになる・問いの場面・答えの画面・答えの光（空へ）とことば・NULL の返答・決戦の加護
            {"cmd", null, "60", "tp @p {at:0.5,1,24.5} 180 -12"},
            {"cmd", null, "5", "amemaru admin finale question"},
            {"snap_keep", null, "40", "phase8_f20_question_hush"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "300", "phase8_f20_question"},
            {"await_idle", null, "0"},
            {"snap", null, "30", "phase8_f20_answer_screen"},
            {"cmd", null, "5", "amemaru admin finale answer @p 1 また会おう"},
            {"snap", null, "40", "phase8_f20_answer_light"},
            {"cmd", null, "5", "amemaru admin finale question next"},
            {"snap", null, "40", "phase8_f20_null_reply"},
            {"cmd", null, "5", "amemaru admin finale question next"},
            {"snap", null, "40", "phase8_f20_blessing"},
            // コアの間で：NULLとの対話（確定の台詞）
            {"cmd", null, "40", "execute in amemaru:tower run tp @p {f20:290.5,41,306.5} facing {f20:288.5,45.5,288.5}"},
            {"cmd", null, "5", "amemaru admin finale question next"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "150", "phase8_f20_dialogue_null"},
            {"snap_keep", null, "250", "phase8_f20_dialogue_serena"},
            {"snap_keep", null, "800", "phase8_f20_dialogue_noa"},
            {"snap_keep", null, "150", "phase8_f20_dialogue_null_broken"},
            {"snap_keep", null, "210", "phase8_f20_dialogue_null_end"},
            {"await_idle", null, "0"},
            // 段階4「最終断絶」：HUD・名前・パーティ表示が消える。ひとりなので、切れたらひとりでしゃがんで結び直す
            {"await_scene", null, "0"},
            {"snap_keep", null, "110", "phase8_f20_severance"},
            {"await_idle", null, "0"},
            {"cmd", null, "10", "amemaru admin debug vitals @a 100 100"},
            {"snap", null, "40", "phase8_f20_severance_hud"},
            {"p8_finale", null, "5", "pray"},
            {"snap", null, "60", "phase8_f20_severance_retie"},
            {"p8_finale", null, "80", "stand"},
            // 結び直しが積み上がり、NULL の核が現れる（段階5「結び」）。合図（3・2・1）・「結べ！」で「結び」キー・光が核を貫く
            {"cmd", null, "5", "amemaru admin finale rebind 20"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "200", "phase8_f20_core"},
            {"await_idle", null, "0"},
            {"cmd", null, "0", "amemaru admin finale musubi"},
            {"snap", null, "20", "phase8_f20_musubi_count"},
            {"p8_finale", null, "45", "key"},
            {"snap", null, "5", "phase8_f20_musubi_light"},
            {"snap_keep", null, "70", "phase8_f20_pierce"},
            {"await_idle", null, "0"},
            // ---- 12月7日：エンディング（その19の3）。核を貫いた場面のあと、リンク・コアが再起動する（20階では、本人を離れたカメラが
            // 球のまわりを回り、12の環がひとつずつ光る）
            {"await_scene", null, "0"},
            {"snap_keep", null, "100", "phase8_ending_reboot"},
            {"snap_keep", null, "200", "phase8_ending_reboot_rings"},
            {"await_idle", null, "0"},
            // コネリアへ帰り（白い画面）、コネリアの場面：塔の頂からの光・遠くの村々へ・療養所・ガルド・ドラン・鐘・石板・コアの最後の台詞・
            // 光の扉とノア（ひとりの自動テストでは二人打ちをした人がいないので、ドランは金槌の名前の下を空けたまま）
            {"await_scene", null, "0"},
            {"snap_keep", null, "120", "phase8_ending_wave"},
            {"snap_keep", null, "180", "phase8_ending_villages"},
            {"snap_keep", null, "330", "phase8_ending_okaeri"},
            {"snap_keep", null, "110", "phase8_ending_tadaima"},
            {"snap_keep", null, "400", "phase8_ending_gard"},
            {"snap_keep", null, "660", "phase8_ending_doran"},
            {"snap_keep", null, "260", "phase8_ending_bell"},
            {"snap_keep", null, "120", "phase8_ending_bell_down"},
            {"snap_keep", null, "360", "phase8_ending_tablet"},
            {"snap_keep", null, "260", "phase8_ending_core_words"},
            {"snap_keep", null, "530", "phase8_ending_door_rise"},
            {"snap_keep", null, "170", "phase8_ending_noa"},
            {"await_idle", null, "0"},
            // 場面のあと：大結晶の南に光の扉が残る（エピローグ）。触れても何も起きず、ひとことだけ
            {"cmd", null, "60", "tp @p {at:0.5,1,17.5} 180 -4"},
            {"snap", null, "40", "phase8_ending_door"},
            {"cmd", null, "5", "tp @p {at:0.5,1,10.5} 180 0"},
            {"snap", null, "15", "phase8_ending_door_touch"},
            // スタッフロール（その19の3の2）：名前・称号・その人らしい一行・寄付者の銘板・物語の人々・制作。流れ終わると「∅」が一瞬（自分で閉じる）
            {"cmd", null, "5", "amemaru admin finale credits @p"},
            {"snap_keep", null, "140", "phase8_credits"},
            {"snap_keep", null, "400", "phase8_credits_cast"},
            {"cmd", null, "500", "amemaru admin finale status"},
            {"cmd", null, "5", "amemaru admin finale ending reset"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/ending_seen @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/core_reboot_seen @p"},
            {"cmd", null, "5", "amemaru admin debug guard @p off"},
            {"cmd", null, "5", "amemaru admin finale stop"},
            {"cmd", null, "5", "kill @e[type=amemaru:white_raider]"},
            {"cmd", null, "5", "kill @e[type=amemaru:white_standard]"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/finale_invasion_seen @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/finale_question_seen @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/finale_dialogue_seen @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/finale_severance_seen @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/finale_core_seen @p"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/finale_pierce_seen @p"},
            {"cmd", null, "5", "kill @e[type=amemaru:white_kin]"},
            {"cmd", null, "5", "kill @e[type=amemaru:zero_kin]"},
            {"cmd", null, "5", "kill @e[type=amemaru:white_colossus]"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:story/finale_assembly_seen @p"},
            {"cmd", null, "5", "effect clear @p"},
        };
    }

    private static String[][] cityShots17() {
        return new String[][]{
            // ---- 12月7日：19日目の街（その18の2）。前夜祭「結びの夜」：ひらく（題と花火・左上の札）・リリアの案内・ガルドの役割登録・
            // 屋台の決戦の料理（料理屋の「決戦の料理」の札）・記念撮影の合図・共同事業の締め切りと満開の大結晶・ガルドの演説と役割の発表・
            // 縁帳の見返し・おひらき・ログアウトのときのリリアの一言
            {"view", null, "5", "first"},
            {"cmd", null, "5", "amemaru admin day set 19"},
            {"cmd", null, "5", "time set 14500"},
            {"cmd", null, "5", "amemaru admin festival reset"},
            {"cmd", null, "5", "amemaru admin project reset amemaru:crystal"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "40", "execute in minecraft:overworld run tp @p {at:-24.5,2,0.5} -90 -14"},
            {"cmd", null, "5", "amemaru admin event start festival"},
            {"snap", null, "30", "phase8_d19_festival_start"},
            {"snap", null, "60", "phase8_d19_fireworks"},
            {"cmd", null, "5", "amemaru admin festival role @p main"},
            {"cmd", null, "5", "amemaru admin festival cheer @p 12"},
            {"snap", null, "80", "phase8_d19_festival_hud"},
            // リリア（ギルドの受付）：前夜祭の案内
            {"cmd", null, "60", "tp @p {at:23.5,3,-78.5} -90 5"},
            {"p6g_talk", null, "10", "lilia"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase8_d19_lilia"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            // ガルド（ギルドの奥）：決戦の役割の登録（本隊・防衛隊・支援隊）
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/promotion_ceremony_done @p"},
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/gard_gate_team_seen @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/gard_battle_role_seen @p"},
            {"cmd", null, "60", "tp @p {at:23.5,3,-82.5} -90 5"},
            {"p6g_talk", null, "10", "gard"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase8_d19_gard_role"},
            {"dialogue_finish", null, "10"},
            {"screen", null, "10", "hold"},
            // 屋台通り：料理屋の画面に「決戦の料理」の札（前夜祭の間だけ）
            {"cmd", null, "5", "give @p minecraft:carrot 2"},
            {"cmd", null, "20", "amemaru admin project restaurant @p"},
            {"snap", null, "20", "phase8_d19_stall"},
            {"p8_festival", null, "10", "regular"},
            {"snap", null, "20", "phase8_d19_stall_regular"},
            {"screen", null, "10", "hold"},
            // 記念撮影の合図（大結晶の前。真ん中に残りの秒）
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "40", "execute in minecraft:overworld run tp @p {at:-24.5,2,0.5} -90 -14"},
            {"cmd", null, "5", "amemaru admin festival photo 5"},
            {"snap", null, "30", "phase8_d19_photo"},
            {"cmd", null, "140", "amemaru admin festival status"},
            // 共同事業の締め切り：目標に届いた大結晶の強化が、その場で完成して満開になる（花びらと光）
            {"cmd", null, "5", "amemaru admin project add amemaru:crystal 400000"},
            {"cmd", null, "5", "amemaru admin festival deadline"},
            {"snap", null, "40", "phase8_d19_bloom"},
            {"snap", null, "100", "phase8_d19_bloom_after"},
            // ガルドの演説（大結晶の前）と、見終えたあとの役割の発表
            {"cmd", null, "5", "amemaru admin festival speech"},
            {"await_scene", null, "0"},
            {"snap_keep", null, "200", "phase8_d19_speech"},
            {"snap_keep", null, "900", "phase8_d19_speech_order"},
            {"await_idle", null, "0"},
            {"snap", null, "20", "phase8_d19_roles"},
            // 縁帳の見返し（ともに過ごした多い順。今夜は結び札を多く贈れる）
            {"cmd", null, "20", "amemaru admin festival status"},
            {"p8_festival", null, "20", "connections"},
            {"snap", null, "20", "phase8_d19_connections"},
            {"screen", null, "10", "hold"},
            // おひらき（題と花火）と、ログアウトのときのリリアの一言
            {"cmd", null, "5", "amemaru admin event stop festival"},
            {"snap", null, "40", "phase8_d19_festival_end"},
            {"p8_festival", null, "5", "farewell"},
            {"screen", null, "10", "hold"},
            {"snap", null, "40", "phase8_d19_farewell"},
            {"cmd", null, "120", "amemaru admin festival reset"},
            {"cmd", null, "5", "amemaru admin project reset amemaru:crystal"},
            {"cmd", null, "5", "time set noon"},
        };
    }

    private static String[][] cityShots18() {
        return new String[][]{
            // ---- 12月7日：19日目の決戦前夜のNPCめぐり（その18の2の2つ目）。前夜祭の夜、主な人たちと話すと、決戦前夜の言葉：
            // リリア（親密度5なら、母のことを自分から）・ドラン（火を落とした工房で刃を研ぐ）・セレナ（教会）・エルネスト（資料室。
            // 最後の一行だけ読めない石板）・ノア（大結晶の記憶の石から、声だけ。親密度が一番高い人に「天門の羽根」）。
            // 23章のユニーク「天門の羽根」（胸の右上の留め具）と「祭りの灯籠」（手に持つ夜の灯り）
            {"view", null, "5", "first"},
            {"cmd", null, "5", "amemaru admin day set 19"},
            {"cmd", null, "5", "time set 14500"},
            {"cmd", null, "5", "amemaru admin festival reset"},
            {"cmd", null, "5", "amemaru admin festival feather reset"},
            {"cmd", null, "5", "amemaru admin flag add amemaru:ch4/festival"},
            {"cmd", null, "5", "amemaru admin bond set @p amemaru:lilia 260"},
            // リリア（ギルドの受付）：母のこと（親密度5）と、確定の言葉
            {"cmd", null, "80", "tp @p {at:23.5,3,-78.5} -90 5"},
            {"p6g_talk", null, "10", "lilia"},
            {"await_dialogue", null, "0"},
            {"dialogue_page", null, "10", "2"},
            {"snap", null, "20", "phase8_d19_eve_lilia_mother"},
            {"dialogue_end", null, "10"},
            {"snap", null, "20", "phase8_d19_eve_lilia"},
            {"dialogue_choose", null, "20", "0"},
            {"dialogue_finish", null, "20"},
            {"screen", null, "10", "hold"},
            // エルネスト（ギルドの2階の資料室）：最後の一行が読めない石板
            {"cmd", null, "60", "tp @p {at:30.5,10,-66.5} -90 8"},
            {"p6g_talk", null, "10", "ernesto"},
            {"await_dialogue", null, "0"},
            {"dialogue_page", null, "10", "3"},
            {"snap", null, "20", "phase8_d19_eve_ernesto"},
            {"dialogue_finish", null, "20"},
            {"screen", null, "10", "hold"},
            // ドラン（武器工房）：火を落とした工房で、黙って刃を研ぐ
            {"cmd", null, "80", "tp @p {at:88.5,2,-12.5} 180 6"},
            {"p6g_talk", null, "10", "doran"},
            {"await_dialogue", null, "0"},
            {"snap", null, "30", "phase8_d19_eve_doran"},
            {"dialogue_page", null, "10", "3"},
            {"snap", null, "20", "phase8_d19_eve_doran_line"},
            {"dialogue_finish", null, "20"},
            {"screen", null, "10", "hold"},
            // セレナ（結びの教会）
            {"cmd", null, "40", "amemaru admin city tp church @p"},
            {"cmd", null, "40", "execute in minecraft:overworld run tp @p {at:-95.0,4,0.5} 90 4"},
            {"p6g_talk", null, "10", "serena"},
            {"await_dialogue", null, "0"},
            {"dialogue_page", null, "10", "3"},
            {"snap", null, "20", "phase8_d19_eve_serena"},
            {"dialogue_finish", null, "20"},
            {"screen", null, "10", "hold"},
            // ノア：大結晶の記憶の石に触れると、声だけ（親密度が一番高い人には、羽根を差し出す）
            {"cmd", null, "5", "amemaru admin bond set @p amemaru:noa 260"},
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "40", "execute in minecraft:overworld run tp @p {at:-11.5,1,0.5} -90 -6"},
            {"cmd", null, "10", "tp @p {at:-11.5,1,0.5} -90 -6"},
            {"p7_stone", null, "20"},
            {"await_dialogue", null, "0"},
            {"dialogue_end", null, "10"},
            {"snap", null, "20", "phase8_d19_eve_noa"},
            {"dialogue_choose", null, "30", "0"},
            {"dialogue_page", null, "10", "1"},
            {"snap", null, "20", "phase8_d19_eve_noa_feather"},
            {"dialogue_finish", null, "20"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "20", "amemaru admin festival feather status"},
            // 天門の羽根（ノアから受け取った品）：手に持って説明文（受け取った人の名前と日）。留め具の枠に着けて、胸の右上の、
            // 古い銀の留め針の羽根を前から（空に小さな床を作って、その上で撮る）
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "20", "execute as @p at @p run fill ~-4 ~39 ~-4 ~4 ~39 ~4 minecraft:smooth_stone"},
            {"cmd", null, "20", "execute as @p at @p run tp @s ~ ~40 ~ 180 0"},
            {"p8_festival", null, "5", "hold:heaven_feather"},
            {"p8u_tooltip", null, "10", "held"},
            {"snap", null, "5", "phase8_d19_heaven_feather_tooltip"},
            {"p8u_tooltip", null, "5", "-"},
            {"p8_clasp", null, "10", "+"},
            {"p8_festival", null, "5", "wear:heaven_feather"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_d19_heaven_feather"},
            {"p8_clasp", null, "5", "-"},
            {"p8_clasp", null, "3", "close"},
            {"view", null, "5", "first"},
            // 祭りの灯籠：運営から贈る（盛り上げのいちばん多い人。ここでは自分へ）。説明文（贈られた人の名前と日）と、夜に手に持つと、
            // まわりが少し明るくなり、灯の粒が舞う
            {"cmd", null, "40", "amemaru admin city tp plaza @p"},
            {"cmd", null, "5", "amemaru admin festival lantern @p"},
            {"p8_festival", null, "5", "hold:festival_lantern"},
            {"p8u_tooltip", null, "10", "held"},
            {"snap", null, "5", "phase8_d19_lantern_tooltip"},
            {"p8u_tooltip", null, "5", "-"},
            {"cmd", null, "5", "time set 18000"},
            {"cmd", null, "60", "execute in minecraft:overworld run tp @p {at:0.5,1,-116.5} 0 10"},
            {"snap", null, "40", "phase8_d19_lantern_hand"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_d19_lantern_night"},
            {"view", null, "5", "first"},
            {"cmd", null, "3", "item replace entity @p weapon.mainhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch4/festival"},
            {"cmd", null, "5", "amemaru admin festival reset"},
            {"cmd", null, "5", "amemaru admin festival feather reset"},
            {"cmd", null, "5", "time set noon"},
        };
    }

    private static String[][] cityShots19() {
        return new String[][]{
            // ---- 12月7日：19日目の決戦前夜のガルド（その18の2の3つ目）。ガルドの依頼「団員の名前」（9日目から。結晶騎士団の遺品11個）・
            // 遺品の説明文・19日目に旧団長の剣と盾「誓いの残り火」を託す（確定の言葉）・剣と盾を持った姿・残り火の誓い（HPが30%を切ると、
            // 燃えさしの粒）
            {"view", null, "5", "first"},
            {"cmd", null, "5", "amemaru admin day set 12"},
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "5", "amemaru admin festival oath reset"},
            {"cmd", null, "5", "amemaru admin quest reset @p amemaru:knight_names"},
            // ほかの物語の会話（昇格式・名前が戻った朝・団長の話・遠征の話・1回目の襲撃のあと）は済んだことにする
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/promotion_ceremony_done @p"},
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/gard_names_back_seen @p"},
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/gard_captain_told @p"},
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/gard_expedition_told @p"},
            {"cmd", null, "2", "amemaru admin flag add amemaru:story/gard_raid1_seen @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/knight_names_started @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/knight_names_done @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/ember_oath_first @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/gard_relics_done_seen @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/gard_eve_seen @p"},
            {"cmd", null, "2", "amemaru admin flag remove amemaru:story/gard_eve_oath_seen @p"},
            // ガルド（ギルドの奥）：団員の遺品を頼む
            {"cmd", null, "60", "tp @p {at:23.5,3,-82.5} -90 5"},
            {"p6g_talk", null, "10", "gard"},
            {"await_dialogue", null, "0"},
            {"dialogue_page", null, "10", "3"},
            {"snap", null, "20", "phase8_d19_gard_request"},
            {"dialogue_finish", null, "20"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin quest start @p amemaru:knight_names"},
            // 1〜5階の遺品（11人分）を持ち物へ。ハロルドの剣帯の説明文
            {"cmd", null, "3", "amemaru admin festival oath relic @p 1"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 2"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 3"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 3"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 4"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 4"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 5"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 5"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 5"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 5"},
            {"cmd", null, "3", "amemaru admin festival oath relic @p 5"},
            {"p8_festival", null, "5", "hold:knight_relic_harold"},
            {"p8u_tooltip", null, "10", "held"},
            {"snap", null, "5", "phase8_d19_relic_tooltip"},
            {"p8u_tooltip", null, "5", "-"},
            // ガルドと話すと、11人分の遺品を渡して依頼を終える（最初の人）
            {"p6g_talk", null, "10", "gard"},
            {"await_dialogue", null, "0"},
            {"dialogue_finish", null, "20"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "20", "amemaru admin festival oath status"},
            // 19日目の前夜祭：ガルドが剣と盾を託す（布をほどく場面と、確定の言葉）
            {"cmd", null, "5", "amemaru admin day set 19"},
            {"cmd", null, "5", "time set 14500"},
            {"cmd", null, "5", "amemaru admin flag add amemaru:ch4/festival"},
            {"p6g_talk", null, "10", "gard"},
            {"await_dialogue", null, "0"},
            {"dialogue_page", null, "10", "3"},
            {"snap", null, "20", "phase8_d19_gard_oath"},
            {"dialogue_end", null, "10"},
            {"snap", null, "20", "phase8_d19_gard_oath_line"},
            {"dialogue_finish", null, "20"},
            {"screen", null, "10", "hold"},
            // 誓いの残り火（Lv80 のナイト）：説明文・前から・HPが30%を切ると燃えさしの粒・一人称
            {"cmd", null, "5", "amemaru admin job set @p amemaru:knight"},
            {"cmd", null, "5", "amemaru admin level set @p 80"},
            {"cmd", null, "5", "time set noon"},
            {"cmd", null, "20", "execute as @p at @p run fill ~-4 ~39 ~-4 ~4 ~39 ~4 minecraft:smooth_stone"},
            {"cmd", null, "20", "execute as @p at @p run tp @s ~ ~40 ~ 180 0"},
            {"p8_festival", null, "5", "hold:ember_oath_sword"},
            {"p8_festival", null, "5", "offhand:ember_oath_shield"},
            {"p8u_tooltip", null, "10", "held"},
            {"snap", null, "5", "phase8_d19_ember_oath_tooltip"},
            {"p8u_tooltip", null, "5", "-"},
            {"p6_front", null, "10"},
            {"snap", null, "30", "phase8_d19_ember_oath"},
            {"cmd", null, "5", "amemaru admin debug vitals @p 20 100"},
            {"snap", null, "40", "phase8_d19_ember_oath_burning"},
            {"cmd", null, "5", "amemaru admin debug vitals @p 100 100"},
            {"view", null, "5", "first"},
            {"snap", null, "20", "phase8_d19_ember_oath_hold"},
            {"cmd", null, "3", "item replace entity @p weapon.mainhand with minecraft:air"},
            {"cmd", null, "3", "item replace entity @p weapon.offhand with minecraft:air"},
            {"cmd", null, "5", "amemaru admin flag remove amemaru:ch4/festival"},
            {"cmd", null, "5", "amemaru admin festival oath reset"},
            {"cmd", null, "5", "time set noon"},
        };
    }

    private static String[][] cityShotsEnd() {
        return new String[][]{
            // 11月26日：見た目と音の設定の画面（Mod の一覧の「設定」から開く）。「曲を試しに聞く」で2階のボスの曲を流す
            // （録った音に、その曲が入っているかを tools/ci/boss_audio.py が確かめる）
            {"p8_settings", null, "20", "open"},
            {"p8_settings", null, "10", "preview"},
            {"snap", null, "20", "phase8_settings"},
            {"p8_settings", null, "200", "-"},
            {"screen", null, "10", "hold"},
            {"cmd", null, "5", "amemaru admin debug guard @p off"},
            {"cmd", null, "10", "gamemode spectator @p"},
            {"hud", null, "5", "off"}};
    }

    private CiScreenshots() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (keepHold && !cityDone && minecraft.player != null && minecraft.screen == null) {
            minecraft.setScreen(new HoldScreen());
        }
        if (minecraft.player == null || !ClientPlayerState.get().hasData() || pendingShot != null) {
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (frames < MIN_FRAMES) {
            return;
        }
        if (stage >= CITY) {
            cityStage(minecraft);
            return;
        }
        switch (stage) {
            case 0 -> {
                if (minecraft.screen != null) {
                    return;
                }
                // 透明な画面を開いておく（自動の確認の側は、画面が開いている間は終了を待つ）。HUDはそのまま見える
                minecraft.setScreen(new HoldScreen());
                if (TOWN_SCOPE) {
                    // 12月15日：街と城壁の外だけ（ほかの写真は撮らない）
                    command(minecraft, "time set noon");
                    command(minecraft, "weather clear");
                    minecraft.options.cloudStatus().set(CloudStatus.OFF);
                    if (minecraft.gameMode != null) {
                        returnMode = minecraft.gameMode.getPlayerMode().getName();
                    }
                    returnPos = minecraft.player.blockPosition();
                    // mc-runtime-test は、開いている画面を毎 tick のはじめに閉じる（-DMcRuntimeGameTestCloseAnyScreen=true）。画面が
                    // 空の tick があると、自動テストが写真の途中で始まる（12月15日の写真では、テストがこの人にエンディングを流し、
                    // 街の場所も替えた）。はじめから、毎 tick の終わりに何も描かない画面を開き直す
                    keepHold = true;
                    AmemaruMod.LOGGER.info("[amemaru] CI: photo scope town (the city, the outskirts and the ending sky camera only)");
                    next(CITY, 40);
                    return;
                }
                if (UI_SCOPE) {
                    // 12月22日：画面だけ（街は建てない）。閉じた画面のあとは、何も描かない画面を開き直す（自動テストを待たせる）
                    command(minecraft, "time set noon");
                    command(minecraft, "weather clear");
                    if (minecraft.gameMode != null) {
                        returnMode = minecraft.gameMode.getPlayerMode().getName();
                    }
                    returnPos = minecraft.player.blockPosition();
                    keepHold = true;
                    AmemaruMod.LOGGER.info("[amemaru] CI: photo scope ui (storage, party name, guild stash and town map screens only)");
                    next(CITY + 3, 40);
                    return;
                }
                // 見本の状態：レベル12、経験値を半分ほど（11月24日からステータスもスキルツリーで振るため、振り分けはしない。
                // ツリーのポイントが残っているので結晶が光る）
                command(minecraft, "amemaru admin level set @a 12");
                command(minecraft, "amemaru admin level exp @a 180");
                // ホットバーとオフハンドの見え方を確かめるためのアイテム
                command(minecraft, "give @a minecraft:diamond_sword");
                command(minecraft, "give @a minecraft:iron_pickaxe");
                command(minecraft, "give @a minecraft:bread 12");
                command(minecraft, "give @a minecraft:torch 64");
                command(minecraft, "item replace entity @a weapon.offhand with minecraft:shield");
                // どんな地形に出ても同じ写真になるよう、30ブロック上の空に15×15の床を作る（立つのは次の段階。
                // 床が届く前に移ると、落ちることがあるため）
                command(minecraft, "time set noon");
                command(minecraft, "weather clear");
                // 床は雲の高さに近いことがあり、雲が演出に重なって見分けにくくなるため、雲を消す
                minecraft.options.cloudStatus().set(CloudStatus.OFF);
                command(minecraft, "execute as @p at @p run fill ~-7 ~29 ~-7 ~7 ~29 ~7 minecraft:deepslate_tiles");
                next(1, 20);
            }
            case 1 -> {
                command(minecraft, "execute as @p at @p run tp @s ~ ~30 ~");
                command(minecraft, "amemaru admin debug vitals @a 82 46");
                next(2, 40);
            }
            case 2 -> {
                // HPを減らした直後（減った分の残像が見える）
                command(minecraft, "amemaru admin debug vitals @a 61 46");
                next(3, 3);
            }
            case 3 -> {
                pendingShot = "hud";
                next(4, 2);
            }
            case 4 -> {
                minecraft.setScreen(new StatusScreen());
                next(5, 10);
            }
            case 5 -> {
                pendingShot = "status";
                next(6, 2);
            }
            case 6 -> {
                minecraft.setScreen(new HoldScreen());
                command(minecraft, "amemaru admin debug vitals @a 18 46");
                next(7, 40);
            }
            case 7 -> {
                pendingShot = "hud_low";
                next(8, 2);
            }
            // ---------------------------------------------------------------- Phase 2：ナイト
            case 8 -> {
                // コマンドの結果の文がチャットに並んで、写真のじゃまにならないようにする
                command(minecraft, "gamerule sendCommandFeedback false");
                command(minecraft, "gamerule logAdminCommands false");
                command(minecraft, "amemaru admin debug vitals @a 82 46");
                if (minecraft.player != null) {
                    minecraft.player.setXRot(15.0F);
                }
                // 操作の説明（チュートリアル）の小窓を出さない
                minecraft.getTutorial().setStep(TutorialSteps.NONE);
                command(minecraft, "amemaru admin job set @a amemaru:knight");
                command(minecraft, "item replace entity @a weapon.mainhand with amemaru:apprentice_sword");
                command(minecraft, "item replace entity @a weapon.offhand with amemaru:apprentice_shield");
                // スキル枠を6つ埋める（呼び声・突進斬り・盾結び・城壁の構え・旋風断・不屈の誓い）
                command(minecraft, "amemaru admin skill learn @a amemaru:knight/shield_bond 1");
                command(minecraft, "amemaru admin skill learn @a amemaru:knight/rampart 1");
                command(minecraft, "amemaru admin skill learn @a amemaru:knight/whirlwind 1");
                command(minecraft, "amemaru admin skill learn @a amemaru:knight/unyielding_vow 1");
                // 目の前（3ブロック先）に訓練人形
                command(minecraft, "execute as @p at @p run amemaru admin dummy 20");
                next(9, 30);
            }
            case 9 -> {
                // 誓気をためておく（旋風断が30使って強くなる）
                command(minecraft, "amemaru admin skill gauge @a 70");
                next(10, 6);
            }
            case 10 -> {
                useSkill(minecraft, 3); // 城壁の構え
                useSkill(minecraft, 0); // 呼び声
                useSkill(minecraft, 4); // 旋風断（訓練人形にダメージの数字）
                next(11, 8);
            }
            case 11 -> {
                clean(minecraft);
                pendingShot = "knight_skills";
                next(12, 2);
            }
            case 12 -> {
                // 11月24日：ツリーの見本として、取れているスキルのとなりのステータスの節を少し取っておく
                takeTreeNodesForShot(6);
                minecraft.setScreen(new SkillTreeScreen());
                treeShot = 0;
                next(13, 10);
            }
            case 13 -> {
                // 11月24日：星座のスキルツリーを、開いたとき・大きな節を選んだとき・全体・ステータスのつまみで撮る
                SkillTreeScreen tree = minecraft.screen instanceof SkillTreeScreen open ? open : null;
                switch (treeShot++) {
                    case 0 -> {
                        clean(minecraft);
                        pendingShot = "skill_tree";
                        next(13, 3);
                    }
                    case 1 -> {
                        if (tree != null) {
                            tree.selectNode(firstTreeNode(jp.amemaru.lostconnection.job.def.SkillTreeDef.Kind.NOTABLE));
                        }
                        next(13, 6);
                    }
                    case 2 -> {
                        clean(minecraft);
                        pendingShot = "skill_tree_node";
                        next(13, 3);
                    }
                    case 3 -> {
                        if (tree != null) {
                            tree.showWholeTree();
                        }
                        next(13, 6);
                    }
                    case 4 -> {
                        clean(minecraft);
                        pendingShot = "skill_tree_all";
                        next(13, 3);
                    }
                    case 5 -> {
                        // 11月28日：まだ取れない奥義は「？？？」で、開く条件だけが見える
                        if (tree != null) {
                            tree.selectNode(firstUltimateNode());
                        }
                        next(13, 6);
                    }
                    case 6 -> {
                        clean(minecraft);
                        pendingShot = "skill_tree_ultimate_hidden";
                        next(13, 3);
                    }
                    case 7 -> {
                        // 12月13日：パッシブツリー（スキルツリーと分けた。パッシブ・ステータスの節・橋・共通の枝）の全体
                        if (tree != null) {
                            tree.showTree(true);
                            tree.showWholeTree();
                        }
                        next(13, 6);
                    }
                    case 8 -> {
                        clean(minecraft);
                        pendingShot = "passive_tree_all";
                        next(13, 3);
                    }
                    case 9 -> {
                        // 12月13日：スキルツリーにもどし、Lv32 から先のスキル（奥義の外の上の段）の全体
                        if (tree != null) {
                            tree.showTree(false);
                            tree.showWholeTree();
                        }
                        next(13, 6);
                    }
                    case 10 -> {
                        clean(minecraft);
                        pendingShot = "skill_tree_late_all";
                        next(13, 3);
                    }
                    case 11 -> {
                        if (tree != null) {
                            tree.showStats();
                        }
                        next(13, 6);
                    }
                    default -> {
                        clean(minecraft);
                        pendingShot = "skill_tree_stats";
                        next(14, 2);
                    }
                }
            }
            case 14 -> {
                // 誓約の結晶に手を当てたときと同じ画面（サーバーから開く）
                IntegratedServer server = minecraft.getSingleplayerServer();
                if (server != null && minecraft.player != null) {
                    java.util.UUID id = minecraft.player.getUUID();
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(id);
                        if (player != null) {
                            JobService.openJobScreen(player, player.blockPosition());
                        }
                    });
                }
                next(15, 15);
            }
            case 15 -> {
                clean(minecraft);
                pendingShot = "job_select";
                next(16, 2);
            }
            // ---------------------------------------------------------------- Phase 2：ウィザード
            case 16 -> {
                minecraft.setScreen(new HoldScreen());
                if (minecraft.player != null) {
                    // 少し下を向いて、陣と流星が近くに落ちるようにする
                    minecraft.player.setXRot(28.0F);
                }
                command(minecraft, "amemaru admin job set @a amemaru:wizard");
                command(minecraft, "item replace entity @a weapon.mainhand with amemaru:apprentice_staff");
                command(minecraft, "item replace entity @a weapon.offhand with minecraft:air");
                command(minecraft, "amemaru admin skill learn @a amemaru:wizard/meteor_shower 1");
                command(minecraft, "amemaru admin skill learn @a amemaru:wizard/chain_lightning 1");
                command(minecraft, "amemaru admin skill learn @a amemaru:wizard/mana_thread 1");
                command(minecraft, "amemaru admin skill learn @a amemaru:wizard/blink 1");
                next(17, 20);
            }
            case 17 -> {
                useSkill(minecraft, 1); // 氷結陣
                next(18, 10);
            }
            case 18 -> {
                useSkill(minecraft, 2); // 流星群（2秒の詠唱。狙いは使った瞬間に決まる）
                // 三人称（後ろから）にして、詠唱のモーション・足もとの陣・狙った地点の印が見えるようにする
                // （正面からだと、目の前の訓練人形がカメラと自分の間に入る）
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (minecraft.player != null) {
                    minecraft.player.setXRot(18.0F);
                }
                next(19, 16);
            }
            case 19 -> {
                clean(minecraft);
                pendingShot = "wizard_cast";
                next(20, 2);
            }
            case 20 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                if (minecraft.player != null) {
                    minecraft.player.setXRot(28.0F);
                }
                // 詠唱の残り（約22tick）＋着弾まで（12tick）
                next(21, 36);
            }
            case 21 -> {
                clean(minecraft);
                pendingShot = "wizard_impact";
                next(22, 2);
            }
            // ---------------------------------------------------------------- スキルの拡張：ナイト
            case 22 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                command(minecraft, "kill @e[type=amemaru:training_dummy]");
                command(minecraft, "amemaru admin job set @a amemaru:knight");
                command(minecraft, "item replace entity @a weapon.mainhand with amemaru:apprentice_sword");
                command(minecraft, "item replace entity @a weapon.offhand with amemaru:apprentice_shield");
                for (String skill : new String[]{"heavy_slash", "oath_circle", "binding_chain", "parry", "oath_release", "leap_slash"}) {
                    command(minecraft, "amemaru admin skill learn @a amemaru:knight/" + skill + " 1");
                }
                next(23, 10);
            }
            case 23 -> {
                setLoadout(0, "knight/heavy_slash");
                setLoadout(1, "knight/oath_circle");
                setLoadout(2, "knight/binding_chain");
                setLoadout(3, "knight/parry");
                setLoadout(4, "knight/oath_release");
                setLoadout(5, "knight/leap_slash");
                spawnDummies(minecraft);
                command(minecraft, "amemaru admin debug vitals @a 100 100");
                if (minecraft.player != null) {
                    minecraft.player.setXRot(12.0F);
                }
                next(24, 20);
            }
            case 24 -> {
                useSkill(minecraft, 1); // 誓いの円陣
                next(25, 10);
            }
            case 25 -> {
                // 溜め斬り：キーを押したまま（押した・離したを直接送る）
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (minecraft.player != null) {
                    minecraft.player.setXRot(22.0F);
                }
                ModNetwork.sendToServer(new UseSkillC2S(9001, UseSkillC2S.PRESS, 0, -1, null));
                next(26, 34);
            }
            case 26 -> {
                clean(minecraft);
                pendingShot = "knight_charge";
                next(27, 2);
            }
            case 27 -> {
                ModNetwork.sendToServer(new UseSkillC2S(9002, UseSkillC2S.RELEASE, 0, -1, null));
                releaseWait = 0;
                next(28, 3);
            }
            case 28 -> {
                // 放ったこと（溜めが終わったこと）がサーバーから届くまで待つ（2秒まで）
                if (ClientPlayerState.get().charging() && releaseWait++ < 40) {
                    return;
                }
                clean(minecraft);
                pendingShot = "knight_heavy_slash";
                next(29, 2);
            }
            case 29 -> {
                // 奥義のもう一つ：天断ち（上位職にして覚える。管理者のコマンドはレベルを見ないので、Lv30 のまま撮る）
                command(minecraft, "amemaru admin level set @a 30");
                command(minecraft, "amemaru admin job promote @a true");
                command(minecraft, "amemaru admin skill learn @a amemaru:knight/heaven_cleave 1");
                command(minecraft, "kill @e[type=amemaru:training_dummy]");
                next(30, 20);
            }
            case 30 -> {
                setLoadout(0, "knight/heaven_cleave");
                spawnDummies(minecraft);
                command(minecraft, "amemaru admin debug vitals @a 100 100");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (minecraft.player != null) {
                    // 少し上を向いて、頭上に形づくられる光の大剣が写るようにする（断つ線は向きの上下に関係なく地面と平行）
                    minecraft.player.setXRot(-8.0F);
                }
                next(31, 16);
            }
            case 31 -> {
                useSkill(minecraft, 0); // 天断ち（1秒の構え）
                releaseWait = 0;
                next(32, 13);
            }
            case 32 -> {
                clean(minecraft);
                pendingShot = "knight_heaven_cleave_cast";
                next(33, 2);
            }
            case 33 -> {
                // 構えの写真を撮る間（画面を写して書き出す間）に断ってしまうため、演出が終わるのを待ち、
                // クールダウンを戻して、もう一度使う（今度は断った直後を写す）
                if (ClientPlayerState.get().castSkill() >= 0 && releaseWait++ < 60) {
                    return;
                }
                command(minecraft, "amemaru admin skill cooldown @a");
                command(minecraft, "amemaru admin debug vitals @a 100 100");
                next(330, 40);
            }
            case 330 -> {
                useSkill(minecraft, 0);
                releaseWait = 0;
                castSeen = false;
                next(331, 1);
            }
            case 331 -> {
                // 構えが始まったのを見てから、終わる（断つ）のを待つ
                boolean casting = ClientPlayerState.get().castSkill() >= 0;
                castSeen |= casting;
                if ((casting || !castSeen) && releaseWait++ < 80) {
                    return;
                }
                // 断った線をななめから見るため、体の向きを右へ回し、地面を見下ろす（演出は地面に残ったまま）
                if (minecraft.player != null) {
                    float yaw = minecraft.player.getYRot() + 50.0F;
                    minecraft.player.setYRot(yaw);
                    minecraft.player.yRotO = yaw;
                    minecraft.player.setYHeadRot(yaw);
                    minecraft.player.setXRot(28.0F);
                    minecraft.player.xRotO = 28.0F;
                }
                next(34, 3);
            }
            case 34 -> {
                clean(minecraft);
                pendingShot = "knight_heaven_cleave";
                next(35, 2);
            }
            case 35 -> {
                // 奥義：天断ちを選び、ツリーのまん中に見せる（11月24日から、奥義は流派の先端の節）
                SkillTreeScreen tree = new SkillTreeScreen();
                minecraft.setScreen(tree);
                int cleave = skillIndex("knight/heaven_cleave");
                if (cleave >= 0) {
                    tree.select(cleave);
                }
                next(36, 10);
            }
            case 36 -> {
                clean(minecraft);
                pendingShot = "knight_ultimate_tree";
                next(37, 2);
            }
            case 37 -> {
                minecraft.setScreen(new HoldScreen());
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                next(40, 30);
            }
            // ---------------------------------------------------------------- スキルの拡張：ウィザード
            case 40 -> {
                command(minecraft, "kill @e[type=amemaru:training_dummy]");
                command(minecraft, "amemaru admin job set @a amemaru:wizard");
                command(minecraft, "item replace entity @a weapon.mainhand with amemaru:apprentice_staff");
                command(minecraft, "item replace entity @a weapon.offhand with minecraft:air");
                for (String skill : new String[]{"icicle", "frost_wave", "thunderbolt", "star_burst", "light_veil", "lamp_barrage"}) {
                    command(minecraft, "amemaru admin skill learn @a amemaru:wizard/" + skill + " 1");
                }
                next(41, 10);
            }
            case 41 -> {
                setLoadout(0, "wizard/frost_wave");
                setLoadout(1, "wizard/frost_circle");
                setLoadout(2, "wizard/icicle");
                setLoadout(3, "wizard/thunderbolt");
                setLoadout(4, "wizard/star_burst");
                setLoadout(5, "wizard/light_veil");
                spawnDummies(minecraft);
                command(minecraft, "amemaru admin debug vitals @a 100 100");
                next(42, 20);
            }
            case 42 -> {
                // 敵の頭の上の印：凍え4つ・星痕3つ・感電
                command(minecraft, "amemaru admin debug status @e[type=amemaru:training_dummy] chill 4");
                command(minecraft, "amemaru admin debug status @e[type=amemaru:training_dummy] brand 3");
                command(minecraft, "amemaru admin debug status @e[type=amemaru:training_dummy] shock 8");
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (minecraft.player != null) {
                    minecraft.player.setXRot(16.0F);
                }
                next(43, 8);
            }
            case 43 -> {
                clean(minecraft);
                pendingShot = "status_marks";
                next(44, 2);
            }
            case 44 -> {
                useSkill(minecraft, 0); // 凍てつく波動（凍えが3つ以上なので凍結）
                next(45, 5);
            }
            case 45 -> {
                clean(minecraft);
                pendingShot = "wizard_frost_wave";
                next(46, 2);
            }
            case 46 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                if (minecraft.player != null) {
                    minecraft.player.setXRot(10.0F);
                }
                useSkill(minecraft, 2); // 氷柱（凍結を砕く。11月30日から0.5秒の短い詠唱のあとに撃つ）
                next(47, 13);
            }
            case 47 -> {
                clean(minecraft);
                pendingShot = "wizard_icicle";
                next(48, 2);
            }
            case 48 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (minecraft.player != null) {
                    minecraft.player.setXRot(16.0F);
                }
                useSkill(minecraft, 4); // 星爆（11月30日から0.5秒の短い詠唱）
                next(49, 15);
            }
            case 49 -> {
                clean(minecraft);
                pendingShot = "wizard_star_burst";
                next(50, 2);
            }
            case 50 -> {
                command(minecraft, "amemaru admin debug vitals @a 100 100");
                if (minecraft.player != null) {
                    minecraft.player.setXRot(24.0F);
                }
                useSkill(minecraft, 3); // 雷霆（11月30日から0.8秒の短い詠唱。放って0.4秒後に落ちる）
                next(63, 6);
            }
            case 63 -> {
                // 短い詠唱の構え（杖を胸の前に立てる。歩ける）と、足もとの詠唱の印
                clean(minecraft);
                pendingShot = "wizard_chant_short";
                next(64, 2);
            }
            case 64 -> next(51, 17);
            case 51 -> {
                clean(minecraft);
                pendingShot = "wizard_thunderbolt";
                next(52, 2);
            }
            case 52 -> {
                useSkill(minecraft, 5); // 光の帳（味方がいないので自分に）
                next(53, 8);
            }
            case 53 -> {
                clean(minecraft);
                pendingShot = "wizard_light_veil";
                next(54, 2);
            }
            case 54 -> {
                // 奥義のもう一つ：氷華の檻（職業を替えたので、上位職にし直して覚える）
                command(minecraft, "amemaru admin job promote @a true");
                command(minecraft, "amemaru admin skill learn @a amemaru:wizard/ice_garden 1");
                command(minecraft, "amemaru admin debug vitals @a 100 100");
                next(55, 16);
            }
            case 55 -> {
                setLoadout(0, "wizard/ice_garden");
                if (minecraft.player != null) {
                    minecraft.player.setXRot(22.0F);
                }
                next(56, 6);
            }
            case 56 -> {
                useSkill(minecraft, 0); // 氷華の檻（2秒の詠唱）
                releaseWait = 0;
                next(57, 28);
            }
            case 57 -> {
                clean(minecraft);
                pendingShot = "wizard_ice_garden_cast";
                next(58, 2);
            }
            case 58 -> {
                // 詠唱が終わるまで待ち、着弾（0.4秒後）で花が咲いたところを写す
                if (ClientPlayerState.get().castSkill() >= 0 && releaseWait++ < 80) {
                    return;
                }
                next(59, 14);
            }
            case 59 -> {
                clean(minecraft);
                pendingShot = "wizard_ice_garden";
                next(60, 2);
            }
            case 60 -> {
                // ウィザードのスキルツリー（星爆を選んで、組み合わせの説明を見せる）
                SkillTreeScreen tree = new SkillTreeScreen();
                minecraft.setScreen(tree);
                int starBurst = skillIndex("wizard/star_burst");
                if (starBurst >= 0) {
                    tree.select(starBurst);
                }
                next(61, 10);
            }
            case 61 -> {
                clean(minecraft);
                pendingShot = "wizard_skill_tree";
                next(62, 2);
            }
            case 62 -> {
                // 11月30日：長い詠唱の説明（流星群を選ぶ。止まって唱える・強い一撃で途切れる・隙の敵に大きく）
                int meteor = skillIndex("wizard/meteor_shower");
                if (minecraft.screen instanceof SkillTreeScreen tree && meteor >= 0) {
                    tree.select(meteor);
                }
                next(65, 10);
            }
            case 65 -> {
                clean(minecraft);
                pendingShot = "wizard_skill_tree_long";
                next(66, 2);
            }
            case 66 -> {
                // 11月30日：型（核の下の段。大詠唱を選ぶ。型・レベル・ポイント・説明・取ると取れなくなる型）
                if (minecraft.screen instanceof SkillTreeScreen tree) {
                    tree.selectNode("f:grand");
                }
                next(67, 10);
            }
            case 67 -> {
                clean(minecraft);
                pendingShot = "wizard_form_tree";
                next(68, 2);
            }
            case 68 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                // スキルツリーを閉じ、透明な画面に替える（画面を開いたままにして、自動の確認の終了を待たせる）
                minecraft.setScreen(new HoldScreen());
                next(P3, 0);
            }
            // ---------------------------------------------------------------- Phase 3：敵・ドロップ・装備・工房・図鑑
            case P3 -> {
                clean(minecraft);
                command(minecraft, "kill @e[type=amemaru:training_dummy]");
                command(minecraft, "execute as @p at @p run amemaru admin enemy clear");
                command(minecraft, "gamemode creative @a");
                command(minecraft, "amemaru admin job set @a amemaru:knight");
                command(minecraft, "amemaru admin production set @a weapon 3");
                // 前の写真の演出（氷華の檻の花など）が届かない、山や木より高い所（同じ場所の真上の y=230）に床を敷いて移る
                // （敵が動いても落ちない広さ。真上なら、その場所はもう読み込まれている）。撮り終えたら床を消して元の場所へ戻る。南（+Z）を向く
                p3Return = minecraft.player == null ? null : minecraft.player.blockPosition();
                if (p3Return != null) {
                    command(minecraft, String.format(Locale.ROOT,
                            "fill %d %d %d %d %d %d minecraft:deepslate_tiles replace minecraft:air",
                            p3Return.getX() - 10, P3_FLOOR, p3Return.getZ() - 10, p3Return.getX() + 10, P3_FLOOR, p3Return.getZ() + 10));
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 12",
                            p3Return.getX() + 0.5, P3_FLOOR + 1, p3Return.getZ() + 0.5));
                }
                // 1階の4種類の敵を、こちらを向かせて並べる（動かない）
                command(minecraft, "execute as @p at @p run summon amemaru:tsunomofu ~-3.2 ~ ~5 {NoAI:1b,Rotation:[200f,0f]}");
                command(minecraft, "execute as @p at @p run summon amemaru:ishikure_soldier ~-1 ~ ~6.5 {NoAI:1b,Rotation:[180f,0f]}");
                command(minecraft, "execute as @p at @p run summon amemaru:kakekiba_wolf ~1.6 ~ ~5 {NoAI:1b,Rotation:[150f,0f]}");
                command(minecraft, "execute as @p at @p run summon amemaru:crystal_bee ~3.6 ~1.3 ~5.6 {NoAI:1b,Rotation:[205f,0f]}");
                CiPhase3.onServer(minecraft, CiPhase3::fillBestiary);
                next(P3 + 1, 60);
            }
            case P3 + 1 -> {
                clean(minecraft);
                pendingShot = "enemies";
                next(P3 + 2, 2);
            }
            case P3 + 2 -> {
                // 石くれ兵と欠け牙の狼を動かし、こちらに気づかせる（クリエイティブでは狙われないため、アドベンチャーにする）
                command(minecraft, "data merge entity @e[type=amemaru:ishikure_soldier,limit=1,sort=nearest] {NoAI:0b}");
                command(minecraft, "data merge entity @e[type=amemaru:kakekiba_wolf,limit=1,sort=nearest] {NoAI:0b}");
                command(minecraft, "gamemode adventure @a");
                releaseWait = 0;
                next(P3 + 3, 5);
            }
            case P3 + 3 -> {
                // 予兆（突進の帯・叩きつけの円）が出るまで待つ（出なくても、15秒で次へ）
                if (!CiPhase3.anyTelegraph(minecraft) && releaseWait++ < 300) {
                    return;
                }
                next(P3 + 4, 7);
            }
            case P3 + 4 -> {
                clean(minecraft);
                pendingShot = "enemy_telegraph";
                next(P3 + 5, 2);
            }
            case P3 + 5 -> {
                command(minecraft, "gamemode creative @a");
                command(minecraft, "execute as @p at @p run amemaru admin enemy clear");
                command(minecraft, "kill @e[type=amemaru:loot_item]");
                command(minecraft, "amemaru admin debug vitals @a 100 100");
                command(minecraft, "execute as @p at @p run tp @s ~ ~ ~ 0 25");
                CiPhase3.onServer(minecraft, CiPhase3::rareDrop);
                next(P3 + 6, 24);
            }
            case P3 + 6 -> {
                clean(minecraft);
                pendingShot = "rare_drop";
                next(P3 + 7, 2);
            }
            case P3 + 7 -> {
                command(minecraft, "kill @e[type=amemaru:loot_item]");
                command(minecraft, "execute as @p at @p run tp @s ~ ~ ~ 0 8");
                CiPhase3.onServer(minecraft, CiPhase3::equipPlate);
                // レアドロップの知らせが消えるまで待つ
                next(P3 + 8, 60);
            }
            case P3 + 8 -> {
                clean(minecraft);
                pendingShot = "weapon_first_person";
                next(P3 + 9, 2);
            }
            case P3 + 9 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                next(P3 + 10, 12);
            }
            case P3 + 10 -> {
                clean(minecraft);
                pendingShot = "gear_plate";
                next(P3 + 11, 2);
            }
            case P3 + 11 -> {
                command(minecraft, "amemaru admin job set @a amemaru:wizard");
                CiPhase3.onServer(minecraft, CiPhase3::equipRobe);
                next(P3 + 12, 30);
            }
            case P3 + 12 -> {
                clean(minecraft);
                pendingShot = "gear_robe";
                next(P3 + 13, 2);
            }
            case P3 + 13 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.setScreen(new CiPhase3.TooltipScreen(CiPhase3.tooltipSamples(minecraft)));
                next(P3 + 14, 10);
            }
            case P3 + 14 -> {
                clean(minecraft);
                pendingShot = "gear_tooltips";
                next(P3 + 15, 2);
            }
            case P3 + 15 -> {
                ModNetwork.sendToServer(new AccessoryActionC2S(AccessoryActionC2S.Action.OPEN, 0, false));
                next(P3 + 16, 15);
            }
            case P3 + 16 -> {
                clean(minecraft);
                pendingShot = "accessory_screen";
                next(P3 + 17, 2);
            }
            case P3 + 17 -> {
                if (minecraft.player != null) {
                    minecraft.player.closeContainer();
                }
                minecraft.setScreen(new HoldScreen());
                command(minecraft, "amemaru admin job set @a amemaru:knight");
                CiPhase3.onServer(minecraft, CiPhase3::prepareWorkshop);
                // 目の前（南へ2ブロック）に武器の工房の台。こちら（北）を向かせる
                workbench = minecraft.player == null ? null : minecraft.player.blockPosition().south(2);
                command(minecraft, "execute as @p at @p run setblock ~ ~ ~2 amemaru:weapon_workbench[facing=north]");
                next(P3 + 18, 15);
            }
            case P3 + 18 -> {
                if (workbench != null) {
                    CiPhase3.useWorkbench(minecraft, workbench);
                }
                next(P3 + 19, 15);
            }
            case P3 + 19 -> {
                clean(minecraft);
                pendingShot = "workshop";
                next(P3 + 20, 2);
            }
            case P3 + 20 -> {
                CiPhase3.placeOnWorkbench(minecraft);
                if (minecraft.screen instanceof WorkshopScreen workshop) {
                    workshop.selectTab(1);
                }
                next(P3 + 21, 10);
            }
            case P3 + 21 -> {
                clean(minecraft);
                pendingShot = "workshop_enhance";
                next(P3 + 22, 2);
            }
            case P3 + 22 -> {
                if (minecraft.player != null) {
                    minecraft.player.closeContainer();
                }
                BestiaryScreen bestiary = new BestiaryScreen();
                minecraft.setScreen(bestiary);
                bestiary.select(AmemaruMod.id("kakekiba_wolf"));
                next(P3 + 23, 12);
            }
            case P3 + 23 -> {
                clean(minecraft);
                pendingShot = "bestiary";
                next(P3 + 24, 2);
            }
            case P3 + 24 -> {
                // 後片づけ（台・装備・アクセサリー・持ち物）。元の場所へ戻って、建物の写真へ
                minecraft.setScreen(new HoldScreen());
                command(minecraft, "execute as @p at @p run setblock ~ ~ ~2 minecraft:air");
                command(minecraft, "amemaru admin production clear @a");
                CiPhase3.onServer(minecraft, CiPhase3::cleanup);
                if (p3Return != null) {
                    // 床を消してから戻る（後の建物の見本が、同じ場所の上に建つため）
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f", p3Return.getX() + 0.5, p3Return.getY(),
                            p3Return.getZ() + 0.5));
                    command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air",
                            p3Return.getX() - 10, P3_FLOOR, p3Return.getZ() - 10, p3Return.getX() + 10, P3_FLOOR, p3Return.getZ() + 10));
                }
                next(GEAR, 40);
            }
            // ---------------------------------------------------------------- 装備のデザイン：水門の鍵盾（docs/gear/floodgate_key_shield.md）
            case GEAR -> {
                clean(minecraft);
                command(minecraft, "gamemode creative @a");
                command(minecraft, "time set noon");
                command(minecraft, "weather clear");
                command(minecraft, "amemaru admin job set @a amemaru:knight");
                // Phase 3と同じく、同じ場所の真上（読み込み済み）の空に床を敷いて撮る。南（+Z）を向く
                gearReturn = minecraft.player == null ? null : minecraft.player.blockPosition();
                if (gearReturn != null) {
                    command(minecraft, String.format(Locale.ROOT,
                            "fill %d %d %d %d %d %d minecraft:smooth_stone replace minecraft:air",
                            gearReturn.getX() - 8, P3_FLOOR, gearReturn.getZ() - 4, gearReturn.getX() + 8, P3_FLOOR, gearReturn.getZ() + 12));
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 10",
                            gearReturn.getX() + 0.5, P3_FLOOR + 1, gearReturn.getZ() + 0.5));
                }
                CiPhase3.onServer(minecraft, CiGear::equipShield);
                next(GEAR + 1, 40);
            }
            case GEAR + 1 -> {
                clean(minecraft);
                pendingShot = "shield_first_person";
                next(GEAR + 2, 2);
            }
            case GEAR + 2 -> {
                CiGear.block(minecraft, true);
                next(GEAR + 3, 12);
            }
            case GEAR + 3 -> {
                clean(minecraft);
                pendingShot = "shield_blocking";
                next(GEAR + 4, 2);
            }
            case GEAR + 4 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                next(GEAR + 5, 10);
            }
            case GEAR + 5 -> {
                clean(minecraft);
                pendingShot = "shield_third_person_front";
                next(GEAR + 6, 2);
            }
            case GEAR + 6 -> {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                next(GEAR + 7, 10);
            }
            case GEAR + 7 -> {
                clean(minecraft);
                pendingShot = "shield_third_person_back";
                next(GEAR + 8, 2);
            }
            case GEAR + 8 -> {
                // 盾を下ろし、ゲームの中の4方向（表示用のエンティティ）を、少し離れて正面から撮る。
                // 左から正面・側面・背面・反対の側面（90度ずつ回す）。手が写らないよう、観戦モードにする
                CiGear.block(minecraft, false);
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                hideHud = true;
                command(minecraft, "gamemode spectator @a");
                if (gearReturn != null) {
                    double x = gearReturn.getX() + 0.5;
                    double z = gearReturn.getZ() + 0.5;
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 0", x, P3_FLOOR + 1, z));
                    // 南を向くと、画面の左は東（+X）。向き0で表が北（こちら）を向く
                    float[] yaws = {0.0F, 90.0F, 180.0F, 270.0F};
                    for (int k = 0; k < yaws.length; k++) {
                        command(minecraft, CiGear.turnaround(x + 4.5 - 3.0 * k, P3_FLOOR + 2.62, z + 7.0, yaws[k]));
                    }
                }
                next(GEAR + 9, 30);
            }
            case GEAR + 9 -> {
                clean(minecraft);
                pendingShot = "shield_turnaround";
                next(GEAR + 10, 2);
            }
            case GEAR + 10 -> {
                command(minecraft, "time set midnight");
                next(GEAR + 11, 30);
            }
            case GEAR + 11 -> {
                clean(minecraft);
                pendingShot = "shield_turnaround_night";
                next(GEAR + 12, 2);
            }
            case GEAR + 12 -> {
                // 作り直した装備（見習い・古代石）：表示用のエンティティで横に並べる（正面）
                command(minecraft, "kill @e[tag=amemaru_ci_gear]");
                command(minecraft, "time set noon");
                lineup(minecraft, 0.0F);
                next(GEAR + 13, 30);
            }
            case GEAR + 13 -> {
                clean(minecraft);
                pendingShot = "gear_lineup_redesign";
                next(GEAR + 14, 2);
            }
            case GEAR + 14 -> {
                command(minecraft, "kill @e[tag=amemaru_ci_gear]");
                lineup(minecraft, 90.0F);
                next(GEAR + 15, 20);
            }
            case GEAR + 15 -> {
                clean(minecraft);
                pendingShot = "gear_lineup_redesign_side";
                next(GEAR + 16, 2);
            }
            case GEAR + 16 -> {
                // 三人称の持ち方：防具立てに持たせる（右手に武器、左手に盾）
                command(minecraft, "kill @e[tag=amemaru_ci_gear]");
                if (gearReturn != null) {
                    double x = gearReturn.getX() + 0.5;
                    double z = gearReturn.getZ() + 4.5;
                    String[][] hands = {{"apprentice_sword", "apprentice_shield"}, {"apprentice_greatsword", null},
                            {"apprentice_staff", null}, {"ancient_stone_sword", "ancient_stone_shield"},
                            {"ancient_stone_greatsword", null}, {"ancient_stone_staff", null}};
                    for (int k = 0; k < hands.length; k++) {
                        command(minecraft, CiGear.stand(hands[k][0], hands[k][1], x + 4.5 - 1.8 * k, P3_FLOOR + 1, z, 180.0F));
                    }
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 12", x, P3_FLOOR + 1, gearReturn.getZ() + 0.5));
                }
                next(GEAR + 17, 30);
            }
            case GEAR + 17 -> {
                clean(minecraft);
                pendingShot = "gear_stands_redesign";
                next(GEAR + 18, 2);
            }
            case GEAR + 18 -> {
                // 一人称：見習いの剣と盾
                command(minecraft, "kill @e[tag=amemaru_ci_gear]");
                command(minecraft, "gamemode creative @a");
                hideHud = false;
                if (gearReturn != null) {
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 8", gearReturn.getX() + 0.5, P3_FLOOR + 1,
                            gearReturn.getZ() + 0.5));
                }
                CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "apprentice_sword", "apprentice_shield"));
                next(GEAR + 19, 30);
            }
            case GEAR + 19 -> {
                clean(minecraft);
                pendingShot = "gear_fp_apprentice";
                next(GEAR + 20, 2);
            }
            case GEAR + 20 -> {
                CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "ancient_stone_greatsword", null));
                next(GEAR + 21, 20);
            }
            case GEAR + 21 -> {
                clean(minecraft);
                pendingShot = "gear_fp_ancient_greatsword";
                next(GEAR + 22, 2);
            }
            case GEAR + 22 -> {
                CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "ancient_stone_staff", null));
                next(GEAR + 23, 20);
            }
            case GEAR + 23 -> {
                clean(minecraft);
                pendingShot = "gear_fp_ancient_staff";
                next(GEAR + 24, 2);
            }
            case GEAR + 24 -> {
                // 作り直した防具：防具立てに着せる（重鎧の前・後ろ、法衣の前・後ろ）
                armorStands(minecraft, 180.0F, 0.0F);
                next(GEAR + 25, 40);
            }
            case GEAR + 25 -> {
                clean(minecraft);
                pendingShot = "gear_armor_redesign";
                next(GEAR + 26, 2);
            }
            case GEAR + 26 -> {
                // 斜めから（前は右斜め前、後ろは左斜め後ろ）
                armorStands(minecraft, 145.0F, -35.0F);
                next(GEAR + 27, 30);
            }
            case GEAR + 27 -> {
                clean(minecraft);
                pendingShot = "gear_armor_redesign_34";
                next(GEAR + 28, 2);
            }
            case GEAR + 28 -> {
                // ⑤1階のレア装備：表示用のエンティティで並べる（昼と夜。光る所を見る）
                command(minecraft, "kill @e[tag=amemaru_ci_gear]");
                lineup(minecraft, 0.0F, CiGear.REDESIGN_RARE, 2.2);
                next(GEAR + 29, 30);
            }
            case GEAR + 29 -> {
                clean(minecraft);
                pendingShot = "gear_lineup_rare";
                next(GEAR + 30, 2);
            }
            case GEAR + 30 -> {
                command(minecraft, "time set midnight");
                next(GEAR + 31, 30);
            }
            case GEAR + 31 -> {
                clean(minecraft);
                pendingShot = "gear_lineup_rare_night";
                next(GEAR + 32, 2);
            }
            case GEAR + 32 -> {
                // 一人称：見張りの石刃
                command(minecraft, "kill @e[tag=amemaru_ci_gear]");
                command(minecraft, "time set noon");
                command(minecraft, "gamemode creative @a");
                hideHud = false;
                if (gearReturn != null) {
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 8", gearReturn.getX() + 0.5, P3_FLOOR + 1,
                            gearReturn.getZ() + 0.5));
                }
                CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "sentinel_blade", null));
                next(GEAR + 33, 30);
            }
            case GEAR + 33 -> {
                clean(minecraft);
                pendingShot = "gear_fp_sentinel";
                next(GEAR + 34, 2);
            }
            case GEAR + 34 -> {
                CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "chipped_fang_greatsword", null));
                next(GEAR + 35, 20);
            }
            case GEAR + 35 -> {
                clean(minecraft);
                pendingShot = "gear_fp_fang";
                next(GEAR + 36, 2);
            }
            case GEAR + 36 -> {
                CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "bee_crystal_staff", null));
                next(GEAR + 37, 20);
            }
            case GEAR + 37 -> {
                clean(minecraft);
                pendingShot = "gear_fp_bee";
                next(GEAR + 38, 2);
            }
            case GEAR + 38 -> {
                // 蜂晶の杖の「使った」のアニメーション（羽が開き、核がふくらむ）
                CiPhase3.onServer(minecraft, jp.amemaru.lostconnection.item.GeoWeaponItem::playUse);
                next(GEAR + 39, 5);
            }
            case GEAR + 39 -> {
                clean(minecraft);
                pendingShot = "gear_fp_bee_use";
                next(GEAR + 41, 2);
            }
            case GEAR + 41 -> {
                // ⑥アクセサリー：防具なしで付ける（三人称の前から。HUDなし）
                hideHud = true;
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                CiPhase3.onServer(minecraft, player -> CiGear.wearAccessories(player, null));
                next(GEAR + 42, 30);
            }
            case GEAR + 42 -> {
                clean(minecraft);
                pendingShot = "gear_accessories";
                next(GEAR + 43, 2);
            }
            case GEAR + 43 -> {
                // 重鎧の上に付けたとき（防具の上に見えるように広げて描く）
                CiPhase3.onServer(minecraft, player -> CiGear.wearAccessories(player, CiGear.PLATE));
                next(GEAR + 44, 30);
            }
            case GEAR + 44 -> {
                clean(minecraft);
                pendingShot = "gear_accessories_plate";
                next(GEAR + 45, 2);
            }
            case GEAR + 45 -> {
                CiPhase3.onServer(minecraft, player -> CiGear.wearAccessories(player, CiGear.ROBE));
                next(GEAR + 46, 30);
            }
            case GEAR + 46 -> {
                clean(minecraft);
                pendingShot = "gear_accessories_robe";
                next(GEAR + 47, 2);
            }
            case GEAR + 47 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                next(GEAR + 48, 2);
            }
            case GEAR + 48 -> {
                // 持ったときの大きさと刃の向き（docs/gear/hold_sheet.png）：一人称の残りの2つ（古代石の剣・見習いの大剣）
                hideHud = false;
                CiPhase3.onServer(minecraft, CiPhase3::cleanup);
                CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "ancient_stone_sword", null));
                if (gearReturn != null) {
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 8", gearReturn.getX() + 0.5, P3_FLOOR + 1,
                            gearReturn.getZ() + 0.5));
                }
                next(GEAR + 49, 30);
            }
            case GEAR + 49 -> {
                clean(minecraft);
                pendingShot = "gear_fp_ancient_sword";
                next(GEAR + 50, 2);
            }
            case GEAR + 50 -> {
                CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "apprentice_greatsword", null));
                next(GEAR + 51, 20);
            }
            case GEAR + 51 -> {
                clean(minecraft);
                pendingShot = "gear_fp_apprentice_greatsword";
                next(GEAR + 52, 2);
            }
            case GEAR + 52 -> {
                // 三人称を横から：防具立てに右手で持たせ、右の側をこちら（北）へ向ける（西を向く。刃の先は画面の右）
                CiPhase3.onServer(minecraft, CiPhase3::cleanup);
                holdSide(minecraft, CiGear.HOLD_SWORDS);
                next(GEAR + 53, 30);
            }
            case GEAR + 53 -> {
                clean(minecraft);
                pendingShot = "gear_hold_side_swords";
                next(GEAR + 54, 2);
            }
            case GEAR + 54 -> {
                holdSide(minecraft, CiGear.HOLD_GREATSWORDS);
                next(GEAR + 55, 30);
            }
            case GEAR + 55 -> {
                clean(minecraft);
                pendingShot = "gear_hold_side_greatswords";
                next(GEAR + 40, 2);
            }
            case GEAR + 40 -> {
                // 後片づけ：表示用のエンティティ・持ち物・床。元の場所へ戻って、建物の写真へ
                hideHud = false;
                command(minecraft, "kill @e[tag=amemaru_ci_gear]");
                command(minecraft, "time set noon");
                command(minecraft, "gamemode creative @a");
                CiPhase3.onServer(minecraft, CiPhase3::cleanup);
                if (gearReturn != null) {
                    command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f", gearReturn.getX() + 0.5, gearReturn.getY(),
                            gearReturn.getZ() + 0.5));
                    command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air",
                            gearReturn.getX() - 8, P3_FLOOR, gearReturn.getZ() - 4, gearReturn.getX() + 8, P3_FLOOR, gearReturn.getZ() + 12));
                }
                next(MAP_STAGE, 40);
            }
            // ---- 建物の見本：空の高い所に草の広場を敷き、構造物を置いて、まわりから撮る
            case MAP_STAGE -> {
                clean(minecraft);
                if (minecraft.gameMode != null) {
                    returnMode = minecraft.gameMode.getPlayerMode().getName();
                }
                command(minecraft, "gamemode spectator @a");
                command(minecraft, "time set noon");
                BlockPos at = minecraft.player.blockPosition();
                returnPos = at;
                mapOrigin = new BlockPos(at.getX() - 24, 200, at.getZ() - 20);
                next(MAP_STAGE + 1, 60);
            }
            case MAP_STAGE + 1 -> {
                BlockPos o = mapOrigin;
                // 草の下に土を1段（構造物の足もとの砂利が、空へ落ちないように）
                command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:dirt",
                        o.getX() - 24, o.getY() - 1, o.getZ() - 24, o.getX() + 71, o.getY() - 1, o.getZ() + 63));
                command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:grass_block",
                        o.getX() - 24, o.getY(), o.getZ() - 24, o.getX() + 71, o.getY(), o.getZ() + 63));
                command(minecraft, String.format(Locale.ROOT, "place template amemaru:map/conelia/guild_hall %d %d %d",
                        o.getX(), o.getY(), o.getZ()));
                hideHud = true;
                mapView(0);
                // 大きな構造物の形を作り直して描くまで、長めに待つ
                next(MAP_STAGE + 2, 300);
            }
            default -> {
                int k = stage - (MAP_STAGE + 2);
                if (k < 0 || k >= MAP_SHOTS.length * 2) {
                    return;
                }
                int view = k / 2;
                if (k % 2 == 0) {
                    clean(minecraft);
                    pendingShot = MAP_SHOTS[view];
                    next(stage + 1, 2);
                } else if (buildingFrom(view + 1) != null) {
                    String name = buildingFrom(view + 1);
                    if (MARKET_OPEN.equals(name) || FREE_MORE.equals(name) || CHURCH_COUNSEL.equals(name)) {
                        overlay(minecraft, name);
                    } else if (STORAGE.equals(name)) {
                        replaceBuilding(minecraft, "guild_hall");
                        overlayAt(minecraft, STORAGE, STORAGE_AT);
                    } else if (FISH.equals(name)) {
                        // 水と桟橋と灯りを見せるので、日の高いうちに撮る
                        command(minecraft, "time set noon");
                        clearWide(minecraft, FISH_CLEAR);
                        overlayAt(minecraft, FISH, FISH_POND_AT);
                        overlayAt(minecraft, FISH_GATE, FISH_GATE_AT);
                        overlayAt(minecraft, FISH_ALLEY, FISH_ALLEY_AT);
                    } else if (FISH_LAKESIDE.equals(name)) {
                        overlayAt(minecraft, FISH_LAKESIDE, FISH_GATE_AT);
                    } else if (FISH_FROZEN.equals(name)) {
                        overlayAt(minecraft, FISH_FROZEN, FISH_POND_AT);
                    } else if (CASINO.equals(name)) {
                        // 正面の灯りと中の大きな吊り灯を見せるので、日の高いうちに撮る
                        command(minecraft, "time set noon");
                        clearWide(minecraft, FISH_CLEAR);
                        overlayAt(minecraft, CASINO, CASINO_AT);
                    } else if (CASINO_HIGHLOW.equals(name) || CASINO_NEW.equals(name)) {
                        overlayAt(minecraft, name, CASINO_AT);
                    } else if (TOWER.equals(name)) {
                        // 白い石と、広場の結晶灯・転移門の輪を見せるので、日の高いうちに撮る
                        command(minecraft, "time set noon");
                        clearWide(minecraft, TOWER_CLEAR);
                        overlayAt(minecraft, TOWER, TOWER_AT);
                        overlayAt(minecraft, TOWER_PLAZA, TOWER_PLAZA_AT);
                    } else if (TOWER_MONUMENT.equals(name)) {
                        overlayAt(minecraft, TOWER_MONUMENT, TOWER_PLAZA_AT);
                    } else if (CHURCH.equals(name)) {
                        // 色ガラスと中の灯りを見せるので、日の高いうちに撮る
                        command(minecraft, "time set noon");
                        clearWide(minecraft, CHURCH_CLEAR);
                        overlayAt(minecraft, CHURCH, new int[]{0, 0, 0});
                        overlayAt(minecraft, CHURCH_GARDEN, CHURCH_GARDEN_AT);
                    } else if (FREE.equals(name)) {
                        // 屋根のない広場なので、日の高いうちに撮る（建物の写真は長いので、ここまでで日が傾いている）
                        command(minecraft, "time set noon");
                        clearWide(minecraft, FREE_CLEAR);
                        overlayAt(minecraft, FREE, new int[]{0, 0, 0});
                        overlayAt(minecraft, "market_south", FREE_SOUTH_AT);
                    } else {
                        replaceBuilding(minecraft, name);
                    }
                    mapView(view + 1);
                    // 置き替えた構造物の形を作り直して描くまで、長めに待つ
                    next(stage + 1, 300);
                } else if (view + 1 < MAP_SHOTS.length) {
                    mapView(view + 1);
                    next(stage + 1, 80);
                } else {
                    hideHud = false;
                    if (returnPos != null) {
                        command(minecraft, String.format(Locale.ROOT, "tp @p %d %d %d",
                                returnPos.getX(), returnPos.getY(), returnPos.getZ()));
                    }
                    command(minecraft, "gamemode " + returnMode + " @a");
                    // 街全体の写真へ（透明な画面は開いたまま。撮り終えたら閉じる）
                    next(CITY, 40);
                }
            }
        }
    }

    /**
     * 街全体の写真（11月21日）：11施設を地図の位置に空に建て（{@code /amemaru admin city build at}）、上から・斜めから・各施設の前・
     * 夜・育ったあとの形を撮る。街の箱（x −144〜135、z −184〜127）の真ん中が、建物の写真の後に戻った所の真上に来るように建てる
     * （まわりの区画は読み込み済み。描く距離12でも、真上から街全体が入る）。
     */
    private static void cityStage(Minecraft minecraft) {
        int k = stage - CITY;
        if (k == 0) {
            clean(minecraft);
            hideHud = true;
            command(minecraft, "gamemode spectator @a");
            command(minecraft, "time set noon");
            command(minecraft, "weather clear");
            BlockPos at = minecraft.player.blockPosition();
            cityOrigin = new BlockPos(at.getX() + 4, CITY_Y, at.getZ() + 28);
            command(minecraft, String.format(Locale.ROOT, "tp @p %d %d %d 180 90", at.getX(), CITY_Y + 120, at.getZ()));
            next(CITY + 1, 100);
            return;
        }
        if (k == 1) {
            cityBuild(minecraft, false);
            next(CITY + 2, 20);
            return;
        }
        if (k == 2) {
            // 建て終わるまで待つ（サーバーは同じJVM。建てている間もクライアントは動く）。そのあと、光の計算と形の作り直しを待つ
            if (CityCommands.builds == cityBuilds && cityWaits++ < 150) {
                next(CITY + 2, 20);
            } else {
                next(CITY + 3, 600);
            }
            return;
        }
        int j = k - 3;
        String[][] script = TOWN_SCOPE ? TOWN_SHOTS : UI_SCOPE ? UI_SHOTS : CITY_SHOTS;
        if (j >= script.length * 2) {
            if (!cityDone) {
                cityDone = true;
                keepHold = false;
                hideHud = false;
                command(minecraft, "time set noon");
                if (returnPos != null) {
                    command(minecraft, String.format(Locale.ROOT, "tp @p %d %d %d",
                            returnPos.getX(), returnPos.getY(), returnPos.getZ()));
                }
                command(minecraft, "gamemode " + returnMode + " @a");
                minecraft.setScreen(null);
            }
            return;
        }
        String[] shot = script[j / 2];
        boolean first = j % 2 == 0;
        int waitTicks = Integer.parseInt(shot[2]);
        if (shot[1] != null) {
            if (first) {
                // CIのコマンドはサーバーとして動くので、移る人を @p で渡す
                command(minecraft, "amemaru admin city tp " + shot[1] + " @p");
                next(stage + 1, waitTicks);
            } else {
                clean(minecraft);
                pendingShot = shot[0];
                next(stage + 1, 2);
            }
        } else if ("night".equals(shot[0])) {
            if (first) {
                command(minecraft, "time set midnight");
            }
            next(stage + 1, first ? waitTicks : 0);
        } else if ("outskirts".equals(shot[0])) {
            // 12月15日：城壁の外を建てて、建て終わるまで待つ（少しずつ建てる。長くて5分）。そのあと、光の計算と形の作り直しを待つ
            if (first) {
                outskirtsBuilds = jp.amemaru.lostconnection.admin.CityOutskirts.builds;
                outskirtsWaits = 0;
                command(minecraft, "amemaru admin city outskirts");
                next(stage + 1, 20);
            } else if (jp.amemaru.lostconnection.admin.CityOutskirts.builds == outskirtsBuilds && outskirtsWaits++ < 300) {
                next(stage, 20);
            } else {
                if (jp.amemaru.lostconnection.admin.CityOutskirts.builds == outskirtsBuilds) {
                    AmemaruMod.LOGGER.warn("[amemaru] CI: the outskirts were not built in time");
                }
                next(stage + 1, waitTicks);
            }
        } else if ("scene_stop".equals(shot[0])) {
            // 12月15日：場面を途中で止める（エンディングのはじめだけを撮る）
            if (first) {
                ScenePlayer.stopForCi();
            }
            next(stage + 1, first ? waitTicks : 0);
        } else if ("drop_chunks".equals(shot[0])) {
            // 12月15日：この人のまわりの区画（4つめの数より遠く）を、クライアントだけで手放す（サーバーの描画距離が短いときの見え方。
            // 遠くの景色が、読み込まれていない所に描かれる）
            if (first) {
                dropFarChunks(minecraft, Integer.parseInt(shot[3]));
            }
            next(stage + 1, first ? waitTicks : 0);
        } else if ("cmd".equals(shot[0])) {
            if (first) {
                command(minecraft, cityCommand(shot[3]));
            }
            next(stage + 1, first ? waitTicks : 0);
        } else if ("snap".equals(shot[0]) || "snap_keep".equals(shot[0])) {
            // その場で撮る（移らない）。snap_keep はチャットを消さない
            if (first) {
                next(stage + 1, waitTicks);
            } else {
                if ("snap".equals(shot[0])) {
                    clean(minecraft);
                }
                pendingShot = shot[3];
                next(stage + 1, 2);
            }
        } else if (shot[0].startsWith("await_")) {
            // 待つ：まだなら同じ行をもう一度（5 tick ごと。長く待っても来なければ、あきらめて次へ）。
            // await_mark は、予兆の形（行の3つ目の数）が出たらすぐ撮る（毎 tick 見る。短い予兆を逃さない。11月22日）
            boolean mark = "await_mark".equals(shot[0]) || "await_ground".equals(shot[0]) || "await_intro".equals(shot[0])
                    || "await_banner".equals(shot[0]) || "await_song".equals(shot[0]);
            if (first) {
                if (!awaitReady(minecraft, shot) && awaitTicks < awaitLimit(shot[0])) {
                    int step = mark ? 1 : 5;
                    awaitTicks += step;
                    next(stage, step);
                } else {
                    if (awaitTicks >= awaitLimit(shot[0])) {
                        AmemaruMod.LOGGER.warn("[amemaru] CI: gave up waiting ({})", shot[0]);
                    }
                    awaitTicks = 0;
                    if (mark && shot.length > 3) {
                        clean(minecraft);
                        pendingShot = shot[3];
                        next(stage + 2, 2);
                    } else {
                        next(stage + 2, 0);
                    }
                }
            }
        } else if (CiPhase6.action(minecraft, shot, first) || CiPhase6Guild.action(minecraft, shot, first)
                || CiPhase6Refine.action(minecraft, shot, first) || CiPhase7.action(minecraft, shot, first)
                || CiParlor.action(minecraft, shot, first) || CiUnique.action(minecraft, shot, first)
                || CiPhase8.action(minecraft, shot, first) || CiPhase24.action(minecraft, shot, first)) {
            next(stage + 1, first ? waitTicks : 0);
        } else if (phase5Action(minecraft, shot, first)) {
            next(stage + 1, first ? waitTicks : 0);
        } else if (phase4Action(minecraft, shot, first)) {
            next(stage + 1, first ? waitTicks : 0);
        } else if (phase22Action(minecraft, shot, first)) {
            next(stage + 1, first ? waitTicks : 0);
        } else if (first) {
            // 建て直す：grown は育ったあとの形（はじめから建て直して、重ねる形も置く）、rebuild ははじめの形（書き出した直しを重ねる）
            command(minecraft, "time set noon");
            cityBuild(minecraft, "grown".equals(shot[0]));
            next(stage + 1, 20);
        } else if (CityCommands.builds == cityBuilds && cityWaits++ < 150) {
            next(stage, 20);
        } else {
            if (CityCommands.builds == cityBuilds) {
                // 建て直しが止まった（書き出していない直しがある、など）。続く写真は前の形のまま
                AmemaruMod.LOGGER.warn("[amemaru] CI: city build did not run ({})", shot[0]);
            }
            next(stage + 1, waitTicks);
        }
    }

    // ---------------------------------------------------------------- Phase 5 の写真の小物

    private static int awaitTicks;
    private static int floorBuilds;
    /** Phase 5 の写真の間（keep_hold の行から終わりまで）。画面が閉じたら、何も描かない画面を開き直す */
    private static boolean keepHold;

    /**
     * 画面を閉じるときに開く画面。CIで写真を撮っている間（keep_hold から）は、何も描かない画面（何もない画面になると、自動テストが
     * 写真の途中で始まるため）。ふだんは null（閉じる）。
     */
    public static net.minecraft.client.gui.screens.Screen screenAfterClose() {
        return ENABLED && keepHold && !cityDone ? new HoldScreen() : null;
    }

    /** CIの、何も描かない画面か（場面が始まるときに閉じない） */
    public static boolean isHoldScreen(net.minecraft.client.gui.screens.Screen screen) {
        return screen instanceof HoldScreen;
    }

    private static int awaitLimit(String kind) {
        return switch (kind) {
            // 2階（81区画）は1階より大きいので、5分まで待つ（Phase 8 その1）
            case "await_floor" -> 20 * 300;
            case "await_scene" -> 20 * 60;
            case "await_dialogue" -> 20 * 40;
            case "await_telegraph" -> 20 * 25;
            case "await_idle" -> 20 * 40;
            // 11月29日：歩いて音の床を踏む（歌を聞いて、4つの床を歩いて回る）
            case "await_song" -> 20 * 60;
            default -> 20 * 20;
        };
    }

    private static boolean awaitReady(Minecraft minecraft, String[] shot) {
        return switch (shot[0]) {
            case "await_floor" -> jp.amemaru.lostconnection.tower.FloorBuild.builds > floorBuilds;
            case "await_scene" -> ScenePlayer.isPlaying();
            case "await_dialogue" -> minecraft.screen instanceof jp.amemaru.lostconnection.client.screen.DialogueScreen;
            case "await_screen" -> minecraft.screen instanceof jp.amemaru.lostconnection.client.screen.FloorSelectScreen;
            case "await_telegraph" -> CiPhase3.anyTelegraph(minecraft);
            // 行の3つ目の数が予兆の形（2 線・3 円・5 扇）
            case "await_mark" -> CiPhase3.anyTelegraphOf(minecraft, Integer.parseInt(shot[2]));
            // 地面の印（ボスの体でなく、地面に置く円。2階の根の檻など）が出た
            case "await_ground" -> CiPhase8.anyGroundMarker(minecraft);
            // 11月25日：ボス戦のはじまりの名前・段階の字が、すっかり出ている
            case "await_intro" -> BossFx.introShowing();
            case "await_banner" -> BossFx.bannerShowing();
            // 11月29日：歩いて音の床を踏み終えた（毎 tick 歩かせる）
            case "await_song" -> CiPhase8.songWalkTick(minecraft);
            // オープニングの準備待ち（場面が始まる前の真っ暗な間）
            case "await_pending" -> ClientStory.openingPending() && !ScenePlayer.isActive();
            // 場面の字幕が出ている
            case "await_text" -> ClientStory.texts().stream()
                    .anyMatch(t -> t.kind() == jp.amemaru.lostconnection.network.s2c.StoryTextS2C.Kind.SUBTITLE);
            // 場面が終わった
            case "await_idle" -> !ScenePlayer.isActive();
            // 11月30日：街の襲撃が始まった（カウントダウンが終わった）
            case "await_raid" -> "running".equals(ClientRaid.state().getString("phase"));
            default -> true;
        };
    }

    /** Phase 5 の写真の段取り（階を建てる・会話を進める・階を選ぶ・石柱を起動する・記憶の再生）。その種類の行なら true。 */
    private static boolean phase5Action(Minecraft minecraft, String[] shot, boolean first) {
        String kind = shot[0];
        if (!List.of("keep_hold", "p5_build_floor", "dialogue_end", "dialogue_page", "dialogue_choose", "dialogue_finish", "floor_select", "p5_pillar",
                "p5_pillar_try", "p5_switch", "p5_chest", "p5_replay").contains(kind)) {
            return false;
        }
        if (!first) {
            return true;
        }
        jp.amemaru.lostconnection.client.screen.DialogueScreen dialogue =
                minecraft.screen instanceof jp.amemaru.lostconnection.client.screen.DialogueScreen d ? d : null;
        switch (kind) {
            case "keep_hold" -> {
                keepHold = true;
                if (minecraft.screen == null) {
                    minecraft.setScreen(new HoldScreen());
                }
            }
            case "p5_build_floor" -> {
                // Phase 8 その1：4つ目に階の番号（ないときは1階）
                floorBuilds = jp.amemaru.lostconnection.tower.FloorBuild.builds;
                command(minecraft, "amemaru admin map build floor " + (shot.length > 3 ? shot[3] : "1"));
            }
            case "dialogue_end" -> {
                if (dialogue != null) {
                    dialogue.ciToEnd();
                }
            }
            case "dialogue_choose" -> {
                if (dialogue != null) {
                    dialogue.ciChoose(Integer.parseInt(shot[3]));
                }
            }
            // 12月7日：今のまとまりの、はじめから数えて何番目（0から）の吹き出しまで進める（途中の言葉を撮る）
            case "dialogue_page" -> {
                if (dialogue != null) {
                    dialogue.ciPage(Integer.parseInt(shot[3]));
                }
            }
            case "dialogue_finish" -> {
                if (dialogue != null) {
                    dialogue.ciFinish();
                }
            }
            case "floor_select" -> {
                ModNetwork.sendToServer(new jp.amemaru.lostconnection.network.c2s.FloorSelectC2S(Integer.parseInt(shot[3])));
                minecraft.setScreen(new HoldScreen());
            }
            case "p5_pillar", "p5_pillar_try" -> {
                // p5_pillar_try：課題を終える前に触れる（手がかりが出る）。p5_pillar：課題を終えたことにしてから触れる（11月22日）
                int index = Integer.parseInt(shot[3]);
                boolean wake = kind.equals("p5_pillar");
                CiPhase3.onServer(minecraft, player -> {
                    jp.amemaru.lostconnection.tower.FloorDef def = jp.amemaru.lostconnection.tower.FloorDefs.byNumber(1);
                    if (def != null && index < def.pillars().size()) {
                        if (wake) {
                            jp.amemaru.lostconnection.player.PlayerDataCapability.get(player)
                                    .ifPresent(data -> data.getStory().wakePillar(1, index));
                        }
                        jp.amemaru.lostconnection.tower.TowerService.activatePillar(player, 1, index,
                                def.world(def.pillars().get(index).pos()));
                    }
                });
            }
            case "p5_switch" -> {
                // 東の遺跡の仕掛け石を押す（11月22日）
                int index = Integer.parseInt(shot[3]);
                CiPhase3.onServer(minecraft, player -> {
                    jp.amemaru.lostconnection.tower.FloorDef def = jp.amemaru.lostconnection.tower.FloorDefs.byNumber(1);
                    if (def != null && !def.extras().switches().isEmpty()) {
                        jp.amemaru.lostconnection.tower.FloorDef.SwitchGroup group = def.extras().switches().get(0);
                        if (index < group.stones().size()) {
                            jp.amemaru.lostconnection.tower.TowerService.pressSwitch(player, 1, group.id(), index,
                                    def.world(group.stones().get(index)));
                        }
                    }
                });
            }
            case "p5_chest" -> {
                // 古代の宝箱を開ける（11月22日）
                int index = Integer.parseInt(shot[3]);
                CiPhase3.onServer(minecraft, player -> {
                    jp.amemaru.lostconnection.tower.FloorDef def = jp.amemaru.lostconnection.tower.FloorDefs.byNumber(1);
                    if (def != null && index < def.extras().chests().size()) {
                        jp.amemaru.lostconnection.tower.TowerService.openChest(player, 1, index,
                                def.world(def.extras().chests().get(index).pos()));
                    }
                });
            }
            default -> CiPhase3.onServer(minecraft, jp.amemaru.lostconnection.story.StoryEventManager::openReplayList);
        }
        return true;
    }

    // ---------------------------------------------------------------- Phase 4 の写真の小物

    /** 防具立てをダウンに見せている間、その「もの」の番号（見本） */
    private static int fakeDownId = -1;

    /** Phase 4 の写真の段取り（HUD・見本のパーティ・画面・視点・見本のダウン）。その種類の行なら true。 */
    private static boolean phase4Action(Minecraft minecraft, String[] shot, boolean first) {
        String kind = shot[0];
        if (!List.of("hud", "party_preview", "party_clear", "screen", "view", "fake_down_near", "fake_reviving", "fake_clear")
                .contains(kind)) {
            return false;
        }
        if (!first) {
            return true;
        }
        switch (kind) {
            case "hud" -> hideHud = !"on".equals(shot[3]);
            case "party_preview" -> ClientParty.apply(samplePartyState(minecraft));
            case "party_clear" -> ClientParty.reset();
            case "screen" -> minecraft.setScreen("party".equals(shot[3])
                    ? new jp.amemaru.lostconnection.client.screen.PartyScreen() : new HoldScreen());
            case "view" -> minecraft.options.setCameraType("third".equals(shot[3]) ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            case "fake_down_near" -> fakeDown(minecraft, false);
            case "fake_reviving" -> fakeDown(minecraft, true);
            default -> {
                if (fakeDownId >= 0) {
                    ClientDown.apply(new jp.amemaru.lostconnection.network.s2c.DownStateS2C(fakeDownId, false, 0, 0, 0, 0, -1));
                }
                fakeDownId = -1;
            }
        }
        return true;
    }

    /**
     * 12月22日の写真の段取り（{@link #UI_SHOTS}）：個人倉庫を10ページにして見本の品を入れて開く・画面のボタン・閉じる・見本の仲間と
     * 本物のパーティを組んで名前を付ける・ギルドスタッシュに見本の品と記録を入れて開く・パーティを解く。その種類の行なら true。
     */
    private static boolean phase22Action(Minecraft minecraft, String[] shot, boolean first) {
        String kind = shot[0];
        if (!kind.startsWith("p22_")) {
            return false;
        }
        if (!first) {
            return true;
        }
        switch (kind) {
            case "p22_storage" -> CiPhase3.onServer(minecraft, player -> {
                jp.amemaru.lostconnection.economy.StorageData storage = jp.amemaru.lostconnection.economy.StorageData.get(player.server);
                jp.amemaru.lostconnection.economy.StorageData.Box box = storage.box(player.getUUID());
                box.setPages(jp.amemaru.lostconnection.economy.StorageService.maxPages());
                box.set(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 32));
                box.set(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 48));
                box.set(5, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
                box.set(40, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_LOG, 64));
                box.set(53, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 3));
                box.set(54 * 2 + 10, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 20));
                box.received().clear();
                box.received().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE, 5));
                box.received().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW, 64));
                storage.setDirty();
                jp.amemaru.lostconnection.economy.StorageService.open(player, player.blockPosition(),
                        jp.amemaru.lostconnection.economy.StorageService.Access.BOX);
            });
            case "p22_button" -> CiPhase3.onServer(minecraft, player -> {
                player.containerMenu.clickMenuButton(player, Integer.parseInt(shot[3]));
                player.containerMenu.broadcastChanges();
            });
            case "p22_close" -> {
                if (minecraft.player != null) {
                    minecraft.player.closeContainer();
                }
                minecraft.setScreen(new HoldScreen());
            }
            case "p22_party" -> CiPhase3.onServer(minecraft, player -> {
                net.minecraftforge.common.util.FakePlayer mate = ciMate(player);
                jp.amemaru.lostconnection.party.PartyService.invite(player, mate);
                jp.amemaru.lostconnection.party.PartyService.accept(mate, player.getUUID());
                jp.amemaru.lostconnection.party.PartyService.rename(player, "雨宿り隊");
            });
            case "p22_stash" -> CiPhase3.onServer(minecraft, player -> {
                jp.amemaru.lostconnection.party.Party party = jp.amemaru.lostconnection.party.PartyService.partyOf(player);
                if (party == null) {
                    return;
                }
                jp.amemaru.lostconnection.party.GuildStashData data = jp.amemaru.lostconnection.party.GuildStashData.get(player.server);
                jp.amemaru.lostconnection.party.GuildStashData.Stash stash = data.stash(party.id());
                stash.set(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_LOG, 64));
                stash.set(2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 16));
                stash.set(9, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3));
                // 記録の見本：仲間が銅を入れ、この人がパンを入れて、オークの原木を少し出す（ふつうの画面と同じ決まりで）
                net.minecraftforge.common.util.FakePlayer mate = ciMate(player);
                mate.getInventory().clearContent();
                mate.getInventory().setItem(9, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 24));
                jp.amemaru.lostconnection.party.GuildStashMenu mateMenu = new jp.amemaru.lostconnection.party.GuildStashMenu(0,
                        mate.getInventory(), data, stash, party.id(), 0);
                mateMenu.clicked(27, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mate);
                mateMenu.removed(mate);
                player.getInventory().setItem(9, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 12));
                jp.amemaru.lostconnection.party.GuildStashMenu own = new jp.amemaru.lostconnection.party.GuildStashMenu(0,
                        player.getInventory(), data, stash, party.id(), 0);
                own.clicked(27, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
                own.clicked(1, 1, net.minecraft.world.inventory.ClickType.PICKUP, player);
                player.getInventory().add(own.getCarried().copy());
                own.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
                own.removed(player);
                jp.amemaru.lostconnection.party.GuildStashService.open(player);
            });
            case "p22_party_end" -> CiPhase3.onServer(minecraft, player -> {
                for (int i = 0; i < 4 && jp.amemaru.lostconnection.party.PartyService.partyOf(player) != null; i++) {
                    jp.amemaru.lostconnection.party.PartyService.leave(player);
                }
            });
            // 12月22日（その2）：街の地図。ギルドの構造物だけを空に置き、街の地図の絵の前（4.5ブロック手前）に立って、東の絵を向く。
            // 街は建てないので、クライアントには、置いたギルドに合わせた街の場所（ギルドは街の真ん中から (6, 0, −100)）を渡す
            // （画面の「いまいる所」のため。撮り終えたら、本当の街の様子に戻す）
            case "p22_townmap" -> CiPhase3.onServer(minecraft, player -> {
                net.minecraft.server.level.ServerLevel level = player.serverLevel();
                BlockPos at = new BlockPos(player.getBlockX() + 40, 160, player.getBlockZ() - 20);
                level.getStructureManager().get(AmemaruMod.id("map/conelia/guild_hall")).ifPresent(template ->
                        template.placeInWorld(level, at, at,
                                new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), level.random,
                                net.minecraft.world.level.block.Block.UPDATE_CLIENTS));
                player.teleportTo(level, at.getX() + 26.5, at.getY() + 3, at.getZ() + 30.5, -90.0F, -8.0F);
                BlockPos origin = at.offset(-6, 0, 100);
                jp.amemaru.lostconnection.network.s2c.CityInfoS2C fake =
                        new jp.amemaru.lostconnection.network.s2c.CityInfoS2C(true, origin.getX(), origin.getY(), origin.getZ(), 0);
                minecraft.execute(() -> DistantView.onCityInfo(fake));
            });
            case "p22_townmap_click" -> {
                // 本物の右クリックと同じ道（クライアントの「もの」を右クリック → TownMapClient が画面を開く）
                if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
                    for (net.minecraft.world.entity.decoration.Painting painting : minecraft.level.getEntitiesOfClass(
                            net.minecraft.world.entity.decoration.Painting.class, minecraft.player.getBoundingBox().inflate(12.0))) {
                        if (TownMapClient.isTownMap(painting)) {
                            minecraft.gameMode.interact(minecraft.player, painting, net.minecraft.world.InteractionHand.MAIN_HAND);
                            break;
                        }
                    }
                }
                if (!(minecraft.screen instanceof jp.amemaru.lostconnection.client.screen.TownMapScreen)) {
                    AmemaruMod.LOGGER.warn("[amemaru] CI: right-clicking the town map painting did not open the town map screen");
                }
            }
            case "p22_townmap_end" -> {
                minecraft.setScreen(new HoldScreen());
                CiPhase3.onServer(minecraft, player -> {
                    jp.amemaru.lostconnection.network.s2c.CityInfoS2C real = CityCommands.cityInfo(player.server);
                    minecraft.execute(() -> DistantView.onCityInfo(real));
                });
            }
            default -> {
            }
        }
        return true;
    }

    /** 12月22日の写真の、見本の仲間（Aoi。サーバーの人の一覧にはいない）。 */
    private static net.minecraftforge.common.util.FakePlayer ciMate(net.minecraft.server.level.ServerPlayer player) {
        java.util.UUID id = java.util.UUID.nameUUIDFromBytes("amemaru-ci:aoi".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return net.minecraftforge.common.util.FakePlayerFactory.get(player.serverLevel(), new com.mojang.authlib.GameProfile(id, "Aoi"));
    }

    /** 見本のパーティ：自分（リーダー）・HPが減った人・ダウンした人・いない人と、届いている誘い。 */
    private static jp.amemaru.lostconnection.network.s2c.PartyStateS2C samplePartyState(Minecraft minecraft) {
        java.util.UUID self = minecraft.player.getUUID();
        java.util.function.Function<String, java.util.UUID> id = name ->
                java.util.UUID.nameUUIDFromBytes(("amemaru-ci:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        List<jp.amemaru.lostconnection.network.s2c.PartyStateS2C.Member> members = List.of(
                new jp.amemaru.lostconnection.network.s2c.PartyStateS2C.Member(self, minecraft.player.getGameProfile().getName(),
                        true, true, 12, 0.92F, false, 0, 0, true),
                new jp.amemaru.lostconnection.network.s2c.PartyStateS2C.Member(id.apply("aoi"), "Aoi", false, true, 14, 0.64F, false,
                        0, 0, true),
                new jp.amemaru.lostconnection.network.s2c.PartyStateS2C.Member(id.apply("ren"), "Ren", false, true, 11, 0.0F, true,
                        360, 600, true),
                new jp.amemaru.lostconnection.network.s2c.PartyStateS2C.Member(id.apply("kai"), "Kai", false, false, 0, 0.0F, false,
                        0, 0, false));
        List<jp.amemaru.lostconnection.network.s2c.PartyStateS2C.Invite> invites = List.of(
                new jp.amemaru.lostconnection.network.s2c.PartyStateS2C.Invite(id.apply("kotone"), "Kotone", 900));
        // 12月22日：パーティの名前も見本に出す（パーティの画面と体力の欄）
        return new jp.amemaru.lostconnection.network.s2c.PartyStateS2C(true, members, invites, "雨宿り隊");
    }

    /** 近くの「Ren」という名前の防具立てを、ダウンしている人に見せる（reviving なら、自分が起こしている途中）。 */
    private static void fakeDown(Minecraft minecraft, boolean reviving) {
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        net.minecraft.world.entity.Entity found = null;
        for (net.minecraft.world.entity.Entity entity : minecraft.level.getEntities(minecraft.player,
                minecraft.player.getBoundingBox().inflate(6.0))) {
            if (entity instanceof net.minecraft.world.entity.decoration.ArmorStand && entity.hasCustomName()
                    && "Ren".equals(entity.getCustomName().getString())) {
                found = entity;
            }
        }
        if (found == null) {
            AmemaruMod.LOGGER.warn("[amemaru][ci] no armor stand named Ren near the player");
            return;
        }
        fakeDownId = found.getId();
        ClientDown.apply(new jp.amemaru.lostconnection.network.s2c.DownStateS2C(fakeDownId, true, reviving ? 340 : 360, 600,
                reviving ? 36 : 0, 60, reviving ? minecraft.player.getId() : -1));
    }

    /** CIのコマンドの {origin}（街の真ん中）と {guild}（ギルドの構造物の上の空。構造物の中の (1, 37, 1)。はじめは空気）を埋める */
    private static String cityCommand(String template) {
        BlockPos o = cityOrigin == null ? BlockPos.ZERO : cityOrigin;
        BlockPos guild = o.offset(6 + 1, 37, -100 + 1);
        String out = template.replace("{origin}", o.getX() + " " + o.getY() + " " + o.getZ())
                .replace("{guild}", guild.getX() + " " + guild.getY() + " " + guild.getZ());
        // {at:x,y,z}：街の真ん中からの位置。{f1:x,y,z}：塔の1階の (0, 0, 0) からの位置（Phase 5）。{f2:…} は2階（Phase 8 その1）
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\{(at|f[0-9]+):(-?[0-9.]+),(-?[0-9.]+),(-?[0-9.]+)\\}").matcher(out);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            BlockPos base = o;
            if (!"at".equals(m.group(1))) {
                int number = Integer.parseInt(m.group(1).substring(1));
                jp.amemaru.lostconnection.tower.FloorDef floor = jp.amemaru.lostconnection.tower.FloorDefs.byNumber(number);
                base = floor != null ? floor.origin() : new BlockPos(number * 4096 - 192, 60, -192);
            }
            String pos = String.format(Locale.ROOT, "%.2f %.2f %.2f", base.getX() + Double.parseDouble(m.group(2)),
                    base.getY() + Double.parseDouble(m.group(3)), base.getZ() + Double.parseDouble(m.group(4)));
            m.appendReplacement(sb, pos);
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** 12月15日：城壁の外を建て終えるのを待つ（建てる前の回数と、待った回数）。 */
    private static int outskirtsBuilds;
    private static int outskirtsWaits;

    /** クライアントの区画のうち、この人の区画から radius より遠いものを手放す（サーバーは送り直さない）。 */
    private static void dropFarChunks(Minecraft minecraft, int radius) {
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        int px = minecraft.player.blockPosition().getX() >> 4;
        int pz = minecraft.player.blockPosition().getZ() >> 4;
        int dropped = 0;
        for (int cx = px - 48; cx <= px + 48; cx++) {
            for (int cz = pz - 48; cz <= pz + 48; cz++) {
                if (Math.max(Math.abs(cx - px), Math.abs(cz - pz)) > radius && minecraft.level.getChunkSource().hasChunk(cx, cz)) {
                    minecraft.level.getChunkSource().drop(cx, cz);
                    dropped++;
                }
            }
        }
        // 描いた形も作り直す（手放した区画の形が、描いたまま残らないように）
        minecraft.levelRenderer.allChanged();
        AmemaruMod.LOGGER.info("[amemaru] CI: dropped {} client chunks farther than {} from the player", dropped, radius);
    }

    private static void cityBuild(Minecraft minecraft, boolean grown) {
        BlockPos o = cityOrigin;
        if (o == null) {
            return;
        }
        cityBuilds = CityCommands.builds;
        cityWaits = 0;
        command(minecraft, String.format(Locale.ROOT, "amemaru admin city build at %d %d %d%s",
                o.getX(), o.getY(), o.getZ(), grown ? " grown force" : ""));
    }

    /** 建物の見本の写真 {@code view} から次の建物に移るなら、その構造物の名前（{@code map/conelia/} の後ろ）。移らないなら null。 */
    @Nullable
    private static String buildingFrom(int view) {
        if (view == WEAPON_FIRST) {
            return "weapon_workshop";
        }
        if (view == ARMOR_FIRST) {
            return "armor_workshop";
        }
        if (view == ACCESSORY_FIRST) {
            return "accessory_workshop";
        }
        if (view == MARKET_NORTH_FIRST) {
            return "market_north";
        }
        if (view == MARKET_OPEN_SHOT) {
            return MARKET_OPEN;
        }
        if (view == MARKET_SOUTH_FIRST) {
            return "market_south";
        }
        if (view == STORAGE_FIRST) {
            return STORAGE;
        }
        if (view == FREE_FIRST) {
            return FREE;
        }
        if (view == FREE_MORE_SHOT) {
            return FREE_MORE;
        }
        if (view == CHURCH_FIRST) {
            return CHURCH;
        }
        if (view == CHURCH_COUNSEL_SHOT) {
            return CHURCH_COUNSEL;
        }
        if (view == FISH_FIRST) {
            return FISH;
        }
        if (view == FISH_LAKESIDE_SHOT) {
            return FISH_LAKESIDE;
        }
        if (view == FISH_FROZEN_SHOT) {
            return FISH_FROZEN;
        }
        if (view == CASINO_FIRST) {
            return CASINO;
        }
        if (view == CASINO_HIGHLOW_SHOT) {
            return CASINO_HIGHLOW;
        }
        if (view == CASINO_NEW_SHOT) {
            return CASINO_NEW;
        }
        if (view == TOWER_FIRST) {
            return TOWER;
        }
        if (view == TOWER_MONUMENT_SHOT) {
            return TOWER_MONUMENT;
        }
        return null;
    }

    /** 今の建物の横に、構造物 {@code name} を {@code at}（建物を置いた所から）ずらして重ねて置く（個人倉庫。片づけない）。 */
    private static void overlayAt(Minecraft minecraft, String name, int[] at) {
        BlockPos o = mapOrigin;
        if (o == null) {
            return;
        }
        command(minecraft, "gamerule doTileDrops false");
        command(minecraft, String.format(Locale.ROOT, "place template amemaru:map/conelia/%s %d %d %d",
                name, o.getX() + at[0], o.getY() + at[1], o.getZ() + at[2]));
        command(minecraft, "gamerule doTileDrops true");
    }

    /** 今の建物の上に、構造物 {@code name} を同じ所から重ねて置く（寄付で開いた料理屋など。片づけない）。 */
    private static void overlay(Minecraft minecraft, String name) {
        BlockPos o = mapOrigin;
        if (o == null) {
            return;
        }
        command(minecraft, "gamerule doTileDrops false");
        command(minecraft, String.format(Locale.ROOT, "place template amemaru:map/conelia/%s %d %d %d",
                name, o.getX(), o.getY(), o.getZ()));
        command(minecraft, "gamerule doTileDrops true");
    }

    /**
     * 前の建物を片づけて（額縁などのもの・ブロック・足もとの石畳を草に戻す）、同じ所に次の建物（{@code name}）を置く。
     * 次の建物の写真に前の建物が映らないようにするため。片づける範囲は {@link #CLEAR_SIZE}（いちばん大きい構造物を包む）。
     * 1回の fill は 32768 ブロックまでなので、南北に2つに分けて片づける。
     */
    private static void replaceBuilding(Minecraft minecraft, String name) {
        BlockPos o = mapOrigin;
        if (o == null) {
            return;
        }
        int x0 = o.getX();
        int y0 = o.getY();
        int z0 = o.getZ();
        int x1 = x0 + CLEAR_SIZE[0] - 1;
        int y1 = y0 + CLEAR_SIZE[1] - 1;
        int z1 = z0 + CLEAR_SIZE[2] - 1;
        int zm = z0 + CLEAR_SIZE[2] / 2;
        // 2つに分けて片づけると、境目をまたいで掛かった灯りなどが支えを失って落ち、アイテムになって草の上に散らばる。
        // 片づけて置き直す間だけ、壊れたブロックがアイテムを落とさないようにする（終わったら元に戻す）
        command(minecraft, "gamerule doTileDrops false");
        command(minecraft, String.format(Locale.ROOT, "kill @e[type=!minecraft:player,x=%d,y=%d,z=%d,dx=%d,dy=%d,dz=%d]",
                x0, y0, z0, CLEAR_SIZE[0], CLEAR_SIZE[1], CLEAR_SIZE[2]));
        command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", x0, y0 + 1, z0, x1, y1, zm - 1));
        command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", x0, y0 + 1, zm, x1, y1, z1));
        command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:grass_block", x0, y0, z0, x1, y0, z1));
        command(minecraft, String.format(Locale.ROOT, "place template amemaru:map/conelia/%s %d %d %d",
                name, x0, y0, z0));
        command(minecraft, "gamerule doTileDrops true");
    }

    /**
     * 建物を置いた所から {@code box}（東西・高さ・南北の始まりと終わり）の範囲を片づけ、土と草の地面を敷き直す（地下のある建物の後）。
     * 1回の fill は 32768 ブロックまでなので、南北に薄く分けて片づける。もの（額縁など）は先に消す。
     */
    private static void clearWide(Minecraft minecraft, int[] box) {
        BlockPos o = mapOrigin;
        if (o == null) {
            return;
        }
        int x0 = o.getX() + box[0];
        int y0 = o.getY() + box[1];
        int z0 = o.getZ() + box[2];
        int x1 = o.getX() + box[3];
        int y1 = o.getY() + box[4];
        int z1 = o.getZ() + box[5];
        int slice = Math.max(1, 32768 / ((x1 - x0 + 1) * (y1 - y0 + 1)));
        command(minecraft, "gamerule doTileDrops false");
        command(minecraft, String.format(Locale.ROOT, "kill @e[type=!minecraft:player,x=%d,y=%d,z=%d,dx=%d,dy=%d,dz=%d]",
                x0, y0, z0, x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1));
        for (int z = z0; z <= z1; z += slice) {
            command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air",
                    x0, y0, z, x1, y1, Math.min(z1, z + slice - 1)));
        }
        command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:dirt",
                x0, o.getY() - 1, z0, x1, o.getY() - 1, z1));
        command(minecraft, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:grass_block",
                x0, o.getY(), z0, x1, o.getY(), z1));
        command(minecraft, "gamerule doTileDrops true");
    }

    /** 建物の見本の撮る所へ、観戦モードのまま移る（目の高さは足もとの 1.62 上）。 */
    private static void mapView(int index) {
        double[] v = MAP_VIEWS[index];
        BlockPos o = mapOrigin;
        if (o == null) {
            return;
        }
        double dx = v[3] - v[0];
        double dy = v[4] - v[1];
        double dz = v[5] - v[2];
        float yaw = (float) -Math.toDegrees(Math.atan2(dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        command(Minecraft.getInstance(), String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f",
                o.getX() + v[0], o.getY() + v[1] - 1.62, o.getZ() + v[2], yaw, pitch));
    }

    /** 作り直した装備を、表示用のエンティティで横一列に並べる（南を向いて撮る。画面の左は東）。観戦モード・HUDなし。 */
    /** 防具立て4つ（重鎧の前・後ろ・法衣の前・後ろ）。前向きは front、後ろ向きは back の向き。 */
    private static void armorStands(Minecraft minecraft, float front, float back) {
        hideHud = true;
        command(minecraft, "gamemode spectator @a");
        command(minecraft, "kill @e[tag=amemaru_ci_gear]");
        if (gearReturn == null) {
            return;
        }
        double x = gearReturn.getX() + 0.5;
        double z = gearReturn.getZ() + 4.0;
        command(minecraft, CiGear.armoredStand("sentinel_blade", "ancient_stone_shield", CiGear.PLATE, x + 3.3, P3_FLOOR + 1, z, front));
        command(minecraft, CiGear.armoredStand("chipped_fang_greatsword", null, CiGear.PLATE, x + 1.1, P3_FLOOR + 1, z, back));
        command(minecraft, CiGear.armoredStand("bee_crystal_staff", null, CiGear.ROBE, x - 1.1, P3_FLOOR + 1, z, front));
        command(minecraft, CiGear.armoredStand("ancient_stone_staff", null, CiGear.ROBE, x - 3.3, P3_FLOOR + 1, z, back));
        command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f 0 8", x, P3_FLOOR + 1.0, gearReturn.getZ() + 0.8));
    }

    /** 剣・大剣の3つを、防具立てで横から撮る用意（間は3.4ブロック。刃の先は西＝画面の右）。 */
    private static void holdSide(Minecraft minecraft, String[] blades) {
        hideHud = true;
        command(minecraft, "gamemode spectator @a");
        command(minecraft, "kill @e[tag=amemaru_ci_gear]");
        if (gearReturn == null) {
            return;
        }
        double x = gearReturn.getX() + 0.5;
        double z = gearReturn.getZ() + 5.5;
        for (int k = 0; k < blades.length; k++) {
            command(minecraft, CiGear.holdingStand(blades[k], x + 4.2 - 3.4 * k, P3_FLOOR + 1, z, 90.0F));
        }
        command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 10", x - 0.1, P3_FLOOR + 1, gearReturn.getZ() + 0.5));
    }

    private static void lineup(Minecraft minecraft, float yaw) {
        lineup(minecraft, yaw, CiGear.REDESIGN_1, 1.6);
    }

    private static void lineup(Minecraft minecraft, float yaw, java.util.List<CiGear.Piece> pieces, double step) {
        hideHud = true;
        command(minecraft, "gamemode spectator @a");
        if (gearReturn == null) {
            return;
        }
        double x = gearReturn.getX() + 0.5;
        double z = gearReturn.getZ() + 0.5;
        command(minecraft, String.format(Locale.ROOT, "tp @p %.1f %d %.1f 0 0", x, P3_FLOOR + 1, z));
        int n = pieces.size();
        for (int k = 0; k < n; k++) {
            double px = x + step * (n - 1) / 2.0 - step * k;
            command(minecraft, CiGear.display(pieces.get(k), px, P3_FLOOR + 2.4, z + 7.5, yaw, 1.0F));
        }
    }

    /** 建物の写真の間は、HUDを描かない（開いたままの透明な画面があるので、F1 と同じ設定では消えない）。 */
    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
        if (ENABLED && hideHud) {
            event.setCanceled(true);
        }
    }

    /** 写真のじゃまになる、チャットの文と右上の小窓（実績・レシピ）を消す。 */
    /** スキルツリーの撮影の、何枚目か（11月24日）。 */
    private static int treeShot;

    /**
     * 撮影の見本：取れている節のとなりの、ステータスの節を {@code count} 個まで取る（サーバーが確かめる。11月24日）。
     * 核に近い順に取るので、核から道がのびて見える。
     */
    private static void takeTreeNodesForShot(int count) {
        ClientPlayerState state = ClientPlayerState.get();
        jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C.TreeInfo tree = ClientDefinitions.get().tree(state.jobIndex());
        if (tree == null) {
            return;
        }
        List<jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C.TreeNodeInfo> nodes = tree.nodes();
        boolean[] taken = new boolean[nodes.size()];
        for (int i = 0; i < nodes.size(); i++) {
            jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C.TreeNodeInfo node = nodes.get(i);
            taken[i] = switch (node.kindEnum()) {
                case CORE -> true;
                case SKILL -> node.skill() >= 0 && state.rank(node.skill()) > 0;
                default -> state.hasTreeNode(node.id());
            };
        }
        int[] links = tree.links();
        for (int sent = 0; sent < count; sent++) {
            int best = -1;
            for (int k = 0; k + 1 < links.length; k += 2) {
                for (int side = 0; side < 2; side++) {
                    int from = links[k + side];
                    int to = links[k + 1 - side];
                    if (from < 0 || to < 0 || from >= nodes.size() || to >= nodes.size() || !taken[from] || taken[to]) {
                        continue;
                    }
                    jp.amemaru.lostconnection.job.def.SkillTreeDef.Kind kind = nodes.get(to).kindEnum();
                    if (kind != jp.amemaru.lostconnection.job.def.SkillTreeDef.Kind.STAT
                            && kind != jp.amemaru.lostconnection.job.def.SkillTreeDef.Kind.NOTABLE) {
                        continue;
                    }
                    if (best < 0 || Math.abs(nodes.get(to).y()) < Math.abs(nodes.get(best).y())) {
                        best = to;
                    }
                }
            }
            if (best < 0) {
                return;
            }
            taken[best] = true;
            ModNetwork.sendToServer(new jp.amemaru.lostconnection.network.c2s.TakeTreeNodeC2S(nodes.get(best).id()));
        }
    }

    /** 今の職業のツリーの、その種類の最初の節の名前（なければ空）。 */
    /** 今の職業のツリーの、最初の奥義の節（11月28日：まだ取れない奥義の写真に使う）。 */
    private static String firstUltimateNode() {
        jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C.TreeInfo tree = ClientDefinitions.get().tree(ClientPlayerState.get().jobIndex());
        if (tree == null) {
            return "";
        }
        for (jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C.TreeNodeInfo node : tree.nodes()) {
            if (node.kindEnum() == jp.amemaru.lostconnection.job.def.SkillTreeDef.Kind.SKILL) {
                jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C.SkillInfo skill = ClientDefinitions.get().skill(node.skill());
                if (skill != null && skill.ultimate()) {
                    return node.id();
                }
            }
        }
        return "";
    }

    private static String firstTreeNode(jp.amemaru.lostconnection.job.def.SkillTreeDef.Kind kind) {
        jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C.TreeInfo tree = ClientDefinitions.get().tree(ClientPlayerState.get().jobIndex());
        if (tree == null) {
            return "";
        }
        for (jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C.TreeNodeInfo node : tree.nodes()) {
            if (node.kindEnum() == kind) {
                return node.id();
            }
        }
        return "";
    }

    private static void clean(Minecraft minecraft) {
        minecraft.gui.getChat().clearMessages(false);
        minecraft.getToasts().clear();
    }

    /** スキル枠に、職業のスキル（{@code knight/heavy_slash} の形）を入れる。 */
    /** 職業のスキル（{@code wizard/star_burst} の形）の番号。なければ -1。 */
    private static int skillIndex(String path) {
        for (SyncDefinitionsS2C.SkillInfo skill : ClientDefinitions.get().skillsOf(ClientPlayerState.get().jobIndex())) {
            if (skill.id().getPath().equals(path)) {
                return skill.index();
            }
        }
        return -1;
    }

    private static void setLoadout(int slot, String path) {
        ClientPlayerState state = ClientPlayerState.get();
        for (SyncDefinitionsS2C.SkillInfo skill : ClientDefinitions.get().skillsOf(state.jobIndex())) {
            if (skill.id().getPath().equals(path)) {
                ModNetwork.sendToServer(new SetLoadoutC2S(slot, skill.index()));
                return;
            }
        }
        AmemaruMod.LOGGER.warn("[amemaru] CI: skill {} not found for the loadout", path);
    }

    /** 目の前に、訓練人形を3体（真ん中と左右）置く。 */
    private static void spawnDummies(Minecraft minecraft) {
        command(minecraft, "execute as @p at @p run amemaru admin dummy 20");
        command(minecraft, "execute as @p at @p positioned ^2 ^ ^1 run amemaru admin dummy 20");
        command(minecraft, "execute as @p at @p positioned ^-2 ^ ^1 run amemaru admin dummy 20");
    }

    /** スキル枠のスキルを、キーを押したときと同じように使う。 */
    private static void useSkill(Minecraft minecraft, int slot) {
        if (minecraft.player != null) {
            SkillInput.use(minecraft, minecraft.player, slot);
        }
    }

    /** 描き終わったフレームを写す。 */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!ENABLED) {
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            frames++;
            return;
        }
        if (pendingShot == null) {
            return;
        }
        String name = pendingShot;
        pendingShot = null;
        Minecraft minecraft = Minecraft.getInstance();
        try (NativeImage image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
            String base64 = Base64.getEncoder().encodeToString(image.asByteArray());
            int total = (base64.length() + CHUNK - 1) / CHUNK;
            AmemaruMod.LOGGER.info("[amemaru] CI screenshot '{}' {}x{} ({} chunks)", name, image.getWidth(), image.getHeight(), total);
            for (int i = 0; i < total; i++) {
                String part = base64.substring(i * CHUNK, Math.min(base64.length(), (i + 1) * CHUNK));
                AmemaruMod.LOGGER.info("AMEMARU_SHOT|{}|{}|{}|{}", name, i, total, part);
            }
        } catch (Exception e) {
            AmemaruMod.LOGGER.error("[amemaru] CI screenshot '{}' failed", name, e);
        }
    }

    private static void next(int nextStage, int ticks) {
        stage = nextStage;
        wait = ticks;
        frames = 0;
    }

    /** 何も描かない、ゲームを止めない画面。開いている間も、後ろのHUDは描かれる。 */
    private static final class HoldScreen extends Screen {
        HoldScreen() {
            super(Component.empty());
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public boolean shouldCloseOnEsc() {
            return false;
        }
    }

    /**
     * 何も描かない画面にする（Phase 6 その4 の段取りから）。画面が空（null）になると、mc-runtime-test がその間に自動テストを
     * 始めて、サーバーが遅れる（run 163 で、依頼を出す前に「出した依頼」を撮ってしまった）。画面を閉じたら、同じ tick でこれにする。
     */
    /** 街の真ん中（建てる前は null）。 */
    @Nullable
    static BlockPos cityOrigin() {
        return cityOrigin;
    }

    static void hold(Minecraft minecraft) {
        minecraft.setScreen(new HoldScreen());
    }

    /** サーバーとしてコマンドを打つ（Phase 6 その4 の段取りから）。 */
    static void runCommand(Minecraft minecraft, String command) {
        command(minecraft, command);
    }

    private static void command(Minecraft minecraft, String command) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }
}
