package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.SoloTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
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
 * 16階のボス、天門の双翼アルエとルエ（12月6日。Phase 0-A 9章の16階「2体1組で、10秒以内に両方を倒さないと互いを蘇らせる」）【補完】。
 * 天門を守る一対の翼の騎士。アルエ（白の翼。白金の槍）が部屋のボスで、戦いが始まるとルエ（灰の翼。風の弓。{@link #RUE}）を呼ぶ。
 * 2体はそれぞれHPを持つ（それぞれのHPの帯）。段階は、2体を合わせたHPの割合で決まる。
 *
 * <ul>
 *   <li><b>対の契り</b>：片方のHPがなくなると「墜ちる」（膝をつき、打たれない）。もう片方は呼び戻しの歌を歌い（その場から動かない。
 *       崩せる構え：削るか、よろめかせると、歌が乱れて5秒のびる。一度まで）、{@code pact.seconds} 秒（ひとりなら2倍）のうちに歌い手も
 *       倒すと、2体とも墜ちて勝ち。間に合わないと、墜ちた方が {@code pact.revive_hp} のHPで蘇り、まわりに「蘇りの光輪」（{@code pact.power}。
 *       固有のギミックをしくじったときの一撃なので、大技より強い。蘇る3秒前から、足もとに円の印）</li>
 *   <li>槍（アルエ）：光槍の突き（{@code thrust}。通常攻撃・受け流せる）・光槍の薙ぎ（{@code sweep}。前の広い扇。強攻撃）・天降る槍
 *       （{@code lance}。人の足もとへ舞い降りる円。特殊）</li>
 *   <li>弓（ルエ）：風矢（{@code arrow}。線。通常攻撃）・風矢の雨（{@code rain}。みなの足もとに円。重なると重ねて受ける＝散る）・追い風の
 *       一閃（{@code gale}。広い帯。当たると吹き飛ぶ。しゃがむと押されにくい）・羽根の縛め（{@code feather}。ひとりを縫い止める。清めか、
 *       仲間がそばでしゃがむか、時間でほどける）</li>
 *   <li>比翼の守り（条件で出る：2体のHPの割合の差が {@code guard.gap} を超えると、元気な方が弱った方をかばう。かばわれている間、受ける
 *       ダメージ × {@code guard.taken}。片方ばかり削ると、出る）</li>
 *   <li>第2段階（60〜30%）：天風（{@code skywind}。戦場に横風。前ぶれのあと、広間の全員を一方へ押す。しゃがむと耐えられる）・入れ替わり
 *       （{@code swap}。2体が槍と弓を取りかえる。受け持ちを替える）・双翼の挟撃（{@code pincer}。判断：2体が広間の両はしへ飛び、
 *       まん中へ向けて同時に突っこむ。まん中の金の円にだれかが立って受けると、2体がぶつかり合って {@code stun} 秒止まり、× {@code taken}
 *       受ける。だれも立たないと、帯の上の人みなに強い一撃）</li>
 *   <li>第3段階（30%〜）：双翼の円舞（{@code dance}。背中合わせでまん中に立ち、回る2本の羽根の帯）。挟撃と天風が速くなる</li>
 *   <li>全員を狙う技（一斉の印・大技。{@code tools/datagen/add_party_attacks.py}）はアルエだけが出す（墜ちている間・歌の間は出さない）</li>
 * </ul>
 */
public class HeavenWing extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("thrust", "sweep", "lance", "arrow", "rain", "gale", "feather", "pincer", "swap",
            "skywind", "dance");
    /** 管理者のコマンドの確かめ用（片方を墜とす・ルエを墜とす・2体とも墜とす）。 */
    public static final List<String> CHECKS = List.of("fall", "fall_partner", "both");
    /** ルエ（灰の翼）の定義。 */
    public static final ResourceLocation RUE = AmemaruMod.id("heaven_wing_rue");
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(HeavenWing.class, EntityDataSerializers.BYTE);
    private static final int FLAG_BOW = 1;
    private static final int FLAG_FALLEN = 2;
    private static final int FLAG_GUARD = 4;
    private static final int FLAG_SING = 8;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.86F, 0.5F), 1.3F);
    private static final DustParticleOptions SILVER = new DustParticleOptions(new Vector3f(0.78F, 0.84F, 0.92F), 1.2F);
    private static final DustParticleOptions SKY = new DustParticleOptions(new Vector3f(0.7F, 0.88F, 1.0F), 1.0F);

    private enum Action { NONE, THRUST, SWEEP, LANCE, ARROW, RAIN, GALE, FEATHER, PINCER, DANCE, SING, STUNNED, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    @Nullable
    private Vec3 aim;
    private final List<Vec3> rainAt = new ArrayList<>();
    @Nullable
    private UUID partnerId;
    @Nullable
    private UUID leaderId;
    /** 墜ちている残りの tick（0：立っている）。 */
    private int fallenTicks;
    /** 呼び戻しの歌を崩して、のばしたか（一度まで）。 */
    private boolean extended;
    private int guardTicks;
    private int guardCooldown;
    private int nextSwap;
    private int nextGust;
    private int gustWarn;
    private Vec3 gustDir = Vec3.ZERO;
    private float danceYaw;
    /** 挟撃：両はしの所と、まん中。 */
    @Nullable
    private Vec3 pincerFrom;
    @Nullable
    private Vec3 pincerCenter;
    private final Map<UUID, Integer> danceHit = new HashMap<>();
    private boolean finishing;
    private int revives;
    private int collisions;
    private final Set<String> tips = new HashSet<>();
    /** 自動テストで、戦っている人とみなす人たち。 */
    @Nullable
    private List<ServerPlayer> testTargets;

    public HeavenWing(EntityType<? extends HeavenWing> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "heaven_wing";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_thrust", "skill_sweep", "skill_lance", "skill_arrow", "skill_rain", "skill_gale", "skill_feather",
                "skill_pincer", "skill_dance", "skill_swap", "fallen", "rise", "sing", "stunned"};
    }

    /** アルエ（部屋のボス）か。ルエは {@link #RUE} の定義。 */
    public boolean leader() {
        return !RUE.equals(variantId());
    }

    private boolean flag(int f) {
        return (entityData.get(DATA_FLAGS) & f) != 0;
    }

    private void setFlag(int f, boolean on) {
        byte now = entityData.get(DATA_FLAGS);
        byte next = (byte) (on ? now | f : now & ~f);
        if (next != now) {
            entityData.set(DATA_FLAGS, next);
        }
    }

    /** 弓を持っているか（でなければ槍）。 */
    public boolean bow() {
        return flag(FLAG_BOW);
    }

    /** 墜ちているか（打たれない）。 */
    public boolean fallen() {
        return fallenTicks > 0 || flag(FLAG_FALLEN) && level().isClientSide();
    }

    /** 呼び戻しの歌を歌っているか。 */
    public boolean singing() {
        return action == Action.SING;
    }

    public boolean guarded() {
        return guardTicks > 0;
    }

    public boolean stunned() {
        return action == Action.STUNNED;
    }

    public int revives() {
        return revives;
    }

    public int collisions() {
        return collisions;
    }

    /** アルエは白金、ルエは灰銀。持っている武器は槍か弓。墜ちると光輪が消える。 */
    @Override
    public Map<String, Boolean> boneToggles() {
        boolean lead = leader();
        boolean b = flag(FLAG_BOW);
        return Map.of("arue", lead, "rue", !lead, "spear", !b, "bow", b, "halo", !flag(FLAG_FALLEN));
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

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------- 相方

    /** 相方（アルエならルエ、ルエならアルエ）。 */
    @Nullable
    public HeavenWing partner() {
        UUID id = leader() ? partnerId : leaderId;
        if (id == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getEntity(id) instanceof HeavenWing other && other.isAlive() && !other.isRemoved() ? other : null;
    }

    /** ルエは、アルエが部屋のボスでいる間、部屋の「古いボス」として消されない。 */
    @Override
    protected boolean companionOf(BossRoom room) {
        if (leader()) {
            return false;
        }
        HeavenWing lead = partner();
        return lead != null && room.owns(lead);
    }

    /** ルエを呼ぶ（戦いが始まったとき。自動テストからも）。 */
    @Nullable
    public HeavenWing summonPartner(ServerLevel level) {
        HeavenWing old = partner();
        if (old != null) {
            return old;
        }
        HeavenWing rue = ModEntities.HEAVEN_WING.get().create(level);
        if (rue == null) {
            return null;
        }
        rue.setVariant(RUE);
        rue.leaderId = getUUID();
        rue.setFlag(FLAG_BOW, true);
        rue.setRoom(room());
        copyFightScaling(rue);
        Vec3 c = room() == null ? position().add(6.0, 0.0, 0.0) : room().arenaCenter();
        Vec3 side = position().subtract(c);
        Vec3 spot = side.lengthSqr() < 1.0 ? position().add(8.0, 0.0, 0.0) : c.subtract(side.x, 0.0, side.z);
        rue.moveTo(spot.x, getY(), spot.z, getYRot() + 180.0F, 0.0F);
        rue.setTransient(true);
        level.addFreshEntity(rue);
        partnerId = rue.getUUID();
        if (testTargets != null) {
            rue.testTargets(testTargets);
        }
        level.sendParticles(SILVER, rue.getX(), rue.getY() + 1.5, rue.getZ(), 60, 1.0, 1.2, 1.0, 0.02);
        level.playSound(null, rue.getX(), rue.getY(), rue.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 2.0F, 0.6F);
        return rue;
    }

    // ---------------------------------------------------------------- 技の数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    EnemyDef.Skill pactSkill() {
        return skill("pact", 2.6, 0.0, 0.0, 9.0);
    }

    private EnemyDef.Skill thrustSkill() {
        return skill("thrust", 1.1, 0.7, 3.0, 5.0);
    }

    private EnemyDef.Skill sweepSkill() {
        return skill("sweep", 1.5, 1.4, 10.0, 6.0);
    }

    private EnemyDef.Skill lanceSkill() {
        return skill("lance", 1.7, 1.6, 16.0, 22.0);
    }

    private EnemyDef.Skill arrowSkill() {
        return skill("arrow", 1.0, 0.9, 3.2, 28.0);
    }

    private EnemyDef.Skill rainSkill() {
        return skill("rain", 1.2, 1.6, 14.0, 30.0);
    }

    private EnemyDef.Skill galeSkill() {
        return skill("gale", 0.9, 1.4, 18.0, 30.0);
    }

    private EnemyDef.Skill featherSkill() {
        return skill("feather", 0.6, 1.0, 20.0, 24.0);
    }

    private EnemyDef.Skill guardSkill() {
        return skill("guard", 0.0, 0.0, 25.0, 0.0);
    }

    EnemyDef.Skill pincerSkill() {
        return skill("pincer", 1.6, 2.5, 34.0, 15.0);
    }

    private EnemyDef.Skill swapSkill() {
        return skill("swap", 0.0, 0.0, 40.0, 0.0);
    }

    private EnemyDef.Skill skywindSkill() {
        return skill("skywind", 0.0, 2.0, 14.0, 0.0);
    }

    private EnemyDef.Skill danceSkill() {
        return skill("dance", 0.6, 1.2, 22.0, 14.0);
    }

    private int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    private int cooldown(EnemyDef.Skill skill) {
        double scale = phase() >= 3 ? 0.8 : phase() == 2 ? 0.9 : 1.0;
        return (int) Math.round(skill.cooldownTicks() * scale * pace());
    }

    // ---------------------------------------------------------------- 人

    List<ServerPlayer> targets(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        BossRoom room = room();
        if (room == null && testTargets != null) {
            for (ServerPlayer player : testTargets) {
                if (player.isAlive() && !player.isRemoved() && !player.isSpectator()) {
                    list.add(player);
                }
            }
            return list;
        }
        if (room == null) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 48 && !player.isCreative() && !player.isSpectator()) {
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

    boolean alone() {
        BossRoom room = room();
        if (room == null && testTargets != null) {
            return testTargets.size() <= 1;
        }
        return SoloTest.on() || room == null || SoloTest.aloneInFight(room.participants());
    }

    /** 自動テスト：部屋のないときに、戦っている人とみなす人たち（null で戻す）。相方にも写す。 */
    public void testTargets(@Nullable List<ServerPlayer> players) {
        testTargets = players == null ? null : List.copyOf(players);
    }

    private Vec3 center() {
        BossRoom room = room();
        return room == null ? position() : room.arenaCenter();
    }

    private double arenaRadius() {
        BossRoom room = room();
        return room == null ? 20.0 : room.def().arenaRadius();
    }

    private void tipOnce(String key) {
        if (tips.add(key)) {
            tip("boss.amemaru.heaven_wing.tip." + key);
        }
    }

    void announce(String key, ChatFormatting color, Object... args) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : targets(level)) {
            player.displayClientMessage(Component.translatable(key, args).withStyle(color), true);
        }
    }

    /** 自動テスト：墜ちている残りの tick を縮める（墜ちていなければ何もしない）。 */
    public void testFallenTicks(int ticks) {
        if (fallenTicks > 0) {
            fallenTicks = Math.max(1, ticks);
        }
    }

    /** 2体を合わせたHPの割合。 */
    public double pairRatio() {
        HeavenWing other = partner();
        double hp = Math.max(0.0, getEnemyHp());
        double max = getEnemyMaxHp();
        if (other != null) {
            hp += Math.max(0.0, other.getEnemyHp());
            max += other.getEnemyMaxHp();
        }
        return max <= 0 ? 1.0 : hp / max;
    }

    @Override
    protected int phaseFor(double ratio) {
        double pair = pairRatio();
        if (pair <= 0.3) {
            return 3;
        }
        return pair <= 0.6 ? 2 : 1;
    }

    // ---------------------------------------------------------------- 戦いの始まり・終わり

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        tips.clear();
        clearState();
        if (leader()) {
            HeavenWing rue = summonPartner(level);
            if (rue != null) {
                rue.clearState();
                rue.startCooldown("arrow", 30);
                rue.startCooldown("rain", ticks(rue.rainSkill().param("first", 8.0)));
                rue.startCooldown("feather", ticks(rue.featherSkill().param("first", 14.0)));
                rue.startCooldown("gale", ticks(rue.galeSkill().param("first", 12.0)));
            }
            startCooldown("lance", ticks(lanceSkill().param("first", 10.0)));
            startCooldown("sweep", ticks(sweepSkill().param("first", 5.0)));
            line("boss.amemaru.heaven_wing.line.start");
            tipOnce("pact");
        }
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from || !leader()) {
            return;
        }
        if (to == 2) {
            line("boss.amemaru.heaven_wing.line.phase2");
            tipOnce("skywind");
            tipOnce("pincer");
            nextSwap = ticks(swapSkill().param("first", 6.0));
            nextGust = ticks(skywindSkill().param("first", 3.0));
            startCooldown("pincer", ticks(pincerSkill().param("first", 12.0)));
        } else {
            line("boss.amemaru.heaven_wing.line.phase3");
            tipOnce("dance");
            startCooldown("dance", ticks(danceSkill().param("first", 4.0)));
        }
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0, getZ(), 80, 2.0, 2.0, 2.0, 0.1);
    }

    private void clearState() {
        if (action != Action.SING) {
            endStance();
        }
        action = Action.NONE;
        timer = 0;
        aim = null;
        rainAt.clear();
        pincerFrom = null;
        pincerCenter = null;
        fallenTicks = 0;
        extended = false;
        guardTicks = 0;
        gustWarn = 0;
        danceHit.clear();
        setFlag(FLAG_FALLEN | FLAG_GUARD | FLAG_SING, false);
        clearTelegraph();
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearState();
        setStatus("", 0);
        setFlag(FLAG_BOW, !leader());
        HeavenWing other = partner();
        if (leader() && other != null) {
            // 部屋が戦いをはじめからにした：ルエは消える（次の戦いで、また呼ぶ）
            other.discard();
            partnerId = null;
        }
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        line("boss.amemaru.heaven_wing.line.defeat");
    }

    /** 片方しか削らないと元気な方がかばう・墜ちている間・歌の間は、受けるダメージが変わる。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (fallenTicks > 0) {
            return 0.0;
        }
        double m = 1.0;
        if (guardTicks > 0) {
            m *= guardSkill().param("taken", 0.5);
        }
        if (action == Action.STUNNED) {
            m *= pincerSkill().param("taken", 1.5);
        }
        return m;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (fallenTicks > 0 && !level().isClientSide()) {
            return false;
        }
        return super.hurt(source, amount);
    }

    // ---------------------------------------------------------------- 対の契り

    @Override
    public void die(DamageSource source) {
        if (finishing || !(level() instanceof ServerLevel level) || isRemoved()) {
            super.die(source);
            return;
        }
        HeavenWing other = partner();
        if (other == null) {
            finishing = true;
            if (!leader()) {
                setRoom(null);
            }
            super.die(source);
            return;
        }
        if (other.fallenTicks > 0) {
            bothFall(level, other, source);
            return;
        }
        fall(level, other);
    }

    /** 2体とも墜ちた：ルエが先に、アルエがあとに倒れる（アルエが倒れると、部屋の勝ち）。 */
    private void bothFall(ServerLevel level, HeavenWing other, DamageSource source) {
        HeavenWing lead = leader() ? this : other;
        HeavenWing rue = leader() ? other : this;
        rue.finishing = true;
        rue.fallenTicks = 0;
        rue.setRoom(null);
        rue.setEnemyHp(0.0);
        rue.setHealth(0.0F);
        rue.dieNow(source);
        lead.finishing = true;
        lead.fallenTicks = 0;
        lead.setEnemyHp(0.0);
        lead.setHealth(0.0F);
        lead.dieNow(source);
        level.sendParticles(ParticleTypes.END_ROD, lead.getX(), lead.getY() + 2.0, lead.getZ(), 120, 3.0, 2.0, 3.0, 0.08);
        level.playSound(null, lead.getX(), lead.getY(), lead.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    private void dieNow(DamageSource source) {
        super.die(source);
    }

    /** 墜ちる：膝をつき、相方が呼び戻しの歌を歌う。 */
    private void fall(ServerLevel level, HeavenWing other) {
        EnemyDef.Skill pact = pactSkill();
        double seconds = pact.param("seconds", 10.0) * (alone() ? pact.param("solo", 2.0) : 1.0);
        // 12月6日：戦っている人のだれかが「天翼長の誓い羽」を持っていれば、対の契りの時間が長くなる
        fallenTicks = pactTicks(ticks(seconds), targets(level));
        extended = false;
        setHealth(getMaxHealth());
        setEnemyHp(Math.max(1.0, getEnemyMaxHp() * 0.001));
        getNavigation().stop();
        clearTelegraph();
        endStance();
        action = Action.NONE;
        guardTicks = 0;
        setFlag(FLAG_FALLEN, true);
        setFlag(FLAG_GUARD, false);
        playAction("fallen");
        setStatus("fallen", (fallenTicks + 19) / 20);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_DEATH, SoundSource.HOSTILE, 1.6F, 0.6F);
        level.sendParticles(leader() ? GOLD : SILVER, getX(), getY() + 1.5, getZ(), 50, 1.0, 1.2, 1.0, 0.02);
        other.startSong(level, fallenTicks);
        EnemyDef def = def();
        EnemyDef odef = other.def();
        announce("boss.amemaru.heaven_wing.fallen", ChatFormatting.GOLD, def == null ? "" : def.name(), odef == null ? "" : odef.name(),
                (fallenTicks + 19) / 20);
        tipOnce("pact");
    }

    /**
     * 対の契りの時間（tick）：戦っている人の中で、いちばん大きい {@code pact_window}（16階のレアのお守り「天翼長の誓い羽」）の分だけ
     * 長くなる（自動テストからも）。
     */
    public static int pactTicks(int base, Iterable<ServerPlayer> players) {
        return (int) Math.round(base * (1.0 + jp.amemaru.lostconnection.equipment.GearEffects.pactWindow(players) / 100.0));
    }

    /** 呼び戻しの歌を歌う（崩せる構え。その場から動かない）。 */
    private void startSong(ServerLevel level, int ticks) {
        clearTelegraph();
        rainAt.clear();
        aim = null;
        action = Action.SING;
        timer = ticks;
        setFlag(FLAG_SING, true);
        getNavigation().stop();
        playAction("sing");
        EnemyDef.Skill pact = pactSkill();
        beginStance(level, ticks, getEnemyMaxHp() * pact.param("break", 0.06));
        setStatus("singing", (ticks + 19) / 20);
    }

    /** 歌の1 tick。 */
    private void tickSong(ServerLevel level) {
        getNavigation().stop();
        HeavenWing other = partner();
        if (other == null || other.fallenTicks <= 0) {
            endStance();
            setFlag(FLAG_SING, false);
            action = Action.RECOVER;
            timer = 10;
            return;
        }
        int stance = tickStance();
        if (stance == STANCE_BROKEN && !extended) {
            extended = true;
            int add = ticks(pactSkill().param("extend", 5.0));
            other.fallenTicks += add;
            timer += add;
            announce("boss.amemaru.heaven_wing.song_broken", ChatFormatting.AQUA, pactSkill().param("extend", 5.0));
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.0F, 0.6F);
            playAction("stunned");
        }
        if (tickCount % 6 == 0) {
            // 歌い手から、墜ちた方へ、光の糸
            Vec3 a = position().add(0, getBbHeight() * 0.7, 0);
            Vec3 b = other.position().add(0, other.getBbHeight() * 0.5, 0);
            for (int i = 0; i <= 10; i++) {
                Vec3 p = a.lerp(b, i / 10.0);
                level.sendParticles(leader() ? GOLD : SILVER, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        if (tickCount % 10 == 0) {
            setStatus("singing", (other.fallenTicks + 19) / 20);
        }
    }

    /** 墜ちている1 tick：時間が来たら蘇る（蘇りの光輪）。 */
    private void tickFallen(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        EnemyDef.Skill pact = pactSkill();
        double radius = pact.range();
        if (fallenTicks == 60) {
            // 蘇る3秒前：足もとに円の印
            setTelegraph(TELEGRAPH_CIRCLE, 60, getYRot(), (float) (radius + getBbWidth() / 2.0));
            cue(level, Cue.AREA);
            announce("boss.amemaru.heaven_wing.rising", ChatFormatting.RED);
        }
        if (tickCount % 10 == 0) {
            setStatus("fallen", (fallenTicks + 19) / 20);
        }
        if (--fallenTicks > 0) {
            return;
        }
        HeavenWing other = partner();
        setFlag(FLAG_FALLEN, false);
        clearTelegraph();
        if (other == null) {
            return;
        }
        // 間に合わなかった：蘇る
        revives++;
        setEnemyHp(getEnemyMaxHp() * pact.param("revive_hp", 0.4) * (alone() ? pact.param("solo_hp", 0.6) : 1.0));
        playAction("rise");
        impactFx("pact", TELEGRAPH_CIRCLE, position(), getYRot(), (float) (radius + getBbWidth() / 2.0), 0.0F);
        double r = radius + getBbWidth() / 2.0 + 0.4;
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, p, pact.power(), null);
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 100, r * 0.5, 0.5, r * 0.5, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 1.6F, 0.8F);
        announce("boss.amemaru.heaven_wing.revived", ChatFormatting.RED);
        action = Action.RECOVER;
        timer = 20;
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(3) == 0 && !flag(FLAG_FALLEN)) {
                level().addParticle(leader() ? ParticleTypes.END_ROD : ParticleTypes.WHITE_ASH, getRandomX(1.0),
                        getY() + getBbHeight() * (0.5 + random.nextDouble() * 0.5), getRandomZ(1.0), 0.0, -0.01, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        if (!leader() && partner() == null) {
            // アルエがいなくなった（部屋が出し直した・区画が閉じた）：ルエも消える
            discard();
            return;
        }
        if (leader()) {
            syncPartner();
        }
        BossRoom room = room();
        boolean fighting = room != null && room.fighting() || room == null && testTargets != null;
        if (!fighting) {
            if (action != Action.NONE) {
                clearState();
            }
            return;
        }
        if (fallenTicks > 0) {
            tickFallen(level);
            return;
        }
        if (guardTicks > 0 && --guardTicks == 0) {
            setFlag(FLAG_GUARD, false);
        }
        if (guardCooldown > 0) {
            guardCooldown--;
        }
        if (leader()) {
            tickPairRules(level);
        }
        if (tickCount % 10 == 0 && action != Action.SING) {
            if (action == Action.STUNNED) {
                setStatus("stunned", (timer + 19) / 20);
            } else if (guardTicks > 0) {
                setStatus("guard", (guardTicks + 19) / 20);
            } else {
                setStatus("watch", 0);
            }
        }
        switch (action) {
            case NONE -> choose(level);
            case THRUST -> tickThrust(level);
            case SWEEP -> tickSweep(level);
            case LANCE -> tickLance(level);
            case ARROW -> tickArrow(level);
            case RAIN -> tickRain(level);
            case GALE -> tickGale(level);
            case FEATHER -> tickFeather(level);
            case PINCER -> tickPincer(level);
            case DANCE -> tickDance(level);
            case SING -> tickSong(level);
            case STUNNED, RECOVER -> {
                getNavigation().stop();
                if (--timer <= 0) {
                    action = Action.NONE;
                    if (stunned()) {
                        playAction("rise");
                    }
                }
            }
        }
    }

    /** アルエ：ルエの参加者・人数補正・段階を合わせる。 */
    private void syncPartner() {
        HeavenWing rue = partner();
        BossRoom room = room();
        if (rue == null || room == null) {
            return;
        }
        if (rue.room() != room) {
            rue.setRoom(room);
        }
        if (tickCount % 10 == 0) {
            rue.setParticipants(room.participants());
        }
        if (Math.abs(rue.hpMultiplier() - hpMultiplier()) > 1.0E-6 || Math.abs(rue.attackMultiplier() - attackMultiplier()) > 1.0E-6) {
            copyFightScaling(rue);
            rue.setAttackMultiplier(attackMultiplier());
        }
    }

    /** 2体の決まり（アルエが受け持つ）：比翼の守り・入れ替わり・天風。 */
    private void tickPairRules(ServerLevel level) {
        HeavenWing rue = partner();
        if (rue == null || rue.fallenTicks > 0 || action == Action.SING || rue.action == Action.SING) {
            return;
        }
        // 比翼の守り：片方ばかり削られていると、元気な方がかばう
        EnemyDef.Skill guard = guardSkill();
        if (tickCount % 20 == 0 && guardCooldown <= 0 && guardTicks <= 0 && rue.guardTicks <= 0) {
            double a = getEnemyHp() / getEnemyMaxHp();
            double b = rue.getEnemyHp() / rue.getEnemyMaxHp();
            if (Math.abs(a - b) > guard.param("gap", 0.25)) {
                HeavenWing weak = a < b ? this : rue;
                HeavenWing strong = a < b ? rue : this;
                weak.guardTicks = ticks(guard.param("seconds", 8.0));
                weak.setFlag(FLAG_GUARD, true);
                guardCooldown = cooldown(guard);
                strong.playAction("skill_swap");
                tipOnce("guard");
                EnemyDef sd = strong.def();
                EnemyDef wd = weak.def();
                announce("boss.amemaru.heaven_wing.guard", ChatFormatting.YELLOW, sd == null ? "" : sd.name(), wd == null ? "" : wd.name());
                level.sendParticles(GOLD, weak.getX(), weak.getY() + 1.5, weak.getZ(), 40, 1.0, 1.2, 1.0, 0.02);
                level.playSound(null, weak.getX(), weak.getY(), weak.getZ(), SoundEvents.ARMOR_EQUIP_GOLD, SoundSource.HOSTILE, 1.6F, 1.0F);
            }
        }
        if (phase() >= 2) {
            // 入れ替わり：槍と弓を取りかえる
            if (--nextSwap <= 0) {
                swap(level, rue);
            }
            tickGust(level);
        }
    }

    /** 入れ替わり（自動テストからも）。 */
    public void swap(ServerLevel level, HeavenWing rue) {
        nextSwap = cooldown(swapSkill());
        boolean bowNow = bow();
        setFlag(FLAG_BOW, !bowNow);
        rue.setFlag(FLAG_BOW, bowNow);
        playAction("skill_swap");
        rue.playAction("skill_swap");
        tipOnce("swap");
        announce("boss.amemaru.heaven_wing.swap", ChatFormatting.YELLOW);
        Vec3 a = position().add(0, 1.5, 0);
        Vec3 b = rue.position().add(0, 1.5, 0);
        for (int i = 0; i <= 16; i++) {
            Vec3 p = a.lerp(b, i / 16.0);
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.HOSTILE, 1.6F, 1.2F);
    }

    /** 天風：前ぶれのあと、広間の全員を一方へ押す（しゃがむと耐えられる）。 */
    private void tickGust(ServerLevel level) {
        EnemyDef.Skill s = skywindSkill();
        if (gustWarn > 0) {
            if (gustWarn % 4 == 0) {
                Vec3 c = center();
                double r = arenaRadius();
                for (int i = 0; i < 12; i++) {
                    double x = c.x + (random.nextDouble() - 0.5) * r * 2.0;
                    double z = c.z + (random.nextDouble() - 0.5) * r * 2.0;
                    level.sendParticles(ParticleTypes.CLOUD, x, c.y + 1.0 + random.nextDouble() * 2.0, z, 0, gustDir.x, 0.0, gustDir.z, 0.3);
                }
            }
            if (--gustWarn == 0) {
                double push = s.param("push", 1.1);
                double crouch = s.param("crouch", 0.2);
                for (ServerPlayer p : targets(level)) {
                    double k = push * (p.isShiftKeyDown() ? crouch : 1.0);
                    p.setDeltaMovement(p.getDeltaMovement().add(gustDir.x * k, 0.15 * k, gustDir.z * k));
                    p.hurtMarked = true;
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 1.6F, 1.4F);
            }
            return;
        }
        if (--nextGust <= 0) {
            nextGust = cooldown(s);
            gustWarn = Math.max(10, s.windupTicks());
            double a = random.nextDouble() * Math.PI * 2.0;
            gustDir = new Vec3(Math.cos(a), 0.0, Math.sin(a));
            cue(level, Cue.AREA);
            announce("boss.amemaru.heaven_wing.skywind", ChatFormatting.AQUA);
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
        HeavenWing other = partner();
        // 挟撃（アルエが決める。2体とも空いているとき）
        if (leader() && phase() >= 2 && ready("pincer") && other != null && other.action == Action.NONE && other.fallenTicks <= 0) {
            startPincer(level, other);
            return;
        }
        if (leader() && phase() >= 3 && ready("dance") && other != null && other.action == Action.NONE && other.fallenTicks <= 0) {
            startDance(level, other);
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        if (bow()) {
            if (ready("feather") && players.size() >= 1) {
                ServerPlayer t = players.get(random.nextInt(players.size()));
                startFeather(level, t);
                return;
            }
            if (ready("rain")) {
                startRain(level, players);
                return;
            }
            if (ready("gale")) {
                startGale(level, top);
                return;
            }
            if (ready("arrow")) {
                // 遠くにいる人をよく狙う
                ServerPlayer far = top;
                for (ServerPlayer p : players) {
                    if (p.distanceTo(this) > far.distanceTo(this) + 6.0) {
                        far = p;
                    }
                }
                startArrow(level, random.nextInt(3) == 0 ? far : top);
                return;
            }
            // 弓は離れて立つ
            if (distance < 8.0) {
                Vec3 away = position().subtract(top.position());
                Vec3 flat = new Vec3(away.x, 0.0, away.z);
                if (flat.lengthSqr() > 1.0E-4) {
                    Vec3 to = position().add(flat.normalize().scale(6.0));
                    Vec3 c = center();
                    if (to.distanceTo(c) < arenaRadius() - 4.0) {
                        getNavigation().moveTo(to.x, to.y, to.z, 1.0);
                    }
                }
            }
            return;
        }
        List<Action> options = new ArrayList<>();
        if (ready("thrust") && distance <= thrustSkill().range()) {
            options.add(Action.THRUST);
            options.add(Action.THRUST);
        }
        if (ready("sweep") && distance <= sweepSkill().range() + 1.0) {
            options.add(Action.SWEEP);
        }
        if (ready("lance") && distance > 5.0 && distance <= lanceSkill().range()) {
            options.add(Action.LANCE);
        }
        if (options.isEmpty()) {
            if (distance > thrustSkill().range() - 1.0) {
                getNavigation().moveTo(top, phase() >= 3 ? 1.15 : 1.0);
            }
            return;
        }
        getNavigation().stop();
        switch (options.get(random.nextInt(options.size()))) {
            case THRUST -> startThrust(level, top);
            case SWEEP -> startSweep(level, top);
            case LANCE -> startLance(level, top);
            default -> {
            }
        }
    }

    private void hitCone(ServerLevel level, EnemyDef.Skill s, double angle, String skill) {
        impactFx(skill);
        double half = angle / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= s.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, s.power(), null);
            }
        }
    }

    // ---- 光槍の突き（通常攻撃）

    private void startThrust(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = thrustSkill();
        action = Action.THRUST;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, s.windupTicks());
        setBusy(timer + 8);
        playAction("skill_thrust");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 50.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 1.6F, 1.2F);
    }

    private void tickThrust(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = thrustSkill();
        clearTelegraph();
        hitCone(level, s, s.param("angle", 50.0), "thrust");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_HIT, SoundSource.HOSTILE, 1.6F, 1.0F);
        startCooldown("thrust", cooldown(s));
        action = Action.RECOVER;
        timer = 6;
    }

    // ---- 光槍の薙ぎ（強攻撃）

    private void startSweep(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = sweepSkill();
        action = Action.SWEEP;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, s.windupTicks());
        setBusy(timer + 10);
        playAction("skill_sweep");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 170.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    private void tickSweep(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = sweepSkill();
        clearTelegraph();
        hitCone(level, s, s.param("angle", 170.0), "sweep");
        level.sendParticles(GOLD, getX(), getY() + 1.2, getZ(), 60, s.range() * 0.4, 0.3, s.range() * 0.4, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 0.5F);
        startCooldown("sweep", cooldown(s));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 天降る槍（特殊）

    private void startLance(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = lanceSkill();
        action = Action.LANCE;
        aim = target.position();
        faceTowards(aim);
        timer = Math.max(16, s.windupTicks());
        setBusy(timer + 12);
        playAction("skill_lance");
        GroundMarker.place(level, aim, (float) s.param("radius", 4.5), timer);
        setDeltaMovement(0.0, 1.1, 0.0);
        hasImpulse = true;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 2.0F, 0.8F);
    }

    private void tickLance(ServerLevel level) {
        getNavigation().stop();
        if (aim != null && timer > 6) {
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x * 0.5, Math.max(v.y * 0.85, 0.02), v.z * 0.5);
        }
        if (--timer > 0 || aim == null) {
            return;
        }
        EnemyDef.Skill s = lanceSkill();
        Vec3 at = aim;
        aim = null;
        moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
        setDeltaMovement(Vec3.ZERO);
        double r = s.param("radius", 4.5) + 0.4;
        impactFx("lance", TELEGRAPH_CIRCLE, at, getYRot(), (float) r, 0.0F);
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - at.x;
            double dz = p.getZ() - at.z;
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.5) {
                EnemyCombat.strike(this, p, s.power(), null);
            }
        }
        level.sendParticles(GOLD, at.x, at.y + 0.3, at.z, 80, r * 0.5, 0.2, r * 0.5, 0.0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.0F, 1.4F);
        startCooldown("lance", cooldown(s));
        action = Action.RECOVER;
        timer = 14;
    }

    // ---- 風矢（通常攻撃。線）

    private void startArrow(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = arrowSkill();
        action = Action.ARROW;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(8, s.windupTicks());
        setBusy(timer + 6);
        playAction("skill_arrow");
        setTelegraph(TELEGRAPH_LINE, timer, lockedYaw, (float) s.range(), (float) s.param("width", 1.6));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.HOSTILE, 1.6F, 1.0F);
    }

    private void tickArrow(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = arrowSkill();
        clearTelegraph();
        laneHit(level, s, lockedYaw, s.range(), s.param("width", 1.6), "arrow");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 1.6F, 0.8F);
        startCooldown("arrow", cooldown(s));
        action = Action.RECOVER;
        timer = 6;
    }

    /** 帯の上の人を打つ。当たった人の数。 */
    private int laneHit(ServerLevel level, EnemyDef.Skill s, float yaw, double length, double width, String skill) {
        Vec3 dir = Vec3.directionFromRotation(0.0F, yaw);
        impactFx(skill, TELEGRAPH_LINE, position(), yaw, (float) length, (float) width);
        int hit = 0;
        for (ServerPlayer player : targets(level)) {
            Vec3 rel = player.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= 0.0 && along <= length && side <= width / 2.0 + 0.4 && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, s.power(), null);
                hit++;
            }
        }
        for (int k = 2; k < (int) length; k += 2) {
            Vec3 p = position().add(dir.scale(k));
            level.sendParticles(SKY, p.x, p.y + 1.0, p.z, 2, 0.2, 0.2, 0.2, 0.0);
        }
        return hit;
    }

    // ---- 風矢の雨（範囲。みなの足もと）

    private void startRain(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = rainSkill();
        action = Action.RAIN;
        timer = Math.max(10, s.windupTicks());
        setBusy(timer + 8);
        playAction("skill_rain");
        rainAt.clear();
        float r = (float) s.param("radius", 3.0);
        for (ServerPlayer p : players) {
            rainAt.add(p.position());
            GroundMarker.place(level, p.position(), r, timer);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_END, SoundSource.HOSTILE, 1.6F, 0.7F);
        tipOnce("rain");
    }

    private void tickRain(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = rainSkill();
        double r = s.param("radius", 3.0) + 0.3;
        for (ServerPlayer p : targets(level)) {
            int n = 0;
            for (Vec3 at : rainAt) {
                double dx = p.getX() - at.x;
                double dz = p.getZ() - at.z;
                if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                    n++;
                }
            }
            // 重なった円の数だけ受ける（散れば1つだけ）
            for (int i = 0; i < Math.min(n, 3); i++) {
                EnemyCombat.strike(this, p, s.power() * (i == 0 ? 1.0 : s.param("stack", 0.6)), null);
            }
        }
        for (Vec3 at : rainAt) {
            impactFx("rain", TELEGRAPH_CIRCLE, at, 0.0F, (float) r, 0.0F);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.5, at.z, 20, r * 0.4, 0.4, r * 0.4, 0.2);
        }
        rainAt.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_HIT, SoundSource.HOSTILE, 2.0F, 0.6F);
        startCooldown("rain", cooldown(s));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 追い風の一閃（広い帯。吹き飛ばす）

    private void startGale(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = galeSkill();
        action = Action.GALE;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(10, s.windupTicks());
        setBusy(timer + 8);
        playAction("skill_gale");
        GroundMarker.placeLane(level, position(), lockedYaw, (float) s.range(), (float) s.param("width", 6.0), timer);
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 1.2F, 0.6F);
        tipOnce("gale");
    }

    private void tickGale(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = galeSkill();
        double width = s.param("width", 6.0);
        Vec3 dir = Vec3.directionFromRotation(0.0F, lockedYaw);
        impactFx("gale", TELEGRAPH_LINE, position(), lockedYaw, (float) s.range(), (float) width);
        double push = s.param("push", 1.4);
        double crouch = s.param("crouch", 0.3);
        for (ServerPlayer player : targets(level)) {
            Vec3 rel = player.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= 0.0 && along <= s.range() && side <= width / 2.0 + 0.4 && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, s.power(), null);
                double k = push * (player.isShiftKeyDown() ? crouch : 1.0);
                player.setDeltaMovement(player.getDeltaMovement().add(dir.x * k, 0.2 * k, dir.z * k));
                player.hurtMarked = true;
            }
        }
        for (int k = 2; k < (int) s.range(); k += 2) {
            Vec3 p = position().add(dir.scale(k));
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 0.8, p.z, 4, width * 0.3, 0.3, width * 0.3, 0.05);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 2.0F, 1.6F);
        startCooldown("gale", cooldown(s));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 羽根の縛め（縛る）

    private void startFeather(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = featherSkill();
        action = Action.FEATHER;
        aim = target.position();
        faceTowards(aim);
        lockedYaw = getYRot();
        timer = Math.max(10, s.windupTicks());
        setBusy(timer + 6);
        playAction("skill_feather");
        GroundMarker.place(level, aim, (float) s.param("radius", 1.8), timer);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 1.4F, 1.6F);
    }

    private void tickFeather(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0 || aim == null) {
            return;
        }
        EnemyDef.Skill s = featherSkill();
        Vec3 at = aim;
        aim = null;
        double r = s.param("radius", 1.8) + 0.4;
        int ticks = ticks(s.param("seconds", 6.0) * (alone() ? s.param("solo", 0.5) : 1.0));
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - at.x;
            double dz = p.getZ() - at.z;
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                EnemyCombat.strike(this, p, s.power(), null);
                AfflictionService.root(p, ticks, this);
                tipOnce("feather");
            }
        }
        level.sendParticles(SILVER, at.x, at.y + 0.6, at.z, 40, r * 0.4, 0.5, r * 0.4, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOL_PLACE, SoundSource.HOSTILE, 1.6F, 0.6F);
        startCooldown("feather", cooldown(s));
        action = Action.RECOVER;
        timer = 8;
    }

    /** 羽根の縛め：縫い止められた人のそばで、仲間がしゃがむと、ほどける（{@link AmemaruBoss#allyFrees}）。 */
    private void tickFeatherFree(ServerLevel level) {
        List<ServerPlayer> players = targets(level);
        for (ServerPlayer bound : players) {
            if (!bound.hasEffect(ModEffects.ROOTED.get())) {
                continue;
            }
            for (ServerPlayer helper : players) {
                if (allyFrees(bound, helper, 2.5)) {
                    bound.removeEffect(ModEffects.ROOTED.get());
                    level.sendParticles(ParticleTypes.END_ROD, bound.getX(), bound.getY() + 1.0, bound.getZ(), 16, 0.4, 0.5, 0.4, 0.04);
                    bound.displayClientMessage(Component.translatable("boss.amemaru.heaven_wing.freed").withStyle(ChatFormatting.AQUA), true);
                    break;
                }
            }
        }
    }

    @Override
    public void baseTick() {
        super.baseTick();
        if (!level().isClientSide() && level() instanceof ServerLevel level && leader() && tickCount % 10 == 0 && isAlive()) {
            tickFeatherFree(level);
        }
    }

    // ---- 双翼の挟撃（判断）

    /** 挟撃を始める（アルエから。ルエと一緒に。自動テストからも）。 */
    public boolean startPincer(ServerLevel level, HeavenWing rue) {
        EnemyDef.Skill s = pincerSkill();
        Vec3 c = center();
        double a = random.nextDouble() * Math.PI;
        double half = Math.min(s.range(), Math.max(6.0, arenaRadius() - 3.0));
        Vec3 off = new Vec3(Math.cos(a) * half, 0.0, Math.sin(a) * half);
        int windup = Math.max(30, s.windupTicks());
        startPincerSide(level, c.add(off), c, windup);
        rue.startPincerSide(level, c.subtract(off), c, windup);
        startCooldown("pincer", cooldown(s));
        GroundMarker.place(level, c, (float) s.param("center", 2.5), windup, GroundMarker.KIND_SHARE);
        cue(level, Cue.AREA);
        announce("boss.amemaru.heaven_wing.pincer", ChatFormatting.GOLD);
        tipOnce("pincer");
        return true;
    }

    private void startPincerSide(ServerLevel level, Vec3 from, Vec3 center, int windup) {
        action = Action.PINCER;
        timer = windup;
        endStance();
        pincerFrom = from;
        pincerCenter = center;
        moveTo(from.x, center.y, from.z, 0.0F, 0.0F);
        faceTowards(center);
        lockedYaw = getYRot();
        setBusy(windup + 20);
        playAction("skill_pincer");
        GroundMarker.placeLane(level, position(), lockedYaw, (float) from.distanceTo(center), (float) pincerSkill().param("width", 3.0),
                windup);
        level.sendParticles(leader() ? GOLD : SILVER, getX(), getY() + 1.5, getZ(), 40, 1.0, 1.0, 1.0, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    private void tickPincer(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        if (!leader()) {
            // ルエはアルエを待つ（アルエが、2体の当たり判定と、ぶつかったあとを受け持つ）
            if (timer < -40) {
                pincerFrom = null;
                pincerCenter = null;
                action = Action.RECOVER;
                timer = 10;
            }
            return;
        }
        landPincer(level, targets(level));
    }

    /** 挟撃がまん中でぶつかる。まん中の円にだれかが立っていれば、2体ともよろめく。よろめいたら true（自動テストからも）。 */
    public boolean landPincer(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = pincerSkill();
        HeavenWing rue = partner();
        Vec3 c = pincerCenter == null ? center() : pincerCenter;
        double cr = s.param("center", 2.5) + 0.4;
        double width = s.param("width", 3.0);
        List<ServerPlayer> holders = new ArrayList<>();
        for (ServerPlayer p : players) {
            double dx = p.getX() - c.x;
            double dz = p.getZ() - c.z;
            if (dx * dx + dz * dz <= cr * cr && Math.abs(p.getY() - c.y) < 3.0) {
                holders.add(p);
            }
        }
        if (!holders.isEmpty()) {
            // まん中で受け止めた：受けた人は軽い一撃。2体はぶつかり合って止まる（攻めどき）
            for (ServerPlayer p : holders) {
                EnemyCombat.strike(this, p, s.power() * s.param("hold", 0.6), null);
            }
            collisions++;
            stun(level);
            if (rue != null) {
                rue.stun(level);
            }
            impactFx("pincer", TELEGRAPH_CIRCLE, c, 0.0F, (float) cr, 0.0F);
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.5, c.z, 1, 0.0, 0.0, 0.0, 0.0);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.6F);
            announce("boss.amemaru.heaven_wing.collide", ChatFormatting.AQUA, Math.round(s.param("stun", 6.0)));
        } else {
            // だれも受け止めなかった：両はしからの帯の上の人みなに強い一撃
            for (HeavenWing w : rue == null ? List.of(this) : List.of(this, rue)) {
                if (w.pincerFrom == null) {
                    continue;
                }
                Vec3 from = w.pincerFrom;
                Vec3 dir = c.subtract(from);
                double len = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
                if (len < 1.0E-3) {
                    continue;
                }
                Vec3 n = new Vec3(dir.x / len, 0.0, dir.z / len);
                for (ServerPlayer p : players) {
                    Vec3 rel = p.position().subtract(from);
                    double along = rel.x * n.x + rel.z * n.z;
                    double side = Math.abs(rel.x * n.z - rel.z * n.x);
                    if (along >= 0.0 && along <= len + 1.0 && side <= width / 2.0 + 0.4 && Math.abs(p.getY() - c.y) < 4.0) {
                        EnemyCombat.strike(this, p, s.power(), null);
                    }
                }
            }
            impactFx("pincer", TELEGRAPH_CIRCLE, c, 0.0F, (float) cr, 0.0F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.0F, 1.2F);
            action = Action.RECOVER;
            timer = 12;
            if (rue != null && rue.action == Action.PINCER) {
                rue.action = Action.RECOVER;
                rue.timer = 12;
            }
        }
        // ぶつかった所：2体はまん中で、少しずれて並ぶ
        moveTo(c.x - Math.cos(Math.toRadians(lockedYaw + 90)) * 1.5, c.y, c.z - Math.sin(Math.toRadians(lockedYaw + 90)) * 1.5, lockedYaw, 0.0F);
        if (rue != null) {
            rue.moveTo(c.x + Math.cos(Math.toRadians(lockedYaw + 90)) * 1.5, c.y, c.z + Math.sin(Math.toRadians(lockedYaw + 90)) * 1.5,
                    lockedYaw + 180.0F, 0.0F);
        }
        pincerFrom = null;
        pincerCenter = null;
        if (rue != null) {
            rue.pincerFrom = null;
            rue.pincerCenter = null;
        }
        return !holders.isEmpty();
    }

    private void stun(ServerLevel level) {
        action = Action.STUNNED;
        timer = ticks(pincerSkill().param("stun", 6.0));
        clearTelegraph();
        playAction("stunned");
        setStatus("stunned", (timer + 19) / 20);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight(), getZ(), 20, 0.6, 0.3, 0.6, 0.1);
    }

    // ---- 双翼の円舞（第3段階）

    /** 円舞を始める（アルエから。ルエと背中合わせ。自動テストからも）。 */
    public boolean startDance(ServerLevel level, HeavenWing rue) {
        EnemyDef.Skill s = danceSkill();
        Vec3 c = center();
        action = Action.DANCE;
        timer = Math.max(20, s.windupTicks()) + ticks(s.param("seconds", 4.0));
        setBusy(timer + 10);
        moveTo(c.x + 1.0, c.y, c.z, 0.0F, 0.0F);
        rue.action = Action.DANCE;
        rue.timer = timer;
        rue.setBusy(timer + 10);
        rue.moveTo(c.x - 1.0, c.y, c.z, 180.0F, 0.0F);
        danceYaw = random.nextFloat() * 360.0F;
        danceHit.clear();
        playAction("skill_dance");
        rue.playAction("skill_dance");
        setTelegraph(TELEGRAPH_LINE, Math.max(20, s.windupTicks()), danceYaw, (float) s.range(), (float) s.param("width", 2.4));
        rue.setTelegraph(TELEGRAPH_LINE, Math.max(20, s.windupTicks()), danceYaw + 180.0F, (float) s.range(), (float) s.param("width", 2.4));
        cue(level, Cue.AREA);
        announce("boss.amemaru.heaven_wing.dance", ChatFormatting.GOLD);
        startCooldown("dance", cooldown(s));
        return true;
    }

    private void tickDance(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (!leader()) {
            if (--timer <= 0) {
                action = Action.RECOVER;
                timer = 10;
                clearTelegraph();
            }
            return;
        }
        EnemyDef.Skill s = danceSkill();
        int windup = Math.max(20, s.windupTicks());
        int length = windup + ticks(s.param("seconds", 4.0));
        int elapsed = length - timer;
        HeavenWing rue = partner();
        if (elapsed >= windup) {
            float step = (float) s.param("turn", 6.0);
            danceYaw += step;
            if (elapsed % 4 == 0) {
                setTelegraph(TELEGRAPH_LINE, 6, danceYaw, (float) s.range(), (float) s.param("width", 2.4));
                if (rue != null) {
                    rue.setTelegraph(TELEGRAPH_LINE, 6, danceYaw + 180.0F, (float) s.range(), (float) s.param("width", 2.4));
                }
            }
            Vec3 c = center();
            for (float yaw : new float[]{danceYaw, danceYaw + 180.0F}) {
                Vec3 dir = Vec3.directionFromRotation(0.0F, yaw);
                for (ServerPlayer p : targets(level)) {
                    Vec3 rel = p.position().subtract(c);
                    double along = rel.x * dir.x + rel.z * dir.z;
                    double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
                    if (along >= 0.0 && along <= s.range() && side <= s.param("width", 2.4) / 2.0 + 0.3 && Math.abs(p.getY() - c.y) < 4.0
                            && danceHit.getOrDefault(p.getUUID(), -100) + 20 <= tickCount) {
                        danceHit.put(p.getUUID(), tickCount);
                        EnemyCombat.strike(this, p, s.power(), null);
                    }
                }
                if (elapsed % 3 == 0) {
                    for (int k = 2; k < (int) s.range(); k += 3) {
                        Vec3 p = c.add(dir.scale(k));
                        level.sendParticles(GOLD, p.x, p.y + 1.0, p.z, 1, 0.2, 0.2, 0.2, 0.0);
                    }
                }
            }
        }
        if (--timer <= 0) {
            clearTelegraph();
            danceHit.clear();
            action = Action.RECOVER;
            timer = 14;
        }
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
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        HeavenWing rue = partner();
        ServerPlayer top = players.isEmpty() ? null : players.get(0);
        clearTelegraph();
        action = Action.NONE;
        switch (name) {
            case "fall" -> {
                if (rue == null) {
                    return false;
                }
                fall(level, rue);
                return true;
            }
            case "fall_partner" -> {
                if (rue == null) {
                    return false;
                }
                rue.fall(level, this);
                return true;
            }
            case "both" -> {
                if (rue == null) {
                    return false;
                }
                fall(level, rue);
                rue.setEnemyHp(0.0);
                bothFall(level, rue, damageSources().generic());
                return true;
            }
            case "swap" -> {
                if (rue == null) {
                    return false;
                }
                swap(level, rue);
                return true;
            }
            case "skywind" -> {
                nextGust = 0;
                tickGust(level);
                return true;
            }
            case "pincer" -> {
                return rue != null && startPincer(level, rue);
            }
            case "dance" -> {
                return rue != null && startDance(level, rue);
            }
            default -> {
            }
        }
        if (top == null) {
            return false;
        }
        HeavenWing user = this;
        boolean bowSkill = name.equals("arrow") || name.equals("rain") || name.equals("gale") || name.equals("feather");
        if (bowSkill != bow() && rue != null) {
            user = rue;
        }
        user.clearTelegraph();
        user.action = Action.NONE;
        switch (name) {
            case "thrust" -> user.startThrust(level, top);
            case "sweep" -> user.startSweep(level, top);
            case "lance" -> user.startLance(level, top);
            case "arrow" -> user.startArrow(level, top);
            case "rain" -> user.startRain(level, players);
            case "gale" -> user.startGale(level, top);
            case "feather" -> user.startFeather(level, top);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** 全員を狙う技は、アルエだけが出す。墜ちている間・歌の間・挟撃と円舞の間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        HeavenWing rue = partner();
        return leader() && fallenTicks <= 0 && action != Action.SING && action != Action.PINCER && action != Action.DANCE
                && (rue == null || rue.fallenTicks <= 0 && rue.action != Action.SING);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (leader() && level() instanceof ServerLevel && reason.shouldDestroy()) {
            HeavenWing rue = partner();
            if (rue != null && rue.isAlive() && !rue.finishing) {
                rue.discard();
            }
        }
        super.remove(reason);
    }
}
