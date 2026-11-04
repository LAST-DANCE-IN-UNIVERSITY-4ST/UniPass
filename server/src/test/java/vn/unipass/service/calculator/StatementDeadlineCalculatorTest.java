package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.exception.AppException;

/**
 * Unit tests of the confirm deadline (TEST.md U1–U4). The 5 days come from docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md
 * §13.2 a2; the calendar-day count from §13.2 a.
 */
class StatementDeadlineCalculatorTest {

    private static final int DAYS = 5;
    private static final OffsetDateTime CALCULATED = OffsetDateTime.parse("2026-11-01T00:00:00+00:00");

    @Test
    @DisplayName("U1 a statement calculated on 01/11 is overdue at 06/11 00:00 (5 days)")
    void u1_overdueAtDeadline() {
        assertThat(StatementDeadlineCalculator.isOverdue(CALCULATED, DAYS, OffsetDateTime.parse("2026-11-06T00:00:00+00:00"))).isTrue();
    }

    @Test
    @DisplayName("U2 a statement calculated on 01/11 is not overdue at 05/11 23:59")
    void u2_notOverdueOneMinuteBefore() {
        assertThat(StatementDeadlineCalculator.isOverdue(CALCULATED, DAYS, OffsetDateTime.parse("2026-11-05T23:59:00+00:00"))).isFalse();
    }

    @Test
    @DisplayName("U3 the deadline of a statement calculated on 01/11 is 06/11 00:00")
    void u3_deadlineIsCalculatedPlusFiveDays() {
        assertThat(StatementDeadlineCalculator.deadline(CALCULATED, DAYS)).isEqualTo(OffsetDateTime.parse("2026-11-06T00:00:00+00:00"));
    }

    @Test
    @DisplayName("U4 zero days is refused")
    void u4_zeroDaysRefused() {
        assertThatThrownBy(() -> StatementDeadlineCalculator.deadline(CALCULATED, 0)).isInstanceOf(AppException.class);
    }

    @Test
    @DisplayName("U4 a negative number of days is refused")
    void u4_negativeDaysRefused() {
        assertThatThrownBy(() -> StatementDeadlineCalculator.deadline(CALCULATED, -1)).isInstanceOf(AppException.class);
    }

    @Test
    @DisplayName("U3 a statement of an earlier version has no deadline (QT §13.2 c)")
    void u3_earlierVersionHasNoDeadline() {
        assertThat(StatementDeadlineCalculator.deadlineOfStatement(CALCULATED, (short) 2, (short) 1, DAYS)).isNull();
    }

    @Test
    @DisplayName("U3 a statement of the current version has the deadline")
    void u3_currentVersionHasDeadline() {
        assertThat(StatementDeadlineCalculator.deadlineOfStatement(CALCULATED, (short) 2, (short) 2, DAYS))
                .isEqualTo(OffsetDateTime.parse("2026-11-06T00:00:00+00:00"));
    }
}
