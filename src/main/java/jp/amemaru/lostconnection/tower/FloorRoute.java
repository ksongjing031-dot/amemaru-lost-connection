package jp.amemaru.lostconnection.tower;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 道中の仕組み（11月30日のご指示「ゲーム体験改善・冒険システム・戦闘システム再設計」の追加指示書 4章「冒険と探索」。
 * 改善計画 Stage B-2・B-6【提案】）。どれも無くてよい（1階・2階が使う。ほかの階は今のまま）。座標は {@link FloorDef} と同じく、
 * 階の (0, 0, 0) から。
 *
 * <ul>
 *   <li>{@code hide_in_grass}：背の高い草むら（tall_grass・large_fern）の中にいる人に、敵が自分から気づく距離の倍率
 *       （1.0 なら変わらない）。叩かれたとき・仲間を呼ばれたときは、今までどおり気づく</li>
 *   <li>{@code rest_spots}：休み処（1階の「道標のたき火」）。{@code radius} の中では、打たれてから {@link #REST_QUIET_SECONDS} 秒で
 *       戦いの外の回復が始まり（ふつうは8秒）、回復が {@link #REST_REGEN} 倍になり、悪い状態（毒・鈍足など）がほどける</li>
 *   <li>{@code tablets}：2つ目からの石板（近づくと一度だけ、右クリックで何度でも読める。同じ階・同じ名前の古代記録を記録帳に残す。
 *       1つ目は今までどおり {@code tablet}）</li>
 *   <li>{@code rescues}：救助のできごと（1階ははぐれたツノモフの子、2階は帰り道を忘れた子ギツネを、柵 {@code pen} まで連れ帰る）。どこに出るか（{@code spots}）は
 *       進行日で決まる（同じ日は誰にも同じ）。ごほうびは人ごとに1日1回</li>
 *   <li>{@code chases}：追跡のできごと（光を帯びた狼・2階の灯を運ぶ迷い灯・3階の鍵をくわえた水門ネズミが、人に気づくと巣 {@code den} へ逃げる。巣に着く前に倒すと、おまけ）。
 *       出る所は進行日で決まる。ごほうびは人ごとに1日1回</li>
 *   <li>{@code timed}：時間つきのできごと（11月30日。3階から）。水が戻る前に、水を引いた通路の端から端へ抜ける</li>
 *   <li>{@code defenses}：防衛のできごと（11月30日。4階から）。祭壇を右クリックすると、決まった秒数のあいだ敵が祭壇へ押し寄せる。
 *       祭壇が持ちこたえると、まわりの人にごほうび</li>
 *   <li>{@code fragments}：散らばったかけら（11月30日。4階の「欠けた壁画」から）。近づくと拾い（人ごと）、すべてそろえて額の前に立つと、
 *       全文が読めて古代記録に残る。追跡のできごとの {@code fragment} で、捕まえたときに渡すかけらもある</li>
 *   <li>{@code alarms}：警報の区画（11月30日。5階の「監視の大眼に見つかると警報」から）。区画の中で監視眼に見つかると、警報が鳴って
 *       敵が駆けつける（回避の区画）</li>
 *   <li>{@code scatter}：群れが散る（11月30日。6階の「霜狼の群れ長を倒すと群れが散る」から）。名のある魔物 {@code guardian} が倒れると、
 *       階の {@code enemy} が逃げ去り、{@code seconds} 秒の間、その敵の湧く所から出ない</li>
 * </ul>
 */
public record FloorRoute(double hideInGrass, List<RestSpot> restSpots, List<FloorDef.Tablet> tablets, List<Rescue> rescues,
                         List<Chase> chases, List<Timed> timed, List<Defense> defenses, @javax.annotation.Nullable Fragments fragments,
                         List<Alarm> alarms, @javax.annotation.Nullable Scatter scatter) {
    /** 休み処：打たれてから、この秒で戦いの外の回復が始まる（ふつうは config の outOfCombatSeconds＝8秒）。 */
    public static final int REST_QUIET_SECONDS = 3;
    /** 休み処：戦いの外の回復の倍率。 */
    public static final double REST_REGEN = 2.0;

    public static final FloorRoute NONE = new FloorRoute(1.0, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), null, List.of(),
            null);

    /** 休み処。 */
    public record RestSpot(String id, String name, BlockPos pos, double radius) {
    }

    /** できごとのごほうびの品。 */
    public record Reward(ResourceLocation item, int count) {
    }

    /**
     * 救助のできごと。{@code enemy} の種類で {@code variant} の定義の子が、今日の {@code spots} の1つに出る（人が {@code activation}
     * より近づいたとき）。右クリックするとついてきて、柵 {@code pen} の中に入ると、連れてきた人とそばの仲間にごほうび。
     * {@code hint}：ついてき始めたときに出す、柵のある方の手がかり。
     * {@code follow}・{@code home}（11月30日。2階の子ギツネから【提案】）：ついてき始めたとき・柵に着いたときのことば
     * （{@code %s} に名前）。ないときは1階のツノモフの子のことば。子は {@link jp.amemaru.lostconnection.enemy.RescueKid}。
     */
    public record Rescue(String id, String name, ResourceLocation enemy, ResourceLocation variant, List<BlockPos> spots, AABB pen,
                         double activation, int respawnSeconds, int exp, List<Reward> items, String hint, String clue,
                         String follow, String home) {
    }

    /**
     * 追跡のできごと。{@code enemy} の種類で {@code variant} の定義の狼が、今日の {@code spots} の1つに出る（人が {@code activation}
     * より近づいたとき）。人が {@code notice} より近づくと、巣 {@code den} へ逃げる（ときどき息を切らして止まる）。巣に着くと消え、
     * {@code respawn_seconds} 秒のあとにまた出る。巣に着く前に倒すと、倒した人とそばの仲間におまけ。
     * {@code escaped}・{@code caught}（11月30日。2階の「灯を盗んだ迷い灯」から【提案】）：巣に逃げこまれたとき・追いついたときの
     * ことば（{@code %s} に名前）。ないときは1階の狼のことば。逃げる敵は {@link jp.amemaru.lostconnection.enemy.DenRunner}。
     */
    public record Chase(String id, String name, ResourceLocation enemy, ResourceLocation variant, List<BlockPos> spots, BlockPos den,
                        double activation, double notice, int respawnSeconds, int exp, List<Reward> items, String escaped, String caught,
                        int fragment) {
    }

    /**
     * 時間つきのできごと（11月30日。3階の「点検路を抜ける」【提案】）。ひとりで回せる、決まった秒数で閉じる水門 {@code gate} が
     * 開いている間に、{@code ends} の片方の端から入り、水が戻る前にもう片方の端に着くと、ごほうび（人ごとに1日1回）。
     * {@code start}・{@code done}・{@code failed}：走りだしたとき（{@code %s} に残りの秒）・着いたとき・水が戻ったときのことば。
     */
    public record Timed(String id, String name, String gate, List<AABB> ends, int exp, List<Reward> items, String start, String done,
                        String failed) {
    }

    /**
     * 防衛のできごと（11月30日。4階の「結晶の祭壇の守り」【提案】）。{@code altar} を右クリックすると始まり、{@code seconds} 秒のあいだ、
     * {@code waves} の敵が {@code spawns} から祭壇へ押し寄せる。祭壇のそば（{@code reach}）にいる敵の数だけ、毎秒 {@code wear} ずつ
     * 祭壇がすり減る（はじめは {@code hp}）。持ちこたえると、そば（{@code radius}）の人にごほうび（人ごとに1日1回）。
     * {@code offering}：始めるときに手に持っていると1つ使い、ごほうびが倍になる品（道具を使うか残すか）。
     */
    public record Defense(String id, String name, BlockPos altar, double radius, double reach, int seconds, double hp, double wear,
                          List<Wave> waves, List<BlockPos> spawns, int exp, List<Reward> items, @javax.annotation.Nullable ResourceLocation offering,
                          int cooldownSeconds, String start, String done, String failed) {
    }

    /** 防衛の敵の組：始まってから {@code at} 秒で、{@code enemy} を {@code count} 体（ひとりのときは半分）。 */
    public record Wave(int at, ResourceLocation enemy, int count) {
    }

    /**
     * 散らばったかけら（11月30日。4階の「欠けた壁画」【提案】）。{@code pieces} のかけらに近づくと拾う（人ごと。進行日が変わっても
     * 消えない）。場所のないかけら（{@code pos} なし）は、追跡のできごと（{@code chases[].fragment}）で捕まえたときにもらえる。
     * すべてそろえて額 {@code frame} の前に立つと、全文（かけらの文をつないだもの）が {@code title} として読め、古代記録に残る。
     */
    public record Fragments(String title, BlockPos frame, List<Piece> pieces) {
    }

    /** かけら1つ（{@code pos} は null のとき、できごとでもらう）。 */
    public record Piece(@javax.annotation.Nullable BlockPos pos, String text) {
    }

    /**
     * 警報の区画（11月30日。5階【提案】）。{@code box} の中にいる人が、{@code by} の敵（敵の定義のID。空ならどの監視眼でも）に見て
     * 見つけられると、警報が鳴り、見つかった人にいちばん近い {@code points} か所の {@code spawns} に {@code enemy} が {@code count} 体ずつ
     * 駆けつけて、その人を狙う。同じ区画は {@code cooldown_seconds} 秒に1度だけ。{@code text} は知らせのことば（%s は見つかった人）。
     */
    public record Alarm(String id, String name, AABB box, ResourceLocation enemy, int count, List<BlockPos> spawns, int cooldownSeconds,
                        List<ResourceLocation> by, int points, String text) {
    }

    /** 群れが散る（11月30日。6階【提案】）。{@code text} は知らせのことば。 */
    public record Scatter(String guardian, ResourceLocation enemy, int seconds, String text) {
    }

    public boolean active() {
        return hideInGrass < 1.0 || !restSpots.isEmpty() || !tablets.isEmpty() || !rescues.isEmpty() || !chases.isEmpty()
                || !timed.isEmpty() || !defenses.isEmpty() || fragments != null || !alarms.isEmpty() || scatter != null;
    }

    /** 進行日で選ぶ（同じ日・同じ階・同じ名前なら、いつでも誰にも同じ）。{@code size} が 0 なら 0。 */
    public static int dayIndex(int day, int floor, String id, int size) {
        if (size <= 1) {
            return 0;
        }
        long seed = day * 1_000_003L + floor * 7_919L + id.hashCode() * 31L;
        return new Random(seed).nextInt(size);
    }

    /** 今日の救助の場所。 */
    public static BlockPos spotFor(Rescue rescue, int day, int floor) {
        return rescue.spots().get(dayIndex(day, floor, rescue.id(), rescue.spots().size()));
    }

    /** 今日の追跡の場所。 */
    public static BlockPos spotFor(Chase chase, int day, int floor) {
        return chase.spots().get(dayIndex(day, floor, chase.id(), chase.spots().size()));
    }

    public static FloorRoute parse(JsonObject floorJson) {
        JsonObject json = Json.optionalObject(floorJson, "route");
        if (json == null) {
            return NONE;
        }
        double hide = Json.optionalDouble(json, "hide_in_grass", 1.0, 0.1, 1.0);
        List<RestSpot> rests = new ArrayList<>();
        JsonArray restArray = Json.optionalArray(json, "rest_spots");
        for (int i = 0; i < restArray.size(); i++) {
            JsonObject r = Json.asObject(restArray.get(i), "rest_spots");
            rests.add(new RestSpot(Json.string(r, "id"), Json.string(r, "name"), FloorDef.blockPos(Json.array(r, "pos"), "rest_spots.pos"),
                    Json.optionalDouble(r, "radius", 5.0, 1.0, 32.0)));
        }
        List<FloorDef.Tablet> tablets = new ArrayList<>();
        JsonArray tabletArray = Json.optionalArray(json, "tablets");
        for (int i = 0; i < tabletArray.size(); i++) {
            JsonObject t = Json.asObject(tabletArray.get(i), "tablets");
            tablets.add(new FloorDef.Tablet(FloorDef.blockPos(Json.array(t, "pos"), "tablets.pos"), Json.string(t, "title"),
                    Json.string(t, "text")));
        }
        List<Rescue> rescues = new ArrayList<>();
        JsonArray rescueArray = Json.optionalArray(json, "rescues");
        for (int i = 0; i < rescueArray.size(); i++) {
            JsonObject r = Json.asObject(rescueArray.get(i), "rescues");
            rescues.add(new Rescue(Json.string(r, "id"), Json.string(r, "name"), Json.id(r, "enemy"), Json.id(r, "variant"),
                    spots(r, "rescues"), box(Json.array(r, "pen"), "rescues.pen"), Json.optionalDouble(r, "activation", 40.0, 8.0, 256.0),
                    Json.optionalInt(r, "respawn_seconds", 180, 5, 86_400), Json.optionalInt(r, "exp", 0, 0, 1_000_000),
                    rewards(r, "rescues"), Json.optionalString(r, "hint", ""), Json.optionalString(r, "clue", ""),
                    Json.optionalString(r, "follow", ""), Json.optionalString(r, "home", "")));
        }
        List<Chase> chases = new ArrayList<>();
        JsonArray chaseArray = Json.optionalArray(json, "chases");
        for (int i = 0; i < chaseArray.size(); i++) {
            JsonObject c = Json.asObject(chaseArray.get(i), "chases");
            chases.add(new Chase(Json.string(c, "id"), Json.string(c, "name"), Json.id(c, "enemy"), Json.id(c, "variant"),
                    spots(c, "chases"), FloorDef.blockPos(Json.array(c, "den"), "chases.den"),
                    Json.optionalDouble(c, "activation", 40.0, 8.0, 256.0), Json.optionalDouble(c, "notice", 14.0, 2.0, 64.0),
                    Json.optionalInt(c, "respawn_seconds", 240, 5, 86_400), Json.optionalInt(c, "exp", 0, 0, 1_000_000), rewards(c, "chases"),
                    Json.optionalString(c, "escaped", ""), Json.optionalString(c, "caught", ""), Json.optionalInt(c, "fragment", -1, -1, 64)));
        }
        List<Timed> timed = new ArrayList<>();
        JsonArray timedArray = Json.optionalArray(json, "timed");
        for (int i = 0; i < timedArray.size(); i++) {
            JsonObject t = Json.asObject(timedArray.get(i), "timed");
            JsonArray endArray = Json.array(t, "ends");
            if (endArray.size() != 2) {
                throw new DefinitionException("「timed.ends」は、両はしの箱2つにしてください");
            }
            List<AABB> ends = new ArrayList<>();
            for (int k = 0; k < 2; k++) {
                ends.add(box(endArray.get(k).getAsJsonArray(), "timed.ends"));
            }
            timed.add(new Timed(Json.string(t, "id"), Json.string(t, "name"), Json.string(t, "gate"), List.copyOf(ends),
                    Json.optionalInt(t, "exp", 0, 0, 1_000_000), rewards(t, "timed"), Json.optionalString(t, "start", ""),
                    Json.optionalString(t, "done", ""), Json.optionalString(t, "failed", "")));
        }
        List<Defense> defenses = new ArrayList<>();
        JsonArray defenseArray = Json.optionalArray(json, "defenses");
        for (int i = 0; i < defenseArray.size(); i++) {
            JsonObject d = Json.asObject(defenseArray.get(i), "defenses");
            List<Wave> waves = new ArrayList<>();
            JsonArray waveArray = Json.array(d, "waves");
            for (int k = 0; k < waveArray.size(); k++) {
                JsonObject w = Json.asObject(waveArray.get(k), "defenses.waves");
                waves.add(new Wave(Json.optionalInt(w, "at", 0, 0, 3600), Json.id(w, "enemy"), Json.optionalInt(w, "count", 1, 1, 16)));
            }
            if (waves.isEmpty()) {
                throw new DefinitionException("「defenses.waves」が空です（敵の組を1つ以上）");
            }
            List<BlockPos> spawnPoints = new ArrayList<>();
            JsonArray spawnArray = Json.array(d, "spawns");
            for (int k = 0; k < spawnArray.size(); k++) {
                spawnPoints.add(FloorDef.blockPos(spawnArray.get(k).getAsJsonArray(), "defenses.spawns"));
            }
            if (spawnPoints.isEmpty()) {
                throw new DefinitionException("「defenses.spawns」が空です（敵の出る所を1つ以上）");
            }
            defenses.add(new Defense(Json.string(d, "id"), Json.string(d, "name"), FloorDef.blockPos(Json.array(d, "altar"), "defenses.altar"),
                    Json.optionalDouble(d, "radius", 24.0, 4.0, 128.0), Json.optionalDouble(d, "reach", 8.0, 1.0, 32.0),
                    Json.optionalInt(d, "seconds", 60, 10, 900), Json.optionalDouble(d, "hp", 100.0, 1.0, 100_000.0),
                    Json.optionalDouble(d, "wear", 2.0, 0.0, 1000.0), List.copyOf(waves), List.copyOf(spawnPoints),
                    Json.optionalInt(d, "exp", 0, 0, 1_000_000), rewards(d, "defenses"),
                    d.has("offering") ? Json.id(d, "offering") : null, Json.optionalInt(d, "cooldown_seconds", 30, 0, 3600),
                    Json.optionalString(d, "start", ""), Json.optionalString(d, "done", ""), Json.optionalString(d, "failed", "")));
        }
        Fragments fragments = null;
        JsonObject f = Json.optionalObject(json, "fragments");
        if (f != null) {
            List<Piece> pieces = new ArrayList<>();
            JsonArray pieceArray = Json.array(f, "pieces");
            for (int k = 0; k < pieceArray.size(); k++) {
                JsonObject p = Json.asObject(pieceArray.get(k), "fragments.pieces");
                pieces.add(new Piece(p.has("pos") ? FloorDef.blockPos(Json.array(p, "pos"), "fragments.pieces.pos") : null, Json.string(p, "text")));
            }
            if (pieces.isEmpty()) {
                throw new DefinitionException("「fragments.pieces」が空です（かけらを1つ以上）");
            }
            fragments = new Fragments(Json.string(f, "title"), FloorDef.blockPos(Json.array(f, "frame"), "fragments.frame"), List.copyOf(pieces));
        }
        for (Chase chase : chases) {
            if (chase.fragment() >= 0 && (fragments == null || chase.fragment() >= fragments.pieces().size()
                    || fragments.pieces().get(chase.fragment()).pos() != null)) {
                throw new DefinitionException("追跡のできごと " + chase.id() + " の「fragment」が、場所のないかけらを指していません");
            }
        }
        List<Alarm> alarms = new ArrayList<>();
        JsonArray alarmArray = Json.optionalArray(json, "alarms");
        for (int i = 0; i < alarmArray.size(); i++) {
            JsonObject a = Json.asObject(alarmArray.get(i), "alarms");
            List<BlockPos> points = new ArrayList<>();
            JsonArray pointArray = Json.array(a, "spawns");
            for (int k = 0; k < pointArray.size(); k++) {
                points.add(FloorDef.blockPos(pointArray.get(k).getAsJsonArray(), "alarms.spawns"));
            }
            if (points.isEmpty()) {
                throw new DefinitionException("「alarms.spawns」が空です（駆けつける敵の出る所を1つ以上）");
            }
            List<ResourceLocation> by = new ArrayList<>();
            JsonArray byArray = Json.optionalArray(a, "by");
            for (int k = 0; k < byArray.size(); k++) {
                by.add(ResourceLocation.tryParse(byArray.get(k).getAsString()));
            }
            if (by.contains(null)) {
                throw new DefinitionException("「alarms.by」に読めない敵のIDがあります");
            }
            alarms.add(new Alarm(Json.string(a, "id"), Json.string(a, "name"), box(Json.array(a, "box"), "alarms.box"), Json.id(a, "enemy"),
                    Json.optionalInt(a, "count", 1, 1, 8), List.copyOf(points), Json.optionalInt(a, "cooldown_seconds", 90, 5, 3600),
                    List.copyOf(by), Json.optionalInt(a, "points", 2, 1, 16), Json.optionalString(a, "text", "")));
        }
        Scatter scatter = null;
        JsonObject sc = Json.optionalObject(json, "scatter");
        if (sc != null) {
            scatter = new Scatter(Json.string(sc, "guardian"), Json.id(sc, "enemy"), Json.optionalInt(sc, "seconds", 300, 10, 3600),
                    Json.optionalString(sc, "text", ""));
        }
        return new FloorRoute(hide, List.copyOf(rests), List.copyOf(tablets), List.copyOf(rescues), List.copyOf(chases),
                List.copyOf(timed), List.copyOf(defenses), fragments, List.copyOf(alarms), scatter);
    }

    private static List<BlockPos> spots(JsonObject json, String name) {
        List<BlockPos> list = new ArrayList<>();
        JsonArray array = Json.array(json, "spots");
        for (int i = 0; i < array.size(); i++) {
            list.add(FloorDef.blockPos(array.get(i).getAsJsonArray(), name + ".spots"));
        }
        if (list.isEmpty()) {
            throw new DefinitionException("「" + name + ".spots」が空です（できごとの出る所を1つ以上）");
        }
        return List.copyOf(list);
    }

    private static List<Reward> rewards(JsonObject json, String name) {
        List<Reward> list = new ArrayList<>();
        JsonArray array = Json.optionalArray(json, "items");
        for (int i = 0; i < array.size(); i++) {
            JsonObject item = Json.asObject(array.get(i), name + ".items");
            list.add(new Reward(Json.id(item, "item"), Json.optionalInt(item, "count", 1, 1, 64)));
        }
        return List.copyOf(list);
    }

    private static AABB box(JsonArray array, String name) {
        if (array.size() != 6) {
            throw new DefinitionException("「" + name + "」は [x0, y0, z0, x1, y1, z1] の6つの数にしてください");
        }
        double[] v = new double[6];
        for (int i = 0; i < 6; i++) {
            v[i] = Json.asNumber(array.get(i), name);
        }
        return new AABB(Math.min(v[0], v[3]), Math.min(v[1], v[4]), Math.min(v[2], v[5]),
                Math.max(v[0], v[3]) + 1, Math.max(v[1], v[4]) + 1, Math.max(v[2], v[5]) + 1);
    }
}
