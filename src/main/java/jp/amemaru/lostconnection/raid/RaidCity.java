package jp.amemaru.lostconnection.raid;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.DefinitionLoader;
import jp.amemaru.lostconnection.core.data.Json;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * 街の襲撃で使う、コネリアの街の場所（データパックの {@code raid_city/conelia.json}。11月30日【補完】。
 * {@code tools/mapgen/raid_points.py} が街の構造物から書き出す。手で直さない）。座標はすべて中央広場の真ん中（大結晶の場所。
 * 道のブロックの高さ）から。
 *
 * <ul>
 *   <li>{@code crystal}：大結晶の真ん中と、敵が大結晶を削る距離（{@code reach}）</li>
 *   <li>{@code nodes}・{@code edges}：道の要の点（足もとの高さ）と、まっすぐ歩いて行ける点どうしのつながり。敵はこの道筋を歩く</li>
 *   <li>{@code pillars}：結界の柱（8本）。真ん中・頭（シーランタン）の高さ・敵が柱を叩く所（{@code hit}）・いちばん近い道の点・
 *       点から叩く所までの曲がり角（{@code route}）</li>
 *   <li>{@code lamps}：古代の結晶灯。頭の場所・灯が消えているときに敵が入り込む所（{@code spawn}）・いちばん近い道の点・
 *       そこまでの曲がり角・ある所（道や広場の名前）</li>
 *   <li>{@code boxes}：前線の箱と補給所（{@code depot}）を置く所。{@code outside}：外の軍勢が現れる所（北門の外の塔前広場）。
 *       {@code plaza_barrier}：輝き段階2から結界が届く塔前広場の範囲</li>
 * </ul>
 */
public final class RaidCity {
    public static final ResourceLocation DEFAULT_ID = AmemaruMod.id("conelia");
    private static final DefinitionLoader<RaidCity> LOADER = new DefinitionLoader<>("raid_city", RaidCity::parse);

    public record Pillar(String id, String name, int x, int z, int headY, BlockPos hit, String node, List<BlockPos> route) {
        /** 頭（シーランタン）の場所（中央広場の真ん中から）。 */
        public BlockPos head() {
            return new BlockPos(x, headY, z);
        }
    }

    public record Lamp(int index, BlockPos head, BlockPos spawn, String node, List<BlockPos> route, String area) {
    }

    public record Box(String id, String name, BlockPos pos, boolean depot) {
    }

    private final ResourceLocation id;
    private final Vec3 crystal;
    private final double crystalReach;
    private final Map<String, BlockPos> nodes;
    private final Map<String, List<String>> links;
    private final List<Pillar> pillars;
    private final List<Lamp> lamps;
    private final List<Box> boxes;
    private final List<BlockPos> outside;
    private final int[] plazaBarrier;

    private RaidCity(ResourceLocation id, Vec3 crystal, double crystalReach, Map<String, BlockPos> nodes, Map<String, List<String>> links,
                     List<Pillar> pillars, List<Lamp> lamps, List<Box> boxes, List<BlockPos> outside, int[] plazaBarrier) {
        this.id = id;
        this.crystal = crystal;
        this.crystalReach = crystalReach;
        this.nodes = nodes;
        this.links = links;
        this.pillars = pillars;
        this.lamps = lamps;
        this.boxes = boxes;
        this.outside = outside;
        this.plazaBarrier = plazaBarrier;
    }

    public static DefinitionLoader<RaidCity> loader() {
        return LOADER;
    }

    /** コネリアの場所（読めていなければ null）。 */
    @Nullable
    public static RaidCity current() {
        return LOADER.get(DEFAULT_ID).orElse(null);
    }

    public ResourceLocation id() {
        return id;
    }

    public Vec3 crystal() {
        return crystal;
    }

    public double crystalReach() {
        return crystalReach;
    }

    public Map<String, BlockPos> nodes() {
        return nodes;
    }

    public List<Pillar> pillars() {
        return pillars;
    }

    @Nullable
    public Pillar pillar(String pillarId) {
        for (Pillar p : pillars) {
            if (p.id().equals(pillarId)) {
                return p;
            }
        }
        return null;
    }

    public List<Lamp> lamps() {
        return lamps;
    }

    public List<Box> boxes() {
        return boxes;
    }

    public List<BlockPos> outside() {
        return outside;
    }

    /** 塔前広場（結界が段階2から届く所）の中か（中央広場の真ん中からの位置）。 */
    public boolean inPlazaBarrier(double x, double z) {
        return x >= plazaBarrier[0] && x <= plazaBarrier[1] + 1 && z >= plazaBarrier[2] && z <= plazaBarrier[3] + 1;
    }

    /** いちばん近い道の点（中央広場の真ん中からの位置で）。 */
    public String nearestNode(Vec3 local) {
        String best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Map.Entry<String, BlockPos> e : nodes.entrySet()) {
            double d = Vec3.atBottomCenterOf(e.getValue()).distanceToSqr(local);
            if (d < bestDistance) {
                bestDistance = d;
                best = e.getKey();
            }
        }
        return best;
    }

    /** 道の点から点への、いちばん短い道筋（点の名前の並び。始めの点を含む。行けなければ空）。 */
    public List<String> path(String from, String to) {
        if (!nodes.containsKey(from) || !nodes.containsKey(to)) {
            return List.of();
        }
        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        PriorityQueue<Map.Entry<String, Double>> queue = new PriorityQueue<>(Map.Entry.comparingByValue());
        dist.put(from, 0.0);
        queue.add(Map.entry(from, 0.0));
        while (!queue.isEmpty()) {
            Map.Entry<String, Double> top = queue.poll();
            String at = top.getKey();
            if (top.getValue() > dist.getOrDefault(at, Double.MAX_VALUE)) {
                continue;
            }
            if (at.equals(to)) {
                break;
            }
            for (String next : links.getOrDefault(at, List.of())) {
                double d = top.getValue() + Math.sqrt(nodes.get(at).distSqr(nodes.get(next)));
                if (d < dist.getOrDefault(next, Double.MAX_VALUE)) {
                    dist.put(next, d);
                    prev.put(next, at);
                    queue.add(Map.entry(next, d));
                }
            }
        }
        if (!dist.containsKey(to)) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String at = to; at != null; at = prev.get(at)) {
            out.add(at);
        }
        Collections.reverse(out);
        return out;
    }

    /** 道のりの長さ（行けなければ大きな数）。 */
    public double pathLength(String from, String to) {
        List<String> path = path(from, to);
        if (path.isEmpty()) {
            return Double.MAX_VALUE;
        }
        double sum = 0.0;
        for (int i = 1; i < path.size(); i++) {
            sum += Math.sqrt(nodes.get(path.get(i - 1)).distSqr(nodes.get(path.get(i))));
        }
        return sum;
    }

    /** 大結晶のまわりの、敵が大結晶を削る所（道の点 crystal_*）のうち、点 {@code from} から近いもの。 */
    public String crystalNode(String from) {
        String best = "crystal_n";
        double bestLength = Double.MAX_VALUE;
        for (String key : List.of("crystal_n", "crystal_e", "crystal_s", "crystal_w")) {
            double length = pathLength(from, key);
            if (length < bestLength) {
                bestLength = length;
                best = key;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- 読む

    public static RaidCity parse(ResourceLocation id, JsonObject json) {
        JsonObject crystalJson = Json.object(json, "crystal");
        Vec3 crystal = new Vec3(Json.number(crystalJson, "x"), Json.number(crystalJson, "y"), Json.number(crystalJson, "z"));
        double reach = Json.optionalDouble(crystalJson, "reach", 10.0, 1.0, 64.0);
        Map<String, BlockPos> nodes = new LinkedHashMap<>();
        JsonObject nodeJson = Json.object(json, "nodes");
        for (Map.Entry<String, JsonElement> e : nodeJson.entrySet()) {
            nodes.put(e.getKey(), pos(e.getValue(), "nodes." + e.getKey()));
        }
        Map<String, List<String>> links = new HashMap<>();
        JsonArray edges = Json.array(json, "edges");
        for (int i = 0; i < edges.size(); i++) {
            JsonArray pair = edges.get(i).getAsJsonArray();
            String a = pair.get(0).getAsString();
            String b = pair.get(1).getAsString();
            if (!nodes.containsKey(a) || !nodes.containsKey(b)) {
                throw new DefinitionException("「edges」の " + a + " → " + b + " に、ない点があります");
            }
            links.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
            links.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
        }
        List<Pillar> pillars = new ArrayList<>();
        JsonArray pillarJson = Json.array(json, "pillars");
        for (int i = 0; i < pillarJson.size(); i++) {
            JsonObject one = Json.asObject(pillarJson.get(i), "pillars[" + i + "]");
            String node = Json.string(one, "node");
            if (!nodes.containsKey(node)) {
                throw new DefinitionException("柱「" + Json.string(one, "id") + "」の道の点「" + node + "」がありません");
            }
            pillars.add(new Pillar(Json.string(one, "id"), Json.string(one, "name"), (int) Json.number(one, "x"), (int) Json.number(one, "z"),
                    Json.optionalInt(one, "head_y", 8, 1, 32), pos(one.get("hit"), "pillars.hit"), node, route(one, "pillars.route")));
        }
        List<Lamp> lamps = new ArrayList<>();
        JsonArray lampJson = Json.array(json, "lamps");
        for (int i = 0; i < lampJson.size(); i++) {
            JsonObject one = Json.asObject(lampJson.get(i), "lamps[" + i + "]");
            String node = Json.string(one, "node");
            if (!nodes.containsKey(node)) {
                throw new DefinitionException("結晶灯 " + i + " の道の点「" + node + "」がありません");
            }
            lamps.add(new Lamp(i, pos(one.get("head"), "lamps.head"), pos(one.get("spawn"), "lamps.spawn"), node, route(one, "lamps.route"),
                    Json.optionalString(one, "area", "")));
        }
        List<Box> boxes = new ArrayList<>();
        JsonArray boxJson = Json.array(json, "boxes");
        for (int i = 0; i < boxJson.size(); i++) {
            JsonObject one = Json.asObject(boxJson.get(i), "boxes[" + i + "]");
            boxes.add(new Box(Json.string(one, "id"), Json.string(one, "name"), pos(one.get("pos"), "boxes.pos"),
                    Json.optionalBoolean(one, "depot", false)));
        }
        List<BlockPos> outside = new ArrayList<>();
        JsonArray outsideJson = Json.array(json, "outside");
        for (int i = 0; i < outsideJson.size(); i++) {
            outside.add(pos(outsideJson.get(i), "outside"));
        }
        if (pillars.isEmpty() || lamps.isEmpty() || outside.isEmpty() || boxes.stream().noneMatch(Box::depot)) {
            throw new DefinitionException("柱・結晶灯・外の軍勢の場所・補給所が要ります");
        }
        JsonObject plaza = Json.object(json, "plaza_barrier");
        int[] plazaBarrier = {(int) Json.number(plaza, "min_x"), (int) Json.number(plaza, "max_x"), (int) Json.number(plaza, "min_z"),
                (int) Json.number(plaza, "max_z")};
        return new RaidCity(id, crystal, reach, Collections.unmodifiableMap(nodes), links, List.copyOf(pillars), List.copyOf(lamps),
                List.copyOf(boxes), List.copyOf(outside), plazaBarrier);
    }

    private static List<BlockPos> route(JsonObject one, String name) {
        List<BlockPos> out = new ArrayList<>();
        JsonArray array = Json.optionalArray(one, "route");
        for (int i = 0; i < array.size(); i++) {
            out.add(pos(array.get(i), name));
        }
        return List.copyOf(out);
    }

    private static BlockPos pos(@Nullable JsonElement element, String name) {
        if (element == null || !element.isJsonArray() || element.getAsJsonArray().size() != 3) {
            throw new DefinitionException("「" + name + "」は [x, y, z] にしてください");
        }
        JsonArray a = element.getAsJsonArray();
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }
}
