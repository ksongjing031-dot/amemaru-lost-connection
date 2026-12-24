package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.screen.PartyScreen;
import jp.amemaru.lostconnection.client.screen.WorkshopScreen;
import jp.amemaru.lostconnection.equipment.GearItem;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.c2s.WorkshopActionC2S;
import jp.amemaru.lostconnection.network.s2c.PartyStateS2C;
import jp.amemaru.lostconnection.workshop.WorkshopMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 12月24日の写真の段取り（{@code CiScreenshots} の UI の写真）：6人のパーティの見本（パーティの画面のスクロール）・武器工房と
 * 防具工房の作業台を置いて開く・持ち物の装備を台に置く・タブを変える・分解の確かめ・分解する・画面を閉じる・雑貨屋の画面を開いて
 * 「売る」のタブにする（祈願の★5の買い取り）。
 */
final class CiPhase24 {
    private static BlockPos bench;

    private CiPhase24() {
    }

    static boolean action(Minecraft minecraft, String[] shot, boolean first) {
        String kind = shot[0];
        if (!kind.startsWith("p24_")) {
            return false;
        }
        if (!first) {
            return true;
        }
        switch (kind) {
            case "p24_party_six" -> ClientParty.apply(sixParty(minecraft));
            case "p24_party_scroll" -> {
                if (minecraft.screen instanceof PartyScreen screen) {
                    screen.ciScrollToEnd();
                }
            }
            case "p24_bench" -> {
                // 目の前（北へ1ブロック）に、武器工房か防具工房の作業台（前の台は置き換える）
                bench = minecraft.player == null ? null : minecraft.player.blockPosition().north(1);
                if (bench != null) {
                    CiScreenshots.runCommand(minecraft, "setblock " + bench.getX() + " " + bench.getY() + " " + bench.getZ()
                            + " amemaru:" + shot[3] + "_workbench[facing=south] replace");
                }
            }
            case "p24_open" -> {
                if (bench != null) {
                    CiPhase3.useWorkbench(minecraft, bench);
                }
            }
            case "p24_place" -> place(minecraft);
            case "p24_tab" -> {
                if (minecraft.screen instanceof WorkshopScreen workshop) {
                    workshop.selectTab(Integer.parseInt(shot[3]));
                }
            }
            case "p24_confirm" -> {
                if (minecraft.screen instanceof WorkshopScreen workshop) {
                    workshop.ciConfirmDismantle();
                }
            }
            case "p24_dismantle" -> ModNetwork.sendToServer(WorkshopActionC2S.of(WorkshopActionC2S.Action.DISMANTLE));
            // 12月24日（その2）：雑貨屋の画面を開いて、「売る」のタブの、いちばん上の品（祈願の★5）を選ぶ
            case "p24_shop" -> CiPhase3.onServer(minecraft, player -> jp.amemaru.lostconnection.economy.ShopService.open(player,
                    player.blockPosition(), jp.amemaru.lostconnection.AmemaruMod.id("general")));
            case "p24_shop_sell" -> {
                if (minecraft.screen instanceof jp.amemaru.lostconnection.client.screen.ShopScreen screen) {
                    screen.ciSellFirst();
                }
            }
            case "p24_close" -> {
                if (minecraft.player != null) {
                    minecraft.player.closeContainer();
                }
                CiScreenshots.hold(minecraft);
            }
            default -> {
            }
        }
        return true;
    }

    /** 工房の画面で、持ち物の最初の装備を台に置く（シフトを押してクリックと同じ）。 */
    private static void place(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.gameMode == null || !(minecraft.player.containerMenu instanceof WorkshopMenu menu)) {
            return;
        }
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (slot.index > 0 && stack.getItem() instanceof GearItem) {
                minecraft.gameMode.handleInventoryMouseClick(menu.containerId, slot.index, 0, ClickType.QUICK_MOVE, minecraft.player);
                return;
            }
        }
    }

    /** 見本の6人のパーティ：自分（リーダー）と5人（HPの減った人・ダウンした人・いない人・べつの場所の人）、届いている誘い2つ。 */
    private static PartyStateS2C sixParty(Minecraft minecraft) {
        UUID self = minecraft.player == null ? UUID.randomUUID() : minecraft.player.getUUID();
        String selfName = minecraft.player == null ? "You" : minecraft.player.getGameProfile().getName();
        List<PartyStateS2C.Member> members = List.of(
                new PartyStateS2C.Member(self, selfName, true, true, 24, 0.95F, false, 0, 0, true),
                new PartyStateS2C.Member(id("aoi"), "Aoi", false, true, 25, 0.72F, false, 0, 0, true),
                new PartyStateS2C.Member(id("ren"), "Ren", false, true, 23, 0.0F, true, 360, 600, true),
                new PartyStateS2C.Member(id("kai"), "Kai", false, false, 0, 0.0F, false, 0, 0, false),
                new PartyStateS2C.Member(id("mio"), "Mio", false, true, 22, 0.38F, false, 0, 0, true),
                new PartyStateS2C.Member(id("sora"), "Sora", false, true, 26, 1.0F, false, 0, 0, false));
        List<PartyStateS2C.Invite> invites = List.of(
                new PartyStateS2C.Invite(id("kotone"), "Kotone", 900),
                new PartyStateS2C.Invite(id("haru"), "Haru", 640));
        return new PartyStateS2C(true, members, invites, "雨宿り隊");
    }

    private static UUID id(String name) {
        return UUID.nameUUIDFromBytes(("amemaru-ci:" + name).getBytes(StandardCharsets.UTF_8));
    }
}
