package com.esport.coaching.security;

import com.esport.coaching.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Lit l'identité de l'utilisateur connecté directement dans le token JWT. */
public final class CurrentUser {

    private CurrentUser() {}

    /** Le "sub" du token = l'identifiant unique Keycloak, partagé par TOUS les microservices. */
    public static String id() {
        return jwt().getSubject();
    }

    /** Le nom lisible, par exemple "coach1". */
    public static String username() {
        return jwt().getClaimAsString("preferred_username");
    }

    /**
     * ⬇️ NOUVEAU (communication) : numéro de joueur partagé avec wallet et recruitment.
     * Il vient de l'attribut Keycloak "player_id", ajouté dans le token par un mapper.
     */
    public static Long playerNumber() {
        Long number = playerNumberOrNull();
        if (number == null) {
            throw new BusinessException("Votre compte n'a pas de numéro de joueur (player_id) dans Keycloak");
        }
        return number;
    }

    /** Comme playerNumber(), mais null si le compte n'en a pas (il ne sert qu'à wallet et recruitment). */
    public static Long playerNumberOrNull() {
        Object claim = jwt().getClaims().get("player_id");
        if (claim == null) return null;
        return (claim instanceof Number n) ? n.longValue() : Long.valueOf(claim.toString());
    }

    /** Identifiant du joueur dans wallet-service et recruitment-service : son numéro s'il en a un, sinon son identifiant Keycloak. */
    public static String sharedId() {
        Long number = playerNumberOrNull();
        return number != null ? number.toString() : id();
    }

    public static boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    private static Jwt jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt))
            throw new IllegalStateException("Aucun utilisateur authentifié");
        return jwt;
    }
}