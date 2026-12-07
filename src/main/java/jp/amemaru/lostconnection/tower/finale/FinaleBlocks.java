package jp.amemaru.lostconnection.tower.finale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 最終決戦の支援隊の補給のブロック（12月7日。{@link FinaleSupport}）。どちらも決戦の間だけ置き、壊せない。
 */
public final class FinaleBlocks {
    private FinaleBlocks() {
    }

    /** 補給結晶（コネリアの中央広場）：料理や回復薬を持って右クリックすると、前線へ送る。何も持たずに右クリックすると、届いた数。 */
    public static class SupplyCrystal extends Block {
        private static final VoxelShape SHAPE = Shapes.or(
                Block.box(2.0, 0.0, 2.0, 14.0, 4.0, 14.0),
                Block.box(5.0, 4.0, 5.0, 11.0, 15.0, 11.0));

        public SupplyCrystal(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @SuppressWarnings("deprecation")
        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                FinaleSupport.deposit(serverPlayer, serverPlayer.getMainHandItem());
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /** 前線の補給箱（20階のコアの間と四つの環の足場）：右クリックで、届いた品をひとつ受け取る。 */
    public static class FrontSupplyBox extends Block {
        private static final VoxelShape SHAPE = Shapes.or(
                Block.box(1.0, 0.0, 1.0, 15.0, 10.0, 15.0),
                Block.box(5.5, 10.0, 5.5, 10.5, 14.0, 10.5));

        public FrontSupplyBox(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @SuppressWarnings("deprecation")
        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                FinaleSupport.take(serverPlayer);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }
}
