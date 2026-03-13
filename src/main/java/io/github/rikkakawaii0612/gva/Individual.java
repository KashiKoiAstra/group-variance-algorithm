package io.github.rikkakawaii0612.gva;

import java.util.*;

/**
 * 个体。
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
     * 小组个数与分组情况（即个体的“基因”）。
     * 在这里，“基因”按顺序记录每个数据点被分到的小组序号。
     */
    private final int groups;
    private final int[] grouping;

    /**
     * 个体适应度，由“基因”决定。适应度会在尝试获取时计算，
     * 随后只有在基因突变时（dirty被设为true）才会重新计算。
     */
    private double fitness = Double.NaN;
    private boolean dirty = true;

    /**
     * 个体的构造函数。
     *
     * @param data 数据点集
     * @param groups 小组个数
     * @param grouping 分组情况，即“基因”
     */
    public Individual(DataPoint[] data, int groups, int[] grouping) {
        this.data = data;
        this.groups = groups;
        this.grouping = grouping;
    }

    /**
     * 获取个体适应度。只有在基因突变时（dirty被设为true）才会重新计算。
     *
     * @return 个体适应度
     */
    public double getFitness() {
        if (!this.dirty) {
            return this.fitness;
        }
        this.dirty = false;
        double d = this.getVariance();
        if (!Double.isFinite(d)) {
            return this.fitness = 0.0D;
        }
        final int[] sizes = new int[this.groups];
        for (int i = 0; i < this.data.length; i++) {
            sizes[this.grouping[i]]++;
        }

        final List<Map<DataPoint.Gender, Integer>> genderMaps = new ArrayList<>();
        for (int i = 0; i < this.groups; i++) {
            genderMaps.add(new EnumMap<>(DataPoint.Gender.class));
        }
        for (int i = 0; i < this.data.length; i++) {
            Map<DataPoint.Gender, Integer> map = genderMaps.get(this.grouping[i]);
            DataPoint.Gender gender = this.data[i].gender();
            if (!map.containsKey(gender)) {
                map.put(gender, 1);
            } else {
                map.put(gender, 1 + map.get(gender));
            }
        }
        final int idealGroupSize = this.data.length / this.groups;
        for (int i = 0; i < this.groups; i++) {
            if (sizes[i] < idealGroupSize || sizes[i] > 1 + idealGroupSize) {
                d += 1.0D;
            }
            Map<DataPoint.Gender, Integer> map = genderMaps.get(i);
            int m = map.get(DataPoint.Gender.MALE), n = map.get(DataPoint.Gender.FEMALE);
            if (m <= 1 || n <= 1) {
                d += 1.0D;
            } else if (sizes[i] % 2 == 0 && m % 2 != 0) {
                d += 1.0D;
            }
        }
        return this.fitness = 1.0D / (1.0D + d);
    }

    public double getVariance() {
        if (this.data.length == 0) {
            return 0.0D;
        }
        final int[] groupSizes = new int[this.groups];
        for (int i = 0; i < this.data.length; i++) {
            groupSizes[this.grouping[i]]++;
        }
        double finalVariance = 0.0D;
        for (int m = 0; m < this.data[0].data().length; m++) {
            final double[] groupAverages = new double[this.groups];
            for (int i = 0; i < this.data.length; i++) {
                groupAverages[this.grouping[i]] += this.data[i].data()[m];
            }
            for (int i = 0; i < groupAverages.length; i++) {
                groupAverages[i] /= groupSizes[i];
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

        return finalVariance;
    }

    public int[] getGrouping() {
        return this.grouping;
    }

    // Mutation provides exploration of the best solution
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

    public Individual copy() {
        return new Individual(this.data, this.groups, this.grouping.clone());
    }
}
