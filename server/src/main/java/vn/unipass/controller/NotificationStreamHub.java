package vn.unipass.controller;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.session.SessionRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import vn.unipass.service.NotificationSignalListener;
import vn.unipass.service.RideSignalListener;

/**
 * Keeps the open SSE streams of each account and pushes a "notification" event when Redis signals a new one. A heartbeat
 * keeps proxies from closing idle streams and closes a stream whose login session is gone. One account may have many
 * streams, one per tab. Source: .vibe/UNI-81/SPECS.md B7, Q14.
 */
@Slf4j
@Component
public class NotificationStreamHub implements NotificationSignalListener, RideSignalListener {

    private final Map<UUID, Set<Subscriber>> subscribers = new ConcurrentHashMap<>();
    private final SessionRepository<?> sessionRepository;

    /** One open stream and the login session it belongs to. */
    private record Subscriber(SseEmitter emitter, String sessionId) {}

    public NotificationStreamHub(SessionRepository<?> sessionRepository) {
        this.sessionRepository = sessionRepository;
    }

    // Opens a stream with no server timeout and removes it when the browser closes it. Source: UNI-81 Q14 (3).
    public SseEmitter subscribe(UUID userAccountId, String sessionId) {
        SseEmitter emitter = new SseEmitter(0L);
        Subscriber subscriber = new Subscriber(emitter, sessionId);
        subscribers.computeIfAbsent(userAccountId, id -> ConcurrentHashMap.newKeySet()).add(subscriber);
        Runnable cleanup = () -> remove(userAccountId, subscriber);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(error -> cleanup.run());
        try {
            emitter.send(SseEmitter.event().name("ready").data("ok"));
        } catch (IOException | IllegalStateException e) {
            cleanup.run();
        }
        log.info("[NotificationStreamHub.subscribe] account={}, open streams={}", userAccountId, subscribers.get(userAccountId) == null ? 0 : subscribers.get(userAccountId).size());
        return emitter;
    }

    // Tells every stream of the account that it has a new notification; the page then asks the API for the list. Source: UNI-81 B7.
    @Override
    public void onSignal(UUID userAccountId) {
        Set<Subscriber> streams = subscribers.get(userAccountId);
        if (streams == null) {
            log.info("[NotificationStreamHub.onSignal] signal for account {} but no open stream on this server", userAccountId);
            return;
        }
        log.info("[NotificationStreamHub.onSignal] pushing to {} open stream(s) of account {}", streams.size(), userAccountId);
        for (Subscriber subscriber : Set.copyOf(streams)) {
            try {
                subscriber.emitter().send(SseEmitter.event().name("notification").data("new"));
            } catch (IOException | IllegalStateException e) {
                remove(userAccountId, subscriber);
            }
        }
    }

    // Tells every stream of the account that a ride changed; the QR screen then reloads its ride list. Carries no amount.
    @Override
    public void onRideChanged(UUID userAccountId) {
        Set<Subscriber> streams = subscribers.get(userAccountId);
        if (streams == null) {
            return;
        }
        for (Subscriber subscriber : Set.copyOf(streams)) {
            try {
                subscriber.emitter().send(SseEmitter.event().name("ride").data("changed"));
            } catch (IOException | IllegalStateException e) {
                remove(userAccountId, subscriber);
            }
        }
    }

    // Every NOTIFICATION_SSE_HEARTBEAT: ends streams whose session no longer exists, pings the rest. Source: UNI-81 Q14 (1), (2).
    @Scheduled(fixedDelayString = "${unipass.notification.sse-heartbeat}", initialDelayString = "${unipass.notification.sse-heartbeat}")
    public void heartbeat() {
        subscribers.forEach((accountId, streams) -> {
            for (Subscriber subscriber : Set.copyOf(streams)) {
                if (sessionRepository.findById(subscriber.sessionId()) == null) {
                    subscriber.emitter().complete();
                    remove(accountId, subscriber);
                    continue;
                }
                try {
                    subscriber.emitter().send(SseEmitter.event().comment("heartbeat"));
                } catch (IOException | IllegalStateException e) {
                    remove(accountId, subscriber);
                }
            }
        });
    }

    private void remove(UUID userAccountId, Subscriber subscriber) {
        subscribers.computeIfPresent(userAccountId, (id, streams) -> {
            streams.remove(subscriber);
            return streams.isEmpty() ? null : streams;
        });
    }
}
