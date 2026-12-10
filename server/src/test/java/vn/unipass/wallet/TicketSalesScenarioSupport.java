package vn.unipass.wallet;

import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.enums.UserType;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.EntitlementService;
import vn.unipass.service.TicketOrderService;

/**
 * Base of the UNI-30 scenario tests, on the wallet database. Module Đo is not connected, so a stand-in {@link EntitlementService}
 * confirms the passengers a test lists (UNI-30 Q4, as in UNI-25). Prices are put back before each test, because a test may change them.
 */
@Import(TicketSalesScenarioSupport.SalesBeans.class)
public abstract class TicketSalesScenarioSupport extends WalletScenarioSupport {

    // Vé tháng ưu tiên and phổ thông (docs/specs/architecture/02-cong-nghe-va-demo.md §3).
    protected static final long MONTHLY_PRIORITY = 250_000;
    protected static final long MONTHLY_STANDARD = 500_000;
    protected static final long DAY_PASS = 50_000;
    protected static final long WEEK_PASS = 200_000;
    // The price a test adds for a price change; the reset switches it off.
    protected static final long CHANGED_MONTHLY_PRICE = 600_000;

    private static final Set<UUID> PRIORITY_PASSENGERS = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> FREE_PASSENGERS = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> PENDING_PASSENGERS = ConcurrentHashMap.newKeySet();

    @TestConfiguration
    static class SalesBeans {

        // The stand-in for module Đo (03-giao-dien-module.md §3): confirms only the passengers a test has listed.
        // @Primary so ObjectProvider<EntitlementService> does not see entitlementServiceImpl + fake together.
        @Bean
        @Primary
        EntitlementService fakeEntitlementService() {
            return new EntitlementService() {
                @Override
                public boolean hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate) {
                    return PRIORITY_PASSENGERS.contains(passengerId);
                }

                // A rider with a FREE entitlement in force buys no ticket (UNI-97).
                @Override
                public boolean hasValidFreeEntitlement(UUID passengerId, LocalDate onDate) {
                    return FREE_PASSENGERS.contains(passengerId);
                }

                // A rider with a concession application waiting for staff cannot buy a month pass (UNI-90 SPECS 4e).
                @Override
                public boolean hasPendingApplication(UUID passengerId) {
                    return PENDING_PASSENGERS.contains(passengerId);
                }
            };
        }
    }

    @Autowired
    protected TicketOrderService orders;

    // Puts the seeded prices and products back, so tests do not depend on each other.
    @BeforeEach
    void resetTicketPrices() {
        // A price a test added may already be on an order line, so it is switched off (empty range), not deleted.
        admin().update("update tblTicketPrice set ValidDuring = 'empty'::daterange where PriceVnd = " + CHANGED_MONTHLY_PRICE);
        admin().update("update tblTicketPrice set ValidDuring = daterange(date '2025-06-27', null) where PriceVnd <> " + CHANGED_MONTHLY_PRICE);
        admin().update("update tblTicketProduct set IsActive = true");
    }

    // ----- fixtures -----

    // A passenger with an active account holding the balance; the stand-in confirms them as priority when asked.
    protected Wallet rider(boolean priority, long balanceVnd) {
        Wallet wallet = newWallet("ACTIVE");
        if (priority) {
            PRIORITY_PASSENGERS.add(wallet.passengerId());
        }
        if (balanceVnd > 0) {
            topUpThroughLedger(wallet.transitAccountId(), balanceVnd);
        }
        return wallet;
    }

    // A passenger with an active account whom the stand-in confirms as holding a FREE entitlement (UNI-97).
    protected Wallet freeRider(long balanceVnd) {
        Wallet wallet = rider(false, balanceVnd);
        FREE_PASSENGERS.add(wallet.passengerId());
        return wallet;
    }

    // A passenger with an active account whose concession application is waiting for staff (UNI-90 SPECS 4e).
    protected Wallet pendingRider(long balanceVnd) {
        return markPending(rider(false, balanceVnd));
    }

    // Marks a rider already set up (for example a FREE rider) as also having an application waiting for staff.
    protected Wallet markPending(Wallet wallet) {
        PENDING_PASSENGERS.add(wallet.passengerId());
        return wallet;
    }

    // Staff approved or rejected the application: the rider has no pending application any more.
    protected void decideApplication(Wallet wallet) {
        PENDING_PASSENGERS.remove(wallet.passengerId());
    }

    protected static String clientKey() {
        return "k-" + UUID.randomUUID();
    }

    protected static String createBody(UUID transitAccountId, String... productCodes) {
        StringBuilder lines = new StringBuilder();
        for (String code : productCodes) {
            lines.append(lines.isEmpty() ? "" : ",").append("{\"productCode\":\"").append(code).append("\",\"quantity\":1}");
        }
        return "{\"transitAccountId\":\"" + transitAccountId + "\",\"lines\":[" + lines + "]}";
    }

    // Changes the monthly STANDARD price from today: the old price ends today and 600,000 starts today (srs-04 UP-FARE-06).
    protected void changeMonthlyStandardPriceFromToday() {
        // The day the service itself prices on: the test clock, not the machine clock.
        String today = LocalDate.now(clock).toString();
        admin().update("update tblTicketPrice set ValidDuring = daterange(date '2025-06-27', ?::date) "
                + "where RiderClass = 'STANDARD' and TicketProductId = "
                + "(select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_MONTH')", today);
        admin().update("insert into tblTicketPrice (TicketProductId, RiderClass, PriceVnd, ValidDuring, LegalDocumentId, CreatedBy, UpdatedBy) "
                + "select TicketProductId, 'STANDARD', " + CHANGED_MONTHLY_PRICE + ", daterange(?::date, null), LegalDocumentId, ?::uuid, ?::uuid "
                + "from tblTicketPrice where RiderClass = 'STANDARD' and PriceVnd = " + MONTHLY_STANDARD + " and TicketProductId = "
                + "(select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_MONTH')",
                today, SYSTEM_ID.toString(), SYSTEM_ID.toString());
    }

    // ----- requests -----

    // A POST with the CSRF token and, when given, an Idempotency-Key.
    protected ResultActions post(Cookie session, String path, String idempotencyKey, String json) throws Exception {
        String token = UUID.randomUUID().toString();
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(HttpMethod.POST, path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
        if (idempotencyKey != null) {
            request.header("Idempotency-Key", idempotencyKey);
        }
        return mvc.perform(session == null ? request : request.cookie(session));
    }

    protected ResultActions createOrderOverHttp(Cookie session, String idempotencyKey, UUID transitAccountId, String... productCodes) throws Exception {
        return post(session, "/api/v1/ticket-orders", idempotencyKey, createBody(transitAccountId, productCodes));
    }

    protected ResultActions payOrderOverHttp(Cookie session, String idempotencyKey, UUID ticketOrderId) throws Exception {
        return post(session, "/api/v1/ticket-orders/" + ticketOrderId + "/payments", idempotencyKey, "{\"method\":\"WALLET\",\"pin\":\"" + PIN + "\"}");
    }

    // Places an order over HTTP and returns its id.
    protected UUID placeOrder(Cookie session, UUID transitAccountId, String... productCodes) throws Exception {
        ResultActions created = createOrderOverHttp(session, clientKey(), transitAccountId, productCodes);
        return UUID.fromString(body(created).at("/data/ticketOrderId").asText());
    }

    // Runs the call as the logged-in rider, for tests that call the service without HTTP. The security context is cleared afterwards.
    protected <T> T asRider(Wallet wallet, Callable<T> call) throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new AuthenticatedUser(wallet.userId(), UserType.PASSENGER), null, List.of()));
        try {
            return call.call();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    // ----- reads of the stored state -----

    protected Map<String, Object> orderRow(UUID ticketOrderId) {
        return admin().queryForMap("select * from tblTicketOrder where TicketOrderId = ?", ticketOrderId);
    }

    protected List<Map<String, Object>> orderLineRows(UUID ticketOrderId) {
        return admin().queryForList("select * from tblTicketOrderLine where TicketOrderId = ? order by LineNo", ticketOrderId);
    }

    protected List<Map<String, Object>> ticketRows(UUID ticketOrderId) {
        return admin().queryForList("select t.* from tblPassengerTicket t join tblTicketOrderLine l on l.TicketOrderLineId = t.TicketOrderLineId "
                + "where l.TicketOrderId = ? order by t.TicketNo", ticketOrderId);
    }

    protected List<Map<String, Object>> orderPaymentRows(UUID ticketOrderId) {
        return admin().queryForList("select * from tblPayment where TicketOrderId = ?", ticketOrderId);
    }

    protected long orderCount(UUID transitAccountId) {
        return admin().queryForObject("select count(*) from tblTicketOrder where BuyerTransitAccountId = ?", Long.class, transitAccountId);
    }

    protected long purchaseLines(UUID transitAccountId) {
        return admin().queryForObject("select count(*) from tblLedgerEntry where TransitAccountId = ? and EntryType = 'TICKET_PURCHASE'",
                Long.class, transitAccountId);
    }
}
