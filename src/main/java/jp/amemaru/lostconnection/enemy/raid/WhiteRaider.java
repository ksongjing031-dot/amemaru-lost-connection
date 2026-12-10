package jp.amemaru.lostconnection.enemy.raid;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * 白の軍勢の兵（12月7日。20日目の最終決戦の「大結晶の防衛」。Phase 0-A 17章の防衛隊「NULLが大結晶へ送り込む白の軍勢を防ぐ波状の
 * 防衛戦」）【補完】。19階の白の軍勢（白い多面体の兵。{@code white_host} の形）が、コネリアの結界へ送りこまれたもの。動きは白抜けの兵
 * （{@link LostSoldier}）と同じ：結界の柱か大結晶へ歩き、着いたら叩く。近くの人には、前を突く（{@code skills.slash}）。
 */
public class WhiteRaider extends LostSoldier {
    public WhiteRaider(EntityType<? extends WhiteRaider> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "white_host";
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("banner", false, "thread", false);
    }
}
