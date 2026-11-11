package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.exception.ErrorCode;

/**
 * Journey: mua vé liên thông (ticket-orders) rồi kích hoạt thẻ ảo APP_QR.
 * TC: T1 happy path, T2 thẻ trước vé, T3 thiếu tiền → nạp → mua → kích hoạt, T4 kích hoạt lần 2, T8 PRIORITY.
 */
class TicketThenActivateAppQrScenarioTest extends TicketSalesScenarioSupport {

    private static final String MEDIA = "/api/v1/fare-media";
    private static final String TICKET_NO = "TK-\\d{6}-\\d{7,}";

    @Test
    @DisplayName("T1 buy MULTI_MONTH STANDARD then activate APP_QR then fetch QR")
    void t1_buyThenActivateThenQr() throws Exception {
        Wallet w = rider(false, 600_000);
        Cookie session = loginAs(w);

        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        payOrderOverHttp(session, clientKey(), orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("ISSUED"))
                .andExpect(jsonPath("$.data.tickets.length()").value(1));

        assertThat(storedBalance(w.transitAccountId())).isEqualTo(100_000L);
        List<Map<String, Object>> tickets = ticketRows(orderId);
        assertThat(tickets).hasSize(1);
        assertThat(tickets.get(0))
                .containsEntry("status", "ISSUED")
                .containsEntry("pricepaidvnd", MONTHLY_STANDARD);
        assertThat((String) tickets.get(0).get("ticketno")).matches(TICKET_NO);

        ResultActions activated = activateAppQr(session, w.transitAccountId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mediumType").value("APP_QR"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        UUID cardId = UUID.fromString(body(activated).at("/data/fareMediumId").asText());

        ResultActions qr = getQr(session, cardId).andExpect(status().isOk());
        assertThat(body(qr).at("/data/qrCode").asText()).startsWith("UP1." + cardId + ".");
        assertThat(body(qr).at("/data/expiresAt").asText()).isNotBlank();

        assertThat(activeCardCount(w.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("T2 activate APP_QR first then buy MULTI_DAY — card stays ACTIVE")
    void t2_activateThenBuy() throws Exception {
        Wallet w = rider(false, 100_000);
        Cookie session = loginAs(w);

        ResultActions activated = activateAppQr(session, w.transitAccountId()).andExpect(status().isOk());
        UUID cardId = UUID.fromString(body(activated).at("/data/fareMediumId").asText());

        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_DAY");
        payOrderOverHttp(session, clientKey(), orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("ISSUED"))
                .andExpect(jsonPath("$.data.tickets.length()").value(1));

        assertThat(storedBalance(w.transitAccountId())).isEqualTo(50_000L);
        assertThat(admin().queryForObject(
                        "select Status from tblFareMedium where FareMediumId = ?", String.class, cardId))
                .isEqualTo("ACTIVE");
        getQr(session, cardId).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T3 pay fails on insufficient balance, top-up, replay pay key, then activate")
    void t3_insufficientThenTopUpThenBuyThenActivate() throws Exception {
        Wallet w = rider(false, 100_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        String payKey = clientKey();

        payOrderOverHttp(session, payKey, orderId)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.INSUFFICIENT_BALANCE.getMessage()));
        assertThat(orderRow(orderId)).containsEntry("status", "AWAITING_PAYMENT");
        assertThat(ticketRows(orderId)).isEmpty();

        topUpThroughLedger(w.transitAccountId(), 500_000);

        payOrderOverHttp(session, payKey, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("ISSUED"));
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(100_000L);

        activateAppQr(session, w.transitAccountId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        assertThat(activeCardCount(w.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("T4 second APP_QR activate after buy → ACTIVE_CARD_ALREADY_EXISTS")
    void t4_secondActivateRejected() throws Exception {
        Wallet w = rider(false, 600_000);
        Cookie session = loginAs(w);
        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        payOrderOverHttp(session, clientKey(), orderId).andExpect(status().isOk());

        activateAppQr(session, w.transitAccountId()).andExpect(status().isOk());
        activateAppQr(session, w.transitAccountId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACTIVE_CARD_ALREADY_EXISTS.getMessage()));
        assertThat(activeCardCount(w.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("T8 PRIORITY monthly buy then activate APP_QR")
    void t8_priorityBuyThenActivate() throws Exception {
        Wallet w = rider(true, 600_000);
        Cookie session = loginAs(w);

        UUID orderId = placeOrder(session, w.transitAccountId(), "MULTI_MONTH");
        payOrderOverHttp(session, clientKey(), orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.payment.amountVnd").value(MONTHLY_PRIORITY));

        Map<String, Object> ticket = ticketRows(orderId).get(0);
        assertThat(ticket)
                .containsEntry("status", "ISSUED")
                .containsEntry("pricepaidvnd", MONTHLY_PRIORITY)
                .containsEntry("riderclassapplied", "PRIORITY");
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(350_000L);

        activateAppQr(session, w.transitAccountId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mediumType").value("APP_QR"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    private ResultActions activateAppQr(Cookie session, UUID transitAccountId) throws Exception {
        String token = UUID.randomUUID().toString();
        return mvc.perform(MockMvcRequestBuilders.post(MEDIA + "/app-qr")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"transitAccountId\":\"" + transitAccountId + "\"}")
                .cookie(session)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token));
    }

    private ResultActions getQr(Cookie session, UUID fareMediumId) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(MEDIA + "/" + fareMediumId + "/qr").cookie(session));
    }

    private int activeCardCount(UUID transitAccountId) {
        Integer count = admin().queryForObject(
                "select count(*) from tblFareMedium where TransitAccountId = ? and Status = 'ACTIVE' "
                        + "and MediumType in ('APP_QR','NFC_CARD')",
                Integer.class,
                transitAccountId);
        return count == null ? 0 : count;
    }
}
