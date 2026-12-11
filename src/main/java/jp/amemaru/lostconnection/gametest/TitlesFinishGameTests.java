package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.guild.TitleDef;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.npc.LiliaMemoryService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.forest.LostGuideService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 限定・隠し称号の仕上げ（12月7日。その19の3の3。Phase 0-A 22章）の自動テスト：ただいまを言った人・名もなき英雄・倒れぬ心・
 * 最後の砦・迷子の案内人。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TitlesFinishGameTests {
    private static final String EMPTY = "empty3x3x3";

    private TitlesFinishGameTests() {
    }

    /** ただいまを言った人：リリアに「ただいま」と声をかけたできごとで取れる。 */
    @GameTest(template = EMPTY, batch = "titles_finish")
    public static void tadaimaTitle(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        TitleDef def = title(helper, server, "said_im_home", LiliaMemoryService.TADAIMA_EVENT);
        FakePlayer p = fake(helper.getLevel(), "tadaima");
        TitleService.revoke(p, def.id());
        TitleService.onEvent(p, LiliaMemoryService.TADAIMA_EVENT);
        check(helper, data(helper, p).getGuild().hasTitle(def.id()), "リリアに「ただいま」と声をかけても、称号が取れません");
        TitleService.revoke(p, def.id());
        helper.succeed();
    }

    /** 名もなき英雄：称号を表示しないまま、違う章ボスを3体。同じボスは数えない。称号を表示していたら数えない。 */
    @GameTest(template = EMPTY, batch = "titles_finish")
    public static void namelessHero(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        TitleDef def = title(helper, server, "nameless_hero", TitleService.NAMELESS_EVENT);
        FakePlayer quiet = fake(helper.getLevel(), "nameless");
        FakePlayer shown = fake(helper.getLevel(), "shown");
        reset(quiet, def.id());
        reset(shown, def.id());
        TitleDef any = title(helper, server, "said_im_home", LiliaMemoryService.TADAIMA_EVENT);
        TitleService.onEvent(shown, LiliaMemoryService.TADAIMA_EVENT);
        TitleService.setDisplayed(shown, any.id());
        List<net.minecraft.server.level.ServerPlayer> both = List.of(quiet, shown);
        TitleService.onChapterBossNameless(both, 5);
        TitleService.onChapterBossNameless(both, 10);
        TitleService.onChapterBossNameless(both, 10);
        check(helper, !data(helper, quiet).getGuild().hasTitle(def.id()), "章ボス2体（同じボスを2回）で、名もなき英雄が取れます");
        TitleService.onChapterBossNameless(both, 15);
        check(helper, data(helper, quiet).getGuild().hasTitle(def.id()), "称号を表示しないまま章ボスを3体倒しても、名もなき英雄が取れません");
        check(helper, !data(helper, shown).getGuild().hasTitle(def.id()), "称号を表示していたのに、名もなき英雄が取れます");
        TitleService.setDisplayed(shown, null);
        TitleService.revoke(shown, any.id());
        reset(quiet, def.id());
        reset(shown, def.id());
        helper.succeed();
    }

    /** 倒れぬ心（一度もダウンせずに章ボス）・最後の砦（章ボス戦で一番多く受け止めて勝つ）。章ボスでなければ取れない。 */
    @GameTest(template = EMPTY, batch = "titles_finish")
    public static void chapterBossTitles(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ResourceLocation unfallen = AmemaruMod.id("unfallen");
        ResourceLocation bastion = AmemaruMod.id("last_bastion");
        FakePlayer tank = fake(helper.getLevel(), "tank");
        FakePlayer fell = fake(helper.getLevel(), "fell");
        for (FakePlayer p : List.of(tank, fell)) {
            TitleService.revoke(p, unfallen);
            TitleService.revoke(p, bastion);
        }
        List<net.minecraft.server.level.ServerPlayer> winners = List.of(tank, fell);
        ResourceLocation boss = AmemaruMod.id("ancient_guardian");
        TitleService.onBossKilled(winners, boss, false, Set.of(fell.getUUID()), tank.getUUID());
        check(helper, !data(helper, tank).getGuild().hasTitle(unfallen) && !data(helper, tank).getGuild().hasTitle(bastion),
                "章ボスでないのに、章ボスの称号が取れます");
        TitleService.onBossKilled(winners, boss, true, Set.of(fell.getUUID()), tank.getUUID());
        check(helper, data(helper, tank).getGuild().hasTitle(unfallen) && data(helper, tank).getGuild().hasTitle(bastion),
                "ダウンせず一番受け止めた人に、倒れぬ心か最後の砦がありません");
        check(helper, !data(helper, fell).getGuild().hasTitle(unfallen) && !data(helper, fell).getGuild().hasTitle(bastion),
                "ダウンした人に、倒れぬ心か最後の砦があります");
        for (FakePlayer p : List.of(tank, fell)) {
            TitleService.revoke(p, unfallen);
            TitleService.revoke(p, bastion);
        }
        check(helper, server != null, "サーバーがありません");
        helper.succeed();
    }

    /** 迷子の案内人：森で迷った人（ほかのパーティ）と30秒一緒に歩き、出口（森番の空き地）に着いたとき近くにいる。 */
    @GameTest(template = EMPTY, batch = "titles_finish")
    public static void lostGuide(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        TitleDef def = title(helper, server, "lost_guide", LostGuideService.EVENT);
        LostGuideService.clear();
        FakePlayer lost = fake(helper.getLevel(), "lost");
        FakePlayer guide = fake(helper.getLevel(), "guide");
        FakePlayer early = fake(helper.getLevel(), "early");
        for (FakePlayer p : List.of(lost, guide, early)) {
            TitleService.revoke(p, def.id());
        }
        long now = server.overworld().getGameTime();
        LostGuideService.onLooped(lost);
        check(helper, LostGuideService.lost(lost.getUUID(), now) && !LostGuideService.lost(guide.getUUID(), now), "森で迷った人が分かりません");
        // early は10秒だけ一緒に歩く。guide は30秒
        for (int s = 0; s < LostGuideService.TOGETHER_SECONDS; s++) {
            List<net.minecraft.server.level.ServerPlayer> onFloor = s < 10 ? List.of(lost, guide, early) : List.of(lost, guide);
            LostGuideService.tick(onFloor, pos -> false, now + s * 20L);
        }
        check(helper, LostGuideService.together(lost.getUUID(), guide.getUUID()) == LostGuideService.TOGETHER_SECONDS,
                "一緒に歩いた秒が数えられません");
        LostGuideService.tick(List.of(lost, guide, early), pos -> true, now + 700L);
        check(helper, data(helper, guide).getGuild().hasTitle(def.id()), "出口まで一緒に行っても、迷子の案内人が取れません");
        check(helper, !data(helper, early).getGuild().hasTitle(def.id()), "少ししか一緒に歩いていないのに、迷子の案内人が取れます");
        check(helper, !LostGuideService.lost(lost.getUUID(), now + 700L), "出口に着いたのに、まだ迷っています");
        for (FakePlayer p : List.of(lost, guide, early)) {
            TitleService.revoke(p, def.id());
        }
        LostGuideService.clear();
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static TitleDef title(GameTestHelper helper, MinecraftServer server, String id, String event) {
        TitleDef def = TitleService.def(server, AmemaruMod.id(id));
        check(helper, def != null && "event".equals(def.condition().type()) && event.equals(def.condition().key()),
                "称号「" + id + "」が、できごと「" + event + "」で取れません");
        return def;
    }

    private static void reset(FakePlayer player, ResourceLocation title) {
        TitleService.revoke(player, title);
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data != null) {
            for (int f = 5; f <= 20; f += 5) {
                data.getStory().remove(AmemaruMod.id("story/nameless_boss_" + f));
            }
        }
    }

    private static PlayerData data(GameTestHelper helper, FakePlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        check(helper, data != null, "自動テストの人に、記録がありません");
        return data;
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "amt_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-titles-finish:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(0.5, 64.0, 0.5, 0.0F, 0.0F);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
