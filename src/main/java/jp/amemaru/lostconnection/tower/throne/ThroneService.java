package jp.amemaru.lostconnection.tower.throne;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.StoryEventManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * 10階「忘却の玉座」の玉座と、女王の書簡（11月30日。22章「9階の隠し部屋にある女王の書簡3通を、女王を倒す前に玉座へ届けた人が、
 * ユニーク「イゼルナの雫」の隠し条件」）【補完】。
 *
 * <ul>
 *   <li>9階の女王の書斎で受け取った書簡（{@code queen_letter_1〜3}）を手に持って、玉座の座を右クリックすると、玉座へ届ける（書簡は
 *       玉座に置かれる。人ごと・1通ずつ）。女王を倒したことのある人が届けても、もう受け取る人はいない（数えない）</li>
 *   <li>3通そろうと、本人のフラグ {@link #LETTERS_DONE}。女王と戦っている間なら、女王の手が止まる（{@code ForgottenQueen}）</li>
 *   <li>女王を倒した参加者のうち、{@link #LETTERS_DONE} の人に、ユニーク「イゼルナの雫」を渡す（一度だけ。取引できない）</li>
 *   <li>手がかり：書簡の三通目の説明「この手紙は、女王のもとへ届けるべきなのかもしれない」・前庭の侍従の控えの札
 *       「陛下への書簡は、玉座へお届けすること」</li>
 * </ul>
 */
public final class ThroneService {
    public static final ResourceLocation LETTERS_DONE = AmemaruMod.id("story/queen_letters_delivered");
    /** 女王を倒したことがある（人ごと）。 */
    public static final ResourceLocation QUEEN_BEATEN = AmemaruMod.id("story/queen_beaten");
    public static final ResourceLocation DROP_GIVEN = AmemaruMod.id("story/izelna_drop_given");
    public static final ResourceLocation IZELNA_DROP = AmemaruMod.id("izelna_drop");

    private ThroneService() {
    }

    /** 届けた印（{@code n} 通目。1〜3）。 */
    public static ResourceLocation deliveredFlag(int n) {
        return AmemaruMod.id("story/queen_letter_" + n + "_delivered");
    }

    /** その品が女王の書簡なら、何通目か（でなければ 0）。 */
    public static int letterOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals(AmemaruMod.MOD_ID) || !id.getPath().startsWith("queen_letter_")) {
            return 0;
        }
        try {
            int n = Integer.parseInt(id.getPath().substring("queen_letter_".length()));
            return n >= 1 && n <= 3 ? n : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** 届けた書簡の数。 */
    public static int delivered(PlayerData data) {
        int n = 0;
        for (int i = 1; i <= 3; i++) {
            n += data.getStory().has(deliveredFlag(i)) ? 1 : 0;
        }
        return n;
    }

    /** 玉座の座を右クリックした。 */
    public static void useSeat(ServerPlayer player, int floor, BlockPos pos) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        ItemStack held = player.getMainHandItem();
        int n = letterOf(held);
        if (n == 0) {
            int count = delivered(data);
            ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.ANCIENT,
                    Component.translatable("message.amemaru.throne.title").getString(),
                    Component.translatable(count > 0 ? "message.amemaru.throne.seat_letters" : "message.amemaru.throne.seat", count).getString(),
                    140));
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 0.6F);
            return;
        }
        if (data.getStory().has(QUEEN_BEATEN)) {
            player.displayClientMessage(Component.translatable("message.amemaru.throne.too_late").withStyle(ChatFormatting.GRAY), false);
            return;
        }
        ResourceLocation flag = deliveredFlag(n);
        if (data.getStory().has(flag)) {
            player.displayClientMessage(Component.translatable("message.amemaru.throne.already", n).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        held.shrink(1);
        data.getStory().add(flag);
        level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.2F, 0.8F);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 20, 0.4, 0.3, 0.4, 0.03);
        int count = delivered(data);
        player.displayClientMessage(Component.translatable("message.amemaru.throne.delivered", n, count).withStyle(ChatFormatting.LIGHT_PURPLE),
                false);
        AmemaruMod.LOGGER.info("[amemaru] {} delivered the queen's letter {} to the throne ({}/3)", player.getGameProfile().getName(), n, count);
        if (count >= 3 && !data.getStory().has(LETTERS_DONE)) {
            data.getStory().add(LETTERS_DONE);
            StoryEventManager.play(player, AmemaruMod.id("floor10/letters"), false);
            jp.amemaru.lostconnection.enemy.boss.ForgottenQueen.onLettersDelivered(player);
        }
        data.markDirty(PlayerData.SYNC_STORY);
    }

    /** 女王を倒した参加者へ（{@code ForgottenQueen#onVictory} から）。書簡を届けた人に、イゼルナの雫を渡す。 */
    public static void onQueenBeaten(ServerLevel level, List<ServerPlayer> winners) {
        for (ServerPlayer player : winners) {
            PlayerData data = PlayerDataCapability.get(player).orElse(null);
            if (data == null) {
                continue;
            }
            if (data.getStory().has(LETTERS_DONE) && !data.getStory().has(DROP_GIVEN)) {
                data.getStory().add(DROP_GIVEN);
                giveDrop(level, player);
            }
            data.getStory().add(QUEEN_BEATEN);
            data.markDirty(PlayerData.SYNC_STORY);
        }
    }

    /** イゼルナの雫を渡す（取引できない）。管理者からも。 */
    public static void giveDrop(ServerLevel level, ServerPlayer player) {
        Item item = ForgeRegistries.ITEMS.getValue(IZELNA_DROP);
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            return;
        }
        ItemStack stack = new ItemStack(item);
        AccessoryService.ensureRolled(stack, level.random);
        stack.getOrCreateTag().putBoolean(GearData.BOUND, true);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, "",
                Component.translatable("message.amemaru.throne.drop_line").getString(), 120));
        ProgressionService.broadcast(level.getServer(), Component.translatable("message.amemaru.throne.drop", player.getDisplayName()),
                AnnouncementS2C.Kind.BOSS);
        AmemaruMod.LOGGER.info("[amemaru] {} received Izelna's Drop", player.getGameProfile().getName());
    }
}
