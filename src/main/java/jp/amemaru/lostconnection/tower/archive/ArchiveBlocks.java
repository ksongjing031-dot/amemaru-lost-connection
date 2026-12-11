package jp.amemaru.lostconnection.tower.archive;

import jp.amemaru.lostconnection.tower.FloorThingBlockEntity;
import jp.amemaru.lostconnection.tower.forest.ForestBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * 13階「崩壊した研究都市」のブロック（12月1日。Phase 0-A 9章の13階「記録の再構成」）【補完】。どれも壊せない。
 *
 * <ul>
 *   <li>{@link Fragment}：記録の欠片（浮かぶ光の板）。右クリックで拾う（{@link ArchiveService#collect}）。拾われると光が消える
 *       （{@link #LIT}）。どの記録の、何番目の欠片かは {@link FloorThingBlockEntity} の組と番号</li>
 *   <li>{@link Terminal}：中央広場の再構成台。右クリックで、欠片がそろった記録を再構成する（{@link ArchiveService#useTerminal}）</li>
 * </ul>
 */
public final class ArchiveBlocks {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private ArchiveBlocks() {
    }

    /** 記録の欠片（右クリックで拾う）。 */
    public static class Fragment extends ForestBlocks.Thing {
        public Fragment(Properties properties) {
            super(properties, Block.box(3, 2, 3, 13, 14, 13));
            registerDefaultState(stateDefinition.any().setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            ArchiveService.collect(player, thing.floor(), thing.group(), thing.index());
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT) && random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 0.4
                        + random.nextDouble() * 0.6, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.02, 0.0);
            }
        }
    }

    /** 再構成台（右クリックで、欠片がそろった記録を再構成する）。 */
    public static class Terminal extends ForestBlocks.Thing {
        public Terminal(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 14, 15));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            ArchiveService.useTerminal(player, thing.floor());
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.8, pos.getY() + 1.1,
                        pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.8, 0.0, 0.3, 0.0);
            }
        }
    }
}
