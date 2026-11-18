package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.domain.clearing.SingleRideUsage;
import vn.unipass.service.RideQuery;

/**
 * UNI-84 TEST.md T10, T11, T18, T19: kilometres and ride count of a SINGLE_RIDE line, read from tblRide on a real PostgreSQL.
 * Rides are inserted directly, one organization and one route per test so no other test's rides are in the group.
 * Source: .vibe/UNI-84/SPECS.md B2, B6, B6a, Q3, Q4, Q5, Q9, Q10.
 */
class SingleRideUsageScenarioTest extends WalletScenarioSupport {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 12);
    private static final long POSITIVE_FARE_VND = 3_000L;

    @Autowired
    RideQuery rideQuery;

    private record Group(int organizationId, int routeId, UUID fareMediumId, UUID transitAccountId, String routeCode, String routeName) {}

    // One organization, one route and one fare medium: the group (Q83) a test puts its rides in.
    private Group newGroup() {
        JdbcTemplate db = admin();
        Wallet wallet = newWallet("ACTIVE");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String routeCode = "R" + suffix;
        String routeName = "Tuyen " + suffix;
        int organizationId = db.queryForObject(
                "insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, "
                        + "CreatedBy, UpdatedBy) values (?, 'Test operator', 'BUS_OPERATOR', true, true, ?, ?) returning OrganizationId",
                Integer.class, "ORG-" + suffix, SYSTEM_ID, SYSTEM_ID);
        int routeId = db.queryForObject(
                "insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 1, 'BUS_CITY', false, current_date, 'ACTIVE', ?, ?) returning RouteId",
                Integer.class, routeCode, routeName, SYSTEM_ID, SYSTEM_ID);
        UUID fareMediumId = UUID.randomUUID();
        db.update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, "
                        + "CreatedBy, UpdatedBy) values (?, ?, 'APP_QR', decode(?, 'hex'), 'ACTIVE', now(), ?, ?)",
                fareMediumId, wallet.transitAccountId(), UUID.randomUUID().toString().replace("-", ""), SYSTEM_ID, SYSTEM_ID);
        return new Group(organizationId, routeId, fareMediumId, wallet.transitAccountId(), routeCode, routeName);
    }

    // One ride of the group; the arguments are the columns the SINGLE_RIDE filter reads (08 §6 step 2).
    private void insertRide(Group group, String status, String fareStatus, String paymentClass, Integer distanceM,
            boolean exitInferred) {
        insertRideBy(group, null, status, fareStatus, paymentClass, distanceM, exitInferred);
    }

    // The same ride made by one passenger (null for a guest with no passenger on the ride, SPECS Q13).
    private void insertRideBy(Group group, UUID passengerId, String status, String fareStatus, String paymentClass,
            Integer distanceM, boolean exitInferred) {
        OffsetDateTime boardedAt = DAY.atTime(8, 0).atOffset(java.time.ZoneOffset.ofHours(7));
        admin().update("insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, PassengerId, CoverageType, RouteId, "
                        + "OrganizationId, ModeId, BoardedAt, DistanceM, DistanceSource, ExitInferred, FareAmountVnd, PaymentClass, "
                        + "Status, FareStatus, MatchingVersion) values (?, ?, ?, ?, 'STORED_VALUE', ?, ?, 1, ?, ?, ?, ?, ?, ?, ?, ?, 1)",
                DAY, group.fareMediumId(), group.transitAccountId(), passengerId, group.routeId(), group.organizationId(), boardedAt,
                distanceM, exitInferred ? "TERMINAL_DEFAULT" : "TAP_PAIR", exitInferred, POSITIVE_FARE_VND, paymentClass, status,
                fareStatus);
    }

    private void insertCompletedRideBy(Group group, UUID passengerId) {
        insertRideBy(group, passengerId, "COMPLETED", "CHARGED", "ELECTRONIC", 1_000, false);
    }

    private String fullNameOf(UUID passengerId) {
        return admin().queryForObject("select FullName from tblPassenger where PassengerId = ?", String.class, passengerId);
    }

    private SingleRideUsage usageOf(Group group) {
        List<SingleRideUsage> usages = rideQuery.singleRideUsages(DAY, DAY).stream()
                .filter(usage -> usage.organizationId() == group.organizationId() && usage.routeId() == group.routeId())
                .toList();
        assertThat(usages).hasSize(1);
        return usages.get(0);
    }

    @Test
    @DisplayName("UNI-84 T10 a finished ride and a missed-alight ride of one group add up to their metres and count 2 rides")
    void t10_finishedAndInferredRidesAddUp() {
        Group group = newGroup();
        insertRide(group, "COMPLETED", "CHARGED", "ELECTRONIC", 1_000, false);
        insertRide(group, "EXIT_INFERRED", "CHARGED", "ELECTRONIC", 2_500, true);

        SingleRideUsage usage = usageOf(group);

        assertThat(usage.distanceM()).isEqualTo(3_500L);
        assertThat(usage.ridesCount()).isEqualTo(2);
        assertThat(usage.routeCode()).isEqualTo(group.routeCode());
        assertThat(usage.routeName()).isEqualTo(group.routeName());
    }

    @Test
    @DisplayName("UNI-84 T11 a cash ride and a ride whose fare is still pending are not counted, and the fare sum covers the same rides")
    void t11_cashAndPendingRidesAreLeftOut() {
        Group group = newGroup();
        insertRide(group, "COMPLETED", "CHARGED", "ELECTRONIC", 1_000, false);
        insertRide(group, "COMPLETED", "CHARGED", "CASH", 9_000, false);
        insertRide(group, "COMPLETED", "PENDING", "ELECTRONIC", 7_000, false);

        SingleRideUsage usage = usageOf(group);
        List<SingleRideFare> fares = rideQuery.singleRideFares(DAY, DAY).stream()
                .filter(fare -> fare.organizationId() == group.organizationId() && fare.routeId() == group.routeId())
                .toList();

        assertThat(usage.distanceM()).isEqualTo(1_000L);
        assertThat(usage.ridesCount()).isEqualTo(1);
        assertThat(fares).hasSize(1);
        assertThat(fares.get(0).rideIds()).hasSize(usage.ridesCount());
    }

    @Test
    @DisplayName("UNI-84 T19 a ride that recorded 0 metres gives 0, not null (boarded and alighted at the same stop)")
    void t19_zeroMetresIsZero() {
        Group group = newGroup();
        insertRide(group, "COMPLETED", "CHARGED", "ELECTRONIC", 0, false);

        SingleRideUsage usage = usageOf(group);

        assertThat(usage.distanceM()).isEqualTo(0L);
        assertThat(usage.ridesCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-84 T26 four riders, one of them twice: the first three names by first ride, one entry per person, count 4")
    void t26_riderNamesAreTheFirstThreeDistinctPeople() {
        Group group = newGroup();
        UUID first = newWallet("ACTIVE").passengerId();
        UUID second = newWallet("ACTIVE").passengerId();
        UUID third = newWallet("ACTIVE").passengerId();
        UUID fourth = newWallet("ACTIVE").passengerId();
        insertCompletedRideBy(group, first);
        insertCompletedRideBy(group, second);
        insertCompletedRideBy(group, first);
        insertCompletedRideBy(group, third);
        insertCompletedRideBy(group, fourth);

        SingleRideUsage usage = usageOf(group);

        assertThat(usage.ridesCount()).isEqualTo(5);
        assertThat(usage.passengerNames()).containsExactly(fullNameOf(first), fullNameOf(second), fullNameOf(third));
        assertThat(usage.passengerCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("UNI-84 T27 a named rider and a ride with no passenger: one name, and the guest counts as one more rider")
    void t27_guestCountsAsOneRider() {
        Group group = newGroup();
        UUID named = newWallet("ACTIVE").passengerId();
        insertCompletedRideBy(group, named);
        insertCompletedRideBy(group, null);
        insertCompletedRideBy(group, null);

        SingleRideUsage usage = usageOf(group);

        assertThat(usage.passengerNames()).containsExactly(fullNameOf(named));
        assertThat(usage.passengerCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("UNI-84 T28 rides with no passenger only: no names and a rider count of 1")
    void t28_guestsOnly() {
        Group group = newGroup();
        insertCompletedRideBy(group, null);

        SingleRideUsage usage = usageOf(group);

        assertThat(usage.passengerNames()).isEmpty();
        assertThat(usage.passengerCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-84 T33 a rider whose only ride is a cash ride is not listed")
    void t33_ridersOfExcludedRidesAreNotListed() {
        Group group = newGroup();
        UUID counted = newWallet("ACTIVE").passengerId();
        UUID cashOnly = newWallet("ACTIVE").passengerId();
        insertCompletedRideBy(group, counted);
        insertRideBy(group, cashOnly, "COMPLETED", "CHARGED", "CASH", 1_000, false);

        SingleRideUsage usage = usageOf(group);

        assertThat(usage.passengerNames()).containsExactly(fullNameOf(counted));
        assertThat(usage.passengerCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-84 T18 when no ride of the group recorded a distance the metres are null")
    void t18_noRecordedDistanceIsNull() {
        Group group = newGroup();
        insertRide(group, "COMPLETED", "CHARGED", "ELECTRONIC", null, false);

        SingleRideUsage usage = usageOf(group);

        assertThat(usage.distanceM()).isNull();
        assertThat(usage.ridesCount()).isEqualTo(1);
    }
}
