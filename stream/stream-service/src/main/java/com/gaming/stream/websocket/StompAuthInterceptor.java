package com.gaming.stream.websocket;

import com.gaming.stream.security.JwtAuthConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final Pattern PUBLIC_TOPIC =
            Pattern.compile("^/topic/streams/[0-9a-fA-F-]{36}/(chat|viewers|status)$");

    private final JwtDecoder decoder;
    private final JwtAuthConverter converter;
    private final WebSocketSessions sessions;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        String destination = accessor.getDestination();
        if (accessor.getCommand() == StompCommand.CONNECT || accessor.getCommand() == StompCommand.STOMP) {
            authenticate(accessor);
        } else if (accessor.getCommand() == StompCommand.SEND) {
            // Clients may only send to the application, never straight to the broker
            if (destination == null || !destination.startsWith("/app/")) {
                throw new MessagingException("Sending to this destination is not allowed");
            }
        } else if (accessor.getCommand() == StompCommand.SUBSCRIBE) {
            if (destination == null || !("/user/queue/errors".equals(destination)
                    || PUBLIC_TOPIC.matcher(destination).matches())) {
                throw new MessagingException("Subscribing to this destination is not allowed");
            }
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null) {
            return; // anonymous: may read public topics only
        }
        if (!header.startsWith("Bearer ")) {
            throw new MessagingException("Invalid Authorization header");
        }
        try {
            Jwt jwt = decoder.decode(header.substring(7));
            accessor.setUser(converter.convert(jwt));
            if (jwt.getExpiresAt() != null) {
                sessions.closeAt(accessor.getSessionId(), jwt.getExpiresAt());
            }
        } catch (JwtException e) {
            throw new MessagingException("Invalid or expired token");
        }
    }
}
