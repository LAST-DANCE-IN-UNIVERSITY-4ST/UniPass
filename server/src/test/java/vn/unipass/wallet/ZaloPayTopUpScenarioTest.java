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
import vn.unipass.service.ZaloPayGatewayClient.QueryResult;

/**
 * UNI-79 TEST.md T1 to T14: a wallet top-up through the ZaloPay gateway on a real PostgreSQL. The callback MAC is
 * computed here with the JDK, so the test does not rely on ZaloPaySigner. The query is a fake. Amounts stay in VND.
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
        // The background check is driven by the tests that name it, never by the timer.
        "unipass.zalopay.reconcile-delay-seconds=3600"
})
class ZaloPayTopUpScenarioTest extends WalletScenarioSupport {

    private static final String KEY2 = "test-key2-not-real";

    @TestConfiguration
    static class GatewayBeans {
        @Bean
        @Primary
        FakeZaloPayGatewayClient fakeZaloPayGatewayClient() {
            return new FakeZaloPayGatewayClient();
        }
    }

    @Autowired
    FakeZaloPayGatewayClient gateway;

    @BeforeEach
    void resetGateway() {
        gateway.next = QueryResult.unavailable();
    }

    // HMAC-SHA256 of the raw callback data with key2, written out here so it does not call ZaloPaySigner.
    private static String mac(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(KEY2.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        StringBuilder hex = new StringBuilder();
        for (byte b : mac.doFinal(data.getBytes(StandardCharsets.UTF_8))) {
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

    private record Created(String paymentId, String txnRef, String paymentUrl, boolean sandbox) {}

    private Created create(Cookie session, UUID account, long amountVnd) throws Exception {
        ResultActions result = requestTopUp(session, account, topUpBody(amountVnd), UUID.randomUUID().toString())
                .andExpect(status().isOk());
        String paymentId = body(result).at("/data/paymentId").asText();
        String url = body(result).at("/data/paymentUrl").asText();
        boolean sandbox = body(result).at("/data/sandbox").asBoolean();
        return new Created(paymentId, gateway.lastAppTransId, url, sandbox);
    }

    private String callbackBody(Created c, long amountVnd) throws Exception {
        String data = "{\"app_id\":553,\"app_trans_id\":\"" + c.txnRef() + "\",\"amount\":" + amountVnd + "}";
        return "{\"data\":" + jsonString(data) + ",\"mac\":\"" + mac(data) + "\",\"type\":1}";
    }

    private static String jsonString(String raw) {
        return "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private ResultActions callback(Created c, long amountVnd) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/v1/payments/zalopay/callback")
                .contentType(MediaType.APPLICATION_JSON)
                .content(callbackBody(c, amountVnd)));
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
    @DisplayName("UNI-79 T1 a request for 100,000 VND is PENDING, sends amount 100000, and does not touch the balance")
    void t1_requestIsPendingAndNothingIsCredited() throws Exception {
        Wallet a = newWallet("ACTIVE");

        Created c = create(loginAs(a), a.transitAccountId(), 100_000);

        assertThat(paymentStatus(c.paymentId())).isEqualTo("PENDING");
        Map<String, Object> row = admin().queryForMap("select * from tblPayment where PaymentId = ?", UUID.fromString(c.paymentId()));
        assertThat(row.get("method")).isEqualTo("PAYMENT_GATEWAY");
        assertThat(row.get("providercode")).isEqualTo("ZALOPAY");
        assertThat(row.get("purpose")).isEqualTo("WALLET_TOPUP");
        assertThat(gateway.lastAmount).isEqualTo("100000");
        assertThat(gateway.lastExpireSeconds).isEqualTo("960");
        assertThat(c.sandbox()).isTrue();
        assertThat(c.paymentUrl()).contains("app_trans_id=" + c.txnRef());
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
    @DisplayName("UNI-79 T4 a valid callback credits the wallet once: return_code 1, SUCCEEDED, balance +100,000, one TOPUP line")
    void t4_validCallbackCredits() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(1, 100_000L);

        callback(c, 100_000).andExpect(jsonPath("$.return_code").value(1));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("SUCCEEDED");
        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-79 T5 the same callback again answers return_code 2 and does not credit twice")
    void t5_repeatedCallbackDoesNotCreditTwice() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(1, 100_000L);
        callback(c, 100_000).andExpect(jsonPath("$.return_code").value(1));

        gateway.next = QueryResult.unavailable();
        callback(c, 100_000).andExpect(jsonPath("$.return_code").value(2));

        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-79 T6 a callback with a wrong mac answers return_code -1 and changes nothing")
    void t6_badSignatureIsRejected() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        String data = "{\"app_trans_id\":\"" + c.txnRef() + "\",\"amount\":100000}";

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/payments/zalopay/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":" + jsonString(data) + ",\"mac\":\"00\",\"type\":1}"))
                .andExpect(jsonPath("$.return_code").value(-1));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("PENDING");
        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T7 a correctly signed callback with a different amount answers return_code -1 and credits nothing")
    void t7_amountMismatchIsRejected() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);

        callback(c, 50_000).andExpect(jsonPath("$.return_code").value(-1));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("PENDING");
        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T8 a query with return_code 2 ends the request FAILED, balance unchanged")
    void t8_gatewayReportsFailure() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(2, 100_000L);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"));

        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T9 the return page plus a paid query credits once, and a second return adds nothing")
    void t9_returnWithQueryCredits() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(1, 100_000L);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SUCCEEDED"));
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(status().isOk());

        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-79 T10 a return while the query says the order is still processing leaves the request PENDING")
    void t10_returnIsNotTrustedWhileProcessing() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(3, 100_000L);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(jsonPath("$.data.status").value("PENDING"));

        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T11 a PENDING request older than 15 minutes that was not paid is ended FAILED, balance unchanged")
    void t11_expiredRequestFails() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        Created c = create(session, a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(3, 100_000L);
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

    @Test
    @DisplayName("UNI-79 T22 a callback whose app_id is not this merchant is rejected and the request stays PENDING")
    void t22_wrongAppIdIsRejected() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        String data = "{\"app_id\":1,\"app_trans_id\":\"" + c.txnRef() + "\",\"amount\":100000}";

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/payments/zalopay/callback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":" + jsonString(data) + ",\"mac\":\"" + mac(data) + "\",\"type\":1}"))
                .andExpect(jsonPath("$.return_code").value(-1));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("PENDING");
        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-79 T23 a valid callback after the request was closed FAILED still credits once")
    void t23_callbackAfterExpiryCredits() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        Created c = create(session, a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(3, 100_000L);
        clock.advance(Duration.ofMinutes(16));
        mvc.perform(MockMvcRequestBuilders.get(API + "/" + a.transitAccountId() + "/top-up-requests/" + c.paymentId()).cookie(session))
                .andExpect(jsonPath("$.data.status").value("FAILED"));

        gateway.next = new QueryResult(1, 100_000L);
        callback(c, 100_000).andExpect(jsonPath("$.return_code").value(1));
        callback(c, 100_000).andExpect(jsonPath("$.return_code").value(2));

        assertThat(paymentStatus(c.paymentId())).isEqualTo("SUCCEEDED");
        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-79 T24 a later paid query credits a request that an earlier query had closed as FAILED")
    void t24_paidQueryAfterFailureCredits() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(2, 100_000L);
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(jsonPath("$.data.status").value("FAILED"));

        gateway.next = new QueryResult(1, 100_000L);
        // The return check asks ZaloPay at most once per order every 10 seconds (UNI-83).
        clock.advance(Duration.ofSeconds(11));
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(jsonPath("$.data.status").value("SUCCEEDED"));
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(jsonPath("$.data.status").value("SUCCEEDED"));

        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-80 T24 the public return answers status, amount, order code, expiry and the sandbox flag, and nothing that identifies the wallet")
    void t24b_returnIsNarrow() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(3, 100_000L);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.amountVnd").value(100_000))
                .andExpect(jsonPath("$.data.appTransId").value(c.txnRef()))
                .andExpect(jsonPath("$.data.sandbox").value(true))
                .andExpect(jsonPath("$.data.expiresAt").exists())
                .andExpect(jsonPath("$.data.paymentId").doesNotExist())
                .andExpect(jsonPath("$.data.transitAccountId").doesNotExist())
                .andExpect(jsonPath("$.data.zpTransToken").doesNotExist());
    }

    @Test
    @DisplayName("UNI-83 T18 two returns inside 10 seconds ask ZaloPay once; after 11 seconds it is asked again; fresh=true asks after 3")
    void t25_returnIsRateLimitedPerOrder() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(3, 100_000L);
        int before = gateway.queries.get();

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(status().isOk());
        clock.advance(Duration.ofSeconds(3));
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING"));
        assertThat(gateway.queries.get() - before).isEqualTo(1);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()).param("fresh", "true"))
                .andExpect(status().isOk());
        assertThat(gateway.queries.get() - before).isEqualTo(2);

        clock.advance(Duration.ofSeconds(11));
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", c.txnRef()))
                .andExpect(status().isOk());
        assertThat(gateway.queries.get() - before).isEqualTo(3);
    }

    @Autowired
    vn.unipass.service.TopUpPaymentService topUps;

    @Test
    @DisplayName("UNI-83 T14 the background check credits a paid order with no screen open and no callback, once")
    void t27_backgroundCheckCreditsPaidOrder() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(1, 100_000L);

        topUps.reconcilePending(10);
        clock.advance(Duration.ofSeconds(11));
        topUps.reconcilePending(10);

        assertThat(paymentStatus(c.paymentId())).isEqualTo("SUCCEEDED");
        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-83 T15 the background check ends an unpaid order as FAILED once its 15 minutes are over, without crediting")
    void t28_backgroundCheckClosesUnpaidOrder() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(3, 100_000L);
        clock.advance(Duration.ofMinutes(16));

        topUps.reconcilePending(10);

        assertThat(paymentStatus(c.paymentId())).isEqualTo("FAILED");
        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-83 T32 an order closed FAILED at our expiry is asked again, and credited once when ZaloPay says it was paid")
    void t28b_backgroundCheckRecoversFailedOrderPaidInTheLastMinute() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(3, 100_000L);
        clock.advance(Duration.ofMinutes(16));
        topUps.reconcilePending(10);
        assertThat(paymentStatus(c.paymentId())).isEqualTo("FAILED");

        gateway.next = new QueryResult(1, 100_000L);
        clock.advance(Duration.ofMinutes(6));
        topUps.reconcilePending(10);
        clock.advance(Duration.ofMinutes(6));
        topUps.reconcilePending(10);

        assertThat(paymentStatus(c.paymentId())).isEqualTo("SUCCEEDED");
        assertThat(balanceOf(a.transitAccountId())).isEqualTo(100_000L);
        assertThat(topUpLines(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-83 T33 a FAILED order is asked about at most once in 5 minutes, even when the run repeats every minute")
    void t28c_failedRecheckKeepsItsCooldown() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        String order = gateway.lastAppTransId;
        gateway.next = new QueryResult(3, 100_000L);
        clock.advance(Duration.ofMinutes(16));
        topUps.reconcilePending(10);
        assertThat(paymentStatus(c.paymentId())).isEqualTo("FAILED");
        clock.advance(Duration.ofMinutes(6));
        topUps.reconcilePending(10);
        int afterFirstRecheck = gateway.queriesByOrder.get(order).get();

        for (int minute = 1; minute <= 4; minute++) {
            clock.advance(Duration.ofMinutes(1));
            topUps.reconcilePending(10);
        }

        assertThat(gateway.queriesByOrder.get(order).get()).isEqualTo(afterFirstRecheck);
    }

    @Test
    @DisplayName("UNI-83 T16 one background run asks ZaloPay about at most the batch size")
    void t29_backgroundCheckRespectsBatchSize() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        create(session, a.transitAccountId(), 100_000);
        create(session, a.transitAccountId(), 200_000);
        gateway.next = new QueryResult(3, 0L);
        int before = gateway.queries.get();

        topUps.reconcilePending(1);

        // The database is shared with other tests' open orders, so the cap is the claim: never more than the batch size.
        assertThat(gateway.queries.get() - before).isLessThanOrEqualTo(1);
    }

    @Test
    @DisplayName("UNI-83 T17 the background check does nothing when the gateway answers an amount that differs from the order")
    void t30_backgroundCheckRefusesAmountMismatch() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);
        gateway.next = new QueryResult(1, 50_000L);

        topUps.reconcilePending(10);

        assertThat(paymentStatus(c.paymentId())).isEqualTo("PENDING");
        assertThat(balanceOf(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-80 T26 a return for an order that does not exist is a 404")
    void t26_unknownOrderIsNotFound() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", "261111_doesnotexist"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("UNI-80 T23 the order sent to ZaloPay lasts the request window plus one minute: 15 min + 60 s = 960 s")
    void t23b_orderLifetimeIsWindowPlusOneMinute() throws Exception {
        Wallet a = newWallet("ACTIVE");
        create(loginAs(a), a.transitAccountId(), 100_000);

        assertThat(gateway.lastExpireSeconds).isEqualTo("960");
    }

    private ResultActions listPending(Cookie session, UUID account, String status) throws Exception {
        var request = MockMvcRequestBuilders.get(API + "/" + account + "/top-up-requests").cookie(session);
        return mvc.perform(status == null ? request : request.param("status", status));
    }

    @Test
    @DisplayName("UNI-83 T1 the pending list returns the 2 open orders newest first with the QR link, and not the paid one")
    void t1b_pendingListReturnsOpenOrders() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        Created first = create(session, a.transitAccountId(), 100_000);
        Created second = create(session, a.transitAccountId(), 200_000);
        Created paid = create(session, a.transitAccountId(), 50_000);
        gateway.next = new QueryResult(1, 50_000L);
        callback(paid, 50_000).andExpect(jsonPath("$.return_code").value(1));

        listPending(session, a.transitAccountId(), "PENDING").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].amountVnd").value(200_000))
                .andExpect(jsonPath("$.data[0].appTransId").value(second.txnRef()))
                .andExpect(jsonPath("$.data[1].appTransId").value(first.txnRef()))
                .andExpect(jsonPath("$.data[0].paymentUrl").value(org.hamcrest.Matchers.startsWith("https://qcgateway.zalopay.vn/openinapp?order=")))
                .andExpect(jsonPath("$.data[0].expiresAt").exists());
    }

    @Test
    @DisplayName("UNI-83 T2 an order past its 15 minutes and an order that failed are not in the pending list")
    void t2b_pendingListLeavesOutExpiredAndFailed() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        Created open = create(session, a.transitAccountId(), 100_000);
        Created failed = create(session, a.transitAccountId(), 200_000);
        gateway.next = new QueryResult(2, 200_000L);
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/payments/zalopay/return").param("app_trans_id", failed.txnRef()))
                .andExpect(jsonPath("$.data.status").value("FAILED"));
        clock.advance(Duration.ofMinutes(16));

        listPending(session, a.transitAccountId(), "PENDING").andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
        assertThat(open.txnRef()).isNotBlank();
    }

    @Test
    @DisplayName("UNI-83 T3 another passenger gets 403 and a wallet that does not exist gets 404")
    void t3b_pendingListOwnership() throws Exception {
        Wallet owner = newWallet("ACTIVE");
        Wallet other = newWallet("ACTIVE");

        listPending(loginAs(other), owner.transitAccountId(), "PENDING").andExpect(status().isForbidden());
        listPending(loginAs(owner), UUID.randomUUID(), "PENDING").andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "UNI-83 T4 status {0} is refused")
    @ValueSource(strings = {"SUCCEEDED", "BOGUS"})
    void t4_pendingListAcceptsOnlyPending(String status) throws Exception {
        Wallet a = newWallet("ACTIVE");

        listPending(loginAs(a), a.transitAccountId(), status).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-83 T4 a missing status is refused")
    void t4_pendingListNeedsAStatus() throws Exception {
        Wallet a = newWallet("ACTIVE");

        listPending(loginAs(a), a.transitAccountId(), null).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-83 T6 only the order token and the app id are kept in ProviderPayload, no key and no MAC")
    void t6_providerPayloadKeepsOnlyTokenAndAppId() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Created c = create(loginAs(a), a.transitAccountId(), 100_000);

        String payload = admin().queryForObject("select ProviderPayload::text from tblPayment where PaymentId = ?", String.class,
                UUID.fromString(c.paymentId()));

        assertThat(payload).contains("zpTransToken").contains("appId").doesNotContain("mac").doesNotContain("key");
    }

    @Test
    @DisplayName("UNI-83 T7 the same Idempotency-Key twice leaves one open order in the pending list")
    void t7_sameKeyLeavesOneOpenOrder() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        String key = UUID.randomUUID().toString();
        requestTopUp(session, a.transitAccountId(), topUpBody(100_000), key).andExpect(status().isOk());
        requestTopUp(session, a.transitAccountId(), topUpBody(100_000), key).andExpect(status().isOk());

        listPending(session, a.transitAccountId(), "PENDING").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }
}
