package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import vn.unipass.service.ZaloPayGatewayClient.QueryResult;

/**
 * UNI-83 TEST.md T26 to T29: the real WebSocket on a real port, with a logged-in session. A connection with no session is
 * refused; the owner watches the order and is told SUCCEEDED right after the callback credits the wallet; another user
 * is told NOT_FOUND. Calls go over HTTP like a browser does. The gateway is a fake and the callback MAC is computed here.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TopUpWebSocketScenarioTest.GatewayBeans.class)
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
        "unipass.zalopay.callback-url=",
        "unipass.zalopay.expire-minutes=15",
        "unipass.zalopay.reconcile-delay-seconds=3600",
        "unipass.auth.cors-allowed-origins=http://localhost:3000"
})
class TopUpWebSocketScenarioTest extends WalletScenarioSupport {

    private static final String KEY2 = "test-key2-not-real";
    private static final String ORIGIN = "http://localhost:3000";

    @TestConfiguration
    static class GatewayBeans {
        @Bean
        @Primary
        FakeZaloPayGatewayClient fakeZaloPayGatewayClient() {
            return new FakeZaloPayGatewayClient();
        }
    }

    @LocalServerPort
    int port;

    @Autowired
    FakeZaloPayGatewayClient gateway;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void resetGateway() {
        gateway.next = QueryResult.unavailable();
    }

    private static String mac(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(KEY2.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        StringBuilder hex = new StringBuilder();
        for (byte b : mac.doFinal(data.getBytes(StandardCharsets.UTF_8))) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    private HttpResponse<String> post(String path, String body, String cookie, String idempotencyKey) throws Exception {
        String token = UUID.randomUUID().toString();
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", token)
                .POST(HttpRequest.BodyPublishers.ofString(body));
        String cookies = "XSRF-TOKEN=" + token + (cookie == null ? "" : "; " + cookie);
        request.header("Cookie", cookies);
        if (idempotencyKey != null) {
            request.header("Idempotency-Key", idempotencyKey);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    // Logs in over HTTP and returns the SESSION cookie as the browser would send it.
    private String sessionCookie(Wallet wallet) throws Exception {
        HttpResponse<String> login = post("/auth/login",
                "{\"email\":\"" + wallet.email() + "\",\"password\":\"" + PASSWORD + "\"}", null, null);
        assertThat(login.statusCode()).isEqualTo(200);
        String setCookie = login.headers().allValues("Set-Cookie").stream()
                .filter(value -> value.startsWith("SESSION=")).findFirst().orElseThrow();
        return setCookie.substring(0, setCookie.indexOf(';'));
    }

    // A ZaloPay order of 100,000 VND for this wallet; returns the order code the fake gateway saw.
    private String createOrder(Wallet wallet, String cookie) throws Exception {
        HttpResponse<String> created = post("/wallets/" + wallet.transitAccountId() + "/top-up-requests", topUpBody(100_000), cookie,
                UUID.randomUUID().toString());
        assertThat(created.statusCode()).isEqualTo(200);
        return gateway.lastAppTransId;
    }

    private BlockingQueue<String> connect(String cookie) throws Exception {
        BlockingQueue<String> received = new LinkedBlockingQueue<>();
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.add("Origin", ORIGIN);
        if (cookie != null) {
            headers.add("Cookie", cookie);
        }
        WebSocketSession session = new StandardWebSocketClient().execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession s, TextMessage message) {
                received.add(message.getPayload());
            }
        }, headers, URI.create("ws://localhost:" + port + "/api/v1/ws/top-ups")).get(5, TimeUnit.SECONDS);
        sessions.add(session);
        return received;
    }

    private final java.util.List<WebSocketSession> sessions = new java.util.concurrent.CopyOnWriteArrayList<>();

    private void closeAll() throws Exception {
        for (WebSocketSession session : sessions) {
            session.close();
        }
    }

    private JsonNode next(BlockingQueue<String> received) throws Exception {
        String message = received.poll(5, TimeUnit.SECONDS);
        assertThat(message).as("a message within 5 seconds").isNotNull();
        return objectMapper.readTree(message);
    }

    private void send(WebSocketSession session, String text) throws Exception {
        session.sendMessage(new TextMessage(text));
    }

    private WebSocketSession lastSession() {
        return sessions.get(sessions.size() - 1);
    }

    @Test
    @DisplayName("UNI-83 T26 a connection with no login session is refused")
    void t26_noSessionIsRefused() {
        assertThatThrownBy(() -> connect(null)).hasMessageContaining("401");
    }

    @Test
    @DisplayName("UNI-83 T27 the owner watches an order and is told SUCCEEDED right after the callback credits the wallet")
    void t27_ownerIsToldAtOnce() throws Exception {
        Wallet owner = newWallet("ACTIVE");
        String cookie = sessionCookie(owner);
        String order = createOrder(owner, cookie);
        BlockingQueue<String> received = connect(cookie);
        send(lastSession(), "{\"type\":\"subscribe\",\"appTransId\":\"" + order + "\"}");
        assertThat(next(received).path("type").asText()).isEqualTo("subscribed");

        String data = "{\"app_id\":553,\"app_trans_id\":\"" + order + "\",\"amount\":100000}";
        gateway.next = new QueryResult(1, 100_000L);
        HttpResponse<String> callback = post("/payments/zalopay/callback",
                "{\"data\":" + objectMapper.writeValueAsString(data) + ",\"mac\":\"" + mac(data) + "\",\"type\":1}", null, null);

        assertThat(callback.statusCode()).isEqualTo(200);
        JsonNode push = next(received);
        assertThat(push.path("type").asText()).isEqualTo("top-up");
        assertThat(push.path("status").asText()).isEqualTo("SUCCEEDED");
        assertThat(push.path("appTransId").asText()).isEqualTo(order);
        assertThat(push.has("paymentId")).isFalse();
        assertThat(push.has("transitAccountId")).isFalse();
        assertThat(storedBalance(owner.transitAccountId())).isEqualTo(100_000L);
        closeAll();
    }

    @Test
    @DisplayName("UNI-83 T28 another user who asks to watch the order is told NOT_FOUND and hears nothing about it")
    void t28_otherUserGetsNotFound() throws Exception {
        Wallet owner = newWallet("ACTIVE");
        Wallet other = newWallet("ACTIVE");
        String order = createOrder(owner, sessionCookie(owner));
        BlockingQueue<String> received = connect(sessionCookie(other));

        send(lastSession(), "{\"type\":\"subscribe\",\"appTransId\":\"" + order + "\"}");

        assertThat(next(received).path("code").asText()).isEqualTo("NOT_FOUND");
        closeAll();
    }

    @Test
    @DisplayName("UNI-83 T29 an order that ends as FAILED at the gateway is pushed as FAILED and the wallet is not credited")
    void t29_failedIsPushed() throws Exception {
        Wallet owner = newWallet("ACTIVE");
        String cookie = sessionCookie(owner);
        String order = createOrder(owner, cookie);
        BlockingQueue<String> received = connect(cookie);
        send(lastSession(), "{\"type\":\"subscribe\",\"appTransId\":\"" + order + "\"}");
        next(received);
        gateway.next = new QueryResult(2, 100_000L);

        http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/payments/zalopay/return?app_trans_id=" + order))
                .GET().build(), HttpResponse.BodyHandlers.ofString());

        assertThat(next(received).path("status").asText()).isEqualTo("FAILED");
        assertThat(storedBalance(owner.transitAccountId())).isNull();
        closeAll();
    }
}
