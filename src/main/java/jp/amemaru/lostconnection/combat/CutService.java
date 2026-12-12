package jp.amemaru.lostconnection.combat;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.CutS2C;
import jp.amemaru.lostconnection.network.s2c.StatusFxS2C;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 断ち切り（12月1日。15階「召喚装置の中枢」）【補完】。Phase 0-A 10章の断絶の執行者「『断ち切り』で2人のプレイヤーの間に線を引いて
 * 切る。切られた2人はパーティから一時的に外れる（HUDから消える、回復が届かない、強化が切れる）。2人が近づいてしゃがみ、3秒触れ合う
 * 『結び直し』で戻る」「『全断絶』で全員のパーティが一時的に解散。近くの誰とでも結び直すと、新しい2人組の絆（臨時の強化）ができる」と、
 * 9章の15階のギミック「切られた仲間と『結び直す』」。
 *
 * <ul>
 *   <li>{@link #cut}：ふたりの間を切る（{@link Kind#PAIR}。結び直せるのは、その相手とだけ）。{@link #cutAlone}：相手のいない断ち切り
 *       （階にひとりのとき。{@link Kind#ALONE}。ひとりでしゃがみ続けると {@link #SOLO_RETIE_TICKS} tick で結び直る）。
 *       {@link #cutAny}：全断絶（{@link Kind#ANY}。ほかの「全断絶」の人なら、だれとでも結び直せる）</li>
 *   <li>断ち切られている間：パーティの欄から消え（{@link CutS2C}。本人には、仲間がひとりも見えない）、ほかの人からの回復・強化・障壁・
 *       盾結びが届かない（{@link #blocksSupport}。スキルの効き目と {@code HealService}）。断ち切られた瞬間に、強化は切れる</li>
 *   <li>結び直し：ふたりとも {@link #RETIE_RANGE} ブロックのうちで、しゃがみ続ける（{@link #RETIE_TICKS} tick）。結び直すと、ふたりとも
 *       戻り、{@link Listener} に知らせる（結び門の結び目・執行者の絆）</li>
 *   <li>時間（{@link Cut#until}）が来ても戻る。ログアウトした人の相手は、ひとりで結び直せるようになる</li>
 * </ul>
 * <p>ロスト状態ではない（ロスト耐性・ほどく技・結び紐では解けない。結び直すしかない）。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class CutService {
    /** 結び直しにかかる時間（3秒。Phase 0-A 10章）。 */
    public static final int RETIE_TICKS = 60;
    /** ひとりの結び直しにかかる時間（6秒。ひとりの形は時間がかかる。改善計画 B-5「人数の要る仕掛けは、ひとりのときの形を決めておく」）。 */
    public static final int SOLO_RETIE_TICKS = 120;
    /** 結び直しで「そば」とする距離。 */
    public static final double RETIE_RANGE = 2.5;
    /** ロスト状態「孤立」：このブロックのうちに、ほかの人がいないと、受けるダメージが増える。 */
    public static final double ISOLATION_RANGE = 6.0;
    /** ロスト状態「孤立」で、近くにだれもいないときに受けるダメージの倍率。 */
    public static final double ISOLATION_TAKEN = 1.2;
    /** 絆（全断絶のあとの、新しい2人組）：与えるダメージ +%。 */
    public static final double BOND_POWER = 15.0;
    /** 絆：受けるダメージ −%。 */
    public static final double BOND_GUARD = 10.0;

    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.96F, 0.97F, 1.0F), 1.1F);
    private static final DustParticleOptions BLACK = new DustParticleOptions(new Vector3f(0.05F, 0.05F, 0.07F), 1.3F);
    private static final DustParticleOptions TEAL = new DustParticleOptions(new Vector3f(0.45F, 0.92F, 0.86F), 1.0F);

    /** 断ち切りの種類。 */
    public enum Kind {
        /** ふたりの間を切った（その相手とだけ結び直せる）。 */
        PAIR,
        /** 相手のいない断ち切り（ひとりで結び直す）。 */
        ALONE,
        /** 全断絶（ほかの全断絶の人なら、だれとでも結び直せる）。 */
        ANY
    }

    /** 断ち切り（{@code until}：戻る時。ゲームの時間。{@code source}：何に切られたか。知らせと記録）。 */
    public record Cut(Kind kind, @Nullable UUID partner, long until, String source) {
    }

    /** 結び直したときの知らせ（{@code b} はひとりの結び直しなら null）。 */
    @FunctionalInterface
    public interface Listener {
        void onRetied(ServerPlayer a, @Nullable ServerPlayer b, Cut cut);
    }

    private static final Map<UUID, Cut> CUTS = new HashMap<>();
    /** 結び直しの進み（ふたりの組のキー、ひとりなら本人 → tick）。 */
    private static final Map<String, Integer> PROGRESS = new HashMap<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static boolean dirty;

    private CutService() {
    }

    /** 結び直しの知らせを受ける（結び門・執行者）。 */
    public static void listen(Listener listener) {
        if (!LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    // ================================================================ 切る

    /** ふたりの間を切る（{@code ticks} のあいだ。どちらかがもう切られていれば、新しい断ち切りで上書きする）。 */
    public static void cut(ServerPlayer a, ServerPlayer b, int ticks, String source) {
        if (a == b) {
            cutAlone(a, ticks, source);
            return;
        }
        long until = now(a) + Math.max(20, ticks);
        apply(a, new Cut(Kind.PAIR, b.getUUID(), until, source), b);
        apply(b, new Cut(Kind.PAIR, a.getUUID(), until, source), a);
        snip(a, b);
    }

    /** 相手のいない断ち切り（ひとりのとき）。 */
    public static void cutAlone(ServerPlayer a, int ticks, String source) {
        apply(a, new Cut(Kind.ALONE, null, now(a) + Math.max(20, ticks), source), null);
        snip(a, null);
    }

    /** 全断絶：みな、だれとでも結び直せる断ち切りになる（ひとりしかいなければ、ひとりの断ち切り）。 */
    public static void cutAny(Collection<ServerPlayer> players, int ticks, String source) {
        List<ServerPlayer> alive = new ArrayList<>();
        for (ServerPlayer p : players) {
            if (p.isAlive() && !p.isSpectator()) {
                alive.add(p);
            }
        }
        if (alive.size() == 1) {
            cutAlone(alive.get(0), ticks, source);
            return;
        }
        for (ServerPlayer p : alive) {
            apply(p, new Cut(Kind.ANY, null, now(p) + Math.max(20, ticks), source), null);
            snip(p, null);
        }
    }

    private static void apply(ServerPlayer p, Cut cut, @Nullable ServerPlayer partner) {
        if (!p.isAlive() || p.isSpectator()) {
            return;
        }
        Cut before = CUTS.put(p.getUUID(), cut);
        clearProgress(p.getUUID());
        int ticks = (int) Math.max(1, Math.min(Integer.MAX_VALUE, cut.until() - now(p)));
        p.removeEffect(ModEffects.CUT.get());
        p.addEffect(new MobEffectInstance(ModEffects.CUT.get(), ticks, 0, false, true, true));
        // 強化が切れる（Phase 0-A 10章）
        PlayerDataCapability.get(p).ifPresent(data -> data.getBuffs().clear());
        StatusService.sync(p, StatusFxS2C.Event.NONE);
        Component message = switch (cut.kind()) {
            case PAIR -> Component.translatable("message.amemaru.cut.pair", partner == null ? Component.literal("?") : partner.getDisplayName());
            case ALONE -> Component.translatable("message.amemaru.cut.alone");
            case ANY -> Component.translatable("message.amemaru.cut.any");
        };
        p.displayClientMessage(message.copy().withStyle(ChatFormatting.WHITE), true);
        if (before == null) {
            p.sendSystemMessage(Component.translatable("message.amemaru.cut.hint").withStyle(ChatFormatting.GRAY));
        }
        dirty = true;
    }

    /** 切った所の見え方：ふたりの間に白い線が走り、まん中で黒く断たれる。大鋏の音。 */
    private static void snip(ServerPlayer a, @Nullable ServerPlayer b) {
        ServerLevel level = a.serverLevel();
        Vec3 from = a.position().add(0.0, 1.1, 0.0);
        if (b != null && b.level() == level) {
            Vec3 to = b.position().add(0.0, 1.1, 0.0);
            int n = (int) Math.min(40, Math.max(6, from.distanceTo(to) * 2.0));
            for (int i = 0; i <= n; i++) {
                Vec3 p = from.lerp(to, i / (double) n);
                level.sendParticles(Math.abs(i - n / 2) <= 1 ? BLACK : WHITE, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
            Vec3 mid = from.lerp(to, 0.5);
            level.sendParticles(ParticleTypes.WHITE_ASH, mid.x, mid.y, mid.z, 20, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.4F, 0.6F);
        } else {
            level.sendParticles(BLACK, from.x, from.y, from.z, 14, 0.5, 0.5, 0.5, 0.0);
            level.sendParticles(ParticleTypes.WHITE_ASH, from.x, from.y, from.z, 20, 0.4, 0.5, 0.4, 0.02);
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.2F, 0.5F);
    }

    // ================================================================ 調べる

    /** 断ち切られているか。 */
    public static boolean isCut(Player player) {
        return CUTS.containsKey(player.getUUID());
    }

    /** 断ち切られているか（UUID）。 */
    public static boolean isCut(UUID id) {
        return CUTS.containsKey(id);
    }

    @Nullable
    public static Cut cutOf(UUID id) {
        return CUTS.get(id);
    }

    /** 断ち切られている人（パーティの欄から消す人）。 */
    public static Set<UUID> cutPlayers() {
        return new LinkedHashSet<>(CUTS.keySet());
    }

    /** ほかの人からの回復・強化・障壁・盾結びが届かないか（断ち切られている・ロスト状態「孤立」）。 */
    public static boolean blocksSupport(ServerPlayer target) {
        return isCut(target) || target.hasEffect(ModEffects.LOST_ISOLATION.get());
    }

    /** ロスト状態「孤立」で、近くにだれもいないか（受けるダメージが増える）。 */
    public static boolean isolatedAlone(ServerPlayer player) {
        if (!player.hasEffect(ModEffects.LOST_ISOLATION.get())) {
            return false;
        }
        double range = ISOLATION_RANGE * ISOLATION_RANGE;
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other != player && other.isAlive() && !other.isSpectator() && other.distanceToSqr(player) <= range) {
                return false;
            }
        }
        return true;
    }

    // ================================================================ 結び直し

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
    private static final Perf.Key PERF_TICK = Perf.key(CutService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (!CUTS.isEmpty()) {
            long now = server.overworld().getGameTime();
            for (Map.Entry<UUID, Cut> entry : new ArrayList<>(CUTS.entrySet())) {
                ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
                if (entry.getValue().until() <= now) {
                    expire(entry.getKey(), p);
                    continue;
                }
                if (p != null && CUTS.containsKey(p.getUUID())) {
                    tickRetie(p, p.serverLevel().players(), now);
                }
            }
        }
        if (dirty) {
            dirty = false;
            ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new CutS2C(new ArrayList<>(CUTS.keySet())));
        }
    }

    /**
     * 1 tick 分の結び直し（自動テストからも、まわりの人を渡して呼ぶ）。結び直したら true。ふたりの結び直しは、UUID の小さいほうの
     * 人の番で数える（ふたりとも呼ばれても、倍の速さにならない）。
     */
    public static boolean tickRetie(ServerPlayer p, Iterable<? extends ServerPlayer> around, long now) {
        Cut cut = CUTS.get(p.getUUID());
        if (cut == null) {
            return false;
        }
        if (!ready(p)) {
            clearProgress(p.getUUID());
            return false;
        }
        if (cut.kind() == Kind.ALONE) {
            String key = p.getUUID().toString();
            int ticks = PROGRESS.merge(key, 1, Integer::sum);
            int need = retieTicks(p, null, true);
            progress(p, null, ticks, need);
            if (ticks >= need) {
                retie(p, null, cut);
                return true;
            }
            return false;
        }
        ServerPlayer partner = partner(p, cut, around);
        if (partner == null) {
            clearProgress(p.getUUID());
            return false;
        }
        if (p.getUUID().compareTo(partner.getUUID()) > 0) {
            return false;
        }
        String key = pairKey(p.getUUID(), partner.getUUID());
        int ticks = PROGRESS.merge(key, 1, Integer::sum);
        int need = retieTicks(p, partner, false);
        progress(p, partner, ticks, need);
        if (ticks >= need) {
            retie(p, partner, cut);
            return true;
        }
        return false;
    }

    /** 結び直しの相手：PAIR はその相手、ANY はそばの「全断絶」の人（いちばん近い）。ふたりともしゃがんでいる。 */
    @Nullable
    private static ServerPlayer partner(ServerPlayer p, Cut cut, Iterable<? extends ServerPlayer> around) {
        ServerPlayer best = null;
        double bestDistance = RETIE_RANGE * RETIE_RANGE;
        for (ServerPlayer other : around) {
            if (other == p || other.level() != p.level() || !ready(other)) {
                continue;
            }
            Cut theirs = CUTS.get(other.getUUID());
            if (theirs == null) {
                continue;
            }
            boolean match = cut.kind() == Kind.PAIR ? other.getUUID().equals(cut.partner()) && p.getUUID().equals(theirs.partner())
                    : cut.kind() == Kind.ANY && theirs.kind() == Kind.ANY;
            if (!match) {
                continue;
            }
            double d = other.distanceToSqr(p);
            if (d <= bestDistance) {
                bestDistance = d;
                best = other;
            }
        }
        return best;
    }

    private static boolean ready(ServerPlayer p) {
        return p.isShiftKeyDown() && p.isAlive() && !p.isSpectator() && !DownHandler.isDown(p);
    }

    /**
     * 結び直しにかかる tick（ひとりなら長い）。15階のボスのレア「結び直しの外套」（{@code quick_retie}）を、ふたりのどちらかが着ていれば
     * 短くなる（半分まで）。
     */
    public static int retieTicks(ServerPlayer p, @Nullable ServerPlayer partner, boolean alone) {
        int base = alone ? SOLO_RETIE_TICKS : RETIE_TICKS;
        double quick = jp.amemaru.lostconnection.equipment.GearEffects.quickRetie(p, partner);
        return Math.max(1, (int) Math.round(base * (1.0 - quick)));
    }

    private static void progress(ServerPlayer p, @Nullable ServerPlayer partner, int ticks, int need) {
        ServerLevel level = p.serverLevel();
        if (ticks % 5 == 0) {
            Vec3 a = p.position().add(0, 1.0, 0);
            if (partner != null) {
                Vec3 b = partner.position().add(0, 1.0, 0);
                for (int i = 0; i <= 6; i++) {
                    Vec3 q = a.lerp(b, i / 6.0);
                    level.sendParticles(TEAL, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0.0);
                }
            } else {
                level.sendParticles(TEAL, a.x, a.y, a.z, 4, 0.35, 0.4, 0.35, 0.0);
            }
        }
        if (ticks % 10 == 0 && ticks < need) {
            int percent = ticks * 100 / need;
            Component text = partner == null ? Component.translatable("message.amemaru.cut.retying_alone", percent)
                    : Component.translatable("message.amemaru.cut.retying", partner.getDisplayName(), percent);
            p.displayClientMessage(text.copy().withStyle(ChatFormatting.AQUA), true);
            if (partner != null) {
                partner.displayClientMessage(Component.translatable("message.amemaru.cut.retying", p.getDisplayName(), percent)
                        .withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    private static void retie(ServerPlayer a, @Nullable ServerPlayer b, Cut cut) {
        uncut(a);
        if (b != null) {
            uncut(b);
        }
        ServerLevel level = a.serverLevel();
        level.playSound(null, a.getX(), a.getY(), a.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.4F);
        level.sendParticles(ParticleTypes.END_ROD, a.getX(), a.getY() + 1.0, a.getZ(), 16, 0.4, 0.6, 0.4, 0.03);
        if (b != null) {
            level.sendParticles(ParticleTypes.END_ROD, b.getX(), b.getY() + 1.0, b.getZ(), 16, 0.4, 0.6, 0.4, 0.03);
            a.displayClientMessage(Component.translatable("message.amemaru.cut.retied", b.getDisplayName()).withStyle(ChatFormatting.GOLD), true);
            b.displayClientMessage(Component.translatable("message.amemaru.cut.retied", a.getDisplayName()).withStyle(ChatFormatting.GOLD), true);
        } else {
            a.displayClientMessage(Component.translatable("message.amemaru.cut.retied_alone").withStyle(ChatFormatting.GOLD), true);
        }
        // 12月1日：結び直した覚え（執行者シリーズの武器「結び手の刃」）
        jp.amemaru.lostconnection.equipment.GearEffects.onRetied(a);
        if (b != null) {
            jp.amemaru.lostconnection.equipment.GearEffects.onRetied(b);
        }
        for (Listener listener : List.copyOf(LISTENERS)) {
            try {
                listener.onRetied(a, b, cut);
            } catch (RuntimeException e) {
                AmemaruMod.LOGGER.error("[amemaru] A retie listener failed", e);
            }
        }
    }

    /** 断ち切りを解く（結び直し・時間切れ・管理者）。 */
    public static void uncut(ServerPlayer p) {
        if (CUTS.remove(p.getUUID()) != null) {
            dirty = true;
        }
        clearProgress(p.getUUID());
        p.removeEffect(ModEffects.CUT.get());
    }

    private static void expire(UUID id, @Nullable ServerPlayer p) {
        CUTS.remove(id);
        clearProgress(id);
        dirty = true;
        if (p != null) {
            p.removeEffect(ModEffects.CUT.get());
            p.displayClientMessage(Component.translatable("message.amemaru.cut.faded").withStyle(ChatFormatting.GRAY), true);
        }
    }

    private static void clearProgress(UUID id) {
        String self = id.toString();
        PROGRESS.keySet().removeIf(k -> k.equals(self) || k.startsWith(self + "|") || k.endsWith("|" + self));
    }

    private static String pairKey(UUID a, UUID b) {
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    /** ログアウトした人の断ち切りは消え、相手はひとりで結び直せるようになる。 */
    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        Cut cut = CUTS.remove(id);
        clearProgress(id);
        if (cut != null) {
            dirty = true;
            if (cut.kind() == Kind.PAIR && cut.partner() != null) {
                Cut theirs = CUTS.get(cut.partner());
                if (theirs != null && theirs.kind() == Kind.PAIR) {
                    CUTS.put(cut.partner(), new Cut(Kind.ALONE, null, theirs.until(), theirs.source()));
                }
            }
        }
    }

    /** 管理者・自動テスト：すべての断ち切りを消す。 */
    public static void clearAll(MinecraftServer server) {
        for (UUID id : new ArrayList<>(CUTS.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.removeEffect(ModEffects.CUT.get());
            }
        }
        CUTS.clear();
        PROGRESS.clear();
        dirty = true;
    }

    /** 自動テスト：その人の断ち切りを消す（ほかの人の知らせはしない）。 */
    public static void forget(ServerPlayer p) {
        CUTS.remove(p.getUUID());
        clearProgress(p.getUUID());
        p.removeEffect(ModEffects.CUT.get());
    }
}
