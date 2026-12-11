package jp.amemaru.lostconnection.equipment;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryData;
import jp.amemaru.lostconnection.accessory.AccessoryItem;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.connection.ConnectionActions;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.StatType;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.workshop.ProductionRules;
import jp.amemaru.lostconnection.workshop.WorkshopBlock;
import jp.amemaru.lostconnection.workshop.WorkshopService;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 12月7日（その19の3の6）：ユニーク装備の「世代の更新」（Phase 0-A 23章の共通のルール「章が進んだら、その章の工房で生産職のプレイヤーに
 * 『鍛え直し』を頼むと、性能がその章のレジェンダリー+5〜10%に追いつく。早い時期の品も腐らず、生産職との交流も生まれる」）【補完】。
 *
 * <ol>
 *   <li>頼む：ユニーク装備を手に持って、しゃがんで、その品の工房の生産職の人（武器＝武器職人・防具と盾＝防具職人・アクセサリー＝装飾師）を
 *       右クリックする。ふたりとも、その工房の作業台から {@link #WORKSHOP_NEAR} ブロックのうち。品の世代が今の章より前のときだけ</li>
 *   <li>受ける：生産職の人のチャットに［鍛え直す］［断る］（{@code /amemaru reforge accept|decline [人]}。{@link #REQUEST_TICKS} tick の
 *       あいだ）。手間賃（章×{@link #FEE_PER_CHAPTER} ノット）は、頼んだ人から生産職の人へ</li>
 *   <li>鍛え直す：武器と防具は、その章の同じ部位（職業の合う）のいちばん奥の階の工房の装備を、レジェンダリーにしたときの主なステータス
 *       （武器：攻撃か魔力・防具と盾：防御）に、+5〜10%（生産職の人の熟練度で上がる）を足した強さへ、すべてのステータスを同じ割合で
 *       上げる（下がることはない）。アクセサリーは、すべての行を今の章の世代の上限の割合のまま移し、+5〜10%。品の世代は今の章になる</li>
 *   <li>生産職の人には、熟練の経験と「ほかの人のための制作」のコネクション。台帳に「鍛え直し：第n章（〇〇の手で）」。頼んだ人には、
 *       その生産職の人と一緒に使ったとして共鳴を数える</li>
 * </ol>
 * <p>能力のない品（五十年竿・真眼の拡大鏡・祭りの灯籠・エミルの一打）は、鍛え直さない（共鳴だけで育つ）。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class UniqueReforge {
    /** 品の NBT（世代・ステータスの倍率・鍛え直した人・日・上乗せ）。 */
    public static final String TAG = "AmemaruReforge";
    /** 作業台から、ふたりともこのブロックのうち。 */
    public static final double WORKSHOP_NEAR = 8.0;
    /** 頼んでから受けるまで（tick）。 */
    public static final int REQUEST_TICKS = 1200;
    /** 手間賃（章ごと。ノット）【補完】。 */
    public static final long FEE_PER_CHAPTER = 5000L;
    /** 上乗せ（%）：熟練度1で5、いちばん上で10。 */
    public static final double BONUS_MIN = 5.0;
    public static final double BONUS_MAX = 10.0;
    /** 熟練の経験（鍛え直し1回）【補完】。 */
    public static final int MASTERY_EXP = 60;

    /** 結果。 */
    public enum Result { OK, NOT_UNIQUE, NO_ABILITY, UP_TO_DATE, WRONG_JOB, FAR, NO_KNOTS, NO_REQUEST, CHANGED }

    private record Request(UUID holder, ServerPlayer holderPlayer, UUID smith, String unique, long serial, long until) {
        /** 頼んだ人（つなぎ直していれば、今の人）。いなければ null。 */
        @Nullable
        ServerPlayer holderNow(ServerPlayer smith) {
            if (!holderPlayer.isRemoved()) {
                return holderPlayer;
            }
            return smith.server.getPlayerList().getPlayer(holder);
        }
    }

    /** 生産職の人ごとの、受けていない頼み。 */
    private static final Map<UUID, Request> PENDING = new HashMap<>();

    private UniqueReforge() {
    }

    // ================================================================ 品

    /** その品を鍛え直す工房（鍛え直せない品なら null）。 */
    @Nullable
    public static WorkshopType workshopFor(ItemStack stack) {
        if (UniqueResonance.uniqueOf(stack) == null) {
            return null;
        }
        EquipmentDef def = EquipmentDefs.server().get(stack);
        if (def != null) {
            return def.slot() == GearSlot.WEAPON ? WorkshopType.WEAPON : WorkshopType.ARMOR;
        }
        return stack.getItem() instanceof AccessoryItem ? WorkshopType.ACCESSORY : null;
    }

    /** 品の今の世代（鍛え直したら、その章）。 */
    public static int generation(ItemStack stack) {
        CompoundTag t = stack.getTagElement(TAG);
        if (t != null && t.getInt("gen") > 0) {
            return t.getInt("gen");
        }
        EquipmentDef def = EquipmentDefs.server().get(stack);
        if (def != null) {
            return def.generation();
        }
        return AccessoryData.generation(stack);
    }

    /** 熟練度からの上乗せ（%）。 */
    public static double bonusFor(int mastery) {
        int max = Math.max(2, ProductionRules.current().maxMastery());
        double t = Math.max(0.0, Math.min(1.0, (mastery - 1) / (double) (max - 1)));
        return BONUS_MIN + (BONUS_MAX - BONUS_MIN) * t;
    }

    /** 手間賃。 */
    public static long fee(int chapter) {
        return FEE_PER_CHAPTER * Math.max(1, chapter);
    }

    // ================================================================ 頼む・受ける

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer holder)
                || !(event.getTarget() instanceof ServerPlayer smith) || !holder.isShiftKeyDown()
                || UniqueResonance.uniqueOf(holder.getMainHandItem()) == null) {
            return;
        }
        Result r = request(holder, smith);
        if (r != Result.NOT_UNIQUE) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** 鍛え直しを頼む（手に持っているユニーク装備を、{@code smith} に）。 */
    public static Result request(ServerPlayer holder, ServerPlayer smith) {
        ItemStack stack = holder.getMainHandItem();
        String unique = UniqueResonance.uniqueOf(stack);
        if (unique == null) {
            return Result.NOT_UNIQUE;
        }
        int chapter = ProgressionData.currentChapter(holder.server);
        Result check = check(holder, smith, stack, chapter);
        if (check != Result.OK) {
            tell(holder, "message.amemaru.reforge.refused." + check.name().toLowerCase(Locale.ROOT), chapter, fee(chapter));
            return check;
        }
        CompoundTag mark = stack.getTagElement(UniqueService.TAG);
        long now = holder.level().getGameTime();
        PENDING.put(smith.getUUID(), new Request(holder.getUUID(), holder, smith.getUUID(), unique, mark.getLong("serial"), now + REQUEST_TICKS));
        Component name = stack.getHoverName();
        holder.sendSystemMessage(Component.translatable("message.amemaru.reforge.asked", smith.getDisplayName(), name, chapter, fee(chapter))
                .withStyle(ChatFormatting.AQUA));
        smith.sendSystemMessage(Component.translatable("message.amemaru.reforge.request", holder.getDisplayName(), name, chapter,
                fee(chapter), String.format(Locale.ROOT, "%.0f", bonusFor(mastery(smith, stack))))
                .withStyle(ChatFormatting.AQUA)
                .append(" ").append(button("message.amemaru.reforge.accept_button", "/amemaru reforge accept " + holder.getGameProfile().getName(),
                        ChatFormatting.GREEN))
                .append(" ").append(button("message.amemaru.reforge.decline_button",
                        "/amemaru reforge decline " + holder.getGameProfile().getName(), ChatFormatting.RED)));
        return Result.OK;
    }

    /** 受ける（生産職の人。{@code from} が null なら、いちばん新しい頼み）。 */
    public static Result accept(ServerPlayer smith, @Nullable UUID from) {
        Request req = PENDING.get(smith.getUUID());
        long now = smith.level().getGameTime();
        if (req == null || now > req.until() || (from != null && !from.equals(req.holder()))) {
            PENDING.remove(smith.getUUID());
            tell(smith, "message.amemaru.reforge.refused.no_request");
            return Result.NO_REQUEST;
        }
        PENDING.remove(smith.getUUID());
        ServerPlayer holder = req.holderNow(smith);
        if (holder == null) {
            tell(smith, "message.amemaru.reforge.refused.no_request");
            return Result.NO_REQUEST;
        }
        ItemStack stack = holder.getMainHandItem();
        CompoundTag mark = stack.getTagElement(UniqueService.TAG);
        if (!req.unique().equals(UniqueResonance.uniqueOf(stack)) || mark == null || mark.getLong("serial") != req.serial()) {
            tell(smith, "message.amemaru.reforge.refused.changed");
            tell(holder, "message.amemaru.reforge.refused.changed");
            return Result.CHANGED;
        }
        int chapter = ProgressionData.currentChapter(smith.server);
        Result check = check(holder, smith, stack, chapter);
        if (check != Result.OK) {
            tell(smith, "message.amemaru.reforge.refused." + check.name().toLowerCase(Locale.ROOT), chapter, fee(chapter));
            tell(holder, "message.amemaru.reforge.refused." + check.name().toLowerCase(Locale.ROOT), chapter, fee(chapter));
            return check;
        }
        PlayerData hd = PlayerDataCapability.get(holder).orElse(null);
        PlayerData sd = PlayerDataCapability.get(smith).orElse(null);
        if (hd == null || sd == null) {
            return Result.NO_REQUEST;
        }
        long fee = fee(chapter);
        hd.setKnots(hd.getKnots() - fee);
        sd.setKnots(sd.getKnots() + fee);
        double bonus = bonusFor(mastery(smith, stack));
        int day = ProgressionData.currentDay(smith.server);
        apply(stack, chapter, bonus, smith.getGameProfile().getName(), day);
        // 台帳の記録
        UniqueService.Ledger ledger = UniqueService.Ledger.get(smith.server);
        CompoundTag record = ledger.record(req.unique());
        if (record != null) {
            ListTag list = record.getList("reforged", Tag.TAG_COMPOUND);
            CompoundTag one = new CompoundTag();
            one.putString("smith", smith.getGameProfile().getName());
            one.putInt("day", day);
            one.putInt("gen", chapter);
            list.add(one);
            record.put("reforged", list);
            // 作り直したとき（管理者の復元）に、もう一度鍛え直せるように
            CompoundTag last = new CompoundTag();
            last.putInt("gen", chapter);
            last.putDouble("bonus", bonus);
            last.putString("smith", smith.getGameProfile().getName());
            last.putInt("day", day);
            record.put("reforge", last);
            ledger.put(req.unique(), record);
        }
        // 生産職の人：熟練の経験と、ほかの人のための制作
        WorkshopType type = workshopFor(stack);
        jp.amemaru.lostconnection.job.def.JobDef job = type == null ? null : WorkshopService.jobFor(type);
        if (job != null) {
            sd.getAdventure().setMasteryExp(job.id(), ProductionRules.current().addExp(sd.getAdventure().masteryExp(job.id()), MASTERY_EXP, chapter));
        }
        ConnectionService.award(smith, ConnectionActions.CRAFT_FOR_OTHER);
        // 頼んだ人：その生産職の人と、一緒に使った（共鳴）
        UniqueResonance.note(holder, req.unique(), List.of(smith.getUUID()));
        ServerLevel level = holder.serverLevel();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, holder.getX(), holder.getY() + 1.1, holder.getZ(), 24, 0.4, 0.4, 0.4, 0.2);
        level.sendParticles(ParticleTypes.END_ROD, holder.getX(), holder.getY() + 1.1, holder.getZ(), 20, 0.4, 0.6, 0.4, 0.04);
        level.playSound(null, holder.getX(), holder.getY(), holder.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
        level.playSound(null, holder.getX(), holder.getY(), holder.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.5F);
        Component name = stack.getHoverName();
        String pct = String.format(Locale.ROOT, "%.1f", bonus);
        holder.sendSystemMessage(Component.translatable("message.amemaru.reforge.done", name, chapter, smith.getDisplayName(), pct)
                .withStyle(ChatFormatting.GOLD));
        smith.sendSystemMessage(Component.translatable("message.amemaru.reforge.done_smith", holder.getDisplayName(), name, chapter, fee)
                .withStyle(ChatFormatting.GOLD));
        AmemaruMod.LOGGER.info("[amemaru] {} reforged {}'s {} to generation {} (+{}%)", smith.getGameProfile().getName(),
                holder.getGameProfile().getName(), req.unique(), chapter, pct);
        return Result.OK;
    }

    /** 断る。 */
    public static Result decline(ServerPlayer smith, @Nullable UUID from) {
        Request req = PENDING.get(smith.getUUID());
        if (req == null || (from != null && !from.equals(req.holder()))) {
            tell(smith, "message.amemaru.reforge.refused.no_request");
            return Result.NO_REQUEST;
        }
        PENDING.remove(smith.getUUID());
        ServerPlayer holder = req.holderNow(smith);
        if (holder != null) {
            holder.sendSystemMessage(Component.translatable("message.amemaru.reforge.declined", smith.getDisplayName()).withStyle(ChatFormatting.GRAY));
        }
        smith.sendSystemMessage(Component.translatable("message.amemaru.reforge.declined_smith").withStyle(ChatFormatting.GRAY));
        return Result.OK;
    }

    /** 頼める・受けられるか。 */
    public static Result check(ServerPlayer holder, ServerPlayer smith, ItemStack stack, int chapter) {
        WorkshopType type = workshopFor(stack);
        if (UniqueResonance.uniqueOf(stack) == null) {
            return Result.NOT_UNIQUE;
        }
        if (type == null) {
            return Result.NO_ABILITY;
        }
        if (generation(stack) >= chapter) {
            return Result.UP_TO_DATE;
        }
        if (mastery(smith, stack) <= 0 || smith == holder) {
            return Result.WRONG_JOB;
        }
        if (!nearWorkshop(holder, type) || !nearWorkshop(smith, type)) {
            return Result.FAR;
        }
        PlayerData hd = PlayerDataCapability.get(holder).orElse(null);
        if (hd == null || hd.getKnots() < fee(chapter)) {
            return Result.NO_KNOTS;
        }
        return Result.OK;
    }

    /** 生産職の人の、その品の工房の熟練度（その工房の職でなければ0）。 */
    public static int mastery(ServerPlayer smith, ItemStack stack) {
        WorkshopType type = workshopFor(stack);
        PlayerData data = PlayerDataCapability.get(smith).orElse(null);
        return type == null || data == null ? 0 : WorkshopService.mastery(smith, data, type);
    }

    /** その工房の作業台が、{@link #WORKSHOP_NEAR} ブロックのうちにあるか。 */
    public static boolean nearWorkshop(ServerPlayer player, WorkshopType type) {
        BlockPos center = player.blockPosition();
        int r = (int) Math.ceil(WORKSHOP_NEAR);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -3, -r), center.offset(r, 3, r))) {
            if (player.level().getBlockState(pos).getBlock() instanceof WorkshopBlock block && block.type() == type
                    && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= WORKSHOP_NEAR * WORKSHOP_NEAR) {
                return true;
            }
        }
        return false;
    }

    // ================================================================ 鍛え直す

    /**
     * 品を、その章の世代へ鍛え直す（{@code bonus}：上乗せの%）。武器と防具はステータスの倍率、アクセサリーはすべての行を移す。鍛え直したら
     * true（下げることはしない。もう追いついていれば、世代だけ新しくする）。
     */
    public static boolean apply(ItemStack stack, int chapter, double bonus, String smith, int day) {
        EquipmentDef def = EquipmentDefs.server().get(stack);
        CompoundTag t = new CompoundTag();
        CompoundTag old = stack.getTagElement(TAG);
        if (old != null) {
            t = old.copy();
        }
        t.putInt("gen", chapter);
        t.putString("smith", smith);
        t.putInt("day", day);
        t.putDouble("bonus", bonus);
        if (def != null) {
            GearRules rules = EquipmentDefs.server().rules();
            StatType main = mainStat(def);
            double now = GearData.value(stack, main, def, rules);
            double target = reference(def, chapter, rules) * (1.0 + bonus / 100.0);
            double factor = Math.max(1.0, old == null ? 1.0 : old.getDouble("factor"));
            if (main != null && now > 0 && target > now) {
                factor = factor * target / now;
            }
            t.putDouble("factor", factor);
            stack.getOrCreateTag().put(TAG, t);
            return true;
        }
        CompoundTag acc = stack.getTagElement(AccessoryData.TAG);
        if (acc == null || !acc.contains("main")) {
            return false;
        }
        int from = Math.max(1, acc.getInt("gen"));
        AccessoryRules rules = AccessoryRules.current();
        double k = 1.0 + bonus / 100.0;
        acc.put("main", move(acc.getCompound("main"), rules, true, from, chapter, k));
        ListTag subs = acc.getList("subs", Tag.TAG_COMPOUND);
        ListTag moved = new ListTag();
        for (int i = 0; i < subs.size(); i++) {
            moved.add(move(subs.getCompound(i), rules, false, from, chapter, k));
        }
        acc.put("subs", moved);
        acc.putInt("gen", chapter);
        stack.getOrCreateTag().put(TAG, t);
        return true;
    }

    /** アクセサリーの1行を、世代の上限の割合のまま移し、上乗せする。 */
    private static CompoundTag move(CompoundTag line, AccessoryRules rules, boolean main, int from, int to, double k) {
        StatType type = StatType.byId(line.getString("stat")).orElse(null);
        if (type == null) {
            return line;
        }
        double capFrom = main ? rules.mainCap(type, from) : rules.subCap(type, from);
        double capTo = main ? rules.mainCap(type, to) : rules.subCap(type, to);
        double scale = (capFrom > 0 ? capTo / capFrom : 1.0) * k;
        CompoundTag out = line.copy();
        out.putDouble("value", round(type, line.getDouble("value") * scale));
        out.putDouble("min", round(type, line.getDouble("min") * scale));
        out.putDouble("max", round(type, line.getDouble("max") * scale));
        return out;
    }

    private static double round(StatType type, double v) {
        return type.isPercent() ? Math.round(v * 10.0) / 10.0 : Math.round(v);
    }

    /** 主なステータス（武器：攻撃か魔力の大きいほう・防具と盾：防御、なければHP）。 */
    @Nullable
    public static StatType mainStat(EquipmentDef def) {
        if (def.slot() == GearSlot.WEAPON) {
            return def.stat(StatType.MAGIC) > def.stat(StatType.ATTACK) ? StatType.MAGIC : StatType.ATTACK;
        }
        return def.stat(StatType.DEFENSE) > 0 ? StatType.DEFENSE : StatType.HP;
    }

    /**
     * その章の、同じ部位（職業の合う）の工房の装備のうち、いちばん奥の階のもの（必要レベルがいちばん高い）を、レジェンダリーにしたときの
     * 主なステータス。見つからなければ0。
     */
    public static double reference(EquipmentDef unique, int chapter, GearRules rules) {
        StatType main = mainStat(unique);
        if (main == null) {
            return 0.0;
        }
        double best = 0.0;
        int level = -1;
        for (EquipmentDef d : EquipmentDefs.server().equipment().values()) {
            if (d.generation() != chapter || d.slot() != unique.slot() || d.rare() || d.rarity() == Rarity.UNIQUE || d.stat(main) <= 0) {
                continue;
            }
            boolean jobs = unique.jobs().isEmpty() || d.jobs().isEmpty() || d.jobs().stream().anyMatch(unique.jobs()::contains);
            if (!jobs) {
                continue;
            }
            if (d.requiredLevel() > level || d.requiredLevel() == level && d.stat(main) > best) {
                level = d.requiredLevel();
                best = d.stat(main);
            }
        }
        return best * rules.rarityMultiplier(Rarity.LEGENDARY);
    }

    // ================================================================ 文

    private static Component button(String key, String command, ChatFormatting color) {
        return Component.literal("[").append(Component.translatable(key)).append("]").withStyle(Style.EMPTY.withColor(color)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.RED), true);
    }

    /** 自動テスト：頼みを消す。 */
    public static void clear() {
        PENDING.clear();
    }
}
