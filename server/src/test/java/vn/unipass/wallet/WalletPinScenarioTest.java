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

/** UNI-75 TEST.md T7 to T15: the wallet PIN endpoints and their effect on top-up, on a real PostgreSQL. */
class WalletPinScenarioTest extends WalletScenarioSupport {

    private static final String PIN_API = "/api/v1/wallets";

    private ResultActions setPin(Cookie session, UUID transitAccountId, String newPin, String currentPin) throws Exception {
        String token = UUID.randomUUID().toString();
        String body = currentPin == null
                ? "{\"newPin\": \"" + newPin + "\"}"
                : "{\"newPin\": \"" + newPin + "\", \"currentPin\": \"" + currentPin + "\"}";
        return mvc.perform(MockMvcRequestBuilders.post(PIN_API + "/" + transitAccountId + "/pin")
                .contentType(MediaType.APPLICATION_JSON).content(body)
                .cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token).cookie(session));
    }

    private ResultActions getPinStatus(Cookie session, UUID transitAccountId) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(PIN_API + "/" + transitAccountId + "/pin").cookie(session));
    }

    // Raw body, for a request shape setPin() cannot build (e.g. a field missing entirely, not just blank).
    private ResultActions setPinRawBody(Cookie session, UUID transitAccountId, String jsonBody) throws Exception {
        String token = UUID.randomUUID().toString();
        return mvc.perform(MockMvcRequestBuilders.post(PIN_API + "/" + transitAccountId + "/pin")
                .contentType(MediaType.APPLICATION_JSON).content(jsonBody)
                .cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token).cookie(session));
    }

    // newWallet() already sets the standard PIN; this removes it, for the "no PIN yet" scenarios.
    private void clearPin(UUID transitAccountId) {
        admin().update("delete from tblWalletPin where TransitAccountId = ?", transitAccountId);
    }

    @Test
    @DisplayName("UNI-75 T7 setting a PIN for the first time needs no currentPin; the status flips to set (Q8)")
    void t7_firstPinSetNeedsNoCurrent() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        clearPin(a.transitAccountId());

        getPinStatus(session, a.transitAccountId()).andExpect(status().isOk()).andExpect(jsonPath("$.data.pinSet").value(false));
        setPin(session, a.transitAccountId(), "246810", null).andExpect(status().isOk()).andExpect(jsonPath("$.data.pinSet").value(true));
        getPinStatus(session, a.transitAccountId()).andExpect(status().isOk()).andExpect(jsonPath("$.data.pinSet").value(true));
    }

    @Test
    @DisplayName("UNI-75 T8 changing an existing PIN with the wrong currentPin is refused: 400 CURRENT_PIN_INCORRECT (Q8)")
    void t8_wrongCurrentPinRefused() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        setPin(session, a.transitAccountId(), "246810", "000000")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.CURRENT_PIN_INCORRECT.getMessage()));
    }

    @Test
    @DisplayName("UNI-75 T9 topping up before any PIN is set is refused: 409 WALLET_PIN_NOT_SET, nothing written (Q8, Q9)")
    void t9_topUpWithoutPinSetRefused() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        clearPin(a.transitAccountId());

        topUp(session, a.transitAccountId(), topUpBody(10000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_PIN_NOT_SET.getMessage()));
        assertThat(storedBalance(a.transitAccountId())).isNull();
    }

    @Test
    @DisplayName("UNI-75 T10 a wrong PIN on top-up is refused: 400 WALLET_PIN_INCORRECT, nothing written (Q8)")
    void t10_wrongPinOnTopUpRefused() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        topUp(session, a.transitAccountId(), "{\"amountVnd\": 10000, \"pin\": \"000000\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_PIN_INCORRECT.getMessage()));
        assertThat(storedBalance(a.transitAccountId())).isNull();
    }

    @Test
    @DisplayName("UNI-75 T11 5 consecutive wrong PINs lock the wallet: the 6th attempt is refused even with the correct PIN (Q8)")
    void t11_fiveWrongPinsLockTheWallet() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        for (int i = 0; i < 5; i++) {
            topUp(session, a.transitAccountId(), "{\"amountVnd\": 10000, \"pin\": \"000000\"}").andExpect(status().isBadRequest());
        }
        topUp(session, a.transitAccountId(), topUpBody(10000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_PIN_LOCKED.getMessage()));
        assertThat(storedBalance(a.transitAccountId())).isNull();
    }

    @Test
    @DisplayName("UNI-75 T12 topping up with the correct PIN succeeds and resets any earlier failed attempts (Q8, Q9)")
    void t12_correctPinSucceedsAndResetsFailedAttempts() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        topUp(session, a.transitAccountId(), "{\"amountVnd\": 10000, \"pin\": \"000000\"}").andExpect(status().isBadRequest());
        topUp(session, a.transitAccountId(), topUpBody(10000)).andExpect(status().isOk());

        assertThat(storedBalance(a.transitAccountId())).isEqualTo(10000L);
        assertThat(admin().queryForObject("select FailedAttempts from tblWalletPin where TransitAccountId = ?",
                Integer.class, a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-75 T18 a top-up with no pin field at all is a 400 PIN_FORMAT_INVALID, not a 500 (REVIEW.md round 1 R1: "
            + "@Pattern alone lets null through, and BCryptPasswordEncoder throws IllegalArgumentException on a null raw password)")
    void t13_missingPinOnTopUpRejectedAsBadRequest() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        topUp(session, a.transitAccountId(), "{\"amountVnd\": 10000}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.PIN_FORMAT_INVALID.getMessage()));
        assertThat(storedBalance(a.transitAccountId())).isNull();
    }

    @Test
    @DisplayName("UNI-75 T19 setting a PIN with no newPin field at all is a 400 PIN_FORMAT_INVALID, not a 500 (REVIEW.md round 1 R1)")
    void t14_missingNewPinOnSetRejectedAsBadRequest() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        setPinRawBody(session, a.transitAccountId(), "{\"currentPin\": \"" + PIN + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.PIN_FORMAT_INVALID.getMessage()));
    }
}
