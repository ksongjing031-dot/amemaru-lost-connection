package jp.amemaru.lostconnection.tower.sky;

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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * 16階「天空の回廊」のブロック（12月6日。Phase 0-A 9章の16階）【補完】。どれも壊せない。
 *
 * <ul>
 *   <li>{@link BridgePedestal}：光の橋の両はしの台（低い円い台。この上に人が立つと橋が架かる。右クリックで、橋のようすを知らせる）</li>
 *   <li>{@link Keyhole}：天門の鍵穴（{@link #MODE}：0 灯がそろっていない・1 灯がそろった〈金に光る〉・2 開いた）。右クリックで
 *       {@link SkyService#useKeyhole}</li>
 *   <li>{@link LightBridge}：光の橋の床（半ば透ける金白の光。{@link SkyService} が置いて、消す）</li>
 *   <li>{@link GatePanel}：天門の扉（白金の板に古代文字。天門が開くと消える）</li>
 * </ul>
 * 古い管理室の記録の台（古代記録「NULLの起動記録」）は、14階の記録の端末（{@code record_console}）を使う。
 */
public final class SkyBlocks {
    public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 2);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final int DARK = 0;
    public static final int READY = 1;
    public static final int OPEN = 2;

    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.88F, 0.55F), 0.9F);
    private static final DustParticleOptions SKY = new DustParticleOptions(new Vector3f(0.72F, 0.88F, 1.0F), 0.8F);

    private SkyBlocks() {
    }

    /** 光の橋の台。 */
    public static class BridgePedestal extends ForestBlocks.Thing {
        public BridgePedestal(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 4, 15));
        }

        @Override
        protected void act(ServerPlayer player, FloorThingBlockEntity thing, BlockPos pos, BlockState state) {
            FloorDef def = FloorDefs.byNumber(thing.floor());
            FloorFeatures.Sky sky = def == null ? null : def.features().sky();
            FloorFeatures.LightBridge bridge = sky == null ? null : sky.bridge(thing.group());
            if (bridge == null) {
                return;
            }
            boolean alone = SkyService.onFloor(player.server, def).size() <= 1;
            String key = SkyService.isRaised(def, bridge.id()) ? "message.amemaru.sky.pedestal_up"
                    : alone ? "message.amemaru.sky.pedestal_solo" : "message.amemaru.sky.pedestal";
            player.displayClientMessage(Component.translatable(key, bridge.name(), sky.soloHoldSeconds()).withStyle(ChatFormatting.AQUA), true);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(2) == 0) {
                double a = random.nextDouble() * Math.PI * 2.0;
                level.addParticle(GOLD, pos.getX() + 0.5 + Math.cos(a) * 0.55, pos.getY() + 0.3 + random.nextDouble() * 0.2,
                        pos.getZ() + 0.5 + Math.sin(a) * 0.55, 0.0, 0.02, 0.0);
            }
        }
    }

    /** 天門の鍵穴。 */
    public static class Keyhole extends ForestBlocks.Thing {
        public Keyhole(Properties properties) {
            super(properties, Block.box(0, 0, 0, 16, 16, 16));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(MODE, DARK));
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
            SkyService.useKeyhole(player, pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            int mode = state.getValue(MODE);
            if (mode == DARK) {
                return;
            }
            if (random.nextInt(mode == OPEN ? 4 : 2) == 0) {
                level.addParticle(mode == OPEN ? ParticleTypes.END_ROD : GOLD, pos.getX() + 0.2 + random.nextDouble() * 0.6,
                        pos.getY() + 0.2 + random.nextDouble() * 0.6, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.01, 0.0);
            }
        }
    }

    /** 光の橋の床（ふつうのブロック。半ば透ける。光る）。 */
    public static class LightBridge extends Block {
        public LightBridge(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(14) == 0) {
                level.addParticle(GOLD, pos.getX() + random.nextDouble(), pos.getY() + 1.02, pos.getZ() + random.nextDouble(), 0.0, 0.01, 0.0);
            }
        }

        @SuppressWarnings("deprecation")
        @Override
        public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @SuppressWarnings("deprecation")
        @Override
        public boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
            // となりも光の橋なら、あいだの面は描かない（透けた面が重なって濃くならないように）
            return neighbor.is(this) || super.skipRendering(state, neighbor, direction);
        }

        @SuppressWarnings("deprecation")
        @Override
        public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return net.minecraft.world.phys.shapes.Shapes.empty();
        }
    }

    /** 天門の扉の板。 */
    public static class GatePanel extends Block {
        public GatePanel(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(24) == 0) {
                level.addParticle(SKY, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                        0.0, 0.01, 0.0);
            }
        }
    }
}
