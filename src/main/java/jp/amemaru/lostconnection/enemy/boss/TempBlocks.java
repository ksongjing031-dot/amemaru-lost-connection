package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ボスの技で少しの間だけ置くブロック（11月25日：3階のボスの「青銅の堤」）。置いた所の前のブロックを覚え、{@link #restore} で戻す。
 * 空気と水の所にだけ置く（部屋の床・壁・仕掛けは変えない）。持ち主なしは保存しない（区画が閉じる前に、ボスが戻す。戻しそこねても、
 * 階を建て直せば元どおり）。
 *
 * <p>11月30日（見直し）：持ち主つき（{@link #TempBlocks(Entity)}。1階のボスの立石と光る裂け目）は、置いたブロックを塔の記録
 * （{@link Data}）にも覚える。区画が閉じた・サーバーが止まったなどで、持ち主が戻さずに消えても、{@link #sweep} が前のブロックに
 * 戻す（階を建て直さなくてよい）。持ち主なし（3階の青銅の堤）は今までどおり。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class TempBlocks {
    /** 塔の記録にブロックを覚えている、今いる持ち主（消えたら {@link #sweep} の前に外す）。 */
    private static final Map<UUID, Entity> LIVE = new HashMap<>();

    private record Placed(BlockPos pos, BlockState before) {
    }

    private final List<Placed> placed = new ArrayList<>();
    /** 持ち主（null なら、塔の記録に覚えない）。 */
    @Nullable
    private final Entity owner;

    public TempBlocks() {
        this(null);
    }

    /** 持ち主つき：置いたブロックを、塔の記録にも覚える（持ち主が戻さずに消えたら、{@link #sweep} が戻す）。 */
    public TempBlocks(@Nullable Entity owner) {
        this.owner = owner;
    }

    /** 置く（空気か水の所だけ）。置けたら true。 */
    public boolean place(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState before = level.getBlockState(pos);
        if (!before.isAir() && !before.is(net.minecraft.world.level.block.Blocks.WATER)) {
            return false;
        }
        placed.add(new Placed(pos.immutable(), before));
        level.setBlock(pos, state, 3);
        remember(level, pos, before, state);
        return true;
    }

    /**
     * 床のブロックを、少しの間だけ別のブロックにする（11月30日：1階のボスの「大地裂き」の光る裂け目）。空気・水・液体・
     * ブロックエンティティのあるブロック（仕掛け・封印・宝箱）は変えない。変えたら true。{@link #restore} で戻る。
     */
    public boolean replace(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState before = level.getBlockState(pos);
        if (before.isAir() || !before.getFluidState().isEmpty() || before.hasBlockEntity() || before == state) {
            return false;
        }
        placed.add(new Placed(pos.immutable(), before));
        level.setBlock(pos, state, 3);
        remember(level, pos, before, state);
        return true;
    }

    /** 置いた所（自動テスト）。 */
    public List<BlockPos> positions() {
        List<BlockPos> list = new ArrayList<>();
        for (Placed p : placed) {
            list.add(p.pos());
        }
        return list;
    }

    /**
     * 置いたブロックを、前のブロックに戻す（崩れる粒を出す）。区画が読みこまれていない所は、塔の記録に残す
     * （持ち主つきなら、あとで {@link #sweep} が戻す）。
     */
    public void restore(ServerLevel level) {
        for (int i = placed.size() - 1; i >= 0; i--) {
            Placed p = placed.get(i);
            if (level.isLoaded(p.pos())) {
                BlockState now = level.getBlockState(p.pos());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, now), p.pos().getX() + 0.5, p.pos().getY() + 0.5,
                        p.pos().getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.1);
                level.setBlock(p.pos(), p.before(), 3);
                forget(level, p.pos());
            }
        }
        placed.clear();
    }

    /** 自動テスト：戻さずに手放す（区画が閉じて、持ち主が戻さずに消えたときの再現）。 */
    public void abandonForTest() {
        placed.clear();
    }

    public boolean isEmpty() {
        return placed.isEmpty();
    }

    public int size() {
        return placed.size();
    }

    // ---------------------------------------------------------------- 塔の記録（11月30日・見直し）

    private boolean remembers(ServerLevel level) {
        return owner != null && level.dimension() == FloorDefs.TOWER;
    }

    private void remember(ServerLevel level, BlockPos pos, BlockState before, BlockState state) {
        if (remembers(level)) {
            LIVE.put(owner.getUUID(), owner);
            Data.get(level.getServer()).remember(pos, before, state, owner.getUUID());
        }
    }

    private void forget(ServerLevel level, BlockPos pos) {
        if (remembers(level)) {
            Data.get(level.getServer()).forget(pos);
        }
    }

    /**
     * 持ち主がもういない（区画が閉じた・サーバーが止まった）置きっぱなしのブロックを、前のブロックに戻す（塔の毎 tick から、
     * 5秒ごと）。区画が読みこまれている所だけ。そのあと別のブロックに変わっていたら（階を建て直したなど）、戻さずに忘れる。戻した数。
     */
    public static int sweep(ServerLevel level) {
        if (level.dimension() != FloorDefs.TOWER) {
            return 0;
        }
        // 消えた持ち主（倒れた・消した・区画が閉じた）を外す。区画の読みこみの具合に左右されないよう、持ち主そのものを見る
        LIVE.values().removeIf(Entity::isRemoved);
        Data data = Data.get(level.getServer());
        if (data.entries.isEmpty()) {
            return 0;
        }
        int restored = 0;
        Iterator<Map.Entry<BlockPos, Entry>> it = data.entries.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Entry> e = it.next();
            BlockPos pos = e.getKey();
            Entry entry = e.getValue();
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (LIVE.containsKey(entry.owner())) {
                continue;
            }
            if (level.getBlockState(pos) == entry.placed()) {
                level.setBlock(pos, entry.before(), 3);
                restored++;
            }
            it.remove();
            data.setDirty();
        }
        if (restored > 0) {
            AmemaruMod.LOGGER.info("[amemaru] Restored {} block(s) a boss left behind in the tower", restored);
        }
        return restored;
    }

    /** サーバーが止まったら、今いる持ち主を忘れる（次に開いたワールドでは、残ったブロックはすべて持ち主なし）。 */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LIVE.clear();
    }

    /** 塔の記録に覚えている数（自動テスト）。 */
    public static int remembered(MinecraftServer server) {
        return Data.get(server).entries.size();
    }

    private record Entry(BlockState before, BlockState placed, UUID owner) {
    }

    /** 塔のボスが少しの間だけ変えたブロック（{@code amemaru_boss_blocks.dat}。持ち主つきの {@link TempBlocks} だけ）。 */
    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_boss_blocks";
        private final Map<BlockPos, Entry> entries = new LinkedHashMap<>();

        static Data load(CompoundTag tag, MinecraftServer server) {
            Data data = new Data();
            var blocks = server.overworld().holderLookup(Registries.BLOCK);
            for (Tag t : tag.getList("blocks", Tag.TAG_COMPOUND)) {
                CompoundTag b = (CompoundTag) t;
                data.entries.put(NbtUtils.readBlockPos(b.getCompound("pos")), new Entry(NbtUtils.readBlockState(blocks, b.getCompound("before")),
                        NbtUtils.readBlockState(blocks, b.getCompound("placed")), b.getUUID("owner")));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            entries.forEach((pos, entry) -> {
                CompoundTag b = new CompoundTag();
                b.put("pos", NbtUtils.writeBlockPos(pos));
                b.put("before", NbtUtils.writeBlockState(entry.before()));
                b.put("placed", NbtUtils.writeBlockState(entry.placed()));
                b.putUUID("owner", entry.owner());
                list.add(b);
            });
            tag.put("blocks", list);
            return tag;
        }

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(t -> load(t, server), Data::new, NAME);
        }

        void remember(BlockPos pos, BlockState before, BlockState state, UUID owner) {
            // 前に戻しそこねた所に置き直すときは、いちばん前のブロック（本当の元の床）を残す
            entries.merge(pos.immutable(), new Entry(before, state, owner), (old, now) -> new Entry(old.before(), now.placed(), now.owner()));
            setDirty();
        }

        void forget(BlockPos pos) {
            if (entries.remove(pos) != null) {
                setDirty();
            }
        }
    }
}
