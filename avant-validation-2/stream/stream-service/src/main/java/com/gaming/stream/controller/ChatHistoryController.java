package com.gaming.stream.controller;

import com.gaming.stream.dto.ChatPage;
import com.gaming.stream.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ChatHistoryController {

    private final ChatService service;

    @GetMapping("/api/streams/{id}/messages")
    public ChatPage history(@PathVariable UUID id, @RequestParam(required = false) Long before,
                            @RequestParam(defaultValue = "50") int size) {
        return service.history(id, before, size);
    }
}
