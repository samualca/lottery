package lottery.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LotteryRulesTest {
    @Test
    void normalizesValidCombination() {
        List<Integer> normalized = LotteryRules.normalizeCombination(List.of(6, 1, 4, 2, 3, 5));

        assertEquals(List.of(1, 2, 3, 4, 5, 6), normalized);
    }

    @Test
    void rejectsDuplicateNumbers() {
        assertThrows(
                IllegalArgumentException.class,
                () -> LotteryRules.normalizeCombination(List.of(1, 2, 3, 4, 5, 5))
        );
    }

    @Test
    void generatesValidWinningCombination() {
        List<Integer> combination = LotteryRules.generateWinningCombination();

        assertEquals(6, combination.size());
        assertEquals(6, combination.stream().distinct().count());
        assertTrue(combination.stream().allMatch(number -> number >= 1 && number <= 49));
    }
}
