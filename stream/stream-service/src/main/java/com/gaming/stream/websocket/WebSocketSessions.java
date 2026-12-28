package com.gaming.stream.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;
import org.springframework.web.socket.handler.WebSocketHandlerDecoratorFactory;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps open sessions so that one can be closed when its token expires. */
@Slf4j
@Component
public class WebSocketSessions implements WebSocketHandlerDecoratorFactory {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final TaskScheduler scheduler;

    public WebSocketSessions(@Qualifier("taskScheduler") TaskScheduler taskScheduler) {
        this.scheduler = taskScheduler;
    }

    @Override
    public WebSocketHandler decorate(WebSocketHandler handler) {
        return new WebSocketHandlerDecorator(handler) {
            @Override
            public void afterConnectionEstablished(WebSocketSession session) throws Exception {
                sessions.put(session.getId(), session);
                super.afterConnectionEstablished(session);
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
                sessions.remove(session.getId());
                super.afterConnectionClosed(session, status);
            }
        };
    }

    public void closeAt(String sessionId, Instant when) {
        scheduler.schedule(() -> {
            WebSocketSession session = sessions.get(sessionId);
            if (session != null) {
                try {
                    session.close(CloseStatus.POLICY_VIOLATION.withReason("Token expired"));
                } catch (IOException e) {
                    log.debug("Could not close session {}", sessionId, e);
                }
            }
        }, when);
    }
}
