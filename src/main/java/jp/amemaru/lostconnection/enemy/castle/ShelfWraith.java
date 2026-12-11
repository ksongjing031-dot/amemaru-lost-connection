package jp.amemaru.lostconnection.enemy.castle;

import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import jp.amemaru.lostconnection.entity.GroundMarker;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Map;

/**
 * 書架霊（9階の雑魚。Phase 0-A 9章の9階「書架霊（ページが舞う亡霊。魔法攻撃）」）：王家の書庫の本から抜け出た亡霊。ほどけた頁が
 * まわりを舞い、顔のあるはずの所は白い空白【補完】。
 *
 * <ul>
 *   <li>宙に浮いて、少し離れた所から頁を撃つ（結晶蜂と同じ動き。技 {@code skills.needle}）。頁は<b>魔法</b>で、受ける人の守りの
 *       {@code behavior.pierce} を通り抜ける（鎧を通る魔法【補完】）</li>
 *   <li>頁に当たると、ロスト状態「薄れ」（味方の名前が「？？？」に見える。{@code behavior.fade_seconds} 秒）。9階のロストの侵食
 *       「名前と顔の空白」</li>
 *   <li>頁の嵐（{@code skills.storm}）：狙った人の足もとに印を出し、そこへ頁を渦巻かせる（範囲の魔法。当たると薄れ）</li>
 *   <li>綴じ手（名のある魔物。定義 {@code shelf_wraith_binder}）：頁の嵐に当たった人を、頁で綴じて
 *       {@code behavior.bind_seconds} 秒動けなくする</li>
 *   <li>11月30日（改善計画 B-7 の9階「綴じ手で『つながりを離すと弱る』を予習」【提案】）：綴じ手は戦いが始まると、
 *       {@code behavior.thread_count} 枚の「綴じられた頁」（定義 {@code shelf_wraith_page}）を呼び、綴じ糸でつなぐ。綴じ手から
 *       {@code behavior.thread_range} ブロックの中の頁は綴じ糸でつながり、硬い（{@code behavior.page_taken}）。つながった頁が1枚でも
 *       いる間は、綴じ手も硬い（{@code behavior.thread_ward}）。頁を引き離す（呼び声で引き連れる・縫い止めて綴じ手を離す・足払いで
 *       落とす）か倒して、綴じ糸がすべて切れると、綴じ手は「ほどける」（{@code behavior.unbound_seconds} 秒、動けず
 *       {@code behavior.unbound_taken} 倍受ける）。ボスの盾の誓いと同じ形</li>
 *   <li>11月30日：縫い止め・絡め糸（ROOTED）で、宙に浮いた書架霊も止まる</li>
 * </ul>
 */
public class ShelfWraith extends CrystalBee {
    /** 11月30日：綴じ手の綴じ糸の色（うすい青白い紙の色）。 */
    private static final net.minecraft.core.particles.DustParticleOptions THREAD = new net.minecraft.core.particles.DustParticleOptions(
            new org.joml.Vector3f(0.92F, 0.95F, 1.0F), 0.9F);
    /** 綴じ手：綴じた頁。頁：綴じた綴じ手。 */
    @javax.annotation.Nullable
    private java.util.List<java.util.UUID> pages;
    @javax.annotation.Nullable
    private java.util.UUID binder;
    /** 綴じ手：いま綴じ糸でつながっている頁の数（数え直す）。 */
    private int threaded;
    /** 綴じ手：ほどけている終わり・また綴じる時刻・また綴じてからほどけない終わり（ゲーム時刻）。 */
    private long unboundUntil;
    private long rebindAt;
    private long regroupUntil;
    /** 頁：足払いで落とされて、綴じ糸が切れている終わり（ゲーム時刻）。 */
    private long cutUntil;
    /** 綴じ手：戦いの外になってからの tick（頁を片づける）。 */
    private int calm;

    public ShelfWraith(EntityType<? extends ShelfWraith> type, Level level) {
        super(type, level);
    }

    // ---------------------------------------------------------------- 11月30日：綴じ手の綴じ糸（盾の誓いの予習）【提案】

    /** 綴じ手（名のある魔物）か。 */
    public boolean isBinder() {
        net.minecraft.resources.ResourceLocation id = variantId();
        return id != null && id.getPath().endsWith("_binder");
    }

    /** 綴じられた頁（綴じ手が呼ぶ）か。 */
    public boolean isPage() {
        net.minecraft.resources.ResourceLocation id = variantId();
        return id != null && id.getPath().endsWith("_page");
    }

    private java.util.List<java.util.UUID> pages() {
        if (pages == null) {
            pages = new java.util.ArrayList<>();
        }
        return pages;
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 綴じ手：いま綴じ糸でつながっている頁の数。 */
    public int threadedCount() {
        return threaded;
    }

    /** 綴じ手：ほどけているか（動けず、多く受ける）。 */
    public boolean unbound() {
        return unboundUntil > level().getGameTime();
    }

    /** 綴じ手：いま生きている頁。 */
    public java.util.List<ShelfWraith> livingPages(ServerLevel level) {
        java.util.List<ShelfWraith> list = new java.util.ArrayList<>();
        for (java.util.UUID id : pages()) {
            if (level.getEntity(id) instanceof ShelfWraith page && page.isAlive()) {
                list.add(page);
            }
        }
        return list;
    }

    /** 頁が、綴じ手と綴じ糸でつながっているか（綴じ手から決まった距離の中で、落とされていない）。 */
    private boolean threadedTo(ShelfWraith owner) {
        return owner.isAlive() && cutUntil <= level().getGameTime() && distanceTo(owner) <= owner.behavior("thread_range", 14.0)
                && Math.abs(getY() - owner.getY()) < 8.0;
    }

    /** 綴じ手：頁を呼ぶ（戦いが始まったとき・また綴じるとき。自動テストからも）。呼んだ数。 */
    public int summonPages(ServerLevel level, @javax.annotation.Nullable LivingEntity target) {
        int want = (int) Math.round(behavior("thread_count", 2.0)) - livingPages(level).size();
        int made = 0;
        for (int i = 0; i < want; i++) {
            ShelfWraith page = jp.amemaru.lostconnection.core.registry.ModEntities.SHELF_WRAITH.get().create(level);
            if (page == null) {
                continue;
            }
            double a = Math.PI * 2.0 * (i + 0.5) / Math.max(1, want) + random.nextDouble() * 0.4;
            Vec3 at = position().add(Math.cos(a) * 2.5, 0.6, Math.sin(a) * 2.5);
            page.moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
            page.setVariant(jp.amemaru.lostconnection.AmemaruMod.id("shelf_wraith_page"));
            page.setHome(blockPosition());
            page.setTransient(true);
            page.binder = getUUID();
            level.addFreshEntity(page);
            if (target instanceof ServerPlayer player) {
                page.addThreat(player, 1.0);
            }
            pages().add(page.getUUID());
            level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 0.5, at.z, 30, 0.4, 0.5, 0.4, 0.6);
            made++;
        }
        if (made > 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 1.6F, 0.8F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.0F, 0.7F);
            tell(level, "message.amemaru.shelf_wraith.threads", ChatFormatting.AQUA);
        }
        return made;
    }

    /** 綴じ手：頁を片づける（戦いの外・倒れたとき）。 */
    private void dropPages() {
        if (level() instanceof ServerLevel level) {
            for (ShelfWraith page : livingPages(level)) {
                level.sendParticles(ParticleTypes.ENCHANT, page.getX(), page.getY() + 0.5, page.getZ(), 20, 0.3, 0.4, 0.3, 0.5);
                page.discard();
            }
        }
        pages().clear();
        threaded = 0;
    }

    /** そばの人（24ブロック）に知らせる。 */
    private void tell(ServerLevel level, String key, ChatFormatting color) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0))) {
            player.displayClientMessage(Component.translatable(key).withStyle(color), true);
        }
    }

    /** 綴じ手：毎 tick（綴じ糸を数え、描き、ほどける）。自動テストからも呼べる。 */
    public void tickThreads(ServerLevel level) {
        long now = level.getGameTime();
        LivingEntity target = getTarget();
        if (target == null) {
            if (++calm > 200 && !pages().isEmpty()) {
                dropPages();
            }
        } else {
            calm = 0;
            if (livingPages(level).isEmpty() && now >= rebindAt && !unbound()) {
                if (summonPages(level, target) > 0) {
                    regroupUntil = now + Math.round(behavior("regroup_seconds", 5.0) * 20);
                }
            }
        }
        int before = threaded;
        threaded = 0;
        for (ShelfWraith page : livingPages(level)) {
            if (page.threadedTo(this)) {
                threaded++;
                if (tickCount % 3 == 0) {
                    drawThread(level, page);
                }
            }
        }
        pages().removeIf(id -> !(level.getEntity(id) instanceof ShelfWraith p) || !p.isAlive());
        if (before > 0 && threaded == 0 && !unbound() && now >= regroupUntil) {
            // 綴じ糸がすべて切れた：ほどける（攻めどき）
            unboundUntil = now + Math.round(behavior("unbound_seconds", 6.0) * 20);
            setBusy((int) (unboundUntil - now));
            getNavigation().stop();
            if (pages().isEmpty()) {
                rebindAt = unboundUntil + Math.round(behavior("rebind_seconds", 25.0) * 20);
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PUT, SoundSource.HOSTILE, 2.0F, 0.5F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.4F, 1.2F);
            level.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 1.0, getZ(), 80, 1.0, 1.0, 1.0, 1.0);
            tell(level, "message.amemaru.shelf_wraith.unbound", ChatFormatting.GOLD);
        }
        if (unbound()) {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().multiply(0.2, 0.0, 0.2).add(0.0, -0.03, 0.0));
            if (tickCount % 6 == 0) {
                level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight(), getZ(), 6, 0.5, 0.2, 0.5, 0.0);
            }
        }
    }

    /** 綴じ手と頁をつなぐ、白い綴じ糸。 */
    private void drawThread(ServerLevel level, ShelfWraith page) {
        Vec3 from = position().add(0.0, getBbHeight() * 0.6, 0.0);
        Vec3 to = page.position().add(0.0, page.getBbHeight() * 0.5, 0.0);
        Vec3 step = to.subtract(from);
        int n = Math.max(2, (int) (step.length() / 0.8));
        for (int i = 1; i < n; i++) {
            Vec3 at = from.add(step.scale((double) i / n));
            level.sendParticles(THREAD, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** 綴じ手：つながった頁がいる間は硬い。ほどけている間は多く受ける。頁：綴じ糸でつながっている間は硬い。 */
    @Override
    public double damageTakenMultiplier(@javax.annotation.Nullable net.minecraft.world.entity.Entity attacker) {
        double base = super.damageTakenMultiplier(attacker);
        if (isBinder()) {
            if (unbound()) {
                return base * behavior("unbound_taken", 1.5);
            }
            return threaded > 0 ? base * behavior("thread_ward", 0.4) : base;
        }
        if (binder != null && level() instanceof ServerLevel level && level.getEntity(binder) instanceof ShelfWraith owner
                && threadedTo(owner)) {
            if (attacker instanceof ServerPlayer && tickCount % 4 == 0) {
                level.sendParticles(THREAD, getX(), getY() + getBbHeight() * 0.5, getZ(), 6, 0.3, 0.3, 0.3, 0.0);
            }
            return base * owner.behavior("page_taken", 0.25);
        }
        return base;
    }

    /** 頁：アーチャーの縫い止めで止まる（綴じ手を離せば糸が切れる）・ローグの足払いで落ちて、しばらく綴じ糸が切れる。 */
    @Override
    public void onPlayerSkill(net.minecraft.resources.ResourceLocation skill, ServerPlayer caster) {
        if (binder != null && skill.getPath().equals("rogue/hamstring") && level() instanceof ServerLevel level) {
            cutUntil = level.getGameTime() + Math.round(behavior("cut_seconds", 3.0) * 20);
            level.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 0.5, getZ(), 24, 0.3, 0.3, 0.3, 0.6);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PUT, SoundSource.HOSTILE, 1.2F, 1.2F);
        }
    }

    /** 縫い止め・絡め糸（ROOTED）・落とされた頁は、宙でも止まる。 */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (AfflictionService.rooted(this) || cutUntil > level().getGameTime() || unbound()) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
            setDeltaMovement(0.0, Math.min(0.0, getDeltaMovement().y), 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (isBinder()) {
            dropPages();
        }
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (isBinder() && !level().isClientSide()) {
            dropPages();
        }
        super.remove(reason);
    }

    @Override
    public String assetName() {
        return "shelf_wraith";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StormGoal());
        goalSelector.addGoal(2, new jp.amemaru.lostconnection.enemy.ai.HoverShootGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_storm"};
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_PAGE;
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        EnemyDef def = def();
        double seconds = def == null ? 8.0 : def.behavior("fade_seconds", 8.0);
        LostService.inflict(player, ModEffects.LOST_FADE.get(), (int) Math.round(seconds * 20));
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        // 綴じ手だけ、胸の前に開いた大きな本
        net.minecraft.resources.ResourceLocation id = variantId();
        return Map.of("tome", id != null && id.getPath().endsWith("_binder"));
    }

    private EnemyDef.Skill storm() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.2, 1.4, 9.0, 14.0, Map.of()) : def.skill("storm", 1.2, 1.4, 9.0, 14.0);
    }

    /** 頁の嵐が落ちた：印の中の人に当てる。自動テストからも呼べる（当たった人数を返す）。 */
    public int landStorm(ServerLevel level, Vec3 at) {
        EnemyDef.Skill skill = storm();
        EnemyDef def = def();
        double radius = skill.param("radius", 2.5);
        double pierce = def == null ? 0.0 : def.behavior("pierce", 0.0);
        int bindTicks = def == null ? 0 : (int) Math.round(def.behavior("bind_seconds", 0.0) * 20);
        int hits = 0;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(radius, 3.0, radius))) {
            double dx = player.getX() - at.x;
            double dz = player.getZ() - at.z;
            if (Math.sqrt(dx * dx + dz * dz) > radius + player.getBbWidth() / 2.0 || Math.abs(player.getY() - at.y) > 3.0) {
                continue;
            }
            if (EnemyCombat.strike(this, player, skill.power(), null, pierce)) {
                hits++;
                if (bindTicks > 0) {
                    AfflictionService.root(player, bindTicks, this);
                    player.displayClientMessage(Component.translatable("message.amemaru.shelf_wraith.bound")
                            .withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 1.0, at.z, 60, radius * 0.5, 0.8, radius * 0.5, 0.6);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.6, at.z, 20, radius * 0.5, 0.4, radius * 0.5, 0.05);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 1.6F, 0.6F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 1.3F);
        return hits;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && isAlive() && isBinder() && level() instanceof ServerLevel level) {
            tickThreads(level);
        }
        if (level().isClientSide() && isAlive()) {
            // ほどけた頁と、青白い文字の粒
            if (random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.ENCHANT, getRandomX(0.9), getY() + random.nextDouble() * getBbHeight(),
                        getRandomZ(0.9), (random.nextDouble() - 0.5) * 0.4, 0.1, (random.nextDouble() - 0.5) * 0.4);
            }
            if (random.nextInt(5) == 0) {
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.6), getY() + getBbHeight() * 0.8, getRandomZ(0.6), 0.0, -0.02, 0.0);
            }
        }
    }

    /** 頁の嵐：止まって、狙った人の足もとに印を出し、予兆の後に頁を渦巻かせる。 */
    private final class StormGoal extends Goal {
        private int timer = -1;
        private Vec3 at = Vec3.ZERO;

        StormGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || isBusy() || !ready("storm") || isReturning() || def() == null
                    || !def().skills().containsKey("storm")) {
                return false;
            }
            double distance = distanceTo(target);
            return distance <= storm().range() && distance >= 4.0 && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return timer >= 0 && isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            EnemyDef.Skill skill = storm();
            if (target == null || !(level() instanceof ServerLevel level)) {
                timer = -1;
                return;
            }
            at = new Vec3(target.getX(), Math.floor(target.getY() + 0.01), target.getZ());
            timer = Math.max(1, skill.windupTicks());
            setBusy(timer + 10);
            getNavigation().stop();
            faceTowards(at);
            playAction("skill_storm");
            GroundMarker.place(level, at, (float) skill.param("radius", 2.5), timer, GroundMarker.KIND_DANGER);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 1.2F, 1.4F);
        }

        @Override
        public void stop() {
            timer = -1;
            startCooldown("storm", storm().cooldownTicks());
        }

        @Override
        public void tick() {
            setDeltaMovement(getDeltaMovement().scale(0.6));
            getLookControl().setLookAt(at.x, at.y + 1.0, at.z);
            if (level() instanceof ServerLevel level) {
                if (timer % 4 == 0) {
                    level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 2.5, at.z, 6, 1.0, 0.4, 1.0, 0.4);
                }
                if (--timer < 0) {
                    landStorm(level, at);
                }
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BOOK_PAGE_TURN;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
    }
}
