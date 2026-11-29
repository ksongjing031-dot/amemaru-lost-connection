package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.KakekibaWolf;
import jp.amemaru.lostconnection.enemy.Tsunomofu;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorRoute;
import jp.amemaru.lostconnection.tower.RouteService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 1階の道中（11月30日のご指示：ゲーム体験改善の追加指示書。改善計画 Stage B-2・B-6。docs/phase8_1130_route.md）。
 *
 * <ul>
 *   <li>道中の定義：草むら・休み処（道標のたき火）・石板・二と古い祈り場の覚え書き（古代記録がある）・救助（はぐれたツノモフの子と柵）・
 *       追跡（光を帯びた狼と巣穴）・日替わり（群れの場所と数、遺跡の巡回の道）・切り通しの見張り</li>
 *   <li>休み処の回復の決まり（3秒で始まり、2倍）と、たき火のそばか</li>
 *   <li>草むら：背の高い草が4マス以上集まった所だけ（ぽつんと1本では隠れない）</li>
 *   <li>群れの長：角の構えを、よろめきか削りで崩すとよろめく。崩さないと打つ。立石や壁にぶつかるとよろめく</li>
 *   <li>はぐれた子：叩かれず、だれも狙わない。柵に着くとごほうび（人ごとに1日1回）</li>
 *   <li>光を帯びた狼：だれも狙わず、傷つくと巣へ逃げる。倒すとおまけ（人ごとに1日1回）</li>
 * </ul>
 * 実際の1階で、たき火・石板・柵・巣穴・できごとの出る所を確かめるのは、1階を建てる通しのテスト（{@link FloorRealPlayGameTests}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RouteGameTests {
    private static final String EMPTY = "empty3x3x3";

    private RouteGameTests() {
    }

    /** 1階の道中の定義がそろっていて、石板と覚え書きは古代記録として残り、できごとの敵の定義がある。 */
    @GameTest(template = EMPTY)
    public static void floor1RouteDefinition(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(1);
        check(helper, def != null, "1階の定義がありません");
        FloorRoute route = def.features().route();
        check(helper, route.active() && route.hideInGrass() < 1.0 && route.hideInGrass() >= 0.2, "1階の草むらの倍率が違います：" + route.hideInGrass());
        check(helper, route.restSpots().size() == 1 && "道標のたき火".equals(route.restSpots().get(0).name())
                && route.restSpots().get(0).radius() >= 3.0, "1階の休み処（道標のたき火）がありません");
        check(helper, route.tablets().size() == 2, "1階の2つ目からの石板が2つではありません：" + route.tablets().size());
        for (FloorDef.Tablet tablet : route.tablets()) {
            boolean found = false;
            for (RecordDef record : RecordDefs.sorted()) {
                found |= record.floor() == 1 && record.title().equals(tablet.title());
            }
            check(helper, found, "石板「" + tablet.title() + "」の古代記録がありません");
            check(helper, def.contains(Vec3.atCenterOf(def.world(tablet.pos()))), "石板「" + tablet.title() + "」が階の外です");
        }
        check(helper, route.rescues().size() == 1 && route.chases().size() == 1, "1階のできごとが、救助1つ・追跡1つではありません");
        FloorRoute.Rescue rescue = route.rescues().get(0);
        check(helper, rescue.spots().size() >= 3 && rescue.pen().getXsize() >= 5 && rescue.pen().getZsize() >= 5 && rescue.exp() > 0
                && !rescue.items().isEmpty() && !rescue.hint().isEmpty() && !rescue.clue().isEmpty(), "救助のできごとの定義が足りません");
        EnemyDef kid = EnemyDefs.get(rescue.variant());
        check(helper, kid != null && !kid.bestiary() && kid.behavior("rescue", 0.0) > 0.0 && kid.aggroRange() <= 0.0
                && AmemaruMod.id("tsunomofu").equals(kid.entity()), "はぐれたツノモフの子の定義が違います");
        FloorRoute.Chase chase = route.chases().get(0);
        check(helper, chase.spots().size() >= 3 && chase.notice() > 4.0 && chase.exp() > 0 && !chase.items().isEmpty(),
                "追跡のできごとの定義が足りません");
        EnemyDef wolf = EnemyDefs.get(chase.variant());
        check(helper, wolf != null && !wolf.bestiary() && wolf.aggroRange() <= 0.0 && AmemaruMod.id("kakekiba_wolf").equals(wolf.entity()),
                "光を帯びた狼の定義が違います");
        for (FloorRoute.Reward reward : rescue.items()) {
            check(helper, ForgeRegistries.ITEMS.containsKey(reward.item()), "救助のごほうびの品がありません：" + reward.item());
        }
        for (FloorRoute.Reward reward : chase.items()) {
            check(helper, ForgeRegistries.ITEMS.containsKey(reward.item()), "追跡のおまけの品がありません：" + reward.item());
        }
        for (BlockPos spot : rescue.spots()) {
            check(helper, def.contains(Vec3.atBottomCenterOf(def.world(spot))), "はぐれた子の出る所が階の外です：" + spot);
            check(helper, Vec3.atCenterOf(spot).distanceTo(rescue.pen().getCenter()) >= 40.0, "はぐれた子の出る所が、柵に近すぎます：" + spot);
        }
        for (BlockPos spot : chase.spots()) {
            check(helper, Math.sqrt(spot.distSqr(chase.den())) >= 30.0, "光を帯びた狼の出る所が、巣穴に近すぎます：" + spot);
        }
        // 切り通しの見張り（崖沿いの近道は、石くれ兵が多い）
        int cut = 0;
        for (FloorDef.SpawnZone zone : def.spawns()) {
            if (zone.id().startsWith("cut_")) {
                cut++;
                check(helper, AmemaruMod.id("ishikure_soldier").equals(zone.enemy()) && zone.route().size() >= 2,
                        "切り通しの見張り " + zone.id() + " が、巡回する石くれ兵ではありません");
            }
        }
        check(helper, cut == 2, "切り通しの見張りが2つではありません：" + cut);
        helper.succeed();
    }

    /** 日替わり：同じ日はいつも同じ。日がかわると、群れの場所と巡回の道が入れ替わる（20日の間に2通り以上）。 */
    @GameTest(template = EMPTY)
    public static void dailyVariantsRotate(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(1);
        check(helper, def != null, "1階の定義がありません");
        int rotating = 0;
        for (FloorDef.SpawnZone zone : def.spawns()) {
            if (zone.daily().isEmpty()) {
                continue;
            }
            rotating++;
            Set<String> seen = new HashSet<>();
            for (int day = 1; day <= 20; day++) {
                FloorDef.SpawnZone today = zone.forDay(day, def.number());
                check(helper, today.id().equals(zone.id()) && today.enemy().equals(zone.enemy()), zone.id() + " の日替わりで、名前か敵が変わりました");
                check(helper, today.equals(zone.forDay(day, def.number())), zone.id() + " の" + day + "日目が、呼ぶたびに違います");
                seen.add(today.center() + "|" + today.route() + "|" + today.groupMin() + "-" + today.groupMax());
            }
            check(helper, seen.size() >= 2, zone.id() + " が、20日の間ずっと同じ湧き方です");
        }
        check(helper, rotating >= 6, "日替わりの湧く所が少なすぎます：" + rotating);
        FloorRoute.Rescue rescue = def.features().route().rescues().get(0);
        Set<BlockPos> spots = new HashSet<>();
        for (int day = 1; day <= 20; day++) {
            BlockPos spot = FloorRoute.spotFor(rescue, day, def.number());
            check(helper, spot.equals(FloorRoute.spotFor(rescue, day, def.number())), "はぐれた子の出る所が、同じ日に違います");
            spots.add(spot);
        }
        check(helper, spots.size() >= 2, "はぐれた子の出る所が、20日の間ずっと同じです");
        check(helper, FloorRoute.dayIndex(3, 1, "x", 1) == 0 && FloorRoute.dayIndex(3, 1, "x", 0) == 0, "選ぶ数が1つ以下のとき0になりません");
        helper.succeed();
    }

    /** 休み処：打たれて3秒で戦いの外の回復が始まり（ふつうは8秒）、2倍。たき火のそば（半径の中・上下3ブロック）だけ。 */
    @GameTest(template = EMPTY)
    public static void restSpotRules(GameTestHelper helper) {
        check(helper, RouteService.quietTicksNeeded(true, 160L) == 60L && RouteService.quietTicksNeeded(false, 160L) == 160L,
                "休み処で、戦いの外の回復が3秒で始まりません");
        check(helper, RouteService.quietTicksNeeded(true, 40L) == 40L, "休み処で、もとの設定より遅くなりました");
        check(helper, RouteService.regenMultiplier(true, false) == FloorRoute.REST_REGEN && RouteService.regenMultiplier(true, true) == 1.0
                && RouteService.regenMultiplier(false, false) == 1.0, "休み処の回復の倍率が違います");
        FloorDef def = FloorDefs.byNumber(1);
        check(helper, def != null, "1階の定義がありません");
        FloorRoute.RestSpot fire = def.features().route().restSpots().get(0);
        Vec3 at = def.world(Vec3.atBottomCenterOf(fire.pos()));
        check(helper, RouteService.restSpotAt(def, at.add(1.5, 0.0, 1.5)) == fire, "たき火のそばが、休み処になりません");
        check(helper, RouteService.restSpotAt(def, at.add(fire.radius() + 1.0, 0.0, 0.0)) == null, "たき火から離れても、休み処のままです");
        check(helper, RouteService.restSpotAt(def, at.add(0.0, 6.0, 0.0)) == null, "たき火の真上の高い所が、休み処になっています");
        helper.succeed();
    }

    /** 草むら：背の高い草が集まった所の中だけ隠れられる（ぽつんと1本の草・ふつうの草では隠れない）。 */
    @GameTest(template = EMPTY)
    public static void tallGrassThicket(GameTestHelper helper) {
        check(helper, RouteService.tallGrass(Blocks.TALL_GRASS.defaultBlockState()) && RouteService.tallGrass(Blocks.LARGE_FERN.defaultBlockState())
                && !RouteService.tallGrass(Blocks.GRASS.defaultBlockState()), "背の高い草の見分けが違います");
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        // ぽつんと1本
        plant(level, base);
        check(helper, !RouteService.inThicket(level, base, base.above()), "ぽつんと1本の草の中で、隠れられます");
        // まわりに集める（3×3）
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                plant(level, base.offset(dx, 0, dz));
            }
        }
        check(helper, RouteService.inThicket(level, base, base.above()), "草むらの中で、隠れられません");
        check(helper, !RouteService.inThicket(level, base.offset(0, 0, 4), base.offset(0, 1, 4)), "草むらの外で、隠れられます");
        helper.succeed();
    }

    /** 群れの長：角の構えは、よろめき・削りで崩れてよろめく（受けるダメージが増える）。崩さないと打って終わる。壁にぶつかるとよろめく。 */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void herdLeaderHornStanceAndStone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef alpha = EnemyDefs.get(AmemaruMod.id("tsunomofu_alpha"));
        EnemyDef normal = EnemyDefs.get(AmemaruMod.id("tsunomofu"));
        check(helper, alpha != null && alpha.skills().containsKey("horn_stance") && alpha.skills().containsKey("charge"),
                "群れの長に、角の構えと突進がありません");
        check(helper, normal != null && !normal.skills().containsKey("horn_stance") && !normal.skills().containsKey("charge"),
                "ふつうのツノモフに、群れの長の技が入っています");
        FakePlayer player = fake(helper, "alpha");
        Vec3 toward = helper.absoluteVec(new Vec3(1.5, 1.0, 6.5));
        Tsunomofu staggerMe = leader(helper, new Vec3(0.0, 0.0, 0.0));
        Tsunomofu chipMe = leader(helper, new Vec3(6.0, 0.0, 0.0));
        Tsunomofu ignoreMe = leader(helper, new Vec3(-6.0, 0.0, 0.0));
        Tsunomofu wall = leader(helper, new Vec3(0.0, 0.0, -6.0));
        Tsunomofu plain = ModEntities.TSUNOMOFU.get().create(level);
        check(helper, plain != null, "ツノモフを作れません");
        Vec3 plainAt = helper.absoluteVec(new Vec3(4.5, 1.0, -4.5));
        plain.moveTo(plainAt.x, plainAt.y, plainAt.z, 0.0F, 0.0F);
        level.addFreshEntity(plain);
        helper.runAfterDelay(2, () -> {
            for (Tsunomofu mob : List.of(staggerMe, chipMe, ignoreMe)) {
                check(helper, mob.startHornStance(level, toward) && mob.hornStancing() && mob.stanceActive(), "群れの長が角の構えに入りません");
            }
            check(helper, !plain.startHornStance(level, toward), "ふつうのツノモフが、角の構えに入りました");
            // よろめき（盾撃・掌打など）
            staggerMe.addEffect(new MobEffectInstance(ModEffects.STAGGER.get(), 30, 0));
            // 削り（そばにひとりなら、最大HPの break_alone%）
            double needed = chipMe.stanceNeeded();
            check(helper, Math.abs(needed - chipMe.getEnemyMaxHp() * alpha.skills().get("horn_stance").param("break_alone", 0.0) / 100.0) < 1.0,
                    "ひとりのとき、崩すのに要る量が break_alone% ではありません：" + needed);
            chipMe.onDamagedBy(player, needed + 1.0);
            // 壁・立石
            check(helper, wall.onChargeEnded(true) > 0 && wall.staggered(), "群れの長が、壁にぶつかってもよろめきません");
            check(helper, plain.onChargeEnded(false) == 0 && !plain.staggered(), "壁にぶつからないのに、よろめきました");
        });
        helper.runAfterDelay(6, () -> {
            check(helper, !staggerMe.hornStancing() && staggerMe.staggered(), "よろめきを当てても、群れの長の構えが崩れません");
            check(helper, !chipMe.hornStancing() && chipMe.staggered(), "削っても、群れの長の構えが崩れません");
            check(helper, staggerMe.damageTakenMultiplier(player) > 1.0, "よろめいている群れの長の、受けるダメージが増えていません");
            check(helper, ignoreMe.hornStancing(), "何もしないのに、角の構えが早く終わりました");
        });
        int windup = alpha.skills().get("horn_stance").windupTicks();
        helper.runAfterDelay(windup + 8, () -> {
            check(helper, !ignoreMe.hornStancing() && !ignoreMe.staggered(), "崩さなかった構えが、打って終わりません");
            for (Tsunomofu mob : List.of(staggerMe, chipMe, ignoreMe, wall, plain)) {
                mob.discard();
            }
            helper.succeed();
        });
    }

    /** はぐれた子：叩かれず、だれも狙わない。柵に着くと、連れてきた人にごほうび（その日に1回だけ）。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void rescueKidRewardsOncePerDay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(1);
        check(helper, def != null, "1階の定義がありません");
        FloorRoute.Rescue rescue = def.features().route().rescues().get(0);
        FakePlayer player = fake(helper, "kid");
        PlayerData data = data(player);
        int day = 19;
        data.getStory().remove(RouteService.rewardFlag(def, rescue.id(), day));
        Tsunomofu kid = kid(helper, rescue.variant(), new Vec3(2.0, 0.0, 0.0));
        Tsunomofu again = kid(helper, rescue.variant(), new Vec3(-2.0, 0.0, 0.0));
        helper.runAfterDelay(2, () -> {
            check(helper, kid.isKid() && kid.isInvulnerable() && !kid.isAttackable(), "はぐれた子が、叩ける敵になっています");
            kid.setTarget(player);
            check(helper, kid.getTarget() == null, "はぐれた子が、人を狙いました");
            RouteService.onKidInteract(player, kid);
            check(helper, player.getUUID().equals(kid.leader()), "右クリックしても、はぐれた子がついてきません");
            int fluff = count(player, rescue.items().get(0).item());
            check(helper, RouteService.completeRescue(level, def, rescue, kid, player, day) == 1, "柵に着いても、ごほうびがもらえません");
            check(helper, data.getStory().has(RouteService.rewardFlag(def, rescue.id(), day)), "ごほうびの印が残りません");
            check(helper, count(player, rescue.items().get(0).item()) >= fluff + rescue.items().get(0).count(), "ごほうびの品が増えていません");
            check(helper, kid.isRemoved(), "柵に着いた子が、群れに帰りません");
            check(helper, RouteService.completeRescue(level, def, rescue, again, player, day) == 0, "同じ日に、2回ごほうびがもらえました");
            data.getStory().remove(RouteService.rewardFlag(def, rescue.id(), day));
            helper.succeed();
        });
    }

    /** 光を帯びた狼：だれも狙わない。傷つくと巣へ逃げる。倒した人におまけ（その日に1回だけ）。 */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void chaseWolfFleesAndRewards(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef def = FloorDefs.byNumber(1);
        check(helper, def != null, "1階の定義がありません");
        FloorRoute.Chase chase = def.features().route().chases().get(0);
        FakePlayer player = fake(helper, "wolf");
        PlayerData data = data(player);
        int day = 19;
        data.getStory().remove(RouteService.rewardFlag(def, chase.id(), day));
        KakekibaWolf wolf = ModEntities.KAKEKIBA_WOLF.get().create(level);
        check(helper, wolf != null, "欠け牙の狼を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        wolf.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        wolf.setVariant(chase.variant());
        wolf.setDen(BlockPos.containing(at.add(16.0, 0.0, 0.0)), chase.notice());
        level.addFreshEntity(wolf);
        helper.runAfterDelay(2, () -> {
            wolf.setTarget(player);
            check(helper, wolf.getTarget() == null, "光を帯びた狼が、人を狙いました");
            check(helper, !wolf.running(), "だれもいないのに、光を帯びた狼が逃げだしました");
            wolf.setEnemyHp(wolf.getEnemyMaxHp() * 0.9);
        });
        helper.runAfterDelay(8, () -> {
            check(helper, wolf.running(), "傷ついても、光を帯びた狼が巣へ逃げません");
            int shards = count(player, chase.items().get(0).item());
            check(helper, RouteService.completeChase(level, def, chase, wolf.position(), player, day) == 1, "追いついても、おまけがもらえません");
            check(helper, count(player, chase.items().get(0).item()) >= shards + chase.items().get(0).count(), "おまけの品が増えていません");
            check(helper, RouteService.completeChase(level, def, chase, wolf.position(), player, day) == 0, "同じ日に、2回おまけがもらえました");
            data.getStory().remove(RouteService.rewardFlag(def, chase.id(), day));
            wolf.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 道具

    /** 背の高い草を植える（下に草の土。まわりの形の更新で消えないよう、形の更新なし（UPDATE_KNOWN_SHAPE）で置く）。 */
    private static void plant(ServerLevel level, BlockPos pos) {
        int flags = net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), flags);
        level.setBlock(pos, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), flags);
        level.setBlock(pos.above(), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), flags);
    }

    private static Tsunomofu leader(GameTestHelper helper, Vec3 offset) {
        ServerLevel level = helper.getLevel();
        Tsunomofu mob = ModEntities.TSUNOMOFU.get().create(level);
        check(helper, mob != null, "ツノモフを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)).add(offset);
        mob.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        mob.setVariant(AmemaruMod.id("tsunomofu_alpha"));
        level.addFreshEntity(mob);
        return mob;
    }

    private static Tsunomofu kid(GameTestHelper helper, ResourceLocation variant, Vec3 offset) {
        ServerLevel level = helper.getLevel();
        Tsunomofu mob = ModEntities.TSUNOMOFU.get().create(level);
        check(helper, mob != null, "ツノモフを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)).add(offset);
        mob.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        mob.setVariant(variant);
        level.addFreshEntity(mob);
        return mob;
    }

    private static int count(FakePlayer player, ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                total += player.getInventory().getItem(i).getCount();
            }
        }
        return total;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am30r_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1130-route:" + name).getBytes(StandardCharsets.UTF_8));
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
