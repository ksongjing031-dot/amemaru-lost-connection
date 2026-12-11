package jp.amemaru.lostconnection.equipment;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.combat.CombatService;
import jp.amemaru.lostconnection.combat.TargetVitals;
import jp.amemaru.lostconnection.network.s2c.CombatTextS2C;
import jp.amemaru.lostconnection.network.s2c.GearFxS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.VitalsService;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 装備とアクセサリーの固有の特殊効果（{@link SpecialEffect}）の処理。
 *
 * <ul>
 *   <li>与えるダメージ：処刑（HPの少ない敵に+%）を、ダメージを決めるときにかける</li>
 *   <li>当たった後：追加ダメージ（確率）・吸収（確率でHP回復）</li>
 *   <li>受けるダメージ：被ダメージ減少</li>
 *   <li>5秒ごと：HP自動回復</li>
 *   <li>移動の速さ：バニラの移動速度の変更（品ごとの属性）</li>
 * </ul>
 *
 * <p>条件（必要レベル・職業）を満たさない品と、壊れた品の効果は効かない。追加ダメージで、また追加ダメージは出ない。
 * 追加ダメージは、ダメージの計算の途中で別のダメージを重ねないよう、その tick の終わりにまとめて与える。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class GearEffects {
    /** tick の終わりに与える追加ダメージ。 */
    private record PendingProc(LivingEntity target, double amount, DamageSource source) {
    }

    private static final List<PendingProc> PENDING = new ArrayList<>();
    private static final UUID[] SPEED_UUIDS = {
            UUID.fromString("7f1e4a02-55c1-4b9a-8d4f-0a1d3e9b6c01"),
            UUID.fromString("7f1e4a02-55c1-4b9a-8d4f-0a1d3e9b6c02"),
            UUID.fromString("7f1e4a02-55c1-4b9a-8d4f-0a1d3e9b6c03"),
            UUID.fromString("7f1e4a02-55c1-4b9a-8d4f-0a1d3e9b6c04"),
            UUID.fromString("7f1e4a02-55c1-4b9a-8d4f-0a1d3e9b6c05"),
            UUID.fromString("7f1e4a02-55c1-4b9a-8d4f-0a1d3e9b6c06")};
    /** 5秒ごとの自動回復。 */
    private static final int REGEN_INTERVAL = 100;

    /** 追加ダメージを与えている途中（追加ダメージで、また追加ダメージが出ないように）。 */
    private static boolean procActive;
    /** 11月28日：処刑の環・認証の盾を、同じ相手に続けて出しすぎないための、最後に出した時（エンティティの番号 → tick）。 */
    private static final java.util.Map<Integer, Long> EXECUTE_SHOWN = new java.util.HashMap<>();
    private static final java.util.Map<Integer, Long> WARD_SHOWN = new java.util.HashMap<>();
    /** 認証（第七の門鍵）が働いている、付けている人。 */
    private static final java.util.Set<UUID> WARD_ACTIVE = new java.util.HashSet<>();
    /** 処刑の環・認証の盾を出す間（tick）。 */
    private static final int FX_GAP = 15;

    private GearEffects() {
    }

    /** いま効いている特殊効果（装備とアクセサリー）。 */
    public static List<SpecialEffect> active(ServerPlayer player, PlayerData data) {
        List<SpecialEffect> list = new ArrayList<>();
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        for (ItemStack stack : GearService.activeGear(player)) {
            EquipmentDef def = snapshot.get(stack);
            if (def != null && !def.effects().isEmpty() && GearService.usable(data, def) && !GearData.isBroken(stack, def)) {
                // 12月7日（その19の3の6）：ユニーク装備は、共鳴の段階で固有スキルが強まる
                list.addAll(UniqueResonance.scaled(stack, def.effects()));
            }
        }
        for (ItemStack stack : AccessoryService.equipped(player)) {
            AccessoryDef def = AccessoryDefs.get(stack);
            if (def != null) {
                list.addAll(UniqueResonance.scaled(stack, def.effects()));
            }
        }
        // 11月25日：防具を一式そろえたときの効果
        list.addAll(GearService.setEffects(player, data));
        return list;
    }

    // ---------------------------------------------------------------- 与える

    /** 与えるダメージにかける倍率（処刑）。 */
    public static double outgoingMultiplier(ServerPlayer attacker, LivingEntity target, boolean skill) {
        PlayerData data = PlayerDataCapability.get(attacker).orElse(null);
        if (data == null) {
            return 1.0;
        }
        double multiplier = 1.0;
        // 12月1日（15階）：全断絶のあとに結び直してできた、新しい2人組の絆（臨時の強化。Phase 0-A 10章）
        if (attacker.hasEffect(jp.amemaru.lostconnection.core.registry.ModEffects.PAIR_BOND.get())) {
            multiplier *= 1.0 + jp.amemaru.lostconnection.combat.CutService.BOND_POWER / 100.0;
        }
        for (SpecialEffect effect : active(attacker, data)) {
            if (effect.type() == SpecialEffect.Type.ALLY_POWER && effect.source().matches(skill)) {
                // 味方が近いほど強い（5階のレア。5人まで）
                multiplier *= 1.0 + effect.percent() / 100.0 * Math.min(5, alliesNear(attacker, effect.threshold()));
            }
            if (effect.type() == SpecialEffect.Type.KINDRED_POWER && effect.source().matches(skill)) {
                // 11月30日：違うパーティの味方が近いほど強い（10階のレア「女王シリーズ」の武器「記憶の絆」。5人まで）
                multiplier *= 1.0 + effect.percent() / 100.0 * Math.min(5, kindredNear(attacker, effect.threshold(), null));
            }
            if (effect.type() == SpecialEffect.Type.SHARED_AIM && effect.source().matches(skill)) {
                // 12月1日：同じ敵を狙う味方が多いほど強い（14階のボスのレア「同期の弓」。3人まで）
                long now = attacker.serverLevel().getGameTime();
                List<ServerPlayer> allies = aimingAllies(attacker, target, effect.threshold(), now);
                int count = Math.min(SHARED_AIM_MAX, allies.size());
                if (count > 0) {
                    multiplier *= 1.0 + effect.percent() / 100.0 * count;
                    if (shouldShow(AIM_SHOWN, target, now)) {
                        showSharedAim(attacker, target, allies);
                    }
                }
            }
            if (effect.type() == SpecialEffect.Type.RETIE_EDGE && effect.source().matches(skill) && retiedWithin(attacker, effect.threshold())) {
                // 12月1日：結び直したばかり（執行者シリーズの武器「結び手の刃」）。刃に青緑の光
                multiplier *= 1.0 + effect.percent() / 100.0;
                if (shouldShow(RETIE_SHOWN, target, attacker.level().getGameTime())) {
                    fx(attacker, GearFxS2C.Kind.EXTRA, attacker, target, RETIE_COLOR);
                }
            }
            if (effect.type() == SpecialEffect.Type.HELP_BLOOM && effect.source().matches(skill) && helpedWithin(attacker, effect.threshold())) {
                // 12月7日：仲間と助け合ったばかり（17階の祈願の★5「返り花の双刃」・★4「押し花の指輪」）。刃に記憶の花の桃色の光
                multiplier *= 1.0 + effect.percent() / 100.0;
                if (shouldShow(BLOOM_SHOWN, target, attacker.level().getGameTime())) {
                    fx(attacker, GearFxS2C.Kind.EXTRA, attacker, target, BLOOM_COLOR);
                }
            }
            if (effect.type() == SpecialEffect.Type.OATH_SCAR && effect.source().matches(skill)) {
                // 12月7日：受けた傷の重さ（18階の祈願の★5「誓痕の拳」・★4「誓いの指輪」）。拳に金の光
                long now = attacker.level().getGameTime();
                int steps = scarSteps(attacker, data, effect.threshold(), now);
                if (steps > 0) {
                    multiplier *= 1.0 + effect.percent() / 100.0 * steps;
                    if (shouldShow(SCAR_SHOWN, target, now)) {
                        fx(attacker, GearFxS2C.Kind.EXTRA, attacker, target, SCAR_COLOR);
                    }
                }
            }
            if (effect.type() == SpecialEffect.Type.LOST_BANE && effect.source().matches(skill) && isLost(target)) {
                // 12月1日：ロストの魔物に大ダメージ（15階のボスのレア「断ち鋏の双剣」）
                multiplier *= 1.0 + effect.percent() / 100.0;
                if (shouldShow(EXECUTE_SHOWN, target, attacker.level().getGameTime())) {
                    fx(attacker, GearFxS2C.Kind.EXECUTE, attacker, target, procColor(attacker, effect.type()));
                }
            }
            if (effect.type() == SpecialEffect.Type.EXECUTE && effect.source().matches(skill)) {
                double maxHp = TargetVitals.maxHp(target);
                if (maxHp > 0 && TargetVitals.hp(target) / maxHp * 100.0 <= effect.threshold()) {
                    multiplier *= 1.0 + effect.percent() / 100.0;
                    // 11月28日：処刑が働いた（弱った相手の上に、翠の環）
                    if (shouldShow(EXECUTE_SHOWN, target, attacker.level().getGameTime())) {
                        fx(attacker, GearFxS2C.Kind.EXECUTE, attacker, target, procColor(attacker, effect.type()));
                    }
                }
            }
        }
        return multiplier;
    }

    /**
     * 12月1日：敵の防御を無視する割合（0〜0.6。11階のボスのレア「掘削の拳」：防御を一部無視）。{@code skill} はスキルの攻撃か。
     */
    public static double armorPierce(ServerPlayer attacker, boolean skill) {
        PlayerData data = PlayerDataCapability.get(attacker).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(attacker, data)) {
            if (effect.type() == SpecialEffect.Type.ARMOR_PIERCE && effect.source().matches(skill)) {
                sum += effect.percent();
            }
        }
        return Math.min(ARMOR_PIERCE_CAP, sum) / 100.0;
    }

    /** 防御を無視する割合の上限（%）。 */
    public static final double ARMOR_PIERCE_CAP = 60.0;

    /** 12月1日：熱のたまり方を減らす割合（0〜0.8。11階の名のある魔物のレアのお守り「炎呑みの喉袋」）。 */
    public static double heatResist(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.HEAT_RESIST) {
                sum += effect.percent();
            }
        }
        return Math.min(HEAT_RESIST_CAP, sum) / 100.0;
    }

    /** 熱のたまり方を減らす割合の上限（%）。 */
    public static final double HEAT_RESIST_CAP = 80.0;

    /**
     * 12月1日：連携が決まった追撃のダメージの倍率（1.0〜1.5。12階のボスのレア「炉心の槌剣」：連携の追撃 +10%）。
     * 連携の上がり幅（{@code linkBonus}）とは別に、追撃を当てた人の装備の分をかける。
     */
    public static double linkFinisher(ServerPlayer attacker) {
        PlayerData data = PlayerDataCapability.get(attacker).orElse(null);
        if (data == null) {
            return 1.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(attacker, data)) {
            if (effect.type() == SpecialEffect.Type.LINK_FINISHER) {
                sum += effect.percent();
            }
        }
        return 1.0 + Math.min(LINK_FINISHER_CAP, sum) / 100.0;
    }

    /** 連携の追撃の上がり幅の上限（%）。 */
    public static final double LINK_FINISHER_CAP = 50.0;

    /**
     * 12月1日：まだ読んでいない古代記録の場所が光って見える距離（ブロック。0 なら見えない。13階のボスのレア「記録者の眼鏡」）。
     * いくつあっても、いちばん遠いもの（96 まで）。
     */
    public static double recordSight(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double best = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.RECORD_SIGHT) {
                best = Math.max(best, effect.threshold());
            }
        }
        return Math.min(96.0, best);
    }

    /** 12月1日：双つの炉の拍の幅を広げる割合（0〜1。12階のレアのお守り「鋳鉄の拍子木」）。 */
    public static double forgeRhythm(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.FORGE_RHYTHM) {
                sum += effect.percent();
            }
        }
        return Math.min(FORGE_RHYTHM_CAP, sum) / 100.0;
    }

    /** 拍の幅を広げる割合の上限（%）。 */
    public static final double FORGE_RHYTHM_CAP = 100.0;

    /**
     * 12月1日：13階のボス戦で認証鍵を運ぶときの足の重さを減らす割合（0〜1。13階のレアのお守り「統括機の認証札」）。
     * いくつあっても 100% まで。
     */
    public static double keyCarry(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.KEY_CARRY) {
                sum += effect.percent();
            }
        }
        return Math.min(100.0, sum) / 100.0;
    }

    // ---------------------------------------------------------------- 双打（12月1日。23章のユニーク「結び打ちの剣『ふたつ名』」）

    /** 双打の数値（味方の一撃と合わせる秒・追撃の%）。 */
    public record TwinParams(double seconds, double percent) {
    }

    /** 双打が起きた：持ち主・合わせた味方・追撃のダメージ。 */
    public record TwinTrigger(ServerPlayer holder, ServerPlayer partner, double amount) {
    }

    private record RecentHit(ServerPlayer player, long tick, double dealt) {
    }

    /** 敵ごとの、人ごとの最後の一撃。 */
    private static final java.util.Map<UUID, java.util.Map<UUID, RecentHit>> RECENT_HITS = new java.util.HashMap<>();
    /** 持ち主ごとの、次に双打が起きてよい時。 */
    private static final java.util.Map<UUID, Long> TWIN_READY = new java.util.HashMap<>();
    /** 双打のあと、同じ持ち主の双打が起きない tick。 */
    public static final int TWIN_COOLDOWN = 20;
    /** 一撃を覚えておく tick（双打は1秒、同期の照準は5秒まで見る）。 */
    private static final int HIT_MEMORY = 100;

    /** その人の装備の双打（なければ null。いくつあっても、いちばん長い秒・大きい%）。 */
    @javax.annotation.Nullable
    public static TwinParams twinParams(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return null;
        }
        double seconds = 0.0;
        double percent = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.TWIN_RESONANCE) {
                seconds = Math.max(seconds, effect.threshold());
                percent = Math.max(percent, effect.percent());
            }
        }
        return seconds > 0.0 ? new TwinParams(seconds, percent) : null;
    }

    /**
     * 一撃を覚え、双打が起きるかを見る（自動テストからも）。持ち主が打ったときに、別の味方が窓の秒のうちに同じ敵を打っていれば、
     * または、味方が打ったときに、窓の秒のうちに打っていた持ち主がいれば、持ち主の一撃の % の追撃。同じ持ち主は {@link #TWIN_COOLDOWN} tick に一度。
     */
    public static List<TwinTrigger> twinCheck(ServerPlayer attacker, LivingEntity target, double dealt, long now,
                                              java.util.function.Function<ServerPlayer, TwinParams> params) {
        List<TwinTrigger> out = new ArrayList<>();
        java.util.Map<UUID, RecentHit> hits = RECENT_HITS.computeIfAbsent(target.getUUID(), k -> new java.util.HashMap<>());
        hits.values().removeIf(h -> now - h.tick() > HIT_MEMORY || h.player().isRemoved());
        TwinParams own = params.apply(attacker);
        if (own != null) {
            for (RecentHit hit : hits.values()) {
                if (hit.player() != attacker && now - hit.tick() <= Math.round(own.seconds() * 20.0) && twinReady(attacker, now)) {
                    out.add(new TwinTrigger(attacker, hit.player(), dealt * own.percent() / 100.0));
                    break;
                }
            }
        }
        for (RecentHit hit : hits.values()) {
            if (hit.player() == attacker) {
                continue;
            }
            TwinParams theirs = params.apply(hit.player());
            if (theirs != null && now - hit.tick() <= Math.round(theirs.seconds() * 20.0) && twinReady(hit.player(), now)) {
                out.add(new TwinTrigger(hit.player(), attacker, hit.dealt() * theirs.percent() / 100.0));
            }
        }
        rememberHit(attacker, target, dealt, now);
        return out;
    }

    private static boolean twinReady(ServerPlayer holder, long now) {
        if (now < TWIN_READY.getOrDefault(holder.getUUID(), Long.MIN_VALUE)) {
            return false;
        }
        TWIN_READY.put(holder.getUUID(), now + TWIN_COOLDOWN);
        return true;
    }

    // ---------------------------------------------------------------- 同期の照準（12月1日。14階のボスのレア「同期の弓」）

    /** 同期の照準で数える味方の上限。 */
    public static final int SHARED_AIM_MAX = 3;
    /** 同期の照準の糸を、同じ相手に続けて出しすぎないための、最後に出した時（エンティティの番号 → tick）。 */
    private static final java.util.Map<Integer, Long> AIM_SHOWN = new java.util.HashMap<>();

    /**
     * {@code target} を、{@code seconds} 秒（5秒まで）のうちに攻撃した、ほかの味方（同期の弓の「同じ敵を狙う味方」）。倒れた人・
     * 観戦の人・決闘の相手・ほかのワールドの人は数えない。一撃は {@link #afterHit} が覚える（自動テストは {@link #rememberHit}）。
     */
    public static List<ServerPlayer> aimingAllies(ServerPlayer attacker, LivingEntity target, double seconds, long now) {
        List<ServerPlayer> out = new ArrayList<>();
        java.util.Map<UUID, RecentHit> hits = RECENT_HITS.get(target.getUUID());
        if (hits == null) {
            return out;
        }
        long window = Math.min(HIT_MEMORY, Math.round(seconds * 20.0));
        for (RecentHit hit : hits.values()) {
            ServerPlayer other = hit.player();
            if (other != attacker && now >= hit.tick() && now - hit.tick() <= window && other.isAlive() && !other.isRemoved()
                    && !other.isSpectator() && other.level() == attacker.level()
                    && !jp.amemaru.lostconnection.player.DownHandler.isDown(other)
                    && !jp.amemaru.lostconnection.social.DuelService.areOpponents(attacker, other)) {
                out.add(other);
            }
        }
        return out;
    }

    /** 一撃を覚える（双打・同期の照準のため。自動テストからも）。 */
    public static void rememberHit(ServerPlayer attacker, LivingEntity target, double dealt, long now) {
        RECENT_HITS.computeIfAbsent(target.getUUID(), k -> new java.util.HashMap<>()).put(attacker.getUUID(), new RecentHit(attacker, now, dealt));
    }

    /** 同期の照準が働いた：持ち主と、同じ敵を狙う味方から、敵へ蒼い光の糸。弦の鳴るような高い音。 */
    private static void showSharedAim(ServerPlayer attacker, LivingEntity target, List<ServerPlayer> allies) {
        net.minecraft.server.level.ServerLevel level = attacker.serverLevel();
        net.minecraft.core.particles.DustParticleOptions thread =
                new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.36F, 0.92F, 0.86F), 0.8F);
        net.minecraft.world.phys.Vec3 b = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
        List<ServerPlayer> from = new ArrayList<>(allies);
        from.add(attacker);
        for (ServerPlayer p : from) {
            if (p.level() != level || p.distanceToSqr(target) > 48.0 * 48.0) {
                continue;
            }
            net.minecraft.world.phys.Vec3 a = p.position().add(0.0, 1.2, 0.0);
            for (int i = 1; i <= 10; i++) {
                net.minecraft.world.phys.Vec3 q = a.lerp(b, i / 10.0);
                level.sendParticles(thread, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    // ---------------------------------------------------------------- 封印盤の構え（12月1日。14階のレアのお守り「同じ日付の名札」）

    /**
     * 14階の封印盤（4つの封印・ボスの全員同期の儀）を構えたとき、構えが続く時間の上がる割合（%。0〜100。いくつあっても 100% まで）。
     */
    public static double sealHold(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.SEAL_HOLD) {
                sum += effect.percent();
            }
        }
        return Math.min(100.0, sum);
    }

    /**
     * 12月1日：15階の断絶の執行者の全断絶のあとに結び直してできた絆が、続く時間の上がる割合（%。0〜100。いくつあっても 100% まで。
     * 15階のレアのお守り「白鋏の糸留め」）。
     */
    public static double bondKeep(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.BOND_KEEP) {
                sum += effect.percent();
            }
        }
        return Math.min(100.0, sum);
    }

    /**
     * 対の契りの時間をのばす割合（%。{@code pact_window} の合計。100% まで。12月6日：16階のレアのお守り「天翼長の誓い羽」）。
     */
    public static double pactWindow(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.PACT_WINDOW) {
                sum += effect.percent();
            }
        }
        return Math.min(100.0, sum);
    }

    /** 戦っている人の中で、いちばん大きい「対の契りをのばす割合」（%。だれかひとりが持っていれば、対の契りが長くなる）。 */
    public static double pactWindow(Iterable<ServerPlayer> players) {
        double best = 0.0;
        for (ServerPlayer player : players) {
            best = Math.max(best, pactWindow(player));
        }
        return best;
    }

    // ---------------------------------------------------------------- 12月6日：16階の祈願（風見の鈴杖・比翼の指輪・綿雲のお守り）

    /** 起こす時間の短くなる割合の上限（%）。 */
    public static final double QUICK_REVIVE_CAP = 60.0;
    /** 起こした仲間の HP の上乗せの上限（最大HPの%）。 */
    public static final double REVIVE_BONUS_CAP = 50.0;
    /** スキルの回復でかかる足の速さの上限（%）と、続く時間（tick）。 */
    public static final double HEAL_HASTE_CAP = 30.0;
    public static final int HEAL_HASTE_TICKS = 80;

    /**
     * 倒れた仲間を起こすのにかかる時間の、短くなる割合（%。{@code quick_revive} の {@code percent} の合計。60% まで。
     * 16階の祈願の★5「風見の鈴杖」）。{@code reviver} がいなければ 0。
     */
    public static double quickRevive(@javax.annotation.Nullable ServerPlayer reviver) {
        PlayerData data = reviver == null ? null : PlayerDataCapability.get(reviver).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(reviver, data)) {
            if (effect.type() == SpecialEffect.Type.QUICK_REVIVE) {
                sum += effect.percent();
            }
        }
        return Math.min(QUICK_REVIVE_CAP, sum);
    }

    /**
     * 起こした仲間が、上乗せで戻る HP（最大HPの%。{@code quick_revive} の {@code threshold} の合計。50% まで。16階の祈願の★5
     * 「風見の鈴杖」）。{@code reviver} がいなければ（管理者のコマンド）0。
     */
    public static double reviveBonus(@javax.annotation.Nullable ServerPlayer reviver) {
        PlayerData data = reviver == null ? null : PlayerDataCapability.get(reviver).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(reviver, data)) {
            if (effect.type() == SpecialEffect.Type.QUICK_REVIVE) {
                sum += effect.threshold();
            }
        }
        return Math.min(REVIVE_BONUS_CAP, sum);
    }

    /** 送り風（{@code heal_haste}）：スキルで回復した味方にかける足の速さ（%。いちばん大きいもの。30% まで。なければ 0）。 */
    public static double healHaste(ServerPlayer caster, PlayerData data) {
        double best = 0.0;
        for (SpecialEffect effect : active(caster, data)) {
            if (effect.type() == SpecialEffect.Type.HEAL_HASTE) {
                best = Math.max(best, effect.percent());
            }
        }
        return Math.min(HEAL_HASTE_CAP, best);
    }

    /**
     * 「比翼の守り」（{@code pair_guard}）：まわりに味方がいるときに、受けるダメージの減る割合（%。味方がいなければ 0。
     * いくつあっても1つ分）。{@code among} は数える人（null ならワールドの人。自動テストからも渡す）。
     */
    public static double pairGuard(ServerPlayer player, PlayerData data, @javax.annotation.Nullable java.util.List<ServerPlayer> among) {
        double best = 0.0;
        double radius = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.PAIR_GUARD && effect.percent() > best) {
                best = effect.percent();
                radius = effect.threshold();
            }
        }
        if (best <= 0 || alliesNear(player, radius, among) <= 0) {
            return 0.0;
        }
        return Math.min(100.0, best);
    }

    /** 12月7日（その19の3の4）：零の欠片の「零位」を、この戦いで使った時刻。 */
    private static final java.util.Map<java.util.UUID, Long> ZERO_USED = new java.util.HashMap<>();

    /**
     * 零位（23章のユニーク「零の欠片「∅」」）：1回の戦闘につき1回、受ける攻撃を無効にする。戦闘は、前に攻撃した・受けたときから
     * 戦闘の外とみなす秒（設定 {@code out_of_combat_seconds}）がたつと、次の戦闘【補完】。無効にしたら true（光と音を出す）。
     */
    public static boolean zeroGuard(ServerPlayer player, PlayerData data, long now) {
        boolean has = false;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.ZERO_GUARD) {
                has = true;
                break;
            }
        }
        if (!has) {
            return false;
        }
        long outOfCombat = jp.amemaru.lostconnection.core.config.ServerConfig.OUT_OF_COMBAT_SECONDS.get() * 20L;
        boolean newBattle = now - data.getLastCombatTick() > outOfCombat;
        Long used = ZERO_USED.get(player.getUUID());
        if (used != null && !newBattle) {
            return false;
        }
        ZERO_USED.put(player.getUUID(), now);
        data.markCombat(now);
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.6, 0.7,
                0.6, 0.02);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.WHITE_ASH, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.8,
                0.8, 0.8, 0.01);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_BREAK,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.5F);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.zero_guard")
                .withStyle(net.minecraft.ChatFormatting.WHITE), true);
        return true;
    }

    /** 12月7日（その19の3の5）：その種類の効果のうち、percent がいちばん大きい1つ（なければ null）。 */
    @javax.annotation.Nullable
    public static SpecialEffect best(ServerPlayer player, SpecialEffect.Type type) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return null;
        }
        SpecialEffect best = null;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == type && (best == null || effect.percent() > best.percent())) {
                best = effect;
            }
        }
        return best;
    }

    /**
     * 12月7日（その19の3の5）：幸運の連鎖（23章のユニーク「幸運の結び目」）。本人か、32ブロック以内のパーティの仲間が着けていれば、
     * レアドロップの確率に掛ける数（元の確率の +percent%。いちばん大きい1つ）。なければ 1。
     */
    public static double partyRareLuck(ServerPlayer player) {
        double best = 0.0;
        List<ServerPlayer> group = new ArrayList<>();
        group.add(player);
        jp.amemaru.lostconnection.party.Party party = jp.amemaru.lostconnection.party.PartyService.partyOf(player);
        if (party != null) {
            for (java.util.UUID id : party.members()) {
                ServerPlayer other = player.server.getPlayerList().getPlayer(id);
                if (other != null && other != player && other.level() == player.level() && other.distanceTo(player) <= 32.0) {
                    group.add(other);
                }
            }
        }
        for (ServerPlayer p : group) {
            PlayerData data = PlayerDataCapability.get(p).orElse(null);
            if (data == null) {
                continue;
            }
            for (SpecialEffect effect : active(p, data)) {
                if (effect.type() == SpecialEffect.Type.PARTY_RARE) {
                    best = Math.max(best, effect.percent());
                }
            }
        }
        return 1.0 + best / 100.0;
    }

    /** 自動テスト：零位の記録を消す。 */
    public static void clearZeroGuard(java.util.UUID who) {
        ZERO_USED.remove(who);
    }

    /** 落ちたときのダメージの減る割合（%。{@code fall_guard} の合計。100% まで。16階の祈願の★4「綿雲のお守り」）。 */
    public static double fallGuard(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.FALL_GUARD) {
                sum += effect.percent();
            }
        }
        return Math.min(100.0, sum);
    }

    // ---------------------------------------------------------------- 12月6日：双翼の外套（落下がゆっくりになる）

    /** 落ちているかを見る間（tick）。落ちはじめてすぐ（着地する前）にかけたいので、短い間で見る（落ちていなければ、すぐ返る）。 */
    public static final int SLOW_FALL_INTERVAL = 2;
    /** これより高く落ちはじめたら、ゆっくり落ちる（ブロック）。段差を降りるくらいでは働かない。 */
    public static final float SLOW_FALL_FROM = 1.5F;

    /** その人が「落下がゆっくりになる」装備をつけているか（{@code slow_fall}）。 */
    public static boolean slowFall(ServerPlayer player, PlayerData data) {
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.SLOW_FALL) {
                return true;
            }
        }
        return false;
    }

    /**
     * 落ちている人に、少しの間だけ「落下速度低下」をかける（16階のボスのレア「双翼の外套」。空の階の島のふちから落ちても、
     * 雲海の上でゆっくり落ちる）。しゃがんでいる間・エリトラで飛んでいる間・水の中・乗り物の上では働かない（すばやく降りたいときは、
     * しゃがむ）。かけたら true。
     */
    public static boolean tickSlowFall(ServerPlayer player, PlayerData data) {
        // ゆっくり落ちている間は、落ちた高さが数えられないので、もうかかっていれば、着地するまでかけ直す
        boolean falling = player.fallDistance >= SLOW_FALL_FROM || player.hasEffect(MobEffects.SLOW_FALLING);
        if (player.onGround() || !falling || player.isShiftKeyDown() || player.isFallFlying()
                || player.getAbilities().flying || player.isInWater() || player.isPassenger() || player.isSpectator()
                || player.isDeadOrDying() || !slowFall(player, data)) {
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALL_INTERVAL * 3, 0, true, false, false));
        // 背の二枚の翼がひらいて、風をはらむ（白い小さな雲が、ときどき背から流れる）
        if (player.tickCount % (SLOW_FALL_INTERVAL * 2) == 0) {
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.1, player.getZ(), 2,
                    0.35, 0.1, 0.35, 0.0);
        }
        return true;
    }

    /** ロストの魔物か（敵の定義の {@code lost}。図鑑で白く光る敵）。 */
    public static boolean isLost(LivingEntity target) {
        if (!(target instanceof jp.amemaru.lostconnection.enemy.AmemaruMob mob)) {
            return false;
        }
        jp.amemaru.lostconnection.enemy.EnemyDef def = mob.def();
        return def != null && def.lost();
    }

    /**
     * 12月1日：結び直しにかかる時間の減る割合（0〜0.5。15階のボスのレア「結び直しの外套」）。ふたりの結び直しは、どちらかが持っていれば
     * 効く（大きいほう）。いくつあっても 50% まで。
     */
    public static double quickRetie(ServerPlayer player, @javax.annotation.Nullable ServerPlayer partner) {
        double best = quickRetieOf(player);
        if (partner != null) {
            best = Math.max(best, quickRetieOf(partner));
        }
        return best;
    }

    private static double quickRetieOf(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.QUICK_RETIE) {
                sum += effect.percent();
            }
        }
        return Math.min(QUICK_RETIE_CAP, sum) / 100.0;
    }

    /** 結び直しの時間を減らす割合の上限（%）。 */
    public static final double QUICK_RETIE_CAP = 50.0;

    // ---------------------------------------------------------------- 12月1日：執行者シリーズ（15階のボスのレアのシリーズ）

    /** 結び手の刃の光の色（結び直しの青緑）。 */
    public static final int RETIE_COLOR = 0x5FE8D0;
    private static final java.util.Map<Integer, Long> RETIE_SHOWN = new java.util.HashMap<>();
    /** 人 → いちばん新しく結び直した tick（ロスト状態の結び直し・15階の断ち切りの結び直し）。 */
    private static final java.util.Map<UUID, Long> RETIED_AT = new java.util.HashMap<>();

    /** 結び直した（{@code combat.CutService}・{@code combat.LostService} から。ふたりの結び直しは、ふたりとも）。 */
    public static void onRetied(ServerPlayer player) {
        RETIED_AT.put(player.getUUID(), player.serverLevel().getGameTime());
    }

    /** {@code seconds} 秒のうちに結び直したか。 */
    public static boolean retiedWithin(ServerPlayer player, double seconds) {
        Long at = RETIED_AT.get(player.getUUID());
        return at != null && player.serverLevel().getGameTime() - at <= Math.round(seconds * 20.0);
    }

    /** 自動テスト：結び直した tick を決める（{@code tick} が負なら消す）。 */
    public static void testRetied(ServerPlayer player, long tick) {
        if (tick < 0) {
            RETIED_AT.remove(player.getUUID());
        } else {
            RETIED_AT.put(player.getUUID(), tick);
        }
    }

    /** 自動テスト：結び直した覚えを消す。 */
    public static void resetRetied() {
        RETIED_AT.clear();
        RETIE_SHOWN.clear();
    }

    // ---------------------------------------------------------------- 12月7日：返り花（17階の祈願の★5と★4）

    /** 返り花の光の色（記憶の花の桃色）。 */
    public static final int BLOOM_COLOR = 0xF2A7C8;
    private static final java.util.Map<Integer, Long> BLOOM_SHOWN = new java.util.HashMap<>();
    /** 人 → いちばん新しくほかのプレイヤーと助け合った tick（助けても、助けられても）。 */
    private static final java.util.Map<UUID, Long> HELPED_AT = new java.util.HashMap<>();

    /**
     * ほかのプレイヤーと助け合った（{@code tower.garden.GardenService#onHelp} から。回復・蘇生・支え・連携技・結び直し・縛めをほどく。
     * 助けた人と助けられた人の、ふたりとも。17階の水盤にふたり以上で並んでしゃがんで花が咲いたときは、並んだ人みな）。
     */
    public static void onHelped(ServerPlayer player) {
        HELPED_AT.put(player.getUUID(), player.serverLevel().getGameTime());
    }

    /** {@code seconds} 秒のうちに、ほかのプレイヤーと助け合ったか。 */
    public static boolean helpedWithin(ServerPlayer player, double seconds) {
        Long at = HELPED_AT.get(player.getUUID());
        return at != null && player.serverLevel().getGameTime() - at <= Math.round(seconds * 20.0);
    }

    /** 自動テスト：助け合った tick を決める（{@code tick} が負なら消す）。 */
    public static void testHelped(ServerPlayer player, long tick) {
        if (tick < 0) {
            HELPED_AT.remove(player.getUUID());
        } else {
            HELPED_AT.put(player.getUUID(), tick);
        }
    }

    /** 自動テスト：助け合った覚えを消す。 */
    public static void resetHelped() {
        HELPED_AT.clear();
        BLOOM_SHOWN.clear();
    }

    // ---------------------------------------------------------------- 12月7日：誓痕（18階の祈願の★5「誓痕の拳」・★4「誓いの指輪」）

    /** 誓痕の光の色（誓いの文の金）。 */
    public static final int SCAR_COLOR = 0xE6BE58;
    /** 誓痕の段の上限（最大HPの10%ごとに1段）。 */
    public static final int SCAR_STEPS = 5;
    /** 受けたダメージを覚えておく長さ（tick。threshold は30秒まで）。 */
    private static final long TAKEN_MEMORY = 30L * 20L;
    private static final java.util.Map<Integer, Long> SCAR_SHOWN = new java.util.HashMap<>();
    /** 人 → 受けたダメージ（tick と量。古いものから）。 */
    private static final java.util.Map<UUID, java.util.ArrayDeque<double[]>> TAKEN = new java.util.HashMap<>();

    /**
     * ダメージを受けた（{@code combat.CombatService} から。敵から受けたものと、盾結び・肩代わりで仲間の代わりに受けたもの。落下などは
     * 数えない）。誓痕の段を数えるのに使う。
     */
    public static void onTaken(ServerPlayer player, double amount, long now) {
        if (amount <= 0) {
            return;
        }
        java.util.ArrayDeque<double[]> taken = TAKEN.computeIfAbsent(player.getUUID(), k -> new java.util.ArrayDeque<>());
        taken.addLast(new double[]{now, amount});
        while (taken.size() > 128 || !taken.isEmpty() && now - (long) taken.peekFirst()[0] > TAKEN_MEMORY) {
            taken.pollFirst();
        }
    }

    /** {@code seconds} 秒のうちに受けたダメージの合計。 */
    public static double takenWithin(ServerPlayer player, double seconds, long now) {
        java.util.ArrayDeque<double[]> taken = TAKEN.get(player.getUUID());
        if (taken == null) {
            return 0.0;
        }
        long since = now - Math.round(seconds * 20.0);
        double sum = 0.0;
        for (double[] one : taken) {
            if ((long) one[0] >= since && (long) one[0] <= now) {
                sum += one[1];
            }
        }
        return sum;
    }

    /** 誓痕の段（0〜{@link #SCAR_STEPS}）：{@code seconds} 秒のうちに受けたダメージが、最大HPの10%になるごとに1段。 */
    public static int scarSteps(ServerPlayer player, PlayerData data, double seconds, long now) {
        double maxHp = data.getStats().maxHp();
        if (maxHp <= 0) {
            return 0;
        }
        return (int) Math.min(SCAR_STEPS, Math.floor(takenWithin(player, seconds, now) / (maxHp * 0.1) + 1.0E-9));
    }

    /** 自動テスト：受けたダメージの覚えを消す。 */
    public static void resetTaken() {
        TAKEN.clear();
        SCAR_SHOWN.clear();
    }

    /**
     * 装備の特殊効果「静寂よけ」：ロスト状態「静寂」の時間の短さ（%。12月7日：18階の祈願の★4「静けさの香袋」。合わせて90%まで）。
     * 静寂の聖堂の「完全な静寂の区画」の中では途切れない（{@code combat.LostService#keep}）。
     */
    public static double hushWard(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.HUSH_WARD) {
                sum += effect.percent();
            }
        }
        return Math.min(90.0, sum);
    }

    // ---------------------------------------------------------------- 12月7日：循環と断線よけ（19階の祈願）

    /** 循環の光の糸の色（19階の循環路の光の糸の水色）。 */
    public static final int RELAY_COLOR = 0x8CF2FF;
    /** 循環で MP が戻る人の数の上限（近い順）。 */
    public static final int RELAY_MAX = 4;
    /** 循環の割合の上限（%。いくつあっても）。 */
    public static final double RELAY_CAP = 30.0;
    private static final net.minecraft.core.particles.DustParticleOptions RELAY_DUST =
            new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.55F, 0.95F, 1.0F), 0.8F);

    /**
     * 装備の特殊効果「循環」（12月7日：19階の祈願の★5「八路の大魔導書」と★4「結節の指輪」）：スキルで MP を {@code spent} 使った人の
     * まわり（いちばん長い {@code threshold} ブロック）の、MP が減っているほかのプレイヤー（味方）に、近い順に {@link #RELAY_MAX} 人まで、
     * 使った MP の割合（合わせて {@link #RELAY_CAP}% まで）だけ MP が戻る（足りない分まで）。決闘の相手と、倒れている人には戻らない。
     * 武器がひとりでに分けるので、助け合い（返り花）には数えない。MP が戻った人の数（自動テストからも）。{@code among} は数える人
     * （null ならワールドの人。自動テストからも渡す）。
     */
    public static int onMpSpent(ServerPlayer player, double spent, @javax.annotation.Nullable List<ServerPlayer> among) {
        if (spent <= 0.0 || !player.isAlive()) {
            return 0;
        }
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0;
        }
        double percent = 0.0;
        double radius = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.MANA_RELAY) {
                percent += effect.percent();
                radius = Math.max(radius, effect.threshold());
            }
        }
        if (percent <= 0.0 || radius <= 0.0) {
            return 0;
        }
        double amount = spent * Math.min(RELAY_CAP, percent) / 100.0;
        List<ServerPlayer> near = new ArrayList<>();
        Iterable<ServerPlayer> pool = among != null ? among : player.serverLevel().players();
        for (ServerPlayer other : pool) {
            if (other != player && other.level() == player.level() && other.isAlive() && !other.isSpectator()
                    && other.distanceToSqr(player) <= radius * radius
                    && !jp.amemaru.lostconnection.player.DownHandler.isDown(other)
                    && !jp.amemaru.lostconnection.social.DuelService.areOpponents(player, other)) {
                near.add(other);
            }
        }
        near.sort(java.util.Comparator.comparingDouble(other -> other.distanceToSqr(player)));
        int given = 0;
        for (ServerPlayer other : near) {
            if (given >= RELAY_MAX) {
                break;
            }
            PlayerData to = PlayerDataCapability.get(other).orElse(null);
            if (to == null || !to.isStatsReady()) {
                continue;
            }
            double give = Math.min(amount, Math.max(0.0, to.getStats().maxMp() - to.getMp()));
            if (give <= 1.0E-6) {
                continue;
            }
            to.setMp(to.getMp() + give);
            CombatTextS2C.send(other, give, CombatTextS2C.Kind.MP);
            relayThread(player, other);
            given++;
        }
        return given;
    }

    /** 循環の光の糸（持ち主の胸から、MP が戻った人の胸へ、水色の粒の線）。 */
    private static void relayThread(ServerPlayer from, ServerPlayer to) {
        net.minecraft.world.phys.Vec3 a = from.position().add(0.0, from.getBbHeight() * 0.6, 0.0);
        net.minecraft.world.phys.Vec3 b = to.position().add(0.0, to.getBbHeight() * 0.6, 0.0);
        int steps = Math.max(3, Math.min(14, (int) Math.ceil(a.distanceTo(b) / 0.7)));
        for (int i = 0; i <= steps; i++) {
            net.minecraft.world.phys.Vec3 p = a.lerp(b, i / (double) steps);
            from.serverLevel().sendParticles(RELAY_DUST, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        from.serverLevel().sendParticles(ParticleTypes.END_ROD, b.x, b.y, b.z, 3, 0.2, 0.2, 0.2, 0.01);
    }

    /** 装備の特殊効果「断線よけ」：ロスト状態「断線」の時間の短さ（%。12月7日：19階の祈願の★4「守り灯のお守り」。合わせて90%まで）。 */
    public static double severWard(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.SEVER_WARD) {
                sum += effect.percent();
            }
        }
        return Math.min(90.0, sum);
    }

    // ---------------------------------------------------------------- 12月8日：分け灯と届かぬ手よけ（20階の祈願）

    /** 分け灯の灯の色（再び灯った十二の環の、暁の金とばら色のあいだ。世界の祈願の色）。 */
    public static final int LAMP_COLOR = 0xFFC48C;
    /** 分け灯の割合の上限（%。いくつあっても）。 */
    public static final double LAMP_CAP = 15.0;
    private static final net.minecraft.core.particles.DustParticleOptions LAMP_DUST =
            new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.77F, 0.55F), 0.8F);

    /**
     * 装備の特殊効果「分け灯」（12月8日：20階の祈願の★5「虹環の誓剣」と★4「分け灯の指輪」）：攻撃が当たって {@code dealt} の
     * ダメージを与えた人のまわり（いちばん長い {@code threshold} ブロック）で、HP の割合がいちばん低いほかのプレイヤー（味方。同じ
     * 割合なら近い人）が、与えたダメージの割合（合わせて {@link #LAMP_CAP}% まで）だけ回復する（足りない分まで）。HP が満ちている人・
     * 倒れている人・決闘の相手と、回復が届かない人（ロスト状態「届かぬ手」・断ち切られた人・「孤立」の人）は飛ばす。武器がひとりでに
     * 分けるので、助け合い（返り花・記憶の花）には数えない。回復した人（いなければ null。自動テストからも）。{@code among} は探す人
     * （null ならワールドの人。自動テストからも渡す）。
     */
    @javax.annotation.Nullable
    public static ServerPlayer lampShare(ServerPlayer attacker, PlayerData data, double dealt,
                                         @javax.annotation.Nullable List<ServerPlayer> among) {
        if (dealt <= 0.0 || !attacker.isAlive()) {
            return null;
        }
        double percent = 0.0;
        double radius = 0.0;
        for (SpecialEffect effect : active(attacker, data)) {
            if (effect.type() == SpecialEffect.Type.LAMP_SHARE) {
                percent += effect.percent();
                radius = Math.max(radius, effect.threshold());
            }
        }
        if (percent <= 0.0 || radius <= 0.0) {
            return null;
        }
        ServerPlayer best = null;
        PlayerData bestData = null;
        double bestRatio = 1.0;
        double bestDistance = Double.MAX_VALUE;
        Iterable<ServerPlayer> pool = among != null ? among : attacker.serverLevel().players();
        for (ServerPlayer other : pool) {
            if (other == attacker || other.level() != attacker.level() || !other.isAlive() || other.isSpectator()
                    || other.distanceToSqr(attacker) > radius * radius
                    || jp.amemaru.lostconnection.player.DownHandler.isDown(other)
                    || jp.amemaru.lostconnection.social.DuelService.areOpponents(attacker, other)
                    || other.hasEffect(jp.amemaru.lostconnection.core.registry.ModEffects.LOST_UNREACHED.get())
                    || jp.amemaru.lostconnection.combat.CutService.blocksSupport(other)) {
                continue;
            }
            PlayerData to = PlayerDataCapability.get(other).orElse(null);
            if (to == null || !to.isStatsReady() || to.getStats().maxHp() <= 0.0) {
                continue;
            }
            double ratio = to.getHp() / to.getStats().maxHp();
            double distance = other.distanceToSqr(attacker);
            if (ratio < bestRatio - 1.0E-9 || (best != null && Math.abs(ratio - bestRatio) <= 1.0E-9 && distance < bestDistance)) {
                best = other;
                bestData = to;
                bestRatio = ratio;
                bestDistance = distance;
            }
        }
        if (best == null) {
            return null;
        }
        double healed = jp.amemaru.lostconnection.job.HealService.heal(best, bestData, dealt * Math.min(LAMP_CAP, percent) / 100.0);
        if (healed <= 0.0) {
            return null;
        }
        lampThread(attacker, best);
        return best;
    }

    /** 分け灯の灯（持ち主の胸から、回復した人の胸へ、暁の金の粒の線と、着いた所の小さな光）。 */
    private static void lampThread(ServerPlayer from, ServerPlayer to) {
        net.minecraft.world.phys.Vec3 a = from.position().add(0.0, from.getBbHeight() * 0.6, 0.0);
        net.minecraft.world.phys.Vec3 b = to.position().add(0.0, to.getBbHeight() * 0.6, 0.0);
        int steps = Math.max(3, Math.min(14, (int) Math.ceil(a.distanceTo(b) / 0.7)));
        for (int i = 0; i <= steps; i++) {
            net.minecraft.world.phys.Vec3 p = a.lerp(b, i / (double) steps);
            from.serverLevel().sendParticles(LAMP_DUST, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        from.serverLevel().sendParticles(ParticleTypes.END_ROD, b.x, b.y, b.z, 2, 0.2, 0.2, 0.2, 0.01);
    }

    /** 装備の特殊効果「届かぬ手よけ」：ロスト状態「届かぬ手」の時間の短さ（%。12月8日：20階の祈願の★4「手灯のお守り」。合わせて90%まで）。 */
    public static double reachWard(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.REACH_WARD) {
                sum += effect.percent();
            }
        }
        return Math.min(90.0, sum);
    }

    // ---------------------------------------------------------------- 12月7日：鐘の余韻（23章のユニーク「呼び戻しの鐘」）

    /** 余韻の光の輪の色（古い銀の鐘の、淡い青白）。 */
    public static final int BELL_COLOR = 0xCFE6FF;
    /** 輪の半径（ブロック。横の広さ。高さは {@link #BELL_RING_HEIGHT} まで）。 */
    public static final double BELL_RING_RADIUS = 3.0;
    public static final double BELL_RING_HEIGHT = 2.5;
    /** 一度に残す輪の上限（古いものから消す）。 */
    static final int BELL_RINGS_MAX = 64;
    /** 同じ所の輪がこの tick 以上残っていれば、新しくつくらない（3秒）。 */
    public static final int BELL_RING_KEEP = 60;

    /** 余韻の光の輪（世界の所に残る）。 */
    record BellRing(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, net.minecraft.world.phys.Vec3 at,
                    double percent, long until, UUID owner) {
    }

    private static final List<BellRing> BELL_RINGS = new ArrayList<>();

    /** 鐘の余韻（いちばん強いもの。持っていなければ null）。 */
    @javax.annotation.Nullable
    public static SpecialEffect bellEcho(ServerPlayer caster, PlayerData data) {
        SpecialEffect best = null;
        for (SpecialEffect effect : active(caster, data)) {
            if (effect.type() == SpecialEffect.Type.BELL_ECHO && (best == null || effect.percent() > best.percent())) {
                best = effect;
            }
        }
        return best;
    }

    /**
     * スキルで回復した相手のまわりに、余韻の光の輪をつくる（{@code job.HealService#healBySkill} から）。同じ人の鐘の輪が、ほとんど同じ所
     * （1ブロックのうち）に {@link #BELL_RING_KEEP} tick 以上残っていれば、新しくつくらない（続けて癒す陣で、輪と演出が重なりすぎないように）。
     */
    public static void ringBell(ServerPlayer caster, ServerPlayer target, SpecialEffect effect) {
        long now = target.level().getGameTime();
        BELL_RINGS.removeIf(r -> now >= r.until() || now < r.until() - 20L * 60L);
        for (BellRing ring : BELL_RINGS) {
            if (ring.owner().equals(caster.getUUID()) && ring.dimension().equals(target.level().dimension())
                    && ring.at().distanceToSqr(target.position()) < 1.0 && ring.percent() >= effect.percent()
                    && ring.until() - now >= BELL_RING_KEEP) {
                return;
            }
        }
        if (BELL_RINGS.size() >= BELL_RINGS_MAX) {
            BELL_RINGS.remove(0);
        }
        BELL_RINGS.add(new BellRing(target.level().dimension(), target.position(), effect.percent(),
                now + Math.max(1L, Math.round(effect.threshold() * 20.0)), caster.getUUID()));
        fx(caster, GearFxS2C.Kind.BELL_RING, caster, target, BELL_COLOR);
    }

    /**
     * その人が余韻の光の輪の中にいるなら、受けるダメージの減る割合（%。いくつ重なっても、いちばん大きいものだけ。いなければ0）。
     * 決闘の相手の鐘の輪は数えない。
     */
    public static double bellGuard(ServerPlayer player) {
        if (BELL_RINGS.isEmpty()) {
            return 0.0;
        }
        long now = player.level().getGameTime();
        double best = 0.0;
        for (BellRing ring : BELL_RINGS) {
            if (now >= ring.until() || !ring.dimension().equals(player.level().dimension())) {
                continue;
            }
            double dx = player.getX() - ring.at().x;
            double dz = player.getZ() - ring.at().z;
            if (dx * dx + dz * dz > BELL_RING_RADIUS * BELL_RING_RADIUS || Math.abs(player.getY() - ring.at().y) > BELL_RING_HEIGHT) {
                continue;
            }
            ServerPlayer owner = player.server.getPlayerList().getPlayer(ring.owner());
            if (owner != null && owner != player && jp.amemaru.lostconnection.social.DuelService.areOpponents(owner, player)) {
                continue;
            }
            best = Math.max(best, ring.percent());
        }
        return best;
    }

    /** 自動テスト：余韻の光の輪を消す。 */
    public static void resetBellRings() {
        BELL_RINGS.clear();
    }

    /** 自動テスト：決まった所と時に、余韻の光の輪を置く（{@code until} の tick まで）。 */
    public static void testAddBellRing(ServerPlayer caster, net.minecraft.world.phys.Vec3 at, double percent, long until) {
        BELL_RINGS.add(new BellRing(caster.level().dimension(), at, percent, until, caster.getUUID()));
    }

    /** 自動テスト：残っている輪の数（切れたものも数える）。 */
    public static int bellRingCount() {
        return BELL_RINGS.size();
    }

    /**
     * 「孤の守り」（執行者シリーズの糸衣）：まわりに味方がいないときに、受けるダメージの減る割合（%。味方がいれば 0。
     * いくつあっても1つ分）。{@code among} は数える人（null ならワールドの人。自動テストからも渡す）。
     */
    public static double loneGuard(ServerPlayer player, PlayerData data, @javax.annotation.Nullable java.util.List<ServerPlayer> among) {
        double best = 0.0;
        double radius = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.LONE_GUARD && effect.percent() > best) {
                best = effect.percent();
                radius = effect.threshold();
            }
        }
        if (best <= 0 || alliesNear(player, radius, among) > 0) {
            return 0.0;
        }
        return Math.min(100.0, best);
    }

    /** 自動テスト：双打の覚えを消す。 */
    public static void resetTwin() {
        RECENT_HITS.clear();
        TWIN_READY.clear();
    }

    private static void twinResonance(ServerPlayer attacker, LivingEntity target, double dealt) {
        long now = attacker.serverLevel().getGameTime();
        for (TwinTrigger trigger : twinCheck(attacker, target, dealt, now, GearEffects::twinParams)) {
            if (!target.isAlive() || trigger.amount() <= 0.0) {
                continue;
            }
            ServerPlayer holder = trigger.holder();
            PENDING.add(new PendingProc(target, trigger.amount(), holder.damageSources().playerAttack(holder)));
            // 黒と銀の二本の糸：持ち主と味方から、敵へ
            fx(holder, GearFxS2C.Kind.DOUBLE, holder, target, 0xC8D2E0);
            net.minecraft.server.level.ServerLevel level = holder.serverLevel();
            for (ServerPlayer from : List.of(holder, trigger.partner())) {
                if (from.level() != level) {
                    continue;
                }
                net.minecraft.world.phys.Vec3 a = from.position().add(0.0, 1.2, 0.0);
                net.minecraft.world.phys.Vec3 b = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
                for (int i = 0; i <= 8; i++) {
                    net.minecraft.world.phys.Vec3 p = a.lerp(b, i / 8.0);
                    level.sendParticles(from == holder ? net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK
                            : net.minecraft.core.particles.ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
                }
            }
            level.playSound(null, target.getX(), target.getY(), target.getZ(), net.minecraft.sounds.SoundEvents.ANVIL_USE,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.7F);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 1.2F);
            holder.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.twin_resonance")
                    .withStyle(net.minecraft.ChatFormatting.AQUA), true);
        }
    }

    /** 攻撃が当たった後（追加ダメージ・吸収・双打）。 */
    public static void afterHit(ServerPlayer attacker, LivingEntity target, double dealt, boolean skill, DamageSource source) {
        if (procActive || dealt <= 0) {
            return;
        }
        PlayerData data = PlayerDataCapability.get(attacker).orElse(null);
        if (data == null) {
            return;
        }
        twinResonance(attacker, target, dealt);
        // 12月8日：分け灯（20階の祈願の★5「虹環の誓剣」・★4「分け灯の指輪」）。いちばん傷ついたほかのプレイヤーが回復する
        lampShare(attacker, data, dealt, null);
        for (SpecialEffect effect : active(attacker, data)) {
            if (!effect.source().matches(skill) || attacker.getRandom().nextDouble() * 100.0 >= effect.chance()) {
                continue;
            }
            if (effect.type() == SpecialEffect.Type.EXTRA_DAMAGE && target.isAlive()) {
                PENDING.add(new PendingProc(target, dealt * effect.percent() / 100.0, source));
                // 11月28日：追加ダメージが出た（相手に、武器の色の衝撃の輪と火花。低い打撃の音）
                fx(attacker, GearFxS2C.Kind.EXTRA, attacker, target, procColor(attacker, effect.type()));
                attacker.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                        net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_KNOCKBACK, net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 0.7F);
            } else if (effect.type() == SpecialEffect.Type.DOUBLE_HIT && target.isAlive()) {
                // 鏡の写しが、もう一度当たる（7階のボスのレア「鏡氷の短剣」）。11月28日：写しの刃の弧と、ガラスのかけら。ガラスの鳴る音
                PENDING.add(new PendingProc(target, dealt * effect.percent() / 100.0, source));
                fx(attacker, GearFxS2C.Kind.DOUBLE, attacker, target, procColor(attacker, effect.type()));
                attacker.level().playSound(null, target.getX(), target.getY(), target.getZ(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_HIT,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.7F);
            } else if (effect.type() == SpecialEffect.Type.HEAL_ON_HIT) {
                if (heal(attacker, data, dealt * effect.percent() / 100.0) > 0) {
                    // 11月28日：吸収（相手から自分へ、緑の光が流れこむ）
                    fx(attacker, GearFxS2C.Kind.DRAIN, attacker, target, procColor(attacker, effect.type()));
                }
            }
        }
    }

    /** たまった追加ダメージを与える（tick の終わり）。 */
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
    private static final Perf.Key PERF_TICK = Perf.key(GearEffects.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !RECENT_HITS.isEmpty() && event.getServer().getTickCount() % 100 == 0) {
            // 双打の古い覚えを捨てる
            long now = event.getServer().overworld().getGameTime();
            RECENT_HITS.values().removeIf(hits -> hits.values().stream().allMatch(h -> now - h.tick() > HIT_MEMORY));
            TWIN_READY.values().removeIf(t -> t < now);
            TAKEN.values().removeIf(taken -> taken.isEmpty() || now - (long) taken.peekLast()[0] > TAKEN_MEMORY);
        }
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) {
            return;
        }
        List<PendingProc> procs = new ArrayList<>(PENDING);
        PENDING.clear();
        procActive = true;
        try {
            for (PendingProc proc : procs) {
                if (proc.target().isAlive()) {
                    CombatService.applyDamage(proc.target(), proc.amount(), false, proc.source());
                }
            }
        } finally {
            procActive = false;
        }
    }

    // ---------------------------------------------------------------- 受ける

    /** 装備の特殊効果のロスト耐性（%）の合計（7階の名のある魔物のレアのお守り）。上限は {@code LostService} が決める。 */
    public static double lostResist(ServerPlayer player, PlayerData data) {
        double sum = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.LOST_RESIST) {
                sum += effect.percent();
            }
        }
        return sum;
    }

    /** 受けるダメージ（敵から）にかける倍率（被ダメージ減少と、近くの味方の「第七の門鍵」）。 */
    public static double incomingMultiplier(ServerPlayer player, PlayerData data) {
        double multiplier = 1.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.DAMAGE_REDUCTION) {
                multiplier *= Math.max(0.0, 1.0 - effect.percent() / 100.0);
            }
        }
        // 12月1日：まわりに味方がいないとき（執行者シリーズの糸衣「孤の守り」）
        double lone = loneGuard(player, data, null);
        if (lone > 0) {
            multiplier *= Math.max(0.0, 1.0 - lone / 100.0);
        }
        // 12月6日：まわりに味方がいるとき（16階の祈願の★4「比翼の指輪」）
        double pair = pairGuard(player, data, null);
        if (pair > 0) {
            multiplier *= Math.max(0.0, 1.0 - pair / 100.0);
        }
        // 12月7日：鐘の余韻の光の輪の中（23章のユニーク「呼び戻しの鐘」）
        double bell = bellGuard(player);
        if (bell > 0) {
            multiplier *= Math.max(0.0, 1.0 - bell / 100.0);
        }
        double ward = partyWard(player);
        if (ward > 0) {
            multiplier *= Math.max(0.0, 1.0 - ward / 100.0);
            // 11月28日：認証が受けたダメージを減らした（その人に、翠の六角の盾が一瞬光る）
            if (shouldShow(WARD_SHOWN, player, player.level().getGameTime())) {
                fx(player, GearFxS2C.Kind.WARD, null, player, WARD_COLOR);
            }
        }
        return multiplier;
    }

    /** 自分のまわり（{@code radius} ブロック）の、ほかのプレイヤー（味方）の数。決闘の相手は数えない。 */
    public static int alliesNear(ServerPlayer player, double radius) {
        return alliesNear(player, radius, null);
    }

    /** {@link #alliesNear(ServerPlayer, double)}。{@code among} は数える人（null ならワールドの人。自動テストからも渡す）。 */
    public static int alliesNear(ServerPlayer player, double radius, @javax.annotation.Nullable java.util.List<ServerPlayer> among) {
        int count = 0;
        Iterable<ServerPlayer> pool = among != null ? among : player.serverLevel().players();
        for (ServerPlayer other : pool) {
            if (other != player && other.isAlive() && !other.isSpectator() && other.distanceToSqr(player) <= radius * radius
                    && !jp.amemaru.lostconnection.player.DownHandler.isDown(other)
                    && !jp.amemaru.lostconnection.social.DuelService.areOpponents(player, other)) {
                count++;
            }
        }
        return count;
    }

    /**
     * 「記憶の絆」（10階のレア。11月30日）：{@code radius} ブロック以内の、違うパーティ（またはパーティなし）の味方の数。
     * {@code among} は数える人（null ならワールドの人。自動テストからも渡す）。
     */
    public static int kindredNear(ServerPlayer player, double radius, @javax.annotation.Nullable java.util.List<ServerPlayer> among) {
        int count = 0;
        Iterable<ServerPlayer> pool = among != null ? among : player.serverLevel().players();
        for (ServerPlayer other : pool) {
            if (other != player && other.level() == player.level() && other.isAlive() && !other.isSpectator()
                    && other.distanceToSqr(player) <= radius * radius
                    && !jp.amemaru.lostconnection.player.DownHandler.isDown(other)
                    && !jp.amemaru.lostconnection.social.DuelService.areOpponents(player, other)
                    && !jp.amemaru.lostconnection.party.PartyService.sameParty(player, other)) {
                count++;
            }
        }
        return count;
    }

    /**
     * 「第七の門鍵」（5階のユニーク。11月24日）：近くに、門鍵を付けていて、まわりに味方が3人以上いる人がいれば、受けるダメージの
     * 減る割合（%。いなければ 0。いくつあっても1つ分）。
     */
    public static double partyWard(ServerPlayer player) {
        double best = 0.0;
        for (ServerPlayer wearer : player.serverLevel().players()) {
            if (!wearer.isAlive() || wearer.isSpectator()) {
                continue;
            }
            PlayerData data = PlayerDataCapability.get(wearer).orElse(null);
            if (data == null) {
                continue;
            }
            for (SpecialEffect effect : active(wearer, data)) {
                if (effect.type() != SpecialEffect.Type.PARTY_WARD || effect.percent() <= best) {
                    continue;
                }
                double radius = effect.threshold();
                if (wearer.distanceToSqr(player) <= radius * radius && alliesNear(wearer, radius) >= 3) {
                    best = effect.percent();
                }
            }
        }
        return best;
    }

    /**
     * 「近衛の誓盾」（9階のボスのレア。11月28日）：{@code player} が受けるダメージを肩代わりする人（まわりで、誓盾を持っていて、
     * いちばん多く肩代わりする人。いなければ null）と、その割合（%）。自分自身・倒れている人・決闘の相手は肩代わりしない。
     */
    @javax.annotation.Nullable
    public static java.util.Map.Entry<ServerPlayer, Double> oathGuard(ServerPlayer player) {
        ServerPlayer best = null;
        double bestPercent = 0.0;
        for (ServerPlayer wearer : player.serverLevel().players()) {
            if (wearer == player || !wearer.isAlive() || wearer.isSpectator()
                    || jp.amemaru.lostconnection.player.DownHandler.isDown(wearer)
                    || jp.amemaru.lostconnection.social.DuelService.areOpponents(player, wearer)) {
                continue;
            }
            PlayerData data = PlayerDataCapability.get(wearer).orElse(null);
            if (data == null) {
                continue;
            }
            for (SpecialEffect effect : active(wearer, data)) {
                if (effect.type() != SpecialEffect.Type.OATH_GUARD || effect.percent() <= bestPercent) {
                    continue;
                }
                double radius = effect.threshold();
                if (wearer.distanceToSqr(player) <= radius * radius) {
                    best = wearer;
                    bestPercent = effect.percent();
                }
            }
        }
        return best == null ? null : java.util.Map.entry(best, bestPercent);
    }

    /** 回復の守り（4階のレア「祈り手の鈴」）：使い手の、回復したときの防御の上がり（%。なければ 0）。 */
    public static double healWard(ServerPlayer caster, PlayerData data) {
        double best = 0.0;
        for (SpecialEffect effect : active(caster, data)) {
            if (effect.type() == SpecialEffect.Type.HEAL_WARD) {
                best = Math.max(best, effect.percent());
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- 時間

    /** 5秒ごとのHP自動回復。 */
    public static void tick(ServerPlayer player, PlayerData data) {
        if (player.tickCount % 20 == 0 && data.isStatsReady()) {
            tickWard(player, data);
            tickEmberOath(player, data, null);
        }
        if (player.tickCount % SLOW_FALL_INTERVAL == 0) {
            tickSlowFall(player, data);
        }
        if (player.tickCount % REGEN_INTERVAL != 0 || !data.isStatsReady() || player.isDeadOrDying()) {
            return;
        }
        double percent = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.REGEN) {
                percent += effect.percent();
            }
        }
        if (percent > 0) {
            heal(player, data, data.getStats().maxHp() * percent / 100.0);
        }
    }

    /** HPを戻す（戻った量を返す）。 */
    private static double heal(ServerPlayer player, PlayerData data, double amount) {
        if (!data.isStatsReady() || amount <= 0 || player.isDeadOrDying()) {
            return 0.0;
        }
        double before = data.getHp();
        data.setHp(before + amount);
        double healed = data.getHp() - before;
        if (healed > 0) {
            VitalsService.pushVanillaHealth(player, data);
            CombatTextS2C.send(player, healed, CombatTextS2C.Kind.HEAL);
        }
        return healed;
    }

    // ---------------------------------------------------------------- 見える演出（11月28日）

    /** 認証（第七の門鍵）の色。 */
    public static final int WARD_COLOR = 0x5FE0A8;

    /** 特殊効果の演出の色：固有スキルのある武器を持っていれば、その武器の色。なければ効果ごとの色。 */
    static int procColor(ServerPlayer player, SpecialEffect.Type type) {
        UniqueSkillDef unique = UniqueSkills.forStack(player.getMainHandItem());
        if (unique != null) {
            return unique.color();
        }
        return switch (type) {
            case EXTRA_DAMAGE -> 0xFFB347;
            case DOUBLE_HIT -> 0xD8F0FF;
            case HEAL_ON_HIT -> 0x8CFF9E;
            case EXECUTE -> 0x5FE0A8;
            // 12月1日：ロスト狩り（断ち鋏の双剣）は、断ち切った糸の青緑がかった白
            case LOST_BANE -> 0xC8F7EE;
            default -> 0xFFE08A;
        };
    }

    private static void fx(ServerPlayer near, GearFxS2C.Kind kind, @javax.annotation.Nullable LivingEntity source, LivingEntity target, int color) {
        new GearFxS2C(kind, source == null ? -1 : source.getId(), target.getId(), color).sendNear(near.serverLevel(), target.position());
    }

    /** 同じ相手に続けて出しすぎないか（出してよければ、今の時を覚える）。 */
    private static boolean shouldShow(java.util.Map<Integer, Long> shown, LivingEntity target, long now) {
        Long last = shown.get(target.getId());
        if (last != null && now - last < FX_GAP && now >= last) {
            return false;
        }
        if (shown.size() > 512) {
            shown.clear();
        }
        shown.put(target.getId(), now);
        return true;
    }

    /**
     * 認証（第七の門鍵）が働いているか（1秒ごと）：付けている人のまわりに味方が3人以上いれば、付けている人と、その範囲の味方に
     * 「認証」の状態（アイコン）をつける。働きはじめた・やんだときは、付けている人の足もとの翠の環を出す・消す（{@link GearFxS2C}）。
     * 受けるダメージを減らす働きそのものは {@link #partyWard} のまま。
     */
    private static void tickWard(ServerPlayer player, PlayerData data) {
        double radius = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.PARTY_WARD) {
                radius = Math.max(radius, effect.threshold());
            }
        }
        boolean on = radius > 0 && player.isAlive() && alliesNear(player, radius) >= 3;
        boolean was = WARD_ACTIVE.contains(player.getUUID());
        if (on) {
            WARD_ACTIVE.add(player.getUUID());
            net.minecraft.world.effect.MobEffect ward = jp.amemaru.lostconnection.core.registry.ModEffects.GATE_WARD.get();
            for (ServerPlayer other : player.serverLevel().players()) {
                if (other.isAlive() && !other.isSpectator() && other.distanceToSqr(player) <= radius * radius
                        && !jp.amemaru.lostconnection.social.DuelService.areOpponents(player, other)) {
                    other.addEffect(new net.minecraft.world.effect.MobEffectInstance(ward, 30, 0, true, false, true));
                }
            }
        } else {
            WARD_ACTIVE.remove(player.getUUID());
        }
        if (on != was) {
            fx(player, on ? GearFxS2C.Kind.WARD_ON : GearFxS2C.Kind.WARD_OFF, player, player, WARD_COLOR);
            if (on) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        jp.amemaru.lostconnection.core.registry.ModSounds.get("unique.ward"), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
            }
        }
    }

    // ---------------------------------------------------------------- 残り火の誓い（12月7日。23章のユニーク「誓いの残り火」）

    /** 残り火の誓いで味方を癒す距離（ブロック）【補完】。 */
    public static final double EMBER_RADIUS = 8.0;
    /** 残り火の色（深紅のマントと、燃えさしの橙）。 */
    public static final int EMBER_COLOR = 0xFF7A2E;
    private static final java.util.Set<java.util.UUID> EMBER_ACTIVE = new java.util.HashSet<>();

    /**
     * 残り火の誓い（1秒ごと）：「誓いの残り火」を持っている人のHPが threshold% を切っているあいだ、まわり {@link #EMBER_RADIUS} ブロックの
     * 味方（ほかのプレイヤー。決闘の相手は除く）のHPを、それぞれの最大HPの percent% ずつ戻す。持っている人のまわりに燃えさしの粒、
     * 癒された人に小さな火の粉。働きはじめたときに、本人に知らせと音。倒れている人（起こすのを待つ人）は癒さない。癒した人数を返す。
     * {@code among} は癒す人の候補（null ならワールドの人。自動テストからも渡す）。
     */
    public static int tickEmberOath(ServerPlayer player, PlayerData data, @javax.annotation.Nullable List<ServerPlayer> among) {
        double line = 0.0;
        double percent = 0.0;
        for (SpecialEffect effect : active(player, data)) {
            if (effect.type() == SpecialEffect.Type.EMBER_OATH) {
                line = Math.max(line, effect.threshold());
                percent = Math.max(percent, effect.percent());
            }
        }
        boolean on = percent > 0 && player.isAlive() && !player.isSpectator()
                && data.getHp() < data.getStats().maxHp() * line / 100.0;
        if (!on) {
            EMBER_ACTIVE.remove(player.getUUID());
            return 0;
        }
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        if (EMBER_ACTIVE.add(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.ember_oath.burning")
                    .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sounds.SoundEvents.FIRECHARGE_USE,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 0.7F);
        }
        net.minecraft.core.particles.DustParticleOptions ember = new net.minecraft.core.particles.DustParticleOptions(
                new org.joml.Vector3f(1.0F, 0.48F, 0.18F), 1.1F);
        level.sendParticles(ember, player.getX(), player.getY() + 0.9, player.getZ(), 10, 0.6, 0.7, 0.6, 0.0);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME, player.getX(), player.getY() + 0.4, player.getZ(), 3,
                0.5, 0.2, 0.5, 0.01);
        int healed = 0;
        for (ServerPlayer other : among != null ? among : level.players()) {
            if (other == player || !other.isAlive() || other.isSpectator() || other.distanceToSqr(player) > EMBER_RADIUS * EMBER_RADIUS
                    || jp.amemaru.lostconnection.player.DownHandler.isDown(other)
                    || jp.amemaru.lostconnection.social.DuelService.areOpponents(player, other)) {
                continue;
            }
            PlayerData otherData = jp.amemaru.lostconnection.player.PlayerDataCapability.get(other).orElse(null);
            if (otherData == null || !otherData.isStatsReady()) {
                continue;
            }
            if (heal(other, otherData, otherData.getStats().maxHp() * percent / 100.0) > 0) {
                healed++;
                level.sendParticles(ember, other.getX(), other.getY() + 1.2, other.getZ(), 4, 0.3, 0.4, 0.3, 0.0);
            }
        }
        return healed;
    }

    /** 残り火の誓いが働いているか（テストで使う）。 */
    public static boolean emberActive(ServerPlayer player) {
        return EMBER_ACTIVE.contains(player.getUUID());
    }

    /** 認証が働いているか（テストで使う）。 */
    public static boolean wardActive(ServerPlayer player) {
        return WARD_ACTIVE.contains(player.getUUID());
    }

    // ---------------------------------------------------------------- 移動の速さ

    /** 品の属性に、移動の速さの特殊効果を足す（壊れた品には足さない）。 */
    public static Multimap<Attribute, AttributeModifier> withMoveSpeed(Multimap<Attribute, AttributeModifier> base,
                                                                      ItemStack stack, EquipmentSlot slot) {
        EquipmentDef def = GearItems.defs().get(stack);
        if (def == null || def.effects().isEmpty() || GearData.isBroken(stack, def)) {
            return base;
        }
        double percent = 0.0;
        for (SpecialEffect effect : def.effects()) {
            if (effect.type() == SpecialEffect.Type.MOVE_SPEED) {
                percent += effect.percent();
            }
        }
        if (percent <= 0) {
            return base;
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(base);
        builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPEED_UUIDS[slot.ordinal() % SPEED_UUIDS.length],
                "amemaru:gear_speed", percent / 100.0, AttributeModifier.Operation.MULTIPLY_BASE));
        return builder.build();
    }
}
