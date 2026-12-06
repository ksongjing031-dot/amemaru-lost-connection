package jp.amemaru.lostconnection.tower.nexus;

import jp.amemaru.lostconnection.combat.CutService;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.joml.Vector3f;

/**
 * 15階「召喚装置の中枢」のブロック（12月1日。Phase 0-A 9章の15階）【補完】。どれも壊せない。
 *
 * <ul>
 *   <li>{@link KnotPedestal}：結び門の前の結びの台（断ち切られたふたりが、このそばで結び直すと、門の結び目がひとつともる。
 *       右クリックで、門の結び目のようすを知らせる）</li>
 *   <li>{@link Recess}：異界観測所の扉の、石板のくぼみ（{@link #MODE}：0 白い壁の奥・1 現れた〈青く光る〉・2 石板がはまった）。
 *       右クリックで {@link NexusService#useRecess}</li>
 *   <li>{@link SummonPedestal}：観測所の奥の、召喚記録の台座（古代記録「召喚記録」。階の定義の relics）</li>
 *   <li>{@link ObservationPlate}：観測所に散った観測記録の板（古代記録「観測記録・一〜七」。階の定義の relics）</li>
 * </ul>
 */
public final class NexusBlocks {
    public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 2);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final int SEALED = 0;
    public static final int REVEALED = 1;
    public static final int FILLED = 2;

    private static final DustParticleOptions TEAL = new DustParticleOptions(new Vector3f(0.45F, 0.92F, 0.86F), 0.9F);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.96F, 0.97F, 1.0F), 0.8F);

    private NexusBlocks() {
    }

    /** 結びの台。 */
    public static class KnotPedestal extends ForestBlocks.Thing {
        public KnotPedestal(Properties properties) {
            super(properties, Block.box(2, 0, 2, 14, 12, 14));
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            FloorDef def = FloorDefs.byNumber(thing.floor());
            FloorFeatures.Nexus nexus = def == null ? null : def.features().nexus();
            FloorFeatures.KnotGate gate = nexus == null ? null : nexus.gate(thing.group());
            if (gate == null) {
                return;
            }
            NexusService.Data data = NexusService.Data.get(player.server);
            if (data.isOpen(def.number(), gate.id())) {
                player.displayClientMessage(Component.translatable("message.amemaru.nexus.pedestal_open", gate.name())
                        .withStyle(ChatFormatting.AQUA), true);
                return;
            }
            int need = nexus.need(Math.max(1, NexusService.onFloor(player.server, def).size()));
            player.displayClientMessage(Component.translatable(CutService.isCut(player) ? "message.amemaru.nexus.pedestal_cut"
                            : "message.amemaru.nexus.pedestal", gate.name(), Math.min(need, data.lit(def.number(), gate.id())), need)
                    .withStyle(ChatFormatting.AQUA), true);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(2) == 0) {
                double a = random.nextDouble() * Math.PI * 2.0;
                level.addParticle(TEAL, pos.getX() + 0.5 + Math.cos(a) * 0.45, pos.getY() + 0.8 + random.nextDouble() * 0.4,
                        pos.getZ() + 0.5 + Math.sin(a) * 0.45, 0.0, 0.01, 0.0);
            }
        }
    }

    /** 石板のくぼみ。 */
    public static class Recess extends ForestBlocks.Thing {
        public Recess(Properties properties) {
            super(properties, Block.box(0, 0, 0, 16, 16, 16));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(MODE, SEALED));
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
            NexusService.useRecess(player, pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            int mode = state.getValue(MODE);
            if (mode == SEALED) {
                return;
            }
            if (random.nextInt(mode == FILLED ? 2 : 4) == 0) {
                level.addParticle(mode == FILLED ? ParticleTypes.END_ROD : TEAL, pos.getX() + 0.2 + random.nextDouble() * 0.6,
                        pos.getY() + 0.2 + random.nextDouble() * 0.6, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.01, 0.0);
            }
        }
    }

    /** 召喚記録の台座。 */
    public static class SummonPedestal extends ForestBlocks.Thing {
        public SummonPedestal(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 14, 15));
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            jp.amemaru.lostconnection.tower.temple.TempleService.takeRelic(player, thing.floor(), thing.group(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 1.0,
                        pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0.0, 0.03, 0.0);
            }
            if (random.nextInt(4) == 0) {
                level.addParticle(WHITE, pos.getX() + random.nextDouble(), pos.getY() + 0.9 + random.nextDouble() * 0.8,
                        pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
            }
        }
    }

    /** 観測記録の板。 */
    public static class ObservationPlate extends ForestBlocks.Thing {
        public ObservationPlate(Properties properties) {
            super(properties, Block.box(3, 0, 3, 13, 13, 13));
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            jp.amemaru.lostconnection.tower.temple.TempleService.takeRelic(player, thing.floor(), thing.group(), pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(5) == 0) {
                level.addParticle(TEAL, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 0.0, 0.02, 0.0);
            }
        }
    }
}
