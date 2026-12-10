package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.guild.GuildData;
import jp.amemaru.lostconnection.guild.QuestDef;
import jp.amemaru.lostconnection.guild.QuestDefs;
import jp.amemaru.lostconnection.guild.QuestService;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 17日目のクエスト「許しの鐘」と、23章のユニーク「呼び戻しの鐘（鈴杖）」（12月7日。Phase 0-A 23章「物語：17日目のセレナの告白の後、
 * 『許しの鐘』クエストを最初に終えた人にセレナが託す」「取引不可」）【補完】。
 *
 * <ul>
 *   <li>17日目から、セレナに話しかけると告白の場面（{@code town/serena_confession}）。終わると、クエスト「許しの鐘」が始まる</li>
 *   <li>クエストを終えた（{@link #onQuestCompleted}。{@code QuestService} から）人のうち、最初の人に鐘を託す：サーバーの台帳
 *       （{@link Ledger}。サーバーにひとつだけ）・品（刻まれた紋と、託された人の名前と日。取引できない）・サーバー全体への告知</li>
 *   <li>セレナとの会話の終わり（{@code amemaru:forgive_bell}。{@link #ceremony}）：クエストを終えていれば、セレナが清めた鐘を鳴らす場面。
 *       託された人には {@code town/recall_bell_given}、ほかの人には {@code town/forgive_bell_rung}（鐘を託した人の名前をチャットで）</li>
 * </ul>
 */
public final class RecallBellService {
    public static final ResourceLocation ITEM = AmemaruMod.id("recall_bell");
    public static final ResourceLocation QUEST = AmemaruMod.id("forgive_bell");
    public static final ResourceLocation SERENA = AmemaruMod.id("serena");
    /** 告白の場面を見た（本人）・だれかが見た（サーバー。Phase 0-A 11章の物語フラグ serena_confession）。 */
    public static final ResourceLocation CONFESSION = AmemaruMod.id("story/serena_confession");
    public static final ResourceLocation CONFESSION_SERVER = AmemaruMod.id("ch4/serena_confession");
    public static final ResourceLocation STARTED = AmemaruMod.id("story/forgive_bell_started");
    public static final ResourceLocation DONE = AmemaruMod.id("story/forgive_bell_done");
    public static final ResourceLocation RUNG = AmemaruMod.id("story/forgive_bell_rung");
    /** 鐘を託された（本人）。 */
    public static final ResourceLocation HOLDER_FLAG = AmemaruMod.id("story/recall_bell_holder");
    /** 鐘が託された（サーバー全体）。 */
    public static final ResourceLocation GIVEN = AmemaruMod.id("ch4/recall_bell_given");
    public static final ResourceLocation CONFESSION_EVENT = AmemaruMod.id("town/serena_confession");
    public static final ResourceLocation GIVEN_EVENT = AmemaruMod.id("town/recall_bell_given");
    public static final ResourceLocation RUNG_EVENT = AmemaruMod.id("town/forgive_bell_rung");
    /** 告白と、鐘の支度ができる日（0-A 8章「17日目」）。 */
    public static final int DAY = 17;
    /** 品の NBT（託された人の名前と日）。 */
    public static final String TAG = "RecallBell";

    private RecallBellService() {
    }

    // ================================================================ 台帳（サーバーにひとつ）

    /** 呼び戻しの鐘の台帳（だれに託したか）。 */
    public static final class Ledger extends SavedData {
        private static final String NAME = "amemaru_recall_bell";
        @Nullable
        private UUID holder;
        private String holderName = "";
        private int day;

        public static Ledger load(CompoundTag tag) {
            Ledger ledger = new Ledger();
            if (tag.hasUUID("holder")) {
                ledger.holder = tag.getUUID("holder");
            }
            ledger.holderName = tag.getString("holder_name");
            ledger.day = tag.getInt("day");
            return ledger;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (holder != null) {
                tag.putUUID("holder", holder);
            }
            tag.putString("holder_name", holderName);
            tag.putInt("day", day);
            return tag;
        }

        public static Ledger get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Ledger::load, Ledger::new, NAME);
        }

        public boolean given() {
            return holder != null;
        }

        @Nullable
        public UUID holder() {
            return holder;
        }

        public String holderName() {
            return holderName;
        }

        public int day() {
            return day;
        }

        public boolean isHolder(UUID player) {
            return player.equals(holder);
        }

        void assign(ServerPlayer player, int day) {
            holder = player.getUUID();
            holderName = player.getGameProfile().getName();
            this.day = day;
            setDirty();
        }

        /** 管理者：台帳を空にする（確かめ用）。 */
        public void clear() {
            holder = null;
            holderName = "";
            day = 0;
            setDirty();
        }
    }

    // ================================================================ 託す

    /** クエスト「許しの鐘」を終えた（{@code QuestService#complete} から）。最初に終えた人なら、鐘を託す。 */
    public static void onQuestCompleted(ServerPlayer player, PlayerData data) {
        Ledger ledger = Ledger.get(player.server);
        if (!ledger.given()) {
            give(player, data);
        }
    }

    /**
     * 鐘を託す（台帳・品・サーバー全体への告知）。もう託されていれば何もしない（false）。管理者からも。
     */
    public static boolean give(ServerPlayer player, @Nullable PlayerData data) {
        MinecraftServer server = player.server;
        Ledger ledger = Ledger.get(server);
        if (ledger.given()) {
            return false;
        }
        int day = ProgressionData.get(server).day();
        ItemStack stack = stack(player, day);
        if (stack.isEmpty()) {
            return false;
        }
        ledger.assign(player, day);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        StoryState.get(server).add(GIVEN);
        if (data != null) {
            data.getStory().add(HOLDER_FLAG);
            data.markDirty(PlayerData.SYNC_STORY);
        }
        player.displayClientMessage(Component.translatable("message.amemaru.recall_bell.given").withStyle(ChatFormatting.AQUA), false);
        ProgressionService.broadcast(server, Component.translatable("message.amemaru.recall_bell.given_all", player.getDisplayName()),
                AnnouncementS2C.Kind.STORY);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8F, 1.6F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 30, 0.6, 0.6, 0.6, 0.02);
        AmemaruMod.LOGGER.info("[amemaru] Serena entrusted the Recall Bell to {} (day {})", player.getGameProfile().getName(), day);
        return true;
    }

    /** 鐘の品（ユニーク・数値は決まった値・取引できない・託された人の名前と日）。 */
    public static ItemStack stack(ServerPlayer holder, int day) {
        Item item = ForgeRegistries.ITEMS.getValue(ITEM);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(stack);
        if (def != null) {
            GearData.roll(stack, def, snapshot.rules(), holder.getRandom(), Rarity.UNIQUE, false, null);
        }
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(GearData.BOUND, true);
        CompoundTag own = new CompoundTag();
        own.putString("holder", holder.getGameProfile().getName());
        own.putInt("day", day);
        tag.put(TAG, own);
        return stack;
    }

    // ================================================================ 鐘を鳴らす（セレナとの会話の終わり）

    /**
     * セレナとの会話の終わり（{@code amemaru:forgive_bell}）。クエストを終えていれば、鐘を鳴らす場面（一人一度）。終えていなければ、
     * 足りないものを伝える。
     */
    public static void ceremony(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        if (!data.getStory().has(STARTED)) {
            player.displayClientMessage(Component.translatable("message.amemaru.forgive_bell.not_started").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (data.getStory().has(RUNG)) {
            return;
        }
        if (!data.getStory().has(DONE)) {
            player.displayClientMessage(Component.translatable("message.amemaru.forgive_bell.not_done", missing(player, data))
                    .withStyle(ChatFormatting.GRAY), false);
            return;
        }
        data.getStory().add(RUNG);
        data.markDirty(PlayerData.SYNC_STORY);
        Ledger ledger = Ledger.get(player.server);
        boolean holder = ledger.isHolder(player.getUUID());
        StoryEventManager.play(player, holder ? GIVEN_EVENT : RUNG_EVENT, false);
        if (!holder && ledger.given()) {
            player.displayClientMessage(Component.translatable("message.amemaru.recall_bell.taken", ledger.holderName())
                    .withStyle(ChatFormatting.GRAY), false);
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.6F, 1.7F);
    }

    /** まだ果たしていない目標の文（「、」でつなぐ）。 */
    static String missing(ServerPlayer player, PlayerData data) {
        QuestDef def = QuestDefs.get(QUEST);
        GuildData.QuestProgress progress = data.getGuild().quest(QUEST);
        if (def == null || progress == null) {
            return "";
        }
        List<String> out = new ArrayList<>();
        for (int i = 0; i < def.objectives().size(); i++) {
            QuestDef.Objective o = def.objectives().get(i);
            int have = QuestService.objectiveValue(player, def, i, progress);
            if (have < o.count()) {
                String text = QuestService.objectiveText(o).getString();
                out.add(o.count() > 1 ? text + " " + have + "/" + o.count() : text);
            }
        }
        return String.join("、", out);
    }
}
