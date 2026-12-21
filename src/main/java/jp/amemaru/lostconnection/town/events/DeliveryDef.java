package jp.amemaru.lostconnection.town.events;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * 週ごとの全員納品（データパックの {@code deliveries/<名前>.json}。12月21日。Phase 0-A 15章「週替わりのイベント」のサーバー目標
 * 「目標の数は参加人数で補正し、達成すると全員に記念品と称号を配ります」）。
 *
 * @param order    順（1週目・2週目・3週目）
 * @param name     名前（「はじまりの週の全員納品」など）
 * @param theme    週のテーマ（15章の表）
 * @param startDay 受け付けを始める進行日
 * @param endDay   締め切りの進行日（この日のうちまで。次の日になると締め切る）
 * @param items    納める品と、25人基準の目標の数（13章の人数補正で増減する）
 * @param memento  達したときに全員に配る記念品
 * @param title    達したときに全員に贈る称号
 * @param flag     達したときに付く物語の印（サーバー全体）
 * @param overlay  達したときに街に重ねる「育ったあとの形」（{@code map/conelia/} の後ろの名前）
 * @param result   達すると（15章の表の文）
 */
public record DeliveryDef(ResourceLocation id, int order, String name, String theme, int startDay, int endDay, List<Goal> items,
                          ResourceLocation memento, ResourceLocation title, ResourceLocation flag, String overlay, String result) {

    /** 納める品ひとつと、25人基準の目標。 */
    public record Goal(ResourceLocation item, long goal) {
    }

    static DeliveryDef parse(ResourceLocation id, JsonObject json) {
        JsonArray array = Json.array(json, "items");
        if (array.isEmpty()) {
            throw new DefinitionException("「items」が空です");
        }
        List<Goal> goals = new ArrayList<>();
        for (int i = 0; i < array.size(); i++) {
            JsonObject one = Json.asObject(array.get(i), "items");
            goals.add(new Goal(Json.id(one, "item"), (long) Json.doubleInRange(one, "goal", 1, 1.0E9)));
        }
        int start = Json.intInRange(json, "start_day", 1, 1000);
        int end = Json.intInRange(json, "end_day", 1, 1000);
        if (end < start) {
            throw new DefinitionException("「end_day」が「start_day」より前です");
        }
        String overlay = Json.optionalString(json, "overlay", "");
        if (!overlay.isEmpty() && !overlay.matches("[a-z0-9_/]+")) {
            throw new DefinitionException("「overlay」は構造物の名前（小文字・数字・_・/）にしてください（今は " + overlay + "）");
        }
        return new DeliveryDef(id, Json.intInRange(json, "order", 1, 100), Json.string(json, "name"), Json.optionalString(json, "theme", ""),
                start, end, List.copyOf(goals), Json.id(json, "memento"), Json.id(json, "title"), Json.id(json, "flag"), overlay,
                Json.optionalString(json, "result", ""));
    }
}
