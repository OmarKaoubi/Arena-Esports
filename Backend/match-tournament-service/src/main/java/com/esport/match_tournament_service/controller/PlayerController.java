package com.esport.match_tournament_service.controller;

import com.esport.match_tournament_service.dto.MeResponse;
import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.dto.PlayerProfileResponse;
import com.esport.match_tournament_service.dto.PlayerResponse;
import com.esport.match_tournament_service.dto.ProfileUpdateRequest;
import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.service.PlayerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PlayerController {

    private final PlayerService playerService;

    /** Appelé par le front à chaque connexion : crée / met à jour le profil du joueur depuis son compte Keycloak. */
    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        Player p = playerService.ensureCurrent();
        List<String> roles = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .filter(r -> r.equals("ADMIN") || r.equals("ORGANIZER") || r.equals("PLAYER"))
                .sorted().toList();
        return new MeResponse(p.getId(), p.getUsername(), p.getDisplayName(), p.getBio(), roles);
    }

    /** Modifier son propre profil : PLAYER, ORGANIZER et ADMIN (jamais celui d'un autre). */
    @PutMapping("/me")
    public MeResponse updateMe(@Valid @RequestBody ProfileUpdateRequest request, Authentication authentication) {
        playerService.updateCurrent(request);
        return me(authentication);
    }

    @GetMapping("/players")
    public PageResponse<PlayerResponse> players(
            @RequestParam(required = false) String q,
            @PageableDefault(size = 12, sort = "displayName", direction = Sort.Direction.ASC) Pageable pageable) {
        return playerService.list(q, pageable);
    }

    @GetMapping("/players/{id}")
    public PlayerProfileResponse profile(@PathVariable String id) {
        return playerService.profile(id);
    }
}
