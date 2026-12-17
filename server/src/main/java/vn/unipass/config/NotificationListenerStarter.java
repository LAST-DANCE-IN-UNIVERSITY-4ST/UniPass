package vn.unipass.config;

import java.util.concurrent.atomic.AtomicBoolean;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Starts the Redis listener after boot, and starts it again later when Redis was not there. The container itself would stop the
 * whole server when Redis is down at start, so it does not start by itself; a Redis outage costs only the instant signal, and the
 * web falls back to polling. Source: .vibe/UNI-81/SPECS.md Q13 (2), Q14.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationListenerStarter {

    RedisMessageListenerContainer notificationListenerContainer;
    AtomicBoolean unavailableLogged = new AtomicBoolean(false);

    // Every dispatch interval: start the listener if it is not running; log the first failure only, so a long outage is not a flood.
    @Scheduled(fixedDelayString = "${unipass.notification.dispatch-interval}")
    public void ensureListening() {
        if (notificationListenerContainer.isRunning()) {
            unavailableLogged.set(false);
            return;
        }
        try {
            notificationListenerContainer.start();
            log.info("[NotificationListenerStarter.ensureListening] Redis listener started");
            unavailableLogged.set(false);
        } catch (RuntimeException e) {
            if (unavailableLogged.compareAndSet(false, true)) {
                log.warn("[NotificationListenerStarter.ensureListening] Redis is unavailable; the web polls instead and this retries: {}", e.getMessage());
            }
        }
    }
}
