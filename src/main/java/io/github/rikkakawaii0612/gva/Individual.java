package io.github.rikkakawaii0612.gva;

import java.util.Random;

public class Individual {
    private static final Random RANDOM = new Random();

    /*
     * The data points, which is invariable, including several aspects
     */
    private final double[] data;

    /*
     * Grouping. We record the index of group that the data point belongs to
     */
    private final int groups;
    private final int[] grouping;

    /*
     * Fitness calculation, only performed when grouping changed
     */
    private double variance = Double.NaN; // lazy calculation
    private boolean dirty = true;

    public Individual(double[] data, int groups, int[] grouping) {
        this.data = data;
        this.groups = groups;
        this.grouping = grouping;
    }

    public double getFitness() {
        double d = this.getVariance();
        final int idealGroupSize = this.data.length / this.groups;
        final int[] sizes = new int[this.groups];
        for (int i = 0; i < this.data.length; i++) {
            sizes[this.grouping[i]]++;
        }
        for (int i = 0; i < this.groups; i++) {
            if (sizes[i] < idealGroupSize || sizes[i] > 1 + idealGroupSize) {
                d += 0.1D;
            }
        }
        return 1.0D / (1.0D + d);
    }

    // Variance is only calculated when dirty
    public double getVariance() {
        if (!this.dirty) {
            return this.variance;
        }
        this.dirty = false;
        final double[] groupAverages = new double[this.groups];
        final int[] groupSizes = new int[this.groups];
        for (int i = 0, k; i < this.data.length; i++) {
            k = this.grouping[i];
            groupAverages[k] += this.data[i];
            groupSizes[k]++;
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
        return this.variance = variance / this.groups;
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
