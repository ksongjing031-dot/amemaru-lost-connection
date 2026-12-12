package jp.amemaru.lostconnection.tower;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.IshikureSoldier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 階の敵の湧く所（Phase 0-B 11章「敵の数：階ごと・区画ごとに、同時に出る数の上限をJSONで決める。人のいない階には敵を出さない」）。
 *
 * <ul>
 *   <li>湧く所ごとに、{@code activation} の中に人がいる間だけ、{@code respawn_seconds} ごとに {@code max} まで湧かせる（{@code group} の数ずつ）</li>
 *   <li>湧いた敵は保存しない（人が離れて区画が閉じたら消え、また人が来たら出し直す）。近くにだれもいなくなった敵は消す</li>
 *   <li>巡回の道（{@code route}）があれば、その道を回る（石くれ兵）</li>
 *   <li>湧く所は、見えている人の目の前を避ける（12ブロック以内に人がいる所には出さない）</li>
 *   <li>日替わり（11月30日）：湧く所に {@code daily} があれば、進行日ごとにその中の1つの湧き方になる</li>
 * </ul>
 */
public final class FloorSpawner {
    private static final double SAFE_DISTANCE = 12.0;
    private static final double DESPAWN_DISTANCE = 96.0;

    private final FloorDef floor;
    private final Map<String, List<UUID>> alive = new HashMap<>();
    private final Map<String, Long> nextSpawn = new HashMap<>();

    public FloorSpawner(FloorDef floor) {
        this.floor = floor;
    }

    /** 数秒ごとに呼ぶ。 */
    public void tick(ServerLevel level, List<ServerPlayer> onFloor) {
        long now = level.getGameTime();
        RandomSource random = level.getRandom();
        // 11月30日：日替わり（進行日ごとに、湧く所の場所・巡回の道・群れの数が入れ替わる。同じ日は誰にも同じ）
        int day = level.getServer() == null ? 1 : jp.amemaru.lostconnection.progression.ProgressionData.currentDay(level.getServer());
        for (FloorDef.SpawnZone base : floor.spawns()) {
            FloorDef.SpawnZone zone = base.forDay(day, floor.number());
            List<UUID> list = alive.computeIfAbsent(zone.id(), k -> new ArrayList<>());
            // いなくなった敵を数えない。だれも近くにいない敵は消す
            list.removeIf(id -> {
                Entity entity = level.getEntity(id);
                if (!(entity instanceof AmemaruMob mob) || !mob.isAlive()) {
                    return true;
                }
                if (!near(mob.position(), onFloor, DESPAWN_DISTANCE) && mob.getTarget() == null) {
                    mob.discard();
                    return true;
                }
                return false;
            });
            Vec3 center = floor.world(zone.center());
            if (!near(center, onFloor, zone.activation())) {
                continue;
            }
            if (list.size() >= zone.max() || now < nextSpawn.getOrDefault(zone.id(), 0L)) {
                continue;
            }
            // 11月30日：群れ長が倒れて群れが散っている間は、その敵を出さない（6階の道中）
            if (RouteService.scattered(level, floor, zone.enemy())) {
                continue;
            }
            int group = zone.groupMin() + (zone.groupMax() > zone.groupMin() ? random.nextInt(zone.groupMax() - zone.groupMin() + 1) : 0);
            group = Math.min(group, zone.max() - list.size());
            // 12月12日（Phase 9 その1）：塔の敵の総数の上限（設定 maxTowerEnemies）。届いている間は湧かせず、次の見回りでまた見る
            int allowed = TowerEnemyCap.allowance(TowerEnemyCap.count(level), TowerEnemyCap.cap(), group);
            if (allowed < group) {
                TowerEnemyCap.noteBlocked();
                if (allowed <= 0) {
                    continue;
                }
                group = allowed;
            }
            int spawned = 0;
            Vec3 groupCenter = null;
            for (int i = 0; i < group; i++) {
                Vec3 at = findSpot(level, zone, groupCenter, onFloor, random);
                if (at == null) {
                    break;
                }
                if (groupCenter == null) {
                    groupCenter = at;
                }
                AmemaruMob mob = spawn(level, zone, at, random);
                if (mob != null) {
                    list.add(mob.getUUID());
                    spawned++;
                }
            }
            TowerEnemyCap.noteSpawned(level, spawned);
            nextSpawn.put(zone.id(), now + zone.respawnSeconds() * 20L);
        }
    }

    private static boolean near(Vec3 pos, List<ServerPlayer> players, double range) {
        for (ServerPlayer player : players) {
            if (player.position().distanceToSqr(pos) < range * range) {
                return true;
            }
        }
        return false;
    }

    /** 湧かせる所（地面の上で、足もとと頭の所が空いていて、近くに人がいない所）。 */
    private Vec3 findSpot(ServerLevel level, FloorDef.SpawnZone zone, Vec3 groupCenter, List<ServerPlayer> players, RandomSource random) {
        for (int attempt = 0; attempt < 16; attempt++) {
            Vec3 base;
            double radius;
            if (groupCenter != null) {
                base = groupCenter;
                radius = 3.0;
            } else if (!zone.route().isEmpty()) {
                BlockPos point = zone.route().get(random.nextInt(zone.route().size()));
                base = floor.world(Vec3.atBottomCenterOf(point));
                radius = 2.0;
            } else {
                base = floor.world(zone.center());
                radius = zone.radius();
            }
            double a = random.nextDouble() * Math.PI * 2.0;
            double r = Math.sqrt(random.nextDouble()) * radius;
            int x = (int) Math.floor(base.x + Math.cos(a) * r);
            int z = (int) Math.floor(base.z + Math.sin(a) * r);
            if (!floor.contains(new Vec3(x + 0.5, base.y, z + 0.5))) {
                continue;
            }
            Integer y = zone.inWater() ? water(level, x, (int) Math.floor(base.y) + 4, z, 16)
                    : ground(level, x, (int) Math.floor(base.y) + 8, z, 20);
            if (y == null || y - base.y >= 3.0) {
                // 湧く所の高さより3つ以上高い所（遺跡の壁の上など）には出さない（11月22日）
                continue;
            }
            Vec3 at = new Vec3(x + 0.5, y, z + 0.5);
            if (groupCenter == null && near(at, players, SAFE_DISTANCE)) {
                continue;
            }
            return at;
        }
        return null;
    }

    /**
     * 上から下へ、立てる地面を探す（足もとの高さを返す）。足もとと頭の所は、草や花のような当たりのないものでもよい。
     * 木の葉の上・壁や塀の上には出さない（11月22日。北西の林の木の上に狼が出ないように）。
     */
    private static Integer ground(ServerLevel level, int x, int top, int z, int depth) {
        for (int y = top; y > top - depth; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            BlockState below = level.getBlockState(feet.below());
            if (below.is(net.minecraft.tags.BlockTags.LEAVES) || below.is(net.minecraft.tags.BlockTags.WALLS)
                    || below.is(net.minecraft.tags.BlockTags.FENCES)) {
                continue;
            }
            if (!below.isAir() && below.isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)
                    && passable(level, feet) && passable(level, feet.above()) && level.getFluidState(feet.below()).isEmpty()) {
                return y;
            }
        }
        return null;
    }

    /** 上から下へ、水の底を探す（足もとと頭の所が水で、その下が固い所。足もとの高さを返す）。Phase 8 その2：牙ナマズ。 */
    private static Integer water(ServerLevel level, int x, int top, int z, int depth) {
        for (int y = top; y > top - depth; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            BlockState below = level.getBlockState(feet.below());
            if (!below.isAir() && below.getFluidState().isEmpty() && below.isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)
                    && level.getFluidState(feet).is(net.minecraft.tags.FluidTags.WATER)
                    && level.getFluidState(feet.above()).is(net.minecraft.tags.FluidTags.WATER)
                    && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
                return y;
            }
        }
        return null;
    }

    private static boolean passable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty()
                && !(state.getBlock() instanceof FloorSealBlock);
    }

    private AmemaruMob spawn(ServerLevel level, FloorDef.SpawnZone zone, Vec3 at, RandomSource random) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(zone.enemy());
        if (type == null) {
            return null;
        }
        Entity entity = type.create(level);
        if (!(entity instanceof AmemaruMob mob)) {
            return null;
        }
        mob.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
        mob.setHome(BlockPos.containing(at));
        mob.setTransient(true);
        jp.amemaru.lostconnection.enemy.EnemyDef rare = null;
        if (zone.variant() != null) {
            // 11月30日：湧く所の個体（2階の灯を運ぶ迷い灯など）
            mob.setVariant(zone.variant());
        } else {
            // 12月5日：レアモンスター（まれに、同じ見た目の「きらめく」個体になる。ドロップなし・倒した時の経験値が高い）【補完】
            rare = rollRare(zone.enemy(), floor.number(), random);
            if (rare != null) {
                mob.setVariant(rare.id());
                mob.setGlowingTag(true);
            }
        }
        if (mob instanceof jp.amemaru.lostconnection.enemy.Patroller soldier && !zone.route().isEmpty()) {
            List<BlockPos> route = new ArrayList<>();
            for (BlockPos point : zone.route()) {
                route.add(floor.world(point));
            }
            soldier.setPatrol(route);
        }
        level.addFreshEntity(mob);
        if (rare != null) {
            announceRare(level, mob, rare);
        }
        return mob;
    }

    /** 12月5日：その階でその敵が湧くとき、代わりに出るレアモンスター（出なければ null。定義ごとに behavior.rare_chance の確率）。 */
    @javax.annotation.Nullable
    public static jp.amemaru.lostconnection.enemy.EnemyDef rollRare(net.minecraft.resources.ResourceLocation entity, int floorNumber,
                                                                   RandomSource random) {
        for (jp.amemaru.lostconnection.enemy.EnemyDef def : jp.amemaru.lostconnection.enemy.EnemyDefs.rareFor(entity, floorNumber)) {
            if (random.nextDouble() < def.behavior("rare_chance", 0.0)) {
                return def;
            }
        }
        return null;
    }

    /** 12月5日：レアモンスターが湧いたら、近く（48ブロック）の人の画面に知らせる（澄んだ音と、名前）。 */
    private static void announceRare(ServerLevel level, AmemaruMob mob, jp.amemaru.lostconnection.enemy.EnemyDef def) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(mob) <= 48.0 * 48.0) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.rare_enemy.near", def.name())
                        .withStyle(net.minecraft.ChatFormatting.GOLD), true);
                player.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.4F);
            }
        }
        jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru] rare enemy {} appeared on floor {}", def.id(), def.floor());
    }

    /** 湧いた敵をすべて消す（階を建て直したとき）。 */
    public void clear(ServerLevel level) {
        for (List<UUID> list : alive.values()) {
            for (UUID id : list) {
                Entity entity = level.getEntity(id);
                if (entity != null) {
                    entity.discard();
                }
            }
        }
        alive.clear();
        nextSpawn.clear();
    }

    /** 今いる数（管理者の確かめ用）。 */
    public int count() {
        int total = 0;
        for (List<UUID> list : alive.values()) {
            total += list.size();
        }
        return total;
    }
}
