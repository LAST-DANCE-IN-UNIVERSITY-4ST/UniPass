package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-66 TEST.md U1–U3: the run and statement numbers of srs-08 UP-CLR-23. */
class SettlementNumbersTest {

    @Test
    @DisplayName("U1 the first run of October 2026 is CLR-20261001-001 (UP-CLR-23)")
    void u1_runNumberOfOctober() {
        assertThat(SettlementNumbers.runNo(LocalDate.parse("2026-10-01"), 1)).isEqualTo("CLR-20261001-001");
    }

    @Test
    @DisplayName("U2 a counter of 0 is refused: counters start at 1 (Q7 (d))")
    void u2_counterStartsAtOne() {
        assertThatThrownBy(() -> SettlementNumbers.runNo(LocalDate.parse("2026-10-01"), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("U3 Transerco's statement of version 1 is CLR-20261001-001-TRANSERCO-V1 (UP-CLR-23)")
    void u3_statementNumber() {
        assertThat(SettlementNumbers.statementNo("CLR-20261001-001", "TRANSERCO", 1)).isEqualTo("CLR-20261001-001-TRANSERCO-V1");
    }
}
