package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.combat.BasicShotService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.entity.LampBolt;
import jp.amemaru.lostconnection.job.ComboService;
import jp.amemaru.lostconnection.job.GaugeService;
import jp.amemaru.lostconnection.job.HealService;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.PassiveService;
import jp.amemaru.lostconnection.job.SkillService;
import jp.amemaru.lostconnection.job.SkillTreeService;
import jp.amemaru.lostconnection.job.StealthService;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Phase 6 その2（職業とスキル）の自動テスト：ヒーラーの回復・ほどき・呼び戻し、毒・標・縫い止め・戒め・煙、潜伏、
 * モンクの連撃（12月12日から拳のマーク）、ローグの気配、アーチャーの集中と弓の通常の射撃。
 *
 * <p>数値は同梱の {@code skills/**}・{@code jobs/**} と config の初期値が前提。偽のプレイヤーのダメージは「持ち主なし」になり、
 * 訓練人形は傷つかないため、体力を増やしたハスクで確かめる。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Phase6JobGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;

    private Phase6JobGameTests() {
    }

    // ================================================================ ヒーラー

    /**
     * 癒しの鈴：使った人のHPが戻る（狙える味方がいなければ自分）。味方への回復：HPが戻る。ほどき：悪い状態（鈍足）が消える。
     * 偽のプレイヤーは世界にもプレイヤー一覧にもいないため、味方を狙うところは回復の処理を直接呼んで確かめる。
     */
    @GameTest(template = EMPTY)
    public static void healerHealsAndCleanses(GameTestHelper helper) {
        FakePlayer healer = fake(helper, "healer");
        PlayerData data = setup(healer, "healer", "apprentice_bell_staff");
        SkillDef bell = skill("healer/bell_heal");
        SkillTreeService.forceRank(healer, data, bell, 1);
        int slot = data.loadoutSlotOf(bell.id());
        check(helper, slot >= 0, "癒しの鈴がスキル枠に入っていません");
        data.setHp(data.getStats().maxHp() * 0.3);
        double self = data.getHp();
        SkillService.Result result = SkillService.tryUse(healer, data, slot, -1, null);
        check(helper, result.ok(), "癒しの鈴を使えません：" + result.failure());
        check(helper, data.getHp() > self + 1.0, "狙える味方がいないときに、自分のHPが戻っていません：" + self + " → " + data.getHp());

        FakePlayer ally = fake(helper, "heal_ally");
        PlayerData allyData = setup(ally, "knight", "apprentice_sword");
        placeInFront(ally, healer, 2.0);
        allyData.setHp(allyData.getStats().maxHp() * 0.3);
        double before = allyData.getHp();
        double base = data.getStats().get(jp.amemaru.lostconnection.player.StatType.MAGIC) * 3.0;
        double healed = HealService.healBySkill(healer, ally, base);
        check(helper, healed > 1.0 && allyData.getHp() > before + 1.0, "味方のHPが戻っていません：" + before + " → " + allyData.getHp());
        check(helper, HealService.healMultiplier(healer, data) >= 1.0, "回復の倍率が1より小さいです");

        ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
        int removed = HealService.cleanse(ally, 0, healer);
        check(helper, removed >= 1 && !ally.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "ほどきで、鈍足が消えていません：" + removed);
        helper.succeed();
    }

    /** 呼び戻し：倒れた仲間を、HPを決まった割合にして起こす。 */
    @GameTest(template = EMPTY)
    public static void healerRevivesDowned(GameTestHelper helper) {
        FakePlayer healer = fake(helper, "reviver");
        setup(healer, "healer", "apprentice_bell_staff");
        FakePlayer downed = fake(helper, "revived");
        PlayerData downedData = setup(downed, "knight", "apprentice_sword");
        placeInFront(downed, healer, 2.0);
        DownHandler.goDown(downed, downedData);
        check(helper, DownHandler.isDown(downed), "倒れていません");
        check(helper, HealService.revive(downed, 30.0, healer), "呼び戻しで起こせません");
        check(helper, !DownHandler.isDown(downed), "起こした後も倒れたままです");
        check(helper, downedData.getHp() > 0, "起こした後のHPが0です");
        helper.succeed();
    }

    // ================================================================ 状態

    /** 毒：重なり、毎秒ダメージが入り、弾けさせると重なりを使い切る。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void poisonStacksAndTicks(GameTestHelper helper) {
        FakePlayer player = fake(helper, "poison");
        setup(player, "rogue", "apprentice_daggers");
        Zombie target = toughZombieInFront(helper, player, 1.6);
        AfflictionService.addPoison(target, 2, 3, 2.0, 120, player);
        check(helper, AfflictionService.poisonStacks(target) == 2, "毒が2つ重なっていません：" + AfflictionService.poisonStacks(target));
        AfflictionService.addPoison(target, 5, 3, 2.0, 120, player);
        check(helper, AfflictionService.poisonStacks(target) == 3, "毒が上限の3で止まっていません：" + AfflictionService.poisonStacks(target));
        check(helper, target.hasEffect(ModEffects.POISON.get()), "毒の効果（アイコン）が付いていません");
        float before = target.getHealth();
        helper.runAfterDelay(45, () -> {
            check(helper, target.getHealth() < before, "毒のダメージが入っていません：" + before + " → " + target.getHealth());
            int consumed = AfflictionService.consumePoison(target);
            check(helper, consumed == 3, "弾けさせた毒の数が3ではありません：" + consumed);
            check(helper, AfflictionService.poisonStacks(target) == 0, "弾けさせた後も毒が残っています");
            target.discard();
            helper.succeed();
        });
    }

    /** 標・戒め・煙・縫い止め：値と時間が残り、強い方が残る。 */
    @GameTest(template = EMPTY)
    public static void marksAndHindrances(GameTestHelper helper) {
        FakePlayer player = fake(helper, "marks");
        setup(player, "archer", "apprentice_bow");
        Zombie target = toughZombieInFront(helper, player, 1.6);
        try {
            AfflictionService.mark(target, 15.0, 100, player);
            AfflictionService.mark(target, 10.0, 100, player);
            check(helper, Math.abs(AfflictionService.markBonus(target) - 15.0) < EPSILON, "標の値が強い方（15）になっていません："
                    + AfflictionService.markBonus(target));
            check(helper, target.hasEffect(ModEffects.HUNTER_MARK.get()), "標の効果が付いていません");
            AfflictionService.weaken(target, 20.0, 80, player);
            check(helper, Math.abs(AfflictionService.weakness(target) - 20.0) < EPSILON, "戒めの値が20ではありません");
            AfflictionService.blind(target, 30.0, 80, player);
            check(helper, Math.abs(AfflictionService.missChance(target) - 30.0) < EPSILON, "煙で外れる確率が30%ではありません");
            AfflictionService.root(target, 40, player);
            check(helper, AfflictionService.rooted(target), "縫い止めになっていません");
            check(helper, target.hasEffect(ModEffects.ROOTED.get()), "縫い止めの効果が付いていません");
        } finally {
            target.discard();
        }
        helper.succeed();
    }

    /** 潜伏：狙っていた魔物が見失い、解くと元に戻る。 */
    @GameTest(template = EMPTY)
    public static void stealthLosesTarget(GameTestHelper helper) {
        FakePlayer player = fake(helper, "stealth");
        PlayerData data = setup(player, "rogue", "apprentice_daggers");
        Zombie zombie = toughZombieInFront(helper, player, 2.0);
        try {
            zombie.setTarget(player);
            StealthService.hide(player, 60);
            check(helper, StealthService.hidden(player), "潜伏していません");
            check(helper, player.hasEffect(ModEffects.HIDDEN.get()), "潜伏の効果が付いていません");
            check(helper, zombie.getTarget() != player, "潜伏しても、魔物が狙い続けています");
            StealthService.reveal(player, data);
            check(helper, !StealthService.hidden(player), "解いた後も潜伏しています");
        } finally {
            zombie.discard();
        }
        helper.succeed();
    }

    // ================================================================ モンク・ローグ・アーチャー

    /**
     * 12月6日のご要望「モンクの一発一発のダメージを上げる」：モンクの拳（通常の攻撃）1発は125%（ほかの職業は100%）。
     * 何度も当たる連打の技は、1発の倍率が前の1.4倍（連打 0.5→0.7）。
     *
     * <p>12月9日のご要望「ローグとモンクの基礎攻撃とスキルの攻撃が弱いので火力を上げる」：通常の攻撃1発はモンク160%・ローグ135%
     * （ほかの職業は100%）。スキルのダメージの倍率は、どちらも前の1.3倍（連打 0.7→0.91・影討ち 1.2→1.56・毒 0.25→0.325）。</p>
     *
     * <p>12月13日のご意見「ローグ弱すぎ問題（素の攻撃を少し上げる・スキルが弱い）」：ローグの通常の攻撃1発は150%、スキルの倍率は
     * 前の1.5倍（影討ち 1.2→1.8・毒 0.25→0.375）。</p>
     */
    @GameTest(template = EMPTY)
    public static void monkFistsHitHarder(GameTestHelper helper) {
        check(helper, Math.abs(job("monk").basicAttackPercent() - 160.0) < 1.0E-6,
                "モンクの拳1発の重さが160%ではありません：" + job("monk").basicAttackPercent());
        check(helper, Math.abs(job("rogue").basicAttackPercent() - 150.0) < 1.0E-6,
                "ローグの短剣1発の重さが150%ではありません：" + job("rogue").basicAttackPercent());
        for (String other : List.of("knight", "wizard", "healer", "archer")) {
            check(helper, Math.abs(job(other).basicAttackPercent() - 100.0) < 1.0E-6, other + " の通常の攻撃が100%ではありません");
        }
        check(helper, Math.abs(damageCoefficient("monk/jab_combo") - 0.91) < 1.0E-6, "連打の1発の倍率が上がっていません："
                + damageCoefficient("monk/jab_combo"));
        check(helper, Math.abs(damageCoefficient("rogue/shadow_strike") - 1.8) < 1.0E-6, "影討ちの倍率が上がっていません："
                + damageCoefficient("rogue/shadow_strike"));
        SkillDef venom = skill("rogue/venom_blade");
        double poison = venom.effects().stream().filter(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.POISON)
                .mapToDouble(e -> e.value("coefficient", 1)).max().orElse(0.0);
        check(helper, Math.abs(poison - 0.375) < 1.0E-6, "毒塗りの毒の倍率が上がっていません：" + poison);
        helper.succeed();
    }

    /** スキルの1段目のダメージの倍率（いちばん大きいもの）。 */
    private static double damageCoefficient(String id) {
        return skill(id).effects().stream().filter(e -> e.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.DAMAGE)
                .mapToDouble(e -> e.value("coefficient", 1)).max().orElse(0.0);
    }

    /** 拳のマーク（12月12日）：つなぎやすい8つの技だけ。クールダウンが短く、詠唱・溜めがない。 */
    private static final java.util.Set<String> FIST_SKILLS = java.util.Set.of("jab_combo", "spin_kick", "collapsing_fist", "hakkei",
            "palm_strike", "kaisei_fist", "air_palm", "ki_bullet");

    /**
     * 連撃（12月12日のご指示で「拳のマーク」に作り直し）：拳の技を前と違う技で3つつなぐと、3つ目（締め）のダメージが上がり、
     * 連撃は0に戻る。同じ技を続けると数え直し（連撃1）。拳のマークのない技は、連撃を進めも切りもしない。連撃が進むと気もたまる。
     */
    @GameTest(template = EMPTY)
    public static void monkComboChains(GameTestHelper helper) {
        FakePlayer player = fake(helper, "monk");
        PlayerData data = setup(player, "monk", "apprentice_gauntlets");
        JobDef monk = job("monk");
        check(helper, monk.combo() != null && monk.combo().finishAt() == 3, "モンクの連撃の決まり（3つ目で締め）がありません");
        int marked = 0;
        for (SkillDef s : SkillRegistry.get().skills()) {
            if (!s.job().equals(monk.id())) {
                continue;
            }
            String name = s.id().getPath().substring(s.id().getPath().indexOf('/') + 1);
            boolean fist = s.combo() == SkillDef.ComboRole.FIST;
            check(helper, fist == FIST_SKILLS.contains(name), s.id() + " の拳のマークが、決めた8つの技と合いません");
            if (fist) {
                marked++;
                check(helper, s.isActive() && !s.isUltimate() && !s.isCharged() && s.cast(1) <= 0.0 && s.cooldown(1) <= 8.0,
                        s.id() + " は、つなぎやすい技（クールダウン8秒まで・詠唱と溜めなし）ではありません");
            }
        }
        check(helper, marked == FIST_SKILLS.size(), "拳のマークの技が " + marked + " つしかありません");
        SkillDef jab = skill("monk/jab_combo");
        SkillDef spin = skill("monk/spin_kick");
        SkillDef hakkei = skill("monk/hakkei");
        SkillDef kien = skill("monk/kien");
        check(helper, kien.combo() == SkillDef.ComboRole.NONE, "気炎に拳のマークがついています");
        for (SkillDef skill : List.of(jab, spin, hakkei, kien)) {
            SkillTreeService.forceRank(player, data, skill, 1);
        }
        Zombie target = toughZombieInFront(helper, player, 1.6);
        try {
            data.markCombat(helper.getLevel().getGameTime());
            use(helper, player, data, jab, target);
            check(helper, data.getCombo() == 1, "拳の技で連撃が1になっていません：" + data.getCombo());
            check(helper, data.getGauge() > 0, "連撃で気がたまっていません");
            use(helper, player, data, spin, target);
            check(helper, data.getCombo() == 2, "違う拳の技で連撃が2になっていません：" + data.getCombo());
            use(helper, player, data, kien, target);
            check(helper, data.getCombo() == 2, "拳のマークのない技（気炎）で、連撃が変わりました：" + data.getCombo());
            use(helper, player, data, spin, target);
            check(helper, data.getCombo() == 1, "同じ拳の技を続けたのに、連撃1から数え直していません：" + data.getCombo());
            use(helper, player, data, jab, target);
            check(helper, data.getCombo() == 2, "数え直した連撃が2になっていません：" + data.getCombo());
            check(helper, jab.id().equals(data.getComboSkill()), "最後に使った拳の技（HUD に送る）が連打になっていません");
            // 3つ目（締め）：ダメージの倍率が上がり、連撃は0に戻る
            long now = helper.getLevel().getGameTime();
            double expected = 1.0 + ComboService.finishBonus(data, monk.combo()) / 100.0;
            check(helper, ComboService.finishBonus(data, monk.combo()) >= monk.combo().finish(), "締めの上乗せが、職業の finish より小さいです");
            ComboService.Step step = ComboService.onSkillUse(player, data, hakkei, now);
            check(helper, step.finish(), "3つ目の拳の技が締めになっていません");
            check(helper, Math.abs(step.multiplier() - expected) < 1.0E-6, "締めの倍率が " + expected + " ではありません：" + step.multiplier());
            check(helper, data.getCombo() == 0 && data.getComboSkill() == null, "締めのあと、連撃が0に戻っていません：" + data.getCombo());
            // 1つ目・2つ目は上がらない
            ComboService.Step first = ComboService.onSkillUse(player, data, jab, now + 1);
            ComboService.Step second = ComboService.onSkillUse(player, data, spin, now + 2);
            check(helper, !first.finish() && !second.finish() && first.multiplier() == 1.0 && second.multiplier() == 1.0,
                    "締めでない拳の技のダメージが変わりました");
            // 時間があくと消える（4秒）
            ComboService.Step late = ComboService.onSkillUse(player, data, hakkei, now + 2 + monk.combo().windowTicks() + 1);
            check(helper, !late.finish() && data.getCombo() == 1, "時間があいたのに、連撃が残っています：" + data.getCombo());
            // 拳のマークのない技は、締めにも数えにも入らない
            ComboService.Step none = ComboService.onSkillUse(player, data, kien, now + 2 + monk.combo().windowTicks() + 2);
            check(helper, none.multiplier() == 1.0 && !none.finish() && data.getCombo() == 1, "拳のマークのない技で、連撃が変わりました");
        } finally {
            target.discard();
        }
        helper.succeed();
    }

    /** 天地流転（12月12日）：反撃で連撃が締めの手前まで進み、その間は締めても連撃が消えない（違う拳の技を使うたびに締め）。 */
    @GameTest(template = EMPTY)
    public static void monkEndlessFlowKeepsFinishing(GameTestHelper helper) {
        FakePlayer player = fake(helper, "monk_flow");
        PlayerData data = setup(player, "monk", "apprentice_gauntlets");
        JobDef monk = job("monk");
        SkillDef jab = skill("monk/jab_combo");
        SkillDef palm = skill("monk/palm_strike");
        long now = helper.getLevel().getGameTime();
        ComboService.addStep(player, data, now);
        ComboService.addStep(player, data, now + 1);
        ComboService.addStep(player, data, now + 2);
        check(helper, data.getCombo() == monk.combo().finishAt() - 1, "反撃の連撃が、締めの手前で止まっていません：" + data.getCombo());
        data.getBuffs().endlessFlowUntil = now + 200;
        ComboService.Step a = ComboService.onSkillUse(player, data, jab, now + 3);
        ComboService.Step b = ComboService.onSkillUse(player, data, palm, now + 4);
        check(helper, a.finish() && b.finish(), "天地流転の間、違う拳の技を続けても締めになりません");
        check(helper, data.getCombo() == monk.combo().finishAt() - 1, "天地流転の間に、締めで連撃が消えました：" + data.getCombo());
        ComboService.Step same = ComboService.onSkillUse(player, data, palm, now + 5);
        check(helper, !same.finish() && data.getCombo() == 1, "天地流転の間でも、同じ技を続けたら数え直しのはずです");
        data.getBuffs().endlessFlowUntil = 0;
        data.setCombo(0, 0L);
        helper.succeed();
    }

    /**
     * 気配：当てるたびに1たまり、最大は5。乱れ刃は気配を1ためる技（定義）。
     * 偽のプレイヤーはプレイヤー一覧にいないため、スキルの「使った人」へのゲージは、ためる処理を直接呼んで確かめる。
     */
    @GameTest(template = EMPTY)
    public static void roguePresenceGauge(GameTestHelper helper) {
        FakePlayer player = fake(helper, "presence");
        PlayerData data = setup(player, "rogue", "apprentice_daggers");
        check(helper, GaugeService.PRESENCE.equals(GaugeService.typeOf(data)), "ローグのゲージが気配ではありません");
        check(helper, GaugeService.max(data) == 5, "気配の最大が5ではありません：" + GaugeService.max(data));
        SkillDef flurry = skill("rogue/flurry");
        check(helper, flurry.effects().stream().anyMatch(effect -> effect.type() == jp.amemaru.lostconnection.job.def.EffectDef.Type.GAUGE
                && effect.value("amount", 1) >= 1.0), "乱れ刃に、気配をためる効果がありません");
        long now = helper.getLevel().getGameTime();
        data.markCombat(now);
        GaugeService.onHit(player, data, now, true, false);
        check(helper, Math.abs(data.getGauge() - 1.0) < EPSILON, "当てて、気配が1たまっていません：" + data.getGauge());
        GaugeService.onHit(player, data, now, false, false);
        check(helper, Math.abs(data.getGauge() - 1.0) < EPSILON, "同じスキルの2回目の当たりで、気配がたまりました：" + data.getGauge());
        for (int i = 0; i < 6; i++) {
            GaugeService.onHit(player, data, now, true, false);
        }
        check(helper, Math.abs(data.getGauge() - 5.0) < EPSILON, "気配が最大の5で止まっていません：" + data.getGauge());
        helper.succeed();
    }

    /** 集中：戦いの間、立ち止まっているとたまる。弓を持つと通常の射撃で矢が飛ぶ（間隔をあけて）。 */
    @GameTest(template = EMPTY)
    public static void archerFocusAndBasicShot(GameTestHelper helper) {
        FakePlayer player = fake(helper, "archer");
        PlayerData data = setup(player, "archer", "apprentice_bow");
        check(helper, GaugeService.FOCUS.equals(GaugeService.typeOf(data)), "アーチャーのゲージが集中ではありません");
        check(helper, PassiveService.holdsBow(player), "見習いの弓を、弓として持っていません");
        long now = helper.getLevel().getGameTime();
        data.markCombat(now);
        data.setGauge(0.0);
        player.setOnGround(true);
        GaugeService.tick(player, data, now);
        GaugeService.tick(player, data, now + 10);
        check(helper, data.getGauge() > 0, "立ち止まっていても集中がたまりません");

        ServerLevel level = helper.getLevel();
        int before = level.getEntitiesOfClass(LampBolt.class, player.getBoundingBox().inflate(6.0)).size();
        BasicShotService.tryShoot(player);
        List<LampBolt> bolts = level.getEntitiesOfClass(LampBolt.class, player.getBoundingBox().inflate(6.0));
        check(helper, bolts.size() == before + 1, "通常の射撃で矢が飛んでいません：" + before + " → " + bolts.size());
        check(helper, bolts.stream().anyMatch(bolt -> bolt.kind() == LampBolt.Kind.ARROW), "飛んだ弾が矢になっていません");
        check(helper, BasicShotService.nextShot(player.getUUID()) > now, "次に射てる時刻が決まっていません");
        BasicShotService.tryShoot(player);
        int after = level.getEntitiesOfClass(LampBolt.class, player.getBoundingBox().inflate(6.0)).size();
        check(helper, after == before + 1, "間隔をあけずに、もう1本射てました");
        for (LampBolt bolt : level.getEntitiesOfClass(LampBolt.class, player.getBoundingBox().inflate(8.0))) {
            bolt.discard();
        }
        helper.succeed();
    }

    // ================================================================ 共通

    private static void use(GameTestHelper helper, ServerPlayer player, PlayerData data, SkillDef skill, LivingEntity target) {
        int slot = data.loadoutSlotOf(skill.id());
        check(helper, slot >= 0, skill.id() + " がスキル枠に入っていません");
        data.clearCooldowns();
        data.setMp(data.getStats().maxMp());
        SkillService.Result result = SkillService.tryUse(player, data, slot, target.getId(), null);
        check(helper, result.ok(), skill.id() + " を使えません：" + result.failure());
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am6_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-phase6:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    /** レベル15の、その職業（武器を右手に）。MPは満タン、HPも満タン。 */
    private static PlayerData setup(ServerPlayer player, String jobName, String weapon) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, 15);
        JobService.setJobForced(player, data, job(jobName));
        Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(weapon));
        if (item == null) {
            throw new GameTestAssertException("武器がありません：" + weapon);
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        LevelService.recompute(player, data);
        data.clearCooldowns();
        data.setMp(data.getStats().maxMp());
        data.setHp(data.getStats().maxHp());
        data.setGauge(0.0);
        data.setCombo(0, 0L);
        return data;
    }

    private static Vec3 flatLook(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        return new Vec3(look.x, 0.0, look.z).normalize();
    }

    private static void placeInFront(LivingEntity entity, ServerPlayer player, double distance) {
        Vec3 flat = flatLook(player);
        entity.setNoGravity(true);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.moveTo(player.getX() + flat.x * distance, player.getY(), player.getZ() + flat.z * distance, 180.0F, 0.0F);
    }

    /** 目の前に、体力を200にしたハスク（動かない）を置く。 */
    private static Zombie toughZombieInFront(GameTestHelper helper, ServerPlayer player, double distance) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
        placeInFront(zombie, player, distance);
        AttributeInstance health = zombie.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(200.0);
        }
        zombie.setHealth(200.0F);
        return zombie;
    }

    private static JobDef job(String name) {
        JobDef job = SkillRegistry.get().job(id(name));
        if (job == null) {
            throw new GameTestAssertException("職業が見つかりません：" + name);
        }
        return job;
    }

    private static SkillDef skill(String path) {
        SkillDef skill = SkillRegistry.get().skill(id(path));
        if (skill == null) {
            throw new GameTestAssertException("スキルが見つかりません：" + path);
        }
        return skill;
    }

    private static ResourceLocation id(String path) {
        return AmemaruMod.id(path);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }
}
