package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UNI-90 (SPECS 4e E2, E6, E7): a rider with a concession application waiting for staff cannot buy a month pass, and the shelf says so.
 * On a real PostgreSQL with a logged-in rider; the application state comes from the stand-in EntitlementService of the support class.
 */
class TicketOrderPendingReviewScenarioTest extends TicketSalesScenarioSupport {

    private void expectBlocked(Wallet w, String... productCodes) throws Exception {
        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), productCodes)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("Hồ sơ đang chờ duyệt (tối đa 03 ngày làm việc), tạm thời chưa thể mua vé tháng."));
        assertThat(orderCount(w.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("TC-01 a pending application and a month pass in the order: 409 ENTITLEMENT_REVIEW_PENDING, no order, a WARN log")
    void monthPassIsRefusedWhilePending() throws Exception {
        Wallet w = pendingRider(0);

        expectBlocked(w, "MULTI_MONTH");

        Long logged = admin().queryForObject(
                "select count(*) from tblSystemLog where ServiceName = 'TicketOrderService' and MethodName = 'createOrder' "
                        + "and LogLevel = 'WARN' and Message like ?", Long.class, "%" + w.userId() + "%pending%");
        assertThat(logged).isPositive();
    }

    @Test
    @DisplayName("TC-02 a pending application and a day pass: the order is placed")
    void dayPassIsAllowedWhilePending() throws Exception {
        Wallet w = pendingRider(0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_DAY").andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-03 a pending application and a week pass: the order is placed")
    void weekPassIsAllowedWhilePending() throws Exception {
        Wallet w = pendingRider(0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_WEEK").andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-04 a month pass and a day pass in one order while pending: the whole order is refused")
    void mixedOrderIsRefusedWhole() throws Exception {
        Wallet w = pendingRider(0);

        expectBlocked(w, "MULTI_MONTH", "MULTI_DAY");
    }

    @Test
    @DisplayName("TC-05 no application at all: the month pass is ordered at the standard price 500,000 VND")
    void monthPassWithoutApplicationIsOrdered() throws Exception {
        Wallet w = rider(false, 0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmountVnd").value(MONTHLY_STANDARD));
    }

    @Test
    @DisplayName("TC-06 and TC-07 once staff approve or reject the application the month pass is not blocked, at the standard price")
    void monthPassOpensWhenTheApplicationIsDecided() throws Exception {
        Wallet w = pendingRider(0);
        expectBlocked(w, "MULTI_MONTH");

        decideApplication(w);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmountVnd").value(MONTHLY_STANDARD));
    }

    @Test
    @Disabled("GAP-01: designed, not built. The code has no way for a rider to withdraw a pending application (UNI-90 SPECS 4e E7).")
    @DisplayName("TC-08 a rider withdraws the pending application, then buys a month pass")
    void monthPassOpensWhenTheApplicationIsWithdrawn() {
    }

    @Test
    @DisplayName("TC-09 a FREE entitlement in force and a pending application: 409 ACTIVE_FREE_ENTITLEMENT_EXISTS keeps coming first")
    void freeCheckComesBeforePendingCheck() throws Exception {
        Wallet w = markPending(freeRider(0));

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Bạn đang được miễn tiền vé nên không cần mua vé. Chỉ cần quẹt thẻ"));
    }

    @Test
    @DisplayName("TC-29 an order with a month pass placed before the application is not paid while it is pending, and is paid once it is decided")
    void orderPlacedBeforeTheApplicationIsNotPaidWhilePending() throws Exception {
        Wallet w = rider(false, 600_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        markPending(w);

        payOrderOverHttp(session, clientKey(), orderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Hồ sơ đang chờ duyệt (tối đa 03 ngày làm việc), tạm thời chưa thể mua vé tháng."));
        decideApplication(w);

        payOrderOverHttp(session, clientKey(), orderId).andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-12 the shelf of a rider with a pending application marks only the month pass as blocked")
    void shelfMarksOnlyTheMonthPass() throws Exception {
        Wallet w = pendingRider(0);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/ticket-products/shelf").cookie(loginAs(w)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].blockedByPendingReview").value(true))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_WEEK')].blockedByPendingReview").value(false))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_DAY')].blockedByPendingReview").value(false));
    }

    @Test
    @DisplayName("TC-13 the shelf of a rider without a pending application blocks nothing")
    void shelfBlocksNothingWithoutPending() throws Exception {
        Wallet w = rider(false, 0);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/ticket-products/shelf").cookie(loginAs(w)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.blockedByPendingReview==true)]").isEmpty());
    }
}
