package jp.amemaru.lostconnection.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.tower.mine.OreCart;
import net.minecraft.client.model.MinecartModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 11階の線路の荷車の見た目（11月30日）。形はトロッコの箱（バニラのトロッコのモデルの形を使う）に、坑道の荷車の絵
 * （{@code textures/entity/ore_cart.png}：煤けた鉄の板を真鍮の帯で留め、角に鋲）。中に、積んだ物のブロック（灼鋼の原石の荷・
 * 重い黒曜石の荷）を小さく描く。
 */
public class OreCartRenderer extends EntityRenderer<OreCart> {
    private static final ResourceLocation TEXTURE = AmemaruMod.id("textures/entity/ore_cart.png");
    private final MinecartModel<OreCart> model;
    private final BlockRenderDispatcher blocks;

    public OreCartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.6F;
        this.model = new MinecartModel<>(context.bakeLayer(ModelLayers.MINECART));
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(OreCart entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, yaw, partialTicks, poseStack, buffer, packedLight);
        poseStack.pushPose();
        float y = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
        poseStack.translate(0.0F, 0.375F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - y - 90.0F));
        // 積んだ物
        poseStack.pushPose();
        poseStack.scale(0.75F, 0.75F, 0.75F);
        poseStack.translate(-0.5F, (6 - 8) / 16.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        blocks.renderSingleBlock(entity.loadState(), poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        model.setupAnim(entity, 0.0F, 0.0F, -0.1F, 0.0F, 0.0F);
        VertexConsumer consumer = buffer.getBuffer(model.renderType(TEXTURE));
        model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(OreCart entity) {
        return TEXTURE;
    }
}
