package vn.unipass.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.NotificationDispatchService;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.wallet.TicketSalesScenarioSupport;

/**
 * UNI-81 TEST.md scenario cases for the passenger side on a real PostgreSQL: T1, T9, T10, T11, T12, T15, T16, T17, T18, T35, T36, T38.
 * Redis is pointed at a closed port for this class, so every case also proves that a Redis outage does not break a business action (Q13 (2)).
 * Expected figures come from UNI-30 (day pass 50,000, week pass 200,000, a 600,000 balance leaves 350,000) and the direct top-up of UNI-26.
 * Source: .vibe/UNI-81/SPECS.md B4, B7, B15, Q3 A, Q10, Q11, Q12, Q13, Q15, Q29, Q30.
 */
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "spring.data.redis.port=1",
        "spring.data.redis.connect-timeout=300ms",
        "spring.data.redis.timeout=300ms"
})
class NotificationPassengerScenarioTest extends TicketSalesScenarioSupport {

    private static final String API_NOTIFICATIONS = "/api/v1/notifications";
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    NotificationPublisher publisher;

    @Autowired
    NotificationDispatchService dispatchService;

    @Autowired
    PlatformTransactionManager transactionManager;

    // ----------------------------------------------------------------------------------------------- helpers

    private static NotificationEvent walletTopUpFor(UUID passengerId, long amountVnd) {
        return NotificationEvent.forPassenger(NotificationTemplateCode.WALLET_TOPUP, passengerId,
                Map.of("method", "nạp trực tiếp", "paidAt", "14:05 11/11/2026"),
                Map.of("amount", amountVnd, "balance", amountVnd), Map.of("source", "test"));
    }

    private static NotificationEvent identityReviewedFor(UUID passengerId) {
        return NotificationEvent.forPassenger(NotificationTemplateCode.IDENTITY_REVIEWED, passengerId,
                Map.of("result", "duyệt", "idMask", "****1234", "reviewedAt", "14:05 11/11/2026", "reasonLine", "",
                        "nextStep", "Bạn đã có thể nộp hồ sơ ưu đãi trên ứng dụng."),
                Map.of(), Map.of());
    }

    private List<Map<String, Object>> rows(UUID passengerId, String templateCode, String channel) {
        return admin().queryForList("select n.* from tblNotification n join tblNotificationTemplate t on t.NotificationTemplateId = n.NotificationTemplateId "
                + "where n.PassengerId = ? and t.TemplateCode = ? and n.Channel = ? order by n.NotificationId", passengerId, templateCode, channel);
    }

    private int count(UUID passengerId, String templateCode) {
        return admin().queryForObject("select count(*) from tblNotification n join tblNotificationTemplate t "
                + "on t.NotificationTemplateId = n.NotificationTemplateId where n.PassengerId = ? and t.TemplateCode = ?",
                Integer.class, passengerId, templateCode);
    }

    private ResultActionsHolder get(Cookie session, String path) throws Exception {
        return new ResultActionsHolder(mvc.perform(MockMvcRequestBuilders.get(path).cookie(session)).andReturn());
    }

    private MvcResult patchPreference(Cookie session, String channel, String json) throws Exception {
        String token = UUID.randomUUID().toString();
        return mvc.perform(MockMvcRequestBuilders.patch(API_NOTIFICATIONS + "/preferences/" + channel)
                .contentType(MediaType.APPLICATION_JSON).content(json)
                .cookie(new Cookie("XSRF-TOKEN", token), session).header("X-XSRF-TOKEN", token)).andReturn();
    }

    /** A response read back as JSON. */
    private final class ResultActionsHolder {
        private final MvcResult result;

        ResultActionsHolder(MvcResult result) {
            this.result = result;
        }

        int status() {
            return result.getResponse().getStatus();
        }

        JsonNode json() throws Exception {
            return objectMapper.readTree(result.getResponse().getContentAsString());
        }
    }

    // ----------------------------------------------------------------------------------------------- T1

    @Test
    @DisplayName("T1 a notification written inside a business transaction that rolls back leaves no row; a committed one leaves one IN_APP row, SENT (Q3 A, B7)")
    void t1_rolledBackBusinessActionLeavesNoNotification() {
        UUID passengerId = newWallet("ACTIVE").passengerId();
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            publisher.publish(walletTopUpFor(passengerId, 100_000));
            throw new IllegalStateException("the business action failed after the notification was written");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(count(passengerId, "WALLET_TOPUP")).isZero();

        tx.executeWithoutResult(status -> publisher.publish(walletTopUpFor(passengerId, 100_000)));
        List<Map<String, Object>> committed = rows(passengerId, "WALLET_TOPUP", "IN_APP");
        assertThat(committed).hasSize(1);
        assertThat(committed.get(0).get("status")).isEqualTo("SENT");
    }

    // ----------------------------------------------------------------------------------------------- T9, T16

    @Test
    @DisplayName("T9 a direct top-up of 100,000 VND gives one IN_APP WALLET_TOPUP notification with the amount in the title and the balance in the body, and no EMAIL (Q9 A, Q17, Q29)")
    void t9_topUpNotifiesInAppOnly() throws Exception {
        Wallet w = newWallet("ACTIVE");

        topUp(loginAs(w), w.transitAccountId(), 100_000).andExpect(status().isOk());

        List<Map<String, Object>> inApp = rows(w.passengerId(), "WALLET_TOPUP", "IN_APP");
        assertThat(inApp).hasSize(1);
        assertThat(inApp.get(0).get("title")).isEqualTo("Nạp ví thành công: +100.000đ");
        assertThat((String) inApp.get(0).get("body")).contains("nạp trực tiếp").contains("Số dư hiện tại: 100.000đ.");
        assertThat(rows(w.passengerId(), "WALLET_TOPUP", "EMAIL")).isEmpty();
    }

    @Test
    @DisplayName("T16 with Redis unreachable the top-up still succeeds and the notification is kept in PostgreSQL (Q13 (2))")
    void t16_redisOutageDoesNotBreakTheBusinessAction() throws Exception {
        Wallet w = newWallet("ACTIVE");

        topUp(loginAs(w), w.transitAccountId(), 50_000).andExpect(status().isOk());

        assertThat(storedBalance(w.transitAccountId())).isEqualTo(50_000L);
        assertThat(rows(w.passengerId(), "WALLET_TOPUP", "IN_APP")).hasSize(1);
    }

    // ----------------------------------------------------------------------------------------------- T10, T11

    @Test
    @DisplayName("T10 no setting row: both channels; EMAIL off: only IN_APP; quiet hours 22:00-06:00 at 23:00 Vietnam time: EMAIL waits until 06:00 next day, IN_APP is shown at once (Q10 (1), (2))")
    void t10_preferencesAndQuietHours() throws Exception {
        Wallet w = newWallet("ACTIVE");
        clock.set(Instant.parse("2026-11-11T16:00:00Z"));
        Cookie session = loginAs(w);

        publisher.publish(identityReviewedFor(w.passengerId()));
        assertThat(rows(w.passengerId(), "IDENTITY_REVIEWED", "IN_APP")).hasSize(1);
        assertThat(rows(w.passengerId(), "IDENTITY_REVIEWED", "EMAIL")).hasSize(1);
        assertThat(admin().queryForObject("select count(*) from tblNotification where PassengerId = ? and Channel = 'EMAIL' "
                + "and ScheduledAt = timestamptz '2026-11-11T16:00:00Z'", Integer.class, w.passengerId())).isEqualTo(1);

        assertThat(patchPreference(session, "EMAIL", "{\"enabled\":false}").getResponse().getStatus()).isEqualTo(200);
        publisher.publish(identityReviewedFor(w.passengerId()));
        assertThat(rows(w.passengerId(), "IDENTITY_REVIEWED", "IN_APP")).hasSize(2);
        assertThat(rows(w.passengerId(), "IDENTITY_REVIEWED", "EMAIL")).hasSize(1);

        assertThat(patchPreference(session, "EMAIL",
                "{\"enabled\":true,\"quietHoursStart\":\"22:00:00\",\"quietHoursEnd\":\"06:00:00\"}").getResponse().getStatus()).isEqualTo(200);
        publisher.publish(identityReviewedFor(w.passengerId()));
        assertThat(rows(w.passengerId(), "IDENTITY_REVIEWED", "IN_APP")).hasSize(3);
        assertThat(rows(w.passengerId(), "IDENTITY_REVIEWED", "EMAIL")).hasSize(2);
        assertThat(admin().queryForObject("select count(*) from tblNotification where PassengerId = ? and Channel = 'EMAIL' "
                + "and ScheduledAt = timestamptz '2026-11-11T23:00:00Z'", Integer.class, w.passengerId())).isEqualTo(1);
        assertThat(rows(w.passengerId(), "IDENTITY_REVIEWED", "IN_APP").get(2).get("status")).isEqualTo("SENT");
        assertThat(rows(w.passengerId(), "IDENTITY_REVIEWED", "IN_APP").get(2).get("scheduledat")).isNull();
    }

    @Test
    @DisplayName("T11 switching IN_APP off is 422 NOTIFICATION_CHANNEL_NOT_CONFIGURABLE; an account with no passenger profile asking for the settings is 403 (Q10 (3), (4))")
    void t11_inAppCannotBeSwitchedOffAndStaffHaveNoSettings() throws Exception {
        Wallet w = newWallet("ACTIVE");

        MvcResult inApp = patchPreference(loginAs(w), "IN_APP", "{\"enabled\":false}");

        assertThat(inApp.getResponse().getStatus()).isEqualTo(422);
        assertThat(objectMapper.readTree(inApp.getResponse().getContentAsString()).at("/message").asText())
                .isEqualTo(ErrorCode.NOTIFICATION_CHANNEL_NOT_CONFIGURABLE.getMessage());

        UUID userId = UUID.randomUUID();
        String email = "no-profile-" + userId + "@notification.test";
        admin().update("insert into tblUserAccount (UserAccountId, UserType, LoginIdentifier, PasswordHash, Status, CreatedBy, UpdatedBy) "
                + "values (?, 'PASSENGER', ?, (select PasswordHash from tblUserAccount where UserAccountId = ?), 'ACTIVE', ?, ?)",
                userId, email, w.userId(), userId, userId);
        admin().update("insert into tblMfaFactor (MfaFactorId, UserAccountId, FactorType, Destination, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'EMAIL_OTP', ?, ?, ?)", UUID.randomUUID(), userId, email, userId, userId);
        admin().update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, ?, ? from tblRole where RoleCode = 'PASSENGER'", userId, SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);

        ResultActionsHolder noProfile = get(loginAs(email, PASSWORD), API_NOTIFICATIONS + "/preferences");

        assertThat(noProfile.status()).isEqualTo(403);
        assertThat(noProfile.json().at("/message").asText()).isEqualTo(ErrorCode.NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY.getMessage());
    }

    // ----------------------------------------------------------------------------------------------- T12

    @Test
    @DisplayName("T12 the inbox lists only the caller's notifications, counts unread, marks one and all read, and another person's id is 404 (Q15)")
    void t12_inboxIsPrivate() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");
        Cookie sessionA = loginAs(a);
        publisher.publish(walletTopUpFor(a.passengerId(), 10_000));
        publisher.publish(walletTopUpFor(a.passengerId(), 20_000));
        publisher.publish(walletTopUpFor(a.passengerId(), 30_000));
        publisher.publish(walletTopUpFor(b.passengerId(), 99_000));
        long idOfB = ((Number) rows(b.passengerId(), "WALLET_TOPUP", "IN_APP").get(0).get("notificationid")).longValue();

        JsonNode list = get(sessionA, API_NOTIFICATIONS).json();
        assertThat(list.at("/data/totalElements").asInt()).isEqualTo(3);
        assertThat(list.at("/data/items")).hasSize(3);
        assertThat(list.at("/data/items/0/title").asText()).isEqualTo("Nạp ví thành công: +30.000đ");
        assertThat(get(sessionA, API_NOTIFICATIONS + "/unread-count").json().at("/data/unread").asInt()).isEqualTo(3);

        long firstId = list.at("/data/items/0/notificationId").asLong();
        post(sessionA, API_NOTIFICATIONS + "/" + firstId + "/read", null, "{}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("READ"));
        assertThat(get(sessionA, API_NOTIFICATIONS + "/unread-count").json().at("/data/unread").asInt()).isEqualTo(2);
        assertThat(get(sessionA, API_NOTIFICATIONS + "?unreadOnly=true").json().at("/data/totalElements").asInt()).isEqualTo(2);

        post(sessionA, API_NOTIFICATIONS + "/read-all", null, "{}").andExpect(status().isOk()).andExpect(jsonPath("$.data").value(2));
        assertThat(get(sessionA, API_NOTIFICATIONS + "/unread-count").json().at("/data/unread").asInt()).isZero();

        post(sessionA, API_NOTIFICATIONS + "/" + idOfB + "/read", null, "{}").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.NOTIFICATION_NOT_FOUND.getMessage()));
        assertThat(rows(b.passengerId(), "WALLET_TOPUP", "IN_APP").get(0).get("status")).isEqualTo("SENT");
    }

    // ----------------------------------------------------------------------------------------------- T15

    @Test
    @DisplayName("T15 the purge deletes a notification older than 90 days and keeps one of 89 days (11-system-audit NOTIFICATION_RETENTION_DAYS = 90)")
    void t15_purgeKeepsNinetyDays() {
        UUID passengerId = newWallet("ACTIVE").passengerId();
        int templateId = admin().queryForObject("select NotificationTemplateId from tblNotificationTemplate "
                + "where TemplateCode = 'WALLET_TOPUP' and Channel = 'IN_APP'", Integer.class);
        LocalDate today = LocalDate.now(clock.withZone(VIETNAM));
        insertAged(passengerId, templateId, today.minusDays(91), "age 91");
        insertAged(passengerId, templateId, today.minusDays(89), "age 89");

        int removed = dispatchService.purgeExpired();

        assertThat(removed).isGreaterThanOrEqualTo(1);
        assertThat(admin().queryForList("select Title from tblNotification where PassengerId = ?", String.class, passengerId)).containsExactly("age 89");
    }

    private void insertAged(UUID passengerId, int templateId, LocalDate businessDate, String title) {
        admin().update("insert into tblNotification (BusinessDate, NotificationTemplateId, Channel, PassengerId, Title, Body, Status, SentAt) "
                + "values (?, ?, 'IN_APP', ?, ?, 'x', 'SENT', now())", businessDate, templateId, passengerId, title);
    }

    // ----------------------------------------------------------------------------------------------- T17

    @Test
    @DisplayName("T17 a template that lacks a value creates no notification, writes a WARN to tblSystemLog, and the caller is not disturbed (Q11 (2))")
    void t17_missingVariableCreatesNothing() {
        UUID passengerId = newWallet("ACTIVE").passengerId();
        int before = systemLogCount("WARN", "cannot be rendered");
        NotificationEvent withoutNextStep = NotificationEvent.forPassenger(NotificationTemplateCode.IDENTITY_REVIEWED, passengerId,
                Map.of("result", "duyệt", "idMask", "****1234", "reviewedAt", "14:05 11/11/2026", "reasonLine", ""), Map.of(), Map.of());

        publisher.publish(withoutNextStep);

        assertThat(count(passengerId, "IDENTITY_REVIEWED")).isZero();
        assertThat(systemLogCount("WARN", "cannot be rendered")).isEqualTo(before + 1);
    }

    // ----------------------------------------------------------------------------------------------- T18

    @Test
    @DisplayName("T18 the stream is 401 without a login; with a login it is an open event stream that no proxy may compress or buffer (Q14)")
    void t18_streamNeedsLogin() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get(API_NOTIFICATIONS + "/stream")).andExpect(status().isUnauthorized());

        Wallet w = newWallet("ACTIVE");
        MvcResult open = mvc.perform(MockMvcRequestBuilders.get(API_NOTIFICATIONS + "/stream").cookie(loginAs(w)))
                .andExpect(request().asyncStarted()).andReturn();

        assertThat(open.getResponse().getHeader("Cache-Control")).contains("no-cache").contains("no-transform");
        assertThat(open.getResponse().getHeader("X-Accel-Buffering")).isEqualTo("no");
    }

    // ----------------------------------------------------------------------------------------------- T35

    private static CreateTicketOrderRequest orderOf(UUID transitAccountId, String... productCodes) {
        return CreateTicketOrderRequest.builder().transitAccountId(transitAccountId)
                .lines(java.util.Arrays.stream(productCodes)
                        .map(code -> TicketOrderLineRequest.builder().productCode(code).quantity(1).build()).toList()).build();
    }

    private static final PayTicketOrderRequest WALLET = PayTicketOrderRequest.builder().method(PaymentMethod.WALLET).pin(PIN).build();

    @Test
    @DisplayName("T35 paying an order of a day pass and a week pass from a 600,000 balance notifies the buyer: -250,000 in the title, the items, 2 tickets, 350,000 left; a refused payment notifies nobody (UNI-30)")
    void t35_purchaseNotifiesTheBuyer() throws Exception {
        Wallet w = rider(false, 600_000);
        TicketOrderResponse placed = asRider(w, () -> orders.createOrder(orderOf(w.transitAccountId(), "MULTI_DAY", "MULTI_WEEK"), clientKey())).body();

        asRider(w, () -> orders.payOrder(placed.getTicketOrderId(), WALLET, clientKey()));

        List<Map<String, Object>> inApp = rows(w.passengerId(), "TICKET_PURCHASED", "IN_APP");
        assertThat(inApp).hasSize(1);
        assertThat(inApp.get(0).get("title")).isEqualTo("Mua vé thành công: -250.000đ");
        assertThat((String) inApp.get(0).get("body")).contains(placed.getOrderNo()).contains("1 × Vé ngày liên thông, 1 × Vé tuần liên thông")
                .contains("Đã phát hành 2 vé").contains("Số dư còn lại: 350.000đ.");
        assertThat(rows(w.passengerId(), "TICKET_PURCHASED", "EMAIL")).hasSize(1);

        Wallet poor = rider(false, 10_000);
        TicketOrderResponse expensive = asRider(poor, () -> orders.createOrder(orderOf(poor.transitAccountId(), "MULTI_DAY"), clientKey())).body();
        assertThatThrownBy(() -> asRider(poor, () -> orders.payOrder(expensive.getTicketOrderId(), WALLET, clientKey())))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE));
        assertThat(count(poor.passengerId(), "TICKET_PURCHASED")).isZero();
    }

    // ----------------------------------------------------------------------------------------------- T36

    // Inserts the order, one line and an ISSUED ticket directly, as TicketCancelScenarioTest does; the price is what was paid.
    private UUID issuedTicket(Wallet w, long priceVnd) {
        UUID orderId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        String suffix = Long.toString(System.nanoTime(), 36);
        int productId = admin().queryForObject("select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_DAY'", Integer.class);
        admin().update("insert into tblTicketOrder (TicketOrderId, OrderNo, Channel, BuyerTransitAccountId, HolderPassengerId, Status, CurrencyCode, "
                + "SubtotalVnd, DiscountVnd, TotalAmountVnd, PaidAmountVnd, PlacedAt, PaidAt, IssuedAt, IdempotencyKey, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'WEB', ?, ?, 'ISSUED', 'VND', ?, 0, ?, ?, now(), now(), now(), ?, ?, ?)",
                orderId, "TO-" + suffix, w.transitAccountId(), w.passengerId(), priceVnd, priceVnd, priceVnd, "seed-" + orderId, w.userId(), w.userId());
        long lineId = admin().queryForObject("insert into tblTicketOrderLine (TicketOrderId, LineNo, TicketProductId, RiderClassApplied, Quantity, "
                + "UnitPriceVnd, LineAmountVnd, CreatedBy, UpdatedBy) values (?, 1, ?, 'STANDARD', 1, ?, ?, ?, ?) returning TicketOrderLineId",
                Long.class, orderId, productId, priceVnd, priceVnd, w.userId(), w.userId());
        admin().update("insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketOrderLineId, TicketProductId, TransitAccountId, PassengerId, "
                + "RiderClassApplied, PricePaidVnd, Status, PurchasedAt, AllocationStatus, CreatedBy, UpdatedBy) "
                + "values (?, ?, ?, ?, ?, ?, 'STANDARD', ?, 'ISSUED', now(), 'PENDING', ?, ?)",
                ticketId, "TK-" + suffix, lineId, productId, w.transitAccountId(), w.passengerId(), priceVnd, w.userId(), w.userId());
        return ticketId;
    }

    private void cancel(Cookie session, UUID ticketId) throws Exception {
        post(session, "/api/v1/passenger-tickets/" + ticketId + "/cancel", clientKey(), "{}").andExpect(status().isOk());
    }

    @Test
    @DisplayName("T36 cancelling a paid 50,000 ticket notifies the owner with the refund and the balance after (50,000 from an empty wallet); cancelling a free ticket says there is no refund (UNI-75)")
    void t36_cancelNotifiesTheOwner() throws Exception {
        Wallet w = newWallet("ACTIVE");
        UUID paidTicket = issuedTicket(w, DAY_PASS);

        cancel(loginAs(w), paidTicket);

        List<Map<String, Object>> inApp = rows(w.passengerId(), "TICKET_CANCELLED", "IN_APP");
        assertThat(inApp).hasSize(1);
        assertThat(inApp.get(0).get("title")).isEqualTo("Đã hủy vé MULTI_DAY");
        assertThat((String) inApp.get(0).get("body")).contains("Đã hoàn 50.000đ vào ví. Số dư hiện tại: 50.000đ.");
        assertThat(rows(w.passengerId(), "TICKET_CANCELLED", "EMAIL")).hasSize(1);

        UUID freeTicket = issuedTicket(w, 0);
        cancel(loginAs(w), freeTicket);
        assertThat(rows(w.passengerId(), "TICKET_CANCELLED", "IN_APP")).hasSize(2);
        assertThat((String) rows(w.passengerId(), "TICKET_CANCELLED", "IN_APP").get(1).get("body")).contains("Vé miễn phí nên không có khoản hoàn.");
    }

    // ----------------------------------------------------------------------------------------------- T38

    @Test
    @DisplayName("T38 top-up, purchase and cancellation run on the real templates and none of them is dropped for a missing value (no WARN 'cannot be rendered') (Q29)")
    void t38_realFlowsNeverLackAValue() throws Exception {
        int before = systemLogCount("WARN", "cannot be rendered");
        Wallet w = rider(false, 600_000);
        topUp(loginAs(w), w.transitAccountId(), 100_000).andExpect(status().isOk());
        TicketOrderResponse placed = asRider(w, () -> orders.createOrder(orderOf(w.transitAccountId(), "MULTI_DAY"), clientKey())).body();
        asRider(w, () -> orders.payOrder(placed.getTicketOrderId(), WALLET, clientKey()));
        cancel(loginAs(w), issuedTicket(w, DAY_PASS));

        assertThat(count(w.passengerId(), "WALLET_TOPUP")).isEqualTo(1);
        assertThat(count(w.passengerId(), "TICKET_PURCHASED")).isEqualTo(2);
        assertThat(count(w.passengerId(), "TICKET_CANCELLED")).isEqualTo(2);
        assertThat(systemLogCount("WARN", "cannot be rendered")).isEqualTo(before);
    }
}
