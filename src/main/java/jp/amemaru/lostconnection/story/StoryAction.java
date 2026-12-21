package jp.amemaru.lostconnection.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import jp.amemaru.lostconnection.job.JobService;
import jp.amemaru.lostconnection.npc.NpcEntity;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.TowerService;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 会話の選択肢・場面・ストーリーイベントの「処理」（Phase 0-B 6章「actions：フラグを立てる、親密度を上げる、アイテムを渡す、
 * クエストを始める、店を開く、CPを足す など」のうち Phase 5 の分）。
 *
 * <ul>
 *   <li>{@code amemaru:set_flags}：物語フラグを立てる・消す（{@code scope} が {@code player} なら本人だけ、{@code server} なら全体）</li>
 *   <li>{@code amemaru:roster}：冒険者名簿に名前を書く（オープニングの終わり。Phase 0-A 8章「目覚めたばかりのプレイヤーの名前を尋ね、名簿に書き込む」）</li>
 *   <li>{@code amemaru:open_job_screen}：職業の登録の画面を開く（ギルドの受付。Phase 0-A 7章）</li>
 *   <li>{@code amemaru:open_floor_select}：塔の門で行く階を選ぶ画面を開く（門番）</li>
 *   <li>{@code amemaru:guide}：はじめの手引きに知らせる（{@code event}）</li>
 *   <li>{@code amemaru:play_event}：ストーリーイベントの演出を流す</li>
 *   <li>{@code amemaru:give_item}：アイテムを渡す</li>
 *   <li>{@code amemaru:close}：会話を終える</li>
 *   <li>Phase 6 その3：{@code amemaru:open_guild}（ギルドの窓口。{@code tab}）・{@code amemaru:start_quest}・{@code amemaru:report_quest}
 *       （クエストを受ける・報告する。{@code quest}）・{@code amemaru:bond}（親密度を足す。{@code npc}・{@code amount}）・
 *       {@code amemaru:give_record_book}（記録帳を渡す）・{@code amemaru:decipher_records}（古代記録を解読する）・
 *       {@code amemaru:grant_title}（称号を与える。{@code title}）・{@code amemaru:open_titles}（称号の一覧）・
 *       {@code amemaru:open_record_book}（記録帳）・{@code amemaru:open_connections}（縁帳）・{@code amemaru:open_donation}（露店の寄付）</li>
 *   <li>Phase 7 その2：{@code amemaru:open_fishing}（ポッカ爺の釣り具屋の画面。{@code tab}：dex・sell・trade・tournament）・
 *       {@code amemaru:rent_rod}（竿を借りる）</li>
 *   <li>Phase 7 その3：{@code amemaru:open_casino}（カジノの画面。{@code tab}：roulette・highlow・cashier・prizes。11月27日に魚レースはやめた）</li>
 *   <li>Phase 7 その4：{@code amemaru:open_restaurant}（ペトラ・ポムの料理屋の画面）</li>
 *   <li>11月25日（7日目）：{@code amemaru:greet_lilia}（リリアに「ただいま」と声をかける。{@link jp.amemaru.lostconnection.npc.LiliaMemoryService}）</li>
 *   <li>12月7日（19日目）：{@code amemaru:battle_roster}（ガルドの会話。{@code role}：main・defense・support・none で決戦の役割、
 *       {@code gate}：sever・oblivion・silence・null・auto で四門の担当を決める。{@link jp.amemaru.lostconnection.town.BattleRoster}）・
 *       {@code amemaru:open_restaurant} の {@code stall}（前夜祭の屋台。決戦用の料理だけ）・{@code amemaru:noa_feather}（ノアの決戦前夜の
 *       言葉で、ノアとの親密度が一番高い人に「天門の羽根」を渡す。{@link jp.amemaru.lostconnection.town.NoaFeatherService}）・
 *       {@code amemaru:knight_names}（ガルドの依頼「団員の名前」を受ける）・{@code amemaru:ember_oath}（依頼を最初に終えた人に、旧団長の剣と盾
 *       「誓いの残り火」を託す。{@link jp.amemaru.lostconnection.town.KnightOathService}）・
 *       {@code amemaru:unique_gift}（12月7日。その19の3の5：{@code unique} のユニーク装備を、まだ誰も持っていなければ渡す。いまは
 *       {@code first_page}〈古代記録を100%集めた人に、エルネストが贈る古代語の眼鏡「第一頁」〉だけ。
 *       {@link jp.amemaru.lostconnection.equipment.UniqueGifts#giftFromStory}）</li>
 *   <li>12月8日（20日目）：{@code amemaru:battle_repair}（最終決戦の間、工房のドランが、身につけている装備をただで直す。ひとり10分に1回。
 *       {@link jp.amemaru.lostconnection.town.BattleDayService#repairByDoran}）</li>
 *   <li>12月14日：{@code amemaru:finale_rematch}（ガルドの会話。2回目からの最終決戦。{@code do}：start〈呼びかける。{@code minutes} 分後に
 *       出陣式〉・join〈加わる〉・leave〈加わるのをやめる〉・cancel〈呼びかけを取りやめる〉。
 *       {@link jp.amemaru.lostconnection.tower.finale.FinaleRematch}）</li>
 *   <li>12月20日：{@code amemaru:open_workshop}（工房の店主に作業を頼む画面。{@code workshop}：weapon・armor・accessory。
 *       {@link jp.amemaru.lostconnection.workshop.WorkshopKeeperService}）</li>
 *   <li>12月21日（設計書の施設の担当NPCを街に置いた）：{@code amemaru:open_storage}（倉庫番ハーヴィの窓口から個人倉庫の画面。
 *       {@code access}：box〈預けた品〉・contract〈契約・広げる〉・receive〈届いた品〉）・{@code amemaru:open_market}（市場監督フィンの
 *       小屋から取引所。露店も借りられる）・{@code amemaru:open_replay}（教会の見習いティナから「これまでの記録」＝記憶の再生の一覧）・
 *       {@code amemaru:gambler_drink}（カジノの前の「酒に飲まれたギャンブラー」に度数の高いお酒を1本渡す。その日の当たり台のヒントが
 *       1つ進む。{@link jp.amemaru.lostconnection.casino.GamblerService}）</li>
 *   <li>12月21日：{@code amemaru:town_event}（日程表の催し。{@code do}：open〈催しの受付の画面。{@code tab}〉・memory_talk〈記憶の帰還祭の
 *       思い出話を聞いた〉・showcase〈転職のお披露目〉・lecture〈エルネストの講義を聞く〉・crystal_answer〈大結晶前の問いの答え。
 *       {@code answer}：1〜4〉。{@link jp.amemaru.lostconnection.town.events.TownEvents}）</li>
 * </ul>
 * 大結晶の「記憶の再生」で見返すときは、処理を行わない（見るだけ）。
 */
public record StoryAction(String type, JsonObject params) {
    private static final Set<String> TYPES = Set.of("amemaru:town_event", "amemaru:set_flags", "amemaru:roster", "amemaru:open_job_screen",
            "amemaru:open_floor_select", "amemaru:guide", "amemaru:play_event", "amemaru:give_item", "amemaru:close",
            "amemaru:open_guild", "amemaru:start_quest", "amemaru:report_quest", "amemaru:bond", "amemaru:give_record_book",
            "amemaru:decipher_records", "amemaru:grant_title", "amemaru:open_titles", "amemaru:open_record_book",
            "amemaru:open_connections", "amemaru:open_donation", "amemaru:open_fishing", "amemaru:rent_rod",
            "amemaru:open_casino", "amemaru:open_restaurant", "amemaru:greet_lilia", "amemaru:open_gacha", "amemaru:twin_forge",
            "amemaru:forgive_bell", "amemaru:battle_roster", "amemaru:noa_feather", "amemaru:knight_names", "amemaru:ember_oath",
            "amemaru:unique_gift", "amemaru:battle_repair", "amemaru:open_shop", "amemaru:finale_rematch", "amemaru:open_workshop",
            "amemaru:open_storage", "amemaru:open_market", "amemaru:open_replay", "amemaru:gambler_drink");
    /** 12月14日：{@code amemaru:finale_rematch} の {@code do}。 */
    private static final Set<String> REMATCH_DOS = Set.of("start", "join", "leave", "cancel");
    /** 12月21日：{@code amemaru:open_storage} の {@code access}（倉庫番の窓口から開く倉庫の画面）。 */
    private static final Set<String> STORAGE_ACCESS = Set.of("box", "contract", "receive");

    public static List<StoryAction> parseList(JsonArray array) {
        List<StoryAction> list = new ArrayList<>();
        for (int i = 0; i < array.size(); i++) {
            JsonObject json = Json.asObject(array.get(i), "actions");
            String type = Json.parseId(Json.string(json, "type"), "actions.type").toString();
            if (!TYPES.contains(type)) {
                throw new DefinitionException("「actions」の「" + type + "」は知らない処理です（使えるのは " + String.join("・", TYPES) + "）");
            }
            if (type.equals("amemaru:town_event")) {
                // 12月21日：日程表の催し。do がなければ・知らなければ定義の誤り
                jp.amemaru.lostconnection.town.events.TownEvents.checkAction(json);
            }
            if (type.equals("amemaru:open_shop")) {
                Json.id(json, "shop");   // 12月14日：NPC の店。shop（店の定義の ID）がなければ定義の誤り
            }
            if (type.equals("amemaru:open_workshop")
                    && jp.amemaru.lostconnection.workshop.WorkshopType.byId(Json.string(json, "workshop")) == null) {
                // 12月20日：工房の店主に頼む画面。workshop がなければ・知らなければ定義の誤り
                throw new DefinitionException("「amemaru:open_workshop」の「workshop」は weapon・armor・accessory のどれかです（「"
                        + Json.string(json, "workshop") + "」）");
            }
            if (type.equals("amemaru:open_storage") && !STORAGE_ACCESS.contains(Json.optionalString(json, "access", "box"))) {
                // 12月21日：倉庫番の窓口から開く倉庫の画面。access を知らなければ定義の誤り
                throw new DefinitionException("「amemaru:open_storage」の「access」は box・contract・receive のどれかです（「"
                        + Json.optionalString(json, "access", "box") + "」）");
            }
            if (type.equals("amemaru:set_flags")) {
                Json.idList(json, "add");
                Json.idList(json, "remove");
            }
            if (type.equals("amemaru:finale_rematch")) {
                // 12月14日：2回目からの最終決戦。do がなければ・知らなければ定義の誤り
                String what = Json.string(json, "do");
                if (!REMATCH_DOS.contains(what)) {
                    throw new DefinitionException("「amemaru:finale_rematch」の「do」は start・join・leave・cancel のどれかです（「" + what + "」）");
                }
                Json.optionalInt(json, "minutes", jp.amemaru.lostconnection.tower.finale.FinaleRematch.SOON_MINUTES, 1,
                        jp.amemaru.lostconnection.tower.finale.FinaleRematch.MAX_MINUTES);
            }
            list.add(new StoryAction(type, json));
        }
        return List.copyOf(list);
    }

    public boolean closes() {
        return type.equals("amemaru:close");
    }

    /** 処理を行う（{@code npc} は話しているNPC。オープニングの役者のように、NPCがいないときは null）。 */
    public void run(ServerPlayer player, @Nullable NpcEntity npc) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        switch (type) {
            case "amemaru:set_flags" -> {
                boolean server = "server".equals(Json.optionalString(params, "scope", "player"));
                StoryState state = StoryState.get(player.server);
                for (ResourceLocation flag : Json.idList(params, "add")) {
                    if (server) {
                        state.add(flag);
                    } else if (data != null) {
                        data.getStory().add(flag);
                    }
                }
                for (ResourceLocation flag : Json.idList(params, "remove")) {
                    if (server) {
                        state.remove(flag);
                    } else if (data != null) {
                        data.getStory().remove(flag);
                    }
                }
            }
            case "amemaru:roster" -> OpeningService.onRoster(player);
            case "amemaru:open_job_screen" -> {
                // NPCの前（受付のリリア）か、本人のいる所（オープニングの大結晶のそば）で開く
                BlockPos at = npc != null ? npc.blockPosition() : player.blockPosition();
                JobService.openJobScreen(player, at, true);
            }
            case "amemaru:open_floor_select" -> TowerService.openFloorSelect(player, true);
            case "amemaru:guide" -> GuideService.event(player, Json.optionalString(params, "event", ""));
            case "amemaru:play_event" -> {
                ResourceLocation event = Json.optionalId(params, "event");
                if (event != null) {
                    StoryEventManager.play(player, event, false);
                }
            }
            case "amemaru:give_item" -> {
                ResourceLocation id = Json.optionalId(params, "item");
                Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
                if (item != null) {
                    ItemStack stack = new ItemStack(item, Json.optionalInt(params, "count", 1, 1, 64));
                    if (!player.getInventory().add(stack)) {
                        player.drop(stack, false);
                    }
                }
            }
            // ---- Phase 6 その3：ギルド・クエスト・親密度・古代記録・称号
            case "amemaru:open_guild" -> jp.amemaru.lostconnection.guild.GuildService.openGuild(player,
                    Json.optionalString(params, "tab", "quests"));
            case "amemaru:greet_lilia" -> jp.amemaru.lostconnection.npc.LiliaMemoryService.greet(player);
            case "amemaru:start_quest" -> {
                ResourceLocation quest = Json.optionalId(params, "quest");
                if (quest != null) {
                    jp.amemaru.lostconnection.guild.QuestService.accept(player, quest, npc == null ? null : npc.npcId());
                }
            }
            // 12月21日：日程表の催し（受付の画面・記憶の帰還祭の思い出話・転職のお披露目・講義・大結晶前の問いの答え）
            case "amemaru:town_event" -> jp.amemaru.lostconnection.town.events.TownEvents.runAction(player, params);
            case "amemaru:report_quest" -> {
                ResourceLocation quest = Json.optionalId(params, "quest");
                jp.amemaru.lostconnection.guild.QuestService.report(player, quest, npc == null ? null : npc.npcId());
            }
            case "amemaru:bond" -> {
                ResourceLocation who = Json.optionalId(params, "npc");
                if (who == null && npc != null) {
                    who = npc.npcId();
                }
                if (who != null) {
                    jp.amemaru.lostconnection.guild.BondService.add(player, who, Json.optionalInt(params, "amount", 0, -1000, 1000),
                            "dialogue");
                }
            }
            case "amemaru:give_record_book" -> jp.amemaru.lostconnection.guild.RecordService.giveBook(player);
            case "amemaru:unique_gift" -> jp.amemaru.lostconnection.equipment.UniqueGifts.giftFromStory(player,
                    Json.optionalString(params, "unique", ""));
            case "amemaru:decipher_records" -> jp.amemaru.lostconnection.guild.RecordService.decipher(player);
            case "amemaru:grant_title" -> {
                ResourceLocation title = Json.optionalId(params, "title");
                if (title != null) {
                    jp.amemaru.lostconnection.guild.TitleService.grant(player, title, "dialogue");
                }
            }
            case "amemaru:open_titles" -> jp.amemaru.lostconnection.guild.GuildService.openTitles(player);
            case "amemaru:open_record_book" -> jp.amemaru.lostconnection.guild.RecordService.openBook(player);
            case "amemaru:open_connections" -> jp.amemaru.lostconnection.guild.GuildService.openConnections(player);
            case "amemaru:open_donation" -> jp.amemaru.lostconnection.guild.StallDonation.open(player);
            case "amemaru:open_fishing" -> jp.amemaru.lostconnection.fishing.FishingService.openShop(player,
                    Json.optionalString(params, "tab", "dex"), false);
            case "amemaru:rent_rod" -> jp.amemaru.lostconnection.fishing.FishingService.rentRod(player);
            // 12月14日：NPC の店（ギルドの窓口のリリア・ポッカの釣り具屋）。shop は店の定義の ID
            case "amemaru:open_shop" -> jp.amemaru.lostconnection.economy.ShopService.openFromNpc(player,
                    Json.id(params, "shop"));
            case "amemaru:open_casino" -> jp.amemaru.lostconnection.casino.CasinoService.open(player,
                    Json.optionalString(params, "tab", "roulette"), false);
            case "amemaru:open_restaurant" -> {
                if (Json.optionalBoolean(params, "stall", false)) {
                    jp.amemaru.lostconnection.town.RestaurantService.openStall(player);
                } else {
                    jp.amemaru.lostconnection.town.RestaurantService.open(player, false);
                }
            }
            // 11月27日：祈願所の巫女（ガチャ）
            case "amemaru:open_gacha" -> jp.amemaru.lostconnection.gacha.GachaService.open(player,
                    Json.optionalString(params, "banner", ""), false);
            // 12月1日：14日目の剣の仕上げ（ドランとの二人打ち。武器工房の炉の間の金床で）
            case "amemaru:twin_forge" -> jp.amemaru.lostconnection.town.TwinForgeService.start(player);
            // 12月7日：17日目のクエスト「許しの鐘」の報告のあと、セレナが清めた鐘を鳴らす（最初に終えた人には鐘を託す場面）
            case "amemaru:forgive_bell" -> jp.amemaru.lostconnection.town.RecallBellService.ceremony(player);
            // 12月7日：19日目のノアの決戦前夜の言葉で、ノアとの親密度が一番高い人に「天門の羽根」を渡す（23章）
            case "amemaru:noa_feather" -> jp.amemaru.lostconnection.town.NoaFeatherService.offer(player);
            // 12月7日：ガルドの依頼「団員の名前」を受ける（結晶騎士団の遺品11個の回収）
            case "amemaru:knight_names" -> jp.amemaru.lostconnection.town.KnightOathService.startQuest(player);
            // 12月7日：19日目、ガルドの依頼を最初に終えた人に、旧団長の剣と盾「誓いの残り火」を託す（23章）
            case "amemaru:ember_oath" -> jp.amemaru.lostconnection.town.KnightOathService.oath(player);
            // 12月8日：20日目、最終決戦の間のドランの修理（身につけている装備を、ただで直す。ひとり10分に1回）
            case "amemaru:battle_repair" -> jp.amemaru.lostconnection.town.BattleDayService.repairByDoran(player);
            // 12月20日：工房の店主（ドラン・ベルタ・オーレリアン）に作業を頼む画面
            case "amemaru:open_workshop" -> jp.amemaru.lostconnection.workshop.WorkshopKeeperService.open(player, npc,
                    jp.amemaru.lostconnection.workshop.WorkshopType.byId(Json.optionalString(params, "workshop", "")));
            // 12月21日：倉庫番ハーヴィの窓口（倉庫の画面は、ハーヴィの足もとから離れすぎると閉じる。NPC がいなければ開かない）
            case "amemaru:open_storage" -> {
                if (npc != null) {
                    jp.amemaru.lostconnection.economy.StorageService.open(player, npc.blockPosition(),
                            switch (Json.optionalString(params, "access", "box")) {
                                case "contract" -> jp.amemaru.lostconnection.economy.StorageService.Access.CONTRACT;
                                case "receive" -> jp.amemaru.lostconnection.economy.StorageService.Access.RECEIVE;
                                default -> jp.amemaru.lostconnection.economy.StorageService.Access.BOX;
                            });
                }
            }
            // 12月21日：市場監督フィンの小屋（小屋の近くなので、露店を借りる・露店で安く買うこともできる）
            case "amemaru:open_market" -> jp.amemaru.lostconnection.economy.MarketService.open(player,
                    jp.amemaru.lostconnection.economy.MarketService.Mode.BOOTH, 0);
            // 12月21日：教会の見習いティナの「これまでの記録」（大結晶の記憶の石と同じ、記憶の再生の一覧）
            case "amemaru:open_replay" -> StoryEventManager.openReplayList(player);
            // 12月21日：カジノの前の「酒に飲まれたギャンブラー」に、度数の高いお酒を渡す
            case "amemaru:gambler_drink" -> jp.amemaru.lostconnection.casino.GamblerService.drink(player, npc);
            // 12月14日：2回目からの最終決戦（ガルドの会話）
            case "amemaru:finale_rematch" -> {
                switch (Json.optionalString(params, "do", "")) {
                    case "start" -> jp.amemaru.lostconnection.tower.finale.FinaleRematch.start(player, Json.optionalInt(params, "minutes",
                            jp.amemaru.lostconnection.tower.finale.FinaleRematch.SOON_MINUTES, 1,
                            jp.amemaru.lostconnection.tower.finale.FinaleRematch.MAX_MINUTES));
                    case "join" -> jp.amemaru.lostconnection.tower.finale.FinaleRematch.join(player);
                    case "leave" -> jp.amemaru.lostconnection.tower.finale.FinaleRematch.leave(player);
                    case "cancel" -> jp.amemaru.lostconnection.tower.finale.FinaleRematch.cancel(player);
                    default -> {
                    }
                }
            }
            // 12月7日：19日目の四門の担当と、前夜祭の決戦の役割（ガルドの会話）
            case "amemaru:battle_roster" -> {
                String gate = Json.optionalString(params, "gate", "");
                if (!gate.isEmpty()) {
                    jp.amemaru.lostconnection.town.FestivalService.setGate(player, gate);
                }
                String role = Json.optionalString(params, "role", "");
                if (!role.isEmpty()) {
                    jp.amemaru.lostconnection.town.FestivalService.setRole(player,
                            "none".equals(role) ? null : jp.amemaru.lostconnection.town.BattleRoster.Role.byId(role));
                }
            }
            default -> {
                // close は会話の側で扱う
            }
        }
    }
}
