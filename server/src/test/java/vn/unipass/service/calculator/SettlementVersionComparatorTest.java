package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.enums.RevenueClass;
import vn.unipass.service.calculator.SettlementVersionComparator.LineDelta;
import vn.unipass.service.calculator.SettlementVersionComparator.OrganizationDelta;
import vn.unipass.service.calculator.SettlementVersionComparator.VersionLine;

/** Unit tests of the version comparison (TEST.md U9–U11). The oracle is plain subtraction, QT §13.1 mục 5. */
class SettlementVersionComparatorTest {

    private static final int TRANSERCO = 1;
    private static final int ROUTE_A = 10;
    private static final int ROUTE_B = 11;

    @Test
    @DisplayName("U9 an amount that rose from 100,000 to 120,000 is +20,000, and so is the organization total")
    void u9_riseIsPositive() {
        List<OrganizationDelta> result = SettlementVersionComparator.compare(
                List.of(new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.PASS_PRORATA, 100_000)),
                List.of(new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.PASS_PRORATA, 120_000)));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).deltaVnd()).isEqualTo(20_000);
        assertThat(result.get(0).lines()).extracting(LineDelta::fromAmountVnd, LineDelta::toAmountVnd, LineDelta::deltaVnd)
                .containsExactly(tuple(100_000L, 120_000L, 20_000L));
    }

    @Test
    @DisplayName("U10 a route that disappeared falls by its old amount")
    void u10_removedRouteIsNegative() {
        List<OrganizationDelta> result = SettlementVersionComparator.compare(
                List.of(new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.PASS_PRORATA, 100_000),
                        new VersionLine(TRANSERCO, ROUTE_B, RevenueClass.PASS_PRORATA, 50_000)),
                List.of(new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.PASS_PRORATA, 100_000)));

        assertThat(result.get(0).lines()).filteredOn(line -> line.routeId() == ROUTE_B)
                .extracting(LineDelta::deltaVnd).containsExactly(-50_000L);
        assertThat(result.get(0).deltaVnd()).isEqualTo(-50_000);
    }

    @Test
    @DisplayName("U10 a route that appeared rises by its new amount")
    void u10_addedRouteIsPositive() {
        List<OrganizationDelta> result = SettlementVersionComparator.compare(
                List.of(new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.PASS_PRORATA, 100_000)),
                List.of(new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.PASS_PRORATA, 100_000),
                        new VersionLine(TRANSERCO, ROUTE_B, RevenueClass.PASS_PRORATA, 30_000)));

        assertThat(result.get(0).lines()).filteredOn(line -> line.routeId() == ROUTE_B)
                .extracting(LineDelta::fromAmountVnd, LineDelta::deltaVnd)
                .containsExactly(tuple(0L, 30_000L));
    }

    @Test
    @DisplayName("U11 two identical versions have no difference")
    void u11_identicalVersionsHaveNoDifference() {
        List<VersionLine> lines = List.of(
                new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.PASS_PRORATA, 100_000),
                new VersionLine(TRANSERCO, ROUTE_B, RevenueClass.SINGLE_RIDE, 5_000));

        List<OrganizationDelta> result = SettlementVersionComparator.compare(lines, lines);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).deltaVnd()).isZero();
        assertThat(result.get(0).lines()).extracting(LineDelta::deltaVnd).containsOnly(0L);
    }

    @Test
    @DisplayName("U9 several single-ride lines of one route add up inside one line")
    void u9_sameKeyIsSummed() {
        List<OrganizationDelta> result = SettlementVersionComparator.compare(
                List.of(new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.SINGLE_RIDE, 3_000),
                        new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.SINGLE_RIDE, 4_000)),
                List.of(new VersionLine(TRANSERCO, ROUTE_A, RevenueClass.SINGLE_RIDE, 10_000)));

        assertThat(result.get(0).lines()).hasSize(1);
        assertThat(result.get(0).lines().get(0).fromAmountVnd()).isEqualTo(7_000);
        assertThat(result.get(0).lines().get(0).deltaVnd()).isEqualTo(3_000);
    }
}
