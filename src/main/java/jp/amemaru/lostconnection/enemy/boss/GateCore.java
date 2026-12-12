package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.tower.core.CoreService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 守護領域の核（12月7日。19階のボス「守護領域の四門」。Phase 0-A 9章の19階「断絶・忘却・静寂・零化の4つの門の番人を、4つの隊が
 * 5分以内に倒す（サーバー全体の連携）」）【補完】。宙に浮かぶ黒い球のまわりを、四色の環が回る、古代の防衛機構の心臓。打てない。
 *
 * <ul>
 *   <li>戦いが始まると、4つの門の間（階の定義の {@code core.gates}）に、門の番人（{@link GateKeeper}）を呼ぶ。番人のHPと人数の補正は、
 *       参加者の4分の1（切り上げ）の人数で決める（4つの隊に分かれる）</li>
 *   <li>番人が膝をつくと、その門が開く。最初の門が開いてから、決まった秒（{@code core.window_seconds}。参加者の数で決まる。4人から5分）
 *       のうちに4つの門がすべて開くと、四門突破：核が砕け、ボスを倒したことになる（物語フラグ {@code ch4/core_gate}。場面 {@code core_gate}）</li>
 *   <li>間に合わなければ、膝をついた番人はみな立ち上がり（HPはもとに戻る）、門は閉じ直す。また最初の門から数え直す</li>
 *   <li>戦いの間、60秒ごとに、四門の環へ白の軍勢を3体送る（門の間にいない人が相手をする）</li>
 *   <li>核のHPの帯は、4つの番人の残りのHPの平均（膝をついた番人は0）。画面の上の「四門」の欄は {@code CoreService.setGateHud}</li>
 * </ul>
 */
public class GateCore extends AmemaruBoss {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> DATA_CRACKED =
            net.minecraft.network.syncher.SynchedEntityData.defineId(GateCore.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions[] DUST = {
            new DustParticleOptions(new Vector3f(1.0F, 0.3F, 0.26F), 1.6F),
            new DustParticleOptions(new Vector3f(0.95F, 0.97F, 1.0F), 1.6F),
            new DustParticleOptions(new Vector3f(0.55F, 0.66F, 0.95F), 1.6F),
            new DustParticleOptions(new Vector3f(0.35F, 0.35F, 0.4F), 1.6F)};

    /** 門ごとの番人（{@link GateKeeper#KIND_SEVER} などの順。いなければ null）。 */
    private final UUID[] keepers = new UUID[4];
    private final List<UUID> hosts = new ArrayList<>();
    /** 最初の門が開いた時刻（game time。開いていなければ -1）。 */
    private long firstOpen = -1;
    private int windowSeconds = 300;
    private int hostTicks;
    private boolean broken;
    @Nullable
    private List<ServerPlayer> testTargets;

    public GateCore(EntityType<? extends GateCore> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_CRACKED, false);
    }

    @Override
    public String assetName() {
        return "gate_core";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"awaken", "crack", "shatter"};
    }

    @Override
    protected void registerGoals() {
        // 動かない（宙に浮かんだまま）
    }

    @Override
    protected double defaultScale(EnemyDef def) {
        // 12月9日：後半のボスとして19階の分だけ大きく
        return BOSS_SCALE * lateFloorFactor(19);
    }

    @Override
    protected int phaseFor(double ratio) {
        return 1;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean partyAttackAllowed() {
        // 全員を狙う技は、門の番人がそれぞれ出す（核は出さない）
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // 管理者の /kill など
            return super.hurt(source, amount);
        }
        // 核は打てない（門の番人を倒す）
        if (!level().isClientSide() && source.getEntity() instanceof ServerPlayer player && tickCount % 10 == 0) {
            player.displayClientMessage(Component.translatable("boss.amemaru.gate_core.untouchable").withStyle(ChatFormatting.GRAY), true);
        }
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("cracked", entityData.get(DATA_CRACKED));
    }

    // ---------------------------------------------------------------- 階・門

    @Nullable
    private FloorDef floorDef() {
        BossRoom room = room();
        if (room != null) {
            return room.floor();
        }
        return level() instanceof ServerLevel ? FloorDefs.floorAt(level(), position()) : null;
    }

    @Nullable
    private FloorFeatures.Core coreDef() {
        FloorDef def = floorDef();
        return def == null ? null : def.features().core();
    }

    /** その門の番人（いなければ null）。 */
    @Nullable
    public GateKeeper keeper(int kind) {
        UUID id = keepers[kind];
        if (id == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        Entity e = level.getEntity(id);
        return e instanceof GateKeeper k && k.isAlive() && !k.isRemoved() ? k : null;
    }

    public List<GateKeeper> keepers() {
        List<GateKeeper> out = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            GateKeeper k = keeper(i);
            if (k != null) {
                out.add(k);
            }
        }
        return out;
    }

    /** 開いた門の数。 */
    public int openCount() {
        int n = 0;
        for (GateKeeper k : keepers()) {
            if (k.fallen()) {
                n++;
            }
        }
        return n;
    }

    /** 最初の門が開いてからの残りの tick（開いていなければ -1）。 */
    public long windowLeft() {
        if (firstOpen < 0) {
            return -1;
        }
        return Math.max(0L, firstOpen + windowSeconds * 20L - level().getGameTime());
    }

    public int windowSeconds() {
        return windowSeconds;
    }

    /** 自動テスト：最初の門が開いてからの残りを、{@code ticks} にする（開いていなければ何もしない）。 */
    public void testWindowLeft(int ticks) {
        if (firstOpen >= 0) {
            firstOpen = level().getGameTime() - windowSeconds * 20L + Math.max(0, ticks);
        }
    }

    public boolean broken() {
        return broken;
    }

    /** 戦いに加わっている人（自動テストでは決めた人）。 */
    private List<ServerPlayer> participants() {
        if (testTargets != null) {
            List<ServerPlayer> out = new ArrayList<>();
            for (ServerPlayer p : testTargets) {
                if (p.isAlive() && !p.isRemoved()) {
                    out.add(p);
                }
            }
            return out;
        }
        BossRoom room = room();
        return room == null ? List.of() : room.participants();
    }

    /** 自動テスト：部屋のないときに、戦っている人とみなす人たち（null で戻す）。 */
    public void testTargets(@Nullable List<ServerPlayer> players) {
        testTargets = players == null ? null : List.copyOf(players);
    }

    private boolean fighting() {
        BossRoom room = room();
        return room != null && room.fighting() && room.owns(this) || room == null && testTargets != null;
    }

    // ---------------------------------------------------------------- 戦いの始まり

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        startGates(level, participants);
        line("boss.amemaru.gate_core.line.start");
        tip("boss.amemaru.gate_core.tip.gates");
    }

    /** 4つの門の間に番人を呼ぶ（戦いの始まり。自動テストからも）。 */
    public void startGates(ServerLevel level, List<ServerPlayer> participants) {
        discardKeepers(level);
        discardHosts(level);
        broken = false;
        firstOpen = -1;
        entityData.set(DATA_CRACKED, false);
        hostTicks = 0;
        FloorDef def = floorDef();
        FloorFeatures.Core core = coreDef();
        int n = Math.max(1, participants.size());
        boolean solo = SoloTest.on() || n <= 1;
        windowSeconds = core == null ? 300 : core.windowFor(solo ? 1 : n);
        int per = (int) Math.ceil(n / 4.0);
        BossRoom room = room();
        double hp = 1.0;
        double attack = 1.0;
        double pace = 1.0;
        int enrage = 0;
        if (room != null) {
            FloorDef.Scaling scaling = room.def().scaling();
            // 12月12日：ボスのHPの倍率（設定の bossHpMultiplier。部屋のボスと同じ）
            hp = scaling.hpMultiplier(room.def().hpPerExtraPlayer(), per)
                    * jp.amemaru.lostconnection.core.config.ServerConfig.BOSS_HP_MULTIPLIER.get();
            attack = scaling.attackMultiplier(per);
            pace = scaling.pace(per);
            enrage = scaling.enrageSeconds();
            // ひとり挑戦の猶予（推奨レベルの上限より5以上高い人がひとりで挑むと、怒るまでが1.5倍。部屋のボスと同じ決まり）
            if (participants.size() == 1 && def != null) {
                int level0 = jp.amemaru.lostconnection.player.PlayerDataCapability.get(participants.get(0))
                        .map(jp.amemaru.lostconnection.player.PlayerData::getLevel).orElse(1);
                enrage = BossRoom.soloGraceEnrage(enrage, 1, level0, def.recommendedMax());
            }
        }
        if (def == null || core == null) {
            return;
        }
        for (int kind = 0; kind < 4; kind++) {
            FloorFeatures.Gate gate = core.gate(GateKeeper.GATE_IDS[kind]);
            if (gate == null) {
                continue;
            }
            GateKeeper keeper = GateKeeper.typeOf(kind).create(level);
            if (keeper == null) {
                continue;
            }
            Vec3 at = def.originVec().add(gate.center());
            float yaw = (float) (Math.toDegrees(Math.atan2(position().z - at.z, position().x - at.x)) - 90.0);
            keeper.moveTo(at.x, at.y, at.z, yaw, 0.0F);
            keeper.setYHeadRot(yaw);
            keeper.setHome(BlockPos.containing(at));
            keeper.setCore(this);
            keeper.setRoom(room);
            keeper.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
            level.addFreshEntity(keeper);
            keeper.setHpMultiplier(hp);
            keeper.setEnemyHp(keeper.getEnemyMaxHp());
            keeper.setFightScaling(attack, pace, enrage);
            if (testTargets != null) {
                keeper.testTargets(testTargets);
            }
            keeper.armCooldowns();
            keepers[kind] = keeper.getUUID();
            CoreService.setGateOpen(level, def, GateKeeper.GATE_IDS[kind], false);
            level.sendParticles(DUST[kind], at.x, at.y + 1.5, at.z, 80, 1.2, 1.6, 1.2, 0.02);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.5, at.z, 40, 1.0, 1.6, 1.0, 0.05);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
        playAction("awaken");
        for (ServerPlayer p : participants) {
            p.sendSystemMessage(Component.translatable("boss.amemaru.gate_core.started", windowSeconds / 60, per)
                    .withStyle(ChatFormatting.GOLD));
        }
        AmemaruMod.LOGGER.info("[amemaru] The four gates woke ({} player(s), {} per gate, window {}s, keeper hp x{})", n, per,
                windowSeconds, hp);
        updateHud(level);
    }

    /** 自動テスト：決めたHPの倍率と人数で番人を呼び直す。 */
    public void testStart(ServerLevel level, List<ServerPlayer> participants) {
        startGates(level, participants);
    }

    // ---------------------------------------------------------------- 門が開く・閉じる

    /** 番人が膝をついた（{@link GateKeeper#fall} から）。 */
    void onKeeperFell(ServerLevel level, GateKeeper keeper) {
        if (broken) {
            return;
        }
        if (firstOpen < 0) {
            firstOpen = level.getGameTime();
            entityData.set(DATA_CRACKED, true);
            playAction("crack");
        }
        int open = openCount();
        long left = windowLeft() / 20L;
        String gateName = Component.translatable("boss.amemaru.gate_core.gate." + keeper.gateId()).getString();
        for (ServerPlayer p : audience(level)) {
            p.sendSystemMessage(Component.translatable(open >= 4 ? "boss.amemaru.gate_core.opened_last" : "boss.amemaru.gate_core.opened",
                    gateName, open, left / 60, String.format(java.util.Locale.ROOT, "%02d", left % 60)).withStyle(ChatFormatting.GOLD));
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 3.0F, 0.6F + open * 0.15F);
        AmemaruMod.LOGGER.info("[amemaru] Gate {} opened ({}/4)", keeper.gateId(), open);
        if (open >= 4) {
            breakThrough(level);
        } else {
            updateHud(level);
        }
    }

    /** 決まった秒のうちに4つの門が開かなかった：膝をついた番人は立ち上がる（自動テストからも）。 */
    public void closeGates(ServerLevel level) {
        for (GateKeeper k : keepers()) {
            if (k.fallen()) {
                k.rise(level);
            }
        }
        firstOpen = -1;
        entityData.set(DATA_CRACKED, false);
        playAction("awaken");
        for (ServerPlayer p : audience(level)) {
            p.sendSystemMessage(Component.translatable("boss.amemaru.gate_core.closed").withStyle(ChatFormatting.RED));
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3.0F, 0.5F);
        AmemaruMod.LOGGER.info("[amemaru] The gates closed again (the window ran out)");
        updateHud(level);
    }

    /** 四門突破：核が砕ける（中枢の扉が開く・場面 core_gate・部屋の勝ち）。 */
    private void breakThrough(ServerLevel level) {
        broken = true;
        FloorDef def = floorDef();
        List<ServerPlayer> watchers = audience(level);
        playAction("shatter");
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 300, 3.0, 3.0, 3.0, 0.2);
        for (int kind = 0; kind < 4; kind++) {
            level.sendParticles(DUST[kind], getX(), getY() + 1.0, getZ(), 80, 2.5, 2.5, 2.5, 0.05);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 1.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
        for (GateKeeper k : keepers()) {
            k.perish(level);
        }
        discardHosts(level);
        AmemaruMod.LOGGER.info("[amemaru] The four gates broke through ({} watcher(s))", watchers.size());
        if (def != null) {
            CoreService.setGateHud(level.getServer(), def, null);
            CoreService.openCore(level.getServer());
            StoryEventManager.triggerZone(level.getServer(), def.number(), CoreService.ZONE_CORE_GATE, watchers);
        }
        // 部屋の勝ち（BossRoom.onBossDefeated）
        setEnemyHp(0.0);
        setHealth(0.0F);
        super.die(damageSources().generic());
    }

    @Override
    public void die(DamageSource source) {
        if (!broken && level() instanceof ServerLevel level && !isRemoved() && source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // 管理者が消した（/kill）：番人も消す。部屋の勝ちにはしない
            discardKeepers(level);
            discardHosts(level);
            setRoom(null);
        }
        super.die(source);
    }

    /** 自動テスト・管理者：すぐに四門を突破する（番人をみな膝をつかせる）。 */
    public void forceBreak(ServerLevel level) {
        for (GateKeeper k : keepers()) {
            if (!k.fallen()) {
                k.fall(level);
            }
        }
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide()) {
            if (random.nextInt(2) == 0) {
                double a = tickCount * 0.08 + random.nextDouble() * 0.4;
                for (int ring = 0; ring < 4; ring++) {
                    double r = 2.2 + ring * 0.5;
                    double b = a * (ring % 2 == 0 ? 1.0 : -1.0) + ring * Math.PI / 2.0;
                    level().addParticle(DUST[ring], getX() + Math.cos(b) * r, getY() + 1.0 + Math.sin(b * 0.5) * 0.6,
                            getZ() + Math.sin(b) * r, 0.0, 0.0, 0.0);
                }
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved() || broken) {
            return;
        }
        if (!fighting()) {
            if (hasKeepers() && tickCount % 20 == 0) {
                // 戦いが終わった（部屋がはじめからにした）のに番人が残っている
                discardKeepers(level);
                discardHosts(level);
                clearHud(level);
            }
            return;
        }
        if (firstOpen >= 0 && windowLeft() <= 0) {
            closeGates(level);
        }
        if (tickCount % 20 == 0) {
            reviveMissing(level);
            showBars(level);
            updateHud(level);
            updateBar();
        }
        tickHosts(level);
    }

    private boolean hasKeepers() {
        for (UUID id : keepers) {
            if (id != null) {
                return true;
            }
        }
        return false;
    }

    /** 番人がいなくなっていたら（区画が閉じた・管理者が消した）、門の間に呼び直す（膝をついていた門は閉じ直す）。 */
    private void reviveMissing(ServerLevel level) {
        FloorDef def = floorDef();
        FloorFeatures.Core core = coreDef();
        if (def == null || core == null) {
            return;
        }
        for (int kind = 0; kind < 4; kind++) {
            if (keepers[kind] == null || keeper(kind) != null) {
                continue;
            }
            FloorFeatures.Gate gate = core.gate(GateKeeper.GATE_IDS[kind]);
            if (gate == null) {
                continue;
            }
            Vec3 at = def.originVec().add(gate.center());
            if (!level.isLoaded(BlockPos.containing(at))) {
                continue;
            }
            Entity e = level.getEntity(keepers[kind]);
            if (e instanceof GateKeeper k && k.isAlive()) {
                continue;
            }
            GateKeeper keeper = GateKeeper.typeOf(kind).create(level);
            if (keeper == null) {
                continue;
            }
            keeper.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            keeper.setHome(BlockPos.containing(at));
            keeper.setCore(this);
            keeper.setRoom(room());
            level.addFreshEntity(keeper);
            GateKeeper any = keepers().isEmpty() ? null : keepers().get(0);
            if (any != null) {
                keeper.setHpMultiplier(any.hpMultiplier());
            }
            keeper.setEnemyHp(keeper.getEnemyMaxHp());
            keeper.armCooldowns();
            keepers[kind] = keeper.getUUID();
            CoreService.setGateOpen(level, def, GateKeeper.GATE_IDS[kind], false);
            AmemaruMod.LOGGER.info("[amemaru] The {} keeper was missing and was called again", GateKeeper.GATE_IDS[kind]);
        }
    }

    /** 番人のHPの帯は、その門の間にいる人に見せる。 */
    private void showBars(ServerLevel level) {
        for (GateKeeper k : keepers()) {
            k.setParticipants(k.targets(level));
        }
    }

    /** 管理者のコマンド（boss hp）：膝をついていない門の番人のHPを、みな同じ割合にする（核のHPは、番人の平均なので）。 */
    public void setKeepersHp(double ratio) {
        for (int kind = 0; kind < 4; kind++) {
            GateKeeper k = keeper(kind);
            if (k != null && !k.fallen()) {
                k.setEnemyHp(Math.max(1.0, k.getEnemyMaxHp() * ratio));
            }
        }
        updateBar();
    }

    /** 核のHPの帯：4つの番人の残りのHPの平均（膝をついた番人は0）。 */
    private void updateBar() {
        double sum = 0.0;
        int n = 0;
        for (int kind = 0; kind < 4; kind++) {
            GateKeeper k = keeper(kind);
            if (keepers[kind] == null) {
                continue;
            }
            n++;
            if (k != null && !k.fallen()) {
                sum += Math.max(0.0, Math.min(1.0, k.getEnemyHp() / Math.max(1.0, k.getEnemyMaxHp())));
            }
        }
        double ratio = n == 0 ? 1.0 : sum / n;
        setEnemyHp(Math.max(getEnemyMaxHp() * 0.01, getEnemyMaxHp() * ratio));
    }

    /** 画面の上の「四門」の欄。 */
    private void updateHud(ServerLevel level) {
        FloorDef def = floorDef();
        if (def == null) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int kind = 0; kind < 4; kind++) {
            GateKeeper k = keeper(kind);
            CompoundTag one = new CompoundTag();
            one.putString("id", GateKeeper.GATE_IDS[kind]);
            one.putString("name", Component.translatable("boss.amemaru.gate_core.gate." + GateKeeper.GATE_IDS[kind]).getString());
            one.putInt("color", kind);
            one.putBoolean("fallen", k != null && k.fallen());
            one.putDouble("hp", k == null ? 0.0 : Math.max(0.0, k.getEnemyHp() / Math.max(1.0, k.getEnemyMaxHp())));
            list.add(one);
        }
        tag.put("list", list);
        tag.putInt("window", windowSeconds);
        tag.putLong("ends_at", firstOpen < 0 ? 0L : firstOpen + windowSeconds * 20L);
        CoreService.setGateHud(level.getServer(), def, tag);
    }

    private void clearHud(ServerLevel level) {
        FloorDef def = floorDef();
        if (def != null) {
            CoreService.setGateHud(level.getServer(), def, null);
        }
    }

    /** 門が開いた知らせを出す人：守護領域にいる人（戦いに加わっている人と、門の間の人）。 */
    private List<ServerPlayer> audience(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>(participants());
        BossRoom room = room();
        if (room != null) {
            for (ServerPlayer p : level.players()) {
                if (!out.contains(p) && room.inside(p.position())) {
                    out.add(p);
                }
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- 白の軍勢

    private EnemyDef.Skill hostSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.0, 0.0, 60.0, 0.0, Map.of()) : def.skill("host", 0.0, 0.0, 60.0, 0.0);
    }

    /** 60秒ごとに、四門の環へ白の軍勢を3体（多くなりすぎないように、残っている数で止める）。 */
    private void tickHosts(ServerLevel level) {
        EnemyDef.Skill s = hostSkill();
        if (++hostTicks < s.cooldownTicks()) {
            return;
        }
        hostTicks = 0;
        sendHosts(level, (int) Math.round(s.param("count", 3.0)), (int) Math.round(s.param("max", 9.0)));
    }

    /** 白の軍勢を送る（自動テストからも）。送った数。 */
    public int sendHosts(ServerLevel level, int count, int max) {
        hosts.removeIf(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        FloorFeatures.Core core = coreDef();
        FloorDef def = floorDef();
        if (core == null || def == null || core.hall() == null) {
            return 0;
        }
        Vec3 hall = def.originVec().add(core.hall());
        double r = Math.max(8.0, core.hallRadius() * 0.7);
        List<ServerPlayer> players = participants();
        int made = 0;
        for (int i = 0; i < count && hosts.size() < max; i++) {
            AmemaruMob host = ModEntities.WHITE_HOST.get().create(level);
            if (host == null) {
                continue;
            }
            double a = random.nextDouble() * Math.PI * 2.0;
            double d = r * (0.6 + random.nextDouble() * 0.4);
            Vec3 at = new Vec3(hall.x + Math.cos(a) * d, hall.y, hall.z + Math.sin(a) * d);
            if (!level.isLoaded(BlockPos.containing(at)) || !level.getBlockState(BlockPos.containing(at)).isAir()
                    || level.getBlockState(BlockPos.containing(at).below()).isAir()) {
                continue;
            }
            host.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
            host.setHome(BlockPos.containing(at));
            host.setTransient(true);
            host.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
            level.addFreshEntity(host);
            hosts.add(host.getUUID());
            ServerPlayer near = null;
            double best = Double.MAX_VALUE;
            for (ServerPlayer p : players) {
                double dd = p.distanceToSqr(host);
                if (dd < best && dd < 40.0 * 40.0) {
                    best = dd;
                    near = p;
                }
            }
            if (near != null) {
                host.addThreat(near, 2.0);
            }
            level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 0.8, at.z, 24, 0.4, 0.6, 0.4, 0.02);
            made++;
        }
        if (made > 0) {
            for (ServerPlayer p : audience(level)) {
                if (core.hall() != null && Math.hypot(p.getX() - hall.x, p.getZ() - hall.z) <= core.hallRadius() + 4.0) {
                    p.displayClientMessage(Component.translatable("boss.amemaru.gate_core.hosts", made).withStyle(ChatFormatting.WHITE), true);
                }
            }
        }
        return made;
    }

    private void discardHosts(ServerLevel level) {
        for (UUID id : hosts) {
            Entity e = level.getEntity(id);
            if (e != null) {
                e.discard();
            }
        }
        hosts.clear();
    }

    private void discardKeepers(ServerLevel level) {
        for (int kind = 0; kind < 4; kind++) {
            UUID id = keepers[kind];
            keepers[kind] = null;
            if (id == null) {
                continue;
            }
            Entity e = level.getEntity(id);
            if (e instanceof GateKeeper k) {
                k.setRoom(null);
                k.clearParticipants();
                k.discard();
            }
        }
        FloorDef def = floorDef();
        FloorFeatures.Core core = coreDef();
        if (def != null && core != null && !CoreService.coreOpen(level.getServer())) {
            for (FloorFeatures.Gate g : core.gates()) {
                CoreService.setGateOpen(level, def, g.id(), false);
            }
        }
    }

    @Override
    public void resetFight() {
        super.resetFight();
        if (level() instanceof ServerLevel level) {
            discardKeepers(level);
            discardHosts(level);
            clearHud(level);
        }
        firstOpen = -1;
        entityData.set(DATA_CRACKED, false);
        broken = false;
        hostTicks = 0;
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        line("boss.amemaru.gate_core.line.defeat");
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level && reason.shouldDestroy() && !broken) {
            discardKeepers(level);
            discardHosts(level);
            clearHud(level);
        }
        super.remove(reason);
    }

    @Override
    public List<String> skillNames() {
        // 核の技（白の軍勢・突破・門を閉じる）と、門の番人の技（「門.技」。例：sever.gate・silence.special。
        // コマンドの言葉に「:」は使えないので「.」）
        List<String> names = new java.util.ArrayList<>(List.of("hosts", "break", "close"));
        for (String gate : GateKeeper.GATE_IDS) {
            for (String skill : GateKeeper.SKILLS) {
                names.add(gate + "." + skill);
            }
        }
        return names;
    }

    @Override
    public boolean forceSkill(String name) {
        if (!(level() instanceof ServerLevel level) || !fighting()) {
            return false;
        }
        int dot = name.indexOf('.');
        if (dot > 0) {
            // 管理者のコマンド：門の番人に技を出させる（その門の間にだれかいるときだけ）
            int kind = java.util.Arrays.asList(GateKeeper.GATE_IDS).indexOf(name.substring(0, dot));
            GateKeeper keeper = kind < 0 ? null : keeper(kind);
            return keeper != null && keeper.forceSkill(name.substring(dot + 1));
        }
        return switch (name) {
            case "hosts" -> sendHosts(level, 3, 9) > 0;
            case "break" -> {
                forceBreak(level);
                yield true;
            }
            case "close" -> {
                closeGates(level);
                yield true;
            }
            default -> false;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }
}
