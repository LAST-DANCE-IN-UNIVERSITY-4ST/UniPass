package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UNI-97 (SPECS 4.16 Q110, Q111, Q113): a rider with a concession application waiting for staff buys every pass at the standard
 * price, a month pass included; only a FREE entitlement in force stops the purchase. This replaces UNI-90 E2, E6, E9.
 * On a real PostgreSQL with a logged-in rider; the application state comes from the stand-in EntitlementService of the support class.
 */
class TicketOrderPendingReviewScenarioTest extends TicketSalesScenarioSupport {

    @Test
    @DisplayName("T-SV1 a pending application and a month pass: the order is placed at the standard price 500,000 VND")
    void monthPassIsOrderedWhilePending() throws Exception {
        Wallet w = pendingRider(0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmountVnd").value(MONTHLY_STANDARD));
        assertThat(orderCount(w.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("T-SV1 a pending application and a day pass: the order is placed")
    void dayPassIsAllowedWhilePending() throws Exception {
        Wallet w = pendingRider(0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_DAY").andExpect(status().isCreated());
    }

    @Test
    @DisplayName("T-SV1 a pending application and a week pass: the order is placed")
    void weekPassIsAllowedWhilePending() throws Exception {
        Wallet w = pendingRider(0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_WEEK").andExpect(status().isCreated());
    }

    @Test
    @DisplayName("T-SV1 a month pass and a day pass in one order while pending: the whole order is placed")
    void mixedOrderIsPlacedWhilePending() throws Exception {
        Wallet w = pendingRider(0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH", "MULTI_DAY").andExpect(status().isCreated());
    }

    @Test
    @DisplayName("T-SV1 no application at all: the month pass is ordered at the standard price 500,000 VND")
    void monthPassWithoutApplicationIsOrdered() throws Exception {
        Wallet w = rider(false, 0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmountVnd").value(MONTHLY_STANDARD));
    }

    @Test
    @DisplayName("T-SV2 an order with a month pass is paid while the application is still pending")
    void orderIsPaidWhilePending() throws Exception {
        Wallet w = rider(false, 600_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        markPending(w);

        payOrderOverHttp(session, clientKey(), orderId).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T-SV3 a FREE entitlement in force and a pending application: 409 ACTIVE_FREE_ENTITLEMENT_EXISTS")
    void freeEntitlementStillStopsThePurchase() throws Exception {
        Wallet w = markPending(freeRider(0));

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Bạn đang được miễn tiền vé nên không cần mua vé. Chỉ cần quẹt thẻ"));
    }

    @Test
    @DisplayName("T-SV4 the shelf of a rider with a pending application has no blocking flag and shows the standard price")
    void shelfHasNoBlockingFlag() throws Exception {
        Wallet w = pendingRider(0);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/ticket-products/shelf").cookie(loginAs(w)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].blockedByPendingReview").isEmpty())
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].appliedRiderClass").value("STANDARD"))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].appliedPriceVnd").value((int) MONTHLY_STANDARD));
    }
}
