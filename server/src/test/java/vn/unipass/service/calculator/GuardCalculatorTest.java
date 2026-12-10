package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.domain.guard.QualityGateInput;
import vn.unipass.exception.AppException;

/**
 * UNI-97 TEST.md U2 to U7: pure rules of the speed feature, the alert threshold, the severity and the promotion gates, no Spring, no I/O.
 * Every expected number comes from .vibe/UNI-97/SPECS.md (Q5, Q8, Q9, Q27, Q32) and docs/specs/tuan-anh/de-xuat-ai-unipass-guard.md.
 */
class GuardCalculatorTest {

    private static final BigDecimal RECALL_MIN = new BigDecimal("0.80");
    private static final BigDecimal P_MIN = new BigDecimal("0.60");
    private static final BigDecimal GROUP_MAX = new BigDecimal("1.5");
    private static final UUID TRAINER = UUID.randomUUID();
    private static final UUID APPROVER = UUID.randomUUID();

    @Test
    @DisplayName("U2 speed = distance / seconds x 3.6: 6,656 m in 240 s is 99.8 km/h; no gap gives no speed")
    void u2SpeedFromDistanceAndGap() {
        assertThat(ImpliedSpeedCalculator.speedKmh(6656, 240).getAsDouble()).isEqualTo(99.84, org.assertj.core.data.Offset.offset(0.05));
        assertThat(ImpliedSpeedCalculator.speedKmh(6656, 0)).isEmpty();
    }

    @Test
    @DisplayName("U3 fewest seconds to cover 6,656 m at 80 km/h is 299.5")
    void u3MinimumTravelSeconds() {
        assertThat(ImpliedSpeedCalculator.minTravelSeconds(6656, 80)).isEqualTo(299.52, org.assertj.core.data.Offset.offset(0.05));
    }

    @Test
    @DisplayName("U4 ceiling: bus-bus 70, metro-metro 80, bus-metro 80 (larger of the two)")
    void u4Ceiling() {
        assertThat(SpeedCeilingCalculator.ceilingKmh(GuardMode.BUS, GuardMode.BUS, 70, 80)).isEqualTo(70);
        assertThat(SpeedCeilingCalculator.ceilingKmh(GuardMode.METRO, GuardMode.METRO, 70, 80)).isEqualTo(80);
        assertThat(SpeedCeilingCalculator.ceilingKmh(GuardMode.BUS, GuardMode.METRO, 70, 80)).isEqualTo(80);
    }

    @Test
    @DisplayName("U5 tau = 1 - k / N: 0.9935 for 3,090 cards and 0.998 for 10,000; N <= 0 is an error")
    void u5Tau() {
        assertThat(AlertThresholdCalculator.tau(20, 3090)).isEqualByComparingTo("0.993528");
        assertThat(AlertThresholdCalculator.tau(20, 10000)).isEqualByComparingTo("0.998");
        assertThatThrownBy(() -> AlertThresholdCalculator.tau(20, 0)).isInstanceOf(AppException.class);
    }

    @Test
    @DisplayName("U6 severity: none below tau, MEDIUM from tau, HIGH from 0.999")
    void u6Severity() {
        BigDecimal tau = new BigDecimal("0.9935");
        BigDecimal high = new BigDecimal("0.999");
        assertThat(AlertSeverityCalculator.severity(new BigDecimal("0.9934"), tau, high)).isEmpty();
        assertThat(AlertSeverityCalculator.severity(tau, tau, high)).contains("MEDIUM");
        assertThat(AlertSeverityCalculator.severity(new BigDecimal("0.999"), tau, high)).contains("HIGH");
        assertThat(AlertSeverityCalculator.severity(new BigDecimal("0.9995"), tau, high)).contains("HIGH");
    }

    private static QualityGateInput gate(double recall, double p, int days, UUID approver, Double f2Active) {
        return new QualityGateInput(0.70, f2Active, recall, p, null, days, false, TRAINER, approver);
    }

    @Test
    @DisplayName("U7 gates sit exactly on the numbers: Recall 0.80, P@20 0.60, 3 shadow days, a different approver")
    void u7Gates() {
        assertThat(QualityGateCalculator.evaluate(gate(0.80, 0.60, 3, APPROVER, 0.65), RECALL_MIN, P_MIN, GROUP_MAX, 3).failedGates()).isEmpty();
        assertThat(QualityGateCalculator.evaluate(gate(0.79, 0.60, 3, APPROVER, 0.65), RECALL_MIN, P_MIN, GROUP_MAX, 3).failedGates()).containsExactly("QG2");
        assertThat(QualityGateCalculator.evaluate(gate(0.80, 0.59, 3, APPROVER, 0.65), RECALL_MIN, P_MIN, GROUP_MAX, 3).failedGates()).containsExactly("QG3");
        assertThat(QualityGateCalculator.evaluate(gate(0.80, 0.60, 2, APPROVER, 0.65), RECALL_MIN, P_MIN, GROUP_MAX, 3).failedGates()).containsExactly("QG5");
        assertThat(QualityGateCalculator.evaluate(gate(0.80, 0.60, 3, TRAINER, 0.65), RECALL_MIN, P_MIN, GROUP_MAX, 3).failedGates()).containsExactly("QG6");
    }

    @Test
    @DisplayName("U7 with no ACTIVE model yet QG1 is skipped, and so are the shadow days (D17, first version)")
    void u7FirstVersionSkipsQg1AndShadowDays() {
        assertThat(QualityGateCalculator.evaluate(gate(0.80, 0.60, 0, APPROVER, null), RECALL_MIN, P_MIN, GROUP_MAX, 3).failedGates()).isEmpty();
    }

    @Test
    @DisplayName("U7 an ACTIVE model whose F2 is higher fails QG1")
    void u7Qg1() {
        assertThat(QualityGateCalculator.evaluate(gate(0.80, 0.60, 3, APPROVER, 0.80), RECALL_MIN, P_MIN, GROUP_MAX, 3).failedGates()).containsExactly("QG1");
    }
}
