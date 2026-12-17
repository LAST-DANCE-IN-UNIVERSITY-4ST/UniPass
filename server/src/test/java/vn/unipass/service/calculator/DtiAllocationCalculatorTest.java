package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.DtiAllocationCalculator.MonthShare;
import vn.unipass.service.calculator.DtiAllocationCalculator.MonthWindow;
import vn.unipass.service.calculator.DtiAllocationCalculator.RouteShare;
import vn.unipass.service.calculator.DtiAllocationCalculator.RouteWeight;

/** UNI-32 TEST.md U1 to U9: pure rules, no Spring, no I/O. */
class DtiAllocationCalculatorTest {

    @Test
    @DisplayName("U1 weightMilli of 20 boardings, 50,000 m at bus rates is 82,500,000 (Q17)")
    void u1_busWeightMilli() {
        assertThat(DtiAllocationCalculator.weightMilli(20, 50000, 3000, 450)).isEqualTo(82_500_000L);
    }

    @Test
    @DisplayName("U2 weightMilli of 10 boardings, 40,000 m at metro rates is 114,000,000 (Q17)")
    void u2_metroWeightMilli() {
        assertThat(DtiAllocationCalculator.weightMilli(10, 40000, 8000, 850)).isEqualTo(114_000_000L);
    }

    @Test
    @DisplayName("U3 splitByWeight of 300,000 with weights 651,200 and 250,800 is 216,585 and 83,415, summing to 300,000 (locked)")
    void u3_lockedThreeHundredThousand() {
        List<RouteShare> shares = DtiAllocationCalculator.splitByWeight(300_000,
                List.of(new RouteWeight(1, 651_200), new RouteWeight(2, 250_800)));

        assertThat(shares).extracting(RouteShare::routeId, RouteShare::amountVnd)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(1, 216_585L), org.assertj.core.groups.Tuple.tuple(2, 83_415L));
        assertThat(shares.stream().mapToLong(RouteShare::amountVnd).sum()).isEqualTo(300_000L);
    }

    @Test
    @DisplayName("UNI-99 U9 splitByWeight of 375,000 with weights 651,200 and 250,800 is 270,732 and 104,268, summing to 375,000 (08 §4.4 largest remainder: .7073 beats .2927)")
    void u99_9_freeTicketTotalOver375k() {
        List<RouteShare> shares = DtiAllocationCalculator.splitByWeight(375_000,
                List.of(new RouteWeight(1, 651_200), new RouteWeight(2, 250_800)));

        assertThat(shares).extracting(RouteShare::routeId, RouteShare::amountVnd)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(1, 270_732L), org.assertj.core.groups.Tuple.tuple(2, 104_268L));
        assertThat(shares.stream().mapToLong(RouteShare::amountVnd).sum()).isEqualTo(375_000L);
    }

    @Test
    @DisplayName("U4 splitByWeight of 500,000 bus/metro weights is 209,924 and 290,076, summing to 500,000 (locked, Q17)")
    void u4_lockedFiveHundredThousand() {
        List<RouteShare> shares = DtiAllocationCalculator.splitByWeight(500_000,
                List.of(new RouteWeight(1, 82_500_000), new RouteWeight(2, 114_000_000)));

        assertThat(shares).extracting(RouteShare::routeId, RouteShare::amountVnd)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(1, 209_924L), org.assertj.core.groups.Tuple.tuple(2, 290_076L));
        assertThat(shares.stream().mapToLong(RouteShare::amountVnd).sum()).isEqualTo(500_000L);
    }

    @Test
    @DisplayName("U5 a tied remainder in splitByWeight goes to the smaller RouteId, regardless of input order (C2)")
    void u5_tieBreaksByRouteId() {
        List<RouteShare> shares = DtiAllocationCalculator.splitByWeight(3, List.of(new RouteWeight(5, 10), new RouteWeight(2, 10)));

        assertThat(shares).extracting(RouteShare::routeId, RouteShare::amountVnd)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(2, 2L), org.assertj.core.groups.Tuple.tuple(5, 1L));
    }

    @Test
    @DisplayName("U6 monthlyWindows of a 1-day pass is one window, start equals end (V18 MULTI_DAY)")
    void u6_dayPassOneWindow() {
        List<MonthWindow> windows = DtiAllocationCalculator.monthlyWindows(OffsetDateTime.parse("2026-11-02T08:00:00Z"), (short) 1);

        assertThat(windows).containsExactly(new MonthWindow(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 2), 1));
    }

    @Test
    @DisplayName("U7 monthlyWindows of a 30-day pass activated 15/10 is Oct 15-31 (17 days) then Nov 1-13 (13 days) (Q14)")
    void u7_monthPassTwoWindows() {
        List<MonthWindow> windows = DtiAllocationCalculator.monthlyWindows(OffsetDateTime.parse("2026-10-15T08:00:00Z"), (short) 30);

        assertThat(windows).containsExactly(
                new MonthWindow(LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 31), 17),
                new MonthWindow(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 13), 13));
    }

    @Test
    @DisplayName("U8 splitByDays of 500,000 over 17 and 13 days is 283,333 and 216,667, summing to 500,000 (locked, D3)")
    void u8_lockedMonthlySplit() {
        List<MonthShare> shares = DtiAllocationCalculator.splitByDays(500_000, List.of(
                new MonthWindow(LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 31), 17),
                new MonthWindow(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 13), 13)));

        assertThat(shares).extracting(MonthShare::windowStart, MonthShare::amountVnd).containsExactly(
                org.assertj.core.groups.Tuple.tuple(LocalDate.of(2026, 10, 15), 283_333L),
                org.assertj.core.groups.Tuple.tuple(LocalDate.of(2026, 11, 1), 216_667L));
        assertThat(shares.stream().mapToLong(MonthShare::amountVnd).sum()).isEqualTo(500_000L);
    }

    @Test
    @DisplayName("U9 a tied remainder in splitByDays goes to the earlier WindowStart, regardless of input order (D2)")
    void u9_tieBreaksByWindowStart() {
        MonthWindow later = new MonthWindow(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 2), 1);
        MonthWindow earlier = new MonthWindow(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1), 1);

        List<MonthShare> shares = DtiAllocationCalculator.splitByDays(3, List.of(later, earlier));

        assertThat(shares).extracting(MonthShare::windowStart, MonthShare::amountVnd).containsExactly(
                org.assertj.core.groups.Tuple.tuple(LocalDate.of(2026, 1, 1), 2L),
                org.assertj.core.groups.Tuple.tuple(LocalDate.of(2026, 1, 2), 1L));
    }
}
