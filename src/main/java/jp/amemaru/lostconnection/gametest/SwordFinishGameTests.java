package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.TwinForgeService;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
 * 14日目の剣の仕上げ（12月1日。Phase 8 その13の2）：ドランとの二人打ち（拍のまん中のまわりで刻む・早い／遅い・同じ拍は一度・8回で
 * 打ち上がる）・サーバーに一本（台帳・物語フラグ）・贈る前の剣とエミルの金槌・贈る（受け取る人の職業の形・取引できない・最初の一回だけ）・
 * 固有スキル「双打」（持ち主と別の味方が1秒のうちに同じ敵を打つと共鳴の追撃）・「名工の一打」（武器の大成功 +10%）・会話と場面。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SwordFinishGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final List<String> JOBS = List.of("knight", "wizard", "healer", "archer", "rogue", "monk");

    private SwordFinishGameTests() {
    }

    /**
     * 12月21日（設計書との突き合わせ）：6つの形の品の名前は、それぞれの形の名前（前はどの形も「結び打ちの剣「ふたつ名」」だった）。
     * 図鑑の名前と、贈る前の剣は「結び打ちの剣」のまま。
     */
    @GameTest(template = EMPTY)
    public static void futatsunaFormNames(GameTestHelper helper) {
        com.google.gson.JsonObject lang = AdminFinishGameTests.lang();
        java.util.Map<String, String> expected = java.util.Map.of(
                "knight", "結び打ちの剣「ふたつ名」", "wizard", "結び打ちの魔導書「ふたつ名」", "healer", "結び打ちの鈴杖「ふたつ名」",
                "archer", "結び打ちの弓「ふたつ名」", "rogue", "結び打ちの双刃「ふたつ名」", "monk", "結び打ちの籠手「ふたつ名」");
        for (String job : JOBS) {
            ResourceLocation formId = TwinForgeService.FORMS.get(AmemaruMod.id(job));
            String key = "item." + formId.getNamespace() + "." + formId.getPath();
            String name = lang.has(key) ? lang.get(key).getAsString() : "";
            check(helper, expected.get(job).equals(name), job + " の形の名前が違います：" + name);
        }
        check(helper, lang.get("unique.amemaru.futatsuna").getAsString().equals("結び打ちの剣「ふたつ名」"), "図鑑の名前が変わっています");
        check(helper, lang.get("item.amemaru.futatsuna_blade").getAsString().startsWith("結び打ちの剣「ふたつ名」"), "贈る前の剣の名前が変わっています");
        helper.succeed();
    }

    /** 6つの形：ユニーク・Lv56・数値は決まった値・取引できない・その職業の武器・固有スキル「双打」（1秒・60%）。品と会話と場面。 */
    @GameTest(template = EMPTY)
    public static void futatsunaDefinitions(GameTestHelper helper) {
        check(helper, TwinForgeService.FORMS.size() == 6, "結び打ちの剣の形が6つではありません");
        EquipmentDefs.Snapshot gear = EquipmentDefs.server();
        for (String job : JOBS) {
            ResourceLocation formId = TwinForgeService.FORMS.get(AmemaruMod.id(job));
            check(helper, formId != null, job + " の形がありません");
            Item item = ForgeRegistries.ITEMS.getValue(formId);
            check(helper, item != null, formId + " の品がありません");
            EquipmentDef def = gear.get(new ItemStack(item));
            check(helper, def != null && def.rarity() == Rarity.UNIQUE && def.requiredLevel() == 56 && def.fixed() && def.rare()
                            && def.jobs().equals(List.of(AmemaruMod.id(job))),
                    formId + " が、" + job + " の Lv56 のユニーク（数値は決まった値）ではありません");
            check(helper, def.effects().stream().anyMatch(e -> e.type() == SpecialEffect.Type.TWIN_RESONANCE
                            && Math.abs(e.threshold() - 1.0) < EPSILON && Math.abs(e.percent() - 60.0) < EPSILON),
                    formId + " の固有スキルが「双打（1秒・60%）」ではありません");
        }
        for (ResourceLocation id : List.of(TwinForgeService.BLADE, TwinForgeService.HAMMER)) {
            check(helper, ForgeRegistries.ITEMS.containsKey(id), id + " の品がありません");
        }
        for (String name : List.of("finish_sword", "sword_need_smith", "sword_done")) {
            check(helper, DialogueDefs.get(AmemaruMod.id("doran/" + name)) != null, "ドランの会話「" + name + "」がありません");
        }
        DialogueDef finish = DialogueDefs.get(AmemaruMod.id("doran/finish_sword"));
        check(helper, TwinForgeService.WEAPONSMITH.equals(finish.conditions().productionJob()) && finish.conditions().dayMin() == 14,
                "二人打ちを始める会話が、14日目からの武器職人だけになっていません");
        check(helper, StoryEventManager.get(TwinForgeService.DONE_EVENT) != null, "剣が打ち上がった場面がありません");
        helper.succeed();
    }

    /**
     * 二人打ち：ドランの槌が鳴ってから、拍のまん中のまわりで刻むと数える（早い・遅いは数えない。同じ拍は一度）。8回で打ち上がり、
     * 打った人が贈る前の剣とエミルの金槌を受け取る。サーバーに一本（2本目は打てない）。
     */
    @GameTest(template = EMPTY, batch = "sword_forge", timeoutTicks = 60)
    public static void twinForgeRhythm(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        TwinForgeService.reset(server);
        FakePlayer smith = fake(helper, "smith");
        FakePlayer other = fake(helper, "other");
        try {
            PlayerData data = data(smith);
            data.getStory().remove(TwinForgeService.DONE);
            data.getStory().remove(TwinForgeService.SMITH_FLAG);
            BlockPos anvil = helper.absolutePos(new BlockPos(1, 1, 1));
            long t = helper.getLevel().getGameTime();
            TwinForgeService.Session session = TwinForgeService.startForTest(smith, anvil, t);
            TwinForgeService.tick(server, session, t);
            check(helper, session.stage() == TwinForgeService.Stage.RHYTHM && session.strikes() == 1 && session.lastStrike() == t,
                    "二人打ちが始まっても、ドランの槌が鳴りません：" + session.stage());
            check(helper, TwinForgeService.inWindow(TwinForgeService.BEAT / 2) && !TwinForgeService.inWindow(0)
                    && !TwinForgeService.inWindow(TwinForgeService.BEAT), "刻む間が、拍のまん中のまわりではありません");
            // 早い・遅いは数えない
            check(helper, !TwinForgeService.carve(smith, t + 1) && session.carved() == 0 && session.misses() == 1, "早すぎる刻みが数えられました");
            for (int k = 0; k < TwinForgeService.NEED; k++) {
                long strike = t + (long) k * TwinForgeService.BEAT;
                if (k > 0) {
                    TwinForgeService.tick(server, session, strike);
                }
                check(helper, session.lastStrike() == strike, (k + 1) + "拍目の槌が鳴りません");
                if (k == 2) {
                    check(helper, !TwinForgeService.carve(smith, strike + TwinForgeService.BEAT - 1), "遅すぎる刻みが数えられました");
                }
                boolean last = k == TwinForgeService.NEED - 1;
                check(helper, TwinForgeService.carve(smith, strike + TwinForgeService.BEAT / 2), (k + 1) + "拍目の、ちょうどよい刻みが数えられません");
                if (!last) {
                    check(helper, !TwinForgeService.carve(smith, strike + TwinForgeService.BEAT / 2 + 1), "同じ拍で、2度刻めました");
                }
            }
            check(helper, TwinForgeService.session(smith) == null, "8回刻んでも、二人打ちが終わりません");
            TwinForgeService.Ledger ledger = TwinForgeService.Ledger.get(server);
            check(helper, ledger.forged() && smith.getUUID().equals(ledger.smith()) && !ledger.gifted(), "台帳に、打った人が書かれません");
            check(helper, StoryState.get(server).has(TwinForgeService.FORGED) && data.getStory().has(TwinForgeService.DONE)
                    && data.getStory().has(TwinForgeService.SMITH_FLAG), "剣が打ち上がっても、物語フラグが立ちません");
            ItemStack blade = find(smith, TwinForgeService.BLADE);
            ItemStack hammer = find(smith, TwinForgeService.HAMMER);
            check(helper, !blade.isEmpty() && !hammer.isEmpty() && GearData.isBound(blade) && GearData.isBound(hammer),
                    "打った人が、贈る前の剣とエミルの金槌（取引できない）を受け取りません");
            check(helper, smith.getGameProfile().getName().equals(hammer.getOrCreateTag().getCompound("Futatsuna").getString("smith")),
                    "エミルの金槌に、受け継いだ人の名前がありません");
            // サーバーに一本
            check(helper, !TwinForgeService.forge(other) && "message.amemaru.twin_forge.already".equals(TwinForgeService.refuse(other)),
                    "2本目の剣が打てました");
        } finally {
            TwinForgeService.reset(server);
        }
        helper.succeed();
    }

    /** しくじり：拍が尽きるまでに8回刻めなければ、打ち上がらない（台帳は空のまま。また話しかければやり直せる）。 */
    @GameTest(template = EMPTY, batch = "sword_fail", timeoutTicks = 60)
    public static void twinForgeFails(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        TwinForgeService.reset(server);
        FakePlayer smith = fake(helper, "fail");
        try {
            long t = helper.getLevel().getGameTime();
            TwinForgeService.Session session = TwinForgeService.startForTest(smith, helper.absolutePos(new BlockPos(1, 1, 1)), t);
            for (int k = 0; k <= TwinForgeService.BEATS; k++) {
                long strike = t + (long) k * TwinForgeService.BEAT;
                TwinForgeService.tick(server, session, strike);
                if (k < 3) {
                    TwinForgeService.carve(smith, strike + TwinForgeService.BEAT / 2);
                }
            }
            check(helper, TwinForgeService.session(smith) == null && !TwinForgeService.Ledger.get(server).forged()
                    && find(smith, TwinForgeService.BLADE).isEmpty(), "3回しか刻めなかったのに、剣が打ち上がりました");
        } finally {
            TwinForgeService.reset(server);
        }
        helper.succeed();
    }

    /**
     * 贈る：自分には贈れない・戦う職業のない人には贈れない。贈ると、受け取る人の職業の形（ユニーク・取引できない・刻まれた名前）に
     * なって渡り、贈る前の剣は消える。台帳に持ち主。2度目は贈れない。
     */
    @GameTest(template = EMPTY, batch = "sword_gift", timeoutTicks = 40)
    public static void futatsunaGift(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        TwinForgeService.reset(server);
        FakePlayer smith = fake(helper, "giver");
        FakePlayer friend = fake(helper, "friend");
        PlayerData friendData = data(friend);
        ResourceLocation before = friendData.getCombatJob();
        try {
            check(helper, TwinForgeService.forge(smith), "剣を打てません");
            ItemStack blade = find(smith, TwinForgeService.BLADE);
            check(helper, !blade.isEmpty(), "贈る前の剣がありません");
            check(helper, !TwinForgeService.gift(smith, smith, blade) && blade.getCount() == 1, "自分に贈れました");
            friendData.setCombatJob(null);
            check(helper, "message.amemaru.futatsuna.no_job".equals(TwinForgeService.refuseGift(smith, friend)),
                    "戦う職業のない人に、贈れることになっています");
            friendData.setCombatJob(AmemaruMod.id("wizard"));
            check(helper, TwinForgeService.gift(smith, friend, blade), "ウィザードに贈れません");
            check(helper, blade.isEmpty(), "贈ったのに、贈る前の剣が残っています");
            ItemStack tome = find(friend, AmemaruMod.id("futatsuna_tome"));
            check(helper, !tome.isEmpty() && GearData.isBound(tome), "ウィザードが、魔導書の形（取引できない）を受け取りません");
            EquipmentDef def = EquipmentDefs.server().get(tome);
            check(helper, def != null && GearData.rarity(tome, def) == Rarity.UNIQUE, "受け取った形がユニークではありません");
            net.minecraft.nbt.CompoundTag own = tome.getOrCreateTag().getCompound("Futatsuna");
            check(helper, smith.getGameProfile().getName().equals(own.getString("smith"))
                    && friend.getGameProfile().getName().equals(own.getString("owner")), "剣に、打った人と持ち主の名前が刻まれていません");
            TwinForgeService.Ledger ledger = TwinForgeService.Ledger.get(server);
            check(helper, ledger.gifted() && friend.getUUID().equals(ledger.owner()) && ledger.ownerForm().endsWith("futatsuna_tome"),
                    "台帳に、持ち主が書かれません");
            check(helper, "message.amemaru.futatsuna.gifted".equals(TwinForgeService.refuseGift(smith, fake(helper, "third"))),
                    "2度目が贈れることになっています");
        } finally {
            friendData.setCombatJob(before);
            TwinForgeService.reset(server);
        }
        helper.succeed();
    }

    /**
     * 双打：持ち主が打ったあと、別の味方が1秒のうちに同じ敵を打つと、持ち主の一撃の60%の追撃。同じ持ち主は1秒に一度。古い一撃は
     * 数えない。味方が先に打って、持ち主があとから打っても起きる。
     */
    @GameTest(template = EMPTY, batch = "sword_twin", timeoutTicks = 40)
    public static void twinResonanceTriggers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer holder = fake(helper, "holder");
        FakePlayer ally = fake(helper, "ally");
        LivingEntity target = EntityType.ZOMBIE.create(level);
        check(helper, target != null, "的を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        target.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(target);
        GearEffects.resetTwin();
        java.util.function.Function<net.minecraft.server.level.ServerPlayer, GearEffects.TwinParams> params =
                p -> p == holder ? new GearEffects.TwinParams(1.0, 60.0) : null;
        try {
            long t = level.getGameTime();
            check(helper, GearEffects.twinCheck(holder, target, 100.0, t, params).isEmpty(), "味方がまだ打っていないのに、双打が起きました");
            List<GearEffects.TwinTrigger> first = GearEffects.twinCheck(ally, target, 40.0, t + 10, params);
            check(helper, first.size() == 1 && first.get(0).holder() == holder && first.get(0).partner() == ally
                    && Math.abs(first.get(0).amount() - 60.0) < EPSILON, "1秒のうちに味方が打っても、双打（60）が起きません：" + first);
            check(helper, GearEffects.twinCheck(ally, target, 40.0, t + 12, params).isEmpty(), "1秒たたないうちに、また双打が起きました");
            // 1秒より前の一撃は数えない（味方が先に打っていても、1秒より前なら起きない）
            check(helper, GearEffects.twinCheck(holder, target, 100.0, t + 45, params).isEmpty(), "1秒より前の味方の一撃で、双打が起きました");
            // 味方が先・持ち主があと
            List<GearEffects.TwinTrigger> second = GearEffects.twinCheck(ally, target, 40.0, t + 80, params);
            check(helper, second.isEmpty(), "持ち主が1秒より前に打っていただけで、双打が起きました：" + second);
            List<GearEffects.TwinTrigger> third = GearEffects.twinCheck(holder, target, 50.0, t + 90, params);
            check(helper, third.size() == 1 && third.get(0).holder() == holder && Math.abs(third.get(0).amount() - 30.0) < EPSILON,
                    "味方が打ったあとに持ち主が打っても、双打が起きません：" + third);
            // 持ち主でない人どうしでは起きない
            FakePlayer plain = fake(helper, "plain");
            check(helper, GearEffects.twinCheck(plain, target, 40.0, t + 95, p -> null).isEmpty(), "持ち主でない人どうしで、双打が起きました");
        } finally {
            GearEffects.resetTwin();
            target.discard();
        }
        helper.succeed();
    }

    /** 名工の一打：エミルの金槌を持ち物に入れていると、武器を作るときだけ「大成功」の確率 +10%。 */
    @GameTest(template = EMPTY)
    public static void emilHammerGreatBonus(GameTestHelper helper) {
        FakePlayer player = fake(helper, "hammer");
        Item hammer = ForgeRegistries.ITEMS.getValue(TwinForgeService.HAMMER);
        check(helper, hammer != null, "エミルの金槌がありません");
        player.getInventory().clearContent();
        try {
            check(helper, TwinForgeService.greatBonus(player, WorkshopType.WEAPON) == 0.0, "金槌を持っていないのに、大成功の確率が上がります");
            player.getInventory().add(new ItemStack(hammer));
            check(helper, Math.abs(TwinForgeService.greatBonus(player, WorkshopType.WEAPON) - 10.0) < EPSILON,
                    "金槌を持っていても、武器の大成功の確率が +10% になりません");
            check(helper, TwinForgeService.greatBonus(player, WorkshopType.ARMOR) == 0.0, "防具を作るときも、大成功の確率が上がります");
        } finally {
            player.getInventory().clearContent();
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static ItemStack find(FakePlayer player, ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        for (ItemStack stack : player.getInventory().items) {
            if (item != null && stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static PlayerData data(FakePlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amf_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-sword:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
