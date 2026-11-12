package vn.unipass.config;

import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;
import vn.unipass.exception.AppException;
import vn.unipass.service.CurrentUserService;
import vn.unipass.websocket.TopUpWebSocketHandler;

/**
 * The WebSocket the screens use to learn a top-up result at once (UNI-83 W1–W5). The path is `{API_BASE_PATH}/ws/top-ups`.
 * Only the web origins of CORS_ALLOWED_ORIGINS may open it, and only with a logged-in session: the handshake is an
 * ordinary authenticated request, so the session filter has already run, and a call without a session is refused.
 */
@Slf4j
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final TopUpWebSocketHandler topUpWebSocketHandler;
    private final CurrentUserService currentUserService;
    private final AuthProperties authProperties;

    @Value("${api.base-path}")
    private String apiBasePath;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(topUpWebSocketHandler, apiBasePath + "/ws/top-ups")
                .addInterceptors(sessionInterceptor())
                .setAllowedOriginPatterns(authProperties.corsAllowedOrigins().toArray(String[]::new));
    }

    // Reads the logged-in user while the handshake runs on the request thread, and keeps only the id on the connection.
    private HandshakeInterceptor sessionInterceptor() {
        return new HandshakeInterceptor() {
            @Override
            public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler handler,
                    Map<String, Object> attributes) {
                try {
                    UUID userId = currentUserService.currentUserId();
                    attributes.put(TopUpWebSocketHandler.USER_ID_ATTRIBUTE, userId);
                    return true;
                } catch (AppException ex) {
                    log.warn("[WebSocketConfig] Handshake refused: no logged-in session");
                    return false;
                }
            }

            @Override
            public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler handler,
                    Exception exception) {
                // Nothing to do after the upgrade.
            }
        };
    }

    // A watch message is a few dozen characters; a larger frame is refused by the container. Set through Tomcat's own context
    // parameters, so a context with no real servlet container (MockMvc tests) still starts.
    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> webSocketBufferLimits() {
        return factory -> factory.addContextCustomizers(context -> {
            context.addParameter("org.apache.tomcat.websocket.textBufferSize", "2048");
            context.addParameter("org.apache.tomcat.websocket.binaryBufferSize", "1024");
        });
    }
}
