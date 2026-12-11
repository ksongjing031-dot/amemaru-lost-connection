package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.SoloTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 13階のボス、記録管理機アーキビスト（12月1日。Phase 0-A 9章の13階「記録管理機アーキビスト。侵入者を「不要な記録」として削除しようと
 * する。3つの区画から認証鍵を集めると止まる」）【補完】。
 *
 * <p>大記録庫を守る、書架と光の板でできた大きな管理機。まん中の青いレンズの目で記録を読み、不要と決めたものを削除する。</p>
 *
 * <ul>
 *   <li>書架の打ちつけ（{@code slam}。前の扇）・索引の環（{@code ring}。まわりの円）・索引の雨（{@code rain}。みんなの足もと）</li>
 *   <li>削除の光（{@code delete}）：ひとりに「不要な記録」の印（青い円）。{@code windup} のあとで、円の中の人みなで一撃を分けて受ける。
 *       ひとりで受けると重い（{@code alone}倍）。仲間のそばに立て</li>
 *   <li>第2段階（70%）：区画の封鎖（{@code lock}）。管理機は光の殻をまとい（受けるダメージ {@code shield_taken}）、三つの区画の認証台に
 *       認証鍵が出る。台に乗ると鍵を手にし（運ぶ人は足が遅い＝盾役が運び、ほかの人が守る：役割が入れ替わる）、まん中の端末へ運ぶと
 *       差しこまれる。三つの鍵がそろうと、管理機は止まる（{@code stop_seconds} 秒。受けるダメージ {@code stop_taken}）。
 *       {@code seconds} 秒のうちにそろわなければ、削除の波（みんなに一撃）が来て、鍵は台に戻る</li>
 *   <li>第3段階（40%）：全削除の秒読み（{@code purge}。しくじると一番強い一撃）。鍵がまた出る。秒読みのうちに三つそろえれば止まる。
 *       そろわなければ、認証台のそば（金の円）の外の人に、全削除の一撃</li>
 * </ul>
 */
public class Archivist extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("slam", "ring", "rain", "delete", "lock", "purge");
    /** 管理者のコマンドの確かめ用（鍵をそろえたことにする）。 */
    public static final List<String> CHECKS = List.of("keys");
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(Archivist.class, EntityDataSerializers.BYTE);
    private static final int FLAG_SHIELD = 1;
    private static final int FLAG_STOPPED = 2;
    private static final int FLAG_PURGE = 4;
    private static final DustParticleOptions LIGHT = new DustParticleOptions(new Vector3f(0.5F, 0.85F, 1.0F), 1.6F);
    private static final String KEYS = "keys";
    private static final String CONSOLE = "console";
    /** 鍵の状態：台の上・運ばれている・差しこまれた。 */
    private static final int KEY_ON_PEDESTAL = 0;
    private static final int KEY_CARRIED = 1;
    private static final int KEY_INSERTED = 2;

    private enum Action { NONE, SLAM, RING, RAIN, DELETE, STOPPED, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    private final List<Vec3> rainSpots = new ArrayList<>();
    @Nullable
    private Vec3 deleteAt;
    @Nullable
    private UUID deleteTarget;
    /** 鍵（区画の封鎖・全削除の秒読みの間だけ）。 */
    private boolean keysOut;
    private boolean purge;
    private int lockTimer;
    private int nextLock;
    private final int[] keyState = new int[3];
    private final UUID[] carrier = new UUID[3];
    private final Set<String> tips = new HashSet<>();
    /** 自動テスト：止まった回数・差しこまれた鍵の数（合計）。 */
    private int stopsTotal;
    private int insertedTotal;

    public Archivist(EntityType<? extends Archivist> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "archivist";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_slam", "skill_ring", "skill_rain", "skill_delete", "skill_lock", "skill_purge", "stopped"};
    }

    @Override
    protected boolean acting() {
        return action != Action.NONE;
    }

    /** 全員を狙う技は、止まっている間・全削除の秒読みの間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return action != Action.STOPPED && !purge;
    }

    @Override
    protected int phaseFor(double ratio) {
        if (ratio <= 0.4) {
            return 3;
        }
        return ratio <= 0.7 ? 2 : 1;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    // ---------------------------------------------------------------- 見た目

    @Override
    public Map<String, Boolean> boneToggles() {
        int flags = entityData.get(DATA_FLAGS);
        Map<String, Boolean> map = new HashMap<>();
        map.put("shield", (flags & FLAG_SHIELD) != 0);
        map.put("eye_red", (flags & FLAG_PURGE) != 0);
        map.put("eye_blue", (flags & FLAG_PURGE) == 0);
        return map;
    }

    private void setFlag(int flag, boolean on) {
        int flags = entityData.get(DATA_FLAGS);
        int next = on ? flags | flag : flags & ~flag;
        if (next != flags) {
            entityData.set(DATA_FLAGS, (byte) next);
        }
    }

    /** 光の殻をまとっているか（区画の封鎖・全削除の秒読み）。 */
    public boolean shielded() {
        return (entityData.get(DATA_FLAGS) & FLAG_SHIELD) != 0;
    }

    public boolean stopped() {
        return action == Action.STOPPED;
    }

    public boolean keysOut() {
        return keysOut;
    }

    public boolean purging() {
        return purge;
    }

    /** 差しこまれた鍵の数（今の封鎖の）。 */
    public int inserted() {
        int n = 0;
        for (int s : keyState) {
            if (s == KEY_INSERTED) {
                n++;
            }
        }
        return n;
    }

    public int stopsTotal() {
        return stopsTotal;
    }

    public int insertedTotal() {
        return insertedTotal;
    }

    // ---------------------------------------------------------------- 技の数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill slamSkill() {
        return skill("slam", 1.2, 1.0, 3.6, 6.5);
    }

    private EnemyDef.Skill ringSkill() {
        return skill("ring", 1.3, 1.4, 13.0, 7.5);
    }

    private EnemyDef.Skill rainSkill() {
        return skill("rain", 1.1, 2.0, 16.0, 40.0);
    }

    private EnemyDef.Skill deleteSkill() {
        return skill("delete", 2.2, 4.0, 22.0, 40.0);
    }

    private EnemyDef.Skill lockSkill() {
        return skill("lock", 1.4, 0.0, 45.0, 0.0);
    }

    private EnemyDef.Skill purgeSkill() {
        return skill("purge", 2.6, 0.0, 50.0, 0.0);
    }

    private int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    private int cooldown(EnemyDef.Skill skill) {
        double scale = phase() >= 3 ? 0.8 : phase() == 2 ? 0.9 : 1.0;
        return (int) Math.round(skill.cooldownTicks() * scale * pace());
    }

    // ---------------------------------------------------------------- 場所・人

    private List<Vec3> marks(String name) {
        BossRoom room = room();
        if (room == null) {
            return List.of();
        }
        FloorDef def = room.floor();
        List<Vec3> list = new ArrayList<>();
        for (BlockPos p : def.features().bossMarks(name)) {
            list.add(Vec3.atBottomCenterOf(def.world(p)));
        }
        return list;
    }

    private Vec3 console() {
        List<Vec3> list = marks(CONSOLE);
        return list.isEmpty() ? position() : list.get(0);
    }

    private List<ServerPlayer> targets(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        BossRoom room = room();
        if (room == null) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 40 && !player.isCreative() && !player.isSpectator()) {
                    list.add(player);
                }
            }
            return list;
        }
        for (ServerPlayer player : room.participants()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && !BossRoom.isDown(player)) {
                list.add(player);
            }
        }
        return list;
    }

    private boolean alone() {
        BossRoom room = room();
        return SoloTest.on() || room == null || SoloTest.aloneInFight(room.participants());
    }

    private void tipOnce(String key) {
        if (tips.add(key)) {
            tip("boss.amemaru.archivist.tip." + key);
        }
    }

    private void announce(String key, ChatFormatting color, Object... args) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : targets(level)) {
            player.displayClientMessage(Component.translatable(key, args).withStyle(color), true);
        }
    }

    // ---------------------------------------------------------------- 戦いの始まり・終わり

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        tips.clear();
        clearKeys();
        nextLock = 0;
        startCooldown("rain", ticks(rainSkill().param("first", 10.0)));
        startCooldown("delete", ticks(deleteSkill().param("first", 14.0)));
        startCooldown("ring", ticks(ringSkill().param("first", 6.0)));
        line("boss.amemaru.archivist.line.start");
        tipOnce("delete");
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from) {
            return;
        }
        clearTelegraph();
        if (action == Action.STOPPED) {
            endStop(level);
        }
        if (to == 2) {
            line("boss.amemaru.archivist.line.phase2");
            tipOnce("lock");
            startLock(level, false);
        } else {
            line("boss.amemaru.archivist.line.phase3");
            tipOnce("purge");
            startLock(level, true);
        }
        action = Action.RECOVER;
        timer = 30;
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearTelegraph();
        action = Action.NONE;
        rainSpots.clear();
        deleteAt = null;
        deleteTarget = null;
        clearKeys();
        setFlag(FLAG_SHIELD | FLAG_STOPPED | FLAG_PURGE, false);
        setStatus("", 0);
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        clearKeys();
        setFlag(FLAG_SHIELD | FLAG_PURGE, false);
        line("boss.amemaru.archivist.line.defeat");
    }

    /** 受けるダメージの倍率：光の殻（封鎖と秒読みの間）・止まっている間。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (action == Action.STOPPED) {
            return lockSkill().param("stop_taken", 1.6);
        }
        if (shielded()) {
            return lockSkill().param("shield_taken", 0.15);
        }
        return 1.0;
    }

    // ---------------------------------------------------------------- 区画の封鎖と認証鍵

    private void clearKeys() {
        keysOut = false;
        purge = false;
        lockTimer = 0;
        for (int i = 0; i < 3; i++) {
            keyState[i] = KEY_ON_PEDESTAL;
            carrier[i] = null;
        }
        setFlag(FLAG_SHIELD | FLAG_PURGE, false);
    }

    /** 区画を封じる（{@code purge}：全削除の秒読み）。光の殻をまとい、三つの認証台に鍵が出る。 */
    private void startLock(ServerLevel level, boolean purgeMode) {
        clearKeys();
        keysOut = true;
        purge = purgeMode;
        EnemyDef.Skill s = purgeMode ? purgeSkill() : lockSkill();
        double seconds = s.param("seconds", purgeMode ? 25.0 : 40.0) * (alone() ? 1.6 : 1.0);
        lockTimer = ticks(seconds);
        setFlag(FLAG_SHIELD, true);
        setFlag(FLAG_PURGE, purgeMode);
        playAction(purgeMode ? "skill_purge" : "skill_lock");
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 2.0F, 0.6F);
        for (Vec3 key : marks(KEYS)) {
            GroundMarker.place(level, key, 1.6F, Math.min(lockTimer, 600), GroundMarker.KIND_SAFE);
        }
        line(purgeMode ? "boss.amemaru.archivist.line.purge" : "boss.amemaru.archivist.line.lock");
    }

    /** 鍵を運ぶ・差しこむ（4 tick ごと）。 */
    private void tickKeys(ServerLevel level) {
        List<Vec3> pedestals = marks(KEYS);
        if (pedestals.size() < 3) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        Vec3 console = console();
        for (int i = 0; i < 3; i++) {
            Vec3 at = pedestals.get(i);
            if (keyState[i] == KEY_ON_PEDESTAL) {
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.6, at.z, 3, 0.15, 0.5, 0.15, 0.01);
                for (ServerPlayer p : players) {
                    if (carrying(p.getUUID()) < 0 && p.position().distanceToSqr(at) <= 1.9 * 1.9 && Math.abs(p.getY() - at.y) < 2.5) {
                        keyState[i] = KEY_CARRIED;
                        carrier[i] = p.getUUID();
                        p.displayClientMessage(Component.translatable("boss.amemaru.archivist.key_taken").withStyle(ChatFormatting.AQUA), true);
                        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 1.5F);
                        tipOnce("carry");
                        break;
                    }
                }
            } else if (keyState[i] == KEY_CARRIED) {
                ServerPlayer p = carrier[i] == null ? null : level.getServer().getPlayerList().getPlayer(carrier[i]);
                if (p == null || !players.contains(p)) {
                    // 運ぶ人が倒れた・広間を出た：鍵は台に戻る
                    keyState[i] = KEY_ON_PEDESTAL;
                    carrier[i] = null;
                    continue;
                }
                level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 2.4, p.getZ(), 2, 0.1, 0.1, 0.1, 0.0);
                if (!alone()) {
                    int amplifier = carrySlowAmplifier(p, (int) Math.round(lockSkill().param("carry_slow", 1.0)));
                    if (amplifier >= 0) {
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, amplifier, false, false, true));
                    }
                }
                if (p.position().distanceToSqr(console) <= 3.2 * 3.2 && Math.abs(p.getY() - console.y) < 3.0) {
                    insertKey(level, i, p);
                }
            }
        }
        if (keysOut) {
            level.sendParticles(ParticleTypes.ENCHANT, console.x, console.y + 1.4, console.z, 6, 0.6, 0.6, 0.6, 0.3);
        }
    }

    /**
     * 12月1日：認証鍵を運ぶ人にかける鈍足の強さ（-1 なら鈍足なし）。{@code base} は鍵の技の {@code carry_slow}（0 で鈍足Ⅰ）。
     * 13階のレアのお守り「統括機の認証札」（{@code key_carry}）で、重さの段を減らす（+50% なら鈍足Ⅱ → Ⅰ、100% なら鈍足なし）。
     */
    public static int carrySlowAmplifier(ServerPlayer player, int base) {
        int levels = Math.max(0, base + 1);
        double cut = jp.amemaru.lostconnection.equipment.GearEffects.keyCarry(player);
        return (int) Math.round(levels * (1.0 - cut)) - 1;
    }

    /** その人が運んでいる鍵の番号（なければ -1）。 */
    private int carrying(UUID id) {
        for (int i = 0; i < 3; i++) {
            if (keyState[i] == KEY_CARRIED && id.equals(carrier[i])) {
                return i;
            }
        }
        return -1;
    }

    private void insertKey(ServerLevel level, int index, @Nullable ServerPlayer by) {
        keyState[index] = KEY_INSERTED;
        carrier[index] = null;
        insertedTotal++;
        Vec3 c = console();
        level.playSound(null, c.x, c.y, c.z, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.HOSTILE, 1.6F, 1.2F);
        level.sendParticles(LIGHT, c.x, c.y + 1.0, c.z, 30, 0.6, 1.0, 0.6, 0.0);
        int n = inserted();
        announce("boss.amemaru.archivist.key_inserted", ChatFormatting.AQUA, n, 3);
        if (by != null) {
            by.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
        if (n >= 3) {
            startStop(level);
        }
    }

    /** 三つの鍵がそろった：管理機が止まる。 */
    private void startStop(ServerLevel level) {
        boolean wasPurge = purge;
        clearKeys();
        clearTelegraph();
        rainSpots.clear();
        deleteAt = null;
        deleteTarget = null;
        stopsTotal++;
        action = Action.STOPPED;
        EnemyDef.Skill lock = wasPurge ? purgeSkill() : lockSkill();
        timer = ticks(lock.param("stop_seconds", wasPurge ? 10.0 : 8.0));
        setBusy(timer + 4);
        getNavigation().stop();
        setFlag(FLAG_STOPPED, true);
        playAction("stopped");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() * 0.6, getZ(), 60, getBbWidth() * 0.4, 0.8,
                getBbWidth() * 0.4, 0.1);
        announce("boss.amemaru.archivist.stopped", ChatFormatting.GREEN);
        line("boss.amemaru.archivist.line.stopped");
        nextLock = cooldown(lockSkill());
    }

    private void endStop(ServerLevel level) {
        setFlag(FLAG_STOPPED, false);
        action = Action.RECOVER;
        timer = 20;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    /** 封鎖・秒読みの時間が切れた：削除の波（封鎖）・全削除（秒読み。認証台のそばの外の人）。 */
    private void lockFailed(ServerLevel level) {
        boolean wasPurge = purge;
        clearKeys();
        EnemyDef.Skill s = wasPurge ? purgeSkill() : lockSkill();
        List<Vec3> safe = marks(KEYS);
        double safeRadius = s.param("safe_radius", 3.2) + 0.4;
        for (ServerPlayer player : targets(level)) {
            boolean sheltered = false;
            if (wasPurge) {
                for (Vec3 at : safe) {
                    double dx = player.getX() - at.x;
                    double dz = player.getZ() - at.z;
                    if (dx * dx + dz * dz <= safeRadius * safeRadius && Math.abs(player.getY() - at.y) < 3.0) {
                        sheltered = true;
                    }
                }
            }
            if (!sheltered) {
                EnemyCombat.strike(this, player, s.power(), null);
            }
        }
        level.sendParticles(LIGHT, getX(), getY() + 1.0, getZ(), 200, 18.0, 1.0, 18.0, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F, 0.6F);
        impactFx(wasPurge ? "purge" : "lock");
        announce(wasPurge ? "boss.amemaru.archivist.purged" : "boss.amemaru.archivist.wave", ChatFormatting.RED);
        nextLock = cooldown(wasPurge ? purgeSkill() : lockSkill());
        action = Action.RECOVER;
        timer = 30;
    }

    /** 自動テスト・確かめ：鍵をすべて差しこんだことにする（封鎖の間だけ）。差しこめたら true。 */
    public boolean testKeys() {
        if (!keysOut || !(level() instanceof ServerLevel level)) {
            return false;
        }
        for (int i = 0; i < 3; i++) {
            if (keyState[i] != KEY_INSERTED) {
                insertKey(level, i, null);
            }
        }
        return true;
    }

    /** 自動テスト：封鎖を始める（{@code purge}：秒読み）。 */
    public void testLock(boolean purgeMode) {
        if (level() instanceof ServerLevel level) {
            startLock(level, purgeMode);
        }
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(0.5), getY() + getBbHeight() * random.nextDouble(), getRandomZ(0.5), 0.0,
                        0.02, 0.0);
            }
            if (shielded() && random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.ENCHANT, getRandomX(0.8), getY() + getBbHeight() * 0.5, getRandomZ(0.8), 0.0, 0.1, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        BossRoom room = room();
        if (room == null || !room.fighting()) {
            if (action != Action.NONE) {
                action = Action.NONE;
                clearTelegraph();
            }
            return;
        }
        if (keysOut) {
            if (tickCount % 4 == 0) {
                tickKeys(level);
            }
            if (keysOut && --lockTimer <= 0) {
                lockFailed(level);
            }
        } else if (phase() >= 2 && action != Action.STOPPED && --nextLock <= 0) {
            startLock(level, phase() >= 3);
        }
        if (tickCount % 10 == 0) {
            if (action == Action.STOPPED) {
                setStatus("stopped", (timer + 19) / 20);
            } else if (keysOut) {
                setStatus((purge ? "purge_" : "lock_") + inserted(), (lockTimer + 19) / 20);
            } else {
                setStatus("watch", 0);
            }
        }
        switch (action) {
            case NONE -> choose(level);
            case SLAM -> tickSlam(level);
            case RING -> tickRing(level);
            case RAIN -> tickRain(level);
            case DELETE -> tickDelete(level);
            case STOPPED -> {
                getNavigation().stop();
                if (--timer <= 0) {
                    endStop(level);
                }
            }
            case RECOVER -> {
                getNavigation().stop();
                if (--timer <= 0) {
                    action = Action.NONE;
                }
            }
        }
    }

    // ---------------------------------------------------------------- 技を選ぶ

    private void choose(ServerLevel level) {
        if (isBusy()) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return;
        }
        if (ready("delete")) {
            startDelete(level, players);
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        List<Action> options = new ArrayList<>();
        if (ready("slam") && distance <= slamSkill().range()) {
            options.add(Action.SLAM);
            options.add(Action.SLAM);
        }
        if (ready("ring") && distance <= ringSkill().range() + 1.0) {
            options.add(Action.RING);
        }
        if (ready("rain")) {
            options.add(Action.RAIN);
        }
        if (options.isEmpty()) {
            if (distance > slamSkill().range() - 1.0) {
                getNavigation().moveTo(top, phase() >= 3 ? 1.1 : 0.95);
            }
            return;
        }
        getNavigation().stop();
        switch (options.get(random.nextInt(options.size()))) {
            case SLAM -> startSlam(level, top);
            case RING -> startRing(level);
            case RAIN -> startRain(level, players);
            default -> {
            }
        }
    }

    // ---- 書架の打ちつけ（前の扇）

    private void startSlam(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill slam = slamSkill();
        action = Action.SLAM;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, slam.windupTicks());
        setBusy(timer + 8);
        playAction("skill_slam");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (slam.range() + getBbWidth() / 2.0), (float) slam.param("angle", 100.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void tickSlam(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        impactFx("slam");
        clearTelegraph();
        EnemyDef.Skill slam = slamSkill();
        double half = slam.param("angle", 100.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= slam.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, slam.power(), null);
            }
        }
        Vec3 at = position().add(Vec3.directionFromRotation(0.0F, lockedYaw).scale(getBbWidth() / 2.0 + 2.0));
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 0.4, at.z, 30, 1.0, 0.3, 1.0, 0.4);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.HOSTILE, 2.0F, 0.4F);
        startCooldown("slam", cooldown(slam));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 索引の環（まわりの円）

    private void startRing(ServerLevel level) {
        EnemyDef.Skill ring = ringSkill();
        action = Action.RING;
        timer = Math.max(1, ring.windupTicks());
        setBusy(timer + 10);
        playAction("skill_ring");
        setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), (float) (ring.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    private void tickRing(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        impactFx("ring");
        clearTelegraph();
        EnemyDef.Skill ring = ringSkill();
        double radius = ring.range() + getBbWidth() / 2.0 + 0.4;
        for (ServerPlayer player : targets(level)) {
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - getY()) < 3.0
                    && EnemyCombat.strike(this, player, ring.power(), null)) {
                Vec3 away = player.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSqr() > 1.0E-4) {
                    away = away.normalize().scale(ring.param("push", 1.0));
                    player.push(away.x, 0.35, away.z);
                    player.hurtMarked = true;
                }
            }
        }
        level.sendParticles(LIGHT, getX(), getY() + 0.4, getZ(), 120, radius * 0.5, 0.2, radius * 0.5, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2.0F, 0.6F);
        startCooldown("ring", cooldown(ring));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 索引の雨（みんなの足もと）

    private void startRain(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill rain = rainSkill();
        action = Action.RAIN;
        rainSpots.clear();
        timer = Math.max(10, rain.windupTicks());
        float radius = (float) rain.param("radius", 2.6);
        for (ServerPlayer player : players) {
            Vec3 at = player.position();
            rainSpots.add(at);
            GroundMarker.place(level, at, radius, timer);
        }
        setBusy(timer + 6);
        playAction("skill_rain");
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void tickRain(ServerLevel level) {
        if (timer % 6 == 0) {
            for (Vec3 at : rainSpots) {
                level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 5.0, at.z, 6, 1.0, 0.2, 1.0, 0.2);
            }
        }
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill rain = rainSkill();
        double radius = rain.param("radius", 2.6) + 0.4;
        Set<UUID> struck = new HashSet<>();
        for (Vec3 spot : rainSpots) {
            impactFx("rain", TELEGRAPH_CIRCLE, spot, 0.0F, (float) radius, 0.0F);
            for (ServerPlayer player : targets(level)) {
                double dx = player.getX() - spot.x;
                double dz = player.getZ() - spot.z;
                if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - spot.y) < 3.0 && struck.add(player.getUUID())) {
                    EnemyCombat.strike(this, player, rain.power(), null);
                }
            }
            level.sendParticles(LIGHT, spot.x, spot.y + 0.4, spot.z, 20, radius * 0.4, 0.4, radius * 0.4, 0.0);
            level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.2F, 0.8F);
        }
        rainSpots.clear();
        startCooldown("rain", cooldown(rain));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 削除の光（ひとりに印。円の中の人で分けて受ける。ひとりは重い）

    private void startDelete(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill del = deleteSkill();
        ServerPlayer target = players.get(random.nextInt(players.size()));
        action = Action.DELETE;
        deleteTarget = target.getUUID();
        deleteAt = target.position();
        timer = Math.max(20, del.windupTicks());
        setBusy(timer + 6);
        playAction("skill_delete");
        GroundMarker.place(level, deleteAt, (float) del.param("radius", 3.0), timer, GroundMarker.KIND_SHARE);
        target.displayClientMessage(Component.translatable("boss.amemaru.archivist.marked").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                true);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.6F, 1.6F);
        tipOnce("delete");
    }

    private void tickDelete(ServerLevel level) {
        Vec3 at = deleteAt;
        if (at == null) {
            action = Action.NONE;
            return;
        }
        if (timer % 5 == 0) {
            level.sendParticles(LIGHT, at.x, at.y + 3.0, at.z, 4, 0.2, 1.0, 0.2, 0.0);
        }
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill del = deleteSkill();
        double radius = del.param("radius", 3.0) + 0.4;
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer player : targets(level)) {
            double dx = player.getX() - at.x;
            double dz = player.getZ() - at.z;
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - at.y) < 3.0) {
                inside.add(player);
            }
        }
        if (inside.isEmpty() && deleteTarget != null) {
            ServerPlayer t = level.getServer().getPlayerList().getPlayer(deleteTarget);
            if (t != null && targets(level).contains(t)) {
                inside.add(t);
            }
        }
        double power = inside.size() <= 1 ? del.power() * del.param("alone", 1.6) : del.power() * del.param("group", 1.2) / inside.size();
        for (ServerPlayer player : inside) {
            EnemyCombat.strike(this, player, power, null, 100.0);
        }
        impactFx("delete", TELEGRAPH_CIRCLE, at, 0.0F, (float) radius, 0.0F);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0, at.z, 60, radius * 0.4, 1.5, radius * 0.4, 0.1);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 1.4F);
        deleteAt = null;
        deleteTarget = null;
        startCooldown("delete", cooldown(del));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---------------------------------------------------------------- 管理者

    @Override
    public List<String> skillNames() {
        List<String> names = new ArrayList<>(SKILLS);
        names.addAll(CHECKS);
        return names;
    }

    @Override
    public boolean forceSkill(String name) {
        BossRoom room = room();
        if (room == null || !room.fighting() || !(level() instanceof ServerLevel level)) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return false;
        }
        if ("keys".equals(name)) {
            return testKeys();
        }
        clearTelegraph();
        action = Action.NONE;
        clearBusy();
        switch (name) {
            case "slam" -> startSlam(level, players.get(0));
            case "ring" -> startRing(level);
            case "rain" -> startRain(level, players);
            case "delete" -> startDelete(level, players);
            case "lock" -> startLock(level, false);
            case "purge" -> startLock(level, true);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        clearKeys();
        super.die(source);
    }
}
