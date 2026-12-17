package vn.unipass.service.calculator;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-89 TEST.md U1, U2: the period rules of the spending statistics (PLAN section 2). */
class SpendingPeriodCalculatorTest {

    @Test
    @DisplayName("UNI-89 U1 the period before 1 to 30 November (30 days) is 2 to 31 October")
    void previousWindowHasTheSameLength() {
        LocalDate[] window = SpendingPeriodCalculator.previousWindow(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        assertArrayEquals(new LocalDate[] {LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 31)}, window);
    }

    @Test
    @DisplayName("UNI-89 U1 one day has a previous period of one day")
    void oneDayPeriod() {
        LocalDate[] window = SpendingPeriodCalculator.previousWindow(LocalDate.of(2026, 11, 13), LocalDate.of(2026, 11, 13));
        assertArrayEquals(new LocalDate[] {LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 12)}, window);
    }

    @Test
    @DisplayName("UNI-89 U2 31 days are bucketed by day, 32 days by month")
    void granularityLimit() {
        assertEquals("DAY", SpendingPeriodCalculator.granularity(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1)));
        assertEquals("MONTH", SpendingPeriodCalculator.granularity(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 2)));
    }

    @Test
    @DisplayName("UNI-89 a period is valid up to 366 days and never when it ends before it starts")
    void validity() {
        assertTrue(SpendingPeriodCalculator.isValid(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
        assertFalse(SpendingPeriodCalculator.isValid(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 2)));
        assertFalse(SpendingPeriodCalculator.isValid(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1)));
        assertFalse(SpendingPeriodCalculator.isValid(null, LocalDate.of(2026, 11, 1)));
    }
}
