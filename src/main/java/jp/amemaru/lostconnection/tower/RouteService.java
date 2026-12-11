package jp.amemaru.lostconnection.tower;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.KakekibaWolf;
import jp.amemaru.lostconnection.enemy.RescueKid;
import jp.amemaru.lostconnection.enemy.Tsunomofu;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 道中の仕組みの働き（11月30日。定義は {@link FloorRoute}）。{@link TowerService} の毎 tick から、10 tick ごとに呼ばれる
 * （人がいる階だけ）。
 *
 * <ul>
 *   <li>休み処：中にいる人を覚える（{@link #isResting}。回復は {@link jp.amemaru.lostconnection.player.VitalsService}）。
 *       入ったとき・2秒ごとに、悪い状態をほどく</li>
 *   <li>草むら：背の高い草の中にいる人を覚える（{@link #hideFactor}。敵が気づく距離は {@link AmemaruMob}）</li>
 *   <li>2つ目からの石板：近づくと一度だけ読む（右クリックは {@link TowerService}）</li>
 *   <li>救助と追跡のできごと：今日の場所に、人が近づいたら出す。柵に着いた・巣に着く前に倒したら、ごほうび（人ごとに1日1回）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class RouteService {
    /** 連れている子から、この距離より離れると、子ははぐれる。 */
    public static final double LOSE_DISTANCE = 24.0;
    /** ごほうびを分ける仲間の距離（連れてきた人・倒した人のそば）。 */
    public static final double SHARE_DISTANCE = 16.0;
    /** だれもこの距離にいなければ、できごとの敵を消す（また人が来たら出す）。 */
    private static final double DESPAWN_DISTANCE = 96.0;

    /** 今、休み処にいる人。 */
    private static final Set<UUID> RESTING = new HashSet<>();
    /** 草むらに身をひそめている人と、その階の倍率。 */
    private static final Map<UUID, Double> HIDING = new HashMap<>();
    /** 11月30日（3階「点検路を抜ける」）：時間つきのできごとを走っている人（階:名前・走りだした端）。 */
    private static final Map<UUID, TimedRun> RUNS = new HashMap<>();

    private record TimedRun(int floor, String id, int from) {
    }

    /** 11月30日（2階「獣道」）：霧が特に濃い所にいる人（入ったときに一度だけ、灯のことを知らせる）。 */
    private static final Set<UUID> IN_THICK_FOG = new HashSet<>();
    /** 2つ目からの石板を読んだ人（ログインの間だけ覚える。近づいたときに一度だけ出す）。 */
    private static final Map<UUID, Set<String>> TABLET_SEEN = new HashMap<>();
    /** できごとの様子（「階:名前」）。 */
    private static final Map<String, EventState> EVENTS = new HashMap<>();

    /** できごとの様子。 */
    static final class EventState {
        @Nullable
        UUID entity;
        @Nullable
        UUID leader;
        long respawnAt;
        int day = -1;
    }

    private RouteService() {
    }

    // ================================================================ 毎 tick

    /** 10 tick ごと（{@link TowerService}）。 */
    public static void tick(ServerLevel tower, Map<Integer, List<ServerPlayer>> byFloor, long now) {
        Set<UUID> resting = new HashSet<>();
        Map<UUID, Double> hiding = new HashMap<>();
        Set<UUID> fog = new HashSet<>();
        int day = ProgressionData.currentDay(tower.getServer());
        for (Map.Entry<Integer, List<ServerPlayer>> entry : byFloor.entrySet()) {
            FloorDef def = FloorDefs.byNumber(entry.getKey());
            if (def == null || !def.features().route().active()) {
                continue;
            }
            FloorRoute route = def.features().route();
            for (ServerPlayer player : entry.getValue()) {
                if (player.isSpectator()) {
                    continue;
                }
                FloorRoute.RestSpot rest = restSpotAt(def, player.position());
                if (rest != null) {
                    resting.add(player.getUUID());
                    rest(player, rest, !RESTING.contains(player.getUUID()), now);
                }
                if (route.hideInGrass() < 1.0 && inTallGrass(tower, player)) {
                    hiding.put(player.getUUID(), route.hideInGrass());
                    if (!HIDING.containsKey(player.getUUID())) {
                        player.displayClientMessage(Component.translatable("message.amemaru.route.hiding").withStyle(ChatFormatting.DARK_GREEN),
                                true);
                    }
                }
                readNearTablets(player, def, route);
                collectFragments(tower, player, def, route);
                if (inThickFog(def, player.position())) {
                    fog.add(player.getUUID());
                    if (!IN_THICK_FOG.contains(player.getUUID())) {
                        player.displayClientMessage(Component.translatable(def.features().environment() != null
                                && def.features().environment().lanternClears()
                                ? "message.amemaru.route.thick_fog_lantern" : "message.amemaru.route.thick_fog")
                                .withStyle(ChatFormatting.GRAY), true);
                    }
                }
            }
            for (FloorRoute.Rescue rescue : route.rescues()) {
                tickRescue(tower, def, rescue, entry.getValue(), day, now);
            }
            for (FloorRoute.Chase chase : route.chases()) {
                tickChase(tower, def, chase, entry.getValue(), day, now);
            }
            for (FloorRoute.Timed timed : route.timed()) {
                tickTimed(def, timed, entry.getValue(), day);
            }
            for (FloorRoute.Defense defense : route.defenses()) {
                tickDefense(tower, def, defense, now);
            }
        }
        RESTING.clear();
        RESTING.addAll(resting);
        HIDING.clear();
        HIDING.putAll(hiding);
        IN_THICK_FOG.clear();
        IN_THICK_FOG.addAll(fog);
    }

    /** 霧が特に濃い所（階の定義の {@code environment.thick_fog}）の中か。 */
    public static boolean inThickFog(FloorDef def, Vec3 pos) {
        if (def.features().environment() == null) {
            return false;
        }
        Vec3 local = pos.subtract(def.originVec());
        for (FloorFeatures.FogZone zone : def.features().environment().thickFog()) {
            if (zone.box().contains(local)) {
                return true;
            }
        }
        return false;
    }

    // ================================================================ 休み処

    /** 休み処の中にいるか（回復の仕組みから。10 tick ごとに入れ替わる）。 */
    public static boolean isResting(ServerPlayer player) {
        return RESTING.contains(player.getUUID());
    }

    /** その場所がある休み処（なければ null）。高さは、たき火の上下3ブロックまで。 */
    @Nullable
    public static FloorRoute.RestSpot restSpotAt(FloorDef def, Vec3 world) {
        for (FloorRoute.RestSpot spot : def.features().route().restSpots()) {
            Vec3 at = def.world(Vec3.atBottomCenterOf(spot.pos()));
            double dx = world.x - at.x;
            double dz = world.z - at.z;
            if (dx * dx + dz * dz <= spot.radius() * spot.radius() && Math.abs(world.y - at.y) <= 3.0) {
                return spot;
            }
        }
        return null;
    }

    private static void rest(ServerPlayer player, FloorRoute.RestSpot spot, boolean entered, long now) {
        if (entered) {
            player.displayClientMessage(Component.translatable("message.amemaru.route.rest", spot.name()).withStyle(ChatFormatting.GOLD), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    1.0F, 1.0F);
        }
        if ((entered || now % 40 == 0) && hasHarmful(player)) {
            // 悪い状態がほどける（清めと同じ。倒れて起きたあとの弱りは残す）
            jp.amemaru.lostconnection.job.HealService.cleanse(player, 0, null);
            if (player.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.4, 0.5, 0.4, 0.0);
            }
        }
    }

    private static boolean hasHarmful(ServerPlayer player) {
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (instance.getEffect().getCategory() == MobEffectCategory.HARMFUL
                    && instance.getEffect() != jp.amemaru.lostconnection.core.registry.ModEffects.WEAKENED.get()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 休み処の回復（{@link jp.amemaru.lostconnection.player.VitalsService} から）。{@code quietTicks}：最後に戦ってからの tick。
     * 戦いの外の回復が始まるまでの tick（休み処は {@link FloorRoute#REST_QUIET_SECONDS} 秒、ふつうは {@code normalQuiet}）。
     */
    public static long quietTicksNeeded(boolean resting, long normalQuiet) {
        return resting ? Math.min(normalQuiet, FloorRoute.REST_QUIET_SECONDS * 20L) : normalQuiet;
    }

    /** 休み処の回復の倍率（戦いの外だけ）。 */
    public static double regenMultiplier(boolean resting, boolean inCombat) {
        return resting && !inCombat ? FloorRoute.REST_REGEN : 1.0;
    }

    // ================================================================ 草むら

    /** 敵が気づく距離の倍率（草むらに身をひそめていれば、その階の hide_in_grass。ほかは 1.0）。 */
    public static double hideFactor(ServerPlayer player) {
        Double factor = HIDING.get(player.getUUID());
        return factor == null ? 1.0 : factor;
    }

    private static boolean inTallGrass(ServerLevel level, ServerPlayer player) {
        return inThicket(level, player.blockPosition(), BlockPos.containing(player.getEyePosition()));
    }

    /**
     * 草むらの中か：足もとか目の高さが背の高い草で、まわり8マスのうち4マス以上も背の高い草（ぽつんと1本の草では隠れない）。
     */
    public static boolean inThicket(net.minecraft.world.level.Level level, BlockPos feet, BlockPos eye) {
        if (!tallGrass(level.getBlockState(feet)) && !tallGrass(level.getBlockState(eye))) {
            return false;
        }
        BlockPos base = tallGrass(level.getBlockState(feet)) ? feet : eye;
        int around = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && (tallGrass(level.getBlockState(base.offset(dx, 0, dz)))
                        || tallGrass(level.getBlockState(base.offset(dx, -1, dz))))) {
                    around++;
                }
            }
        }
        return around >= 4;
    }

    /** 背の高い草むら（2つ重ねの草・大きなシダ）か。 */
    public static boolean tallGrass(BlockState state) {
        return state.is(Blocks.TALL_GRASS) || state.is(Blocks.LARGE_FERN);
    }

    // ================================================================ 2つ目からの石板

    private static void readNearTablets(ServerPlayer player, FloorDef def, FloorRoute route) {
        List<FloorDef.Tablet> tablets = route.tablets();
        for (int i = 0; i < tablets.size(); i++) {
            FloorDef.Tablet tablet = tablets.get(i);
            Vec3 at = def.world(Vec3.atCenterOf(tablet.pos()));
            if (player.position().distanceToSqr(at) <= 4.5 * 4.5
                    && TABLET_SEEN.computeIfAbsent(player.getUUID(), k -> new HashSet<>()).add(def.number() + ":" + i)) {
                TowerService.showTablet(player, def, tablet);
            }
        }
    }

    /** ログアウトした人の、石板を読んだ覚えを消す（{@link TowerService}）。 */
    public static void forget(UUID player) {
        TABLET_SEEN.remove(player);
        RESTING.remove(player);
        HIDING.remove(player);
        RUNS.remove(player);
        IN_THICK_FOG.remove(player);
        FRAME_TOLD.remove(player);
    }

    /**
     * サーバーが止まったら、覚えていることを全部消す。1人用で別のワールドを開いたとき、前のワールドのできごと
     * （出し直すまでの時間・その日の場所）を持ちこまない（ゲームの時間はワールドごとに違うので、持ちこむと何時間も出なくなる）。
     */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RESTING.clear();
        HIDING.clear();
        IN_THICK_FOG.clear();
        TABLET_SEEN.clear();
        EVENTS.clear();
        RUNS.clear();
        DEFENSES.clear();
        FRAME_TOLD.clear();
        ALARM_READY.clear();
        SCATTERED.clear();
    }

    // ================================================================ かけら（11月30日。4階の「欠けた壁画」から）

    /** かけらの足りない額の前に来たと知らせた人（離れると消す）。 */
    private static final Set<UUID> FRAME_TOLD = new HashSet<>();

    /** かけらを拾った印（人ごと。進行日が変わっても消えない）。 */
    public static ResourceLocation fragmentFlag(FloorDef def, int index) {
        return AmemaruMod.id("route/floor" + def.number() + "_fragment_" + index);
    }

    /** その人が拾ったかけらの数。 */
    public static int fragmentsFound(PlayerData data, FloorDef def) {
        FloorRoute.Fragments fragments = def.features().route().fragments();
        if (fragments == null) {
            return 0;
        }
        int found = 0;
        for (int i = 0; i < fragments.pieces().size(); i++) {
            found += data.getStory().has(fragmentFlag(def, i)) ? 1 : 0;
        }
        return found;
    }

    /** かけらの全文（かけらの文を、順につないだもの）。 */
    public static String fragmentsText(FloorRoute.Fragments fragments) {
        StringBuilder b = new StringBuilder();
        for (FloorRoute.Piece piece : fragments.pieces()) {
            if (b.length() > 0) {
                b.append('\n');
            }
            b.append(piece.text());
        }
        return b.toString();
    }

    /** かけらを渡す（まだ持っていなければ。拾ったかけらの文を出す）。渡したら true。 */
    public static boolean giveFragment(ServerPlayer player, FloorDef def, int index) {
        FloorRoute.Fragments fragments = def.features().route().fragments();
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (fragments == null || data == null || index < 0 || index >= fragments.pieces().size()
                || !data.getStory().add(fragmentFlag(def, index))) {
            return false;
        }
        int found = fragmentsFound(data, def);
        int total = fragments.pieces().size();
        String title = fragments.title() + "のかけら（" + found + "/" + total + "）";
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.ANCIENT, title, fragments.pieces().get(index).text(), 140));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                1.2F, 1.2F);
        player.displayClientMessage(Component.translatable(found >= total ? "message.amemaru.route.fragment_all" : "message.amemaru.route.fragment",
                fragments.title(), found, total).withStyle(ChatFormatting.AQUA), false);
        AmemaruMod.LOGGER.info("[amemaru] {} found fragment {} on floor {} ({}/{})", player.getGameProfile().getName(), index, def.number(),
                found, total);
        return true;
    }

    /** かけらに近づくと拾う。まだのかけらは、その人にだけ光って見える。そろえて額の前に立つと、全文を読む。 */
    private static void collectFragments(ServerLevel level, ServerPlayer player, FloorDef def, FloorRoute route) {
        FloorRoute.Fragments fragments = route.fragments();
        if (fragments == null) {
            return;
        }
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        for (int i = 0; i < fragments.pieces().size(); i++) {
            BlockPos pos = fragments.pieces().get(i).pos();
            if (pos == null || data.getStory().has(fragmentFlag(def, i))) {
                continue;
            }
            Vec3 at = def.world(Vec3.atCenterOf(pos));
            double d = player.position().distanceTo(at);
            if (d <= 2.8) {
                giveFragment(player, def, i);
            } else if (d <= 28.0) {
                level.sendParticles(player, ParticleTypes.END_ROD, true, at.x, at.y + 0.4, at.z, 2, 0.25, 0.35, 0.25, 0.01);
            }
        }
        Vec3 frame = def.world(Vec3.atCenterOf(fragments.frame()));
        if (player.position().distanceTo(frame) > 4.0) {
            FRAME_TOLD.remove(player.getUUID());
            return;
        }
        int found = fragmentsFound(data, def);
        int total = fragments.pieces().size();
        if (found >= total) {
            if (TABLET_SEEN.computeIfAbsent(player.getUUID(), k -> new HashSet<>()).add(def.number() + ":fragments")) {
                TowerService.showTablet(player, def, new FloorDef.Tablet(fragments.frame(), fragments.title(), fragmentsText(fragments)));
            }
        } else if (FRAME_TOLD.add(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.amemaru.route.fragment_missing", fragments.title(), found, total)
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ================================================================ 警報の区画（11月30日。5階から）

    /** 警報の区画の、次に鳴らせる時（階:名前 → ゲームの時）。 */
    private static final Map<String, Long> ALARM_READY = new HashMap<>();

    /**
     * 監視眼に人が見つかった（{@link jp.amemaru.lostconnection.enemy.altar.Watcher#spot}。見て見つけたときだけ）。その人が警報の区画の
     * 中で、見つけた目が区画の {@code by} の敵なら、警報を鳴らし、人にいちばん近い出る所から敵を駆けつけさせる。鳴らした区画の数を返す
     * （自動テストからも。{@code by} を見ないときは {@code watcher} を null に）。
     */
    public static int onSpotted(ServerLevel level, ServerPlayer player, @Nullable AmemaruMob watcher) {
        FloorDef def = FloorDefs.floorAt(level, player.position());
        if (def == null) {
            return 0;
        }
        int rang = 0;
        long now = level.getGameTime();
        for (FloorRoute.Alarm alarm : def.features().route().alarms()) {
            if (!FloorFeatures.inside(alarm.box(), player.position(), def.originVec())) {
                continue;
            }
            if (watcher != null && !alarm.by().isEmpty() && (watcher.def() == null || !alarm.by().contains(watcher.def().id()))) {
                continue;
            }
            String key = key(def, alarm.id());
            if (now < ALARM_READY.getOrDefault(key, Long.MIN_VALUE)) {
                continue;
            }
            ALARM_READY.put(key, now + alarm.cooldownSeconds() * 20L);
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(alarm.enemy());
            // 見つかった人に近い出る所から（区画が広いので、遠くの出る所からは来ない）
            List<BlockPos> points = new ArrayList<>(alarm.spawns());
            Vec3 at = player.position();
            points.sort(java.util.Comparator.comparingDouble(p -> def.world(p).distToCenterSqr(at)));
            for (BlockPos local : points.subList(0, Math.min(alarm.points(), points.size()))) {
                BlockPos spot = def.world(local);
                for (int k = 0; k < alarm.count() && type != null; k++) {
                    Entity entity = type.create(level);
                    if (!(entity instanceof AmemaruMob mob)) {
                        if (entity != null) {
                            entity.discard();
                        }
                        continue;
                    }
                    mob.moveTo(spot.getX() + 0.5 + k * 0.8, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
                    mob.setHome(spot);
                    mob.setTransient(true);
                    level.addFreshEntity(mob);
                    mob.addThreat(player, 2.0);
                    level.sendParticles(ParticleTypes.POOF, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 12, 0.4, 0.6, 0.4, 0.02);
                }
            }
            Vec3 center = def.originVec().add(alarm.box().getCenter());
            Component text = alarm.text().isEmpty()
                    ? Component.translatable("message.amemaru.route.alarm", alarm.name(), player.getDisplayName())
                    : Component.literal(alarm.text().replace("%s", player.getGameProfile().getName()));
            for (ServerPlayer p : playersNear(level, center, 96.0)) {
                p.sendSystemMessage(text.copy().withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.0F, 1.4F);
            AmemaruMod.LOGGER.info("[amemaru] Route alarm {} on floor {} rang for {}", alarm.id(), def.number(), player.getGameProfile().getName());
            rang++;
        }
        return rang;
    }

    /** 自動テスト：警報の区画の、次に鳴らせる時を忘れる。 */
    public static void resetAlarms() {
        ALARM_READY.clear();
    }

    // ================================================================ 群れが散る（11月30日。6階から）

    /** 群れが散っている間（階の番号 → ゲームの時）。 */
    private static final Map<Integer, Long> SCATTERED = new HashMap<>();

    /**
     * 名のある魔物が倒れた（{@link AmemaruMob#die}）。階の {@code route.scatter} の守り手なら、階の群れの敵を逃げ去らせ、決まった秒数の間、
     * その敵の湧く所から出さない。逃げ去った数を返す（散らなかったら -1）。
     */
    public static int onGuardianDied(ServerLevel level, AmemaruMob mob, String guardianId) {
        FloorDef def = FloorDefs.floorAt(level, mob.position());
        if (def == null) {
            return -1;
        }
        FloorRoute.Scatter scatter = def.features().route().scatter();
        if (scatter == null || !scatter.guardian().equals(guardianId)) {
            return -1;
        }
        SCATTERED.put(def.number(), level.getGameTime() + scatter.seconds() * 20L);
        int fled = 0;
        Vec3 center = def.originVec().add(def.sizeX() / 2.0, 0.0, def.sizeZ() / 2.0);
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(def.originVec(),
                def.originVec().add(def.sizeX(), def.sizeY(), def.sizeZ()));
        for (AmemaruMob other : level.getEntitiesOfClass(AmemaruMob.class, box)) {
            if (other == mob || !other.isAlive() || other.guardianId() != null) {
                continue;
            }
            ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(other.getType());
            if (!scatter.enemy().equals(type)) {
                continue;
            }
            level.sendParticles(ParticleTypes.POOF, other.getX(), other.getY() + 0.6, other.getZ(), 10, 0.4, 0.4, 0.4, 0.02);
            other.discard();
            fled++;
        }
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 3.0F, 0.7F);
        Component text = scatter.text().isEmpty() ? Component.translatable("message.amemaru.route.scatter", scatter.seconds() / 60)
                : Component.literal(scatter.text());
        for (ServerPlayer player : level.players()) {
            if (def.contains(player.position())) {
                player.sendSystemMessage(text.copy().withStyle(ChatFormatting.AQUA));
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] Pack scattered on floor {} ({} fled, {} s) around {}", def.number(), fled, scatter.seconds(), center);
        return fled;
    }

    /** その階で、その敵の群れが散っている間か（湧く所から出さない）。 */
    public static boolean scattered(ServerLevel level, FloorDef def, ResourceLocation enemy) {
        FloorRoute.Scatter scatter = def.features().route().scatter();
        if (scatter == null || !scatter.enemy().equals(enemy)) {
            return false;
        }
        Long until = SCATTERED.get(def.number());
        return until != null && level.getGameTime() < until;
    }

    /** 自動テスト：群れが散っているのを忘れる。 */
    public static void resetScatter() {
        SCATTERED.clear();
    }

    // ================================================================ 防衛のできごと（11月30日。4階から）

    /** 防衛のできごとの様子（階:名前ごと）。 */
    private static final Map<String, DefenseState> DEFENSES = new HashMap<>();

    /** 防衛のできごとの様子（自動テストからも読む）。 */
    public static final class DefenseState {
        long startedAt;
        double hp;
        final boolean offered;
        final double scale;
        final List<UUID> spawned = new ArrayList<>();
        final List<ServerPlayer> joined = new ArrayList<>();
        int wavesDone;
        int calls;
        long endedAt = -1L;
        boolean succeeded;

        DefenseState(long startedAt, double hp, boolean offered, double scale) {
            this.startedAt = startedAt;
            this.hp = hp;
            this.offered = offered;
            this.scale = scale;
        }

        public boolean running() {
            return endedAt < 0L;
        }

        public boolean succeeded() {
            return succeeded;
        }

        public double hp() {
            return hp;
        }

        public boolean offered() {
            return offered;
        }

        public int spawnedCount() {
            return spawned.size();
        }

        public List<UUID> spawned() {
            return List.copyOf(spawned);
        }

        /** 自動テスト：始まってからの時を進める（tick）。 */
        public void testElapse(long ticks) {
            startedAt -= ticks;
        }
    }

    @Nullable
    public static DefenseState defenseState(FloorDef def, String id) {
        return DEFENSES.get(key(def, id));
    }

    /**
     * 祭壇を右クリックしたとき：防衛のできごとを始める。12月7日：祭壇のそばの、ほかの仕掛け（ブロックエンティティのあるブロック：
     * 18階の誓いの碑の、欠片をはめる所など）の右クリックは横取りしない（18階は碑そのものが祭壇なので、下の2つのはめる所を
     * 右クリックすると、欠片がはまらずに防衛のできごとが始まっていた）。祭壇のブロックそのものは、いつも祭壇として数える。
     */
    @SubscribeEvent
    public static void onRightClickAltar(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND
                || !(player.level() instanceof ServerLevel level) || !level.dimension().equals(FloorDefs.TOWER)) {
            return;
        }
        FloorDef def = FloorDefs.floorAt(level, player.position());
        if (def == null) {
            return;
        }
        BlockPos at = event.getPos();
        for (FloorRoute.Defense defense : def.features().route().defenses()) {
            BlockPos altar = def.world(defense.altar());
            if (at.distSqr(altar) <= 2.5 * 2.5 && (at.equals(altar) || level.getBlockEntity(at) == null)) {
                startDefense(level, def, defense, player);
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                return;
            }
        }
    }

    /** 防衛のできごとを始める（祭壇の右クリック・管理者・自動テスト）。始まったら true。 */
    public static boolean startDefense(ServerLevel level, FloorDef def, FloorRoute.Defense defense, @Nullable ServerPlayer by) {
        String key = key(def, defense.id());
        DefenseState state = DEFENSES.get(key);
        long now = level.getGameTime();
        if (state != null && state.running()) {
            if (by != null) {
                by.displayClientMessage(Component.translatable("message.amemaru.route.defense_running", defense.name()).withStyle(ChatFormatting.GRAY),
                        true);
            }
            return false;
        }
        if (state != null && now < state.endedAt + defense.cooldownSeconds() * 20L) {
            if (by != null) {
                long left = (state.endedAt + defense.cooldownSeconds() * 20L - now + 19L) / 20L;
                by.displayClientMessage(Component.translatable("message.amemaru.route.defense_rest", defense.name(), left)
                        .withStyle(ChatFormatting.GRAY), true);
            }
            return false;
        }
        Vec3 altar = def.world(Vec3.atCenterOf(defense.altar()));
        List<ServerPlayer> near = playersNear(level, altar, defense.radius());
        if (by != null && !near.contains(by)) {
            near.add(by);
        }
        // 人数で敵の数を変える（ひとりは半分・2人は4分の3・3人から全部）【補完】
        double scale = Math.min(1.0, 0.5 + 0.25 * Math.max(0, near.size() - 1));
        boolean offered = false;
        if (by != null && defense.offering() != null) {
            ItemStack held = by.getMainHandItem();
            if (!held.isEmpty() && defense.offering().equals(ForgeRegistries.ITEMS.getKey(held.getItem()))) {
                held.shrink(1);
                offered = true;
            }
        }
        DefenseState started = new DefenseState(now, defense.hp(), offered, scale);
        started.joined.addAll(near);
        DEFENSES.put(key, started);
        for (ServerPlayer p : near) {
            p.displayClientMessage((defense.start().isEmpty()
                    ? Component.translatable("message.amemaru.route.defense_start", defense.name(), defense.seconds())
                    : Component.literal(defense.start().replace("%s", Integer.toString(defense.seconds()))))
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            if (offered) {
                p.sendSystemMessage(Component.translatable("message.amemaru.route.defense_offered", defense.name()).withStyle(ChatFormatting.AQUA));
            }
        }
        level.playSound(null, altar.x, altar.y, altar.z, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2.0F, 0.8F);
        level.sendParticles(ParticleTypes.END_ROD, altar.x, altar.y + 1.0, altar.z, 40, 0.8, 1.2, 0.8, 0.05);
        AmemaruMod.LOGGER.info("[amemaru] Route defense {} started on floor {} ({} player(s), offered={})", defense.id(), def.number(),
                near.size(), offered);
        return true;
    }

    private static List<ServerPlayer> playersNear(ServerLevel level, Vec3 at, double radius) {
        List<ServerPlayer> list = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && p.position().distanceTo(at) <= radius) {
                list.add(p);
            }
        }
        return list;
    }

    /** 10 tick ごと：敵の組を出し、祭壇へ向かわせ、祭壇のすり減りを数える。持ちこたえた・すり切れた・だれもいなくなったら終わり。自動テストからも。 */
    public static void tickDefense(ServerLevel level, FloorDef def, FloorRoute.Defense defense, long now) {
        DefenseState state = DEFENSES.get(key(def, defense.id()));
        if (state == null || !state.running()) {
            return;
        }
        state.calls++;
        int elapsed = (int) ((now - state.startedAt) / 20L);
        BlockPos altarPos = def.world(defense.altar());
        Vec3 altar = Vec3.atCenterOf(altarPos);
        while (state.wavesDone < defense.waves().size() && defense.waves().get(state.wavesDone).at() <= elapsed) {
            spawnWave(level, def, defense, defense.waves().get(state.wavesDone), state);
            state.wavesDone++;
        }
        for (ServerPlayer p : playersNear(level, altar, defense.radius())) {
            if (!state.joined.contains(p)) {
                state.joined.add(p);
            }
        }
        int near = 0;
        for (UUID id : state.spawned) {
            Entity entity = level.getEntity(id);
            if (!(entity instanceof AmemaruMob mob) || !mob.isAlive()) {
                continue;
            }
            Vec3 rel = mob.position().subtract(altar).multiply(1.0, 0.0, 1.0);
            double d = rel.length();
            if (d <= defense.reach()) {
                near++;
            } else if (mob.getTarget() == null && state.calls % 2 == 0) {
                // 祭壇のふちへ向かう（人に狙いを変えたら、人と戦う）
                Vec3 to = d < 1.0E-3 ? altar : altar.add(rel.normalize().scale(Math.max(1.5, defense.reach() - 2.5)));
                mob.getNavigation().moveTo(to.x, mob.getY(), to.z, 1.0);
            }
        }
        // 10 tick ごとに呼ばれる：毎秒のすり減りの半分ずつ
        state.hp -= near * defense.wear() * 0.5;
        if (near > 0 && state.calls % 2 == 0) {
            level.sendParticles(ParticleTypes.CRIT, altar.x, altar.y + 0.5, altar.z, 8 * near, 0.6, 0.6, 0.6, 0.1);
            level.playSound(null, altar.x, altar.y, altar.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.2F, 0.6F);
        }
        if (state.calls % 2 == 0) {
            int left = Math.max(0, defense.seconds() - elapsed);
            int pct = (int) Math.max(0, Math.ceil(state.hp * 100.0 / defense.hp()));
            for (ServerPlayer p : playersNear(level, altar, defense.radius() + 16.0)) {
                p.displayClientMessage(Component.translatable("message.amemaru.route.defense_status", defense.name(), left, pct)
                        .withStyle(pct <= 30 ? ChatFormatting.RED : ChatFormatting.GOLD), true);
            }
        }
        if (state.hp <= 0.0) {
            finishDefense(level, def, defense, state, false, now);
        } else if (elapsed >= defense.seconds()) {
            finishDefense(level, def, defense, state, true, now);
        } else if (playersNear(level, altar, defense.radius() * 2.0).isEmpty() && state.joined.stream().noneMatch(
                p -> p.isAlive() && p.level() == level && p.position().distanceTo(altar) <= defense.radius() * 2.0)) {
            // だれもいなくなった
            finishDefense(level, def, defense, state, false, now);
        }
    }

    private static void spawnWave(ServerLevel level, FloorDef def, FloorRoute.Defense defense, FloorRoute.Wave wave, DefenseState state) {
        int count = Math.max(1, (int) Math.ceil(wave.count() * state.scale));
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(wave.enemy());
        BlockPos home = def.world(defense.altar());
        for (int k = 0; k < count && type != null; k++) {
            BlockPos spot = def.world(defense.spawns().get((state.wavesDone + k) % defense.spawns().size()));
            Entity entity = type.create(level);
            if (!(entity instanceof AmemaruMob mob)) {
                if (entity != null) {
                    entity.discard();
                }
                continue;
            }
            mob.moveTo(spot.getX() + 0.5 + (k % 2) * 0.8, spot.getY() + (mob.isNoGravity() ? 1.0 : 0.0), spot.getZ() + 0.5, level.random.nextFloat() * 360.0F,
                    0.0F);
            // 帰る所を祭壇に（ひもで、祭壇の方へ戻る）
            mob.setHome(home);
            mob.setTransient(true);
            level.addFreshEntity(mob);
            state.spawned.add(mob.getUUID());
            level.sendParticles(ParticleTypes.POOF, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 12, 0.4, 0.6, 0.4, 0.02);
        }
    }

    private static void finishDefense(ServerLevel level, FloorDef def, FloorRoute.Defense defense, DefenseState state, boolean success, long now) {
        state.endedAt = now;
        state.succeeded = success;
        for (UUID id : state.spawned) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                entity.discard();
            }
        }
        state.spawned.clear();
        Vec3 altar = def.world(Vec3.atCenterOf(defense.altar()));
        int day = ProgressionData.currentDay(level.getServer());
        List<FloorRoute.Reward> items = new ArrayList<>();
        for (FloorRoute.Reward reward : defense.items()) {
            items.add(state.offered ? new FloorRoute.Reward(reward.item(), Math.min(64, reward.count() * 2)) : reward);
        }
        int rewarded = 0;
        for (ServerPlayer p : state.joined) {
            if (!p.isAlive() || p.level() != level || p.position().distanceTo(altar) > defense.radius() * 2.0) {
                continue;
            }
            if (!success) {
                p.displayClientMessage((defense.failed().isEmpty()
                        ? Component.translatable("message.amemaru.route.defense_failed", defense.name())
                        : Component.literal(defense.failed().replace("%s", defense.name()))).withStyle(ChatFormatting.GRAY), true);
            } else if (reward(p, def, defense.id(), day, defense.exp() * (state.offered ? 2 : 1), items)) {
                rewarded++;
                p.displayClientMessage(chaseText(defense.done(), "message.amemaru.route.defense_done", defense.name())
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            } else {
                p.displayClientMessage(Component.translatable("message.amemaru.route.defense_again", defense.name()).withStyle(ChatFormatting.GRAY),
                        true);
            }
        }
        if (success) {
            level.sendParticles(ParticleTypes.END_ROD, altar.x, altar.y + 1.0, altar.z, 60, 1.0, 1.5, 1.0, 0.08);
            level.playSound(null, altar.x, altar.y, altar.z, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.4F, 1.2F);
        } else {
            level.sendParticles(ParticleTypes.SMOKE, altar.x, altar.y + 1.0, altar.z, 30, 0.8, 1.0, 0.8, 0.02);
            level.playSound(null, altar.x, altar.y, altar.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.4F, 0.6F);
        }
        AmemaruMod.LOGGER.info("[amemaru] Route defense {} ended on floor {}: {} (rewarded {})", defense.id(), def.number(),
                success ? "held" : "failed", rewarded);
    }

    /** 自動テスト：防衛のできごとを止めて忘れる（残った敵は消す）。 */
    public static void clearDefense(ServerLevel level, FloorDef def, String id) {
        DefenseState state = DEFENSES.remove(key(def, id));
        if (state != null) {
            for (UUID uuid : state.spawned) {
                Entity entity = level.getEntity(uuid);
                if (entity != null) {
                    entity.discard();
                }
            }
        }
    }

    // ================================================================ 時間つきのできごと（11月30日。3階から）

    /**
     * 水門が開いている間に、片方の端の箱に入ると走りだし（残りの秒を知らせる）、もう片方の端の箱に着くとごほうび（人ごとに1日1回）。
     * 水門が閉じた（水が戻った）ら、走っていた人はしくじり（水門が、通路の中の人を外へ押し戻す。{@code FloodgateService#close}）。
     * 自動テストからも呼ぶ。
     */
    public static void tickTimed(FloorDef def, FloorRoute.Timed timed, List<ServerPlayer> players, int day) {
        net.minecraft.server.MinecraftServer server = players.isEmpty() ? null : players.get(0).server;
        if (server == null) {
            return;
        }
        boolean open = jp.amemaru.lostconnection.tower.waterway.FloodgateService.isOpen(server, def.number(), timed.gate());
        for (ServerPlayer player : players) {
            if (player.isSpectator()) {
                continue;
            }
            TimedRun run = RUNS.get(player.getUUID());
            if (run != null && (run.floor() != def.number() || !run.id().equals(timed.id()))) {
                continue;
            }
            if (!open) {
                if (run != null) {
                    RUNS.remove(player.getUUID());
                    player.displayClientMessage(chaseText(timed.failed(), "message.amemaru.route.timed_failed", timed.name())
                            .withStyle(ChatFormatting.GRAY), true);
                }
                continue;
            }
            int at = -1;
            for (int i = 0; i < timed.ends().size(); i++) {
                if (FloorFeatures.inside(timed.ends().get(i), player.position(), def.originVec())) {
                    at = i;
                }
            }
            if (at < 0) {
                continue;
            }
            if (run == null) {
                RUNS.put(player.getUUID(), new TimedRun(def.number(), timed.id(), at));
                long left = jp.amemaru.lostconnection.tower.waterway.FloodgateService.closingIn(server, def.number(), timed.gate()) / 20L;
                net.minecraft.network.chat.MutableComponent text = timed.start().isEmpty()
                        ? Component.translatable("message.amemaru.route.timed_start", left)
                        : Component.literal(timed.start().replace("%s", Long.toString(left)));
                player.displayClientMessage(text.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            } else if (run.from() != at) {
                RUNS.remove(player.getUUID());
                completeTimed(player, def, timed, day);
            }
        }
    }

    /** 時間つきのできごとを抜けた：ごほうび（人ごとに1日1回）。ごほうびを渡したら true。 */
    public static boolean completeTimed(ServerPlayer player, FloorDef def, FloorRoute.Timed timed, int day) {
        if (reward(player, def, timed.id(), day, timed.exp(), timed.items())) {
            player.displayClientMessage(chaseText(timed.done(), "message.amemaru.route.timed_done", timed.name())
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            if (player.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.6, 0.6, 0.6, 0.2);
            }
            AmemaruMod.LOGGER.info("[amemaru] Route event {} completed by {}", timed.id(), player.getGameProfile().getName());
            return true;
        }
        player.displayClientMessage(Component.translatable("message.amemaru.route.timed_again", timed.name()).withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    /** 自動テスト：その人が、時間つきのできごとを走っているか。 */
    public static boolean timedRunning(ServerPlayer player) {
        return RUNS.containsKey(player.getUUID());
    }

    // ================================================================ 救助のできごと

    private static String key(FloorDef def, String id) {
        return def.number() + ":" + id;
    }

    private static void tickRescue(ServerLevel level, FloorDef def, FloorRoute.Rescue rescue, List<ServerPlayer> players, int day,
                                   long now) {
        EventState state = EVENTS.computeIfAbsent(key(def, rescue.id()), k -> new EventState());
        Entity entity = state.entity == null ? null : level.getEntity(state.entity);
        // 11月30日：救助の子（1階のツノモフの子・2階の子ギツネ。RescueKid）
        AmemaruMob kid = entity instanceof AmemaruMob t && t instanceof RescueKid && t.isAlive() ? t : null;
        if (state.day != day) {
            // 日が変わった：今日の場所に出し直す
            if (kid != null && state.leader == null) {
                kid.discard();
                kid = null;
            }
            state.day = day;
            state.respawnAt = 0L;
        }
        if (kid == null) {
            state.entity = null;
            state.leader = null;
            if (now < state.respawnAt) {
                return;
            }
            BlockPos spot = def.world(FloorRoute.spotFor(rescue, day, def.number()));
            if (!anyNear(players, Vec3.atBottomCenterOf(spot), rescue.activation()) || !level.hasChunkAt(spot)) {
                return;
            }
            AmemaruMob spawned = spawnKid(level, rescue, spot);
            state.entity = spawned == null ? null : spawned.getUUID();
            return;
        }
        ServerPlayer leader = state.leader == null ? null : level.getServer().getPlayerList().getPlayer(state.leader);
        if (state.leader != null && (leader == null || leader.level() != level || !leader.isAlive() || leader.isSpectator()
                || leader.distanceTo(kid) > LOSE_DISTANCE)) {
            // はぐれた：その場で待つ（もう一度右クリックすれば、またついてくる）
            ((RescueKid) kid).setLeader(null);
            state.leader = null;
            if (leader != null) {
                leader.displayClientMessage(Component.translatable("message.amemaru.route.kid_lost", rescue.name()).withStyle(ChatFormatting.GRAY),
                        true);
            }
            leader = null;
        }
        if (FloorFeatures.inside(rescue.pen(), kid.position(), def.originVec())) {
            completeRescue(level, def, rescue, kid, leader, day);
            state.entity = null;
            state.leader = null;
            state.respawnAt = now + rescue.respawnSeconds() * 20L;
            return;
        }
        if (leader == null && !anyNear(players, kid.position(), DESPAWN_DISTANCE)) {
            kid.discard();
            state.entity = null;
        }
    }

    @Nullable
    private static AmemaruMob spawnKid(ServerLevel level, FloorRoute.Rescue rescue, BlockPos spot) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rescue.enemy());
        Entity entity = type == null ? null : type.create(level);
        if (!(entity instanceof AmemaruMob kid) || !(entity instanceof RescueKid)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        kid.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        kid.setHome(spot);
        kid.setTransient(true);
        kid.setVariant(rescue.variant());
        level.addFreshEntity(kid);
        AmemaruMod.LOGGER.info("[amemaru] Route event {} appeared at {}", rescue.id(), spot);
        return kid;
    }

    /** 子を右クリックした：その人についていく（{@link Tsunomofu#mobInteract}・子ギツネ）。 */
    public static void onKidInteract(ServerPlayer player, AmemaruMob kid) {
        if (!(kid instanceof RescueKid rescueKid)) {
            return;
        }
        for (Map.Entry<String, EventState> entry : EVENTS.entrySet()) {
            EventState state = entry.getValue();
            if (!kid.getUUID().equals(state.entity)) {
                continue;
            }
            FloorRoute.Rescue rescue = rescueOf(entry.getKey());
            state.leader = player.getUUID();
            rescueKid.setLeader(player.getUUID());
            kid.playAction("skill_alert");
            player.level().playSound(null, kid.getX(), kid.getY(), kid.getZ(), kidSound(kid), SoundSource.NEUTRAL, 1.0F, 1.8F);
            if (player.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HEART, kid.getX(), kid.getY() + kid.getBbHeight() + 0.3, kid.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
            }
            String name = rescue == null ? "" : rescue.name();
            player.displayClientMessage(chaseText(rescue == null ? "" : rescue.follow(), "message.amemaru.route.kid_follow", name)
                    .withStyle(ChatFormatting.GOLD), true);
            if (rescue != null && !rescue.hint().isEmpty()) {
                player.sendSystemMessage(Component.translatable("message.amemaru.route.kid_hint", name, rescue.hint())
                        .withStyle(ChatFormatting.YELLOW));
            }
            return;
        }
        // 管理者が出した子など、できごとの子でなければ、その人についていくだけ
        rescueKid.setLeader(player.getUUID());
    }

    @Nullable
    private static FloorRoute.Rescue rescueOf(String key) {
        int colon = key.indexOf(':');
        FloorDef def = colon < 0 ? null : FloorDefs.byNumber(Integer.parseInt(key.substring(0, colon)));
        if (def == null) {
            return null;
        }
        String id = key.substring(colon + 1);
        for (FloorRoute.Rescue rescue : def.features().route().rescues()) {
            if (rescue.id().equals(id)) {
                return rescue;
            }
        }
        return null;
    }

    /** 柵に着いた：連れてきた人と、そばの仲間にごほうび（人ごとに1日1回）。子は群れに帰る。 */
    public static int completeRescue(ServerLevel level, FloorDef def, FloorRoute.Rescue rescue, AmemaruMob kid, @Nullable ServerPlayer leader,
                                     int day) {
        List<ServerPlayer> receivers = new ArrayList<>();
        if (leader != null) {
            receivers.add(leader);
        }
        for (ServerPlayer player : level.players()) {
            if (player != leader && player.isAlive() && !player.isSpectator() && player.distanceTo(kid) <= SHARE_DISTANCE) {
                receivers.add(player);
            }
        }
        int rewarded = 0;
        for (ServerPlayer player : receivers) {
            if (reward(player, def, rescue.id(), day, rescue.exp(), rescue.items())) {
                rewarded++;
                player.displayClientMessage(chaseText(rescue.home(), "message.amemaru.route.kid_home", rescue.name())
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                if (!rescue.clue().isEmpty()) {
                    ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.TIP, "", rescue.clue(), 140));
                }
            } else {
                player.displayClientMessage(Component.translatable("message.amemaru.route.kid_home_again", rescue.name())
                        .withStyle(ChatFormatting.GRAY), true);
            }
        }
        level.sendParticles(ParticleTypes.HEART, kid.getX(), kid.getY() + kid.getBbHeight() + 0.3, kid.getZ(), 8, 0.6, 0.3, 0.6, 0.0);
        level.playSound(null, kid.getX(), kid.getY(), kid.getZ(), kidSound(kid), SoundSource.NEUTRAL, 1.2F, 1.6F);
        kid.discard();
        AmemaruMod.LOGGER.info("[amemaru] Route event {} completed (rewarded {})", rescue.id(), rewarded);
        return rewarded;
    }

    /** 子の鳴き声（ツノモフの子・子ギツネ）。 */
    private static net.minecraft.sounds.SoundEvent kidSound(AmemaruMob kid) {
        return kid instanceof Tsunomofu ? SoundEvents.GOAT_AMBIENT : SoundEvents.FOX_AMBIENT;
    }

    // ================================================================ 追跡のできごと

    private static void tickChase(ServerLevel level, FloorDef def, FloorRoute.Chase chase, List<ServerPlayer> players, int day, long now) {
        EventState state = EVENTS.computeIfAbsent(key(def, chase.id()), k -> new EventState());
        Entity entity = state.entity == null ? null : level.getEntity(state.entity);
        // 11月30日：巣へ逃げる敵（1階の光を帯びた狼・2階の灯を運ぶ迷い灯。DenRunner）
        AmemaruMob wolf = entity instanceof AmemaruMob w && w instanceof jp.amemaru.lostconnection.enemy.DenRunner && w.isAlive() ? w : null;
        if (state.day != day) {
            if (wolf != null) {
                wolf.discard();
                wolf = null;
            }
            state.day = day;
            state.respawnAt = 0L;
        }
        if (wolf == null) {
            state.entity = null;
            if (now < state.respawnAt) {
                return;
            }
            BlockPos spot = def.world(FloorRoute.spotFor(chase, day, def.number()));
            if (!anyNear(players, Vec3.atBottomCenterOf(spot), chase.activation()) || !level.hasChunkAt(spot)) {
                return;
            }
            AmemaruMob spawned = spawnWolf(level, def, chase, spot);
            state.entity = spawned == null ? null : spawned.getUUID();
            return;
        }
        BlockPos den = def.world(chase.den());
        if (wolf.position().distanceToSqr(Vec3.atBottomCenterOf(den)) <= 2.5 * 2.5) {
            // 巣に逃げこんだ
            level.sendParticles(ParticleTypes.END_ROD, wolf.getX(), wolf.getY() + 0.6, wolf.getZ(), 20, 0.5, 0.5, 0.5, 0.05);
            level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), wolf instanceof KakekibaWolf ? SoundEvents.WOLF_HOWL
                    : SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.0F, 1.5F);
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(wolf) <= 40.0) {
                    player.displayClientMessage(chaseText(chase.escaped(), "message.amemaru.route.wolf_escaped", chase.name())
                            .withStyle(ChatFormatting.GRAY), true);
                }
            }
            wolf.discard();
            state.entity = null;
            state.respawnAt = now + chase.respawnSeconds() * 20L;
            return;
        }
        if (!anyNear(players, wolf.position(), DESPAWN_DISTANCE)) {
            wolf.discard();
            state.entity = null;
        }
    }

    @Nullable
    private static AmemaruMob spawnWolf(ServerLevel level, FloorDef def, FloorRoute.Chase chase, BlockPos spot) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(chase.enemy());
        Entity entity = type == null ? null : type.create(level);
        if (!(entity instanceof AmemaruMob wolf) || !(entity instanceof jp.amemaru.lostconnection.enemy.DenRunner runner)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        // 飛ぶもの（迷い灯）は、少し浮かせて出す
        double lift = wolf.isNoGravity() ? 1.5 : 0.0;
        wolf.moveTo(spot.getX() + 0.5, spot.getY() + lift, spot.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        wolf.setHome(spot);
        wolf.setTransient(true);
        wolf.setVariant(chase.variant());
        runner.setDen(def.world(chase.den()), chase.notice());
        level.addFreshEntity(wolf);
        AmemaruMod.LOGGER.info("[amemaru] Route event {} appeared at {}", chase.id(), spot);
        return wolf;
    }

    /** 巣へ逃げる敵が、巣に着く前に倒れた（{@link KakekibaWolf#die}・迷い灯）：倒した人と、そばの仲間におまけ。 */
    public static void onChaseKilled(ServerLevel level, AmemaruMob wolf, DamageSource source) {
        FloorDef def = FloorDefs.floorAt(level, wolf.position());
        if (def == null) {
            return;
        }
        for (FloorRoute.Chase chase : def.features().route().chases()) {
            EventState state = EVENTS.get(key(def, chase.id()));
            if (state == null || !wolf.getUUID().equals(state.entity)) {
                continue;
            }
            ServerPlayer killer = source.getEntity() instanceof ServerPlayer p ? p : wolf.topThreat();
            completeChase(level, def, chase, wolf.position(), killer, ProgressionData.currentDay(level.getServer()));
            state.entity = null;
            state.respawnAt = level.getGameTime() + chase.respawnSeconds() * 20L;
            return;
        }
    }

    /** できごとのことば：階の定義にあればそれ（{@code %s} に名前）、なければ1階のことば（狼・ツノモフの子）。 */
    private static net.minecraft.network.chat.MutableComponent chaseText(String text, String fallbackKey, String name) {
        return text.isEmpty() ? Component.translatable(fallbackKey, name) : Component.literal(text.replace("%s", name));
    }

    /** 追いついた：倒した人と、そばの仲間にごほうび（人ごとに1日1回）。 */
    public static int completeChase(ServerLevel level, FloorDef def, FloorRoute.Chase chase, Vec3 at, @Nullable ServerPlayer killer, int day) {
        List<ServerPlayer> receivers = new ArrayList<>();
        if (killer != null) {
            receivers.add(killer);
        }
        for (ServerPlayer player : level.players()) {
            if (player != killer && player.isAlive() && !player.isSpectator() && player.position().distanceTo(at) <= SHARE_DISTANCE) {
                receivers.add(player);
            }
        }
        int rewarded = 0;
        for (ServerPlayer player : receivers) {
            if (reward(player, def, chase.id(), day, chase.exp(), chase.items())) {
                rewarded++;
                player.displayClientMessage(chaseText(chase.caught(), "message.amemaru.route.wolf_caught", chase.name())
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            }
            // 11月30日（4階）：かけらを抱えていた敵なら、かけらも（ずっと残る。1日1回のごほうびとは別）
            if (chase.fragment() >= 0) {
                giveFragment(player, def, chase.fragment());
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.6, at.z, 30, 0.6, 0.6, 0.6, 0.08);
        AmemaruMod.LOGGER.info("[amemaru] Route event {} completed (rewarded {})", chase.id(), rewarded);
        return rewarded;
    }

    // ================================================================ ごほうび

    /** その日のごほうびの印（人ごと。進行日ごとに別）。 */
    public static ResourceLocation rewardFlag(FloorDef def, String id, int day) {
        return AmemaruMod.id("route/floor" + def.number() + "_" + id + "_day" + day);
    }

    /** ごほうびを渡す（その日にまだもらっていなければ）。渡したら true。 */
    public static boolean reward(ServerPlayer player, FloorDef def, String id, int day, int exp, List<FloorRoute.Reward> items) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || !data.getStory().add(rewardFlag(def, id, day))) {
            return false;
        }
        if (exp > 0) {
            LevelService.addExp(player, data, exp, LevelService.ExpSource.GAMEPLAY);
        }
        for (FloorRoute.Reward reward : items) {
            Item item = ForgeRegistries.ITEMS.getValue(reward.item());
            if (item == null) {
                continue;
            }
            ItemStack stack = new ItemStack(item, reward.count());
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS,
                0.6F, 1.4F);
        return true;
    }

    // ================================================================ 管理者・自動テスト

    /** 今日のできごとの場所（管理者の {@code route status}）。 */
    public static List<String> status(ServerLevel level, FloorDef def) {
        int day = ProgressionData.currentDay(level.getServer());
        List<String> lines = new ArrayList<>();
        FloorRoute route = def.features().route();
        for (FloorRoute.Rescue rescue : route.rescues()) {
            EventState state = EVENTS.get(key(def, rescue.id()));
            Entity entity = state == null || state.entity == null ? null : level.getEntity(state.entity);
            lines.add(rescue.id() + " " + FloorRoute.spotFor(rescue, day, def.number()).toShortString()
                    + (entity != null && entity.isAlive() ? " 出ている" : " 出ていない"));
        }
        for (FloorRoute.Chase chase : route.chases()) {
            EventState state = EVENTS.get(key(def, chase.id()));
            Entity entity = state == null || state.entity == null ? null : level.getEntity(state.entity);
            lines.add(chase.id() + " " + FloorRoute.spotFor(chase, day, def.number()).toShortString()
                    + (entity != null && entity.isAlive() ? " 出ている" : " 出ていない"));
        }
        // 11月30日：時間つき（水門が開いているか・閉じるまでの秒）
        for (FloorRoute.Timed timed : route.timed()) {
            boolean open = jp.amemaru.lostconnection.tower.waterway.FloodgateService.isOpen(level.getServer(), def.number(), timed.gate());
            long left = jp.amemaru.lostconnection.tower.waterway.FloodgateService.closingIn(level.getServer(), def.number(), timed.gate());
            lines.add(timed.id() + " " + timed.gate() + (open ? " 開いている（あと" + Math.max(0L, left / 20L) + "秒）" : " 閉じている"));
        }
        // 11月30日：防衛（戦っているか・祭壇の残り）
        for (FloorRoute.Defense defense : route.defenses()) {
            DefenseState state = DEFENSES.get(key(def, defense.id()));
            lines.add(defense.id() + " " + (state == null ? "まだ" : state.running()
                    ? "戦っている（祭壇 " + (int) Math.ceil(state.hp * 100.0 / defense.hp()) + "%・敵 " + state.spawned.size() + "）"
                    : state.succeeded ? "持ちこたえた" : "すり切れた"));
        }
        for (FloorDef.SpawnZone zone : def.spawns()) {
            if (!zone.daily().isEmpty()) {
                lines.add(zone.id() + " " + (FloorRoute.dayIndex(day, def.number(), zone.id(), zone.daily().size()) + 1) + "/"
                        + zone.daily().size());
            }
        }
        return lines;
    }

    /** 管理者・CIの写真：できごとの敵を、今日の場所（または {@code at}）にすぐ出す。出せたら、その敵。 */
    @Nullable
    public static AmemaruMob spawnNow(ServerLevel level, FloorDef def, String id, @Nullable BlockPos at) {
        int day = ProgressionData.currentDay(level.getServer());
        for (FloorRoute.Rescue rescue : def.features().route().rescues()) {
            if (rescue.id().equals(id)) {
                EventState state = EVENTS.computeIfAbsent(key(def, id), k -> new EventState());
                discard(level, state);
                state.day = day;
                AmemaruMob kid = spawnKid(level, rescue, at != null ? at : def.world(FloorRoute.spotFor(rescue, day, def.number())));
                state.entity = kid == null ? null : kid.getUUID();
                return kid;
            }
        }
        for (FloorRoute.Chase chase : def.features().route().chases()) {
            if (chase.id().equals(id)) {
                EventState state = EVENTS.computeIfAbsent(key(def, id), k -> new EventState());
                discard(level, state);
                state.day = day;
                AmemaruMob wolf = spawnWolf(level, def, chase, at != null ? at : def.world(FloorRoute.spotFor(chase, day, def.number())));
                state.entity = wolf == null ? null : wolf.getUUID();
                return wolf;
            }
        }
        return null;
    }

    private static void discard(ServerLevel level, EventState state) {
        Entity old = state.entity == null ? null : level.getEntity(state.entity);
        if (old != null) {
            old.discard();
        }
        state.entity = null;
        state.leader = null;
        state.respawnAt = 0L;
    }

    /** 階を建て直したとき：できごとの敵を消して、はじめから。 */
    public static void clear(ServerLevel level, FloorDef def) {
        for (Map.Entry<String, EventState> entry : EVENTS.entrySet()) {
            if (entry.getKey().startsWith(def.number() + ":")) {
                discard(level, entry.getValue());
            }
        }
    }

    private static boolean anyNear(List<ServerPlayer> players, Vec3 at, double range) {
        for (ServerPlayer player : players) {
            if (!player.isSpectator() && player.position().distanceToSqr(at) <= range * range) {
                return true;
            }
        }
        return false;
    }
}
