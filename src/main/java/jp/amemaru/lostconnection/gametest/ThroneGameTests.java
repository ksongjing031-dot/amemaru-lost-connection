package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.ForgottenQueen;
import jp.amemaru.lostconnection.enemy.throne.BuffEater;
import jp.amemaru.lostconnection.enemy.throne.ForgottenAttendant;
import jp.amemaru.lostconnection.enemy.throne.IceBud;
import jp.amemaru.lostconnection.enemy.throne.MemoryEater;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.GearSlot;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.job.HealService;
import jp.amemaru.lostconnection.job.SkillService;
import jp.amemaru.lostconnection.party.PartyManager;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.StatType;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.throne.MemoryLampService;
import jp.amemaru.lostconnection.tower.throne.ThroneService;
import jp.amemaru.lostconnection.tower.throne.WarmthService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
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
 * 11月30日（10階「忘却の玉座」）の自動テスト。
 *
 * <ul>
 *   <li>10階の形：記憶の灯（扉の灯2つ・三つの灯の広場の組3つ）・忘却の大門・温もりの灯の台6つ・玉座の前の記憶の灯4つ・玉座の座・
 *       通信の装置（女王を倒すまで動かない）・名のある魔物2体・封印は「記憶の灯＋名のある魔物」・レイドのボスの部屋（18人まで）</li>
 *   <li>記憶の灯の決まり：違うパーティの人と一緒なら2秒・同じパーティだけなら5秒・ひとりなら8秒（練習の人形は違うパーティに数える）</li>
 *   <li>氷像：動けず、スキルも使えない。温もりの灯を手に持った人がそばに立つと溶ける（灯は使い切る）。放っておくと砕ける（女王はダウン・
 *       侍従長は大きく受ける）。女王の氷槍で割れる。温もりの灯は、玉座の階の外では消える</li>
 *   <li>ロスト状態「忘却」：忘れたスキル枠だけが使えない。結び直し・ほどく技で思い出す。全忘却の間は、スキル枠の忘却は重ならない</li>
 *   <li>氷華のつぼみ：ひらききると弾け、まわりの眠っているつぼみが連なってひらく。記憶喰い：噛みつきで連携支援と障壁を食べ、
 *       倒されると弾けてまわりの強化を消す（結晶菓子は残る）。弱ると腹がふくらむ</li>
 *   <li>忘却の女王：技・段階（60%・25%）・冠（全忘却をしのぐと砕け、受けるダメージが増える。溶かした氷像ごとにさらに）・
 *       全忘却の決まり（灯の数は人数で増える・灯の輪の中の人が75%）</li>
 *   <li>22章：女王の書簡3通を届けた人だけが、女王を倒したときに「イゼルナの雫」を受け取る（1回だけ）。物語・記録・会話</li>
 *   <li>女王シリーズ（10階のレア。11月30日）：職業ごとに武器1と防具一式4・武器4%と防具3%・自分の職業の品だけを引く・
 *       武器の「記憶の絆」（違うパーティの味方の数）・霜衣のロスト耐性・一式の効果</li>
 * </ul>
 * <p>灯に立って扉と大門を開け、台から灯を取り、玉座の座に書簡を届け、通信の装置を触る道は、10階を本当に建てて
 * {@link FloorRealPlayGameTests} で確かめる。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ThroneGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;

    private ThroneGameTests() {
    }

    // ---------------------------------------------------------------- 10階の形

    @GameTest(template = EMPTY)
    public static void floor10Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(10);
        check(helper, def != null && def.bossRoom() != null, "10階の定義がありません");
        check(helper, def.chapter() == 2, "10階が第2章になっていません：" + def.chapter());
        check(helper, def.bossRoom().boss().equals(AmemaruMod.id("forgotten_queen")), "10階のボスが忘却の女王ではありません");
        check(helper, def.bossRoom().maxPlayers() == 18, "10階の玉座の間が、18人のレイドになっていません：" + def.bossRoom().maxPlayers());
        FloorFeatures fx = def.features();
        check(helper, fx.requires(FloorFeatures.SEAL_LAMPS) && fx.requires(FloorFeatures.SEAL_GUARDIANS),
                "10階の封印が「記憶の灯＋名のある魔物」ではありません");
        FloorFeatures.MemoryLamps lamps = fx.memoryLamps();
        check(helper, lamps != null, "10階に記憶の灯がありません");
        check(helper, Math.abs(lamps.hold().mixed() - 2.0) < EPSILON && Math.abs(lamps.hold().same() - 5.0) < EPSILON
                && Math.abs(lamps.hold().solo() - 8.0) < EPSILON, "記憶の灯のともる秒が 2・5・8 ではありません");
        check(helper, lamps.lamps().size() == 5, "記憶の灯が5つ（扉の灯2つ・広場の灯3つ）ではありません：" + lamps.lamps().size());
        check(helper, lamps.groups().size() == 1, "灯の組が1つ（忘却の大門）ではありません");
        FloorFeatures.LampGroup gate = lamps.groups().get(0);
        check(helper, gate.opens() != null && lamps.lampsOf(gate.id()).size() == 3 && gate.litSeconds() == 40 && gate.soloLitSeconds() >= 120,
                "忘却の大門の決まり（灯3つ・40秒・ひとりなら長く）が違います");
        check(helper, lamps.lamps().stream().filter(l -> l.group().isEmpty() && l.opens() != null).count() == 2,
                "扉の灯（参道の灯・白紙の灯）が2つではありません");
        check(helper, lamps.braziers().size() == 6 && lamps.braziers().stream().filter(b -> b.owner().equals("queen")).count() == 4,
                "温もりの灯の台が6つ（玉座の間に4つ・回廊に2つ）ではありません");
        check(helper, fx.bossMarks("lamps").size() == 4 && fx.bossMarks("braziers").size() == 4 && fx.bossMarks("adds").size() == 6
                && fx.bossMarks("throne").size() == 1 && fx.bossMarks("seat").size() == 1, "玉座の間の印（灯4・台4・侍従6・玉座・座）が足りません");
        check(helper, fx.relics().size() == 1, "通信の装置がありません");
        FloorFeatures.Relic relay = fx.relics().get(0);
        check(helper, relay.requires() != null && relay.requires().equals(AmemaruMod.id("ch2/queen_down"))
                && AmemaruMod.id("f10_null_signal").equals(relay.record()), "通信の装置が、女王のあとに NULLの通信記録を渡すようになっていません");
        check(helper, def.extras().guardians().size() == 2, "10階の名のある魔物が2体ではありません：" + def.extras().guardians().size());
        check(helper, def.features().route().active(), "10階に道中のできごとがありません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 記憶の灯の決まり

    /** 違うパーティの人と一緒なら速い（2秒）。同じパーティだけなら5秒、ひとりなら8秒。練習の人形は違うパーティに数える。 */
    @GameTest(template = EMPTY)
    public static void memoryLampModes(GameTestHelper helper) {
        FakePlayer a = fake(helper, "lamp_a");
        FakePlayer b = fake(helper, "lamp_b");
        FakePlayer c = fake(helper, "lamp_c");
        cleanupParties(helper, a, b, c);
        try {
            PartyService.invite(a, b);
            PartyService.accept(b, a.getUUID());
            check(helper, PartyService.sameParty(a, b) && !PartyService.sameParty(a, c), "パーティが作れません");
            check(helper, MemoryLampService.mode(List.of(), 0) == MemoryLampService.Mode.NONE, "だれもいないのに、灯が進みます");
            check(helper, MemoryLampService.mode(List.of(a), 0) == MemoryLampService.Mode.SOLO, "ひとりが「ひとり」になりません");
            check(helper, MemoryLampService.mode(List.of(a, b), 0) == MemoryLampService.Mode.SAME, "同じパーティの2人が「同じ組」になりません");
            check(helper, MemoryLampService.mode(List.of(a, c), 0) == MemoryLampService.Mode.MIXED, "違うパーティの2人が「違う組」になりません");
            check(helper, MemoryLampService.mode(List.of(a, b, c), 0) == MemoryLampService.Mode.MIXED,
                    "同じパーティの2人と違うパーティの1人が「違う組」になりません");
            check(helper, MemoryLampService.mode(List.of(a), 1) == MemoryLampService.Mode.MIXED, "練習の人形が、違うパーティの人に数えられません");
            FloorFeatures.LampHold hold = new FloorFeatures.LampHold(2.0, 5.0, 8.0);
            check(helper, MemoryLampService.holdSeconds(hold, MemoryLampService.Mode.MIXED) == 2.0
                    && MemoryLampService.holdSeconds(hold, MemoryLampService.Mode.SAME) == 5.0
                    && MemoryLampService.holdSeconds(hold, MemoryLampService.Mode.SOLO) == 8.0
                    && Double.isInfinite(MemoryLampService.holdSeconds(hold, MemoryLampService.Mode.NONE)), "灯のともる秒が違います");
            // 灯のそば：水平に半径の中で、高さの差が3まで
            Vec3 at = a.position();
            b.setPos(at.x + 3.0, at.y, at.z);
            c.setPos(at.x + 6.0, at.y, at.z);
            List<ServerPlayer> near = MemoryLampService.near(helper.getLevel(), at, 3.5, List.of(a, b, c));
            check(helper, near.size() == 2 && near.contains(a) && near.contains(b), "灯のそばの人の見分けが違います：" + near.size());
            b.setPos(at.x, at.y + 4.0, at.z);
            check(helper, MemoryLampService.near(helper.getLevel(), at, 3.5, List.of(b)).isEmpty(), "高さの離れた人が、灯のそばに数えられます");
        } finally {
            cleanupParties(helper, a, b, c);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 氷像と温もりの灯

    /**
     * 氷像：動けず、スキルも使えない。温もりの灯を手に持った人がそばに立つと溶け、灯は使い切る。氷像はサーバーじゅうで1つの表なので、
     * ほかの氷像のテストと同時に動かさない（組 {@code throne_warmth}）。
     */
    @GameTest(template = EMPTY, batch = "throne_warmth", timeoutTicks = 60)
    public static void warmthLanternThawsStatue(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper, "statue_a");
        FakePlayer b = fake(helper, "statue_b");
        WarmthService.clearForTest();
        a.removeAllEffects();
        b.getInventory().clearContent();
        PlayerData data = data(a);
        check(helper, WarmthService.encase(a, 400, false, 0.25), "氷像になりません");
        check(helper, WarmthService.encased(a) && a.hasEffect(ModEffects.FROZEN.get()), "氷像なのに、動けなくなりません");
        check(helper, !WarmthService.encase(a, 400, false, 0.25), "氷像が、二重にかかりました");
        SkillService.Result tried = SkillService.tryUse(a, data, 0, -1, null);
        check(helper, tried.failure() == SkillService.Failure.NOT_READY, "氷像なのに、スキルを使おうとできます：" + tried.failure());
        // 灯を持たずにそばに立っても、溶けない
        b.setPos(a.getX() + 1.0, a.getY(), a.getZ());
        WarmthService.tickStatues(server, WarmthService.THAW_TICKS, List.of(b));
        check(helper, WarmthService.encased(a), "温もりの灯を持たない人で、氷が溶けました");
        // 灯を手に持ってそばに立つ：少しずつ溶ける
        b.setItemInHand(InteractionHand.MAIN_HAND, WarmthService.lantern(helper.getLevel().getGameTime()));
        check(helper, WarmthService.holding(b) && WarmthService.carrying(b), "温もりの灯を、持っていることになりません");
        WarmthService.tickStatues(server, WarmthService.THAW_TICKS - 5, List.of(b));
        check(helper, WarmthService.encased(a) && WarmthService.thawProgress(a) > 0.5, "温もりの灯で、氷が溶けはじめません");
        WarmthService.tickStatues(server, 5, List.of(b));
        check(helper, !WarmthService.encased(a) && !a.hasEffect(ModEffects.FROZEN.get()), "温もりの灯をそばに置いても、氷が溶けません");
        check(helper, WarmthService.consumeEnd(a.getUUID()) == WarmthService.End.THAWED, "溶けたことが、女王に数えられません");
        check(helper, b.getMainHandItem().isEmpty(), "溶かしたのに、温もりの灯がなくなりません");
        // 灯の台のない所（玉座の階の外）では、灯は消える
        b.setItemInHand(InteractionHand.MAIN_HAND, WarmthService.lantern(helper.getLevel().getGameTime()));
        WarmthService.carry(b, helper.getLevel().getGameTime(), false);
        check(helper, !WarmthService.carrying(b) && !WarmthService.slowed(b), "玉座の階の外で、温もりの灯が消えません");
        // 女王の氷槍で割れる（出られるが、受ける）
        check(helper, WarmthService.encase(a, 400, false, 0.25) && WarmthService.breakFree(a, 0.1), "氷像が、氷槍で割れません");
        check(helper, !WarmthService.encased(a) && WarmthService.consumeEnd(a.getUUID()) == WarmthService.End.BROKEN, "割れたことが数えられません");
        WarmthService.clearForTest();
        b.getInventory().clearContent();
        helper.succeed();
    }

    /** 氷像は、放っておくと砕ける。女王の氷像（down）はダウンになり、侍従長の氷像は大きく受ける（組 {@code throne_shatter}）。 */
    @GameTest(template = EMPTY, batch = "throne_shatter", timeoutTicks = 100)
    public static void warmthStatueShatters(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper, "shatter_a");
        FakePlayer b = fake(helper, "shatter_b");
        WarmthService.clearForTest();
        PlayerData da = data(a);
        PlayerData db = data(b);
        if (da.down().isDown()) {
            DownHandler.revive(a, da, null);
        }
        if (db.down().isDown()) {
            DownHandler.revive(b, db, null);
        }
        check(helper, WarmthService.encase(a, 20, true) && WarmthService.encase(b, 20, false, 0.25), "氷像になりません");
        helper.runAfterDelay(30, () -> {
            // 時間が来た（毎 tick の見回りか、ここで見る）
            WarmthService.tickStatues(server, 5);
            check(helper, !WarmthService.encased(a) && !WarmthService.encased(b), "時間が来ても、氷像が砕けません");
            check(helper, WarmthService.consumeEnd(a.getUUID()) == WarmthService.End.SHATTERED
                    && WarmthService.consumeEnd(b.getUUID()) == WarmthService.End.SHATTERED, "砕けたことが数えられません");
            check(helper, DownHandler.isDown(a), "女王の氷像が砕けても、ダウンになりません");
            // 侍従長の氷像は、ダウンではなく大きく受ける（にせのプレイヤーは傷を受けないので、ダウンにならないことだけを見る）
            check(helper, !DownHandler.isDown(b), "侍従長の氷像が砕けて、ダウンになりました");
            DownHandler.revive(a, da, null);
            WarmthService.clearForTest();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- ロスト状態「忘却」

    /** 忘れたスキル枠だけが使えない。結び直し・ほどく技で思い出す。全忘却の間は、スキル枠の忘却は重ならない。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void oblivionSealsOneSkillSlot(GameTestHelper helper) {
        FakePlayer a = fake(helper, "oblivion_a");
        FakePlayer b = fake(helper, "oblivion_b");
        a.removeAllEffects();
        PlayerData data = data(a);
        check(helper, LostService.isLost(ModEffects.LOST_OBLIVION.get()), "忘却がロスト状態になっていません");
        jp.amemaru.lostconnection.player.LevelService.recompute(a, data);
        LostService.inflictOblivion(a, 2, 200);
        check(helper, LostService.forgottenSlot(a) == 2 && !LostService.totalOblivion(a), "スキル枠 V を忘れません");
        check(helper, SkillService.tryUse(a, data, 2, -1, null).failure() == SkillService.Failure.NOT_READY, "忘れたスキル枠が使えます");
        check(helper, SkillService.tryUse(a, data, 3, -1, null).failure() != SkillService.Failure.NOT_READY,
                "忘れていないスキル枠まで、使えなくなりました");
        // 結び直し：仲間のそばでしゃがんで3秒
        b.setPos(a.getX() + 1.0, a.getY(), a.getZ());
        List<ServerPlayer> around = List.of(a, b);
        a.setShiftKeyDown(true);
        boolean done = false;
        for (int i = 0; i < LostService.RETIE_TICKS + 2 && !done; i++) {
            done = LostService.tickRetie(a, around);
        }
        a.setShiftKeyDown(false);
        check(helper, done && LostService.forgottenSlot(a) < 0, "結び直しで、忘れたスキル枠を思い出しません");
        // 忘却の侍従：入っているスキル枠を1つ忘れさせる（何も入っていなければ、番号から）
        ForgottenAttendant.forget(a, 100, 7);
        check(helper, LostService.forgottenSlot(a) == 1, "忘却の侍従の一撃で、スキル枠を忘れません：" + LostService.forgottenSlot(a));
        // ほどく技（ヒーラー）でも思い出す
        HealService.cleanse(a, 5, b);
        check(helper, !a.hasEffect(ModEffects.LOST_OBLIVION.get()), "ほどく技で、忘却がほどけません");
        // 全忘却：名前とパーティの欄が消える。その間に刻印を受けても、全忘却のまま
        LostService.inflictTotalOblivion(a, 200);
        check(helper, LostService.totalOblivion(a) && LostService.forgottenSlot(a) < 0, "全忘却になりません");
        LostService.inflictOblivion(a, 4, 200);
        check(helper, LostService.totalOblivion(a), "全忘却の間に刻印を受けて、全忘却が消えました");
        a.removeAllEffects();
        helper.succeed();
    }

    // ---------------------------------------------------------------- 雑魚

    /** 氷華のつぼみ：ひらききると弾け、まわりの眠っているつぼみが連なってひらく（遠いつぼみはひらかない）。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void iceBudBloomChains(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.ICE_BUD.get());
        check(helper, def != null && def.floor() == 10, "氷華のつぼみの定義がありません");
        IceBud a = spawn(helper, ModEntities.ICE_BUD.get().create(level), new Vec3(1.5, 1.0, 1.5));
        IceBud b = spawn(helper, ModEntities.ICE_BUD.get().create(level), new Vec3(4.5, 1.0, 1.5));
        IceBud far = spawn(helper, ModEntities.ICE_BUD.get().create(level), new Vec3(14.5, 1.0, 1.5));
        helper.runAfterDelay(2, () -> {
            check(helper, !a.blooming() && !b.blooming(), "はじめから、つぼみがひらいています");
            check(helper, a.startBloom(10) && a.blooming() && a.bloomLeft() == 10, "つぼみが、ひらきはじめません");
            check(helper, !a.startBloom(10), "ひらきかけのつぼみが、もう一度ひらきはじめました");
            a.explode();
            check(helper, a.isRemoved(), "弾けたつぼみが残っています");
            int chain = (int) Math.round(def.behavior("chain_windup", 1.5) * 20.0);
            check(helper, b.blooming() && b.bloomLeft() == chain, "そばのつぼみが、連なってひらきません（" + b.bloomLeft() + "）");
            check(helper, !far.blooming(), "遠いつぼみまで、ひらきました");
            b.discard();
            far.discard();
            helper.succeed();
        });
    }

    /** 記憶喰い：噛みつきで連携支援と障壁を食べる。弾けると、強化をすべて消す（結晶菓子は残る）。弱ると腹がふくらむ。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void memoryEaterDevoursBuffs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "eater");
        player.removeAllEffects();
        PlayerData data = data(player);
        long now = level.getGameTime();
        data.getBuffs().clear();
        data.getBuffs().barrierUntil = now + 200;
        data.getBuffs().barrierAmount = 50.0;
        data.getBuffs().supportUntil = now + 200;
        data.getBuffs().supportBonus = 0.2;
        check(helper, BuffEater.devourOne(player), "噛みつきで、障壁と連携支援を食べません");
        check(helper, !data.getBuffs().barrier(now) && data.getBuffs().supportUntil <= now, "食べたのに、障壁か連携支援が残っています");
        check(helper, !BuffEater.devourOne(player), "食べるものがないのに、食べたことになりました");
        data.getBuffs().empowerUntil = now + 200;
        data.getBuffs().empower = 0.2;
        player.addEffect(new MobEffectInstance(ModEffects.EMPOWERED.get(), 200, 0));
        player.addEffect(new MobEffectInstance(ModEffects.candy(StatType.ATTACK), 200, 0));
        check(helper, BuffEater.devourAll(player) >= 1, "弾けても、強化が消えません");
        check(helper, data.getBuffs().empowerUntil == 0 && !player.hasEffect(ModEffects.EMPOWERED.get()), "強化が残っています");
        check(helper, player.hasEffect(ModEffects.candy(StatType.ATTACK)), "結晶菓子の強化まで消えました");
        player.removeAllEffects();
        EnemyDef def = EnemyDefs.forType(ModEntities.MEMORY_EATER.get());
        check(helper, def != null && def.floor() == 10, "記憶喰いの定義がありません");
        MemoryEater eater = spawn(helper, ModEntities.MEMORY_EATER.get().create(level), new Vec3(1.5, 1.0, 1.5));
        helper.runAfterDelay(2, () -> {
            check(helper, !eater.swollen() && eater.burstRadius() > 3.0, "記憶喰いの腹が、はじめからふくらんでいるか、弾ける範囲が狭いです");
            eater.setEnemyHp(eater.getEnemyMaxHp() * 0.2);
        });
        helper.runAfterDelay(5, () -> {
            check(helper, eater.swollen(), "弱っても、記憶喰いの腹がふくらみません");
            eater.discard();
            helper.succeed();
        });
    }

    /** 忘却の侍従長：凍てつく抱擁の印を出す（印の中の人を氷像にする）。 */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void headAttendantEmbraceMarks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "embrace");
        EnemyDef head = EnemyDefs.get(AmemaruMod.id("forgotten_attendant_head"));
        check(helper, head != null && head.skills().containsKey("embrace"), "侍従長の凍てつく抱擁がありません");
        ForgottenAttendant attendant = spawn(helper, ModEntities.FORGOTTEN_ATTENDANT.get().create(level), new Vec3(1.5, 1.0, 1.5));
        attendant.setVariant(AmemaruMod.id("forgotten_attendant_head"));
        helper.runAfterDelay(2, () -> {
            check(helper, attendant.head(), "侍従長になっていません");
            check(helper, attendant.startEmbrace(player) && attendant.embracing(), "凍てつく抱擁の印が出ません");
            attendant.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 忘却の女王

    /** 技・段階（60%・25%）・冠（全忘却をしのぐと砕け、受けるダメージが増える）。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void forgottenQueenPhasesAndCrown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.FORGOTTEN_QUEEN.get());
        check(helper, def != null && def.floor() == 10 && def.raid() && def.pity(), "忘却の女王の定義がないか、レイドのボスになっていません");
        ForgottenQueen boss = spawn(helper, ModEntities.FORGOTTEN_QUEEN.get().create(level), new Vec3(1.5, 1.0, 1.5));
        check(helper, boss.skillNames().containsAll(List.of("fan", "lance", "blizzard", "mark", "roll", "shards", "prayer", "freeze",
                "oblivion", "attendants")), "忘却の女王の技がそろっていません：" + boss.skillNames());
        for (String name : boss.skillNames()) {
            check(helper, def.skills().containsKey(name), "忘却の女王の技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("share"), "レイドの「みんなで受ける一撃」がありません");
        helper.runAfterDelay(2, () -> {
            check(helper, boss.boneToggles().getOrDefault("crown", false) && !boss.boneToggles().getOrDefault("crown_broken", true),
                    "はじめの冠が、砕けていない冠になっていません");
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.61);
        });
        helper.runAfterDelay(4, () -> {
            check(helper, boss.phase() == 1, "HP61%で、第1段階ではありません：" + boss.phase());
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.59);
        });
        helper.runAfterDelay(6, () -> {
            check(helper, boss.phase() == 2, "HP59%で、第2段階になりません：" + boss.phase());
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.24);
        });
        helper.runAfterDelay(8, () -> {
            check(helper, boss.phase() == 3, "HP24%で、第3段階になりません：" + boss.phase());
            check(helper, Math.abs(boss.damageTakenMultiplier(null) - 1.0) < EPSILON, "冠が砕ける前から、受けるダメージが増えています");
            boss.testBreakCrown();
            double open = def.skill("prayer", 0, 0, 0, 0).param("open_taken", 1.3);
            EnemyDef.Skill weak = def.skill("weakened", 0, 0, 0, 0);
            double taken = weak.param("taken", 1.25);
            check(helper, boss.crownBroken() && boss.boneToggles().getOrDefault("crown_broken", false) && boss.opened(),
                    "全忘却をしのいでも、冠が砕けないか、攻めどきになりません");
            check(helper, Math.abs(boss.damageTakenMultiplier(null) - open * taken) < EPSILON,
                    "冠が砕けた攻めどきの受けるダメージが " + (open * taken) + " 倍になりません：" + boss.damageTakenMultiplier(null));
            boss.testSetThawed(2);
            double withThaw = open * (taken + weak.param("per_thaw", 0.05) * 2);
            check(helper, Math.abs(boss.damageTakenMultiplier(null) - withThaw) < EPSILON,
                    "溶かした氷像の分、受けるダメージが増えません：" + boss.damageTakenMultiplier(null));
            boss.discard();
            helper.succeed();
        });
    }

    /** 全忘却の決まり：要る灯の数は人数で増え（4まで）、灯の輪の中の人が75%以上でしのげる。 */
    @GameTest(template = EMPTY)
    public static void forgottenQueenOblivionRules(GameTestHelper helper) {
        check(helper, ForgottenQueen.lampsNeeded(1) == 1 && ForgottenQueen.lampsNeeded(2) == 1 && ForgottenQueen.lampsNeeded(3) == 2
                && ForgottenQueen.lampsNeeded(6) == 3 && ForgottenQueen.lampsNeeded(8) == 4 && ForgottenQueen.lampsNeeded(18) == 4,
                "全忘却に要る灯の数が、人数で増えません（2人で1つ・3〜4人で2つ……4つまで）");
        check(helper, ForgottenQueen.oblivionHeld(1, 1, 1, 1, 0.75), "ひとりで灯をともして輪の中にいても、しのげません");
        check(helper, !ForgottenQueen.oblivionHeld(0, 1, 1, 1, 0.75), "灯がともっていないのに、しのげました");
        check(helper, ForgottenQueen.oblivionHeld(4, 4, 14, 18, 0.75), "18人のうち14人が輪の中なのに、しのげません");
        check(helper, !ForgottenQueen.oblivionHeld(4, 4, 13, 18, 0.75), "18人のうち13人しか輪の中にいないのに、しのげました");
        check(helper, !ForgottenQueen.oblivionHeld(3, 4, 18, 18, 0.75), "灯が足りないのに、しのげました");
        check(helper, !ForgottenQueen.oblivionHeld(4, 4, 0, 0, 0.75), "だれもいないのに、しのいだことになりました");
        EnemyDef def = EnemyDefs.forType(ModEntities.FORGOTTEN_QUEEN.get());
        check(helper, def != null && Math.abs(def.skill("oblivion", 0, 0, 0, 0).param("success_ratio", 0.0) - 0.75) < EPSILON,
                "全忘却の決まり（75%）が、定義にありません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 22章・物語・記録

    /** 女王の書簡3通を届けた人だけが、女王を倒したときにイゼルナの雫を受け取る（1回だけ）。 */
    @GameTest(template = EMPTY)
    public static void lettersGiveIzelnaDrop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer reader = fake(helper, "letters_yes");
        FakePlayer other = fake(helper, "letters_no");
        PlayerData rd = data(reader);
        PlayerData od = data(other);
        Item drop = ForgeRegistries.ITEMS.getValue(ThroneService.IZELNA_DROP);
        check(helper, drop != null && drop != net.minecraft.world.item.Items.AIR, "イゼルナの雫の品がありません");
        AccessoryDef def = AccessoryDefs.get(drop);
        check(helper, def != null && def.rarity() == Rarity.UNIQUE && def.floor() == 10, "イゼルナの雫が、10階のユニークのアクセサリーではありません");
        check(helper, def.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.LOST_RESIST)
                && def.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.REGEN), "イゼルナの雫の効き目が「ロスト耐性・HPが戻る」ではありません");
        for (PlayerData d : List.of(rd, od)) {
            for (int k = 1; k <= 3; k++) {
                d.getStory().remove(ThroneService.deliveredFlag(k));
            }
            d.getStory().remove(ThroneService.LETTERS_DONE);
            d.getStory().remove(ThroneService.DROP_GIVEN);
            d.getStory().remove(ThroneService.QUEEN_BEATEN);
        }
        reader.getInventory().clearContent();
        other.getInventory().clearContent();
        for (int k = 1; k <= 3; k++) {
            rd.getStory().add(ThroneService.deliveredFlag(k));
        }
        check(helper, ThroneService.delivered(rd) == 3, "届けた書簡の数え方が違います");
        rd.getStory().add(ThroneService.LETTERS_DONE);
        ThroneService.onQueenBeaten(level, List.of(reader, other));
        check(helper, reader.getInventory().countItem(drop) == 1 && rd.getStory().has(ThroneService.DROP_GIVEN),
                "書簡を届けた人が、イゼルナの雫を受け取りません");
        check(helper, other.getInventory().countItem(drop) == 0, "書簡を届けていない人が、イゼルナの雫を受け取りました");
        check(helper, rd.getStory().has(ThroneService.QUEEN_BEATEN) && od.getStory().has(ThroneService.QUEEN_BEATEN), "女王を倒した印がつきません");
        ThroneService.onQueenBeaten(level, List.of(reader));
        check(helper, reader.getInventory().countItem(drop) == 1, "イゼルナの雫を、2つ受け取りました");
        // 女王を倒したあとは、もう書簡を届けられない（玉座は空っぽ）。書簡の品は9階のもの
        for (int k = 1; k <= 3; k++) {
            check(helper, ThroneService.letterOf(new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("queen_letter_" + k)))) == k,
                    k + "通目の書簡の見分けがおかしい");
        }
        check(helper, ThroneService.letterOf(new ItemStack(drop)) == 0, "書簡でない品が、書簡に見えます");
        for (PlayerData d : List.of(rd, od)) {
            for (int k = 1; k <= 3; k++) {
                d.getStory().remove(ThroneService.deliveredFlag(k));
            }
            d.getStory().remove(ThroneService.LETTERS_DONE);
            d.getStory().remove(ThroneService.DROP_GIVEN);
            d.getStory().remove(ThroneService.QUEEN_BEATEN);
        }
        reader.getInventory().clearContent();
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void floor10StoryAndRecords(GameTestHelper helper) {
        for (String id : new String[]{"enter", "town", "princess", "garden", "cloister", "cave", "plaza", "forecourt", "throne", "letters",
                "null_record", "first_kill"}) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor10/" + id)) != null, "10階の物語「" + id + "」がありません");
        }
        for (String id : new String[]{"gard/names_back", "lilia/remembered", "serena/null_name", "pokka/fish_back"}) {
            check(helper, DialogueDefs.get(AmemaruMod.id(id)) != null, "10階のあとの会話「" + id + "」がありません");
        }
        for (String id : new String[]{"f10_queen_stele", "f10_attendant_notes", "f10_null_signal"}) {
            check(helper, RecordDefs.get(AmemaruMod.id(id)) != null && RecordDefs.get(AmemaruMod.id(id)).floor() == 10,
                    "10階の古代記録「" + id + "」がありません");
        }
        for (String id : new String[]{"forgotten_attendant", "forgotten_attendant_head", "ice_bud", "memory_eater", "memory_eater_glutton",
                "memory_eater_carrier", "forgotten_queen", "forgotten_queen_attendant"}) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(id));
            check(helper, def != null && def.floor() == 10, "10階の敵「" + id + "」の定義がありません");
        }
        for (String id : new String[]{"aurora_ice", "attendant_cord", "bud_petal", "memory_shard", "crown_shard", "warmth_lantern"}) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(id)), "10階の品「" + id + "」がありません");
        }
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.forgotten_queen")), "忘却の女王の曲がありません");
        helper.succeed();
    }

    /** 10階のアクセサリー（11月30日）：作る5つ（レシピ）・名のある魔物のレアのお守り2つ（5%）・選ぶ宝箱と奥の宝箱に10階の品。 */
    @GameTest(template = EMPTY)
    public static void floor10Accessories(GameTestHelper helper) {
        int floor10 = 0;
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            AccessoryDef def = AccessoryDefs.get(item);
            if (def != null && def.floor() == 10) {
                floor10++;
            }
        }
        // 作る5つ・レアのお守り2つ・ユニーク「イゼルナの雫」で8。11月30日：10階の祈願のガチャ限（記憶灯の指輪・子守歌のお守り）で10
        check(helper, floor10 == 10, "10階のアクセサリーが10（作る5つ・レアのお守り2つ・イゼルナの雫・祈願の2つ）ではありません：" + floor10);
        AccessoryDef wick = AccessoryDefs.get(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("everlit_wick")));
        check(helper, wick != null && wick.rarity() == Rarity.RARE
                && wick.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.COLD_RESIST && e.percent() == 30),
                "消えない燭芯の効き目が「寒さに強い 30%」ではありません");
        AccessoryDef stone = AccessoryDefs.get(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("glutton_stone")));
        check(helper, stone != null && stone.rarity() == Rarity.RARE
                && stone.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.HEAL_ON_HIT && e.chance() == 15 && e.percent() == 5),
                "大食らいの胃石の効き目が「15%の確率で、与えたダメージの5%だけ回復」ではありません");
        String[][] named = {{"forgotten_attendant_head", "everlit_wick"}, {"memory_eater_glutton", "glutton_stone"}};
        for (String[] pair : named) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(pair[0]));
            check(helper, def != null && def.rare().stream().anyMatch(r -> r.item().getPath().equals(pair[1]) && Math.abs(r.chance() - 5.0) < 1e-6),
                    pair[0] + "（名のある魔物）が、レアのお守り " + pair[1] + " を5%で落としません");
        }
        java.util.List<jp.amemaru.lostconnection.workshop.WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager()
                .getAllRecipesFor(jp.amemaru.lostconnection.workshop.ModRecipes.WORKSHOP_TYPE.get());
        String[] crafted = {"aurora_ice_battle_ring", "aurora_ice_wisdom_ring", "memory_vial_necklace", "frost_bloom_bracelet", "white_doll_charm"};
        for (String name : crafted) {
            check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name)), name + " のレシピがありません");
            AccessoryDef def = AccessoryDefs.get(ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name)));
            check(helper, def != null && def.floor() == 10 && def.generation() == 2 && def.rarity() == Rarity.UNCOMMON,
                    name + " が、10階（第2世代）のアンコモンのアクセサリーではありません");
        }
        // 選ぶ宝箱（道具箱）と奥の宝箱に入るのは、10階の品（前は9階の品だった）
        for (String table : new String[]{"chests/floor10_choice_tools", "chests/floor10_deep"}) {
            String text = resourceText(helper, AmemaruMod.id("loot_tables/" + table + ".json"));
            check(helper, text.contains("amemaru:memory_vial_necklace") && !text.contains("amemaru:portrait_necklace"),
                    table + " に10階のアクセサリーが入っていません");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 女王シリーズ（11月30日）

    private static final String[] JOBS = {"knight", "wizard", "healer", "archer", "rogue", "monk"};

    /** 女王シリーズ：職業ごとに武器1（記憶の絆）と防具一式4（霜衣にロスト耐性・一式の効果）。武器4%・防具3%。自分の職業の品だけを引く。 */
    @GameTest(template = EMPTY)
    public static void queenGearIsPerJob(GameTestHelper helper) {
        EnemyDef boss = EnemyDefs.get(AmemaruMod.id("forgotten_queen"));
        check(helper, boss != null, "忘却の女王の定義がありません");
        long matched = boss.rare().stream().filter(EnemyDef.RareDrop::jobMatch).count();
        check(helper, matched == 30, "女王シリーズ（職業ごとの武器1と防具一式4）が30ではありません：" + matched);
        for (String job : JOBS) {
            int weapons = 0;
            int mantles = 0;
            java.util.Set<GearSlot> armor = java.util.EnumSet.noneOf(GearSlot.class);
            for (EnemyDef.RareDrop rare : boss.rare()) {
                EquipmentDef gear = EquipmentDefs.server().get(rare.item());
                if (!rare.jobMatch() || gear == null || !gear.jobs().contains(AmemaruMod.id(job))) {
                    continue;
                }
                check(helper, gear.rare() && gear.requiredLevel() == 42, rare.item() + " が、Lv42 のレア（エピック）ではありません");
                if (gear.slot() == GearSlot.WEAPON) {
                    check(helper, Math.abs(rare.chance() - 4.0) < EPSILON, rare.item() + " の確率が4%ではありません");
                    weapons += gear.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.KINDRED_POWER && e.threshold() > 0) ? 1 : 0;
                    continue;
                }
                check(helper, Math.abs(rare.chance() - 3.0) < EPSILON, rare.item() + " の確率が3%ではありません");
                check(helper, gear.setEffects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.DAMAGE_REDUCTION),
                        rare.item() + " に、一式の効果（被ダメージ減）がありません");
                check(helper, ForgeRegistries.ITEMS.getValue(rare.item()) instanceof jp.amemaru.lostconnection.item.AmemaruArmorItem piece
                        && piece.series().equals("queen_" + job), rare.item() + " が、女王シリーズの防具として登録されていません");
                armor.add(gear.slot());
                if (gear.slot() == GearSlot.CHEST && gear.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.LOST_RESIST)) {
                    mantles++;
                }
            }
            check(helper, weapons == 1 && mantles == 1 && armor.size() == 4,
                    job + " の女王シリーズが、武器1（記憶の絆）と防具一式（頭・霜衣〈ロスト耐性〉・脚・足）ではありません");
        }
        // 霜銀シリーズの同じ品より強い
        EquipmentDef frost = EquipmentDefs.server().get(AmemaruMod.id("frost_silver_knight_cuirass"));
        EquipmentDef queen = EquipmentDefs.server().get(AmemaruMod.id("queen_knight_mantle"));
        check(helper, frost != null && queen != null && queen.stats().getOrDefault(jp.amemaru.lostconnection.player.StatType.DEFENSE, 0.0)
                        > frost.stats().getOrDefault(jp.amemaru.lostconnection.player.StatType.DEFENSE, 0.0),
                "女王の霜衣が、霜銀の胴鎧より硬くありません");
        FakePlayer player = fake(helper, "queen_gear_job");
        PlayerData data = data(player);
        ResourceLocation before = data.getCombatJob();
        data.setCombatJob(AmemaruMod.id("knight"));
        check(helper, jp.amemaru.lostconnection.loot.DropService.forJob(AmemaruMod.id("queen_greatsword"), data)
                        && !jp.amemaru.lostconnection.loot.DropService.forJob(AmemaruMod.id("queen_staff"), data),
                "ナイトが、ナイトの女王シリーズだけを引くようになっていません");
        data.setCombatJob(before);
        helper.succeed();
    }

    /** 記憶の絆：数えるのは、違うパーティ（またはパーティなし）の味方だけ。同じパーティの仲間と、遠い人は数えない。 */
    @GameTest(template = EMPTY)
    public static void kindredPowerCountsOtherParties(GameTestHelper helper) {
        FakePlayer a = fake(helper, "kindred_a");
        FakePlayer mate = fake(helper, "kindred_mate");
        FakePlayer stranger = fake(helper, "kindred_other");
        FakePlayer far = fake(helper, "kindred_far");
        cleanupParties(helper, a, mate, stranger, far);
        try {
            PartyService.invite(a, mate);
            PartyService.accept(mate, a.getUUID());
            check(helper, PartyService.sameParty(a, mate), "パーティが作れません");
            mate.setPos(a.getX() + 2.0, a.getY(), a.getZ());
            stranger.setPos(a.getX() - 2.0, a.getY(), a.getZ());
            far.setPos(a.getX() + 20.0, a.getY(), a.getZ());
            List<ServerPlayer> among = List.of(a, mate, stranger, far);
            check(helper, GearEffects.kindredNear(a, 10.0, among) == 1,
                    "違うパーティの近くの味方だけが数えられていません：" + GearEffects.kindredNear(a, 10.0, among));
            check(helper, GearEffects.kindredNear(a, 30.0, among) == 2, "遠い人を、距離をのばしても数えません");
            EquipmentDef sword = EquipmentDefs.server().get(AmemaruMod.id("queen_greatsword"));
            check(helper, sword != null, "女王の氷冠剣の定義がありません");
            SpecialEffect bond = sword.effects().stream().filter(e -> e.type() == SpecialEffect.Type.KINDRED_POWER).findFirst().orElse(null);
            check(helper, bond != null && bond.threshold() == 10.0 && bond.percent() == 4.0, "記憶の絆が、10ブロック・+4% ではありません");
            check(helper, bond.describe().getString().contains("違うパーティ"), "記憶の絆の説明文がありません：" + bond.describe().getString());
        } finally {
            cleanupParties(helper, a, mate, stranger, far);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static <T extends net.minecraft.world.entity.Entity> T spawn(GameTestHelper helper, T entity, Vec3 local) {
        check(helper, entity != null, "敵を作れません");
        Vec3 at = helper.absoluteVec(local);
        entity.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    /** データの中のファイル（宝箱の表など）を、文字のまま読む（ないときは空）。 */
    private static String resourceText(GameTestHelper helper, ResourceLocation id) {
        try {
            java.util.Optional<net.minecraft.server.packs.resources.Resource> resource =
                    helper.getLevel().getServer().getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                return "";
            }
            try (java.io.InputStream in = resource.get().open()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (java.io.IOException e) {
            return "";
        }
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amq_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f10:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static void cleanupParties(GameTestHelper helper, FakePlayer... players) {
        PartyManager manager = PartyManager.get(helper.getLevel().getServer());
        for (FakePlayer player : players) {
            for (int i = 0; i < 8 && manager.partyOf(player.getUUID()) != null; i++) {
                PartyService.leave(player);
            }
        }
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }

    @SuppressWarnings("unused")
    private static ResourceLocation id(String path) {
        return AmemaruMod.id(path);
    }
}
