package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.raid.RaidDef;
import jp.amemaru.lostconnection.raid.RaidDefs;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.PlayerStory;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 12月7日：18日目の街のできごと（Phase 8 その17の2。{@code docs/phase8_town18.md}）。
 *
 * <ul>
 *   <li>{@link #raidsTwoAndThree}：2回目（14日目「灰霧の夜」）と3回目（18日目「白き前触れの夜」。決戦の予行演習）の街の襲撃。15分・頭・
 *       台詞・物語の印・場面。日ごとの回（13日目まで1回目、14〜17日目は2回目、18日目から3回目）。回を追うごとに強い。2回目には、
 *       14日目にまだ出さない言葉（召喚の言葉・最終断絶）がない</li>
 *   <li>{@link #doranTreasureFromDay18}：ドランの18日目の言葉（0-A 8章「それでも、あいつと打った日々はオレの宝だ」）。18日目から、
 *       NULLの目的が知れたあと（ch4/null_goal）に一度だけ</li>
 *   <li>{@link #gardAfterRaids}：2回目と3回目の襲撃のあとのガルド（3回目のあとは、2回目のあとの会話は出ない）</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownDay18GameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final ResourceLocation RAID1 = AmemaruMod.id("town_raid_1");
    private static final ResourceLocation RAID2 = AmemaruMod.id("town_raid_2");
    private static final ResourceLocation RAID3 = AmemaruMod.id("town_raid_3");
    private static final ResourceLocation DORAN = AmemaruMod.id("doran");
    private static final ResourceLocation GARD = AmemaruMod.id("gard");
    /** 0-A 8章のドランの18日目の言葉（確定）。 */
    private static final String TREASURE = "それでも、あいつと打った日々はオレの宝だ";
    private static final ResourceLocation NULL_GOAL = AmemaruMod.id("ch4/null_goal");
    private static final ResourceLocation TREASURE_SEEN = AmemaruMod.id("story/doran_treasure_seen");
    private static final ResourceLocation RAID2_DONE = AmemaruMod.id("ch3/raid2_done");
    private static final ResourceLocation RAID3_DONE = AmemaruMod.id("ch4/raid3_done");
    private static final ResourceLocation GARD_RAID2_SEEN = AmemaruMod.id("story/gard_raid2_seen");
    private static final ResourceLocation GARD_RAID3_SEEN = AmemaruMod.id("story/gard_raid3_seen");

    private TownDay18GameTests() {
    }

    @GameTest(template = EMPTY)
    public static void raidsTwoAndThree(GameTestHelper helper) {
        check(helper, RaidDefs.loader().errors().isEmpty(), "襲撃の定義に問題があります：" + RaidDefs.loader().errors());
        RaidDef one = RaidDefs.get(RAID1);
        RaidDef two = RaidDefs.get(RAID2);
        RaidDef three = RaidDefs.get(RAID3);
        check(helper, one != null && two != null && three != null, "1〜3回目の襲撃の定義がそろっていません");
        check(helper, two.order() == 2 && two.day() == 14 && three.order() == 3 && three.day() == 18,
                "2回目が14日目・3回目が18日目になっていません（0-A：9・14・18日目の夜）");
        for (RaidDef def : List.of(one, two, three)) {
            check(helper, def.minutes() == 15, def.id() + "：守る時間が15分ではありません（0-A 15章の確定）");
            check(helper, def.leaderWave() != null, def.id() + "：頭の出る波がありません");
            for (String moment : List.of("announce", "start", "wave", "leader", "leader_down", "pillar_broken", "held", "failed")) {
                check(helper, !def.lines(moment).isEmpty(), def.id() + "：「" + moment + "」の台詞がありません");
            }
            check(helper, def.flags().done() != null && def.flags().held() != null && def.flags().failed() != null,
                    def.id() + "：物語の印（done・held・failed）がそろっていません");
            for (String type : List.of("raid_start", "raid_held", "raid_failed")) {
                check(helper, StoryEventManager.all().stream().anyMatch(e -> e.triggerType().equals(type)
                        && e.triggerZone().equals(def.id().toString())), def.id() + "：場面「" + type + "」がありません");
            }
        }
        check(helper, RaidDefs.forDay(1) == one && RaidDefs.forDay(13) == one && RaidDefs.forDay(14) == two && RaidDefs.forDay(17) == two
                        && RaidDefs.forDay(18) == three && RaidDefs.forDay(20) == three,
                "進行日に合う回が、13日目まで1回目・14〜17日目は2回目・18日目から3回目になっていません");
        check(helper, one.scaling().strength() < two.scaling().strength() && two.scaling().strength() < three.scaling().strength()
                        && one.crystalDurability() < two.crystalDurability() && two.crystalDurability() < three.crystalDurability()
                        && one.waves().size() <= two.waves().size() && two.waves().size() <= three.waves().size(),
                "回を追うごとに、敵が強く・大結晶が固く・波が多くなっていません");
        check(helper, "白き前触れの夜".equals(three.name()) && three.lines("start").stream().anyMatch(l -> l.text().contains("決戦の稽古")),
                "3回目が「決戦の予行演習」になっていません");
        // 2回目は14日目：召喚の言葉（15日目から）・最終断絶とNULLの目的（18日目から）・ドランの18日目の言葉は出さない
        StringBuilder all = new StringBuilder();
        for (List<RaidDef.Line> lines : two.lines().values()) {
            for (RaidDef.Line line : lines) {
                all.append(line.text()).append('\n');
            }
        }
        for (StoryEventDef event : StoryEventManager.all()) {
            if (event.triggerZone().equals(RAID2.toString())) {
                for (StoryEventDef.Step step : event.steps()) {
                    all.append(step.json().toString()).append('\n');
                }
            }
        }
        for (String word : List.of("召喚", "呼ばれた", "選ばれた", "最終断絶", "二度と泣かないように", TREASURE)) {
            check(helper, all.indexOf(word) < 0, "2回目（14日目）の襲撃に、まだ出さない言葉「" + word + "」があります");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town18_dialogue")
    public static void doranTreasureFromDay18(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer player = fake(helper, "treasure");
        PlayerData data = setup(player);
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        int oldOpening = data.getStory().opening();
        ResourceLocation treasure = AmemaruMod.id("doran/day18_treasure");
        try {
            DialogueDef def = DialogueDefs.get(treasure);
            check(helper, def != null && def.npc().equals(DORAN), "ドランの18日目の会話がありません");
            check(helper, def.nodes().values().stream().anyMatch(n -> TREASURE.equals(n.text())),
                    "ドランの18日目の会話に、確定の言葉「" + TREASURE + "」がそのまま入っていません");
            data.getStory().setOpening(PlayerStory.OPENING_DONE);
            data.getStory().remove(TREASURE_SEEN);
            data.getStory().add(NULL_GOAL);
            progression.setDay(17);
            DialogueDef day17 = DialogueDefs.choose(player, DORAN);
            check(helper, day17 == null || !day17.id().equals(treasure), "17日目に、ドランが18日目の言葉を話しました");
            progression.setDay(18);
            DialogueDef day18 = DialogueDefs.choose(player, DORAN);
            check(helper, day18 != null && day18.id().equals(treasure),
                    "18日目、NULLの目的が知れたあとに、ドランの18日目の会話になりません：" + (day18 == null ? null : day18.id()));
            data.getStory().add(TREASURE_SEEN);
            DialogueDef again = DialogueDefs.choose(player, DORAN);
            check(helper, again == null || !again.id().equals(treasure), "ドランの18日目の会話が、二度出ます");
        } finally {
            progression.setDay(originalDay);
            data.getStory().setOpening(oldOpening);
            data.getStory().remove(TREASURE_SEEN);
            data.getStory().remove(NULL_GOAL);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town18_dialogue")
    public static void gardAfterRaids(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer player = fake(helper, "gard_raids");
        PlayerData data = setup(player);
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        int oldOpening = data.getStory().opening();
        List<ResourceLocation> flags = List.of(RAID2_DONE, RAID3_DONE, GARD_RAID2_SEEN, GARD_RAID3_SEEN);
        // ふつうに18日目まで来た人（16日目にギルドの鍵を受け取り、天門が開いたあとの話も聞いた。5日目の昇格式も済んだ）
        List<ResourceLocation> progress = List.of(AmemaruMod.id("story/guild_key_given"), AmemaruMod.id("ch4/heaven_gate"),
                AmemaruMod.id("story/gard_heaven_seen"), AmemaruMod.id("story/promotion_ceremony_done"));
        try {
            data.getStory().setOpening(PlayerStory.OPENING_DONE);
            flags.forEach(data.getStory()::remove);
            progress.forEach(data.getStory()::add);
            progression.setDay(15);
            data.getStory().add(RAID2_DONE);
            DialogueDef after2 = DialogueDefs.choose(player, GARD);
            check(helper, after2 != null && after2.id().equals(AmemaruMod.id("gard/raid2_after")),
                    "2回目の襲撃のあとに、ガルドの会話になりません：" + (after2 == null ? null : after2.id()));
            progression.setDay(18);
            data.getStory().add(RAID3_DONE);
            DialogueDef after3 = DialogueDefs.choose(player, GARD);
            check(helper, after3 != null && after3.id().equals(AmemaruMod.id("gard/raid3_after")),
                    "3回目の襲撃のあとに、ガルドの稽古の会話になりません：" + (after3 == null ? null : after3.id()));
            data.getStory().add(GARD_RAID3_SEEN);
            DialogueDef later = DialogueDefs.choose(player, GARD);
            check(helper, later == null || !later.id().getPath().startsWith("gard/raid"),
                    "3回目のあとの会話を聞いたのに、襲撃のあとの会話（2回目の分も）が出ます：" + (later == null ? null : later.id()));
        } finally {
            progression.setDay(originalDay);
            data.getStory().setOpening(oldOpening);
            flags.forEach(data.getStory()::remove);
            progress.forEach(data.getStory()::remove);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static PlayerData setup(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, 70);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amg_" + name;
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("amemaru-gametest-town18:" + name).getBytes(StandardCharsets.UTF_8)),
                full.substring(0, Math.min(16, full.length())));
        FakePlayer player = FakePlayerFactory.get(level, profile);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
