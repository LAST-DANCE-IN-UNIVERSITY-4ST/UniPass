package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-97 TEST.md U22: who sees and reviews an alert (SPECS Q53, Q54, Q63, Q72 a). */
class AlertScopeCalculatorTest {

    @Test
    @DisplayName("U22 the REGULATOR sees and reviews every alert, including one with no organization")
    void regulatorSeesAll() {
        assertThat(AlertScopeCalculator.canSee("REGULATOR", 1, 5)).isTrue();
        assertThat(AlertScopeCalculator.canReview("REGULATOR", 1, null)).isTrue();
    }

    @Test
    @DisplayName("U22 an operator sees and reviews only its own alerts")
    void operatorSeesOwn() {
        assertThat(AlertScopeCalculator.canSee("BUS_OPERATOR", 5, 5)).isTrue();
        assertThat(AlertScopeCalculator.canReview("BUS_OPERATOR", 5, 5)).isTrue();
        assertThat(AlertScopeCalculator.canSee("BUS_OPERATOR", 5, 6)).isFalse();
        assertThat(AlertScopeCalculator.canReview("METRO_OPERATOR", 6, 5)).isFalse();
    }

    @Test
    @DisplayName("U22 an alert with no organization is for the REGULATOR alone; an account with no organization sees nothing")
    void nullOrganization() {
        assertThat(AlertScopeCalculator.canSee("BUS_OPERATOR", 5, null)).isFalse();
        assertThat(AlertScopeCalculator.canSee(null, null, 5)).isFalse();
    }
}
