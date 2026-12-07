package jp.amemaru.lostconnection.tower.finale;

import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.connection.ConnectionActions;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.item.AntidoteItem;
import jp.amemaru.lostconnection.item.ConsumableItem;
import jp.amemaru.lostconnection.item.RepairKitItem;
import jp.amemaru.lostconnection.raid.RaidDef;
import jp.amemaru.lostconnection.raid.RaidDefs;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.town.DishItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 最終決戦の支援隊の補給（12月7日。Phase 0-A 17章の支援隊「料理や回復薬を作って『補給結晶』で前線の補給箱へ送る」）【補完】。
 *
 * <ul>
 *   <li>補給結晶（コネリアの中央広場の、ギルドの補給所のとなり。{@code events/finale_defense.json} の {@code finale.supply_crystal}）：
 *       料理・回復薬・魔力の水・薬・修理の道具を持って右クリックすると、持っている数をそのまま前線へ送る（前線の補給の合計
 *       {@link #SUPPLY_MAX} まで）。送った人にCP（襲撃の支え）。本隊の画面に「補給が届いた」</li>
 *   <li>前線の補給箱（20階のコアの間に4つ・四つの環の足場に1つずつ。階の定義の {@code finale.supply_boxes}）：右クリックで、届いた品を
 *       ひとつずつ受け取る（同じ人は {@link #TAKE_COOLDOWN_TICKS} tick に1つ）</li>
 *   <li>どちらも最終決戦の段階1（四つの環）が始まるときに置き、決戦をやめると片づける。前線の補給（届いた品）は決戦の記録に残る</li>
 * </ul>
 */
public final class FinaleSupport {
    /** 前線の補給の合計の上限（品の数）。 */
    public static final int SUPPLY_MAX = 512;
    /** 前線の補給箱から受け取れる間（tick。10秒）。 */
    public static final int TAKE_COOLDOWN_TICKS = 200;
    private static final Map<UUID, Long> TAKEN = new HashMap<>();

    private FinaleSupport() {
    }

    /** 補給結晶の所（世界の位置。置いたなら置いた所。街が建っていなければ null）。 */
    @Nullable
    public static BlockPos crystalPos(MinecraftServer server) {
        BlockPos placed = FinaleData.get(server).supplyCrystalAt;
        return placed != null ? placed : configuredCrystal(server);
    }

    /** 補給結晶の、決まりの所（{@code finale.supply_crystal}。街が建っていなければ null）。 */
    @Nullable
    private static BlockPos configuredCrystal(MinecraftServer server) {
        RaidDef raid = RaidDefs.finale();
        if (raid == null || raid.finale() == null) {
            return null;
        }
        return CityCommands.builtOrigin(server.overworld()).map(o -> o.offset(raid.finale().supplyCrystal())).orElse(null);
    }

    /** 補給結晶を置ける所：決まりの所か、ふさがっていれば、まわり3マスのうちの、足もとが固くて上があいている所。 */
    @Nullable
    private static BlockPos freeSpot(ServerLevel level, BlockPos at) {
        if (free(level, at)) {
            return at;
        }
        for (int r = 1; r <= 3; r++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == r && free(level, at.offset(dx, dy, dz))) {
                            return at.offset(dx, dy, dz);
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        net.minecraft.world.level.block.state.BlockState here = level.getBlockState(p);
        return (here.isAir() || here.is(ModBlocks.SUPPLY_CRYSTAL.get())) && level.getBlockState(p.above()).isAir()
                && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP);
    }

    /** 前線の補給箱の所（世界の位置）。 */
    public static List<BlockPos> boxPositions() {
        FloorDef def = FinaleService.floorDef();
        FloorFeatures.Finale f = FinaleService.def();
        List<BlockPos> out = new ArrayList<>();
        if (def == null || f == null) {
            return out;
        }
        for (BlockPos local : f.supplyBoxes()) {
            out.add(def.world(local));
        }
        return out;
    }

    /** 補給結晶と、前線の補給箱を置く（街のブロックは壊さない。補給結晶の決まりの所がふさがっていれば、そのそばへ）。 */
    public static void place(MinecraftServer server) {
        BlockPos c = configuredCrystal(server);
        if (c != null) {
            ServerLevel overworld = server.overworld();
            BlockPos spot = freeSpot(overworld, c);
            if (spot != null) {
                overworld.setBlock(spot, ModBlocks.SUPPLY_CRYSTAL.get().defaultBlockState(), 3);
                FinaleData data = FinaleData.get(server);
                data.supplyCrystalAt = spot;
                data.setDirty();
            } else {
                jp.amemaru.lostconnection.AmemaruMod.LOGGER.warn("[amemaru] Finale: no room for the supply crystal near {}", c);
            }
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            for (BlockPos b : boxPositions()) {
                tower.setBlock(b, ModBlocks.FRONT_SUPPLY_BOX.get().defaultBlockState(), 3);
            }
        }
    }

    /** 補給結晶と、前線の補給箱を片づける。 */
    public static void remove(MinecraftServer server) {
        BlockPos c = crystalPos(server);
        if (c != null && server.overworld().getBlockState(c).is(ModBlocks.SUPPLY_CRYSTAL.get())) {
            server.overworld().setBlock(c, Blocks.AIR.defaultBlockState(), 3);
        }
        FinaleData data = FinaleData.get(server);
        if (data.supplyCrystalAt != null) {
            data.supplyCrystalAt = null;
            data.setDirty();
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            for (BlockPos b : boxPositions()) {
                if (tower.getBlockState(b).is(ModBlocks.FRONT_SUPPLY_BOX.get())) {
                    tower.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        TAKEN.clear();
    }

    /** 前線へ送れる品か（料理・食べ物・回復薬と魔力の水・薬・修理の道具）。 */
    public static boolean isSupply(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof ConsumableItem || stack.getItem() instanceof AntidoteItem || stack.getItem() instanceof DishItem
                || stack.getItem() instanceof RepairKitItem || stack.isEdible();
    }

    /** 補給を受け付けている（決戦の段階1から、結びの前まで）か。 */
    public static boolean open(MinecraftServer server) {
        FinaleService.Stage s = FinaleService.stage(server);
        return s == FinaleService.Stage.RINGS || s == FinaleService.Stage.INVASION || s == FinaleService.Stage.QUESTION
                || s == FinaleService.Stage.SEVERANCE;
    }

    /** 補給結晶に入れる（手に持った品を、入る数だけ）。入れた数（入れられなければ 0）。 */
    public static int deposit(ServerPlayer player, ItemStack stack) {
        MinecraftServer server = player.server;
        FinaleData data = FinaleData.get(server);
        if (!open(server)) {
            player.displayClientMessage(Component.translatable("finale.amemaru.supply.closed").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        if (stack.isEmpty()) {
            player.displayClientMessage(Component.translatable("finale.amemaru.supply.info", data.supplyCount(), SUPPLY_MAX)
                    .withStyle(ChatFormatting.AQUA), true);
            return 0;
        }
        if (!isSupply(stack)) {
            player.displayClientMessage(Component.translatable("finale.amemaru.supply.not_supply").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        int room = SUPPLY_MAX - data.supplyCount();
        int count = Math.min(room, stack.getCount());
        if (count <= 0) {
            player.displayClientMessage(Component.translatable("finale.amemaru.supply.full", SUPPLY_MAX).withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        ItemStack sent = stack.copyWithCount(count);
        stack.shrink(count);
        merge(data.supply, sent);
        data.supplied.merge(player.getUUID(), count, Integer::sum);
        data.setDirty();
        ConnectionService.award(player, ConnectionActions.RAID_SUPPORT);
        Component what = sent.getHoverName();
        player.displayClientMessage(Component.translatable("finale.amemaru.supply.sent", what, count, data.supplyCount())
                .withStyle(ChatFormatting.AQUA), true);
        ServerLevel level = player.serverLevel();
        BlockPos c = crystalPos(server);
        if (c != null) {
            level.sendParticles(ParticleTypes.END_ROD, c.getX() + 0.5, c.getY() + 1.5, c.getZ() + 0.5, 30, 0.2, 3.0, 0.2, 0.15);
            level.playSound(null, c, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.2F, 1.4F);
        }
        // 前線（20階）の人に、届いたことを知らせる
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            Component arrived = Component.translatable("finale.amemaru.supply.arrived", player.getGameProfile().getName(), what, count)
                    .withStyle(ChatFormatting.AQUA);
            for (ServerPlayer p : tower.players()) {
                p.displayClientMessage(arrived, true);
            }
            for (BlockPos b : boxPositions()) {
                tower.sendParticles(ParticleTypes.END_ROD, b.getX() + 0.5, b.getY() + 1.2, b.getZ() + 0.5, 6, 0.2, 0.4, 0.2, 0.05);
            }
        }
        FinaleService.syncAll(server);
        return count;
    }

    /** 前線の補給箱から、ひとつ受け取る。受け取った品（受け取れなければ空）。 */
    public static ItemStack take(ServerPlayer player) {
        MinecraftServer server = player.server;
        FinaleData data = FinaleData.get(server);
        if (!open(server)) {
            player.displayClientMessage(Component.translatable("finale.amemaru.supply.closed").withStyle(ChatFormatting.GRAY), true);
            return ItemStack.EMPTY;
        }
        long now = server.overworld().getGameTime();
        Long last = TAKEN.get(player.getUUID());
        if (last != null && now - last < TAKE_COOLDOWN_TICKS) {
            player.displayClientMessage(Component.translatable("finale.amemaru.supply.wait",
                    (int) Math.ceil((TAKE_COOLDOWN_TICKS - (now - last)) / 20.0)).withStyle(ChatFormatting.GRAY), true);
            return ItemStack.EMPTY;
        }
        if (data.supply.isEmpty()) {
            player.displayClientMessage(Component.translatable("finale.amemaru.supply.empty").withStyle(ChatFormatting.GRAY), true);
            return ItemStack.EMPTY;
        }
        ItemStack first = data.supply.get(0);
        ItemStack one = first.copyWithCount(1);
        first.shrink(1);
        if (first.isEmpty()) {
            data.supply.remove(0);
        }
        data.setDirty();
        TAKEN.put(player.getUUID(), now);
        if (!player.getInventory().add(one.copy())) {
            player.drop(one.copy(), false);
        }
        player.displayClientMessage(Component.translatable("finale.amemaru.supply.took", one.getHoverName(), data.supplyCount())
                .withStyle(ChatFormatting.AQUA), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        FinaleService.syncAll(server);
        return one;
    }

    /** 自動テスト：受け取りの間を戻す。 */
    public static void resetCooldowns() {
        TAKEN.clear();
    }

    private static void merge(List<ItemStack> list, ItemStack add) {
        for (ItemStack s : list) {
            if (ItemStack.isSameItemSameTags(s, add) && s.getCount() < s.getMaxStackSize()) {
                int move = Math.min(add.getCount(), s.getMaxStackSize() - s.getCount());
                s.grow(move);
                add.shrink(move);
                if (add.isEmpty()) {
                    return;
                }
            }
        }
        while (!add.isEmpty()) {
            int move = Math.min(add.getCount(), add.getMaxStackSize());
            list.add(add.copyWithCount(move));
            add.shrink(move);
        }
    }
}
