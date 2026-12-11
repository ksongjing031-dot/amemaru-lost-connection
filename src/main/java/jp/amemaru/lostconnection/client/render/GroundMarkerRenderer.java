package jp.amemaru.lostconnection.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import jp.amemaru.lostconnection.entity.GroundMarker;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** 地面の印（{@link GroundMarker}）を、敵の予兆と同じ見せ方の円で描く。 */
public class GroundMarkerRenderer extends EntityRenderer<GroundMarker> {
    public GroundMarkerRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(GroundMarker marker, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = marker.tickCount + partialTick;
        float progress = marker.progress(partialTick);
        // 11月25日（8階）：ボスの「静寂の帳」の間は、地面の予兆の印も見えない
        if (jp.amemaru.lostconnection.client.LakeSoundFilter.deepSilence()) {
            return;
        }
        poseStack.pushPose();
        // 11月28日：大技の広い赤（下）と、逃げこむ金の円（上）が重なってちらつかないように、金を少し上に描く
        double lift = marker.kind() == GroundMarker.KIND_SAFE ? 0.11 : marker.kind() == GroundMarker.KIND_FIELD ? 0.05 : 0.07;
        poseStack.translate(0.0, lift + TelegraphDraw.waterLift(marker), 0.0);
        // 12月9日：白い床の上の印（20階の白い虚空）は、暗い影の上に濃く描く
        TelegraphDraw.inked(marker.ink(), () -> drawMarker(marker, poseStack, buffer, progress, age));
        poseStack.popPose();
    }

    private static void drawMarker(GroundMarker marker, PoseStack poseStack, MultiBufferSource buffer, float progress, float age) {
        if (marker.kind() == GroundMarker.KIND_LANE) {
            // 11月30日：まっすぐな帯（1階のボスの群れ走り）。置いた所から向きへ、明るい線が奥へ進む
            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-marker.laneYaw()));
            TelegraphDraw.band(TelegraphDraw.consumer(buffer), poseStack, marker.radius() * 2.0F, marker.length(), progress,
                    TelegraphDraw.alpha(progress, age));
        } else if (marker.kind() == GroundMarker.KIND_FIELD) {
            // 11月28日：部屋のほぼ全体が打たれる（ボスの大技）。うすく広く塗り、外から内へ輪が寄ってくる
            int alpha = TelegraphDraw.alpha(progress, age);
            TelegraphDraw.field(TelegraphDraw.consumer(buffer), poseStack, marker.radius(), progress, age, alpha);
        } else if (marker.kind() == GroundMarker.KIND_SAFE && marker.radius() >= 3.5F) {
            // 11月28日：大技から逃げこむ金の円は、内向きの矢じりで「ここへ」を見せる
            int alpha = Math.min(255, TelegraphDraw.alpha(progress, age) + 50);
            TelegraphDraw.withColor(kindColor(GroundMarker.KIND_SAFE), () -> {
                TelegraphDraw.circle(TelegraphDraw.consumer(buffer), poseStack, marker.radius(), progress, alpha);
                TelegraphDraw.gatherArrows(TelegraphDraw.consumer(buffer), poseStack, marker.radius(), age, alpha);
            });
        } else if (marker.kind() == GroundMarker.KIND_SHARE) {
            // 青の印：みんなで集まって受ける所。内向きの矢じりで「集まれ」を見せる（11月24日）
            int alpha = Math.min(255, TelegraphDraw.alpha(progress, age) + 30);
            TelegraphDraw.withColor(TelegraphDraw.SHARE_COLOR, () -> {
                TelegraphDraw.circle(TelegraphDraw.consumer(buffer), poseStack, marker.radius(), progress, alpha);
                TelegraphDraw.gatherArrows(TelegraphDraw.consumer(buffer), poseStack, marker.radius(), age, alpha);
            });
        } else if (marker.kind() != GroundMarker.KIND_DANGER) {
            // 11月25日：ボスの固有のギミックの印（緑：芽吹く所・白：離れる所・金と音の色：逃げこむ所）
            int alpha = Math.min(255, TelegraphDraw.alpha(progress, age) + 20);
            TelegraphDraw.withColor(kindColor(marker.kind()), () ->
                    TelegraphDraw.circle(TelegraphDraw.consumer(buffer), poseStack, marker.radius(), progress, alpha));
        } else {
            TelegraphDraw.circle(TelegraphDraw.consumer(buffer), poseStack, marker.radius(), progress, TelegraphDraw.alpha(progress, age));
        }
    }

    /** 印の種類の色。 */
    static int kindColor(int kind) {
        return switch (kind) {
            // 種は草の上でも見えるように、桃色（胞子の花の色）
            case GroundMarker.KIND_SEED -> 0xFF8FE0;
            case GroundMarker.KIND_SEVER -> 0xF0F4FF;
            case GroundMarker.KIND_SAFE -> 0xF2C94C;
            // 11月25日（8階）：氷の下から来る所（ひびの色）
            case GroundMarker.KIND_CRACK -> 0xBFE8FF;
            case GroundMarker.KIND_NOTE -> 0xF4F4F4;
            case GroundMarker.KIND_NOTE + 1 -> 0x6CB8FF;
            case GroundMarker.KIND_NOTE + 2 -> 0xF2C94C;
            case GroundMarker.KIND_NOTE + 3 -> 0xFF6A5A;
            default -> 0xFF4A3A;
        };
    }

    @Override
    public ResourceLocation getTextureLocation(GroundMarker marker) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
