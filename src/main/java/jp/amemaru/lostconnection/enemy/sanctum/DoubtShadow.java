package jp.amemaru.lostconnection.enemy.sanctum;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * 白い影（12月7日。18階のボス「問いかけの像」の第3段階「疑いの型」で現れる）【補完】：仲間のだれかに似た、白い騎士の影。顔はない。
 * 白の神殿騎士と同じ動き（突き・薙ぎ・盾）。影はない（にせもの）。その場かぎりで、倒しても何も落とさない。
 */
public class DoubtShadow extends TempleKnight {
    public DoubtShadow(EntityType<? extends DoubtShadow> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "doubt_shadow";
    }

    @Override
    public boolean fakeCopy() {
        return true;
    }
}
