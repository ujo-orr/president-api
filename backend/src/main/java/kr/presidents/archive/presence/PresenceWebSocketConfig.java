package kr.presidents.archive.presence;

import java.net.URI;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

@Configuration
@EnableWebSocket
@EnableScheduling
@ConditionalOnWebApplication
class PresenceWebSocketConfig implements WebSocketConfigurer {
    private final PresenceWebSocketHandler handler;
    private final String allowedOrigin;

    PresenceWebSocketConfig(PresenceWebSocketHandler handler,
                            @Value("${archive.presence.allowed-origin:}") String allowedOrigin) {
        this.handler = handler;
        if (!allowedOrigin.isBlank()) {
            URI origin = URI.create(allowedOrigin);
            if (!("https".equals(origin.getScheme()) || "http".equals(origin.getScheme()))
                    || origin.getHost() == null || origin.getRawUserInfo() != null
                    || !origin.getRawPath().isEmpty() || origin.getRawQuery() != null || origin.getRawFragment() != null) {
                throw new IllegalArgumentException("Invalid presence origin");
            }
        }
        this.allowedOrigin = allowedOrigin;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        var registration = registry.addHandler(handler, "/ws/presence").addInterceptors(new VisitorIdHandshake());
        if (!allowedOrigin.isBlank()) registration.setAllowedOrigins(allowedOrigin);
    }

    private static final class VisitorIdHandshake implements HandshakeInterceptor {
        @Override
        public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                       WebSocketHandler handler, Map<String, Object> attributes) {
            if (PresenceWebSocketHandler.readVisitorId(request.getURI()) != null) return true;
            response.setStatusCode(HttpStatus.BAD_REQUEST);
            return false;
        }

        @Override
        public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler handler, Exception exception) {}
    }
}
