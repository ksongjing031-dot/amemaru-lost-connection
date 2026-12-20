package jp.amemaru.lostconnection.workshop;

import jp.amemaru.lostconnection.core.config.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 工房の画面の中身（サーバーとクライアントで同じ形）。強化・修理する品を置く台が1つと、持ち物。
 * 画面を閉じると、台の品は持ち物に戻る。作る・強化・修理の操作は {@code WorkshopActionC2S} で頼む。
 *
 * <p>12月20日：工房の店主（ドラン・ベルタ・オーレリアン）に作業を頼む画面も、この形で開く（{@link #keeper()}）。そのときは、
 * 作業台の近くでなく店主の近くにいれば使える（{@link WorkshopKeeperService}）。</p>
 */
public class WorkshopMenu extends AbstractContainerMenu {
    /**
     * 台の場所（画面の中の座標。画面の絵と合わせる）。11月23日：画面を広げ、台を左の列の上（タブのすぐ下）へ、持ち物を
     * 右の札の下へ動かした（作る品の一覧・説明の文が、台や持ち物と重ならないように）。
     */
    public static final int WORK_X = 26;
    public static final int WORK_Y = 52;
    public static final int INVENTORY_X = 170;
    public static final int INVENTORY_Y = 152;

    private final WorkshopType type;
    private final BlockPos pos;
    private final Player owner;
    /** 店主に頼む画面なら、店主（NPC）のエンティティの番号。作業台の画面なら −1（12月20日）。 */
    private final int keeperEntity;
    /** 店主の名前（店主に頼む画面のとき。作った品の「〇〇作」にもなる）。 */
    private final String keeperName;
    /** 画面を開いたときの、生産職を選ぶ・変える費用（ノット。0なら無料。{@link WorkshopService#changeRule}）。 */
    private final long changeFee;
    private final Container work = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            WorkshopMenu.this.slotsChanged(this);
        }
    };

    /** サーバー側（作業台を右クリックしたとき）。 */
    public WorkshopMenu(int id, Inventory inventory, WorkshopType type, BlockPos pos) {
        this(id, inventory, type, pos, -1, "", 0L);
    }

    /**
     * @param keeperEntity 店主に頼む画面なら店主のエンティティの番号（作業台なら −1）
     * @param keeperName   店主の名前
     * @param changeFee    生産職を選ぶ・変える費用（ノット）
     */
    public WorkshopMenu(int id, Inventory inventory, WorkshopType type, BlockPos pos, int keeperEntity, String keeperName, long changeFee) {
        super(ModMenus.WORKSHOP.get(), id);
        this.type = type;
        this.pos = pos;
        this.owner = inventory.player;
        this.keeperEntity = keeperEntity;
        this.keeperName = keeperName == null ? "" : keeperName;
        this.changeFee = Math.max(0L, changeFee);
        addSlot(new Slot(work, 0, WORK_X, WORK_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return WorkshopMenu.this.type.accepts(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
    }

    /** クライアント側（サーバーから開く知らせを受けたとき）。書く順は {@link #writeOpenData}。 */
    public static WorkshopMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buf) {
        WorkshopType type = WorkshopType.byIndex(buf.readByte());
        BlockPos pos = buf.readBlockPos();
        int keeper = buf.readVarInt();
        String name = buf.readUtf(64);
        long changeFee = buf.readVarLong();
        return new WorkshopMenu(id, inventory, type, pos, keeper, name, changeFee);
    }

    /** 画面を開く知らせに足すもの（{@link #fromNetwork} で読む）。 */
    public static void writeOpenData(FriendlyByteBuf buf, WorkshopType type, BlockPos pos, int keeperEntity, String keeperName, long changeFee) {
        buf.writeByte(type.ordinal());
        buf.writeBlockPos(pos);
        buf.writeVarInt(keeperEntity);
        buf.writeUtf(keeperName == null ? "" : keeperName, 64);
        buf.writeVarLong(Math.max(0L, changeFee));
    }

    public WorkshopType type() {
        return type;
    }

    public BlockPos pos() {
        return pos;
    }

    /** 店主に頼む画面か（12月20日）。 */
    public boolean keeper() {
        return keeperEntity >= 0;
    }

    /** 店主のエンティティの番号（作業台の画面なら −1）。 */
    public int keeperEntity() {
        return keeperEntity;
    }

    /** 店主の名前（作業台の画面なら空）。 */
    public String keeperName() {
        return keeperName;
    }

    /** 画面を開いたときの、生産職を選ぶ・変える費用（ノット。0なら無料）。 */
    public long changeFee() {
        return changeFee;
    }

    /** 台に置いた品。 */
    public ItemStack workStack() {
        return work.getItem(0);
    }

    /** 台の品を消す（分解。Phase 6 その4）。 */
    public void clearWork() {
        work.setItem(0, ItemStack.EMPTY);
    }

    /**
     * 台の品が変わった：装飾工房なら、サーバーから厳選の見積もりを送る（Phase 6 その4）。店主に頼む画面なら、強化・修理の手間賃の
     * 見積もりも送る（12月20日）。
     */
    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == work && owner instanceof net.minecraft.server.level.ServerPlayer player) {
            if (type == WorkshopType.ACCESSORY) {
                jp.amemaru.lostconnection.accessory.RefineService.sendQuote(player, this);
            }
            if (keeper()) {
                WorkshopKeeperService.sendWorkQuote(player, this);
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        double reach = ServerConfig.WORKSHOP_REACH.get();
        if (keeper()) {
            // 店主に頼む画面：店主がいて、近くにいること（作業台はなくてよい）
            return player.level().getEntity(keeperEntity) instanceof jp.amemaru.lostconnection.npc.NpcEntity npc && npc.isAlive()
                    && player.distanceToSqr(npc) <= reach * reach;
        }
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= reach * reach
                && player.level().getBlockState(pos).getBlock() instanceof WorkshopBlock block && block.type() == type;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (type.accepts(stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, work);
    }
}
