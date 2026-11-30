package jp.amemaru.lostconnection.tower.throne;

import jp.amemaru.lostconnection.tower.FloorThingBlockEntity;
import jp.amemaru.lostconnection.tower.forest.ForestBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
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
import org.joml.Vector3f;

/**
 * 10階「忘却の玉座」のブロック（11月30日。Phase 0-A 9章の10階）【補完】。どれも壊せない。
 * <ul>
 *   <li>{@link MemoryLamp}：記憶の灯（台の上の、白い灯の柱）。そばに立つとともる（{@link MemoryLampService}）。ともると {@code LIT}。
 *       右クリックで、灯の名前と、ともし方（違う組の人と一緒が速い）が出る。玉座の間の4つの灯（組 {@code arena}）は、女王の
 *       「全忘却」で使う</li>
 *   <li>{@link WarmthBrazier}：温もりの灯の台（黒い石の台に、橙の火）。右クリックで、温もりの灯を手に取る（{@link WarmthService}）</li>
 *   <li>{@link ThroneSeat}：玉座の座（女王の氷の玉座の、座るところ）。9階の女王の書簡を持って右クリックすると、玉座へ届ける
 *       （22章。{@link ThroneService}）</li>
 *   <li>{@link NullRelay}：玉座の奥の、通信の装置（古代記録「NULLの通信記録」。女王を倒すまでは、凍りついて動かない）</li>
 * </ul>
 */
public final class ThroneBlocks {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    /** 温もりの灯の火（橙）。 */
    static final DustParticleOptions WARM = new DustParticleOptions(new Vector3f(1.0F, 0.62F, 0.25F), 1.0F);
    /** 記憶の灯の光（白に、少し青）。 */
    static final DustParticleOptions MEMORY = new DustParticleOptions(new Vector3f(0.88F, 0.95F, 1.0F), 1.2F);

    private ThroneBlocks() {
    }

    /** 向きを持つ、玉座の間の仕掛け。 */
    abstract static class Facing extends ForestBlocks.Thing {
        Facing(Properties properties, net.minecraft.world.phys.shapes.VoxelShape shape) {
            super(properties, shape);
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
    }

    /** 記憶の灯。 */
    public static class MemoryLamp extends ForestBlocks.Thing {
        public MemoryLamp(Properties properties) {
            super(properties, Block.box(4, 0, 4, 12, 16, 12));
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            MemoryLampService.inspect(player, thing.floor(), thing.index(), thing.group(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            double x = pos.getX() + 0.5;
            double z = pos.getZ() + 0.5;
            if (state.getValue(LIT)) {
                if (random.nextInt(2) == 0) {
                    level.addParticle(ParticleTypes.END_ROD, x + (random.nextDouble() - 0.5) * 0.4, pos.getY() + 1.1,
                            z + (random.nextDouble() - 0.5) * 0.4, 0.0, 0.03, 0.0);
                }
                if (random.nextInt(3) == 0) {
                    double a = random.nextDouble() * Math.PI * 2.0;
                    level.addParticle(MEMORY, x + Math.cos(a) * 1.6, pos.getY() + 0.2, z + Math.sin(a) * 1.6, 0.0, 0.02, 0.0);
                }
            } else if (random.nextInt(5) == 0) {
                level.addParticle(ParticleTypes.SNOWFLAKE, x + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 0.9,
                        z + (random.nextDouble() - 0.5) * 0.5, 0.0, -0.01, 0.0);
            }
        }
    }

    /** 温もりの灯の台。 */
    public static class WarmthBrazier extends ForestBlocks.Thing {
        public WarmthBrazier(Properties properties) {
            super(properties, Block.box(2, 0, 2, 14, 14, 14));
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            WarmthService.takeLantern(player, thing.floor(), thing.group(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            double x = pos.getX() + 0.5;
            double z = pos.getZ() + 0.5;
            if (random.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.FLAME, x + (random.nextDouble() - 0.5) * 0.4, pos.getY() + 0.95,
                        z + (random.nextDouble() - 0.5) * 0.4, 0.0, 0.02, 0.0);
            }
            if (random.nextInt(4) == 0) {
                level.addParticle(WARM, x + (random.nextDouble() - 0.5) * 0.8, pos.getY() + 1.2, z + (random.nextDouble() - 0.5) * 0.8,
                        0.0, 0.03, 0.0);
            }
            if (random.nextInt(10) == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, x, pos.getY() + 1.0, z, 0.0, 0.05, 0.0);
            }
        }
    }

    /** 玉座の座（22章：女王の書簡を届ける）。 */
    public static class ThroneSeat extends Facing {
        public ThroneSeat(Properties properties) {
            super(properties, Block.box(0, 0, 0, 16, 8, 16));
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            ThroneService.useSeat(player, thing.floor(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.SNOWFLAKE, pos.getX() + random.nextDouble(), pos.getY() + 0.6, pos.getZ() + random.nextDouble(),
                        0.0, 0.01, 0.0);
            }
        }
    }

    /** 玉座の奥の、通信の装置（NULLの通信記録）。 */
    public static class NullRelay extends Facing {
        public NullRelay(Properties properties) {
            super(properties, Block.box(2, 0, 2, 14, 15, 14));
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            jp.amemaru.lostconnection.tower.temple.TempleService.takeRelic(player, thing.floor(), thing.group(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(3) == 0) {
                // 白いノイズ（白き声の名残）
                level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + random.nextDouble(), pos.getY() + 0.4 + random.nextDouble() * 0.8,
                        pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
            }
            if (random.nextInt(12) == 0) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0.0, 0.05, 0.0);
            }
        }
    }
}
