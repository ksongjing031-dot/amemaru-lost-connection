package jp.amemaru.lostconnection.tower.throne;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.enemy.boss.SharedBlow;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 10階「忘却の玉座」の温もりの灯と、氷像（11月30日。Phase 0-A 10章の女王の第2段階「3人を氷像にする。放っておくと砕けてダウンするので、
 * 「温もりの灯」を運んで溶かす（運ぶ人は遅くなるので護衛が要る）」）【補完】。中ボス「侍従長」の凍てつく抱擁（予習）も同じしくみ。
 *
 * <ul>
 *   <li>氷像（{@link #encase}）：動けず、攻撃もスキルも使えない。青い氷の塊に包まれる（見た目はブロックの表示）。
 *       決まった秒で<b>砕ける</b>：女王の氷像はダウン（起こしてもらえる）、侍従長の氷像は最大HPの45%を受けて凍える</li>
 *   <li>温もりの灯の台を右クリックすると、温もりの灯を手に取る（1つまで）。持っている間は足が {@link #CARRY_SLOW} だけ遅く、
 *       走れず、まわりの敵に狙われやすい。{@link #LANTERN_SECONDS} 秒で燃えつきる。階の外へは持ち出せない</li>
 *   <li>灯を持って氷像のそば（{@link #THAW_RANGE}）に {@link #THAW_TICKS} tick 立つと、氷が溶ける（灯は使い切る）</li>
 *   <li>ボスの技で氷を割る（{@link #breakFree}）：女王の氷槍が氷像に当たると氷が割れる。出られるが、最大HPの一部を受ける
 *       （溶かすか、割らせるか。前の段階での選び方は、女王の第3段階に残る）</li>
 *   <li>終わり方（溶けた・砕けた・割れた）は {@link #consumeEnd} で読める（女王が数える）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class WarmthService {
    public static final String MADE_TAG = "amemaru_made";
    /** 温もりの灯が燃えつきるまで。 */
    public static final int LANTERN_SECONDS = 60;
    /** 運ぶ人の足の遅さ（6階の熱の結晶と同じ）。 */
    public static final double CARRY_SLOW = -0.35;
    /** 氷像のそばと見る距離。 */
    public static final double THAW_RANGE = 2.4;
    /** 溶かすのにかかる時間（1.5秒）。 */
    public static final int THAW_TICKS = 30;
    private static final double CARRY_THREAT = 6.0;
    private static final UUID SLOW_ID = UUID.fromString("8c2e4f6a-1b3d-4e5f-9a7c-0d2b4f6e8a13");
    /** 氷の塊の表示（ブロックの表示）の印。 */
    private static final String STATUE_TAG = "amemaru_ice_statue";
    private static final int STEP = 5;

    /** 氷像の終わり方。 */
    public enum End { THAWED, SHATTERED, BROKEN, RELEASED }

    private record Encase(long started, long until, boolean down, double shatter, @Nullable UUID display, int thaw) {
        Encase withThaw(int value) {
            return new Encase(started, until, down, shatter, display, value);
        }
    }

    private static final Map<UUID, Encase> ENCASED = new HashMap<>();
    private static final Map<UUID, End> ENDED = new HashMap<>();
    /** 自動テストの人（サーバーの人の一覧にいない）の氷像を、見失わないように覚えておく。 */
    private static final Map<UUID, java.lang.ref.WeakReference<ServerPlayer>> FAKES = new HashMap<>();

    private WarmthService() {
    }

    public static Item lanternItem() {
        return ModItems.MANIFEST.get("warmth_lantern").get();
    }

    // ================================================================ 氷像

    /** 氷像になっているか。 */
    public static boolean encased(Player player) {
        return ENCASED.containsKey(player.getUUID());
    }

    /** 氷像が砕けるまでの残り（tick。氷像でなければ 0）。 */
    public static int ticksLeft(Player player, long now) {
        Encase e = ENCASED.get(player.getUUID());
        return e == null ? 0 : (int) Math.max(0, e.until() - now);
    }

    /** 溶かしかけの進み（0〜1）。 */
    public static double thawProgress(Player player) {
        Encase e = ENCASED.get(player.getUUID());
        return e == null ? 0.0 : Math.min(1.0, e.thaw() / (double) THAW_TICKS);
    }

    /**
     * 氷像にする。{@code ticks} で砕ける。{@code down}：砕けたらダウン（女王）。でなければ最大HPの45%を受ける（侍従長）。
     * もう氷像なら何もしない（false）。
     */
    public static boolean encase(ServerPlayer player, int ticks, boolean down) {
        return encase(player, ticks, down, 0.45);
    }

    /** 氷像にする（{@code shatter}：砕けたときに受ける最大HPの割合。{@code down} のときは使わない）。 */
    public static boolean encase(ServerPlayer player, int ticks, boolean down, double shatter) {
        if (!player.isAlive() || player.isSpectator() || player.isCreative() || DownHandler.isDown(player) || encased(player)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        UUID display = spawnIce(level, player);
        ENCASED.put(player.getUUID(), new Encase(now, now + Math.max(20, ticks), down, shatter, display, 0));
        if (player instanceof net.minecraftforge.common.util.FakePlayer) {
            FAKES.put(player.getUUID(), new java.lang.ref.WeakReference<>(player));
        }
        ENDED.remove(player.getUUID());
        freeze(player);
        player.stopUsingItem();
        player.setSprinting(false);
        jp.amemaru.lostconnection.player.PlayerDataCapability.get(player).ifPresent(data ->
                jp.amemaru.lostconnection.job.SkillService.cancelCast(player, data, false));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.6F, 0.6F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 1.4F, 0.5F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
        int seconds = Math.max(1, ticks / 20);
        player.displayClientMessage(Component.translatable("message.amemaru.warmth.encased_self", seconds)
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
        for (ServerPlayer other : level.players()) {
            if (other != player && other.distanceTo(player) < 64.0) {
                other.displayClientMessage(Component.translatable("message.amemaru.warmth.encased_other", player.getDisplayName(), seconds)
                        .withStyle(ChatFormatting.AQUA), false);
            }
        }
        return true;
    }

    private static void freeze(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(ModEffects.FROZEN.get(), 30, 0, false, false, true));
        player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
        player.hurtMarked = true;
    }

    /** 温もりの灯で溶けた（管理者・自動テストからも）。溶けたら true。 */
    public static boolean thaw(ServerPlayer player, @Nullable ServerPlayer by) {
        Encase e = ENCASED.remove(player.getUUID());
        if (e == null) {
            return false;
        }
        finish(player, e, End.THAWED);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.4F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 1.2F);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.5, 0.8, 0.5, 0.03);
        level.sendParticles(ParticleTypes.FALLING_WATER, player.getX(), player.getY() + 1.6, player.getZ(), 20, 0.4, 0.5, 0.4, 0.0);
        player.displayClientMessage(Component.translatable("message.amemaru.warmth.thawed_self", by == null ? Component.literal("")
                : by.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
        if (by != null && by != player) {
            by.displayClientMessage(Component.translatable("message.amemaru.warmth.thawed_by", player.getDisplayName())
                    .withStyle(ChatFormatting.GOLD), false);
        }
        return true;
    }

    /**
     * ボスの技で氷が割れた（女王の氷槍が氷像に当たった）：出られるが、最大HPの {@code fraction} を受ける。割れたら true。
     */
    public static boolean breakFree(ServerPlayer player, double fraction) {
        Encase e = ENCASED.remove(player.getUUID());
        if (e == null) {
            return false;
        }
        finish(player, e, End.BROKEN);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.8F, 0.7F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), player.getX(),
                player.getY() + 1.0, player.getZ(), 60, 0.5, 0.9, 0.5, 0.15);
        SharedBlow.hit(player, fraction);
        jp.amemaru.lostconnection.combat.PlayerColdService.chill(player, 1, 80);
        player.displayClientMessage(Component.translatable("message.amemaru.warmth.broken_self").withStyle(ChatFormatting.YELLOW), false);
        return true;
    }

    /** 戦いが終わった・管理者：氷像を解く（何も受けない）。 */
    public static void release(ServerPlayer player) {
        Encase e = ENCASED.remove(player.getUUID());
        if (e != null) {
            finish(player, e, End.RELEASED);
        }
    }

    /** すべての氷像を解く（戦いの終わり）。 */
    public static void releaseAll(MinecraftServer server) {
        for (UUID id : new ArrayList<>(ENCASED.keySet())) {
            ServerPlayer player = owner(server, id);
            if (player != null) {
                release(player);
            } else {
                ENCASED.remove(id);
                FAKES.remove(id);
            }
        }
    }

    /** 氷像の終わり方を読む（読んだら消える。まだなら null）。 */
    @Nullable
    public static End consumeEnd(UUID id) {
        return ENDED.remove(id);
    }

    private static void finish(ServerPlayer player, Encase e, End end) {
        FAKES.remove(player.getUUID());
        ENDED.put(player.getUUID(), end);
        player.removeEffect(ModEffects.FROZEN.get());
        removeIce(player.serverLevel(), e.display());
    }

    /** 時間切れで砕けた。 */
    private static void shatter(ServerPlayer player, Encase e) {
        finish(player, e, End.SHATTERED);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.5F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), player.getX(),
                player.getY() + 1.0, player.getZ(), 80, 0.6, 1.0, 0.6, 0.2);
        for (ServerPlayer other : level.players()) {
            if (other.distanceTo(player) < 64.0) {
                other.displayClientMessage(Component.translatable("message.amemaru.warmth.shattered", player.getDisplayName())
                        .withStyle(ChatFormatting.RED), false);
            }
        }
        if (e.down()) {
            PlayerDataCapability.get(player).ifPresent(data -> DownHandler.goDown(player, data));
        } else {
            SharedBlow.hit(player, e.shatter());
            jp.amemaru.lostconnection.combat.PlayerColdService.chill(player, 2, 100);
        }
    }

    // ---- 氷の塊の見た目（ブロックの表示）

    @Nullable
    private static UUID spawnIce(ServerLevel level, ServerPlayer player) {
        try {
            Display.BlockDisplay display = EntityType.BLOCK_DISPLAY.create(level);
            if (display == null) {
                return null;
            }
            CompoundTag tag = new CompoundTag();
            CompoundTag state = new CompoundTag();
            state.putString("Name", "minecraft:blue_ice");
            tag.put("block_state", state);
            CompoundTag transform = new CompoundTag();
            transform.put("translation", floats(-0.5F, -0.05F, -0.5F));
            transform.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
            transform.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
            transform.put("scale", floats(1.0F, 2.1F, 1.0F));
            tag.put("transformation", transform);
            display.load(tag);
            display.moveTo(player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
            display.addTag(STATUE_TAG);
            level.addFreshEntity(display);
            return display.getUUID();
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.warn("[amemaru] Could not show the ice statue: {}", e.toString());
            return null;
        }
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) {
            list.add(FloatTag.valueOf(v));
        }
        return list;
    }

    private static void removeIce(ServerLevel level, @Nullable UUID display) {
        if (display == null) {
            return;
        }
        Entity entity = level.getEntity(display);
        if (entity != null) {
            entity.discard();
        }
    }

    /** 持ち主のいない氷の塊（サーバーが止まった間に残ったもの）は、読み込まれたら消す。 */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Display.BlockDisplay display)
                || !display.getTags().contains(STATUE_TAG)) {
            return;
        }
        for (Encase e : ENCASED.values()) {
            if (display.getUUID().equals(e.display())) {
                return;
            }
        }
        // 出したばかり（まだ記録の前）のものは、次の tick に見直す
        if (event.loadedFromDisk()) {
            event.setCanceled(true);
        }
    }

    // ================================================================ 温もりの灯

    /** 温もりの灯の台を右クリックした：灯を手に取る（1つまで）。 */
    public static void takeLantern(ServerPlayer player, int floor, String owner, BlockPos pos) {
        if (encased(player)) {
            return;
        }
        if (carrying(player)) {
            player.displayClientMessage(Component.translatable("message.amemaru.warmth.have").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ItemStack stack = lantern(player.level().getGameTime());
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8F, 1.2F);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
        player.displayClientMessage(Component.translatable("message.amemaru.warmth.taken", LANTERN_SECONDS).withStyle(ChatFormatting.GOLD), false);
    }

    /** ともしたばかりの温もりの灯（{@link #LANTERN_SECONDS} 秒で消える。管理者のコマンドからも）。 */
    public static ItemStack lantern(long now) {
        ItemStack stack = new ItemStack(lanternItem());
        stack.getOrCreateTag().putLong(MADE_TAG, now);
        return stack;
    }

    /** 温もりの灯を持っているか。 */
    public static boolean carrying(Player player) {
        Item item = lanternItem();
        if (player.getOffhandItem().is(item)) {
            return true;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return true;
            }
        }
        return false;
    }

    /** 温もりの灯を手（両手のどちらか）に持っているか（溶かせるのは手に持っている人）。 */
    public static boolean holding(Player player) {
        Item item = lanternItem();
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }

    private static void removeLanterns(Player player, int count) {
        Item item = lanternItem();
        int left = count;
        List<ItemStack> all = new ArrayList<>();
        all.add(player.getMainHandItem());
        all.add(player.getOffhandItem());
        all.addAll(player.getInventory().items);
        for (ItemStack stack : all) {
            if (left <= 0) {
                break;
            }
            if (stack.is(item)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
    }

    /** 運ぶ人の足が遅くなっているか（自動テスト用）。 */
    public static boolean slowed(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.getModifier(SLOW_ID) != null;
    }

    /** 1人分（{@link #STEP} tick ごと。second は1秒ごとの回）。自動テストからも呼ぶ。 */
    public static void carry(ServerPlayer player, long now, boolean second) {
        boolean has = carrying(player);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (!has) {
            if (speed != null && speed.getModifier(SLOW_ID) != null) {
                speed.removeModifier(SLOW_ID);
            }
            return;
        }
        ServerLevel tower = player.serverLevel();
        FloorDef here = player.level().dimension().equals(FloorDefs.TOWER) ? FloorDefs.floorAt(tower, player.position()) : null;
        FloorFeatures.MemoryLamps lamps = here == null ? null : here.features().memoryLamps();
        if (lamps == null || lamps.braziers().isEmpty()) {
            removeLanterns(player, 64);
            if (speed != null && speed.getModifier(SLOW_ID) != null) {
                speed.removeModifier(SLOW_ID);
            }
            player.displayClientMessage(Component.translatable("message.amemaru.warmth.out").withStyle(ChatFormatting.GRAY), false);
            return;
        }
        expire(player, now);
        if (!carrying(player)) {
            return;
        }
        if (speed != null && speed.getModifier(SLOW_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(SLOW_ID, "amemaru:carry_warmth", CARRY_SLOW,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        if (player.isSprinting()) {
            player.setSprinting(false);
        }
        tower.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.1, player.getZ(), 1, 0.2, 0.2, 0.2, 0.01);
        if (second) {
            for (AmemaruMob mob : tower.getEntitiesOfClass(AmemaruMob.class, player.getBoundingBox().inflate(16.0))) {
                if (!mob.isAlive() || mob instanceof AmemaruBoss) {
                    continue;
                }
                mob.addThreat(player, CARRY_THREAT);
            }
        }
    }

    private static void expire(ServerPlayer player, long now) {
        Item item = lanternItem();
        List<ItemStack> all = new ArrayList<>(player.getInventory().items);
        all.add(player.getOffhandItem());
        for (ItemStack stack : all) {
            if (!stack.is(item)) {
                continue;
            }
            CompoundTag tag = stack.getOrCreateTag();
            if (!tag.contains(MADE_TAG)) {
                tag.putLong(MADE_TAG, now);
            } else if (now - tag.getLong(MADE_TAG) > LANTERN_SECONDS * 20L) {
                stack.setCount(0);
                player.displayClientMessage(Component.translatable("message.amemaru.warmth.burnt").withStyle(ChatFormatting.GRAY), false);
                player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS,
                        0.6F, 1.2F);
            }
        }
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
    private static final Perf.Key PERF_TICK = Perf.key(WarmthService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % STEP != 3) {
            return;
        }
        boolean second = tick % 20 == 3;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            carry(player, player.level().getGameTime(), second);
        }
        tickStatues(server, STEP);
    }

    /** 氷像を見る（溶かす人・砕ける時）。自動テストからも呼ぶ。 */
    public static void tickStatues(MinecraftServer server, int ticks) {
        tickStatues(server, ticks, null);
    }

    /** 自動テストの人の氷像も見る（サーバーの人の一覧にいないので、覚えておいた人）。 */
    @Nullable
    private static ServerPlayer owner(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) {
            return player;
        }
        java.lang.ref.WeakReference<ServerPlayer> ref = FAKES.get(id);
        ServerPlayer fake = ref == null ? null : ref.get();
        return fake == null || fake.isRemoved() ? null : fake;
    }

    /**
     * 氷像を見る。{@code carriers}：温もりの灯を運ぶ人に、ワールドの人のほかに数える人（自動テストの人。null でよい）。
     */
    public static void tickStatues(MinecraftServer server, int ticks, @Nullable List<ServerPlayer> carriers) {
        Iterator<Map.Entry<UUID, Encase>> it = ENCASED.entrySet().iterator();
        List<ServerPlayer> shattered = new ArrayList<>();
        List<Encase> shatteredStates = new ArrayList<>();
        List<ServerPlayer[]> thawed = new ArrayList<>();
        while (it.hasNext()) {
            Map.Entry<UUID, Encase> entry = it.next();
            ServerPlayer player = owner(server, entry.getKey());
            Encase e = entry.getValue();
            if (player == null || !player.isAlive() || DownHandler.isDown(player)) {
                if (player != null) {
                    ENDED.put(player.getUUID(), End.RELEASED);
                    player.removeEffect(ModEffects.FROZEN.get());
                    removeIce(player.serverLevel(), e.display());
                }
                FAKES.remove(entry.getKey());
                it.remove();
                continue;
            }
            ServerLevel level = player.serverLevel();
            long now = level.getGameTime();
            freeze(player);
            if (e.display() != null && level.getEntity(e.display()) instanceof Display display) {
                display.teleportTo(player.getX(), player.getY(), player.getZ());
            }
            level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 2, 0.4, 0.8, 0.4, 0.0);
            // 温もりの灯を手に持った人が、そばにいる
            ServerPlayer carrier = null;
            List<ServerPlayer> pool = new ArrayList<>(level.players());
            if (carriers != null) {
                pool.addAll(carriers);
            }
            for (ServerPlayer other : pool) {
                if (other != player && other.level() == level && other.isAlive() && !other.isSpectator() && !encased(other)
                        && !DownHandler.isDown(other) && holding(other) && other.distanceTo(player) <= THAW_RANGE) {
                    carrier = other;
                    break;
                }
            }
            if (carrier != null) {
                int done = e.thaw() + ticks;
                if (done >= THAW_TICKS) {
                    thawed.add(new ServerPlayer[]{player, carrier});
                    continue;
                }
                entry.setValue(e.withThaw(done));
                level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.4 + done * 0.04, player.getZ(), 3, 0.35, 0.2, 0.35, 0.01);
                carrier.displayClientMessage(Component.translatable("message.amemaru.warmth.thawing", player.getDisplayName(),
                        Math.min(100, done * 100 / THAW_TICKS)).withStyle(ChatFormatting.GOLD), true);
            } else if (e.thaw() > 0) {
                entry.setValue(e.withThaw(0));
            }
            if (now >= e.until()) {
                it.remove();
                FAKES.remove(entry.getKey());
                shattered.add(player);
                shatteredStates.add(e);
            } else if ((e.until() - now) % 20 < ticks) {
                player.displayClientMessage(Component.translatable("message.amemaru.warmth.left", (e.until() - now + 19) / 20)
                        .withStyle(ChatFormatting.AQUA), true);
            }
        }
        for (ServerPlayer[] pair : thawed) {
            removeLanterns(pair[1], 1);
            thaw(pair[0], pair[1]);
        }
        for (int i = 0; i < shattered.size(); i++) {
            shatter(shattered.get(i), shatteredStates.get(i));
        }
    }

    // ================================================================ 氷像の間は、なにもできない

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && encased(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && encased(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && encased(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            release(player);
            ENDED.remove(player.getUUID());
        }
    }

    /** 自動テスト：すべて忘れる。 */
    public static void clearForTest() {
        ENCASED.clear();
        ENDED.clear();
        FAKES.clear();
    }
}
