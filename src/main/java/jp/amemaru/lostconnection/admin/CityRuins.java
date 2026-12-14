package jp.amemaru.lostconnection.admin;

import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape;
import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * 12月15日：城壁の外の、昔の人の跡（{@link OutskirtsShape#SITES}）。崩れた井戸・崩れた家・荒れた畑・壊れた荷車・古代の白い柱・
 * 道標・見張り塔の跡・小さな祠。どれも人が住まなくなって長い（苔・つる・ひび）【提案】。
 *
 * <p>跡の真ん中の地面（{@link Site#y()}）を高さ 0 として、真ん中から（dx, dz）に置く。向き（{@link Site#rotation()}）で90度ずつ回す。
 * 決まった乱数（跡の名前から）で崩し方を決めるので、建て直しても同じ形になる。</p>
 */
final class CityRuins {
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    private CityRuins() {
    }

    /** 跡を置いたときの道具：中心・向き・乱数。 */
    private static final class Put {
        final ServerLevel level;
        final int cx;
        final int cy;
        final int cz;
        final int rot;
        final Rotation rotation;
        final RandomSource random;
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int count;

        Put(ServerLevel level, BlockPos origin, Site site) {
            this.level = level;
            this.cx = origin.getX() + site.x();
            this.cy = origin.getY() + site.y();
            this.cz = origin.getZ() + site.z();
            this.rot = site.rotation() & 3;
            this.rotation = switch (rot) {
                case 1 -> Rotation.CLOCKWISE_90;
                case 2 -> Rotation.CLOCKWISE_180;
                case 3 -> Rotation.COUNTERCLOCKWISE_90;
                default -> Rotation.NONE;
            };
            this.random = RandomSource.create(site.id().hashCode() * 31L + 0x5EEDL);
        }

        BlockPos at(int dx, int dy, int dz) {
            int x;
            int z;
            switch (rot) {
                case 1 -> {
                    x = -dz;
                    z = dx;
                }
                case 2 -> {
                    x = -dx;
                    z = -dz;
                }
                case 3 -> {
                    x = dz;
                    z = -dx;
                }
                default -> {
                    x = dx;
                    z = dz;
                }
            }
            return pos.set(cx + x, cy + dy, cz + z);
        }

        void set(int dx, int dy, int dz, BlockState state) {
            BlockPos p = at(dx, dy, dz);
            BlockState want = state.rotate(rotation);
            if (level.getBlockState(p) != want) {
                level.setBlock(p, want, FLAGS);
                count++;
            }
        }

        /** 空気・草花の所だけに置く。 */
        void soft(int dx, int dy, int dz, BlockState state) {
            BlockPos p = at(dx, dy, dz);
            BlockState now = level.getBlockState(p);
            if (now.isAir() || now.canBeReplaced()) {
                BlockState want = state.rotate(rotation);
                if (now != want) {
                    level.setBlock(p, want, FLAGS);
                    count++;
                }
            }
        }

        boolean chance(double p) {
            return random.nextDouble() < p;
        }

        /** 古びた石（丸石・苔むした丸石・石レンガ・苔むした石レンガ・ひびの入った石レンガ）。 */
        BlockState old() {
            double r = random.nextDouble();
            return r < 0.33 ? Blocks.COBBLESTONE.defaultBlockState() : r < 0.62 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                    : r < 0.78 ? Blocks.STONE_BRICKS.defaultBlockState() : r < 0.9 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                    : Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }

        /** 古代の白い石（街の古い石畳と同じ。磨いた閃緑岩・閃緑岩・方解石）。 */
        BlockState ancient() {
            double r = random.nextDouble();
            return r < 0.55 ? Blocks.POLISHED_DIORITE.defaultBlockState() : r < 0.8 ? Blocks.DIORITE.defaultBlockState()
                    : Blocks.CALCITE.defaultBlockState();
        }

        /** がれき（地面の上に散らばる）。 */
        BlockState rubble() {
            double r = random.nextDouble();
            if (r < 0.35) {
                return Blocks.COBBLESTONE_SLAB.defaultBlockState();
            }
            if (r < 0.6) {
                return Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState();
            }
            if (r < 0.8) {
                return Blocks.STONE_BRICK_SLAB.defaultBlockState();
            }
            return r < 0.9 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
        }

        /** 地面の上（高さ 1）に、まわりに散らばるがれき。 */
        void scatter(int dx0, int dz0, int dx1, int dz1, int count) {
            for (int i = 0; i < count; i++) {
                int dx = dx0 + random.nextInt(dx1 - dx0 + 1);
                int dz = dz0 + random.nextInt(dz1 - dz0 + 1);
                soft(dx, 1, dz, rubble());
            }
        }

        /** 苔のじゅうたん（上が空気の石の上に）。 */
        void moss(int dx, int dy, int dz) {
            soft(dx, dy, dz, Blocks.MOSS_CARPET.defaultBlockState());
        }

        /** つる：face の向きの面に張りつく（張りつく石は dx, dz から face の向きのとなり）。 */
        void vine(int dx, int dy, int dz, Direction face) {
            Direction turned = rotation.rotate(face);
            BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(turned), true);
            BlockPos p = at(dx, dy, dz);
            if (level.getBlockState(p).isAir()) {
                level.setBlock(p, vine, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                count++;
            }
        }
    }

    /** 跡をひとつ置く。置いたブロックの数。 */
    static int place(ServerLevel level, BlockPos origin, Site site) {
        Put p = new Put(level, origin, site);
        switch (site.kind()) {
            case WELL -> well(p);
            case HOUSE -> house(p);
            case FIELD -> field(p);
            case CART -> cart(p);
            case PILLARS -> pillars(p);
            case MILESTONE -> milestone(p, site);
            case WATCHTOWER -> watchtower(p);
            case SHRINE -> shrine(p);
        }
        return p.count;
    }

    // ================================================================ 崩れた井戸

    /** 石積みの丸い井戸。南の側（向き 0 で dz > 0）が崩れ、井戸の屋根の柱は1本だけ残る。底には水。 */
    private static void well(Put p) {
        // 井戸の穴（3×3）と、穴の壁（5×5 の縁）
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                boolean inside = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                for (int dy = -6; dy <= 0; dy++) {
                    if (inside) {
                        p.set(dx, dy, dz, dy <= -4 ? Blocks.WATER.defaultBlockState() : dy == -6 ? Blocks.GRAVEL.defaultBlockState()
                                : Blocks.AIR.defaultBlockState());
                    } else if (!corner || dy < 0) {
                        p.set(dx, dy, dz, dy == -6 ? Blocks.STONE.defaultBlockState() : p.old());
                    }
                }
                if (inside) {
                    p.set(dx, -7, dz, Blocks.STONE.defaultBlockState());
                    p.set(dx, -6, dz, Blocks.GRAVEL.defaultBlockState());
                }
            }
        }
        // 地面の上の石積み（高さ 1〜2）。南の側は崩れている
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    continue;
                }
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                boolean broken = dz == 2 || (dz == 1 && dx == 2);
                if (!broken || p.chance(0.4)) {
                    p.set(dx, 1, dz, corner ? p.old() : p.old());
                }
                if (!broken && !corner && p.chance(0.8)) {
                    p.set(dx, 2, dz, p.old());
                    if (p.chance(0.35)) {
                        p.moss(dx, 3, dz);
                    }
                } else if (!broken && corner && p.chance(0.3)) {
                    p.set(dx, 2, dz, Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState());
                }
            }
        }
        // 屋根の柱：西の柱は立ったまま（上に横木の残り）、東の柱は折れている
        p.set(-2, 3, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        p.set(-2, 4, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        p.set(-2, 5, 0, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        p.set(-1, 5, 0, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        p.set(-1, 4, 0, Blocks.CHAIN.defaultBlockState());
        p.set(2, 3, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        // 折れた柱と横木が、崩れた側の外に落ちている
        p.soft(1, 1, 4, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        p.soft(2, 1, 4, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        p.soft(3, 1, 3, Blocks.SPRUCE_FENCE.defaultBlockState());
        p.scatter(-3, 3, 3, 4, 6);
        // つる（北の面）
        p.vine(-1, 1, -3, Direction.SOUTH);
        p.vine(0, 2, -3, Direction.SOUTH);
        p.vine(1, 1, -3, Direction.SOUTH);
        p.soft(-3, 1, -1, Blocks.FERN.defaultBlockState());
        p.soft(3, 1, -2, Blocks.FERN.defaultBlockState());
    }

    // ================================================================ 崩れた家

    /** 7×9 の石造りの家の跡。屋根は落ち、奥の壁だけが高く残る。煙突の跡と、中に落ちた梁。 */
    private static void house(Put p) {
        // 床（土・草・丸石のかけら）
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double r = p.random.nextDouble();
                p.set(dx, 0, dz, r < 0.35 ? Blocks.COARSE_DIRT.defaultBlockState() : r < 0.55 ? Blocks.COBBLESTONE.defaultBlockState()
                        : r < 0.7 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        // 壁：奥（北 dz −4）は高く、横は手前ほど低く、手前（南 dz 4）は低い。真ん中に戸口
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean edgeX = Math.abs(dx) == 3;
                boolean edgeZ = Math.abs(dz) == 4;
                if (!edgeX && !edgeZ) {
                    continue;
                }
                boolean corner = edgeX && edgeZ;
                int h;
                if (dz == -4) {
                    h = 3 + p.random.nextInt(2);
                } else if (dz == 4) {
                    h = dx == 0 || dx == -1 ? 0 : 1 + p.random.nextInt(2);
                } else {
                    h = Math.max(1, 4 - (dz + 4) / 3 - p.random.nextInt(2));
                }
                if (corner) {
                    int post = dz == -4 ? 5 : 2 + p.random.nextInt(2);
                    for (int dy = 1; dy <= post; dy++) {
                        p.set(dx, dy, dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                    }
                    continue;
                }
                for (int dy = 1; dy <= h; dy++) {
                    // 窓の穴（横の壁の高さ2）
                    if (edgeX && dy == 2 && (dz == -1 || dz == 2)) {
                        continue;
                    }
                    p.set(dx, dy, dz, p.old());
                }
                if (h > 0 && p.chance(0.3)) {
                    p.moss(dx, h + 1, dz);
                }
            }
        }
        // 煙突（奥の外。上が崩れている）
        for (int dy = 1; dy <= 5; dy++) {
            p.set(-2, dy, -5, Blocks.COBBLESTONE.defaultBlockState());
            if (dy <= 3) {
                p.set(-1, dy, -5, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            }
        }
        p.set(-2, 6, -5, Blocks.COBBLESTONE_WALL.defaultBlockState());
        // 落ちた梁（中に）と屋根のかけら
        for (int dz = -3; dz <= 1; dz++) {
            p.set(1, 1, dz, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        p.soft(-1, 1, -2, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        p.soft(-2, 1, 0, Blocks.DARK_OAK_SLAB.defaultBlockState());
        p.soft(0, 1, 2, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST)
                .setValue(StairBlock.HALF, Half.BOTTOM));
        p.soft(-2, 1, 3, Blocks.DARK_OAK_SLAB.defaultBlockState());
        // 古い釜と、横倒しの樽
        p.soft(-2, 1, -3, Blocks.CAULDRON.defaultBlockState());
        p.soft(2, 1, 3, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.EAST));
        // 苔・草
        for (int i = 0; i < 6; i++) {
            p.moss(-2 + p.random.nextInt(5), 1, -3 + p.random.nextInt(7));
        }
        p.soft(0, 1, -1, Blocks.FERN.defaultBlockState());
        p.soft(-1, 1, 1, Blocks.GRASS.defaultBlockState());
        // まわりのがれき
        p.scatter(-5, 5, 5, 7, 7);
        p.scatter(4, -4, 6, 4, 4);
        // つる（奥の壁の外）
        p.vine(-1, 2, -5, Direction.SOUTH);
        p.vine(1, 3, -5, Direction.SOUTH);
        p.vine(2, 1, -5, Direction.SOUTH);
        p.vine(4, 1, 0, Direction.WEST);
        p.vine(4, 2, -2, Direction.WEST);
    }

    // ================================================================ 荒れた畑

    /** 畝の跡が残る畑。囲いの柵はところどころ倒れ、真ん中にかかし。干し草の束がころがっている。 */
    private static void field(Put p) {
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                boolean furrow = Math.floorMod(dz, 2) == 0;
                double r = p.random.nextDouble();
                if (furrow) {
                    p.set(dx, 0, dz, r < 0.55 ? Blocks.COARSE_DIRT.defaultBlockState() : r < 0.75 ? Blocks.ROOTED_DIRT.defaultBlockState()
                            : Blocks.GRASS_BLOCK.defaultBlockState());
                    double d = p.random.nextDouble();
                    if (d < 0.18) {
                        p.soft(dx, 1, dz, Blocks.DEAD_BUSH.defaultBlockState());
                    } else if (d < 0.4) {
                        p.soft(dx, 1, dz, Blocks.GRASS.defaultBlockState());
                    }
                } else {
                    p.set(dx, 0, dz, Blocks.GRASS_BLOCK.defaultBlockState());
                    double d = p.random.nextDouble();
                    if (d < 0.45) {
                        p.soft(dx, 1, dz, Blocks.GRASS.defaultBlockState());
                    } else if (d < 0.5) {
                        p.soft(dx, 1, dz, Blocks.FERN.defaultBlockState());
                    }
                }
            }
        }
        // 囲いの柵（4割ほど倒れて、ない）
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                boolean edge = Math.abs(dx) == 10 || Math.abs(dz) == 8;
                if (!edge || p.chance(0.42)) {
                    continue;
                }
                p.set(dx, 1, dz, Blocks.OAK_FENCE.defaultBlockState());
            }
        }
        // 倒れた柵（地面に横たわる板）
        p.soft(-10, 1, 3, Blocks.OAK_SLAB.defaultBlockState());
        p.soft(4, 1, 9, Blocks.OAK_SLAB.defaultBlockState());
        // かかし
        p.set(0, 1, 0, Blocks.OAK_FENCE.defaultBlockState());
        p.set(0, 2, 0, Blocks.HAY_BLOCK.defaultBlockState());
        p.set(-1, 2, 0, Blocks.OAK_FENCE.defaultBlockState());
        p.set(1, 2, 0, Blocks.OAK_FENCE.defaultBlockState());
        p.set(0, 3, 0, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));
        // 干し草の束
        p.soft(6, 1, -5, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        p.soft(7, 1, -5, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        p.soft(-6, 1, 5, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
    }

    // ================================================================ 壊れた荷車

    /** 道ばたで傾いた荷車。車輪がひとつ外れて倒れ、樽と干し草がこぼれている。 */
    private static void cart(Put p) {
        // 荷台（3×2。右の後ろが落ちて傾く）
        p.set(-1, 1, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
        p.set(0, 1, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
        p.set(1, 1, 0, Blocks.SPRUCE_SLAB.defaultBlockState());
        p.set(-1, 1, 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        p.set(0, 1, 1, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        p.set(1, 1, 1, Blocks.SPRUCE_SLAB.defaultBlockState());
        // 荷台の囲いの板
        p.set(-1, 2, 0, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.SOUTH)
                .setValue(TrapDoorBlock.OPEN, true));
        p.set(0, 2, 0, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.SOUTH)
                .setValue(TrapDoorBlock.OPEN, true));
        // 車輪（立ったままのひとつと、外れて倒れたひとつ）
        p.set(-1, 1, -1, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.NORTH)
                .setValue(TrapDoorBlock.OPEN, true));
        p.soft(2, 1, -2, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM));
        // 引き手の棒
        p.set(-2, 1, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        p.soft(-3, 1, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        // こぼれた荷
        p.soft(1, 1, 2, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.SOUTH));
        p.soft(2, 1, 1, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        p.soft(-1, 1, 2, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        p.soft(0, 1, -2, Blocks.GRASS.defaultBlockState());
        p.soft(2, 1, 0, Blocks.FERN.defaultBlockState());
    }

    // ================================================================ 古代の白い柱

    /** 古代の白い石の円い台と、まわりの6本の柱（折れたもの・倒れたもの）。真ん中に割れた石の台。 */
    private static void pillars(Put p) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 5.3) {
                    continue;
                }
                // 台の石は、ところどころ草と苔に埋もれている
                double r = p.random.nextDouble();
                p.set(dx, 0, dz, r < 0.16 ? Blocks.GRASS_BLOCK.defaultBlockState() : r < 0.24 ? Blocks.MOSS_BLOCK.defaultBlockState()
                        : p.ancient());
            }
        }
        int[] heights = {6, 2, 4, 1, 5, 3};
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(k * 60.0 + 15.0);
            int dx = (int) Math.round(Math.sin(a) * 4.0);
            int dz = (int) Math.round(-Math.cos(a) * 4.0);
            int h = heights[k];
            for (int dy = 1; dy <= h; dy++) {
                BlockState st = dy == 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                        : dy == h && h >= 5 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState()
                        : Blocks.QUARTZ_PILLAR.defaultBlockState();
                p.set(dx, dy, dz, dy == h && h < 5 ? Blocks.DIORITE_WALL.defaultBlockState() : st);
            }
            if (h >= 4) {
                p.vine(dx + 1, 2, dz, Direction.WEST);
            }
            p.moss(dx, h + 1, dz);
        }
        // 倒れた柱（台の上に横たわる）
        for (int i = 0; i < 3; i++) {
            p.soft(-1 + i, 1, 2, Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        p.soft(3, 1, -1, Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        p.soft(3, 1, 0, Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        // 真ん中の割れた石の台
        p.set(0, 1, 0, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        p.set(0, 2, 0, Blocks.POLISHED_DIORITE_SLAB.defaultBlockState());
        p.soft(-1, 1, 0, Blocks.POLISHED_DIORITE_SLAB.defaultBlockState());
        p.soft(1, 1, -1, Blocks.DIORITE_SLAB.defaultBlockState());
        for (int i = 0; i < 4; i++) {
            p.moss(-3 + p.random.nextInt(7), 1, -3 + p.random.nextInt(7));
        }
    }

    // ================================================================ 道標

    /** 苔むした石の道標と、木の立て札（「コネリア」）。札は街へ向かう人の方を向く。 */
    private static void milestone(Put p, Site site) {
        p.set(0, 1, 0, Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
        p.set(0, 2, 0, Blocks.POLISHED_ANDESITE.defaultBlockState());
        p.set(0, 3, 0, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        p.moss(0, 4, 0);
        p.soft(-1, 1, 0, Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState());
        p.soft(0, 1, 1, Blocks.FERN.defaultBlockState());
        // 立て札（柵の上に）
        p.set(1, 1, -1, Blocks.SPRUCE_FENCE.defaultBlockState());
        BlockState sign = Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, signRotation(site));
        BlockPos at = p.at(1, 2, -1).immutable();
        p.level.setBlock(at, sign, Block.UPDATE_CLIENTS);
        p.count++;
        BlockEntity entity = p.level.getBlockEntity(at);
        if (entity instanceof SignBlockEntity board) {
            SignText text = new SignText().setMessage(1, Component.literal("コネリア"));
            board.setText(text, true);
            board.setWaxed(true);
            board.setChanged();
            p.level.sendBlockUpdated(at, sign, sign, Block.UPDATE_CLIENTS);
        }
    }

    /** 立て札の向き（街から外へ向く。外から来た人が読む）。0 が南、4 が西、8 が北、12 が東。 */
    private static int signRotation(Site site) {
        double angle = Math.toDegrees(Math.atan2(-site.x(), site.z()));
        int r = (int) Math.round(angle / 22.5);
        return Math.floorMod(r, 16);
    }

    // ================================================================ 見張り塔の跡

    /** 丸い石の塔の、崩れた根もと。奥（北）は高く残り、手前に戸口。落ちた床板と、外へこぼれたがれき。 */
    private static void watchtower(Put p) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 3.5) {
                    continue;
                }
                if (d < 2.5) {
                    // 中の床
                    p.set(dx, 0, dz, p.chance(0.6) ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
                    continue;
                }
                double a = Math.atan2(dx, -dz);
                int h = (int) Math.round(3.0 + 6.0 * Math.max(0.0, Math.cos(a)) + p.random.nextInt(2));
                boolean door = dz >= 3 && Math.abs(dx) <= 0;
                for (int dy = 1; dy <= h; dy++) {
                    if (door && dy <= 3) {
                        continue;
                    }
                    // 矢狭間（高さ5）
                    if (dy == 5 && dz <= -3 && dx == 0) {
                        continue;
                    }
                    p.set(dx, dy, dz, p.old());
                }
                if (p.chance(0.3)) {
                    p.moss(dx, h + 1, dz);
                }
            }
        }
        // 落ちた床板
        p.soft(-1, 1, -1, Blocks.SPRUCE_SLAB.defaultBlockState());
        p.soft(1, 1, 0, Blocks.SPRUCE_SLAB.defaultBlockState());
        p.soft(0, 1, 1, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        // 外へこぼれたがれき（手前の左）
        p.scatter(-5, 3, -1, 6, 8);
        p.vine(-1, 3, -4, Direction.SOUTH);
        p.vine(1, 5, -4, Direction.SOUTH);
        p.vine(-4, 2, 0, Direction.EAST);
    }

    // ================================================================ 小さな祠

    /** 石の台の上の小さな祠。屋根は半分落ち、祭壇にろうそく2本と、供えられた花。 */
    private static void shrine(Put p) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                p.set(dx, 0, dz, p.chance(0.7) ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            }
            // 手前の段
            p.set(dx, 0, 3, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        }
        // 奥の柱と壁
        for (int dy = 1; dy <= 3; dy++) {
            p.set(-2, dy, -2, Blocks.STONE_BRICK_WALL.defaultBlockState());
            p.set(2, dy, -2, dy == 3 ? Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState() : Blocks.STONE_BRICK_WALL.defaultBlockState());
        }
        for (int dx = -1; dx <= 1; dx++) {
            p.set(dx, 1, -2, Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            p.set(dx, 2, -2, dx == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
        }
        // 屋根（奥の半分だけ残る）
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= -1; dz++) {
                if (p.chance(0.72)) {
                    p.set(dx, 4, dz, Blocks.SPRUCE_SLAB.defaultBlockState());
                }
            }
        }
        p.soft(1, 1, 2, Blocks.SPRUCE_SLAB.defaultBlockState());
        p.soft(-1, 1, 3, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        // 祭壇・ろうそく・供えた花
        p.set(0, 1, -1, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        p.set(0, 2, -1, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2));
        p.soft(-1, 1, -1, Blocks.POTTED_POPPY.defaultBlockState());
        p.soft(1, 1, -1, Blocks.POTTED_AZURE_BLUET.defaultBlockState());
        p.moss(-1, 1, 1);
        p.moss(2, 1, 0);
        p.vine(-3, 2, -2, Direction.EAST);
        p.soft(-3, 1, -3, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        p.soft(3, 1, -3, Blocks.FERN.defaultBlockState());
    }
}
