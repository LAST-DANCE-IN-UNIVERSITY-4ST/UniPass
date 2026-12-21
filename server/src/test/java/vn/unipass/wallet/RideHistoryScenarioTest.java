package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UNI-75 TEST.md T16, T17: GET /rides/mine on a real PostgreSQL. Each ride is inserted directly together with its own
 * fresh route, organization, stops and fare medium (same shortcut {@code insertPayment} already takes in this file),
 * since {@code WalletScenarioSupport}'s database runs with every demo seed off and tblRide's foreign keys need real rows.
 */
class RideHistoryScenarioTest extends WalletScenarioSupport {

    private ResultActions rides(Cookie session) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/rides/mine").cookie(session));
    }

    private int insertStop(JdbcTemplate db, String code, String name) {
        return db.queryForObject(
                "insert into tblStop (StopCode, StopName, StopKind, Latitude, Longitude, ZoneCode, Status, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 'BUS_STOP', 21.0, 105.8, 'RING1', 'ACTIVE', ?, ?) returning StopId",
                Integer.class, code, name, SYSTEM_ID, SYSTEM_ID);
    }

    // An account has at most one ACTIVE APP_QR/NFC_CARD medium, so this is created once per wallet and reused by
    // every insertRide() call for that wallet, exactly as a real fare medium backs many rides.
    private UUID insertFareMedium(UUID transitAccountId) {
        UUID fareMediumId = UUID.randomUUID();
        admin().update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, "
                        + "CreatedBy, UpdatedBy) values (?, ?, 'APP_QR', decode(?, 'hex'), 'ACTIVE', now(), ?, ?)",
                fareMediumId, transitAccountId, UUID.randomUUID().toString().replace("-", ""), SYSTEM_ID, SYSTEM_ID);
        return fareMediumId;
    }

    // One COMPLETED bus ride, BoardedAt as given. Returns the new RideId.
    private long insertRide(UUID transitAccountId, UUID fareMediumId, OffsetDateTime boardedAt, long fareAmountVnd) {
        JdbcTemplate db = admin();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        int organizationId = db.queryForObject(
                "insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, "
                        + "CreatedBy, UpdatedBy) values (?, 'Test operator', 'BUS_OPERATOR', true, true, ?, ?) returning OrganizationId",
                Integer.class, "ORG-" + suffix, SYSTEM_ID, SYSTEM_ID);
        int routeId = db.queryForObject(
                "insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                        + "values (?, 'Test route', 1, 'BUS_CITY', false, current_date, 'ACTIVE', ?, ?) returning RouteId",
                Integer.class, "RT-" + suffix, SYSTEM_ID, SYSTEM_ID);
        int originStopId = insertStop(db, "OS-" + suffix, "Origin stop");
        int destinationStopId = insertStop(db, "DS-" + suffix, "Destination stop");
        return db.queryForObject(
                "insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, CoverageType, RouteId, OrganizationId, "
                        + "ModeId, OriginStopId, DestinationStopId, BoardedAt, AlightedAt, DistanceM, ExitInferred, "
                        + "FareAmountVnd, PaymentClass, Status, FareStatus, MatchingVersion) "
                        + "values (?, ?, ?, 'STORED_VALUE', ?, ?, 1, ?, ?, ?, ?, 6000, false, ?, 'ELECTRONIC', 'COMPLETED', 'CHARGED', 1) "
                        + "returning RideId",
                Long.class, boardedAt.toLocalDate(), fareMediumId, transitAccountId, routeId, organizationId, originStopId,
                destinationStopId, boardedAt, boardedAt.plusMinutes(20), fareAmountVnd);
    }

    @Test
    @DisplayName("UNI-75 T16 two completed rides come back newest boarding first, with route/stop/fare detail (Q7)")
    void t16_listsOwnRidesNewestFirst() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID fareMediumId = insertFareMedium(a.transitAccountId());
        OffsetDateTime earlier = OffsetDateTime.now().minusDays(1);
        OffsetDateTime later = OffsetDateTime.now();
        insertRide(a.transitAccountId(), fareMediumId, earlier, 4500L);
        long latestRideId = insertRide(a.transitAccountId(), fareMediumId, later, 5700L);

        rides(session).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.items[0].rideId").value(latestRideId))
                .andExpect(jsonPath("$.data.items[0].fareAmountVnd").value(5700))
                .andExpect(jsonPath("$.data.items[0].mode").value("BUS"))
                .andExpect(jsonPath("$.data.items[0].routeCode").value(Matchers.startsWith("RT-")))
                .andExpect(jsonPath("$.data.items[0].originStopName").value("Origin stop"))
                .andExpect(jsonPath("$.data.items[0].destinationStopName").value("Destination stop"))
                .andExpect(jsonPath("$.data.items[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.items[1].fareAmountVnd").value(4500));
    }

    @Test
    @DisplayName("Opening ride history before the first transit account exists returns an empty page without creating an account")
    void historyBeforeFirstTransitAccount() throws Exception {
        Wallet rider = newWallet("ACTIVE");
        JdbcTemplate db = admin();
        db.update("delete from tblWalletPin where TransitAccountId = ?", rider.transitAccountId());
        db.update("delete from tblTransitAccount where TransitAccountId = ?", rider.transitAccountId());
        Cookie session = loginAs(rider);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/rides/mine")
                        .param("page", "0").param("size", "10").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.totalPages").value(0))
                .andExpect(jsonPath("$.data.items").isEmpty());

        assertThat(db.queryForObject("select count(*) from tblTransitAccount where PassengerId = ?",
                Long.class, rider.passengerId())).isZero();
    }

    @Test
    @DisplayName("UNI-75 T17 an account with no ride yet gets back an empty list, not an error (Q7)")
    void t17_noRidesYetReturnsEmptyList() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        rides(session).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }
    @Test
    @DisplayName("UNI-89 T12 a ride shows the amount held when boarding (9,750) and null when nothing was held (Q10 a)")
    void t12_showsHeldAmount() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID fareMediumId = insertFareMedium(a.transitAccountId());
        long held = insertRide(a.transitAccountId(), fareMediumId, OffsetDateTime.now(), 5700L);
        insertRide(a.transitAccountId(), fareMediumId, OffsetDateTime.now().minusDays(1), 4500L);
        admin().update("update tblRide set HeldAmountVnd = 9750 where RideId = ?", held);

        rides(session).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].heldAmountVnd").value(9750))
                .andExpect(jsonPath("$.data.items[1].heldAmountVnd").doesNotExist());
    }

    @Test
    @DisplayName("UNI-89 the routeId filter keeps only the rides of that route")
    void routeIdFilter() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID fareMediumId = insertFareMedium(a.transitAccountId());
        long first = insertRide(a.transitAccountId(), fareMediumId, OffsetDateTime.now(), 5700L);
        insertRide(a.transitAccountId(), fareMediumId, OffsetDateTime.now().minusDays(1), 4500L);
        int routeId = admin().queryForObject("select RouteId from tblRide where RideId = ?", Integer.class, first);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/rides/mine?routeId=" + routeId).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].rideId").value(first));
    }
}
