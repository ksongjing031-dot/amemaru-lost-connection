package jp.amemaru.lostconnection.npc;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NPCの定義（データパックの {@code npcs/}。Phase 0-B 4.4「NPC（NpcEntity）：倒せない、押されない、その場から動かない。
 * 定義IDから、名前・見た目・会話・役割をJSONで読む」）。
 *
 * <ul>
 *   <li>{@code skin}：見た目（プレイヤーと同じ形のスキン。{@code textures/entity/npc/<名前>.png}。Phase 0-B 12章）。
 *       表情の差分は同じ名前の後ろに {@code _<表情>} を付けた絵（{@code lilia_smile.png} など）</li>
 *   <li>{@code slim}：腕の細いスキンか</li>
 *   <li>{@code model}：立体のモデル（11月22日のご指示「キャラクターに凹凸をつけて立体的にする」）。{@code amemaru:npc/lilia} なら
 *       {@code geo/entity/npc/lilia.geo.json} と {@code animations/entity/npc/lilia.animation.json}。絵は {@code skin}（表情の差分も同じ）。
 *       ないときは、プレイヤーと同じ形のスキンで描く</li>
 *   <li>{@code model_scale}：モデルの大きさ（初期値 0.9375。プレイヤーと同じ）・{@code portrait_y}：会話の顔の枠の下のふちに来る高さ
 *       （ブロック。初期値 1.35）</li>
 *   <li>{@code home}：立つ所。{@code place} が {@code conelia} なら、中央広場の真ん中（大結晶の場所。道の高さ）からの位置。
 *       街を建てたときに、ここに置く</li>
 *   <li>{@code roles}：役割（{@code job_registration}＝職業の登録の窓口、{@code tower_gate}＝塔の門番 など）</li>
 *   <li>{@code battle_post}（12月8日。20日目の街）：最終決戦の間の持ち場（{@code home} と同じく、中央広場の真ん中からの位置と向き）。
 *       決戦の間（四つの環から結びまで）はここに立ち、終わるともとの所へ戻る（{@code town.BattleDayService}）</li>
 * </ul>
 */
public record NpcDef(ResourceLocation id, String name, String title, ResourceLocation skin, boolean slim, List<String> expressions,
                     @Nullable Home home, List<String> roles, double talkRange, @Nullable ResourceLocation model, float modelScale,
                     float portraitY, @Nullable jp.amemaru.lostconnection.story.Conditions appears, @Nullable Bond bond,
                     @Nullable BattlePost battlePost) {
    /** 立つ所。 */
    /**
     * 立つ所。{@code version}：立つ所を変えたときに1つ上げる（12月6日【補完】）。前から遊んでいるワールドで、前の所に立っている
     * NPC（覚えている版が小さい）を、新しい所へ置き直す（{@code GuildEvents.updateHomes}）。
     */
    public record Home(String place, Vec3 pos, float yaw, int version) {
    }

    /** 12月8日：最終決戦の間の持ち場（中央広場の真ん中からの位置と向き。{@code town.BattleDayService}）。 */
    public record BattlePost(Vec3 pos, float yaw) {
    }

    /**
     * 親密度（Phase 0-A 14章「NPCとの親密度」。Phase 6 その3）。主要NPCだけが持つ。
     *
     * <ul>
     *   <li>{@code loved}・{@code liked}：好きな物（贈ると親密度が大きく上がる）。それ以外の品でも少し上がる</li>
     *   <li>{@code reactions}：贈られたときの一言（{@code loved}・{@code liked}・{@code normal}・{@code full}＝今日はもうもらった、
     *       {@code frozen}＝記憶喪失中。Phase 8）</li>
     *   <li>{@code gift}・{@code gift_count}：段階3「信頼」で渡す小さな贈り物。{@code keepsake}：段階4「親友」で渡すゆかりの小物（1月2日から、左手に持つと効果が出る）</li>
     * </ul>
     */
    public record Bond(List<ResourceLocation> loved, List<ResourceLocation> liked, Map<String, String> reactions,
                       @Nullable ResourceLocation gift, int giftCount, @Nullable ResourceLocation keepsake) {
        public String reaction(String key) {
            return reactions.getOrDefault(key, "");
        }

        static Bond parse(JsonObject json) {
            Map<String, String> reactions = new LinkedHashMap<>();
            JsonObject r = Json.optionalObject(json, "reactions");
            if (r != null) {
                for (String key : r.keySet()) {
                    reactions.put(key, Json.asString(r.get(key), "reactions." + key));
                }
            }
            return new Bond(Json.idList(json, "loved"), Json.idList(json, "liked"), Map.copyOf(reactions), Json.optionalId(json, "gift"),
                    Json.optionalInt(json, "gift_count", 1, 1, 64), Json.optionalId(json, "keepsake"));
        }
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    /** 表情の絵（ない表情なら、ふつうの絵）。 */
    public ResourceLocation skinFor(@Nullable String expression) {
        if (expression == null || expression.isEmpty() || "normal".equals(expression) || !expressions.contains(expression)) {
            return skin;
        }
        String path = skin.getPath();
        int dot = path.lastIndexOf('.');
        String base = dot > 0 ? path.substring(0, dot) : path;
        String ext = dot > 0 ? path.substring(dot) : "";
        return ResourceLocation.fromNamespaceAndPath(skin.getNamespace(), base + "_" + expression + ext);
    }

    public static NpcDef parse(ResourceLocation id, JsonObject json) {
        String name = Json.string(json, "name");
        String title = Json.optionalString(json, "title", "");
        ResourceLocation skin = Json.parseId(Json.string(json, "skin"), "skin");
        boolean slim = Json.optionalBoolean(json, "slim", false);
        List<String> expressions = new ArrayList<>();
        JsonArray exp = Json.optionalArray(json, "expressions");
        for (int i = 0; i < exp.size(); i++) {
            expressions.add(Json.asString(exp.get(i), "expressions"));
        }
        Home home = null;
        JsonObject homeJson = Json.optionalObject(json, "home");
        if (homeJson != null) {
            JsonArray pos = Json.array(homeJson, "pos");
            if (pos.size() != 3) {
                throw new DefinitionException("「home.pos」は [x, y, z] の3つの数にしてください");
            }
            home = new Home(Json.optionalString(homeJson, "place", "conelia"),
                    new Vec3(Json.asNumber(pos.get(0), "home.pos"), Json.asNumber(pos.get(1), "home.pos"), Json.asNumber(pos.get(2), "home.pos")),
                    (float) Json.optionalDouble(homeJson, "yaw", 0.0, -360.0, 360.0),
                    Json.optionalInt(homeJson, "version", 1, 1, 1000));
        }
        List<String> roles = new ArrayList<>();
        JsonArray roleArray = Json.optionalArray(json, "roles");
        for (int i = 0; i < roleArray.size(); i++) {
            roles.add(Json.asString(roleArray.get(i), "roles"));
        }
        String modelText = Json.optionalString(json, "model", "");
        ResourceLocation model = modelText.isEmpty() ? null : Json.parseId(modelText, "model");
        JsonObject appearsJson = Json.optionalObject(json, "appears");
        JsonObject bondJson = Json.optionalObject(json, "bond");
        BattlePost post = null;
        JsonObject postJson = Json.optionalObject(json, "battle_post");
        if (postJson != null) {
            JsonArray pos = Json.array(postJson, "pos");
            if (pos.size() != 3) {
                throw new DefinitionException("「battle_post.pos」は [x, y, z] の3つの数にしてください");
            }
            post = new BattlePost(new Vec3(Json.asNumber(pos.get(0), "battle_post.pos"), Json.asNumber(pos.get(1), "battle_post.pos"),
                    Json.asNumber(pos.get(2), "battle_post.pos")), (float) Json.optionalDouble(postJson, "yaw", 0.0, -360.0, 360.0));
        }
        return new NpcDef(id, name, title, skin, slim, List.copyOf(expressions), home, List.copyOf(roles),
                Json.optionalDouble(json, "talk_range", 5.0, 1.0, 32.0), model,
                (float) Json.optionalDouble(json, "model_scale", 0.9375, 0.25, 4.0),
                (float) Json.optionalDouble(json, "portrait_y", 1.35, 0.0, 4.0),
                appearsJson == null ? null : jp.amemaru.lostconnection.story.Conditions.parse(appearsJson),
                bondJson == null ? null : Bond.parse(bondJson), post);
    }

    // ---------------------------------------------------------------- クライアントへ（見た目に要る分だけ）

    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(id);
        buf.writeUtf(name, 64);
        buf.writeUtf(title, 64);
        buf.writeResourceLocation(skin);
        buf.writeBoolean(slim);
        buf.writeVarInt(expressions.size());
        for (String e : expressions) {
            buf.writeUtf(e, 32);
        }
        buf.writeBoolean(model != null);
        if (model != null) {
            buf.writeResourceLocation(model);
        }
        buf.writeFloat(modelScale);
        buf.writeFloat(portraitY);
    }

    public static NpcDef read(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        String name = buf.readUtf(64);
        String title = buf.readUtf(64);
        ResourceLocation skin = buf.readResourceLocation();
        boolean slim = buf.readBoolean();
        int n = Math.min(16, buf.readVarInt());
        List<String> expressions = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            expressions.add(buf.readUtf(32));
        }
        ResourceLocation model = buf.readBoolean() ? buf.readResourceLocation() : null;
        float modelScale = buf.readFloat();
        float portraitY = buf.readFloat();
        return new NpcDef(id, name, title, skin, slim, List.copyOf(expressions), null, List.of(), 5.0, model, modelScale, portraitY, null,
                null, null);
    }
}
