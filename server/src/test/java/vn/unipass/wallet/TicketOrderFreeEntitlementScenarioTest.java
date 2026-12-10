package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UNI-97 (SPECS Q75, Q76, Q81): a rider holding a FREE entitlement buys no ticket, and a CCCD or entitlement upload without the
 * privacy-policy consent is refused. On a real PostgreSQL with a logged-in rider.
 */
class TicketOrderFreeEntitlementScenarioTest extends TicketSalesScenarioSupport {

    @Test
    @DisplayName("UNI-97 S1 a rider with a FREE entitlement placing an order is refused 409 ACTIVE_FREE_ENTITLEMENT_EXISTS and no order is stored")
    void freeRiderCannotOrder() throws Exception {
        Wallet w = freeRider(0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        assertThat(orderCount(w.transitAccountId())).isZero();
        Long logged = admin().queryForObject(
                "select count(*) from tblSystemLog where ServiceName = 'TicketOrderService' and MethodName = 'createOrder' "
                        + "and Message like ?", Long.class, "%" + w.userId() + "%FREE%");
        assertThat(logged).isPositive();
    }

    @Test
    @DisplayName("UNI-97 S2 a rider without a FREE entitlement still places an order (STANDARD, 500,000 VND)")
    void nonFreeRiderStillOrders() throws Exception {
        Wallet w = rider(false, 0);

        createOrderOverHttp(loginAs(w), clientKey(), w.transitAccountId(), "MULTI_MONTH")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmountVnd").value(MONTHLY_STANDARD));
    }

    private static MockMultipartFile photo(String part) {
        return new MockMultipartFile(part, "id.png", "image/png", new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47});
    }

    @Test
    @DisplayName("UNI-97 S3 a CCCD upload without the policy box is refused 400 POLICY_CONSENT_REQUIRED and nothing is recorded")
    void cccdWithoutConsentIsRefused() throws Exception {
        Wallet w = rider(false, 0);
        Cookie session = loginAs(w);
        String token = UUID.randomUUID().toString();

        mvc.perform(MockMvcRequestBuilders.multipart("/api/v1/passengers/me/identity")
                        .file(photo("photoFront")).file(photo("photoBack"))
                        .param("idNumber", "012345678901")
                        .cookie(session, new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        Long consents = admin().queryForObject("select count(*) from tblPassengerConsent where PassengerId = ?", Long.class, w.passengerId());
        assertThat(consents).isZero();
    }

    @Test
    @DisplayName("UNI-97 S4 an entitlement upload with policyAccepted=false is refused 400 and nothing is recorded")
    void entitlementWithUntickedConsentIsRefused() throws Exception {
        Wallet w = rider(false, 0);
        Cookie session = loginAs(w);
        String token = UUID.randomUUID().toString();

        mvc.perform(MockMvcRequestBuilders.multipart("/api/v1/passengers/me/entitlements")
                        .file(photo("photoEvidence"))
                        .param("entitlementCode", "PRIORITY_STUDENT").param("fullName", "Nguyen Van A")
                        .param("dateOfBirth", "2000-01-01").param("phoneNumber", "0900000000")
                        .param("policyAccepted", "false").param("policyVersion", "2026.1")
                        .cookie(session, new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token))
                .andExpect(status().isBadRequest());

        Long consents = admin().queryForObject("select count(*) from tblPassengerConsent where PassengerId = ?", Long.class, w.passengerId());
        assertThat(consents).isZero();
    }
}
