package jp.amemaru.lostconnection.tower.garden;

import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.FloorThingBlockEntity;
import jp.amemaru.lostconnection.tower.forest.ForestBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * 17階「記憶の庭園」のブロック（12月6日。Phase 0-A 9章の17階）【補完】。どれも壊せない。
 *
 * <ul>
 *   <li>{@link MemoryFlower}：記憶の花（{@link #LOOK}：0 古代の人々の記憶・1 つぼみ〈思い出の花壇。まだ記録のない階〉・2 プレイヤーの
 *       記憶〈金の花〉・3 白くなった花〈白い花の野。触れると「忘却」〉・4 何も咲いていない土）。右クリックで
 *       {@link GardenService#useFlower}。通り抜けられる</li>
 *   <li>{@link BudDoor}：つぼみの門の扉（花の咲いた生け垣の扉。門が開くと消える）</li>
 *   <li>{@link Basin}：門の水盤（{@link #OPEN}：門が開いたか。右クリックで、手を重ねる手引き）</li>
 *   <li>{@link Bloom}：助け合いで咲いた花（{@link GardenService} が門のそばに置いて、朝に消す。{@link #COLOR} で色）</li>
 *   <li>{@link RecordStand}：古い記録の台（東屋の「NULLの観察記録」・道具小屋の「庭師のメモ」）。右クリックで古代記録</li>
 *   <li>{@link GuardFlower}：守りの花（ボスの円庭の6本。{@link #CUT}：刈られたか。ボスのハナモリが「剪定」する）</li>
 * </ul>
 */
public final class GardenBlocks {
    public static final IntegerProperty LOOK = IntegerProperty.create("look", 0, 4);
    public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 3);
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty CUT = BooleanProperty.create("cut");
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final int LOOK_ANCIENT = 0;
    public static final int LOOK_BUD = 1;
    public static final int LOOK_PLAYER = 2;
    public static final int LOOK_WHITE = 3;
    public static final int LOOK_EMPTY = 4;

    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.86F, 0.5F), 0.8F);
    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.84F), 0.8F);

    private GardenBlocks() {
    }

    /** 記憶の花。 */
    public static class MemoryFlower extends ForestBlocks.Thing {
        public MemoryFlower(Properties properties) {
            super(properties, Block.box(4, 0, 4, 12, 12, 12));
            registerDefaultState(stateDefinition.any().setValue(LOOK, LOOK_ANCIENT).setValue(COLOR, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LOOK, COLOR);
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            GardenService.useFlower(player, pos);
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            int look = state.getValue(LOOK);
            if (look == LOOK_EMPTY || random.nextInt(look == LOOK_PLAYER ? 3 : 6) != 0) {
                return;
            }
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double y = pos.getY() + 0.5 + random.nextDouble() * 0.4;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            switch (look) {
                case LOOK_WHITE -> level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0.0, 0.01, 0.0);
                case LOOK_PLAYER -> level.addParticle(GOLD, x, y + 0.2, z, 0.0, 0.02, 0.0);
                case LOOK_BUD -> level.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, x, y, z, 0.0, 0.0, 0.0);
                default -> level.addParticle(PINK, x, y, z, 0.0, 0.01, 0.0);
            }
        }
    }

    /** つぼみの門の扉（ふつうのブロック）。 */
    public static class BudDoor extends Block {
        public BudDoor(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(30) == 0) {
                level.addParticle(ParticleTypes.CHERRY_LEAVES, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                        pos.getZ() + random.nextDouble(), 0.0, -0.02, 0.0);
            }
        }
    }

    /** 門の水盤。 */
    public static class Basin extends ForestBlocks.Thing {
        public Basin(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 10, 15));
            registerDefaultState(stateDefinition.any().setValue(OPEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(OPEN);
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            FloorDef def = FloorDefs.byNumber(thing.floor());
            FloorFeatures.Garden garden = def == null ? null : def.features().garden();
            FloorFeatures.BudGate gate = garden == null ? null : garden.gate(thing.group());
            if (gate == null) {
                return;
            }
            boolean alone = GardenService.onFloor(player.server, def).size() <= 1;
            String key = GardenService.openToday(player.server, def, gate.id()) ? "message.amemaru.garden.basin_open"
                    : alone ? "message.amemaru.garden.basin_solo" : "message.amemaru.garden.basin";
            player.displayClientMessage(Component.translatable(key, gate.name(), garden.basinSeconds()).withStyle(ChatFormatting.AQUA), true);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(state.getValue(OPEN) ? 2 : 5) == 0) {
                level.addParticle(state.getValue(OPEN) ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.DRIPPING_WATER,
                        pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.7, pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                        0.0, 0.0, 0.0);
            }
        }
    }

    /** 助け合いで咲いた花（ふつうのブロック。通り抜けられる）。 */
    public static class Bloom extends Block {
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 13, 13);

        public Bloom(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(COLOR, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(COLOR);
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(8) == 0) {
                level.addParticle(PINK, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0.0, 0.02, 0.0);
            }
        }
    }

    /** 古い記録の台。 */
    public static class RecordStand extends ForestBlocks.Thing {
        public RecordStand(Properties properties) {
            super(properties, Block.box(2, 0, 2, 14, 14, 14));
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
            jp.amemaru.lostconnection.tower.temple.TempleService.takeRelic(player, thing.floor(), thing.group(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(5) == 0) {
                level.addParticle(ParticleTypes.ENCHANT, pos.getX() + random.nextDouble(), pos.getY() + 1.3, pos.getZ() + random.nextDouble(),
                        0.0, -0.2, 0.0);
            }
        }
    }

    /** 守りの花（ふつうのブロック。通り抜けられる。刈られると、切り株）。 */
    public static class GuardFlower extends Block {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);
        private static final VoxelShape CUT_SHAPE = Block.box(4, 0, 4, 12, 4, 12);

        public GuardFlower(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(CUT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CUT);
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(CUT) ? CUT_SHAPE : SHAPE;
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(CUT)) {
                if (random.nextInt(4) == 0) {
                    level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + random.nextDouble(), pos.getY() + 0.4, pos.getZ() + random.nextDouble(),
                            0.0, 0.02, 0.0);
                }
                return;
            }
            if (random.nextInt(3) == 0) {
                level.addParticle(GOLD, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.8 + random.nextDouble() * 0.6,
                        pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.02, 0.0);
            }
        }
    }
}
