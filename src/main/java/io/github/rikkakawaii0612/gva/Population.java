package io.github.rikkakawaii0612.gva;

import java.util.*;

/**
 * 种群（Population），即生物进化的基本单位。
 *
 * <p>一个种群包含容量允许数目的个体。在遗传算法中，种群相当于“解的集合”，
 * 种群的进化就是通过对适应度高的个体的一定选择，尝试找出更优解。
 *
 * <p>种群的进化具有<i>随机性</i>。具体来说，每次对种群进化模拟的结果都不可预测，
 * 这是因为：(1)个体基因的突变具有随机性；(2)每次迭代时父代的选择具有随机性；
 * (3)父代产生子代时基因的重新组合具有随机性。这种随机性带来了种群多样性，
 * 允许算法探索更广的解空间，故更有可能获得更优解。
 *
 * <p>种群的进化具有<i>上升性</i>。每次迭代时，种群会保留最优个体的基因，
 * 从而保证种群不会倒退。由于子代有可能继承父代的较优良基因，种群总是向前发展的。
 *
 * <p>需要注意的是，种群进化<b>不一定</b>能找到最优解。种群找到的解的可靠性，
 * 取决于设置的容量、迭代次数等参数。这就需要使用算法时使用合适的参数，
 * 以平衡解的可靠性与算法耗时。单一种群的进化可能陷入“局部低谷”：
 * 所有个体处在局部最优的区域，从而难以通过基因突变、重组找到更优解。
 * 因此，运行算法时应当创建多个种群，分别独立进化，从多次进化模拟中找到最优个体。
 *
 * @see Individual
 * @see Parameters
 *
 * @author RikkaKawaii0612
 */
public class Population {

    /**
     * 种群进化模拟所使用的随机数生成器。
     *
     * @see #chooseIndividual()
     * @see #mate(Individual, Individual)
     */
    private final Random random = new Random();

    /**
     * 每次迭代时，父代竞争选择的个体数量。
     *
     * @see #chooseIndividual()
     */
    private static final int CHOOSING_COUNT = 5;

    /**
     * 种群所含的所有个体。
     */
    public final List<Individual> individuals;

    /**
     * 种群参数。
     *
     * @see Parameters
     */
    private final Parameters parameters;

    /**
     * 算法输入的数据点集。
     */
    private final DataPoint[] data;
    private final int[] heads;

    /**
     * 创建一个新种群的构造函数。
     *
     * @param data 数据点集
     * @param parameters 种群参数
     */
    public Population(DataPoint[] data, Parameters parameters) {
        this.individuals = new ArrayList<>();
        this.parameters = parameters;
        this.data = data;

        this.heads = new int[this.parameters.groups];
        List<DataPoint> sorted = new ArrayList<>(List.of(this.data));
        sorted.sort(Comparator.comparingDouble((DataPoint point) -> Arrays.stream(point.data()).sum()).reversed()
                .thenComparingInt(DataPoint::number));
        for (int i = 0; i < this.parameters.groups; i++) {
            DataPoint dataPoint = sorted.get(i);
            int index = Arrays.binarySearch(this.data, dataPoint, Comparator.comparingInt(DataPoint::number));
            heads[i] = index;
        }
    }

    /**
     * <p>初始化种群。这会向种群放置随机基因的个体，直到个体数量达到容量限制。
     *
     * <p>个体的初始基因都满足分组均匀规则，以缩短迭代次数；
     * 同时，总成绩最靠前的几名学生将固定分到各个小组作为“领头羊”，
     * 由于特殊的变异机制和交叉机制，这些学生的分组并不会改变，
     * 从而保证“领头羊”机制不会在遗传进化中消失。
     */
    public void initialize() {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < this.data.length; i++) {
            list.add(-1);
        }

        List<DataPoint> sorted = new ArrayList<>(List.of(this.data));
        sorted.sort(Comparator.comparingDouble((DataPoint point) -> Arrays.stream(point.data()).sum()).reversed()
                .thenComparingInt(DataPoint::number));

        // 成绩最好的几个学生的序号列表
        List<Integer> topStudentsNumbers = new ArrayList<>();

        // 成绩最好的几个学生必定被分到不同的组作为组长
        for (int i = 0; i < this.parameters.groups; i++) {
            DataPoint dataPoint = sorted.get(i);
            int index = Arrays.binarySearch(this.data, dataPoint, Comparator.comparingInt(DataPoint::number));
            topStudentsNumbers.add(index);
            list.set(index, i);
        }

        // 其他学生的分组情况，会多次随机排列
        List<Integer> notTopStudents = new ArrayList<>();

        for (int i = 0, n = 0; i < this.data.length; i++) {
            if (!topStudentsNumbers.contains(i)) {
                notTopStudents.add(n % this.parameters.groups);
                list.set(i, n % this.parameters.groups);
                n++;
            }
        }
        for (int i = 0; i < this.parameters.groups; i++) {
            Collections.shuffle(notTopStudents);
            // 重新随机排列其他学生
            for (int j = 0, n = 0; j < this.data.length; j++) {
                if (!topStudentsNumbers.contains(j)) {
                    list.set(j, notTopStudents.get(n));
                    n++;
                }
            }
            this.individuals.add(new Individual(this.data, this.heads, this.parameters, list.stream().mapToInt(Integer::intValue).toArray()));
        }
    }

    /**
     * 选择优良父代。这会从种群中选出{@value CHOOSING_COUNT}个个体，
     * 并选择出适应度最高的个体。这种选择方式也叫做锦标赛选择。
     *
     * @return 抽样选择得到的最优个体
     */
    private Individual chooseIndividual() {
        Individual chosen = null;
        for (int i = 0; i < CHOOSING_COUNT; i++) {

            Individual individual = this.individuals.get(this.random.nextInt(this.individuals.size()));
            if (chosen == null || chosen.getFitness() < individual.getFitness()) {
                chosen = individual;
            }
        }
        return chosen;
    }

    /**
     * 迭代一次种群。这会保留最优个体，并选择父代通过基因重组产生后代，
     * 并产生新一代的种群。
     */
    public void iterate() {
        // 种群无个体时（可能未初始化）不迭代
        if (this.individuals.isEmpty()) {
            return;
        }

        // 新一代种群的个体列表
        List<Individual> list = new ArrayList<>();

        // 选出并保留最优个体
        Individual best = this.getBest();
        list.add(best.copy());

        // 不断选择父代产生子代，直到填满新种群
        int i = 0;
        while (list.size() < this.parameters.capacity) {
            // 选择父代，通过基因重组产生子代
            Individual x = this.chooseIndividual();
            Individual y = this.chooseIndividual();
            Individual individual = this.mate(x, y);
            if (this.individuals.contains(individual)) {
                i++;
                if (i < 100) {
                    continue;
                } else {
                    i = 0;
                }
            }

            // 子代进行基因突变
            individual.mutate();

            list.add(individual);
        }

        // 设置种群个体为新一代个体
        this.individuals.clear();
        this.individuals.addAll(list);
    }

    /**
     * 通过给定父代产生新的个体。新的个体的基因来自父代双方，
     * 选择机制为每个基因片段随机选择父代一方继承。
     *
     * @param x 父代
     * @param y 父代
     * @return 新个体
     */
    public Individual mate(Individual x, Individual y) {
        int[] grouping = new int[this.data.length];
        int[] xGrouping = x.getGrouping(), yGrouping = y.getGrouping();
        for (int i = 0; i < this.data.length; i++) {
            grouping[i] = random.nextInt(2) == 0 ? xGrouping[i] : yGrouping[i];
        }
//        int i = this.random.nextInt(this.data.length);
//        boolean bl = this.random.nextBoolean();
//        System.arraycopy(bl ? xGrouping : yGrouping, 0, grouping, 0, i);
//        System.arraycopy(bl ? yGrouping : xGrouping, i, grouping, i, this.data.length - i);
        return new Individual(this.data, this.heads, this.parameters, grouping);
    }

    /**
     * 获取种群最优个体。
     *
     * @return 最优个体
     */
    public Individual getBest() {
        Individual best = null;
        for (Individual individual : this.individuals) {
            if (best == null || best.getFitness() < individual.getFitness()) {
                best = individual;
            }
        }
        return best;
    }

    /**
     * 种群参数。种群容量决定每次迭代时个体数目的上限，
     * 权重列表决定每个科目计算方差时获得的权重，
     * 其中第一项为总分权重，后面若干项为各单科权重。
     *
     * @param groups 分组个数
     * @param capacity 种群容量
     * @param weight 权重列表
     */
    public record Parameters(int groups, int capacity, double[] weight) {
    }
}
