package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessoryRoller;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.accessory.AccessorySlot;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.equipment.UniqueSkillDef;
import jp.amemaru.lostconnection.equipment.UniqueSkills;
import jp.amemaru.lostconnection.gacha.GachaRules;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.job.def.Affects;
import jp.amemaru.lostconnection.job.def.DeliveryDef;
import jp.amemaru.lostconnection.job.def.EffectDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 20階の祈願「世界の祈願」（12月8日【補完】。Phase 8 その19の5）：祈願と祈願札（エンディングのあとの祈願）・★5のユニーク武器
 * 「虹環の誓剣」（ナイト・Lv86・GeckoLib。分け灯と、受けるダメージ −8%）と固有スキル「十二環の誓い」・★4の分け灯の指輪と
 * 手灯のお守り・特殊効果「分け灯」（いちばん傷ついたほかのプレイヤーが回復する）と「届かぬ手よけ」。札が届くとき・出るボスは
 * {@link GachaGameTests#worldTokensAfterEnding}・{@link GachaGameTests#worldTokensEndingGift}。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldWishGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;
    private static final int FLOOR = 20;
    private static final String SWORD = "rainbow_ring_oath_sword";

    private WorldWishGameTests() {
    }

    /**
     * 20階の祈願「世界の祈願」：祈願札・エンディングのあとの札の手に入れ方（エピローグで10枚・16〜19階のボスの2回目から）・★5の
     * ユニーク武器「虹環の誓剣」（ナイト・Lv86・GeckoLib・ナイトの武器のタグ。分け灯〈与えたダメージの8%・10ブロック〉と、受ける
     * ダメージ −8%）と、固有スキル「十二環の誓い」（まわりの仲間に光の帳とHPの12%・ついてまわって十二度めぐる陣〈敵を打って
     * 引きつけ、仲間を守る〉）。★4の分け灯の指輪（分け灯 3%）と手灯のお守り（届かぬ手の時間 −50%）・金と琥珀の結晶果。★3は20階の
     * 素材と、まれに投影の残光。
     */
    @GameTest(template = EMPTY, batch = "world_wish")
    public static void floor20Wish(GameTestHelper helper) {
        GachaRules.Banner banner = GachaRules.current().bannerOfFloor(FLOOR);
        check(helper, banner != null && "world".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_world"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "20階の祈願（世界の祈願と祈願札）がありません");
        GachaRules.AfterEnding after = banner.afterEnding();
        check(helper, after != null && after.gift() == 10 && after.fromFloor() == 16 && after.toFloor() == 19
                        && after.coversFloor(16) && after.coversFloor(19) && !after.coversFloor(15) && !after.coversFloor(20),
                "世界の祈願の札が、エピローグで10枚・16〜19階のボスから、になっていません：" + after);
        String how = Component.translatable("screen.amemaru.gacha.how_ending", 10, 16, 19, 5).getString();
        check(helper, how.contains("エピローグで10枚") && how.contains("16〜19階"), "世界の祈願の札の手に入れ方の行がありません：" + how);
        String tokenText = Component.translatable("item.amemaru.wish_tag_world.desc").getString();
        check(helper, tokenText.contains("エピローグ") && tokenText.contains("16〜19階"), "世界の祈願札の説明文がありません：" + tokenText);
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id(SWORD)),
                "20階の祈願の★5が、虹環の誓剣ではありません");
        EquipmentDef weapon = EquipmentDefs.server().get(AmemaruMod.id(SWORD));
        check(helper, weapon != null && weapon.rarity() == Rarity.UNIQUE && weapon.fixed() && weapon.binding() == EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 86 && weapon.jobs().contains(AmemaruMod.id("knight")),
                "虹環の誓剣が、Lv86・ナイトの、いつも上限・本人専用のユニーク武器ではありません");
        SpecialEffect lamp = effect(weapon.effects(), SpecialEffect.Type.LAMP_SHARE);
        SpecialEffect guard = effect(weapon.effects(), SpecialEffect.Type.DAMAGE_REDUCTION);
        check(helper, lamp != null && Math.abs(lamp.percent() - 8.0) < EPSILON && Math.abs(lamp.threshold() - 10.0) < EPSILON
                        && guard != null && Math.abs(guard.percent() - 8.0) < EPSILON,
                "虹環の誓剣の特殊効果が、分け灯（8%・10ブロック）と受けるダメージ −8% ではありません");
        String lampText = lamp.describe().getString();
        check(helper, lampText.contains("与えたダメージの8%") && lampText.contains("10ブロック") && lampText.contains("ほかのプレイヤー"),
                "分け灯の説明文がありません：" + lampText);
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id(SWORD)) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                "虹環の誓剣が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        net.minecraft.tags.TagKey<net.minecraft.world.item.Item> knight = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ITEM, AmemaruMod.id("weapons/knight"));
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id(SWORD)).builtInRegistryHolder().is(knight),
                "虹環の誓剣が、ナイトの武器のタグに入っていません");
        UniqueSkillDef skill = UniqueSkills.forItem(AmemaruMod.id(SWORD));
        check(helper, skill != null && "unique_rainbow_rings".equals(skill.skill().fx())
                        && skill.skill().delivery().type() == DeliveryDef.Type.AROUND && skill.skill().delivery().affects() == Affects.ALLIES
                        && skill.skill().delivery().includeSelf(),
                "虹環の誓剣の固有スキル「十二環の誓い」（まわりの仲間〈自分も〉に）がありません");
        List<EffectDef> effects = skill.skill().effects();
        EffectDef zone = effects.stream().filter(e -> e.type() == EffectDef.Type.ZONE).findFirst().orElse(null);
        check(helper, effects.stream().anyMatch(e -> e.type() == EffectDef.Type.BARRIER)
                        && effects.stream().anyMatch(e -> e.type() == EffectDef.Type.HEAL_PERCENT && Math.abs(e.value("percent", 1) - 12.0) < EPSILON),
                "十二環の誓いに、光の帳と、HPの12%の回復がありません");
        check(helper, zone != null && zone.follow() && Math.abs(zone.value("interval", 1) - 0.8) < EPSILON
                        && Math.round(zone.value("duration", 1) / zone.value("interval", 1)) == 12
                        && zone.nested().stream().anyMatch(e -> e.type() == EffectDef.Type.DAMAGE)
                        && zone.nested().stream().anyMatch(e -> e.type() == EffectDef.Type.TAUNT)
                        && zone.nested().stream().anyMatch(e -> e.type() == EffectDef.Type.BUFF && e.to() == Affects.ALLIES),
                "十二環の誓いに、ついてまわって十二度めぐり、敵を打って引きつけ、仲間を守る陣がありません");
        check(helper, skill.skill().cooldown(1) == 55 && skill.skill().mpCost(1) == 40, "十二環の誓いが、MP40・55秒ではありません");
        int accessories = 0;
        for (GachaRules.Entry entry : banner.pool(4)) {
            AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == FLOOR && def.rarity() == Rarity.LEGENDARY, entry.item() + " が、20階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "20階の祈願の★4のアクセサリーが2つ（分け灯の指輪と手灯のお守り）ではありません：" + accessories);
        AccessoryDef ring = accessory("lamp_share_ring");
        check(helper, ring != null && ring.slot() == AccessorySlot.RING && ring.effects().stream()
                        .anyMatch(e -> e.type() == SpecialEffect.Type.LAMP_SHARE && Math.abs(e.percent() - 3.0) < EPSILON
                                && Math.abs(e.threshold() - 10.0) < EPSILON),
                "分け灯の指輪の効き目が「分け灯（3%・10ブロック）」ではありません");
        AccessoryDef charm = accessory("hand_lamp_charm");
        check(helper, charm != null && charm.slot() == AccessorySlot.CHARM && charm.effects().stream()
                        .anyMatch(e -> e.type() == SpecialEffect.Type.REACH_WARD && Math.abs(e.percent() - 50.0) < EPSILON),
                "手灯のお守りの効き目が「届かぬ手の時間 −50%」ではありません");
        String ringText = Component.translatable("item.amemaru.lamp_share_ring.effect").getString();
        String charmText = Component.translatable("item.amemaru.hand_lamp_charm.effect").getString();
        check(helper, ringText.contains("与えたダメージの3%"), "分け灯の指輪の説明文がありません：" + ringText);
        check(helper, charmText.contains("届かぬ手") && charmText.contains("−50%"), "手灯のお守りの説明文がありません：" + charmText);
        for (String fruit : List.of("crystal_fruit_gold", "crystal_fruit_amber")) {
            check(helper, banner.pool(4).stream().anyMatch(e -> e.item().equals(AmemaruMod.id(fruit))), "20階の祈願の★4に " + fruit + " がありません");
        }
        for (String material : List.of("white_shell_shard", "unravelled_thread", "zero_mask_shard", "core_mote")) {
            check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id(material))),
                    "20階の祈願の★3に、20階の素材（" + material + "）がありません");
        }
        GachaRules.Entry afterglow = banner.pool(3).stream().filter(e -> e.item().equals(AmemaruMod.id("projection_afterglow")))
                .findFirst().orElse(null);
        GachaRules.Entry shell = banner.pool(3).stream().filter(e -> e.item().equals(AmemaruMod.id("white_shell_shard")))
                .findFirst().orElse(null);
        check(helper, afterglow != null && shell != null && afterglow.minCount() == 1 && afterglow.maxCount() == 1
                        && afterglow.weight() < shell.weight(),
                "20階の祈願の★3に、投影の残光（1つ・ほかの素材より出にくく）がありません");
        helper.succeed();
    }

    /**
     * 12月8日：特殊効果「分け灯」（lamp_share。20階の祈願の★5「虹環の誓剣」・★4「分け灯の指輪」）：攻撃が当たると、与えたダメージの
     * 8% だけ、10ブロック以内で HP の割合がいちばん低いほかのプレイヤーが回復する（同じ割合なら近い人。遠い人・「届かぬ手」の人・
     * HP が満ちている人は飛ばす）。分け灯の指輪（3%）は足し合わせる。持っていなければ回復しない。
     */
    @GameTest(template = EMPTY, batch = "world_wish")
    public static void lampShareHeals(GameTestHelper helper) {
        FakePlayer knight = fake(helper, "lamp_knight");
        PlayerData data = setup(knight, 86);
        JobService.setJobForced(knight, data, SkillRegistry.get().job(AmemaruMod.id("knight")));
        LevelService.recompute(knight, data);
        FakePlayer half = ally(helper, "lamp_half", knight, 2.0, 0.5);
        FakePlayer low = ally(helper, "lamp_low", knight, 3.0, 0.3);
        FakePlayer lowFar = ally(helper, "lamp_low_far", knight, 6.0, 0.3);
        FakePlayer far = ally(helper, "lamp_far", knight, 16.0, 0.1);
        FakePlayer unreached = ally(helper, "lamp_unreach", knight, 4.0, 0.2);
        List<ServerPlayer> among = new ArrayList<>(List.of(knight, half, low, lowFar, far, unreached));
        ICurioStacksHandler rings = curios(helper, knight, AccessorySlot.RING);
        MobEffect unreachedState = ModEffects.LOST_UNREACHED.get();
        try {
            clear(rings);
            knight.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(knight, data);
            unreached.addEffect(new MobEffectInstance(unreachedState, 400, 0));
            check(helper, GearEffects.lampShare(knight, data, 100.0, among) == null && Math.abs(ratio(low) - 0.3) < 1.0E-3,
                    "虹環の誓剣を持っていないのに、回復しました");
            knight.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id(SWORD))));
            LevelService.recompute(knight, data);
            // HP の割合がいちばん低い人（同じ割合なら近い人。遠い人と「届かぬ手」の人は飛ばす）が、与えたダメージの 8%（100 → 8）
            double before = hp(low);
            ServerPlayer healed = GearEffects.lampShare(knight, data, 100.0, among);
            check(helper, healed == low, "HP の割合がいちばん低い、近いほかのプレイヤーが回復していません：" + (healed == null ? "なし"
                    : healed.getGameProfile().getName()));
            check(helper, Math.abs(hp(low) - before - 8.0) < 1.0E-3, "与えたダメージの8%だけ回復していません：" + (hp(low) - before));
            check(helper, Math.abs(ratio(far) - 0.1) < 1.0E-3 && Math.abs(ratio(unreached) - 0.2) < 1.0E-3
                            && Math.abs(ratio(lowFar) - 0.3) < 1.0E-3 && Math.abs(ratio(half) - 0.5) < 1.0E-3,
                    "回復したのは、ひとりだけではありません（遠い人・「届かぬ手」の人・同じ割合の遠い人・割合の高い人）");
            // 分け灯の指輪（3%）は足し合わせる（11%：100 → 11）
            ItemStack ringStack = new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("lamp_share_ring")));
            AccessoryDef def = accessory("lamp_share_ring");
            check(helper, def != null, "分け灯の指輪の定義がありません");
            AccessoryRoller.roll(ringStack, def, AccessoryRules.current(), RandomSource.create(20L), false, null, 1);
            rings.getStacks().setStackInSlot(0, ringStack);
            LevelService.recompute(knight, data);
            setRatio(low, 0.3);
            setRatio(lowFar, 0.3);
            before = hp(low);
            GearEffects.lampShare(knight, data, 100.0, among);
            check(helper, Math.abs(hp(low) - before - 11.0) < 1.0E-3, "分け灯の指輪で、回復が11%になりません：" + (hp(low) - before));
            // 満ちている人は飛ばす（みな満ちていれば、だれも回復しない）
            for (ServerPlayer p : List.of(half, low, lowFar, far, unreached)) {
                setRatio(p, 1.0);
            }
            check(helper, GearEffects.lampShare(knight, data, 100.0, among) == null, "HP が満ちている人を回復しました");
        } finally {
            clear(rings);
            knight.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            LevelService.recompute(knight, data);
            unreached.removeEffect(unreachedState);
        }
        helper.succeed();
    }

    /**
     * 12月8日：特殊効果「届かぬ手よけ」（reach_ward。20階の祈願の★4「手灯のお守り」）：ロスト状態「届かぬ手」の時間 −50%（ロスト耐性の
     * あとにかける）。ほかのロスト状態（断線）には効かない。外すと戻る。
     */
    @GameTest(template = EMPTY, batch = "world_wish")
    public static void handLampReach(GameTestHelper helper) {
        FakePlayer player = fake(helper, "hand_lamp");
        PlayerData data = setup(player, 80);
        ICurioStacksHandler charms = curios(helper, player, AccessorySlot.CHARM);
        MobEffect unreached = ModEffects.LOST_UNREACHED.get();
        MobEffect sever = ModEffects.LOST_SEVER.get();
        try {
            clear(charms);
            LevelService.recompute(player, data);
            player.removeEffect(unreached);
            player.removeEffect(sever);
            check(helper, GearEffects.reachWard(player) == 0.0, "お守りなしで、届かぬ手よけが効いています");
            LostService.inflict(player, unreached, 200);
            LostService.inflict(player, sever, 200);
            MobEffectInstance plainReach = player.getEffect(unreached);
            MobEffectInstance plainSever = player.getEffect(sever);
            check(helper, plainReach != null && plainSever != null, "届かぬ手・断線になりません");
            int reachBefore = plainReach.getDuration();
            int severBefore = plainSever.getDuration();
            player.removeEffect(unreached);
            player.removeEffect(sever);
            ItemStack lamp = new ItemStack(ForgeRegistries.ITEMS.getValue(AmemaruMod.id("hand_lamp_charm")));
            AccessoryDef def = accessory("hand_lamp_charm");
            check(helper, def != null, "手灯のお守りの定義がありません");
            AccessoryRoller.roll(lamp, def, AccessoryRules.current(), RandomSource.create(20L), false, null, 1);
            charms.getStacks().setStackInSlot(0, lamp);
            LevelService.recompute(player, data);
            check(helper, Math.abs(GearEffects.reachWard(player) - 50.0) < EPSILON,
                    "手灯のお守りで、届かぬ手よけが50%になりません：" + GearEffects.reachWard(player));
            LostService.inflict(player, unreached, 200);
            LostService.inflict(player, sever, 200);
            MobEffectInstance warded = player.getEffect(unreached);
            MobEffectInstance wardedSever = player.getEffect(sever);
            check(helper, warded != null && Math.abs(warded.getDuration() - reachBefore * 0.5) <= 1.0,
                    "手灯のお守りで、届かぬ手の時間が半分になりません：" + reachBefore + " → " + (warded == null ? -1 : warded.getDuration()));
            check(helper, wardedSever != null && wardedSever.getDuration() == severBefore,
                    "手灯のお守りが、断線の時間まで変えています：" + severBefore + " → " + (wardedSever == null ? -1 : wardedSever.getDuration()));
            // 外すと戻る
            charms.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            LevelService.recompute(player, data);
            player.removeEffect(unreached);
            LostService.inflict(player, unreached, 200);
            MobEffectInstance again = player.getEffect(unreached);
            check(helper, again != null && again.getDuration() == reachBefore, "お守りを外しても、届かぬ手が短いままです");
        } finally {
            clear(charms);
            LevelService.recompute(player, data);
            player.removeEffect(unreached);
            player.removeEffect(sever);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    @Nullable
    private static SpecialEffect effect(List<SpecialEffect> effects, SpecialEffect.Type type) {
        return effects.stream().filter(e -> e.type() == type).findFirst().orElse(null);
    }

    @Nullable
    private static AccessoryDef accessory(String path) {
        return AccessoryDefs.all().get(AmemaruMod.id(path));
    }

    private static ICurioStacksHandler curios(GameTestHelper helper, ServerPlayer player, AccessorySlot slot) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        ICurioStacksHandler stacks = handler.getCurios().get(slot.curiosId());
        check(helper, stacks != null, slot.curiosId() + " の枠がありません");
        return stacks;
    }

    private static void clear(ICurioStacksHandler stacks) {
        for (int i = 0; i < stacks.getStacks().getSlots(); i++) {
            stacks.getStacks().setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    /** 持ち主から +x へ {@code dx} ブロックの所に、HP の割合 {@code ratio} のほかのプレイヤー。 */
    private static FakePlayer ally(GameTestHelper helper, String name, ServerPlayer owner, double dx, double ratio) {
        FakePlayer ally = fake(helper, name);
        setup(ally, 80);
        ally.setPos(owner.getX() + dx, owner.getY(), owner.getZ());
        setRatio(ally, ratio);
        return ally;
    }

    private static void setRatio(ServerPlayer player, double ratio) {
        PlayerDataCapability.get(player).ifPresent(d -> d.setHp(d.getStats().maxHp() * ratio));
    }

    private static double hp(ServerPlayer player) {
        return PlayerDataCapability.get(player).map(PlayerData::getHp).orElse(-1.0);
    }

    private static double ratio(ServerPlayer player) {
        return PlayerDataCapability.get(player).map(d -> d.getHp() / d.getStats().maxHp()).orElse(-1.0);
    }

    private static PlayerData setup(ServerPlayer player, int level) {
        PlayerData data = PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
        LevelService.setLevel(player, data, level);
        LevelService.recompute(player, data);
        data.setHp(data.getStats().maxHp());
        return data;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amw_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f20-wish:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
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
