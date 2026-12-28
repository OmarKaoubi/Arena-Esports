package com.gaming.stream.controller;

import com.gaming.stream.dto.PageResponse;
import com.gaming.stream.dto.StreamResponse;
import com.gaming.stream.security.CurrentUser;
import com.gaming.stream.service.ChatService;
import com.gaming.stream.service.StreamService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final StreamService streams;
    private final ChatService chat;
    private final SimpMessagingTemplate messaging;

    @GetMapping("/streams")
    public PageResponse<StreamResponse> streams(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "12") int size) {
        return streams.adminList(page, size);
    }

    @DeleteMapping("/streams/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStream(@PathVariable UUID id) {
        streams.delete(id);
    }

    @DeleteMapping("/messages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMessage(@PathVariable Long id, JwtAuthenticationToken auth) {
        UUID streamId = chat.delete(id, CurrentUser.from(auth).id());
        messaging.convertAndSend("/topic/streams/" + streamId + "/chat", chat.deletedNotice(id));
    }
}
