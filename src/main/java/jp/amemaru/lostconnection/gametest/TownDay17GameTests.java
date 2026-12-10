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
import jp.amemaru.lostconnection.job.HealService;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.PlayerStory;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.MessageBoardService;
import jp.amemaru.lostconnection.town.RecallBellService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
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

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 17日目の街のできごと（12月7日。Phase 8 その16の2）：セレナの告白（17日目から・一人一度）・クエスト「許しの鐘」・23章のユニーク
 * 「呼び戻しの鐘」（最初に終えた人にセレナが託す。サーバーにひとつ・取引できない・固有スキル「鐘の余韻」）・寄せ書き（17日目から・
 * 一人一言・20字まで・NGワードを伏せる・管理者が隠せる）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownDay17GameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;

    private TownDay17GameTests() {
    }

    /**
     * 定義：呼び戻しの鐘（ユニーク・Lv72・ヒーラー・取引できない・鐘の余韻 5秒 −10%・GeckoLib・使う固有スキルはない）、クエスト「許しの鐘」
     * （セレナに報告・記憶の露3と光の糸2を渡す・ドランとリリアと話す）、会話（17日目からの告白・鐘の支度・リリア・ドラン）、場面（告白で
     * クエストが始まり、物語フラグが立つ。エンディングと20日目の台詞・NULLの目的は使わない）。
     */
    @GameTest(template = EMPTY)
    public static void day17Definitions(GameTestHelper helper) {
        Item bell = ForgeRegistries.ITEMS.getValue(RecallBellService.ITEM);
        check(helper, bell instanceof jp.amemaru.lostconnection.item.GeoWeaponItem, "呼び戻しの鐘が、GeckoLib で描く武器になっていません");
        EquipmentDef def = EquipmentDefs.server().get(new ItemStack(bell));
        check(helper, def != null && def.rarity() == Rarity.UNIQUE && def.requiredLevel() == 72 && def.fixed() && def.rare()
                        && def.binding() == EquipmentDef.Binding.BOUND && def.jobs().equals(List.of(AmemaruMod.id("healer"))),
                "呼び戻しの鐘が、ヒーラーの Lv72 の、取引できないユニークではありません");
        SpecialEffect echo = def.effects().stream().filter(e -> e.type() == SpecialEffect.Type.BELL_ECHO).findFirst().orElse(null);
        check(helper, echo != null && Math.abs(echo.threshold() - 5.0) < EPSILON && Math.abs(echo.percent() - 10.0) < EPSILON,
                "呼び戻しの鐘の固有スキルが「鐘の余韻（5秒・−10%）」ではありません");
        String text = echo.describe().getString();
        check(helper, text.contains("鐘の余韻：回復した相手のまわりに、5秒間被ダメージが10%減る輪ができる"), "鐘の余韻の説明文がありません：" + text);
        check(helper, def.description().contains("記憶守の家に伝わる鐘。セレナが秘蹟ではなく「呼び戻し」に使うと決めた日のもの"),
                "呼び戻しの鐘の説明に、0-A 23章の背景がありません");
        check(helper, UniqueSkills.forItem(RecallBellService.ITEM) == null, "呼び戻しの鐘に、使う固有スキルがあります（鐘の余韻は、ひとりでに働く）");
        net.minecraft.tags.TagKey<Item> healer = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                AmemaruMod.id("weapons/healer"));
        check(helper, bell.builtInRegistryHolder().is(healer), "呼び戻しの鐘が、ヒーラーの武器のタグに入っていません");
        // クエスト
        QuestDef quest = QuestDefs.get(RecallBellService.QUEST);
        check(helper, quest != null && quest.kind() == QuestDef.Kind.STORY && RecallBellService.SERENA.equals(quest.giver())
                        && RecallBellService.SERENA.equals(quest.reportTo()) && quest.objectives().size() == 4,
                "クエスト「許しの鐘」が、セレナの物語のクエスト（目標4つ）ではありません");
        check(helper, objective(quest, "collect", AmemaruMod.id("memory_dew"), 3, true) && objective(quest, "collect", AmemaruMod.id("light_thread"), 2, true)
                        && objective(quest, "talk", AmemaruMod.id("doran"), 1, false) && objective(quest, "talk", AmemaruMod.id("lilia"), 1, false),
                "クエスト「許しの鐘」の目標が、記憶の露3・光の糸2を渡す・ドランとリリアと話す、ではありません");
        check(helper, quest.rewards().flags().contains(RecallBellService.DONE), "クエスト「許しの鐘」を終えても、物語フラグが立ちません");
        // 会話
        DialogueDef confession = DialogueDefs.get(AmemaruMod.id("serena/confession"));
        check(helper, confession != null && confession.conditions().dayMin() == RecallBellService.DAY
                        && confession.conditions().flagsNone().contains(RecallBellService.CONFESSION)
                        && confession.endActions().stream().anyMatch(a -> a.type().equals("amemaru:play_event")
                        && RecallBellService.CONFESSION_EVENT.toString().equals(a.params().get("event").getAsString())),
                "17日目からの、告白の場面へ進むセレナの会話がありません");
        DialogueDef wait = DialogueDefs.get(AmemaruMod.id("serena/forgive_bell"));
        check(helper, wait != null && wait.conditions().flagsAll().contains(RecallBellService.STARTED)
                        && wait.conditions().flagsNone().contains(RecallBellService.RUNG)
                        && wait.endActions().stream().anyMatch(a -> a.type().equals("amemaru:forgive_bell")),
                "鐘の支度を待つセレナの会話（終わりに鐘を鳴らす）がありません");
        for (String name : List.of("lilia/forgive_bell", "doran/forgive_bell")) {
            DialogueDef d = DialogueDefs.get(AmemaruMod.id(name));
            check(helper, d != null && d.conditions().flagsAll().contains(RecallBellService.STARTED), "会話「" + name + "」がありません");
        }
        // 場面
        StoryEventDef event = StoryEventManager.get(RecallBellService.CONFESSION_EVENT);
        check(helper, event != null, "セレナの告白の場面がありません");
        check(helper, event.steps().stream().anyMatch(s -> s.type().equals("amemaru:start_quest")
                        && RecallBellService.QUEST.toString().equals(s.json().get("quest").getAsString())),
                "告白の場面で、クエスト「許しの鐘」が始まりません");
        check(helper, event.steps().stream().anyMatch(s -> s.type().equals("amemaru:set_flags") && s.json().toString().contains(
                        RecallBellService.CONFESSION_SERVER.toString())),
                "告白の場面で、サーバーの物語フラグ（serena_confession）が立ちません");
        for (ResourceLocation id : List.of(RecallBellService.CONFESSION_EVENT, RecallBellService.GIVEN_EVENT, RecallBellService.RUNG_EVENT)) {
            StoryEventDef e = StoryEventManager.get(id);
            check(helper, e != null, "場面 " + id + " がありません");
            for (StoryEventDef.Step step : e.steps()) {
                String json = step.json().toString();
                for (String ng : List.of("最終断絶", "おかえり、リリア", "痛みを消せば、愛も消える", "NULLの心")) {
                    check(helper, !json.contains(ng), id + " に、まだ出さない言葉「" + ng + "」があります");
                }
            }
        }
        helper.succeed();
    }

    /** 17日目から、セレナに話しかけると告白の会話。一度見たら出ない。そのあとは、鐘の支度を待つ会話（鐘を鳴らすまで）。 */
    @GameTest(template = EMPTY, batch = "town17_dialogue")
    public static void confessionFromDay17(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer player = fake(helper, "confess");
        PlayerData data = setup(player);
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        int oldOpening = data.getStory().opening();
        try {
            data.getStory().setOpening(PlayerStory.OPENING_DONE);
            for (ResourceLocation flag : List.of(RecallBellService.CONFESSION, RecallBellService.STARTED, RecallBellService.RUNG)) {
                data.getStory().remove(flag);
            }
            progression.setDay(16);
            DialogueDef before = DialogueDefs.choose(player, RecallBellService.SERENA);
            check(helper, before == null || !before.id().equals(AmemaruMod.id("serena/confession")), "16日目に、セレナが告白の話をはじめました");
            progression.setDay(17);
            DialogueDef day17 = DialogueDefs.choose(player, RecallBellService.SERENA);
            check(helper, day17 != null && day17.id().equals(AmemaruMod.id("serena/confession")),
                    "17日目に、セレナが告白の話をはじめません：" + (day17 == null ? null : day17.id()));
            data.getStory().add(RecallBellService.CONFESSION);
            data.getStory().add(RecallBellService.STARTED);
            DialogueDef after = DialogueDefs.choose(player, RecallBellService.SERENA);
            check(helper, after != null && after.id().equals(AmemaruMod.id("serena/forgive_bell")),
                    "告白のあと、鐘の支度を待つセレナの会話になりません：" + (after == null ? null : after.id()));
            data.getStory().add(RecallBellService.RUNG);
            DialogueDef rung = DialogueDefs.choose(player, RecallBellService.SERENA);
            check(helper, rung == null || !rung.id().getPath().contains("forgive_bell") && !rung.id().getPath().contains("confession"),
                    "鐘を鳴らしたあとも、告白か鐘の支度の会話が出ます");
        } finally {
            progression.setDay(originalDay);
            data.getStory().setOpening(oldOpening);
            for (ResourceLocation flag : List.of(RecallBellService.CONFESSION, RecallBellService.STARTED, RecallBellService.RUNG)) {
                data.getStory().remove(flag);
            }
        }
        helper.succeed();
    }

    /**
     * 呼び戻しの鐘：クエスト「許しの鐘」を最初に終えた人に託される（台帳・品〈託された人の名前と日・取引できない〉・サーバーの物語フラグ）。
     * 2人目は受け取らない（サーバーにひとつ）。会話の終わり（鐘を鳴らす）：終えていない人には何も起きない・終えた人は一度だけ。
     */
    @GameTest(template = EMPTY, batch = "town17_bell", timeoutTicks = 40)
    public static void recallBellGoesToFirst(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        RecallBellService.Ledger ledger = RecallBellService.Ledger.get(server);
        ledger.clear();
        StoryState.get(server).remove(RecallBellService.GIVEN);
        FakePlayer first = fake(helper, "bell_first");
        FakePlayer second = fake(helper, "bell_second");
        PlayerData a = setup(first);
        PlayerData b = setup(second);
        try {
            for (PlayerData d : List.of(a, b)) {
                for (ResourceLocation flag : List.of(RecallBellService.DONE, RecallBellService.RUNG, RecallBellService.HOLDER_FLAG)) {
                    d.getStory().remove(flag);
                }
                d.getStory().add(RecallBellService.STARTED);
            }
            // 終えていない人：会話の終わりでも、鐘は鳴らない
            RecallBellService.ceremony(second);
            check(helper, !b.getStory().has(RecallBellService.RUNG), "クエストを終えていないのに、鐘を鳴らす場面になりました");
            // 最初に終えた人
            check(helper, QuestService.forceComplete(first, RecallBellService.QUEST), "クエスト「許しの鐘」を終えられません");
            check(helper, ledger.given() && first.getUUID().equals(ledger.holder()) && ledger.day() == ProgressionData.get(server).day(),
                    "台帳に、鐘を託された人が書かれません");
            check(helper, StoryState.get(server).has(RecallBellService.GIVEN) && a.getStory().has(RecallBellService.HOLDER_FLAG)
                    && a.getStory().has(RecallBellService.DONE), "鐘を託されても、物語フラグが立ちません");
            ItemStack stack = find(first, RecallBellService.ITEM);
            check(helper, !stack.isEmpty() && GearData.isBound(stack)
                            && first.getGameProfile().getName().equals(stack.getOrCreateTag().getCompound(RecallBellService.TAG).getString("holder")),
                    "最初に終えた人が、名前の刻まれた（取引できない）呼び戻しの鐘を受け取りません");
            // 2人目
            check(helper, QuestService.forceComplete(second, RecallBellService.QUEST), "2人目が、クエスト「許しの鐘」を終えられません");
            check(helper, first.getUUID().equals(ledger.holder()) && find(second, RecallBellService.ITEM).isEmpty()
                    && !b.getStory().has(RecallBellService.HOLDER_FLAG) && b.getStory().has(RecallBellService.DONE),
                    "2人目にも鐘が託されました（サーバーにひとつ）");
            check(helper, !RecallBellService.give(second, b), "託されたあとに、もう一つ鐘を託せました");
            // 鐘を鳴らす（一人一度）
            RecallBellService.ceremony(first);
            RecallBellService.ceremony(second);
            check(helper, a.getStory().has(RecallBellService.RUNG) && b.getStory().has(RecallBellService.RUNG),
                    "クエストを終えた人が、鐘を鳴らす場面になりません");
        } finally {
            ledger.clear();
            StoryState.get(server).remove(RecallBellService.GIVEN);
            for (FakePlayer p : List.of(first, second)) {
                remove(p, RecallBellService.ITEM);
            }
            for (PlayerData d : List.of(a, b)) {
                for (ResourceLocation flag : List.of(RecallBellService.STARTED, RecallBellService.DONE, RecallBellService.RUNG,
                        RecallBellService.HOLDER_FLAG)) {
                    d.getStory().remove(flag);
                }
            }
        }
        helper.succeed();
    }

    /**
     * 鐘の余韻：呼び戻しの鐘を持ったヒーラーがスキルで回復すると、回復した相手のまわり（半径3）に5秒の光の輪ができ、輪の中の味方の
     * 受けるダメージ −10%（重なっても −10%。輪の外・切れた輪では効かない）。同じ所で続けて癒しても、輪は重ねない。鐘を持っていなければ、
     * 輪はできない。
     */
    @GameTest(template = EMPTY, batch = "town17_echo")
    public static void bellEchoRing(GameTestHelper helper) {
        FakePlayer healer = fake(helper, "echo_healer");
        FakePlayer ally = fake(helper, "echo_ally");
        FakePlayer near = fake(helper, "echo_near");
        FakePlayer far = fake(helper, "echo_far");
        PlayerData healerData = setup(healer);
        PlayerData allyData = setup(ally);
        setup(near);
        setup(far);
        ally.moveTo(healer.getX() + 1.0, healer.getY(), healer.getZ());
        near.moveTo(ally.getX() + 2.0, ally.getY(), ally.getZ());
        far.moveTo(ally.getX() + 6.0, ally.getY(), ally.getZ());
        LevelService.setLevel(healer, healerData, 72);
        JobService.setJobForced(healer, healerData, SkillRegistry.get().job(AmemaruMod.id("healer")));
        GearEffects.resetBellRings();
        try {
            double base = GearEffects.incomingMultiplier(ally, allyData);
            // 鐘を持っていない：輪はできない
            healer.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(healer, healerData);
            allyData.setHp(allyData.getStats().maxHp() * 0.5);
            HealService.healBySkill(healer, ally, 20.0);
            check(helper, GearEffects.bellRingCount() == 0 && GearEffects.bellGuard(ally) < EPSILON, "鐘を持っていないのに、余韻の輪ができました");
            // 鐘を持つ
            healer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ForgeRegistries.ITEMS.getValue(RecallBellService.ITEM)));
            LevelService.recompute(healer, healerData);
            SpecialEffect echo = GearEffects.bellEcho(healer, healerData);
            check(helper, echo != null && Math.abs(echo.percent() - 10.0) < EPSILON, "鐘を持ったヒーラーに、鐘の余韻がありません");
            allyData.setHp(allyData.getStats().maxHp() * 0.5);
            HealService.healBySkill(healer, ally, 20.0);
            check(helper, GearEffects.bellRingCount() == 1, "回復しても、余韻の輪ができません");
            check(helper, Math.abs(GearEffects.bellGuard(ally) - 10.0) < EPSILON && Math.abs(GearEffects.bellGuard(near) - 10.0) < EPSILON,
                    "輪の中の味方の、受けるダメージが −10% になりません");
            check(helper, GearEffects.bellGuard(far) < EPSILON, "輪の外（6ブロック）の味方にも、余韻が効いています");
            double inside = GearEffects.incomingMultiplier(ally, allyData);
            check(helper, Math.abs(inside - base * 0.9) < 1.0e-6, "輪の中で、受けるダメージの倍率が 0.9 倍になりません：" + base + " → " + inside);
            // 同じ所で続けて癒しても、輪は重ねない（残りが3秒より多いあいだ）。重なっても −10%
            HealService.healBySkill(healer, ally, 20.0);
            check(helper, GearEffects.bellRingCount() == 1, "同じ所で続けて癒すと、輪が重なってできました");
            GearEffects.testAddBellRing(healer, ally.position(), 10.0, ally.level().getGameTime() + 100);
            check(helper, GearEffects.bellRingCount() == 2 && Math.abs(GearEffects.bellGuard(ally) - 10.0) < EPSILON,
                    "輪が重なると、−10% より多く減ります");
            // 切れた輪は効かない
            GearEffects.resetBellRings();
            long now = ally.level().getGameTime();
            GearEffects.testAddBellRing(healer, ally.position(), 10.0, now);
            check(helper, GearEffects.bellGuard(ally) < EPSILON, "切れた余韻の輪が、まだ効いています");
            GearEffects.testAddBellRing(healer, ally.position(), 10.0, now + 100);
            check(helper, Math.abs(GearEffects.bellGuard(ally) - 10.0) < EPSILON, "残っている余韻の輪が効きません");
        } finally {
            GearEffects.resetBellRings();
            healer.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(healer, healerData);
        }
        helper.succeed();
    }

    /**
     * 寄せ書き：17日目から（16日目は受け付けない）。一人一言（書きなおすと入れ替わる）・20字まで（21字は断る）・空は断る・飾りの記号と
     * 空白を整える・書きなおしは10秒あけて・NGワードを＊で伏せる・管理者が隠すと一覧から外れ、書きなおしても隠したまま。
     */
    @GameTest(template = EMPTY, batch = "town17_board")
    public static void messageBoardRules(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer a = fake(helper, "board_a");
        FakePlayer b = fake(helper, "board_b");
        setup(a);
        setup(b);
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        MessageBoardService.Board board = MessageBoardService.Board.get(server);
        board.clear();
        try {
            progression.setDay(16);
            check(helper, !MessageBoardService.isOpen(server) && MessageBoardService.write(a, "まだ早い") == MessageBoardService.Result.CLOSED,
                    "16日目に、寄せ書きを受け付けました");
            progression.setDay(17);
            check(helper, MessageBoardService.isOpen(server), "17日目に、寄せ書きを受け付けません");
            check(helper, MessageBoardService.write(a, "  ") == MessageBoardService.Result.EMPTY, "空のことばを刻めました");
            check(helper, MessageBoardService.write(a, "あ".repeat(MessageBoardService.MAX_LENGTH + 1)) == MessageBoardService.Result.TOO_LONG,
                    "21字のことばを刻めました");
            check(helper, MessageBoardService.write(a, "§c ずっと  いっしょに ") == MessageBoardService.Result.OK, "ことばを刻めません");
            MessageBoardService.Entry entry = board.of(a.getUUID());
            check(helper, entry != null && "ずっと いっしょに".equals(entry.text()) && entry.day() == 17,
                    "刻んだことばが、整えられていません：" + (entry == null ? null : entry.text()));
            check(helper, MessageBoardService.write(a, "書きなおし") == MessageBoardService.Result.WAIT, "すぐに書きなおせました（10秒あけていない）");
            MessageBoardService.testForgetWrites(server);
            check(helper, MessageBoardService.write(a, "あ".repeat(MessageBoardService.MAX_LENGTH)) == MessageBoardService.Result.OK,
                    "20字のことばを刻めません");
            check(helper, board.entries().size() == 1 && board.of(a.getUUID()).text().length() == MessageBoardService.MAX_LENGTH,
                    "書きなおしても、一人一言になっていません");
            // NGワード（露店の店名と同じ決まり。大文字と小文字は区別しない）
            String masked = MessageBoardService.mask("Bakaじゃない、ばかでもない", List.of("ばか", "baka"));
            check(helper, "＊＊＊＊じゃない、＊＊でもない".equals(masked), "NGワードが伏せられません：" + masked);
            check(helper, MessageBoardService.write(b, "また、あした") == MessageBoardService.Result.OK, "2人目がことばを刻めません");
            check(helper, MessageBoardService.lines(server).size() == 2, "見せてよいことばが2つではありません");
            // 管理者が隠す・戻す
            check(helper, MessageBoardService.setHidden(server, b.getGameProfile().getName(), true)
                    && MessageBoardService.lines(server).size() == 1, "隠したことばが、一覧に残っています");
            MessageBoardService.testForgetWrites(server);
            check(helper, MessageBoardService.write(b, "書きなおした") == MessageBoardService.Result.OK && board.of(b.getUUID()).hidden()
                    && MessageBoardService.lines(server).size() == 1, "書きなおすと、隠したことばが見えるようになりました");
            check(helper, MessageBoardService.setHidden(server, b.getGameProfile().getName(), false) && MessageBoardService.lines(server).size() == 2,
                    "隠したことばを戻せません");
            check(helper, !MessageBoardService.setHidden(server, "nobody_here", true), "いない人のことばを隠せました");
            // 画面に送る中身
            net.minecraft.nbt.CompoundTag tag = MessageBoardService.tag(a);
            check(helper, tag.getBoolean("open") && tag.getInt("max") == MessageBoardService.MAX_LENGTH && tag.contains("mine")
                    && tag.getList("list", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == 2, "寄せ書きの画面に送る中身がおかしい：" + tag);
        } finally {
            progression.setDay(originalDay);
            board.clear();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static boolean objective(QuestDef quest, String type, ResourceLocation target, int count, boolean consume) {
        return quest.objectives().stream().anyMatch(o -> o.type().equals(type) && target.equals(o.target()) && o.count() == count
                && o.consume() == consume);
    }

    private static PlayerData setup(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, 60);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amg_" + name;
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(("amemaru-gametest-town17:" + name).getBytes(StandardCharsets.UTF_8)),
                full.substring(0, Math.min(16, full.length())));
        FakePlayer player = FakePlayerFactory.get(level, profile);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private static ItemStack find(ServerPlayer player, ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void remove(ServerPlayer player, ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
