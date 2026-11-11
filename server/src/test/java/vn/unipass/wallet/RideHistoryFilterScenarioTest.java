package vn.unipass.wallet;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UNI-80 TEST.md T10 to T16: GET /rides/mine with the date range, mode and text filters, on a real PostgreSQL. Each
 * ride is inserted directly with its own route and stops, the same shortcut RideHistoryScenarioTest takes.
 */
class RideHistoryFilterScenarioTest extends WalletScenarioSupport {

    private static final ZoneOffset VIETNAM = ZoneOffset.ofHours(7);

    private ResultActions rides(Cookie session, String query) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/rides/mine" + (query == null ? "" : "?" + query)).cookie(session));
    }

    // Raw parameter values, so characters such as +, % and a space reach the server exactly as written.
    private ResultActions ridesWithParams(Cookie session, String name, String value, String name2, String value2) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/rides/mine").cookie(session).param(name, value).param(name2, value2));
    }

    private ResultActions ridesWithParam(Cookie session, String name, String value) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1/rides/mine").cookie(session).param(name, value));
    }

    private int insertStop(JdbcTemplate db, String code, String name) {
        return db.queryForObject(
                "insert into tblStop (StopCode, StopName, StopKind, Latitude, Longitude, ZoneCode, Status, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 'BUS_STOP', 21.0, 105.8, 'RING1', 'ACTIVE', ?, ?) returning StopId",
                Integer.class, code, name, SYSTEM_ID, SYSTEM_ID);
    }

    private UUID insertFareMedium(UUID transitAccountId, String mediumType) {
        UUID fareMediumId = UUID.randomUUID();
        admin().update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, "
                        + "CreatedBy, UpdatedBy) values (?, ?, ?, decode(?, 'hex'), 'ACTIVE', now(), ?, ?)",
                fareMediumId, transitAccountId, mediumType, UUID.randomUUID().toString().replace("-", ""), SYSTEM_ID, SYSTEM_ID);
        return fareMediumId;
    }

    /** One COMPLETED ride on its own route. modeId 1 is a bus, 2 is metro. */
    private long insertRide(UUID transitAccountId, UUID fareMediumId, int modeId, String routeCode, String routeName,
            String originName, String destinationName, OffsetDateTime boardedAt) {
        JdbcTemplate db = admin();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        int organizationId = db.queryForObject(
                "insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, "
                        + "CreatedBy, UpdatedBy) values (?, 'Test operator', 'BUS_OPERATOR', true, true, ?, ?) returning OrganizationId",
                Integer.class, "ORG-" + suffix, SYSTEM_ID, SYSTEM_ID);
        int routeId = db.queryForObject(
                "insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                        + "values (?, ?, ?, ?, false, current_date, 'ACTIVE', ?, ?) returning RouteId",
                Integer.class, routeCode, routeName, modeId, modeId == 2 ? "METRO_LINE" : "BUS_CITY", SYSTEM_ID, SYSTEM_ID);
        int originStopId = insertStop(db, "OS-" + suffix, originName);
        int destinationStopId = insertStop(db, "DS-" + suffix, destinationName);
        return db.queryForObject(
                "insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, CoverageType, RouteId, OrganizationId, "
                        + "ModeId, OriginStopId, DestinationStopId, BoardedAt, AlightedAt, DistanceM, ExitInferred, "
                        + "FareAmountVnd, PaymentClass, Status, FareStatus, MatchingVersion) "
                        + "values (?, ?, ?, 'STORED_VALUE', ?, ?, ?, ?, ?, ?, ?, 6000, false, 4500, 'ELECTRONIC', 'COMPLETED', 'CHARGED', 1) "
                        + "returning RideId",
                Long.class, boardedAt.toLocalDate(), fareMediumId, transitAccountId, routeId, organizationId, modeId, originStopId,
                destinationStopId, boardedAt, boardedAt.plusMinutes(20));
    }

    /** A ride that is still open: no tap-out, no alighting stop. */
    private long insertOpenRide(UUID transitAccountId, UUID fareMediumId, String routeCode, String routeName,
            String originName, OffsetDateTime boardedAt) {
        JdbcTemplate db = admin();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        int organizationId = db.queryForObject(
                "insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, "
                        + "CreatedBy, UpdatedBy) values (?, 'Test operator', 'BUS_OPERATOR', true, true, ?, ?) returning OrganizationId",
                Integer.class, "ORG-" + suffix, SYSTEM_ID, SYSTEM_ID);
        int routeId = db.queryForObject(
                "insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 1, 'BUS_CITY', false, current_date, 'ACTIVE', ?, ?) returning RouteId",
                Integer.class, routeCode, routeName, SYSTEM_ID, SYSTEM_ID);
        int originStopId = insertStop(db, "OS-" + suffix, originName);
        return db.queryForObject(
                "insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, CoverageType, RouteId, OrganizationId, "
                        + "ModeId, OriginStopId, BoardedAt, ExitInferred, PaymentClass, Status, FareStatus, MatchingVersion) "
                        + "values (?, ?, ?, 'STORED_VALUE', ?, ?, 1, ?, ?, false, 'ELECTRONIC', 'OPEN', 'PENDING', 1) returning RideId",
                Long.class, boardedAt.toLocalDate(), fareMediumId, transitAccountId, routeId, organizationId, originStopId, boardedAt);
    }

    private static String unique(String prefix) {
        return prefix + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    @Test
    @DisplayName("UNI-80 T10 a range that ends before it starts is a 400")
    void t10_rangeEndingBeforeItStartsIsRefused() throws Exception {
        Wallet a = newWallet("ACTIVE");

        rides(loginAs(a), "from=2026-11-08T00:00:00Z&to=2026-11-07T00:00:00Z").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-80 T11 mode=METRO keeps the 2 metro rides of 5; mode=BUS keeps the 3 bus rides; the total follows the filter")
    void t11_modeFilter() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID medium = insertFareMedium(a.transitAccountId(), "APP_QR");
        OffsetDateTime base = OffsetDateTime.now().minusDays(1);
        insertRide(a.transitAccountId(), medium, 2, unique("M"), "Metro line", "Metro origin", "Metro end", base);
        insertRide(a.transitAccountId(), medium, 2, unique("M"), "Metro line", "Metro origin", "Metro end", base.minusMinutes(5));
        insertRide(a.transitAccountId(), medium, 1, unique("B"), "Bus line", "Bus origin", "Bus end", base.minusHours(1));
        insertRide(a.transitAccountId(), medium, 1, unique("B"), "Bus line", "Bus origin", "Bus end", base.minusHours(2));
        insertRide(a.transitAccountId(), medium, 1, unique("B"), "Bus line", "Bus origin", "Bus end", base.minusHours(3));

        rides(session, "mode=METRO").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].mode").value("METRO"));
        rides(session, "mode=BUS").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3));
        rides(session, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(5));
    }

    @Test
    @DisplayName("UNI-80 T12 a day in Vietnam time keeps the 2 rides inside it, including 23:59, and leaves the 3 outside")
    void t12_dayRangeInVietnamTime() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID medium = insertFareMedium(a.transitAccountId(), "APP_QR");
        OffsetDateTime dayStart = OffsetDateTime.of(2026, 10, 20, 0, 0, 0, 0, VIETNAM);
        insertRide(a.transitAccountId(), medium, 1, unique("B"), "Bus line", "A", "B", dayStart.plusMinutes(1));
        insertRide(a.transitAccountId(), medium, 1, unique("B"), "Bus line", "A", "B", dayStart.plusHours(23).plusMinutes(59));
        insertRide(a.transitAccountId(), medium, 1, unique("B"), "Bus line", "A", "B", dayStart.minusMinutes(1));
        insertRide(a.transitAccountId(), medium, 1, unique("B"), "Bus line", "A", "B", dayStart.plusDays(1).plusMinutes(1));
        insertRide(a.transitAccountId(), medium, 1, unique("B"), "Bus line", "A", "B", dayStart.plusDays(5));

        ridesWithParams(session, "from", "2026-10-20T00:00:00.000+07:00", "to", "2026-10-20T23:59:59.999+07:00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));
    }

    @ParameterizedTest(name = "T13 field {0}: 0 route code, 1 route name, 2 boarding stop, 3 alighting stop")
    @ValueSource(ints = {0, 1, 2, 3})
    @DisplayName("UNI-80 T13 the text matches the route code, route name, boarding stop and alighting stop without letter case")
    void t13_textMatchesFourFields(int field) throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID medium = insertFareMedium(a.transitAccountId(), "APP_QR");
        OffsetDateTime when = OffsetDateTime.now().minusDays(2);
        String[] words = {unique("RC"), unique("Rname"), unique("Orig"), unique("Dest")};
        insertRide(a.transitAccountId(), medium, 1, words[0], words[1] + " line", words[2] + " stop", words[3] + " stop", when);
        insertRide(a.transitAccountId(), medium, 1, unique("OT"), "Other line", "Other origin", "Other end", when.minusHours(1));

        rides(session, "q=" + words[field].toLowerCase()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        rides(session, "q=" + words[field].toUpperCase()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @DisplayName("UNI-80 T14 % and _ match themselves, a 1 character text and a 101 character text are 400, a blank text is no filter")
    void t14_textEdges() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID medium = insertFareMedium(a.transitAccountId(), "APP_QR");
        insertRide(a.transitAccountId(), medium, 1, unique("PC"), "Plain line", "Plain origin", "Plain end", OffsetDateTime.now().minusDays(1));

        ridesWithParam(session, "q", "%%").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        ridesWithParam(session, "q", "__").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        ridesWithParam(session, "q", "a").andExpect(status().isBadRequest());
        ridesWithParam(session, "q", "x".repeat(101)).andExpect(status().isBadRequest());
        ridesWithParam(session, "q", "   ").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @DisplayName("UNI-80 T15 a ride still open, with no alighting stop, is returned and can match by its boarding stop")
    void t15_openRideIsReturned() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID medium = insertFareMedium(a.transitAccountId(), "APP_QR");
        String origin = unique("Boarding");
        insertOpenRide(a.transitAccountId(), medium, unique("OP"), "Open line", origin, OffsetDateTime.now().minusMinutes(30));

        rides(session, "q=" + origin).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].alightedAt").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].destinationStopName").doesNotExist());
    }

    @Test
    @DisplayName("UNI-80 T16 another passenger's ride that matches the text is not shown")
    void t16_otherPassengersRideIsNotShown() throws Exception {
        Wallet mine = newWallet("ACTIVE");
        Wallet other = newWallet("ACTIVE");
        UUID otherMedium = insertFareMedium(other.transitAccountId(), "APP_QR");
        String word = unique("Secret");
        insertRide(other.transitAccountId(), otherMedium, 1, unique("OT"), word + " line", "A", "B", OffsetDateTime.now().minusDays(1));

        rides(loginAs(mine), "q=" + word).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }
}
