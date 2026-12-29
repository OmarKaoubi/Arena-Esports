package com.gaming.stream.controller;

import com.gaming.stream.dto.*;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.security.CurrentUser;
import com.gaming.stream.service.StreamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/streams")
@RequiredArgsConstructor
public class StreamController {

    private final StreamService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StreamCreated create(@Valid @RequestBody StreamRequest request, JwtAuthenticationToken auth) {
        return service.create(request, CurrentUser.from(auth));
    }

    @GetMapping
    public PageResponse<StreamSummary> list(@RequestParam(required = false) StreamStatus status,
                                            @RequestParam(required = false) UUID streamerId,
                                            @RequestParam(required = false) String gameCode,
                                            @RequestParam(required = false) String q,
                                            @RequestParam(required = false) String sort,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "12") int size) {
        return service.list(status, streamerId, gameCode, q, sort, page, size);
    }

    @GetMapping("/live")
    public PageResponse<StreamSummary> live(@RequestParam(required = false) String gameCode,
                                            @RequestParam(required = false) String q,
                                            @RequestParam(required = false) String sort,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "12") int size) {
        return service.list(StreamStatus.LIVE, null, gameCode, q, sort, page, size);
    }

    @GetMapping("/my-streams")
    public PageResponse<StreamResponse> mine(JwtAuthenticationToken auth,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "12") int size) {
        return service.mine(CurrentUser.from(auth), page, size);
    }

    @GetMapping("/{id}")
    public StreamResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public StreamResponse update(@PathVariable UUID id, @Valid @RequestBody StreamRequest request,
                                 JwtAuthenticationToken auth) {
        return service.update(id, request, CurrentUser.from(auth));
    }

    @PostMapping("/{id}/start")
    public StreamResponse start(@PathVariable UUID id, JwtAuthenticationToken auth) {
        return service.start(id, CurrentUser.from(auth));
    }

    @PostMapping("/{id}/stop")
    public StreamResponse stop(@PathVariable UUID id, JwtAuthenticationToken auth) {
        return service.stop(id, CurrentUser.from(auth));
    }
}
