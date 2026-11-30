package jp.amemaru.lostconnection.tower.mine;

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
 * 11階「灼熱の坑道」のブロック（11月30日。Phase 0-A 9章の11階）【補完】。どれも壊せない。
 * <ul>
 *   <li>{@link TrackLever}：分かれ道の切り替えの台（黒い石の台に、真鍮の歯車と鉄の大きなレバー）。右クリックで、分かれ道が決まった秒
 *       だけ切り替わる（{@link TrackService}）。切り替わっている間は {@code SWITCHED}（レバーが向こうへ倒れ、赤い灯がともる）</li>
 * </ul>
 */
public final class MineBlocks {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty SWITCHED = BooleanProperty.create("switched");

    private MineBlocks() {
    }

    /** 分かれ道の切り替えの台。 */
    public static class TrackLever extends ForestBlocks.Thing {
        public TrackLever(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 14, 15));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(SWITCHED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, SWITCHED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            TrackService.pull(player, thing.floor(), thing.group(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(SWITCHED) && random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0.0, 0.01, 0.0);
            }
        }
    }
}
