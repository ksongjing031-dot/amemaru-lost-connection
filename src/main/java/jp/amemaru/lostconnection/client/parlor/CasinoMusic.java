package jp.amemaru.lostconnection.client.parlor;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * カジノの当たりの曲（12月22日のご指示「カジノで当たった時のBGMを追加する」。ご回答：大当たり中のBGM＋当たりの曲）。
 *
 * <ul>
 *   <li>大当たり中のBGM：スロットのボーナス中（BIG・REG）は「七つ星のボーナス」、パチンコの大当たり中（ラウンドの間）は
 *       「結晶の大当たり」をくり返し流す（台の画面を開いている間だけ。いつもの曲は止める）。当たった瞬間は、先に「大当たり！」の曲を
 *       鳴らし、鳴り終わるころにBGMが始まる。ボーナス・大当たりが終わる・画面を閉じると、ゆっくり消える。</li>
 *   <li>当たりの曲：ルーレットなどの卓で当たったとき「当たり！」、賭けた額の10倍以上が戻ったときは「大当たり！」。</li>
 * </ul>
 *
 * <p>曲は {@code tools/audio/casino_music.py} で作ったオリジナル。音の種類は「ジュークボックス/音符ブロック」
 * （{@link SoundSource#RECORDS}。台が鳴らす音楽として）で、その音量に従う。遊ぶ人の画面だけで鳴る。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class CasinoMusic {
    /** スロットのボーナス中の曲 */
    public static final String SLOT_BONUS = "slot_bonus";
    /** パチンコの大当たり中の曲 */
    public static final String PACHINKO_JACKPOT = "pachinko_jackpot";
    /** 「大当たり！」の曲を鳴らしてから、BGMを始めるまで（tick。曲は約5秒で、和音が伸びているところから重ねる） */
    private static final int FANFARE_TICKS = 70;
    /** 画面から何 tick 呼ばれなければ、止めるか（画面を閉じた・ほかの画面に替わった） */
    private static final int WANT_TIMEOUT = 3;
    /** 鳴っているか確かめるまでの tick（音の読み直しで止められたら、かけ直す） */
    private static final int CHECK_TICKS = 40;
    private static final float VOLUME = 0.75F;

    private static long ticks;
    private static String wanted = "";
    private static long wantedAt = Long.MIN_VALUE;
    private static long fanfareUntil;
    private static String trackKey = "";
    @Nullable
    private static Track track;
    private static int trackTicks;
    private static int hush;

    private CasinoMusic() {
    }

    /** 台の画面から、毎 tick：いま流したいBGM（空なら止める）。 */
    public static void want(String key) {
        wanted = key == null ? "" : key;
        wantedAt = ticks;
    }

    /** 当たった瞬間（スロットのボーナス・パチンコの大当たりの始まり）：「大当たり！」の曲を鳴らし、BGMは鳴り終わるころから。 */
    public static void fanfare() {
        jingle(true);
        fanfareUntil = ticks + FANFARE_TICKS;
    }

    /** 当たりの曲（{@code big} なら「大当たり！」、ちがえば「当たり！」）。 */
    public static void jingle(boolean big) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(AmemaruMod.id(big ? "casino.win_big" : "casino.win"));
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.getLocation(), SoundSource.RECORDS, 0.9F, 1.0F,
                    SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        String want = ticks - wantedAt <= WANT_TIMEOUT ? wanted : "";
        if (!want.equals(trackKey)) {
            if (track != null) {
                track.fadeOut();
                track = null;
            }
            trackKey = want;
        }
        if (trackKey.isEmpty()) {
            return;
        }
        if (track == null) {
            if (ticks >= fanfareUntil) {
                start(mc, trackKey);
            }
            return;
        }
        // いつもの曲が始まらないように
        if (++hush >= 20) {
            hush = 0;
            mc.getMusicManager().stopPlaying();
        }
        if (++trackTicks > CHECK_TICKS && audible(mc) && !mc.getSoundManager().isActive(track)) {
            track.cancel();
            start(mc, trackKey);
        }
    }

    private static boolean audible(Minecraft mc) {
        return mc.options.getSoundSourceVolume(SoundSource.MASTER) > 0.0F && mc.options.getSoundSourceVolume(SoundSource.RECORDS) > 0.0F;
    }

    private static void start(Minecraft mc, String key) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(AmemaruMod.id("music.casino." + key));
        if (sound == null) {
            return;
        }
        track = new Track(sound);
        trackTicks = 0;
        hush = 0;
        mc.getSoundManager().play(track);
        mc.getMusicManager().stopPlaying();
    }

    /** BGM（くり返す。はじめは少しずつ大きくなり、終わりはゆっくり消える）。 */
    private static final class Track extends AbstractTickableSoundInstance {
        private float level;
        private boolean fading;
        private boolean cancelled;

        Track(SoundEvent sound) {
            super(sound, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = 0.0001F;
            this.pitch = 1.0F;
            this.x = 0.0;
            this.y = 0.0;
            this.z = 0.0;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (cancelled) {
                stop();
                return;
            }
            if (fading) {
                level -= 1.0F / 30.0F;
                if (level <= 0.0F) {
                    level = 0.0F;
                    stop();
                }
            } else {
                level = Math.min(1.0F, level + 1.0F / 12.0F);
            }
            volume = Math.max(0.0001F, level * VOLUME);
        }

        void fadeOut() {
            fading = true;
        }

        void cancel() {
            cancelled = true;
            stop();
        }
    }
}
