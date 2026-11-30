package jp.amemaru.lostconnection.enemy.altar;

import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.ChargeGoal;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 防衛兵センチネル（5階の雑魚。Phase 0-A 9章「盾持ち」）。翠の結晶の目を持つ、白い石と青銅の兵。左腕に大きな塔の盾、右手に槍。
 *
 * <ul>
 *   <li>塔の盾：前（左右 {@code behavior.shield_angle}/2 度の内）から受けるダメージは {@code behavior.shield_taken}。
 *       後ろか横から攻める（はじめて弾かれた人に、手がかりを出す）</li>
 *   <li>盾打ち（bash。前の扇。押し返す）と、槍の突進（charge。短い一直線）</li>
 *   <li>防衛隊長（名のある魔物）：大きく、盾がさらに硬い。HPが半分を下回ると一度、防衛兵を {@code behavior.call} 体呼ぶ</li>
 *   <li>11月30日（ゲーム体験改善の5階の中ボス【提案】）：技 {@code formation}（隊列の号令）があると、盾を地に打ちつける予兆の輪のあと、
 *       輪（{@code range}）の中の人を打つ。{@code link} ブロックのうちに仲間がいる人は {@code linked_taken} 倍しか受けない
 *       （寄りそえば耐えられる＝ボスの「接続判定」を先に学ぶ）。まわりにひとりしかいないときは、だれも寄りそえないので、全員を寄りそったと数える</li>
 * </ul>
 */
public class Sentinel extends AmemaruMob {
    private static final Set<UUID> TOLD = new HashSet<>();
    private static final net.minecraft.core.particles.DustParticleOptions LINKED =
            new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.4F, 1.0F, 0.6F), 1.0F);
    private int lastClang;
    private boolean called;
    /** 11月30日：隊列の号令の予兆の残り（tick。-1 なら号令していない）と、次に号令できる時。 */
    private int formationLeft = -1;
    private int formationReady = 100;

    public Sentinel(EntityType<? extends Sentinel> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "sentinel";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge", "skill_call"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChargeGoal(this, SoundEvents.IRON_GOLEM_ATTACK));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "bash", "attack", TELEGRAPH_CONE, 1.0, SoundEvents.SHIELD_BLOCK));
    }

    /** 打った人が前にいれば、塔の盾で弾く。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (attacker == null) {
            return 1.0;
        }
        EnemyDef def = def();
        double angle = def == null ? 120.0 : def.behavior("shield_angle", 120.0);
        if (!inFront(attacker.position(), angle / 2.0)) {
            return 1.0;
        }
        clang(attacker);
        return def == null ? 0.25 : def.behavior("shield_taken", 0.25);
    }

    private void clang(Entity attacker) {
        if (!(level() instanceof ServerLevel level) || tickCount - lastClang < 4) {
            return;
        }
        lastClang = tickCount;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 0.8F + random.nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.CRIT, getX() - Math.sin(Math.toRadians(getYRot())) * 0.8, getY() + 1.2,
                getZ() + Math.cos(Math.toRadians(getYRot())) * 0.8, 6, 0.3, 0.4, 0.3, 0.1);
        if (attacker instanceof ServerPlayer player && TOLD.add(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.amemaru.sentinel.shield").withStyle(ChatFormatting.YELLOW), true);
        }
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        EnemyDef def = def();
        int count = def == null ? 0 : (int) Math.round(def.behavior("call", 0.0));
        if (count <= 0 || called || getEnemyHp() > getEnemyMaxHp() * 0.5 || !(level() instanceof ServerLevel level)) {
            return;
        }
        called = true;
        playAction("skill_call");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.2F, 1.4F);
        for (int i = 0; i < count; i++) {
            Sentinel guard = ModEntities.SENTINEL.get().create(level);
            if (guard == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / count + random.nextDouble();
            guard.moveTo(getX() + Math.cos(a) * 3.0, getY(), getZ() + Math.sin(a) * 3.0, random.nextFloat() * 360.0F, 0.0F);
            guard.setHome(BlockPos.containing(position()));
            guard.setTransient(true);
            level.addFreshEntity(guard);
            ServerPlayer target = topThreat();
            if (target != null) {
                guard.addThreat(target, 1.0);
            }
            level.sendParticles(ParticleTypes.CLOUD, guard.getX(), guard.getY() + 0.5, guard.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        }
    }

    /** 自動テスト用：呼んだか。 */
    public boolean testCalled() {
        return called;
    }

    // ---------------------------------------------------------------- 11月30日：隊列の号令（5階の中ボス）

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && isAlive()) {
            tickFormation(level);
        }
    }

    @Nullable
    private EnemyDef.Skill formation() {
        EnemyDef def = def();
        return def == null ? null : def.skills().get("formation");
    }

    /** 号令の予兆の最中か。 */
    public boolean ordering() {
        return formationLeft >= 0;
    }

    private void tickFormation(ServerLevel level) {
        EnemyDef.Skill skill = formation();
        if (skill == null) {
            return;
        }
        if (formationLeft >= 0) {
            getNavigation().stop();
            if (formationLeft % 5 == 0) {
                drawLinks(level, skill);
            }
            if (--formationLeft <= 0) {
                formationLeft = -1;
                release(level, skill);
            }
            return;
        }
        net.minecraft.world.entity.LivingEntity target = getTarget();
        if (target == null || isBusy() || isReturning() || tickCount < formationReady || distanceTo(target) > skill.range()) {
            return;
        }
        startFormation(level, skill);
    }

    private void startFormation(ServerLevel level, EnemyDef.Skill skill) {
        formationLeft = Math.max(10, skill.windupTicks());
        formationReady = tickCount + formationLeft + skill.cooldownTicks();
        setBusy(formationLeft + 10);
        setTelegraph(TELEGRAPH_CIRCLE, formationLeft, getYRot(), (float) skill.range());
        playAction("skill_call");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.4F, 1.8F);
        for (ServerPlayer player : near(level, skill.range() + 8.0)) {
            player.displayClientMessage(Component.translatable("message.amemaru.sentinel.formation").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** 予兆の間：寄りそっている人どうしを、緑の線で結ぶ。 */
    private void drawLinks(ServerLevel level, EnemyDef.Skill skill) {
        double link = skill.param("link", 6.0);
        List<ServerPlayer> players = near(level, skill.range() + 8.0);
        for (int i = 0; i < players.size(); i++) {
            for (int k = i + 1; k < players.size(); k++) {
                ServerPlayer a = players.get(i);
                ServerPlayer b = players.get(k);
                if (a.distanceTo(b) > link) {
                    continue;
                }
                net.minecraft.world.phys.Vec3 from = a.position().add(0.0, 1.0, 0.0);
                net.minecraft.world.phys.Vec3 to = b.position().add(0.0, 1.0, 0.0);
                int steps = Math.max(2, (int) Math.ceil(from.distanceTo(to) / 0.6));
                for (int s = 0; s <= steps; s++) {
                    net.minecraft.world.phys.Vec3 at = from.lerp(to, s / (double) steps);
                    level.sendParticles(LINKED, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    /** 号令の衝撃：輪の中の人を打つ。寄りそっている人は、少ししか受けない。 */
    private void release(ServerLevel level, EnemyDef.Skill skill) {
        double link = skill.param("link", 6.0);
        double linkedTaken = skill.param("linked_taken", 0.3);
        List<ServerPlayer> around = near(level, skill.range() + 24.0);
        boolean alone = around.size() <= 1;
        List<net.minecraft.world.phys.Vec3> others = new java.util.ArrayList<>();
        for (ServerPlayer p : around) {
            others.add(p.position());
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.4F);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2.0 * i / 24.0;
            level.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(a) * skill.range(), getY() + 0.3, getZ() + Math.sin(a) * skill.range(),
                    2, 0.2, 0.1, 0.2, 0.02);
        }
        for (ServerPlayer player : near(level, skill.range())) {
            boolean linked = alone || linked(player.position(), others, link);
            EnemyCombat.strike(this, player, skill.power() * (linked ? linkedTaken : 1.0), null);
            player.displayClientMessage(Component.translatable(linked ? "message.amemaru.sentinel.formation_linked"
                    : "message.amemaru.sentinel.formation_alone").withStyle(linked ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        }
    }

    /** {@code me} の {@code range} ブロックのうちに、ほかの人（{@code others}。自分の場所を含んでもよい）がいるか。 */
    public static boolean linked(net.minecraft.world.phys.Vec3 me, List<net.minecraft.world.phys.Vec3> others, double range) {
        for (net.minecraft.world.phys.Vec3 other : others) {
            double d = other.distanceTo(me);
            if (d > 1.0E-3 && d <= range) {
                return true;
            }
        }
        return false;
    }

    private List<ServerPlayer> near(ServerLevel level, double range) {
        List<ServerPlayer> list = new java.util.ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.distanceTo(this) <= range) {
                list.add(player);
            }
        }
        return list;
    }

    /** 自動テスト用：すぐに号令を始める（狙う相手がいなくても）。 */
    public void testStartFormation() {
        EnemyDef.Skill skill = formation();
        if (skill != null && level() instanceof ServerLevel level) {
            startFormation(level, skill);
        }
    }
}
