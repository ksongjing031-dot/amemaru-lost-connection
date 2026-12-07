package jp.amemaru.lostconnection.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * エンディングのスタッフロール（12月7日。その19の3の2。Phase 0-A 17章・13章・22章）。下から上へ、ゆっくり流れる：
 * 題・この世界をつないだ人たち（称号の色の称号と名前、その人らしい一行）・寄付者の銘板・物語の人々・制作。流れ終わると、暗い画面に
 * 「リンク・コアの記録」が浮かび、一瞬だけ「∅」が浮かんで消える（伏線2）。Esc でとばせる（∅ は出ない）。
 */
public class CreditsScreen extends Screen {
    /** 流れる速さ（画面の点／秒）。 */
    private static final float SPEED = 26.0F;
    /** 流れ終わってからの「リンク・コアの記録」と「∅」（ミリ秒）。 */
    private static final long RECORD_MS = 3200L;
    private static final long ZERO_FROM = 1350L;
    private static final long ZERO_TO = 1700L;

    private record Row(Component text, float scale, int gap) {
    }

    private final List<Row> rows = new ArrayList<>();
    private final String record;
    private final String links;
    private long startedAt;
    private int contentHeight;
    private long scrollEndAt;

    public CreditsScreen(CompoundTag data) {
        super(Component.translatable("credits.amemaru.header"));
        rows.add(new Row(Component.literal(data.getString("header")).withStyle(Style.EMPTY.withColor(0xFFE6B0).withBold(true)), 2.0F, 40));
        section("credits.amemaru.section.people");
        for (Tag t : data.getList("people", Tag.TAG_COMPOUND)) {
            CompoundTag p = (CompoundTag) t;
            Component name = Component.literal(p.getString("name")).withStyle(Style.EMPTY.withColor(0xFFFFFF));
            Component line = name;
            if (!p.getString("title").isEmpty()) {
                line = Component.empty().append(Component.literal(p.getString("title"))
                        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(p.getInt("color"))).withBold(p.getBoolean("bold")))).append(name);
            }
            rows.add(new Row(line, 1.0F, 2));
            rows.add(new Row(Component.literal(p.getString("line")).withStyle(Style.EMPTY.withColor(0xA9B4C8)), 1.0F, 12));
        }
        list(data.getList("donors", Tag.TAG_COMPOUND), "credits.amemaru.section.donors");
        list(data.getList("cast", Tag.TAG_COMPOUND), "credits.amemaru.section.cast");
        list(data.getList("creators", Tag.TAG_COMPOUND), "credits.amemaru.section.creators");
        rows.add(new Row(Component.literal(data.getString("header")).withStyle(Style.EMPTY.withColor(0xFFE6B0)), 1.0F, 0));
        record = Component.translatable("credits.amemaru.record").getString();
        links = Component.translatable("credits.amemaru.record.links").getString();
    }

    private void section(String key) {
        rows.add(new Row(Component.empty(), 1.0F, 18));
        rows.add(new Row(Component.translatable(key).withStyle(Style.EMPTY.withColor(0xFFC868).withBold(true)), 1.3F, 14));
    }

    private void list(ListTag entries, String key) {
        if (entries.isEmpty()) {
            return;
        }
        section(key);
        for (Tag t : entries) {
            CompoundTag e = (CompoundTag) t;
            String line = e.getString("line");
            Component text = Component.literal(e.getString("name")).withStyle(Style.EMPTY.withColor(0xFFFFFF));
            if (!line.isEmpty()) {
                text = Component.literal(line + "　").withStyle(Style.EMPTY.withColor(0xA9B4C8)).append(text);
            }
            rows.add(new Row(text, 1.0F, 6));
        }
    }

    @Override
    protected void init() {
        if (startedAt == 0L) {
            startedAt = System.currentTimeMillis();
            int h = 0;
            for (Row row : rows) {
                h += Math.round(font.lineHeight * row.scale()) + row.gap();
            }
            contentHeight = h;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xF0050608);
        long now = System.currentTimeMillis();
        float elapsed = (now - startedAt) / 1000.0F;
        float top = height - elapsed * SPEED;
        if (top + contentHeight < -10.0F) {
            if (scrollEndAt == 0L) {
                scrollEndAt = now;
            }
            renderRecord(graphics, font, now - scrollEndAt);
            return;
        }
        float y = top;
        for (Row row : rows) {
            int lineH = Math.round(font.lineHeight * row.scale());
            if (y > -lineH && y < height) {
                graphics.pose().pushPose();
                graphics.pose().translate(width / 2.0F, y, 0.0F);
                graphics.pose().scale(row.scale(), row.scale(), 1.0F);
                int w = font.width(row.text());
                // 上と下のふちでは、うすく
                float edge = Mth.clamp(Math.min(y, height - y) / 40.0F, 0.0F, 1.0F);
                int alpha = Math.max(8, (int) (edge * 255.0F));
                graphics.drawString(font, row.text(), -w / 2, 0, (alpha << 24) | 0xFFFFFF, false);
                graphics.pose().popPose();
            }
            y += lineH + row.gap();
        }
        graphics.drawString(font, Component.translatable("credits.amemaru.skip"), 6, height - 12, 0x60FFFFFF, false);
    }

    /** 流れ終わったあと：リンク・コアの記録と、一瞬の「∅」。 */
    private void renderRecord(GuiGraphics graphics, Font font, long since) {
        if (since > RECORD_MS) {
            onClose();
            return;
        }
        float in = Mth.clamp(since / 600.0F, 0.0F, 1.0F);
        float out = Mth.clamp((RECORD_MS - since) / 600.0F, 0.0F, 1.0F);
        int a = (int) (in * out * 200.0F);
        int cy = height / 2;
        if (a > 4) {
            graphics.drawCenteredString(font, record, width / 2, cy - 28, (a << 24) | 0x9FB0C8);
            graphics.drawCenteredString(font, links, width / 2, cy - 14, (a << 24) | 0xC8D2E0);
        }
        if (since >= ZERO_FROM && since <= ZERO_TO) {
            // 記録の下に、一瞬だけ「∅」が浮かび、消える（わずかにちらつく）
            int flicker = (since / 60L) % 2L == 0L ? 0xE6E9F0 : 0xB8BDC8;
            graphics.pose().pushPose();
            graphics.pose().translate(width / 2.0F, cy + 6.0F, 0.0F);
            graphics.pose().scale(3.0F, 3.0F, 1.0F);
            String zero = "∅";
            graphics.drawString(font, zero, -font.width(zero) / 2, 0, 0xFF000000 | flicker, false);
            graphics.pose().popPose();
        }
    }
}
