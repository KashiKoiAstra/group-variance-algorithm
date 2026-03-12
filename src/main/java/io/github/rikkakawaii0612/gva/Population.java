package io.github.rikkakawaii0612.gva;

import java.util.*;
import java.util.stream.Collectors;

public class Population {
    private static final Random RANDOM = new Random();
    private static final int CHOOSING_COUNT = 5;
    private final List<Individual> individuals;
    private final int capacity;
    private final int groups;
    private final double[] data;

    public Population(double[] data, int groups, int capacity) {
        this.individuals = new ArrayList<>();
        this.capacity = capacity;
        this.groups = groups;
        this.data = data;
    }

    public void initialize(int count) {
        int[] arr = new int[this.data.length];
        for (int i = 0; i < this.data.length; i++) {
            arr[i] = i % this.groups;
        }
        for (int i = 0; i < count; i++) {
            this.individuals.add(new Individual(this.data, this.groups, arr.clone()));
        }
    }

    private Individual chooseIndividual() {
        Individual chosen = null;
        for (int i = 0; i < CHOOSING_COUNT; i++) {
            Individual individual = this.individuals.get(RANDOM.nextInt(this.individuals.size()));
            if (chosen == null || chosen.getFitness() < individual.getFitness()) {
                chosen = individual;
            }
        }
        return chosen;
    }

    public void iterate() {
        if (this.individuals.isEmpty()) {
            return;
        }
        Individual best = this.getBest();
        this.individuals.addAll(List.copyOf(this.individuals));
        List<Individual> list = new ArrayList<>();
        list.add(best.copy());
        while (list.size() < this.capacity) {
            Individual x = this.chooseIndividual();
            Individual y = this.chooseIndividual();
            Individual individual = this.mate(x, y);
            individual.mutate();
            list.add(individual);
        }
        this.individuals.clear();
        this.individuals.addAll(list);
    }

    public Individual mate(Individual x, Individual y) {
        int[] grouping = new int[this.data.length];
        int[] xGrouping = x.getGrouping(), yGrouping = y.getGrouping();
        for (int i = 0; i < this.data.length; i++) {
            grouping[i] = RANDOM.nextInt(2) == 0 ? xGrouping[i] : yGrouping[i];
        }
        return new Individual(this.data, this.groups, grouping);
    }

    public Individual getBest() {
        Individual best = null;
        for (Individual individual : this.individuals) {
            if (best == null || best.getFitness() < individual.getFitness()) {
                best = individual;
            }
        }
        return best;
    }
}
