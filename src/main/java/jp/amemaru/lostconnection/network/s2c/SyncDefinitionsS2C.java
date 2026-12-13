package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientPacketHandler;
import jp.amemaru.lostconnection.job.SkillDescriber;
import jp.amemaru.lostconnection.job.def.Affects;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.job.def.SkillTreeDef;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 職業とスキルの定義を、クライアントに配る（ログイン時と /reload の後）。
 *
 * <p>定義の本体はサーバーのデータパックにあるため、画面に要る分（名前・説明・アイコン・数値・説明文）だけを送る。
 * 職業とスキルには、サーバーで振った番号をつける（ほかのパケットはこの番号で送る）。</p>
 */
public final class SyncDefinitionsS2C {
    private static final int MAX_ENTRIES = 512;
    private static final int MAX_LINES = 32;

    /** 流派。 */
    public record SchoolInfo(String id, String name, String description, int color) {
    }

    /** 覚醒の、画面に要る分（11月27日）。{@code comboFinish}：連撃の締めのダメージ +%（12月12日。前は連撃の最大 +）。 */
    public record AwakeningInfo(int level, String name, String description, int comboFinish) {
    }

    /** 職業の、画面に要る分。 */
    public record JobInfo(int index, ResourceLocation id, String name, String role, String description, int color,
                          ResourceLocation icon, String weaponText, boolean hasGauge, String gaugeName, String gaugeDescription,
                          int gaugeMax, int gaugeColor, List<SchoolInfo> schools, boolean hasUpper, String upperName,
                          String upperDescription, int upperMinLevel, int upperMinDay, int[] startingSkills,
                          List<ResourceLocation> kitItems, double[] statPercent, String gaugeType, int comboFinishAt,
                          int comboWindowTicks, List<AwakeningInfo> awakenings) {
        /** 連撃（モンク）がある職業か。{@code comboFinishAt}：何個目の拳の技が締めか（12月12日。前は連撃の最大）。 */
        public boolean hasCombo() {
            return comboFinishAt > 0;
        }
    }

    /** スキルの、画面に要る分。数値は段階ごとの配列（0番目が1段目）。 */
    public record SkillInfo(int index, ResourceLocation id, int jobIndex, int schoolIndex, int row, int column, boolean passive,
                            boolean ultimate, String name, String description, ResourceLocation icon, int maxRank, int[] rankCosts,
                            int upperRank, int minLevel, int[] requiredSkills, int[] requiredRanks, int link, int delivery,
                            boolean alliesOnly, int[] mpCost, int[] gaugeCost, float[] cooldown, float[] cast, float[] aimRange,
                            float[] radius, String animation, String castAnimation, String fx, List<List<String>> details,
                            float chargeTime, String chargeAnimation, float[] angle, int[] count, int[] countCharged, int combo,
                            List<String> tags) {
        /** 連撃の役の名前（拳のマーク。なければ空。12月12日。前は起・継・極）。 */
        public String comboLabel() {
            return SkillDef.ComboRole.byIndex(combo).label();
        }

        public boolean hasTag(String tag) {
            return tags.contains(tag);
        }

        /** 溜めるスキルか。 */
        public boolean charged() {
            return chargeTime > 0;
        }
    }

    /**
     * スキルツリーの節（11月24日）。{@code kind} は {@link SkillTreeDef.Kind} の番号、{@code skill} はスキルの番号（スキルの節でなければ -1）、
     * {@code flat}・{@code percent} は「ステータスの番号, 値」を並べたもの。11月30日：型の節は、型の名前・段・レベル・組・説明。
     * 12月13日：{@code tree} は入るツリー（{@link SkillTreeDef.Tree} の番号。0 スキルツリー・1 パッシブツリー）。
     */
    public record TreeNodeInfo(String id, int kind, float x, float y, int skill, boolean start, String name, float[] flat, float[] percent,
                               int cost, String form, int tier, int level, String group, String description, int tree) {
        public SkillTreeDef.Kind kindEnum() {
            return SkillTreeDef.Kind.values()[Math.max(0, Math.min(kind, SkillTreeDef.Kind.values().length - 1))];
        }

        public SkillTreeDef.Tree treeEnum() {
            return SkillTreeDef.Tree.values()[Math.max(0, Math.min(tree, SkillTreeDef.Tree.values().length - 1))];
        }
    }

    /** スキルツリー（職業の番号ごと）。{@code links} は節の番号の組（2つずつ）。 */
    public record TreeInfo(int jobIndex, List<TreeNodeInfo> nodes, int[] links) {
    }

    private final int version;
    private final List<JobInfo> jobs;
    private final List<SkillInfo> skills;
    private List<TreeInfo> trees = List.of();

    public SyncDefinitionsS2C(int version, List<JobInfo> jobs, List<SkillInfo> skills) {
        this.version = version;
        this.jobs = jobs;
        this.skills = skills;
    }

    public List<TreeInfo> trees() {
        return trees;
    }

    /** サーバーで、今の一覧から作る。 */
    public static SyncDefinitionsS2C of(SkillRegistry.Snapshot snapshot) {
        List<JobInfo> jobs = new ArrayList<>();
        for (int i = 0; i < snapshot.jobs().size(); i++) {
            JobDef job = snapshot.jobs().get(i);
            List<SchoolInfo> schools = new ArrayList<>();
            for (JobDef.SchoolDef school : job.schools()) {
                schools.add(new SchoolInfo(school.id(), school.name(), school.description(), school.color()));
            }
            int[] starting = job.startingSkills().stream().mapToInt(snapshot::skillIndex).filter(index -> index >= 0).toArray();
            List<ResourceLocation> kit = new ArrayList<>();
            for (JobDef.KitEntry entry : job.starterKit()) {
                kit.add(entry.item());
            }
            double[] percent = new double[StatType.COUNT];
            for (StatType type : StatType.all()) {
                percent[type.ordinal()] = job.statPercent(type);
            }
            JobDef.GaugeDef gauge = job.gauge();
            JobDef.UpperDef upper = job.upper();
            jobs.add(new JobInfo(i, job.id(), job.name(), job.role(), job.description(), job.color(), job.icon(), job.weaponText(),
                    gauge != null, gauge == null ? "" : gauge.name(), gauge == null ? "" : gauge.description(),
                    gauge == null ? 0 : gauge.max(), gauge == null ? 0 : gauge.color(), schools,
                    upper != null, upper == null ? "" : upper.name(), upper == null ? "" : upper.description(),
                    upper == null ? 0 : upper.minLevel(), upper == null ? 0 : upper.minDay(), starting, kit, percent,
                    gauge == null ? "" : gauge.type(), job.combo() == null ? 0 : job.combo().finishAt(),
                    job.combo() == null ? 0 : job.combo().windowTicks(), awakeningInfos(job)));
        }
        List<SkillInfo> skills = new ArrayList<>();
        for (int i = 0; i < snapshot.skills().size(); i++) {
            SkillDef skill = snapshot.skills().get(i);
            JobDef job = snapshot.job(skill.job());
            int[] reqSkills = new int[skill.requirements().size()];
            int[] reqRanks = new int[reqSkills.length];
            for (int j = 0; j < reqSkills.length; j++) {
                reqSkills[j] = snapshot.skillIndex(skill.requirements().get(j).skill());
                reqRanks[j] = skill.requirements().get(j).rank();
            }
            // 奥義も流派ごと（2つから1つを選ぶ）なので、流派の番号を送る（奥義のつまみに出すかは ultimate で決める）
            int school = job == null ? -1 : job.schoolIndex(skill.school());
            skills.add(skillInfo(skill, i, snapshot.jobIndex(skill.job()), school, job, reqSkills, reqRanks));
        }
        SyncDefinitionsS2C message = new SyncDefinitionsS2C(snapshot.version(), jobs, skills);
        List<TreeInfo> trees = new ArrayList<>();
        for (int i = 0; i < snapshot.jobs().size(); i++) {
            SkillTreeDef tree = snapshot.tree(snapshot.jobs().get(i).id());
            if (tree == null) {
                continue;
            }
            List<TreeNodeInfo> nodes = new ArrayList<>();
            java.util.Map<String, Integer> index = new java.util.HashMap<>();
            for (SkillTreeDef.Node node : tree.nodes()) {
                index.put(node.id(), nodes.size());
                nodes.add(new TreeNodeInfo(node.id(), node.kind().ordinal(), node.x(), node.y(),
                        node.skill() == null ? -1 : snapshot.skillIndex(node.skill()), node.start(), node.name(), pairs(node.flat()),
                        pairs(node.percent()), node.cost(), node.form(), node.tier(), node.level(), node.group(), node.description(),
                        node.tree().ordinal()));
            }
            int[] links = new int[tree.links().size() * 2];
            for (int k = 0; k < tree.links().size(); k++) {
                links[k * 2] = index.get(tree.links().get(k)[0]);
                links[k * 2 + 1] = index.get(tree.links().get(k)[1]);
            }
            trees.add(new TreeInfo(i, nodes, links));
        }
        message.trees = trees;
        return message;
    }

    /**
     * スキルの定義から、画面に要る分を作る（11月28日：ユニーク武器の固有スキルの同期でも使うため、ここに分けた）。
     *
     * @param job 職業（固有スキルのように職業がなければ null）
     */
    public static SkillInfo skillInfo(SkillDef skill, int index, int jobIndex, int school, @javax.annotation.Nullable JobDef job, int[] reqSkills,
                                      int[] reqRanks) {
        int max = skill.maxRank();
        int[] costs = new int[max];
        int[] mp = new int[max];
        int[] gauge = new int[max];
        float[] cooldown = new float[max];
        float[] cast = new float[max];
        float[] aim = new float[max];
        float[] radius = new float[max];
        float[] angle = new float[max];
        int[] count = new int[max];
        int[] countCharged = new int[max];
        List<List<String>> details = new ArrayList<>();
        for (int r = 1; r <= max; r++) {
            costs[r - 1] = skill.rankCost(r);
            mp[r - 1] = skill.mpCost(r);
            gauge[r - 1] = skill.gaugeCost(r);
            cooldown[r - 1] = (float) skill.cooldown(r);
            cast[r - 1] = (float) skill.cast(r);
            aim[r - 1] = (float) skill.delivery().aimRange(r);
            radius[r - 1] = (float) skill.delivery().radius(r);
            angle[r - 1] = (float) skill.delivery().angle(r);
            count[r - 1] = skill.delivery().count(r);
            countCharged[r - 1] = skill.delivery().countCharged(r);
            details.add(SkillDescriber.describe(skill, job, r));
        }
        return new SkillInfo(index, skill.id(), jobIndex, school, skill.row(), skill.column(),
                !skill.isActive(), skill.isUltimate(), skill.name(), skill.description(), skill.icon(), max, costs,
                skill.upperRank(), skill.minLevel(), reqSkills, reqRanks, skill.link().ordinal(),
                skill.delivery().type().ordinal(), skill.delivery().affects() == Affects.ALLIES, mp, gauge, cooldown, cast,
                aim, radius, skill.animation(), skill.castAnimation(), skill.fx(), details, (float) skill.chargeTime(),
                skill.chargeAnimation(), angle, count, countCharged, skill.combo().ordinal(), skill.tags());
    }

    private static float[] pairs(java.util.Map<StatType, Double> stats) {
        float[] out = new float[stats.size() * 2];
        int i = 0;
        for (java.util.Map.Entry<StatType, Double> entry : stats.entrySet()) {
            out[i++] = entry.getKey().ordinal();
            out[i++] = entry.getValue().floatValue();
        }
        return out;
    }

    // ---------------------------------------------------------------- 書き出し・読み込み

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(version);
        buf.writeVarInt(jobs.size());
        for (JobInfo job : jobs) {
            buf.writeVarInt(job.index());
            buf.writeResourceLocation(job.id());
            buf.writeUtf(job.name());
            buf.writeUtf(job.role());
            buf.writeUtf(job.description());
            buf.writeInt(job.color());
            buf.writeResourceLocation(job.icon());
            buf.writeUtf(job.weaponText());
            buf.writeBoolean(job.hasGauge());
            buf.writeUtf(job.gaugeName());
            buf.writeUtf(job.gaugeDescription());
            buf.writeVarInt(job.gaugeMax());
            buf.writeInt(job.gaugeColor());
            buf.writeVarInt(job.schools().size());
            for (SchoolInfo school : job.schools()) {
                buf.writeUtf(school.id());
                buf.writeUtf(school.name());
                buf.writeUtf(school.description());
                buf.writeInt(school.color());
            }
            buf.writeBoolean(job.hasUpper());
            buf.writeUtf(job.upperName());
            buf.writeUtf(job.upperDescription());
            buf.writeVarInt(job.upperMinLevel());
            buf.writeVarInt(job.upperMinDay());
            buf.writeVarIntArray(job.startingSkills());
            buf.writeVarInt(job.kitItems().size());
            for (ResourceLocation item : job.kitItems()) {
                buf.writeResourceLocation(item);
            }
            buf.writeVarInt(job.statPercent().length);
            for (double value : job.statPercent()) {
                buf.writeDouble(value);
            }
            buf.writeUtf(job.gaugeType());
            buf.writeVarInt(job.comboFinishAt());
            buf.writeVarInt(job.comboWindowTicks());
            buf.writeVarInt(job.awakenings().size());
            for (AwakeningInfo awakening : job.awakenings()) {
                buf.writeVarInt(awakening.level());
                buf.writeUtf(awakening.name());
                buf.writeUtf(awakening.description());
                buf.writeVarInt(awakening.comboFinish());
            }
        }
        buf.writeVarInt(skills.size());
        for (SkillInfo skill : skills) {
            writeSkill(buf, skill);
        }
        buf.writeVarInt(trees.size());
        for (TreeInfo tree : trees) {
            buf.writeVarInt(tree.jobIndex());
            buf.writeVarInt(tree.nodes().size());
            for (TreeNodeInfo node : tree.nodes()) {
                buf.writeUtf(node.id(), 64);
                buf.writeVarInt(node.kind());
                buf.writeFloat(node.x());
                buf.writeFloat(node.y());
                buf.writeVarInt(node.skill() + 1);
                buf.writeBoolean(node.start());
                buf.writeUtf(node.name(), 64);
                writeFloats(buf, node.flat());
                writeFloats(buf, node.percent());
                buf.writeVarInt(node.cost());
                buf.writeUtf(node.form(), 64);
                buf.writeVarInt(node.tier());
                buf.writeVarInt(node.level());
                buf.writeUtf(node.group(), 64);
                buf.writeUtf(node.description(), 1024);
                buf.writeVarInt(node.tree());
            }
            buf.writeVarIntArray(tree.links());
        }
    }

    /** スキルの1つ分を書き出す（固有スキルの同期でも使う）。 */
    public static void writeSkill(FriendlyByteBuf buf, SkillInfo skill) {
        buf.writeVarInt(skill.index());
        buf.writeResourceLocation(skill.id());
        buf.writeVarInt(skill.jobIndex());
        buf.writeVarInt(skill.schoolIndex() + 1);
        buf.writeVarInt(skill.row());
        buf.writeVarInt(skill.column());
        buf.writeBoolean(skill.passive());
        buf.writeBoolean(skill.ultimate());
        buf.writeUtf(skill.name());
        buf.writeUtf(skill.description());
        buf.writeResourceLocation(skill.icon());
        buf.writeVarInt(skill.maxRank());
        buf.writeVarIntArray(skill.rankCosts());
        buf.writeVarInt(skill.upperRank());
        buf.writeVarInt(skill.minLevel());
        buf.writeVarInt(skill.requiredSkills().length);
        for (int j = 0; j < skill.requiredSkills().length; j++) {
            buf.writeVarInt(skill.requiredSkills()[j] + 1);
            buf.writeVarInt(skill.requiredRanks()[j]);
        }
        buf.writeVarInt(skill.link());
        buf.writeVarInt(skill.delivery());
        buf.writeBoolean(skill.alliesOnly());
        buf.writeVarIntArray(skill.mpCost());
        buf.writeVarIntArray(skill.gaugeCost());
        writeFloats(buf, skill.cooldown());
        writeFloats(buf, skill.cast());
        writeFloats(buf, skill.aimRange());
        writeFloats(buf, skill.radius());
        buf.writeUtf(skill.animation());
        buf.writeUtf(skill.castAnimation());
        buf.writeUtf(skill.fx());
        buf.writeVarInt(skill.details().size());
        for (List<String> lines : skill.details()) {
            buf.writeVarInt(lines.size());
            for (String line : lines) {
                buf.writeUtf(line);
            }
        }
        buf.writeFloat(skill.chargeTime());
        buf.writeUtf(skill.chargeAnimation());
        writeFloats(buf, skill.angle());
        buf.writeVarIntArray(skill.count());
        buf.writeVarIntArray(skill.countCharged());
        buf.writeVarInt(skill.combo());
        buf.writeVarInt(skill.tags().size());
        for (String tag : skill.tags()) {
            buf.writeUtf(tag);
        }
    }

    /** スキルの1つ分を読み込む（固有スキルの同期でも使う）。 */
    public static SkillInfo readSkill(FriendlyByteBuf buf) {
        int index = buf.readVarInt();
        ResourceLocation id = buf.readResourceLocation();
        int jobIndex = buf.readVarInt();
        int schoolIndex = buf.readVarInt() - 1;
        int row = buf.readVarInt();
        int column = buf.readVarInt();
        boolean passive = buf.readBoolean();
        boolean ultimate = buf.readBoolean();
        String name = buf.readUtf();
        String description = buf.readUtf();
        ResourceLocation icon = buf.readResourceLocation();
        int maxRank = check(buf.readVarInt(), 16);
        int[] costs = buf.readVarIntArray(16);
        int upperRank = buf.readVarInt();
        int minLevel = buf.readVarInt();
        int reqCount = check(buf.readVarInt(), 16);
        int[] reqSkills = new int[reqCount];
        int[] reqRanks = new int[reqCount];
        for (int j = 0; j < reqCount; j++) {
            reqSkills[j] = buf.readVarInt() - 1;
            reqRanks[j] = buf.readVarInt();
        }
        int link = buf.readVarInt();
        int delivery = buf.readVarInt();
        boolean alliesOnly = buf.readBoolean();
        int[] mp = buf.readVarIntArray(16);
        int[] gauge = buf.readVarIntArray(16);
        float[] cooldown = readFloats(buf);
        float[] cast = readFloats(buf);
        float[] aim = readFloats(buf);
        float[] radius = readFloats(buf);
        String animation = buf.readUtf();
        String castAnimation = buf.readUtf();
        String fx = buf.readUtf();
        int detailCount = check(buf.readVarInt(), 16);
        List<List<String>> details = new ArrayList<>(detailCount);
        for (int d = 0; d < detailCount; d++) {
            int lineCount = check(buf.readVarInt(), MAX_LINES);
            List<String> lines = new ArrayList<>(lineCount);
            for (int l = 0; l < lineCount; l++) {
                lines.add(buf.readUtf());
            }
            details.add(lines);
        }
        float chargeTime = buf.readFloat();
        String chargeAnimation = buf.readUtf();
        float[] angle = readFloats(buf);
        int[] count = buf.readVarIntArray(16);
        int[] countCharged = buf.readVarIntArray(16);
        int combo = buf.readVarInt();
        int tagCount = check(buf.readVarInt(), 16);
        List<String> tags = new ArrayList<>(tagCount);
        for (int t = 0; t < tagCount; t++) {
            tags.add(buf.readUtf(64));
        }
        return new SkillInfo(index, id, jobIndex, schoolIndex, row, column, passive, ultimate, name, description, icon,
                maxRank, costs, upperRank, minLevel, reqSkills, reqRanks, link, delivery, alliesOnly, mp, gauge, cooldown, cast,
                aim, radius, animation, castAnimation, fx, details, chargeTime, chargeAnimation, angle, count, countCharged, combo,
                tags);
    }

    public static SyncDefinitionsS2C decode(FriendlyByteBuf buf) {
        int version = buf.readVarInt();
        int jobCount = check(buf.readVarInt(), MAX_ENTRIES);
        List<JobInfo> jobs = new ArrayList<>(jobCount);
        for (int i = 0; i < jobCount; i++) {
            int index = buf.readVarInt();
            ResourceLocation id = buf.readResourceLocation();
            String name = buf.readUtf();
            String role = buf.readUtf();
            String description = buf.readUtf();
            int color = buf.readInt();
            ResourceLocation icon = buf.readResourceLocation();
            String weaponText = buf.readUtf();
            boolean hasGauge = buf.readBoolean();
            String gaugeName = buf.readUtf();
            String gaugeDescription = buf.readUtf();
            int gaugeMax = buf.readVarInt();
            int gaugeColor = buf.readInt();
            int schoolCount = check(buf.readVarInt(), 8);
            List<SchoolInfo> schools = new ArrayList<>(schoolCount);
            for (int s = 0; s < schoolCount; s++) {
                schools.add(new SchoolInfo(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readInt()));
            }
            boolean hasUpper = buf.readBoolean();
            String upperName = buf.readUtf();
            String upperDescription = buf.readUtf();
            int upperMinLevel = buf.readVarInt();
            int upperMinDay = buf.readVarInt();
            int[] starting = buf.readVarIntArray(16);
            int kitCount = check(buf.readVarInt(), 32);
            List<ResourceLocation> kit = new ArrayList<>(kitCount);
            for (int k = 0; k < kitCount; k++) {
                kit.add(buf.readResourceLocation());
            }
            int statCount = check(buf.readVarInt(), 64);
            double[] percent = new double[statCount];
            for (int k = 0; k < statCount; k++) {
                percent[k] = buf.readDouble();
            }
            String gaugeType = buf.readUtf();
            int comboFinishAt = buf.readVarInt();
            int comboWindowTicks = buf.readVarInt();
            int awakeningCount = check(buf.readVarInt(), 8);
            List<AwakeningInfo> awakenings = new ArrayList<>(awakeningCount);
            for (int a = 0; a < awakeningCount; a++) {
                awakenings.add(new AwakeningInfo(buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readVarInt()));
            }
            jobs.add(new JobInfo(index, id, name, role, description, color, icon, weaponText, hasGauge, gaugeName,
                    gaugeDescription, gaugeMax, gaugeColor, schools, hasUpper, upperName, upperDescription, upperMinLevel,
                    upperMinDay, starting, kit, percent, gaugeType, comboFinishAt, comboWindowTicks, List.copyOf(awakenings)));
        }
        int skillCount = check(buf.readVarInt(), MAX_ENTRIES);
        List<SkillInfo> skills = new ArrayList<>(skillCount);
        for (int i = 0; i < skillCount; i++) {
            skills.add(readSkill(buf));
        }
        SyncDefinitionsS2C message = new SyncDefinitionsS2C(version, jobs, skills);
        int treeCount = check(buf.readVarInt(), MAX_ENTRIES);
        List<TreeInfo> trees = new ArrayList<>();
        for (int t = 0; t < treeCount; t++) {
            int jobIndex = buf.readVarInt();
            int nodeCount = check(buf.readVarInt(), 2048);
            List<TreeNodeInfo> nodes = new ArrayList<>();
            for (int n = 0; n < nodeCount; n++) {
                String id = buf.readUtf(64);
                int kind = buf.readVarInt();
                float x = buf.readFloat();
                float y = buf.readFloat();
                int skill = buf.readVarInt() - 1;
                boolean start = buf.readBoolean();
                String name = buf.readUtf(64);
                float[] flat = readFloatPairs(buf);
                float[] percent = readFloatPairs(buf);
                int cost = buf.readVarInt();
                String form = buf.readUtf(64);
                int tier = buf.readVarInt();
                int level = buf.readVarInt();
                String group = buf.readUtf(64);
                String description = buf.readUtf(1024);
                int tree = buf.readVarInt();
                nodes.add(new TreeNodeInfo(id, kind, x, y, skill, start, name, flat, percent, cost, form, tier, level, group, description,
                        tree));
            }
            int[] links = buf.readVarIntArray(8192);
            trees.add(new TreeInfo(jobIndex, nodes, links));
        }
        message.trees = trees;
        return message;
    }

    private static void writeFloats(FriendlyByteBuf buf, float[] values) {
        buf.writeVarInt(values.length);
        for (float value : values) {
            buf.writeFloat(value);
        }
    }

    private static float[] readFloats(FriendlyByteBuf buf) {
        int count = check(buf.readVarInt(), 16);
        float[] values = new float[count];
        for (int i = 0; i < count; i++) {
            values[i] = buf.readFloat();
        }
        return values;
    }

    private static float[] readFloatPairs(FriendlyByteBuf buf) {
        int count = check(buf.readVarInt(), 64);
        float[] values = new float[count];
        for (int i = 0; i < count; i++) {
            values[i] = buf.readFloat();
        }
        return values;
    }

    /** 覚醒を、画面に要る分にする（11月27日）。 */
    private static List<AwakeningInfo> awakeningInfos(JobDef job) {
        List<AwakeningInfo> out = new ArrayList<>();
        for (JobDef.Awakening awakening : job.awakenings()) {
            out.add(new AwakeningInfo(awakening.level(), awakening.name(), awakening.description(),
                    (int) Math.round(awakening.value("combo_finish"))));
        }
        return List.copyOf(out);
    }

    private static int check(int value, int max) {
        if (value < 0 || value > max) {
            throw new IllegalArgumentException("Bad length in SyncDefinitionsS2C: " + value);
        }
        return value;
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleDefinitions(this));
    }

    public int version() {
        return version;
    }

    public List<JobInfo> jobs() {
        return jobs;
    }

    public List<SkillInfo> skills() {
        return skills;
    }
}
