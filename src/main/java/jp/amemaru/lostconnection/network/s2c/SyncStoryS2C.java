package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientPacketHandler;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.story.GuideService;
import jp.amemaru.lostconnection.story.OpeningService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 本人の物語のうち、画面に要る分（Phase 5）：オープニングの進みと「準備を待っている」か、起動した石柱（封印を通れるかを、
 * クライアントでも同じに決めるため）、はじめの手引きの今の段と行き先。
 */
public record SyncStoryS2C(int opening, boolean openingPending, Map<Integer, Integer> pillars, Map<Integer, Integer> pillarTotals,
                           int guideIndex, int guideTotal,
                           String guideText, @Nullable ResourceLocation guideDimension, @Nullable Vec3 guideTarget) {
    public static SyncStoryS2C of(ServerPlayer player, PlayerData data) {
        GuideService.View view = GuideService.view(player, data);
        Map<Integer, Integer> totals = new HashMap<>();
        Map<Integer, Integer> pillars = new HashMap<>(data.getStory().allPillars());
        for (jp.amemaru.lostconnection.tower.FloorDef def : jp.amemaru.lostconnection.tower.FloorDefs.all()) {
            jp.amemaru.lostconnection.tower.FloorFeatures features = def.features();
            if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_LOST_WOODS)
                    || features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_GUARDIANS)
                    || features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_FLOODGATES)
                    || features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_MURALS)
                    || features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_STATUES)
                    || features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_LIGHTS)
                    || features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_PASSPHRASE)) {
                // Phase 8 その1：迷いの森の区画（みんなで同じ）を、石柱と同じ形で送る（封印の判定をクライアントでも同じにする）。
                // 11月24日：名のある魔物を倒した印（人ごと）も、その後ろのビットに足す
                int bits = 0;
                int total = 0;
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_LOST_WOODS)) {
                    bits = jp.amemaru.lostconnection.tower.forest.LostWoodsService.tieBits(player.server, def);
                    total = features.lostWoods().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_FLOODGATES)) {
                    // Phase 8 その2：開いた水門（みんなで同じ）
                    for (jp.amemaru.lostconnection.tower.FloorFeatures.Floodgate gate : features.floodgates()) {
                        // 排水のハンドルと、ひとりで回せる水門（11月30日）は、封印の数に入れない
                        if (!gate.sealed()) {
                            continue;
                        }
                        if (jp.amemaru.lostconnection.tower.waterway.FloodgateService.isOpen(player.server, def.number(), gate.id())) {
                            bits |= 1 << total;
                        }
                        total++;
                    }
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_MURALS)) {
                    // 11月24日（4階）：戻った壁画（みんなで同じ）
                    int[] murals = jp.amemaru.lostconnection.tower.temple.TempleService.count(player.server, def);
                    bits |= jp.amemaru.lostconnection.tower.temple.TempleService.muralBits(player.server, def) << total;
                    total += murals[1];
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_STATUES)) {
                    // 11月25日（6階）：溶けた記憶の氷像（みんなで同じ）
                    bits |= jp.amemaru.lostconnection.tower.village.VillageService.statueBits(player.server, def) << total;
                    total += features.memoryStatues().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_LIGHTS)) {
                    // 11月25日（7階）：解けた光の迷路（みんなで同じ）
                    bits |= jp.amemaru.lostconnection.tower.iceforest.LightMazeService.mazeBits(player.server, def) << total;
                    // 11月30日：封印の条件に数えない近道の迷路は除く
                    total += features.requiredMazes().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_BELLS)) {
                    // 11月25日（8階）：正しく鳴らした鐘の組（みんなで同じ）
                    bits |= jp.amemaru.lostconnection.tower.lake.BellService.groupBits(player.server, def) << total;
                    total += features.bells().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_LINEAGE) && features.lineage() != null) {
                    // 11月28日（9階）：戻った王家の肖像画（みんなで同じ）
                    bits |= jp.amemaru.lostconnection.tower.castle.LineageService.portraitBits(player.server, def) << total;
                    total += features.lineage().portraits().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_LAMPS) && features.memoryLamps() != null) {
                    // 11月30日（10階）：開いた記憶の灯の組（みんなで同じ）
                    bits |= jp.amemaru.lostconnection.tower.throne.MemoryLampService.groupBits(player.server, def) << total;
                    total += features.memoryLamps().groups().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_TRACKS) && features.tracks() != null) {
                    // 11月30日（11階）：荷車が目当てに届いた線路（みんなで同じ）
                    bits |= jp.amemaru.lostconnection.tower.mine.TrackService.deliveredBits(player.server, def) << total;
                    total += features.tracks().required().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_FORGE) && features.forge() != null) {
                    // 12月1日（12階）：鍵を鍛え上げた双つの炉（みんなで同じ。その日のうち）
                    bits |= jp.amemaru.lostconnection.tower.forge.ForgeService.forgedBits(player.server, def) << total;
                    total += features.forge().required().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_ARCHIVE) && features.archive() != null) {
                    // 12月1日（13階）：再構成した記録（みんなで同じ。その日のうち）
                    bits |= jp.amemaru.lostconnection.tower.archive.ArchiveService.rebuiltBits(player.server, def) << total;
                    total += features.archive().records().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_BULKHEAD) && features.bulkhead() != null) {
                    // 12月1日（14階）：解けた封印盤（みんなで同じ。その日のうち。解けるのは4つ同時）
                    bits |= jp.amemaru.lostconnection.tower.lab.BulkheadService.releasedBits(player.server, def) << total;
                    total += features.bulkhead().consoles().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_KNOTS) && features.nexus() != null) {
                    // 12月1日（15階）：開いた結び門（みんなで同じ。その日のうち）
                    bits |= jp.amemaru.lostconnection.tower.nexus.NexusService.openBits(player.server, def) << total;
                    total += features.nexus().gates().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_BRIDGES) && features.sky() != null) {
                    // 12月6日（16階）：ともった天門の灯（みんなで同じ。その日のうち）
                    bits |= jp.amemaru.lostconnection.tower.sky.SkyService.litBits(player.server, def) << total;
                    total += features.sky().required().size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_BLOOMS) && features.garden() != null) {
                    // 12月6日（17階）：開いたつぼみの門（みんなで同じ。その日のうち。大つぼみの門は、階じゅうで咲いた花の数で開く）
                    List<jp.amemaru.lostconnection.tower.FloorFeatures.BudGate> gates = features.garden().gates();
                    for (int k = 0; k < gates.size(); k++) {
                        if (jp.amemaru.lostconnection.tower.garden.GardenService.openToday(player.server, def, gates.get(k).id())) {
                            bits |= 1 << (total + k);
                        }
                    }
                    total += gates.size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_OATH) && features.sanctum() != null) {
                    // 12月7日（18階）：碑にはまった欠片（みんなで同じ。その日のうち。4つそろうと誓いの文が完成する）
                    List<jp.amemaru.lostconnection.tower.FloorFeatures.OathPhrase> phrases = features.sanctum().phrases();
                    jp.amemaru.lostconnection.tower.sanctum.SanctumService.Data oath =
                            jp.amemaru.lostconnection.tower.sanctum.SanctumService.Data.get(player.server);
                    for (int k = 0; k < phrases.size(); k++) {
                        if (oath.isInserted(def.number(), phrases.get(k).id())) {
                            bits |= 1 << (total + k);
                        }
                    }
                    total += phrases.size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_CIRCUITS) && features.core() != null) {
                    // 12月7日（19階）：つながった循環路（みんなで同じ。その日のうち。決まった数つながると、封印の条件がそろう）
                    List<jp.amemaru.lostconnection.tower.FloorFeatures.Circuit> circuits = features.core().circuits();
                    for (int k = 0; k < circuits.size(); k++) {
                        if (jp.amemaru.lostconnection.tower.core.CoreService.connected(player.server, def, circuits.get(k).id())) {
                            bits |= 1 << (total + k);
                        }
                    }
                    total += circuits.size();
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_PASSPHRASE)) {
                    // 11月25日（7階）：合言葉がそろった印（人ごと）
                    if (data.getStory().has(jp.amemaru.lostconnection.tower.iceforest.PassphraseService.flag(def.number()))) {
                        bits |= 1 << total;
                    }
                    total++;
                }
                if (features.requires(jp.amemaru.lostconnection.tower.FloorFeatures.SEAL_GUARDIANS)) {
                    List<jp.amemaru.lostconnection.tower.FloorDef.Guardian> named = jp.amemaru.lostconnection.tower.TowerService.namedGuardians(def);
                    for (int k = 0; k < named.size(); k++) {
                        if (data.getStory().has(jp.amemaru.lostconnection.tower.TowerService.guardianFlag(def.number(), named.get(k).id()))) {
                            bits |= 1 << (total + k);
                        }
                    }
                    total += named.size();
                }
                totals.put(def.number(), total);
                pillars.put(def.number(), bits);
            } else {
                totals.put(def.number(), def.pillars().size());
            }
        }
        return new SyncStoryS2C(data.getStory().opening(), OpeningService.isPending(player), Map.copyOf(pillars),
                Map.copyOf(totals),
                view == null ? -1 : view.index(), view == null ? 0 : view.total(), view == null ? "" : view.text(),
                view == null || view.dimension() == null ? null : view.dimension().location(), view == null ? null : view.target());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(opening);
        buf.writeBoolean(openingPending);
        buf.writeVarInt(pillars.size());
        for (Map.Entry<Integer, Integer> entry : pillars.entrySet()) {
            buf.writeVarInt(entry.getKey());
            buf.writeVarInt(entry.getValue());
        }
        buf.writeVarInt(pillarTotals.size());
        for (Map.Entry<Integer, Integer> entry : pillarTotals.entrySet()) {
            buf.writeVarInt(entry.getKey());
            buf.writeVarInt(entry.getValue());
        }
        buf.writeVarInt(guideIndex + 1);
        buf.writeVarInt(guideTotal);
        buf.writeUtf(guideText, 256);
        buf.writeBoolean(guideDimension != null && guideTarget != null);
        if (guideDimension != null && guideTarget != null) {
            buf.writeResourceLocation(guideDimension);
            buf.writeDouble(guideTarget.x);
            buf.writeDouble(guideTarget.y);
            buf.writeDouble(guideTarget.z);
        }
    }

    public static SyncStoryS2C decode(FriendlyByteBuf buf) {
        int opening = buf.readVarInt();
        boolean pending = buf.readBoolean();
        int n = Math.min(64, buf.readVarInt());
        Map<Integer, Integer> pillars = new HashMap<>();
        for (int i = 0; i < n; i++) {
            pillars.put(buf.readVarInt(), buf.readVarInt());
        }
        int t = Math.min(64, buf.readVarInt());
        Map<Integer, Integer> totals = new HashMap<>();
        for (int i = 0; i < t; i++) {
            totals.put(buf.readVarInt(), buf.readVarInt());
        }
        int index = buf.readVarInt() - 1;
        int total = buf.readVarInt();
        String text = buf.readUtf(256);
        ResourceLocation dimension = null;
        Vec3 target = null;
        if (buf.readBoolean()) {
            dimension = buf.readResourceLocation();
            target = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        }
        return new SyncStoryS2C(opening, pending, Map.copyOf(pillars), Map.copyOf(totals), index, total, text, dimension, target);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleStory(this));
    }
}
