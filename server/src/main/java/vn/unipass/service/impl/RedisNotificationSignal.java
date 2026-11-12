package vn.unipass.service.impl;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import vn.unipass.config.NotificationProperties;
import vn.unipass.service.NotificationSignal;

/**
 * Redis pub/sub side of the signal. The message is only the account id, so no personal text passes through Redis; a Redis
 * failure is logged and the notification stays in Postgres. Source: .vibe/UNI-81/SPECS.md B7, Q13 (1), (2).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RedisNotificationSignal implements NotificationSignal {

    StringRedisTemplate redisTemplate;
    NotificationProperties properties;

    // Publishes the account id to the configured channel; swallows a Redis error so the business action is unaffected. Source: UNI-81 Q13 (2).
    @Override
    public void send(UUID userAccountId) {
        try {
            redisTemplate.convertAndSend(properties.redisChannel(), userAccountId.toString());
        } catch (RuntimeException e) {
            log.warn("[NotificationSignal.send] Redis is unavailable; the web will catch up by polling: {}", e.getMessage());
        }
    }
}
