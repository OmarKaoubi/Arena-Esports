package com.gaming.stream.controller;

import com.gaming.stream.media.MediaAuthRequest;
import com.gaming.stream.media.MediaAuthService;
import com.gaming.stream.media.MediaSynchronizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Called by MediaMTX only, see InternalSecurityConfig. Must never get a Gateway route. */
@Slf4j
@RestController
@RequestMapping("/internal/mediamtx")
@RequiredArgsConstructor
public class InternalMediaController {

    public record HookEvent(String event, String path) {
    }

    private final MediaAuthService auth;
    private final MediaSynchronizer synchronizer;

    @PostMapping("/auth")
    public ResponseEntity<Void> authenticate(@RequestBody MediaAuthRequest request) {
        if (auth.isAllowed(request)) {
            return ResponseEntity.ok().build();
        }
        log.debug("Refused {}", request);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void event(@RequestBody HookEvent event) {
        synchronizer.onHook(event.event(), event.path());
    }
}
