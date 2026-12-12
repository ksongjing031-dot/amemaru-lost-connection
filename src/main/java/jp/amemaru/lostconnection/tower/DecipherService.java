package jp.amemaru.lostconnection.tower;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 12月7日（その19の3の5）：解読（Phase 0-A 23章のユニーク「古代語の眼鏡『第一頁』」の特殊効果 {@code decipher}「塔の隠し文字が読め、
 * 隠し部屋の場所が分かる。持ち主が仲間を案内すれば仲間も入れる」）【補完】。
 *
 * <ul>
 *   <li>隠し文字：塔の石板の余白に、いちばん古い古代語で書き足された一行（データ {@code data/amemaru/amemaru/hidden_texts.json}。
 *       運営がデータパックで書きかえられる）。眼鏡をかけて石板を読むと、本文の続きに出る（{@link TowerService#showTablet}）。隠し文字の
 *       ある石板には、24ブロックのうちで、かけている人にだけ、文字の光の粒が舞って見える</li>
 *   <li>隠し部屋：2〜19階の「選ぶ宝箱」の部屋（森番・水車番などの隠し部屋）のありかが、{@code threshold} ブロックのうちで、金の光の柱に
 *       見える（2秒ごと）</li>
 *   <li>案内：かけている人の {@code percent} ブロック以内にいる、同じパーティの仲間にも、隠し部屋の光の柱が見える（隠し部屋は、
 *       もともとだれでも歩いて入れるので、「入れる」は、案内された仲間にも道が見えること）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class DecipherService {
    /** 光の柱を出す間（tick）。 */
    public static final int PERIOD = 40;
    /** 隠し文字の光の粒が見える距離。 */
    public static final double GLYPH_RANGE = 24.0;
    /** 隠し文字のデータ。 */
    public static final ResourceLocation TEXTS = AmemaruMod.id("amemaru/hidden_texts.json");
    /** 隠し文字の前に置く見出し。 */
    public static final String MARK = "〔余白の隠し文字〕";
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.38F), 1.4F);

    /** 読んだデータ（リソースの入れ物ごと。データパックを読み直すと、読み直す）。 */
    private static ResourceManager loadedFrom;
    private static Map<String, String> texts = Map.of();

    private DecipherService() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_TICK = Perf.key(DecipherService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % PERIOD != 17) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null) {
            return;
        }
        for (ServerPlayer player : tower.players()) {
            if (player.isSpectator()) {
                continue;
            }
            SpecialEffect decipher = GearEffects.best(player, SpecialEffect.Type.DECIPHER);
            if (decipher == null) {
                continue;
            }
            FloorDef def = FloorDefs.floorAt(tower, player.position());
            if (def == null) {
                continue;
            }
            // 隠し部屋：かけている人と、案内される仲間（そばにいる同じパーティの人）
            Set<ServerPlayer> viewers = new LinkedHashSet<>();
            viewers.add(player);
            for (ServerPlayer member : PartyService.onlineMembers(player)) {
                if (member != player && member.level() == tower && member.distanceTo(player) <= decipher.percent()) {
                    viewers.add(member);
                }
            }
            boolean shown = false;
            for (Vec3 room : hiddenRooms(def)) {
                if (room.distanceTo(player.position()) <= decipher.threshold()) {
                    shown = true;
                    for (ServerPlayer viewer : viewers) {
                        pillar(tower, viewer, room);
                    }
                }
            }
            // 12月7日（その19の3の6）：隠し部屋へ案内した仲間と、一緒に使った（共鳴）
            if (shown && viewers.size() > 1) {
                jp.amemaru.lostconnection.equipment.UniqueResonance.noteWith(player, "first_page", viewers);
            }
            // 隠し文字のある石板（かけている人にだけ）
            for (FloorDef.Tablet tablet : def.features().route().tablets()) {
                Vec3 at = def.world(Vec3.atCenterOf(tablet.pos()));
                if (at.distanceTo(player.position()) <= GLYPH_RANGE && hiddenText(server, def.number(), tablet.title()) != null) {
                    tower.sendParticles(player, ParticleTypes.ENCHANT, true, at.x, at.y + 1.0, at.z, 14, 0.4, 0.5, 0.4, 0.4);
                }
            }
        }
    }

    /** その階の隠し部屋のありか（選ぶ宝箱の組ごとに、宝箱のまん中。世界の座標）。 */
    public static List<Vec3> hiddenRooms(FloorDef def) {
        Map<String, List<BlockPos>> groups = new LinkedHashMap<>();
        for (FloorDef.ChestDef chest : def.extras().chests()) {
            if (!chest.choice().isEmpty()) {
                groups.computeIfAbsent(chest.choice(), k -> new ArrayList<>()).add(def.world(chest.pos()));
            }
        }
        List<Vec3> out = new ArrayList<>();
        for (List<BlockPos> list : groups.values()) {
            double x = 0;
            double y = 0;
            double z = 0;
            for (BlockPos p : list) {
                x += p.getX() + 0.5;
                y += p.getY();
                z += p.getZ() + 0.5;
            }
            out.add(new Vec3(x / list.size(), y / list.size(), z / list.size()));
        }
        return out;
    }

    private static void pillar(ServerLevel level, ServerPlayer viewer, Vec3 at) {
        level.sendParticles(viewer, ParticleTypes.WAX_ON, true, at.x, at.y + 0.6, at.z, 6, 0.4, 0.3, 0.4, 0.0);
        for (int k = 1; k <= 10; k++) {
            level.sendParticles(viewer, GOLD, true, at.x, at.y + k * 0.6, at.z, 1, 0.08, 0.12, 0.08, 0.0);
        }
    }

    /**
     * 石板を読むとき、続きに出す隠し文字（かけていて、その石板に隠し文字があれば、見出しつき。なければ null）。
     * {@link TowerService#showTablet} から。
     */
    @Nullable
    public static String hiddenFor(ServerPlayer player, FloorDef def, FloorDef.Tablet tablet) {
        String text = hiddenText(player.server, def.number(), tablet.title());
        if (text == null || GearEffects.best(player, SpecialEffect.Type.DECIPHER) == null) {
            return null;
        }
        return MARK + "\n" + text;
    }

    /** その階・その題の石板の隠し文字（なければ null）。 */
    @Nullable
    public static String hiddenText(MinecraftServer server, int floor, String title) {
        return load(server).get(floor + "|" + title);
    }

    /** 隠し文字の数（自動テスト・確かめるとき）。 */
    public static int count(MinecraftServer server) {
        return load(server).size();
    }

    private static synchronized Map<String, String> load(MinecraftServer server) {
        ResourceManager manager = server.getResourceManager();
        if (manager == loadedFrom) {
            return texts;
        }
        Map<String, String> out = new HashMap<>();
        Optional<Resource> resource = manager.getResource(TEXTS);
        if (resource.isPresent()) {
            try (Reader reader = resource.get().openAsReader()) {
                JsonElement root = JsonParser.parseReader(reader);
                if (root.isJsonObject() && root.getAsJsonObject().has("texts")) {
                    for (JsonElement e : root.getAsJsonObject().getAsJsonArray("texts")) {
                        if (!e.isJsonObject()) {
                            continue;
                        }
                        JsonObject o = e.getAsJsonObject();
                        if (o.has("floor") && o.has("tablet") && o.has("text")) {
                            out.put(o.get("floor").getAsInt() + "|" + o.get("tablet").getAsString(), o.get("text").getAsString());
                        }
                    }
                }
            } catch (Exception e) {
                AmemaruMod.LOGGER.warn("[amemaru] Could not read the hidden texts ({})", e.toString());
            }
        }
        texts = Map.copyOf(out);
        loadedFrom = manager;
        return texts;
    }
}
