package io.github.rikkakawaii0612.gva;

import java.util.*;

/**
 * 种群中的一个个体。一个个体代表一种分组情况，分组情况即个体基因。
 * 
 * <p>每一个个体都有其适应度，由基因决定。适应度的计算综合考虑分组均匀度、性别分配、各科平均分、总分平均分。
 *
 * @see DataPoint
 * @see Population
 */
public class Individual {
    private static final Random RANDOM = new Random();

    /**
     * 数据点集。
     */
    private final DataPoint[] data;

    /**
     * 小组个数与分组情况（即个体基因）。
     * 在这里，基因按顺序记录每个数据点被分到的小组序号。
     */
    private final int groups;
    private final int[] grouping;

    /**
     * 个体适应度，由基因决定。适应度会在尝试获取时计算，
     * 随后只有在基因突变时（dirty被设为true）才会重新计算。
     */
    private double fitness = Double.NaN;
    private boolean dirty = true;

    /**
     * 个体的构造函数。
     *
     * @param data 数据点集
     * @param groups 小组个数
     * @param grouping 分组情况，即基因
     */
    public Individual(DataPoint[] data, int groups, int[] grouping) {
        this.data = data;
        this.groups = groups;
        this.grouping = grouping;
    }

    /**
     * 获取个体适应度。只有在基因突变时（dirty被设为true）才会重新计算。
     *
     * <p>个体的适应度由基因决定。首先，计算各科目成绩以及总分的小组平均分的方差，
     * 然后相加，再对不符合分组均匀规则（每组人数应尽可能均匀）、性别分配规则（每组
     * 必须包含至少两个男生和女生，且若组员数为偶数，则男女都应为偶数）进行一定惩罚，
     * 即增加方差值，最后计算出个体适应度=1/(1+方差)。
     *
     * <p>在种群进化中，适应度高的个体更有可能被选中，并保留基因遗传下来。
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

        // 计算每组人数
        final int[] sizes = new int[this.groups];
        for (int i = 0; i < this.data.length; i++) {
            sizes[this.grouping[i]]++;
        }

        // 性别分配分析，统计各组的两种性别人数
        final List<Map<DataPoint.Gender, Integer>> genderMaps = new ArrayList<>();
        for (int i = 0; i < this.groups; i++) {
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

        // 分组均匀惩罚与性别分配惩罚
        final int idealGroupSize = this.data.length / this.groups;
        for (int i = 0; i < this.groups; i++) {
            if (sizes[i] < idealGroupSize || sizes[i] > 1 + idealGroupSize) {
                d += 1.0D;
            }
            Map<DataPoint.Gender, Integer> map = genderMaps.get(i);
            int m = map.get(DataPoint.Gender.MALE), n = map.get(DataPoint.Gender.FEMALE);
            if (m <= 1 || n <= 1 || (sizes[i] % 2 == 0 && m % 2 != 0)) {
                d += 1.0D;
            }
        }
        return this.fitness = 1.0D / (1.0D + d);
    }

    /**
     * 获取各数据方差之和。
     *
     * @return 各数据方差之和
     */
    public double getVariance() {
        if (this.data.length == 0) {
            return 0.0D;
        }
        final int[] groupSizes = new int[this.groups];
        for (int i = 0; i < this.data.length; i++) {
            groupSizes[this.grouping[i]]++;
        }
        double finalVariance = 0.0D;
        final double[] totalGroupAverages = new double[this.groups];
        final int dataSize = this.data[0].data().length;
        for (int m = 0; m < dataSize; m++) {
            final double[] groupAverages = new double[this.groups];
            for (int i = 0; i < this.data.length; i++) {
                groupAverages[this.grouping[i]] += this.data[i].data()[m];
            }
            for (int i = 0; i < groupAverages.length; i++) {
                totalGroupAverages[i] += groupAverages[i] /= groupSizes[i];
            }
            double average = 0.0;
            for (double groupAverage : groupAverages) {
                average += groupAverage;
            }
            average /= this.groups;
            double variance = 0.0D;
            for (double value : groupAverages) {
                double d = value - average;
                variance += d * d;
            }
            finalVariance += variance / this.groups;
        }

        double totalAverage = 0.0D;
        for (double groupAverage : totalGroupAverages) {
            totalAverage += groupAverage;
        }
        totalAverage /= this.groups;
        double totalVariance = 0.0D;
        for (double value : totalGroupAverages) {
            double d = value - totalAverage;
            totalVariance += d * d;
        }

        return finalVariance + totalVariance / dataSize;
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
     * 进行基因突变。个体的每个基因点都有2%随机变异，这为种群带来了多样性。
     */
    public void mutate() {
        if (this.data.length == 0) {
            return;
        }
        this.dirty = true;
        for (int i = 0; i < this.data.length; i++) {
            if (RANDOM.nextDouble() < 0.02D) {
                this.grouping[i] = RANDOM.nextInt(this.groups);
            }
        }
    }

    /**
     * 复制一份该个体，防止后代共享同一个数组。
     *
     * @return 该个体的一份拷贝
     */
    public Individual copy() {
        return new Individual(this.data, this.groups, this.grouping.clone());
    }
}
