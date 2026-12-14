package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.screen.UiStyle;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.network.s2c.WorldStateS2C;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

/**
 * 物語と進行の画面の表示（Phase 5）：
 * <ul>
 *   <li>暗転（演出・オープニングの準備待ち）</li>
 *   <li>章題・階の名前（画面の真ん中）、字幕（画面の下）、石柱の古代文字（古代の文字から読める字に変わる）、戦い方の手がかり</li>
 *   <li>知らせの帯（階がひらいた・日が進んだ・予告）と、予告のカウントダウン（画面の上）</li>
 *   <li>はじめの手引き（画面の右上：今することと、行き先の向きと距離）</li>
 * </ul>
 */
public final class StoryHud {
    public static final IGuiOverlay OVERLAY = StoryHud::render;
    private static final Style ALT = Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("alt"));
    private static final String GLYPHS = "abcdefghijklmnopqrstuvwxyz";

    private StoryHud() {
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        // 暗転
        float fade = ScenePlayer.isActive() ? ScenePlayer.fade(partialTick) : 0.0F;
        if (ClientStory.openingPending() && !ScenePlayer.isActive()) {
            fade = 1.0F;
        }
        if (fade > 0.001F) {
            int a = Mth.clamp(Math.round(fade * 255.0F), 0, 255);
            graphics.fill(0, 0, width, height, (a << 24) | ScenePlayer.fadeColor());
        }
        if (ClientStory.openingPending() && !ScenePlayer.isActive()) {
            // 準備を待っている間：まわりが読み込めるまで、真っ暗のまま小さく知らせる
            Component wait = Component.translatable("hud.amemaru.story.waiting");
            int alpha = (int) (128 + 100 * Math.sin(Util.getMillis() / 400.0));
            graphics.drawString(font, wait, (width - font.width(wait)) / 2, height / 2 + 30, (alpha << 24) | 0x9AA6BF, false);
            return;
        }
        boolean hud = !ScenePlayer.hideHud();
        // 12月14日：とばせる場面（2回目からの最終決戦のエンディング）なら、右上に「Esc：とばす」
        if (ScenePlayer.skippable()) {
            Component skip = Component.translatable("hud.amemaru.story.skip");
            int alpha = (int) (150 + 70 * Math.sin(Util.getMillis() / 500.0));
            graphics.drawString(font, skip, width - font.width(skip) - 8, 8, (alpha << 24) | 0xE8ECF8, true);
        }
        subtitleBottom = 0;
        for (ClientStory.ShownText text : ClientStory.texts()) {
            switch (text.kind()) {
                case TITLE -> renderTitle(graphics, font, text, width, height);
                case SUBTITLE -> renderSubtitle(graphics, font, text, width, height);
                case ANCIENT -> renderAncient(graphics, font, text, width, height);
                case TIP -> renderTip(graphics, font, text, width);
            }
        }
        if (!hud) {
            return;
        }
        renderAnnouncements(graphics, font, width, height);
        renderBossCast(graphics, font, width, partialTick);
        renderBossStatus(graphics, font, width);
        renderCountdowns(graphics, font, width);
        renderGuide(graphics, font, width, minecraft);
    }

    /** 出てから消えるまでの濃さ（はじめと終わりを、ふわっと）。 */
    private static float alpha(ClientStory.ShownText text, float in, float out) {
        float age = text.age();
        float total = text.durationMillis() / 1000.0F;
        return Mth.clamp(Math.min(age / in, (total - age) / out), 0.0F, 1.0F);
    }

    private static int color(float alpha, int rgb) {
        return (Math.max(4, Math.round(alpha * 255.0F)) << 24) | (rgb & 0xFFFFFF);
    }

    private static void renderTitle(GuiGraphics graphics, Font font, ClientStory.ShownText text, int width, int height) {
        float a = alpha(text, 0.8F, 1.0F);
        if (a <= 0.02F) {
            return;
        }
        int y = height / 2 - 40;
        // 12月10日：戦闘中の大きな字は、画面が狭いほど小さく、少し上に（真ん中の戦いの場をふさがないように）
        float big = 2.2F;
        if (CombatHud.compactText()) {
            big *= CombatHud.panelScale(height);
            y = Math.round(height * 0.28F);
        }
        if (!text.speaker().isEmpty()) {
            graphics.drawString(font, text.speaker(), (width - font.width(text.speaker())) / 2, y - 16, color(a, 0xBFEFFF), true);
        }
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2.0F, y, 0.0F);
        graphics.pose().scale(big, big, 1.0F);
        graphics.drawString(font, text.text(), -font.width(text.text()) / 2, 0, color(a, 0xFFFFFF), true);
        graphics.pose().popPose();
        int lineW = Math.round((font.width(text.text()) * big + 40) * Math.min(1.0F, text.age() / 0.8F));
        int under = Math.round(font.lineHeight * big) + 4;
        graphics.fill(width / 2 - lineW / 2, y + under, width / 2 + lineW / 2, y + under + 1, color(a * 0.7F, 0x8FD3FF));
    }

    private static void renderSubtitle(GuiGraphics graphics, Font font, ClientStory.ShownText text, int width, int height) {
        float a = alpha(text, 0.3F, 0.5F);
        if (a <= 0.02F) {
            return;
        }
        // 12月10日（ご指示「戦闘中のUIが邪魔くさい」【補完】）：戦闘中の声（NULL の台詞など）は、画面の下の真ん中（足もとの予兆の上）を
        // ふさがないよう、上の札（ボスの帯・技の名前・様子）の下に、小さな一行の札で出す
        if (CombatHud.compactText()) {
            renderSubtitleStrip(graphics, font, text, width, height, a);
            return;
        }
        boolean core = "？？？".equals(text.speaker());
        List<String> lines = UiStyle.wrap(font, text.text(), Math.min(width - 60, 320));
        int h = lines.size() * 11 + 6;
        int y = height - 78 - h;
        int w = 0;
        for (String line : lines) {
            w = Math.max(w, font.width(line));
        }
        int x = (width - w) / 2;
        graphics.fill(x - 10, y - 4, x + w + 10, y + h, color(a * 0.55F, 0x000000));
        if (!text.speaker().isEmpty()) {
            graphics.drawString(font, text.speaker(), x - 6, y - 15, color(a, core ? 0xCFF5FF : 0xBFEFFF), true);
        }
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            // 大結晶の声は、ゆれる淡い光の字
            int rgb = core ? (0xCFF5FF ^ ((int) (Math.sin(Util.getMillis() / 120.0 + i) * 8) & 0x0F)) : 0xFFFFFF;
            graphics.drawString(font, line, (width - font.width(line)) / 2, y + 2 + i * 11, color(a, rgb), true);
        }
    }

    /** 戦闘中の声の札（上の真ん中。ボスの帯・技の名前・様子の下）。 */
    private static void renderSubtitleStrip(GuiGraphics graphics, Font font, ClientStory.ShownText text, int width, int height, float a) {
        float scale = CombatHud.panelScale(height) * 0.9F;
        int vw = CombatHud.virtual(width, scale);
        String line = text.speaker().isEmpty() ? text.text() : text.speaker() + "「" + text.text() + "」";
        List<String> lines = UiStyle.wrap(font, line, Math.min(vw - 40, 300));
        int w = 0;
        for (String one : lines) {
            w = Math.max(w, font.width(one));
        }
        int top = Math.max(4, Math.max(bossBarShown() ? bossBottom : 0, castBottom) + 3);
        int x = (vw - w) / 2;
        int y = Math.round(top / scale);
        CombatHud.begin(graphics, scale);
        try {
            graphics.fill(x - 6, y - 2, x + w + 6, y + lines.size() * 10 + 1, color(a * 0.6F, 0x000000));
            for (int i = 0; i < lines.size(); i++) {
                graphics.drawString(font, lines.get(i), (vw - font.width(lines.get(i))) / 2, y + i * 10, color(a, 0xE8ECF8), true);
            }
        } finally {
            CombatHud.end(graphics);
        }
        subtitleBottom = Math.round((y + lines.size() * 10 + 1) * scale);
    }

    /** 戦闘中の声の札の下の端（出していなければ 0。上の知らせは、その下に出す）。 */
    private static int subtitleBottom;

    private static void renderAncient(GuiGraphics graphics, Font font, ClientStory.ShownText text, int width, int height) {
        float a = alpha(text, 0.4F, 0.8F);
        if (a <= 0.02F) {
            return;
        }
        // 11月24日：長い文（4階の壁画の歴史・5階の守護者の記録核など）は、画面の幅に合わせて折り返す
        // （前は1行のままで、画面の左右からはみ出して読めなかった）
        float scale = 1.4F;
        int lineH = 15;
        List<String> lines = UiStyle.wrap(font, text.text(), Math.max(80, (int) ((width - 60) / scale)));
        int y = height / 2 + 24;
        // 11月30日：4行ほどの長い文（1階の古い祈り場の覚え書きなど）は、下の知らせ（アクションバー。「コネクション +5」など）と
        // HP・MP の帯にかからないよう、上へずらす（2行までは、ほぼ今までの所）
        int bottom = y - 2 + (lines.size() - 1) * lineH + Math.round(font.lineHeight * scale);
        int limit = height - 72;
        if (bottom > limit) {
            y = Math.max(30, y - (bottom - limit));
        }
        if (!text.speaker().isEmpty()) {
            graphics.drawString(font, text.speaker(), (width - font.width(text.speaker())) / 2, y - 14, color(a * 0.8F, 0x9CFFB0), true);
        }
        // はじめの1.2秒は古代の文字。そのあと、大結晶の仲立ちで読める字に変わる
        float morph = Mth.clamp((text.age() - 0.9F) / 0.6F, 0.0F, 1.0F);
        if (morph < 1.0F) {
            for (int line = 0; line < lines.size(); line++) {
                StringBuilder glyphs = new StringBuilder();
                int n = Math.max(6, lines.get(line).length() * 2);
                long seed = text.start() + line * 977L;
                for (int i = 0; i < n; i++) {
                    glyphs.append(GLYPHS.charAt((int) Math.abs((seed * 31 + i * 7919L) % GLYPHS.length())));
                }
                Component alt = Component.literal(glyphs.toString()).withStyle(ALT);
                graphics.drawString(font, alt, (width - font.width(alt)) / 2, y + line * lineH, color(a * (1.0F - morph), 0x9CFFB0), true);
            }
        }
        if (morph > 0.0F) {
            for (int line = 0; line < lines.size(); line++) {
                String one = lines.get(line);
                graphics.pose().pushPose();
                graphics.pose().translate(width / 2.0F, y - 2 + line * lineH, 0.0F);
                graphics.pose().scale(scale, scale, 1.0F);
                graphics.drawString(font, one, -font.width(one) / 2, 0, color(a * morph, 0xE8FFF0), true);
                graphics.pose().popPose();
            }
        }
    }

    private static void renderTip(GuiGraphics graphics, Font font, ClientStory.ShownText text, int width) {
        // ボスのはじまりの名前が出ている間は出さない（名前が消えてから。BossFx が手がかりの時計を止めている）
        if (BossFx.introActive()) {
            return;
        }
        float a = alpha(text, 0.3F, 0.6F);
        if (a <= 0.02F) {
            return;
        }
        // 11月24日のご指示「UIがごちゃついている」：戦いの場の真ん中をふさがないよう、左上（パーティの枠の下）に寄せた
        int w = Math.min(200, Math.max(140, width / 2 - 20));
        List<String> lines = UiStyle.wrap(font, text.text(), w - 16);
        int h = 16 + lines.size() * 10;
        int x = 6;
        int y = Math.max(6, PartyHud.bottom() + 4);
        // 上の真ん中の札（ボスの帯・技の名前・ボスの様子・「〇〇まで」）は、小さな画面では左のはしまで広がるので、その下に出す
        // （11月24日（2回目）：4階のボス戦で、手がかりがボスの様子の札と重なっていた）。下の端は前の絵のもの（この後で描く）
        if (bossBarShown()) {
            y = Math.max(y, Math.max(bossBottom, castBottom) + 4);
        }
        if (countdownBottom > 0) {
            y = Math.max(y, countdownBottom + 4);
        }
        graphics.fill(x, y, x + w, y + h, color(a * 0.75F, 0x0B1022));
        graphics.fill(x, y, x + w, y + 1, color(a, 0xFFF2A8));
        graphics.drawString(font, Component.translatable("hud.amemaru.story.tip"), x + 6, y + 4, color(a, 0xFFF2A8), false);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x + 10, y + 15 + i * 10, color(a, 0xFFFFFF), false);
        }
    }

    /**
     * 知らせ（初撃破・物語など）が出ているか。11月24日：右上のクエストの一覧と重なって読めなかったので、出ている間は一覧をしまう
     * （{@link GuildHud}）。
     */
    public static boolean announcementShown() {
        long now = Util.getMillis();
        for (ClientStory.ShownAnnouncement shown : ClientStory.announcements()) {
            if (now - shown.start() < ClientStory.ANNOUNCE_MILLIS) {
                return true;
            }
        }
        return false;
    }

    private static void renderAnnouncements(GuiGraphics graphics, Font font, int width, int height) {
        // 12月10日（ご指示「戦闘中のUIが邪魔くさい」【補完】）：戦闘中は、上の札（ボスの帯・技の名前・様子・声）の下に、小さく
        // （同じ知らせは、チャットにも残る）
        boolean compact = CombatHud.compactText();
        float scale = compact ? CombatHud.panelScale(height) * 0.85F : 1.0F;
        int vw = CombatHud.virtual(width, scale);
        int top = compact ? Math.max(28, Math.max(Math.max(bossBarShown() ? bossBottom : 0, castBottom), subtitleBottom) + 4) : 28;
        CombatHud.begin(graphics, scale);
        try {
            drawAnnouncements(graphics, font, vw, Math.round(top / scale), compact);
        } finally {
            CombatHud.end(graphics);
        }
    }

    private static void drawAnnouncements(GuiGraphics graphics, Font font, int width, int top, boolean compact) {
        List<ClientStory.ShownAnnouncement> list = ClientStory.announcements();
        int y = top;
        int shownCount = 0;
        for (ClientStory.ShownAnnouncement shown : list) {
            long age = Util.getMillis() - shown.start();
            float a = Mth.clamp(Math.min(age / 300.0F, (ClientStory.ANNOUNCE_MILLIS - age) / 800.0F), 0.0F, 1.0F);
            if (a <= 0.02F) {
                continue;
            }
            // 戦闘中は、新しい2つまで
            if (compact && ++shownCount > 2) {
                break;
            }
            AnnouncementS2C.Kind kind = shown.kind();
            Component label = Component.translatable(kind.labelKey());
            List<String> lines = UiStyle.wrap(font, shown.text(), Math.min(width - 80, 300));
            int w = 0;
            for (String line : lines) {
                w = Math.max(w, font.width(line));
            }
            w = Math.max(w, font.width(label)) + 24;
            int h = 14 + lines.size() * 10 + 4;
            int x = (width - w) / 2;
            graphics.fill(x, y, x + w, y + h, color(a * 0.8F, 0x0B1022));
            graphics.fill(x, y, x + w, y + 1, color(a, kind.color()));
            graphics.fill(x, y + h - 1, x + w, y + h, color(a, kind.color()));
            graphics.drawString(font, label, (width - font.width(label)) / 2, y + 3, color(a, kind.color()), false);
            for (int i = 0; i < lines.size(); i++) {
                graphics.drawString(font, lines.get(i), (width - font.width(lines.get(i))) / 2, y + 14 + i * 10, color(a, 0xFFFFFF), true);
            }
            y += h + 4;
        }
    }

    private static void renderCountdowns(GuiGraphics graphics, Font font, int width) {
        WorldStateS2C world = ClientStory.world();
        countdownBottom = 0;
        // 11月24日のご指示「UIがごちゃついている」：戦っている間とボス戦の間は出さない
        if (ClientPlayerState.get().inCombat(5000L) || bossBarShown()) {
            return;
        }
        // 右上の手引き・クエストの一覧と重ならないよう、出ているときは、その左の幅の中のまん中に出す
        float side = CombatHud.panelScale(Minecraft.getInstance().getWindow().getGuiScaledHeight());
        // 12月12日：階の欄（幅が一覧より広いものがある）が出ていれば、その幅もよける（RightColumn）
        int right = guideBottom > 0 || GuildHud.shownRecently() || RightColumn.floorShownRecently()
                ? width - Math.round((RightColumn.width(GuildHud.WIDTH) + 12) * side) : width;
        int y = 4;
        // ボスのHPの帯が出ているときは、その下に出す（ボスの技の名前が出ていれば、さらにその下）
        if (System.currentTimeMillis() - bossSeen < 250L) {
            y = Math.max(y, bossBottom + 2);
        }
        if (castBottom > 0) {
            y = Math.max(y, castBottom + 2);
        }
        for (WorldStateS2C.Countdown countdown : world.countdowns()) {
            long left = ClientStory.remaining(countdown) / 1000L;
            String text = Component.translatable("hud.amemaru.story.countdown", countdown.text(),
                    String.format(java.util.Locale.ROOT, "%d:%02d", left / 60, left % 60)).getString();
            text = UiStyle.clip(font, text, Math.max(40, right - 18));
            int w = font.width(text) + 12;
            int x = w <= right - 12 && (width - w) / 2 + w <= right ? (width - w) / 2 : Math.max(6, (right - w) / 2);
            graphics.fill(x, y, x + w, y + 12, 0xB00B1022);
            graphics.drawString(font, text, x + 6, y + 2, 0xFFFFE9A8, false);
            countdownBottom = y + 12;
            y += 14;
        }
    }

    /** ボスの技の名前の札の下の端（出していなければ 0）。 */
    private static int castBottom;

    /**
     * ボスの技の名前（ボスのHPの帯の下。11月24日「ボスの攻撃がわかりづらい」）。いちばん近いボスが技を出し始めたら、
     * 「▶ 枝の薙ぎ払い」のように出し、下の細い帯で、当たるまでの残りを見せる。赤はよける技、青はみんなで受ける一撃。
     */
    private static void renderBossCast(GuiGraphics graphics, Font font, int width, float partialTick) {
        castBottom = 0;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        // 11月25日（8階）：ボスの「静寂の帳」の間は、技の名前（予兆の表示）も出ない
        if (LakeSoundFilter.deepSilence()) {
            return;
        }
        jp.amemaru.lostconnection.enemy.boss.AmemaruBoss boss = null;
        double best = 48.0 * 48.0;
        for (net.minecraft.world.entity.Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof jp.amemaru.lostconnection.enemy.boss.AmemaruBoss candidate && candidate.isAlive()
                    && !candidate.cast().isEmpty()) {
                double d = candidate.distanceToSqr(minecraft.player);
                if (d < best) {
                    best = d;
                    boss = candidate;
                }
            }
        }
        if (boss == null) {
            return;
        }
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType());
        String key = "cast." + id.getNamespace() + "." + id.getPath() + "." + boss.cast();
        if (!net.minecraft.client.resources.language.I18n.exists(key)) {
            return;
        }
        boolean share = "share".equals(boss.cast());
        int accent = share ? 0x48C8FF : 0xFF6A5A;
        String text = "\u25B6 " + net.minecraft.client.resources.language.I18n.get(key);
        int w = font.width(text) + 16;
        int x = (width - w) / 2;
        int y = System.currentTimeMillis() - bossSeen < 250L ? bossBottom + 2 : 4;
        graphics.fill(x, y, x + w, y + 15, 0xC80B1022);
        graphics.fill(x, y, x + 2, y + 15, 0xFF000000 | accent);
        graphics.drawString(font, text, x + 8, y + 3, 0xFF000000 | (share ? 0xC8F0FF : 0xFFDCD4), false);
        float progress = castProgress(minecraft, boss, share, partialTick);
        if (progress >= 0.0F) {
            int bar = Math.round((w - 4) * (1.0F - progress));
            graphics.fill(x + 2, y + 13, x + 2 + bar, y + 15, 0xFF000000 | accent);
        }
        castBottom = y + 15;
    }

    /**
     * ボスの今の様子（技の名前の下。Phase 8 その2：3階のボスの「炉心は水の中」「炉心がむき出し！ あと 18 秒」）。
     * 金色は攻めどき、灰色は守りの固いとき。{@code castBottom} を、この札の下の端にする（「〇〇まで」の札をその下に出す）。
     */
    private static void renderBossStatus(GuiGraphics graphics, Font font, int width) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        jp.amemaru.lostconnection.enemy.boss.AmemaruBoss boss = null;
        double best = 48.0 * 48.0;
        for (net.minecraft.world.entity.Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof jp.amemaru.lostconnection.enemy.boss.AmemaruBoss candidate && candidate.isAlive()
                    && !candidate.status().isEmpty()) {
                double d = candidate.distanceToSqr(minecraft.player);
                if (d < best) {
                    best = d;
                    boss = candidate;
                }
            }
        }
        if (boss == null) {
            return;
        }
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType());
        boolean good = boss.status().startsWith("open");
        int accent = good ? 0xF2C94C : 0x8FA3B8;
        String text;
        if (boss.status().startsWith("song:")) {
            // 11月24日（4階のボス）：歌った音の並び（白 → 青 → 金 …）。歌っている間だけ出る
            StringBuilder notes = new StringBuilder();
            for (String note : boss.status().substring(5).split(",")) {
                if (notes.length() > 0) {
                    notes.append(" \u2192 ");
                }
                notes.append(net.minecraft.client.resources.language.I18n.get("status.amemaru.note." + note));
            }
            accent = 0xC8A8FF;
            text = "\u266A " + net.minecraft.client.resources.language.I18n.get("status." + id.getNamespace() + "." + id.getPath() + ".song",
                    notes.toString());
        } else {
            // 11月25日：「様子:数,数」で、秒のほかの数も文に入れる（%1$s が残りの秒、%2$s から先が数）
            String status = boss.status();
            Object[] args = {boss.statusSeconds()};
            int colon = status.indexOf(':');
            if (colon > 0) {
                String[] extra = status.substring(colon + 1).split(",");
                args = new Object[extra.length + 1];
                args[0] = boss.statusSeconds();
                System.arraycopy(extra, 0, args, 1, extra.length);
                status = status.substring(0, colon);
            }
            String key = "status." + id.getNamespace() + "." + id.getPath() + "." + status;
            if (!net.minecraft.client.resources.language.I18n.exists(key)) {
                return;
            }
            text = (good ? "\u25C6 " : "\u25C7 ") + net.minecraft.client.resources.language.I18n.get(key, args);
        }
        // 長い文は、画面の幅に合わせて折り返す（小さな画面でも、右のはしの欄と重ならない）
        List<String> lines = UiStyle.wrap(font, text, Math.max(120, Math.min(360, width - 40)));
        int w = 0;
        for (String line : lines) {
            w = Math.max(w, font.width(line));
        }
        w += 16;
        int h = 3 + lines.size() * 10;
        int x = (width - w) / 2;
        int y = castBottom > 0 ? castBottom + 2 : System.currentTimeMillis() - bossSeen < 250L ? bossBottom + 2 : 4;
        graphics.fill(x, y, x + w, y + h, 0xC80B1022);
        graphics.fill(x, y, x + 2, y + h, 0xFF000000 | accent);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x + 8, y + 3 + i * 10, 0xFF000000 | (good ? 0xFFF0C0 : 0xD8E2EC), false);
        }
        castBottom = y + h;
    }

    /** 技が当たるまでの進み（0〜1。分からなければ -1）。地面の印か、ボスの予兆から。 */
    private static float castProgress(Minecraft minecraft, jp.amemaru.lostconnection.enemy.boss.AmemaruBoss boss, boolean share,
                                      float partialTick) {
        if (share) {
            jp.amemaru.lostconnection.entity.GroundMarker nearest = null;
            double best = 48.0 * 48.0;
            for (net.minecraft.world.entity.Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof jp.amemaru.lostconnection.entity.GroundMarker marker
                        && marker.kind() == jp.amemaru.lostconnection.entity.GroundMarker.KIND_SHARE) {
                    double d = marker.distanceToSqr(boss);
                    if (d < best) {
                        best = d;
                        nearest = marker;
                    }
                }
            }
            return nearest == null ? -1.0F : nearest.progress(partialTick);
        }
        if (boss.telegraph() != jp.amemaru.lostconnection.enemy.AmemaruMob.TELEGRAPH_NONE && boss.telegraphTicks() > 0) {
            return Mth.clamp(boss.telegraphAge(partialTick) / boss.telegraphTicks(), 0.0F, 1.0F);
        }
        return -1.0F;
    }

    /** ボスのHPの帯の下の端と、最後に描いた時刻（{@link ClientForgeEvents#onBossBar}）。 */
    private static int bossBottom;
    private static long bossSeen;

    /**
     * ボスの帯が出ているか（いま出ているか、出たばかり）。ボスと戦っている間は、ギルドのクエストの一覧を出さない
     * （画面の上がボスの帯・技の名前・状態・手がかりでいっぱいになり、小さな画面では重なるため。Phase 8 その2）。
     */
    public static boolean bossBarShown() {
        return System.currentTimeMillis() - bossSeen < 1500L;
    }

    /** ボスのHPの帯を1本描いた（{@code bottom}：その帯の下の端）。同じ絵の中の帯は、いちばん下のものを覚える。 */
    public static void noteBossBar(int bottom) {
        long now = System.currentTimeMillis();
        bossBottom = now - bossSeen > 50L ? bottom : Math.max(bossBottom, bottom);
        bossSeen = now;
    }

    /** 上の真ん中の「〇〇まで」の札の下の端（出していなければ 0。釣り大会の札を、その下に出すため。Phase 7 その2） */
    private static int countdownBottom;

    public static int countdownBottom() {
        return countdownBottom;
    }

    /** はじめの手引きの下の端（出していなければ 0。ギルドのクエストの一覧を、その下に出すため。Phase 6 その3） */
    private static int guideBottom;

    public static int guideBottom() {
        return guideBottom;
    }

    private static void renderGuide(GuiGraphics graphics, Font font, int width, Minecraft minecraft) {
        guideBottom = 0;
        var story = ClientStory.story();
        if (story.guideIndex() < 0 || story.guideText().isEmpty()
                || minecraft.screen instanceof jp.amemaru.lostconnection.client.screen.DialogueScreen
                // 11月25日：ボス戦の間はしまう（ボスのHPの帯の下の、技の名前と残りの帯に重なっていた）
                || !BossFx.currentBoss().isEmpty()
                // 12月10日（ご指示「戦闘中のUIが邪魔くさい」）：戦闘中と、最終決戦の間もしまう（右の決戦の札に重なっていた）
                || CombatHud.engaged() || ClientFinale.running()) {
            return;
        }
        // 12月10日：画面が狭いほど小さく描く
        float scale = CombatHud.panelScale(minecraft.getWindow().getGuiScaledHeight());
        CombatHud.begin(graphics, scale);
        try {
            drawGuide(graphics, font, CombatHud.virtual(width, scale), minecraft, story, scale);
        } finally {
            CombatHud.end(graphics);
        }
    }

    private static void drawGuide(GuiGraphics graphics, Font font, int width, Minecraft minecraft,
                                  jp.amemaru.lostconnection.network.s2c.SyncStoryS2C story, float scale) {
        int w = 150;
        List<String> lines = UiStyle.wrap(font, story.guideText(), w - 12);
        Vec3 target = ClientStory.guideTarget();
        int h = 16 + lines.size() * 10 + (target != null ? 12 : 0);
        int x = width - w - 6;
        int y = 6;
        guideBottom = Math.round((y + h) * scale);
        graphics.fill(x, y, x + w, y + h, 0xA00B1022);
        graphics.fill(x, y, x + 1, y + h, 0xFF8FD3FF);
        graphics.drawString(font, Component.translatable("hud.amemaru.story.guide", story.guideIndex() + 1, story.guideTotal()), x + 6, y + 4,
                0xFFBFEFFF, false);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x + 6, y + 15 + i * 10, 0xFFFFFFFF, false);
        }
        if (target != null && minecraft.player != null) {
            Vec3 d = target.subtract(minecraft.player.position());
            double distance = Math.sqrt(d.x * d.x + d.z * d.z);
            float yaw = (float) (Mth.atan2(d.z, d.x) * (180.0 / Math.PI)) - 90.0F;
            float rel = Mth.wrapDegrees(yaw - minecraft.player.getYRot());
            String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
            int sector = Math.floorMod(Math.round(rel / 45.0F), 8);
            String arrow = distance < 3.0 ? "●" : arrows[sector];
            graphics.drawString(font, arrow + " " + Math.round(distance) + "m", x + 6, y + 15 + lines.size() * 10, 0xFFFFF2A8, false);
        }
    }
}
