package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 詠唱・溜め・硬直の足どめ（12月20日。クライアント専用。数えるのはサーバーの {@code job.CastMoveService}）。
 *
 * <p>歩く入力そのものを弱める（弓を引いている間と同じしくみ）。状態の属性で足を遅くすると画面の広さ（視野）まで狭くなるが、
 * 入力なら視野は変わらない。止まる段階では、歩く入力を0にし、ジャンプとダッシュもさせない（前の硬直の3段階は −90% で
 * 「ほぼ止まる」だった）。弱める段階では、ダッシュを新しく始められない（前へ進む入力が0.8に届かないため。弓を引いている間と同じ）。</p>
 * <p>サーバーから外す知らせが届かなくても止まったままにならないよう、知らせの「次に変わるまで」に少しゆとりを足した時刻で切れる。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientCastMove {
    /** 次の知らせが遅れても切れないための、ゆとり（tick）。 */
    private static final int SLACK = 10;

    private static float speed = 1.0F;
    private static boolean stop;
    private static long until = -1L;

    private ClientCastMove() {
    }

    /** サーバーからの足どめ（{@code CastMoveS2C}）。 */
    public static void handle(float newSpeed, boolean newStop, int ticks) {
        if (newSpeed >= 0.999F && !newStop) {
            reset();
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        long now = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        speed = Math.max(0.0F, Math.min(1.0F, newSpeed));
        stop = newStop;
        until = now + Math.max(1, ticks) + SLACK;
    }

    /** 今、足どめがかかっているか。 */
    public static boolean active() {
        Minecraft minecraft = Minecraft.getInstance();
        return until >= 0L && minecraft.level != null && minecraft.level.getGameTime() < until && (stop || speed < 0.999F);
    }

    /** 止まる段階か（歩けず、ジャンプとダッシュもできない）。 */
    public static boolean stopped() {
        return active() && stop;
    }

    /** 足の速さの割合（足どめがなければ1。止まるときは0）。 */
    public static float speed() {
        return !active() ? 1.0F : stop ? 0.0F : speed;
    }

    private static void reset() {
        speed = 1.0F;
        stop = false;
        until = -1L;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || !active()) {
            return;
        }
        if (player.isSpectator() || player.getAbilities().flying || player.isPassenger()) {
            return;
        }
        Input input = event.getInput();
        if (stop) {
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            if (player.isSprinting()) {
                player.setSprinting(false);
            }
            return;
        }
        input.forwardImpulse *= speed;
        input.leftImpulse *= speed;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }
}
