package com.gaming.stream.websocket;

import com.gaming.stream.dto.ChatSendRequest;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.security.CurrentUser;
import com.gaming.stream.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatController {

    private static final Set<String> CHAT_ROLES =
            Set.of("ROLE_PLAYER", "ROLE_COACH", "ROLE_ORGANIZATION", "ROLE_ADMIN");

    private final ChatService service;
    private final SimpMessagingTemplate messaging;

    @MessageMapping("/streams/{streamId}/chat")
    public void send(@DestinationVariable UUID streamId, ChatSendRequest request, Principal principal) {
        if (!(principal instanceof JwtAuthenticationToken auth)
                || auth.getAuthorities().stream().noneMatch(a -> CHAT_ROLES.contains(a.getAuthority()))) {
            throw ApiException.forbidden("Log in with a player, coach, organization or admin account to chat");
        }
        // save() commits before we broadcast
        var saved = service.save(streamId, request.content(), CurrentUser.from(auth));
        messaging.convertAndSend("/topic/streams/" + streamId + "/chat", saved);
    }

    @MessageExceptionHandler
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public Map<String, String> onError(Exception e) {
        if (!(e instanceof ApiException)) {
            log.warn("Chat message failed", e);
            return Map.of("message", "Message could not be sent");
        }
        return Map.of("message", e.getMessage());
    }
}
