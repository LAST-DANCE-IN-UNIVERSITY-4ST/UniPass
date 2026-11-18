package vn.unipass.service.calculator;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * When an EMAIL may go out given the passenger's quiet hours: at once outside them, at their end inside them.
 * A window may cross midnight. Pure logic, no Spring state, no I/O.
 * Source: docs/database/09-dispute-notification-report.md §4.6; .vibe/UNI-81/SPECS.md Q10 (2); docs/database/11-system-audit.md DEFAULT_TZ.
 */
public final class QuietHoursCalculator {

    private QuietHoursCalculator() {
    }

    /** Returns now when no window is set or now is outside it, else the next end of the window in the given zone. Source: UNI-81 Q10 (2). */
    public static OffsetDateTime scheduleAt(OffsetDateTime now, LocalTime start, LocalTime end, ZoneId zone) {
        if (start == null || end == null || start.equals(end)) {
            return now;
        }
        ZonedDateTime local = now.atZoneSameInstant(zone);
        LocalTime time = local.toLocalTime();
        boolean crossesMidnight = start.isAfter(end);
        boolean inside = crossesMidnight
                ? !time.isBefore(start) || time.isBefore(end)
                : !time.isBefore(start) && time.isBefore(end);
        if (!inside) {
            return now;
        }
        ZonedDateTime endAt = local.with(end);
        if (crossesMidnight && !time.isBefore(start)) {
            endAt = local.plusDays(1).with(end);
        }
        return endAt.toOffsetDateTime();
    }
}
