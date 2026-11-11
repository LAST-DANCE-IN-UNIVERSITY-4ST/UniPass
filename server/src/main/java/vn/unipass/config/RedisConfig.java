package vn.unipass.config;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import vn.unipass.service.NotificationSignalListener;

/**
 * Subscribes this server to the notification channel and hands each account id to the web stream hub. The container
 * is started by NotificationListenerStarter, so a Redis outage does not stop the server. Source: .vibe/UNI-81/SPECS.md B7, Q13 (2).
 */
@Slf4j
@Configuration
public class RedisConfig {

    // Listens on the configured channel; a malformed message is dropped with a warning.
    @Bean
    public RedisMessageListenerContainer notificationListenerContainer(RedisConnectionFactory connectionFactory,
            NotificationProperties properties, NotificationSignalListener signalListener) {
        // Not started by the context: a Redis outage at boot must not stop the server (Q13 (2)); NotificationListenerStarter starts it.
        RedisMessageListenerContainer container = new RedisMessageListenerContainer() {
            @Override
            public boolean isAutoStartup() {
                return false;
            }
        };
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener((message, pattern) -> {
            try {
                signalListener.onSignal(UUID.fromString(new String(message.getBody(), StandardCharsets.UTF_8)));
            } catch (IllegalArgumentException e) {
                log.warn("[RedisConfig] Ignored a notification signal that is not an account id");
            }
        }, new ChannelTopic(properties.redisChannel()));
        return container;
    }
}
