package jp.amemaru.lostconnection.tower;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Phase 8 で足した、階の仕組み（11月23日の決定「ダンジョンは一層上がるたびに広く、複雑に、難しく」と「後半はかなりの時間が
 * かかってもよい」から）。どれも無くてよい（1階は route だけを使う）。座標は {@link FloorDef} と同じく、階の (0, 0, 0) から。
 *
 * <ul>
 *   <li>{@code environment}：霧の近さと遠さ・色（{@code fog}：[始まり, 終わり]、{@code fog_color}："#RRGGBB"）</li>
 *   <li>{@code lost_woods}：迷いの森（2階のギミック。Phase 0-A 9章）。区画ごとに、出口・鐘・結び目の灯台・戻される所</li>
 *   <li>{@code waypoints}：中継の灯（広い階の途中から入れる所）と、入口の道しるべの石（{@code travel_stone}）</li>
 *   <li>{@code seal_requires}：ボスの部屋の封印を通れる条件（{@code pillars}：石柱をすべて起動した人。1階のまま／
 *       {@code lost_woods}：迷いの森の区画がすべてつながったら、みんな）</li>
 *   <li>{@code story_zones}：物語のきっかけになる所（{@code id}・{@code box}）。人が入ると、ストーリーイベントの
 *       きっかけ {@code floor_zone}（{@code zone} が同じもの）が起きる。2階の「霧の奥でノアが初めて目撃される」など</li>
 *   <li>{@code murals}：壁画パズル（4階のギミック。Phase 0-A 9章「回転するパネルを正しく並べると、第一時代から第二時代までの
 *       歴史が一枚の絵になる」）。{@code songs}：音の順番の仕掛け（同じ表の「音の順番」）。{@code relics}：物語の品を拾う所
 *       （4階の結晶騎士団の遺品）。{@code boss_marks}：ボスが使う場所の組（4階の音の床・5階の結び台など。名前 → 場所の並び）。
 *       {@code abyss_y}：奈落（5階。階の中のこの高さより下へ落ちた人は、中継の灯か入口へ戻される）</li>
 *   <li>{@code hearths}・{@code memory_statues}：6階「凍結した村」の熱の炉（熱の結晶をもらう所）と記憶の氷像（熱の結晶で溶かすと、
 *       その日の村の短い場面 {@code event} が流れる。Phase 0-A 9章の6階「記憶の解凍」。11月25日）。封印の条件 {@code statues}：
 *       記憶の氷像がすべて溶けた（みんなで同じ。その日のうち）。{@code environment} の {@code sky}（{@code aurora}：オーロラの空）・
 *       {@code weather}（{@code snow}：雪が降る）</li>
 *   <li>{@code light_mazes}：7階「氷の森林」の光の迷路（Phase 0-A 9章の7階「氷の鏡を動かして光を導く迷路」。11月25日）。光の泉
 *       {@code source} から {@code direction} へ伸びる光が、氷の鏡（右クリックで「／」と「＼」が入れ替わる）で折れ、受け石
 *       {@code target} に届くと、{@code door} の箱が開く（みんなで同じ。その日のうち）。封印の条件 {@code lights}：光の迷路を
 *       すべて解いた。11月30日：{@code optional} の迷路（近道）は、封印の条件に数えない。{@code summon} があると、解けたときに
 *       敵が出る（鏡の近道の庭の写し身）</li>
 *   <li>{@code passphrase}：合言葉の扉（7階。同じ表の「最奥の合言葉の扉は、パーティ全員が同じ合言葉をチャットに打つと開く」）。
 *       {@code area} の中にいるパーティの全員が、{@code seconds} 秒のうちに同じ言葉をチャットに打つと、その人たちは封印を通れる
 *       （封印の条件 {@code passphrase}。人ごと）</li>
 *   <li>{@code bells}：8階「沈黙の湖」の鐘（Phase 0-A 9章の8階「湖のまわりの鐘を正しい順番で鳴らすと音が戻り、祠への道が開く」。
 *       11月25日）。組ごとに、歌の碑 {@code stele}（触れると今日の順番が出る）・鐘 {@code bells}・制限時間 {@code seconds}・
 *       鳴らせたら開く箱 {@code opens}（ブロック → 空気）と浮かぶ箱 {@code raises}（空気 → ブロック）・開いたままにする所
 *       {@code hold}（人がいる間は閉じない）・音が戻るか {@code sound}。封印の条件 {@code bells}：すべての組を鳴らした（みんな。
 *       その日のうち）。{@code environment} の {@code silent}：音が戻る組を鳴らすまで、階じゅうの音が消えている</li>
 *   <li>{@code lake}：8階の湖（{@code ice_y}：氷の面の高さ。{@code rescue_seconds}：氷の下の水に落ちた人を、何秒で引き上げるか）。
 *       薄氷（2人以上が近くに乗ると割れる）と、敵やボスが割った氷の穴は {@code tower.lake.ThinIceService}</li>
 *   <li>{@code lineage}：9階「氷結した王城」の王家の系譜（Phase 0-A 9章の9階「城中に散らばった名前の札を集め、肖像画の空白に正しく
 *       戻す（名前を思い出させるパズル）」。11月28日）。肖像画の組 {@code groups}（そろうと {@code door} が開く）・肖像画
 *       {@code portraits}・名前の札の台 {@code plates}（肖像画のない札は、まぎらわしい札）・手がかり {@code clues}・女王の肖像
 *       {@code queen}（札はない。最後の組のあと、{@code area} の中で {@code names} のどれかをチャットで言うと、{@code door} が
 *       {@code open_seconds} 秒開く。内がわの留め金 {@code latch}）。封印の条件 {@code lineage}：肖像画がすべて戻った（みんな。
 *       その日のうち）。11月30日：抜け道 {@code passage}（女王の書斎の先の「女王の抜け道」。隠し戸 {@code doors} は、それぞれの
 *       内がわの留め金 {@code latch} でだけ開き、進行日が変わるまで開いたまま＝近道）。働きは {@code tower.castle.LineageService}</li>
 *   <li>{@code route}：道中の仕組み（11月30日。草むら・休み処・2つ目からの石板・救助と追跡のできごと）。{@link FloorRoute}・
 *       働きは {@link RouteService}</li>
 *   <li>{@code memory_lamps}：10階「忘却の玉座」の記憶の灯（11月30日。Phase 0-A 9章の10階「違うパーティのメンバー同士で「記憶の灯」に
 *       一緒に立つ（混成チーム）」）。灯のそばに立つと灯がともる（違う組の人と一緒なら {@code hold.mixed} 秒・同じ組だけなら
 *       {@code hold.same} 秒・ひとりなら {@code hold.solo} 秒）。ともると {@code opens} の箱が開く（その日のうち）。組
 *       {@code groups} の灯は、ともってから {@code lit_seconds} 秒（階にひとりなら {@code solo_lit_seconds} 秒）だけ灯り、組の灯が
 *       同時にすべてともると、組の {@code opens} が開く（その日のうち。封印の条件 {@code lamps}：組がすべて開いた）。{@code braziers}：
 *       温もりの灯の台（右クリックで、温もりの灯を手に取る。{@code owner} はどのボスの台か）。働きは
 *       {@code tower.throne.MemoryLampService}・{@code WarmthService}</li>
 * </ul>
 */
public record FloorFeatures(@Nullable Environment environment, List<LostWoods> lostWoods, List<Waypoint> waypoints,
                            @Nullable BlockPos travelStone, String sealRequires, List<StoryZone> storyZones,
                            List<Floodgate> floodgates, List<WaterSection> waterSections, List<Mural> murals, List<Song> songs,
                            List<Relic> relics, java.util.Map<String, List<BlockPos>> bossMarks, int abyssY,
                            List<Hearth> hearths, List<MemoryStatue> memoryStatues, List<LightMaze> lightMazes,
                            @Nullable Passphrase passphrase, List<BellGroup> bells, @Nullable Lake lake, @Nullable Lineage lineage,
                            FloorRoute route, @Nullable MemoryLamps memoryLamps, @Nullable Heat heat, @Nullable Tracks tracks,
                            @Nullable Forge forge, @Nullable Archive archive, @Nullable Bulkhead bulkhead, @Nullable Nexus nexus,
                            @Nullable Sky sky, @Nullable Garden garden, @Nullable Sanctum sanctum, @Nullable Core core,
                            @Nullable Finale finale) {
    /** 奈落のない階の {@link #abyssY}。 */
    public static final int NO_ABYSS = Integer.MIN_VALUE;
    public static final FloorFeatures NONE = new FloorFeatures(null, List.of(), List.of(), null, "pillars", List.of(), List.of(),
            List.of(), List.of(), List.of(), List.of(), java.util.Map.<String, List<BlockPos>>of(), NO_ABYSS, List.of(), List.of(),
            List.of(), null, List.of(), null, null, FloorRoute.NONE, null, null, null, null, null, null, null, null, null, null, null, null);
    /** 11月25日（6階）：記憶の氷像がすべて溶けた（みんなで同じ。その日のうち）。 */
    public static final String SEAL_STATUES = "statues";
    /** 11月25日（7階）：光の迷路をすべて解いた（みんなで同じ。その日のうち）。 */
    public static final String SEAL_LIGHTS = "lights";
    /** 11月25日（7階）：合言葉の扉で、パーティの全員が同じ合言葉を言った（人ごと）。 */
    public static final String SEAL_PASSPHRASE = "passphrase";
    /** 11月25日（8階）：鐘の組をすべて正しい順番で鳴らした（みんなで同じ。その日のうち）。 */
    public static final String SEAL_BELLS = "bells";

    /** 鐘（8階）。{@code mark}：歌の碑に出る印（月・鶴など）、{@code name}：鐘の名前、{@code where}：どこにあるか。 */
    public record Bell(BlockPos pos, String mark, String name, String where) {
    }

    /**
     * 鐘の組（8階）。歌の碑 {@code stele} に触れると、今日の順番（毎日かわる）が出る。最初の鐘から {@code seconds} 秒のうちに、
     * 順番どおりに鳴らすと解け、{@code opens} が開き（空気に）、{@code raises} が浮かぶ（ブロックを置く）。{@code sound}：解けると、
     * 階に音が戻る（environment.silent）。{@code hold}：人がいる間は、日が変わっても閉じない所（なければ null）。
     */
    public record BellGroup(String id, String name, BlockPos stele, int seconds, boolean sound, List<Bell> bells, List<Door> opens,
                            List<Door> raises, @Nullable AABB hold) {
    }

    /** 8階の湖。{@code iceY}：氷の面の高さ（階の座標）。{@code rescueSeconds}：水に落ちた人を引き上げるまでの秒。 */
    public record Lake(int iceY, int rescueSeconds) {
    }

    /** 11月28日（9階）：王家の系譜がすべて戻った（みんなで同じ。その日のうち）。 */
    public static final String SEAL_LINEAGE = "lineage";
    /** 11月30日（10階）：記憶の灯の組（忘却の大門）がすべて開いた（みんなで同じ。その日のうち）。 */
    public static final String SEAL_LAMPS = "lamps";
    /** 11月30日（11階）：線路の行き先（{@code tracks} の {@code required} の線路の荷車が、すべて目当てに届いた。みんな。その日のうち）。 */
    public static final String SEAL_TRACKS = "tracks";
    /** 12月1日（12階）：双つの炉の鍵がそろい、門（gates）がすべて開いた（みんなで同じ。その日のうち）。 */
    public static final String SEAL_FORGE = "forge";
    /** 12月1日（13階）：記録の再構成で、門（gates）がすべて開いた（みんなで同じ。その日のうち）。 */
    public static final String SEAL_ARCHIVE = "archive";
    /** 12月1日（14階）：4つの封印盤をほぼ同時に解き、第一隔壁が開いた（みんなで同じ。その日のうち）。 */
    public static final String SEAL_BULKHEAD = "bulkhead";
    /** 12月1日（15階）：結び門がすべて開いた（みんなで同じ。その日のうち）。 */
    public static final String SEAL_KNOTS = "knots";

    /**
     * 15階「召喚装置の中枢」の結び門（12月1日。Phase 0-A 9章の15階のギミック「切られた仲間と『結び直す』」）【補完】。
     * 門 {@code gates} の前には「断ち糸の帳」{@code veil}（箱）があり、くぐった人は、いちばん近い仲間（{@code pairRange} ブロックの
     * うち。いなければひとり）とのつながりを断ち切られる（{@code cutSeconds} 秒。同じ人は {@code veilCooldown} 秒のうちは、もう一度は
     * 切られない）。断ち切られたふたりが、門の結びの台 {@code pedestals}（{@code pedestalRange} ブロックのうち）のそばで結び直すと、
     * 門の結び目がひとつともる（同じふたりは、同じ門で1回まで。ひとりの結び直しも1つ）。ともった結び目が要る数（{@link #need}：階に
     * いる人の数で決まる）になると、門 {@code door} が開く（みんなで同じ。その日のうち）。{@code knots}：門の枠の結び目の灯
     * （ともると光る）。{@code rims}：白の縁（NULLの力が直接及ぶ所。中にいる人は、{@code rimSeconds} 秒ごとにロスト状態「静寂」）。
     * {@code observatory}：異界観測所（執行者を初めて倒すと、白い壁 {@code reveal} が消えて扉 {@code door} が現れ、くぼみ
     * {@code recess} に石板がはまると扉が開く）。働きは {@code tower.nexus.NexusService}。
     */
    public record Nexus(List<KnotGate> gates, List<int[]> need, int cutSeconds, int veilCooldown, double pairRange, double pedestalRange,
                        List<AABB> rims, int rimSeconds, @Nullable Observatory observatory) {
        @Nullable
        public KnotGate gate(String id) {
            for (KnotGate g : gates) {
                if (g.id().equals(id)) {
                    return g;
                }
            }
            return null;
        }

        /** 階にいる人の数で決まる、要る結び目の数（{@code need} の [人数, 数] のうち、人数が届いたいちばん後のもの）。 */
        public int need(int players) {
            int result = 1;
            for (int[] step : need) {
                if (players >= step[0]) {
                    result = step[1];
                }
            }
            return Math.max(1, result);
        }
    }

    /** 結び門（{@code where}：どの区画か。知らせに出す）。 */
    public record KnotGate(String id, String name, String where, AABB veil, List<BlockPos> pedestals, Door door, List<BlockPos> knots) {
    }

    /** 異界観測所の扉（{@code noah}：真相のあと、星空を見上げるノアの所と向き）。 */
    public record Observatory(Door reveal, Door door, BlockPos recess, @Nullable net.minecraft.world.phys.Vec3 noah, float noahYaw) {
    }

    /** 12月6日（16階）：灯の橋（{@code required} の光の橋）を、その日のうちにすべて架けた（みんなで同じ。天門の枠の灯がそろう）。 */
    public static final String SEAL_BRIDGES = "bridges";

    /**
     * 16階「天空の回廊」の光の橋・風の流れ・白い空・天門（12月6日。Phase 0-A 9章の16階「光の橋。橋の両端に人が立つと橋が現れる。
     * 誰かが残って橋を支え、仲間を先へ送る」）【補完】。
     *
     * <ul>
     *   <li>{@code bridges}：光の橋。両はしの台 {@code a}・{@code b} の上（{@code standRadius} ブロックのうち）に人が立つと、床
     *       {@code deck}（箱。光の橋のブロックで埋まる）が現れる。どちらかの台に人がいる間は残り、どちらにもいなくなると
     *       {@code fadeSeconds} 秒で消える。階にひとりなら、片方の台に {@code soloHoldSeconds} 秒立つと、{@code soloSeconds} 秒だけの橋が
     *       架かる。{@code required} の橋（灯の橋）をその日のうちに架けると、天門の枠の灯 {@code lamp} がともる（封印の条件
     *       {@code bridges}）</li>
     *   <li>{@code winds}：風の流れ（{@link Wind}）。押す向きと強さ {@code push}（1 tick に足す速さ）。押すのはクライアント（{@code ClientSky}）</li>
     *   <li>{@code whiteSkies}：白い空（ロストの侵食「空の一部が真っ白」）。中にいる人は、{@code whiteSeconds} 秒ごとにロスト状態「薄れ」</li>
     *   <li>{@code gate}：天門（{@link HeavenGate}）</li>
     *   <li>{@code cloudY}：雲海の面の高さ（階の座標。クライアントの {@code HeavenSky} が描く）</li>
     * </ul>
     * 働きは {@code tower.sky.SkyService}。
     */
    public record Sky(List<LightBridge> bridges, List<Wind> winds, List<AABB> whiteSkies, int whiteSeconds, @Nullable HeavenGate gate,
                      double standRadius, int fadeSeconds, int soloHoldSeconds, int soloSeconds, int cloudY) {
        @Nullable
        public LightBridge bridge(String id) {
            for (LightBridge b : bridges) {
                if (b.id().equals(id)) {
                    return b;
                }
            }
            return null;
        }

        @Nullable
        public Wind wind(String id) {
            for (Wind w : winds) {
                if (w.id().equals(id)) {
                    return w;
                }
            }
            return null;
        }

        /** 灯の橋（{@code required}。天門の枠の灯の並び）。 */
        public List<LightBridge> required() {
            List<LightBridge> out = new ArrayList<>();
            for (LightBridge b : bridges) {
                if (b.required()) {
                    out.add(b);
                }
            }
            return out;
        }
    }

    /** 光の橋（{@code where}：どの区画か。{@code lamp}：灯の橋なら、天門の枠の灯の所。なければ null）。 */
    public record LightBridge(String id, String name, String where, BlockPos a, BlockPos b, List<Door> deck, boolean required,
                              @Nullable BlockPos lamp) {
    }

    /**
     * 風の流れ（16階）。{@code kind}：
     * {@code stream}（いつも吹く横の流れ）・{@code updraft}（いつも吹く上昇気流。上へ持ち上げる）・{@code gust}（横風。
     * {@code period} 秒ごとに、{@code warn} 秒の前ぶれのあと {@code duration} 秒吹く。しゃがむと {@code crouch} 倍）・
     * {@code scout}（先駆けの風：人が入ると {@code carry} 秒だけ運び、そのあと {@code calm} 秒は凪ぐ。ひとりを先へ送る）。
     */
    public record Wind(String id, String name, String kind, AABB box, Vec3 push, int period, int duration, int warn, int carry, int calm,
                       double crouch) {
        public static final String STREAM = "stream";
        public static final String UPDRAFT = "updraft";
        public static final String GUST = "gust";
        public static final String SCOUT = "scout";
    }

    /**
     * 天門（16階）。扉 {@code door}（物語フラグ heaven_gate が立つまで閉じている）・鍵穴 {@code keyhole}・ノアの立つ所
     * {@code noah}（向き {@code noahYaw}）・鍵 {@code key}（ギルドの鍵）。
     */
    public record HeavenGate(Door door, BlockPos keyhole, @Nullable Vec3 noah, float noahYaw, net.minecraft.resources.ResourceLocation key) {
    }

    /** 12月6日（17階）：大つぼみの門が、その日のうちに開いた（みんなで同じ。記憶の花が、門の数だけ咲いた）。 */
    public static final String SEAL_BLOOMS = "blooms";

    /**
     * 17階「記憶の庭園」の記憶の花（12月6日。Phase 0-A 9章の17階「記憶の花を咲かせる。この階で蘇生・回復・連携技など、違う
     * プレイヤー同士の助け合いが起きるたびに花が咲き、道が開く」・「花に触れると、その記憶が短く再生される」・「この20日間の
     * プレイヤー自身の記憶の花も咲いている（サーバーの記録から作る）」・ロストの侵食「白い花が記憶を消していく」）【補完】。
     *
     * <ul>
     *   <li>{@code gates}：つぼみの門（{@link BudGate}）。門のまわり（{@code radius}）で違う人どうしの助け合いが起きるたびに、記憶の花が
     *       ひとつ咲く（{@code blooms} の所に、咲いた花が並ぶ）。{@code need} 咲くと、その日のうちは門が開く。{@code total} の門
     *       （大つぼみの門）は、階じゅうで咲いた数で開く（封印の条件 {@code blooms}）</li>
     *   <li>門の水盤 {@code basin}：階にひとりのときは、そばで {@code basinSeconds} 秒しゃがむと、ひとつ咲く。ふたり以上なら、違う人が
     *       ふたり並んでしゃがむと咲く（手を重ねる）。咲いたあと {@code basinCooldownSeconds} 秒は、水盤が休む</li>
     *   <li>{@code flowers}：記憶の花（{@link MemoryFlower}）。右クリックすると、その記憶が短く流れる</li>
     *   <li>{@code whiteFields}：白い花の野（ロストの侵食）。中にいる人は、{@code whiteSeconds} 秒ごとにロスト状態「忘却」
     *       （{@code oblivionSeconds} 秒。スキル枠ひとつ）</li>
     *   <li>{@code pairSeconds}：同じふたりの助け合いを、次に数えるまでの秒（回復の続けがけで、すぐに咲ききらないように）</li>
     *   <li>{@code noa}：思い出の花壇の場面で、ノアが立つ所と向き（なければ null）</li>
     *   <li>{@code cloudY}：雲海の面の高さ（階の y。空の描きかた {@code garden} が、足もとの雲を描く）</li>
     * </ul>
     * 働きは {@code tower.garden.GardenService}。
     */
    public record Garden(List<BudGate> gates, List<MemoryFlower> flowers, List<AABB> whiteFields, int whiteSeconds, int oblivionSeconds,
                         int pairSeconds, int basinSeconds, int basinCooldownSeconds, double basinRadius, @Nullable Vec3 noa, float noaYaw,
                         int cloudY) {
        @Nullable
        public BudGate gate(String id) {
            for (BudGate g : gates) {
                if (g.id().equals(id)) {
                    return g;
                }
            }
            return null;
        }

        /** 大つぼみの門（{@code total}。なければ null）。 */
        @Nullable
        public BudGate great() {
            for (BudGate g : gates) {
                if (g.total()) {
                    return g;
                }
            }
            return null;
        }

        @Nullable
        public MemoryFlower flowerAt(BlockPos local) {
            for (MemoryFlower f : flowers) {
                if (f.pos().equals(local)) {
                    return f;
                }
            }
            return null;
        }
    }

    /**
     * つぼみの門（17階）。扉 {@code door}（つぼみの門の板。開くと消える）・助け合いを数えるまん中 {@code center} と半径 {@code radius}・
     * 開くのに要る花 {@code need}・水盤 {@code basin}・咲いた花の並ぶ所 {@code blooms}・{@code total}（大つぼみの門：階じゅうの花で開く）。
     */
    public record BudGate(String id, String name, String where, Door door, BlockPos center, double radius, int need, @Nullable BlockPos basin,
                          List<BlockPos> blooms, boolean total) {
    }

    /**
     * 記憶の花（17階）。{@code kind}：{@code ancient}（古代の人々の記憶。言葉は {@code key}）・{@code player}（思い出の花壇。
     * {@code floor} 階のボスの初撃破の記録）・{@code empty}（思い出の花壇の、何も咲いていない土）・{@code white}（白い花の野の、
     * 白くなった花。記憶が消えている。触れると「忘却」）。
     */
    public record MemoryFlower(BlockPos pos, String kind, String key, int floor) {
        public static final String ANCIENT = "ancient";
        public static final String PLAYER = "player";
        public static final String EMPTY = "empty";
        public static final String WHITE = "white";
    }

    /** 12月7日（18階）：誓いの文が、その日のうちに完成した（みんなで同じ。欠片が4つそろった）。 */
    public static final String SEAL_OATH = "oath";
    /**
     * 12月7日（19階）：循環路が、その日のうちに決まった数つながったら（光の糸を運んで結節につないだ。みんな。その日のうち）。
     * 何本つなげばよいかは {@link Core#need()}。働きは {@code tower.core.CoreService}。
     */
    public static final String SEAL_CIRCUITS = "circuits";

    /**
     * 18階「神域の神殿」の誓いの碑・逆さの回廊・天秤の扉・静寂の区画（12月7日。Phase 0-A 9章の18階「誓いの碑。各自が碑の欠片を
     * 一つずつ拾ってはめると、古代の誓いの文が完成する（「我らはつながる。傷つくことを、知りながら」）」・地形「重力の向きが変わる
     * 回廊」・ロストの侵食「完全な静寂の区画がある」）【補完】。
     *
     * <ul>
     *   <li>{@code phrases}：誓いの文の欠片（{@link OathPhrase}）。祠 {@code shrine} を右クリックすると欠片を受け取り、碑の
     *       {@code slot} を右クリックするとはめる。欠片は、ひとりひとつずつ持てる。はめるのも、ひとりひとつ（階にいる、まだはめていない
     *       人が残りの欠片より少なければ、同じ人がもうひとつはめてよい）。すべてそろうと、その日のうちは扉 {@code door}（至聖所の扉）が
     *       開く（封印の条件 {@code oath}）。{@code monument}：碑の前（音と光のまん中）。{@code oathRoom}：誓いの間（ノアの場面）</li>
     *   <li>{@code gravity}：逆さの回廊（{@link Gravity}）。天秤の紋の上でしゃがむと、重さの向きが変わる</li>
     *   <li>{@code balances}：天秤の扉（{@link Balance}）。床の皿と天井の皿に、同時にだれかが乗ると開く（その日のうち）</li>
     *   <li>{@code silence}：静寂の区画（{@link Silence}）。中にいるとロスト状態「静寂」。{@code complete} なら、曲も消える</li>
     *   <li>{@code noa}：誓いの間の場面で、ノアが立つ所と向き。{@code cloudY}：雲海の面の高さ（階の y）</li>
     * </ul>
     * 働きは {@code tower.sanctum.SanctumService}。
     */
    public record Sanctum(List<OathPhrase> phrases, BlockPos monument, @Nullable Door door, @Nullable AABB oathRoom, Gravity gravity,
                          List<Balance> balances, List<Silence> silence, @Nullable Vec3 noa, float noaYaw, int cloudY) {
        @Nullable
        public OathPhrase phrase(String id) {
            for (OathPhrase p : phrases) {
                if (p.id().equals(id)) {
                    return p;
                }
            }
            return null;
        }

        /** 碑のその所の欠片（はめる所 {@code slot} か、祠 {@code shrine} が {@code local} の欠片。なければ null）。 */
        @Nullable
        public OathPhrase phraseAt(BlockPos local) {
            for (OathPhrase p : phrases) {
                if (p.slot().equals(local) || p.shrine().equals(local)) {
                    return p;
                }
            }
            return null;
        }
    }

    /** 誓いの文の欠片（18階）。{@code text}：その欠片の言葉・{@code where}：祠のある所・{@code slot}：碑のはめる所・{@code shrine}：祠。 */
    public record OathPhrase(String id, String text, String where, BlockPos slot, BlockPos shrine) {
    }

    /**
     * 逆さの回廊（18階）。{@code zones} の中で、床の紋 {@code floorGlyphs} の上でしゃがむと天井へ「落ち」（重さが上向き。浮かぶ力
     * {@code lift}）、天井の紋 {@code ceilingGlyphs} に頭をつけてしゃがむと床へ戻る。回廊の外では、もとの重さ。{@code wing}：落ちても
     * けがをしない箱（回廊と前室・曲がり角）。
     */
    public record Gravity(int lift, @Nullable AABB wing, List<GravityZone> zones, List<BlockPos> floorGlyphs, List<BlockPos> ceilingGlyphs) {
    }

    /**
     * 逆さの回廊のひとつ。{@code box}：回廊の中（階の位置）・{@code floorY}：床のブロックの高さ・{@code ceilingY}：天井のブロックの高さ・
     * {@code low} より下へ落ちるか、{@code high} より上へ「落ちる」と、{@code checkpoint} へ戻される。
     */
    public record GravityZone(String id, String name, AABB box, int floorY, int ceilingY, int low, int high, FloorDef.Spot checkpoint) {
    }

    /**
     * 天秤の扉（18階）。床の皿 {@code floor} と天井の皿 {@code ceiling} に、同時にだれかがいると扉 {@code door} が開く（その日のうち）。
     * 皿から降りても {@code holdSeconds} 秒（階にひとりなら {@code soloHoldSeconds} 秒）は沈んだまま。
     */
    public record Balance(String id, String name, BlockPos floor, BlockPos ceiling, Door door, int holdSeconds, int soloHoldSeconds) {
    }

    /** 静寂の区画（18階）。{@code complete}：完全な静寂（曲も消える）。 */
    public record Silence(String id, AABB box, boolean complete) {
    }

    /**
     * 19階「リンク・コアの守護領域」の循環路と守護領域（12月7日。Phase 0-A 9章の19階のギミック「循環路の再接続。光の糸を運んで暗い
     * 循環路をつなぐ。つないだ数だけ、サーバーのコネクション量が増える」・ボス「守護領域の四門」・ロストの侵食「暗い循環路」）【補完】。
     *
     * <ul>
     *   <li>{@code circuits}：循環路（{@link Circuit}）。糸の泉 {@code well} を右クリックすると光の糸を受け取り、循環路の上を運んで、
     *       結節 {@code node} を右クリックするとつながる（その日のうち。封印の条件 {@code circuits}：{@code need} 本つながった）。
     *       糸は、循環路から {@code carryRange} より離れるとほどける（泉と結節から {@code endRange} のうちは、離れてもよい）</li>
     *   <li>ロストの侵食：つながっていない循環路の上（{@code erosionWidth} のうち）に {@code erosionSeconds} 秒ごとに暗がりがたまり、
     *       {@code erosionStacks} たまると「薄れ」{@code fadeSeconds} 秒</li>
     *   <li>{@code cp}：1本つながるごとに増えるサーバーのコネクション量。{@code spiritRange}・{@code wardSeconds}：循環路の守り霊の
     *       打つ範囲と、断ちの刃を受け止め直すまでの秒</li>
     *   <li>{@code door}：中枢の扉（四門突破＝物語フラグ {@code ch4/core_gate} で開く。ずっと）。{@code noa}：扉の前のノアの立つ所と向き</li>
     *   <li>{@code gates}：門の間（{@link Gate}）。{@code hall}：四門の環のまん中と半径。{@code windowSeconds}：最初の門が開いてから、
     *       すべての門を開くまでの秒（参加者がひとり・ふたり・3人・4人から）</li>
     * </ul>
     * 働きは {@code tower.core.CoreService} と、ボスの {@code enemy.boss.GateCore}・{@code GateKeeper}。
     */
    public record Core(List<Circuit> circuits, int need, double carryRange, double endRange, double erosionWidth, int erosionSeconds,
                       int erosionStacks, int fadeSeconds, int cp, double spiritRange, int wardSeconds, @Nullable Door door,
                       @Nullable Vec3 noa, float noaYaw, List<Gate> gates, @Nullable Vec3 hall, double hallRadius,
                       List<Integer> windowSeconds) {
        @Nullable
        public Circuit circuit(String id) {
            for (Circuit c : circuits) {
                if (c.id().equals(id)) {
                    return c;
                }
            }
            return null;
        }

        /** その所（階の位置）の泉か結節の循環路（なければ null）。 */
        @Nullable
        public Circuit circuitAt(BlockPos local) {
            for (Circuit c : circuits) {
                if (c.well().equals(local) || c.node().equals(local)) {
                    return c;
                }
            }
            return null;
        }

        @Nullable
        public Gate gate(String id) {
            for (Gate g : gates) {
                if (g.id().equals(id)) {
                    return g;
                }
            }
            return null;
        }

        /** 参加者の数で決まる、すべての門を開くまでの秒（ひとり・ふたり・3人・4人から）。 */
        public int windowFor(int participants) {
            if (windowSeconds.isEmpty()) {
                return 300;
            }
            int i = Math.max(1, Math.min(windowSeconds.size(), participants)) - 1;
            return windowSeconds.get(i);
        }
    }

    /**
     * 循環路（19階）。{@code well}：糸の泉（外の環）・{@code node}：結節（中の環）・{@code from}〜{@code to}：循環路のまん中の線
     * （階の x と z。y は使わない）・{@code studs}：橋の導管（つながると光る）。
     */
    public record Circuit(String id, String name, BlockPos well, BlockPos node, Vec3 from, Vec3 to, List<BlockPos> studs) {
        /** その所（階の位置）から、循環路のまん中の線までの、横の距離（x と z だけで測る）。 */
        public double distance(Vec3 local) {
            double dx = to.x - from.x;
            double dz = to.z - from.z;
            double len2 = dx * dx + dz * dz;
            double t = len2 < 1.0E-6 ? 0.0 : ((local.x - from.x) * dx + (local.z - from.z) * dz) / len2;
            t = Math.max(0.0, Math.min(1.0, t));
            double px = from.x + dx * t - local.x;
            double pz = from.z + dz * t - local.z;
            return Math.sqrt(px * px + pz * pz);
        }
    }

    /**
     * 門の間（19階）。{@code keeper}：門の番人の魔物・{@code center}：番人の立つ所（門の間のまん中）・{@code radius}：門の間の半径・
     * {@code seal}：門の結界（番人が膝をつくと、開いた光になる）。
     */
    public record Gate(String id, String name, net.minecraft.resources.ResourceLocation keeper, Vec3 center, double radius,
                       @Nullable Door seal) {
    }

    /**
     * 20階「世界の中枢」の最終決戦の戦場（12月7日。Phase 0-A 17章「戦場を中枢の四つの環とコネリアに分け」・6章のリンク・コア）【補完】。
     *
     * <ul>
     *   <li>{@code center}・{@code radius}：コアの間（まん中の円い足場）。{@code core}・{@code core_radius}：リンク・コアの球の
     *       まん中と半径（クライアントが描く）。{@code arrival}：降り口の着く所。{@code hall}：コアの間の着く所（環のあと）</li>
     *   <li>{@code beacons}：12の環の灯台（大陸の12の中継都市。{@code conelia_beacon} がコネリアの灯台。はじめから灯っている）</li>
     *   <li>{@code rings}：四つの環の足場（{@link Ring}）</li>
     *   <li>段階1「四つの環」の数：{@code half_seconds}（2隊のときの前半・後半の秒）・{@code all_seconds}（4隊で四つを同時に開く
     *       ときの秒）・{@code two_team_max}（本隊がこの人数までなら2隊）・{@code ring_quota}（環ひとつが受けもつ共有HPの割合）・
     *       白の眷属の波（{@code wave_seconds} 秒ごとに {@code wave_size} 体〈人数で増える〉。環に {@code wave_cap} 体まで）・
     *       人数の補正（{@code hp_per_extra_player}・{@code attack_per_extra_player}・{@code pace_per_extra_player}・
     *       {@code hp_min_players}。環にいる人の数で）</li>
     *   <li>12月7日（その19の2）：{@code invasion_seconds}（段階2「白の侵攻」の長さ）・{@code invasion_floor}（段階2で NULL を削れる
     *       下限。共有HPの割合）・{@code supply_boxes}（前線の補給箱の所。最終決戦の間だけ置く）</li>
     * </ul>
     * 働きは {@code tower.finale.FinaleService} と、ボスの {@code enemy.finale.NullProjection}。
     */
    public record Finale(Vec3 center, double radius, Vec3 core, double coreRadius, FloorDef.Spot arrival, FloorDef.Spot hall,
                         List<Beacon> beacons, int coneliaBeacon, List<Ring> rings, int halfSeconds, int allSeconds, int twoTeamMax,
                         double ringQuota, int waveSeconds, int waveMin, int waveMax, int waveCap, FloorDef.Scaling scaling,
                         double hpPerExtraPlayer, int invasionSeconds, double invasionFloor, List<BlockPos> supplyBoxes) {
        @Nullable
        public Ring ring(String id) {
            for (Ring r : rings) {
                if (r.id().equals(id)) {
                    return r;
                }
            }
            return null;
        }

        /** その所（階の位置）がどの環の足場の上か（なければ null）。高さは足場から 12 ブロックのうち。 */
        @Nullable
        public Ring ringAt(Vec3 local) {
            for (Ring r : rings) {
                if (Math.hypot(local.x - r.center().x, local.z - r.center().z) <= r.radius() + 2.0 && Math.abs(local.y - r.center().y) < 12.0) {
                    return r;
                }
            }
            return null;
        }

        /** コアの間の上か（階の位置）。 */
        public boolean inHall(Vec3 local) {
            return Math.hypot(local.x - center.x, local.z - center.z) <= radius + 1.0 && Math.abs(local.y - center.y) < 14.0;
        }
    }

    /**
     * 環の足場（20階）。{@code projection}：NULL の投影体の魔物・{@code center}・{@code radius}：足場のまん中と半径・{@code arrive}：
     * 転移で着く所（まん中寄り）・{@code spawns}：白の眷属が湧く所（奥の縁）・{@code marks}：環のギミックの印の種類（{@code boss_marks} の
     * knots・sigils・bells・pedestals）。
     */
    public record Ring(String id, String name, net.minecraft.resources.ResourceLocation projection, Vec3 center, double radius,
                       FloorDef.Spot arrive, List<Vec3> spawns, String marks) {
    }

    /** 環の灯台（20階のコアの間。大陸の12の中継都市）。{@code pos}：灯（光るブロック）の所。 */
    public record Beacon(String id, String name, BlockPos pos, boolean lit) {
    }

    /**
     * 14階「封印された実験区画」の4つの封印（12月1日。Phase 0-A 9章の14階「4か所の封印を、制限時間内にほぼ同時に解除する」）【補完】。
     * 封印盤 {@code consoles}（ブロックの所）を右クリックすると「構え」になり、{@code hold} 秒（階にいる人の数で決まる。
     * {@code hold[人数-1]}、多いときは最後の数）のあいだ構えたまま。すべての封印盤が同時に構えになると、封印が解け、隔壁
     * {@code gate} が開く（みんなで同じ。その日のうち）。錠 {@code locks}（封印盤と同じ並び）は、構えで橙・解けると緑に光る。
     * 構えのまま時間が切れた封印盤があると警報が鳴る：構えはすべて戻り、{@code lockSeconds} 秒は構えられず、構えていた封印盤のそばに
     * {@code alarmEnemy}（個体 {@code alarmVariant}）が {@code alarmCount} 体ずつ駆けつける。{@code vents}：ロストの発生地点（中にいると {@code ventSeconds} 秒ごとに、
     * ロスト状態「乱れ」{@code ventTicks} tick）。働きは {@code tower.lab.BulkheadService}。
     */
    public record Bulkhead(String name, List<BulkheadConsole> consoles, int[] hold, int lockSeconds,
                           @Nullable net.minecraft.resources.ResourceLocation alarmEnemy,
                           @Nullable net.minecraft.resources.ResourceLocation alarmVariant, int alarmCount, Door gate, List<BlockPos> locks,
                           List<AABB> vents, int ventSeconds, int ventTicks) {
        @Nullable
        public BulkheadConsole console(String id) {
            for (BulkheadConsole c : consoles) {
                if (c.id().equals(id)) {
                    return c;
                }
            }
            return null;
        }

        /** 階にいる人の数で決まる、構えの秒。 */
        public int holdSeconds(int players) {
            if (hold.length == 0) {
                return 15;
            }
            return hold[Math.max(0, Math.min(hold.length - 1, players - 1))];
        }
    }

    /** 封印盤（{@code where}：どの棟か。知らせに出す）。 */
    public record BulkheadConsole(String id, String name, BlockPos pos, String where) {
    }

    /**
     * 13階「崩壊した研究都市」の記録の再構成（12月1日。Phase 0-A 9章の13階「都市中に散った記録の欠片を、パーティで手分けして集める」）
     * 【補完】。記録 {@code records} は、それぞれ欠片 {@code fragments}（ブロックの所）を持つ。欠片を右クリックすると拾える（みんなで同じ。
     * その日のうち）。欠片がそろった記録は、再構成台 {@code terminal} を右クリックすると再構成され、まわりの人に記録の文（{@code title}・
     * {@code text}。同じ階・同じ名前の古代記録が記録帳に残る）が流れる。門 {@code gates} は、{@code needs} の記録がすべて再構成されると
     * 開く。{@code story}：再構成したときの物語の印（{@code archive_<story>} の場面）。働きは {@code tower.archive.ArchiveService}。
     */
    public record Archive(BlockPos terminal, List<ArchiveRecord> records, List<ArchiveGate> gates) {
        @Nullable
        public ArchiveRecord record(String id) {
            for (ArchiveRecord r : records) {
                if (r.id().equals(id)) {
                    return r;
                }
            }
            return null;
        }
    }

    /** 記録（{@code color}：欠片と字の色。0xRRGGBB）。 */
    public record ArchiveRecord(String id, String name, int color, String title, String text, List<BlockPos> fragments, String story) {
    }

    public record ArchiveGate(String id, String name, Door door, List<String> needs) {
    }

    /**
     * 12階「溶岩の工房」の双つの炉（12月1日。Phase 0-A 9章の12階「2人が息を合わせてふいごと槌を動かすリズムミニゲームで、扉の鍵を鍛える
     * （生産職が活躍できる場面）」）【補完】。拍は {@code tempo} 秒ごと。ふいご（{@code bellows}）と金床（{@code anvil}）を、同じ拍の
     * 幅の中（拍の前 {@code window} 秒・後 {@code window + late} 秒。生産職は {@code smithWindow}）で右クリックすると、その拍がそろう。
     * {@code beats} の拍がそろうと鍵が鍛え上がり（その日のうち）、炉の {@code door} が開く。門 {@code gates} は、{@code needs} の炉が
     * すべて鍛え上がると開く。{@code idleBeats} の拍のあいだ誰も打たないと、炉は冷める（そろった拍は消える）。ひとりのときは、
     * ふいごがひとりでに動く（金床だけ打てばよい）。{@code required}：封印の条件 {@code forge} に入る炉。{@code story}：物語の印。
     * 働きは {@code tower.forge.ForgeService}。
     */
    public record Forge(double tempo, double window, double smithWindow, double late, int beats, int idleBeats, List<Furnace> furnaces,
                        List<ForgeGate> gates) {
        @Nullable
        public Furnace furnace(String id) {
            for (Furnace f : furnaces) {
                if (f.id().equals(id)) {
                    return f;
                }
            }
            return null;
        }

        /** 封印に入る炉。 */
        public List<Furnace> required() {
            List<Furnace> out = new ArrayList<>();
            for (Furnace f : furnaces) {
                if (f.required()) {
                    out.add(f);
                }
            }
            return out;
        }
    }

    /**
     * {@code echo}：炉のそばに立つ残響（NPCの定義 {@code npc}・立つ所 {@code pos}・向き {@code yaw}。12階の結びの炉のエミルの残響）。
     * 誰かが近くにいる間、{@code tower.forge.ForgeService} が置く。炉を鍛え上げると、しばらく消える。
     */
    public record Furnace(String id, String name, BlockPos furnace, BlockPos bellows, BlockPos anvil, boolean required,
                          @Nullable Door door, String story, @Nullable Echo echo) {
    }

    public record Echo(net.minecraft.resources.ResourceLocation npc, net.minecraft.world.phys.Vec3 pos, float yaw) {
    }

    public record ForgeGate(String id, String name, Door door, List<String> needs) {
    }

    /**
     * 11階「灼熱の坑道」の熱（11月30日。Phase 0-A 9章の11階「熱ゲージ：熱い場所に長くいると動きが鈍るので、冷気の魔法や休憩所で
     * 冷やし合う」）【補完】。熱い所 {@code zones} では毎秒 {@code rate}（重なれば大きい方）たまり、ほかでは毎秒 {@code fall} 冷める。
     * 冷える所 {@code cool} では毎秒 {@code rate} 冷める。{@code slow}：熱がこれ以上で、足が遅くなる割合（[しきい, 割合] の並び）。
     * {@code frostSkill}：冷気の魔法（{@code frost_skills} の技。ウィザードの氷結の流派の氷の技）を使うと、まわり {@code frostRadius}
     * の人（自分も）が冷める量。{@code arena} の所は、ボス戦の間だけ使う（ボスが熱さを上げる）
     */
    public record Heat(double rise, double fall, double max, List<HeatZone> zones, List<CoolSpot> cool, List<double[]> slow,
                       double frostSkill, double frostRadius, List<net.minecraft.resources.ResourceLocation> frostSkills) {
    }

    public record HeatZone(String id, String name, AABB box, double rate, boolean arena) {
    }

    public record CoolSpot(String id, String name, BlockPos pos, double radius, double rate, boolean arena) {
    }

    /**
     * 11階の線路（11月30日。Phase 0-A 9章の11階「トロッコの線路の切り替え（分かれ道ごとに担当を決める）」・ボス「線路を切り替えて
     * トロッコをぶつけると装甲が剥がれる」）【補完】。線路 {@code lines} ごとに、荷車が {@code start} の道すじから走り（毎秒
     * {@code speed}）、道すじの終わりの {@code next} が分かれ道なら、切り替えの台が切り替わっていれば {@code switched}、でなければ
     * {@code normal} へ進む。終わり {@code ends} に着くと止まる（{@code goal}：目当て。{@code need} 回届くと {@code opens} が開き、その日の
     * うちは開いたまま。{@code impact}：ボスにぶつかる所。{@code radius} の中のボスの鎧がはがれる）。{@code boss} の線路は、ボス戦の
     * 間だけ走る。{@code required} の線路は、封印の条件 {@code tracks} に数える
     */
    public record Tracks(List<TrackLine> lines) {
        @Nullable
        public TrackLine line(String id) {
            for (TrackLine line : lines) {
                if (line.id().equals(id)) {
                    return line;
                }
            }
            return null;
        }

        public List<TrackLine> required() {
            return lines.stream().filter(TrackLine::required).toList();
        }
    }

    public record TrackLine(String id, String name, int y, List<TrackSegment> segments, List<TrackJunction> junctions, List<TrackEnd> ends,
                            String start, int interval, double speed, int need, int activation, @Nullable Door opens,
                            boolean required, boolean boss, int maxJunctions) {
        @Nullable
        public TrackSegment segment(String id) {
            for (TrackSegment seg : segments) {
                if (seg.id().equals(id)) {
                    return seg;
                }
            }
            return null;
        }

        @Nullable
        public TrackJunction junction(String id) {
            for (TrackJunction j : junctions) {
                if (j.id().equals(id)) {
                    return j;
                }
            }
            return null;
        }

        @Nullable
        public TrackEnd end(String id) {
            for (TrackEnd e : ends) {
                if (e.id().equals(id)) {
                    return e;
                }
            }
            return null;
        }
    }

    public record TrackSegment(String id, List<Vec3> points, String next) {
    }

    public record TrackJunction(String id, String name, BlockPos rail, BlockPos lever, String normal, String switched, String shapeNormal,
                                String shapeSwitched, int seconds, int soloSeconds) {
    }

    public record TrackEnd(String id, String name, BlockPos pos, boolean goal, boolean impact, double radius) {
    }

    /** 記憶の灯がともるまでの秒（違う組の人と一緒・同じ組だけ・ひとり）。 */
    public record LampHold(double mixed, double same, double solo) {
    }

    /**
     * 記憶の灯（10階）。{@code radius} の中に立つと、ともる。{@code opens}：ともると開く箱（その日のうち。なければ開かない）。
     * {@code group}：組の灯（組の灯は少しの間だけ灯る。"" なら組なし）。
     */
    public record MemoryLamp(String id, String name, BlockPos pos, double radius, @Nullable Door opens, String group) {
    }

    /** 記憶の灯の組（10階の忘却の大門）。組の灯が同時にすべてともると {@code opens} が開く。 */
    public record LampGroup(String id, String name, int litSeconds, int soloLitSeconds, @Nullable Door opens) {
    }

    /** 温もりの灯の台（10階。右クリックで温もりの灯を手に取る）。{@code owner}：どのボス（中ボス）の台か。 */
    public record Brazier(String owner, BlockPos pos) {
    }

    /** 10階の記憶の灯と、温もりの灯の台。 */
    public record MemoryLamps(LampHold hold, List<MemoryLamp> lamps, List<LampGroup> groups, List<Brazier> braziers) {
        @Nullable
        public MemoryLamp lamp(String id) {
            for (MemoryLamp lamp : lamps) {
                if (lamp.id().equals(id)) {
                    return lamp;
                }
            }
            return null;
        }

        @Nullable
        public LampGroup group(String id) {
            for (LampGroup group : groups) {
                if (group.id().equals(id)) {
                    return group;
                }
            }
            return null;
        }

        /** その組の灯。 */
        public List<MemoryLamp> lampsOf(String group) {
            List<MemoryLamp> list = new ArrayList<>();
            for (MemoryLamp lamp : lamps) {
                if (lamp.group().equals(group)) {
                    list.add(lamp);
                }
            }
            return list;
        }
    }

    /** 肖像画の組（9階）。そろうと {@code door} の箱が開く（ブロック → 空気。なければ開かない）。{@code guards}：札を間違えたときに、目を覚ます近衛兵の出る所。 */
    public record LineageGroup(String id, String name, @Nullable Door door, List<BlockPos> guards) {
    }

    /** 肖像画（9階）。{@code id} は、はまる札の名前（札の台の {@code id} と同じ）。 */
    public record Portrait(String id, String name, String group, BlockPos pos, net.minecraft.core.Direction facing) {
    }

    /** 名前の札の台（9階）。肖像画のない札は、まぎらわしい札（どの肖像画にもはまらない）。 */
    public record NamePlate(String id, String name, BlockPos pos) {
    }

    /** 手がかり（9階の建国の碑・系譜の書）。 */
    public record LineageClue(String id, BlockPos pos) {
    }

    /** 女王の肖像と、その横の隠し扉（9階）。 */
    public record QueenPortrait(BlockPos pos, net.minecraft.core.Direction facing, Door door, BlockPos latch, List<String> names,
                                AABB area, int openSeconds) {
    }

    /** 11月30日：抜け道の隠し戸（9階の女王の抜け道）。{@code latch}：内がわの留め金。開けると、進行日が変わるまで開いたまま。 */
    public record PassageDoor(Door door, BlockPos latch) {
    }

    /** 11月30日：抜け道（9階の女王の書斎の先「女王の抜け道」【提案】）。隠し戸は、どれも内がわの留め金でだけ開く（近道）。 */
    public record Passage(String name, List<PassageDoor> doors) {
    }

    /** 王家の系譜（9階）。11月30日：{@code passage}（女王の抜け道）。 */
    public record Lineage(List<LineageGroup> groups, List<Portrait> portraits, List<NamePlate> plates, List<LineageClue> clues,
                          @Nullable QueenPortrait queen, @Nullable Passage passage) {
        @Nullable
        public Portrait portrait(String id) {
            for (Portrait portrait : portraits) {
                if (portrait.id().equals(id)) {
                    return portrait;
                }
            }
            return null;
        }

        @Nullable
        public NamePlate plate(String id) {
            for (NamePlate plate : plates) {
                if (plate.id().equals(id)) {
                    return plate;
                }
            }
            return null;
        }

        @Nullable
        public LineageGroup group(String id) {
            for (LineageGroup group : groups) {
                if (group.id().equals(id)) {
                    return group;
                }
            }
            return null;
        }

        /** その組の肖像画。 */
        public List<Portrait> portraitsOf(String group) {
            List<Portrait> list = new ArrayList<>();
            for (Portrait portrait : portraits) {
                if (portrait.group().equals(group)) {
                    list.add(portrait);
                }
            }
            return list;
        }
    }

    @Nullable
    public BellGroup bellGroup(String id) {
        for (BellGroup group : bells) {
            if (group.id().equals(id)) {
                return group;
            }
        }
        return null;
    }

    /** 氷の鏡（7階）。{@code slash}：はじめ（朝）の向きが「／」か（でなければ「＼」）。 */
    public record Mirror(BlockPos pos, boolean slash) {
    }

    /** 光の迷路（7階）。 */
    public record LightMaze(String id, String name, BlockPos source, net.minecraft.core.Direction direction, BlockPos target,
                            List<Mirror> mirrors, @Nullable Door door, boolean optional, @Nullable Summon summon) {
    }

    /** 解けたときに出る敵（11月30日。7階の鏡の近道の庭の写し身【提案】）。{@code text} は知らせのことば。 */
    public record Summon(net.minecraft.resources.ResourceLocation enemy, int count, List<BlockPos> spots, String text) {
    }

    /** 封印の条件に数える光の迷路（{@code optional} でないもの）。 */
    public List<LightMaze> requiredMazes() {
        List<LightMaze> list = new ArrayList<>();
        for (LightMaze maze : lightMazes) {
            if (!maze.optional()) {
                list.add(maze);
            }
        }
        return list;
    }

    /** 合言葉の扉（7階）。{@code area}：扉の前の、合言葉を言う所。 */
    public record Passphrase(AABB area, int seconds) {
    }

    @Nullable
    public LightMaze lightMaze(String id) {
        for (LightMaze maze : lightMazes) {
            if (maze.id().equals(id)) {
                return maze;
            }
        }
        return null;
    }

    /** 熱の炉（6階。右クリックで熱の結晶をもらう）。 */
    public record Hearth(String id, String name, BlockPos pos) {
    }

    /** 記憶の氷像（6階。熱の結晶で溶かすと、{@code event} のストーリーイベントが流れる）。 */
    public record MemoryStatue(String id, String name, BlockPos pos, net.minecraft.resources.ResourceLocation event) {
    }

    @Nullable
    public MemoryStatue memoryStatue(String id) {
        for (MemoryStatue statue : memoryStatues) {
            if (statue.id().equals(id)) {
                return statue;
            }
        }
        return null;
    }
    /** 11月24日（4階）：その階の壁画をすべて元に戻した（みんなで同じ。その日のうち）。 */
    public static final String SEAL_MURALS = "murals";

    /**
     * 壁画（4階）。{@code panels} の向き（0〜3）がすべて {@code answer} にそろうと、元の絵に戻る。そろうと {@code door} の箱を
     * 開け（ブロックを空気に）、{@code text} の歴史の一文を、近くの人に出す。{@code display} は、すべての壁画がそろうと灯る
     * 「一枚の絵」（向きは変わらない。どの壁画の組にも入れない）。
     */
    public record Mural(String id, String name, List<Panel> panels, String text, @Nullable Door door, boolean display) {
    }

    /** 壁画のパネル。{@code piece} は絵のどの部分か（ブロックの絵の番号）、{@code answer} は正しい向き。 */
    public record Panel(BlockPos pos, int piece, int answer) {
    }

    /**
     * 音の順番の仕掛け（4階）。{@code chime} の石を鳴らすと、{@code length} 個の音の順番を鳴らす。{@code plates} の音の床
     * （番号が音）を、同じ順番で踏むと、{@code door} が開く（みんなの分。その日のうち）。
     */
    public record Song(String id, String name, BlockPos chime, List<BlockPos> plates, int length, @Nullable Door door) {
    }

    /**
     * 物語の品を拾う所（4階の結晶騎士団の遺品）。右クリックで {@code items} を受け取り、{@code flag} が立つ（人ごとに1回）。
     * {@code event} はそのとき流すストーリーイベント（なければ ""）。
     */
    /**
     * 物語の品の置き場所（11月24日：4階の結晶騎士団の遺品）。右クリックで {@code items} をもらい、{@code flag} が立ち、{@code event} の
     * ストーリーイベントが流れ、{@code quest} のクエストが始まる（なければ始めない）。
     */
    public record Relic(String id, BlockPos pos, List<net.minecraft.resources.ResourceLocation> items, net.minecraft.resources.ResourceLocation flag,
                        String event, @Nullable net.minecraft.resources.ResourceLocation quest,
                        @Nullable net.minecraft.resources.ResourceLocation record,
                        @Nullable net.minecraft.resources.ResourceLocation requires) {
    }

    @Nullable
    public Mural mural(String id) {
        for (Mural mural : murals) {
            if (mural.id().equals(id)) {
                return mural;
            }
        }
        return null;
    }

    @Nullable
    public Song song(String id) {
        for (Song song : songs) {
            if (song.id().equals(id)) {
                return song;
            }
        }
        return null;
    }

    @Nullable
    public Relic relic(String id) {
        for (Relic relic : relics) {
            if (relic.id().equals(id)) {
                return relic;
            }
        }
        return null;
    }

    /** ボスが使う場所の組（なければ空）。 */
    public List<BlockPos> bossMarks(String name) {
        return bossMarks.getOrDefault(name, List.of());
    }
    public static final String SEAL_PILLARS = "pillars";
    public static final String SEAL_LOST_WOODS = "lost_woods";
    /**
     * 11月24日のご指示「時間が掛からない」【補完】：その階の名のある魔物（宝箱の守り手）をすべて倒した印（人ごと。日が変わっても
     * 消えない）。{@code lost_woods+guardians} のように、{@code +} でつないで、いくつも求められる。
     */
    public static final String SEAL_GUARDIANS = "guardians";
    /** Phase 8 その2（3階）：その階の水門（ボスの部屋の排水 {@link #DRAIN} をのぞく）がすべて開いた（みんなで同じ。その日のうち）。 */
    public static final String SEAL_FLOODGATES = "floodgates";
    /** ボスの部屋の排水のハンドル（ボスが使う。開いたままにならない）。 */
    public static final String DRAIN = "drain";

    /**
     * 水門の組（Phase 8 その2：3階のギミック。Phase 0-A 9章「離れた部屋の水門を、複数人が声をかけ合って同時に操作し、水の流れを
     * 変える」）。{@code valves} の2つのハンドルを、決まった秒数のうちに両方回すと開き、{@code drains} の水の区画の水が引く。
     * {@code after} は、先に開いていないと回せない水門（水の底のハンドルを、泳いで回せないように。なければ ""）【補完】。
     * {@code doors} は、開くと上がる扉（水門の扉。水を引いたあとで消え、閉じるとき水を戻す前に戻る）。
     *
     * <p>11月30日（ゲーム体験改善の3階「どの水路を抜くかで、開く道と沈む道が変わる」【提案】）：</p>
     * <ul>
     *   <li>{@code single}：ひとりで回せる水門（{@code valves} のどちらか1つを回すと開く）。封印の条件には数えない</li>
     *   <li>{@code seconds}：開いてから、この秒数で閉じる（水が戻る。0 なら、その日のうちは開いたまま）。閉じるとき、引いた水の
     *       区画の中にいる人は、いちばん近いハンドルの前へ押し戻される</li>
     *   <li>{@code floods}・{@code closes}：開くと、この水の区画に水を入れ、この扉を閉じる（近道を開けると、宝の部屋が沈む）。
     *       一度開くと、その日のうちは戻らない（進行日が変わると、水を引いて扉を上げる）</li>
     *   <li>{@code flood_exit}：沈める区画の中にいた人を押し出す所（扉の外。なければ、いちばん近いハンドルの前）【補完】</li>
     * </ul>
     */
    public record Floodgate(String id, String name, List<BlockPos> valves, List<String> drains, String after, List<Door> doors,
                            boolean single, int seconds, List<String> floods, List<Door> closes, @Nullable BlockPos floodExit) {
        /** 封印の条件（floodgates）に数える水門か（ボスの部屋の排水と、ひとりで回せる水門は数えない）。 */
        public boolean sealed() {
            return !DRAIN.equals(id) && !single;
        }
    }

    /** 水門の扉（{@code min}〜{@code max} の箱を、{@code block} のブロックでふさぐ。階の座標）。 */
    public record Door(BlockPos min, BlockPos max, net.minecraft.resources.ResourceLocation block) {
    }

    /** 水の区画。{@code min}〜{@code max}（階の座標）の中の、高さ {@code low} より上・{@code high} までの水を、引く・戻す。 */
    public record WaterSection(String id, BlockPos min, BlockPos max, int low, int high) {
    }

    /** 水門の扉の一覧（{@code doors}・{@code closes}）を読む。 */
    private static List<Door> doorList(JsonObject g, String key) {
        List<Door> doors = new ArrayList<>();
        for (JsonElement d : Json.optionalArray(g, key)) {
            JsonObject door = Json.asObject(d, "floodgates." + key);
            JsonArray b = Json.array(door, "box");
            if (b.size() != 6) {
                throw new DefinitionException("「floodgates." + key + ".box」は [x0, y0, z0, x1, y1, z1] の6つの数にしてください");
            }
            int[] v = new int[6];
            for (int i = 0; i < 6; i++) {
                v[i] = (int) Math.floor(Json.asNumber(b.get(i), "floodgates." + key + ".box"));
            }
            doors.add(new Door(new BlockPos(Math.min(v[0], v[3]), Math.min(v[1], v[4]), Math.min(v[2], v[5])),
                    new BlockPos(Math.max(v[0], v[3]), Math.max(v[1], v[4]), Math.max(v[2], v[5])), Json.id(door, "block")));
        }
        return List.copyOf(doors);
    }

    @Nullable
    public Floodgate floodgate(String id) {
        for (Floodgate gate : floodgates) {
            if (gate.id().equals(id)) {
                return gate;
            }
        }
        return null;
    }

    @Nullable
    public WaterSection waterSection(String id) {
        for (WaterSection section : waterSections) {
            if (section.id().equals(id)) {
                return section;
            }
        }
        return null;
    }

    /** 霧（クライアントの見え方）。色は 0xRRGGBB（−1 は空の色のまま）。{@code sky}・{@code weather} は 6階から（なければ ""）。 */
    public record Environment(float fogStart, float fogEnd, int fogColor, String sky, String weather, boolean silent,
                              List<FogZone> thickFog, boolean lanternClears) {
    }

    /**
     * 11月30日（ゲーム体験改善の2階「獣道」）：霧が特に濃い所（{@code box} は階の座標）。中では霧が {@code start}〜{@code end}
     * になる（ふちの6ブロックで、なめらかに変わる）。
     */
    public record FogZone(AABB box, float start, float end) {
    }

    /** 迷いの森の出口。{@code box} に出たとき、正しい出口でなく、または区画がまだつながっていなければ、{@code entry} へ戻される。 */
    public record Exit(String id, AABB box, BlockPos post, boolean correct) {
    }

    /**
     * 迷いの森の区画。{@code box} の中から出口へ出ると戻される（正しい出口の灯台に結び目の灯を置くまで）。鐘を鳴らすと、
     * {@code echoDelay} 秒あとに正しい出口からこだまが返る（鐘から {@code listenDistance} 以上離れた人に方角が分かる）。
     * {@code decoys} は、まぎらわしい低いこだまの数（奥の区画ほど多い）。
     */
    public record LostWoods(String id, String name, AABB box, FloorDef.Spot entry, BlockPos bell, double listenDistance,
                            int echoDelay, int decoys, List<Exit> exits) {
        @Nullable
        public Exit correctExit() {
            for (Exit exit : exits) {
                if (exit.correct()) {
                    return exit;
                }
            }
            return null;
        }
    }

    /** 物語のきっかけになる所。 */
    public record StoryZone(String id, AABB box) {
    }

    /** 中継の灯。{@code arrive} は、道しるべの石から来たときに立つ所。 */
    public record Waypoint(int index, String id, String name, BlockPos pos, FloorDef.Spot arrive) {
    }

    /** 封印を通るのに、その条件（{@link #SEAL_PILLARS} など）が要るか。 */
    public boolean requires(String token) {
        return requires(sealRequires, token);
    }

    private static boolean requires(String seal, String token) {
        for (String t : seal.split("\\+")) {
            if (t.equals(token)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    public LostWoods lostWoods(String id) {
        for (LostWoods woods : lostWoods) {
            if (woods.id().equals(id)) {
                return woods;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- 読む

    public static FloorFeatures parse(JsonObject json) {
        Environment env = null;
        JsonObject e = Json.optionalObject(json, "environment");
        if (e != null) {
            JsonArray fog = Json.array(e, "fog");
            if (fog.size() != 2) {
                throw new DefinitionException("「environment.fog」は [始まり, 終わり] の2つの数にしてください");
            }
            int color = -1;
            String text = Json.optionalString(e, "fog_color", "");
            if (!text.isEmpty()) {
                try {
                    color = Integer.parseInt(text.startsWith("#") ? text.substring(1) : text, 16);
                } catch (NumberFormatException ex) {
                    throw new DefinitionException("「environment.fog_color」は #RRGGBB で書いてください");
                }
            }
            String sky = Json.optionalString(e, "sky", "");
            String weather = Json.optionalString(e, "weather", "");
            // 12月6日（17階）：garden（16階の空と同じ雲の上の空。世界の縁の壁はない。地平線が少し桃色）
            // 12月7日（18階）：sanctum（雲の上の空。地平線が金色に明るい。世界の縁の壁はない）
            // 12月7日（19階）：core（虚空。巨大な同心円の環がゆっくり回り、まん中の奥にリンク・コアの球がかすかに光る）
            // 12月7日（20階）：nexus（虚空の淡い灰白。遠くに細い環の影。リンク・コアの球はコアの間の上に描く）
            if (!sky.isEmpty() && !sky.equals("aurora") && !sky.equals("heaven") && !sky.equals("garden") && !sky.equals("sanctum")
                    && !sky.equals("core") && !sky.equals("nexus")) {
                throw new DefinitionException("「environment.sky」は aurora・heaven・garden・sanctum・core・nexus にしてください（今は " + sky + "）");
            }
            // 12月6日（17階）：花びら（petals。記憶の庭園に、花びらが舞う）。12月7日（18階）：金の光の粒（motes。ゆっくり昇る）
            // 12月7日（19階）：光の糸くず（threads。リンク・コアの外殻に、水色の光が横へ流れる）
            if (!weather.isEmpty() && !weather.equals("snow") && !weather.equals("embers") && !weather.equals("petals")
                    && !weather.equals("motes") && !weather.equals("threads")) {
                throw new DefinitionException("「environment.weather」は snow・embers・petals・motes・threads にしてください（今は " + weather + "）");
            }
            // 11月30日（2階）：霧が特に濃い所（獣道）と、灯を持つと霧の奥が見えるか
            List<FogZone> thick = new ArrayList<>();
            JsonArray thickArray = Json.optionalArray(e, "thick_fog");
            for (int i = 0; i < thickArray.size(); i++) {
                JsonObject t = Json.asObject(thickArray.get(i), "environment.thick_fog");
                JsonArray box = Json.array(t, "box");
                JsonArray tf = Json.array(t, "fog");
                if (box.size() != 6 || tf.size() != 2) {
                    throw new DefinitionException("「environment.thick_fog」は box に6つ・fog に2つの数を書いてください");
                }
                double[] v = new double[6];
                for (int k = 0; k < 6; k++) {
                    v[k] = Json.asNumber(box.get(k), "thick_fog.box");
                }
                thick.add(new FogZone(new AABB(Math.min(v[0], v[3]), Math.min(v[1], v[4]), Math.min(v[2], v[5]),
                        Math.max(v[0], v[3]) + 1, Math.max(v[1], v[4]) + 1, Math.max(v[2], v[5]) + 1),
                        (float) Json.asNumber(tf.get(0), "thick_fog.fog"), (float) Json.asNumber(tf.get(1), "thick_fog.fog")));
            }
            env = new Environment((float) Json.asNumber(fog.get(0), "fog"), (float) Json.asNumber(fog.get(1), "fog"), color, sky, weather,
                    Json.optionalBoolean(e, "silent", false), List.copyOf(thick), Json.optionalBoolean(e, "lantern_clears", false));
        }
        List<LostWoods> woods = new ArrayList<>();
        JsonArray woodsArray = Json.optionalArray(json, "lost_woods");
        for (int i = 0; i < woodsArray.size(); i++) {
            JsonObject w = Json.asObject(woodsArray.get(i), "lost_woods");
            List<Exit> exits = new ArrayList<>();
            JsonArray exitArray = Json.array(w, "exits");
            int correct = 0;
            for (int k = 0; k < exitArray.size(); k++) {
                JsonObject x = Json.asObject(exitArray.get(k), "lost_woods.exits");
                Exit exit = new Exit(Json.string(x, "id"), box(Json.array(x, "box"), "exits.box"),
                        FloorDef.blockPos(Json.array(x, "post"), "exits.post"), x.has("correct") && x.get("correct").getAsBoolean());
                correct += exit.correct() ? 1 : 0;
                exits.add(exit);
            }
            if (correct != 1) {
                throw new DefinitionException("迷いの森「" + Json.string(w, "id") + "」の正しい出口は1つにしてください（" + correct + "）");
            }
            JsonObject entry = Json.object(w, "entry");
            woods.add(new LostWoods(Json.string(w, "id"), Json.string(w, "name"), box(Json.array(w, "box"), "lost_woods.box"),
                    new FloorDef.Spot(FloorDef.vec(Json.array(entry, "pos"), "entry.pos"),
                            (float) Json.optionalDouble(entry, "yaw", 0.0, -360.0, 360.0)),
                    FloorDef.blockPos(Json.array(w, "bell"), "lost_woods.bell"), Json.optionalDouble(w, "listen_distance", 12.0, 2.0, 128.0),
                    Json.optionalInt(w, "echo_delay", 3, 0, 30), Json.optionalInt(w, "decoys", 0, 0, 8), List.copyOf(exits)));
        }
        List<Waypoint> waypoints = new ArrayList<>();
        JsonArray wpArray = Json.optionalArray(json, "waypoints");
        for (int i = 0; i < wpArray.size(); i++) {
            JsonObject p = Json.asObject(wpArray.get(i), "waypoints");
            JsonObject arrive = Json.object(p, "arrive");
            waypoints.add(new Waypoint(i, Json.string(p, "id"), Json.string(p, "name"), FloorDef.blockPos(Json.array(p, "pos"), "waypoints.pos"),
                    new FloorDef.Spot(FloorDef.vec(Json.array(arrive, "pos"), "arrive.pos"),
                            (float) Json.optionalDouble(arrive, "yaw", 0.0, -360.0, 360.0))));
        }
        JsonArray stone = Json.optionalArray(json, "travel_stone");
        BlockPos travel = stone.size() == 3 ? FloorDef.blockPos(stone, "travel_stone") : null;
        String seal = Json.optionalString(json, "seal_requires", SEAL_PILLARS);
        for (String token : seal.split("\\+")) {
            if (!token.equals(SEAL_PILLARS) && !token.equals(SEAL_LOST_WOODS) && !token.equals(SEAL_GUARDIANS)
                    && !token.equals(SEAL_FLOODGATES) && !token.equals(SEAL_MURALS) && !token.equals(SEAL_STATUES)
                    && !token.equals(SEAL_LIGHTS) && !token.equals(SEAL_PASSPHRASE) && !token.equals(SEAL_BELLS)
                    && !token.equals(SEAL_LINEAGE) && !token.equals(SEAL_LAMPS) && !token.equals(SEAL_TRACKS) && !token.equals(SEAL_FORGE)
                    && !token.equals(SEAL_ARCHIVE) && !token.equals(SEAL_BULKHEAD) && !token.equals(SEAL_KNOTS)
                    && !token.equals(SEAL_BRIDGES) && !token.equals(SEAL_BLOOMS) && !token.equals(SEAL_OATH)
                    && !token.equals(SEAL_CIRCUITS)) {
                throw new DefinitionException("「seal_requires」は pillars・lost_woods・guardians・floodgates・murals・statues・lights・passphrase・bells・lineage・lamps・tracks・forge・archive・bulkhead・knots・bridges・blooms・oath・circuits を"
                        + " + でつないだものにしてください（今は "
                        + seal + "）");
            }
        }
        List<WaterSection> sections = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "water_sections")) {
            JsonObject w = Json.asObject(element, "water_sections");
            JsonArray b = Json.array(w, "box");
            if (b.size() != 6) {
                throw new DefinitionException("「water_sections.box」は [x0, y0, z0, x1, y1, z1] の6つの数にしてください");
            }
            int[] v = new int[6];
            for (int i = 0; i < 6; i++) {
                v[i] = (int) Math.floor(Json.asNumber(b.get(i), "water_sections.box"));
            }
            sections.add(new WaterSection(Json.string(w, "id"), new BlockPos(Math.min(v[0], v[3]), Math.min(v[1], v[4]), Math.min(v[2], v[5])),
                    new BlockPos(Math.max(v[0], v[3]), Math.max(v[1], v[4]), Math.max(v[2], v[5])),
                    Json.intInRange(w, "low", -64, 512), Json.intInRange(w, "high", -64, 512)));
        }
        List<Floodgate> gates = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "floodgates")) {
            JsonObject g = Json.asObject(element, "floodgates");
            JsonArray valveArray = Json.array(g, "valves");
            if (valveArray.size() != 2) {
                throw new DefinitionException("「floodgates.valves」は、ハンドル2つの位置にしてください");
            }
            List<BlockPos> valves = new ArrayList<>();
            for (JsonElement v : valveArray) {
                valves.add(FloorDef.blockPos(v.getAsJsonArray(), "floodgates.valves"));
            }
            List<String> drains = new ArrayList<>();
            for (JsonElement d : Json.optionalArray(g, "drains")) {
                String id = d.getAsString();
                boolean known = false;
                for (WaterSection section : sections) {
                    known |= section.id().equals(id);
                }
                if (!known) {
                    throw new DefinitionException("「floodgates.drains」の " + id + " が「water_sections」にありません");
                }
                drains.add(id);
            }
            List<Door> doors = doorList(g, "doors");
            // 11月30日：開くと水を入れる区画（floods）と、閉じる扉（closes）
            List<String> floods = new ArrayList<>();
            for (JsonElement d : Json.optionalArray(g, "floods")) {
                String id = d.getAsString();
                if (sections.stream().noneMatch(section -> section.id().equals(id))) {
                    throw new DefinitionException("「floodgates.floods」の " + id + " が「water_sections」にありません");
                }
                floods.add(id);
            }
            gates.add(new Floodgate(Json.string(g, "id"), Json.optionalString(g, "name", ""), List.copyOf(valves), List.copyOf(drains),
                    Json.optionalString(g, "after", ""), List.copyOf(doors), Json.optionalBoolean(g, "single", false),
                    Json.optionalInt(g, "seconds", 0, 0, 3600), List.copyOf(floods), doorList(g, "closes"),
                    g.has("flood_exit") ? FloorDef.blockPos(Json.array(g, "flood_exit"), "floodgates.flood_exit") : null));
        }
        for (Floodgate gate : gates) {
            if (!gate.after().isEmpty() && gates.stream().noneMatch(other -> other.id().equals(gate.after()))) {
                throw new DefinitionException("「floodgates.after」の " + gate.after() + " が「floodgates」にありません");
            }
        }
        if (requires(seal, SEAL_FLOODGATES) && gates.isEmpty()) {
            throw new DefinitionException("「seal_requires」が floodgates なのに、「floodgates」がありません");
        }
        if (requires(seal, SEAL_LOST_WOODS) && woods.isEmpty()) {
            throw new DefinitionException("「seal_requires」が lost_woods なのに、「lost_woods」がありません");
        }
        List<StoryZone> zones = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "story_zones")) {
            JsonObject z = Json.asObject(element, "story_zones");
            zones.add(new StoryZone(Json.string(z, "id"), box(Json.array(z, "box"), "story_zones.box")));
        }
        // 11月24日（4階）：壁画・音の順番・物語の品・ボスの場所
        List<Mural> murals = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "murals")) {
            JsonObject m = Json.asObject(element, "murals");
            List<Panel> panels = new ArrayList<>();
            for (JsonElement pe : Json.array(m, "panels")) {
                JsonObject p = Json.asObject(pe, "murals.panels");
                panels.add(new Panel(FloorDef.blockPos(Json.array(p, "pos"), "murals.panels.pos"), Json.intInRange(p, "piece", 0, 63),
                        Json.optionalInt(p, "answer", 0, 0, 3)));
            }
            if (panels.isEmpty()) {
                throw new DefinitionException("壁画「" + Json.string(m, "id") + "」にパネルがありません");
            }
            murals.add(new Mural(Json.string(m, "id"), Json.optionalString(m, "name", ""), List.copyOf(panels),
                    Json.optionalString(m, "text", ""), door(Json.optionalObject(m, "door"), "murals.door"),
                    Json.optionalBoolean(m, "display", false)));
        }
        List<Song> songs = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "songs")) {
            JsonObject g = Json.asObject(element, "songs");
            List<BlockPos> plates = new ArrayList<>();
            for (JsonElement pe : Json.array(g, "plates")) {
                plates.add(FloorDef.blockPos(pe.getAsJsonArray(), "songs.plates"));
            }
            if (plates.size() < 2 || plates.size() > 8) {
                throw new DefinitionException("音の順番「" + Json.string(g, "id") + "」の音の床は2〜8にしてください");
            }
            songs.add(new Song(Json.string(g, "id"), Json.optionalString(g, "name", ""), FloorDef.blockPos(Json.array(g, "chime"), "songs.chime"),
                    List.copyOf(plates), Json.optionalInt(g, "length", 3, 2, 8), door(Json.optionalObject(g, "door"), "songs.door")));
        }
        List<Relic> relics = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "relics")) {
            JsonObject r = Json.asObject(element, "relics");
            // 11月28日（9階）：record は、受け取ったときに記録帳に残す古代記録（女王の書簡）
            // 11月30日（10階）：requires は、受け取れるようになる物語フラグ（NULLの通信記録は、女王を倒してから）
            relics.add(new Relic(Json.string(r, "id"), FloorDef.blockPos(Json.array(r, "pos"), "relics.pos"), Json.idList(r, "items"),
                    Json.id(r, "flag"), Json.optionalString(r, "event", ""), Json.optionalId(r, "quest"), Json.optionalId(r, "record"),
                    Json.optionalId(r, "requires")));
        }
        java.util.Map<String, List<BlockPos>> marks = new java.util.LinkedHashMap<>();
        JsonObject markObject = Json.optionalObject(json, "boss_marks");
        if (markObject != null) {
            for (String key : markObject.keySet()) {
                List<BlockPos> list = new ArrayList<>();
                for (JsonElement pe : Json.array(markObject, key)) {
                    list.add(FloorDef.blockPos(pe.getAsJsonArray(), "boss_marks." + key));
                }
                marks.put(key, List.copyOf(list));
            }
        }
        if (requires(seal, SEAL_MURALS) && murals.stream().noneMatch(m -> !m.display())) {
            throw new DefinitionException("「seal_requires」が murals なのに、「murals」がありません");
        }
        // 11月24日（5階）：奈落。階の中のこの高さ（y）より下へ落ちた人は、ともした中継の灯（なければ入口）へ戻される
        int abyss = json.has("abyss_y") ? Json.optionalInt(json, "abyss_y", 0, -64, 384) : NO_ABYSS;
        // 11月25日（6階）：熱の炉と記憶の氷像
        List<Hearth> hearths = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "hearths")) {
            JsonObject h = Json.asObject(element, "hearths");
            hearths.add(new Hearth(Json.string(h, "id"), Json.optionalString(h, "name", ""), FloorDef.blockPos(Json.array(h, "pos"), "hearths.pos")));
        }
        List<MemoryStatue> statues = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "memory_statues")) {
            JsonObject m = Json.asObject(element, "memory_statues");
            statues.add(new MemoryStatue(Json.string(m, "id"), Json.optionalString(m, "name", ""),
                    FloorDef.blockPos(Json.array(m, "pos"), "memory_statues.pos"), Json.id(m, "event")));
        }
        if (requires(seal, SEAL_STATUES) && statues.isEmpty()) {
            throw new DefinitionException("「seal_requires」が statues なのに、「memory_statues」がありません");
        }
        if (statues.size() > 16) {
            throw new DefinitionException("「memory_statues」は16までにしてください");
        }
        List<LightMaze> mazes = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "light_mazes")) {
            JsonObject m = Json.asObject(element, "light_mazes");
            String dirText = Json.string(m, "direction");
            net.minecraft.core.Direction dir = net.minecraft.core.Direction.byName(dirText);
            if (dir == null || dir.getAxis().isVertical()) {
                throw new DefinitionException("「light_mazes.direction」は north・south・east・west のどれかにしてください（今は " + dirText + "）");
            }
            List<Mirror> mirrors = new ArrayList<>();
            for (JsonElement me : Json.array(m, "mirrors")) {
                JsonObject mo = Json.asObject(me, "light_mazes.mirrors");
                mirrors.add(new Mirror(FloorDef.blockPos(Json.array(mo, "pos"), "mirrors.pos"), Json.optionalBoolean(mo, "slash", true)));
            }
            if (mirrors.isEmpty() || mirrors.size() > 32) {
                throw new DefinitionException("「light_mazes.mirrors」は1〜32にしてください");
            }
            Summon summon = null;
            JsonObject so = Json.optionalObject(m, "summon");
            if (so != null) {
                List<BlockPos> spots = new ArrayList<>();
                for (JsonElement se : Json.array(so, "spots")) {
                    spots.add(FloorDef.blockPos(se.getAsJsonArray(), "light_mazes.summon.spots"));
                }
                if (spots.isEmpty()) {
                    throw new DefinitionException("「light_mazes.summon.spots」が空です");
                }
                summon = new Summon(Json.id(so, "enemy"), Json.optionalInt(so, "count", 1, 1, 8), List.copyOf(spots),
                        Json.optionalString(so, "text", ""));
            }
            mazes.add(new LightMaze(Json.string(m, "id"), Json.optionalString(m, "name", ""), FloorDef.blockPos(Json.array(m, "source"),
                    "light_mazes.source"), dir, FloorDef.blockPos(Json.array(m, "target"), "light_mazes.target"), List.copyOf(mirrors),
                    door(Json.optionalObject(m, "door"), "light_mazes.door"), Json.optionalBoolean(m, "optional", false), summon));
        }
        if (requires(seal, SEAL_LIGHTS) && mazes.isEmpty()) {
            throw new DefinitionException("「seal_requires」が lights なのに、「light_mazes」がありません");
        }
        Passphrase passphrase = null;
        JsonObject pp = Json.optionalObject(json, "passphrase");
        if (pp != null) {
            passphrase = new Passphrase(box(Json.array(pp, "area"), "passphrase.area"), Json.optionalInt(pp, "seconds", 20, 5, 120));
        }
        if (requires(seal, SEAL_PASSPHRASE) && passphrase == null) {
            throw new DefinitionException("「seal_requires」が passphrase なのに、「passphrase」がありません");
        }
        List<BellGroup> bellGroups = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(json, "bells")) {
            JsonObject g = Json.asObject(element, "bells");
            List<Bell> list = new ArrayList<>();
            for (JsonElement be : Json.array(g, "bells")) {
                JsonObject b = Json.asObject(be, "bells.bells");
                list.add(new Bell(FloorDef.blockPos(Json.array(b, "pos"), "bells.pos"), Json.string(b, "mark"), Json.string(b, "name"),
                        Json.optionalString(b, "where", "")));
            }
            if (list.size() < 2 || list.size() > 8) {
                throw new DefinitionException("「bells.bells」は2〜8にしてください（" + Json.string(g, "id") + "）");
            }
            List<Door> opens = new ArrayList<>();
            for (JsonElement oe : Json.optionalArray(g, "opens")) {
                opens.add(door(Json.asObject(oe, "bells.opens"), "bells.opens"));
            }
            List<Door> raises = new ArrayList<>();
            for (JsonElement re : Json.optionalArray(g, "raises")) {
                raises.add(door(Json.asObject(re, "bells.raises"), "bells.raises"));
            }
            JsonArray holdArray = Json.optionalArray(g, "hold");
            bellGroups.add(new BellGroup(Json.string(g, "id"), Json.optionalString(g, "name", ""),
                    FloorDef.blockPos(Json.array(g, "stele"), "bells.stele"), Json.optionalInt(g, "seconds", 120, 10, 900),
                    Json.optionalBoolean(g, "sound", false), List.copyOf(list), List.copyOf(opens), List.copyOf(raises),
                    holdArray.size() == 6 ? box(holdArray, "bells.hold") : null));
        }
        if (requires(seal, SEAL_BELLS) && bellGroups.isEmpty()) {
            throw new DefinitionException("「seal_requires」が bells なのに、「bells」がありません");
        }
        Lake lake = null;
        JsonObject lk = Json.optionalObject(json, "lake");
        if (lk != null) {
            lake = new Lake(Json.optionalInt(lk, "ice_y", 24, 1, 300), Json.optionalInt(lk, "rescue_seconds", 4, 1, 60));
        }
        Lineage lineage = lineage(Json.optionalObject(json, "lineage"));
        if (requires(seal, SEAL_LINEAGE) && (lineage == null || lineage.portraits().isEmpty())) {
            throw new DefinitionException("「seal_requires」が lineage なのに、「lineage」の肖像画がありません");
        }
        MemoryLamps lamps = memoryLamps(Json.optionalObject(json, "memory_lamps"));
        if (requires(seal, SEAL_LAMPS) && (lamps == null || lamps.groups().isEmpty())) {
            throw new DefinitionException("「seal_requires」が lamps なのに、「memory_lamps」の組がありません");
        }
        Heat heat = heat(Json.optionalObject(json, "heat"));
        Tracks tracks = tracks(Json.optionalObject(json, "tracks"));
        if (requires(seal, SEAL_TRACKS) && (tracks == null || tracks.required().isEmpty())) {
            throw new DefinitionException("「seal_requires」が tracks なのに、「tracks」に required の線路がありません");
        }
        Forge forge = forge(Json.optionalObject(json, "forge"));
        if (requires(seal, SEAL_FORGE) && (forge == null || forge.gates().isEmpty())) {
            throw new DefinitionException("「seal_requires」が forge なのに、「forge」に門（gates）がありません");
        }
        Archive archive = archive(Json.optionalObject(json, "archive"));
        if (requires(seal, SEAL_ARCHIVE) && (archive == null || archive.gates().isEmpty())) {
            throw new DefinitionException("「seal_requires」が archive なのに、「archive」に門（gates）がありません");
        }
        Bulkhead bulkhead = bulkhead(Json.optionalObject(json, "bulkhead"));
        if (requires(seal, SEAL_BULKHEAD) && (bulkhead == null || bulkhead.consoles().isEmpty())) {
            throw new DefinitionException("「seal_requires」が bulkhead なのに、「bulkhead」に封印盤（consoles）がありません");
        }
        Nexus nexus = nexus(Json.optionalObject(json, "nexus"));
        if (requires(seal, SEAL_KNOTS) && (nexus == null || nexus.gates().isEmpty())) {
            throw new DefinitionException("「seal_requires」が knots なのに、「nexus」に結び門（gates）がありません");
        }
        Sky sky = sky(Json.optionalObject(json, "sky"));
        if (requires(seal, SEAL_BRIDGES) && (sky == null || sky.required().isEmpty())) {
            throw new DefinitionException("「seal_requires」が bridges なのに、「sky」に灯の橋（required の橋）がありません");
        }
        Garden garden = garden(Json.optionalObject(json, "garden"));
        if (requires(seal, SEAL_BLOOMS) && (garden == null || garden.great() == null)) {
            throw new DefinitionException("「seal_requires」が blooms なのに、「garden」に大つぼみの門（total の門）がありません");
        }
        Sanctum sanctum = sanctum(Json.optionalObject(json, "sanctum"));
        if (requires(seal, SEAL_OATH) && (sanctum == null || sanctum.phrases().isEmpty())) {
            throw new DefinitionException("「seal_requires」が oath なのに、「sanctum」に誓いの欠片（phrases）がありません");
        }
        Core core = core(Json.optionalObject(json, "core"));
        if (requires(seal, SEAL_CIRCUITS) && (core == null || core.circuits().isEmpty())) {
            throw new DefinitionException("「seal_requires」が circuits なのに、「core」に循環路（circuits）がありません");
        }
        return new FloorFeatures(env, List.copyOf(woods), List.copyOf(waypoints), travel, seal, List.copyOf(zones), List.copyOf(gates),
                List.copyOf(sections), List.copyOf(murals), List.copyOf(songs), List.copyOf(relics), java.util.Map.copyOf(marks), abyss,
                List.copyOf(hearths), List.copyOf(statues), List.copyOf(mazes), passphrase, List.copyOf(bellGroups), lake, lineage,
                FloorRoute.parse(json), lamps, heat, tracks, forge, archive, bulkhead, nexus, sky, garden, sanctum, core,
                finale(Json.optionalObject(json, "finale")));
    }

    /** 20階の最終決戦の戦場を読む（なければ null）。 */
    @Nullable
    private static Finale finale(@Nullable JsonObject o) {
        if (o == null) {
            return null;
        }
        List<Ring> rings = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(o, "rings")) {
            JsonObject r = Json.asObject(element, "finale.rings");
            String id = Json.string(r, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「finale.rings」の id「" + id + "」が重なっています");
            }
            List<Vec3> spawns = new ArrayList<>();
            for (JsonElement e : Json.optionalArray(r, "spawns")) {
                spawns.add(FloorDef.vec(e.getAsJsonArray(), "finale.rings.spawns"));
            }
            if (spawns.isEmpty()) {
                throw new DefinitionException("「finale.rings」の「" + id + "」に、白の眷属の湧く所（spawns）がありません");
            }
            rings.add(new Ring(id, Json.optionalString(r, "name", id), Json.id(r, "projection"),
                    FloorDef.vec(Json.array(r, "center"), "finale.rings.center"), Json.optionalDouble(r, "radius", 30.0, 8.0, 80.0),
                    finaleSpot(Json.object(r, "arrive"), "finale.rings.arrive"), List.copyOf(spawns), Json.optionalString(r, "marks", "")));
        }
        if (rings.size() != 4) {
            throw new DefinitionException("「finale.rings」は四つの環（sever・oblivion・silence・null）にしてください（今は " + rings.size() + "）");
        }
        List<Beacon> beacons = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(o, "beacons")) {
            JsonObject b = Json.asObject(element, "finale.beacons");
            beacons.add(new Beacon(Json.string(b, "id"), Json.optionalString(b, "name", ""), FloorDef.blockPos(Json.array(b, "pos"),
                    "finale.beacons.pos"), Json.optionalBoolean(b, "lit", false)));
        }
        List<BlockPos> boxes = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(o, "supply_boxes")) {
            boxes.add(FloorDef.blockPos(element.getAsJsonArray(), "finale.supply_boxes"));
        }
        JsonArray size = Json.optionalArray(o, "wave_size");
        int waveMin = size.size() >= 1 ? (int) Math.round(Json.asNumber(size.get(0), "finale.wave_size")) : 4;
        int waveMax = size.size() >= 2 ? (int) Math.round(Json.asNumber(size.get(1), "finale.wave_size")) : waveMin;
        if (waveMin < 0 || waveMax < waveMin || waveMax > 40) {
            throw new DefinitionException("「finale.wave_size」は [少ない, 多い]（0〜40）にしてください");
        }
        FloorDef.Scaling scaling = new FloorDef.Scaling(Json.optionalDouble(o, "attack_per_extra_player", 0.04, 0.0, 1.0),
                Json.optionalDouble(o, "pace_per_extra_player", 0.02, 0.0, 0.5), 0,
                Json.optionalInt(o, "hp_min_players", 2, 1, 64));
        return new Finale(FloorDef.vec(Json.array(o, "center"), "finale.center"), Json.optionalDouble(o, "radius", 38.0, 8.0, 120.0),
                FloorDef.vec(Json.array(o, "core"), "finale.core"), Json.optionalDouble(o, "core_radius", 10.0, 1.0, 60.0),
                finaleSpot(Json.object(o, "arrival"), "finale.arrival"), finaleSpot(Json.object(o, "hall"), "finale.hall"),
                List.copyOf(beacons), Json.optionalInt(o, "conelia_beacon", 6, 0, 63), List.copyOf(rings),
                Json.optionalInt(o, "half_seconds", 600, 30, 7200), Json.optionalInt(o, "all_seconds", 1200, 30, 7200),
                Json.optionalInt(o, "two_team_max", 30, 1, 400), Json.optionalDouble(o, "ring_quota", 0.15, 0.01, 0.25),
                Json.optionalInt(o, "wave_seconds", 45, 5, 600), waveMin, waveMax, Json.optionalInt(o, "wave_cap", 14, 0, 80), scaling,
                Json.optionalDouble(o, "hp_per_extra_player", 0.45, 0.0, 4.0),
                // 12月7日（その19の2）：段階2「白の侵攻」の長さと、NULL を削れる下限・前線の補給箱の所
                Json.optionalInt(o, "invasion_seconds", 600, 30, 7200), Json.optionalDouble(o, "invasion_floor", 0.2, 0.0, 0.9),
                List.copyOf(boxes));
    }

    private static FloorDef.Spot finaleSpot(JsonObject json, String name) {
        return new FloorDef.Spot(FloorDef.vec(Json.array(json, "pos"), name), (float) Json.optionalDouble(json, "yaw", 0.0, -360.0, 360.0));
    }

    /** 17階の記憶の花・つぼみの門・白い花の野を読む（なければ null）。 */
    @Nullable
    private static Garden garden(@Nullable JsonObject o) {
        if (o == null) {
            return null;
        }
        List<BudGate> gates = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        int totals = 0;
        for (JsonElement element : Json.optionalArray(o, "gates")) {
            JsonObject g = Json.asObject(element, "garden.gates");
            String id = Json.string(g, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「garden.gates」の id「" + id + "」が重なっています");
            }
            JsonArray basin = Json.optionalArray(g, "basin");
            boolean total = Json.optionalBoolean(g, "total", false);
            if (total) {
                totals++;
            }
            List<BlockPos> blooms = new ArrayList<>();
            for (JsonElement b : Json.optionalArray(g, "blooms")) {
                blooms.add(FloorDef.blockPos(b.getAsJsonArray(), "garden.gates.blooms"));
            }
            gates.add(new BudGate(id, Json.optionalString(g, "name", id), Json.optionalString(g, "where", ""),
                    door(Json.object(g, "door"), "garden.gates.door"), FloorDef.blockPos(Json.array(g, "center"), "garden.gates.center"),
                    Json.optionalDouble(g, "radius", 24.0, 2.0, 200.0), Json.optionalInt(g, "need", 3, 1, 200),
                    basin.size() == 3 ? FloorDef.blockPos(basin, "garden.gates.basin") : null, List.copyOf(blooms), total));
        }
        if (totals > 1) {
            throw new DefinitionException("「garden.gates」の total の門（大つぼみの門）は1つにしてください");
        }
        List<MemoryFlower> flowers = new ArrayList<>();
        java.util.Set<BlockPos> at = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(o, "flowers")) {
            JsonObject f = Json.asObject(element, "garden.flowers");
            BlockPos pos = FloorDef.blockPos(Json.array(f, "pos"), "garden.flowers.pos");
            if (!at.add(pos)) {
                throw new DefinitionException("「garden.flowers」の位置 " + pos.toShortString() + " が重なっています");
            }
            String kind = Json.optionalString(f, "kind", MemoryFlower.ANCIENT);
            if (!kind.equals(MemoryFlower.ANCIENT) && !kind.equals(MemoryFlower.PLAYER) && !kind.equals(MemoryFlower.EMPTY)
                    && !kind.equals(MemoryFlower.WHITE)) {
                throw new DefinitionException("「garden.flowers.kind」は ancient・player・empty・white にしてください（今は " + kind + "）");
            }
            flowers.add(new MemoryFlower(pos, kind, Json.optionalString(f, "key", ""), Json.optionalInt(f, "floor", 0, 0, 99)));
        }
        List<AABB> white = new ArrayList<>();
        for (JsonElement e : Json.optionalArray(o, "white_fields")) {
            white.add(box(e.getAsJsonArray(), "garden.white_fields"));
        }
        JsonArray noa = Json.optionalArray(o, "noa");
        Vec3 noaAt = null;
        float noaYaw = 0.0F;
        if (noa.size() >= 3) {
            noaAt = new Vec3(Json.asNumber(noa.get(0), "garden.noa"), Json.asNumber(noa.get(1), "garden.noa"), Json.asNumber(noa.get(2), "garden.noa"));
            noaYaw = noa.size() >= 4 ? (float) Json.asNumber(noa.get(3), "garden.noa") : 0.0F;
        }
        return new Garden(List.copyOf(gates), List.copyOf(flowers), List.copyOf(white), Json.optionalInt(o, "white_seconds", 8, 1, 120),
                Json.optionalInt(o, "oblivion_seconds", 6, 1, 120), Json.optionalInt(o, "pair_seconds", 8, 0, 600),
                Json.optionalInt(o, "basin_seconds", 3, 1, 30), Json.optionalInt(o, "basin_cooldown_seconds", 6, 0, 120),
                Json.optionalDouble(o, "basin_radius", 2.2, 0.5, 8.0), noaAt, noaYaw, Json.optionalInt(o, "cloud_y", 28, -64, 256));
    }

    /** 18階の誓いの碑・逆さの回廊・天秤の扉・静寂の区画を読む（なければ null）。 */
    @Nullable
    private static Sanctum sanctum(@Nullable JsonObject o) {
        if (o == null) {
            return null;
        }
        List<OathPhrase> phrases = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(o, "phrases")) {
            JsonObject p = Json.asObject(element, "sanctum.phrases");
            String id = Json.string(p, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「sanctum.phrases」の id「" + id + "」が重なっています");
            }
            phrases.add(new OathPhrase(id, Json.optionalString(p, "text", id), Json.optionalString(p, "where", ""),
                    FloorDef.blockPos(Json.array(p, "slot"), "sanctum.phrases.slot"), FloorDef.blockPos(Json.array(p, "shrine"),
                    "sanctum.phrases.shrine")));
        }
        JsonObject g = Json.optionalObject(o, "gravity");
        Gravity gravity;
        if (g == null) {
            gravity = new Gravity(6, null, List.of(), List.of(), List.of());
        } else {
            List<GravityZone> zones = new ArrayList<>();
            for (JsonElement element : Json.optionalArray(g, "zones")) {
                JsonObject z = Json.asObject(element, "sanctum.gravity.zones");
                JsonObject cp = Json.object(z, "checkpoint");
                FloorDef.Spot checkpoint = new FloorDef.Spot(FloorDef.vec(Json.array(cp, "pos"), "sanctum.gravity.zones.checkpoint"),
                        (float) Json.optionalDouble(cp, "yaw", 0.0, -360.0, 360.0));
                int floorY = Json.optionalInt(z, "floor_y", 40, -64, 300);
                int ceilingY = Json.optionalInt(z, "ceiling_y", floorY + 12, -64, 300);
                zones.add(new GravityZone(Json.string(z, "id"), Json.optionalString(z, "name", ""), box(Json.array(z, "box"),
                        "sanctum.gravity.zones.box"), floorY, ceilingY, Json.optionalInt(z, "low", floorY - 4, -64, 300),
                        Json.optionalInt(z, "high", ceilingY + 3, -64, 320), checkpoint));
            }
            List<BlockPos> floors = new ArrayList<>();
            for (JsonElement e : Json.optionalArray(g, "floor_glyphs")) {
                floors.add(FloorDef.blockPos(e.getAsJsonArray(), "sanctum.gravity.floor_glyphs"));
            }
            List<BlockPos> ceilings = new ArrayList<>();
            for (JsonElement e : Json.optionalArray(g, "ceiling_glyphs")) {
                ceilings.add(FloorDef.blockPos(e.getAsJsonArray(), "sanctum.gravity.ceiling_glyphs"));
            }
            JsonArray wing = Json.optionalArray(g, "wing");
            gravity = new Gravity(Json.optionalInt(g, "lift", 6, 0, 30), wing.size() == 6 ? box(wing, "sanctum.gravity.wing") : null,
                    List.copyOf(zones), List.copyOf(floors), List.copyOf(ceilings));
        }
        List<Balance> balances = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(o, "balances")) {
            JsonObject b = Json.asObject(element, "sanctum.balances");
            balances.add(new Balance(Json.string(b, "id"), Json.optionalString(b, "name", ""), FloorDef.blockPos(Json.array(b, "floor"),
                    "sanctum.balances.floor"), FloorDef.blockPos(Json.array(b, "ceiling"), "sanctum.balances.ceiling"),
                    door(Json.object(b, "door"), "sanctum.balances.door"), Json.optionalInt(b, "hold_seconds", 2, 0, 60),
                    Json.optionalInt(b, "solo_hold_seconds", 10, 0, 120)));
        }
        List<Silence> silence = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(o, "silence")) {
            JsonObject v = Json.asObject(element, "sanctum.silence");
            silence.add(new Silence(Json.optionalString(v, "id", "silence"), box(Json.array(v, "box"), "sanctum.silence.box"),
                    Json.optionalBoolean(v, "complete", true)));
        }
        JsonArray room = Json.optionalArray(o, "oath_room");
        JsonArray noa = Json.optionalArray(o, "noa");
        Vec3 noaAt = null;
        float noaYaw = 0.0F;
        if (noa.size() >= 3) {
            noaAt = new Vec3(Json.asNumber(noa.get(0), "sanctum.noa"), Json.asNumber(noa.get(1), "sanctum.noa"),
                    Json.asNumber(noa.get(2), "sanctum.noa"));
            noaYaw = noa.size() >= 4 ? (float) Json.asNumber(noa.get(3), "sanctum.noa") : 0.0F;
        }
        JsonArray monument = Json.optionalArray(o, "monument");
        BlockPos mon = monument.size() == 3 ? FloorDef.blockPos(monument, "sanctum.monument")
                : phrases.isEmpty() ? BlockPos.ZERO : phrases.get(0).slot();
        return new Sanctum(List.copyOf(phrases), mon, door(Json.optionalObject(o, "door"), "sanctum.door"),
                room.size() == 6 ? box(room, "sanctum.oath_room") : null, gravity, List.copyOf(balances), List.copyOf(silence), noaAt,
                noaYaw, Json.optionalInt(o, "cloud_y", 28, -64, 256));
    }

    /** 19階の循環路・中枢の扉・門の間を読む（なければ null）。 */
    @Nullable
    private static Core core(@Nullable JsonObject o) {
        if (o == null) {
            return null;
        }
        List<Circuit> circuits = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(o, "circuits")) {
            JsonObject c = Json.asObject(element, "core.circuits");
            String id = Json.string(c, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「core.circuits」の id「" + id + "」が重なっています");
            }
            JsonArray from = Json.array(c, "from");
            JsonArray to = Json.array(c, "to");
            if (from.size() != 2 || to.size() != 2) {
                throw new DefinitionException("「core.circuits.from」と「to」は [x, z] の2つの数にしてください");
            }
            List<BlockPos> studs = new ArrayList<>();
            for (JsonElement e : Json.optionalArray(c, "studs")) {
                studs.add(FloorDef.blockPos(e.getAsJsonArray(), "core.circuits.studs"));
            }
            circuits.add(new Circuit(id, Json.optionalString(c, "name", id), FloorDef.blockPos(Json.array(c, "well"), "core.circuits.well"),
                    FloorDef.blockPos(Json.array(c, "node"), "core.circuits.node"),
                    new Vec3(Json.asNumber(from.get(0), "core.circuits.from"), 0.0, Json.asNumber(from.get(1), "core.circuits.from")),
                    new Vec3(Json.asNumber(to.get(0), "core.circuits.to"), 0.0, Json.asNumber(to.get(1), "core.circuits.to")),
                    List.copyOf(studs)));
        }
        List<Gate> gates = new ArrayList<>();
        java.util.Set<String> gateIds = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(o, "gates")) {
            JsonObject g = Json.asObject(element, "core.gates");
            String id = Json.string(g, "id");
            if (!gateIds.add(id)) {
                throw new DefinitionException("「core.gates」の id「" + id + "」が重なっています");
            }
            gates.add(new Gate(id, Json.optionalString(g, "name", id), Json.id(g, "keeper"), FloorDef.vec(Json.array(g, "center"),
                    "core.gates.center"), Json.optionalDouble(g, "radius", 22.0, 4.0, 80.0), door(Json.optionalObject(g, "seal"),
                    "core.gates.seal")));
        }
        JsonArray noa = Json.optionalArray(o, "noa");
        Vec3 noaAt = null;
        float noaYaw = 0.0F;
        if (noa.size() >= 3) {
            noaAt = new Vec3(Json.asNumber(noa.get(0), "core.noa"), Json.asNumber(noa.get(1), "core.noa"), Json.asNumber(noa.get(2), "core.noa"));
            noaYaw = noa.size() >= 4 ? (float) Json.asNumber(noa.get(3), "core.noa") : 0.0F;
        }
        JsonArray hall = Json.optionalArray(o, "hall");
        Vec3 hallAt = null;
        double hallR = 0.0;
        if (hall.size() >= 4) {
            hallAt = new Vec3(Json.asNumber(hall.get(0), "core.hall"), Json.asNumber(hall.get(1), "core.hall"), Json.asNumber(hall.get(2), "core.hall"));
            hallR = Json.asNumber(hall.get(3), "core.hall");
        }
        List<Integer> window = new ArrayList<>();
        for (JsonElement e : Json.optionalArray(o, "window_seconds")) {
            int v = (int) Math.round(Json.asNumber(e, "core.window_seconds"));
            if (v < 10 || v > 7200) {
                throw new DefinitionException("「core.window_seconds」は 10〜7200 の秒にしてください（今は " + v + "）");
            }
            window.add(v);
        }
        int need = Json.optionalInt(o, "need", 4, 0, 64);
        if (need > circuits.size()) {
            throw new DefinitionException("「core.need」（" + need + "）が、循環路の数（" + circuits.size() + "）より多いです");
        }
        return new Core(List.copyOf(circuits), need, Json.optionalDouble(o, "carry_range", 6.0, 1.0, 64.0),
                Json.optionalDouble(o, "end_range", 10.0, 1.0, 64.0), Json.optionalDouble(o, "erosion_width", 4.0, 0.0, 32.0),
                Json.optionalInt(o, "erosion_seconds", 6, 1, 120), Json.optionalInt(o, "erosion_stacks", 3, 1, 20),
                Json.optionalInt(o, "fade_seconds", 20, 1, 600), Json.optionalInt(o, "cp", 40, 0, 10000),
                Json.optionalDouble(o, "spirit_range", 8.0, 1.0, 32.0), Json.optionalInt(o, "ward_seconds", 20, 1, 600),
                door(Json.optionalObject(o, "door"), "core.door"), noaAt, noaYaw, List.copyOf(gates), hallAt, hallR, List.copyOf(window));
    }

    /** 16階の光の橋・風の流れ・白い空・天門を読む（なければ null）。 */
    @Nullable
    private static Sky sky(@Nullable JsonObject o) {
        if (o == null) {
            return null;
        }
        List<LightBridge> bridges = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(o, "bridges")) {
            JsonObject b = Json.asObject(element, "sky.bridges");
            String id = Json.string(b, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「sky.bridges」の id「" + id + "」が重なっています");
            }
            List<Door> deck = new ArrayList<>();
            for (JsonElement e : Json.array(b, "deck")) {
                JsonArray box = e.getAsJsonArray();
                JsonObject wrap = new JsonObject();
                wrap.add("box", box);
                wrap.addProperty("block", "amemaru:light_bridge");
                deck.add(door(wrap, "sky.bridges.deck"));
            }
            if (deck.isEmpty()) {
                throw new DefinitionException("「sky.bridges」の「" + id + "」に床（deck）がありません");
            }
            JsonArray lamp = Json.optionalArray(b, "lamp");
            bridges.add(new LightBridge(id, Json.optionalString(b, "name", id), Json.optionalString(b, "where", ""),
                    FloorDef.blockPos(Json.array(b, "a"), "sky.bridges.a"), FloorDef.blockPos(Json.array(b, "b"), "sky.bridges.b"),
                    List.copyOf(deck), Json.optionalBoolean(b, "required", false),
                    lamp.size() == 3 ? FloorDef.blockPos(lamp, "sky.bridges.lamp") : null));
        }
        List<Wind> winds = new ArrayList<>();
        java.util.Set<String> windIds = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(o, "winds")) {
            JsonObject w = Json.asObject(element, "sky.winds");
            String id = Json.string(w, "id");
            if (!windIds.add(id)) {
                throw new DefinitionException("「sky.winds」の id「" + id + "」が重なっています");
            }
            String kind = Json.optionalString(w, "kind", Wind.STREAM);
            if (!kind.equals(Wind.STREAM) && !kind.equals(Wind.UPDRAFT) && !kind.equals(Wind.GUST) && !kind.equals(Wind.SCOUT)) {
                throw new DefinitionException("「sky.winds.kind」は stream・updraft・gust・scout にしてください（今は " + kind + "）");
            }
            JsonArray push = Json.array(w, "push");
            if (push.size() != 3) {
                throw new DefinitionException("「sky.winds.push」は [x, y, z] の3つの数にしてください");
            }
            winds.add(new Wind(id, Json.optionalString(w, "name", id), kind, box(Json.array(w, "box"), "sky.winds.box"),
                    new Vec3(push.get(0).getAsDouble(), push.get(1).getAsDouble(), push.get(2).getAsDouble()),
                    Json.optionalInt(w, "period", 12, 2, 600), Json.optionalInt(w, "duration", 3, 1, 60), Json.optionalInt(w, "warn", 2, 0, 30),
                    Json.optionalInt(w, "carry", 4, 1, 60), Json.optionalInt(w, "calm", 40, 0, 600),
                    Json.optionalDouble(w, "crouch", 0.25, 0.0, 1.0)));
        }
        List<AABB> white = new ArrayList<>();
        for (JsonElement e : Json.optionalArray(o, "white_skies")) {
            white.add(box(e.getAsJsonArray(), "sky.white_skies"));
        }
        HeavenGate gate = null;
        JsonObject g = Json.optionalObject(o, "gate");
        if (g != null) {
            JsonArray noah = Json.optionalArray(g, "noah");
            Vec3 noahPos = noah.size() >= 3 ? new Vec3(noah.get(0).getAsDouble(), noah.get(1).getAsDouble(), noah.get(2).getAsDouble()) : null;
            gate = new HeavenGate(door(Json.object(g, "door"), "sky.gate.door"), FloorDef.blockPos(Json.array(g, "keyhole"), "sky.gate.keyhole"),
                    noahPos, noah.size() >= 4 ? noah.get(3).getAsFloat() : 0.0F,
                    new net.minecraft.resources.ResourceLocation(Json.optionalString(g, "key", "amemaru:guild_key")));
        }
        return new Sky(List.copyOf(bridges), List.copyOf(winds), List.copyOf(white), Json.optionalInt(o, "white_seconds", 5, 1, 60), gate,
                Json.optionalDouble(o, "stand_radius", 1.4, 0.5, 6.0), Json.optionalInt(o, "fade_seconds", 3, 0, 60),
                Json.optionalInt(o, "solo_hold_seconds", 3, 1, 30), Json.optionalInt(o, "solo_seconds", 25, 5, 300),
                Json.optionalInt(o, "cloud_y", 30, -64, 400));
    }

    /** 15階の結び門を読む（なければ null）。 */
    @Nullable
    private static Nexus nexus(@Nullable JsonObject n) {
        if (n == null) {
            return null;
        }
        List<KnotGate> gates = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(n, "gates")) {
            JsonObject o = Json.asObject(element, "nexus.gates");
            String id = Json.string(o, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「nexus.gates」の id「" + id + "」が重なっています");
            }
            List<BlockPos> pedestals = new ArrayList<>();
            for (JsonElement e : Json.optionalArray(o, "pedestals")) {
                pedestals.add(FloorDef.blockPos(e.getAsJsonArray(), "nexus.gates.pedestals"));
            }
            if (pedestals.isEmpty()) {
                throw new DefinitionException("「nexus.gates」の「" + id + "」に結びの台（pedestals）がありません");
            }
            List<BlockPos> knots = new ArrayList<>();
            for (JsonElement e : Json.optionalArray(o, "knots")) {
                knots.add(FloorDef.blockPos(e.getAsJsonArray(), "nexus.gates.knots"));
            }
            gates.add(new KnotGate(id, Json.optionalString(o, "name", id), Json.optionalString(o, "where", ""),
                    box(Json.array(o, "veil"), "nexus.gates.veil"), List.copyOf(pedestals), door(Json.object(o, "door"), "nexus.gates.door"),
                    List.copyOf(knots)));
        }
        List<int[]> need = new ArrayList<>();
        for (JsonElement e : Json.optionalArray(n, "need")) {
            JsonArray pair = e.getAsJsonArray();
            if (pair.size() != 2) {
                throw new DefinitionException("「nexus.need」は [人数, 結び目の数] の組にしてください");
            }
            need.add(new int[]{pair.get(0).getAsInt(), Math.max(1, Math.min(8, pair.get(1).getAsInt()))});
        }
        if (need.isEmpty()) {
            need.add(new int[]{1, 1});
        }
        List<AABB> rims = new ArrayList<>();
        for (JsonElement e : Json.optionalArray(n, "rims")) {
            rims.add(box(e.getAsJsonArray(), "nexus.rims"));
        }
        Observatory observatory = null;
        JsonObject o = Json.optionalObject(n, "observatory");
        if (o != null) {
            JsonArray noah = Json.optionalArray(o, "noah");
            net.minecraft.world.phys.Vec3 noahPos = noah.size() >= 3
                    ? new net.minecraft.world.phys.Vec3(noah.get(0).getAsDouble(), noah.get(1).getAsDouble(), noah.get(2).getAsDouble()) : null;
            float yaw = noah.size() >= 4 ? noah.get(3).getAsFloat() : 0.0F;
            observatory = new Observatory(door(Json.object(o, "reveal"), "nexus.observatory.reveal"),
                    door(Json.object(o, "door"), "nexus.observatory.door"),
                    FloorDef.blockPos(Json.array(o, "recess"), "nexus.observatory.recess"), noahPos, yaw);
        }
        return new Nexus(List.copyOf(gates), List.copyOf(need), Json.optionalInt(n, "cut_seconds", 60, 5, 600),
                Json.optionalInt(n, "veil_cooldown", 30, 0, 600), Json.optionalDouble(n, "pair_range", 12.0, 1.0, 64.0),
                Json.optionalDouble(n, "pedestal_range", 3.5, 1.0, 16.0), List.copyOf(rims), Json.optionalInt(n, "rim_seconds", 4, 1, 60),
                observatory);
    }

    /** 14階の4つの封印を読む（なければ null）。 */
    @Nullable
    private static Bulkhead bulkhead(@Nullable JsonObject b) {
        if (b == null) {
            return null;
        }
        List<BulkheadConsole> consoles = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JsonElement element : Json.array(b, "consoles")) {
            JsonObject o = Json.asObject(element, "bulkhead.consoles");
            String id = Json.string(o, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「bulkhead.consoles」の id「" + id + "」が重なっています");
            }
            consoles.add(new BulkheadConsole(id, Json.optionalString(o, "name", id),
                    FloorDef.blockPos(Json.array(o, "pos"), "bulkhead.consoles.pos"), Json.optionalString(o, "where", "")));
        }
        if (consoles.isEmpty() || consoles.size() > 8) {
            throw new DefinitionException("「bulkhead.consoles」は1〜8にしてください（今は " + consoles.size() + "）");
        }
        JsonArray holdArray = Json.optionalArray(b, "hold");
        int[] hold = new int[holdArray.size()];
        for (int i = 0; i < hold.length; i++) {
            hold[i] = holdArray.get(i).getAsInt();
            if (hold[i] < 1) {
                throw new DefinitionException("「bulkhead.hold」は1以上の秒にしてください");
            }
        }
        List<BlockPos> locks = new ArrayList<>();
        for (JsonElement e : Json.optionalArray(b, "locks")) {
            locks.add(FloorDef.blockPos(e.getAsJsonArray(), "bulkhead.locks"));
        }
        if (!locks.isEmpty() && locks.size() != consoles.size()) {
            throw new DefinitionException("「bulkhead.locks」は封印盤と同じ数にしてください（封印盤 " + consoles.size() + "・錠 " + locks.size() + "）");
        }
        List<AABB> vents = new ArrayList<>();
        for (JsonElement e : Json.optionalArray(b, "vents")) {
            JsonArray box = e.getAsJsonArray();
            if (box.size() != 6) {
                throw new DefinitionException("「bulkhead.vents」は [x0, y0, z0, x1, y1, z1] の6つの数にしてください");
            }
            vents.add(new AABB(box.get(0).getAsInt(), box.get(1).getAsInt(), box.get(2).getAsInt(), box.get(3).getAsInt() + 1,
                    box.get(4).getAsInt() + 1, box.get(5).getAsInt() + 1));
        }
        JsonObject alarm = Json.optionalObject(b, "alarm");
        net.minecraft.resources.ResourceLocation alarmEnemy = alarm == null ? null : Json.id(alarm, "enemy");
        net.minecraft.resources.ResourceLocation alarmVariant = alarm == null ? null : Json.optionalId(alarm, "variant");
        int alarmCount = alarm == null ? 0 : Json.optionalInt(alarm, "count", 1, 0, 8);
        return new Bulkhead(Json.optionalString(b, "name", ""), List.copyOf(consoles), hold, Json.optionalInt(b, "lock_seconds", 10, 0, 600),
                alarmEnemy, alarmVariant, alarmCount, door(Json.object(b, "gate"), "bulkhead.gate"), List.copyOf(locks), List.copyOf(vents),
                Json.optionalInt(b, "vent_seconds", 12, 1, 600), Json.optionalInt(b, "vent_ticks", 160, 1, 6000));
    }

    /** 13階の記録の再構成を読む（なければ null）。 */
    @Nullable
    private static Archive archive(@Nullable JsonObject a) {
        if (a == null) {
            return null;
        }
        List<ArchiveRecord> records = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JsonElement element : Json.array(a, "records")) {
            JsonObject o = Json.asObject(element, "archive.records");
            String id = Json.string(o, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「archive.records」の id「" + id + "」が重なっています");
            }
            List<BlockPos> fragments = new ArrayList<>();
            for (JsonElement f : Json.array(o, "fragments")) {
                fragments.add(FloorDef.blockPos(f.getAsJsonArray(), "archive.records.fragments"));
            }
            if (fragments.isEmpty() || fragments.size() > 16) {
                throw new DefinitionException("「archive.records」の「" + id + "」の欠片は1〜16にしてください（今は " + fragments.size() + "）");
            }
            String name = Json.optionalString(o, "name", id);
            records.add(new ArchiveRecord(id, name, Json.optionalColor(o, "color", 0x9ADFFF) & 0xFFFFFF, Json.optionalString(o, "title", name),
                    Json.optionalString(o, "text", ""), List.copyOf(fragments), Json.optionalString(o, "story", "")));
        }
        List<ArchiveGate> gates = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(a, "gates")) {
            JsonObject o = Json.asObject(element, "archive.gates");
            List<String> needs = new ArrayList<>();
            for (JsonElement n : Json.array(o, "needs")) {
                String need = n.getAsString();
                if (!ids.contains(need)) {
                    throw new DefinitionException("「archive.gates.needs」の記録「" + need + "」がありません");
                }
                needs.add(need);
            }
            gates.add(new ArchiveGate(Json.string(o, "id"), Json.optionalString(o, "name", ""), door(Json.object(o, "door"), "archive.gates.door"),
                    List.copyOf(needs)));
        }
        return new Archive(FloorDef.blockPos(Json.array(a, "terminal"), "archive.terminal"), List.copyOf(records), List.copyOf(gates));
    }

    /** 12階の双つの炉を読む（なければ null）。 */
    @Nullable
    private static Forge forge(@Nullable JsonObject f) {
        if (f == null) {
            return null;
        }
        double tempo = Json.optionalDouble(f, "tempo", 0.8, 0.3, 3.0);
        double window = Json.optionalDouble(f, "window", 0.15, 0.05, 1.0);
        double smith = Json.optionalDouble(f, "smith_window", window, window, 1.0);
        double late = Json.optionalDouble(f, "late", 0.15, 0.0, 1.0);
        if (2 * Math.max(window, smith) + late >= tempo) {
            throw new DefinitionException("「forge」の拍の幅（前と後ろの window・smith_window と late）が、拍の間（tempo）より広い");
        }
        int beats = (int) Json.optionalDouble(f, "beats", 8, 1, 64);
        int idle = (int) Json.optionalDouble(f, "idle_beats", 8, 2, 64);
        List<Furnace> furnaces = new ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JsonElement element : Json.optionalArray(f, "furnaces")) {
            JsonObject o = Json.asObject(element, "forge.furnaces");
            String id = Json.string(o, "id");
            if (!ids.add(id)) {
                throw new DefinitionException("「forge.furnaces」の id「" + id + "」が重なっています");
            }
            furnaces.add(new Furnace(id, Json.optionalString(o, "name", id), FloorDef.blockPos(Json.array(o, "furnace"), "forge.furnace"),
                    FloorDef.blockPos(Json.array(o, "bellows"), "forge.bellows"), FloorDef.blockPos(Json.array(o, "anvil"), "forge.anvil"),
                    Json.optionalBoolean(o, "required", false), door(Json.optionalObject(o, "door"), "forge.furnaces.door"),
                    Json.optionalString(o, "story", ""), echo(Json.optionalObject(o, "echo"))));
        }
        List<ForgeGate> gates = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(f, "gates")) {
            JsonObject o = Json.asObject(element, "forge.gates");
            List<String> needs = new ArrayList<>();
            for (JsonElement n : Json.array(o, "needs")) {
                String need = n.getAsString();
                if (!ids.contains(need)) {
                    throw new DefinitionException("「forge.gates.needs」の炉「" + need + "」がありません");
                }
                needs.add(need);
            }
            Door door = door(Json.object(o, "door"), "forge.gates.door");
            gates.add(new ForgeGate(Json.string(o, "id"), Json.optionalString(o, "name", ""), door, List.copyOf(needs)));
        }
        return new Forge(tempo, window, smith, late, beats, idle, List.copyOf(furnaces), List.copyOf(gates));
    }

    @Nullable
    private static Echo echo(@Nullable JsonObject o) {
        if (o == null) {
            return null;
        }
        JsonArray pos = Json.array(o, "pos");
        if (pos.size() != 3) {
            throw new DefinitionException("「forge.furnaces.echo.pos」は [x, y, z] です");
        }
        return new Echo(Json.id(o, "npc"), new net.minecraft.world.phys.Vec3(pos.get(0).getAsDouble(), pos.get(1).getAsDouble(),
                pos.get(2).getAsDouble()), (float) Json.optionalDouble(o, "yaw", 0.0, -360.0, 360.0));
    }

    /** 11階の熱を読む（なければ null）。 */
    @Nullable
    private static Heat heat(@Nullable JsonObject h) {
        if (h == null) {
            return null;
        }
        // rise：熱い所の毎秒のたまり方（所ごとの rate がなければ、これ）
        double rise = Json.optionalDouble(h, "rise", 2.0, 0.0, 100.0);
        List<HeatZone> zones = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(h, "zones")) {
            JsonObject z = Json.asObject(element, "heat.zones");
            zones.add(new HeatZone(Json.string(z, "id"), Json.optionalString(z, "name", ""), box(Json.array(z, "box"), "heat.zones.box"),
                    Json.optionalDouble(z, "rate", rise, 0.0, 100.0), Json.optionalBoolean(z, "arena", false)));
        }
        List<CoolSpot> cool = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(h, "cool")) {
            JsonObject c = Json.asObject(element, "heat.cool");
            cool.add(new CoolSpot(Json.string(c, "id"), Json.optionalString(c, "name", ""), FloorDef.blockPos(Json.array(c, "pos"), "heat.cool.pos"),
                    Json.optionalDouble(c, "radius", 4.0, 0.5, 64.0), Json.optionalDouble(c, "rate", 10.0, 0.0, 100.0),
                    Json.optionalBoolean(c, "arena", false)));
        }
        List<double[]> slow = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(h, "slow")) {
            JsonArray pair = element.getAsJsonArray();
            if (pair.size() != 2) {
                throw new DefinitionException("「heat.slow」は [しきい, 割合] の並びにしてください");
            }
            slow.add(new double[]{pair.get(0).getAsDouble(), pair.get(1).getAsDouble()});
        }
        slow.sort(java.util.Comparator.comparingDouble(a -> a[0]));
        return new Heat(rise, Json.optionalDouble(h, "fall", 2.0, 0.0, 100.0),
                Json.optionalDouble(h, "max", 100.0, 1.0, 1000.0), List.copyOf(zones), List.copyOf(cool), List.copyOf(slow),
                Json.optionalDouble(h, "frost_skill", 30.0, 0.0, 1000.0), Json.optionalDouble(h, "frost_radius", 8.0, 0.0, 64.0),
                List.copyOf(Json.idList(h, "frost_skills")));
    }

    /** 11階の線路を読む（なければ null）。道すじのつぎ・分かれ道の行き先が、ほかにあるかを確かめる。 */
    @Nullable
    private static Tracks tracks(@Nullable JsonObject t) {
        if (t == null) {
            return null;
        }
        List<TrackLine> lines = new ArrayList<>();
        for (JsonElement element : Json.array(t, "lines")) {
            JsonObject l = Json.asObject(element, "tracks.lines");
            String id = Json.string(l, "id");
            List<TrackSegment> segments = new ArrayList<>();
            int y = 0;
            for (JsonElement se : Json.array(l, "segments")) {
                JsonObject s = Json.asObject(se, "tracks.segments");
                List<Vec3> points = new ArrayList<>();
                for (JsonElement pe : Json.array(s, "points")) {
                    Vec3 p = FloorDef.vec(pe.getAsJsonArray(), "tracks.segments.points");
                    points.add(new Vec3(p.x + 0.5, p.y, p.z + 0.5));
                    y = (int) Math.floor(p.y);
                }
                if (points.size() < 2) {
                    throw new DefinitionException("線路「" + id + "」の道すじ「" + Json.string(s, "id") + "」には、角を2つ以上書いてください");
                }
                segments.add(new TrackSegment(Json.string(s, "id"), List.copyOf(points), Json.string(s, "next")));
            }
            List<TrackJunction> junctions = new ArrayList<>();
            for (JsonElement je : Json.optionalArray(l, "junctions")) {
                JsonObject j = Json.asObject(je, "tracks.junctions");
                junctions.add(new TrackJunction(Json.string(j, "id"), Json.optionalString(j, "name", ""),
                        FloorDef.blockPos(Json.array(j, "rail"), "tracks.junctions.rail"), FloorDef.blockPos(Json.array(j, "lever"), "tracks.junctions.lever"),
                        Json.string(j, "normal"), Json.string(j, "switched"), Json.optionalString(j, "shape_normal", "north_south"),
                        Json.optionalString(j, "shape_switched", "north_south"), Json.optionalInt(j, "seconds", 12, 1, 3600),
                        Json.optionalInt(j, "solo_seconds", 120, 1, 3600)));
            }
            List<TrackEnd> ends = new ArrayList<>();
            for (JsonElement ee : Json.array(l, "ends")) {
                JsonObject e = Json.asObject(ee, "tracks.ends");
                ends.add(new TrackEnd(Json.string(e, "id"), Json.optionalString(e, "name", ""), FloorDef.blockPos(Json.array(e, "pos"), "tracks.ends.pos"),
                        Json.optionalBoolean(e, "goal", false), Json.optionalBoolean(e, "impact", false),
                        Json.optionalDouble(e, "radius", 5.0, 0.5, 64.0)));
            }
            String start = Json.optionalString(l, "start", segments.isEmpty() ? "" : segments.get(0).id());
            TrackLine line = new TrackLine(id, Json.optionalString(l, "name", ""), y, List.copyOf(segments), List.copyOf(junctions), List.copyOf(ends),
                    start, Json.optionalInt(l, "interval", 15, 1, 3600), Json.optionalDouble(l, "speed", 4.0, 0.5, 40.0),
                    Json.optionalInt(l, "need", 1, 1, 100), Json.optionalInt(l, "activation", 64, 8, 512),
                    door(Json.optionalObject(l, "opens"), "tracks.opens"), Json.optionalBoolean(l, "required", false),
                    Json.optionalBoolean(l, "boss", false), Json.optionalInt(l, "max_junctions", 0, 0, 1000));
            if (line.segment(start) == null) {
                throw new DefinitionException("線路「" + id + "」の始まり「" + start + "」の道すじがありません");
            }
            for (TrackSegment seg : segments) {
                if (line.junction(seg.next()) == null && line.end(seg.next()) == null) {
                    throw new DefinitionException("線路「" + id + "」の道すじ「" + seg.id() + "」のつぎ「" + seg.next() + "」がありません");
                }
            }
            for (TrackJunction j : junctions) {
                if (line.segment(j.normal()) == null || line.segment(j.switched()) == null) {
                    throw new DefinitionException("線路「" + id + "」の分かれ道「" + j.id() + "」の行き先の道すじがありません");
                }
            }
            lines.add(line);
        }
        return new Tracks(List.copyOf(lines));
    }

    /** 10階の記憶の灯を読む（なければ null）。 */
    @Nullable
    private static MemoryLamps memoryLamps(@Nullable JsonObject m) {
        if (m == null) {
            return null;
        }
        JsonObject h = Json.optionalObject(m, "hold");
        LampHold hold = h == null ? new LampHold(2.0, 5.0, 8.0)
                : new LampHold(Json.optionalDouble(h, "mixed", 2.0, 0.25, 60.0), Json.optionalDouble(h, "same", 5.0, 0.25, 60.0),
                Json.optionalDouble(h, "solo", 8.0, 0.25, 120.0));
        List<LampGroup> groups = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(m, "groups")) {
            JsonObject g = Json.asObject(element, "memory_lamps.groups");
            groups.add(new LampGroup(Json.string(g, "id"), Json.optionalString(g, "name", ""), Json.optionalInt(g, "lit_seconds", 40, 5, 3600),
                    Json.optionalInt(g, "solo_lit_seconds", 240, 5, 3600), door(Json.optionalObject(g, "opens"), "memory_lamps.groups.opens")));
        }
        List<MemoryLamp> lamps = new ArrayList<>();
        for (JsonElement element : Json.array(m, "lamps")) {
            JsonObject l = Json.asObject(element, "memory_lamps.lamps");
            String group = Json.optionalString(l, "group", "");
            if (!group.isEmpty() && groups.stream().noneMatch(g -> g.id().equals(group))) {
                throw new DefinitionException("記憶の灯「" + Json.string(l, "id") + "」の組「" + group + "」が「memory_lamps.groups」にありません");
            }
            lamps.add(new MemoryLamp(Json.string(l, "id"), Json.optionalString(l, "name", ""), FloorDef.blockPos(Json.array(l, "pos"),
                    "memory_lamps.lamps.pos"), Json.optionalDouble(l, "radius", 3.5, 1.0, 16.0),
                    door(Json.optionalObject(l, "opens"), "memory_lamps.lamps.opens"), group));
        }
        for (LampGroup group : groups) {
            if (lamps.stream().noneMatch(l -> l.group().equals(group.id()))) {
                throw new DefinitionException("記憶の灯の組「" + group.id() + "」に灯がありません");
            }
        }
        List<Brazier> braziers = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(m, "braziers")) {
            JsonObject b = Json.asObject(element, "memory_lamps.braziers");
            braziers.add(new Brazier(Json.optionalString(b, "owner", ""), FloorDef.blockPos(Json.array(b, "pos"), "memory_lamps.braziers.pos")));
        }
        return new MemoryLamps(hold, List.copyOf(lamps), List.copyOf(groups), List.copyOf(braziers));
    }

    /** 王家の系譜（9階）を読む（なければ null）。 */
    @Nullable
    private static Lineage lineage(@Nullable JsonObject l) {
        if (l == null) {
            return null;
        }
        List<LineageGroup> groups = new ArrayList<>();
        for (JsonElement element : Json.array(l, "groups")) {
            JsonObject g = Json.asObject(element, "lineage.groups");
            List<BlockPos> guards = new ArrayList<>();
            for (JsonElement ge : Json.optionalArray(g, "guards")) {
                guards.add(FloorDef.blockPos(ge.getAsJsonArray(), "lineage.groups.guards"));
            }
            groups.add(new LineageGroup(Json.string(g, "id"), Json.optionalString(g, "name", ""), door(Json.optionalObject(g, "door"),
                    "lineage.groups.door"), List.copyOf(guards)));
        }
        List<Portrait> portraits = new ArrayList<>();
        for (JsonElement element : Json.array(l, "portraits")) {
            JsonObject p = Json.asObject(element, "lineage.portraits");
            String group = Json.string(p, "group");
            if (groups.stream().noneMatch(g -> g.id().equals(group))) {
                throw new DefinitionException("肖像画「" + Json.string(p, "id") + "」の組「" + group + "」が「lineage.groups」にありません");
            }
            portraits.add(new Portrait(Json.string(p, "id"), Json.optionalString(p, "name", ""), group,
                    FloorDef.blockPos(Json.array(p, "pos"), "lineage.portraits.pos"), facing(Json.optionalString(p, "facing", "south"))));
        }
        List<NamePlate> plates = new ArrayList<>();
        for (JsonElement element : Json.array(l, "plates")) {
            JsonObject p = Json.asObject(element, "lineage.plates");
            plates.add(new NamePlate(Json.string(p, "id"), Json.optionalString(p, "name", ""),
                    FloorDef.blockPos(Json.array(p, "pos"), "lineage.plates.pos")));
        }
        for (Portrait portrait : portraits) {
            if (plates.stream().noneMatch(p -> p.id().equals(portrait.id()))) {
                throw new DefinitionException("肖像画「" + portrait.id() + "」の名前の札が「lineage.plates」にありません");
            }
        }
        List<LineageClue> clues = new ArrayList<>();
        for (JsonElement element : Json.optionalArray(l, "clues")) {
            JsonObject c = Json.asObject(element, "lineage.clues");
            clues.add(new LineageClue(Json.string(c, "id"), FloorDef.blockPos(Json.array(c, "pos"), "lineage.clues.pos")));
        }
        QueenPortrait queen = null;
        JsonObject q = Json.optionalObject(l, "queen");
        if (q != null) {
            List<String> names = new ArrayList<>();
            for (JsonElement n : Json.array(q, "names")) {
                names.add(n.getAsString());
            }
            Door door = door(Json.object(q, "door"), "lineage.queen.door");
            queen = new QueenPortrait(FloorDef.blockPos(Json.array(q, "pos"), "lineage.queen.pos"), facing(Json.optionalString(q, "facing",
                    "west")), door, FloorDef.blockPos(Json.array(q, "latch"), "lineage.queen.latch"), List.copyOf(names),
                    box(Json.array(q, "area"), "lineage.queen.area"), Json.optionalInt(q, "open_seconds", 20, 3, 300));
        }
        Passage passage = null;
        JsonObject pa = Json.optionalObject(l, "passage");
        if (pa != null) {
            List<PassageDoor> doors = new ArrayList<>();
            for (JsonElement element : Json.array(pa, "doors")) {
                JsonObject d = Json.asObject(element, "lineage.passage.doors");
                doors.add(new PassageDoor(door(d, "lineage.passage.doors"), FloorDef.blockPos(Json.array(d, "latch"), "lineage.passage.doors.latch")));
            }
            passage = new Passage(Json.optionalString(pa, "name", ""), List.copyOf(doors));
        }
        return new Lineage(List.copyOf(groups), List.copyOf(portraits), List.copyOf(plates), List.copyOf(clues), queen, passage);
    }

    private static net.minecraft.core.Direction facing(String text) {
        net.minecraft.core.Direction dir = net.minecraft.core.Direction.byName(text);
        if (dir == null || dir.getAxis().isVertical()) {
            throw new DefinitionException("向きは north・south・east・west のどれかにしてください（今は " + text + "）");
        }
        return dir;
    }

    @Nullable
    private static Door door(@Nullable JsonObject door, String name) {
        if (door == null) {
            return null;
        }
        JsonArray b = Json.array(door, "box");
        if (b.size() != 6) {
            throw new DefinitionException("「" + name + ".box」は [x0, y0, z0, x1, y1, z1] の6つの数にしてください");
        }
        int[] v = new int[6];
        for (int i = 0; i < 6; i++) {
            v[i] = (int) Math.floor(Json.asNumber(b.get(i), name + ".box"));
        }
        return new Door(new BlockPos(Math.min(v[0], v[3]), Math.min(v[1], v[4]), Math.min(v[2], v[5])),
                new BlockPos(Math.max(v[0], v[3]), Math.max(v[1], v[4]), Math.max(v[2], v[5])), Json.id(door, "block"));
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

    /** 階の (0, 0, 0) から見た箱に、世界の位置が入っているか。 */
    public static boolean inside(AABB box, Vec3 world, Vec3 origin) {
        return box.contains(world.x - origin.x, world.y - origin.y, world.z - origin.z);
    }
}
