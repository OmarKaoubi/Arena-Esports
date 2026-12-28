package com.gaming.stream.controller;

import com.gaming.stream.dto.BroadcastInfo;
import com.gaming.stream.media.BroadcastService;
import com.gaming.stream.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** OBS settings of a native stream, for its owner. */
@RestController
@RequestMapping("/api/streams/{id}/broadcast")
@RequiredArgsConstructor
public class BroadcastController {

    private final BroadcastService service;

    @GetMapping
    public BroadcastInfo get(@PathVariable UUID id, JwtAuthenticationToken auth) {
        return service.get(id, CurrentUser.from(auth));
    }

    /** Replaces the publishing key and returns the new one, this one time. */
    @PostMapping("/key")
    public ResponseEntity<BroadcastInfo> regenerateKey(@PathVariable UUID id, JwtAuthenticationToken auth) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.regenerate(id, CurrentUser.from(auth)));
    }
}
