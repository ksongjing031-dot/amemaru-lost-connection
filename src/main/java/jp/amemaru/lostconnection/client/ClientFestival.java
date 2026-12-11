package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.screen.UiStyle;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * 前夜祭「結びの夜」（クライアント。12月7日：19日目）。
 *
 * <ul>
 *   <li>左上（パーティの枠の下）の小さな札：前夜祭の名前・決戦の役割・盛り上げ（前夜祭の最中だけ。戦っている間はしまう）</li>
 *   <li>記念撮影：合図から数えて、画面の真ん中に残りの秒。0 になったら画面の飾りを隠して、写真を撮る（スクリーンショットの
 *       フォルダーに残る）。撮ったあとに白い光</li>
 *   <li>大結晶の上の花火（花火の粒だけ。ロケットは飛ばさない）</li>
 *   <li>おひらきのあと（その日のうち）、ログアウトすると、タイトル画面にリリアの一言「おやすみなさい。明日、待っています」
 *       （Phase 0-A 16章の19日目「6 解散。ログアウト時にリリアの一言」）</li>
 *   <li>前夜祭の最中に、料理を持ってほかの人を右クリックすると、食べずに渡す（渡すのはサーバー）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientFestival {
    public static final IGuiOverlay HUD = ClientFestival::render;
    /** リリアの一言を出しておく時間（ミリ秒）。 */
    static final long FAREWELL_MS = 7000L;
    /** 撮ったあとの白い光（ミリ秒）。 */
    static final long FLASH_MS = 700L;
    private static final int[] COLORS = {0xFFD27A, 0xD8434F, 0xF4F1EA, 0x6AC8E8, 0xC9A2FF, 0x9CFFB0};

    private static CompoundTag state = new CompoundTag();

    // 記念撮影
    private enum Photo { IDLE, COUNTDOWN, HIDING, FLASH }

    private static Photo photo = Photo.IDLE;
    private static long shutterAt;
    private static int hidingFrames;
    private static boolean savedHideGui;
    private static long flashStart;

    // 花火（撃つ時刻・場所）
    private record Burst(long at, double x, double y, double z, int color, int fade, int type) {
    }

    private static final List<Burst> BURSTS = new ArrayList<>();

    // ログアウトのあとのリリアの一言
    private static long farewellUntil;

    private ClientFestival() {
    }

    public static void handle(String kind, CompoundTag data) {
        switch (kind) {
            case "state" -> state = data.copy();
            case "photo" -> startPhoto(data.getInt("seconds"));
            case "fireworks" -> fireworks(data.getDouble("x"), data.getDouble("y"), data.getDouble("z"), data.getInt("n"));
            default -> {
            }
        }
    }

    public static boolean running() {
        return state.getBoolean("on");
    }

    /** 四門の担当（19階のボスの四門の欄で、自分の門に印を付ける）。決めていなければ空。 */
    public static String gate() {
        return state.getString("gate");
    }

    public static String role() {
        return state.getString("role");
    }

    // ================================================================ 左上の札

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        long now = Util.getMillis();
        Font font = minecraft.font;
        // 記念撮影の残りの秒と、撮ったあとの白い光は、ほかの飾りより先に
        if (photo == Photo.COUNTDOWN) {
            renderCountdown(graphics, font, width, height, now);
        } else if (photo == Photo.FLASH) {
            float t = (now - flashStart) / (float) FLASH_MS;
            int alpha = (int) (Mth.clamp(1.0F - t, 0.0F, 1.0F) * 235);
            if (alpha > 0) {
                graphics.fill(0, 0, width, height, alpha << 24 | 0xFFFFFF);
            }
        }
        if (!running() || minecraft.options.hideGui || minecraft.player == null || minecraft.level == null
                || minecraft.level.dimension() != Level.OVERWORLD
                || (minecraft.screen != null && !CiScreenshots.isHoldScreen(minecraft.screen))
                || StoryHud.bossBarShown() || ClientPlayerState.get().inCombat(5000L)) {
            return;
        }
        int x = 6;
        int y = Math.max(6, PartyHud.bottom() + 4);
        int w = 124;
        String role = role();
        Component roleText = Component.translatable("hud.amemaru.festival.role", Component.translatable(role.isEmpty()
                ? "festival.amemaru.role.none" : "festival.amemaru.role." + role));
        Component cheer = Component.translatable("hud.amemaru.festival.cheer", state.getInt("cheer"));
        graphics.fill(x - 2, y - 2, x - 2 + w, y + 30, 0x900B1022);
        graphics.fill(x - 2, y - 2, x - 1, y + 30, 0xFFFFD27A);
        graphics.drawString(font, Component.translatable("hud.amemaru.festival.title"), x + 2, y + 1, 0xFFFFD27A, false);
        graphics.drawString(font, UiStyle.clip(font, roleText.getString(), w - 8), x + 2, y + 11,
                role.isEmpty() ? UiStyle.TEXT_DIM : 0xFFE8ECF8, false);
        graphics.drawString(font, cheer, x + 2, y + 21, 0xFFE3A6FF, false);
    }

    private static void renderCountdown(GuiGraphics graphics, Font font, int width, int height, long now) {
        int left = (int) Math.max(0, (shutterAt - now + 999) / 1000);
        Component head = Component.translatable("festival.amemaru.photo.ready");
        int cx = width / 2;
        int cy = height / 2 - 30;
        graphics.fill(cx - 90, cy - 6, cx + 90, cy + 40, 0x900B1022);
        graphics.drawCenteredString(font, head, cx, cy, 0xFFFFD27A);
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy + 14, 0);
        graphics.pose().scale(2.5F, 2.5F, 1.0F);
        String text = String.valueOf(Math.max(1, left));
        graphics.drawString(font, text, -font.width(text) / 2, 0, 0xFFFFFFFF, true);
        graphics.pose().popPose();
    }

    // ================================================================ 記念撮影

    private static void startPhoto(int seconds) {
        shutterAt = Util.getMillis() + Math.max(1, seconds) * 1000L;
        photo = Photo.COUNTDOWN;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.8F, 1.4F);
        }
    }

    /** 自動の確認の写真：記念撮影を、合図なしで始める（{@code seconds} 秒後に撮る）。 */
    public static void ciPhoto(int seconds) {
        startPhoto(seconds);
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || photo == Photo.IDLE) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        long now = Util.getMillis();
        switch (photo) {
            case COUNTDOWN -> {
                if (now >= shutterAt) {
                    savedHideGui = minecraft.options.hideGui;
                    minecraft.options.hideGui = true;
                    hidingFrames = 0;
                    photo = Photo.HIDING;
                }
            }
            case HIDING -> {
                // 飾りを隠した絵が2枚描けたら撮る
                if (++hidingFrames >= 3) {
                    if (minecraft.level != null) {
                        String name = "amemaru_musubi_" + new java.text.SimpleDateFormat("yyyy-MM-dd_HH.mm.ss", java.util.Locale.ROOT).format(new java.util.Date()) + ".png";
                        Screenshot.grab(minecraft.gameDirectory, name, minecraft.getMainRenderTarget(), message -> minecraft.execute(() -> {
                            minecraft.gui.getChat().addMessage(message);
                            minecraft.gui.getChat().addMessage(Component.translatable("festival.amemaru.photo.saved"));
                        }));
                    }
                    minecraft.options.hideGui = savedHideGui;
                    flashStart = now;
                    photo = Photo.FLASH;
                    if (minecraft.player != null) {
                        minecraft.player.playSound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.0F, 1.2F);
                    }
                }
            }
            case FLASH -> {
                if (now - flashStart > FLASH_MS) {
                    photo = Photo.IDLE;
                }
            }
            default -> {
            }
        }
    }

    // ================================================================ 花火

    private static void fireworks(double x, double y, double z, int n) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        var random = minecraft.level.random;
        long now = Util.getMillis();
        for (int i = 0; i < Math.min(24, n); i++) {
            long at = now + i * 260L + random.nextInt(180);
            double bx = x + (random.nextDouble() - 0.5) * 14.0;
            double by = y + 12.0 + random.nextDouble() * 9.0;
            double bz = z + (random.nextDouble() - 0.5) * 14.0;
            int color = COLORS[random.nextInt(COLORS.length)];
            int fade = COLORS[random.nextInt(COLORS.length)];
            int type = random.nextInt(5) == 0 ? 2 : random.nextBoolean() ? 1 : 0;
            BURSTS.add(new Burst(at, bx, by, bz, color, fade, type));
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || BURSTS.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            BURSTS.clear();
            return;
        }
        long now = Util.getMillis();
        BURSTS.removeIf(b -> {
            if (b.at() > now) {
                return false;
            }
            CompoundTag explosion = new CompoundTag();
            explosion.putByte("Type", (byte) b.type());
            explosion.putIntArray("Colors", new int[]{b.color()});
            explosion.putIntArray("FadeColors", new int[]{b.fade()});
            explosion.putBoolean("Trail", true);
            explosion.putBoolean("Flicker", b.type() == 2);
            ListTag list = new ListTag();
            list.add(explosion);
            CompoundTag tag = new CompoundTag();
            tag.put("Explosions", list);
            minecraft.level.createFireworks(b.x(), b.y(), b.z(), 0.0, 0.0, 0.0, tag);
            return true;
        });
    }

    // ================================================================ 祭りの灯籠（23章のユニーク。見た目のみ）

    /** 祭りの灯籠を手に持っている人のまわりに、結晶の光の粒（夜は多め。灯りそのものはサーバーが置く）。 */
    @SubscribeEvent
    public static void onLanternTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        long time = minecraft.level.getGameTime();
        boolean night = minecraft.level.getDayTime() % 24000L > 12500L;
        if (time % (night ? 3 : 8) != 0) {
            return;
        }
        var random = minecraft.level.random;
        for (Player other : minecraft.level.players()) {
            if (other.distanceToSqr(minecraft.player) > 48.0 * 48.0 || other.isInvisible()) {
                continue;
            }
            boolean main = other.getMainHandItem().getItem() instanceof jp.amemaru.lostconnection.town.FestivalLanternItem;
            boolean off = other.getOffhandItem().getItem() instanceof jp.amemaru.lostconnection.town.FestivalLanternItem;
            if (!main && !off) {
                continue;
            }
            // 灯籠を持つ手のあたり（体の向きの右か左）
            boolean right = main == (other.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT);
            float yaw = other.yBodyRot * Mth.DEG_TO_RAD;
            double side = right ? -0.38 : 0.38;
            double hx = other.getX() + Math.cos(yaw) * side;
            double hz = other.getZ() + Math.sin(yaw) * side;
            double hy = other.getY() + 0.75;
            jp.amemaru.lostconnection.client.fx.FxBudget.add(minecraft.level, net.minecraft.core.particles.ParticleTypes.GLOW, hx + (random.nextDouble() - 0.5) * 0.5,
                    hy + random.nextDouble() * 0.5, hz + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.01, 0.0);
            if (night && random.nextInt(3) == 0) {
                jp.amemaru.lostconnection.client.fx.FxBudget.add(minecraft.level, net.minecraft.core.particles.ParticleTypes.END_ROD, hx + (random.nextDouble() - 0.5) * 1.6,
                        hy + random.nextDouble() * 1.2, hz + (random.nextDouble() - 0.5) * 1.6, 0.0, 0.005, 0.0);
            }
        }
    }

    // ================================================================ 料理を渡す

    /** 前夜祭の最中に、料理を持ってほかの人を右クリック：食べはじめずに、サーバーが渡す。しゃがむとノットを渡す画面（ほかで扱う）。 */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide() || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !running()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || event.getEntity() != minecraft.player || minecraft.player.isShiftKeyDown()) {
            return;
        }
        if (event.getTarget() instanceof Player other && other != minecraft.player
                && minecraft.player.getMainHandItem().getItem() instanceof jp.amemaru.lostconnection.town.DishItem) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    // ================================================================ ログアウトのあとのリリアの一言

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        if (state.getBoolean("farewell")) {
            farewellUntil = Util.getMillis() + FAREWELL_MS;
        }
        state = new CompoundTag();
        BURSTS.clear();
        if (photo == Photo.HIDING) {
            Minecraft.getInstance().options.hideGui = savedHideGui;
        }
        photo = Photo.IDLE;
    }

    /** 自動の確認の写真：リリアの一言を出す（ログアウトしたときと同じ）。 */
    public static void ciFarewell() {
        farewellUntil = Util.getMillis() + FAREWELL_MS;
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        long now = Util.getMillis();
        if (farewellUntil <= 0) {
            return;
        }
        if (now > farewellUntil) {
            farewellUntil = 0;
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        // ワールドの外の画面（タイトル・サーバーの一覧・切断の知らせ）か、自動の確認の写真のときだけ
        if (minecraft.level != null && !CiScreenshots.isHoldScreen(event.getScreen())) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        Font font = minecraft.font;
        int width = event.getScreen().width;
        int height = event.getScreen().height;
        long left = farewellUntil - now;
        float alpha = Mth.clamp(Math.min((FAREWELL_MS - left) / 600.0F, left / 900.0F), 0.0F, 1.0F);
        // 字の色は、透けの値が小さすぎると透けずに出るので、薄いうちは描かない
        if (alpha < 0.05F) {
            return;
        }
        int a = (int) (alpha * 255) << 24;
        Component name = Component.translatable("festival.amemaru.farewell.name");
        Component line = Component.translatable("festival.amemaru.farewell.line");
        int w = Math.max(font.width(line), font.width(name)) + 40;
        int x0 = (width - w) / 2;
        int y0 = height - 70;
        graphics.fill(x0, y0, x0 + w, y0 + 38, (int) (alpha * 0xD0) << 24 | 0x0B1022);
        graphics.fill(x0, y0, x0 + w, y0 + 1, a | 0xFFD27A);
        graphics.fill(x0, y0 + 37, x0 + w, y0 + 38, a | 0xFFD27A);
        graphics.drawString(font, name, x0 + 12, y0 + 6, a | 0xFFD27A, false);
        graphics.drawString(font, line, x0 + 20, y0 + 21, a | 0xFFFFFF, false);
    }
}
