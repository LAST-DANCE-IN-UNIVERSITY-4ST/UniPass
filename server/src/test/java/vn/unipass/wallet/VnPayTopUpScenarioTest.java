package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.service.VnPayGatewayClient.QueryResult;

/**
 * UNI-79 TEST.md T1 to T14: a wallet top-up through the VNPay gateway on a real PostgreSQL. The VNPay signature is computed
 * here with the JDK directly, so the test does not rely on VnPaySigner to judge VnPaySigner. QueryDr is a fake.
 * Expected amounts come from the TEST.md rows: 100,000 VND is vnp_Amount 10000000 (VNPay multiplies by 100).
 */
@Import(VnPayTopUpScenarioTest.GatewayBeans.class)
@TestPropertySource(properties = {
        "unipass.payment.direct-top-up-enabled=false",
        "unipass.vnpay.enabled=true",
        "unipass.vnpay.tmn-code=TESTTMN",
        "unipass.vnpay.hash-secret=test-secret-not-real"
})
class VnPayTopUpScenarioTest extends WalletScenarioSupport {

    private static final String SECRET = "test-secret-not-real";

    @TestConfiguration
    static class GatewayBeans {
        @Bean
        @Primary
        FakeVnPayGatewayClient fakeVnPayGatewayClient() {
            return new FakeVnPayGatewayClient();
        }
    }

    @Autowired
    FakeVnPayGatewayClient gateway;

    @BeforeEach
    void resetGateway() {
        gateway.next = QueryResult.unavailable();
    }

    // The gateway's own signing rule, written out independently: sorted name=encodedValue pairs, HMAC-SHA512, lower hex.
    private static String sign(Map<String, String> params) throws Exception {
        StringBuilder data = new StringBuilder();
        for (Map.Entry<String, String> e : new TreeMap<>(params).entrySet()) {
            if (e.getValue() == null || e.getValue().isEmpty()) {
                continue;
            }
            if (data.length() > 0) {
                data.append('&');
            }
            data.append(e.getKey()).append('=').append(URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII));
        }
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
        StringBuilder hex = new StringBuilder();
        for (byte b : mac.doFinal(data.toString().getBytes(StandardCharsets.UTF_8))) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    private ResultActions requestTopUp(Cookie session, UUID account, String body, String key) throws Exception {
        String token = UUID.randomUUID().toString();
        var request = MockMvcRequestBuilders.post(API + "/" + account + "/top-up-requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .cookie(new Cookie("XSRF-TOKEN", token), session)
                .header("X-XSRF-TOKEN", token);
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return mvc.perform(request);
    }

    private record Created(String paymentId, String txnRef, String paymentUrl) {}

    private Created create(Cookie session, UUID account, long amountVnd) throws Exception {
        ResultActions result = requestTopUp(session, account, topUpBody(amountVnd), UUID.randomUUID().toString())
                .andExpect(status().isOk());
        String paymentId = body(result).at("/data/paymentId").asText();
        String url = body(result).at("/data/paymentUrl").asText();
        String txnRef = null;
        for (String pair : URI.create(url).getRawQuery().split("&")) {
            if (pair.startsWith("vnp_TxnRef=")) {
                txnRef = pair.substring("vnp_TxnRef=".length());
            }
        }
        return new Created(paymentId, txnRef, url);
    }

    private Map<String, String> callback(Created c, long vnpAmount, String responseCode, String transactionStatus) throws Exception {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_TxnRef", c.txnRef());
        params.put("vnp_Amount", Long.toString(vnpAmount));
        params.put("vnp_ResponseCode", responseCode);
        params.put("vnp_TransactionStatus", transactionStatus);
        params.put("vnp_TmnCode", "TESTTMN");
        params.put("vnp_SecureHash", sign(params));
        return params;
    }

    private ResultActions get(String path, Map<String, String> params) throws Exception {
        var request = MockMvcRequestBuilders.get(path);
        params.forEach(request::param);
        return mvc.perform(request);
    }

    private ResultActions ipn(Map<String, String> params) throws Exception {
        return get("/api/v1/payments/vnpay/ipn", params);
    }

    private long balanceOf(UUID account) {
        List<Long> rows = admin().queryForList("select BalanceVnd from tblAccountBalance where TransitAccountId = ?", Long.class, account);
        return rows.isEmpty() ? 0L : rows.get(0);
    }

    private String paymentStatus(String paymentId) {
        return admin().queryForObject("select Status from tblPayment where PaymentId = ?", String.class, UUID.fromString(paymentId));
    }

    private int topUpLines(UUID account) {
        return admin().queryForObject("select count(*) from tblLedgerEntry where TransitAccountId = ? and EntryType = 'TOPUP'", Integer.class, account);
    }

    @Test
    @DisplayName("UNI-79 T1 a request for 100,000 VND is PENDING, carries vnp_Amount 10000000, and does not touch the balance")
    void t1_requestIsPendingAndNothingIsCredited() throws Exception {
        Wallet a = newWallet("ACTIVE");

        Created c = create(loginAs(a), a.transitAccountId(), 100_000);

        assertThat(paymentStatus(c.paymentId())).isEqualTo("PENDING");
        Map<String, Object> row = admin().queryForMap("select * from tblPayment where PaymentId = ?", UUID.fromString(c.paymentId()));
        assertThat(row.get("method")).isEqualTo("PAYMENT_GATEWAY");
        assertThat(row.get("providercode")).isEqualTo("VNPAY");
        assertThat(row.get("purpose")).isEqualTo("WALLET_TOPUP");
        assertThat(c.paymentUrl()).contains("vnp_Amount=10000000");
        assertThat(balanceOf(a.transitAccountId())).isZero();
        assertThat(topUpLines(a.transitAccountId())).isZero();
    }

    @ParameterizedTest(name = "UNI-79 T2 amount {0} is refused")
    @ValueSource(longs = {9_000, 10_500, 20_000_001})
    void t2_amountOutsideTheRulesIsRefused(long amount) throws Exception {
        Wallet a = newWallet("ACTIVE");

        requestTopUp(loginAs(a), a.transitAccountId(), topUpBody(amount), UUID.randomUUID().toString())
                .andExpect(status().isBadRequest());

        assertThat(admin().queryForObject("select count(*) from tblPayment where TransitAccountId = ?", Integer.class, a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T3 a wrong PIN is refused with WALLET_PIN_INCORRECT and no payment row is made")
    void t3_wrongPinCreatesNothing() throws Exception {
        Wallet a = newWallet("ACTIVE");

        requestTopUp(loginAs(a), a.transitAccountId(), "{\"amountVnd\": 100000, \"pin\": \"000000\"}", UUID.randomUUID().toString())
                .andExpect(status().isBadRequest());

        assertThat(admin().queryForObject("select count(*) from tblPayment where TransitAccountId = ?", Integer.class, a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T4 a valid IPN credits the wallet once: RspCode 00, SUCCEEDED, balance +100,000, one TOPUP line")
    void t4_validIpnCredits() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);

        ipn(callback(c, 10_000_000, "00", "00")).andExpect(jsonPath("$.RspCode").value("00"));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("SUCCEEDED");
        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-79 T5 the same IPN again answers 02 and does not credit twice")
    void t5_repeatedIpnDoesNotCreditTwice() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        Map<String, String> params = callback(c, 10_000_000, "00", "00");
        ipn(params).andExpect(jsonPath("$.RspCode").value("00"));

        ipn(params).andExpect(jsonPath("$.RspCode").value("02"));

        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-79 T6 an IPN with a wrong signature answers 97 and changes nothing")
    void t6_badSignatureIsRejected() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        Map<String, String> params = callback(c, 10_000_000, "00", "00");
        params.put("vnp_SecureHash", "0".repeat(128));

        ipn(params).andExpect(jsonPath("$.RspCode").value("97"));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("PENDING");
        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T7 a correctly signed IPN with a different amount answers 04 and credits nothing")
    void t7_amountMismatchIsRejected() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);

        ipn(callback(c, 5_000_000, "00", "00")).andExpect(jsonPath("$.RspCode").value("04"));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("PENDING");
        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T8 an IPN with response code 24 (customer cancelled) ends the request CANCELLED, balance unchanged")
    void t8_cancelledByCustomer() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);

        ipn(callback(c, 10_000_000, "24", "02")).andExpect(jsonPath("$.RspCode").value("00"));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("CANCELLED");
        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T9 with no IPN, the Return URL plus a successful QueryDr credits once, and a second Return adds nothing")
    void t9_returnWithQueryDrCredits() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(true, "00", 10_000_000L);
        Map<String, String> params = callback(c, 10_000_000, "00", "00");

        get("/api/v1/payments/vnpay/return", params).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUCCEEDED"));
        get("/api/v1/payments/vnpay/return", params).andExpect(status().isOk());

        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-79 T10 a Return URL that claims success but QueryDr says not finished leaves the request PENDING")
    void t10_returnIsNotTrustedWithoutQueryDr() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(true, "01", 10_000_000L);

        get("/api/v1/payments/vnpay/return", callback(c, 10_000_000, "00", "00")).andExpect(jsonPath("$.data.status").value("PENDING"));

        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T11 a PENDING request older than 15 minutes that was not paid is ended FAILED, balance unchanged")
    void t11_expiredRequestFails() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        Created c = create(session, a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(true, "01", 10_000_000L);
        clock.advance(Duration.ofMinutes(16));

        mvc.perform(MockMvcRequestBuilders.get(API + "/" + a.transitAccountId() + "/top-up-requests/" + c.paymentId()).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"));

        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T12 another wallet's payment id is a 404, so its existence is not shown")
    void t12_otherWalletsRequestIsNotFound() throws Exception {
        Wallet owner = newWallet("ACTIVE");
        Wallet other = newWallet("ACTIVE");
        Created c = create(loginAs(owner), owner.transitAccountId(), 100_000);

        mvc.perform(MockMvcRequestBuilders.get(API + "/" + other.transitAccountId() + "/top-up-requests/" + c.paymentId()).cookie(loginAs(other)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("UNI-79 T13 the direct top-up is refused by default and the balance does not change")
    void t13_directTopUpIsOffByDefault() throws Exception {
        Wallet a = newWallet("ACTIVE");

        topUp(loginAs(a), a.transitAccountId(), 100_000).andExpect(status().isForbidden());

        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T14 no Idempotency-Key is 400; the same key and amount twice make one payment row")
    void t14_idempotencyKey() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        requestTopUp(session, a.transitAccountId(), topUpBody(100_000), null).andExpect(status().isBadRequest());

        String key = UUID.randomUUID().toString();
        String first = body(requestTopUp(session, a.transitAccountId(), topUpBody(100_000), key).andExpect(status().isOk())).at("/data/paymentId").asText();
        String second = body(requestTopUp(session, a.transitAccountId(), topUpBody(100_000), key).andExpect(status().isOk())).at("/data/paymentId").asText();

        assertThat(second).isEqualTo(first);
        assertThat(admin().queryForObject("select count(*) from tblPayment where TransitAccountId = ?", Integer.class, a.transitAccountId())).isEqualTo(1);
    }
}
