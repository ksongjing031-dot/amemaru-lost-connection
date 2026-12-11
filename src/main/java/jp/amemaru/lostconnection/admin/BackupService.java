package jp.amemaru.lostconnection.admin;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * 12月7日（その19の3の7）：バックアップ（Phase 0-B 4章「バックアップは、一定時間ごと（初期値6時間）と、サーバーの停止時・管理者のリセットの
 * 前に、別のフォルダへ写します」・設定の表「バックアップ：間隔、残す数（6時間、20）」・10章 {@code backup now}）。
 *
 * <p>写すもの：ワールドとディメンションごとの {@code data} フォルダのこのModのデータ（{@code amemaru_*.dat}。進行・台帳・相場・倉庫など）
 * と、プレイヤーのデータ（{@code playerdata}。このModの記録は、プレイヤーのデータに入っている）。写す先：ワールドの
 * {@code amemaru_backups/<日時>_<わけ>/}（もとと同じ並び。戻すときは、サーバーを止めて、ワールドに写し戻す）。写す前に、このModのデータと
 * プレイヤーのデータを書き出す（地形は写さない）。古いものから消し、{@code backupKeep} 個を残す。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class BackupService {
    public static final String FOLDER = "amemaru_backups";
    private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static long nextAt = -1L;

    private BackupService() {
    }

    /** バックアップを取る（{@code why}：now・timer・stop・reset など）。写したフォルダ（できなければ null）。 */
    @Nullable
    public static Path backup(MinecraftServer server, String why) {
        // 写す前に、このModのデータ（ワールドとディメンションごとの data フォルダ）とプレイヤーのデータを書き出す。
        // 地形（チャンク）は写さないので、保存しない（重くしない）
        try {
            for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
                level.getDataStorage().save();
            }
            server.getPlayerList().saveAll();
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.warn("[amemaru] Backup: could not save the data first ({})", e.toString());
        }
        Path root = server.getWorldPath(LevelResource.ROOT).normalize();
        Path to = root.resolve(FOLDER).resolve(LocalDateTime.now().format(NAME) + "_" + why.replaceAll("[^a-z0-9_-]", ""));
        int files;
        try {
            Files.createDirectories(to);
            files = copy(root, to);
            prune(root.resolve(FOLDER), ServerConfig.BACKUP_KEEP.get());
        } catch (IOException | RuntimeException e) {
            AmemaruMod.LOGGER.error("[amemaru] Backup failed ({})", e.toString());
            return null;
        }
        AmemaruMod.LOGGER.info("[amemaru] Backup ({}) -> {} ({} files)", why, to, files);
        return to;
    }

    /**
     * ワールドの {@code data}・各ディメンションの {@code data}（{@code dimensions/<名前空間>/<名前>/data}）のこのModのデータと、
     * {@code playerdata} を、同じ並びで写す。写した数。
     */
    public static int copy(Path root, Path to) throws IOException {
        List<Path> dataDirs = new ArrayList<>();
        dataDirs.add(root.resolve("data"));
        Path dims = root.resolve("dimensions");
        if (Files.isDirectory(dims)) {
            try (Stream<Path> walk = Files.walk(dims, 3)) {
                walk.filter(Files::isDirectory).forEach(dir -> {
                    Path data = dir.resolve("data");
                    if (Files.isDirectory(data)) {
                        dataDirs.add(data);
                    }
                });
            }
        }
        int files = 0;
        for (Path dir : dataDirs) {
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (Stream<Path> list = Files.list(dir)) {
                for (Path p : (Iterable<Path>) list::iterator) {
                    if (Files.isRegularFile(p) && p.getFileName().toString().startsWith("amemaru")) {
                        Path target = to.resolve(root.relativize(p).toString());
                        Files.createDirectories(target.getParent());
                        Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
                        files++;
                    }
                }
            }
        }
        Path players = root.resolve("playerdata");
        if (Files.isDirectory(players)) {
            try (Stream<Path> list = Files.list(players)) {
                for (Path p : (Iterable<Path>) list::iterator) {
                    if (Files.isRegularFile(p) && p.getFileName().toString().endsWith(".dat")) {
                        Files.createDirectories(to.resolve("playerdata"));
                        Files.copy(p, to.resolve("playerdata").resolve(p.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
                        files++;
                    }
                }
            }
        }
        return files;
    }

    /** バックアップの一覧（新しいものから）。 */
    public static List<String> list(MinecraftServer server) {
        Path dir = server.getWorldPath(LevelResource.ROOT).normalize().resolve(FOLDER);
        List<String> out = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return out;
        }
        try (Stream<Path> list = Files.list(dir)) {
            list.filter(Files::isDirectory).map(p -> p.getFileName().toString()).sorted(Comparator.reverseOrder()).forEach(out::add);
        } catch (IOException e) {
            AmemaruMod.LOGGER.warn("[amemaru] Backup: could not list ({})", e.toString());
        }
        return out;
    }

    /** 古いものから消して、{@code keep} 個を残す（名前の順＝日時の順）。消した数。 */
    public static int prune(Path dir, int keep) throws IOException {
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        List<Path> all = new ArrayList<>();
        try (Stream<Path> list = Files.list(dir)) {
            list.filter(Files::isDirectory).forEach(all::add);
        }
        all.sort(Comparator.comparing(p -> p.getFileName().toString()));
        int removed = 0;
        while (all.size() > keep) {
            Path old = all.remove(0);
            try (Stream<Path> walk = Files.walk(old)) {
                List<Path> paths = walk.sorted(Comparator.reverseOrder()).toList();
                for (Path p : paths) {
                    Files.deleteIfExists(p);
                }
            }
            removed++;
        }
        return removed;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_TICK = Perf.key(BackupService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 200 != 133) {
            return;
        }
        double hours = ServerConfig.BACKUP_HOURS.get();
        if (hours <= 0) {
            return;
        }
        long now = System.currentTimeMillis();
        if (nextAt < 0) {
            nextAt = now + Math.round(hours * 3_600_000L);
            return;
        }
        if (now >= nextAt) {
            nextAt = now + Math.round(hours * 3_600_000L);
            backup(event.getServer(), "timer");
        }
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        backup(event.getServer(), "stop");
        nextAt = -1L;
    }
}
