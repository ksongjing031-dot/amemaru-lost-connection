package jp.amemaru.lostconnection.equipment;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.guild.GuildState;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 12月7日（その19の3の6）：ユニーク装備の成長「共鳴」（Phase 0-A 23章の共通のルール「使うほど育つ。共鳴段階Ⅰ→Ⅱ→Ⅲで固有スキルが強まり、
 * 光や部品が増える。段階を上げる条件は『違う仲間と一緒に使うこと』（例：別々の仲間10人と同じ戦闘で固有スキルを使う）」）【補完】。
 *
 * <ul>
 *   <li>数えるもの：そのユニーク装備を「一緒に使った」ちがう仲間（ほかのプレイヤー）の数。台帳の記録（{@code allies}）に残し、品に段階と
 *       人数を写す（譲渡しても品について行く）。共鳴Ⅱは {@link #STAGE_2} 人、Ⅲは {@link #STAGE_3} 人</li>
 *   <li>一緒に使う：戦いの中で着けている・持っている（10秒ごと。{@link #NEAR} ブロック以内の、同じく戦いの中のほかのプレイヤー）と、
 *       品ごとの場面（五十年竿：そばで釣る人・真眼の拡大鏡：依頼の持ち主・おかえりのしおり：一緒に帰った人・虹橋の旗：声援の届いた人・
 *       祭りの灯籠：街で灯りのそばにいた人・古代語の眼鏡：隠し部屋へ案内した仲間・エミルの一打：工房で一緒にいた人）</li>
 *   <li>強まる：固有スキル（特殊効果）の数値が、Ⅱで1.1倍・Ⅲで1.2倍（{@link #scale}。時間の短くなるもの〈結び直しの間〉は短く、
 *       帰る場所はⅢで1日2回、真眼はⅢで留め糸が2つ減る、呼び寄せは珍しい魚がさらに出やすい、祭りの灯籠はさらに明るい）</li>
 *   <li>光や部品が増える：段階が上がると、本人の画面の真ん中に「共鳴Ⅱ」、光の粒と音。着けている人のまわりに、Ⅱで光の粒、Ⅲで光の粒と
 *       まわりを回る光の欠片（{@code client.ClientResonance}）。結び打ちの剣「ふたつ名」はⅢで三つ目の名前（打った職人）が浮かぶ</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class UniqueResonance {
    /** 共鳴Ⅱ・Ⅲになる、一緒に使ったちがう仲間の数【補完】。 */
    public static final int STAGE_2 = 5;
    public static final int STAGE_3 = 10;
    /** 戦いの中で、一緒に使ったとみなす距離。 */
    public static final double NEAR = 24.0;
    /** 祭りの灯籠の、そばにいたとみなす距離。 */
    public static final double LANTERN_NEAR = 8.0;
    /** 見る間（tick）。 */
    public static final int PERIOD = 200;
    /** 品に写す、段階と人数。 */
    public static final String STAGE = "stage";
    public static final String TOGETHER = "together";

    private UniqueResonance() {
    }

    // ================================================================ 段階と強さ

    /** 品の共鳴の段階（1〜3。ユニーク装備でなければ1）。 */
    public static int stage(ItemStack stack) {
        CompoundTag mark = stack.getTagElement(UniqueService.TAG);
        return mark == null ? 1 : Math.max(1, Math.min(3, mark.getInt(STAGE)));
    }

    /** 品に写した、一緒に使ったちがう仲間の数。 */
    public static int together(ItemStack stack) {
        CompoundTag mark = stack.getTagElement(UniqueService.TAG);
        return mark == null ? 0 : mark.getInt(TOGETHER);
    }

    /** 人数から段階。 */
    public static int stageFor(int allies) {
        return allies >= STAGE_3 ? 3 : allies >= STAGE_2 ? 2 : 1;
    }

    /** 固有スキルの強さの倍率（Ⅰ 1.0・Ⅱ 1.1・Ⅲ 1.2）。 */
    public static double power(int stage) {
        return 1.0 + 0.1 * (Math.max(1, Math.min(3, stage)) - 1);
    }

    public static double power(ItemStack stack) {
        return power(stage(stack));
    }

    /** 共鳴の段階で強めた特殊効果（段階1ならそのまま）。 */
    public static SpecialEffect scale(SpecialEffect effect, int stage) {
        if (stage <= 1) {
            return effect;
        }
        double p = power(stage);
        double percent = effect.percent();
        double threshold = effect.threshold();
        switch (effect.type()) {
            // 間の長さ（秒）：短くなる
            case FAR_RETIE -> percent = percent / p;
            // 1日の回数：Ⅲで1回ふえる
            case HOME_RETURN -> percent = percent + (stage >= 3 ? 1 : 0);
            // 予兆の早さ（秒）：1秒まで
            case STAR_CHART -> percent = Math.min(1.0, percent * p);
            // 数値を持たない効果（percent は使わない）
            case ZERO_GUARD, RECORD_SIGHT, WARNING_EAR, SLOW_FALL -> {
            }
            // 上限のある割合（%）：100まで
            case HUSH_WARD, SEVER_WARD, REACH_WARD, QUICK_RETIE, KEY_CARRY, FALL_GUARD -> percent = Math.min(100.0, percent * p);
            // 輪の中の受けるダメージ（%）：99まで
            case BELL_ECHO -> percent = Math.min(99.0, percent * p);
            default -> percent = percent * p;
        }
        return new SpecialEffect(effect.type(), effect.chance(), percent, threshold, effect.source());
    }

    /** その品の特殊効果を、共鳴の段階で強めたもの。 */
    public static List<SpecialEffect> scaled(ItemStack stack, List<SpecialEffect> effects) {
        int stage = stage(stack);
        if (stage <= 1 || effects.isEmpty()) {
            return effects;
        }
        List<SpecialEffect> out = new ArrayList<>(effects.size());
        for (SpecialEffect e : effects) {
            out.add(scale(e, stage));
        }
        return out;
    }

    // ================================================================ 一緒に使った

    /**
     * その人の持つユニーク装備 {@code unique}（品のどれか）を、{@code allies} と一緒に使った。台帳の持ち主でなければ数えない。
     * 新しく数えた人数（0なら変わらない）。
     */
    public static int note(ServerPlayer holder, String unique, Collection<UUID> allies) {
        MinecraftServer server = holder.server;
        UniqueService.Ledger ledger = UniqueService.Ledger.get(server);
        if (!holder.getUUID().equals(ledger.holder(unique))) {
            return 0;
        }
        CompoundTag record = ledger.record(unique);
        if (record == null) {
            return 0;
        }
        Set<String> known = new LinkedHashSet<>();
        for (Tag t : record.getList("allies", Tag.TAG_STRING)) {
            known.add(t.getAsString());
        }
        int before = known.size();
        for (UUID id : allies) {
            if (id != null && !id.equals(holder.getUUID())) {
                known.add(id.toString());
            }
        }
        int added = known.size() - before;
        if (added <= 0) {
            return 0;
        }
        ListTag list = new ListTag();
        for (String s : known) {
            list.add(StringTag.valueOf(s));
        }
        record.put("allies", list);
        int oldStage = Math.max(1, record.getInt(STAGE));
        int newStage = Math.max(oldStage, stageFor(known.size()));
        record.putInt(STAGE, newStage);
        ledger.put(unique, record);
        mirror(holder, unique, newStage, known.size());
        if (newStage > oldStage) {
            onStageUp(holder, unique, newStage, known.size());
        }
        return added;
    }

    /** {@link #note(ServerPlayer, String, Collection)}（プレイヤーで）。 */
    public static int noteWith(ServerPlayer holder, String unique, Collection<? extends ServerPlayer> allies) {
        List<UUID> ids = new ArrayList<>();
        for (ServerPlayer p : allies) {
            ids.add(p.getUUID());
        }
        return note(holder, unique, ids);
    }

    /** 品の id のユニーク（品がユニーク装備でなければ null）。 */
    @Nullable
    public static String uniqueOf(ItemStack stack) {
        CompoundTag mark = stack.getTagElement(UniqueService.TAG);
        return mark == null || mark.getString("id").isEmpty() ? null : mark.getString("id");
    }

    /** その人の持ち物・装備・アクセサリーの枠にある、そのユニークの品に、段階と人数を写す。 */
    private static void mirror(ServerPlayer holder, String unique, int stage, int count) {
        for (ItemStack stack : carried(holder)) {
            if (unique.equals(uniqueOf(stack))) {
                CompoundTag mark = stack.getOrCreateTagElement(UniqueService.TAG);
                mark.putInt(STAGE, stage);
                mark.putInt(TOGETHER, count);
            }
        }
    }

    /** その人が持っている品すべて（持ち物・防具・左手・アクセサリーの枠）。 */
    public static List<ItemStack> carried(ServerPlayer player) {
        List<ItemStack> all = new ArrayList<>(player.getInventory().items);
        all.addAll(player.getInventory().armor);
        all.addAll(player.getInventory().offhand);
        all.addAll(AccessoryService.equipped(player));
        return all;
    }

    /** 着けている・持っている（働いている）ユニーク装備の名前（手・防具・アクセサリーの枠。祭りの灯籠などは手に持っているとき）。 */
    public static Set<String> active(ServerPlayer player) {
        Set<String> out = new LinkedHashSet<>();
        List<ItemStack> worn = new ArrayList<>(GearService.activeGear(player));
        worn.add(player.getMainHandItem());
        worn.add(player.getOffhandItem());
        worn.addAll(AccessoryService.equipped(player));
        for (ItemStack stack : worn) {
            String id = uniqueOf(stack);
            if (id != null) {
                out.add(id);
            }
        }
        return out;
    }

    private static void onStageUp(ServerPlayer holder, String unique, int stage, int count) {
        UniqueService.Entry entry = UniqueService.entry(unique);
        Component name = entry == null ? Component.literal(unique) : entry.name();
        String roman = stage >= 3 ? "Ⅲ" : "Ⅱ";
        ModNetwork.sendTo(holder, new StoryTextS2C(StoryTextS2C.Kind.TITLE, Component.translatable("message.amemaru.resonance.title", roman)
                .getString(), name.getString(), 90));
        holder.sendSystemMessage(Component.translatable("message.amemaru.resonance.up", name, roman, count).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (stage >= 3 && "futatsuna".equals(unique)) {
            String smith = futatsunaSmith(holder);
            if (smith != null) {
                holder.sendSystemMessage(Component.translatable("message.amemaru.resonance.futatsuna", smith).withStyle(ChatFormatting.WHITE));
            }
        }
        ServerLevel level = holder.serverLevel();
        level.sendParticles(ParticleTypes.END_ROD, holder.getX(), holder.getY() + 1.2, holder.getZ(), 50, 0.6, 0.9, 0.6, 0.06);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, holder.getX(), holder.getY() + 1.0, holder.getZ(), 24, 0.5, 0.6, 0.5, 0.2);
        level.playSound(null, holder.getX(), holder.getY(), holder.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 1.2F);
        level.playSound(null, holder.getX(), holder.getY(), holder.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        if (stage >= 3) {
            int day = ProgressionData.currentDay(holder.server);
            GuildState.get(holder.server).chronicle(day, System.currentTimeMillis(), "chronicle.amemaru.resonance_three",
                    List.of(holder.getGameProfile().getName(), name.getString()));
        }
        AmemaruMod.LOGGER.info("[amemaru] Unique {} of {} resonated to stage {} ({} allies)", unique, holder.getGameProfile().getName(), stage, count);
    }

    /** 結び打ちの剣「ふたつ名」の、打った職人の名前（品に刻まれたもの）。 */
    @Nullable
    private static String futatsunaSmith(ServerPlayer holder) {
        for (ItemStack stack : carried(holder)) {
            if ("futatsuna".equals(uniqueOf(stack))) {
                CompoundTag f = stack.getTag() == null ? null : stack.getTag().getCompound("Futatsuna");
                if (f != null && !f.getString("smith").isEmpty()) {
                    return f.getString("smith");
                }
            }
        }
        return null;
    }

    // ================================================================ 戦いの中・祭りの灯籠（10秒ごと）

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
    private static final Perf.Key PERF_TICK = Perf.key(UniqueResonance.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % PERIOD != 61) {
            return;
        }
        MinecraftServer server = event.getServer();
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            tick(player, players);
        }
    }

    /** ひとりぶん（自動テストからも。{@code among} は見る人）。数えた人数の合計。 */
    public static int tick(ServerPlayer player, List<ServerPlayer> among) {
        Set<String> uniques = active(player);
        if (uniques.isEmpty() || player.isSpectator() || DownHandler.isDown(player)) {
            return 0;
        }
        long now = player.level().getGameTime();
        int total = 0;
        if (inCombat(player, now)) {
            List<UUID> allies = new ArrayList<>();
            for (ServerPlayer other : among) {
                if (other != player && other.level() == player.level() && !other.isSpectator() && other.distanceTo(player) <= NEAR
                        && inCombat(other, now) && !jp.amemaru.lostconnection.social.DuelService.areOpponents(player, other)) {
                    allies.add(other.getUUID());
                }
            }
            if (!allies.isEmpty()) {
                for (String unique : uniques) {
                    total += note(player, unique, allies);
                }
            }
        }
        // 祭りの灯籠：街（地上）で、灯りのそばにいた人
        if (uniques.contains("festival_lantern") && player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD) {
            List<UUID> near = new ArrayList<>();
            for (ServerPlayer other : among) {
                if (other != player && other.level() == player.level() && !other.isSpectator() && other.distanceTo(player) <= LANTERN_NEAR) {
                    near.add(other.getUUID());
                }
            }
            total += note(player, "festival_lantern", near);
        }
        return total;
    }

    /** 戦いの中か（攻撃した・受けたときから、戦いの外とみなす秒がたっていない）。 */
    public static boolean inCombat(ServerPlayer player, long now) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        return data != null && now - data.getLastCombatTick() <= ServerConfig.OUT_OF_COMBAT_SECONDS.get() * 20L;
    }
}
