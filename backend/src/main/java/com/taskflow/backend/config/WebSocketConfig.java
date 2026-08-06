package com.taskflow.backend.config;

import com.taskflow.backend.security.JwtUtil;
import com.taskflow.backend.security.UserPrincipal;
import com.taskflow.backend.security.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * Real-time transport for TaskFlow, implemented with STOMP over SockJS.
 * The frontend authenticates the initial handshake with a JWT passed as a
 * query parameter (?token=...), mirroring how the previous Socket.IO auth worked.
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;

    @Value("${app.cors.allowed-origin}")
    private String allowedOrigin;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOrigins(allowedOrigin)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // /topic  -> broadcast events (task created/updated/deleted, presence)
        // /queue  -> user-specific events (notifications), reached via /user/queue/...
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(@NonNull org.springframework.messaging.simp.config.ChannelRegistration registration) {
        registration.interceptors(new AuthChannelInterceptor(jwtUtil, userDetailsService));
    }

    @RequiredArgsConstructor
    @Order(Ordered.HIGHEST_PRECEDENCE + 99)
    static class AuthChannelInterceptor implements ChannelInterceptor {

        private final JwtUtil jwtUtil;
        private final CustomUserDetailsService userDetailsService;

        @Override
        public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
            StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);

            if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                String token = extractToken(accessor);

                if (token != null && jwtUtil.validateToken(token)) {
                    String userId = jwtUtil.getUserIdFromToken(token);
                    UserDetails userDetails = userDetailsService.loadUserById(userId);
                    UserPrincipal principal = (UserPrincipal) userDetails;

                    Principal user = () -> principal.getId();
                    accessor.setUser(user);
                }
            }
            return message;
        }

        private String extractToken(StompHeaderAccessor accessor) {
            // 1) Authorization header sent by the STOMP client
            List<String> authHeaders = accessor.getNativeHeader("Authorization");
            if (authHeaders != null && !authHeaders.isEmpty()) {
                String header = authHeaders.get(0);
                if (header.startsWith("Bearer ")) return header.substring(7);
            }
            // 2) token native header (fallback)
            List<String> tokenHeaders = accessor.getNativeHeader("token");
            if (tokenHeaders != null && !tokenHeaders.isEmpty()) {
                return tokenHeaders.get(0);
            }
            return null;
        }
    }
}
