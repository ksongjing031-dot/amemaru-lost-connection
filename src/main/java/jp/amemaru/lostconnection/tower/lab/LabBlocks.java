package jp.amemaru.lostconnection.tower.lab;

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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.joml.Vector3f;

/**
 * 14階「封印された実験区画」のブロック（12月1日。Phase 0-A 9章の14階「4か所の封印を、制限時間内にほぼ同時に解除する」）【補完】。
 * どれも壊せない。
 *
 * <ul>
 *   <li>{@link Console}：封印盤。右クリックで「構え」（{@link BulkheadService#arm}）。{@link #MODE}：0 静か（青）・1 構え（橙）・
 *       2 解けた（緑）。組 {@code rite} の封印盤は、同期実験場（ボスの部屋）の4つ（第3段階の「全員同期の儀」を破る。
 *       {@link jp.amemaru.lostconnection.enemy.boss.Chorus#useConsole}）</li>
 *   <li>{@link RecordConsole}：制御室の記録の端末（古代記録「同期実験・最終日の記録」。右クリックで読む。階の定義の relics）</li>
 *   <li>{@link Vent}：ロストの発生地点の噴き出し口（白いノイズの粒を噴く。見た目だけ。「乱れ」は {@link BulkheadService} が
 *       階の定義の {@code bulkhead.vents} の箱で掛ける）</li>
 * </ul>
 */
public final class LabBlocks {
    public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 2);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** 同期実験場の4つの封印盤の組。 */
    public static final String RITE = "rite";

    public static final int IDLE = 0;
    public static final int ARMED = 1;
    public static final int RELEASED = 2;

    private static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.15F), 1.0F);
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.45F, 1.0F, 0.55F), 1.0F);

    private LabBlocks() {
    }

    /** 封印盤（右クリックで構える）。 */
    public static class Console extends ForestBlocks.Thing {
        public Console(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 15, 15));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(MODE, IDLE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, MODE);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            if (RITE.equals(thing.group())) {
                jp.amemaru.lostconnection.enemy.boss.Chorus.useConsole(player, thing.index(), pos);
                return;
            }
            BulkheadService.arm(player, thing.floor(), thing.group());
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            int mode = state.getValue(MODE);
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
            if (mode == ARMED) {
                level.addParticle(ORANGE, x, pos.getY() + 1.05, z, 0.0, 0.0, 0.0);
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, pos.getY() + 0.9, z, 0.0, 0.08, 0.0);
                }
            } else if (mode == RELEASED) {
                if (random.nextInt(2) == 0) {
                    level.addParticle(GREEN, x, pos.getY() + 1.05, z, 0.0, 0.0, 0.0);
                }
            } else if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.ENCHANT, x, pos.getY() + 1.1, z, 0.0, 0.2, 0.0);
            }
        }
    }

    /** 制御室の記録の端末（古代記録。右クリックで読む）。 */
    public static class RecordConsole extends ForestBlocks.Thing {
        public RecordConsole(Properties properties) {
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
            jp.amemaru.lostconnection.tower.temple.TempleService.takeRelic(player, thing.floor(), thing.group(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + random.nextDouble(), pos.getY() + 0.5 + random.nextDouble() * 0.6,
                        pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
            }
            if (random.nextInt(10) == 0) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 0.0, 0.05, 0.0);
            }
        }
    }

    /** ロストの発生地点の噴き出し口（見た目だけ）。 */
    public static class Vent extends Block {
        public Vent(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            for (int i = 0; i < 2; i++) {
                level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + random.nextDouble(), pos.getY() + 1.0 + random.nextDouble() * 1.5,
                        pos.getZ() + random.nextDouble(), (random.nextDouble() - 0.5) * 0.05, 0.08, (random.nextDouble() - 0.5) * 0.05);
            }
            if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0.0, 0.06, 0.0);
            }
        }
    }
}
