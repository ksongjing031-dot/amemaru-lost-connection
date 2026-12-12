package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.screen.UiStyle;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 16階「天空の回廊」のクライアント（12月6日。{@code SkyS2C}）【補完】。
 *
 * <ul>
 *   <li>天門の灯の欄：16階にいる間、画面の右上に、灯の橋ごとの名前と、今日架けたか（金の玉）を出す。ひとりの橋の残りの秒も</li>
 *   <li>風の流れ：自分が風の箱の中にいると、押す（動きはクライアントが決めるので、ここで速さを足す）。横風は、前ぶれのあいだに
 *       音と知らせ。しゃがむと、横風に押される力が弱まる。風の箱には、流れる雲の粒を出す</li>
 *   <li>白い空：自分が白い空の中（またはそば）にいるとき、どれだけ白いか（{@link #whiteness}。{@code HeavenSky} が空と霧を白くする）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientSky {
    public static final IGuiOverlay HUD = ClientSky::render;
    private static final int W = 168;
    /** これだけ知らせが来なければ、欄を消す（tick。サーバーは10秒ごとに送る）。 */
    private static final long STALE_TICKS = 20L * 16L;
    private static final int GOLD = 0xFFFFD27A;
    private static CompoundTag state = new CompoundTag();
    private static long lastUpdate;
    /** 風ごとの、前ぶれを知らせた周期（同じ横風を二度知らせない）。 */
    private static final Map<String, Long> WARNED = new HashMap<>();
    private static List<Wind> winds = List.of();
    private static List<AABB> white = List.of();
    private static Vec3 origin = Vec3.ZERO;

    /** 風（世界の位置の箱）。 */
    record Wind(String id, String name, String kind, AABB box, Vec3 push, int period, int duration, int warn, double crouch, long active,
                long calm) {
    }

    private ClientSky() {
    }

    public static void handle(CompoundTag data) {
        state = data;
        Minecraft mc = Minecraft.getInstance();
        lastUpdate = mc.level == null ? 0L : mc.level.getGameTime();
        origin = new Vec3(data.getDouble("ox"), data.getDouble("oy"), data.getDouble("oz"));
        List<Wind> list = new ArrayList<>();
        ListTag ws = data.getList("winds", Tag.TAG_COMPOUND);
        for (int i = 0; i < ws.size(); i++) {
            CompoundTag w = ws.getCompound(i);
            AABB box = new AABB(w.getDouble("x0"), w.getDouble("y0"), w.getDouble("z0"), w.getDouble("x1"), w.getDouble("y1"),
                    w.getDouble("z1")).move(origin);
            list.add(new Wind(w.getString("id"), w.getString("name"), w.getString("kind"), box,
                    new Vec3(w.getDouble("px"), w.getDouble("py"), w.getDouble("pz")), w.getInt("period"), w.getInt("duration"),
                    w.getInt("warn"), w.getDouble("crouch"), w.getLong("active"), w.getLong("calm")));
        }
        winds = List.copyOf(list);
        List<AABB> boxes = new ArrayList<>();
        ListTag wh = data.getList("white", Tag.TAG_COMPOUND);
        for (int i = 0; i < wh.size(); i++) {
            CompoundTag w = wh.getCompound(i);
            boxes.add(new AABB(w.getDouble("x0"), w.getDouble("y0"), w.getDouble("z0"), w.getDouble("x1"), w.getDouble("y1"),
                    w.getDouble("z1")).move(origin));
        }
        white = List.copyOf(boxes);
    }

    /** 今のようす（CIの写真・自動テスト）。 */
    public static CompoundTag state() {
        return state;
    }

    public static void reset() {
        state = new CompoundTag();
        winds = List.of();
        white = List.of();
        WARNED.clear();
    }

    /** 16階のようすを持っていて、まだ新しいか。 */
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        if (state.isEmpty() || mc.level == null || mc.level.dimension() != FloorDefs.TOWER) {
            return false;
        }
        long now = mc.level.getGameTime();
        return now - lastUpdate <= STALE_TICKS && now >= lastUpdate - 20;
    }

    /** 風が今吹いているか（サーバーの {@code SkyService.blowing} と同じ決まり）。 */
    static boolean blowing(Wind wind, long now) {
        return switch (wind.kind()) {
            case "scout" -> !(now >= wind.active() && now < wind.calm());
            case "gust" -> {
                long phase = gustPhase(wind.id(), wind.period(), now);
                yield phase >= wind.warn() * 20L && phase < (wind.warn() + wind.duration()) * 20L;
            }
            default -> true;
        };
    }

    static long gustPhase(String id, int period, long now) {
        long length = Math.max(1, period) * 20L;
        long offset = Math.floorMod(id.hashCode(), (int) length);
        return Math.floorMod(now + offset, length);
    }

    /** 雲海の面の高さ（世界の座標。16階にいなければ NaN）。 */
    public static double cloudWorldY() {
        if (!active() || !state.contains("cloud_y")) {
            return Double.NaN;
        }
        return origin.y + state.getInt("cloud_y");
    }

    /** 階のはじまりの位置（世界の座標）と大きさ（x・z）。 */
    public static Vec3 origin() {
        return origin;
    }

    public static double sizeX() {
        return state.getDouble("sx");
    }

    public static double sizeZ() {
        return state.getDouble("sz");
    }

    /** 白い空の中なら 1、16ブロック離れると 0（そのあいだは少しずつ）。 */
    public static float whiteness(Vec3 pos) {
        if (!active() || white.isEmpty()) {
            return 0.0F;
        }
        double best = Double.MAX_VALUE;
        for (AABB box : white) {
            double dx = Math.max(0.0, Math.max(box.minX - pos.x, pos.x - box.maxX));
            double dy = Math.max(0.0, Math.max(box.minY - pos.y, pos.y - box.maxY));
            double dz = Math.max(0.0, Math.max(box.minZ - pos.z, pos.z - box.maxZ));
            best = Math.min(best, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        return (float) Mth.clamp(1.0 - best / 16.0, 0.0, 1.0);
    }

    // ---------------------------------------------------------------- 風

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.isPaused() || !active() || winds.isEmpty()) {
            return;
        }
        long now = mc.level.getGameTime();
        if (!player.isSpectator() && !player.getAbilities().flying) {
            for (Wind wind : winds) {
                if (!wind.box().contains(player.position())) {
                    continue;
                }
                if (blowing(wind, now)) {
                    push(player, wind);
                }
            }
        }
        if (now % 2 == 0) {
            particles(mc, player, now);
        }
        warnGusts(mc, player, now);
    }

    /** 風で押す。 */
    private static void push(LocalPlayer player, Wind wind) {
        Vec3 v = player.getDeltaMovement();
        Vec3 p = wind.push();
        switch (wind.kind()) {
            case "updraft" -> {
                double vy = Math.max(v.y, p.y);
                player.setDeltaMovement(v.x + p.x, Math.min(vy, Math.max(p.y, 0.0) + 0.05), v.z + p.z);
            }
            case "gust" -> {
                double k = player.isShiftKeyDown() ? wind.crouch() : 1.0;
                player.setDeltaMovement(add(v, p.scale(k), p.length() * 6.0 * k));
            }
            default -> {
                // 横の流れ・先駆けの風：押す向きの速さが決まった速さになるまで足す。上向きの力があれば、浮かせる
                Vec3 h = add(v, new Vec3(p.x, 0.0, p.z), new Vec3(p.x, 0.0, p.z).length() * 6.0);
                double vy = p.y > 0.0 ? Math.max(h.y, p.y) : h.y + p.y;
                player.setDeltaMovement(h.x, vy, h.z);
            }
        }
        player.fallDistance = 0.0F;
    }

    /** 押す向きの速さが {@code cap} になるまで、{@code add} を足す（ほかの向きの速さはそのまま）。 */
    static Vec3 add(Vec3 v, Vec3 add, double cap) {
        double len = add.length();
        if (len < 1.0E-6) {
            return v;
        }
        Vec3 dir = add.scale(1.0 / len);
        double along = v.dot(dir);
        if (along >= cap) {
            return v;
        }
        double extra = Math.min(len, cap - along);
        return v.add(dir.scale(extra));
    }

    /** 風の箱に、流れる雲の粒（自分から48ブロックのうち）。 */
    private static void particles(Minecraft mc, LocalPlayer player, long now) {
        int budget = 24;
        var random = mc.level.random;
        for (Wind wind : winds) {
            if (budget <= 0) {
                return;
            }
            AABB box = wind.box();
            if (box.inflate(48.0).contains(player.position()) && blowing(wind, now) || "gust".equals(wind.kind())
                    && box.inflate(24.0).contains(player.position()) && gustPhase(wind.id(), wind.period(), now) < wind.warn() * 20L) {
                boolean warning = "gust".equals(wind.kind()) && !blowing(wind, now);
                int n = warning ? 2 : "updraft".equals(wind.kind()) ? 4 : 3;
                Vec3 dir = wind.push().lengthSqr() < 1.0E-6 ? new Vec3(0, 0.1, 0) : wind.push().normalize();
                for (int i = 0; i < n; i++) {
                    double x = Mth.lerp(random.nextDouble(), box.minX, box.maxX);
                    double y = Mth.lerp(random.nextDouble(), box.minY, Math.min(box.maxY, box.minY + 6.0));
                    double z = Mth.lerp(random.nextDouble(), box.minZ, box.maxZ);
                    double speed = warning ? 0.05 : 0.35;
                    jp.amemaru.lostconnection.client.fx.FxBudget.add(mc.level, warning ? ParticleTypes.WHITE_ASH : ParticleTypes.CLOUD, x, y, z, dir.x * speed, dir.y * speed,
                            dir.z * speed);
                }
                budget -= n;
            }
        }
    }

    /** 横風の前ぶれ：横風の箱の中（か、すぐそば）にいれば、音と知らせ（周期に一度）。 */
    private static void warnGusts(Minecraft mc, LocalPlayer player, long now) {
        for (Wind wind : winds) {
            if (!"gust".equals(wind.kind()) || !wind.box().inflate(4.0).contains(player.position())) {
                continue;
            }
            long phase = gustPhase(wind.id(), wind.period(), now);
            if (phase >= wind.warn() * 20L) {
                continue;
            }
            long cycle = (now - phase) / 20L;
            Long last = WARNED.get(wind.id());
            if (last != null && last == cycle) {
                continue;
            }
            WARNED.put(wind.id(), cycle);
            player.displayClientMessage(Component.translatable("message.amemaru.sky.gust_warn", wind.name()), true);
            mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.AMBIENT, 1.4F, 0.5F,
                    false);
        }
    }

    // ---------------------------------------------------------------- 天門の灯の欄

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.level == null || !active()) {
            return;
        }
        List<CompoundTag> lamps = new ArrayList<>();
        List<CompoundTag> timed = new ArrayList<>();
        ListTag bridges = state.getList("bridges", Tag.TAG_COMPOUND);
        long now = minecraft.level.getGameTime();
        for (int i = 0; i < bridges.size(); i++) {
            CompoundTag b = bridges.getCompound(i);
            if (b.getBoolean("required")) {
                lamps.add(b);
            }
            if (b.getBoolean("raised") && b.getLong("until") > now) {
                timed.add(b);
            }
        }
        if (lamps.isEmpty()) {
            return;
        }
        Font font = minecraft.font;
        boolean gate = state.getBoolean("gate");
        int lit = state.getInt("lit");
        boolean all = lit >= lamps.size();
        int rows = lamps.size() + timed.size();
        // 12月12日（ご指示「GUIテキストの重なりが気になる」）：右の列で、はじめの手引きの下に、同じ倍率で縮めて置く（{@link RightColumn}）
        float panelScale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, panelScale);
        int x0 = CombatHud.virtual(width, panelScale) - W - 6;
        int y0 = RightColumn.panelTop(panelScale);
        UiStyle.panel(graphics, x0, y0, x0 + W, RightColumn.floorPanel(y0 + 28 + rows * 12, W, panelScale));
        Component head = Component.translatable(all ? "hud.amemaru.sky.head_lit" : "hud.amemaru.sky.head", lit, lamps.size());
        graphics.drawString(font, head, x0 + 6, y0 + 4, all ? UiStyle.TEXT_GOOD : UiStyle.TEXT_GOLD, false);
        int y = y0 + 16;
        for (CompoundTag b : lamps) {
            boolean today = b.getBoolean("today");
            graphics.fill(x0 + 7, y + 1, x0 + 14, y + 8, 0xFF141820);
            graphics.fill(x0 + 8, y + 2, x0 + 13, y + 7, today ? GOLD : 0xFF3A4250);
            String text = b.getString("name") + (b.getString("where").isEmpty() ? "" : "（" + b.getString("where") + "）");
            graphics.drawString(font, font.plainSubstrByWidth(text, W - 26), x0 + 18, y, today ? GOLD : UiStyle.TEXT, false);
            y += 12;
        }
        for (CompoundTag b : timed) {
            long left = Math.max(0, (b.getLong("until") - now + 19) / 20);
            Component t = Component.translatable("hud.amemaru.sky.timed", b.getString("name"), left);
            graphics.drawString(font, t, x0 + 6, y, left <= 5 ? 0xFFFF9A8A : 0xFFBFE8FF, false);
            y += 12;
        }
        Component foot = gate ? Component.translatable("hud.amemaru.sky.gate_open")
                : all ? Component.translatable("hud.amemaru.sky.gate_ready") : Component.translatable("hud.amemaru.sky.hint");
        graphics.drawString(font, font.plainSubstrByWidth(foot.getString(), W - 12), x0 + 6, y + 2,
                gate || all ? UiStyle.TEXT_GOOD : UiStyle.TEXT_DIM, false);
        CombatHud.end(graphics);
    }
}
