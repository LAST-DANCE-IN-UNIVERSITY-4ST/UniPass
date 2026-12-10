package vn.unipass.wallet;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UNI-97 TEST.md T-SH1, T-SH2: GET /ticket-products/shelf for the signed-in rider. Prices are the seeded catalog prices
 * (day 50,000; week 200,000; month 500,000 standard and 250,000 priority), see TicketSalesScenarioSupport. Source: SPECS §4.15 C11, C13.
 */
class TicketShelfScenarioTest extends TicketSalesScenarioSupport {

    private static final String SHELF = "/api/v1/ticket-products/shelf";

    @Test
    @DisplayName("UNI-97 T-SH1 a standard rider gets one row per time pass with the standard price applied, and the month pass shows its priority price")
    void standardRiderSeesOneRowPerProduct() throws Exception {
        Wallet w = rider(false, 0);
        Cookie session = loginAs(w);

        mvc.perform(MockMvcRequestBuilders.get(SHELF).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_DAY')].appliedPriceVnd").value((int) DAY_PASS))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_WEEK')].appliedPriceVnd").value((int) WEEK_PASS))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].standardPriceVnd").value((int) MONTHLY_STANDARD))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].priorityPriceVnd").value((int) MONTHLY_PRIORITY))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].appliedRiderClass").value("STANDARD"))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].appliedPriceVnd").value((int) MONTHLY_STANDARD));
    }

    @Test
    @DisplayName("UNI-97 T-SH1 (priority rider) a priority rider pays the priority price on the month pass and the standard price on the day pass")
    void priorityRiderSeesPriorityMonthPrice() throws Exception {
        Wallet w = rider(true, 0);
        Cookie session = loginAs(w);

        mvc.perform(MockMvcRequestBuilders.get(SHELF).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].appliedRiderClass").value("PRIORITY"))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_MONTH')].appliedPriceVnd").value((int) MONTHLY_PRIORITY))
                .andExpect(jsonPath("$.data[?(@.productCode=='MULTI_DAY')].appliedPriceVnd").value((int) DAY_PASS));
    }

    @Test
    @DisplayName("UNI-97 T-SH2 a session without TICKET:PURCHASE (the PASSENGER role is missing) gets 403")
    void callerWithoutPurchasePermissionIsRefused() throws Exception {
        Wallet w = newWallet("ACTIVE", false);
        Cookie session = loginAs(w);

        mvc.perform(MockMvcRequestBuilders.get(SHELF).cookie(session))
                .andExpect(status().isForbidden());
    }
}
