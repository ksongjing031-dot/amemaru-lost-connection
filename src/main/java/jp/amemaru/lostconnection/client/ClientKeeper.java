package jp.amemaru.lostconnection.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * 工房の店主に頼むときの手間賃の見積もり（12月20日。サーバーから {@code KeeperQuoteS2C} で届く）。作る手間賃は画面を開いたときに
 * 一度だけ届き、強化・修理の手間賃は台の品が変わるたびに届く。
 */
public final class ClientKeeper {
    private static CompoundTag craft = new CompoundTag();
    private static CompoundTag work = new CompoundTag();
    private static int cap;

    private ClientKeeper() {
    }

    public static void accept(CompoundTag tag) {
        if (tag == null) {
            return;
        }
        if (tag.contains("craft")) {
            craft = tag.getCompound("craft");
        }
        cap = tag.getInt("cap");
        work = tag.copy();
        work.remove("craft");
    }

    /** そのレシピを作る手間賃（まだ届いていなければ −1）。 */
    public static long craftFee(ResourceLocation recipe) {
        String key = recipe.toString();
        return craft.contains(key) ? craft.getLong(key) : -1L;
    }

    /** 店主が作れるレシピの熟練度の上限（まだ届いていなければ0）。 */
    public static int cap() {
        return cap;
    }

    /** 台の品の強化の手間賃（できなければ −1）。 */
    public static long enhanceFee() {
        return work.contains("enhance") ? work.getLong("enhance") : -1L;
    }

    /** 台の品の修理の手間賃（できなければ −1）。 */
    public static long repairFee() {
        return work.contains("repair") ? work.getLong("repair") : -1L;
    }

    /** 12月24日：台の武器・防具・盾の分解の手間賃（分解できなければ −1）。 */
    public static long dismantleFee() {
        return work.contains("dismantle") ? work.getLong("dismantle") : -1L;
    }

    public static void clear() {
        craft = new CompoundTag();
        work = new CompoundTag();
        cap = 0;
    }
}
