package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.connection.ConnectionActions;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearService;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.npc.NpcEntity;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 20日目の街（Phase 8 その19の6。12月8日）：最終決戦の間の、コネリアの人々の持ち場と働き。Phase 0-A 8章の「20日間での変化」の20日目
 * （ガルド：防衛隊を率いる・リリア：支援隊を率いる・ドラン：支援隊の修理を指揮・セレナ：結界を支える祈りを指揮）と、17章の「役割は前夜祭で
 * 登録し、途中で入れ替えられる（倒れた本隊の人が支援隊へ移る、など）」から【補完】。
 *
 * <ul>
 *   <li><b>持ち場</b>：決戦の間（四つの環から結びまで。{@link #postsActive}）、NPCの定義の {@code battle_post} の所へ移り、終わると
 *       もとの所へ戻る（ガルドは大結晶の西で防衛隊を率い、リリアは補給結晶のそばで支援隊を率いる）。読み込まれている所にいるときだけ
 *       動かす（5秒ごとに見る。{@code guild.GuildEvents}）。持ち場がふさがっていれば、まわり3マスのうちの、立てる所へ</li>
 *   <li><b>ドランの修理の指揮</b>：決戦の間、ほかの人の装備を工房で直すと、その CP が2倍（{@link #cpMultiplier}。前夜祭の「職人の夜なべ」と
 *       同じ働き。重ならず、大きい方）。工房のドランに話すと、身につけている装備（手に持った武器と盾・防具）を、ただで直してくれる
 *       （{@link #repairByDoran}。ひとり10分に1回）</li>
 *   <li><b>役割の入れ替え</b>：決戦の間、倒れて教会へ戻った本隊の人に、リリア（支援隊）とガルド（防衛隊）のところで役割を変えられることを
 *       知らせる（{@link #onChurchReturn}）。変えるのは、ふたりとの会話（{@code amemaru:battle_roster}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class BattleDayService {
    /** ドランが、ただで直してくれる間（tick。ひとり10分に1回）。 */
    public static final int REPAIR_COOLDOWN = 20 * 60 * 10;
    /** ドランの修理の指揮の CP の倍率。 */
    public static final double REPAIR_CP = 2.0;
    /** 持ち場を探す範囲（マス）。 */
    private static final int POST_SEARCH = 3;
    /** 同じNPCを探す範囲（街の範囲を包む）。 */
    private static final double CITY = 256.0;

    /** ドランが次に直せる時（ゲームの時刻。保存しない）。 */
    private static final Map<UUID, Long> NEXT_REPAIR = new HashMap<>();

    private BattleDayService() {
    }

    // ================================================================ 決戦の間

    /**
     * 決戦の間か（四つの環から結びまで。出陣式の予告と場面の間は、まだ。終わってエンディングに入ったら、もう違う）。12月14日：2回目からの
     * 決戦（加わった人だけ）の間は、街の人は持ち場へ行かない（コネリアの防衛をしないため）【補完】。
     */
    public static boolean postsActive(MinecraftServer server) {
        return !jp.amemaru.lostconnection.tower.finale.FinaleRematch.fighting(server) && postsActive(FinaleService.stage(server));
    }

    /** その段階が、決戦の間か（自動テストからも）。 */
    public static boolean postsActive(FinaleService.Stage stage) {
        return stage == FinaleService.Stage.RINGS || stage == FinaleService.Stage.INVASION || stage == FinaleService.Stage.QUESTION
                || stage == FinaleService.Stage.SEVERANCE || stage == FinaleService.Stage.MUSUBI;
    }

    // ================================================================ 持ち場

    /**
     * NPCを、決戦の間は持ち場へ、そうでなければもとの所へ（{@code battle_post} のある人だけ。読み込まれている所にいるときだけ）。
     * 動かした人数（自動テストからも）。
     */
    public static int updatePosts(MinecraftServer server) {
        Optional<BlockPos> origin = TowerService.cityOrigin(server);
        if (origin.isEmpty()) {
            return 0;
        }
        return updatePosts(server.overworld(), origin.get(), postsActive(server), new AABB(origin.get()).inflate(CITY, 128.0, CITY));
    }

    /**
     * 街の真ん中 {@code origin} からの持ち場・もとの所へ、{@code area} の中のNPCを動かす（{@code battle} なら持ち場へ、そうでなければ
     * もとの所へ）。動かした人数（自動テストからは、テストの場所だけを {@code area} にする）。
     */
    public static int updatePosts(ServerLevel level, BlockPos origin, boolean battle, AABB city) {
        int moved = 0;
        for (NpcDef def : NpcDefs.all().values()) {
            if (def.battlePost() == null || def.home() == null || !"conelia".equals(def.home().place())) {
                continue;
            }
            Vec3 target = battle ? postSpot(level, at(origin, def.battlePost().pos())) : at(origin, def.home().pos());
            if (target == null) {
                // 持ち場が読み込まれていない・立てる所がない：動かさない（次に見たときに、また探す）
                continue;
            }
            float yaw = battle ? def.battlePost().yaw() : def.home().yaw();
            List<NpcEntity> found = level.getEntitiesOfClass(NpcEntity.class, city, npc -> def.id().equals(npc.npcId()));
            for (NpcEntity npc : found) {
                Vec3 now = npc.home();
                if (now != null && now.distanceToSqr(target) < 0.01) {
                    continue;
                }
                level.sendParticles(ParticleTypes.CLOUD, npc.getX(), npc.getY() + 1.0, npc.getZ(), 8, 0.25, 0.5, 0.25, 0.01);
                npc.setHome(target, yaw);
                npc.moveTo(target.x, target.y, target.z, yaw, 0.0F);
                npc.setYHeadRot(yaw);
                npc.setYBodyRot(yaw);
                level.sendParticles(ParticleTypes.END_ROD, target.x, target.y + 1.0, target.z, 8, 0.25, 0.5, 0.25, 0.01);
                moved++;
            }
        }
        return moved;
    }

    private static Vec3 at(BlockPos origin, Vec3 offset) {
        return new Vec3(origin.getX() + offset.x, origin.getY() + offset.y, origin.getZ() + offset.z);
    }

    /** 持ち場：決まりの所か、ふさがっていれば、まわり3マスのうちの、足もとが固くて上があいている所（なければ null）。 */
    @Nullable
    static Vec3 postSpot(ServerLevel level, Vec3 want) {
        BlockPos at = BlockPos.containing(want);
        if (!level.isLoaded(at)) {
            return null;
        }
        if (standable(level, at)) {
            return want;
        }
        for (int r = 1; r <= POST_SEARCH; r++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        BlockPos p = at.offset(dx, dy, dz);
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == r && standable(level, p)) {
                            return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean standable(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP);
    }

    // ================================================================ ドランの修理の指揮

    /** 職人の夜なべと同じく、決戦の間は、ほかの人の装備の修理の CP が2倍（ドランの修理の指揮）。 */
    public static double cpMultiplier(MinecraftServer server, ResourceLocation action) {
        return cpMultiplier(action, postsActive(server));
    }

    /** 決戦の間（{@code battle}）の、その行いの CP の倍率（自動テストからも）。 */
    public static double cpMultiplier(ResourceLocation action, boolean battle) {
        return ConnectionActions.REPAIR_FOR_OTHER.equals(action) && battle ? REPAIR_CP : 1.0;
    }

    /**
     * ドランが、身につけている装備（手に持った武器と盾・防具）を、ただで直す（決戦の間だけ。ひとり10分に1回）。直した数
     * （まだ決戦でなければ -1・待ちの間なら -2。チャットにドランの一言）。
     */
    public static int repairByDoran(ServerPlayer player) {
        return repairByDoran(player, postsActive(player.server), player.server.overworld().getGameTime());
    }

    /** 決戦の間（{@code battle}）・今の時（{@code now}。ゲームの時刻）で、ドランが直す（自動テストからも）。 */
    public static int repairByDoran(ServerPlayer player, boolean battle, long now) {
        NpcDef doran = NpcDefs.get(AmemaruMod.id("doran"));
        String name = doran == null ? "ドラン" : doran.name();
        if (!battle) {
            say(player, name, Component.translatable("message.amemaru.battle_repair.closed"));
            return -1;
        }
        Long next = NEXT_REPAIR.get(player.getUUID());
        if (next != null && now < next) {
            long minutes = Math.max(1, (next - now + 20 * 60 - 1) / (20 * 60));
            say(player, name, Component.translatable("message.amemaru.battle_repair.wait", minutes));
            return -2;
        }
        int repaired = repairAll(player);
        if (repaired <= 0) {
            say(player, name, Component.translatable("message.amemaru.battle_repair.none"));
            return 0;
        }
        NEXT_REPAIR.put(player.getUUID(), now + REPAIR_COOLDOWN);
        say(player, name, Component.translatable("message.amemaru.battle_repair.done"));
        player.sendSystemMessage(Component.translatable("message.amemaru.battle_repair.count", repaired, REPAIR_COOLDOWN / (20 * 60))
                .withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.8F, 1.1F);
        return repaired;
    }

    /** 身につけている装備の耐久を、みな最大に（壊れていた物も）。直した数。 */
    public static int repairAll(ServerPlayer player) {
        EquipmentDefs.Snapshot defs = EquipmentDefs.server();
        List<ItemStack> worn = new ArrayList<>(GearService.activeGear(player));
        if (!worn.contains(player.getMainHandItem())) {
            worn.add(player.getMainHandItem());
        }
        int repaired = 0;
        for (ItemStack stack : worn) {
            EquipmentDef def = stack.isEmpty() ? null : defs.get(stack);
            if (def == null || def.durability() <= 0 || GearData.durability(stack, def) >= def.durability()) {
                continue;
            }
            GearData.setDurability(stack, def, def.durability());
            repaired++;
        }
        if (repaired > 0) {
            PlayerData data = PlayerDataCapability.get(player).orElse(null);
            if (data != null) {
                LevelService.recompute(player, data);
            }
        }
        return repaired;
    }

    /** 待ちの間を消す（自動テストから）。 */
    public static void forgetRepair(ServerPlayer player) {
        NEXT_REPAIR.remove(player.getUUID());
    }

    private static void say(ServerPlayer player, String name, Component line) {
        player.displayClientMessage(Component.translatable("message.amemaru.bond.says", name, line).withStyle(ChatFormatting.WHITE), false);
    }

    // ================================================================ 役割の入れ替え

    /**
     * 決戦の間、倒れて教会へ戻った本隊の人に、役割を変えられる所を知らせる（0-A 17章「倒れた本隊の人が支援隊へ移る」。
     * {@code DownHandler.returnToChurch} から。時間切れ・リタイア・奈落のあと、どれもここを通る）。知らせたら true。
     */
    public static boolean onChurchReturn(ServerPlayer player) {
        MinecraftServer server = player.server;
        if (player.level() != server.overworld() || !postsActive(server)
                || BattleRoster.get(server).role(player.getUUID()) != BattleRoster.Role.MAIN) {
            return false;
        }
        player.sendSystemMessage(Component.translatable("message.amemaru.battle_day.respawn").withStyle(ChatFormatting.GRAY));
        return true;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        NEXT_REPAIR.clear();
    }
}
