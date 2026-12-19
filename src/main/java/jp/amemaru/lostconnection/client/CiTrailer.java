package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.admin.CityOutskirts;
import jp.amemaru.lostconnection.client.screen.SkillTreeScreen;
import jp.amemaru.lostconnection.client.screen.StatusScreen;
import jp.amemaru.lostconnection.core.config.ClientConfig;
import jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C;
import jp.amemaru.lostconnection.tower.FloorBuild;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.Util;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 12月19日：トレーラーの映像素材を、GitHub Actions のゲームの中で撮る（{@code -Damemaru.ci.trailer=<撮る部分>} のときだけ動く。
 * 遊ぶときは何もしない）。
 *
 * <p>CI の機械には画面の部品がない（ソフトで描く）ので、1コマを描くのに時間がかかる。ふつうに録ると、ゲームの時間が先へ進んで
 * 速回しになる。そこで、撮っている間はゲームの時計を止めて、1コマごとに 1/30 秒ずつだけ進める（クライアントの tick とサーバーの tick を
 * そろえて進める）。カメラは、見えない印（{@link EntityType#MARKER}）をカメラにして、決めた通り道をなめらかに動かす。描けた絵は
 * ffmpeg に渡して MP4 にする（{@code run/videos/<名前>.mp4}）。</p>
 *
 * <ul>
 *   <li>区画がまだ描けていないコマ（遠くの区画が届く前・形を作り直している途中）は撮らず、時計を止めたまま描き直す（穴のあいた絵を撮らない）</li>
 *   <li>HUD・チャット・名前の札・敵の名前と HP のバーは描かない（画面のカットだけ、その画面を描く）</li>
 *   <li>縦長（{@code portrait} の部分）は、窓を 1080×1920 にする。窓がその大きさにならないときは、カメラを横に倒して撮り、ffmpeg で起こす</li>
 *   <li>撮り終えたら、ゲームを閉じる（クライアントでの自動テストは、ふだんの CI で動かす）</li>
 * </ul>
 *
 * <p>カメラの通り道は、tools/mapgen の階と街の設計データを、手元で光線で描いて確かめてから決めた（見え方の下書き）。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class CiTrailer {
    private static final String SPEC = System.getProperty("amemaru.ci.trailer", "").trim();
    /** 撮る部分（「部分@名前の頭+名前の頭」と書くと、その部分の中の、名前がそれで始まるカットだけを撮り直す）。 */
    private static final String PART = SPEC.contains("@") ? SPEC.substring(0, SPEC.indexOf('@')) : SPEC;
    private static final List<String> ONLY = SPEC.contains("@") ? List.of(SPEC.substring(SPEC.indexOf('@') + 1).split("\\+")) : List.of();
    /** トレーラーの素材を撮るか。 */
    public static final boolean ENABLED = !PART.isEmpty();
    private static final boolean PORTRAIT = PART.contains("portrait");
    private static final int FPS = 30;
    private static final int WIDTH = PORTRAIT ? 1080 : 1920;
    private static final int HEIGHT = PORTRAIT ? 1920 : 1080;
    /** 街を建てる所（ワールドの出る所から離す）。y は平らな地面の高さ（道のブロック）。 */
    private static final BlockPos TOWN = new BlockPos(1024, 64, 0);
    private static final Pattern STATS = Pattern.compile("pC: *(\\d+), pU: *(\\d+)");

    /** 主人公の職業ごとの見た目（霜銀の装備：頭・胴・脚・足・右手・左手）。 */
    private static final String[] KNIGHT = {"frost_silver_knight_helm", "frost_silver_knight_cuirass", "frost_silver_knight_greaves",
            "frost_silver_knight_sabatons", "frost_silver_sword", "frost_silver_shield"};
    private static final String[] WIZARD = {"frost_silver_wizard_hat", "frost_silver_wizard_robe", "frost_silver_wizard_legwear",
            "frost_silver_wizard_shoes", "frost_silver_staff", null};
    private static final String[] ARCHER = {"frost_silver_archer_cap", "frost_silver_archer_jerkin", "frost_silver_archer_leggings",
            "frost_silver_archer_boots", "frost_silver_bow", null};
    private static final String[] MONK = {"frost_silver_monk_headband", "frost_silver_monk_gi", "frost_silver_monk_hakama",
            "frost_silver_monk_sandals", "frost_silver_gauntlets", null};
    private static final String[] ROGUE = {"frost_silver_rogue_mask", "frost_silver_rogue_garb", "frost_silver_rogue_leggings",
            "frost_silver_rogue_tabi", "frost_silver_daggers", null};
    private static final String[] HEALER = {"frost_silver_healer_hood", "frost_silver_healer_robe", "frost_silver_healer_legwear",
            "frost_silver_healer_shoes", "frost_silver_bell_staff", null};

    private static final List<Step> STEPS = new ArrayList<>();
    private static int stepIndex = -1;
    private static int stepAge;
    private static boolean done;
    private static int closeIn = -1;
    /** 開いておく画面（ふつうは何も描かない画面。画面のカットの間は、その画面）。 */
    private static Supplier<Screen> desiredScreen = HoldScreen::new;
    private static Class<?> desiredClass = HoldScreen.class;
    /** 窓を横に倒して撮るか（窓が縦長にならなかったとき）。 */
    private static boolean rolled;
    private static long startedAt;

    private CiTrailer() {
    }

    // ================================================================ 進め方

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) {
            return;
        }
        if (Clock.lockstep) {
            Clock.clientTicks++;
        }
        Minecraft mc = Minecraft.getInstance();
        if (closeIn >= 0 && closeIn-- == 0) {
            // 撮り終えた：ゲームを閉じる（このあとの段は、ログと素材を書き出す）
            mc.stop();
            return;
        }
        if (mc.player == null || mc.level == null) {
            return;
        }
        // 何も描かない画面（またはカットの画面）を開いたままにする。mc-runtime-test は毎 tick のはじめに画面を閉じるので、毎 tick 開き直す。
        // 画面が閉じたままの tick があると、自動テストが撮影の途中で始まる
        if (mc.screen == null || mc.screen.getClass() != desiredClass) {
            mc.setScreen(desiredScreen.get());
        }
        if (done) {
            return;
        }
        if (stepIndex < 0) {
            STEPS.clear();
            script(PART, STEPS);
            stepIndex = 0;
            stepAge = 0;
            startedAt = Util.getMillis();
            AmemaruMod.LOGGER.info("[amemaru][trailer] part {}: {} steps", PART, STEPS.size());
        }
        if (Shot.current != null && Shot.current.recording) {
            return;
        }
        if (stepIndex >= STEPS.size()) {
            finish(mc);
            return;
        }
        Step step = STEPS.get(stepIndex);
        boolean next;
        try {
            next = step.run(mc, stepAge++);
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.error("[amemaru][trailer] step {} failed", stepIndex, e);
            next = true;
        }
        if (next) {
            stepIndex++;
            stepAge = 0;
        }
    }

    private static void finish(Minecraft mc) {
        done = true;
        Clock.end();
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
        AmemaruMod.LOGGER.info("[amemaru][trailer] part {} finished in {} s", PART, (Util.getMillis() - startedAt) / 1000L);
        closeIn = 40;
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!ENABLED) {
            return;
        }
        Shot shot = Shot.current;
        if (shot == null || !shot.recording) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        try {
            if (event.phase == TickEvent.Phase.START) {
                shot.beforeFrame(mc);
            } else {
                shot.afterFrame(mc);
            }
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.error("[amemaru][trailer] shot {} failed", shot.name, e);
            shot.stop(mc);
        }
    }

    /** HUD・チャット・字幕・ボスの名前のバーなどを描かない（画面は、この外で描かれる）。 */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        if (ENABLED) {
            event.setCanceled(true);
        }
    }

    /** 名前の札を描かない（ほかの所が出すと決めても、いちばん最後に消す）。 */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNameTag(RenderNameTagEvent event) {
        if (ENABLED) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (ENABLED && rolled && Shot.current != null && Shot.current.recording) {
            event.setRoll(90.0F);
        }
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        Shot shot = Shot.current;
        if (ENABLED && shot != null && shot.recording && shot.fov > 0.0) {
            event.setFOV(shot.fov);
        }
    }

    /** サーバーの tick を、クライアントの時計にそろえる（撮っている間だけ）。待つ間も、区画を読み込む仕事は進める。 */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (!ENABLED) {
            return;
        }
        if (event.phase == TickEvent.Phase.END) {
            if (Clock.lockstep) {
                Clock.serverTicks++;
            }
            return;
        }
        if (!Clock.lockstep) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        long deadline = Util.getMillis() + 60_000L;
        while (Clock.lockstep && Clock.serverTicks >= Clock.clientTicks + 1 && Util.getMillis() < deadline) {
            boolean worked = false;
            if (server != null) {
                for (ServerLevel level : server.getAllLevels()) {
                    worked |= level.getChunkSource().pollTask();
                }
            }
            if (!worked) {
                LockSupport.parkNanos(1_000_000L);
            }
        }
    }

    // ================================================================ 台本

    /**
     * 撮る部分ごとの段取り。部分は CI の別々の機械で並べて撮る（ワールドは部分ごとに別）。
     *
     * <ul>
     *   <li>town：街（01 夜明けの空・02 朝の通り・03 大結晶・04 塔の門・29 夕暮れ）と、画面（14 ステータス・19 スキルツリー）</li>
     *   <li>floors_a・floors_b：塔の1〜5階・6〜9階の景色（05〜13）</li>
     *   <li>skills：ナイト・ウィザード・アーチャー・モンクの技（15〜18）</li>
     *   <li>bosses_a・bosses_b：1・3・4・5階・6〜10階のボス（20〜28）</li>
     *   <li>portrait_a・portrait_b：縦長の版（v01〜v09）</li>
     *   <li>12月19日（曲を切らない長い版のための撮り足し）：town_b（30〜34 街の別の所と夜）・floors_c（37〜40 6・8・9・10階の別の所）・
     *       fights_a・fights_b（41〜48 6つの職業が、その階の敵と戦う）・bosses_c・bosses_d（50〜59 2階のボスと、ほかのボスを
     *       別の職業・別の技で。カメラは左の肩ごし）</li>
     * </ul>
     */
    private static void script(String part, List<Step> steps) {
        steps.add(setup());
        switch (part) {
            case "town" -> {
                town(steps);
                if (want("01_dawn_sky")) {
                    steps.add(dawnSky());
                }
                if (want("02_town_street")) {
                    steps.add(Shot.of("02_town_street", 7).time(1000)
                            .key("{at:0.5,2.6,58}", "{at:0.5,5,0}")
                            .key("{at:0.5,2.6,47}", "{at:0.5,6,0}")
                            .key("{at:0.5,2.6,36}", "{at:0.5,7,0}"));
                }
                if (want("03_crystal")) {
                    steps.add(crystal("03_crystal", 6));
                }
                if (want("04_tower_gate")) {
                    steps.add(Shot.of("04_tower_gate", 7).time(2500)
                            .key("{at:0.5,3.2,-114}", "{at:0.5,18,-165}")
                            .key("{at:0.5,4.4,-130}", "{at:0.5,13,-165}")
                            .key("{at:0.5,6,-146}", "{at:0.5,10,-172}")
                            .key("{at:0.5,6.2,-156}", "{at:0.5,9.5,-172}"));
                }
                if (want("29_dusk_title")) {
                    steps.add(Shot.of("29_dusk_title", 9).time(12650).anchor("{at:20,30,60}")
                            .key("{at:10,24,34}", "{at:-10,8,-20}")
                            .key("{at:30,44,90}", "{at:-20,14,-60}")
                            .key("{at:50,72,150}", "{at:-30,20,-100}"));
                }
                if (want("14_ui_status") || want("19_ui_skilltree")) {
                    hero(steps, "knight", KNIGHT);
                    learnKnightTree(steps);
                }
                if (want("14_ui_status")) {
                    steps.add(Shot.of("14_ui_status", 4).time(6000).actor("{at:0.5,1,12.5} 180 -5")
                            .screen(StatusScreen::new, StatusScreen.class));
                }
                if (want("19_ui_skilltree")) {
                    steps.add(Shot.of("19_ui_skilltree", 5).time(6000).actor("{at:0.5,1,12.5} 180 -5")
                            .screen(SkillTreeScreen::new, SkillTreeScreen.class)
                            .client(0.4, mc -> selectSkill(mc, "whirlwind"))
                            .client(1.6, mc -> selectSkill(mc, "earth_splitter"))
                            .client(2.8, mc -> selectSkill(mc, "heaven_cleave"))
                            .client(4.0, mc -> selectSkill(mc, "unfallen_castle")));
                }
            }
            case "floors_a" -> {
                if (want("05_f01_grassland")) {
                    floor(steps, 1);
                    steps.add(Shot.of("05_f01_grassland", 6).time(1500)
                            .key("{f1:189,28,266}", "{f1:176,17,222}")
                            .key("{f1:184,25,250}", "{f1:175,16,212}")
                            .key("{f1:180,23,238}", "{f1:173,15,202}"));
                }
                if (want("06_f02_forest")) {
                    floor(steps, 2);
                    steps.add(Shot.of("06_f02_forest", 6).time(1500)
                            .key("{f2:216,20.5,212}", "{f2:216,19,160}")
                            .key("{f2:216,20.5,196}", "{f2:216,19,150}"));
                }
                if (want("07_f03_waterway")) {
                    floor(steps, 3);
                    steps.add(Shot.of("07_f03_waterway", 6).time(1500)
                            .key("{f3:226.5,28.6,432}", "{f3:228,27,380}")
                            .key("{f3:226.5,28.8,408}", "{f3:229,27,355}"));
                }
                if (want("08_f04_temple")) {
                    floor(steps, 4);
                    steps.add(Shot.of("08_f04_temple", 6).time(1500)
                            .key("{f4:264,52,527}", "{f4:264,27,430}")
                            .key("{f4:264,46,508}", "{f4:264,27,420}"));
                }
                if (want("09_f05_altar")) {
                    floor(steps, 5);
                    steps.add(Shot.of("09_f05_altar", 6).time(1500)
                            .key("{f5:288,80,132}", "{f5:288,52,66}")
                            .key("{f5:288,72,118}", "{f5:288,51,64}"));
                }
            }
            case "floors_b" -> {
                if (want("10_f06_village")) {
                    floor(steps, 6);
                    steps.add(Shot.of("10_f06_village", 6).time(1500)
                            .key("{f6:312,38,452}", "{f6:312,18,388}")
                            .key("{f6:312,30,436}", "{f6:312,18,378}"));
                }
                if (want("11_f07_iceforest")) {
                    floor(steps, 7);
                    steps.add(Shot.of("11_f07_iceforest", 6).time(1500)
                            .key("{f7:336,28,646}", "{f7:336,20,560}")
                            .key("{f7:336,25,632}", "{f7:336,19,552}"));
                }
                if (want("12_f08_lake")) {
                    floor(steps, 8);
                    steps.add(Shot.of("12_f08_lake", 6).time(1500)
                            .key("{f8:360,36,470}", "{f8:360,28,428}")
                            .key("{f8:360,32,456}", "{f8:360,28,426}"));
                }
                if (want("13_f09_castle")) {
                    floor(steps, 9);
                    // 霧が濃いので、外庭の凍った兵士の隊列の中を、城へ向かって低く進む（城は霧の中の影）
                    steps.add(Shot.of("13_f09_castle", 6).time(1500)
                            .key("{f9:384.5,34.5,560}", "{f9:384.5,34,480}")
                            .key("{f9:384.5,34.2,540}", "{f9:384.5,34,470}"));
                }
            }
            case "skills" -> {
                if (want("15_skill_knight")) {
                    floor(steps, 4);
                    hero(steps, "knight", KNIGHT);
                    learn(steps, "knight", "earth_splitter", "whirlwind", "heaven_cleave");
                    steps.add(skillShot("15_skill_knight", 6, "{f4:264.5,25,328} 180 8",
                            new String[]{"broken_beast {f4:262.5,25,320.5}", "broken_beast {f4:266.5,25,320.5}",
                                    "prayer_echo {f4:260.5,25,322.5}", "prayer_echo {f4:268.5,25,322.5}"})
                            .key("{f4:270.5,27.0,331}", "{f4:263.5,26,324.5}")
                            .key("{f4:270.5,26.8,327.5}", "{f4:263.5,26,324}")
                            .use(0.6, 0).use(2.6, 1).use(4.0, 2));
                }
                if (want("16_skill_wizard")) {
                    floor(steps, 7);
                    hero(steps, "wizard", WIZARD);
                    learn(steps, "wizard", "meteor_shower", "comet");
                    steps.add(skillShot("16_skill_wizard", 6, "{f7:336.5,17,532} 180 12",
                            new String[]{"ice_stag {f7:333.5,17,523.5}", "ice_stag {f7:336.5,17,522.5}", "ice_stag {f7:339.5,17,523.5}"})
                            .key("{f7:339.8,19.4,538.5}", "{f7:336.5,18.5,522}")
                            .key("{f7:339.1,19.1,536.4}", "{f7:336.5,18.5,521.5}")
                            .use(0.3, 0).use(3.6, 1));
                }
                if (want("17_skill_archer")) {
                    floor(steps, 1);
                    hero(steps, "archer", ARCHER);
                    learn(steps, "archer", "hundred_rain", "arrow_storm", "shooting_star");
                    steps.add(skillShot("17_skill_archer", 6, "{f1:186.5,10,270} 180 10",
                            new String[]{"kakekiba_wolf {f1:183.5,10.5,262.5}", "kakekiba_wolf {f1:186.5,11.5,261.5}",
                                    "kakekiba_wolf {f1:189.5,12.5,262.5}", "ishikure_soldier {f1:186.5,11.5,258.5}"})
                            .key("{f1:196,14.8,273}", "{f1:186,11.5,265}")
                            .key("{f1:196,14.6,269}", "{f1:186,11.5,264}")
                            .use(0.4, 0).use(2.8, 1).use(4.2, 2));
                }
                if (want("18_skill_monk")) {
                    floor(steps, 4);
                    hero(steps, "monk", MONK);
                    learn(steps, "monk", "hundred_fists", "rising_dragon", "overlord_fists");
                    steps.add(skillShot("18_skill_monk", 6, "{f4:264.5,25,330} 180 4",
                            new String[]{"broken_beast {f4:263.5,25,326.5}", "broken_beast {f4:266.5,25,326.5}",
                                    "prayer_echo {f4:264.5,25,324.5}"})
                            .key("{f4:259,26.8,333.5}", "{f4:265,26,326}")
                            .key("{f4:258.5,26.6,330}", "{f4:265,26,325.5}")
                            .use(0.5, 0).use(2.5, 1).use(4.0, 2));
                }
            }
            case "bosses_a" -> {
                hero(steps, "knight", KNIGHT);
                learn(steps, "knight", "whirlwind", "heaven_cleave", "leap_slash");
                // 大きなボス（ヴェルドホーンは跳んで主人公のそばに降りる）は、カメラを遠めにする。水門の広間は暗いので明るく
                boss(steps, 1, "veldhorn", "20_boss_veldhorn", 6, "{f1:192.5,15,62.5}", "{f1:192.5,15,51.5}", 2.5, "leap", "charge", 1.5, 0.5);
                boss(steps, 3, "hydram", "21_boss_hydram", 6, "{f3:240.5,15,50.5}", "{f3:240.5,15,40.5}", 3.0, "cannon", "whirl", 1.3, 1.0);
                boss(steps, 4, "cantare", "22_boss_cantare", 6, "{f4:264.5,25,84.5}", "{f4:264.5,26,74.5}", 2.5, "pillars", "wave");
                boss(steps, 5, "ancient_guardian", "23_boss_guardian", 6, "{f5:288.5,49,73.5}", "{f5:288.5,49,63.5}", 3.0, "beam",
                        "slam", 1.2, 0.7);
            }
            case "bosses_b" -> {
                hero(steps, "knight", KNIGHT);
                learn(steps, "knight", "whirlwind", "heaven_cleave", "leap_slash");
                // 広場の真ん中の泉の西で（泉がボスを隠さないように）
                boss(steps, 6, "ordo", "24_boss_ordo", 6, "{f6:304.5,17,111.5}", "{f6:304.5,17,98.5}", 2.5, "icicle", "blizzard");
                boss(steps, 7, "reflecta", "25_boss_reflecta", 6, "{f7:336.5,17,111.5}", "{f7:336.5,17,101.5}", 2.0, "shards", "claw");
                boss(steps, 8, "mune", "26_boss_mune", 6, "{f8:360.5,25,145.5}", "{f8:360.5,19,128.5}", 3.0, "rise", "tail", 1.2, 0.5);
                boss(steps, 9, "valgrim", "27_boss_valgrim", 6, "{f9:384.5,31,141.5}", "{f9:384.5,31,130.5}", 2.5, "spears", "thrust", 1.0,
                        0.9);
                boss(steps, 10, "forgotten_queen", "28_boss_queen", 7, "{f10:288.5,31,45.5}", "{f10:288.5,34,27.5}", 3.0, "lance", "fan");
            }
            case "portrait_a" -> {
                town(steps);
                if (want("v01_crystal")) {
                    steps.add(crystalPortrait());
                }
                if (want("v02_town")) {
                    // 人は街の真ん中の上に残す（カメラについて街の北の外まで飛ぶと、届いていない区画の描き直しを待ち続けた）
                    steps.add(Shot.of("v02_town", 6).time(1500).anchor("{at:0.5,60,-40}")
                            .key("{at:0.5,95,30}", "{at:0.5,0,0}")
                            .key("{at:0.5,92,-40}", "{at:0.5,0,-70}")
                            .key("{at:0.5,88,-110}", "{at:0.5,0,-140}"));
                }
                if (want("v09_title")) {
                    steps.add(Shot.of("v09_title", 7).time(12650).anchor("{at:0.5,2,-110}")
                            .key("{at:0.5,2.6,-118}", "{at:0.5,20,-165}")
                            .key("{at:0.5,3,-126}", "{at:0.5,26,-165}"));
                }
                if (want("v03_f01_grassland")) {
                    floor(steps, 1);
                    steps.add(Shot.of("v03_f01_grassland", 6).time(1500)
                            .key("{f1:192.5,20,290}", "{f1:192.5,14,240}")
                            .key("{f1:192.5,18,268}", "{f1:192.5,14,220}"));
                }
            }
            case "portrait_b" -> {
                if (want("v04_f07_iceforest") || want("v05_skill_wizard")) {
                    floor(steps, 7);
                }
                if (want("v04_f07_iceforest")) {
                    steps.add(Shot.of("v04_f07_iceforest", 6).time(1500)
                            .key("{f7:336,24,628}", "{f7:336,19,560}")
                            .key("{f7:336,21,610}", "{f7:336,19,550}"));
                }
                if (want("v05_skill_wizard")) {
                    hero(steps, "wizard", WIZARD);
                    learn(steps, "wizard", "meteor_shower", "comet");
                    steps.add(skillShot("v05_skill_wizard", 6, "{f7:336.5,17,532} 180 12",
                            new String[]{"ice_stag {f7:333.5,17,523.5}", "ice_stag {f7:336.5,17,522.5}", "ice_stag {f7:339.5,17,523.5}"})
                            .key("{f7:338,18.5,539}", "{f7:336,22,522}")
                            .key("{f7:337.5,18.3,537}", "{f7:336,23,521}")
                            .use(0.3, 0).use(3.6, 1));
                }
                hero(steps, "knight", KNIGHT);
                learn(steps, "knight", "whirlwind", "heaven_cleave", "leap_slash");
                boss(steps, 7, "reflecta", "v07_boss_reflecta", 6, "{f7:336.5,17,111.5}", "{f7:336.5,17,101.5}", 2.0, "shards", "claw");
                boss(steps, 3, "hydram", "v06_boss_hydram", 6, "{f3:240.5,15,50.5}", "{f3:240.5,15,40.5}", 3.0, "cannon", "whirl", 1.0,
                        1.0);
                boss(steps, 10, "forgotten_queen", "v08_boss_queen", 6, "{f10:288.5,31,45.5}", "{f10:288.5,34,27.5}", 3.0, "lance",
                        "fan");
            }
            case "town_b" -> {
                town(steps);
                if (want("30_town_church")) {
                    // 西の通りを、結びの教会の正面へ進みながら上がる
                    steps.add(Shot.of("30_town_church", 6).time(2000)
                            .key("{at:-27,2.2,0.5}", "{at:-84,10,0.5}")
                            .key("{at:-38,4.2,0.5}", "{at:-84,13,0.5}")
                            .key("{at:-49,6.5,0.5}", "{at:-84,16,0.5}"));
                }
                if (want("32_town_lake")) {
                    // 城壁の外の湖畔の釣り場：岸に沿って、湖を見ながら北へ
                    steps.add(Shot.of("32_town_lake", 6).time(3000)
                            .key("{at:-92,4,104}", "{at:-124,0,84}")
                            .key("{at:-95,4.5,94}", "{at:-126,0,84}")
                            .key("{at:-98,5,82}", "{at:-128,0,86}"));
                }
                if (want("33_town_rooftops")) {
                    // 南東の屋根の上を、大結晶へ向かって低く飛ぶ（昼）
                    steps.add(Shot.of("33_town_rooftops", 6).time(5000)
                            .key("{at:90,34,70}", "{at:0,6,0}")
                            .key("{at:66,30,48}", "{at:0,8,-20}")
                            .key("{at:44,27,28}", "{at:0,10,-40}"));
                }
                if (want("34_town_night")) {
                    // 夜の中央広場：灯りの中の大結晶へ寄る（暗いので明るく）
                    steps.add(Shot.of("34_town_night", 6).time(18000).gamma(1.0)
                            .key("{at:-11.6,8,13.8}", "{at:0,11,0}")
                            .key("{at:-11.9,8.3,10}", "{at:0,11.5,0}")
                            .key("{at:-11.2,8.6,6.5}", "{at:0,12,0}"));
                }
            }
            case "floors_c" -> {
                if (want("37_f06_chapel")) {
                    floor(steps, 6);
                    // 凍った村の外れの教会（雪と針葉樹）
                    steps.add(Shot.of("37_f06_chapel", 6).time(1500)
                            .key("{f6:262,24,250}", "{f6:228,20,232}")
                            .key("{f6:256,22,244}", "{f6:228,21,232}")
                            .key("{f6:250,20,238}", "{f6:228,22,232}"));
                }
                if (want("38_f08_lake")) {
                    floor(steps, 8);
                    // 西の葦原から、静かな湖と雪の山
                    steps.add(Shot.of("38_f08_lake", 6).time(1500)
                            .key("{f8:140,30,450}", "{f8:104,31,426}")
                            .key("{f8:132,28.5,444}", "{f8:102,31,426}")
                            .key("{f8:124,27.5,438}", "{f8:100,31,426}"));
                }
                if (want("39_f09_hall")) {
                    floor(steps, 9);
                    // 王城の大広間：柱の並びに沿って
                    steps.add(Shot.of("39_f09_hall", 6).time(1500).gamma(0.8)
                            .key("{f9:360.6,35,449.4}", "{f9:370,33,446}")
                            .key("{f9:361.7,34.8,448.1}", "{f9:370,33.5,446}")
                            .key("{f9:362.9,34.6,447}", "{f9:370,34,446}"));
                }
                if (want("40_f10_throne")) {
                    floor(steps, 10);
                    // 忘却の玉座の間：だれもいない玉座へ、まっすぐ進む
                    steps.add(Shot.of("40_f10_throne", 6).time(1500)
                            .key("{f10:288.5,39,103}", "{f10:288.5,36,27.5}")
                            .key("{f10:288.5,38,95}", "{f10:288.5,37,27.5}")
                            .key("{f10:288.5,37,86}", "{f10:288.5,38,27.5}"));
                }
            }
            case "fights_a" -> {
                fight(steps, "41_fight_rogue_a", 2, 214.5, 19, 258.5, 0, 1, "rogue", ROGUE,
                        new String[]{"binding_threads", "phantom_blades", "thousand_shadows"},
                        new String[]{"hakage_kitsune", "hakage_kitsune", "hakage_kitsune", "juhihei"});
                fight(steps, "42_fight_healer_a", 3, 224.5, 27, 278.5, 0, 1, "healer", HEALER,
                        new String[]{"judgment_bell", "heavens_bell", "calming_circle"},
                        new String[]{"yodomi_slime", "suimon_nezumi", "yodomi_slime", "soujikihei"});
                fight(steps, "43_fight_rogue_b", 6, 306.5, 17, 410.5, 315, 1, "rogue", ROGUE,
                        new String[]{"venom_veil", "shadow_walk", "corrosion_storm"},
                        new String[]{"frost_wolf", "frost_wolf", "frost_wolf", "frost_bear"});
                fight(steps, "47_fight_wizard_b", 6, 228.5, 17, 234.5, 0, 1, "wizard", WIZARD,
                        new String[]{"thunder_dragon", "absolute_zero", "ice_lance_rain"},
                        new String[]{"frost_bear", "frost_wolf", "frost_bear", "statue_echo"});
            }
            case "fights_b" -> {
                fight(steps, "44_fight_knight_b", 8, 372.5, 25, 598.5, 315, -1, "knight", KNIGHT,
                        new String[]{"great_wheel", "ground_breaker", "spiral_cleave"},
                        new String[]{"frost_crane", "frost_crane", "frost_crane", "fog_wraith"});
                fight(steps, "45_fight_monk_b", 9, 382.5, 31, 556.5, 135, 1, "monk", MONK,
                        new String[]{"ki_vortex", "mountain_breaker", "whirl_fist"},
                        new String[]{"frozen_guard", "frost_hound", "frozen_guard", "forgotten_maid"});
                fight(steps, "46_fight_healer_b", 10, 290.5, 31, 284.5, 135, 1, "healer", HEALER,
                        new String[]{"prayer_circle", "judgment_light", "celestial_bell"},
                        new String[]{"forgotten_attendant", "ice_bud", "forgotten_attendant", "memory_eater"});
                fight(steps, "48_fight_archer_b", 2, 94.5, 27, 126.5, 270, 1, "archer", ARCHER,
                        new String[]{"sky_piercer", "whirl_arrows", "storm_volley"},
                        new String[]{"hakage_kitsune", "pokodake", "hakage_kitsune", "mayoi_bi"});
            }
            case "bosses_c" -> {
                bossAs(steps, "rogue", ROGUE, "shadow_strike", "toxic_fog");
                boss(steps, 2, "old_ward", "50_boss_oldward", 6, "{f2:216.5,19,67.5}", "{f2:216.5,19,56.5}", 3.0, "crack", "dark", 1.2,
                        0.5, true);
                bossAs(steps, "monk", MONK, "adamant_crush", "spin_kick");
                boss(steps, 1, "veldhorn", "51_boss_veldhorn_b", 6, "{f1:192.5,15,62.5}", "{f1:192.5,15,51.5}", 2.5, "stomp", "earth_split",
                        1.5, 0.5, true);
                bossAs(steps, "wizard", WIZARD, "blizzard", "light_lance");
                boss(steps, 3, "hydram", "52_boss_hydram_b", 6, "{f3:240.5,15,50.5}", "{f3:240.5,15,40.5}", 3.0, "flood", "sweep", 1.3, 1.0,
                        true);
                bossAs(steps, "archer", ARCHER, "arrow_rain", "piercing_light");
                boss(steps, 4, "cantare", "53_boss_cantare_b", 6, "{f4:264.5,25,84.5}", "{f4:264.5,26,74.5}", 2.5, "song", "echo", 1.0, 0.5,
                        true);
                bossAs(steps, "healer", HEALER, "healing_spring", "judgment_bell");
                boss(steps, 5, "ancient_guardian", "54_boss_guardian_b", 6, "{f5:288.5,49,73.5}", "{f5:288.5,49,63.5}", 3.0, "judge", "sever",
                        1.2, 0.7, true);
            }
            case "bosses_d" -> {
                bossAs(steps, "rogue", ROGUE, "shadow_run", "poison_mist");
                boss(steps, 6, "ordo", "55_boss_ordo_b", 6, "{f6:304.5,17,111.5}", "{f6:304.5,17,98.5}", 2.5, "gaze", "sweep", 1.0, 0.5, true);
                bossAs(steps, "wizard", WIZARD, "chain_lightning", "frost_wave");
                boss(steps, 7, "reflecta", "56_boss_reflecta_b", 6, "{f7:336.5,17,111.5}", "{f7:336.5,17,101.5}", 2.0, "prism", "scatter", 1.0,
                        0.5, true);
                bossAs(steps, "archer", ARCHER, "burst_arrow", "drill_arrow");
                boss(steps, 8, "mune", "57_boss_mune_b", 6, "{f8:360.5,25,145.5}", "{f8:360.5,19,128.5}", 3.0, "wave", "veil", 1.2, 0.5, true);
                bossAs(steps, "healer", HEALER, "purifying_chime", "heavens_bell");
                boss(steps, 9, "valgrim", "58_boss_valgrim_b", 6, "{f9:384.5,31,141.5}", "{f9:384.5,31,130.5}", 2.5, "march", "bash", 1.0, 0.9,
                        true);
                bossAs(steps, "monk", MONK, "sky_kick", "chain_kicks");
                boss(steps, 10, "forgotten_queen", "59_boss_queen_b", 6, "{f10:288.5,31,45.5}", "{f10:288.5,34,27.5}", 3.0, "blizzard",
                        "oblivion", 1.0, 0.5, true);
            }
            default -> AmemaruMod.LOGGER.warn("[amemaru][trailer] unknown part {}", part);
        }
    }

    /** 01：夜明けの雲の下から、城壁の街へ下りていく（西から東を向く。朝日の側を見る）。 */
    private static Shot dawnSky() {
        // 23000 ごろが朝焼けのいちばん濃い所（撮る前の待ちと、撮る間に 300 tick ほど進む）。地平線が入るように、少し遠くを見る
        return Shot.of("01_dawn_sky", 7).time(22950).anchor("{at:-60,40,20}")
                .key("{at:-150,115,60}", "{at:40,10,-20}")
                .key("{at:-125,88,48}", "{at:40,12,-20}")
                .key("{at:-100,62,36}", "{at:40,14,-20}");
    }

    /** 03：広場の大結晶を、下から見上げていく。 */
    private static Shot crystal(String name, double seconds) {
        return Shot.of(name, seconds).time(1000).anchor("{at:0,40,0}")
                .key("{at:0.5,2.6,15.5}", "{at:0.5,9,0}")
                .key("{at:0.5,3.6,12.5}", "{at:0.5,15,0}")
                .key("{at:0.5,4.8,9.5}", "{at:0.5,24,0}");
    }

    /** v01：縦長。大結晶を、広場の床から見上げて上へ抜ける。 */
    private static Shot crystalPortrait() {
        return Shot.of("v01_crystal", 6).time(1000).anchor("{at:0,40,0}")
                .key("{at:0.5,2.2,18}", "{at:0.5,8,0}")
                .key("{at:0.5,3.5,13}", "{at:0.5,20,0}")
                .key("{at:0.5,5,9.5}", "{at:0.5,32,0}");
    }

    /** はじめの設定：窓の大きさ・描く距離・HUD を隠す・ゲームのルール。 */
    private static Step setup() {
        return (mc, age) -> {
            if (age == 0) {
                long window = mc.getWindow().getWindow();
                GLFW.glfwSetWindowSize(window, WIDTH, HEIGHT);
                mc.options.hideGui = true;
                mc.options.pauseOnLostFocus = false;
                mc.options.renderDistance().set(16);
                mc.options.simulationDistance().set(10);
                mc.options.fov().set(70);
                mc.options.cloudStatus().set(CloudStatus.FANCY);
                mc.options.graphicsMode().set(GraphicsStatus.FANCY);
                mc.options.framerateLimit().set(260);
                mc.options.enableVsync().set(false);
                mc.options.bobView().set(false);
                ClientConfig.SCREEN_SHAKE.set(false);
                ClientConfig.SHOW_DAMAGE_NUMBERS.set(false);
                command(mc, "gamerule sendCommandFeedback false");
                command(mc, "gamerule doWeatherCycle false");
                command(mc, "gamerule doDaylightCycle true");
                command(mc, "gamerule doMobLoot false");
                command(mc, "gamerule showDeathMessages false");
                // 観戦の姿で街の上を遠くまで飛ぶと、まだ作られていない区画が届かず、描き直しを待ち続けた（12月19日の縦長の街）
                command(mc, "gamerule spectatorsGenerateChunks true");
                command(mc, "weather clear");
                command(mc, "gamemode spectator @p");
                command(mc, "effect give @p minecraft:invisibility infinite 0 true");
                command(mc, "attribute @p minecraft:generic.knockback_resistance base set 1");
                // 倒れない（HPは1まで）。倒れると、しばらくして街の教会へ戻され、撮っている階から消える（12月19日の1回目）
                command(mc, "amemaru admin debug guard @a on");
                // ボスの「みんなで受ける一撃」はひとりでは倒れるので、印と演出だけにする。全員を狙う大技は、ボスが自分では出さない
                command(mc, "amemaru admin boss share safe");
                command(mc, "amemaru admin boss party manual");
                return false;
            }
            if (age < 40) {
                return false;
            }
            int w = mc.getWindow().getWidth();
            int h = mc.getWindow().getHeight();
            rolled = PORTRAIT && (w != WIDTH || h != HEIGHT);
            if (rolled) {
                // 縦長の窓にならなかった：横長の窓のまま、カメラを横に倒して撮る（ffmpeg で90度起こす）
                GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), HEIGHT, WIDTH);
            }
            AmemaruMod.LOGGER.info("[amemaru][trailer] window {}x{} (wanted {}x{}{})", w, h, WIDTH, HEIGHT, rolled ? ", rolled" : "");
            return true;
        };
    }

    /** 街と城壁の外を建てる。 */
    private static void town(List<Step> steps) {
        steps.add(teleport(String.format(Locale.ROOT, "execute in minecraft:overworld run tp @p %d 180 %d", TOWN.getX(), TOWN.getZ()),
                100));
        int[] before = {0};
        steps.add((mc, age) -> {
            if (age == 0) {
                before[0] = CityCommands.builds;
                command(mc, String.format(Locale.ROOT, "amemaru admin city build at %d %d %d", TOWN.getX(), TOWN.getY(), TOWN.getZ()));
                return false;
            }
            return CityCommands.builds > before[0] || age > 20 * 240;
        });
        steps.add((mc, age) -> {
            if (age == 0) {
                before[0] = CityOutskirts.builds;
                command(mc, "amemaru admin city outskirts");
                return false;
            }
            return CityOutskirts.builds > before[0] || age > 20 * 400;
        });
        // 光の計算と、形の作り直しを待つ
        steps.add(wait(400));
        steps.add((mc, age) -> {
            AmemaruMod.LOGGER.info("[amemaru][trailer] town built at {} (city builds {}, outskirts builds {})", TOWN.toShortString(),
                    CityCommands.builds, CityOutskirts.builds);
            return true;
        });
    }

    /** 塔の階を建てる。 */
    private static void floor(List<Step> steps, int number) {
        int[] before = {0};
        steps.add((mc, age) -> {
            if (age == 0) {
                before[0] = FloorBuild.builds;
                command(mc, "amemaru admin map build floor " + number);
                return false;
            }
            boolean built = FloorBuild.builds > before[0];
            if (built || age > 20 * 400) {
                AmemaruMod.LOGGER.info("[amemaru][trailer] floor {} {}", number, built ? "built" : "not built (gave up waiting)");
                return true;
            }
            return false;
        });
    }

    /** 主人公の職業と見た目（霜銀の装備）。レベルは今の章の上限まで。 */
    private static void hero(List<Step> steps, String job, String[] gear) {
        List<String> list = new ArrayList<>();
        list.add("amemaru admin job set @a amemaru:" + job);
        list.add("amemaru admin level set @a 45");
        list.add("amemaru admin skill reset @a");
        String[] slots = {"armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.mainhand", "weapon.offhand"};
        for (int i = 0; i < slots.length; i++) {
            list.add("item replace entity @p " + slots[i] + " with " + (gear[i] == null ? "minecraft:air" : "amemaru:" + gear[i]));
        }
        steps.add(commands(20, list.toArray(new String[0])));
    }

    /** スキルを覚える（覚えた順に、スキル枠の 0・1・2 … に入る）。 */
    private static void learn(List<Step> steps, String job, String... skills) {
        String[] list = new String[skills.length];
        for (int i = 0; i < skills.length; i++) {
            list[i] = "amemaru admin skill learn @a amemaru:" + job + "/" + skills[i] + " 5";
        }
        steps.add(commands(10, list));
    }

    /** スキルツリーの画面に、覚えたところが見えるように（ナイトの技と守りの技をいくつも覚える）。 */
    private static void learnKnightTree(List<Step> steps) {
        learn(steps, "knight", "heavy_slash", "shield_bash", "whirlwind", "leap_slash", "earth_splitter", "great_wheel",
                "charge_slash", "war_cry", "parry", "rampart", "iron_resolve", "heaven_cleave", "unfallen_castle", "iron_wall",
                "fighting_spirit", "guardian_vow", "steadfast_shield", "blade_chain", "breaker");
    }

    /** スキルツリーの画面で、その技を選ぶ（右の説明が変わる）。 */
    private static void selectSkill(Minecraft mc, String path) {
        if (mc.screen instanceof SkillTreeScreen tree) {
            for (SyncDefinitionsS2C.SkillInfo skill : ClientDefinitions.get().skillsOf(ClientPlayerState.get().jobIndex())) {
                if (skill.id().getPath().endsWith("/" + path) || skill.id().getPath().equals(path)) {
                    tree.select(skill.index());
                }
            }
        }
    }

    /** 技のカット：主人公を立たせ、撮る直前に敵を出す（主人公の前の何ブロックか）。 */
    private static Shot skillShot(String name, double seconds, String heroSpot, String[] enemies) {
        Shot shot = Shot.of(name, seconds).time(1500).actor(heroSpot);
        String in = heroSpot.contains("{f") ? "execute in amemaru:tower " : "execute in minecraft:overworld ";
        String at = heroSpot.substring(0, heroSpot.indexOf('}') + 1);
        // 前のカットの敵が残っていれば消す（その階の飾りの「もの」は消さない）
        for (String enemy : enemies) {
            shot.before(in + "positioned " + at + " run kill @e[type=amemaru:" + enemy.split(" ", 2)[0] + ",distance=..60]");
        }
        for (String enemy : enemies) {
            String[] p = enemy.split(" ", 2);
            shot.before(in + "run summon amemaru:" + p[0] + " " + p[1]);
        }
        shot.before("amemaru admin debug vitals @a 100 100");
        shot.before("amemaru admin skill cooldown @a");
        // 撮り終えたら、出した敵を消す（残ると、次のカットの準備の間に主人公を襲う）
        for (String enemy : enemies) {
            shot.after(in + "positioned " + at + " run kill @e[type=amemaru:" + enemy.split(" ", 2)[0] + ",distance=..80]");
        }
        return shot;
    }

    /**
     * ボスのカット：広間に入って戦いを始め（はじまりの演出が終わるまで待つ）、撮る直前にボスを決まった所に戻す。
     * カメラは、主人公の右うしろの肩ごしに、ボスを見る（少しずつ寄る）。ボスは決めた2つの技を出し、主人公も技を返す。
     */
    private static void boss(List<Step> steps, int floor, String type, String name, double seconds, String heroAt, String bossAt,
                             double bossHeight, String skillA, String skillB) {
        boss(steps, floor, type, name, seconds, heroAt, bossAt, bossHeight, skillA, skillB, 1.0, 0.5);
    }

    /**
     * @param far   カメラの遠さ（1 がふつう。大きなボスは 1.5 ほど）
     * @param gamma 明るさ（0.5 がふつう。暗い広間は 1.0）
     */
    private static void boss(List<Step> steps, int floor, String type, String name, double seconds, String heroAt, String bossAt,
                             double bossHeight, String skillA, String skillB, double far, double gamma) {
        boss(steps, floor, type, name, seconds, heroAt, bossAt, bossHeight, skillA, skillB, far, gamma, false);
    }

    /** 次のボスのカットの主人公：職業と見た目、使う2つの技（スキル枠の 0・1）。 */
    private static void bossAs(List<Step> steps, String job, String[] gear, String skillA, String skillB) {
        hero(steps, job, gear);
        learn(steps, job, skillA, skillB);
    }

    /**
     * 戦いのカット（その階の敵と）：主人公をその所に立たせ、前（5ブロックに3体、7.5ブロックに1体）に敵を出して、肩ごしに撮る。
     * 主人公は 0.4・2.2・4.0 秒に、覚えた3つの技を順に使う。
     *
     * @param yaw  主人公の向き（0 が南、90 が西、180 が北、270 が東）
     * @param side 1 なら右の肩ごし、-1 なら左の肩ごし
     */
    private static void fight(List<Step> steps, String name, int floor, double x, double y, double z, float yaw, int side, String job,
                              String[] gear, String[] skills, String[] foes) {
        if (!want(name)) {
            return;
        }
        floor(steps, floor);
        hero(steps, job, gear);
        learn(steps, job, skills);
        Vec3 h = new Vec3(x, y, z);
        double r = Math.toRadians(yaw);
        Vec3 d = new Vec3(-Math.sin(r), 0.0, Math.cos(r));
        Vec3 right = new Vec3(-d.z, 0.0, d.x);
        Vec3 c0 = h.subtract(d.scale(6.0)).add(right.scale(3.0 * side)).add(0.0, 2.4, 0.0);
        Vec3 c1 = h.subtract(d.scale(4.4)).add(right.scale(2.4 * side)).add(0.0, 2.1, 0.0);
        Vec3 aim = h.add(d.scale(4.0)).add(0.0, 1.0, 0.0);
        String f = "f" + floor;
        Vec3[] spots = {h.add(d.scale(5.0)).add(right.scale(-2.5)), h.add(d.scale(5.0)), h.add(d.scale(5.0)).add(right.scale(2.5)),
                h.add(d.scale(7.5))};
        String[] enemies = new String[foes.length];
        for (int i = 0; i < foes.length; i++) {
            enemies[i] = foes[i] + " " + local(f, spots[i % spots.length]);
        }
        Shot shot = skillShot(name, 6, local(f, h) + " " + fmt(yaw) + " 0", enemies)
                .key(local(f, c0), local(f, aim))
                .key(local(f, c1), local(f, aim.add(0.0, 0.1, 0.0)));
        for (int i = 0; i < skills.length && i < 3; i++) {
            shot.use(0.4 + 1.8 * i, i);
        }
        steps.add(shot);
    }

    /** @param mirror カメラを左の肩ごしにする（同じボスの2つめのカット） */
    private static void boss(List<Step> steps, int floor, String type, String name, double seconds, String heroAt, String bossAt,
                             double bossHeight, String skillA, String skillB, double far, double gamma, boolean mirror) {
        if (!want(name)) {
            return;
        }
        floor(steps, floor);
        steps.add(commands(20,
                "gamemode adventure @p",
                "effect clear @p",
                "effect give @p minecraft:resistance infinite 4 true",
                "amemaru admin pillars complete " + floor + " @p",
                "amemaru admin debug vitals @a 100 100"));
        Vec3 hero = vec(resolveLocal(heroAt));
        Vec3 boss = vec(resolveLocal(bossAt));
        String f = "f" + floor;
        boolean tall = name.startsWith("v");
        // 縦長は、もう少しうしろから（ボスの背の高さが入るように）
        double back = (tall ? 8.0 : 6.0) * far;
        double side = (tall ? 2.0 : 3.3) * Math.sqrt(far);
        double lift = (tall ? 2.6 : 2.2) * Math.sqrt(far);
        Vec3 dir = boss.subtract(hero).normalize();
        Vec3 right = new Vec3(-dir.z, 0.0, dir.x).scale(mirror ? -1.0 : 1.0);
        Vec3 c0 = hero.subtract(dir.scale(back)).add(right.scale(side)).add(0.0, lift, 0.0);
        Vec3 c1 = hero.subtract(dir.scale(back - 1.9)).add(right.scale(side - 0.7)).add(0.0, lift - 0.3, 0.0);
        Vec3 aim = boss.add(0.0, bossHeight * 0.55, 0.0);
        float yaw = (float) (Mth.atan2(-dir.x, dir.z) * Mth.RAD_TO_DEG);
        steps.add(teleport("execute in amemaru:tower run tp @p " + local(f, hero) + " " + fmt(yaw) + " 0", 240));
        steps.add(Shot.of(name, seconds).time(6000).actor(local(f, hero) + " " + fmt(yaw) + " 0").gamma(gamma)
                // 9階の近衛長の部下は、主人公とカメラの間に立つので、撮る前に下がらせる（消す）
                .before("execute in amemaru:tower run kill @e[type=amemaru:valgrim_guard]")
                .before("execute in amemaru:tower run tp @e[type=amemaru:" + type + ",limit=1,sort=nearest] " + local(f, boss) + " "
                        + fmt(yaw + 180.0F) + " 0")
                .before("amemaru admin skill cooldown @a")
                .key(local(f, c0), local(f, aim))
                .key(local(f, c1), local(f, aim.add(0.0, 0.1, 0.0)))
                .at(0.3, "amemaru admin boss skill " + floor + " " + skillA)
                .at(3.2, "amemaru admin boss skill " + floor + " " + skillB)
                .use(1.8, 0).use(4.3, 1));
    }

    /** {fN:x,y,z} のまま、中の数だけ取り出す（階の中の座標）。 */
    private static String resolveLocal(String template) {
        Matcher m = Pattern.compile("\\{(at|f[0-9]+):(-?[0-9.]+),(-?[0-9.]+),(-?[0-9.]+)\\}").matcher(template);
        if (!m.find()) {
            return "0 0 0";
        }
        return m.group(2) + " " + m.group(3) + " " + m.group(4);
    }

    private static String local(String floor, Vec3 v) {
        return "{" + floor + ":" + fmt(v.x) + "," + fmt(v.y) + "," + fmt(v.z) + "}";
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    /** そのカットを撮るか（撮り直しで、名前の頭を書いたときは、それで始まるカットだけ）。 */
    private static boolean want(String name) {
        if (ONLY.isEmpty()) {
            return true;
        }
        for (String head : ONLY) {
            if (!head.isEmpty() && name.startsWith(head)) {
                return true;
            }
        }
        return false;
    }

    private static Step teleport(String command, int waitTicks) {
        return (mc, age) -> {
            if (age == 0) {
                command(mc, resolve(command));
            }
            return age >= waitTicks;
        };
    }

    private static Step commands(int waitTicks, String... commands) {
        return (mc, age) -> {
            if (age == 0) {
                for (String c : commands) {
                    command(mc, resolve(c));
                }
            }
            return age >= waitTicks;
        };
    }

    private static Step wait(int ticks) {
        return (mc, age) -> age >= ticks;
    }

    // ================================================================ 1つのカット

    private interface Step {
        /** 毎 tick 呼ぶ（age は、この段に入ってからの tick）。終わったら true。 */
        boolean run(Minecraft mc, int age);
    }

    /** 決まった時に打つコマンド。 */
    private record Timed(double at, String command) {
    }

    /** 決まった時に、クライアントですること（技を使う・画面の中を選ぶ）。 */
    private record Action(double at, Consumer<Minecraft> action) {
    }

    /** カメラの通り道の1点（位置と、見る所。{at:…}・{fN:…} の書き方）。 */
    private record Key(String pos, String look) {
    }

    private static final class Shot implements Step {
        @Nullable
        static Shot current;

        final String name;
        final double seconds;
        final List<Key> keys = new ArrayList<>();
        final List<Timed> timed = new ArrayList<>();
        final List<Action> actions = new ArrayList<>();
        final List<String> before = new ArrayList<>();
        final List<String> after = new ArrayList<>();
        int dayTime = -1;
        double fov = 70.0;
        double gamma = 0.5;
        /** 人が立つ所（区画を読み込ませる所。null ならカメラについて行く）。 */
        @Nullable
        String anchor;
        /** 人を見せる（null でなければ、ここに立たせて、見える姿にする。yaw・pitch つき）。 */
        @Nullable
        String actorSpot;
        @Nullable
        Supplier<Screen> screen;
        @Nullable
        Class<?> screenClass;

        // 撮っている間
        boolean recording;
        int phase;
        int stable;
        int frame;
        int total;
        int holds;
        int holdsThisFrame;
        long lastSection = Long.MIN_VALUE;
        int nextTimed;
        int nextAction;
        long recordStart;
        Vec3[] pos;
        Vec3[] look;
        @Nullable
        Entity camera;
        @Nullable
        Encoder encoder;
        boolean tower;

        private Shot(String name, double seconds) {
            this.name = name;
            this.seconds = seconds;
        }

        static Shot of(String name, double seconds) {
            return new Shot(name, seconds);
        }

        Shot key(String pos, String look) {
            keys.add(new Key(pos, look));
            return this;
        }

        Shot at(double seconds, String command) {
            timed.add(new Timed(seconds, command));
            timed.sort(Comparator.comparingDouble(Timed::at));
            return this;
        }

        Shot client(double seconds, Consumer<Minecraft> action) {
            actions.add(new Action(seconds, action));
            actions.sort(Comparator.comparingDouble(Action::at));
            return this;
        }

        /** その時に、スキル枠の技を使う（少し前に、いちばん近い敵の方を向いておく）。 */
        Shot use(double seconds, int slot) {
            client(Math.max(0.0, seconds - 0.15), CiTrailer::faceFoe);
            return client(seconds, mc -> {
                if (mc.player != null) {
                    SkillInput.use(mc, mc.player, slot);
                }
            });
        }

        Shot before(String command) {
            before.add(command);
            return this;
        }

        Shot after(String command) {
            after.add(command);
            return this;
        }

        Shot gamma(double gamma) {
            this.gamma = gamma;
            return this;
        }

        Shot time(int dayTime) {
            this.dayTime = dayTime;
            return this;
        }

        Shot fov(double fov) {
            this.fov = fov;
            return this;
        }

        Shot anchor(String spot) {
            this.anchor = spot;
            return this;
        }

        Shot actor(String spotWithAngles) {
            this.actorSpot = spotWithAngles;
            return this;
        }

        Shot screen(Supplier<Screen> screen, Class<?> type) {
            this.screen = screen;
            this.screenClass = type;
            return this;
        }

        @Override
        public boolean run(Minecraft mc, int age) {
            switch (phase) {
                case 0 -> {
                    current = this;
                    total = (int) Math.round(seconds * FPS);
                    String all = keys.isEmpty() ? "" : keys.get(0).pos();
                    tower = all.contains("{f") || (actorSpot != null && actorSpot.contains("{f"));
                    String in = tower ? "execute in amemaru:tower run " : "execute in minecraft:overworld run ";
                    if (dayTime >= 0) {
                        command(mc, "time set " + dayTime);
                    }
                    command(mc, "weather clear");
                    if (actorSpot != null) {
                        command(mc, "gamemode adventure @p");
                        command(mc, "effect clear @p");
                        command(mc, "effect give @p minecraft:resistance infinite 4 true");
                        command(mc, in + "tp @p " + resolve(actorSpot));
                    } else {
                        command(mc, "gamemode spectator @p");
                        command(mc, "effect give @p minecraft:invisibility infinite 0 true");
                        String spot = anchor != null ? anchor : keys.get(0).pos();
                        command(mc, in + "tp @p " + resolve(spot));
                    }
                    pos = new Vec3[keys.size()];
                    look = new Vec3[keys.size()];
                    for (int i = 0; i < keys.size(); i++) {
                        pos[i] = vec(resolve(keys.get(i).pos()));
                        look[i] = vec(resolve(keys.get(i).look()));
                    }
                    phase = 1;
                    AmemaruMod.LOGGER.info("[amemaru][trailer] shot {}: preparing ({} s, {} frames)", name, seconds, total);
                    return false;
                }
                case 1 -> {
                    // 移った世界と区画が届くのを待つ
                    if (age < 40 || mc.player == null || mc.level == null) {
                        return false;
                    }
                    boolean inTower = mc.level.dimension().location().toString().equals("amemaru:tower");
                    if (inTower != tower && age < 20 * 30) {
                        return false;
                    }
                    if (screen == null) {
                        camera = EntityType.MARKER.create(mc.level);
                        if (camera != null) {
                            place(0.0);
                            mc.setCameraEntity(camera);
                        }
                    } else {
                        desiredScreen = screen;
                        desiredClass = screenClass;
                        mc.setCameraEntity(mc.player);
                        mc.setScreen(screen.get());
                    }
                    phase = 2;
                    return false;
                }
                case 2 -> {
                    if (camera != null) {
                        place(0.0);
                        if (anchor == null && actorSpot == null && mc.player != null) {
                            mc.player.setPos(camera.getX(), camera.getY(), camera.getZ());
                        }
                    }
                    if (actorSpot != null && age % 40 == 0) {
                        // 人を見せるカット：待っている間も倒れないように
                        command(mc, "amemaru admin debug vitals @a 100 100");
                    }
                    stable = settled(mc) ? stable + 1 : 0;
                    int least = actorSpot != null ? 40 : 100;
                    boolean gui = screen != null && age >= 60;
                    if ((stable >= 20 && age >= least) || gui || age > 20 * 120) {
                        if (stable < 20 && !gui) {
                            AmemaruMod.LOGGER.warn("[amemaru][trailer] shot {}: chunks did not settle ({})", name,
                                    mc.levelRenderer.getChunkStatistics());
                        }
                        // 撮る直前のコマンド（ボスを決まった所に戻す・敵を出す、など）。届くのを少し待ってから撮る
                        if (actorSpot != null) {
                            command(mc, (tower ? "execute in amemaru:tower run " : "") + "tp @p " + resolve(actorSpot));
                        }
                        for (String c : before) {
                            command(mc, resolve(c));
                        }
                        phase = 3;
                        stable = age;
                    }
                    return false;
                }
                case 3 -> {
                    if (!recording && age - stable >= 10) {
                        start(mc);
                    }
                    return false;
                }
                default -> {
                    return phase == 5;
                }
            }
        }

        private void start(Minecraft mc) {
            frame = 0;
            holds = 0;
            nextTimed = 0;
            nextAction = 0;
            phase = 4;
            Path out = mc.gameDirectory.toPath().resolve("videos").resolve(name + ".mp4");
            RenderTarget target = mc.getMainRenderTarget();
            encoder = Encoder.open(out, target.width, target.height, rolled);
            mc.options.gamma().set(gamma);
            recordStart = Util.getMillis();
            Clock.begin(mc);
            recording = true;
            AmemaruMod.LOGGER.info("[amemaru][trailer] shot {}: recording {}x{}", name, target.width, target.height);
        }

        /** 描く前：このコマの時刻のカメラを置き、その時刻までのコマンドとクライアントの動きをする。 */
        void beforeFrame(Minecraft mc) {
            double t = frame / (double) FPS;
            while (nextTimed < timed.size() && timed.get(nextTimed).at() <= t + 1.0E-6) {
                command(mc, resolve(timed.get(nextTimed).command()));
                nextTimed++;
            }
            while (nextAction < actions.size() && actions.get(nextAction).at() <= t + 1.0E-6) {
                try {
                    actions.get(nextAction).action().accept(mc);
                } catch (RuntimeException e) {
                    AmemaruMod.LOGGER.warn("[amemaru][trailer] shot {}: action at {} s failed", name, actions.get(nextAction).at(), e);
                }
                nextAction++;
            }
            if (actorSpot != null && frame > 0 && frame % 30 == 0 && holdsThisFrame == 0) {
                // 主人公が倒れないように（1秒ごと）
                command(mc, "amemaru admin debug vitals @a 100 100");
            }
            if (camera != null) {
                place(t / seconds);
                if (anchor == null && actorSpot == null && mc.player != null) {
                    mc.player.setPos(camera.getX(), camera.getY(), camera.getZ());
                }
            }
        }

        /** 描いた後：描けていれば撮って、次のコマの時刻へ進める。描けていなければ、時計を止めたまま描き直す。 */
        void afterFrame(Minecraft mc) {
            boolean ok = settled(mc);
            if (!ok && holdsThisFrame >= 20 && statsClean(mc)) {
                // 形の作り直しは済んでいて、人のまわりの遠くの区画だけが届いていない：それ以上は待たない
                ok = true;
            }
            long section = camera == null ? 0 : BlockPos.asLong(Mth.floor(camera.getX()) >> 4, Mth.floor(camera.getY()) >> 4,
                    Mth.floor(camera.getZ()) >> 4);
            if (ok && section != lastSection && frame > 0 && holdsThisFrame == 0) {
                // カメラが区画をまたいだ：見える区画の並べ直しを1コマ待つ
                ok = false;
            }
            lastSection = section;
            if (!ok && holdsThisFrame < 300) {
                holds++;
                holdsThisFrame++;
                Clock.hold(frame);
                return;
            }
            if (holdsThisFrame >= 300) {
                AmemaruMod.LOGGER.warn("[amemaru][trailer] shot {} frame {}: captured without settling ({})", name, frame,
                        mc.levelRenderer.getChunkStatistics());
            }
            holdsThisFrame = 0;
            if (encoder != null) {
                encoder.capture(mc.getMainRenderTarget());
            }
            frame++;
            if (frame % 30 == 0) {
                double spent = (Util.getMillis() - recordStart) / 1000.0;
                AmemaruMod.LOGGER.info(String.format(Locale.ROOT, "[amemaru][trailer] shot %s: %d/%d frames, %d holds, %.1f s (%.2f s a frame)",
                        name, frame, total, holds, spent, spent / frame));
            }
            if (frame >= total) {
                stop(mc);
                return;
            }
            Clock.waitForServer();
            Clock.advanceTo(frame);
        }

        void stop(Minecraft mc) {
            recording = false;
            Clock.end();
            if (encoder != null) {
                encoder.close();
                encoder = null;
            }
            if (mc.player != null) {
                mc.setCameraEntity(mc.player);
            }
            mc.options.gamma().set(0.5);
            for (String c : after) {
                command(mc, resolve(c));
            }
            desiredScreen = HoldScreen::new;
            desiredClass = HoldScreen.class;
            current = null;
            phase = 5;
            double spent = (Util.getMillis() - recordStart) / 1000.0;
            AmemaruMod.LOGGER.info(String.format(Locale.ROOT, "[amemaru][trailer] shot %s: done, %d frames, %d holds, %.1f s", name, frame, holds,
                    spent));
        }

        /** 通り道の u（0〜1）の所にカメラを置く（はじめと終わりは少しゆるやかに）。 */
        void place(double u) {
            if (camera == null || pos.length == 0) {
                return;
            }
            double e = Mth.clamp(u, 0.0, 1.0);
            e = 0.5 * e + 0.5 * e * e * (3.0 - 2.0 * e);
            Vec3 p = spline(pos, e);
            Vec3 l = spline(look, e);
            Vec3 d = l.subtract(p);
            float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
            float pitch = (float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
            camera.setPos(p.x, p.y, p.z);
            camera.xo = p.x;
            camera.yo = p.y;
            camera.zo = p.z;
            camera.xOld = p.x;
            camera.yOld = p.y;
            camera.zOld = p.z;
            camera.setYRot(yaw);
            camera.setXRot(pitch);
            camera.yRotO = yaw;
            camera.xRotO = pitch;
        }
    }

    /** 主人公を、いちばん近い敵（ボスなど）の胸のほうへ向ける（サーバーにも向きを送る）。 */
    private static void faceFoe(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        LivingEntity best = null;
        double bestDistance = 40.0 * 40.0;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof Mob mob && mob.isAlive()) {
                double d = mob.distanceToSqr(player);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = mob;
                }
            }
        }
        if (best == null) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 to = best.position().add(0.0, best.getBbHeight() * 0.4, 0.0).subtract(eye);
        float yaw = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.setYHeadRot(yaw);
        player.yHeadRotO = yaw;
        player.setYBodyRot(yaw);
        player.yBodyRotO = yaw;
        player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, player.onGround()));
    }

    /** Catmull-Rom の曲線（点を等しい間で通る）。 */
    private static Vec3 spline(Vec3[] points, double u) {
        if (points.length == 1) {
            return points[0];
        }
        double f = u * (points.length - 1);
        int i = Mth.clamp((int) Math.floor(f), 0, points.length - 2);
        double t = f - i;
        Vec3 p0 = points[Math.max(i - 1, 0)];
        Vec3 p1 = points[i];
        Vec3 p2 = points[i + 1];
        Vec3 p3 = points[Math.min(i + 2, points.length - 1)];
        double t2 = t * t;
        double t3 = t2 * t;
        return new Vec3(cr(p0.x, p1.x, p2.x, p3.x, t, t2, t3), cr(p0.y, p1.y, p2.y, p3.y, t, t2, t3),
                cr(p0.z, p1.z, p2.z, p3.z, t, t2, t3));
    }

    private static double cr(double a, double b, double c, double d, double t, double t2, double t3) {
        return 0.5 * (2.0 * b + (-a + c) * t + (2.0 * a - 5.0 * b + 4.0 * c - d) * t2 + (-a + 3.0 * b - 3.0 * c + d) * t3);
    }

    /** 形を作る仕事と、送る仕事が残っていないか。 */
    private static boolean statsClean(Minecraft mc) {
        Matcher m = STATS.matcher(mc.levelRenderer.getChunkStatistics());
        return m.find() && Integer.parseInt(m.group(1)) == 0 && Integer.parseInt(m.group(2)) == 0;
    }

    /** 見えている区画がすべて描けているか（形を作る仕事と、送る仕事が残っていない。人のまわりの区画が届いている）。 */
    private static boolean settled(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            return false;
        }
        Matcher m = STATS.matcher(mc.levelRenderer.getChunkStatistics());
        if (!m.find() || Integer.parseInt(m.group(1)) != 0 || Integer.parseInt(m.group(2)) != 0) {
            return false;
        }
        int radius = Math.min(mc.options.getEffectiveRenderDistance() - 2, 12);
        int cx = mc.player.blockPosition().getX() >> 4;
        int cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius && !mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    // ================================================================ 時計（クライアントとサーバーをそろえて進める）

    private static final class Clock {
        static volatile boolean lockstep;
        static volatile long clientTicks;
        static volatile long serverTicks;
        @Nullable
        static Object timer;
        @Nullable
        static Field partialField;
        @Nullable
        static Field lastMsField;
        @Nullable
        static Field msPerTickField;
        static boolean ready;

        private Clock() {
        }

        static boolean init(Minecraft mc) {
            if (ready) {
                return true;
            }
            try {
                for (Field f : Minecraft.class.getDeclaredFields()) {
                    if (f.getType() == net.minecraft.client.Timer.class && !Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        timer = f.get(mc);
                    }
                }
                if (timer == null) {
                    return false;
                }
                List<Field> floats = new ArrayList<>();
                for (Field f : timer.getClass().getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) {
                        continue;
                    }
                    f.setAccessible(true);
                    if (f.getType() == long.class) {
                        lastMsField = f;
                    } else if (f.getType() == float.class) {
                        if (Modifier.isFinal(f.getModifiers())) {
                            msPerTickField = f;
                        } else {
                            floats.add(f);
                        }
                    }
                }
                for (Field f : floats) {
                    float old = f.getFloat(timer);
                    f.setFloat(timer, 0.375F);
                    boolean hit = mc.getFrameTime() == 0.375F;
                    f.setFloat(timer, old);
                    if (hit) {
                        partialField = f;
                    }
                }
                ready = partialField != null && lastMsField != null && msPerTickField != null;
                AmemaruMod.LOGGER.info("[amemaru][trailer] clock {}", ready ? "ready" : "not found");
            } catch (ReflectiveOperationException | RuntimeException e) {
                AmemaruMod.LOGGER.error("[amemaru][trailer] clock", e);
            }
            return ready;
        }

        /** 撮りはじめ：ゲームの時計を止め、ここからは1コマずつ進める。 */
        static void begin(Minecraft mc) {
            if (!init(mc)) {
                return;
            }
            clientTicks = 0;
            serverTicks = 0;
            try {
                msPerTickField.setFloat(timer, 1.0E9F);
                partialField.setFloat(timer, 0.0F);
            } catch (IllegalAccessException e) {
                AmemaruMod.LOGGER.error("[amemaru][trailer] clock begin", e);
                return;
            }
            lockstep = true;
        }

        /** 次のコマ（frame 番目）の時刻まで進める（その間の tick は、次の描く前に走る）。 */
        static void advanceTo(int frame) {
            set(frame * 20.0 / FPS - clientTicks);
        }

        /** 今のコマの時刻のまま、もう一度描く。 */
        static void hold(int frame) {
            set(frame * 20.0 / FPS - clientTicks);
        }

        private static void set(double partial) {
            if (!ready || !lockstep) {
                return;
            }
            try {
                partialField.setFloat(timer, (float) Math.max(0.0, partial));
            } catch (IllegalAccessException e) {
                AmemaruMod.LOGGER.error("[amemaru][trailer] clock set", e);
            }
        }

        /** サーバーが、クライアントの tick に追いつくまで待つ（そのコマに、サーバーの動きが届くように）。 */
        static void waitForServer() {
            long deadline = Util.getMillis() + 5_000L;
            while (lockstep && serverTicks < clientTicks && Util.getMillis() < deadline) {
                LockSupport.parkNanos(500_000L);
            }
        }

        static void end() {
            if (!lockstep) {
                return;
            }
            lockstep = false;
            try {
                msPerTickField.setFloat(timer, 50.0F);
                lastMsField.setLong(timer, Util.getMillis());
                partialField.setFloat(timer, 0.0F);
            } catch (IllegalAccessException e) {
                AmemaruMod.LOGGER.error("[amemaru][trailer] clock end", e);
            }
        }
    }

    // ================================================================ 絵を ffmpeg へ

    private static final class Encoder {
        private static final byte[] END = new byte[0];
        final Process process;
        final BlockingQueue<byte[]> queue = new ArrayBlockingQueue<>(4);
        final Thread writer;
        final int width;
        final int height;
        final ByteBuffer buffer;
        final Path out;

        private Encoder(Process process, Path out, int width, int height) {
            this.process = process;
            this.out = out;
            this.width = width;
            this.height = height;
            this.buffer = MemoryUtil.memAlloc(width * height * 3);
            OutputStream stream = process.getOutputStream();
            this.writer = new Thread(() -> {
                try (OutputStream s = stream) {
                    while (true) {
                        byte[] frame = queue.take();
                        if (frame == END) {
                            break;
                        }
                        s.write(frame);
                    }
                } catch (IOException | InterruptedException e) {
                    AmemaruMod.LOGGER.error("[amemaru][trailer] writing to ffmpeg", e);
                }
            }, "amemaru-trailer-writer");
            this.writer.setDaemon(true);
            this.writer.start();
        }

        @Nullable
        static Encoder open(Path out, int width, int height, boolean rolled) {
            try {
                Files.createDirectories(out.getParent());
                List<String> cmd = new ArrayList<>(List.of("ffmpeg", "-hide_banner", "-loglevel", "warning", "-y",
                        "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", width + "x" + height, "-r", String.valueOf(FPS), "-i", "-",
                        // 色は BT.709 で書き、そう書いておく（書かないと、編集ソフトによって色が少しずれる）
                        "-vf", (rolled ? "vflip,transpose=1" : "vflip") + ",scale=out_color_matrix=bt709:out_range=tv",
                        "-c:v", "libx264", "-preset", "medium", "-crf", "17", "-maxrate", "24M", "-bufsize", "48M", "-pix_fmt", "yuv420p",
                        "-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709",
                        "-x264-params", "colorprim=bt709:transfer=bt709:colormatrix=bt709", "-movflags", "+faststart",
                        out.toString()));
                Process process = new ProcessBuilder(cmd).redirectErrorStream(true)
                        .redirectOutput(out.resolveSibling(out.getFileName() + ".log").toFile()).start();
                return new Encoder(process, out, width, height);
            } catch (IOException e) {
                AmemaruMod.LOGGER.error("[amemaru][trailer] could not start ffmpeg", e);
                return null;
            }
        }

        /** 描き終えた絵（主の描き先の色）を読み、書く人に渡す。 */
        void capture(RenderTarget target) {
            if (target.width != width || target.height != height) {
                AmemaruMod.LOGGER.warn("[amemaru][trailer] frame size changed to {}x{}", target.width, target.height);
                return;
            }
            RenderSystem.bindTexture(target.getColorTextureId());
            GlStateManager._pixelStore(GL11.GL_PACK_ALIGNMENT, 1);
            buffer.clear();
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, buffer);
            RenderSystem.bindTexture(0);
            byte[] frame = new byte[width * height * 3];
            buffer.get(0, frame);
            try {
                queue.put(frame);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        void close() {
            try {
                queue.put(END);
                writer.join(60_000L);
                boolean exited = process.waitFor(5, TimeUnit.MINUTES);
                AmemaruMod.LOGGER.info("[amemaru][trailer] wrote {} ({} bytes, ffmpeg {})", out.getFileName(),
                        Files.exists(out) ? Files.size(out) : -1, exited ? process.exitValue() : "still running");
            } catch (InterruptedException | IOException e) {
                AmemaruMod.LOGGER.error("[amemaru][trailer] closing ffmpeg", e);
            } finally {
                MemoryUtil.memFree(buffer);
            }
        }
    }

    // ================================================================ 小物

    /** 何も描かない、ゲームを止めない画面（開いている間、自動テストは始まらない）。 */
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

    /** {at:x,y,z}（街の真ん中から）と {fN:x,y,z}（塔の N 階の (0, 0, 0) から）を、世界の座標にする。 */
    private static String resolve(String template) {
        Matcher m = Pattern.compile("\\{(at|f[0-9]+):(-?[0-9.]+),(-?[0-9.]+),(-?[0-9.]+)\\}").matcher(template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            BlockPos base = TOWN;
            if (!"at".equals(m.group(1))) {
                int number = Integer.parseInt(m.group(1).substring(1));
                FloorDef floor = FloorDefs.byNumber(number);
                base = floor != null ? floor.origin() : new BlockPos(number * 4096 - 192, 60, -192);
            }
            m.appendReplacement(sb, String.format(Locale.ROOT, "%.2f %.2f %.2f", base.getX() + Double.parseDouble(m.group(2)),
                    base.getY() + Double.parseDouble(m.group(3)), base.getZ() + Double.parseDouble(m.group(4))));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static Vec3 vec(String xyz) {
        String[] p = xyz.trim().split("\\s+");
        return new Vec3(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]));
    }

    private static void command(Minecraft mc, String command) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }
}
