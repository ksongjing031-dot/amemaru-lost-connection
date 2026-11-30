package jp.amemaru.lostconnection.enemy.archive;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.DenFlight;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * ログゴースト（13階の雑魚。Phase 0-A 9章の13階「ログゴースト（最後の言葉を繰り返す研究者の残響）」）：白衣の研究者の残響。
 * 足のない白い姿で、胸の前に、文字の流れる光の板を抱えている。顔は白く抜けている【補完】。
 *
 * <ul>
 *   <li>宙に浮いて、少し離れた所から光の文字を撃つ（技 {@code skills.needle}）。当たると {@code behavior.silence_chance} の確率で、
 *       ロスト状態「静寂」（{@code behavior.silence_seconds} 秒）</li>
 *   <li>最後の言葉：近くに人がいると、ときどき、最後の言葉をくり返す（まわりの人の画面の下に出る。{@code message.amemaru.log_ghost.line0〜5}）</li>
 *   <li>巣があると（追跡のできごと「記録の写しを抱えたログゴースト」）、巣へ飛んで逃げる（{@link DenFlight}）</li>
 * </ul>
 */
public class LogGhost extends CrystalBee implements jp.amemaru.lostconnection.enemy.DenRunner {
    /** 最後の言葉の数（言語ファイルの line0〜）。 */
    public static final int LINES = 6;
    private DenFlight flight;
    private int speakClock = 100;
    private int line = -1;

    public LogGhost(EntityType<? extends LogGhost> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "log_ghost";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle"};
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, flight().goal());
    }

    private DenFlight flight() {
        if (flight == null) {
            flight = new DenFlight(this, 50, 30, ParticleTypes.END_ROD, SoundEvents.ALLAY_HURT);
        }
        return flight;
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_PAGE;
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        if (random.nextDouble() < behavior("silence_chance", 0.3)) {
            LostService.inflict(player, ModEffects.LOST_SILENCE.get(), (int) Math.round(behavior("silence_seconds", 5.0) * 20.0));
        }
    }

    /** この残響のくり返す言葉（決まったら変わらない）。 */
    public int line() {
        if (line < 0) {
            line = Math.floorMod(getUUID().hashCode(), LINES);
        }
        return line;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(0.4), getY() + getBbHeight() * 0.4, getRandomZ(0.4), 0.0, -0.01, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || --speakClock > 0) {
            return;
        }
        speakClock = 160 + random.nextInt(120);
        double range = behavior("speak_range", 12.0);
        Component text = Component.translatable("message.amemaru.log_ghost.said",
                Component.translatable("message.amemaru.log_ghost.line" + line())).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.distanceTo(this) <= range) {
                player.displayClientMessage(text, true);
            }
        }
    }

    @Override
    public void setDen(@Nullable BlockPos den, double notice) {
        flight().setDen(den, notice);
    }

    @Override
    @Nullable
    public BlockPos den() {
        return flight().den();
    }

    @Override
    public boolean running() {
        return flight().running();
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && flight().blocksTarget()) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    protected boolean usesLeash() {
        return flight().den() == null && super.usesLeash();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (flight().den() != null && level() instanceof ServerLevel level) {
            jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
