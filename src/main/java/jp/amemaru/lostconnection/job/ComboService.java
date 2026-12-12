package jp.amemaru.lostconnection.job;

import jp.amemaru.lostconnection.core.registry.ModSounds;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.PassiveDef;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.network.s2c.CombatTextS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 連撃（Phase 6 その2。11月22日のご指示「モンクなどにコンボを用意し、複数のスキルを回すと火力が上がる」【提案】）。
 *
 * <p>12月12日のご指示「モンクのコンボの仕様変更：スキルツリーのスキルに何個か拳のマークをつける。拳マークがコンボの対象で、マークの
 * 付いたスキルを三回まわすと、最後に打ったスキルのダメージが上昇する。拳のマークをつけるスキルは、コンボとして繋ぎやすいものを
 * 選別する」で、次のように作り直した（前の【起】【継】【極】の型・連撃の最大5〜7・1つごとの +6% はなくした）：</p>
 * <ul>
 *   <li>拳のマーク（{@link SkillDef.ComboRole#FIST}）の技を使うと、連撃が進む。前と違う拳の技を {@code window} 秒以内に続けると
 *       1つずつ進み、{@code finish_at} 個目（3つ目）が「締め」：その技のダメージ +（{@code finish} ＋ 連撃の心得 ＋ 覚醒の
 *       {@code combo_finish}）%。締めたら連撃は0に戻る。</li>
 *   <li>同じ拳の技を続けると、その技から数え直し（連撃1）。時間があくと消える。拳のマークのない技は、連撃を進めも切りもしない
 *       【補完】。</li>
 *   <li>連撃が進むたびに気が {@code ki_per_step} たまる（気の器で、MPも少し戻る）。</li>
 *   <li>極めの一撃：締めのダメージがさらに上がり、必ず会心。気の巡り：締めると最大HPの一部が戻る。崩天：締めの余震
 *       （覚醒の「もう一度」の {@code combo_finish}）。</li>
 *   <li>天地流転の間は、締めても連撃が消えない（前と違う拳の技を使うたびに締め）。反撃のたびに連撃が1つ進む（締めの手前まで）。
 *       受け流し・回避の後3秒（流れを読む）は、同じ拳の技でも連撃がつながる。</li>
 * </ul>
 * <p>ナイトの「連ね斬り」：剛剣の違うスキルを3秒以内に当て続けると、1つごとに +value%（3つまで）。</p>
 */
public final class ComboService {
    /** 連ね斬りの、つなげる時間と上限。 */
    private static final int BLADE_WINDOW = 60;
    private static final int BLADE_MAX = 3;
    /** 流れを読む：受け流し・回避の後、連撃がつながる時間。 */
    private static final int READ_FLOW_TICKS = 60;

    private static final class Chain {
        @Nullable
        ResourceLocation lastSkill;
        long lastTick;
    }

    private static final class Blade {
        @Nullable
        ResourceLocation lastSkill;
        long lastTick;
        int stacks;
    }

    private static final Map<UUID, Chain> CHAINS = new HashMap<>();
    private static final Map<UUID, Blade> BLADES = new HashMap<>();
    private static final Map<UUID, Long> READ_FLOW = new HashMap<>();

    private ComboService() {
    }

    /** 連撃の結果：ダメージの倍率と、必ず会心にするか。{@code finish}：連撃の締め（覚醒の「崩天」の余震。12月12日）。 */
    public record Step(double multiplier, boolean forceCrit, boolean finish) {
        static final Step NONE = new Step(1.0, false, false);
    }

    /** 締めのダメージの上乗せ（%）：職業の {@code finish} ＋ 連撃の心得 ＋ 覚醒（気の器・崩天）。 */
    public static double finishBonus(PlayerData data, JobDef.ComboDef combo) {
        return combo.finish() + PassiveService.value(data, PassiveDef.Type.CHAIN_MASTERY) + AwakeningService.value(data, "combo_finish");
    }

    /** 今の連撃の数（時間が切れていれば 0）。 */
    private static int live(PlayerData data, long now) {
        return data.getCombo() > 0 && now <= data.getComboUntil() ? data.getCombo() : 0;
    }

    /** 連撃が1つ進んだとき：覚醒の「気の器」で、MPが少し戻る。 */
    private static void onStepUp(ServerPlayer player, PlayerData data) {
        double percent = AwakeningService.value(data, "combo_mp");
        if (percent > 0 && data.isStatsReady()) {
            data.setMp(Math.min(data.getStats().maxMp(), data.getMp() + data.getStats().maxMp() * percent / 100.0));
        }
    }

    /**
     * スキルを使うとき（{@code SkillService}）。拳のマークの技なら連撃を進め、このスキルのダメージの倍率を返す（締めなら上がる）。
     */
    public static Step onSkillUse(ServerPlayer player, PlayerData data, SkillDef skill, long now) {
        JobDef job = SkillRegistry.get().job(data.getCombatJob());
        JobDef.ComboDef combo = job == null ? null : job.combo();
        if (combo == null || !skill.isActive() || skill.combo() != SkillDef.ComboRole.FIST) {
            return Step.NONE;
        }
        Chain chain = CHAINS.computeIfAbsent(player.getUUID(), id -> new Chain());
        int count = live(data, now);
        if (count == 0) {
            chain.lastSkill = null;
        }
        boolean readFlow = readingFlow(player.getUUID(), now);
        if (readFlow) {
            READ_FLOW.remove(player.getUUID());
        }
        boolean different = chain.lastSkill == null || !chain.lastSkill.equals(skill.id()) || readFlow;
        int finishAt = combo.finishAt();
        int next = count == 0 || !different ? 1 : Math.min(finishAt, count + 1);
        chain.lastSkill = skill.id();
        chain.lastTick = now;
        data.setComboSkill(skill.id());
        if (next > count || (next == 1 && count != 1)) {
            GaugeService.add(data, combo.gaugePerStep());
            onStepUp(player, data);
        }
        double multiplier = 1.0;
        if (readFlow) {
            multiplier *= 1.0 + PassiveService.value(data, PassiveDef.Type.READ_FLOW) / 100.0;
        }
        long until = now + combo.windowTicks();
        if (next < finishAt) {
            data.setCombo(next, until);
            announce(player, next);
            return new Step(multiplier, false, false);
        }
        // 締め：この技のダメージを上げて、連撃を0に戻す（天地流転の間は、締めの手前のまま残す）
        multiplier *= 1.0 + finishBonus(data, combo) / 100.0;
        boolean forceCrit = false;
        double finishing = PassiveService.value(data, PassiveDef.Type.FINISHING_BLOW);
        if (finishing > 0) {
            multiplier *= 1.0 + finishing / 100.0;
            forceCrit = true;
        }
        double flowing = PassiveService.value(data, PassiveDef.Type.FLOWING_KI);
        if (flowing > 0 && data.isStatsReady()) {
            HealService.healSelfPercent(player, data, flowing);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("combat.chain_finish"),
                SoundSource.PLAYERS, 1.0F, 1.0F);
        CombatTextS2C.send(player, finishAt, CombatTextS2C.Kind.CHAIN, new int[]{player.getId()});
        if (data.getBuffs().endlessFlow(now)) {
            data.setCombo(finishAt - 1, until);
        } else {
            data.setCombo(0, 0L);
        }
        return new Step(multiplier, forceCrit, true);
    }

    /** 天地流転の反撃：連撃を1つ進める（締めの手前まで。締めは拳の技で。12月12日）。 */
    public static void addStep(ServerPlayer player, PlayerData data, long now) {
        JobDef job = SkillRegistry.get().job(data.getCombatJob());
        JobDef.ComboDef combo = job == null ? null : job.combo();
        if (combo == null) {
            return;
        }
        int count = live(data, now);
        if (count == 0) {
            Chain chain = CHAINS.get(player.getUUID());
            if (chain != null) {
                chain.lastSkill = null;
            }
            data.setComboSkill(null);
        }
        int next = Math.max(count, Math.min(combo.finishAt() - 1, count + 1));
        if (next > count) {
            GaugeService.add(data, combo.gaugePerStep());
            announce(player, next);
            onStepUp(player, data);
        }
        data.setCombo(next, now + combo.windowTicks());
    }

    /** 受け流し・回避をした（流れを読む）。 */
    public static void onFlowRead(ServerPlayer player, PlayerData data, long now) {
        if (PassiveService.value(data, PassiveDef.Type.READ_FLOW) > 0) {
            READ_FLOW.put(player.getUUID(), now + READ_FLOW_TICKS);
        }
    }

    private static boolean readingFlow(UUID player, long now) {
        Long until = READ_FLOW.get(player);
        return until != null && now <= until;
    }

    /** 連撃が進んだ知らせ（2つ目から。締めは onSkillUse で別に知らせる）。 */
    private static void announce(ServerPlayer player, int count) {
        if (count <= 1) {
            return;
        }
        CombatTextS2C.send(player, count, CombatTextS2C.Kind.CHAIN, new int[]{player.getId()});
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("combat.chain"),
                SoundSource.PLAYERS, 0.7F, 0.9F + 0.12F * count);
    }

    /**
     * 連ね斬り（ナイト）：その流派のスキルが敵に当たったとき。このスキルにかける倍率を返す（1回のスキルで1回だけ呼ぶ）。
     */
    public static double bladeChain(ServerPlayer player, PlayerData data, SkillDef skill, long now) {
        PassiveService.Active active = PassiveService.find(data, PassiveDef.Type.BLADE_CHAIN);
        if (active == null || !active.school().equals(skill.school())) {
            return 1.0;
        }
        Blade blade = BLADES.computeIfAbsent(player.getUUID(), id -> new Blade());
        if (now - blade.lastTick > BLADE_WINDOW) {
            blade.stacks = 0;
            blade.lastSkill = null;
        }
        if (blade.lastSkill != null && !blade.lastSkill.equals(skill.id())) {
            blade.stacks = Math.min(BLADE_MAX, blade.stacks + 1);
        } else if (blade.lastSkill != null) {
            blade.stacks = 0;
        }
        blade.lastSkill = skill.id();
        blade.lastTick = now;
        return 1.0 + active.value() * blade.stacks / 100.0;
    }

    public static void forget(UUID player) {
        CHAINS.remove(player);
        BLADES.remove(player);
        READ_FLOW.remove(player);
    }

    public static void clear() {
        CHAINS.clear();
        BLADES.clear();
        READ_FLOW.clear();
    }
}
