package vn.unipass.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.unipass.domain.ride.StaffAnalyticsFilter;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.Totals;
import vn.unipass.repository.StaffAnalyticsJdbcRepository;
import vn.unipass.wallet.WalletScenarioSupport;

/**
 * UNI-89 TEST.md T90 to T99: the staff analytics aggregates on a real PostgreSQL. Everything is inserted directly on 15 January
 * 2025 (a Wednesday), on routes made for the test, and read back through those routes, so other tests do not change the numbers.
 * Figures are the locked ones of CLAUDE.md: bus 5,700, metro 8,595 and 18,625, and the hold of 9,750 (UNI-27 T1). The expected
 * fare total is the addition the definition asks for: 5,700 + 8,595 + 18,625 + 9,750 = 42,670.
 */
class StaffAnalyticsRepositoryScenarioTest extends WalletScenarioSupport {

    private static final ZoneOffset VN = ZoneOffset.ofHours(7);
    private static final LocalDate DAY = LocalDate.of(2025, 1, 15);
    private static final AtomicLong SEQ = new AtomicLong(1);

    @Autowired
    StaffAnalyticsJdbcRepository repository;

    private record Fixture(UUID medium, UUID otherMedium, int busRoute, int metroRoute, int busVariant, int metroVariant, int stopA, int stopB, String stopAName, String stopBName) {}

    private Fixture fixture() {
        JdbcTemplate db = admin();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UUID medium = mediumOfNewWallet(db);
        UUID otherMedium = mediumOfNewWallet(db);
        int bus = route(db, "AB-" + suffix, 1, "BUS_CITY");
        int metro = route(db, "AM-" + suffix, 2, "METRO_LINE");
        String nameA = "Ga A " + suffix;
        String nameB = "Ga B " + suffix;
        int a = stop(db, "SA-" + suffix, nameA);
        int b = stop(db, "SB-" + suffix, nameB);
        return new Fixture(medium, otherMedium, bus, metro, variant(db, bus), variant(db, metro), a, b, nameA, nameB);
    }

    // A card of its own wallet: a card may have only one open ride at a time.
    private UUID mediumOfNewWallet(JdbcTemplate db) {
        Wallet wallet = newWallet("ACTIVE");
        UUID medium = UUID.randomUUID();
        db.update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'APP_QR', decode(?, 'hex'), 'ACTIVE', now(), ?, ?)", medium, wallet.transitAccountId(),
                UUID.randomUUID().toString().replace("-", ""), SYSTEM_ID, SYSTEM_ID);
        return medium;
    }

    private int route(JdbcTemplate db, String code, int modeId, String kind) {
        return db.queryForObject("insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                + "values (?, 'Test route', ?, ?, false, current_date, 'ACTIVE', ?, ?) returning RouteId", Integer.class, code, modeId, kind, SYSTEM_ID, SYSTEM_ID);
    }

    private int stop(JdbcTemplate db, String code, String name) {
        return db.queryForObject("insert into tblStop (StopCode, StopName, StopKind, Latitude, Longitude, ZoneCode, Status, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'BUS_STOP', 21.0, 105.8, 'OUTSIDE', 'ACTIVE', ?, ?) returning StopId", Integer.class, code, name, SYSTEM_ID, SYSTEM_ID);
    }

    private int variant(JdbcTemplate db, int routeId) {
        return db.queryForObject("insert into tblRouteVariant (RouteId, DirectionCode, Version, TotalDistanceM, ValidFrom, CreatedBy, UpdatedBy) "
                + "values (?, 'OUT', 1, 10000, '2020-01-01', ?, ?) returning RouteVariantId", Integer.class, routeId, SYSTEM_ID, SYSTEM_ID);
    }

    private void tap(Fixture f, int variantId, int stopId, String type, String result, int hour, int minute) {
        OffsetDateTime at = DAY.atTime(hour, minute).atOffset(VN);
        admin().update("insert into tblTapEvent (BusinessDate, DeviceId, DeviceSeq, TappedAt, ReceivedAt, IsOffline, TapType, FareMediumId, StopId, "
                + "RouteVariantId, ResultCode) values (?, 1, ?, ?, ?, false, ?, ?, ?, ?, ?)", DAY, SEQ.incrementAndGet(), at, at, type, f.medium(), stopId, variantId, result);
    }

    private void ride(Fixture f, UUID medium, int routeId, int modeId, Integer origin, Integer destination, int hour, String status, Long fare) {
        OffsetDateTime boarded = DAY.atTime(hour, 0).atOffset(VN);
        boolean inferred = "EXIT_INFERRED".equals(status);
        admin().update("insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, CoverageType, RouteId, OrganizationId, ModeId, OriginStopId, "
                + "DestinationStopId, BoardedAt, AlightedAt, DistanceM, DistanceSource, ExitInferred, FareAmountVnd, PaymentClass, Status, FareStatus, MatchingVersion) "
                + "values (?, ?, (select TransitAccountId from tblFareMedium where FareMediumId = ?), 'STORED_VALUE', ?, "
                + "(select OrganizationId from tblOrganization limit 1), ?, ?, ?, ?, ?, 6000, ?, ?, ?, 'ELECTRONIC', ?, 'CHARGED', 1)",
                DAY, medium, medium, routeId, modeId, origin, destination, boarded, "OPEN".equals(status) ? null : boarded.plusMinutes(20),
                inferred ? "TERMINAL_DEFAULT" : "TAP_PAIR", inferred, fare, status);
    }

    // The day of the tests: taps and rides of one bus route and one metro route.
    private Fixture seedDay() {
        Fixture f = fixture();
        tap(f, f.busVariant(), f.stopA(), "IN", "ALLOW", 8, 10);
        tap(f, f.busVariant(), f.stopA(), "IN", "ALLOW", 8, 20);
        tap(f, f.busVariant(), f.stopA(), "IN", "ALLOW", 17, 30);
        tap(f, f.busVariant(), f.stopB(), "OUT", "ALLOW", 9, 0);
        tap(f, f.busVariant(), f.stopB(), "OUT", "ALLOW", 18, 0);
        tap(f, f.busVariant(), f.stopA(), "IN", "DENIED_BALANCE", 10, 0);
        tap(f, f.metroVariant(), f.stopB(), "IN", "ALLOW", 8, 40);
        tap(f, f.metroVariant(), f.stopB(), "OUT", "ALLOW", 9, 30);
        ride(f, f.medium(), f.busRoute(), 1, f.stopB(), f.stopA(), 8, "COMPLETED", 5_700L);
        ride(f, f.medium(), f.metroRoute(), 2, f.stopA(), f.stopB(), 8, "COMPLETED", 8_595L);
        ride(f, f.medium(), f.metroRoute(), 2, f.stopA(), f.stopB(), 9, "COMPLETED", 18_625L);
        ride(f, f.medium(), f.busRoute(), 1, f.stopA(), null, 10, "EXIT_INFERRED", 9_750L);
        ride(f, f.medium(), f.busRoute(), 1, f.stopA(), null, 8, "OPEN", null);
        ride(f, f.otherMedium(), f.busRoute(), 1, f.stopA(), null, 13, "OPEN", null);
        return f;
    }

    private StaffAnalyticsFilter filter(Fixture f, Short modeId) {
        return new StaffAnalyticsFilter(DAY, DAY, modeId, List.of(f.busRoute(), f.metroRoute()), List.of(), List.of());
    }

    // 12:00 Vietnam time: an open ride boarded before it is overdue.
    private static final OffsetDateTime CUTOFF = DAY.atTime(12, 0).atOffset(VN);

    @Test
    @DisplayName("UNI-89 T90 taps in 4, taps out 3, refused 1; completed 3, in progress 1, overdue 1, inferred 1; fare 42,670 (SPECS 4.11)")
    void t90_totals() {
        Totals totals = repository.totals(filter(seedDay(), null), CUTOFF);

        assertThat(totals.tapIn()).isEqualTo(4);
        assertThat(totals.tapOut()).isEqualTo(3);
        assertThat(totals.tapDenied()).isEqualTo(1);
        assertThat(totals.ridesCompleted()).isEqualTo(3);
        assertThat(totals.ridesInProgress()).isEqualTo(1);
        assertThat(totals.ridesOverdue()).isEqualTo(1);
        assertThat(totals.ridesInferred()).isEqualTo(1);
        assertThat(totals.eligibleRides()).isEqualTo(5);
        assertThat(totals.totalFareVnd()).isEqualTo(42_670L);
    }

    @Test
    @DisplayName("UNI-89 T91 the metro filter keeps 1 tap in, 1 tap out, 2 completed rides and the fare 8,595 + 18,625 = 27,220")
    void t91_modeFilter() {
        Totals totals = repository.totals(filter(seedDay(), (short) 2), CUTOFF);

        assertThat(totals.tapIn()).isEqualTo(1);
        assertThat(totals.tapOut()).isEqualTo(1);
        assertThat(totals.tapDenied()).isZero();
        assertThat(totals.ridesCompleted()).isEqualTo(2);
        assertThat(totals.totalFareVnd()).isEqualTo(27_220L);
    }

    @Test
    @DisplayName("UNI-89 T92 a one-day trend is per hour: 08h in 3, 09h out 2, 17h in 1, 18h out 1")
    void t92_hourlyTrend() {
        var trend = repository.trend(filter(seedDay(), null), true);

        assertThat(trend).extracting("bucket", "tapIn", "tapOut").containsExactly(
                org.assertj.core.groups.Tuple.tuple("2025-01-15T08", 3L, 0L), org.assertj.core.groups.Tuple.tuple("2025-01-15T09", 0L, 2L),
                org.assertj.core.groups.Tuple.tuple("2025-01-15T17", 1L, 0L), org.assertj.core.groups.Tuple.tuple("2025-01-15T18", 0L, 1L));
    }

    @Test
    @DisplayName("UNI-89 T93 the heat map puts 15 January 2025 on Wednesday (3) with the same hourly counts")
    void t93_heatmap() {
        var cells = repository.heatmap(filter(seedDay(), null));

        assertThat(cells).extracting("weekday", "hour", "taps").containsExactly(
                org.assertj.core.groups.Tuple.tuple(3, 8, 3L), org.assertj.core.groups.Tuple.tuple(3, 9, 2L),
                org.assertj.core.groups.Tuple.tuple(3, 17, 1L), org.assertj.core.groups.Tuple.tuple(3, 18, 1L));
    }

    @Test
    @DisplayName("UNI-89 T94 the busiest stop for tap in is stop A with 3, then stop B with 1; for tap out stop B with 3")
    void t94_topStops() {
        Fixture f = seedDay();

        var in = repository.topStops(filter(f, null), "IN", 10);
        var out = repository.topStops(filter(f, null), "OUT", 10);

        assertThat(in).extracting("stopName", "taps").containsExactly(
                org.assertj.core.groups.Tuple.tuple(f.stopAName(), 3L), org.assertj.core.groups.Tuple.tuple(f.stopBName(), 1L));
        assertThat(out).extracting("stopName", "taps").containsExactly(org.assertj.core.groups.Tuple.tuple(f.stopBName(), 3L));
    }

    @Test
    @DisplayName("UNI-89 T95 finished rides and fares: bus 2 rides and 15,450 (5,700 + 9,750), metro 2 rides and 27,220; open rides are not counted")
    void t95_modeShare() {
        var shares = repository.byMode(filter(seedDay(), null));

        assertThat(shares).extracting("modeCode", "rides", "fareVnd").containsExactly(
                org.assertj.core.groups.Tuple.tuple("BUS", 2L, 15_450L), org.assertj.core.groups.Tuple.tuple("METRO", 2L, 27_220L));
    }

    @Test
    @DisplayName("UNI-89 T95b finished rides without entitlement roll up as REGULAR")
    void t95b_passengerGroup() {
        var groups = repository.byPassengerGroup(filter(seedDay(), null));

        assertThat(groups).extracting("groupCode", "rides").containsExactly(org.assertj.core.groups.Tuple.tuple("REGULAR", 4L));
    }

    @Test
    @DisplayName("UNI-89 T96 the pairs of completed rides: A to B twice (metro), B to A once (bus)")
    void t96_topPairs() {
        Fixture f = seedDay();

        var pairs = repository.topPairs(filter(f, null), 10);

        assertThat(pairs).extracting("originName", "destinationName", "rides").containsExactly(
                org.assertj.core.groups.Tuple.tuple(f.stopAName(), f.stopBName(), 2L), org.assertj.core.groups.Tuple.tuple(f.stopBName(), f.stopAName(), 1L));
    }

    @Test
    @DisplayName("UNI-89 T97 the journey status filter counts: completed 3, in progress 1, overdue 1, inferred 1")
    void t97_statusFilter() {
        StaffAnalyticsFilter filter = filter(seedDay(), null);

        assertThat(repository.countRides(filter, "COMPLETED", CUTOFF, null, List.of(), List.of())).isEqualTo(3);
        assertThat(repository.countRides(filter, "IN_PROGRESS", CUTOFF, null, List.of(), List.of())).isEqualTo(1);
        assertThat(repository.countRides(filter, "OVERDUE", CUTOFF, null, List.of(), List.of())).isEqualTo(1);
        assertThat(repository.countRides(filter, "INFERRED", CUTOFF, null, List.of(), List.of())).isEqualTo(1);
        assertThat(repository.countRides(filter, null, CUTOFF, null, List.of(), List.of())).isEqualTo(6);
    }

    @Test
    @DisplayName("UNI-89 T98b journey list filters by CoverageType on tblRide")
    void t98b_coverageTypeFilter() {
        StaffAnalyticsFilter filter = filter(seedDay(), null);

        assertThat(repository.countRides(filter, null, CUTOFF, null, List.of(), List.of("STORED_VALUE"))).isEqualTo(6);
        assertThat(repository.countRides(filter, null, CUTOFF, null, List.of(), List.of("TIME_PASS"))).isZero();
    }

    @Test
    @DisplayName("UNI-89 T98 the stop filter keeps the rides that board or alight at stop B: 3")
    void t98_stopFilter() {
        Fixture f = seedDay();

        long count = repository.countRides(new StaffAnalyticsFilter(DAY, DAY, null, List.of(f.busRoute(), f.metroRoute()), List.of(f.stopB()), List.of()), null,
                CUTOFF, null, List.of(), List.of());

        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("UNI-89 T99 the refused tap is listed with its reason code and the list of taps keeps newest first")
    void t99_tapList() {
        Fixture f = seedDay();

        var denied = repository.taps(filter(f, null), List.of(), List.of("DENIED"), 10, 0);
        var all = repository.taps(filter(f, null), List.of(), List.of(), 20, 0);

        assertThat(denied).extracting("resultCode", "tapType").containsExactly(org.assertj.core.groups.Tuple.tuple("DENIED_BALANCE", "IN"));
        assertThat(all).hasSize(8);
        assertThat(all.get(0).tappedAt()).isAfterOrEqualTo(all.get(7).tappedAt());
    }
    // Two refused taps on the bus route on that day, stored in tblTapAttempt.
    private void attempt(Fixture f, String code, String reason, int hour) {
        OffsetDateTime at = DAY.atTime(hour, 5).atOffset(VN);
        admin().update("insert into tblTapAttempt (BusinessDate, AttemptedAt, DeviceId, DeviceSeq, TapType, RouteId, StopId, ResultCode, DenyReason) "
                + "values (?, ?, 1, ?, 'IN', ?, ?, ?, ?)", DAY, at, SEQ.incrementAndGet(), f.busRoute(), f.stopA(), code, reason);
    }

    @Test
    @DisplayName("UNI-89 T113 refused taps in tblTapAttempt count as refused: 1 stored with the events + 2 attempts = 3 (R5 b)")
    void t113_attemptsCountAsRefused() {
        Fixture f = seedDay();
        attempt(f, "INSUFFICIENT_BALANCE", "Số dư ví không đủ", 8);
        attempt(f, "QR_CODE_EXPIRED", "Mã QR đã hết hạn", 9);

        assertThat(repository.totals(filter(f, null), CUTOFF).tapDenied()).isEqualTo(3);
        assertThat(repository.totals(filter(f, (short) 2), CUTOFF).tapDenied()).isZero();
    }

    @Test
    @DisplayName("UNI-89 T114 the list of refused taps holds the 2 attempts and the stored refusal, newest first, each with its source")
    void t114_refusedListHasBothSources() {
        Fixture f = seedDay();
        attempt(f, "INSUFFICIENT_BALANCE", "Số dư ví không đủ", 8);
        attempt(f, "QR_CODE_EXPIRED", "Mã QR đã hết hạn", 11);

        var denied = repository.taps(filter(f, null), List.of(), List.of("DENIED"), 10, 0);

        assertThat(denied).extracting("source", "resultCode").containsExactly(
                org.assertj.core.groups.Tuple.tuple("ATTEMPT", "QR_CODE_EXPIRED"), org.assertj.core.groups.Tuple.tuple("EVENT", "DENIED_BALANCE"),
                org.assertj.core.groups.Tuple.tuple("ATTEMPT", "INSUFFICIENT_BALANCE"));
        assertThat(repository.countTaps(filter(f, null), List.of(), List.of("DENIED"))).isEqualTo(3);
        assertThat(repository.countTaps(filter(f, null), List.of(), List.of("ALLOW"))).isEqualTo(7);
        assertThat(repository.countTaps(filter(f, null), List.of(), List.of())).isEqualTo(10);
    }
}
