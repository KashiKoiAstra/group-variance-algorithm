package io.github.rikkakawaii0612.gva;

public record DataPoint(int number, double[] data, Gender gender) {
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
