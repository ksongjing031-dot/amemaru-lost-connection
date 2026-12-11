package jp.amemaru.lostconnection.tower.sanctum;

import jp.amemaru.lostconnection.tower.FloorThingBlockEntity;
import jp.amemaru.lostconnection.tower.forest.ForestBlocks;
import jp.amemaru.lostconnection.tower.garden.GardenBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * 18階「神域の神殿」のブロック（12月7日。Phase 0-A 9章の18階）【補完】。どれも壊せない。
 *
 * <ul>
 *   <li>{@link OathSlot}：誓いの碑の、欠片をはめる所（{@link #FILLED}：はまっているか。{@link #FACING}：面の向き）。右クリックで
 *       {@link SanctumService#useSlot}（持っている欠片をはめる・はまっている欠片と、はめた人を見る）</li>
 *   <li>{@link OathShrine}：欠片の祠（{@link #LIT}：その日、まだ碑にはまっていない欠片か）。右クリックで
 *       {@link SanctumService#takeFragment}（欠片を受け取る）</li>
 *   <li>{@link GravityGlyph}：天秤の紋（{@link #CEILING}：天井の紋か。床の紋は床に、天井の紋は天井に貼りつく薄い板）。
 *       上でしゃがむと、重さの向きが変わる（{@link SanctumService}）</li>
 *   <li>{@link BalancePlate}：天秤の皿（{@link #CEILING}・{@link #LIT}：だれかが乗っている）</li>
 *   <li>{@link SanctumDoor}：至聖所の扉・天秤の扉（白と金の扉の板。開くと消える）</li>
 *   <li>{@link Record}：古い記録の台（誓いの間の「創設者たちの誓い」・書庫の「最終断絶の計画書」）。17階の記録の台と同じ働き</li>
 * </ul>
 */
public final class SanctumBlocks {
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final BooleanProperty CEILING = BooleanProperty.create("ceiling");
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.42F), 0.9F);
    private static final DustParticleOptions PALE = new DustParticleOptions(new Vector3f(0.86F, 0.92F, 1.0F), 0.8F);

    private SanctumBlocks() {
    }

    /** 誓いの碑の、欠片をはめる所（碑の面に貼りつく、金のふちの板）。 */
    public static class OathSlot extends ForestBlocks.Thing {
        private static final VoxelShape NORTH = Block.box(1, 1, 13, 15, 15, 16);
        private static final VoxelShape SOUTH = Block.box(1, 1, 0, 15, 15, 3);
        private static final VoxelShape WEST = Block.box(13, 1, 1, 16, 15, 15);
        private static final VoxelShape EAST = Block.box(0, 1, 1, 3, 15, 15);

        public OathSlot(Properties properties) {
            super(properties, SOUTH);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(FILLED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, FILLED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(FACING)) {
                case NORTH -> NORTH;
                case WEST -> WEST;
                case EAST -> EAST;
                default -> SOUTH;
            };
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            SanctumService.useSlot(player, pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(FILLED) && random.nextInt(4) == 0) {
                Direction d = state.getValue(FACING);
                level.addParticle(GOLD, pos.getX() + 0.5 + d.getStepX() * 0.1 + (random.nextDouble() - 0.5) * 0.7,
                        pos.getY() + 0.2 + random.nextDouble() * 0.6, pos.getZ() + 0.5 + d.getStepZ() * 0.1 + (random.nextDouble() - 0.5) * 0.7,
                        0.0, 0.01, 0.0);
            }
        }
    }

    /** 欠片の祠（白い台の上に、光る欠片）。 */
    public static class OathShrine extends ForestBlocks.Thing {
        public OathShrine(Properties properties) {
            super(properties, Block.box(2, 0, 2, 14, 14, 14));
            registerDefaultState(stateDefinition.any().setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            SanctumService.takeFragment(player, pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT) && random.nextInt(3) == 0) {
                level.addParticle(GOLD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.0 + random.nextDouble() * 0.4,
                        pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.02, 0.0);
            }
        }
    }

    /** 天秤の紋（床か天井に貼りつく薄い板。踏める・頭をつけられる）。 */
    public static class GravityGlyph extends Block {
        private static final VoxelShape FLOOR = Block.box(0, 0, 0, 16, 1, 16);
        private static final VoxelShape TOP = Block.box(0, 15, 0, 16, 16, 16);

        public GravityGlyph(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(CEILING, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CEILING);
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(CEILING) ? TOP : FLOOR;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(5) != 0) {
                return;
            }
            boolean top = state.getValue(CEILING);
            level.addParticle(PALE, pos.getX() + random.nextDouble(), pos.getY() + (top ? 0.85 : 0.15), pos.getZ() + random.nextDouble(),
                    0.0, top ? -0.03 : 0.03, 0.0);
        }
    }

    /** 天秤の皿（床か天井の、金の皿。だれかが乗ると光る）。 */
    public static class BalancePlate extends Block {
        private static final VoxelShape FLOOR = Block.box(1, 0, 1, 15, 2, 15);
        private static final VoxelShape TOP = Block.box(1, 14, 1, 15, 16, 15);

        public BalancePlate(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(CEILING, false).setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CEILING, LIT);
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(CEILING) ? TOP : FLOOR;
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            // 乗っても段にならない（皿の上で、重さの向きを変えやすいように）
            return Shapes.empty();
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT) && random.nextInt(2) == 0) {
                boolean top = state.getValue(CEILING);
                level.addParticle(GOLD, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + (top ? 0.8 : 0.2),
                        pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, top ? -0.02 : 0.02, 0.0);
            }
        }
    }

    /** 至聖所の扉・天秤の扉（ふつうのブロック。開くと消える）。 */
    public static class SanctumDoor extends Block {
        public SanctumDoor(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(40) == 0) {
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                        pos.getZ() + random.nextDouble(), 0.0, 0.01, 0.0);
            }
        }
    }

    /** 古い記録の台（神殿の白い書見台。17階の記録の台と同じ働き）。 */
    public static class Record extends GardenBlocks.RecordStand {
        public Record(Properties properties) {
            super(properties);
        }
    }
}
