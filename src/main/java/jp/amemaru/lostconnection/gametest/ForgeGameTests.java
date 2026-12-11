package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.Forgeheart;
import jp.amemaru.lostconnection.enemy.forge.AutoHammer;
import jp.amemaru.lostconnection.enemy.forge.ForgeHound;
import jp.amemaru.lostconnection.enemy.forge.MoldKnight;
import jp.amemaru.lostconnection.enemy.forge.MoltenSlime;
import jp.amemaru.lostconnection.enemy.forge.SparkSprite;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.RecordDefs;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.forge.CoolantFlask;
import jp.amemaru.lostconnection.tower.forge.ForgeBlocks;
import jp.amemaru.lostconnection.tower.forge.ForgeService;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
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
 * 12階「溶岩の工房」（12月1日。Phase 8 その11）：階の定義（熱・双つの炉・封印）、拍の数え方と、ふたりで打つ・ひとりで打つ鍵、
 * 運搬帯と冷却材の瓶、敵（自動槌・溶鉄スライム・鋳型の騎士・火花の精・炉の番犬）、ボス（燃える鎧・双打・段階）、物語と素材。
 * 12月1日：12階のアクセサリーと、拍の幅を広げるお守り・12階の祈願。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ForgeGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final double EPSILON = 1.0E-6;

    private ForgeGameTests() {
    }

    /** 12階の定義：第3章・熱い所と冷える所・双つの炉（封印に要るのは西と東・大扉は二つの鍵）・結びの炉の残響・名のある魔物・ボスの場所。 */
    @GameTest(template = EMPTY)
    public static void floor12Layout(GameTestHelper helper) {
        FloorDef def = FloorDefs.byNumber(12);
        check(helper, def != null && def.chapter() == 3 && "溶岩の工房".equals(def.name()), "12階の定義がないか、第3章の溶岩の工房ではありません");
        FloorFeatures fx = def.features();
        check(helper, fx.heat() != null && fx.heat().zones().size() == 7 && fx.heat().cool().size() == 5, "12階の熱い所・冷える所の数が違います");
        check(helper, fx.requires(FloorFeatures.SEAL_FORGE) && fx.requires(FloorFeatures.SEAL_GUARDIANS), "12階の封印の条件が、炉と名のある魔物ではありません");
        FloorFeatures.Forge forge = fx.forge();
        check(helper, forge != null && forge.furnaces().size() == 4 && forge.beats() == 8, "双つの炉の定義（4つの炉・8拍）がありません");
        check(helper, forge.required().size() == 2 && "west".equals(forge.required().get(0).id()) && "east".equals(forge.required().get(1).id()),
                "封印に要る炉が、西の炉と東の炉ではありません");
        check(helper, forge.gates().size() == 1 && forge.gates().get(0).needs().equals(List.of("west", "east")),
                "結びの炉の間の大扉が、西と東の鍵で開くようになっていません");
        FloorFeatures.Furnace bond = forge.furnace("bond");
        check(helper, bond != null && !bond.required() && "emil".equals(bond.story()) && bond.echo() != null
                && AmemaruMod.id("echo_emil").equals(bond.echo().npc()), "結びの炉（物語の印 emil・エミルの残響）がありません");
        check(helper, forge.furnace("practice") != null && forge.furnace("practice").door() != null, "練習の炉と、物置の戸がありません");
        check(helper, def.bossRoom() != null && AmemaruMod.id("forgeheart").equals(def.bossRoom().boss()), "12階のボスが、炉心の巨人ではありません");
        check(helper, fx.bossMarks("tanks").size() == 4 && fx.bossMarks("valves").size() == 2 && fx.bossMarks("furnaces").size() == 2
                && fx.bossMarks("anvil").size() == 1, "大金床の間のタンク4つ・弁2つ・炉2つ・大金床がそろっていません");
        check(helper, jp.amemaru.lostconnection.tower.TowerService.namedGuardians(def).size() == 2, "12階の名のある魔物が2体ではありません");
        check(helper, fx.environment() != null && "embers".equals(fx.environment().weather()), "12階の天気が火の粉ではありません");
        check(helper, fx.route().tablets().size() == 6 && fx.route().chases().size() == 1 && fx.route().defenses().size() == 1,
                "12階の石板6つ・追跡のできごと・防衛のできごとがそろっていません");
        helper.succeed();
    }

    /** 拍の数え方：拍の前は window、後ろは window+late。生産職は広い。拍0から数え、次の拍の手前で切りかわる。 */
    @GameTest(template = EMPTY)
    public static void forgeBeats(GameTestHelper helper) {
        FloorFeatures.Forge forge = FloorDefs.byNumber(12).features().forge();
        int tempo = ForgeService.tempoTicks(forge);
        int early = ForgeService.earlyTicks(forge, false);
        int late = ForgeService.lateTicks(forge, false);
        check(helper, tempo == 16 && early == 3 && late == 6, "拍の間・幅が 16・3・6 tick ではありません：" + tempo + " " + early + " " + late);
        check(helper, ForgeService.earlyTicks(forge, true) > early && ForgeService.lateTicks(forge, true) > late, "生産職の拍の幅が広くなりません");
        check(helper, ForgeService.beatAt(100, 100, tempo, early).equals(new ForgeService.Beat(0, 0)), "拍0がおかしい");
        check(helper, ForgeService.beatAt(100, 106, tempo, early).within(early, late), "拍の6 tick 後が、幅の中ではありません");
        check(helper, !ForgeService.beatAt(100, 107, tempo, early).within(early, late), "拍の7 tick 後が、幅の中になっています");
        ForgeService.Beat before = ForgeService.beatAt(100, 113, tempo, early);
        check(helper, before.index() == 1 && before.offset() == -3 && before.within(early, late), "次の拍の3 tick 前が、次の拍の幅に入りません：" + before);
        check(helper, !ForgeService.beatAt(100, 112, tempo, early).within(early, late), "拍と拍のあいだが、幅の中になっています");
        helper.succeed();
    }

    /** ふたりで打つ：同じ拍にふいごと金床（別の人）でそろう。同じ人が両方を打ってもそろわない。外すと1つ冷める。8拍で鍛え上がる。 */
    @GameTest(template = EMPTY, batch = "forge_rules")
    public static void forgeDuoAndSolo(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FloorDef def = FloorDefs.byNumber(12);
        FloorFeatures.Forge forge = def.features().forge();
        int tempo = ForgeService.tempoTicks(forge);
        FakePlayer a = fake(helper, "forge_a");
        FakePlayer b = fake(helper, "forge_b");
        ForgeService.resetSessions();
        ForgeService.onDayChanged(server);
        try {
            ForgeService.testSolo(false);
            long t = helper.getLevel().getGameTime() + 1000;
            // 同じ人がふいごと金床を打っても、そろわない
            ForgeService.hit(a, 12, "west", false, t);
            ForgeService.hit(a, 12, "west", true, t + 1);
            check(helper, ForgeService.progress(12, "west") == 0, "同じ人のふいごと金床で、拍がそろいました");
            // 別の人：拍1でそろう
            ForgeService.hit(a, 12, "west", false, t + tempo);
            ForgeService.hit(b, 12, "west", true, t + tempo + 2);
            check(helper, ForgeService.progress(12, "west") == 1, "別の人のふいごと金床で、拍がそろいません");
            // 金床だけの拍はそろわない。拍の外は外れ
            ForgeService.hit(b, 12, "west", true, t + 2L * tempo);
            check(helper, ForgeService.progress(12, "west") == 1, "金床だけで、拍がそろいました");
            ForgeService.hit(b, 12, "west", true, t + 2L * tempo + tempo / 2);
            check(helper, ForgeService.progress(12, "west") == 0, "拍の外で打っても、外れになりません");
            for (int k = 3; k < 3 + forge.beats(); k++) {
                ForgeService.hit(a, 12, "west", false, t + (long) k * tempo - 1);
                ForgeService.hit(b, 12, "west", true, t + (long) k * tempo + 3);
            }
            check(helper, ForgeService.forged(server, 12, "west"), "8拍そろっても、西の炉の鍵が鍛え上がりません");
            check(helper, !ForgeService.allOpen(server, def) && ForgeService.count(server, def)[0] == 1, "西の鍵だけで、大扉が開きました");
            // ひとり：ふいごはひとりでに動き、金床だけでそろう
            ForgeService.testSolo(true);
            long s = t + 40L * tempo;
            ForgeService.hit(a, 12, "east", false, s);
            check(helper, ForgeService.progress(12, "east") == 0, "ひとりのとき、ふいごを打っただけで拍がそろいました");
            for (int k = 0; k < forge.beats(); k++) {
                ForgeService.hit(a, 12, "east", true, s + (long) k * tempo);
            }
            check(helper, ForgeService.forged(server, 12, "east") && ForgeService.allOpen(server, def)
                    && ForgeService.forgedBits(server, def) == 3, "ひとりで金床を打っても、東の鍵が鍛え上がらないか、大扉が開きません");
            ForgeService.onDayChanged(server);
            check(helper, !ForgeService.allOpen(server, def), "進行日が変わっても、鍵が冷めません");
        } finally {
            ForgeService.testSolo(null);
            ForgeService.resetSessions();
            ForgeService.onDayChanged(server);
        }
        helper.succeed();
    }

    /** 運搬帯は、落ちている品を向きへ運ぶ（ボスと自動槌は運ばない）。冷却材の瓶は、溶鉄スライムを固め、火花の精を消す。 */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void conveyorAndCoolant(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        check(helper, ForgeRegistries.BLOCKS.containsKey(AmemaruMod.id("conveyor_belt")) && ModBlocks.COOLANT_TANK.get() != null
                && ModBlocks.COOLANT_VALVE.get() != null && ModBlocks.FORGE_BELLOWS.get() != null && ModBlocks.FORGE_ANVIL.get() != null,
                "12階のブロックがありません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.2, 1.5));
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.IRON_INGOT));
        item.setDeltaMovement(Vec3.ZERO);
        check(helper, ForgeBlocks.ConveyorBelt.carries(item), "運搬帯が、落ちている品を運びません");
        ForgeBlocks.ConveyorBelt.push(Direction.NORTH, item);
        check(helper, item.getDeltaMovement().z < -0.05 && Math.abs(item.getDeltaMovement().x) < EPSILON, "運搬帯が、北へ運びません：" + item.getDeltaMovement());
        for (int i = 0; i < 10; i++) {
            ForgeBlocks.ConveyorBelt.push(Direction.NORTH, item);
        }
        check(helper, item.getDeltaMovement().z >= -ForgeBlocks.BELT_SPEED - EPSILON, "運搬帯の速さが、決まりより速くなります");
        Forgeheart boss = ModEntities.FORGEHEART.get().create(level);
        AutoHammer hammer = ModEntities.AUTO_HAMMER.get().create(level);
        check(helper, boss != null && hammer != null && !ForgeBlocks.ConveyorBelt.carries(boss) && !ForgeBlocks.ConveyorBelt.carries(hammer),
                "運搬帯が、ボスか自動槌を運びます");
        FakePlayer player = fake(helper, "coolant_p");
        MoltenSlime slime = spawn(helper, ModEntities.MOLTEN_SLIME.get().create(level), new Vec3(0.5, 1.0, 0.5));
        SparkSprite sprite = spawn(helper, ModEntities.SPARK_SPRITE.get().create(level), new Vec3(2.5, 1.5, 0.5));
        helper.runAfterDelay(2, () -> {
            check(helper, !slime.hardened(), "溶鉄スライムが、はじめから固まっています");
            CoolantFlask.splash(level, helper.absoluteVec(new Vec3(1.5, 1.0, 0.5)), player, null);
            check(helper, slime.hardened() && slime.damageTakenMultiplier(player) > 1.0, "冷却材の瓶で、溶鉄スライムが固まりません");
        });
        helper.runAfterDelay(4, () -> {
            check(helper, !sprite.isAlive(), "冷却材の瓶で、火花の精が消えません");
            slime.discard();
            helper.succeed();
        });
    }

    /** 自動槌は打った直後だけ弱い。鋳型の騎士は初めて倒れると鋳型に戻り、騎士長は騎士を鋳出す。溶鉄スライムは分かれる。番犬は遠吠え。 */
    @GameTest(template = EMPTY, timeoutTicks = 80)
    public static void forgeEnemies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "forge_e");
        AutoHammer hammer = spawn(helper, ModEntities.AUTO_HAMMER.get().create(level), new Vec3(0.5, 1.0, 0.5));
        MoldKnight knight = spawn(helper, ModEntities.MOLD_KNIGHT.get().create(level), new Vec3(2.5, 1.0, 0.5));
        MoldKnight captain = spawn(helper, ModEntities.MOLD_KNIGHT.get().create(level), new Vec3(2.5, 1.0, 2.5));
        MoltenSlime slime = spawn(helper, ModEntities.MOLTEN_SLIME.get().create(level), new Vec3(0.5, 1.0, 2.5));
        ForgeHound hound = spawn(helper, ModEntities.FORGE_HOUND.get().create(level), new Vec3(1.5, 1.0, 4.5));
        ForgeHound alpha = spawn(helper, ModEntities.FORGE_HOUND.get().create(level), new Vec3(2.5, 1.0, 4.5));
        captain.setVariant(AmemaruMod.id("mold_knight_captain"));
        alpha.setVariant(AmemaruMod.id("forge_hound_alpha"));
        helper.runAfterDelay(2, () -> {
            EnemyDef def = hammer.def();
            check(helper, def != null && def.floor() == 12, "自動槌の定義がないか、12階ではありません");
            check(helper, !hammer.open() && Math.abs(hammer.damageTakenMultiplier(player) - def.behavior("closed_taken", 0.6)) < EPSILON,
                    "打つ前の自動槌が、硬くありません");
            hammer.startCooldown("slam", 40);
            check(helper, hammer.open() && Math.abs(hammer.damageTakenMultiplier(player) - def.behavior("open_taken", 1.6)) < EPSILON,
                    "打った直後の自動槌が、弱くなりません");
            // 鋳型の騎士：倒れると鋳型に戻る（盾は正面だけ）
            check(helper, !knight.captain() && captain.captain(), "鋳型の騎士長だけが、騎士を鋳出すようになっていません");
            knight.die(level.damageSources().playerAttack(player));
            check(helper, knight.isAlive() && knight.inMold() && knight.moldTicks() > 0, "鋳型の騎士が、初めて倒れても鋳型に戻りません");
            check(helper, captain.startSummon(), "鋳型の騎士長が、騎士を鋳出す構えに入りません");
            check(helper, captain.landSummon() == 2, "鋳型の騎士長が、騎士を2体鋳出しません");
            List<MoldKnight> cast = level.getEntitiesOfClass(MoldKnight.class, new AABB(captain.blockPosition()).inflate(6.0),
                    k -> MoldKnight.CAST.equals(k.variantId()));
            check(helper, cast.size() == 2, "鋳出された騎士が2体ではありません：" + cast.size());
            cast.forEach(net.minecraft.world.entity.Entity::discard);
            // 溶鉄スライム：倒れると小さな溶鉄スライムに分かれる
            slime.die(level.damageSources().playerAttack(player));
            // 炉の番犬：遠吠えで、まわりの番犬が速くなる。灼牙の番犬は炎の息
            check(helper, hound.howl(level) >= 2 && alpha.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED),
                    "遠吠えで、まわりの番犬が速くなりません");
            check(helper, !hound.alpha() && alpha.alpha() && alpha.startBreath(player) && alpha.breathing(), "灼牙の番犬の炎の息が始まりません");
            alpha.landBreath();
            check(helper, !alpha.breathing(), "炎の息が終わりません");
        });
        helper.runAfterDelay(4, () -> {
            List<MoltenSlime> small = level.getEntitiesOfClass(MoltenSlime.class, new AABB(slime.blockPosition()).inflate(4.0),
                    s -> MoltenSlime.SMALL.equals(s.variantId()));
            check(helper, small.size() == 2, "溶鉄スライムが、小さな2つに分かれません：" + small.size());
            small.forEach(net.minecraft.world.entity.Entity::discard);
            for (net.minecraft.world.entity.Entity e : List.of(hammer, knight, captain, hound, alpha)) {
                e.discard();
            }
            helper.succeed();
        });
    }

    /**
     * ボス：技がそろい、燃える鎧が4つ（熱い間はほとんど通らない）。冷却材で4つ冷やすと炉心が開き、双打（ひとりは同じ人の2回）で
     * ひびが入って多く受ける。段階は70%・40%で、第2段階に入るとタンクが空になる（弁で満たす）。
     */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void forgeheartPlatesAndTwin(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnemyDef def = EnemyDefs.forType(ModEntities.FORGEHEART.get());
        check(helper, def != null && def.floor() == 12 && def.pity() && !def.raid(), "炉心の巨人の定義がないか、12階のボスになっていません");
        for (String name : Forgeheart.SKILLS) {
            check(helper, def.skills().containsKey(name), "炉心の巨人の技「" + name + "」の定義がありません");
        }
        check(helper, def.skills().containsKey("plates") && def.skills().containsKey("valves") && def.skills().containsKey("volley")
                && def.skills().containsKey("nova"), "燃える鎧・冷却の弁か、全員を狙う技の定義がありません");
        Forgeheart boss = spawn(helper, ModEntities.FORGEHEART.get().create(level), new Vec3(1.5, 1.0, 1.5));
        FakePlayer player = fake(helper, "heart_p");
        helper.runAfterDelay(2, () -> {
            EnemyDef.Skill plates = def.skill("plates", 0, 0, 0, 0);
            check(helper, boss.hotPlates() == 4 && boss.boneToggles().getOrDefault("hot_arm_l", false)
                    && boss.boneToggles().getOrDefault("core_door", false), "はじめの燃える鎧が4つではないか、胸の扉が閉じていません");
            double hot = Math.max(0.1, 1.0 - plates.param("plate_taken", 0.2) * 4);
            check(helper, Math.abs(boss.damageTakenMultiplier(player) - hot) < EPSILON, "燃える鎧4つの受けるダメージが " + hot + " 倍になりません");
            for (int i = 0; i < 3; i++) {
                boss.onCoolant(boss.position().add(0.0, boss.getBbHeight() * 0.6, 0.0), null, true);
            }
            check(helper, boss.hotPlates() == 1 && !boss.coreOpen() && boss.cooledTotal() == 3, "冷却材3本で、鎧が1つにならないか、炉心が開きました");
            boss.onCoolant(boss.position(), null, true);
            check(helper, boss.hotPlates() == 0 && boss.coreOpen() && boss.boneToggles().getOrDefault("core_glow", false)
                    && !boss.boneToggles().getOrDefault("core_door", true), "4つ冷やしても、胸の扉が開かないか、炉心が光りません");
            check(helper, boss.damageTakenMultiplier(player) >= plates.param("open_taken", 1.0) - EPSILON, "開いた炉心のダメージが通りません");
            long now = level.getGameTime();
            boss.coreHit(level, player, now);
            check(helper, boss.coreOpen() && !boss.cracked(), "1回打っただけで、炉心が割れました");
            boss.coreHit(level, player, now + 5);
            check(helper, boss.cracked() && !boss.coreOpen() && boss.twinTotal() == 1, "ひとりで2回打っても、双打で炉心にひびが入りません");
            check(helper, boss.damageTakenMultiplier(player) > 1.0 + EPSILON, "ひびの入った炉心で、受けるダメージが増えません");
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.69);
        });
        helper.runAfterDelay(4, () -> {
            check(helper, boss.phase() == 2 && boss.tanksDrained() && !boss.cracked() && boss.hotPlates() == 4,
                    "HP69%で、第2段階に入らないか、タンクが空にならないか、鎧がまた燃えません：" + boss.phase());
            boss.setEnemyHp(boss.getEnemyMaxHp() * 0.39);
        });
        helper.runAfterDelay(6, () -> {
            check(helper, boss.phase() == 3, "HP39%で、第3段階になりません：" + boss.phase());
            check(helper, boss.testOpen() && boss.coreOpen() && boss.testTwin(), "管理者の確かめ（冷やす・双打）が動きません");
            boss.discard();
            helper.succeed();
        });
    }

    /**
     * 12月5日：ボスが第2段階でタンクを空にしたあと、その前に瓶を汲んでいたタンクが、ひとりでに満ちない（冷却の弁で満たすまで空）。
     * 前は、汲んだときの「20秒で1つ満ちる」の予約が残っていて、弁を使わなくても満ちていった。
     */
    @GameTest(template = EMPTY)
    public static void drainedTankDoesNotRefillByItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        net.minecraft.core.BlockPos rel = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(rel, ModBlocks.COOLANT_TANK.get().defaultBlockState().setValue(ForgeBlocks.CHARGES, 3));
        net.minecraft.core.BlockPos pos = helper.absolutePos(rel);
        FakePlayer player = fake(helper, "tank_drain");
        check(helper, ForgeBlocks.CoolantTank.draw(level, pos, level.getBlockState(pos), player)
                && ForgeBlocks.CoolantTank.refillPending(level, pos), "瓶を汲んでも、満ちる予約が入りません");
        ForgeBlocks.CoolantTank.setCharges(level, pos, 0);
        check(helper, level.getBlockState(pos).getValue(ForgeBlocks.CHARGES) == 0
                && !ForgeBlocks.CoolantTank.refillPending(level, pos), "ボスが空にしたタンクに、ひとりでに満ちる予約が残っています");
        ForgeBlocks.CoolantTank.setCharges(level, pos, 3);
        check(helper, level.getBlockState(pos).getValue(ForgeBlocks.CHARGES) == 3, "弁で満たしても、タンクが満ちません");
        helper.succeed();
    }

    /** 物語・会話・クエスト・記録・素材・エミルの残響・曲。 */
    @GameTest(template = EMPTY)
    public static void floor12StoryAndItems(GameTestHelper helper) {
        for (String id : List.of("enter", "bond", "meet", "emil", "reunion", "first_kill", "white", "arena")) {
            check(helper, StoryEventManager.get(AmemaruMod.id("floor12/" + id)) != null, "12階のストーリーイベント「" + id + "」がありません");
        }
        for (String id : List.of("doran/emil_hammer", "doran/twin_strike_wait", "echo_emil/murmur")) {
            check(helper, DialogueDefs.get(AmemaruMod.id(id)) != null, "12日目の会話「" + id + "」がありません");
        }
        check(helper, QuestDefs.get(AmemaruMod.id("emil_hammer")) != null && QuestDefs.get(AmemaruMod.id("doran_twin_strike")) != null,
                "クエスト「エミルの金槌」「二人打ち」がありません");
        NpcDef echo = NpcDefs.get(AmemaruMod.id("echo_emil"));
        check(helper, echo != null && echo.home() == null && echo.model() != null, "エミルの残響（街に立たない・立体のモデル）がありません");
        check(helper, RecordDefs.get(AmemaruMod.id("f12_forgemaster")) != null && RecordDefs.get(AmemaruMod.id("f12_forgemaster")).floor() == 12,
                "古代記録「工房長の手記」がありません");
        FloorDef def = FloorDefs.byNumber(12);
        boolean tablet = false;
        for (FloorDef.Tablet t : def.features().route().tablets()) {
            tablet |= "工房長の手記".equals(t.title());
        }
        check(helper, tablet, "工房長の書斎に、工房長の手記の石板がありません");
        check(helper, ForgeRegistries.SOUND_EVENTS.containsKey(AmemaruMod.id("music.boss.forgeheart")), "炉心の巨人の曲がありません");
        for (String item : List.of("forged_ingot", "hammer_pin", "molten_drop", "mold_shard", "spark_ember", "hound_fang", "coolant_gel",
                "forge_heart_shard", "emil_hammer", "coolant_flask")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(item)), "12階の品「" + item + "」がありません");
        }
        for (String egg : List.of("auto_hammer", "molten_slime", "mold_knight", "spark_sprite", "forge_hound", "forgeheart")) {
            check(helper, ForgeRegistries.ITEMS.containsKey(AmemaruMod.id(egg + "_spawn_egg")), egg + " のスポーンエッグがありません");
        }
        helper.succeed();
    }

    /** エミルの残響：近くに人がいれば結びの炉のそばに置かれ、炉を鍛え上げるとしばらく消える（置く・消すの道具）。 */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void emilEcho(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorFeatures.Echo echo = FloorDefs.byNumber(12).features().forge().furnace("bond").echo();
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        jp.amemaru.lostconnection.npc.NpcEntity npc = ForgeService.spawnEcho(level, at, echo);
        check(helper, npc != null && echo.npc().equals(npc.npcId()) && Math.abs(npc.getYRot() - echo.yaw()) < 0.5F,
                "エミルの残響を置けません");
        helper.runAfterDelay(2, () -> {
            check(helper, npc.isAlive() && !npc.hurt(level.damageSources().generic(), 100.0F), "エミルの残響が傷つきます");
            npc.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- 12階のアクセサリー（12月1日）

    /**
     * 12階のアクセサリー：作る6つ（第3世代・台座布を使う。鋳型の留め具は留め具の枠）・名のある魔物のレアのお守り2つ（5%）・
     * 選ぶ宝箱（道具箱）と奥の宝箱に12階の品。
     */
    @GameTest(template = EMPTY)
    public static void floor12Accessories(GameTestHelper helper) {
        int floor12 = 0;
        for (net.minecraft.world.item.Item item : ForgeRegistries.ITEMS.getValues()) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = jp.amemaru.lostconnection.accessory.AccessoryDefs.get(item);
            if (def != null && def.floor() == 12) {
                floor12++;
            }
        }
        // 12月1日：12階の祈願の★4（ガチャ限のアクセサリー2つ）で10
        check(helper, floor12 == 10, "12階のアクセサリーが10（作る6つ・レアのお守り2つ・祈願の2つ）ではありません：" + floor12);
        jp.amemaru.lostconnection.accessory.AccessoryDef clappers = accessory("cast_iron_clappers");
        check(helper, clappers != null && clappers.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && clappers.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.FORGE_RHYTHM
                                && Math.abs(e.percent() - 60.0) < EPSILON),
                "鋳鉄の拍子木の効き目が「双つの炉の拍の幅 +60%」ではありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef collar = accessory("searing_fang_collar");
        check(helper, collar != null && collar.rarity() == jp.amemaru.lostconnection.equipment.Rarity.RARE && collar.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.MOVE_SPEED
                                && Math.abs(e.percent() - 6.0) < EPSILON),
                "灼牙の首輪の効き目が「移動の速さ +6%」ではありません");
        String[][] named = {{"mold_knight_captain", "cast_iron_clappers"}, {"forge_hound_alpha", "searing_fang_collar"}};
        for (String[] pair : named) {
            EnemyDef def = EnemyDefs.get(AmemaruMod.id(pair[0]));
            check(helper, def != null && def.rare().stream()
                            .anyMatch(r -> r.item().getPath().equals(pair[1]) && Math.abs(r.chance() - 5.0) < EPSILON),
                    pair[0] + "（名のある魔物）が、レアのお守り " + pair[1] + " を5%で落としません");
        }
        List<jp.amemaru.lostconnection.workshop.WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager()
                .getAllRecipesFor(jp.amemaru.lostconnection.workshop.ModRecipes.WORKSHOP_TYPE.get());
        String[] crafted = {"forged_iron_battle_ring", "forged_iron_wisdom_ring", "twin_hammer_necklace", "coolant_bracelet",
                "bellows_charm", "mold_clasp"};
        for (String name : crafted) {
            check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name)), name + " のレシピがありません");
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(name);
            check(helper, def != null && def.floor() == 12 && def.generation() == 3
                            && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNCOMMON,
                    name + " が、12階（第3世代）のアンコモンのアクセサリーではありません");
        }
        jp.amemaru.lostconnection.accessory.AccessoryDef clasp = accessory("mold_clasp");
        check(helper, clasp != null && clasp.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CLASP,
                "鋳型の留め具が、留め具の枠のアクセサリーではありません");
        for (String table : new String[]{"chests/floor12_choice_tools", "chests/floor12_deep"}) {
            String text = resourceText(helper, AmemaruMod.id("loot_tables/" + table + ".json"));
            check(helper, text.contains("amemaru:twin_hammer_necklace") && text.contains("amemaru:mold_clasp"),
                    table + " に12階のアクセサリーが入っていません");
        }
        helper.succeed();
    }

    /**
     * 鋳鉄の拍子木（双つの炉の拍の幅 +60%）：拍の前の幅が 3 → 5 tick、後ろが 6 → 8 tick になり、ふつうなら外れの
     * 「拍の7 tick あと」の金床がそろう。外すと、もとの幅に戻る。
     */
    @GameTest(template = EMPTY, batch = "forge_rhythm")
    public static void forgeRhythmCharm(GameTestHelper helper) {
        FakePlayer player = fake(helper, "rhythm");
        FloorFeatures.Forge forge = FloorDefs.byNumber(12).features().forge();
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler charm =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM.curiosId());
        check(helper, charm != null, "お守りの枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("cast_iron_clappers");
        check(helper, def != null, "鋳鉄の拍子木の定義がありません");
        MinecraftServer server = helper.getLevel().getServer();
        int tempo = ForgeService.tempoTicks(forge);
        ForgeService.resetSessions();
        ForgeService.onDayChanged(server);
        ForgeService.testSolo(true);
        try {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            check(helper, ForgeService.rhythmBonus(player) < EPSILON, "何も付けていないのに、拍の幅が広がっています");
            ItemStack stack = new ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("cast_iron_clappers").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(12L), false, null, 1);
            charm.getStacks().setStackInSlot(0, stack);
            double bonus = ForgeService.rhythmBonus(player);
            check(helper, Math.abs(bonus - 0.60) < EPSILON, "鋳鉄の拍子木で、拍の幅が +60% になりません：" + bonus);
            check(helper, ForgeService.earlyTicks(forge, false, bonus) == 5 && ForgeService.lateTicks(forge, false, bonus) == 8,
                    "拍子木の拍の幅が、前5・後ろ8 tick ではありません：" + ForgeService.earlyTicks(forge, false, bonus) + " "
                            + ForgeService.lateTicks(forge, false, bonus));
            long t = helper.getLevel().getGameTime() + 2000;
            // ひとり（古い自動のふいご）：金床を打ちはじめる（拍0）→ 拍1の7 tick あと（ふつうは外れ）がそろう
            ForgeService.hit(player, 12, "east", true, t);
            ForgeService.hit(player, 12, "east", true, t + tempo + 7);
            check(helper, ForgeService.progress(12, "east") == 2, "拍子木を持っていても、拍の7 tick あとがそろいません："
                    + ForgeService.progress(12, "east"));
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            ForgeService.hit(player, 12, "east", true, t + 2L * tempo + 7);
            check(helper, ForgeService.progress(12, "east") == 1, "拍子木を外しても、拍の7 tick あとがそろいます："
                    + ForgeService.progress(12, "east"));
        } finally {
            charm.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            ForgeService.testSolo(null);
            ForgeService.resetSessions();
            ForgeService.onDayChanged(server);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 12階の祈願（12月1日）

    /**
     * 12階の祈願「工房の祈願」：祈願札・★5「双炉の拳甲」（モンク・Lv54・いつも上限・本人専用・GeckoLib の豪華な形・
     * 二重の当たりと連携の追撃・固有スキル「結びの双打」（踏みこむ。連携の追撃））・★4（相槌の指輪と水盤のお守り・結晶果）・
     * ★3（12階の素材）。
     */
    @GameTest(template = EMPTY)
    public static void floor12Wish(GameTestHelper helper) {
        jp.amemaru.lostconnection.gacha.GachaRules.Banner banner = jp.amemaru.lostconnection.gacha.GachaRules.current().bannerOfFloor(12);
        check(helper, banner != null && "forge".equals(banner.id()) && banner.token().equals(AmemaruMod.id("wish_tag_forge"))
                && ForgeRegistries.ITEMS.containsKey(banner.token()), "12階の祈願（工房の祈願と祈願札）がありません");
        check(helper, banner.pool(5).size() == 1 && banner.pool(5).get(0).item().equals(AmemaruMod.id("twin_forge_fists")),
                "12階の祈願の★5が、双炉の拳甲ではありません");
        jp.amemaru.lostconnection.equipment.EquipmentDef weapon =
                jp.amemaru.lostconnection.equipment.EquipmentDefs.server().get(AmemaruMod.id("twin_forge_fists"));
        check(helper, weapon != null && weapon.rarity() == jp.amemaru.lostconnection.equipment.Rarity.UNIQUE && weapon.fixed()
                        && weapon.binding() == jp.amemaru.lostconnection.equipment.EquipmentDef.Binding.BOUND
                        && weapon.requiredLevel() == 54 && weapon.jobs().contains(AmemaruMod.id("monk")),
                "双炉の拳甲が、Lv54・モンクの、いつも上限・本人専用のユニーク武器ではありません");
        check(helper, weapon.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.DOUBLE_HIT)
                        && weapon.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LINK_FINISHER
                        && Math.abs(e.percent() - 10.0) < EPSILON),
                "双炉の拳甲の特殊効果が、二重の当たりと連携の追撃 +10% ではありません");
        check(helper, ForgeRegistries.ITEMS.getValue(AmemaruMod.id("twin_forge_fists")) instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                "双炉の拳甲が、GeckoLib で描く武器になっていません（11階からの豪華な形）");
        jp.amemaru.lostconnection.equipment.UniqueSkillDef skill =
                jp.amemaru.lostconnection.equipment.UniqueSkills.forItem(AmemaruMod.id("twin_forge_fists"));
        check(helper, skill != null && "unique_twin_forge".equals(skill.skill().fx())
                        && skill.skill().delivery().type() == jp.amemaru.lostconnection.job.def.DeliveryDef.Type.DASH
                        && skill.skill().link() == jp.amemaru.lostconnection.job.def.LinkType.FINISHER,
                "双炉の拳甲の固有スキル「結びの双打」（踏みこむ・連携の追撃）がありません");
        int accessories = 0;
        for (jp.amemaru.lostconnection.gacha.GachaRules.Entry entry : banner.pool(4)) {
            jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory(entry.item().getPath());
            if (def != null) {
                accessories++;
                check(helper, def.floor() == 12 && def.rarity() == jp.amemaru.lostconnection.equipment.Rarity.LEGENDARY,
                        entry.item() + " が、12階のレジェンダリーではありません");
            }
        }
        check(helper, accessories == 2, "12階の祈願の★4のアクセサリーが2つ（相槌の指輪と水盤のお守り）ではありません：" + accessories);
        jp.amemaru.lostconnection.accessory.AccessoryDef ring = accessory("aizuchi_ring");
        check(helper, ring != null && ring.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.LINK_FINISHER),
                "相槌の指輪に、連携の追撃の効き目がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef basin = accessory("basin_water_charm");
        check(helper, basin != null && basin.effects().stream()
                        .anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.HEAT_RESIST
                                && Math.abs(e.percent() - 25.0) < EPSILON),
                "水盤のお守りの効き目が「熱がたまりにくい 25%」ではありません");
        check(helper, banner.pool(3).stream().anyMatch(e -> e.item().equals(AmemaruMod.id("forged_ingot"))),
                "12階の祈願の★3に、12階の素材（鍛鉄の地金）がありません");
        helper.succeed();
    }

    /** 相槌の指輪（指輪の枠）を着けると、連携の追撃が +6%（1.06倍）になり、外すと戻る。 */
    @GameTest(template = EMPTY)
    public static void aizuchiRingLinkFinisher(GameTestHelper helper) {
        FakePlayer player = fake(helper, "aizuchi");
        top.theillusivec4.curios.api.type.capability.ICuriosItemHandler handler =
                top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        check(helper, handler != null, "Curios の持ち物がありません");
        top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler rings =
                handler.getCurios().get(jp.amemaru.lostconnection.accessory.AccessorySlot.RING.curiosId());
        check(helper, rings != null, "指輪の枠がありません");
        jp.amemaru.lostconnection.accessory.AccessoryDef def = accessory("aizuchi_ring");
        check(helper, def != null, "相槌の指輪の定義がありません");
        try {
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            double before = jp.amemaru.lostconnection.equipment.GearEffects.linkFinisher(player);
            check(helper, Math.abs(before - 1.0) < EPSILON, "何も着けていないのに、連携の追撃が上がっています：" + before);
            ItemStack stack = new ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST.get("aizuchi_ring").get());
            jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, def, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                    net.minecraft.util.RandomSource.create(12L), false, null, 1);
            rings.getStacks().setStackInSlot(0, stack);
            double with = jp.amemaru.lostconnection.equipment.GearEffects.linkFinisher(player);
            check(helper, Math.abs(with - 1.06) < EPSILON, "相槌の指輪で、連携の追撃が1.06倍になりません：" + with);
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
            double after = jp.amemaru.lostconnection.equipment.GearEffects.linkFinisher(player);
            check(helper, Math.abs(after - 1.0) < EPSILON, "相槌の指輪を外しても、連携の追撃が戻りません：" + after);
        } finally {
            rings.getStacks().setStackInSlot(0, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    private static jp.amemaru.lostconnection.accessory.AccessoryDef accessory(String name) {
        net.minecraft.world.item.Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
        return item == null ? null : jp.amemaru.lostconnection.accessory.AccessoryDefs.get(item);
    }

    private static String resourceText(GameTestHelper helper, net.minecraft.resources.ResourceLocation id) {
        try {
            java.util.Optional<net.minecraft.server.packs.resources.Resource> resource =
                    helper.getLevel().getServer().getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                return "";
            }
            try (java.io.InputStream in = resource.get().open()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (java.io.IOException e) {
            return "";
        }
    }

    // ---------------------------------------------------------------- 道具

    private static <T extends net.minecraft.world.entity.Entity> T spawn(GameTestHelper helper, T entity, Vec3 local) {
        check(helper, entity != null, "敵を作れません");
        Vec3 at = helper.absoluteVec(local);
        entity.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amf_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-f12:" + name).getBytes(StandardCharsets.UTF_8));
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
