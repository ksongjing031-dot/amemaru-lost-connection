package jp.amemaru.lostconnection.accessory;

import jp.amemaru.lostconnection.equipment.UniqueGifts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;

/**
 * 23章のユニーク「おかえりのしおり」（お守り。12月7日。その19の3の5）。Phase 0-A 23章「若草色のリボンのしおり、名簿の一頁がはさまって
 * いる」「帰る場所：1日1回、パーティ全員でコネリアの大結晶の前へ戻れる」「リリアが冒険者名簿にはさんでいたしおり」「取引不可」。
 *
 * <p>手に持って右クリックすると「帰る場所」（{@link UniqueGifts#homeReturn}）。右クリックで枠に着けることはしない（着けるのは
 * アクセサリーの枠の画面から）。お守りの枠に着けているときは、固有スキルのキー（手に固有スキルの武器を持っていないとき）で使える
 * （{@link UniqueGifts#useWorn}）【補完】。</p>
 */
public class BookmarkItem extends AccessoryItem {
    public BookmarkItem(AccessorySlot slot, boolean visibleOnBody, Properties properties) {
        super(slot, visibleOnBody, false, properties);
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer server) {
            UniqueGifts.homeReturn(server, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
