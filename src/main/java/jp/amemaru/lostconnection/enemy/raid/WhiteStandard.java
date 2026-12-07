package jp.amemaru.lostconnection.enemy.raid;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * 白の軍勢の大旗手（12月7日。20日目の最終決戦の「大結晶の防衛」の頭）【補完】。19階の白の軍勢の旗手（白い旗。{@code white_host} の形）が、
 * コネリアの結界の前で白の軍勢を率いる。動きは白い角笛の旗手（{@link LostHerald}）と同じ：旗を掲げて軍勢を奮い立たせ、崩せる構え。
 * 倒すと外の軍勢が散り、大結晶の光が少し戻る。旗を掲げる動き（{@code skill_horn}）は、白の軍勢の「呼び集め」の動きで見せる。
 */
public class WhiteStandard extends LostHerald {
    public WhiteStandard(EntityType<? extends WhiteStandard> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "white_host";
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("banner", true, "thread", true);
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_call"};
    }

    /** 白い大旗で呼ぶのは、白の軍勢の兵。 */
    @Override
    public net.minecraft.resources.ResourceLocation callEnemy() {
        return jp.amemaru.lostconnection.AmemaruMod.id("white_raider");
    }

    @Override
    public String hornMessage() {
        return "message.amemaru.raid.banner";
    }

    @Override
    protected String hornBrokenMessage() {
        return "message.amemaru.raid.banner_broken";
    }

    /** 白の軍勢の形には、角笛とよろめきの動きがないので、旗を掲げる「呼び集め」の動きで見せる（よろめきは動きなし）。 */
    @Override
    public void playAction(String name, float speed) {
        if ("skill_horn".equals(name)) {
            super.playAction("skill_call", speed);
        } else if (!"skill_stagger".equals(name)) {
            super.playAction(name, speed);
        }
    }
}
