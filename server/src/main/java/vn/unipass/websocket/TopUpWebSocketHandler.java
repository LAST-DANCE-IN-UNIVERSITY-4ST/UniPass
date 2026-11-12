package vn.unipass.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import vn.unipass.domain.payment.TopUpStatusChanged;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.service.TopUpPaymentService;

/**
 * Pushes "this top-up changed" to the screen that watches it, the moment the result is stored (UNI-83 W1–W5).
 *
 * <p>The message only names the order and the new status. The screen then reads the full answer from the normal status
 * call, so the push can never be the source of a credited amount. A connection needs a logged-in session (checked at the
 * handshake) and may watch only its own top-ups.
 *
 * <p>Client to server: {"type":"subscribe","appTransId":"..."} and {"type":"ping"}. Server to client: "subscribed",
 * "top-up" with the status, "pong" and "error".
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TopUpWebSocketHandler extends TextWebSocketHandler {

    /** Handshake attribute holding the logged-in user's id. */
    public static final String USER_ID_ATTRIBUTE = "userAccountId";
    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int SEND_BUFFER_LIMIT_BYTES = 16 * 1024;
    private static final int MAX_MESSAGE_CHARS = 512;
    /** Open connections one user may hold at once (UNI-83 review F3). */
    static final int MAX_CONNECTIONS_PER_USER = 3;
    /** Subscribe messages one connection may send in its lifetime, so it cannot be used to probe order codes. */
    public static final int MAX_SUBSCRIBES_PER_CONNECTION = 30;
    /** A connection that sends nothing for this long is closed; a screen pings well inside it. */
    static final long IDLE_LIMIT_MS = 10 * 60 * 1000L;
    /** No connection lives longer than this, ping or not: a logged-out or expired session cannot keep a socket for good (review-2 N4). The app reconnects, and the new handshake checks the session again. */
    static final long MAX_AGE_MS = 30 * 60 * 1000L;

    TopUpPaymentService topUpPaymentService;
    TopUpSocketRegistry registry;
    ObjectMapper objectMapper;

    // Each connection gets a wrapper so two threads can never write to it at once.
    private final Map<String, WebSocketSession> wrapped = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, WebSocketSession> open = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<Object, Integer> connectionsByUser = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Long> openedAt = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Long> lastActivity = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, java.util.concurrent.atomic.AtomicInteger> subscribeCount = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        Object user = session.getAttributes().get(USER_ID_ATTRIBUTE);
        // Counting and keeping a slot is one atomic step per user (Map.compute), so many handshakes at the same moment cannot pass the
        // limit and a close cannot lose a count (review-2 N3 and G5).
        if (user != null && !reserveConnection(user)) {
            log.warn("[TopUpWebSocketHandler] Too many connections for one user, closing {}", session.getId());
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        openedAt.put(session.getId(), System.currentTimeMillis());
        open.put(session.getId(), session);
        lastActivity.put(session.getId(), System.currentTimeMillis());
        wrapped.put(session.getId(), new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, SEND_BUFFER_LIMIT_BYTES));
        log.info("[TopUpWebSocketHandler] Connection opened: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        lastActivity.put(session.getId(), System.currentTimeMillis());
        if (message.getPayloadLength() > MAX_MESSAGE_CHARS) {
            session.close(CloseStatus.TOO_BIG_TO_PROCESS);
            return;
        }
        JsonNode body;
        try {
            body = objectMapper.readTree(message.getPayload());
        } catch (IOException ex) {
            send(session, Map.of("type", "error", "code", "BAD_MESSAGE"));
            return;
        }
        String type = body.path("type").asText("");
        if ("ping".equals(type)) {
            send(session, Map.of("type", "pong"));
        } else if ("subscribe".equals(type)) {
            subscribe(session, body.path("appTransId").asText(""));
        } else {
            send(session, Map.of("type", "error", "code", "BAD_MESSAGE"));
        }
    }

    // Watches one order, only when it is a top-up of the logged-in user's own wallet.
    private void subscribe(WebSocketSession session, String appTransId) throws IOException {
        if (subscribeCount.computeIfAbsent(session.getId(), id -> new java.util.concurrent.atomic.AtomicInteger()).incrementAndGet()
                > MAX_SUBSCRIBES_PER_CONNECTION) {
            send(session, Map.of("type", "error", "code", "TOO_MANY"));
            return;
        }
        Object userId = session.getAttributes().get(USER_ID_ATTRIBUTE);
        if (!(userId instanceof UUID owner) || appTransId.isBlank() || appTransId.length() > 80
                || !topUpPaymentService.canWatch(owner, appTransId)) {
            send(session, Map.of("type", "error", "code", "NOT_FOUND"));
            return;
        }
        if (!registry.watch(appTransId, session)) {
            send(session, Map.of("type", "error", "code", "TOO_MANY"));
            return;
        }
        send(session, Map.of("type", "subscribed", "appTransId", appTransId));
    }

    /** After the result is stored, tells every screen watching that order, then stops watching it. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(TopUpStatusChanged event) {
        var watchers = registry.watchers(event.appTransId());
        if (watchers.isEmpty()) {
            return;
        }
        Map<String, Object> push = Map.of("type", "top-up", "appTransId", event.appTransId(), "status", event.status().name());
        for (WebSocketSession session : watchers) {
            try {
                send(session, push);
            } catch (IOException | RuntimeException ex) {
                log.warn("[TopUpWebSocketHandler] Could not push to {}: {}", session.getId(), ex.getClass().getSimpleName());
            }
        }
        // A FAILED order can still be recovered (the recheck of closed orders), so only SUCCEEDED ends the watch (review-2 N7).
        if (event.status() == PaymentStatus.SUCCEEDED) {
            registry.forgetOrder(event.appTransId());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.forgetSession(session);
        wrapped.remove(session.getId());
        if (open.remove(session.getId()) != null) {
            Object user = session.getAttributes().get(USER_ID_ATTRIBUTE);
            if (user != null) {
                connectionsByUser.compute(user, (key, count) -> count == null || count <= 1 ? null : count - 1);
            }
        }
        openedAt.remove(session.getId());
        lastActivity.remove(session.getId());
        subscribeCount.remove(session.getId());
        log.info("[TopUpWebSocketHandler] Connection closed: {} ({})", session.getId(), status.getCode());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("[TopUpWebSocketHandler] Transport error on {}: {}", session.getId(), exception.getClass().getSimpleName());
    }

    private void send(WebSocketSession session, Map<String, Object> payload) throws IOException {
        WebSocketSession target = wrapped.getOrDefault(session.getId(), session);
        if (target.isOpen()) {
            target.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
        }
    }

    // Takes one connection slot for this user; false when the user already holds the maximum.
    private boolean reserveConnection(Object user) {
        boolean[] granted = {false};
        connectionsByUser.compute(user, (key, count) -> {
            int held = count == null ? 0 : count;
            granted[0] = held < MAX_CONNECTIONS_PER_USER;
            return granted[0] ? held + 1 : count;
        });
        return granted[0];
    }

    /** Runs every minute: closes connections that are silent past the idle limit or older than the maximum age. */
    @org.springframework.scheduling.annotation.Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT1M")
    public void closeIdleConnections() {
        closeStaleConnections(System.currentTimeMillis());
    }

    // Closes a lost phone, a tab left behind, and any connection older than MAX_AGE_MS (an ended login included).
    void closeStaleConnections(long nowMs) {
        open.forEach((id, session) -> {
            long idleSince = lastActivity.getOrDefault(id, nowMs);
            long born = openedAt.getOrDefault(id, nowMs);
            if (idleSince < nowMs - IDLE_LIMIT_MS || born < nowMs - MAX_AGE_MS) {
                try {
                    session.close(CloseStatus.GOING_AWAY);
                } catch (IOException ex) {
                    log.warn("[TopUpWebSocketHandler] Could not close stale connection {}", id);
                }
            }
        });
    }
}
