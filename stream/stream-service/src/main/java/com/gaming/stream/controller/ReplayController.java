package com.gaming.stream.controller;

import com.gaming.stream.dto.ReplayRequest;
import com.gaming.stream.dto.ReplayResponse;
import com.gaming.stream.security.CurrentUser;
import com.gaming.stream.service.ReplayService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ReplayController {

    private final ReplayService service;

    @PostMapping("/api/streams/{streamId}/replays")
    @ResponseStatus(HttpStatus.CREATED)
    public ReplayResponse add(@PathVariable UUID streamId, @Valid @RequestBody ReplayRequest request,
                              JwtAuthenticationToken auth) {
        return service.add(streamId, request, CurrentUser.from(auth));
    }

    @GetMapping("/api/streams/{streamId}/replays")
    public List<ReplayResponse> list(@PathVariable UUID streamId) {
        return service.list(streamId);
    }

    /** The recorded video of a native replay. Spring answers range requests, so viewers can seek. */
    @GetMapping("/api/replays/{id}/video")
    public ResponseEntity<Resource> video(@PathVariable UUID id) {
        return ResponseEntity.ok().contentType(MediaType.valueOf("video/mp4"))
                .body(new FileSystemResource(service.video(id)));
    }

    @PutMapping("/api/replays/{id}")
    public ReplayResponse update(@PathVariable UUID id, @Valid @RequestBody ReplayRequest request,
                                 JwtAuthenticationToken auth) {
        return service.update(id, request, CurrentUser.from(auth));
    }

    @DeleteMapping("/api/replays/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, JwtAuthenticationToken auth) {
        service.delete(id, CurrentUser.from(auth));
    }
}
