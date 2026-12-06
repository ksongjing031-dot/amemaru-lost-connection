package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.StatusService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.entity.TrainingDummy;
import jp.amemaru.lostconnection.job.FormService;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.SkillContext;
import jp.amemaru.lostconnection.job.SkillService;
import jp.amemaru.lostconnection.job.SkillTreeService;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.job.def.SkillTreeDef;
import jp.amemaru.lostconnection.player.BuffState;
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
import java.util.Map;
import java.util.UUID;

/**
 * 型（かた）：ウィザードの大詠唱・連唱・星結び（11月30日。改善計画 B-3「スキルツリーの成長設計」。docs/phase8_1130_form.md）。
 *
 * <ul>
 *   <li>ツリーの形：核の下の門から、型3つ（Lv30・3ポイント・1つだけ）→ 型の技2段（Lv36・Lv42・2ポイント・段ごとに2つから1つ）→
 *       型の極み（Lv48・4ポイント）。型の節はステータスを上げない。ほかの職業には、まだない</li>
 *   <li>取れる決まり：レベル・同じ組からは1つだけ・白紙の誓約書（やり直し）で選び直せる</li>
 *   <li>効き目：詠唱の膜・重ね詠み・歩み詠み・膜返し・天文詠唱／連唱・流れ唱え・解き放ち・名残の響き・即時つなぎ・連唱・極／
 *       星結び・照らす星・星渡り・星の楔・星の癒し・星結び・極</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WizardFormGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final ResourceLocation WIZARD = AmemaruMod.id("wizard");
    private static final String[] EFFECTS = {FormService.GRAND, FormService.GRAND_STACK, FormService.GRAND_WALK, FormService.GRAND_OPEN,
            FormService.GRAND_RECOIL, FormService.GRAND_PEAK, FormService.CHAIN, FormService.CHAIN_FLOW, FormService.CHAIN_LINK,
            FormService.CHAIN_RELEASE, FormService.CHAIN_ECHO, FormService.CHAIN_PEAK, FormService.STARS, FormService.STARS_GUIDE,
            FormService.STARS_HOP, FormService.STARS_MEND, FormService.STARS_WEDGE, FormService.STARS_PEAK};

    private WizardFormGameTests() {
    }

    /** ツリーの形：型の節18（型3・型の技12・型の極み3）。レベル・費用・組・説明。核から行ける。ほかの職業には、まだない。 */
    @GameTest(template = EMPTY)
    public static void wizardFormTreeShape(GameTestHelper helper) {
        SkillTreeDef tree = TreeTestUtil.tree(WIZARD);
        int[] count = new int[4];
        Map<String, Integer> groups = new java.util.HashMap<>();
        int[] levels = {30, 36, 42, 48};
        int[] costs = {3, 2, 2, 4};
        for (SkillTreeDef.Node node : tree.nodes()) {
            if (!node.isFormNode()) {
                continue;
            }
            count[node.tier()]++;
            check(helper, node.level() == levels[node.tier()] && node.cost() == costs[node.tier()],
                    node.id() + " のレベルか費用が違います：Lv" + node.level() + "・" + node.cost());
            check(helper, !node.description().isEmpty() && node.flat().isEmpty() && node.percent().isEmpty(),
                    node.id() + " に説明がないか、ステータスを上げます（型の節は、技の動きを変える）");
            if (!node.group().isEmpty()) {
                groups.merge(node.group(), 1, Integer::sum);
            }
            check(helper, node.tier() == 3 ? node.group().isEmpty() : node.tier() == 0 ? node.group().equals("form")
                    : node.group().equals(node.form() + ":" + node.tier()), node.id() + " の組が違います：" + node.group());
        }
        check(helper, count[0] == 3 && count[1] == 6 && count[2] == 6 && count[3] == 3,
                "型の節の数が違います：" + java.util.Arrays.toString(count));
        check(helper, groups.get("form") == 3, "型の組が3つではありません");
        for (Map.Entry<String, Integer> entry : groups.entrySet()) {
            check(helper, entry.getKey().equals("form") || entry.getValue() == 2, "型の技の段が2つから1つになっていません：" + entry);
        }
        for (String effect : EFFECTS) {
            SkillTreeDef.Node node = tree.formNode(effect);
            check(helper, node != null, "型の効き目の節がありません：" + effect);
        }
        // 型の極みまで、核から道がつながる
        PlayerData empty = new PlayerData();
        for (String id : new String[]{"f:grand:peak", "f:chain:peak", "f:stars:peak"}) {
            check(helper, !TreeTestUtil.path(tree, empty, id).isEmpty(), id + " へ、核から行けません");
        }
        // まだウィザードだけ（ほかの職業は、確かめてから広げる）
        for (String other : new String[]{"knight", "healer", "archer", "rogue", "monk"}) {
            for (SkillTreeDef.Node node : TreeTestUtil.tree(AmemaruMod.id(other)).nodes()) {
                check(helper, !node.isFormNode(), other + " に型の節があります（まずウィザードから）");
            }
        }
        helper.succeed();
    }

    /** 取れる決まり：レベル（型は30から・型の技は36と42・極みは48）・同じ組からは1つだけ・やり直すと選び直せる。 */
    @GameTest(template = EMPTY)
    public static void formNodesFollowLevelAndGroups(GameTestHelper helper) {
        FakePlayer player = fake(helper, "rules");
        PlayerData data = wizard(player, 29);
        SkillTreeDef tree = TreeTestUtil.tree(WIZARD);
        List<String> path = TreeTestUtil.path(tree, data, "f:grand");
        for (String id : path.subList(0, path.size() - 1)) {
            TreeTestUtil.take(helper, player, data, tree, id);
        }
        check(helper, SkillTreeService.canTakeNode(data, tree, "f:grand") == SkillTreeService.Blocker.FORM_LEVEL,
                "Lv29 で型を取れる判定です：" + SkillTreeService.canTakeNode(data, tree, "f:grand"));
        LevelService.setLevel(player, data, 30);
        int spent = SkillTreeService.spentPoints(data);
        TreeTestUtil.take(helper, player, data, tree, "f:grand");
        check(helper, SkillTreeService.spentPoints(data) == spent + 3, "型に使うポイントが3ではありません");
        check(helper, SkillTreeService.canTakeNode(data, tree, "f:chain") == SkillTreeService.Blocker.FORM_CHOSEN,
                "型を2つ取れる判定です：" + SkillTreeService.canTakeNode(data, tree, "f:chain"));
        check(helper, SkillTreeService.canTakeNode(data, tree, "f:grand:stack") == SkillTreeService.Blocker.FORM_LEVEL,
                "Lv30 で型の技を取れる判定です");
        LevelService.setLevel(player, data, 36);
        TreeTestUtil.take(helper, player, data, tree, "f:grand:stack");
        check(helper, SkillTreeService.canTakeNode(data, tree, "f:grand:walk") == SkillTreeService.Blocker.FORM_CHOSEN,
                "同じ段の型の技を2つ取れる判定です");
        check(helper, FormService.has(data, FormService.GRAND) && FormService.has(data, FormService.GRAND_STACK)
                && !FormService.has(data, FormService.CHAIN), "取った型の効き目が、正しく分かりません");
        // やり直す（白紙の誓約書と同じ）と、ほかの型を選び直せる
        SkillTreeService.resetSkills(player, data);
        check(helper, !FormService.has(data, FormService.GRAND), "やり直しても、型が残っています");
        TreeTestUtil.takePath(helper, player, data, tree, "f:chain");
        check(helper, FormService.has(data, FormService.CHAIN), "やり直したあと、ほかの型を選べません");
        helper.succeed();
    }

    /** 大詠唱：長い詠唱の膜（障壁。強い一撃でも途切れない）・長い詠唱のダメージ・重ね詠み（次の長い詠唱が40%短い）。 */
    @GameTest(template = EMPTY)
    public static void grandFilmAndStack(GameTestHelper helper) {
        FakePlayer player = fake(helper, "grand");
        PlayerData data = wizard(player, 48);
        force(data, "f:grand", "f:grand:stack");
        SkillDef meteor = skill("meteor_shower");
        int slot = learn(helper, player, data, meteor);
        long now = helper.getLevel().getGameTime();
        Vec3 aim = player.position().add(player.getLookAngle().scale(4.0));
        check(helper, SkillService.castTicks(data, meteor, 1, now) == 40, "重ね詠みの前に、流星群の詠唱が短くなっています");
        check(helper, SkillService.tryUse(player, data, slot, -1, aim).ok() && data.getCasting() != null, "流星群の詠唱が始まりません");
        BuffState buffs = data.getBuffs();
        double expected = data.getStats().get(StatType.MAGIC) * 1.2;
        check(helper, buffs.barrier(now) && Math.abs(buffs.barrierAmount - expected) < 1.0E-3,
                "長い詠唱の膜が、魔力×1.2の障壁になりません：" + buffs.barrierAmount + "／" + expected);
        check(helper, !SkillService.onStrongHit(player) && data.getCasting() != null, "詠唱の膜があるのに、強い一撃で途切れました");
        SkillService.testFinishCast(player, data);
        check(helper, data.getCasting() == null && buffs.formStackUntil > now, "唱えきっても、重ね詠みがつきません");
        check(helper, SkillService.castTicks(data, meteor, 1, now) == 24, "重ね詠みで、次の流星群の詠唱が40%短くなりません："
                + SkillService.castTicks(data, meteor, 1, now));
        // 長い詠唱のダメージ+10%（短い詠唱は変わらない）
        SkillContext longCtx = new SkillContext(player, data.getStats(), meteor, 0, 1);
        FormService.prepare(longCtx, data, meteor, 1, now);
        SkillContext shortCtx = new SkillContext(player, data.getStats(), skill("comet"), 0, 1);
        FormService.prepare(shortCtx, data, skill("comet"), 1, now);
        check(helper, Math.abs(longCtx.multiplier - 1.1) < 1.0E-6 && Math.abs(shortCtx.multiplier - 1.0) < 1.0E-6,
                "大詠唱で、長い詠唱だけが強くなっていません：" + longCtx.multiplier + "・" + shortCtx.multiplier);
        // 次の長い詠唱を始めると、重ね詠みは使われる
        data.clearCooldowns();
        data.setMp(data.getStats().maxMp());
        buffs.clearBarrier();
        check(helper, SkillService.tryUse(player, data, slot, -1, aim).ok(), "2回目の流星群の詠唱が始まりません");
        check(helper, buffs.formStackUntil == 0, "重ね詠みが、次の長い詠唱で使われません");
        SkillService.cancelCast(player, data, false);
        helper.succeed();
    }

    /** 歩み詠み（長い詠唱の間も硬直なし・膜は6割）・膜返し（膜が強い一撃を受け止めると、まわりの敵に凍え。1回の詠唱で1度）。 */
    @GameTest(template = EMPTY)
    public static void grandWalkAndRecoil(GameTestHelper helper) {
        FakePlayer player = fake(helper, "walk");
        PlayerData data = wizard(player, 48);
        force(data, "f:grand", "f:grand:walk", "f:grand:recoil");
        SkillDef meteor = skill("meteor_shower");
        int slot = learn(helper, player, data, meteor);
        TrainingDummy dummy = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(2, 1, 1));
        try {
            long now = helper.getLevel().getGameTime();
            player.removeEffect(ModEffects.ATTACK_LOCK.get());
            check(helper, SkillService.tryUse(player, data, slot, -1, player.position().add(player.getLookAngle().scale(4.0))).ok(),
                    "流星群の詠唱が始まりません");
            check(helper, player.getEffect(ModEffects.ATTACK_LOCK.get()) == null && player.hasEffect(ModEffects.CHANTING.get()),
                    "歩み詠みなのに、長い詠唱の間に足を止める硬直がつきました");
            double expected = data.getStats().get(StatType.MAGIC) * 1.2 * 0.6;
            check(helper, Math.abs(data.getBuffs().barrierAmount - expected) < 1.0E-3, "歩み詠みの膜が6割の厚さになりません");
            check(helper, !SkillService.onStrongHit(player), "膜があるのに、途切れました");
            check(helper, StatusService.chill(dummy) >= 2 && data.getBuffs().filmCastStart == -1, "膜返しで、まわりの敵に凍えがつきません："
                    + StatusService.chill(dummy));
            SkillService.cancelCast(player, data, false);
        } finally {
            dummy.discard();
        }
        helper.succeed();
    }

    /** 天文詠唱：長い詠唱を唱えきると、次の長い詠唱を詠唱なしで放てる（奥義はのぞく。使うと30秒あと）。 */
    @GameTest(template = EMPTY)
    public static void grandPeakFreesNextLongCast(GameTestHelper helper) {
        FakePlayer player = fake(helper, "peak");
        PlayerData data = wizard(player, 48);
        force(data, "f:grand", "f:grand:peak");
        SkillDef meteor = skill("meteor_shower");
        SkillDef lance = skill("light_lance");
        int meteorSlot = learn(helper, player, data, meteor);
        int lanceSlot = learn(helper, player, data, lance);
        long now = helper.getLevel().getGameTime();
        check(helper, SkillService.tryUse(player, data, meteorSlot, -1, player.position().add(player.getLookAngle().scale(4.0))).ok(),
                "流星群の詠唱が始まりません");
        SkillService.testFinishCast(player, data);
        check(helper, data.getBuffs().formInstantUntil > now && SkillService.castTicks(data, lance, 1, now) == 0
                        && SkillService.castTicks(data, skill("starfall"), 1, now) > 0,
                "唱えきっても、次の長い詠唱（奥義はのぞく）が詠唱なしになりません");
        data.setMp(data.getStats().maxMp());
        check(helper, SkillService.tryUse(player, data, lanceSlot, -1, null).ok() && data.getCasting() == null,
                "天文詠唱で、光槍が詠唱なしに放たれません");
        check(helper, data.getBuffs().formInstantUntil == 0 && data.getBuffs().formInstantReadyAt >= now + 600
                && SkillService.castTicks(data, lance, 1, now) > 0, "天文詠唱を使ったあと、30秒の間があきません");
        helper.succeed();
    }

    /** 連唱：短い詠唱を放つたびに重なり（3つまで）、1つにつき20%短い。流れ唱え（2つから、詠唱中の効き目なし）。 */
    @GameTest(template = EMPTY)
    public static void chainStacksSpeedShortCasts(GameTestHelper helper) {
        FakePlayer player = fake(helper, "chain");
        PlayerData data = wizard(player, 48);
        force(data, "f:chain", "f:chain:flow");
        SkillDef comet = skill("comet");
        int slot = learn(helper, player, data, comet);
        long now = helper.getLevel().getGameTime();
        check(helper, SkillService.castTicks(data, comet, 1, now) == 16, "連唱の前に、彗星の詠唱が0.8秒ではありません");
        check(helper, SkillService.tryUse(player, data, slot, -1, null).ok() && player.hasEffect(ModEffects.CHANTING.get()),
                "連唱がないのに、詠唱中の効き目がつきません");
        SkillService.testFinishCast(player, data);
        check(helper, FormService.chainStacks(data, now) == 1, "短い詠唱を唱えきっても、連唱が重なりません");
        check(helper, SkillService.castTicks(data, comet, 1, now) == 13, "連唱1つで、彗星の詠唱が20%短くなりません："
                + SkillService.castTicks(data, comet, 1, now));
        FormService.addChainStack(player, data, now);
        FormService.addChainStack(player, data, now);
        FormService.addChainStack(player, data, now);
        check(helper, FormService.chainStacks(data, now) == 3 && SkillService.castTicks(data, comet, 1, now) == 7,
                "連唱が3つで止まらないか、詠唱が60%短くなりません");
        data.clearCooldowns();
        data.setMp(data.getStats().maxMp());
        player.removeEffect(ModEffects.CHANTING.get());
        check(helper, SkillService.tryUse(player, data, slot, -1, null).ok() && data.getCasting() != null
                && !player.hasEffect(ModEffects.CHANTING.get()), "流れ唱えなのに、短い詠唱の間に詠唱中の効き目がつきました");
        SkillService.cancelCast(player, data, false);
        // 時間切れで消える
        check(helper, FormService.chainStacks(data, now + 200) == 0, "連唱が時間切れで消えません");
        helper.succeed();
    }

    /** 解き放ち（連唱が最大で長い詠唱が半分・連唱を使う）・名残の響き（時間切れで、まわりの敵にダメージ）・即時つなぎ・連唱・極。 */
    @GameTest(template = EMPTY)
    public static void chainTechniques(GameTestHelper helper) {
        FakePlayer player = fake(helper, "chain_tech");
        PlayerData data = wizard(player, 48);
        force(data, "f:chain", "f:chain:link", "f:chain:release", "f:chain:echo", "f:chain:peak");
        SkillDef meteor = skill("meteor_shower");
        int slot = learn(helper, player, data, meteor);
        long now = helper.getLevel().getGameTime();
        // 即時つなぎ：即時の攻撃の魔法でも重なる（3秒に1回）
        FormService.onInstantUse(player, data, skill("lamp_bolt"), 1, now);
        FormService.onInstantUse(player, data, skill("lamp_bolt"), 1, now + 1);
        check(helper, FormService.chainStacks(data, now + 1) == 1, "即時つなぎで、連唱が1つ（3秒に1回）重なりません");
        FormService.addChainStack(player, data, now);
        FormService.addChainStack(player, data, now);
        // 連唱・極：連唱が最大のときの短い詠唱は、もう一度響く
        SkillContext ctx = new SkillContext(player, data.getStats(), skill("comet"), 0, 1);
        FormService.prepare(ctx, data, skill("comet"), 1, now);
        check(helper, ctx.awakenEcho >= 50.0, "連唱・極で、短い詠唱がもう一度響きません");
        // 解き放ち：長い詠唱が半分になり、連唱を使う
        check(helper, SkillService.castTicks(data, meteor, 1, now) == 20, "解き放ちで、流星群の詠唱が半分になりません："
                + SkillService.castTicks(data, meteor, 1, now));
        check(helper, SkillService.tryUse(player, data, slot, -1, player.position().add(player.getLookAngle().scale(4.0))).ok()
                && FormService.chainStacks(data, now) == 0, "解き放ちで、連唱が使われません");
        SkillService.cancelCast(player, data, false);
        // 名残の響き：時間切れで消えるとき、まわりの敵にダメージ
        TrainingDummy dummy = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(2, 1, 1));
        try {
            FormService.addChainStack(player, data, now);
            FormService.addChainStack(player, data, now);
            SkillTreeDef.Node echo = FormService.find(data, FormService.CHAIN_ECHO);
            check(helper, echo != null && FormService.chainEcho(player, data, echo, 2) >= 1, "名残の響きが、まわりの敵に当たりません");
            data.getBuffs().chainUntil = now - 1;
            FormService.tick(player, data, now);
            check(helper, data.getBuffs().chainStacks == 0, "時間切れの連唱が消えません");
        } finally {
            dummy.discard();
        }
        helper.succeed();
    }

    /** 星結び：仲間の攻撃で星痕（3つから）が弾ける。照らす星・星渡り・星の楔・星の癒し・星結び・極。 */
    @GameTest(template = EMPTY)
    public static void starsDetonateWithAllies(GameTestHelper helper) {
        FakePlayer wizard = fake(helper, "stars");
        PlayerData data = wizard(wizard, 48);
        FakePlayer ally = fake(helper, "stars_ally");
        PlayerData allyData = PlayerDataCapability.get(ally).orElseThrow(() -> new GameTestAssertException("仲間のデータがありません"));
        JobService.setJobForced(ally, allyData, SkillRegistry.get().job(AmemaruMod.id("knight")));
        LevelService.setLevel(ally, allyData, 40);
        LevelService.recompute(ally, allyData);
        allyData.getBuffs().clear();
        force(data, "f:stars", "f:stars:guide", "f:stars:hop", "f:stars:mend", "f:stars:wedge", "f:stars:peak");
        TrainingDummy first = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(2, 1, 1));
        TrainingDummy second = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(0, 1, 1));
        try {
            long now = helper.getLevel().getGameTime();
            StatusService.addBrand(first, 2, 200, wizard);
            check(helper, FormService.allyDetonate(wizard, data, ally, first, now) == 0 && StatusService.brands(first) == 2,
                    "星痕が2つなのに、仲間の攻撃で弾けました");
            StatusService.addBrand(first, 2, 200, wizard);
            allyData.setHp(allyData.getStats().maxHp() * 0.5);
            double hpBefore = allyData.getHp();
            check(helper, FormService.allyDetonate(wizard, data, ally, first, now) == 4 && StatusService.brands(first) == 0,
                    "星痕が4つあるのに、仲間の攻撃で弾けません");
            check(helper, data.getBuffs().powerUp(now) >= 8.0 && allyData.getBuffs().powerUp(now) >= 8.0, "照らす星で、与えるダメージが上がりません");
            check(helper, StatusService.brands(second) == 2, "星渡りで、となりの敵に星痕が移りません：" + StatusService.brands(second));
            check(helper, StatusService.staggered(first), "星の楔（4つで弾けた）で、敵がよろめきません");
            check(helper, allyData.getHp() > hpBefore, "星の癒しで、仲間のHPが戻りません");
            check(helper, allyData.getBuffs().supported(now), "星結び・極で、仲間が連携支援を受けません");
        } finally {
            first.discard();
            second.discard();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static void force(PlayerData data, String... nodes) {
        for (String node : nodes) {
            data.addTreeNode(node);
        }
    }

    private static SkillDef skill(String name) {
        SkillDef skill = SkillRegistry.get().skill(AmemaruMod.id("wizard/" + name));
        if (skill == null) {
            throw new GameTestAssertException("ウィザードの魔法がありません：" + name);
        }
        return skill;
    }

    private static PlayerData wizard(FakePlayer player, int level) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータがありません"));
        JobDef job = SkillRegistry.get().job(WIZARD);
        JobService.setJobForced(player, data, job);
        SkillTreeService.resetSkills(player, data);
        LevelService.setLevel(player, data, level);
        Item staff = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("apprentice_staff"));
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(staff));
        LevelService.recompute(player, data);
        data.getBuffs().clear();
        data.setMp(data.getStats().maxMp());
        data.setCasting(null);
        data.clearCooldowns();
        return data;
    }

    private static int learn(GameTestHelper helper, FakePlayer player, PlayerData data, SkillDef skill) {
        SkillTreeService.forceRank(player, data, skill, 1);
        int slot = data.loadoutSlotOf(skill.id());
        check(helper, slot >= 0, skill.id() + " がスキルの枠に入りません");
        return slot;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amfm_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-wizard-form:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
