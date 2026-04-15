package io.github.rikkakawaii0612.gva;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;

/**
 * 该程序的主类。
 *
 * <p>该程序用于探究在给定成绩数据下，如何分组才能使得分组合理。
 * 程序采用遗传算法，即以一种分组情况为一个个体，通过适应度与自然选择机制，
 * 模拟种群的进化，并从中选出最优解。
 *
 * <p>我们从Excel表格中导入数据，并形成数据点（Data Point）。
 * 一个数据点由一个对应编号、学生性别和各科成绩组成。
 * 表格数据位于程序所在目录的data.xlsx文件中，
 * 而其它有关参数位于程序所在目录的config.ini文件中。
 *
 * <p>我们的分组综合考虑各科成绩与性别分配，并尝试使最终分配结果尽可能均匀、合理。
 * 为此，以下算法参数应当合理选择，以在算法耗时与解的最优度之间寻求平衡：
 * <ul>
 *     <li>种群容量（Capacity）表示每一代种群的个体数量；</li>
 *     <li>权重（Weights）决定每个科目影响分组的程度（第一项为总分，后面为单科）；</li>
 *     <li>迭代次数（Iteration）表示种群迭代的代数；</li>
 *     <li>尝试次数（Tries）表示种群进化的模拟次数。</li>
 * </ul>
 *
 * <p>通常运行该算法时会模拟多次独立的种群进化。我们使用了多线程并行计算，
 * 将任务分摊到各个CPU核心上，充分利用CPU，以此提高计算速度。
 *
 * @see DataPoint
 * @see Individual
 * @see Population
 *
 * @author RikkaKawaii0612
 */
public class Main {

    /**
     * 程序主方法。
     */
    static void main() {
        // 程序输出
        System.out.println("Grouping Algorithm by RikkaKawaii0612.");

        String jarDirectory;

        try {
            jarDirectory = IOUtil.getJarDirectory();
        } catch (URISyntaxException e) {
            System.err.println("Failed to get Jar Directory: " + e.getLocalizedMessage());
            System.err.println("Stopped running Algorithm due to missing jar directory. (This shouldn't happen!)");
            return;
        }

        int dataCount, groups, capacity, iteration, tries;
        double[] weights;

        // 读取参数配置
        try {
            String config = new String(Files.readAllBytes(Paths.get(jarDirectory, "config.ini")));
            String[] lines = config.split("\n");
            if (lines.length != 2) {
                throw new IllegalArgumentException();
            }

            String[] param = lines[0].split(", *");
            if (param.length != 5) {
                throw new IllegalArgumentException();
            }

            dataCount = Integer.parseInt(param[0].trim());
            groups = Integer.parseInt(param[1].trim());
            capacity = Integer.parseInt(param[2].trim());
            iteration = Integer.parseInt(param[3].trim());
            tries = Integer.parseInt(param[4].trim());

            if (dataCount <= 1 || groups <= 1 || capacity <= 2 || iteration <= 0 || tries <= 0) {
                throw new IllegalArgumentException();
            }

            String[] weightArr = lines[1].split(", *");
            if (weightArr.length != 7) {
                throw new IllegalArgumentException();
            }

            weights = new double[7];
            for (int i = 0; i < 7; i++) {
                weights[i] = Double.parseDouble(weightArr[i].trim());
            }
        } catch (Exception _) {
            // 配置无效，则使用默认配置
            System.out.println("[!] Warning: No valid config found. Using default config.");
            dataCount = 58;
            groups = 9;
            capacity = 10;
            iteration = 100000;
            tries = 5;
            weights = new double[]{0.1D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D};
        }

        System.out.println("Data Count: " + dataCount + "; Group Count: " + groups);
        System.out.println("Capacity: " + capacity + "; Iteration: " + iteration + "; Tries: " + tries);
        System.out.println("Weights: " + Arrays.toString(weights));
        System.out.println();


        // 数据点的导入，使用数组存储
        // 表格第一列为学生编号，第二列为姓名，第三列为性别，往后若干列为单科成绩，这里包含六科
        DataPoint[] dataPoints = new DataPoint[dataCount];

        try {
            IOUtil.readExcel(Paths.get(jarDirectory, "data.xlsx"),
                    row -> dataPoints[row.getRowNum()] = new DataPoint(
                            (int) row.getCell(0).getNumericCellValue(),
                            row.getCell(1).getStringCellValue(),
                            new double[]{
                                    row.getCell(3).getNumericCellValue(),
                                    row.getCell(4).getNumericCellValue(),
                                    row.getCell(5).getNumericCellValue(),
                                    row.getCell(6).getNumericCellValue(),
                                    row.getCell(7).getNumericCellValue(),
                                    row.getCell(8).getNumericCellValue()
                            },
                            DataPoint.Gender.of(row.getCell(2).getStringCellValue())
                                    .orElseThrow(() -> new IllegalArgumentException("Found invalid value of gender"))),
                    0, dataCount - 1);
        } catch (IOException e) {
            System.err.println("Excel File Import Failed. Message: " + e.getLocalizedMessage());
            System.err.println("Stopped running Algorithm due to missing .xlsx file.");
            return;
        } catch (Exception e) {
            System.err.println("Excel File Import Failed. Message: " + e.getLocalizedMessage());
            System.err.println("Stopped running Algorithm due to unexpected error.");
            return;
        }

        // 多线程并行运算
        final int nThreads = Runtime.getRuntime().availableProcessors();
        List<Future<Individual>> futures = new ArrayList<>();

        int finished = 0;
        Individual best = null;
        long l;

        System.out.println("Start Calculating...");

        int finalGroups = groups;
        int finalCapacity = capacity;
        int finalIteration = iteration;
        double[] finalWeights = weights;
        try (ExecutorService executor = Executors.newFixedThreadPool(nThreads)) {
            // 计时
            l = System.nanoTime();
            // 从多次种群进化模拟中寻求最优
            for (int i = 0; i < tries; i++) {
                futures.add(executor.submit(() ->
                        evolute(dataPoints, new Population.Parameters(finalGroups, finalCapacity, finalWeights), finalIteration)));
            }

            for (Future<Individual> future : futures) {
                Individual individual;
                try {
                    individual = future.get();
                } catch (InterruptedException | ExecutionException e) {
                    continue;
                }
                finished++;
                if (best == null || best.getFitness() < individual.getFitness()) {
                    best = individual;
                }
            }
        }

        // 计时结束
        long m = System.nanoTime();

        // 程序输出
        System.out.println("Calculation Finished. " + finished + " Tries Finished.");
        System.out.println("Time used: " + String.format("%.4f", (m - l) / 1.0E9D) + "s");
        if (best == null) {
            System.out.println("No solution found. This may not happen!");
            return;
        }
        System.out.println("Total Variance: " + best.getVariance());
        System.out.println("Fitness: " + best.getFitness());
        System.out.println();
        System.out.println(formatResult(dataPoints, groups, best.getGrouping()));
    }

    /**
     * 模拟一次种群进化，选出最佳个体。
     *
     * @param data 数据点集
     * @param parameters 种群参数
     * @param iteration 迭代次数，越高则得到更优解的可能性越高
     * @return 本次种群进化模拟最终的最优个体
     */
    public static Individual evolute(DataPoint[] data, Population.Parameters parameters, int iteration) {
        Population population = new Population(data, parameters);

        // 放置种群的初始个体
        population.initialize();

        // 循环迭代种群
        for (int i = 0; i < iteration; i++) {
            population.iterate();
        }

        return population.getBest();
    }

    /**
     * 将最终分组情况整理。
     *
     * @param data 数据点集
     * @param groups 小组个数
     * @param grouping 分组情况，长度与数据点个数相同，
     *                 表示各个数据点所属的组的编号
     * @return 整理后的文本
     */
    public static String formatResult(DataPoint[] data, int groups, int[] grouping) {
        // 无数据特别处理，防止意外情况，虽然一般不会发生
        if (data.length == 0) {
            return "No Data Involved";
        }

        // 转换为更方便读取的小组列表
        List<List<DataPoint>> groupList = new ArrayList<>();
        for (int i = 0; i < groups; i++) {
            groupList.add(new ArrayList<>());
        }
        for (int i = 0; i < grouping.length; i++) {
            groupList.get(grouping[i]).add(data[i]);
        }

        // 小组排序，人数偏多的小组排在前面，人数一样多的随机排，小组内部成员按总成绩由高到低排序
        groupList.forEach(list ->
                list.sort(Comparator.comparingDouble((DataPoint point) -> Arrays.stream(point.data()).sum()).reversed()));
        groupList.sort(Comparator
                .comparingInt((List<DataPoint> list) -> list.size())
                .reversed());

        // 组合各个方面数据的结果文本
        StringBuilder stringBuilder = new StringBuilder();

        // 以下为计算可能存在的分组不均/性别分配不合理问题，并发出警告
        // 计算每组人数
        final int[] sizes = new int[groups];
        for (int i = 0; i < data.length; i++) {
            sizes[grouping[i]]++;
        }

        // 性别分配分析，统计各组的两种性别人数
        final List<Map<DataPoint.Gender, Integer>> genderMaps = new ArrayList<>();
        for (int i = 0; i < groups; i++) {
            Map<DataPoint.Gender, Integer> map = new EnumMap<>(DataPoint.Gender.class);
            map.put(DataPoint.Gender.MALE, 0);
            map.put(DataPoint.Gender.FEMALE, 0);
            genderMaps.add(map);
        }
        for (int i = 0; i < data.length; i++) {
            Map<DataPoint.Gender, Integer> map = genderMaps.get(grouping[i]);
            DataPoint.Gender gender = data[i].gender();
            map.put(gender, 1 + map.get(gender));
        }

        // 分组不均与性别分配不合理的判断
        final int idealGroupSize = data.length / groups;
        boolean arrangementWarning = false, genderWarning = false;
        boolean bl = data.length % 2 == 0;

        for (int i = 0; i < groups; i++) {
            final int size = sizes[i];
            if (size % 2 == 0 && size != 2 * (idealGroupSize / 2) && size != 2 + 2 * (idealGroupSize / 2)) {
                arrangementWarning = true;
            }
            if (size % 2 == 1) {
                if (bl || size != 1 + 2 * (idealGroupSize / 2)) {
                    arrangementWarning = true;
                }
                bl = true;
            }

            Map<DataPoint.Gender, Integer> map = genderMaps.get(i);
            int m = map.get(DataPoint.Gender.MALE), n = map.get(DataPoint.Gender.FEMALE);
            if (m <= 1 || n <= 1 || (size % 2 == 0 && m % 2 != 0)) {
                genderWarning = true;
            }
        }

        if (arrangementWarning) {
            stringBuilder.append("[!] Warning: Group division is not average!\n");
        }

        if (genderWarning) {
            stringBuilder.append("[!] Warning: Gender distribution is not reasonable!\n");
        }

        if (arrangementWarning || genderWarning) {
            stringBuilder.append("[!] You may retry to find a more reasonable result.\n\n");
        }

        // 学号分组，即最终的学生分组结果
        stringBuilder.append("----------------------------------------Number Groupings----------------------------------------\n")
                .append(getSingleDataList(groupList, DataPoint::number, Integer.class));

        // 名称分组，直观结果
        stringBuilder.append("-----------------------------------------Name Groupings-----------------------------------------\n")
                .append(getSingleDataList(groupList, DataPoint::name, String.class));

        // 学生的性别分组情况，以观察男女分配
        stringBuilder.append("----------------------------------------Gender Groupings----------------------------------------\n")
                .append(getSingleDataList(groupList, DataPoint::gender, DataPoint.Gender.class));

        // 学生的总分成绩分组情况，包含各小组平均分和小组之间的方差
        stringBuilder.append("----------------------------------------Totals Groupings----------------------------------------\n")
                .append(getSingleDataList(groupList, point -> Arrays.stream(point.data()).sum()));

        // 学生的单科成绩分组情况，包含各小组平均分和小组之间的方差
        for (int i = 0; i < data[0].data().length; i++) {
            int finalI = i;
            stringBuilder
                    .append("----------------------------------------Data ")
                    .append(1 + i)
                    .append(" Groupings----------------------------------------\n")
                    .append(getSingleDataList(groupList, point -> point.data()[finalI]));
        }

        return stringBuilder.toString();
    }

    /**
     * 给需要求平均值的数据用的。
     */
    private static String getSingleDataList(List<List<DataPoint>> data,
                                            Function<DataPoint, Double> target) {
        return getSingleDataList(data, target, Double.class);
    }

    /**
     * 整理单一方面数据的结果并转化为文本。
     *
     * @param data 分组后的数据点集
     * @param target 数据点结果读取器
     * @param clazz 我也不好写这东西了反正就是求平均值要用到
     * @return 整理后的结果文本
     */
    private static <T> String getSingleDataList(List<List<DataPoint>> data,
                                                Function<DataPoint, T> target,
                                                Class<T> clazz) {
        final StringBuilder stringBuilder = new StringBuilder();
        final int len = data.size();
        final double[] averages = new double[len];
        // 如果数据类型为双精度浮点数，则额外输出平均值
        final boolean avg = clazz == Double.class;

        // 循环输出每一个小组的数据
        for (int i = 0; i < len; i++) {
            final List<DataPoint> list = data.get(i);

            // 组合文本与数据
            stringBuilder.append(1 + i).append(": [");
            for (int j = 0; j < list.size(); j++) {
                if (j > 0) {
                    stringBuilder.append(", ");
                }
                stringBuilder.append(target.apply(list.get(j)));
            }
            stringBuilder.append("]");

            // 求各组平均值并输出
            if (avg) {
                int lineLen = stringBuilder.length() - stringBuilder.lastIndexOf("\n");
                stringBuilder.append(".".repeat(74 - lineLen)).append(" avg. ").append(averages[i] = list.stream().map(target).mapToDouble(value -> (double) value).sum() / list.size());
            }
            stringBuilder.append("\n");
        }

        if (avg) {
            // 额外输出各组平均数据的平均值、最值和方差
            final double totalAverage = Arrays.stream(averages).sum() / len;
            double variance = 0.0D, min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
            for (double average : averages) {
                min = Math.min(min, average);
                max = Math.max(max, average);
                double d = average - totalAverage;
                variance += d * d;
            }
            stringBuilder.append("Min: ").append(min).append("; Max: ").append(max).append("\nAverage: ").append(totalAverage).append("; Variance: ").append(variance / len).append("\n");
        }

        return stringBuilder.append("\n").toString();
    }
}
