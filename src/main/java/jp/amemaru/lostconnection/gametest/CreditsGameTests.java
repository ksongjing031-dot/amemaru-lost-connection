package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.connection.ConnectionCategory;
import jp.amemaru.lostconnection.guild.TitleDef;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.finale.CreditsService;
import jp.amemaru.lostconnection.tower.finale.EndingService;
import jp.amemaru.lostconnection.tower.finale.FinaleQuestion;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * エンディングのスタッフロールと、最終決戦の称号（12月7日。その19の3の2。Phase 0-A 13章「個人の貢献記録とスタッフロール」・17章・
 * 22章「中枢に至りし者」「答えた人」）の自動テスト。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CreditsGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 0-A 13章の一行の型（〇〇 に数が入る）。 */
    private static final Map<ConnectionCategory, String> TEMPLATES = new LinkedHashMap<>();

    static {
        TEMPLATES.put(ConnectionCategory.COMBAT, "〇〇体の魔物から、仲間の道を切り開いた");
        TEMPLATES.put(ConnectionCategory.PRODUCTION, "〇〇人のために、〇〇個の装備を打った");
        TEMPLATES.put(ConnectionCategory.TRADE, "〇〇回の取引で、街に品物を巡らせた");
        TEMPLATES.put(ConnectionCategory.SOCIAL, "〇〇回、倒れた仲間の手を取った");
        TEMPLATES.put(ConnectionCategory.PLAY, "〇〇匹の魚と、〇〇の思い出を釣り上げた");
        TEMPLATES.put(ConnectionCategory.TOWN, "〇〇ノットを、街の明日に託した");
        TEMPLATES.put(ConnectionCategory.STORY, "〇〇枚の古代記録を、未来へ読み継いだ");
    }

    private CreditsGameTests() {
    }

    /** その人らしい一行：13章の型のまま。一番上位の分野（並んだら戦闘以外）。数が0の分野は使わない。 */
    @GameTest(template = EMPTY, batch = "credits_rules")
    public static void creditsLines(GameTestHelper helper) {
        long[] n = {120, 3, 7, 15, 9, 200, 4, 5000, 30};
        String[] want = {"120体の魔物から、仲間の道を切り開いた", "3人のために、7個の装備を打った", "15回の取引で、街に品物を巡らせた",
                "9回、倒れた仲間の手を取った", "200匹の魚と、4の思い出を釣り上げた", "5000ノットを、街の明日に託した", "30枚の古代記録を、未来へ読み継いだ"};
        int i = 0;
        for (Map.Entry<ConnectionCategory, String> e : TEMPLATES.entrySet()) {
            String key = "credits.amemaru.line." + e.getKey().key();
            check(helper, Component.translatable(key).getString().replace("%s", "〇〇").equals(e.getValue()),
                    "一行の型が 0-A 13章と違います：" + e.getKey().key());
            check(helper, want[i].equals(CreditsService.line(e.getKey(), n)), "一行が違います：" + CreditsService.line(e.getKey(), n));
            i++;
        }
        long[] zero = new long[9];
        for (ConnectionCategory c : ConnectionCategory.values()) {
            check(helper, CreditsService.line(c, zero) == null, "数が0なのに、一行ができます：" + c.key());
        }
        check(helper, "12匹の魚を釣り上げた".equals(CreditsService.line(ConnectionCategory.PLAY, new long[]{0, 0, 0, 0, 0, 12, 0, 0, 0})),
                "記憶魚を釣っていない人の一行が違います");
        // 一番上位の分野。A：戦闘1位・生産2位 → 戦闘。B：戦闘2位・生産1位 → 生産。C：戦闘1位（A と同じ）・街1位 → 戦闘以外の街
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        Map<UUID, long[]> table = new LinkedHashMap<>();
        table.put(a, row(500, 50, 0, 0, 0, 0, 0));
        table.put(b, row(100, 60, 0, 0, 0, 0, 0));
        table.put(c, row(500, 0, 0, 0, 0, 30, 0));
        check(helper, CreditsService.ranking(table, a).get(0) == ConnectionCategory.COMBAT, "A の一行の分野が、戦闘になりません");
        check(helper, CreditsService.ranking(table, b).get(0) == ConnectionCategory.PRODUCTION, "B の一行の分野が、生産になりません");
        check(helper, CreditsService.ranking(table, c).get(0) == ConnectionCategory.TOWN, "並んだとき、戦闘以外の分野が先になりません");
        check(helper, !CreditsService.ranking(table, c).contains(ConnectionCategory.PRODUCTION), "CP が0の分野が、並びに入っています");
        check(helper, CreditsService.ranking(table, UUID.randomUUID()).isEmpty(), "CP のない人に、分野があります");
        helper.succeed();
    }

    /** ほかの人のための制作：作った数と、相手の人数（同じ人は1人。自分のためは数えない）。 */
    @GameTest(template = EMPTY, batch = "credits_rules")
    public static void creditsHelped(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID crafter = UUID.randomUUID();
        UUID r1 = UUID.randomUUID();
        UUID r2 = UUID.randomUUID();
        CreditsService.helped(server, crafter, r1);
        CreditsService.helped(server, crafter, r1);
        CreditsService.helped(server, crafter, r2);
        CreditsService.helped(server, crafter, crafter);
        CreditsService.helped(server, null, r1);
        CompoundTag tag = CreditsService.Ledger.get(server).get(crafter);
        check(helper, tag != null && tag.getLong("helped") == 3 && tag.getList("helpedFor", Tag.TAG_STRING).size() == 2,
                "ほかの人のための制作の数か、相手の人数が違います");
        CreditsService.Ledger.get(server).forget(crafter);
        helper.succeed();
    }

    /** スタッフロールの中身：題・人々・寄付者の銘板・物語の人々（主な人・マルグリット・リンク・コア・NULL）・制作（データから）。 */
    @GameTest(template = EMPTY, batch = "credits_rules")
    public static void creditsPayload(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CompoundTag tag = CreditsService.payload(server);
        check(helper, "credits".equals(tag.getString("event")) && "AMEMARU: LOST CONNECTION".equals(tag.getString("header")),
                "スタッフロールの題がありません");
        check(helper, tag.contains("people") && tag.contains("donors"), "人々か、寄付者の銘板がありません");
        List<String> cast = new ArrayList<>();
        for (Tag t : tag.getList("cast", Tag.TAG_COMPOUND)) {
            cast.add(((CompoundTag) t).getString("name"));
        }
        for (String name : List.of("リリア", "ガルド", "ドラン", "セレナ", "エルネスト", "ノア", "マルグリット", "リンク・コア", "NULL")) {
            check(helper, cast.contains(name), "物語の人々に「" + name + "」がいません：" + cast);
        }
        check(helper, cast.indexOf("リリア") == 0, "物語の人々が、主な人からはじまりません");
        check(helper, cast.stream().distinct().count() == cast.size(), "物語の人々に、同じ名前が2度あります");
        check(helper, tag.getList("creators", Tag.TAG_COMPOUND).size() >= 2, "制作者がデータから読めません");
        helper.succeed();
    }

    /** 称号：中枢に至りし者（最終決戦に参加する）・答えた人（問いに自分の言葉で答える。隠し称号）。 */
    @GameTest(template = EMPTY, batch = "credits_titles", timeoutTicks = 200)
    public static void endingTitles(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        TitleDef joined = TitleService.def(server, AmemaruMod.id("core_reacher"));
        TitleDef answered = TitleService.def(server, AmemaruMod.id("answered"));
        check(helper, joined != null && "event".equals(joined.condition().type()) && EndingService.JOINED_EVENT.equals(joined.condition().key()),
                "称号「中枢に至りし者」が、決戦に加わったできごとで取れません");
        check(helper, answered != null && answered.kind() == TitleDef.Kind.HIDDEN && "event".equals(answered.condition().type())
                && EndingService.ANSWERED_EVENT.equals(answered.condition().key()), "隠し称号「答えた人」が、問いに答えたできごとで取れません");
        FinaleService.stop(server);
        FinaleQuestion.testOpen(server);
        FakePlayer words = fake(helper.getLevel(), "words");
        FakePlayer quiet = fake(helper.getLevel(), "quiet");
        PlayerData wd = PlayerDataCapability.get(words).orElse(null);
        PlayerData qd = PlayerDataCapability.get(quiet).orElse(null);
        check(helper, wd != null && qd != null, "自動テストの人に、記録がありません");
        TitleService.revoke(words, answered.id());
        TitleService.revoke(quiet, answered.id());
        // 12月14日：称号は一人一回（前の決戦に加わった人には出さない）。この自動テストの人は、まだ加わっていないことにする
        jp.amemaru.lostconnection.tower.finale.FinaleRematch.clearVeteransForTest(server);
        TitleService.revoke(words, joined.id());
        TitleService.revoke(quiet, joined.id());
        check(helper, FinaleQuestion.answer(words, 0, "また会おう") == FinaleQuestion.Result.OK
                && FinaleQuestion.answer(quiet, 1, "") == FinaleQuestion.Result.OK, "問いに答えられません");
        check(helper, wd.getGuild().hasTitle(answered.id()), "自分の言葉で答えても、隠し称号「答えた人」が取れません");
        check(helper, !qd.getGuild().hasTitle(answered.id()), "ことばなしで答えたのに、「答えた人」が取れます");
        FinaleService.stop(server);
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static long[] row(long combat, long production, long trade, long social, long play, long town, long story) {
        long[] r = new long[ConnectionCategory.values().length];
        r[ConnectionCategory.COMBAT.ordinal()] = combat;
        r[ConnectionCategory.PRODUCTION.ordinal()] = production;
        r[ConnectionCategory.TRADE.ordinal()] = trade;
        r[ConnectionCategory.SOCIAL.ordinal()] = social;
        r[ConnectionCategory.PLAY.ordinal()] = play;
        r[ConnectionCategory.TOWN.ordinal()] = town;
        r[ConnectionCategory.STORY.ordinal()] = story;
        return r;
    }

    private static FakePlayer fake(ServerLevel level, String name) {
        String full = "amc_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-credits:" + name).getBytes(StandardCharsets.UTF_8));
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
