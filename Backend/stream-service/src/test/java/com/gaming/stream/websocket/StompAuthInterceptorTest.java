package com.gaming.stream.websocket;

import com.gaming.stream.security.JwtAuthConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class StompAuthInterceptorTest {

    @Mock JwtDecoder decoder;
    @Mock WebSocketSessions sessions;
    @Mock MessageChannel channel;

    private Message<byte[]> frame(StompCommand command, String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setDestination(destination);
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private StompAuthInterceptor interceptor() {
        return new StompAuthInterceptor(decoder, new JwtAuthConverter(), sessions);
    }

    @Test
    void clientsCannotPublishStraightToATopic() {
        assertThatThrownBy(() -> interceptor().preSend(frame(StompCommand.SEND, "/topic/streams/x/chat"), channel))
                .isInstanceOf(MessagingException.class);
    }

    @Test
    void onlyKnownTopicsCanBeSubscribed() {
        String topic = "/topic/streams/11111111-1111-1111-1111-111111111111/chat";
        assertThatCode(() -> interceptor().preSend(frame(StompCommand.SUBSCRIBE, topic), channel))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> interceptor().preSend(frame(StompCommand.SUBSCRIBE, "/topic/**"), channel))
                .isInstanceOf(MessagingException.class);
    }
}
