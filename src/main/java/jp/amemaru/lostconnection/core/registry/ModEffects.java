package jp.amemaru.lostconnection.core.registry;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.effect.AmemaruEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 状態（MobEffect）の登録（Phase 0-B 4.4「状態異常とロスト状態は、バニラの効果として登録する」）。
 *
 * <p>アイコンは {@code textures/mob_effect/<名前>.png}（18×18）。</p>
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, AmemaruMod.MOD_ID);

    /** よろめき：足が止まり、大きく遅くなる。 */
    public static final RegistryObject<MobEffect> STAGGER = EFFECTS.register("stagger", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xE0B04A, true)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "8d5b2c1e-3f47-4a6b-9c0d-1e2f3a4b5c61", -0.6,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** 凍え：段階1つにつき10%遅くなる。 */
    public static final RegistryObject<MobEffect> FROST = EFFECTS.register("frost", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0x9FE6FF, false)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "2c7e4f90-1a3b-4c5d-8e6f-7a8b9c0d1e22", -0.1,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** 城壁の構え：正面からのダメージが減る。足は遅くなる。 */
    public static final RegistryObject<MobEffect> RAMPART = EFFECTS.register("rampart", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x6EA8FF, false)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "5a1d3e7c-9b2f-4e8a-a6c4-0d2e4f6a8b13", -0.3,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** 不屈の誓い：HPが1より下がらない。 */
    public static final RegistryObject<MobEffect> UNYIELDING = EFFECTS.register("unyielding", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFFC94D, false));

    /** 盾結び：ナイトに守られている。 */
    public static final RegistryObject<MobEffect> SHIELD_BOND = EFFECTS.register("shield_bond", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x8FD3FF, false));

    /** 不落の城：受けるダメージが減る。 */
    public static final RegistryObject<MobEffect> FORTRESS = EFFECTS.register("fortress", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xE8F4FF, false));

    /** 連携支援：次のスキルの効果が上がる。 */
    public static final RegistryObject<MobEffect> LINK_SUPPORT = EFFECTS.register("link_support", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFFE066, false));

    /**
     * 毒よけ（Phase 8 その1。薬屋の解毒薬）：しばらく毒にならない。プレイヤーがかかる毒（2階のポコダケの胞子）は、
     * 敵にかける毒と同じ {@link #POISON} のアイコンを使い、減り方は {@link jp.amemaru.lostconnection.combat.PoisonService}。
     */
    public static final RegistryObject<MobEffect> ANTIDOTE = EFFECTS.register("antidote", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xD8F0A0, false));

    /**
     * ロスト状態「薄れ」（Phase 0-A 13章の表。7階から）：味方の名前が「？？？」に見える。味方のそばでしゃがむ「結び直し」・ヒーラーの
     * ほどく技・消耗品「結び紐」で解ける（{@link jp.amemaru.lostconnection.combat.LostService}）。
     */
    public static final RegistryObject<MobEffect> LOST_FADE = EFFECTS.register("lost_fade", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xE8EEF5, false));

    /**
     * ロスト状態「断線」（Phase 0-A 13章の表「パーティHUDから味方のHPが消える。主な原因は8階、14階」。8階から）。
     * 解き方は「薄れ」と同じ（{@link jp.amemaru.lostconnection.combat.LostService}）。
     */
    public static final RegistryObject<MobEffect> LOST_SEVER = EFFECTS.register("lost_sever", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xC8D0DC, false));

    /**
     * ロスト状態「静寂」（同じ表「効果音と予兆の音が消える。主な原因は8階、18階」。8階から）。強さ1（{@code amplifier} 1）は、
     * 8階のボスの「静寂の帳」：音に加えて、予兆の印とパーティHUDも消える（Phase 0-A 9章の8階のボス）。
     */
    public static final RegistryObject<MobEffect> LOST_SILENCE = EFFECTS.register("lost_silence", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xA9B4C2, false));

    /**
     * ロスト状態「忘却」（Phase 0-A の NULL の力の表「忘却（届かなくする）：記憶を凍らせ、届かなくする → 「忘却」状態」。10階から。
     * 11月30日）。強さ（{@code amplifier}）0〜5 は、忘れたスキル枠（R・G・V・Z・X・C の番号。その枠のスキルが使えない。10階の女王の
     * 「忘却の刻印」）。強さ {@link jp.amemaru.lostconnection.combat.LostService#OBLIVION_ALL} は「全忘却」（画面が白くなり、ほかの人の
     * 名前とパーティの欄が消える）。解き方は「薄れ」と同じ（結び直し＝仲間のそばでしゃがんで3秒・ヒーラーのほどく技・結び紐・時間）。
     */
    public static final RegistryObject<MobEffect> LOST_OBLIVION = EFFECTS.register("lost_oblivion", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xF4F6FA, false));

    /**
     * ロスト状態「乱れ」（Phase 0-A 13章の表「パーティHUDの並びが入れ替わり、ノイズが走る。主な原因は14階」。14階から。12月1日）。
     * 解き方は「薄れ」と同じ（結び直し＝仲間のそばでしゃがんで3秒・ヒーラーのほどく技・結び紐・時間。
     * {@link jp.amemaru.lostconnection.combat.LostService}）。見え方は {@link jp.amemaru.lostconnection.client.PartyHud}。
     */
    public static final RegistryObject<MobEffect> LOST_DISORDER = EFFECTS.register("lost_disorder", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xDCE2EA, false));

    /**
     * ロスト状態「届かぬ手」（Phase 0-A 13章の表「受ける回復が0になる。主な原因は10階、15階」。15階から。12月1日）。
     * 回復は、だれからのものも（自分の薬も）届かない（{@link jp.amemaru.lostconnection.job.HealService#heal}）。解き方は「薄れ」と同じ。
     */
    public static final RegistryObject<MobEffect> LOST_UNREACHED = EFFECTS.register("lost_unreached", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xE4E0EC, false));

    /**
     * ロスト状態「孤立」（同じ表「味方からの強化が届かず、近くに味方がいないと被ダメージが増える。主な原因は5階、15階」。15階から。
     * 12月1日）。ほかの人からの回復・強化・障壁が届かず（{@link jp.amemaru.lostconnection.combat.CutService#blocksSupport}）、
     * {@link jp.amemaru.lostconnection.combat.CutService#ISOLATION_RANGE} ブロックのうちにほかの人がいないと、魔物から受けるダメージが
     * {@link jp.amemaru.lostconnection.combat.CutService#ISOLATION_TAKEN} 倍（{@link jp.amemaru.lostconnection.combat.CombatBonuses#incoming}）。
     */
    public static final RegistryObject<MobEffect> LOST_ISOLATION = EFFECTS.register("lost_isolation", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xD2D8E2, false));

    /**
     * ロスト状態「名奪い」（同じ表「全員の名前と見た目が白い影になる。15階」。15階の新しい状態。12月1日）。この状態の人には、
     * ほかの人の名前（頭の上とパーティの欄）が「？？？」に、姿が白い影に見える（武器の形と、声かけだけが頼り。
     * {@link jp.amemaru.lostconnection.client.LostClientEvents}）。解き方は「薄れ」と同じ。
     */
    public static final RegistryObject<MobEffect> LOST_NAMELESS = EFFECTS.register("lost_nameless", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xF8F9FC, false));

    /**
     * 断ち切られた（12月1日。15階。Phase 0-A 10章の断絶の執行者「断ち切り」と、9章の15階のギミック「切られた仲間と結び直す」）。
     * パーティから一時的に外れる（パーティの欄から消え、ほかの人からの回復・強化が届かず、強化は切れる）。相手とふたりでしゃがんで
     * 3秒触れ合う「結び直し」で戻る（{@link jp.amemaru.lostconnection.combat.CutService}）。ロスト状態ではない（ロスト耐性・
     * ほどく技では解けない）。
     */
    public static final RegistryObject<MobEffect> CUT = EFFECTS.register("cut", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0x2A2A30, false));

    /**
     * 絆（12月1日。15階のボスの第3段階「全断絶」のあと、近くのだれかと結び直してできた、新しい2人組の絆。Phase 0-A 10章
     * 「近くの誰とでも結び直すと、新しい2人組の絆（臨時の強化）ができる」）。与えるダメージ +{@link jp.amemaru.lostconnection.combat.CutService#BOND_POWER}%・
     * 受けるダメージ −{@link jp.amemaru.lostconnection.combat.CutService#BOND_GUARD}%。
     */
    public static final RegistryObject<MobEffect> PAIR_BOND = EFFECTS.register("pair_bond", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x8EEADF, false));

    /**
     * 零化（12月10日。20階の NULL。ご指示「NULLは今までとは違うハラハラするような戦いにする」【補完】）。NULL の技に当たるたびに
     * ひとつ重なり（{@link jp.amemaru.lostconnection.enemy.finale.ZeroRot#MAX} まで。強さ＝重なりの数 − 1）、重なるほど NULL から
     * 受けるダメージが増え、受ける回復が減る。しばらく当たらなければ消え、「零の刻」の金の結び目の中で受けきると、ほどける。
     */
    public static final RegistryObject<MobEffect> ZERO_ROT = EFFECTS.register("zero_rot", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xD8D4E6, false));

    /** 凍結：凍えが5つ重なると、しばらく動けず、攻撃もできない。 */
    public static final RegistryObject<MobEffect> FROZEN = EFFECTS.register("frozen", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xBFF2FF, true).freezing()
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "6f1d9c2a-4b3e-4d7f-9a1c-2e5b8d0f3a47", -1.0,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** 感電：次の雷鎖が、跳ぶ回数を増やして強く流れる。 */
    public static final RegistryObject<MobEffect> SHOCK = EFFECTS.register("shock", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xFFE27A, false));

    /** 星痕：星の印（最大5つ）。星爆で一度に弾ける。 */
    public static final RegistryObject<MobEffect> STAR_BRAND = EFFECTS.register("star_brand", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xFFD27A, false));

    /** 防御崩し：防御が下がる（{@code StatusService#ARMOR_BREAK_DEFENSE}）。 */
    public static final RegistryObject<MobEffect> ARMOR_BREAK = EFFECTS.register("armor_break", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xFF8C40, false));

    /** 光の帳：ダメージを吸う障壁（量はサーバーのプレイヤーデータ）。 */
    public static final RegistryObject<MobEffect> BARRIER = EFFECTS.register("barrier", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFFF2A8, false));

    /** 誓いの円陣：陣の中にいる間、受けるダメージが減る。 */
    public static final RegistryObject<MobEffect> WARD = EFFECTS.register("ward", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x8FD3FF, false));

    /** 受け流しの構え：正面からの攻撃を無効にして反撃する。 */
    public static final RegistryObject<MobEffect> PARRY = EFFECTS.register("parry", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xD6F6FF, false));

    /** 溜め：足が少し遅くなる。 */
    public static final RegistryObject<MobEffect> CHARGING = EFFECTS.register("charging", () ->
            new AmemaruEffect(MobEffectCategory.NEUTRAL, 0xFFB46E, false)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "b2e4c6a8-1d3f-4a5b-8c7d-9e0f1a2b3c4d", -0.35,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** 詠唱中：足が遅くなる。 */
    public static final RegistryObject<MobEffect> CHANTING = EFFECTS.register("chanting", () ->
            new AmemaruEffect(MobEffectCategory.NEUTRAL, 0xB57CFF, false)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "e3b0c442-98fc-4c14-9afb-f4c8996fb924", -0.5,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));

    /**
     * 硬直（11月26日のご指示「遠距離職は攻撃の際にスキルなどは硬直やほぼほぼ動けないスロウ効果などをつけましょう。動きながら
     * 打てるのが強すぎる」【補完】）：段階（強さ＋1）ごとに足が30%遅くなる（1段階 −30%・2段階 −60%・3段階 −90%）。3段階では、
     * ジャンプとダッシュもできない（クライアントの {@code AttackLockInput}）。いつ・どれだけつけるかは、職業の定義の
     * {@code attack_lock}（{@code AttackLockService}）。
     */
    public static final RegistryObject<MobEffect> ATTACK_LOCK = EFFECTS.register("attack_lock", () ->
            new AmemaruEffect(MobEffectCategory.NEUTRAL, 0xC8A86E, false) {
                // 牛乳では消えない（攻撃の決まりなので、飲んで消せないように）
                @Override
                public java.util.List<net.minecraft.world.item.ItemStack> getCurativeItems() {
                    return new java.util.ArrayList<>();
                }
            }.addAttributeModifier(Attributes.MOVEMENT_SPEED, "2f69e591-9f81-4664-a2d7-9a005cabb32d", -0.3,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));

    /**
     * 衰弱（Phase 4）：教会の呼び戻しの儀で戻った後、しばらくステータスが下がる（Phase 0-A 20章：60秒・−10%。
     * 下がる量は {@code DownHandler}）。牛乳では消えない。
     */
    public static final RegistryObject<MobEffect> WEAKENED = EFFECTS.register("weakened", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0x8C90B0, false) {
                @Override
                public java.util.List<net.minecraft.world.item.ItemStack> getCurativeItems() {
                    return new java.util.ArrayList<>();
                }
            });

    // ---------------------------------------------------------------- Phase 6 その2：敵にかかる状態

    /** 毒：重なった数だけ、毎秒ダメージを受ける（数は {@code StatusService}）。 */
    public static final RegistryObject<MobEffect> POISON = EFFECTS.register("poison", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0x8CE65A, false));
    /** 標：プレイヤーから受けるダメージが上がる。 */
    public static final RegistryObject<MobEffect> HUNTER_MARK = EFFECTS.register("hunter_mark", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0x9FD8FF, false));
    /** 縫い止め・絡め糸：その場から動けない（攻撃はできる）。 */
    public static final RegistryObject<MobEffect> ROOTED = EFFECTS.register("rooted", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xC8B4FF, true)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "3f0c7a52-9e14-4b6d-8a2f-5c1d7e9b0a36", -1.0,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));
    /** 戒め：攻撃が弱まる（割合は {@code StatusService}）。 */
    public static final RegistryObject<MobEffect> ADMONISHED = EFFECTS.register("admonished", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xFFE08A, false));
    /** 煙：攻撃が外れやすい（割合は {@code StatusService}）。 */
    public static final RegistryObject<MobEffect> BLINDED = EFFECTS.register("blinded", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0x9AA0A8, false));

    // ---------------------------------------------------------------- Phase 6 その2：プレイヤーの強化（アイコンと残り時間）

    /** 加護の灯：防御が上がる。 */
    public static final RegistryObject<MobEffect> BLESSING = EFFECTS.register("blessing", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFFE08A, false));
    /** 守り：受けるダメージが減る。 */
    public static final RegistryObject<MobEffect> PROTECTED = EFFECTS.register("protected", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xF4F0C8, false));
    /**
     * 認証（11月28日【補完】）：「第七の門鍵」を付けた人のまわりに味方が3人以上いる間、付けている人とその範囲の味方につく印。
     * 受けるダメージが減る働きは {@code GearEffects.partyWard}（この状態は、働いていることを見せるためのもの）。
     */
    public static final RegistryObject<MobEffect> GATE_WARD = EFFECTS.register("gate_ward", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x5FE0A8, false));
    /** 鷹の眼差し・気功：会心が上がる。 */
    public static final RegistryObject<MobEffect> KEEN = EFFECTS.register("keen", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFFD27A, false));
    /** 足が速くなる（強さ1つにつき +5%）。 */
    public static final RegistryObject<MobEffect> SWIFT = EFFECTS.register("swift", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xB8F0FF, false)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "6b2e9d14-7c3a-4f58-b1e6-2a9c0d4e7f81", 0.05,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));
    /** 百烈・結：次のスキルが強くなる。 */
    public static final RegistryObject<MobEffect> EMPOWERED = EFFECTS.register("empowered", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFFB46E, false));
    /** 狙撃の構え：次の矢が強くなる。足は遅くなる。 */
    public static final RegistryObject<MobEffect> AIMING = EFFECTS.register("aiming", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x9FD8FF, false)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "1d8f3b6a-2e4c-4a7d-9f05-8b3c6e1a2d94", -0.5,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));
    /** 命の糸：つながっている。 */
    public static final RegistryObject<MobEffect> LIFE_THREAD = EFFECTS.register("life_thread", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x8CF0B4, false));
    /** 身代わりの鈴：倒れるほどの攻撃を一度だけ防ぐ。 */
    public static final RegistryObject<MobEffect> GUARDIAN_BELL = EFFECTS.register("guardian_bell", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFFF0A0, false));
    /** 星の環：星が巡っている。 */
    public static final RegistryObject<MobEffect> STAR_RING = EFFECTS.register("star_ring", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFFD27A, false));
    /** 影分身：影が共に斬る。 */
    public static final RegistryObject<MobEffect> SHADOW_CLONE = EFFECTS.register("shadow_clone", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x7A5CC8, false));
    /** 毒塗り：攻撃が毒を重ねる。 */
    public static final RegistryObject<MobEffect> VENOM_COAT = EFFECTS.register("venom_coat", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x8CE65A, false));
    /** 疾風の弓舞：足が速くなる（強さ1つにつき +5%）。 */
    public static final RegistryObject<MobEffect> BOW_DANCE = EFFECTS.register("bow_dance", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xB8FFD8, false)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "a4c1e7f2-5b3d-4e69-8c0a-3f7b2d9e1c58", 0.05,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));
    /** 影走り：敵の攻撃をすり抜ける。 */
    public static final RegistryObject<MobEffect> EVADE = EFFECTS.register("evade", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x5A4A8C, false));
    /** 天地流転：連撃が消えない。 */
    public static final RegistryObject<MobEffect> ENDLESS_FLOW = EFFECTS.register("endless_flow", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x7FD6FF, false));
    /** 気炎・魔力集中・鬨の声など（11月24日）：しばらく与えるダメージが上がる。 */
    public static final RegistryObject<MobEffect> POWER_UP = EFFECTS.register("power_up", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xFF8A3D, false));
    /** 余韻など：HPが戻り続ける。 */
    public static final RegistryObject<MobEffect> RENEWAL = EFFECTS.register("renewal", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x8CF0B4, false));
    /** 潜伏：敵に見失われている。 */
    public static final RegistryObject<MobEffect> HIDDEN = EFFECTS.register("hidden", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0x50506A, false));
    /** 12月13日（ローグの透明化）：姿が消えている。次の一撃が強く、必ず会心になる。 */
    public static final RegistryObject<MobEffect> INVISIBLE = EFFECTS.register("invisible", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xB8B0E8, false));
    /** 12月13日（ローグの掠め取り）：獲物の印。この間に倒れると、落とし物が増える。 */
    public static final RegistryObject<MobEffect> LOOT_MARK = EFFECTS.register("loot_mark", () ->
            new AmemaruEffect(MobEffectCategory.HARMFUL, 0xFFD25A, false));
    /** 12月14日（カジノの景品「強運のお香」）：強運。この間に倒した敵の落とし物が増える（{@code FortuneService}）。 */
    public static final RegistryObject<MobEffect> FORTUNE = EFFECTS.register("fortune", () ->
            new AmemaruEffect(MobEffectCategory.BENEFICIAL, 0xF2C14E, false));

    // ---------------------------------------------------------------- 11月29日：キャンディー

    /**
     * キャンディーの効き目（{@code ItemBuffService}）。ステータスの種類ごとに1つ（{@code candy_<種類>}。HUD と持ち物の画面に、
     * 上がっている種類の印と残りの時間が出る）。上がる量は {@code ItemBuffService} がステータスに足す。牛乳で消える。
     */
    private static final java.util.Map<jp.amemaru.lostconnection.player.StatType, RegistryObject<MobEffect>> CANDY =
            new java.util.EnumMap<>(jp.amemaru.lostconnection.player.StatType.class);

    static {
        for (jp.amemaru.lostconnection.player.StatType stat : jp.amemaru.lostconnection.player.StatType.values()) {
            int color = candyColor(stat);
            CANDY.put(stat, EFFECTS.register("candy_" + stat.id(), () -> new AmemaruEffect(MobEffectCategory.BENEFICIAL, color, false)));
        }
    }

    /** そのステータスを上げるキャンディーの効き目。 */
    public static MobEffect candy(jp.amemaru.lostconnection.player.StatType stat) {
        return CANDY.get(stat).get();
    }

    /** キャンディーの効き目か。 */
    public static boolean isCandy(MobEffect effect) {
        for (RegistryObject<MobEffect> candy : CANDY.values()) {
            if (candy.isPresent() && candy.get() == effect) {
                return true;
            }
        }
        return false;
    }

    /** キャンディーの包み紙の色（アイコンと同じ。tools/artgen/make_candies.py）。 */
    public static int candyColor(jp.amemaru.lostconnection.player.StatType stat) {
        return switch (stat) {
            case HP -> 0xE85A6E;
            case MP -> 0x5A8CE8;
            case ATTACK -> 0xE8503C;
            case MAGIC -> 0x9A6AE8;
            case DEFENSE -> 0x8C9AB4;
            case SPEED -> 0x4CC8A0;
            case CRIT -> 0xF0C040;
            case CRIT_DAMAGE -> 0xF08A30;
            case HEAL_POWER -> 0xF0A0C8;
            case COOLDOWN_REDUCTION -> 0x60C8E8;
            case LOST_RESIST -> 0xE8E8F4;
        };
    }

    private ModEffects() {
    }
}
