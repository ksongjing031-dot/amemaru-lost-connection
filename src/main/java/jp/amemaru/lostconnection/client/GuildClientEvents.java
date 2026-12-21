package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.vertex.PoseStack;
import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Team;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * ギルドの、クライアントのイベント（Phase 6 その3）：頭の上に、表示している称号を出す
 * （限定はゆっくり光り、ユニークは虹色に変わり続けるので、描くたびに作る）。
 *
 * <p>12月22日のご指示「二つ名をプレイヤーの頭上に表示する」（ご回答：称号を名前の上の段に出す）：前は名前の前に「【称号】名前」の
 * 1行で付けていた。いまは、名前はそのままにして、称号を名前の1段上に別の行で描く（名前と同じ大きさ・同じ見え方〈壁の向こうでは
 * 薄く、しゃがむと近くだけ〉）。チャットとTabの一覧は、今までどおり名前の前（{@code TitleService.prefix}）。名前を出さないとき
 * （ほかのイベントが名前を隠した・遠い・透明・F1）は、称号も出さない。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class GuildClientEvents {
    /** 称号の行を、名前の行からどれだけ上に描くか（名前の大きさでの画素。1行は9） */
    private static final float LINE_UP = 10.5F;

    private GuildClientEvents() {
    }

    /** ほかのイベント（ダウン・ロスト・決戦など）が名前を変えたり隠したりしたあとに描く。 */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNameTag(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof Player player) || event.getResult() == Event.Result.DENY) {
            return;
        }
        // 同じ「いちばん最後」で名前を消す・伏せるもの（決戦の暗転・予告編の撮影・ロスト状態「薄れ」の「？？？」）は、
        // どちらが先に動くか決まっていないので、ここでも確かめる（称号で、だれか分かってしまわないように）
        if (ClientFinale.blackout() || CiTrailer.ENABLED
                || (player != Minecraft.getInstance().player && LostClientEvents.namesHidden())) {
            return;
        }
        ClientGuild.Shown shown = ClientGuild.shown(player.getUUID());
        if (shown == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        double distance = dispatcher.distanceToSqr(player);
        if (event.getResult() != Event.Result.ALLOW && !showsName(minecraft, player, distance)) {
            return;
        }
        // 名前の札が描かれる遠さ（64ブロック）より遠ければ描かない
        if (distance > 4096.0) {
            return;
        }
        Component title = TitleText.of(shown.name(), shown.color(), shown.kind(), shown.rainbow(), Util.getMillis(), true);
        draw(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), dispatcher, minecraft.font, player, distance, title);
    }

    /** 名前の行の1段上に、称号の行を描く（{@code EntityRenderer.renderNameTag} と同じ描き方）。 */
    private static void draw(PoseStack pose, MultiBufferSource buffer, int packedLight, EntityRenderDispatcher dispatcher, Font font,
                             Player player, double distance, Component title) {
        boolean seeThrough = !player.isDiscrete();
        float y = player.getNameTagOffsetY();
        // 名前の下にスコアを出すとき、名前は1段上がる（PlayerRenderer.renderNameTag）
        if (distance < 100.0 && player.level().getScoreboard().getDisplayObjective(2) != null) {
            y += 9.0F * 1.15F * 0.025F;
        }
        pose.pushPose();
        pose.translate(0.0F, y, 0.0F);
        pose.mulPose(dispatcher.cameraOrientation());
        pose.scale(-0.025F, -0.025F, 0.025F);
        Matrix4f matrix = pose.last().pose();
        float opacity = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
        int background = (int) (opacity * 255.0F) << 24;
        float x = -font.width(title) / 2.0F;
        font.drawInBatch(title, x, -LINE_UP, 0x20FFFFFF, false, matrix, buffer,
                seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL, background, packedLight);
        if (seeThrough) {
            font.drawInBatch(title, x, -LINE_UP, 0xFFFFFFFF, false, matrix, buffer, Font.DisplayMode.NORMAL, 0, packedLight);
        }
        pose.popPose();
    }

    /** 名前を出すか（{@code LivingEntityRenderer.shouldShowName} と同じ決まり）。 */
    private static boolean showsName(Minecraft minecraft, Player player, double distance) {
        float range = player.isDiscrete() ? 32.0F : 64.0F;
        if (distance >= range * range) {
            return false;
        }
        LocalPlayer local = minecraft.player;
        if (local == null) {
            return false;
        }
        boolean visible = !player.isInvisibleTo(local);
        if (player != local) {
            Team team = player.getTeam();
            Team mine = local.getTeam();
            if (team != null) {
                Team.Visibility visibility = team.getNameTagVisibility();
                switch (visibility) {
                    case ALWAYS:
                        return visible;
                    case NEVER:
                        return false;
                    case HIDE_FOR_OTHER_TEAMS:
                        return mine == null ? visible : team.isAlliedTo(mine) && (team.canSeeFriendlyInvisibles() || visible);
                    case HIDE_FOR_OWN_TEAM:
                        return mine == null ? visible : !team.isAlliedTo(mine) && visible;
                    default:
                        return true;
                }
            }
        }
        return Minecraft.renderNames() && player != minecraft.getCameraEntity() && visible && !player.isVehicle();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientGuild.clear();
        ClientSocial.clear();
        ClientRefine.clear();
    }
}
