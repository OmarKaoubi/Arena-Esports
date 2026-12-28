package com.esport.match_tournament_service.avatar;

import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AvatarController {

    public record PresetRequest(String preset) {}

    private final AvatarService avatars;

    /** Public : avatars choisis par les joueurs (les autres ont l'avatar par défaut, calculé côté front). */
    @GetMapping("/players/avatars")
    public Map<String, String> overrides() {
        return avatars.overrides();
    }

    /** Public : image téléversée par un joueur (l'URL change à chaque nouvel envoi, donc cache long). */
    @GetMapping("/players/{id}/avatar")
    public ResponseEntity<byte[]> image(@PathVariable String id) {
        return avatars.image(id)
                .map(img -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(img.contentType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                        .header("X-Content-Type-Options", "nosniff")
                        .body(img.data()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/me/avatar")
    public Map<String, String> choose(@RequestBody PresetRequest request) {
        return result(avatars.choosePreset(request.preset()));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        return result(avatars.upload(file.getBytes()));
    }

    @DeleteMapping("/me/avatar")
    public Map<String, String> reset() {
        avatars.reset();
        return result(null);
    }

    private static Map<String, String> result(String avatar) {
        Map<String, String> m = new HashMap<>();
        m.put("avatar", avatar);
        return m;
    }
}
