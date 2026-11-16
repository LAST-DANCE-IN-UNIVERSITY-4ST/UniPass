package vn.unipass.ride;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.TestPropertySource;
import vn.unipass.database.WalletDemoSeeder;
import vn.unipass.dto.request.tap.TapRequest;
import vn.unipass.dto.response.tap.TapResponse;
import vn.unipass.entity.AfcDevice;
import vn.unipass.enums.MediumType;
import vn.unipass.network.NetworkScenarioSupport;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.FareMediumRepository;
import vn.unipass.service.FareMediumService;
import vn.unipass.service.TapService;

/**
 * UNI-90 rule A (answer of 16/11/2026) on the seeded BRT_01 line: a rider who boarded on the wallet and then buys a pass taps in
 * again inside the same trip window. The old ride closes like a forgotten one (the hold stays) and a new ride opens on the pass.
 * Without a pass the second tap-in is still the same ride (Q3, Q4).
 */
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.wallet-demo.enabled=true",
        "unipass.ride.fraud-min-travel-seconds=60",
        "unipass.seed.entitlement-catalog.enabled=true"
})
class TapRuleAScenarioTest extends NetworkScenarioSupport {

    private static final AtomicLong DEVICE_SEQ = new AtomicLong(50_000);

    @Autowired
    TapService tapService;

    @Autowired
    FareMediumService fareMediumService;

    @Autowired
    FareMediumRepository fareMediumRepository;

    @Autowired
    AfcDeviceRepository afcDeviceRepository;

    @BeforeEach
    void cleanPax02() {
        UUID account = WalletDemoSeeder.transitAccountId(2);
        admin().update("update tblRide set Status = 'CANCELLED' where TransitAccountId = ? and Status = 'OPEN'", account);
        admin().update("update tblPassengerTicket set Status = 'CANCELLED' where TransitAccountId = ? and Status in ('ISSUED', 'ACTIVE')", account);
        admin().update("update tblAccountBalance set BalanceVnd = 1000000 where TransitAccountId = ?", account);
    }

    // The day pass this suite buys must not stay on the shared database and cover the rides of other suites.
    @AfterEach
    void removeThePass() {
        admin().update("update tblRide set Status = 'CANCELLED' where TransitAccountId = ? and Status = 'OPEN'", WalletDemoSeeder.transitAccountId(2));
        admin().update("update tblPassengerTicket set Status = 'CANCELLED' where TransitAccountId = ? and Status in ('ISSUED', 'ACTIVE')", WalletDemoSeeder.transitAccountId(2));
    }

    @Test
    @DisplayName("Rule A: wallet ride open, a day pass bought, tap-in again: old ride EXIT_INFERRED with its hold, new ride on the pass")
    void walletRideThenPassClosesOldAndOpensNew() {
        String qr = pax02Qr();
        int[] line = brtOutStops();
        AfcDevice gate = gateAt(line[1]);

        TapResponse first = tap(gate, qr, line[0], line[1]);
        assertThat(first.allowed()).isTrue();
        assertThat(first.coverageType()).isEqualTo("STORED_VALUE");

        issueDayPass(WalletDemoSeeder.transitAccountId(2));

        TapResponse second = tap(gate, qr, line[0], line[1]);
        assertThat(second.allowed()).isTrue();
        assertThat(second.repeatTap()).isFalse();
        assertThat(second.rideId()).isNotEqualTo(first.rideId());
        assertThat(second.coverageType()).isEqualTo("TIME_PASS");
        assertThat(second.closedMissedRouteId()).isEqualTo(line[0]);

        assertThat(admin().queryForObject("select Status from tblRide where RideId = ?", String.class, first.rideId()))
                .isEqualTo("EXIT_INFERRED");
        assertThat(ledgerOf(first.rideId())).extracting(row -> row.get("entrytype")).contains("FARE_HOLD");
        assertThat(ledgerOf(second.rideId())).isEmpty();
        assertThat(admin().queryForObject(
                "select Status from tblPassengerTicket where TransitAccountId = ?", String.class,
                WalletDemoSeeder.transitAccountId(2))).isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("Q3, Q4: with no pass the second tap-in is the same ride, one hold")
    void withoutPassSecondTapInIsTheSameRide() {
        String qr = pax02Qr();
        int[] line = brtOutStops();
        AfcDevice gate = gateAt(line[1]);

        TapResponse first = tap(gate, qr, line[0], line[1]);
        TapResponse second = tap(gate, qr, line[0], line[1]);

        assertThat(second.repeatTap()).isTrue();
        assertThat(second.rideId()).isEqualTo(first.rideId());
        assertThat(ledgerOf(first.rideId())).extracting(row -> row.get("entrytype")).containsExactly("FARE_HOLD");
    }

    // The first two stops of the BRT_01 outbound variant: {routeId, firstStopId}; the second is used as the reader position.
    private int[] brtOutStops() {
        List<Map<String, Object>> rows = admin().queryForList(
                "select r.RouteId as routeid, vs.StopId as stopid from tblRoute r join tblRouteVariant v on v.RouteId = r.RouteId "
                        + "join tblRouteVariantStop vs on vs.RouteVariantId = v.RouteVariantId "
                        + "where r.RouteCode = 'BRT_01' and v.DirectionCode = 'OUT' order by vs.SeqNo limit 2");
        return new int[] {((Number) rows.get(0).get("routeid")).intValue(), ((Number) rows.get(0).get("stopid")).intValue(),
                ((Number) rows.get(1).get("stopid")).intValue()};
    }

    private AfcDevice gateAt(int stopId) {
        return afcDeviceRepository.findAll().stream().filter(device -> device.getVehicleId() == null)
                .filter(device -> device.getStopId() != null && device.getStopId() == stopId).findFirst().orElseThrow();
    }

    private String pax02Qr() {
        UUID account = WalletDemoSeeder.transitAccountId(2);
        UUID cardId = fareMediumRepository.findActiveCard(account).map(m -> m.getFareMediumId())
                .orElseGet(() -> fareMediumService.activateCard(account, MediumType.APP_QR, null).getFareMediumId());
        return fareMediumService.issueQr(cardId).getQrCode();
    }

    // A day pass the rider just bought: ISSUED, started by the first tap (UP-SALE-09).
    private void issueDayPass(UUID account) {
        admin().update(
                "insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketProductId, TransitAccountId, PassengerId, "
                        + "RiderClassApplied, PricePaidVnd, Status, PurchasedAt, AllocationStatus, CreatedBy, UpdatedBy) "
                        + "select ?, ?, p.TicketProductId, a.TransitAccountId, a.PassengerId, 'STANDARD', 50000, 'ISSUED', now(), "
                        + "'PENDING', '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001' "
                        + "from tblTicketProduct p, tblTransitAccount a where p.ProductCode = 'MULTI_DAY' and a.TransitAccountId = ?",
                UUID.randomUUID(), "TK-RULEA-" + System.nanoTime() % 1_000_000_000L, account);
    }

    private TapResponse tap(AfcDevice device, String qr, int routeId, int stopId) {
        TapRequest request = new TapRequest();
        request.setDeviceId(device.getDeviceId());
        request.setDeviceSeq(DEVICE_SEQ.incrementAndGet());
        request.setQrCode(qr);
        request.setRouteId(routeId);
        request.setStopId(stopId);
        request.setDirection("BOARD");
        return tapService.processTap(request);
    }

    private List<Map<String, Object>> ledgerOf(Long rideId) {
        return admin().queryForList("select EntryType as entrytype from tblLedgerEntry where RideId = ? order by LedgerEntryId", rideId);
    }

    private static JdbcTemplate admin() {
        String url = "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432") + "/" + DATABASE;
        return new JdbcTemplate(new DriverManagerDataSource(url, env("POSTGRES_USER"), env("POSTGRES_PASSWORD")));
    }
}
