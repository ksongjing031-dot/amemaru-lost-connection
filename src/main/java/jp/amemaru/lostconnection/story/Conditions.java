package jp.amemaru.lostconnection.story;

import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.Json;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 会話・ストーリーイベント・手引きに共通の条件（Phase 0-B 6章「共通の決まり」の {@code conditions}）。
 *
 * <ul>
 *   <li>{@code flags_all}・{@code flags_any}・{@code flags_none}：物語フラグ（サーバー全体のフラグと、本人のフラグのどちらかで立っていればよい）</li>
 *   <li>{@code day_min}・{@code day_max}：進行日の範囲。{@code chapter}：章</li>
 *   <li>{@code has_job}：戦闘職を選んでいるか（Phase 5で足した）。{@code job}：その戦闘職か</li>
 *   <li>{@code opening}：オープニングの進み（0・1・2。Phase 5で足した）。{@code opening_max}：オープニングの進みがこれ以下</li>
 *   <li>{@code affinity_min}・{@code title}：会話のNPCとの親密度の段階・称号を持っているか（Phase 6 その3で働く。親密度は、会話・
 *       クエストのNPCについて見る。NPCの分からない所では「足りている」とみなす）</li>
 *   <li>{@code remembered}：NPCがその人を覚えているか（11月25日。{@link jp.amemaru.lostconnection.npc.NpcMemoryService}。
 *       NPCの分からない所では「覚えている」とみなす）</li>
 *   <li>{@code production_job}：その生産職か（12月1日：14日目の剣の仕上げは、武器職人だけ）</li>
 *   <li>12月14日：物語フラグのうち {@code amemaru:finale/rematch_*} は、立てる印ではなく、2回目からの最終決戦のいまの様子から決める
 *       （{@link jp.amemaru.lostconnection.tower.finale.FinaleRematch#flag}。呼びかけられるか・加われるか・加わっているかなど）</li>
 *   <li>12月21日：{@code amemaru:gambler/*} も、立てる印ではなく、カジノの前の「酒に飲まれたギャンブラー」との様子から決める
 *       （{@link jp.amemaru.lostconnection.casino.GamblerService#flag}。度数の高いお酒を持っている・今日のヒントを聞いた・聞き終えた・
 *       カジノが開いていない）</li>
 * </ul>
 */
public record Conditions(List<ResourceLocation> flagsAll, List<ResourceLocation> flagsAny, List<ResourceLocation> flagsNone,
                         int dayMin, int dayMax, int chapter, @Nullable Boolean hasJob, @Nullable ResourceLocation job,
                         int opening, int openingMax, int affinityMin, @Nullable ResourceLocation title, @Nullable Boolean remembered,
                         @Nullable ResourceLocation productionJob) {
    public static final Conditions NONE = new Conditions(List.of(), List.of(), List.of(), 0, Integer.MAX_VALUE, 0, null, null, -1, -1, 0,
            null, null, null);

    public static Conditions parse(@Nullable JsonObject json) {
        if (json == null) {
            return NONE;
        }
        Boolean hasJob = json.has("has_job") ? Json.optionalBoolean(json, "has_job", false) : null;
        Boolean remembered = json.has("remembered") ? Json.optionalBoolean(json, "remembered", true) : null;
        return new Conditions(Json.idList(json, "flags_all"), Json.idList(json, "flags_any"), Json.idList(json, "flags_none"),
                Json.optionalInt(json, "day_min", 0, 0, ProgressionData.MAX_DAY),
                Json.optionalInt(json, "day_max", Integer.MAX_VALUE, 0, Integer.MAX_VALUE),
                Json.optionalInt(json, "chapter", 0, 0, 9), hasJob, Json.optionalId(json, "job"),
                Json.optionalInt(json, "opening", -1, -1, PlayerStory.OPENING_DONE),
                Json.optionalInt(json, "opening_max", -1, -1, PlayerStory.OPENING_DONE),
                Json.optionalInt(json, "affinity_min", 0, 0, 5), Json.optionalId(json, "title"), remembered,
                Json.optionalId(json, "production_job"));
    }

    /** その人について、条件がすべて合っているか（親密度は見ない）。 */
    public boolean test(ServerPlayer player) {
        return test(player, null);
    }

    /**
     * サーバー全体の条件（物語フラグ・進行日・章）だけで見る。NPCが現れるか（{@code appears}）など、人のいない所で使う。
     * 本人のフラグ・職業・オープニング・親密度・称号は見ない。
     */
    public boolean testServer(net.minecraft.server.MinecraftServer server) {
        StoryState state = StoryState.get(server);
        ProgressionData progress = ProgressionData.get(server);
        for (ResourceLocation flag : flagsAll) {
            if (!serverFlag(server, state, flag)) {
                return false;
            }
        }
        if (!flagsAny.isEmpty() && flagsAny.stream().noneMatch(f -> serverFlag(server, state, f))) {
            return false;
        }
        for (ResourceLocation flag : flagsNone) {
            if (serverFlag(server, state, flag)) {
                return false;
            }
        }
        int day = progress.day();
        if (day < dayMin || day > dayMax) {
            return false;
        }
        return chapter <= 0 || progress.chapter() == chapter;
    }

    /** その人について、条件がすべて合っているか。{@code npc} は親密度を見るNPC（会話・クエストのNPC）。 */
    public boolean test(ServerPlayer player, @Nullable ResourceLocation npc) {
        return check(player, npc, true);
    }

    /**
     * 12月7日（その19の3の7）：テストモードの管理者が、まだ公開していない会話を確かめる（Phase 0-B 10章 {@code testmode}）。公開の時期
     * （進行日の範囲と章）だけを見ずに、ほかの条件（物語フラグ・職業・親密度など）は同じに見る。
     */
    public boolean testPreview(ServerPlayer player, @Nullable ResourceLocation npc) {
        return check(player, npc, false);
    }

    /** 公開の時期を見ないで合っていても、見ると合わない（まだ公開していない）か。 */
    public boolean unreleased(ServerPlayer player, @Nullable ResourceLocation npc) {
        return !check(player, npc, true) && check(player, npc, false);
    }

    private boolean check(ServerPlayer player, @Nullable ResourceLocation npc, boolean release) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        StoryState state = StoryState.get(player.server);
        ProgressionData progress = ProgressionData.get(player.server);
        for (ResourceLocation flag : flagsAll) {
            if (!flag(player, state, data, flag)) {
                return false;
            }
        }
        if (!flagsAny.isEmpty()) {
            boolean any = false;
            for (ResourceLocation flag : flagsAny) {
                if (flag(player, state, data, flag)) {
                    any = true;
                    break;
                }
            }
            if (!any) {
                return false;
            }
        }
        for (ResourceLocation flag : flagsNone) {
            if (flag(player, state, data, flag)) {
                return false;
            }
        }
        int day = progress.day();
        if (release && (day < dayMin || day > dayMax)) {
            return false;
        }
        if (release && chapter > 0 && progress.chapter() != chapter) {
            return false;
        }
        if (hasJob != null && (data == null || (data.getCombatJob() != null) != hasJob)) {
            return false;
        }
        if (job != null && (data == null || !job.equals(data.getCombatJob()))) {
            return false;
        }
        if (opening >= 0 && (data == null || data.getStory().opening() != opening)) {
            return false;
        }
        if (openingMax >= 0 && (data == null || data.getStory().opening() > openingMax)) {
            return false;
        }
        // 親密度・称号（Phase 6 その3）
        if (affinityMin > 0 && npc != null && (data == null
                || jp.amemaru.lostconnection.guild.BondService.stage(data, npc) < affinityMin)) {
            return false;
        }
        if (title != null && (data == null || !data.getGuild().hasTitle(title))) {
            return false;
        }
        if (productionJob != null && (data == null || !productionJob.equals(data.getAdventure().productionJob()))) {
            return false;
        }
        // NPCの記憶（11月25日：6日目から、街の人の一部がプレイヤーを忘れる）
        if (remembered != null) {
            boolean remembers = npc == null || jp.amemaru.lostconnection.npc.NpcMemoryService.remembers(player, npc);
            return remembers == remembered;
        }
        return true;
    }

    private static boolean flag(ServerPlayer player, StoryState state, @Nullable PlayerData data, ResourceLocation flag) {
        // 12月21日：日程表の催しの様子（上位職になっている・お披露目した・大結晶前の問いに答えた。立てる印ではない）
        Boolean townEvent = jp.amemaru.lostconnection.town.events.TownEvents.flag(player.server, player, flag);
        if (townEvent != null) {
            return townEvent;
        }
        // 12月14日：2回目からの最終決戦の様子（立てる印ではない）
        Boolean rematch = jp.amemaru.lostconnection.tower.finale.FinaleRematch.flag(player.server, player, flag);
        if (rematch != null) {
            return rematch;
        }
        // 12月21日：カジノの前の「酒に飲まれたギャンブラー」の様子（お酒を持っている・今日のヒントを聞き終えた など。立てる印ではない）
        Boolean gambler = jp.amemaru.lostconnection.casino.GamblerService.flag(player.server, player, flag);
        if (gambler != null) {
            return gambler;
        }
        return state.has(flag) || (data != null && data.getStory().has(flag));
    }

    private static boolean serverFlag(net.minecraft.server.MinecraftServer server, StoryState state, ResourceLocation flag) {
        Boolean townEvent = jp.amemaru.lostconnection.town.events.TownEvents.flag(server, null, flag);
        if (townEvent != null) {
            return townEvent;
        }
        Boolean rematch = jp.amemaru.lostconnection.tower.finale.FinaleRematch.flag(server, null, flag);
        if (rematch != null) {
            return rematch;
        }
        Boolean gambler = jp.amemaru.lostconnection.casino.GamblerService.flag(server, null, flag);
        return gambler != null ? gambler : state.has(flag);
    }
}
