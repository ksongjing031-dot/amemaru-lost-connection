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
import jp.amemaru.lostconnection.tower.FloorBuild;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.Util;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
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
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 12月19日：トレーラーの映像素材を、GitHub Actions のゲームの中で撮る（{@code -Damemaru.ci.trailer=<撮る部分>} のときだけ動く。
 * 遊ぶときは何もしない）。
 *
 * <p>CI の機械には画面の部品がない（ソフトで描く）ので、1コマを描くのに1秒ほどかかる。ふつうに録ると、ゲームの時間が先へ進んで
 * 速回しになる。そこで、撮っている間はゲームの時計を止めて、1コマごとに 1/30 秒ずつだけ進める（クライアントの tick とサーバーの tick を
 * そろえて進める）。カメラは、見えない印（{@link EntityType#MARKER}）をカメラにして、決めた通り道をなめらかに動かす。描けた絵は
 * ffmpeg に渡して MP4 にする（{@code run/videos/<名前>.mp4}。HUD は出さない）。</p>
 *
 * <ul>
 *   <li>区画がまだ描けていないコマ（遠くの区画が届く前・形を作り直している途中）は撮らず、時計を止めたまま描き直す（穴のあいた絵を撮らない）</li>
 *   <li>縦長（{@code portrait} の部分）は、窓を 1080×1920 にする。窓がその大きさにならないときは、カメラを横に倒して撮り、ffmpeg で起こす</li>
 *   <li>撮り終えたら、何も描かない画面を閉じる（そのあと mc-runtime-test がクライアントでの自動テストを始める）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class CiTrailer {
    private static final String PART = System.getProperty("amemaru.ci.trailer", "").trim();
    /** トレーラーの素材を撮るか。 */
    public static final boolean ENABLED = !PART.isEmpty();
    private static final boolean PORTRAIT = PART.contains("portrait");
    private static final int FPS = 30;
    private static final int WIDTH = PORTRAIT ? 1080 : 1920;
    private static final int HEIGHT = PORTRAIT ? 1920 : 1080;
    /** 街を建てる所（ワールドの出る所から離す。あとで動くクライアントでの自動テストの場所と重ならないように）。y は平らな地面の高さ。 */
    private static final BlockPos TOWN = new BlockPos(1024, 64, 0);
    private static final Pattern STATS = Pattern.compile("pC: *(\\d+), pU: *(\\d+)");

    private static final List<Step> STEPS = new ArrayList<>();
    private static int stepIndex = -1;
    private static int stepAge;
    private static boolean done;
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
        if (done || mc.player == null || mc.level == null) {
            return;
        }
        // 何も描かない画面（またはカットの画面）を開いたままにする。mc-runtime-test は毎 tick のはじめに画面を閉じるので、毎 tick 開き直す。
        // 画面が閉じたままの tick があると、自動テストが撮影の途中で始まる
        if (mc.screen == null || mc.screen.getClass() != desiredClass) {
            mc.setScreen(desiredScreen.get());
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
        command(mc, "gamemode creative @p");
        command(mc, "effect clear @p");
        command(mc, "execute in minecraft:overworld run tp @p 0.5 65 0.5");
        mc.options.hideGui = false;
        mc.setScreen(null);
        AmemaruMod.LOGGER.info("[amemaru][trailer] part {} finished in {} s", PART, (Util.getMillis() - startedAt) / 1000L);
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

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (ENABLED && rolled && Shot.current != null && Shot.current.recording) {
            event.setRoll(90.0F);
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

    /** 撮る部分ごとの段取り。 */
    private static void script(String part, List<Step> steps) {
        steps.add(setup());
        switch (part) {
            case "pilot" -> {
                town(steps);
                steps.add(Shot.of("01_dawn_sky", 7).time(23400).anchor("{at:0,70,0}")
                        .key("{at:152,172,148}", "{at:0,0,-10}")
                        .key("{at:124,122,121}", "{at:0,4,-12}")
                        .key("{at:96,74,94}", "{at:0,8,-16}"));
                steps.add(Shot.of("03_crystal", 6).time(1000).anchor("{at:0,40,0}")
                        .key("{at:0.5,2.6,15.5}", "{at:0.5,9,0}")
                        .key("{at:0.5,3.6,12.5}", "{at:0.5,15,0}")
                        .key("{at:0.5,4.8,9.5}", "{at:0.5,24,0}"));
                floor(steps, 1);
                steps.add(Shot.of("05_f01_grassland", 6).time(1500)
                        .key("{f1:187.5,27,259.5}", "{f1:176.5,17,219.5}")
                        .key("{f1:184.5,25,251.5}", "{f1:175.5,16,212.5}")
                        .key("{f1:181.5,23,243.5}", "{f1:173.5,15,205.5}"));
                knight(steps);
                bossArena(steps, 1, "{f1:192.5,15,68.5} 180 4");
                steps.add(Shot.of("20_boss_veldhorn", 6).time(1500).actor("{f1:192.5,15,65.5} 180 0")
                        .before("execute in amemaru:tower run tp @e[type=amemaru:veldhorn,limit=1] {f1:192.5,15,51.5} 0 0")
                        .key("{f1:205.5,19.5,61.5}", "{f1:192.5,16.5,58.5}")
                        .key("{f1:204.5,18.6,59.5}", "{f1:192.5,16.6,57.5}")
                        .key("{f1:203.5,17.8,57.5}", "{f1:192.5,16.8,56.5}")
                        .at(0.0, "amemaru admin debug vitals @a 100 100")
                        .at(0.25, "amemaru admin boss skill 1 charge")
                        .at(3.0, "amemaru admin debug vitals @a 100 100")
                        .at(3.4, "amemaru admin boss skill 1 stomp"));
                steps.add(Shot.of("14_ui_status", 4).time(6000).actor("{at:0.5,1,12.5} 180 -5").screen(StatusScreen::new, StatusScreen.class));
            }
            case "pilot_portrait" -> {
                town(steps);
                steps.add(Shot.of("v01_crystal", 5).time(1000).anchor("{at:0,40,0}")
                        .key("{at:0.5,2.2,11.5}", "{at:0.5,10,0}")
                        .key("{at:0.5,5.5,8.5}", "{at:0.5,30,0}"));
            }
            default -> AmemaruMod.LOGGER.warn("[amemaru][trailer] unknown part {}", part);
        }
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
                ClientConfig.SCREEN_SHAKE.set(false);
                ClientConfig.SHOW_DAMAGE_NUMBERS.set(false);
                command(mc, "gamerule sendCommandFeedback false");
                command(mc, "gamerule doWeatherCycle false");
                command(mc, "gamerule doDaylightCycle true");
                command(mc, "weather clear");
                command(mc, "gamemode spectator @p");
                command(mc, "effect give @p minecraft:invisibility infinite 0 true");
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
        steps.add(teleport(String.format(Locale.ROOT, "tp @p %d 180 %d", TOWN.getX(), TOWN.getZ()), 100));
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

    /** 主人公の見た目：ナイト・レベル45・霜銀の装備。 */
    private static void knight(List<Step> steps) {
        steps.add(commands(20,
                "amemaru admin job set @a amemaru:knight",
                "amemaru admin level set @a 45",
                "item replace entity @p armor.head with amemaru:frost_silver_knight_helm",
                "item replace entity @p armor.chest with amemaru:frost_silver_knight_cuirass",
                "item replace entity @p armor.legs with amemaru:frost_silver_knight_greaves",
                "item replace entity @p armor.feet with amemaru:frost_silver_knight_sabatons",
                "item replace entity @p weapon.mainhand with amemaru:frost_silver_sword",
                "item replace entity @p weapon.offhand with amemaru:frost_silver_shield"));
    }

    /** ボスの広間に入って戦いを始める（はじまりの演出が終わるまで待つ）。 */
    private static void bossArena(List<Step> steps, int number, String spot) {
        steps.add(commands(20,
                "amemaru admin boss share safe",
                "amemaru admin boss party manual",
                "gamemode adventure @p",
                "effect clear @p",
                "effect give @p minecraft:resistance infinite 4 true",
                "amemaru admin debug vitals @a 100 100",
                "amemaru admin pillars complete " + number + " @p"));
        steps.add(teleport("execute in amemaru:tower run tp @p " + spot, 220));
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
        final List<String> before = new ArrayList<>();
        int dayTime = -1;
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
            return this;
        }

        Shot before(String command) {
            before.add(command);
            return this;
        }

        Shot time(int dayTime) {
            this.dayTime = dayTime;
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
                    if ((stable >= 20 && age >= least) || age > 20 * 120) {
                        if (stable < 20) {
                            AmemaruMod.LOGGER.warn("[amemaru][trailer] shot {}: chunks did not settle ({})", name,
                                    mc.levelRenderer.getChunkStatistics());
                        }
                        // 撮る直前のコマンド（ボスを決まった所に戻す、など）。届くのを少し待ってから撮る
                        for (String c : before) {
                            command(mc, resolve(c));
                        }
                        phase = before.isEmpty() ? 2 : 3;
                        if (before.isEmpty()) {
                            start(mc);
                        } else {
                            stable = age;
                        }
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
            phase = 4;
            Path out = mc.gameDirectory.toPath().resolve("videos").resolve(name + ".mp4");
            RenderTarget target = mc.getMainRenderTarget();
            encoder = Encoder.open(out, target.width, target.height, rolled);
            recordStart = Util.getMillis();
            Clock.begin(mc);
            recording = true;
            AmemaruMod.LOGGER.info("[amemaru][trailer] shot {}: recording {}x{}", name, target.width, target.height);
        }

        /** 描く前：このコマの時刻のカメラを置き、その時刻までのコマンドを打つ。 */
        void beforeFrame(Minecraft mc) {
            double t = frame / (double) FPS;
            while (nextTimed < timed.size() && timed.get(nextTimed).at() <= t + 1.0E-6) {
                command(mc, resolve(timed.get(nextTimed).command()));
                nextTimed++;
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
                        "-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709", "-movflags", "+faststart",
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
