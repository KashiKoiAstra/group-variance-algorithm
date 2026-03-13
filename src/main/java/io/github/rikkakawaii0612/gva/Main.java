package io.github.rikkakawaii0612.gva;

import java.util.*;
import java.util.function.Function;

public class Main {
    static void main() {
        DataPoint[] dataPoints = new DataPoint[58];
        ExcelUtil.readExcel("C:\\Users\\Administrator\\Desktop\\app\\data.xlsx",
                row -> dataPoints[row.getRowNum()] = new DataPoint(
                        (int) row.getCell(0).getNumericCellValue(),
                        new double[]{
                                row.getCell(3).getNumericCellValue(),
                                row.getCell(4).getNumericCellValue(),
                                row.getCell(5).getNumericCellValue(),
                                row.getCell(6).getNumericCellValue(),
                                row.getCell(7).getNumericCellValue(),
                                row.getCell(8).getNumericCellValue()
                        },
                        "男".equals(row.getCell(2).getStringCellValue()) ? DataPoint.Gender.MALE : DataPoint.Gender.FEMALE),
                0, 57);

        int groups = 9, capacity = 200, iteration = 1000;
        Individual best = null;
        for (int i = 0; i < 50; i++) {
            Individual individual = evolute(dataPoints, groups, capacity, iteration);
            if (best == null || best.getFitness() < individual.getFitness()) {
                best = individual;
            }
        }
        System.out.println("Total Variance: " + best.getVariance());
        System.out.println("Fitness: " + best.getFitness());
        System.out.println("Result: ");
        System.out.println(formatResult(dataPoints, groups, best.getGrouping()));
    }

    public static Individual evolute(DataPoint[] data, int groups, int capacity, int iteration) {
        Population population = new Population(data, groups, capacity);
        population.initialize(capacity);
        for (int i = 0; i < iteration; i++) {
            population.iterate();
        }
        return population.getBest();
    }

    public static String formatResult(DataPoint[] data, int groups, int[] grouping) {
        if (data.length == 0) {
            return "No Data Involved";
        }
        List<List<DataPoint>> groupList = new ArrayList<>();
        for (int i = 0; i < groups; i++) {
            groupList.add(new ArrayList<>());
        }
        for (int i = 0; i < grouping.length; i++) {
            groupList.get(grouping[i]).add(data[i]);
        }
        groupList.forEach(list -> list.sort(Comparator.comparingInt(DataPoint::number)));
        groupList.sort(Comparator
                .comparingInt((List<DataPoint> list) -> list.size())
                .reversed()
                .thenComparingInt(list -> list.getFirst().number()));
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("----------------------------------------Number Groupings----------------------------------------\n")
                .append(getSingleDataList(groupList, DataPoint::number, Integer.class));
        for (int i = 0; i < data[0].data().length; i++) {
            int finalI = i;
            stringBuilder
                    .append("----------------------------------------Data ")
                    .append(1 + i)
                    .append(" Groupings----------------------------------------\n")
                    .append(getSingleDataList(groupList, point -> point.data()[finalI]));
        }
        stringBuilder.append("----------------------------------------Gender Groupings----------------------------------------\n")
                .append(getSingleDataList(groupList, DataPoint::gender, DataPoint.Gender.class));
        return stringBuilder.toString();
    }

    private static String getSingleDataList(List<List<DataPoint>> data,
                                            Function<DataPoint, Double> target) {
        return getSingleDataList(data, target, Double.class);
    }

    private static <T> String getSingleDataList(List<List<DataPoint>> data,
                                                Function<DataPoint, T> target,
                                                Class<T> clazz) {
        final StringBuilder stringBuilder = new StringBuilder();
        final int len = data.size();
        final double[] averages = new double[len];
        final boolean avg = clazz == Double.class;
        for (int i = 0; i < len; i++) {
            final List<DataPoint> list = data.get(i);
            stringBuilder.append(1 + i).append(": [");
            for (int j = 0; j < list.size(); j++) {
                if (j > 0) {
                    stringBuilder.append(", ");
                }
                stringBuilder.append(target.apply(list.get(j)));
            }
            stringBuilder.append("]");
            if (avg) {
                stringBuilder.append(" avg. ").append(averages[i] = list.stream().map(target).mapToDouble(value -> (double) value).sum() / list.size());
            }
            stringBuilder.append("\n");
        }
        if (avg) {
            final double totalAverage = Arrays.stream(averages).sum() / len;
            double variance = 0.0D;
            for (double average : averages) {
                double d = average - totalAverage;
                variance += d * d;
            }
            stringBuilder.append("Average: ").append(totalAverage).append("; Variance: ").append(variance / len).append("\n");
        }
        return stringBuilder.append("\n").toString();
    }
}
