package jp.amemaru.lostconnection.tower;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.guild.RecordDef;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.archive.ArchiveService;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 12月1日：記録の在りか（13階のボスのレア「記録者の眼鏡」の特殊効果 {@code record_sight}。Phase 0-A 20章「頭：古代記録の場所が
 * 光って見える」）。
 *
 * <p>2秒ごとに、眼鏡をかけた人のいる階で、<b>その人がまだ読んでいない</b>古代記録のある所を、その人の画面にだけ青い光の柱で見せる
 * （ほかの人には見えない。{@code threshold} ブロックのうち）：</p>
 * <ul>
 *   <li>石板（階の石板と、道中の石板）のうち、同じ階・同じ題の古代記録があるもの</li>
 *   <li>記録のつく遺物（10階の通信の装置など）</li>
 *   <li>13階の記録の再構成：まだ拾われていない記録の欠片。欠片がそろった（または、その日に再構成された）記録があれば、再構成台</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class RecordSightService {
    /** 光の柱を出す間（tick）。 */
    public static final int PERIOD = 40;
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.49F, 0.78F, 1.0F), 1.3F);

    private RecordSightService() {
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
    private static final Perf.Key PERF_TICK = Perf.key(RecordSightService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % PERIOD != 11) {
            return;
        }
        ServerLevel tower = FloorDefs.towerLevel(event.getServer());
        if (tower == null) {
            return;
        }
        for (ServerPlayer player : tower.players()) {
            if (player.isSpectator()) {
                continue;
            }
            double range = GearEffects.recordSight(player);
            if (range <= 0.0) {
                continue;
            }
            FloorDef def = FloorDefs.floorAt(tower, player.position());
            if (def == null) {
                continue;
            }
            for (Vec3 at : spots(player, def, range)) {
                show(tower, player, at);
            }
        }
    }

    /** その人に光って見える所（まだ読んでいない古代記録のある所。{@code range} ブロックのうち。世界の座標）。 */
    public static List<Vec3> spots(ServerPlayer player, FloorDef def, double range) {
        List<Vec3> out = new ArrayList<>();
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return out;
        }
        Set<ResourceLocation> found = data.getGuild().records().keySet();
        List<FloorDef.Tablet> tablets = new ArrayList<>();
        if (def.tablet() != null) {
            tablets.add(def.tablet());
        }
        tablets.addAll(def.features().route().tablets());
        for (FloorDef.Tablet tablet : tablets) {
            RecordDef record = recordFor(def.number(), tablet.title());
            if (record != null && !found.contains(record.id())) {
                add(out, player, def.world(Vec3.atCenterOf(tablet.pos())), range);
            }
        }
        for (FloorFeatures.Relic relic : def.features().relics()) {
            if (relic.record() != null && !found.contains(relic.record())) {
                add(out, player, def.world(Vec3.atCenterOf(relic.pos())), range);
            }
        }
        FloorFeatures.Archive archive = def.features().archive();
        if (archive != null) {
            MinecraftServer server = player.server;
            boolean terminal = false;
            for (FloorFeatures.ArchiveRecord one : archive.records()) {
                RecordDef record = recordFor(def.number(), one.title());
                if (record != null && found.contains(record.id())) {
                    continue;
                }
                if (ArchiveService.rebuilt(server, def.number(), one.id()) || ArchiveService.complete(server, def.number(), one)) {
                    terminal = true;
                    continue;
                }
                for (int i = 0; i < one.fragments().size(); i++) {
                    if (!ArchiveService.collected(server, def.number(), one.id(), i)) {
                        add(out, player, def.world(Vec3.atCenterOf(one.fragments().get(i))), range);
                    }
                }
            }
            if (terminal) {
                add(out, player, def.world(Vec3.atCenterOf(archive.terminal())), range);
            }
        }
        return out;
    }

    /** 同じ階・同じ題の古代記録（なければ null）。 */
    @Nullable
    public static RecordDef recordFor(int floor, String title) {
        for (RecordDef record : RecordDefs.sorted()) {
            if (record.floor() == floor && record.title().equals(title)) {
                return record;
            }
        }
        return null;
    }

    private static void add(List<Vec3> out, ServerPlayer player, Vec3 at, double range) {
        if (player.position().distanceToSqr(at) <= range * range) {
            out.add(at);
        }
    }

    /** その人の画面にだけ、青い光の柱（足もとの白い光と、上へのびる青い粒）。 */
    private static void show(ServerLevel level, ServerPlayer player, Vec3 at) {
        level.sendParticles(player, ParticleTypes.END_ROD, true, at.x, at.y + 0.2, at.z, 6, 0.2, 0.2, 0.2, 0.01);
        for (int k = 1; k <= 8; k++) {
            level.sendParticles(player, BLUE, true, at.x, at.y + k * 0.6, at.z, 1, 0.06, 0.12, 0.06, 0.0);
        }
    }
}
