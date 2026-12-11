package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * ボスごとのHPの帯（11月27日のご指示「ボスのHPバーはオリジナルでそれぞれのボスのデザインにする。一層は1ゲージでいいが、それから
 * 強くなるにつれてボスのHPバーが多くなるようにする（ここでプレイの際の見づらさを考慮すること）」【補完】）。
 *
 * <p>このModのボスのバー（名前が {@code boss.amemaru.bar}。引数は 名前・帯の本数・ボスの種類）だけ、バニラの帯の代わりに描く。
 * 枠はボスごとの絵（{@code textures/gui/boss_bar/<ボス>.png}。256×24。{@code tools/artgen/make_boss_bars.py}）。</p>
 *
 * <p>見やすさのため【補完】：</p>
 * <ul>
 *   <li>帯は何本あっても1本ぶんの高さに重ねて描き、残りの本数を名前の右に「×3」と大きく出す（帯を縦に並べない）</li>
 *   <li>今の帯の下に、次の帯の色を敷く（今の帯が減ると、次の色が見えてくる）。最後の1本は赤</li>
 *   <li>減った分は、少し遅れて明るい色で縮む（どれだけ削ったかが分かる）。10%ごとの細い目盛り</li>
 *   <li>幅はバニラの帯より少し広いだけ（216ドット）。名前の位置もバニラと同じ</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class BossHpBar {
    private static final int TEX_W = 256;
    private static final int TEX_H = 24;
    private static final int FILL_X = 20;
    private static final int FILL_Y = 9;
    private static final int FILL_W = 216;
    private static final int FILL_H = 6;
    private static final int LAST = 0xD8423A;
    private static final int SLOT = 0xE0140F14;

    /** ボスごとの帯の色（上の帯から。最後の1本は赤 {@link #LAST}。1本だけのボスは、はじめの色）。 */
    private static final Map<String, int[]> PALETTES = Map.ofEntries(
            Map.entry("veldhorn", new int[]{0xE2B65A}),
            Map.entry("old_ward", new int[]{0x7ED957}),
            Map.entry("hydram", new int[]{0x4FB6F0}),
            Map.entry("cantare", new int[]{0xF2C94C, 0xB58CFF}),
            Map.entry("ancient_guardian", new int[]{0x4FCC9E, 0xE6E0D2}),
            Map.entry("ordo", new int[]{0xBFEFFF, 0x7FC8F0, 0xF2C94C}),
            Map.entry("reflecta", new int[]{0xF0F4FF, 0xC9A8FF, 0x8FF0FF}),
            Map.entry("mune", new int[]{0xA8F7FF, 0x7FDDE8, 0x5FA8E0, 0x6F7FE0}),
            Map.entry("valgrim", new int[]{0xEAF4FF, 0x9CC8FF, 0x5A80DC, 0x3C5A9E}),
            Map.entry("forgotten_queen", new int[]{0xF2F8FC, 0xC6B4EA, 0x96F0CE, 0x8CAACC, 0x6C8EB4}),
            // 11月30日：11階の掘削機兵（赤橙の炉・真鍮・黒曜石・青い回路）
            Map.entry("grand_borer", new int[]{0xFFB458, 0xE25A14, 0xCCA04C, 0x4496D4, 0x8A6A44}),
            // 12月1日：12階の炉心の巨人（燃える鎧の赤・溶けた鉄の金・冷却材の青・黒鉄）
            Map.entry("forgeheart", new int[]{0xFF7A2A, 0xFFC24A, 0xD23A14, 0x6CC8F0, 0x5A524A}),
            // 12月1日：13階の記録管理機（レンズの青・光の板・認証鍵の金・書架の木・全削除の赤の手前の紫）
            Map.entry("archivist", new int[]{0x7EC8FF, 0xBFE0F4, 0xFFD27A, 0x9C6A3E, 0xC9A8FF}),
            // 12月1日：14階の同期体の集合（同期の青・残響の白・歌の金・警報の赤・欠落の灰）
            Map.entry("chorus", new int[]{0x9AD8FF, 0xF2F6FA, 0xFFD27A, 0xFF5A4A, 0xB8C2CE}),
            // 12月1日（15階）：断絶の執行者（白い外套・切れ目の黒）
            Map.entry("executor", new int[]{0xF4F6FA, 0x8EEADF, 0xC8D0DC, 0xFF5A4A, 0x3A3A44}),
            // 12月6日（16階）：天門の双翼（白金・空の青・灰銀）
            Map.entry("heaven_wing", new int[]{0xFFE6A8, 0x9CCBF2, 0xC8D0DC}),
            // 12月6日（17階）：庭守りの人形ハナモリ（花の桃色・葉の緑・陶器の白・剪定の赤・白い花）
            Map.entry("hanamori", new int[]{0xFFB6D6, 0x8CCB7A, 0xF6EEE4, 0xFF5A6A, 0xE8ECF2}),
            // 12月7日（18階）：問いかけの像（金・大理石の白・天秤の銀・裁きの赤・影の灰）
            Map.entry("inquirer", new int[]{0xF2C94C, 0xF6F4EE, 0xB8C4D4, 0xFF5A4A, 0x8A8E98}),
            // 12月7日（19階）：守護領域の四門（核の水色・断絶の赤・忘却の白・静寂の青）と、4つの門の番人（それぞれの門の色の濃淡）
            Map.entry("gate_core", new int[]{0x8EE8FF, 0xE0604E, 0xF0F1F3, 0x6A8CD2, 0x9898A2}),
            Map.entry("sever_keeper", new int[]{0xE0604E, 0xF08A76, 0x8A1C1A}),
            Map.entry("oblivion_keeper", new int[]{0xF0F1F3, 0xC8CCD4, 0xA2A6AE}),
            Map.entry("silence_keeper", new int[]{0x6A8CD2, 0x90AEE4, 0x2C4486}),
            Map.entry("null_keeper", new int[]{0x9898A2, 0xBABAC2, 0x4E4E58}),
            // 12月7日：20階の NULL の投影体（白い長衣に、環の力の色）
            Map.entry("sever_projection", new int[]{0xF4F6FA, 0xE0604E, 0xC8CCD4}),
            Map.entry("oblivion_projection", new int[]{0xF4F6FA, 0xD4DAE3, 0xA2A6AE}),
            Map.entry("silence_projection", new int[]{0xF4F6FA, 0x90AEE4, 0x4E70BC}),
            Map.entry("zero_projection", new int[]{0xF4F6FA, 0x9898A2, 0x4E4E58}),
            // 12月7日（その19の2）：NULL（白い長衣・ひびの金・∅の黒・切れた糸の灰）
            Map.entry("null_body", new int[]{0xFAFAF8, 0xE8D49A, 0x2A2A30, 0xB8BCC6}));
    private static final int[] DEFAULT_PALETTE = {0xE0C89A, 0xB8A27A, 0x9C8A6A, 0x8A7A5E};

    /** 減った分の、遅れて縮む明るい帯（バーごと）。 */
    private static final Map<UUID, Trail> TRAILS = new HashMap<>();

    /**
     * ボスの種類ごとの枠の絵（12月1日【補完】：枠の絵のないボスは、黒と紫の「絵がない」模様にならないよう、{@code default} の枠を使う。
     * あるかどうかは、はじめに一度だけ資源から調べる）。
     */
    private static final Map<String, ResourceLocation> FRAMES = new HashMap<>();
    private static final ResourceLocation DEFAULT_FRAME = AmemaruMod.id("textures/gui/boss_bar/default.png");

    /**
     * 12月9日のご要望「ロスト状態の画面のエフェクトや低HPなどのエフェクトでボスのHPが隠れてしまう」：いま描いているボスのHPの帯
     * （名前と「×3」を含む）の場所 {x0, y0, x1, y1}。画面の縁の演出（ロスト状態の白いノイズと白いかすみ・低HPの赤いふち・白い光）は、
     * ここを避けて描く（{@link #fillAround}）。帯は毎フレーム描き直すので、少しのあいだ描かれなければ、ないことにする。
     */
    private static final int[] KEEP = new int[4];
    private static long keepAt = -10_000L;
    /** 画面の縁の演出を、最後に描いた時（帯のうしろに暗い板を敷く）。 */
    private static long effectAt = -10_000L;

    private BossHpBar() {
    }

    /** ボスのHPの帯の場所（{x0, y0, x1, y1}。いま帯がなければ null）。 */
    @javax.annotation.Nullable
    public static int[] keepOut() {
        return net.minecraft.Util.getMillis() - keepAt > 250L ? null : KEEP.clone();
    }

    /** その点が、ボスのHPの帯の場所の中か。 */
    public static boolean insideBar(int x, int y) {
        int[] k = keepOut();
        return k != null && x >= k[0] && x < k[2] && y >= k[1] && y < k[3];
    }

    /**
     * 画面の縁の演出の四角を、ボスのHPの帯の場所をよけて塗る（帯の場所にかかる四角は、帯のまわりの4つに分けて塗る）。
     * 12月9日：ロスト状態の白いノイズ・白いかすみ・低HPの赤いふち・白い光・倒れたときの暗い赤で使う。
     */
    public static void fillAround(GuiGraphics graphics, int x0, int y0, int x1, int y1, int color) {
        effectAt = net.minecraft.Util.getMillis();
        int[] k = keepOut();
        if (k == null || x1 <= k[0] || x0 >= k[2] || y1 <= k[1] || y0 >= k[3]) {
            graphics.fill(x0, y0, x1, y1, color);
            return;
        }
        if (y0 < k[1]) {
            graphics.fill(x0, y0, x1, k[1], color);
        }
        if (y1 > k[3]) {
            graphics.fill(x0, k[3], x1, y1, color);
        }
        int my0 = Math.max(y0, k[1]);
        int my1 = Math.min(y1, k[3]);
        if (my1 > my0) {
            if (x0 < k[0]) {
                graphics.fill(x0, my0, k[0], my1, color);
            }
            if (x1 > k[2]) {
                graphics.fill(k[2], my0, x1, my1, color);
            }
        }
    }

    /** 描いた帯の場所を足す（同じフレームの帯どうしは、まとめて一つの場所にする）。 */
    private static void noteKeep(int x0, int y0, int x1, int y1) {
        long now = net.minecraft.Util.getMillis();
        if (now - keepAt > 30L) {
            KEEP[0] = x0;
            KEEP[1] = y0;
            KEEP[2] = x1;
            KEEP[3] = y1;
        } else {
            KEEP[0] = Math.min(KEEP[0], x0);
            KEEP[1] = Math.min(KEEP[1], y0);
            KEEP[2] = Math.max(KEEP[2], x1);
            KEEP[3] = Math.max(KEEP[3], y1);
        }
        keepAt = now;
    }

    /** このModのボスのバーか（名前に、ボスの種類と帯の本数が入っている）。 */
    record Info(Component name, int bars, String key) {
    }

    static Info parse(Component name) {
        if (!(name.getContents() instanceof TranslatableContents contents) || !"boss.amemaru.bar".equals(contents.getKey())) {
            return null;
        }
        Object[] args = contents.getArgs();
        if (args.length < 3) {
            return null;
        }
        Component display = args[0] instanceof Component c ? c : Component.literal(String.valueOf(args[0]));
        int bars;
        try {
            bars = Math.max(1, Math.min(5, Integer.parseInt(String.valueOf(args[1]))));
        } catch (NumberFormatException e) {
            bars = 1;
        }
        return new Info(display, bars, String.valueOf(args[2]));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent bar = event.getBossEvent();
        Info info = parse(bar.getName());
        if (info == null) {
            return;
        }
        event.setCanceled(true);
        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 - TEX_W / 2;
        int top = event.getY() - 5;
        draw(graphics, x, top, info, bar.getProgress(), bar.getId());
        event.setIncrement(TEX_H + 10);
        StoryHud.noteBossBar(top + TEX_H + 2);
    }

    /** ボスの種類の枠の絵（資源にない時は {@link #DEFAULT_FRAME}）。 */
    static ResourceLocation frame(Minecraft minecraft, String key) {
        if (key == null || key.isEmpty()) {
            return DEFAULT_FRAME;
        }
        return FRAMES.computeIfAbsent(key, k -> {
            ResourceLocation id = AmemaruMod.id("textures/gui/boss_bar/" + k + ".png");
            return minecraft.getResourceManager().getResource(id).isPresent() ? id : DEFAULT_FRAME;
        });
    }

    /** 帯を描く（{@code top}：枠の上の端。名前はその上）。 */
    static void draw(GuiGraphics graphics, int x, int top, Info info, float progress, UUID id) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        float p = Math.max(0.0F, Math.min(1.0F, progress));
        int bars = info.bars();
        // 今の帯（0 が最後の1本）と、その中の割合
        int index = p >= 1.0F ? bars - 1 : (int) Math.floor(p * bars);
        index = Math.max(0, Math.min(bars - 1, index));
        float within = p <= 0.0F ? 0.0F : Math.min(1.0F, p * bars - index);
        int[] colors = colors(info.key(), bars);

        // 12月9日：画面の縁の演出（ロスト状態の白いノイズ・低HPの赤いふち）が出ている間は、帯と名前のうしろに暗い板を敷く
        // （白い名前や白い帯〈NULL など〉が、白いノイズや赤いふちに埋もれないように）。演出は帯の場所をよけて描く
        noteKeep(x + 4, top - 7, x + TEX_W - 4, top + TEX_H + 1);
        if (net.minecraft.Util.getMillis() - effectAt < 300L) {
            graphics.fill(x + 6, top - 7, x + TEX_W - 6, top + TEX_H - 1, 0xA0080A10);
        }
        // 枠（ボスごとの絵。ない時は default）
        graphics.blit(frame(minecraft, info.key()), x, top, 0, 0, TEX_W, TEX_H, TEX_W, TEX_H);

        int fx = x + FILL_X;
        int fy = top + FILL_Y;
        graphics.fill(fx, fy, fx + FILL_W, fy + FILL_H, SLOT);
        // 次の帯の色を敷く（暗く）
        if (index > 0) {
            graphics.fill(fx, fy, fx + FILL_W, fy + FILL_H, 0xFF000000 | darker(colors[index - 1], 0.55F));
        }
        // 遅れて縮む明るい分
        float trail = trail(id, p);
        float trailWithin = Math.max(within, Math.min(1.0F, trail * bars - index));
        int now = Math.round(FILL_W * within);
        int lag = Math.round(FILL_W * trailWithin);
        if (lag > now) {
            graphics.fill(fx + now, fy, fx + lag, fy + FILL_H, 0xFFFFF4D8);
        }
        // 今の帯
        int color = colors[index];
        if (now > 0) {
            graphics.fill(fx, fy, fx + now, fy + FILL_H, 0xFF000000 | color);
            graphics.fill(fx, fy, fx + now, fy + 1, 0xFF000000 | lighter(color, 0.45F));
            graphics.fill(fx, fy + FILL_H - 1, fx + now, fy + FILL_H, 0xFF000000 | darker(color, 0.7F));
        }
        // 10%ごとの目盛り
        for (int i = 1; i < 10; i++) {
            int tx = fx + FILL_W * i / 10;
            graphics.fill(tx, fy + 1, tx + 1, fy + FILL_H - 1, 0x55000000);
        }
        // 名前と、残りの本数（×3）
        int nameY = top - 5;
        int nameWidth = font.width(info.name());
        graphics.drawString(font, info.name(), x + TEX_W / 2 - nameWidth / 2, nameY, 0xFFFFFF, true);
        if (bars > 1) {
            String count = "×" + (index + 1);
            Component label = Component.literal(count).withStyle(net.minecraft.ChatFormatting.BOLD);
            graphics.drawString(font, label, x + TEX_W / 2 + nameWidth / 2 + 6, nameY, color, true);
        }
    }

    /** 帯の色（index 0 が最後の1本。上の帯ほど index が大きい）。 */
    static int[] colors(String key, int bars) {
        int[] palette = PALETTES.getOrDefault(key, DEFAULT_PALETTE);
        int[] out = new int[bars];
        if (bars == 1) {
            out[0] = palette[0];
            return out;
        }
        out[0] = LAST;
        for (int i = 1; i < bars; i++) {
            // 上の帯（index = bars - 1）がパレットのはじめ
            out[i] = palette[Math.min(palette.length - 1, bars - 1 - i)];
        }
        return out;
    }

    /** 遅れて縮む帯の様子（バーごと）。 */
    private static final class Trail {
        float value;
        float last;
        long hitAt;
        long drawnAt;

        Trail(float progress, long now) {
            value = progress;
            last = progress;
            hitAt = now;
            drawnAt = now;
        }
    }

    /** 遅れて縮む値（減ってから0.4秒待ち、1秒に全体の30%ずつ縮む。フレームの速さによらない）。 */
    private static float trail(UUID id, float progress) {
        long now = System.currentTimeMillis();
        Trail state = TRAILS.computeIfAbsent(id, k -> new Trail(progress, now));
        if (progress < state.last - 1.0E-4F) {
            state.hitAt = now;
        }
        float seconds = Math.min(0.25F, (now - state.drawnAt) / 1000.0F);
        if (progress > state.value) {
            state.value = progress;
        } else if (now - state.hitAt > 400L) {
            state.value = Math.max(progress, state.value - 0.3F * seconds);
        }
        state.last = progress;
        state.drawnAt = now;
        if (TRAILS.size() > 16) {
            TRAILS.keySet().removeIf(key -> !key.equals(id));
        }
        return state.value;
    }

    private static int darker(int rgb, float f) {
        int r = (int) (((rgb >> 16) & 0xFF) * f);
        int g = (int) (((rgb >> 8) & 0xFF) * f);
        int b = (int) ((rgb & 0xFF) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static int lighter(int rgb, float f) {
        int r = ((rgb >> 16) & 0xFF);
        int g = ((rgb >> 8) & 0xFF);
        int b = (rgb & 0xFF);
        r = (int) (r + (255 - r) * f);
        g = (int) (g + (255 - g) * f);
        b = (int) (b + (255 - b) * f);
        return (r << 16) | (g << 8) | b;
    }
}
