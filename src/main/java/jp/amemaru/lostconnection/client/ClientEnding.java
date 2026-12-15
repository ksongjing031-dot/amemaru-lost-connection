package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.fx.FxDraw;
import jp.amemaru.lostconnection.client.fx.FxTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * エンディングの光（12月7日。その19の3。Phase 0-A 17章「カメラが塔の頂からコネリア、さらに遠くの村々へ光が広がるのを映す【確定】」
 * 「大結晶の前に『見慣れたようで見慣れない光』の扉が現れる【確定】。光の色は、いつもの夜に見ていた画面の明かりのような色【提案】」）。
 * 大きな光はクライアントで描く（サーバーは、場面の手順と扉の場所だけを送る。0-A 17章の負荷対策）。
 *
 * <ul>
 *   <li>光の柱（{@code sky_pillar}）：再起動のとき、地上の人が北の空に見る（塔の方角）</li>
 *   <li>広がる光（{@code light_wave}）：北の空から大結晶へ光が降り、大結晶から金色の輪が街を越えて、地平線の村々まで広がる</li>
 *   <li>光の扉（{@code door}。場面では下から立ち上がる。そのあとは決戦の札の {@code doorX} から、ずっと）：幅3・高さ5。青みのある白い光
 *       （夜の画面の明かり）。ふちが明るく、横に細い筋がゆっくり上へ流れる。足もとが淡く光り、光の粒がのぼる</li>
 *   <li>帰還の白（{@code white}・{@code return} の知らせ）：光に包まれてコネリアへ帰る間、画面を白くしておく（場面が始まると、場面の白に
 *       替わる）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientEnding {
    /** 扉の光（夜の画面の明かりのような、青みのある白）と、ふち。 */
    public static final int DOOR_RGB = 0xCFE0FF;
    public static final int DOOR_EDGE_RGB = 0xF2F7FF;
    public static final float DOOR_WIDTH = 3.0F;
    public static final float DOOR_HEIGHT = 5.0F;
    /** 広がる光の輪の色（再起動の金）と、いちばん遠く（地平線の村々）。 */
    public static final int WAVE_RGB = 0xFFE3A8;
    public static final float WAVE_MAX = 720.0F;

    @Nullable
    private static Vec3 pillar;
    private static long pillarAt;
    private static long pillarMs;
    @Nullable
    private static Vec3 wave;
    private static long waveAt;
    private static long waveMs;
    @Nullable
    private static Vec3 sceneDoor;
    private static long doorAt;
    private static long whiteUntil;

    private ClientEnding() {
    }

    /** 場面の手順 {@code amemaru:fx}（{@code ScenePlayer}）。 */
    public static void fx(String name, @Nullable Vec3 pos, float yaw, int ticks) {
        long now = System.currentTimeMillis();
        switch (name) {
            case "sky_pillar" -> {
                pillar = pos;
                pillarAt = now;
                pillarMs = ticks * 50L;
            }
            case "light_wave" -> {
                wave = pos;
                waveAt = now;
                waveMs = ticks * 50L;
            }
            case "door" -> {
                sceneDoor = pos;
                doorAt = now;
            }
            // 再起動の場面の終わり：場面が終わっても、コネリアの場面が始まるまで白いまま
            case "white" -> whiteUntil = now + 9000L;
            default -> {
                // 知らない光は描かない
            }
        }
    }

    /** 帰還の知らせ（決戦の札の {@code return}）：しばらく画面を白く。 */
    public static void onReturn() {
        whiteUntil = System.currentTimeMillis() + 9000L;
    }

    /** ログアウトのとき。 */
    public static void clear() {
        pillar = null;
        wave = null;
        sceneDoor = null;
        whiteUntil = 0L;
    }

    /** 扉の足もとの真ん中（場面の扉か、決戦の札の扉）。 */
    @Nullable
    private static Vec3 door() {
        Vec3 placed = ClientFinale.door();
        return placed != null ? placed : sceneDoor;
    }

    // ================================================================ 描く（FxWorld から）

    public static void render(FxDraw draw, ClientLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        long now = System.currentTimeMillis();
        float time = (level.getGameTime() + draw.partialTick()) / 20.0F;
        if (pillar != null) {
            float t = (now - pillarAt) / (float) Math.max(1L, pillarMs);
            if (t >= 1.0F) {
                pillar = null;
            } else {
                renderPillar(draw, pillar, t, time);
            }
        }
        if (wave != null) {
            float t = (now - waveAt) / (float) Math.max(1L, waveMs);
            if (t >= 1.0F) {
                wave = null;
            } else {
                renderWave(draw, wave, t, time);
            }
        }
        Vec3 d = door();
        if (d != null && draw.cameraPos().distanceToSqr(d) < 160.0 * 160.0) {
            float grow = ClientFinale.door() != null && sceneDoor == null ? 1.0F : Mth.clamp((now - doorAt) / 3000.0F, 0.0F, 1.0F);
            renderDoor(draw, d, grow, time);
        }
    }

    /** 北の空の光の柱（塔の方角。下から光が満ちて、消えていく）。 */
    private static void renderPillar(FxDraw draw, Vec3 base, float t, float time) {
        float in = Mth.clamp(t / 0.25F, 0.0F, 1.0F);
        float out = Mth.clamp((1.0F - t) / 0.3F, 0.0F, 1.0F);
        float a = in * out;
        Vec3 top = base.add(0.0, 40.0 + 260.0 * in, 0.0);
        draw.beam(draw.glow(FxTextures.BEAM), base, top, 6.0F, 0.0F, 1.0F, 0xFFF0C8, 0.85F * a);
        draw.beam(draw.glow(FxTextures.BEAM), base, top, 16.0F, 0.0F, 1.0F, 0xFFD890, 0.35F * a);
        VertexConsumer glow = draw.glow(FxTextures.GLOW);
        draw.billboard(glow, top, 40.0F + 6.0F * Mth.sin(time * 2.0F), 0.0F, 0xFFF4D8, 0.7F * a);
        // 12の環の光（柱の上で、ゆっくり回る）
        for (int k = 0; k < 12; k++) {
            float r = 26.0F + k * 3.0F;
            draw.arc(draw.glow(FxTextures.GLOW), top, r, 0.8F, time * (6.0F + k) + k * 30.0F, 20.0F + k * 11.0F, 0.0F, 360.0F, 48,
                    0xFFC868, 0.55F * a, 0.35F * a);
        }
    }

    /** 北の空から大結晶へ光が降り、大結晶から金色の輪が地平線まで広がる。 */
    private static void renderWave(FxDraw draw, Vec3 center, float t, float time) {
        // はじめの2割：北の空（塔の方角）から、大結晶の頂へ光が降りる
        float fall = Mth.clamp(t / 0.2F, 0.0F, 1.0F);
        float fallFade = Mth.clamp((0.45F - t) / 0.25F, 0.0F, 1.0F);
        Vec3 sky = center.add(0.0, 220.0, -320.0);
        Vec3 top = center.add(0.0, 31.0, 0.0);
        if (fallFade > 0.0F) {
            Vec3 tip = sky.lerp(top, fall);
            draw.beam(draw.glow(FxTextures.BEAM), sky, tip, 5.0F, 0.0F, 1.0F, 0xFFF3D0, 0.9F * fallFade);
            draw.billboard(draw.glow(FxTextures.GLOW), tip, 18.0F, 0.0F, 0xFFF8E0, 0.8F * fallFade);
        }
        // 大結晶がひときわ光る
        float flash = Mth.clamp((t - 0.15F) / 0.1F, 0.0F, 1.0F) * Mth.clamp((0.6F - t) / 0.3F, 0.0F, 1.0F);
        if (flash > 0.0F) {
            draw.billboard(draw.glow(FxTextures.GLOW), top.add(0.0, -8.0, 0.0), 48.0F, 0.0F, 0xFFF0C8, 0.75F * flash);
        }
        // 金色の輪（2つ。少しずらして）が、街を越えて地平線まで広がる
        for (int i = 0; i < 2; i++) {
            float local = Mth.clamp((t - 0.18F - i * 0.1F) / (0.82F - i * 0.1F), 0.0F, 1.0F);
            if (local <= 0.0F || local >= 1.0F) {
                continue;
            }
            float eased = 1.0F - (1.0F - local) * (1.0F - local);
            float radius = 4.0F + (WAVE_MAX - 4.0F) * eased;
            float height = 2.5F + 10.0F * (1.0F - local);
            float alpha = (1.0F - local) * (i == 0 ? 0.85F : 0.5F);
            int segments = radius < 60.0F ? 48 : 128;
            if (DistantView.available() && radius > 110.0F) {
                // 12月15日：城壁の外は、丘や山の上に沿って広がる（地面に埋もれない）
                draw.ringWallDraped(draw.glow(FxTextures.WALL), center.add(0.0, 0.6, 0.0), radius, height, segments, time * 0.05F,
                        Math.max(8.0F, radius / 6.0F), WAVE_RGB, alpha, 0.0F, DistantView::groundY);
                draw.ringWallDraped(draw.glow(FxTextures.WALL), center.add(0.0, 0.6, 0.0), radius * 0.985F, height * 2.2F, segments,
                        -time * 0.04F, Math.max(8.0F, radius / 6.0F), 0xFFF6E0, alpha * 0.35F, 0.0F, DistantView::groundY);
                continue;
            }
            draw.ringWall(draw.glow(FxTextures.WALL), center.add(0.0, 0.6, 0.0), radius, height, segments, time * 0.05F,
                    Math.max(8.0F, radius / 6.0F), WAVE_RGB, alpha, 0.0F);
            draw.ringWall(draw.glow(FxTextures.WALL), center.add(0.0, 0.6, 0.0), radius * 0.985F, height * 2.2F, segments, -time * 0.04F,
                    Math.max(8.0F, radius / 6.0F), 0xFFF6E0, alpha * 0.35F, 0.0F);
        }
    }

    /** 光の扉（南を向く。{@code grow} は立ち上がりの割合）。 */
    private static void renderDoor(FxDraw draw, Vec3 base, float grow, float time) {
        if (grow <= 0.0F) {
            return;
        }
        float h = DOOR_HEIGHT * (grow * grow * (3.0F - 2.0F * grow));
        float hw = DOOR_WIDTH / 2.0F;
        float breathe = 0.82F + 0.06F * Mth.sin(time * 1.3F) + 0.03F * Mth.sin(time * 7.1F);
        Vec3 bl = base.add(-hw, 0.0, 0.0);
        Vec3 br = base.add(hw, 0.0, 0.0);
        Vec3 tl = bl.add(0.0, h, 0.0);
        Vec3 tr = br.add(0.0, h, 0.0);
        VertexConsumer glow = draw.glow(FxTextures.GLOW);
        // 光の面（両面）と、奥行きのある芯
        draw.quad(glow, bl, tl, tr, br, 0.0F, 0.0F, 1.0F, 1.0F, DOOR_RGB, 0.85F * breathe);
        draw.quad(glow, br, tr, tl, bl, 0.0F, 0.0F, 1.0F, 1.0F, DOOR_RGB, 0.85F * breathe);
        Vec3 off = new Vec3(0.0, 0.0, 0.04);
        draw.quad(glow, bl.add(0.4, 0.3, 0.0).add(off), tl.add(0.4, -0.3, 0.0).add(off), tr.add(-0.4, -0.3, 0.0).add(off),
                br.add(-0.4, 0.3, 0.0).add(off), 0.0F, 0.0F, 1.0F, 1.0F, 0xEEF4FF, 0.55F * breathe);
        // 横の細い筋（画面の明かりのように、ゆっくり上へ流れる）
        VertexConsumer lines = draw.glow(FxTextures.BEAM);
        for (int i = 0; i < 9; i++) {
            float y = (float) (((i / 9.0) + time * 0.04) % 1.0) * h;
            draw.beam(lines, bl.add(0.15, y, 0.05), br.add(-0.15, y, 0.05), 0.05F, 0.0F, 1.0F, 0xFFFFFF, 0.18F * breathe);
        }
        // ふち
        VertexConsumer edge = draw.glow(FxTextures.BEAM);
        draw.beam(edge, bl, tl, 0.18F, 0.0F, 1.0F, DOOR_EDGE_RGB, 0.9F);
        draw.beam(edge, br, tr, 0.18F, 0.0F, 1.0F, DOOR_EDGE_RGB, 0.9F);
        draw.beam(edge, tl, tr, 0.18F, 0.0F, 1.0F, DOOR_EDGE_RGB, 0.9F * grow);
        draw.beam(edge, bl, br, 0.12F, 0.0F, 1.0F, DOOR_EDGE_RGB, 0.6F);
        // 足もとの淡い光
        draw.ground(draw.glow(FxTextures.GLOW), base.add(0.0, 0.03, 0.8), 2.6F, 0.0F, 0xBFD4FF, 0.4F * grow);
    }

    // ================================================================ 光の粒・帰還の白

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused() || level.dimension() != Level.OVERWORLD || level.getGameTime() % 4 != 0) {
            return;
        }
        Vec3 d = door();
        if (d == null || minecraft.gameRenderer.getMainCamera().getPosition().distanceToSqr(d) > 48.0 * 48.0) {
            return;
        }
        double x = d.x + (level.random.nextDouble() - 0.5) * DOOR_WIDTH;
        double y = d.y + level.random.nextDouble() * DOOR_HEIGHT * 0.9;
        jp.amemaru.lostconnection.client.fx.FxBudget.add(level, ParticleTypes.END_ROD, x, y, d.z + 0.1, 0.0, 0.012, 0.0);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        long now = System.currentTimeMillis();
        if (whiteUntil <= 0L || now >= whiteUntil || ScenePlayer.isPlaying()) {
            if (ScenePlayer.isPlaying()) {
                whiteUntil = 0L;
            }
            return;
        }
        float left = (whiteUntil - now) / 1500.0F;
        float alpha = Mth.clamp(left, 0.0F, 1.0F);
        GuiGraphics graphics = event.getGuiGraphics();
        int a = (int) (alpha * 255.0F) << 24;
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), a | 0xFFFFFF);
    }
}
