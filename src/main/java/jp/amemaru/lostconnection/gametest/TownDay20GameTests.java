package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.connection.ConnectionActions;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.npc.NpcEntity;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.DaySchedule;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.raid.RaidDef;
import jp.amemaru.lostconnection.raid.RaidDefs;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.DialogueManager;
import jp.amemaru.lostconnection.story.PlayerStory;
import jp.amemaru.lostconnection.story.StoryAction;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.BattleDayService;
import jp.amemaru.lostconnection.town.BattleRoster;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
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
 * 12月8日：20日目の街（Phase 8 その19の6。{@code docs/phase8_town20.md}）。
 *
 * <ul>
 *   <li>{@link #day20Dialogues}：決戦の朝の会話（11人）と、最終決戦の間の持ち場の会話（ガルド・リリア・ドラン・セレナ）と、エンディングの
 *       あとのユノ。口ぐせがそのまま入っている・まだ出さない言葉がない・出る時（20日目の決戦の前・一人一度／決戦が始まってから結びまで・
 *       何度でも／エンディングのあと・一人一度）・持ち場の会話の役割の入れ替えとドランの修理・20日目の一言</li>
 *   <li>{@link #battlePosts}：ガルドとリリアの持ち場（決戦の間は持ち場へ、終わるともとの所へ。持ち場がふさがっていれば、まわりの立てる所へ）・
 *       決戦の間の段階</li>
 *   <li>{@link #doranRepair}：ドランの修理（決戦の間だけ・ただ・ひとり10分に1回・傷んでいなければ待ちにしない）と、ほかの人の装備の修理の
 *       CP が2倍・倒れて教会へ戻ったときの知らせ</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownDay20GameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final ResourceLocation LILIA = AmemaruMod.id("lilia");
    private static final ResourceLocation GARD = AmemaruMod.id("gard");
    private static final ResourceLocation DORAN = AmemaruMod.id("doran");
    private static final ResourceLocation SERENA = AmemaruMod.id("serena");
    private static final ResourceLocation YUNO = AmemaruMod.id("yuno");
    /** 決戦の朝の会話のある人（ペトラは料理屋が開いてから）。 */
    private static final List<String> MORNING = List.of("lilia", "gard", "doran", "serena", "ernesto", "bard", "petra", "pokka", "gisele",
            "yuno", "noa_gate");
    /** 持ち場の会話のある人。 */
    private static final List<String> BATTLE = List.of("gard", "lilia", "doran", "serena");
    private static final ResourceLocation STARTED = AmemaruMod.id("ch4/finale_started");
    private static final ResourceLocation MUSUBI = AmemaruMod.id("ch4/finale_musubi");
    private static final ResourceLocation ENDING = AmemaruMod.id("ch4/ending_done");
    private static final ResourceLocation EPILOGUE = AmemaruMod.id("ch4/epilogue");
    private static final ResourceLocation RESTAURANT = AmemaruMod.id("project/restaurant");
    private static final ResourceLocation WORLD_WISH_SEEN = AmemaruMod.id("story/yuno_world_wish_seen");
    private static final ResourceLocation YUNO_EPILOGUE_SEEN = AmemaruMod.id("story/epilogue_yuno");
    /** まだ出さない言葉（エンディング・問いかけの段階・ノアの正体）。 */
    private static final List<String> NG = List.of("リリア？", "ただいま", "呼び声に、応えて", "金槌に三つ目", "三つ目の名前", "鐘を鳴ら", "またね",
            "まだ誰も知らない", "役目は終わりました", "消せません", "痛みを消せば", "理解できません", "守りたかった", "見届け", "NULLの心",
            "切り離された", "NULLの一部");

    private TownDay20GameTests() {
    }

    @GameTest(template = EMPTY, batch = "town20")
    public static void day20Dialogues(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        FakePlayer player = fake(helper, "day20_a");
        PlayerData data = setup(player);
        int oldOpening = data.getStory().opening();
        ResourceLocation oldJob = data.getCombatJob();
        BattleRoster roster = BattleRoster.get(server);
        BattleRoster.Role oldRole = roster.role(player.getUUID());
        List<ResourceLocation> flags = new ArrayList<>(List.of(STARTED, MUSUBI, ENDING, EPILOGUE, RESTAURANT, WORLD_WISH_SEEN,
                YUNO_EPILOGUE_SEEN));
        for (String npc : MORNING) {
            flags.add(seen(npc));
        }
        // サーバーの物語の印は、本人の印と同じに数える：決戦とエンディングの印は、この確かめの間だけ外す（終わったら戻す）
        StoryState state = StoryState.get(server);
        List<ResourceLocation> serverFlags = new ArrayList<>();
        for (ResourceLocation flag : List.of(STARTED, MUSUBI, ENDING, EPILOGUE)) {
            if (state.has(flag)) {
                serverFlags.add(flag);
                state.remove(flag);
            }
        }
        try {
            // ---- 定義：みなそろっている・まだ出さない言葉がない・口ぐせ（Phase 0-A 8章）がそのまま
            List<String> ids = new ArrayList<>();
            MORNING.forEach(npc -> ids.add(npc + "/day20"));
            BATTLE.forEach(npc -> ids.add(npc + "/battle"));
            ids.add("yuno/world_wish");
            for (String id : ids) {
                DialogueDef def = DialogueDefs.get(AmemaruMod.id(id));
                check(def != null, "会話 " + id + " がありません");
                for (DialogueDef.Node node : def.nodes().values()) {
                    for (String word : NG) {
                        check(!node.text().contains(word), id + " に、まだ出さない言葉「" + word + "」があります");
                        for (DialogueDef.Choice choice : node.choices()) {
                            check(!choice.text().contains(word), id + " の選ぶ言葉に、まだ出さない言葉「" + word + "」があります");
                        }
                    }
                }
            }
            check(hasLine("gard/day20", "生きて戻れ。それが命令だ") && hasLine("gard/battle", "前を頼む。……生きて戻れ。それが命令だ")
                    && hasLine("bard/day20", "……行くのか"), "ガルドとバルドの口ぐせが、そのまま入っていません");
            check(contains("lilia/day20", "おかえりなさい！") && contains("lilia/battle", "おかえりなさい！")
                    && contains("doran/day20", "鉄は嘘をつかねぇ") && contains("doran/battle", "鉄は嘘をつかねぇ")
                    && contains("serena/day20", "つながりは、灯りです") && contains("serena/battle", "つながりは、灯りです")
                    && contains("ernesto/day20", "実に、実に興味深い") && contains("pokka/day20", "魚は、待てる人のとこに来るんだなぁ")
                    && contains("gisele/day20", "さあ、運命の輪を回しましょう"), "20日目の会話に、口ぐせが入っていません");
            // 0-A 8章の20日目の役目（率いる・指揮）
            check(contains("lilia/day20", "支援隊を率います") && contains("gard/day20", "防衛隊は、俺が率いる")
                    && contains("doran/day20", "今日の修理は、オレが仕切る") && contains("serena/day20", "結界を支える祈りです"),
                    "20日目の役目が、会話に入っていません");
            DaySchedule.Day day20 = DaySchedule.day(20);
            check(day20 != null && day20.announce() != null && day20.announce().startsWith("20日目の朝。"), "20日目の一言がありません");

            // ---- 決戦の朝：20日目の決戦の前だけ・一人一度
            data.getStory().setOpening(PlayerStory.OPENING_DONE);
            data.setCombatJob(AmemaruMod.id("knight"));
            flags.forEach(data.getStory()::remove);
            data.getStory().add(RESTAURANT);
            progression.setDay(19);
            for (String npc : MORNING) {
                DialogueDef before = DialogueDefs.choose(player, AmemaruMod.id(npc));
                check(before == null || !before.id().getPath().equals(npc + "/day20"), npc + "：19日目に、決戦の朝の会話が出ます");
            }
            progression.setDay(20);
            for (String npc : MORNING) {
                DialogueDef morning = DialogueDefs.choose(player, AmemaruMod.id(npc));
                check(morning != null && morning.id().equals(AmemaruMod.id(npc + "/day20")),
                        npc + "：20日目の朝に、決戦の朝の会話になりません：" + (morning == null ? null : morning.id()));
                check(morning.endActions().stream().anyMatch(a -> a.type().equals("amemaru:set_flags")), npc + "：決戦の朝の会話が、一人一度になりません");
            }
            // 料理屋が開いていなければ、ペトラの朝の会話は出ない（料理屋の画面を開くので。サーバーで開いていれば見ない）
            if (!state.has(RESTAURANT)) {
                data.getStory().remove(RESTAURANT);
                DialogueDef petra = DialogueDefs.choose(player, AmemaruMod.id("petra"));
                check(petra == null || !petra.id().getPath().equals("petra/day20"), "料理屋が開く前に、ペトラの決戦の朝の会話が出ます");
                data.getStory().add(RESTAURANT);
            }
            // 一度見たら出ない
            for (String npc : MORNING) {
                data.getStory().add(seen(npc));
                DialogueDef again = DialogueDefs.choose(player, AmemaruMod.id(npc));
                check(again == null || !again.id().getPath().equals(npc + "/day20"), npc + "：決戦の朝の会話が、二度出ます");
            }
            for (String npc : MORNING) {
                data.getStory().remove(seen(npc));
            }

            // ---- 決戦の間：持ち場の会話（まだ見ていない朝の会話より先・何度でも）。結びのあとは出ない
            data.getStory().add(STARTED);
            for (String npc : BATTLE) {
                DialogueDef post = DialogueDefs.choose(player, AmemaruMod.id(npc));
                check(post != null && post.id().equals(AmemaruMod.id(npc + "/battle")),
                        npc + "：決戦の間に、持ち場の会話になりません：" + (post == null ? null : post.id()));
                check(post.endActions().isEmpty(), npc + "：持ち場の会話が、一度きりになっています");
            }
            for (String npc : MORNING) {
                DialogueDef morning = DialogueDefs.choose(player, AmemaruMod.id(npc));
                check(morning == null || !morning.id().getPath().equals(npc + "/day20"), npc + "：決戦が始まったのに、決戦の朝の会話が出ます");
            }
            // 職業のまだの人には、リリアの職業選びが先
            data.setCombatJob(null);
            DialogueDef job = DialogueDefs.choose(player, LILIA);
            check(job != null && job.id().equals(AmemaruMod.id("lilia/job")), "決戦の間、職業のまだの人に、リリアの職業選びが出ません："
                    + (job == null ? null : job.id()));
            data.setCombatJob(AmemaruMod.id("knight"));
            // 持ち場の会話の選ぶ言葉：役割の入れ替え（0-A 17章）とドランの修理
            check(roleChoice("gard/battle", "defense") && roleChoice("gard/battle", "main") && roleChoice("lilia/battle", "support")
                    && roleChoice("serena/battle", "support"), "持ち場の会話で、役割を入れ替えられません");
            check(actionChoice("doran/battle", "amemaru:battle_repair") && actionChoice("lilia/battle", "amemaru:open_guild"),
                    "ドランの修理か、リリアのギルドの窓口がありません");
            runRole(player, "gard/battle", "defense");
            check(roster.role(player.getUUID()) == BattleRoster.Role.DEFENSE, "ガルドの会話で、防衛隊に加われません");
            runRole(player, "lilia/battle", "support");
            check(roster.role(player.getUUID()) == BattleRoster.Role.SUPPORT, "リリアの会話で、支援隊に加われません");
            runRole(player, "gard/battle", "main");
            check(roster.role(player.getUUID()) == BattleRoster.Role.MAIN, "ガルドの会話で、本隊に戻れません");
            DialogueDef lilia = DialogueDefs.get(AmemaruMod.id("lilia/battle"));
            String filled = DialogueManager.fill(player, lilia.node(lilia.start()).text());
            check(!filled.contains("{") && filled.contains("（今："), "リリアの持ち場の会話に、今の役割が差しこまれません：" + filled);
            data.getStory().add(MUSUBI);
            for (String npc : BATTLE) {
                DialogueDef after = DialogueDefs.choose(player, AmemaruMod.id(npc));
                check(after == null || !after.id().getPath().equals(npc + "/battle"), npc + "：結びのあとも、持ち場の会話が出ます");
            }

            // ---- エンディングのあと：エピローグの台詞が先、そのあとユノの世界の祈願の話（一人一度）
            data.getStory().add(ENDING);
            DialogueDef wish = DialogueDefs.choose(player, YUNO);
            check(wish != null && wish.id().equals(AmemaruMod.id("yuno/world_wish")), "エンディングのあと、ユノが世界の祈願の話をしません："
                    + (wish == null ? null : wish.id()));
            data.getStory().add(EPILOGUE);
            DialogueDef epilogue = DialogueDefs.choose(player, YUNO);
            check(epilogue != null && epilogue.id().equals(AmemaruMod.id("yuno/epilogue")), "エピローグの台詞より先に、世界の祈願の話が出ます："
                    + (epilogue == null ? null : epilogue.id()));
            data.getStory().add(YUNO_EPILOGUE_SEEN);
            DialogueDef wish2 = DialogueDefs.choose(player, YUNO);
            check(wish2 != null && wish2.id().equals(AmemaruMod.id("yuno/world_wish")), "エピローグの台詞のあとに、世界の祈願の話になりません");
            data.getStory().add(WORLD_WISH_SEEN);
            DialogueDef usual = DialogueDefs.choose(player, YUNO);
            check(usual == null || !usual.id().getPath().equals("yuno/world_wish"), "世界の祈願の話が、二度出ます");
            for (String npc : MORNING) {
                DialogueDef late = DialogueDefs.choose(player, AmemaruMod.id(npc));
                check(late == null || !late.id().getPath().equals(npc + "/day20"), npc + "：エンディングのあとに、決戦の朝の会話が出ます");
            }
        } finally {
            progression.setDay(originalDay);
            data.getStory().setOpening(oldOpening);
            data.setCombatJob(oldJob);
            flags.forEach(data.getStory()::remove);
            serverFlags.forEach(state::add);
            roster.setRole(player.getUUID(), player.getGameProfile().getName(), oldRole);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town20")
    public static void battlePosts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        NpcDef gard = NpcDefs.get(GARD);
        NpcDef lilia = NpcDefs.get(LILIA);
        check(gard != null && gard.battlePost() != null && lilia != null && lilia.battlePost() != null, "ガルドとリリアに、決戦の持ち場がありません");
        for (String other : List.of("doran", "serena", "ernesto", "bard", "petra", "yuno")) {
            NpcDef def = NpcDefs.get(AmemaruMod.id(other));
            check(def != null && def.battlePost() == null, other + "：持ち場が決まっています（動くのはガルドとリリアだけ）");
        }
        // ガルドは大結晶の西（防衛隊）・リリアは補給結晶のそば（支援隊）
        Vec3 gardPost = gard.battlePost().pos();
        check(gardPost.x < -4.0 && Math.abs(gardPost.z) < 4.0 && gardPost.horizontalDistance() < 16.0, "ガルドの持ち場が、大結晶の西にありません");
        RaidDef defense = RaidDefs.finale();
        check(defense != null && defense.finale() != null, "大結晶の防衛の決まりがありません");
        BlockPos supply = defense.finale().supplyCrystal();
        check(lilia.battlePost().pos().distanceTo(new Vec3(supply.getX() + 0.5, supply.getY(), supply.getZ() + 0.5)) < 4.0,
                "リリアの持ち場が、補給結晶のそばにありません");
        // 決戦の間（四つの環から結びまで）
        for (FinaleService.Stage stage : FinaleService.Stage.values()) {
            boolean expected = stage == FinaleService.Stage.RINGS || stage == FinaleService.Stage.INVASION || stage == FinaleService.Stage.QUESTION
                    || stage == FinaleService.Stage.SEVERANCE || stage == FinaleService.Stage.MUSUBI;
            check(BattleDayService.postsActive(stage) == expected, "決戦の間の段階がちがいます：" + stage);
        }

        // 街の真ん中を、ガルドの持ち場がテストの場所の (1, 1, 1) に来るように決める
        BlockPos spot = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos origin = BlockPos.containing(spot.getX() + 0.5 - gardPost.x, spot.getY() - gardPost.y, spot.getZ() + 0.5 - gardPost.z);
        Vec3 post = new Vec3(origin.getX() + gardPost.x, origin.getY() + gardPost.y, origin.getZ() + gardPost.z);
        check(BlockPos.containing(post).equals(spot), "テストの持ち場の所がずれています");
        // 床（空の構造物なので、足もとの段を石に。持ち場がふさがったときの、まわりの立てる所にもなる）
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
        }
        // もとの所：街の真ん中を、ガルドの家がテストの場所に来るように（帰るほうは、そのまま家の位置へ）
        Vec3 home = gard.home().pos();
        BlockPos homeOrigin = BlockPos.containing(post.x - home.x, post.y - home.y, post.z - home.z);
        Vec3 back = new Vec3(homeOrigin.getX() + home.x, homeOrigin.getY() + home.y, homeOrigin.getZ() + home.z);
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(6.0);
        NpcEntity npc = ModEntities.NPC.get().create(level);
        check(npc != null, "NPCを作れません");
        Vec3 start = helper.absoluteVec(new Vec3(0.5, 1.0, 2.5));
        npc.setNpcId(GARD);
        npc.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        npc.setHome(start, 0.0F);
        level.addFreshEntity(npc);
        try {
            int moved = BattleDayService.updatePosts(level, origin, true, area);
            check(moved == 1 && npc.home() != null && npc.home().distanceTo(post) < 0.01 && npc.position().distanceTo(post) < 0.01
                    && Math.abs(npc.getYRot() - gard.battlePost().yaw()) < 0.01, "決戦の間に、ガルドが持ち場へ移りません：" + npc.position());
            check(BattleDayService.updatePosts(level, origin, true, area) == 0, "持ち場にいるのに、また動きます");
            // 持ち場がふさがっていれば、まわりの立てる所へ
            helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
            npc.setHome(start, 0.0F);
            int around = BattleDayService.updatePosts(level, origin, true, area);
            Vec3 aside = npc.home();
            check(around == 1 && aside != null && aside.distanceTo(post) > 0.5 && aside.distanceTo(post) < 4.5
                    && level.getBlockState(BlockPos.containing(aside)).getCollisionShape(level, BlockPos.containing(aside)).isEmpty(),
                    "持ち場がふさがっているとき、まわりの立てる所へ移りません：" + aside);
            helper.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
            // 終わると、もとの所へ
            int returned = BattleDayService.updatePosts(level, homeOrigin, false, area);
            check(returned == 1 && npc.home() != null && npc.home().distanceTo(back) < 0.01 && Math.abs(npc.getYRot() - gard.home().yaw()) < 0.01,
                    "決戦が終わっても、ガルドがもとの所へ戻りません：" + npc.home());
            check(BattleDayService.updatePosts(level, homeOrigin, false, area) == 0, "もとの所にいるのに、また動きます");
        } finally {
            npc.discard();
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town20")
    public static void doranRepair(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer player = fake(helper, "day20_r");
        PlayerData data = setup(player);
        EquipmentDef def = EquipmentDefs.server().get(AmemaruMod.id("ancient_stone_sword"));
        check(def != null && def.durability() > 0, "耐久のある剣の定義がありません");
        Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("ancient_stone_sword"));
        check(item != null, "剣のアイテムがありません");
        ItemStack old = player.getMainHandItem().copy();
        ItemStack sword = new ItemStack(item);
        GearData.setDurability(sword, def, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        BattleDayService.forgetRepair(player);
        long now = server.overworld().getGameTime();
        try {
            // 決戦の前は直さない
            check(BattleDayService.repairByDoran(player, false, now) == -1 && GearData.durability(player.getMainHandItem(), def) == 3,
                    "決戦の前に、ドランがただで直します");
            // 決戦の間：ただで、みな最大に
            long wallet = Wallet.balance(data);
            check(BattleDayService.repairByDoran(player, true, now) == 1 && GearData.durability(player.getMainHandItem(), def) == def.durability()
                    && Wallet.balance(data) == wallet, "決戦の間に、ドランが手に持った剣をただで直しません");
            // ひとり10分に1回
            GearData.setDurability(player.getMainHandItem(), def, 5);
            check(BattleDayService.repairByDoran(player, true, now + 20) == -2 && GearData.durability(player.getMainHandItem(), def) == 5,
                    "10分たたないうちに、また直せます");
            check(BattleDayService.repairByDoran(player, true, now + BattleDayService.REPAIR_COOLDOWN) == 1
                    && GearData.durability(player.getMainHandItem(), def) == def.durability(), "10分たっても、また直せません");
            // 傷んでいなければ、待ちにしない
            long later = now + BattleDayService.REPAIR_COOLDOWN * 2L;
            check(BattleDayService.repairByDoran(player, true, later) == 0, "傷んでいないのに、直したことになります");
            GearData.setDurability(player.getMainHandItem(), def, 0);
            check(BattleDayService.repairByDoran(player, true, later) == 1 && !GearData.isBroken(player.getMainHandItem(), def),
                    "壊れた剣を、ドランが直しません");

            // ほかの人の装備の修理の CP は、決戦の間だけ2倍（前夜祭の職人の夜なべと重ならない）
            check(BattleDayService.cpMultiplier(ConnectionActions.REPAIR_FOR_OTHER, true) == BattleDayService.REPAIR_CP
                    && BattleDayService.REPAIR_CP == 2.0 && BattleDayService.cpMultiplier(ConnectionActions.REPAIR_FOR_OTHER, false) == 1.0,
                    "決戦の間の、ほかの人の装備の修理の CP が2倍になりません");
            for (ResourceLocation action : List.of(ConnectionActions.CRAFT_FOR_OTHER, ConnectionActions.REFINE_COMMISSION)) {
                check(BattleDayService.cpMultiplier(action, true) == 1.0, "決戦の間に、修理でない行い（" + action + "）の CP まで2倍になります");
            }
            // 決戦の前は、倒れて教会へ戻っても、役割の知らせは出ない
            if (!BattleDayService.postsActive(server)) {
                check(!BattleDayService.onChurchReturn(player), "決戦の前に、役割の入れ替えの知らせが出ます");
            }
        } finally {
            BattleDayService.forgetRepair(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, old);
            LevelService.recompute(player, data);
        }
        helper.succeed();
    }

    // ================================================================ 道具

    private static ResourceLocation seen(String npc) {
        return AmemaruMod.id("story/" + npc + "_day20_seen");
    }

    private static boolean hasLine(String dialogue, String line) {
        DialogueDef def = DialogueDefs.get(AmemaruMod.id(dialogue));
        return def != null && def.nodes().values().stream().anyMatch(n -> line.equals(n.text()));
    }

    private static boolean contains(String dialogue, String part) {
        DialogueDef def = DialogueDefs.get(AmemaruMod.id(dialogue));
        return def != null && def.nodes().values().stream().anyMatch(n -> n.text().contains(part));
    }

    /** その会話に、役割を {@code role} にする選ぶ言葉があるか。 */
    private static boolean roleChoice(String dialogue, String role) {
        return roleAction(dialogue, role) != null;
    }

    private static StoryAction roleAction(String dialogue, String role) {
        DialogueDef def = DialogueDefs.get(AmemaruMod.id(dialogue));
        if (def == null) {
            return null;
        }
        for (DialogueDef.Node node : def.nodes().values()) {
            for (DialogueDef.Choice choice : node.choices()) {
                for (StoryAction action : choice.actions()) {
                    if (action.type().equals("amemaru:battle_roster") && action.params().has("role")
                            && role.equals(action.params().get("role").getAsString())) {
                        return action;
                    }
                }
            }
        }
        return null;
    }

    private static boolean actionChoice(String dialogue, String type) {
        DialogueDef def = DialogueDefs.get(AmemaruMod.id(dialogue));
        return def != null && def.nodes().values().stream().flatMap(n -> n.choices().stream())
                .anyMatch(c -> c.actions().stream().anyMatch(a -> a.type().equals(type)));
    }

    private static void runRole(FakePlayer player, String dialogue, String role) {
        StoryAction action = roleAction(dialogue, role);
        check(action != null, dialogue + " に、役割「" + role + "」の選ぶ言葉がありません");
        action.run(player, null);
    }

    private static PlayerData setup(FakePlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, 70);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amg_" + name;
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("amemaru-gametest-town20:" + name).getBytes(StandardCharsets.UTF_8)),
                full.substring(0, Math.min(16, full.length())));
        FakePlayer player = FakePlayerFactory.get(level, profile);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
}
