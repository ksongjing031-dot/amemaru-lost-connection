package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * キーの割り当て。設定の「操作設定」→「AMEMARU」から変えられる。
 *
 * <p>スキル枠6つの初期値は Phase 0-A のとおり R・G・V・Z・X・C（11月17日にご確認）。X と C はバニラの
 * 「ツールバーの保存・読み込み」を外して使う（{@link ToolbarKeys}）。ボイスチャットModの初期のキー（V・G）と重なるときは、
 * ボイスチャットの方のキーを変えて使う。</p>
 */
public final class KeyBindings {
    public static final String CATEGORY = "key.categories.amemaru";

    /** ステータス画面を開く（初期値：K）。 */
    public static final KeyMapping OPEN_STATUS = new KeyMapping(
            "key.amemaru.status",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            CATEGORY);

    /** スキルツリーを開く（初期値：J）。 */
    public static final KeyMapping OPEN_SKILL_TREE = new KeyMapping(
            "key.amemaru.skill_tree",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            CATEGORY);

    /** パーティの画面を開く（初期値：U。Phase 4。バニラのPはソーシャル操作の画面なので使わない）。 */
    public static final KeyMapping OPEN_PARTY = new KeyMapping(
            "key.amemaru.party",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_U,
            CATEGORY);

    /**
     * ダウン中に押し続けると、教会へ戻る（リタイア。初期値：H。11月22日のご指示）。H はバニラでもこのModでも使っていないキー。
     * スペースなどの動くキーは、ダウンした直後に押したままのことがあるので使わない。
     */
    public static final KeyMapping RETIRE = new KeyMapping(
            "key.amemaru.retire",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            CATEGORY);

    /**
     * 敵をロックする（初期値：B。11月24日のご指示「スキルにターゲットロックオン機能を追加しよう」）。押すたびに右どなりの敵へ移り、
     * 長押しで外す。B はバニラでは使っていない（Ctrl+B のナレーターとは別）。試作版のスキル枠5の初期値だったが、
     * 新しい初期値（R・G・V・Z・X・C）に移したので空いている。
     */
    public static final KeyMapping LOCK_ON = new KeyMapping(
            "key.amemaru.lock_on",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            CATEGORY);

    /**
     * ユニーク武器の固有スキル（初期値：Y。11月28日のご指示「ユニーク武器や装備には特殊効果や特殊スキルをつけましょう」【補完】）。
     * 固有スキルのある武器を手に持っているときだけ働く。Y は試作版のスキル枠6の初期値だったが、新しい初期値に移したので空いている。
     */
    public static final KeyMapping UNIQUE_SKILL = new KeyMapping(
            "key.amemaru.unique_skill",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            CATEGORY);

    /**
     * 「結び」（初期値：N。12月7日：最終決戦の段階5「結び」で、サーバー全体の合図（3・2・1）に合わせて押す。段階3「問いかけ」の間は、
     * 答えの画面をもう一度開く）【補完】。N はバニラでもこのModでも使っていないキー。
     */
    public static final KeyMapping MUSUBI = new KeyMapping(
            "key.amemaru.musubi",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            CATEGORY);

    /**
     * 声援のエモート（初期値：O。12月7日。その19の3の5：Phase 0-A 23章のユニーク「虹橋の旗」の「エモートで」【補完】）。両手を上げて
     * 振る。虹橋の旗を着けていると、まわりの味方の足が速くなる。O はバニラでもこのModでも使っていないキー。
     */
    public static final KeyMapping EMOTE = new KeyMapping(
            "key.amemaru.emote",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            CATEGORY);

    private static final int[] SKILL_DEFAULTS = {
            GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C};

    /** 試作版（11月17日まで）の初期値。これのままの人は、新しい初期値に移す（{@link ToolbarKeys}）。 */
    static final int[] OLD_SKILL_DEFAULTS = {
            GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_Y};

    static int defaultKey(int slot) {
        return SKILL_DEFAULTS[slot];
    }

    /** スキル枠1〜6。 */
    public static final KeyMapping[] SKILLS = new KeyMapping[SKILL_DEFAULTS.length];

    static {
        for (int i = 0; i < SKILLS.length; i++) {
            SKILLS[i] = new KeyMapping(
                    "key.amemaru.skill_" + (i + 1),
                    KeyConflictContext.IN_GAME,
                    InputConstants.Type.KEYSYM,
                    SKILL_DEFAULTS[i],
                    CATEGORY);
        }
    }

    private KeyBindings() {
    }
}
