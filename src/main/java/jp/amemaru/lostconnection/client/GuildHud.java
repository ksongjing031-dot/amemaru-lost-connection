package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.screen.UiStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;

/**
 * 受けているクエストの一覧（画面の右上。はじめの手引きが出ていれば、その下。Phase 6 その3）。
 * 掲示板で「追う」にしたクエストだけ出す。目標を果たしたものは緑、報告できるものには印を付ける。
 *
 * <p>12月12日（ご指示「GUIテキストの重なりが気になる」）：手引き → 階の欄 → この一覧の順に、右の列に重ならずに並べる
 * （{@link RightColumn}）。</p>
 *
 * <p>11月24日のご指示「全体的にUIがごちゃついている」：出すのは2つまで・1つの目標は3行まで（まだの目標を先に。残りは1行に
 * まとめる）にし、戦っている間（HPが減った・スキルを使ってから5秒・狙いを固定している間）はしまう。</p>
 */
public final class GuildHud {
    public static final IGuiOverlay OVERLAY = GuildHud::render;
    static final int WIDTH = 150;
    /** 最後に一覧を描いた時刻（上の「〇〇まで」の札を、一覧と重ならないように置くため。11月24日）。 */
    private static long lastShown;
    private static final int MAX_QUESTS = 2;
    /** 1つのクエストに出す目標の行の数。これより多いときは、まだの目標を先に（元の順で）出して、残りを1行にまとめる。 */
    private static final int MAX_LINES = 3;
    /** 戦いが終わってから、一覧を出し直すまで。 */
    private static final long COMBAT_HIDE_MILLIS = 5000L;

    private GuildHud() {
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        // 画面を開いているときは出さない（自動の確認の写真の、何も描かない画面のときだけは出す）
        if (minecraft.options.hideGui || minecraft.player == null
                || (minecraft.screen != null && !CiScreenshots.isHoldScreen(minecraft.screen))) {
            return;
        }
        List<CompoundTag> quests = ClientGuild.trackedQuests();
        // ボス戦の間と、知らせ（初撃破・物語など）が出ている間は出さない（重なって読めないため）
        // 12月10日（ご指示「戦闘中のUIが邪魔くさい」）：最終決戦の間も出さない（右の決戦の札に重なる）
        if (quests.isEmpty() || StoryHud.bossBarShown() || StoryHud.announcementShown()
                || ClientPlayerState.get().inCombat(COMBAT_HIDE_MILLIS) || CombatHud.engaged() || ClientFinale.running()) {
            return;
        }
        Font font = minecraft.font;
        lastShown = net.minecraft.Util.getMillis();
        // 12月10日：画面が狭いほど小さく描く（はじめの手引きと同じ倍率）
        float scale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, scale);
        try {
            // 12月12日（ご指示「GUIテキストの重なりが気になる」）：手引きの下に階の欄（天門の灯など）が出ていれば、さらにその下に並べる。
            // 下の HUD（ホットバー・HP・スキルの欄）にかかるクエストは出さない（RightColumn）
            int reserved = Math.max(64, Math.max(AmemaruHud.reservedHeight(), SkillHud.reservedHeight()) + 8);
            drawQuests(graphics, font, quests, CombatHud.virtual(width, scale), Math.round(RightColumn.questTop() / scale),
                    CombatHud.virtual(height - reserved, scale));
        } finally {
            CombatHud.end(graphics);
        }
    }

    private static void drawQuests(GuiGraphics graphics, Font font, List<CompoundTag> quests, int width, int top, int bottom) {
        int x = width - WIDTH - 6;
        int y = Math.max(6, top);
        int shown = 0;
        for (CompoundTag quest : quests) {
            if (shown++ >= MAX_QUESTS) {
                break;
            }
            List<CompoundTag> objectives = new ArrayList<>();
            for (Tag tag : quest.getList("objectives", Tag.TAG_COMPOUND)) {
                objectives.add((CompoundTag) tag);
            }
            int moreLeft = 0;
            int moreDone = 0;
            if (objectives.size() > MAX_LINES) {
                List<CompoundTag> visible = new ArrayList<>();
                for (CompoundTag o : objectives) {
                    if (complete(o)) {
                        moreDone++;
                    } else if (visible.size() < MAX_LINES - 1) {
                        visible.add(o);
                    } else {
                        moreLeft++;
                    }
                }
                objectives = visible;
            }
            boolean summary = moreLeft + moreDone > 0;
            boolean done = quest.getBoolean("done");
            int h = 15 + (objectives.size() + (summary ? 1 : 0)) * 10 + (done ? 10 : 0);
            if (y + h > bottom) {
                break;
            }
            graphics.fill(x, y, x + WIDTH, y + h, 0x900B1022);
            graphics.fill(x, y, x + 1, y + h, done ? 0xFF9CFFB0 : 0xFFE8C15A);
            graphics.drawString(font, UiStyle.clip(font, quest.getString("name"), WIDTH - 10), x + 6, y + 4,
                    done ? 0xFF9CFFB0 : 0xFFFFF2A8, false);
            int line = y + 15;
            for (CompoundTag o : objectives) {
                int count = o.getInt("count");
                int max = o.getInt("max");
                boolean complete = complete(o);
                Component text = objectiveText(o);
                String progress = max > 1 ? " " + Math.min(count, max) + "/" + max : complete ? " ✓" : "";
                String body = UiStyle.clip(font, text.getString(), WIDTH - 12 - font.width(progress));
                graphics.drawString(font, (complete ? "◆ " : "◇ ") + body, x + 6, line, complete ? 0xFF9CFFB0 : 0xFFFFFFFF, false);
                graphics.drawString(font, progress, x + WIDTH - 4 - font.width(progress), line, complete ? 0xFF9CFFB0 : 0xFFBFEFFF, false);
                line += 10;
            }
            if (summary) {
                Component more = moreLeft > 0 && moreDone > 0 ? Component.translatable("hud.amemaru.quest.more_done", moreLeft, moreDone)
                        : moreLeft > 0 ? Component.translatable("hud.amemaru.quest.more", moreLeft)
                        : Component.translatable("hud.amemaru.quest.done_count", moreDone);
                graphics.drawString(font, UiStyle.clip(font, more.getString(), WIDTH - 10), x + 6, line, UiStyle.TEXT_DIM, false);
                line += 10;
            }
            if (done) {
                String report = quest.getString("report");
                Component where = report.isEmpty() ? Component.translatable("hud.amemaru.quest.report_board")
                        : Component.translatable("hud.amemaru.quest.report_npc", report);
                graphics.drawString(font, UiStyle.clip(font, where.getString(), WIDTH - 10), x + 6, line, 0xFF9CFFB0, false);
            }
            y += h + 3;
        }
    }

    /** 一覧を出しているか（さっき描いたか）。 */
    public static boolean shownRecently() {
        return net.minecraft.Util.getMillis() - lastShown < 250L;
    }

    private static boolean complete(CompoundTag objective) {
        return objective.getInt("count") >= objective.getInt("max");
    }

    /** 目標の文（サーバーで作った文を、JSON から戻す）。 */
    public static Component objectiveText(CompoundTag objective) {
        try {
            Component text = Component.Serializer.fromJson(objective.getString("text"));
            return text == null ? Component.empty() : text;
        } catch (RuntimeException e) {
            return Component.literal(objective.getString("text"));
        }
    }
}
