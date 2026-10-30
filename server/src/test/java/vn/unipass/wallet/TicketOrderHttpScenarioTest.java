package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.ResultActions;
import vn.unipass.exception.ErrorCode;

/** UNI-30 TEST.md T1 to T4, T7 to T16: the ticket order and payment endpoints on a real PostgreSQL with a logged-in rider. */
class TicketOrderHttpScenarioTest extends TicketSalesScenarioSupport {

    private static final String ORDER_NO = "TO-\\d{6}-\\d{6,}";
    private static final String TICKET_NO = "TK-\\d{6}-\\d{7,}";

    private int priceId(String productCode, String riderClass) {
        return admin().queryForObject("select p.TicketPriceId from tblTicketPrice p join tblTicketProduct t on t.TicketProductId = p.TicketProductId "
                + "where t.ProductCode = ? and p.RiderClass = ?", Integer.class, productCode, riderClass);
    }

    private int productId(String productCode) {
        return admin().queryForObject("select TicketProductId from tblTicketProduct where ProductCode = ?", Integer.class, productCode);
    }

    @Test
    @DisplayName("UNI-30 T1 a priority rider places a monthly order: 250,000 VND fixed on the line, AWAITING_PAYMENT, nothing paid or issued (1.1, 1.2, 1.3, Q3, Q4)")
    void t1_priorityOrderIsPlaced() throws Exception {
        Wallet w = rider(true, 0);
        Cookie session = loginAs(w);

        ResultActions created = createOrderOverHttp(session, clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.totalAmountVnd").value(MONTHLY_PRIORITY));
        UUID orderId = UUID.fromString(body(created).at("/data/ticketOrderId").asText());

        Map<String, Object> order = orderRow(orderId);
        assertThat(order).containsEntry("status", "AWAITING_PAYMENT").containsEntry("channel", "WEB").containsEntry("currencycode", "VND")
                .containsEntry("subtotalvnd", MONTHLY_PRIORITY).containsEntry("discountvnd", 0L)
                .containsEntry("totalamountvnd", MONTHLY_PRIORITY).containsEntry("paidamountvnd", 0L);
        assertThat((String) order.get("orderno")).matches(ORDER_NO);
        assertThat((String) order.get("idempotencykey")).matches("[0-9a-f]{64}");
        List<Map<String, Object>> lines = orderLineRows(orderId);
        assertThat(lines).hasSize(1);
        assertThat(lines.get(0)).containsEntry("lineno", 1).containsEntry("riderclassapplied", "PRIORITY")
                .containsEntry("unitpricevnd", MONTHLY_PRIORITY).containsEntry("lineamountvnd", MONTHLY_PRIORITY)
                .containsEntry("ticketpriceid", priceId("MULTI_MONTH", "PRIORITY")).containsEntry("passengerentitlementid", null);
        assertThat(orderPaymentRows(orderId)).isEmpty();
        assertThat(ticketRows(orderId)).isEmpty();
        assertThat(purchaseLines(w.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-30 T2 a standard rider places a monthly order: STANDARD, 500,000 VND (1.2, 1.3)")
    void t2_standardOrderIsPlaced() throws Exception {
        Wallet w = rider(false, 0);

        ResultActions created = createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH").andExpect(status().isCreated());
        UUID orderId = UUID.fromString(body(created).at("/data/ticketOrderId").asText());

        assertThat(orderLineRows(orderId).get(0)).containsEntry("riderclassapplied", "STANDARD").containsEntry("unitpricevnd", MONTHLY_STANDARD);
        assertThat(orderRow(orderId)).containsEntry("totalamountvnd", MONTHLY_STANDARD);
    }

    @Test
    @DisplayName("UNI-30 T3 paying a priority monthly order takes exactly 250,000 VND, issues the order and one ticket (1.4 to 1.9, UP-SALE-03)")
    void t3_priorityMonthlyPurchase() throws Exception {
        Wallet w = rider(true, 600_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");

        payOrderOverHttp(session, clientKey(), orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("ISSUED"))
                .andExpect(jsonPath("$.data.payment.amountVnd").value(MONTHLY_PRIORITY))
                .andExpect(jsonPath("$.data.tickets.length()").value(1));

        Map<String, Object> payment = orderPaymentRows(orderId).get(0);
        assertThat(payment).containsEntry("purpose", "TICKET_PURCHASE").containsEntry("method", "WALLET").containsEntry("direction", "IN")
                .containsEntry("status", "SUCCEEDED").containsEntry("amountvnd", MONTHLY_PRIORITY).containsEntry("ticketorderid", orderId);
        assertThat(payment.get("ledgerentryid")).isNotNull();
        List<Map<String, Object>> debit = admin().queryForList("select * from tblLedgerEntry where TransitAccountId = ? and EntryType = 'TICKET_PURCHASE'",
                w.transitAccountId());
        assertThat(debit).hasSize(1);
        assertThat(debit.get(0)).containsEntry("direction", "DR").containsEntry("amountvnd", MONTHLY_PRIORITY)
                .containsEntry("ticketorderid", orderId).containsEntry("paymentid", null);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(350_000L);

        Map<String, Object> order = orderRow(orderId);
        assertThat(order).containsEntry("status", "ISSUED").containsEntry("paidamountvnd", MONTHLY_PRIORITY);
        assertThat(order.get("paidat")).isNotNull();
        assertThat(order.get("issuedat")).isNotNull();

        List<Map<String, Object>> tickets = ticketRows(orderId);
        assertThat(tickets).hasSize(1);
        Map<String, Object> ticket = tickets.get(0);
        assertThat(ticket).containsEntry("status", "ISSUED").containsEntry("pricepaidvnd", MONTHLY_PRIORITY)
                .containsEntry("riderclassapplied", "PRIORITY").containsEntry("ticketproductid", productId("MULTI_MONTH"))
                .containsEntry("transitaccountid", w.transitAccountId()).containsEntry("passengerid", w.passengerId())
                .containsEntry("allocationstatus", "PENDING")
                .containsEntry("activatedat", null).containsEntry("validfrom", null).containsEntry("validto", null)
                .containsEntry("allocationwindowstart", null).containsEntry("allocationwindowend", null)
                .containsEntry("faremediumid", null).containsEntry("scoperouteid", null);
        assertThat((String) ticket.get("ticketno")).matches(TICKET_NO);
        assertThat(ticket.get("purchasedat")).isNotNull();
        assertThat(ticket.get("legaldocumentid")).isEqualTo(admin().queryForObject(
                "select LegalDocumentId from tblTicketPrice where TicketPriceId = ?", Integer.class, priceId("MULTI_MONTH", "PRIORITY")));
    }

    @Test
    @DisplayName("UNI-30 T4 a price change after the order does not change the order: 500,000 VND is taken, a new order costs 600,000 (UP-SALE-02)")
    void t4_laterPriceChangeDoesNotTouchTheOrder() throws Exception {
        Wallet old = rider(false, 1_000_000);
        Wallet fresh = rider(false, 0);
        Cookie oldSession = loginAs(old);
        UUID orderId = placeOrder(oldSession, old.transitAccountId(), "MULTI_MONTH");

        changeMonthlyStandardPriceFromToday();
        payOrderOverHttp(oldSession, clientKey(), orderId).andExpect(status().isOk());
        UUID newOrder = placeOrder(loginAs(fresh), fresh.transitAccountId(), "MULTI_MONTH");

        assertThat(orderLineRows(orderId).get(0)).containsEntry("unitpricevnd", MONTHLY_STANDARD);
        assertThat(orderRow(orderId)).containsEntry("totalamountvnd", MONTHLY_STANDARD);
        assertThat(admin().queryForObject("select AmountVnd from tblLedgerEntry where TransitAccountId = ? and EntryType = 'TICKET_PURCHASE'",
                Long.class, old.transitAccountId())).isEqualTo(MONTHLY_STANDARD);
        assertThat(ticketRows(orderId).get(0)).containsEntry("pricepaidvnd", MONTHLY_STANDARD);
        assertThat(orderLineRows(newOrder).get(0)).containsEntry("unitpricevnd", CHANGED_MONTHLY_PRICE);
    }

    @ParameterizedTest(name = "T7 {0}")
    @MethodSource("badOrderBodies")
    @DisplayName("UNI-30 T7 an order outside the limits is refused with 400 and nothing is written (Q5)")
    void t7_limitsAreEnforced(String name, String lines) throws Exception {
        Wallet w = rider(false, 0);
        String json = "{\"transitAccountId\":\"" + w.transitAccountId() + "\",\"lines\":" + lines + "}";

        post(loginAs(w), "/api/v1/ticket-orders", clientKey(), json).andExpect(status().isBadRequest());

        assertThat(orderCount(w.transitAccountId())).isZero();
    }

    static Stream<org.junit.jupiter.params.provider.Arguments> badOrderBodies() {
        String day = "{\"productCode\":\"MULTI_DAY\",\"quantity\":1}";
        String week = "{\"productCode\":\"MULTI_WEEK\",\"quantity\":1}";
        String month = "{\"productCode\":\"MULTI_MONTH\",\"quantity\":1}";
        return Stream.of(
                org.junit.jupiter.params.provider.Arguments.of("quantity 2", "[{\"productCode\":\"MULTI_DAY\",\"quantity\":2}]"),
                org.junit.jupiter.params.provider.Arguments.of("four lines", "[" + day + "," + week + "," + month + ",{\"productCode\":\"X\",\"quantity\":1}]"),
                org.junit.jupiter.params.provider.Arguments.of("two lines of one product", "[" + day + "," + day + "]"),
                org.junit.jupiter.params.provider.Arguments.of("no lines", "[]"),
                org.junit.jupiter.params.provider.Arguments.of("quantity 0", "[{\"productCode\":\"MULTI_DAY\",\"quantity\":0}]"));
    }

    @Test
    @DisplayName("UNI-30 T8 placing the same order twice with one key returns the first order; the same key with other lines is 409 (1.11, UP-SALE-05, Q3)")
    void t8_orderIsIdempotent() throws Exception {
        Wallet w = rider(false, 0);
        Cookie session = loginAs(w);
        String key = clientKey();

        ResultActions first = createOrderOverHttp(session, key, w.transitAccountId(), "MULTI_MONTH").andExpect(status().isCreated());
        ResultActions second = createOrderOverHttp(session, key, w.transitAccountId(), "MULTI_MONTH").andExpect(status().isCreated());

        assertThat(body(second).at("/data/ticketOrderId").asText()).isEqualTo(body(first).at("/data/ticketOrderId").asText());
        assertThat(body(second).at("/data/orderNo").asText()).isEqualTo(body(first).at("/data/orderNo").asText());
        assertThat(orderCount(w.transitAccountId())).isEqualTo(1);
        createOrderOverHttp(session, key, w.transitAccountId(), "MULTI_DAY").andExpect(status().isConflict());
        assertThat(orderCount(w.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-30 T9 paying twice with one key takes the money once and returns the first result (1.11, UP-SALE-05, ticket 'Xong khi')")
    void t9_paymentIsIdempotent() throws Exception {
        Wallet w = rider(true, 600_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        String key = clientKey();

        ResultActions first = payOrderOverHttp(session, key, orderId).andExpect(status().isOk());
        ResultActions second = payOrderOverHttp(session, key, orderId).andExpect(status().isOk());

        assertThat(body(second).at("/data/payment/paymentId").asText()).isEqualTo(body(first).at("/data/payment/paymentId").asText());
        assertThat(body(second).at("/data/tickets/0/passengerTicketId").asText()).isEqualTo(body(first).at("/data/tickets/0/passengerTicketId").asText());
        assertThat(orderPaymentRows(orderId)).hasSize(1);
        assertThat(purchaseLines(w.transitAccountId())).isEqualTo(1);
        assertThat(ticketRows(orderId)).hasSize(1);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(350_000L);
    }

    @Test
    @DisplayName("UNI-30 T10 an order that is already ISSUED cannot be paid again with a new key (1.5, Q2)")
    void t10_issuedOrderIsNotPayable() throws Exception {
        Wallet w = rider(true, 600_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        payOrderOverHttp(session, clientKey(), orderId).andExpect(status().isOk());

        payOrderOverHttp(session, clientKey(), orderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.TICKET_ORDER_NOT_PAYABLE.getMessage()));

        assertThat(orderPaymentRows(orderId)).hasSize(1);
        assertThat(purchaseLines(w.transitAccountId())).isEqualTo(1);
        assertThat(ticketRows(orderId)).hasSize(1);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(350_000L);
    }

    @Test
    @DisplayName("UNI-30 T11 a payment with too little money leaves nothing and the same key works after a top-up (1.4, Q8, UNI-29 Q4 b)")
    void t11_refusedPaymentLeavesNothing() throws Exception {
        Wallet w = rider(false, 100_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        String key = clientKey();

        payOrderOverHttp(session, key, orderId)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.INSUFFICIENT_BALANCE.getMessage()));

        assertThat(orderRow(orderId)).containsEntry("status", "AWAITING_PAYMENT");
        assertThat(orderPaymentRows(orderId)).isEmpty();
        assertThat(ticketRows(orderId)).isEmpty();
        assertThat(purchaseLines(w.transitAccountId())).isZero();
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(100_000L);

        topUpThroughLedger(w.transitAccountId(), 500_000);
        payOrderOverHttp(session, key, orderId).andExpect(status().isOk()).andExpect(jsonPath("$.data.order.status").value("ISSUED"));

        assertThat(purchaseLines(w.transitAccountId())).isEqualTo(1);
        assertThat(ticketRows(orderId)).hasSize(1);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(100_000L);
    }

    @Test
    @DisplayName("UNI-30 T12a another rider cannot place an order on, or pay the order of, someone else's account (1.10)")
    void t12a_ownershipIsChecked() throws Exception {
        Wallet a = rider(false, 600_000);
        Wallet b = rider(false, 600_000);
        UUID orderOfA = placeOrder(loginAs(a), a.transitAccountId(), "MULTI_MONTH");
        Cookie sessionB = loginAs(b);

        createOrderOverHttp(sessionB, clientKey(), a.transitAccountId(), "MULTI_MONTH").andExpect(status().isForbidden());
        payOrderOverHttp(sessionB, clientKey(), orderOfA).andExpect(status().isForbidden());

        assertThat(orderCount(a.transitAccountId())).isEqualTo(1);
        assertThat(orderRow(orderOfA)).containsEntry("status", "AWAITING_PAYMENT");
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(600_000L);
        assertThat(storedBalance(b.transitAccountId())).isEqualTo(600_000L);
    }

    @Test
    @DisplayName("UNI-30 T12b an unknown order is 404, no login is 401, and a rider without TICKET:PURCHASE is 403 (1.10)")
    void t12b_unknownOrderNoLoginNoPermission() throws Exception {
        Wallet w = rider(false, 0);
        Wallet noPermission = newWallet("ACTIVE", false);

        payOrderOverHttp(loginAs(w), clientKey(), UUID.randomUUID())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.TICKET_ORDER_NOT_FOUND.getMessage()));
        createOrderOverHttp(null, clientKey(), w.transitAccountId(), "MULTI_MONTH").andExpect(status().isUnauthorized());
        payOrderOverHttp(null, clientKey(), UUID.randomUUID()).andExpect(status().isUnauthorized());
        createOrderOverHttp(loginAs(noPermission), clientKey(), noPermission.transitAccountId(), "MULTI_MONTH").andExpect(status().isForbidden());

        assertThat(orderCount(w.transitAccountId())).isZero();
        assertThat(orderCount(noPermission.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-30 T13 a suspended account cannot place an order (1.4)")
    void t13_inactiveAccountCannotOrder() throws Exception {
        Wallet w = newWallet("SUSPENDED");

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_NOT_ACTIVE.getMessage()));

        assertThat(orderCount(w.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-30 T14 a method other than WALLET is refused and nothing changes (Q1 a)")
    void t14_onlyWalletIsSupported() throws Exception {
        Wallet w = rider(false, 600_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");

        post(session, "/api/v1/ticket-orders/" + orderId + "/payments", clientKey(), "{\"method\":\"PAYMENT_GATEWAY\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.PAYMENT_METHOD_NOT_SUPPORTED.getMessage()));

        assertThat(orderRow(orderId)).containsEntry("status", "AWAITING_PAYMENT");
        assertThat(orderPaymentRows(orderId)).isEmpty();
        assertThat(ticketRows(orderId)).isEmpty();
        assertThat(purchaseLines(w.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-30 T15 an unknown product code is 404 and no order is written (1.2)")
    void t15_unknownProduct() throws Exception {
        Wallet w = rider(false, 0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "NO_SUCH_PRODUCT")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.TICKET_PRODUCT_NOT_FOUND.getMessage()));

        assertThat(orderCount(w.transitAccountId())).isZero();
    }

    @ParameterizedTest(name = "T16 key of length {0}")
    @MethodSource("badKeys")
    @DisplayName("UNI-30 T16 a missing, empty or 71-character Idempotency-Key is IDEMPOTENCY_KEY_INVALID and no order is written (1.11, Q3)")
    void t16_badKeyIsRefused(String key) throws Exception {
        Wallet w = rider(false, 0);

        createOrderOverHttp(loginAs(w), key, w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.IDEMPOTENCY_KEY_INVALID.getMessage()));

        assertThat(orderCount(w.transitAccountId())).isZero();
    }

    static Stream<String> badKeys() {
        return Stream.of(null, "", "k".repeat(71));
    }
}
