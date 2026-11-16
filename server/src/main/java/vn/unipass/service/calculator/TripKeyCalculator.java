package vn.unipass.service.calculator;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Trip identity of a ride, without a clock or a database. A metro trip is the scheduled departure at the boarding station that is
 * not later than the tap; weekend timetable on Saturday and Sunday, weekday otherwise (public holidays count as weekdays: the
 * docs hold no holiday calendar). Outside the published hours, or on a route with no timetable, only the minutes window decides.
 * Source: .vibe/UNI-90/SPECS.md Q1, Q2, T3; docs/database/00-danh-gia-va-pham-vi.md (tblMetroStationDeparture).
 */
public final class TripKeyCalculator {

    private TripKeyCalculator() {}

    /** The timetable of a station's day type: weekday or weekend, by the weekday of the tap. Source: UNI-90 T3. */
    public static String dayType(LocalDate onDate) {
        DayOfWeek day = onDate.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY ? "weekend" : "weekday";
    }

    /**
     * The latest departure not later than the tap time. Empty before the first departure, after the last departure, and on an
     * empty timetable: outside the published hours the minutes window decides (T3). Source: UNI-90 Q1, T3.
     */
    public static Optional<LocalTime> scheduledDeparture(LocalTime tapTime, List<LocalTime> departuresOfTheDay) {
        if (departuresOfTheDay.isEmpty()) {
            return Optional.empty();
        }
        LocalTime last = departuresOfTheDay.stream().max(LocalTime::compareTo).orElseThrow();
        if (tapTime.isAfter(last)) {
            return Optional.empty();
        }
        LocalTime best = null;
        for (LocalTime departure : departuresOfTheDay) {
            if (!departure.isAfter(tapTime) && (best == null || departure.isAfter(best))) {
                best = departure;
            }
        }
        return Optional.ofNullable(best);
    }

    /** The stored key of a metro trip: line:direction:HH:mm. Source: UNI-90 Q1. */
    public static String metroTripKey(String lineCode, String directionCode, LocalTime departure) {
        return lineCode + ":" + directionCode + ":" + departure.withSecond(0).withNano(0);
    }

    /** The stored key of a bus trip: the shift id of the vehicle. Source: UNI-90 U1. */
    public static String busTripKey(long vehicleAssignmentId) {
        return "SHIFT:" + vehicleAssignmentId;
    }

    /**
     * True when a second tap-in belongs to the ride already open: fewer than windowMinutes since boarding. Exactly the window or
     * more is a new trip. Used only when no trip key exists. Source: UNI-90 T3, U5 unit behavior.
     */
    public static boolean isSameTripWindow(OffsetDateTime boardedAt, OffsetDateTime tappedAt, int windowMinutes) {
        return Duration.between(boardedAt, tappedAt).compareTo(Duration.ofMinutes(windowMinutes)) < 0;
    }
}
