package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.fx.FxWorld;
import jp.amemaru.lostconnection.core.config.ClientConfig;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Set;

/**
 * ボス戦の曲と演出（11月25日のご指示「ボス戦のドキドキ感やハラハラ感が全くないため、ボス戦ではもっとエフェクトやボス固有のBGMを
 * 追加する」）。クライアントだけで動く。
 *
 * <ul>
 *   <li>曲：ボスのHPの帯が出ている間（戦いの参加者）だけ、そのボスの曲（{@code music.boss.<ボス>}。{@code tools/audio/boss_music.py}
 *       で作ったオリジナル曲）を流し、いつもの曲は止める。戦いが終わると、ゆっくり消える。追いこんだ（HP30%以下・怒った）ときは、
 *       少し速く高くなる。11月26日（「ボス戦のBGMがなっていない」のご指摘）から、大きさは設定の「ボス戦の曲の大きさ」
 *       （{@code boss.musicVolume}）と主音量だけに従う【補完】。前は Minecraft の「音楽」の音量に従っていたので、「音楽」を0にしている人には
 *       鳴らなかった。鳴っていなければ（音を鳴らす口が足りない・音の読み直し など）、2秒ごとにかけ直す</li>
 *   <li>はじまり：画面の上下に黒い帯と、ボスの名前・階の名前（3秒あまり）。低い雷鳴と、画面の揺れ</li>
 *   <li>段階が変わった：ボスから光の波と柱が立ち、画面が白く光って揺れる。「第N段階」</li>
 *   <li>追いこんだ：「追いこんだ ― ここが正念場」と、ボスのまわりの赤い気配</li>
 *   <li>ギミックの構え（大地の咆哮・大放水・残響の色・切断判定）：画面のふちが赤く脈打ち、残り3秒から時を刻む音</li>
 *   <li>自分のHPが30%以下：心臓の音と、画面のふちの赤い脈（15%以下で速く）</li>
 *   <li>大きく打たれた（最大HPの15%以上）：画面が揺れ、ふちが赤く光る</li>
 * </ul>
 * 設定（{@code amemaru-client.toml} の {@code boss}）で、曲と演出をそれぞれ止められる。画面の揺れは「画面を揺らす」の設定にも従う。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class BossFx {
    public static final IGuiOverlay OVERLAY = BossFx::render;

    private static final double FIND_RANGE = 96.0;
    /** はじまりの名前と、段階・追いこんだの字の長さ（クライアントの tick。重い画面でも、ゲームの時間に合わせて進む）。 */
    private static final int INTRO_TICKS = 70;
    private static final int BANNER_TICKS = 56;
    /** 時を刻む・赤いふちを出す、ボスの様子（ギミックの構え）。 */
    private static final Set<String> DANGER = Set.of("earth_roar", "flood", "echo", "sever", "gaze", "veil", "march",
            "oblivion", "meltdown", "gate_sever", "gate_oblivion", "gate_silence", "gate_null");
    /** ボスごとの色（名前・光の波・段階の字）。 */
    private static final Map<String, Integer> ACCENT = Map.ofEntries(
            Map.entry("veldhorn", 0xF2B25C),
            Map.entry("old_ward", 0x8EE07A),
            Map.entry("hydram", 0x6CCBFF),
            Map.entry("cantare", 0xC8A8FF),
            Map.entry("ancient_guardian", 0xF2D16B),
            Map.entry("ordo", 0x9FD8FF),
            Map.entry("reflecta", 0xC6BAF0),
            Map.entry("mune", 0xA8DCEC),
            Map.entry("valgrim", 0x9CC8FF),
            // 11月30日：10階の女王（オーロラの緑）
            Map.entry("forgotten_queen", 0x96F0CE),
            // 11月30日：11階の掘削機兵（炉の赤橙）
            Map.entry("grand_borer", 0xFF8A3A),
            // 12月1日：12階の炉心の巨人（溶けた鉄の金）
            Map.entry("forgeheart", 0xFFC24A),
            // 12月1日：13階の記録管理機（レンズの青）
            Map.entry("archivist", 0x7EC8FF),
            // 12月1日：14階の同期体の集合（同期の青と、残響の白）
            Map.entry("chorus", 0x9AD8FF),
            Map.entry("executor", 0xF4F6FA),
            // 12月6日：16階の天門の双翼（白金の光）
            Map.entry("heaven_wing", 0xFFE6A8),
            // 12月6日：17階の庭守りの人形ハナモリ（花の桃色）
            Map.entry("hanamori", 0xFFB6D6),
            // 12月7日：18階の問いかけの像（白と金）
            Map.entry("inquirer", 0xFFE9A8),
            // 12月7日：19階の守護領域の四門（リンク・コアの青）
            Map.entry("gate_core", 0x8EE8FF),
            // 12月7日：20階の最終決戦（NULL の白と、ごく薄い金）
            Map.entry("finale", 0xF4EAC8),
            // 12月7日（その19の2）：NULL（白）
            Map.entry("null_body", 0xFFFFFF));

    // 今の戦い
    private static int bossEntity = -1;
    private static String bossKey = "";
    private static int lastPhase;
    private static int lastFight;
    private static int missingTicks;
    // 曲
    @Nullable
    private static BossTrack track;
    private static String trackKey = "";
    private static int hush;
    /** 今の曲をかけてからの tick（このクラスが数える。音のエンジンが曲を動かしていなくても進む）。 */
    private static int trackTicks;
    /** 鳴っていなくて、かけ直した回数（戦いごと）。 */
    private static int retries;
    /** 設定の画面の「曲を試しに聞く」で流している曲（戦いの曲とは別。画面を閉じると消える）。 */
    @Nullable
    private static BossTrack preview;
    // 演出
    private static int introAge = -1;
    private static Component introName = Component.empty();
    private static Component introPlace = Component.empty();
    private static int accent = 0xFF6B6B;
    private static int bannerAge = -1;
    private static Component bannerText = Component.empty();
    private static int bannerColor = 0xFFFFFF;
    private static float flash;
    private static float redHit;
    private static float heart;
    private static int heartIn;
    private static double lastHp = -1.0;
    /** 12月6日：前の tick の最大HP（最大HPが下がってHPが収まった分を、打たれた分に数えないため）。 */
    private static double lastMaxHp = -1.0;
    private static float danger;
    private static float dangerShown;
    private static int lastDangerSecond = -1;

    private BossFx() {
    }

    // ---------------------------------------------------------------- 毎 tick

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            reset();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        // HPの帯が出ている（戦いの参加者）＝ そのボスの曲を流す印（AmemaruBoss で立てる。バニラはジ・エンドの外では使わない）
        boolean bar = mc.gui.getBossOverlay().shouldPlayMusic();
        AmemaruBoss boss = bar ? find(mc) : null;
        if (boss != null) {
            missingTicks = 0;
            onBoss(mc, boss);
        } else if (!bar || ++missingTicks > 60) {
            endFight();
        }
        tickMusic(mc);
        tickPlayer(mc, bossEntity >= 0);
        if (introAge >= 0 && ++introAge >= INTRO_TICKS) {
            introAge = -1;
        }
        // 11月28日：はじまりの名前が出ている間は、左上の手がかりを出さずに待たせる（手がかりの時計を進めない）。
        // CI の写真で、9階のボスの名前と「盾の誓い」の手がかりが重なって読めなかった（どのボスも同じ）
        if (introAge >= 0) {
            ClientStory.delayTips(50L);
        }
        if (bannerAge >= 0 && ++bannerAge >= BANNER_TICKS) {
            bannerAge = -1;
        }
        flash = Math.max(0.0F, flash - 0.07F);
        redHit = Math.max(0.0F, redHit - 0.045F);
        heart = Math.max(0.0F, heart - 0.055F);
        dangerShown += (danger - dangerShown) * 0.2F;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    /** いちばん近い、戦っているボス（96ブロックまで）。 */
    @Nullable
    private static AmemaruBoss find(Minecraft mc) {
        AmemaruBoss best = null;
        double bestDistance = FIND_RANGE * FIND_RANGE;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof AmemaruBoss candidate && candidate.isAlive() && candidate.fightState() != AmemaruBoss.FIGHT_NONE) {
                double d = candidate.distanceToSqr(mc.player);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = candidate;
                }
            }
        }
        return best;
    }

    private static String keyOf(AmemaruBoss boss) {
        // 12月7日（20階）：NULL の投影体は、四つの環でひとつの戦い（同じ曲「四つの環」・同じ名乗り・同じ色）
        if (boss instanceof jp.amemaru.lostconnection.enemy.finale.NullProjection) {
            return "finale";
        }
        // 12月7日（19階）：門の番人は、守護領域の核と同じ戦い（同じ曲・同じ名乗り・同じ色）
        if (boss instanceof jp.amemaru.lostconnection.enemy.boss.GateKeeper) {
            return "gate_core";
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType());
        return id == null ? "" : id.getPath();
    }

    private static void onBoss(Minecraft mc, AmemaruBoss boss) {
        if (boss.getId() != bossEntity) {
            boolean fresh = bossEntity < 0;
            bossEntity = boss.getId();
            bossKey = keyOf(boss);
            accent = ACCENT.getOrDefault(bossKey, 0xFF6B6B);
            lastPhase = boss.shownPhase();
            lastFight = boss.fightState();
            // 戦いが始まったところ（段階1・HPがほぼ満タン）なら、名前を出す。途中から戻ったときは出さない
            if (fresh && effects() && boss.shownPhase() == 1 && boss.getEnemyHp() >= boss.getEnemyMaxHp() * 0.95) {
                startIntro(mc, boss);
            }
        }
        int phase = boss.shownPhase();
        if (phase > lastPhase && effects()) {
            onPhase(mc, boss, phase);
        }
        lastPhase = phase;
        int fight = boss.fightState();
        if (fight == AmemaruBoss.FIGHT_INTENSE && lastFight != AmemaruBoss.FIGHT_INTENSE && effects()) {
            onIntense(mc, boss);
        }
        lastFight = fight;
        if (fight == AmemaruBoss.FIGHT_INTENSE && effects() && mc.level.getGameTime() % 3 == 0) {
            aura(mc, boss);
        }
        tickDanger(boss);
    }

    private static void endFight() {
        bossEntity = -1;
        bossKey = "";
        lastFight = AmemaruBoss.FIGHT_NONE;
        missingTicks = 0;
        danger = 0.0F;
        lastDangerSecond = -1;
    }

    private static void reset() {
        endFight();
        if (track != null) {
            Minecraft.getInstance().getSoundManager().stop(track);
            track = null;
        }
        trackKey = "";
        introAge = -1;
        bannerAge = -1;
        flash = 0.0F;
        redHit = 0.0F;
        heart = 0.0F;
        dangerShown = 0.0F;
        lastHp = -1.0;
        lastMaxHp = -1.0;
    }

    private static boolean effects() {
        return ClientConfig.bossEffects();
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    // ---------------------------------------------------------------- 曲

    /** 曲をかけてから、鳴っているかを確かめるまで（tick）。鳴っていなければ、かけ直す。 */
    private static final int CHECK_TICKS = 40;
    /** かけ直しがこの回数つづいたら、ログに知らせる（戦いごとに1回）。 */
    private static final int WARN_RETRIES = 3;

    private static void tickMusic(Minecraft mc) {
        String want = bossEntity >= 0 && ClientConfig.bossMusic() ? bossKey : "";
        if (!want.equals(trackKey)) {
            if (track != null) {
                track.fadeOut();
                track = null;
            }
            trackKey = want;
            retries = 0;
            if (!want.isEmpty()) {
                start(mc, want);
                AmemaruMod.LOGGER.info("[amemaru] Boss music: {} (boss music volume {}%, master volume {}%)", want,
                        Math.round(ClientConfig.bossMusicVolume() * 100.0), Math.round(mc.options.getSoundSourceVolume(SoundSource.MASTER) * 100.0F));
            }
        }
        if (track == null) {
            return;
        }
        track.setIntense(lastFight == AmemaruBoss.FIGHT_INTENSE);
        // いつもの曲が始まらないように（止めるたびに、次の曲までの間が延びる）
        if (++hush >= 20) {
            hush = 0;
            mc.getMusicManager().stopPlaying();
        }
        // 鳴っていない（音の読み直し F3+T で止められた・音を鳴らす口が足りなかった・主音量が0だった など）：かけ直す。
        // 11月26日：前は、曲が音のエンジンに動かされた（鳴りはじめた）ときだけ数えていたので、はじめの1回が鳴らなかったら、
        // 戦いが終わるまで、かけ直さなかった
        if (++trackTicks > CHECK_TICKS && audible(mc) && !mc.getSoundManager().isActive(track)) {
            track.cancel();
            retries++;
            if (retries == WARN_RETRIES) {
                AmemaruMod.LOGGER.warn("[amemaru] Boss music {} does not start (no sound device, or too many sounds at once?)", trackKey);
            }
            start(mc, trackKey);
        }
    }

    /** 主音量とボス戦の曲の大きさが0より大きい（0なら、かけ直しても鳴らない）。 */
    private static boolean audible(Minecraft mc) {
        return mc.options.getSoundSourceVolume(SoundSource.MASTER) > 0.0F && ClientConfig.bossMusicVolume() > 0.0;
    }

    private static void start(Minecraft mc, String key) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(AmemaruMod.id("music.boss." + key));
        if (sound == null) {
            return;
        }
        track = new BossTrack(sound, 0);
        trackTicks = 0;
        mc.getSoundManager().play(track);
        mc.getMusicManager().stopPlaying();
        hush = 0;
    }

    /**
     * 設定の画面の「曲を試しに聞く」（11月26日【補完】）：そのボスの曲を {@code seconds} 秒だけ流す（前に試していた曲は止める）。
     * 戦いの外でも、タイトル画面でも鳴る。鳴らせたら true。
     */
    public static boolean preview(String key, int seconds) {
        stopPreview();
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(AmemaruMod.id("music.boss." + key));
        if (sound == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        preview = new BossTrack(sound, seconds * 20);
        mc.getSoundManager().play(preview);
        mc.getMusicManager().stopPlaying();
        return true;
    }

    /** 試しに聞いている曲を、ゆっくり消す。 */
    public static void stopPreview() {
        if (preview != null) {
            preview.fadeOut();
            preview = null;
        }
    }

    /**
     * ボスの曲（くり返す。はじめはふわっと大きくなり、終わりはゆっくり消える）。11月26日から、音の種類は「主音量」
     * （{@link SoundSource#MASTER}。「音楽」の音量には従わない）で、大きさは設定の {@code boss.musicVolume}。
     */
    private static final class BossTrack extends AbstractTickableSoundInstance {
        private static final float BASE_VOLUME = 0.85F;
        /** これだけ tick がたったら、ひとりでに消える（0なら消えない。試しに聞くとき）。 */
        private final int limit;
        private float level;
        private boolean fading;
        private float pitchGoal = 1.0F;
        private int age;

        BossTrack(SoundEvent sound, int limit) {
            super(sound, SoundSource.MASTER, SoundInstance.createUnseededRandom());
            this.limit = limit;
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
            // 大きさが0でも、かけておく（あとで上げたら聞こえる。かけ直しをくり返さない）
            return true;
        }

        @Override
        public void tick() {
            age++;
            if (limit > 0 && age >= limit) {
                fading = true;
            }
            if (fading) {
                level -= 1.0F / 50.0F;
                if (level <= 0.0F) {
                    level = 0.0F;
                    stop();
                }
            } else {
                level = Math.min(1.0F, level + 1.0F / 30.0F);
            }
            volume = Math.max(0.0001F, level * BASE_VOLUME * (float) ClientConfig.bossMusicVolume());
            pitch += (pitchGoal - pitch) * 0.04F;
        }

        void fadeOut() {
            fading = true;
        }

        /** すぐに止める（鳴らなかった曲を、かけ直す前に）。 */
        void cancel() {
            stop();
        }

        void setIntense(boolean intense) {
            pitchGoal = intense ? 1.04F : 1.0F;
        }
    }

    // ---------------------------------------------------------------- 演出

    private static void startIntro(Minecraft mc, AmemaruBoss boss) {
        introAge = 0;
        introName = boss.getDisplayName();
        introPlace = Component.translatable("boss.amemaru.intro." + bossKey);
        FxWorld.shake(mc.player.position(), 12, 0.7F);
        play(SoundEvents.TRIDENT_THUNDER, 0.6F, 0.55F);
        play(SoundEvents.BELL_RESONATE, 0.7F, 0.5F);
    }

    private static void onPhase(Minecraft mc, AmemaruBoss boss, int phase) {
        Vec3 at = boss.position();
        FxWorld.add(new FxWorld.Shockwave(at, 1.0F, 18.0F, 26, accent, 3.5F, 0.85F));
        FxWorld.add(new FxWorld.Pillar(FxWorld.Anchor.at(at), 2.2F, 24.0F, accent, 22));
        FxWorld.shake(mc.player.position(), 16, 1.1F);
        flash = 0.6F;
        banner(Component.translatable("boss.amemaru.fx.phase", phase), accent);
        play(SoundEvents.TRIDENT_THUNDER, 0.75F, 0.7F);
        play(SoundEvents.BELL_RESONATE, 0.6F, 0.8F);
    }

    private static void onIntense(Minecraft mc, AmemaruBoss boss) {
        FxWorld.add(new FxWorld.Shockwave(boss.position(), 1.0F, 14.0F, 22, 0xE03C3C, 2.5F, 0.7F));
        FxWorld.shake(mc.player.position(), 10, 0.6F);
        redHit = Math.max(redHit, 0.5F);
        banner(Component.translatable("boss.amemaru.fx.intense"), 0xFF6B5B);
        play(SoundEvents.TRIDENT_THUNDER, 0.9F, 0.45F);
    }

    private static void banner(Component text, int color) {
        bannerAge = 0;
        bannerText = text;
        bannerColor = color;
    }

    /** 追いこんだボスのまわりの、赤い気配。 */
    private static void aura(Minecraft mc, AmemaruBoss boss) {
        RandomSource random = mc.level.random;
        float width = boss.getBbWidth();
        for (int i = 0; i < 2; i++) {
            double x = boss.getX() + (random.nextDouble() - 0.5) * width * 1.5;
            double y = boss.getY() + random.nextDouble() * boss.getBbHeight();
            double z = boss.getZ() + (random.nextDouble() - 0.5) * width * 1.5;
            jp.amemaru.lostconnection.client.fx.FxBudget.add(mc.level, new DustParticleOptions(new Vector3f(0.85F, 0.12F, 0.1F), 1.8F), x, y, z, 0.0, 0.05, 0.0);
        }
    }

    /** ギミックの構えの残り：画面のふちを赤く。残り3秒から、1秒ごとに時を刻む音。 */
    private static void tickDanger(AmemaruBoss boss) {
        String status = boss.status();
        int colon = status.indexOf(':');
        String key = colon < 0 ? status : status.substring(0, colon);
        if (!effects() || !DANGER.contains(key)) {
            danger = 0.0F;
            lastDangerSecond = -1;
            return;
        }
        int second = boss.statusSeconds();
        danger = second <= 3 ? 1.0F : 0.45F;
        if (second != lastDangerSecond && second > 0 && second <= 3) {
            play(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.9F, 1.0F);
            play(SoundEvents.NOTE_BLOCK_HAT.value(), 1.7F, 0.6F);
        }
        lastDangerSecond = second;
    }

    /** 自分のHP：大きく打たれた（揺れと赤いふち）・30%以下（心臓の音）。 */
    private static void tickPlayer(Minecraft mc, boolean fighting) {
        ClientPlayerState state = ClientPlayerState.get();
        double max = state.maxHp();
        double hp = state.hp();
        if (!fighting || max <= 0.0) {
            lastHp = -1.0;
            lastMaxHp = -1.0;
            heartIn = 0;
            return;
        }
        if (lastHp >= 0.0 && lastMaxHp > max) {
            // 12月6日のご要望「武器を持ち替えるときに最大体力が変わるせいで、画面がダメージを受けたときの揺れになる」：
            // 最大HPの少ない武器に持ち替えると、HPが新しい最大に収まって減る。その分は打たれたのではないので、揺らさない
            lastHp = Math.min(lastHp, max);
        }
        if (lastHp >= 0.0 && lastHp - hp >= max * 0.15 && effects()) {
            float lost = (float) Math.min(1.0, (lastHp - hp) / max);
            redHit = Math.min(1.0F, 0.45F + lost * 1.5F);
            FxWorld.shake(mc.player.position(), 6 + (int) (lost * 10.0F), 0.5F + lost * 1.5F);
        }
        lastHp = hp;
        lastMaxHp = max;
        double ratio = hp / max;
        if (hp > 0.0 && ratio <= 0.3 && effects()) {
            if (--heartIn <= 0) {
                heartIn = ratio <= 0.15 ? 15 : 22;
                heart = 1.0F;
                play(SoundEvents.WARDEN_HEARTBEAT, 1.0F, 1.0F);
            }
        } else {
            heartIn = 0;
        }
    }

    // ---------------------------------------------------------------- 画面

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) {
            return;
        }
        long now = Util.getMillis();
        float pulse = 0.5F + 0.5F * Mth.sin(now / (dangerShown > 0.8F ? 90.0F : 160.0F));
        // 11月25日（CIの写真で見て濃くした）：明るい床の上でも分かるように
        float edge = Math.max(Math.max(heart * 0.8F, redHit * 0.9F), dangerShown * (0.45F + 0.35F * pulse));
        if (edge > 0.01F) {
            edges(graphics, width, height, Math.min(1.0F, edge), 0xD01818);
        }
        if (flash > 0.01F) {
            BossHpBar.fillAround(graphics, 0, 0, width, height, argb(flash * 0.55F, 0xFFFFFF));
        }
        if (introAge >= 0) {
            intro(graphics, mc.font, width, height, (long) ((introAge + partialTick) * 50.0F));
        }
        if (bannerAge >= 0) {
            banner(graphics, mc.font, width, height, (long) ((bannerAge + partialTick) * 50.0F));
        }
    }

    /** 画面のふち（外ほど濃い、何重もの枠）。 */
    private static void edges(GuiGraphics graphics, int width, int height, float alpha, int rgb) {
        int bands = 16;
        int thick = Math.max(2, Math.min(width, height) / 64);
        for (int i = 0; i < bands; i++) {
            float fall = 1.0F - i / (float) bands;
            int color = argb(alpha * (float) Math.pow(fall, 1.6) * 0.9F, rgb);
            int o = i * thick;
            if (o * 2 + thick * 2 >= Math.min(width, height)) {
                break;
            }
            // 12月9日：ボスのHPの帯の場所はよけて描く（低HPの赤いふちで、帯が読めなくなっていた）
            BossHpBar.fillAround(graphics, o, o, width - o, o + thick, color);
            BossHpBar.fillAround(graphics, o, height - o - thick, width - o, height - o, color);
            BossHpBar.fillAround(graphics, o, o + thick, o + thick, height - o - thick, color);
            BossHpBar.fillAround(graphics, width - o - thick, o + thick, width - o, height - o - thick, color);
        }
    }

    /** はじまり：上下の黒い帯と、ボスの名前・階の名前。 */
    private static void intro(GuiGraphics graphics, Font font, int width, int height, long t) {
        float in = Mth.clamp(t / 350.0F, 0.0F, 1.0F);
        float out = Mth.clamp((INTRO_TICKS * 50.0F - t) / 700.0F, 0.0F, 1.0F);
        float a = Math.min(in, out);
        int bar = Math.round(height * 0.1F * ease(a));
        if (bar > 0) {
            graphics.fill(0, 0, width, bar, argb(0.92F, 0x000000));
            graphics.fill(0, height - bar, width, height, argb(0.92F, 0x000000));
        }
        if (a <= 0.02F) {
            return;
        }
        int y = Math.round(height * 0.34F);
        String place = introPlace.getString();
        graphics.drawString(font, place, (width - font.width(place)) / 2, y - 18, argb(a, 0xE0E0E0), true);
        String name = introName.getString();
        // 12月10日（ご指示「戦闘中のUIが邪魔くさい」）：大きな字は、画面が狭いほど小さく
        float big = 2.6F * CombatHud.panelScale(height);
        float scale = big * (1.0F + 0.12F * (1.0F - ease(in)));
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2.0F, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, name, -font.width(name) / 2, 0, argb(a, accent), true);
        graphics.pose().popPose();
        int lineW = Math.round((font.width(name) * big + 60.0F) * ease(in));
        int under = Math.round(font.lineHeight * big) + 4;
        graphics.fill(width / 2 - lineW / 2, y + under, width / 2 + lineW / 2, y + under + 1, argb(a * 0.8F, accent));
    }

    /** 段階・追いこんだ の字。 */
    private static void banner(GuiGraphics graphics, Font font, int width, int height, long t) {
        float a = Math.min(Mth.clamp(t / 200.0F, 0.0F, 1.0F), Mth.clamp((BANNER_TICKS * 50.0F - t) / 600.0F, 0.0F, 1.0F));
        if (a <= 0.02F) {
            return;
        }
        String text = bannerText.getString();
        int y = Math.round(height * 0.25F);
        // 12月10日（ご指示「戦闘中のUIが邪魔くさい」）：段階の字は、画面が狭いほど小さく
        float big = 2.0F * CombatHud.panelScale(height);
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2.0F, y, 0.0F);
        graphics.pose().scale(big, big, 1.0F);
        graphics.drawString(font, text, -font.width(text) / 2, 0, argb(a, bannerColor), true);
        graphics.pose().popPose();
    }

    private static float ease(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - (1.0F - c) * (1.0F - c);
    }

    private static int argb(float alpha, int rgb) {
        int a = Mth.clamp(Math.round(alpha * 255.0F), 4, 255);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    // ---------------------------------------------------------------- 自動テスト・CI

    /** 今流しているボスの曲（なければ ""）。 */
    public static String playingTrack() {
        return track != null ? trackKey : "";
    }

    /** 11月26日：今のボスの曲を、音のエンジンが本当に鳴らしているか（音の出口がない・鳴らす口がないときは false）。 */
    public static boolean trackActive() {
        return track != null && Minecraft.getInstance().getSoundManager().isActive(track);
    }

    /** 11月26日：「曲を試しに聞く」の曲を、音のエンジンが鳴らしているか。 */
    public static boolean previewActive() {
        return preview != null && Minecraft.getInstance().getSoundManager().isActive(preview);
    }

    /** 11月26日：今の戦いで、鳴っていなくて曲をかけ直した回数。 */
    public static int trackRetries() {
        return retries;
    }

    /** 今の戦いのボス（なければ ""）。 */
    public static String currentBoss() {
        return bossKey;
    }

    /** はじまりの名前が出ている間か（そのあいだ、手がかりは出さない）。 */
    public static boolean introActive() {
        return introAge >= 0;
    }

    /** CIの写真：はじまりの名前が、すっかり出ている間か（出はじめと消えかけを除く）。 */
    public static boolean introShowing() {
        return introAge >= 10 && introAge < INTRO_TICKS - 16;
    }

    /** CIの写真：段階・追いこんだの字が、すっかり出ている間か。 */
    public static boolean bannerShowing() {
        return bannerAge >= 5 && bannerAge < BANNER_TICKS - 14;
    }
}
