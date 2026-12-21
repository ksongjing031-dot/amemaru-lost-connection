package jp.amemaru.lostconnection.town.events;

import jp.amemaru.lostconnection.core.data.DefinitionLoader;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 週ごとの全員納品の定義の置き場（{@code data/<名前空間>/amemaru/deliveries/*.json}。12月21日）。 */
public final class DeliveryDefs {
    private static final DefinitionLoader<DeliveryDef> LOADER = new DefinitionLoader<>("deliveries", DeliveryDef::parse);

    private DeliveryDefs() {
    }

    public static DefinitionLoader<DeliveryDef> loader() {
        return LOADER;
    }

    @Nullable
    public static DeliveryDef get(@Nullable ResourceLocation id) {
        return id == null ? null : LOADER.get(id).orElse(null);
    }

    public static Map<ResourceLocation, DeliveryDef> all() {
        return LOADER.all();
    }

    /** 順（order）。 */
    public static List<DeliveryDef> ordered() {
        List<DeliveryDef> list = new ArrayList<>(LOADER.all().values());
        list.sort(Comparator.comparingInt(DeliveryDef::order).thenComparing(d -> d.id().toString()));
        return list;
    }
}
