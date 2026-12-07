package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.equipment.UniqueSkills;
import jp.amemaru.lostconnection.guild.QuestDef;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.QuestService;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.PlayerStory;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.FestivalService;
import jp.amemaru.lostconnection.town.KnightOathService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 12月7日：19日目の決戦前夜のガルド（Phase 8 その18の2の3つ目。{@code docs/phase8_town19.md}）。ガルドの依頼「団員の名前」（結晶騎士団の
 * 遺品11個の回収）と、23章のユニーク「誓いの残り火（片手剣と盾）」。
 *
 * <ul>
 *   <li>{@link #oathDefinitions}：剣と盾（ナイト・Lv80・取引できないユニーク・残り火の誓い 30% と 2%・GeckoLib の剣）・クエスト（11人の遺品を
 *       ガルドに）・遺品の品・会話（確定の言葉・まだ出さない言葉がない）</li>
 *   <li>{@link #relicsAndOath}：遺品は依頼を受けた人にだけ・階ごとに持っていない物だけ・ボスからは必ず。11人分そろえてガルドに報告すると、
 *       最初の人が台帳に。19日目、その人にだけ剣と盾を託す会話。託すのは一度だけ</li>
 *   <li>{@link #emberOathHeals}：持っている人のHPが30%を切ると、8ブロック以内の味方のHPが1秒ごとに最大HPの2%戻る（外の人・倒れた人は除く）</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownDay19OathGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final ResourceLocation GARD = AmemaruMod.id("gard");
    private static final double EPSILON = 1.0E-6;
    private static final List<String> NG = List.of("率いる", "指揮", "防衛隊", "リリア？ おかえり", "ただいま", "呼び声に、応えて", "金槌に三つ目",
            "消せません", "NULLの心", "切り離された", "NULLの一部");
    /** 19日目のガルドの会話のうち、この組の流れ（ほかの物語の会話は、サーバーの物語の印しだいなので数えない）。 */
    private static final List<String> FLOW = List.of("gard/relics_request", "gard/relics_done_first", "gard/relics_done", "gard/eve",
            "gard/eve_oath", "gard/later");

    private TownDay19OathGameTests() {
    }

    @GameTest(template = EMPTY, batch = "town19_oath")
    public static void oathDefinitions(GameTestHelper helper) {
        Item sword = ForgeRegistries.ITEMS.getValue(KnightOathService.SWORD);
        Item shield = ForgeRegistries.ITEMS.getValue(KnightOathService.SHIELD);
        check(sword instanceof jp.amemaru.lostconnection.item.GeoWeaponItem, "誓いの残り火（片手剣）が、GeckoLib で描く武器になっていません");
        for (Item item : List.of(sword, shield)) {
            EquipmentDef def = EquipmentDefs.server().get(new ItemStack(item));
            check(def != null && def.rarity() == Rarity.UNIQUE && def.requiredLevel() == 80 && def.fixed() && def.rare()
                    && def.binding() == EquipmentDef.Binding.BOUND && def.jobs().equals(List.of(AmemaruMod.id("knight"))),
                    ForgeRegistries.ITEMS.getKey(item) + " が、ナイトの Lv80 の、取引できないユニークではありません");
            SpecialEffect ember = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.EMBER_OATH).findFirst().orElse(null);
            check(ember != null && Math.abs(ember.threshold() - 30.0) < EPSILON && Math.abs(ember.percent() - 2.0) < EPSILON,
                    ForgeRegistries.ITEMS.getKey(item) + " の固有スキルが「残り火の誓い（30%・2%）」ではありません");
            String text = ember.describe().getString();
            check(text.contains("残り火の誓い：自分のHPが30%を切ると"), "残り火の誓いの説明文がありません：" + text);
        }
        EquipmentDef swordDef = EquipmentDefs.server().get(new ItemStack(sword));
        check(swordDef.description().contains("15年間、鞘から抜かれなかった") && swordDef.description().contains("深紅のマントの切れ端"),
                "剣の説明に、0-A 23章の見た目と背景がありません");
        check(UniqueSkills.forItem(KnightOathService.SWORD) == null, "誓いの残り火に、使う固有スキルがあります（残り火の誓いは、ひとりでに働く）");
        net.minecraft.tags.TagKey<Item> knight = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                AmemaruMod.id("weapons/knight"));
        check(sword.builtInRegistryHolder().is(knight), "誓いの残り火（片手剣）が、ナイトの武器のタグに入っていません");
        // クエスト：11人の遺品を、ガルドに（渡す）
        QuestDef quest = QuestDefs.get(KnightOathService.QUEST);
        check(quest != null && quest.kind() == QuestDef.Kind.STORY && GARD.equals(quest.giver()) && GARD.equals(quest.reportTo())
                && quest.objectives().size() == 11 && quest.rewards().flags().contains(KnightOathService.DONE),
                "クエスト「団員の名前」が、ガルドの物語のクエスト（目標11）ではありません");
        Set<ResourceLocation> items = new HashSet<>();
        for (QuestDef.Objective o : quest.objectives()) {
            check("collect".equals(o.type()) && o.count() == 1 && o.consume(), "遺品の目標が「1つ渡す」ではありません：" + o);
            items.add(o.target());
        }
        check(KnightOathService.RELICS.size() == 11, "結晶騎士団の遺品が11人分ではありません");
        Set<Integer> floors = new HashSet<>();
        for (KnightOathService.Relic relic : KnightOathService.RELICS) {
            check(items.contains(relic.item()) && ForgeRegistries.ITEMS.containsKey(relic.item()), "遺品「" + relic.key() + "」の品か目標がありません");
            check(relic.floor() >= 1 && relic.floor() <= 5, "遺品「" + relic.key() + "」が、遠征の通った1〜5階にありません");
            floors.add(relic.floor());
        }
        check(floors.size() == 5, "1〜5階のどの階にも遺品がありません：" + floors);
        // 会話：確定の言葉・まだ出さない言葉
        check(hasLine("gard/eve_oath", "俺の仲間の名前を、もう一度呼ばせてくれ"), "剣と盾を託すガルドの会話に、確定の言葉がありません");
        check(hasLine("gard/eve_oath", "布をほどくと、深紅のマントの切れ端を巻いた古い騎士剣と、焦げたワタリガラスの紋章の盾が現れた。"),
                "剣と盾を託すガルドの会話に、確定の見た目がありません");
        DialogueDef oath = DialogueDefs.get(KnightOathService.EVE_OATH);
        check(oath != null && oath.nodes().values().stream().anyMatch(n -> n.actions().stream().anyMatch(a -> a.type().equals("amemaru:ember_oath"))),
                "剣と盾を託す会話に、amemaru:ember_oath がありません");
        DialogueDef request = DialogueDefs.get(AmemaruMod.id("gard/relics_request"));
        check(request != null && request.conditions().dayMin() == KnightOathService.REQUEST_DAY
                && request.endActions().stream().anyMatch(a -> a.type().equals("amemaru:knight_names")),
                "9日目からの、ガルドの依頼の会話がありません");
        for (String id : FLOW) {
            DialogueDef def = DialogueDefs.get(AmemaruMod.id(id));
            check(def != null, "会話 " + id + " がありません");
            for (DialogueDef.Node node : def.nodes().values()) {
                for (String word : NG) {
                    check(!node.text().contains(word), id + " に、まだ出さない言葉「" + word + "」があります");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town19_oath")
    public static void relicsAndOath(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        FakePlayer first = fake(helper, "oath_first");
        FakePlayer second = fake(helper, "oath_second");
        PlayerData firstData = setup(first);
        PlayerData secondData = setup(second);
        KnightOathService.Ledger ledger = KnightOathService.Ledger.get(server);
        List<ResourceLocation> personal = List.of(FestivalService.FLAG, AmemaruMod.id("story/gard_eve_seen"),
                AmemaruMod.id("story/gard_eve_oath_seen"), AmemaruMod.id("story/gard_relics_done_seen"), KnightOathService.CANDIDATE);
        try {
            KnightOathService.reset(server);
            for (FakePlayer p : List.of(first, second)) {
                p.getInventory().clearContent();
            }
            progression.setDay(12);
            // 依頼を受けていなければ、ボスからも遺品は出ない
            KnightOathService.onBossDefeated(List.of(first), 5);
            check(KnightOathService.found(first) == 0, "依頼を受けていないのに、遺品が出ました");
            // 依頼を受ける（9日目から、ガルドが頼む）
            check(pick(first, FLOW) != null && pick(first, FLOW).id().equals(AmemaruMod.id("gard/relics_request")),
                    "ガルドが、団員の遺品を頼みません：" + pick(first, FLOW));
            check(KnightOathService.startQuest(first) && firstData.getStory().has(KnightOathService.STARTED) && KnightOathService.active(firstData),
                    "ガルドの依頼「団員の名前」を受けられません");
            check(!KnightOathService.startQuest(first), "ガルドの依頼を、二度受けられます");
            DialogueDef after = pick(first, FLOW);
            check(after == null || !after.id().equals(AmemaruMod.id("gard/relics_request")), "依頼を受けたのに、また頼まれます");
            // 階ごとに、持っていない遺品だけ。ボスからは必ずひとつ
            KnightOathService.onBossDefeated(List.of(first), 5);
            check(KnightOathService.found(first) == 1, "5階のボスを倒しても、遺品が出ません");
            Set<String> got = new HashSet<>();
            for (int i = 0; i < 4; i++) {
                KnightOathService.Relic relic = KnightOathService.grant(first, 5, null, first.getRandom());
                check(relic != null && relic.floor() == 5 && got.add(relic.key()), "5階の遺品が、持っていない物から出ません：" + relic);
            }
            check(KnightOathService.grant(first, 5, null, first.getRandom()) == null && KnightOathService.missing(first, 5).isEmpty(),
                    "5階の遺品（5人分）をそろえたのに、まだ出ます");
            KnightOathService.onBossDefeated(List.of(first), 6);
            check(KnightOathService.found(first) == 5, "遺品のない6階のボスから、遺品が出ました");
            for (int floor = 1; floor <= 4; floor++) {
                while (KnightOathService.grant(first, floor, null, first.getRandom()) != null) {
                    // その階の遺品をそろえる
                }
            }
            check(KnightOathService.found(first) == 11, "11人分の遺品がそろいません：" + KnightOathService.found(first));
            ItemStack relicStack = find(first, KnightOathService.RELICS.get(0).item());
            check(GearData.isBound(relicStack), "遺品が、取引できない品になっていません");
            // ガルドに報告：最初の人が台帳に（遺品は渡す）
            check(QuestService.report(first, KnightOathService.QUEST, GARD) == 1, "11人分の遺品をそろえても、ガルドに報告できません");
            check(firstData.getStory().has(KnightOathService.DONE) && firstData.getStory().has(KnightOathService.FIRST_FLAG)
                    && first.getUUID().equals(ledger.first()) && ledger.firstDay() == 12 && KnightOathService.found(first) == 0,
                    "最初に依頼を終えた人が、台帳に書かれません（遺品も渡りません）");
            check(!ledger.given(), "19日目の前なのに、剣と盾を託しました");
            DialogueDef done = pick(first, FLOW);
            check(done != null && done.id().equals(AmemaruMod.id("gard/relics_done_first")), "最初に終えた人に、ガルドが「前の晩に取りに来い」と言いません："
                    + (done == null ? null : done.id()));
            // 二人目：終えても、最初の人のまま
            KnightOathService.startQuest(second);
            for (int floor = 1; floor <= 5; floor++) {
                while (KnightOathService.grant(second, floor, null, second.getRandom()) != null) {
                    // 二人目もそろえる
                }
            }
            check(QuestService.report(second, KnightOathService.QUEST, GARD) == 1 && first.getUUID().equals(ledger.first())
                    && !secondData.getStory().has(KnightOathService.FIRST_FLAG), "二人目が、最初の人になりました");
            DialogueDef secondDone = pick(second, FLOW);
            check(secondDone != null && secondDone.id().equals(AmemaruMod.id("gard/relics_done")), "二人目に、ガルドの「ありがとう」がありません");
            // 19日目の決戦前夜：最初の人にだけ、剣と盾を託す会話
            progression.setDay(19);
            for (PlayerData d : List.of(firstData, secondData)) {
                d.getStory().add(FestivalService.FLAG);
            }
            KnightOathService.refreshCandidate(first);
            KnightOathService.refreshCandidate(second);
            check(firstData.getStory().has(KnightOathService.CANDIDATE) && !secondData.getStory().has(KnightOathService.CANDIDATE),
                    "最初に終えた人だけに、剣と盾を託される印が付きません");
            DialogueDef firstEve = pick(first, FLOW);
            DialogueDef secondEve = pick(second, FLOW);
            check(firstEve != null && firstEve.id().equals(KnightOathService.EVE_OATH) && secondEve != null
                    && secondEve.id().equals(AmemaruMod.id("gard/eve")), "19日目のガルドの会話が、託される人とほかの人で分かれません："
                    + (firstEve == null ? null : firstEve.id()) + "・" + (secondEve == null ? null : secondEve.id()));
            check(!KnightOathService.oath(second), "最初の人でないのに、剣と盾を託されました");
            check(KnightOathService.oath(first) && ledger.given() && first.getUUID().equals(ledger.holder())
                    && StoryState.get(server).has(KnightOathService.GIVEN) && firstData.getStory().has(KnightOathService.HOLDER_FLAG)
                    && !firstData.getStory().has(KnightOathService.CANDIDATE), "最初の人に、剣と盾を託せません");
            for (ResourceLocation id : List.of(KnightOathService.SWORD, KnightOathService.SHIELD)) {
                ItemStack stack = find(first, id);
                CompoundTag own = stack.getTagElement(KnightOathService.TAG);
                check(!stack.isEmpty() && GearData.isBound(stack) && own != null && "amg_oath_first".equals(own.getString("holder"))
                        && own.getInt("day") == 19, id + " が、取引できない品（託された人の名前と日）になっていません");
            }
            check(!KnightOathService.oath(first) && !KnightOathService.give(second, secondData, true), "剣と盾が、二度託されます");
            // 台帳を消して、おひらきで届ける（いない人には預かる）
            KnightOathService.reset(server);
            ledger.recordFirst(UUID.nameUUIDFromBytes("amemaru-gametest:oath_absent".getBytes(StandardCharsets.UTF_8)), "absent", 19);
            KnightOathService.onFestivalEnd(server);
            check(!ledger.given() && ledger.pending() != null && ledger.pending().equals(ledger.first()),
                    "おひらきのときにいない人に、剣と盾を預かりません");
        } finally {
            KnightOathService.reset(server);
            progression.setDay(originalDay);
            for (FakePlayer p : List.of(first, second)) {
                p.getInventory().clearContent();
            }
            for (PlayerData d : List.of(firstData, secondData)) {
                personal.forEach(d.getStory()::remove);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "town19_oath")
    public static void emberOathHeals(GameTestHelper helper) {
        FakePlayer holder = fake(helper, "ember_holder");
        FakePlayer ally = fake(helper, "ember_ally");
        FakePlayer far = fake(helper, "ember_far");
        PlayerData holderData = setup(holder);
        PlayerData allyData = setup(ally);
        PlayerData farData = setup(far);
        ally.moveTo(holder.getX() + 2.0, holder.getY(), holder.getZ());
        far.moveTo(holder.getX() + 12.0, holder.getY(), holder.getZ());
        LevelService.setLevel(holder, holderData, 80);
        JobService.setJobForced(holder, holderData, SkillRegistry.get().job(AmemaruMod.id("knight")));
        List<ServerPlayer> pool = List.of(holder, ally, far);
        try {
            // 剣を持っていない：働かない
            holder.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(holder, holderData);
            holderData.setHp(holderData.getStats().maxHp() * 0.2);
            allyData.setHp(allyData.getStats().maxHp() * 0.5);
            check(GearEffects.tickEmberOath(holder, holderData, pool) == 0 && !GearEffects.emberActive(holder), "剣を持っていないのに、残り火の誓いが働きます");
            // 剣を持つ：HPが30%より上なら働かない
            holder.setItemSlot(EquipmentSlot.MAINHAND, KnightOathService.stacks(holder, 19).get(0));
            LevelService.recompute(holder, holderData);
            holderData.setHp(holderData.getStats().maxHp() * 0.5);
            check(GearEffects.tickEmberOath(holder, holderData, pool) == 0, "HPが30%より上なのに、残り火の誓いが働きます");
            // 30%を切ると、8ブロック以内の味方だけ、最大HPの2%ずつ
            holderData.setHp(holderData.getStats().maxHp() * 0.2);
            double before = allyData.getHp();
            double farBefore = farData.getHp();
            farData.setHp(farData.getStats().maxHp() * 0.5);
            farBefore = farData.getHp();
            int healed = GearEffects.tickEmberOath(holder, holderData, pool);
            check(healed == 1 && GearEffects.emberActive(holder), "HPが30%を切っても、まわりの味方が癒されません：" + healed);
            check(Math.abs(allyData.getHp() - before - allyData.getStats().maxHp() * 0.02) < 1.0E-3,
                    "味方の戻ったHPが、最大HPの2%ではありません：" + before + " → " + allyData.getHp());
            check(Math.abs(farData.getHp() - farBefore) < EPSILON, "8ブロックの外の味方まで癒されました");
            check(holderData.getHp() < holderData.getStats().maxHp() * 0.3, "残り火の誓いが、持っている本人を癒しました");
            // 盾だけでも働く（重ねても強くならない）
            holder.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            holder.setItemSlot(EquipmentSlot.OFFHAND, KnightOathService.stacks(holder, 19).get(1));
            LevelService.recompute(holder, holderData);
            holderData.setHp(holderData.getStats().maxHp() * 0.2);
            allyData.setHp(allyData.getStats().maxHp() * 0.5);
            before = allyData.getHp();
            check(GearEffects.tickEmberOath(holder, holderData, pool) == 1
                    && Math.abs(allyData.getHp() - before - allyData.getStats().maxHp() * 0.02) < 1.0E-3, "盾だけでは、残り火の誓いが働きません");
            holder.setItemSlot(EquipmentSlot.MAINHAND, KnightOathService.stacks(holder, 19).get(0));
            LevelService.recompute(holder, holderData);
            holderData.setHp(holderData.getStats().maxHp() * 0.2);
            allyData.setHp(allyData.getStats().maxHp() * 0.5);
            before = allyData.getHp();
            GearEffects.tickEmberOath(holder, holderData, pool);
            check(Math.abs(allyData.getHp() - before - allyData.getStats().maxHp() * 0.02) < 1.0E-3, "剣と盾を両方持つと、強くなりました");
            // HPが戻ると、やむ
            holderData.setHp(holderData.getStats().maxHp());
            check(GearEffects.tickEmberOath(holder, holderData, pool) == 0 && !GearEffects.emberActive(holder), "HPが戻っても、残り火の誓いがやみません");
        } finally {
            holder.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            holder.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            LevelService.recompute(holder, holderData);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    /** その会話のうち、条件に合い、優先度がいちばん高いもの（{@code DialogueDefs.choose} と同じ決め方を、数えたい会話だけで）。 */
    @Nullable
    private static DialogueDef pick(ServerPlayer player, List<String> ids) {
        DialogueDef best = null;
        for (String id : ids) {
            DialogueDef def = DialogueDefs.get(AmemaruMod.id(id));
            if (def != null && def.conditions().test(player, GARD) && (best == null || def.priority() >= best.priority())) {
                best = def;
            }
        }
        return best;
    }

    private static boolean hasLine(String dialogue, String line) {
        DialogueDef def = DialogueDefs.get(AmemaruMod.id(dialogue));
        return def != null && def.nodes().values().stream().anyMatch(n -> line.equals(n.text()));
    }

    private static ItemStack find(ServerPlayer player, ResourceLocation id) {
        for (ItemStack s : player.getInventory().items) {
            if (!s.isEmpty() && id.equals(ForgeRegistries.ITEMS.getKey(s.getItem()))) {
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
        data.getStory().setOpening(PlayerStory.OPENING_DONE);
        if (data.getCombatJob() == null) {
            data.setCombatJob(AmemaruMod.id("knight"));
        }
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amg_" + name;
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("amemaru-gametest-town19-oath:" + name).getBytes(StandardCharsets.UTF_8)),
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
