package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ClientConfig;
import jp.amemaru.lostconnection.network.s2c.CityInfoS2C;
import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;

/**
 * 12月15日：城壁の外の遠くの景色。サーバーが送ってこない（読み込まれていない）区画の所に、城壁の外の形（{@link OutskirtsShape}）を、
 * 低い解像度の地形（8ブロックごと。遠くは16ブロックごと）として描く。
 *
 * <p>サーバーの描画距離（view-distance 10 なら大結晶から160ブロックほど）より遠くは、ふつうは何も届かず、空の色に抜けて見える。
 * エンディングで空から街を見おろし、南の地平線へ向くカメラ（12月15日のご要望「今は街しかなくて寂しい」）でも、森と山が霧の中へ
 * 続いて見えるようにする。ブロックで建てた城壁の外（{@link OutskirtsShape#REAL_RADIUS} まで）と同じ形なので、読み込まれると、
 * そのまま本物の地形に替わる。霧は地形と同じ（バニラの地形の描き方を使う）。</p>
 *
 * <ul>
 *   <li>描くのは、オーバーワールドで、街の城壁の外を建てたとき（{@link CityInfoS2C}）だけ</li>
 *   <li>描く所：地形が描かれない区画（Embeddium はまわり3×3、バニラは上下左右がそろわない区画）と、ブロックで建てる所より外
 *   （平らな地面の上にかぶせる）</li>
 *   <li>影の描き方を変える（シェーダーパック）を使っているとき・水の中・設定の {@code world.distantView} が off のときは描かない</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class DistantView {
    /** 細かい格子（8ブロック）で描く範囲（大結晶の区画から、区画の数）。 */
    private static final int NEAR_CHUNKS = 20;
    /** 粗い格子（16ブロック）で描く範囲。 */
    private static final int FAR_CHUNKS = 44;
    private static final int NEAR_POINTS = (2 * NEAR_CHUNKS + 1) * 2 + 1;
    private static final int FAR_POINTS = (2 * FAR_CHUNKS + 1) + 1;
    /** 森の木の高さ（遠くの景色では、森をこの高さの面にする）。 */
    private static final float CANOPY = 7.0F;
    /** つなぎ目の下へ垂らす幕の深さ。 */
    private static final float SKIRT = 10.0F;
    private static final ResourceLocation WHITE = AmemaruMod.id("block/distant_white");

    @Nullable
    private static CityInfoS2C info;
    /** 計り終えた格子（別のスレッドで計る）。 */
    @Nullable
    private static volatile Grid grid;
    @Nullable
    private static CompletableFuture<Grid> pending;
    @Nullable
    private static VertexBuffer buffer;
    private static boolean dirty = true;
    private static int rebuildWait;
    private static int vertices;
    /** 頂点を詰める入れ物（ひとつを使い回す。作るたびに新しくすると、ゲームの外のメモリが返らない）。 */
    @Nullable
    private static BufferBuilder builder;
    /** 前に作ったときのカメラの区画と、霧の果て（そこより遠い升は描かない。地形と同じく、霧の外は空が見える）。 */
    private static long builtCameraChunk = Long.MIN_VALUE;
    private static float builtFogEnd = -1.0F;
    private static int shaderCheck;
    private static boolean shaderPack;

    private DistantView() {
    }

    /** 計った格子：点ごとの高さ（世界の座標。街の中は代わりの面の高さ）と色。 */
    private static final class Grid {
        final int originX;
        final int originY;
        final int originZ;
        final int nearX0;
        final int nearZ0;
        final int farX0;
        final int farZ0;
        final float[] nearH = new float[NEAR_POINTS * NEAR_POINTS];
        final int[] nearC = new int[NEAR_POINTS * NEAR_POINTS];
        final float[] farH = new float[FAR_POINTS * FAR_POINTS];
        final int[] farC = new int[FAR_POINTS * FAR_POINTS];
        /** 光の輪を沿わせる高さ（街の中は NaN。代わりの面の高さには沿わせない）。 */
        final float[] nearDrape = new float[NEAR_POINTS * NEAR_POINTS];
        final float[] farDrape = new float[FAR_POINTS * FAR_POINTS];

        Grid(int x, int y, int z) {
            originX = x;
            originY = y;
            originZ = z;
            nearX0 = ((x >> 4) - NEAR_CHUNKS) << 4;
            nearZ0 = ((z >> 4) - NEAR_CHUNKS) << 4;
            farX0 = ((x >> 4) - FAR_CHUNKS) << 4;
            farZ0 = ((z >> 4) - FAR_CHUNKS) << 4;
        }
    }

    // ================================================================ 街の様子が届いた・抜けた

    public static void onCityInfo(CityInfoS2C message) {
        CityInfoS2C before = info;
        info = message;
        boolean same = before != null && before.built() == message.built() && before.x() == message.x() && before.y() == message.y()
                && before.z() == message.z() && before.outskirts() == message.outskirts();
        if (!same) {
            grid = null;
            pending = null;
            dirty = true;
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        info = null;
        grid = null;
        pending = null;
        dirty = true;
        if (buffer != null) {
            buffer.close();
            buffer = null;
        }
        vertices = 0;
    }

    /**
     * 12月22日：街の真ん中（中央広場の真ん中。大結晶の場所の道の高さ）。街を建てていない・まだ届いていないなら null
     * （ギルドの街の地図の画面の「いまいる所」に使う。{@code client.screen.TownMapScreen}）。
     */
    @Nullable
    public static net.minecraft.core.BlockPos cityOrigin() {
        CityInfoS2C i = info;
        return i != null && i.built() ? new net.minecraft.core.BlockPos(i.x(), i.y(), i.z()) : null;
    }

    /** 城壁の外の形を描ける（街の城壁の外を建てた、オーバーワールド）。 */
    public static boolean available() {
        CityInfoS2C i = info;
        Minecraft minecraft = Minecraft.getInstance();
        return i != null && i.built() && i.outskirts() > 0 && minecraft.level != null && minecraft.level.dimension() == Level.OVERWORLD;
    }

    /**
     * 城壁の外の地面の高さ（世界の座標。エンディングの光の輪を、丘や山の上に沿わせる）。わからなければ NaN。
     */
    public static double groundY(double worldX, double worldZ) {
        Grid g = grid;
        if (g == null || !available()) {
            return Double.NaN;
        }
        double gx = (worldX - g.nearX0) / 8.0;
        double gz = (worldZ - g.nearZ0) / 8.0;
        if (gx >= 0.0 && gz >= 0.0 && gx < NEAR_POINTS - 1 && gz < NEAR_POINTS - 1) {
            return bilinear(g.nearDrape, NEAR_POINTS, gx, gz, g.originY);
        }
        gx = (worldX - g.farX0) / 16.0;
        gz = (worldZ - g.farZ0) / 16.0;
        if (gx >= 0.0 && gz >= 0.0 && gx < FAR_POINTS - 1 && gz < FAR_POINTS - 1) {
            return bilinear(g.farDrape, FAR_POINTS, gx, gz, g.originY);
        }
        return Double.NaN;
    }

    private static double bilinear(float[] h, int n, double gx, double gz, int townY) {
        int i = (int) Math.floor(gx);
        int j = (int) Math.floor(gz);
        double tx = gx - i;
        double tz = gz - j;
        double a = ground(h[i * n + j], townY);
        double b = ground(h[(i + 1) * n + j], townY);
        double c = ground(h[i * n + j + 1], townY);
        double d = ground(h[(i + 1) * n + j + 1], townY);
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    private static double ground(float h, int townY) {
        return Float.isNaN(h) ? townY + 1.0 : h;
    }

    // ================================================================ 計る（別のスレッド）

    private static Grid compute(CityInfoS2C i) {
        Grid g = new Grid(i.x(), i.y(), i.z());
        OutskirtsShape.Sample s = new OutskirtsShape.Sample();
        float[] ground = new float[NEAR_POINTS * NEAR_POINTS];
        for (int a = 0; a < NEAR_POINTS; a++) {
            for (int b = 0; b < NEAR_POINTS; b++) {
                point(g, s, g.nearX0 + a * 8, g.nearZ0 + b * 8, g.nearH, g.nearC, a * NEAR_POINTS + b, ground);
            }
        }
        shade(g.nearH, g.nearC, ground, NEAR_POINTS, 8.0F);
        drape(g, g.nearX0, g.nearZ0, 8, NEAR_POINTS, g.nearH, g.nearDrape);
        float[] farGround = new float[FAR_POINTS * FAR_POINTS];
        for (int a = 0; a < FAR_POINTS; a++) {
            for (int b = 0; b < FAR_POINTS; b++) {
                point(g, s, g.farX0 + a * 16, g.farZ0 + b * 16, g.farH, g.farC, a * FAR_POINTS + b, farGround);
            }
        }
        shade(g.farH, g.farC, farGround, FAR_POINTS, 16.0F);
        drape(g, g.farX0, g.farZ0, 16, FAR_POINTS, g.farH, g.farDrape);
        return g;
    }

    /** 光の輪を沿わせる高さ：街の中（守る所）は NaN（街の高さとして扱う）、外は描く面の高さ。 */
    private static void drape(Grid g, int x0, int z0, int step, int n, float[] heights, float[] out) {
        for (int a = 0; a < n; a++) {
            for (int b = 0; b < n; b++) {
                double lx = x0 + a * step - g.originX;
                double lz = z0 + b * step - g.originZ;
                out[a * n + b] = OutskirtsShape.isProtected(lx, lz) ? Float.NaN : heights[a * n + b];
            }
        }
    }

    /** 1つの点：高さ（森は木の上）と、地面の色。 */
    private static void point(Grid g, OutskirtsShape.Sample s, int wx, int wz, float[] heights, int[] colors, int index, float[] ground) {
        double lx = wx - g.originX;
        double lz = wz - g.originZ;
        OutskirtsShape.sample(lx, lz, s);
        if (s.guarded) {
            // 街（建てたブロックの所）の代わりの面。街の区画が読み込まれていないときだけ見える（描画距離の大きい人が、
            // サーバーの描画距離より街から離れたとき、街の所が空の穴にならないように）。屋根の色のまだらと、高い灰色の城壁
            double r = Math.sqrt(lx * lx + lz * lz);
            float th;
            int tc;
            if (r < OutskirtsShape.WALL_OUT - 10.0) {
                int k = OutskirtsShape.hash(wx >> 3, wz >> 3, 0x70A) & 7;
                tc = k < 3 ? rgb(128, 64, 50) : k < 5 ? rgb(92, 62, 44) : k < 7 ? rgb(150, 146, 136) : rgb(84, 112, 66);
                th = k < 5 ? 9.0F : 2.0F;
            } else if (r < OutskirtsShape.WALL_OUT + 4.0) {
                tc = rgb(150, 150, 146);
                th = 13.0F;
            } else {
                tc = rgb(128, 132, 108);
                th = 1.0F;
            }
            heights[index] = g.originY + th;
            ground[index] = g.originY + th;
            colors[index] = tc;
            return;
        }
        float h = (float) (s.lake() ? OutskirtsShape.LAKE_LEVEL + 0.85 : s.height + 1.0);
        ground[index] = g.originY + h;
        int color;
        double forest = OutskirtsShape.smoothstep(0.18, 0.55, s.forest);
        double n = OutskirtsShape.noise(lx / 11.0 + 7.0, lz / 11.0 - 3.0);
        switch (s.kind) {
            case OutskirtsShape.WATER -> color = rgb(42, 78, 150);
            case OutskirtsShape.ROAD -> color = rgb(132, 108, 64);
            // 岸は草とまぜる（8ブロックの升では、砂の色がかたまって見えるため）
            case OutskirtsShape.SAND -> color = rgb(140, 146, 100);
            case OutskirtsShape.SNOW -> color = rgb(232, 238, 242);
            case OutskirtsShape.WASTE -> color = mix(rgb(112, 92, 68), rgb(96, 104, 70), 0.5 + 0.5 * n);
            case OutskirtsShape.VILLAGE -> {
                // 屋根の色のかたまり（ところどころ家の高さ）
                int k = OutskirtsShape.hash(wx >> 3, wz >> 3, 0x51D) & 7;
                color = k < 3 ? rgb(128, 64, 50) : k < 5 ? rgb(92, 62, 44) : k < 6 ? rgb(176, 168, 150) : rgb(84, 112, 66);
                if (k < 6) {
                    h += 4.0F;
                }
            }
            case OutskirtsShape.FIELD, OutskirtsShape.PAD -> color = rgb(100, 104, 66);
            default -> color = s.grass > 0.5 ? rgb(98, 124, 70) : rgb(84, 112, 66);
        }
        if (forest > 0.0 && s.kind != OutskirtsShape.WATER && s.kind != OutskirtsShape.ROAD && s.kind != OutskirtsShape.VILLAGE) {
            // 森は木の上の面。色は葉（濃い緑。トウヒの多い高い所は青み）
            h += (float) (CANOPY * forest);
            int leaves = s.height > 30.0 ? rgb(46, 70, 46) : rgb(54, 82, 38);
            color = mix(color, leaves, forest);
        }
        color = scale(color, 0.92 + 0.08 * n);
        heights[index] = g.originY + h;
        colors[index] = color;
    }

    /** 傾きで岩肌の色にし、面の向きで明るさを変える。 */
    private static void shade(float[] h, int[] c, float[] ground, int n, float step) {
        int[] out = new int[c.length];
        for (int a = 0; a < n; a++) {
            for (int b = 0; b < n; b++) {
                int i = a * n + b;
                if (Float.isNaN(h[i])) {
                    continue;
                }
                float hx0 = val(ground, n, a - 1, b, ground[i]);
                float hx1 = val(ground, n, a + 1, b, ground[i]);
                float hz0 = val(ground, n, a, b - 1, ground[i]);
                float hz1 = val(ground, n, a, b + 1, ground[i]);
                float dx = (hx1 - hx0) / (2.0F * step);
                float dz = (hz1 - hz0) / (2.0F * step);
                float slope = Math.max(Math.abs(dx), Math.abs(dz));
                int color = c[i];
                if (slope > 0.9F && ground[i] - h[i] > -0.5F) {
                    // 岩肌（森でない急な所）
                    color = mix(color, rgb(112, 112, 112), Math.min(1.0, (slope - 0.9) * 2.0));
                }
                // 面の向き：上向きほど明るく、北と東を向く面は少し暗い（太陽は南西寄り）
                float len = (float) Math.sqrt(dx * dx + dz * dz + 1.0F);
                float ny = 1.0F / len;
                float light = 0.58F + 0.42F * ny + 0.08F * (-dx + dz) / len;
                out[i] = scale(color, Math.max(0.45, Math.min(1.05, light)));
            }
        }
        System.arraycopy(out, 0, c, 0, c.length);
    }

    private static float val(float[] h, int n, int a, int b, float fallback) {
        if (a < 0 || b < 0 || a >= n || b >= n) {
            return fallback;
        }
        float v = h[a * n + b];
        return Float.isNaN(v) ? fallback : v;
    }

    // ================================================================ 毎 tick：計るのを始める・作り直しの合図

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!available()) {
            return;
        }
        if (grid == null && pending == null) {
            CityInfoS2C i = info;
            pending = CompletableFuture.supplyAsync(() -> compute(i), Util.backgroundExecutor());
        }
        if (pending != null && pending.isDone()) {
            try {
                grid = pending.join();
                dirty = true;
            } catch (RuntimeException e) {
                AmemaruMod.LOGGER.error("[amemaru] could not compute the distant view", e);
            }
            pending = null;
        }
        if (rebuildWait > 0) {
            rebuildWait--;
        }
        if (++shaderCheck >= 40) {
            shaderCheck = 0;
            shaderPack = shaderPackInUse();
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel().isClientSide()) {
            dirty = true;
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            dirty = true;
        }
    }

    // ================================================================ 描く

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        // 空のすぐあと（地形より先）に描く。地形の描き方を替える Mod（Embeddium）でも、この段は必ず通る
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        if (!available() || !ClientConfig.distantView() || shaderPack) {
            return;
        }
        Grid g = grid;
        Minecraft minecraft = Minecraft.getInstance();
        Camera camera = event.getCamera();
        if (g == null || minecraft.level == null || camera.getFluidInCamera() != FogType.NONE) {
            return;
        }
        Vec3 at = camera.getPosition();
        long cameraChunk = net.minecraft.world.level.ChunkPos.asLong((int) Math.floor(at.x) >> 4, (int) Math.floor(at.z) >> 4);
        float fogEnd = minecraft.gameRenderer.getRenderDistance();
        if (cameraChunk != builtCameraChunk || fogEnd != builtFogEnd) {
            dirty = true;
        }
        if (dirty && rebuildWait <= 0) {
            rebuild(minecraft.level, g, at.x, at.z, fogEnd);
            builtCameraChunk = cameraChunk;
            builtFogEnd = fogEnd;
            dirty = false;
            rebuildWait = 10;
        }
        if (buffer == null || vertices == 0) {
            return;
        }
        Vec3 cam = camera.getPosition();
        // 霧を地形と同じにする（空のあいだは空の霧になっている。このあと地形を描く前に、Minecraft が同じ霧にし直す）
        float renderDistance = minecraft.gameRenderer.getRenderDistance();
        boolean foggy = minecraft.level.effects().isFoggyAt((int) Math.floor(cam.x), (int) Math.floor(cam.z))
                || minecraft.gui.getBossOverlay().shouldCreateWorldFog();
        net.minecraft.client.renderer.FogRenderer.setupFog(camera, net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN,
                Math.max(renderDistance, 32.0F), foggy, event.getPartialTick());
        RenderType type = RenderType.solid();
        type.setupRenderState();
        RenderSystem.disableCull();
        ShaderInstance shader = RenderSystem.getShader();
        if (shader != null) {
            if (shader.CHUNK_OFFSET != null) {
                shader.CHUNK_OFFSET.set((float) (g.farX0 - cam.x), (float) (0.0 - cam.y), (float) (g.farZ0 - cam.z));
            }
            buffer.bind();
            buffer.drawWithShader(event.getPoseStack().last().pose(), event.getProjectionMatrix(), shader);
            VertexBuffer.unbind();
            if (shader.CHUNK_OFFSET != null) {
                shader.CHUNK_OFFSET.set(0.0F, 0.0F, 0.0F);
            }
        }
        RenderSystem.enableCull();
        type.clearRenderState();
    }

    /** Embeddium（Sodium のなかま）を使っているか（はじめて聞かれたときに調べる）。 */
    @Nullable
    private static Boolean sodiumLike;

    private static boolean sodiumLike() {
        Boolean known = sodiumLike;
        if (known == null) {
            net.minecraftforge.fml.ModList mods = net.minecraftforge.fml.ModList.get();
            known = mods != null && (mods.isLoaded("embeddium") || mods.isLoaded("rubidium") || mods.isLoaded("sodium"));
            sodiumLike = known;
        }
        return known;
    }

    /**
     * 区画の地形が描かれるか。Embeddium は、その区画とまわり8つがそろうと描く。バニラは、その区画と上下左右の4つがそろうと描く
     * （12月15日：バニラでも3×3で見ていたので、届いた所の端の斜めの区画で、本物の地形とこの面が重なって見えた）。
     * 描画距離より外の区画は、カメラから霧の果てより遠いので、描かれていなくても見えない。
     */
    private static boolean rendered(ClientLevel level, int cx, int cz) {
        boolean all = sodiumLike();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!all && dx != 0 && dz != 0) {
                    continue;
                }
                if (!level.getChunkSource().hasChunk(cx + dx, cz + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 作り直す（描く升を決めて、頂点を詰める）。 */
    private static void rebuild(ClientLevel level, Grid g, double camX, double camZ, float fogEnd) {
        // 霧の果て（地形の霧と同じ、横の距離）より遠い升は描かない（霧の色の影が、空の上に浮いて見えないように）
        double reach = fogEnd + 16.0;
        double reach2 = reach * reach;
        int ocx = g.originX >> 4;
        int ocz = g.originZ >> 4;
        // 区画ごとの「地形が描かれる」
        int span = 2 * FAR_CHUNKS + 1;
        boolean[] real = new boolean[span * span];
        for (int a = 0; a < span; a++) {
            for (int b = 0; b < span; b++) {
                int cx = ocx - FAR_CHUNKS + a;
                int cz = ocz - FAR_CHUNKS + b;
                real[a * span + b] = rendered(level, cx, cz);
            }
        }
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS).getSprite(WHITE);
        float u = (sprite.getU0() + sprite.getU1()) * 0.5F;
        float v = (sprite.getV0() + sprite.getV1()) * 0.5F;
        if (builder == null) {
            builder = new BufferBuilder(512 * 1024);
        }
        BufferBuilder b = builder;
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        Emit emit = new Emit(b, g.farX0, g.farZ0, u, v);
        // 細かい格子（8ブロック）
        int nearCells = NEAR_POINTS - 1;
        for (int a = 0; a < nearCells; a++) {
            for (int c = 0; c < nearCells; c++) {
                int cx = (g.nearX0 >> 4) + (a >> 1);
                int cz = (g.nearZ0 >> 4) + (c >> 1);
                if (!drawNear(g, real, span, ocx, ocz, a, c, cx, cz)) {
                    continue;
                }
                int x0 = g.nearX0 + a * 8;
                int z0 = g.nearZ0 + c * 8;
                if (distance2(camX, camZ, x0, z0, 8) > reach2) {
                    continue;
                }
                float h00 = g.nearH[a * NEAR_POINTS + c];
                float h01 = g.nearH[a * NEAR_POINTS + c + 1];
                float h11 = g.nearH[(a + 1) * NEAR_POINTS + c + 1];
                float h10 = g.nearH[(a + 1) * NEAR_POINTS + c];
                if (Float.isNaN(h00) || Float.isNaN(h01) || Float.isNaN(h11) || Float.isNaN(h10)) {
                    continue;
                }
                int c00 = g.nearC[a * NEAR_POINTS + c];
                int c01 = g.nearC[a * NEAR_POINTS + c + 1];
                int c11 = g.nearC[(a + 1) * NEAR_POINTS + c + 1];
                int c10 = g.nearC[(a + 1) * NEAR_POINTS + c];
                emit.quad(x0, z0, 8, h00, h01, h11, h10, c00, c01, c11, c10);
                // つなぎ目の幕（となりが描かれない升なら）
                boolean west = a == 0 || !drawNear(g, real, span, ocx, ocz, a - 1, c, (g.nearX0 >> 4) + ((a - 1) >> 1), cz);
                boolean east = a == nearCells - 1 || !drawNear(g, real, span, ocx, ocz, a + 1, c, (g.nearX0 >> 4) + ((a + 1) >> 1), cz);
                boolean north = c == 0 || !drawNear(g, real, span, ocx, ocz, a, c - 1, cx, (g.nearZ0 >> 4) + ((c - 1) >> 1));
                boolean south = c == nearCells - 1 || !drawNear(g, real, span, ocx, ocz, a, c + 1, cx, (g.nearZ0 >> 4) + ((c + 1) >> 1));
                emit.skirts(x0, z0, 8, h00, h01, h11, h10, c00, c01, c11, c10, west, east, north, south);
            }
        }
        // 粗い格子（16ブロック。細かい格子の外）
        int farCells = FAR_POINTS - 1;
        for (int a = 0; a < farCells; a++) {
            for (int c = 0; c < farCells; c++) {
                int cx = ocx - FAR_CHUNKS + a;
                int cz = ocz - FAR_CHUNKS + c;
                if (Math.abs(cx - ocx) <= NEAR_CHUNKS && Math.abs(cz - ocz) <= NEAR_CHUNKS) {
                    continue;
                }
                if (real[a * span + c]) {
                    continue;
                }
                float h00 = g.farH[a * FAR_POINTS + c];
                float h01 = g.farH[a * FAR_POINTS + c + 1];
                float h11 = g.farH[(a + 1) * FAR_POINTS + c + 1];
                float h10 = g.farH[(a + 1) * FAR_POINTS + c];
                if (Float.isNaN(h00) || Float.isNaN(h01) || Float.isNaN(h11) || Float.isNaN(h10)) {
                    continue;
                }
                int c00 = g.farC[a * FAR_POINTS + c];
                int c01 = g.farC[a * FAR_POINTS + c + 1];
                int c11 = g.farC[(a + 1) * FAR_POINTS + c + 1];
                int c10 = g.farC[(a + 1) * FAR_POINTS + c];
                int x0 = g.farX0 + a * 16;
                int z0 = g.farZ0 + c * 16;
                if (distance2(camX, camZ, x0, z0, 16) > reach2) {
                    continue;
                }
                emit.quad(x0, z0, 16, h00, h01, h11, h10, c00, c01, c11, c10);
                boolean nearEdge = Math.abs(cx - ocx) == NEAR_CHUNKS + 1 || Math.abs(cz - ocz) == NEAR_CHUNKS + 1;
                boolean west = nearEdge || a == 0 || real[(a - 1) * span + c];
                boolean east = nearEdge || a == farCells - 1 || real[(a + 1) * span + c];
                boolean north = nearEdge || c == 0 || real[a * span + c - 1];
                boolean south = nearEdge || c == farCells - 1 || real[a * span + c + 1];
                emit.skirts(x0, z0, 16, h00, h01, h11, h10, c00, c01, c11, c10, west, east, north, south);
            }
        }
        BufferBuilder.RenderedBuffer rendered = b.end();
        vertices = emit.count;
        if (buffer == null) {
            buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        }
        buffer.bind();
        buffer.upload(rendered);
        VertexBuffer.unbind();
    }

    /** カメラから升（北西の角 x0・z0、大きさ size）のいちばん近い所までの、横の距離の2乗。 */
    private static double distance2(double camX, double camZ, int x0, int z0, int size) {
        double dx = Math.max(Math.max(x0 - camX, camX - (x0 + size)), 0.0);
        double dz = Math.max(Math.max(z0 - camZ, camZ - (z0 + size)), 0.0);
        return dx * dx + dz * dz;
    }

    /** 細かい格子の升 (a, c) を描くか（地形の描かれない区画か、ブロックで建てた所の外）。 */
    private static boolean drawNear(Grid g, boolean[] real, int span, int ocx, int ocz, int a, int c, int cx, int cz) {
        int ia = cx - (ocx - FAR_CHUNKS);
        int ic = cz - (ocz - FAR_CHUNKS);
        if (ia < 0 || ic < 0 || ia >= span || ic >= span) {
            return true;
        }
        if (!real[ia * span + ic]) {
            return true;
        }
        // 読み込まれて描かれる区画でも、ブロックで建てる所より外（升のいちばん遠い角が外）なら、平らな地面にかぶせて描く
        double x0 = g.nearX0 + a * 8 - g.originX;
        double z0 = g.nearZ0 + c * 8 - g.originZ;
        double fx = Math.max(Math.abs(x0), Math.abs(x0 + 8));
        double fz = Math.max(Math.abs(z0), Math.abs(z0 + 8));
        return Math.sqrt(fx * fx + fz * fz) > OutskirtsShape.REAL_RADIUS;
    }

    /** 頂点を詰める道具（位置は粗い格子の北西の角から）。 */
    private static final class Emit {
        final BufferBuilder b;
        final int baseX;
        final int baseZ;
        final float u;
        final float v;
        int count;
        static final int LIGHT = LightTexture.pack(0, 15);

        Emit(BufferBuilder b, int baseX, int baseZ, float u, float v) {
            this.b = b;
            this.baseX = baseX;
            this.baseZ = baseZ;
            this.u = u;
            this.v = v;
        }

        void vertex(float x, float y, float z, int color) {
            b.vertex(x - baseX, y, z - baseZ, ((color >> 16) & 255) / 255.0F, ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F, 1.0F,
                    u, v, 0, LIGHT, 0.0F, 1.0F, 0.0F);
            count++;
        }

        /** 上の面（北西・南西・南東・北東の順。上から見て左回り）。 */
        void quad(int x0, int z0, int size, float h00, float h01, float h11, float h10, int c00, int c01, int c11, int c10) {
            vertex(x0, h00, z0, c00);
            vertex(x0, h01, z0 + size, c01);
            vertex(x0 + size, h11, z0 + size, c11);
            vertex(x0 + size, h10, z0, c10);
        }

        /** つなぎ目の幕（その辺から下へ）。 */
        void skirts(int x0, int z0, int size, float h00, float h01, float h11, float h10, int c00, int c01, int c11, int c10,
                    boolean west, boolean east, boolean north, boolean south) {
            int x1 = x0 + size;
            int z1 = z0 + size;
            if (west) {
                wall(x0, z0, h00, c00, x0, z1, h01, c01);
            }
            if (east) {
                wall(x1, z1, h11, c11, x1, z0, h10, c10);
            }
            if (north) {
                wall(x1, z0, h10, c10, x0, z0, h00, c00);
            }
            if (south) {
                wall(x0, z1, h01, c01, x1, z1, h11, c11);
            }
        }

        void wall(float xa, float za, float ha, int ca, float xb, float zb, float hb, int cb) {
            float bottom = Math.min(ha, hb) - SKIRT;
            int da = scale(ca, 0.7);
            int db = scale(cb, 0.7);
            vertex(xa, ha, za, ca);
            vertex(xa, bottom, za, da);
            vertex(xb, bottom, zb, db);
            vertex(xb, hb, zb, cb);
        }
    }

    // ================================================================ 小さな道具

    /** シェーダーパック（Oculus・Iris）を使っているか。使っていると、地形の描き方が替わるので描かない。 */
    private static boolean shaderPackInUse() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return Boolean.TRUE.equals(api.getMethod("isShaderPackInUse").invoke(instance));
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    private static int rgb(int r, int g, int b) {
        return (r << 16) | (g << 8) | b;
    }

    private static int mix(int a, int b, double t) {
        double s = 1.0 - t;
        int r = (int) (((a >> 16) & 255) * s + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * s + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * s + (b & 255) * t);
        return rgb(r, g, bl);
    }

    private static int scale(int c, double f) {
        int r = (int) Math.min(255, ((c >> 16) & 255) * f);
        int g = (int) Math.min(255, ((c >> 8) & 255) * f);
        int b = (int) Math.min(255, (c & 255) * f);
        return rgb(Math.max(0, r), Math.max(0, g), Math.max(0, b));
    }
}
