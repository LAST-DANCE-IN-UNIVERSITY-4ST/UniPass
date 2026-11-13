package vn.unipass.wallet;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UNI-89 TEST.md T20 to T32: GET /wallets/{id}/spending-summary on a real PostgreSQL. Rides and ledger lines are inserted
 * directly, as RideHistoryScenarioTest does. Figures are the locked ones of CLAUDE.md: metro 8,595 (station 1 to 2, 700 m),
 * metro 18,625 (station 1 to 12, 12,500 m), bus 6 km = 3,000 + 450 x 6 = 5,700, a hold of 9,750 (UNI-27 T1), a ticket of 300,000.
 * Expected sums are the additions the definition of spending asks for (PLAN section 2): 8,595 + 18,625 = 27,220 and
 * 27,220 + 5,700 + 300,000 = 332,920.
 */
class SpendingSummaryScenarioTest extends WalletScenarioSupport {

    private static final ZoneOffset VN = ZoneOffset.ofHours(7);

    /** Route, stops and medium shared by the rides of one wallet. */
    private record Setup(UUID fareMediumId, int organizationId, int busRouteId, int metroRouteId, int originStopId, int destinationStopId) {}

    private Setup setup(Wallet wallet) {
        JdbcTemplate db = admin();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UUID medium = UUID.randomUUID();
        db.update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 'APP_QR', decode(?, 'hex'), 'ACTIVE', now(), ?, ?)",
                medium, wallet.transitAccountId(), UUID.randomUUID().toString().replace("-", ""), SYSTEM_ID, SYSTEM_ID);
        int org = db.queryForObject("insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, "
                + "CreatedBy, UpdatedBy) values (?, 'Test operator', 'BUS_OPERATOR', true, true, ?, ?) returning OrganizationId",
                Integer.class, "ORG-" + suffix, SYSTEM_ID, SYSTEM_ID);
        int bus = route(db, "RB-" + suffix, 1, "BUS_CITY");
        int metro = route(db, "RM-" + suffix, 2, "METRO_LINE");
        int origin = stop(db, "OS-" + suffix, "Origin stop");
        int destination = stop(db, "DS-" + suffix, "Destination stop");
        return new Setup(medium, org, bus, metro, origin, destination);
    }

    private int route(JdbcTemplate db, String code, int modeId, String kind) {
        return db.queryForObject("insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                + "values (?, 'Test route', ?, ?, false, current_date, 'ACTIVE', ?, ?) returning RouteId",
                Integer.class, code, modeId, kind, SYSTEM_ID, SYSTEM_ID);
    }

    private int stop(JdbcTemplate db, String code, String name) {
        return db.queryForObject("insert into tblStop (StopCode, StopName, StopKind, Latitude, Longitude, ZoneCode, Status, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'BUS_STOP', 21.0, 105.8, 'OUTSIDE', 'ACTIVE', ?, ?) returning StopId",
                Integer.class, code, name, SYSTEM_ID, SYSTEM_ID);
    }

    // One ride on the given day with the given route, coverage, status and fare (null fare = not charged).
    private void ride(Wallet wallet, Setup s, int routeId, int modeId, LocalDate day, String coverage, String status, Long fare, int distanceM) {
        OffsetDateTime boarded = day.atTime(8, 0).atOffset(VN);
        boolean inferred = "EXIT_INFERRED".equals(status);
        admin().update("insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, CoverageType, RouteId, OrganizationId, ModeId, "
                        + "OriginStopId, DestinationStopId, BoardedAt, AlightedAt, DistanceM, DistanceSource, ExitInferred, FareAmountVnd, PaymentClass, "
                        + "Status, FareStatus, MatchingVersion) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ELECTRONIC', ?, 'CHARGED', 1)",
                day, s.fareMediumId(), wallet.transitAccountId(), coverage, routeId, s.organizationId(), modeId, s.originStopId(),
                s.destinationStopId(), boarded, "OPEN".equals(status) ? null : boarded.plusMinutes(20), distanceM,
                inferred ? "TERMINAL_DEFAULT" : "TAP_PAIR", inferred, fare, status);
    }

    // A ledger line with a fake ride source: RideId has no foreign key (fact to fact), and the ledger needs exactly one source.
    private void ledgerLine(Wallet wallet, String entryType, String direction, long amountVnd, OffsetDateTime postedAt) {
        admin().update("insert into tblLedgerEntry (BusinessDate, PostedAt, TransitAccountId, EntryType, Direction, AmountVnd, BalanceAfterVnd, "
                        + "RideId, RideBusinessDate) values (?, ?, ?, ?, ?, ?, 0, ?, ?)",
                postedAt.withOffsetSameInstant(VN).toLocalDate(), postedAt, wallet.transitAccountId(), entryType, direction, amountVnd,
                Math.abs(UUID.randomUUID().getMostSignificantBits() % 1_000_000_000L), postedAt.withOffsetSameInstant(VN).toLocalDate());
    }

    // November 2026: metro 8,595, metro 18,625, bus 5,700, a ticket of 300,000; and one bus ride of 5,700 in the period before.
    private Setup seedNovember(Wallet wallet) {
        Setup s = setup(wallet);
        ride(wallet, s, s.metroRouteId(), 2, LocalDate.of(2026, 11, 5), "STORED_VALUE", "COMPLETED", 8_595L, 700);
        ride(wallet, s, s.metroRouteId(), 2, LocalDate.of(2026, 11, 6), "STORED_VALUE", "COMPLETED", 18_625L, 12_500);
        ride(wallet, s, s.busRouteId(), 1, LocalDate.of(2026, 11, 7), "STORED_VALUE", "COMPLETED", 5_700L, 6_000);
        ledgerLine(wallet, "TICKET_PURCHASE", "DR", 300_000L, LocalDate.of(2026, 11, 3).atTime(10, 0).atOffset(VN));
        ride(wallet, s, s.busRouteId(), 1, LocalDate.of(2026, 10, 15), "STORED_VALUE", "COMPLETED", 5_700L, 6_000);
        return s;
    }

    private ResultActions summary(Cookie session, UUID account, String query) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/wallets/" + account + "/spending-summary?" + query).cookie(session));
    }

    private static final String NOVEMBER = "from=2026-11-01&to=2026-11-30";

    @Test
    @DisplayName("UNI-89 T20 November: bus 5,700, metro 27,220, ticket 300,000, total 332,920, 3 rides, 19,200 m (Q12 b)")
    void t20_totals() throws Exception {
        Wallet w = newWallet("ACTIVE");
        seedNovember(w);
        summary(loginAs(w), w.transitAccountId(), NOVEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totals.busVnd").value(5_700))
                .andExpect(jsonPath("$.data.totals.metroVnd").value(27_220))
                .andExpect(jsonPath("$.data.totals.ticketVnd").value(300_000))
                .andExpect(jsonPath("$.data.totals.totalVnd").value(332_920))
                .andExpect(jsonPath("$.data.totals.rideCount").value(3))
                .andExpect(jsonPath("$.data.totals.distanceM").value(19_200))
                .andExpect(jsonPath("$.data.granularity").value("DAY"))
                .andExpect(jsonPath("$.data.ticketExcludedByFilter").value(false));
    }

    @Test
    @DisplayName("UNI-89 T21 an open ride, a pass ride and a free ride do not count (Q12 b)")
    void t21_onlyFinishedWalletRides() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Setup s = seedNovember(w);
        ride(w, s, s.busRouteId(), 1, LocalDate.of(2026, 11, 8), "STORED_VALUE", "OPEN", 9_750L, 0);
        ride(w, s, s.busRouteId(), 1, LocalDate.of(2026, 11, 8), "TIME_PASS", "COMPLETED", null, 6_000);
        ride(w, s, s.busRouteId(), 1, LocalDate.of(2026, 11, 8), "FREE_ENTITLEMENT", "COMPLETED", 0L, 6_000);
        summary(loginAs(w), w.transitAccountId(), NOVEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totals.totalVnd").value(332_920))
                .andExpect(jsonPath("$.data.totals.rideCount").value(3));
    }

    @Test
    @DisplayName("UNI-89 T22 a ride closed as EXIT_INFERRED counts at its fare, the hold of 9,750 (srs-07)")
    void t22_exitInferredCounts() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Setup s = seedNovember(w);
        ride(w, s, s.busRouteId(), 1, LocalDate.of(2026, 11, 9), "STORED_VALUE", "EXIT_INFERRED", 9_750L, 9_000);
        summary(loginAs(w), w.transitAccountId(), NOVEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totals.busVnd").value(15_450))
                .andExpect(jsonPath("$.data.totals.rideCount").value(4));
    }

    @Test
    @DisplayName("UNI-89 T23 mode=METRO keeps 27,220 and leaves the ticket out (Q14)")
    void t23_modeFilter() throws Exception {
        Wallet w = newWallet("ACTIVE");
        seedNovember(w);
        summary(loginAs(w), w.transitAccountId(), NOVEMBER + "&mode=METRO").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totals.totalVnd").value(27_220))
                .andExpect(jsonPath("$.data.totals.busVnd").value(0))
                .andExpect(jsonPath("$.data.totals.ticketVnd").value(0))
                .andExpect(jsonPath("$.data.totals.rideCount").value(2))
                .andExpect(jsonPath("$.data.ticketExcludedByFilter").value(true));
    }

    @Test
    @DisplayName("UNI-89 T24 routeId of the bus route keeps 5,700 only (Q14)")
    void t24_routeFilter() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Setup s = seedNovember(w);
        summary(loginAs(w), w.transitAccountId(), NOVEMBER + "&routeId=" + s.busRouteId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totals.totalVnd").value(5_700))
                .andExpect(jsonPath("$.data.ticketExcludedByFilter").value(true));
    }

    @Test
    @DisplayName("UNI-89 T25 the period before (2 to 31 October) holds the bus ride of 5,700")
    void t25_previousPeriod() throws Exception {
        Wallet w = newWallet("ACTIVE");
        seedNovember(w);
        summary(loginAs(w), w.transitAccountId(), NOVEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.previousFrom").value("2026-10-02"))
                .andExpect(jsonPath("$.data.previousTo").value("2026-10-31"))
                .andExpect(jsonPath("$.data.previous.busVnd").value(5_700))
                .andExpect(jsonPath("$.data.previous.totalVnd").value(5_700));
    }

    @Test
    @DisplayName("UNI-89 T26 a refund line of 50,000 is shown on its own and is not subtracted (Q15 a)")
    void t26_refundOnItsOwn() throws Exception {
        Wallet w = newWallet("ACTIVE");
        seedNovember(w);
        ledgerLine(w, "REFUND", "CR", 50_000L, LocalDate.of(2026, 11, 10).atTime(9, 0).atOffset(VN));
        summary(loginAs(w), w.transitAccountId(), NOVEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totals.refundVnd").value(50_000))
                .andExpect(jsonPath("$.data.totals.totalVnd").value(332_920));
    }

    @Test
    @DisplayName("UNI-89 T27 a ticket bought at 23:30 Vietnam time stays on that day (Q16)")
    void t27_ticketDayInVietnamTime() throws Exception {
        Wallet w = newWallet("ACTIVE");
        ledgerLine(w, "TICKET_PURCHASE", "DR", 300_000L, LocalDate.of(2026, 11, 9).atTime(23, 30).atOffset(VN));
        summary(loginAs(w), w.transitAccountId(), NOVEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.series.length()").value(1))
                .andExpect(jsonPath("$.data.series[0].bucketStart").value("2026-11-09"))
                .andExpect(jsonPath("$.data.series[0].ticketVnd").value(300_000));
    }

    @Test
    @DisplayName("UNI-89 T28 31 days are bucketed by day, 32 days by month (PLAN section 2)")
    void t28_granularity() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        summary(session, w.transitAccountId(), "from=2026-11-01&to=2026-12-01").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.granularity").value("DAY"));
        summary(session, w.transitAccountId(), "from=2026-11-01&to=2026-12-02").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.granularity").value("MONTH"));
    }

    @Test
    @DisplayName("UNI-89 T29 byRoute lists the metro route (27,220, 2 rides) before the bus route (5,700)")
    void t29_byRoute() throws Exception {
        Wallet w = newWallet("ACTIVE");
        seedNovember(w);
        summary(loginAs(w), w.transitAccountId(), NOVEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.byRoute.length()").value(2))
                .andExpect(jsonPath("$.data.byRoute[0].mode").value("METRO"))
                .andExpect(jsonPath("$.data.byRoute[0].amountVnd").value(27_220))
                .andExpect(jsonPath("$.data.byRoute[0].rideCount").value(2))
                .andExpect(jsonPath("$.data.byRoute[1].mode").value("BUS"))
                .andExpect(jsonPath("$.data.byRoute[1].amountVnd").value(5_700));
    }

    @Test
    @DisplayName("UNI-89 T30 from after to, and a period of 367 days, are INVALID_KEY (400)")
    void t30_invalidPeriod() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        summary(session, w.transitAccountId(), "from=2026-11-30&to=2026-11-01").andExpect(status().isBadRequest());
        summary(session, w.transitAccountId(), "from=2025-01-01&to=2026-01-02").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-89 T31 another passenger's wallet is 403, an unknown wallet is 404")
    void t31_ownershipAndUnknown() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");
        summary(loginAs(b), a.transitAccountId(), NOVEMBER).andExpect(status().isForbidden());
        summary(loginAs(a), UUID.randomUUID(), NOVEMBER).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("UNI-89 T32 a wallet with no transaction answers zeros, not an error")
    void t32_emptyWallet() throws Exception {
        Wallet w = newWallet("ACTIVE");
        summary(loginAs(w), w.transitAccountId(), NOVEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totals.totalVnd").value(0))
                .andExpect(jsonPath("$.data.totals.rideCount").value(0))
                .andExpect(jsonPath("$.data.byRoute.length()").value(0));
    }
}
