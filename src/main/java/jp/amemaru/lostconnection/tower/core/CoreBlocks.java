package jp.amemaru.lostconnection.tower.core;

import jp.amemaru.lostconnection.tower.FloorThingBlockEntity;
import jp.amemaru.lostconnection.tower.forest.ForestBlocks;
import jp.amemaru.lostconnection.tower.garden.GardenBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.joml.Vector3f;

/**
 * 19階「リンク・コアの守護領域」のブロック（12月7日。Phase 0-A 9章の19階）【補完】。どれも壊せない。
 *
 * <ul>
 *   <li>{@link ThreadWell}：糸の泉（{@link #LIT}：その日、まだつながっていない循環路の泉か）。右クリックで
 *       {@link CoreService#takeThread}（光の糸を受け取る）</li>
 *   <li>{@link ThreadNode}：結節（{@link #LIT}：つながったか）。右クリックで {@link CoreService#useNode}（持っている光の糸をつなぐ）</li>
 *   <li>{@link Conduit}：循環路の橋の導管（{@link #LIT}：つながったか。光ると明るい）</li>
 *   <li>{@link CoreDoor}：中枢の扉（四門突破で開くと消える）</li>
 *   <li>{@link GateSeal}：門の結界（{@link #GATE}：どの門の色か・{@link #OPEN}：番人が膝をついて、門が開いているか。いつも通れない）</li>
 *   <li>{@link SilentBell}：鳴らない鐘（静寂の門の間。右クリックで鳴らす。{@link CoreService#ringBell}）</li>
 *   <li>{@link Record}：古い記録の台（記録の間の「リンク・コアの声（断片）」。17階の記録の台と同じ働き）</li>
 * </ul>
 */
public final class CoreBlocks {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final IntegerProperty GATE = IntegerProperty.create("gate", 0, 3);
    static final DustParticleOptions THREAD = new DustParticleOptions(new Vector3f(0.55F, 0.95F, 1.0F), 0.9F);
    static final DustParticleOptions DARK = new DustParticleOptions(new Vector3f(0.18F, 0.2F, 0.3F), 1.0F);
    private static final DustParticleOptions[] GATE_DUST = {
            new DustParticleOptions(new Vector3f(1.0F, 0.32F, 0.3F), 1.0F),
            new DustParticleOptions(new Vector3f(0.95F, 0.96F, 1.0F), 1.0F),
            new DustParticleOptions(new Vector3f(0.6F, 0.7F, 0.95F), 1.0F),
            new DustParticleOptions(new Vector3f(0.4F, 0.4F, 0.45F), 1.0F)};

    private CoreBlocks() {
    }

    /** 糸の泉（暗い金属の台に、光る泉）。 */
    public static class ThreadWell extends ForestBlocks.Thing {
        public ThreadWell(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 12, 15));
            registerDefaultState(stateDefinition.any().setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            CoreService.takeThread(player, pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT) && random.nextInt(2) == 0) {
                level.addParticle(THREAD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.8 + random.nextDouble() * 0.6,
                        pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.03, 0.0);
            }
        }
    }

    /** 結節（中の環のふちの、黒い端子。つながると光る）。 */
    public static class ThreadNode extends ForestBlocks.Thing {
        public ThreadNode(Properties properties) {
            super(properties, Block.box(2, 0, 2, 14, 15, 14));
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            CoreService.useNode(player, pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            boolean lit = state.getValue(LIT);
            if (random.nextInt(lit ? 2 : 4) == 0) {
                level.addParticle(lit ? THREAD : DARK, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1.0 + random.nextDouble() * 0.4,
                        pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, lit ? 0.04 : 0.0, 0.0);
            }
        }
    }

    /** 循環路の橋の導管（床にうまる。つながると光る）。 */
    public static class Conduit extends Block {
        public Conduit(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT) && random.nextInt(6) == 0) {
                level.addParticle(THREAD, pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
            } else if (!state.getValue(LIT) && random.nextInt(14) == 0) {
                level.addParticle(DARK, pos.getX() + random.nextDouble(), pos.getY() + 1.1, pos.getZ() + random.nextDouble(), 0.0, 0.01, 0.0);
            }
        }
    }

    /** 中枢の扉（暗い金属と、くもった結晶の扉の板。開くと消える）。 */
    public static class CoreDoor extends Block {
        public CoreDoor(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(30) == 0) {
                level.addParticle(ParticleTypes.REVERSE_PORTAL, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                        pos.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
            }
        }
    }

    /** 門の結界（門の色の膜。番人が膝をつくと、開いた光になる。いつも通れない）。 */
    public static class GateSeal extends Block {
        public GateSeal(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(GATE, 0).setValue(OPEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(GATE, OPEN);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            boolean open = state.getValue(OPEN);
            if (random.nextInt(open ? 2 : 8) == 0) {
                level.addParticle(open ? ParticleTypes.END_ROD : GATE_DUST[state.getValue(GATE)], pos.getX() + random.nextDouble(),
                        pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0.0, open ? 0.04 : 0.0, 0.0);
            }
        }
    }

    /** 鳴らない鐘（静寂の門の間の、柱の上の鐘。右クリックで鳴らす）。 */
    public static class SilentBell extends ForestBlocks.Thing {
        public SilentBell(Properties properties) {
            super(properties, Block.box(3, 0, 3, 13, 15, 13));
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            CoreService.ringBell(player, thing.index(), pos);
        }
    }

    /** 古い記録の台（くもった結晶の書見台。17階の記録の台と同じ働き）。 */
    public static class Record extends GardenBlocks.RecordStand {
        public Record(Properties properties) {
            super(properties);
        }
    }
}
