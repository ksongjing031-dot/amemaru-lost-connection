package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.fx.Fx;
import jp.amemaru.lostconnection.core.config.ClientConfig;
import jp.amemaru.lostconnection.core.registry.ModParticles;
import jp.amemaru.lostconnection.particle.FxParticleOptions;
import jp.amemaru.lostconnection.particle.FxParticleType;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 持っている武器の小さな演出（クライアント。12月9日のご要望「武器の動き方が心臓みたいで気持ち悪い。ただのブロックを周りを動かす
 * だけではつまらないので、スキルを使ったときのようなエフェクトをつけましょう。大きすぎるエフェクトは戦闘の邪魔になるので気を付けて」）
 * 【補完】。
 *
 * <p>11階からの武器のシリーズとユニーク武器（待機の動きがある武器）を持っていると、手もとから刃先にかけて、武器ごとの本物の粒が
 * ときどき出る（鍛鉄は火花・焦鋼は燃えさし・白磁は紋字・露花は花びらと露・天光は羽根・光脈は刃を流れる光など）。振ると、刃先から
 * 同じ粒が少しはじける。粒は小さく（0.04〜0.12ブロック）、数秒に数個。自分が一人称のときは、さらに小さく・少なく出す。
 * 待機の動きの脈打ち（心臓のような大きさの変化）と、粒のかわりのブロックは {@code tools/artgen/calm_idle.py} で止めた。
 * まわりの人の分も出す（32ブロック以内）。設定 {@code weaponAura} で切れる。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class WeaponAura {
    /** 粒の出し方。 */
    enum Pattern {
        /** 刃のどこかから、ゆっくり昇る。 */
        RISE,
        /** 刃のどこかから、落ちる・舞う（羽根・花びら・かけら）。 */
        FALL,
        /** 刃のまわりを、ふわっと漂う。 */
        DRIFT,
        /** 刃先のそばで、その場でまたたく。 */
        TWINKLE,
        /** 手もとから刃先へ、刃に沿って流れる。 */
        FLOW,
        /** 刃先のまわりを、小さく回る。 */
        ORBIT,
        /** 刃先から、火花が小さくはねる。 */
        SPARKS
    }

    /** 粒の一つの層。{@code every}：平均で何 tick に1回出すか。 */
    record Layer(Supplier<FxParticleType> type, int[] colors, float size, int life, int every, Pattern pattern) {
    }

    /** 武器の形（手もとから刃先の長さと向き）。 */
    enum Shape {
        GREATSWORD(1.25, 0.55, 0.85, false),
        SWORD(0.95, 0.55, 0.85, false),
        DAGGERS(0.45, 0.75, 0.6, true),
        FISTS(0.12, 1.0, 0.0, true),
        STAFF(1.15, 0.2, 1.0, false),
        BELL(0.85, 0.2, 1.0, false),
        BOW(0.4, 0.0, 1.0, false),
        TOME(0.18, 0.6, 0.6, false),
        SHEARS(0.55, 0.7, 0.7, false);

        final double length;
        final double forward;
        final double up;
        final boolean bothHands;

        Shape(double length, double forward, double up, boolean bothHands) {
            this.length = length;
            this.forward = forward;
            this.up = up;
            this.bothHands = bothHands;
        }
    }

    record Profile(Layer[] layers) {
    }

    // ---------------------------------------------------------------- 色（0xRRGGBB）

    private static final int[] EMBER = {0xFFA040, 0xFFD080, 0xFF7A2A};
    private static final int[] SCORCH = {0xFF6A2A, 0xFF9A40};
    private static final int[] ASH = {0x3A3434, 0x55504C};
    private static final int[] PORCELAIN = {0xCFE8FF, 0xFFFFFF, 0xA8C8F0};
    private static final int[] HALO = {0xFFE6A0, 0xFFF4D0};
    private static final int[] STARLIGHT = {0xBFD8FF, 0xFFF2C0, 0xFFFFFF};
    private static final int[] SEVER = {0xE8E8F0, 0x2A2A33};
    private static final int[] FEATHER = {0xF4F8FF, 0xDCEBFF};
    private static final int[] SKY = {0x9FD8FF, 0xC8ECFF};
    private static final int[] PETAL = {0xFFB7D0, 0xFFD6E4, 0xFF9AC0};
    private static final int[] DEW = {0xBFEFFF, 0xE6FBFF};
    private static final int[] OATHGOLD = {0xFFD36A, 0xFFE9A8};
    private static final int[] VEIN = {0x7FF0FF, 0xB8FAFF};
    private static final int[] DAWN = {0xFFB27A, 0xFFE0B0, 0xFF9AA0};
    private static final int[] DAWN_STAR = {0xFFF0D0};
    private static final int[] TWO_THREADS = {0xFF6A6A, 0xFFFFFF};
    private static final int[] RAINBOW = {0xFF7A7A, 0xFFC46A, 0xFFF07A, 0x8AF08A, 0x7AC8FF, 0xB08AFF};
    private static final int[] LEAF = {0x9BE070, 0xC8F09A};
    private static final int[] AMBER = {0xFFC440, 0xFFE08A};
    private static final int[] PRAYER = {0xFFE9A8, 0xFFFFFF};
    private static final int[] RINGS = {0xA8D8FF, 0xFFFFFF};
    private static final int[] STEEL = {0xE0E0E0, 0xFFFFFF};
    private static final int[] PATHS = {0xFFD27A, 0x9FE6FF, 0xC9A0FF, 0x8AF0B0};
    private static final int[] SCAR = {0xFF5A5A, 0xFF9A7A};
    private static final int[] GAZE = {0xC8B8FF, 0xFFFFFF};
    private static final int[] SYNC = {0xDDF4FF, 0x9FD8FF};
    private static final int[] GUST = {0xF4FAFF, 0xDCEBFF};

    // ---------------------------------------------------------------- 武器ごとの粒（シリーズは名前の頭、ユニークは名前で）

    private static Layer layer(Supplier<FxParticleType> type, int[] colors, float size, int life, int every, Pattern pattern) {
        return new Layer(type, colors, size, life, every, pattern);
    }

    private static Profile profile(Layer... layers) {
        return new Profile(layers);
    }

    /** シリーズ（11階から）：名前の頭。 */
    private static final Map<String, Profile> SERIES = Map.ofEntries(
            // 11階 鍛鉄：打ったばかりの鉄の火花
            Map.entry("forged_iron", profile(layer(ModParticles.SPARK, EMBER, 0.06F, 12, 16, Pattern.SPARKS))),
            // 12階 焦鋼：昇る燃えさしと、うすい煙
            Map.entry("scorch_steel", profile(layer(ModParticles.SPARK, SCORCH, 0.05F, 16, 12, Pattern.RISE),
                    layer(ModParticles.SMOKE, ASH, 0.12F, 22, 30, Pattern.RISE))),
            // 13階 白磁：記録の紋字が、ゆっくり昇る
            Map.entry("porcelain", profile(layer(ModParticles.RUNE, PORCELAIN, 0.1F, 24, 20, Pattern.RISE))),
            // 14階 光輪：刃先のまわりを回る、小さな光
            Map.entry("halo", profile(layer(ModParticles.GLOW, HALO, 0.05F, 10, 6, Pattern.ORBIT))),
            // 15階 星見：刃先のそばで、またたく星
            Map.entry("stargazer", profile(layer(ModParticles.STAR, STARLIGHT, 0.08F, 14, 16, Pattern.TWINKLE))),
            // 15階 断絶の執行者：白と黒のかけらが、こぼれる
            Map.entry("executor", profile(layer(ModParticles.SHARD, SEVER, 0.06F, 16, 18, Pattern.FALL))),
            // 16階 天光：舞い落ちる羽根と、空色の光
            Map.entry("skyglow", profile(layer(ModParticles.FEATHER, FEATHER, 0.09F, 26, 22, Pattern.FALL),
                    layer(ModParticles.GLOW, SKY, 0.05F, 14, 16, Pattern.DRIFT))),
            // 17階 露花：花びらと露のしずく
            Map.entry("dewbloom", profile(layer(ModParticles.PETAL, PETAL, 0.08F, 26, 16, Pattern.DRIFT),
                    layer(ModParticles.BUBBLE, DEW, 0.05F, 20, 30, Pattern.RISE))),
            // 18階 誓金：昇る金の光
            Map.entry("oathgold", profile(layer(ModParticles.GLOW, OATHGOLD, 0.05F, 16, 10, Pattern.RISE))),
            // 19階 光脈：刃に沿って流れる光（脈打たない）
            Map.entry("lightvein", profile(layer(ModParticles.GLOW, VEIN, 0.045F, 10, 5, Pattern.FLOW))),
            // 20階 暁光：あたたかな光と、ときどき星
            Map.entry("dawnlight", profile(layer(ModParticles.GLOW, DAWN, 0.05F, 16, 10, Pattern.RISE),
                    layer(ModParticles.STAR, DAWN_STAR, 0.07F, 14, 32, Pattern.TWINKLE))),
            // 二綱：赤と白の二本の糸の光が、刃を流れる
            Map.entry("futatsuna", profile(layer(ModParticles.GLOW, TWO_THREADS, 0.045F, 12, 8, Pattern.FLOW))));

    /** ユニーク武器・祈願の武器：名前。 */
    private static final Map<String, Profile> UNIQUE = Map.ofEntries(
            Map.entry("bee_crystal_staff", profile(layer(ModParticles.GLOW, AMBER, 0.05F, 14, 14, Pattern.DRIFT))),
            Map.entry("elder_branch_staff", profile(layer(ModParticles.PETAL, LEAF, 0.07F, 26, 18, Pattern.FALL))),
            Map.entry("prayer_bell_staff", profile(layer(ModParticles.GLOW, PRAYER, 0.05F, 16, 16, Pattern.RISE))),
            Map.entry("concentric_greatsword", profile(layer(ModParticles.GLOW, RINGS, 0.05F, 10, 6, Pattern.ORBIT))),
            Map.entry("core_fire_daggers", profile(layer(ModParticles.SPARK, SCORCH, 0.05F, 12, 10, Pattern.SPARKS))),
            Map.entry("core_hammer_sword", profile(layer(ModParticles.SPARK, EMBER, 0.06F, 12, 12, Pattern.SPARKS))),
            Map.entry("drill_fist", profile(layer(ModParticles.SPARK, STEEL, 0.05F, 10, 12, Pattern.SPARKS))),
            Map.entry("eight_path_tome", profile(layer(ModParticles.RUNE, PATHS, 0.09F, 24, 14, Pattern.RISE))),
            Map.entry("ember_oath_sword", profile(layer(ModParticles.SPARK, EMBER, 0.05F, 16, 10, Pattern.RISE))),
            Map.entry("keeper_shears", profile(layer(ModParticles.SHARD, LEAF, 0.05F, 16, 20, Pattern.FALL))),
            Map.entry("index_ring_tome", profile(layer(ModParticles.RUNE, PORCELAIN, 0.09F, 24, 16, Pattern.ORBIT))),
            Map.entry("oath_scar_fists", profile(layer(ModParticles.GLOW, SCAR, 0.05F, 14, 14, Pattern.DRIFT))),
            Map.entry("observer_gaze", profile(layer(ModParticles.STAR, GAZE, 0.07F, 14, 18, Pattern.TWINKLE))),
            Map.entry("rainbow_ring_oath_sword", profile(layer(ModParticles.STAR, RAINBOW, 0.06F, 12, 8, Pattern.ORBIT))),
            Map.entry("rebloom_daggers", profile(layer(ModParticles.PETAL, PETAL, 0.07F, 24, 12, Pattern.DRIFT))),
            Map.entry("recall_bell", profile(layer(ModParticles.RUNE, PRAYER, 0.08F, 22, 18, Pattern.RISE))),
            Map.entry("severing_shears", profile(layer(ModParticles.SHARD, SEVER, 0.05F, 16, 16, Pattern.FALL))),
            Map.entry("star_tie_bow", profile(layer(ModParticles.STAR, STARLIGHT, 0.07F, 14, 14, Pattern.TWINKLE))),
            Map.entry("sync_bow", profile(layer(ModParticles.GLOW, SYNC, 0.045F, 12, 10, Pattern.FLOW))),
            Map.entry("twin_forge_fists", profile(layer(ModParticles.SPARK, EMBER, 0.05F, 12, 12, Pattern.SPARKS))),
            Map.entry("weathervane_bell", profile(layer(ModParticles.SNOW, GUST, 0.05F, 18, 14, Pattern.DRIFT))));

    /** 名前の後ろ（武器の形）。長いものから見る。 */
    private static final List<Map.Entry<String, Shape>> SHAPES = List.of(
            Map.entry("_greatsword", Shape.GREATSWORD), Map.entry("_bell_staff", Shape.BELL), Map.entry("_staff", Shape.STAFF),
            Map.entry("_daggers", Shape.DAGGERS), Map.entry("_gauntlets", Shape.FISTS), Map.entry("_fists", Shape.FISTS),
            Map.entry("_fist", Shape.FISTS), Map.entry("_sword", Shape.SWORD), Map.entry("_bow", Shape.BOW), Map.entry("_tome", Shape.TOME),
            Map.entry("_shears", Shape.SHEARS), Map.entry("_bell", Shape.BELL), Map.entry("_gaze", Shape.TOME));

    /** 一人称のときの、大きさと出る割合。 */
    private static final float FIRST_PERSON_SIZE = 0.6F;
    private static final int FIRST_PERSON_SLOWER = 2;
    /** 振ったときに、はじける粒の数（一人称は少なく）。 */
    private static final int SWING_BURST = 5;
    private static final int SWING_BURST_FIRST_PERSON = 3;

    private static final Map<Item, Entry> CACHE = new HashMap<>();

    private record Entry(@Nullable Profile profile, Shape shape) {
    }

    private WeaponAura() {
    }

    /** その名前（{@code amemaru:} の後ろ）の武器の粒（なければ null）。自動テストと写真から見る。 */
    @Nullable
    static Profile profileFor(String path) {
        Profile unique = UNIQUE.get(path);
        if (unique != null) {
            return unique;
        }
        String best = null;
        for (String series : SERIES.keySet()) {
            if (path.startsWith(series + "_") && (best == null || series.length() > best.length())) {
                best = series;
            }
        }
        return best == null ? null : SERIES.get(best);
    }

    static Shape shapeFor(String path) {
        for (Map.Entry<String, Shape> e : SHAPES) {
            if (path.endsWith(e.getKey())) {
                return e.getValue();
            }
        }
        return Shape.SWORD;
    }

    private static Entry entry(ItemStack stack) {
        return CACHE.computeIfAbsent(stack.getItem(), item -> {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id == null || !AmemaruMod.MOD_ID.equals(id.getNamespace())) {
                return new Entry(null, Shape.SWORD);
            }
            return new Entry(profileFor(id.getPath()), shapeFor(id.getPath()));
        });
    }

    // ---------------------------------------------------------------- 毎 tick

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        try {
            if (!ClientConfig.WEAPON_AURA.get()) {
                return;
            }
        } catch (IllegalStateException notLoaded) {
            return;
        }
        boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
        for (Player player : level.players()) {
            if (player.distanceToSqr(minecraft.player) > 32 * 32 || player.isInvisible() || player.isSpectator()) {
                continue;
            }
            boolean own = player == minecraft.player && firstPerson;
            boolean swingStarted = player.swinging && player.swingTime == 0;
            emit(minecraft, level, player, player.getMainHandItem(), true, own, swingStarted);
            emit(minecraft, level, player, player.getOffhandItem(), false, own, false);
        }
    }

    private static void emit(Minecraft minecraft, ClientLevel level, Player player, ItemStack stack, boolean mainHand, boolean own,
                             boolean swingStarted) {
        if (stack.isEmpty()) {
            return;
        }
        Entry entry = entry(stack);
        if (entry.profile() == null) {
            return;
        }
        RandomSource random = level.random;
        Shape shape = entry.shape();
        int hands = shape.bothHands ? 2 : 1;
        for (int h = 0; h < hands; h++) {
            boolean main = h == 0 ? mainHand : !mainHand;
            Vec3[] anchor = own ? firstPersonAnchor(minecraft, player, main, shape) : thirdPersonAnchor(player, main, shape);
            for (Layer layer : entry.profile().layers()) {
                int every = Math.max(1, layer.every() * hands * (own ? FIRST_PERSON_SLOWER : 1));
                if (random.nextInt(every) == 0) {
                    spawn(level, random, layer, anchor[0], anchor[1], anchor[2], own ? FIRST_PERSON_SIZE : 1.0F, player.tickCount);
                }
            }
            if (swingStarted && h == 0) {
                burst(level, random, entry.profile().layers()[0], anchor[0], anchor[1], anchor[2], own);
            }
        }
    }

    /**
     * 三人称のときの手もと・刃先・前の向き（体の向きから見当をつける。{@code GearSparkles} と同じ考え）。
     */
    private static Vec3[] thirdPersonAnchor(Player player, boolean mainHand, Shape shape) {
        double yaw = Math.toRadians(player.yBodyRot);
        boolean right = mainHand == (player.getMainArm() == HumanoidArm.RIGHT);
        double side = right ? 1.0 : -1.0;
        Vec3 rightVec = new Vec3(-Math.cos(yaw) * side, 0.0, -Math.sin(yaw) * side);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        Vec3 hand = player.position().add(rightVec.scale(0.36)).add(forward.scale(0.18))
                .add(0.0, player.isCrouching() ? 0.6 : 0.78, 0.0);
        Vec3 dir = forward.scale(shape.forward).add(0.0, shape.up, 0.0);
        dir = dir.lengthSqr() < 1.0E-6 ? forward : dir.normalize();
        Vec3 tip = hand.add(dir.scale(shape.length));
        return new Vec3[]{hand, tip, forward};
    }

    /** 一人称のとき：カメラから見た、画面の右下（左手なら左下）の武器のあたり。 */
    private static Vec3[] firstPersonAnchor(Minecraft minecraft, Player player, boolean mainHand, Shape shape) {
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition();
        Vec3 forward = new Vec3(camera.getLookVector());
        Vec3 up = new Vec3(camera.getUpVector());
        Vec3 rightVec = forward.cross(up).normalize();
        boolean right = mainHand == (player.getMainArm() == HumanoidArm.RIGHT);
        if (!right) {
            rightVec = rightVec.scale(-1.0);
        }
        Vec3 hand = eye.add(forward.scale(0.7)).add(rightVec.scale(0.42)).subtract(up.scale(0.36));
        Vec3 dir = up.scale(Math.max(0.3, shape.up)).add(forward.scale(shape.forward * 0.6)).subtract(rightVec.scale(0.25));
        dir = dir.normalize();
        Vec3 tip = hand.add(dir.scale(shape.length * 0.55));
        return new Vec3[]{hand, tip, forward};
    }

    private static void spawn(ClientLevel level, RandomSource random, Layer layer, Vec3 hand, Vec3 tip, Vec3 forward, float sizeScale,
                              int tick) {
        int color = layer.colors()[random.nextInt(layer.colors().length)];
        float size = layer.size() * sizeScale * (0.8F + random.nextFloat() * 0.4F);
        int life = Math.max(4, (int) (layer.life() * (0.8F + random.nextFloat() * 0.4F)));
        FxParticleOptions options = FxParticleOptions.of(layer.type().get(), color, size, life);
        Vec3 along = hand.lerp(tip, 0.25 + random.nextDouble() * 0.75);
        Vec3 jitter = new Vec3((random.nextDouble() - 0.5) * 0.12, (random.nextDouble() - 0.5) * 0.12, (random.nextDouble() - 0.5) * 0.12);
        switch (layer.pattern()) {
            case RISE -> Fx.add(level, options, along.add(jitter), new Vec3(0.0, 0.012 + random.nextDouble() * 0.01, 0.0));
            case FALL -> Fx.add(level, options, along.add(jitter), new Vec3((random.nextDouble() - 0.5) * 0.01, -0.008, (random.nextDouble() - 0.5) * 0.01));
            case DRIFT -> Fx.add(level, options, along.add(jitter.scale(1.5)),
                    new Vec3((random.nextDouble() - 0.5) * 0.016, (random.nextDouble() - 0.3) * 0.012, (random.nextDouble() - 0.5) * 0.016));
            case TWINKLE -> Fx.add(level, options, tip.add(jitter.scale(1.6)), Vec3.ZERO);
            case FLOW -> {
                Vec3 path = tip.subtract(hand);
                double t = (tick % 10) / 10.0;
                Vec3 at = hand.add(path.scale(t)).add(jitter.scale(0.3));
                Fx.add(level, options, at, path.scale(0.08));
            }
            case ORBIT -> {
                double angle = tick * 0.35 + random.nextDouble() * 0.5;
                Vec3 side = forward.cross(new Vec3(0.0, 1.0, 0.0));
                side = side.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
                double r = 0.16;
                Vec3 at = tip.add(side.scale(Math.cos(angle) * r)).add(0.0, Math.sin(angle) * r * 0.6, 0.0)
                        .add(forward.scale(Math.sin(angle) * r));
                Fx.add(level, options, at, Vec3.ZERO);
            }
            case SPARKS -> {
                Vec3 dir = Fx.randomDirection(random);
                Fx.add(level, options, tip.add(jitter.scale(0.5)), new Vec3(dir.x * 0.05, 0.05 + Math.abs(dir.y) * 0.04, dir.z * 0.05));
            }
        }
    }

    /** 振ったとき：刃先から、前へ少しはじける。 */
    private static void burst(ClientLevel level, RandomSource random, Layer layer, Vec3 hand, Vec3 tip, Vec3 forward, boolean own) {
        int count = own ? SWING_BURST_FIRST_PERSON : SWING_BURST;
        float scale = own ? FIRST_PERSON_SIZE : 1.0F;
        for (int i = 0; i < count; i++) {
            int color = layer.colors()[random.nextInt(layer.colors().length)];
            FxParticleOptions options = FxParticleOptions.of(layer.type().get(), color, layer.size() * scale * (0.9F + random.nextFloat() * 0.5F),
                    Math.max(4, layer.life() / 2 + random.nextInt(4)));
            Vec3 at = hand.lerp(tip, 0.5 + random.nextDouble() * 0.5);
            Vec3 dir = Fx.randomDirection(random).scale(0.04).add(forward.scale(0.06));
            Fx.add(level, options, at, dir);
        }
    }
}
