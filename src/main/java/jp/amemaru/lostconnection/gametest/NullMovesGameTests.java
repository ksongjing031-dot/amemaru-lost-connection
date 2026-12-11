package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.enemy.finale.NullBody;
import jp.amemaru.lostconnection.entity.GroundMarker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 12月9日のご要望「NULLの攻撃が少し見ずらい」「NULLの攻撃のレパートリーが少ない」「NULLの攻撃が避けやすい（もっと後半の攻撃などを
 * 用意する）」「NULLの攻撃が地味。もっと攻撃のモーションやエフェクトを追加する」【補完】：NULL の増やした技（糸の雨・ほどけの環・
 * 断ちの十字・追う白線・ひとりの印・零の格子）と、技の段（前半・後半・終盤）、白い床でも見える予兆。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NullMovesGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final List<String> NEW_SKILLS = List.of("thread_rain", "unravel", "sever_cross", "line_chain", "lone_mark", "zero_grid");

    private NullMovesGameTests() {
    }

    /**
     * 定義・ことば・動き・絵：増やした技がみな定義にある（数は【補完】）・技の名前と知らせ・NULL の声（です・ます、「！」なし。まだ出さない
     * 言葉なし）・技ごとのアニメーション・演出の絵（∅の紋・墨のしぶき・ほどけた糸）。
     */
    @GameTest(template = EMPTY, batch = "null_moves_data")
    public static void nullMovesData(GameTestHelper helper) {
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("null_body"));
        check(def != null && def.skills().keySet().containsAll(NullBody.SKILLS) && NullBody.SKILLS.containsAll(NEW_SKILLS),
                "NULL の定義に、増やした技がそろっていません");
        double late = def.behavior("late_ratio", 0.0);
        check(late > 0.3 && late < 0.9, "後半になる共有HPの割合（late_ratio）が、終盤（30%）より上の、ふさわしい数ではありません：" + late);
        check(def.behavior("pattern_gap", 0.0) > def.behavior("pattern_gap_late", 9.0)
                        && def.behavior("pattern_gap_late", 0.0) > def.behavior("pattern_gap_end", 9.0),
                "技と技の間が、後半・終盤ほど短くなっていません");
        JsonObject lang = readJson("/assets/" + AmemaruMod.MOD_ID + "/lang/ja_jp.json");
        for (String name : List.of("thread_rain", "unravel", "sever_cross", "line_chain", "lone_mark", "zero_grid", "finger_back", "line_triple")) {
            check(lang.has("cast.amemaru.null_body." + name), "技の名前がありません：" + name);
        }
        for (String key : List.of("thread_rain", "unravel", "unravel_out", "sever_cross", "line_chain", "line_chain_you", "lone_mark",
                "lone_mark_you", "zero_grid", "line_triple", "tier_late")) {
            check(lang.has("boss.amemaru.null_body." + key), "技の知らせがありません：" + key);
        }
        List<String> banned = List.of("NULLの心", "切り離された", "NULLの一部", "見届けましょう", "理解できません", "またね", "守りたかった");
        for (String key : List.of("late", "thread_rain", "unravel", "sever_cross", "lone_mark", "zero_grid")) {
            String text = lang.has("finale.amemaru.null_body." + key) ? lang.get("finale.amemaru.null_body." + key).getAsString() : "";
            check(!text.isEmpty() && !text.contains("！") && !text.contains("!"), "NULL の声がないか、「！」があります：" + key + " " + text);
            for (String word : banned) {
                check(!text.contains(word), "NULL の声に、まだ出さない言葉があります：" + text);
            }
        }
        JsonObject animations = readJson("/assets/" + AmemaruMod.MOD_ID + "/animations/entity/null_body.animation.json").getAsJsonObject("animations");
        for (String name : List.of("skill_finger_back", "skill_thread_rain", "skill_unravel", "skill_sever_cross", "skill_line_chain",
                "skill_lone_mark", "skill_zero_grid")) {
            check(animations.has("animation.null_body." + name), "NULL の動きがありません：" + name);
        }
        for (String texture : List.of("zero_sign", "ink", "thread")) {
            check(exists("/assets/" + AmemaruMod.MOD_ID + "/textures/fx/" + texture + ".png"), "NULL の演出の絵がありません：" + texture);
        }
        helper.succeed();
    }

    /**
     * 形の決まり（クライアントの予兆と同じ）：断ちの白線・断ちの十字（線と線の間〈22.5度〉は、十字にも斜めの十字にも当たらない）・
     * 零の格子（コアの間の中ほどのどこに立っても、どちらか一方の升にだけ当たる。となりの升へ跳べば避けられる）。
     */
    @GameTest(template = EMPTY, batch = "null_moves_shape")
    public static void nullMovesShapes(GameTestHelper helper) {
        check(NullBody.onLine(0.0, 10.0, 0.0F, 26.0, 1.65) && !NullBody.onLine(3.0, 10.0, 0.0F, 26.0, 1.65)
                && !NullBody.onLine(0.0, 30.0, 0.0F, 26.0, 1.65), "断ちの白線の当たる所がおかしい");
        double half = 1.8;
        check(NullBody.onCross(0.0, 20.0, 0.0F, 38.0, half) && NullBody.onCross(-20.0, 0.0, 0.0F, 38.0, half)
                && !NullBody.onCross(10.0, 10.0, 0.0F, 38.0, half) && NullBody.onCross(10.0, 10.0, 45.0F, 38.0, half),
                "断ちの十字（十字と斜めの十字）の当たる所がおかしい");
        double a = Math.toRadians(22.5);
        for (double r : new double[]{6.0, 10.0, 20.0}) {
            double dx = Math.cos(a) * r;
            double dz = Math.sin(a) * r;
            check(!NullBody.onCross(dx, dz, 0.0F, 38.0, half) && !NullBody.onCross(dx, dz, 45.0F, 38.0, half),
                    "断ちの十字の、線と線の間（22.5度・" + r + "ブロック）が安全ではありません");
        }
        double cell = 6.0;
        check(NullBody.onGrid(0.5, 0.5, cell, 0, 38.0) && !NullBody.onGrid(0.5, 0.5, cell, 1, 38.0)
                && NullBody.onGrid(6.0, 0.0, cell, 1, 38.0) && !NullBody.onGrid(40.0, 0.0, cell, 1, 38.0), "零の格子の升の色がおかしい");
        for (double x = -30.0; x <= 30.0; x += 1.7) {
            for (double z = -30.0; z <= 30.0; z += 2.3) {
                if (Math.hypot(x, z) > 30.0) {
                    continue;
                }
                boolean first = NullBody.onGrid(x, z, cell, 0, 38.0);
                boolean second = NullBody.onGrid(x, z, cell, 1, 38.0);
                check(first != second, "零の格子で、両方の升に当たるか、どちらにも当たらない所があります：" + x + ", " + z);
            }
        }
        helper.succeed();
    }

    /**
     * NULL の技：段（前半・後半・終盤）・糸の雨（印の中の人だけ）・ほどけの環（内の円は近い人、外の輪は離れた人。どこに立ち止まっても、
     * どちらかに当たる）・断ちの十字・ひとりの印（印の人のまわりの仲間だけ）・零の格子。管理者が技を出させると、白い床の予兆
     * （暗い影の上に濃い赤）が出て、技は最後まで動き、次まで待つ。
     */
    @GameTest(template = EMPTY, batch = "null_moves_land", timeoutTicks = 700)
    public static void nullMovesLand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        Vec3 at = Vec3.atBottomCenterOf(base);
        NullBody b = ModEntities.NULL_BODY.get().create(level);
        check(b != null, "NULL を作れません");
        b.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        b.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.MOB_SUMMONED, null, null);
        b.setNoAi(true);
        level.addFreshEntity(b);
        b.setHpMultiplier(1.0);
        check(b.whiteGround(), "NULL の予兆が、白い床の上の描き方になっていません");
        FakePlayer near = fake(level, "nm_near", at.add(3.0, 0.0, 0.0));
        FakePlayer mid = fake(level, "nm_mid", at.add(14.0, 0.0, 0.0));
        FakePlayer side = fake(level, "nm_side", at.add(0.0, 0.0, 20.0));
        FakePlayer buddy = fake(level, "nm_buddy", at.add(5.0, 0.0, 0.0));
        List<ServerPlayer> all = List.of(near, mid, side);
        b.testTargets(all);
        EnemyDef def = EnemyDefs.get(AmemaruMod.id("null_body"));
        double max = b.getEnemyMaxHp();
        // 段：前半・後半
        b.setEnemyHp(max * 0.8);
        check(b.tier() == 1, "共有HPが多いのに、前半になっていません：" + b.tier());
        b.setEnemyHp(max * 0.45);
        check(b.tier() == 2, "共有HPが半分を切ったのに、後半になっていません：" + b.tier());
        // 糸の雨：印の中の人だけ
        EnemyDef.Skill rain = def.skill("thread_rain", 0.9, 1.1, 16.0, 2.2);
        check(b.landThread(level, near.position(), all, rain) == 1 && b.landThread(level, near.position().add(0.0, 0.0, 5.0), all, rain) == 0,
                "糸の雨が、印の中の人だけを打ちません");
        // ほどけの環：内の円は近い人（3）、外の輪は離れた人（14・20）。どこに立ち止まっても、どちらかに当たる
        EnemyDef.Skill unravel = def.skill("unravel", 1.4, 2.0, 18.0, 8.0);
        check(b.landUnravel(level, false, all, unravel) == 1 && b.landUnravel(level, true, all, unravel) == 2,
                "ほどけの環の内の円と外の輪が、それぞれの人を打ちません");
        for (double d = 0.5; d < 36.0; d += 0.7) {
            FakePlayer still = fake(level, "nm_still", at.add(d, 0.0, 0.0));
            int in = b.landUnravel(level, false, List.of(still), unravel);
            int out = b.landUnravel(level, true, List.of(still), unravel);
            check(in + out == 1, "ほどけの環で、立ち止まっていても当たらない（か、両方に当たる）所があります：" + d);
        }
        // 断ちの十字：十字（x と z の線）は3人とも、斜めの十字は誰も
        EnemyDef.Skill cross = def.skill("sever_cross", 1.6, 1.6, 20.0, 40.0);
        check(b.landCross(level, 0.0F, all, cross) == 3 && b.landCross(level, 45.0F, all, cross) == 0, "断ちの十字の当たる人がおかしい");
        // ひとりの印：印の人（near）のまわり5ブロックの仲間（buddy）だけ。印の人は数えない
        EnemyDef.Skill lone = def.skill("lone_mark", 1.6, 4.0, 24.0, 5.0);
        check(b.landLone(level, near, List.of(near, mid, side, buddy), lone) == 1, "ひとりの印が、印の人のまわりの仲間だけを打ちません");
        // 零の格子：真ん中の升と、となりの升
        EnemyDef.Skill grid = def.skill("zero_grid", 1.8, 2.4, 30.0, 6.0);
        FakePlayer c0 = fake(level, "nm_c0", at.add(0.5, 0.0, 0.5));
        FakePlayer c1 = fake(level, "nm_c1", at.add(6.0, 0.0, 0.0));
        check(b.landGrid(level, 0, List.of(c0, c1), grid) == 1 && b.landGrid(level, 1, List.of(c0, c1), grid) == 1,
                "零の格子が、片方の色の升の人だけを打ちません");
        // 終盤：30%を切る（次の tick に、HPの帯の段階2）
        b.setEnemyHp(max * 0.25);
        int[] at0 = {2};
        helper.runAfterDelay(at0[0], () -> {
            check(b.tier() == 3, "共有HPが30%を切ったのに、終盤になっていません：" + b.tier());
            check(b.forceSkill("zero_grid") && b.telegraph() == AmemaruMob.TELEGRAPH_GRID, "零の格子の升目の予兆が出ません");
        });
        // 技ごとに、出させて、最後まで動いて次まで待つのを確かめる（溜めの長さ＋少し）
        String[] order = {"zero_grid", "lone_mark", "sever_cross", "line_chain", "unravel", "thread_rain"};
        int[] wait = {90, 95, 70, 75, 85, 70};
        int t = at0[0];
        for (int i = 0; i < order.length; i++) {
            t += wait[i];
            String done = order[i];
            String next = i + 1 < order.length ? order[i + 1] : null;
            helper.runAfterDelay(t, () -> {
                check(b.cooldownLeft(done) > 0, "技が最後まで動いて、次まで待つようになっていません：" + done);
                if (next == null) {
                    b.discard();
                    helper.succeed();
                    return;
                }
                check(b.forceSkill(next), "技を出せません：" + next);
                if ("sever_cross".equals(next)) {
                    long lanes = level.getEntitiesOfClass(GroundMarker.class, new AABB(b.blockPosition()).inflate(48.0))
                            .stream().filter(m -> m.kind() == GroundMarker.KIND_LANE && m.ink()).count();
                    check(lanes >= 2, "断ちの十字の、白い床の上の帯の予兆が出ません：" + lanes);
                }
                if ("unravel".equals(next)) {
                    check(b.telegraph() == AmemaruMob.TELEGRAPH_CIRCLE || b.telegraph() == AmemaruMob.TELEGRAPH_DONUT,
                            "ほどけの環の予兆（内の円か外の輪）が出ません");
                }
                if ("line_chain".equals(next)) {
                    check(b.telegraph() == AmemaruMob.TELEGRAPH_LINE, "追う白線の予兆が出ません");
                }
            });
        }
    }

    private static FakePlayer fake(ServerLevel level, String name, Vec3 at) {
        String full = "amn_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-null-moves:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setShiftKeyDown(false);
        return player;
    }

    private static JsonObject readJson(String path) {
        try (InputStream stream = NullMovesGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new GameTestAssertException(path + " が見つかりません");
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new GameTestAssertException(path + " を読めません：" + e.getMessage());
        }
    }

    private static boolean exists(String path) {
        try (InputStream stream = NullMovesGameTests.class.getResourceAsStream(path)) {
            return stream != null;
        } catch (IOException e) {
            return false;
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
