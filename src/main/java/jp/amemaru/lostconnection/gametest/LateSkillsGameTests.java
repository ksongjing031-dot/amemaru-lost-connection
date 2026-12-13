package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.combat.CombatBonuses;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.entity.TrainingDummy;
import jp.amemaru.lostconnection.job.HitHooks;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.PassiveService;
import jp.amemaru.lostconnection.job.SkillTreeService;
import jp.amemaru.lostconnection.job.StealthService;
import jp.amemaru.lostconnection.job.def.EffectDef;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.PassiveDef;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.job.def.SkillTreeDef;
import jp.amemaru.lostconnection.player.GrowthRules;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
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
 * 12月13日のご指示（「もっとスキルツリーを複雑かつ種類を増やす」「スキルツリーとパッシブツリーを分ける」「ローグ弱すぎ問題」
 * 「ウィザード改善」）とご判断（「別々のポイント」「1職業あたり約14」）の自動テスト：2つのツリーと別々のポイント・Lv100 までの
 * スキル・ローグの毒の極み・透明化・掠め取り（獲物の印）・盗賊の勘・どの職業にも使える新しいパッシブ・ウィザードの火力。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LateSkillsGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final List<String> JOBS = List.of("knight", "wizard", "healer", "archer", "rogue", "monk");

    private LateSkillsGameTests() {
    }

    // ================================================================ ツリー

    /**
     * 2つのツリー：アクティブ（奥義も）と型はスキルツリー、パッシブとステータスの節はパッシブツリー。つながりは同じツリーの節どうし
     * だけで、どの節も、そのツリーの核から道がある。
     */
    @GameTest(template = EMPTY)
    public static void treesAreSplit(GameTestHelper helper) {
        SkillRegistry.Snapshot snapshot = SkillRegistry.get();
        check(helper, snapshot.problems().isEmpty(), "職業・スキルの定義に問題があります：" + snapshot.problems());
        for (String name : JOBS) {
            SkillTreeDef tree = TreeTestUtil.tree(id(name));
            check(helper, tree.hasPassiveTree(), name + " にパッシブツリーがありません");
            SkillTreeDef.Node core = tree.core(SkillTreeDef.Tree.SKILL);
            SkillTreeDef.Node pcore = tree.core(SkillTreeDef.Tree.PASSIVE);
            check(helper, core.tree() == SkillTreeDef.Tree.SKILL && pcore.tree() == SkillTreeDef.Tree.PASSIVE && core != pcore,
                    name + " のスキルツリーとパッシブツリーの核が、別々になっていません");
            int stats = 0;
            int notables = 0;
            for (SkillTreeDef.Node node : tree.nodes()) {
                switch (node.kind()) {
                    case SKILL -> {
                        SkillDef skill = snapshot.skill(node.skill());
                        check(helper, skill != null, name + " の節のスキルがありません：" + node.skill());
                        SkillTreeDef.Tree expected = skill.isActive() ? SkillTreeDef.Tree.SKILL : SkillTreeDef.Tree.PASSIVE;
                        check(helper, node.tree() == expected && SkillTreeService.treeOf(node) == expected,
                                skill.id() + " が " + expected.id() + " のツリーにありません：" + node.tree().id());
                    }
                    case STAT, NOTABLE -> {
                        check(helper, node.tree() == SkillTreeDef.Tree.PASSIVE, node.id() + "（ステータスの節）がパッシブツリーにありません");
                        if (node.kind() == SkillTreeDef.Kind.STAT) {
                            stats++;
                        } else {
                            notables++;
                        }
                    }
                    case FORM -> check(helper, node.tree() == SkillTreeDef.Tree.SKILL, node.id() + "（型の節）がスキルツリーにありません");
                    default -> {
                    }
                }
                for (String neighbor : tree.neighbors(node.id())) {
                    check(helper, tree.node(neighbor).tree() == node.tree(), node.id() + " と " + neighbor + " は、ちがうツリーなのにつながっています");
                }
            }
            // 12月13日：パッシブツリーは「もっと複雑に」（流派ごとに3つの筋・橋・共通の枝）
            check(helper, stats >= 80 && notables >= 12, name + " のパッシブツリーの節が少なすぎます：小さな節 " + stats + "・大きな節 " + notables);
            // どの節も、何も取っていない人から道がある（道がなければ path がテストを落とす）
            PlayerData empty = new PlayerData();
            for (SkillTreeDef.Node node : tree.nodes()) {
                if (node.kind() != SkillTreeDef.Kind.CORE) {
                    check(helper, !TreeTestUtil.path(tree, empty, node.id()).isEmpty(), node.id() + " へ、核から行けません");
                }
            }
        }
        helper.succeed();
    }

    /**
     * Lv100 までのスキル（ご意見「せっかくレベルが100まで上がるのに60ぐらいまでしかスキルがない」・ご判断「1職業あたり約14」）：
     * どの職業にも、Lv32 から先のアクティブが8つ・Lv35 から先のパッシブが6つあり、いちばん後は Lv90 以上。奥義は Lv60 のまま。
     * Lv66 から先のアクティブと Lv70 から先のパッシブは、上位職になってから。ポイントは Lv100 でスキル119・パッシブ149。
     */
    @GameTest(template = EMPTY)
    public static void skillsReachLevelHundred(GameTestHelper helper) {
        SkillRegistry.Snapshot snapshot = SkillRegistry.get();
        for (String name : JOBS) {
            JobDef job = job(name);
            int lateActives = 0;
            int latePassives = 0;
            int highest = 0;
            for (SkillDef skill : snapshot.skillsOf(job.id())) {
                highest = Math.max(highest, skill.minLevel());
                if (skill.isUltimate()) {
                    check(helper, skill.minLevel() == 60, skill.id() + "（奥義）が Lv60 からではありません：" + skill.minLevel());
                    continue;
                }
                if (skill.isActive() && skill.minLevel() >= 32) {
                    lateActives++;
                    check(helper, skill.minLevel() < 66 || skill.upperRank() == 1,
                            skill.id() + "（Lv" + skill.minLevel() + "）が、上位職からになっていません");
                }
                if (!skill.isActive() && skill.minLevel() >= 35) {
                    latePassives++;
                    check(helper, skill.minLevel() < 70 || skill.upperRank() == 1,
                            skill.id() + "（Lv" + skill.minLevel() + "）が、上位職からになっていません");
                }
            }
            check(helper, lateActives >= 8 && latePassives >= 6,
                    name + " の Lv32 から先のスキルが足りません：アクティブ " + lateActives + "・パッシブ " + latePassives);
            check(helper, highest >= 90, name + " のいちばん後のスキルが Lv90 より前です：" + highest);
        }
        check(helper, GrowthRules.current().totalSkillPoints(100) == 119 && GrowthRules.current().totalPassivePoints(100) == 149,
                "Lv100 のポイントが、スキル119・パッシブ149 ではありません：" + GrowthRules.current().totalSkillPoints(100) + "・"
                        + GrowthRules.current().totalPassivePoints(100));
        helper.succeed();
    }

    // ================================================================ ローグ

    /**
     * 毒の極み（ご意見「毒を5回連続で付与して攻撃すると大ダメージが出る」）：毒が4つでは何も起きず、5つ重なった敵に当てると、毒を
     * すべて弾けさせて、攻撃 ×（2 + 値 ÷ 10）のダメージ。毒をまとう強化（毒塗り）は5つまで重なる。
     */
    @GameTest(template = EMPTY)
    public static void venomClimaxBursts(GameTestHelper helper) {
        FakePlayer player = fake(helper, "climax");
        PlayerData data = setup(player, "rogue", "apprentice_daggers", 30);
        SkillDef climax = skill("rogue/venom_climax");
        SkillTreeService.forceRank(player, data, climax, 1);
        check(helper, AfflictionService.BASE_POISON_CAP == 5, "毒塗り・毒の連鎖の毒の上限が5ではありません");
        TrainingDummy dummy = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(1, 1, 1));
        dummy.setDummyDefense(0);
        try {
            long now = helper.getLevel().getGameTime();
            AfflictionService.addPoison(dummy, 4, 5, 1.0, 200, player);
            float before = dummy.getDummyHp();
            HitHooks.afterHit(player, data, dummy, 10.0, null, false, now);
            check(helper, AfflictionService.poisonStacks(dummy) == 4 && Math.abs(dummy.getDummyHp() - before) < 1.0E-3,
                    "毒が4つなのに、毒の極みが弾けました：" + AfflictionService.poisonStacks(dummy));
            AfflictionService.addPoison(dummy, 1, 5, 1.0, 200, player);
            check(helper, AfflictionService.poisonStacks(dummy) == 5, "毒が5つ重なりません：" + AfflictionService.poisonStacks(dummy));
            HitHooks.afterHit(player, data, dummy, 10.0, null, false, now);
            check(helper, AfflictionService.poisonStacks(dummy) == 0, "毒が5つの敵に当てても、毒が弾けません");
            double dealt = before - dummy.getDummyHp();
            double expected = data.getStats().get(StatType.ATTACK) * (2.0 + climax.passive().value(1) / 10.0);
            check(helper, dealt >= expected * 0.95, "毒の極みのダメージが小さすぎます：" + dealt + "（" + expected + " のはず）");
            // 弾けた後は、また5つ重ねるまで起きない
            float after = dummy.getDummyHp();
            HitHooks.afterHit(player, data, dummy, 10.0, null, false, now);
            check(helper, Math.abs(dummy.getDummyHp() - after) < 1.0E-3, "毒がないのに、毒の極みが弾けました");
        } finally {
            dummy.discard();
        }
        helper.succeed();
    }

    /**
     * 透明化（ご意見「透明化」）：姿が消え（敵に見失われ、透明の効果がつく）、次の一撃は値の分強く・必ず会心。攻撃が当たると姿が戻る。
     * （偽のプレイヤーはプレイヤー一覧に入らず、スキルの「使った人」が見つからないため、効き目は StealthService を直接呼んで確かめる。
     * スキルを使う流れは LAN で確かめる）
     */
    @GameTest(template = EMPTY)
    public static void vanishMakesNextHitCrit(GameTestHelper helper) {
        FakePlayer player = fake(helper, "vanish");
        PlayerData data = setup(player, "rogue", "apprentice_daggers", 30);
        SkillDef vanish = skill("rogue/vanish");
        SkillTreeService.forceRank(player, data, vanish, 1);
        EffectDef effect = vanish.effects().stream().filter(e -> e.type() == EffectDef.Type.INVISIBILITY).findFirst().orElse(null);
        check(helper, effect != null, "透明化に、姿を消す効果がありません");
        TrainingDummy dummy = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(1, 1, 1));
        try {
            long now = helper.getLevel().getGameTime();
            CombatBonuses.Offense before = CombatBonuses.offense(player, data, dummy, null, false, now);
            check(helper, data.loadoutSlotOf(vanish.id()) >= 0 && vanish.cooldown(1) > 0, "透明化がスキル枠に入りません");
            StealthService.vanish(player, net.minecraft.util.Mth.ceil(effect.value("duration", 1) * 20.0), effect.value("value", 1));
            check(helper, data.getBuffs().invisible(now) && StealthService.hidden(player), "透明化で、姿が消えていません");
            check(helper, player.hasEffect(MobEffects.INVISIBILITY) && player.hasEffect(ModEffects.INVISIBLE.get()),
                    "透明化の効果（透明・アイコン）が付いていません");
            CombatBonuses.Offense during = CombatBonuses.offense(player, data, dummy, null, false, now);
            double power = effect.value("value", 1);
            check(helper, Math.abs(during.multiplier() - before.multiplier() * (1.0 + power / 100.0)) < 1.0E-6,
                    "姿を消している間の一撃が +" + power + "% になりません：" + before.multiplier() + " → " + during.multiplier());
            check(helper, during.critBonus() >= 100.0, "姿を消している間の一撃が、必ず会心になりません：" + during.critBonus());
            HitHooks.afterHit(player, data, dummy, 10.0, null, false, now);
            check(helper, !data.getBuffs().invisible(now) && !StealthService.hidden(player) && !player.hasEffect(MobEffects.INVISIBILITY),
                    "攻撃しても、姿が戻りません");
        } finally {
            dummy.discard();
        }
        helper.succeed();
    }

    /**
     * 掠め取り・盗賊の勘（ご意見「敵を倒した際のドロップを増やすスキル」）：掠め取りは獲物の印（落とし物 +値%）をつける。印は強い方が
     * 残り、倒れたときに一度だけ使われる。盗賊の勘は、自分の受け取る落とし物 +値%。
     */
    @GameTest(template = EMPTY)
    public static void plunderMarksLoot(GameTestHelper helper) {
        FakePlayer player = fake(helper, "plunder");
        PlayerData data = setup(player, "rogue", "apprentice_daggers", 30);
        SkillDef plunder = skill("rogue/plunder");
        EffectDef mark = plunder.effects().stream().filter(e -> e.type() == EffectDef.Type.LOOT_MARK).findFirst().orElse(null);
        check(helper, mark != null && mark.value("value", 1) >= 50.0, "掠め取りに、獲物の印（落とし物 +50%以上）がありません");
        TrainingDummy dummy = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(1, 1, 1));
        try {
            AfflictionService.lootMark(dummy, 60.0, 400, player);
            AfflictionService.lootMark(dummy, 40.0, 400, player);
            check(helper, Math.abs(AfflictionService.lootMarkBonus(dummy) - 60.0) < EPSILON, "獲物の印が強い方（60）になっていません："
                    + AfflictionService.lootMarkBonus(dummy));
            check(helper, dummy.hasEffect(ModEffects.LOOT_MARK.get()), "獲物の印の効果（アイコン）が付いていません");
            check(helper, Math.abs(AfflictionService.consumeLootMark(dummy) - 60.0) < EPSILON && AfflictionService.lootMarkBonus(dummy) == 0.0,
                    "倒れたときに、獲物の印が一度だけ使われません");
        } finally {
            dummy.discard();
        }
        check(helper, PassiveService.value(data, PassiveDef.Type.THIEF_LUCK) == 0.0, "覚えていない盗賊の勘が効いています");
        SkillDef luck = skill("rogue/thief_luck");
        SkillTreeService.forceRank(player, data, luck, 1);
        check(helper, Math.abs(PassiveService.value(data, PassiveDef.Type.THIEF_LUCK) - luck.passive().value(1)) < EPSILON
                && luck.passive().value(1) > 0, "盗賊の勘の値が効いていません：" + PassiveService.value(data, PassiveDef.Type.THIEF_LUCK));
        helper.succeed();
    }

    // ================================================================ どの職業にも使える新しいパッシブ

    /**
     * 12月13日のパッシブ：剛力無双（攻撃 +%）・守護の誓い（最大HP +%）・城塞の身（防御 +%）・星の魔力（魔力 +%）・流星の会心（会心 +）・
     * 冷静な集中（クールダウン短縮 +）・深い慈しみ（回復量 +）・剛剣の真髄（その流派のスキル +%）・大魔導（奥義 +%）。
     */
    @GameTest(template = EMPTY)
    public static void newPassivesWork(GameTestHelper helper) {
        FakePlayer player = fake(helper, "passives");
        PlayerData data = setup(player, "knight", "apprentice_greatsword", 60);
        expectPercentUp(helper, player, data, "knight/brute_force", StatType.ATTACK);
        expectPercentUp(helper, player, data, "knight/guardian_vow", StatType.HP);
        expectPercentUp(helper, player, data, "knight/fortress_body", StatType.DEFENSE);
        // その流派のスキルだけが強くなる（剛剣の真髄：剛剣の流派）
        TrainingDummy dummy = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(1, 1, 1));
        try {
            SkillDef essence = skill("knight/greatsword_essence");
            SkillTreeService.forceRank(player, data, essence, 1);
            long now = helper.getLevel().getGameTime();
            double greatsword = CombatBonuses.offense(player, data, dummy, skill("knight/heavy_slash"), false, now).multiplier();
            double guardian = CombatBonuses.offense(player, data, dummy, skill("knight/call"), false, now).multiplier();
            check(helper, Math.abs(greatsword / guardian - (1.0 + essence.passive().value(1) / 100.0)) < 1.0E-6,
                    "剛剣の真髄が、剛剣の流派のスキルだけに効いていません：" + greatsword + "・" + guardian);

            JobService.setJobForced(player, data, job("wizard"));
            LevelService.recompute(player, data);
            expectPercentUp(helper, player, data, "wizard/star_mana", StatType.MAGIC);
            expectFlatUp(helper, player, data, "wizard/meteor_crit", StatType.CRIT);
            expectFlatUp(helper, player, data, "wizard/cold_focus", StatType.COOLDOWN_REDUCTION);
            SkillDef archmage = skill("wizard/archmage");
            SkillTreeService.forceRank(player, data, archmage, 1);
            double ultimate = CombatBonuses.offense(player, data, dummy, skill("wizard/starfall"), false, now).multiplier();
            double normal = CombatBonuses.offense(player, data, dummy, skill("wizard/lamp_bolt"), false, now).multiplier();
            check(helper, Math.abs(ultimate / normal - (1.0 + archmage.passive().value(1) / 100.0)) < 1.0E-6,
                    "大魔導が、奥義だけに効いていません：" + ultimate + "・" + normal);

            JobService.setJobForced(player, data, job("healer"));
            LevelService.recompute(player, data);
            expectFlatUp(helper, player, data, "healer/deep_mercy", StatType.HEAL_POWER);
        } finally {
            dummy.discard();
        }
        helper.succeed();
    }

    /**
     * ウィザード改善（ご意見「火力をもっと高くする」）：魔法のダメージの倍率は前の1.3倍（灯火弾 1.3 → 1.69・星降り 6.0 → 7.8）。
     * ローグの作り直し（ご意見「素の攻撃を少し上げる」）：攻撃 +25%。
     */
    @GameTest(template = EMPTY)
    public static void wizardAndRogueAreStronger(GameTestHelper helper) {
        check(helper, Math.abs(damageCoefficient("wizard/lamp_bolt") - 1.69) < 1.0E-6, "灯火弾の倍率が1.69ではありません："
                + damageCoefficient("wizard/lamp_bolt"));
        check(helper, Math.abs(damageCoefficient("wizard/starfall") - 7.8) < 1.0E-6, "星降りの倍率が7.8ではありません："
                + damageCoefficient("wizard/starfall"));
        check(helper, Math.abs(job("rogue").statPercent(StatType.ATTACK) - 25.0) < 1.0E-6, "ローグの攻撃が +25% ではありません："
                + job("rogue").statPercent(StatType.ATTACK));
        helper.succeed();
    }

    // ================================================================ 道具

    private static void expectPercentUp(GameTestHelper helper, ServerPlayer player, PlayerData data, String path, StatType stat) {
        double before = data.getStats().get(stat);
        SkillDef skill = skill(path);
        SkillTreeService.forceRank(player, data, skill, 1);
        double after = data.getStats().get(stat);
        double percent = skill.passive().value(1);
        // 割合は職業などの % と足し合わせてからかかる（端数は丸める）ので、上がったことだけを見る
        check(helper, percent > 0 && after > before + 1.0E-6,
                path + " で " + stat + " が上がっていません：" + before + " → " + after + "（+" + percent + "%）");
    }

    private static void expectFlatUp(GameTestHelper helper, ServerPlayer player, PlayerData data, String path, StatType stat) {
        double before = data.getStats().get(stat);
        SkillDef skill = skill(path);
        SkillTreeService.forceRank(player, data, skill, 1);
        double after = data.getStats().get(stat);
        double value = skill.passive().value(1);
        check(helper, value > 0 && Math.abs(after - before - value) < 1.0E-6,
                path + " で " + stat + " が +" + value + " になりません：" + before + " → " + after);
    }

    private static double damageCoefficient(String path) {
        return skill(path).effects().stream().filter(e -> e.type() == EffectDef.Type.DAMAGE)
                .mapToDouble(e -> e.value("coefficient", 1)).max().orElse(0.0);
    }

    private static PlayerData setup(ServerPlayer player, String jobName, String weapon, int level) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, level);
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
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am13_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1213:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static ResourceLocation id(String path) {
        return AmemaruMod.id(path);
    }

    private static JobDef job(String name) {
        JobDef job = SkillRegistry.get().job(id(name));
        if (job == null) {
            throw new GameTestAssertException("職業がありません：" + name);
        }
        return job;
    }

    private static SkillDef skill(String path) {
        SkillDef skill = SkillRegistry.get().skill(id(path));
        if (skill == null) {
            throw new GameTestAssertException("スキルがありません：" + path);
        }
        return skill;
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }
}
