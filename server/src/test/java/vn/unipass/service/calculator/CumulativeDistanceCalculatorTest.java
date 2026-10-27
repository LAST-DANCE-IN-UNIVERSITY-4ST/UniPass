package vn.unipass.service.calculator;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CumulativeDistanceCalculatorTest {

    @Test
    void u1_metresBetween_station1To2_is700() {
        // Oracle: SPECS §1.9 / Q-SEED2 / docs/database/04 §1
        assertEquals(700, CumulativeDistanceCalculator.metresBetween(0, 700));
    }

    @Test
    void u2_metresBetween_isDirectionIndependent() {
        // Oracle: SPECS §1.4 absolute difference
        assertEquals(700, CumulativeDistanceCalculator.metresBetween(700, 0));
    }

    @Test
    void u3_metresBetween_station1To12_is12500() {
        // Oracle: Q-SEED2 / docs/database/04 §1
        assertEquals(12_500, CumulativeDistanceCalculator.metresBetween(0, 12_500));
    }

    @Test
    void u4_metresBetween_busStop1To4_is6000() {
        // Oracle: Q-SEED2 BUS01_04 cum 6000
        assertEquals(6_000, CumulativeDistanceCalculator.metresBetween(0, 6_000));
    }
}
