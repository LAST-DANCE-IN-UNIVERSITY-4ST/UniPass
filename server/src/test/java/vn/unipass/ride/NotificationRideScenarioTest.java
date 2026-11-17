package vn.unipass.ride;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Locale;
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
import vn.unipass.network.NetworkScenarioSupport;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.FareMediumRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.FareMediumService;
import vn.unipass.service.TapService;

/**
 * UNI-81 TEST.md T6, T7, T8: what the rider reads from a ride, on the seeded network and the demo wallet pax02.
 * Expected figures are the locked ones: bus 6 km costs 5,700 VND of which 4,050 comes back from the hold (UNI-100 T1; 3,000 + 450 per km),
 * and metro station 1 to 2 costs 8,595 VND (UNI-100 T6). They are cited, not recomputed.
 * Source: .vibe/UNI-81/SPECS.md Q5, Q18, Q20, Q29; CLAUDE.md "Mandatory figures".
 */
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.wallet-demo.enabled=true",
        "unipass.ride.fraud-min-travel-seconds=60",
        "unipass.seed.entitlement-catalog.enabled=true",
        "spring.data.redis.port=1",
        "spring.data.redis.connect-timeout=300ms",
        "spring.data.redis.timeout=300ms"
})
class NotificationRideScenarioTest extends NetworkScenarioSupport {

    private static final AtomicLong DEVICE_SEQ = new AtomicLong(System.currentTimeMillis());
    private static final Locale GERMANY = Locale.GERMANY;

    @Autowired
    TapService tapService;

    @Autowired
    FareMediumService fareMediumService;

    @Autowired
    FareMediumRepository fareMediumRepository;

    @Autowired
    RouteRepository routeRepository;

    @Autowired
    StopRepository stopRepository;

    @Autowired
    AfcDeviceRepository afcDeviceRepository;

    @BeforeEach
    void startFromAnEmptyInboxAndNoOpenRide() {
        UUID account = WalletDemoSeeder.transitAccountId(2);
        admin().update("update tblRide set Status = 'CANCELLED' where TransitAccountId = ? and Status = 'OPEN'", account);
        // a pass left by an earlier case would cover the ride and charge nothing; the rows stay because taps refer to them
        admin().update("update tblPassengerTicket set Status = 'CANCELLED' where TransitAccountId = ?", account);
        admin().update("delete from tblNotification where PassengerId = ?", passengerOfPax02());
    }

    // ----------------------------------------------------------------------------------------------- helpers

    private static JdbcTemplate admin() {
        String url = "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432") + "/unipass_network_test";
        return new JdbcTemplate(new DriverManagerDataSource(url, env("POSTGRES_USER"), env("POSTGRES_PASSWORD")));
    }

    private UUID passengerOfPax02() {
        return admin().queryForObject("select PassengerId from tblTransitAccount where TransitAccountId = ?", UUID.class, WalletDemoSeeder.transitAccountId(2));
    }

    private String qr() {
        UUID account = WalletDemoSeeder.transitAccountId(2);
        UUID cardId = fareMediumRepository.findActiveCard(account).map(m -> m.getFareMediumId())
                .orElseGet(() -> fareMediumService.activateCard(account, MediumType.APP_QR, null).getFareMediumId());
        QrCodeResponse issued = fareMediumService.issueQr(cardId);
        return issued.getQrCode();
    }

    private TapResponse tap(String qr, Route route, Stop stop, String direction) {
        AfcDevice device = afcDeviceRepository.findAll().stream().filter(d -> d.getVehicleId() == null).findFirst().orElseThrow();
        TapRequest request = new TapRequest();
        request.setDeviceId(device.getDeviceId());
        request.setDeviceSeq(DEVICE_SEQ.incrementAndGet());
        request.setQrCode(qr);
        request.setRouteId(route.getRouteId());
        request.setStopId(stop.getStopId());
        request.setDirection(direction);
        return tapService.processTap(request);
    }

    private long balance() {
        List<Long> rows = admin().queryForList("select BalanceVnd from tblAccountBalance where TransitAccountId = ?", Long.class,
                WalletDemoSeeder.transitAccountId(2));
        return rows.isEmpty() ? 0L : rows.get(0);
    }

    private static String vnd(long amount) {
        return String.format(GERMANY, "%,d", amount) + "đ";
    }

    private List<Map<String, Object>> notices(String templateCode, String channel) {
        return admin().queryForList("select n.* from tblNotification n join tblNotificationTemplate t on t.NotificationTemplateId = n.NotificationTemplateId "
                + "where n.PassengerId = ? and t.TemplateCode = ? and n.Channel = ? order by n.NotificationId", passengerOfPax02(), templateCode, channel);
    }

    // The stop at a sequence number of the outbound variant of a route of the seeded real network (UNI-90 S1 to S9).
    private Stop stopAt(String routeCode, int seqNo) {
        Integer stopId = admin().queryForObject(
                "select vs.StopId from tblRouteVariantStop vs join tblRouteVariant v on v.RouteVariantId = vs.RouteVariantId "
                        + "join tblRoute r on r.RouteId = v.RouteId where r.RouteCode = ? and v.DirectionCode = 'OUT' and vs.SeqNo = ?",
                Integer.class, routeCode, seqNo);
        return stopRepository.findById(stopId).orElseThrow();
    }

    private String routeName(Route route) {
        return admin().queryForObject("select RouteName from tblRoute where RouteId = ?", String.class, route.getRouteId());
    }

    private String stopName(Stop stop) {
        return admin().queryForObject("select StopName from tblStop where StopId = ?", String.class, stop.getStopId());
    }

    // ----------------------------------------------------------------------------------------------- T7

    @Test
    @DisplayName("T7 a bus ride paid from the wallet tells the rider the fare in the title, the route, both stops, the distance, the surplus given back from the hold and the balance left (UNI-100 T1)")
    void t7_busRideIsAnnounced() {
        String qr = qr();
        Route bus = routeRepository.findByRouteCode("BRT_01").orElseThrow();
        Stop first = stopAt("BRT_01", 1);
        Stop second = stopAt("BRT_01", 2);
        tap(qr, bus, first, "BOARD");

        TapResponse out = tap(qr, bus, second, "ALIGHT");

        long fare = out.fareAmountVnd();
        List<Map<String, Object>> inApp = notices("RIDE_CHARGED", "IN_APP");
        assertThat(inApp).hasSize(1);
        assertThat(inApp.get(0).get("title")).isEqualTo("Trừ cước chuyến đi: -" + vnd(fare));
        assertThat((String) inApp.get(0).get("body")).contains("Tuyến " + routeName(bus)).contains("lên " + stopName(first)).contains("xuống " + stopName(second))
                .containsPattern("quãng đường \\d+,\\d km").contains("Đã trừ " + vnd(fare) + " từ ví.")
                .contains("Đã hoàn lại " + vnd(out.releasedAmountVnd()) + " phần tạm giữ dư.")
                .contains("Số dư còn lại: " + vnd(balance()) + ".");
        assertThat(notices("RIDE_CHARGED", "EMAIL")).isEmpty();
    }

    @Test
    @DisplayName("T7 a metro ride from station 1 (Cát Linh) to station 2 (La Thành, 700 m) tells the rider -8.595đ (figure 8,595: 8,000 + 850 per km)")
    void t7_metroRideIsAnnounced() {
        String qr = qr();
        Route metro = routeRepository.findByRouteCode("METRO_2A").orElseThrow();
        Stop first = stopAt("METRO_2A", 1);
        Stop second = stopAt("METRO_2A", 2);
        tap(qr, metro, first, "BOARD");

        TapResponse out = tap(qr, metro, second, "ALIGHT");

        assertThat(out.fareAmountVnd()).isEqualTo(8595L);
        List<Map<String, Object>> inApp = notices("RIDE_CHARGED", "IN_APP");
        assertThat(inApp).hasSize(1);
        assertThat(inApp.get(0).get("title")).isEqualTo("Trừ cước chuyến đi: -8.595đ");
        assertThat((String) inApp.get(0).get("body")).contains("Đã trừ 8.595đ từ ví.").contains("Số dư còn lại: " + vnd(balance()) + ".");
    }

    // ----------------------------------------------------------------------------------------------- T8, T6

    @Test
    @DisplayName("T8 a bus rider who only boards, with no tap-out, is told nothing: no fare is charged yet (Q18)")
    void t8_noTapOutNoNotification() {
        String qr = qr();
        Route bus = routeRepository.findByRouteCode("BRT_01").orElseThrow();
        Stop first = stopAt("BRT_01", 1);

        TapResponse in = tap(qr, bus, first, "BOARD");

        assertThat(in.allowed()).isTrue();
        assertThat(notices("RIDE_CHARGED", "IN_APP")).isEmpty();
    }

    @Test
    @DisplayName("T6 the first valid tap of an ISSUED day pass activates it and tells the owner once, with the activation time and the expiry; the tap-out adds nothing, and a ride on a pass charges nothing so no RIDE_CHARGED either (Q18, Q20 A)")
    void t6_firstTapActivatesThePassAndNothingIsCharged() {
        UUID account = WalletDemoSeeder.transitAccountId(2);
        issueDayPass(account);
        String qr = qr();
        Route bus = routeRepository.findByRouteCode("BRT_01").orElseThrow();
        Stop first = stopAt("BRT_01", 1);
        Stop second = stopAt("BRT_01", 2);

        tap(qr, bus, first, "BOARD");

        List<Map<String, Object>> inApp = notices("TICKET_ACTIVATED", "IN_APP");
        assertThat(inApp).hasSize(1);
        assertThat(inApp.get(0).get("title")).isEqualTo("Vé ngày liên thông đã được kích hoạt");
        assertThat((String) inApp.get(0).get("body")).contains("ở lần quét đầu tiên").containsPattern("kích hoạt lúc \\d{2}:\\d{2} \\d{2}/\\d{2}/\\d{4}")
                .containsPattern("có hiệu lực đến \\d{2}:\\d{2} \\d{2}/\\d{2}/\\d{4}");
        assertThat(notices("TICKET_ACTIVATED", "EMAIL")).hasSize(1);

        tap(qr, bus, second, "ALIGHT");

        assertThat(notices("TICKET_ACTIVATED", "IN_APP")).hasSize(1);
        assertThat(notices("RIDE_CHARGED", "IN_APP")).isEmpty();
    }

    // An ISSUED day pass for the account, inserted as the ticket tests do; the first tap activates it.
    private void issueDayPass(UUID account) {
        UUID passengerId = passengerOfPax02();
        UUID userId = admin().queryForObject("select UserAccountId from tblPassenger where PassengerId = ?", UUID.class, passengerId);
        UUID orderId = UUID.randomUUID();
        String suffix = Long.toString(System.nanoTime(), 36);
        int productId = admin().queryForObject("select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_DAY'", Integer.class);
        admin().update("insert into tblTicketOrder (TicketOrderId, OrderNo, Channel, BuyerTransitAccountId, HolderPassengerId, Status, CurrencyCode, "
                + "SubtotalVnd, DiscountVnd, TotalAmountVnd, PaidAmountVnd, PlacedAt, PaidAt, IssuedAt, IdempotencyKey, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'WEB', ?, ?, 'ISSUED', 'VND', 50000, 0, 50000, 50000, now(), now(), now(), ?, ?, ?)",
                orderId, "TO-" + suffix, account, passengerId, "seed-" + orderId, userId, userId);
        long lineId = admin().queryForObject("insert into tblTicketOrderLine (TicketOrderId, LineNo, TicketProductId, RiderClassApplied, Quantity, "
                + "UnitPriceVnd, LineAmountVnd, CreatedBy, UpdatedBy) values (?, 1, ?, 'STANDARD', 1, 50000, 50000, ?, ?) returning TicketOrderLineId",
                Long.class, orderId, productId, userId, userId);
        admin().update("insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketOrderLineId, TicketProductId, TransitAccountId, PassengerId, "
                + "RiderClassApplied, PricePaidVnd, Status, PurchasedAt, AllocationStatus, CreatedBy, UpdatedBy) "
                + "values (?, ?, ?, ?, ?, ?, 'STANDARD', 50000, 'ISSUED', now(), 'PENDING', ?, ?)",
                UUID.randomUUID(), "TK-" + suffix, lineId, productId, account, passengerId, userId, userId);
    }
}
