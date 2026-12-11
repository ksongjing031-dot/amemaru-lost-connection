package jp.amemaru.lostconnection.equipment;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryItem;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.finale.EndingService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Phase 0-A 23章のユニーク装備のうち、その19の3の5（12月7日）で足した8つの「渡すとき」と「効き目」。台帳・刻印・継承者の称号・唯一性は
 * {@link UniqueService}（その19の3の4）。
 *
 * <table>
 *   <tr><th>ユニーク</th><th>入手（それぞれ「最初の一人」）</th><th>効き目</th><th>取引</th></tr>
 *   <tr><td>断ち切れぬ糸巻き（腕輪）</td><td>偉業：断絶の執行者（15階）の初撃破で「結び直し」をいちばん多くした人
 *       （{@code enemy.boss.Executor#onVictory}。同じ数なら、戦いへの貢献の多い人【補完】）</td>
 *       <td>結び直し：60秒に1回、15ブロック先までのダウン中の味方を、しゃがんで見つめると、すぐに起こす（{@link #farRetie}）</td>
 *       <td>取引不可</td></tr>
 *   <tr><td>観測者のまなざし（杖）</td><td>隠し条件：15階の観測記録7枚をすべて集め、観測所の窓の前の台座（召喚記録の台座）に触れる
 *       （{@link #touchObservatory}）</td><td>星図展開：ボスの予兆が、戦っている味方みなに0.5秒早く見える（{@link StarChart}）</td>
 *       <td>譲渡のみ可</td></tr>
 *   <tr><td>おかえりのしおり（お守り）</td><td>物語：記憶を失ったリリアに、最初に「ただいま」と言った人</td>
 *       <td>帰る場所：1日1回、パーティ全員でコネリアの大結晶の前へ戻れる（{@link #homeReturn}）</td><td>取引不可</td></tr>
 *   <tr><td>ポッカの五十年竿（釣り竿）</td><td>湖の主「記憶の主」を最初に釣った人</td>
 *       <td>呼び寄せ：16ブロック以内で釣っている全員の、珍しい魚が出やすい（{@link #lure}）</td><td>譲渡のみ可</td></tr>
 *   <tr><td>幸運の結び目（お守り）</td><td>隠し条件：ルーレットの「0」に一点賭けして、1日（進行日）に3回当てる</td>
 *       <td>幸運の連鎖：パーティのレアドロップの確率が、元の確率の+2%（{@link GearEffects#partyRareLuck}）</td><td>譲渡のみ可</td></tr>
 *   <tr><td>真眼の拡大鏡（装飾師の道具）</td><td>偉業：他人からの依頼で、完璧なアクセサリーを最初に仕上げた装飾師</td>
 *       <td>真眼：固定（ロック）に使う留め糸が1つ減る（{@link #lockSave}）</td><td>取引不可</td></tr>
 *   <tr><td>古代語の眼鏡「第一頁」（頭）</td><td>物語：古代記録を100%集めた最初の人に、エルネストが贈る（会話 {@code ernesto/first_page}）</td>
 *       <td>解読：塔の隠し文字が読め、隠し部屋の場所が分かる。持ち主が仲間を案内すれば仲間も入れる（{@code tower.DecipherService}）</td>
 *       <td>取引不可</td></tr>
 *   <tr><td>虹橋の旗（背中の飾り）</td><td>運営からの授与（{@code /amemaru admin unique give rainbow_banner <人>}）</td>
 *       <td>声援：エモートで、まわりの味方の移動の速さが10秒間+5%（{@code social.EmoteService}）</td><td>譲渡のみ可</td></tr>
 * </table>
 *
 * <p>渡したユニークには、サーバーの物語フラグ {@code amemaru:unique/<id>} も立てる（会話の条件で「まだ誰も持っていない」を見るため。
 * 管理者が台帳から消すと、フラグも消える）。</p>
 */
public final class UniqueGifts {
    public static final ResourceLocation SPOOL = AmemaruMod.id("unbroken_spool");
    public static final ResourceLocation GAZE = AmemaruMod.id("observer_gaze");
    public static final ResourceLocation BOOKMARK = AmemaruMod.id("okaeri_bookmark");
    public static final ResourceLocation ROD = AmemaruMod.id("pokka_rod");
    public static final ResourceLocation KNOT = AmemaruMod.id("lucky_knot");
    public static final ResourceLocation LOUPE = AmemaruMod.id("true_eye_loupe");
    public static final ResourceLocation FIRST_PAGE = AmemaruMod.id("first_page");
    public static final ResourceLocation BANNER = AmemaruMod.id("rainbow_banner");
    /** 古代記録（1〜19階）を100%集めた（本人の物語フラグ。エルネストの会話 {@code first_page} の条件）。 */
    public static final ResourceLocation RECORDS_COMPLETE = AmemaruMod.id("story/records_complete");
    /** 観測者のまなざしの台座（15階の、観測所の窓の前の「召喚記録」の台座）。 */
    public static final int GAZE_FLOOR = 15;
    public static final String GAZE_RELIC = "summoning";
    public static final int OBSERVATIONS = 7;
    /** 幸運の結び目：その日に「0」を当てる回数（本人の持ち物のデータに、進行日と回数）。 */
    public static final int ZERO_HITS = 3;
    private static final String ZERO_DAY = "AmemaruZeroDay";
    private static final String ZERO_COUNT = "AmemaruZeroHits";
    /** 呼び寄せ：届く距離と、珍しい魚の出やすさ【補完：1.5倍】。 */
    public static final double LURE_RANGE = 16.0;
    public static final double LURE = 1.5;
    /** おかえりのしおり：品に残す、使った進行日と、その日に使った回数（共鳴Ⅲで1日2回）。 */
    public static final String USED_DAY = "AmemaruHomeDay";
    public static final String USED_COUNT = "AmemaruHomeUses";
    /** 結び直し（断ち切れぬ糸巻き）：見つめる向きの許し（度）。 */
    public static final double RETIE_AIM_DEGREES = 14.0;
    private static final DustParticleOptions GOLD_THREAD = new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.32F), 0.9F);

    /** 世代を、手にしたときの章のものにするユニーク（いつ手にするか決まっていないもの）【補完】。 */
    public static final java.util.Set<String> FOLLOW_CHAPTER = java.util.Set.of("lucky_knot", "rainbow_banner");

    /** 結び直し：人ごとの、次に使える時（ゲームの時間）。 */
    private static final Map<UUID, Long> RETIE_READY = new HashMap<>();

    private UniqueGifts() {
    }

    /** 渡したユニークに立てる、サーバーの物語フラグ。 */
    public static ResourceLocation givenFlag(String unique) {
        return AmemaruMod.id("unique/" + unique);
    }

    // ================================================================ 渡す

    /** 品を作る（装備は決まった数値のユニーク、アクセサリーは抽選）。ないときは空。 */
    public static ItemStack create(ServerPlayer player, ResourceLocation itemId) {
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(stack);
        if (def != null) {
            GearData.roll(stack, def, snapshot.rules(), player.getRandom(), Rarity.UNIQUE, false, null);
        } else if (item instanceof AccessoryItem) {
            jp.amemaru.lostconnection.accessory.AccessoryDef acc = jp.amemaru.lostconnection.accessory.AccessoryDefs.get(stack);
            if (acc != null && FOLLOW_CHAPTER.contains(itemId.getPath())) {
                // 手にしたときの章の世代で、その章の5つ目の階の品と同じ強さ（あとで工房の「鍛え直し」で新しくできる）
                int chapter = Math.max(1, Math.min(4, ProgressionData.currentChapter(player.server)));
                jp.amemaru.lostconnection.accessory.AccessoryDef now = new jp.amemaru.lostconnection.accessory.AccessoryDef(acc.id(), acc.slot(),
                        chapter, acc.rarity(), acc.main(), acc.effects(), chapter * 5);
                jp.amemaru.lostconnection.accessory.AccessoryRoller.roll(stack, now, jp.amemaru.lostconnection.accessory.AccessoryRules.current(),
                        player.getRandom(), false, null, 0);
            } else {
                AccessoryService.ensureRolled(stack, player.getRandom());
            }
        }
        return stack;
    }

    /**
     * 品を作って、台帳に入れて（告知・称号）、渡す。もう持ち主がいれば何もしない。渡したら true。
     *
     * @param messageKey 本人へのひと言（null ならなし）
     */
    public static boolean give(ServerPlayer player, ResourceLocation itemId, String unique, @Nullable String messageKey, Object... args) {
        MinecraftServer server = player.server;
        if (UniqueService.Ledger.get(server).holder(unique) != null) {
            return false;
        }
        ItemStack stack = create(player, itemId);
        if (stack.isEmpty()) {
            return false;
        }
        UniqueService.obtain(player, List.of(stack), unique, true);
        StoryState.get(server).add(givenFlag(unique));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        if (messageKey != null) {
            player.sendSystemMessage(Component.translatable(messageKey, args).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return true;
    }

    /** 運営からの授与（管理者のコマンド）。一覧の品の最初の形（組の品はすべて）を渡す。渡したら true。 */
    public static boolean grant(ServerPlayer player, String unique) {
        UniqueService.Entry entry = UniqueService.entry(unique);
        if (entry == null || entry.items().isEmpty() || UniqueService.Ledger.get(player.server).holder(unique) != null) {
            return false;
        }
        if (entry.set()) {
            List<ItemStack> stacks = new ArrayList<>();
            for (ResourceLocation id : entry.items()) {
                ItemStack stack = create(player, id);
                if (!stack.isEmpty()) {
                    stacks.add(stack);
                }
            }
            if (stacks.isEmpty()) {
                return false;
            }
            UniqueService.obtain(player, stacks, unique, true);
            StoryState.get(player.server).add(givenFlag(unique));
            for (ItemStack stack : stacks) {
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
        } else if (!give(player, entry.items().get(0), unique, null)) {
            return false;
        }
        String key = BANNER.getPath().equals(unique) ? "message.amemaru.rainbow_banner.given" : "message.amemaru.unique.granted";
        player.sendSystemMessage(Component.translatable(key, entry.name()).withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** 管理者が台帳から消した：会話の条件のフラグも消す。 */
    public static void onForgotten(MinecraftServer server, String unique) {
        StoryState.get(server).remove(givenFlag(unique));
    }

    /** おかえりのしおり：記憶を失ったリリアに「ただいま」と言った（最初の一人に）。 */
    public static boolean giveBookmark(ServerPlayer player) {
        return give(player, BOOKMARK, "okaeri_bookmark", "message.amemaru.okaeri_bookmark.given");
    }

    /** 真眼の拡大鏡：依頼で、最初の完璧なアクセサリーを仕上げた装飾師に。 */
    public static boolean giveLoupe(ServerPlayer crafter) {
        return give(crafter, LOUPE, "true_eye_loupe", "message.amemaru.true_eye_loupe.given");
    }

    /** ポッカの五十年竿：湖の主を最初に釣った人に。 */
    public static boolean giveRod(ServerPlayer player) {
        return give(player, ROD, "pokka_rod", "message.amemaru.pokka_rod.given");
    }

    /** 断ち切れぬ糸巻き：執行者の初撃破で、結び直しをいちばん多くした人に（{@code count} は結び直した数）。 */
    public static boolean giveSpool(ServerPlayer player, int count) {
        return give(player, SPOOL, "unbroken_spool", "message.amemaru.unbroken_spool.given", count);
    }

    /** 古代語の眼鏡「第一頁」：古代記録を100%集めた人に、エルネストが（会話の働き {@code amemaru:unique_gift}）。 */
    public static boolean giveFirstPage(ServerPlayer player) {
        return give(player, FIRST_PAGE, "first_page", "message.amemaru.first_page.given");
    }

    /** 会話の働き {@code amemaru:unique_gift}（{@code unique}：ユニークの名前）。いまは「第一頁」だけ。 */
    public static boolean giftFromStory(ServerPlayer player, String unique) {
        if ("first_page".equals(unique)) {
            return giveFirstPage(player);
        }
        AmemaruMod.LOGGER.warn("[amemaru] unique_gift: unknown unique {}", unique);
        return false;
    }

    /** ルーレットの「0」に一点賭けして当てた。その日に3回で、幸運の結び目（最初の一人）。渡したら true。 */
    public static boolean onRouletteZero(ServerPlayer player) {
        int day = ProgressionData.currentDay(player.server);
        CompoundTag own = player.getPersistentData();
        int hits = own.getInt(ZERO_DAY) == day ? own.getInt(ZERO_COUNT) + 1 : 1;
        own.putInt(ZERO_DAY, day);
        own.putInt(ZERO_COUNT, hits);
        if (hits >= ZERO_HITS) {
            return give(player, KNOT, "lucky_knot", "message.amemaru.lucky_knot.given", hits);
        }
        player.displayClientMessage(Component.translatable("message.amemaru.lucky_knot.zero", hits).withStyle(ChatFormatting.GOLD), true);
        return false;
    }

    /** その日に「0」を当てた回数（自動テスト・確かめるとき）。 */
    public static int zeroHits(ServerPlayer player) {
        CompoundTag own = player.getPersistentData();
        return own.getInt(ZERO_DAY) == ProgressionData.currentDay(player.server) ? own.getInt(ZERO_COUNT) : 0;
    }

    /** 自動テスト：「0」の回数を消す。 */
    public static void clearZero(ServerPlayer player) {
        player.getPersistentData().remove(ZERO_DAY);
        player.getPersistentData().remove(ZERO_COUNT);
    }

    /**
     * 観測者のまなざし：15階の観測所の窓の前の台座（召喚記録の台座）に触れた（{@code tower.temple.TempleService#takeRelic} から。
     * 召喚記録を受け取ったあとも、触れられる）。観測記録7枚をすべて集めた最初の一人に。渡したら true。
     */
    public static boolean touchObservatory(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || UniqueService.Ledger.get(player.server).holder("observer_gaze") != null) {
            return false;
        }
        int have = observations(data);
        if (have < OBSERVATIONS) {
            if (have > 0) {
                player.displayClientMessage(Component.translatable("message.amemaru.observer_gaze.stars", have, OBSERVATIONS)
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return false;
        }
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 2.4, player.getZ(), 70, 1.4, 1.0, 1.4, 0.02);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 1.4F);
        return give(player, GAZE, "observer_gaze", "message.amemaru.observer_gaze.given");
    }

    /** 集めた観測記録の数（15階の遺物 observation_1〜7 の、本人の物語フラグ）。 */
    public static int observations(PlayerData data) {
        int n = 0;
        for (int i = 1; i <= OBSERVATIONS; i++) {
            if (data.getStory().has(AmemaruMod.id("story/f15_observation_" + i))) {
                n++;
            }
        }
        return n;
    }

    /** 古代記録（1〜19階）が100%になったら、本人の物語フラグを立てる（エルネストの会話「第一頁」の条件）。立てたら true。 */
    public static boolean checkRecords(ServerPlayer player, PlayerData data) {
        if (data.getStory().has(RECORDS_COMPLETE) || jp.amemaru.lostconnection.guild.RecordService.percent(data) < 100) {
            return false;
        }
        data.getStory().add(RECORDS_COMPLETE);
        AmemaruMod.LOGGER.info("[amemaru] {} collected every ancient record (100%)", player.getGameProfile().getName());
        return true;
    }

    // ================================================================ 効き目（品そのもの）

    /** 真眼：持ち物（手・持ち物）に真眼の拡大鏡があれば、固定の留め糸を1つ減らす（共鳴Ⅲなら2つ）。 */
    public static int lockSave(@Nullable ServerPlayer player) {
        ItemStack loupe = loupeOf(player);
        if (loupe.isEmpty()) {
            return 0;
        }
        return UniqueResonance.stage(loupe) >= 3 ? 2 : 1;
    }

    /** 持ち物の真眼の拡大鏡（なければ空）。 */
    public static ItemStack loupeOf(@Nullable ServerPlayer player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        Item loupe = ForgeRegistries.ITEMS.getValue(LOUPE);
        if (loupe == null || loupe == Items.AIR) {
            return ItemStack.EMPTY;
        }
        if (player.getOffhandItem().is(loupe)) {
            return player.getOffhandItem();
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(loupe)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 依頼の振り直しをした装飾師が拡大鏡を持っていれば、依頼の持ち主と一緒に使った（共鳴）。 */
    public static void onCommissionAttempt(ServerPlayer crafter, @Nullable UUID owner) {
        if (owner != null && !loupeOf(crafter).isEmpty()) {
            UniqueResonance.note(crafter, "true_eye_loupe", List.of(owner));
        }
    }

    /** 釣り上げた：五十年竿を手に持っていれば、そばで釣っている人と一緒に使った（共鳴）。 */
    public static void onFished(ServerPlayer player) {
        Item rod = ForgeRegistries.ITEMS.getValue(ROD);
        if (rod == null || !(player.getMainHandItem().is(rod) || player.getOffhandItem().is(rod))) {
            return;
        }
        List<UUID> near = new ArrayList<>();
        for (Player p : player.level().players()) {
            if (p != player && p.distanceTo(player) <= LURE_RANGE && p.fishing != null) {
                near.add(p.getUUID());
            }
        }
        UniqueResonance.note(player, "pokka_rod", near);
    }

    /** 呼び寄せ：16ブロック以内で、五十年竿を手に持って釣っている人がいれば（自分も）、珍しい魚の出やすさ（ふつうは1）。 */
    public static double lure(ServerPlayer player) {
        return lure(player, null);
    }

    /** {@link #lure(ServerPlayer)}。{@code among} は見る人（null ならワールドの人。自動テストからも渡す）。 */
    public static double lure(ServerPlayer player, @Nullable List<? extends Player> among) {
        Item rod = ForgeRegistries.ITEMS.getValue(ROD);
        if (rod == null || rod == Items.AIR) {
            return 1.0;
        }
        List<? extends Player> pool = among != null ? among : player.level().players();
        double best = 1.0;
        for (Player p : pool) {
            if (p.distanceTo(player) <= LURE_RANGE && p.fishing != null && (p.getMainHandItem().is(rod) || p.getOffhandItem().is(rod))) {
                // 12月7日（その19の3の6）：竿の共鳴の段階で、さらに出やすい
                ItemStack held = p.getMainHandItem().is(rod) ? p.getMainHandItem() : p.getOffhandItem();
                best = Math.max(best, 1.0 + (LURE - 1.0) * UniqueResonance.power(held));
            }
        }
        return best;
    }

    // ================================================================ 帰る場所（おかえりのしおり）

    /** 着けているアクセサリーの働き（固有スキルのキー。手に固有スキルの武器がないとき）。使えたら true。 */
    public static boolean useWorn(ServerPlayer player) {
        for (ItemStack stack : AccessoryService.equipped(player)) {
            if (stack.is(ForgeRegistries.ITEMS.getValue(BOOKMARK))) {
                return homeReturn(player, stack) > 0;
            }
        }
        player.displayClientMessage(Component.translatable("message.amemaru.unique.no_weapon").withStyle(ChatFormatting.RED), true);
        return false;
    }

    /**
     * 帰る場所：1日1回、パーティ全員（つながっていて、ダウンしていない・ボス戦や物語の場面の最中でない人）が、コネリアの大結晶の前
     * （大結晶を囲む輪。光の扉の側は空ける）へ戻る。使った本人がダウン中・ボス戦の最中なら使えない。戻した人数（使えなければ0）。
     */
    public static int homeReturn(ServerPlayer player, ItemStack stack) {
        int day = ProgressionData.currentDay(player.server);
        int perDay = UniqueResonance.stage(stack) >= 3 ? 2 : 1;
        if (stack.hasTag() && stack.getTag().contains(USED_DAY) && stack.getTag().getInt(USED_DAY) == day
                && Math.max(1, stack.getTag().getInt(USED_COUNT)) >= perDay) {
            player.displayClientMessage(Component.translatable("message.amemaru.okaeri_bookmark.used").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        Optional<Vec3> crystal = EndingService.crystal(player.server);
        if (crystal.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.amemaru.okaeri_bookmark.no_city").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        if (!canGoHome(player)) {
            player.displayClientMessage(Component.translatable("message.amemaru.okaeri_bookmark.cannot").withStyle(ChatFormatting.GRAY), true);
            return 0;
        }
        List<ServerPlayer> group = new ArrayList<>();
        group.add(player);
        for (ServerPlayer member : PartyService.onlineMembers(player)) {
            if (member != player && canGoHome(member)) {
                group.add(member);
            }
        }
        ServerLevel overworld = player.server.overworld();
        Vec3 center = crystal.get();
        int moved = 0;
        for (int i = 0; i < group.size(); i++) {
            ServerPlayer p = group.get(i);
            Vec3 spot = EndingService.gatherSpot(overworld, center, i);
            if (spot == null) {
                spot = center.add(0.0, 1.0, -EndingService.GATHER_RADIUS);
            }
            float yaw = (float) Math.toDegrees(Math.atan2(-(center.x - spot.x), center.z - spot.z));
            if (p.isPassenger()) {
                p.stopRiding();
            }
            p.teleportTo(overworld, spot.x, spot.y, spot.z, yaw, 0.0F);
            p.fallDistance = 0.0F;
            overworld.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 1.0, spot.z, 18, 0.4, 0.7, 0.4, 0.02);
            overworld.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.x, spot.y + 0.6, spot.z, 6, 0.4, 0.3, 0.4, 0.0);
            p.sendSystemMessage(Component.translatable("message.amemaru.okaeri_bookmark.home", player.getDisplayName())
                    .withStyle(ChatFormatting.GREEN));
            moved++;
        }
        overworld.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 1.2F);
        // 1日の回数（共鳴Ⅲで2回）：その日に使った回数を数える
        int uses = stack.hasTag() && stack.getTag().getInt(USED_DAY) == day ? stack.getTag().getInt(USED_COUNT) + 1 : 1;
        stack.getOrCreateTag().putInt(USED_DAY, day);
        stack.getOrCreateTag().putInt(USED_COUNT, uses);
        // 12月7日（その19の3の6）：一緒に帰った人と、一緒に使った（共鳴）
        UniqueResonance.noteWith(player, "okaeri_bookmark", group);
        AmemaruMod.LOGGER.info("[amemaru] {} used the Okaeri bookmark ({} returned)", player.getGameProfile().getName(), moved);
        return moved;
    }

    /** 大結晶の前へ戻れるか（ダウン中・ボス戦の最中・物語の場面の最中・観戦は戻らない）。 */
    private static boolean canGoHome(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        return data != null && !data.down().isDown() && !player.isSpectator() && BossRoom.fightingRoomOf(player) == null
                && !StoryEventManager.isPlaying(player);
    }

    // ================================================================ 結び直し（断ち切れぬ糸巻き）

    /**
     * ダウン中の {@code downed} を、断ち切れぬ糸巻きの「結び直し」で起こす人を探す（{@link DownHandler#tick} から毎 tick）：
     * 腕輪を着けて、しゃがんで、{@code threshold}（15）ブロック以内で、見つめている（向きの許し {@link #RETIE_AIM_DEGREES} 度・
     * 間に壁がない）人。使える時になっていれば、その人を返し、次に使える時を {@code percent}（60）秒後にする。いなければ null。
     */
    @Nullable
    public static ServerPlayer farRetie(ServerPlayer downed) {
        return farRetie(downed, null);
    }

    /** {@link #farRetie(ServerPlayer)}。{@code among} は起こせる人（null ならワールドの人。自動テストからも渡す）。 */
    @Nullable
    public static ServerPlayer farRetie(ServerPlayer downed, @Nullable List<ServerPlayer> among) {
        ServerLevel level = downed.serverLevel();
        long now = level.getGameTime();
        Vec3 target = downed.position().add(0.0, 0.4, 0.0);
        for (ServerPlayer other : among != null ? among : level.players()) {
            if (other == downed || !other.isShiftKeyDown() || !other.isAlive() || other.isSpectator() || DownHandler.isDown(other)) {
                continue;
            }
            double distance = other.getEyePosition().distanceTo(target);
            if (distance > 33.0) {
                continue;
            }
            SpecialEffect spool = GearEffects.best(other, SpecialEffect.Type.FAR_RETIE);
            if (spool == null || distance > spool.threshold() + 1.0) {
                continue;
            }
            Vec3 look = other.getViewVector(1.0F);
            Vec3 to = target.subtract(other.getEyePosition()).normalize();
            double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, look.dot(to)))));
            if (angle > RETIE_AIM_DEGREES || !other.hasLineOfSight(downed)) {
                continue;
            }
            long ready = RETIE_READY.getOrDefault(other.getUUID(), 0L);
            if (now < ready) {
                if (now % 20 == 0) {
                    other.displayClientMessage(Component.translatable("message.amemaru.unbroken_spool.cooldown", (ready - now + 19) / 20)
                            .withStyle(ChatFormatting.GRAY), true);
                }
                continue;
            }
            RETIE_READY.put(other.getUUID(), now + Math.round(spool.percent() * 20.0));
            drawThread(level, other, downed);
            // 12月7日（その19の3の6）：結び直した仲間と、一緒に使った（共鳴）
            UniqueResonance.note(other, "unbroken_spool", List.of(downed.getUUID()));
            other.sendSystemMessage(Component.translatable("message.amemaru.unbroken_spool.retie", downed.getDisplayName())
                    .withStyle(ChatFormatting.GOLD));
            downed.sendSystemMessage(Component.translatable("message.amemaru.unbroken_spool.retied_by", other.getDisplayName())
                    .withStyle(ChatFormatting.GOLD));
            AmemaruMod.LOGGER.info("[amemaru] {} retied {} with the unbroken spool ({} blocks)", other.getGameProfile().getName(),
                    downed.getGameProfile().getName(), String.format(java.util.Locale.ROOT, "%.1f", distance));
            return other;
        }
        return null;
    }

    /** 結び直しの金色の糸（手もとから、倒れた人まで）。 */
    private static void drawThread(ServerLevel level, ServerPlayer from, ServerPlayer to) {
        Vec3 a = from.position().add(0.0, 1.1, 0.0);
        Vec3 b = to.position().add(0.0, 0.4, 0.0);
        int steps = Math.max(4, (int) Math.ceil(a.distanceTo(b) * 3.0));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) steps);
            level.sendParticles(GOLD_THREAD, p.x, p.y + Math.sin(Math.PI * i / steps) * 0.6, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, from.getX(), from.getY(), from.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.5F);
    }

    /** 結び直しを、すぐ使えるようにする（自動テスト・管理者）。 */
    public static void resetRetie(UUID who) {
        RETIE_READY.remove(who);
    }
}
