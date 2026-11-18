package vn.unipass.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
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
import vn.unipass.dto.response.wallet.QrCodeResponse;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Route;
import vn.unipass.entity.Stop;
import vn.unipass.enums.MediumType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.network.NetworkScenarioSupport;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.FareMediumRepository;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.FareMediumService;
import vn.unipass.service.TapService;
import vn.unipass.service.calculator.Ring1WaiverCalculator;

/** UNI-100 TEST.md T1–T6, T8: tap/ride on seeded network + wallet demo. */
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.wallet-demo.enabled=true",
        "unipass.ride.fraud-min-travel-seconds=60",
        "unipass.seed.entitlement-catalog.enabled=true"
})
class TapRideScenarioTest extends NetworkScenarioSupport {

    private static final AtomicLong DEVICE_SEQ = new AtomicLong(1000);

    @Autowired
    TapService tapService;

    @Autowired
    FareMediumService fareMediumService;

    @Autowired
    RouteRepository routeRepository;

    @Autowired
    RouteVariantRepository routeVariantRepository;

    @Autowired
    StopRepository stopRepository;

    @Autowired
    AfcDeviceRepository afcDeviceRepository;

    @Autowired
    FraudAlertRepository fraudAlertRepository;

    @Autowired
    FareMediumRepository fareMediumRepository;

    @BeforeEach
    void closeOpenRidesForPax02() {
        UUID account = WalletDemoSeeder.transitAccountId(2);
        admin().update("update tblRide set Status = 'CANCELLED' where TransitAccountId = ? and Status = 'OPEN'", account);
        // Earlier tests leave holds on the account and the BRT_01 hold runs to the end of a long line, so each test starts with
        // enough balance (the same direct write the wallet suites use for setBalance).
        admin().update("update tblAccountBalance set BalanceVnd = 1000000 where TransitAccountId = ?", account);
        // A day pass left by another suite on the shared database would cover these rides and charge nothing.
        admin().update("update tblPassengerTicket set Status = 'CANCELLED' where TransitAccountId = ? and Status in ('ISSUED', 'ACTIVE')", account);
    }

    @Test
    @DisplayName("UNI-100 T1 bus on the wallet: hold at boarding, release of the surplus at alighting; the balance falls by the fare")
    void T1() {
        String qr = activatePax02Qr();
        int[] line = lineStops("BRT_01", 1, 2);
        AfcDevice device = gate();
        UUID account = WalletDemoSeeder.transitAccountId(2);
        long before = balance(account);

        TapResponse in = tap(device, qr, line[0], line[1], "BOARD");
        assertThat(in.allowed()).isTrue();
        assertThat(in.fareAmountVnd()).isPositive();

        TapResponse out = tap(device, qr, line[0], line[2], "ALIGHT");
        assertThat(out.allowed()).isTrue();
        assertThat(out.fareAmountVnd()).isPositive().isLessThan(in.fareAmountVnd());
        assertThat(out.releasedAmountVnd()).isEqualTo(in.fareAmountVnd() - out.fareAmountVnd());

        List<Map<String, Object>> lines = ledgerForRide(out.rideId());
        assertThat(lines).extracting(row -> row.get("entrytype")).contains("FARE_HOLD", "FARE_RELEASE");
        assertThat(balance(account)).isEqualTo(before - out.fareAmountVnd());
    }

    @Test
    @DisplayName("UNI-100 T2 bus tap in only: ledger has hold, no release")
    void T2() {
        String qr = activatePax02Qr();
        int[] line = lineStops("BRT_01", 1);

        TapResponse in = tap(gate(), qr, line[0], line[1], "BOARD");
        assertThat(in.allowed()).isTrue();

        List<Map<String, Object>> lines = ledgerForRide(in.rideId());
        assertThat(lines).extracting(row -> row.get("entrytype")).contains("FARE_HOLD");
        assertThat(lines).extracting(row -> row.get("entrytype")).doesNotContain("FARE_RELEASE");
    }

    @Test
    @DisplayName("UNI-100 T4 / UNI-90 R1 b: subsidised bus, both stops RING1, in promo window qualifies for waiver")
    void T4() {
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(
                        true, "RING1", "RING1", java.time.LocalDate.of(2026, 7, 1), false))
                .isTrue();
    }

    @Test
    @DisplayName("UNI-100 T6 metro wallet station 1→2: entry holds nothing, exit charges 8595 once via FARE_CHARGE")
    void T6() {
        String qr = activatePax02Qr();
        int[] metro = lineStops("METRO_2A", 1, 2);
        AfcDevice device = gate();
        UUID account = WalletDemoSeeder.transitAccountId(2);
        long before = balance(account);

        TapResponse in = tap(device, qr, metro[0], metro[1], "BOARD");
        assertThat(in.allowed()).isTrue();
        assertThat(in.fareAmountVnd()).isNull();
        assertThat(balance(account)).isEqualTo(before);
        assertThat(ledgerForRide(in.rideId())).isEmpty();

        TapResponse out = tap(device, qr, metro[0], metro[2], "ALIGHT");

        assertThat(out.fareAmountVnd()).isEqualTo(8595L);
        assertThat(out.releasedAmountVnd()).isNull();
        List<Map<String, Object>> lines = ledgerForRide(out.rideId());
        assertThat(lines).extracting(row -> row.get("entrytype")).containsExactly("FARE_CHARGE");
        assertThat(balance(account)).isEqualTo(before - 8595L);
    }

    @Test
    @DisplayName("Metro bidirectional: tap-in at terminal station 12 (Yên Nghĩa) and tap-out at station 1 (Cát Linh) settles 18,625 VND on IN variant")
    void metroReverseFromTerminalAndIntermediate() {
        String qr = activatePax02Qr();
        int[] metro = lineStops("METRO_2A", 1, 2, 12);
        AfcDevice device = gate();
        UUID account = WalletDemoSeeder.transitAccountId(2);
        long before = balance(account);

        TapResponse inFromTerminal = tap(device, qr, metro[0], metro[3], "BOARD");
        assertThat(inFromTerminal.allowed()).isTrue();
        TapResponse outAtOrigin = tap(device, qr, metro[0], metro[1], "ALIGHT");
        assertThat(outAtOrigin.fareAmountVnd()).isEqualTo(18625L);
        assertThat(balance(account)).isEqualTo(before - 18625L);

        // Intermediate station (La Thành) travelling backward to Cát Linh: 700 m = 8,595 VND.
        String qr2 = activatePax02Qr();
        TapResponse inFromMiddle = tap(device, qr2, metro[0], metro[2], "BOARD");
        assertThat(inFromMiddle.allowed()).isTrue();
        TapResponse outBackward = tap(device, qr2, metro[0], metro[1], "ALIGHT");
        assertThat(outBackward.fareAmountVnd()).isEqualTo(8595L);
        assertThat(balance(account)).isEqualTo(before - 18625L - 8595L);
    }

    @Test
    @DisplayName("UNI-100 T5 replay same deviceSeq does not double hold")
    void T5() {
        String qr = activatePax02Qr();
        int[] bus = lineStops("BRT_01", 1);
        AfcDevice device = gate();
        long seq = DEVICE_SEQ.incrementAndGet();

        TapRequest req = tapRequest(device, qr, bus[0], bus[1], "BOARD", seq);
        TapResponse first = tapService.processTap(req);
        TapResponse second = tapService.processTap(req);

        assertThat(first.tapEventId()).isEqualTo(second.tapEventId());
        assertThat(admin().queryForObject(
                "select count(*) from tblTapEvent where DeviceId = ? and DeviceSeq = ?",
                Long.class, device.getDeviceId(), seq)).isEqualTo(1L);
    }

    @Test
    @DisplayName("UNI-100 T8 two taps under 60s raises IMPOSSIBLE_TRAVEL fraud alert")
    void T8() {
        String qr = activatePax02Qr();
        UUID cardId = fareMediumRepository.findActiveCard(WalletDemoSeeder.transitAccountId(2)).orElseThrow()
                .getFareMediumId();
        int[] bus = lineStops("BRT_01", 1, 2);
        AfcDevice device = gate();
        OffsetDateTime t0 = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.ofHours(7));

        TapRequest board = tapRequest(device, qr, bus[0], bus[1], "BOARD", DEVICE_SEQ.incrementAndGet());
        board.setTappedAt(t0);
        tapService.processTap(board);

        TapRequest alight = tapRequest(device, qr, bus[0], bus[2], "ALIGHT", DEVICE_SEQ.incrementAndGet());
        alight.setTappedAt(t0.plusSeconds(120));
        tapService.processTap(alight);

        long before = fraudAlertRepository.findAll().stream()
                .filter(a -> cardId.equals(a.getFareMediumId()))
                .count();

        TapRequest secondBoard = tapRequest(device, qr, bus[0], bus[1], "BOARD", DEVICE_SEQ.incrementAndGet());
        secondBoard.setTappedAt(t0.plusSeconds(130));
        tapService.processTap(secondBoard);

        long after = fraudAlertRepository.findAll().stream()
                .filter(a -> cardId.equals(a.getFareMediumId()))
                .count();
        assertThat(after).isEqualTo(before + 1);
        assertThat(fraudAlertRepository.findAll().stream()
                .filter(a -> cardId.equals(a.getFareMediumId()))
                .findFirst()
                .orElseThrow()
                .getAlertType())
                .isEqualTo("IMPOSSIBLE_TRAVEL");
    }

    @Test
    @DisplayName("UNI-90 T2 (Q5): a bus ride left open, then a tap-in on the metro: the bus ride closes as EXIT_INFERRED at the held fare and a metro ride opens")
    void t7_tapInOnAnotherLineClosesTheFirstAsInferred() {
        String qr = activatePax02Qr();
        int[] bus = lineStops("BRT_01", 1);
        int[] metro = lineStops("METRO_2A", 1);
        AfcDevice device = gate();

        TapResponse first = tap(device, qr, bus[0], bus[1], "BOARD");
        TapResponse second = tap(device, qr, metro[0], metro[1], "BOARD");

        Map<String, Object> closed = admin().queryForMap(
                "select Status, FareAmountVnd, HeldAmountVnd, ReleasedAmountVnd from tblRide where RideId = ?", first.rideId());
        assertThat(closed.get("status")).isEqualTo("EXIT_INFERRED");
        assertThat(closed.get("fareamountvnd")).isEqualTo(closed.get("heldamountvnd"));
        assertThat(ledgerForRide(first.rideId())).extracting(row -> row.get("entrytype")).doesNotContain("FARE_RELEASE");
        assertThat(second.rideId()).isNotEqualTo(first.rideId());
        assertThat(second.closedMissedRouteId()).isEqualTo(bus[0]);
    }

    @Test
    @DisplayName("UNI-90 T1 (Q3, Q4): a second tap-in at the same stop of a line with no timetable inside the trip window is the same ride, one hold")
    void t7b_secondTapInInTheSameTripIsTheSameRide() {
        String qr = activatePax02Qr();
        int[] bus = lineStops("BRT_01", 1);
        AfcDevice device = gate();

        TapResponse first = tap(device, qr, bus[0], bus[1], "BOARD");
        TapResponse second = tap(device, qr, bus[0], bus[1], "BOARD");

        assertThat(second.rideId()).isEqualTo(first.rideId());
        assertThat(second.repeatTap()).isTrue();
        assertThat(ledgerForRide(first.rideId())).extracting(row -> row.get("entrytype")).containsExactly("FARE_HOLD");
    }

    @Test
    @DisplayName("UNI-89 T10 a QR that is not a UniPass code is refused with QR_CODE_INVALID and no ride is written")
    void t10_invalidQrIsRefused() {
        int[] bus = lineStops("BRT_01", 1);
        AfcDevice device = gate();
        UUID account = WalletDemoSeeder.transitAccountId(2);

        assertThatThrownBy(() -> tap(device, "not-a-qr-code", bus[0], bus[1], "BOARD"))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.QR_CODE_INVALID));
        assertThat(admin().queryForObject("select count(*) from tblRide where TransitAccountId = ? and Status = 'OPEN'", Long.class, account))
                .isZero();
    }

    @Test
    @DisplayName("UNI-89 T110 a refused tap is kept in tblTapAttempt with the error code, the device, the route and the stop, and nothing else is written (R5 b)")
    void t110_refusedTapIsRecorded() {
        int[] bus = lineStops("BRT_01", 1);
        AfcDevice device = gate();
        long seq = DEVICE_SEQ.incrementAndGet();
        long eventsBefore = admin().queryForObject("select count(*) from tblTapEvent", Long.class);

        assertThatThrownBy(() -> tapService.processTap(tapRequest(device, "not-a-qr-code", bus[0], bus[1], "BOARD", seq)))
                .isInstanceOf(AppException.class);

        Map<String, Object> row = admin().queryForMap(
                "select ResultCode, TapType, RouteId, StopId, DeviceId, FareMediumId from tblTapAttempt where DeviceId = ? and DeviceSeq = ?",
                device.getDeviceId(), seq);
        assertThat(row.get("resultcode")).isEqualTo("QR_CODE_INVALID");
        assertThat(row.get("taptype")).isEqualTo("IN");
        assertThat(row.get("routeid")).isEqualTo(bus[0]);
        assertThat(row.get("stopid")).isEqualTo(bus[1]);
        assertThat(row.get("faremediumid")).isNull();
        assertThat(admin().queryForObject("select count(*) from tblTapEvent", Long.class)).isEqualTo(eventsBefore);
    }

    @Test
    @DisplayName("UNI-89 T111 an accepted tap writes no attempt row: only refusals are kept there (R5 b)")
    void t111_acceptedTapWritesNoAttempt() {
        String qr = activatePax02Qr();
        int[] bus = lineStops("BRT_01", 1);
        AfcDevice device = gate();
        long before = admin().queryForObject("select count(*) from tblTapAttempt", Long.class);

        tap(device, qr, bus[0], bus[1], "BOARD");

        assertThat(admin().queryForObject("select count(*) from tblTapAttempt", Long.class)).isEqualTo(before);
    }

    @Test
    @DisplayName("UNI-89 T112 a refusal of a readable QR keeps the card and the account of the passenger")
    void t112_refusalKeepsTheMedium() {
        String qr = activatePax02Qr();
        UUID cardId = fareMediumRepository.findActiveCard(WalletDemoSeeder.transitAccountId(2)).orElseThrow().getFareMediumId();
        int[] bus = lineStops("BRT_01", 2);
        AfcDevice device = gate();
        long seq = DEVICE_SEQ.incrementAndGet();
        // Alight with no open ride and no ride before it: refused with TAP_OUT_WITHOUT_IN when the card has never ridden;
        // a card with history is answered as a replay, so a refusal is forced here with an unknown route instead.
        TapRequest request = tapRequest(device, qr, 999_999, bus[1], "ALIGHT", seq);

        assertThatThrownBy(() -> tapService.processTap(request)).isInstanceOf(AppException.class);

        Map<String, Object> row = admin().queryForMap("select ResultCode, FareMediumId from tblTapAttempt where DeviceId = ? and DeviceSeq = ?",
                device.getDeviceId(), seq);
        assertThat(row.get("resultcode")).isEqualTo("ROUTE_NOT_FOUND");
        assertThat(row.get("faremediumid")).isEqualTo(cardId);
    }


    // The seeded network is the real one (UNI-90 S1 to S9). BRT_01 stands for "a bus line with a gate at every stop" (the city buses carry
    // readers on the vehicle) and METRO_2A for the metro; both are found by sequence number, so no stop name is typed here.
    private int[] lineStops(String routeCode, int... seqNos) {
        int[] result = new int[seqNos.length + 1];
        result[0] = admin().queryForObject("select RouteId from tblRoute where RouteCode = ?", Integer.class, routeCode);
        for (int i = 0; i < seqNos.length; i++) {
            result[i + 1] = admin().queryForObject(
                    "select vs.StopId from tblRouteVariantStop vs join tblRouteVariant v on v.RouteVariantId = vs.RouteVariantId "
                            + "join tblRoute r on r.RouteId = v.RouteId where r.RouteCode = ? and v.DirectionCode = 'OUT' and vs.SeqNo = ?",
                    Integer.class, routeCode, seqNos[i]);
        }
        return result;
    }

    // Any gate (a device that is not on a vehicle): the validator accepts a tap from any active gate.
    private AfcDevice gate() {
        return afcDeviceRepository.findAll().stream().filter(device -> device.getVehicleId() == null).findFirst().orElseThrow();
    }

    private String activatePax02Qr() {
        UUID account = WalletDemoSeeder.transitAccountId(2);
        UUID cardId = fareMediumRepository.findActiveCard(account)
                .map(m -> m.getFareMediumId())
                .orElseGet(() -> fareMediumService.activateCard(account, MediumType.APP_QR, null).getFareMediumId());
        QrCodeResponse qr = fareMediumService.issueQr(cardId);
        return qr.getQrCode();
    }

    private TapResponse tap(AfcDevice device, String qr, int routeId, int stopId, String direction) {
        return tapService.processTap(tapRequest(device, qr, routeId, stopId, direction, DEVICE_SEQ.incrementAndGet()));
    }

    private static TapRequest tapRequest(AfcDevice device, String qr, int routeId, int stopId, String direction, long seq) {
        TapRequest req = new TapRequest();
        req.setDeviceId(device.getDeviceId());
        req.setDeviceSeq(seq);
        req.setQrCode(qr);
        req.setRouteId(routeId);
        req.setStopId(stopId);
        req.setDirection(direction);
        return req;
    }

    private long balance(UUID transitAccountId) {
        Long v = admin().queryForObject(
                "select BalanceVnd from tblAccountBalance where TransitAccountId = ?",
                Long.class, transitAccountId);
        return v != null ? v : 0L;
    }

    private List<Map<String, Object>> ledgerForRide(Long rideId) {
        return admin().queryForList(
                "select EntryType as entrytype, AmountVnd as amountvnd from tblLedgerEntry "
                        + "where RideId = ? order by LedgerEntryId",
                rideId);
    }

    private static JdbcTemplate admin() {
        String url = "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432")
                + "/unipass_network_test";
        return new JdbcTemplate(new DriverManagerDataSource(url, env("POSTGRES_USER"), env("POSTGRES_PASSWORD")));
    }

}
