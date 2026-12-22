package jp.amemaru.lostconnection.client.screen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.DistantView;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 街の地図の画面（12月22日。ご指示「ギルドにある塔の地図を街の地図に変更して街の地図を載せる」。ご回答：壁に大きな絵で飾る。
 * 施設の名前入りの街の絵を壁に掛け、右クリックで、大きく見られる地図の画面〈いまいる所の印つき〉）。
 *
 * <ul>
 *   <li>開き方：ギルドの1階の右奥の街の地図の絵（{@code amemaru:town_map}）を右クリック（{@code client.TownMapClient}）</li>
 *   <li>地図：{@code textures/gui/town_map.png}（1ブロック2画素。北が上）。施設の番号と位置、門の名前は
 *       {@code assets/amemaru/town_map.json}（どちらも {@code tools/mapgen/build_town_map.py} が、建てた街の形から書き出す）</li>
 *   <li>施設：番号の印。右の一覧に番号と名前（絵と同じ番号）。印か一覧の行にマウスを重ねると、その施設の印が赤く光る</li>
 *   <li>いまいる所：赤い印（向いている方を指す）。街の真ん中（{@link DistantView#cityOrigin()}）からの位置で描く。地図の外・
 *       ほかの世界にいるときは、下に「いまは地図の外にいます」【補完】</li>
 * </ul>
 */
public class TownMapScreen extends Screen {
    private static final ResourceLocation MAP = AmemaruMod.id("textures/gui/town_map.png");
    private static final ResourceLocation DATA = AmemaruMod.id("town_map.json");
    /** バニラの地図の印（1.20.1。16×16 個の 8 画素の絵。2 番が赤い印） */
    private static final ResourceLocation MAP_ICONS = ResourceLocation.withDefaultNamespace("textures/map/map_icons.png");
    private static final int RED_ICON = 2;
    /** 地図の絵の大きさ（画素）と、1ブロックの画素 */
    private static final int TEX_W = 526;
    private static final int TEX_H = 608;
    private static final int TEX_PER_BLOCK = 2;

    private static final int PAD = 10;
    private static final int TITLE_H = 22;
    private static final int FOOT_H = 16;
    private static final int GAP = 12;
    private static final int ROW_H = 15;

    private static final int INK = 0xFF3B2A1A;
    private static final int PAPER = 0xFFF6EEDC;
    private static final int RED = 0xFFB3261E;

    /** 地図に描く所（施設は番号つき、門は名前だけ） */
    private record Place(String id, String key, int x, int z, int number) {
    }

    private final List<Place> places = new ArrayList<>();
    private final List<Place> gates = new ArrayList<>();
    private int x0 = -138;
    private int z0 = -182;
    private int x1 = 124;
    private int z1 = 121;

    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int mapX;
    private int mapY;
    private int mapW;
    private int mapH;
    private int legendX;
    private int legendY;
    private int legendW;

    public TownMapScreen() {
        super(Component.translatable("screen.amemaru.town_map.title"));
    }

    @Override
    protected void init() {
        load();
        legendW = 90;
        for (Place place : places) {
            legendW = Math.max(legendW, 20 + font.width(Component.translatable(place.key())));
        }
        int availW = width - 16 - PAD * 2 - GAP - legendW;
        int availH = height - 16 - TITLE_H - FOOT_H - PAD;
        float scale = Math.max(0.2F, Math.min(availW / (float) TEX_W, availH / (float) TEX_H));
        mapW = Math.max(40, Math.round(TEX_W * scale));
        mapH = Math.max(46, Math.round(TEX_H * scale));
        panelW = PAD + mapW + GAP + legendW + PAD;
        panelH = TITLE_H + mapH + FOOT_H + PAD / 2;
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        mapX = left + PAD;
        mapY = top + TITLE_H;
        legendX = mapX + mapW + GAP;
        legendY = mapY + Math.max(0, (mapH - places.size() * ROW_H) / 2);
        addRenderableWidget(new CrystalButton(left + panelW - 20, top + 5, 14, 12, Component.literal("×"), b -> onClose()));
    }

    /** 施設の番号と位置（tools/mapgen/build_town_map.py が書く）。読めないときは、施設の印なしで地図だけ出す。 */
    private void load() {
        places.clear();
        gates.clear();
        if (minecraft == null) {
            return;
        }
        Optional<Resource> resource = minecraft.getResourceManager().getResource(DATA);
        if (resource.isEmpty()) {
            return;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            x0 = root.get("x0").getAsInt();
            z0 = root.get("z0").getAsInt();
            x1 = root.get("x1").getAsInt();
            z1 = root.get("z1").getAsInt();
            read(root.getAsJsonArray("places"), places, true);
            read(root.getAsJsonArray("gates"), gates, false);
        } catch (Exception e) {
            AmemaruMod.LOGGER.warn("[amemaru] could not read the town map data: {}", e.toString());
            places.clear();
            gates.clear();
        }
    }

    private static void read(@Nullable JsonArray array, List<Place> out, boolean numbered) {
        if (array == null) {
            return;
        }
        for (JsonElement element : array) {
            JsonObject one = element.getAsJsonObject();
            out.add(new Place(one.get("id").getAsString(), one.get("key").getAsString(), one.get("x").getAsInt(), one.get("z").getAsInt(),
                    numbered ? out.size() + 1 : 0));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ================================================================ 地図の上の位置

    private float scaleX() {
        return mapW / (float) (x1 - x0 + 1);
    }

    private float scaleZ() {
        return mapH / (float) (z1 - z0 + 1);
    }

    /** 街の真ん中からの位置（ブロック。小数） → 画面の位置 */
    private float screenX(double x) {
        return mapX + (float) (x - x0) * scaleX();
    }

    private float screenY(double z) {
        return mapY + (float) (z - z0) * scaleZ();
    }

    /** いまいる所（街の真ん中から。地図の外・ほかの世界・街の場所がまだ届いていないなら null） */
    @Nullable
    private double[] here() {
        if (minecraft == null || minecraft.player == null || minecraft.level == null || minecraft.level.dimension() != Level.OVERWORLD) {
            return null;
        }
        BlockPos origin = DistantView.cityOrigin();
        if (origin == null) {
            return null;
        }
        double x = minecraft.player.getX() - origin.getX();
        double z = minecraft.player.getZ() - origin.getZ();
        if (x < x0 || x >= x1 + 1 || z < z0 || z >= z1 + 1) {
            return null;
        }
        return new double[] {x, z};
    }

    // ================================================================ 描く

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        UiStyle.panel(graphics, left, top, left + panelW, top + panelH);
        graphics.drawCenteredString(font, title, left + panelW / 2, top + 8, UiStyle.TEXT_HEADER);

        // 地図（墨のふち）
        graphics.fill(mapX - 2, mapY - 2, mapX + mapW + 2, mapY + mapH + 2, 0xFF1A120A);
        graphics.fill(mapX - 1, mapY - 1, mapX + mapW + 1, mapY + mapH + 1, 0xFF8A6A44);
        RenderSystem.enableBlend();
        graphics.blit(MAP, mapX, mapY, mapW, mapH, 0.0F, 0.0F, TEX_W, TEX_H, TEX_W, TEX_H);
        compass(graphics, mapX + mapW - 12, mapY + 6);

        Place hovered = hoveredPlace(mouseX, mouseY);
        for (Place gate : gates) {
            label(graphics, Component.translatable(gate.key()), screenX(gate.x() + 0.5), screenY(gate.z() + 0.5));
        }
        for (Place place : places) {
            marker(graphics, screenX(place.x() + 0.5), screenY(place.z() + 0.5), place.number(), place == hovered);
        }
        double[] here = here();
        if (here != null) {
            you(graphics, screenX(here[0]), screenY(here[1]));
        }

        // 一覧（絵と同じ番号）
        for (int i = 0; i < places.size(); i++) {
            Place place = places.get(i);
            int y = legendY + i * ROW_H;
            if (place == hovered) {
                graphics.fill(legendX - 3, y - 2, legendX + legendW, y + ROW_H - 3, 0x40FFFFFF);
            }
            marker(graphics, legendX + 6, y + 4.5F, place.number(), place == hovered);
            graphics.drawString(font, Component.translatable(place.key()), legendX + 17, y + 1, UiStyle.TEXT);
        }

        Component foot = here != null ? Component.translatable("screen.amemaru.town_map.legend")
                : Component.translatable("screen.amemaru.town_map.outside");
        graphics.drawCenteredString(font, foot, left + panelW / 2, top + panelH - FOOT_H + 2,
                here != null ? UiStyle.TEXT_DIM : UiStyle.TEXT_GOLD);

        super.render(graphics, mouseX, mouseY, partialTick);

        if (hovered != null && overMap(mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(hovered.key()), mouseX, mouseY);
        } else if (here != null && overMap(mouseX, mouseY)
                && Math.abs(mouseX - screenX(here[0])) <= 5 && Math.abs(mouseY - screenY(here[1])) <= 5) {
            graphics.renderTooltip(font, Component.translatable("screen.amemaru.town_map.you"), mouseX, mouseY);
        }
    }

    private boolean overMap(int mouseX, int mouseY) {
        return mouseX >= mapX && mouseX < mapX + mapW && mouseY >= mapY && mouseY < mapY + mapH;
    }

    /** マウスの重なっている施設（地図の印か、一覧の行） */
    @Nullable
    private Place hoveredPlace(int mouseX, int mouseY) {
        if (overMap(mouseX, mouseY)) {
            Place best = null;
            float bestDistance = 7.0F * 7.0F;
            for (Place place : places) {
                float dx = mouseX - screenX(place.x() + 0.5);
                float dy = mouseY - screenY(place.z() + 0.5);
                float d = dx * dx + dy * dy;
                if (d <= bestDistance) {
                    best = place;
                    bestDistance = d;
                }
            }
            return best;
        }
        if (mouseX >= legendX - 3 && mouseX < legendX + legendW && mouseY >= legendY - 2) {
            int row = (mouseY - legendY + 2) / ROW_H;
            if (row >= 0 && row < places.size()) {
                return places.get(row);
            }
        }
        return null;
    }

    /** 施設の番号の印（紙の色の地に墨のふち。重なっているときは赤いふち） */
    private void marker(GuiGraphics graphics, float cx, float cy, int number, boolean lit) {
        String text = Integer.toString(number);
        int textW = font.width(text) - 1;
        int w = Math.max(9, textW + 4);
        int h = 9;
        int x = Math.round(cx - w / 2.0F);
        int y = Math.round(cy - h / 2.0F);
        int edge = lit ? RED : INK;
        if (lit) {
            graphics.fill(x - 1, y - 3, x + w + 1, y + h + 3, 0x80FFD27A);
            graphics.fill(x - 3, y - 1, x + w + 3, y + h + 1, 0x80FFD27A);
        }
        graphics.fill(x, y - 1, x + w, y + h + 1, edge);
        graphics.fill(x - 1, y, x + w + 1, y + h, edge);
        graphics.fill(x, y, x + w, y + h, PAPER);
        graphics.drawString(font, text, x + (w - textW + 1) / 2, y + 1, lit ? (RED & 0xFFFFFF) : (INK & 0xFFFFFF), false);
    }

    /**
     * 門の名前（紙の色の小さな札）。門の上に置くと施設の印と重なるときは、上・下・左・右へずらす（地図が小さいとき、東門の札が
     * 武器工房の印と重なったため）。どこも重なるなら門の上。
     */
    private void label(GuiGraphics graphics, Component text, float cx, float cy) {
        int w = font.width(text) + 4;
        int h = 11;
        int[][] tries = {{0, 0}, {0, -(h - 1)}, {0, h - 1}, {-(w / 2 + 6), 0}, {w / 2 + 6, 0}};
        int x = Mth.clamp(Math.round(cx - w / 2.0F), mapX, mapX + mapW - w);
        int y = Mth.clamp(Math.round(cy - h / 2.0F), mapY, mapY + mapH - h);
        for (int[] t : tries) {
            int tx = Mth.clamp(Math.round(cx - w / 2.0F) + t[0], mapX, mapX + mapW - w);
            int ty = Mth.clamp(Math.round(cy - h / 2.0F) + t[1], mapY, mapY + mapH - h);
            if (!overlapsMarker(tx, ty, w, h)) {
                x = tx;
                y = ty;
                break;
            }
        }
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, INK);
        graphics.fill(x, y, x + w, y + h, PAPER);
        graphics.drawString(font, text, x + 2, y + 2, INK & 0xFFFFFF, false);
    }

    /** 施設の印（ふちを入れた大きさ）と、その四角が重なるか */
    private boolean overlapsMarker(int x, int y, int w, int h) {
        for (Place place : places) {
            float cx = screenX(place.x() + 0.5);
            float cy = screenY(place.z() + 0.5);
            float half = Math.max(9, font.width(Integer.toString(place.number())) + 3) / 2.0F + 1.0F;
            if (x - 1 < cx + half && x + w + 1 > cx - half && y - 1 < cy + 5.5F && y + h + 1 > cy - 5.5F) {
                return true;
            }
        }
        return false;
    }

    /** いまいる所：向いている方を指す赤い印（バニラの地図の印。少し脈打つ） */
    private void you(GuiGraphics graphics, float cx, float cy) {
        float yaw = minecraft != null && minecraft.player != null ? minecraft.player.getYRot() : 0.0F;
        // 印は施設の番号より少し大きいくらい（大きいと、ギルドと個人倉庫の番号が隠れる）
        float pulse = 1.3F + 0.15F * Mth.sin((Util.getMillis() % 1200L) / 1200.0F * ((float) Math.PI * 2.0F));
        int u = (RED_ICON % 16) * 8;
        int v = (RED_ICON / 16) * 8;
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 200.0F);
        // 印の絵は北（上）を指す。向き（yaw）は南が 0・西が 90 なので、180 足して回す（右回り）
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(yaw + 180.0F));
        graphics.pose().scale(pulse, pulse, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.55F);
        graphics.blit(MAP_ICONS, -4, -3, u, v, 8, 8, 128, 128);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(MAP_ICONS, -4, -4, u, v, 8, 8, 128, 128);
        graphics.pose().popPose();
    }

    /** 北の印（地図の右上。上を指す三角と「北」） */
    private void compass(GuiGraphics graphics, int cx, int y) {
        for (int i = 0; i < 5; i++) {
            graphics.fill(cx - i - 1, y + i, cx + i + 2, y + i + 1, INK);
        }
        graphics.fill(cx - 1, y + 5, cx + 2, y + 8, INK);
        Component north = Component.translatable("screen.amemaru.town_map.north");
        graphics.drawString(font, north, cx + 1 - font.width(north) / 2, y + 9, INK & 0xFFFFFF, false);
    }
}
