package jp.amemaru.lostconnection.job;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModSounds;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.job.def.SkillTreeDef;
import jp.amemaru.lostconnection.player.GrowthDef;
import jp.amemaru.lostconnection.player.GrowthRules;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * スキルツリー：スキルの習得・段階の上げ下げ・スキル枠・やり直し（Phase 0-B 5章 {@code LearnSkill}・{@code SetLoadout}）。
 *
 * <p>スキルポイントの残りは保存せず、「レベルまでにもらえる合計 − 習得に使った合計」で毎回求める（定義の数値を変えても
 * ずれないようにするため）。職業を選んだときに無料で覚える1段目は、使った合計に含めない。</p>
 *
 * <p>12月13日（ご指示「スキルツリーとパッシブツリーを分ける」・ご判断「別々のポイント」）：ポイントは2つ。スキルポイントは
 * スキルツリー（アクティブスキル・奥義・型）に、パッシブポイントはパッシブツリー（パッシブスキル・ステータスの節・大きな節）に使う。
 * どちらに使うかは、節の入るツリー（{@link SkillTreeDef.Tree}）で決まる（スキルの節は、アクティブならスキルツリー）。</p>
 */
public final class SkillTreeService {
    /** 習得できない理由。 */
    public enum Blocker {
        NONE(""),
        NO_JOB("message.amemaru.skill.learn.no_job"),
        UNKNOWN("message.amemaru.skill.learn.unknown"),
        OTHER_JOB("message.amemaru.skill.learn.other_job"),
        MAX_RANK("message.amemaru.skill.learn.max_rank"),
        LEVEL("message.amemaru.skill.learn.level"),
        REQUIREMENT("message.amemaru.skill.learn.requirement"),
        UPPER("message.amemaru.skill.learn.upper"),
        /** 奥義は職業ごとに1つだけ。もう一方を覚えている（選び直すには、白紙の誓約書でやり直す）。 */
        ULTIMATE_CHOSEN("message.amemaru.skill.learn.ultimate_chosen"),
        /** 11月24日：スキルツリーで、となりの節がまだ取れていない（道がつながっていない）。 */
        NOT_CONNECTED("message.amemaru.skill.learn.not_connected"),
        /** 11月24日：その節はもう取ってある。 */
        TAKEN("message.amemaru.skill.learn.taken"),
        POINTS("message.amemaru.skill.learn.points"),
        /** 12月13日：パッシブポイントが足りない（パッシブツリーの節・パッシブスキル）。 */
        PASSIVE_POINTS("message.amemaru.skill.learn.passive_points"),
        /** 11月30日：型の節は、そのレベルから取れる。 */
        FORM_LEVEL("message.amemaru.skill.learn.form_level"),
        /** 11月30日：同じ組の型の節（型は3つから1つ・型の技は段ごとに2つから1つ）を、もう取っている。 */
        FORM_CHOSEN("message.amemaru.skill.learn.form_chosen");

        private final String key;

        Blocker(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    private SkillTreeService() {
    }

    // ---------------------------------------------------------------- ポイント

    /** スキルの使うポイントのツリー（12月13日：アクティブはスキルツリー、パッシブはパッシブツリー）。 */
    public static SkillTreeDef.Tree treeOf(SkillDef skill) {
        return skill.isActive() ? SkillTreeDef.Tree.SKILL : SkillTreeDef.Tree.PASSIVE;
    }

    /** 節の使うポイントのツリー（12月13日。スキルの節はスキルの種類で、ほかは節の入るツリー）。 */
    public static SkillTreeDef.Tree treeOf(SkillTreeDef.Node node) {
        if (node.kind() == SkillTreeDef.Kind.SKILL && node.skill() != null) {
            SkillDef skill = SkillRegistry.get().skill(node.skill());
            if (skill != null) {
                return treeOf(skill);
            }
        }
        return node.tree();
    }

    /** 習得に使ったポイントの合計（2つのツリーを合わせて。無料で覚えた1段目は含めない）。 */
    public static int spentPoints(PlayerData data) {
        return spentPoints(data, SkillTreeDef.Tree.SKILL) + spentPoints(data, SkillTreeDef.Tree.PASSIVE);
    }

    /**
     * そのツリーに使ったポイントの合計（無料で覚えた1段目は含めない。12月13日：スキルツリーはアクティブスキルの段階と型の節、
     * パッシブツリーはパッシブスキルの段階とステータスの節・大きな節）。
     */
    public static int spentPoints(PlayerData data, SkillTreeDef.Tree which) {
        SkillRegistry.Snapshot snapshot = SkillRegistry.get();
        JobDef job = snapshot.job(data.getCombatJob());
        int spent = 0;
        SkillTreeDef tree = snapshot.tree(data.getCombatJob());
        for (String id : data.getTreeNodes()) {
            SkillTreeDef.Node node = tree == null ? null : tree.node(id);
            // なくなった節（定義が変わった）は、パッシブツリーの小さな節として数える
            SkillTreeDef.Tree in = node == null ? SkillTreeDef.Tree.PASSIVE : node.tree();
            if (in == which) {
                spent += node == null ? SkillTreeDef.STAT_NODE_COST : node.cost();
            }
        }
        for (Map.Entry<ResourceLocation, Integer> entry : data.getLearnedSkills().entrySet()) {
            SkillDef skill = snapshot.skill(entry.getKey());
            if (skill == null || treeOf(skill) != which) {
                continue;
            }
            spent += skill.totalCost(entry.getValue());
            if (job != null && job.startingSkills().contains(skill.id())) {
                spent -= skill.rankCost(1);
            }
        }
        return Math.max(0, spent);
    }

    /** そのツリーのまだ使っていないポイント（負になることがある：レベルを下げたときなど）。 */
    public static int availablePoints(PlayerData data, GrowthDef growth, SkillTreeDef.Tree which) {
        int total = which == SkillTreeDef.Tree.SKILL ? growth.totalSkillPoints(data.getLevel()) : growth.totalPassivePoints(data.getLevel());
        return total - spentPoints(data, which);
    }

    // ---------------------------------------------------------------- 習得

    /** 次の段階を覚えられるか。 */
    public static Blocker canLearn(PlayerData data, SkillDef skill) {
        if (!data.hasCombatJob()) {
            return Blocker.NO_JOB;
        }
        if (!skill.job().equals(data.getCombatJob())) {
            return Blocker.OTHER_JOB;
        }
        int current = data.getSkillRank(skill.id());
        int next = current + 1;
        if (next > skill.maxRank()) {
            return Blocker.MAX_RANK;
        }
        if (skill.isUltimate() && chosenUltimate(data, skill) != null) {
            return Blocker.ULTIMATE_CHOSEN;
        }
        if (data.getLevel() < skill.minLevel()) {
            return Blocker.LEVEL;
        }
        SkillTreeDef tree = SkillRegistry.get().tree(skill.job());
        if (tree != null) {
            // 11月24日：スキルツリーのある職業は、前提のスキルの代わりに、となりの節が取れていること（段階を上げるときは見ない）
            SkillTreeDef.Node node = tree.nodeOf(skill.id());
            if (node == null || current == 0 && !connected(data, tree, node.id())) {
                return Blocker.NOT_CONNECTED;
            }
        } else {
            for (SkillDef.Requirement requirement : skill.requirements()) {
                if (data.getSkillRank(requirement.skill()) < requirement.rank()) {
                    return Blocker.REQUIREMENT;
                }
            }
        }
        if ((skill.isUltimate() || next >= skill.upperRank()) && !data.isPromoted()) {
            return Blocker.UPPER;
        }
        if (availablePoints(data, GrowthRules.current(), treeOf(skill)) < skill.rankCost(next)) {
            return treeOf(skill) == SkillTreeDef.Tree.SKILL ? Blocker.POINTS : Blocker.PASSIVE_POINTS;
        }
        return Blocker.NONE;
    }

    // ---------------------------------------------------------------- スキルツリー（11月24日）

    /** その節が取れているか（核はいつも。スキルの節は1段目以上を覚えていれば。ステータスの節は取ったもの）。 */
    public static boolean taken(PlayerData data, SkillTreeDef tree, String id) {
        SkillTreeDef.Node node = tree.node(id);
        if (node == null) {
            return false;
        }
        return switch (node.kind()) {
            case CORE -> true;
            case SKILL -> node.skill() != null && data.getSkillRank(node.skill()) > 0;
            default -> data.hasTreeNode(id);
        };
    }

    /** となりの節のどれかが取れているか。 */
    public static boolean connected(PlayerData data, SkillTreeDef tree, String id) {
        for (String neighbor : tree.neighbors(id)) {
            if (taken(data, tree, neighbor)) {
                return true;
            }
        }
        return false;
    }

    /** ステータスの節（小さな節・大きな節）と型の節を取れるか。 */
    public static Blocker canTakeNode(PlayerData data, SkillTreeDef tree, String id) {
        if (!data.hasCombatJob()) {
            return Blocker.NO_JOB;
        }
        SkillTreeDef.Node node = tree.node(id);
        if (node == null || !node.isStatNode() && !node.isFormNode()) {
            return Blocker.UNKNOWN;
        }
        if (!tree.job().equals(data.getCombatJob())) {
            return Blocker.OTHER_JOB;
        }
        if (data.hasTreeNode(id)) {
            return Blocker.TAKEN;
        }
        if (node.isFormNode()) {
            // 11月30日：型の節（改善計画 B-3）。レベルと、同じ組からは1つだけ
            if (data.getLevel() < node.level()) {
                return Blocker.FORM_LEVEL;
            }
            if (chosenInGroup(data, tree, node) != null) {
                return Blocker.FORM_CHOSEN;
            }
        }
        if (!connected(data, tree, id)) {
            return Blocker.NOT_CONNECTED;
        }
        if (availablePoints(data, GrowthRules.current(), node.tree()) < node.cost()) {
            return node.tree() == SkillTreeDef.Tree.SKILL ? Blocker.POINTS : Blocker.PASSIVE_POINTS;
        }
        return Blocker.NONE;
    }

    /** 同じ組の、もう取っているほかの型の節（11月30日。なければ null）。 */
    @Nullable
    public static SkillTreeDef.Node chosenInGroup(PlayerData data, SkillTreeDef tree, SkillTreeDef.Node node) {
        for (SkillTreeDef.Node other : tree.groupMates(node)) {
            if (data.hasTreeNode(other.id())) {
                return other;
            }
        }
        return null;
    }

    /** 節を取れない理由の言葉（数や名前の入るもの）。 */
    public static Component nodeBlockerMessage(Blocker blocker, SkillTreeDef tree, SkillTreeDef.Node node, PlayerData data) {
        return switch (blocker) {
            case POINTS, PASSIVE_POINTS -> Component.translatable(blocker.key(), node.cost());
            case FORM_LEVEL -> Component.translatable(blocker.key(), node.level());
            case FORM_CHOSEN -> {
                SkillTreeDef.Node chosen = chosenInGroup(data, tree, node);
                yield Component.translatable(blocker.key(), chosen == null ? "" : chosen.name());
            }
            default -> Component.translatable(blocker.key());
        };
    }

    /**
     * スキルツリーの節を取る（スキルの節なら、次の段階を覚える）。
     *
     * @return 取れたか（取れなければ、本人に理由を出す）
     */
    public static boolean takeNode(ServerPlayer player, PlayerData data, String id) {
        SkillTreeDef tree = SkillRegistry.get().tree(data.getCombatJob());
        SkillTreeDef.Node node = tree == null ? null : tree.node(id);
        if (node == null) {
            tell(player, Component.translatable(Blocker.UNKNOWN.key()));
            return false;
        }
        if (node.kind() == SkillTreeDef.Kind.SKILL && node.skill() != null) {
            return learn(player, data, node.skill());
        }
        Blocker blocker = canTakeNode(data, tree, id);
        if (blocker != Blocker.NONE) {
            tell(player, nodeBlockerMessage(blocker, tree, node, data));
            return false;
        }
        data.addTreeNode(id);
        LevelService.recompute(player, data);
        data.markDirty(PlayerData.SYNC_GROWTH | PlayerData.SYNC_SKILLS);
        if (node.isFormNode()) {
            // 11月30日：型の節（技の動きが変わる）
            player.displayClientMessage(Component.translatable(node.tier() == 0 ? "message.amemaru.skill.form_taken"
                    : "message.amemaru.skill.form_skill_taken", node.name()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,
                    SoundSource.PLAYERS, 0.8F, node.tier() == 3 ? 0.8F : 1.1F);
            return true;
        }
        player.displayClientMessage(Component.translatable("message.amemaru.skill.node_taken", nodeLabel(node))
                .withStyle(ChatFormatting.AQUA), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("skill.learn"),
                SoundSource.PLAYERS, 0.6F, node.kind() == SkillTreeDef.Kind.NOTABLE ? 1.25F : 1.5F);
        return true;
    }

    /** 節の、画面に出す短い説明（大きな節は名前、小さな節は「攻撃+2」のように。言葉はクライアントで訳す）。 */
    public static Component nodeLabel(SkillTreeDef.Node node) {
        if (!node.name().isEmpty()) {
            return Component.literal(node.name());
        }
        net.minecraft.network.chat.MutableComponent text = Component.empty();
        boolean[] first = {true};
        java.util.function.BiConsumer<StatType, String> add = (type, value) -> {
            if (!first[0]) {
                text.append("・");
            }
            first[0] = false;
            text.append(Component.translatable("stat.amemaru." + type.id())).append("+" + value);
        };
        node.flat().forEach((type, value) -> add.accept(type, trim(value) + (type.isPercent() ? "%" : "")));
        node.percent().forEach((type, value) -> add.accept(type, trim(value) + "%"));
        return text;
    }

    private static String trim(double value) {
        return Math.abs(value - Math.rint(value)) < 1.0E-9 ? String.valueOf((long) Math.rint(value)) : String.valueOf(value);
    }

    /** ツリーで取ったステータスの節が上げるステータス（数・%）を、足し合わせる。 */
    public static void treeStats(PlayerData data, Map<StatType, Double> flat, Map<StatType, Double> percent) {
        SkillTreeDef tree = SkillRegistry.get().tree(data.getCombatJob());
        if (tree == null) {
            return;
        }
        for (String id : data.getTreeNodes()) {
            SkillTreeDef.Node node = tree.node(id);
            if (node == null) {
                continue;
            }
            node.flat().forEach((type, value) -> flat.merge(type, value, Double::sum));
            node.percent().forEach((type, value) -> percent.merge(type, value, Double::sum));
        }
    }

    /**
     * 11月24日より前のデータ（ステータスとスキルを別に振っていた）を、新しいスキルツリーに移す：振ったステータスと覚えたスキルを
     * すべて戻し（職業の最初のスキルは残す）、本人に伝える。ログインのとき。
     *
     * @return 移したか
     */
    public static boolean migrate(ServerPlayer player, PlayerData data) {
        if (data.getTreeVersion() >= PlayerData.TREE_VERSION) {
            dropRemovedNodes(player, data);
            return false;
        }
        int from = data.getTreeVersion();
        boolean hadPoints = data.totalAllocated() > 0 || spentPoints(data) > 0;
        data.clearAllocated();
        resetSkills(player, data);
        data.setTreeVersion(PlayerData.TREE_VERSION);
        if (hadPoints && data.hasCombatJob()) {
            // 12月13日：スキルツリーとパッシブツリーを分けたとき（版1 → 2）は、その知らせ
            player.sendSystemMessage(Component.translatable(from >= 1 ? "message.amemaru.skill.tree_split" : "message.amemaru.skill.tree_migrated")
                    .withStyle(ChatFormatting.GOLD));
        }
        AmemaruMod.LOGGER.info("[amemaru] {} moved to the new skill tree (points returned: {})", player.getGameProfile().getName(), hadPoints);
        return true;
    }

    /**
     * スキルツリーの形が変わって、なくなった節を外す（使ったポイントは戻る。11月25日：守りのパッシブを置いた所の小さな節など）。
     * ログインのとき。外した数を返す。
     */
    public static int dropRemovedNodes(ServerPlayer player, PlayerData data) {
        SkillTreeDef tree = SkillRegistry.get().tree(data.getCombatJob());
        if (tree == null || data.getTreeNodes().isEmpty()) {
            return 0;
        }
        int removed = data.retainTreeNodes(id -> tree.node(id) != null);
        if (removed > 0) {
            LevelService.recompute(player, data);
            data.markDirty(PlayerData.SYNC_GROWTH | PlayerData.SYNC_SKILLS);
            player.sendSystemMessage(Component.translatable("message.amemaru.skill.tree_nodes_removed", removed)
                    .withStyle(ChatFormatting.GOLD));
            AmemaruMod.LOGGER.info("[amemaru] {}: removed {} skill tree nodes that no longer exist", player.getGameProfile().getName(),
                    removed);
        }
        return removed;
    }

    /**
     * 同じ職業の奥義のうち、もう覚えている「ほかの」奥義（奥義は2つから1つを選ぶ。Phase 0-A 19章）。なければ null。
     */
    @Nullable
    public static SkillDef chosenUltimate(PlayerData data, SkillDef ultimate) {
        SkillRegistry.Snapshot snapshot = SkillRegistry.get();
        for (Map.Entry<ResourceLocation, Integer> entry : data.getLearnedSkills().entrySet()) {
            if (entry.getValue() <= 0 || entry.getKey().equals(ultimate.id())) {
                continue;
            }
            SkillDef other = snapshot.skill(entry.getKey());
            if (other != null && other.isUltimate() && other.job().equals(ultimate.job())) {
                return other;
            }
        }
        return null;
    }

    /**
     * 次の段階を覚える。覚えたアクティブスキルは、空いているスキル枠に入れる。
     *
     * @return 覚えられたか（覚えられなければ、本人に理由を出す）
     */
    public static boolean learn(ServerPlayer player, PlayerData data, ResourceLocation skillId) {
        SkillDef skill = SkillRegistry.get().skill(skillId);
        if (skill == null) {
            tell(player, Component.translatable(Blocker.UNKNOWN.key()));
            return false;
        }
        Blocker blocker = canLearn(data, skill);
        if (blocker != Blocker.NONE) {
            tell(player, blockerMessage(blocker, skill, data));
            return false;
        }
        int rank = data.getSkillRank(skill.id()) + 1;
        data.setSkillRank(skill.id(), rank);
        if (rank == 1 && skill.isActive() && data.loadoutSlotOf(skill.id()) < 0) {
            for (int slot = 0; slot < PlayerData.LOADOUT_SIZE; slot++) {
                if (data.getLoadout(slot) == null) {
                    data.setLoadout(slot, skill.id());
                    break;
                }
            }
        }
        if (!skill.isActive()) {
            // パッシブはステータスに効くことがある
            LevelService.recompute(player, data);
        }
        data.markDirty(PlayerData.SYNC_GROWTH | PlayerData.SYNC_SKILLS);
        player.displayClientMessage(Component.translatable("message.amemaru.skill.learned", skill.name(), rank)
                .withStyle(ChatFormatting.AQUA), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("skill.learn"),
                SoundSource.PLAYERS, 0.8F, 1.0F + rank * 0.1F);
        return true;
    }

    /** 管理者用：段階をそのまま入れる（前提・ポイントは確かめない）。 */
    public static void forceRank(ServerPlayer player, PlayerData data, SkillDef skill, int rank) {
        int clamped = Math.max(0, Math.min(rank, skill.maxRank()));
        data.setSkillRank(skill.id(), clamped);
        if (clamped > 0 && skill.isActive() && data.loadoutSlotOf(skill.id()) < 0) {
            for (int slot = 0; slot < PlayerData.LOADOUT_SIZE; slot++) {
                if (data.getLoadout(slot) == null) {
                    data.setLoadout(slot, skill.id());
                    break;
                }
            }
        }
        LevelService.recompute(player, data);
        data.markDirty(PlayerData.SYNC_GROWTH | PlayerData.SYNC_SKILLS);
    }

    /** 理由を、画面に出す文にする。 */
    public static Component blockerMessage(Blocker blocker, SkillDef skill, PlayerData data) {
        return switch (blocker) {
            case LEVEL -> Component.translatable(blocker.key(), skill.minLevel());
            case POINTS, PASSIVE_POINTS -> Component.translatable(blocker.key(), skill.rankCost(data.getSkillRank(skill.id()) + 1));
            case REQUIREMENT -> Component.translatable(blocker.key(), requirementText(skill));
            case NOT_CONNECTED, TAKEN -> Component.translatable(blocker.key());
            case ULTIMATE_CHOSEN -> {
                SkillDef chosen = chosenUltimate(data, skill);
                yield Component.translatable(blocker.key(), chosen == null ? "" : chosen.name());
            }
            default -> Component.translatable(blocker.key());
        };
    }

    private static String requirementText(SkillDef skill) {
        StringBuilder text = new StringBuilder();
        SkillRegistry.Snapshot snapshot = SkillRegistry.get();
        for (SkillDef.Requirement requirement : skill.requirements()) {
            SkillDef required = snapshot.skill(requirement.skill());
            if (text.length() > 0) {
                text.append("、");
            }
            text.append(required == null ? requirement.skill().toString() : required.name()).append(" ").append(requirement.rank()).append("段");
        }
        return text.toString();
    }

    // ---------------------------------------------------------------- スキル枠

    /**
     * スキル枠にスキルを入れる（null で空にする）。習得済みのアクティブスキルだけ入れられる。
     */
    public static boolean setLoadout(ServerPlayer player, PlayerData data, int slot, @Nullable ResourceLocation skillId) {
        if (slot < 0 || slot >= PlayerData.LOADOUT_SIZE) {
            return false;
        }
        if (data.getCasting() != null && data.getCasting().slot() == slot) {
            SkillService.cancelCast(player, data, true);
        }
        if (skillId == null) {
            data.setLoadout(slot, null);
            return true;
        }
        SkillDef skill = SkillRegistry.get().skill(skillId);
        if (skill == null || !skill.isActive() || data.getSkillRank(skillId) <= 0 || !skill.job().equals(data.getCombatJob())) {
            tell(player, Component.translatable("message.amemaru.skill.loadout.not_learned"));
            return false;
        }
        data.setLoadout(slot, skillId);
        return true;
    }

    // ---------------------------------------------------------------- やり直し

    /**
     * スキルの習得をすべて戻す（白紙の誓約書・転職）。職業の「最初から使えるスキル」は1段目に戻し、スキル枠に入れ直す。
     */
    public static void resetSkills(ServerPlayer player, PlayerData data) {
        if (data.getCasting() != null) {
            SkillService.cancelCast(player, data, false);
        }
        data.clearSkills();
        // 11月24日：スキルツリーのステータスの節も戻す
        data.clearTreeNodes();
        JobDef job = SkillRegistry.get().job(data.getCombatJob());
        if (job != null) {
            int slot = 0;
            for (ResourceLocation start : job.startingSkills()) {
                SkillDef skill = SkillRegistry.get().skill(start);
                if (skill == null || !skill.job().equals(job.id())) {
                    continue;
                }
                data.setSkillRank(start, 1);
                if (slot < PlayerData.LOADOUT_SIZE) {
                    data.setLoadout(slot++, start);
                }
            }
        }
        LevelService.recompute(player, data);
        data.markDirty(PlayerData.SYNC_GROWTH | PlayerData.SYNC_SKILLS);
    }

    /**
     * レベルを下げたなどで、使ったポイントがもらえる合計を超えていたら、スキルをやり直す。
     *
     * @return やり直したか
     */
    public static boolean validatePoints(ServerPlayer player, PlayerData data) {
        GrowthDef growth = GrowthRules.current();
        if (availablePoints(data, growth, SkillTreeDef.Tree.SKILL) >= 0 && availablePoints(data, growth, SkillTreeDef.Tree.PASSIVE) >= 0) {
            return false;
        }
        resetSkills(player, data);
        tell(player, Component.translatable("message.amemaru.skill.reset_by_level"));
        return true;
    }

    /** 本人に、アクションバーで伝える。 */
    static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), true);
    }
}
