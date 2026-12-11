package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.CombatService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.enemy.finale.NullBody;
import jp.amemaru.lostconnection.enemy.finale.ZeroRot;
import jp.amemaru.lostconnection.job.HealService;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.story.HintText;
import jp.amemaru.lostconnection.story.SceneGuard;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 12月10日のご指示【補完】：
 * <ul>
 *   <li>「ムービー中に攻撃される」：演出を見ている人は打たれず、狙われず、自分からも打たない（{@link SceneGuard}）</li>
 *   <li>「アクセサリー、防具をしっかりと積んだ時に敵の攻撃がほとんど効かない。NULLやボスには防御貫通の攻撃などをつけてしっかりと
 *       HPが削れるようにする」：ボスと NULL の技の、守りを通る分と、最大HPの下限（{@link CombatService#enemyHit}）</li>
 *   <li>「NULLは今までとは違うハラハラするような戦いにする」：零化の重なり（{@link ZeroRot}）と、零の刻（金の結び目）</li>
 *   <li>「戦闘中のUIが邪魔くさい」：同じボスの知らせは、2回のあとは技の名前だけ（{@link HintText}）</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FightTuneGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;

    private FightTuneGameTests() {
    }

    /**
     * 演出を見ている人：魔物の攻撃・ふつうのダメージは止まる（奈落・{@code /kill} は別）。見ている人からの攻撃も止まる。このModの
     * 敵の技は当たらず、NULL の技の相手から外れる（HPの帯は見える）。見終えると、もとどおり。ボスの名前が出る間は、ボスが技を待つ。
     */
    @GameTest(template = EMPTY, batch = "fight_tune_scene")
    public static void fightSceneGuard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        FakePlayer watcher = fake(level, "fs_watch", at);
        FakePlayer other = fake(level, "fs_other", at.add(3.0, 0.0, 0.0));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        AmemaruMob wolf = helper.spawnWithNoFreeWill(ModEntities.KAKEKIBA_WOLF.get(), new BlockPos(1, 1, 1));
        NullBody body = spawnNull(level, helper.absolutePos(new BlockPos(1, 2, 1)));
        try {
            check(StoryEventManager.get(FinaleService.INVASION_EVENT) != null, "確かめに使う演出（降臨の場面）がありません");
            check(!SceneGuard.watching(watcher) && !canceled(watcher, watcher.damageSources().mobAttack(zombie)),
                    "演出を見ていないのに、攻撃が止まりました");
            check(StoryEventManager.play(watcher, FinaleService.INVASION_EVENT, true) && SceneGuard.watching(watcher),
                    "演出を流しても、見ている人になりません");
            check(canceled(watcher, watcher.damageSources().mobAttack(zombie)) && canceled(watcher, watcher.damageSources().generic()),
                    "演出を見ている人が、打たれます");
            check(!canceled(watcher, watcher.damageSources().fellOutOfWorld()), "演出を見ている人でも、奈落には落ちるはずです");
            LivingAttackEvent outgoing = new LivingAttackEvent(zombie, zombie.damageSources().playerAttack(watcher), 4.0F);
            SceneGuard.onAttack(outgoing);
            check(outgoing.isCanceled(), "演出を見ている人が、魔物を打てます");
            check(!EnemyCombat.strike(wolf, watcher, 1.0, null), "演出を見ている人に、このModの敵の技が当たります");
            body.testTargets(List.of(watcher, other));
            check(body.targets(level).size() == 1 && body.targets(level).get(0) == other, "NULL が、演出を見ている人を技の相手にしています");
            check(!canceled(other, other.damageSources().mobAttack(zombie)), "演出を見ていない人まで、守られています");
        } finally {
            if (StoryEventManager.isPlaying(watcher)) {
                StoryEventManager.onSceneDone(watcher, StoryEventManager.sceneOf(watcher));
            }
        }
        check(!SceneGuard.watching(watcher) && !canceled(watcher, watcher.damageSources().mobAttack(zombie))
                && body.targets(level).size() == 2, "演出を見終えても、もとどおりになりません");
        check(BossRoom.INTRO_GRACE_TICKS >= 40 && BossRoom.INTRO_GRACE_TICKS <= 80,
                "ボスの名前が出る間（3.5秒）に合う、技を待つ間になっていません：" + BossRoom.INTRO_GRACE_TICKS);
        body.discard();
        wolf.discard();
        helper.succeed();
    }

    /**
     * 守りを通る技：防御の通り抜け・防具と装飾品の倍率・最大HPの下限（防御の厚い人ほど下限が効き、薄い人はもとのまま）。ボスは
     * 防御の 25% を通り、倍率 1 あたり最大HPの 5%（レベルがボスより 10 を超えて高いと弱まり、30 でなくなる）。NULL は 50% と 7%
     * （レベルで弱まらない）。最大HPの割合で打つ一撃（零の刻）は、受ける人の HP の割合のとおりに減る。
     */
    @GameTest(template = EMPTY, batch = "fight_tune_pierce")
    public static void fightPierceFloor(GameTestHelper helper) {
        // 防御300の人に、攻撃520の技（倍率1）：通り抜けなし 130・半分通り抜け 208。防具と装飾品で 0.8 倍でも、7%の下限は 490
        check(near(CombatService.enemyHit(520, 300, 0.0, 1.0, 7000, 0.0), 130.0), "防御の軽減がおかしい");
        check(near(CombatService.enemyHit(520, 300, 0.5, 1.0, 7000, 0.0), 208.0), "防御の通り抜けがおかしい");
        check(near(CombatService.enemyHit(520, 300, 0.5, 0.8, 7000, 0.07), 490.0), "最大HPの下限が効いていません");
        // 防御の薄い人（ウィザード）は、下限より多く受ける（下限で増えも減りもしない）
        check(near(CombatService.enemyHit(2000, 80, 0.5, 1.0, 2345, 0.07), 2000.0 * 100.0 / 140.0), "防御の薄い人の受け方が変わりました");
        check(near(AmemaruBoss.floorFade(-20), 1.0) && near(AmemaruBoss.floorFade(10), 1.0) && near(AmemaruBoss.floorFade(20), 0.5)
                && near(AmemaruBoss.floorFade(30), 0.0), "レベルの差による下限の弱まりがおかしい");
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("null_body"));
        check(def != null && near(def.behavior("pierce", 0.0), 0.5) && near(def.behavior("hp_floor", 0.0), 0.07)
                && near(def.behavior("floor_fade", 1.0), 0.0), "NULL の守りを通る数が、定義にありません");
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Vec3 at = Vec3.atBottomCenterOf(base);
        FakePlayer low = fake(level, "fp_low", at);
        FakePlayer high = fake(level, "fp_high", at.add(2.0, 0.0, 0.0));
        PlayerData lowData = data(low);
        LevelService.setLevel(low, lowData, 10);
        LevelService.recompute(low, lowData);
        PlayerData highData = data(high);
        LevelService.setLevel(high, highData, 100);
        LevelService.recompute(high, highData);
        NullBody body = spawnNull(level, base);
        AmemaruBoss boss = ModEntities.HANAMORI.get().create(level);
        check(boss != null, "ボスを作れません");
        boss.moveTo(at.x + 4.0, at.y, at.z, 0.0F, 0.0F);
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null, null);
        boss.setNoAi(true);
        level.addFreshEntity(boss);
        try {
            check(near(body.strikePierce(), 0.5) && near(body.strikeFloor(high), 0.07 * body.attackMultiplier()),
                    "NULL の技が、守りを通りません（レベル100でも下限は弱まらない）");
            int bossLevel = boss.def() == null ? 1 : boss.def().level();
            check(near(boss.strikePierce(), AmemaruBoss.BOSS_PIERCE)
                            && near(boss.strikeFloor(low), AmemaruBoss.BOSS_FLOOR * AmemaruBoss.floorFade(10 - bossLevel) * boss.attackMultiplier())
                            && near(boss.strikeFloor(high), AmemaruBoss.BOSS_FLOOR * AmemaruBoss.floorFade(100 - bossLevel) * boss.attackMultiplier()),
                    "ボスの技の、守りを通る分と下限がおかしい");
            check(boss.strikeFloor(high) < boss.strikeFloor(low) + EPSILON, "ずっと高いレベルの人にも、前の階のボスの下限が同じだけ効いています");
            // 零化：重なるほど NULL の技が重く、回復が届きにくい（5まで）
            check(near(body.strikeMultiplier(low), 1.0), "零化がないのに、NULL の技が重くなっています");
            check(ZeroRot.add(low, 1) == 1 && ZeroRot.add(low, 9) == ZeroRot.MAX && low.hasEffect(ModEffects.ZERO_ROT.get()),
                    "零化が重なりません（5まで）");
            check(near(body.strikeMultiplier(low), 1.0 + ZeroRot.TAKEN_PER * ZeroRot.MAX)
                    && near(ZeroRot.healMultiplier(low), 1.0 - ZeroRot.HEAL_PER * ZeroRot.MAX), "零化の重なりの効き目がおかしい");
            check(lowData.isStatsReady() && lowData.getStats().maxHp() > 120.0, "確かめに使う人のHPが足りません");
            lowData.setHp(1.0);
            double healed = HealService.heal(low, lowData, 100.0);
            check(near(healed, 100.0 * ZeroRot.healMultiplier(low)), "零化が重なっていても、回復が減りません：" + healed);
            check(ZeroRot.clear(low) && ZeroRot.stacks(low) == 0, "零化がほどけません");
        } finally {
            body.discard();
            boss.discard();
        }
        // 最大HPの割合で打つ一撃（零の刻）：防御・防具では減らず、外れない（受ける人の最大HPの60%）
        FakePlayer wizard = fake(level, "fp_wizard", at.add(0.0, 0.0, 2.0));
        PlayerData w = data(wizard);
        LevelService.setLevel(wizard, w, 10);
        JobService.setJobForced(wizard, w, job("wizard"));
        wizard.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.APPRENTICE_STAFF.get()));
        LevelService.recompute(wizard, w);
        w.setHp(w.getStats().maxHp());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        EnemyCombat.pendForTest(wizard, 0.0, 1.0, 0.6);
        LivingDamageEvent event = new LivingDamageEvent(wizard, wizard.damageSources().mobAttack(zombie), 1.0F);
        CombatService.onLivingDamage(event);
        double taken = event.getAmount() / wizard.getMaxHealth() * w.getStats().maxHp();
        // 覚醒の「受けるダメージ」（構え・障壁と同じく、このあとに効く守り）があれば、その分は減る
        double awaken = 1.0 - Math.min(95.0, jp.amemaru.lostconnection.job.AwakeningService.value(w, "taken")) / 100.0;
        double expected = w.getStats().maxHp() * 0.6 * awaken;
        check(Math.abs(taken - expected) < w.getStats().maxHp() * 0.01,
                "最大HPの60%を打つ一撃が、そのとおりに当たりません：" + taken + " / " + expected);
        helper.succeed();
    }

    /**
     * 零の刻：人数＋1（3つから）の金の結び目が結ばれ、ほどけるのは数え終える前（最後にひとつは残る）。ほどけた結び目の中は守られない。
     * 数え終えると、残った結び目の中の人は零化がほどけ、零の刻は次まで待つ。定義・ことば（NULL の声は、です・ます、「！」なし）も。
     */
    @GameTest(template = EMPTY, batch = "fight_tune_hour", timeoutTicks = 200)
    public static void fightZeroHour(GameTestHelper helper) {
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("null_body"));
        check(def != null && def.skills().containsKey("zero_hour") && NullBody.SKILLS.contains("zero_hour"), "NULL の定義に、零の刻がありません");
        EnemyDef.Skill hourSkill = def.skill("zero_hour", 0.0, 9.0, 42.0, 3.5);
        check(hourSkill.param("hit", 0.0) >= 0.4 && hourSkill.param("hit", 0.0) <= 0.8 && hourSkill.param("stacks", 0.0) >= 1.0,
                "零の刻の強さ（最大HPの割合・零化の重なり）が、ふさわしい数ではありません");
        JsonObject lang = readJson("/assets/" + AmemaruMod.MOD_ID + "/lang/ja_jp.json");
        for (String key : List.of("cast.amemaru.null_body.zero_hour", "boss.amemaru.null_body.zero_hour", "boss.amemaru.null_body.zero_hour_safe",
                "boss.amemaru.null_body.zero_hour_hit", "boss.amemaru.null_body.zero_rot", "status.amemaru.null_body.zero_hour",
                "effect.amemaru.zero_rot", "finale.amemaru.null_body.zero_hour")) {
            check(lang.has(key), "ことばがありません：" + key);
        }
        String voice = lang.get("finale.amemaru.null_body.zero_hour").getAsString();
        check(!voice.contains("！") && !voice.contains("!") && voice.contains("です"), "NULL の声が、です・ます（「！」なし）ではありません：" + voice);
        check(readJson("/assets/" + AmemaruMod.MOD_ID + "/animations/entity/null_body.animation.json").getAsJsonObject("animations")
                .has("animation.null_body.skill_zero_hour"), "零の刻の動きがありません");
        check(exists("/assets/" + AmemaruMod.MOD_ID + "/textures/mob_effect/zero_rot.png"), "零化の印の絵がありません");
        // 人の数ごとの、ほどける前の結び目の数（2人：3つ。5人：6つ。9人：7つ〈多くても7つ〉）
        check(HintText.shorten("boss.amemaru.null_body.line", "断ちの白線 ― 線の外へ", 1).equals("断ちの白線 ― 線の外へ")
                && HintText.shorten("boss.amemaru.null_body.line", "断ちの白線 ― 線の外へ", HintText.FULL_HINTS + 1).equals("断ちの白線")
                && HintText.shorten("message.amemaru.x", "a ― b", 9).equals("a ― b"), "ボスの知らせを短くする決まりがおかしい");

        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Vec3 at = Vec3.atBottomCenterOf(base);
        NullBody body = spawnNull(level, base);
        FakePlayer keeper = fake(level, "fh_keeper", at.add(2.0, 0.0, 0.0));
        FakePlayer stray = fake(level, "fh_stray", at.add(0.0, 0.0, 2.0));
        body.testTargets(List.of(keeper, stray));
        body.setEnemyHp(body.getEnemyMaxHp() * 0.45);
        try {
            check(body.tier() == 2, "後半になっていません");
            check(body.forceSkill("zero_hour") && body.hourActive() && "zero_hour".equals(body.status()), "零の刻が始まりません");
            List<NullBody.Knot> knots = body.knots();
            check(knots.size() == 3, "2人のときの結び目が3つではありません：" + knots.size());
            long last = knots.stream().filter(k -> k.untie() == Integer.MAX_VALUE).count();
            check(last == 1 && knots.stream().allMatch(k -> k.untie() == Integer.MAX_VALUE || k.untie() > 0 && k.untie() < body.hourLength()),
                    "最後に残る結び目がひとつではないか、ほどける時が数え終える前ではありません");
            double reach = hourSkill.range() + 0.3;
            Vec3 center = body.floorPos();
            for (NullBody.Knot k : knots) {
                check(Math.hypot(k.at().x - center.x, k.at().z - center.z) > 7.0 && body.inKnot(k.at(), reach), "結び目の所がおかしい");
            }
            check(!body.inKnot(center, reach), "NULL の足もとが、結び目の中になっています");
            NullBody.Knot first = knots.stream().filter(k -> k.untie() != Integer.MAX_VALUE).min((a, b) -> Integer.compare(a.untie(), b.untie()))
                    .orElseThrow();
            NullBody.Knot keep = knots.stream().filter(k -> k.untie() == Integer.MAX_VALUE).findFirst().orElseThrow();
            body.advanceHourForTest(level, first.untie());
            check(!body.inKnot(first.at(), reach) && body.inKnot(keep.at(), reach), "結び目がほどけても、中が守られたままです");
            // 残った結び目の中で受けきった人は、零化がほどける
            keeper.moveTo(keep.at().x, keep.at().y, keep.at().z, 0.0F, 0.0F);
            stray.moveTo(center.x, center.y, center.z, 0.0F, 0.0F);
            ZeroRot.add(keeper, 3);
            body.finishHourForTest(level);
            check(!body.hourActive() && ZeroRot.stacks(keeper) == 0 && body.cooldownLeft("zero_hour") > 0 && body.status().isEmpty(),
                    "零の刻を数え終えても、結び目の中の人の零化がほどけないか、次まで待ちません");
        } finally {
            body.discard();
        }
        helper.succeed();
    }

    /**
     * 12月10日（夜）：段階4「最終断絶」の間、NULL のHPの帯の下に、結び直しの数とすることが出る。共有HPを5%（段階4の下限）まで削ると、
     * 「NULL は、もう削れない」の文にかわる（前は、下限で攻撃が通らなくなっても、画面のどこにも出ていなかった）。
     */
    @GameTest(template = EMPTY, batch = "fight_tune_sever", timeoutTicks = 200)
    public static void fightSeverStatus(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        net.minecraft.server.MinecraftServer server = level.getServer();
        JsonObject lang = readJson("/assets/" + AmemaruMod.MOD_ID + "/lang/ja_jp.json");
        for (String key : List.of("status.amemaru.null_body.sever", "status.amemaru.null_body.sever_floor", "hud.amemaru.finale.sever")) {
            check(lang.has(key), "ことばがありません：" + key);
        }
        FinaleService.stop(server);
        FinaleService.testInvasion(server, 10000.0, 0.6);
        check(FinaleService.beginQuestion(server) && jp.amemaru.lostconnection.tower.finale.FinaleSeverance.begin(server),
                "段階4「最終断絶」を始められません");
        NullBody body = spawnNull(level, helper.absolutePos(new BlockPos(1, 2, 1)));
        helper.runAfterDelay(15, () -> {
            String status = body.status();
            check(status.startsWith("sever:") && status.endsWith("," + FinaleService.data(server).severThreshold()),
                    "段階4なのに、NULL の様子に結び直しの数が出ません：" + status);
            check(FinaleService.setPool(server, jp.amemaru.lostconnection.tower.finale.FinaleSeverance.FLOOR), "共有HPを下限にできません");
        });
        helper.runAfterDelay(35, () -> {
            try {
                check(body.status().startsWith("sever_floor:"), "下限まで削っても、「もう削れない」の文になりません：" + body.status());
            } finally {
                body.discard();
                FinaleService.stop(server);
            }
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 道具

    private static boolean canceled(ServerPlayer victim, net.minecraft.world.damagesource.DamageSource source) {
        LivingAttackEvent event = new LivingAttackEvent(victim, source, 4.0F);
        SceneGuard.onAttack(event);
        return event.isCanceled();
    }

    private static NullBody spawnNull(ServerLevel level, BlockPos base) {
        Vec3 at = Vec3.atBottomCenterOf(base);
        NullBody body = ModEntities.NULL_BODY.get().create(level);
        check(body != null, "NULL を作れません");
        body.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        body.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null, null);
        body.setNoAi(true);
        level.addFreshEntity(body);
        body.setHpMultiplier(1.0);
        return body;
    }

    private static FakePlayer fake(ServerLevel level, String name, Vec3 at) {
        String full = "amf_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-fight-tune:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        return player;
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static JobDef job(String name) {
        JobDef job = SkillRegistry.get().job(AmemaruMod.id(name));
        if (job == null) {
            throw new GameTestAssertException("職業が見つかりません：" + name);
        }
        return job;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1.0E-6;
    }

    private static JsonObject readJson(String path) {
        try (InputStream stream = FightTuneGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new GameTestAssertException(path + " が見つかりません");
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new GameTestAssertException(path + " を読めません：" + e.getMessage());
        }
    }

    private static boolean exists(String path) {
        try (InputStream stream = FightTuneGameTests.class.getResourceAsStream(path)) {
            return stream != null;
        } catch (IOException e) {
            return false;
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
