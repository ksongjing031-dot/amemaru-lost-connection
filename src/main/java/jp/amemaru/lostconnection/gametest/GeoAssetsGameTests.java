package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.util.JsonUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * 12月8日：GeckoLib の動き（{@code assets/amemaru/animations}）と形（{@code assets/amemaru/geo}）を、GeckoLib がクライアントの起動時に
 * するのと同じ読み方（{@code FileLoader}・{@code GeckoLibCache}）で全部読む。
 *
 * <p>19階の光脈シリーズの武器5つの動きに、0秒のキーフレームが2つ（「0.0」と「0.00」）あり、GeckoLib が「multiple starting keyframes」で
 * 読めず、クライアントが起動の途中（Rendering overlay）で落ちた。自動テストはサーバーで動くので、クライアントだけが読むこれらのファイルは
 * これまで確かめていなかった。読めないファイルが1つでもあれば、ここで止める。</p>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GeoAssetsGameTests {
    private static final String EMPTY = "empty3x3x3";

    private GeoAssetsGameTests() {
    }

    @GameTest(template = EMPTY, batch = "geo_assets")
    public static void geckoFilesLoad(GameTestHelper helper) {
        IModFileInfo info = ModList.get().getModFileById(AmemaruMod.MOD_ID);
        check(info != null, "このModのファイルが見つかりません");
        List<String> errors = new ArrayList<>();
        Path animationRoot = info.getFile().findResource("assets", AmemaruMod.MOD_ID, "animations");
        Path geoRoot = info.getFile().findResource("assets", AmemaruMod.MOD_ID, "geo");
        int animations = 0;
        for (Path file : jsonFiles(animationRoot, errors)) {
            animations++;
            try {
                // FileLoader.loadAnimationsFile と同じ
                JsonUtil.GEO_GSON.fromJson(GsonHelper.getAsJsonObject(read(file), "animations"), BakedAnimations.class);
            } catch (Exception e) {
                errors.add("animations/" + animationRoot.relativize(file) + "：" + describe(e));
            }
        }
        int models = 0;
        for (Path file : jsonFiles(geoRoot, errors)) {
            models++;
            try {
                // GeckoLibCache.loadModels と同じ（形を組み立てるところまで）
                Model model = JsonUtil.GEO_GSON.fromJson(read(file), Model.class);
                BakedModelFactory.getForNamespace(AmemaruMod.MOD_ID).constructGeoModel(GeometryTree.fromModel(model));
            } catch (Exception e) {
                errors.add("geo/" + geoRoot.relativize(file) + "：" + describe(e));
            }
        }
        check(animations >= 100 && models >= 100, "動きか形のファイルが見つかりません（動き " + animations + "・形 " + models + "）");
        check(errors.isEmpty(), "GeckoLib が読めないファイルが " + errors.size() + " 個（クライアントが起動時に落ちます）："
                + String.join(" ／ ", errors.subList(0, Math.min(5, errors.size()))));
        helper.succeed();
    }

    private static List<Path> jsonFiles(Path root, List<String> errors) {
        List<Path> files = new ArrayList<>();
        if (root == null || !Files.isDirectory(root)) {
            errors.add("フォルダがありません：" + root);
            return files;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".json")).sorted().forEach(files::add);
        } catch (IOException e) {
            errors.add("フォルダを読めません：" + root + "：" + e);
        }
        return files;
    }

    /** FileLoader.loadFile と同じ（GeckoLib の Gson で、ゆるく読む）。 */
    private static JsonObject read(Path file) throws IOException {
        return GsonHelper.fromJson(JsonUtil.GEO_GSON, Files.readString(file, StandardCharsets.UTF_8), JsonObject.class);
    }

    private static String describe(Throwable e) {
        StringBuilder text = new StringBuilder(String.valueOf(e));
        Throwable cause = e.getCause();
        for (int depth = 0; cause != null && depth < 3; depth++, cause = cause.getCause()) {
            text.append(" ← ").append(cause);
        }
        return text.length() > 300 ? text.substring(0, 300) + "…" : text.toString();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
}
