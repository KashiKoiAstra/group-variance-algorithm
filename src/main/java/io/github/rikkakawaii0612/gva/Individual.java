package io.github.rikkakawaii0612.gva;

import java.util.*;

/**
 * 种群中的一个个体（Individual）。一个个体代表一种分组情况，分组情况即个体基因。
 * 
 * <p>每一个个体都有其适应度，由基因决定。适应度的计算综合考虑分组均匀度、性别分配、各科平均分、总分平均分。
 * 适应度即我们的目标函数。见{@link #getFitness()}。
 *
 * @see DataPoint
 * @see Population
 *
 * @author RikkaKawaii0612
 */
public class Individual {

    /**
     * 个体基因突变所使用的随机数生成器。
     *
     * @see #mutate()
     */
    private final Random random = new Random();

    /**
     * 每个基因片段的变异概率。
     *
     * @see #mutate()
     */
    private static final double MUTATION_CHANCE = 0.0175D;

    /**
     * 分组惩罚和性别分配惩罚的力度。
     *
     * @see #getFitness()
     */
    private static final double ARRANGEMENT_PUNISHMENT = 2.0D;
    private static final double GENDER_PUNISHMENT = 2.0D;

    /**
     * 数据点集。
     */
    private final DataPoint[] data;
    private final int[] heads;

    /**
     * 所处种群参数与分组情况（即个体基因）。
     * 在这里，基因按顺序记录每个数据点被分到的小组序号。
     */
    private final Population.Parameters parameters;
    private final int[] grouping;

    /**
     * 个体适应度，由基因决定。适应度会在尝试获取时计算，
     * 随后只有在基因突变时（{@code dirty}被设为{@code true}）才会重新计算。
     */
    private double fitness = Double.NaN;
    private boolean dirty = true;

    /**
     * 个体的构造函数。
     *
     * @param data 数据点集
     * @param parameters 种群参数
     * @param grouping 分组情况，即基因
     */
    public Individual(DataPoint[] data, int[] heads, Population.Parameters parameters, int[] grouping) {
        this.data = data;
        this.heads = heads;
        this.parameters = parameters;
        this.grouping = grouping;
    }

    /**
     * <p>计算个体适应度。只有在基因突变时（{@code dirty}被设为{@code true}）才会重新计算。
     *
     * <p>个体的适应度由基因决定。在种群进化中，适应度高的个体更有可能被选中，并保留基因遗传下来。
     *
     * <p>适应度计算遵循一定算法。首先，计算各科目成绩以及总分的小组平均分的方差，
     * 然后相加，再对不符合分组均匀规则（每组人数应尽可能均匀）、性别分配规则（每组
     * 必须包含至少两个男生和女生，且若组员数为偶数，则男女都应为偶数）进行一定惩罚，
     * 即增加方差值，最后计算得到：
     *
     * <center><b>个体适应度 = 1 / ( 1 + 惩罚后的加权总方差)</b></center>
     *
     * <p>因而目标函数（个体适应度）可以写为
     *
     * <center><b>f(x) = 1 / ( 1 + P<sub>A</sub> + P<sub>G</sub>
     *     + w<sub>total</sub>s<sub>total</sub><sup>2</sup>
     *     + Σ<sub>1≤i≤m</sub> w<sub>i</sub>s<sub>i</sub><sup>2</sup>)</b></center>
     *
     * 其中m表示数据项数，P<sub>A</sub>表示分组惩罚，P<sub>G</sub>表示性别分配惩罚，
     * s<sub>i</sub><sup>2</sup>表示第i项数据计算得到的方差，
     * s<sub>total</sub><sup>2</sup>表示数据总和计算得到的方差，
     * w<sub>i</sub>表示第i项数据的权重，
     * w<sub>total</sub>表示数据总和的权重。
     *
     * <p>惩罚P<sub>A</sub>, P<sub>G</sub>的具体计算规则为：
     * <ul>
     *     <li>对于偶数个组，每有一个组不为均匀人数（2 * [n / 2k] 或 2 + 2 * [n / 2k]，其中[x]
     *     表示向下取整，n为人数，k为组数）都会使P<sub>A</sub>增加{@value ARRANGEMENT_PUNISHMENT}；
     *     而对于奇数个组，至多允许一个组的人数可为 1 + 2 * [n / 2k]，其他与偶数情况一致，
     *     每一个不满足条件的组也都会使P<sub>A</sub>增加{@value ARRANGEMENT_PUNISHMENT}。</li>
     *     <li>每有一个组不满足性别分配规则都会使P<sub>G</sub>增加{@value GENDER_PUNISHMENT}。</li>
     * </ul>
     *
     * @return 个体适应度
     */
    public double getFitness() {
        // 惰性计算
        if (!this.dirty) {
            return this.fitness;
        }
        this.dirty = false;

        // 获得各数据方差之和
        double d = this.getVariance();
        if (!Double.isFinite(d)) {
            return this.fitness = 0.0D;
        }

        final int groups = this.parameters.groups();

        // 计算每组人数
        final int[] sizes = new int[groups];
        for (int i = 0; i < this.data.length; i++) {
            sizes[this.grouping[i]]++;
        }

        // 性别分配分析，统计各组的两种性别人数
        final List<Map<DataPoint.Gender, Integer>> genderMaps = new ArrayList<>();
        for (int i = 0; i < groups; i++) {
            Map<DataPoint.Gender, Integer> map = new EnumMap<>(DataPoint.Gender.class);
            map.put(DataPoint.Gender.MALE, 0);
            map.put(DataPoint.Gender.FEMALE, 0);
            genderMaps.add(map);
        }

        for (int i = 0; i < this.data.length; i++) {
            Map<DataPoint.Gender, Integer> map = genderMaps.get(this.grouping[i]);
            DataPoint.Gender gender = this.data[i].gender();
            map.put(gender, 1 + map.get(gender));
        }

        // 分组惩罚与性别分配惩罚
        final int idealGroupSize = this.data.length / groups;
        boolean bl = data.length % 2 == 0;

        for (int i = 0; i < groups; i++) {
            final int size = sizes[i];
            if (size % 2 == 0 && size != 2 * (idealGroupSize / 2) && size != 2 + 2 * (idealGroupSize / 2)) {
                d += ARRANGEMENT_PUNISHMENT;
            }
            // 奇数个学生允许有一个奇数人数的组，其人数也有限定
            if (size % 2 == 1) {
                if (bl || size != 1 + 2 * (idealGroupSize / 2)) {
                    d += ARRANGEMENT_PUNISHMENT;
                }
                bl = true;
            }

            Map<DataPoint.Gender, Integer> map = genderMaps.get(i);
            int m = map.get(DataPoint.Gender.MALE), n = map.get(DataPoint.Gender.FEMALE);
            if (m <= 1 || n <= 1 || (size % 2 == 0 && m % 2 != 0)) {
                d += GENDER_PUNISHMENT;
            }
        }

        return this.fitness = 1.0D / (1.0D + d);
    }

    /**
     * 计算各数据的加权总方差。
     *
     * <p>加权总方差等于每个小组单科成绩的平均值的方差，以及每个小组总分平均值的方差的加权和。
     * 每个科目的权重由{@link io.github.rikkakawaii0612.gva.Population.Parameters#weight()}决定。
     * 因此，要使返回的值较低，应当让小组之间的总分和单科成绩都较为接近。
     *
     * @return 加权总方差
     */
    public double getVariance() {
        // 无数据异常处理
        if (this.data.length == 0) {
            return 0.0D;
        }

        final int groups = this.parameters.groups();

        // 计算每组人数
        final int[] groupSizes = new int[groups];
        for (int i = 0; i < this.data.length; i++) {
            groupSizes[this.grouping[i]]++;
        }

        // 定义变量，为求和做准备
        double finalVariance = 0.0D;
        final double[] totalGroupAverages = new double[groups];
        final int dataSize = this.data[0].data().length;

        // 通过循环，获得每个科目成绩所得的方差，以及各组总分平均值
        double[] weights = this.parameters.weight();
        for (int m = 0; m < dataSize; m++) {
            // 获取每个小组该科成绩分别的平均值
            final double[] groupAverages = new double[groups];
            for (int i = 0; i < this.data.length; i++) {
                groupAverages[this.grouping[i]] += this.data[i].data()[m];
            }

            // 将该科平均成绩加到总分平均成绩上
            for (int i = 0; i < groupAverages.length; i++) {
                totalGroupAverages[i] += groupAverages[i] /= groupSizes[i];
            }

            // 求每个小组平均成绩的平均值
            double average = 0.0;
            for (double groupAverage : groupAverages) {
                average += groupAverage;
            }
            average /= groups;

            // 计算单科方差
            double variance = 0.0D;
            for (double value : groupAverages) {
                double d = value - average;
                variance += d * d;
            }

            // 向总方差加上一定权重的该科目方差
            finalVariance += weights[1 + m] * variance / groups;
        }

        // 计算每组总分平均值的平均值
        double totalAverage = 0.0D;
        for (double groupAverage : totalGroupAverages) {
            totalAverage += groupAverage;
        }
        totalAverage /= groups;

        // 计算总成绩的方差
        double totalVariance = 0.0D;
        for (double value : totalGroupAverages) {
            double d = value - totalAverage;
            totalVariance += d * d;
        }

        // 补上总成绩方差
        return finalVariance + weights[0] * totalVariance;
    }

    /**
     * 获取基因，即分组情况。
     *
     * @return 基因
     */
    public int[] getGrouping() {
        return this.grouping;
    }

    /**
     * 进行基因突变。个体的每个基因点都有{@value MUTATION_CHANCE}的概率随机变异，这为种群带来了多样性。
     */
    public void mutate() {
        if (this.data.length == 0) {
            return;
        }
        this.dirty = true;
        label: for (int i = 0; i < this.data.length; i++) {
            for (int j : this.heads) {
                if (i == j) {
                    continue label;
                }
            }
            if (random.nextDouble() < MUTATION_CHANCE) {
                this.grouping[i] = random.nextInt(this.parameters.groups());
            }
        }
    }

    /**
     * 复制一份该个体，防止后代共享同一个数组。
     *
     * @return 该个体的一份拷贝
     */
    public Individual copy() {
        return new Individual(this.data, this.heads, this.parameters, this.grouping.clone());
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Individual that = (Individual) o;
        return Objects.deepEquals(grouping, that.grouping);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(grouping);
    }

    @Override
    public String toString() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("Individual(").append(this.getFitness()).append(", [");
        for (int i : this.grouping) {
            stringBuilder.append(i);
        }
        return stringBuilder.append("]").toString();
    }
}
