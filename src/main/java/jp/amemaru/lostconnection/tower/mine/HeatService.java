package jp.amemaru.lostconnection.tower.mine;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.HeatS2C;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 11階「灼熱の坑道」の熱（11月30日。Phase 0-A 9章の11階「熱ゲージ：熱い場所に長くいると動きが鈍るので、冷気の魔法や休憩所で
 * 冷やし合う」）【補完】。
 *
 * <ul>
 *   <li>熱い所（階の定義の {@code heat.zones}。溶岩の川・火喰いの巣・掘削機の墓場・大空洞）にいると、毎秒 {@code rate} たまる。
 *       ほかの所では毎秒 {@code fall} 冷める。冷える所（{@code heat.cool}。休み処の泉・選鉱場の詰所・大空洞の冷たい風穴）では
 *       毎秒 {@code rate} 冷める</li>
 *   <li>熱がしきい（{@code heat.slow}。50・75・100）をこえるほど、足が遅くなる（−10%・−20%・−30%）。熱はダメージを与えない
 *       （0-A のとおり「動きが鈍る」だけ）</li>
 *   <li>冷気の魔法（{@code heat.frost_skills}：ウィザードの氷結の流派の、氷の技）を使うと、使った人と、まわり
 *       {@code frost_radius} の仲間が {@code frost_skill} 冷める（冷やし合う）。パーティでない人は、その半分の近さまで</li>
 *   <li>ボス（掘削機兵）は、溶岩が満ちる間、大空洞の熱さを上げる（{@link #boostArena}）。大空洞の熱い所と冷たい風穴
 *       （{@code arena}）は、ボス戦の間だけ働く</li>
 *   <li>熱は、その階を出る・倒れる・ログアウトすると0に戻る。熱の帯は画面の下（{@code HeatS2C}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class HeatService {
    private static final UUID SLOW_ID = UUID.fromString("6f2b9d3e-0a6c-4c3b-9d0e-1b2c3d4e5f11");
    private static final String SLOW_NAME = "amemaru:mine_heat";
    /** 半秒ごとに数える。 */
    private static final int STEP = 10;
    private static final Map<UUID, Double> HEAT = new HashMap<>();
    private static final Map<UUID, Integer> TIER = new HashMap<>();
    /** 大空洞の熱さの倍率（階 → [倍率, この時刻まで]）。 */
    private static final Map<Integer, double[]> ARENA_BOOST = new HashMap<>();
    /** ボス戦の最中の階（大空洞の熱い所と冷たい風穴が働く）。 */
    private static final Map<Integer, Long> ARENA_ACTIVE = new HashMap<>();
    /** 自動テスト：毎 tick の熱の増減を止める人。 */
    private static final java.util.Set<UUID> FROZEN_FOR_TEST = new java.util.HashSet<>();

    private HeatService() {
    }

    // ================================================================ 読む

    /** その人の熱（0〜最大）。 */
    public static double heat(ServerPlayer player) {
        return HEAT.getOrDefault(player.getUUID(), 0.0);
    }

    /** 自動テスト・管理者：熱を決める。 */
    public static void setHeat(ServerPlayer player, double value) {
        FloorDef def = FloorDefs.floorAt(player.level(), player.position());
        FloorFeatures.Heat rules = def == null ? null : def.features().heat();
        double max = rules == null ? 100.0 : rules.max();
        HEAT.put(player.getUUID(), Math.max(0.0, Math.min(max, value)));
        apply(player, rules);
    }

    /**
     * 熱を足す（11階の敵の技：溶岩トカゲの溶岩の唾・火喰いコウモリの火の粉・ボスの炉など）。熱の決まりのない所（ほかの階・
     * 自動テストの場所）でも、最大100としてたまる（その階を出ると消える）。足した後の熱。
     */
    public static double addHeat(ServerPlayer player, double amount) {
        if (player.isCreative() || player.isSpectator() || amount == 0.0) {
            return heat(player);
        }
        FloorDef def = FloorDefs.floorAt(player.level(), player.position());
        FloorFeatures.Heat rules = def == null ? null : def.features().heat();
        double max = rules == null ? 100.0 : rules.max();
        if (amount > 0.0) {
            // 12月1日：熱に強いお守り（炎呑みの喉袋）は、たまる熱を減らす（冷えるのは変わらない）
            amount *= 1.0 - jp.amemaru.lostconnection.equipment.GearEffects.heatResist(player);
        }
        double after = Math.max(0.0, Math.min(max, heat(player) + amount));
        HEAT.put(player.getUUID(), after);
        apply(player, rules != null ? rules : DEFAULT);
        return after;
    }

    /** 熱の決まりのない所で使う決まり（自動テスト・ほかの階に連れ出した敵）：足の遅さは11階と同じ。 */
    static final FloorFeatures.Heat DEFAULT = new FloorFeatures.Heat(2.5, 2.0, 100.0, java.util.List.of(), java.util.List.of(),
            java.util.List.of(new double[]{50, 0.10}, new double[]{75, 0.20}, new double[]{100, 0.30}), 35.0, 8.0, java.util.List.of());

    /** 熱で足が遅くなる割合（0〜）。 */
    public static double slowFor(@Nullable FloorFeatures.Heat rules, double heat) {
        if (rules == null) {
            return 0.0;
        }
        double slow = 0.0;
        for (double[] step : rules.slow()) {
            if (heat >= step[0]) {
                slow = step[1];
            }
        }
        return slow;
    }

    /** 熱の段（0〜。しきいをいくつこえたか）。 */
    public static int tierFor(@Nullable FloorFeatures.Heat rules, double heat) {
        if (rules == null) {
            return 0;
        }
        int tier = 0;
        for (double[] step : rules.slow()) {
            if (heat >= step[0]) {
                tier++;
            }
        }
        return tier;
    }

    /**
     * 今いる所で、毎秒どれだけ熱がたまるか（負なら冷める）。熱い所は重なれば大きい方、冷える所が近ければ冷える方が勝つ。
     * {@code arenaActive}：大空洞のボス戦の最中か。{@code boost}：大空洞の熱さの倍率。
     */
    public static double rateAt(FloorDef def, FloorFeatures.Heat rules, Vec3 world, boolean arenaActive, double boost) {
        Vec3 origin = Vec3.atLowerCornerOf(def.origin());
        double cool = 0.0;
        for (FloorFeatures.CoolSpot spot : rules.cool()) {
            if (spot.arena() && !arenaActive) {
                continue;
            }
            Vec3 c = Vec3.atBottomCenterOf(def.world(spot.pos()));
            double dx = world.x - c.x;
            double dz = world.z - c.z;
            if (dx * dx + dz * dz <= spot.radius() * spot.radius() && Math.abs(world.y - c.y) < 4.0) {
                cool = Math.max(cool, spot.rate());
            }
        }
        if (cool > 0) {
            return -cool;
        }
        double hot = 0.0;
        for (FloorFeatures.HeatZone zone : rules.zones()) {
            if (zone.arena() && !arenaActive) {
                continue;
            }
            if (FloorFeatures.inside(zone.box(), world, origin)) {
                hot = Math.max(hot, zone.rate() * (zone.arena() ? boost : 1.0));
            }
        }
        return hot > 0 ? hot : -rules.fall();
    }

    // ================================================================ ボスから

    /** 大空洞のボス戦が始まった・続いている（毎 tick 呼ぶ必要はない。数秒ごとでよい）。 */
    public static void arenaActive(int floor, long untilTick) {
        ARENA_ACTIVE.put(floor, untilTick);
    }

    /** 溶岩が満ちる間、大空洞の熱さを上げる。 */
    public static void boostArena(int floor, double factor, long untilTick) {
        ARENA_BOOST.put(floor, new double[]{factor, untilTick});
    }

    /** スキルを使った：冷気の魔法（{@code heat.frost_skills}）なら、使った人と、まわりの人が冷める。 */
    public static void onSkillUsed(ServerPlayer caster, net.minecraft.resources.ResourceLocation skill) {
        FloorDef def = FloorDefs.floorAt(caster.level(), caster.position());
        FloorFeatures.Heat rules = def == null ? null : def.features().heat();
        if (rules == null || rules.frostSkill() <= 0 || !rules.frostSkills().contains(skill)) {
            return;
        }
        coolAround(caster, rules, null);
    }

    /**
     * 冷気の魔法：使った人と、まわり {@code frost_radius} の人が冷める（パーティでない人は、その半分の近さまで）。{@code among}：
     * 冷やせる人（null なら、その世界の人みな。自動テストは仮の人を渡す）。冷えたほかの人の数。
     */
    public static int coolAround(ServerPlayer caster, FloorFeatures.Heat rules, @Nullable java.util.Collection<ServerPlayer> among) {
        ServerLevel level = (ServerLevel) caster.level();
        int cooled = 0;
        java.util.Set<ServerPlayer> pool = new java.util.LinkedHashSet<>(among != null ? among : level.players());
        pool.add(caster);
        for (ServerPlayer player : pool) {
            double distance = player.distanceTo(caster);
            if (distance > rules.frostRadius()) {
                continue;
            }
            if (player != caster && !PartyService.sameParty(caster, player) && distance > rules.frostRadius() * 0.5) {
                continue;
            }
            double before = heat(player);
            if (before <= 0.0) {
                continue;
            }
            HEAT.put(player.getUUID(), Math.max(0.0, before - rules.frostSkill()));
            apply(player, rules);
            level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.4, 0.6, 0.4, 0.02);
            if (player != caster) {
                player.displayClientMessage(Component.translatable("message.amemaru.heat.cooled_by", caster.getDisplayName())
                        .withStyle(ChatFormatting.AQUA), true);
                cooled++;
            }
        }
        if (cooled > 0) {
            caster.displayClientMessage(Component.translatable("message.amemaru.heat.cooled_others", cooled).withStyle(ChatFormatting.AQUA), true);
        }
        return cooled;
    }

    // ================================================================ 毎 tick

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_TICK = Perf.key(HeatService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null || tower.getGameTime() % STEP != 0) {
            return;
        }
        long now = tower.getGameTime();
        for (ServerPlayer player : tower.players()) {
            tick(player, now);
        }
        // 塔にいない人の熱は消す
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() != tower && HEAT.containsKey(player.getUUID())) {
                clear(player);
            }
        }
    }

    private static void tick(ServerPlayer player, long now) {
        FloorDef def = FloorDefs.floorAt(player.level(), player.position());
        FloorFeatures.Heat rules = def == null ? null : def.features().heat();
        if (rules == null || player.isSpectator() || player.isCreative()) {
            if (HEAT.containsKey(player.getUUID())) {
                clear(player);
            }
            return;
        }
        // 自動テスト：熱を止めている人は、たまりも冷めもしない
        if (FROZEN_FOR_TEST.contains(player.getUUID())) {
            return;
        }
        Long active = ARENA_ACTIVE.get(def.number());
        boolean arena = active != null && now <= active;
        double[] boost = ARENA_BOOST.get(def.number());
        double factor = boost != null && now <= boost[1] ? boost[0] : 1.0;
        double rate = rateAt(def, rules, player.position(), arena, factor);
        if (rate > 0.0) {
            rate *= 1.0 - jp.amemaru.lostconnection.equipment.GearEffects.heatResist(player);
        }
        double before = heat(player);
        double after = Math.max(0.0, Math.min(rules.max(), before + rate * STEP / 20.0));
        if (after == before && before == 0.0) {
            return;
        }
        HEAT.put(player.getUUID(), after);
        int tierBefore = TIER.getOrDefault(player.getUUID(), 0);
        apply(player, rules);
        int tierAfter = TIER.getOrDefault(player.getUUID(), 0);
        if (tierAfter > tierBefore) {
            player.displayClientMessage(Component.translatable("message.amemaru.heat.tier_" + Math.min(3, tierAfter))
                    .withStyle(ChatFormatting.GOLD), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.8F, 0.7F);
        }
        if (after >= rules.max() * 0.5 && now % 40 == 0) {
            ((ServerLevel) player.level()).sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.9, player.getZ(), 2, 0.2, 0.1, 0.2,
                    0.01);
        }
        if (rate < 0 && before > 0 && after == 0.0) {
            player.displayClientMessage(Component.translatable("message.amemaru.heat.cool").withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** 熱に合わせて足の速さを決め、画面へ送る。 */
    private static void apply(ServerPlayer player, @Nullable FloorFeatures.Heat rules) {
        double value = heat(player);
        double slow = slowFor(rules, value);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            AttributeModifier current = speed.getModifier(SLOW_ID);
            if (slow <= 0.0) {
                if (current != null) {
                    speed.removeModifier(SLOW_ID);
                }
            } else if (current == null || Math.abs(current.getAmount() + slow) > 1.0e-6) {
                if (current != null) {
                    speed.removeModifier(SLOW_ID);
                }
                speed.addTransientModifier(new AttributeModifier(SLOW_ID, SLOW_NAME, -slow, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
        int tier = tierFor(rules, value);
        TIER.put(player.getUUID(), tier);
        ModNetwork.sendTo(player, new HeatS2C((float) value, (float) (rules == null ? 100.0 : rules.max()), tier, (float) slow));
    }

    /** 熱を0に戻す（階を出た・倒れた・ログアウト）。 */
    public static void clear(ServerPlayer player) {
        HEAT.remove(player.getUUID());
        TIER.remove(player.getUUID());
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(SLOW_ID) != null) {
            speed.removeModifier(SLOW_ID);
        }
        ModNetwork.sendTo(player, new HeatS2C(0.0F, 100.0F, 0, 0.0F));
    }

    /** 自動テスト：その人の熱を、毎 tick の増減から外す（{@code frozen} が false なら戻す）。 */
    public static void freezeForTest(ServerPlayer player, boolean frozen) {
        if (frozen) {
            FROZEN_FOR_TEST.add(player.getUUID());
        } else {
            FROZEN_FOR_TEST.remove(player.getUUID());
        }
    }

    /** 大空洞の熱い所・冷たい風穴が働いているか（ボス戦の間）。 */
    public static boolean isArenaActive(int floor, long now) {
        Long active = ARENA_ACTIVE.get(floor);
        return active != null && now <= active;
    }

    /** 大空洞の熱さの倍率（溶岩が満ちる間）。 */
    public static double arenaBoost(int floor, long now) {
        double[] boost = ARENA_BOOST.get(floor);
        return boost != null && now <= boost[1] ? boost[0] : 1.0;
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        HEAT.remove(event.getEntity().getUUID());
        TIER.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clear(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clear(player);
        }
    }
}
