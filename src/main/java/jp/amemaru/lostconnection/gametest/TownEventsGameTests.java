package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryItem;
import jp.amemaru.lostconnection.admin.EventCommands;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.guild.GuildState;
import jp.amemaru.lostconnection.guild.TitleDef;
import jp.amemaru.lostconnection.guild.TitleDefs;
import jp.amemaru.lostconnection.item.MementoItem;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.events.ContestService;
import jp.amemaru.lostconnection.town.events.DeliveryDef;
import jp.amemaru.lostconnection.town.events.DeliveryDefs;
import jp.amemaru.lostconnection.town.events.DeliveryService;
import jp.amemaru.lostconnection.town.events.ProgramService;
import jp.amemaru.lostconnection.town.events.TownEvents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 12月21日：日程表の催し（週ごとの全員納品・職人週間と生産品評会・出し物募集・記憶の帰還祭・転職のお披露目・エルネストの講義・
 * 15日目の夜の大結晶前の会話。{@link TownEvents}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownEventsGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 12章の伏線の管理：14日目までに出してはいけない言葉（講義・帰還祭の思い出話）。 */
    private static final List<String> NG_BEFORE_15 = List.of("召喚", "呼ばれ", "選ばれ", "全域同期", "最終断絶");
    /** 17日目までに出してはいけない言葉（15日目の夜の会話）。 */
    private static final List<String> NG_BEFORE_18 = List.of("最終断絶");

    private TownEventsGameTests() {
    }

    /**
     * 定義：全員納品3つ（1週目 古代石5,000 → 記念碑・2週目 霜銀と灼鋼の原石 各2,500 → 大炉・3週目 光の糸1,500 → 飾り門。0-A 15章の
     * 25人基準）、記念品・称号・街の形がある。生産品評会の限定称号3つ。催し5つが {@code event} に並び、名前がある。講義と大結晶前の夜の
     * 場面、思い出話の会話がある。12章の伏線の言葉を、その日より前の場面で使っていない。
     */
    @GameTest(template = EMPTY)
    public static void townEventDefinitionsLoad(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        check(DeliveryDefs.loader().errors().isEmpty() && DeliveryDefs.all().size() == 3,
                "全員納品の定義が読めません（" + DeliveryDefs.all().size() + "）：" + DeliveryDefs.loader().errors());
        List<DeliveryDef> list = DeliveryDefs.ordered();
        expect(list.get(0), 1, 1, 7, "tower_plaza_monument", new String[]{"ancient_stone"}, new long[]{5000});
        expect(list.get(1), 2, 8, 15, "workshop_great_forge", new String[]{"frost_silver", "scorch_ore"}, new long[]{2500, 2500});
        expect(list.get(2), 3, 16, 19, "plaza_festival_garland", new String[]{"light_thread"}, new long[]{1500});
        for (DeliveryDef def : list) {
            for (DeliveryDef.Goal g : def.items()) {
                check(ForgeRegistries.ITEMS.containsKey(g.item()), "全員納品の品がありません：" + g.item());
            }
            Item memento = ForgeRegistries.ITEMS.getValue(def.memento());
            check(memento instanceof MementoItem, "記念品がありません：" + def.memento());
            TitleDef title = TitleDefs.get(def.title());
            check(title != null && "event".equals(title.condition().type()) && def.title().getPath().equals(title.condition().key()),
                    "全員納品の称号（できごと " + def.title().getPath() + "）がありません");
            check(server.getStructureManager().get(new ResourceLocation(AmemaruMod.MOD_ID, "map/conelia/" + def.overlay())).isPresent(),
                    "全員納品のあとの街の形がありません：" + def.overlay());
        }
        for (ContestService.Category c : ContestService.Category.values()) {
            TitleDef title = TitleDefs.get(AmemaruMod.id("contest_" + c.id()));
            check(title != null && title.kind() == TitleDef.Kind.LIMITED && "first".equals(title.condition().type())
                    && ("contest_" + c.id()).equals(title.condition().key()), "生産品評会の限定称号がありません：" + c.id());
        }
        JsonObject lang = AdminFinishGameTests.lang();
        for (String id : List.of(TownEvents.CONTEST, TownEvents.MEMORY_FESTIVAL, TownEvents.JOB_SHOWCASE, TownEvents.LECTURE, TownEvents.CRYSTAL_NIGHT)) {
            check(EventCommands.ids().contains(id), "催しが event に並んでいません：" + id);
            check(lang.has("event.amemaru." + id), "催しの名前がありません：" + id);
            check(lang.has("screen.amemaru.town_events.today." + id) || TownEvents.CONTEST.equals(id), "今日の催しの説明がありません：" + id);
        }
        StoryEventDef lecture = StoryEventManager.get(TownEvents.LECTURE_EVENT);
        StoryEventDef night = StoryEventManager.get(TownEvents.CRYSTAL_EVENT);
        check(lecture != null && lecture.replayable() && night != null, "講義・大結晶前の夜の場面がありません");
        noWords(texts(lecture), NG_BEFORE_15, "講義");
        noWords(texts(night), NG_BEFORE_18, "大結晶前の夜");
        for (String npc : List.of("lilia", "gard", "pokka", "petra", "gisele", "bard")) {
            DialogueDef talk = DialogueDefs.get(AmemaruMod.id(npc + "/memory_festival"));
            check(talk != null, "思い出話の会話がありません：" + npc);
            noWords(texts(talk), NG_BEFORE_15, "思い出話（" + npc + "）");
        }
        DialogueDef question = DialogueDefs.get(AmemaruMod.id("gard/crystal_night"));
        check(question != null && question.node("s1") != null && question.node("s1").choices().size() == TownEvents.ANSWERS,
                "ガルドの問いの答えが4つありません");
        check(DialogueDefs.get(AmemaruMod.id("gard/job_showcase")) != null, "お披露目のガルドの会話がありません");
        // 会話の条件の、立てる印ではない様子：ほかの印は見ない
        check(TownEvents.flag(server, null, TownEvents.QUEEN_DOWN) == null, "催しの様子が、ほかの物語の印を横取りしました");
        check(Boolean.FALSE.equals(TownEvents.flag(server, null, AmemaruMod.id("town_event/promoted"))), "人のいない上位職の様子が違います");
        helper.succeed();
    }

    /**
     * 全員納品：受付の間だけ、手持ちの品を目標の残りまで納める（品はなくなる）。目標に届くと達成（物語の印）。記念品と称号は一人一度。
     * 締め切りの次の日になると、届かなかった全員納品は閉じる。
     */
    @GameTest(template = EMPTY)
    public static void deliveryCompletesAndRewards(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        DeliveryDef week1 = DeliveryDefs.get(AmemaruMod.id("week1_monument"));
        DeliveryDef week2 = DeliveryDefs.get(AmemaruMod.id("week2_great_forge"));
        check(week1 != null && week2 != null, "全員納品の定義がありません");
        ResourceLocation stoneId = week1.items().get(0).item();
        Item stone = ForgeRegistries.ITEMS.getValue(stoneId);
        DeliveryService.setTestMode(true);
        try {
            DeliveryService.reset(server, week1);
            DeliveryService.reset(server, week2);
            FakePlayer a = fake(helper, "deliver_a");
            FakePlayer b = fake(helper, "deliver_b");
            a.getInventory().clearContent();
            b.getInventory().clearContent();
            progression.setDay(3);
            check(DeliveryService.current(server) == week1, "3日目に受付中なのが1週目ではありません");
            check("town_event.amemaru.error.delivery_nothing".equals(DeliveryService.give(a)), "納める品がないのに納められました");
            long goal = DeliveryService.goal(server, week1.items().get(0));
            check(goal > 100, "1週目の目標が小さすぎます：" + goal);
            a.getInventory().add(new ItemStack(stone, 64));
            a.getInventory().add(new ItemStack(Items.DIRT, 10));
            check(DeliveryService.give(a) == null, "古代石を納められません");
            DeliveryService.Entry entry = DeliveryService.Data.get(server).entry(week1.id());
            check(entry.delivered(stoneId) == 64 && entry.by(a.getUUID()) == 64 && count(a, stone) == 0 && count(a, Items.DIRT) == 10,
                    "納めた数・手持ちが違います（" + entry.delivered(stoneId) + "）");
            DeliveryService.adminAdd(server, week1, stoneId, goal - 64 - 10);
            check(!entry.done(), "目標に届く前に達成になりました");
            b.getInventory().add(new ItemStack(stone, 30));
            check(DeliveryService.give(b) == null, "残りを納められません");
            check(count(b, stone) == 20 && entry.by(b.getUUID()) == 10, "目標をこえて取りました（手持ち " + count(b, stone) + "）");
            check(entry.done() && StoryState.get(server).has(week1.flag()), "目標に届いても達成になりません");
            check(DeliveryService.current(server) == null, "達成したのに受付中のままです");
            check(DeliveryService.reward(a, week1) && !DeliveryService.reward(a, week1), "記念品と称号が一人一度になりません");
            check(count(a, ForgeRegistries.ITEMS.getValue(week1.memento())) == 1, "記念品が届きません");
            check(data(a).getGuild().hasTitle(week1.title()), "称号が届きません：" + week1.title());
            // 2週目：8日目から。15日目のうちに届かなければ、16日目に閉じる
            progression.setDay(8);
            check(DeliveryService.current(server) == week2 && "open".equals(DeliveryService.status(server, week2)), "8日目に2週目が始まりません");
            progression.setDay(16);
            DeliveryService.Entry entry2 = DeliveryService.Data.get(server).entry(week2.id());
            TownEvents.onDayChanged(server, 15, 16);
            check("closed".equals(DeliveryService.status(server, week2)) && !entry2.done(), "締め切りを過ぎても閉じません");
            check(!DeliveryService.reward(a, week2), "届かなかった全員納品の記念品が届きました");
        } finally {
            resetAll(server);
            progression.setDay(originalDay);
            DeliveryService.setTestMode(false);
        }
        helper.succeed();
    }

    /**
     * 職人週間と生産品評会：8日目から、自分で作った品だけを部門ごとに出品できる。投票は自分の品以外に1票（入れなおせる）。表彰で、
     * 1票以上の一等に部門の限定称号。
     */
    @GameTest(template = EMPTY)
    public static void contestRulesAndAward(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        ResourceLocation weaponTitle = AmemaruMod.id("contest_weapon");
        GuildState guild = GuildState.get(server);
        try {
            ContestService.reset(server);
            guild.clearHolders(weaponTitle);
            FakePlayer smith = fake(helper, "contest_smith");
            FakePlayer voter = fake(helper, "contest_voter");
            FakePlayer voter2 = fake(helper, "contest_voter2");
            ItemStack sword = new ItemStack(item("ancient_stone_sword"));
            check(ContestService.categoryOf(sword) == ContestService.Category.WEAPON, "剣が武器の部になりません");
            check(ContestService.categoryOf(new ItemStack(item("ancient_stone_shield"))) == ContestService.Category.ARMOR
                    && ContestService.categoryOf(new ItemStack(item("ancient_stone_cuirass"))) == ContestService.Category.ARMOR,
                    "盾・鎧が防具の部になりません");
            Item ring = item("aizuchi_ring");
            check(!(ring instanceof AccessoryItem) || ContestService.categoryOf(new ItemStack(ring)) == ContestService.Category.ACCESSORY,
                    "アクセサリーがアクセサリーの部になりません");
            check(ContestService.categoryOf(new ItemStack(Items.DIRT)) == null, "土が出品できる品になりました");

            progression.setDay(7);
            smith.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
            check("town_event.amemaru.error.contest_not_yet".equals(ContestService.enter(smith)), "7日目に出品できました");
            progression.setDay(8);
            smith.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            check("town_event.amemaru.error.contest_empty_hand".equals(ContestService.enter(smith)), "手が空でも出品できました");
            smith.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
            check("town_event.amemaru.error.contest_kind".equals(ContestService.enter(smith)), "土を出品できました");
            smith.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
            check("town_event.amemaru.error.contest_not_mine".equals(ContestService.enter(smith)), "作り手のない品を出品できました");
            ItemStack mine = sword.copy();
            CompoundTag gear = mine.getOrCreateTagElement(GearData.TAG);
            gear.putString("crafter", smith.getGameProfile().getName());
            gear.putUUID("crafterId", smith.getUUID());
            smith.setItemInHand(InteractionHand.MAIN_HAND, mine);
            check(ContestService.enter(smith) == null, "自分で作った剣を出品できません");
            ContestService.Data data = ContestService.Data.get(server);
            check(data.entries(ContestService.Category.WEAPON).containsKey(smith.getUUID()) && !smith.getMainHandItem().isEmpty(),
                    "出品が残らない・品が手元から消えました");
            check("town_event.amemaru.error.contest_vote_not_yet".equals(ContestService.vote(voter, ContestService.Category.WEAPON,
                    smith.getUUID())), "投票の前に投票できました");

            check(ContestService.openVoting(server, 0) && ContestService.voting(server) && EventCommands.running(server, TownEvents.CONTEST),
                    "投票がひらきません");
            check("town_event.amemaru.error.contest_entry_closed".equals(ContestService.enter(smith)), "投票の間に出品できました");
            check("town_event.amemaru.error.contest_own".equals(ContestService.vote(smith, ContestService.Category.WEAPON, smith.getUUID())),
                    "自分の品に投票できました");
            check(ContestService.vote(voter, ContestService.Category.WEAPON, smith.getUUID()) == null
                    && ContestService.vote(voter, ContestService.Category.WEAPON, smith.getUUID()) == null
                    && ContestService.vote(voter2, ContestService.Category.WEAPON, smith.getUUID()) == null, "投票できません");
            check(ContestService.votesFor(data, ContestService.Category.WEAPON, smith.getUUID()) == 2, "入れなおしで票が増えました");
            check(ContestService.closeVoting(server) && "done".equals(ContestService.phase(server)), "表彰できません");
            check(guild.holders(weaponTitle).stream().anyMatch(h -> h.uuid().equals(smith.getUUID())), "一等に限定称号が届きません");
            check("town_event.amemaru.error.contest_done".equals(ContestService.vote(voter, ContestService.Category.WEAPON, smith.getUUID())),
                    "表彰のあとに投票できました");
            check(!ContestService.closeVoting(server), "表彰が2回できました");
        } finally {
            ContestService.reset(server);
            guild.clearHolders(weaponTitle);
            progression.setDay(originalDay);
        }
        helper.succeed();
    }

    /** 出し物：16日目から、一人ひとつ（30字まで）。運営が順に呼ぶ。隠せる・取り下げられる。 */
    @GameTest(template = EMPTY)
    public static void programRegistration(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        try {
            ProgramService.reset(server);
            FakePlayer p = fake(helper, "program_a");
            progression.setDay(15);
            check("town_event.amemaru.error.program_not_yet".equals(ProgramService.register(p, "歌を一曲")), "15日目に出し物を書けました");
            progression.setDay(16);
            check("town_event.amemaru.error.program_empty".equals(ProgramService.register(p, "   ")), "空の出し物を書けました");
            check("town_event.amemaru.error.program_long".equals(ProgramService.register(p, "あ".repeat(ProgramService.MAX_LENGTH + 1))),
                    "長すぎる出し物を書けました");
            check(ProgramService.register(p, "歌を一曲") == null, "出し物を書けません");
            check("town_event.amemaru.error.program_wait".equals(ProgramService.register(p, "踊り")), "すぐに書きなおせました");
            List<ProgramService.Program> list = ProgramService.ordered(server);
            check(list.size() == 1 && "歌を一曲".equals(list.get(0).text()), "出し物が残りません");
            ProgramService.Program next = ProgramService.next(server);
            check(next != null && next.presented() && ProgramService.next(server) == null, "次の出し物を出せません");
            check(ProgramService.setHidden(server, p.getGameProfile().getName(), true) && list.get(0).hidden(), "出し物を隠せません");
            check(ProgramService.withdraw(p) == null && "town_event.amemaru.error.program_none".equals(ProgramService.withdraw(p)),
                    "出し物を取り下げられません");
        } finally {
            ProgramService.reset(server);
            progression.setDay(originalDay);
        }
        helper.succeed();
    }

    /**
     * 一日の催し：その日より前・物語の印がまだのときはひらけない。帰還祭の印・お披露目（上位職だけ・一人一度）・大結晶前の答え（1〜4）。
     * 日が変わると、みなおひらき。
     */
    @GameTest(template = EMPTY)
    public static void dayEventsRules(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        StoryState state = StoryState.get(server);
        boolean hadQueen = state.has(TownEvents.QUEEN_DOWN);
        boolean hadTruth = state.has(TownEvents.SUMMON_TRUTH);
        FakePlayer p = fake(helper, "showcase_a");
        PlayerData pd = data(p);
        ResourceLocation originalJob = pd.getCombatJob();
        boolean wasPromoted = pd.isPromoted();
        try {
            TownEvents.reset(server);
            state.remove(TownEvents.QUEEN_DOWN);
            state.remove(TownEvents.SUMMON_TRUTH);
            // 記憶の帰還祭：10日目から、10階の女王のあと
            progression.setDay(9);
            state.add(TownEvents.QUEEN_DOWN);
            check(!TownEvents.startMemory(server, 0), "9日目に帰還祭をひらけました");
            progression.setDay(10);
            state.remove(TownEvents.QUEEN_DOWN);
            check(!TownEvents.startMemory(server, 0), "女王の前に帰還祭をひらけました");
            state.add(TownEvents.QUEEN_DOWN);
            check(TownEvents.startMemory(server, 0) && state.has(TownEvents.MEMORY_FLAG)
                    && EventCommands.running(server, TownEvents.MEMORY_FESTIVAL), "帰還祭をひらけません");
            TownEvents.memoryTalk(p);
            check(TownEvents.stopMemory(server) && !state.has(TownEvents.MEMORY_FLAG), "帰還祭をおひらきにできません");
            // 転職のお披露目：11日目から。上位職だけ、一人一度
            check(!TownEvents.startShowcase(server, 0), "10日目にお披露目をひらけました");
            progression.setDay(11);
            check(TownEvents.startShowcase(server, 0), "お披露目をひらけません");
            pd.setCombatJob(AmemaruMod.id("knight"));
            pd.setPromoted(false);
            check("town_event.amemaru.error.not_promoted".equals(TownEvents.showcase(p)), "上位職でないのにお披露目できました");
            pd.setPromoted(true);
            check(TownEvents.upperName(p) != null && TownEvents.showcase(p) == null, "上位職なのにお披露目できません");
            check("town_event.amemaru.error.showcased".equals(TownEvents.showcase(p))
                    && Boolean.TRUE.equals(TownEvents.flag(server, p, AmemaruMod.id("town_event/showcased"))), "お披露目が一人一度になりません");
            // エルネストの講義：13日目から
            check(!TownEvents.startLecture(server, 0), "11日目に講義をひらけました");
            progression.setDay(13);
            check(TownEvents.startLecture(server, 0) && EventCommands.running(server, TownEvents.LECTURE), "講義をひらけません");
            // 大結晶前の夜：15日目から、召喚の真相のあと
            progression.setDay(15);
            check(!TownEvents.startCrystal(server, 0), "召喚の真相の前に大結晶前の夜をひらけました");
            state.add(TownEvents.SUMMON_TRUTH);
            check(TownEvents.startCrystal(server, 0) && state.has(TownEvents.CRYSTAL_FLAG), "大結晶前の夜をひらけません");
            check(Boolean.FALSE.equals(TownEvents.flag(server, p, AmemaruMod.id("town_event/answered"))), "答える前から答えたことになっています");
            TownEvents.answer(p, 9);
            check(Boolean.FALSE.equals(TownEvents.flag(server, p, AmemaruMod.id("town_event/answered"))), "ない答えが数えられました");
            TownEvents.answer(p, 3);
            check(Boolean.TRUE.equals(TownEvents.flag(server, p, AmemaruMod.id("town_event/answered"))), "答えが数えられません");
            // 日が変わると、みなおひらき
            TownEvents.onDayChanged(server, 15, 16);
            check(!EventCommands.running(server, TownEvents.JOB_SHOWCASE) && !EventCommands.running(server, TownEvents.LECTURE)
                    && !EventCommands.running(server, TownEvents.CRYSTAL_NIGHT) && !state.has(TownEvents.CRYSTAL_FLAG)
                    && !state.has(TownEvents.SHOWCASE_FLAG), "日が変わっても、一日の催しがおひらきになりません");
        } finally {
            resetAll(server);
            if (hadQueen) {
                state.add(TownEvents.QUEEN_DOWN);
            } else {
                state.remove(TownEvents.QUEEN_DOWN);
            }
            if (hadTruth) {
                state.add(TownEvents.SUMMON_TRUTH);
            } else {
                state.remove(TownEvents.SUMMON_TRUTH);
            }
            pd.setCombatJob(originalJob);
            pd.setPromoted(wasPromoted);
            progression.setDay(originalDay);
        }
        helper.succeed();
    }

    // ================================================================ 道具

    /** 日が変わったときの処理を呼んだテストのあと：全員納品・品評会・出し物・一日の催しの記録を、みな初めに戻す。 */
    private static void resetAll(MinecraftServer server) {
        for (DeliveryDef def : DeliveryDefs.ordered()) {
            DeliveryService.reset(server, def);
        }
        ContestService.reset(server);
        ProgramService.reset(server);
        TownEvents.reset(server);
    }

    private static void expect(DeliveryDef def, int order, int start, int end, String overlay, String[] items, long[] goals) {
        check(def.order() == order && def.startDay() == start && def.endDay() == end && overlay.equals(def.overlay())
                && def.items().size() == items.length, "全員納品 " + def.id() + " の決まりが違います");
        for (int i = 0; i < items.length; i++) {
            check(def.items().get(i).item().equals(AmemaruMod.id(items[i])) && def.items().get(i).goal() == goals[i],
                    "全員納品 " + def.id() + " の品・数が違います：" + def.items().get(i));
        }
    }

    private static List<String> texts(StoryEventDef def) {
        List<String> out = new ArrayList<>();
        for (StoryEventDef.Step step : def.steps()) {
            if ("amemaru:subtitle".equals(step.type()) && step.json().has("text")) {
                out.add(step.json().get("text").getAsString());
            }
        }
        check(!out.isEmpty(), "場面に字幕がありません：" + def.id());
        return out;
    }

    private static List<String> texts(DialogueDef def) {
        List<String> out = new ArrayList<>();
        for (DialogueDef.Node node : def.nodes().values()) {
            out.add(node.text());
            for (DialogueDef.Choice choice : node.choices()) {
                out.add(choice.text());
            }
        }
        return out;
    }

    private static void noWords(List<String> texts, List<String> words, String where) {
        for (String text : texts) {
            for (String word : words) {
                check(!text.contains(word), where + "に、まだ出せない言葉「" + word + "」があります：" + text);
            }
        }
    }

    private static int count(FakePlayer player, Item item) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(item)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static Item item(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
        check(item != null && item != Items.AIR, "品がありません：" + name);
        return item;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amt_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-town-events:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
