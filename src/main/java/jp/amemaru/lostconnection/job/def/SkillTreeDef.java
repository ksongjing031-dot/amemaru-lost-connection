package jp.amemaru.lostconnection.job.def;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 職業のスキルツリー（11月24日のご指示「ステータスもスキルツリーで一緒に振る形にして、すべてのスキルが取れるではなく
 * ビルドによって変化するように」。{@code data/amemaru/amemaru/skill_trees/<職業>.json}。tools/datagen/build_skill_trees.py が書き出す）。
 *
 * <p>節は5種類：{@code core}（職業の核。最初から取れている）・{@code skill}（スキル。段階はスキルの定義のとおり）・{@code stat}
 * （ステータスの小さな節。1ポイント）・{@code notable}（名前のある大きな節。%で上がるものもある。1ポイント）・{@code form}
 * （11月30日：型の節。改善計画 B-3。技の動きを変える。レベル・費用・組（同じ組からは1つだけ）・効き目と値がある。効き目は
 * {@code FormService}）。節を取れるのは、つながった（{@code links}）となりの節が取れているとき。</p>
 *
 * <p>12月13日（ご指示「スキルツリーとパッシブツリーを分ける」・ご判断「別々のポイント」）：節は {@code tree} で、スキルツリー
 * （{@code skill}：アクティブスキル・奥義・型）かパッシブツリー（{@code passive}：パッシブスキル・ステータスの節・大きな節）の
 * どちらかに入る。ツリーごとに核が1つあり、つながりは同じツリーの節どうしだけ。使うポイントもツリーごとに別。</p>
 */
public final class SkillTreeDef {
    /** 12月13日：節の入るツリー（スキルツリー・パッシブツリー）。ポイントもツリーごとに別。 */
    public enum Tree {
        SKILL("skill"),
        PASSIVE("passive");

        private final String id;

        Tree(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Tree byId(String id) {
            for (Tree tree : values()) {
                if (tree.id.equals(id)) {
                    return tree;
                }
            }
            throw new DefinitionException("節の「tree」は skill・passive のどちらかにしてください（今は " + id + "）");
        }
    }

    /** 節の種類。 */
    public enum Kind {
        CORE("core"),
        SKILL("skill"),
        STAT("stat"),
        NOTABLE("notable"),
        /** 11月30日：型の節（型・型の技・型の極み）。 */
        FORM("form");

        private final String id;

        Kind(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Kind byId(String id) {
            for (Kind kind : values()) {
                if (kind.id.equals(id)) {
                    return kind;
                }
            }
            throw new DefinitionException("節の「kind」は core・skill・stat・notable・form のどれかにしてください（今は " + id + "）");
        }
    }

    /**
     * 節。
     *
     * @param flat        上がるステータス（数）
     * @param percent     上がるステータス（%）
     * @param cost        取るのに使うポイント（ステータスの節・大きな節・型の節。スキルの節はスキルの段階の定義）
     * @param form        型の節：どの型か（型の名前。型の節でなければ空）
     * @param tier        型の節：段（0 が型・1 と 2 が型の技・3 が型の極み）
     * @param level       取れるレベル（型の節。ほかは1）
     * @param group       同じ組からは1つだけ（型の節。空なら組なし）
     * @param effect      型の節の効き目の名前（{@code FormService}）
     * @param params      効き目の値
     * @param description 型の節の説明（画面に出す）
     * @param tree        入るツリー（12月13日）
     */
    public record Node(String id, Kind kind, float x, float y, @Nullable ResourceLocation skill, boolean start, String name,
                       Map<StatType, Double> flat, Map<StatType, Double> percent, int cost, String form, int tier, int level, String group,
                       String effect, Map<String, Double> params, String description, Tree tree) {
        /** ステータスの節か（小さな節・大きな節）。 */
        public boolean isStatNode() {
            return kind == Kind.STAT || kind == Kind.NOTABLE;
        }

        /** 型の節か（11月30日）。 */
        public boolean isFormNode() {
            return kind == Kind.FORM;
        }

        /** 型の節の効き目の値（なければ {@code fallback}）。 */
        public double param(String key, double fallback) {
            Double value = params.get(key);
            return value == null ? fallback : value;
        }
    }

    /** ステータスの節・大きな節を取るのに使うポイント。 */
    public static final int STAT_NODE_COST = 1;

    private final ResourceLocation job;
    private final List<Node> nodes;
    private final Map<String, Node> byId;
    private final Map<String, List<String>> neighbors;
    private final Map<ResourceLocation, Node> bySkill;
    private final Map<String, Node> byEffect;
    private final List<String[]> links;

    private SkillTreeDef(ResourceLocation job, List<Node> nodes, List<String[]> links) {
        this.job = job;
        this.nodes = List.copyOf(nodes);
        Map<String, Node> ids = new LinkedHashMap<>();
        Map<ResourceLocation, Node> skills = new HashMap<>();
        Map<String, Node> effects = new HashMap<>();
        for (Node node : nodes) {
            ids.put(node.id(), node);
            if (node.skill() != null) {
                skills.put(node.skill(), node);
            }
            if (node.isFormNode()) {
                effects.put(node.effect(), node);
            }
        }
        this.byId = Collections.unmodifiableMap(ids);
        this.bySkill = Collections.unmodifiableMap(skills);
        this.byEffect = Collections.unmodifiableMap(effects);
        Map<String, List<String>> adj = new HashMap<>();
        for (String[] link : links) {
            adj.computeIfAbsent(link[0], k -> new ArrayList<>()).add(link[1]);
            adj.computeIfAbsent(link[1], k -> new ArrayList<>()).add(link[0]);
        }
        adj.replaceAll((k, v) -> List.copyOf(v));
        this.neighbors = Collections.unmodifiableMap(adj);
        this.links = List.copyOf(links);
    }

    /** JSON から読む（{@code job} がなければ、ファイルの名前を職業にする）。 */
    public static SkillTreeDef parse(ResourceLocation fileId, JsonObject json) {
        ResourceLocation job = json.has("job") ? Json.id(json, "job") : fileId;
        List<Node> nodes = new ArrayList<>();
        Map<String, Node> ids = new HashMap<>();
        JsonArray array = Json.array(json, "nodes");
        Map<Tree, Integer> cores = new EnumMap<>(Tree.class);
        for (int i = 0; i < array.size(); i++) {
            JsonObject o = array.get(i).getAsJsonObject();
            String where = "nodes[" + i + "]：";
            String id = Json.string(o, "id");
            Kind kind = Kind.byId(Json.string(o, "kind"));
            // 12月13日：入るツリー（書いていなければスキルツリー）
            Tree tree = Tree.byId(Json.optionalString(o, "tree", Tree.SKILL.id()));
            float x = (float) Json.doubleInRange(o, "x", -5000, 5000);
            float y = (float) Json.doubleInRange(o, "y", -5000, 5000);
            ResourceLocation skill = null;
            if (kind == Kind.SKILL) {
                skill = Json.id(o, "skill");
            }
            Map<StatType, Double> flat = stats(o, "stats", where);
            Map<StatType, Double> percent = stats(o, "percent", where);
            if (kind == Kind.STAT && flat.isEmpty()) {
                throw new DefinitionException(where + "ステータスの節（stat）に「stats」がありません");
            }
            if (kind == Kind.NOTABLE && flat.isEmpty() && percent.isEmpty()) {
                throw new DefinitionException(where + "大きな節（notable）に「stats」も「percent」もありません");
            }
            if (kind == Kind.CORE) {
                cores.merge(tree, 1, Integer::sum);
            }
            String name = Json.optionalString(o, "name", "");
            int cost = kind == Kind.STAT || kind == Kind.NOTABLE ? STAT_NODE_COST : 0;
            String form = "";
            int tier = 0;
            int level = 1;
            String group = "";
            String effect = "";
            Map<String, Double> params = Map.of();
            String description = "";
            if (kind == Kind.FORM) {
                // 11月30日：型の節（改善計画 B-3）
                if (name.isEmpty()) {
                    throw new DefinitionException(where + "型の節（form）に「name」がありません");
                }
                form = Json.string(o, "form");
                tier = Json.optionalInt(o, "tier", 0, 0, 3);
                level = Json.optionalInt(o, "level", 1, 1, 200);
                cost = Json.optionalInt(o, "cost", 1, 1, 20);
                group = Json.optionalString(o, "group", "");
                effect = Json.string(o, "effect");
                params = params(o, where);
                description = Json.optionalString(o, "description", "");
                if (description.isEmpty()) {
                    throw new DefinitionException(where + "型の節（form）に「description」がありません");
                }
                if (!flat.isEmpty() || !percent.isEmpty()) {
                    throw new DefinitionException(where + "型の節（form）は、ステータスを上げません（数値だけの節は足さない。改善計画 B-3）");
                }
            }
            Node node = new Node(id, kind, x, y, skill, Json.optionalBoolean(o, "start", false), name, flat, percent, cost, form, tier,
                    level, group, effect, params, description, tree);
            if (ids.put(id, node) != null) {
                throw new DefinitionException(where + "節の名前「" + id + "」が2つあります");
            }
            nodes.add(node);
        }
        if (!cores.containsKey(Tree.SKILL)) {
            throw new DefinitionException("職業の核（kind が core の節）がありません");
        }
        for (Map.Entry<Tree, Integer> entry : cores.entrySet()) {
            if (entry.getValue() > 1) {
                throw new DefinitionException(entry.getKey().id() + " のツリーに、核（kind が core の節）が2つあります");
            }
        }
        for (Node node : nodes) {
            if (!cores.containsKey(node.tree())) {
                throw new DefinitionException("節「" + node.id() + "」の入る " + node.tree().id() + " のツリーに、核がありません");
            }
            if (node.isFormNode() && node.tree() != Tree.SKILL) {
                throw new DefinitionException("型の節「" + node.id() + "」は、スキルツリーに入れてください");
            }
            if (node.isStatNode() && node.tree() != Tree.PASSIVE && cores.containsKey(Tree.PASSIVE)) {
                throw new DefinitionException("ステータスの節「" + node.id() + "」は、パッシブツリーに入れてください");
            }
        }
        Map<String, String> effects = new HashMap<>();
        for (Node node : nodes) {
            if (node.isFormNode() && effects.put(node.effect(), node.id()) != null) {
                throw new DefinitionException("型の節の効き目「" + node.effect() + "」が2つあります（" + effects.get(node.effect()) + "）");
            }
        }
        List<String[]> links = new ArrayList<>();
        JsonArray linkArray = Json.array(json, "links");
        for (int i = 0; i < linkArray.size(); i++) {
            JsonArray pair = linkArray.get(i).getAsJsonArray();
            if (pair.size() != 2) {
                throw new DefinitionException("links[" + i + "]：つながりは2つの節の名前にしてください");
            }
            String a = pair.get(0).getAsString();
            String b = pair.get(1).getAsString();
            if (!ids.containsKey(a) || !ids.containsKey(b)) {
                throw new DefinitionException("links[" + i + "]：ない節「" + (ids.containsKey(a) ? b : a) + "」につないでいます");
            }
            if (ids.get(a).tree() != ids.get(b).tree()) {
                throw new DefinitionException("links[" + i + "]：ちがうツリーの節「" + a + "」と「" + b + "」をつないでいます");
            }
            links.add(new String[]{a, b});
        }
        return new SkillTreeDef(job, nodes, links);
    }

    /** 型の節の効き目の値（数だけ）。 */
    private static Map<String, Double> params(JsonObject o, String where) {
        if (!o.has("params")) {
            return Map.of();
        }
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : o.getAsJsonObject("params").entrySet()) {
            out.put(entry.getKey(), Json.asNumber(entry.getValue(), where + "params." + entry.getKey()));
        }
        return Collections.unmodifiableMap(out);
    }

    private static Map<StatType, Double> stats(JsonObject o, String key, String where) {
        if (!o.has(key)) {
            return Map.of();
        }
        Map<StatType, Double> out = new EnumMap<>(StatType.class);
        for (Map.Entry<String, JsonElement> entry : o.getAsJsonObject(key).entrySet()) {
            StatType type = StatType.byId(entry.getKey()).orElse(null);
            if (type == null) {
                throw new DefinitionException(where + "「" + key + "」に、ないステータス「" + entry.getKey() + "」があります");
            }
            double value = entry.getValue().getAsDouble();
            if (value <= 0 || value > 1000) {
                throw new DefinitionException(where + "「" + key + "." + entry.getKey() + "」は0より大きく1000以下にしてください");
            }
            out.put(type, value);
        }
        return Collections.unmodifiableMap(out);
    }

    public ResourceLocation job() {
        return job;
    }

    public List<Node> nodes() {
        return nodes;
    }

    public List<String[]> links() {
        return links;
    }

    @Nullable
    public Node node(String id) {
        return byId.get(id);
    }

    /** そのスキルの節（ツリーにないスキルなら null）。 */
    @Nullable
    public Node nodeOf(ResourceLocation skill) {
        return bySkill.get(skill);
    }

    /** その効き目の型の節（11月30日。なければ null）。 */
    @Nullable
    public Node formNode(String effect) {
        return byEffect.get(effect);
    }

    /** 同じ組のほかの節（型の節。組がなければ空）。 */
    public List<Node> groupMates(Node node) {
        if (node.group().isEmpty()) {
            return List.of();
        }
        List<Node> out = new ArrayList<>();
        for (Node other : nodes) {
            if (other != node && other.isFormNode() && other.group().equals(node.group())) {
                out.add(other);
            }
        }
        return out;
    }

    /** となりの節の名前。 */
    public List<String> neighbors(String id) {
        return neighbors.getOrDefault(id, List.of());
    }

    /** 職業の核（スキルツリーの核）。 */
    public Node core() {
        return core(Tree.SKILL);
    }

    /** そのツリーの核（12月13日。パッシブツリーがなければ、スキルツリーの核）。 */
    public Node core(Tree tree) {
        Node fallback = null;
        for (Node node : nodes) {
            if (node.kind() == Kind.CORE) {
                if (node.tree() == tree) {
                    return node;
                }
                fallback = fallback == null ? node : fallback;
            }
        }
        if (fallback == null) {
            throw new IllegalStateException("core");
        }
        return fallback;
    }

    /** パッシブツリーがあるか（12月13日。ない古い定義は、すべてスキルツリー）。 */
    public boolean hasPassiveTree() {
        for (Node node : nodes) {
            if (node.kind() == Kind.CORE && node.tree() == Tree.PASSIVE) {
                return true;
            }
        }
        return false;
    }
}
