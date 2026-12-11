package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * ロスト状態の見え方（11月25日、7階から。Phase 0-A 13章）。
 * <ul>
 *   <li>薄れ：ほかの人の頭の上の名前と、パーティの欄の名前が「？？？」に見える（{@link #fade()}）</li>
 *   <li>ロスト状態のあいだは、画面の縁に白いノイズ（配信で分かりやすいように。{@link #OVERLAY}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class LostClientEvents {
    public static final String HIDDEN = "？？？";
    private static final RandomSource NOISE = RandomSource.create();

    private LostClientEvents() {
    }

    /** 自分が「薄れ」の状態か（味方の名前が読めない）。 */
    public static boolean fade() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.hasEffect(ModEffects.LOST_FADE.get());
    }

    /** 自分が「断線」の状態か（パーティの欄から、仲間のHPが消える。8階から）。 */
    public static boolean severed() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.hasEffect(ModEffects.LOST_SEVER.get());
    }

    /** 12月1日（14階）：自分が「乱れ」の状態か（パーティの欄の並びが入れ替わり、ノイズが走る）。 */
    public static boolean disordered() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.hasEffect(ModEffects.LOST_DISORDER.get());
    }

    /** 12月1日（15階）：自分が「名奪い」の状態か（ほかの人の名前が「？？？」に、姿が白い影に見える）。 */
    public static boolean nameless() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.hasEffect(ModEffects.LOST_NAMELESS.get());
    }

    /** なにかのロスト状態か。 */
    public static boolean anyLost() {
        Minecraft minecraft = Minecraft.getInstance();
        return fade() || severed() || disordered() || minecraft.player != null && (minecraft.player.hasEffect(ModEffects.LOST_SILENCE.get())
                || minecraft.player.hasEffect(ModEffects.LOST_OBLIVION.get()) || minecraft.player.hasEffect(ModEffects.LOST_UNREACHED.get())
                || minecraft.player.hasEffect(ModEffects.LOST_ISOLATION.get()) || minecraft.player.hasEffect(ModEffects.LOST_NAMELESS.get()));
    }

    /** 11月30日（10階）：女王の「全忘却」の間か（画面が白くなり、ほかの人の名前とパーティの欄が消える）。 */
    public static boolean totalOblivion() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && jp.amemaru.lostconnection.combat.LostService.totalOblivion(minecraft.player);
    }

    /** ほかの人の名前が「？？？」に見えるか（薄れ・全忘却・12月1日：名奪い）。 */
    public static boolean namesHidden() {
        return fade() || totalOblivion() || nameless();
    }

    /** 白い影の色（名奪いの間の、ほかの人の姿）。 */
    private static final float[] SHADOW = {0.94F, 0.95F, 0.98F};

    /**
     * 12月1日（15階）：「名奪い」の間は、ほかの人の姿が白い影に見える（Phase 0-A 13章「全員の名前と見た目が白い影になる」。
     * 武器の形と声かけだけが頼り）。体は描かず、白く塗った同じ形を、半ば透かして描く。手に持った武器は、そのまま見える。
     */
    @SubscribeEvent
    public static void onRenderPlayer(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (player == Minecraft.getInstance().player || !nameless()) {
            return;
        }
        event.setCanceled(true);
        net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getRenderer();
        net.minecraft.client.model.PlayerModel<net.minecraft.client.player.AbstractClientPlayer> model = renderer.getModel();
        if (!(player instanceof net.minecraft.client.player.AbstractClientPlayer client)) {
            return;
        }
        com.mojang.blaze3d.vertex.PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick();
        pose.pushPose();
        float bodyYaw = net.minecraft.util.Mth.rotLerp(partial, client.yBodyRotO, client.yBodyRot);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - bodyYaw));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.scale(0.9375F, 0.9375F, 0.9375F);
        pose.translate(0.0F, -1.501F, 0.0F);
        float walkPos = client.walkAnimation.position(partial);
        float walkSpeed = Math.min(1.0F, client.walkAnimation.speed(partial));
        float age = client.tickCount + partial;
        float headYaw = net.minecraft.util.Mth.rotLerp(partial, client.yHeadRotO, client.yHeadRot) - bodyYaw;
        float headPitch = net.minecraft.util.Mth.lerp(partial, client.xRotO, client.getXRot());
        model.crouching = client.isCrouching();
        model.prepareMobModel(client, walkPos, walkSpeed, partial);
        model.setupAnim(client, walkPos, walkSpeed, age, headYaw, headPitch);
        com.mojang.blaze3d.vertex.VertexConsumer buffer = event.getMultiBufferSource().getBuffer(
                net.minecraft.client.renderer.RenderType.entityTranslucent(SHADOW_TEXTURE));
        double pulse = 0.5 + 0.5 * Math.sin(age / 6.0);
        model.renderToBuffer(pose, buffer, event.getPackedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                SHADOW[0], SHADOW[1], SHADOW[2], (float) (0.55 + 0.15 * pulse));
        pose.popPose();
        // 手に持った武器は見える（武器の形が頼り）
        net.minecraft.client.renderer.entity.ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        net.minecraft.world.item.ItemStack held = player.getMainHandItem();
        if (!held.isEmpty()) {
            pose.pushPose();
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-bodyYaw));
            pose.translate(-0.35, 0.85, 0.1);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-20.0F));
            items.renderStatic(held, net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, event.getPackedLight(),
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, pose, event.getMultiBufferSource(), player.level(),
                    player.getId());
            pose.popPose();
        }
    }

    /** 白い影の絵（まっ白な 8×8。名奪い）。 */
    private static final net.minecraft.resources.ResourceLocation SHADOW_TEXTURE =
            jp.amemaru.lostconnection.AmemaruMod.id("textures/misc/white_shadow.png");

    /** 11月30日（10階）：忘却の刻印で忘れたスキル枠（なければ -1）。 */
    public static int forgottenSlot() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null ? -1 : jp.amemaru.lostconnection.combat.LostService.forgottenSlot(minecraft.player);
    }

    // 称号・ダウンの秒数を足したあとに、まるごと「？？？」にする。写し身（7階）の名前は、いつも氷の色の「？？？」
    // （仲間の「？？？」は白。名前の表示で見分ける。Phase 0-A 9章の7階「本物の見分け方は、名前の表示とHPバーの動き」）
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNameTag(RenderNameTagEvent event) {
        if (event.getEntity() instanceof jp.amemaru.lostconnection.enemy.iceforest.Mimic) {
            event.setContent(Component.literal(HIDDEN).withStyle(s -> s.withColor(COPY_COLOR)));
            return;
        }
        if (!(event.getEntity() instanceof Player player) || player == Minecraft.getInstance().player || !namesHidden()) {
            return;
        }
        event.setContent(Component.literal(HIDDEN));
    }

    /** 写し身の名前の色（淡い氷の色）。 */
    public static final int COPY_COLOR = 0x9FD8FF;

    /**
     * 画面の縁の白いノイズ（ちらちらする細かい点と、縁のうすい白）。12月9日：ボスのHPの帯の場所はよけて描く（{@link BossHpBar#fillAround}）。
     */
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> {
        if (!anyLost() || Minecraft.getInstance().options.hideGui) {
            return;
        }
        if (totalOblivion()) {
            // 全忘却：画面がまっ白にかすむ（真ん中だけ、少し見える）
            drawWhiteout(graphics, width, height);
        }
        draw(graphics, width, height);
    };

    /** 全忘却の白（ふちほど濃い。ゆっくり脈打つ）。 */
    private static void drawWhiteout(GuiGraphics graphics, int width, int height) {
        double pulse = 0.5 + 0.5 * Math.sin(net.minecraft.Util.getMillis() / 700.0);
        int base = (int) (150 + 30 * pulse);
        BossHpBar.fillAround(graphics, 0, 0, width, height, base << 24 | 0xF6F8FC);
        int band = Math.max(20, Math.min(width, height) / 4);
        for (int k = 0; k < band; k += 2) {
            int alpha = (int) (90.0 * (1.0 - k / (double) band));
            int color = alpha << 24 | 0xFFFFFF;
            BossHpBar.fillAround(graphics, k, k, width - k, k + 2, color);
            BossHpBar.fillAround(graphics, k, height - k - 2, width - k, height - k, color);
            BossHpBar.fillAround(graphics, k, k, k + 2, height - k, color);
            BossHpBar.fillAround(graphics, width - k - 2, k, width - k, height - k, color);
        }
    }

    private static void draw(GuiGraphics graphics, int width, int height) {
        int band = Math.max(12, Math.min(width, height) / 10);
        long time = net.minecraft.Util.getMillis() / 60;
        NOISE.setSeed(time);
        for (int k = 0; k < band; k++) {
            int alpha = (int) (60.0 * (1.0 - k / (double) band));
            int color = alpha << 24 | 0xF4F8FF;
            BossHpBar.fillAround(graphics, k, k, width - k, k + 1, color);
            BossHpBar.fillAround(graphics, k, height - k - 1, width - k, height - k, color);
            BossHpBar.fillAround(graphics, k, k, k + 1, height - k, color);
            BossHpBar.fillAround(graphics, width - k - 1, k, width - k, height - k, color);
        }
        int specks = (width + height) / 2;
        for (int i = 0; i < specks; i++) {
            int side = NOISE.nextInt(4);
            int depth = (int) (Math.pow(NOISE.nextDouble(), 2.0) * band * 1.6);
            int x;
            int y;
            switch (side) {
                case 0 -> {
                    x = NOISE.nextInt(width);
                    y = depth;
                }
                case 1 -> {
                    x = NOISE.nextInt(width);
                    y = height - 1 - depth;
                }
                case 2 -> {
                    x = depth;
                    y = NOISE.nextInt(height);
                }
                default -> {
                    x = width - 1 - depth;
                    y = NOISE.nextInt(height);
                }
            }
            int size = 1 + NOISE.nextInt(2);
            int alpha = 90 + NOISE.nextInt(120);
            // 12月9日：ボスのHPの帯の上には、ノイズを出さない（帯が読めなくなっていた）
            if (BossHpBar.insideBar(x, y)) {
                continue;
            }
            graphics.fill(x, y, x + size, y + size, alpha << 24 | 0xFFFFFF);
        }
    }
}
