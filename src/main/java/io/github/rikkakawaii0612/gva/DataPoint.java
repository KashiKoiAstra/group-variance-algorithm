package io.github.rikkakawaii0612.gva;

/**
 * 数据点，描述了一位学生的编号、名字、性别和各科成绩数据。
 *
 * @param number          编号
 * @param name            名字
 * @param data            成绩数据的数组，可以存储多科
 * @param gender          性别
 */
public record DataPoint(int number, String name, double[] data, Gender gender) {

    /**
     * 学生性别，只能为“男”或“女”。
     */
    public enum Gender {
        MALE {
            @Override
            public String toString() {
                return " Male ";
            }
        },
        FEMALE {
            @Override
            public String toString() {
                return "Female";
            }
        }
    }
}
