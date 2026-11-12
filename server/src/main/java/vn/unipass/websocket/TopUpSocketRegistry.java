package vn.unipass.websocket;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

/**
 * Who is watching which top-up order, in this process only. A second API instance keeps its own list, so a result that
 * lands on instance A is pushed only to the screens connected to A; the screens' slow status read covers the rest
 * (UNI-83 W5). No Redis or broker is used.
 */
@Component
public class TopUpSocketRegistry {

    /** At most this many orders watched on one connection. */
    public static final int MAX_WATCHED_PER_SESSION = 5;

    private final ConcurrentHashMap<String, Set<WebSocketSession>> sessionsByOrder = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Set<String>> ordersBySession = new ConcurrentHashMap<>();

    /** Adds the watch. False when this connection already watches the most orders it may. */
    public boolean watch(String appTransId, WebSocketSession session) {
        if (!session.isOpen()) {
            return false;
        }
        Set<String> watched = ordersBySession.computeIfAbsent(session.getId(), id -> ConcurrentHashMap.newKeySet());
        if (!watched.contains(appTransId) && watched.size() >= MAX_WATCHED_PER_SESSION) {
            return false;
        }
        watched.add(appTransId);
        sessionsByOrder.computeIfAbsent(appTransId, id -> ConcurrentHashMap.newKeySet()).add(session);
        // The connection may have closed while it was being added; take the entry back so none is left behind (review F14).
        if (!session.isOpen()) {
            forgetSession(session);
            return false;
        }
        return true;
    }

    /** The connections watching this order; empty when none. */
    public Set<WebSocketSession> watchers(String appTransId) {
        Set<WebSocketSession> found = sessionsByOrder.get(appTransId);
        return found == null ? Collections.emptySet() : Set.copyOf(found);
    }

    /** Stops watching one order, for every connection (the order ended). */
    public void forgetOrder(String appTransId) {
        Set<WebSocketSession> removed = sessionsByOrder.remove(appTransId);
        if (removed == null) {
            return;
        }
        removed.forEach(session -> {
            Set<String> watched = ordersBySession.get(session.getId());
            if (watched != null) {
                watched.remove(appTransId);
            }
        });
    }

    /** Forgets a connection that closed. */
    public void forgetSession(WebSocketSession session) {
        Set<String> watched = ordersBySession.remove(session.getId());
        if (watched == null) {
            return;
        }
        watched.forEach(appTransId -> {
            Set<WebSocketSession> sessions = sessionsByOrder.get(appTransId);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    sessionsByOrder.remove(appTransId, sessions);
                }
            }
        });
    }
}
