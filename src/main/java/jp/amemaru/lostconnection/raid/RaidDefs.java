package jp.amemaru.lostconnection.raid;

import jp.amemaru.lostconnection.core.data.DefinitionLoader;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 街の襲撃の定義の置き場（{@code data/<名前空間>/amemaru/events/*.json}。Phase 0-B 6章「events/：襲撃・祭り・最終決戦の段階」）。
 * いまは街の襲撃（{@code "type": "amemaru:town_raid"}）だけを読む。祭りと最終決戦（Phase 9）は、このフォルダに型を足す。
 */
public final class RaidDefs {
    private static final DefinitionLoader<RaidDef> LOADER = new DefinitionLoader<>("events", RaidDef::parse);

    private RaidDefs() {
    }

    public static DefinitionLoader<RaidDef> loader() {
        return LOADER;
    }

    @Nullable
    public static RaidDef get(@Nullable ResourceLocation id) {
        return id == null ? null : LOADER.get(id).orElse(null);
    }

    /** 最終決戦の「大結晶の防衛」（{@code events/finale_defense.json}。なければ null）。 */
    @Nullable
    public static RaidDef finale() {
        for (RaidDef def : ordered()) {
            if (def.finale() != null) {
                return def;
            }
        }
        return null;
    }

    /** 回の順（order）。 */
    public static List<RaidDef> ordered() {
        List<RaidDef> list = new ArrayList<>(LOADER.all().values());
        list.sort(Comparator.comparingInt(RaidDef::order).thenComparing(d -> d.id().toString()));
        return list;
    }

    /**
     * 今の進行日に合う襲撃（物語の日がいちばん遅い、今日までのもの。まだどれも来ていなければ1回目）。管理者が好きなときに始める
     * （Phase 0-A 11章）ので、日の前でも始められる。
     */
    @Nullable
    public static RaidDef forDay(int day) {
        RaidDef best = null;
        for (RaidDef def : ordered()) {
            // 12月7日：最終決戦の「大結晶の防衛」は、最終決戦が始める（進行日の襲撃には選ばない）
            if (def.finale() != null) {
                continue;
            }
            if (best == null || def.day() <= day) {
                best = def;
            }
        }
        return best;
    }
}
