package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.enums.MediumType;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.FareMediumService;

/** UNI-28 TEST.md T16 and T18: the passenger API of the cards on a real PostgreSQL, with a logged-in rider. */
class FareMediumHttpScenarioTest extends WalletScenarioSupport {

    private static final String MEDIA = "/api/v1/fare-media";

    @Autowired
    private FareMediumService media;

    @Test
    @DisplayName("UNI-28 T16 a rider activates, lists, blocks and gets the QR of their own card; another rider gets 403 and sees nothing (1.7, Q2, Q3)")
    void t16_riderManagesOwnCard() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");
        topUpThroughLedger(a.transitAccountId(), 8_000);
        topUpThroughLedger(b.transitAccountId(), 8_000);
        Cookie sessionA = loginAs(a);
        Cookie sessionB = loginAs(b);

        ResultActions activated = send("POST", MEDIA + "/app-qr", sessionA, "{\"transitAccountId\": \"" + a.transitAccountId() + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.mediumType").value("APP_QR"));
        UUID cardId = UUID.fromString(body(activated).at("/data/fareMediumId").asText());
        send("POST", MEDIA + "/app-qr", sessionB, "{\"transitAccountId\": \"" + b.transitAccountId() + "\"}").andExpect(status().isOk());

        send("GET", MEDIA + "/mine", sessionA, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].fareMediumId").value(cardId.toString()));
        ResultActions qr = send("GET", MEDIA + "/" + cardId + "/qr", sessionA, null).andExpect(status().isOk());
        assertThat(body(qr).at("/data/qrCode").asText()).startsWith("UP1." + cardId + ".");
        assertThat(body(qr).at("/data/expiresAt").asText()).isNotBlank();

        send("GET", MEDIA + "/" + cardId + "/qr", sessionB, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
        send("POST", MEDIA + "/" + cardId + "/block", sessionB, "{\"reason\": \"không phải thẻ của tôi\"}").andExpect(status().isForbidden());
        assertThat(admin().queryForObject("select Status from tblFareMedium where FareMediumId = ?", String.class, cardId)).isEqualTo("ACTIVE");

        send("POST", MEDIA + "/" + cardId + "/block", sessionA, "{\"reason\": \"Mất điện thoại\", \"lost\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("BLOCKED"));
        send("GET", MEDIA + "/" + cardId + "/qr", sessionA, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.FARE_MEDIUM_NOT_ACTIVE.getMessage()));
    }

    @Test
    @DisplayName("UNI-28 T18 401 without login; an empty list without a transit account; 404 for a missing card or an NFC card's QR; 403 for another rider's wallet (1.7, D2, D5)")
    void t18_edges() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");
        Wallet noAccount = newWallet("ACTIVE");
        admin().update("delete from tblWalletPin where TransitAccountId = ?", noAccount.transitAccountId());
        admin().update("delete from tblTransitAccount where TransitAccountId = ?", noAccount.transitAccountId());
        FareMediumResponse nfc = media.activateCard(a.transitAccountId(), MediumType.NFC_CARD, "04" + UUID.randomUUID().toString().substring(0, 8));
        Cookie sessionA = loginAs(a);

        send("GET", MEDIA + "/mine", null, null).andExpect(status().isUnauthorized());
        send("POST", MEDIA + "/app-qr", null, "{\"transitAccountId\": \"" + a.transitAccountId() + "\"}").andExpect(status().isUnauthorized());
        send("POST", MEDIA + "/" + nfc.getFareMediumId() + "/block", null, "{\"reason\": \"x\"}").andExpect(status().isUnauthorized());
        send("GET", MEDIA + "/" + nfc.getFareMediumId() + "/qr", null, null).andExpect(status().isUnauthorized());

        send("GET", MEDIA + "/mine", loginAs(noAccount), null).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(0));
        send("GET", MEDIA + "/" + UUID.randomUUID() + "/qr", sessionA, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.FARE_MEDIUM_NOT_FOUND.getMessage()));
        send("GET", MEDIA + "/" + nfc.getFareMediumId() + "/qr", sessionA, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Thẻ này không có mã QR"));
        send("POST", MEDIA + "/app-qr", sessionA, "{\"transitAccountId\": \"" + b.transitAccountId() + "\"}")
                .andExpect(status().isForbidden());
        send("POST", MEDIA + "/" + nfc.getFareMediumId() + "/block", sessionA, "{\"reason\": \"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.BLOCK_REASON_REQUIRED.getMessage()));

        Integer rowsOfB = admin().queryForObject("select count(*) from tblFareMedium where TransitAccountId = ?", Integer.class, b.transitAccountId());
        assertThat(rowsOfB).isZero();
    }

    // One request with the CSRF pair a state-changing call needs; a null session is an anonymous caller.
    private ResultActions send(String method, String path, Cookie session, String json) throws Exception {
        String token = UUID.randomUUID().toString();
        var request = "GET".equals(method) ? MockMvcRequestBuilders.get(path) : MockMvcRequestBuilders.post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json == null ? "{}" : json)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
        return mvc.perform(session == null ? request : request.cookie(session));
    }
}
