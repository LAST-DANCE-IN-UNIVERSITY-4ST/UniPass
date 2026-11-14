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
    }

    @Test
    @DisplayName("UNI-100 T1 bus wallet 6 km: hold then release; fare 5700, release 4050")
    void T1() {
        String qr = activatePax02Qr();
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s1 = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        Stop s2 = stopRepository.findByStopCode("BUS_S02").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        UUID account = WalletDemoSeeder.transitAccountId(2);
        long before = balance(account);

        TapResponse in = tap(device, qr, bus.getRouteId(), s1.getStopId(), "BOARD");
        assertThat(in.allowed()).isTrue();

        TapResponse out = tap(device, qr, bus.getRouteId(), s2.getStopId(), "ALIGHT");
        assertThat(out.allowed()).isTrue();
        assertThat(out.fareAmountVnd()).isEqualTo(5700L);

        List<Map<String, Object>> lines = ledgerForRide(out.rideId());
        assertThat(lines).extracting(row -> row.get("entrytype")).contains("FARE_HOLD", "FARE_RELEASE");
        assertThat(balance(account)).isEqualTo(before - 5700L);
    }

    @Test
    @DisplayName("UNI-100 T2 bus tap in only: ledger has hold, no release")
    void T2() {
        String qr = activatePax02Qr();
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s1 = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);

        TapResponse in = tap(device, qr, bus.getRouteId(), s1.getStopId(), "BOARD");
        assertThat(in.allowed()).isTrue();

        List<Map<String, Object>> lines = ledgerForRide(in.rideId());
        assertThat(lines).extracting(row -> row.get("entrytype")).contains("FARE_HOLD");
        assertThat(lines).extracting(row -> row.get("entrytype")).doesNotContain("FARE_RELEASE");
    }

    @Test
    @DisplayName("UNI-100 T4 Ring1 subsidized bus in promo window qualifies for waiver")
    void T4() {
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(
                        true, "RING1", java.time.LocalDate.of(2026, 7, 1), false))
                .isTrue();
    }

    @Test
    @DisplayName("UNI-100 T6 metro wallet station 1→2: entry holds nothing, exit charges 8595 once via FARE_CHARGE")
    void T6() {
        String qr = activatePax02Qr();
        Route metro = routeRepository.findByRouteCode("METRO_2A").orElseThrow();
        Stop g1 = stopRepository.findByStopCode("METRO_2A_CAT_LINH").orElseGet(
                () -> stopRepository.findByStopCode("METRO_G01").orElseThrow());
        Stop g2 = stopRepository.findByStopCode("METRO_2A_LA_THANH").orElseGet(
                () -> stopRepository.findByStopCode("METRO_G02").orElseThrow());
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        UUID account = WalletDemoSeeder.transitAccountId(2);
        long before = balance(account);

        TapResponse in = tap(device, qr, metro.getRouteId(), g1.getStopId(), "BOARD");
        assertThat(in.allowed()).isTrue();
        assertThat(in.fareAmountVnd()).isNull();
        assertThat(balance(account)).isEqualTo(before);
        assertThat(ledgerForRide(in.rideId())).isEmpty();

        TapResponse out = tap(device, qr, metro.getRouteId(), g2.getStopId(), "ALIGHT");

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
        Route metro = routeRepository.findByRouteCode("METRO_2A").orElseThrow();
        Stop g1 = stopRepository.findByStopCode("METRO_2A_CAT_LINH").orElseGet(
                () -> stopRepository.findByStopCode("METRO_G01").orElseThrow());
        Stop g2 = stopRepository.findByStopCode("METRO_2A_LA_THANH").orElseGet(
                () -> stopRepository.findByStopCode("METRO_G02").orElseThrow());
        Stop g12 = stopRepository.findByStopCode("METRO_2A_YEN_NGHIA").orElseGet(
                () -> stopRepository.findByStopCode("METRO_G12").orElseThrow());
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        UUID account = WalletDemoSeeder.transitAccountId(2);
        long before = balance(account);

        TapResponse inFromTerminal = tap(device, qr, metro.getRouteId(), g12.getStopId(), "BOARD");
        assertThat(inFromTerminal.allowed()).isTrue();
        TapResponse outAtOrigin = tap(device, qr, metro.getRouteId(), g1.getStopId(), "ALIGHT");
        assertThat(outAtOrigin.fareAmountVnd()).isEqualTo(18625L);
        assertThat(balance(account)).isEqualTo(before - 18625L);

        // Intermediate station (La Thành) travelling backward to Cát Linh: 700 m = 8,595 VND.
        String qr2 = activatePax02Qr();
        TapResponse inFromMiddle = tap(device, qr2, metro.getRouteId(), g2.getStopId(), "BOARD");
        assertThat(inFromMiddle.allowed()).isTrue();
        TapResponse outBackward = tap(device, qr2, metro.getRouteId(), g1.getStopId(), "ALIGHT");
        assertThat(outBackward.fareAmountVnd()).isEqualTo(8595L);
        assertThat(balance(account)).isEqualTo(before - 18625L - 8595L);
    }

    @Test
    @DisplayName("UNI-100 T5 replay same deviceSeq does not double hold")
    void T5() {
        String qr = activatePax02Qr();
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s1 = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        long seq = DEVICE_SEQ.incrementAndGet();

        TapRequest req = tapRequest(device, qr, bus.getRouteId(), s1.getStopId(), "BOARD", seq);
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
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s1 = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        Stop s2 = stopRepository.findByStopCode("BUS_S02").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        OffsetDateTime t0 = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.ofHours(7));

        TapRequest board = tapRequest(device, qr, bus.getRouteId(), s1.getStopId(), "BOARD", DEVICE_SEQ.incrementAndGet());
        board.setTappedAt(t0);
        tapService.processTap(board);

        TapRequest alight = tapRequest(device, qr, bus.getRouteId(), s2.getStopId(), "ALIGHT", DEVICE_SEQ.incrementAndGet());
        alight.setTappedAt(t0.plusSeconds(120));
        tapService.processTap(alight);

        long before = fraudAlertRepository.findAll().stream()
                .filter(a -> cardId.equals(a.getFareMediumId()))
                .count();

        TapRequest secondBoard = tapRequest(device, qr, bus.getRouteId(), s1.getStopId(), "BOARD", DEVICE_SEQ.incrementAndGet());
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
    @DisplayName("UNI-89 T7 a second tap-in while the first ride is open closes the first as EXIT_INFERRED at the held fare and opens a new ride (docs/database/07 section 6 point 8, UNI-58 Q4)")
    void t7_secondTapInClosesTheFirstAsInferred() {
        String qr = activatePax02Qr();
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s1 = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);

        TapResponse first = tap(device, qr, bus.getRouteId(), s1.getStopId(), "BOARD");
        TapResponse second = tap(device, qr, bus.getRouteId(), s1.getStopId(), "BOARD");

        Map<String, Object> closed = admin().queryForMap(
                "select Status, FareAmountVnd, HeldAmountVnd, ReleasedAmountVnd from tblRide where RideId = ?", first.rideId());
        assertThat(closed.get("status")).isEqualTo("EXIT_INFERRED");
        assertThat(closed.get("fareamountvnd")).isEqualTo(closed.get("heldamountvnd"));
        assertThat(second.rideId()).isNotEqualTo(first.rideId());
        assertThat(second.closedMissedRouteId()).isEqualTo(bus.getRouteId());
        assertThat(second.closedMissedRouteName()).isEqualTo(bus.getRouteName());
        assertThat(second.closedMissedFareVnd()).isEqualTo(((Number) closed.get("fareamountvnd")).longValue());
    }

    @Test
    @DisplayName("bus tap-in with no tap-out, then metro tap-in, keeps the bus hold to the terminal and reports the forgotten alight")
    void busTapInThenMetroTapInChargesTheBusToTheTerminal() {
        String qr = activatePax02Qr();
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop busStop = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        Route metro = routeRepository.findByRouteCode("METRO_2A").orElseThrow();
        Stop metroStop = stopRepository.findByStopCode("METRO_2A_CAT_LINH").orElseGet(
                () -> stopRepository.findByStopCode("METRO_G01").orElseThrow());
        AfcDevice device = afcDeviceRepository.findAll().get(0);

        TapResponse busBoard = tap(device, qr, bus.getRouteId(), busStop.getStopId(), "BOARD");
        TapResponse metroBoard = tap(device, qr, metro.getRouteId(), metroStop.getStopId(), "BOARD");

        Map<String, Object> closed = admin().queryForMap(
                "select Status, FareAmountVnd, HeldAmountVnd, ReleasedAmountVnd from tblRide where RideId = ?", busBoard.rideId());
        assertThat(closed.get("status")).isEqualTo("EXIT_INFERRED");
        assertThat(((Number) closed.get("releasedamountvnd")).longValue()).isZero();
        assertThat(closed.get("fareamountvnd")).isEqualTo(closed.get("heldamountvnd"));
        assertThat(((Number) closed.get("fareamountvnd")).longValue()).isPositive();
        assertThat(metroBoard.allowed()).isTrue();
        assertThat(metroBoard.rideStatus().name()).isEqualTo("OPEN");
        assertThat(metroBoard.closedMissedRouteId()).isEqualTo(bus.getRouteId());
        assertThat(metroBoard.closedMissedRouteName()).isEqualTo(bus.getRouteName());
        assertThat(metroBoard.closedMissedFareVnd()).isEqualTo(((Number) closed.get("fareamountvnd")).longValue());
        assertThat(metroBoard.closedMissedMode()).isEqualTo("BUS");
    }

    @Test
    @DisplayName("metro tap-in with no tap-out, then a bus tap-in, charges the metro fare through the terminal (station 1 to 12 is 18,625 VND)")
    void metroTapInThenBusTapInChargesTheMetroToTheTerminal() {
        String qr = activatePax02Qr();
        Route metro = routeRepository.findByRouteCode("METRO_2A").orElseThrow();
        Stop metroStop = stopRepository.findByStopCode("METRO_2A_CAT_LINH").orElseGet(
                () -> stopRepository.findByStopCode("METRO_G01").orElseThrow());
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop busStop = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);

        TapResponse metroBoard = tap(device, qr, metro.getRouteId(), metroStop.getStopId(), "BOARD");
        TapResponse busBoard = tap(device, qr, bus.getRouteId(), busStop.getStopId(), "BOARD");

        Map<String, Object> closed = admin().queryForMap(
                "select Status, FareAmountVnd, ReleasedAmountVnd from tblRide where RideId = ?", metroBoard.rideId());
        assertThat(closed.get("status")).isEqualTo("EXIT_INFERRED");
        assertThat(((Number) closed.get("fareamountvnd")).longValue()).isEqualTo(18_625L);
        assertThat(ledgerForRide(metroBoard.rideId())).extracting(row -> row.get("entrytype")).containsExactly("FARE_CHARGE");
        assertThat(busBoard.allowed()).isTrue();
        assertThat(busBoard.rideStatus().name()).isEqualTo("OPEN");
        assertThat(busBoard.closedMissedRouteId()).isEqualTo(metro.getRouteId());
        assertThat(busBoard.closedMissedMode()).isEqualTo("METRO");
        assertThat(busBoard.closedMissedFareVnd()).isEqualTo(18_625L);
    }

    @Test
    @DisplayName("UNI-89 T10 a QR that is not a UniPass code is refused with QR_CODE_INVALID and no ride is written")
    void t10_invalidQrIsRefused() {
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s1 = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        UUID account = WalletDemoSeeder.transitAccountId(2);

        assertThatThrownBy(() -> tap(device, "not-a-qr-code", bus.getRouteId(), s1.getStopId(), "BOARD"))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.QR_CODE_INVALID));
        assertThat(admin().queryForObject("select count(*) from tblRide where TransitAccountId = ? and Status = 'OPEN'", Long.class, account))
                .isZero();
    }

    @Test
    @DisplayName("UNI-89 T110 a refused tap is kept in tblTapAttempt with the error code, the device, the route and the stop, and nothing else is written (R5 b)")
    void t110_refusedTapIsRecorded() {
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s1 = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        long seq = DEVICE_SEQ.incrementAndGet();
        long eventsBefore = admin().queryForObject("select count(*) from tblTapEvent", Long.class);

        assertThatThrownBy(() -> tapService.processTap(tapRequest(device, "not-a-qr-code", bus.getRouteId(), s1.getStopId(), "BOARD", seq)))
                .isInstanceOf(AppException.class);

        Map<String, Object> row = admin().queryForMap(
                "select ResultCode, TapType, RouteId, StopId, DeviceId, FareMediumId from tblTapAttempt where DeviceId = ? and DeviceSeq = ?",
                device.getDeviceId(), seq);
        assertThat(row.get("resultcode")).isEqualTo("QR_CODE_INVALID");
        assertThat(row.get("taptype")).isEqualTo("IN");
        assertThat(row.get("routeid")).isEqualTo(bus.getRouteId());
        assertThat(row.get("stopid")).isEqualTo(s1.getStopId());
        assertThat(row.get("faremediumid")).isNull();
        assertThat(admin().queryForObject("select count(*) from tblTapEvent", Long.class)).isEqualTo(eventsBefore);
    }

    @Test
    @DisplayName("UNI-89 T111 an accepted tap writes no attempt row: only refusals are kept there (R5 b)")
    void t111_acceptedTapWritesNoAttempt() {
        String qr = activatePax02Qr();
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s1 = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        long before = admin().queryForObject("select count(*) from tblTapAttempt", Long.class);

        tap(device, qr, bus.getRouteId(), s1.getStopId(), "BOARD");

        assertThat(admin().queryForObject("select count(*) from tblTapAttempt", Long.class)).isEqualTo(before);
    }

    @Test
    @DisplayName("UNI-89 T112 a refusal of a readable QR keeps the card and the account of the passenger")
    void t112_refusalKeepsTheMedium() {
        String qr = activatePax02Qr();
        UUID cardId = fareMediumRepository.findActiveCard(WalletDemoSeeder.transitAccountId(2)).orElseThrow().getFareMediumId();
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Stop s2 = stopRepository.findByStopCode("BUS_S02").orElseThrow();
        AfcDevice device = afcDeviceRepository.findAll().get(0);
        long seq = DEVICE_SEQ.incrementAndGet();
        // Alight with no open ride and no ride before it: refused with TAP_OUT_WITHOUT_IN when the card has never ridden;
        // a card with history is answered as a replay, so a refusal is forced here with an unknown route instead.
        TapRequest request = tapRequest(device, qr, 999_999, s2.getStopId(), "ALIGHT", seq);

        assertThatThrownBy(() -> tapService.processTap(request)).isInstanceOf(AppException.class);

        Map<String, Object> row = admin().queryForMap("select ResultCode, FareMediumId from tblTapAttempt where DeviceId = ? and DeviceSeq = ?",
                device.getDeviceId(), seq);
        assertThat(row.get("resultcode")).isEqualTo("ROUTE_NOT_FOUND");
        assertThat(row.get("faremediumid")).isEqualTo(cardId);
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
