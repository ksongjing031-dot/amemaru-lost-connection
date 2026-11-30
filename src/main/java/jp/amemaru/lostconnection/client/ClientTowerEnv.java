package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 塔の階の霧（Phase 8 その1。2階「忘れられた森」は霧が濃い。Phase 0-A 9章）。サーバーが、今いる階の霧を送る
 * （{@link jp.amemaru.lostconnection.network.s2c.TowerS2C} の {@code env}）。ボスの部屋が暗いときは、霧をさらに近くする
 * （{@code dark}。2階のボスは HP30% で森が暗くなる）。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientTowerEnv {
    private static float fogStart = -1;
    private static float fogEnd = -1;
    private static int fogColor = -1;
    private static boolean dark;
    private static float darkRadius = 6.0F;
    /** 11月25日（6階）：空（aurora）と天気（snow）。 */
    private static String sky = "";
    private static String weather = "";
    /** 11月25日（8階）：音のない湖（湖の鐘を鳴らすまで、効果音が消えている）。 */
    private static boolean silent;
    /** 吹雪の強さ（0〜1。凍て鳥の吹雪。しばらくで消える）と、消える時刻（クライアントの tick）。 */
    private static float blizzard;
    private static long blizzardUntil;
    /** 11月25日：街にロストが及んでいる（6日目から。コネリアに白い雪が降る）。 */
    private static boolean townLost;
    /** 11月30日（2階「獣道」）：霧が特に濃い所（世界の座標の箱・霧の始まりと終わり）と、灯を持つと霧の奥が見えるか。 */
    private record Thick(double x0, double y0, double z0, double x1, double y1, double z1, float start, float end) {
    }

    private static final java.util.List<Thick> THICK = new java.util.ArrayList<>();
    private static boolean lanternClears;
    /** 灯を持つと、霧が遠くなる倍率。 */
    public static final float LANTERN_FOG = 1.6F;

    private ClientTowerEnv() {
    }

    public static void handle(String kind, CompoundTag data) {
        switch (kind) {
            case "env" -> {
                // 階が変わった：ボスの部屋の暗さは、その部屋の中だけのもの（11月24日：2階のボスの暗さが3階まで残り、
                // 3階が真っ暗に見えた。暗いままの部屋にいれば、サーバーがもう一度送る）
                dark = false;
                sky = data.getString("sky");
                weather = data.getString("weather");
                silent = data.getBoolean("silent");
                blizzard = 0.0F;
                THICK.clear();
                net.minecraft.nbt.ListTag zones = data.getList("thick", net.minecraft.nbt.Tag.TAG_COMPOUND);
                for (int i = 0; i < zones.size(); i++) {
                    CompoundTag z = zones.getCompound(i);
                    THICK.add(new Thick(z.getDouble("x0"), z.getDouble("y0"), z.getDouble("z0"), z.getDouble("x1"), z.getDouble("y1"),
                            z.getDouble("z1"), z.getFloat("start"), z.getFloat("end")));
                }
                lanternClears = data.getBoolean("lanternClears");
                if (data.contains("fogEnd")) {
                    fogStart = data.getFloat("fogStart");
                    fogEnd = data.getFloat("fogEnd");
                    fogColor = data.contains("fogColor") ? data.getInt("fogColor") : -1;
                } else {
                    fogStart = -1;
                    fogEnd = -1;
                    fogColor = -1;
                }
            }
            case "dark" -> {
                dark = data.getBoolean("on");
                darkRadius = data.contains("radius") ? data.getFloat("radius") : 6.0F;
            }
            case "town" -> townLost = data.getBoolean("lost");
            case "blizzard" -> {
                // 11月25日（6階）：凍て鳥の吹雪（強さ・tick）。近くが見えにくくなり、雪が横に流れる
                Minecraft minecraft = Minecraft.getInstance();
                long now = minecraft.level == null ? 0 : minecraft.level.getGameTime();
                blizzard = Math.max(blizzard(), Math.min(1.0F, data.getFloat("strength")));
                blizzardUntil = Math.max(blizzardUntil, now + data.getInt("ticks"));
            }
            default -> {
            }
        }
    }

    /** 今、霧の決まりがあるか（自動の確かめ用）。 */
    public static boolean active() {
        return fogEnd > 0 || dark;
    }

    public static String sky() {
        return sky;
    }

    /** 今いる階の音が消えているか（8階の湖の鐘を鳴らす前）。 */
    public static boolean silent() {
        return silent;
    }

    public static String weather() {
        return weather;
    }

    /** 街にロストが及んでいるか（コネリアに白い雪）。 */
    public static boolean townLost() {
        return townLost;
    }

    /** 今の吹雪の強さ（0〜1）。 */
    public static float blizzard() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || blizzard <= 0.0F) {
            return 0.0F;
        }
        long left = blizzardUntil - minecraft.level.getGameTime();
        if (left <= 0) {
            blizzard = 0.0F;
            return 0.0F;
        }
        return blizzard * Math.min(1.0F, left / 20.0F);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || (fogEnd <= 0 && !dark)) {
            return;
        }
        float near = fogStart;
        float far = fogEnd;
        // 11月30日（2階）：霧が特に濃い所では、霧が近い（ふちの6ブロックで、なめらかに変わる）
        net.minecraft.world.phys.Vec3 eye = minecraft.player.getEyePosition();
        for (Thick zone : THICK) {
            if (eye.y < zone.y0() || eye.y > zone.y1()) {
                continue;
            }
            double inside = Math.min(Math.min(eye.x - zone.x0(), zone.x1() - eye.x), Math.min(eye.z - zone.z0(), zone.z1() - eye.z));
            if (inside <= 0.0) {
                continue;
            }
            float w = (float) Math.min(1.0, inside / 6.0);
            near = near + (zone.start() - near) * w;
            far = far + (zone.end() - far) * w;
        }
        // 灯（手提げランタン・森番の灯）を手に持つと、霧の奥が見える（道中で、ボスの暗い森の「灯」を先に学ぶ）
        if (lanternClears && holdsLantern(minecraft)) {
            near *= LANTERN_FOG;
            far *= LANTERN_FOG;
        }
        float storm = blizzard();
        if (storm > 0.0F) {
            // 吹雪：見えるのは近くだけ
            far = Math.min(far, Math.max(14.0F, far * (1.0F - storm * 0.85F)));
            near = Math.min(near, 2.0F);
        }
        if (dark) {
            // 暗い：灯りを持つ人のそばでも、見えるのは少しだけ（サーバーが、灯りから遠い人には目くらましもかける）
            near = 0.0F;
            far = darkRadius * 2.5F;
        }
        if (far <= 0) {
            return;
        }
        event.setNearPlaneDistance(Math.min(near, event.getNearPlaneDistance()));
        event.setFarPlaneDistance(Math.min(far, event.getFarPlaneDistance()));
        event.setCanceled(true);
    }

    private static boolean holdsLantern(Minecraft minecraft) {
        return minecraft.player.getMainHandItem().getItem() instanceof jp.amemaru.lostconnection.item.HandLanternItem
                || minecraft.player.getOffhandItem().getItem() instanceof jp.amemaru.lostconnection.item.HandLanternItem;
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (fogEnd <= 0 && !dark) {
            return;
        }
        if (dark) {
            event.setRed(0.04F);
            event.setGreen(0.05F);
            event.setBlue(0.06F);
        } else if (fogColor >= 0) {
            event.setRed(((fogColor >> 16) & 0xFF) / 255.0F);
            event.setGreen(((fogColor >> 8) & 0xFF) / 255.0F);
            event.setBlue((fogColor & 0xFF) / 255.0F);
        }
    }
}
