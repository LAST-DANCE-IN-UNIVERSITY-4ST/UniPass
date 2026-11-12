package vn.unipass.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;
import vn.unipass.domain.payment.TopUpStatusChanged;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.service.TopUpPaymentService;

/**
 * UNI-83 TEST.md T19 to T25: the WebSocket that tells a screen its top-up result. Plain JUnit, no Spring: the session is a
 * mock, the service answers who owns an order. Messages are checked as the JSON the screen receives.
 */
class TopUpWebSocketHandlerTest {

    private static final String ORDER = "261112_0b1d1a522b864e0e9a380f4f6d9b2a11";
    private static final UUID OWNER = UUID.randomUUID();

    private final TopUpPaymentService service = mock(TopUpPaymentService.class);
    private final TopUpSocketRegistry registry = new TopUpSocketRegistry();
    private final ObjectMapper mapper = new ObjectMapper();
    private TopUpWebSocketHandler handler;

    @BeforeEach
    void setUp() {
        handler = new TopUpWebSocketHandler(service, registry, mapper);
    }

    private WebSocketSession session(String id, UUID userId) throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        Map<String, Object> attributes = new HashMap<>();
        if (userId != null) {
            attributes.put(TopUpWebSocketHandler.USER_ID_ATTRIBUTE, userId);
        }
        when(session.getId()).thenReturn(id);
        when(session.isOpen()).thenReturn(true);
        when(session.getAttributes()).thenReturn(attributes);
        return session;
    }

    // Field order in the JSON is not part of the contract, so compare the parsed trees.
    private com.fasterxml.jackson.databind.JsonNode json(String text) throws Exception {
        return mapper.readTree(text);
    }

    private void subscribeToOrders(WebSocketSession session, int count) throws Exception {
        for (int i = 1; i <= count; i++) {
            handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"o" + i + "\"}"));
        }
    }

    private String lastSent(WebSocketSession session) throws Exception {
        ArgumentCaptor<WebSocketMessage<?>> sent = ArgumentCaptor.forClass(WebSocketMessage.class);
        verify(session, org.mockito.Mockito.atLeastOnce()).sendMessage(sent.capture());
        return ((TextMessage) sent.getValue()).getPayload();
    }

    @Test
    @DisplayName("UNI-83 T19 the owner of the wallet may watch the order and is told it is watched")
    void t19_ownerCanWatch() throws Exception {
        when(service.canWatch(OWNER, ORDER)).thenReturn(true);
        WebSocketSession session = session("s1", OWNER);

        handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"" + ORDER + "\"}"));

        assertThat(json(lastSent(session))).isEqualTo(json("{\"type\":\"subscribed\",\"appTransId\":\"" + ORDER + "\"}"));
        assertThat(registry.watchers(ORDER)).containsExactly(session);
    }

    @Test
    @DisplayName("UNI-83 T20 someone who does not own the order gets NOT_FOUND and is not registered")
    void t20_otherUserCannotWatch() throws Exception {
        when(service.canWatch(OWNER, ORDER)).thenReturn(false);
        WebSocketSession session = session("s2", OWNER);

        handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"" + ORDER + "\"}"));

        assertThat(lastSent(session)).contains("NOT_FOUND");
        assertThat(registry.watchers(ORDER)).isEmpty();
    }

    @Test
    @DisplayName("UNI-83 T21 a connection with no logged-in user id gets NOT_FOUND")
    void t21_noUserIdMeansNoWatch() throws Exception {
        WebSocketSession session = session("s3", null);

        handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"" + ORDER + "\"}"));

        assertThat(lastSent(session)).contains("NOT_FOUND");
        verify(service, never()).canWatch(any(), any());
    }

    @Test
    @DisplayName("UNI-83 T22 once the result is stored the watcher gets the status only, and the order is no longer watched")
    void t22_storedResultIsPushedOnce() throws Exception {
        when(service.canWatch(OWNER, ORDER)).thenReturn(true);
        WebSocketSession session = session("s4", OWNER);
        handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"" + ORDER + "\"}"));

        handler.onStatusChanged(new TopUpStatusChanged(ORDER, PaymentStatus.SUCCEEDED));

        assertThat(json(lastSent(session))).isEqualTo(json("{\"type\":\"top-up\",\"appTransId\":\"" + ORDER + "\",\"status\":\"SUCCEEDED\"}"));
        assertThat(registry.watchers(ORDER)).isEmpty();
    }

    @Test
    @DisplayName("UNI-83 T23 a result for an order nobody watches sends nothing")
    void t23_unwatchedOrderSendsNothing() throws Exception {
        WebSocketSession session = session("s5", OWNER);
        handler.afterConnectionEstablished(session);

        handler.onStatusChanged(new TopUpStatusChanged(ORDER, PaymentStatus.FAILED));

        verify(session, never()).sendMessage(any());
    }

    @Test
    @DisplayName("UNI-83 T24 a sixth order on one connection is refused with TOO_MANY")
    void t24_watchLimit() throws Exception {
        when(service.canWatch(any(), any())).thenReturn(true);
        WebSocketSession session = session("s6", OWNER);
        subscribeToOrders(session, TopUpSocketRegistry.MAX_WATCHED_PER_SESSION);

        handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"o6\"}"));

        assertThat(lastSent(session)).contains("TOO_MANY");
        assertThat(registry.watchers("o6")).isEmpty();
    }

    @Test
    @DisplayName("UNI-83 T25 ping is answered with pong, bad text with BAD_MESSAGE, and an oversized frame closes the connection")
    void t25_pingBadTextAndOversize() throws Exception {
        WebSocketSession session = session("s7", OWNER);

        handler.handleTextMessage(session, new TextMessage("{\"type\":\"ping\"}"));
        assertThat(lastSent(session)).isEqualTo("{\"type\":\"pong\"}");
        handler.handleTextMessage(session, new TextMessage("not json"));
        assertThat(lastSent(session)).contains("BAD_MESSAGE");
        handler.handleTextMessage(session, new TextMessage("x".repeat(600)));

        verify(session).close(CloseStatus.TOO_BIG_TO_PROCESS);
    }

    @Test
    @DisplayName("UNI-83 T25 a closed connection is forgotten for every order it watched")
    void t25_closedConnectionIsForgotten() throws Exception {
        when(service.canWatch(OWNER, ORDER)).thenReturn(true);
        WebSocketSession session = session("s8", OWNER);
        handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"" + ORDER + "\"}"));

        handler.afterConnectionClosed(session, CloseStatus.NORMAL);

        assertThat(registry.watchers(ORDER)).isEmpty();
    }

    @Test
    @DisplayName("UNI-83 T30 a fourth connection of the same user is closed, another user is not affected")
    void t30_connectionsPerUserAreLimited() throws Exception {
        for (int i = 1; i <= 3; i++) {
            handler.afterConnectionEstablished(session("c" + i, OWNER));
        }
        WebSocketSession fourth = session("c4", OWNER);
        WebSocketSession other = session("c5", UUID.randomUUID());

        handler.afterConnectionEstablished(fourth);
        handler.afterConnectionEstablished(other);

        verify(fourth).close(CloseStatus.POLICY_VIOLATION);
        verify(other, never()).close(any(CloseStatus.class));
    }

    @Test
    @DisplayName("UNI-83 T31 the 31st subscribe message of one connection is refused with TOO_MANY")
    void t31_subscribesPerConnectionAreLimited() throws Exception {
        WebSocketSession session = session("s31", OWNER);

        for (int i = 1; i <= TopUpWebSocketHandler.MAX_SUBSCRIBES_PER_CONNECTION + 1; i++) {
            handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"x" + i + "\"}"));
        }

        assertThat(lastSent(session)).contains("TOO_MANY");
    }

    @Test
    @DisplayName("UNI-83 T34 a connection older than 30 minutes is closed even when it keeps pinging; a young one stays")
    void t34_maxAgeClosesOldConnection() throws Exception {
        WebSocketSession old = session("old", OWNER);
        handler.afterConnectionEstablished(old);
        long born = System.currentTimeMillis();

        handler.closeStaleConnections(born + TopUpWebSocketHandler.MAX_AGE_MS + 60_000);

        verify(old).close(CloseStatus.GOING_AWAY);
        WebSocketSession fresh = session("fresh", UUID.randomUUID());
        handler.afterConnectionEstablished(fresh);
        handler.closeStaleConnections(System.currentTimeMillis() + 1_000);
        verify(fresh, never()).close(any(CloseStatus.class));
    }

    @Test
    @DisplayName("UNI-83 T35 many handshakes of one user at the same moment never keep more than 3 connections")
    void t35_concurrentHandshakesStayWithinTheLimit() throws Exception {
        java.util.List<WebSocketSession> sessions = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            sessions.add(session("p" + i, OWNER));
        }

        sessions.parallelStream().forEach(session -> {
            try {
                handler.afterConnectionEstablished(session);
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
        });

        long refused = sessions.stream().filter(session -> {
            try {
                verify(session).close(CloseStatus.POLICY_VIOLATION);
                return true;
            } catch (AssertionError | Exception ex) {
                return false;
            }
        }).count();
        assertThat(refused).isEqualTo(12 - TopUpWebSocketHandler.MAX_CONNECTIONS_PER_USER);
    }

    @Test
    @DisplayName("UNI-83 T36 a connection that closed is not added to the watch list")
    void t36_closedSessionIsNotWatched() throws Exception {
        WebSocketSession gone = session("gone", OWNER);
        when(gone.isOpen()).thenReturn(false);

        assertThat(registry.watch(ORDER, gone)).isFalse();
        assertThat(registry.watchers(ORDER)).isEmpty();
    }

    @Test
    @DisplayName("UNI-83 T37 a FAILED push keeps the order watched, so a later recovery to SUCCEEDED is pushed too")
    void t37_failedKeepsWatching() throws Exception {
        when(service.canWatch(OWNER, ORDER)).thenReturn(true);
        WebSocketSession session = session("s37", OWNER);
        handler.handleTextMessage(session, new TextMessage("{\"type\":\"subscribe\",\"appTransId\":\"" + ORDER + "\"}"));

        handler.onStatusChanged(new TopUpStatusChanged(ORDER, PaymentStatus.FAILED));
        assertThat(registry.watchers(ORDER)).hasSize(1);
        handler.onStatusChanged(new TopUpStatusChanged(ORDER, PaymentStatus.SUCCEEDED));

        assertThat(json(lastSent(session)).path("status").asText()).isEqualTo("SUCCEEDED");
        assertThat(registry.watchers(ORDER)).isEmpty();
    }
}
