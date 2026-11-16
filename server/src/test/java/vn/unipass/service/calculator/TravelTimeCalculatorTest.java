package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-91 TEST.md U2 to U4: estimated minutes, whole minutes rounded to the nearest (SPECS 1.3, Q6, Q15, Q22). */
class TravelTimeCalculatorTest {

    @Test
    @DisplayName("U2 Q22: walking minutes are metres / 80 rounded to the nearest, at least 1 for a distance above 0")
    void walkMinutes() {
        assertThat(TravelTimeCalculator.walkMinutes(220, 80)).isEqualTo(3);  // 2.75
        assertThat(TravelTimeCalculator.walkMinutes(111, 80)).isEqualTo(1);  // 1.39
        assertThat(TravelTimeCalculator.walkMinutes(500, 80)).isEqualTo(6);  // 6.25
        assertThat(TravelTimeCalculator.walkMinutes(0, 80)).isZero();
        assertThat(TravelTimeCalculator.walkMinutes(1, 80)).isEqualTo(1);    // never 0 for a real walk
    }

    @Test
    @DisplayName("U3 Q6: ride minutes at 35 km/h (metro) and 18 km/h (bus); metro 700 m and 12,500 m are the locked 8,595 and 18,625 distances")
    void rideMinutes() {
        assertThat(TravelTimeCalculator.rideMinutes(700, 35)).isEqualTo(1);     // 1.2
        assertThat(TravelTimeCalculator.rideMinutes(12_500, 35)).isEqualTo(21); // 21.43
        assertThat(TravelTimeCalculator.rideMinutes(3_300, 18)).isEqualTo(11);  // 11.0
        assertThat(TravelTimeCalculator.rideMinutes(0, 18)).isZero();
    }

    @Test
    @DisplayName("U4 Q15: the wait is half of the headway, rounded to the nearest")
    void waitMinutes() {
        assertThat(TravelTimeCalculator.waitMinutes(10)).isEqualTo(5);
        assertThat(TravelTimeCalculator.waitMinutes(6)).isEqualTo(3);
        assertThat(TravelTimeCalculator.waitMinutes(7)).isEqualTo(4); // 3.5 rounds up
    }

    @Test
    @DisplayName("a negative distance or headway is refused, not turned into a time")
    void negativeRefused() {
        assertThatThrownBy(() -> TravelTimeCalculator.walkMinutes(-1, 80)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> TravelTimeCalculator.rideMinutes(-1, 18)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> TravelTimeCalculator.waitMinutes(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
