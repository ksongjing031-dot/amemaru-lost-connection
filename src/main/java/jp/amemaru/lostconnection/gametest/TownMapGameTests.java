package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModPaintings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 12月22日：ギルドの街の地図（ご指示「ギルドにある塔の地図を街の地図に変更して街の地図を載せる」。ご回答：壁に大きな絵で飾る）の
 * 自動テスト（GameTest）。
 *
 * <ul>
 *   <li>絵柄 {@code amemaru:town_map} が 7×3 ブロックで登録され、ふつうの絵のアイテムでは選ばれない。絵（1ブロック128画素）と
 *       画面の地図（1ブロック2画素）と施設の一覧（{@code town_map.json}）が、同じ範囲で合っている</li>
 *   <li>ギルドの構造物：絵が1枚、1階の右奥の白樺の板の壁（7×3）の手前に西向きで掛かり、上の札が「街の地図」</li>
 *   <li>同じ形の壁に、構造物の絵のデータのまま掛けると、ゲームの5秒ごとの確かめのあとも落ちない</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownMapGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final String GUILD = "map/conelia/guild_hall";
    /** 構造物の中の、絵の真ん中のマスと、上の札のマス（tools/mapgen/build_guild.py の XZ(25, 22)、1階の床 3） */
    private static final BlockPos PAINTING_CELL = new BlockPos(30, 5, 30);
    private static final BlockPos SIGN_CELL = new BlockPos(30, 7, 30);

    private TownMapGameTests() {
    }

    /** 絵柄の登録と、絵・画面の地図・施設の一覧のそろい。 */
    @GameTest(template = EMPTY)
    public static void townMapAssets(GameTestHelper helper) {
        Optional<Holder.Reference<PaintingVariant>> holder = BuiltInRegistries.PAINTING_VARIANT.getHolder(ModPaintings.TOWN_MAP_KEY);
        check(holder.isPresent(), "街の地図の絵柄 amemaru:town_map が登録されていません");
        PaintingVariant variant = holder.get().value();
        check(variant.getWidth() == 7 * 16 && variant.getHeight() == 3 * 16,
                "街の地図の絵柄が 7×3 ブロックではありません：" + variant.getWidth() + "×" + variant.getHeight());
        check(!holder.get().is(PaintingVariantTags.PLACEABLE), "街の地図が、ふつうの絵のアイテムで選ばれる絵柄に入っています");

        int[] painting = pngSize("/assets/" + AmemaruMod.MOD_ID + "/textures/painting/town_map.png");
        check(painting[0] == 7 * 128 && painting[1] == 3 * 128,
                "街の地図の絵が 896×384（1ブロック128画素）ではありません：" + painting[0] + "×" + painting[1]);
        int[] gui = pngSize("/assets/" + AmemaruMod.MOD_ID + "/textures/gui/town_map.png");

        JsonObject data = readJson("/assets/" + AmemaruMod.MOD_ID + "/town_map.json");
        int blocksX = data.get("x1").getAsInt() - data.get("x0").getAsInt() + 1;
        int blocksZ = data.get("z1").getAsInt() - data.get("z0").getAsInt() + 1;
        check(gui[0] == blocksX * 2 && gui[1] == blocksZ * 2,
                "画面の地図の大きさ " + gui[0] + "×" + gui[1] + " が、範囲 " + blocksX + "×" + blocksZ + " ブロックの2倍ではありません");
        check(data.get("x0").getAsInt() < 0 && data.get("x1").getAsInt() > 0 && data.get("z0").getAsInt() < 0 && data.get("z1").getAsInt() > 0,
                "地図の範囲に、街の真ん中（中央広場）が入っていません");

        JsonObject lang = readJson("/assets/" + AmemaruMod.MOD_ID + "/lang/ja_jp.json");
        JsonArray places = data.getAsJsonArray("places");
        check(places != null && places.size() == 12, "地図の施設が12ではありません：" + (places == null ? 0 : places.size()));
        Set<String> ids = new HashSet<>();
        for (JsonArray list : new JsonArray[] {places, data.getAsJsonArray("gates")}) {
            check(list != null, "town_map.json に places か gates がありません");
            for (JsonElement element : list) {
                JsonObject one = element.getAsJsonObject();
                String id = one.get("id").getAsString();
                check(ids.add(id), "地図の所が重なっています：" + id);
                String key = one.get("key").getAsString();
                check(lang.has(key), "地図の所の名前がありません：" + key);
                int x = one.get("x").getAsInt();
                int z = one.get("z").getAsInt();
                check(x >= data.get("x0").getAsInt() && x <= data.get("x1").getAsInt()
                        && z >= data.get("z0").getAsInt() && z <= data.get("z1").getAsInt(), "地図の所が範囲の外です：" + id);
            }
        }
        check(ids.contains("guild") && ids.contains("plaza") && ids.contains("tower"), "地図に、ギルド・中央広場・塔の入口がありません");
        for (String key : List.of("screen.amemaru.town_map.title", "screen.amemaru.town_map.you", "screen.amemaru.town_map.outside",
                "screen.amemaru.town_map.legend", "screen.amemaru.town_map.north", "painting.amemaru.town_map.title",
                "painting.amemaru.town_map.author")) {
            check(lang.has(key), "街の地図の文がありません：" + key);
        }
        helper.succeed();
    }

    /** ギルドの構造物：絵が1枚、白樺の板の壁の手前に西向き。上の札は「街の地図」。 */
    @GameTest(template = EMPTY)
    public static void guildHangsTownMap(GameTestHelper helper) {
        CompoundTag saved = guild(helper).save(new CompoundTag());
        ListTag palette = saved.getList("palette", Tag.TAG_COMPOUND);
        Map<BlockPos, String> blocks = new HashMap<>();
        Map<BlockPos, CompoundTag> blockData = new HashMap<>();
        for (Tag tag : saved.getList("blocks", Tag.TAG_COMPOUND)) {
            CompoundTag block = (CompoundTag) tag;
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            BlockPos at = new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2));
            blocks.put(at, palette.getCompound(block.getInt("state")).getString("Name"));
            if (block.contains("nbt")) {
                blockData.put(at, block.getCompound("nbt"));
            }
        }
        CompoundTag found = null;
        int count = 0;
        for (Tag tag : saved.getList("entities", Tag.TAG_COMPOUND)) {
            CompoundTag entity = (CompoundTag) tag;
            if ("minecraft:painting".equals(entity.getCompound("nbt").getString("id"))) {
                count++;
                found = entity;
            }
        }
        check(count == 1 && found != null, "ギルドの絵が1枚ではありません：" + count);
        CompoundTag nbt = found.getCompound("nbt");
        check("amemaru:town_map".equals(nbt.getString("variant")), "ギルドの絵が街の地図ではありません：" + nbt.getString("variant"));
        check(Direction.from2DDataValue(nbt.getByte("facing")) == Direction.WEST, "ギルドの街の地図が西を向いていません");
        check(nbt.getBoolean("Invulnerable"), "ギルドの街の地図が、壊れないようになっていません");
        ListTag cell = found.getList("blockPos", Tag.TAG_INT);
        BlockPos at = new BlockPos(cell.getInt(0), cell.getInt(1), cell.getInt(2));
        check(at.equals(PAINTING_CELL), "ギルドの街の地図の場所が " + PAINTING_CELL + " ではありません：" + at);
        for (int dz = -3; dz <= 3; dz++) {
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos here = at.offset(0, dy, dz);
                check("minecraft:air".equals(blocks.getOrDefault(here, "minecraft:air")),
                        "ギルドの街の地図の掛かる所がふさがっています：" + here + " " + blocks.get(here));
                BlockPos wall = here.relative(Direction.EAST);
                check("minecraft:birch_planks".equals(blocks.get(wall)), "ギルドの街の地図の支えが白樺の板ではありません：" + wall + " " + blocks.get(wall));
            }
        }
        CompoundTag sign = blockData.get(SIGN_CELL);
        check(sign != null && blocks.getOrDefault(SIGN_CELL, "").endsWith("_wall_sign"), "街の地図の上の札がありません");
        String line = sign.getCompound("front_text").getList("messages", Tag.TAG_STRING).getString(1);
        Component text = Component.Serializer.fromJson(line);
        check(text != null && "街の地図".equals(text.getString()), "街の地図の上の札が「街の地図」ではありません：" + line);
        helper.succeed();
    }

    /**
     * 構造物の絵のデータのまま、同じ形の壁（白樺の板 7×3）に掛ける：すぐに掛かっていられて、ゲームの5秒ごとの確かめ（支えと
     * 重なり）のあとも、落ちずに残る（落ちた絵のアイテムも出ない）。
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void townMapStaysOnTheWall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int dz = -3; dz <= 3; dz++) {
            for (int dy = -1; dy <= 1; dy++) {
                level.setBlock(center.offset(0, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(center.offset(1, dy, dz), Blocks.BIRCH_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        CompoundTag nbt = null;
        for (Tag tag : guild(helper).save(new CompoundTag()).getList("entities", Tag.TAG_COMPOUND)) {
            CompoundTag entity = ((CompoundTag) tag).getCompound("nbt");
            if ("minecraft:painting".equals(entity.getString("id"))) {
                nbt = entity.copy();
            }
        }
        check(nbt != null, "ギルドの構造物に絵がありません");
        Vec3 pos = new Vec3(center.getX() + 0.96875, center.getY() + 0.5, center.getZ() + 0.5);
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(pos.x));
        list.add(DoubleTag.valueOf(pos.y));
        list.add(DoubleTag.valueOf(pos.z));
        nbt.put("Pos", list);
        nbt.putInt("TileX", center.getX());
        nbt.putInt("TileY", center.getY());
        nbt.putInt("TileZ", center.getZ());
        CompoundTag data = nbt;
        Entity made = EntityType.create(data, level).orElseThrow(() -> new GameTestAssertException("街の地図の絵を作れません"));
        made.moveTo(pos.x, pos.y, pos.z, made.getYRot(), made.getXRot());
        check(made instanceof Painting, "街の地図が絵になりません：" + made);
        Painting painting = (Painting) made;
        check(painting.getVariant().is(ModPaintings.TOWN_MAP_KEY), "掛けた絵が街の地図ではありません");
        check(painting.getDirection() == Direction.WEST && painting.getPos().equals(center),
                "掛けた絵の向きか場所が違います：" + painting.getDirection() + " " + painting.getPos());
        AABB box = painting.getBoundingBox();
        check(Math.abs(box.minZ - (center.getZ() - 3)) < 1.0E-6 && Math.abs(box.maxZ - (center.getZ() + 4)) < 1.0E-6
                        && Math.abs(box.minY - (center.getY() - 1)) < 1.0E-6 && Math.abs(box.maxY - (center.getY() + 2)) < 1.0E-6
                        && Math.abs(box.maxX - (center.getX() + 1)) < 1.0E-6,
                "掛けた絵が、7×3 の壁にぴったり重なりません：" + box);
        check(painting.survives(), "街の地図の絵が、白樺の板の壁に掛かっていられません");
        level.addFreshEntity(painting);
        // 落ちた絵のアイテムだけを数える（となりのテストの場所の品が転がってくることがあるため。12月22日の CI で、露店のテストの品を数えた）
        AABB area = box.inflate(2.0);
        int droppedBefore = paintingItems(level, area);
        helper.startSequence()
                .thenIdle(110)
                .thenExecute(() -> {
                    check(painting.isAlive(), "街の地図の絵が、5秒ごとの確かめのあとで落ちました");
                    check(paintingItems(level, area) == droppedBefore, "街の地図の絵のアイテムが落ちました");
                    painting.discard();
                    for (int dz = -3; dz <= 3; dz++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            level.setBlock(center.offset(1, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                })
                .thenSucceed();
    }

    // ================================================================ 共通

    /** その範囲に落ちている「絵」のアイテムの数 */
    private static int paintingItems(ServerLevel level, AABB area) {
        return level.getEntitiesOfClass(ItemEntity.class, area, item -> item.getItem().is(Items.PAINTING)).size();
    }

    private static StructureTemplate guild(GameTestHelper helper) {
        return helper.getLevel().getStructureManager().get(AmemaruMod.id(GUILD))
                .orElseThrow(() -> new GameTestAssertException("ギルドの構造物が見つかりません：" + GUILD));
    }

    /** PNG の幅と高さ（はじめの IHDR から） */
    private static int[] pngSize(String path) {
        try (InputStream stream = TownMapGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new GameTestAssertException(path + " が見つかりません");
            }
            DataInputStream in = new DataInputStream(stream);
            in.skipNBytes(8 + 4);
            byte[] type = in.readNBytes(4);
            check("IHDR".equals(new String(type, StandardCharsets.US_ASCII)), path + " が PNG ではありません");
            return new int[] {in.readInt(), in.readInt()};
        } catch (IOException e) {
            throw new GameTestAssertException(path + " を読めません：" + e.getMessage());
        }
    }

    private static JsonObject readJson(String path) {
        try (InputStream stream = TownMapGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new GameTestAssertException(path + " が見つかりません");
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new GameTestAssertException(path + " を読めません：" + e.getMessage());
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
