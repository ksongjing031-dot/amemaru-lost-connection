package jp.amemaru.lostconnection.town;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 決戦の役割と、四門の担当隊（12月7日：19日目。サーバー全体の記録）。
 *
 * <ul>
 *   <li>四門の担当隊：Phase 0-A 16章の19日目「管理者が19階を解放する。ギルドで四門の担当隊を編成（4隊。25人なら1隊6人前後）」。
 *       断絶・忘却・静寂・零化の4つの門のどれを受け持つか。ガルドの会話で選ぶ（どこでもよければ、いちばん少ない隊）。管理者は
 *       {@code festival gates balance} で、まだ決めていない人を少ない隊へ振り分けられる</li>
 *   <li>決戦の役割：前夜祭の「役割登録：ギルドで、本隊・防衛隊・支援隊のどれに参加するかを選ぶ（17章）」と、17章「役割は前夜祭で
 *       登録し、途中で入れ替えられる（倒れた本隊の人が支援隊へ移る、など）」。ガルドの会話で選び、何度でも選び直せる。
 *       役割の働き（本隊の四つの環・防衛隊の大結晶の守り・支援隊の補給と祈り）は、20日目の組で作る</li>
 * </ul>
 */
public final class BattleRoster extends SavedData {
    private static final String NAME = "amemaru_battle_roster";
    /** 四門の門（{@code enemy.boss.GateKeeper#GATE_IDS} と同じ順）。 */
    public static final List<String> GATES = List.of("sever", "oblivion", "silence", "null");

    /** 決戦の役割（Phase 0-A 17章）。 */
    public enum Role {
        /** 本隊：中枢の四つの環で NULL の投影体と戦い、共有HPを削る。 */
        MAIN("main"),
        /** 防衛隊：コネリアで、大結晶へ来る白の軍勢を防ぐ。 */
        DEFENSE("defense"),
        /** 支援隊：コネリアの工房・教会・料理屋で、補給・修理と強化・祈り。 */
        SUPPORT("support");

        private final String id;

        Role(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        /** 言語キー（{@code festival.amemaru.role.<id>}）。 */
        public String key() {
            return "festival.amemaru.role." + id;
        }

        @Nullable
        public static Role byId(String id) {
            for (Role role : values()) {
                if (role.id.equals(id.toLowerCase(Locale.ROOT))) {
                    return role;
                }
            }
            return null;
        }
    }

    private final Map<UUID, Role> roles = new LinkedHashMap<>();
    private final Map<UUID, String> gates = new LinkedHashMap<>();
    private final Map<UUID, String> names = new HashMap<>();

    public static BattleRoster get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BattleRoster::load, BattleRoster::new, NAME);
    }

    // ================================================================ 決戦の役割

    @Nullable
    public Role role(UUID who) {
        return roles.get(who);
    }

    /** 役割を決める（null で取り消す）。変わったら true。 */
    public boolean setRole(UUID who, String name, @Nullable Role role) {
        names.put(who, name);
        Role before = role == null ? roles.remove(who) : roles.put(who, role);
        setDirty();
        return before != role;
    }

    public Map<Role, Integer> roleCounts() {
        Map<Role, Integer> counts = new EnumMap<>(Role.class);
        for (Role role : Role.values()) {
            counts.put(role, 0);
        }
        for (Role role : roles.values()) {
            counts.merge(role, 1, Integer::sum);
        }
        return counts;
    }

    /** その役割の人の名前（決めた順）。 */
    public List<String> members(Role role) {
        List<String> out = new ArrayList<>();
        roles.forEach((who, r) -> {
            if (r == role) {
                out.add(names.getOrDefault(who, who.toString().substring(0, 8)));
            }
        });
        return out;
    }

    // ================================================================ 四門の担当隊

    /** 担当の門（{@link #GATES} のどれか。決めていなければ空）。 */
    public String gate(UUID who) {
        return gates.getOrDefault(who, "");
    }

    /** 担当の門を決める（空で取り消す）。変わったら true。 */
    public boolean setGate(UUID who, String name, String gate) {
        names.put(who, name);
        String before;
        if (gate.isEmpty()) {
            before = gates.remove(who);
        } else {
            if (!GATES.contains(gate)) {
                throw new IllegalArgumentException("unknown gate " + gate);
            }
            before = gates.put(who, gate);
        }
        setDirty();
        return before == null ? !gate.isEmpty() : !before.equals(gate);
    }

    public Map<String, Integer> gateCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String g : GATES) {
            counts.put(g, 0);
        }
        for (String g : gates.values()) {
            counts.merge(g, 1, Integer::sum);
        }
        return counts;
    }

    /** いちばん人の少ない門（同じなら {@link #GATES} の順で先のもの）。 */
    public String smallestGate() {
        Map<String, Integer> counts = gateCounts();
        return GATES.stream().min(Comparator.comparingInt(counts::get)).orElse(GATES.get(0));
    }

    /** その門の人の名前（決めた順）。 */
    public List<String> gateMembers(String gate) {
        List<String> out = new ArrayList<>();
        gates.forEach((who, g) -> {
            if (g.equals(gate)) {
                out.add(names.getOrDefault(who, who.toString().substring(0, 8)));
            }
        });
        return out;
    }

    /** まだ担当の門を決めていない人を、少ない門へ順に振り分ける（決めた人は動かさない）。振り分けた人の数。 */
    public int balance(List<ServerPlayer> players) {
        int moved = 0;
        for (ServerPlayer player : players) {
            if (gates.containsKey(player.getUUID())) {
                continue;
            }
            setGate(player.getUUID(), player.getGameProfile().getName(), smallestGate());
            moved++;
        }
        return moved;
    }

    /** 管理者・自動テスト：すべて消す。 */
    public void clear() {
        roles.clear();
        gates.clear();
        names.clear();
        setDirty();
    }

    // ================================================================ 保存

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag r = new CompoundTag();
        roles.forEach((who, role) -> r.putString(who.toString(), role.id()));
        tag.put("roles", r);
        CompoundTag g = new CompoundTag();
        gates.forEach((who, gate) -> g.putString(who.toString(), gate));
        tag.put("gates", g);
        CompoundTag n = new CompoundTag();
        names.forEach((who, name) -> n.putString(who.toString(), name));
        tag.put("names", n);
        return tag;
    }

    static BattleRoster load(CompoundTag tag) {
        BattleRoster data = new BattleRoster();
        CompoundTag r = tag.getCompound("roles");
        for (String key : r.getAllKeys()) {
            Role role = Role.byId(r.getString(key));
            UUID who = parse(key);
            if (role != null && who != null) {
                data.roles.put(who, role);
            }
        }
        CompoundTag g = tag.getCompound("gates");
        for (String key : g.getAllKeys()) {
            UUID who = parse(key);
            String gate = g.getString(key);
            if (who != null && GATES.contains(gate)) {
                data.gates.put(who, gate);
            }
        }
        CompoundTag n = tag.getCompound("names");
        for (String key : n.getAllKeys()) {
            UUID who = parse(key);
            if (who != null && n.contains(key, Tag.TAG_STRING)) {
                data.names.put(who, n.getString(key));
            }
        }
        return data;
    }

    @Nullable
    private static UUID parse(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
