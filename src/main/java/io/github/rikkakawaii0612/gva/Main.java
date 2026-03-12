package io.github.rikkakawaii0612.gva;

import java.util.*;
import java.util.stream.Collectors;

//TIP 要<b>运行</b>代码，请按 <shortcut actionId="Run"/> 或
// 点击装订区域中的 <icon src="AllIcons.Actions.Execute"/> 图标。
public class Main {
    static void main() {
//        double[] data = {1.0D, 2.0D, 5.0D, 1.0D,
//                         2.5D, 4.5D, 0.5D, 3.5D,
//                         1.5D, 3.0D, 3.5D,
//                         6.0D, 5.0D, 1.0D       };
        double[] data = {94, 87, 96, 75, 77, 71, 91, 78, 90, 75, 80, 71, 87, 79, 80, 86, 77, 87, 86, 84, 89, 86, 78, 83, 67, 79, 76,
                65, 87, 83, 93, 93, 66, 76, 93, 80, 88, 75, 88, 70, 81, 76, 76, 79, 54, 79, 79, 81, 67, 87};
//        double[][] raw = {{67.0, 70.0, 71.0, 71.0, 80.0, 80.0, 83.0, 84.0, 86.0, 87.0, 87.0, 88.0, 93.0}, {54.0, 67.0, 75.0, 75.0, 75.0, 78.0, 79.0, 86.0, 87.0, 87.0, 93.0, 94.0, 96.0}, {76.0, 76.0, 76.0, 77.0, 77.0, 78.0, 79.0, 79.0, 81.0, 83.0, 91.0, 93.0}, {65.0, 66.0, 76.0, 79.0, 79.0, 80.0, 81.0, 86.0, 87.0, 88.0, 89.0, 90.0}};
//        double[] data = new double[50];
//        for (int i = 0; i < 50; i++) {
//            data[i] = raw[i % 4][i / 4];
//        }
//        System.out.println(Arrays.toString(data));
//        List<Double> list = Arrays.stream(data).boxed().collect(Collectors.toList());
//        Collections.shuffle(list);
//        for (int i = 0; i < data.length; i++) {
//            data[i] = list.get(i);
//        }
        //double[] data = {1.0D, 2.0D, 1.0D, 2.0D, 1.0D, 2.0D, 1.5D, 2.0D};


        int capacity = 200, iteration = 10000;
        Population population = new Population(data, 7, capacity);
        population.initialize(100);
        Map<Double, Integer> results = new HashMap<>();
        for (int i = 0; i < iteration; i++) {
            double d = population.getBest().getVariance();
            population.iterate();
            if (i < 1000) continue;
            boolean bl = true;
            for (Double result : results.keySet()) {
                if (Math.abs(d - result) < 1.0E-7D) {
                    bl = false;
                    results.put(result, results.get(result) + 1);
                    break;
                }
            }
            if (bl) {
                results.put(d, 1);
            }
            //System.out.println(individual.getVariance() + ", " + individual.getFitness() + ": " + Arrays.toString(individual.getGrouping()));
        }
        List<Map.Entry<Double, Integer>> list = results.entrySet().stream().sorted(Comparator.comparingDouble(Map.Entry::getKey)).toList();
        System.out.println(list);
        System.out.println((double) list.getFirst().getValue() / iteration);
    }
}
