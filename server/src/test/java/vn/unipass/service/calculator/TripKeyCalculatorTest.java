package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-90 TEST.md U1 to U5: which trip a tap belongs to. Oracle: SPECS Q1, Q2, T3; no number is recomputed from the code. */
class TripKeyCalculatorTest {

    private static final List<LocalTime> TIMETABLE = List.of(LocalTime.of(6, 0), LocalTime.of(6, 10), LocalTime.of(6, 20));

    @Test
    @DisplayName("U1 Q1: a tap exactly on a departure belongs to that departure, not the one before")
    void tapOnDepartureTakesThatDeparture() {
        assertThat(TripKeyCalculator.scheduledDeparture(LocalTime.of(6, 10), TIMETABLE)).contains(LocalTime.of(6, 10));
    }

    @Test
    @DisplayName("U2 Q1: a tap between two departures takes the earlier one")
    void tapBetweenTakesEarlier() {
        assertThat(TripKeyCalculator.scheduledDeparture(LocalTime.of(6, 14, 59), TIMETABLE)).contains(LocalTime.of(6, 10));
    }

    @Test
    @DisplayName("U3 T3: before the first and after the last departure there is no scheduled trip")
    void outsidePublishedHoursIsEmpty() {
        assertThat(TripKeyCalculator.scheduledDeparture(LocalTime.of(5, 59, 59), TIMETABLE)).isEmpty();
        assertThat(TripKeyCalculator.scheduledDeparture(LocalTime.of(6, 20, 1), TIMETABLE)).isEmpty();
        assertThat(TripKeyCalculator.scheduledDeparture(LocalTime.of(6, 20), TIMETABLE)).contains(LocalTime.of(6, 20));
        assertThat(TripKeyCalculator.scheduledDeparture(LocalTime.NOON, List.of())).isEqualTo(Optional.empty());
    }

    @Test
    @DisplayName("U4 T3: Saturday and Sunday use the weekend timetable, Monday to Friday the weekday one")
    void dayTypeByWeekday() {
        assertThat(TripKeyCalculator.dayType(LocalDate.of(2026, 11, 14))).isEqualTo("weekend"); // Saturday
        assertThat(TripKeyCalculator.dayType(LocalDate.of(2026, 11, 15))).isEqualTo("weekend"); // Sunday
        assertThat(TripKeyCalculator.dayType(LocalDate.of(2026, 11, 16))).isEqualTo("weekday"); // Monday
        assertThat(TripKeyCalculator.dayType(LocalDate.of(2026, 11, 20))).isEqualTo("weekday"); // Friday
    }

    @Test
    @DisplayName("U5 T3: fewer than N minutes is the same trip; exactly N and more is a new trip")
    void sameTripWindowBoundary() {
        OffsetDateTime boarded = OffsetDateTime.parse("2026-11-16T09:00:00+07:00");
        assertThat(TripKeyCalculator.isSameTripWindow(boarded, boarded.plusMinutes(29).plusSeconds(59), 30)).isTrue();
        assertThat(TripKeyCalculator.isSameTripWindow(boarded, boarded.plusMinutes(30), 30)).isFalse();
        assertThat(TripKeyCalculator.isSameTripWindow(boarded, boarded.plusMinutes(31), 30)).isFalse();
        assertThat(TripKeyCalculator.isSameTripWindow(boarded, boarded, 30)).isTrue();
    }

    @Test
    @DisplayName("Q1: the stored keys are line:direction:HH:mm for metro and SHIFT:id for a bus")
    void tripKeyShapes() {
        assertThat(TripKeyCalculator.metroTripKey("2A", "OUT", LocalTime.of(6, 10, 30))).isEqualTo("2A:OUT:06:10");
        assertThat(TripKeyCalculator.busTripKey(42L)).isEqualTo("SHIFT:42");
    }
}
