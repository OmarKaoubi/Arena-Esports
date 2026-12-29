package tn.gaming.wallet_service.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

/** L'utilisateur connecté, lu dans le jeton Keycloak (jamais dans un en-tête que le client pourrait envoyer). */
public final class Me {

    private Me() { }

    /** Vrai pour son propre identifiant : le "sub" du jeton, ou l'ancien numéro de joueur (attribut player_id) s'il existe. */
    public static boolean is(String playerId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) return false;
        Object number = jwt.getClaims().get("player_id");
        return playerId.equals(jwt.getSubject()) || (number != null && playerId.equals(number.toString()));
    }

    public static boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /** 403 si le portefeuille demandé n'est pas le mien (l'ADMIN peut tout voir). */
    public static void check(String playerId) {
        if (!is(playerId) && !isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce portefeuille n'est pas le tien");
        }
    }
}
