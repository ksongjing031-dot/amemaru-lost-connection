package jp.amemaru.lostconnection.tower.forge;

import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.boss.Forgeheart;
import jp.amemaru.lostconnection.tower.FloorThingBlockEntity;
import jp.amemaru.lostconnection.tower.forest.ForestBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 12階「溶岩の工房」のブロック（12月1日。Phase 0-A 9章の12階「運搬帯」「双つの炉（ふいごと槌）」・ボスの「冷却材」）【補完】。どれも壊せない。
 *
 * <ul>
 *   <li>{@link ConveyorBelt}：運搬帯。上に乗った人・敵・落ちている品を、{@code facing} の向きへ運ぶ（逆には歩けないほど速い）。
 *       ボスと、動かない敵（自動槌）は運ばない</li>
 *   <li>{@link CoolantTank}：冷却材のタンク。右クリックで冷却材の瓶が1本出る（{@code CHARGES} 本まで。少し待つと1本ずつ満ちる）</li>
 *   <li>{@link CoolantValve}：大金床の間の冷却の弁。押さえている（右クリックを続ける）人を、ボスが数える（タンクを満たす）</li>
 *   <li>{@link Bellows}・{@link Anvil}：双つの炉のふいごと金床（右クリックで打つ。{@link ForgeService}）</li>
 * </ul>
 */
public final class ForgeBlocks {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty CHARGES = IntegerProperty.create("charges", 0, 3);
    /** 運搬帯の速さ（ブロック/tick。床の摩擦とつり合う速さは、歩く速さと同じくらい）。1 tick に足す速さは {@link #BELT_PUSH} まで。 */
    public static final double BELT_SPEED = 0.30;
    public static final double BELT_PUSH = 0.18;
    /** タンクが1本満ちるまで（tick）。 */
    public static final int TANK_REFILL_TICKS = 400;

    private ForgeBlocks() {
    }

    // ---------------------------------------------------------------- 運搬帯

    public static class ConveyorBelt extends HorizontalDirectionalBlock {
        public ConveyorBelt(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            push(state.getValue(FACING), entity);
            super.stepOn(level, pos, state, entity);
        }

        /** 運ぶ（上に立っている物を、向きへ）。自動テストからも。 */
        public static void push(Direction facing, Entity entity) {
            if (!carries(entity)) {
                return;
            }
            Vec3 v = entity.getDeltaMovement();
            double along = v.x * facing.getStepX() + v.z * facing.getStepZ();
            if (along < BELT_SPEED) {
                // 人は、自分の画面（クライアント）でも同じように運ばれる（動きはクライアントが決めるため。サーバーから速さは送らない）
                double add = Math.min(BELT_SPEED - along, BELT_PUSH);
                entity.setDeltaMovement(v.x + facing.getStepX() * add, v.y, v.z + facing.getStepZ() * add);
            }
        }

        /** 運ぶものか（人・敵・落ちている品。ボスと、動かない敵は運ばない）。 */
        public static boolean carries(Entity entity) {
            if (entity instanceof Forgeheart || entity instanceof jp.amemaru.lostconnection.enemy.forge.AutoHammer) {
                return false;
            }
            if (entity instanceof Player player && (player.isSpectator() || player.getAbilities().flying)) {
                return false;
            }
            return entity instanceof LivingEntity || entity instanceof ItemEntity;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(24) == 0) {
                level.addParticle(ParticleTypes.SMOKE, pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(),
                        state.getValue(FACING).getStepX() * 0.05, 0.01, state.getValue(FACING).getStepZ() * 0.05);
            }
        }
    }

    // ---------------------------------------------------------------- 冷却材のタンク

    public static class CoolantTank extends Block {
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

        public CoolantTank(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(CHARGES, 3));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CHARGES);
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
            if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            draw(server, pos, state, serverPlayer);
            return InteractionResult.CONSUME;
        }

        /** 冷却材の瓶を1本出す。出せたら true（自動テストからも）。 */
        public static boolean draw(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
            int charges = state.getValue(CHARGES);
            if (charges <= 0) {
                player.displayClientMessage(Component.translatable("message.amemaru.coolant.empty").withStyle(ChatFormatting.GRAY), true);
                return false;
            }
            ItemStack flask = new ItemStack(ModItems.COOLANT_FLASK.get());
            if (!player.getInventory().add(flask)) {
                player.drop(flask, false);
            }
            level.setBlock(pos, state.setValue(CHARGES, charges - 1), Block.UPDATE_ALL);
            if (!level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) {
                level.scheduleTick(pos, state.getBlock(), TANK_REFILL_TICKS);
            }
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.3F);
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.02);
            return true;
        }

        /** 1本ずつ満ちる（ボスが弁で満たすときは、すぐ満ちる）。 */
        @SuppressWarnings("deprecation")
        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            int charges = state.getValue(CHARGES);
            if (charges < 3) {
                level.setBlock(pos, state.setValue(CHARGES, charges + 1), Block.UPDATE_ALL);
                if (charges + 1 < 3) {
                    level.scheduleTick(pos, state.getBlock(), TANK_REFILL_TICKS);
                }
            }
        }

        /** タンクを満たす・空にする（ボス・自動テスト）。 */
        public static void setCharges(ServerLevel level, BlockPos pos, int charges) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CoolantTank)) {
                return;
            }
            int c = Math.max(0, Math.min(3, charges));
            if (state.getValue(CHARGES) != c) {
                level.setBlock(pos, state.setValue(CHARGES, c), Block.UPDATE_ALL);
            }
            // 12月5日：ボスが空にしたタンクは、その前に瓶を汲んだときの「20秒で1つ満ちる」の予約を取り消す。残っていると、
            // 冷却の弁を使わなくても、ひとりでに満ちていった
            if (c == 0) {
                level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(pos));
            }
        }

        /** 自動テスト用：ひとりでに満ちる予約があるか。 */
        public static boolean refillPending(ServerLevel level, BlockPos pos) {
            return level.getBlockTicks().hasScheduledTick(pos, level.getBlockState(pos).getBlock());
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(CHARGES) > 0 && random.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6, pos.getY() + 1.0,
                        pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6, 0.0, 0.02, 0.0);
            }
        }
    }

    // ---------------------------------------------------------------- 冷却の弁

    public static class CoolantValve extends HorizontalDirectionalBlock {
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

        public CoolantValve(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
            if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
                Forgeheart.onValve(server, pos, serverPlayer);
                if (server.getGameTime() % 4 == 0) {
                    server.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.6F, 0.7F);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    // ---------------------------------------------------------------- 双つの炉（ふいごと金床）

    /** ふいご（右クリックで、炉に風を送る）。 */
    public static class Bellows extends ForestBlocks.Thing {
        public Bellows(Properties properties) {
            super(properties, Block.box(1, 0, 1, 15, 12, 15));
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
            ForgeService.hit(player, thing.floor(), thing.group(), false);
        }
    }

    /** 金床（右クリックで、鍵を打つ）。 */
    public static class Anvil extends ForestBlocks.Thing {
        public Anvil(Properties properties) {
            super(properties, Block.box(1, 0, 3, 15, 12, 13));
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
            ForgeService.hit(player, thing.floor(), thing.group(), true);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(10) == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 0.0, 0.01, 0.0);
            }
        }
    }
}
