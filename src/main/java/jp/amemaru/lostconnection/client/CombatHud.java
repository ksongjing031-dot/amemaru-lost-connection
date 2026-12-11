package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.story.HintText;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * 戦っている間の画面（12月10日のご指示「戦闘中のUIが邪魔くさい」。邪魔なのは「左右の札と欄」と「画面の文字」、直し方は「おまかせ」
 * 〈大事なもの＝HPの帯・予兆だけ残して、見やすく整理〉【補完】）。
 *
 * <ul>
 *   <li>戦闘中（{@link #engaged}）：ボスのHPの帯が出ている・ボスと戦っている・最終決戦の塔の中・5秒のうちに戦った</li>
 *   <li>札の大きさ（{@link #panelScale}）：GUIの大きさが大きく、画面に入る札の場所が狭いほど、右と左の札・上の知らせ・大きな字を
 *       小さく描く（GUIの大きさ「4」の 1080p では 0.7 倍）。ボスのHPの帯・技の予兆・HPとMPの帯・スキルの枠は、そのまま</li>
 *   <li>よけ方の知らせ（画面の下の真ん中の一行）：同じボスの知らせは、はじめの {@link HintText#FULL_HINTS} 回だけ「技 ― よけ方」を
 *       すべて出し、そのあとは技の名前だけにする（{@link #onChat}）</li>
 *   <li>チャット：戦闘中で、チャットを開いていないときは、左下へ寄せて小さく描く（{@link #onChatPre}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class CombatHud {
    /** 戦ったあと、戦闘中とみなす時間（ミリ秒）。 */
    private static final long COMBAT_MILLIS = 5000L;
    /** 知らせのキーごとの、出した回数（このクライアントで、ワールドに入っている間）。 */
    private static final Map<String, Integer> HINTS = new HashMap<>();
    /** チャットを小さくした（あとで戻す）。 */
    private static boolean chatScaled;

    private CombatHud() {
    }

    /** 戦闘中か（ボスの帯が出ている・ボスと戦っている・最終決戦の塔の中・5秒のうちに戦った）。 */
    public static boolean engaged() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return false;
        }
        return StoryHud.bossBarShown() || !BossFx.currentBoss().isEmpty() || finaleInTower()
                || ClientPlayerState.get().inCombat(COMBAT_MILLIS);
    }

    /**
     * 戦闘中の字の出し方（声を上の小さな札に・知らせを小さく・物語の題を小さく）にするか。演出（ムービー）の間は、演出の字幕と題を
     * ふつうの所と大きさで見せるので、しない。
     */
    public static boolean compactText() {
        return !ScenePlayer.isActive() && engaged();
    }

    /** 最終決戦が動いていて、自分が塔の中にいるか。 */
    public static boolean finaleInTower() {
        return ClientFinale.running() && inTower();
    }

    /** 塔の中にいるか（コネリアの防衛の札は、塔の中では出さない）。 */
    public static boolean inTower() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null && minecraft.level.dimension() == FloorDefs.TOWER;
    }

    /**
     * 札の大きさの倍率（画面の高さ＝GUIの大きさで割った高さから）。GUIの大きさ「4」の 1080p（高さ 270）では 0.7、「3」（360）では
     * 0.85、それより広ければ 1。
     */
    public static float panelScale(int scaledHeight) {
        if (scaledHeight <= 300) {
            return 0.7F;
        }
        if (scaledHeight <= 380) {
            return 0.85F;
        }
        return 1.0F;
    }

    /** 札を {@code scale} 倍で描き始める（左上を原点に縮める。{@link #end} で戻す）。描くときの画面の広さは {@link #virtual}。 */
    public static void begin(GuiGraphics graphics, float scale) {
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0F);
    }

    public static void end(GuiGraphics graphics) {
        graphics.pose().popPose();
    }

    /** 縮めて描くときの、画面の広さ（GUIの座標を倍率で割ったもの）。 */
    public static int virtual(int size, float scale) {
        return Math.round(size / scale);
    }

    // ---------------------------------------------------------------- よけ方の知らせ

    /**
     * 画面の下の真ん中の一行（アクションバー）のボスの知らせ（{@code boss.amemaru.} のことば）は、同じものを
     * {@link HintText#FULL_HINTS} 回出したら、そのあとは「―」の前（技の名前）だけにする（{@link HintText#shorten}）。
     */
    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent.System event) {
        if (!event.isOverlay()) {
            return;
        }
        Component message = event.getMessage();
        if (!(message.getContents() instanceof TranslatableContents contents) || !contents.getKey().startsWith("boss.amemaru.")) {
            return;
        }
        String text = message.getString();
        if (!text.contains(HintText.DASH)) {
            return;
        }
        int seen = HINTS.merge(contents.getKey(), 1, Integer::sum);
        String shown = HintText.shorten(contents.getKey(), text, seen);
        if (!shown.equals(text)) {
            MutableComponent shortText = Component.literal(shown).withStyle(message.getStyle());
            event.setMessage(shortText);
        }
    }

    // ---------------------------------------------------------------- チャット

    /** 戦闘中で、チャットを開いていないときは、チャットを左下へ寄せて小さく描く。 */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChatPre(RenderGuiOverlayEvent.Pre event) {
        if (!VanillaGuiOverlay.CHAT_PANEL.id().equals(event.getOverlay().id())) {
            return;
        }
        chatScaled = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof ChatScreen || !engaged()) {
            return;
        }
        int height = event.getWindow().getGuiScaledHeight();
        float scale = panelScale(height) * 0.85F;
        // チャットの下の端（ClientForgeEvents が、HUD〈結晶の冠・スキルの枠〉に重ならない高さまで上げている）を軸に縮める
        int anchor = height - 48;
        if (ClientPlayerState.get().hasData()) {
            anchor = Math.min(anchor, height - Math.max(AmemaruHud.reservedHeight(), SkillHud.reservedHeight()));
        }
        GuiGraphics graphics = event.getGuiGraphics();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, anchor, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().translate(0.0F, -anchor, 0.0F);
        chatScaled = true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onChatPost(RenderGuiOverlayEvent.Post event) {
        if (!chatScaled || !VanillaGuiOverlay.CHAT_PANEL.id().equals(event.getOverlay().id())) {
            return;
        }
        chatScaled = false;
        event.getGuiGraphics().pose().popPose();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        HINTS.clear();
    }
}
