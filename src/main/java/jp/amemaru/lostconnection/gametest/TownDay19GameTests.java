package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonElement;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.EventCommands;
import jp.amemaru.lostconnection.connection.ConnectionActions;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.fishing.FishDefs;
import jp.amemaru.lostconnection.fishing.FishingService;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.DialogueManager;
import jp.amemaru.lostconnection.story.PlayerStory;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.BattleRoster;
import jp.amemaru.lostconnection.town.DishItem;
import jp.amemaru.lostconnection.town.FestivalService;
import jp.amemaru.lostconnection.town.ProjectDef;
import jp.amemaru.lostconnection.town.ProjectDefs;
import jp.amemaru.lostconnection.town.ProjectService;
import jp.amemaru.lostconnection.town.RestaurantRules;
import jp.amemaru.lostconnection.town.RestaurantService;
import jp.amemaru.lostconnection.town.TownData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 12月7日：19日目の街のできごと（Phase 8 その18の2。{@code docs/phase8_town19.md}）。
 *
 * <ul>
 *   <li>{@link #festivalNight}：前夜祭「結びの夜」（19日目から・ひらく／おひらき・物語の印・決戦の料理は前夜祭の間だけ・料理を渡す・
 *       職人の夜なべ（修理の CP が2倍）・結び札の枚数・特別ルーレットと最後の釣り大会の見た目の品（一人ひとつ・いない人には預かる）・
 *       記念写真・共同事業の締め切り（届かなければ締め切り、届けば満開）・おひらきのあとのリリアの一言はその日のうちだけ）</li>
 *   <li>{@link #rosterAndGard}：四門の担当と決戦の役割（{@link BattleRoster}）と、19日目のガルドの会話（担当隊の編成 → 前夜祭の役割登録 →
 *       いつもの会話で変える）・会話の差しこみ</li>
 *   <li>{@link #festivalTexts}：前夜祭の会話と演説・料理のデータ。まだ出さない言葉（20日目の隊を率いる話・エンディングの言葉）がない</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownDay19GameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final ResourceLocation GARD = AmemaruMod.id("gard");
    private static final ResourceLocation LILIA = AmemaruMod.id("lilia");
    private static final ResourceLocation PETRA = AmemaruMod.id("petra");
    /**
     * 19日目のガルドの会話の流れ（担当隊の編成・役割登録・いつもの会話）。ほかの物語の会話（襲撃のあと・遺品 など）は、サーバーの物語の印
     * しだいで先に出るので、この流れの確かめでは数えない。
     */
    private static final List<String> GARD_FLOW = List.of("gard/gate_team", "gard/battle_role", "gard/battle_roster", "gard/later");

    private TownDay19GameTests() {
    }

    @GameTest(template = EMPTY, batch = "town19_festival", timeoutTicks = 200)
    public static void festivalNight(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        ProjectDef crystal = ProjectDefs.get(FestivalService.CRYSTAL_PROJECT);
        StoryState story = StoryState.get(server);
        boolean hadCrystalFlag = crystal != null && story.has(crystal.flag());
        FakePlayer a = fake(helper, "fest_a");
        FakePlayer b = fake(helper, "fest_b");
        PlayerData da = setup(a);
        PlayerData db = setup(b);
        try {
            check(crystal != null, "共同事業「大結晶の強化」がありません");
            FestivalService.reset(server);
            ProjectService.reset(server, crystal);
            ProjectService.setForTest(19, 1);
            for (FakePlayer p : List.of(a, b)) {
                RestaurantService.clearForTest(p);
                p.getInventory().clearContent();
            }
            da.getConnection().load(new CompoundTag());
            Wallet.take(a, da, Wallet.balance(da), "gametest");
            Wallet.give(a, da, 1000, "gametest");

            // ---- 前夜祭の前：決戦の料理は作れない。修理の CP はいつもどおり
            RestaurantRules.Dish skewer = RestaurantRules.current().dish(AmemaruMod.id("dish_festival_skewer"));
            check(skewer != null && skewer.festival() && skewer.minutes() == 45, "決戦の料理（前夜の焼き串）がないか、45分ではありません");
            Item trout = FishingService.itemOf(FishDefs.get(AmemaruMod.id("crystal_trout")));
            a.getInventory().add(new ItemStack(trout, 4));
            a.getInventory().add(new ItemStack(Items.CARROT, 2));
            check("restaurant.amemaru.error.festival".equals(RestaurantService.cook(a, skewer)), "前夜祭の前に、決戦の料理が作れました");
            UUID before = UUID.nameUUIDFromBytes("amemaru-gametest:fest_before".getBytes(StandardCharsets.UTF_8));
            int normal = ConnectionService.award(a, ConnectionActions.REPAIR_FOR_OTHER, before, 1);
            check(normal > 0, "修理の CP が入りません（" + normal + "）");
            check(ConnectionService.thanksDailyLimit(server) == ConnectionService.thanksDailyLimit(), "前夜祭の前に、結び札の枚数が変わっています");

            // ---- ひらく：19日目から（18日目はひらけない）。二重にはひらけない
            progression.setDay(18);
            check(!FestivalService.start(server, 0, false), "18日目に前夜祭がひらきました");
            progression.setDay(FestivalService.DAY);
            check(EventCommands.start(server, FestivalService.EVENT_ID, 0) && FestivalService.running(server) && story.has(FestivalService.FLAG)
                    && !story.has(FestivalService.DONE), "19日目に event start festival で前夜祭がひらかないか、物語の印が立ちません");
            check(!EventCommands.start(server, FestivalService.EVENT_ID, 0), "前夜祭が二重にひらきました");
            check(!FestivalService.farewell(server), "前夜祭の最中に、おひらきのあとのリリアの一言が出ます");

            // ---- 屋台通り：決戦の料理（★2の魚2・人参1・50ノット）。料理には決戦の料理の印
            check(RestaurantService.cook(a, skewer) == null, "前夜祭の間に、決戦の料理が作れません");
            ItemStack dish = ItemStack.EMPTY;
            for (ItemStack s : a.getInventory().items) {
                if (s.getItem() instanceof DishItem) {
                    dish = s;
                }
            }
            CompoundTag dishTag = dish.getTagElement(DishItem.TAG);
            check(!dish.isEmpty() && dishTag != null && dishTag.getBoolean("festival") && dishTag.getInt("minutes") == 45
                    && Wallet.balance(da) == 1000 - skewer.fee(), "決戦の料理が渡らないか、印・効く分・代金がちがいます");
            int cheerCook = FestivalService.Ledger.get(server).cheer(a.getUUID());
            check(cheerCook >= 1, "決戦の料理を作っても、盛り上げが増えません");
            // 料理を渡す（手に持った1つ）。同じ相手に数えるのは3回まで
            ItemStack hand = dish.copy();
            hand.setCount(5);
            a.getInventory().clearContent();
            a.setItemInHand(InteractionHand.MAIN_HAND, hand);
            for (int i = 0; i < 4; i++) {
                check(FestivalService.handDish(a, b), (i + 1) + "回目の料理を渡せません");
            }
            int got = 0;
            for (ItemStack s : b.getInventory().items) {
                if (s.getItem() instanceof DishItem) {
                    got += s.getCount();
                }
            }
            check(got == 4 && a.getMainHandItem().getCount() == 1, "料理が1つずつ渡りません（相手 " + got + "・手 " + a.getMainHandItem().getCount() + "）");
            int cheerHand = FestivalService.Ledger.get(server).cheer(a.getUUID()) - cheerCook;
            check(cheerHand == 3 * 3, "料理を渡した盛り上げが、同じ相手で3回までになっていません（" + cheerHand + "）");

            // ---- 職人の夜なべ：修理・強化・厳選の依頼は CP が2倍（ほかはそのまま）。結び札は10枚まで
            check(FestivalService.cpMultiplier(server, ConnectionActions.REPAIR_FOR_OTHER) == 2.0
                    && FestivalService.cpMultiplier(server, ConnectionActions.REFINE_COMMISSION) == 2.0
                    && FestivalService.cpMultiplier(server, ConnectionActions.CRAFT_FOR_OTHER) == 1.0
                    && FestivalService.cpMultiplier(server, ConnectionActions.FISH_DEX) == 1.0, "夜なべの CP の倍率がちがいます");
            UUID during = UUID.nameUUIDFromBytes("amemaru-gametest:fest_during".getBytes(StandardCharsets.UTF_8));
            int doubled = ConnectionService.award(a, ConnectionActions.REPAIR_FOR_OTHER, during, 1);
            check(doubled == normal * 2, "前夜祭の間の修理の CP が2倍になりません（" + normal + " → " + doubled + "）");
            check(ConnectionService.thanksDailyLimit(server) == FestivalService.THANKS_LIMIT, "前夜祭の間の結び札が" + FestivalService.THANKS_LIMIT
                    + "枚になりません");

            // ---- 特別ルーレット：当たりで鉢巻、一点で羽織（一人ひとつずつ）。最後の釣り大会：上位3人に釣り羽織（いない人は預かる）
            a.getInventory().clearContent();
            FestivalService.onRoulette(a, true, true);
            FestivalService.onRoulette(a, true, true);
            check(countLook(a, "band") == 1 && countLook(a, "haori") == 1, "特別ルーレットの見た目の品が、一人ひとつずつになりません");
            ItemStack band = findLook(a, "band");
            check(band.getItem() == Items.LEATHER_HELMET && band.hasTag() && band.getTag().getBoolean("AmemaruLook")
                    && band.getTag().getList("AttributeModifiers", Tag.TAG_COMPOUND).isEmpty(), "鉢巻が見た目の品（守りなし）になっていません");
            FestivalService.onTournamentFinished(server, List.of(b.getUUID(), a.getUUID()), List.of(b.getUUID(), a.getUUID()));
            FestivalService.Ledger ledger = FestivalService.Ledger.get(server);
            check(ledger.hasLook(a.getUUID(), FestivalService.Look.FISHING_HAORI) && ledger.hasLook(b.getUUID(), FestivalService.Look.FISHING_HAORI),
                    "最後の釣り大会の上位に、釣り羽織が預けられていません");
            check(FestivalService.deliverPending(b) == 1 && countLook(b, "fishing_haori") == 1 && FestivalService.deliverPending(b) == 0,
                    "預かっていた釣り羽織が、入ったときに1つだけ渡りません");

            // ---- 記念撮影：合図は前夜祭の間だけ・ひとつずつ。写真の裏に名前（多ければ「ほか○人」）
            check(FestivalService.photo(server, 3) && !FestivalService.photo(server, 3), "記念撮影の合図が出ないか、二重に出ます");
            List<String> names = new ArrayList<>();
            for (int i = 0; i < 25; i++) {
                names.add("p" + i);
            }
            ItemStack photo = FestivalService.photoItem(19, 1, names);
            CompoundTag display = photo.getTagElement("display");
            CompoundTag mark = photo.getTagElement("AmemaruFestivalPhoto");
            check(photo.getItem() == Items.PAPER && display != null && display.getList("Lore", Tag.TAG_STRING).size() == 1 + 5 + 1
                    && mark != null && mark.getInt("count") == 25 && mark.getInt("day") == 19, "記念写真の裏の名前と「ほか○人」がちがいます");
            FestivalService.shoot(server);
            check(FestivalService.photo(server, 3), "撮ったあとに、次の合図が出せません");
            FestivalService.shoot(server);

            // ---- 共同事業の締め切り：届かなければ締め切り（満開にならない）。届けば、その場で完成して満開
            check(!FestivalService.deadline(server) && "closed".equals(ProjectService.status(server, crystal)) && !story.has(FestivalService.BLOOM),
                    "目標に届かないのに満開になったか、締め切りになりません：" + ProjectService.status(server, crystal));
            ProjectService.adminDonate(server, crystal, before, "admin", ProjectService.goal(server, crystal));
            check(!TownData.get(server).project(crystal.id()).completed(), "締め切ったあとの寄付で、共同事業が完成しました");
            ProjectService.reset(server, crystal);
            ProjectService.adminDonate(server, crystal, before, "admin", ProjectService.goal(server, crystal));
            check("waiting".equals(ProjectService.status(server, crystal)), "寄付が届いた共同事業が、輝き段階を待っていません");
            check(FestivalService.deadline(server) && TownData.get(server).project(crystal.id()).built() && story.has(crystal.flag())
                    && story.has(FestivalService.BLOOM), "目標に届いた共同事業が、締め切りで完成・満開になりません");

            // ---- おひらき：物語の印が入れかわる。リリアの一言は、その日のうちだけ
            check(EventCommands.stop(server, FestivalService.EVENT_ID) && !FestivalService.running(server) && !story.has(FestivalService.FLAG)
                    && story.has(FestivalService.DONE), "おひらきにできないか、物語の印が入れかわりません");
            check(FestivalService.farewell(server), "おひらきのあとに、リリアの一言が出ません");
            check(FestivalService.cpMultiplier(server, ConnectionActions.REPAIR_FOR_OTHER) == 1.0
                    && ConnectionService.thanksDailyLimit(server) == ConnectionService.thanksDailyLimit(), "おひらきのあとも、今夜だけの決まりが残っています");
            progression.setDay(20);
            check(!FestivalService.farewell(server), "20日目にも、リリアの一言が出ます");
        } finally {
            FestivalService.reset(server);
            if (crystal != null) {
                ProjectService.reset(server, crystal);
                if (hadCrystalFlag) {
                    story.add(crystal.flag());
                }
            }
            ProjectService.setForTest(null, null);
            progression.setDay(originalDay);
            for (FakePlayer p : List.of(a, b)) {
                RestaurantService.clearForTest(p);
                p.getInventory().clearContent();
            }
            da.getConnection().load(new CompoundTag());
            db.getConnection().load(new CompoundTag());
            Wallet.take(a, da, Wallet.balance(da), "gametest");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town19_roster")
    public static void rosterAndGard(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        BattleRoster roster = BattleRoster.get(server);
        FakePlayer player = fake(helper, "roster_a");
        FakePlayer other = fake(helper, "roster_b");
        PlayerData data = setup(player);
        int oldOpening = data.getStory().opening();
        ResourceLocation oldJob = data.getCombatJob();
        List<ResourceLocation> seen = List.of(AmemaruMod.id("story/gard_gate_team_seen"), AmemaruMod.id("story/gard_battle_role_seen"),
                FestivalService.FLAG);
        // ふつうに19日目まで来た人（16日目にギルドの鍵を受け取り、天門が開いたあとの話も聞いた。5日目の昇格式も済んだ）
        List<ResourceLocation> progress = List.of(AmemaruMod.id("story/guild_key_given"), AmemaruMod.id("ch4/heaven_gate"),
                AmemaruMod.id("story/gard_heaven_seen"), AmemaruMod.id("story/promotion_ceremony_done"));
        try {
            roster.clear();
            // ---- 役割：決める・変える・取り消す。人数と名前
            FestivalService.setRole(player, BattleRoster.Role.MAIN);
            FestivalService.setRole(other, BattleRoster.Role.SUPPORT);
            check(roster.role(player.getUUID()) == BattleRoster.Role.MAIN && roster.roleCounts().get(BattleRoster.Role.MAIN) == 1
                    && roster.members(BattleRoster.Role.SUPPORT).equals(List.of(other.getGameProfile().getName())), "決戦の役割が記録されません");
            FestivalService.setRole(player, BattleRoster.Role.DEFENSE);
            check(roster.role(player.getUUID()) == BattleRoster.Role.DEFENSE && roster.roleCounts().get(BattleRoster.Role.MAIN) == 0
                    && roster.roleCounts().get(BattleRoster.Role.DEFENSE) == 1, "決戦の役割を入れ替えられません");
            FestivalService.setRole(player, null);
            check(roster.role(player.getUUID()) == null, "決戦の役割を取り消せません");
            // ---- 四門の担当：選ぶ・任せる（いちばん少ない門）・振り分け
            FestivalService.setGate(player, "silence");
            check("silence".equals(roster.gate(player.getUUID())) && roster.gateCounts().get("silence") == 1, "四門の担当が記録されません");
            FestivalService.setGate(other, "auto");
            check("sever".equals(roster.gate(other.getUUID())), "任せたのに、いちばん人の少ない門（同じなら断絶の門）になりません："
                    + roster.gate(other.getUUID()));
            check("oblivion".equals(roster.smallestGate()), "いちばん人の少ない門がちがいます：" + roster.smallestGate());
            // 担当を外すと、断絶の門は0人に戻る（静寂の門だけ1人）。振り分けは、いちばん少ない門のうち、断絶・忘却・静寂・零化の順の先
            roster.setGate(other.getUUID(), "x", "");
            check(roster.balance(List.of(player, other)) == 1 && "sever".equals(roster.gate(other.getUUID()))
                    && "silence".equals(roster.gate(player.getUUID())), "まだ決めていない人だけが、少ない門へ振り分けられません："
                    + roster.gate(other.getUUID()) + "・" + roster.gate(player.getUUID()));
            // ---- 会話の差しこみ
            FestivalService.setRole(player, BattleRoster.Role.SUPPORT);
            String filled = DialogueManager.fill(player, "{battle_role}・{battle_gate}");
            check(!filled.contains("{") && filled.contains("・") && filled.length() > 3, "会話の {battle_role}・{battle_gate} が差しこまれません：" + filled);

            // ---- 19日目のガルド：担当隊の編成（一度だけ）→ 前夜祭の役割登録（一度だけ）→ いつもの会話
            data.getStory().setOpening(PlayerStory.OPENING_DONE);
            data.setCombatJob(AmemaruMod.id("knight"));
            seen.forEach(data.getStory()::remove);
            progress.forEach(data.getStory()::add);
            progression.setDay(18);
            DialogueDef day18 = pick(player, GARD, GARD_FLOW);
            check(day18 == null || !day18.id().getPath().startsWith("gard/gate_team") && !day18.id().getPath().startsWith("gard/battle"),
                    "18日目に、19日目のガルドの会話が出ます：" + (day18 == null ? null : day18.id()));
            progression.setDay(19);
            DialogueDef team = pick(player, GARD, GARD_FLOW);
            check(team != null && team.id().equals(AmemaruMod.id("gard/gate_team")), "19日目に、四門の担当隊の編成の会話になりません："
                    + (team == null ? null : team.id()));
            data.getStory().add(AmemaruMod.id("story/gard_gate_team_seen"));
            DialogueDef menu = pick(player, GARD, GARD_FLOW);
            check(menu != null && menu.id().equals(AmemaruMod.id("gard/battle_roster")), "担当隊の編成のあとに、ガルドのいつもの会話にならない："
                    + (menu == null ? null : menu.id()));
            data.getStory().add(FestivalService.FLAG);
            DialogueDef role = pick(player, GARD, GARD_FLOW);
            check(role != null && role.id().equals(AmemaruMod.id("gard/battle_role")), "前夜祭の間に、役割登録の会話になりません："
                    + (role == null ? null : role.id()));
            data.getStory().add(AmemaruMod.id("story/gard_battle_role_seen"));
            DialogueDef after = pick(player, GARD, GARD_FLOW);
            check(after != null && after.id().equals(AmemaruMod.id("gard/battle_roster")), "役割登録のあとに、いつもの会話になりません");
            // リリアは前夜祭を仕切る・ペトラは決戦の料理
            DialogueDef lilia = pick(player, LILIA, List.of("lilia/festival", "lilia/welcome"));
            check(lilia != null && lilia.id().equals(AmemaruMod.id("lilia/festival")), "前夜祭の間に、リリアの前夜祭の会話になりません："
                    + (lilia == null ? null : lilia.id()));
            DialogueDef petra = DialogueDefs.get(AmemaruMod.id("petra/festival"));
            check(petra != null && petra.npc().equals(PETRA), "ペトラの前夜祭の会話がありません");
        } finally {
            roster.clear();
            progression.setDay(originalDay);
            data.getStory().setOpening(oldOpening);
            data.setCombatJob(oldJob);
            seen.forEach(data.getStory()::remove);
            progress.forEach(data.getStory()::remove);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void festivalTexts(GameTestHelper helper) {
        StringBuilder all = new StringBuilder();
        for (String id : List.of("gard/gate_team", "gard/battle_role", "gard/battle_roster", "lilia/festival", "petra/festival")) {
            DialogueDef def = DialogueDefs.get(AmemaruMod.id(id));
            check(def != null, "会話 " + id + " がありません");
            for (DialogueDef.Node node : def.nodes().values()) {
                all.append(node.text()).append('\n');
                for (DialogueDef.Choice choice : node.choices()) {
                    all.append(choice.text()).append('\n');
                }
            }
        }
        StoryEventDef speech = StoryEventManager.get(FestivalService.SPEECH);
        check(speech != null && "admin".equals(speech.triggerType()), "ガルドの演説の場面がありません："
                + (speech == null ? null : speech.triggerType()));
        for (StoryEventDef.Step step : speech.steps()) {
            JsonElement text = step.json().get("text");
            if (text != null) {
                all.append(text.getAsString()).append('\n');
            }
        }
        check(all.indexOf("本隊") >= 0 && all.indexOf("防衛隊") >= 0 && all.indexOf("支援隊") >= 0, "三つの役割の説明がありません");
        // 20日目の隊を率いる話・エンディングの言葉・セレナの20日目の言葉・ドランの20日目の話は、まだ出さない
        for (String word : List.of("率いる", "リリア？ おかえり", "金槌に三つ目", "消せません", "修理を指揮", "呼んだのは、わたし")) {
            check(all.indexOf(word) < 0, "19日目の前夜祭に、まだ出さない言葉「" + word + "」があります");
        }
        // 決戦の料理：4つ・前夜祭だけ・45分。いつもの料理より強い
        List<RestaurantRules.Dish> festival = RestaurantRules.current().dishes().stream().filter(RestaurantRules.Dish::festival).toList();
        check(festival.size() == 4 && festival.stream().allMatch(d -> d.minutes() == 45 && !RestaurantService.dishStack(d, 45).isEmpty()),
                "決戦の料理が4つ・45分になっていません");
        RestaurantRules.Dish grilled = RestaurantRules.current().dish(AmemaruMod.id("dish_grilled_fish"));
        RestaurantRules.Dish skewer = RestaurantRules.current().dish(AmemaruMod.id("dish_festival_skewer"));
        check(grilled != null && skewer != null && skewer.amount() > grilled.amount() && skewer.stat() == grilled.stat(),
                "決戦の焼き串が、いつもの塩焼きより強くありません");
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    /** その会話のうち、条件に合い、優先度がいちばん高いもの（{@code DialogueDefs.choose} と同じ決め方を、数えたい会話だけで）。 */
    @Nullable
    private static DialogueDef pick(ServerPlayer player, ResourceLocation npc, List<String> ids) {
        DialogueDef best = null;
        for (String id : ids) {
            DialogueDef def = DialogueDefs.get(AmemaruMod.id(id));
            if (def != null && def.npc().equals(npc) && def.conditions().test(player, npc) && (best == null || def.priority() >= best.priority())) {
                best = def;
            }
        }
        return best;
    }

    private static int countLook(ServerPlayer player, String id) {
        int n = 0;
        for (ItemStack s : player.getInventory().items) {
            if (s.hasTag() && id.equals(s.getTag().getString("AmemaruFestivalLook"))) {
                n += s.getCount();
            }
        }
        for (ItemStack s : player.getInventory().armor) {
            if (s.hasTag() && id.equals(s.getTag().getString("AmemaruFestivalLook"))) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static ItemStack findLook(ServerPlayer player, String id) {
        for (ItemStack s : player.getInventory().items) {
            if (s.hasTag() && id.equals(s.getTag().getString("AmemaruFestivalLook"))) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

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
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("amemaru-gametest-town19:" + name).getBytes(StandardCharsets.UTF_8)),
                full.substring(0, Math.min(16, full.length())));
        FakePlayer player = FakePlayerFactory.get(level, profile);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
