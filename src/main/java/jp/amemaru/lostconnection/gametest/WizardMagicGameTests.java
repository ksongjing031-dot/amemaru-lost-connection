package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.StatusService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.entity.TrainingDummy;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.SkillDescriber;
import jp.amemaru.lostconnection.job.SkillExecutor;
import jp.amemaru.lostconnection.job.SkillService;
import jp.amemaru.lostconnection.job.SkillTreeService;
import jp.amemaru.lostconnection.job.def.BuffKind;
import jp.amemaru.lostconnection.job.def.EffectDef;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.player.CastState;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.SkillCooldown;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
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
 * ウィザードの魔法の詠唱（11月30日のご指示：ゲーム体験改善の追加指示書 9章。改善計画 Stage B-4。docs/phase8_1130_wizard.md）。
 *
 * <ul>
 *   <li>種類：即時（詠唱なし）・溜め・短詠唱（歩ける・途切れない）・長詠唱（止まる・強い一撃で途切れる・隙の敵に大きく・
 *       崩せる構えを止めるよろめき）・奥義（途切れる）・支援と守り。魔法はひとつも消さない</li>
 *   <li>途切れる：長い詠唱の途中でボスの強い一撃を受けると途切れ、MP は半分だけ使い、次までの間は短い（ひとりならすぐ）。
 *       盾結び・誓いの円陣・障壁（光の帳・祝福の盾）に守られていれば途切れない。短い詠唱は途切れない。ほかの職業の詠唱も途切れない</li>
 *   <li>隙：凍結・よろめきの敵は隙（長い詠唱が大きく当たる）</li>
 *   <li>説明文に、詠唱の種類と、途切れる決まりがある</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WizardMagicGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    // 12月13日：Lv32〜90 の魔法を足した（永久凍土は即時、星座の矢・天球の檻・氷槍の雨・雷龍は短い詠唱、超新星・銀河の奔流・天雷・終焉は長い詠唱）
    private static final List<String> INSTANT = List.of("lamp_bolt", "ice_shard", "frost_circle", "frost_wave", "frost_mist", "star_ring",
            "eternal_frost");
    private static final List<String> SHORT = List.of("icicle", "chain_lightning", "thunderbolt", "star_burst", "comet",
            "constellation_arrows", "celestial_sphere", "ice_lance_rain", "thunder_dragon");
    private static final List<String> LONG = List.of("meteor_shower", "blizzard", "light_lance", "absolute_zero", "supernova",
            "galactic_torrent", "final_thunder");
    private static final List<String> ULTIMATE = List.of("starfall", "ice_garden");
    private static final List<String> SUPPORT = List.of("light_veil", "star_shield", "mana_thread", "mana_focus", "blink");

    private WizardMagicGameTests() {
    }

    /** 31の攻撃・支援の魔法が、5つの種類に分かれている（数・詠唱の長さ・歩けるか・途切れるか・隙・よろめき）。12月13日に8つ足した。 */
    @GameTest(template = EMPTY)
    public static void wizardSpellKinds(GameTestHelper helper) {
        int actives = 0;
        for (SkillDef skill : SkillRegistry.get().skills()) {
            if (skill.isActive() && skill.job().equals(AmemaruMod.id("wizard"))) {
                actives++;
            }
        }
        check(helper, actives == INSTANT.size() + 1 + SHORT.size() + LONG.size() + ULTIMATE.size() + SUPPORT.size(),
                "ウィザードのアクティブの魔法の数が変わりました（魔法はひとつも消さない）：" + actives);
        for (String id : INSTANT) {
            SkillDef skill = skill(id);
            check(helper, skill.castKind(1) == SkillDef.CastKind.NONE && !skill.interruptible(), id + " が即時（詠唱なし）ではありません");
        }
        check(helper, skill("lamp_barrage").isCharged() && skill("lamp_barrage").castKind(1) == SkillDef.CastKind.NONE,
                "灯火の連弾が溜めの魔法ではありません");
        for (String id : SHORT) {
            SkillDef skill = skill(id);
            check(helper, skill.castKind(1) == SkillDef.CastKind.SHORT && skill.cast(1) >= 0.5 - EPSILON && skill.cast(1) <= 1.0 + EPSILON
                    && !skill.interruptible() && skill.castLock() == 0, id + " が短い詠唱（0.5〜1秒・歩ける・途切れない）ではありません");
        }
        for (String id : LONG) {
            SkillDef skill = skill(id);
            check(helper, skill.castKind(1) == SkillDef.CastKind.LONG && skill.cast(1) >= 1.5 - EPSILON && skill.cast(1) <= 3.0 + EPSILON
                    && skill.interruptible() && skill.openingMultiplier() > 1.0 && skill.castSupportMultiplier() < 1.0,
                    id + " が長い詠唱（1.5〜3秒・途切れる・隙に大きく・支援で短く）ではありません");
            boolean stagger = false;
            for (EffectDef effect : skill.effects()) {
                stagger |= effect.type() == EffectDef.Type.STATUS && ModEffects.STAGGER.getId().equals(effect.statusEffect());
            }
            check(helper, stagger, id + " に、崩せる構えを止めるよろめきがありません");
        }
        for (String id : ULTIMATE) {
            SkillDef skill = skill(id);
            check(helper, skill.castKind(1) == SkillDef.CastKind.ULTIMATE && skill.interruptible(), id + " が途切れる奥義ではありません");
        }
        for (String id : SUPPORT) {
            check(helper, skill(id).castKind(1) == SkillDef.CastKind.NONE && !skill(id).interruptible(), id + " が詠唱のない支援の魔法ではありません");
        }
        // 中断の決まりは、まずウィザードだけ（ナイトの天断ち・アーチャーの流れ星の一矢・ヒーラーの呼び戻しは今のまま）
        for (String other : new String[]{"knight/heaven_cleave", "archer/shooting_star", "healer/call_back", "healer/great_call"}) {
            SkillDef skill = SkillRegistry.get().skill(AmemaruMod.id(other));
            check(helper, skill != null && skill.cast(1) > 0 && !skill.interruptible(), other + " の詠唱が途切れるようになっています");
        }
        // 説明文
        JobDef wizard = SkillRegistry.get().job(AmemaruMod.id("wizard"));
        List<String> meteor = SkillDescriber.describe(skill("meteor_shower"), wizard, 1);
        check(helper, meteor.stream().anyMatch(line -> line.contains("長い詠唱")) && meteor.stream().anyMatch(line -> line.contains("途切れる"))
                && meteor.stream().anyMatch(line -> line.contains("隙")), "流星群の説明文に、長い詠唱・途切れる・隙がありません：" + meteor);
        List<String> comet = SkillDescriber.describe(skill("comet"), wizard, 1);
        check(helper, comet.stream().anyMatch(line -> line.contains("短い詠唱") && line.contains("歩ける")),
                "彗星の説明文に、短い詠唱（歩ける）がありません：" + comet);
        helper.succeed();
    }

    /**
     * 長い詠唱：ボスの強い一撃で途切れる（MP は半分だけ使う。ひとりなら、すぐに唱え直せる。仲間がいれば、次までの間は短い）。
     * 守り（障壁・盾結び・誓いの円陣）の中では途切れない。短い詠唱は途切れない。
     */
    @GameTest(template = EMPTY)
    public static void longCastsBreakOnStrongHits(GameTestHelper helper) {
        FakePlayer player = fake(helper, "interrupt");
        PlayerData data = wizard(player);
        SkillDef meteor = skill("meteor_shower");
        SkillDef comet = skill("comet");
        int meteorSlot = learn(helper, player, data, meteor);
        int cometSlot = learn(helper, player, data, comet);
        Vec3 aim = player.position().add(player.getLookAngle().scale(4.0));
        long now = helper.getLevel().getGameTime();
        check(helper, SkillService.STRONG_HIT_POWER > 1.0, "強い一撃の倍率が、ふつうの攻撃（1）より大きくありません");

        // 守られている間は、途切れない
        data.setMp(data.getStats().maxMp());
        check(helper, SkillService.tryUse(player, data, meteorSlot, -1, aim).ok() && data.getCasting() != null, "流星群の詠唱が始まりません");
        data.getBuffs().barrierAmount = 100.0;
        data.getBuffs().barrierUntil = now + 200;
        check(helper, SkillService.castProtected(data, now) && !SkillService.interruptCast(player, data, now) && data.getCasting() != null,
                "障壁に守られているのに、長い詠唱が途切れました");
        data.getBuffs().clearBarrier();
        data.getBuffs().bondGiver = UUID.randomUUID();
        data.getBuffs().bondUntil = now + 200;
        check(helper, !SkillService.interruptCast(player, data, now) && data.getCasting() != null, "盾結びに守られているのに、長い詠唱が途切れました");
        data.getBuffs().bondGiver = null;
        data.getBuffs().bondUntil = 0;
        data.getBuffs().wardUntil = now + 200;
        check(helper, !SkillService.interruptCast(player, data, now) && data.getCasting() != null, "誓いの円陣の中なのに、長い詠唱が途切れました");
        data.getBuffs().wardUntil = 0;

        // 守りがなければ、途切れる（MP は半分だけ使う。ひとりなら、次までの間はない。まわりにプレイヤーがいれば、短い間がつく）
        boolean alone = SkillService.fightingAlone(player);
        double before = data.getMp();
        check(helper, SkillService.onStrongHit(player) && data.getCasting() == null, "強い一撃を受けても、長い詠唱が途切れません");
        check(helper, Math.abs(before - data.getMp() - meteor.mpCost(1) * SkillService.INTERRUPT_MP_SHARE) < 1.0E-3,
                "途切れた長い詠唱で、MP の半分を使っていません：" + before + " → " + data.getMp());
        SkillCooldown after = data.getCooldown(meteor.id());
        if (alone) {
            check(helper, after == null || after.remaining(now) <= 0, "ひとりで戦っているのに、途切れたあとに次までの間がつきました");
        } else {
            check(helper, after != null && after.totalTicks() == SkillService.interruptCooldownTicks(data, meteor, 1, now, false),
                    "仲間がいるのに、途切れたあとの次までの間が、短い間になっていません");
        }
        // 仲間がいれば、次までの間は短い（ふつうの間の3割。1秒より短くしない）
        int full = SkillService.cooldownTicks(data, meteor, 1, now);
        int shortened = SkillService.interruptCooldownTicks(data, meteor, 1, now, false);
        check(helper, shortened >= 20 && shortened < full, "途切れたあとの次までの間が、短くなっていません：" + shortened + "／" + full);
        check(helper, SkillService.interruptCooldownTicks(data, meteor, 1, now, true) == 0, "ひとりのとき、途切れたあとに次までの間があります");

        // 短い詠唱は、途切れない
        data.setMp(data.getStats().maxMp());
        check(helper, SkillService.tryUse(player, data, cometSlot, -1, null).ok() && data.getCasting() != null, "彗星の詠唱が始まりません");
        check(helper, !SkillService.onStrongHit(player) && data.getCasting() != null, "短い詠唱が、強い一撃で途切れました");
        SkillService.cancelCast(player, data, false);
        // 詠唱していなければ、何も起きない
        check(helper, !SkillService.onStrongHit(player), "詠唱していないのに、途切れたことになりました");
        helper.succeed();
    }

    /**
     * 詠唱を短くする手段：詠唱短縮（パッシブ）・魔力集中（しばらく詠唱が20%短い）・仲間の支援（長い詠唱は3/4。星落とし・氷華の檻は半分）。
     */
    @GameTest(template = EMPTY)
    public static void castsCanBeShortened(GameTestHelper helper) {
        FakePlayer player = fake(helper, "shorten");
        PlayerData data = wizard(player);
        SkillDef meteor = skill("meteor_shower");
        long now = helper.getLevel().getGameTime();
        data.getBuffs().clear();
        check(helper, SkillService.castTicks(data, meteor, 1, now) == 40, "流星群の詠唱が2秒ではありません");
        // 魔力集中：与えるダメージと一緒に、詠唱が短くなる
        boolean quick = false;
        for (EffectDef effect : skill("mana_focus").effects()) {
            quick |= effect.type() == EffectDef.Type.BUFF && effect.buff() == BuffKind.QUICK_CHANT;
        }
        check(helper, quick, "魔力集中に、詠唱を短くする効き目がありません");
        SkillExecutor.applyBuff(player, BuffKind.QUICK_CHANT, 200, 20.0, now, null);
        check(helper, SkillService.castTicks(data, meteor, 1, now) == 32, "魔力集中の間、流星群の詠唱が1.6秒になりません："
                + SkillService.castTicks(data, meteor, 1, now));
        check(helper, SkillService.castTicks(data, meteor, 1, now + 201) == 40, "魔力集中が切れても、詠唱が短いままです");
        data.getBuffs().clear();
        // 仲間の支援：長い詠唱は3/4（流星群 2秒 → 1.5秒）。奥義は今までどおり半分
        data.getBuffs().supportFrom = UUID.randomUUID();
        data.getBuffs().supportUntil = now + 80;
        check(helper, SkillService.castTicks(data, meteor, 1, now) == 30, "仲間の支援で、流星群の詠唱が1.5秒になりません");
        check(helper, SkillService.castTicks(data, skill("starfall"), 1, now) == 40, "仲間の支援で、星落としの詠唱が半分になりません");
        check(helper, SkillService.castTicks(data, skill("comet"), 1, now) == 16, "短い詠唱（彗星）まで、仲間の支援で短くなりました");
        data.getBuffs().clear();
        helper.succeed();
    }

    /** 隙：凍結・よろめきの敵は隙（長い詠唱が大きく当たる）。ふつうの敵は隙ではない。 */
    @GameTest(template = EMPTY)
    public static void frozenAndStaggeredAreOpenings(GameTestHelper helper) {
        TrainingDummy dummy = helper.spawn(ModEntities.TRAINING_DUMMY.get(), new BlockPos(1, 1, 1));
        try {
            check(helper, !SkillExecutor.inOpening(dummy), "なにもしていない敵が、隙になっています");
            StatusService.freeze(dummy, 60, null);
            check(helper, StatusService.frozen(dummy) && SkillExecutor.inOpening(dummy), "凍結した敵が、隙になりません");
            dummy.removeEffect(ModEffects.FROZEN.get());
            dummy.addEffect(new MobEffectInstance(ModEffects.STAGGER.get(), 40, 0));
            check(helper, StatusService.staggered(dummy) && SkillExecutor.inOpening(dummy), "よろめいた敵が、隙になりません");
            dummy.removeEffect(ModEffects.STAGGER.get());
            check(helper, !SkillExecutor.inOpening(dummy), "よろめきが消えても、隙のままです");
        } finally {
            dummy.discard();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static SkillDef skill(String name) {
        SkillDef skill = SkillRegistry.get().skill(AmemaruMod.id("wizard/" + name));
        if (skill == null) {
            throw new GameTestAssertException("ウィザードの魔法がありません：" + name);
        }
        return skill;
    }

    private static PlayerData wizard(FakePlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータがありません"));
        JobService.setJobForced(player, data, SkillRegistry.get().job(AmemaruMod.id("wizard")));
        LevelService.setLevel(player, data, 30);
        Item staff = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("apprentice_staff"));
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(staff));
        LevelService.recompute(player, data);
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
        String full = "amwz_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-wizard-magic:" + name).getBytes(StandardCharsets.UTF_8));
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
