package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.tower.lab.LabBlocks;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 14階のボス「同期体の集合コーラス」（12月1日。Phase 0-A 9章の14階「実験の参加者の残響が融合した巨体。分裂した体がHPを共有し、
 * 均等に削らないと回復する。『わたしたちは、ひとつ。……くるしい』」）【補完】。見た目は、白い残響の人影がいくつも溶けあった巨体。
 * 胸に同期の装置の青い輪、背に椅子の背もたれのような板が輪に並ぶ。
 *
 * <ul>
 *   <li>第1段階（100〜70%）：手の群れ（前の扇）・斉唱の線（線の印。人の方へ3本）・嘆きの輪（まわりの円）・<b>同期の糸</b>（2人を白い糸で
 *       結ぶ。糸の間は、片方が受けた一撃を、もう片方も {@code thread.share} 倍受ける。{@code thread.break_range} より離れて
 *       {@code break_seconds} 秒たつか、回復役にほどかれると切れる）</li>
 *   <li>第2段階（70〜40%）：<b>分裂</b>（巨体が {@code split.parts} 体〈ひとりなら {@code solo_parts}〉に分かれ、実験場の輪の上に散る。
 *       HPはひとつ。{@code split.window} 秒ごとに体ごとの受けた量をくらべ、少ない体が {@code ratio} に届かなければ、その体が歌いはじめる。
 *       {@code sing} 秒のうちに {@code break} だけ削れば止まり、止めなければHPが {@code heal} 回復する。体を手分けして、均等に削る＝
 *       盾役も攻め手も、受け持つ体を分ける〈役割が入れ替わる段階〉）。{@code split.seconds} 秒で合わさり、{@code cooldown} 秒でまた分かれる</li>
 *   <li>第3段階（40%〜）：<b>全員同期の儀</b>（実験場の4つの封印盤〈階の定義の {@code boss_marks.consoles}〉が光り、{@code rite.seconds} 秒の
 *       うちに、4つが同時に構えになれば〈構えは {@code hold} 秒。ひとりなら {@code solo_hold} 秒〉儀が破れて {@code stop} 秒止まり、
 *       {@code stop_taken} 倍受ける。間に合わなければ「全員同期」：みんなに力 {@code rite.power}・ロスト状態「乱れ」・{@code sync_seconds} 秒の
 *       痛みの共有。しくじると一番強い一撃）。{@code cooldown} 秒ごと。間に同期の糸と斉唱の線。4つの封印は、14階の封印と同じ答え</li>
 *   <li>全員を狙う技：一斉の印・大技（{@code tools/datagen/add_party_attacks.py}）。止まっている間・儀の間・分かれている間は出さない</li>
 * </ul>
 */
public class Chorus extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("hands", "lines", "wail", "thread", "split", "rite");
    /** 管理者のコマンドの確かめ用（封印盤をすべて構えたことにする・合わさる）。 */
    public static final List<String> CHECKS = List.of("consoles", "merge", "sing");
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(Chorus.class, EntityDataSerializers.BYTE);
    private static final int FLAG_SPLIT = 1;
    private static final int FLAG_RITE = 2;
    private static final int FLAG_STOPPED = 4;
    private static final DustParticleOptions SYNC = new DustParticleOptions(new Vector3f(0.6F, 0.85F, 1.0F), 1.6F);
    private static final DustParticleOptions THREAD = new DustParticleOptions(new Vector3f(0.95F, 0.97F, 1.0F), 0.9F);
    private static final DustParticleOptions SONG = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.4F), 1.6F);
    private static final String CENTER = "center";
    private static final String CONSOLES = "consoles";

    private enum Action { NONE, HANDS, LINES, WAIL, STOPPED, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    private final List<float[]> lanes = new ArrayList<>();
    private final Set<String> tips = new HashSet<>();
    // 同期の糸
    @Nullable
    private UUID threadA;
    @Nullable
    private UUID threadB;
    private int threadTicks;
    private int apartTicks;
    private int threadsCut;
    // 分裂
    private boolean split;
    private int splitTicks;
    private int nextSplit;
    private final List<UUID> parts = new ArrayList<>();
    private final double[] tally = new double[4];
    private int windowTicks;
    /** 歌っている体（0 は自分・1〜は分かれた体。-1 は誰も歌っていない）。 */
    private int singer = -1;
    private int singTicks;
    private double singTaken;
    private int songs;
    private int songsBroken;
    // 全員同期の儀
    private boolean rite;
    private int riteTicks;
    private int nextRite;
    private final long[] armedUntil = new long[4];
    private int syncTicks;
    private int ritesBroken;
    private int ritesFailed;

    public Chorus(EntityType<? extends Chorus> type, Level level) {
        super(type, level, BossEvent.BossBarColor.WHITE);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "chorus";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_hands", "skill_lines", "skill_wail", "skill_thread", "skill_split", "skill_rite", "skill_sing", "stopped"};
    }

    @Override
    protected boolean acting() {
        return action != Action.NONE;
    }

    /** 全員を狙う技は、止まっている間・儀の間・分かれている間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return action != Action.STOPPED && !rite && !split;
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

    @Override
    public Map<String, Boolean> boneToggles() {
        byte flags = entityData.get(DATA_FLAGS);
        return Map.of("halo_rite", (flags & FLAG_RITE) != 0, "halo_split", (flags & FLAG_SPLIT) != 0);
    }

    private void setFlag(int flag, boolean on) {
        byte now = entityData.get(DATA_FLAGS);
        byte next = (byte) (on ? now | flag : now & ~flag);
        if (next != now) {
            entityData.set(DATA_FLAGS, next);
        }
    }

    public boolean splitting() {
        return split;
    }

    public boolean riteActive() {
        return rite;
    }

    public boolean stopped() {
        return action == Action.STOPPED;
    }

    public int songs() {
        return songs;
    }

    public int songsBroken() {
        return songsBroken;
    }

    public int ritesBroken() {
        return ritesBroken;
    }

    public int ritesFailed() {
        return ritesFailed;
    }

    public int threadsCut() {
        return threadsCut;
    }

    public int singer() {
        return singer;
    }

    // ---------------------------------------------------------------- 技の数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill handsSkill() {
        return skill("hands", 1.25, 1.0, 3.6, 6.5);
    }

    private EnemyDef.Skill linesSkill() {
        return skill("lines", 1.3, 1.6, 13.0, 34.0);
    }

    private EnemyDef.Skill wailSkill() {
        return skill("wail", 1.3, 1.4, 12.0, 8.0);
    }

    private EnemyDef.Skill threadSkill() {
        return skill("thread", 0.0, 0.0, 24.0, 40.0);
    }

    private EnemyDef.Skill splitSkill() {
        return skill("split", 0.0, 0.0, 25.0, 22.0);
    }

    private EnemyDef.Skill riteSkill() {
        return skill("rite", 2.4, 0.0, 50.0, 0.0);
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

    private Vec3 center() {
        List<Vec3> list = marks(CENTER);
        return list.isEmpty() ? position() : list.get(0);
    }

    private List<BlockPos> consoleBlocks() {
        BossRoom room = room();
        if (room == null) {
            return List.of();
        }
        List<BlockPos> list = new ArrayList<>();
        for (BlockPos p : room.floor().features().bossMarks(CONSOLES)) {
            list.add(room.floor().world(p));
        }
        return list;
    }

    private List<ServerPlayer> targets(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        BossRoom room = room();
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

    private boolean alone() {
        BossRoom room = room();
        return SoloTest.on() || room == null || SoloTest.aloneInFight(room.participants());
    }

    private void tipOnce(String key) {
        if (tips.add(key)) {
            tip("boss.amemaru.chorus.tip." + key);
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

    // ---------------------------------------------------------------- 当てる（同期の糸・全員同期の痛みの共有）

    /** 技を当てる。糸で結ばれた相手・全員同期の間のほかの人も、分けて受ける。 */
    private boolean hit(ServerLevel level, ServerPlayer player, double power) {
        if (!EnemyCombat.strike(this, player, power, null)) {
            return false;
        }
        ServerPlayer partner = threadPartner(level, player);
        if (partner != null) {
            EnemyCombat.strike(this, partner, power * threadSkill().param("share", 0.6), null);
            drawThread(level, player, partner, 10);
        }
        if (syncTicks > 0) {
            double share = riteSkill().param("sync_share", 0.3);
            for (ServerPlayer other : targets(level)) {
                if (other != player && other != partner) {
                    EnemyCombat.strike(this, other, power * share, null);
                }
            }
        }
        return true;
    }

    @Nullable
    private ServerPlayer threadPartner(ServerLevel level, ServerPlayer player) {
        if (threadTicks <= 0 || threadA == null || threadB == null) {
            return null;
        }
        UUID other = player.getUUID().equals(threadA) ? threadB : player.getUUID().equals(threadB) ? threadA : null;
        return other == null ? null : level.getServer().getPlayerList().getPlayer(other);
    }

    // ---------------------------------------------------------------- 戦いの始まり・終わり

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        tips.clear();
        clearThread();
        endSplit(level, false);
        endRite(level);
        syncTicks = 0;
        startCooldown("lines", ticks(linesSkill().param("first", 8.0)));
        startCooldown("wail", ticks(wailSkill().param("first", 5.0)));
        startCooldown("thread", ticks(threadSkill().param("first", 12.0)));
        line("boss.amemaru.chorus.line.start");
        tipOnce("thread");
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from) {
            return;
        }
        clearTelegraph();
        if (action == Action.STOPPED) {
            action = Action.NONE;
            setFlag(FLAG_STOPPED, false);
        }
        if (to == 2) {
            line("boss.amemaru.chorus.line.phase2");
            tipOnce("split");
            startSplit(level);
        } else {
            endSplit(level, true);
            line("boss.amemaru.chorus.line.phase3");
            tipOnce("rite");
            nextRite = 40;
        }
        action = Action.RECOVER;
        timer = 30;
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearTelegraph();
        action = Action.NONE;
        lanes.clear();
        clearThread();
        if (level() instanceof ServerLevel level) {
            endSplit(level, false);
            endRite(level);
        }
        syncTicks = 0;
        setFlag(FLAG_SPLIT | FLAG_RITE | FLAG_STOPPED, false);
        setStatus("", 0);
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        clearThread();
        endSplit(level, false);
        endRite(level);
        line("boss.amemaru.chorus.line.defeat");
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        if (level() instanceof ServerLevel level) {
            endSplit(level, false);
            endRite(level);
        }
        super.die(source);
    }

    /** 受けるダメージの倍率：儀が破れて止まっている間は多く受ける。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (action == Action.STOPPED) {
            return riteSkill().param("stop_taken", 1.6);
        }
        return 1.0;
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (split && amount > 0.0) {
            noteBody(0, amount);
        }
    }

    // ---------------------------------------------------------------- 同期の糸

    private void startThread(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill thread = threadSkill();
        startCooldown("thread", cooldown(thread));
        if (players.size() < 2) {
            return;
        }
        List<ServerPlayer> pool = new ArrayList<>(players);
        ServerPlayer a = pool.remove(random.nextInt(pool.size()));
        ServerPlayer b = pool.remove(random.nextInt(pool.size()));
        threadA = a.getUUID();
        threadB = b.getUUID();
        threadTicks = ticks(thread.param("seconds", 8.0));
        apartTicks = 0;
        playAction("skill_thread");
        drawThread(level, a, b, 30);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        for (ServerPlayer p : List.of(a, b)) {
            p.displayClientMessage(Component.translatable("boss.amemaru.chorus.threaded",
                    (p == a ? b : a).getDisplayName()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD), true);
        }
        tipOnce("thread");
    }

    /** 自動テスト：糸を、決めた2人に結ぶ。 */
    public void testThread(ServerPlayer a, ServerPlayer b) {
        threadA = a.getUUID();
        threadB = b.getUUID();
        threadTicks = ticks(threadSkill().param("seconds", 8.0));
        apartTicks = 0;
    }

    public boolean threaded(ServerPlayer player) {
        return threadTicks > 0 && (player.getUUID().equals(threadA) || player.getUUID().equals(threadB));
    }

    private void tickThread(ServerLevel level) {
        if (threadTicks <= 0) {
            return;
        }
        ServerPlayer a = threadA == null ? null : level.getServer().getPlayerList().getPlayer(threadA);
        ServerPlayer b = threadB == null ? null : level.getServer().getPlayerList().getPlayer(threadB);
        if (a == null || b == null || !a.isAlive() || !b.isAlive()) {
            clearThread();
            return;
        }
        if (--threadTicks <= 0) {
            clearThread();
            return;
        }
        if (threadTicks % 4 == 0) {
            drawThread(level, a, b, 1);
        }
        EnemyDef.Skill thread = threadSkill();
        if (a.distanceTo(b) >= thread.param("break_range", 16.0)) {
            if (++apartTicks >= ticks(thread.param("break_seconds", 2.0))) {
                cutThread(level, a, b);
            }
        } else {
            apartTicks = 0;
        }
    }

    private void cutThread(ServerLevel level, ServerPlayer a, ServerPlayer b) {
        threadsCut++;
        for (ServerPlayer p : List.of(a, b)) {
            p.displayClientMessage(Component.translatable("boss.amemaru.chorus.thread_cut").withStyle(ChatFormatting.AQUA), true);
            level.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.2, p.getZ(), 14, 0.3, 0.4, 0.3, 0.1);
        }
        level.playSound(null, a.getX(), a.getY(), a.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.2F, 1.4F);
        clearThread();
    }

    private void clearThread() {
        threadA = null;
        threadB = null;
        threadTicks = 0;
        apartTicks = 0;
    }

    private void drawThread(ServerLevel level, ServerPlayer a, ServerPlayer b, int density) {
        Vec3 from = a.position().add(0.0, 1.2, 0.0);
        Vec3 to = b.position().add(0.0, 1.2, 0.0);
        Vec3 step = to.subtract(from);
        int n = (int) Math.max(4, Math.min(80, step.length() * 2.0));
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(step.scale(i / (double) n));
            level.sendParticles(THREAD, p.x, p.y, p.z, Math.max(1, density / 10), 0.02, 0.02, 0.02, 0.0);
        }
    }

    /** 回復役にほどかれた人の糸は、切れる（{@code job.HealService#cleanse} から）。 */
    public static void onCleansed(ServerPlayer target, @Nullable ServerPlayer caster) {
        if (caster == null) {
            return;
        }
        for (Chorus boss : target.serverLevel().getEntitiesOfClass(Chorus.class, target.getBoundingBox().inflate(80.0))) {
            if (boss.isAlive() && boss.threaded(target)) {
                ServerPlayer a = boss.threadA == null ? null : target.server.getPlayerList().getPlayer(boss.threadA);
                ServerPlayer b = boss.threadB == null ? null : target.server.getPlayerList().getPlayer(boss.threadB);
                if (a != null && b != null) {
                    boss.cutThread(target.serverLevel(), a, b);
                } else {
                    boss.clearThread();
                }
            }
        }
    }

    // ---------------------------------------------------------------- 分裂（第2段階）

    /** 体の数（ひとりなら少ない）。 */
    private int bodies() {
        EnemyDef.Skill s = splitSkill();
        int n = (int) Math.round(alone() ? s.param("solo_parts", 2.0) : s.param("parts", 3.0));
        return Math.max(2, Math.min(4, n));
    }

    /** 分かれる（自動テストからも）。 */
    public void startSplit(ServerLevel level) {
        if (split) {
            return;
        }
        EnemyDef.Skill s = splitSkill();
        int n = bodies();
        Vec3 c = center();
        // 部屋のないとき（自動テスト）は、読みこまれている近くに分かれる（22ブロック先は、読みこまれていないことがある）
        double r = room() == null ? Math.min(s.range(), 4.0) : s.range();
        double base = random.nextDouble() * Math.PI * 2.0;
        split = true;
        splitTicks = ticks(s.param("seconds", 50.0) * (alone() ? 1.3 : 1.0));
        windowTicks = 0;
        singer = -1;
        java.util.Arrays.fill(tally, 0.0);
        setFlag(FLAG_SPLIT, true);
        playAction("skill_split");
        clearTelegraph();
        action = Action.RECOVER;
        timer = 20;
        for (int i = 0; i < n; i++) {
            double a = base + Math.PI * 2.0 * i / n;
            Vec3 at = new Vec3(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r);
            if (i == 0) {
                level.sendParticles(SYNC, getX(), getY() + 2.0, getZ(), 60, 1.2, 1.6, 1.2, 0.0);
                moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
                getNavigation().stop();
                continue;
            }
            ChorusPart part = ModEntities.CHORUS_PART.get().create(level);
            if (part == null) {
                continue;
            }
            part.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
            part.bind(this, i);
            level.addFreshEntity(part);
            parts.add(part.getUUID());
            level.sendParticles(SYNC, at.x, at.y + 2.0, at.z, 60, 1.2, 1.6, 1.2, 0.0);
        }
        level.playSound(null, c.x, c.y, c.z, SoundEvents.ALLAY_DEATH, SoundSource.HOSTILE, 2.0F, 0.4F);
        line("boss.amemaru.chorus.line.split");
    }

    /** 合わさる（分かれた体を消す）。{@code announce}：合わさったと知らせる。 */
    public void endSplit(ServerLevel level, boolean announce) {
        for (UUID id : parts) {
            if (level.getEntity(id) instanceof ChorusPart part) {
                level.sendParticles(SYNC, part.getX(), part.getY() + 2.0, part.getZ(), 40, 1.0, 1.4, 1.0, 0.0);
                part.discard();
            }
        }
        parts.clear();
        boolean was = split;
        split = false;
        singer = -1;
        setFlag(FLAG_SPLIT, false);
        if (was) {
            Vec3 c = center();
            moveTo(c.x, c.y, c.z, getYRot(), 0.0F);
            nextSplit = cooldown(splitSkill());
            if (announce) {
                line("boss.amemaru.chorus.line.merge");
            }
        }
    }

    /** 分かれた体の数（生きているもの。自動テスト）。 */
    public List<ChorusPart> partsAlive(ServerLevel level) {
        List<ChorusPart> list = new ArrayList<>();
        for (UUID id : parts) {
            if (level.getEntity(id) instanceof ChorusPart part && part.isAlive()) {
                list.add(part);
            }
        }
        return list;
    }

    /** 分かれた体が受けたダメージ（HPはひとつ。体ごとの量を数える）。 */
    void partDamaged(ChorusPart part, @Nullable Entity attacker, double amount) {
        if (!isAlive() || amount <= 0.0) {
            return;
        }
        setEnemyHp(Math.max(0.0, getEnemyHp() - amount));
        super.onDamagedBy(attacker, amount);
        noteBody(part.index(), amount);
        if (getEnemyHp() <= 0.0) {
            invulnerableTime = 0;
            hurt(damageSources().generic(), Float.MAX_VALUE);
        }
    }

    private void noteBody(int index, double amount) {
        if (index >= 0 && index < tally.length) {
            tally[index] += amount;
        }
        if (singer == index) {
            singTaken += amount;
        }
    }

    private void tickSplit(ServerLevel level) {
        if (!split) {
            if (phase() == 2 && --nextSplit <= 0) {
                startSplit(level);
            }
            return;
        }
        if (--splitTicks <= 0) {
            endSplit(level, true);
            return;
        }
        // 体のまわりの光（どの体かが分かるように）
        if (splitTicks % 10 == 0) {
            level.sendParticles(SYNC, getX(), getY() + getBbHeight() + 0.5, getZ(), 6, 0.4, 0.2, 0.4, 0.0);
        }
        EnemyDef.Skill s = splitSkill();
        if (singer >= 0) {
            tickSong(level, s);
            return;
        }
        if (++windowTicks < ticks(s.param("window", 6.0))) {
            return;
        }
        windowTicks = 0;
        int n = 1 + parts.size();
        double total = 0.0;
        int least = 0;
        for (int i = 0; i < n && i < tally.length; i++) {
            total += tally[i];
            if (tally[i] < tally[least]) {
                least = i;
            }
        }
        double avg = total / n;
        double leastValue = tally[least];
        java.util.Arrays.fill(tally, 0.0);
        if (total < getEnemyMaxHp() * s.param("min", 0.01) || leastValue >= avg * s.param("ratio", 0.5)) {
            return;
        }
        startSong(level, least);
    }

    /** 体が歌いはじめる（自動テストからも）。 */
    public void startSong(ServerLevel level, int index) {
        EnemyDef.Skill s = splitSkill();
        singer = index;
        singTicks = ticks(s.param("sing", 2.5));
        singTaken = 0.0;
        Entity body = body(level, index);
        if (body == null) {
            singer = -1;
            return;
        }
        if (body instanceof ChorusPart part) {
            part.singFx(singTicks);
        } else {
            playAction("skill_sing");
            setTelegraph(TELEGRAPH_CIRCLE, singTicks, getYRot(), 4.0F);
        }
        level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.0F, 1.2F);
        announce("boss.amemaru.chorus.singing", ChatFormatting.GOLD);
        tipOnce("even");
    }

    private void tickSong(ServerLevel level, EnemyDef.Skill s) {
        Entity body = body(level, singer);
        if (body == null) {
            singer = -1;
            return;
        }
        if (singTicks % 4 == 0) {
            level.sendParticles(SONG, body.getX(), body.getY() + body.getBbHeight() * 0.6, body.getZ(), 8, 0.8, 0.8, 0.8, 0.0);
        }
        if (singTaken >= getEnemyMaxHp() * s.param("break", 0.012)) {
            songsBroken++;
            singer = -1;
            clearTelegraph();
            level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.6F, 0.8F);
            announce("boss.amemaru.chorus.song_broken", ChatFormatting.AQUA);
            return;
        }
        if (--singTicks > 0) {
            return;
        }
        finishSong(level);
    }

    /** 歌い終えた：HPが回復する（自動テストからも）。回復した量。 */
    public double finishSong(ServerLevel level) {
        EnemyDef.Skill s = splitSkill();
        singer = -1;
        clearTelegraph();
        songs++;
        double heal = getEnemyMaxHp() * s.param("heal", 0.05);
        setEnemyHp(Math.min(getEnemyMaxHp(), getEnemyHp() + heal));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2.0, getZ(), 30, 1.2, 1.4, 1.2, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 1.5F);
        announce("boss.amemaru.chorus.healed", ChatFormatting.RED);
        return heal;
    }

    @Nullable
    private Entity body(ServerLevel level, int index) {
        if (index == 0) {
            return this;
        }
        for (UUID id : parts) {
            if (level.getEntity(id) instanceof ChorusPart part && part.index() == index && part.isAlive()) {
                return part;
            }
        }
        return null;
    }

    /** 自動テスト：体ごとの受けた量。 */
    public double tally(int index) {
        return index >= 0 && index < tally.length ? tally[index] : 0.0;
    }

    // ---------------------------------------------------------------- 全員同期の儀（第3段階）

    /** 儀を始める（自動テストからも）。 */
    public void startRite(ServerLevel level) {
        if (rite) {
            return;
        }
        EnemyDef.Skill s = riteSkill();
        rite = true;
        riteTicks = ticks(s.param("seconds", 30.0) * (alone() ? 1.6 : 1.0));
        java.util.Arrays.fill(armedUntil, 0L);
        setFlag(FLAG_RITE, true);
        playAction("skill_rite");
        clearTelegraph();
        action = Action.RECOVER;
        timer = 10;
        cue(level, Cue.AREA);
        for (BlockPos pos : consoleBlocks()) {
            setConsole(level, pos, LabBlocks.IDLE);
            level.sendParticles(SYNC, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 30, 0.4, 1.0, 0.4, 0.0);
        }
        line("boss.amemaru.chorus.line.rite");
        tipOnce("rite");
    }

    /** 封印盤を構える（{@link LabBlocks.Console} の右クリックから）。 */
    public static void useConsole(ServerPlayer player, int index, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        for (Chorus boss : level.getEntitiesOfClass(Chorus.class, new AABB(pos).inflate(90.0))) {
            if (boss.isAlive()) {
                boss.armConsole(level, player, index);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("boss.amemaru.chorus.console_idle").withStyle(ChatFormatting.GRAY), true);
    }

    /** 実験場の封印盤を構える（自動テストからも）。構えたら true。 */
    public boolean armConsole(ServerLevel level, @Nullable ServerPlayer player, int index) {
        if (!rite || index < 0 || index >= armedUntil.length) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("boss.amemaru.chorus.console_idle").withStyle(ChatFormatting.GRAY), true);
            }
            return false;
        }
        EnemyDef.Skill s = riteSkill();
        int n = targets(level).size();
        double hold = alone() ? s.param("solo_hold", 25.0) : n <= 2 ? s.param("hold_2", 14.0) : n == 3 ? s.param("hold_3", 9.0)
                : s.param("hold", 6.0);
        if (player != null) {
            // 12月1日：14階のレアのお守り「同じ日付の名札」を持つ人が構えると、構えが長く続く
            hold *= 1.0 + jp.amemaru.lostconnection.equipment.GearEffects.sealHold(player) / 100.0;
        }
        long now = level.getGameTime();
        armedUntil[index] = now + ticks(hold);
        List<BlockPos> blocks = consoleBlocks();
        if (index < blocks.size()) {
            BlockPos pos = blocks.get(index);
            setConsole(level, pos, LabBlocks.ARMED);
            level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.2F, 0.7F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.05);
        }
        int armed = armedCount(now);
        announce("boss.amemaru.chorus.console_armed", ChatFormatting.GOLD, armed, Math.min(4, Math.max(1, blocks.size())));
        if (armed >= Math.max(1, Math.min(armedUntil.length, blocks.size()))) {
            breakRite(level);
        }
        return true;
    }

    private int armedCount(long now) {
        int n = 0;
        int count = Math.min(armedUntil.length, Math.max(1, consoleBlocks().size()));
        for (int i = 0; i < count; i++) {
            if (armedUntil[i] > now) {
                n++;
            }
        }
        return n;
    }

    /** 儀が破れた：止まって、多く受ける。 */
    private void breakRite(ServerLevel level) {
        EnemyDef.Skill s = riteSkill();
        ritesBroken++;
        rite = false;
        setFlag(FLAG_RITE, false);
        for (BlockPos pos : consoleBlocks()) {
            setConsole(level, pos, LabBlocks.RELEASED);
        }
        clearTelegraph();
        action = Action.STOPPED;
        timer = ticks(s.param("stop", 10.0));
        setFlag(FLAG_STOPPED, true);
        playAction("stopped");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.5, getZ(), 80, 1.5, 2.0, 1.5, 0.1);
        line("boss.amemaru.chorus.line.broken");
        announce("boss.amemaru.chorus.stopped", ChatFormatting.GREEN);
        nextRite = cooldown(s);
    }

    /** 間に合わなかった：全員同期（みんなに強い一撃・乱れ・痛みの共有）。 */
    private void failRite(ServerLevel level) {
        EnemyDef.Skill s = riteSkill();
        ritesFailed++;
        rite = false;
        setFlag(FLAG_RITE, false);
        for (BlockPos pos : consoleBlocks()) {
            setConsole(level, pos, LabBlocks.IDLE);
        }
        impactFx("sync", TELEGRAPH_CIRCLE, center(), 0.0F, 50.0F, 0.0F);
        syncTicks = ticks(s.param("sync_seconds", 6.0));
        int disorder = ticks(s.param("disorder", 10.0));
        for (ServerPlayer player : targets(level)) {
            EnemyCombat.strike(this, player, s.power(), null);
            LostService.inflict(player, ModEffects.LOST_DISORDER.get(), disorder);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0F, 0.6F);
        line("boss.amemaru.chorus.line.sync");
        announce("boss.amemaru.chorus.synced", ChatFormatting.RED);
        nextRite = cooldown(s);
    }

    /** 自動テスト：儀の時間が切れたことにする（間に合わなかった：全員同期）。 */
    /** 自動テスト：封印盤 {@code index} の構えが切れるまでの tick（構えていなければ 0 以下）。 */
    public long testArmedLeft(ServerLevel level, int index) {
        return index < 0 || index >= armedUntil.length ? 0L : armedUntil[index] - level.getGameTime();
    }

    public void testFailRite(ServerLevel level) {
        if (rite) {
            failRite(level);
        }
    }

    /** 自動テスト：全員同期の痛みの共有が続いているか。 */
    public boolean synced() {
        return syncTicks > 0;
    }

    private void endRite(ServerLevel level) {
        rite = false;
        setFlag(FLAG_RITE, false);
        for (BlockPos pos : consoleBlocks()) {
            setConsole(level, pos, LabBlocks.IDLE);
        }
        java.util.Arrays.fill(armedUntil, 0L);
    }

    private void setConsole(ServerLevel level, BlockPos pos, int mode) {
        if (!level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof LabBlocks.Console && state.getValue(LabBlocks.MODE) != mode) {
            level.setBlock(pos, state.setValue(LabBlocks.MODE, mode), Block.UPDATE_ALL);
        }
    }

    private void tickRite(ServerLevel level) {
        if (!rite) {
            if (phase() >= 3 && action != Action.STOPPED && --nextRite <= 0) {
                startRite(level);
            }
            return;
        }
        long now = level.getGameTime();
        List<BlockPos> blocks = consoleBlocks();
        for (int i = 0; i < Math.min(armedUntil.length, blocks.size()); i++) {
            if (armedUntil[i] > 0L && armedUntil[i] <= now) {
                armedUntil[i] = 0L;
                setConsole(level, blocks.get(i), LabBlocks.IDLE);
            }
        }
        if (riteTicks % 20 == 0) {
            Vec3 c = center();
            level.sendParticles(SYNC, c.x, c.y + 6.0, c.z, 10, 3.0, 2.0, 3.0, 0.0);
        }
        if (--riteTicks <= 0) {
            failRite(level);
        }
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.6), getY() + getBbHeight() * random.nextDouble(), getRandomZ(0.6), 0.0,
                        0.02, 0.0);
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
        tickThread(level);
        if (syncTicks > 0) {
            syncTicks--;
        }
        if (phase() == 2) {
            tickSplit(level);
        }
        if (phase() >= 3) {
            tickRite(level);
        }
        if (tickCount % 10 == 0) {
            if (action == Action.STOPPED) {
                setStatus("open_stopped", (timer + 19) / 20);
            } else if (rite) {
                setStatus("rite_" + armedCount(level.getGameTime()), (riteTicks + 19) / 20);
            } else if (split) {
                setStatus(singer >= 0 ? "singing" : "split", (splitTicks + 19) / 20);
            } else {
                setStatus("watch", 0);
            }
        }
        switch (action) {
            case NONE -> choose(level);
            case HANDS -> tickHands(level);
            case LINES -> tickLines(level);
            case WAIL -> tickWail(level);
            case STOPPED -> {
                getNavigation().stop();
                if (--timer <= 0) {
                    action = Action.NONE;
                    setFlag(FLAG_STOPPED, false);
                    for (BlockPos pos : consoleBlocks()) {
                        setConsole(level, pos, LabBlocks.IDLE);
                    }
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
        if (ready("thread") && !split && players.size() >= 2) {
            startThread(level, players);
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        List<Action> options = new ArrayList<>();
        if (ready("hands") && distance <= handsSkill().range()) {
            options.add(Action.HANDS);
            options.add(Action.HANDS);
        }
        if (ready("wail") && distance <= wailSkill().range() + 2.0) {
            options.add(Action.WAIL);
        }
        if (ready("lines") && !split) {
            options.add(Action.LINES);
        }
        if (options.isEmpty()) {
            if (!split && distance > handsSkill().range() - 1.0) {
                getNavigation().moveTo(top, phase() >= 3 ? 1.05 : 0.9);
            }
            return;
        }
        getNavigation().stop();
        switch (options.get(random.nextInt(options.size()))) {
            case HANDS -> startHands(level, top);
            case WAIL -> startWail(level);
            case LINES -> startLines(level, players);
            default -> {
            }
        }
    }

    // ---- 手の群れ（前の扇）

    private void startHands(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill hands = handsSkill();
        action = Action.HANDS;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, hands.windupTicks());
        setBusy(timer + 8);
        playAction("skill_hands");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (hands.range() + getBbWidth() / 2.0), (float) hands.param("angle", 110.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ALLAY_ITEM_TAKEN, SoundSource.HOSTILE, 2.0F, 0.4F);
    }

    private void tickHands(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        impactFx("hands");
        clearTelegraph();
        EnemyDef.Skill hands = handsSkill();
        double half = hands.param("angle", 110.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= hands.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0) {
                hit(level, player, hands.power());
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 2.0F, 0.5F);
        startCooldown("hands", cooldown(hands));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 斉唱の線（人の方へ、まっすぐな線の印）

    private void startLines(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = linesSkill();
        action = Action.LINES;
        lanes.clear();
        timer = Math.max(10, s.windupTicks());
        int count = (int) Math.round(s.param("count", 3.0));
        float width = (float) s.param("width", 3.2);
        List<ServerPlayer> pool = new ArrayList<>(players);
        for (int i = 0; i < count; i++) {
            ServerPlayer p = pool.isEmpty() ? players.get(random.nextInt(players.size())) : pool.remove(random.nextInt(pool.size()));
            Vec3 d = p.position().subtract(position());
            float yaw = (float) (Math.toDegrees(Math.atan2(-d.x, d.z)) + (pool.isEmpty() && i > 0 ? (i % 2 == 0 ? 25.0 : -25.0) : 0.0));
            lanes.add(new float[]{yaw, width});
            GroundMarker.placeLane(level, position(), yaw, (float) s.range(), width, timer);
        }
        setBusy(timer + 6);
        playAction("skill_lines");
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void tickLines(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = linesSkill();
        Set<UUID> struck = new HashSet<>();
        for (float[] lane : lanes) {
            Vec3 dir = Vec3.directionFromRotation(0.0F, lane[0]);
            impactFx("lines", TELEGRAPH_LINE, position(), lane[0], (float) s.range(), lane[1]);
            for (ServerPlayer player : targets(level)) {
                Vec3 rel = player.position().subtract(position());
                double along = rel.x * dir.x + rel.z * dir.z;
                double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
                if (along >= 0.0 && along <= s.range() && side <= lane[1] / 2.0 + 0.4 && Math.abs(player.getY() - getY()) < 4.0
                        && struck.add(player.getUUID())) {
                    hit(level, player, s.power());
                }
            }
            for (int k = 2; k < (int) s.range(); k += 2) {
                Vec3 p = position().add(dir.scale(k));
                level.sendParticles(SYNC, p.x, p.y + 0.6, p.z, 2, 0.4, 0.3, 0.4, 0.0);
            }
        }
        lanes.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
        startCooldown("lines", cooldown(s));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 嘆きの輪（まわりの円）

    private void startWail(ServerLevel level) {
        EnemyDef.Skill s = wailSkill();
        action = Action.WAIL;
        timer = Math.max(1, s.windupTicks());
        setBusy(timer + 10);
        playAction("skill_wail");
        setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ALLAY_HURT, SoundSource.HOSTILE, 2.0F, 0.4F);
    }

    private void tickWail(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        impactFx("wail");
        clearTelegraph();
        EnemyDef.Skill s = wailSkill();
        double radius = s.range() + getBbWidth() / 2.0 + 0.4;
        for (ServerPlayer player : targets(level)) {
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - getY()) < 3.0 && hit(level, player, s.power())) {
                Vec3 away = player.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSqr() > 1.0E-4) {
                    away = away.normalize().scale(s.param("push", 1.0));
                    player.push(away.x, 0.35, away.z);
                    player.hurtMarked = true;
                }
            }
        }
        level.sendParticles(SYNC, getX(), getY() + 0.4, getZ(), 120, radius * 0.5, 0.2, radius * 0.5, 0.0);
        startCooldown("wail", cooldown(s));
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
        if ("consoles".equals(name)) {
            if (!rite) {
                return false;
            }
            for (int i = 0; i < Math.min(armedUntil.length, consoleBlocks().size()); i++) {
                armConsole(level, null, i);
            }
            return true;
        }
        if ("merge".equals(name)) {
            endSplit(level, true);
            return true;
        }
        if ("sing".equals(name)) {
            // 分かれている間：分かれた体（なければ本体）が歌いはじめる
            if (!split) {
                return false;
            }
            startSong(level, parts.isEmpty() ? 0 : 1);
            return singer >= 0;
        }
        clearTelegraph();
        action = Action.NONE;
        clearBusy();
        switch (name) {
            case "hands" -> startHands(level, players.get(0));
            case "lines" -> startLines(level, players);
            case "wail" -> startWail(level);
            case "thread" -> {
                if (players.size() < 2) {
                    return false;
                }
                startThread(level, players);
            }
            case "split" -> startSplit(level);
            case "rite" -> startRite(level);
            default -> {
                return false;
            }
        }
        return true;
    }
}
