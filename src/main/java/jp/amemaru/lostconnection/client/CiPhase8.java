package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.forest.LostWoodsService;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * 自動の確認の写真（Phase 8 その1：2階「忘れられた森」）の段取り：迷いの森の鐘を鳴らす・出口の方でこだまを聞く・
 * 正しい灯台に結び目の灯を置く・品を手に持つ。
 */
final class CiPhase8 {
    /** p8_bench で置いた作業台。 */
    private static BlockPos bench;

    private CiPhase8() {
    }

    private static void routeAction(ServerPlayer player, String what) {
        ServerLevel level = player.serverLevel();
        net.minecraft.world.phys.AABB near = player.getBoundingBox().inflate(16.0);
        if ("kit_follow".equals(what)) {
            for (jp.amemaru.lostconnection.enemy.AmemaruMob mob : level.getEntitiesOfClass(jp.amemaru.lostconnection.enemy.AmemaruMob.class, near,
                    m -> m instanceof jp.amemaru.lostconnection.enemy.RescueKid kid && kid.isKid())) {
                jp.amemaru.lostconnection.tower.RouteService.onKidInteract(player, mob);
                return;
            }
        } else if ("break_roots".equals(what)) {
            // 古樹の根元の節を2つとも折る（高い枝の節が落ちる）
            int broken = 0;
            for (jp.amemaru.lostconnection.enemy.boss.OldWardKnot knot : level.getEntitiesOfClass(
                    jp.amemaru.lostconnection.enemy.boss.OldWardKnot.class, near.inflate(24.0),
                    k -> !k.seed() && k.index() != jp.amemaru.lostconnection.enemy.boss.OldWard.KNOT_BRANCH)) {
                knot.kill();
                broken++;
            }
            if (broken > 0) {
                return;
            }
        } else if ("burn_seed".equals(what)) {
            for (jp.amemaru.lostconnection.enemy.boss.OldWardKnot seed : level.getEntitiesOfClass(
                    jp.amemaru.lostconnection.enemy.boss.OldWardKnot.class, near.inflate(16.0), jp.amemaru.lostconnection.enemy.boss.OldWardKnot::seed)) {
                for (jp.amemaru.lostconnection.enemy.boss.OldWard ward : level.getEntitiesOfClass(jp.amemaru.lostconnection.enemy.boss.OldWard.class,
                        near.inflate(40.0))) {
                    player.teleportTo(level, seed.getX() + 2.5, seed.getY(), seed.getZ(), 90.0F, 30.0F);
                    ward.burnSeed(seed, player);
                    return;
                }
            }
        }
        jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] route action {}: nothing to do", what);
    }

    /** その種類の行なら true（first のときだけ動かす）。 */
    static boolean action(Minecraft minecraft, String[] shot, boolean first) {
        String kind = shot[0];
        if (!List.of("p8_bell", "p8_listen", "p8_knot", "p8_hold", "p8_valve", "p8_bench", "p8_bench_open", "p8_charm", "p8_necklace",
                "p8_bracelet", "p8_clasp", "p8_forge", "p8_lock", "p8_bossfx", "p8_tooltip", "p8_say", "p8_settings", "p8_tips", "p8_eat", "p8_tabs",
                "p8_song", "p8_route", "p8_archive", "p8_lab", "p8_festival", "p8_finale")
                .contains(kind)) {
            return false;
        }
        if (!first) {
            return true;
        }
        switch (kind) {
            // 鐘の南2マスに立って鐘を鳴らす（結び目の灯ももらえる）
            case "p8_bell" -> CiPhase3.onServer(minecraft, player -> withWoods(player, shot[3], (def, woods, level) -> {
                BlockPos bell = def.world(woods.bell());
                player.teleportTo(level, bell.getX() + 0.5, bell.getY(), bell.getZ() + 2.5, 180.0F, 10.0F);
                LostWoodsService.ringBell(player, def.number(), woods.id(), bell);
            }));
            // 間違いの出口の灯台のそば（鐘から十分はなれた所）に立って、こだまの方角を聞く
            case "p8_listen" -> CiPhase3.onServer(minecraft, player -> withWoods(player, shot[3], (def, woods, level) -> {
                int correct = woods.exits().indexOf(woods.correctExit());
                FloorFeatures.Exit other = woods.exits().get((correct + woods.exits().size() - 1) % woods.exits().size());
                BlockPos post = def.world(other.post());
                player.teleportTo(level, post.getX() - 1.5, post.getY(), post.getZ() + 0.5, 180.0F, 0.0F);
            }));
            // 正しい灯台の南に立って、結び目の灯を置く（区画がつながり、灯台が灯る）
            case "p8_knot" -> CiPhase3.onServer(minecraft, player -> withWoods(player, shot[3], (def, woods, level) -> {
                FloorFeatures.Exit exit = woods.correctExit();
                if (exit == null) {
                    return;
                }
                BlockPos post = def.world(exit.post());
                player.teleportTo(level, post.getX() + 0.5, post.getY(), post.getZ() + 3.5, 180.0F, 18.0F);
                LostWoodsService.placeKnot(player, def.number(), woods.id(), woods.exits().indexOf(exit), post);
            }));
            case "p8_hold" -> CiPhase3.onServer(minecraft, player -> CiGear.hold(player, "-".equals(shot[3]) ? null : shot[3], null));
            // 11月30日（2階の道中・ボス）：いちばん近い子ギツネを右クリックしたことにする（kit_follow）・いちばん近い芽吹きの種を、
            // 手に持った森番の灯で焼く（burn_seed）
            case "p8_route" -> CiPhase3.onServer(minecraft, player -> routeAction(player, shot[3]));
            // 11月25日：ボス戦の曲の確かめ。11月26日から、CIの機械は鳴った音をファイルに録るので、音のエンジンが曲を鳴らしているか
            // （active）と、その時刻（clock。録った音の何秒めか）も書く。録った音に、そのボスの曲が入っているかは tools/ci/boss_audio.py が確かめる
            case "p8_bossfx" -> jp.amemaru.lostconnection.AmemaruMod.LOGGER.info(
                    "[amemaru-ci] boss fx ({}): boss={} track={} active={} retries={} master={} volume={} clock={}", shot[3],
                    BossFx.currentBoss(), BossFx.playingTrack(), BossFx.trackActive(), BossFx.trackRetries(),
                    minecraft.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER),
                    jp.amemaru.lostconnection.core.config.ClientConfig.bossMusicVolume(), System.currentTimeMillis());
            // 11月25日：着ている頭と胴の品の説明文を並べて描く（「一式の効果 今 4/4」を撮る。「-」で閉じる）
            case "p8_tooltip" -> {
                if ("-".equals(shot[3]) || minecraft.player == null) {
                    // 11月25日：何もない画面にすると、写真の途中で自動テストが始まる（6階の写真が止まった原因）。CIの間は何も描かない画面へ
                    minecraft.setScreen(CiScreenshots.screenAfterClose());
                } else {
                    minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                    minecraft.setScreen(new CiPhase3.TooltipScreen(List.of(
                            minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).copy(),
                            minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).copy())));
                }
            }
            // 11月26日：見た目と音の設定の画面を開く（open）・「曲を試しに聞く」を押したのと同じ（preview。2階のボスの曲）・閉じる（-）
            case "p8_settings" -> {
                if ("-".equals(shot[3])) {
                    // 試しに聞いている曲は止めない（10秒流れて、ひとりでに消える。録った音で確かめる）
                    minecraft.setScreen(CiScreenshots.screenAfterClose());
                } else if ("preview".equals(shot[3])) {
                    boolean started = BossFx.preview("old_ward", 10);
                    jp.amemaru.lostconnection.AmemaruMod.LOGGER.info(
                            "[amemaru-ci] boss fx (preview): boss=old_ward track={} active={} retries=0 master={} volume={} clock={}",
                            started ? "old_ward" : "", BossFx.previewActive(),
                            minecraft.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER),
                            jp.amemaru.lostconnection.core.config.ClientConfig.bossMusicVolume(), System.currentTimeMillis());
                } else {
                    minecraft.setScreen(new jp.amemaru.lostconnection.client.screen.SettingsScreen(CiScreenshots.screenAfterClose()));
                }
            }
            // 11月25日：7階の合言葉の扉の前で、チャットに言葉を打ったのと同じ（サーバーの PassphraseService.say）
            case "p8_say" -> CiPhase3.onServer(minecraft, player -> jp.amemaru.lostconnection.AmemaruMod.LOGGER.info(
                    "[amemaru-ci] passphrase \"{}\": {}", shot[3], jp.amemaru.lostconnection.tower.iceforest.PassphraseService.say(player, shot[3])));
            // 11月29日：品の説明文を2つ並べて描く（「名前,名前」。「-」で閉じる）。キャンディーの説明を撮る
            case "p8_tips" -> {
                if ("-".equals(shot[3])) {
                    minecraft.setScreen(CiScreenshots.screenAfterClose());
                } else {
                    List<net.minecraft.world.item.ItemStack> stacks = new java.util.ArrayList<>();
                    for (String name : shot[3].split(",")) {
                        net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                                jp.amemaru.lostconnection.AmemaruMod.id(name));
                        if (item != null) {
                            stacks.add(new net.minecraft.world.item.ItemStack(item));
                        }
                    }
                    minecraft.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                    minecraft.setScreen(new CiPhase3.TooltipScreen(stacks));
                }
            }
            // 11月29日：キャンディーを食べたのと同じ（サーバーで使う。効き目の印が右上に出る）
            case "p8_eat" -> CiPhase3.onServer(minecraft, player -> {
                net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                        jp.amemaru.lostconnection.AmemaruMod.id(shot[3]));
                jp.amemaru.lostconnection.item.ConsumableDef def = item == null ? null
                        : jp.amemaru.lostconnection.item.ConsumableDefs.get(jp.amemaru.lostconnection.AmemaruMod.id(shot[3]));
                if (def != null) {
                    player.getCooldowns().removeCooldown(item);
                    jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] eat {}: {}", shot[3],
                            jp.amemaru.lostconnection.item.ConsumableService.consume(player, new net.minecraft.world.item.ItemStack(item), def));
                }
            });
            // 11月29日：クリエイティブの6つのタブの中身（先頭の品）を並べた確かめの画面（「-」で閉じる）
            case "p8_tabs" -> minecraft.setScreen("-".equals(shot[3]) ? CiScreenshots.screenAfterClose() : new TabsScreen());
            // 12月7日（19日目）：前夜祭のおひらきのあと、ログアウトしたときのリリアの一言（farewell）・縁帳（connections）・
            // 料理屋の札（regular：いつもの料理。ほかは決戦の料理）
            case "p8_festival" -> {
                if ("farewell".equals(shot[3])) {
                    ClientFestival.ciFarewell();
                } else if ("connections".equals(shot[3])) {
                    CiPhase3.onServer(minecraft, jp.amemaru.lostconnection.guild.GuildService::openConnections);
                } else if (shot[3].startsWith("hold:")) {
                    // 12月7日：持ち物の中の、受け取った品（名前の入った品）を手に持つ
                    String path = shot[3].substring(5);
                    CiPhase3.onServer(minecraft, player -> holdFromInventory(player, path));
                } else if (shot[3].startsWith("offhand:")) {
                    // 12月7日：持ち物の中の、受け取った品（盾）を、もう一方の手に持つ
                    String path = shot[3].substring(8);
                    CiPhase3.onServer(minecraft, player -> offhandFromInventory(player, path));
                } else if (shot[3].startsWith("wear:")) {
                    // 12月7日：持ち物の中の、受け取ったアクセサリーを留め具の枠に着ける（先に「p8_clasp +」）
                    String path = shot[3].substring(5);
                    CiPhase3.onServer(minecraft, player -> wearClasp(player, path));
                } else if (minecraft.screen instanceof jp.amemaru.lostconnection.client.screen.RestaurantScreen screen) {
                    screen.ciFestivalTab(!"regular".equals(shot[3]));
                }
            }
            // 12月7日（その19の2）：最終決戦の支援。key は「結び」キー（その19の2の2）。pray はしゃがむ（シフトを押したまま。教会の祈り）・stand は立つ・deposit は
            // パンを補給結晶へ入れる（支援隊）・take は前線の補給箱からひとつ受け取る（本隊）・wave は零化の波が大結晶へ届いたのと同じ
            // （NULL のいるコアの間を離れていても）
            case "p8_finale" -> {
                switch (shot[3]) {
                    // シフトのキーを押したままにし、サーバーの側でもしゃがんでいることにする（キーが届かない画面でも数えられるように）
                    case "pray" -> {
                        minecraft.options.keyShift.setDown(true);
                        CiPhase3.onServer(minecraft, player -> player.setShiftKeyDown(true));
                    }
                    case "stand" -> {
                        minecraft.options.keyShift.setDown(false);
                        CiPhase3.onServer(minecraft, player -> player.setShiftKeyDown(false));
                    }
                    case "wave" -> CiPhase3.onServer(minecraft, player -> jp.amemaru.lostconnection.tower.finale.FinaleService.zeroWave(
                            player.server));
                    // 12月7日（その19の2の2）：「結び」キーを押したのと同じ（問いかけの間は答えの画面・結びの間は結ぶ）
                    case "key" -> ClientFinale.onMusubiKey();
                    case "deposit" -> CiPhase3.onServer(minecraft, player -> jp.amemaru.lostconnection.AmemaruMod.LOGGER.info(
                            "[amemaru-ci] finale deposit: {}", jp.amemaru.lostconnection.tower.finale.FinaleSupport.deposit(player,
                                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 16))));
                    case "take" -> CiPhase3.onServer(minecraft, player -> {
                        jp.amemaru.lostconnection.tower.finale.FinaleSupport.resetCooldowns();
                        jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] finale take: {}",
                                jp.amemaru.lostconnection.tower.finale.FinaleSupport.take(player));
                    });
                    default -> jp.amemaru.lostconnection.AmemaruMod.LOGGER.warn("[amemaru-ci] unknown finale action {}", shot[3]);
                }
            }
            // 11月29日：4階のボスの選律の歌を、遊ぶ人と同じに歩いて踏む（光った床を見て覚え、体を動かして乗る）。
            // eager は光ったらすぐ向かう（歌の途中から踏み始める）、after は聞き終えてから。終わりは await_song で待つ
            case "p8_song" -> startSongWalk(minecraft, "eager".equals(shot[3]));
            // 11月24日：ロックオンのキー（B）を1回押したのと同じ（見ている敵をロック。照準の印と名前・距離・HPを撮る）
            case "p8_lock" -> TargetLock.ciPress(minecraft);
            // 11月24日：お守りの枠に付ける（「-」で外す）。5階のユニーク「第七の門鍵」の、体に表示するモデルを撮る
            case "p8_charm" -> CiPhase3.onServer(minecraft, player -> CiPhase3.setCurio(player,
                    jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM,
                    "-".equals(shot[3]) ? net.minecraft.world.item.ItemStack.EMPTY : CiPhase3.accessory(shot[3], 1, 1.0)));
            // 11月30日：首飾りの枠に着ける（10階のユニーク「イゼルナの雫」。「-」で外す）
            case "p8_necklace" -> CiPhase3.onServer(minecraft, player -> CiPhase3.setCurio(player,
                    jp.amemaru.lostconnection.accessory.AccessorySlot.NECKLACE,
                    "-".equals(shot[3]) ? net.minecraft.world.item.ItemStack.EMPTY : CiPhase3.accessory(shot[3], 1, 1.0)));
            // 11月30日：腕輪の枠に着ける（10階のアクセサリー「氷華の腕輪」。「-」で外す）
            case "p8_bracelet" -> CiPhase3.onServer(minecraft, player -> CiPhase3.setCurio(player,
                    jp.amemaru.lostconnection.accessory.AccessorySlot.BRACELET,
                    "-".equals(shot[3]) ? net.minecraft.world.item.ItemStack.EMPTY : CiPhase3.accessory(shot[3], 1, 1.0)));
            // 12月1日：留め具の枠に着ける（11階のアクセサリー「歯車の留め具」）。留め具の枠は11日目に開くので、「+」で撮る間だけ
            // 枠を1つ足し（CI だけの印）、品の名前で着け、「-」で外し、「close」で足した枠を消す
            case "p8_clasp" -> CiPhase3.onServer(minecraft, player -> clasp(player, shot[3]));
            // 12月1日（12階）：双つの炉。「炉:数」：その炉の金床を、次の拍から数だけ打つ（ひとりなので、ふいごはひとりでに動く）
            case "p8_forge" -> CiPhase3.onServer(minecraft, player -> {
                String[] parts = shot[3].split(":");
                jp.amemaru.lostconnection.tower.forge.ForgeService.ciHits(player, 12, parts[0],
                        parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
            });
            // 12月1日（13階）：記録の欠片を拾う（「collect:記録:番号」）・再構成台を使う（「terminal」）
            case "p8_archive" -> CiPhase3.onServer(minecraft, player -> {
                String[] parts = shot[3].split(":");
                if ("terminal".equals(parts[0])) {
                    jp.amemaru.lostconnection.tower.archive.ArchiveService.useTerminal(player, 13);
                } else if (parts.length >= 3) {
                    jp.amemaru.lostconnection.tower.archive.ArchiveService.collect(player, 13, parts[1], Integer.parseInt(parts[2]));
                }
            });
            // 12月1日（14階）：封印盤を構える（「arm:封印盤」）・構えの時間を切らして警報を鳴らす（「expire:封印盤」）
            case "p8_lab" -> CiPhase3.onServer(minecraft, player -> {
                String[] parts = shot[3].split(":");
                if (parts.length < 2) {
                    return;
                }
                if ("arm".equals(parts[0])) {
                    jp.amemaru.lostconnection.tower.lab.BulkheadService.arm(player, 14, parts[1]);
                } else if ("expire".equals(parts[0])) {
                    jp.amemaru.lostconnection.tower.lab.BulkheadService.testExpireIn(14, parts[1], player.serverLevel().getGameTime(), 1);
                }
            });
            // Phase 8 その2：3階の水門のハンドルの前（2マス）に立って、回す（「組:0か1」）
            case "p8_valve" -> CiPhase3.onServer(minecraft, player -> turnValve(player, shot[3]));
            // Phase 8 その2：目の前（北へ1ブロック）に工房の作業台（armor・weapon・accessory）を置き、次の行で開く
            case "p8_bench" -> {
                bench = minecraft.player == null ? null : minecraft.player.blockPosition().north(1);
                if (bench != null) {
                    CiScreenshots.runCommand(minecraft, "setblock " + bench.getX() + " " + bench.getY() + " " + bench.getZ()
                            + " amemaru:" + shot[3] + "_workbench[facing=south]");
                }
            }
            case "p8_bench_open" -> {
                if (bench != null) {
                    CiPhase3.useWorkbench(minecraft, bench);
                }
            }
            default -> {
            }
        }
        return true;
    }

    /** 地面の印（{@link jp.amemaru.lostconnection.entity.GroundMarker}）が見えている。 */
    // ---------------------------------------------------------------- 11月29日：歩いて音の床を踏む

    /** 歩いて音の床を踏んでいる途中（なければ null）。 */
    private static SongWalk walk;

    private static final class SongWalk {
        final boolean eager;
        final List<BlockPos> plates;
        final net.minecraft.world.phys.Vec3 center;
        /** 光った順の床の番号（見て覚えた歌）。 */
        final List<Integer> heard = new java.util.ArrayList<>();
        /** 歌の長さ（サーバーのボスから。人がメッセージの「N音」を見るのと同じ）。 */
        volatile int length;
        int lastLit = -1;
        int next;
        int quiet;
        int ticks;
        int finishTicks = -1;
        /**
         * 時計（ナノ秒）：前の tick・床の上で止まりはじめた時・最後の音が光った時。11月29日：CI の機械の画面は 1 秒に 10 tick ほどしか
         * 進まず、tick で数えると、歩く速さも待ち時間も、サーバー（1 秒に 20 tick。答えの時間を数える）の半分になって、答えの 20 秒に
         * 間に合わなかった。歩く速さ・床の上で待つ時間・聞き終えたと見る時間は、本当の時間で決める。
         */
        long lastNanos;
        long dwellSince = -1;
        long lastHeardNanos;
        @javax.annotation.Nullable
        net.minecraft.world.phys.Vec3 waypoint;
        int goingTo = -1;

        SongWalk(boolean eager, List<BlockPos> plates, net.minecraft.world.phys.Vec3 center) {
            this.eager = eager;
            this.plates = plates;
            this.center = center;
        }
    }

    private static void startSongWalk(Minecraft minecraft, boolean eager) {
        FloorDef def = FloorDefs.byNumber(4);
        if (def == null || def.bossRoom() == null) {
            jp.amemaru.lostconnection.AmemaruMod.LOGGER.warn("[amemaru-ci] song walk: no floor 4");
            return;
        }
        List<BlockPos> plates = new java.util.ArrayList<>();
        for (BlockPos local : def.features().bossMarks(jp.amemaru.lostconnection.enemy.boss.Cantare.PLATES)) {
            plates.add(def.world(local));
        }
        SongWalk w = new SongWalk(eager, plates, def.world(def.bossRoom().arenaCenter()));
        walk = w;
        CiPhase3.onServer(minecraft, player -> {
            for (jp.amemaru.lostconnection.enemy.boss.Cantare boss : player.serverLevel().getEntitiesOfClass(
                    jp.amemaru.lostconnection.enemy.boss.Cantare.class, player.getBoundingBox().inflate(60.0))) {
                w.length = boss.testNotes().length;
            }
            jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] song walk {}: start (length {})", eager ? "eager" : "after", w.length);
        });
    }

    /** await_song：毎 tick 呼ぶ。歩き終えたら（または時間切れ）true。 */
    static boolean songWalkTick(Minecraft minecraft) {
        SongWalk w = walk;
        net.minecraft.client.player.LocalPlayer player = minecraft.player;
        if (w == null || player == null || minecraft.level == null) {
            return true;
        }
        w.ticks++;
        long now = System.nanoTime();
        double dt = w.lastNanos == 0 ? 0.05 : Math.max(0.03, Math.min(0.12, (now - w.lastNanos) / 1.0E9));
        w.lastNanos = now;
        // 光った床を見る（歌の間は、今歌っている音の床だけが光る）
        int lit = -1;
        int count = 0;
        for (int i = 0; i < w.plates.size(); i++) {
            net.minecraft.world.level.block.state.BlockState state = minecraft.level.getBlockState(w.plates.get(i));
            if (state.hasProperty(jp.amemaru.lostconnection.tower.temple.TempleBlocks.LIT)
                    && state.getValue(jp.amemaru.lostconnection.tower.temple.TempleBlocks.LIT)) {
                lit = i;
                count++;
            }
        }
        if (w.length > 0 && w.heard.size() < w.length && count == 1 && lit != w.lastLit) {
            w.heard.add(lit);
            w.lastLit = lit;
            w.quiet = 0;
            w.lastHeardNanos = now;
            jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] song walk heard {} (tick {})", lit, w.ticks);
        } else {
            w.quiet++;
        }
        boolean open = false;
        for (net.minecraft.world.entity.Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof jp.amemaru.lostconnection.enemy.boss.Cantare boss && boss.open()) {
                open = true;
            }
        }
        if (open || w.ticks > 20 * 50 || (w.finishTicks >= 0 && w.ticks - w.finishTicks > 30)) {
            jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] song walk {}: open={} heard={} stepped={} ticks={}",
                    w.eager ? "eager" : "after", open, w.heard, w.next, w.ticks);
            walk = null;
            return true;
        }
        // 聞き終えてから：歌がそろって鳴り終える（最後の音が光ってから 1.6 秒。1音 1 秒と、歌い終えるまでの 0.5 秒）まで待つ
        boolean mayGo = w.eager || (w.length > 0 && w.heard.size() >= w.length && now - w.lastHeardNanos > 1_600_000_000L);
        if (!mayGo || w.next >= w.heard.size()) {
            if (w.length > 0 && w.next >= w.length && w.finishTicks < 0) {
                w.finishTicks = w.ticks;
            }
            return false;
        }
        BlockPos plate = w.plates.get(w.heard.get(w.next));
        net.minecraft.world.phys.Vec3 goal = new net.minecraft.world.phys.Vec3(plate.getX() + 0.5, player.getY(), plate.getZ() + 0.5);
        if (w.goingTo != w.next) {
            // 向かう床が変わった：部屋の真ん中（ボスの下）を通るなら、真ん中から8ブロックの所へ寄り道する（ほかの音の床は踏まない）
            w.goingTo = w.next;
            w.waypoint = null;
            net.minecraft.world.phys.Vec3 from = player.position().subtract(w.center).multiply(1, 0, 1);
            net.minecraft.world.phys.Vec3 to = goal.subtract(w.center).multiply(1, 0, 1);
            if (from.lengthSqr() > 1.0 && to.lengthSqr() > 1.0 && from.normalize().dot(to.normalize()) < -0.5) {
                net.minecraft.world.phys.Vec3 side = new net.minecraft.world.phys.Vec3(-from.z, 0, from.x).normalize().scale(8.0);
                w.waypoint = w.center.add(side.x, 0, side.z);
            }
        }
        net.minecraft.world.phys.Vec3 aim = w.waypoint != null ? w.waypoint : goal;
        double dx = aim.x - player.getX();
        double dz = aim.z - player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (w.waypoint != null && dist < 0.6) {
            w.waypoint = null;
            return false;
        }
        if (w.waypoint == null && dist < 0.3) {
            // 床の上で止まって待つ（サーバーが数えるのは、乗って 0.4 秒たってから。届くまでの間も見て 0.65 秒）
            player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
            if (w.dwellSince < 0) {
                w.dwellSince = now;
            } else if (now - w.dwellSince >= 650_000_000L) {
                jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru-ci] song walk stepped {} (plate {}, tick {})", w.next, w.heard.get(w.next), w.ticks);
                w.dwellSince = -1;
                w.next++;
            }
            return false;
        }
        // 歩く（1 秒に 5 ブロック。走るのと同じくらい。体を動かすので、サーバーには歩いたのと同じ位置が届き、床の entityInside が呼ばれる）
        double speed = Math.min(5.0 * dt, dist);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.move(net.minecraft.world.entity.MoverType.SELF, new net.minecraft.world.phys.Vec3(dx / dist * speed, 0.0, dz / dist * speed));
        return false;
    }

    static boolean anyGroundMarker(Minecraft minecraft) {
        if (minecraft.level == null) {
            return false;
        }
        for (net.minecraft.world.entity.Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof jp.amemaru.lostconnection.entity.GroundMarker) {
                return true;
            }
        }
        return false;
    }

    /** 12月7日：持ち物の中の、その品（このModの品の名前）を、選んでいる手持ちの枠と入れかえて手に持つ。 */
    private static void holdFromInventory(ServerPlayer player, String path) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        int slot = findInInventory(inventory, path);
        if (slot < 0 || slot == inventory.selected) {
            return;
        }
        net.minecraft.world.item.ItemStack held = inventory.getItem(inventory.selected);
        inventory.setItem(inventory.selected, inventory.getItem(slot));
        inventory.setItem(slot, held);
    }

    /** 12月7日：持ち物の中の、その品を、もう一方の手（盾の手）に持つ（それまで持っていた物は、その枠へ）。 */
    private static void offhandFromInventory(ServerPlayer player, String path) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        int slot = findInInventory(inventory, path);
        if (slot < 0) {
            return;
        }
        net.minecraft.world.item.ItemStack off = player.getOffhandItem().copy();
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, inventory.getItem(slot));
        inventory.setItem(slot, off);
    }

    /** 12月7日：持ち物の中の、その品を留め具の枠に着ける（持ち物からは取り出す）。 */
    private static void wearClasp(ServerPlayer player, String path) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        int slot = findInInventory(inventory, path);
        if (slot < 0) {
            return;
        }
        net.minecraft.world.item.ItemStack stack = inventory.removeItemNoUpdate(slot);
        CiPhase3.setCurio(player, jp.amemaru.lostconnection.accessory.AccessorySlot.CLASP, stack);
    }

    private static int findInInventory(net.minecraft.world.entity.player.Inventory inventory, String path) {
        net.minecraft.resources.ResourceLocation id = jp.amemaru.lostconnection.AmemaruMod.id(path);
        for (int i = 0; i < inventory.items.size(); i++) {
            net.minecraft.world.item.ItemStack stack = inventory.items.get(i);
            if (!stack.isEmpty() && id.equals(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem()))) {
                return i;
            }
        }
        return -1;
    }

    /** CI だけで足す留め具の枠の印（11日目の前でも、撮る間だけ着けられるように）。 */
    private static final java.util.UUID CI_CLASP = java.util.UUID.fromString("5b0f3c2a-8e41-4d7a-a6f3-1c9e2d7b4a10");

    /** 留め具の枠：「+」で枠を足す・「close」で足した枠を消す・「-」で外す・それ以外は品の名前（その品を着ける）。 */
    private static void clasp(ServerPlayer player, String what) {
        jp.amemaru.lostconnection.accessory.AccessorySlot slot = jp.amemaru.lostconnection.accessory.AccessorySlot.CLASP;
        String id = slot.curiosId();
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            switch (what) {
                case "+" -> handler.getStacksHandler(id).ifPresent(stacks -> {
                    if (stacks.getSlots() == 0) {
                        handler.addTransientSlotModifier(id, CI_CLASP, "amemaru:ci_clasp", 1.0,
                                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION);
                        stacks.update();
                    }
                });
                case "close" -> handler.getStacksHandler(id).ifPresent(stacks -> {
                    handler.removeSlotModifier(id, CI_CLASP);
                    stacks.update();
                });
                case "-" -> CiPhase3.setCurio(player, slot, net.minecraft.world.item.ItemStack.EMPTY);
                default -> CiPhase3.setCurio(player, slot, CiPhase3.accessory(what, 1, 1.0));
            }
        });
    }

    private static void turnValve(ServerPlayer player, String spec) {
        String[] parts = spec.split(":");
        FloorDef def = FloorDefs.byNumber(3);
        ServerLevel level = FloorDefs.towerLevel(player.server);
        FloorFeatures.Floodgate gate = def == null ? null : def.features().floodgate(parts[0]);
        if (gate == null || level == null || parts.length < 2) {
            return;
        }
        int side = Integer.parseInt(parts[1]);
        BlockPos valve = def.world(gate.valves().get(side));
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(valve);
        net.minecraft.core.Direction facing = state.hasProperty(jp.amemaru.lostconnection.tower.waterway.WaterwayBlocks.FACING)
                ? state.getValue(jp.amemaru.lostconnection.tower.waterway.WaterwayBlocks.FACING) : net.minecraft.core.Direction.SOUTH;
        double x = valve.getX() + 0.5 + facing.getStepX() * 2.0;
        double z = valve.getZ() + 0.5 + facing.getStepZ() * 2.0;
        player.teleportTo(level, x, valve.getY(), z, facing.getOpposite().toYRot(), 20.0F);
        jp.amemaru.lostconnection.tower.waterway.FloodgateService.turn(player, def.number(), gate.id(), side, valve);
    }

    private interface WoodsAction {
        void run(FloorDef def, FloorFeatures.LostWoods woods, ServerLevel level);
    }

    private static void withWoods(ServerPlayer player, String id, WoodsAction action) {
        FloorDef def = FloorDefs.byNumber(2);
        ServerLevel level = FloorDefs.towerLevel(player.server);
        FloorFeatures.LostWoods woods = def == null ? null : def.features().lostWoods(id);
        if (woods != null && level != null) {
            action.run(def, woods, level);
        }
    }

    /** 11月29日：クリエイティブの6つのタブの名前・数と、中身の先頭の品を並べる（CI の写真）。 */
    static final class TabsScreen extends net.minecraft.client.gui.screens.Screen {
        TabsScreen() {
            super(net.minecraft.network.chat.Component.empty());
        }

        @Override
        public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xF0101420);
            int y = 4;
            int rows = jp.amemaru.lostconnection.core.registry.ModCreativeTabs.Tab.values().length;
            int step = Math.max(30, (height - 8) / rows);
            for (jp.amemaru.lostconnection.core.registry.ModCreativeTabs.Tab tab : jp.amemaru.lostconnection.core.registry.ModCreativeTabs.Tab.values()) {
                net.minecraft.world.item.CreativeModeTab creative = jp.amemaru.lostconnection.core.registry.ModCreativeTabs.registered(tab).get();
                List<net.minecraft.world.item.Item> items = jp.amemaru.lostconnection.core.registry.ModCreativeTabs.items(tab);
                graphics.renderItem(creative.getIconItem(), 6, y);
                graphics.drawString(font, creative.getDisplayName().getString() + "（" + items.size() + "）", 26, y + 4, 0xFFF2D27A, false);
                int perRow = Math.max(1, (width - 32) / 18);
                for (int i = 0; i < Math.min(perRow, items.size()); i++) {
                    graphics.renderItem(new net.minecraft.world.item.ItemStack(items.get(i)), 26 + i * 18, y + 14);
                }
                y += step;
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public boolean shouldCloseOnEsc() {
            return false;
        }
    }
}
