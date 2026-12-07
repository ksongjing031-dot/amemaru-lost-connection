package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.finale.NullBody;
import jp.amemaru.lostconnection.enemy.raid.RaidEnemy;
import jp.amemaru.lostconnection.enemy.raid.WhiteStandard;
import jp.amemaru.lostconnection.raid.RaidDef;
import jp.amemaru.lostconnection.raid.RaidDefs;
import jp.amemaru.lostconnection.raid.TownRaidEvent;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.finale.FinaleData;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import jp.amemaru.lostconnection.tower.finale.FinaleSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
 * 最終決戦の段階2「白の侵攻」と、コネリアの防衛・支援（12月7日。Phase 8 その19の2）：定義（NULL・白の軍勢・「大結晶の防衛」・
 * 補給のブロック・場面・曲）、NULL（段階2の下限・零化の障壁・つながり・零の輪・全断絶）、決戦の流れ（段階2 → 問いかけ。段階2で
 * NULL を削った量・物語の印・前線の補給箱）、支援隊の補給（補給結晶へ入れる・前線の補給箱から受け取る）、「大結晶の防衛」
 * （白の侵攻の波・教会の祈り・零化の波が大結晶と決戦のコネクション量を削る・破られると大結晶が砕ける）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FinaleInvasionGameTests {
    private static final String EMPTY = "empty3x3x3";

    private FinaleInvasionGameTests() {
    }

    /**
     * 定義：NULL（20階）と白の軍勢（襲撃の敵）・「大結晶の防衛」（最終決戦だけ。進行日の襲撃には選ばれない。白の侵攻の波・零化の波・
     * 祈り・補給結晶）・20階の段階2の数と前線の補給箱・場面（NULL は です・ます、「！」なし。問いかけの言葉はまだ出さない）・曲・ブロック。
     */
    @GameTest(template = EMPTY, batch = "finale_inv_layout")
    public static void invasionDefinitions(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef body = EnemyDefs.get(AmemaruMod.id("null_body"));
        check(helper, body != null && body.floor() == 20 && body.skills().keySet().containsAll(NullBody.SKILLS), "NULL の定義か、技がそろっていません");
        for (String id : List.of("white_raider", "white_standard")) {
            ResourceLocation rid = AmemaruMod.id(id);
            check(helper, EnemyDefs.get(rid) != null, id + " の定義がありません");
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rid);
            Entity e = type == null ? null : type.create(level);
            check(helper, e instanceof RaidEnemy, id + " が、襲撃の敵（RaidEnemy）ではありません");
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(id + "_spawn_egg")), id + " のスポーンエッグがありません");
            if (e != null) {
                check(helper, "white_host".equals(((RaidEnemy) e).assetName()), id + " が、19階の白の軍勢の形を借りていません");
                if (e instanceof WhiteStandard standard) {
                    check(helper, Boolean.TRUE.equals(standard.boneToggles().get("banner")), "白の軍勢の大旗手に、白い旗がありません");
                }
                e.discard();
            }
        }
        RaidDef defense = RaidDefs.finale();
        check(helper, defense != null && defense.finale() != null && defense.day() == 20, "最終決戦の「大結晶の防衛」の定義がありません");
        check(helper, RaidDefs.forDay(20) != defense && RaidDefs.forDay(20).finale() == null, "20日目の進行日の襲撃に、「大結晶の防衛」が選ばれます");
        RaidDef.Finale fin = defense.finale();
        check(helper, !fin.invasionWaves().isEmpty() && fin.invasionInterval() > 0, "白の侵攻の波がありません");
        boolean leader = false;
        for (RaidDef.Wave w : fin.invasionWaves()) {
            leader |= AmemaruMod.id("white_standard").equals(w.leader());
            check(helper, w.outside().stream().anyMatch(s -> AmemaruMod.id("white_raider").equals(s.enemy())), "白の侵攻の波に、白の軍勢の兵がいません");
        }
        check(helper, leader, "白の侵攻の波に、白の軍勢の大旗手がいません");
        check(helper, fin.zeroCrystal() > 0 && fin.zeroErosion() > 0 && fin.prayerFull() > 0 && fin.prayerGuard() > 0.0 && fin.prayerGuard() < 1.0,
                "零化の波と祈りの数がおかしい");
        check(helper, fin.inPrayer(-90.5, 3.0, 0.5) && !fin.inPrayer(0.5, 1.0, 0.5), "祈る所が、教会の礼拝堂になっていません");
        check(helper, Math.abs(fin.prayer(2) - 0.5) < 1.0E-9 && fin.prayer(9) == 1.0 && fin.prayer(0) == 0.0, "祈りの強さの数え方がおかしい");
        for (String moment : RaidDef.FINALE_MOMENTS) {
            check(helper, !defense.lines(moment).isEmpty(), "「大結晶の防衛」の台詞「" + moment + "」がありません");
        }
        FloorFeatures.Finale f = FinaleService.def();
        check(helper, f != null && f.invasionSeconds() == 600 && Math.abs(f.invasionFloor() - 0.2) < 1.0E-9 && f.supplyBoxes().size() == 8,
                "20階の段階2の数（10分・下限20%）か、前線の補給箱の所（8つ）がおかしい");
        int inHall = 0;
        for (BlockPos b : f.supplyBoxes()) {
            if (f.inHall(Vec3.atBottomCenterOf(b))) {
                inHall++;
            } else {
                check(helper, f.ringAt(Vec3.atBottomCenterOf(b)) != null, "前線の補給箱が、コアの間にも環の足場にもありません " + b);
            }
        }
        check(helper, inHall == 4, "コアの間の前線の補給箱が4つではありません");
        // 場面：NULL の言葉は です・ます、「！」なし。問いかけの言葉と NULL との対話は、まだ出さない
        StoryEventDef scene = StoryEventManager.get(FinaleService.INVASION_EVENT);
        check(helper, scene != null, "段階2の場面がありません");
        StringBuilder all = new StringBuilder();
        for (StoryEventDef.Step step : scene.steps()) {
            all.append(step.json());
            if (step.json().has("speaker") && "NULL".equals(step.json().get("speaker").getAsString())) {
                String text = step.json().get("text").getAsString();
                check(helper, !text.contains("！") && !text.contains("!"), "NULL の言葉に「！」があります：" + text);
                // NULL が何を守ろうとしているかは、段階4の NULL との対話まで言わない
                check(helper, !text.contains("守"), "段階2の NULL の言葉に、まだ出さない「守る」があります：" + text);
            }
        }
        for (String ng : List.of("傷つくと知っていながら", "消せません", "痛みを消せば", "見届けましょう", "おかえり", "ただいま", "またね")) {
            check(helper, !all.toString().contains(ng), "段階2の場面に、まだ出さない言葉「" + ng + "」があります");
        }
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.null_body")), "NULL の曲がありません");
        try (java.io.InputStream in = AmemaruMod.class.getResourceAsStream("/assets/amemaru/sounds/music/boss_null_body.ogg")) {
            check(helper, in != null && in.read() >= 0, "NULL の曲の Ogg が Mod に入っていません");
        } catch (java.io.IOException e) {
            throw new GameTestAssertException("NULL の曲の Ogg が読めません：" + e.getMessage());
        }
        check(helper, ModBlocks.SUPPLY_CRYSTAL.get() != null && ModBlocks.FRONT_SUPPLY_BOX.get() != null, "補給のブロックがありません");
        check(helper, FinaleSupport.isSupply(new ItemStack(Items.BREAD)) && !FinaleSupport.isSupply(new ItemStack(Items.STONE)),
                "前線へ送れる品の見分けがおかしい");
        helper.succeed();
    }

    /**
     * NULL：段階2の下限（共有HPの20%）より下には削れない。零化の障壁の間は何も通らない。つながり（絆か、まわりに切られていない仲間）・
     * 零の輪（ふたりで受ければ「届かぬ手」にならない）・全断絶（コアの間の人のつながりが切れる）。
     */
    @GameTest(template = EMPTY, batch = "finale_body", timeoutTicks = 200)
    public static void nullBodyRules(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Vec3 at = Vec3.atBottomCenterOf(base);
        NullBody b = ModEntities.NULL_BODY.get().create(level);
        check(helper, b != null, "NULL を作れません");
        b.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        b.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null, null);
        b.setNoAi(true);
        level.addFreshEntity(b);
        b.setHpMultiplier(1.0);
        FakePlayer a = fake(level, "nb_a", at.add(2, 0, 0));
        FakePlayer c = fake(level, "nb_c", at.add(4, 0, 0));
        FakePlayer far = fake(level, "nb_far", at.add(30, 0, 0));
        b.testTargets(List.of(a, c, far));
        double max = b.getEnemyMaxHp();
        // 下限
        b.setEnemyHp(max * 0.25);
        b.applyCustomDamage(max * 0.2);
        check(helper, Math.abs(b.getEnemyHp() - max * FinaleService.bodyFloor(level.getServer())) < 1.0,
                "NULL が、段階2の下限より下まで削れました（" + b.getEnemyHp() / max + "）");
        b.setEnemyHp(max * 0.8);
        // つながり
        check(helper, NullBody.connected(a, List.of(a, c, far), 4.0) && !NullBody.connected(far, List.of(a, c, far), 4.0),
                "零化の波の「つながっている」の見分けがおかしい");
        far.addEffect(new MobEffectInstance(ModEffects.PAIR_BOND.get(), 200, 0));
        check(helper, NullBody.connected(far, List.of(far), 4.0), "2人組の絆があるのに、つながっていないことになります");
        far.removeEffect(ModEffects.PAIR_BOND.get());
        // 零の輪：ふたりで受けると「届かぬ手」にならない・ひとりだと「届かぬ手」
        EnemyDef.Skill rings = EnemyDefs.get(AmemaruMod.id("null_body")).skill("rings", 1.4, 2.0, 14.0, 2.8);
        int two = b.landRing(level, at.add(3, 0, 0), List.of(a, c, far), rings, 2);
        check(helper, two == 2 && !a.hasEffect(ModEffects.LOST_UNREACHED.get()), "ふたりで受けた零の輪で「届かぬ手」になりました（" + two + "）");
        int one = b.landRing(level, far.position(), List.of(a, c, far), rings, 2);
        check(helper, one == 1 && far.hasEffect(ModEffects.LOST_UNREACHED.get()), "ひとりで受けた零の輪で「届かぬ手」になりません");
        // 零化の障壁：何も通らない
        check(helper, b.forceSkill("barrier") && b.barrier() && b.damageTakenMultiplier(null) == 0.0, "零化の障壁が張られません");
        double hp = b.getEnemyHp();
        b.applyCustomDamage(max * 0.1);
        check(helper, b.getEnemyHp() == hp, "零化の障壁の間に、NULL が削れました");
        // 全断絶：戦っている人のつながりが切れる（出どころは決戦）
        check(helper, b.forceSkill("all_sever"), "全断絶を始めません");
        // 全断絶の溜めは3秒（60 tick）。溜めのあとの休み（20 tick）が明けて次の技を選ぶ前に確かめる
        helper.runAfterDelay(70, () -> {
            CutService.Cut cut = CutService.cutOf(a.getUUID());
            check(helper, cut != null && FinaleService.CUT_SOURCE.equals(cut.source()), "全断絶で、つながりが切れません");
            for (ServerPlayer p : List.of(a, c, far)) {
                CutService.uncut(p);
                p.removeEffect(ModEffects.LOST_UNREACHED.get());
            }
            b.discard();
            helper.succeed();
        });
    }

    /**
     * 決戦の流れ：段階2「白の侵攻」（NULL の体を削った量は共有HPから減る。段階2の下限まで）→ 共有HPが下限まで減ると、段階3
     * 「問いかけ」へ（戦いが止まる）。四つの環の始まりに前線の補給箱が置かれ、やめると片づく。物語の印。
     */
    @GameTest(template = EMPTY, batch = "finale_inv_flow", timeoutTicks = 400)
    public static void invasionFlow(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel tower = FloorDefs.towerLevel(server);
        check(helper, tower != null && FinaleService.def() != null, "塔のディメンションか、20階の決戦の定義がありません");
        FinaleService.stop(server);
        FinaleData data = FinaleService.data(server);
        check(helper, FinaleService.invasion(server) && data.stage() == FinaleService.Stage.INVASION, "段階2「白の侵攻」を始められません");
        check(helper, StoryState.get(server).has(FinaleService.INVASION_DONE) && StoryState.get(server).has(FinaleService.RINGS_DONE),
                "段階2の物語の印が立ちません");
        List<BlockPos> boxes = FinaleSupport.boxPositions();
        check(helper, boxes.size() == 8 && tower.getBlockState(boxes.get(0)).is(ModBlocks.FRONT_SUPPLY_BOX.get()), "前線の補給箱が置かれていません");
        double before = data.poolRatio();
        FinaleService.reportBodyDamage(tower, data.poolTotal() * 0.05);
        check(helper, Math.abs(data.poolRatio() - (before - 0.05)) < 1.0E-6 && data.bodyDealt() > 0.0, "NULL を削っても、共有HPが減りません");
        FinaleService.reportBodyDamage(tower, data.poolTotal() * 5.0);
        check(helper, Math.abs(data.poolRatio() - FinaleService.bodyFloor(server)) < 1.0E-6, "段階2で、共有HPが下限より下まで減りました");
        helper.runAfterDelay(20, () -> {
            check(helper, data.stage() == FinaleService.Stage.QUESTION, "共有HPが下限まで減っても、段階3「問いかけ」になりません：" + data.stage());
            FinaleService.stop(server);
            check(helper, data.stage() == FinaleService.Stage.IDLE && !StoryState.get(server).has(FinaleService.INVASION_DONE)
                    && !tower.getBlockState(boxes.get(0)).is(ModBlocks.FRONT_SUPPLY_BOX.get()), "やめても、はじめからにならないか、補給箱が残ります");
            helper.succeed();
        });
    }

    /** 支援隊の補給：料理や回復薬を補給結晶へ入れると前線の補給になり、前線の補給箱からひとつずつ受け取れる（10秒に1つ）。 */
    @GameTest(template = EMPTY, batch = "finale_supply", timeoutTicks = 200)
    public static void supplyLoop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        FinaleService.stop(server);
        FakePlayer cook = fake(level, "sup_cook", Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        FakePlayer front = fake(level, "sup_front", Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        ItemStack bread = new ItemStack(Items.BREAD, 5);
        check(helper, FinaleSupport.deposit(cook, bread) == 0 && bread.getCount() == 5, "決戦の前に、補給を送れました");
        FinaleService.testRings(server, 1, 1000.0);
        FinaleData data = FinaleService.data(server);
        check(helper, FinaleSupport.deposit(cook, new ItemStack(Items.STONE, 3)) == 0, "石を前線へ送れました");
        check(helper, FinaleSupport.deposit(cook, bread) == 5 && bread.isEmpty() && data.supplyCount() == 5 && data.supplied(cook.getUUID()) == 5,
                "パンを前線へ送れません");
        FinaleSupport.resetCooldowns();
        ItemStack got = FinaleSupport.take(front);
        check(helper, got.is(Items.BREAD) && got.getCount() == 1 && data.supplyCount() == 4, "前線の補給箱から受け取れません");
        check(helper, FinaleSupport.take(front).isEmpty() && data.supplyCount() == 4, "10秒たたないうちに、もう一度受け取れました");
        FinaleSupport.resetCooldowns();
        check(helper, FinaleSupport.take(front).is(Items.BREAD) && data.supplyCount() == 3, "間をおいても、受け取れません");
        FinaleService.stop(server);
        check(helper, data.supplyCount() == 0, "決戦をやめても、前線の補給が残ります");
        helper.succeed();
    }

    /**
     * 1つの環は18人まで（0-A 17章。あふれた人は控えとしてコアの間で待つ）。決戦の全断絶をふたりで結び直すと、ふたりに2人組の絆
     * （30秒）がつき、結び直しが数えられる。決戦でない断ち切りの結び直しでは、絆はつかない。
     */
    @GameTest(template = EMPTY, batch = "finale_team", timeoutTicks = 200)
    public static void reservesAndRebinds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        FinaleService.stop(server);
        FinaleService.testRings(server, 1, 1000.0);
        FinaleData data = FinaleService.data(server);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        for (int i = 0; i < FinaleService.RING_CAP; i++) {
            check(helper, FinaleService.setTeam(fake(level, "cap_" + i, at), 0), "隊を決められません");
        }
        FakePlayer late = fake(level, "cap_late", at);
        check(helper, FinaleService.join(late) && data.reserves().contains(late.getUUID()) && data.teamOf(late.getUUID()) < 0,
                "どの環もいっぱいなのに、途中で入った人が控えになりません");
        // 決戦の全断絶を、ふたりで結び直す
        FakePlayer a = fake(level, "tie_a", at);
        FakePlayer b = fake(level, "tie_b", at.add(1, 0, 0));
        int before = data.rebinds();
        check(helper, retie(level, a, b, FinaleService.CUT_SOURCE), "決戦の全断絶を、ふたりで結び直せません");
        check(helper, a.hasEffect(ModEffects.PAIR_BOND.get()) && b.hasEffect(ModEffects.PAIR_BOND.get()) && data.rebinds() == before + 1,
                "決戦の全断絶を結び直しても、2人組の絆がつかないか、結び直しが数えられません");
        a.removeEffect(ModEffects.PAIR_BOND.get());
        b.removeEffect(ModEffects.PAIR_BOND.get());
        // 決戦でない断ち切り
        check(helper, retie(level, a, b, "gametest"), "ほかの断ち切りを、ふたりで結び直せません");
        check(helper, !a.hasEffect(ModEffects.PAIR_BOND.get()) && data.rebinds() == before + 1, "決戦でない断ち切りの結び直しで、絆がつきました");
        a.setShiftKeyDown(false);
        b.setShiftKeyDown(false);
        FinaleService.stop(server);
        helper.succeed();
    }

    /** ふたりを全断絶にして、しゃがんで結び直す（結び直せたら true）。 */
    private static boolean retie(ServerLevel level, FakePlayer a, FakePlayer b, String source) {
        CutService.cutAny(List.of(a, b), 400, source);
        a.setShiftKeyDown(true);
        b.setShiftKeyDown(true);
        long now = level.getGameTime();
        boolean done = false;
        for (int t = 0; t < CutService.RETIE_TICKS + 5 && !done; t++) {
            done = CutService.tickRetie(a, List.of(a, b), now + t) | CutService.tickRetie(b, List.of(a, b), now + t);
        }
        return done && !CutService.isCut(a) && !CutService.isCut(b);
    }

    /**
     * 「大結晶の防衛」：最終決戦が始め、白の侵攻の波が来る。教会でしゃがむ人が祈り、大結晶が少しずつ戻る。零化の波は大結晶と決戦の
     * コネクション量を削り、祈りが和らげる。大結晶が0になると破られ、大結晶が砕ける（本隊の加護が弱まる）。破られても輝きは下がらない。
     */
    @GameTest(template = EMPTY, batch = "finale_defense", timeoutTicks = 400)
    public static void defenseRaid(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        RaidDef defense = RaidDefs.finale();
        check(helper, defense != null, "「大結晶の防衛」の定義がありません");
        if (TownRaidEvent.running(server)) {
            TownRaidEvent.cancel(server);
        }
        FinaleService.stop(server);
        boolean dimBefore = jp.amemaru.lostconnection.connection.ConnectionService.dimmed(server);
        // 空の街（テストの場所の200上）。白の軍勢は、区画が読み込まれていなければ出ない（ここでは数だけを見る）
        BlockPos test = helper.absolutePos(BlockPos.ZERO);
        int y = Mth.clamp(test.getY() + 200, level.getMinBuildHeight() + 16, level.getMaxBuildHeight() - 40);
        BlockPos origin = new BlockPos(test.getX(), y, test.getZ() + 143);
        TownRaidEvent.setOriginForTest(origin);
        FakePlayer priest = fake(level, "def_pray", Vec3.atBottomCenterOf(origin.offset(-90, 3, 0)));
        TownRaidEvent.addTestPlayer(priest);
        FinaleService.testInvasion(server, 10000.0, 0.6);
        FinaleData data = FinaleService.data(server);
        check(helper, FinaleService.startDefense(server) && FinaleService.defenseRunning() && TownRaidEvent.fighting(),
                "「大結晶の防衛」が始まりません");
        check(helper, TownRaidEvent.startInvasion(server) && TownRaidEvent.invasion() && !TownRaidEvent.startInvasion(server),
                "白の侵攻を始められないか、二度始まります");
        TownRaidEvent.testStep(server);
        check(helper, TownRaidEvent.invasionWaves() == 1, "白の侵攻の1つ目の波が来ません");
        // 教会の祈り
        priest.setPose(Pose.CROUCHING);
        priest.setShiftKeyDown(true);
        check(helper, TownRaidEvent.setCrystal(server, 0.5), "大結晶の耐久を変えられません");
        TownRaidEvent.testStep(server);
        check(helper, TownRaidEvent.praying() == 1 && TownRaidEvent.crystalRatio() > 0.5, "教会でしゃがんでも、祈りに数えられないか、大結晶が戻りません（祈り "
                + TownRaidEvent.praying() + "・大結晶 " + TownRaidEvent.crystalRatio() + "）");
        // 零化の波：祈り1人（4人で満ちる）で、決まりの量から 0.75 × 1/4 だけ和らぐ
        double crystalBefore = TownRaidEvent.crystalRatio() * TownRaidEvent.crystalMax();
        FinaleService.zeroWave(server);
        double guard = defense.finale().prayerGuard() * defense.finale().prayer(1);
        double hit = crystalBefore - TownRaidEvent.crystalRatio() * TownRaidEvent.crystalMax();
        check(helper, Math.abs(hit - defense.finale().zeroCrystal() * (1.0 - guard)) < 1.0, "零化の波が、大結晶を祈りのぶん和らげて削りません（" + hit + "）");
        check(helper, Math.abs(data.erosion() - defense.finale().zeroErosion() * (1.0 - guard)) < 1.0E-6 && data.zeroWaves() == 1,
                "零化の波が、決戦のコネクション量を削りません（" + data.erosion() + "）");
        // 破られる：大結晶が砕ける（本隊の加護が弱まる）。輝きは下がらない
        check(helper, TownRaidEvent.setCrystal(server, 0.0) && !TownRaidEvent.running(server), "大結晶が0になっても、防衛が終わりません");
        check(helper, data.crystalBroken() && data.defenseDone(), "破られても、大結晶が砕けません");
        check(helper, jp.amemaru.lostconnection.connection.ConnectionService.dimmed(server) == dimBefore,
                "最終決戦の「大結晶の防衛」が破られて、輝きが一段下がりました");
        // 砕けたあとの零化の波は、決戦のコネクション量を1.5倍削る
        double erosion = data.erosion();
        FinaleService.zeroWave(server);
        check(helper, Math.abs(data.erosion() - erosion - defense.finale().zeroErosion() * 1.5) < 1.0E-6, "大結晶が砕けたあとの零化の波が、1.5倍になりません");
        cleanUp(server);
        helper.succeed();
    }

    /** 組が終わったら（テストが失敗しても）、襲撃と決戦を戻す。 */
    @AfterBatch(batch = "finale_defense")
    public static void defenseCleanup(ServerLevel level) {
        cleanUp(level.getServer());
    }

    private static void cleanUp(MinecraftServer server) {
        if (TownRaidEvent.running(server)) {
            TownRaidEvent.cancel(server);
        }
        TownRaidEvent.setOriginForTest(null);
        TownRaidEvent.clearTestPlayers();
        RaidDef defense = RaidDefs.finale();
        if (defense != null) {
            StoryState story = StoryState.get(server);
            for (ResourceLocation flag : new ResourceLocation[]{defense.flags().done(), defense.flags().held(), defense.flags().failed()}) {
                if (flag != null) {
                    story.remove(flag);
                }
            }
        }
        FinaleService.stop(server);
    }

    private static FakePlayer fake(ServerLevel level, String name, Vec3 at) {
        String full = "amf_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f20b:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
