package jp.amemaru.lostconnection.admin;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 12月7日（その19の3の7）：管理者の操作の記録（Phase 0-B 10章「管理者の操作は、誰が・いつ・何をしたかをすべて記録します」）。
 * サーバーのログに加えて、ワールドの {@code amemaru_admin.log} に1行ずつ足す（日時・だれ・何を）。サーバーのログが消えても残る。
 * {@code /amemaru admin log [数]} で、新しいものから見られる。
 */
public final class AdminLog {
    public static final String FILE = "amemaru_admin.log";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private AdminLog() {
    }

    /** 1行足す（書けなければ、サーバーのログに知らせるだけ）。 */
    public static void append(MinecraftServer server, String who, String action) {
        String line = LocalDateTime.now().format(TIME) + "\t" + who.replace('\t', ' ') + "\t" + action.replace('\n', ' ') + "\n";
        try {
            Files.writeString(file(server), line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            AmemaruMod.LOGGER.warn("[amemaru] Could not write the admin log ({})", e.toString());
        }
    }

    /** 新しいものから {@code count} 行（古い順に並べ直さない）。 */
    public static List<String> latest(MinecraftServer server, int count) {
        List<String> out = new ArrayList<>();
        Path file = file(server);
        if (!Files.isRegularFile(file)) {
            return out;
        }
        try {
            List<String> all = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = all.size() - 1; i >= 0 && out.size() < count; i--) {
                if (!all.get(i).isBlank()) {
                    out.add(all.get(i));
                }
            }
        } catch (IOException e) {
            AmemaruMod.LOGGER.warn("[amemaru] Could not read the admin log ({})", e.toString());
        }
        return out;
    }

    static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).normalize().resolve(FILE);
    }
}
