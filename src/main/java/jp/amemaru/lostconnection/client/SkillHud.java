package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.systems.RenderSystem;
import jp.amemaru.lostconnection.core.config.ClientConfig;
import jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.Locale;

/**
 * スキルのHUD：ホットバーの左の六角のスキル枠6つ（蜂の巣の形）、専用ゲージ、詠唱のバー、連携の大きな文字。
 *
 * <pre>
 *   誓気 ━━━━━━━━ 45
 *   ⬡R ⬡G ⬡V
 *     ⬡Z ⬡X ⬡C        [ HP ]⬡[ MP ]
 *                     [ ホットバー ]
 * </pre>
 *
 * <p>枠には、アイコン・キー・クールダウン（影と残りの秒）を出す。MPやゲージが足りないと青く沈み、使えるようになった瞬間に光る。
 * 詠唱中・溜め中の枠は金のふちになり、画面の中央の少し下に詠唱のバー（溜めのときは溜めのバー）が出る。
 * 溜めきると、バーが白く脈を打ち「最大！」と出る。</p>
 */
public final class SkillHud {
    public static final IGuiOverlay OVERLAY = SkillHud::render;

    private static final ResourceLocation TEXTURE = SkillHudArt.TEXTURE;
    private static final int TEX = SkillHudArt.TEX_SIZE;
    private static final int STEP_X = 25;
    private static final int ROW_OFFSET = 12;
    private static final int ROW_Y = 22;
    private static final int BLOCK_W = ROW_OFFSET + 2 * STEP_X + SkillHudArt.HEX_W;
    private static final int BLOCK_H = ROW_Y + SkillHudArt.HEX_H;
    private static final int GAP_FROM_HOTBAR = 36;
    private static final long FLASH_MS = 350;

    private static final long[] READY_AT = new long[6];
    private static final boolean[] WAS_COOLING = new boolean[6];

    private SkillHud() {
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientPlayerState state = ClientPlayerState.get();
        if (player == null || minecraft.options.hideGui || player.isSpectator() || !state.hasData()) {
            return;
        }
        Font font = minecraft.font;
        CombatTextRenderer.renderBanner(graphics, font, screenWidth, screenHeight);
        if (!state.hasJob()) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        RenderSystem.enableBlend();
        int baseX = blockX(screenWidth);
        int baseY = screenHeight - BLOCK_H - 2;
        long now = Util.getMillis();
        boolean altMode = ClientConfig.skillControl() == ClientConfig.SkillControl.HOTBAR_ALT;
        boolean altHeld = altMode && SkillInput.altDown(minecraft);

        for (int slot = 0; slot < 6; slot++) {
            int x = baseX + (slot < 3 ? slot * STEP_X : ROW_OFFSET + (slot - 3) * STEP_X);
            int y = baseY + (slot < 3 ? 0 : ROW_Y);
            drawSlot(graphics, font, state, slot, x, y, now, altMode, altHeld, partialTick);
        }
        // 11月28日：ユニーク武器の固有スキル（持っているときだけ、上の段の右どなりに武器の色の枠で出す）
        drawUnique(graphics, font, state, player, baseX + 3 * STEP_X, baseY, now, partialTick);
        drawGauge(graphics, font, state, baseX, baseY);
        drawCastBar(graphics, font, state, screenWidth, screenHeight, partialTick);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** スキル枠のかたまりの左端（狭い画面では左に寄せる）。 */
    private static int blockX(int screenWidth) {
        return Math.max(2, screenWidth / 2 - 91 - GAP_FROM_HOTBAR - BLOCK_W);
    }

    private static void drawSlot(GuiGraphics graphics, Font font, ClientPlayerState state, int slot, int x, int y, long now,
                                 boolean altMode, boolean altHeld, float partialTick) {
        // 文字（キーの名前・秒）を描くと、半透明の混ぜ合わせが切れる。枠ごとに、絵を描く前につけ直す
        blend();
        int skillIndex = state.loadout(slot);
        SyncDefinitionsS2C.SkillInfo skill = ClientDefinitions.get().skill(skillIndex);
        if (altHeld) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.8F);
            graphics.blit(TEXTURE, x - 2, y - 2, SkillHudArt.U_HEX_GLOW, SkillHudArt.V_HEX, SkillHudArt.HEX_GLOW_W,
                    SkillHudArt.HEX_GLOW_H, TEX, TEX);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (skill == null) {
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_EMPTY, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);
            drawKey(graphics, font, slot, x, y, altMode);
            return;
        }
        graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);

        int rank = Math.max(1, Math.min(state.rank(skillIndex), skill.maxRank()));
        int r = rank - 1;
        int mpCost = r < skill.mpCost().length ? skill.mpCost()[r] : 0;
        int gaugeCost = r < skill.gaugeCost().length ? skill.gaugeCost()[r] : 0;
        boolean affordable = state.mp() + 1.0E-6 >= mpCost && state.gauge() + 1.0E-6 >= gaugeCost;
        int remaining = state.cooldownRemaining(skillIndex);
        int total = state.cooldownTotal(skillIndex);
        boolean casting = state.castSkill() == skillIndex;

        // アイコン（32×32 の絵の、ふち2ピクセルを除いた中を 16×16 で描く）
        if (!affordable) {
            RenderSystem.setShaderColor(0.55F, 0.62F, 0.85F, 1.0F);
        }
        graphics.blit(skill.icon(), x + 4, y + 5, 16, 16, 2, 2, 28, 28, 32, 32);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (!affordable) {
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_DIM, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);
        }

        // クールダウン：残りの割合だけ、上から影を落とす
        if (remaining > 0 && total > 0) {
            float ratio = Mth.clamp((remaining - partialTick) / total, 0.0F, 1.0F);
            int shade = Math.max(1, Math.round(SkillHudArt.HEX_H * ratio));
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_SHADE, SkillHudArt.V_HEX, SkillHudArt.HEX_W, shade, TEX, TEX);
            String seconds = remaining >= 200 ? Integer.toString(Mth.ceil(remaining / 20.0F))
                    : String.format(Locale.ROOT, "%.1f", remaining / 20.0F);
            int width = font.width(seconds);
            graphics.drawString(font, seconds, x + (SkillHudArt.HEX_W - width) / 2, y + 9, 0xFFFFFF, true);
            WAS_COOLING[slot] = true;
        } else if (WAS_COOLING[slot]) {
            WAS_COOLING[slot] = false;
            READY_AT[slot] = now;
        }
        long sinceReady = now - READY_AT[slot];
        if (sinceReady >= 0 && sinceReady < FLASH_MS) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F - sinceReady / (float) FLASH_MS);
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_FLASH, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (casting) {
            float pulse = 0.6F + 0.4F * Mth.sin(now / 1000.0F * Mth.TWO_PI * 2.0F);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, pulse);
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_CAST, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        // 11月30日（10階）：ロスト状態「忘却」で忘れたスキル枠は、白くかすんで「？」（使えない。結び直しで思い出す）
        if (LostClientEvents.forgottenSlot() == slot) {
            float pulse = 0.75F + 0.25F * Mth.sin(now / 1000.0F * Mth.TWO_PI * 0.8F);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, pulse);
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_FLASH, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            String mark = "？";
            graphics.drawString(font, mark, x + (SkillHudArt.HEX_W - font.width(mark)) / 2, y + 8, 0xFF8892A6, false);
            blend();
        }
        drawFistBadge(graphics, state, skill, skillIndex, x, y, now);
        drawKey(graphics, font, slot, x, y, altMode);
    }

    /**
     * 12月12日：拳のマークの技（モンクの連撃の技）の枠の左上に、拳の印。連撃があと1つで締めのときは光って脈を打ち（どの拳の技でも
     * 締めになる）、最後に使った拳の技は暗くする（同じ技を続けると数え直しになるため）。
     */
    private static void drawFistBadge(GuiGraphics graphics, ClientPlayerState state, SyncDefinitionsS2C.SkillInfo skill, int skillIndex,
                                      int x, int y, long now) {
        if (skill.combo() != jp.amemaru.lostconnection.job.def.SkillDef.ComboRole.FIST.ordinal()) {
            return;
        }
        SyncDefinitionsS2C.JobInfo job = ClientDefinitions.get().job(state.jobIndex());
        if (job == null || !job.hasCombo()) {
            return;
        }
        int combo = state.combo();
        int u = SkillHudArt.U_FIST_SMALL;
        float alpha = 1.0F;
        if (combo > 0 && state.comboLast() == skillIndex) {
            u = SkillHudArt.U_FIST_SMALL_DIM;
        } else if (combo >= job.comboFinishAt() - 1) {
            u = SkillHudArt.U_FIST_SMALL_LIT;
            alpha = 0.7F + 0.3F * Mth.sin(now / 1000.0F * Mth.TWO_PI * 2.0F);
        }
        blend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        graphics.blit(TEXTURE, x - 2, y - 1, u, SkillHudArt.V_FIST, SkillHudArt.FIST_SMALL, SkillHudArt.FIST_SMALL, TEX, TEX);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** 固有スキルが使えるようになった時（光らせるため）。 */
    private static long uniqueReadyAt;
    private static boolean uniqueWasCooling;

    /**
     * 固有スキルの枠（11月28日【補完】）：手に持ったユニーク武器の絵を、武器の色にそめた枠に入れる。使えるときは枠のまわりが
     * ゆっくり光り、クールダウン中は職業のスキルと同じく影と秒を出す。右下はキー（初期値：Y）。
     */
    private static void drawUnique(GuiGraphics graphics, Font font, ClientPlayerState state, LocalPlayer player, int x, int y, long now,
                                   float partialTick) {
        net.minecraft.world.item.ItemStack held = player.getMainHandItem();
        jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C.Entry entry = ClientUniqueSkills.forStack(held);
        if (entry == null) {
            uniqueWasCooling = false;
            return;
        }
        SyncDefinitionsS2C.SkillInfo skill = entry.skill();
        int index = skill.index();
        int color = entry.color();
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        int mpCost = skill.mpCost().length > 0 ? skill.mpCost()[0] : 0;
        boolean affordable = state.mp() + 1.0E-6 >= mpCost;
        int remaining = state.cooldownRemaining(index);
        int total = state.cooldownTotal(index);
        blend();
        if (remaining <= 0 && affordable) {
            float pulse = 0.5F + 0.5F * Mth.sin(now / 1000.0F * Mth.TWO_PI * 0.6F);
            RenderSystem.setShaderColor(r, g, b, 0.45F + 0.4F * pulse);
            graphics.blit(TEXTURE, x - 2, y - 2, SkillHudArt.U_HEX_GLOW, SkillHudArt.V_HEX, SkillHudArt.HEX_GLOW_W, SkillHudArt.HEX_GLOW_H,
                    TEX, TEX);
        }
        RenderSystem.setShaderColor(0.55F + 0.45F * r, 0.55F + 0.45F * g, 0.55F + 0.45F * b, 1.0F);
        graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.renderItem(held, x + 4, y + 5);
        var pose = graphics.pose();
        pose.pushPose();
        // 武器の絵より手前に、暗くする影・秒・キーを描く
        pose.translate(0.0F, 0.0F, 200.0F);
        blend();
        if (!affordable) {
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_DIM, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);
        }
        if (remaining > 0 && total > 0) {
            float ratio = Mth.clamp((remaining - partialTick) / total, 0.0F, 1.0F);
            int shade = Math.max(1, Math.round(SkillHudArt.HEX_H * ratio));
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_SHADE, SkillHudArt.V_HEX, SkillHudArt.HEX_W, shade, TEX, TEX);
            String seconds = remaining >= 200 ? Integer.toString(Mth.ceil(remaining / 20.0F))
                    : String.format(Locale.ROOT, "%.1f", remaining / 20.0F);
            graphics.drawString(font, seconds, x + (SkillHudArt.HEX_W - font.width(seconds)) / 2, y + 9, 0xFFFFFF, true);
            uniqueWasCooling = true;
        } else if (uniqueWasCooling) {
            uniqueWasCooling = false;
            uniqueReadyAt = now;
        }
        long sinceReady = now - uniqueReadyAt;
        if (sinceReady >= 0 && sinceReady < FLASH_MS) {
            blend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F - sinceReady / (float) FLASH_MS);
            graphics.blit(TEXTURE, x, y, SkillHudArt.U_HEX_FLASH, SkillHudArt.V_HEX, SkillHudArt.HEX_W, SkillHudArt.HEX_H, TEX, TEX);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        String key = KeyBindings.UNIQUE_SKILL.getTranslatedKeyMessage().getString();
        if (key.length() > 3) {
            key = key.substring(0, 3);
        }
        pose.translate(x + SkillHudArt.HEX_W - 2, y + SkillHudArt.HEX_H - 7, 0.0F);
        pose.scale(0.75F, 0.75F, 1.0F);
        graphics.drawString(font, key, -font.width(key), 0, 0xFF000000 | color, true);
        pose.popPose();
    }

    /** 枠の右下に、キーの名前を小さく出す（スキルツリーの画面のスキル枠でも使う）。 */
    public static void drawKey(GuiGraphics graphics, Font font, int slot, int x, int y, boolean altMode) {
        String key = altMode ? Integer.toString(slot + 1) : KeyBindings.SKILLS[slot].getTranslatedKeyMessage().getString();
        if (key.length() > 3) {
            key = key.substring(0, 3);
        }
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + SkillHudArt.HEX_W - 2, y + SkillHudArt.HEX_H - 7, 200.0F);
        pose.scale(0.75F, 0.75F, 1.0F);
        int width = font.width(key);
        graphics.drawString(font, key, -width, 0, 0xFFE8F4FF, true);
        pose.popPose();
    }

    /** 専用ゲージ（誓気など）。職業にゲージがなければ描かない。 */
    private static void drawGauge(GuiGraphics graphics, Font font, ClientPlayerState state, int baseX, int baseY) {
        SyncDefinitionsS2C.JobInfo job = ClientDefinitions.get().job(state.jobIndex());
        if (job == null || !job.hasGauge() || state.gaugeMax() <= 0) {
            return;
        }
        int x = baseX;
        int y = baseY - 9;
        blend();
        if ("presence".equals(job.gaugeType()) && state.gaugeMax() <= 10) {
            // 気配（ローグ）：数がわかるように、粒で描く（Phase 6 その2）
            drawPips(graphics, state, job, x, y);
        } else {
            graphics.blit(TEXTURE, x, y, 0, SkillHudArt.V_GAUGE_FRAME, SkillHudArt.GAUGE_W, SkillHudArt.GAUGE_H, TEX, TEX);
            float ratio = Mth.clamp(state.gauge() / state.gaugeMax(), 0.0F, 1.0F);
            int fill = Math.round(ratio * SkillHudArt.GAUGE_INNER);
            if (fill > 0) {
                int color = job.gaugeColor();
                RenderSystem.setShaderColor(((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
                graphics.blit(TEXTURE, x, y, 0, SkillHudArt.V_GAUGE_FILL, 1 + fill, SkillHudArt.GAUGE_H, TEX, TEX);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
        String label = job.gaugeName() + " " + (int) Math.floor(state.gauge());
        graphics.drawString(font, label, x, y - 9, 0xFFFFE6A8, true);
        if (job.hasCombo()) {
            drawCombo(graphics, font, state, job, x + font.width(label) + 8, y - 9);
        }
    }

    /** 気配の粒（最大の数だけ並べ、たまった分を光らせる）。 */
    private static void drawPips(GuiGraphics graphics, ClientPlayerState state, SyncDefinitionsS2C.JobInfo job, int x, int y) {
        int count = state.gaugeMax();
        int filled = (int) Math.floor(state.gauge() + 1.0E-4);
        int color = 0xFF000000 | job.gaugeColor();
        int size = 6;
        int gap = 3;
        for (int i = 0; i < count; i++) {
            int px = x + i * (size + gap);
            graphics.fill(px, y, px + size, y + size, 0xFF1A1E2E);
            graphics.fill(px + 1, y + 1, px + size - 1, y + size - 1, i < filled ? color : 0xFF2C3A58);
            if (i < filled) {
                graphics.fill(px + 1, y + 1, px + 3, y + 3, 0xFFFFFFFF);
            }
        }
    }

    /**
     * 連撃（モンク）：「連撃」と、拳の印を締めの数（3つ）だけ並べ、進んだ分を明るくする（12月12日。前は「連撃 3」）。あと1つで締め
     * のときは、次の印が光って脈を打つ。印の上の細い帯は、連撃が消えるまでの残り。
     */
    private static void drawCombo(GuiGraphics graphics, Font font, ClientPlayerState state, SyncDefinitionsS2C.JobInfo job, int x, int y) {
        int combo = state.combo();
        if (combo <= 0) {
            return;
        }
        int finishAt = Math.max(2, job.comboFinishAt());
        boolean ready = combo >= finishAt - 1;
        float pulse = 0.7F + 0.3F * Mth.sin(Util.getMillis() / 80.0F);
        String text = net.minecraft.network.chat.Component.translatable("hud.amemaru.combo").getString();
        graphics.drawString(font, text, x, y, 0xFFFFB46E, true);
        int px = x + font.width(text) + 2;
        int step = SkillHudArt.FIST_SMALL - 1;
        blend();
        for (int i = 0; i < finishAt; i++) {
            int u = i < combo ? SkillHudArt.U_FIST_SMALL : ready && i == combo ? SkillHudArt.U_FIST_SMALL_LIT : SkillHudArt.U_FIST_SMALL_DIM;
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, ready && i == combo ? pulse : 1.0F);
            graphics.blit(TEXTURE, px + i * step, y - 3, u, SkillHudArt.V_FIST, SkillHudArt.FIST_SMALL, SkillHudArt.FIST_SMALL, TEX, TEX);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int width = finishAt * step + 1;
        float left = Mth.clamp(state.comboRemaining() / (float) Math.max(1, job.comboWindowTicks()), 0.0F, 1.0F);
        graphics.fill(px, y - 5, px + width, y - 4, 0xFF2C3A58);
        graphics.fill(px, y - 5, px + Math.round(width * left), y - 4, 0xFFFFB46E);
    }

    /** 詠唱のバー（画面の中央の少し下）。 */
    private static void drawCastBar(GuiGraphics graphics, Font font, ClientPlayerState state, int screenWidth, int screenHeight,
                                    float partialTick) {
        int skillIndex = state.castSkill();
        SyncDefinitionsS2C.SkillInfo skill = ClientDefinitions.get().skill(skillIndex);
        if (skill == null) {
            return;
        }
        int x = (screenWidth - SkillHudArt.CAST_W) / 2;
        int y = screenHeight / 2 + 26;
        blend();
        graphics.blit(TEXTURE, x, y, 0, SkillHudArt.V_CAST_FRAME, SkillHudArt.CAST_W, SkillHudArt.CAST_H, TEX, TEX);
        float progress = state.castProgress(partialTick);
        int fill = Math.round(progress * SkillHudArt.CAST_INNER);
        boolean charging = state.charging();
        boolean full = charging && progress >= 0.999F;
        if (fill > 0) {
            if (charging) {
                // 溜め：橙から白へ。溜めきったら脈を打つ
                float pulse = full ? 0.75F + 0.25F * Mth.sin(Util.getMillis() / 90.0F) : 1.0F;
                float g = Mth.lerp(progress, 0.62F, 1.0F) * pulse;
                float b = Mth.lerp(progress, 0.3F, 1.0F) * pulse;
                RenderSystem.setShaderColor(pulse, g, b, 1.0F);
            }
            graphics.blit(TEXTURE, x, y, 0, SkillHudArt.V_CAST_FILL, 1 + fill, SkillHudArt.CAST_H, TEX, TEX);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        String name = skill.name();
        if (charging) {
            name += "  " + net.minecraft.network.chat.Component.translatable(full ? "hud.amemaru.charge_full" : "hud.amemaru.charge").getString();
        }
        graphics.drawString(font, name, (screenWidth - font.width(name)) / 2, y - 10, full ? 0xFFFFFFFF : 0xFFF2D7FF, true);
    }

    private static void blend() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** このHUDが画面の下から使う高さ（チャットなどを、これより上に出すため）。 */
    public static int reservedHeight() {
        ClientPlayerState state = ClientPlayerState.get();
        if (!state.hasJob()) {
            return 0;
        }
        return BLOCK_H + 2 + (state.gaugeMax() > 0 ? 20 : 0);
    }

    /** スキル枠のかたまりの右端（チャットを避けるかどうかの判断に使う）。 */
    public static int blockRight(int screenWidth) {
        return blockX(screenWidth) + BLOCK_W;
    }

    public static void resetAnimations() {
        java.util.Arrays.fill(READY_AT, 0L);
        java.util.Arrays.fill(WAS_COOLING, false);
    }
}
