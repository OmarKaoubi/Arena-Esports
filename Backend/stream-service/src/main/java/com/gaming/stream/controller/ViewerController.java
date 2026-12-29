package com.gaming.stream.controller;

import com.gaming.stream.dto.ViewerCount;
import com.gaming.stream.security.CurrentUser;
import com.gaming.stream.service.ViewerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/streams/{id}/viewers")
@RequiredArgsConstructor
public class ViewerController {

    private final ViewerService service;

    @PostMapping("/join")
    public ViewerCount join(@PathVariable UUID id, JwtAuthenticationToken auth) {
        return service.join(id, CurrentUser.from(auth).id());
    }

    @PostMapping("/leave")
    public ViewerCount leave(@PathVariable UUID id, JwtAuthenticationToken auth) {
        return service.leave(id, CurrentUser.from(auth).id());
    }

    @GetMapping("/count")
    public ViewerCount count(@PathVariable UUID id) {
        return service.current(id);
    }
}
