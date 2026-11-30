package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.CombatService;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.OldWardKnot;
import jp.amemaru.lostconnection.enemy.forest.HakageKitsune;
import jp.amemaru.lostconnection.enemy.forest.Juhihei;
import jp.amemaru.lostconnection.enemy.forest.MayoiBi;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorEnvService;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.RouteService;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.forest.WardenLightItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 2階の道中（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-7 の2階。docs/phase8_1130_floor2.md）。
 *
 * <ul>
 *   <li>道中の定義：森番のたき火・森番の石板と森番の覚え書き（古代記録がある）・帰り道を忘れた子ギツネと森番の小屋の囲い・
 *       灯を盗んだ迷い灯と灯だまり・獣道の濃い霧（灯で晴れる）・選ぶ宝箱・奥の宝箱・獣道の湧く所（灯を運ぶ迷い灯）と日替わり</li>
 *   <li>子ギツネ：叩かれず、だれも狙わない。ついていく人が灯を手に持っている間だけ歩く</li>
 *   <li>灯を運ぶ迷い灯：倒すと森番の灯を落とす。巣（灯だまり）があれば、傷つくと逃げる</li>
 *   <li>苔衣の樹皮兵長：背中の光る節が残る間は硬い。節を砕くとよろめき、受けるダメージが増える</li>
 *   <li>森番の灯：手に持つと毎 tick、かばんの中では4 tick に1回だけ減る</li>
 *   <li>選ぶ宝箱：同じ組の宝箱は、人ごとに1つだけ開く</li>
 *   <li>獣道の濃い霧：階の霧の知らせ（クライアントへ）に、霧の箱と「灯で晴れる」が入る</li>
 * </ul>
 * 実際の2階で、たき火・石板・囲い・灯だまり・できごとの出る所を確かめるのは、2階を建てる通しのテスト（{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Floor2RouteGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 11月30日より前の、2階の湧く数の上限の合計（湧く数の上限は今の値を超えない）。 */
    private static final int SPAWN_MAX_BEFORE = 60;

    private Floor2RouteGameTests() {
    }

    /** 2階の道中の定義がそろっていて、石板と覚え書きは古代記録として残り、できごとの敵の定義がある。 */
    @GameTest(template = EMPTY)
    public static void floor2RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(2);
        check(helper, def != null, "2階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.hideInGrass() >= 1.0, "2階の道中が動いていないか、草むらの倍率があります");
        check(helper, route.restSpots().size() == 1 && "森番のたき火".equals(route.restSpots().get(0).name())
                && route.restSpots().get(0).radius() >= 3.0, "2階の休み処（森番のたき火）がありません");
        check(helper, route.tablets().size() == 2, "2階の2つ目からの石板が2つではありません：" + route.tablets().size());
        for (FloorDef.Tablet tablet : route.tablets()) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 2 && record.title().equals(tablet.title());
            }
            check(helper, found, "石板「" + tablet.title() + "」の古代記録がありません");
        }
        // 救助：帰り道を忘れた子ギツネ（灯が要る）
        check(helper, route.rescues().size() == 1, "2階の救助のできごとが1つではありません");
        FloorRoute.Rescue rescue = route.rescues().get(0);
        EnemyDef kit = EnemyDefs.get(rescue.variant());
        check(helper, kit != null && kit.behavior("rescue", 0.0) > 0.0 && kit.behavior("needs_light", 0.0) > 0.0
                && AmemaruMod.id("hakage_kitsune").equals(kit.entity()) && !kit.bestiary(), "子ギツネの定義が違います");
        check(helper, rescue.spots().size() == 3 && rescue.pen().getSize() > 0.0 && !rescue.hint().isEmpty() && !rescue.clue().isEmpty()
                && !rescue.follow().isEmpty() && !rescue.home().isEmpty(), "子ギツネの出る所・囲い・ことばが足りません");
        // 追跡：灯を盗んだ迷い灯（倒すと森番の灯を落とす）
        check(helper, route.chases().size() == 1, "2階の追跡のできごとが1つではありません");
        FloorRoute.Chase chase = route.chases().get(0);
        EnemyDef thief = EnemyDefs.get(chase.variant());
        check(helper, thief != null && thief.behavior("carrier", 0.0) > 0.0 && AmemaruMod.id("mayoi_bi").equals(thief.entity())
                && !thief.bestiary(), "灯を運ぶ迷い灯の定義が違います");
        check(helper, chase.spots().size() == 3 && !chase.escaped().isEmpty() && !chase.caught().isEmpty(), "灯を盗んだ迷い灯の出る所・ことばが足りません");
        // 獣道の濃い霧（灯で晴れる）
        FloorFeatures.Environment env = def.features().environment();
        check(helper, env != null && env.thickFog().size() == 1 && env.lanternClears(), "獣道の濃い霧がありません");
        FloorFeatures.FogZone fog = env.thickFog().get(0);
        check(helper, fog.start() < env.fogStart() && fog.end() < env.fogEnd() * 0.5, "獣道の霧が、ふつうの霧より濃くありません");
        // 選ぶ宝箱（森番の隠し部屋の2つ）と、奥の宝箱
        List<FloorDef.ChestDef> choice = new ArrayList<>();
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                choice.add(chest);
            }
            ResourceLocation loot = chest.lootTable();
            check(helper, loot != null && helper.getLevel().getServer().getLootData().getLootTable(loot) != LootTable.EMPTY,
                    "宝箱#" + chest.index() + " の中身の決まりがありません：" + loot);
        }
        check(helper, choice.size() == 2 && choice.get(0).choice().equals(choice.get(1).choice())
                && !choice.get(0).lootTable().equals(choice.get(1).lootTable()), "選ぶ宝箱が2つ（中身の違う組）ではありません");
        check(helper, choice.get(0).index() >= 13, "選ぶ宝箱が、前からある宝箱の番号を使っています（開けた記録がずれる）");
        check(helper, TowerService.openableChests(def) == def.extras().chests().size() - 1, "ひとりが開けられる宝箱の数が違います");
        check(helper, def.extras().chests().stream().anyMatch(c -> AmemaruMod.id("chests/floor2_deep").equals(c.lootTable())),
                "谷の北のはての宝箱が、奥の宝箱の中身になっていません");
        // 湧く所：上限の合計は今までどおり。獣道の真ん中は灯を運ぶ迷い灯。日替わり
        int total = 0;
        int daily = 0;
        FloorDef.SpawnZone carriers = null;
        FloorDef.SpawnZone foxes = null;
        for (FloorDef.SpawnZone zone : def.spawns()) {
            total += zone.max();
            daily += zone.daily().isEmpty() ? 0 : 1;
            if ("beast_carriers".equals(zone.id())) {
                carriers = zone;
            } else if ("beast_foxes".equals(zone.id())) {
                foxes = zone;
            }
        }
        check(helper, total <= SPAWN_MAX_BEFORE, "2階の湧く数の上限が、前より増えています：" + total);
        check(helper, daily >= 7, "2階の日替わりの湧く所が足りません：" + daily);
        check(helper, carriers != null && AmemaruMod.id("mayoi_bi_carrier").equals(carriers.variant()), "獣道に、灯を運ぶ迷い灯が湧きません");
        for (FloorDef.SpawnZone day : carriers.daily()) {
            check(helper, AmemaruMod.id("mayoi_bi_carrier").equals(day.variant()), "日替わりの日に、灯を運ぶ迷い灯でなくなります");
        }
        check(helper, foxes != null && foxes.daily().stream().anyMatch(d -> AmemaruMod.id("pokodake").equals(d.enemy()) && d.variant() == null),
                "獣道の狐の所に、ポコダケの日がありません");
        // 空き地の前の見張りは、たき火のそばに来ない
        Vec3 fire = Vec3.atBottomCenterOf(route.restSpots().get(0).pos());
        for (FloorDef.SpawnZone zone : def.spawns()) {
            if ("approach".equals(zone.id())) {
                for (BlockPos point : zone.route()) {
                    check(helper, Vec3.atBottomCenterOf(point).subtract(fire).horizontalDistance() >= 12.0,
                            "空き地の前の見張りが、森番のたき火のそばを通ります：" + point);
                }
            }
        }
        helper.succeed();
    }

    /** 子ギツネ：叩かれず、だれも狙わない。右クリックした人についていくが、その人が灯を手に持っている間だけ歩く。 */
    @GameTest(template = EMPTY)
    public static void kitFollowsOnlyWithLight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(2);
        check(helper, def != null, "2階の定義がありません");
        FloorRoute.Rescue rescue = def.features().route().rescues().get(0);
        FakePlayer player = fake(helper, "kit");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        HakageKitsune kit = ModEntities.HAKAGE_KITSUNE.get().create(level);
        check(helper, kit != null, "葉影ギツネを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)).add(2.0, 0.0, 0.0);
        kit.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        kit.setVariant(rescue.variant());
        level.addFreshEntity(kit);
        helper.runAfterDelay(2, () -> {
            check(helper, kit.isKid() && kit.needsLight() && kit.isInvulnerable() && !kit.isAttackable(), "子ギツネが、叩ける敵になっています");
            kit.setTarget(player);
            check(helper, kit.getTarget() == null, "子ギツネが、人を狙いました");
            RouteService.onKidInteract(player, kit);
            check(helper, player.getUUID().equals(kit.leader()), "右クリックしても、子ギツネがついてきません");
            check(helper, !kit.leaderLit(player), "灯を持っていないのに、子ギツネが歩きます");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MANIFEST.get("hand_lantern").get()));
            check(helper, kit.leaderLit(player), "手提げランタンを持っても、子ギツネが歩きません");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.MANIFEST.get("warden_light").get()));
            check(helper, kit.leaderLit(player), "森番の灯を左手に持っても、子ギツネが歩きません");
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            kit.discard();
            helper.succeed();
        });
    }

    /** 灯を運ぶ迷い灯：倒すと森番の灯を落とす。巣（灯だまり）がある迷い灯は、だれも狙わず、傷つくと巣へ逃げる。 */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void carrierDropsLightAndThiefFlees(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(2);
        check(helper, def != null, "2階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "thief");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.5, 1.5));
        MayoiBi carrier = ModEntities.MAYOI_BI.get().create(level);
        MayoiBi thief = ModEntities.MAYOI_BI.get().create(level);
        check(helper, carrier != null && thief != null, "迷い灯を作れません");
        carrier.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        carrier.setVariant(chase.variant());
        level.addFreshEntity(carrier);
        Vec3 from = at.add(-6.0, 0.0, 0.0);
        BlockPos den = BlockPos.containing(at.add(14.0, -1.0, 0.0));
        thief.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
        thief.setVariant(chase.variant());
        thief.setDen(den, chase.notice());
        level.addFreshEntity(thief);
        double[] start = new double[1];
        helper.runAfterDelay(2, () -> {
            check(helper, carrier.carrier() && thief.carrier(), "灯を運ぶ迷い灯になっていません");
            thief.setTarget(player);
            check(helper, thief.getTarget() == null, "灯を盗んだ迷い灯が、人を狙いました");
            start[0] = thief.position().distanceTo(Vec3.atCenterOf(den));
            thief.setEnemyHp(thief.getEnemyMaxHp() * 0.9);
            CombatService.applyDamage(carrier, 1.0E7, false, level.damageSources().playerAttack(player));
        });
        helper.runAfterDelay(6, () -> {
            List<ItemEntity> lights = level.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(9.0),
                    e -> e.getItem().is(ModItems.MANIFEST.get("warden_light").get()));
            check(helper, !lights.isEmpty(), "灯を運ぶ迷い灯を倒しても、森番の灯を落としません");
            lights.forEach(ItemEntity::discard);
        });
        helper.runAfterDelay(40, () -> {
            double now = thief.position().distanceTo(Vec3.atCenterOf(den));
            check(helper, thief.isAlive() && now < start[0] - 2.0, "傷ついても、灯を盗んだ迷い灯が灯だまりへ逃げません：" + start[0] + " → " + now);
            thief.discard();
            helper.succeed();
        });
    }

    /** 苔衣の樹皮兵長：背中の光る節が残る間は硬い。節を砕くと、よろめいて受けるダメージが増え、硬さが元に戻る。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void captainKnotArmorAndStagger(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Juhihei captain = ModEntities.JUHIHEI.get().create(level);
        check(helper, captain != null, "樹皮兵を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        captain.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        captain.setVariant(AmemaruMod.id("juhihei_captain"));
        level.addFreshEntity(captain);
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("juhihei_captain"));
        check(helper, def != null && def.skills().containsKey("knot"), "苔衣の樹皮兵長に光る節の技がありません");
        double armor = def.skills().get("knot").param("armor", 0.0);
        double weak = def.skills().get("knot").param("weak", 1.0);
        double[] armored = new double[2];
        helper.runAfterDelay(3, () -> {
            check(helper, captain.hasKnot(), "苔衣の樹皮兵長の背中に、光る節が生えません");
            armored[0] = captain.defense();
            armored[1] = captain.damageTakenMultiplier(null);
            List<OldWardKnot> knots = level.getEntitiesOfClass(OldWardKnot.class, captain.getBoundingBox().inflate(4.0));
            check(helper, knots.size() == 1, "光る節が1つではありません：" + knots.size());
            CombatService.applyDamage(knots.get(0), 1.0E7, false, level.damageSources().generic());
        });
        helper.runAfterDelay(6, () -> {
            check(helper, !captain.hasKnot() && captain.staggered(), "節を砕いても、苔衣の樹皮兵長がよろめきません");
            check(helper, Math.abs(armored[0] - captain.defense() - armor) < 1.0E-6, "節を砕いても、硬さが元に戻りません："
                    + armored[0] + " → " + captain.defense());
            check(helper, Math.abs(captain.damageTakenMultiplier(null) - armored[1] * weak) < 1.0E-6, "よろめいている間に、受けるダメージが増えません");
            captain.discard();
            helper.succeed();
        });
    }

    /** 森番の灯：手に持っている間は毎 tick、かばんの中では4 tick に1回だけ減る（道中で使えば減り、しまえばボス戦まで残る）。 */
    @GameTest(template = EMPTY)
    public static void wardenLightAgesSlowlyInBag(GameTestHelper helper) {
        ItemStack held = new ItemStack(ModItems.MANIFEST.get("warden_light").get());
        ItemStack bag = new ItemStack(ModItems.MANIFEST.get("warden_light").get());
        for (long t = 100; t < 100 + WardenLightItem.BAG_SLOWNESS * 4; t++) {
            WardenLightItem.age(held, true, t);
            WardenLightItem.age(bag, false, t);
        }
        int heldAge = held.getOrCreateTag().getInt("age");
        int bagAge = bag.getOrCreateTag().getInt("age");
        check(helper, heldAge == WardenLightItem.BAG_SLOWNESS * 4 && bagAge == 4, "森番の灯の減り方が違います：手 " + heldAge + "・かばん " + bagAge);
        helper.succeed();
    }

    /** 選ぶ宝箱：同じ組の宝箱は、人ごとに1つだけ開く（もう片方は開かず、開けた印もつかない）。 */
    @GameTest(template = EMPTY)
    public static void choiceChestOpensOnlyOne(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(2);
        check(helper, def != null, "2階の定義がありません");
        List<FloorDef.ChestDef> pair = new ArrayList<>();
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                pair.add(chest);
            }
        }
        check(helper, pair.size() == 2, "選ぶ宝箱が2つではありません");
        FakePlayer player = fake(helper, "choice");
        PlayerData data = data(player);
        data.getStory().resetChests(2);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        TowerService.openChest(player, 2, pair.get(0).index(), pos);
        check(helper, data.getStory().chestOpened(2, pair.get(0).index()), "選ぶ宝箱の1つ目が開きません");
        check(helper, TowerService.chosenInstead(def, data, pair.get(1)) == pair.get(0), "もう片方を開けたことが分かりません");
        TowerService.openChest(player, 2, pair.get(1).index(), pos);
        check(helper, !data.getStory().chestOpened(2, pair.get(1).index()), "選ぶ宝箱が、2つとも開きました");
        data.getStory().resetChests(2);
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6.0))) {
            item.discard();
        }
        helper.succeed();
    }

    /** 獣道の濃い霧：箱の中にいるか。クライアントへの霧の知らせに、霧の箱（世界の座標）と「灯で晴れる」が入る。 */
    @GameTest(template = EMPTY)
    public static void beastPathThickFog(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(2);
        check(helper, def != null && def.features().environment() != null, "2階の霧の定義がありません");
        FloorFeatures.FogZone zone = def.features().environment().thickFog().get(0);
        Vec3 inside = def.originVec().add(zone.box().getCenter());
        Vec3 outside = def.originVec().add(Vec3.atCenterOf(def.features().route().restSpots().get(0).pos()));
        check(helper, RouteService.inThickFog(def, inside) && !RouteService.inThickFog(def, outside), "濃い霧の箱の中か、分かりません");
        CompoundTag tag = FloorEnvService.envTag(helper.getLevel().getServer(), 2);
        check(helper, tag.getList("thick", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == 1 && tag.getBoolean("lanternClears"),
                "霧の知らせに、獣道の濃い霧が入っていません");
        CompoundTag box = tag.getList("thick", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0);
        check(helper, Math.abs(box.getDouble("x0") - (def.originVec().x + zone.box().minX)) < 1.0E-6, "濃い霧の箱が、世界の座標になっていません");
        CompoundTag first = FloorEnvService.envTag(helper.getLevel().getServer(), 1);
        check(helper, !first.contains("thick") && !first.getBoolean("lanternClears"), "1階に、濃い霧の知らせが入っています");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static PlayerData data(FakePlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am30f2_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-floor2:" + name).getBytes(StandardCharsets.UTF_8));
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
