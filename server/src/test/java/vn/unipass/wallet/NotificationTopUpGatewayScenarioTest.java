package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.service.ZaloPayGatewayClient.QueryResult;

/**
 * UNI-81 TEST.md T9 (gateway path) and T37: what the wallet owner reads when a ZaloPay top-up is credited, refused by the gateway,
 * or left unpaid until it expires. The ZaloPay stand-in and the properties are those of ZaloPayTopUpScenarioTest.
 * Source: .vibe/UNI-81/SPECS.md Q5, Q17, Q29, Q30; .vibe/UNI-79 (gateway top-up).
 */
@Import(ZaloPayTopUpScenarioTest.GatewayBeans.class)
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.payment.direct-top-up-enabled=false",
        "unipass.zalopay.enabled=true",
        "unipass.zalopay.app-id=553",
        "unipass.zalopay.key1=test-key1-not-real",
        "unipass.zalopay.key2=test-key2-not-real",
        "unipass.zalopay.create-url=https://sb-openapi.zalopay.vn/v2/create",
        "unipass.zalopay.query-url=https://sb-openapi.zalopay.vn/v2/query",
        "unipass.zalopay.redirect-url=http://localhost:3000/wallet/topup-result",
        "unipass.zalopay.callback-url=http://localhost:8080/api/v1/payments/zalopay/callback",
        "unipass.zalopay.expire-minutes=15",
        "spring.data.redis.port=1",
        "spring.data.redis.connect-timeout=300ms",
        "spring.data.redis.timeout=300ms"
})
class NotificationTopUpGatewayScenarioTest extends WalletScenarioSupport {

    private static final String KEY2 = "test-key2-not-real";

    @Autowired
    FakeZaloPayGatewayClient gateway;

    @BeforeEach
    void resetGateway() {
        gateway.next = QueryResult.unavailable();
    }

    // HMAC-SHA256 of the raw callback data with key2, written out here as ZaloPayTopUpScenarioTest does.
    private static String mac(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(KEY2.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        StringBuilder hex = new StringBuilder();
        for (byte b : mac.doFinal(data.getBytes(StandardCharsets.UTF_8))) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    private String createRequest(Cookie session, UUID account, long amountVnd) throws Exception {
        String token = UUID.randomUUID().toString();
        ResultActions result = mvc.perform(MockMvcRequestBuilders.post(API + "/" + account + "/top-up-requests")
                        .contentType(MediaType.APPLICATION_JSON).content(topUpBody(amountVnd))
                        .cookie(new Cookie("XSRF-TOKEN", token), session).header("X-XSRF-TOKEN", token)
                        .header("Idempotency-Key", UUID.randomUUID().toString()))
                .andExpect(status().isOk());
        return body(result).at("/data/paymentId").asText();
    }

    private List<Map<String, Object>> failedNotices(UUID passengerId) {
        return admin().queryForList("select n.* from tblNotification n join tblNotificationTemplate t on t.NotificationTemplateId = n.NotificationTemplateId "
                + "where n.PassengerId = ? and t.TemplateCode = 'WALLET_TOPUP_FAILED' and n.Channel = ? order by n.NotificationId", passengerId, "IN_APP");
    }

    @Test
    @DisplayName("T9 a signed ZaloPay callback of 100,000 credits the wallet and tells the owner: +100.000đ in the title, 'qua ZaloPay', balance 100.000đ, in the app only (Q9 A, Q17)")
    void t9_gatewayCallbackNotifiesTheOwner() throws Exception {
        Wallet w = newWallet("ACTIVE");
        createRequest(loginAs(w), w.transitAccountId(), 100_000);
        gateway.next = new QueryResult(1, 100_000L);
        String data = "{\"app_id\":553,\"app_trans_id\":\"" + gateway.lastAppTransId + "\",\"amount\":100000}";
        String callback = "{\"data\":\"" + data.replace("\"", "\\\"") + "\",\"mac\":\"" + mac(data) + "\",\"type\":1}";

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/payments/zalopay/callback").contentType(MediaType.APPLICATION_JSON).content(callback))
                .andExpect(status().isOk()).andExpect(jsonPath("$.return_code").value(1));

        List<Map<String, Object>> inApp = admin().queryForList("select n.* from tblNotification n join tblNotificationTemplate t "
                + "on t.NotificationTemplateId = n.NotificationTemplateId where n.PassengerId = ? and t.TemplateCode = 'WALLET_TOPUP' "
                + "and n.Channel = 'IN_APP'", w.passengerId());
        assertThat(inApp).hasSize(1);
        assertThat(inApp.get(0).get("title")).isEqualTo("Nạp ví thành công: +100.000đ");
        assertThat((String) inApp.get(0).get("body")).contains("qua ZaloPay").contains("Số dư hiện tại: 100.000đ.");
        assertThat(admin().queryForObject("select count(*) from tblNotification n join tblNotificationTemplate t "
                + "on t.NotificationTemplateId = n.NotificationTemplateId where n.PassengerId = ? and t.TemplateCode = 'WALLET_TOPUP' "
                + "and n.Channel = 'EMAIL'", Integer.class, w.passengerId())).isZero();
    }

    @Test
    @DisplayName("T37 a gateway answer 'failed' ends the request and tells the owner the gateway refused it, that the wallet is unchanged, and that a later confirmation still credits (Q30)")
    void t37_gatewayRefusalNotifiesTheOwner() throws Exception {
        Wallet w = newWallet("ACTIVE");
        createRequest(loginAs(w), w.transitAccountId(), 100_000);
        gateway.next = new QueryResult(2, 100_000L);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", gateway.lastAppTransId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("FAILED"));

        List<Map<String, Object>> inApp = failedNotices(w.passengerId());
        assertThat(inApp).hasSize(1);
        assertThat(inApp.get(0).get("title")).isEqualTo("Nạp ví không thành công: 100.000đ");
        assertThat((String) inApp.get(0).get("body")).contains("ZaloPay báo giao dịch không thành công")
                .contains("Ví của bạn chưa bị trừ hay cộng tiền").contains("hệ thống vẫn cộng vào ví khi nhận được xác nhận");
        assertThat(admin().queryForObject("select count(*) from tblNotification n join tblNotificationTemplate t "
                + "on t.NotificationTemplateId = n.NotificationTemplateId where n.PassengerId = ? and t.TemplateCode = 'WALLET_TOPUP_FAILED' "
                + "and n.Channel = 'EMAIL'", Integer.class, w.passengerId())).isEqualTo(1);
        assertThat(admin().queryForObject("select coalesce(sum(BalanceVnd), 0) from tblAccountBalance where TransitAccountId = ?",
                Long.class, w.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("T37 a request still processing at 5 minutes tells nobody; the same request unpaid at 16 minutes ends FAILED and the owner reads that it expired after 15 minutes (Q30)")
    void t37_expiryNotifiesTheOwnerOnlyWhenItExpires() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        String paymentId = createRequest(session, w.transitAccountId(), 100_000);
        gateway.next = new QueryResult(3, 100_000L);
        String statusUrl = API + "/" + w.transitAccountId() + "/top-up-requests/" + paymentId;

        clock.advance(Duration.ofMinutes(5));
        mvc.perform(MockMvcRequestBuilders.get(statusUrl).cookie(session)).andExpect(jsonPath("$.data.status").value("PENDING"));
        assertThat(failedNotices(w.passengerId())).isEmpty();

        clock.advance(Duration.ofMinutes(11));
        mvc.perform(MockMvcRequestBuilders.get(statusUrl).cookie(session)).andExpect(jsonPath("$.data.status").value("FAILED"));

        List<Map<String, Object>> inApp = failedNotices(w.passengerId());
        assertThat(inApp).hasSize(1);
        assertThat((String) inApp.get(0).get("body")).contains("đơn nạp đã hết hạn sau 15 phút mà chưa được thanh toán");
        // asking again does not tell the owner a second time: the request is already closed
        mvc.perform(MockMvcRequestBuilders.get(statusUrl).cookie(session)).andExpect(jsonPath("$.data.status").value("FAILED"));
        assertThat(failedNotices(w.passengerId())).hasSize(1);
    }
}
