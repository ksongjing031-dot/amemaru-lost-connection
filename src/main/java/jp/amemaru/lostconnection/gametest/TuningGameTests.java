package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.enemy.boss.AncientGuardian;
import jp.amemaru.lostconnection.enemy.boss.Ordo;
import jp.amemaru.lostconnection.tower.BossEasy;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 12月9日のご要望の調整：雑魚のHP（7割）・ボス戦のかんたんモード（確かめ用）・最終決戦のコマンドの「次にすること」。
 * ローグとモンクの火力は {@code Phase6JobGameTests#monkFistsHitHarder}、後半のボスの大きさは {@code VeldhornGameTests#bossesGrowWithRooms}。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TuningGameTests {
    private static final String EMPTY = "empty3x3x3";

    private TuningGameTests() {
    }

    /**
     * 12月9日のご要望「雑魚モンスターが硬すぎるのでもう少し弱く」：雑魚のHPは、定義のHP × 敵のHPの倍率 × 雑魚のHPの倍率
     * （{@code fieldEnemyHpMultiplier}。はじめは0.7）。名のある魔物（階の守り手）とボスにはかけない。
     */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    public static void fieldEnemiesAreSofter(GameTestHelper helper) {
        check(helper, Math.abs(ServerConfig.FIELD_ENEMY_HP_MULTIPLIER.get() - 0.7) < 1.0E-9,
                "雑魚のHPの倍率のはじめの値が0.7ではありません：" + ServerConfig.FIELD_ENEMY_HP_MULTIPLIER.get());
        double global = ServerConfig.ENEMY_HP_MULTIPLIER.get();
        AmemaruMob field = helper.spawnWithNoFreeWill(ModEntities.TSUNOMOFU.get(), new BlockPos(0, 1, 0));
        AmemaruMob named = ModEntities.TSUNOMOFU.get().create(helper.getLevel());
        AmemaruBoss boss = ModEntities.VELDHORN.get().create(helper.getLevel());
        check(helper, named != null && boss != null, "角もふ・ヴェルドホーンを作れません");
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 2.5));
        named.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        named.setNoAi(true);
        named.setGuardian(1, "tuning_test");
        helper.getLevel().addFreshEntity(named);
        boss.moveTo(at.x, at.y + 6.0, at.z, 0.0F, 0.0F);
        boss.setNoAi(true);
        helper.getLevel().addFreshEntity(boss);
        EnemyDef mobDef = EnemyDefs.forType(ModEntities.TSUNOMOFU.get());
        EnemyDef bossDef = EnemyDefs.forType(ModEntities.VELDHORN.get());
        check(helper, mobDef != null && bossDef != null, "角もふ・ヴェルドホーンの定義がありません");
        helper.runAfterDelay(4, () -> {
            try {
                check(helper, field.isFieldEnemy(mobDef) && !named.isFieldEnemy(mobDef) && !boss.isFieldEnemy(bossDef),
                        "雑魚・名のある魔物・ボスの見分けが違います");
                check(helper, Math.abs(field.getEnemyMaxHp() - mobDef.hp() * global * 0.7) < 0.5,
                        "雑魚のHPが7割になっていません：" + field.getEnemyMaxHp() + "（定義 " + mobDef.hp() + "）");
                check(helper, Math.abs(named.getEnemyMaxHp() - mobDef.hp() * global) < 0.5,
                        "名のある魔物のHPが変わりました：" + named.getEnemyMaxHp() + "（定義 " + mobDef.hp() + "）");
                check(helper, Math.abs(boss.getEnemyMaxHp() - bossDef.hp() * global) < 0.5,
                        "ボスのHPが変わりました：" + boss.getEnemyMaxHp() + "（定義 " + bossDef.hp() + "）");
            } finally {
                field.discard();
                named.discard();
                boss.discard();
            }
            helper.succeed();
        });
    }

    /**
     * 12月9日のご要望「一人ではボスを倒した時のテストができないのでボス戦を簡単に攻略できるようにする」：かんたんモード
     * （{@code /amemaru admin boss easy on}）の間に始まった戦いでは、ボスのHPが5%・攻撃が20%・怒らない。5階の古代守護者は
     * 全員が集まるのを待たずに倒れる。切れているときは、ふだんのまま。ほかのテストに入らないよう、組を分ける。
     */
    @GameTest(template = EMPTY, timeoutTicks = 60, batch = "boss_easy")
    public static void bossEasyModeGuardian(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef f5 = FloorDefs.byNumber(5);
        check(helper, f5 != null && f5.bossRoom() != null, "5階のボスの部屋がありません");
        FakePlayer player = fake(helper, "easy_guard");
        AncientGuardian guardian = ModEntities.ANCIENT_GUARDIAN.get().create(level);
        check(helper, guardian != null, "古代守護者を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        guardian.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        guardian.setNoAi(true);
        BossRoom room = new BossRoom(f5, f5.bossRoom());
        guardian.setRoom(room);
        level.addFreshEntity(guardian);
        EnemyDef def = EnemyDefs.forType(ModEntities.ANCIENT_GUARDIAN.get());
        check(helper, def != null, "古代守護者の定義がありません");
        BossEasy.set(true);
        try {
            check(helper, Math.abs(BossEasy.hp() - 0.05) < 1.0E-9 && Math.abs(BossEasy.attack() - 0.2) < 1.0E-9,
                    "かんたんモードの倍率が違います");
            room.startFightForTest(level, guardian, List.of(player));
            FloorDef.Scaling scaling = f5.bossRoom().scaling();
            double hp = def.hp() * ServerConfig.ENEMY_HP_MULTIPLIER.get() * scaling.hpMultiplier(f5.bossRoom().hpPerExtraPlayer(), 1)
                    * ServerConfig.BOSS_HP_MULTIPLIER.get() * 0.05;
            check(helper, room.fighting(), "戦いが始まっていません");
            check(helper, Math.abs(guardian.getEnemyMaxHp() - hp) < 1.0 && Math.abs(guardian.getEnemyHp() - hp) < 1.0,
                    "かんたんモードのボスのHPが5%になっていません：" + guardian.getEnemyMaxHp() + "（見込み " + hp + "）");
            check(helper, guardian.enrageTicks() == 0, "かんたんモードなのに怒ります：" + guardian.enrageTicks());
            check(helper, guardian.attackMultiplier() <= scaling.attackMultiplier(1) * 0.2 * 1.3 + 1.0E-6,
                    "かんたんモードのボスの攻撃が弱くなっていません：" + guardian.attackMultiplier());
            // 全員が集まるのを待たずに倒れる
            guardian.setHealth(0.0F);
            check(helper, guardian.isDeadOrDying(), "かんたんモードなのに、古代守護者が倒れません");
        } finally {
            BossEasy.set(false);
            guardian.setRoom(null);
            guardian.discard();
        }
        check(helper, Math.abs(BossEasy.hp() - 1.0) < 1.0E-9 && Math.abs(BossEasy.attack() - 1.0) < 1.0E-9, "切ったのに倍率が残っています");
        helper.succeed();
    }

    /**
     * 12月12日のご要望「もう少しだけボスの体力を上げてください」：ボスの部屋で戦いが始まると、ボスのHPは 定義のHP × 敵のHPの倍率 ×
     * 人数の倍率 × ボスのHPの倍率（{@code bossHpMultiplier}。はじめは1.15）。部屋の外で出しただけのボスには、かけない。
     */
    @GameTest(template = EMPTY, timeoutTicks = 60, batch = "boss_easy")
    public static void bossHpIsRaised(GameTestHelper helper) {
        check(helper, Math.abs(ServerConfig.BOSS_HP_MULTIPLIER.get() - 1.15) < 1.0E-9,
                "ボスのHPの倍率のはじめの値が1.15ではありません：" + ServerConfig.BOSS_HP_MULTIPLIER.get());
        ServerLevel level = helper.getLevel();
        FloorDef f5 = FloorDefs.byNumber(5);
        check(helper, f5 != null && f5.bossRoom() != null, "5階のボスの部屋がありません");
        FakePlayer player = fake(helper, "boss_hp_up");
        AncientGuardian guardian = ModEntities.ANCIENT_GUARDIAN.get().create(level);
        check(helper, guardian != null, "古代守護者を作れません");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        guardian.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        guardian.setNoAi(true);
        BossRoom room = new BossRoom(f5, f5.bossRoom());
        guardian.setRoom(room);
        level.addFreshEntity(guardian);
        EnemyDef def = EnemyDefs.forType(ModEntities.ANCIENT_GUARDIAN.get());
        check(helper, def != null, "古代守護者の定義がありません");
        BossEasy.set(false);
        try {
            room.startFightForTest(level, guardian, List.of(player));
            FloorDef.Scaling scaling = f5.bossRoom().scaling();
            double hp = def.hp() * ServerConfig.ENEMY_HP_MULTIPLIER.get() * scaling.hpMultiplier(f5.bossRoom().hpPerExtraPlayer(), 1)
                    * ServerConfig.BOSS_HP_MULTIPLIER.get();
            check(helper, room.fighting(), "戦いが始まっていません");
            check(helper, Math.abs(guardian.getEnemyMaxHp() - hp) < 1.0 && Math.abs(guardian.getEnemyHp() - hp) < 1.0,
                    "ボスのHPが、ボスのHPの倍率のぶん上がっていません：" + guardian.getEnemyMaxHp() + "（見込み " + hp + "）");
        } finally {
            guardian.setRoom(null);
            guardian.discard();
        }
        helper.succeed();
    }

    /** かんたんモードの間は、6階のオルドも記憶の結晶なしでHPが1割より下がる。切れているときは、ふだんどおり1割で止まる。 */
    @GameTest(template = EMPTY, timeoutTicks = 60, batch = "boss_easy")
    public static void bossEasyModeOrdo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FloorDef f6 = FloorDefs.byNumber(6);
        check(helper, f6 != null && f6.bossRoom() != null, "6階のボスの部屋がありません");
        FakePlayer player = fake(helper, "easy_ordo");
        List<Ordo> made = new ArrayList<>();
        try {
            for (boolean easy : new boolean[]{false, true}) {
                Ordo ordo = ModEntities.ORDO.get().create(level);
                check(helper, ordo != null, "オルドを作れません");
                made.add(ordo);
                Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
                ordo.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
                ordo.setNoAi(true);
                BossRoom room = new BossRoom(f6, f6.bossRoom());
                ordo.setRoom(room);
                level.addFreshEntity(ordo);
                BossEasy.set(easy);
                room.startFightForTest(level, ordo, List.of(player));
                float max = ordo.getMaxHealth();
                ordo.setHealth(max * 0.05F);
                if (easy) {
                    check(helper, ordo.getHealth() < max * 0.1F - 1.0E-3F, "かんたんモードなのに、オルドのHPが1割で止まります：" + ordo.getHealth());
                } else {
                    check(helper, ordo.getHealth() >= max * 0.1F - 1.0E-3F, "ふだんのオルドのHPが、記憶の結晶なしで1割より下がりました");
                }
                ordo.setRoom(null);
                ordo.discard();
            }
        } finally {
            BossEasy.set(false);
            for (Ordo ordo : made) {
                ordo.setRoom(null);
                ordo.discard();
            }
        }
        helper.succeed();
    }

    /**
     * 12月9日のご要望「ラスボスを確認したかったが確認できなかった（何をすればよいか分からなかった）」：決戦のコマンドの返事と
     * {@code finale status} に出す「次にすること」が、どの段階にもある（頭の /amemaru admin まで書く）。始める前の確かめ
     * （20階が建っていない・本隊がいない）と、ボス戦のかんたんモードの言葉もある。
     */
    @GameTest(template = EMPTY)
    public static void finaleNextStepsForEveryStage(GameTestHelper helper) {
        JsonObject lang = readLanguage(helper, "ja_jp");
        List<String> missing = new ArrayList<>();
        for (FinaleService.Stage stage : FinaleService.Stage.values()) {
            String key = "commands.amemaru.finale.next." + stage.id();
            if (!lang.has(key)) {
                missing.add(key);
            } else if (!lang.get(key).getAsString().contains("/amemaru admin ")) {
                missing.add(key + "（コマンドが書かれていない）");
            }
        }
        for (String key : List.of("commands.amemaru.finale.not_built", "commands.amemaru.finale.no_main", "message.amemaru.boss.easy",
                "commands.amemaru.boss.easy_on", "commands.amemaru.boss.easy_off")) {
            if (!lang.has(key)) {
                missing.add(key);
            }
        }
        check(helper, missing.isEmpty(), "言葉がありません：" + missing);
        helper.succeed();
    }

    private static JsonObject readLanguage(GameTestHelper helper, String code) {
        String path = "/assets/" + AmemaruMod.MOD_ID + "/lang/" + code + ".json";
        try (InputStream stream = TuningGameTests.class.getResourceAsStream(path)) {
            check(helper, stream != null, path + " が見つかりません");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new GameTestAssertException(path + " を読めません：" + e.getMessage());
        }
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amt_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(0.5, 1.0, 0.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
