package jp.amemaru.lostconnection.client.parlor;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * スロットの台の画面（11月27日【補完】。本物のパチスロと同じく、レバー（スペース）でリールが回り、止めボタン（Z・X・C）で止める）。
 *
 * <ul>
 *   <li>リールは押した所から最大4コマすべって止まる（サーバーの制御。すべる様子も見せる）。有効ラインは台の定義の lines
 *       （12月5日のご要望で中段と斜め2本、12月6日のご要望で上段と下段も足して5本）。揃ったラインの3つの図柄が光り、ラインの線が走る</li>
 *   <li>Aタイプ：左下の告知ランプ（ノットランプ）。レバーで光る「先ペカ」、3つ目を止めたあとの「後ペカ」、まれに虹色・フリーズ・
 *       遅れ。光ったら7をねらって押す（目押し）</li>
 *   <li>AT：上の液晶に、通常・チャンスゾーン・AT の残りのゲーム数と獲得枚数、上乗せ。AT の間は押し順のナビ（①②③）</li>
 * </ul>
 * <p>11月28日のご指示「パチンコとスロットにもっとアニメーションをつける」【補完】：回るリールの残像と流れる光、止まるときの
 * はね、レバーのばね、止めボタンのへこみ、ランプが光る瞬間の光の筋と輪、ボーナス・AT のはじまりの帯の飛びこみと紙吹雪、
 * 終わりの数え上げ、払い出しのメダルが弧を描いて受け皿へ落ち、クレジットが1枚ずつ増える、揃った段の光、筐体の両わきのランプ。
 * どれも見せ方だけ（役と払い出しは、サーバーのとおり）。</p>
 */
public class SlotScreen extends MachineScreen {
    private static final int ROW_H = 26;
    private static final int REEL_W = 44;
    private static final int REEL_GAP = 6;
    private static final String[] SYMBOL_FILES = {"7:seven", "B:bar", "G:grape", "R:replay", "C:cherry", "L:bell", "K:knot",
            "S:melon", "X:star"};

    private final String type;
    private final String[] reels = new String[3];
    private final int n;
    private final double speed;
    private final Map<Character, ResourceLocation> textures = new HashMap<>();
    private final Map<Character, Integer> symbolColors = new HashMap<>();
    private final JsonObject labels;
    private final Reel[] reel = {new Reel(), new Reel(), new Reel()};
    private final int waitMs;

    private boolean gameActive;
    private boolean waitingStart;
    private long stopsEnabledAt;
    private long lastLeverAt;
    private long lastFrame;
    private long startDelayUntil;
    private String effect = "";
    private boolean lampOn;
    private long lampLitAt;
    private boolean rainbowLamp;
    private int navOrder = -1;
    private int lastPay;
    private int bet;
    private String bannerText = "";
    private int bannerColor = 0xFFFFFF;
    private long bannerUntil;
    private final List<Popup> popups = new ArrayList<>();
    private final List<float[]> coins = new ArrayList<>();
    private String error = "";
    private long errorUntil;

    // 11月28日：動き
    private final ParlorFx fx = new ParlorFx();
    private final long[] reelStopAt = new long[3];
    private final long[] buttonAt = new long[3];
    private long bannerStart;
    private int bannerCount = -1;
    private long shownCredit = -1;
    private long creditStepAt;
    /** 12月6日：このゲームで止まったリールの数（止まる音の高さとテンパイの音） */
    private int startedStops;
    private long winAt;
    /** 12月5日：有効ライン（リールごとの段）と、役の形（揃ったラインを見つける） */
    private final int[][] lines;
    private final Map<String, JsonObject> roles = new HashMap<>();
    /** 揃ったラインと、光らせる図柄（リール・段） */
    private final List<int[]> winLines = new ArrayList<>();
    private final List<int[]> winCells = new ArrayList<>();

    private static final class Reel {
        double pos;
        int stage;          // 0 止まっている・1 回る・2 押した（サーバーを待つ）・3 すべる
        int pressed = -1;
        int target = -1;
        long slipStart;
        int slip;
    }

    private record Popup(String text, int color, long until) {
    }

    public SlotScreen(CompoundTag open) {
        super(open);
        this.type = model.has("type") ? model.get("type").getAsString() : "a";
        JsonArray r = model.getAsJsonArray("reels");
        for (int i = 0; i < 3; i++) {
            reels[i] = r.get(i).getAsString();
        }
        this.n = reels[0].length();
        int rpm = model.has("rpm") ? model.get("rpm").getAsInt() : 60;
        this.speed = rpm * n / 60000.0;
        this.waitMs = model.has("wait_ms") ? model.get("wait_ms").getAsInt() : 3200;
        this.labels = model.has("labels") ? model.getAsJsonObject("labels") : new JsonObject();
        for (String f : SYMBOL_FILES) {
            textures.put(f.charAt(0), AmemaruMod.id("textures/gui/parlor/sym_" + f.substring(2) + ".png"));
        }
        for (JsonElement e : model.getAsJsonArray("symbols")) {
            JsonObject s = e.getAsJsonObject();
            symbolColors.put(s.get("id").getAsString().charAt(0), ParlorDraw.parse(s.get("color").getAsString(), 0xFFFFFFFF));
        }
        JsonArray lineJson = model.has("lines") ? model.getAsJsonArray("lines") : null;
        if (lineJson == null || lineJson.isEmpty()) {
            this.lines = new int[][]{{1, 1, 1}};
        } else {
            this.lines = new int[lineJson.size()][3];
            for (int i = 0; i < lineJson.size(); i++) {
                JsonArray l = lineJson.get(i).getAsJsonArray();
                for (int k = 0; k < 3; k++) {
                    lines[i][k] = Mth.clamp(l.get(k).getAsInt(), 0, 2);
                }
            }
        }
        if (model.has("roles")) {
            for (JsonElement e : model.getAsJsonArray("roles")) {
                JsonObject o = e.getAsJsonObject();
                if (o.has("id")) {
                    roles.put(o.get("id").getAsString(), o);
                }
            }
        }
        java.util.Random rnd = new java.util.Random(no * 31L);
        int[] pos = state.getIntArray("pos");
        for (int i = 0; i < 3; i++) {
            reel[i].pos = pos.length == 3 && pos[i] >= 0 ? pos[i] : rnd.nextInt(n);
        }
        lampOn = state.getBoolean("lamp");
        bet = state.getInt("bet");
    }

    /** リール r の位置 pos で、段 row（0 上・1 中・2 下）に見える図柄（サーバーの ReelControl.symbolAt と同じ）。 */
    private char symbolAt(int r, int pos, int row) {
        return reels[r].charAt(Math.floorMod(pos + row - 1, n));
    }

    /**
     * 12月5日：揃った役（サーバーの「aligned」）の形が、どの有効ラインに揃ったか（12月6日から中段・上段・下段・斜め）。チェリーは左のリールの段。
     * 見せ方だけ（払い出しはサーバーのとおり）。
     */
    private void findWinLines(String aligned) {
        winLines.clear();
        winCells.clear();
        if (aligned == null || aligned.isEmpty() || aligned.endsWith(":miss")) {
            return;
        }
        JsonObject role = roles.get(aligned);
        if (role == null || !role.has("pattern")) {
            return;
        }
        String pattern = role.get("pattern").getAsString();
        int[] pos = new int[3];
        for (int i = 0; i < 3; i++) {
            pos[i] = reel[i].target >= 0 ? reel[i].target : Math.floorMod((int) Math.round(reel[i].pos), n);
        }
        String kind = role.has("type") ? role.get("type").getAsString() : "line";
        if ("cherry".equals(kind) || pattern.length() == 1) {
            JsonArray rowJson = role.has("rows") ? role.getAsJsonArray("rows") : null;
            int count = rowJson == null ? 3 : rowJson.size();
            for (int k = 0; k < count; k++) {
                int row = rowJson == null ? k : rowJson.get(k).getAsInt();
                if (row >= 0 && row <= 2 && symbolAt(0, pos[0], row) == pattern.charAt(0)) {
                    winCells.add(new int[]{0, row});
                }
            }
            return;
        }
        if (pattern.length() < 3) {
            return;
        }
        for (int[] line : lines) {
            boolean ok = true;
            for (int r = 0; r < 3 && ok; r++) {
                ok = symbolAt(r, pos[r], line[r]) == pattern.charAt(r);
            }
            if (ok) {
                winLines.add(line);
                for (int r = 0; r < 3; r++) {
                    winCells.add(new int[]{r, line[r]});
                }
            }
        }
    }

    private String label(String key, String fallback) {
        return labels.has(key) ? labels.get(key).getAsString() : fallback;
    }

    @Override
    protected String holdingText() {
        return Component.translatable("screen.amemaru.parlor.medals", num(state.getLong("medals"))).getString();
    }

    /** 12月22日：ボーナス中（BIG・REG）は「七つ星のボーナス」を流す。 */
    @Override
    protected String musicKey() {
        return state.getString("bonus").isEmpty() ? "" : CasinoMusic.SLOT_BONUS;
    }

    @Override
    protected void initMachine() {
        lastFrame = System.currentTimeMillis();
    }

    // ================================================================ 操作

    private int cabX() {
        return left + 6;
    }

    private int reelX(int i) {
        int total = REEL_W * 3 + REEL_GAP * 2;
        return cabX() + (244 - total) / 2 + i * (REEL_W + REEL_GAP);
    }

    private int reelY() {
        return top + 82;
    }

    private void pullLever() {
        long now = System.currentTimeMillis();
        if (gameActive || waitingStart) {
            return;
        }
        if (now - lastLeverAt < waitMs) {
            // ウェイト（本物と同じく、1ゲームの最短の時間）：待つ間は回らない
            return;
        }
        waitingStart = true;
        lastLeverAt = now;
        ParlorDraw.play(SoundEvents.UI_BUTTON_CLICK.get(), 0.5F, 0.6F);
        // 12月6日：レバーをたたく「ガコッ」
        sounds.now(SoundEvents.LEVER_CLICK, 0.35F, 1.35F);
        send("lever");
    }

    private void pressStop(int i) {
        long now = System.currentTimeMillis();
        Reel r = reel[i];
        if (!gameActive || r.stage != 1 || now < stopsEnabledAt) {
            return;
        }
        int press = Math.floorMod((int) Math.round(r.pos), n);
        r.pos = press;
        r.pressed = press;
        r.stage = 2;
        buttonAt[i] = now;
        ParlorDraw.play(SoundEvents.UI_BUTTON_CLICK.get(), 0.45F, 1.5F);
        CompoundTag args = new CompoundTag();
        args.putInt("reel", i);
        args.putInt("pos", press);
        send("stop", args);
    }

    /** 自動の確認の写真：レバー（ウェイトは待たない）。 */
    public void ciLever() {
        lastLeverAt = 0;
        pullLever();
    }

    /** 自動の確認の写真：その図柄が中段に止まるようにねらって押す（目押し。図柄の2コマ手前。左はチェリーのとなりの所をさける）。 */
    public void ciAim(int i, char symbol) {
        Reel r = reel[i];
        if (!gameActive || r.stage != 1) {
            return;
        }
        String strip = reels[i];
        int press = -1;
        for (int k = 0; k < n; k++) {
            if (strip.charAt(k) != symbol) {
                continue;
            }
            boolean cherry = strip.charAt(Math.floorMod(k - 1, n)) == 'C' || strip.charAt(Math.floorMod(k + 1, n)) == 'C';
            if (i != 0 || !cherry) {
                press = Math.floorMod(k + 2, n);
                break;
            }
        }
        if (press < 0) {
            pressStop(i);
            return;
        }
        r.pos = press;
        r.pressed = press;
        r.stage = 2;
        CompoundTag args = new CompoundTag();
        args.putInt("reel", i);
        args.putInt("pos", press);
        send("stop", args);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            pullLever();
            return true;
        }
        if (key == GLFW.GLFW_KEY_Z || key == GLFW.GLFW_KEY_1) {
            pressStop(0);
            return true;
        }
        if (key == GLFW.GLFW_KEY_X || key == GLFW.GLFW_KEY_2) {
            pressStop(1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_C || key == GLFW.GLFW_KEY_3) {
            pressStop(2);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            int y = top + 198;
            for (int i = 0; i < 3; i++) {
                int x = reelX(i) + 7;
                if (mx >= x && mx < x + 30 && my >= y && my < y + 14) {
                    pressStop(i);
                    return true;
                }
            }
            int lx = cabX() + 14;
            int ly = top + 186;
            if (mx >= lx - 2 && mx < lx + 26 && my >= ly - 2 && my < ly + 40) {
                pullLever();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    // ================================================================ サーバーから

    /** レバー・止めボタン・払い出しの知らせ。 */
    public void onSlot(CompoundTag t) {
        long now = System.currentTimeMillis();
        if (t.contains("error")) {
            waitingStart = false;
            lastLeverAt = 0;
            error = Component.translatable(t.getString("error")).getString();
            errorUntil = now + 2500;
            ParlorDraw.play(SoundEvents.NOTE_BLOCK_BASS.get(), 0.5F, 0.6F);
            return;
        }
        switch (t.getString("type")) {
            case "start" -> onStart(t, now);
            case "stop" -> onStopped(t.getInt("reel"), t.getInt("at"), now);
            case "result" -> onResult(t, now);
            default -> {
            }
        }
    }

    private void onStart(CompoundTag t, long now) {
        waitingStart = false;
        gameActive = true;
        lastPay = 0;
        winLines.clear();
        winCells.clear();
        bet = t.getInt("bet");
        state.putLong("medals", t.getLong("medals"));
        effect = t.getString("effect");
        navOrder = t.getInt("nav");
        long delay = switch (effect) {
            case "freeze" -> 2600;
            case "late" -> 450;
            default -> 0;
        };
        startDelayUntil = now + delay;
        stopsEnabledAt = startDelayUntil + 450;
        for (Reel r : reel) {
            r.stage = 1;
            r.pressed = -1;
            r.target = -1;
        }
        if ("freeze".equals(effect)) {
            ParlorDraw.play(SoundEvents.BEACON_DEACTIVATE, 0.7F, 0.6F);
            // 12月6日：フリーズの間、胸の音が2つ
            sounds.later(now, 700, SoundEvents.WARDEN_HEARTBEAT, 0.7F, 0.8F);
            sounds.later(now, 1500, SoundEvents.WARDEN_HEARTBEAT, 0.8F, 0.9F);
        } else if ("late".equals(effect)) {
            ParlorDraw.play(SoundEvents.CHAIN_FALL, 0.6F, 0.5F);
        } else {
            ParlorDraw.play(SoundEvents.ITEM_PICKUP, 0.2F, 0.5F);
        }
        // 12月6日：メダルを掛ける「ピッピッピッ」（リプレイのときは掛けずに、小さく「ピン」）と、リールが回り始める音
        startedStops = 0;
        if (t.getBoolean("free")) {
            sounds.now(SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.get(), 0.25F, 2.0F);
        } else {
            for (int i = 0; i < bet; i++) {
                sounds.later(now, i * 60L, SoundEvents.NOTE_BLOCK_BIT.get(), 0.14F, 1.7F + i * 0.1F);
            }
        }
        sounds.later(now, Math.max(150, startDelayUntil - now), SoundEvents.PISTON_EXTEND, 0.12F, 1.8F);
        if (t.getBoolean("lampNow")) {
            rainbowLamp = "rainbow".equals(effect);
            if ("freeze".equals(effect)) {
                lampLitAt = startDelayUntil - 600;
            } else {
                lightLamp(now);
            }
        }
        if (t.getBoolean("lamp") && !lampOn) {
            // もう光っている（前のゲームで光った・管理者が決めた）
            lampOn = true;
            lampLitAt = now;
        }
        if (t.getBoolean("free")) {
            popups.add(new Popup("REPLAY", 0x7FC8FF, now + 900));
        }
        if (navOrder >= 0) {
            ParlorDraw.play(SoundEvents.NOTE_BLOCK_HARP.get(), 0.5F, 1.4F);
            sounds.later(now, 110, SoundEvents.NOTE_BLOCK_HARP.get(), 0.5F, 1.9F);
        }
        handleEvents(t.getList("events", Tag.TAG_STRING), now);
    }

    private void onStopped(int i, int at, long now) {
        Reel r = reel[i];
        if (r.pressed < 0) {
            r.pressed = Math.floorMod((int) Math.round(r.pos), n);
        }
        r.target = at;
        r.slip = Math.floorMod(r.pressed - at, n);
        r.slipStart = now;
        r.stage = r.slip == 0 ? 0 : 3;
        if (r.slip == 0) {
            r.pos = at;
            reelStopAt[i] = now;
            reelStopped(now);
        }
    }

    /**
     * 12月6日：リールが止まった「ドン」（止まった順に少し高く）。2つ目が止まって、役の形の7が有効ラインにテンパイしたら
     * 「キュイン」、スイカ・ノットなどの形なら「ピッ」。見せ方だけ（そろうかどうかはサーバーのとおり）。
     */
    private void reelStopped(long now) {
        startedStops++;
        float[] pitch = {0.85F, 0.95F, 1.05F};
        sounds.now(SoundEvents.NOTE_BLOCK_BASEDRUM.get(), 0.45F, pitch[Mth.clamp(startedStops - 1, 0, 2)]);
        if (startedStops != 2) {
            return;
        }
        int tenpai = 0;
        for (int[] line : lines) {
            for (JsonObject role : roles.values()) {
                String pattern = role.has("pattern") ? role.get("pattern").getAsString() : "";
                String kind = role.has("type") ? role.get("type").getAsString() : "line";
                if (pattern.length() != 3 || "cherry".equals(kind)) {
                    continue;
                }
                boolean ok = true;
                StringBuilder seen = new StringBuilder();
                for (int r = 0; r < 3 && ok; r++) {
                    if (reel[r].stage == 0 && reel[r].target >= 0) {
                        ok = symbolAt(r, reel[r].target, line[r]) == pattern.charAt(r);
                        seen.append(pattern.charAt(r));
                    }
                }
                if (!ok) {
                    continue;
                }
                // 7 のテンパイは「キュイン」。スイカ・ノット・BAR・星だけのテンパイは「ピッ」（リプレイ・ベル・ぶどうは、よくあるので鳴らさない）
                if (seen.indexOf("7") >= 0) {
                    tenpai = 2;
                } else if (seen.chars().allMatch(c -> "SKBX".indexOf(c) >= 0)) {
                    tenpai = Math.max(tenpai, 1);
                }
            }
        }
        if (tenpai == 2) {
            sounds.now(SoundEvents.NOTE_BLOCK_BELL.get(), 0.55F, 1.5F);
            sounds.later(now, 90, SoundEvents.NOTE_BLOCK_BELL.get(), 0.6F, 2.0F);
            sounds.later(now, 90, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F, 1.6F);
        } else if (tenpai == 1) {
            sounds.now(SoundEvents.NOTE_BLOCK_BIT.get(), 0.3F, 1.9F);
        }
    }

    /** 12月6日：揃った役ごとの音（リプレイ・ベル・チェリー・スイカ・ぶどう・ノット・チャンス目・ボーナス中の役）。 */
    private void winSound(String aligned, long now) {
        if (aligned == null || aligned.isEmpty()) {
            return;
        }
        if (aligned.endsWith(":miss")) {
            // 押し順をまちがえて取りこぼした
            sounds.now(SoundEvents.NOTE_BLOCK_BASS.get(), 0.35F, 0.8F);
            return;
        }
        JsonObject role = roles.get(aligned);
        String pattern = role != null && role.has("pattern") ? role.get("pattern").getAsString() : "";
        String kind = role != null && role.has("type") ? role.get("type").getAsString() : "line";
        if (role != null && role.has("replay") && role.get("replay").getAsBoolean()) {
            sounds.notes(now, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.get(), 0.45F, 80, 1.26F, 1.68F);
        } else if ("cherry".equals(kind)) {
            sounds.notes(now, SoundEvents.NOTE_BLOCK_CHIME.get(), 0.5F, 80, 1.5F, 2.0F);
        } else if (!state.getString("bonus").isEmpty()) {
            sounds.notes(now, SoundEvents.NOTE_BLOCK_PLING.get(), 0.45F, 70, 1.5F, 2.0F);
        } else if (pattern.equals("RRB")) {
            sounds.notes(now, SoundEvents.NOTE_BLOCK_BIT.get(), 0.4F, 70, 1.0F, 1.33F, 1.78F, 2.0F);
        } else if (pattern.indexOf('L') >= 0) {
            sounds.notes(now, SoundEvents.NOTE_BLOCK_BELL.get(), 0.45F, 90, 1.26F, 1.68F);
        } else if (pattern.indexOf('S') >= 0) {
            sounds.notes(now, SoundEvents.NOTE_BLOCK_XYLOPHONE.get(), 0.5F, 80, 1.0F, 1.26F, 1.5F);
        } else if (pattern.indexOf('G') >= 0) {
            sounds.notes(now, SoundEvents.NOTE_BLOCK_COW_BELL.get(), 0.4F, 80, 1.2F, 1.5F);
        } else if (pattern.indexOf('K') >= 0) {
            sounds.now(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 1.3F);
            sounds.later(now, 90, SoundEvents.NOTE_BLOCK_PLING.get(), 0.5F, 1.8F);
        } else if (!"bonus".equals(kind)) {
            sounds.now(SoundEvents.NOTE_BLOCK_PLING.get(), 0.4F, 1.6F);
        }
    }

    private void onResult(CompoundTag t, long now) {
        gameActive = false;
        navOrder = -1;
        lastPay = t.getInt("payout");
        findWinLines(t.getString("aligned"));
        winSound(t.getString("aligned"), now);
        onState(t.getCompound("state"));
        onRecord(t.getCompound("record"));
        bet = state.getInt("bet");
        if (lastPay > 0) {
            for (int i = 0; i < Math.min(15, lastPay); i++) {
                coins.add(new float[]{(float) (Math.random() * 40 - 20), (float) (-i * 6), (float) (Math.random() * 0.6 + 0.6)});
            }
            ParlorDraw.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.35F, 1.2F + Math.min(0.6F, lastPay / 30.0F));
            // 11月28日：揃った段が光り、メダルが弧を描いて受け皿へ落ちる（クレジットは1枚ずつ増えて見える）
            winAt = now;
            int cx = cabX() + 122;
            for (int i = 0; i < Math.min(24, lastPay); i++) {
                fx.medal(cx + (float) (Math.random() * 60 - 30), reelY() + ROW_H * 3 + 2, (float) (Math.random() - 0.5) * 0.12F,
                        -0.18F - (float) Math.random() * 0.12F, 1600);
            }
        }
        if (t.getBoolean("lampNow")) {
            rainbowLamp = "rainbow".equals(effect) || rainbowLamp;
            lightLamp(now);
        }
        String started = t.getString("bonusStarted");
        if (!started.isEmpty()) {
            lampOn = false;
            bannerText = "big".equals(started) ? label("big", "BIG BONUS") : label("reg", "REGULAR BONUS");
            bannerColor = "big".equals(started) ? 0xFF4060 : 0x60A0FF;
            bannerUntil = now + 3500;
            bannerStart = now;
            bannerCount = -1;
            ParlorDraw.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6F, 1.0F);
            ParlorDraw.play(SoundEvents.PLAYER_LEVELUP, 0.5F, 1.2F);
            // 12月22日：「大当たり！」の曲のあと、ボーナス中のBGM（CasinoMusic）
            CasinoMusic.fanfare();
            // 11月28日：光と紙吹雪（BIG は虹、REG は青）
            fx.flash(0xFFFFFFFF, 260);
            fx.confetti(cabX() + 6, cabX() + 238, top + 8, "big".equals(started) ? 90 : 50,
                    "big".equals(started) ? null : new int[]{0xFF60A0FF, 0xFFB0D8FF, 0xFFFFFFFF});
            fx.ring(cabX() + 122, top + 121, bannerColor | 0xFF000000, 600, 80);
        }
        if (!t.getString("bonusEnded").isEmpty()) {
            bannerText = Component.translatable("screen.amemaru.parlor.bonus_end", t.getInt("bonusPaid")).getString();
            bannerColor = 0xFFE070;
            bannerUntil = now + 2500;
            bannerStart = now;
            bannerCount = t.getInt("bonusPaid");
            ParlorDraw.play(SoundEvents.NOTE_BLOCK_CHIME.get(), 0.6F, 1.0F);
            // 12月6日：ボーナスの終わりの、しずかな下がりの音
            sounds.notes(now, SoundEvents.NOTE_BLOCK_CHIME.get(), 0.45F, 160, 1.5F, 1.26F, 1.0F, 1.5F);
        }
        if (!state.getBoolean("lamp") && started.isEmpty()) {
            lampOn = false;
        }
        handleEvents(t.getList("events", Tag.TAG_STRING), now);
    }

    private void handleEvents(ListTag events, long now) {
        for (int i = 0; i < events.size(); i++) {
            String e = events.getString(i);
            if (e.startsWith("add:")) {
                popups.add(new Popup("+" + e.substring(4) + "G", 0xFFE060, now + 1800));
                ParlorDraw.play(SoundEvents.NOTE_BLOCK_PLING.get(), 0.6F, 1.8F);
                sounds.later(now, 90, SoundEvents.NOTE_BLOCK_PLING.get(), 0.6F, 2.0F);
            } else if ("cz_start".equals(e)) {
                bannerText = label("cz", "CHANCE ZONE");
                bannerColor = 0x7FE0FF;
                bannerUntil = now + 2200;
                bannerStart = now;
                bannerCount = -1;
                ParlorDraw.play(SoundEvents.NOTE_BLOCK_BIT.get(), 0.6F, 1.6F);
                sounds.notes(now, SoundEvents.NOTE_BLOCK_BIT.get(), 0.45F, 80, 1.2F, 1.5F, 1.8F, 2.0F);
            } else if ("cz_hit".equals(e)) {
                popups.add(new Popup("★", ParlorDraw.rainbow(now, 1200, 0) & 0xFFFFFF, now + 1500));
                ParlorDraw.play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.6F);
            } else if ("at_start".equals(e) || "cz_success".equals(e)) {
                bannerText = label("at", "AT") + "!!";
                bannerColor = -1;
                bannerUntil = now + 3500;
                bannerStart = now;
                bannerCount = -1;
                ParlorDraw.play(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.7F, 1.0F);
                ParlorDraw.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6F, 1.1F);
                fx.flash(0xFFFFFFFF, 260);
                fx.confetti(cabX() + 6, cabX() + 238, top + 8, 100, new int[]{0xFFFFD040, 0xFFFFF0A0, 0xFFFF8040, 0xFFFFFFFF});
                fx.ring(cabX() + 122, top + 121, 0xFFFFD040, 600, 80);
            } else if ("cz_fail".equals(e)) {
                popups.add(new Popup(Component.translatable("screen.amemaru.parlor.cz_fail").getString(), 0xA0A0C0, now + 1800));
                sounds.notes(now, SoundEvents.NOTE_BLOCK_DIDGERIDOO.get(), 0.45F, 180, 0.9F, 0.7F);
            } else if ("ceiling".equals(e)) {
                popups.add(new Popup(Component.translatable("screen.amemaru.parlor.ceiling").getString(), 0xFF8060, now + 2500));
                sounds.now(SoundEvents.BELL_BLOCK, 0.6F, 1.2F);
                sounds.notes(now + 120, SoundEvents.NOTE_BLOCK_BIT.get(), 0.4F, 70, 1.5F, 2.0F, 1.5F, 2.0F);
            } else if (e.startsWith("at_end:")) {
                bannerText = Component.translatable("screen.amemaru.parlor.at_end", e.substring(7)).getString();
                bannerColor = 0xFFE070;
                bannerUntil = now + 3000;
                bannerStart = now;
                bannerCount = -1;
                // 12月6日：AT の終わりの音（おつかれさま）
                sounds.notes(now, SoundEvents.NOTE_BLOCK_BELL.get(), 0.45F, 150, 1.5F, 1.26F, 1.0F, 1.5F, 2.0F);
            }
        }
    }

    private void lightLamp(long now) {
        lampOn = true;
        lampLitAt = now;
        ParlorDraw.play(SoundEvents.NOTE_BLOCK_BELL.get(), 0.9F, 2.0F);
        ParlorDraw.play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.7F);
        // 11月28日：光った瞬間に、光の輪と火花（虹のときは虹の火花）
        float lx = lampCenterX();
        float ly = lampCenterY();
        fx.ring(lx, ly, rainbowLamp ? 0xFFFFFFFF : glowColor | 0xFF000000, 520, 34);
        fx.burst(lx, ly, rainbowLamp ? 30 : 18, rainbowLamp ? 0 : glowColor | 0xFF000000, 0.12F, ParlorFx.STAR);
    }

    private float lampCenterX() {
        return reelX(0) - 6 - 26 + 11;
    }

    private float lampCenterY() {
        return reelY() - 4 + ROW_H * 3 + 8 - 26 + 11;
    }

    // ================================================================ 描く

    private void step(long now) {
        long dt = Math.min(100, now - lastFrame);
        lastFrame = now;
        for (Reel r : reel) {
            if (r.stage == 1 || r.stage == 2 && r.pressed < 0) {
                if (now >= startDelayUntil) {
                    r.pos -= speed * dt;
                }
            } else if (r.stage == 3) {
                double p = Math.min(1.0, (now - r.slipStart) / (r.slip * 45.0));
                r.pos = r.pressed - r.slip * p;
                if (p >= 1.0) {
                    r.pos = r.target;
                    r.stage = 0;
                    reelStopAt[java.util.Arrays.asList(reel).indexOf(r)] = now;
                    ParlorDraw.play(SoundEvents.UI_BUTTON_CLICK.get(), 0.25F, 1.9F);
                    reelStopped(now);
                }
            }
            r.pos = ((r.pos % n) + n) % n;
        }
        // 12月22日：ボーナス中の音は、BGM（CasinoMusic「七つ星のボーナス」）に替えた（前の、640ミリ秒ごとの小さな音はやめる）
    }

    @Override
    protected void renderMachine(GuiGraphics g, int mouseX, int mouseY, float partial, long now) {
        step(now);
        int cx = cabX();
        int cw = 244;
        boolean bonus = !state.getString("bonus").isEmpty();
        boolean at = state.getInt("atGames") > 0;
        boolean freeze = now < startDelayUntil && "freeze".equals(effect);
        // 筐体
        ParlorDraw.bevel(g, cx, top + 4, cw, H - 8, frameColor);
        g.fill(cx + 4, top + 8, cx + cw - 4, top + H - 12, ParlorDraw.darker(frameColor, 0.35F));
        // 筐体のふちのランプ
        for (int i = 0; i < 18; i++) {
            float phase = (now / 90.0F + i) % 18;
            int c = bonus || at ? ParlorDraw.rainbow(now, 1500, i / 18.0F) : phase < 2 ? accent : ParlorDraw.darker(accent, 0.6F);
            if (freeze) {
                c = 0xFF101010;
            }
            g.fill(cx + 6 + i * 13, top + 6, cx + 14 + i * 13, top + 8, c);
        }
        // 11月28日：筐体の両わきのランプ（待ち：ゆっくり上下・回転：追いかけ・ランプが光っている：明るく脈・ボーナス：虹の波）
        boolean anyLamp = lampOn && now >= lampLitAt && "a".equals(type);
        for (int k = 0; k < 10; k++) {
            int ly = top + 34 + k * 13;
            int c;
            if (freeze) {
                c = 0xFF101010;
            } else if (bonus || at) {
                c = ParlorDraw.rainbow(now, 1200, k / 10.0F);
            } else if (anyLamp) {
                c = ParlorDraw.mix(0xFF000000, glowColor | 0xFF000000, 0.6F + 0.4F * (float) Math.sin(now / 140.0 + k * 0.5));
            } else if (gameActive) {
                c = (now / 70 + k) % 10 < 2 ? accent : ParlorDraw.darker(accent, 0.6F);
            } else {
                float b = 0.35F + 0.35F * (float) Math.sin(now / 500.0 - k * 0.6);
                c = ParlorDraw.mix(0xFF000000, accent, b);
            }
            g.fill(cx + 3, ly, cx + 6, ly + 9, c);
            g.fill(cx + cw - 6, ly, cx + cw - 3, ly + 9, c);
        }
        // 機種の名前
        ParlorDraw.bigCentered(g, font, modelName(), cx + cw / 2, top + 20, 1.5F, accent, 0xFF000000);
        // 液晶（AT）・飾りの窓（Aタイプ）
        renderLcd(g, cx + 10, top + 32, cw - 20, 42, now, freeze);
        // リールの窓
        int rx = reelX(0) - 6;
        int ry = reelY() - 4;
        int rw = REEL_W * 3 + REEL_GAP * 2 + 12;
        int rh = ROW_H * 3 + 8;
        ParlorDraw.inset(g, rx, ry, rw, rh, 0x101014);
        for (int i = 0; i < 3; i++) {
            renderReel(g, i, now, bonus, freeze);
        }
        // 11月28日：揃った図柄が光って脈を打つ（12月5日：揃ったライン（12月6日から中段・上段・下段・斜め）の3つ。チェリーは左の1つ。
        // 見つからないときは前と同じ中段）。ラインの線も走る
        if (winAt > 0 && now - winAt < 1400 && !gameActive) {
            float pulse = 0.25F + 0.2F * (float) Math.sin((now - winAt) / 80.0);
            int wc = ParlorDraw.rainbow(now, 900, 0);
            List<int[]> cells = winCells;
            if (cells.isEmpty()) {
                cells = List.of(new int[]{0, 1}, new int[]{1, 1}, new int[]{2, 1});
            }
            for (int[] c : cells) {
                int x0 = reelX(c[0]);
                int y0 = reelY() + c[1] * ROW_H;
                g.fill(x0, y0, x0 + REEL_W, y0 + ROW_H, ParlorDraw.alpha(wc, pulse));
                g.fill(x0, y0, x0 + REEL_W, y0 + 1, ParlorDraw.alpha(0xFFFFFF, 0.8F));
                g.fill(x0, y0 + ROW_H - 1, x0 + REEL_W, y0 + ROW_H, ParlorDraw.alpha(0xFFFFFF, 0.8F));
            }
            float run = Math.min(1.0F, (now - winAt) / 260.0F);
            for (int[] line : winLines) {
                float x0 = reelX(0) + 4;
                float y0 = reelY() + line[0] * ROW_H + ROW_H / 2.0F;
                float x1 = reelX(2) + REEL_W - 4;
                float y1 = reelY() + line[2] * ROW_H + ROW_H / 2.0F;
                float xe = x0 + (x1 - x0) * run;
                float ye = y0 + (y1 - y0) * run;
                for (int d = -1; d <= 1; d++) {
                    ParlorDraw.line(g, x0, y0 + d, xe, ye + d, d == 0 ? 0xFFFFFFFF : ParlorDraw.alpha(wc, 0.9F));
                }
            }
        }
        // 有効ライン（12月6日：中段・上段・下段と斜め2本の5本。左のふちの印は左のリールの段、右のふちの印は右のリールの段。
        // 横のラインはまっすぐの印、斜めのラインは、その段の印の少し内がわ（上段なら下・下段なら上）から傾けた印で、重ならない）。
        // 揃ったラインは虹色
        for (int[] line : lines) {
            boolean won = lastPay > 0 && !gameActive && (winLines.isEmpty() ? line[0] == 1 && line[2] == 1 : winLines.contains(line));
            int lc = (won ? ParlorDraw.rainbow(now, 900, 0) : 0x80FF3050) | 0xFF000000;
            int ly0 = reelY() + line[0] * ROW_H + ROW_H / 2;
            int ly2 = reelY() + line[2] * ROW_H + ROW_H / 2;
            if (line[0] == line[2]) {
                g.fill(rx - 8, ly0 - 1, rx - 1, ly0 + 1, lc);
                g.fill(rx + rw + 1, ly2 - 1, rx + rw + 8, ly2 + 1, lc);
            } else {
                // 左から見て、下がる（1）か上がる（−1）か
                int dir = line[2] > line[0] ? 1 : -1;
                for (int d = 0; d < 2; d++) {
                    ParlorDraw.line(g, rx - 8, ly0 + dir * 4 + d, rx - 2, ly0 + dir * 8 + d, lc);
                    ParlorDraw.line(g, rx + rw + 1, ly2 - dir * 8 + d, rx + rw + 7, ly2 - dir * 4 + d, lc);
                }
            }
        }
        // 押し順ナビ（AT）
        if (navOrder >= 0 && gameActive) {
            int[] order = ORDERS[navOrder];
            for (int k = 0; k < 3; k++) {
                int reelIndex = order[k];
                if (reel[reelIndex].stage != 1) {
                    continue;
                }
                int x = reelX(reelIndex) + REEL_W / 2;
                float pulse = 0.6F + 0.4F * (float) Math.sin(now / 120.0);
                ParlorDraw.glow(g, x - 9, reelY() - 2, 18, 16, 0xFF2040, pulse);
                ParlorDraw.bigCentered(g, font, String.valueOf(k + 1), x, reelY() + 6, 1.6F, 0xFFFFFF, 0xFF600010);
            }
        }
        // 告知ランプ（Aタイプ）
        if ("a".equals(type)) {
            renderLamp(g, rx - 26, ry + rh - 26, now, freeze);
        }
        // クレジット・払い出し・BET
        int dy = top + 166;
        g.drawString(font, "CREDIT", cx + 14, dy, 0xB0A8C0, false);
        // 11月28日：払い出しのメダルが受け皿に落ちるたびに、クレジットが1枚ずつ増えて見える
        long realCredit = Math.min(50, state.getLong("medals"));
        int landed = fx.landedMedals(top + H - 22);
        if (shownCredit < 0 || shownCredit > realCredit || gameActive && lastPay == 0) {
            shownCredit = realCredit;
        } else if (shownCredit < realCredit) {
            if (landed > 0) {
                shownCredit = Math.min(realCredit, shownCredit + landed);
                ParlorDraw.play(SoundEvents.CHAIN_PLACE, 0.15F, 1.8F);
            }
            if (now - creditStepAt > 45) {
                creditStepAt = now;
                shownCredit++;
                // 12月6日：クレジットが1枚増えるたびの「チャッ」
                sounds.now(SoundEvents.NOTE_BLOCK_HAT.get(), 0.1F, 1.9F);
            }
        }
        ParlorDraw.segments(g, cx + 14, dy + 10, shownCredit, 2, 0xFFFF3030, 0xFF301010, 6);
        g.drawString(font, "PAY", cx + cw - 52, dy, 0xB0A8C0, false);
        ParlorDraw.segments(g, cx + cw - 52, dy + 10, lastPay, 3, 0xFFFF3030, 0xFF301010, 6);
        for (int i = 0; i < 3; i++) {
            boolean lit = i < bet && (gameActive || waitingStart);
            ParlorDraw.disc(g, cx + cw / 2 - 16 + i * 16, dy + 14, 4, lit ? 0xFFFFD040 : 0xFF403020);
        }
        g.drawString(font, "BET", cx + cw / 2 - 8, dy + 22, 0x908898, false);
        // レバー
        int lx = cx + 14;
        int lyy = top + 186;
        // 11月28日：レバーは、たたかれて下がり、ばねで少し行き過ぎてから戻る
        long sinceLever = now - lastLeverAt;
        float lever;
        if (waitingStart && sinceLever < 90) {
            lever = ParlorFx.easeOut(sinceLever / 90.0F);
        } else if (waitingStart) {
            lever = 1.0F;
        } else if (sinceLever < 90) {
            lever = ParlorFx.easeOut(sinceLever / 90.0F);
        } else if (sinceLever < 420) {
            float k = (sinceLever - 90) / 330.0F;
            lever = 1.0F - ParlorFx.easeOutBack(k) * 1.0F;
        } else {
            lever = 0.0F;
        }
        int ballY = lyy + 8 + Math.round(22 * lever);
        g.fill(lx + 10, lyy + 8, lx + 14, lyy + 34, 0xFF909098);
        g.fill(lx + 11, Math.min(ballY, lyy + 8), lx + 13, Math.max(ballY, lyy + 8) + 1, 0xFFB8B8C0);
        ParlorDraw.disc(g, lx + 12, ballY, 8, 0xFFE02030);
        ParlorDraw.disc(g, lx + 10, ballY - 2, 3, 0xFFFF8090);
        // 止めボタン
        for (int i = 0; i < 3; i++) {
            int bx = reelX(i) + 7;
            int by = top + 198;
            boolean ready = gameActive && reel[i].stage == 1 && now >= stopsEnabledAt;
            int c = ready ? 0xFF30A0FF : 0xFF303848;
            if (ready && navOrder >= 0 && ORDERS[navOrder][stopIndex()] == i) {
                c = (now / 150) % 2 == 0 ? 0xFFFF3050 : 0xFF30A0FF;
            }
            // 11月28日：押した止めボタンは、少しへこんで暗くなる
            boolean pushed = now - buttonAt[i] < 160;
            int press = pushed ? 2 : 0;
            ParlorDraw.bevel(g, bx, by + press, 30, 14 - press, (pushed ? ParlorDraw.darker(c, 0.6F) : c) & 0xFFFFFF);
            g.drawString(font, new String[]{"Z", "X", "C"}[i], bx + 12, by + 3 + press / 2, ready ? 0xFFFFFF : 0x808090, false);
        }
        // 受け皿のメダル
        renderCoins(g, cx + cw / 2, top + H - 24, now);
        // 待つ・知らせ
        if (!gameActive && !waitingStart) {
            long wait = waitMs - (now - lastLeverAt);
            String hint = wait > 0 ? "WAIT" : Component.translatable("screen.amemaru.parlor.lever_hint").getString();
            g.drawString(font, hint, cx + cw / 2 - font.width(hint) / 2, top + 220, wait > 0 ? 0xFF8060 : 0x9AA0B8, false);
        }
        if (now < errorUntil) {
            ParlorDraw.bigCentered(g, font, error, cx + cw / 2, top + 120, 1.0F, 0xFF6060, 0xFF000000);
        }
        // 大きな知らせ（BIG・AT など）
        if (now < bannerUntil) {
            float a = Mth.clamp((bannerUntil - now) / 400.0F, 0, 1);
            int c = bannerColor < 0 ? ParlorDraw.rainbow(now, 900, 0) : bannerColor;
            // 11月28日：帯は右から行き過ぎるように飛びこみ、文字は1文字ずつ波打つ。終わりの帯は、払い出しを数え上げる
            float in = ParlorFx.easeOutBack(Math.min(1.0F, (now - bannerStart) / 320.0F));
            int off = Math.round((1.0F - in) * (cw + 20));
            g.fill(cx + 8 + off, top + 108, cx + cw - 8 + off, top + 134, ParlorDraw.alpha(0x000000, 0.7F * a));
            g.fill(cx + 8 + off, top + 108, cx + cw - 8 + off, top + 109, ParlorDraw.alpha(c | 0xFF000000, a));
            g.fill(cx + 8 + off, top + 133, cx + cw - 8 + off, top + 134, ParlorDraw.alpha(c | 0xFF000000, a));
            String text = bannerText;
            if (bannerCount >= 0) {
                int counted = Math.round(bannerCount * ParlorFx.easeOut((now - bannerStart - 200) / 1000.0F));
                text = Component.translatable("screen.amemaru.parlor.bonus_end", Math.max(0, counted)).getString();
            }
            int textW = font.width(text);
            float scale = 1.8F;
            float tx = cx + cw / 2.0F + off - textW * scale / 2.0F;
            for (int k = 0; k < text.length(); k++) {
                String ch = String.valueOf(text.charAt(k));
                float chW = font.width(ch) * scale;
                float wave = bannerCount >= 0 ? 0.0F : (float) Math.sin(now / 90.0 - k * 0.6) * 2.0F;
                ParlorDraw.bigCentered(g, font, ch, Math.round(tx + chW / 2.0F), Math.round(top + 121 + wave), scale, c | 0xFF000000, 0xFF000000);
                tx += chW;
            }
        }
        for (int i = popups.size() - 1; i >= 0; i--) {
            Popup p = popups.get(i);
            if (now > p.until()) {
                popups.remove(i);
                continue;
            }
            float rise = (p.until() - now) / 1800.0F;
            ParlorDraw.bigCentered(g, font, p.text(), cx + cw / 2, top + 60 + (int) (rise * 10), 1.6F, p.color() | 0xFF000000, 0xFF000000);
        }
        // 紙吹雪・火花・メダル・光
        fx.render(g, now, cx, top + 4, cx + cw, top + H - 4);
        fx.renderFlash(g, cx + 4, top + 8, cw - 8, H - 20, now);
    }

    private static final int[][] ORDERS = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};

    private int stopIndex() {
        int k = 0;
        for (Reel r : reel) {
            if (r.stage != 1) {
                k++;
            }
        }
        return Math.min(2, k);
    }

    private void renderReel(GuiGraphics g, int i, long now, boolean bonus, boolean freeze) {
        int x = reelX(i);
        int y = reelY();
        int bg = bonus ? ParlorDraw.mix(0xFFF8F4E8, ParlorDraw.rainbow(now, 2000, i / 3.0F), 0.25F) : 0xFFF4F0E4;
        if (freeze) {
            bg = 0xFF404040;
        }
        g.fill(x, y, x + REEL_W, y + ROW_H * 3, bg);
        g.enableScissor(x, y, x + REEL_W, y + ROW_H * 3);
        Reel r = reel[i];
        double pos = r.pos;
        int base = (int) Math.floor(pos);
        int cy = y + ROW_H + ROW_H / 2;
        boolean spinning = r.stage == 1 && now >= startDelayUntil;
        // 11月28日：止まった瞬間に、リールが小さくはねる
        long sinceStop = now - reelStopAt[i];
        if (r.stage == 0 && sinceStop < 160) {
            cy += Math.round((float) Math.sin(sinceStop / 160.0 * Math.PI) * 3 * (1.0F - sinceStop / 160.0F));
        }
        for (int k = base - 2; k <= base + 3; k++) {
            char c = reels[i].charAt(Math.floorMod(k, n));
            float sy = (float) (cy + (k - pos) * ROW_H);
            if (spinning) {
                // 回っている間は、うしろに残像（下へ流れる）
                drawSymbolAlpha(g, c, x + REEL_W / 2, Math.round(sy - ROW_H * 0.3F), 0.3F);
                drawSymbolAlpha(g, c, x + REEL_W / 2, Math.round(sy - ROW_H * 0.6F), 0.14F);
            }
            drawSymbol(g, c, x + REEL_W / 2, Math.round(sy), spinning);
        }
        if (spinning) {
            // 流れる光の線
            for (int k = 0; k < 3; k++) {
                int ly = y + (int) ((now / 3 + k * 29 + i * 11) % (ROW_H * 3));
                g.fill(x + 2, ly, x + REEL_W - 2, ly + 1, ParlorDraw.alpha(0xFFFFFF, 0.25F));
            }
        }
        g.disableScissor();
        // 上と下の影（丸いリールに見せる）
        for (int s = 0; s < 6; s++) {
            int a = (int) (90 * (1 - s / 6.0F));
            g.fill(x, y + s, x + REEL_W, y + s + 1, a << 24);
            g.fill(x, y + ROW_H * 3 - s - 1, x + REEL_W, y + ROW_H * 3 - s, a << 24);
        }
    }

    /** 図柄を、うすく（残像）。 */
    private void drawSymbolAlpha(GuiGraphics g, char c, int cx, int cy, float alpha) {
        ResourceLocation tex = textures.get(c);
        if (tex == null) {
            return;
        }
        int s = 24;
        ParlorDraw.enableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(tex, cx - s / 2, cy - s / 2, 0, 0, s, s, s, s);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawSymbol(GuiGraphics g, char c, int cx, int cy, boolean blur) {
        ResourceLocation tex = textures.get(c);
        int s = 24;
        if (tex != null) {
            ParlorDraw.enableBlend();
            g.setColor(1.0F, 1.0F, 1.0F, blur ? 0.75F : 1.0F);
            g.blit(tex, cx - s / 2, cy - s / 2, 0, 0, s, s, s, s);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            int col = symbolColors.getOrDefault(c, 0xFF000000);
            ParlorDraw.bigCentered(g, font, String.valueOf(c), cx, cy, 2.0F, col, 0);
        }
    }

    private void renderLamp(GuiGraphics g, int x, int y, long now, boolean freeze) {
        // 結び目の形のランプ（4つの丸と真ん中）
        boolean lit = lampOn && now >= lampLitAt;
        int c;
        if (!lit) {
            c = 0xFF3A2030;
        } else if (rainbowLamp) {
            c = ParlorDraw.rainbow(now, 700, 0);
        } else {
            float pulse = 0.75F + 0.25F * (float) Math.sin((now - lampLitAt) / 160.0);
            c = ParlorDraw.mix(0xFF000000, glowColor, pulse);
        }
        if (freeze && (now / 120) % 2 == 0) {
            c = 0xFF101010;
        }
        if (lit) {
            ParlorDraw.glow(g, x - 2, y - 2, 24, 24, c, 0.35F);
            // 11月28日：光った瞬間から1秒ほど、回る光の筋
            long since = now - lampLitAt;
            if (since < 1200) {
                float k = since / 1200.0F;
                float len = 10 + 16 * ParlorFx.easeOut(k * 2.0F);
                for (int ray = 0; ray < 8; ray++) {
                    double a = ray / 8.0 * Math.PI * 2 + since / 260.0;
                    ParlorDraw.line(g, x + 11, y + 11, x + 11 + (float) Math.cos(a) * len, y + 11 + (float) Math.sin(a) * len,
                            ParlorDraw.alpha(c, 0.7F * (1.0F - k)));
                }
            }
        }
        int[][] dots = {{6, 6}, {16, 6}, {6, 16}, {16, 16}};
        for (int[] d : dots) {
            ParlorDraw.disc(g, x + d[0], y + d[1], 5, c);
        }
        ParlorDraw.disc(g, x + 11, y + 11, 4, lit ? 0xFFFFFFFF : 0xFF2A1828);
    }

    private void renderLcd(GuiGraphics g, int x, int y, int w, int h, long now, boolean freeze) {
        boolean bonus = !state.getString("bonus").isEmpty();
        int atGames = state.getInt("atGames");
        int czGames = state.getInt("czGames");
        int bg = freeze ? 0xFF000000 : screenColor;
        if ("at".equals(type) && atGames > 0) {
            bg = ParlorDraw.mix(screenColor, 0xFF802040, 0.5F + 0.2F * (float) Math.sin(now / 300.0));
        } else if ("at".equals(type) && czGames > 0) {
            bg = ParlorDraw.mix(screenColor, 0xFF205080, 0.6F);
        } else if (bonus) {
            bg = ParlorDraw.mix(screenColor, ParlorDraw.rainbow(now, 3000, 0), 0.35F);
        }
        ParlorDraw.inset(g, x, y, w, h, bg & 0xFFFFFF);
        if (freeze) {
            return;
        }
        // 星（背景）
        for (int i = 0; i < 14; i++) {
            int sx = x + 4 + (int) ((i * 53 + now / 40) % (w - 8));
            int sy = y + 4 + (i * 17) % (h - 8);
            g.fill(sx, sy, sx + 1, sy + 1, ParlorDraw.alpha(0xFFFFFF, 0.3F + 0.3F * ((i + now / 300) % 3) / 2.0F));
        }
        if ("at".equals(type)) {
            if (atGames > 0) {
                ParlorDraw.bigCentered(g, font, label("at", "AT"), x + w / 2, y + 10, 1.3F, ParlorDraw.rainbow(now, 1600, 0), 0xFF000000);
                ParlorDraw.bigCentered(g, font, Component.translatable("screen.amemaru.parlor.at_left", atGames,
                        state.getInt("atGot")).getString(), x + w / 2, y + 28, 1.0F, 0xFFFFFFFF, 0xFF000000);
            } else if (czGames > 0) {
                ParlorDraw.bigCentered(g, font, label("cz", "CZ"), x + w / 2, y + 10, 1.3F, 0xFF8FE8FF, 0xFF000000);
                ParlorDraw.bigCentered(g, font, Component.translatable("screen.amemaru.parlor.cz_left", czGames).getString(),
                        x + w / 2, y + 28, 1.0F, 0xFFFFFFFF, 0xFF000000);
            } else {
                ParlorDraw.bigCentered(g, font, label("stage", ""), x + w / 2, y + 12, 1.2F, accent, 0xFF000000);
                g.drawString(font, Component.translatable("screen.amemaru.parlor.games_now", rec("since")), x + 6, y + h - 11, 0x9AA8C8,
                        false);
            }
        } else if (bonus) {
            String b = state.getString("bonus");
            ParlorDraw.bigCentered(g, font, "big".equals(b) ? label("big", "BIG BONUS") : label("reg", "REGULAR BONUS"), x + w / 2, y + 12,
                    1.3F, ParlorDraw.rainbow(now, 1200, 0), 0xFF000000);
            ParlorDraw.bigCentered(g, font, Component.translatable("screen.amemaru.parlor.bonus_paid", state.getInt("bonusPaid"),
                    state.getInt("bonusCap")).getString(), x + w / 2, y + 28, 1.0F, 0xFFFFFFFF, 0xFF000000);
        } else {
            ParlorDraw.bigCentered(g, font, label("stage", ""), x + w / 2, y + 14, 1.4F, accent, 0xFF000000);
            g.drawString(font, Component.translatable("screen.amemaru.parlor.aim_hint"), x + 6, y + h - 11, 0x8A80A0, false);
        }
    }

    private void renderCoins(GuiGraphics g, int cx, int y, long now) {
        g.fill(cx - 40, y, cx + 40, y + 8, 0xFF202028);
        for (int i = coins.size() - 1; i >= 0; i--) {
            float[] c = coins.get(i);
            c[1] += c[2] * 3.0F;
            if (c[1] > 0) {
                coins.remove(i);
                continue;
            }
            ParlorDraw.disc(g, cx + c[0], y + c[1], 3, 0xFFE0E0E8);
        }
    }

    @Override
    protected void renderData(GuiGraphics g, int x, int y, long now) {
        boolean at = "at".equals(type);
        g.drawString(font, Component.translatable("screen.amemaru.parlor.data_today"), x, y, accent, false);
        int row = y + 12;
        dataLine(g, x, row, Component.translatable("screen.amemaru.parlor.d_games"), num(rec("games")), 0xFFFFFF);
        dataLine(g, x, row + 10, Component.translatable("screen.amemaru.parlor.d_since"), num(rec("since")), 0xFFE070);
        if (at) {
            dataLine(g, x, row + 20, Component.literal("AT"), num(rec("at")), 0xFF8080);
            dataLine(g, x, row + 30, Component.literal("CZ"), num(rec("cz")), 0x80C0FF);
        } else {
            dataLine(g, x, row + 20, Component.literal("BIG"), num(rec("big")), 0xFF6070);
            dataLine(g, x, row + 30, Component.literal("REG"), num(rec("reg")), 0x70A0FF);
            int hits = rec("big") + rec("reg");
            dataLine(g, x, row + 40, Component.translatable("screen.amemaru.parlor.d_combined"),
                    hits == 0 ? "-" : String.format(Locale.ROOT, "1/%.1f", rec("games") / (double) hits), 0xFFFFFF);
        }
        // 差枚の流れ（データの画面と同じ）
        int gy = row + 54;
        int gw = W - PANEL_X - 14;
        int gh = 34;
        ParlorDraw.inset(g, x, gy, gw, gh, 0x0E0C14);
        JsonArray slump = recordJson.has("slump") ? recordJson.getAsJsonArray("slump") : new JsonArray();
        ParlorDataScreen.graph(g, x, gy, gw, gh, slump);
        // 当たりの履歴
        JsonArray hits = recordJson.has("hitList") ? recordJson.getAsJsonArray("hitList") : new JsonArray();
        int hy = gy + gh + 4;
        for (int i = 0; i < Math.min(3, hits.size()); i++) {
            JsonObject h = hits.get(i).getAsJsonObject();
            String kind = h.get("kind").getAsString().toUpperCase(Locale.ROOT);
            g.drawString(font, kind + "  " + h.get("at").getAsInt() + "G", x, hy + i * 9, "BIG".equals(kind) ? 0xFF7080
                    : "AT".equals(kind) ? 0xFFB060 : 0x80A8FF, false);
        }
    }
}
