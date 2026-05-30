package lottery.service;

import java.security.SecureRandom;
import java.util.List;
import java.util.TreeSet;

public final class LotteryRules {
    public static final int COMBINATION_SIZE = 6;
    public static final int MIN_NUMBER = 1;
    public static final int MAX_NUMBER = 49;

    private static final SecureRandom RANDOM = new SecureRandom();

    private LotteryRules() {
    }

    public static List<Integer> normalizeCombination(List<Integer> numbers) {
        if (numbers == null) {
            throw new IllegalArgumentException("Combination must be provided");
        }

        if (numbers.size() != COMBINATION_SIZE) {
            throw new IllegalArgumentException("Combination must contain exactly 6 numbers");
        }

        TreeSet<Integer> uniqueNumbers = new TreeSet<>();
        for (Integer number : numbers) {
            if (number == null) {
                throw new IllegalArgumentException("Combination cannot contain null values");
            }

            if (number < MIN_NUMBER || number > MAX_NUMBER) {
                throw new IllegalArgumentException("Combination numbers must be between 1 and 49");
            }

            uniqueNumbers.add(number);
        }

        if (uniqueNumbers.size() != numbers.size()) {
            throw new IllegalArgumentException("Combination numbers must be unique");
        }

        return List.copyOf(uniqueNumbers);
    }

    public static List<Integer> generateWinningCombination() {
        TreeSet<Integer> numbers = new TreeSet<>();
        while (numbers.size() < COMBINATION_SIZE) {
            numbers.add(RANDOM.nextInt(MAX_NUMBER) + MIN_NUMBER);
        }
        return List.copyOf(numbers);
    }
}
