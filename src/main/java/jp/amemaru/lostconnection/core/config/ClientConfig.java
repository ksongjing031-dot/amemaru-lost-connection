package jp.amemaru.lostconnection.core.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 見た目の設定（プレイヤーごと。{@code config/amemaru-client.toml}）。
 *
 * <p>Phase 1でHUD、Phase 2でスキルの操作と表示の設定を置いた。配信向けの設定は、使い始めるPhaseで足す。</p>
 */
public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;

    /** スキルの操作の方式（Phase 0-B 7章）。 */
    public enum SkillControl {
        /** スキル枠6つを、それぞれのキーに直接割り当てる（初期値）。 */
        KEYS,
        /** 左Altを押している間だけ、ホットバーの1〜6がスキルになる。 */
        HOTBAR_ALT
    }

    /**
     * 12月12日（Phase 9 その2）：演出の量（Phase 0-B 11章「描画：パーティクルと大きな演出はクライアントで作り、量に上限を設ける」）【補完】。
     * {@code scale} は粒を出す割合、{@code budget} は1tickに出せる粒の数、{@code visuals} は同時に出せる大きな演出の数。
     */
    public enum EffectsAmount {
        /** 多い：ふつうと同じ見た目で、上限だけ高い。 */
        HIGH(1.0, 1600, 512),
        /** ふつう（初期値）：これまでの見た目。たくさんの人が技を重ねたときだけ、上限で抑える。 */
        NORMAL(1.0, 800, 384),
        /** 少ない：粒を4割に減らし、上限も低い（重いパソコン向け）。 */
        LOW(0.4, 300, 192);

        private final double scale;
        private final int budget;
        private final int visuals;

        EffectsAmount(double scale, int budget, int visuals) {
            this.scale = scale;
            this.budget = budget;
            this.visuals = visuals;
        }

        public double scale() {
            return scale;
        }

        public int budget() {
            return budget;
        }

        public int visuals() {
            return visuals;
        }

        /** 次（多い → ふつう → 少ない → 多い）。 */
        public EffectsAmount next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public static final ForgeConfigSpec.DoubleValue HUD_SCALE;
    public static final ForgeConfigSpec.BooleanValue HUD_SHOW_NUMBERS;
    public static final ForgeConfigSpec.EnumValue<SkillControl> SKILL_CONTROL;
    public static final ForgeConfigSpec.BooleanValue SHOW_DAMAGE_NUMBERS;
    public static final ForgeConfigSpec.BooleanValue SCREEN_SHAKE;
    public static final ForgeConfigSpec.BooleanValue TOOLBAR_KEYS_RELEASED;
    public static final ForgeConfigSpec.IntValue SKILL_KEYS_VERSION;
    public static final ForgeConfigSpec.BooleanValue CURIOS_KEY_RELEASED;
    public static final ForgeConfigSpec.BooleanValue GEAR_SPARKLES;
    /** 12月9日：持っている武器の小さな演出（{@code WeaponAura}）。 */
    public static final ForgeConfigSpec.BooleanValue WEAPON_AURA;
    public static final ForgeConfigSpec.BooleanValue BOSS_MUSIC;
    public static final ForgeConfigSpec.DoubleValue BOSS_MUSIC_VOLUME;
    public static final ForgeConfigSpec.BooleanValue BOSS_EFFECTS;
    public static final ForgeConfigSpec.EnumValue<EffectsAmount> EFFECTS_AMOUNT;
    /** 12月15日：城壁の外の遠くの景色（{@code DistantView}）。 */
    public static final ForgeConfigSpec.BooleanValue DISTANT_VIEW;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("HUD（HP・MP・経験値のバー）").push("hud");
        HUD_SCALE = b
                .comment("HUDの大きさ（0.5〜2.0）")
                .defineInRange("scale", 1.0, 0.5, 2.0);
        HUD_SHOW_NUMBERS = b
                .comment("HPとMPのバーに数字を出す")
                .define("showNumbers", true);
        b.pop();

        b.comment("スキルの操作と表示").push("skills");
        SKILL_CONTROL = b
                .comment("スキルの操作。KEYS：キーに直接（初期値 R・G・V・Z・X・C）／HOTBAR_ALT：左Altを押している間だけホットバーの1〜6がスキルになる")
                .defineEnum("control", SkillControl.KEYS);
        SHOW_DAMAGE_NUMBERS = b
                .comment("敵や味方の頭の上に、ダメージや回復の数字を出す")
                .define("showDamageNumbers", true);
        SCREEN_SHAKE = b
                .comment("大きな技（流星群・星落としなど）で画面を揺らす")
                .define("screenShake", true);
        TOOLBAR_KEYS_RELEASED = b
                .comment("（自動で書きかわる値）バニラの「ツールバーの保存・読み込み」のキー（X・C）を、スキル用に外したか。",
                        "false に戻すと、次の起動でもう一度外す")
                .define("toolbarKeysReleased", false);
        SKILL_KEYS_VERSION = b
                .comment("（自動で書きかわる値）スキルのキーの初期値の版。試作版の初期値（R・Z・X・C・B・Y）のままの人を、",
                        "R・G・V・Z・X・C に移したら 2 になる")
                .defineInRange("skillKeysVersion", 0, 0, 100);
        CURIOS_KEY_RELEASED = b
                .comment("（自動で書きかわる値）Curios（アクセサリーの枠）の画面を開くキー（G）を、スキルのキーと重ならないように外したか。",
                        "アクセサリーの枠は、ステータス画面（K）の「アクセサリー」か、持ち物の画面のボタンから開く")
                .define("curiosKeyReleased", false);
        GEAR_SPARKLES = b
                .comment("エピック以上の装備と、+7以上に強化した装備を持っている人の手元に、光の粒を出すか")
                .define("gearSparkles", true);
        WEAPON_AURA = b
                .comment("11階からの武器とユニーク武器を持っている人の手元に、武器ごとの小さな演出（火花・花びら・羽根・紋字など）を出すか")
                .define("weaponAura", true);
        // 12月12日（Phase 9 その2）：演出の量
        EFFECTS_AMOUNT = b
                .comment("演出の量。HIGH：多い（上限が高い）／NORMAL：ふつう（初期値。これまでの見た目で、1tickに出す粒を800までに抑える）／",
                        "LOW：少ない（粒を4割に減らす。重いパソコン向け）。ゲームの中では、Mod の一覧のこのModの「設定」から変えられる")
                .defineEnum("effectsAmount", EffectsAmount.NORMAL);
        b.pop();

        // 11月25日：ボス戦の曲と演出
        b.comment("ボス戦").push("boss");
        BOSS_MUSIC = b
                .comment("ボス戦の間、ボスごとの曲を流す（いつもの曲は止まる）")
                .define("music", true);
        // 11月26日：「ボス戦のBGMがなっていない」のご指摘。「音楽」の音量に従っていたので、「音楽」を0にしている人には鳴らなかった【補完】
        BOSS_MUSIC_VOLUME = b
                .comment("ボス戦の曲の大きさ（0.0〜1.0）。Minecraft の「音楽」の音量には従わない（「音楽」を0にしていても鳴る）。主音量には従う。",
                        "ゲームの中では、Mod の一覧のこのModの「設定」から変えられる")
                .defineInRange("musicVolume", 0.8, 0.0, 1.0);
        BOSS_EFFECTS = b
                .comment("ボス戦の演出（はじまりの名前・段階が変わったときの光・ギミックの残りの赤いふちと時を刻む音・",
                        "HPが少ないときの心臓の音・大きく打たれたときの赤いふち）。画面の揺れは skills.screenShake にも従う")
                .define("effects", true);
        b.pop();

        b.comment("景色").push("world");
        DISTANT_VIEW = b
                .comment("街の城壁の外の、読み込まれていない遠くの所に、森と山の景色を描く（12月15日。エンディングで空から街を見おろす所など）。",
                        "シェーダーパックを使っているときは描かない")
                .define("distantView", true);
        b.pop();

        SPEC = b.build();
    }

    private ClientConfig() {
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static boolean distantView() {
        try {
            return DISTANT_VIEW.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static double hudScale() {
        try {
            return HUD_SCALE.get();
        } catch (IllegalStateException notLoaded) {
            return 1.0;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static SkillControl skillControl() {
        try {
            return SKILL_CONTROL.get();
        } catch (IllegalStateException notLoaded) {
            return SkillControl.KEYS;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static boolean showDamageNumbers() {
        try {
            return SHOW_DAMAGE_NUMBERS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static boolean screenShake() {
        try {
            return SCREEN_SHAKE.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static boolean bossMusic() {
        try {
            return BOSS_MUSIC.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static double bossMusicVolume() {
        try {
            return BOSS_MUSIC_VOLUME.get();
        } catch (IllegalStateException notLoaded) {
            return 0.8;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static boolean bossEffects() {
        try {
            return BOSS_EFFECTS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値（ふつう）を返す。 */
    public static EffectsAmount effectsAmount() {
        try {
            return EFFECTS_AMOUNT.get();
        } catch (IllegalStateException notLoaded) {
            return EffectsAmount.NORMAL;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static boolean weaponAura() {
        try {
            return WEAPON_AURA.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** 設定がまだ読み込まれていないときは初期値を返す。 */
    public static boolean showNumbers() {
        try {
            return HUD_SHOW_NUMBERS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }
}
