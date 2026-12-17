package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-97 TEST.md T-QR1..T-QR3: the virtual card (APP_QR) opens with no balance check. The 8,000 VND minimum is checked at the metro
 * gate, not when the QR is opened. Source: .vibe/UNI-97/SPECS.md §4.15 Q97 (direction A).
 */
class ActivateAppQrWithoutBalanceScenarioTest extends TicketSalesScenarioSupport {

    private ResultActions activateAppQr(Cookie session, UUID transitAccountId) throws Exception {
        String token = UUID.randomUUID().toString();
        return mvc.perform(MockMvcRequestBuilders.post("/api/v1/fare-media/app-qr")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"transitAccountId\":\"" + transitAccountId + "\"}")
                .cookie(session)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token));
    }

    private int activeCardCount(UUID transitAccountId) {
        Integer count = admin().queryForObject(
                "select count(*) from tblFareMedium where TransitAccountId = ? and Status = 'ACTIVE' and MediumType in ('APP_QR','NFC_CARD')",
                Integer.class, transitAccountId);
        return count == null ? 0 : count;
    }

    @Test
    @DisplayName("UNI-97 T-QR1 a rider with a 0 VND balance, no ticket and no FREE entitlement opens the APP_QR: one ACTIVE card")
    void emptyWalletOpensTheQr() throws Exception {
        Wallet w = rider(false, 0);
        Cookie session = loginAs(w);

        activateAppQr(session, w.transitAccountId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mediumType").value("APP_QR"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        assertThat(activeCardCount(w.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-97 T-QR2 a SUSPENDED wallet cannot open the APP_QR, 422 WALLET_NOT_ACTIVE, and no card is written")
    void suspendedWalletIsRefused() throws Exception {
        Wallet w = newWallet("SUSPENDED");
        Cookie session = loginAs(w);

        activateAppQr(session, w.transitAccountId())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_NOT_ACTIVE.getMessage()));

        assertThat(activeCardCount(w.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-97 T-QR3 opening the APP_QR twice is refused 409 ACTIVE_CARD_ALREADY_EXISTS and one card stays ACTIVE")
    void secondOpenIsRefused() throws Exception {
        Wallet w = rider(false, 0);
        Cookie session = loginAs(w);

        activateAppQr(session, w.transitAccountId()).andExpect(status().isOk());
        activateAppQr(session, w.transitAccountId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACTIVE_CARD_ALREADY_EXISTS.getMessage()));

        assertThat(activeCardCount(w.transitAccountId())).isEqualTo(1);
    }
}
