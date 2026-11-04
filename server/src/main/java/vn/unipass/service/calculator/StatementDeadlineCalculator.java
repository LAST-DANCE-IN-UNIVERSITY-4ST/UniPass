package vn.unipass.service.calculator;

import java.time.OffsetDateTime;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * The deadline an operator has to confirm or dispute a statement: the days after the run was calculated. Days count on
 * the calendar; holidays are not skipped in this release. Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md
 * §13.2 (a, a2, b, c); .vibe/UNI-73/SPECS.md Q2.
 */
public final class StatementDeadlineCalculator {

    private StatementDeadlineCalculator() {}

    /** The moment the confirm window closes: the calculation time plus the configured days. Source: QT §13.2 b. */
    public static OffsetDateTime deadline(OffsetDateTime calculatedAt, int days) {
        if (calculatedAt == null || days <= 0) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        return calculatedAt.plusDays(days);
    }

    /**
     * The deadline shown on a statement: only a statement of the run's current version has one, because a recalculation
     * starts a new window and the older statements are superseded. Source: QT §13.2 c.
     */
    public static OffsetDateTime deadlineOfStatement(OffsetDateTime runCalculatedAt, short runVersion,
            short statementVersion, int days) {
        if (runCalculatedAt == null || statementVersion != runVersion) {
            return null;
        }
        return deadline(runCalculatedAt, days);
    }

    /** True once the window has closed: the statement may be auto-confirmed. Source: QT §7 bước 3. */
    public static boolean isOverdue(OffsetDateTime calculatedAt, int days, OffsetDateTime now) {
        return !now.isBefore(deadline(calculatedAt, days));
    }
}
