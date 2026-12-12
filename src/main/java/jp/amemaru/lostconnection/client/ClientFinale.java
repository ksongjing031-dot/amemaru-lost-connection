package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import jp.amemaru.lostconnection.client.fx.FxDraw;
import jp.amemaru.lostconnection.client.fx.FxTextures;
import jp.amemaru.lostconnection.client.screen.UiStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * 最終決戦（クライアント。12月7日：20日目。{@code FinaleS2C}）【補完】。
 *
 * <ul>
 *   <li>右の札（画面の右の真ん中より上）：決戦の段階・残りの時間・NULL の共有HP（全員の攻撃が削る一本の帯）・四つの環（開いている・
 *       越えた・閉じた・まだ。受けもちの残りと、足場の人の数）。自分の環に「▶」。出陣式の予告の間は「決戦まで」と残りの時間</li>
 *   <li>リンク・コアの球（20階のコアの間の上。0-A 6章：直径20ブロックほどの、内側から光る球状の結晶。表面に古代文字が流れる。12の細い
 *       環が、それぞれ違う角度でゆっくり回る。暗い環は灰色、光る環は温かい金色。最終決戦中は NULL の白に侵され、表面に「∅」の紋が
 *       浮かぶ）。コネリアの環だけが、かすかに光る</li>
 * </ul>
 */
public final class ClientFinale {
    public static final IGuiOverlay HUD = ClientFinale::renderHud;
    private static final int W = 162;
    private static final int[] RING_COLORS = {0xE0604E, 0xF0F1F3, 0x90AEE4, 0x9898A2};
    private static final float[] TILTS = {12F, -28F, 46F, -63F, 74F, -9F, 33F, -51F, 88F, -76F, 22F, -40F};
    private static final float[] SPINS = {7F, -5F, 4F, -8F, 6F, -3F, 9F, -6F, 5F, -7F, 3F, -4F};

    private static CompoundTag state = new CompoundTag();
    private static long receivedAt;
    /** 12月7日（その19の3）：再起動の知らせを受けた時刻（環をひとつずつ光らせる）。 */
    private static long rebootAt;

    private ClientFinale() {
    }

    public static void handle(CompoundTag data) {
        // 12月7日（その19の2の2）：ようすでなく、ひとつのできごと（答えの光・合図など）
        if (data.contains("event")) {
            onEvent(data);
            return;
        }
        state = data.copy();
        receivedAt = System.currentTimeMillis();
        if (!"question".equals(stage()) || state.getInt("answer") >= 0) {
            localAnswer = -1;
        }
    }

    /** 今の段階（{@code idle} など）。 */
    public static String stage() {
        return state.getString("stage");
    }

    public static boolean running() {
        String s = stage();
        return !s.isEmpty() && !"idle".equals(s) && !"ended".equals(s);
    }

    /** 自動テスト・CIの写真：受け取ったようす。 */
    public static CompoundTag state() {
        return state.copy();
    }

    private static int secondsLeft() {
        int s = state.getInt("seconds");
        long passed = (System.currentTimeMillis() - receivedAt) / 1000L;
        return (int) Math.max(0, s - passed);
    }

    private static String clock(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    // ================================================================ 12月7日（その19の2の2）：段階3〜5

    /** 自分が答えた答え（サーバーのようすが届く前。-1 ならまだ）。 */
    private static int localAnswer = -1;
    /** 結びの合図が届いた時刻（ミリ秒）と、合図・結ぶ間の長さ（ミリ秒）。 */
    private static long countStart;
    private static int countMs;
    private static int windowMs;
    /** 決戦の加護が決まった時刻（ミリ秒。光が流れこむ演出）。 */
    private static long blessingAt;

    /** 段階4「最終断絶」の間か（0-A 17章）。 */
    public static boolean severed() {
        return "severance".equals(stage());
    }

    /**
     * HUD・名前・パーティ表示が消えているか（0-A 17章「HUD・名前・パーティ表示がすべて消える」）。12月10日のご指示「第四形態ぐらいで
     * UIが何も見えなくなる」へのご回答「切られている間だけ消す」で、段階4の間ずっとではなく、最終断絶の波で自分のつながりが切れている
     * 間だけ消え、結び直すと戻る。
     */
    public static boolean blackout() {
        return severed() && ClientNexus.selfCut();
    }

    /** 自分の答え（-1 ならまだ）。 */
    public static int answer() {
        if (localAnswer >= 0) {
            return localAnswer;
        }
        return state.contains("answer") ? state.getInt("answer") : -1;
    }

    /** 答えの画面から答えた（サーバーのようすが届くまで、答えたことにしておく）。 */
    public static void markAnswered(int choice) {
        localAnswer = choice;
    }

    /** 答えを受け付けていて、まだ答えていないか。 */
    public static boolean questionOpen() {
        return "question".equals(stage()) && state.getInt("qstep") == 2 && answer() < 0;
    }

    /** 答えの締め切りまでの秒。 */
    public static int answerSeconds() {
        int s = state.getInt("answerSeconds");
        long passed = (System.currentTimeMillis() - receivedAt) / 1000L;
        return (int) Math.max(0, s - passed);
    }

    /** 結び：合図（3・2・1）の数（3〜1）。合図の外なら 0、結ぶ間なら -1。 */
    public static int countNumber() {
        if (countStart == 0L) {
            return 0;
        }
        long t = System.currentTimeMillis() - countStart;
        if (t < countMs) {
            return 3 - (int) (t * 3 / Math.max(1, countMs));
        }
        return t < countMs + windowMs ? -1 : 0;
    }

    /** 「結び」キー：問いかけの間は答えの画面を開き、結びの間はサーバーに知らせる。 */
    public static void onMusubiKey() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (questionOpen()) {
            minecraft.setScreen(new jp.amemaru.lostconnection.client.screen.FinaleQuestionScreen());
        } else if ("musubi".equals(stage()) && !state.getBoolean("pressed")) {
            jp.amemaru.lostconnection.network.ModNetwork.sendToServer(new jp.amemaru.lostconnection.network.c2s.FinaleActionC2S("musubi", 0, ""));
        }
    }

    /** できごと（サーバーから）。 */
    private static void onEvent(CompoundTag data) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        switch (data.getString("event")) {
            case "question_open" -> {
                if (answer() < 0 && minecraft.screen == null) {
                    minecraft.setScreen(new jp.amemaru.lostconnection.client.screen.FinaleQuestionScreen());
                }
                if (minecraft.player != null) {
                    minecraft.player.playSound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.8F);
                }
            }
            case "question_close" -> {
                if (minecraft.screen instanceof jp.amemaru.lostconnection.client.screen.FinaleQuestionScreen) {
                    minecraft.setScreen(null);
                }
            }
            case "answer_light" -> {
                int choice = data.getInt("choice");
                int color = choice >= 0 && choice < jp.amemaru.lostconnection.tower.finale.FinaleQuestion.COLORS.length
                        ? jp.amemaru.lostconnection.tower.finale.FinaleQuestion.COLORS[choice] : 0xFFFFFF;
                lightBeam(level, new Vec3(data.getDouble("x"), data.getDouble("y"), data.getDouble("z")), coreCenter(), color, 140, 40, 0.35F);
            }
            case "answer_refused" -> localAnswer = -1;
            case "blessing" -> blessingAt = System.currentTimeMillis();
            case "musubi_count" -> {
                countStart = System.currentTimeMillis();
                countMs = data.getInt("count") * 50;
                windowMs = data.getInt("window") * 50;
            }
            case "musubi_light" -> lightBeam(level, new Vec3(data.getDouble("x"), data.getDouble("y"), data.getDouble("z")), nullCore(level),
                    0xFFF2CC, 100, 10, 0.5F);
            case "pierce" -> {
                countStart = 0L;
                if (level != null && data.contains("x") && "nexus".equals(ClientTowerEnv.sky())) {
                    Vec3 at = new Vec3(data.getDouble("x"), data.getDouble("y"), data.getDouble("z"));
                    jp.amemaru.lostconnection.client.fx.FxWorld.add(new jp.amemaru.lostconnection.client.fx.FxWorld.Flare(
                            jp.amemaru.lostconnection.client.fx.FxWorld.Anchor.at(at), 9.0F, 0xFFF6DC, 70, FxTextures.STAR, 0.05F, 6));
                    jp.amemaru.lostconnection.client.fx.FxWorld.add(new jp.amemaru.lostconnection.client.fx.FxWorld.Shockwave(at, 1.0F, 26.0F,
                            40, 0xFFFFFF, 3.0F, 0.8F));
                    Vec3 core = coreCenter();
                    if (core != null) {
                        lightBeam(level, at, core, 0xFFFFFF, 120, 30, 1.6F);
                    }
                }
            }
            // 12月7日（その19の3）：リンク・コアの再起動（12の環が、ひとつずつ光る）と、コネリアへの帰還（画面を白く）
            case "reboot" -> {
                rebootAt = System.currentTimeMillis();
                Vec3 core = coreCenter();
                if (level != null && core != null && "nexus".equals(ClientTowerEnv.sky())) {
                    jp.amemaru.lostconnection.client.fx.FxWorld.add(new jp.amemaru.lostconnection.client.fx.FxWorld.Shockwave(core, 2.0F, 60.0F,
                            60, 0xFFE6B0, 4.0F, 0.7F));
                }
            }
            case "return" -> ClientEnding.onReturn();
            // 12月7日（その19の3の2）：スタッフロール（流れ終わると、リンク・コアの記録に一瞬だけ「∅」）
            case "credits" -> minecraft.setScreen(new jp.amemaru.lostconnection.client.screen.CreditsScreen(data));
            default -> {
            }
        }
    }

    /** 12月7日（その19の3）：リンク・コアが再起動したか（決戦の札の {@code rebooted}）。 */
    public static boolean rebooted() {
        return state.getBoolean("rebooted");
    }

    /** 12月7日（その19の3）：光の扉の足もとの真ん中（コネリア。立っていなければ null）。 */
    @javax.annotation.Nullable
    public static Vec3 door() {
        if (!state.contains("doorX")) {
            return null;
        }
        return new Vec3(state.getDouble("doorX"), state.getDouble("doorY"), state.getDouble("doorZ"));
    }

    /** 再起動のとき、12の環を何本まで光らせるか（知らせから0.45秒ごとに1本。知らせを見ていなければ、すべて）。 */
    private static int rebootLit() {
        if (rebootAt <= 0L) {
            return 12;
        }
        long since = System.currentTimeMillis() - rebootAt;
        return (int) Math.min(12L, 1L + since / 450L);
    }

    /** リンク・コアの球の真ん中（20階でなければ null）。 */
    @javax.annotation.Nullable
    private static Vec3 coreCenter() {
        if (!"nexus".equals(ClientTowerEnv.sky()) || !state.contains("cx")) {
            return null;
        }
        return new Vec3(state.getDouble("cx"), state.getDouble("cy"), state.getDouble("cz"));
    }

    /** NULL の核の所（近くにいなければ、リンク・コアの球。20階でなければ null）。 */
    @javax.annotation.Nullable
    private static Vec3 nullCore(@javax.annotation.Nullable ClientLevel level) {
        if (level != null) {
            for (net.minecraft.world.entity.Entity e : level.entitiesForRendering()) {
                if (e instanceof jp.amemaru.lostconnection.enemy.finale.NullBody body && body.isAlive()) {
                    return body.position().add(0.0, body.getBbHeight() * 0.55, 0.0);
                }
            }
        }
        return coreCenter();
    }

    /** 光の糸：{@code to} へ（なければ、空へまっすぐ）。 */
    private static void lightBeam(@javax.annotation.Nullable ClientLevel level, Vec3 from, @javax.annotation.Nullable Vec3 to, int color, int life,
                                  int extend, float width) {
        if (level == null) {
            return;
        }
        Vec3 end = to != null ? to : from.add(0.0, 150.0, 0.0);
        jp.amemaru.lostconnection.client.fx.FxWorld.add(new jp.amemaru.lostconnection.client.fx.FxWorld.Beam(
                jp.amemaru.lostconnection.client.fx.FxWorld.Anchor.at(from), jp.amemaru.lostconnection.client.fx.FxWorld.Anchor.at(end), width,
                FxTextures.BEAM, color, life, 0.05F, 0.4F).extend(extend));
        jp.amemaru.lostconnection.client.fx.FxBudget.add(level, net.minecraft.core.particles.ParticleTypes.END_ROD, from.x, from.y, from.z, 0.0, 0.08, 0.0);
    }

    /** 段階4「最終断絶」：近くの、切られていない仲間との「つながり」だけが、細い光の糸で見える。 */
    private static void renderThreads(FxDraw draw, ClientLevel level) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!severed() || minecraft.player == null || ClientNexus.selfCut()) {
            return;
        }
        float partial = draw.partialTick();
        Vec3 me = minecraft.player.getPosition(partial).add(0.0, 1.0, 0.0);
        float time = (level.getGameTime() + partial) / 20.0F;
        VertexConsumer thread = draw.glow(FxTextures.BEAM);
        for (net.minecraft.world.entity.player.Player other : level.players()) {
            if (other == minecraft.player || other.isSpectator() || ClientNexus.isCut(other.getUUID())
                    || other.distanceToSqr(minecraft.player) > 8.0 * 8.0) {
                continue;
            }
            Vec3 them = other.getPosition(partial).add(0.0, 1.0, 0.0);
            float pulse = 0.35F + 0.15F * Mth.sin(time * 3.0F + other.getId());
            draw.beam(thread, me, them, 0.08F, 0F, 1F, 0xFFE6B0, pulse);
        }
    }

    // ================================================================ 札

    private static void renderHud(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null) {
            return;
        }
        // 12月7日（その19の2の2）：結びの合図（3・2・1・結べ）は、画面の真ん中に大きく（札がなくても）
        renderCount(graphics, minecraft.font, width, height);
        if (!running() || blackout() || minecraft.screen != null && !CiScreenshots.isHoldScreen(minecraft.screen)) {
            return;
        }
        // 12月10日（ご指示「戦闘中のUIが邪魔くさい」【補完】）：札は、画面が狭いほど小さく描き、戦闘中は要る行だけにする
        float scale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, scale);
        try {
            drawPanel(graphics, minecraft.font, CombatHud.virtual(width, scale), CombatHud.virtual(height, scale), CombatHud.engaged());
        } finally {
            CombatHud.end(graphics);
        }
    }

    /** 決戦の札（{@code width}・{@code height} は、縮めて描くときの画面の広さ。{@code compact} は戦闘中）。 */
    private static void drawPanel(GuiGraphics graphics, Font font, int width, int height, boolean compact) {
        String stage = stage();
        int x0 = width - W - 6;
        int y0 = Math.max(40, height / 2 - 96);
        if ("assembly".equals(stage)) {
            boolean opening = state.getBoolean("opening");
            UiStyle.panel(graphics, x0, y0, x0 + W, y0 + 40);
            graphics.drawString(font, Component.translatable("hud.amemaru.finale.title"), x0 + 6, y0 + 5, 0xFFFFD27A, false);
            Component line = opening ? Component.translatable("hud.amemaru.finale.opening")
                    : Component.translatable("hud.amemaru.finale.assembly", clock(secondsLeft()));
            graphics.drawString(font, line, x0 + 6, y0 + 16, 0xFFFFFFFF, false);
            String role = state.getString("role");
            Component roleText = Component.translatable("hud.amemaru.festival.role", Component.translatable(role.isEmpty()
                    ? "festival.amemaru.role.none" : "festival.amemaru.role." + role));
            graphics.drawString(font, UiStyle.clip(font, roleText.getString(), W - 12), x0 + 6, y0 + 27, UiStyle.TEXT_DIM, false);
            return;
        }
        ListTag rings = state.getList("rings", Tag.TAG_COMPOUND);
        boolean ringStage = "rings".equals(stage);
        if (ringStage && compact) {
            // 戦闘中は、自分の環（なければ、いま戦っている環）の行だけ
            rings = focusRings(rings);
        }
        int left = secondsLeft();
        // 12月7日（その19の2）：下の行（コネリアの大結晶と祈り・決戦のコネクション量と補給・NULL の障壁・控え）
        List<Component> notes = notes(stage, compact);
        // 行の高さ：題・段階・（残りの時間）・共有HPの字・帯。四つの環の間は、その下に環ごとの行。そのあとに下の行
        int ly = 27 + (left > 0 ? 11 : 0);
        int h = (ringStage ? ly + 25 + rings.size() * 12 : ly + 22) + notes.size() * 10 + (notes.isEmpty() ? 0 : 2);
        UiStyle.panel(graphics, x0, y0, x0 + W, y0 + h);
        graphics.drawString(font, Component.translatable("hud.amemaru.finale.title"), x0 + 6, y0 + 5, 0xFFFFD27A, false);
        Component stageName = Component.translatable("finale.amemaru.stage." + stage);
        if (ringStage && state.getInt("steps") > 1) {
            stageName = Component.translatable("hud.amemaru.finale.step", stageName, state.getInt("step") + 1, state.getInt("steps"));
        }
        graphics.drawString(font, UiStyle.clip(font, stageName.getString(), W - 12), x0 + 6, y0 + 16, 0xFFFFFFFF, false);
        if (left > 0) {
            Component time = state.getBoolean("pause") ? Component.translatable("hud.amemaru.finale.pause", left)
                    : Component.translatable("hud.amemaru.finale.left", clock(left));
            graphics.drawString(font, time, x0 + 6, y0 + 27, state.getBoolean("pause") ? UiStyle.TEXT_GOOD : UiStyle.TEXT_HEADER, false);
        }
        // NULL の共有HP（全員の攻撃が削る一本の帯）
        float pool = Mth.clamp(state.getFloat("pool"), 0.0F, 1.0F);
        int bx = x0 + 6;
        int by = y0 + ly + 11;
        int bw = W - 12;
        graphics.drawString(font, Component.translatable("hud.amemaru.finale.pool", Math.round(pool * 100.0F)), bx, y0 + ly,
                0xFFE8ECF8, false);
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + 7, 0xFF0A0C12);
        graphics.fill(bx, by, bx + bw, by + 6, 0xFF2A2C34);
        int fill = Math.round(bw * pool);
        graphics.fillGradient(bx, by, bx + fill, by + 6, 0xFFFFFFFF, 0xFFD8C690);
        for (int k = 1; k < 10; k++) {
            int tx = bx + bw * k / 10;
            graphics.fill(tx, by, tx + 1, by + 6, 0x60000000);
        }
        if ("invasion".equals(stage)) {
            // 段階2で削れる下限（それより先は、段階4・5）
            int fx = bx + Math.round(bw * Mth.clamp(state.getFloat("floor"), 0.0F, 1.0F));
            graphics.fill(fx, by - 2, fx + 1, by + 8, 0xFFFF8A6A);
        }
        int y = by + 12;
        if (ringStage) {
            y = ringRows(graphics, font, x0, y, rings);
        }
        for (Component note : notes) {
            graphics.drawString(font, UiStyle.clip(font, note.getString(), W - 12), x0 + 6, y, 0xFFD8DCE8, false);
            y += 10;
        }
    }

    /** 12月10日：戦闘中の環の行（自分の環。なければ、いま戦っている環。どれもなければ、すべて）。 */
    private static ListTag focusRings(ListTag rings) {
        String mine = state.getString("mine");
        ListTag out = new ListTag();
        for (int i = 0; i < rings.size(); i++) {
            CompoundTag r = rings.getCompound(i);
            if (!mine.isEmpty() && r.getString("id").equals(mine)) {
                out.add(withIndex(r, i));
            }
        }
        if (out.isEmpty()) {
            for (int i = 0; i < rings.size(); i++) {
                if (rings.getCompound(i).getByte("state") == 1) {
                    out.add(withIndex(rings.getCompound(i), i));
                }
            }
        }
        return out.isEmpty() ? rings : out;
    }

    /** 環の行に、もとの並びの番号（色を決める）を書き添えたもの。 */
    private static CompoundTag withIndex(CompoundTag ring, int index) {
        CompoundTag copy = ring.copy();
        copy.putInt("idx", index);
        return copy;
    }

    /**
     * 下の行（コネリアの大結晶と祈り・決戦のコネクション量と補給・NULL の障壁・控え）。12月10日：戦闘中（{@code compact}）は、
     * コネリアの大結晶と祈り・コネクション量と補給の行を出さない（大結晶が砕けたときは出す）。
     */
    private static List<Component> notes(String stage, boolean compact) {
        List<Component> out = new ArrayList<>();
        if (state.getBoolean("reserve")) {
            out.add(Component.translatable("hud.amemaru.finale.reserve"));
        }
        if (state.getBoolean("crystalBroken")) {
            out.add(Component.translatable("hud.amemaru.finale.crystal_broken"));
        } else if (state.getBoolean("defense") && !compact) {
            out.add(Component.translatable("hud.amemaru.finale.crystal", Math.round(state.getFloat("crystal") * 100.0F),
                    state.getInt("praying"), state.getInt("prayerFull")));
        }
        if (!compact && (!"rings".equals(stage) || state.getFloat("erosion") > 0.0F || state.getInt("supply") > 0)) {
            out.add(Component.translatable("hud.amemaru.finale.erosion", Math.round(state.getFloat("erosion") * 100.0F),
                    state.getInt("supply")));
        }
        if (state.getInt("barrier") > 0) {
            out.add(Component.translatable("hud.amemaru.finale.barrier", state.getInt("barrier")));
        }
        // 12月7日（その19の2の2）：問いかけ・決戦の加護・結び
        if ("question".equals(stage)) {
            if (state.getInt("qstep") == 2) {
                out.add(Component.translatable("hud.amemaru.finale.answers", state.getInt("answers"), state.getInt("online")));
                if (answer() < 0) {
                    out.add(Component.translatable("hud.amemaru.finale.answer_key", KeyBindings.MUSUBI.getTranslatedKeyMessage(),
                            clock(answerSeconds())));
                } else {
                    out.add(Component.translatable("hud.amemaru.finale.answered", Component.translatable("finale.amemaru.answer." + answer())));
                }
            }
        }
        // 12月10日：段階4「最終断絶」の結び直しの数（届けば、NULL の核が現れる。NULL は共有HPの5%より下には削れない）
        if ("severance".equals(stage)) {
            out.add(Component.translatable("hud.amemaru.finale.sever", state.getInt("sever"), Math.max(1, state.getInt("severNeed"))));
        }
        if (state.getFloat("blessing") >= 0.0F && state.contains("blessing")) {
            out.add(Component.translatable("hud.amemaru.finale.blessing", Math.round(state.getFloat("blessing") * 100.0F), state.getInt("guard")));
        }
        if ("musubi".equals(stage)) {
            out.add(state.getBoolean("pressed") ? Component.translatable("hud.amemaru.finale.musubi_done", state.getInt("lights"))
                    : Component.translatable("hud.amemaru.finale.musubi_key", KeyBindings.MUSUBI.getTranslatedKeyMessage(), state.getInt("lights")));
        }
        return out;
    }

    /** 結びの合図：3・2・1 と「結べ！」（キーの名前）。画面の真ん中に大きく。 */
    private static void renderCount(GuiGraphics graphics, Font font, int width, int height) {
        int n = countNumber();
        if (n == 0) {
            return;
        }
        String text = n > 0 ? String.valueOf(n) : Component.translatable("hud.amemaru.finale.musubi_now").getString();
        float scale = n > 0 ? 5.0F : 3.2F;
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2.0F, height / 2.0F - 46.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        int w = font.width(text);
        graphics.drawString(font, text, -w / 2, -4, n > 0 ? 0xFFFFF2CC : 0xFFFFD27A, true);
        graphics.pose().popPose();
        if (n < 0) {
            Component sub = state.getBoolean("pressed") ? Component.translatable("hud.amemaru.finale.musubi_done", state.getInt("lights"))
                    : Component.translatable("hud.amemaru.finale.musubi_press", KeyBindings.MUSUBI.getTranslatedKeyMessage());
            graphics.drawCenteredString(font, sub, width / 2, height / 2 - 18, 0xFFFFFFFF);
        }
    }

    /** 四つの環の行。次の行の高さを返す。 */
    private static int ringRows(GuiGraphics graphics, Font font, int x0, int y, ListTag rings) {
        String mine = state.getString("mine");
        for (int i = 0; i < rings.size(); i++) {
            CompoundTag r = rings.getCompound(i);
            String id = r.getString("id");
            int st = r.getByte("state");
            int at = r.contains("idx") ? r.getInt("idx") : i;
            int color = at < RING_COLORS.length ? RING_COLORS[at] : 0xFFFFFF;
            boolean me = id.equals(mine);
            if (me) {
                graphics.drawString(font, "▶", x0 + 2, y, 0xFFFFD27A, false);
            }
            graphics.fill(x0 + 10, y + 1, x0 + 16, y + 7, 0xFF000000 | color);
            graphics.drawString(font, UiStyle.clip(font, r.getString("name"), 52), x0 + 19, y, me ? 0xFFFFD27A : 0xFFE8ECF8, false);
            int sx = x0 + 74;
            switch (st) {
                case 1 -> {
                    float ratio = Mth.clamp(r.getFloat("ratio"), 0.0F, 1.0F);
                    graphics.fill(sx, y + 2, sx + 50, y + 6, 0xFF2A2C34);
                    graphics.fill(sx, y + 2, sx + Math.round(50 * ratio), y + 6, 0xFF000000 | color);
                    graphics.drawString(font, Component.translatable("hud.amemaru.finale.people", r.getInt("people")), sx + 54, y,
                            UiStyle.TEXT_DIM, false);
                }
                case 2 -> graphics.drawString(font, Component.translatable("hud.amemaru.finale.cleared"), sx, y, UiStyle.TEXT_GOOD, false);
                case 3 -> graphics.drawString(font, Component.translatable("hud.amemaru.finale.withdrawn"), sx, y, UiStyle.TEXT_DIM, false);
                default -> graphics.drawString(font, Component.translatable("hud.amemaru.finale.waiting"), sx, y, UiStyle.TEXT_DIM, false);
            }
            y += 12;
        }
        return y;
    }

    // ================================================================ リンク・コアの球

    /** 20階にいるときだけ、リンク・コアの球と12の環を描く（{@code FxWorld} から）。 */
    public static void render(FxDraw draw, ClientLevel level) {
        // 12月7日（その19の2の2）：最終断絶の間の「つながり」の糸（どこにいても）
        renderThreads(draw, level);
        if (!"nexus".equals(ClientTowerEnv.sky()) || !state.contains("cx")) {
            return;
        }
        Vec3 center = new Vec3(state.getDouble("cx"), state.getDouble("cy"), state.getDouble("cz"));
        if (draw.cameraPos().distanceToSqr(center) > 420.0 * 420.0) {
            return;
        }
        float radius = (float) Math.max(2.0, state.getDouble("cr"));
        float time = (level.getGameTime() + draw.partialTick()) / 20.0F;
        String stage = stage();
        boolean battle = running();
        // 12月7日（その19の3）：再起動の前（核を貫いた場面の間）は、まだ虹色にしない
        boolean reborn = "ended".equals(stage) && rebooted();
        int lit = reborn ? rebootLit() : Math.max(1, state.getInt("lit"));
        // 球：内側から光る結晶（ふだんは温かい白金。決戦中は NULL の白に侵される。再起動の後は虹色）
        int core = battle ? 0xEEF0F6 : reborn ? rainbow(time * 0.2F) : 0xFFE6B0;
        float pulse = 0.85F + 0.15F * Mth.sin(time * 1.1F);
        VertexConsumer glow = draw.glow(FxTextures.DOME);
        draw.sphere(glow, center, radius, 14, 24, false, time * 0.02F, core, 0.55F * pulse);
        draw.sphere(glow, center, radius * 0.62F, 10, 18, false, -time * 0.03F, battle ? 0xFFFFFF : 0xFFD890, 0.45F * pulse);
        // 表面を流れる古代文字（光る紋の帯が、ゆっくり回る）
        VertexConsumer runes = draw.glow(FxTextures.SIGIL_ARCANE);
        draw.sphere(runes, center, radius * 1.02F, 10, 20, false, time * 0.05F, battle ? 0xC8CCD8 : 0xFFE0A0, 0.35F);
        // 12の細い環（それぞれ違う角度で回る。光る環は温かい金色・暗い環は灰色）
        VertexConsumer ring = draw.glow(FxTextures.GLOW);
        for (int k = 0; k < 12; k++) {
            boolean on = k < lit;
            int rgb = on ? (reborn ? rainbow(time * 0.2F + k / 12.0F) : 0xFFC868) : 0x8A8E98;
            float a = on ? 0.85F : 0.32F;
            float r = radius + 2.6F + (k % 4) * 0.9F;
            draw.arc(ring, center, r, 0.35F, time * SPINS[k] + k * 30F, TILTS[k], 0F, 360F, 72, rgb, a, a * 0.6F);
        }
        // 「∅」の紋（決戦中。球の手前に、カメラを向いて浮かぶ）
        if (battle) {
            Vec3 toCam = draw.cameraPos().subtract(center);
            double d = toCam.length();
            if (d > 1.0E-3) {
                Vec3 dir = toCam.scale(1.0 / d);
                Vec3 front = center.add(dir.scale(radius * 0.98));
                float yaw = (float) Math.toDegrees(Math.atan2(dir.z, dir.x));
                // 暗い紋は、光を足すのでなく、半透明で重ねる
                VertexConsumer mark = draw.translucent(FxTextures.GLOW);
                float flicker = 0.55F + 0.25F * Mth.sin(time * 3.1F);
                draw.arc(mark, front, radius * 0.55F, 0.7F, yaw, 90F, 0F, 360F, 48, 0x1A1C24, flicker, flicker);
                Vector3f up = draw.camera().getUpVector();
                Vector3f leftV = draw.camera().getLeftVector();
                Vec3 u = new Vec3(up.x(), up.y(), up.z()).scale(radius * 0.7);
                Vec3 l = new Vec3(leftV.x(), leftV.y(), leftV.z()).scale(radius * 0.7);
                VertexConsumer slash = draw.translucent(FxTextures.BEAM);
                draw.beam(slash, front.add(u).subtract(l), front.subtract(u).add(l), 0.8F, 0F, 1F, 0x22242E, flicker);
            }
        }
        // 12月7日（その19の2の2）：決戦の加護が決まったとき、答えと寄せ書きの光が流れこんで、球がひときわ光る
        long since = System.currentTimeMillis() - blessingAt;
        if (blessingAt > 0L && since < 6000L) {
            float k = 1.0F - since / 6000.0F;
            draw.sphere(draw.glow(FxTextures.DOME), center, radius * (1.05F + 0.25F * (1.0F - k)), 14, 24, false, time * 0.05F, 0xFFF2CC, 0.6F * k);
        }
        // 12月7日（その19の2）：NULL の零化の障壁（白い膜）と、核（段階4の終わりから。白と金の光）
        for (net.minecraft.world.entity.Entity e : level.entitiesForRendering()) {
            if (!(e instanceof jp.amemaru.lostconnection.enemy.finale.NullBody body) || !body.isAlive()
                    || draw.cameraPos().distanceToSqr(body.position()) > 160.0 * 160.0) {
                continue;
            }
            Vec3 mid = body.getPosition(draw.partialTick()).add(0.0, body.getBbHeight() * 0.55, 0.0);
            if (body.barrier()) {
                float r = body.getBbWidth() * 1.6F + 1.6F;
                float shimmer = 0.35F + 0.12F * Mth.sin(time * 4.0F);
                draw.sphere(draw.glow(FxTextures.DOME), mid, r, 12, 20, false, time * 0.08F, 0xF4F6FA, shimmer);
                draw.sphere(draw.glow(FxTextures.SIGIL_ARCANE), mid, r * 1.01F, 10, 18, false, -time * 0.12F, 0xE8D49A, 0.25F);
            }
            if (body.coreShown()) {
                float beat = 0.6F + 0.4F * Mth.sin(time * 5.0F);
                draw.sphere(draw.glow(FxTextures.DOME), mid, 1.1F + 0.2F * beat, 8, 12, false, time * 0.2F, 0xFFF2CC, 0.7F * beat);
            }
        }
    }

    private static int rainbow(float t) {
        float h = t - (float) Math.floor(t);
        return Mth.hsvToRgb(h, 0.45F, 1.0F);
    }

    /** 自動テスト：決戦の札を出すか（ようすを受け取って、段階が動いている）。 */
    public static boolean hudShown() {
        return running();
    }
}
